package com.questweaver.planner;

import java.util.List;
import net.runelite.api.coords.WorldPoint;

/** Confirmed free rides have no supply cost. The station anchors use the surface arrivals. */
final class MinecartRoute
{
	private static final int RIDE_ALLOWANCE = 60;
	private static final int MIN_SAVING = 12;
	private static final List<Station> STATIONS = List.of(
		new Station("Arceuus", "Loinur", 1670, 3833),
		new Station("Kingstown", "Hordal", 1699, 3660),
		new Station("Lovakengj", "Miriam", 1518, 3733),
		new Station("Mount Quidamortem", "Stuliette", 1255, 3548),
		new Station("Northern Tundras", "Lassin", 1647, 3930),
		new Station("Port Piscarilius", "Raeli", 1761, 3710),
		new Station("Shayzien East", "Mogrim", 1590, 3620)
	);

	private MinecartRoute() {}

	static TravelLeg freeRide(WorldPoint start, WorldPoint end, boolean unlocked)
	{
		if (!unlocked || !KourendRoute.inKourend(start) || !KourendRoute.inKourend(end))
		{
			return null;
		}
		Station bestFrom = null;
		Station bestTo = null;
		int best = start.distanceTo2D(end) - MIN_SAVING;
		for (Station from : STATIONS)
		{
			for (Station to : STATIONS)
			{
				int cost = start.distanceTo2D(from.point) + RIDE_ALLOWANCE + to.point.distanceTo2D(end);
				if (from != to && cost < best)
				{
					best = cost;
					bestFrom = from;
					bestTo = to;
				}
			}
		}
		if (bestFrom == null)
		{
			return null;
		}
		String action = "Take " + bestFrom.conductor + "'s free minecart to " + bestTo.name + ".";
		return new TravelLeg(bestFrom.point, bestTo.point, bestFrom.name + " minecart station", action, action, RIDE_ALLOWANCE);
	}

	private static final class Station
	{
		final String name;
		final String conductor;
		final WorldPoint point;

		Station(String name, String conductor, int x, int y)
		{
			this.name = name;
			this.conductor = conductor;
			this.point = new WorldPoint(x, y, 0);
		}
	}
}
