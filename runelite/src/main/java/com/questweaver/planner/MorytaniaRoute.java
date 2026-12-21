package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.runelite.api.Client;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The live quest observations reused by the Morytania route and packing advice. */
final class MorytaniaRoute
{
	static final int ESSENCE_TOTAL = 50;
	static final int ESSENCE_LOAD = 25;
	private static final int FIRST_ESSENCE_STAGE = 10;
	private static final WorldPoint ECTOFUNTUS = new WorldPoint(3660, 3522, 0);
	private static final WorldPoint DRAGONTOOTH_CAPTAIN = new WorldPoint(3791, 3559, 0);
	static final WorldPoint DRAGONTOOTH_DIG = new WorldPoint(3803, 3530, 0);
	static final int DRAGONTOOTH_BOAT_COST = 30;
	static final WorldPoint TEMPLE_EAST = NATURE_START.destination;
	static final WorldPoint TEMPLE_WEST = PIP_ESSENCE.destination;
	static final WorldPoint VARROCK_EAST_BANK = new WorldPoint(3253, 3420, 0);
	static final WorldPoint CANIFIS_BANK = new WorldPoint(3511, 3480, 0);
	static final WorldPoint BURGH_BANK = new WorldPoint(3496, 3211, 0);
	private final TripSupplies.Snapshot items;
	private final WorldPoint player;
	private final int journal;
	private final int warrior;
	private final int ghost;
	private final boolean gaveBook;
	private final boolean gaveRobes;
	private final boolean gaveManual;
	private final boolean allEssenceDelivered;
	private final int priestStage;
	private final int modelShipProgress;
	final boolean salveOpen;
	final boolean chargedEctophial;
	final boolean freePort;
	final boolean canMineEssence;
	final boolean charos;

	MorytaniaRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, Map<QuestHelperQuest, QuestState> states)
	{
		this.items = items;
		this.player = player;
		boolean priestFinished = states.get(PRIEST_IN_PERIL) == QuestState.FINISHED;
		salveOpen = priestFinished && client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE) > 0;
		allEssenceDelivered = priestFinished || client.getVarbitValue(VarbitID.PRIESTPERIL_ALL_ESSENCE_DELIVERED) > 0;
		priestStage = states.get(PRIEST_IN_PERIL) == QuestState.IN_PROGRESS ? PRIEST_IN_PERIL.getVar(client) : 0;
		boolean ahoyFinished = states.get(GHOSTS_AHOY) == QuestState.FINISHED;
		freePort = ahoyFinished || states.get(GHOSTS_AHOY) == QuestState.IN_PROGRESS
			&& client.getVarbitValue(VarbitID.AHOY_QUESTVAR) >= 7;
		chargedEctophial = ahoyFinished && items != null && items.carried(ItemID.ECTOPHIAL) > 0;
		canMineEssence = states.get(RUNE_MYSTERIES) == QuestState.FINISHED;
		charos = owns(ItemID.RING_OF_CHAROS_UNLOCKED);
		journal = client.getVarbitValue(VarbitID.MAKINGHISTORY_TRADER_PROG);
		warrior = client.getVarbitValue(VarbitID.MAKINGHISTORY_WARR_PROG);
		ghost = client.getVarbitValue(VarbitID.MAKINGHISTORY_GHOST_PROG);
		gaveBook = client.getVarbitValue(VarbitID.AHOY_GIVEN_BOOK) > 0;
		gaveManual = client.getVarbitValue(VarbitID.AHOY_GIVEN_MANUAL) > 0;
		gaveRobes = client.getVarbitValue(VarbitID.AHOY_GIVEN_ROBES) > 0;
		modelShipProgress = client.getVarbitValue(VarbitID.AHOY_SUBQUEST_TOYBOAT);
	}

	boolean needsModelShip()
	{
		return modelShipProgress < 2;
	}

	boolean needsHistoryJournal()
	{
		return journal < 4;
	}

	boolean needsHistoryScroll()
	{
		return ghost < 6;
	}

	Stop checkpoint(QuestHelperQuest quest, int stage)
	{
		switch (quest)
		{
			case PRIEST_IN_PERIL:
				if (allEssenceDelivered || stage >= FIRST_ESSENCE_STAGE + ESSENCE_TOTAL) return PIP_REWARD;
				if (stage < FIRST_ESSENCE_STAGE) return null;
				int remaining = essenceRemaining();
				int capacity = essenceLoad();
				if (remaining > capacity * 2) return PIP_LOAD_ONE;
				return remaining > capacity ? PIP_LOAD_TWO : PIP_ESSENCE;
			case GHOSTS_AHOY:
				if (stage != 4) return null;
				if (!gaveBook && !owns(ItemID.AHOY_BOOK_OF_HARICANTO))
				{
					return owns(ItemID.AHOY_MAP_COMPLETE) ? AHOY_ISLAND : AHOY_SHIP;
				}
				if (!gaveManual && !owns(ItemID.AHOY_TRANSLATION_MANUAL)) return AHOY_MANUAL;
				if (!gaveRobes && !owns(ItemID.AHOY_ROBES_OF_NECROVARUS)) return AHOY_ROBES;
				return AHOY_CHARM;
			default:
				return null;
		}
	}

	void addHistory(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, boolean starting)
	{
		if (starting && skipped.contains(HISTORY_START)) return;
		if (starting) chains.add(List.of(HISTORY_START));

		var merchant = List.of(HISTORY_MERCHANT, HISTORY_DIG);
		var fremennik = List.of(HISTORY_BLANIN, HISTORY_DRON);
		var phasmatys = List.of(HISTORY_DROALAK, HISTORY_MELINA, HISTORY_SCROLL);
		boolean storesKnown = items != null && (!items.bankAccess || items.bank.isPresent());
		// Finding the journal is persistent. A closed bank cannot prove that the journal was lost.
		boolean journalFound = journal >= 4 || owns(ItemID.MAKINGHISTORY_JOURNAL) || journal >= 3 && !storesKnown;
		int tradeIndex = journalFound ? merchant.size() : Math.min(1, journal);
		int warriorIndex = warrior >= 3 ? fremennik.size() : Math.min(1, warrior);
		int ghostIndex = ghost >= 5 ? phasmatys.size() : ghost >= 3 ? 2 : ghost >= 1 ? 1 : 0;
		var dependencies = new TreeSet<Stop>();
		if (starting) dependencies.add(HISTORY_START);
		boolean complete = true;
		for (List<Stop> branch : List.of(merchant.subList(tradeIndex, merchant.size()),
			fremennik.subList(warriorIndex, fremennik.size()), phasmatys.subList(ghostIndex, phasmatys.size())))
		{
			if (branch.isEmpty()) continue;
			LumbridgeTrip.addRemaining(chains, branch, skipped);
			if (starting && !skipped.contains(branch.get(0)))
			{
				requires.put(branch.get(0), Set.of(HISTORY_START));
			}
			dependencies.add(branch.get(branch.size() - 1));
			complete &= branch.stream().noneMatch(skipped::contains);
		}

		var handIn = List.of(HISTORY_EVIDENCE, HISTORY_KING, HISTORY_FINISH);
		if (complete)
		{
			LumbridgeTrip.addRemaining(chains, handIn, skipped);
			if (!skipped.contains(HISTORY_EVIDENCE)) requires.put(HISTORY_EVIDENCE, Set.copyOf(dependencies));
		}
		else
		{
			handIn.forEach(stop -> blocked.put(stop, "Finish the outstanding Making History interviews and journal."));
		}
	}

	Map<Skill, Integer> ahoySkills(Stop stop)
	{
		if (stop == AHOY_TEA && !owns(ItemID.CHINACUP_OF_NETTLETEA_MILKY)
			&& !owns(ItemID.CHINACUP_OF_NETTLETEA) && !owns(ItemID.BOWL_NETTLETEA) && !owns(ItemID.BOWL_NETTLETEA_MILKY))
		{
			return Map.of(Skill.COOKING, 20);
		}
		return stop == AHOY_SHIP ? Map.of(Skill.AGILITY, 25) : Map.of();
	}

	boolean owns(int id)
	{
		return items != null && (items.carried(id) > 0 || items.banked(id) > 0
			|| items.equipment.stream().anyMatch(stack -> stack.itemId == id));
	}

	int essenceRemaining()
	{
		// The embedded guide enumerates the 50 delivery states from 10 through 59.
		int delivered = Math.max(0, priestStage - FIRST_ESSENCE_STAGE);
		return allEssenceDelivered ? 0 : Math.max(0, ESSENCE_TOTAL - delivered);
	}

	int essenceLoad()
	{
		if (items == null || items.bankAccess) return Math.min(ESSENCE_LOAD, essenceRemaining());
		int carried = items.carried(ItemID.BLANKRUNE) + items.carried(ItemID.BLANKRUNE_HIGH);
		// A restricted account must use the actual bag capacity, including its non-essence items.
		return Math.min(essenceRemaining(), carried + Math.max(0, TripSupplies.INVENTORY_SIZE - items.inventory.size()));
	}

	boolean inside(Stop stop)
	{
		if (player == null) return false;
		if (stop.quest == NATURE_SPIRIT && within(player, 3435, 9733, 3448, 9746)) return true;
		if (stop.quest == GHOSTS_AHOY) return onDragontooth();
		return stop != PIP_REPORT && inPaterdomusUnderground(player);
	}

	static boolean inPaterdomusUnderground(WorldPoint point)
	{
		return within(point, 3402, 9880, 3443, 9907);
	}

	boolean onDragontooth()
	{
		return onDragontooth(player);
	}

	static boolean onDragontooth(WorldPoint point)
	{
		return within(point, 3778, 3520, 3820, 3563);
	}

	static int travelFromPortToDig()
	{
		return DRAGONTOOTH_BOAT_COST + DRAGONTOOTH_CAPTAIN.distanceTo2D(DRAGONTOOTH_DIG);
	}

	boolean inPort()
	{
		return within(player, 3654, 3455, 3710, 3508)
			|| within(player, 3675, 3509, 3710, 3516);
	}

	static boolean eastOfSalve(WorldPoint point)
	{
		return within(point, 3422, 3150, 3850, 3650);
	}

	static TravelLeg returnFromDragontooth(WorldPoint from, WorldPoint to)
	{
		return to != null && onDragontooth(from) && !onDragontooth(to)
			? new TravelLeg(DRAGONTOOTH_CAPTAIN, AHOY_ISLAND.destination, "Dragontooth Island boat",
				"Ask the ghost captain to return to Port Phasmatys.", "Return to Port Phasmatys with the ghost captain.", DRAGONTOOTH_BOAT_COST)
			: null;
	}

	static TravelLeg travel(WorldPoint from, WorldPoint to, boolean passage, boolean ectophial)
	{
		if (from == null || to == null || from.getY() >= 6400 || to.getY() >= 6400) return null;
		boolean westToEast = !eastOfSalve(from) && eastOfSalve(to);
		TravelLeg gate = null;
		if (passage && eastOfSalve(from) != eastOfSalve(to) && from.getX() >= 2300 && to.getX() >= 2300)
		{
			var entrance = westToEast ? TEMPLE_WEST : TEMPLE_EAST;
			var exit = westToEast ? TEMPLE_EAST : TEMPLE_WEST;
			String location = westToEast ? "Paterdomus west trapdoor" : "Paterdomus east trapdoor";
			String action = "Cross the mausoleum under Paterdomus.";
			gate = new TravelLeg(entrance, exit, location, action, action, 42);
		}
		if (ectophial && eastOfSalve(to) && from.getX() >= 2300)
		{
			var teleport = new TravelLeg(from, ECTOFUNTUS, "Ectophial",
				"Empty the Ectophial to reach the Ectofuntus, then let it refill.",
				"Empty the Ectophial.", 14);
			int normalCost = gate != null ? gate.cost(from, to) : from.distanceTo2D(to);
			if ((gate != null || eastOfSalve(from)) && teleport.cost(from, to) < normalCost)
			{
				return teleport;
			}
		}
		return gate;
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
