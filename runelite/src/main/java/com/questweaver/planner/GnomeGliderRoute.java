package com.questweaver.planner;

import net.runelite.api.coords.WorldPoint;

/** The two public glider stops used to visit and leave the Karamja Shipyard. */
final class GnomeGliderRoute
{
	private static final WorldPoint GRAND_TREE = new WorldPoint(2465, 3501, 3);
	private static final WorldPoint GANDIUS = new WorldPoint(2972, 2965, 0);
	private static final int FLIGHT_ALLOWANCE = 30;

	private GnomeGliderRoute() {}

	static TravelLeg best(WorldPoint start, WorldPoint end, boolean grandComplete)
	{
		if (!grandComplete || start == null || end == null)
		{
			return null;
		}
		if (KaramjaTravel.island(start) && mainland(end))
		{
			return new TravelLeg(GANDIUS, GRAND_TREE, "Gandius glider",
				"Ask Captain Klemfoodle to fly to Ta Quir Priw (Grand Tree).",
				"Fly with Captain Klemfoodle to the Grand Tree.", FLIGHT_ALLOWANCE);
		}
		if (mainland(start) && KaramjaTravel.island(end))
		{
			return new TravelLeg(GRAND_TREE, GANDIUS, "Grand Tree top-floor glider",
				"Climb to the top floor and ask Captain Errdo to fly to Gandius (Karamja).",
				"Fly with Captain Errdo to Gandius.", FLIGHT_ALLOWANCE);
		}
		return null;
	}

	private static boolean mainland(WorldPoint point)
	{
		return point.getX() >= 2300 && point.getX() <= 3650 && point.getY() >= 3150 && point.getY() <= 3990
			&& !KaramjaTravel.island(point);
	}
}
