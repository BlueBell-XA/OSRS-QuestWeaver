package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Uses the journal, observed supplies and the player's side of the Iceberg crossings. */
final class ColdWarProgress
{
	static final WorldPoint LANDING = new WorldPoint(2670, 3988, 1);
	static final List<Integer> SUITS = List.of(ItemID.PENG_SUIT_UNWOUND, ItemID.PENG_SUIT_WOUND);
	static final List<Integer> REPORTS = List.of(ItemID.PENG_REPORT_1, ItemID.PENG_REPORT_2, ItemID.PENG_REPORT_3);
	private static final WorldPoint COAST = new WorldPoint(2707, 3732, 0);
	private static final int BOAT_COST = 35;
	private final WorldPoint player;
	final int phase;
	final boolean hideBuilt;
	final boolean disguised;
	final boolean hasSuit;
	final boolean keepClockwork;
	private final boolean knowsSupplies;
	private final IntUnaryOperator owned;
	private final boolean guardMoved;
	private final boolean pastControls;

	ColdWarProgress(Client client, WorldPoint player, int phase, TripSupplies.Snapshot items, IntUnaryOperator owned)
	{
		this.player = player;
		this.phase = phase;
		this.owned = owned;
		knowsSupplies = items != null && (!items.bankAccess || items.bank.isPresent());
		hideBuilt = client.getVarbitValue(VarbitID.PENG_MULTI_HIDE) >= 1;
		disguised = client.getVarbitValue(VarbitID.PENG_TRANSMOG) != 0;
		hasSuit = disguised || SUITS.stream().anyMatch(id -> owned.applyAsInt(id) > 0);
		keepClockwork = owned.applyAsInt(ItemID.POH_CLOCKWORK_MECHANISM) > 0;
		guardMoved = client.getVarbitValue(VarbitID.PENG_MULTI_KGP) >= 2;
		pastControls = LunarProgress.in(player, 2663, 10413, 2690, 10430);
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(COLD_START);
		if (phase < 10)
		{
			// Larry's initial teleport is available from the zoo. A player who left the Iceberg
			// can use the boat without returning to the zoo first.
			if (phase == 0 || !island(player) && atZoo(player) && !hideBuilt) route.add(COLD_TELEPORT);
			if (!hideBuilt) route.add(COLD_BUILD);
			route.add(COLD_CAMOUFLAGE);
		}
		if (phase < 15) route.add(COLD_WATCH);
		if (phase < 20) route.add(COLD_REPORT_HIDE);
		if (phase < 25) route.add(COLD_DOCK);
		// The capture at the war room consumes the suit. The Icelord and escape stages need none.
		if (!hasSuit && (phase <= 25 || phase < 125 && knowsSupplies && !pastControls))
		{
			if (!keepClockwork) route.add(COLD_CLOCKWORK);
			route.add(COLD_SUIT);
		}
		if (phase < 30) route.add(COLD_SHOW_SUIT);
		if (phase < 35) route.add(COLD_RUINS);
		if (phase < 45) route.add(COLD_ZOO);
		if (phase < 50)
		{
			if (phase < 45 || disguised && atZoo(player)) route.add(COLD_ZOO_EXIT);
			route.add(COLD_SHEEP);
		}
		if (phase < 55)
		{
			if (phase < 50 || atFarm(player)) route.add(COLD_ZOO_TRAVEL);
			route.add(COLD_PHRASE);
		}
		if (phase < 60) route.add(COLD_TELL_SHEEP);
		if (phase < 65) route.add(COLD_FRED);
		if (phase < 70)
		{
			if (owned.applyAsInt(ItemID.PENG_COWBELL) == 0) route.add(COLD_COWBELL);
			route.add(COLD_OUTPOST);
		}
		if (phase < 75)
		{
			if (phase < 70 || atFarm(player)) route.add(COLD_LARRY_ICE);
			route.add(COLD_KGP);
		}
		if (phase < 80) route.add(COLD_NOODLE);
		if (phase < 85 || phase < 125 && knowsSupplies && !pastControls
			&& (owned.applyAsInt(ItemID.PENG_ID) == 0 || phase < 100 && owned.applyAsInt(ItemID.PENG_REPORT_3) == 0))
			route.add(COLD_TRADE);
		if (phase < 90) route.add(COLD_PAPERS);
		if (phase < 100) route.add(COLD_DEBRIEF);
		if (phase < 105) route.add(COLD_COURSE);
		if (phase < 110) route.add(COLD_ARMY);
		if (phase < 115) route.add(COLD_BARDS);
		if (phase < 120 && (phase < 115 || !guardMoved))
		{
			if (phase >= 70 && owned.applyAsInt(ItemID.PENG_COWBELL) == 0) route.add(COLD_COWBELL);
			if (owned.applyAsInt(ItemID.PENG_BONGOS) == 0) route.add(COLD_BONGOS);
			route.add(COLD_INSTRUMENTS);
		}
		if (phase < 125)
		{
			if (!pastControls) route.add(COLD_CONTROLS);
			route.add(COLD_WAR_ROOM);
		}
		if (phase < 130) route.add(COLD_ICELORDS);
		if (phase < 130 || cavern(player)) route.add(COLD_ESCAPE);
		route.add(COLD_FINISH);
		return route;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.COLD_START: return Map.of(Skill.HUNTER, 10, Skill.AGILITY, 30, Skill.CRAFTING, 30, Skill.CONSTRUCTION, 34, Skill.THIEVING, 15);
			case CheckpointId.COLD_SUIT: case CheckpointId.COLD_BONGOS: return Map.of(Skill.CRAFTING, 30);
			default: return Map.of();
		}
	}

	private static boolean atZoo(WorldPoint point)
	{
		return LunarProgress.in(point, 2583, 3254, 2614, 3280);
	}

	private static boolean atFarm(WorldPoint point)
	{
		return LunarProgress.in(point, 3180, 3257, 3222, 3280);
	}

	private static boolean cavern(WorldPoint point)
	{
		return LunarProgress.in(point, 2630, 10370, 2690, 10433);
	}

	static boolean island(WorldPoint point)
	{
		return cavern(point) || LunarProgress.in(point, 2619, 3978, 2681, 4090);
	}

	private static WorldPoint deck(WorldPoint point)
	{
		return cavern(point) ? LANDING : point;
	}

	boolean staysInside(Stop stop)
	{
		return island(player) && island(stop.destination);
	}

	WorldPoint approach(Stop stop)
	{
		if (!island(player) && island(stop.destination)) return COAST;
		return stop.destination;
	}

	TravelLeg boat(Stop stop)
	{
		if (player == null || stop == COLD_REPORT_HIDE && !island(player)) return null;
		if (island(player) && !island(stop.destination))
		{
			String leave = cavern(player) ? "Leave the outpost, then " : "";
			return new TravelLeg(LANDING, COAST, "Iceberg rowboat", leave.isEmpty() ? "Take the rowboat to Rellekka." : leave + "take the rowboat to Rellekka.",
				"Take the rowboat to Rellekka", BOAT_COST);
		}
		if (island(stop.destination) && !island(player) && player.distanceTo2D(COAST) <= 12)
			return new TravelLeg(COAST, LANDING, "Rellekka rowboat", "Take Larry’s rowboat to the Iceberg.",
				"Take the rowboat to the Iceberg", BOAT_COST);
		return null;
	}

	static int distance(WorldPoint from, WorldPoint to, java.util.function.ToIntBiFunction<WorldPoint, WorldPoint> mainland)
	{
		if (island(from) && island(to))
			return cavern(from) == cavern(to) ? from.distanceTo2D(to) : 25 + deck(from).distanceTo2D(deck(to));
		if (island(from)) return deck(from).distanceTo2D(LANDING) + BOAT_COST + mainland.applyAsInt(COAST, to);
		return mainland.applyAsInt(from, COAST) + BOAT_COST + LANDING.distanceTo2D(deck(to));
	}
}
