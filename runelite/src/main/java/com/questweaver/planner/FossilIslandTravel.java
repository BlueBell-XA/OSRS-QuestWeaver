package com.questweaver.planner;

import net.runelite.api.coords.WorldPoint;

final class FossilIslandTravel
{
	static final WorldPoint DIGSITE = new WorldPoint(3362, 3445, 0);
	static final WorldPoint CAMP = new WorldPoint(3724, 3807, 0);

	private FossilIslandTravel() {}

	static boolean onIsland(WorldPoint point)
	{
		return point != null && point.getX() >= 3620 && point.getX() < 3840
			&& point.getY() >= 3712 && point.getY() < 3904;
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null || onIsland(from) == onIsland(to)) return null;
		return onIsland(from)
			? new TravelLeg(CAMP, DIGSITE, "Fossil Island rowboat", "Use Quick-travel on the rowboat next to Museum Camp to return to the Digsite.",
				"Take the rowboat to the Digsite", 20)
			: new TravelLeg(DIGSITE, CAMP, "Digsite barge", "Use Quick-travel on the guard at the Digsite barge for Fossil Island.",
				"Take the barge to Fossil Island", 20);
	}
}
