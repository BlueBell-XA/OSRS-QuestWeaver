package com.questweaver.planner;

import com.questhelper.QuestHelperConfig;
import com.questhelper.requirements.widget.WidgetTextRequirement;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.config.ConfigManager;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The main quest stage stays at three across all three brothers’ errands. */
final class TaiTrioProgress
{
	private static final String JOURNAL_KEY = "taiTrioEvidence";
	private static final int READ = 1, LUBUFU = 2, VESSEL = 4, RESEARCH = 8, HUNT = 16, POTION = 32, SPEAR = 64,
		BEAST = 128, RUM = 256, SANDWICH = 512, BONES = 1024, MANUAL = 2048;
	static final List<Integer> CLEAN_SPEARS = List.of(ItemID.IRON_SPEAR, ItemID.STEEL_SPEAR, ItemID.MITHRIL_SPEAR,
		ItemID.ADAMANT_SPEAR, ItemID.RUNE_SPEAR, ItemID.DRAGON_SPEAR);
	static final List<Integer> POISONED_SPEARS = List.of(ItemID.TBWT_IRON_SPEAR_KP, ItemID.TBWT_STEEL_SPEAR_KP,
		ItemID.TBWT_MITHRIL_SPEAR_KP, ItemID.TBWT_ADAMANT_SPEAR_KP, ItemID.TBWT_RUNE_SPEAR_KP, ItemID.TBWT_DRAGON_SPEAR_KP);
	private static final WidgetTextRequirement JOURNAL_TITLE = new WidgetTextRequirement(InterfaceID.Questjournal.TITLE,
		"Tai Bwo Wannai Trio");
	private static final Map<Integer, WidgetTextRequirement> JOURNAL_FLAGS = Map.ofEntries(
		Map.entry(LUBUFU, journal("<str>I have given Lubufu 20 Karambwanji.")),
		Map.entry(VESSEL, journal("<str>He has successfully caught a Karambwan.")),
		Map.entry(RESEARCH, journal("to <col=800000>Tinsay<col=000080> and retrieve", "<str>retrieved crafting instructions for Tiadeche.")),
		Map.entry(HUNT, journal("He appears to be having difficulty in the hunt.")),
		Map.entry(POTION, journal("<str>I have increased his agility to match the Shaikahan's.")),
		Map.entry(SPEAR, journal("<str>I have give him a stronger and Karambwan poisoned spear.")),
		Map.entry(BEAST, journal("<str>Tamayu has slain the Shaikahan!")),
		Map.entry(RUM, journal("<str>I have given him sliced banana in Karamja rum.")),
		Map.entry(SANDWICH, journal("<str>I have given him a seaweed in monkey skin sandwich.")),
		Map.entry(BONES, journal("<str>I have given him a burnt Jogre bones marinated in")),
		Map.entry(MANUAL, journal("<str>retrieved crafting instructions for Tiadeche.")));
	private static final Map<Integer, WidgetTextRequirement> HAND_INS = Map.of(
		LUBUFU, new WidgetTextRequirement(193, 2, "You hand Lubufu 20 raw Karambwanji."),
		VESSEL, new WidgetTextRequirement(InterfaceID.Objectbox.TEXT, "You hand over the Karambwan vessel to Tiadeche."),
		POTION, new WidgetTextRequirement(InterfaceID.Objectbox.TEXT, "You hand over the agility potion to Tamayu."),
		SPEAR, new WidgetTextRequirement(InterfaceID.Objectbox.TEXT, "You hand the spear to Tamayu."),
		RUM, new WidgetTextRequirement(InterfaceID.Objectbox.TEXT, "You hand Tinsay the sliced bananas in Karamjan rum."),
		SANDWICH, new WidgetTextRequirement(InterfaceID.Objectbox.TEXT, "You hand Tinsay the seaweed in monkey skin sandwich."),
		BONES, new WidgetTextRequirement(InterfaceID.Objectbox.TEXT, "You hand Tinsay the burnt Jogre bones marinated"));
	private static final Map<Integer, WidgetTextRequirement> DIALOGUE = Map.of(
		RESEARCH, new WidgetTextRequirement(InterfaceID.ChatLeft.TEXT, "Take a Karambwan vessel to my brother Tinsay."),
		HUNT, new WidgetTextRequirement(InterfaceID.ChatLeft.TEXT, "I simply cannot match the Shaikahan's agility!",
			"I cannot do enough damage with this spear..."),
		BEAST, new WidgetTextRequirement(InterfaceID.ChatLeft.TEXT, "The deaths of my kin have been avenged. You are my witness."));

	private final int stage, seen;
	private final IntUnaryOperator owned;
	private final boolean iron, canBurn;
	final int bait;
	final boolean needsFirstVessel;
	final boolean needsRum, needsSandwich, needsBones;

	TaiTrioProgress(Client client, ConfigManager config, int stage, IntUnaryOperator owned, boolean iron)
	{
		this.stage = stage;
		this.owned = owned;
		this.iron = iron;
		canBurn = client.getRealSkillLevel(Skill.FIREMAKING) >= 30;
		seen = stage == 3 ? observe(client, config) : 0;
		needsFirstVessel = !has(VESSEL);
		bait = has(LUBUFU) || has(VESSEL) ? 3 : 23;
		needsBones = !has(BONES);
		needsSandwich = needsBones && !has(SANDWICH);
		needsRum = needsSandwich && !has(RUM);
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage >= 4) return List.of(TRIO_FINISH);
		if (stage < 3) out.add(TRIO_START);
		if (stage == 3 && !has(READ)) out.add(TRIO_JOURNAL);
		boolean manual = owns(ItemID.TBWT_CRAFTING_MANUAL);
		int baitedVessels = owned.applyAsInt(ItemID.TBWT_KARAMBWAN_VESSEL_LOADED_WITH_KARAMBWANJI);
		int vessels = owned.applyAsInt(ItemID.TBWT_KARAMBWAN_VESSEL) + baitedVessels;
		if (!manual && (vessels < 1 || !has(VESSEL) && vessels < 2))
		{
			if (owned.applyAsInt(ItemID.TBWT_RAW_KARAMBWANJI) < bait) out.add(TRIO_BAIT);
			out.add(TRIO_LUBUFU);
		}
		else if (!manual && !has(MANUAL) && needsFirstVessel && baitedVessels == 0 && !owns(ItemID.TBWT_RAW_KARAMBWANJI))
		{
			out.add(TRIO_BAIT);
		}
		if (!manual && !has(MANUAL) && (needsFirstVessel || !has(RESEARCH))) out.add(TRIO_TIADECHE);
		if (!has(BEAST))
		{
			if (!has(HUNT) && !has(POTION) && !has(SPEAR)) out.add(TRIO_TAMAYU);
			if (!has(POTION)) out.add(TRIO_POTION);
			if (!has(SPEAR))
			{
				addSpear(out);
				out.add(TRIO_GIVE_SPEAR);
			}
			out.add(TRIO_HUNT);
		}
		if (needsSandwich && !owns(ItemID.TBWT_SEAWEED_IN_MONKEY_SKIN_SANDWICH))
		{
			if (!owns(ItemID.TBWT_MONKEY_SKIN))
			{
				if (!owns(ItemID.TBWT_MONKEY_CORPSE)) out.add(TRIO_MONKEY);
				out.add(TRIO_SKIN);
			}
			out.add(TRIO_SANDWICH);
		}
		if (needsBones && !owns(ItemID.TBWT_BURNT_JOGRE_BONES_MARINATED_IN_KARAMBWANJI))
		{
			if (!owns(ItemID.TBWT_BURNT_JOGRE_BONES_IN_RAW_KARAMBWANJI_PASTE) && !owns(ItemID.TBWT_BURNT_JOGRE_BONES))
			{
				if (!owns(ItemID.TBWT_JOGRE_BONES)) out.add(TRIO_JOGRE);
				out.add(canBurn ? TRIO_BURN : TRIO_FURNACE);
			}
			out.add(TRIO_MARINATE);
		}
		if (needsRum && !owns(ItemID.TBWT_SLICED_BANANA_IN_KARAMJA_RUM))
		{
			if (!owns(ItemID.KARAMJA_RUM)) out.add(TRIO_RUM);
			out.add(TRIO_BANANA);
		}
		if (needsRum || needsSandwich || needsBones) out.add(TRIO_TINSAY);
		if (!manual) out.add(TRIO_MANUAL);
		out.add(TRIO_MANUAL_REPORT);
		out.add(TRIO_FINISH);
		return out;
	}

	private void addSpear(List<Stop> out)
	{
		if (POISONED_SPEARS.stream().anyMatch(this::owns)) return;
		if (!owns(ItemID.TBWT_POISONOUS_KARAMBWAN_PASTE))
		{
			if (!owns(ItemID.TBWT_POORLY_COOKED_KARAMBWAN))
			{
				// The first vessel earns one raw fish. An Ironman who loses it needs a replacement catch.
				if (iron && (!needsFirstVessel || owns(ItemID.TBWT_BURNT_KARAMBWAN))
					&& !owns(ItemID.TBWT_RAW_KARAMBWAN)) out.add(TRIO_FISH);
				out.add(TRIO_POISON);
			}
		}
		out.add(TRIO_SPEAR);
	}

	private static int observe(Client client, ConfigManager config)
	{
		int saved = 0;
		if (config != null)
		{
			Integer stored = config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, JOURNAL_KEY, Integer.class);
			if (stored != null && stored >= 0 && stored < 4096) saved = stored;
		}
		int observed = saved;
		if (JOURNAL_TITLE.checkWidget(client))
		{
			observed |= READ;
			for (var entry : JOURNAL_FLAGS.entrySet())
				if (entry.getValue().checkWidget(client)) observed |= entry.getKey();
		}
		for (var entry : HAND_INS.entrySet())
			if (entry.getValue().checkWidget(client)) observed |= entry.getKey();
		for (var entry : DIALOGUE.entrySet())
			if (entry.getValue().checkWidget(client)) observed |= entry.getKey();
		if (observed != saved && config != null)
			config.setRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, JOURNAL_KEY, observed);
		return observed;
	}

	private static WidgetTextRequirement journal(String... lines)
	{
		return new WidgetTextRequirement(InterfaceID.Questjournal.TEXTLAYER, true, lines);
	}

	private boolean owns(int id)
	{
		return owned.applyAsInt(id) > 0;
	}

	private boolean has(int value)
	{
		return (seen & value) != 0;
	}

	static Map<Skill, Integer> skills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.TRIO_BAIT: return Map.of(Skill.FISHING, 5);
			case CheckpointId.TRIO_FISH: return Map.of(Skill.FISHING, 65);
			case CheckpointId.TRIO_POISON: return Map.of(Skill.COOKING, 30);
			case CheckpointId.TRIO_TINSAY: case CheckpointId.TRIO_MANUAL: return Map.of(Skill.AGILITY, 15);
			default: return Map.of();
		}
	}
}
