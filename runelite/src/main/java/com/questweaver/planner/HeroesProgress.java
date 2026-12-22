package com.questweaver.planner;

import com.questhelper.helpers.quests.heroesquest.HeroesQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The three proofs can be pursued independently after the same opening conversation. */
final class HeroesProgress
{
	static final List<Integer> GLOVES = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
	static final List<Integer> OILY_RODS = List.of(ItemID.OILY_FISHING_ROD, ItemID.FISHINGROD_PEARL_OILY);
	static final Map<Integer, Integer> DISGUISE_PRICES = Map.of(ItemID.BLACK_FULL_HELM, 1_372,
		ItemID.BLACK_PLATEBODY, 3_840, ItemID.BLACK_PLATELEGS, 2_496);
	private static final Map<Skill, Integer> PROOF_LEVELS = Map.of(Skill.HERBLORE, 25, Skill.FISHING, 53,
		Skill.COOKING, 53, Skill.MINING, 50);
	final boolean blackArm;
	final boolean oily;
	final boolean dustyKey;
	final boolean dustyOnRing;
	final boolean pipe;
	final boolean insideTaverley;
	final boolean insideMansion;
	final boolean insideIceCave;
	final boolean armbandEarned;
	private final boolean cooked;
	private final boolean armband;
	private final boolean feather;
	private final boolean gloved;
	private final boolean raw;
	private final boolean slime;
	private final boolean oil;
	private final boolean candlestick;
	private final boolean looseKey;
	private final boolean gripKeys;
	private final boolean onEntrana;
	final boolean deepTaverley;
	private final boolean inPhoenixRoom;
	private final int stage;
	private final Map<Skill, Integer> boosted = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> baseXp = new EnumMap<>(Skill.class);

	HeroesProgress(Client client, WorldPoint player, int stage, IntPredicate owns, boolean dustyOnRing)
	{
		this.stage = stage;
		this.dustyOnRing = dustyOnRing && owns.test(ItemID.FAVOUR_KEY_RING);
		blackArm = client.getVarpValue(VarPlayerID.BLACKARMGANG) >= 4;
		PROOF_LEVELS.keySet().forEach(skill -> {
			boosted.put(skill, client.getBoostedSkillLevel(skill));
			baseXp.put(skill, client.getSkillExperience(skill));
		});
		pipe = client.getBoostedSkillLevel(Skill.AGILITY) >= 70;
		cooked = owns.test(ItemID.LAVA_EEL);
		raw = owns.test(ItemID.RAW_LAVA_EEL);
		armband = owns.test(ItemID.MASTER_THIEF_ARMBAND);
		feather = owns.test(ItemID.HOT_FEATHER);
		gloved = GLOVES.stream().anyMatch(owns::test);
		oily = OILY_RODS.stream().anyMatch(owns::test);
		slime = owns.test(ItemID.BLAMISH_SNAIL_SLIME);
		oil = owns.test(ItemID.BLAMISH_OIL);
		dustyKey = owns.test(ItemID.DUSTY_KEY) || this.dustyOnRing;
		candlestick = owns.test(ItemID.PETECANDLESTICK);
		looseKey = owns.test(ItemID.MISC_KEY);
		gripKeys = owns.test(ItemID.GRIP_KEYS);
		armbandEarned = stage >= (blackArm ? 13 : 6);
		onEntrana = RegionalRoute.entranaIsland(player);
		insideTaverley = inTaverley(player);
		deepTaverley = insideTaverley && (within(player, 2816, 9760, 2880, 9855)
			|| within(player, 2880, 9760, 2907, 9793) || within(player, 2889, 9793, 2923, 9815)
			|| within(player, 2907, 9772, 2928, 9793));
		insideMansion = within(player, 2764, 3188, 2782, 3199);
		inPhoenixRoom = within(player, 2780, 3197, 2782, 3198);
		insideIceCave = inIceCave(player);
	}

	List<List<Stop>> lanes()
	{
		return List.of(eel(), gang(), feather());
	}

	private List<Stop> eel()
	{
		if (cooked) return List.of();
		if (raw) return List.of(HE_COOK);
		var steps = new ArrayList<Stop>();
		if (!oily)
		{
			if (!oil && !slime) steps.add(HE_GERRANT);
			steps.add(HE_OIL);
		}
		if (!insideTaverley) steps.add(HE_TAV_ENTRY);
		if (!deepTaverley && !pipe && !dustyKey) steps.add(HE_DUSTY);
		steps.add(HE_FISH);
		steps.add(HE_COOK);
		return steps;
	}

	private List<Stop> gang()
	{
		if (armband) return List.of();
		Stop claim = blackArm ? HE_KATRINE_RETURN : HE_STRAVEN_RETURN;
		// A candlestick on its own does not show that this character took part in the heist.
		if (armbandEarned || candlestick && stage >= (blackArm ? 12 : 5)) return List.of(claim);
		var steps = new ArrayList<Stop>();
		if (blackArm)
		{
			if (stage < 7) steps.add(HE_KATRINE);
			if (stage < 9) steps.add(HE_TROBERT);
			if (!insideMansion) steps.add(HE_MANSION);
			if (!gripKeys && stage < 12) steps.add(HE_BLACK_GRIP);
			steps.add(HE_CHEST);
		}
		else
		{
			if (stage < 2) steps.add(HE_STRAVEN);
			if (stage < 4) steps.add(HE_ALFONSE);
			if (!looseKey && !inPhoenixRoom && stage < 5) steps.add(HE_PHOENIX_KEY);
			if (stage < 5) steps.add(HE_PHOENIX_GRIP);
			steps.add(HE_PHOENIX_CANDLE);
		}
		steps.add(claim);
		return steps;
	}

	private List<Stop> feather()
	{
		if (feather) return List.of();
		var steps = new ArrayList<Stop>();
		if (!gloved) steps.add(HE_ICE);
		if (!onEntrana) steps.add(HE_ENTRANA);
		steps.add(HE_FIREBIRD);
		return steps;
	}

	SkillGap gate(Stop stop)
	{
		Skill skill;
		switch (stop.ordinal())
		{
			case CheckpointId.HE_OIL:
				skill = oil ? null : Skill.HERBLORE;
				break;
			case CheckpointId.HE_TAV_ENTRY:
			case CheckpointId.HE_FISH:
				skill = Skill.FISHING;
				break;
			case CheckpointId.HE_COOK:
				skill = Skill.COOKING;
				break;
			case CheckpointId.HE_ICE:
				skill = insideIceCave ? null : Skill.MINING;
				break;
			default: return null;
		}
		if (skill == null) return null;
		int required = PROOF_LEVELS.get(skill);
		if (boosted.get(skill) >= required) return null;
		return new SkillGap(stop, skill, required, Math.max(0, Experience.getXpForLevel(required) - baseXp.get(skill)));
	}

	static HeroesQuest.Proof proof(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.HE_GERRANT:
			case CheckpointId.HE_OIL:
			case CheckpointId.HE_TAV_ENTRY:
			case CheckpointId.HE_DUSTY:
			case CheckpointId.HE_FISH:
			case CheckpointId.HE_COOK: return HeroesQuest.Proof.EEL;
			case CheckpointId.HE_ICE:
			case CheckpointId.HE_ENTRANA:
			case CheckpointId.HE_FIREBIRD: return HeroesQuest.Proof.FEATHER;
			case CheckpointId.HE_START:
			case CheckpointId.HE_FINISH: return null;
			default: return HeroesQuest.Proof.ARMBAND;
		}
	}

	static WorldPoint surfaceAnchor(WorldPoint point)
	{
		if (inTaverley(point)) return HE_TAV_ENTRY.destination;
		if (inIceCave(point)) return HE_ICE.destination;
		return point;
	}

	static boolean inTaverley(WorldPoint point)
	{
		return within(point, 2816, 9668, 2973, 9855);
	}

	static boolean inIceCave(WorldPoint point)
	{
		return within(point, 2811, 9897, 2899, 9977);
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
