package com.questweaver.planner;

import com.questhelper.requirements.util.Port;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Port task, Catherby current and Dognose instance observations used by the trip. */
final class EarlySailingProgress
{
	static final WorldPoint SARIM = Port.PORT_SARIM.getGangplankLocation();
	static final WorldPoint HOME = Port.PANDEMONIUM.getGangplankLocation();
	static final WorldPoint CATHERBY = Port.CATHERBY.getGangplankLocation();
	static final WorldPoint DOGNOSE = new WorldPoint(3048, 2648, 0);
	static final WorldPoint CRATE = new WorldPoint(3013, 2998, 0);
	static final WorldPoint DUCK_START = new WorldPoint(2835, 3418, 0);
	static final WorldPoint DUCK_END = new WorldPoint(2802, 3322, 0);
	static final int LOOTY_TASK = 600;
	static final int MAYOR_KIT_COINS = 50;
	private static final int PASSENGER_FARE = 30;
	static final int[][] PORT_TASK_SLOTS = {
		{VarbitID.PORT_TASK_SLOT_0_ID, VarbitID.PORT_TASK_SLOT_0_CARGO_TAKEN, VarbitID.PORT_TASK_SLOT_0_CARGO_DELIVERED},
		{VarbitID.PORT_TASK_SLOT_1_ID, VarbitID.PORT_TASK_SLOT_1_CARGO_TAKEN, VarbitID.PORT_TASK_SLOT_1_CARGO_DELIVERED},
		{VarbitID.PORT_TASK_SLOT_2_ID, VarbitID.PORT_TASK_SLOT_2_CARGO_TAKEN, VarbitID.PORT_TASK_SLOT_2_CARGO_DELIVERED},
		{VarbitID.PORT_TASK_SLOT_3_ID, VarbitID.PORT_TASK_SLOT_3_CARGO_TAKEN, VarbitID.PORT_TASK_SLOT_3_CARGO_DELIVERED},
		{VarbitID.PORT_TASK_SLOT_4_ID, VarbitID.PORT_TASK_SLOT_4_CARGO_TAKEN, VarbitID.PORT_TASK_SLOT_4_CARGO_DELIVERED}};
	private static final int[] FORM_ANSWERS = {VarbitID.CURRENT_AFFAIRS_FORM_Q1, VarbitID.CURRENT_AFFAIRS_FORM_Q2,
		VarbitID.CURRENT_AFFAIRS_FORM_Q3, VarbitID.CURRENT_AFFAIRS_FORM_Q4, VarbitID.CURRENT_AFFAIRS_FORM_Q5,
		VarbitID.CURRENT_AFFAIRS_FORM_Q6, VarbitID.CURRENT_AFFAIRS_FORM_Q7, VarbitID.CURRENT_AFFAIRS_FORM_Q8};
	static final List<Integer> SHELL_ITEMS = List.of(ItemID.CRAB_SHELL_1, ItemID.CRAB_SHELL_2, ItemID.CRAB_SHELL_3,
		ItemID.CRAB_SHELL_4, ItemID.CRAB_SHELL_5, ItemID.CRAB_SHELL_6, ItemID.CRAB_SHELL_7);
	private static final int[] SHELL_FLAGS = {VarbitID.CRAB_SEASHELL_1, VarbitID.CRAB_SEASHELL_2, VarbitID.CRAB_SEASHELL_3,
		VarbitID.CRAB_SEASHELL_4, VarbitID.CRAB_SEASHELL_5, VarbitID.CRAB_SEASHELL_6, VarbitID.CRAB_SEASHELL_7};
	private static final List<Stop> SHELL_STOPS = List.of(CQ_SHELL_ONE, CQ_SHELL_TWO, CQ_SHELL_THREE,
		CQ_SHELL_FOUR, CQ_SHELL_FIVE, CQ_SHELL_SIX, CQ_SHELL_SEVEN);
	private static final int[] SHELL_ORDER = {2, 5, 0, 6, 3, 1, 4};
	static final List<Integer> INSTRUMENT_PARTS = List.of(ItemID.CRAB_BOWSTRING, ItemID.CRAB_BARREL, ItemID.CRAB_PLANK);
	private static final int[] BAND_FLAGS = {VarbitID.CRAB_RECRUITED_BANDMATE_1, VarbitID.CRAB_RECRUITED_BANDMATE_2,
		VarbitID.CRAB_RECRUITED_BANDMATE_3, VarbitID.CRAB_RECRUITED_BANDMATE_4, VarbitID.CRAB_RECRUITED_BANDMATE_5,
		VarbitID.CRAB_RECRUITED_BANDMATE_6, VarbitID.CRAB_RECRUITED_BANDMATE_7, VarbitID.CRAB_RECRUITED_BANDMATE_8,
		VarbitID.CRAB_RECRUITED_BANDMATE_9, VarbitID.CRAB_RECRUITED_BANDMATE_10, VarbitID.CRAB_RECRUITED_BANDMATE_11};
	private static final List<Stop> BAND_STOPS = List.of(CQ_BAND_ONE, CQ_BAND_TWO, CQ_BAND_THREE, CQ_BAND_FOUR,
		CQ_BAND_FIVE, CQ_BAND_SIX, CQ_BAND_SEVEN, CQ_BAND_EIGHT, CQ_BAND_NINE, CQ_BAND_TEN, CQ_BAND_ELEVEN);
	private static final int[] BAND_ORDER = {6, 3, 9, 2, 10, 4, 8, 0, 5, 7, 1};

	final WorldPoint player;
	final int pryingStage, currentStage, crabStage;
	final int cargoHandsUsed;
	final boolean aboard, knowsCargoTask, cargoTaken, cargoDelivered, holdingCargo;
	private final int lastDock;
	final boolean charterCharm, kitPurchased, currentCharted, crabInstance;
	private final int freeSlots;
	private final IntUnaryOperator owned, carried;
	private final boolean drankStout, formFilled, formGiven, auditStarted, duckMoving, duckStopped, drinkTroll;
	private final boolean bandReady, shySpoken, penguinMoved, flotsamMissing;
	private final boolean[] shells = new boolean[SHELL_FLAGS.length], band = new boolean[BAND_FLAGS.length];

	EarlySailingProgress(Client client, int pryingStage, int currentStage, int crabStage, WorldPoint player,
		boolean charterCharm, int freeSlots, IntUnaryOperator owned, IntUnaryOperator carried)
	{
		this.player = player;
		this.pryingStage = pryingStage;
		this.currentStage = currentStage;
		this.crabStage = crabStage;
		this.charterCharm = charterCharm;
		this.freeSlots = freeSlots;
		this.owned = owned;
		this.carried = carried;
		aboard = flag(client, VarbitID.SAILING_BOARDED_BOAT);
		lastDock = client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK);
		boolean found = false;
		boolean taken = false;
		boolean delivered = false;
		if (pryingStage == 5)
			for (int[] slot : PORT_TASK_SLOTS)
				if (client.getVarbitValue(slot[0]) == LOOTY_TASK)
				{
					found = true;
					taken = flag(client, slot[1]);
					delivered = flag(client, slot[2]);
					break;
				}
		knowsCargoTask = found;
		cargoTaken = taken;
		cargoDelivered = delivered;
		holdingCargo = taken && flag(client, VarbitID.SAILING_CARRYING_CARGO);
		cargoHandsUsed = pryingStage == 5 ? TripSupplies.occupiedHands(client) : 0;
		drankStout = flag(client, VarbitID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES_COMPLETE);
		formFilled = java.util.Arrays.stream(FORM_ANSWERS).allMatch(id -> flag(client, id));
		formGiven = flag(client, VarbitID.CURRENT_AFFAIRS_FORM_GIVEN);
		kitPurchased = flag(client, VarbitID.CURRENT_AFFAIRS_KIT_PURCHASED);
		auditStarted = flag(client, VarbitID.CURRENT_AFFAIRS_AUDIT_START);
		currentCharted = flag(client, VarbitID.SAILING_CHARTING_CURRENT_DUCK_CATHERBY_BAY_COMPLETE);
		crabInstance = flag(client, VarbitID.CRAB_PUT_BACK_IN_INSTANCE);
		bandReady = flag(client, VarbitID.CRAB_PARTIAL_COMPLETE);
		shySpoken = client.getVarbitValue(VarbitID.CRAB_SHY) >= 2;
		penguinMoved = flag(client, VarbitID.CRAB_KICKED_PENGUIN);
		flotsamMissing = client.getVarbitValue(VarbitID.CRAB_FLOATSAM_HIDDEN) == 3;
		for (int i = 0; i < shells.length; i++) shells[i] = flag(client, SHELL_FLAGS[i]) || has(SHELL_ITEMS.get(i));
		for (int i = 0; i < band.length; i++) band[i] = flag(client, BAND_FLAGS[i]);
		var view = currentStage == 40 || pryingStage == 25 ? client.getTopLevelWorldView() : null;
		boolean moving = false, stopped = false, troll = false;
		if (view != null && view.npcs() != null)
			for (var npc : view.npcs())
			{
				moving |= npc.getId() == NpcID.SAILING_CHARTING_CURRENT_DUCK_MOVING;
				stopped |= npc.getId() == NpcID.SAILING_CHARTING_CURRENT_DUCK_STOPPED
					&& DUCK_END.distanceTo2D(npc.getWorldLocation()) <= 12;
				troll |= npc.getId() == NpcID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES_EFFECT_TROLL
					&& player != null && player.distanceTo2D(npc.getWorldLocation()) <= 24;
			}
		duckMoving = moving;
		duckStopped = stopped;
		drinkTroll = troll;
	}

	private static boolean flag(Client client, int id) { return client.getVarbitValue(id) > 0; }
	boolean has(int id) { return owned.applyAsInt(id) > 0; }
	boolean hasInHand(int id) { return carried.applyAsInt(id) > 0; }

	List<Stop> prying()
	{
		var out = new ArrayList<Stop>();
		boolean home = !aboard && PandemoniumProgress.onIsland(player);
		boolean homeDock = (cargoTaken || cargoDelivered)
			&& (aboard ? lastDock == Port.PANDEMONIUM.getId() && PandemoniumProgress.atIslandDock(player) : home);
		boolean atSarim = !aboard && PandemoniumProgress.atSarimDock(player);
		boolean haveBar = has(ItemID.SAILING_CHARTING_CROWBAR);
		if (pryingStage < 5 || pryingStage == 5 && !knowsCargoTask)
		{
			if (!home) out.add(PT_START_PASSAGE);
			if (pryingStage == 0) out.add(PT_START);
			out.add(PT_TASK);
		}
		if (pryingStage <= 5 && !cargoDelivered)
		{
			if (!cargoTaken)
			{
				if (!atSarim || pryingStage == 0) out.add(PT_SARIM);
				out.add(PT_COLLECT);
			}
			if (!cargoTaken || holdingCargo && !homeDock) out.add(PT_LOAD);
			if (!homeDock) out.add(PT_CARGO_SAIL);
			if (!holdingCargo) out.add(PT_UNLOAD);
			out.add(PT_DELIVER);
		}
		if (pryingStage <= 10) out.add(PT_REPORT);
		if (pryingStage <= 25 && !haveBar && !drankStout)
		{
			if (home || aboard || pryingStage <= 10) out.add(PT_TO_THURGO);
			out.add(PT_THURGO);
		}
		if (pryingStage <= 20)
		{
			if (!home || !haveBar) out.add(PT_KEY_PASSAGE);
			out.add(PT_KEY);
		}
		if (pryingStage <= 25)
		{
			if (!drankStout)
			{
				if (!has(ItemID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES))
				{
					if (!aboard || player == null || player.distanceTo2D(CRATE) > 6) out.add(PT_TEST_SAIL);
					out.add(PT_TEST);
				}
				else if (!aboard) out.add(PT_STOUT_BOARD);
				out.add(PT_STOUT);
			}
			if (drinkTroll && drankStout) out.add(PT_TROLL);
			if (!home || !drankStout) out.add(PT_RETURN);
			out.add(PT_TEST_REPORT);
		}
		if (pryingStage >= 30 && !haveBar)
		{
			if (home || aboard) out.add(PT_TO_THURGO);
			out.add(PT_THURGO);
			out.add(PT_RETURN);
		}
		else if (pryingStage >= 30 && !home) out.add(PT_RETURN);
		out.add(PT_FINISH);
		return out;
	}

	List<Stop> affairs()
	{
		var out = new ArrayList<Stop>();
		if (currentStage <= 35 && (aboard || PandemoniumProgress.onIsland(player) || dognose(player)
			|| ConchProgress.conch(player) || ConchProgress.pearl(player) || ConchProgress.rock(player) || ConchProgress.light(player)))
			out.add(CA_CATHERBY);
		if (currentStage == 0) out.add(CA_START);
		if (currentStage <= 5 || currentStage == 10 && !formGiven && !has(ItemID.CURRENT_AFFAIRS_FORM)) out.add(CA_COUNCIL);
		if (currentStage <= 10)
		{
			if (!formGiven)
			{
				if (!formFilled)
				{
					if (!has(ItemID.CHARCOAL)) out.add(CA_CHARCOAL);
					out.add(CA_FILL);
				}
				out.add(CA_FORM);
			}
			else out.add(CA_FORM_REPORT);
		}
		if (currentStage <= 15) out.add(CA_MAYOR_ASK);
		boolean mayorNeeded = !has(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY)
			&& (currentStage <= 20 || currentStage == 25 && !auditStarted
				|| currentStage == 30 && !has(ItemID.CURRENT_AFFAIRS_FORM_2_SIGNED));
		if (mayorNeeded)
		{
			if (currentStage <= 20)
			{
				if (!has(ItemID.TINY_NET) || !has(ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL)) out.add(CA_KIT);
				out.add(CA_CATCH);
			}
			else out.add(CA_MAYOR_RECOVER);
		}
		if (currentStage <= 20) out.add(CA_MAYOR_SHOW);
		if (currentStage <= 25)
		{
			if (!auditStarted) out.add(CA_BYLAW);
			out.add(CA_AUDIT);
		}
		if (currentStage <= 30)
		{
			if (!has(ItemID.CURRENT_AFFAIRS_FORM_2_SIGNED))
			{
				if (!has(ItemID.CURRENT_AFFAIRS_FORM_2)) out.add(CA_SECOND_FORM);
				out.add(CA_SIGN);
			}
			out.add(CA_RETURN_FORM);
		}
		if (currentStage <= 35) out.add(CA_NEWS);
		if (!currentCharted)
		{
			boolean hasDuck = hasInHand(ItemID.SAILING_CHARTING_CURRENT_DUCK);
			boolean following = duckMoving || duckStopped;
			if (!following)
			{
				if (!hasDuck) out.add(CA_DUCK);
				if (!aboard) out.add(CA_BOARD);
				if (!aboard || player == null || player.distanceTo2D(DUCK_START) > 8) out.add(CA_DUCK_SAIL);
				out.add(CA_RELEASE);
			}
			if (!duckStopped) out.add(CA_FOLLOW);
			out.add(CA_DUCK_COLLECT);
		}
		if (aboard || currentStage <= 35 || !currentCharted) out.add(CA_SAIL_RETURN);
		out.add(CA_FINISH);
		return out;
	}

	List<Stop> crab()
	{
		var out = new ArrayList<Stop>();
		if (!crabInstance)
		{
			if (aboard || !dognose(player)) out.add(CQ_SAIL);
			out.add(CQ_BOTTLE);
		}
		if (crabStage <= 20) out.add(CQ_TALK);
		if (crabStage <= 30)
		{
			var missing = new ArrayList<Stop>();
			for (int index : SHELL_ORDER) if (!shells[index]) missing.add(SHELL_STOPS.get(index));
			// If every remaining shell is already carried, the final hand-in also clears a full backpack.
			if (!missing.isEmpty() && freeSlots == 0 && SHELL_ITEMS.stream().anyMatch(this::hasInHand)) out.add(CQ_SHELL_BATCH);
			out.addAll(missing);
			out.add(CQ_SHELLS_HAND);
		}
		if (crabStage <= 40)
		{
			if (!hasInHand(ItemID.CRAB_BASS))
			{
				if (INSTRUMENT_PARTS.stream().anyMatch(id -> !hasInHand(id)))
				{
					if (!hasInHand(ItemID.BIG_NET)) out.add(CQ_NET);
					if (flotsamMissing) out.add(CQ_FLOTSAM);
					if (!hasInHand(ItemID.CRAB_BOWSTRING)) out.add(CQ_BOWSTRING);
					if (!hasInHand(ItemID.CRAB_BARREL)) out.add(CQ_BARREL);
					if (!hasInHand(ItemID.CRAB_PLANK)) out.add(CQ_PLANK);
				}
				out.add(CQ_INSTRUMENT);
			}
			out.add(CQ_SHOW);
		}
		if (crabStage <= 45) out.add(CQ_PLAY);
		if (crabStage <= 47 && !bandReady)
		{
			if (!shySpoken) out.add(CQ_SHY);
			int recruited = 0;
			for (boolean done : band) if (done) recruited++;
			int needed = Math.max(1, 6 - recruited);
			for (int index : BAND_ORDER)
			{
				if (band[index]) continue;
				if (index == 6 && !penguinMoved) out.add(CQ_PENGUIN);
				out.add(BAND_STOPS.get(index));
				if (--needed == 0) break;
			}
		}
		out.add(CQ_FINISH);
		return out;
	}

	static boolean dognose(WorldPoint point) { return within(point, 3032, 2629, 3066, 2661); }
	private static boolean within(WorldPoint p, int west, int south, int east, int north)
	{
		return p != null && p.getX() >= west && p.getX() <= east && p.getY() >= south && p.getY() <= north;
	}

	static boolean covers(Stop stop)
	{
		switch (stop.quest)
		{
			case PRYING_TIMES: case CURRENT_AFFAIRS: case CRAB_QUEST: return true;
			default: return false;
		}
	}

	static boolean voyage(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.PT_START_PASSAGE: case CheckpointId.PT_SARIM: case CheckpointId.PT_CARGO_SAIL: case CheckpointId.PT_TO_THURGO: case CheckpointId.PT_KEY_PASSAGE:
			case CheckpointId.PT_TEST_SAIL: case CheckpointId.PT_RETURN: case CheckpointId.CA_CATHERBY: case CheckpointId.CA_DUCK_SAIL:
			case CheckpointId.CA_FOLLOW: case CheckpointId.CA_SAIL_RETURN: case CheckpointId.CQ_SAIL: return true;
			default: return false;
		}
	}

	boolean insideFor(Stop stop)
	{
		return stop.quest == CQ_BOTTLE.quest && crabInstance
			|| aboard && (voyage(stop) || stop == PT_TEST || stop == PT_LOAD || stop == PT_UNLOAD || stop == PT_DELIVER
				|| stop == PT_STOUT || stop == CA_RELEASE || stop == CA_DUCK || stop == CA_DUCK_COLLECT);
	}

	TravelLeg passage(Stop stop)
	{
		if (!canTakePassengerService(stop)) return null;
		int fare = passengerFare();
		if (!charterCharm && carried.applyAsInt(ItemID.COINS) < fare) return null;
		return new TravelLeg(PandemoniumProgress.CAPTAIN, HOME, "Captain Tobias at Port Sarim",
			charterCharm ? "Equip your activated ring of charos and ask for passage to the Pandemonium."
				: "Ask Captain Tobias for the Pandemonium crossing and pay 30 coins.",
			"Take the boat to the Pandemonium", 35, fare);
	}

	boolean preparePassengerService(Stop stop)
	{
		// If the boat is already at Port Sarim the player can board it without buying passage.
		return canTakePassengerService(stop) && lastDock == Port.PANDEMONIUM.getId();
	}

	int passengerFare()
	{
		return charterCharm ? 0 : PASSENGER_FARE;
	}

	private boolean canTakePassengerService(Stop stop)
	{
		return !aboard && player != null && player.getY() >= 3000 && !KaramjaTravel.island(player)
			&& (stop == PT_START_PASSAGE || stop == PT_KEY_PASSAGE || stop == PT_RETURN);
	}
}
