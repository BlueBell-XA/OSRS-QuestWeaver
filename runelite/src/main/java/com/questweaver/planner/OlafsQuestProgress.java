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

final class OlafsQuestProgress
{
	static final List<Integer> KEYS = List.of(ItemID.OLAF2_GATE_KEY_1, ItemID.OLAF2_GATE_KEY_2, ItemID.OLAF2_GATE_KEY_3,
		ItemID.OLAF2_GATE_KEY_4, ItemID.OLAF2_GATE_KEY_5);
	static final List<Integer> BARRELS = List.of(ItemID.OLAF2_WALKWAY_REPAIR_BARREL_INV, ItemID.OLAF2_WALKWAY_REPAIR_BARREL);
	static final List<Integer> ROPES = List.of(ItemID.ROPE, ItemID.OLAF2_WALKWAY_REPAIR_ROPE);
	static final int ROPES_PER_GAP = 3;

	final int repairs;
	final boolean wallSolved;
	final int missingCarvings;
	private final boolean firstRepaired;
	private final boolean secondRepaired;
	private final boolean ingridHasCarving;
	private final boolean volfHasCarving;
	private final boolean killedUlfric;
	private final WorldPoint player;
	private final IntUnaryOperator owned;
	private final IntUnaryOperator availableInCave;

	OlafsQuestProgress(Client client, WorldPoint player, IntUnaryOperator owned, IntUnaryOperator carried)
	{
		this.player = player;
		this.owned = owned;
		// Ropes, barrels and a new key are available underground. Once inside, use what the player can access there.
		availableInCave = inCave(player) ? carried : owned;
		ingridHasCarving = client.getVarbitValue(VarbitID.OLAF_INGRID_QUEST) > 0;
		volfHasCarving = client.getVarbitValue(VarbitID.OLAF_VOLF_QUEST) > 0;
		missingCarvings = (!ingridHasCarving && owned.applyAsInt(ItemID.OLAF_WOODCARVINGA) == 0 ? 1 : 0)
			+ (!volfHasCarving && owned.applyAsInt(ItemID.OLAF_WOODCARVINGB) == 0 ? 1 : 0);
		firstRepaired = client.getVarbitValue(VarbitID.OLAF2_WALKWAY_1) == 1;
		secondRepaired = client.getVarbitValue(VarbitID.OLAF2_WALKWAY_2) == 1;
		wallSolved = client.getVarbitValue(VarbitID.OLAF2_GATE_COMPLETED) > 0;
		killedUlfric = client.getVarbitValue(VarbitID.OLAF2_KILLED_ULFRIC) == 1;
		repairs = (firstRepaired ? 0 : 1) + (secondRepaired ? 0 : 1);
	}

	List<Stop> remaining(int stage)
	{
		var stops = new ArrayList<Stop>();
		if (stage < 10) stops.add(OL_START);
		if (stage < 20)
		{
			if (owned.applyAsInt(ItemID.OLAF_WINDSWEPT_LOGS) == 0) stops.add(OL_LOG);
			stops.add(OL_CARVE);
		}
		if (stage < 30)
		{
			if (stage >= 20 && missingCarvings > 0) stops.add(OL_REPLACE);
			if (!ingridHasCarving) stops.add(OL_INGRID);
			if (!volfHasCarving) stops.add(OL_VOLF);
		}
		if (stage < 40 || stage == 40 && owned.applyAsInt(ItemID.OLAF_WOODPLANK) == 0) stops.add(OL_REPORT);
		if (stage < 50) stops.add(OL_FIRE);
		if (stage < 60 || !inCave(player) && owned.applyAsInt(ItemID.OLAF_TREASUREMAP) == 0) stops.add(OL_MAP);
		if (!inCave(player)) stops.add(OL_ENTER);
		if (!atWreck(player))
		{
			boolean hasKey = KEYS.stream().anyMatch(id -> availableInCave.applyAsInt(id) > 0);
			boolean beyondWall = beyondWall(player);
			if (!hasKey) stops.add(beyondWall ? OL_COAST_KEY : OL_KEY);
			if (!beyondWall) stops.add(OL_WALL);
			if (BARRELS.stream().mapToInt(availableInCave::applyAsInt).sum() < repairs
				|| ROPES.stream().mapToInt(availableInCave::applyAsInt).sum() < repairs * ROPES_PER_GAP) stops.add(OL_SUPPLIES);
			if (!firstRepaired) stops.add(OL_REPAIR_W);
			if (!secondRepaired) stops.add(OL_REPAIR_E);
			stops.add(OL_GATE);
		}
		if (!killedUlfric) stops.add(OL_BOSS);
		stops.add(OL_FINISH);
		return stops;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		if (stop == OL_LOG) return Map.of(Skill.WOODCUTTING, 50);
		if (stop == OL_FIRE) return Map.of(Skill.FIREMAKING, 40);
		return Map.of();
	}

	static boolean inCave(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && point.getX() >= 2689 && point.getX() <= 2749
			&& point.getY() >= 10116 && point.getY() <= 10170;
	}

	static boolean beyondWall(WorldPoint point)
	{
		return inCave(point) && (point.getX() < 2707 ? point.getY() >= 10143 : point.getY() >= 10149);
	}

	static boolean atWreck(WorldPoint point)
	{
		return inCave(point) && point.getX() >= 2726 && point.getY() >= 10154;
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inCave(point) ? OL_ENTER.destination : point;
	}
}
