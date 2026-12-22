package com.questweaver.planner;

import com.questhelper.helpers.quests.clientofkourend.ClientOfKourend.Store;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.QuestState;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static net.runelite.api.QuestState.*;

final class KourendRoute
{
	static final Stop TREASURE_HAND_IN = RETURN_CASKET;
	private static final int FERRY_WALK_EQUIVALENT = 200;
	private static final WorldPoint LANDS_END_DOCK = new WorldPoint(1504, 3399, 0);
	private static final String VEOS_OR_HERBERT = "Veos or Cabin Boy Herbert";
	private static final TravelLeg SARIM_TO_PISCARILIUS = ferryLeg(PORT_SARIM_DOCK, PISCARILIUS_DOCK,
		"Port Sarim north dock", VEOS_OR_HERBERT, "Port Piscarilius");
	private static final TravelLeg SARIM_TO_LANDS_END = ferryLeg(PORT_SARIM_DOCK, LANDS_END_DOCK,
		"Port Sarim north dock", VEOS_OR_HERBERT, "Land's End");
	private static final TravelLeg PISCARILIUS_TO_SARIM = ferryLeg(PISCARILIUS_DOCK, PORT_SARIM_DOCK,
		"Port Piscarilius docks", VEOS_OR_HERBERT, "Port Sarim");
	private static final TravelLeg LANDS_END_TO_SARIM = ferryLeg(LANDS_END_DOCK, PORT_SARIM_DOCK,
		"Land's End docks", "Captain Magoro", "Port Sarim");
	private static final int SWITCH_MARGIN = 18;
	private static final Map<Store, Stop> SHOPS = new EnumMap<>(Map.of(
		Store.PISCARILIUS, KOUREND_PISCARILIUS, Store.ARCEUUS, KOUREND_ARCEUUS,
		Store.LOVAKENGJ, KOUREND_LOVAKENGJ, Store.SHAYZIEN, KOUREND_SHAYZIEN, Store.HOSIDIUS, KOUREND_HOSIDIUS));

	final QuestState state;
	final int progress;
	private final List<Stop> unvisited;
	private final boolean haveTools;

	private KourendRoute(Client client, TripSupplies.Snapshot items)
	{
		var quest = QuestHelperQuest.CLIENT_OF_KOUREND;
		state = quest.getState(client);
		progress = state == IN_PROGRESS ? quest.getVar(client) : 0;
		haveTools = items != null && items.carried(ItemID.VEOS_QUILL) > 0 && items.carried(ItemID.VEOS_SCROLL) > 0;
		unvisited = new ArrayList<>();
		if (state != FINISHED && progress < 2)
		{
			SHOPS.forEach((shop, stop) -> {
				if (state == NOT_STARTED || client.getVarbitValue(shop.readingVarbit) == 0)
				{
					unvisited.add(stop);
				}
			});
		}
	}

	static KourendRoute observe(Client client, TripSupplies.Snapshot items)
	{
		return new KourendRoute(client, items);
	}

	List<List<Stop>> extend(List<List<Stop>> chains, QuestState treasure, WorldPoint player, Stop previous, Set<Stop> skipped)
	{
		if (state == FINISHED)
		{
			return chains;
		}
		var result = new ArrayList<>(chains);
		var course = new ArrayList<Stop>();
		if (treasure != FINISHED)
		{
			var prerequisite = chains.stream().filter(chain -> chain.contains(TREASURE_HAND_IN)).findFirst();
			if (prerequisite.isEmpty())
			{
				return chains;
			}
			course.addAll(prerequisite.get());
			result.remove(prerequisite.get());
		}

		if (state == NOT_STARTED)
		{
			course.add(KOUREND_START);
		}
		if (progress < 2)
		{
			boolean needsTools = !haveTools;
			if (needsTools)
			{
				course.add(KOUREND_QUILL);
			}
			var available = unvisited.stream().filter(stop -> !skipped.contains(stop))
				.collect(java.util.stream.Collectors.toList());
			WorldPoint start = !needsTools && inKourend(player) ? player : PISCARILIUS_DOCK;
			course.addAll(shopTour(available, start, previous));
			if (available.size() < unvisited.size())
			{
				// One skipped shop need not suppress the other conversations. Veos needs all five readings.
				addRemaining(result, List.copyOf(course), skipped);
				return List.copyOf(result);
			}
		}
		if (progress < 4)
		{
			course.add(KOUREND_GET_ORB);
		}
		if (progress < 5)
		{
			course.add(KOUREND_ALTAR);
		}
		course.add(KOUREND_FINISH);
		addRemaining(result, List.copyOf(course), skipped);
		return List.copyOf(result);
	}

	static List<Stop> shopTour(List<Stop> shops, WorldPoint start, Stop previous)
	{
		List<Stop> best = List.of();
		int bestCost = Integer.MAX_VALUE;
		for (Stop stop : shops)
		{
			var remaining = new ArrayList<>(shops);
			remaining.remove(stop);
			var tour = new ArrayList<Stop>();
			tour.add(stop);
			tour.addAll(shopTour(remaining, stop.destination, null));
			int cost = roundTripCost(tour, start);
			if (previous != null && shops.contains(previous) && stop != previous)
			{
				cost += SWITCH_MARGIN;
			}
			if (cost < bestCost)
			{
				best = tour;
				bestCost = cost;
			}
		}
		return List.copyOf(best);
	}

	static int roundTripCost(List<Stop> shops, WorldPoint start)
	{
		int distance = 0;
		for (Stop stop : shops)
		{
			distance += start.distanceTo2D(stop.destination);
			start = stop.destination;
		}
		return distance + start.distanceTo2D(PISCARILIUS_DOCK);
	}

	static Store store(Stop stop)
	{
		for (var shop : SHOPS.entrySet())
		{
			if (shop.getValue() == stop)
			{
				return shop.getKey();
			}
		}
		return null;
	}

	static boolean supports(Stop stop)
	{
		return stop.quest == QuestHelperQuest.CLIENT_OF_KOUREND;
	}

	static boolean inKourend(WorldPoint point)
	{
		return point != null && (point.getX() >= 1200 && point.getX() <= 1950
			&& point.getY() >= 3400 && point.getY() <= 4100 || atLandsEndDock(point));
	}

	static boolean atLandsEndDock(WorldPoint point)
	{
		// The ferry arrives just south of the usual Kourend boundary at y=3400.
		return point.getX() >= 1495 && point.getX() <= 1520 && point.getY() >= 3390 && point.getY() < 3400;
	}

	private static boolean onMainland(WorldPoint point)
	{
		return point != null && (point.getX() >= 2300 && point.getX() <= 3650
			&& point.getY() >= 3000 && point.getY() <= 4000 || MorytaniaRoute.eastOfSalve(point));
	}

	static TravelLeg ferry(WorldPoint start, WorldPoint end)
	{
		TravelLeg piscarilius;
		TravelLeg landsEnd;
		if (onMainland(start) && inKourend(end))
		{
			piscarilius = SARIM_TO_PISCARILIUS;
			landsEnd = SARIM_TO_LANDS_END;
		}
		else if (inKourend(start) && onMainland(end))
		{
			piscarilius = PISCARILIUS_TO_SARIM;
			landsEnd = LANDS_END_TO_SARIM;
		}
		else
		{
			return null;
		}
		// Both sailings have the same estimated ride cost. Keep Piscarilius on ties.
		return landsEnd.cost(start, end) < piscarilius.cost(start, end) ? landsEnd : piscarilius;
	}

	private static TravelLeg ferryLeg(WorldPoint departure, WorldPoint arrival, String location, String operator,
		String destination)
	{
		return new TravelLeg(departure, arrival, location,
			"Speak to " + operator + " at the " + location + " to sail to " + destination + ".",
			"Take the ferry to " + destination + " with " + operator + ".", FERRY_WALK_EQUIVALENT);
	}

	static int travelCost(WorldPoint start, WorldPoint end)
	{
		TravelLeg ferry = ferry(start, end);
		if (ferry != null)
		{
			return ferry.cost(start, end);
		}
		return start.distanceTo2D(end);
	}
}
