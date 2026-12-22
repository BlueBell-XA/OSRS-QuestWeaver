package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class LunarProgress
{
	static final int[] OUTFIT = {ItemID.LUNAR_HELMET, ItemID.LUNAR_CAPE, ItemID.LUNAR_AMULET,
		ItemID.LUNAR_RING, ItemID.LUNAR_TORSO, ItemID.LUNAR_LEGS, ItemID.LUNAR_GLOVES, ItemID.LUNAR_BOOTS};
	private static final int[] GIVEN = {VarbitID.LUNAR_PT2_ONEIRO_GIVEN_HELM, VarbitID.LUNAR_PT2_ONEIRO_GIVEN_CAPE,
		VarbitID.LUNAR_PT2_ONEIRO_GIVEN_AMULET, VarbitID.LUNAR_PT2_ONEIRO_GIVEN_RING, VarbitID.LUNAR_PT2_ONEIRO_GIVEN_TORSO,
		VarbitID.LUNAR_PT2_ONEIRO_GIVEN_TROUSERS, VarbitID.LUNAR_PT2_ONEIRO_GIVEN_GLOVES, VarbitID.LUNAR_PT2_ONEIRO_GIVEN_BOOTS};
	static final List<Integer> OILED_LAMPS = List.of(ItemID.BULLSEYE_LANTERN_LIT_LUNAR_QUEST,
		ItemID.BULLSEYE_LANTERN_UNLIT_LUNAR_QUEST, ItemID.BULLSEYE_LANTERN_LIT, ItemID.BULLSEYE_LANTERN_UNLIT);
	static final List<Integer> EMPTY_LAMPS = List.of(ItemID.BULLSEYE_LANTERN_EMPTY_LUNAR_QUEST,
		ItemID.BULLSEYE_LANTERN_NOLENS, ItemID.BULLSEYE_LANTERN_EMPTY);
	static final List<Integer> VIALS = List.of(ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_FULL, ItemID.LUNAR_MOONCLAN_LIMINAL_GUAMMARR,
		ItemID.LUNAR_MOONCLAN_LIMINAL_GUAM, ItemID.LUNAR_MOONCLAN_LIMINAL_MARR, ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_WATER,
		ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_EMPTY);

	private final IntPredicate owns;
	private final int stage;
	private final WorldPoint player;
	private final TreeSet<Stop> wiped = new TreeSet<Stop>();
	private final boolean[] handed = new boolean[OUTFIT.length];
	final int garmentsNeeded;
	final int tanningNeeded;
	final int hidesNeeded;
	final boolean metMeteora;
	final boolean metSelene;
	final boolean oilReady;

	LunarProgress(Client client, int stage, IntUnaryOperator count, WorldPoint player)
	{
		this.stage = stage;
		this.player = player;
		owns = item -> count.applyAsInt(item) > 0;
		// The still holds oil after the tar leaves the inventory and before the lamp is filled.
		oilReady = stage >= 110 && stage < 120 && player != null && player.distanceTo(LD_OIL.destination) <= 8
			&& client.getVarbitValue(VarbitID.LAMP_OIL_STILL_STATE) == 1;
		if (stage >= 110 && stage < 120)
		{
			var spots = List.of(LD_PILLAR, LD_CANNON, LD_CRATE, LD_CHART, LD_CHEST);
			for (int index = 0; index < spots.size(); index++)
			{
				if (client.getVarbitValue(VarbitID.LUNAR_QUEST_SYMBOLPRES1 + index) >= 2) wiped.add(spots.get(index));
			}
		}
		int remaining = 0;
		for (int index = 0; index < OUTFIT.length; index++)
		{
			handed[index] = stage >= 155 && client.getVarbitValue(GIVEN[index]) > 0;
			if (index >= 4 && !hasPiece(index)) remaining++;
		}
		garmentsNeeded = remaining;
		tanningNeeded = Math.max(0, garmentsNeeded - count.applyAsInt(ItemID.SUQKA_HIDE));
		hidesNeeded = Math.max(0, tanningNeeded - count.applyAsInt(ItemID.SUQKA_HIDE_UNTANNED));
		metMeteora = client.getVarbitValue(VarbitID.LUNAR_MONK_AMULET_INTRO) > 0;
		metSelene = client.getVarbitValue(VarbitID.LUNAR_MONK_RING_INTRO) > 0;
	}

	boolean handedIn(int slot)
	{
		return handed[slot];
	}

	private boolean hasPiece(int slot)
	{
		return handed[slot] || owns.test(OUTFIT[slot]);
	}

	boolean needsSeal()
	{
		return stage >= 20 && !owns.test(ItemID.LUNAR_SEAL_OF_PASSAGE) && !inDream(player);
	}

	boolean hasOiledLamp()
	{
		return owns.test(ItemID.BULLSEYE_LANTERN_LIT_LUNAR_QUEST) || owns.test(ItemID.BULLSEYE_LANTERN_UNLIT_LUNAR_QUEST)
			|| !owns.test(ItemID.BULLSEYE_LANTERN_EMPTY_LUNAR_QUEST)
				&& (owns.test(ItemID.BULLSEYE_LANTERN_LIT) || owns.test(ItemID.BULLSEYE_LANTERN_UNLIT));
	}

	boolean has(int item)
	{
		return owns.test(item);
	}

	static WitchavenProgress.Altar altar(Stop stop)
	{
		if (stop == LD_AIR) return WitchavenProgress.Altar.AIR;
		if (stop == LD_FIRE) return WitchavenProgress.Altar.FIRE;
		if (stop == LD_WATER) return WitchavenProgress.Altar.WATER;
		if (stop == LD_EARTH) return WitchavenProgress.Altar.EARTH;
		return null;
	}

	boolean insideLunarWork()
	{
		return inDream(player) || surface(player) != player || LunarTravel.cove(player) || LunarTravel.island(player);
	}

	boolean atAltar(WorldPoint entrance)
	{
		var surface = surface(player);
		return surface != player && entrance.equals(surface);
	}

	List<Stop> remaining(List<Stop> stops, Stop stageHead)
	{
		Stop head = stage >= 110 && stage < 120 ? LD_TAR
			: stage == 140 ? LD_TOOTH : stage == 145 ? LD_AIR : stage == 155 ? LD_ORE : stageHead;
		var result = new ArrayList<>(stops.subList(stops.indexOf(head), stops.size()));
		if (stage >= 110 && stage < 120 && !owns.test(ItemID.BULLSEYE_LANTERN_LENS_LUNAR_QUEST)
			&& !owns.test(ItemID.BULLSEYE_LANTERN_EMPTY_LUNAR_QUEST)
			&& !owns.test(ItemID.BULLSEYE_LANTERN_UNLIT_LUNAR_QUEST) && !owns.test(ItemID.BULLSEYE_LANTERN_LIT_LUNAR_QUEST))
			result.add(0, LD_CABIN);
		if (hasOiledLamp())
		{
			result.remove(LD_TAR);
			result.remove(LD_OIL);
		}
		else if (oilReady || owns.test(ItemID.SWAMP_TAR)) result.remove(LD_TAR);
		if (owns.test(ItemID.BULLSEYE_LANTERN_LIT_LUNAR_QUEST)) result.remove(LD_LANTERN);
		result.removeAll(wiped);

		if (owns.test(ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_FULL))
		{
			result.removeAll(List.of(LD_YAGA, LD_TOOTH, LD_POTION));
		}
		else
		{
			if (stage == 140 && VIALS.stream().noneMatch(owns::test)) result.add(0, LD_YAGA);
			if (VIALS.stream().anyMatch(owns::test)) result.remove(LD_YAGA);
			if (owns.test(ItemID.SUQKA_TOOTH) || owns.test(ItemID.LUNAR_GROUNDTOOTH)) result.remove(LD_TOOTH);
		}
		int charged = owns.test(ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF) ? 4 : owns.test(ItemID.DRAMEN_STAFF_WATER) ? 3
			: owns.test(ItemID.DRAMEN_STAFF_FIRE) ? 2 : owns.test(ItemID.DRAMEN_STAFF_AIR) ? 1 : 0;
		result.removeAll(List.of(LD_AIR, LD_FIRE, LD_WATER, LD_EARTH).subList(0, charged));
		if (hasPiece(0)) result.removeAll(List.of(LD_ORE, LD_BAR, LD_HELM));
		else if (owns.test(ItemID.QUEST_LUNAR_MAGIC_BAR)) result.removeAll(List.of(LD_ORE, LD_BAR));
		else if (owns.test(ItemID.QUEST_LUNAR_MAGIC_ORE)) result.remove(LD_ORE);
		if (hasPiece(1)) result.remove(LD_CAPE);
		if (hasPiece(2)) result.removeAll(List.of(LD_METEORA, LD_TIARA, LD_AMULET));
		else
		{
			if (metMeteora) result.remove(LD_METEORA);
			if (owns.test(ItemID.LUNAR_TIARA)) result.remove(LD_TIARA);
		}
		if (hasPiece(3)) result.removeAll(List.of(LD_SELENE, LD_RING));
		else if (metSelene) result.remove(LD_SELENE);
		if (hidesNeeded == 0) result.remove(LD_HIDES);
		if (garmentsNeeded == 0) result.remove(LD_CLOTHES);
		if (stage >= 165 && stage < 180 && !inDream(player)) result.add(0, LD_DREAM);
		if (needsSeal()) result.add(0, LD_SEAL);
		return result;
	}

	static boolean inDream(WorldPoint point)
	{
		return in(point, 1728, 5056, 1840, 5119) && point.getPlane() == 2;
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inDream(point)) return LD_DREAM.destination;
		if (in(point, 2300, 10313, 2370, 10354)) return LD_ORE.destination;
		if (in(point, 2449, 4644, 2453, 4649)) return LD_YAGA.destination;
		if (in(point, 2832, 4826, 2855, 4849)) return LD_AIR.destination;
		if (in(point, 2570, 4815, 2615, 4856)) return LD_FIRE.destination;
		if (in(point, 2704, 4820, 2733, 4846)) return LD_WATER.destination;
		if (in(point, 2644, 4820, 2675, 4856)) return LD_EARTH.destination;
		return point;
	}

	static boolean in(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
