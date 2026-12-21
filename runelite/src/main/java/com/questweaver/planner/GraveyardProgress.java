package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class GraveyardProgress
{
	static final List<Stop> ECHOES = List.of(GY_STAKE_1, GY_STAKE_2, GY_STAKE_3, GY_STAKE_4, GY_STAKE_5, GY_STAKE_6);
	static final List<Stop> PARCHMENT_RECOVERY = List.of(GY_DIG, GY_KEY, GY_WALL, GY_COAST_KEY, GY_GATE, GY_PARCHMENT, GY_OLAF);
	static final WorldPoint FIRE_INTERIOR = new WorldPoint(2584, 4840, 0);
	static final int ESSENCE_PER_STAKE = 3;
	static final int LAMP_XP = 75_000;
	private static final int[] STAKED = {VarbitID.GRAVEYARD_ECHO_STAKED_1, VarbitID.GRAVEYARD_ECHO_STAKED_2,
		VarbitID.GRAVEYARD_ECHO_STAKED_3, VarbitID.GRAVEYARD_ECHO_STAKED_4, VarbitID.GRAVEYARD_ECHO_STAKED_5, VarbitID.GRAVEYARD_ECHO_STAKED_6};
	private static final int[] CAPTAINS = {VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_1, VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_2,
		VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_3, VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_4, VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_5, VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_6};
	private static final List<Integer> CAVE_REGIONS = List.of(10661, 10917, 11173, 10660, 10916, 11172, 10659, 10915, 11171);

	final boolean parchment;
	final boolean eliteDiary;
	final boolean ownBoat;
	final boolean onBoat;
	final boolean needsAxe;
	final boolean usesAstral;
	final int remainingStakes;
	final int stakesToCarve;
	final int stakesToInfuse;
	final int stakesToEnchant;
	final int essenceToMake;
	final int carriedLamps;
	final int missingLamps;
	private final boolean[] placed = new boolean[6];
	private final boolean[] defeated = new boolean[6];
	private final IntUnaryOperator owned;
	private final IntUnaryOperator carried;
	private final boolean askedForParchment;
	private final boolean prowOpened;
	private final boolean shortcut;
	private final boolean finished;
	private final int stage;
	private final WorldPoint player;

	GraveyardProgress(Client client, int stage, boolean finished, WorldPoint player, IntUnaryOperator owned, IntUnaryOperator carried)
	{
		this.stage = stage;
		this.finished = finished;
		this.player = player;
		this.owned = owned;
		this.carried = carried;
		parchment = has(ItemID.OLAF2_ULFRIC_NOTE);
		askedForParchment = flag(client, VarbitID.GRAVEYARD_RETRIEVE_PARCHMENT);
		prowOpened = flag(client, VarbitID.GRAVEYARD_STAGING_DOOR_UNBLOCKED);
		shortcut = flag(client, VarbitID.GRAVEYARD_SHORTCUT_UNLOCKED);
		eliteDiary = flag(client, VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE);
		ownBoat = stage >= 14 && !flag(client, VarbitID.GRAVEYARD_VOLF_BOAT);
		onBoat = stage >= 14 && flag(client, VarbitID.SAILING_BOARDED_BOAT);
		var accessibleTools = weissmere(player) || inCave(player) ? carried : owned;
		needsAxe = ItemCollections.AXES.getItems().stream().noneMatch(id -> accessibleTools.applyAsInt(id) > 0);
		usesAstral = LunarTravel.island(player) || !inFireAltar(player)
			&& ItemCollections.FIRE_ALTAR.getItems().stream().noneMatch(this::has)
			&& (eliteDiary || has(ItemID.LUNAR_SEAL_OF_PASSAGE));

		int planted = stage >= 58 || finished ? 7 : stage >= 56 ? 6 : 0;
		for (int i = 0; i < STAKED.length; i++)
		{
			placed[i] = stage >= 56 || flag(client, STAKED[i]);
			defeated[i] = flag(client, CAPTAINS[i]);
			if (stage < 56 && !finished && placed[i]) planted++;
		}
		remainingStakes = 7 - planted;
		stakesToEnchant = Math.max(0, remainingStakes - owned.applyAsInt(ItemID.GRAVEYARD_ENCHANTED_STAKE));
		stakesToInfuse = Math.max(0, stakesToEnchant - owned.applyAsInt(ItemID.GRAVEYARD_INFUSED_STAKE));
		stakesToCarve = Math.max(0, stakesToInfuse - owned.applyAsInt(ItemID.GRAVEYARD_BASIC_STAKE));
		essenceToMake = Math.max(0, ESSENCE_PER_STAKE * stakesToInfuse - owned.applyAsInt(ItemID.GRAVEYARD_SOUL_ESSENCE));

		int availableLamps = 2 - Math.min(2, Math.max(0, client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS)));
		carriedLamps = Math.min(availableLamps, carried.applyAsInt(ItemID.GRAVEYARD_REWARD_LAMP));
		missingLamps = availableLamps - carriedLamps;
	}

	private static boolean flag(Client client, int id)
	{
		return client.getVarbitValue(id) > 0;
	}

	private boolean has(int id)
	{
		return owned.applyAsInt(id) > 0;
	}

	List<Stop> remaining()
	{
		if (finished) return rewards();
		var route = new ArrayList<Stop>();
		if (stage < 8) addParchmentTrip(route);
		if (stage < 14) route.add(GY_VOLF);
		if (stage < 23) addFirstVisit(route);
		if (stage >= 23 && stage < 26) route.add(GY_FIRST_RETURN);
		if (stage < 28) route.add(GY_BRUNDT);
		boolean resupply = stage >= 43 && stage < 60 && stakesToEnchant > 0;
		if (resupply && (weissmere(player) || inCave(player))) route.add(GY_EVAC);
		if (stage < 60) addPreparation(route);
		if (stage < 60) addSecondVisit(route, resupply);
		if (stage < 62 && (stage < 60 || weissmere(player) || inCave(player))) route.add(GY_RETURN);
		if (stage < 62) route.add(GY_REPORT);
		if (stage < 64) route.add(GY_BARD);
		if (stage < 66)
		{
			if (!vision(player)) route.add(GY_MEMORIAL);
			route.add(GY_VISION);
		}
		route.add(GY_FINISH);
		route.add(GY_CLAIM);
		route.add(GY_LAMP);
		return route;
	}

	private void addParchmentTrip(List<Stop> route)
	{
		if (stage < 3 || stage == 4) route.add(GY_START);
		if (parchment)
		{
			if (stage == 3) route.add(GY_OLAF);
			return;
		}
		if (!OlafsQuestProgress.inCave(player)) route.add(GY_DIG);
		if (!OlafsQuestProgress.atWreck(player))
		{
			var available = OlafsQuestProgress.inCave(player) ? carried : owned;
			boolean beyondWall = OlafsQuestProgress.beyondWall(player);
			if (OlafsQuestProgress.KEYS.stream().noneMatch(key -> available.applyAsInt(key) > 0))
				route.add(beyondWall ? GY_COAST_KEY : GY_KEY);
			if (!beyondWall) route.add(GY_WALL);
			route.add(GY_GATE);
		}
		route.add(GY_PARCHMENT);
		if (stage < 6 || !askedForParchment) route.add(GY_OLAF);
	}

	private void addFirstVisit(List<Stop> route)
	{
		if (stage < 17 || !weissmere(player) || onBoat)
		{
			if (!onBoat) route.add(GY_BOARD);
			route.add(GY_SAIL);
		}
		if (stage < 19 && !prowOpened)
		{
			if (needsAxe) route.add(GY_AXE);
			route.add(GY_PROW);
		}
		if (stage < 18) route.add(GY_INTRO);
		if (stage < 19)
		{
			if (!has(ItemID.GRAVEYARD_LOGBOOK_STORMBROW_SHUT)) route.add(GY_CHEST);
			route.add(GY_SHOW);
		}
		if (stage < 20 || !weissmere(player))
		{
			if (!has(ItemID.SAILING_CHARTING_SPYGLASS)) route.add(GY_SPY);
			route.add(GY_MAST);
		}
		route.add(GY_MINIONS);
	}

	private void addPreparation(List<Stop> route)
	{
		boolean enchantedLog = has(ItemID.GRAVEYARD_LOGBOOK_STORMBROW_ENCHANTED);
		if (stage >= 28 && (stage < 36 || stakesToEnchant > 0) && !enchantedLog && !has(ItemID.GRAVEYARD_LOGBOOK_STORMBROW))
			route.add(GY_LOG_REPLACE);
		if (stage < 30) route.add(GY_READ);
		if (stage < 32) route.add(GY_REPORT_LOG);
		if (stage < 36) route.add(GY_FOSS);
		if (stage >= 36 && stakesToEnchant > 0 && !enchantedLog) route.add(GY_ENCHANT_LOG);
		if (stakesToCarve > 0) route.add(GY_CARVE);
		int ready = stakesReadyAtAltar();
		if (ready > 0) route.add(usesAstral ? GY_ASTRAL : GY_FIRE);
		if (essenceToMake > 0) route.add(GY_ESSENCE);
		if (stakesToInfuse > 0 && ready == 0) route.add(usesAstral ? GY_ASTRAL : GY_FIRE);
		if (stakesToEnchant > 0) route.add(GY_ENCHANT);
		if (stage < 43) route.add(GY_SHOW_STAKES);
	}

	int stakesReadyAtAltar()
	{
		if (player == null || !(inFireAltar(player) || player.distanceTo(GY_ASTRAL.destination) <= 4)) return 0;
		return Math.min(stakesToInfuse, Math.min(carried.applyAsInt(ItemID.GRAVEYARD_BASIC_STAKE),
			carried.applyAsInt(ItemID.GRAVEYARD_SOUL_ESSENCE) / ESSENCE_PER_STAKE));
	}

	private void addSecondVisit(List<Stop> route, boolean resupply)
	{
		if (stage < 47 || resupply || !weissmere(player) && !inCave(player)) route.add(GY_WARBAND);
		boolean needsShortcut = !shortcut && stage < 56 && (resupply || !inCave(player));
		if (stage >= 23 && needsShortcut && needsAxe) route.add(GY_AXE);
		for (int i = 0; i < 3; i++)
			if (!placed[i]) route.add(ECHOES.get(i));
		if (needsShortcut) route.add(GY_SHORTCUT);
		if (resupply || !inCave(player)) route.add(GY_CAVE);
		for (int i = 3; i < placed.length; i++)
			if (!placed[i]) route.add(ECHOES.get(i));
		if (stage < 58) route.add(GY_STAKE_7);
		route.add(GY_BOSS);
	}

	List<Stop> rewards()
	{
		if (missingLamps > 0) return List.of(GY_CLAIM, GY_LAMP);
		return carriedLamps > 0 ? List.of(GY_LAMP) : List.of();
	}

	boolean captainDefeated(Stop stop)
	{
		int index = ECHOES.indexOf(stop);
		return index >= 0 && defeated[index];
	}

	static boolean weissmere(WorldPoint point)
	{
		return point != null && point.getRegionID() == 11070;
	}

	static boolean inCave(WorldPoint point)
	{
		return point != null && CAVE_REGIONS.contains(point.getRegionID());
	}

	static boolean vision(WorldPoint point)
	{
		return point != null && point.getRegionID() == 5220;
	}

	static boolean inFireAltar(WorldPoint point)
	{
		return point != null && point.getRegionID() == 10315;
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inCave(point)) return GY_CAVE.destination;
		if (vision(point)) return GY_MEMORIAL.destination;
		return point;
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null || weissmere(from) == weissmere(to)) return null;
		return weissmere(from)
			? new TravelLeg(GY_RETURN.destination, GY_WARBAND.destination, "Weissmere dock",
				"Ask the Fremennik warrior to sail back to Rellekka.", "Sail back to Rellekka", 35)
			: new TravelLeg(GY_WARBAND.destination, GY_SAIL.destination, "Rellekka long dock",
				"Take the expedition boat to Weissmere.", "Sail to Weissmere", 55);
	}
}
