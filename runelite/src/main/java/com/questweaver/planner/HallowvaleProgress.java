package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Restores the town, rooftop and lab route from observed quest state. */
final class HallowvaleProgress
{
	static final int CROSSING_COST = 16;
	static final WorldPoint BOATHOUSE = new WorldPoint(3523, 3170, 0);
	static final WorldPoint LANDING = new WorldPoint(3590, 3166, 0);
	private static final WorldPoint HIDEOUT = new WorldPoint(3639, 3249, 0);

	private final int stage;
	private final boolean launched;
	final boolean doorOpen;
	private final boolean ladderFixed;
	private final boolean ladderHeld;
	private final boolean keyHeld;
	private final boolean southSketch;
	private final boolean book;
	private final boolean labUnlocked;
	private final boolean replaceLetter;
	private final boolean replaceSealedLetter;
	final boolean handedInSketches;
	final boolean hasLabKey;
	final boolean foundLabRunes;
	final int chapters;

	HallowvaleProgress(Client client, int stage, TripSupplies.Snapshot items, IntPredicate owns)
	{
		this.stage = stage;
		launched = client.getVarbitValue(VarbitID.MYQ3_SEA_BOAT_VISIBLE) == 1;
		doorOpen = client.getVarbitValue(VarbitID.MYQ3_AGIL_GHETTO_LOCKED_DOOR) == 1;
		ladderFixed = client.getVarbitValue(VarbitID.MYQ3_AGIL_LADDERTOP_WALL) == 2;
		handedInSketches = client.getVarbitValue(VarbitID.MYQ3_SKETCHES_GIVEN) == 1;
		foundLabRunes = client.getVarbitValue(VarbitID.MYQ3_RUNECASE_SEARCHED) == 1;
		labUnlocked = client.getVarbitValue(VarbitID.MYQ3_STATUE_STATE) == 1;
		ladderHeld = owns.test(ItemID.MYQ3_SANGUINE_LADDER_TOP);
		keyHeld = owns.test(ItemID.MYQ3_AGIL_KEY_1);
		southSketch = owns.test(ItemID.MYQ3_CASTLE_SKETCH_3);
		book = owns.test(ItemID.MYQ3_HAEMALCHEMY_VOL_1);
		hasLabKey = owns.test(ItemID.MYQ3_LAB_ORNATE_KEY);
		boolean stockKnown = items != null && (!items.bankAccess || items.bank.isPresent());
		replaceLetter = stockKnown && !owns.test(ItemID.SANG_VELIAF_MESSAGE);
		replaceSealedLetter = stockKnown && !owns.test(ItemID.MYQ3_SAFALAAN_MESSAGE);
		chapters = chaptersIn(items);
	}

	List<Stop> remaining(List<Stop> route, WorldPoint player)
	{
		Stop next = next(player);
		if (next == HALLOW_RECOVER_LETTER)
		{
			var remaining = new java.util.ArrayList<>(route.subList(route.indexOf(HALLOW_VELIAF_LETTER), route.size()));
			remaining.add(0, next);
			return remaining;
		}
		if (next == HALLOW_RECOVER_SEALED) return List.of(next, HALLOW_FINISH);
		return next == null ? null : route.subList(route.indexOf(next), route.size());
	}

	private Stop next(WorldPoint player)
	{
		if (stage >= 30 && stage < 60)
		{
			if (insideCity(player)) return HALLOW_CITIZEN;
			return launched || stage >= 40 ? HALLOW_ENTER : HALLOW_LAUNCH;
		}
		if (stage == 65)
		{
			if (ladderFixed) return HALLOW_HIDEOUT;
			if (ladderHeld) return HALLOW_REPAIR;
			return doorOpen || keyHeld ? HALLOW_LADDER : HALLOW_POTS;
		}
		if (stage == 90 && replaceLetter) return HALLOW_RECOVER_LETTER;
		if (stage == 250) return southSketch ? HALLOW_FIREPLACE : HALLOW_LAST_SKETCH;
		if (stage == 260 && handedInSketches) return hasLabKey ? HALLOW_LAB_OPEN : HALLOW_LAB_KEY;
		if (stage >= 270 && stage < 290)
		{
			if (labUnlocked) return HALLOW_BOOK;
			return hasLabKey ? HALLOW_LAB_OPEN : HALLOW_LAB_KEY;
		}
		if (stage >= 290 && stage < 310) return book ? HALLOW_HAND_BOOK : HALLOW_BOOK;
		if (stage == 310 && replaceSealedLetter) return HALLOW_RECOVER_SEALED;
		return null;
	}

	static int chaptersIn(TripSupplies.Snapshot items)
	{
		if (items == null) return 0;
		return 3 * items.carried(ItemID.MYQ3_XP_TOME_3) + 2 * items.carried(ItemID.MYQ3_XP_TOME_2)
			+ items.carried(ItemID.MYQ3_XP_TOME_1);
	}

	static boolean insideCity(WorldPoint point)
	{
		return within(point, 3586, 3184, 3644, 3330);
	}

	static boolean onLanding(WorldPoint point)
	{
		return within(point, 3586, 3157, 3611, 3192);
	}

	static boolean onCastleWall(WorldPoint point)
	{
		return within(point, 3583, 3311, 3605, 3400) || within(point, 3520, 3331, 3582, 3387);
	}

	static boolean insideMeiyerditch(WorldPoint point)
	{
		return insideCity(point) || onLanding(point) || onCastleWall(point) || TasteOfHopeProgress.insideExtension(point) || SinsProgress.darkmeyer(point)
			|| within(point, 2376, 4616, 2399, 4638) || within(point, 3616, 9616, 3640, 9647)
			|| within(point, 3623, 9681, 3639, 9702);
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null) return null;
		boolean inside = insideMeiyerditch(from);
		if (inside == insideMeiyerditch(to)) return null;
		return inside
			? new TravelLeg(LANDING, BOATHOUSE, "Meiyerditch boat", "Take the boat back to Burgh de Rott.",
				"Sail to Burgh de Rott", CROSSING_COST)
			: new TravelLeg(BOATHOUSE, LANDING, "Burgh de Rott boat", "Board the repaired boat to Meiyerditch.",
				"Sail to Meiyerditch", CROSSING_COST);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (within(point, 3616, 9616, 3640, 9647)) return HIDEOUT;
		if (within(point, 3623, 9681, 3639, 9702)) return HALLOW_BOOK.destination;
		if (within(point, 2376, 4616, 2399, 4638)) return new WorldPoint(3641, 3315, 0);
		return TasteOfHopeProgress.surface(point);
	}

	static boolean interior(Stop stop, WorldPoint point)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.HALLOW_ENTER: case CheckpointId.HALLOW_CITIZEN: case CheckpointId.HALLOW_RAL: case CheckpointId.HALLOW_POTS: case CheckpointId.HALLOW_LADDER:
			case CheckpointId.HALLOW_REPAIR: case CheckpointId.HALLOW_HIDEOUT: case CheckpointId.HALLOW_RECOVER_LETTER: case CheckpointId.HALLOW_RETURN:
			case CheckpointId.HALLOW_SAFALAAN: case CheckpointId.HALLOW_NORTH: case CheckpointId.HALLOW_WEST: case CheckpointId.HALLOW_SOUTH: case CheckpointId.HALLOW_SARIUS:
			case CheckpointId.HALLOW_LAST_SKETCH: case CheckpointId.HALLOW_FIREPLACE: case CheckpointId.HALLOW_HAND_SKETCHES: case CheckpointId.HALLOW_LAB_KEY:
			case CheckpointId.HALLOW_LAB_OPEN: case CheckpointId.HALLOW_BOOK: case CheckpointId.HALLOW_HAND_BOOK: case CheckpointId.HALLOW_RECOVER_SEALED:
				return insideMeiyerditch(point);
			case CheckpointId.HALLOW_START: case CheckpointId.HALLOW_VELIAF_LETTER: case CheckpointId.HALLOW_WARN: case CheckpointId.HALLOW_FINISH:
				return within(point, 3489, 9622, 3500, 9632);
			case CheckpointId.HALLOW_DREZEL: case CheckpointId.HALLOW_WITNESS: return within(point, 3402, 9880, 3443, 9907);
			default: return false;
		}
	}

	private static boolean within(WorldPoint point, int minX, int minY, int maxX, int maxY)
	{
		return point != null && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
