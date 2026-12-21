package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Live substeps that can advance while the main Song of the Elves quest varbit stays unchanged. */
final class SongProgress
{
	static final WorldPoint AMLODD_FIGURE = new WorldPoint(3051, 4486, 0);
	static final WorldPoint LIBRARY_EXIT = new WorldPoint(2623, 6088, 1);
	static final WorldPoint ELENA_AFTER_ORB = new WorldPoint(2324, 3152, 0);
	private static final WorldPoint TRAHAEARN_CREVICE = new WorldPoint(2341, 9616, 0);
	private static final WorldPoint TRAHAEARN_ROOM = new WorldPoint(2334, 9574, 0);
	private static final List<Integer> WEST_SUPPORT = List.of(VarbitID.SOTE_WEST_FOOD1, VarbitID.SOTE_WEST_FOOD2,
		VarbitID.SOTE_WEST_FOOD3, VarbitID.SOTE_WEST_CHURCH, VarbitID.SOTE_WEST_NURSE, VarbitID.SOTE_WEST_GENERAL_STORE);
	private static final List<Integer> FOOD = List.of(VarbitID.SOTE_WEST_FOOD1, VarbitID.SOTE_WEST_FOOD2, VarbitID.SOTE_WEST_FOOD3);
	private static final List<Integer> HOLES = List.of(VarbitID.SOTE_UPASS_HOLE_1, VarbitID.SOTE_UPASS_HOLE_2, VarbitID.SOTE_UPASS_HOLE_3,
		VarbitID.SOTE_UPASS_HOLE_4, VarbitID.SOTE_UPASS_HOLE_5, VarbitID.SOTE_UPASS_HOLE_6, VarbitID.SOTE_UPASS_HOLE_7);

	private final int stage;
	private final boolean instanced;
	final int foodStoresLeft;
	final int holesLeft;
	final boolean needsTrahaearnTools;
	final boolean clearedTrahaearnWall;
	final boolean canPlantByHand;
	private final boolean westernSupport;
	private final int hefin;
	private final int crwys;
	private final int ithell;
	private final int meilyr;

	SongProgress(Client client, int stage)
	{
		this.stage = stage;
		instanced = client.isInInstancedRegion();
		westernSupport = stage == 40 && WEST_SUPPORT.stream().allMatch(id -> client.getVarbitValue(id) == 1);
		foodStoresLeft = stage == 40 ? (int) FOOD.stream().filter(id -> client.getVarbitValue(id) == 0).count() : 0;
		holesLeft = stage == 167 ? (int) HOLES.stream().filter(id -> client.getVarbitValue(id) != 2).count() : 7;
		int trahaearn = stage == 82 ? client.getVarbitValue(VarbitID.SOTE_TRAH) : 0;
		clearedTrahaearnWall = trahaearn >= 3;
		needsTrahaearnTools = trahaearn < 5;
		canPlantByHand = stage >= 72 && stage <= 76 && client.getVarbitValue(VarbitID.BRUT_FARMING_PLANTING) == 3;
		hefin = stage >= 116 && stage <= 118 ? client.getVarbitValue(VarbitID.SOTE_HEFIN) : 0;
		crwys = stage >= 116 && stage <= 118 ? client.getVarbitValue(VarbitID.SOTE_CRWYS) : 0;
		ithell = stage >= 160 && stage <= 162 ? client.getVarbitValue(VarbitID.SOTE_ITHELL) : 0;
		meilyr = stage >= 160 && stage <= 162 ? client.getVarbitValue(VarbitID.SOTE_MEILYR) : 0;
	}

	List<Stop> remaining(List<Stop> route, IntPredicate owns)
	{
		Stop first;
		switch (stage)
		{
			case 40:
				first = westernSupport ? SONG_EAST : SONG_WEST;
				break;
			case 116:
			case 118:
				first = hefin == 0 || crwys == 0 ? SONG_ELDER_LEADS : hefin < 3 ? SONG_FIND_HEFIN : SONG_FIND_CRWYS;
				break;
			case 128:
				first = owns.test(ItemID.SOTE_ORB) || owns.test(ItemID.SOTE_ORB_OF_LIGHT) ? SONG_ORB_RETURN : SONG_ORB;
				break;
			case 160:
			case 162:
				first = ithellAndMeilyr();
				break;
			case 167:
				first = holesLeft == 0 ? SONG_DEFEND : SONG_HOLES;
				break;
			default:
				return null;
		}
		return route.subList(route.indexOf(first), route.size());
	}

	private Stop ithellAndMeilyr()
	{
		if (ithell == 0 || meilyr == 0) return SONG_ITHELL_CLUE;
		if (ithell == 1) return SONG_SYMBOLS;
		if (ithell == 2) return SONG_STATUE;
		if (ithell == 3) return SONG_ITHELL_TALK;
		switch (meilyr)
		{
			case 1: return SONG_DIG_TYRAS;
			case 2: return SONG_DIG_ZUL;
			case 3: return SONG_DIG_PRIF;
			default: return SONG_MEILYR_FINISH;
		}
	}

	boolean lletyaBattle()
	{
		return stage >= 142 && stage <= 163;
	}

	boolean orbDelivered()
	{
		return stage >= 134;
	}

	static boolean inLibrary(WorldPoint point)
	{
		return inside(point, 2560, 6080, 2740, 6204);
	}

	static boolean inDwarvenCamp(WorldPoint point)
	{
		return inside(point, 2429, 6077, 2499, 6210);
	}

	static boolean inFalls(WorldPoint point)
	{
		return inside(point, 2556, 9861, 2615, 9925);
	}

	static boolean inQuestArea(WorldPoint point)
	{
		return inLibrary(point) || inDwarvenCamp(point)
			|| inside(point, 2564, 9703, 2576, 9715) || inside(point, 2535, 9740, 2546, 9747)
			|| inFalls(point) || inside(point, 2190, 9668, 2210, 9688)
			|| inside(point, 2750, 6070, 2810, 6140) || inside(point, 2882, 6157, 2940, 6194)
			|| inside(point, 3272, 5900, 3330, 5955);
	}

	boolean inCheckpointArea(WorldPoint point)
	{
		return inQuestArea(point) || atAmlodd(point) || trahaearnApproach(point) != null || instanced && inArdougneBattle(point, stage);
	}

	boolean atAmlodd(WorldPoint point)
	{
		return stage == 80 && point != null && point.getPlane() == 0 && inside(point, 3046, 4481, 3055, 4486);
	}

	WorldPoint trahaearnApproach(WorldPoint point)
	{
		if (stage != 82 || point == null || point.getPlane() != 0) return null;
		if (inside(point, 2330, 9572, 2337, 9580)) return TRAHAEARN_ROOM;
		return inside(point, 2311, 9608, 2354, 9637) ? TRAHAEARN_CREVICE : null;
	}

	WorldPoint libraryApproach(WorldPoint player, WorldPoint target)
	{
		// Logging out returns the player to Lletya while the seal progress remains saved.
		if (stage >= 92 && stage < 110 && inLibrary(target) && !inLibrary(player)) return SONG_LIBRARY.destination;
		if (stage == 110 && inLibrary(player)) return LIBRARY_EXIT;
		return target;
	}

	static boolean inArdougneBattle(WorldPoint point, int stage)
	{
		if (stage < 42 || stage >= 56) return false;
		return inside(point, 2509, 3263, 2558, 3334)
			|| inside(point, 2034, 4628, 2045, 4651)
			|| inside(point, 2559, 3256, 2696, 3343);
	}

	static int travelCost(WorldPoint from, WorldPoint to)
	{
		boolean fromLibrary = inLibrary(from);
		boolean toLibrary = inLibrary(to);
		if (fromLibrary != toLibrary)
		{
			WorldPoint outside = fromLibrary ? to : from;
			return outside.distanceTo2D(SONG_LIBRARY.destination) + 45;
		}
		boolean fromCamp = inDwarvenCamp(from);
		if (fromCamp != inDwarvenCamp(to))
		{
			WorldPoint outside = fromCamp ? to : from;
			return outside.distanceTo2D(SONG_CAMP.destination) + 110;
		}
		boolean fromFalls = inFalls(from);
		if (fromFalls != inFalls(to))
		{
			WorldPoint outside = fromFalls ? to : from;
			if (outside.getY() >= 2950 && outside.getY() < 4000)
				return outside.distanceTo2D(SONG_FALLS.destination) + 65;
		}
		return -1;
	}

	private static boolean inside(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
