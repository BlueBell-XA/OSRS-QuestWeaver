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

/** Uses the journal, individual evidence flags and quest inventory to resume the investigation or vault. */
final class SecretsNorthProgress
{
	private static final List<Stop> VALVES = List.of(NORTH_VALVE_WEST, NORTH_VALVE_BRIDGE, NORTH_VALVE_EAST,
		NORTH_VALVE_ZOO, NORTH_VALVE_MONASTERY);
	private static final List<Stop> TRACKS = List.of(NORTH_BARRELS, NORTH_BOULDER_ONE, NORTH_BUSH_ONE,
		NORTH_STUMP, NORTH_BOULDER_TWO, NORTH_BUSH_TWO);
	private static final List<Integer> TRACK_FLAGS = List.of(VarbitID.SOTN_HUNTING_TRAIL_1, VarbitID.SOTN_HUNTING_TRAIL_2,
		VarbitID.SOTN_HUNTING_TRAIL_3, VarbitID.SOTN_HUNTING_TRAIL_4, VarbitID.SOTN_HUNTING_TRAIL_5, VarbitID.SOTN_HUNTING_TRAIL_6);
	static final List<Integer> LOCK_TOOLS = List.of(ItemID.LOCKPICK, ItemID.KR_HAIRCLIP);
	private final Client client;
	private final WorldPoint player;
	private final IntPredicate owns;
	private final boolean knownStores;
	private final boolean carriedBasalt;
	private final boolean carriedTinderbox;
	private final boolean canUseBasalt;
	private final boolean denied;
	private final int valves;
	final int phase;

	SecretsNorthProgress(Client client, WorldPoint player, int phase, TripSupplies.Snapshot items,
		IntPredicate owns, int valves, boolean denied, boolean canUseBasalt)
	{
		this.client = client;
		this.player = player;
		this.phase = phase;
		this.owns = owns;
		this.valves = valves;
		this.denied = denied;
		this.canUseBasalt = canUseBasalt;
		knownStores = items != null && (!items.bankAccess || items.bank.isPresent());
		carriedBasalt = items != null && items.carried(ItemID.WEISS_TELEPORT_BASALT) > 0;
		carriedTinderbox = items != null && items.carried(ItemID.TINDERBOX) > 0;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase < 14) investigate(route);
		if (phase < 30) trackEvelot(route);
		if (phase < 54) meetHazeel(route);
		if (phase < 82) exploreWeiss(route);
		if (phase < 86) route.add(NORTH_JHALLAN);
		if (phase < 88 || inNorth(player) && !flag(VarbitID.SOTN_ARDOUGNE_TELEPORT)) route.add(NORTH_TELEPORT);
		route.add(NORTH_FINISH);
		return route;
	}

	private void investigate(List<Stop> route)
	{
		if (phase < 2) route.add(NORTH_START);
		if (phase < 6) route.add(NORTH_UPSTAIRS);
		if (phase < 8)
		{
			if (!flag(VarbitID.SOTN_INSPECTED_BODY)) route.add(NORTH_BODY);
			if (!flag(VarbitID.SOTN_INSPECTED_WINDOW)) route.add(NORTH_WINDOW);
			if (!flag(VarbitID.SOTN_INSPECTED_CHEST))
			{
				if (!flag(VarbitID.SOTN_INSPECTED_WALL)) route.add(NORTH_WALL);
				route.add(NORTH_CHEST);
			}
		}
		route.add(NORTH_REPORT);
	}

	private void trackEvelot(List<Stop> route)
	{
		if (phase < 20) route.add(NORTH_BAR);
		if (phase < 28)
		{
			for (int index = 0; index < TRACKS.size(); index++)
			{
				if (!flag(TRACK_FLAGS.get(index))) route.add(TRACKS.get(index));
			}
			route.add(NORTH_EVELOT);
		}
		route.add(NORTH_EVELOT_REPORT);
	}

	private void meetHazeel(List<Stop> route)
	{
		boolean atHideout = HazeelValves.inHideout(player);
		if (denied && !atHideout && phase < 52)
		{
			for (Valve valve : Valve.values())
			{
				if (!valve.confirmed(valves)) route.add(VALVES.get(valve.ordinal()));
			}
		}
		if (phase < 36 && !atHideout) route.add(NORTH_RAFT);
		if (phase < 32) route.add(NORTH_CULTIST);
		if (phase < 36) route.add(NORTH_HAZEEL);
		if (phase < 38) route.add(NORTH_GUARD);
		if (phase < 40) route.add(NORTH_CLAUS);
		if (phase < 42) route.add(NORTH_SHELVES);
		boolean lostScroll = phase >= 48 && phase < 52 && knownStores && !owns.test(ItemID.SOTN_CREST_SKETCH);
		if (phase < 48 || lostScroll) route.add(NORTH_LOCK);
		if (phase < 50 || lostScroll) route.add(NORTH_READ);
		if (phase < 52 && (phase < 48 || lostScroll || !atHideout)) route.add(NORTH_RAFT_RETURN);
		route.add(NORTH_SCROLL);
	}

	private void exploreWeiss(List<Stop> route)
	{
		if (phase < 56) route.add(NORTH_BIG_FISH);
		if (phase < 58) route.add(NORTH_SNOWFLAKE);
		if (phase < 62) route.add(NORTH_QUESTIONS);
		if (!inNorth(player) && !inSaltMine(player)) route.add(NORTH_DESCEND);
		if (!inNorth(player)) route.add(NORTH_PRISON);
		if (phase < 68) route.add(NORTH_ASSASSIN);
		if (phase < 70) route.add(NORTH_KHAZARD);
		if (phase < 72) route.add(NORTH_VAULT_HAZEEL);
		if (phase < 76) vault(route);
		if (phase == 76 && knownStores && !owns.test(ItemID.SOTN_GHORROCK_KEY)) route.add(NORTH_KEY_REPLACE);
		if (phase < 78) route.add(NORTH_SOUTH);
		if (!inChamber(player)) route.add(NORTH_CREVICE);
		route.add(NORTH_CREATURE);
	}

	private void vault(List<Stop> route)
	{
		int lever = client.getVarbitValue(VarbitID.SOTN_GHORROCK_LEVER);
		boolean ancientJewel = owns.test(ItemID.SOTN_GHORROCK_JEWEL);
		boolean westShard = owns.test(ItemID.SOTN_GHORROCK_SHARD_2);
		boolean pillarShard = owns.test(ItemID.SOTN_GHORROCK_SHARD_1);
		if (lever == 0 && !owns.test(ItemID.SOTN_GHORROCK_LEVER)) route.add(NORTH_HANDLE);
		if (!flag(VarbitID.SOTN_GHORROCK_GATE_1)) route.add(NORTH_NORTH_GATE);
		if (lever < 1) route.add(NORTH_LEVER);
		if (lever < 2) route.add(NORTH_PULL);
		if (!ancientJewel && !pillarShard) route.add(NORTH_PILLAR);
		if (!flag(VarbitID.SOTN_GHORROCK_GATE_2)) route.add(NORTH_CENTRE);
		if (!owns.test(ItemID.SOTN_GHORROCK_ICY_CHEST)) route.add(NORTH_ICY_CHEST);
		if (!ancientJewel && !westShard)
		{
			if (!flag(VarbitID.SOTN_GHORROCK_BRAZIER_CHEST))
			{
				if (!carriedTinderbox) route.add(NORTH_TINDERBOX);
				route.add(NORTH_BRAZIERS);
			}
			route.add(NORTH_WEST_CHEST);
		}
		if (!ancientJewel) route.add(NORTH_JEWEL);
		route.add(NORTH_KEY);
	}

	private boolean flag(int varbit)
	{
		return client.getVarbitValue(varbit) > 0;
	}

	static boolean atValve(Stop stop)
	{
		return stop != null && VALVES.contains(stop);
	}

	static boolean inSaltMine(WorldPoint point)
	{
		return LunarProgress.in(point, 2825, 10323, 2860, 10355);
	}

	private static boolean inRuins(WorldPoint point)
	{
		return LunarProgress.in(point, 2890, 10290, 2936, 10360);
	}

	private static boolean inChamber(WorldPoint point)
	{
		return LunarProgress.in(point, 2820, 4230, 2870, 4290);
	}

	static boolean inNorth(WorldPoint point)
	{
		return inRuins(point) || inChamber(point);
	}

	private static boolean underMansion(WorldPoint point)
	{
		return LunarProgress.in(point, 2536, 9692, 2550, 9701) || LunarProgress.in(point, 2531, 9616, 2539, 9623);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inSaltMine(point) || inNorth(point)) return NORTH_DESCEND.destination;
		if (underMansion(point)) return NORTH_START.destination;
		return point;
	}

	static boolean insideWeiss(WorldPoint point)
	{
		return WeissProgress.inWeiss(point) || inSaltMine(point) || inNorth(point);
	}

	boolean staysInside(Stop stop)
	{
		return insideWeiss(player) && insideWeiss(stop.destination)
			|| underMansion(player) && underMansion(stop.destination)
			|| HazeelValves.atEntrance(player) && (HazeelValves.atEntrance(stop.destination)
				|| HazeelValves.inHideout(stop.destination) || stop == NORTH_GUARD)
			|| HazeelValves.inHideout(player) && (HazeelValves.inHideout(stop.destination) || stop == NORTH_GUARD);
	}

	WorldPoint approach(Stop stop)
	{
		return insideWeiss(stop.destination) && !insideWeiss(player) ? WeissProgress.DOCK : HazeelCultProgress.surface(surface(stop.destination));
	}

	TravelLeg toWeiss(Stop stop)
	{
		if (player == null || !insideWeiss(stop.destination) || insideWeiss(player)) return null;
		return WeissProgress.arrival(player, carriedBasalt && canUseBasalt);
	}
}
