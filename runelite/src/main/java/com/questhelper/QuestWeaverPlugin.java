/*
 * Copyright (c) 2020, Zoinkwiz <https://github.com/Zoinkwiz>
 * Copyright (c) 2019, Trevor <https://github.com/Trevor159>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.questhelper;

import com.google.inject.Binder;
import com.google.inject.Injector;
import com.google.inject.Module;
import com.google.inject.Provides;
import com.questhelper.bank.banktab.BankTabItems;
import com.questhelper.managers.*;
import com.questhelper.panel.QuestHelperPanel;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.requirements.item.ItemRequirement;
import com.questhelper.runeliteobjects.Cheerer;
import com.questhelper.runeliteobjects.GlobalFakeObjects;
import com.questhelper.runeliteobjects.extendedruneliteobjects.RuneliteObjectManager;
import com.questhelper.statemanagement.PlayerStateManager;
import com.questhelper.util.worldmap.WorldMapAreaManager;
import com.questweaver.planner.TripController;
import com.questweaver.planner.JusticiarTheme;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.*;
import net.runelite.api.events.*;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.RuneLite;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.bank.BankSearch;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.util.Text;

import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Named;
import javax.swing.*;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@PluginDescriptor(
	name = "QuestWeaver",
	configName = "questweaver",
	description = "Plans bank-aware quest trips and guides the current step",
	tags = { "quest", "helper", "overlay" }
)
@Slf4j
public class QuestWeaverPlugin extends Plugin
{
	private static final Pattern NEW_QUEST_REGEX = Pattern.compile("You've started a new quest(?: speedrun)?: (?<questName>.*)");

	@Getter
	@Inject
	@Named("developerMode")
	private boolean developerMode;

	@Getter
	@Inject
	private Client client;

	@Inject
	private ClientToolbar clientToolbar;

	@Getter
	@Inject
	private ClientThread clientThread;

	@Getter
	@Inject
	private EventBus eventBus;

	@Getter
	@Inject
	private BankSearch bankSearch;

	@Getter
	@Inject
	private ItemManager itemManager;

	@Getter
	@Inject
	ChatMessageManager chatMessageManager;

	@Getter
	@Inject
	private QuestHelperConfig config;

	@Getter
	@Inject
	RuneliteObjectManager runeliteObjectManager;

	@Getter
	@Inject
	private QuestOverlayManager questOverlayManager;

	@Inject
	private QuestBankManager questBankManager;

	@Inject
	@Getter
	private QuestManager questManager;

	@Inject
	private WorldMapAreaManager worldMapAreaManager;

	@Inject
	private QuestMenuHandler questMenuHandler;

	@Getter
	@Inject
	private ColorPickerManager colorPickerManager;

	@Getter
	@Inject
	ConfigManager configManager;

	@Getter
	@Inject
	PlayerStateManager playerStateManager;

	@Inject
	public SkillIconManager skillIconManager;

	@Inject
	public SpriteManager spriteManager;

	private QuestHelperPanel panel;

	private NavigationButton navButton;

	@Inject
	private PluginManager pluginManager;
	private TripController trip;
	private volatile boolean running;
	private boolean sessionReady;
	private boolean guideOverlaysActive;

	private final Collection<String> configEvents = Arrays.asList("orderListBy", "filterListBy", "questDifficulty", "showCompletedQuests");
	private final Collection<String> configItemEvents = Arrays.asList("highlightNeededQuestItems", "highlightNeededMiniquestItems", "highlightNeededAchievementDiaryItems");

	@Getter
	private boolean inCutscene = false;

	@Provides
	QuestHelperConfig getConfig(ConfigManager configManager)
	{
		return configManager.getConfig(QuestHelperConfig.class);
	}

	@Override
	protected void startUp() throws IOException
	{
		trip = new TripController(client, clientThread, configManager, questManager);
		// The embedded guide can inspect containers. QuestWeaver never installs the bank/GE widget handlers.
		QuestContainerManager.getBankData().setSpecialMethodToObtainItems(() -> questBankManager.getBankItems().toArray(new Item[0]));
		QuestContainerManager.getGroupStorageData().setSpecialMethodToObtainItems(() -> questBankManager.getGroupBankItems().toArray(new Item[0]));
		eventBus.register(worldMapAreaManager);

		injector.injectMembers(playerStateManager);
		eventBus.register(playerStateManager);
		playerStateManager.startUp();

		eventBus.register(runeliteObjectManager);
		runeliteObjectManager.startUp();

		scanAndInstantiate();

		panel = new QuestHelperPanel(this, questManager, configManager);
		trip.panel().useGameIcons(itemManager, skillIconManager, spriteManager, panel::repaint);
		panel.setTripPanel(trip.panel());
		questManager.startUp(panel);
		navButton = NavigationButton.builder()
			.tooltip("QuestWeaver")
			.icon(JusticiarTheme.shieldImage())
			.priority(7)
			.panel(panel)
			.build();

		clientToolbar.addNavigation(navButton);

		running = true;
		if (developerMode)
		{
			log.info("QuestWeaver developer sidebar registered");
		}
	}

	@Override
	protected void shutDown()
	{
		running = false;
		questOverlayManager.shutDown();
		clientToolbar.removeNavigation(navButton);
		clientThread.invoke(() -> {
			resetSession();
			questManager.shutDown();
			runeliteObjectManager.shutDown();
			eventBus.unregister(playerStateManager);
			eventBus.unregister(runeliteObjectManager);
			eventBus.unregister(worldMapAreaManager);
			playerStateManager.shutDown();
			GlobalFakeObjects.setInitialized(false);
		});
	}

	private void resetSession()
	{
		trip.clearSession("Sign in to plan your trip.");
		questManager.stopGuidance();
		setGuideOverlays(false);
		questBankManager.emptyState();
		playerStateManager.emptyState();
		playerStateManager.setUnknownInitialState();
		QuestContainerManager.clear();
		sessionReady = false;
	}

	private void setGuideOverlays(boolean active)
	{
		if (active == guideOverlaysActive)
		{
			return;
		}
		guideOverlaysActive = active;
		if (active)
		{
			questOverlayManager.startUp();
		}
		else
		{
			questOverlayManager.shutDown();
		}
	}

	public boolean canStartGuide()
	{
		return running && sessionReady && client.getGameState() == GameState.LOGGED_IN
			&& !stockHelperEnabled();
	}

	private boolean stockHelperEnabled()
	{
		return pluginManager.getPlugins().stream()
			.anyMatch(plugin -> "Quest Helper".equals(plugin.getName()) && pluginManager.isPluginEnabled(plugin));
	}

	public void suspendTripForManualGuide()
	{
		trip.suspendForManualGuide();
	}

	@Subscribe
	public void onPluginChanged(PluginChanged event)
	{
		if (event.isLoaded() && "Quest Helper".equals(event.getPlugin().getName()))
		{
			clientThread.invoke(() -> {
				if (running && stockHelperEnabled())
				{
					setGuideOverlays(false);
					questManager.stopGuidance();
				}
			});
		}
	}

	// Run our base game tick checks later than other Quest Helper checks
	// This allows steps/requirements/conditions to run their checks first before we try to update the side panel
	@Subscribe(priority=-1.0f)
	public void onGameTick(GameTick event)
	{
		if (!running || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		if (client.getLocalPlayer() == null || configManager.getRSProfileKey() == null)
		{
			trip.tick(false);
			return;
		}
		if (!sessionReady)
		{
			QuestContainerManager.updateInventory(client);
			ItemContainer equipment = client.getItemContainer(InventoryID.WORN);
			if (equipment != null)
			{
				QuestContainerManager.getEquippedData().update(client.getTickCount(), equipment.getItems());
			}
			questManager.setupRequirements();
			questManager.setupOnLogin();
			sessionReady = true;
			GlobalFakeObjects.createNpcs(client, runeliteObjectManager, configManager, config);
		}
		boolean conflict = stockHelperEnabled();
		if (conflict)
		{
			questManager.stopGuidance();
		}
		playerStateManager.loadInitialStateFromConfig();
		trip.tick(conflict);
		setGuideOverlays(!conflict && (questManager.getSelectedQuest() != null
			|| !questManager.backgroundHelpers.isEmpty() || !getTripBankAdvice().isEmpty()));
		questManager.updateQuestState();
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		Item[] items = event.getItemContainer().getItems();
		if (event.getContainerId() == InventoryID.BANK)
		{
			ItemAndLastUpdated bankData = QuestContainerManager.getBankData();
			bankData.update(client.getTickCount(), items);
			questBankManager.updateLocalBank(event.getItemContainer());
		}

		if (event.getContainerId() == InventoryID.INV)
		{
			QuestContainerManager.updateInventory(client);

			// Check if it matches last known group inventory state to know if we should update group storage
			boolean bankChanged = questBankManager.updateGroupBankOnInventoryChange(items);
			if (bankChanged)
			{
				ItemAndLastUpdated groupBankData = QuestContainerManager.getGroupStorageData();
				groupBankData.update(client.getTickCount(), items);
			}
		}

		if (event.getContainerId() == InventoryID.WORN)
		{
			ItemAndLastUpdated equippedData = QuestContainerManager.getEquippedData();
			equippedData.update(client.getTickCount(), items);
		}
		if (event.getContainerId() == InventoryID.INV_GROUP_TEMP)
		{
			ItemAndLastUpdated groupBankData = QuestContainerManager.getGroupStorageData();
			groupBankData.update(client.getTickCount(), items);
			questBankManager.updateLocalGroupBank(client, event.getItemContainer());
		}
		if (event.getContainerId() == InventoryID.INV_PLAYER_TEMP)
		{
			questBankManager.updateLocalGroupInventory(items);
		}
	}

	@Subscribe
	public void onGameStateChanged(final GameStateChanged event)
	{
		final GameState state = event.getGameState();

		if (state != GameState.LOGGED_IN && state != GameState.LOADING)
		{
			resetSession();
			SwingUtilities.invokeLater(() -> panel.refresh(Collections.emptyList(), true, new HashMap<>()));
		}
	}

	@Subscribe
	private void onRuneScapeProfileChanged(RuneScapeProfileChanged ev)
	{
		clientThread.invoke(() -> {
			if (running)
			{
				resetSession();
			}
		});
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.CUTSCENE_STATUS)
		{
			this.inCutscene = event.getValue() == 1;
		}

		if (!(client.getGameState() == GameState.LOGGED_IN))
		{
			return;
		}

		if (client.getWorldType().contains(WorldType.QUEST_SPEEDRUNNING)
			&& event.getVarpId() == VarPlayerID.RAIDS_PARTY_GROUPHOLDER
			&& event.getValue() == 0
			&& client.getGameState() == GameState.LOGGED_IN)
		{
			questBankManager.updateBankForQuestSpeedrunningWorld();
		}

		if (event.getVarbitId() == VarbitID.HC_MAIN)
		{
			panel.updateHardcoreWorldState(event.getValue() != 0);
		}

		QuestContainerManager.updateRunePouch(client, event.getVarbitId());
		questManager.handleVarbitChanged();
	}


	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		questManager.handleConfigChanged();

		if (event.getGroup().equals(QuestHelperConfig.QUEST_BACKGROUND_GROUP))
		{
			clientThread.invokeLater(questManager::updateQuestList);
			SwingUtilities.invokeLater(panel::refreshSkillFiltering);
		}

		if (!event.getGroup().equals(QuestHelperConfig.QUEST_HELPER_GROUP))
		{
			return;
		}

		if ("regionFilterVisibility".equals(event.getKey()))
		{
			boolean isLeague = client.getWorldType().contains(WorldType.SEASONAL);
			SwingUtilities.invokeLater(() -> panel.updateRegionFilterVisibility(isLeague));
		}

		if (configEvents.contains(event.getKey()) || event.getKey().contains("skillfilter"))
		{
			clientThread.invokeLater(questManager::updateQuestList);
		}

		if (configItemEvents.contains(event.getKey()))
		{
			questManager.updateAllItemsHelper();
		}

		if ("highlightItemsBackground".equals(event.getKey()))
		{
			questManager.updateAllItemsBackgroundHelper(event.getNewValue());
		}

		if ("useShortestPath".equals(event.getKey()))
		{
			if ("true".equals(event.getNewValue()))
			{
				questManager.activateShortestPath();
			}
			else
			{
				questManager.disableShortestPath();
			}
		}

		if (event.getKey().contains(QuestHelperConfig.QUEST_HELPER_SIDEBAR_ORDER_KEY_START))
		{
			if (questManager.getSelectedQuest() != null)
			{
				questManager.getSelectedQuest().setSidebarOrder(loadSidebarOrder(questManager.getSelectedQuest()));
			}
		}

		if (developerMode && "devShowOverlayOnLaunch".equals(event.getKey()))
		{
			if (config.devShowOverlayOnLaunch())
			{
				questOverlayManager.addDebugOverlay();
			}
			else
			{
				questOverlayManager.removeDebugOverlay();
			}
		}
	}

	@Subscribe
	public void onCommandExecuted(CommandExecuted commandExecuted)
	{
		if (developerMode && commandExecuted.getCommand().equals("questhelperdebug"))
		{
			if (commandExecuted.getArguments().length == 0 ||
				(Arrays.stream(commandExecuted.getArguments()).toArray()[0]).equals("disable"))
			{
				questOverlayManager.removeDebugOverlay();
			}
			else if ((Arrays.stream(commandExecuted.getArguments()).toArray()[0]).equals("enable"))
			{
				questOverlayManager.addDebugOverlay();
			}
		}
		else if (developerMode && commandExecuted.getCommand().equals("qh-inv"))
		{
			ItemContainer inventory = client.getItemContainer(InventoryID.INV);
			StringBuilder inv = new StringBuilder();
			if (inventory != null)
			{
				for (Item item : inventory.getItems())
				{
					inv.append(item.getId()).append("\n");
				}
			}
			log.debug(String.valueOf(inv));
		}
		else if (developerMode && commandExecuted.getCommand().equals("qh"))
		{
			var args = commandExecuted.getArguments();
			if (args.length == 0)
			{
				return;
			}
			var subCommand = args[0];
			if (subCommand.equals("container"))
			{
				if (args.length < 2)
				{
					return;
				}
				var container = args[1];
				switch (container)
				{
					case "keyring":
						var keyringItems = QuestContainerManager.getKeyRingData().getItems();
						for (var item : keyringItems)
						{
							log.debug("Key ring item: {}", item);
						}
						break;
				}
			}
			else if (subCommand.equals("cheer"))
			{
				addCheerer();
			}
		}
	}

	public void refreshBank()
	{
		// QuestWeaver has no custom bank tab.
	}

	public List<BankTabItems> getPluginBankTagItemsForSections()
	{
		return questBankManager.getBankTagService().getPluginBankTagItemsForSections(false);
	}

	public boolean isBankTabOpen()
	{
		return false;
	}

	public @Nullable QuestHelper getSelectedQuest()
	{
		return questManager.getSelectedQuest();
	}

	public List<String> getTripBankAdvice()
	{
		return trip == null ? List.of() : trip.bankAdvice();
	}

	public Map<String, QuestHelper> getBackgroundHelpers()
	{
		return questManager.backgroundHelpers;
	}

	public Map<QuestHelperQuest, List<ItemRequirement>> getItemRequirements()
	{
		return questManager.itemRequirements;
	}

	public Map<QuestHelperQuest, List<ItemRequirement>> getItemRecommended()
	{
		return questManager.itemRecommended;
	}

	public List<Integer> itemsToTag()
	{
		return questBankManager.getBankTagService().itemsToTag();
	}

	private void addCheerer()
	{
		Cheerer.activateCheerer(client, chatMessageManager);
	}

	@Subscribe
	public void onMenuEntryAdded(MenuEntryAdded event)
	{
		if (!canStartGuide())
		{
			return;
		}
		int widgetIndex = event.getActionParam0();
		int widgetID = event.getActionParam1();

		Menu menu = client.getMenu();
		MenuEntry[] menuEntries = menu.getMenuEntries();
		String option = event.getOption();

		String target = Text.removeTags(event.getTarget());

		questMenuHandler.setupQuestMenuOptions(menuEntries, widgetIndex, widgetID, target, option);
	}

	@Subscribe
	public void onChatMessage(ChatMessage chatMessage)
	{
		if (config.showFan() && chatMessage.getType() == ChatMessageType.GAMEMESSAGE)
		{
			if (chatMessage.getMessage().contains("Congratulations! Quest complete!") ||
				chatMessage.getMessage().contains("you've completed a quest"))
			{
				addCheerer();
			}
		}
		if (canStartGuide() && !trip.hasRemainingStops() && config.autoStartQuests()
			&& chatMessage.getType() == ChatMessageType.GAMEMESSAGE && questManager.getSelectedQuest() == null)
		{
			var cleanedMessage = Text.removeTags(client.macroExpand(chatMessage.getMessage()));
			var matcher = NEW_QUEST_REGEX.matcher(cleanedMessage);
			if (matcher.matches()) {
				var questName = matcher.group("questName");
				questMenuHandler.startUpQuest(questName);
			}
		}
	}

	public void displayPanel()
	{
		SwingUtilities.invokeLater(() -> {
			clientToolbar.openPanel(navButton);
		});
	}

	private void scanAndInstantiate()
	{
		for (QuestHelperQuest qhq : QuestHelperQuest.values())
		{
			instantiate(qhq);
		}
	}

	private void instantiate(QuestHelperQuest quest)
	{
		QuestHelper questHelper = quest.getQuestHelper();

		Module questModule = (Binder binder) ->
		{
			binder.bind(QuestHelper.class).toInstance(questHelper);
			binder.install(questHelper);
		};
		Injector questInjector = RuneLite.getInjector().createChildInjector(questModule);
		injector.injectMembers(questHelper);
		questHelper.setInjector(questInjector);
		questHelper.setQuest(quest);
		questHelper.setConfig(config);
		questHelper.setQuestHelperPlugin(this);

		log.debug("Loaded quest helper {}", quest.name());
	}

    public void saveSidebarOrder(QuestHelper currentQuest, List<Integer> newOrderIds)
    {
		if (currentQuest == null || currentQuest.getQuest() == null) return;
		configManager.setRSProfileConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP, QuestHelperConfig.QUEST_HELPER_SIDEBAR_ORDER_KEY_START + currentQuest.getQuest().name(), newOrderIds);
    }

	public List<Integer> loadSidebarOrder(QuestHelper currentQuest)
	{
		if (currentQuest == null || currentQuest.getQuest() == null) return null;
		String order = configManager.getRSProfileConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP,
				QuestHelperConfig.QUEST_HELPER_SIDEBAR_ORDER_KEY_START + currentQuest.getQuest().name());
		if (order == null) return null;
		order = order.trim();
		order = order.substring(1, order.length() - 1);
		return Arrays.stream(order.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.map(Integer::parseInt)
				.collect(Collectors.toList());
	}

	public void resetSidebarOrderForSection(QuestHelper currentQuest, List<Integer> sectionIds)
	{
		if (currentQuest == null || currentQuest.getQuest() == null || sectionIds == null || sectionIds.isEmpty())
		{
			return;
		}

		List<Integer> currentOrder = loadSidebarOrder(currentQuest);
		if (currentOrder == null || currentOrder.isEmpty())
		{
			return;
		}

		// Remove all IDs belonging to this section from the order
		List<Integer> updatedOrder = currentOrder.stream()
			.filter(id -> !sectionIds.contains(id))
			.collect(Collectors.toList());

		// If the order is now empty, remove the config entry (set to null) to use default order
		// Otherwise save the updated order
		if (updatedOrder.isEmpty())
		{
			configManager.unsetRSProfileConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP,
				QuestHelperConfig.QUEST_HELPER_SIDEBAR_ORDER_KEY_START + currentQuest.getQuest().name());
		}
		else
		{
			saveSidebarOrder(currentQuest, updatedOrder);
		}
		questManager.startUpQuest(currentQuest, true);
	}
}
