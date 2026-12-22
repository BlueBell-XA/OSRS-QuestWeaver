package com.questweaver.planner;

import java.util.function.IntPredicate;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

/** Arena observations that distinguish supplies, re-entry and the optional final opponent. */
final class FightArenaProgress
{
	static final WorldPoint LADY = new WorldPoint(2565, 3199, 0);
	static final WorldPoint PRISON = new WorldPoint(2615, 3143, 0);
	static final WorldPoint ENTRANCE = new WorldPoint(2617, 3160, 0);
	static final WorldPoint ARENA = new WorldPoint(2606, 3152, 0);
	final boolean helmet;
	final boolean platebody;
	final boolean brew;
	final boolean keys;
	final boolean inside;
	final boolean cell;

	FightArenaProgress(WorldPoint player, IntPredicate owns)
	{
		helmet = owns.test(ItemID.KHAZARD_HELMET);
		platebody = owns.test(ItemID.KHAZARD_PLATEMAIL);
		brew = owns.test(ItemID.KHALI_BREW);
		keys = owns.test(ItemID.KHAZARD_CELLKEYS);
		cell = insideCell(player);
		inside = insideArena(player);
	}

	static boolean insideArena(WorldPoint point)
	{
		return LunarProgress.in(point, 2583, 3152, 2606, 3170) || insideCell(point);
	}

	private static boolean insideCell(WorldPoint point)
	{
		return LunarProgress.in(point, 2597, 3142, 2601, 3144);
	}
}
