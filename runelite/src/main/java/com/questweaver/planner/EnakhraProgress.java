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
import static net.runelite.api.Skill.CRAFTING;
import static net.runelite.api.Skill.MAGIC;
import static net.runelite.api.Skill.PRAYER;

/** Journal phases delimit the floors. Inventory and puzzle flags distinguish work within each phase. */
final class EnakhraProgress
{
	static final Map<Skill, Integer> REWARD = Map.of(CRAFTING, 7000, MAGIC, 7000, Skill.MINING, 7000, Skill.FIREMAKING, 7000);
	static final Map<Integer, Integer> SANDSTONE = Map.of(ItemID.ENAKH_SANDSTONE_TINY, 1,
		ItemID.ENAKH_SANDSTONE_SMALL, 2, ItemID.ENAKH_SANDSTONE_MEDIUM, 5, ItemID.ENAKH_SANDSTONE_LARGE, 10);
	static final List<Integer> STATUE_HEADS = List.of(ItemID.ENAKH_STATUE_HEAD_LAZIM, ItemID.ENAKH_STATUE_HEAD_ZAMORAK,
		ItemID.ENAKH_STATUE_HEAD_ICTHLARIN, ItemID.ENAKH_STATUE_HEAD_CAMEL);
	private static final List<Stop> BRAZIERS = List.of(EL_LOG, EL_OAK, EL_WILLOW, EL_MAPLE, EL_CANDLE, EL_COAL);
	private static final int[] BRAZIER_FLAGS = {VarbitID.ENAKH_BRAZIER_1_MULTIVAR, VarbitID.ENAKH_BRAZIER_2_MULTIVAR,
		VarbitID.ENAKH_BRAZIER_3_MULTIVAR, VarbitID.ENAKH_BRAZIER_4_MULTIVAR, VarbitID.ENAKH_BRAZIER_5_MULTIVAR,
		VarbitID.ENAKH_BRAZIER_6_MULTIVAR};

	final int phase;
	private final Client client;
	private final WorldPoint player;
	private final IntUnaryOperator owned;

	EnakhraProgress(Client client, WorldPoint player, int phase, IntUnaryOperator owned)
	{
		this.client = client;
		this.player = player;
		this.phase = phase;
		this.owned = owned;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase < 10) route.add(EL_START);
		if (phase < 20) statue(route);
		if (!inside(player)) route.add(EL_ENTER);
		if (phase < 30) lowerTemple(route);
		if (phase < 40) puzzles(route);
		if (phase < 50)
		{
			if (phase < 40 || !upperFloor(player)) route.add(EL_BARRIER);
			route.add(EL_BONEGUARD);
		}
		if (phase < 60)
		{
			if (phase < 50 || !finalRoom(player)) route.add(EL_BONES);
			route.add(EL_PROTECT);
		}
		else if (phase < 65 && !finalRoom(player)) route.add(EL_BONES);
		if (phase < 65 && flag(VarbitID.ENAKH_LARGEWALL_MULTIVAR) < 3)
		{
			if (phase < 60 || flag(VarbitID.ENAKH_LARGEWALL_NEEDS_TRIMMING) == 0)
			{
				if (!has(ItemID.ENAKH_SANDSTONE_MEDIUM)) route.add(EL_RUBBLE);
				route.add(EL_REPAIR);
			}
			route.add(EL_TRIM);
		}
		route.add(EL_FINISH);
		return route;
	}

	private void statue(List<Stop> route)
	{
		int statue = flag(VarbitID.ENAKH_STATUE_MULTIVAR);
		if (statue < 1) sandstone(route, ItemID.ENAKH_SANDSTONE_HUGE_BASE_LEGS, ItemID.ENAKH_SANDSTONE_CRAFTED_BASE_LEGS,
			EL_BASE_STONE, EL_BASE_CARVE, EL_BASE_PLACE);
		if (statue < 2) sandstone(route, ItemID.ENAKH_SANDSTONE_HUGE_BODY, ItemID.ENAKH_SANDSTONE_CRAFTED_BODY,
			EL_BODY_STONE, EL_BODY_CARVE, EL_BODY_PLACE);
		if (statue < 3) route.add(EL_SHAPE);
		if (flag(VarbitID.ENAKH_LAZIM_STATUE_HEAD_BLURB) == 0) route.add(EL_CHOOSE);
		boolean hasHead = hasHead();
		if (owned.applyAsInt(ItemID.ENAKH_GRANITE_MEDIUM) < statueGraniteNeeded()) route.add(EL_GRANITE);
		if (!hasHead) route.add(EL_HEAD);
		route.add(EL_HANDOVER);
	}

	private void sandstone(List<Stop> route, int combined, int carved, Stop collect, Stop carve, Stop place)
	{
		if (!has(carved))
		{
			if (!has(combined)) route.add(collect);
			route.add(carve);
		}
		route.add(place);
	}

	private void lowerTemple(List<Stop> route)
	{
		boolean pastLadder = middleFloor(player) || has(ItemID.ENAKH_CAMEL_MOULD_POSITIVE) || has(ItemID.ENAKH_STONE_HEAD_AKTHANAKOS);
		boolean visitedPedestal = flag(VarbitID.ENAKH_SEEN_PEDESTAL) > 0 || pastLadder;
		if (!visitedPedestal) lowerDoors(route);
		if (!pastLadder) route.add(EL_CENTRE);
		if (!has(ItemID.ENAKH_CAMEL_MOULD_POSITIVE) && !has(ItemID.ENAKH_STONE_HEAD_AKTHANAKOS)) route.add(EL_MOULD);
		route.add(EL_CAMEL);
	}

	private void lowerDoors(List<Stop> route)
	{
		if (flag(VarbitID.ENAKH_LAZIM_REALLYAMAGE) == 0) route.add(EL_LAZIM);
		if (flag(VarbitID.ENAKH_FALLEN_STATUE_MULTIVAR) != 63) route.add(EL_LIMBS);
		if (!hasHead()) route.add(EL_RECOVER_HEAD);
		sigil(route, VarbitID.ENAKH_M_DOOR, ItemID.ENAKH_SIGIL_M, EL_SIGIL_M);
		if (flag(VarbitID.ENAKH_RIGHT_ARMLOCK) == 0) route.add(EL_DOOR_ARM_R);
		sigil(route, VarbitID.ENAKH_Z_DOOR, ItemID.ENAKH_SIGIL_Z, EL_SIGIL_Z);
		if (flag(VarbitID.ENAKH_LEFT_LEGLOCK) == 0) route.add(EL_DOOR_LEG_L);
		sigil(route, VarbitID.ENAKH_K_DOOR, ItemID.ENAKH_SIGIL_K, EL_SIGIL_K);
		if (flag(VarbitID.ENAKH_LEFT_ARMLOCK) == 0) route.add(EL_DOOR_ARM_L);
		sigil(route, VarbitID.ENAKH_R_DOOR, ItemID.ENAKH_SIGIL_R, EL_SIGIL_R);
		if (flag(VarbitID.ENAKH_RIGHT_LEGLOCK) == 0) route.add(EL_DOOR_LEG_R);
	}

	private void sigil(List<Stop> route, int door, int item, Stop collect)
	{
		if (flag(door) == 0 && !has(item)) route.add(collect);
	}

	private void puzzles(List<Stop> route)
	{
		if (flag(VarbitID.ENAKH_BLOOD_ROOM) == 0) route.add(EL_FOOD);
		if (flag(VarbitID.ENAKH_ICE_ROOM) == 0) route.add(EL_FIRE);
		if (flag(VarbitID.ENAKH_SMOKE_ROOM) == 0) route.add(EL_AIR);
		if (flag(VarbitID.ENAKH_SHADOW_ROOM) == 0)
		{
			for (int index = 0; index < BRAZIERS.size(); index++)
				if (flag(BRAZIER_FLAGS[index]) == 0) route.add(BRAZIERS.get(index));
		}
	}

	private boolean hasHead()
	{
		return STATUE_HEADS.stream().anyMatch(this::has);
	}

	int statueGraniteNeeded()
	{
		return hasHead() ? 1 : 2;
	}

	boolean canMine(int level)
	{
		return client.getBoostedSkillLevel(Skill.MINING) >= level;
	}

	boolean needsGranite(Stop step)
	{
		return step == EL_GRANITE && owned.applyAsInt(ItemID.ENAKH_GRANITE_MEDIUM) < statueGraniteNeeded()
			|| step == EL_CAMEL && !has(ItemID.ENAKH_GRANITE_MEDIUM) && !has(ItemID.ENAKH_STONE_HEAD_AKTHANAKOS);
	}

	private boolean has(int id)
	{
		return owned.applyAsInt(id) > 0;
	}

	private int flag(int id)
	{
		return client.getVarbitValue(id);
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.EL_BASE_CARVE: case CheckpointId.EL_BODY_CARVE: case CheckpointId.EL_HEAD: return Map.of(CRAFTING, 50);
			case CheckpointId.EL_FIRE: return Map.of(MAGIC, 35);
			case CheckpointId.EL_AIR: return Map.of(MAGIC, 17);
			case CheckpointId.EL_BONEGUARD: return Map.of(MAGIC, 39);
			case CheckpointId.EL_PROTECT: return Map.of(PRAYER, 43);
			default: return Map.of();
		}
	}

	static boolean casts(Stop stop)
	{
		return stop == EL_FIRE || stop == EL_AIR || stop == EL_BONEGUARD;
	}

	static boolean inside(WorldPoint point)
	{
		return point != null && LunarProgress.in(point, 3074, 9282, 3133, 9341);
	}

	boolean inside()
	{
		return inside(player);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inside(point) ? EL_ENTER.destination : point;
	}

	private static boolean middleFloor(WorldPoint point)
	{
		return inside(point) && point.getPlane() == 1 && LunarProgress.in(point, 3086, 9305, 3121, 9335);
	}

	private static boolean upperFloor(WorldPoint point)
	{
		return inside(point) && point.getPlane() == 2;
	}

	private static boolean finalRoom(WorldPoint point)
	{
		return inside(point) && point.getPlane() == 1 && LunarProgress.in(point, 3096, 9291, 3112, 9302);
	}
}
