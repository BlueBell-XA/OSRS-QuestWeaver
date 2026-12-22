package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static net.runelite.api.Skill.*;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/**
 * Compares the skill levels that unfinished Quest Cape quests need with the XP those quests still award,
 * then suggests where each free-choice reward saves the most training.
 */
final class CapeRewards
{
	/** Every skill level a quest needs, including levels only checked partway through. Audited against Data/wiki-index.json. */
	static final Map<QuestHelperQuest, Map<Skill, Integer>> LEVELS = Map.ofEntries(
		Map.entry(THE_KNIGHTS_SWORD, Map.of(MINING, 10)),
		Map.entry(ANIMAL_MAGNETISM, Map.of(CRAFTING, 19, RANGED, 30, SLAYER, 18, WOODCUTTING, 35)),
		Map.entry(ANOTHER_SLICE_OF_HAM, Map.of(ATTACK, 15, PRAYER, 25)),
		Map.entry(BENEATH_CURSED_SANDS, Map.of(AGILITY, 62, CRAFTING, 55, FIREMAKING, 55)),
		Map.entry(BETWEEN_A_ROCK, Map.of(DEFENCE, 30, MINING, 40, SMITHING, 50)),
		Map.entry(BIG_CHOMPY_BIRD_HUNTING, Map.of(COOKING, 30, FLETCHING, 5, RANGED, 30)),
		Map.entry(CABIN_FEVER, Map.of(AGILITY, 42, CRAFTING, 45, RANGED, 40, SMITHING, 50)),
		Map.entry(COLD_WAR, Map.of(AGILITY, 30, CONSTRUCTION, 34, CRAFTING, 30, HUNTER, 10, THIEVING, 15)),
		Map.entry(CRAB_QUEST, Map.of(FISHING, 30, SAILING, 40)),
		Map.entry(CREATURE_OF_FENKENSTRAIN, Map.of(CRAFTING, 20, THIEVING, 25)),
		Map.entry(DARKNESS_OF_HALLOWVALE, Map.of(AGILITY, 26, CONSTRUCTION, 5, CRAFTING, 32, MAGIC, 33, MINING, 20, STRENGTH, 40, THIEVING, 22)),
		Map.entry(DEATH_TO_THE_DORGESHUUN, Map.of(AGILITY, 23, THIEVING, 23)),
		Map.entry(THE_DEPTHS_OF_DESPAIR, Map.of(AGILITY, 18)),
		Map.entry(DESERT_TREASURE, Map.of(FIREMAKING, 50, MAGIC, 50, SLAYER, 10, THIEVING, 53)),
		Map.entry(DESERT_TREASURE_II, Map.of(CONSTRUCTION, 60, FIREMAKING, 75, HERBLORE, 62, MAGIC, 75, RUNECRAFT, 60, THIEVING, 70)),
		Map.entry(DEVIOUS_MINDS, Map.of(FLETCHING, 50, RUNECRAFT, 50, SMITHING, 65)),
		Map.entry(THE_DIG_SITE, Map.of(AGILITY, 10, HERBLORE, 10, THIEVING, 25)),
		Map.entry(DRAGON_SLAYER_II, Map.of(AGILITY, 60, CONSTRUCTION, 50, CRAFTING, 62, HITPOINTS, 50, MAGIC, 75, MINING, 68, SMITHING, 70, THIEVING, 60)),
		Map.entry(EADGARS_RUSE, Map.of(HERBLORE, 31)),
		Map.entry(EAGLES_PEAK, Map.of(HUNTER, 27)),
		Map.entry(ELEMENTAL_WORKSHOP_I, Map.of(CRAFTING, 20, MINING, 20, SMITHING, 20)),
		Map.entry(ELEMENTAL_WORKSHOP_II, Map.of(MAGIC, 20, SMITHING, 30)),
		Map.entry(ENAKHRAS_LAMENT, Map.of(CRAFTING, 50, FIREMAKING, 45, MAGIC, 39, PRAYER, 43)),
		Map.entry(ENLIGHTENED_JOURNEY, Map.of(CRAFTING, 36, FARMING, 30, FIREMAKING, 20)),
		Map.entry(THE_EYES_OF_GLOUPHRIE, Map.of(CONSTRUCTION, 5, MAGIC, 46)),
		Map.entry(THE_PATH_OF_GLOUPHRIE, Map.of(AGILITY, 45, RANGED, 47, SLAYER, 56, STRENGTH, 60, THIEVING, 56)),
		Map.entry(FAIRYTALE_II__CURE_A_QUEEN, Map.of(FARMING, 49, HERBLORE, 57, THIEVING, 40)),
		Map.entry(FAMILY_CREST, Map.of(CRAFTING, 40, MAGIC, 59, MINING, 40, SMITHING, 40)),
		Map.entry(THE_FEUD, Map.of(THIEVING, 30)),
		Map.entry(FISHING_CONTEST, Map.of(FISHING, 10)),
		Map.entry(FORGETTABLE_TALE, Map.of(COOKING, 22, FARMING, 17)),
		Map.entry(THE_FREMENNIK_ISLES, Map.of(CONSTRUCTION, 20)),
		Map.entry(GARDEN_OF_TRANQUILLITY, Map.of(FARMING, 25)),
		Map.entry(GHOSTS_AHOY, Map.of(AGILITY, 25, COOKING, 20)),
		Map.entry(THE_GIANT_DWARF, Map.of(CRAFTING, 12, FIREMAKING, 16, MAGIC, 33, THIEVING, 14)),
		Map.entry(THE_GOLEM, Map.of(CRAFTING, 20, THIEVING, 25)),
		Map.entry(THE_GRAND_TREE, Map.of(AGILITY, 25)),
		Map.entry(THE_GREAT_BRAIN_ROBBERY, Map.of(CONSTRUCTION, 30, CRAFTING, 16, PRAYER, 50)),
		Map.entry(GRIM_TALES, Map.of(AGILITY, 59, FARMING, 45, HERBLORE, 52, THIEVING, 58, WOODCUTTING, 71)),
		Map.entry(THE_HAND_IN_THE_SAND, Map.of(CRAFTING, 49, THIEVING, 17)),
		Map.entry(HAUNTED_MINE, Map.of(CRAFTING, 35)),
		Map.entry(HEROES_QUEST, Map.of(COOKING, 53, FISHING, 53, HERBLORE, 25, MINING, 50)),
		Map.entry(HOLY_GRAIL, Map.of(ATTACK, 20)),
		Map.entry(HORROR_FROM_THE_DEEP, Map.of(AGILITY, 35)),
		Map.entry(IN_AID_OF_THE_MYREQUE, Map.of(AGILITY, 25, CRAFTING, 25, MAGIC, 7, MINING, 15)),
		Map.entry(IN_SEARCH_OF_THE_MYREQUE, Map.of(AGILITY, 25)),
		Map.entry(JUNGLE_POTION, Map.of(HERBLORE, 3)),
		Map.entry(KINGS_RANSOM, Map.of(DEFENCE, 65, MAGIC, 45)),
		Map.entry(LAND_OF_THE_GOBLINS, Map.of(AGILITY, 38, FISHING, 40, HERBLORE, 48, THIEVING, 45)),
		Map.entry(LEGENDS_QUEST, Map.of(AGILITY, 50, CRAFTING, 50, HERBLORE, 45, MAGIC, 56, MINING, 52, PRAYER, 42, SMITHING, 50, STRENGTH, 50,
			THIEVING, 50, WOODCUTTING, 50)),
		Map.entry(LOST_CITY, Map.of(CRAFTING, 31, WOODCUTTING, 36)),
		Map.entry(THE_LOST_TRIBE, Map.of(AGILITY, 13, MINING, 17, THIEVING, 13)),
		Map.entry(LUNAR_DIPLOMACY, Map.of(CRAFTING, 61, DEFENCE, 40, FIREMAKING, 49, HERBLORE, 5, MAGIC, 65, MINING, 60, WOODCUTTING, 55)),
		Map.entry(MAKING_FRIENDS_WITH_MY_ARM, Map.of(AGILITY, 68, CONSTRUCTION, 35, FIREMAKING, 66, MINING, 72)),
		Map.entry(MONKEY_MADNESS_II, Map.of(AGILITY, 55, CRAFTING, 70, FIREMAKING, 60, HUNTER, 60, SLAYER, 69, THIEVING, 55)),
		Map.entry(MOUNTAIN_DAUGHTER, Map.of(AGILITY, 20)),
		Map.entry(MOURNINGS_END_PART_I, Map.of(RANGED, 60, THIEVING, 50)),
		Map.entry(MY_ARMS_BIG_ADVENTURE, Map.of(FARMING, 29, WOODCUTTING, 10)),
		Map.entry(OLAFS_QUEST, Map.of(FIREMAKING, 40, WOODCUTTING, 50)),
		Map.entry(ONE_SMALL_FAVOUR, Map.of(AGILITY, 36, CRAFTING, 25, HERBLORE, 18, SMITHING, 30)),
		Map.entry(THE_QUEEN_OF_THIEVES, Map.of(THIEVING, 20)),
		Map.entry(RAG_AND_BONE_MAN_II, Map.of(DEFENCE, 20, SLAYER, 40)),
		Map.entry(RECIPE_FOR_DISASTER_START, Map.of(COOKING, 10)),
		Map.entry(RECIPE_FOR_DISASTER_PIRATE_PETE, Map.of(COOKING, 31)),
		Map.entry(RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, Map.of(COOKING, 40)),
		Map.entry(RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, Map.of(AGILITY, 48, COOKING, 70)),
		Map.entry(RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, Map.of(COOKING, 41, FIREMAKING, 20)),
		Map.entry(REGICIDE, Map.of(AGILITY, 56, CRAFTING, 10)),
		Map.entry(ROVING_ELVES, Map.of(AGILITY, 56)),
		Map.entry(ROYAL_TROUBLE, Map.of(AGILITY, 40, SLAYER, 40)),
		Map.entry(RUM_DEAL, Map.of(CRAFTING, 42, FARMING, 40, FISHING, 50, PRAYER, 47, SLAYER, 42)),
		Map.entry(SCORPION_CATCHER, Map.of(PRAYER, 31)),
		Map.entry(SEA_SLUG, Map.of(FIREMAKING, 30)),
		Map.entry(SHADES_OF_MORTTON, Map.of(CRAFTING, 20, FIREMAKING, 5, HERBLORE, 15)),
		Map.entry(SHADOW_OF_THE_STORM, Map.of(CRAFTING, 30)),
		Map.entry(SHILO_VILLAGE, Map.of(AGILITY, 32, CRAFTING, 20)),
		Map.entry(SLEEPING_GIANTS, Map.of(SMITHING, 15)),
		Map.entry(THE_SLUG_MENACE, Map.of(CRAFTING, 30, RUNECRAFT, 30, SLAYER, 30, THIEVING, 30)),
		Map.entry(SPIRITS_OF_THE_ELID, Map.of(MAGIC, 33, MINING, 37, RANGED, 37, THIEVING, 37)),
		Map.entry(SWAN_SONG, Map.of(COOKING, 62, CRAFTING, 40, FIREMAKING, 42, FISHING, 62, MAGIC, 66, SMITHING, 45)),
		Map.entry(TAI_BWO_WANNAI_TRIO, Map.of(COOKING, 30, FISHING, 5)),
		Map.entry(TALE_OF_THE_RIGHTEOUS, Map.of(MINING, 10, STRENGTH, 16)),
		Map.entry(A_TASTE_OF_HOPE, Map.of(AGILITY, 45, ATTACK, 40, CRAFTING, 48, HERBLORE, 40, SLAYER, 38)),
		Map.entry(TEARS_OF_GUTHIX, Map.of(CRAFTING, 20, FIREMAKING, 49, MINING, 20)),
		Map.entry(TEMPLE_OF_IKOV, Map.of(RANGED, 40, THIEVING, 42)),
		Map.entry(TEMPLE_OF_THE_EYE, Map.of(RUNECRAFT, 10)),
		Map.entry(THE_TOURIST_TRAP, Map.of(FLETCHING, 10, SMITHING, 20)),
		Map.entry(TOWER_OF_LIFE, Map.of(CONSTRUCTION, 10)),
		Map.entry(TRIBAL_TOTEM, Map.of(THIEVING, 21)),
		Map.entry(TROLL_ROMANCE, Map.of(AGILITY, 28)),
		Map.entry(TROLL_STRONGHOLD, Map.of(AGILITY, 15)),
		Map.entry(UNDERGROUND_PASS, Map.of(RANGED, 25)),
		Map.entry(WATCHTOWER, Map.of(AGILITY, 25, HERBLORE, 14, MAGIC, 14, MINING, 40, THIEVING, 15)),
		Map.entry(WHAT_LIES_BELOW, Map.of(RUNECRAFT, 35)),
		Map.entry(ZOGRE_FLESH_EATERS, Map.of(HERBLORE, 8, RANGED, 30, SMITHING, 4)),
		Map.entry(THE_ASCENT_OF_ARCEUUS, Map.of(HUNTER, 12)),
		Map.entry(SONG_OF_THE_ELVES, Map.of(AGILITY, 70, CONSTRUCTION, 70, FARMING, 70, HERBLORE, 70, HUNTER, 70, MINING, 70, SMITHING, 70,
			WOODCUTTING, 70)),
		Map.entry(THE_FREMENNIK_EXILES, Map.of(CRAFTING, 65, FISHING, 60, MINING, 60, RUNECRAFT, 55, SLAYER, 60, SMITHING, 60)),
		Map.entry(SINS_OF_THE_FATHER, Map.of(AGILITY, 52, ATTACK, 50, CRAFTING, 56, FLETCHING, 60, MAGIC, 49, SLAYER, 50, WOODCUTTING, 62)),
		Map.entry(GETTING_AHEAD, Map.of(CONSTRUCTION, 26, CRAFTING, 30)),
		Map.entry(A_KINGDOM_DIVIDED, Map.of(AGILITY, 54, CRAFTING, 38, HERBLORE, 50, MAGIC, 35, MINING, 42, THIEVING, 52, WOODCUTTING, 52)),
		Map.entry(A_RUFF_SITUATION, Map.of(CRAFTING, 15)),
		Map.entry(A_SHELL_OF_A_FRIEND, Map.of(CONSTRUCTION, 15, HERBLORE, 16)),
		Map.entry(THE_GARDEN_OF_DEATH, Map.of(FARMING, 20)),
		Map.entry(SECRETS_OF_THE_NORTH, Map.of(AGILITY, 69, HUNTER, 56, THIEVING, 64)),
		Map.entry(DEFENDER_OF_VARROCK, Map.of(HUNTER, 52, SMITHING, 55)),
		Map.entry(AT_FIRST_LIGHT, Map.of(CONSTRUCTION, 27, HERBLORE, 30, HUNTER, 46)),
		Map.entry(PERILOUS_MOON, Map.of(CONSTRUCTION, 10, FISHING, 20, HUNTER, 20, RUNECRAFT, 20, SLAYER, 48)),
		Map.entry(THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, Map.of(WOODCUTTING, 15)),
		Map.entry(WHILE_GUTHIX_SLEEPS, Map.of(AGILITY, 66, FARMING, 65, FIREMAKING, 49, HERBLORE, 65, HUNTER, 62, MAGIC, 67, THIEVING, 72)),
		Map.entry(ETHICALLY_ACQUIRED_ANTIQUITIES, Map.of(THIEVING, 25)),
		Map.entry(DEATH_ON_THE_ISLE, Map.of(AGILITY, 32, THIEVING, 34)),
		Map.entry(THE_HEART_OF_DARKNESS, Map.of(AGILITY, 46, MINING, 55, SLAYER, 48, THIEVING, 48)),
		Map.entry(THE_CURSE_OF_ARRAV, Map.of(AGILITY, 61, MINING, 64, RANGED, 62, SLAYER, 37, STRENGTH, 58, THIEVING, 62)),
		Map.entry(THE_FINAL_DAWN, Map.of(FLETCHING, 52, RUNECRAFT, 52, THIEVING, 66)),
		Map.entry(SHADOWS_OF_CUSTODIA, Map.of(CONSTRUCTION, 41, FISHING, 45, HUNTER, 36, SLAYER, 54)),
		Map.entry(SCRAMBLED, Map.of(CONSTRUCTION, 38, COOKING, 36, SMITHING, 35)),
		Map.entry(PRYING_TIMES, Map.of(SAILING, 12, SMITHING, 30)),
		Map.entry(CURRENT_AFFAIRS, Map.of(FISHING, 10, SAILING, 22)),
		Map.entry(TROUBLED_TORTUGANS, Map.of(CONSTRUCTION, 48, CRAFTING, 34, HUNTER, 45, SAILING, 45, SLAYER, 51, WOODCUTTING, 40)),
		Map.entry(THE_RED_REEF, Map.of(SAILING, 52, SMITHING, 48)),
		Map.entry(THE_BLOOD_MOON_RISES, Map.of(COOKING, 72, CRAFTING, 64, FLETCHING, 70, HERBLORE, 64, HUNTER, 65, MAGIC, 57, MINING, 66,
			SLAYER, 74, SMITHING, 72, WOODCUTTING, 74)),
		Map.entry(FALLEN_FROM_GRACE, Map.of(CRAFTING, 60, MINING, 53, RUNECRAFT, 47, SAILING, 62)),
		Map.entry(THE_WRITINGS_ON_THE_WALL, Map.of(AGILITY, 22, THIEVING, 20)),
		Map.entry(A_NEW_LEAF, Map.of(COOKING, 35, FARMING, 45, HERBLORE, 32)),
		Map.entry(RAG_AND_BONE_MAN_III, Map.of(SLAYER, 58)),
		Map.entry(THE_GRAVEYARD, Map.of(AGILITY, 65, FLETCHING, 54, SAILING, 65, WOODCUTTING, 56)),
		Map.entry(CURSE_OF_THE_EMPTY_LORD, Map.of(PRAYER, 31, THIEVING, 53)),
		Map.entry(SKIPPY_AND_THE_MOGRES, Map.of(COOKING, 20)));

	private static final Set<Skill> COMBAT = Set.of(ATTACK, STRENGTH, DEFENCE, HITPOINTS, RANGED, MAGIC, PRAYER);
	private static final Set<Skill> COMBAT_WITHOUT_PRAYER = Set.of(ATTACK, STRENGTH, DEFENCE, HITPOINTS, RANGED, MAGIC);
	private static final Set<Skill> MELEE = Set.of(ATTACK, STRENGTH, DEFENCE, HITPOINTS);

	/** Rewards that let the player choose the skill, from the wiki's quest experience table. An empty set allows any skill. */
	static final List<Award> AWARDS = List.of(
		new Award(X_MARKS_THE_SPOT, 300, 1, 1, Set.of()),
		new Award(ROMEO__JULIET, 500, 1, 1, Set.of()),
		new Award(SHIELD_OF_ARRAV_PHOENIX_GANG, 500, 1, 1, Set.of()),
		new Award(ERNEST_THE_CHICKEN, 500, 1, 1, Set.of()),
		new Award(CLIENT_OF_KOUREND, 500, 2, 1, Set.of()),
		new Award(THE_IDES_OF_MILK, 1_000, 1, 1, COMBAT),
		new Award(MUDFOOTS_BIG_ADVENTURE, 500, 4, 1, COMBAT),
		new Award(DEMON_SLAYER, 1_000, 2, 1, COMBAT),
		new Award(BLACK_KNIGHTS_FORTRESS, 1_000, 2, 1, COMBAT),
		new Award(FAIRYTALE_II__CURE_A_QUEEN, 2_500, 1, 30, Set.of()),
		new Award(A_NEW_LEAF, 2_500, 1, 1, COMBAT),
		new Award(THE_GREAT_BRAIN_ROBBERY, 5_000, 1, 31, Set.of()),
		new Award(KINGS_RANSOM, 5_000, 1, 50, Set.of()),
		new Award(A_TAIL_OF_TWO_CATS, 2_500, 2, 30, Set.of()),
		new Award(DARKNESS_OF_HALLOWVALE, 2_000, 3, 30, Set.of()),
		new Award(A_TASTE_OF_HOPE, 2_500, 3, 35, Set.of()),
		new Award(THE_TOURIST_TRAP, TouristProgress.REWARD_XP, 2, 1, TouristProgress.REWARD_SKILLS),
		new Award(CURSE_OF_THE_EMPTY_LORD, 10_000, 1, 50, Set.of()),
		new Award(SHADOW_OF_THE_STORM, 10_000, 1, 1, COMBAT_WITHOUT_PRAYER),
		new Award(CONTACT, ContactProgress.LAMP_XP, 2, 1, Set.copyOf(ContactProgress.LAMP_SKILLS)),
		new Award(DREAM_MENTOR, 15_000, 1, 1, Set.of(STRENGTH, DEFENCE, HITPOINTS, RANGED, MAGIC)),
		new Award(THE_FREMENNIK_ISLES, 10_000, 2, 1, MELEE),
		new Award(A_KINGDOM_DIVIDED, 10_000, 2, 40, Set.of()),
		new Award(ONE_SMALL_FAVOUR, 10_000, 2, 30, Set.of()),
		new Award(RECIPE_FOR_DISASTER_FINALE, 20_000, 1, 50, Set.of()),
		new Award(THE_FINAL_DAWN, 55_000, 1, 40, COMBAT),
		new Award(A_NIGHT_AT_THE_THEATRE, 20_000, 4, TheatreProgress.LAMP_MIN_LEVEL, Set.copyOf(TheatreProgress.LAMP_SKILLS)),
		new Award(SINS_OF_THE_FATHER, 15_000, 6, 60, Set.of()),
		new Award(DRAGON_SLAYER_II, 25_000, 4, 1, COMBAT_WITHOUT_PRAYER),
		new Award(MONKEY_MADNESS_II, 50_000, 2, 1, COMBAT_WITHOUT_PRAYER),
		new Award(LEGENDS_QUEST, 30_000, 4, 1, QuestLampPlan.Reward.LEGENDS.allowedSkills),
		new Award(THE_BLOOD_MOON_RISES, 30_000, 6, 70, Set.of()),
		new Award(DESERT_TREASURE_II, 100_000, 3, 60, COMBAT),
		new Award(THE_GRAVEYARD, GraveyardProgress.LAMP_XP, 2, 1, Set.of(ATTACK, STRENGTH, DEFENCE, HITPOINTS, PRAYER)));

	private static final Map<QuestHelperQuest, Map<Skill, Integer>> FIXED_XP = fixedXp();
	private static final Map<QuestHelperQuest, Set<QuestHelperQuest>> PREREQUISITES = prerequisites();
	private static final Map<QuestHelperQuest, Stop> FIRST_STOPS = firstStops();

	/** Every quest and supporting miniquest on the way to the Quest Cape that affects skill planning. */
	static Set<QuestHelperQuest> quests()
	{
		var quests = EnumSet.copyOf(FIXED_XP.keySet());
		quests.addAll(LEVELS.keySet());
		AWARDS.forEach(award -> quests.add(award.quest));
		return quests;
	}

	private static Map<QuestHelperQuest, Map<Skill, Integer>> fixedXp()
	{
		var rewards = new EnumMap<QuestHelperQuest, Map<Skill, Integer>>(RegionalRoute.completionRewards());
		// These arrive as lamps, but the skill is not a choice.
		rewards.put(THE_PATH_OF_GLOUPHRIE, Map.of(STRENGTH, 30_000, SLAYER, 20_000, THIEVING, 5_000, MAGIC, 5_000));
		rewards.put(HIS_FAITHFUL_SERVANTS, BarrowsProgress.LAMP_XP);
		rewards.put(RAG_AND_BONE_MAN_III, Map.of(PRAYER, RagThirdProgress.LAMP_XP, SLAYER, RagThirdProgress.LAMP_XP));
		// Daero raises one pair to 35,000. Both choices give every melee skill at least this much.
		rewards.put(MONKEY_MADNESS_I, Map.of(ATTACK, 20_000, STRENGTH, 20_000, DEFENCE, 20_000, HITPOINTS, 20_000));
		return Collections.unmodifiableMap(rewards);
	}

	private static Map<QuestHelperQuest, Set<QuestHelperQuest>> prerequisites()
	{
		var stops = new EnumMap<QuestHelperQuest, Set<Stop>>(RegionalRoute.declaredPrerequisites());
		stops.put(CLIENT_OF_KOUREND, Set.of(KourendRoute.TREASURE_HAND_IN));
		stops.put(MONKEY_MADNESS_I, Set.of(GnomeRoute.GRAND_TREE_HAND_IN, GnomeRoute.TREE_VILLAGE_HAND_IN));
		stops.put(THE_EYES_OF_GLOUPHRIE, Set.of(GnomeRoute.GRAND_TREE_HAND_IN));
		HouseRoute.quests().forEach(quest -> stops.put(quest, Set.of(HouseRoute.CLIENT_HAND_IN)));
		stops.put(A_KINGDOM_DIVIDED, KingdomRoute.prerequisiteStops());
		stops.put(ENTER_THE_ABYSS, Set.of(RunecraftRoute.MYSTERIES_HAND_IN));
		stops.put(TEMPLE_OF_THE_EYE, Set.of(RunecraftRoute.ABYSS_HAND_IN));
		var quests = new EnumMap<QuestHelperQuest, Set<QuestHelperQuest>>(QuestHelperQuest.class);
		stops.forEach((quest, needed) -> quests.put(quest,
			needed.stream().map(stop -> stop.quest).collect(Collectors.toUnmodifiableSet())));
		return quests;
	}

	private static Map<QuestHelperQuest, Stop> firstStops()
	{
		var stops = new EnumMap<QuestHelperQuest, Stop>(QuestHelperQuest.class);
		for (Stop stop : Stop.values()) stops.putIfAbsent(stop.quest, stop);
		return stops;
	}

	/** A reward whose skill the player chooses. */
	@Value
	static class Award
	{
		QuestHelperQuest quest;
		int xp;
		int count;
		int minimumLevel;
		Set<Skill> skills;
	}

	@Value
	static class Contribution
	{
		QuestHelperQuest quest;
		int xp;
	}

	/** One skill that is still below a level an unfinished quest needs. */
	@Value
	static class SkillNeed
	{
		Skill skill;
		int xp;
		int level;
		QuestHelperQuest quest;
		List<Contribution> sources;
		/** XP from free-choice rewards that this plan suggests for the skill. */
		int choiceXp;
		/** Training left after fixed and suggested rewards. */
		int trainingXp;
		/** A lower level that needs training first because the larger rewards arrive after it. */
		Milestone milestone;

		int currentLevel()
		{
			return Experience.getLevelForXp(xp);
		}

		int targetXp()
		{
			return Experience.getXpForLevel(level);
		}

		int questXp()
		{
			return sources.stream().mapToInt(Contribution::getXp).sum();
		}
	}

	@Value
	static class Milestone
	{
		QuestHelperQuest quest;
		int level;
	}

	/** Suggested skills for one quest's rewards. An empty map means no Quest Cape level needs the XP. */
	@Value
	static class Choice
	{
		String name;
		int xp;
		Map<Skill, Integer> skills;
		int unassigned;
		/** Whether the unassigned rewards can still help once a skill reaches {@code minimumLevel} or is unlocked. */
		boolean keep;
		int minimumLevel;

		int count()
		{
			return unassigned + skills.values().stream().mapToInt(Integer::intValue).sum();
		}
	}

	@Value
	static class Plan
	{
		List<SkillNeed> needs;
		/** Rewards the player can assign now. */
		List<Choice> ready;
		/** Rewards from quests that are not finished yet. */
		List<Choice> upcoming;
		Set<Skill> preferred;
	}

	/** Mutable XP shortfalls for one skill at each unmet level. Fixed quest XP is already deducted. */
	private static final class Shortfall
	{
		final Skill skill;
		final TreeMap<Integer, Integer> byLevel = new TreeMap<>();
		final Map<Integer, QuestHelperQuest> quests = new HashMap<>();
		List<Contribution> sources = List.of();
		int choiceXp;

		Shortfall(Skill skill)
		{
			this.skill = skill;
		}

		/** Training must cover the largest shortfall. Smaller ones are met along the way. */
		int remaining()
		{
			return Math.max(0, Collections.max(byLevel.values()));
		}

		int remainingAfter(int xp, IntPredicate counts)
		{
			return byLevel.entrySet().stream().mapToInt(gate -> gate.getValue() - (counts.test(gate.getKey()) ? xp : 0))
				.reduce(0, Math::max);
		}

		void award(int xp, IntPredicate counts)
		{
			byLevel.replaceAll((level, missing) -> missing - (counts.test(level) ? xp : 0));
			choiceXp += xp;
		}
	}

	private final Map<Skill, Shortfall> shortfalls = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> experience = new EnumMap<>(Skill.class);
	private final Map<QuestHelperQuest, Map<Skill, Integer>> chains = new EnumMap<>(QuestHelperQuest.class);
	private final Set<QuestHelperQuest> unfinished;

	CapeRewards(Map<Skill, Integer> experience, Set<QuestHelperQuest> unfinished)
	{
		this.experience.putAll(experience);
		this.unfinished = unfinished;
		for (var quest : unfinished)
		{
			LEVELS.getOrDefault(quest, Map.of()).forEach((skill, level) -> {
				if (xp(skill) >= Experience.getXpForLevel(level)) return;
				var shortfall = shortfalls.computeIfAbsent(skill, Shortfall::new);
				shortfall.quests.putIfAbsent(level, quest);
			});
		}
		shortfalls.values().forEach(shortfall -> {
			var skill = shortfall.skill;
			shortfall.quests.keySet().forEach(level -> shortfall.byLevel.put(level, Experience.getXpForLevel(level)
				- xp(skill) - fixedSources(skill, level).stream().mapToInt(Contribution::getXp).sum()));
			shortfall.sources = fixedSources(skill, shortfall.byLevel.lastKey());
		});
	}

	private int xp(Skill skill)
	{
		return experience.getOrDefault(skill, 0);
	}

	private List<Contribution> fixedSources(Skill skill, int level)
	{
		return unfinished.stream().filter(quest -> FIXED_XP.getOrDefault(quest, Map.of()).containsKey(skill))
			.filter(quest -> arrivesBefore(quest, skill, level))
			.map(quest -> new Contribution(quest, FIXED_XP.get(quest).get(skill)))
			.sorted(Comparator.comparingInt(Contribution::getXp).reversed().thenComparing(Contribution::getQuest))
			.collect(Collectors.toUnmodifiableList());
	}

	/** A quest cannot help reach a level that the quest, or anything leading to it, already needs. */
	private boolean arrivesBefore(QuestHelperQuest quest, Skill skill, int level)
	{
		return chainLevels(quest).getOrDefault(skill, 1) < level;
	}

	private Map<Skill, Integer> chainLevels(QuestHelperQuest quest)
	{
		var known = chains.get(quest);
		if (known != null) return known;
		var levels = new EnumMap<Skill, Integer>(Skill.class);
		levels.putAll(LEVELS.getOrDefault(quest, Map.of()));
		for (var needed : PREREQUISITES.getOrDefault(quest, Set.of()))
		{
			if (unfinished.contains(needed)) chainLevels(needed).forEach((skill, level) -> levels.merge(skill, level, Math::max));
		}
		chains.put(quest, levels);
		return levels;
	}

	/** Remaining shortfalls in the form used to choose skills for lamps the player already has. */
	List<SkillGap> gaps()
	{
		return shortfalls.values().stream().filter(shortfall -> shortfall.remaining() > 0).map(shortfall -> {
			int level = shortfall.byLevel.lastKey();
			return new SkillGap(FIRST_STOPS.get(shortfall.quests.get(level)), shortfall.skill, level, shortfall.remaining());
		}).collect(Collectors.toUnmodifiableList());
	}

	/**
	 * @param assigned suggestions for the rewards in {@code held}
	 * @param held rewards available now
	 */
	Plan plan(List<QuestLampPlan.Recommendation> assigned, Map<QuestLampPlan.Reward, Integer> held, Set<Skill> preferred)
	{
		var ready = new ArrayList<Choice>();
		held.forEach((reward, count) -> {
			var skills = new EnumMap<Skill, Integer>(Skill.class);
			assigned.stream().filter(choice -> choice.getReward() == reward).forEach(choice -> {
				var skill = choice.getTarget().getSkill();
				skills.merge(skill, 1, Integer::sum);
				var shortfall = shortfalls.get(skill);
				if (shortfall != null) shortfall.award(reward.xp, level -> true);
			});
			int unassigned = Math.max(0, Math.min(count, reward.maximumCount) - skills.values().stream().mapToInt(Integer::intValue).sum());
			boolean keep = unassigned > 0 && shortfalls.values().stream().anyMatch(shortfall -> shortfall.remaining() > 0
				&& (reward.allowedSkills.isEmpty() || reward.allowedSkills.contains(shortfall.skill)));
			ready.add(new Choice(reward.title(), reward.xp, Collections.unmodifiableMap(skills), unassigned, keep, reward.minimumLevel));
		});

		// Give narrow rewards first pick so the flexible ones fill whatever is left.
		var upcoming = new LinkedHashMap<Award, Choice>();
		var claiming = held.keySet().stream().filter(reward -> reward.itemId < 0 && reward.checkpoint != null)
			.map(reward -> reward.checkpoint.quest).collect(Collectors.toSet());
		AWARDS.stream().filter(award -> unfinished.contains(award.quest) && !claiming.contains(award.quest))
			.sorted(Comparator.comparingInt((Award award) -> award.skills.isEmpty() ? Skill.values().length : award.skills.size())
				.thenComparing(Comparator.comparingInt(Award::getMinimumLevel).reversed()))
			.forEachOrdered(award -> {
				var skills = new EnumMap<Skill, Integer>(Skill.class);
				for (int i = 0; i < award.count; i++) assign(award, preferred, skills);
				int used = skills.values().stream().mapToInt(Integer::intValue).sum();
				upcoming.put(award, new Choice(award.quest.getName(), award.xp, Collections.unmodifiableMap(skills),
					award.count - used, false, award.minimumLevel));
			});

		var needs = shortfalls.values().stream().map(this::need)
			.sorted(Comparator.comparing((SkillNeed need) -> !preferred.contains(need.skill))
				.thenComparing(Comparator.comparingInt(SkillNeed::getTrainingXp).reversed()).thenComparing(SkillNeed::getSkill))
			.collect(Collectors.toUnmodifiableList());
		return new Plan(needs, List.copyOf(ready),
			AWARDS.stream().filter(upcoming::containsKey).map(upcoming::get).collect(Collectors.toUnmodifiableList()),
			Set.copyOf(preferred));
	}

	private void assign(Award award, Set<Skill> preferred, Map<Skill, Integer> skills)
	{
		Collection<Skill> allowed = award.skills.isEmpty() ? shortfalls.keySet() : award.skills;
		shortfalls.values().stream().filter(shortfall -> allowed.contains(shortfall.skill))
			.filter(shortfall -> shortfall.remainingAfter(award.xp, helps(award, shortfall.skill)) < shortfall.remaining())
			.min(Comparator.comparing((Shortfall shortfall) -> !preferred.contains(shortfall.skill))
				.thenComparing(Comparator.comparingInt(Shortfall::remaining).reversed())
				.thenComparing(shortfall -> shortfall.skill))
			.ifPresent(shortfall -> {
				shortfall.award(award.xp, helps(award, shortfall.skill));
				skills.merge(shortfall.skill, 1, Integer::sum);
			});
	}

	private IntPredicate helps(Award award, Skill skill)
	{
		return level -> level > award.minimumLevel && arrivesBefore(award.quest, skill, level);
	}

	private SkillNeed need(Shortfall shortfall)
	{
		int top = shortfall.byLevel.lastKey();
		int remaining = shortfall.remaining();
		// Name the lowest level that sets the training total when it is not the final one.
		Milestone milestone = remaining == 0 || shortfall.byLevel.get(top) == remaining ? null
			: shortfall.byLevel.entrySet().stream().filter(gate -> gate.getValue() == remaining).findFirst()
				.map(gate -> new Milestone(shortfall.quests.get(gate.getKey()), gate.getKey())).orElseThrow();
		return new SkillNeed(shortfall.skill, xp(shortfall.skill), top, shortfall.quests.get(top), shortfall.sources,
			shortfall.choiceXp, remaining, milestone);
	}
}
