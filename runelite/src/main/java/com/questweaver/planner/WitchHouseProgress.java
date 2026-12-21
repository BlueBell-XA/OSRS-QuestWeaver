package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The garden and shed can need re-entry after the witch catches the player, even after the fight. */
final class WitchHouseProgress
{
	private final WorldPoint player;
	private final IntPredicate owns;
	final int phase;

	WitchHouseProgress(WorldPoint player, IntPredicate owns, int phase)
	{
		this.player = player;
		this.owns = owns;
		this.phase = phase;
	}

	List<Stop> remaining()
	{
		if (owns.test(ItemID.BALL)) return List.of(WH_FINISH);
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(WH_START);
		if (!inside(player))
		{
			if (!owns.test(ItemID.WITCHES_DOORKEY)) route.add(WH_KEY);
			route.add(WH_ENTER);
		}
		if (phase < 3)
		{
			if (!owns.test(ItemID.MAGNET)) route.add(WH_MAGNET);
			route.add(WH_MOUSE);
		}
		if (phase < 5) route.add(WH_DIARY);
		if (!shed(player))
		{
			if (!owns.test(ItemID.WITCHES_SHEDKEY)) route.add(WH_FOUNTAIN);
			route.add(WH_SHED);
		}
		if (phase < 6) route.add(WH_EXPERIMENT);
		route.add(WH_BALL);
		route.add(WH_FINISH);
		return route;
	}

	boolean insideFor(Stop stop)
	{
		return inside(player) && stop != WH_START && stop != WH_FINISH;
	}

	static WorldPoint surface(WorldPoint point)
	{
		return LunarProgress.in(point, 2897, 9870, 2909, 9878) ? WH_ENTER.destination : point;
	}

	private static boolean inside(WorldPoint point)
	{
		return LunarProgress.in(point, 2901, 3466, 2907, 3476) || LunarProgress.in(point, 2897, 9870, 2909, 9878)
			|| LunarProgress.in(point, 2900, 3459, 2933, 3465) || LunarProgress.in(point, 2908, 3466, 2933, 3467)
			|| LunarProgress.in(point, 2908, 3467, 2912, 3475) || shed(point);
	}

	private static boolean shed(WorldPoint point)
	{
		return LunarProgress.in(point, 2934, 3459, 2937, 3467);
	}
}
