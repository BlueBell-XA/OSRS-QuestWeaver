package com.questweaver.planner;

import com.questhelper.helpers.quests.legendsquest.LegendsQuest.PlanningProgress;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Item and location evidence resolves the shaman's cave stages shared by several tasks. */
final class LegendsProgress
{
	static final List<Integer> BLESSED_BOWLS = List.of(ItemID.GOLDBOWLBLESS_EMPTY, ItemID.GOLDBOWLBLESS_WATER, ItemID.GOLDBOWLBLESS_PURE);
	static final List<Integer> BOWLS = List.of(ItemID.GOLDBOWL_EMPTY, ItemID.GOLDBOWLBLESS_EMPTY,
		ItemID.GOLDBOWLBLESS_WATER, ItemID.GOLDBOWLBLESS_PURE);
	private final int stage;
	private final WorldPoint player;
	private final IntPredicate owns;
	private final PlanningProgress known;
	final boolean lowerCave;
	final boolean challengeCave;
	final boolean gemRoom;
	final boolean hasBravery;
	final boolean ardrigalNeeded;
	final boolean snakeWeedNeeded;
	final int wallRunes;
	final boolean ropeReady;

	LegendsProgress(int stage, WorldPoint player, IntPredicate owns, PlanningProgress known)
	{
		this.stage = stage;
		this.player = player;
		this.owns = owns;
		this.known = known;
		lowerCave = bounds(player, 2754, 9316, 2771, 9340) || bounds(player, 2772, 9316, 2779, 9330);
		challengeCave = bounds(player, 2369, 4672, 2430, 4736);
		gemRoom = bounds(player, 2753, 9281, 2785, 9299) || bounds(player, 2754, 9300, 2778, 9307)
			|| bounds(player, 2754, 9308, 2771, 9313);
		hasBravery = owns.test(ItemID.BRAVERY_POT);
		ardrigalNeeded = !hasBravery && !owns.test(ItemID.ARDRIGAL) && !owns.test(ItemID.ARDRIGAL_SOL)
			&& !owns.test(ItemID.UNIDENTIFIED_ARDRIGAL);
		snakeWeedNeeded = !hasBravery && !owns.test(ItemID.SNAKE_WEED) && !owns.test(ItemID.SNAKEWEED_SOL)
			&& !owns.test(ItemID.UNIDENTIFIED_SNAKE_WEED);
		wallRunes = Math.min(5, Math.max(0, known.wallRunes));
		ropeReady = lowerCave && known.ropeReady;
	}

	List<Stop> remaining(List<Stop> route)
	{
		Stop first = next();
		if (first == null) return null;
		var tail = route.subList(route.indexOf(first), route.size());
		if (stage == 1)
			return tail.stream().filter(stop -> !surveyed(stop)).collect(Collectors.toList());
		if (stage == 15 && !hasBravery)
			return tail.stream().filter(stop -> (stop != LG_ARDRIGAL || ardrigalNeeded)
				&& (stop != LG_SNAKEWEED || snakeWeedNeeded)).collect(Collectors.toList());
		return tail;
	}

	private Stop next()
	{
		if (stage == 1)
		{
			if (owns.test(ItemID.THKARAMJAMAPCOMP)) return LG_ROARER;
			if (!surveyed(LG_WEST)) return LG_WEST;
			if (!surveyed(LG_MIDDLE)) return LG_MIDDLE;
			return surveyed(LG_EAST) ? LG_ROARER : LG_EAST;
		}
		if (stage >= 5 && stage <= 7)
			return known.inspectedFire || owns.test(ItemID.GOLDBOWLPIC) ? LG_SKETCH : LG_CAVE;
		if (stage >= 8 && stage <= 11)
		{
			if (owns.test(ItemID.BOOK_OF_BINDING))
			{
				if (owns.test(ItemID.GOLDBOWLBLESS_PURE)) return LG_FREE;
				if (owns.test(ItemID.GOLDBOWL_EMPTY)) return LG_BLESS;
				if (BLESSED_BOWLS.stream().anyMatch(owns::test)) return LG_WATER;
				return LG_BOWL;
			}
			if (gemRoom || lowerCave) return LG_GEMS;
			if (pastHeavyGate()) return LG_RUNES;
			if (pastLock()) return LG_BOULDERS;
			if (pastBookcase()) return LG_LOCK;
			return LG_BOOKCASE;
		}
		if (stage == 15)
		{
			if (lowerCave) return LG_WINCH;
			if (hasBravery) return LG_ORB;
			if (ardrigalNeeded) return LG_ARDRIGAL;
			return snakeWeedNeeded ? LG_SNAKEWEED : LG_BREW;
		}
		if (stage >= 40 && stage < 50) return owns.test(ItemID.THTOTEMPOLEGIFT) ? LG_REPORT : LG_TOKEN;
		return null;
	}

	private boolean surveyed(Stop stop)
	{
		if (stop == LG_WEST) return (known.mappedSections & 1) != 0;
		if (stop == LG_MIDDLE) return (known.mappedSections & 2) != 0;
		return stop == LG_EAST && (known.mappedSections & 4) != 0;
	}

	int sheetsLeft(Stop stop)
	{
		if (stop == LG_EAST) return 1;
		if (stop == LG_MIDDLE) return surveyed(LG_EAST) ? 1 : 2;
		return 3 - Integer.bitCount(known.mappedSections & 7);
	}

	int trainingLeft()
	{
		return Math.max(0, Math.min(4, (70 - stage) / 5));
	}

	boolean needsOrb(Stop stop)
	{
		return stop == LG_ORB || stop.ordinal() >= LG_CRYSTALS.ordinal() && stop.ordinal() <= LG_SOURCE.ordinal()
			&& !lowerCave && !challengeCave;
	}

	Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.LG_WEST:
			case CheckpointId.LG_MIDDLE:
			case CheckpointId.LG_EAST: return Map.of(Skill.CRAFTING, 50);
			case CheckpointId.LG_BOOKCASE: return Map.of(Skill.AGILITY, 50);
			case CheckpointId.LG_LOCK: return Map.of(Skill.THIEVING, 50);
			case CheckpointId.LG_BOULDERS: return Map.of(Skill.MINING, 52, Skill.STRENGTH, 50);
			case CheckpointId.LG_BOWL: return Map.of(Skill.SMITHING, 50);
			case CheckpointId.LG_BLESS: return Map.of(Skill.PRAYER, 42);
			case CheckpointId.LG_BREW: return Map.of(Skill.HERBLORE, 45);
			case CheckpointId.LG_ORB: return Map.of(Skill.MAGIC, 56);
			case CheckpointId.LG_CRYSTALS: return needsOrb(stop) ? Map.of(Skill.AGILITY, 50, Skill.MAGIC, 56) : Map.of(Skill.AGILITY, 50);
			case CheckpointId.LG_ECHNED:
			case CheckpointId.LG_SOURCE:
				return needsOrb(stop) ? Map.of(Skill.STRENGTH, 50, Skill.MAGIC, 56) : Map.of(Skill.STRENGTH, 50);
			case CheckpointId.LG_TREE: return Map.of(Skill.HERBLORE, 45, Skill.WOODCUTTING, 50);
			default: return needsOrb(stop) ? Map.of(Skill.MAGIC, 56) : Map.of();
		}
	}

	private boolean pastBookcase()
	{
		return bounds(player, 2804, 9332, 2812, 9342) || bounds(player, 2799, 9336, 2803, 9341);
	}

	private boolean pastLock()
	{
		return bounds(player, 2807, 9314, 2812, 9331);
	}

	private boolean pastHeavyGate()
	{
		return bounds(player, 2785, 9276, 2823, 9313) || bounds(player, 2774, 9300, 2784, 9313);
	}

	static boolean inJungle(WorldPoint point)
	{
		return bounds(point, 2753, 2873, 2940, 2939) || bounds(point, 2941, 2875, 2985, 2948);
	}

	static boolean underground(WorldPoint point)
	{
		return bounds(point, 2749, 9275, 2817, 9345) || bounds(point, 2369, 4672, 2430, 4736);
	}

	static WorldPoint surfaceAnchor(WorldPoint point)
	{
		return underground(point) ? LG_CAVE.destination : point;
	}

	private static boolean bounds(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
