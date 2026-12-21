package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Tracks the occupants of a single cage. Several partial cages cannot satisfy the hand-in. */
final class ScorpionProgress
{
	static final WorldPoint TAVERLEY = new WorldPoint(2884, 3397, 0);
	static final WorldPoint TAVERLEY_LADDER = new WorldPoint(2884, 9797, 0);
	static final WorldPoint THORMAC_LADDER = new WorldPoint(2701, 3408, 0);
	static final int TAVERLEY_SCORPION = 1, OUTPOST_SCORPION = 2, MONASTERY_SCORPION = 4;
	static final List<Integer> CAGES = List.of(ItemID.SCORPIONCAGEEMPTY, ItemID.SCORPIONCAGEA, ItemID.SCORPIONCAGEB,
		ItemID.SCORPIONCAGEAB, ItemID.SCORPIONCAGEC, ItemID.SCORPIONCAGEAC, ItemID.SCORPIONCAGEBC, ItemID.SCORPIONCAGEFULL);
	final int stage, cageMask, agility;
	final boolean dustyKey, keyRing, jailKey, buyKey, inDungeon, inDeep;
	private final WorldPoint player;

	ScorpionProgress(int stage, WorldPoint player, int agility, boolean dustyOnRing, boolean legends,
		IntUnaryOperator owned, IntUnaryOperator carried)
	{
		this.stage = stage;
		this.player = player;
		this.agility = agility;
		inDungeon = dungeon(player);
		inDeep = deep(player);
		keyRing = dustyOnRing && owned.applyAsInt(ItemID.FAVOUR_KEY_RING) > 0;
		dustyKey = keyRing || owned.applyAsInt(ItemID.DUSTY_KEY) > 0;
		jailKey = owned.applyAsInt(ItemID.JAIL_KEY) > 0;
		buyKey = legends && !inDungeon && !jailKey;
		int best = -1;
		for (int mask = 0; mask < CAGES.size(); mask++)
		{
			int item = CAGES.get(mask);
			if (owned.applyAsInt(item) == 0) continue;
			if (best < 0 || Integer.bitCount(mask) > Integer.bitCount(best)
				|| Integer.bitCount(mask) == Integer.bitCount(best)
					&& carried.applyAsInt(item) > carried.applyAsInt(CAGES.get(best))) best = mask;
		}
		cageMask = best;
	}

	boolean caught(int scorpion) { return cageMask >= 0 && (cageMask & scorpion) != 0; }

	List<Stop> opening()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(SCR_START);
		if (stage > 0 && cageMask < 0) stops.add(SCR_CAGE);
		if (stage <= 1) stops.add(SCR_SEER);
		return stops;
	}

	List<Stop> taverley()
	{
		if (caught(TAVERLEY_SCORPION)) return List.of();
		var stops = new ArrayList<Stop>();
		if (!inDungeon && agility < 70 && !dustyKey && buyKey) stops.add(SCR_KEY_SHOP);
		if (!inDungeon) stops.add(SCR_DUNGEON);
		if (!inDeep)
		{
			if (agility >= 80) stops.add(SCR_SPIKES);
			else if (agility >= 70) stops.add(SCR_PIPE);
			else
			{
				if (!dustyKey && (inDungeon || !buyKey))
				{
					if (!jailKey && !in(player, 2928, 9683, 2934, 9689, 0)) stops.add(SCR_JAILER);
					stops.add(SCR_VELRAK);
				}
				stops.add(SCR_DUSTY_GATE);
			}
		}
		if (!in(player, 2874, 9793, 2880, 9798, 0)) stops.add(SCR_WALL);
		stops.add(SCR_TAVERLEY);
		return stops;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<>(opening());
		stops.addAll(taverley());
		if (!caught(MONASTERY_SCORPION)) stops.add(SCR_MONASTERY);
		if (!caught(OUTPOST_SCORPION)) stops.add(SCR_OUTPOST);
		stops.add(SCR_FINISH);
		return stops;
	}

	static boolean dungeon(WorldPoint p)
	{
		return in(p, 2816, 9668, 2973, 9855, 0) || in(p, 2816, 9856, 2880, 9860, 0);
	}

	static boolean deep(WorldPoint p)
	{
		return in(p, 2816, 9760, 2880, 9856, 0) || in(p, 2880, 9760, 2907, 9793, 0)
			|| in(p, 2889, 9793, 2923, 9815, 0) || in(p, 2907, 9772, 2928, 9793, 0);
	}

	static boolean tower(WorldPoint p)
	{
		return p != null && p.getPlane() > 0 && p.getX() >= 2699 && p.getX() <= 2705
			&& p.getY() >= 3402 && p.getY() <= 3408;
	}

	private static boolean in(WorldPoint p, int west, int south, int east, int north, int plane)
	{
		return p != null && p.getPlane() == plane && p.getX() >= west && p.getX() <= east && p.getY() >= south && p.getY() <= north;
	}
}
