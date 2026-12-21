package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class DwarvenProgress
{
	static final WorldPoint WEST_TUNNEL = new WorldPoint(2821, 3486, 0);
	static final WorldPoint EAST_TUNNEL = new WorldPoint(2877, 3481, 0);
	static final WorldPoint CONTEST_GATE = new WorldPoint(2642, 3441, 0);
	static final List<Integer> CONTEST_RODS = List.of(ItemID.FISHING_ROD, ItemID.FISHINGROD_PEARL);
	private static final List<Integer> RAILINGS = List.of(VarbitID.MCANNON_RAILING1_FIXED,
		VarbitID.MCANNON_RAILING2_FIXED, VarbitID.MCANNON_RAILING3_FIXED, VarbitID.MCANNON_RAILING4_FIXED,
		VarbitID.MCANNON_RAILING5_FIXED, VarbitID.MCANNON_RAILING6_FIXED);

	final boolean garlicPlaced;
	final int railingsLeft;
	private final IntPredicate owns;

	DwarvenProgress(Client client, IntPredicate owns)
	{
		this.owns = owns;
		garlicPlaced = client.getVarbitValue(VarbitID.FISHINGCOMPO_STRANGER) == 1;
		railingsLeft = (int) RAILINGS.stream().filter(flag -> client.getVarbitValue(flag) != 1).count();
	}

	List<Stop> fishingRemaining(int stage, WorldPoint player)
	{
		if (owns.test(ItemID.HEMENSTER_FISHING_TROPHY)) return List.of(FISHCON_FINISH);

		var route = new ArrayList<Stop>();
		boolean outside = !inContest(player);
		if (stage == 0) route.add(FISHCON_START);
		if (stage > 0 && outside && !owns.test(ItemID.FISHING_COMPETITION_PASS)) route.add(FISHCON_PASS);
		if (stage >= 4 || stage >= 2 && owns.test(ItemID.RAW_GIANT_CARP))
		{
			if (outside) route.add(FISHCON_ENTER);
			route.add(stage >= 4 ? FISHCON_TROPHY : FISHCON_CARP);
			route.add(FISHCON_FINISH);
			return route;
		}
		boolean needsGarlic = !garlicPlaced && stage <= 2;
		if (needsGarlic && !owns.test(ItemID.GARLIC)) route.add(FISHCON_GARLIC);
		if (!owns.test(ItemID.RED_VINE_WORM)) route.add(FISHCON_WORMS);
		if (CONTEST_RODS.stream().noneMatch(owns::test)) route.add(FISHCON_ROD);
		if (outside) route.add(FISHCON_ENTER);
		if (needsGarlic) route.add(FISHCON_PIPE);
		if (stage <= 1) route.add(FISHCON_FEE);
		route.addAll(List.of(FISHCON_CATCH, FISHCON_CARP, FISHCON_FINISH));
		return route;
	}

	static boolean inContest(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && (within(point, 2631, 3434, 2642, 3445)
			|| within(point, 2638, 3446, 2641, 3446));
	}

	Stop cannonNext(int stage)
	{
		// The journal stage stays the same while each railing is repaired and while the remains are collected.
		if (stage == 1) return railingsLeft == 0 ? CANNON_REPORT_FENCE : CANNON_FENCE;
		if (stage == 2 || stage == 3) return owns.test(ItemID.MCANNONREMAINS) ? CANNON_REMAINS : CANNON_TOWER;
		if (stage >= 9)
			return owns.test(ItemID.NULODIONS_NOTES) && owns.test(ItemID.AMMO_MOULD) ? CANNON_FINISH : CANNON_NULODION;
		return null;
	}

	static boolean atEitherDwarf(Stop stop)
	{
		return stop == FISHCON_START || stop == FISHCON_PASS || stop == FISHCON_FINISH;
	}

	static WorldPoint fishingSide(WorldPoint from)
	{
		return from != null && from.getX() >= 2850 ? EAST_TUNNEL : WEST_TUNNEL;
	}

	static boolean cannonInterior(WorldPoint player)
	{
		return within(player, 2557, 9790, 2624, 9859)
			|| player != null && player.getPlane() > 0 && within(player, 2566, 3439, 2572, 3445);
	}

	static WorldPoint cannonSurface(WorldPoint player)
	{
		if (!cannonInterior(player)) return player;
		return player.getPlane() == 0 ? CANNON_CAVE.destination : CANNON_TOWER.destination;
	}

	static boolean inTunnel(WorldPoint point)
	{
		return within(point, 2815, 9859, 2879, 9885);
	}

	static TravelLeg passage(WorldPoint from, WorldPoint to)
	{
		if (to == null || to.getY() >= 6400 || from == null) return null;
		WorldPoint arrival = fishingSide(to);
		if (inTunnel(from))
		{
			String exit = arrival.equals(EAST_TUNNEL) ? "Taverley" : "Catherby";
			return new TravelLeg(from, arrival, "White Wolf Tunnel", "Take the stairs up towards " + exit + ".",
				"Leave the tunnel towards " + exit, 18 + Math.abs(from.getX() - arrival.getX()) / 2);
		}

		// The local corridor avoids favouring this passage over distant networks from an unrelated region.
		if (!within(from, 2750, 3415, 2935, 3540) || !within(to, 2750, 3415, 2935, 3540)) return null;
		WorldPoint departure = fishingSide(from);
		if (departure.equals(arrival) || from.getX() > 2826 && from.getX() < 2872
			|| to.getX() > 2826 && to.getX() < 2872) return null;
		return new TravelLeg(departure, arrival, "White Wolf Tunnel",
			"Climb down the dwarf’s stairs and cross the tunnel beneath White Wolf Mountain.",
			"Cross White Wolf Mountain through the tunnel", 40);
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
