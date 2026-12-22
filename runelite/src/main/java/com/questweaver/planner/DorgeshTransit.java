package com.questweaver.planner;

import net.runelite.api.coords.WorldPoint;

/** Entrances and public connections for Dorgesh-Kaan and its rail service. */
final class DorgeshTransit
{
	static final WorldPoint LUMBRIDGE_CELLAR = new WorldPoint(3209, 3216, 0);
	static final WorldPoint KAZGAR = new WorldPoint(3230, 9610, 0);
	static final WorldPoint MINE_DOOR = new WorldPoint(3317, 9601, 0);
	static final WorldPoint CITY_ENTRY = new WorldPoint(2721, 5360, 0);
	static final WorldPoint CITY_STATION = new WorldPoint(2695, 5277, 1);
	static final WorldPoint CITY_BANK = new WorldPoint(2728, 5358, 0);
	static final WorldPoint KELDAGRIM_STATION = GiantDwarfProgress.CARTS;

	private DorgeshTransit() {}

	static boolean inCity(WorldPoint point)
	{
		return LunarProgress.in(point, 2688, 5248, 2750, 5375);
	}

	static boolean inStation(WorldPoint point)
	{
		return LunarProgress.in(point, 2476, 5527, 2523, 5630);
	}

	static boolean inApproach(WorldPoint point)
	{
		return LunarProgress.in(point, 3208, 9614, 3219, 9625)
			|| LunarProgress.in(point, 3221, 9602, 3308, 9661)
			|| LunarProgress.in(point, 3309, 9600, 3327, 9655)
			|| MINE_DOOR.equals(point);
	}

	static boolean dorgeshSide(WorldPoint point)
	{
		return inCity(point) || inStation(point);
	}

	static WorldPoint cityAnchor(WorldPoint point)
	{
		return inStation(point) ? CITY_STATION : point;
	}

	static TravelLeg rail(WorldPoint from, WorldPoint to, boolean unlocked)
	{
		if (!unlocked) return null;
		if (dorgeshSide(from) && (GiantDwarfProgress.inCity(to) || GiantDwarfProgress.inCaves(to)
			|| BetweenRockProgress.acrossFerry(to)))
			return new TravelLeg(cityAnchor(from).equals(CITY_STATION) ? from : CITY_STATION, KELDAGRIM_STATION,
				"Dorgesh-Kaan railway", "Board the free Keldagrim train and wait for it to depart. Leave the station in Keldagrim.",
				"Take the train to Keldagrim", 50);
		if (GiantDwarfProgress.inCity(from) && dorgeshSide(to))
			return new TravelLeg(KELDAGRIM_STATION, CITY_STATION, "Keldagrim railway",
				"Use the station doorway south-east of the Blast Furnace. Board the free Dorgesh-Kaan train and wait for departure.",
				"Take the train to Dorgesh-Kaan", 50);
		return null;
	}

	static TravelLeg access(WorldPoint from, WorldPoint to, boolean entered)
	{
		if (!entered || from == null || to == null) return null;
		if (dorgeshSide(from) && !dorgeshSide(to))
			return new TravelLeg(inStation(from) ? from : CITY_ENTRY, LUMBRIDGE_CELLAR,
				"Dorgeshuun tunnels", "Leave the city through its north entrance. Ask Mistag to take you to the Lumbridge cellar.",
				"Return to Lumbridge through the mine", 65);

		if (dorgeshSide(to) && !dorgeshSide(from))
		{
			if (LunarProgress.in(from, 3309, 9600, 3327, 9655))
				return new TravelLeg(MINE_DOOR, CITY_ENTRY, "Dorgesh-Kaan mine entrance",
					"Enter Dorgesh-Kaan through the door south of Mistag.", "Enter Dorgesh-Kaan", 12);
			return new TravelLeg(inApproach(from) ? KAZGAR : LUMBRIDGE_CELLAR, CITY_ENTRY, "Dorgeshuun tunnels",
				"Bring a lit light source. Ask Kazgar to take you from the Lumbridge cellar to the mine, then enter the city door south of Mistag.",
				"Reach Dorgesh-Kaan through the mine with a light source", 65);
		}
		return null;
	}
}
