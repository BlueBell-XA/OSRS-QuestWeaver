package com.questweaver.planner;

import java.util.List;
import net.runelite.api.coords.WorldPoint;

/** The public mainland trees reachable with the two gnome quest unlocks. */
final class SpiritTreeRoute
{
	private enum Tree
	{
		EXCHANGE("Grand Exchange", 3183, 3509, 3185, 3508),
		BATTLEFIELD("Battlefield of Khazard", 2554, 3260, 2555, 3259),
		VILLAGE("Tree Gnome Village", 2540, 3170, 2542, 3170),
		STRONGHOLD("Tree Gnome Stronghold", 2462, 3443, 2461, 3444),
		POISON_WASTE("Poison Waste", 2337, 3111, 2339, 3109);

		final String label;
		final WorldPoint departure;
		final WorldPoint arrival;

		Tree(String label, int x, int y, int arrivalX, int arrivalY)
		{
			this.label = label;
			departure = new WorldPoint(x, y, 0);
			arrival = new WorldPoint(arrivalX, arrivalY, 0);
		}
	}

	private static final List<Tree> TREES = List.of(Tree.values());
	private static final int TRAVEL_ALLOWANCE = 14;
	private static final int MINIMUM_SAVING = 12;

	private SpiritTreeRoute() {}

	static TravelLeg best(WorldPoint start, WorldPoint end, boolean villageComplete, boolean grandComplete)
	{
		return best(start, end, villageComplete, grandComplete, false);
	}

	static TravelLeg best(WorldPoint start, WorldPoint end, boolean villageComplete, boolean grandComplete, boolean poisonWasteTree)
	{
		if (!villageComplete || !mainland(start) || !mainland(end))
		{
			return null;
		}
		int best = start.distanceTo2D(end) - MINIMUM_SAVING;
		Tree departure = null;
		Tree arrival = null;
		for (Tree from : TREES)
		{
			// Entering the maze to reach its tree introduces an approach the straight-line model cannot represent.
			if (from == Tree.STRONGHOLD && !grandComplete || from == Tree.VILLAGE && !inVillage(start)
				|| from == Tree.POISON_WASTE && (!poisonWasteTree || !byPoisonWasteTree(start)))
			{
				continue;
			}
			int approach = start.distanceTo2D(from.departure);
			for (Tree to : TREES)
			{
				int cost = approach + TRAVEL_ALLOWANCE + to.arrival.distanceTo2D(end);
				if (from != to && cost < best && (to != Tree.POISON_WASTE || poisonWasteTree && byPoisonWasteTree(end)))
				{
					best = cost;
					departure = from;
					arrival = to;
				}
			}
		}
		if (departure == null)
		{
			return null;
		}
		String location = departure.label + " spirit tree";
		String action = "Use the " + location + " to travel to " + arrival.label + ".";
		return new TravelLeg(departure.departure, arrival.arrival, location, action, action, TRAVEL_ALLOWANCE);
	}

	private static boolean inVillage(WorldPoint point)
	{
		return point.getX() >= 2514 && point.getX() <= 2542 && point.getY() >= 3158 && point.getY() <= 3175;
	}

	private static boolean mainland(WorldPoint point)
	{
		return point != null && point.getX() >= 2300 && point.getX() <= 3650
			&& (point.getY() >= 3110 || byPoisonWasteTree(point)) && point.getY() <= 3990;
	}

	private static boolean byPoisonWasteTree(WorldPoint point)
	{
		return point.getX() >= 2318 && point.getX() <= 2346 && point.getY() >= 3082 && point.getY() <= 3125;
	}
}
