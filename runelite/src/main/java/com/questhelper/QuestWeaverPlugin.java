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
import com.questhelper.managers.*;
import com.questhelper.panel.QuestHelperPanel;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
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
import com.questhelper.helpers.quests.hazeelcult.HazeelValves;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.RuneLite;
import net.runelite.client.callback.ClientThread;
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
	internalName = "questweaver",
	configName = "questweaver",
	legacyDataDirectory = "questweaver",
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
	private ItemManager itemManager;

	@Getter
	@Inject
	private QuestHelperConfig config;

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
	private String sessionProfile;
	private boolean guideOverlaysActive;

	private final Collection<String> configEvents = Arrays.asList("orderListBy", "filterListBy", "questDifficulty", "showCompletedQuests");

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
		trip = new TripController(client, clientThread, configManager, questManager,
			getPluginDirectory().joinSegment("trips"));
		eventBus.register(worldMapAreaManager);

		injector.injectMembers(playerStateManager);
		eventBus.register(playerStateManager);
		playerStateManager.startUp();

		scanAndInstantiate();

		panel = new QuestHelperPanel(this, questManager, configManager);
		trip.panel().useGameIcons(itemManager, skillIconManager, spriteManager, panel::repaint);
		panel.setTripPanel(trip.panel());
		questManager.startUp(panel);
		navButton = NavigationButton.builder()
			.id("questweaver")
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
			eventBus.unregister(playerStateManager);
			eventBus.unregister(worldMapAreaManager);
			playerStateManager.shutDown();
		});
	}

	private void resetSession()
	{
		trip.clearSession("Sign in to plan your trip.");
		questManager.stopGuidance();
		setGuideOverlays(false);
		questBankManager.clearSession();
		playerStateManager.emptyState();
		playerStateManager.setUnknownInitialState();
		sessionReady = false;
		sessionProfile = null;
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

	public boolean suspendTripForManualGuide()
	{
		return trip.suspendForManualGuide();
	}

	public void resumeTripAfterFailedGuide()
	{
		trip.resumeAfterFailedGuide();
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
				QuestContainerManager.getEquippedData().update(equipment.getItems());
			}
			questManager.setupRequirements();
			questManager.setupOnLogin();
			sessionReady = true;
			sessionProfile = configManager.getRSProfileKey();
		}
		boolean conflict = stockHelperEnabled();
		if (conflict)
		{
			questManager.stopGuidance();
		}
		playerStateManager.loadInitialStateFromConfig();
		trip.tick(conflict);
		setGuideOverlays(!conflict && (questManager.getSelectedQuest() != null
			|| !getTripBankAdvice().isEmpty() || !getTripAdvice().isEmpty()));
		questManager.updateQuestState();
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (!running || client.getLocalPlayer() == null || configManager.getRSProfileKey() == null)
		{
			return;
		}
		Item[] items = event.getItemContainer().getItems();
		if (event.getContainerId() == InventoryID.BANK)
		{
			questBankManager.observeBank(items);
			trip.observeBankChange(items);
		}

		if (event.getContainerId() == InventoryID.INV)
		{
			QuestContainerManager.updateInventory(client);

			questBankManager.observePlayerInventory(items);
		}

		if (event.getContainerId() == InventoryID.WORN)
		{
			QuestContainerManager.getEquippedData().update(items);
		}
		if (event.getContainerId() == InventoryID.INV_GROUP_TEMP)
		{
			questBankManager.observeGroupStorage(items, client.getVarbitValue(VarbitID.GIM_SHARED_BANK_HASEDITED) == 1);
		}
		if (event.getContainerId() == InventoryID.INV_PLAYER_TEMP)
		{
			questBankManager.observeGroupInventory(items);
		}
	}

	@Subscribe
	public void onGameStateChanged(final GameStateChanged event)
	{
		final GameState state = event.getGameState();

		// A world hop or a brief connection loss keeps the same character signed in.
		if (state != GameState.LOGGED_IN && state != GameState.LOADING
			&& state != GameState.HOPPING && state != GameState.CONNECTION_LOST)
		{
			resetSession();
			SwingUtilities.invokeLater(() -> panel.refresh(Collections.emptyList(), true, new HashMap<>()));
		}
	}

	@Subscribe
	private void onRuneScapeProfileChanged(RuneScapeProfileChanged ev)
	{
		clientThread.invoke(() -> {
			// The key can be briefly unset while changing worlds. Signing out resets the session separately.
			String profile = configManager.getRSProfileKey();
			if (running && profile != null && !profile.equals(sessionProfile))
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
			questBankManager.clearBanks();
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
		if (!developerMode || !commandExecuted.getCommand().equals("questweaverdebug"))
		{
			return;
		}
		var arguments = commandExecuted.getArguments();
		if (arguments.length == 0 || "disable".equals(arguments[0]))
		{
			questOverlayManager.removeDebugOverlay();
		}
		else if ("enable".equals(arguments[0]))
		{
			questOverlayManager.addDebugOverlay();
		}
	}

	public void refreshBank()
	{
		// Retained for farming guides. Bank guidance refreshes from observed state.
	}

	public @Nullable QuestHelper getSelectedQuest()
	{
		return questManager.getSelectedQuest();
	}

	public List<String> getTripBankAdvice()
	{
		return trip == null ? List.of() : trip.bankAdvice();
	}

	public List<String> getTripAdvice()
	{
		return trip == null ? List.of() : trip.inGameAdvice();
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
		if (chatMessage.getType() == ChatMessageType.MESBOX && client.getLocalPlayer() != null)
		{
			int hazeelStage = client.getVarpValue(VarPlayerID.HAZEELCULTQUEST);
			int secretsStage = client.getVarbitValue(VarbitID.SOTN);
			if (hazeelStage >= 4 && hazeelStage < 8 || secretsStage >= 30 && secretsStage < 54)
				HazeelValves.observe(configManager, client.getLocalPlayer().getWorldLocation(), chatMessage.getMessage());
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
