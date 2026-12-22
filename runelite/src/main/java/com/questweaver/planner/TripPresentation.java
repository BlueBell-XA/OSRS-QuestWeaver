package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;
import lombok.Value;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;

/** Immutable sidebar data transferred from the client thread to Swing. */
@Value
@AllArgsConstructor
class TripPresentation
{
	enum Phase { DISCONNECTED, PLANNING, GUIDING, PAUSED, BLOCKED, COMPLETE, SKIPPED }
	enum RouteState { CURRENT, UPCOMING, SKIPPED, PENDING, LOCKED }
	enum BankState { UNCHECKED, REMEMBERED, LOADING, LIVE, UNAVAILABLE }

	String profile;
	Phase phase;
	String notice;
	CurrentAction current;
	List<RouteStop> route;
	Packing packing;
	/** Null until the character, inventory and route are known. */
	CapeRewards.Plan rewards;
	boolean active;
	boolean canRestore;
	boolean needsConfirmation;
	boolean saveFailed;
	List<QuestLampPlan.Recommendation> lampRecommendations;
	QuestPointProgress questPoints;
	Set<Skill> preferredRewardSkills;

	@Value
	static class QuestPointProgress
	{
		int observed;
		int maximum;
	}

	TripPresentation(String profile, Phase phase, String notice, CurrentAction current, List<RouteStop> route,
		Packing packing, CapeRewards.Plan rewards, boolean active, boolean canRestore, boolean needsConfirmation, boolean saveFailed)
	{
		this(profile, phase, notice, current, route, packing, rewards, active, canRestore, needsConfirmation,
			saveFailed, List.of(), null, Set.of());
	}

	static TripPresentation disconnected(String message)
	{
		return new TripPresentation(null, Phase.DISCONNECTED, message, null, List.of(), null, null,
			false, false, false, false);
	}

	static List<RouteStop> route(List<List<Stop>> chains, List<Stop> remaining, Set<Stop> skipped)
	{
		return route(chains, remaining, skipped, Map.of());
	}

	static List<RouteStop> route(List<List<Stop>> chains, List<Stop> remaining, Set<Stop> skipped, Map<Stop, String> gated)
	{
		var live = new LinkedHashSet<Stop>();
		chains.forEach(live::addAll);
		var scheduled = new HashSet<>(remaining);
		var route = new ArrayList<RouteStop>();
		var last = new EnumMap<QuestHelperQuest, Stop>(QuestHelperQuest.class);
		remaining.forEach(stop -> last.put(stop.quest, stop));
		// A quest with skipped, waiting or locked steps does not end on this route.
		Stream.concat(live.stream(), gated.keySet().stream()).filter(stop -> !scheduled.contains(stop))
			.forEach(stop -> last.remove(stop.quest));
		// Absent checkpoints may be branches or skipped by observed state. Show only the remaining route.
		for (Stop stop : remaining)
		{
			route.add(new RouteStop(stop.quest, stop.title,
				stop == remaining.get(0) ? RouteState.CURRENT : RouteState.UPCOMING, last.get(stop.quest) == stop));
		}
		for (Stop stop : live)
		{
			if (!scheduled.contains(stop) && !gated.containsKey(stop))
			{
				route.add(new RouteStop(stop.quest, stop.title,
					skipped.contains(stop) ? RouteState.SKIPPED : RouteState.PENDING));
			}
		}
		var shownReasons = new EnumMap<QuestHelperQuest, Set<String>>(QuestHelperQuest.class);
		for (var blocked : gated.entrySet())
		{
			Stop stop = blocked.getKey();
			String reason = blocked.getValue();
			// A gate often blocks a whole chain. One row per reason keeps the first affected checkpoint visible.
			if (!scheduled.contains(stop) && shownReasons.computeIfAbsent(stop.quest, quest -> new HashSet<>()).add(reason))
				route.add(new RouteStop(stop.quest, stop.title + " · " + reason, RouteState.LOCKED));
		}
		return List.copyOf(route);
	}

	@Value
	static class CurrentAction
	{
		QuestHelperQuest quest;
		String instruction;
		String location;
		String activity;

		CurrentAction(QuestHelperQuest quest, String instruction, String location)
		{
			this(quest, instruction, location, null);
		}

		CurrentAction(QuestHelperQuest quest, String instruction, String location, String activity)
		{
			this.quest = quest;
			this.instruction = instruction;
			this.location = location;
			this.activity = activity;
		}

		String title()
		{
			return activity != null ? activity : quest == null ? "Quest point cape" : quest.getName();
		}

		boolean isCheckpoint()
		{
			return quest != null && activity == null;
		}
	}

	@Value
	static class RouteStop
	{
		QuestHelperQuest quest;
		String title;
		RouteState state;
		/** Whether the quest is finished after this step. */
		boolean questEnd;

		RouteStop(QuestHelperQuest quest, String title, RouteState state)
		{
			this(quest, title, state, false);
		}

		RouteStop(QuestHelperQuest quest, String title, RouteState state, boolean questEnd)
		{
			this.quest = quest;
			this.title = title;
			this.state = state;
			this.questEnd = questEnd;
		}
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
		if (stop.quest == QuestHelperQuest.RUNE_MYSTERIES)
		{
			var surface = new WorldPoint(point.getX(), point.getY(), 0);
			if (surface.distanceTo2D(LumbridgeTrip.TOWER) < 10 || point.getY() >= 9553 && point.getY() <= 9582)
			{
				return "Wizards' Tower";
			}
			if (surface.distanceTo2D(LumbridgeTrip.AUBURY) < 10)
			{
				return "South-east Varrock rune shop";
			}
			return "Lumbridge Castle";
		}
		if (stop.quest == QuestHelperQuest.COOKS_ASSISTANT && LumbridgeTrip.inCastleCellar(point))
		{
			return "Lumbridge Castle cellar";
		}
		if (stop.quest == QuestHelperQuest.X_MARKS_THE_SPOT)
		{
			return point.distanceTo2D(Stop.DIG_AT_MARKET.destination) < 10 ? Stop.DIG_AT_MARKET.location : stop.location;
		}
		if (RunecraftRoute.isRunecraftContinuation(stop))
		{
			return RunecraftRoute.location(stop, point);
		}
		if (KourendRoute.supports(stop))
		{
			return point.distanceTo2D(LumbridgeTrip.PISCARILIUS_DOCK) < 12 ? "Port Piscarilius docks" : stop.location;
		}
		if (stop.quest == QuestHelperQuest.LOST_CITY)
		{
			if (RegionalRoute.entranaDungeon(point)) return "Entrana dungeon";
			if (RegionalRoute.entranaIsland(point)) return "Entrana";
		}
		if (HouseRoute.supports(stop) || KingdomRoute.supports(stop) || GnomeRoute.supports(stop) || RegionalRoute.supports(stop))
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
