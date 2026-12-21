package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Each machine separately records assembly and puzzle completion. */
final class TowerOfLifeProgress
{
	static final Map<Integer, Integer> PRESSURE = Map.of(ItemID.TOL_METAL_SHEET, 3, ItemID.TOL_PRESSURE_BALL, 4, ItemID.TOL_WHEEL, 4);
	static final Map<Integer, Integer> PIPES = Map.of(ItemID.TOL_PIPE, 4, ItemID.TOL_RING, 5, ItemID.TOL_RIVETS, 6);
	static final Map<Integer, Integer> CAGE = Map.of(ItemID.TOL_BAR, 5, ItemID.TOL_GLUE, 4);
	static final Map<Integer, String> PART_NAMES = Map.of(
		ItemID.TOL_METAL_SHEET, "metal sheets", ItemID.TOL_PRESSURE_BALL, "coloured balls", ItemID.TOL_WHEEL, "valve wheels",
		ItemID.TOL_PIPE, "pipes", ItemID.TOL_RING, "pipe rings", ItemID.TOL_RIVETS, "rivets",
		ItemID.TOL_BAR, "metal bars", ItemID.TOL_GLUE, "binding fluid");
	private final WorldPoint player;
	private final IntUnaryOperator quantity;
	private final int pressure;
	private final int pipes;
	private final int cage;
	private final boolean fixed;

	TowerOfLifeProgress(Client client, WorldPoint player, IntUnaryOperator quantity)
	{
		this.player = player;
		this.quantity = quantity;
		pressure = client.getVarbitValue(VarbitID.TOL_PRES_PROG);
		pipes = client.getVarbitValue(VarbitID.TOL_PIPE_PROG);
		cage = client.getVarbitValue(VarbitID.TOL_CAGE_PROG);
		fixed = client.getVarbitValue(VarbitID.TOL_CAGE_STATE) == 1;
	}

	List<Stop> remaining(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase < 2) route.add(TOL_START);
		if (phase < 4) route.add(TOL_FOREMAN);
		if (phase < 6)
		{
			if (quantity.applyAsInt(ItemID.TOL_PLAYER_CONSTRUCTION_HARDHAT) == 0) route.add(TOL_HAT);
			if (quantity.applyAsInt(ItemID.TOL_PLAYER_CONSTRUCTION_BOOTS) == 0) route.add(TOL_BOOTS);
			if (quantity.applyAsInt(ItemID.TOL_PLAYER_CONSTRUCTION_SHIRT) == 0) route.add(TOL_SHIRT);
			if (quantity.applyAsInt(ItemID.TOL_PLAYER_CONSTRUCTION_TROUSERS) == 0) route.add(TOL_TROUSERS);
			route.add(TOL_DISGUISE);
		}
		if (phase < 10)
		{
			if (phase < 8 || !insideTower(player) && !fixed) route.add(TOL_ENTER);
			if (!fixed)
			{
				addMachine(route, pressure, PRESSURE, TOL_PRESSURE_PARTS, TOL_PRESSURE_BUILD, TOL_PRESSURE_FIX);
				addMachine(route, pipes, PIPES, TOL_PIPE_PARTS, TOL_PIPE_BUILD, TOL_PIPE_FIX);
				addMachine(route, cage, CAGE, TOL_CAGE_PARTS, TOL_CAGE_BUILD, TOL_CAGE_FIX);
			}
			route.add(TOL_REPORT);
		}
		if (phase < 11) route.add(TOL_FOLLOW);
		if (phase < 12) route.add(TOL_CONFRONT);
		if (phase < 16) route.add(TOL_HOMUNCULUS);
		if (phase < 17) route.add(TOL_SCARE);
		route.add(TOL_FINISH);
		return route;
	}

	private void addMachine(List<Stop> route, int progress, Map<Integer, Integer> requirements, Stop parts, Stop build, Stop repair)
	{
		if (progress == 0)
		{
			if (requirements.entrySet().stream().anyMatch(item -> quantity.applyAsInt(item.getKey()) < item.getValue())) route.add(parts);
			route.add(build);
		}
		if (progress < 2) route.add(repair);
	}

	static boolean insideTower(WorldPoint point)
	{
		return point != null && point.getX() >= 2643 && point.getX() <= 2655 && point.getY() >= 3212 && point.getY() <= 3224;
	}

	static boolean inBasement(WorldPoint point)
	{
		return point != null && point.getX() >= 3010 && point.getX() <= 3068 && point.getY() >= 4354 && point.getY() <= 4412;
	}
}
