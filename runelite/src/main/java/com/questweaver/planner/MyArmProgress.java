package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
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

/** Tracks the remaining fertiliser and distinguishes preparation from the quest's scripted crossings. */
final class MyArmProgress
{
	static final List<Integer> MACHETES = List.of(ItemID.MACHETTE, ItemID.MACHETTE_OPAL, ItemID.MACHETTE_JADE, ItemID.MACHETTE_REDTOPAZ);
	static final List<Integer> CROP_CARE = List.of(ItemID.PLANT_CURE, ItemID.BUCKET_SUPERCOMPOST, ItemID.BUCKET_ULTRACOMPOST);
	static final WorldPoint STRONGHOLD_DOOR = new WorldPoint(2839, 3690, 0);
	private final WorldPoint player;
	private final int phase;
	private final int planting;
	private final IntUnaryOperator owned;
	private final boolean knownStores;
	final int favour;
	final int dung;
	final int compost;
	final boolean handedTubers;

	MyArmProgress(Client client, WorldPoint player, int phase, TripSupplies.Snapshot items, IntUnaryOperator owned)
	{
		this.player = player;
		this.phase = phase;
		this.owned = owned;
		knownStores = items != null && (!items.bankAccess || items.bank.isPresent());
		favour = client.getVarbitValue(VarbitID.FAVOUR_PERCENTAGE);
		dung = Math.max(0, 3 - client.getVarbitValue(VarbitID.MYARM_DUNG));
		compost = Math.max(0, 7 - client.getVarbitValue(VarbitID.MYARM_SUPERCOMPOST));
		planting = client.getVarbitValue(VarbitID.MYARM_FAKEPATCH);
		handedTubers = client.getVarbitValue(VarbitID.MYARM_TUBERS) > 0 || planting >= 9;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase == 0 && favour < 60) addFavour(route);
		if (knownStores && !inside(player) && (phase < 80 || phase >= 220)
			&& ItemCollections.CLIMBING_BOOTS.getItems().stream().noneMatch(id -> owned.applyAsInt(id) > 0))
			route.add(ARM_BOOTS);
		if (phase < 40) route.add(ARM_START);
		if (phase < 60) route.add(ARM_MYARM);
		if (phase < 80)
		{
			if (owned.applyAsInt(ItemID.MYARM_LUMP) == 0) route.add(ARM_LUMP);
			route.add(ARM_LUMP_HAND);
		}
		if (phase < 90) route.add(ARM_ROOF);
		if (phase < 100)
		{
			if (phase == 90 && owned.applyAsInt(ItemID.MYARM_BOOK) == 0) route.add(ARM_MANUAL_REPLACE);
			route.add(ARM_MANUAL);
		}
		if (phase < 110) route.add(ARM_BOOK_REPORT);
		if (phase < 120)
		{
			if (dung > owned.applyAsInt(ItemID.FEUD_CAMEL_POOH_BUCKET))
			{
				if (owned.applyAsInt(ItemID.CAMULET) > 0) route.add(ARM_DUNG_CAMEL);
				else
				{
					if (owned.applyAsInt(ItemID.SUPERHOT_KEBAB_SAUCE) == 0) route.add(ARM_SAUCE);
					route.add(ARM_DUNG_DESERT);
				}
			}
			if (dung > 0) route.add(ARM_DUNG_PATCH);
			if (compost > 0) route.add(ARM_COMPOST_PATCH);
		}
		if (phase < 150) route.add(ARM_TRIP);
		if (phase < 160) route.add(ARM_BARNABY);
		if (phase < 170) route.add(ARM_BRIMHAVEN);
		if (phase < 180) route.add(ARM_TAI);
		if (phase < 210)
		{
			// The later Murcaily dialogue can continue after the favour has already been deducted.
			if (phase > 0 && phase < 190 && favour < 60) addFavour(route);
			route.add(ARM_TUBERS);
		}
		if (phase < 220) route.add(ARM_RETURN);
		if (phase >= 220 && phase < 250 && !handedTubers && owned.applyAsInt(ItemID.MYARM_HARDYTUBERS) == 0)
			route.add(ARM_TUBERS_REPLACE);
		if (phase < 240) route.add(ARM_ROC_PREP);
		if (phase < 250)
		{
			if (planting < 6) route.add(ARM_RAKE);
			if (!handedTubers) route.add(ARM_PLANT);
			if (planting < 9) route.add(ARM_DIBBER);
			route.add(ARM_CARE);
		}
		if (phase < 260) route.add(ARM_BABY);
		if (phase < 270) route.add(ARM_GIANT);
		if (phase < 280) route.add(ARM_SPADE);
		if (phase < 290) route.add(ARM_HARVEST);
		if (phase < 310) route.add(ARM_BURNT);
		route.add(ARM_FINISH);
		return route;
	}

	private void addFavour(List<Stop> route)
	{
		if (MACHETES.stream().noneMatch(id -> owned.applyAsInt(id) > 0)) route.add(ARM_MACHETE);
		route.add(ARM_FAVOUR);
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.ARM_FAVOUR: return Map.of(Skill.WOODCUTTING, 10);
			case CheckpointId.ARM_START: return Map.of(Skill.WOODCUTTING, 10, Skill.FARMING, 29);
			default: return Map.of();
		}
	}

	static boolean onRoof(WorldPoint point)
	{
		return LunarProgress.in(point, 2822, 3665, 2838, 3701);
	}

	static boolean inStronghold(WorldPoint point)
	{
		return LunarProgress.in(point, 2820, 10048, 2862, 10110);
	}

	private static boolean inside(WorldPoint point)
	{
		return onRoof(point) || inStronghold(point);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inside(point) ? STRONGHOLD_DOOR : point;
	}

	boolean staysInside(Stop stop)
	{
		return inside(player) && inside(stop.destination);
	}
}
