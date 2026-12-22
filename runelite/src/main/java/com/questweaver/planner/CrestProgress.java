package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Avan's dialogue stage does not distinguish mining, smelting, and crafting. */
final class CrestProgress
{
	static final List<Fish> CALEB_FISH = List.of(
		new Fish("shrimps", ItemID.SHRIMP, ItemID.RAW_SHRIMP, 1),
		new Fish("salmon", ItemID.SALMON, ItemID.RAW_SALMON, 25),
		new Fish("tuna", ItemID.TUNA, ItemID.RAW_TUNA, 30),
		new Fish("bass", ItemID.BASS, ItemID.RAW_BASS, 43),
		new Fish("swordfish", ItemID.SWORDFISH, ItemID.RAW_SWORDFISH, 45));
	private static final Set<Integer> DISEASE_CURES = Set.of(ItemID.RELICYMS_BALM4, ItemID.RELICYMS_BALM3,
		ItemID.RELICYMS_BALM2, ItemID.RELICYMS_BALM1, ItemID.BRUTAL_RELICYMS_BALM2, ItemID.BRUTAL_RELICYMS_BALM1);
	static final List<Integer> POISON_CURES = Stream.concat(
		Stream.of(ItemID._1DOSEANTIPOISON, ItemID._1DOSE2ANTIPOISON),
		ItemCollections.ANTIPOISONS.getItems().stream().filter(id -> !DISEASE_CURES.contains(id)))
		.distinct().collect(Collectors.toUnmodifiableList());

	static final class Fish
	{
		final String name;
		final int cooked;
		final int raw;
		final int cookingLevel;

		Fish(String name, int cooked, int raw, int cookingLevel)
		{
			this.name = name;
			this.cooked = cooked;
			this.raw = raw;
			this.cookingLevel = cookingLevel;
		}
	}

	final boolean ring;
	final boolean necklace;
	final int goldOre;
	final int goldBars;
	final int goldNeeded;
	private final boolean pieces;
	private final boolean crest;

	CrestProgress(IntUnaryOperator available)
	{
		ring = available.applyAsInt(ItemID.PERFECT_RUBY_RING) > 0;
		necklace = available.applyAsInt(ItemID.PERFECT_RUBY_NECKLACE) > 0;
		goldOre = available.applyAsInt(ItemID.PERFECT_GOLD_ORE);
		goldBars = available.applyAsInt(ItemID.PERFECT_GOLD_BAR);
		goldNeeded = (ring ? 0 : 1) + (necklace ? 0 : 1);
		pieces = available.applyAsInt(ItemID.JOHNATHON_CREST) > 0 && available.applyAsInt(ItemID.CALEB_CREST) > 0
			&& available.applyAsInt(ItemID.AVAN_CREST) > 0;
		crest = available.applyAsInt(ItemID.FAMILY_CREST) > 0;
	}

	Stop next(int stage)
	{
		if (stage >= 1 && stage <= 3) return FC_CALEB;
		if (stage == 7)
		{
			if (goldNeeded == 0) return FC_DELIVER;
			if (goldOre + goldBars < goldNeeded) return FC_MINE;
			return goldBars < goldNeeded ? FC_SMELT : FC_CRAFT;
		}
		if (stage >= 10) return crest ? FC_FINISH : pieces ? FC_ASSEMBLE : FC_CHRONOZON;
		return null;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FC_MINE: return Map.of(Skill.MINING, 40);
			case CheckpointId.FC_SMELT: return Map.of(Skill.SMITHING, 40);
			case CheckpointId.FC_CRAFT: return Map.of(Skill.CRAFTING, 40);
			case CheckpointId.FC_CHRONOZON: return Map.of(Skill.MAGIC, 59);
			default: return Map.of();
		}
	}

	static boolean underground(WorldPoint point)
	{
		return point != null && (point.getX() >= 2691 && point.getX() <= 2749 && point.getY() >= 9665 && point.getY() <= 9720
			|| point.getX() >= 3073 && point.getX() <= 3145 && point.getY() >= 9820 && point.getY() <= 10000);
	}
}
