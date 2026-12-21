package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Reads the colony's independent job counters so an interrupted visit can resume. */
final class SwanSongProgress
{
	static final WorldPoint WIZARDS_GUILD = new WorldPoint(2594, 3085, 0);
	private static final List<Integer> WALL_FLAGS = List.of(VarbitID.SWANSONG_WALL_1, VarbitID.SWANSONG_WALL_2,
		VarbitID.SWANSONG_WALL_3, VarbitID.SWANSONG_WALL_4, VarbitID.SWANSONG_WALL_5);
	static final List<Integer> LOGS = List.of(ItemID.LOGS, ItemID.OAK_LOGS, ItemID.WILLOW_LOGS,
		ItemID.MAPLE_LOGS, ItemID.YEW_LOGS, ItemID.MAGIC_LOGS, ItemID.TEAK_LOGS, ItemID.MAHOGANY_LOGS, ItemID.REDWOOD_LOGS);
	static final int AIRTIGHT_POT = ItemID.FAVOUR_AIRTIGHT_POT;

	final int phase;
	final int franklin;
	final int walls;
	final int fish;
	final int bones;
	final boolean fireboxLoaded;
	final boolean recoveringSeeds;
	private final int arnold;
	private final WorldPoint player;
	private final IntUnaryOperator owned;
	private final boolean knownStores;

	SwanSongProgress(Client client, WorldPoint player, int phase, TripSupplies.Snapshot items, IntUnaryOperator owned)
	{
		this.player = player;
		this.phase = phase;
		this.owned = owned;
		knownStores = items != null && (!items.bankAccess || items.bank.isPresent());
		franklin = client.getVarbitValue(VarbitID.SWANSONG_FRANKLIN);
		arnold = client.getVarbitValue(VarbitID.SWANSONG_ARNOLD);
		walls = (int) WALL_FLAGS.stream().filter(flag -> client.getVarbitValue(flag) == 0).count();
		fish = Math.min(5, Math.max(0, 6 - arnold));
		bones = Math.min(7, Math.max(0, 7 - client.getVarbitValue(VarbitID.SWANSONG_BONES)));
		fireboxLoaded = franklin >= 2;
		recoveringSeeds = phase == 140 && knownStores && owned.applyAsInt(ItemID.SWAN_ARMY) == 0;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase < 10) route.add(SWAN_START);
		if (phase < 30) route.add(SWAN_RUNES);
		if (phase < 50) route.add(SWAN_MEET);
		if (phase < 55) route.add(SWAN_AMBUSH);
		if (phase < 70) route.add(SWAN_HERMAN);
		if (phase < 80) colonyJobs(route);
		if (phase < 90) route.add(SWAN_TASKS);
		if (phase < 100) route.add(SWAN_FRUMSCONE);
		if (phase < 120) route.add(SWAN_MORTIFER);
		boolean missingApron = knownStores && owned.applyAsInt(ItemID.BROWN_APRON) == 0;
		if (phase < 130)
		{
			if (phase == 120 && missingApron) route.add(SWAN_APRON);
			route.add(SWAN_CRAFTER);
		}
		if (phase < 140 || recoveringSeeds)
		{
			if (owned.applyAsInt(AIRTIGHT_POT) == 0)
			{
				if (owned.applyAsInt(ItemID.POT_EMPTY) == 0 || owned.applyAsInt(ItemID.POTLID) == 0)
				{
					if (phase >= 130 && missingApron && !insideCraftingGuild(player)) route.add(SWAN_APRON);
					route.add(SWAN_POTTERY);
				}
				route.add(SWAN_SEAL);
			}
			route.add(recoveringSeeds ? SWAN_REPLACE_SEEDS : SWAN_SEEDS);
		}
		if (phase < 150) route.add(SWAN_ARMY);
		if (phase < 170) route.add(SWAN_READY);
		if (phase < 180) route.add(SWAN_QUEEN);
		route.add(SWAN_FINISH);
		return route;
	}

	private void colonyJobs(List<Stop> route)
	{
		// Both jobs can be done independently. Follow the guide's wall-first order if both are unfinished.
		if (franklin == 0) route.add(SWAN_FRANKLIN);
		if (franklin < 4 && walls > 0)
		{
			if (franklin < 3) route.add(SWAN_FIREBOX);
			if (owned.applyAsInt(ItemID.IRON_SHEET) < walls) route.add(SWAN_PRESS);
			route.add(SWAN_WALL);
		}
		if (franklin < 4) route.add(SWAN_WALL_REPORT);
		if (arnold == 0) route.add(SWAN_ARNOLD);
		int needCooked = fish - owned.applyAsInt(ItemID.SWAN_MONKFISH);
		if (needCooked > 0)
		{
			if (needCooked > owned.applyAsInt(ItemID.SWAN_RAW_MONKFISH)) route.add(SWAN_FISH);
			route.add(SWAN_COOK);
		}
		if (fish > 0) route.add(SWAN_FEED);
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.SWAN_FIREBOX: return Map.of(Skill.FIREMAKING, 42);
			case CheckpointId.SWAN_PRESS: return Map.of(Skill.SMITHING, 45);
			case CheckpointId.SWAN_FISH: return Map.of(Skill.FISHING, 62);
			case CheckpointId.SWAN_COOK: return Map.of(Skill.COOKING, 62);
			case CheckpointId.SWAN_FRUMSCONE: return Map.of(Skill.MAGIC, 66);
			case CheckpointId.SWAN_CRAFTER: case CheckpointId.SWAN_POTTERY: return Map.of(Skill.CRAFTING, 40);
			default: return Map.of();
		}
	}

	static boolean insideColony(WorldPoint point)
	{
		return LunarProgress.in(point, 2303, 3653, 2361, 3711);
	}

	static boolean inBasement(WorldPoint point)
	{
		return LunarProgress.in(point, 2582, 9484, 2594, 9489);
	}

	private static boolean insideCraftingGuild(WorldPoint point)
	{
		return LunarProgress.in(point, 2929, 3283, 2939, 3296);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inBasement(point) ? WIZARDS_GUILD : point;
	}

	boolean staysInside(Stop stop)
	{
		return insideColony(player) && insideColony(stop.destination) || inBasement(player) && stop == SWAN_FRUMSCONE;
	}

	WorldPoint approach(Stop stop)
	{
		return insideColony(stop.destination) && !insideColony(player) ? SWAN_START.destination : surface(stop.destination);
	}
}
