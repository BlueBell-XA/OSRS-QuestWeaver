package com.questweaver.planner;

import com.questhelper.collections.KeyringCollection;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Shared first-floor stock and the persistent machinery state of both workshops. */
final class ElementalWorkshopProgress
{
	static final WorldPoint ENTRANCE = new WorldPoint(2711, 3498, 0);
	static final List<Integer> SLASH_TOOLS = List.of(ItemID.KNIFE, ItemID.BRONZE_DAGGER, ItemID.IRON_DAGGER,
		ItemID.STEEL_DAGGER, ItemID.MITHRIL_DAGGER, ItemID.ADAMANT_DAGGER, ItemID.RUNE_DAGGER, ItemID.DRAGON_DAGGER,
		ItemID.BRONZE_SCIMITAR, ItemID.IRON_SCIMITAR, ItemID.STEEL_SCIMITAR, ItemID.MITHRIL_SCIMITAR,
		ItemID.ADAMANT_SCIMITAR, ItemID.RUNE_SCIMITAR, ItemID.DRAGON_SCIMITAR);
	static final List<Integer> NEEDLES = List.of(ItemID.NEEDLE, ItemID.COSTUMENEEDLE);
	static final List<Integer> COGS = List.of(ItemID.ELEM2_SMALLGEAR, ItemID.ELEM2_MEDGEAR, ItemID.ELEM2_BIGGEAR);
	static final int COAL_PER_BAR = 4;
	enum Floor { OUTSIDE, ENTRY, WORKSHOP, PRIMING, CATWALK, MIND }

	final Floor floor;
	final int sequelStage, bars, ore, firstTarget, secondTarget, jig, extractor;
	final boolean ringKey, hasKey, missingSmallCog, missingMediumCog, missingLargeCog, beatenBookMissing, bellows;
	final boolean pipeRepaired, clawInstalled, sortedPipes, cogsPlaced, barInMachine;
	private final IntUnaryOperator owned;
	private final boolean supplyKnown;
	private final boolean bookRead, bookCut, wallEntered, east, west, wheel, air, fire;
	private final boolean hatchOpen, hatchKeyRevealed;

	ElementalWorkshopProgress(Client client, ConfigManager config, WorldPoint player, IntUnaryOperator owned,
		IntUnaryOperator carried, boolean supplyKnown, int sequelStage, boolean canPrepareSequel)
	{
		this.owned = owned;
		this.supplyKnown = supplyKnown;
		this.sequelStage = sequelStage;
		floor = floor(player);
		ringKey = has(ItemID.FAVOUR_KEY_RING) && config != null && KeyringCollection.BATTERED_KEY.hasKeyOnKeyRing(config);
		hasKey = has(ItemID.ELEMENTAL_WORKSHOP_KEY) || ringKey;
		int firstBits = client.getVarpValue(VarPlayerID.ELEMENTAL_WORKSHOP_BITS);
		bookRead = (firstBits & (1 << 1)) != 0 || hasKey || has(ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK_SLASHED);
		bookCut = set(client, VarbitID.ELEMENTAL_WORKSHOP_KEY) || hasKey || has(ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK_SLASHED);
		wallEntered = (firstBits & (1 << 15)) != 0 || floor != Floor.OUTSIDE;
		east = set(client, VarbitID.ELEMENTAL_WORKSHOP_GATE2);
		west = set(client, VarbitID.ELEMENTAL_WORKSHOP_GATE1);
		wheel = set(client, VarbitID.ELEMENTAL_WORKSHOP_SWITCH);
		bellows = set(client, VarbitID.ELEMENTAL_WORKSHOP_BELLOWS);
		air = set(client, VarbitID.ELEMENTAL_WORKSHOP_BELLOWS_SWITCH);
		fire = set(client, VarbitID.ELEMENTAL_WORKSHOP_FIRE);
		bars = owned.applyAsInt(ItemID.ELEMENTAL_WORKSHOP_BAR);
		ore = owned.applyAsInt(ItemID.ELEMENTAL_WORKSHOP_ORE);
		firstTarget = preparationTarget(client, carried, canPrepareSequel);
		hatchOpen = set(client, VarbitID.ELEMENTAL_QUEST_2_HATCH) || sequelStage >= 5;
		hatchKeyRevealed = set(client, VarbitID.ELEMENTAL_QUEST_2_HIDE_KEY) || sequelStage >= 3;
		var fireState = client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_FIRE_STATE);
		clawInstalled = fireState != 0;
		pipeRepaired = set(client, VarbitID.ELEMENTAL_QUEST_2_WATER_STATE);
		sortedPipes = List.of(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_EARTH_PIPE_1_STATE),
			client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_EARTH_PIPE_2_STATE),
			client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_EARTH_PIPE_3_STATE)).containsAll(List.of(5, 6, 13));
		var cogs = List.of(client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_AIR_COG1),
			client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_AIR_COG2),
			client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_AIR_COG3));
		cogsPlaced = cogs.equals(List.of(1, 2, 3));
		missingSmallCog = !cogs.contains(1) && !has(COGS.get(0));
		missingMediumCog = !cogs.contains(2) && !has(COGS.get(1));
		missingLargeCog = !cogs.contains(3) && !has(COGS.get(2));
		jig = client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_JIG_STATE);
		extractor = client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_MIND_JIG);
		barInMachine = jig > 0 || fireState >= 2 || client.getVarbitValue(VarbitID.ELEMENTAL_QUEST_2_WATER_DOOR) >= 3;
		beatenBookMissing = supplyKnown && !has(ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK);
		secondTarget = extractor != 0 || has(ItemID.ELEM_PRIMED_BAR) || has(ItemID.ELEM_MIND_BAR) ? 0
			: (clawInstalled || has(ItemID.ELEM_BROKEN_FINGER) ? 0 : 1) + (barInMachine ? 0 : 1);
	}

	private int preparationTarget(Client client, IntUnaryOperator carried, boolean canPrepareSequel)
	{
		if (!canPrepareSequel || client.getBoostedSkillLevel(Skill.MAGIC) < 20
			|| client.getBoostedSkillLevel(Skill.SMITHING) < 20
			|| client.getBoostedSkillLevel(Skill.SMITHING) < 30
				&& client.getSkillExperience(Skill.SMITHING) + 5000 < Experience.getXpForLevel(30)) return 1;
		// Only reserve extra bars when their coal is already carried. Finishing the shield never needs a new coal trip for the sequel.
		int available = bars + carried.applyAsInt(ItemID.COAL) / COAL_PER_BAR;
		if (client.getBoostedSkillLevel(Skill.MINING) < 20) available = Math.min(available, bars + ore);
		return Math.max(1, Math.min(3, available));
	}

	private static boolean set(Client client, int id) { return client.getVarbitValue(id) > 0; }
	boolean has(int item) { return owned.applyAsInt(item) > 0; }
	boolean downstairs() { return floor != Floor.OUTSIDE && floor != Floor.ENTRY; }

	static Floor floor(WorldPoint point)
	{
		if (within(point, 2682, 9862, 2747, 9927, 0)) return Floor.WORKSHOP;
		if (within(point, 1946, 5144, 1964, 5165, 2)) return Floor.PRIMING;
		if (within(point, 1936, 5140, 1971, 5172, 3)) return Floor.CATWALK;
		if (within(point, 1946, 5129, 1972, 5164, 0)) return Floor.MIND;
		if (within(point, 2709, 3496, 2711, 3498, 0)) return Floor.ENTRY;
		return Floor.OUTSIDE;
	}

	private static boolean within(WorldPoint point, int x1, int y1, int x2, int y2, int plane)
	{
		return point != null && point.getPlane() == plane && point.getX() >= x1 && point.getX() <= x2
			&& point.getY() >= y1 && point.getY() <= y2;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.EW1_BELLOWS: return Map.of(Skill.CRAFTING, 20);
			case CheckpointId.EW1_ORE: case CheckpointId.EW2_ORE: return Map.of(Skill.MINING, 20);
			case CheckpointId.EW1_SMELT: case CheckpointId.EW1_FINISH: case CheckpointId.EW2_SMELT: return Map.of(Skill.SMITHING, 20);
			case CheckpointId.EW2_CLAW: case CheckpointId.EW2_FINISH: return Map.of(Skill.SMITHING, 30);
			case CheckpointId.EW2_POWER: return Map.of(Skill.MAGIC, 20);
			default: return Map.of();
		}
	}

	List<Stop> first()
	{
		var out = new ArrayList<Stop>();
		if (!bookRead || !bookCut)
		{
			if (!has(ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK)) out.add(EW1_BOOK);
			if (!bookRead) out.add(EW1_READ);
			if (!bookCut) out.add(EW1_SLASH);
		}
		else if (supplyKnown && !downstairs() && !hasKey) out.add(EW1_KEY);
		if (!wallEntered || !downstairs()) out.add(EW1_ENTER);
		if (!wheel)
		{
			if (!east && west) out.add(EW1_WATER_RESET);
			if (!east) out.add(EW1_WATER_EAST);
			if (!west || !east) out.add(EW1_WATER_WEST);
			out.add(EW1_WHEEL);
		}
		if (!bellows)
		{
			if (NEEDLES.stream().noneMatch(this::has)) out.add(EW1_NEEDLE);
			if (!has(ItemID.LEATHER)) out.add(EW1_LEATHER);
			out.add(EW1_BELLOWS);
		}
		if (!air) out.add(EW1_AIR);
		if (!fire)
		{
			if (!has(ItemID.ELEMENTAL_WORKSHOP_LAVA_BOWL_FULL))
			{
				if (!has(ItemID.ELEMENTAL_WORKSHOP_LAVA_BOWL)) out.add(EW1_BOWL);
				out.add(EW1_LAVA);
			}
			out.add(EW1_FIRE);
		}
		addMetal(out, firstTarget, bars, ore, EW1_ORE, EW1_SMELT);
		if (bookCut && supplyKnown && !has(ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK_SLASHED)) out.add(EW1_SLASHED_BOOK);
		out.add(EW1_FINISH);
		return out;
	}

	List<Stop> second(boolean afterFirst)
	{
		var out = new ArrayList<Stop>();
		if (sequelStage == 0) out.add(EW2_BOOK);
		if (sequelStage <= 1 || sequelStage == 2 && !hatchKeyRevealed && supplyKnown
			&& !has(ItemID.ELEMENTAL_WORKSHOP_2_NOTE)) out.add(EW2_READ);
		if (sequelStage <= 2 && !hatchKeyRevealed) out.add(EW2_SCROLL);
		if (sequelStage > 0 && beatenBookMissing && !afterFirst)
			out.add(0, EW2_BOOK);
		if (!downstairs())
		{
			if (supplyKnown && !hasKey && !afterFirst) out.add(EW2_KEY);
			out.add(EW2_ENTER);
		}
		if (!hatchOpen)
		{
			if (!has(ItemID.ELEMENTAL_WORKSHOP_2_KEY)) out.add(EW2_HATCH_KEY);
			out.add(EW2_HATCH);
		}
		if (has(ItemID.ELEM_MIND_BAR))
		{
			out.add(EW2_FINISH);
			return out;
		}
		if (extractor == 0)
		{
			if (!has(ItemID.ELEM_PRIMED_BAR))
			{
				machinery(out, afterFirst);
				if (!barInMachine) out.add(EW2_LOAD);
				if (jig < 2) out.add(EW2_HEAT);
				if (jig < 3) out.add(EW2_PRESS);
				if (jig < 4) out.add(EW2_QUENCH);
				if (jig < 5) out.add(EW2_DRY);
				out.add(EW2_PRIMED);
			}
			out.add(EW2_EXTRACTOR);
		}
		if (extractor < 2) out.add(EW2_POWER);
		out.add(EW2_MIND_BAR);
		out.add(EW2_FINISH);
		return out;
	}

	private void machinery(List<Stop> out, boolean afterFirst)
	{
		if (!clawInstalled && !has(ItemID.ELEM_BROKEN_FINGER) && !has(ItemID.ELEMENTAL_WORKSHOP_CLAW_BOOK))
			out.add(EW2_SCHEMATICS);
		int barsAtEntry = afterFirst ? Math.max(firstTarget, bars) - 1 : bars;
		int oreAtEntry = afterFirst ? Math.max(0, ore - Math.max(0, firstTarget - bars)) : ore;
		addMetal(out, secondTarget, barsAtEntry, oreAtEntry, EW2_ORE, EW2_SMELT);
		if (!clawInstalled)
		{
			if (!has(ItemID.ELEM_BROKEN_FINGER)) out.add(EW2_CLAW);
			out.add(EW2_CRANE);
		}
		if (!sortedPipes) out.add(EW2_PIPES);
		if ((!pipeRepaired && !has(ItemID.ELEM2_SPARE_PIPE)) || missingSmallCog || missingMediumCog || missingLargeCog)
			out.add(EW2_PARTS);
		if (!pipeRepaired) out.add(EW2_TANK_PIPE);
		if (!cogsPlaced) out.add(EW2_COGS);
	}

	private static void addMetal(List<Stop> out, int target, int bars, int ore, Stop quarry, Stop furnace)
	{
		if (bars + ore < target) out.add(quarry);
		if (bars < target) out.add(furnace);
	}
}
