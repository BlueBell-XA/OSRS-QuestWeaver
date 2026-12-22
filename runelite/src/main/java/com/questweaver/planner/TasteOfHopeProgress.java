package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Tracks the intermediate quest items that change the next Meiyerditch visit. */
final class TasteOfHopeProgress
{
	static final WorldPoint VER_SINHAZA = new WorldPoint(3668, 3217, 0);
	static final WorldPoint DARKMEYER_ARRIVAL = new WorldPoint(3592, 3337, 0);
	private static final int MEDALLION_COST = 12;

	private final int stage;
	private final boolean hasWaterOrPotion;
	private final boolean sickleMounted;
	private final boolean sickleEnchanted;
	private final boolean hasFlail;
	private final boolean collectRod;
	final boolean preferTablet;

	TasteOfHopeProgress(Client client, int stage, TripSupplies.Snapshot items, IntPredicate owns)
	{
		this.stage = stage;
		hasWaterOrPotion = owns.test(ItemID.VIAL_WATER) || owns.test(ItemID.MYQ4_POTION_UNFINISHED_WATER)
			|| owns.test(ItemID.MYQ4_POTION_WATER);
		sickleMounted = owns.test(ItemID.SILVER_SICKLE_EMERALD);
		sickleEnchanted = owns.test(ItemID.SILVER_SICKLE_ENCHANTED);
		hasFlail = owns.test(ItemID.IVANDIS_FLAIL);
		boolean stockKnown = items != null && (!items.bankAccess || items.bank.isPresent());
		collectRod = stockKnown && ItemCollections.ROD_OF_IVANDIS.getItems().stream().noneMatch(owns::test)
			&& client.getVarbitValue(VarbitID.MYQ4_VELIAF_ROD) == 0;
		boolean canEnchant = client.getVarbitValue(VarbitID.SPELLBOOK) == 0 && client.getBoostedSkillLevel(Skill.MAGIC) >= 27;
		preferTablet = !canEnchant || owns.test(ItemID.POH_TABLET_ENCHANTEMERALD);
	}

	Stop next()
	{
		if (stage == 80 || stage == 81) return hasWaterOrPotion ? HOPE_TEST_POTION : HOPE_WATER;
		if (stage == 125 || stage == 130)
		{
			if (hasFlail) return HOPE_ARM;
			if (sickleEnchanted) return collectRod ? HOPE_RECLAIM_ROD : HOPE_ASSEMBLE;
			return sickleMounted ? HOPE_ENCHANT : HOPE_GEM;
		}
		return null;
	}

	static boolean insideExtension(WorldPoint point)
	{
		return within(point, 3644, 3199, 3698, 3244) || within(point, 3592, 9671, 3600, 9683)
			|| within(point, 3588, 9609, 3606, 9619) || inRanisArena(point);
	}

	static boolean inRanisArena(WorldPoint point)
	{
		return within(point, 2075, 4888, 2085, 4895);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (within(point, 3592, 9671, 3600, 9683)) return HOPE_SERAFINA.destination;
		if (within(point, 3588, 9609, 3606, 9619)) return HOPE_RAL.destination;
		if (inRanisArena(point)) return HOPE_RANIS.destination;
		return point;
	}

	static boolean interior(Stop stop, WorldPoint point)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.HOPE_START: case CheckpointId.HOPE_SAFALAAN: case CheckpointId.HOPE_RUBBLE: case CheckpointId.HOPE_HARPERT: case CheckpointId.HOPE_SPY:
			case CheckpointId.HOPE_REPORT: case CheckpointId.HOPE_FLAYGIAN: case CheckpointId.HOPE_SAFALAAN_NOTES: case CheckpointId.HOPE_SERAFINA: case CheckpointId.HOPE_WATER:
			case CheckpointId.HOPE_TEST_POTION: case CheckpointId.HOPE_BLOOD: case CheckpointId.HOPE_OLD_NOTES: case CheckpointId.HOPE_ABOMINATION: case CheckpointId.HOPE_AFTER_ABOMINATION:
			case CheckpointId.HOPE_RAL: case CheckpointId.HOPE_VERTIDA: case CheckpointId.HOPE_GEM: case CheckpointId.HOPE_ENCHANT: case CheckpointId.HOPE_ASSEMBLE: case CheckpointId.HOPE_ARM:
			case CheckpointId.HOPE_KAEL: case CheckpointId.HOPE_RANIS: case CheckpointId.HOPE_DEBRIEF: case CheckpointId.HOPE_FINISH:
				return HallowvaleProgress.insideMeiyerditch(point);
			case CheckpointId.HOPE_RECLAIM_ROD: return within(point, 3489, 9622, 3500, 9632);
			default: return false;
		}
	}

	static TravelLeg medallion(WorldPoint from, WorldPoint to)
	{
		return medallion(from, to, false);
	}

	static TravelLeg medallion(WorldPoint from, WorldPoint to, boolean darkmeyerUnlocked)
	{
		if (from == null || to == null || from.getPlane() != 0 || from.getY() >= 3520 || from.getY() < 2900
			|| !HallowvaleProgress.insideMeiyerditch(to)) return null;
		boolean useDarkmeyer = darkmeyerUnlocked && DARKMEYER_ARRIVAL.distanceTo2D(to) < VER_SINHAZA.distanceTo2D(to);
		WorldPoint arrival = useDarkmeyer ? DARKMEYER_ARRIVAL : VER_SINHAZA;
		int remaining = arrival.distanceTo2D(to);
		var boat = HallowvaleProgress.crossing(from, to);
		int walking = boat == null ? from.distanceTo2D(to) : boat.cost(from, to);
		if (remaining + MEDALLION_COST >= walking) return null;
		String destination = useDarkmeyer ? "Darkmeyer" : "Ver Sinhaza";
		return new TravelLeg(from, arrival, "Drakan’s medallion", "Teleport to " + destination + " with Drakan’s medallion.",
			"Teleport to " + destination, MEDALLION_COST);
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
