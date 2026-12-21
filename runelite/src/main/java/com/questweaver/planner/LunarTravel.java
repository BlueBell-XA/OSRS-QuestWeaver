package com.questweaver.planner;

import net.runelite.api.coords.WorldPoint;

final class LunarTravel
{
	static final WorldPoint RELLEKKA = new WorldPoint(2620, 3693, 0);
	static final WorldPoint COVE = new WorldPoint(2213, 3795, 0);
	static final WorldPoint CAPTAIN = new WorldPoint(2222, 3796, 2);
	static final WorldPoint DOCK = new WorldPoint(2118, 3894, 0);
	static final WorldPoint BANK = new WorldPoint(2098, 3920, 0);

	private LunarTravel() {}

	static boolean cove(WorldPoint point)
	{
		return LunarProgress.in(point, 2204, 3782, 2240, 3821);
	}

	static boolean island(WorldPoint point)
	{
		return LunarProgress.in(point, 2048, 3841, 2174, 3968);
	}

	static int region(WorldPoint point)
	{
		return island(point) ? 2 : cove(point) ? 1 : 0;
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to, int stage)
	{
		if (stage < 20 || from == null || to == null || region(from) == region(to)) return null;
		if (stage < 125 && (island(from) || island(to))) return null;
		if (island(from))
			return new TravelLeg(DOCK, CAPTAIN, "Lunar Isle dock",
				"Board the Lady Zay and speak to Captain Bentley to return to Pirates’ Cove.", "Sail to Pirates’ Cove", 30);
		if (cove(from))
			return island(to) ? new TravelLeg(CAPTAIN, DOCK, "Lady Zay in Pirates’ Cove",
				"Board the Lady Zay and ask Captain Bentley to sail to Lunar Isle.", "Sail to Lunar Isle", 30)
				: new TravelLeg(COVE, RELLEKKA, "Pirates’ Cove landing", "Descend to the rowboat and travel back with Lokar.",
					"Take Lokar’s rowboat to Rellekka", 24);
		return new TravelLeg(RELLEKKA, COVE, "Rellekka docks", "Ask Lokar Searunner at the western dock to take you to Pirates’ Cove.",
			"Travel with Lokar to Pirates’ Cove", 24);
	}
}
