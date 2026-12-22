package com.questweaver.planner;

import com.questhelper.helpers.quests.hazeelcult.HazeelValves;
import com.questhelper.helpers.quests.hazeelcult.HazeelValves.Valve;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Combines observed branch flags and quest items with the last confirmed valve directions. */
final class HazeelCultProgress
{
	private static final List<Stop> VALVES = List.of(HC_WEST, HC_BRIDGE, HC_EAST, HC_ZOO, HC_MONASTERY);
	private final int phase;
	private final WorldPoint player;
	private final IntPredicate owns;
	private final int valves;
	private final int alomone;
	private final boolean ceril;
	private final boolean usedPoison;
	private final boolean toldCeril;
	private final boolean receivedMark;
	private final boolean spokeToAlomone;
	private final boolean returnedArmour;
	private final boolean exposedJones;
	final boolean deliveredScroll;

	HazeelCultProgress(Client client, int phase, IntPredicate owns, WorldPoint player, int valves)
	{
		this.phase = phase;
		this.owns = owns;
		this.player = player;
		this.valves = HazeelValves.inHideout(player) ? HazeelValves.ALL_TURNED : valves;
		ceril = client.getVarbitValue(VarbitID.HAZEELCULT_CLIVET_LOCATION) == 1;
		alomone = client.getVarbitValue(VarbitID.HAZEELCULT_ALOMONE_VIS);
		usedPoison = client.getVarbitValue(VarbitID.CARNILLEAN_DOG_VIS) > 0 || phase >= 5;
		toldCeril = client.getVarbitValue(VarbitID.HAZEELCULT_POISON_SUCCESS) > 0 || phase >= 6;
		receivedMark = client.getVarbitValue(VarbitID.HAZEELCULT_GIVEN_AMULET) > 0 || phase >= 6;
		spokeToAlomone = client.getVarbitValue(VarbitID.HAZEELCULT_ALOMONE_MET) > 0 || phase >= 6;
		returnedArmour = client.getVarbitValue(VarbitID.HAZEELCULT_GIVEN_ARMOUR) > 0 || phase >= 7;
		exposedJones = client.getVarbitValue(VarbitID.HAZEELCULT_JONES_CUTSCENE) > 0;
		deliveredScroll = client.getVarbitValue(VarbitID.HAZEELCULT_GIVEN_SCROLL) > 0;
	}

	List<Stop> remaining()
	{
		if (phase < 4)
		{
			var introduction = new ArrayList<Stop>();
			if (phase < 2) introduction.add(HC_START);
			if (!HazeelValves.atEntrance(player) || phase < 2) introduction.add(HC_CAVE_INTRO);
			introduction.add(HC_CHOOSE);
			return introduction;
		}
		return ceril ? forCeril() : forHazeel();
	}

	private List<Stop> forCeril()
	{
		var route = new ArrayList<Stop>();
		if (!returnedArmour)
		{
			if (!owns.test(ItemID.CARNILLEAN_ARMOUR))
			{
				toHideout(route, false);
				if (phase < 6 && alomone < 2)
				{
					if (alomone == 0) route.add(HC_CONFRONT);
					route.add(HC_FIGHT);
				}
				route.add(HC_ARMOUR);
				route.add(HC_RETURN_RAFT);
				route.add(HC_CAVE_OUT);
			}
			else leaveHideout(route);
			route.add(HC_HAND_ARMOUR);
		}
		if (!exposedJones) route.add(HC_EVIDENCE);
		route.add(HC_CERIL_FINISH);
		return route;
	}

	private List<Stop> forHazeel()
	{
		var route = new ArrayList<Stop>();
		if (!usedPoison)
		{
			boolean needPoison = !owns.test(ItemID.POISON);
			if (needPoison)
			{
				if (!HazeelValves.atEntrance(player)) route.add(HC_POISON_CAVE);
				route.add(HC_POISON);
			}
			if (needPoison || HazeelValves.atEntrance(player)) route.add(HC_EXIT_POISON);
			if (needPoison || !inKitchen(player)) route.add(HC_KITCHEN_POISON);
			route.add(HC_RANGE);
		}
		if (!toldCeril)
		{
			if (!usedPoison || inKitchen(player)) route.add(HC_EXIT_KITCHEN);
			route.add(HC_TELL);
		}

		if (!spokeToAlomone)
		{
			toHideout(route, !receivedMark && !owns.test(ItemID.MARK_OF_HAZEEL));
			route.add(HC_ALOMONE);
			route.add(HC_RETURN_RAFT);
			route.add(HC_CAVE_OUT);
		}

		boolean needsScroll = !deliveredScroll && !owns.test(ItemID.HAZEEL_SCROLL);
		if (needsScroll)
		{
			if (spokeToAlomone) leaveHideout(route);
			if (!owns.test(ItemID.CARNILLEANCHESTKEY))
			{
				if (!spokeToAlomone || !inKitchen(player)) route.add(HC_KEY_LADDER);
				route.add(HC_KEY);
				route.add(HC_KEY_EXIT);
			}
			else if (spokeToAlomone && inKitchen(player)) route.add(HC_KEY_EXIT);
			if (!spokeToAlomone || !inAttic(player)) route.add(HC_WALL);
			route.add(HC_SCROLL);
		}
		if (needsScroll || !HazeelValves.inHideout(player))
		{
			if (spokeToAlomone) addValves(route, !needsScroll && HazeelValves.atEntrance(player));
			if (needsScroll || !HazeelValves.atEntrance(player) || valves != HazeelValves.ALL_TURNED)
				route.add(HC_RETURN_CAVE);
			route.add(HC_RETURN_SCROLL_RAFT);
		}
		route.add(HC_HAZEEL_FINISH);
		return route;
	}

	private void toHideout(List<Stop> route, boolean mark)
	{
		if (HazeelValves.inHideout(player) && route.isEmpty()) return;
		boolean atEntrance = HazeelValves.atEntrance(player) && route.isEmpty();
		addValves(route, atEntrance);
		if (!atEntrance || valves != HazeelValves.ALL_TURNED) route.add(HC_CAVE_VISIT);
		if (mark) route.add(HC_MARK);
		route.add(HC_RAFT);
	}

	private void leaveHideout(List<Stop> route)
	{
		if (HazeelValves.inHideout(player)) route.add(HC_RETURN_RAFT);
		if (HazeelValves.inHideout(player) || HazeelValves.atEntrance(player)) route.add(HC_CAVE_OUT);
	}

	private void addValves(List<Stop> route, boolean atEntrance)
	{
		if (valves == HazeelValves.ALL_TURNED) return;
		if (atEntrance) route.add(HC_EXIT_VALVES);
		for (Valve valve : Valve.values())
			if (!valve.confirmed(valves)) route.add(VALVES.get(valve.ordinal()));
	}

	static Valve valve(Stop stop)
	{
		int ordinal = VALVES.indexOf(stop);
		return ordinal < 0 ? null : Valve.values()[ordinal];
	}

	boolean staysInside(Stop stop)
	{
		return HazeelValves.inHideout(player) && List.of(HC_ALOMONE, HC_CONFRONT, HC_FIGHT, HC_ARMOUR, HC_RETURN_RAFT,
			HC_HAZEEL_FINISH).contains(stop)
			|| HazeelValves.atEntrance(player) && List.of(HC_CHOOSE, HC_EXIT_VALVES, HC_RAFT, HC_CAVE_OUT,
				HC_POISON, HC_EXIT_POISON, HC_MARK, HC_RETURN_SCROLL_RAFT).contains(stop)
			|| inKitchen(player) && List.of(HC_RANGE, HC_EXIT_KITCHEN, HC_KEY, HC_KEY_EXIT).contains(stop)
			|| onManorUpperFloor(player) && (stop == HC_EVIDENCE || stop == HC_SCROLL || stop == HC_WALL);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (HazeelValves.atEntrance(point) || HazeelValves.inHideout(point)) return HC_CAVE_VISIT.destination;
		return inKitchen(point) ? HC_KITCHEN_POISON.destination : point;
	}

	private static boolean inKitchen(WorldPoint point)
	{
		return LunarProgress.in(point, 2535, 9692, 2550, 9703);
	}

	private static boolean onManorUpperFloor(WorldPoint point)
	{
		return point != null && point.getPlane() > 0 && LunarProgress.in(point, 2564, 3267, 2576, 3275);
	}

	private static boolean inAttic(WorldPoint point)
	{
		return onManorUpperFloor(point) && point.getPlane() == 2;
	}
}
