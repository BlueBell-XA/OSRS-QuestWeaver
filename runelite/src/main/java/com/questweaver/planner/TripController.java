package com.questweaver.planner;

import com.questhelper.helpers.quests.cooksassistant.CooksAssistant;
import com.questhelper.managers.QuestManager;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.RuneLite;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Text;

/** Client-thread adapter. A selected Quest Helper owns its own steps, conditions and map points. */
@Slf4j
public final class TripController
{
	private final Client client;
	private final ClientThread thread;
	private final ConfigManager config;
	private final QuestManager guides;
	private final LocalTripStore store;
	private final TripPanel panel;

	private String profile;
	private TripPreferences preferences;
	private QuestHelper ownedGuide;
	private Stop ownedStop;
	private List<Stop> stops = List.of();
	private boolean bankSeen;
	private boolean enteredWithCookInProgress;
	private boolean checkedCookThisSession;
	private boolean needsCookConfirmation;
	private boolean waitingForCookInventory;
	private boolean saveFailed;
	private List<String> bankAdvice = List.of();

	public TripController(Client client, ClientThread thread, ConfigManager config, QuestManager guides)
	{
		this(client, thread, config, guides,
			new LocalTripStore(RuneLite.RUNELITE_DIR.toPath().resolve("questweaver").resolve("trips")));
	}

	TripController(Client client, ClientThread thread, ConfigManager config, QuestManager guides, LocalTripStore store)
	{
		this.client = client;
		this.thread = thread;
		this.config = config;
		this.guides = guides;
		this.store = store;
		panel = new TripPanel(this);
	}

	public TripPanel panel()
	{
		return panel;
	}

	public void clearSession(String message)
	{
		releaseGuide();
		profile = null;
		preferences = null;
		bankSeen = false;
		bankAdvice = List.of();
		checkedCookThisSession = false;
		needsCookConfirmation = false;
		waitingForCookInventory = false;
		saveFailed = false;
		stops = List.of();
		cook().uninitializeRequirements();
		cook().setConfirmedDeliveries(0);
		SwingUtilities.invokeLater(() -> panel.update(null, message, false, false, false, false, false));
	}

	public void tick(boolean stockHelperEnabled)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		if (!isSupportedWorld())
		{
			clearSession("Sign in on a regular world to plan a trip.");
			return;
		}
		String liveProfile = config.getRSProfileKey();
		if (liveProfile == null || client.getLocalPlayer() == null)
		{
			clearSession("Waiting for your RuneScape profile.");
			return;
		}
		boolean profileChanged = !liveProfile.equals(profile);
		if (profileChanged && profile != null)
		{
			clearSession("Reading your current quest progress.");
		}
		List<TripSupplies.Stack> inventory = read(InventoryID.INV);
		List<TripSupplies.Stack> equipment = read(InventoryID.WORN);
		QuestState cookState = QuestHelperQuest.COOKS_ASSISTANT.getState(client);
		QuestState sheepState = QuestHelperQuest.SHEEP_SHEARER.getState(client);
		if (profileChanged)
		{
			profile = liveProfile;
			try
			{
				preferences = store.read(profile);
			}
			catch (IOException e)
			{
				preferences = new TripPreferences();
				saveFailed = true;
				log.warn("Unable to read local QuestWeaver preferences", e);
			}
			enteredWithCookInProgress = cookState == QuestState.IN_PROGRESS;
		}

		if (ownedGuide == cook() && guides.getSelectedQuest() == ownedGuide)
		{
			int observed = cook().observedDeliveries();
			if ((observed & ~preferences.cookDeliveries) != 0)
			{
				preferences.cookDeliveries |= observed;
				save();
			}
		}
		cook().setConfirmedDeliveries(preferences.cookDeliveries);
		stops = LumbridgeTrip.remaining(cookState, sheepState, preferences.skipped);
		Stop current = stops.isEmpty() ? null : stops.get(0);
		boolean finishCook = stops.contains(Stop.FINISH_COOK);
		var bankWidget = client.getWidget(InterfaceID.Bankmain.ITEMS);
		boolean bankOpen = bankWidget != null && !bankWidget.isHidden();
		Optional<List<TripSupplies.Stack>> bank = bankOpen ? Optional.ofNullable(read(InventoryID.BANK)) : Optional.empty();
		bankSeen |= bank.isPresent();
		int wool = stops.contains(Stop.HELP_FRED)
			? LumbridgeTrip.remainingWool(sheepState, client.getVarpValue(VarPlayerID.SHEEP)) : 0;
		// Container availability is independent of login and quest state.
		var supplies = inventory == null ? null : new TripSupplies.Snapshot(inventory,
			equipment == null ? List.of() : equipment, bank, client.getAccountType().isIronman());
		var pack = supplies == null ? null : TripSupplies.pack(supplies, wool, finishCook, preferences.cookDeliveries);
		bankAdvice = bankOpen && current != null ? prepareBankAdvice(pack) : List.of();

		boolean checkCook = preferences.active && current == Stop.FINISH_COOK && enteredWithCookInProgress
			&& !checkedCookThisSession;
		waitingForCookInventory = checkCook && supplies == null;
		needsCookConfirmation = checkCook && supplies != null && !supplies.hasAllIngredients(preferences.cookDeliveries);
		if (!preferences.active || current == null || stockHelperEnabled || needsCookConfirmation || waitingForCookInventory)
		{
			releaseGuide();
		}
		else
		{
			guide(current);
		}
		publish(current, stockHelperEnabled, pack, inventory == null ? 0 : inventory.size(),
			equipment == null ? null : equipment.size());
	}

	private boolean isSupportedWorld()
	{
		var worlds = client.getWorldType();
		return !worlds.contains(WorldType.QUEST_SPEEDRUNNING) && !worlds.contains(WorldType.SEASONAL)
			&& !worlds.contains(WorldType.DEADMAN);
	}

	private void guide(Stop stop)
	{
		QuestHelper helper = stop.quest.getQuestHelper();
		if (ownedGuide != helper || guides.getSelectedQuest() != helper)
		{
			guides.startTripQuest(helper);
			ownedGuide = helper;
		}
		ownedStop = stop;
	}

	private void releaseGuide()
	{
		if (ownedGuide != null && guides.getSelectedQuest() == ownedGuide)
		{
			guides.shutDownQuest(false);
		}
		ownedGuide = null;
		ownedStop = null;
	}

	/** A manual guide selection gives control back to the player until they Continue the trip. */
	public void suspendForManualGuide()
	{
		if (preferences != null && preferences.active)
		{
			preferences.active = false;
			ownedGuide = null;
			ownedStop = null;
			save();
		}
	}

	public boolean isActive()
	{
		return preferences != null && preferences.active;
	}

	public List<String> bankAdvice()
	{
		if (!isActive() || bankAdvice.isEmpty() || client.getGameState() != GameState.LOGGED_IN)
		{
			return List.of();
		}
		var bankWidget = client.getWidget(InterfaceID.Bankmain.ITEMS);
		return bankWidget != null && !bankWidget.isHidden() ? bankAdvice : List.of();
	}

	public boolean hasRemainingStops()
	{
		return !stops.isEmpty();
	}

	private static List<String> prepareBankAdvice(TripSupplies.Pack pack)
	{
		if (pack == null || !pack.bankConfirmed)
		{
			return List.of("Waiting for bank and inventory data.");
		}
		List<String> advice = new ArrayList<>();
		if (pack.deposit > 0)
		{
			advice.add("Free " + pack.deposit + " inventory slots first.");
		}
		advice.addAll(pack.withdrawals);
		if (pack.withdrawals.isEmpty())
		{
			advice.add("No withdrawals needed for this trip.");
		}
		return List.copyOf(advice);
	}

	private List<TripSupplies.Stack> read(int containerId)
	{
		ItemContainer container = client.getItemContainer(containerId);
		if (container == null)
		{
			return null;
		}
		List<TripSupplies.Stack> items = new ArrayList<>();
		for (Item item : container.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0)
			{
				boolean noted = client.getItemDefinition(item.getId()).getNote() != -1;
				items.add(new TripSupplies.Stack(item.getId(), item.getQuantity(), noted));
			}
		}
		return items;
	}

	private void publish(Stop current, boolean conflict, TripSupplies.Pack pack, int slots, Integer equipped)
	{
		StringBuilder message = new StringBuilder();
		if (!bankAdvice.isEmpty())
		{
			message.append("Pack for Lumbridge\n");
			bankAdvice.forEach(line -> message.append("• ").append(line).append('\n'));
			message.append('\n');
		}
		message.append("Do this now\n");
		if (conflict)
		{
			message.append("Stock Quest Helper is enabled. Turn it off to use QuestWeaver guidance.");
		}
		else if (current == null)
		{
			message.append(preferences.skipped == 0 ? "Lumbridge trip complete." : "No stops left in the current itinerary.");
		}
		else if (needsCookConfirmation)
		{
			message.append("Check what the Cook still needs, then confirm his list.");
		}
		else if (waitingForCookInventory)
		{
			message.append("Waiting for inventory data to check the Cook’s ingredients.");
		}
		else
		{
			if (!preferences.active)
			{
				message.append("Continue the trip when ready.\n");
			}
			if (pack != null && pack.deposit > 0)
			{
				message.append("Free ").append(pack.deposit).append(" additional inventory slots for this plan.\n");
			}
			QuestHelper helper = guides.getSelectedQuest();
			if (ownedStop == current && helper == ownedGuide && helper != null && helper.getCurrentStep() != null)
			{
				var step = helper.getCurrentStep().getActiveStep();
				message.append(step != null && step.getText() != null
					? Text.removeTags(String.join(" ", step.getText())) : current.instruction);
			}
			else
			{
				message.append(current.instruction);
			}
		}
		if (current != null)
		{
			message.append("\n\nRemaining stops");
			stops.forEach(stop -> message.append("\n• ").append(stop.instruction));
			if (stops.contains(Stop.HELP_FRED) && stops.contains(Stop.FINISH_COOK))
			{
				message.append("\nFinish with the Cook after Fred's farm, near the north Lumbridge ingredients.");
			}
			message.append("\n\nPack list");
			if (pack == null)
			{
				message.append("\nWaiting for RuneLite to provide your inventory.");
			}
			else
			{
				if (!pack.bankConfirmed)
				{
					message.append(bankSeen ? "\nReopen your bank to confirm withdrawals." : "\nOpen your bank once to check supplies.");
				}
				pack.lines.stream().filter(line -> !bankAdvice.contains(line))
					.forEach(line -> message.append("\n• ").append(line));
				message.append("\n").append(slots).append("/28 slots occupied. ");
				message.append(equipped == null ? "Equipment data unavailable. " : equipped + " equipped separately. ");
				message.append("Leave ").append(pack.leaveFree).append(" slots free after withdrawals.");
			}
		}
		appendForecast(message);
		if (saveFailed)
		{
			message.append("\nLocal trip preferences could not be read or saved.");
		}
		String currentProfile = profile;
		boolean active = preferences.active;
		boolean reportConfirmation = needsCookConfirmation && !conflict;
		boolean skipped = preferences.skipped != 0;
		boolean useLamp = preferences.useSlayerLamp;
		String content = message.toString();
		SwingUtilities.invokeLater(() ->
			panel.update(currentProfile, content, active, current != null, skipped, reportConfirmation, useLamp));
	}

	private void appendForecast(StringBuilder message)
	{
		if (QuestHelperQuest.THE_PATH_OF_GLOUPHRIE.getState(client) == QuestState.FINISHED)
		{
			return;
		}
		EnumMap<Skill, Integer> xp = new EnumMap<>(Skill.class);
		Arrays.stream(Skill.values()).forEach(skill -> xp.put(skill, client.getSkillExperience(skill)));
		var forecast = SlayerForecast.forecast(xp, SlayerForecast.finishedInputs(client), preferences.useSlayerLamp);
		message.append("\n\nSlayer 56 · The Path of Glouphrie\n")
			.append(String.format("%,d confirmed XP · %,d projected XP", forecast.confirmed, forecast.projected));
		for (var source : forecast.order)
		{
			message.append("\n• ").append(source.quest.getName()).append(" +").append(source.slayerXp)
				.append(source.lamp ? " (use lamp on Slayer)" : " Slayer XP");
		}
		if (forecast.trainingXp() != 0)
		{
			message.append(String.format("\n%,d XP still needed after these eligible rewards.", forecast.trainingXp()));
		}
		else if (forecast.otherPathGatesMet)
		{
			message.append("\nThe projected Slayer XP reaches the gate.");
		}
		if (!forecast.otherPathGatesMet)
		{
			message.append("\nOther Path of Glouphrie requirements still apply.");
		}
	}

	void toggle(String expected)
	{
		change(expected, prefs -> prefs.active = !prefs.active);
	}

	void skip(String expected)
	{
		change(expected, prefs -> {
			if (!stops.isEmpty())
			{
				prefs.skipped |= stops.get(0).skipBit();
			}
		});
	}

	void resetSkipped(String expected)
	{
		change(expected, prefs -> prefs.skipped = 0);
	}

	void confirmCook(String expected, int delivered)
	{
		change(expected, prefs -> {
			if (needsCookConfirmation)
			{
				checkedCookThisSession = true;
				prefs.cookDeliveries |= delivered;
			}
		});
	}

	void useLamp(String expected, boolean useLamp)
	{
		change(expected, prefs -> prefs.useSlayerLamp = useLamp);
	}

	private void change(String expected, Consumer<TripPreferences> action)
	{
		thread.invokeLater(() -> {
			if (expected != null && expected.equals(profile) && Objects.equals(profile, config.getRSProfileKey())
				&& client.getGameState() == GameState.LOGGED_IN)
			{
				action.accept(preferences);
				if (!preferences.active)
				{
					releaseGuide();
				}
				save();
			}
		});
	}

	private void save()
	{
		try
		{
			store.save(profile, preferences);
			saveFailed = false;
		}
		catch (IOException e)
		{
			saveFailed = true;
			log.warn("Unable to save local QuestWeaver preferences", e);
		}
	}

	private static CooksAssistant cook()
	{
		return (CooksAssistant) QuestHelperQuest.COOKS_ASSISTANT.getQuestHelper();
	}
}
