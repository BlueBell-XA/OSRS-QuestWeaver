package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.PERILOUS_MOON;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import net.runelite.api.coords.WorldPoint;

/** Primio's first crossing and the public landing sites used by these quest routes. */
final class VarlamoreTravel
{
	static final WorldPoint TAL_TEKLAN_BANK = new WorldPoint(1245, 3122, 0);
	private static final WorldPoint VARROCK = new WorldPoint(3281, 3413, 0);
	private static final WorldPoint FORTIS = new WorldPoint(1699, 3141, 0);
	private static final WorldPoint SUNSET_DOCK = new WorldPoint(1514, 2970, 0);
	private static final WorldPoint ALDARIN_DOCK = new WorldPoint(1455, 2968, 0);
	private static final WorldPoint NEYPOTZLI_EXIT = new WorldPoint(1440, 9613, 1);
	private static final WorldPoint NEYPOTZLI_TOWN_ARRIVAL = new WorldPoint(1440, 9602, 1);
	private static final WorldPoint CAM_TORUM_EXIT = new WorldPoint(1440, 9508, 1);
	private static final WorldPoint CAM_TORUM_SURFACE = new WorldPoint(1436, 3131, 0);
	private static final WorldPoint DRAGON_NEST_EXIT = new WorldPoint(1244, 9528, 0);
	private static final WorldPoint DRAGON_NEST_SURFACE = new WorldPoint(1288, 3133, 0);
	private static final WorldPoint TONALI_LIFT = new WorldPoint(1311, 9428, 2);
	private static final WorldPoint TONALI_SURFACE = new WorldPoint(1310, 3103, 0);
	private static final int CROSSING_COST = 45;
	private static final int LOCAL_COST = 16;
	private static final int MIN_SAVING = 12;
	private static final Station CAM_TORUM = new Station("Cam Torum", 1446, 3108);
	private static final List<Station> STATIONS = List.of(new Station("Civitas illa Fortis", 1697, 3140),
		new Station("The Teomat", 1437, 3171), CAM_TORUM,
		new Station("Hunter Guild", 1584, 3055),
		new Station("Auburnvale", 1411, 3361), new Station("Quetzacalli Gorge", 1510, 3222),
		new Station("Aldarin", 1389, 2901), new Station("Tal Teklan", 1226, 3091));

	private VarlamoreTravel() {}

	static TravelLeg leaveInterior(WorldPoint start, WorldPoint end, boolean tonaliUnlocked)
	{
		if (start == null || end == null) return null;
		boolean surface = end.getY() >= 2700 && end.getY() <= 4100;
		if (surface && tonaliUnlocked && LunarProgress.in(start, 1279, 9344, 1345, 9468))
			return new TravelLeg(TONALI_LIFT, TONALI_SURFACE, "Crypt of Tonali lift",
				"Follow the crypt passages to the lift platform. Inspect it if it is inactive, then take it to the surface.",
				"Take the lift to the surface.", 16);
		if (surface && inTalTeklanDragonNest(start))
			return new TravelLeg(DRAGON_NEST_EXIT, DRAGON_NEST_SURFACE, "Tlati dragon nest exit",
				"Leave the dragon nest through the cave entrance.", "Return to the Tlati Rainforest", 5);
		if (start.getPlane() != 1) return null;
		// The town arrival shares the antechamber's map region but lies south of its exit.
		if (inAntechamber(start) && (surface || inCamTorum(end)))
			return new TravelLeg(NEYPOTZLI_EXIT, NEYPOTZLI_TOWN_ARRIVAL, "Neypotzli south exit",
				"Leave Neypotzli through the southern entrance to Cam Torum.", "Return to Cam Torum", 5);
		if (surface && inCamTorum(start))
			return new TravelLeg(CAM_TORUM_EXIT, CAM_TORUM_SURFACE, "Cam Torum south entrance",
				"Use the southern entrance to leave Cam Torum for Ralos’ Rise.", "Return to Ralos’ Rise", 5);
		return null;
	}

	private static boolean inCamTorum(WorldPoint point)
	{
		return point.getPlane() == 1 && point.getX() >= 1378 && point.getX() <= 1524
			&& point.getY() >= 9502 && point.getY() <= NEYPOTZLI_TOWN_ARRIVAL.getY();
	}

	private static boolean inAntechamber(WorldPoint point)
	{
		return point.getPlane() == 1 && point.getRegionID() == 5782 && point.getY() >= NEYPOTZLI_EXIT.getY();
	}

	static boolean inTalTeklanDragonNest(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && point.getRegionID() == 5012;
	}

	static boolean staysInInterior(Stop stop, WorldPoint player)
	{
		if (stop == Stop.EGG_GATHER && inTalTeklanDragonNest(player)) return true;
		if (player == null || !inCamTorum(player) && !inAntechamber(player)) return false;
		// These checkpoints share a surface anchor, but their active guide continues inside the city or ruins.
		if (stop.quest == PERILOUS_MOON)
			return stop != Stop.MOON_START && stop != Stop.MOON_NAGUA && stop != Stop.MOON_REPORT;
		return stop == Stop.DAWN_CAM || stop == Stop.DAWN_GALNA || stop == Stop.DAWN_EYAT || stop == Stop.DAWN_KEYSTONE;
	}

	static TravelLeg best(WorldPoint start, WorldPoint end, boolean entryUnlocked, boolean regionalUnlocked,
		boolean camTorumLanding)
	{
		if (start == null || end == null || !entryUnlocked)
		{
			return null;
		}
		if (onMainland(start) && inVarlamore(end))
		{
			return new TravelLeg(VARROCK, FORTIS, "Varrock east gate",
				"Speak to Regulus Cento or travel with Primio to Civitas illa Fortis.",
				"Fly to Civitas illa Fortis with Primio.", CROSSING_COST);
		}
		if (inVarlamore(start) && (onMainland(end) || KourendRoute.inKourend(end)))
		{
			if (inAldarin(start))
			{
				TravelLeg local = regionalUnlocked ? regional(start, FORTIS, camTorumLanding) : null;
				return local != null ? local : islandBoat(false);
			}
			return new TravelLeg(FORTIS, VARROCK, "Sunrise Palace landing site",
				"Travel with Primio from Civitas illa Fortis to Varrock.",
				"Fly to Varrock with Primio.", CROSSING_COST);
		}
		if (inVarlamore(start) && inVarlamore(end))
		{
			TravelLeg local = regionalUnlocked ? regional(start, end, camTorumLanding) : null;
			if (inAldarin(start) != inAldarin(end))
			{
				TravelLeg boat = islandBoat(inAldarin(end));
				return local != null && local.cost(start, end) < boat.cost(start, end) ? local : boat;
			}
			return local;
		}
		return null;
	}

	private static TravelLeg islandBoat(boolean toAldarin)
	{
		String destination = toAldarin ? "Aldarin" : "Sunset Coast";
		String location = toAldarin ? "Sunset Coast docks" : "Aldarin docks";
		String instruction = "Ask Antonia for the 20-coin boat to " + destination + ".";
		return new TravelLeg(toAldarin ? SUNSET_DOCK : ALDARIN_DOCK, toAldarin ? ALDARIN_DOCK : SUNSET_DOCK,
			location, instruction, instruction, 26, 20);
	}

	static boolean inAldarin(WorldPoint point)
	{
		return point != null && point.getX() >= 1320 && point.getX() <= 1475
			&& point.getY() >= 2800 && point.getY() <= 2978;
	}

	private static TravelLeg regional(WorldPoint start, WorldPoint end, boolean camTorumLanding)
	{
		Station departure = null;
		Station arrival = null;
		int best = start.distanceTo2D(end) - MIN_SAVING;
		for (Station from : STATIONS)
		{
			if (from == CAM_TORUM && !camTorumLanding || inAldarin(start) != inAldarin(from.point))
			{
				continue;
			}
			for (Station to : STATIONS)
			{
				int cost = start.distanceTo2D(from.point) + LOCAL_COST + to.point.distanceTo2D(end);
				if (from != to && (to != CAM_TORUM || camTorumLanding)
					&& inAldarin(end) == inAldarin(to.point) && cost < best)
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
		String location = departure.name + " landing site";
		String instruction = "Travel with Renu from " + departure.name + " to " + arrival.name + ".";
		return new TravelLeg(departure.point, arrival.point, location, instruction, instruction, LOCAL_COST);
	}

	static boolean inVarlamore(WorldPoint point)
	{
		return point != null && point.getX() >= 1040 && point.getX() <= 1870
			&& point.getY() >= 2700 && point.getY() < 3400 && !KourendRoute.atLandsEndDock(point);
	}

	private static boolean onMainland(WorldPoint point)
	{
		return point.getX() >= 2300 && point.getX() <= 3650 && point.getY() >= 3110 && point.getY() <= 4020;
	}

	private static final class Station
	{
		final String name;
		final WorldPoint point;

		Station(String name, int x, int y)
		{
			this.name = name;
			point = new WorldPoint(x, y, 0);
		}
	}
}
