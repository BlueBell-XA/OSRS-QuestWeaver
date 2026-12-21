package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class MountainDaughterProgress
{
	static final List<Stop> PEACE = List.of(MD_SVIDI, MD_BRUNDT, MD_ROCK, MD_GUARANTEE, MD_DELIVER);
	static final List<Stop> FOOD = List.of(MD_FRUIT, MD_PEEL, MD_SEED);
	static final List<Integer> GLOVES = List.of(ItemID.LEATHER_GLOVES, ItemID.FEROCIOUS_GLOVES, ItemID.GRACEFUL_GLOVES,
		ItemID.GRANITE_GLOVES, ItemID.HUNDRED_GAUNTLETS_LEVEL_1, ItemID.HUNDRED_GAUNTLETS_LEVEL_2,
		ItemID.HUNDRED_GAUNTLETS_LEVEL_3, ItemID.HUNDRED_GAUNTLETS_LEVEL_4, ItemID.HUNDRED_GAUNTLETS_LEVEL_5,
		ItemID.HUNDRED_GAUNTLETS_LEVEL_6, ItemID.HUNDRED_GAUNTLETS_LEVEL_7, ItemID.HUNDRED_GAUNTLETS_LEVEL_8,
		ItemID.HUNDRED_GAUNTLETS_LEVEL_9, ItemID.HUNDRED_GAUNTLETS_LEVEL_10);
	static final List<Integer> POLES = poleItems();
	static final List<Integer> PLANKS = List.of(ItemID.WOODPLANK, ItemID.PLANK_OAK, ItemID.PLANK_TEAK, ItemID.PLANK_MAHOGANY);
	private final WorldPoint player;
	private final IntUnaryOperator owned;
	private final int diplomacy;
	private final int food;
	private final boolean peaceReported;
	private final boolean mudApplied;
	private final boolean buried;

	MountainDaughterProgress(Client client, WorldPoint player, IntUnaryOperator owned)
	{
		this.player = player;
		this.owned = owned;
		diplomacy = client.getVarbitValue(VarbitID.MDAUGHTER_RELATIONS_VAR);
		food = client.getVarbitValue(VarbitID.MDAUGHTER_FOOD_VAR);
		peaceReported = client.getVarbitValue(VarbitID.MDAUGHTER_HAMAL_RELATIONS_DONE) == 1;
		mudApplied = client.getVarbitValue(VarbitID.MDAUGHTER_MUD_VAR) == 1;
		buried = client.getVarbitValue(VarbitID.MDAUGHTER_BURIAL_STATE) == 1;
	}

	private static List<Integer> poleItems()
	{
		var accepted = new LinkedHashSet<>(List.of(ItemID.MDAUGHTER_STICK, ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF,
			ItemID.PLAINSTAFF, ItemID.BATTLESTAFF));
		accepted.addAll(ItemCollections.AIR_STAFF.getItems());
		accepted.addAll(ItemCollections.WATER_STAFF.getItems());
		accepted.addAll(ItemCollections.EARTH_STAFF.getItems());
		accepted.addAll(ItemCollections.FIRE_STAFF.getItems());
		return List.copyOf(accepted);
	}

	List<Stop> remaining(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage == 0)
		{
			if (!inCamp(player)) route.add(MD_ENTER);
			route.add(MD_HAMAL);
		}
		if (stage <= 10)
		{
			addFirstLakeCrossing(route, stage == 10 ? lakeIsland(player) : 0);
			route.add(MD_SPIRIT);
		}
		if (stage <= 20)
		{
			if ((diplomacy < 60 || food < 20 || !peaceReported) && (stage < 20 || lakeIsland(player) == 3)) route.add(MD_LEAVE);
			if (diplomacy < 10) route.add(MD_REQUESTS);
			if (food < 10) route.add(MD_JOKUL);

			if (!peaceReported)
			{
				if (diplomacy < 20) route.add(MD_SVIDI);
				if (diplomacy < 30) route.add(MD_BRUNDT);
				if (diplomacy < 40 && !has(ItemID.MDAUGHTER_HALF_ROCK)) route.add(MD_ROCK);
				if (diplomacy < 50 && !has(ItemID.MDAUGHTER_SAFETY_GUARANTEE)) route.add(MD_GUARANTEE);
				if (diplomacy < 60) route.add(MD_DELIVER);
			}
			if (food < 20)
			{
				if (!has(ItemID.MDAUGHTER_WHITE_PEARL_SEED))
				{
					if (!has(ItemID.MDAUGHTER_WHITE_PEARL_FRUIT)) route.add(MD_FRUIT);
					route.add(MD_PEEL);
				}
				route.add(MD_SEED);
			}
			if (!peaceReported) route.add(MD_REPORT);
			route.add(MD_POOL_BACK);
		}
		if (stage < 50 || stage <= 60 && !buried && !has(ItemID.MDAUGHTER_DAUGHTER_CORPSE))
		{
			if (stage < 30 || stage == 30 && lakeIsland(player) == 3) route.add(MD_NORTH_EXIT);
			if (!inCave(player)) route.add(MD_CAVE);
			if (stage < 40) route.add(MD_KENDAL);
			if (stage < 50) route.add(MD_FIGHT);
			route.add(MD_CORPSE);
		}
		if (stage < 60) route.add(MD_BODY_REPORT);
		if (stonesNeeded() > 0)
		{
			if (buried && lakeIsland() == 3) route.add(MD_LEAVE);
			route.add(MD_STONES);
		}
		if (!buried)
		{
			if (!has(ItemID.MDAUGHTER_NECKLACE)) route.add(MD_NECKLACE);
			route.add(MD_BURY);
		}
		route.add(MD_FINISH);
		return route;
	}

	private void addFirstLakeCrossing(List<Stop> route, int island)
	{
		if (island == 0)
		{
			if (!mudApplied && !has(ItemID.MDAUGHTER_MUD) && !has(ItemID.SWAMPPASTE)) route.add(MD_MUD);
			if (POLES.stream().noneMatch(this::has)) route.add(MD_POLE);
			route.add(MD_TREE);
		}
		if (island <= 1) route.add(MD_VAULT);
		if (island <= 2) route.add(MD_BRIDGE);
	}

	private boolean has(int item)
	{
		return owned.applyAsInt(item) > 0;
	}

	int stonesNeeded()
	{
		return Math.max(0, 5 - owned.applyAsInt(ItemID.MDAUGHTER_ROCK));
	}

	int lakeIsland()
	{
		return lakeIsland(player);
	}

	Map<Skill, Integer> skills(Stop stop)
	{
		if (stop == MD_ENTER) return Map.of(Skill.AGILITY, 10);
		if (stop == MD_VAULT || (stop == MD_POOL_BACK || stop == MD_BURY || stop == MD_FINISH) && lakeIsland() < 2)
			return Map.of(Skill.AGILITY, 20);
		return Map.of();
	}

	static boolean inCamp(WorldPoint point)
	{
		return within(point, 2758, 2821, 3660, 3664) || within(point, 2767, 2821, 3653, 3712)
			|| within(point, 2751, 2767, 3671, 3712);
	}

	static int lakeIsland(WorldPoint point)
	{
		if (within(point, 2770, 2775, 3681, 3688)) return 1;
		if (within(point, 2770, 2776, 3689, 3694)) return 2;
		if (within(point, 2776, 2787, 3688, 3698)) return 3;
		return 0;
	}

	static boolean inCave(WorldPoint point)
	{
		return within(point, 2746, 2828, 10047, 10118);
	}

	private static boolean within(WorldPoint point, int minX, int maxX, int minY, int maxY)
	{
		return point != null && point.getPlane() == 0 && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
