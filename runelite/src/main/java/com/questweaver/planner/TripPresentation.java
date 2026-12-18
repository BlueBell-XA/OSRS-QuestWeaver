package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.coords.WorldPoint;

/** Immutable sidebar data transferred from the client thread to Swing. */
@Value
class TripPresentation
{
	enum Phase { DISCONNECTED, GUIDING, PAUSED, BLOCKED, COMPLETE, SKIPPED }
	enum RouteState { DONE, CURRENT, UPCOMING, SKIPPED }
	enum BankState { UNCHECKED, STALE, LOADING, LIVE }

	String profile;
	Phase phase;
	String notice;
	CurrentAction current;
	List<RouteStop> route;
	Packing packing;
	SlayerForecast.Forecast forecast;
	boolean active;
	boolean canRestore;
	boolean needsConfirmation;
	boolean slayerLamp;
	boolean saveFailed;

	static TripPresentation disconnected(String message)
	{
		return new TripPresentation(null, Phase.DISCONNECTED, message, null, List.of(), null, null,
			false, false, false, false, false);
	}

	static List<RouteStop> route(List<Stop> live, List<Stop> remaining, int skipped)
	{
		Stop current = remaining.isEmpty() ? null : remaining.get(0);
		return Arrays.stream(Stop.values()).map(stop -> {
			RouteState state = !live.contains(stop) ? RouteState.DONE : stop == current ? RouteState.CURRENT
				: (skipped & stop.skipBit()) != 0 ? RouteState.SKIPPED : RouteState.UPCOMING;
			return new RouteStop(stop.quest, stop.title, state);
		}).collect(Collectors.toUnmodifiableList());
	}

	@Value
	static class CurrentAction
	{
		QuestHelperQuest quest;
		String instruction;
		String location;
	}

	@Value
	static class RouteStop
	{
		QuestHelperQuest quest;
		String title;
		RouteState state;
	}

	@Value
	static class Packing
	{
		TripSupplies.Pack pack;
		BankState bank;
		boolean bankOpen;
		int occupied;
		Integer equipped;
	}

	/** Resolve labels using the guide's target tile, since a stop can send the player away from its hand-in. */
	static String location(Stop stop, WorldPoint point)
	{
		if (point == null)
		{
			return stop.location;
		}
		int x = point.getX();
		int y = point.getY();
		if (y >= 3205 && y <= 3232 && x >= 3200 && x <= 3220)
		{
			return point.getPlane() == 1 ? "Lumbridge Castle · first floor"
				: stop == Stop.HELP_FRED ? "Lumbridge Castle" : "Lumbridge Castle kitchen";
		}
		if (x == 3212 && y == 3246)
		{
			return "Lumbridge General Store";
		}
		if (x >= 3161 && x <= 3171 && y >= 3302 && y <= 3311)
		{
			return "Lumbridge mill" + (point.getPlane() == 0 ? "" : " · floor " + point.getPlane());
		}
		if ((x == 3190 && y == 3273) || (x == 3201 && y == 3268))
		{
			return "Lumbridge farm";
		}
		if (y >= 3268 && y <= 3317 && x >= 3161 && x <= 3201)
		{
			return "Lumbridge farms";
		}
		return "Map target · " + x + ", " + y;
	}
}
