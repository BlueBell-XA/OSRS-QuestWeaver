package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questhelper.helpers.quests.fairytalei.MaligniusItem;
import com.questhelper.helpers.quests.heroesquest.HeroesQuest.Proof;
import com.questhelper.helpers.quests.legendsquest.LegendsQuest.PlanningProgress;
import com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.PlanningEvidence;
import com.questhelper.helpers.quests.murdermystery.MurderMystery.Evidence;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

import static com.questhelper.questinfo.QuestHelperQuest.A_PORCINE_OF_INTEREST;
import static com.questhelper.questinfo.QuestHelperQuest.CHILDREN_OF_THE_SUN;
import static com.questhelper.questinfo.QuestHelperQuest.DEATH_ON_THE_ISLE;
import static com.questhelper.questinfo.QuestHelperQuest.DORICS_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.DEVIOUS_MINDS;
import static com.questhelper.questinfo.QuestHelperQuest.DRUIDIC_RITUAL;
import static com.questhelper.questinfo.QuestHelperQuest.ERNEST_THE_CHICKEN;
import static com.questhelper.questinfo.QuestHelperQuest.GHOSTS_AHOY;
import static com.questhelper.questinfo.QuestHelperQuest.GOBLIN_DIPLOMACY;
import static com.questhelper.questinfo.QuestHelperQuest.JUNGLE_POTION;
import static com.questhelper.questinfo.QuestHelperQuest.MAKING_HISTORY;
import static com.questhelper.questinfo.QuestHelperQuest.MEAT_AND_GREET;
import static com.questhelper.questinfo.QuestHelperQuest.NATURE_SPIRIT;
import static com.questhelper.questinfo.QuestHelperQuest.IN_SEARCH_OF_THE_MYREQUE;
import static com.questhelper.questinfo.QuestHelperQuest.IN_AID_OF_THE_MYREQUE;
import static com.questhelper.questinfo.QuestHelperQuest.DARKNESS_OF_HALLOWVALE;
import static com.questhelper.questinfo.QuestHelperQuest.A_TASTE_OF_HOPE;
import static com.questhelper.questinfo.QuestHelperQuest.VAMPYRE_SLAYER;
import static com.questhelper.questinfo.QuestHelperQuest.SINS_OF_THE_FATHER;
import static com.questhelper.questinfo.QuestHelperQuest.A_NIGHT_AT_THE_THEATRE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_BLOOD_MOON_RISES;
import static com.questhelper.questinfo.QuestHelperQuest.DWARF_CANNON;
import static com.questhelper.questinfo.QuestHelperQuest.FISHING_CONTEST;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GIANT_DWARF;
import static com.questhelper.questinfo.QuestHelperQuest.FORGETTABLE_TALE;
import static com.questhelper.questinfo.QuestHelperQuest.BETWEEN_A_ROCK;
import static com.questhelper.questinfo.QuestHelperQuest.ANOTHER_SLICE_OF_HAM;
import static com.questhelper.questinfo.QuestHelperQuest.LAND_OF_THE_GOBLINS;
import static com.questhelper.questinfo.QuestHelperQuest.PANDEMONIUM;
import static com.questhelper.questinfo.QuestHelperQuest.BELOW_ICE_MOUNTAIN;
import static com.questhelper.questinfo.QuestHelperQuest.WHAT_LIES_BELOW;
import static com.questhelper.questinfo.QuestHelperQuest.DEFENDER_OF_VARROCK;
import static com.questhelper.questinfo.QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD;
import static com.questhelper.questinfo.QuestHelperQuest.HAZEEL_CULT;
import static com.questhelper.questinfo.QuestHelperQuest.MY_ARMS_BIG_ADVENTURE;
import static com.questhelper.questinfo.QuestHelperQuest.SWAN_SONG;
import static com.questhelper.questinfo.QuestHelperQuest.COLD_WAR;
import static com.questhelper.questinfo.QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM;
import static com.questhelper.questinfo.QuestHelperQuest.SECRETS_OF_THE_NORTH;
import static com.questhelper.questinfo.QuestHelperQuest.ENAKHRAS_LAMENT;
import static com.questhelper.questinfo.QuestHelperQuest.DESERT_TREASURE_II;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GOLEM;
import static com.questhelper.questinfo.QuestHelperQuest.SHADOW_OF_THE_STORM;
import static com.questhelper.questinfo.QuestHelperQuest.WITCHS_HOUSE;
import static com.questhelper.questinfo.QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL;
import static com.questhelper.questinfo.QuestHelperQuest.HORROR_FROM_THE_DEEP;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_START;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR;
import static com.questhelper.questinfo.QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE;
import static com.questhelper.questinfo.QuestHelperQuest.SKIPPY_AND_THE_MOGRES;
import static com.questhelper.questinfo.QuestHelperQuest.IMP_CATCHER;
import static com.questhelper.questinfo.QuestHelperQuest.THE_KNIGHTS_SWORD;
import static com.questhelper.questinfo.QuestHelperQuest.WITCHS_POTION;
import static com.questhelper.questinfo.QuestHelperQuest.ZOGRE_FLESH_EATERS;
import static com.questhelper.questinfo.QuestHelperQuest.PIRATES_TREASURE;
import static com.questhelper.questinfo.QuestHelperQuest.RUM_DEAL;
import static com.questhelper.questinfo.QuestHelperQuest.CABIN_FEVER;
import static com.questhelper.questinfo.QuestHelperQuest.A_SOULS_BANE;
import static com.questhelper.questinfo.QuestHelperQuest.TOWER_OF_LIFE;
import static com.questhelper.questinfo.QuestHelperQuest.RAG_AND_BONE_MAN_I;
import static com.questhelper.questinfo.QuestHelperQuest.RAG_AND_BONE_MAN_II;
import static com.questhelper.questinfo.QuestHelperQuest.RAG_AND_BONE_MAN_III;
import static com.questhelper.questinfo.QuestHelperQuest.THRONE_OF_MISCELLANIA;
import static com.questhelper.questinfo.QuestHelperQuest.ROYAL_TROUBLE;
import static com.questhelper.questinfo.QuestHelperQuest.MOUNTAIN_DAUGHTER;
import static com.questhelper.questinfo.QuestHelperQuest.THE_FREMENNIK_ISLES;
import static com.questhelper.questinfo.QuestHelperQuest.THE_FREMENNIK_EXILES;
import static com.questhelper.questinfo.QuestHelperQuest.OLAFS_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GRAVEYARD;
import static com.questhelper.questinfo.QuestHelperQuest.PRINCE_ALI_RESCUE;
import static com.questhelper.questinfo.QuestHelperQuest.CONTACT;
import static com.questhelper.questinfo.QuestHelperQuest.BENEATH_CURSED_SANDS;
import static com.questhelper.questinfo.QuestHelperQuest.SPIRITS_OF_THE_ELID;
import static com.questhelper.questinfo.QuestHelperQuest.ENLIGHTENED_JOURNEY;
import static com.questhelper.questinfo.QuestHelperQuest.WATCHTOWER;
import static com.questhelper.questinfo.QuestHelperQuest.MONKEY_MADNESS_II;
import static com.questhelper.questinfo.QuestHelperQuest.EAGLES_PEAK;
import static com.questhelper.questinfo.QuestHelperQuest.AT_FIRST_LIGHT;
import static com.questhelper.questinfo.QuestHelperQuest.ELEMENTAL_WORKSHOP_I;
import static com.questhelper.questinfo.QuestHelperQuest.ELEMENTAL_WORKSHOP_II;
import static com.questhelper.questinfo.QuestHelperQuest.CLOCK_TOWER;
import static com.questhelper.questinfo.QuestHelperQuest.MONKS_FRIEND;
import static com.questhelper.questinfo.QuestHelperQuest.TRIBAL_TOTEM;
import static com.questhelper.questinfo.QuestHelperQuest.SEA_SLUG;
import static com.questhelper.questinfo.QuestHelperQuest.THE_SLUG_MENACE;
import static com.questhelper.questinfo.QuestHelperQuest.TROUBLED_TORTUGANS;
import static com.questhelper.questinfo.QuestHelperQuest.THE_RED_REEF;
import static com.questhelper.questinfo.QuestHelperQuest.PRYING_TIMES;
import static com.questhelper.questinfo.QuestHelperQuest.CURRENT_AFFAIRS;
import static com.questhelper.questinfo.QuestHelperQuest.CRAB_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.HAUNTED_MINE;
import static com.questhelper.questinfo.QuestHelperQuest.SHADES_OF_MORTTON;
import static com.questhelper.questinfo.QuestHelperQuest.A_SHELL_OF_A_FRIEND;
import static com.questhelper.questinfo.QuestHelperQuest.DADDYS_HOME;
import static com.questhelper.questinfo.QuestHelperQuest.A_RUFF_SITUATION;
import static com.questhelper.questinfo.QuestHelperQuest.THE_BIRDS_AND_THE_WASPS;
import static com.questhelper.questinfo.QuestHelperQuest.MISTHALIN_MYSTERY;
import static com.questhelper.questinfo.QuestHelperQuest.FALLEN_FROM_GRACE;
import static com.questhelper.questinfo.QuestHelperQuest.GRIM_TALES;
import static com.questhelper.questinfo.QuestHelperQuest.TAI_BWO_WANNAI_TRIO;
import static com.questhelper.questinfo.QuestHelperQuest.GETTING_AHEAD;
import static com.questhelper.questinfo.QuestHelperQuest.MUDFOOTS_BIG_ADVENTURE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_WRITINGS_ON_THE_WALL;
import static com.questhelper.questinfo.QuestHelperQuest.A_NEW_LEAF;
import static com.questhelper.questinfo.QuestHelperQuest.ETHICALLY_ACQUIRED_ANTIQUITIES;
import static com.questhelper.questinfo.QuestHelperQuest.THE_IDES_OF_MILK;
import static com.questhelper.questinfo.QuestHelperQuest.THE_CORSAIR_CURSE;
import static com.questhelper.questinfo.QuestHelperQuest.SLEEPING_GIANTS;
import static com.questhelper.questinfo.QuestHelperQuest.OBSERVATORY_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.SCORPION_CATCHER;
import static com.questhelper.questinfo.QuestHelperQuest.RATCATCHERS;
import static com.questhelper.questinfo.QuestHelperQuest.COOKS_ASSISTANT;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GARDEN_OF_DEATH;
import static com.questhelper.questinfo.QuestHelperQuest.HIS_FAITHFUL_SERVANTS;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GENERALS_SHADOW;
import static com.questhelper.questinfo.QuestHelperQuest.THE_CURSE_OF_ARRAV;
import static com.questhelper.questinfo.QuestHelperQuest.FIGHT_ARENA;
import static com.questhelper.questinfo.QuestHelperQuest.THE_HAND_IN_THE_SAND;
import static com.questhelper.questinfo.QuestHelperQuest.THE_FEUD;
import static com.questhelper.questinfo.QuestHelperQuest.THE_TOURIST_TRAP;
import static com.questhelper.questinfo.QuestHelperQuest.DESERT_TREASURE;
import static com.questhelper.questinfo.QuestHelperQuest.WHILE_GUTHIX_SLEEPS;
import static com.questhelper.questinfo.QuestHelperQuest.ONE_SMALL_FAVOUR;
import static com.questhelper.questinfo.QuestHelperQuest.PERILOUS_MOON;
import static com.questhelper.questinfo.QuestHelperQuest.PRIEST_IN_PERIL;
import static com.questhelper.questinfo.QuestHelperQuest.ROMEO__JULIET;
import static com.questhelper.questinfo.QuestHelperQuest.SCRAMBLED;
import static com.questhelper.questinfo.QuestHelperQuest.SHADOWS_OF_CUSTODIA;
import static com.questhelper.questinfo.QuestHelperQuest.SHILO_VILLAGE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GRAND_TREE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_FINAL_DAWN;
import static com.questhelper.questinfo.QuestHelperQuest.THE_HEART_OF_DARKNESS;
import static com.questhelper.questinfo.QuestHelperQuest.THE_PATH_OF_GLOUPHRIE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_RESTLESS_GHOST;
import static com.questhelper.questinfo.QuestHelperQuest.TWILIGHTS_PROMISE;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static com.questhelper.questinfo.QuestHelperQuest.DEATH_PLATEAU;
import static com.questhelper.questinfo.QuestHelperQuest.EADGARS_RUSE;
import static com.questhelper.questinfo.QuestHelperQuest.TROLL_ROMANCE;
import static com.questhelper.questinfo.QuestHelperQuest.TROLL_STRONGHOLD;
import static com.questhelper.questinfo.QuestHelperQuest.LOST_CITY;
import static com.questhelper.questinfo.QuestHelperQuest.PLAGUE_CITY;
import static com.questhelper.questinfo.QuestHelperQuest.BIOHAZARD;
import static com.questhelper.questinfo.QuestHelperQuest.UNDERGROUND_PASS;
import static com.questhelper.questinfo.QuestHelperQuest.REGICIDE;
import static com.questhelper.questinfo.QuestHelperQuest.ROVING_ELVES;
import static com.questhelper.questinfo.QuestHelperQuest.SHEEP_HERDER;
import static com.questhelper.questinfo.QuestHelperQuest.BIG_CHOMPY_BIRD_HUNTING;
import static com.questhelper.questinfo.QuestHelperQuest.MOURNINGS_END_PART_I;
import static com.questhelper.questinfo.QuestHelperQuest.MOURNINGS_END_PART_II;
import static com.questhelper.questinfo.QuestHelperQuest.SONG_OF_THE_ELVES;
import static com.questhelper.questinfo.QuestHelperQuest.BLACK_KNIGHTS_FORTRESS;
import static com.questhelper.questinfo.QuestHelperQuest.HOLY_GRAIL;
import static com.questhelper.questinfo.QuestHelperQuest.KINGS_RANSOM;
import static com.questhelper.questinfo.QuestHelperQuest.MERLINS_CRYSTAL;
import static com.questhelper.questinfo.QuestHelperQuest.MURDER_MYSTERY;
import static com.questhelper.questinfo.QuestHelperQuest.DRAGON_SLAYER_I;
import static com.questhelper.questinfo.QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG;
import static com.questhelper.questinfo.QuestHelperQuest.HEROES_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.FAMILY_CREST;
import static com.questhelper.questinfo.QuestHelperQuest.LEGENDS_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.GERTRUDES_CAT;
import static com.questhelper.questinfo.QuestHelperQuest.ICTHLARINS_LITTLE_HELPER;
import static com.questhelper.questinfo.QuestHelperQuest.A_TAIL_OF_TWO_CATS;
import static com.questhelper.questinfo.QuestHelperQuest.ANIMAL_MAGNETISM;
import static com.questhelper.questinfo.QuestHelperQuest.THE_DIG_SITE;
import static com.questhelper.questinfo.QuestHelperQuest.BONE_VOYAGE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_FREMENNIK_TRIALS;
import static com.questhelper.questinfo.QuestHelperQuest.LUNAR_DIPLOMACY;
import static com.questhelper.questinfo.QuestHelperQuest.DREAM_MENTOR;
import static com.questhelper.questinfo.QuestHelperQuest.DRAGON_SLAYER_II;
import static com.questhelper.questinfo.QuestHelperQuest.CREATURE_OF_FENKENSTRAIN;
import static com.questhelper.questinfo.QuestHelperQuest.THE_LOST_TRIBE;
import static com.questhelper.questinfo.QuestHelperQuest.DEATH_TO_THE_DORGESHUUN;
import static com.questhelper.questinfo.QuestHelperQuest.TEARS_OF_GUTHIX;
import static com.questhelper.questinfo.QuestHelperQuest.GARDEN_OF_TRANQUILLITY;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY;
import static com.questhelper.questinfo.QuestHelperQuest.DEMON_SLAYER;
import static com.questhelper.questinfo.QuestHelperQuest.TEMPLE_OF_IKOV;
import static com.questhelper.questinfo.QuestHelperQuest.ENTER_THE_ABYSS;
import static com.questhelper.questinfo.QuestHelperQuest.RECRUITMENT_DRIVE;
import static com.questhelper.questinfo.QuestHelperQuest.WANTED;
import static com.questhelper.questinfo.QuestHelperQuest.FAIRYTALE_I__GROWING_PAINS;
import static com.questhelper.questinfo.QuestHelperQuest.FAIRYTALE_II__CURE_A_QUEEN;
import static net.runelite.api.QuestState.*;
import static net.runelite.api.Skill.*;

/** Resumable regional visits and the reward dependencies that join their quest chains. */
final class RegionalRoute
{
	private static final Stop GHOSTSPEAK_AMULET = REST_AMULET;
	private static final Stop RING_OF_VISIBILITY = DT1_SHADOW_RING;
	private static final Stop GHOSTLY_ROBES_RECOVERY = CURSE_RECLAIM;
	private static final Stop KELDAGRIM_ENTRY = GIANT_START;
	private static final Stop KHARAZI_ENTRY = LG_START;
	private static final Stop MOGRE_ACCESS = SKIP_FINISH;

	/** Item and access sources enforced at the relevant checkpoint, including partial quest progress. */
	static Map<Stop, Set<Stop>> checkpointAccessPrerequisites()
	{
		return Map.of(
			FEN_GARDENER, Set.of(GHOSTSPEAK_AMULET),
			CURSE_VALDEZ, Set.of(GHOSTSPEAK_AMULET, RING_OF_VISIBILITY),
			GSH_START, Set.of(GHOSTLY_ROBES_RECOVERY),
			RAT_JOE, Set.of(KELDAGRIM_ENTRY),
			RFD_A_VANILLA, Set.of(KHARAZI_ENTRY),
			D2_SWAMP, Set.of(NATURE_START),
			RAG2_MOGRE, Set.of(MOGRE_ACCESS));
	}
	// These claim checkpoints are supplied by the early, Runecraft, Kourend and gnome routes.
	// Temple tutorial XP arrives in the live tally before the hand-in, so only credit the completion reward here.
	private static final Map<Stop, Map<Skill, Integer>> OTHER_ROUTE_REWARDS = Collections.unmodifiableMap(new TreeMap<>(Map.ofEntries(
		Map.entry(FINISH_COOK, Map.of(COOKING, 300)),
		Map.entry(HELP_FRED, Map.of(CRAFTING, 150)),
		Map.entry(RETURN_NOTES, Map.of(RUNECRAFT, RunecraftRoute.MYSTERIES_REWARD)),
		Map.entry(ABYSS_RETURN, Map.of(RUNECRAFT, RunecraftRoute.ABYSS_REWARD)),
		Map.entry(TEMPLE_FINISH, Map.of(RUNECRAFT, RunecraftRoute.TEMPLE_REWARD)),
		Map.entry(KOUREND_FINISH, Map.of()),
		Map.entry(QUEEN_HAND_IN, Map.of(THIEVING, 2000)),
		Map.entry(DEPTHS_RETURN, Map.of(AGILITY, 1500)),
		Map.entry(ASCENT_FINISH, Map.of(HUNTER, 1500, RUNECRAFT, 500)),
		Map.entry(TOWER_REPORT, Map.of(MINING, HouseRoute.TOWER_MINING_XP, SMITHING, 500)),
		Map.entry(TALE_FINISH, Map.of(MINING, 1500)),
		Map.entry(DIV_FINISH, Map.of()),
		Map.entry(TREE_REWARD, Map.of(ATTACK, 11450)),
		Map.entry(GRAND_STONE, Map.of(ATTACK, 18400, AGILITY, 7900, MAGIC, GnomeRoute.GRAND_MAGIC_XP)),
		Map.entry(FALL_CHALICE, Map.of(ATTACK, 13750, STRENGTH, 13750)),
		Map.entry(EYES_REPORT, Map.of(MAGIC, 12000, RUNECRAFT, 6000, WOODCUTTING, 2500, CONSTRUCTION, 250)),
		Map.entry(MM_REWARD, Map.of()))));

	private static final List<Definition> QUESTS = List.of(
		new Definition(RECRUITMENT_DRIVE, List.of(RECRUIT_START, RECRUIT_CLEAR, RECRUIT_FINISH),
			Set.of(BK_FINISH, DRUID_FINISH), Map.of(), Map.of(AGILITY, 1000, HERBLORE, 1000, PRAYER, 1000), 0, 1, 1),
		new Definition(WANTED, List.of(WANTED_START, WANTED_SQUIRE, WANTED_TIFFY, WANTED_AMIK, WANTED_ASSIGN,
			WANTED_ORB, WANTED_SAVANT, WANTED_DAQUARIUS, WANTED_KNIGHT, WANTED_DEBRIEF, WANTED_ESSENCE, WANTED_CANIFIS,
			WANTED_SOLUS, WANTED_FINISH), Set.of(RECRUIT_FINISH, TRIBE_FINISH, PIP_REWARD, ABYSS_RETURN),
			Map.of(), Map.of(SLAYER, 5000), 0, 3, 4, 5, 6, 7, 8, 8, 8, 8, 8, 9, 9, 10),
		new Definition(DEMON_SLAYER, List.of(DEMON_START, DEMON_PRYSIN, DEMON_ROVIN, DEMON_DRAIN, DEMON_SEWER,
			DEMON_TRAIBORN, DEMON_SWORD, DEMON_FIGHT, DEMON_BANISH), Set.of(), Map.of(), Map.of(),
			0, 1, 2, 2, 2, 2, 2, 2, 2),
		new Definition(TEMPLE_OF_IKOV, List.of(IKOV_START, IKOV_BOOTS, IKOV_LIGHTEN, IKOV_BRIDGE, IKOV_LEVER, IKOV_ARROWS,
			IKOV_DISARM, IKOV_PULL_TRAP, IKOV_LESARKUS, IKOV_WINELDA, IKOV_KEY, IKOV_WALL, IKOV_CHOICE, IKOV_PENDANT, IKOV_FINISH),
			Set.of(), Map.of(), Map.of(RANGED, 10500, FLETCHING, 8000), 0, 10, 10, 10, 10, 10, 10, 20, 30, 40, 60, 60, 60, 70, 70),
		new Definition(GARDEN_OF_TRANQUILLITY, List.of(GOT_START, GOT_ACTIVATE, GOT_ELSTAN, GOT_MARIGOLD, GOT_CURE_MARIGOLD, GOT_PICK_MARIGOLD,
			GOT_DELPHINIUMS, GOT_LYRA, GOT_ONIONS, GOT_CURE_ONIONS, GOT_ORCHIDS, GOT_KRAGEN,
			GOT_CABBAGES, GOT_CURE_CABBAGES, GOT_SNOWDROPS, GOT_DANTAERA, GOT_SHOOT, GOT_POT,
			GOT_WATER, GOT_ALTHRIC, GOT_WELL, GOT_ROSES, GOT_FISH, GOT_BERNALD,
			GOT_FIRST_CURE, GOT_ALAIN, GOT_MIX_CURE, GOT_VINE_CURE, GOT_VINE_SEEDS, GOT_TREE,
			GOT_PLANT, GOT_TROLLEY, GOT_KING_LOAD, GOT_KING_PLACE, GOT_SARA_LOAD, GOT_SARA_PLACE,
			GOT_REVIEW, GOT_REPLACE_RING, GOT_FINISH),
			Set.of(FEN_FINISH), Map.of(FARMING, 25), Map.of(FARMING, 5000),
			0, 10, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 40, 50),
		new Definition(TEARS_OF_GUTHIX, List.of(TOG_START, TOG_LENS, TOG_OIL,
			TOG_LIGHT, TOG_CROSS, TOG_MINE, TOG_CARVE, TOG_FINISH),
			Set.of(), Map.of(), Map.of(CRAFTING, 1000), 0, 1, 1, 1, 1, 1, 1, 1),
		new Definition(DEATH_TO_THE_DORGESHUUN, List.of(DORG_START, DORG_ROBES, DORG_BUY, DORG_ZANIK, DORG_DUKE, DORG_SUN,
			DORG_CITIZEN, DORG_CHURCH, DORG_GOBLIN, DORG_SHOP, DORG_MARK, DORG_HAM,
			DORG_DEACON, DORG_STORE, DORG_GUARD_ONE, DORG_GUARD_TWO, DORG_GUARD_THREE, DORG_GUARD_FOUR,
			DORG_GUARD_FIVE, DORG_LISTEN, DORG_BODY, DORG_RUBBLE, DORG_JUNA, DORG_TEARS,
			DORG_STORY, DORG_CRATE, DORG_MILL, DORG_MILL_GUARDS, DORG_SIGMUND, DORG_DRILL,
			DORG_FINISH),
			Set.of(TRIBE_FINISH), Map.of(), Map.of(THIEVING, 2000, RANGED, 2000),
			0, 1, 1, 1, 3, 3, 3, 3, 3, 3, 3, 4, 4, 5, 5, 5, 5, 5, 5, 5, 6, 6, 6, 7, 8, 9, 9, 10, 10, 11, 12),
		new Definition(CREATURE_OF_FENKENSTRAIN, List.of(FEN_BRAIN, FEN_START, FEN_STAR, FEN_MEMORIAL,
			FEN_GARDENER, FEN_HEAD, FEN_EXPERIMENT, FEN_GRAVES,
			FEN_BODY, FEN_SEW, FEN_SHED, FEN_MOULD, FEN_CAST, FEN_REPAIR, FEN_REPORT,
			FEN_CREATURE, FEN_FINISH),
			Set.of(PIP_REWARD, PIP_BLESS), Map.of(), Map.of(THIEVING, 1000),
			0, 0, 1, 1, 1, 1, 1, 1, 1, 2, 3, 3, 3, 3, 4, 5, 6),
		new Definition(THE_LOST_TRIBE, List.of(TRIBE_START, TRIBE_WITNESS, TRIBE_DUKE, TRIBE_RUBBLE, TRIBE_BROOCH, TRIBE_BROOCH_DUKE, TRIBE_BOOK,
			TRIBE_READ, TRIBE_GENERALS, TRIBE_MISTAG, TRIBE_REPORT, TRIBE_KEY, TRIBE_CHEST, TRIBE_HAM,
			TRIBE_TREATY, TRIBE_FINISH),
			Set.of(GOBLIN_FINISH, RETURN_NOTES), Map.of(), Map.of(MINING, 3000),
			0, 1, 2, 3, 4, 4, 5, 5, 6, 7, 8, 9, 9, 9, 9, 10),
		new Definition(DRAGON_SLAYER_II, List.of(D2_START, D2_MUSA, D2_CRANDOR, D2_MINE, D2_MURAL, D2_SPAWN, D2_MURAL_RETURN,
			D2_HOUSE, D2_CHEST_ONE, D2_CHEST_TWO, D2_FUNGI, D2_BRIAR, D2_MUSHTREE, D2_MAP_HAND,
			D2_MAP_PUZZLE, D2_JARDRIC, D2_ROWBOAT, D2_ROWBOAT_DALLAS, D2_LITHKREN, D2_DIARY, D2_BOB,
			D2_SPHINX, D2_ONEIRO, D2_HERB, D2_DREAM_POTION, D2_DREAM_ENTER, D2_ROBERT, D2_DREAM_BOB,
			D2_AMELIA, D2_CRYPT, D2_RELDO, D2_SARAH, D2_AVA, D2_SWAMP, D2_BRUNDT,
			D2_TORFINN, D2_VORKATH, D2_UNGAEL_KEY, D2_JUNGLE, D2_OTTO, D2_FORGE_LIGHT, D2_FORGE,
			D2_VAULT, D2_VAULT_BOB, D2_ROALD, D2_RECRUIT_BRUNDT, D2_RECRUIT_AMIK, D2_RECRUIT_ARDY, D2_COUNCIL,
			D2_FLEET, D2_REPAIR, D2_BOARD_FLEET, D2_WAVES, D2_GALVEK, D2_FINISH),
			Set.of(LG_FINISH, DM_FINISH, TC_FINISH, AN_FINISH, AHOY_FINISH, BV_FINISH, KOUREND_FINISH),
			Map.of(MAGIC, 75, SMITHING, 70, MINING, 68, CRAFTING, 62, AGILITY, 60, THIEVING, 60, CONSTRUCTION, 50, HITPOINTS, 50),
			Map.of(SMITHING, 80000, MINING, 60000, AGILITY, 50000, THIEVING, 50000),
			0, 5, 10, 15, 17, 22, 25, 35, 40, 40, 40, 40, 40, 40, 45,
			55, 60, 65, 70, 80, 90, 95, 100, 105, 105, 105, 110, 115, 125, 125,
			125, 125, 125, 125, 125, 125, 125, 125, 125, 125, 130, 130, 135, 150, 155,
			160, 160, 160, 161, 170, 175, 180, 185, 200, 205),
		new Definition(DREAM_MENTOR, List.of(DM_START, DM_FEED20, DM_TALK20, DM_FEED40, DM_TALK40, DM_FEED70, DM_TALK70,
			DM_JACK, DM_GIVE, DM_FEED100, DM_RECOVER, DM_ONEIRO, DM_GOUTWEED, DM_WATER, DM_POTION, DM_ENTER, DM_FIGHT, DM_FINISH),
			Set.of(LD_FINISH, EAD_FINISH), Map.of(), Map.of(HITPOINTS, 15000, MAGIC, 10000),
			0, 4, 6, 8, 10, 12, 14, 16, 16, 16, 18, 20, 24, 24, 24, 24, 24, 26),
		new Definition(LUNAR_DIPLOMACY, List.of(LD_START, LD_SEAL, LD_BOARD, LD_CAPTAIN, LD_JACK, LD_BENTLEY, LD_JACK_BACK, LD_SHULTZ,
			LD_BURNS, LD_LEE, LD_DAVEY, LD_CABIN, LD_TAR, LD_OIL, LD_LANTERN, LD_CANNON,
			LD_CHART, LD_CHEST, LD_PILLAR, LD_CRATE, LD_SAIL, LD_TOWN, LD_ONEIRO, LD_YAGA,
			LD_TOOTH, LD_POTION, LD_POTION_REPORT, LD_AIR, LD_FIRE, LD_WATER, LD_EARTH, LD_STAFF_REPORT,
			LD_ORE, LD_BAR, LD_HELM, LD_CAPE, LD_METEORA, LD_TIARA, LD_AMULET, LD_SELENE,
			LD_RING, LD_HIDES, LD_CLOTHES, LD_OUTFIT, LD_DREAM, LD_CHALLENGES, LD_ME, LD_FINISH), Set.of(FR_FINISH, LC_FINISH, RETURN_NOTES, SHILO_FINISH),
			Map.of(HERBLORE, 5, CRAFTING, 61, DEFENCE, 40, FIREMAKING, 49, MAGIC, 65, MINING, 60, WOODCUTTING, 55),
			Map.of(MAGIC, 5000, RUNECRAFT, 5000), 0, 10, 20, 30, 40, 45, 50, 60, 70, 80, 90, 100, 110, 110, 110, 110, 110, 110, 110, 110, 120, 125, 130, 135,
			140, 140, 140, 145, 145, 145, 145, 145, 155, 155, 155, 155, 155, 155, 155, 155, 155, 155, 155, 155, 160, 165, 175, 180),
		new Definition(THE_FREMENNIK_TRIALS, List.of(FR_START, FR_FINISH), Set.of(), Map.of(),
			Map.of(AGILITY, 2812, ATTACK, 2812, CRAFTING, 2812, DEFENCE, 2812, FISHING, 2812,
				FLETCHING, 2812, HITPOINTS, 2812, STRENGTH, 2812, THIEVING, 2812, WOODCUTTING, 2812), 0, 8),
		new Definition(THE_DIG_SITE, List.of(DG_START, DG_LETTER, DG_FIRST_ATTEMPT, DG_STUDY_ONE, DG_EXAM_ONE,
			DG_STUDY_TWO, DG_EXAM_TWO, DG_STUDY_THREE, DG_EXAM_THREE, DG_TALISMAN, DG_INVITATION, DG_WINCH,
			DG_DOUG, DG_REAGENTS, DG_ANALYSE, DG_MIX, DG_CLEAR, DG_TABLET, DG_FINISH),
			Set.of(), Map.of(), Map.of(MINING, 15300, HERBLORE, 2000),
			0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 6, 6, 6, 7, 8, 8),
		new Definition(BONE_VOYAGE, List.of(BV_START, BV_FOREMAN, BV_PROPOSAL, BV_GATE, BV_AGREEMENT, BV_LUMBER,
			BV_NAVIGATOR, BV_JACK, BV_RETURN_NAV, BV_CHARM, BV_POTION, BV_HAND_CHARM, BV_HAND_POTION, BV_FINISH),
			Set.of(DG_FINISH), Map.of(), Map.of(), 0, 5, 10, 11, 15, 20, 21, 22, 23, 25, 25, 25, 25, 30),
		new Definition(GERTRUDES_CAT, List.of(GC_START, GC_CHILDREN, GC_MILK, GC_FISH, GC_NEST, GC_REUNITE, GC_FINISH),
			Set.of(), Map.of(), Map.of(COOKING, 1525),
			0, 1, 2, 3, 4, 4, 5),
		new Definition(ICTHLARINS_LITTLE_HELPER, List.of(IC_CAT, IC_START, IC_ROCK, IC_MEMORY, IC_SPHINX, IC_PRIEST, IC_JAR,
			IC_RETURN_JAR, IC_REPORT, IC_LINEN, IC_SALTWATER, IC_SUNTRAP, IC_EMBALMER, IC_CARPENTER,
			IC_RITUAL, IC_SYMBOL, IC_POSSESSED, IC_EXIT, IC_FINISH),
			Set.of(GC_FINISH), Map.of(), Map.of(THIEVING, 4500, AGILITY, 4000, WOODCUTTING, 4000),
			0, 0, 2, 3, 5, 6, 7, 12, 14, 15, 15, 15, 15, 15, 16, 17, 19, 24, 25),
		new Definition(A_TAIL_OF_TWO_CATS, List.of(TC_CAT, TC_REPLACE, TC_REENCHANT, TC_START, TC_HILD, TC_BOB_FIRST, TC_GERTRUDE,
			TC_RELDO, TC_BOB_SECOND, TC_SPHINX, TC_GARDEN, TC_CHORES, TC_WAIT, TC_REPORT,
			TC_APOTH, TC_CURE, TC_BOB_LAST, TC_FINISH, TC_PRESENT, TC_LAMP),
			Set.of(IC_FINISH), Map.of(), Map.of(),
			0, 0, 5, 0, 5, 15, 20, 25, 30, 35, 40, 40, 40, 45, 50, 55, 60, 65, 70, 70),
		new Definition(ANIMAL_MAGNETISM, List.of(AN_START, AN_HUSBAND, AN_ALICE, AN_CRONE, AN_HAND_AMULET, AN_ECTO, AN_CHICKENS,
			AN_DELIVER_CHICKENS, AN_WITCH, AN_MAGNET, AN_DELIVER_MAGNET, AN_TEST_TREE, AN_TURAEL, AN_TWIGS,
			AN_NOTES, AN_TRANSLATE, AN_PATTERN, AN_CONTAINER, AN_FINISH),
			Set.of(REST_FINISH, ERNEST_FINISH, PIP_REWARD), Map.of(SLAYER, 18, CRAFTING, 19, RANGED, 30, WOODCUTTING, 35), Map.of(CRAFTING, 1000, FLETCHING, 1000, SLAYER, 1000, WOODCUTTING, 2500),
			0, 10, 20, 70, 76, 100, 100, 100, 120, 140, 140, 150, 160, 180, 180, 200, 210, 220, 230),
		new Definition(FAMILY_CREST, List.of(FC_START, FC_CALEB, FC_TRADER, FC_AVAN, FC_BOOT, FC_MINE,
			FC_SMELT, FC_CRAFT, FC_DELIVER, FC_JOHN, FC_CHRONOZON, FC_ASSEMBLE,
			FC_FINISH),
			Set.of(), Map.of(), Map.of(MINING, 2000, SMITHING, 2000, CRAFTING, 2000),
			0, 1, 4, 5, 6, 7, 7, 7, 7, 8, 10, 10, 10),
		new Definition(LEGENDS_QUEST, List.of(LG_START, LG_WEST, LG_MIDDLE, LG_EAST, LG_ROARER, LG_GUJUO,
			LG_CAVE, LG_SKETCH, LG_BOOKCASE, LG_LOCK, LG_BOULDERS, LG_RUNES,
			LG_GEMS, LG_BOWL, LG_BLESS, LG_WATER, LG_FREE, LG_SEEDS,
			LG_DRY_POOL, LG_POOL_LEAD, LG_ARDRIGAL, LG_SNAKEWEED, LG_BREW, LG_ORB, LG_WINCH,
			LG_CRYSTALS, LG_HEART, LG_ECHNED, LG_SOURCE_FIGHT, LG_SOURCE, LG_TREE,
			LG_TOTEM, LG_REPLACE, LG_TOKEN, LG_REPORT, LG_TRAIN, LG_FINISH),
			Set.of(FC_FINISH, HE_FINISH, SHILO_FINISH, UP_FINISH, FALL_CHALICE), Map.of(), Map.of(),
			0, 1, 1, 1, 2, 3, 5, 5, 8, 8, 8, 8, 8, 8, 8, 8, 8, 12, 13, 14, 15, 15, 15, 15, 15, 16, 17, 18, 20, 22, 25, 30, 35, 40, 40, 50, 70),
		new Definition(HEROES_QUEST, List.of(HE_START, HE_GERRANT, HE_OIL, HE_TAV_ENTRY, HE_DUSTY, HE_FISH,
			HE_COOK, HE_KATRINE, HE_TROBERT, HE_MANSION, HE_BLACK_GRIP, HE_CHEST,
			HE_KATRINE_RETURN, HE_STRAVEN, HE_ALFONSE, HE_PHOENIX_KEY, HE_PHOENIX_GRIP, HE_PHOENIX_CANDLE,
			HE_STRAVEN_RETURN, HE_ICE, HE_ENTRANA, HE_FIREBIRD, HE_FINISH),
			Set.of(DS_FINISH, ARRAV_FINISH, LC_FINISH, MC_FINISH), Map.of(),
			Map.ofEntries(Map.entry(ATTACK, 3075), Map.entry(DEFENCE, 3075), Map.entry(STRENGTH, 3075),
				Map.entry(HITPOINTS, 3075), Map.entry(RANGED, 2075), Map.entry(FISHING, 2725), Map.entry(COOKING, 2825),
				Map.entry(WOODCUTTING, 1575), Map.entry(FIREMAKING, 1575), Map.entry(SMITHING, 2275),
				Map.entry(MINING, 2575), Map.entry(HERBLORE, 1325))),
		new Definition(DRAGON_SLAYER_I, List.of(DS_START, DS_OZIACH, DS_BRIEF, DS_ORACLE, DS_THALZAR, DS_LOZAR,
			DS_MELZAR, DS_SHIELD, DS_BUY_SHIP, DS_REPAIR, DS_NED, DS_SAIL,
			DS_SHORTCUT, DS_VOLCANO, DS_ELVARG, DS_FINISH),
			Set.of(), Map.of(), Map.of(STRENGTH, 18650, DEFENCE, 18650),
			0, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 7, 8, 8, 8, 9),
		new Definition(SHIELD_OF_ARRAV_PHOENIX_GANG, List.of(ARRAV_START, ARRAV_BARAEK, ARRAV_STRAVEN, ARRAV_REPORT, ARRAV_JOIN, ARRAV_PHOENIX_SHIELD,
			ARRAV_CHARLIE, ARRAV_KATRINE, ARRAV_STOREROOM, ARRAV_CROSSBOWS, ARRAV_BLACK_SHIELD, ARRAV_CURATOR,
			ARRAV_TRADE, ARRAV_COMBINE, ARRAV_FINISH),
			Set.of(), Map.of(), Map.of(),
			0, 3, 4, 8, 8, 9, 0, 0, 0, 0, 0, 9, 9, 9, 9),
		new Definition(MERLINS_CRYSTAL, List.of(MC_START, MC_KEEP, MC_BONES, MC_CANDLE, MC_LADY, MC_BREAD,
			MC_WORDS, MC_RITUAL, MC_CRYSTAL, MC_FINISH),
			Set.of(), Map.of(), Map.of(FIREMAKING, 1000),
			0, 3, 4, 4, 4, 4, 4, 4, 5, 6),
		new Definition(HOLY_GRAIL, List.of(HG_START, HG_PRIEST, HG_HIGH_PRIEST, HG_NAPKIN, HG_WHISTLES, HG_TITAN, HG_FISHER,
			HG_FEATHER, HG_PERCIVAL, HG_GRAIL, HG_FINISH),
			Set.of(MC_FINISH), Map.of(), Map.of(PRAYER, 11000, DEFENCE, 15300),
			0, 3, 3, 4, 4, 4, 4, 8, 8, 9, 9),
		new Definition(BLACK_KNIGHTS_FORTRESS, List.of(BK_START, BK_LISTEN, BK_CABBAGE, BK_FINISH),
			Set.of(), Map.of(), Map.of(),
			0, 1, 2, 3),
		new Definition(MURDER_MYSTERY, List.of(MURDER_START, MM_PRINTS, MM_POISON, MM_SUSPECT),
			Set.of(), Map.of(), Map.of(CRAFTING, 1406),
			0, 1, 1, 1),
		new Definition(KINGS_RANSOM, List.of(KR_START, KR_GUARD, KR_CLUES, KR_GOSSIP, KR_TRIAL, KR_STATUE, KR_ESCAPE,
			KR_GRAIL, KR_SCROLL, KR_ARTHUR, KR_UNIFORM, KR_FINISH),
			Set.of(HG_FINISH, BK_FINISH, MM_SUSPECT, FAVOUR_LAMPS), Map.of(DEFENCE, 65), Map.of(DEFENCE, 33000, MAGIC, 5000),
			0, 5, 10, 15, 25, 40, 45, 65, 70, 75, 80, 85),
		new Definition(SONG_OF_THE_ELVES, List.of(SONG_START, SONG_KING, SONG_PLAN, SONG_DISGUISE, SONG_PRISON, SONG_LIQUID,
			SONG_RESCUE, SONG_REPORT, SONG_HIDEOUT, SONG_WEST, SONG_EAST, SONG_UPRISING,
			SONG_BASEMENT, SONG_KNIGHTS, SONG_CONFRONT, SONG_LLETYA, SONG_FALLS, SONG_PILLARS,
			SONG_BAX, SONG_PLANT, SONG_AMLODD, SONG_TRAHAEARN, SONG_ELDER_HERB, SONG_POTION,
			SONG_LIBRARY, SONG_FORGOTTEN, SONG_ITHELL, SONG_CADARN, SONG_CRWYS, SONG_AMLODD_SEAL,
			SONG_MEILYR, SONG_HEFIN, SONG_TRAHAEARN_SEAL, SONG_IORWERTH, SONG_LIBRARY_RETURN, SONG_ELDER_LEADS,
			SONG_FIND_HEFIN, SONG_FIND_CRWYS, SONG_ELDER_REPORT, SONG_ORB, SONG_ORB_RETURN, SONG_TRAIL,
			SONG_CHILDREN, SONG_VILLAGE, SONG_ITHELL_CLUE, SONG_SYMBOLS, SONG_STATUE, SONG_ITHELL_TALK,
			SONG_DIG_TYRAS, SONG_DIG_ZUL, SONG_DIG_PRIF, SONG_MEILYR_FINISH, SONG_CAMP, SONG_EXPLOSIVES,
			SONG_HOLES, SONG_DEFEND, SONG_ESSYLLT, SONG_SEREN_PREP, SONG_SEREN, SONG_FINISH),
			Set.of(ME2_FINISH, HISTORY_FINISH, DRUID_FINISH),
			Map.of(AGILITY, 70, CONSTRUCTION, 70, FARMING, 70, HERBLORE, 70, HUNTER, 70, MINING, 70, SMITHING, 70, WOODCUTTING, 70),
			Map.of(AGILITY, 40000, CONSTRUCTION, 40000, FARMING, 40000, HERBLORE, 40000, HUNTER, 40000, MINING, 40000, SMITHING, 40000, WOODCUTTING, 40000),
			0, 2, 4, 10, 18, 22, 24, 26, 28, 40, 40, 42, 45, 46, 50, 56, 66, 68, 70, 72, 78, 82, 84, 86, 88, 92, 94, 96, 98, 100, 102, 104, 106, 108, 110, 116, 116, 116, 120, 124, 130, 136, 142, 146, 156, 160, 160, 160, 160, 160, 160, 160, 164, 166, 167, 168, 176, 180, 186, 188),
		new Definition(SHEEP_HERDER, List.of(HERD_START, HERD_OUTFIT, HERD_PEN, HERD_BONES, HERD_FINISH),
			Set.of(), Map.of(), Map.of(HUNTER, 1000),
			0, 1, 2, 2, 2),
		new Definition(BIG_CHOMPY_BIRD_HUNTING, List.of(CHOMPY_START, CHOMPY_ARROWS, CHOMPY_QUESTIONS, CHOMPY_BELLOWS, CHOMPY_BAIT, CHOMPY_LURE,
			CHOMPY_BOW, CHOMPY_HUNT, CHOMPY_SEASON, CHOMPY_COOK, CHOMPY_FINISH),
			Set.of(), Map.of(), Map.of(FLETCHING, 262, COOKING, 1470, RANGED, 735),
			0, 5, 10, 15, 20, 25, 40, 45, 50, 55, 60),
		new Definition(MOURNINGS_END_PART_I, List.of(ME1_START, ME1_ARIANWYN, ME1_DISGUISE, ME1_SOAP, ME1_REPAIR, ME1_ASSIGN,
			ME1_GNOME, ME1_TOADS, ME1_SHEEP, ME1_REPORT, ME1_APPLE, ME1_MUSH,
			ME1_DISTIL, ME1_TOXIN, ME1_POISON, ME1_SECRET, ME1_FINISH),
			Set.of(ROV_FINISH, HERD_FINISH, CHOMPY_FINISH), Map.of(RANGED, 60, THIEVING, 50), Map.of(THIEVING, 40000, HITPOINTS, 25000),
			0, 2, 3, 3, 3, 3, 5, 5, 5, 5, 6, 6, 6, 6, 6, 7, 8),
		new Definition(MOURNINGS_END_PART_II, List.of(ME2_START, ME2_KEY, ME2_SAMPLE, ME2_RETURN, ME2_ELUNED, ME2_LIGHT1,
			ME2_LIGHT2, ME2_LIGHT3, ME2_LIGHT4, ME2_LIGHT5, ME2_LIGHT6, ME2_DEATH,
			ME2_CHARGE, ME2_SEAL, ME2_FINISH),
			Set.of(ME1_FINISH), Map.of(), Map.of(AGILITY, 60000),
			0, 5, 10, 10, 30, 40, 40, 40, 40, 40, 40, 40, 40, 40, 50),
		new Definition(PLAGUE_CITY, List.of(PL_START, PL_MASK, PL_PHOTO, PL_WATER, PL_DIG, PL_GRILL,
			PL_JETHICK, PL_FAMILY, PL_HOUSE, PL_CLERK, PL_BRAVEK, PL_ELENA,
			PL_FINISH),
			Set.of(), Map.of(), Map.of(MINING, 2425),
			0, 1, 2, 3, 7, 8, 10, 20, 23, 24, 25, 27, 28),
		new Definition(BIOHAZARD, List.of(BIO_START, BIO_JERICO, BIO_BIRDS, BIO_OMART, BIO_POISON, BIO_DISGUISE,
			BIO_DISTILLATOR, BIO_ELENA, BIO_CHEMIST, BIO_VARROCK, BIO_REPORT, BIO_FINISH),
			Set.of(PL_FINISH), Map.of(), Map.of(THIEVING, 1250),
			0, 1, 2, 4, 5, 6, 6, 7, 10, 12, 14, 15),
		new Definition(UNDERGROUND_PASS, List.of(UP_START, UP_ENTER, UP_BRIDGE, UP_ORBS, UP_MAZE, UP_WELL,
			UP_DWARFS, UP_WITCH, UP_DOLL, UP_IBAN, UP_FINISH),
			Set.of(BIO_FINISH), Map.of(), Map.of(AGILITY, 3000, ATTACK, 3000),
			0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
		new Definition(REGICIDE, List.of(REG_START, REG_PASS, REG_TRACKER, REG_PENDANT, REG_TRACKS, REG_GUARD,
			REG_TYRAS, REG_RECIPE, REG_TAR, REG_STILL, REG_ASSEMBLE, REG_CATAPULT,
			REG_MESSAGE, REG_ARIANWYN, REG_FINISH),
			Set.of(UP_FINISH), Map.of(CRAFTING, 10), Map.of(AGILITY, 13750),
			0, 2, 4, 5, 6, 8, 9, 10, 11, 11, 11, 11, 12, 13, 14),
		new Definition(ROVING_ELVES, List.of(ROV_START, ROV_ELUNED, ROV_PEBBLE, ROV_GUARD, ROV_BLESS, ROV_PLANT, ROV_FINISH),
			Set.of(REG_FINISH, FALL_CHALICE), Map.of(), Map.of(STRENGTH, 10000),
			0, 2, 3, 3, 4, 4, 5),
		new Definition(LOST_CITY, List.of(LC_START, LC_SHAMUS, LC_ENTRANA, LC_BRANCH, LC_STAFF, LC_FINISH),
			Set.of(), Map.of(), Map.of(CRAFTING, 1500, WOODCUTTING, 1500),
			0, 1, 2, 3, 3, 3),
		new Definition(FAIRYTALE_I__GROWING_PAINS, List.of(FT1_START, FT1_FARMERS, FT1_GODFATHER, FT1_NUFF, FT1_ZANDAR, FT1_SKULL,
			FT1_MORTIFER, FT1_ENCHANT, FT1_FIGHT, FT1_FINISH),
			Set.of(LC_FINISH, NATURE_FINISH), Map.of(), Map.of(FARMING, 3500, ATTACK, 2000, MAGIC, 1000),
			0, 10, 20, 30, 40, 50, 50, 60, 70, 80),
		new Definition(FAIRYTALE_II__CURE_A_QUEEN, List.of(FT2_START, FT2_RETURN, FT2_CERT, FT2_SIGN, FT2_PERMISSION, FT2_HIDEOUT,
			FT2_STEAL, FT2_NUFF, FT2_ESSENCE, FT2_FLOWER, FT2_CLAW, FT2_POTION, FT2_QUEEN,
			FT2_FINISH),
			Set.of(FT1_FINISH), Map.of(), Map.of(HERBLORE, 3500, THIEVING, 2500),
			0, 10, 20, 20, 20, 40, 50, 50, 65, 70, 70, 70, 73, 75),
		new Definition(DEATH_PLATEAU, List.of(DEATH_START, DEATH_EOHRIC, DEATH_HAROLD, DEATH_ADVICE, DEATH_DRINK, DEATH_DICE,
			DEATH_IOU, DEATH_LOCK, DEATH_PATH, DEATH_SPIKES, DEATH_MAP, DEATH_FINISH),
			Set.of(), Map.of(), Map.of(ATTACK, 3000),
			0, 10, 20, 30, 40, 50, 55, 60, 70, 70, 70, 70),
		new Definition(TROLL_STRONGHOLD, List.of(TS_START, TS_DAD, TS_GENERAL, TS_RESCUE, TS_FINISH),
			Set.of(DEATH_FINISH), Map.of(), Map.of(AGILITY, 2000),
			0, 10, 20, 30, 40),
		new Definition(EADGARS_RUSE, List.of(EAD_START, EAD_FIRST, EAD_COOK, EAD_IDEA, EAD_ZOO, EAD_PARROT,
			EAD_RACK, EAD_ROBE, EAD_SUPPLIES, EAD_POTION, EAD_FETCH, EAD_MAN,
			EAD_DISTRACT, EAD_GOUTWEED, EAD_FINISH),
			Set.of(TS_FINISH, DRUID_FINISH), Map.of(HERBLORE, 31), Map.of(HERBLORE, 11000),
			0, 10, 15, 25, 30, 30, 50, 60, 60, 80, 85, 86, 87, 90, 100),
		new Definition(ALFRED_GRIMHANDS_BARCRAWL, List.of(BC_START, BC_REPLACE, BC_BLUE_MOON, BC_JOLLY_BOAR, BC_RISING_SUN, BC_RUSTY_ANCHOR,
			BC_KARAMJA, BC_DEAD_MANS_CHEST, BC_FLYING_HORSE, BC_FORESTERS, BC_BLURBERRY, BC_DRAGON_INN,
			BC_FINISH),
			Set.of(), Map.of(), Map.of()),
		new Definition(HORROR_FROM_THE_DEEP, List.of(HFD_START, HFD_BRIDGE_W, HFD_BRIDGE_E, HFD_KEY, HFD_ENTER, HFD_TAR,
			HFD_LIGHT, HFD_GLASS, HFD_AIR, HFD_WATER, HFD_EARTH, HFD_FIRE,
			HFD_ARROW, HFD_SWORD, HFD_JOSSIK, HFD_DAGANNOTH, HFD_MOTHER, HFD_BOOK),
			Set.of(BC_FINISH), Map.of(), LighthouseProgress.XP),
		new Definition(RECIPE_FOR_DISASTER_START, List.of(RFO_START, RFO_NEWT, RFO_ALE, RFO_TOMATO, RFO_FRUIT, RFO_ASHES,
			RFO_DIRTY, RFO_HAND_IN, RFO_FINISH),
			Set.of(FINISH_COOK), Map.of(COOKING, 10), Map.of()),
		new Definition(RECIPE_FOR_DISASTER_DWARF, List.of(
			RFD_D_INSPECT, RFD_D_RECIPE, RFD_D_ALES, RFD_D_ROHAK, RFD_D_ORDER,
			RFD_D_PAY, RFD_D_CAKE, RFD_D_ICE_GLOVES, RFD_D_ICEFIEND, RFD_D_FINISH),
			Set.of(RFO_FINISH, FISHCON_FINISH), Map.of(), Map.of(COOKING, 1000, SLAYER, 1000)),
		new Definition(RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE, List.of(
			RFD_G_INSPECT, RFD_G_CHEF, RFD_G_CHARCOAL, RFD_G_REQUEST, RFD_G_BREAD,
			RFD_G_ORANGE, RFD_G_BAIT, RFD_G_SLOP, RFD_G_FINISH),
			Set.of(RFO_FINISH, GOBLIN_FINISH), Map.of(), Map.of(COOKING, 1000, FARMING, 1000, CRAFTING, 1000)),
		new Definition(RECIPE_FOR_DISASTER_PIRATE_PETE, List.of(
			RFD_P_INSPECT, RFD_P_COOK, RFD_P_GEAR, RFD_P_DIVE, RFD_P_NUNG,
			RFD_P_ROCKS, RFD_P_CAVE, RFD_P_HIDES, RFD_P_REPORT, RFD_P_WIRE,
			RFD_P_CRAB, RFD_P_KELP, RFD_P_EXIT, RFD_P_RECIPE, RFD_P_MIX,
			RFD_P_BAKE, RFD_P_FINISH),
			Set.of(RFO_FINISH), Map.of(), Map.of(COOKING, 1000, CRAFTING, 1000, FISHING, 1000, SMITHING, 1000)),
		new Definition(RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE, List.of(
			RFD_L_INSPECT, RFD_L_TRAILBORN, RFD_L_EGG, RFD_L_MILK, RFD_L_FLOUR,
			RFD_L_MIX, RFD_L_BAKE, RFD_L_FINISH),
			Set.of(RFO_FINISH, CHOMPY_FINISH, BIO_FINISH, DEMON_BANISH, MM_SUSPECT, NATURE_FINISH, WH_FINISH), Map.of(), Map.of(COOKING, 2500, MAGIC, 2500)),
		new Definition(RECIPE_FOR_DISASTER_EVIL_DAVE, List.of(
			RFD_E_INSPECT, RFD_E_DAVE, RFD_E_DORIS, RFD_E_SPICES, RFD_E_TEST,
			RFD_E_APPROVE, RFD_E_FINISH),
			Set.of(RFO_FINISH, GC_FINISH, STORM_FINISH), Map.of(), Map.of(COOKING, 7000)),
		new Definition(RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE, List.of(
			RFD_S_INSPECT, RFD_S_RANTZ, RFD_S_COAST, RFD_S_FELL, RFD_S_BOAT,
			RFD_S_SIGNAL, RFD_S_CHOMPY, RFD_S_RETURN, RFD_S_REPORT, RFD_S_BELLOWS,
			RFD_S_SWAMP, RFD_S_ROCK, RFD_S_BALLOON, RFD_S_JUBBLY, RFD_S_COOK,
			RFD_S_FINISH),
			Set.of(RFO_FINISH, CHOMPY_FINISH), Map.of(), Map.of(COOKING, 1500, CRAFTING, 1500, RANGED, 1500, WOODCUTTING, 1500)),
		new Definition(RECIPE_FOR_DISASTER_SIR_AMIK_VARZE, List.of(
			RFD_A_INSPECT, RFD_A_COOK, RFD_A_WOM, RFD_A_VANILLA, RFD_A_BRANCH,
			RFD_A_SHRINE, RFD_A_EGG, RFD_A_DRAGON, RFD_A_MILK, RFD_A_CORN,
			RFD_A_POD, RFD_A_MIX_EGG, RFD_A_CINNAMON, RFD_A_FLAMBE, RFD_A_FINISH),
			Set.of(RFO_FINISH, LC_FINISH), Map.of(), Map.of(COOKING, 4000, HITPOINTS, 4000)),
		new Definition(RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR, List.of(
			RFD_M_INSPECT, RFD_M_ATOLL, RFD_M_AMULET_PARTS, RFD_M_ENCHANT, RFD_M_FLAME,
			RFD_M_STRING, RFD_M_TALISMAN, RFD_M_FIRST_DISGUISE, RFD_M_KING, RFD_M_MONKEYS, RFD_M_BANANA_TIP,
			RFD_M_NUTS_TIP, RFD_M_DISGUISES, RFD_M_CRASH, RFD_M_SNAKE, RFD_M_RETURN,
			RFD_M_BANANA, RFD_M_NUTS, RFD_M_PREP, RFD_M_COOK, RFD_M_FINISH),
			Set.of(RFO_FINISH, MM_REWARD), Map.of(), Map.of(COOKING, 10000, AGILITY, 10000)),
		new Definition(RECIPE_FOR_DISASTER_FINALE, List.of(
			RFD_F_PORTAL, RFD_F_AGRITH, RFD_F_FLAMBEED, RFD_F_KARAMEL, RFD_F_DESSOURT,
			RFD_F_MOTHER, RFD_F_FINISH),
			Set.of(RFO_FINISH, RFD_D_FINISH, RFD_G_FINISH, RFD_P_FINISH, RFD_L_FINISH,
				RFD_E_FINISH, RFD_S_FINISH, RFD_A_FINISH, RFD_M_FINISH, DT1_FINISH, HFD_MOTHER), Map.of(), Map.of()),
		new Definition(SKIPPY_AND_THE_MOGRES, List.of(SKIP_SOBER, SKIP_NETTLES, SKIP_WATER, SKIP_BREW, SKIP_TEA, SKIP_MILK, SKIP_CURE, SKIP_FINISH),
			Set.of(), Map.of(), Map.of()),
		new Definition(THE_GOLEM, List.of(GLM_START, GLM_REPAIR, GLM_LETTER, GLM_READ_LETTER, GLM_ENTER, GLM_IMPLEMENT,
			GLM_ELISSA, GLM_NOTES, GLM_READ_NOTES, GLM_CURATOR, GLM_KEY, GLM_CABINET,
			GLM_INSTALL, GLM_EAST_S, GLM_EAST_N, GLM_WEST_S, GLM_WEST_N, GLM_THRONE,
			GLM_REPORT, GLM_MUSHROOM, GLM_INK, GLM_FEATHER, GLM_QUILL, GLM_PROGRAM,
			GLM_HEAD, GLM_FINISH),
			Set.of(), Map.of(), UzerProgress.GOLEM_XP),
		new Definition(SHADOW_OF_THE_STORM, List.of(STORM_START, STORM_REPLACE, STORM_BADDEN, STORM_MUSHROOM, STORM_DYE, STORM_IMPLEMENT,
			STORM_DAVE, STORM_DENATH, STORM_MOULD, STORM_MATTHEW, STORM_SIGIL, STORM_GOLEM,
			STORM_BOOK, STORM_SHOW_BOOK, STORM_FIRST_RITUAL, STORM_GATHER_SIGILS, STORM_DAVE_BACK, STORM_BADDEN_BACK,
			STORM_REEN_BACK, STORM_GOLEM_BACK, STORM_REPROGRAM, STORM_INVITE_GOLEM, STORM_READY, STORM_SUMMON,
			STORM_BOSS, STORM_FINISH),
			Set.of(GLM_FINISH, DEMON_BANISH), Map.of(), Map.of()),
		new Definition(WITCHS_HOUSE, List.of(WH_START, WH_KEY, WH_ENTER, WH_MAGNET, WH_MOUSE, WH_DIARY,
			WH_FOUNTAIN, WH_SHED, WH_EXPERIMENT, WH_BALL, WH_FINISH),
			Set.of(), Map.of(), Map.of(HITPOINTS, 6325)),
		new Definition(DESERT_TREASURE_II, DesertTwoProgress.catalogue(),
			Set.of(DT1_FINISH, NORTH_FINISH, EL_FINISH, TEMPLE_FINISH, GD_FINISH, BIM_FINISH, HFS_FINISH),
			DesertTwoProgress.START_LEVELS, Map.of()),
		new Definition(ENAKHRAS_LAMENT, List.of(EL_START, EL_BASE_STONE, EL_BASE_CARVE, EL_BASE_PLACE, EL_BODY_STONE, EL_BODY_CARVE,
			EL_BODY_PLACE, EL_SHAPE, EL_CHOOSE, EL_GRANITE, EL_HEAD, EL_HANDOVER,
			EL_ENTER, EL_LAZIM, EL_LIMBS, EL_RECOVER_HEAD, EL_SIGIL_M, EL_DOOR_ARM_R,
			EL_SIGIL_Z, EL_DOOR_LEG_L, EL_SIGIL_K, EL_DOOR_ARM_L, EL_SIGIL_R, EL_DOOR_LEG_R,
			EL_CENTRE, EL_MOULD, EL_CAMEL, EL_FOOD, EL_FIRE, EL_AIR,
			EL_LOG, EL_OAK, EL_WILLOW, EL_MAPLE, EL_CANDLE, EL_COAL,
			EL_BARRIER, EL_BONEGUARD, EL_BONES, EL_PROTECT, EL_RUBBLE, EL_REPAIR,
			EL_TRIM, EL_FINISH),
			Set.of(), Map.of(), EnakhraProgress.REWARD),
		new Definition(THE_GARDEN_OF_DEATH, List.of(GD_START, GD_JOURNAL, GD_SECATEURS, GD_FIRST_IN, GD_FIRST_TABLET, GD_FIRST_TRANSLATE,
			GD_MOLCH_BOAT, GD_MOLCH_IN, GD_VINES_SEARCH, GD_VINES_CUT, GD_MOLCH_TABLET, GD_MOLCH_TRANSLATE,
			GD_MOLCH_OUT, GD_SHRINE_IN, GD_SHRINE_TABLET, GD_SHRINE_TRANSLATE, GD_MORRA_IN, GD_MORRA_TABLET,
			GD_MORRA_TRANSLATE, GD_NOTE, GD_FINISH),
			Set.of(), Map.of(FARMING, 20), Map.of(FARMING, 10000)),
		new Definition(HIS_FAITHFUL_SERVANTS, List.of(HFS_START, HFS_DHAROK, HFS_AHRIM, HFS_KARIL, HFS_GUTHAN, HFS_TORAG,
			HFS_VERAC, HFS_EXIT_EARLY, HFS_TUNNEL, HFS_LAST, HFS_LOOT, HFS_EXIT,
			HFS_FINISH, HFS_LAMP, HFS_MAP),
			Set.of(PIP_BLESS), Map.of(), Map.of()),
		new Definition(SECRETS_OF_THE_NORTH, List.of(NORTH_START, NORTH_UPSTAIRS, NORTH_BODY, NORTH_WINDOW, NORTH_WALL, NORTH_CHEST,
			NORTH_REPORT, NORTH_BAR, NORTH_BARRELS, NORTH_BOULDER_ONE, NORTH_BUSH_ONE, NORTH_STUMP,
			NORTH_BOULDER_TWO, NORTH_BUSH_TWO, NORTH_EVELOT, NORTH_EVELOT_REPORT, NORTH_VALVE_WEST, NORTH_VALVE_BRIDGE,
			NORTH_VALVE_EAST, NORTH_VALVE_ZOO, NORTH_VALVE_MONASTERY, NORTH_RAFT, NORTH_CULTIST, NORTH_HAZEEL,
			NORTH_GUARD, NORTH_CLAUS, NORTH_SHELVES, NORTH_LOCK, NORTH_READ, NORTH_RAFT_RETURN,
			NORTH_SCROLL, NORTH_BIG_FISH, NORTH_SNOWFLAKE, NORTH_QUESTIONS, NORTH_DESCEND, NORTH_PRISON,
			NORTH_ASSASSIN, NORTH_KHAZARD, NORTH_VAULT_HAZEEL, NORTH_HANDLE, NORTH_CENTRE, NORTH_ICY_CHEST,
			NORTH_TINDERBOX, NORTH_BRAZIERS, NORTH_WEST_CHEST, NORTH_NORTH_GATE, NORTH_LEVER, NORTH_PULL,
			NORTH_PILLAR, NORTH_JEWEL, NORTH_KEY, NORTH_KEY_REPLACE, NORTH_SOUTH, NORTH_CREVICE,
			NORTH_CREATURE, NORTH_JHALLAN, NORTH_TELEPORT, NORTH_FINISH),
			Set.of(WEISS_FINISH, DEV_FINISH, HC_CERIL_FINISH, GSH_BOUNCER), Map.of(AGILITY, 69, THIEVING, 64, HUNTER, 56),
			Map.of(AGILITY, 60000, THIEVING, 50000, HUNTER, 40000)),
		new Definition(MAKING_FRIENDS_WITH_MY_ARM, List.of(WEISS_START, WEISS_MY_ARM, WEISS_LARRY, WEISS_LARRY_READY, WEISS_SAIL, WEISS_MINE_ATTEMPT,
			WEISS_WRECK, WEISS_CLIMB, WEISS_LEDGE, WEISS_BOULDER, WEISS_SNEAK, WEISS_STONES,
			WEISS_CLEAR, WEISS_MOTHER, WEISS_PLAN, WEISS_WISE, WEISS_BUILD_COFFIN, WEISS_POTION,
			WEISS_WISE_POTION, WEISS_COFFIN, WEISS_CAVE_RETURN, WEISS_DELIVERY, WEISS_PRISON_PLAN, WEISS_PRISON,
			WEISS_MUSHROOM, WEISS_SNOWFLAKE, WEISS_DONT_KNOW, WEISS_FILL, WEISS_EXTINGUISH, WEISS_FIGHT_MOTHER,
			WEISS_AFTER_MY_ARM, WEISS_AFTER_WISE, WEISS_AFTER_SNOW, WEISS_DUNG, WEISS_DUNG_HAND, WEISS_NOTES,
			WEISS_FINISH),
			Set.of(ARM_FINISH, SWAN_FINISH, COLD_FINISH, ROMEO_FINISH), Map.of(),
			Map.of(CONSTRUCTION, 10000, FIREMAKING, 40000, MINING, 50000, AGILITY, 50000)),
		new Definition(COLD_WAR, List.of(COLD_START, COLD_TELEPORT, COLD_BUILD, COLD_CAMOUFLAGE, COLD_WATCH, COLD_REPORT_HIDE,
			COLD_DOCK, COLD_CLOCKWORK, COLD_SUIT, COLD_SHOW_SUIT, COLD_RUINS, COLD_ZOO,
			COLD_ZOO_EXIT, COLD_SHEEP, COLD_ZOO_TRAVEL, COLD_PHRASE, COLD_TELL_SHEEP, COLD_FRED,
			COLD_COWBELL, COLD_OUTPOST, COLD_LARRY_ICE, COLD_KGP, COLD_NOODLE, COLD_TRADE,
			COLD_PAPERS, COLD_DEBRIEF, COLD_COURSE, COLD_ARMY, COLD_BARDS, COLD_BONGOS,
			COLD_INSTRUMENTS, COLD_CONTROLS, COLD_WAR_ROOM, COLD_ICELORDS, COLD_ESCAPE, COLD_FINISH),
			Set.of(), Map.of(), Map.of(CRAFTING, 2000, AGILITY, 5000, CONSTRUCTION, 1500)),
		new Definition(SWAN_SONG, List.of(SWAN_START, SWAN_RUNES, SWAN_MEET, SWAN_AMBUSH, SWAN_HERMAN, SWAN_FRANKLIN,
			SWAN_FIREBOX, SWAN_PRESS, SWAN_WALL, SWAN_WALL_REPORT, SWAN_ARNOLD, SWAN_FISH,
			SWAN_COOK, SWAN_FEED, SWAN_TASKS, SWAN_FRUMSCONE, SWAN_MORTIFER, SWAN_APRON,
			SWAN_CRAFTER, SWAN_POTTERY, SWAN_SEAL, SWAN_SEEDS, SWAN_REPLACE_SEEDS, SWAN_ARMY,
			SWAN_READY, SWAN_QUEEN, SWAN_FINISH),
			Set.of(FAVOUR_LAMPS, GOT_FINISH), Map.of(), Map.of(MAGIC, 15000, PRAYER, 10000, FISHING, 50000)),
		new Definition(MY_ARMS_BIG_ADVENTURE, List.of(ARM_MACHETE, ARM_FAVOUR, ARM_BOOTS, ARM_START, ARM_MYARM, ARM_LUMP,
			ARM_LUMP_HAND, ARM_ROOF, ARM_MANUAL_REPLACE, ARM_MANUAL, ARM_BOOK_REPORT, ARM_SAUCE,
			ARM_DUNG_DESERT, ARM_DUNG_CAMEL, ARM_DUNG_PATCH, ARM_COMPOST_PATCH, ARM_TRIP, ARM_BARNABY,
			ARM_BRIMHAVEN, ARM_TAI, ARM_TUBERS, ARM_TUBERS_REPLACE, ARM_RETURN, ARM_ROC_PREP,
			ARM_RAKE, ARM_PLANT, ARM_DIBBER, ARM_CARE, ARM_BABY, ARM_GIANT,
			ARM_SPADE, ARM_HARVEST, ARM_BURNT, ARM_FINISH),
			Set.of(EAD_FINISH, FEUD_FINISH, JUNGLE_FINISH), Map.of(), Map.of(FARMING, 5000, HERBLORE, 10000)),
		new Definition(TROLL_ROMANCE, List.of(ROMANCE_START, ROMANCE_AGA, ROMANCE_TENZING, ROMANCE_SLED, ROMANCE_WAX, ROMANCE_FLOWER,
			ROMANCE_UG, ROMANCE_ARRG, ROMANCE_FINISH),
			Set.of(TS_FINISH), Map.of(AGILITY, 28), Map.of(AGILITY, 8000, STRENGTH, 4000),
			0, 5, 10, 15, 22, 25, 30, 35, 40),
		new Definition(GOBLIN_DIPLOMACY, List.of(GOBLIN_DYES, GOBLIN_ORANGE, GOBLIN_BLUE, GOBLIN_FINISH),
			Set.of(), Map.of(), Map.of(CRAFTING, 200), 0, 0, 4, 5),
		new Definition(ERNEST_THE_CHICKEN, List.of(ERNEST_START, ERNEST_GAUGE, ERNEST_TUBE, ERNEST_OIL, ERNEST_FINISH),
			Set.of(), Map.of(), Map.of(), 0, 1, 1, 1, 2),
		new Definition(DORICS_QUEST, List.of(DORIC_DELIVER),
			Set.of(), Map.of(), Map.of(MINING, 1300), 0),
		new Definition(IMP_CATCHER, List.of(MIZGOG_BEADS, MIZGOG_FINISH), Set.of(), Map.of(), Map.of(MAGIC, 875)),
		new Definition(PIRATES_TREASURE, List.of(
			PTR_START, PTR_SYNC, PTR_SAIL, PTR_BUY, PTR_JOB,
			PTR_STASH, PTR_BANANAS, PTR_FILL, PTR_REPORT, PTR_RETURN,
			PTR_APRON, PTR_SHOP, PTR_DELIVER, PTR_CHEST, PTR_READ,
			PTR_FINISH),
			Set.of(), Map.of(), Map.of(COOKING, 800)),
		new Definition(THE_KNIGHTS_SWORD, List.of(KNIGHT_SQUIRE, KNIGHT_RELDO, KNIGHT_PIE, KNIGHT_ASK, KNIGHT_PORTRAIT_TIP,
			KNIGHT_PORTRAIT, KNIGHT_SHOW, KNIGHT_ORE, KNIGHT_FORGE, KNIGHT_FINISH), Set.of(), Map.of(), Map.of(SMITHING, 12725)),
		new Definition(WITCHS_POTION, List.of(HETTY_START, HETTY_TAIL, HETTY_HAND_IN, HETTY_FINISH),
			Set.of(), Map.of(), Map.of(MAGIC, 325)),
		new Definition(ZOGRE_FLESH_EATERS, List.of(
			ZOG_START, ZOG_GUARD, ZOG_ENTER, ZOG_SKELETON, ZOG_BACKPACK, ZOG_PAGE,
			ZOG_PRISM, ZOG_WIZARD, ZOG_SITHIK, ZOG_HAM, ZOG_NECRO,
			ZOG_DRAW, ZOG_MUG, ZOG_SIGN, ZOG_PROOF, ZOG_TEA,
			ZOG_TRANSFORM, ZOG_ANSWERS, ZOG_KEY, ZOG_GATE, ZOG_FIGHT,
			ZOG_RELIC, ZOG_FINISH),
			Set.of(CHOMPY_FINISH, JUNGLE_FINISH), Map.of(RANGED, 30), Map.of(FLETCHING, 2000, RANGED, 2000, HERBLORE, 2000)),
		new Definition(RUM_DEAL, List.of(
			RUM_START, RUM_SEED, RUM_RAKE, RUM_PLANT, RUM_WAIT,
			RUM_HARVEST, RUM_PLANT_REPORT, RUM_ADD_PLANT, RUM_WATER_REPORT, RUM_WATER,
			RUM_ADD_WATER, RUM_SLUG_REPORT, RUM_FISH, RUM_SWABS, RUM_ADD_SLUGS,
			RUM_LEVER, RUM_SPIRIT_REPORT, RUM_BLESS, RUM_CONTROL, RUM_SPIRIT,
			RUM_SPIDER_REPORT, RUM_SPIDER, RUM_ADD_SPIDER, RUM_BREW_REPORT, RUM_TAP,
			RUM_DONNIE, RUM_FINISH),
			Set.of(ZOG_FINISH, PIP_REWARD, PIP_BLESS), Map.of(SLAYER, 42), Map.of(FISHING, 7000, PRAYER, 7000, FARMING, 7000)),
		new Definition(CABIN_FEVER, List.of(
			CFV_START, CFV_SAIL, CFV_SABOTAGE_KIT, CFV_SWING_OUT, CFV_ATTACH,
			CFV_LIGHT, CFV_SWING_BACK, CFV_SABOTAGE_REPORT, CFV_REPAIR_KIT, CFV_PLANK_ONE,
			CFV_SEAL_ONE, CFV_PLANK_TWO, CFV_SEAL_TWO, CFV_PLANK_THREE, CFV_SEAL_THREE,
			CFV_REPAIR_REPORT, CFV_LOOT_CROSS, CFV_LOOT, CFV_LOOT_RETURN, CFV_DEPOSIT,
			CFV_LOOT_REPORT, CFV_BARREL, CFV_RESTORE, CFV_GUN_REPORT, CFV_CANISTER_KIT,
			CFV_RESET, CFV_CLEAN, CFV_CANISTER, CFV_BALL_REPORT, CFV_BALL_KIT,
			CFV_FINISH),
			Set.of(PTR_FINISH, RUM_FINISH), Map.of(SMITHING, 50, RANGED, 40), Map.of(SMITHING, 7000, CRAFTING, 7000, AGILITY, 7000)),
		new Definition(THE_GREAT_BRAIN_ROBBERY, List.of(
			BRA_PASSAGE, BRA_START, BRA_TUNNEL, BRA_STAIRS, BRA_SPY,
			BRA_REPORT, BRA_BOOK, BRA_READ, BRA_BOOK_RETURN, BRA_PRAY,
			BRA_CURE_REPORT, BRA_DOCTOR, BRA_RUFUS, BRA_CATS, BRA_WALLS,
			BRA_BOTTOM, BRA_FILL, BRA_WHISTLE, BRA_SHIP, BRA_DOCTOR_RETURN,
			BRA_TOOLS_LIST, BRA_SHIP_SUPPLIES, BRA_PLACE_KEG, BRA_PLACE_FUSE, BRA_OPEN_DOOR,
			BRA_SOREBONES, BRA_TOOLS_HAND_IN, BRA_MONKS_REPORT, BRA_MIGOR, BRA_BOSS,
			BRA_FINISH),
			Set.of(CFV_FINISH, FEN_FINISH, RFD_P_FINISH), Map.of(), Map.of(PRAYER, 6000, CRAFTING, 3000, CONSTRUCTION, 2000)),
		new Definition(A_SOULS_BANE, List.of(
			SOUL_START, SOUL_ROPE, SOUL_ENTER, SOUL_ANGER, SOUL_FEAR,
			SOUL_CONFUSION, SOUL_HOPELESS, SOUL_TOLNA, SOUL_RESCUE, SOUL_FINISH),
			Set.of(), Map.of(), Map.of(DEFENCE, 500, HITPOINTS, 500)),
		new Definition(TOWER_OF_LIFE, List.of(
			TOL_START, TOL_FOREMAN, TOL_HAT, TOL_SHIRT, TOL_TROUSERS,
			TOL_BOOTS, TOL_DISGUISE, TOL_ENTER, TOL_PRESSURE_PARTS, TOL_PRESSURE_BUILD,
			TOL_PRESSURE_FIX, TOL_PIPE_PARTS, TOL_PIPE_BUILD, TOL_PIPE_FIX, TOL_CAGE_PARTS,
			TOL_CAGE_BUILD, TOL_CAGE_FIX, TOL_REPORT, TOL_FOLLOW, TOL_CONFRONT,
			TOL_HOMUNCULUS, TOL_SCARE, TOL_FINISH),
			Set.of(), Map.of(CONSTRUCTION, 10), Map.of(CONSTRUCTION, 1000, CRAFTING, 500, THIEVING, 500)),
		new Definition(RAG_AND_BONE_MAN_I, RagBoneProgress.definitionStops(false),
			Set.of(), Map.of(), Map.of(COOKING, 500, PRAYER, 500)),
		new Definition(RAG_AND_BONE_MAN_II, RagBoneProgress.definitionStops(true),
			Set.of(RAG1_FINISH), Map.of(), Map.of(PRAYER, 5000)),
		new Definition(RAG_AND_BONE_MAN_III, List.of(
			RAG3_START, RAG3_COW, RAG3_CHICKEN, RAG3_RETURN, RAG3_ILLUSION, RAG3_DEATH, RAG3_ROMEO,
			RAG3_TUTORIAL, RAG3_CAMDOZAAL, RAG3_WIZARDS, RAG3_TOLNA, RAG3_PIT, RAG3_REENTER,
			RAG3_CREATURE, RAG3_STONE1, RAG3_DESK, RAG3_BANSHEE, RAG3_STONE2, RAG3_LOCK,
			RAG3_STONE3, RAG3_STONE4, RAG3_DESCEND, RAG3_BOSS, RAG3_FINISH),
			Set.of(RAG2_FINISH, DS_FINISH, BRA_FINISH, DOV_FINISH, TOL_FINISH, SOUL_FINISH),
			Map.of(SLAYER, 58), Map.of()),
		new Definition(THRONE_OF_MISCELLANIA, List.of(
			THR_FLOWERS, THR_START, THR_COURT, THR_CAKE, THR_BOW, THR_RING, THR_SIGRID, THR_VARGAS, THR_SIGRID_TERMS,
			THR_ANTHEM, THR_TRANSLATE, THR_TREATY, THR_REPORT, THR_NIB, THR_PEN, THR_PEN_REPORT, THR_MINE, THR_CHOP,
			THR_APPROVAL, THR_FINISH),
			Set.of(HE_FINISH, FR_FINISH), Map.of(), Map.of(WOODCUTTING, 1000, MINING, 1000, FISHING, 1000, FARMING, 1000)),
		new Definition(ROYAL_TROUBLE, List.of(
			ROY_START, ROY_PARTNER, ROY_VARGAS, ROY_GARDENER, ROY_SIGRID, ROY_MATILDA, ROY_REPORT_EAST, ROY_REPORT_WEST,
			ROY_GHRIM, ROY_SAILOR, ROY_SCROLL, ROY_ENTER, ROY_DONAL, ROY_CREVICE, ROY_SCAFFOLD, ROY_FUEL, ROY_LIFT,
			ROY_TUNNEL, ROY_SWING, ROY_FIRE1, ROY_FIRE2, ROY_FIRE3, ROY_FIRE4, ROY_FIRE5, ROY_DIARY, ROY_KIDS, ROY_BOSS,
			ROY_ESCAPE, ROY_RECOVER_BOX, ROY_BOX, ROY_FINISH),
			Set.of(THR_FINISH), Map.of(), Map.of(AGILITY, 5000, SLAYER, 5000, HITPOINTS, 5000)),
		new Definition(MOUNTAIN_DAUGHTER, List.of(
			MD_ENTER, MD_HAMAL, MD_MUD, MD_POLE, MD_TREE, MD_VAULT, MD_BRIDGE, MD_SPIRIT, MD_LEAVE, MD_REQUESTS,
			MD_JOKUL, MD_SVIDI, MD_BRUNDT, MD_ROCK, MD_GUARANTEE, MD_DELIVER, MD_FRUIT, MD_PEEL, MD_SEED, MD_REPORT,
			MD_POOL_BACK, MD_NORTH_EXIT, MD_CAVE, MD_KENDAL, MD_FIGHT, MD_CORPSE, MD_BODY_REPORT, MD_STONES,
			MD_NECKLACE, MD_BURY, MD_FINISH),
			Set.of(), Map.of(), Map.of(ATTACK, 1000, PRAYER, 2000)),
		new Definition(THE_FREMENNIK_ISLES, List.of(
			FI_START, FI_TUNA, FI_ASK_ORE, FI_ORE, FI_JESTER_ORDER, FI_OUTFIT, FI_SLUG_ONE, FI_SPY_ONE, FI_REPORT_ONE,
			FI_MAWNIS, FI_ROPES, FI_SPLIT, FI_LOGS, FI_BRIEF, FI_BRIDGE_W, FI_BRIDGE_E, FI_BRIDGE_REPORT,
			FI_TAX_START, FI_TAX_HRING, FI_TAX_SKULI, FI_TAX_KEEPA, FI_TAX_VANLIGGA, FI_TAX_REPORT, FI_BEARD_RAUM,
			FI_BEARD_HRING, FI_BEARD_SKULI, FI_BEARD_KEEPA, FI_BEARD_FLOSI, FI_BEARD_REPORT, FI_SLUG_TWO, FI_SPY_TWO,
			FI_REPORT_TWO, FI_DECREE, FI_DELIVER_DECREE, FI_RITES, FI_HIDES, FI_ARMOUR, FI_MAKE_SHIELD, FI_SHIELD,
			FI_CAVE, FI_TROLLS, FI_KING, FI_HEAD, FI_HEAD_REPORT, FI_FINISH),
			Set.of(FR_FINISH), Map.of(), Map.of(CONSTRUCTION, 5000, CRAFTING, 5000, WOODCUTTING, 10000)),
		new Definition(THE_FREMENNIK_EXILES, List.of(
			FX_KEGS, FX_START, FX_FREY, FX_YOUNG, FX_LETTER, FX_FANG, FX_GLAND, FX_EVIDENCE, FX_BRUNDT,
			FX_EXILE, FX_SHIELD, FX_BARDUR, FX_SEAL, FX_GLASS, FX_ALTAR, FX_ORE, FX_BAR, FX_SIGIL, FX_BLESS,
			FX_GEYSER, FX_PEER, FX_SOAK, FX_FISH, FX_COMBINE, FX_REPORT, FX_RASOLO, FX_TOAST, FX_LONGHALL,
			FX_DEFEND, FX_SAIL, FX_ISLE, FX_PUZZLE, FX_ENTER, FX_TYPHOR, FX_JORM, FX_FINALE, FX_FINISH),
			Set.of(FI_FINISH, LD_FINISH, MD_FINISH, HE_FINISH),
			Map.of(CRAFTING, 65, SLAYER, 60, SMITHING, 60, FISHING, 60, RUNECRAFT, 55),
			Map.of(SLAYER, 50000, CRAFTING, 50000, RUNECRAFT, 30000)),
		new Definition(OLAFS_QUEST, List.of(OL_START, OL_LOG, OL_CARVE, OL_REPLACE, OL_INGRID, OL_VOLF, OL_REPORT,
			OL_FIRE, OL_MAP, OL_ENTER, OL_KEY, OL_WALL, OL_COAST_KEY, OL_SUPPLIES, OL_REPAIR_W, OL_REPAIR_E,
			OL_GATE, OL_BOSS, OL_FINISH), Set.of(FR_FINISH), Map.of(), Map.of(DEFENCE, 12000)),
		new Definition(WATCHTOWER, List.of(
			WT_START, WT_NAILS, WT_CLUE, WT_OG, WT_GREW, WT_TOBAN_ENTER, WT_TOOTH, WT_BONES,
			WT_GOLD, WT_GREW_RETURN, WT_OG_RETURN, WT_RELIC, WT_GATE, WT_CAKE, WT_BRIDGE, WT_MAP,
			WT_CAVES, WT_MAD, WT_NIGHTSHADE, WT_SCOUT, WT_REPORT, WT_MIX, WT_ENCHANT, WT_REENTER,
			WT_SHAMANS, WT_MINE, WT_YELLOW, WT_MAGENTA, WT_CYAN, WT_CRYSTALS, WT_PILLARS, WT_FINISH,
			WT_SCROLL),
			Set.of(), Map.of(), Map.of(MAGIC, 15250)),
		new Definition(ENLIGHTENED_JOURNEY, List.of(
			EJ_START, EJ_STRUCTURE, EJ_CANDLE, EJ_PROTOTYPE, EJ_POTATO, EJ_AFTER, EJ_SAND,
			EJ_MATERIALS, EJ_BUY_BRANCHES, EJ_SAPLING, EJ_CHECK_TREE, EJ_CLEAR_TREE, EJ_PLANT, EJ_WAIT_TREE,
			EJ_CURE_TREE, EJ_CHECK_HEALTH, EJ_WAIT_BRANCHES, EJ_PRUNE, EJ_BASKET, EJ_LAUNCH, EJ_FLIGHT,
			EJ_FINISH, EJ_GRAND_TREE),
			Set.of(), Map.of(), Map.of(FIREMAKING, 4000, FARMING, 3000, CRAFTING, 2000, WOODCUTTING, 1500)),
		new Definition(FALLEN_FROM_GRACE, List.of(
			FFG_VOYAGE, FFG_FFION, FFG_START, FFG_MURIEL, FFG_TOOLS, FFG_MONOLITH, FFG_MINE,
			FFG_CORE, FFG_HAT, FFG_CORMAC, FFG_CAVERN, FFG_MORTIMER, FFG_TROLLS, FFG_TROLL_REPORT,
			FFG_GOLEM, FFG_REPAIR, FFG_CHEST, FFG_EXTRACT, FFG_STAIRS, FFG_ANGEL, FFG_BODY, FFG_LETTER,
			FFG_FINISH),
			Set.of(PAND_FINISH), Map.of(Skill.SAILING, 62, CRAFTING, 60, RUNECRAFT, 47, MINING, 53),
			Map.of(CRAFTING, 10000, Skill.SAILING, 12500, MINING, 5000, RUNECRAFT, 5000)),
		new Definition(GRIM_TALES, List.of(
			GRIM_START, GRIM_GRIFFIN, GRIM_FEATHER, GRIM_FEATHER_REPORT, GRIM_WALL, GRIM_PIPE, GRIM_BEARD,
			GRIM_RUPERT, GRIM_MIAZRQA, GRIM_BASEMENT, GRIM_PIANO, GRIM_SEARCH, GRIM_ROOT, GRIM_BREW, GRIM_SHRINK,
			GRIM_MOUSE, GRIM_PENDANT, GRIM_HELMET, GRIM_HELMET_REPORT, GRIM_BEANS, GRIM_PLANT, GRIM_WATER,
			GRIM_CLOUD, GRIM_GLOD, GRIM_GOBLIN, GRIM_GOLD_REPORT, GRIM_SHRINK_BEAN, GRIM_CHOP, GRIM_FINISH),
			Set.of(WH_FINISH), Map.of(), Map.of(FARMING, 10000, HERBLORE, 15000, HITPOINTS, 5000,
				WOODCUTTING, 60000, AGILITY, 25000, THIEVING, 25000)),
		new Definition(TAI_BWO_WANNAI_TRIO, List.of(
			TRIO_START, TRIO_JOURNAL, TRIO_BAIT, TRIO_LUBUFU, TRIO_TIADECHE, TRIO_FISH, TRIO_POISON,
			TRIO_SPEAR, TRIO_TAMAYU, TRIO_POTION, TRIO_GIVE_SPEAR, TRIO_HUNT, TRIO_MONKEY, TRIO_SKIN,
			TRIO_SANDWICH, TRIO_JOGRE, TRIO_BURN, TRIO_FURNACE, TRIO_MARINATE, TRIO_RUM, TRIO_BANANA,
			TRIO_TINSAY, TRIO_MANUAL, TRIO_MANUAL_REPORT, TRIO_FINISH),
			Set.of(JUNGLE_FINISH), Map.of(), Map.of()),
		new Definition(GETTING_AHEAD, List.of(
			GA_START, GA_MARY, GA_FLOUR, GA_TRACK, GA_ENTER, GA_FIGHT, GA_EXIT,
			GA_CLAY, GA_PLANKS, GA_REPORT, GA_MARY_PLAN, GA_SOFTEN, GA_SHAPE, GA_SHOW_CLAY,
			GA_FUR, GA_SHOW_FUR, GA_DYE, GA_SHOW_DYE, GA_MOUNT, GA_FINISH),
			Set.of(), Map.of(CRAFTING, 30, CONSTRUCTION, 26), Map.of(CRAFTING, 4000, CONSTRUCTION, 3200)),
		new Definition(MUDFOOTS_BIG_ADVENTURE, List.of(
			MBA_START, MBA_MUDFOOT, MBA_CONFRONT, MBA_HARLAN, MBA_RANGER, MBA_RANGER_REPORT, MBA_WINDMILL,
			MBA_MAGE, MBA_MAGE_REPORT, MBA_HIDEOUT, MBA_WARRIOR, MBA_WARRIOR_REPORT, MBA_GRAVEYARD, MBA_FINISH),
			Set.of(), Map.of(), Map.of()),
		new Definition(THE_WRITINGS_ON_THE_WALL, List.of(
			WOTW_START, WOTW_HUDSON, WOTW_BODY, WOTW_BUTCHER, WOTW_HUGOR, WOTW_BETTY_CLUES, WOTW_LANDS_REPORT,
			WOTW_LANDS_BETTY, WOTW_UNCLE_HOUSE, WOTW_WINDOW, WOTW_BASEMENT, WOTW_BASEMENT_CLUES, WOTW_CERTIFICATE, WOTW_COMPOST,
			WOTW_FARMER, WOTW_MONK, WOTW_HOS_REPORT, WOTW_PISC_TRAVEL, WOTW_PISC_HUDSON, WOTW_CELL, WOTW_PLANK,
			WOTW_ESCAPE, WOTW_PISC_BODY, WOTW_PISC_DRAWERS, WOTW_PISC_UPPER, WOTW_PISC_REPORT, WOTW_EXIT_CELL, WOTW_SHAY_TENT,
			WOTW_SHAY_BODY, WOTW_KYLE, WOTW_SHAY_HUDSON, WOTW_ISLAND, WOTW_HIDEOUT, WOTW_FINISH),
			Set.of(), Map.of(AGILITY, 22, THIEVING, 20), Map.of(AGILITY, 2500, THIEVING, 2500)),
		new Definition(A_NEW_LEAF, List.of(
			LEAF_PICK, LEAF_EAT, LEAF_START, LEAF_STEW, LEAF_CONTRACT, LEAF_CONTRACT_WORK, LEAF_CONTRACT_TURN,
			LEAF_GROW, LEAF_COOK, LEAF_RECIPIENTS, LEAF_FILL, LEAF_JANE, LEAF_SERGEANT, LEAF_MARY,
			LEAF_KONAR, LEAF_STEW_REPORT, LEAF_POTION_ASK, LEAF_CABBAGE, LEAF_BOOK_ASK, LEAF_BOOK, LEAF_WATER,
			LEAF_BLESS, LEAF_MIX, LEAF_POTION, LEAF_SPIES, LEAF_REPLACE_SPIES, LEAF_FALADOR, LEAF_HOSIDIUS,
			LEAF_GNOME, LEAF_PHASMATYS, LEAF_AL_KHARID, LEAF_SPIES_REPORT, LEAF_ENTER, LEAF_FIGHT, LEAF_FINISH),
			Set.of(PIP_REWARD, PIP_BLESS), Map.of(FARMING, 45, COOKING, 35, HERBLORE, 32), Map.of(FARMING, 10000, COOKING, 2000, HERBLORE, 2000)),
		new Definition(ETHICALLY_ACQUIRED_ANTIQUITIES, List.of(
			ANTI_START, ANTI_CURATOR, ANTI_TOOLS, ANTI_DISPLAY, ANTI_CITIZEN, ANTI_ACADEMIC, ANTI_TOURIST,
			ANTI_REGULUS, ANTI_SAIL, ANTI_REPAIR, ANTI_RETURN_SAIL, ANTI_STAN, ANTI_BETTY, ANTI_NOTES,
			ANTI_HAIG, ANTI_KEY, ANTI_CRATE, ANTI_CONFRONT, ANTI_SHAME, ANTI_SCENE_START, ANTI_SCENE,
			ANTI_FINISH),
			Set.of(SUN_FINISH, ARRAV_FINISH), Map.of(THIEVING, 25), Map.of(THIEVING, 6000)),
		new Definition(THE_IDES_OF_MILK, List.of(
			MILK_START, MILK_GILLIE, MILK_SETH, MILK_BOOK, MILK_CASSIUS_BOOK, MILK_SAMPLE_ONE, MILK_SAMPLE_REPORT,
			MILK_REPLACE, MILK_DUKE, MILK_GILLIE_REPORT, MILK_SAMPLE_TWO, MILK_GILLIE_FIGHT, MILK_ENTER, MILK_FIGHT,
			MILK_VICTORY, MILK_FINISH),
			Set.of(), Map.of(), Map.of()),
		new Definition(OBSERVATORY_QUEST, List.of(
			OBS_START, OBS_PLANKS, OBS_BRONZE, OBS_GLASS, OBS_DESCEND, OBS_KEY, OBS_GUARD,
			OBS_GATE, OBS_MOULD, OBS_SURFACE, OBS_MOULD_REPORT, OBS_MAKE_LENS, OBS_LENS_REPORT, OBS_DESCEND_TOWER,
			OBS_ASCEND_TOWER, OBS_REPAIR_SCENE, OBS_VIEW, OBS_FINISH),
			Set.of(), Map.of(), Map.of(CRAFTING, 2250)),
		new Definition(SCORPION_CATCHER, List.of(
			SCR_START, SCR_CAGE, SCR_SEER, SCR_KEY_SHOP, SCR_DUNGEON, SCR_JAILER, SCR_VELRAK,
			SCR_DUSTY_GATE, SCR_PIPE, SCR_SPIKES, SCR_WALL, SCR_TAVERLEY, SCR_MONASTERY, SCR_OUTPOST,
			SCR_FINISH),
			Set.of(BC_FINISH), Map.of(), Map.of(STRENGTH, 6625)),
		new Definition(RATCATCHERS, List.of(
			RAT_CAT, RAT_AMULET, RAT_START, RAT_SEWER, RAT_PHING, RAT_SEWER_CATCH, RAT_PHING_REPORT,
			RAT_JIMMY, RAT_DIRECTIONS, RAT_TRELLIS, RAT_UPSTAIRS, RAT_DOWNSTAIRS, RAT_JIMMY_REPORT, RAT_POISON_CELLAR,
			RAT_JACK, RAT_MIX_CHEESE, RAT_BAIT, RAT_JACK_POISON, RAT_APOTHECARY, RAT_CURE, RAT_KING,
			RAT_JACK_KING, RAT_JOE, RAT_WEEDS, RAT_LIGHT, RAT_SMOKE, RAT_JOE_REPORT, RAT_FELKRASH,
			RAT_FACE, RAT_CHARMER, RAT_PLAY, RAT_FINISH),
			Set.of(GC_FINISH, IC_FINISH), Map.of(), Map.of(THIEVING, 4500)),
		new Definition(MISTHALIN_MYSTERY, List.of(
			MYS_START, MYS_BOARD, MYS_BUCKET, MYS_BARREL_SCENE, MYS_DRAIN, MYS_MANOR_KEY, MYS_ENTRY,
			MYS_KNIFE, MYS_TOPAZ, MYS_NOTE_LIBRARY, MYS_READ_LIBRARY, MYS_PAINTING, MYS_RUBY_KEY, MYS_RUBY_DOOR,
			MYS_TINDERBOX, MYS_CANDLES, MYS_FUSE, MYS_EXPLOSION, MYS_TREE, MYS_NOTE_GARDEN, MYS_READ_GARDEN,
			MYS_PIANO, MYS_EMERALD_KEY, MYS_EMERALD_DOOR, MYS_DIAMOND_DOOR, MYS_NOTE_KITCHEN, MYS_READ_KITCHEN, MYS_FIREPLACE,
			MYS_GEMS, MYS_SAPPHIRE_KEY, MYS_SAPPHIRE_DOOR, MYS_MIRROR, MYS_REVEAL, MYS_KILLER_KNIFE, MYS_ABIGALE,
			MYS_EXIT_ROOM, MYS_FINISH),
			Set.of(), Map.of(), Map.of(CRAFTING, 600)),
		new Definition(THE_CORSAIR_CURSE, List.of(
			CORS_START, CORS_SAIL, CORS_ITHOI, CORS_ARSEN, CORS_COLIN, CORS_GNOCCI, CORS_RELIC,
			CORS_TESS, CORS_SPADE, CORS_DOLL, CORS_TELESCOPE, CORS_DOLL_REPORT, CORS_RELIC_REPORT, CORS_TELESCOPE_REPORT,
			CORS_THEORIES, CORS_MEAL, CORS_MOTIVE, CORS_CONFESSION, CORS_TINDERBOX, CORS_FIRE, CORS_SCENE,
			CORS_ACCUSATION, CORS_FIGHT, CORS_FINISH),
			Set.of(), Map.of(), Map.of(FIREMAKING, 1200)),
		new Definition(SLEEPING_GIANTS, List.of(
			FDR_HAMMER_PICKUP, FDR_START, FDR_KOVAC, FDR_ENTER, FDR_REPAIR_WHEEL, FDR_REPAIR_GRIND, FDR_REPAIR_HAMMER,
			FDR_REPAIRS_DONE, FDR_COMMISSION, FDR_CRATE, FDR_FILL, FDR_MOULD_TALK, FDR_MOULD, FDR_POUR_TALK,
			FDR_POUR, FDR_WATER, FDR_TAKE, FDR_STORAGE, FDR_RECOVER, FDR_SHAPE_HAMMER, FDR_SHAPE_GRIND,
			FDR_SHAPE_POLISH, FDR_FINISH),
			Set.of(), Map.of(SMITHING, 15), Map.of(SMITHING, 6000)),
		new Definition(DADDYS_HOME, List.of(
			DAD_START, DAD_YARLO, DAD_REMOVE, DAD_REPORT, DAD_LOGS, DAD_MILL, DAD_CARPET,
			DAD_WEST_STOOL, DAD_WEST_TABLE, DAD_CHAIR, DAD_EAST_STOOL, DAD_EAST_TABLE, DAD_BED, DAD_INSPECT,
			DAD_FINISH),
			Set.of(), Map.of(), Map.of(CONSTRUCTION, 400)),
		new Definition(A_RUFF_SITUATION, List.of(
			RUFF_START, RUFF_GERTRUDE, RUFF_GUARD, RUFF_DEN_TRAIL, RUFF_BOX, RUFF_NEWS, RUFF_BEDDING,
			RUFF_SCENT, RUFF_RECOVER_DOG, RUFF_GUILD_TRAIL, RUFF_GUILD_DOG, RUFF_PICKLENOSE, RUFF_SEW, RUFF_TRADE,
			RUFF_PUG, RUFF_LAST_SCENT, RUFF_WALL, RUFF_CHALLENGE, RUFF_OUTLAWS, RUFF_REUNITE, RUFF_PUPPIES,
			RUFF_DEN_GOODBYE, RUFF_FINISH),
			Set.of(), Map.of(CRAFTING, 15), Map.of(CRAFTING, 1000)),
		new Definition(THE_BIRDS_AND_THE_WASPS, List.of(
			BAW_START, BAW_DEALER, BAW_RETURN_BEES, BAW_BEE_SCENE, BAW_WASP_TASK, BAW_EQUIPMENT, BAW_EQUIP,
			BAW_CATCH_WASPS, BAW_WASP_REPORT, BAW_BIRD_TASK, BAW_SNARES, BAW_CATCH_BIRDS, BAW_BIRD_REPORT, BAW_BIRD_SCENE,
			BAW_DARTS, BAW_FINISH),
			Set.of(), Map.of(), Map.of(HUNTER, 1000, FLETCHING, 250)),
		new Definition(HAUNTED_MINE, List.of(
			HMI_ZEALOT, HMI_LIFT_KEY, HMI_SOUTH, HMI_FUNGUS, HMI_CART_LOAD, HMI_CART_SEND, HMI_NORTH,
			HMI_COLLECT, HMI_CHISEL, HMI_VALVE, HMI_LIFT, HMI_DAYTH_STAIRS, HMI_DAYTH, HMI_CRYSTAL_KEY,
			HMI_CRYSTAL_STAIRS, HMI_FINISH),
			Set.of(PIP_REWARD, PIP_BLESS), Map.of(), Map.of(STRENGTH, 22000)),
		new Definition(SHADES_OF_MORTTON, List.of(
			MOR_DIARY, MOR_READ, MOR_BREW, MOR_RAZ_CURE, MOR_RAZ_START, MOR_SHADES, MOR_RAZ_RECURE,
			MOR_RAZ_REPORT, MOR_ULS_CURE, MOR_ULS_REMAINS, MOR_ULS_TEMPLE, MOR_OIL_SUPPLY, MOR_REPAIR, MOR_LIGHT,
			MOR_SANCTITY, MOR_SACRED, MOR_PYRE_LOG, MOR_BURN, MOR_FINISH_CURE, MOR_FINISH),
			Set.of(PIP_REWARD, PIP_BLESS), Map.of(), Map.of(HERBLORE, 2000, CRAFTING, 2000)),
		new Definition(A_SHELL_OF_A_FRIEND, List.of(
			SHF_CROSS, SHF_START, SHF_LEAVES, SHF_LEECH, SHF_FEED, SHF_BRANCHES, SHF_STRIP,
			SHF_HEAL, SHF_NAME, SHF_AXE, SHF_STICKS, SHF_SHELTER, SHF_SHELTER_TALK, SHF_SECOND_LEAVES,
			SHF_RETURN_FOOD, SHF_FINISH),
			Set.of(PIP_REWARD, PIP_BLESS), Map.of(CONSTRUCTION, 15, HERBLORE, 16),
			Map.of(HERBLORE, 2500, CONSTRUCTION, 2500)),
		new Definition(PRYING_TIMES, List.of(
			PT_START_PASSAGE, PT_START, PT_TASK, PT_SARIM, PT_COLLECT, PT_LOAD, PT_CARGO_SAIL,
			PT_UNLOAD, PT_DELIVER, PT_REPORT, PT_TO_THURGO, PT_THURGO, PT_KEY_PASSAGE, PT_KEY,
			PT_TEST_SAIL, PT_TEST, PT_STOUT_BOARD, PT_STOUT, PT_TROLL, PT_RETURN, PT_TEST_REPORT,
			PT_FINISH),
			Set.of(PAND_FINISH, KNIGHT_FINISH), Map.of(Skill.SAILING, 12, SMITHING, 30),
			Map.of(Skill.SAILING, 800, SMITHING, 1000)),
		new Definition(CURRENT_AFFAIRS, List.of(
			CA_CATHERBY, CA_START, CA_COUNCIL, CA_CHARCOAL, CA_FILL, CA_FORM, CA_FORM_REPORT, CA_MAYOR_ASK,
			CA_KIT, CA_CATCH, CA_MAYOR_SHOW, CA_MAYOR_RECOVER, CA_BYLAW, CA_AUDIT, CA_SECOND_FORM,
			CA_SIGN, CA_RETURN_FORM, CA_NEWS, CA_DUCK, CA_BOARD, CA_DUCK_SAIL, CA_RELEASE,
			CA_FOLLOW, CA_DUCK_COLLECT, CA_SAIL_RETURN, CA_FINISH),
			Set.of(PAND_FINISH), Map.of(Skill.SAILING, 22, FISHING, 10), Map.of(Skill.SAILING, 1400, FISHING, 1000)),
		new Definition(CRAB_QUEST, List.of(
			CQ_SAIL, CQ_BOTTLE, CQ_TALK, CQ_SHELL_BATCH, CQ_SHELL_ONE, CQ_SHELL_TWO, CQ_SHELL_THREE,
			CQ_SHELL_FOUR, CQ_SHELL_FIVE, CQ_SHELL_SIX, CQ_SHELL_SEVEN, CQ_SHELLS_HAND, CQ_NET, CQ_FLOTSAM,
			CQ_BOWSTRING, CQ_BARREL, CQ_PLANK, CQ_INSTRUMENT, CQ_SHOW, CQ_PLAY, CQ_SHY,
			CQ_PENGUIN, CQ_BAND_ONE, CQ_BAND_TWO, CQ_BAND_THREE, CQ_BAND_FOUR, CQ_BAND_FIVE, CQ_BAND_SIX,
			CQ_BAND_SEVEN, CQ_BAND_EIGHT, CQ_BAND_NINE, CQ_BAND_TEN, CQ_BAND_ELEVEN, CQ_FINISH),
			Set.of(PAND_FINISH), Map.of(Skill.SAILING, 40, FISHING, 30), Map.of(Skill.SAILING, 10000, FISHING, 3000)),
		new Definition(TROUBLED_TORTUGANS, List.of(
			TT_REMOTE, TT_START, TT_PALM, TT_SEAWEED, TT_BANDAGE, TT_HEAL, TT_FLOOPA,
			TT_CONCH_SAIL, TT_KOREL, TT_RALEY, TT_SHELLS, TT_SCUTES, TT_LOGS, TT_KRILL_STALL,
			TT_KRILL_WALL, TT_STROM_WALL, TT_STROM_CRATES, TT_COCO_STALL, TT_COCO_CRATES, TT_REPAIR_REPORT, TT_MONUMENT,
			TT_PLANT_WEST, TT_ROCKSLIDE, TT_PLANT_NORTH, TT_PLANT_EAST, TT_CLEAR, TT_LAIR, TT_GRYPHON,
			TT_GRYPHON_REPORT, TT_SHIELD, TT_PEARL_SAIL, TT_SHELLBANE, TT_PEARL_REPORT, TT_RETURN, TT_FINISH),
			Set.of(PAND_FINISH), Map.of(Skill.SAILING, 45, SLAYER, 51, HUNTER, 45, CONSTRUCTION, 48, WOODCUTTING, 40, CRAFTING, 34),
			Map.of(Skill.SAILING, 10000, SLAYER, 8000)),
		new Definition(THE_RED_REEF, List.of(
			RR_CONCH, RR_START, RR_FINN, RR_KATT, RR_FLOOPA, RR_ROCK, RR_RECEPTION,
			RR_CASE_ONE, RR_CASE_TWO, RR_CASE_THREE, RR_CASE_FOUR, RR_PAXTON, RR_SHIPS, RR_LIGHT,
			RR_PIRATES, RR_BETHEL, RR_BACK_ROCK, RR_BACK_PAXTON, RR_ZENITH, RR_GEAR, RR_DIVE,
			RR_SPENCER, RR_FIRST_DREDGER, RR_LOBSTER, RR_NORTH_DREDGER, RR_EAST_DREDGER, RR_ZENITH_REPORT, RR_DISEMBARK,
			RR_RETURN, RR_FINISH),
			Set.of(TT_FINISH, PAND_FINISH), Map.of(Skill.SAILING, 52, SMITHING, 48),
			Map.of(Skill.SAILING, 15000, SMITHING, 5000)),
		new Definition(SEA_SLUG, List.of(
			SEA_START, SEA_HOLGART, SEA_PASTE, SEA_SAIL, SEA_LADDER, SEA_KENNITH, SEA_KENT_SAIL, SEA_KENT,
			SEA_KENT_RETURN, SEA_BAILEY, SEA_GLASS, SEA_STICKS, SEA_DRY, SEA_LIGHT, SEA_RESCUE_LADDER, SEA_RESCUE,
			SEA_WALL, SEA_TELL, SEA_CRANE, SEA_RETURN, SEA_FINISH),
			Set.of(), Map.of(), Map.of(FISHING, 7175)),
		new Definition(THE_SLUG_MENACE, List.of(
			SM_START, SM_NIALL, SM_MALEDICT, SM_HOBB, SM_HOLGART, SM_REPORT, SM_RUINS,
			SM_WALL, SM_SCAN, SM_SLUG, SM_JORRAL, SM_TRANSLATION, SM_BOOK, SM_PAGE_ONE,
			SM_PAGE_TWO, SM_FRAGMENTS, SM_PASTE, SM_SAIL, SM_GLUE, SM_REPAIR, SM_SHAPE, SM_RETURN,
			SM_AIR, SM_MIND, SM_WATER, SM_FIRE, SM_EARTH, SM_SEAL, SM_BOSS,
			SM_FINISH),
			Set.of(SEA_FINISH, WANTED_FINISH), Map.of(), Map.of(CRAFTING, 3500, RUNECRAFT, 3500, THIEVING, 3500)),
		new Definition(CLOCK_TOWER, List.of(
			CW_START, CW_JOURNAL, CW_WATER, CW_RED, CW_RED_FIT, CW_BLACK, CW_BLACK_FIT, CW_WHITE,
			CW_WHITE_FIT, CW_BLUE_LADDER, CW_BLUE, CW_BLUE_FIT, CW_FINISH),
			Set.of(), Map.of(), Map.of(FIREMAKING, 1000)),
		new Definition(MONKS_FRIEND, List.of(
			MONK_START, MONK_DEN, MONK_BLANKET, MONK_DEN_EXIT, MONK_BLANKET_HAND, MONK_STORY,
			MONK_CEDRIC, MONK_WATER, MONK_CART, MONK_WOOD, MONK_FINISH),
			Set.of(), Map.of(), Map.of(WOODCUTTING, 2000)),
		new Definition(TRIBAL_TOTEM, List.of(
			TOT_START, TOT_LABEL, TOT_CRATE, TOT_DISPATCH, TOT_SEWER_EXIT, TOT_TELEPORT,
			TOT_DOOR, TOT_STAIRS, TOT_CHEST, TOT_EXIT, TOT_FINISH),
			Set.of(), Map.of(), Map.of(THIEVING, 1775)),
		new Definition(ELEMENTAL_WORKSHOP_I, List.of(
			EW1_BOOK, EW1_READ, EW1_SLASH, EW1_KEY, EW1_SLASHED_BOOK, EW1_ENTER, EW1_WATER_RESET,
			EW1_WATER_EAST, EW1_WATER_WEST, EW1_WHEEL, EW1_NEEDLE, EW1_LEATHER, EW1_BELLOWS, EW1_AIR,
			EW1_BOWL, EW1_LAVA, EW1_FIRE, EW1_ORE, EW1_SMELT, EW1_FINISH),
			Set.of(), Map.of(), Map.of(SMITHING, 5000, CRAFTING, 5000)),
		new Definition(ELEMENTAL_WORKSHOP_II, List.of(
			EW2_BOOK, EW2_READ, EW2_SCROLL, EW2_KEY, EW2_ENTER, EW2_HATCH_KEY, EW2_HATCH,
			EW2_SCHEMATICS, EW2_ORE, EW2_SMELT, EW2_CLAW, EW2_CRANE, EW2_PIPES, EW2_PARTS,
			EW2_TANK_PIPE, EW2_COGS, EW2_LOAD, EW2_HEAT, EW2_PRESS, EW2_QUENCH, EW2_DRY,
			EW2_PRIMED, EW2_EXTRACTOR, EW2_POWER, EW2_MIND_BAR, EW2_FINISH),
			Set.of(EW1_FINISH), Map.of(), Map.of(SMITHING, 7500, CRAFTING, 7500)),
		new Definition(EAGLES_PEAK, List.of(
			EP_START, EP_BOOK, EP_READ, EP_ENTER, EP_CALL, EP_FEATHERS, EP_TAILOR,
			EP_BRONZE_TRAP, EP_WINCHES, EP_BRONZE_TAKE, EP_TRACK, EP_ROCKS_WEST, EP_ROCKS_EAST, EP_OPENING,
			EP_KEBBIT, EP_SILVER_TAKE, EP_GOLD_PUZZLE, EP_GOLD_TAKE, EP_DOOR, EP_RESCUE, EP_TRAIN,
			EP_FERRET, EP_FINISH),
			Set.of(), Map.of(), Map.of(HUNTER, 2500)),
		new Definition(AT_FIRST_LIGHT, List.of(
			AFL_START, AFL_VERITY, AFL_WOLF, AFL_MOUSE, AFL_DISTRACT, AFL_CHECK_BED, AFL_WOLF_REPORT,
			AFL_TRAP, AFL_FOX, AFL_SMOOTH, AFL_STICKY, AFL_TAILS, AFL_MIX, AFL_HEAL,
			AFL_SAMPLE, AFL_ATZA, AFL_HAMMER, AFL_REPAIR, AFL_TRIM, AFL_REPORT, AFL_NEEDLE,
			AFL_DELIVER, AFL_BED, AFL_FINISH),
			Set.of(EP_FINISH, SUN_FINISH), Map.of(HUNTER, 46, HERBLORE, 30, CONSTRUCTION, 27),
			Map.of(HUNTER, 4500, CONSTRUCTION, 800, HERBLORE, 500)),
		new Definition(MONKEY_MADNESS_II, List.of(
			MM2_START, MM2_HANDKERCHIEF, MM2_ANITA, MM2_SEARCH, MM2_LEMON, MM2_HEAT, MM2_GRAPES, MM2_BOOK,
			MM2_TRANSLATE, MM2_KING_NOTE, MM2_ANITA_NOTE, MM2_RETURN_NOTE, MM2_LORI, MM2_AUGUSTE, MM2_ENTRANA_REPORT,
			MM2_GARKOR, MM2_AWOW, MM2_PLAN, MM2_ARCHER, MM2_TRACK, MM2_AGILITY, MM2_TANK,
			MM2_KRUK, MM2_PAW, MM2_GREEGREE, MM2_AWOW_KRUK, MM2_GARKOR_KRUK, MM2_KOB, MM2_KEEF,
			MM2_LEADERS, MM2_SMITH, MM2_FLEET, MM2_PLATFORM, MM2_CHARGES, MM2_GARKOR_LAB, MM2_BARS,
			MM2_LAB, MM2_ONYX, MM2_INCUBATOR, MM2_GARKOR_REPORT, MM2_AWOW_REPORT, MM2_GARKOR_LAST, MM2_NARNODE_SIEGE,
			MM2_NIEVE, MM2_BREACH, MM2_CAVERN, MM2_GLOUGH, MM2_EXIT, MM2_FINISH),
			Set.of(EJ_FINISH, EYES_REPORT, RFD_M_FINISH, TS_FINISH, WT_FINISH),
			Map.of(SLAYER, 69, CRAFTING, 70, HUNTER, 60, AGILITY, 55, THIEVING, 55, FIREMAKING, 60),
			Map.of(SLAYER, 80000, AGILITY, 60000, THIEVING, 50000, HUNTER, 50000)),
		new Definition(SPIRITS_OF_THE_ELID, List.of(
			ELID_START, ELID_BALLAD, ELID_CUPBOARD, ELID_SEW_TOP, ELID_SEW_BOTTOM, ELID_KEY, ELID_SOURCE_RESTOCK,
			ELID_ENTER, ELID_ROBE_DOOR, ELID_WHITE, ELID_WHITE_DOOR, ELID_THIEVE, ELID_GREY, ELID_GREY_DOOR,
			ELID_MINE, ELID_BLACK, ELID_BLACK_DOOR, ELID_SHOOT, ELID_NORTH, ELID_SPIRITS, ELID_SOURCE_OUT,
			ELID_MAYOR, ELID_SHOES, ELID_SOLE, ELID_CREVICE_RESTOCK, ELID_CREVICE, ELID_GENIE, ELID_TRADE,
			ELID_CREVICE_OUT, ELID_FINISH),
			Set.of(), Map.of(), Map.of(PRAYER, 8000, THIEVING, 1000, MAGIC, 1000)),
		new Definition(BENEATH_CURSED_SANDS, List.of(
			BCS_START, BCS_MESSAGE, BCS_READ_MESSAGE, BCS_MAISA, BCS_COMMUNE, BCS_PYRAMID, BCS_GUARD_START,
			BCS_GUARD, BCS_AFTER_GUARD, BCS_CLIFFS, BCS_RUINS_OUT_LIGHT, BCS_TINDERBOX, BCS_SPADE, BCS_RUINS_IN,
			BCS_FURNACE, BCS_COAL, BCS_FIRE, BCS_WELL, BCS_READ_TABLET, BCS_RUINS_OUT_DIG, BCS_DIG,
			BCS_OPEN_CHEST, BCS_RUINS_BACK, BCS_CAST, BCS_PILLAR, BCS_ROTATE, BCS_ENTER, BCS_REENTER,
			BCS_MAGES, BCS_DOWN, BCS_LEVER_S, BCS_LEVER_N, BCS_RIDDLE_DOOR, BCS_RIDDLE, BCS_TOMB_DOOR,
			BCS_SPIRIT, BCS_KEY, BCS_TOMB_BACK, BCS_RIDDLE_BACK, BCS_UP, BCS_UNLOCK_BOSS, BCS_BOSS_DOOR,
			BCS_CHAMPION, BCS_PRIEST_OUTER, BCS_PRIEST_INNER, BCS_SCABARAS, BCS_LEAVE_ARENA, BCS_LEAVE_PASSAGE, BCS_LEAVE_DUNGEON,
			BCS_RUINS_OUT, BCS_NARDAH, BCS_BEEF, BCS_STONES, BCS_LILY, BCS_ZAHUR_LILY, BCS_ZAHUR,
			BCS_CHEMISTRY, BCS_GET_CURE, BCS_DELIVER_CURE, BCS_SOPHANEM, BCS_AKH_START, BCS_AKH, BCS_OSMAN,
			BCS_FINISH, BCS_PARTISAN, BCS_CIRCLET),
			Set.of(CT_FINISH), Map.of(AGILITY, 62, CRAFTING, 55, FIREMAKING, 55), Map.of(AGILITY, 50000)),
		new Definition(CONTACT, List.of(CT_START, CT_JEX, CT_ENTER, CT_LIGHT, CT_IGNITE, CT_MAZE, CT_LADDER,
			CT_PIT, CT_RESUPPLY, CT_NOTES, CT_READ, CT_MAISA, CT_FIRST_CHASM_UP, CT_FIRST_MAZE_UP, CT_FIRST_BANK_UP,
			CT_OSMAN, CT_PLAN, CT_RETURN, CT_BOSS_MAZE, CT_BOSS_LADDER, CT_SCARAB, CT_REPORT, CT_KERIS,
			CT_CHASM_UP, CT_MAZE_UP, CT_BANK_UP, CT_FINISH, CT_REPLACE_LAMP, CT_LAMP),
			Set.of(ALI_FINISH, IC_FINISH), Map.of(), Map.of(THIEVING, 7000)),
		new Definition(PRINCE_ALI_RESCUE, List.of(ALI_START, ALI_OSMAN, ALI_WIG, ALI_YELLOW, ALI_DYE, ALI_PASTE,
			ALI_PRINT, ALI_KEY_LUM, ALI_KEY_EDGE, ALI_REPLACE,
			ALI_LEELA, ALI_JOE, ALI_TIE, ALI_DOOR, ALI_FREE, ALI_FINISH), Set.of(), Map.of(),
			Map.of(SMITHING, 500, CRAFTING, 500)),
		new Definition(THE_GRAVEYARD, List.of(
			GY_START, GY_DIG, GY_KEY, GY_WALL, GY_COAST_KEY, GY_GATE, GY_PARCHMENT, GY_OLAF,
			GY_VOLF, GY_BOARD, GY_SAIL, GY_AXE, GY_PROW, GY_INTRO, GY_CHEST, GY_SHOW,
			GY_SPY, GY_MAST, GY_MINIONS, GY_FIRST_RETURN, GY_BRUNDT, GY_LOG_REPLACE, GY_READ, GY_REPORT_LOG,
			GY_FOSS, GY_EVAC, GY_ENCHANT_LOG, GY_CARVE, GY_ESSENCE, GY_FIRE, GY_ASTRAL, GY_ENCHANT, GY_SHOW_STAKES,
			GY_WARBAND, GY_STAKE_1, GY_STAKE_2, GY_STAKE_3, GY_SHORTCUT, GY_CAVE, GY_STAKE_4, GY_STAKE_5,
			GY_STAKE_6, GY_STAKE_7, GY_BOSS, GY_RETURN, GY_REPORT, GY_BARD, GY_MEMORIAL, GY_VISION,
			GY_FINISH, GY_CLAIM, GY_LAMP),
			Set.of(OL_FINISH, FX_FINISH, PAND_FINISH), Map.of(Skill.SAILING, 65, AGILITY, 65, WOODCUTTING, 56, FLETCHING, 54),
			Map.of(Skill.SAILING, 35000, AGILITY, 35000, RUNECRAFT, 15000, FLETCHING, 10000)),
		new Definition(ROMEO__JULIET, List.of(ROMEO_START, ROMEO_JULIET, ROMEO_LETTER, ROMEO_LAWRENCE, ROMEO_APOTHECARY, ROMEO_POTION, ROMEO_FINISH),
			Set.of(), Map.of(), Map.of(), 0, 10, 20, 30, 40, 50, 60),
		new Definition(THE_RESTLESS_GHOST, List.of(REST_START, REST_AMULET, REST_GHOST, REST_SKULL, REST_FINISH),
			Set.of(), Map.of(), Map.of(PRAYER, 1125),
			0, 1, 2, 3, 4),
		new Definition(PRIEST_IN_PERIL, List.of(PIP_START, PIP_DOOR, PIP_GUARDIAN, PIP_REPORT, PIP_DREZEL, PIP_KEYS,
			PIP_COFFIN, PIP_RELEASE, PIP_MAUSOLEUM, PIP_LOAD_ONE, PIP_LOAD_TWO, PIP_ESSENCE,
			PIP_REWARD, PIP_BLESS),
			Set.of(), Map.of(), Map.of(PRAYER, 1406),
			0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 10, 10, 60, 60),
		new Definition(IN_SEARCH_OF_THE_MYREQUE, List.of(SEARCH_START, SEARCH_CYREG, SEARCH_BOAT, SEARCH_BRIDGE,
			SEARCH_CURPILE, SEARCH_INTRO, SEARCH_CREW, SEARCH_WEAPONS, SEARCH_FIGHT, SEARCH_EXIT, SEARCH_WALL, SEARCH_FINISH),
			Set.of(NATURE_FINISH), Map.of(), Map.of(ATTACK, 600, DEFENCE, 600, STRENGTH, 600, HITPOINTS, 600, CRAFTING, 600),
			0, 5, 20, 25, 52, 55, 65, 67, 71, 85, 90, 97),
		new Definition(VAMPYRE_SLAYER, List.of(VAMP_START, VAMP_GARLIC, VAMP_HARLOW, VAMP_FIGHT),
			Set.of(), Map.of(), Map.of(ATTACK, 4825), 0, 1, 1, 2),
		new Definition(WHILE_GUTHIX_SLEEPS, List.of(WGS_START, WGS_ASSASSINS, WGS_THAERISK, WGS_LAUNDERER, WGS_HUNTER,
			WGS_TRAP, WGS_BROAV, WGS_SHIRT, WGS_TRACK, WGS_BASE,
			WGS_DOOR, WGS_LIBRARY, WGS_STUDY, WGS_NOTES, WGS_WEIGHT,
			WGS_REPORT, WGS_MERCENARIES, WGS_IDRIA, WGS_AKRISAE, WGS_DRAYNOR_LIFT, WGS_SPY,
			WGS_SPY_REPORT, WGS_SEED, WGS_SARIM_LIFT, WGS_BETTY, WGS_LENS, WGS_PLANT,
			WGS_RECRUIT_ORDER, WGS_LUNAR, WGS_CONTACT, WGS_HARVEST, WGS_SERUM,
			WGS_INTERROGATE, WGS_SKETCH, WGS_GHOMMAL, WGS_HARRALLAK, WGS_SLOANE,
			WGS_INFILTRATION, WGS_STANDARD, WGS_FORTRESS, WGS_CHARGE, WGS_CATACOMBS,
			WGS_DISGUISES, WGS_SILIF, WGS_ESCORT, WGS_SUROK, WGS_SUROK_ORB,
			WGS_SILIF_REPORT, WGS_CELL, WGS_TELEORB, WGS_CHAPEL, WGS_CHAPEL_REPORT,
			WGS_LANTERN_SAPPHIRE, WGS_LANTERN_OIL,
			WGS_LANTERN_LIGHT, WGS_MOVARIO, WGS_ABYSS, WGS_SKULL, WGS_DOLMENS,
			WGS_BALANCE, WGS_STONE, WGS_DEMONS, WGS_RETURN, WGS_FINISH),
			Set.of(DOV_FINISH, PATH_HAZELMERE, FA_FINISH, DM_FINISH, SAND_FINISH, WANTED_FINISH, TEMPLE_FINISH,
				TC_FINISH, TOG_FINISH, NATURE_FINISH),
			Map.of(THIEVING, 72, MAGIC, 67, AGILITY, 66, FARMING, 65, HERBLORE, 65, HUNTER, 62),
			Map.of(THIEVING, 80000, FARMING, 75000, HERBLORE, 75000, HUNTER, 50000),
			2, 3, 4, 5, 5, 8, 8, 8, 9, 10, 12, 14, 16, 21, 22,
			23, 25, 26, 30, 31, 31, 35, 36, 36, 36, 38, 39, 40, 41, 41, 42, 44,
			44, 440, 450, 450, 450, 465, 597, 470, 480, 500, 520, 550, 580, 597, 600,
			620, 630, 670, 670, 690, 900, 900, 900, 710, 740, 760, 780,
			840, 880, 890, 900, 10000),
		new Definition(CURSE_OF_THE_EMPTY_LORD, List.of(CURSE_RING, CURSE_AMULET, CURSE_VALDEZ, CURSE_RENNARD_SHIP, CURSE_RENNARD_BANDITS,
			CURSE_RENNARD_DESERT, CURSE_KHARRIM_ALTAR, CURSE_KHARRIM_GRAVEYARD, CURSE_KHARRIM_MAZE, CURSE_SAIL,
			CURSE_LENNISSA_ENTRANA, CURSE_LENNISSA_SARIM, CURSE_LENNISSA_GNOMES, CURSE_RETURN, CURSE_DHALAK_TOWER,
			CURSE_DHALAK_MONASTERY, CURSE_DHALAK_PARTY, CURSE_VIGGORA_CASTLE, CURSE_VIGGORA_SLAYER, CURSE_VIGGORA_DUNGEON, CURSE_RECLAIM),
			Set.of(), Map.of(), Map.of()),
		new Definition(THE_GENERALS_SHADOW, List.of(GSH_START, GSH_SEER, GSH_NOTE, GSH_GNOME, GSH_FALADOR,
			GSH_SHANTAY, GSH_KARAMJA, GSH_REPORT, GSH_LEG, GSH_CAVE, GSH_CRACK, GSH_BOUNCER),
			Set.of(FA_FINISH), Map.of(), Map.of(SLAYER, 2000)),
		new Definition(HAZEEL_CULT, List.of(HC_START, HC_CAVE_INTRO, HC_CHOOSE, HC_EXIT_VALVES, HC_WEST, HC_BRIDGE,
			HC_EAST, HC_ZOO, HC_MONASTERY, HC_CAVE_VISIT, HC_RAFT, HC_RETURN_RAFT,
			HC_CAVE_OUT, HC_POISON, HC_EXIT_POISON, HC_KITCHEN_POISON, HC_RANGE, HC_EXIT_KITCHEN,
			HC_TELL, HC_MARK, HC_ALOMONE, HC_KEY_LADDER, HC_KEY, HC_KEY_EXIT,
			HC_WALL, HC_SCROLL, HC_RETURN_CAVE, HC_RETURN_SCROLL_RAFT, HC_HAZEEL_FINISH, HC_CONFRONT,
			HC_FIGHT, HC_ARMOUR, HC_HAND_ARMOUR, HC_EVIDENCE, HC_POISON_CAVE, HC_CERIL_FINISH),
			Set.of(), Map.of(), Map.of(THIEVING, 1500)),
		new Definition(DEVIOUS_MINDS, List.of(DEV_START, DEV_BLADE, DEV_STRING, DEV_WEAPON, DEV_ORB,
			DEV_POUCH, DEV_GUARDIAN, DEV_REPAIR, DEV_ILLUMINATE, DEV_ABYSS, DEV_RIFT, DEV_EXIT, DEV_ALTAR,
			DEV_LEAVE, DEV_BODY, DEV_SAIL, DEV_PRIEST, DEV_RETURN, DEV_FINISH),
			Set.of(DORIC_DELIVER, WANTED_FINISH, TS_FINISH, ABYSS_RETURN), Map.of(),
			Map.of(FLETCHING, 5000, RUNECRAFT, 5000, SMITHING, 6500),
			10, 10, 20, 30, 30, 30, 30, 30, 40, 40, 40, 40, 50, 50, 60, 60, 70, 70),
		new Definition(DESERT_TREASURE, List.of(DT1_START, DT1_ETCHINGS, DT1_EXPERT, DT1_TRANSLATION, DT1_TAVERN,
			DT1_EBLIS, DT1_MATERIALS, DT1_MIRRORS, DT1_SMOKE_ENTRY, DT1_SMOKE_NE,
			DT1_SMOKE_SE, DT1_SMOKE_NW, DT1_SMOKE_SW, DT1_SMOKE_KEY, DT1_SMOKE_GATE,
			DT1_SMOKE_FIGHT, DT1_SMOKE_RECOVER, DT1_SHADOW_RASOLO, DT1_SHADOW_CROSS, DT1_SHADOW_RING,
			DT1_SHADOW_REPLACE, DT1_SHADOW_ENTER, DT1_SHADOW_FIGHT, DT1_SHADOW_RECOVER, DT1_BLOOD_MALAK,
			DT1_BLOOD_SEWER, DT1_BLOOD_POT, DT1_BLOOD_SAIL, DT1_BLOOD_BLESS, DT1_BLOOD_RETURN,
			DT1_BLOOD_FILL, DT1_BLOOD_GARLIC, DT1_BLOOD_SPICE, DT1_BLOOD_FIGHT, DT1_BLOOD_CLAIM,
			DT1_ICE_BOOTS, DT1_ICE_CHILD, DT1_ICE_ENTRY, DT1_ICE_TROLLS, DT1_ICE_CAVE,
			DT1_ICE_KAMIL, DT1_ICE_LEDGE, DT1_ICE_BRIDGE, DT1_ICE_BLOCKS, DT1_ICE_RECOVER,
			DT1_PLACE_BLOOD, DT1_PLACE_SMOKE, DT1_PLACE_ICE, DT1_PLACE_SHADOW, DT1_PYRAMID,
			DT1_PYRAMID_1, DT1_PYRAMID_2, DT1_PYRAMID_3, DT1_PYRAMID_DOOR, DT1_SMOKE_SPELLBOOK, DT1_FINISH),
			Set.of(DG_FINISH, IKOV_FINISH, TOUR_FINISH, TS_FINISH, PIP_REWARD, PIP_BLESS, FALL_CHALICE),
			Map.of(), Map.of(MAGIC, 20006)),
		new Definition(THE_FEUD, List.of(FEUD_START, FEUD_GEAR, FEUD_LOCAL_GEAR, FEUD_DISGUISE, FEUD_BEER,
			FEUD_MENAPHITE, FEUD_BANDIT, FEUD_CAMELS, FEUD_BANDIT_DEAL, FEUD_MENAPHITE_DEAL,
			FEUD_OPERATOR, FEUD_PICKPOCKET, FEUD_URCHIN, FEUD_BLACKJACK, FEUD_KNOCKOUT,
			FEUD_HEIST, FEUD_HIDE, FEUD_SAFE, FEUD_JEWELS, FEUD_TRAITOR,
			FEUD_BARMAN, FEUD_HAG, FEUD_CHARM, FEUD_SNAKE, FEUD_SNAKE_HANDIN,
			FEUD_SAUCE, FEUD_DUNG, FEUD_DUNG_HANDIN, FEUD_DRINK, FEUD_REPORT,
			FEUD_TOUGH_GUY, FEUD_CHAMPION, FEUD_MAYOR, FEUD_FINISH),
			Set.of(), Map.of(THIEVING, 30), Map.of(THIEVING, 15000)),
		new Definition(THE_TOURIST_TRAP, List.of(TOUR_START, TOUR_CAPTAIN, TOUR_GATE, TOUR_CAST_OFF, TOUR_PRISON_WORK,
			TOUR_RECOVER_KEY, TOUR_CLOTHES, TOUR_MINE, TOUR_SHABIM, TOUR_SIAD,
			TOUR_PLANS, TOUR_REPORT_PLANS, TOUR_SMITH, TOUR_FLETCH, TOUR_PINEAPPLE,
			TOUR_BRIBE_GUARD, TOUR_DEEP, TOUR_BARREL, TOUR_CART_IN, TOUR_FIND_ANA,
			TOUR_SEND_CART, TOUR_CART_BACK, TOUR_FETCH_BARREL, TOUR_SEND_WINCH, TOUR_ASCEND,
			TOUR_WINCH, TOUR_FETCH_SURFACE, TOUR_LOAD_CART, TOUR_DRIVER, TOUR_ESCAPE,
			TOUR_RECOVER_GATE, TOUR_FINISH),
			Set.of(), Map.of(), Map.of()),
		new Definition(FIGHT_ARENA, List.of(FA_START, FA_ARMOUR, FA_GUARD, FA_BREW, FA_BRIBE, FA_KEYS, FA_FREE,
			FA_REENTER, FA_OGRE, FA_SURRENDER, FA_HENGRAD, FA_SCORPION, FA_BOUNCER, FA_EXIT, FA_FINISH),
			Set.of(), Map.of(), Map.of(ATTACK, 12175, THIEVING, 2175), 0, 1, 2, 3, 3, 4, 4, 6, 6, 8, 9, 9, 10, 11, 11),
		new Definition(THE_HAND_IN_THE_SAND, List.of(SAND_START, SAND_CAPTAIN, SAND_FIRST_BELL, SAND_ROTA,
			SAND_DESK, SAND_SAND, SAND_SCROLL, SAND_ORB, SAND_TELEPORT, SAND_BETTY, SAND_RED, SAND_WHITE, SAND_LENS,
			SAND_SET_VIAL, SAND_LIGHT, SAND_FINISH_SERUM, SAND_DISTRACT, SAND_COFFEE, SAND_RECORD, SAND_QUESTIONS,
			SAND_REPORT, SAND_RUNES, SAND_ENTRANA, SAND_MAZION, SAND_RETURN, SAND_FINISH),
			Set.of(), Map.of(THIEVING, 17, CRAFTING, 49), Map.of(THIEVING, 1000, CRAFTING, 9000),
			0, 10, 20, 30, 40, 50, 50, 60, 70, 70, 70, 70, 70, 70, 70, 70, 80, 90, 100, 110, 120, 130, 140, 140, 150, 150),
		new Definition(THE_CURSE_OF_ARRAV, List.of(COA_START, COA_TOMB, COA_NORTH_KEY, COA_SOUTH_KEY, COA_SOUTH_LEVER,
			COA_NORTH_LEVER, COA_GOLEM, COA_BASEMENT, COA_TILES, COA_JAR, COA_MURAL, COA_BERRIES, COA_RING, COA_JAR_REPORT,
			COA_TROLLHEIM, COA_RUBBLE_ONE, COA_RUBBLE_TWO, COA_RUBBLE_THREE, COA_RUBBLE_FOUR, COA_FORT, COA_ARRAV, COA_TAPESTRY,
			COA_PLANS, COA_BASE, COA_BASE_KEY, COA_SEWER, COA_CODE_KEY, COA_STRIPS, COA_DECODER, COA_GRAPPLE, COA_HEART,
			COA_FIGHT, COA_VICTORY, COA_FINISH), Set.of(DOV_FINISH, ROMANCE_FINISH),
			Map.of(MINING, 64, RANGED, 62, THIEVING, 62, AGILITY, 61, STRENGTH, 58, SLAYER, 37),
			Map.of(MINING, 40000, THIEVING, 40000, AGILITY, 40000),
			0, 4, 6, 6, 6, 6, 10, 12, 12, 12, 14, 16, 16, 18, 20, 20, 24, 26, 28, 30, 32, 34,
			36, 42, 44, 46, 48, 48, 50, 52, 52, 54, 56, 58),
		new Definition(DEFENDER_OF_VARROCK, List.of(DOV_START, DOV_PLANT, DOV_ROCK, DOV_SOUTH_PLANT, DOV_KEY,
			DOV_BUSH, DOV_NORTH_BUSH, DOV_ENTER, DOV_BALCONY, DOV_BOTTLES_ONE, DOV_MIST_ONE, DOV_GATE_ONE,
			DOV_BOTTLES_TWO, DOV_MIST_TWO, DOV_GATE_TWO, DOV_ARMY, DOV_REPORT, DOV_ROVIN, DOV_RAMARNO, DOV_MINE,
			DOV_CORE, DOV_IMBUE, DOV_FORGE, DOV_INVASION, DOV_RELDO, DOV_SCROLLS, DOV_LIST, DOV_CENSUS,
			DOV_ROALD, DOV_AEONISIG, DOV_PRYSIN, DOV_ROMEO, DOV_HORVIK, DOV_HALEN, DOV_DIM, DOV_FINISH),
			Set.of(ARRAV_FINISH, IKOV_FINISH, BIM_FINISH, FC_FINISH, GOT_FINISH, WLB_FINISH, ROMEO_FINISH, DEMON_BANISH),
			Map.of(SMITHING, 55, HUNTER, 52), Map.of(SMITHING, 15000, HUNTER, 15000),
			0, 4, 6, 8, 10, 10, 12, 14, 16, 18, 18, 22, 24, 24, 24, 26, 28, 30, 32, 34, 34, 34, 34,
			36, 40, 42, 42, 44, 46, 46, 46, 46, 46, 46, 48, 52),
		new Definition(WHAT_LIES_BELOW, List.of(WLB_START, WLB_OUTLAWS, WLB_FILE, WLB_DOCUMENTS, WLB_SUROK,
			WLB_RUINS, WLB_INFUSE, WLB_HAND_WAND, WLB_REPORT, WLB_ZAFF, WLB_ROALD, WLB_FINISH),
			Set.of(RETURN_NOTES), Map.of(RUNECRAFT, 35), Map.of(RUNECRAFT, 8000, DEFENCE, 2000),
			0, 10, 10, 10, 25, 50, 50, 55, 60, 80, 110, 140),
		new Definition(BELOW_ICE_MOUNTAIN, List.of(BIM_START, BIM_CHECKAL, BIM_ATLAS, BIM_FLEX, BIM_MARLEY, BIM_RECIPE,
			BIM_MAKE, BIM_FEED, BIM_MARLEY_CONFIRM, BIM_BURNTOF, BIM_BEER, BIM_RPS, BIM_ENTER, BIM_REENTER, BIM_GUARDIAN, BIM_FINISH),
			Set.of(), Map.of(), Map.of(MINING, 1200),
			0, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 20, 30, 35, 40),
		new Definition(PANDEMONIUM, List.of(PAND_START, PAND_BOARD, PAND_BRIEF, PAND_HELM, PAND_WRECK, PAND_WRECK_BRIEF,
			PAND_SALVAGE, PAND_STEVE, PAND_ANNE, PAND_RIBS, PAND_CUP, PAND_JIM, PAND_RAFT, PAND_BUILD, PAND_LOG, PAND_JOB,
			PAND_RAFT_BOARD, PAND_SAIL_SARIM, PAND_SHORE_SARIM, PAND_COLLECT, PAND_LOAD, PAND_SAIL_HOME, PAND_UNLOAD,
			PAND_SHORE_HOME, PAND_DELIVER, PAND_REPORT, PAND_GROG, PAND_FINISH),
			Set.of(), Map.of(), Map.of(Skill.SAILING, 300),
			0, 4, 6, 8, 8, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 34, 36, 36, 38, 38, 40, 40, 42, 42, 44, 46, 48),
		new Definition(LAND_OF_THE_GOBLINS, List.of(LOTG_START, LOTG_ZANIK, LOTG_GUARDS, LOTG_RECIPE, LOTG_POTION,
			LOTG_TEMPLE, LOTG_BLACK_MAIL, LOTG_ZANIK_CELL, LOTG_BIGHEAD, LOTG_BLACK_KEY, LOTG_AGGIE, LOTG_WHITEFISH,
			LOTG_BLEACH, LOTG_PURPLE, LOTG_ORANGE, LOTG_BLUE, LOTG_YELLOW, LOTG_WHITE, LOTG_CRYPT,
			LOTG_SNOTHEAD, LOTG_SNAILFEET, LOTG_MOSSCHIN, LOTG_REDEYES, LOTG_STRONGBONES, LOTG_OLDAK, LOTG_MACHINE, LOTG_FINISH),
			Set.of(SLICE_FINISH, FISHCON_FINISH), Map.of(AGILITY, 38, FISHING, 40, THIEVING, 45, HERBLORE, 48),
			Map.of(AGILITY, 8000, FISHING, 8000, THIEVING, 8000, HERBLORE, 8000),
			0, 2, 10, 12, 16, 18, 22, 22, 28, 34, 34, 34, 34, 34, 34, 34, 34, 34, 34, 36, 40, 42, 44, 46, 48, 50, 52),
		new Definition(ANOTHER_SLICE_OF_HAM, List.of(SLICE_START, SLICE_TEGDAK, SLICE_DIG, SLICE_CLEAN, SLICE_HANDIN,
			SLICE_ZANIK, SLICE_SCRIBE, SLICE_OLDAK, SLICE_GENERALS, SLICE_COVER, SLICE_SNIPERS, SLICE_MACE,
			SLICE_SERGEANTS, SLICE_SWAMP, SLICE_STEALTH, SLICE_BREAK_PRAYER, SLICE_FIGHT, SLICE_FINISH),
			Set.of(DORG_FINISH, DG_FINISH, GIANT_FINISH), Map.of(ATTACK, 15, PRAYER, 25), Map.of(MINING, 3000, PRAYER, 3000),
			0, 1, 2, 2, 2, 3, 3, 4, 5, 6, 6, 7, 8, 9, 9, 9, 9, 10),
		new Definition(BETWEEN_A_ROCK, List.of(ROCK_START, ROCK_ENGINEER, ROCK_MOULD, ROCK_ROLAD, ROCK_CART_PAGE,
			ROCK_SCORPION_PAGE, ROCK_MINING_PAGE, ROCK_BOOK, ROCK_READ_BOOK, ROCK_LORE_REPORT, ROCK_SHOW_GOLD,
			ROCK_CANNONBALL, ROCK_SHOOT_GOLD, ROCK_SHOT_REPORT, ROCK_BASE_PLAN, ROCK_ENGINEER_PLAN, ROCK_HELMET,
			ROCK_KHORVAK, ROCK_ASSEMBLE, ROCK_LAUNCH, ROCK_MINE_GOLD, ROCK_FLAME, ROCK_AVATAR, ROCK_FINISH),
			Set.of(CANNON_FINISH, FISHCON_FINISH), Map.of(), Map.of(DEFENCE, 5000, MINING, 5000, SMITHING, 5000),
			0, 10, 20, 20, 30, 30, 30, 30, 40, 50, 60, 60, 60, 70, 80, 80, 80, 80, 80, 90, 90, 90, 90, 100),
		new Definition(FORGETTABLE_TALE, List.of(FORGET_START, FORGET_DWARF, FORGET_BEER, FORGET_FIRST_SEED,
			FORGET_ROWDY_ASK, FORGET_WOLF_OUT, FORGET_KHORVAK, FORGET_WOLF_BACK, FORGET_GAUSS, FORGET_ROWDY, FORGET_RIND, FORGET_PLANT,
			FORGET_GROW_WAIT, FORGET_HARVEST, FORGET_WATER, FORGET_MALT, FORGET_ADD_HOPS, FORGET_YEAST,
			FORGET_BREW_WAIT, FORGET_VALVE, FORGET_DRAW, FORGET_STOUT, FORGET_STORY, FORGET_CONDUCTOR,
			FORGET_DIRECTOR, FORGET_TUNNEL, FORGET_TRACKS_ONE, FORGET_LISTEN, FORGET_TRACKS_TWO, FORGET_LIBRARY,
			FORGET_TRACKS_THREE, FORGET_CUTSCENE, FORGET_REPORT, FORGET_FINISH),
			Set.of(GIANT_FINISH, FISHCON_FINISH), Map.of(), Map.of(COOKING, 5000, FARMING, 5000),
			0, 10, 20, 20, 30, 30, 30, 30, 30, 30, 30, 40, 40, 40, 50, 50, 50, 50, 50, 50, 50, 60, 65,
			70, 80, 100, 100, 105, 110, 115, 118, 119, 120, 130),
		new Definition(THE_GIANT_DWARF, List.of(GIANT_START, GIANT_VELDABAN, GIANT_SCULPTOR, GIANT_VERMUNDI, GIANT_LIBRARY,
			GIANT_BOOK, GIANT_FUEL, GIANT_LIGHT, GIANT_CLOTHES, GIANT_SARO, GIANT_LEFT_BOOT, GIANT_RIGHT_BOOT, GIANT_SANTIRI,
			GIANT_GEMS, GIANT_IMCANDO, GIANT_THURGO, GIANT_RIKI, GIANT_SCULPTOR_REPORT, GIANT_ORDERS, GIANT_SUPPORT, GIANT_FINISH),
			Set.of(), Map.of(), Map.of(MINING, 2500, SMITHING, 2500, CRAFTING, 2500, MAGIC, 1500, THIEVING, 1500, FIREMAKING, 1500),
			0, 5, 10, 20, 20, 20, 20, 20, 20, 20, 20, 20, 20, 20, 20, 20, 20, 20, 30, 30, 40),
		new Definition(FISHING_CONTEST, List.of(FISHCON_START, FISHCON_GARLIC, FISHCON_WORMS, FISHCON_ROD, FISHCON_ENTER, FISHCON_PIPE,
			FISHCON_FEE, FISHCON_CATCH, FISHCON_CARP, FISHCON_FINISH), Set.of(), Map.of(FISHING, 10), Map.of(FISHING, 2437),
			0, 1, 1, 1, 1, 1, 1, 3, 3, 4),
		new Definition(DWARF_CANNON, List.of(CANNON_START, CANNON_FENCE, CANNON_REPORT_FENCE, CANNON_TOWER, CANNON_REMAINS,
			CANNON_CAVE, CANNON_TOOLKIT, CANNON_REPAIR, CANNON_REPORT, CANNON_NULODION, CANNON_FINISH),
			Set.of(), Map.of(), Map.of(CRAFTING, 750), 0, 1, 1, 2, 2, 4, 6, 7, 8, 9, 9),
		new Definition(THE_BLOOD_MOON_RISES, List.of(BLOOD_START, BLOOD_IVAN, BLOOD_HIDEOUT_SHRINE, BLOOD_AMBUSH,
			BLOOD_AMBUSH_REPORT, BLOOD_SLEPE, BLOOD_ROY, BLOOD_MANOR, BLOOD_PATER, BLOOD_JOURNAL, BLOOD_DISCUSS_JOURNAL,
			BLOOD_PATER_MONKS, BLOOD_PATER_BOOKS, BLOOD_WRITINGS, BLOOD_TOMB, BLOOD_TUNNEL, BLOOD_DAEYALT,
			BLOOD_CASTLE_SHRINE, BLOOD_PORTAL, BLOOD_CASTLE_GALLERY, BLOOD_CASTLE_FREE, BLOOD_CASTLE_IVAN,
			BLOOD_STOCKPILE, BLOOD_LEAVE_CASTLE, BLOOD_COG, BLOOD_BRIDGE, BLOOD_DRAKAN_ONE, BLOOD_FOREST,
			BLOOD_EFARITAY, BLOOD_STEW, BLOOD_FEED, BLOOD_DIAMOND, BLOOD_ENCHANT, BLOOD_CARVE, BLOOD_HALLOWED_FLAIL,
			BLOOD_HELP_ALLIES, BLOOD_DEFEND, BLOOD_DRAKAN_TWO, BLOOD_WOODS, BLOOD_BURGH, BLOOD_THEATRE,
			BLOOD_THEATRE_FIGHT, BLOOD_THEATRE_REPORT, BLOOD_WYRD, BLOOD_FENCE, BLOOD_DRAKAN_THREE, BLOOD_DRAKAN_REPORT,
			BLOOD_CASTLE_REPORT, BLOOD_FINAL_PORTAL, BLOOD_FINAL_SUPPLIES, BLOOD_FINAL_FIGHT, BLOOD_FINISH),
			Set.of(NIGHT_FINISH, SIN_FINISH), Map.of(SLAYER, 74, WOODCUTTING, 74, SMITHING, 72, COOKING, 72, FLETCHING, 70,
				MINING, 66, HUNTER, 65, CRAFTING, 64, HERBLORE, 64, MAGIC, 57), Map.of(),
			0, 4, 6, 10, 14, 16, 18, 20, 26, 28, 30, 32, 38, 40, 46, 50, 54, 66, 68, 72, 74, 76, 78, 82, 84, 86,
			90, 92, 98, 102, 106, 110, 110, 110, 110, 112, 114, 122, 126, 128, 132, 136, 138, 140, 148,
			152, 156, 158, 164, 168, 170, 174),
		new Definition(A_NIGHT_AT_THE_THEATRE, List.of(NIGHT_START, NIGHT_CRYPT, NIGHT_COFFIN, NIGHT_HEAD, NIGHT_NOTE, NIGHT_READ_NOTE,
			NIGHT_ACID, NIGHT_EGGS, NIGHT_EGG_REPORT, NIGHT_GROTTO, NIGHT_HESPORI, NIGHT_BARK, NIGHT_BARK_REPORT,
			NIGHT_RAID, NIGHT_MAIDEN, NIGHT_BLOAT, NIGHT_NYLOCAS, NIGHT_SOTETSEG, NIGHT_XARPUS, NIGHT_VERZIK, NIGHT_CHEST,
			NIGHT_FINISH), Set.of(HOPE_FINISH), Map.of(), Map.of(),
			0, 8, 12, 14, 20, 22, 26, 28, 30, 38, 40, 44, 46, 54, 54, 54, 54, 54, 54, 54, 54, 80),
		new Definition(SINS_OF_THE_FATHER, List.of(SIN_START, SIN_HAMELN, SIN_CARL, SIN_TAIL, SIN_KROY, SIN_SLEPE_REPORT,
			SIN_PATER, SIN_MEETING, SIN_TREK, SIN_IVAN, SIN_BOATHOUSE, SIN_GRAVE_BOAT, SIN_GRAVE_REPORT, SIN_VANESCULA,
			SIN_PUZZLE, SIN_TEAM, SIN_LAB, SIN_BLOODVELD, SIN_BOOK, SIN_REPORT_LAB, SIN_DISGUISE, SIN_DISGUISE_REPORT,
			SIN_DAMIEN, SIN_DAMIEN_REPORT, SIN_DARKMEYER, SIN_DESMODUS, SIN_MORDAN, SIN_MARIA, SIN_ARBORETUM, SIN_VALVES,
			SIN_LOGS, SIN_VERTIDA, SIN_RUBY, SIN_ENCHANT, SIN_CARVE, SIN_FLAIL, SIN_ARM, SIN_SAFALAAN, SIN_BRIEF,
			SIN_VANSTROM, SIN_AFTERMATH, SIN_FINISH),
			Set.of(HOPE_FINISH, VAMP_FIGHT), Map.of(WOODCUTTING, 62, FLETCHING, 60, CRAFTING, 56, AGILITY, 52, ATTACK, 50, SLAYER, 50,
				MAGIC, 49), Map.of(), 0, 4, 6, 12, 14, 20, 22, 28, 34, 38, 40, 42, 44, 48, 50, 52, 58, 62, 64, 70,
			72, 78, 80, 88, 90, 92, 94, 96, 100, 102, 112, 114, 118, 118, 118, 118, 120, 122, 124, 130, 132, 134),
		new Definition(A_TASTE_OF_HOPE, List.of(HOPE_START, HOPE_SAFALAAN, HOPE_RUBBLE, HOPE_HARPERT, HOPE_SPY, HOPE_REPORT,
			HOPE_FLAYGIAN, HOPE_SAFALAAN_NOTES, HOPE_SERAFINA, HOPE_WATER, HOPE_TEST_POTION, HOPE_BLOOD, HOPE_OLD_NOTES,
			HOPE_ABOMINATION, HOPE_AFTER_ABOMINATION, HOPE_RAL, HOPE_VERTIDA, HOPE_GEM, HOPE_ENCHANT, HOPE_ASSEMBLE,
			HOPE_ARM, HOPE_KAEL, HOPE_RANIS, HOPE_DEBRIEF, HOPE_FINISH),
			Set.of(HALLOW_FINISH), Map.of(CRAFTING, 48, AGILITY, 45, ATTACK, 40, HERBLORE, 40, SLAYER, 38), Map.of(),
			0, 15, 20, 30, 40, 45, 55, 65, 75, 80, 80, 82, 85, 90, 105, 110, 120, 125, 125, 125, 130, 135, 140, 145, 150),
		new Definition(DARKNESS_OF_HALLOWVALE, List.of(HALLOW_START, HALLOW_BOAT, HALLOW_CHUTE, HALLOW_LAUNCH, HALLOW_ENTER,
			HALLOW_CITIZEN, HALLOW_RAL, HALLOW_POTS, HALLOW_LADDER, HALLOW_REPAIR, HALLOW_HIDEOUT, HALLOW_VELIAF_LETTER,
			HALLOW_DREZEL, HALLOW_BUSH, HALLOW_WITNESS, HALLOW_ROALD, HALLOW_WARN, HALLOW_RETURN, HALLOW_SAFALAAN,
			HALLOW_NORTH, HALLOW_WEST, HALLOW_SOUTH, HALLOW_SARIUS, HALLOW_LAST_SKETCH, HALLOW_FIREPLACE,
			HALLOW_HAND_SKETCHES, HALLOW_LAB_KEY, HALLOW_LAB_OPEN, HALLOW_BOOK, HALLOW_HAND_BOOK, HALLOW_FINISH),
			Set.of(AID_FINISH), Map.of(AGILITY, 25, MINING, 20, THIEVING, 22, CRAFTING, 32, STRENGTH, 40),
			Map.of(AGILITY, 7000, THIEVING, 6000, CONSTRUCTION, 2000),
			0, 10, 20, 30, 40, 50, 60, 65, 65, 65, 70, 90, 110, 120, 130, 135, 170, 180, 190,
			200, 210, 220, 240, 250, 250, 260, 270, 280, 290, 300, 310),
		new Definition(IN_AID_OF_THE_MYREQUE, List.of(AID_START, AID_CHEST, AID_RAZVAN, AID_TRAPDOOR, AID_RUBBLE, AID_BASE,
			AID_ROOF, AID_SHOP_WALL, AID_GET_CRATE, AID_CRATE, AID_BOOTH, AID_BANK_WALL, AID_BANKER, AID_RETURN_RAZVAN,
			AID_FURNACE, AID_COAL, AID_LIGHT, AID_SHOP_FIGHT, AID_HIDEOUT, AID_POLMAFI, AID_IVAN,
			AID_DREZEL, AID_LIBRARY, AID_MOULD, AID_CAST_ROD, AID_ENCHANT, AID_WELL, AID_FINISH),
			Set.of(SEARCH_FINISH), Map.of(CRAFTING, 25, MINING, 15), Map.of(ATTACK, 2000, DEFENCE, 2000, STRENGTH, 2000, CRAFTING, 2000),
			0, 20, 40, 60, 80, 110, 120, 150, 160, 165, 170, 180, 190, 200, 205, 210, 220, 230, 280, 290, 300,
			315, 350, 375, 380, 390, 400, 420),
		new Definition(NATURE_SPIRIT, List.of(NATURE_START, NATURE_FILLIMAN, NATURE_MIRROR, NATURE_JOURNAL, NATURE_OFFER, NATURE_BLESS,
			NATURE_RITUAL, NATURE_SICKLE, NATURE_GHASTS, NATURE_FINISH),
			Set.of(PIP_BLESS, REST_FINISH), Map.of(), Map.of(CRAFTING, 3000, DEFENCE, 2000, HITPOINTS, 2000),
			0, 1, 20, 25, 30, 35, 40, 60, 75, 105),
		new Definition(GHOSTS_AHOY, List.of(AHOY_START, AHOY_NECRO, AHOY_RETURN, AHOY_TEA, AHOY_SHIP, AHOY_ISLAND,
			AHOY_MANUAL, AHOY_ROBES, AHOY_CHARM, AHOY_COMMAND, AHOY_FINISH),
			Set.of(PIP_BLESS, REST_FINISH), Map.of(), Map.of(PRAYER, 2400),
			0, 1, 2, 3, 4, 4, 4, 4, 5, 6, 7),
		new Definition(MAKING_HISTORY, List.of(HISTORY_START, HISTORY_MERCHANT, HISTORY_DIG, HISTORY_BLANIN, HISTORY_DRON, HISTORY_DROALAK,
			HISTORY_MELINA, HISTORY_SCROLL, HISTORY_EVIDENCE, HISTORY_KING, HISTORY_FINISH),
			Set.of(PIP_BLESS, REST_FINISH), Map.of(), Map.of(CRAFTING, 1000, PRAYER, 1000),
			0, 1, 1, 1, 1, 1, 1, 1, 1, 2, 3),
		new Definition(DRUIDIC_RITUAL, List.of(DRUID_START, DRUID_SANFEW, DRUID_CAULDRON, DRUID_HAND_IN, DRUID_FINISH),
			Set.of(), Map.of(), Map.of(HERBLORE, 250),
			0, 1, 2, 2, 3),
		new Definition(JUNGLE_POTION, List.of(JUNGLE_START, JUNGLE_SNAKE, JUNGLE_SNAKE_RETURN, JUNGLE_PALM, JUNGLE_PALM_RETURN, JUNGLE_SOIL,
			JUNGLE_SOIL_RETURN, JUNGLE_MOSS, JUNGLE_MOSS_RETURN, JUNGLE_PURSE, JUNGLE_PURSE_RETURN, JUNGLE_FINISH),
			Set.of(DRUID_FINISH), Map.of(), Map.of(HERBLORE, 775),
			0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
		new Definition(SHILO_VILLAGE, List.of(SHILO_START, SHILO_BELT, SHILO_FISSURE, SHILO_SCROLLS, SHILO_BURY, SHILO_CAIRN,
			SHILO_DOOR, SHILO_OFFERING, SHILO_FIGHT, SHILO_FINISH),
			Set.of(JUNGLE_FINISH), Map.of(), Map.of(CRAFTING, 3875),
			0, 0, 1, 6, 6, 6, 6, 10, 12, 12),
		new Definition(ONE_SMALL_FAVOUR, List.of(FAVOUR_START, FAVOUR_FORESTER, FAVOUR_BRIAN, FAVOUR_AGGIE, FAVOUR_HAM, FAVOUR_FRED,
			FAVOUR_SETH, FAVOUR_HORVIK, FAVOUR_APOTH, FAVOUR_TASSIE, FAVOUR_DWARF, FAVOUR_SANFEW,
			FAVOUR_TEA, FAVOUR_CAPTAIN, FAVOUR_ARHEIN, FAVOUR_SEER, FAVOUR_WIZARD, FAVOUR_TINDEL,
			FAVOUR_RANTZ, FAVOUR_LIGHTS, FAVOUR_RANTZ_BACK, FAVOUR_TINDEL_BACK, FAVOUR_WIZARD_BACK, FAVOUR_SLAGILITH,
			FAVOUR_VANE, FAVOUR_ARHEIN_BACK, FAVOUR_CAPTAIN_BACK, FAVOUR_SANFEW_BACK, FAVOUR_GANG, FAVOUR_TASSIE_BACK,
			FAVOUR_POT, FAVOUR_HORVIK_BACK, FAVOUR_SETH_BACK, FAVOUR_HAM_BACK, FAVOUR_AGGIE_BACK, FAVOUR_BRIAN_BACK,
			FAVOUR_FORESTER_BACK, FAVOUR_FINISH, FAVOUR_LAMPS),
			Set.of(SHILO_FINISH, RETURN_NOTES), Map.of(AGILITY, 36, CRAFTING, 25, HERBLORE, 18, SMITHING, 30), Map.of(),
			0, 5, 10, 20, 25, 45, 50, 55, 60, 65, 70, 75, 80, 86, 88, 90, 100, 105, 110, 115, 130, 135, 140, 145,
			160, 190, 195, 200, 205, 230, 235, 240, 250, 255, 260, 265, 270, 275, 275),
		new Definition(A_PORCINE_OF_INTEREST, List.of(PORC_NOTICE, PORC_SARAH, PORC_CAVE, PORC_SPRIA,
			PORC_FIGHT, PORC_TROPHY, PORC_SARAH_RETURN, PORC_REWARD), Set.of(), Map.of(), Map.of(SLAYER, 1000),
			0, 5, 10, 20, 25, 30, 30, 35),
		new Definition(CHILDREN_OF_THE_SUN, List.of(SUN_START, SUN_FOLLOW, SUN_REPORT, SUN_MARK, SUN_FINISH),
			Set.of(), Map.of(), Map.of(), 0, 6, 10, 12, 16),
		new Definition(TWILIGHTS_PROMISE, List.of(PROM_START, PROM_TEMPLE, PROM_CREST, PROM_KNIGHTS, PROM_REPORT,
			PROM_LETTER, PROM_DELIVER, PROM_RENU, PROM_TEOMAT, PROM_CULTISTS, PROM_FINISH),
			Set.of(SUN_FINISH), Map.of(), Map.of(THIEVING, 3000), 0, 4, 12, 14, 22, 24, 28, 34, 38, 42, 46),
		new Definition(PERILOUS_MOON, List.of(MOON_START, MOON_NAGUA, MOON_REPORT, MOON_ENTER, MOON_CAMPS,
			MOON_TALISMANS, MOON_WARDEN, MOON_RITUAL, MOON_BOSSES, MOON_FINISH), Set.of(PROM_FINISH),
			Map.of(SLAYER, 48, HUNTER, 20, FISHING, 20, RUNECRAFT, 20, CONSTRUCTION, 10),
			Map.of(SLAYER, 40000, HUNTER, 5000, FISHING, 5000, RUNECRAFT, 5000), 0, 2, 4, 5, 10, 12, 17, 19, 28, 30),
		new Definition(THE_HEART_OF_DARKNESS, List.of(HEART_START, HEART_INN, HEART_TOWER, HEART_FIRST, HEART_SECOND,
			HEART_THIRD, HEART_FOURTH, HEART_ROBES, HEART_TEMPLE, HEART_RUINS, HEART_LEVERS, HEART_STATUES, HEART_BOSS, HEART_FINISH),
			Set.of(PROM_FINISH), Map.of(SLAYER, 48, MINING, 55, AGILITY, 46, THIEVING, 48),
			Map.of(SLAYER, 8000, MINING, 8000, AGILITY, 8000, THIEVING, 8000), 0, 8, 22, 30, 34, 38, 42, 48, 50, 56, 62, 64, 68, 74),
		new Definition(SHADOWS_OF_CUSTODIA, List.of(SHAD_START, SHAD_LOCALS, SHAD_TRAIL, SHAD_BOY, SHAD_WALL,
			SHAD_ETZ, SHAD_FIGHT, SHAD_FINISH), Set.of(SUN_FINISH),
			Map.of(SLAYER, 54, HUNTER, 36, FISHING, 45, CONSTRUCTION, 41),
			Map.of(SLAYER, 10000, HUNTER, 4000, FISHING, 3000, CONSTRUCTION, 3000), 0, 2, 5, 9, 15, 16, 18, 22),
		new Definition(DEATH_ON_THE_ISLE, List.of(ISLE_START, ISLE_UNIFORM, ISLE_INTRO, ISLE_CELLAR, ISLE_EVIDENCE,
			ISLE_SUSPECTS, ISLE_THEATRE, ISLE_FINISH), Set.of(SUN_FINISH), Map.of(AGILITY, 32, THIEVING, 34),
			Map.of(THIEVING, 10000, AGILITY, 7500, CRAFTING, 5000), 0, 4, 14, 16, 20, 28, 34, 42),
		new Definition(MEAT_AND_GREET, List.of(MEAT_START, MEAT_SUPPLY, MEAT_RECIPE, MEAT_LELIA, MEAT_ARENA,
			MEAT_REPORT_LELIA, MEAT_FINISH), Set.of(SUN_FINISH), Map.of(), Map.of(COOKING, 8000), 0, 4, 6, 14, 18, 22, 24),
		new Definition(SCRAMBLED, List.of(EGG_START, EGG_KING, EGG_HELP, EGG_RETURN_HELPERS, EGG_GATHER, EGG_JUDGE,
			EGG_REASSESS, EGG_REPAIR, EGG_FINISH),
			Set.of(SUN_FINISH), Map.of(CONSTRUCTION, 38, COOKING, 36, SMITHING, 35),
			Map.of(CONSTRUCTION, 5000, COOKING, 5000, SMITHING, 5000), 0, 8, 14, 16, 18, 20, 22, 24, 26),
		new Definition(THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE,
			List.of(FROG_START, FROG_TALK, FROG_PAD, FROG_REPORT, FROG_OFFER, FROG_BLAME, FROG_PLUSH, FROG_PLANT,
				FROG_FIGHT, FROG_RECONCILE, FROG_FINISH),
			Set.of(SUN_FINISH), Map.of(WOODCUTTING, 15), Map.of(WOODCUTTING, 2000), 0, 2, 10, 14, 18, 20, 22, 24, 26, 28, 30),
		new Definition(THE_PATH_OF_GLOUPHRIE, List.of(PATH_START, PATH_GOLRIE, PATH_MONOLITHS, PATH_MACHINE,
			PATH_BOLREN, PATH_GIANNE, PATH_LONGRAMBLE, PATH_TREE, PATH_CHIME, PATH_SEWER, PATH_HAZELMERE),
			Set.of(EYES_REPORT, GRAND_STONE, FALL_CHALICE, TREE_REWARD),
			Map.of(STRENGTH, 60, SLAYER, 56, THIEVING, 56, RANGED, 47, AGILITY, 45),
			Map.of(), 0, 4, 6, 16, 20, 24, 26, 30, 36, 40, 46),
		new Definition(THE_FINAL_DAWN, List.of(DAWN_START, DAWN_TEMPLE, DAWN_ENFORCER, DAWN_QUEEN, DAWN_HIDEOUT,
			DAWN_JANUS, DAWN_CAM, DAWN_GALNA, DAWN_EYAT, DAWN_KEYSTONE, DAWN_TAL, DAWN_CRYPT, DAWN_ENNIUS,
			DAWN_TONALI, DAWN_METZLI, DAWN_FINISH), Set.of(MOON_FINISH, HEART_FINISH),
			Map.of(THIEVING, 66, RUNECRAFT, 52, FLETCHING, 52), Map.of(THIEVING, 55000, RUNECRAFT, 25000, FLETCHING, 25000),
			0, 3, 8, 10, 11, 18, 27, 30, 36, 39, 45, 46, 48, 52, 60, 63));

	private static final Map<Skill, Integer> PATH_LAMP_IDS = Map.of(STRENGTH, ItemID.POG_STRENGTH_LAMP,
		SLAYER, ItemID.POG_SLAYER_LAMP, THIEVING, ItemID.POG_THIEVING_LAMP, MAGIC, ItemID.POG_MAGIC_LAMP);
	private static final Map<Skill, Integer> PATH_LAMP_XP = Map.of(STRENGTH, 30000, SLAYER, 20000, THIEVING, 5000, MAGIC, 5000);

	private static final class Definition
	{
		final QuestHelperQuest quest;
		final List<Stop> stops;
		final Set<Stop> prerequisites;
		final Map<Skill, Integer> levels;
		final Map<Skill, Integer> rewards;
		final int[] boundaries;

		Definition(QuestHelperQuest quest, List<Stop> stops, Set<Stop> prerequisites, Map<Skill, Integer> levels,
			Map<Skill, Integer> rewards, int... boundaries)
		{
			this.quest = quest;
			this.stops = stops;
			this.prerequisites = prerequisites;
			this.levels = levels;
			this.rewards = rewards;
			this.boundaries = boundaries;
		}

		Stop skillGateStop()
		{
			return quest == DESERT_TREASURE_II ? DT2_START : stops.get(0);
		}

		Stop finish()
		{
			return quest == HIS_FAITHFUL_SERVANTS ? HFS_FINISH
				: quest == DESERT_TREASURE_II ? DT2_FINISH
				: quest == HORROR_FROM_THE_DEEP ? HFD_MOTHER
				: quest == THE_GRAVEYARD ? GY_FINISH
				: quest == CONTACT ? CT_FINISH
				: quest == BENEATH_CURSED_SANDS ? BCS_FINISH
				: quest == ENLIGHTENED_JOURNEY ? EJ_FINISH
				: quest == WATCHTOWER ? WT_FINISH
				: quest == A_TAIL_OF_TWO_CATS ? TC_FINISH : stops.get(stops.size() - 1);
		}
	}

	private final Map<QuestHelperQuest, QuestState> states = new EnumMap<>(QuestHelperQuest.class);
	private final Map<QuestHelperQuest, Integer> stages = new EnumMap<>(QuestHelperQuest.class);
	private final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> currentLevels = new EnumMap<>(Skill.class);
	private final List<Definition> activeQuests;
	private final WorldPoint player;
	private final TripSupplies.Snapshot items;
	private final boolean haveSourhogFoot;
	final boolean custodiaWallDone;
	final boolean custodiaBowsDone;
	final boolean camTorumLanding;
	final boolean poisonWasteTree;
	final Map<Skill, Integer> heldPathLamps;
	final MorytaniaRoute morytania;
	final ElfTravel elves;
	final MourningProgress mourning;
	final SongProgress song;
	final DragonProgress dragon;
	final ArravProgress arrav;
	final HeroesProgress heroes;
	final CrestProgress crest;
	final LegendsProgress legends;
	final CatQuestProgress cats;
	final AnimalMagnetismProgress ava;
	final DigsiteProgress digsite;
	final BoneVoyageProgress boneVoyage;
	final MuseumProgress museum;
	final FremennikProgress fremennik;
	final LunarProgress lunar;
	final int scrambledNezketi;
	final int scrambledKauayotl;
	final int scrambledAcatzin;
	final DreamMentorProgress dream;
	final DragonSlayerTwoProgress dragonTwo;
	final FenkenstrainProgress fenkenstrain;
	final LostTribeProgress lostTribe;
	final DorgeshuunProgress dorgeshuun;
	final TearsProgress tears;
	final GardenProgress garden;
	final DemonSlayerProgress demonSlayer;
	final IkovProgress ikov;
	final boolean standardSpellbook;
	final boolean standardTelegrab;
	final boolean members;
	private final boolean regicideRecipeKnown;
	final boolean regicideStillLoaded;
	final boolean regicideRabbitGiven;
	final boolean biohazardFreeRobes;
	private final boolean freedEadgar;
	private final boolean canCastTrollheim;
	final boolean fairyPermission;
	final boolean diaryFairyTravel;
	final List<Integer> usableFairyStaves;
	final boolean certificateExamined;
	final boolean fairySignRead;
	final List<MaligniusItem.Ingredient> fairyIngredients;
	private final int thieving;
	private final boolean visitedKourend;
	private final boolean canUseAntiqueLamp;
	private final int questPoints;
	private final int attack;
	private final int magic;
	private final Evidence murderEvidence;
	final Set<Integer> ransomCluesGiven;
	final int mining;
	final int ranged;

	private final TempleKnightProgress templeKnights;
	final MyrequeProgress myreque;
	final HallowvaleProgress hallowvale;
	final TasteOfHopeProgress tasteOfHope;
	final SinsProgress sins;
	final TheatreProgress theatre;
	final BloodMoonProgress bloodMoon;
	final DwarvenProgress dwarven;
	final GiantDwarfProgress giantDwarf;
	final ForgettableProgress forgettable;
	final BetweenRockProgress betweenRock;
	final SliceProgress slice;
	final GoblinTempleProgress goblinTemple;
	final PandemoniumProgress pandemonium;
	final BelowIceProgress belowIce;
	final WhatLiesProgress whatLies;
	final DefenderProgress defender;
	final CurseArravProgress curseArrav;
	final FightArenaProgress fightArena;
	final SandProgress handSand;
	final GuthixProgress guthix;
	final FeudProgress feud;
	final TouristProgress tourist;
	final DesertTravel desert;
	final AncientTreasureProgress ancient;
	final DeviousMindsProgress devious;
	final GhostlyRobesProgress curse;
	final GeneralsShadowProgress generalsShadow;
	final HazeelCultProgress hazeel;
	final MyArmProgress myArm;
	final SwanSongProgress swan;
	final ColdWarProgress coldWar;
	final WeissProgress weiss;
	final EnakhraProgress enakhra;
	final SecretsNorthProgress north;
	final GardenDeathProgress deathGarden;
	final BarrowsProgress barrows;
	final DesertTwoProgress desertTwo;
	final UzerProgress uzer;
	final WitchHouseProgress witchHouse;
	final BarcrawlProgress barcrawl;
	final LighthouseProgress lighthouse;
	final FeastOpeningProgress feastOpening;
	final FeastRescueProgress feastRescue;
	final ZogreProgress zogre;
	final PirateTreasureProgress pirateTreasure;
	final RumDealProgress rumDeal;
	final CabinFeverProgress cabinFever;
	final BrainRobberyProgress brainRobbery;
	final SoulBaneProgress soulBane;
	final TowerOfLifeProgress towerOfLife;
	final RagBoneProgress ragFirst;
	final RagBoneProgress ragSecond;
	final RagThirdProgress ragThird;
	final MiscellaniaProgress miscellania;
	final MountainDaughterProgress mountainDaughter;
	final FremennikIslesProgress fremennikIsles;
	final FremennikExilesProgress fremennikExiles;
	final OlafsQuestProgress olaf;
	final GraveyardProgress graveyard;
	final PrinceAliProgress princeAli;
	final ContactProgress contact;
	final CursedSandsProgress cursedSands;
	final ElidProgress elid;
	final JourneyProgress journey;
	final BalloonTravel balloons;
	private final boolean grandTreeFlightDue;
	final boolean grandTreeFlightActive;
	final WatchtowerProgress watchtower;
	final MonkeyMadnessTwoProgress monkeyTwo;
	final ApeAtollTravel apeAtollTravel;
	final EaglesPeakProgress eaglesPeak;
	final AtFirstLightProgress firstLight;
	final EagleTravel eagleTravel;
	final ElementalWorkshopProgress elementalWorkshop;
	final ArdougneQuestProgress ardougneQuests;
	final WitchavenProgress witchaven;
	final ConchProgress conch;
	final EarlySailingProgress earlySailing;
	final HauntedMineProgress hauntedMine;
	final MorttonProgress mortton;
	final SnailProgress snail;
	final YarloProgress yarlo;
	final RuffProgress ruff;
	final BeeFarmProgress beeFarm;
	final ManorMysteryProgress manorMystery;
	final CorsairProgress corsair;
	final FoundryProgress foundry;
	final ObservatoryProgress observatory;
	final FallenGraceProgress fallenGrace;
	final GrimTalesProgress grim;
	final TaiTrioProgress taiTrio;
	final GettingAheadProgress gettingAhead;
	final MudfootProgress mudfoot;
	final WritingOnWallProgress writing;
	private final boolean mudfootLamps;
	final NewLeafProgress leaf;
	final AntiquitiesProgress antiquities;
	final IdesOfMilkProgress milk;
	private final boolean milkReward;
	final boolean leafLamp, milkLamp;
	final ScorpionProgress scorpions;
	final RatcatchersProgress ratcatchers;
	private final boolean grandTreeBalloon;
	final boolean nardahFountain;
	final boolean nardahRestoration;
	private final boolean necropolisRing;
	private final boolean ragExperimentAccess;
	private final boolean wantedRopePlaced;

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player)
	{
		this(client, items, player, true);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members)
	{
		this(client, items, player, members, Evidence.UNKNOWN);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence)
	{
		this(client, items, player, members, murderEvidence, false);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, PlanningProgress.UNKNOWN);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, PlanningEvidence.UNKNOWN);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, fremennikEvidence, 0);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence,
		int hazeelValves)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, fremennikEvidence, hazeelValves, false);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence,
		int hazeelValves, boolean raftDenied)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, fremennikEvidence,
			hazeelValves, raftDenied, null);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence,
		int hazeelValves, boolean raftDenied, com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother barrowsTunnel)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, fremennikEvidence,
			hazeelValves, raftDenied, barrowsTunnel,
			com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress.UNKNOWN);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence,
		int hazeelValves, boolean raftDenied, com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother barrowsTunnel,
		com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress pirateEvidence)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, fremennikEvidence,
			hazeelValves, raftDenied, barrowsTunnel, pirateEvidence, 0);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence,
		int hazeelValves, boolean raftDenied, com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother barrowsTunnel,
		com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress pirateEvidence, long ragJournal)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, fremennikEvidence,
			hazeelValves, raftDenied, barrowsTunnel, pirateEvidence, ragJournal, false);
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence,
		int hazeelValves, boolean raftDenied, com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother barrowsTunnel,
		com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress pirateEvidence, long ragJournal,
		boolean princeAliKeyMade)
	{
		this(client, items, player, members, murderEvidence, dustyKeyOnRing, legendsEvidence, fremennikEvidence,
			hazeelValves, raftDenied, barrowsTunnel, pirateEvidence, ragJournal, princeAliKeyMade, null, Set.of());
	}

	RegionalRoute(Client client, TripSupplies.Snapshot items, WorldPoint player, boolean members,
		Evidence murderEvidence, boolean dustyKeyOnRing, PlanningProgress legendsEvidence, PlanningEvidence fremennikEvidence,
		int hazeelValves, boolean raftDenied, com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother barrowsTunnel,
		com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress pirateEvidence, long ragJournal,
		boolean princeAliKeyMade, net.runelite.client.config.ConfigManager config, Set<Skill> preferredRewardSkills)
	{
		this.player = player;
		this.items = items;
		this.members = members;
		if (members)
		{
			// Food packing can check guild access even after every guild-related quest is complete.
			for (var skill : List.of(ATTACK, STRENGTH))
			{
				levels.put(skill, client.getRealSkillLevel(skill));
				xp.put(skill, client.getSkillExperience(skill));
			}
		}
		this.murderEvidence = murderEvidence;
		questPoints = client.getVarpValue(VarPlayerID.QP);
		standardSpellbook = client.getVarbitValue(VarbitID.SPELLBOOK) == 0;
		standardTelegrab = standardSpellbook && client.getBoostedSkillLevel(MAGIC) >= 33;
		attack = members ? client.getRealSkillLevel(ATTACK) : 0;
		magic = members ? client.getRealSkillLevel(MAGIC) : 0;
		activeQuests = members ? QUESTS : List.of(definition(THE_RESTLESS_GHOST), definition(DORICS_QUEST),
			definition(GOBLIN_DIPLOMACY), definition(ERNEST_THE_CHICKEN), definition(ROMEO__JULIET), definition(BLACK_KNIGHTS_FORTRESS),
			definition(DRAGON_SLAYER_I), definition(SHIELD_OF_ARRAV_PHOENIX_GANG), definition(DEMON_SLAYER),
			definition(VAMPYRE_SLAYER), definition(BELOW_ICE_MOUNTAIN), definition(IMP_CATCHER),
			definition(THE_KNIGHTS_SWORD), definition(WITCHS_POTION), definition(PIRATES_TREASURE), definition(PRINCE_ALI_RESCUE),
			definition(MISTHALIN_MYSTERY), definition(THE_CORSAIR_CURSE), definition(THE_IDES_OF_MILK),
			definition(MUDFOOTS_BIG_ADVENTURE));
		haveSourhogFoot = items != null && (items.carried(ItemID.PORCINE_SOURHOG_TROPHY) > 0
			|| items.banked(ItemID.PORCINE_SOURHOG_TROPHY) > 0);
		int feastPhase = client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR);
		for (Definition quest : activeQuests)
		{
			QuestState state = quest.quest.getState(client);
			if (quest.quest == RECIPE_FOR_DISASTER_START && state != FINISHED)
			{
				if (feastPhase >= 3) state = FINISHED;
				else if (feastPhase > 0) state = IN_PROGRESS;
			}
			else if (quest.quest == RECIPE_FOR_DISASTER_FINALE && state != FINISHED)
			{
				// The aggregate quest becomes active at the feast. The finale only resumes after entering its arena.
				state = FeastRescueProgress.inFinale(player) || client.getVarbitValue(VarbitID.HUNDRED_MINIONSKILLED_TALLY) > 0
					? IN_PROGRESS : NOT_STARTED;
			}
			else if (FeastRescueProgress.covers(quest.quest) && state != FINISHED)
			{
				// RuneLite exposes one aggregate quest ID. Each rescue has its own completion varbit.
				state = quest.quest.getQuestHelper().getState(client);
			}
			states.put(quest.quest, state);
			stages.put(quest.quest, state == IN_PROGRESS ? quest.quest.getVar(client) : 0);
			if (state == NOT_STARTED)
			{
				for (Skill skill : quest.levels.keySet())
				{
					levels.computeIfAbsent(skill, client::getRealSkillLevel);
					xp.computeIfAbsent(skill, client::getSkillExperience);
				}
			}
		}
		if (members) states.put(ENTER_THE_ABYSS, ENTER_THE_ABYSS.getState(client));
		if (members) states.put(COOKS_ASSISTANT, COOKS_ASSISTANT.getState(client));
		if (!members && !finished(THE_KNIGHTS_SWORD)) states.put(THE_GIANT_DWARF, THE_GIANT_DWARF.getState(client));
		templeKnights = members ? new TempleKnightProgress(client, stages.get(WANTED),
			owns(ItemID.WANTED_SOLUS_TROPHY),
			items != null && (items.bank.isPresent() || !items.bankAccess) && !owns(ItemID.WANTED_CRYSTAL_BALL)) : null;
		myreque = members ? new MyrequeProgress(client, stages.get(IN_SEARCH_OF_THE_MYREQUE),
			stages.get(IN_AID_OF_THE_MYREQUE), this::owns) : null;
		hallowvale = members ? new HallowvaleProgress(client, stages.get(DARKNESS_OF_HALLOWVALE), items, this::owns) : null;
		tasteOfHope = members ? new TasteOfHopeProgress(client, stages.get(A_TASTE_OF_HOPE), items, this::owns) : null;
		sins = members ? new SinsProgress(client, stages.get(SINS_OF_THE_FATHER), this::owns) : null;
		theatre = members ? new TheatreProgress(client, stages.get(A_NIGHT_AT_THE_THEATRE), items, this::owns, player) : null;
		dwarven = members ? new DwarvenProgress(client, this::owns) : null;
		forgettable = members && !finished(FORGETTABLE_TALE) ? new ForgettableProgress(client, items, player, this::owns) : null;
		betweenRock = members ? new BetweenRockProgress(client, stages.get(BETWEEN_A_ROCK), items, player, this::owns) : null;
		slice = members && !finished(ANOTHER_SLICE_OF_HAM)
			? new SliceProgress(client, items, this::owns, SliceProgress.inFinalRoom(player)) : null;
		goblinTemple = members && !finished(LAND_OF_THE_GOBLINS)
			? new GoblinTempleProgress(client, player, items, this::owns) : null;
		pandemonium = members && !finished(PANDEMONIUM) ? new PandemoniumProgress(client, player, stages.get(PANDEMONIUM),
			items != null && items.equipment.stream().anyMatch(stack -> stack.itemId == ItemID.RING_OF_CHAROS_UNLOCKED)) : null;
		belowIce = !finished(BELOW_ICE_MOUNTAIN) ? new BelowIceProgress(client, stages.get(BELOW_ICE_MOUNTAIN),
			owns(ItemID.BIM_STEAK_SANDWICH)) : null;
		whatLies = members && !finished(WHAT_LIES_BELOW) ? new WhatLiesProgress(client, player, items, this::owns,
			com.questhelper.questinfo.QuestHelperQuest.TEMPLE_OF_THE_EYE.getState(client) == FINISHED, finished(ENTER_THE_ABYSS)) : null;
		defender = members && !finished(DEFENDER_OF_VARROCK)
			? new DefenderProgress(client, player, items, this::owns, stages.get(DEFENDER_OF_VARROCK)) : null;
		curseArrav = members && !finished(THE_CURSE_OF_ARRAV)
			? new CurseArravProgress(client, player, items, this::owns, stages.get(THE_CURSE_OF_ARRAV)) : null;
		fightArena = members && !finished(FIGHT_ARENA) ? new FightArenaProgress(player, this::owns) : null;
		handSand = members && !finished(THE_HAND_IN_THE_SAND) ? new SandProgress(client, player, items, this::owns) : null;
		feud = members && !finished(THE_FEUD) ? new FeudProgress(client, items, this::owns, player) : null;
		tourist = members && !finished(THE_TOURIST_TRAP) ? new TouristProgress(client, items, this::owns, player) : null;
		desert = DesertTravel.observe(client, items, members).withUzer(finished(THE_GOLEM));
		ancient = members && !finished(DESERT_TREASURE)
			? new AncientTreasureProgress(client, player, stages.get(DESERT_TREASURE), items, this::owns) : null;
		devious = members && !finished(DEVIOUS_MINDS)
			? new DeviousMindsProgress(player, stages.get(DEVIOUS_MINDS), this::owns,
				com.questhelper.questinfo.QuestHelperQuest.TEMPLE_OF_THE_EYE.getState(client) == FINISHED) : null;
		curse = members && (!finished(CURSE_OF_THE_EMPTY_LORD) || !finished(THE_GENERALS_SHADOW))
			? new GhostlyRobesProgress(client, items, this::owns, player, finished(CURSE_OF_THE_EMPTY_LORD), finished(DESERT_TREASURE)) : null;
		generalsShadow = members && !finished(THE_GENERALS_SHADOW)
			? new GeneralsShadowProgress(client, player, stages.get(THE_GENERALS_SHADOW), this::owns) : null;
		hazeel = members && !finished(HAZEEL_CULT)
			? new HazeelCultProgress(client, stages.get(HAZEEL_CULT), this::owns, player, hazeelValves) : null;
		myArm = members && !finished(MY_ARMS_BIG_ADVENTURE)
			? new MyArmProgress(client, player, stages.get(MY_ARMS_BIG_ADVENTURE), items, this::ownedQuantity) : null;
		swan = members && !finished(SWAN_SONG)
			? new SwanSongProgress(client, player, stages.get(SWAN_SONG), items, this::ownedQuantity) : null;
		coldWar = members && !finished(COLD_WAR)
			? new ColdWarProgress(client, player, stages.get(COLD_WAR), items, this::ownedQuantity) : null;
		weiss = members && !finished(MAKING_FRIENDS_WITH_MY_ARM)
			? new WeissProgress(client, player, stages.get(MAKING_FRIENDS_WITH_MY_ARM), items, this::ownedQuantity) : null;
		enakhra = members && !finished(ENAKHRAS_LAMENT)
			? new EnakhraProgress(client, player, stages.get(ENAKHRAS_LAMENT), this::ownedQuantity) : null;
		desertTwo = members && !finished(DESERT_TREASURE_II)
			? new DesertTwoProgress(client, player, stages.get(DESERT_TREASURE_II), this::owns) : null;
		uzer = members && (!finished(THE_GOLEM) || !finished(SHADOW_OF_THE_STORM))
			? new UzerProgress(client, player, items, this::ownedQuantity, stages.get(THE_GOLEM), stages.get(SHADOW_OF_THE_STORM)) : null;
		witchHouse = members && !finished(WITCHS_HOUSE)
			? new WitchHouseProgress(player, this::owns, stages.get(WITCHS_HOUSE)) : null;
		barcrawl = members && !finished(ALFRED_GRIMHANDS_BARCRAWL)
			? new BarcrawlProgress(client, items, owns(ItemID.BARCRAWL_CARD)) : null;
		lighthouse = members && !finished(HORROR_FROM_THE_DEEP)
			? new LighthouseProgress(client, player, items, this::owns, stages.get(HORROR_FROM_THE_DEEP)) : null;
		feastOpening = members && !finished(RECIPE_FOR_DISASTER_START)
			? new FeastOpeningProgress(this::owns, stages.get(RECIPE_FOR_DISASTER_START)) : null;
		zogre = members && !finished(ZOGRE_FLESH_EATERS) ? new ZogreProgress(client, player, this::owns) : null;
		pirateTreasure = !finished(PIRATES_TREASURE) ? new PirateTreasureProgress(pirateEvidence, this::ownedQuantity) : null;
		rumDeal = members && !finished(RUM_DEAL) ? new RumDealProgress(client, player, this::ownedQuantity) : null;
		cabinFever = members && !finished(CABIN_FEVER)
			? new CabinFeverProgress(client, player, CabinFeverProgress.atSea(player) ? this::carriedQuantity : this::ownedQuantity) : null;
		brainRobbery = members && !finished(THE_GREAT_BRAIN_ROBBERY)
			? new BrainRobberyProgress(client, player, this::ownedQuantity, items != null && items.ironman) : null;
		soulBane = members && !finished(A_SOULS_BANE) ? new SoulBaneProgress(client, player) : null;
		towerOfLife = members && !finished(TOWER_OF_LIFE) ? new TowerOfLifeProgress(client, player, this::ownedQuantity) : null;
		ragFirst = members && !finished(RAG_AND_BONE_MAN_I)
			? new RagBoneProgress(client, this::ownedQuantity, ragJournal, false) : null;
		ragSecond = members && !finished(RAG_AND_BONE_MAN_II)
			? new RagBoneProgress(client, this::ownedQuantity, ragJournal, true) : null;
		ragThird = members && !finished(RAG_AND_BONE_MAN_III)
			? new RagThirdProgress(client, this::carriedQuantity) : null;
		miscellania = members && (!finished(THRONE_OF_MISCELLANIA) || !finished(ROYAL_TROUBLE))
			? new MiscellaniaProgress(client, this::ownedQuantity, player) : null;
		mountainDaughter = members && !finished(MOUNTAIN_DAUGHTER)
			? new MountainDaughterProgress(client, player, this::ownedQuantity) : null;
		fremennikIsles = members && !finished(THE_FREMENNIK_ISLES)
			? new FremennikIslesProgress(client, player, this::ownedQuantity, items != null && items.ironman) : null;
		fremennikExiles = members && !finished(THE_FREMENNIK_EXILES)
			? new FremennikExilesProgress(client, stages.get(THE_FREMENNIK_EXILES), player, this::ownedQuantity,
				this::carriedQuantity, client.isInInstancedRegion()) : null;
		olaf = members && !finished(OLAFS_QUEST)
			? new OlafsQuestProgress(client, player, this::ownedQuantity, this::carriedQuantity) : null;
		princeAli = finished(PRINCE_ALI_RESCUE) ? null
			: new PrinceAliProgress(client, stages.get(PRINCE_ALI_RESCUE), player, this::ownedQuantity, princeAliKeyMade);
		boolean contactFinished = finished(CONTACT);
		int contactStage = members ? CONTACT.getVar(client) : 0;
		contact = members && (!contactFinished || contactStage >= 130 || owns(ItemID.CONTACT_LANTERN))
			? new ContactProgress(client, contactStage, contactFinished, player, this::ownedQuantity,
				this::carriedQuantity, items != null && (!items.bankAccess || items.bank.isPresent()),
				contactLampSkill(client, contactFinished, preferredRewardSkills)) : null;
		int sandsStage = members ? BENEATH_CURSED_SANDS.getVar(client) : 0;
		boolean sandsFinished = finished(BENEATH_CURSED_SANDS);
		cursedSands = members && (!sandsFinished || client.getVarbitValue(VarbitID.BCS_OWED_CIRCLET) > 0
			|| client.getVarbitValue(VarbitID.BCS_OWED_PARTISAN) > 0)
			? new CursedSandsProgress(client, sandsStage, player, this::owns, item -> carriedQuantity(item) > 0) : null;
		necropolisRing = members && (sandsFinished || sandsStage >= 14) && client.getRealSkillLevel(AGILITY) >= 62;
		elid = members && !finished(SPIRITS_OF_THE_ELID)
			? new ElidProgress(client, stages.get(SPIRITS_OF_THE_ELID), player, this::owns, item -> carriedQuantity(item) > 0) : null;
		boolean journeyFinished = finished(ENLIGHTENED_JOURNEY);
		int journeyStage = members ? ENLIGHTENED_JOURNEY.getVar(client) : 0;
		boolean balloonUnlocked = journeyFinished && (journeyStage >= 100 || client.getVarbitValue(VarbitID.ZEP_MULTI_PICCARD) > 0);
		grandTreeBalloon = members && client.getVarbitValue(VarbitID.ZEP_MULTI_GNO) > 0;
		grandTreeFlightDue = members && balloonUnlocked
			&& !grandTreeBalloon && !finished(MONKEY_MADNESS_II);
		int flightSection = grandTreeFlightDue && JourneyProgress.flightControls(client)
			? client.getVarbitValue(VarbitID.ZEP_IF_CURRENT_MAP) : 0;
		grandTreeFlightActive = flightSection >= 7 && flightSection <= 9;
		var accountType = client.getAccountType();
		journey = members && !journeyFinished ? new JourneyProgress(client, config, journeyStage, player, this::ownedQuantity,
			items != null ? items.ironman : accountType != null && accountType.isIronman(), JourneyProgress.nowMinute()) : null;
		balloons = BalloonTravel.observe(client, items, members, balloonUnlocked);
		watchtower = members && !finished(WATCHTOWER)
			? new WatchtowerProgress(client, config, stages.get(WATCHTOWER), player, this::ownedQuantity) : null;
		monkeyTwo = members && !finished(MONKEY_MADNESS_II)
			? new MonkeyMadnessTwoProgress(client, config, stages.get(MONKEY_MADNESS_II), player, this::ownedQuantity) : null;
		apeAtollTravel = members && (monkeyTwo != null || carriedQuantity(ItemID.MM2_ROYAL_SEED_POD) > 0)
			? ApeAtollTravel.observe(client, items, MM_REWARD.quest.getState(client) == FINISHED,
			finished(RFD_M_FINISH.quest), finished(MONKEY_MADNESS_II)) : ApeAtollTravel.NONE;
		eaglesPeak = members && !finished(EAGLES_PEAK)
			? new EaglesPeakProgress(client, stages.get(EAGLES_PEAK), player, this::ownedQuantity) : null;
		firstLight = members && !finished(AT_FIRST_LIGHT)
			? new AtFirstLightProgress(client, stages.get(AT_FIRST_LIGHT), player, this::ownedQuantity) : null;
		eagleTravel = members ? EagleTravel.observe(client, items, finished(EAGLES_PEAK)) : EagleTravel.NONE;
		boolean firstWorkshopDue = members && !finished(ELEMENTAL_WORKSHOP_I);
		boolean secondWorkshopDue = members && !finished(ELEMENTAL_WORKSHOP_II);
		elementalWorkshop = firstWorkshopDue || secondWorkshopDue
			? new ElementalWorkshopProgress(client, config, player, this::ownedQuantity, this::carriedQuantity,
				items != null, stages.get(ELEMENTAL_WORKSHOP_II), firstWorkshopDue && secondWorkshopDue) : null;
		ardougneQuests = members && (!finished(CLOCK_TOWER) || !finished(MONKS_FRIEND) || !finished(TRIBAL_TOTEM))
			? new ArdougneQuestProgress(client, config, player, this::ownedQuantity, this::carriedQuantity,
				stages.get(CLOCK_TOWER), stages.get(MONKS_FRIEND), stages.get(TRIBAL_TOTEM)) : null;
		witchaven = members && (!finished(SEA_SLUG) || !finished(THE_SLUG_MENACE))
			? new WitchavenProgress(client, stages.get(SEA_SLUG), stages.get(THE_SLUG_MENACE),
				player, this::ownedQuantity, finished(ENTER_THE_ABYSS)) : null;
		conch = members && (!finished(TROUBLED_TORTUGANS) || !finished(THE_RED_REEF))
			? new ConchProgress(client, stages.get(TROUBLED_TORTUGANS), stages.get(THE_RED_REEF),
				player, this::ownedQuantity, this::carriedQuantity, items == null ? 28 : 28 - items.inventory.size()) : null;
		earlySailing = members && (!finished(PRYING_TIMES) || !finished(CURRENT_AFFAIRS) || !finished(CRAB_QUEST))
			? new EarlySailingProgress(client, stages.get(PRYING_TIMES), stages.get(CURRENT_AFFAIRS), stages.get(CRAB_QUEST),
				player, owns(ItemID.RING_OF_CHAROS_UNLOCKED), items == null ? 28 : 28 - items.inventory.size(),
				this::ownedQuantity, this::carriedQuantity) : null;
		hauntedMine = members && !finished(HAUNTED_MINE)
			? new HauntedMineProgress(client, stages.get(HAUNTED_MINE), player, this::ownedQuantity, this::carriedQuantity) : null;
		mortton = members && !finished(SHADES_OF_MORTTON)
			? new MorttonProgress(client, stages.get(SHADES_OF_MORTTON), player, this::ownedQuantity,
				client.getBoostedSkillLevel(FIREMAKING)) : null;
		snail = members && !finished(A_SHELL_OF_A_FRIEND)
			? new SnailProgress(client, stages.get(A_SHELL_OF_A_FRIEND), player, this::ownedQuantity) : null;
		yarlo = members && !finished(DADDYS_HOME)
			? new YarloProgress(client, stages.get(DADDYS_HOME), this::ownedQuantity) : null;
		ruff = members && !finished(A_RUFF_SITUATION)
			? new RuffProgress(client, stages.get(A_RUFF_SITUATION), this::carriedQuantity, this::ownedQuantity) : null;
		beeFarm = members && !finished(THE_BIRDS_AND_THE_WASPS)
			? new BeeFarmProgress(client, stages.get(THE_BIRDS_AND_THE_WASPS), this::ownedQuantity, this::equippedQuantity) : null;
		manorMystery = !finished(MISTHALIN_MYSTERY)
			? new ManorMysteryProgress(client, stages.get(MISTHALIN_MYSTERY), player, this::ownedQuantity) : null;
		corsair = !finished(THE_CORSAIR_CURSE)
			? new CorsairProgress(client, stages.get(THE_CORSAIR_CURSE), player, this::ownedQuantity) : null;
		foundry = members && !finished(SLEEPING_GIANTS)
			? new FoundryProgress(client, stages.get(SLEEPING_GIANTS), player, this::ownedQuantity) : null;
		observatory = members && !finished(OBSERVATORY_QUEST)
			? new ObservatoryProgress(client, stages.get(OBSERVATORY_QUEST), player, this::ownedQuantity) : null;
		fallenGrace = members && !finished(FALLEN_FROM_GRACE)
			? new FallenGraceProgress(client, stages.get(FALLEN_FROM_GRACE), player, this::ownedQuantity,
				ItemCollections.PICKAXES.getItems().stream().anyMatch(this::owns),
				ItemCollections.HAMMER.getItems().stream().anyMatch(this::owns),
				ItemCollections.CHISEL.getItems().stream().anyMatch(this::owns)) : null;
		grim = members && !finished(GRIM_TALES)
			? new GrimTalesProgress(client, stages.get(GRIM_TALES), player, this::ownedQuantity) : null;
		taiTrio = members && !finished(TAI_BWO_WANNAI_TRIO)
			? new TaiTrioProgress(client, config, stages.get(TAI_BWO_WANNAI_TRIO), this::ownedQuantity,
				items != null && items.ironman) : null;
		gettingAhead = members && !finished(GETTING_AHEAD)
			? new GettingAheadProgress(stages.get(GETTING_AHEAD), player, this::ownedQuantity) : null;
		mudfoot = !finished(MUDFOOTS_BIG_ADVENTURE)
			? new MudfootProgress(client, stages.get(MUDFOOTS_BIG_ADVENTURE)) : null;
		writing = members && !finished(THE_WRITINGS_ON_THE_WALL)
			? new WritingOnWallProgress(client, stages.get(THE_WRITINGS_ON_THE_WALL), player) : null;
		mudfootLamps = finished(MUDFOOTS_BIG_ADVENTURE) && carries(ItemID.MBA_LAMP);
		leaf = members && !finished(A_NEW_LEAF)
			? new NewLeafProgress(client, stages.get(A_NEW_LEAF), this::ownedQuantity) : null;
		antiquities = members && !finished(ETHICALLY_ACQUIRED_ANTIQUITIES)
			? new AntiquitiesProgress(client, stages.get(ETHICALLY_ACQUIRED_ANTIQUITIES), this::ownedQuantity) : null;
		milk = !finished(THE_IDES_OF_MILK)
			? new IdesOfMilkProgress(client, stages.get(THE_IDES_OF_MILK), this::ownedQuantity) : null;
		leafLamp = members && finished(A_NEW_LEAF) && carries(ItemID.ANL_COMBAT_LAMP)
			&& client.getVarbitValue(VarbitID.ANL_REWARD_LAMP_USED) == 0;
		milkReward = finished(THE_IDES_OF_MILK) && client.getVarbitValue(VarbitID.COWQUEST) > 21
			&& client.getVarbitValue(VarbitID.COWQUEST_REWARD) == 0 && !owns(ItemID.COWBOSS_REWARD_LAMP);
		milkLamp = finished(THE_IDES_OF_MILK) && carries(ItemID.COWBOSS_REWARD_LAMP)
			&& client.getVarbitValue(VarbitID.COWBOSS_REWARD_LAMP) == 0;
		scorpions = members && !finished(SCORPION_CATCHER)
			? new ScorpionProgress(stages.get(SCORPION_CATCHER), player, client.getBoostedSkillLevel(AGILITY), dustyKeyOnRing,
				finished(LEGENDS_QUEST), this::ownedQuantity, this::carriedQuantity) : null;
		ratcatchers = members && !finished(RATCATCHERS)
			? new RatcatchersProgress(client, stages.get(RATCATCHERS), player, this::ownedQuantity,
				finished(GERTRUDES_CAT), finished(ICTHLARINS_LITTLE_HELPER)) : null;
		if (scorpions != null)
		{
			levels.computeIfAbsent(PRAYER, client::getRealSkillLevel);
			xp.computeIfAbsent(PRAYER, client::getSkillExperience);
		}
		nardahFountain = members && finished(SPIRITS_OF_THE_ELID) && player != null
			&& player.distanceTo2D(ELID_FINISH.destination) <= 22;
		nardahRestoration = nardahFountain && (client.getBoostedSkillLevel(Skill.HITPOINTS) < client.getRealSkillLevel(Skill.HITPOINTS)
				|| client.getBoostedSkillLevel(PRAYER) < client.getRealSkillLevel(PRAYER));
		boolean graveyardFinished = members && finished(THE_GRAVEYARD);
		boolean graveyardRewardDue = graveyardFinished && client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS) < 2
			&& (client.getVarbitValue(VarbitID.GRAVEYARD) >= 66 || carriedQuantity(ItemID.GRAVEYARD_REWARD_LAMP) > 0);
		graveyard = members && (!graveyardFinished || graveyardRewardDue)
			? new GraveyardProgress(client, stages.get(THE_GRAVEYARD), graveyardFinished, player, this::ownedQuantity, this::carriedQuantity) : null;
		feastRescue = members && (!finished(RECIPE_FOR_DISASTER_DWARF) || !finished(RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE)
			|| !finished(RECIPE_FOR_DISASTER_PIRATE_PETE) || !finished(RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE)
			|| !finished(RECIPE_FOR_DISASTER_EVIL_DAVE) || !finished(RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE)
			|| !finished(RECIPE_FOR_DISASTER_SIR_AMIK_VARZE) || !finished(RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR)
			|| !finished(RECIPE_FOR_DISASTER_FINALE))
			? new FeastRescueProgress(client, player, this::ownedQuantity) : null;
		north = members && !finished(SECRETS_OF_THE_NORTH)
			? new SecretsNorthProgress(client, player, stages.get(SECRETS_OF_THE_NORTH), items, this::owns,
				hazeelValves, raftDenied, finished(MAKING_FRIENDS_WITH_MY_ARM)) : null;
		deathGarden = members && !finished(THE_GARDEN_OF_DEATH)
			? new GardenDeathProgress(player, stages.get(THE_GARDEN_OF_DEATH), items, this::owns) : null;
		giantDwarf = members ? new GiantDwarfProgress(client, stages.get(THE_GIANT_DWARF), finished(THE_GIANT_DWARF),
			client.getVarpValue(com.questhelper.questinfo.QuestVarPlayer.QUEST_THE_KNIGHTS_SWORD.getId()) >= 3, this::owns, player) : null;
		bloodMoon = members ? new BloodMoonProgress(client, stages.get(THE_BLOOD_MOON_RISES), this::owns) : null;
		wantedRopePlaced = members && client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE) == 1;
		var returnedClues = new java.util.HashSet<Integer>();
		if (members && stages.get(KINGS_RANSOM) == 10)
		{
			Map.of(ItemID.KR_CLUE_NOTE, VarbitID.KR_CLUE_NOTE, ItemID.KR_CLUE_FORM, VarbitID.KR_CLUE_FORM,
				ItemID.KR_CLUE_ARMOUR, VarbitID.KR_CLUE_ARMOUR).forEach((item, flag) -> {
					if (client.getVarbitValue(flag) == 1) returnedClues.add(item);
				});
		}
		ransomCluesGiven = Set.copyOf(returnedClues);
		dragon = new DragonProgress(client, stages.get(DRAGON_SLAYER_I));
		arrav = states.get(SHIELD_OF_ARRAV_PHOENIX_GANG) == FINISHED ? null : new ArravProgress(client);
		heroes = members && states.get(HEROES_QUEST) != FINISHED
			? new HeroesProgress(client, player, stages.get(HEROES_QUEST), this::owns, dustyKeyOnRing) : null;
		crest = members && states.get(FAMILY_CREST) != FINISHED ? new CrestProgress(this::available) : null;
		legends = members && states.get(LEGENDS_QUEST) != FINISHED
			? new LegendsProgress(stages.get(LEGENDS_QUEST), player, this::owns, legendsEvidence) : null;
		cats = members ? new CatQuestProgress(client, this::owns, stages.get(ICTHLARINS_LITTLE_HELPER),
			stages.get(A_TAIL_OF_TWO_CATS), finished(ICTHLARINS_LITTLE_HELPER)) : null;
		ava = members ? new AnimalMagnetismProgress(stages.get(ANIMAL_MAGNETISM), this::available) : null;
		digsite = members && !finished(THE_DIG_SITE) ? new DigsiteProgress(client, stages.get(THE_DIG_SITE), this::owns) : null;
		boneVoyage = members && !finished(BONE_VOYAGE) ? new BoneVoyageProgress(client, stages.get(BONE_VOYAGE), this::owns) : null;
		museum = members ? new MuseumProgress(client, boneVoyage != null) : null;
		fremennik = members && !finished(THE_FREMENNIK_TRIALS)
			? new FremennikProgress(client, fremennikEvidence, stages.get(THE_FREMENNIK_TRIALS), this::owns) : null;
		lunar = members && !finished(LUNAR_DIPLOMACY)
			? new LunarProgress(client, stages.get(LUNAR_DIPLOMACY),
				id -> available(id) + (items != null && items.equipment.stream().anyMatch(stack -> stack.itemId == id) ? 1 : 0), player) : null;
		boolean helpingCompanions = stages.getOrDefault(SCRAMBLED, 0) == 14;
		scrambledNezketi = helpingCompanions ? client.getVarbitValue(VarbitID.SCRAMBLED_KINGS_MAN_1) : 0;
		scrambledKauayotl = helpingCompanions ? client.getVarbitValue(VarbitID.SCRAMBLED_KINGS_MAN_2) : 0;
		scrambledAcatzin = helpingCompanions ? client.getVarbitValue(VarbitID.SCRAMBLED_KINGS_MAN_3) : 0;
		boolean dreamFinished = finished(DREAM_MENTOR);
		dream = members && (!dreamFinished || client.getVarbitValue(VarbitID.DREAM_LAMPUSED) == 0 && items != null)
			? new DreamMentorProgress(client, dreamFinished ? 28 : stages.get(DREAM_MENTOR), player, this::owns,
				finished(LUNAR_DIPLOMACY), items != null) : null;
		dragonTwo = members && !finished(DRAGON_SLAYER_II)
			? new DragonSlayerTwoProgress(client, stages.get(DRAGON_SLAYER_II), items, this::owns, player) : null;
		fenkenstrain = members && !finished(CREATURE_OF_FENKENSTRAIN)
			? new FenkenstrainProgress(client, this::owns, stages.get(CREATURE_OF_FENKENSTRAIN)) : null;
		ragExperimentAccess = members && (finished(CREATURE_OF_FENKENSTRAIN)
			|| FenkenstrainProgress.inCave(player) || fenkenstrain != null && fenkenstrain.memorialOpen);
		lostTribe = members && !finished(THE_LOST_TRIBE)
			? new LostTribeProgress(client, this::owns, stages.get(THE_LOST_TRIBE)) : null;
		dorgeshuun = members && !finished(DEATH_TO_THE_DORGESHUUN)
			? new DorgeshuunProgress(client, items, this::owns, stages.get(DEATH_TO_THE_DORGESHUUN), player,
				finished(TEARS_OF_GUTHIX)) : null;
		tears = members && !finished(TEARS_OF_GUTHIX)
			? new TearsProgress(client, this::owns, stages.get(TEARS_OF_GUTHIX), player) : null;
		guthix = members && !finished(WHILE_GUTHIX_SLEEPS)
			? new GuthixProgress(client, stages.get(WHILE_GUTHIX_SLEEPS), player, items, this::owns,
				tears == null ? new TearsProgress(client, this::owns, 0, player) : tears)
			: null;
		garden = members && !finished(GARDEN_OF_TRANQUILLITY)
			? new GardenProgress(client, items, this::owns, player, stages.get(GARDEN_OF_TRANQUILLITY),
				THE_GREAT_BRAIN_ROBBERY.getState(client) == FINISHED || THE_GREAT_BRAIN_ROBBERY.getVar(client) >= 70) : null;
		demonSlayer = new DemonSlayerProgress(client, this::owns,
			finished(DEMON_SLAYER) ? DEMON_SLAYER.getVar(client) : stages.get(DEMON_SLAYER), finished(DEMON_SLAYER));
		ikov = members && !finished(TEMPLE_OF_IKOV)
			? new IkovProgress(client, items, this::owns, stages.get(TEMPLE_OF_IKOV), player) : null;
		for (Definition quest : activeQuests)
		{
			for (Stop prerequisite : quest.prerequisites)
			{
				states.computeIfAbsent(prerequisite.quest, key -> key.getState(client));
			}
		}
		for (Skill skill : List.of(AGILITY, COOKING, CRAFTING, FARMING, FLETCHING, HERBLORE, RANGED, SMITHING, WOODCUTTING))
		{
			currentLevels.put(skill, client.getBoostedSkillLevel(skill));
			// Checkpoint gates compare base levels and XP after a boosted level falls short.
			levels.computeIfAbsent(skill, client::getRealSkillLevel);
			xp.computeIfAbsent(skill, client::getSkillExperience);
		}
		if (members && !finished(BIG_CHOMPY_BIRD_HUNTING))
		{
			for (Skill skill : List.of(FLETCHING, RANGED, COOKING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (members && !finished(UNDERGROUND_PASS))
		{
			levels.computeIfAbsent(RANGED, client::getRealSkillLevel);
			xp.computeIfAbsent(RANGED, client::getSkillExperience);
		}
		if (grim != null || taiTrio != null)
		{
			for (Skill skill : List.of(AGILITY, COOKING, FARMING, FISHING, HERBLORE, THIEVING, WOODCUTTING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (elid != null)
		{
			for (Skill skill : List.of(MINING, THIEVING, MAGIC, RANGED))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (journey != null || grandTreeFlightDue)
		{
			for (Skill skill : List.of(FIREMAKING, FARMING, CRAFTING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (watchtower != null)
		{
			for (Skill skill : List.of(AGILITY, THIEVING, HERBLORE, MAGIC, MINING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (eaglesPeak != null)
		{
			levels.computeIfAbsent(HUNTER, client::getRealSkillLevel);
			currentLevels.computeIfAbsent(HUNTER, client::getBoostedSkillLevel);
			xp.computeIfAbsent(HUNTER, client::getSkillExperience);
		}
		if (witchaven != null)
		{
			for (Skill skill : List.of(FIREMAKING, CRAFTING, RUNECRAFT, SLAYER, THIEVING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (hauntedMine != null || mortton != null)
		{
			for (Skill skill : List.of(CRAFTING, HERBLORE, FIREMAKING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (elementalWorkshop != null)
		{
			for (Skill skill : List.of(MINING, SMITHING, CRAFTING, MAGIC))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (ragSecond != null || miscellania != null || mountainDaughter != null)
		{
			for (Skill skill : List.of(AGILITY, DEFENCE, SLAYER))
			{
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (fremennikIsles != null)
		{
			for (Skill skill : List.of(CONSTRUCTION, CRAFTING, WOODCUTTING))
			{
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (fremennikExiles != null)
		{
			currentLevels.computeIfAbsent(MINING, client::getBoostedSkillLevel);
			levels.computeIfAbsent(MINING, client::getRealSkillLevel);
			xp.computeIfAbsent(MINING, client::getSkillExperience);
		}
		if (olaf != null)
		{
			for (Skill skill : List.of(FIREMAKING, WOODCUTTING))
			{
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (crest != null || legends != null || digsite != null || fenkenstrain != null || lostTribe != null
			|| dorgeshuun != null || tears != null || ikov != null || myreque != null || defender != null)
		{
			for (Skill skill : List.of(AGILITY, CONSTRUCTION, CRAFTING, HERBLORE, MAGIC, MINING, PRAYER, SMITHING, STRENGTH, THIEVING, WOODCUTTING))
			{
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (betweenRock != null && !finished(BETWEEN_A_ROCK))
		{
			currentLevels.computeIfAbsent(DEFENCE, client::getBoostedSkillLevel);
			levels.computeIfAbsent(DEFENCE, client::getRealSkillLevel);
			xp.computeIfAbsent(DEFENCE, client::getSkillExperience);
		}
		if (forgettable != null)
		{
			for (Skill skill : List.of(FARMING, COOKING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (tears != null || giantDwarf != null || feastRescue != null)
		{
			currentLevels.computeIfAbsent(FIREMAKING, client::getBoostedSkillLevel);
			levels.computeIfAbsent(FIREMAKING, client::getRealSkillLevel);
			xp.computeIfAbsent(FIREMAKING, client::getSkillExperience);
		}
		if (guthix != null)
		{
			for (Skill skill : List.of(ATTACK, STRENGTH, CRAFTING, FIREMAKING, SMITHING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (tourist != null || devious != null)
		{
			for (Skill skill : List.of(FLETCHING, SMITHING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (devious != null)
		{
			levels.computeIfAbsent(RUNECRAFT, client::getRealSkillLevel);
			xp.computeIfAbsent(RUNECRAFT, client::getSkillExperience);
		}
		if (curse != null)
		{
			levels.computeIfAbsent(PRAYER, client::getRealSkillLevel);
			xp.computeIfAbsent(PRAYER, client::getSkillExperience);
		}
		if (lighthouse != null || members && !finished(GHOSTS_AHOY))
		{
			levels.computeIfAbsent(AGILITY, client::getRealSkillLevel);
			currentLevels.computeIfAbsent(AGILITY, client::getBoostedSkillLevel);
			xp.computeIfAbsent(AGILITY, client::getSkillExperience);
		}
		if (members && !finished(GHOSTS_AHOY))
		{
			levels.computeIfAbsent(COOKING, client::getRealSkillLevel);
			xp.computeIfAbsent(COOKING, client::getSkillExperience);
		}
		if (feastRescue != null)
		{
			levels.computeIfAbsent(COOKING, client::getRealSkillLevel);
			currentLevels.computeIfAbsent(COOKING, client::getBoostedSkillLevel);
			xp.computeIfAbsent(COOKING, client::getSkillExperience);
			levels.computeIfAbsent(CRAFTING, client::getRealSkillLevel);
			xp.computeIfAbsent(CRAFTING, client::getSkillExperience);
			levels.computeIfAbsent(RANGED, client::getRealSkillLevel);
			xp.computeIfAbsent(RANGED, client::getSkillExperience);
			levels.computeIfAbsent(AGILITY, client::getRealSkillLevel);
			xp.computeIfAbsent(AGILITY, client::getSkillExperience);
			levels.computeIfAbsent(WOODCUTTING, client::getRealSkillLevel);
			xp.computeIfAbsent(WOODCUTTING, client::getSkillExperience);
		}
		if (members && !finished(SKIPPY_AND_THE_MOGRES))
		{
			levels.computeIfAbsent(COOKING, client::getRealSkillLevel);
			xp.computeIfAbsent(COOKING, client::getSkillExperience);
		}
		if (!finished(THE_KNIGHTS_SWORD))
		{
			levels.computeIfAbsent(MINING, client::getRealSkillLevel);
			currentLevels.computeIfAbsent(MINING, client::getBoostedSkillLevel);
			xp.computeIfAbsent(MINING, client::getSkillExperience);
		}
		if (rumDeal != null)
		{
			for (Skill skill : List.of(CRAFTING, FARMING, FISHING, PRAYER))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (cabinFever != null)
		{
			for (Skill skill : List.of(AGILITY, CRAFTING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (brainRobbery != null)
		{
			for (Skill skill : List.of(CONSTRUCTION, CRAFTING, PRAYER))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (uzer != null)
		{
			for (Skill skill : List.of(CRAFTING, THIEVING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (enakhra != null)
		{
			for (Skill skill : List.of(CRAFTING, MAGIC, PRAYER))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (weiss != null)
		{
			for (Skill skill : List.of(FIREMAKING, AGILITY, MINING, CONSTRUCTION))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (coldWar != null)
		{
			for (Skill skill : List.of(HUNTER, AGILITY, CRAFTING, CONSTRUCTION, THIEVING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (swan != null)
		{
			for (Skill skill : List.of(MAGIC, COOKING, FISHING, SMITHING, FIREMAKING, CRAFTING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (myArm != null)
		{
			for (Skill skill : List.of(FARMING, WOODCUTTING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		if (ancient != null)
		{
			for (Skill skill : List.of(MAGIC, THIEVING, SLAYER, FIREMAKING))
			{
				levels.computeIfAbsent(skill, client::getRealSkillLevel);
				currentLevels.computeIfAbsent(skill, client::getBoostedSkillLevel);
				xp.computeIfAbsent(skill, client::getSkillExperience);
			}
		}
		morytania = members ? new MorytaniaRoute(client, items, player, states) : null;
		barrows = members && (!finished(HIS_FAITHFUL_SERVANTS) || owns(ItemID.HFS_REWARD_LAMP) || owns(ItemID.BARROWS_MAP))
			? new BarrowsProgress(client, player, stages.get(HIS_FAITHFUL_SERVANTS), items, this::owns, barrowsTunnel, hasSalvePassage()) : null;
		mourning = members ? new MourningProgress(client, config, this::owns) : null;
		song = members ? new SongProgress(client, stages.get(SONG_OF_THE_ELVES)) : null;
		elves = new ElfTravel(members, finished(PLAGUE_CITY), finished(REGICIDE), finished(SONG_OF_THE_ELVES),
			song != null && !song.lletyaBattle(), items, currentLevels.get(AGILITY));
		regicideRecipeKnown = members && client.getVarbitValue(VarbitID.REGICIDE_READ_BOOK) == 1
			&& client.getVarbitValue(VarbitID.REGICIDE_FUSE_CHAT) == 1
			&& client.getVarbitValue(VarbitID.REGICIDE_BARREL_CHAT) == 1
			&& client.getVarbitValue(VarbitID.REGICIDE_SULPHUR_CHAT) == 1
			&& client.getVarbitValue(VarbitID.REGICIDE_QUICKLIME_CHAT) == 1
			&& client.getVarbitValue(VarbitID.REGICIDE_NAPHTHA_CHAT) == 1;
		regicideStillLoaded = members && client.getVarbitValue(VarbitID.REGICIDE_HAD_TAR) == 1;
		regicideRabbitGiven = members && client.getVarbitValue(VarbitID.REGICIDE_GIVEN_RABBIT) == 1;
		biohazardFreeRobes = members && client.getVarbitValue(VarbitID.BIOHAZARD_FREE_CLOTHES) == 0;
		freedEadgar = members && client.getVarbitValue(VarbitID.TROLL_FREED_EADGAR) == 1;
		fairyPermission = members && (finished(FAIRYTALE_II__CURE_A_QUEEN) || client.getVarbitValue(VarbitID.FAIRYRING_PERMISSION) >= 2);
		diaryFairyTravel = members && client.getVarbitValue(VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE) == 1;
		// A fully enchanted lunar staff can exist before the Oneiromancer lets the player equip it.
		boolean lunarStaffReady = members && (client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN) >= 155
			|| items != null && items.equipment.stream().anyMatch(stack -> stack.itemId == ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF));
		usableFairyStaves = ItemCollections.FAIRY_STAFF.getItems().stream()
			.filter(id -> id != ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF || lunarStaffReady)
			.collect(java.util.stream.Collectors.toList());
		certificateExamined = members && client.getVarbitValue(VarbitID.FAIRY2_CERTIFICUTE_EXAMINED) == 1;
		fairySignRead = members && client.getVarbitValue(VarbitID.FAIRY2_SIGN_READ) >= 4;
		fairyIngredients = stages.getOrDefault(FAIRYTALE_I__GROWING_PAINS, 0) == 60
			? MaligniusItem.assigned(client) : List.of();
		thieving = client.getRealSkillLevel(THIEVING);
		visitedKourend = members && QuestHelperQuest.CLIENT_OF_KOUREND.getState(client) != NOT_STARTED;
		canUseAntiqueLamp = members && items != null && items.carried(ItemID.TWOCATS_REWARDLAMP) > 0
			&& java.util.Arrays.stream(Skill.values()).anyMatch(skill -> client.getRealSkillLevel(skill) >= 30);
		canCastTrollheim = finished(EADGARS_RUSE) && client.getBoostedSkillLevel(MAGIC) >= 61
			&& client.getVarbitValue(VarbitID.SPELLBOOK) == 0 && items != null
			&& items.carried(ItemID.FIRERUNE) >= 2 && items.carried(ItemID.LAWRUNE) >= 2;
		custodiaWallDone = states.get(SHADOWS_OF_CUSTODIA) == IN_PROGRESS && client.getVarbitValue(VarbitID.SOC_WALL_STATE) == 3;
		custodiaBowsDone = states.get(SHADOWS_OF_CUSTODIA) == IN_PROGRESS && client.getVarbitValue(VarbitID.SOC_BOWSMADE) == 2;
		camTorumLanding = members && client.getVarbitValue(VarbitID.QUETZAL_CAMTORUM) == 4;
		poisonWasteTree = finished(THE_PATH_OF_GLOUPHRIE) || stages.getOrDefault(THE_PATH_OF_GLOUPHRIE, 0) >= 38;
		var held = new EnumMap<Skill, Integer>(Skill.class);
		if (finished(THE_PATH_OF_GLOUPHRIE) && items != null)
		{
			PATH_LAMP_IDS.forEach((skill, id) -> {
				if (items.carried(id) > 0)
				{
					held.put(skill, PATH_LAMP_XP.get(skill));
				}
			});
		}
		heldPathLamps = Map.copyOf(held);
		mining = client.getRealSkillLevel(MINING);
		ranged = client.getRealSkillLevel(RANGED);
	}

	static boolean supports(Stop stop)
	{
		return QUESTS.stream().anyMatch(definition -> definition.quest == stop.quest);
	}

	static boolean inventoryAction(Stop stop)
	{
		return stop == GD_JOURNAL || stop == GD_FINISH || stop == HFS_LAMP || stop == HFS_MAP || stop == DT2_V_DRINK || stop == DT2_LAMPS
			|| stop == RFO_DIRTY || stop == RFD_F_LAMP || stop == RFD_M_PREP || stop == RFD_M_STRING
			|| stop == RFD_A_MILK || stop == RFD_A_CORN || stop == RFD_A_POD || stop == RFD_A_MIX_EGG || stop == RFD_A_CINNAMON
			|| stop == RFD_S_BALLOON || stop == SKIP_WATER || stop == SKIP_MILK || stop == SKIP_CURE
			|| stop == PTR_READ || stop == BRA_READ || stop == BRA_LAMP || stop == RAG3_PRAYER || stop == RAG3_SLAYER
			|| stop == GY_READ || stop == GY_CARVE || stop == GY_ESSENCE || stop == GY_EVAC || stop == GY_LAMP
			|| stop == THR_PEN || stop == ROY_DIARY || stop == MD_PEEL
			|| stop == GLM_READ_LETTER || stop == GLM_READ_NOTES || stop == GLM_INK || stop == GLM_QUILL || stop == GLM_PROGRAM || stop == STORM_DYE
			|| stop == NORTH_READ || stop == NORTH_JEWEL || stop == NORTH_KEY || stop == WEISS_NOTES
			|| stop == COLD_BONGOS || stop == SWAN_SEAL || stop == ARM_MANUAL || stop == DEV_STRING || stop == DEV_ILLUMINATE
			|| stop == SLICE_RECHARGE || stop == ROCK_READ_BOOK || stop == ROCK_BASE_PLAN
			|| ForgettableProgress.isWait(stop) || stop == GIANT_GEMS || stop == BLOOD_JOURNAL || stop == BLOOD_TOME
			|| stop == NIGHT_READ_NOTE || stop == NIGHT_LAMPS || stop == SIN_TOME || stop == HOPE_TOME || stop == HALLOW_TOME || stop == PATH_LAMPS || stop == FAVOUR_LAMPS || stop == ERNEST_LAMP || stop == ROMEO_LAMP || stop == KR_LAMP
			|| stop == DEMON_LAMPS || stop == ALI_DYE || stop == CT_READ || stop == CT_LAMP || stop == CT_IGNITE
			|| stop == BCS_READ_MESSAGE || stop == BCS_READ_TABLET || stop == BCS_OPEN_CHEST
			|| stop == ELID_SEW_TOP || stop == ELID_SEW_BOTTOM || stop == ELID_SOLE
			|| stop == EJ_STRUCTURE || stop == EJ_CANDLE || stop == EJ_WAIT_TREE || stop == EJ_WAIT_BRANCHES
			|| stop == WT_MIX || stop == WT_SCROLL || stop == MM2_LEMON || stop == MM2_GRAPES
			|| stop == EP_READ || stop == AFL_MOUSE || stop == AFL_MIX
			|| stop == EW1_READ || stop == EW1_SLASH || stop == EW2_READ || stop == EW2_SCROLL || stop == CW_JOURNAL
			|| stop == SEA_DRY || stop == SEA_LIGHT || stop == SM_PASTE || stop == SM_SHAPE || stop == ZOG_BACKPACK
			|| stop == TT_BANDAGE
			|| stop == CA_FILL || stop == CA_SIGN || stop == CQ_INSTRUMENT || stop == PT_STOUT
			|| stop == MOR_READ || stop == MOR_BREW || stop == MOR_PYRE_LOG || stop == SHF_STRIP
			|| stop == DAD_CRATE || stop == RUFF_SEW || stop == BAW_EQUIP || stop == BAW_DARTS
			|| stop == MYS_READ_LIBRARY || stop == MYS_READ_GARDEN || stop == MYS_READ_KITCHEN
			|| stop == FFG_CORE || stop == FFG_EXTRACT || stop == FFG_LETTER || stop == GRIM_BREW || stop == TRIO_JOURNAL
			|| stop == TRIO_SPEAR || stop == TRIO_SANDWICH || stop == TRIO_BANANA
			|| stop == MBA_LAMPS
			|| stop == LEAF_EAT || stop == LEAF_WATER || stop == LEAF_MIX || stop == LEAF_LAMP
			|| stop == ANTI_NOTES || stop == MILK_LAMP
			|| stop == OBS_MAKE_LENS || stop == RAT_DIRECTIONS || stop == RAT_MIX_CHEESE || stop == RAT_WEEDS || stop == RAT_LIGHT
			|| stop == DEATH_IOU || stop == ROMANCE_WAX || stop == LC_STAFF || stop == FT2_POTION || stop == FT2_LAMP
			|| stop == PL_SCROLL || stop == REG_ASSEMBLE || stop == ARRAV_COMBINE || stop == HE_OIL || stop == HE_COOK
			|| stop == FC_ASSEMBLE || stop == LG_BREW || stop == TC_WAIT || stop == TC_PRESENT || stop == TC_LAMP || stop == AN_CONTAINER
			|| stop == FR_SHAPE || stop == FR_STRING || stop == LD_LANTERN || stop == DM_POTION || stop == DM_LAMP;
	}

	static boolean plannerGuidance(Stop stop)
	{
		return stop == MIZGOG_BEADS || stop == HFS_EXIT || stop == HFS_EXIT_EARLY || stop == GD_SECATEURS || stop == DT2_BOOK || stop == HFD_BOOK
			|| stop == CW_WATER || stop == CW_WHITE || stop == SM_RETURN
			|| stop == TT_SHELLS || stop == TT_SCUTES || stop == TT_LOGS || ConchProgress.work(stop) != null
			|| stop == RR_DISEMBARK || stop == RR_ZENITH_REPORT
			|| stop == PT_STOUT_BOARD || stop == PT_TROLL
			|| stop == HMI_CHISEL || stop == MOR_OIL_SUPPLY || stop == MOR_BURN
			|| stop == DAD_LOGS || stop == DAD_MILL || stop == RUFF_RECOVER_DOG || stop == BAW_SNARES
			|| stop == MYS_BOARD || stop == CORS_SAIL || stop == CORS_SPADE || stop == CORS_TINDERBOX
			|| stop == CORS_ITHOI || stop == CORS_ARSEN || stop == CORS_COLIN || stop == CORS_GNOCCI || stop == CORS_RELIC
			|| stop == CORS_TESS || stop == CORS_DOLL || stop == CORS_TELESCOPE
			|| stop == CORS_DOLL_REPORT || stop == CORS_RELIC_REPORT || stop == CORS_TELESCOPE_REPORT
			|| stop == FDR_RECOVER || stop == FEN_MEMORIAL || stop == REST_AMULET
			|| stop == FFG_TOOLS || stop == TRIO_JOURNAL || stop == TRIO_FURNACE || stop == TRIO_FISH
			|| stop == GA_FLOUR || stop == GA_CLAY || stop == GA_PLANKS || stop == GA_EXIT
			|| stop == LEAF_CONTRACT || stop == LEAF_CONTRACT_WORK || stop == LEAF_CONTRACT_TURN
			|| stop == LEAF_REPLACE_SPIES || stop == MILK_REPLACE || stop == MILK_CLAIM
			|| stop == OBS_GATE || stop == SCR_CAGE || stop == SCR_KEY_SHOP || stop == SCR_MONASTERY || stop == SCR_OUTPOST
			|| stop == RAT_CAT || stop == RAT_AMULET || stop == RAT_POISON_CELLAR || stop == RAT_SEWER
			|| stop == TOT_SEWER_EXIT || stop == TOT_EXIT || stop == MONK_DEN_EXIT
			|| stop == MD_LEAVE || stop == MD_STONES || stop == FI_SPLIT || stop == FI_HIDES || stop == FI_MAKE_SHIELD
			|| stop == FX_KEGS || stop == FX_RASOLO || stop == FX_SEAL
			|| stop == GY_CLAIM || stop == ALI_YELLOW || stop == ALI_KEY_EDGE
			|| stop == CT_REPLACE_LAMP || stop == BCS_COMMUNE || stop == BCS_CIRCLET || stop == BCS_PARTISAN
			|| JourneyProgress.atTree(stop) || stop == EJ_BUY_BRANCHES || stop == EJ_WAIT_TREE || stop == EJ_WAIT_BRANCHES
			|| stop == WT_NIGHTSHADE
			|| stop == BC_REPLACE || stop == RFO_NEWT || stop == RFO_ALE || stop == RFO_TOMATO
			|| stop == RFO_FRUIT || stop == RFO_ASHES
			|| stop == RFD_M_AMULET_PARTS || stop == RFD_M_ENCHANT || stop == RFD_M_FLAME
			|| stop == RFD_M_STRING || stop == RFD_M_TALISMAN || stop == RFD_M_FIRST_DISGUISE || stop == RFD_M_DISGUISES
			|| stop == ROV_PEBBLE
			|| stop == GLM_FEATHER || stop == STORM_REPLACE || stop == STORM_MUSHROOM || stop == STORM_GATHER_SIGILS
			|| SecretsNorthProgress.atValve(stop) || stop == NORTH_KEY_REPLACE
			|| stop == WEISS_WRECK || stop == WEISS_CAVE_RETURN || stop == COLD_COWBELL || stop == SWAN_APRON || stop == SWAN_POTTERY || stop == SWAN_REPLACE_SEEDS
			|| stop == ARM_FAVOUR || stop == ARM_MACHETE || stop == ARM_BOOTS || stop == ARM_SAUCE
			|| stop == ARM_DUNG_DESERT || stop == ARM_DUNG_CAMEL || stop == ARM_TUBERS_REPLACE
			|| stop == GSH_LEG || stop == CURSE_RING || stop == CURSE_AMULET || stop == CURSE_SAIL || stop == CURSE_RETURN || stop == CURSE_RECLAIM
			|| stop == DEV_POUCH || stop == DEV_GUARDIAN || stop == DEV_REPAIR || stop == DEV_LEAVE || stop == DEV_RETURN
			|| stop == DT1_ETCHINGS || stop == DT1_BLOOD_SAIL || stop == DT1_BLOOD_RETURN || stop == DT1_ICE_BOOTS || stop == DT1_SMOKE_SPELLBOOK
			|| stop == FEUD_GEAR || stop == FEUD_LOCAL_GEAR || stop == FEUD_DISGUISE || stop == TOUR_RECOVER_KEY || stop == TOUR_RECOVER_GATE
			|| stop == TOUR_PRISON_WORK
			|| stop == WGS_STANDARD
			|| stop == WGS_LANTERN_SAPPHIRE || stop == WGS_LANTERN_OIL || stop == WGS_LANTERN_LIGHT
			|| stop == SAND_ENTRANA || stop == SAND_RETURN || stop == SAND_RECOVER_ORB || stop == SAND_RECOVER_SERUM
			|| stop == COA_RECOVER_JAR || stop == DOV_SHIELD || stop == DOV_DREAM
			|| stop == WLB_FOLDER || stop == WLB_FILE || stop == WLB_WAND || stop == WLB_REPLACE_RING
			|| stop == WLB_TUNNEL || stop == WLB_RIFT || stop == WLB_ABYSS || stop == WLB_RUINS || stop == WLB_MAZE
			|| stop == LOTG_POTION || stop == SLICE_RECHARGE || stop == SLICE_TOOLS || stop == SLICE_MACE_RECOVERY
			|| stop == ROCK_LORE_RECOVERY || stop == ROCK_REMAKE_HELMET || stop == ROCK_MOULD || stop == ROCK_CANNONBALL
			|| stop == ROCK_READ_BOOK || ForgettableProgress.isWait(stop) || stop == FORGET_WOLF_OUT || stop == FORGET_WOLF_BACK
			|| stop == FORGET_KHORVAK || stop == FORGET_GAUSS || stop == FORGET_SEED_RECOVERY
			|| stop == FORGET_HOPS_RECOVERY || stop == FORGET_CLEAR_VAT || stop == FORGET_DRAW || stop == FORGET_STOUT_RECOVERY
			|| stop == GIANT_GEMS || stop == GIANT_ORDERS || stop == GIANT_SUPPORT
			|| stop == FISHCON_PASS || stop == FISHCON_TROPHY || stop == FISHCON_ROD || stop == FISHCON_ENTER
			|| stop == BLOOD_JOURNAL || stop == BLOOD_TOME || stop == BLOOD_IVAN
			|| stop == NIGHT_READ_NOTE || stop == NIGHT_LAMPS || stop == NIGHT_RECOGNISE_CLEAR || stop == NIGHT_RAID || stop == NIGHT_RAID_CONTINUE
			|| stop == NIGHT_SPECTATE || stop == NIGHT_CHEST || stop == NIGHT_MAIDEN || stop == NIGHT_BLOAT || stop == NIGHT_NYLOCAS
			|| stop == NIGHT_SOTETSEG || stop == NIGHT_XARPUS || stop == NIGHT_VERZIK
			|| stop == SIN_TOME || stop == HOPE_WATER || stop == HOPE_RECLAIM_ROD || stop == HOPE_TOME
			|| stop == HALLOW_TOME || stop == HALLOW_RECOVER_LETTER || stop == HALLOW_RECOVER_SEALED
			|| stop == WANTED_RECLAIM || stop == IC_CAT || stop == TC_CAT || stop == TC_REPLACE || stop == TC_REENCHANT || stop == AN_ECTO
			|| stop == BV_KUDOS_HISTORY || stop == BV_KUDOS_QUIZ || stop == BV_KUDOS_REWARD || stop == BV_KUDOS_FINDS
			|| stop == FR_SYNC || stop == FR_SHAPE || stop == FR_STRING
			|| stop == LD_SEAL || stop == LD_TAR || stop == LD_OIL || stop == LD_LANTERN
			|| stop == LD_YAGA || stop == LD_TOOTH || stop == LD_BAR || stop == LD_HELM || stop == LD_CLOTHES
			|| stop == DM_SEAL || stop == DM_GOUTWEED || stop == DM_ONEIRO || stop == DM_POTION || stop == DM_RECLAIM || stop == DM_LAMP
			|| stop == D2_OTTO || stop == D2_HERB || stop == DORG_ROBES || stop == DORG_BUY
			|| stop == TOG_LENS
			|| stop == TOG_OIL || stop == TOG_LIGHT || stop == GOT_REPLACE_RING || stop == GOT_CURE_MARIGOLD
			|| stop == GOT_CURE_ONIONS || stop == GOT_CURE_CABBAGES || stop == IKOV_LIGHTEN || stop == IKOV_PENDANT
			|| stop == DEMON_CLAIM;
	}

	static Map<Skill, Integer> rewards(QuestHelperQuest quest)
	{
		return definition(quest).rewards;
	}

	static Map<Skill, Integer> completionRewards(Stop handIn)
	{
		return OTHER_ROUTE_REWARDS.getOrDefault(handIn, Map.of());
	}

	static Map<QuestHelperQuest, Map<Skill, Integer>> completionRewards()
	{
		var byQuest = new EnumMap<QuestHelperQuest, Map<Skill, Integer>>(QuestHelperQuest.class);
		QUESTS.forEach(definition -> byQuest.put(definition.quest, definition.rewards));
		OTHER_ROUTE_REWARDS.forEach((stop, reward) -> byQuest.put(stop.quest, reward));
		return Collections.unmodifiableMap(byQuest);
	}

	static Map<QuestHelperQuest, Set<Stop>> declaredPrerequisites()
	{
		var byQuest = new EnumMap<QuestHelperQuest, Set<Stop>>(QuestHelperQuest.class);
		QUESTS.forEach(definition -> byQuest.put(definition.quest, definition.prerequisites));
		return Collections.unmodifiableMap(byQuest);
	}

	TravelLeg pandemoniumRecovery(Stop stop)
	{
		return stop != null && stop.quest == PANDEMONIUM && pandemonium != null ? pandemonium.recovery(stop, player) : null;
	}

	static Map<Skill, Integer> requirements(QuestHelperQuest quest)
	{
		return definition(quest).levels;
	}

	private static Definition definition(QuestHelperQuest quest)
	{
		return QUESTS.stream().filter(definition -> definition.quest == quest).findFirst().orElseThrow();
	}

	boolean hasFreeAlKharidGate()
	{
		return finished(PRINCE_ALI_RESCUE) || stages.getOrDefault(PRINCE_ALI_RESCUE, 0) >= 100;
	}

	boolean finished(QuestHelperQuest quest)
	{
		return states.get(quest) == FINISHED;
	}

	/** The state read for this route, or null when the route does not cover the quest. */
	QuestState observedState(QuestHelperQuest quest)
	{
		return states.get(quest);
	}

	boolean needsDesertPass(Stop stop)
	{
		WorldPoint target = stop.quest == THE_GOLEM || stop.quest == SHADOW_OF_THE_STORM
			? UzerProgress.surface(stop.destination) : stop.quest == CONTACT ? ContactProgress.surface(stop.destination)
				: stop.quest == BENEATH_CURSED_SANDS ? CursedSandsProgress.surface(stop.destination)
				: stop.quest == SPIRITS_OF_THE_ELID ? ElidProgress.surface(stop.destination) : stop.destination;
		if (!desert.available || desert.freeEntry || !DesertTravel.outsideToDesert(player, target)) return false;
		var ring = FairyTravel.best(player, target, fairyTravel(Set.of()));
		var gate = desert.firstLeg(player, target, true);
		if (desert.isTeleport(gate) && (ring == null || gate.cost(player, target) <= ring.cost(player, target))) return false;
		return ring == null || !DesertTravel.inDesert(ring.arrival)
			|| gate != null && desert.cost(player, target, gate, true) <= ring.cost(player, target);
	}

	List<SkillGap> touristFutureGaps(int stage)
	{
		int availableXp = (stage == 27 ? 2 : 1) * TouristProgress.REWARD_XP;
		var gaps = new ArrayList<SkillGap>();
		for (var quest : activeQuests)
		{
			if (states.get(quest.quest) != NOT_STARTED) continue;
			for (var gate : quest.levels.entrySet())
			{
				Skill skill = gate.getKey();
				if (!TouristProgress.REWARD_SKILLS.contains(skill)) continue;
				int deficit = Experience.getXpForLevel(gate.getValue()) - xp.get(skill);
				if (deficit > 0 && deficit <= availableXp)
					gaps.add(new SkillGap(quest.skillGateStop(), skill, gate.getValue(), deficit));
			}
		}
		return gaps;
	}

	List<SkillGap> preferredRewardGaps(Set<Skill> preferredSkills)
	{
		var gaps = new ArrayList<SkillGap>();
		for (var quest : activeQuests)
		{
			if (states.get(quest.quest) != NOT_STARTED || quest.prerequisites.stream()
				.anyMatch(stop -> stop == PIP_BLESS ? !hasSalvePassage() : !finished(stop.quest)))
				continue;

			// A preferred reward can make progress on one requirement while the player still needs another skill.
			addPreferredRewardGaps(gaps, preferredSkills, quest.skillGateStop(), quest.levels);
			for (Stop stop : quest.stops)
				addPreferredRewardGaps(gaps, preferredSkills, stop, checkpointSkills(stop));
		}
		return gaps;
	}

	private void addPreferredRewardGaps(List<SkillGap> gaps, Set<Skill> preferredSkills, Stop stop,
		Map<Skill, Integer> requirements)
	{
		for (var gate : requirements.entrySet())
		{
			Skill skill = gate.getKey();
			if (!preferredSkills.contains(skill)) continue;

			int needed = Experience.getXpForLevel(gate.getValue()) - xp.get(skill);
			if (needed > 0)
				gaps.add(new SkillGap(stop, skill, gate.getValue(), needed));
		}
	}

	int progress(Stop stop)
	{
		return stages.get(stop.quest);
	}

	boolean wantedNeedsRope()
	{
		return !wantedRopePlaced && !TempleKnightProgress.isInterior(WANTED_SWAMP, player);
	}

	boolean neitiznotFerryUnlocked()
	{
		return finished(THE_FREMENNIK_ISLES) || stages.getOrDefault(THE_FREMENNIK_ISLES, 0) >= 50;
	}

	int lunarPassage()
	{
		return finished(LUNAR_DIPLOMACY) ? 185 : stages.getOrDefault(LUNAR_DIPLOMACY, 0);
	}

	boolean hasSalvePassage()
	{
		return morytania != null && morytania.salveOpen;
	}

	boolean hasDrakansMedallion()
	{
		return finished(A_TASTE_OF_HOPE) && items != null && (carries(ItemID.DRAKANS_MEDALLION)
			|| items.equipment.stream().anyMatch(stack -> stack.itemId == ItemID.DRAKANS_MEDALLION));
	}

	boolean hasChargedEctophial()
	{
		return morytania != null && morytania.chargedEctophial;
	}

	int aldarinFare()
	{
		return VarlamoreTravel.inAldarin(player) ? 20 : 40;
	}

	boolean lunarViaAbyss(Stop stop)
	{
		var altar = LunarProgress.altar(stop);
		return lunar != null && altar != null && finished(ENTER_THE_ABYSS)
			&& !altar.inside(player) && altar.access.stream().noneMatch(lunar::has);
	}

	int karamjaFare(Stop stop)
	{
		var crossing = KaramjaTravel.bestCrossing(player, stop.destination, finished(THE_GRAND_TREE));
		return crossing == null ? 0 : crossing.coins;
	}

	int karamjaFerryFare(Stop stop)
	{
		var ferry = KaramjaTravel.bestCrossing(player, stop.destination, finished(THE_GRAND_TREE));
		if (ferry == null || ferry.coins == 0) return 0;
		var ring = FairyTravel.best(player, stop.destination, fairyTravel(Set.of()));
		return ring != null && KaramjaTravel.island(ring.arrival) == KaramjaTravel.island(stop.destination)
			&& ring.cost(player, stop.destination) < ferry.cost(player, stop.destination) ? 0 : ferry.coins;
	}

	boolean inFirstFisherRealm()
	{
		return CamelotProgress.inFirstRealm(player);
	}

	boolean inWeiss()
	{
		return WeissProgress.inWeiss(player);
	}

	boolean inRestoredFisherRealm()
	{
		return CamelotProgress.inRestoredRealm(player);
	}

	boolean inRansomBasement()
	{
		return CamelotProgress.inFortressBasement(player);
	}

	boolean inCamelotFortress()
	{
		return CamelotProgress.inFortress(player);
	}

	boolean inDragonMaze()
	{
		return DragonProgress.inMaze(player);
	}

	private final List<SkillGap> checkpointSkillGaps = new ArrayList<>();

	boolean canScheduleYarloReward(Set<Stop> skipped)
	{
		return yarlo != null && yarlo.remaining().stream().noneMatch(skipped::contains);
	}

	HouseRoute.Plan extend(HouseRoute.Plan base, Set<Stop> skipped)
	{
		return extend(base, skipped, null);
	}

	HouseRoute.Plan extend(HouseRoute.Plan base, Set<Stop> skipped, HouseRoute houses)
	{
		checkpointSkillGaps.clear();
		checkpointSkillGaps.addAll(base.skillGaps);
		var chains = new ArrayList<>(base.chains);
		var blocked = new TreeMap<Stop, String>();
		blocked.putAll(base.blocked);
		var requires = new TreeMap<Stop, Set<Stop>>();
		requires.putAll(base.requires);
		var scheduledRewards = new LinkedHashMap<Stop, Map<Skill, Integer>>();
		OTHER_ROUTE_REWARDS.forEach((stop, reward) -> addProjected(chains, scheduledRewards, stop, reward));
		if (finished(DADDYS_HOME) && carries(ItemID.DADDYSHOME_REWARD))
			LumbridgeTrip.addRemaining(chains, List.of(DAD_CRATE), skipped);
		if (finished(THE_BLOOD_MOON_RISES) && carries(ItemID.MYQ6_XP_TOME))
			LumbridgeTrip.addRemaining(chains, List.of(BLOOD_TOME), skipped);
		if (theatre != null && finished(A_NIGHT_AT_THE_THEATRE) && !theatre.lampSkills.isEmpty())
			LumbridgeTrip.addRemaining(chains, List.of(NIGHT_LAMPS), skipped);
		if (finished(SINS_OF_THE_FATHER) && carries(ItemID.MYQ5_XP_TOME))
			LumbridgeTrip.addRemaining(chains, List.of(SIN_TOME), skipped);
		if (finished(A_TASTE_OF_HOPE) && carries(ItemID.MYQ4_XP_TOME))
			LumbridgeTrip.addRemaining(chains, List.of(HOPE_TOME), skipped);
		if (hallowvale != null && finished(DARKNESS_OF_HALLOWVALE) && hallowvale.chapters > 0)
			LumbridgeTrip.addRemaining(chains, List.of(HALLOW_TOME), skipped);
		if (!heldPathLamps.isEmpty() && !skipped.contains(PATH_LAMPS))
		{
			chains.add(List.of(PATH_LAMPS));
			scheduledRewards.put(PATH_LAMPS, heldPathLamps);
		}
		if (mudfootLamps) LumbridgeTrip.addRemaining(chains, List.of(MBA_LAMPS), skipped);
		if (leafLamp) LumbridgeTrip.addRemaining(chains, List.of(LEAF_LAMP), skipped);
		if (milkReward) LumbridgeTrip.addRemaining(chains, List.of(MILK_CLAIM), skipped);
		if (milkLamp) LumbridgeTrip.addRemaining(chains, List.of(MILK_LAMP), skipped);
		if (finished(ERNEST_THE_CHICKEN) && carries(ItemID.ERNEST_CHICKEN_LAMP))
		{
			LumbridgeTrip.addRemaining(chains, List.of(ERNEST_LAMP), skipped);
		}
		if (finished(ROMEO__JULIET) && carries(ItemID.RANDJ_LAMP))
		{
			LumbridgeTrip.addRemaining(chains, List.of(ROMEO_LAMP), skipped);
		}
		if (finished(DEMON_SLAYER))
		{
			if (demonSlayer.canClaimLamps && !skipped.contains(DEMON_CLAIM))
				LumbridgeTrip.addRemaining(chains, List.of(DEMON_CLAIM, DEMON_LAMPS), skipped);
			else if (owns(ItemID.DEMON_SLAYER_LAMP))
				LumbridgeTrip.addRemaining(chains, List.of(DEMON_LAMPS), skipped);
		}
		if (canUseAntiqueLamp)
		{
			// Fairytale II and A Tail of Two Cats use the same reward item and eligibility.
			LumbridgeTrip.addRemaining(chains, List.of(finished(A_TAIL_OF_TWO_CATS) ? TC_LAMP : FT2_LAMP), skipped);
		}
		if (finished(A_TAIL_OF_TWO_CATS) && owns(ItemID.TWOCATS_PRESENT))
		{
			LumbridgeTrip.addRemaining(chains, List.of(TC_PRESENT), skipped);
		}
		if (dream != null && finished(DREAM_MENTOR) && !dream.lampSpent)
		{
			if (owns(ItemID.DREAM_LANTERN)) LumbridgeTrip.addRemaining(chains, List.of(DM_LAMP), skipped);
			else LumbridgeTrip.addRemaining(chains, dream.needsSeal()
				? List.of(DM_SEAL, DM_RECLAIM) : List.of(DM_RECLAIM), skipped);
		}
		if (finished(KINGS_RANSOM) && carries(ItemID.KR_REWARD_LAMP))
		{
			LumbridgeTrip.addRemaining(chains, List.of(KR_LAMP), skipped);
		}
		if (finished(PLAGUE_CITY) && carries(ItemID.ARDOUGNESCROLL))
		{
			LumbridgeTrip.addRemaining(chains, List.of(PL_SCROLL), skipped);
		}
		if (morytania != null && finished(PRIEST_IN_PERIL) && !hasSalvePassage())
		{
			LumbridgeTrip.addRemaining(chains, List.of(PIP_BLESS), skipped);
			addProjected(chains, scheduledRewards, PIP_BLESS, Map.of());
		}

		var pending = new ArrayList<Definition>();
		Definition desertTreasure = null;
		if (museum != null && museum.remainingDisplays == 0 && !museum.quizRewardClaimed)
		{
			LumbridgeTrip.addRemaining(chains, List.of(BV_KUDOS_REWARD), skipped);
			addProjected(chains, scheduledRewards, BV_KUDOS_REWARD, Map.of(SLAYER, 1000, HUNTER, 1000));
		}
		for (Definition quest : activeQuests)
		{
			if (quest.quest == CURSE_OF_THE_EMPTY_LORD || quest.quest == THE_GENERALS_SHADOW) continue;
			if (quest.quest == DESERT_TREASURE && ancient != null)
			{
				desertTreasure = quest;
			}
			else if (quest.quest == WHILE_GUTHIX_SLEEPS && guthix != null || quest.quest == THE_TOURIST_TRAP && tourist != null
				|| quest.quest == DEVIOUS_MINDS && devious != null || quest.quest == MY_ARMS_BIG_ADVENTURE && myArm != null
				|| quest.quest == SWAN_SONG && swan != null || quest.quest == COLD_WAR && coldWar != null
				|| quest.quest == MAKING_FRIENDS_WITH_MY_ARM && weiss != null || quest.quest == ENAKHRAS_LAMENT && enakhra != null
				|| uzer != null && (quest.quest == THE_GOLEM || quest.quest == SHADOW_OF_THE_STORM)
				|| feastRescue != null && lateFeastGate(quest.quest) && !finished(quest.quest)
				|| quest.quest == SKIPPY_AND_THE_MOGRES && !finished(quest.quest)
				|| quest.quest == THE_KNIGHTS_SWORD && !finished(quest.quest) || quest.quest == RUM_DEAL && rumDeal != null
				|| quest.quest == BIG_CHOMPY_BIRD_HUNTING && !finished(quest.quest)
				|| (quest.quest == UNDERGROUND_PASS || quest.quest == REGICIDE) && !finished(quest.quest)
				|| quest.quest == CABIN_FEVER && cabinFever != null
				|| quest.quest == THE_GREAT_BRAIN_ROBBERY && brainRobbery != null
				|| quest.quest == THE_FREMENNIK_EXILES && fremennikExiles != null
				|| quest.quest == GHOSTS_AHOY && !finished(GHOSTS_AHOY)
				|| quest.quest == SHILO_VILLAGE && !finished(SHILO_VILLAGE)
				|| (quest.quest == LOST_CITY || quest.quest == FAIRYTALE_II__CURE_A_QUEEN) && !finished(quest.quest)
				|| dorgeshuun != null && quest.quest == DEATH_TO_THE_DORGESHUUN)
			{
				pending.add(quest);
			}
			else if (states.get(quest.quest) == IN_PROGRESS)
			{
				addChain(chains, blocked, requires, quest, remaining(quest), skipped, scheduledRewards);
				addRegionalProjection(chains, scheduledRewards, quest);
			}
			else if (states.get(quest.quest) == NOT_STARTED)
			{
				pending.add(quest);
			}
			else if (quest.quest == ONE_SMALL_FAVOUR && holdsFavourLamp())
			{
				LumbridgeTrip.addRemaining(chains, List.of(FAVOUR_LAMPS), skipped);
			}
			else if (quest.quest == HIS_FAITHFUL_SERVANTS && barrows != null)
			{
				LumbridgeTrip.addRemaining(chains, barrows.heldRewards(), skipped);
				addProjected(chains, scheduledRewards, HFS_LAMP, BarrowsProgress.LAMP_XP);
			}
			else if (quest.quest == DESERT_TREASURE_II && owns(ItemID.DT2_REWARD_LAMP))
			{
				LumbridgeTrip.addRemaining(chains, List.of(DT2_LAMPS), skipped);
			}
			else if (quest.quest == RECIPE_FOR_DISASTER_FINALE && owns(ItemID.HUNDRED_REWARDLAMP))
			{
				LumbridgeTrip.addRemaining(chains, List.of(RFD_F_LAMP), skipped);
			}
			else if (quest.quest == THE_GREAT_BRAIN_ROBBERY && owns(ItemID.BRAIN_BLESSED_LAMP))
			{
				LumbridgeTrip.addRemaining(chains, List.of(BRA_LAMP), skipped);
			}
			else if (quest.quest == RAG_AND_BONE_MAN_III)
			{
				for (Stop lamp : List.of(RAG3_PRAYER, RAG3_SLAYER))
				{
					if (!owns(RagThirdProgress.LAMPS.get(lamp))) continue;
					LumbridgeTrip.addRemaining(chains, List.of(lamp), skipped);
					addProjected(chains, scheduledRewards, lamp, Map.of(RagThirdProgress.lampSkill(lamp), RagThirdProgress.LAMP_XP));
				}
			}
			else if (quest.quest == WATCHTOWER && owns(ItemID.WATCHTOWERSPELL))
			{
				LumbridgeTrip.addRemaining(chains, List.of(WT_SCROLL), skipped);
			}
			else if (quest.quest == ENLIGHTENED_JOURNEY && grandTreeFlightDue)
			{
				addGrandTreeFlight(chains, blocked, requires, skipped, scheduledRewards);
			}
			else if (quest.quest == BENEATH_CURSED_SANDS && cursedSands != null)
			{
				for (Stop claim : cursedSands.outstandingRewards()) LumbridgeTrip.addRemaining(chains, List.of(claim), skipped);
			}
			else if (quest.quest == CONTACT && contact != null)
			{
				LumbridgeTrip.addRemaining(chains, contact.rewards(), skipped);
				addProjected(chains, scheduledRewards, CT_LAMP, Map.of(contact.lampSkill, contact.wishes * ContactProgress.LAMP_XP));
			}
			else if (quest.quest == THE_GRAVEYARD && graveyard != null)
			{
				if (skipped.contains(GY_CLAIM) && graveyard.carriedLamps > 0)
					LumbridgeTrip.addRemaining(chains, List.of(GY_LAMP), skipped);
				else LumbridgeTrip.addRemaining(chains, graveyard.rewards(), skipped);
			}
			else if (quest.quest == HORROR_FROM_THE_DEEP && owns(ItemID.HORROR_CASKET))
			{
				LumbridgeTrip.addRemaining(chains, List.of(HFD_BOOK), skipped);
			}
		}
		if (houses != null)
		{
			// Reconsider starts that are short on XP alongside regional quests, where their rewards
			// can contribute to downstream gates as soon as their own requirements are scheduled.
			for (var house : houses.awaitingSkillRewards(base))
			{
				var finish = house.stops.get(house.stops.size() - 1);
				var prerequisites = houses.clientComplete ? Set.<Stop>of() : Set.of(KOUREND_FINISH);
				pending.add(new Definition(house.quest, house.stops, prerequisites, house.levels, OTHER_ROUTE_REWARDS.get(finish)));
				checkpointSkillGaps.removeIf(gap -> gap.getCheckpoint() == house.stops.get(0));
				house.stops.forEach(blocked::remove);
				for (Skill skill : house.levels.keySet())
				{
					levels.putIfAbsent(skill, houses.baseLevel(skill));
					xp.putIfAbsent(skill, houses.observedXp(skill));
				}
			}
		}
		// Only earlier scheduled terminal stops can supply XP. This avoids self-credit and cyclic unlocks.
		// Let other quests contribute XP before checking the Warriors' Guild or prototype skills mid-quest.
		boolean deferSkillCheckpoints = guthix != null || tourist != null || devious != null || myArm != null
			|| swan != null || coldWar != null || weiss != null || enakhra != null || uzer != null || lighthouse != null
			|| feastRescue != null || members && !finished(SKIPPY_AND_THE_MOGRES) || !finished(THE_KNIGHTS_SWORD)
			|| rumDeal != null || cabinFever != null || brainRobbery != null
			|| members && !finished(BIG_CHOMPY_BIRD_HUNTING)
			|| members && !finished(UNDERGROUND_PASS)
			|| dorgeshuun != null || members && (!finished(SHILO_VILLAGE) || !finished(GHOSTS_AHOY));
		boolean needsGhostRoutes = curse != null;
		boolean changed;
		do
		{
			changed = false;
			for (var iterator = pending.iterator(); iterator.hasNext();)
			{
				Definition quest = iterator.next();
				if (deferSkillCheckpoints && (quest.quest == WHILE_GUTHIX_SLEEPS || quest.quest == THE_TOURIST_TRAP
					|| quest.quest == DEVIOUS_MINDS || quest.quest == MY_ARMS_BIG_ADVENTURE || quest.quest == SWAN_SONG
					|| quest.quest == COLD_WAR || quest.quest == MAKING_FRIENDS_WITH_MY_ARM || quest.quest == ENAKHRAS_LAMENT
					|| quest.quest == THE_GOLEM || quest.quest == SHADOW_OF_THE_STORM || quest.quest == HORROR_FROM_THE_DEEP
					|| lateFeastGate(quest.quest) || quest.quest == SKIPPY_AND_THE_MOGRES || quest.quest == THE_KNIGHTS_SWORD
					|| quest.quest == BIG_CHOMPY_BIRD_HUNTING
					|| quest.quest == UNDERGROUND_PASS || quest.quest == REGICIDE
					|| quest.quest == RUM_DEAL || quest.quest == CABIN_FEVER || quest.quest == THE_GREAT_BRAIN_ROBBERY
					|| quest.quest == THE_FREMENNIK_EXILES || quest.quest == GHOSTS_AHOY || quest.quest == SHILO_VILLAGE
					|| quest.quest == LOST_CITY || quest.quest == FAIRYTALE_II__CURE_A_QUEEN
					|| quest.quest == DEATH_TO_THE_DORGESHUUN)) continue;
				var dependencies = new TreeSet<Stop>();
				if (quest.quest == BONE_VOYAGE)
					addMuseumSupport(chains, requires, skipped, scheduledRewards, dependencies);
				if (states.get(quest.quest) == IN_PROGRESS || blockers(quest, scheduledRewards, dependencies, chains).isEmpty())
				{
					List<Stop> remaining = HouseRoute.supports(quest.stops.get(0)) ? quest.stops : remaining(quest);
					addChain(chains, blocked, requires, quest, remaining, skipped, scheduledRewards);
					if (!dependencies.isEmpty() && !skipped.contains(remaining.get(0)))
					{
						addDependencies(requires, remaining.get(0), dependencies);
					}
					addRegionalProjection(chains, scheduledRewards, quest);
					iterator.remove();
					changed = true;
				}
			}
			if (!changed && deferSkillCheckpoints)
			{
				deferSkillCheckpoints = false;
				changed = true;
			}
			else if (!changed && desertTreasure != null)
			{
				var dependencies = new TreeSet<Stop>();
				if (states.get(DESERT_TREASURE) == IN_PROGRESS || blockers(desertTreasure, scheduledRewards, dependencies, chains).isEmpty())
				{
					addDesertTreasure(chains, blocked, requires, skipped, scheduledRewards);
					if (!dependencies.isEmpty() && !skipped.contains(DT1_START)) addDependencies(requires, DT1_START, dependencies);
					addRegionalProjection(chains, scheduledRewards, desertTreasure);
					changed = scheduledRewards.containsKey(DT1_FINISH);
				}
				else pending.add(desertTreasure);
				desertTreasure = null;
			}
			else if (!changed && needsGhostRoutes)
			{
				addGhostlyRobes(chains, blocked, requires, skipped, scheduledRewards);
				if (generalsShadow != null) addGeneralsShadow(chains, blocked, requires, skipped, scheduledRewards);
				changed = scheduledRewards.containsKey(GSH_BOUNCER);
				needsGhostRoutes = false;
			}
		}
		while (changed && (!pending.isEmpty() || desertTreasure != null || needsGhostRoutes));
		if (states.get(NATURE_SPIRIT) == NOT_STARTED && chains.stream().anyMatch(chain -> chain.contains(D2_SWAMP)))
		{
			// An in-progress key search is assembled before the unstarted Nature Spirit route.
			addDependencies(requires, D2_SWAMP, Set.of(NATURE_START));
			if (chains.stream().noneMatch(chain -> chain.contains(NATURE_START)))
				blocked.put(D2_SWAMP, "Take Drezel’s Nature Spirit request to open the northern Mort Myre gate.");
		}
		if (fenkenstrain != null && ItemCollections.GHOSTSPEAK.getItems().stream().noneMatch(this::owns))
		{
			boolean needsShedKey = !fenkenstrain.shedOpen && !owns(ItemID.FENK_SHED_KEY);
			var ghostTalks = new ArrayList<Stop>();
			if (chains.stream().anyMatch(chain -> chain.contains(FEN_GARDENER))) ghostTalks.add(FEN_GARDENER);
			if (needsShedKey && chains.stream().anyMatch(chain -> chain.contains(FEN_SHED))) ghostTalks.add(FEN_SHED);
			boolean amuletScheduled = chains.stream().anyMatch(chain -> chain.contains(GHOSTSPEAK_AMULET));
			if (!ghostTalks.isEmpty() && !amuletScheduled && !skipped.contains(GHOSTSPEAK_AMULET)
				&& (finished(THE_RESTLESS_GHOST) || stages.getOrDefault(THE_RESTLESS_GHOST, 0) >= 2))
			{
				chains.add(List.of(GHOSTSPEAK_AMULET));
				amuletScheduled = true;
			}
			for (Stop ghostTalk : ghostTalks)
			{
				addDependencies(requires, ghostTalk, Set.of(GHOSTSPEAK_AMULET));
				if (!amuletScheduled) blocked.put(ghostTalk, "Obtain a Ghostspeak amulet from Father Urhney.");
			}
		}
		for (Definition quest : pending)
		{
			String reason = String.join(". ", blockers(quest, scheduledRewards, new TreeSet<Stop>(), chains, checkpointSkillGaps)) + ".";
			quest.stops.forEach(stop -> blocked.put(stop, reason));
		}
		return new HouseRoute.Plan(chains, requires, blocked, checkpointSkillGaps);
	}

	private void addGhostlyRobes(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var remaining = curse.remaining();
		if (remaining.isEmpty()) return;
		var missing = new ArrayList<String>();
		var sources = ghostAccess(chains, skipped, projected, curse.needsAmulet(), missing);
		if (!missing.isEmpty())
		{
			blocked.put(remaining.get(0), String.join(" ", missing));
			return;
		}
		var ready = checkpointGates(remaining, blocked, requires, projected);
		LumbridgeTrip.addRemaining(chains, ready, skipped);
		if (!ready.isEmpty() && !sources.isEmpty() && !skipped.contains(ready.get(0)))
			addDependencies(requires, ready.get(0), sources);
		if (curse.finish() != null) addProjected(chains, projected, curse.finish(), Map.of());
		addProjected(chains, projected, CURSE_RECLAIM, Map.of());
	}

	private static void addHazeelRoute(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		List<Stop> route, Set<Stop> skipped)
	{
		var valves = route.stream().filter(stop -> HazeelCultProgress.valve(stop) != null)
			.collect(java.util.stream.Collectors.toList());
		if (valves.isEmpty())
		{
			LumbridgeTrip.addRemaining(chains, route, skipped);
			return;
		}
		int firstValve = route.indexOf(valves.get(0));
		int lastValve = route.indexOf(valves.get(valves.size() - 1));
		var approach = route.subList(0, firstValve);
		var onward = route.subList(lastValve + 1, route.size());
		LumbridgeTrip.addRemaining(chains, approach, skipped);
		if (approach.stream().anyMatch(skipped::contains)) return;
		for (Stop valve : valves)
		{
			if (skipped.contains(valve)) continue;
			chains.add(List.of(valve));
			if (!approach.isEmpty()) addDependencies(requires, valve, Set.of(approach.get(approach.size() - 1)));
		}
		if (onward.isEmpty()) return;
		if (valves.stream().anyMatch(skipped::contains))
		{
			blocked.put(onward.get(0), "Restore the outstanding valve checks before returning to the raft.");
			return;
		}
		LumbridgeTrip.addRemaining(chains, onward, skipped);
		if (!skipped.contains(onward.get(0))) addDependencies(requires, onward.get(0), Set.copyOf(valves));
	}

	private Set<Stop> ghostAccess(List<List<Stop>> chains, Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected,
		boolean needsAmulet, List<String> missing)
	{
		var sources = new TreeSet<Stop>();
		if (!curse.ring)
		{
			if (projected.containsKey(RING_OF_VISIBILITY)) sources.add(RING_OF_VISIBILITY);
			else if (projected.containsKey(DT1_SHADOW_REPLACE)) sources.add(DT1_SHADOW_REPLACE);
			else if (curse.hasClaimedRing && !skipped.contains(CURSE_RING))
			{
				if (!chains.contains(List.of(CURSE_RING))) chains.add(List.of(CURSE_RING));
				sources.add(CURSE_RING);
			}
			else missing.add("Obtain or reclaim Rasolo’s ring in the Shadow branch of Desert Treasure I.");
		}
		if (needsAmulet)
		{
			if (chains.stream().anyMatch(chain -> chain.contains(GHOSTSPEAK_AMULET))) sources.add(GHOSTSPEAK_AMULET);
			else if ((finished(THE_RESTLESS_GHOST) || stages.get(THE_RESTLESS_GHOST) >= 2) && !skipped.contains(CURSE_AMULET))
			{
				if (!chains.contains(List.of(CURSE_AMULET))) chains.add(List.of(CURSE_AMULET));
				sources.add(CURSE_AMULET);
			}
			else missing.add("Collect or reclaim the Ghostspeak amulet from Father Urhney.");
		}
		return sources;
	}

	private void addGeneralsShadow(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var intro = generalsShadow.introduction();
		var scouts = generalsShadow.scouts();
		var finale = generalsShadow.finale();
		var first = !intro.isEmpty() ? intro.get(0) : !scouts.isEmpty() ? scouts.get(0) : finale.get(0);
		var firstGhost = first == GSH_SEER ? GSH_NOTE : first;
		var missing = new ArrayList<String>();
		var access = new TreeSet<Stop>();
		if (first == GSH_START && !finished(FIGHT_ARENA))
		{
			if (projected.containsKey(FA_FINISH)) access.add(FA_FINISH);
			else missing.add("Finish Fight Arena.");
		}
		if (first == GSH_START || first == GSH_NOTE || !scouts.isEmpty() || finale.contains(GSH_REPORT) || finale.contains(GSH_LEG))
		{
			access.addAll(ghostAccess(chains, skipped, projected, !curse.amulet, missing));
			if (projected.containsKey(GHOSTLY_ROBES_RECOVERY)) access.add(GHOSTLY_ROBES_RECOVERY);
			else if (curse.finish() != null && projected.containsKey(curse.finish())) access.add(curse.finish());
			else if (!curse.finished || !GhostlyRobesProgress.ROBES.stream().allMatch(this::owns))
				missing.add("Finish Curse of the Empty Lord and have all six ghostly robe pieces.");
		}
		if (!missing.isEmpty())
		{
			if (first == GSH_SEER) LumbridgeTrip.addRemaining(chains, List.of(GSH_SEER), skipped);
			blocked.put(firstGhost, String.join(" ", missing));
			return;
		}

		// The conversation that sends the player to the scouts precedes each independent report.
		LumbridgeTrip.addRemaining(chains, intro, skipped);
		if (!intro.isEmpty() && !access.isEmpty() && !skipped.contains(firstGhost)) addDependencies(requires, firstGhost, access);
		if (intro.stream().anyMatch(skipped::contains)) return;
		Set<Stop> briefing = intro.isEmpty() ? access : Set.of(intro.get(intro.size() - 1));
		for (Stop scout : scouts)
		{
			if (skipped.contains(scout)) continue;
			chains.add(List.of(scout));
			if (!briefing.isEmpty()) addDependencies(requires, scout, briefing);
		}
		if (scouts.stream().anyMatch(skipped::contains))
		{
			blocked.put(GSH_REPORT, "Restore each outstanding scout before reporting to Khazard.");
			return;
		}
		LumbridgeTrip.addRemaining(chains, finale, skipped);
		Set<Stop> reports = scouts.isEmpty() ? briefing : Set.copyOf(scouts);
		if (!reports.isEmpty() && !skipped.contains(finale.get(0))) addDependencies(requires, finale.get(0), reports);
		addProjected(chains, projected, GSH_BOUNCER, rewards(THE_GENERALS_SHADOW));
	}

	private void addMuseumSupport(List<List<Stop>> chains, Map<Stop, Set<Stop>> requires, Set<Stop> skipped,
		Map<Stop, Map<Skill, Integer>> projected, Set<Stop> voyageDependencies)
	{
		int target = MuseumProgress.BONE_VOYAGE_KUDOS;
		int possible = museum.kudos;
		if (possible >= target) return;
		var support = new TreeSet<Stop>();
		if (!skipped.contains(BV_KUDOS_HISTORY) && !museum.readyReports.isEmpty())
		{
			possible += 5 * museum.readyReports.size();
			support.add(BV_KUDOS_HISTORY);
		}
		if (possible < target && museum.remainingDisplays > 0 && !skipped.contains(BV_KUDOS_QUIZ))
		{
			possible += 2 * museum.remainingDisplays;
			support.add(BV_KUDOS_QUIZ);
			if (!skipped.contains(BV_KUDOS_REWARD))
			{
				if (!chains.contains(List.of(BV_KUDOS_REWARD))) chains.add(List.of(BV_KUDOS_REWARD));
				addDependencies(requires, BV_KUDOS_REWARD, Set.of(BV_KUDOS_QUIZ));
				addProjected(chains, projected, BV_KUDOS_REWARD, Map.of(SLAYER, 1000, HUNTER, 1000));
			}
		}
		if (possible < target && !skipped.contains(BV_KUDOS_FINDS) && !museum.outstandingFinds.isEmpty()
			&& (finished(THE_DIG_SITE) || projected.containsKey(DG_FINISH)))
		{
			possible += 10 * museum.outstandingFinds.size();
			support.add(BV_KUDOS_FINDS);
			if (!finished(THE_DIG_SITE)) addDependencies(requires, BV_KUDOS_FINDS, Set.of(DG_FINISH));
		}
		if (possible < target && !skipped.contains(BV_KUDOS_HISTORY))
		{
			var reportDependencies = new TreeSet<Stop>();
			for (var report : museum.unreported)
			{
				if (report.finish == null || skipped.contains(report.finish) || museum.readyReports.contains(report)
					|| chains.stream().noneMatch(chain -> chain.contains(report.finish))) continue;
				reportDependencies.add(report.finish);
				possible += 5;
				if (possible >= target) break;
			}
			if (possible >= target && !reportDependencies.isEmpty())
			{
				support.add(BV_KUDOS_HISTORY);
				addDependencies(requires, BV_KUDOS_HISTORY, reportDependencies);
			}
		}
		for (Stop activity : support)
		{
			if (!chains.contains(List.of(activity))) chains.add(List.of(activity));
		}
		if (possible >= target) voyageDependencies.addAll(support);
	}

	private void addChain(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires, Definition quest,
		List<Stop> stops, Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		if (quest.quest == SCORPION_CATCHER)
		{
			addScorpionRoute(chains, blocked, requires, skipped, projected);
			return;
		}
		if (quest.quest == HAUNTED_MINE || quest.quest == SHADES_OF_MORTTON)
		{
			LumbridgeTrip.addRemaining(chains, checkpointGates(stops, blocked, requires, projected), skipped);
			return;
		}
		if (quest.quest == SEA_SLUG)
		{
			LumbridgeTrip.addRemaining(chains, checkpointGates(stops, blocked, requires, projected), skipped);
			return;
		}
		if (quest.quest == THE_SLUG_MENACE)
		{
			addWitchavenRoute(chains, blocked, requires, skipped, projected);
			return;
		}
		if (quest.quest == TRIBAL_TOTEM)
		{
			LumbridgeTrip.addRemaining(chains, checkpointGates(stops, blocked, requires, projected), skipped);
			return;
		}
		if (quest.quest == ELEMENTAL_WORKSHOP_I || quest.quest == ELEMENTAL_WORKSHOP_II)
		{
			if (quest.quest == ELEMENTAL_WORKSHOP_II && !finished(ELEMENTAL_WORKSHOP_I) && projected.containsKey(EW1_FINISH))
				stops = elementalWorkshop.second(true);
			LumbridgeTrip.addRemaining(chains, checkpointGates(stops, blocked, requires, projected), skipped);
			return;
		}
		if (quest.quest == EAGLES_PEAK)
		{
			addEaglesPeak(chains, blocked, requires, skipped, projected);
			return;
		}
		if (quest.quest == AT_FIRST_LIGHT && firstLight.stage == 0 && projected.containsKey(EP_FINISH))
		{
			// The ferret demonstration will supply a box trap before the forecasted visit to the Hunter Guild.
			stops = stops.stream().filter(stop -> stop != AFL_TRAP).collect(java.util.stream.Collectors.toList());
		}
		if (quest.quest == MONKEY_MADNESS_II)
		{
			addMonkeyTwo(chains, blocked, requires, stops, skipped);
			return;
		}
		if (quest.quest == WATCHTOWER)
		{
			LumbridgeTrip.addRemaining(chains, checkpointGates(stops, blocked, requires, projected), skipped);
			return;
		}
		if (quest.quest == SPIRITS_OF_THE_ELID)
		{
			addElidRoute(chains, blocked, requires, skipped, projected);
			return;
		}
		if (quest.quest == ENLIGHTENED_JOURNEY)
		{
			addJourneyRoute(chains, blocked, requires, skipped, projected);
			if (monkeyTwo != null && !grandTreeBalloon && chains.stream().anyMatch(chain -> chain.contains(EJ_FINISH)))
			{
				addProjected(chains, projected, EJ_FINISH, quest.rewards);
				addGrandTreeFlight(chains, blocked, requires, skipped, projected);
				if (projected.containsKey(EJ_GRAND_TREE)) addDependencies(requires, EJ_GRAND_TREE, Set.of(EJ_FINISH));
			}
			return;
		}
		if (quest.quest == BENEATH_CURSED_SANDS && skipped.contains(BCS_COMMUNE))
			stops = stops.stream().filter(stop -> stop != BCS_COMMUNE).collect(java.util.stream.Collectors.toList());
		if (quest.quest == PRINCE_ALI_RESCUE)
		{
			princeAli.addLanes(chains, blocked, requires, skipped);
			return;
		}
		if (quest.quest == DESERT_TREASURE_II)
		{
			desertTwo.addLanes(chains, blocked, requires, skipped);
			return;
		}
		if (quest.quest == ALFRED_GRIMHANDS_BARCRAWL)
		{
			barcrawl.addLanes(chains, blocked, requires, skipped);
			return;
		}
		if (quest.quest == RECIPE_FOR_DISASTER_START)
		{
			feastOpening.addLanes(chains, blocked, requires, skipped);
			return;
		}
		if (quest.quest == WHAT_LIES_BELOW && stops.contains(WLB_RUINS) && items != null && items.ironman
			&& ItemCollections.CHAOS_ALTAR.getItems().stream().noneMatch(this::owns)
			&& !skipped.contains(WLB_ABYSS) && projected.containsKey(ABYSS_RETURN))
		{
			// Enter the Abyss can unlock the altar before an Ironman has a focus for the ruins.
			stops = new ArrayList<>(stops);
			stops.set(stops.indexOf(WLB_RUINS), WLB_ABYSS);
			addDependencies(requires, WLB_ABYSS, Set.of(ABYSS_RETURN));
		}
		if (quest.quest == BELOW_ICE_MOUNTAIN)
		{
			addBelowIce(chains, blocked, requires, skipped);
			return;
		}
		if (quest.quest == THE_CURSE_OF_ARRAV && items != null && items.ironman && curseArrav.knownStores
			&& !curseArrav.ownsGrapple && !curseArrav.canMakeGrapple && !curseArrav.canHuntGrapple && stops.contains(COA_GRAPPLE))
		{
			int firstBlocked = stops.indexOf(COA_BASE);
			if (firstBlocked < 0) firstBlocked = stops.indexOf(COA_GRAPPLE);
			stops.subList(firstBlocked, stops.size()).forEach(stop -> blocked.put(stop,
				"Obtain a mith grapple. Make one at Smithing and Fletching 59 or take Barbarian Firemaking at base Firemaking 35 to hunt one."));
			stops = stops.subList(0, firstBlocked);
		}
		if (quest.quest == GARDEN_OF_TRANQUILLITY && garden.stage == 40)
		{
			garden.addLanes(chains, requires, blocked, skipped);
			return;
		}
		if (quest.quest == DEMON_SLAYER && demonSlayer.stage == 2 && !demonSlayer.silverlightUnlocked
			&& !demonSlayer.hasSword && !demonSlayer.weakened)
		{
			var keys = new TreeSet<Stop>();
			boolean allKeys = true;
			for (var trail : demonSlayer.keyRoutes())
			{
				LumbridgeTrip.addRemaining(chains, trail, skipped);
				Stop key = trail.get(trail.size() - 1);
				if (trail.stream().anyMatch(skipped::contains)) allKeys = false;
				else keys.add(key);
			}
			if (allKeys)
			{
				LumbridgeTrip.addRemaining(chains, List.of(DEMON_SWORD, DEMON_FIGHT, DEMON_BANISH), skipped);
				if (!keys.isEmpty()) addDependencies(requires, DEMON_SWORD, keys);
			}
			else blocked.put(DEMON_BANISH, "Recover all three Silverlight keys before taking on Delrith.");
			return;
		}
		if (quest.quest == TEMPLE_OF_IKOV && ikov.stage > 0 && !stops.isEmpty() && stops.get(0) == IKOV_LIGHTEN)
		{
			blocked.put(IKOV_BRIDGE, "The bridge requires −1 kg or less before crossing.");
			blocked.put(IKOV_FINISH, "Reduce your weight before crossing the bridge for the lever.");
			LumbridgeTrip.addRemaining(chains, List.of(IKOV_LIGHTEN), skipped);
			return;
		}
		if (quest.quest == DRAGON_SLAYER_II)
		{
			if (dragonTwo.stage == 105 && stops.contains(D2_HERB) && !skipped.contains(D2_HERB))
			{
				chains.add(List.of(D2_HERB));
				addDependencies(requires, D2_DREAM_POTION, Set.of(D2_HERB));
				stops = stops.subList(1, stops.size());
			}
			if (stops.contains(D2_OTTO) && (dragonTwo.firemaking < 35 || skipped.contains(D2_OTTO)))
			{
				int otto = stops.indexOf(D2_OTTO);
				stops.subList(otto, stops.size()).forEach(stop -> blocked.put(stop,
					"Learn Barbarian Firemaking at Firemaking 35 and ask Otto about pyre ships before entering the cavern."));
				stops = stops.subList(0, otto);
			}
			if (dragonTwo.stage >= 125 && dragonTwo.stage < 130)
			{
				var keyEnds = new TreeSet<Stop>();
				var rest = new ArrayList<>(stops);
				boolean missing = false;
				for (var key : DragonSlayerTwoProgress.Key.values())
				{
					var branch = stops.stream().filter(stop -> DragonSlayerTwoProgress.key(stop) == key)
						.collect(java.util.stream.Collectors.toList());
					if (branch.isEmpty()) continue;
					rest.removeAll(branch);
					if (branch.stream().anyMatch(skipped::contains)) missing = true;
					else
					{
						chains.add(branch);
						keyEnds.add(branch.get(branch.size() - 1));
					}
				}
				if (missing)
				{
					blocked.put(D2_FINISH, "Restore the skipped key route before forging the dragon key.");
					return;
				}
				if (!rest.isEmpty() && !keyEnds.isEmpty()) addDependencies(requires, rest.get(0), keyEnds);
				stops = rest;
			}
		}
		if (quest.quest == DREAM_MENTOR && stops.contains(DM_GOUTWEED))
		{
			var route = new ArrayList<>(stops);
			route.remove(DM_GOUTWEED);
			if (skipped.contains(DM_GOUTWEED))
			{
				int potion = route.indexOf(DM_POTION);
				route.subList(potion, route.size()).forEach(stop -> blocked.put(stop, "Restore the goutweed collection before mixing the dream potion."));
				stops = route.subList(0, potion);
			}
			else
			{
				chains.add(List.of(DM_GOUTWEED));
				if (!finished(EADGARS_RUSE)) addDependencies(requires, DM_GOUTWEED, Set.of(EAD_FINISH));
				addDependencies(requires, DM_POTION, Set.of(DM_GOUTWEED));
				stops = route;
			}
		}
		if (quest.quest == HAZEEL_CULT)
		{
			addHazeelRoute(chains, blocked, requires, stops, skipped);
			return;
		}
		if (quest.quest == THE_FREMENNIK_TRIALS)
		{
			addFremennikTrials(chains, blocked, requires, skipped);
			return;
		}
		if (quest.quest == MOUNTAIN_DAUGHTER)
		{
			addMountainRoute(chains, blocked, requires, stops, skipped, projected);
			return;
		}
		if (quest.quest == THE_FREMENNIK_EXILES)
		{
			addExilesRoute(chains, blocked, requires, skipped, projected);
			return;
		}
		if (quest.quest == THE_GRAVEYARD && projected.containsKey(OL_FINISH))
			stops = stops.stream().filter(stop -> !GraveyardProgress.PARCHMENT_RECOVERY.contains(stop)).collect(java.util.stream.Collectors.toList());
		if (quest.quest == WHILE_GUTHIX_SLEEPS && chains.stream().anyMatch(chain -> chain.contains(TOG_LIGHT)))
			stops = stops.stream().filter(stop -> !GuthixProgress.isLanternPreparation(stop)).collect(java.util.stream.Collectors.toList());
		if (quest.quest == FAMILY_CREST || quest.quest == LEGENDS_QUEST || quest.quest == THE_DIG_SITE
			|| quest.quest == CREATURE_OF_FENKENSTRAIN || quest.quest == THE_LOST_TRIBE
			|| quest.quest == DEATH_TO_THE_DORGESHUUN || quest.quest == TEARS_OF_GUTHIX || quest.quest == TEMPLE_OF_IKOV
			|| quest.quest == IN_SEARCH_OF_THE_MYREQUE || quest.quest == IN_AID_OF_THE_MYREQUE
			|| quest.quest == DARKNESS_OF_HALLOWVALE || quest.quest == THE_GIANT_DWARF || quest.quest == FORGETTABLE_TALE
			|| quest.quest == BETWEEN_A_ROCK || quest.quest == DEFENDER_OF_VARROCK || quest.quest == WHILE_GUTHIX_SLEEPS
			|| quest.quest == THE_TOURIST_TRAP || quest.quest == DEVIOUS_MINDS || quest.quest == MY_ARMS_BIG_ADVENTURE
			|| quest.quest == SWAN_SONG || quest.quest == COLD_WAR || quest.quest == MAKING_FRIENDS_WITH_MY_ARM
			|| quest.quest == ENAKHRAS_LAMENT || quest.quest == THE_GOLEM || quest.quest == SHADOW_OF_THE_STORM
			|| quest.quest == HORROR_FROM_THE_DEEP || FeastRescueProgress.covers(quest.quest)
			|| quest.quest == SKIPPY_AND_THE_MOGRES || quest.quest == THE_KNIGHTS_SWORD || quest.quest == RUM_DEAL
			|| quest.quest == CABIN_FEVER || quest.quest == THE_GREAT_BRAIN_ROBBERY || quest.quest == RAG_AND_BONE_MAN_II
			|| quest.quest == ROYAL_TROUBLE || quest.quest == THE_FREMENNIK_ISLES || quest.quest == OLAFS_QUEST
			|| quest.quest == GRIM_TALES || quest.quest == TAI_BWO_WANNAI_TRIO || quest.quest == SHILO_VILLAGE)
		{
			stops = checkpointGates(stops, blocked, requires, projected);
		}
		if ((quest.quest == BETWEEN_A_ROCK || quest.quest == RATCATCHERS) && !giantDwarf.started && !GiantDwarfProgress.inCity(player))
		{
			for (int index = 0; index < stops.size(); index++)
			{
				Stop next = stops.get(index);
				if (!GiantDwarfProgress.inCity(next.destination)) continue;
				if (skipped.contains(KELDAGRIM_ENTRY))
				{
					stops.subList(index, stops.size()).forEach(stop -> blocked.put(stop, "Start The Giant Dwarf to enter Keldagrim."));
					stops = stops.subList(0, index);
				}
				else
				{
					addDependencies(requires, next, Set.of(KELDAGRIM_ENTRY));
				}
				break;
			}
		}
		if (quest.quest == HEROES_QUEST)
		{
			addHeroes(chains, blocked, requires, skipped);
			return;
		}
		if (quest.quest == A_TAIL_OF_TWO_CATS && cats.waiting())
		{
			List.of(TC_REPORT, TC_APOTH, TC_CURE, TC_BOB_LAST, TC_FINISH).forEach(stop ->
				blocked.put(stop, "Unferth’s potatoes are still growing."));
		}
		Stop skillGate = quest.quest == HOLY_GRAIL && attack < 20 ? HG_TITAN
			: quest.quest == KINGS_RANSOM && magic < 45 ? KR_STATUE : null;
		int gateIndex = skillGate == null ? -1 : stops.indexOf(skillGate);
		if (gateIndex >= 0)
		{
			String reason = skillGate == HG_TITAN ? "Reach base Attack 20 to wield Excalibur against the Titan."
				: "Reach base Magic 45 for the keep section of King’s Ransom.";
			stops.subList(gateIndex, stops.size()).forEach(stop -> blocked.put(stop, reason));
			stops = stops.subList(0, gateIndex);
		}
		if (quest.quest == MAKING_HISTORY && stages.get(MAKING_HISTORY) <= 1)
		{
			morytania.addHistory(chains, blocked, requires, skipped, stages.get(MAKING_HISTORY) == 0);
			return;
		}
		if (quest.quest == GHOSTS_AHOY)
		{
			stops = checkpointGates(stops, blocked, requires, projected);
		}
		if (quest.quest == PRIEST_IN_PERIL && morytania.essenceLoad() == MorytaniaRoute.ESSENCE_LOAD)
		{
			// With 25 essence per load, the full delivery uses the last two visits.
			stops = stops.stream().filter(stop -> stop != PIP_LOAD_ONE).collect(java.util.stream.Collectors.toList());
		}
		if (quest.quest == ONE_SMALL_FAVOUR && states.get(ONE_SMALL_FAVOUR) == IN_PROGRESS)
		{
			for (int i = 0; i < stops.size(); i++)
			{
				String requirement = favourGate(stops.get(i));
				if (requirement != null)
				{
					stops.subList(i, stops.size()).forEach(stop -> blocked.put(stop, requirement));
					stops = stops.subList(0, i);
					break;
				}
			}
		}
		int trollGate = -1;
		String trollRequirement = null;
		if (quest.quest == TROLL_STRONGHOLD && currentLevels.get(AGILITY) < 15 && !inTrollStronghold())
		{
			trollGate = stops.indexOf(TS_DAD);
			trollRequirement = "Have Agility 15 when crossing the mountain rocks. Temporary boosts count.";
		}
		else if (quest.quest == EADGARS_RUSE && states.get(EADGARS_RUSE) == IN_PROGRESS
			&& currentLevels.get(HERBLORE) < 31 && !owns(ItemID.EADGAR_GROUND_TROLL_THISTLE_POTION))
		{
			trollGate = stops.indexOf(EAD_POTION);
			trollRequirement = "Have Herblore 31 when mixing the troll potion. Temporary boosts count.";
		}
		else if (quest.quest == TROLL_ROMANCE && states.get(TROLL_ROMANCE) == IN_PROGRESS
			&& currentLevels.get(AGILITY) < 28 && (player == null || !within(2771, 3771, 2817, 3800)))
		{
			trollGate = stops.indexOf(ROMANCE_FLOWER);
			trollRequirement = "Have Agility 28 to use the Trollweiss slope. Temporary boosts count.";
		}
		if (trollGate >= 0)
		{
			for (Stop stop : stops.subList(trollGate, stops.size()))
			{
				blocked.put(stop, trollRequirement);
			}
			stops = stops.subList(0, trollGate);
		}
		if (quest.quest == LOST_CITY || quest.quest == FAIRYTALE_I__GROWING_PAINS || quest.quest == FAIRYTALE_II__CURE_A_QUEEN)
		{
			for (int i = 0; i < stops.size(); i++)
			{
				String requirement = fairyGate(stops.get(i));
				if (requirement != null)
				{
					for (Stop stop : stops.subList(i, stops.size())) blocked.put(stop, requirement);
					stops = stops.subList(0, i);
					break;
				}
			}
			if (quest.quest != FAIRYTALE_I__GROWING_PAINS)
				stops = checkpointGates(stops, blocked, requires, projected);
		}
		if (quest.quest == BIG_CHOMPY_BIRD_HUNTING || quest.quest == UNDERGROUND_PASS || quest.quest == REGICIDE)
		{
			stops = checkpointGates(stops, blocked, requires, projected);
		}
		LumbridgeTrip.addRemaining(chains, stops, skipped);
		if (quest.quest == RAG_AND_BONE_MAN_III && chains.stream().anyMatch(chain -> chain.contains(RAG3_FINISH)))
		{
			for (Stop lamp : List.of(RAG3_PRAYER, RAG3_SLAYER))
			{
				if (skipped.contains(lamp)) continue;
				chains.add(List.of(lamp));
				addDependencies(requires, lamp, Set.of(RAG3_FINISH));
			}
		}
	}

	private void addDesertTreasure(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var intro = ancient.intro();
		LumbridgeTrip.addRemaining(chains, intro, skipped);
		if (intro.stream().anyMatch(skipped::contains))
		{
			blocked.put(DT1_FINISH, "Restore the skipped briefing work before following the diamond routes.");
			return;
		}

		Set<Stop> briefing = intro.isEmpty() ? Set.of() : Set.of(intro.get(intro.size() - 1));
		var acquired = new TreeSet<Stop>();
		var placed = new TreeSet<Stop>();
		var placements = new ArrayList<Stop>();
		boolean allAvailable = true;
		var order = List.of(AncientTreasureProgress.Diamond.BLOOD, AncientTreasureProgress.Diamond.SMOKE,
			AncientTreasureProgress.Diamond.ICE, AncientTreasureProgress.Diamond.SHADOW);
		for (var diamond : order)
		{
			if (ancient.placed(diamond)) continue;
			var lane = new ArrayList<>(ancient.branch(diamond));
			if (ancient.ultimate) lane.add(diamond.placement);
			var ready = checkpointGates(lane, blocked, requires, projected);
			LumbridgeTrip.addRemaining(chains, ready, skipped);
			if (!ready.isEmpty() && !briefing.isEmpty() && !skipped.contains(ready.get(0)))
				addDependencies(requires, ready.get(0), briefing);
			if (ready.size() < lane.size() || lane.stream().anyMatch(skipped::contains))
			{
				allAvailable = false;
				continue;
			}
			if (ancient.ultimate)
			{
				placed.add(diamond.placement);
			}
			else
			{
				placements.add(diamond.placement);
				if (!lane.isEmpty()) acquired.add(lane.get(lane.size() - 1));
			}
		}
		if (!placements.isEmpty())
		{
			var ready = checkpointGates(placements, blocked, requires, projected);
			LumbridgeTrip.addRemaining(chains, ready, skipped);
			if (!ready.isEmpty() && !skipped.contains(ready.get(0)))
			{
				acquired.addAll(briefing);
				if (!acquired.isEmpty()) addDependencies(requires, ready.get(0), acquired);
			}
			allAvailable &= ready.size() == placements.size() && placements.stream().noneMatch(skipped::contains);
			if (allAvailable) placed.add(ready.get(ready.size() - 1));
		}
		if (!allAvailable)
		{
			blocked.put(DT1_FINISH, "Complete the outstanding diamond routes and place all four diamonds.");
			return;
		}
		var pyramid = ancient.pyramid();
		LumbridgeTrip.addRemaining(chains, pyramid, skipped);
		if (!placed.isEmpty() && !skipped.contains(pyramid.get(0))) addDependencies(requires, pyramid.get(0), placed);
	}

	private void addBelowIce(List<List<Stop>> chains, Map<Stop, String> blocked,
		Map<Stop, Set<Stop>> requires, Set<Stop> skipped)
	{
		if (belowIce.stage < 10)
		{
			if (skipped.contains(BIM_START))
			{
				blocked.put(BIM_FINISH, "Restore the conversation with Willow to start the excavation.");
				return;
			}
			chains.add(List.of(BIM_START));
		}
		if (belowIce.stage >= 20)
		{
			LumbridgeTrip.addRemaining(chains, belowIce.finale(), skipped);
			return;
		}
		var recruitEnds = new TreeSet<Stop>();
		boolean skippedRecruit = false;
		for (List<Stop> recruit : belowIce.recruitment())
		{
			if (recruit.isEmpty()) continue;
			if (recruit.stream().anyMatch(skipped::contains))
			{
				skippedRecruit = true;
				continue;
			}
			chains.add(recruit);
			if (belowIce.stage < 10) addDependencies(requires, recruit.get(0), Set.of(BIM_START));
			recruitEnds.add(recruit.get(recruit.size() - 1));
		}
		if (skippedRecruit || skipped.contains(BIM_ENTER))
		{
			blocked.put(BIM_FINISH, "Complete all three recruitments and meet Willow at the ruins.");
			return;
		}
		LumbridgeTrip.addRemaining(chains, belowIce.finale(), skipped);
		addDependencies(requires, BIM_ENTER, recruitEnds);
	}

	private void addFremennikTrials(List<List<Stop>> chains, Map<Stop, String> blocked,
		Map<Stop, Set<Stop>> requires, Set<Stop> skipped)
	{
		if (fremennik.stage >= 8)
		{
			LumbridgeTrip.addRemaining(chains, List.of(FR_FINISH), skipped);
			return;
		}
		if (fremennik.needsJournal())
		{
			LumbridgeTrip.addRemaining(chains, List.of(FR_SYNC), skipped);
			blocked.put(FR_FINISH, "Read the journal to recover the outstanding Fremennik votes.");
			return;
		}
		if (fremennik.stage == 0)
		{
			if (skipped.contains(FR_START))
			{
				blocked.put(FR_FINISH, "Restore the conversation with Brundt to start the trials.");
				return;
			}
			chains.add(List.of(FR_START));
		}
		var trialEnds = new TreeSet<Stop>();
		boolean skippedTrial = false;
		for (List<Stop> trial : fremennik.outstanding())
		{
			if (trial.stream().anyMatch(skipped::contains))
			{
				skippedTrial = true;
				continue;
			}
			chains.add(trial);
			if (fremennik.stage == 0) addDependencies(requires, trial.get(0), Set.of(FR_START));
			trialEnds.add(trial.get(trial.size() - 1));
		}
		// Peer empties the player's load. A character already in the puzzle can finish it immediately.
		if (trialEnds.contains(FR_PEER) && trialEnds.size() > 1 && !fremennik.ultimate
			&& FremennikProgress.interior(player) != FR_PEER)
		{
			var beforePeer = new TreeSet<>(trialEnds);
			beforePeer.remove(FR_PEER);
			addDependencies(requires, FR_PEER, beforePeer);
		}
		if (skippedTrial) blocked.put(FR_FINISH, "Restore the skipped Fremennik trial before reporting the votes.");
		else if (!skipped.contains(FR_FINISH))
		{
			chains.add(List.of(FR_FINISH));
			if (!trialEnds.isEmpty()) addDependencies(requires, FR_FINISH, trialEnds);
		}
	}

	private static boolean lateFeastGate(QuestHelperQuest quest)
	{
		return quest == RECIPE_FOR_DISASTER_PIRATE_PETE || quest == RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE
			|| quest == RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE || quest == RECIPE_FOR_DISASTER_SIR_AMIK_VARZE
			|| quest == RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR || quest == RECIPE_FOR_DISASTER_FINALE;
	}

	private void addMountainRoute(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		List<Stop> stops, Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var peace = stops.stream().filter(MountainDaughterProgress.PEACE::contains).collect(java.util.stream.Collectors.toList());
		var food = stops.stream().filter(MountainDaughterProgress.FOOD::contains).collect(java.util.stream.Collectors.toList());
		if (peace.isEmpty() || food.isEmpty())
		{
			LumbridgeTrip.addRemaining(chains, checkpointGates(stops, blocked, requires, projected), skipped);
			return;
		}
		var prefix = stops.subList(0, stops.indexOf(peace.get(0)));
		var ready = checkpointGates(prefix, blocked, requires, projected);
		LumbridgeTrip.addRemaining(chains, ready, skipped);
		if (ready.size() < prefix.size() || prefix.stream().anyMatch(skipped::contains)) return;

		for (var branch : List.of(peace, food))
		{
			LumbridgeTrip.addRemaining(chains, branch, skipped);
			if (!prefix.isEmpty() && !skipped.contains(branch.get(0)))
				addDependencies(requires, branch.get(0), Set.of(prefix.get(prefix.size() - 1)));
		}
		var suffix = stops.subList(stops.indexOf(food.get(food.size() - 1)) + 1, stops.size());
		if (peace.stream().anyMatch(skipped::contains) || food.stream().anyMatch(skipped::contains))
		{
			suffix.forEach(stop -> blocked.put(stop, "Complete both the diplomacy and food requests for Hamal."));
			return;
		}
		if (!suffix.isEmpty())
		{
			addDependencies(requires, suffix.get(0), Set.of(peace.get(peace.size() - 1), food.get(food.size() - 1)));
			LumbridgeTrip.addRemaining(chains, checkpointGates(suffix, blocked, requires, projected), skipped);
		}
	}

	private void addExilesRoute(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var prefix = fremennikExiles.prefix();
		LumbridgeTrip.addRemaining(chains, prefix, skipped);
		if (prefix.stream().anyMatch(skipped::contains)) return;

		var prerequisites = new TreeSet<Stop>();
		boolean missingComponent = false;
		boolean needsSeal = fremennikExiles.needsSeal();
		if (needsSeal && !skipped.contains(FX_SEAL))
		{
			chains.add(List.of(FX_SEAL));
			if (!prefix.isEmpty()) addDependencies(requires, FX_SEAL, Set.of(prefix.get(prefix.size() - 1)));
		}
		for (var component : fremennikExiles.components())
		{
			boolean sealRequired = needsSeal && FremennikExilesProgress.needsLunarAccess(component.get(0));
			if (sealRequired && skipped.contains(FX_SEAL))
			{
				component.forEach(stop -> blocked.put(stop, "Get a seal of passage from Brundt southeast of Rellekka."));
				missingComponent = true;
				continue;
			}
			var available = checkpointGates(component, blocked, requires, projected);
			LumbridgeTrip.addRemaining(chains, available, skipped);
			if (!available.isEmpty() && sealRequired)
				addDependencies(requires, available.get(0), Set.of(FX_SEAL));
			else if (!available.isEmpty() && !prefix.isEmpty())
				addDependencies(requires, available.get(0), Set.of(prefix.get(prefix.size() - 1)));
			missingComponent |= available.size() < component.size() || component.stream().anyMatch(skipped::contains);
			prerequisites.add(component.get(component.size() - 1));
		}
		var suffix = fremennikExiles.suffix();
		if (missingComponent)
		{
			suffix.forEach(stop -> blocked.put(stop, "Finish the four components before restoring V’s shield."));
			return;
		}
		if (!prefix.isEmpty() && prerequisites.isEmpty()) prerequisites.add(prefix.get(prefix.size() - 1));
		if (!prerequisites.isEmpty()) addDependencies(requires, suffix.get(0), prerequisites);
		LumbridgeTrip.addRemaining(chains, suffix, skipped);
	}

	private void addEaglesPeak(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var prefix = eaglesPeak.prefix();
		var ready = checkpointGates(prefix, blocked, requires, projected);
		LumbridgeTrip.addRemaining(chains, ready, skipped);
		if (ready.size() < prefix.size() || prefix.stream().anyMatch(skipped::contains)) return;
		Stop last = prefix.isEmpty() ? null : prefix.get(prefix.size() - 1);
		var dependencies = new TreeSet<Stop>();
		if (last != null) dependencies.add(last);
		boolean open = true;
		for (var lane : eaglesPeak.chambers())
		{
			if (lane.isEmpty()) continue;
			var reachable = checkpointGates(lane, blocked, requires, projected);
			LumbridgeTrip.addRemaining(chains, reachable, skipped);
			if (last != null && !reachable.isEmpty()) addDependencies(requires, lane.get(0), Set.of(last));
			open &= lane.size() == reachable.size() && lane.stream().noneMatch(skipped::contains);
			dependencies.add(lane.get(lane.size() - 1));
		}
		var suffix = eaglesPeak.suffix();
		if (!open)
		{
			suffix.forEach(stop -> blocked.put(stop, "Collect the remaining crystal feathers and open the eagle door."));
			return;
		}
		if (!dependencies.isEmpty()) addDependencies(requires, suffix.get(0), dependencies);
		LumbridgeTrip.addRemaining(chains, checkpointGates(suffix, blocked, requires, projected), skipped);
	}

	private void addGrandTreeFlight(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		LumbridgeTrip.addRemaining(chains, checkpointGates(List.of(EJ_GRAND_TREE), blocked, requires, projected), skipped);
		addProjected(chains, projected, EJ_GRAND_TREE, Map.of(FIREMAKING, 2000));
	}

	private void addMonkeyTwo(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		List<Stop> stops, Set<Stop> skipped)
	{
		int kob = stops.indexOf(MM2_KOB);
		if (kob < 0 || !stops.contains(MM2_KEEF))
		{
			LumbridgeTrip.addRemaining(chains, stops, skipped);
			return;
		}
		var prefix = stops.subList(0, kob);
		LumbridgeTrip.addRemaining(chains, prefix, skipped);
		if (prefix.stream().anyMatch(skipped::contains)) return;
		for (Stop leader : List.of(MM2_KOB, MM2_KEEF))
		{
			LumbridgeTrip.addRemaining(chains, List.of(leader), skipped);
			if (!prefix.isEmpty()) addDependencies(requires, leader, Set.of(prefix.get(prefix.size() - 1)));
		}
		var suffix = stops.subList(kob + 2, stops.size());
		if (skipped.contains(MM2_KOB) || skipped.contains(MM2_KEEF))
		{
			suffix.forEach(stop -> blocked.put(stop, "Defeat both Kob and Keef before reporting to Garkor."));
			return;
		}
		addDependencies(requires, suffix.get(0), Set.of(MM2_KOB, MM2_KEEF));
		LumbridgeTrip.addRemaining(chains, suffix, skipped);
	}

	private void addWitchavenRoute(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var prefix = witchaven.menacePrefix();
		var ready = checkpointGates(prefix, blocked, requires, projected);
		LumbridgeTrip.addRemaining(chains, ready, skipped);
		if (ready.size() < prefix.size() || prefix.stream().anyMatch(skipped::contains)) return;
		var suffix = witchaven.menaceSuffix();
		var altars = witchaven.altars();
		var dependencies = new TreeSet<Stop>();
		Stop storyEnd = prefix.isEmpty() ? null : prefix.get(prefix.size() - 1);
		if (storyEnd != null) dependencies.add(storyEnd);
		boolean needsShaping = !altars.isEmpty() && witchaven.missingBlanks() > 0;
		var shaping = needsShaping ? checkpointGates(List.of(SM_SHAPE), blocked, requires, projected) : List.<Stop>of();
		LumbridgeTrip.addRemaining(chains, shaping, skipped);
		if (!shaping.isEmpty() && storyEnd != null) addDependencies(requires, SM_SHAPE, Set.of(storyEnd));
		boolean allAltarsReachable = true;
		for (Stop altar : altars)
		{
			boolean needsBlank = witchaven.needsBlank(WitchavenProgress.altar(altar));
			if (skipped.contains(altar) || needsBlank && (shaping.isEmpty() || skipped.contains(SM_SHAPE)))
			{
				allAltarsReachable = false;
				continue;
			}
			chains.add(List.of(altar));
			if (needsBlank) addDependencies(requires, altar, Set.of(SM_SHAPE));
			else if (storyEnd != null) addDependencies(requires, altar, Set.of(storyEnd));
		}
		if (!allAltarsReachable)
		{
			suffix.forEach(stop -> blocked.put(stop, "Charge the outstanding quest runes before returning to the shrine."));
			return;
		}
		dependencies.addAll(altars);
		if (!dependencies.isEmpty()) addDependencies(requires, suffix.get(0), dependencies);
		LumbridgeTrip.addRemaining(chains, suffix, skipped);
	}

	private void addJourneyRoute(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var prefix = journey.prefix();
		var ready = checkpointGates(prefix, blocked, requires, projected);
		LumbridgeTrip.addRemaining(chains, ready, skipped);
		if (ready.size() < prefix.size() || prefix.stream().anyMatch(skipped::contains)) return;
		Stop afterTest = prefix.isEmpty() ? null : prefix.get(prefix.size() - 1);
		var prerequisites = new TreeSet<Stop>();
		if (afterTest != null) prerequisites.add(afterTest);
		boolean allAvailable = true;
		for (var lane : List.of(journey.materials(), journey.willow()))
		{
			if (lane.isEmpty()) continue;
			var available = checkpointGates(lane, blocked, requires, projected);
			LumbridgeTrip.addRemaining(chains, available, skipped);
			if (afterTest != null && !available.isEmpty()) addDependencies(requires, lane.get(0), Set.of(afterTest));
			allAvailable &= lane.size() == available.size() && lane.stream().noneMatch(skipped::contains);
			prerequisites.add(lane.get(lane.size() - 1));
		}
		var suffix = journey.suffix();
		if (!allAvailable)
		{
			suffix.forEach(stop -> blocked.put(stop, "Finish the outstanding balloon supplies and willow branches."));
			return;
		}
		if (!prerequisites.isEmpty()) addDependencies(requires, suffix.get(0), prerequisites);
		LumbridgeTrip.addRemaining(chains, checkpointGates(suffix, blocked, requires, projected), skipped);
	}

	private void addElidRoute(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var prefix = elid.prefix();
		var reachable = checkpointGates(prefix, blocked, requires, projected);
		LumbridgeTrip.addRemaining(chains, reachable, skipped);
		if (reachable.size() < prefix.size() || prefix.stream().anyMatch(skipped::contains)) return;

		var finalDependencies = new TreeSet<Stop>();
		Stop entrance = prefix.isEmpty() ? null : prefix.get(prefix.size() - 1);
		boolean allChannelsAvailable = true;
		for (var channel : ElidProgress.Channel.values())
		{
			var lane = elid.lane(channel);
			if (lane.isEmpty()) continue;
			var available = checkpointGates(lane, blocked, requires, projected);
			LumbridgeTrip.addRemaining(chains, available, skipped);
			if (entrance != null && !available.isEmpty()) addDependencies(requires, lane.get(0), Set.of(entrance));
			allChannelsAvailable &= available.size() == lane.size() && lane.stream().noneMatch(skipped::contains);
			finalDependencies.add(channel.clear);
		}
		var suffix = elid.suffix();
		if (!allChannelsAvailable)
		{
			suffix.forEach(stop -> blocked.put(stop, "Clear all three water channels before speaking to the spirits."));
			return;
		}
		if (finalDependencies.isEmpty() && entrance != null) finalDependencies.add(entrance);
		if (!finalDependencies.isEmpty()) addDependencies(requires, suffix.get(0), finalDependencies);
		LumbridgeTrip.addRemaining(chains, suffix, skipped);
	}

	private void addScorpionRoute(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Set<Stop> skipped, Map<Stop, Map<Skill, Integer>> projected)
	{
		var opening = scorpions.opening();
		LumbridgeTrip.addRemaining(chains, opening, skipped);
		if (opening.stream().anyMatch(skipped::contains)) return;
		var lanes = List.of(scorpions.taverley(),
			scorpions.caught(ScorpionProgress.MONASTERY_SCORPION) ? List.<Stop>of() : List.of(SCR_MONASTERY),
			scorpions.caught(ScorpionProgress.OUTPOST_SCORPION) ? List.<Stop>of() : List.of(SCR_OUTPOST));
		var catches = new TreeSet<Stop>();
		boolean reachable = true;
		for (var lane : lanes)
		{
			if (lane.isEmpty()) continue;
			var available = checkpointGates(lane, blocked, requires, projected);
			LumbridgeTrip.addRemaining(chains, available, skipped);
			if (!opening.isEmpty() && !available.isEmpty()) addDependencies(requires, lane.get(0), Set.of(opening.get(opening.size() - 1)));
			reachable &= available.size() == lane.size() && lane.stream().noneMatch(skipped::contains);
			catches.add(lane.get(lane.size() - 1));
		}
		if (!reachable)
		{
			blocked.put(SCR_FINISH, "Catch all three scorpions in one cage before returning to Thormac.");
			return;
		}
		if (!catches.isEmpty()) addDependencies(requires, SCR_FINISH, catches);
		LumbridgeTrip.addRemaining(chains, List.of(SCR_FINISH), skipped);
	}

	private Map<Skill, Integer> checkpointSkills(Stop stop)
	{
		Map<Skill, Integer> skills;
		switch (stop.quest)
		{
			case FAMILY_CREST: skills = CrestProgress.skills(stop); break;
			case SPIRITS_OF_THE_ELID: skills = ElidProgress.skills(stop); break;
			case WATCHTOWER: skills = WatchtowerProgress.skills(stop); break;
			case EAGLES_PEAK: skills = EaglesPeakProgress.skills(stop); break;
			case TRIBAL_TOTEM: skills = stop == TOT_STAIRS ? Map.of(THIEVING, 21) : Map.of(); break;
			case SEA_SLUG: skills = witchaven.needsFiremaking(stop) ? Map.of(FIREMAKING, 30) : Map.of(); break;
			case LOST_CITY:
				skills = stop == LC_ENTRANA || stop == LC_BRANCH ? Map.of(WOODCUTTING, 36)
					: stop == LC_STAFF ? Map.of(CRAFTING, 31) : Map.of();
				break;
			case FAIRYTALE_II__CURE_A_QUEEN:
				skills = stop == FT2_STEAL ? Map.of(THIEVING, 40) : stop == FT2_FLOWER ? Map.of(FARMING, 49)
					: stop == FT2_POTION ? Map.of(HERBLORE, 57) : Map.of();
				break;
			case GHOSTS_AHOY: skills = morytania.ahoySkills(stop); break;
			case HAUNTED_MINE: skills = stop == HMI_FINISH ? Map.of(CRAFTING, 35) : Map.of(); break;
			case SHILO_VILLAGE:
				skills = shiloSkills(stop);
				break;
			case GRIM_TALES: skills = GrimTalesProgress.skills(stop); break;
			case TAI_BWO_WANNAI_TRIO: skills = TaiTrioProgress.skills(stop); break;
			case SCORPION_CATCHER: skills = stop == SCR_MONASTERY ? Map.of(PRAYER, 31) : Map.of(); break;
			case SHADES_OF_MORTTON:
				skills = stop == MOR_BREW ? Map.of(HERBLORE, 15)
					: stop == MOR_REPAIR || stop == MOR_SANCTITY ? Map.of(CRAFTING, 20)
					: stop == MOR_BURN ? Map.of(FIREMAKING, 5) : Map.of();
				break;
			case THE_SLUG_MENACE:
				skills = stop == SM_START ? Map.of(RUNECRAFT, 30, SLAYER, 30)
					: stop == SM_PAGE_ONE ? Map.of(THIEVING, 30)
					: stop == SM_REPAIR || stop == SM_SHAPE ? Map.of(CRAFTING, 30) : Map.of();
				break;
			case ELEMENTAL_WORKSHOP_I: case ELEMENTAL_WORKSHOP_II: skills = ElementalWorkshopProgress.skills(stop); break;
			case ENLIGHTENED_JOURNEY:
				skills = (stop == EJ_START && journey != null && journey.stage > 0 || stop == EJ_GRAND_TREE && grandTreeFlightActive)
					? Map.of() : JourneyProgress.skills(stop);
				break;
			case THE_GIANT_DWARF: skills = GiantDwarfProgress.skills(stop); break;
			case FORGETTABLE_TALE: skills = ForgettableProgress.skills(stop); break;
			case BETWEEN_A_ROCK: skills = BetweenRockProgress.skills(stop); break;
			case DEFENDER_OF_VARROCK: skills = stop == DOV_MINE ? Map.of(MINING, 14) : Map.of(); break;
			case WHILE_GUTHIX_SLEEPS: skills = guthix.skills(stop); break;
			case THE_TOURIST_TRAP: skills = TouristProgress.skills(stop); break;
			case DESERT_TREASURE: skills = ancient.skills(stop); break;
			case DEVIOUS_MINDS: skills = DeviousMindsProgress.skills(stop); break;
			case CURSE_OF_THE_EMPTY_LORD: skills = stop == CURSE_DHALAK_MONASTERY ? Map.of(PRAYER, 31) : Map.of(); break;
			case MY_ARMS_BIG_ADVENTURE: skills = MyArmProgress.skills(stop); break;
			case SWAN_SONG: skills = SwanSongProgress.skills(stop); break;
			case COLD_WAR: skills = ColdWarProgress.skills(stop); break;
			case MAKING_FRIENDS_WITH_MY_ARM: skills = WeissProgress.skills(stop); break;
			case ENAKHRAS_LAMENT: skills = EnakhraProgress.skills(stop); break;
			case THE_GOLEM: case SHADOW_OF_THE_STORM: skills = UzerProgress.skills(stop); break;
			case HORROR_FROM_THE_DEEP: skills = lighthouse.skills(stop); break;
			case SKIPPY_AND_THE_MOGRES: skills = stop == SKIP_BREW ? Map.of(COOKING, 20) : Map.of(); break;
			case THE_KNIGHTS_SWORD: skills = stop == KNIGHT_ORE ? Map.of(MINING, 10) : Map.of(); break;
			case BIG_CHOMPY_BIRD_HUNTING:
				skills = stop == CHOMPY_ARROWS ? Map.of(FLETCHING, 5)
					: stop == CHOMPY_HUNT ? Map.of(RANGED, 30)
					: stop == CHOMPY_COOK ? Map.of(COOKING, 30) : Map.of();
				break;
			case UNDERGROUND_PASS: skills = stop == UP_BRIDGE ? Map.of(RANGED, 25) : Map.of(); break;
			case REGICIDE:
				skills = stop == REG_PASS ? Map.of(AGILITY, 45)
					: (stop == REG_GUARD || stop == REG_TYRAS || stop == REG_CATAPULT) && !ElfTravel.insideTyras(player)
						? Map.of(AGILITY, 56) : Map.of();
				break;
			case RUM_DEAL: skills = RumDealProgress.skills(stop); break;
			case CABIN_FEVER: skills = CabinFeverProgress.skills(stop); break;
			case THE_GREAT_BRAIN_ROBBERY: skills = brainRobbery.skills(stop); break;
			case RAG_AND_BONE_MAN_II:
				skills = stop == RAG2_BASILISK ? Map.of(SLAYER, 40, DEFENCE, 20)
					: stop == RAG2_LIZARD ? Map.of(SLAYER, 22) : stop == RAG2_MOGRE ? Map.of(SLAYER, 32)
					: stop == RAG2_FIRE ? Map.of(AGILITY, 12) : Map.of();
				break;
			case ROYAL_TROUBLE:
				skills = stop == ROY_CREVICE || stop == ROY_TUNNEL ? Map.of(AGILITY, 40)
					: stop == ROY_BOSS ? Map.of(SLAYER, 40) : Map.of();
				break;
			case MOUNTAIN_DAUGHTER: skills = mountainDaughter.skills(stop); break;
			case THE_FREMENNIK_ISLES: skills = fremennikIsles.skills(stop, progress(stop)); break;
			case THE_FREMENNIK_EXILES: skills = stop == FX_ORE ? Map.of(MINING, 60) : Map.of(); break;
			case OLAFS_QUEST: skills = OlafsQuestProgress.skills(stop); break;
			case RECIPE_FOR_DISASTER_DWARF: case RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE:
			case RECIPE_FOR_DISASTER_PIRATE_PETE: case RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE:
			case RECIPE_FOR_DISASTER_EVIL_DAVE: case RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE:
			case RECIPE_FOR_DISASTER_SIR_AMIK_VARZE: case RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR:
			case RECIPE_FOR_DISASTER_FINALE:
				skills = stop == RFD_A_SHRINE && feastRescue.amikNeedsStaff()
					? Map.of(CRAFTING, 31) : FeastRescueProgress.skills(stop);
				break;
			case THE_DIG_SITE: skills = DigsiteProgress.skills(stop); break;
			case CREATURE_OF_FENKENSTRAIN: skills = FenkenstrainProgress.skills(stop); break;
			case THE_LOST_TRIBE: skills = LostTribeProgress.skills(stop, LostTribeProgress.inTunnels(player)); break;
			case DEATH_TO_THE_DORGESHUUN: skills = DorgeshuunProgress.skills(stop); break;
			case TEARS_OF_GUTHIX: skills = TearsProgress.skills(stop); break;
			case DARKNESS_OF_HALLOWVALE:
				if (stop == HALLOW_START) skills = Map.of(AGILITY, 26, CONSTRUCTION, 5, MAGIC, 33);
				else if (stop == HALLOW_POTS) skills = Map.of(AGILITY, 25, THIEVING, 22);
				else if (stop == HALLOW_BOOK) skills = Map.of(MAGIC, 33);
				else skills = Map.of();
				break;
			case IN_SEARCH_OF_THE_MYREQUE: skills = stop == SEARCH_BRIDGE ? Map.of(AGILITY, 25) : Map.of(); break;
			case IN_AID_OF_THE_MYREQUE:
				skills = stop == AID_ENCHANT ? Map.of(MAGIC, 7) : stop == AID_START ? Map.of(AGILITY, 25) : Map.of();
				break;
			case TEMPLE_OF_IKOV: skills = stop == IKOV_DISARM ? Map.of(THIEVING, 42) : Map.of(); break;
			case LEGENDS_QUEST: skills = legends.skills(stop); break;
			default: skills = Map.of(); break;
		}
		return skills;
	}

	private List<Stop> checkpointGates(List<Stop> stops, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires,
		Map<Stop, Map<Skill, Integer>> projected)
	{
		for (int index = 0; index < stops.size(); index++)
		{
			Stop stop = stops.get(index);
			var skills = checkpointSkills(stop);
			var dependencies = new TreeSet<Stop>();
			var reasons = new ArrayList<String>();
			Stop access = null;
			if ((stop == RAG2_COW || stop == RAG2_WEREWOLF || stop == RAG2_GHOUL || stop == RAG2_EXPERIMENT) && !hasSalvePassage())
				access = PIP_BLESS;
			if (stop == RAG2_EXPERIMENT && !ragExperimentAccess)
			{
				if (projected.containsKey(FEN_MEMORIAL)) dependencies.add(FEN_MEMORIAL);
				else reasons.add("Open the experiment cave during Creature of Fenkenstrain.");
			}
			if (stop == RAG2_MOGRE && !finished(SKIPPY_AND_THE_MOGRES)) access = MOGRE_ACCESS;
			if (access != null)
			{
				if (projected.containsKey(access)) dependencies.add(access);
				else reasons.add("Unlock access through " + access.quest.getName() + ".");
			}
			if (stop == RFD_A_VANILLA && states.get(LEGENDS_QUEST) == NOT_STARTED)
			{
				if (projected.containsKey(KHARAZI_ENTRY)) dependencies.add(KHARAZI_ENTRY);
				else reasons.add("Start Legends’ Quest to enter Kharazi Jungle and pick vanilla.");
			}
			if (stop == RFD_A_WOM && stages.getOrDefault(SWAN_SONG, 0) > 0 && stages.get(SWAN_SONG) < 70)
			{
				if (projected.containsKey(SWAN_HERMAN)) dependencies.add(SWAN_HERMAN);
				else reasons.add("Continue Swan Song until Herman asks you to help the colony, then return to the Wise Old Man.");
			}
			if (stop.quest == ENAKHRAS_LAMENT && items != null && items.ironman && (!items.bankAccess || items.bank.isPresent())
				&& enakhra.needsGranite(stop) && !enakhra.canMine(45) && (stop != EL_CAMEL || enakhra.phase >= 20))
				reasons.add("Obtain 5 kg granite at current Mining 45. Temporary boosts count.");
			if ((stop == WGS_HARRALLAK || stop == WGS_SLOANE) && !guildAccess(projected, dependencies))
				reasons.add("Enter the Warriors’ Guild with a combined base Attack and Strength of 130, or base 99 in either skill.");
			if (!standardSpellbook && (stop == ELID_KEY || stop == GIANT_RIGHT_BOOT || stop == HALLOW_BOOK || stop == AID_ENCHANT || stop == FC_CHRONOZON
				|| EnakhraProgress.casts(stop) || stop.quest == LEGENDS_QUEST && legends.needsOrb(stop)))
			{
				reasons.add("Use the standard spellbook for this checkpoint.");
			}
			var gaps = new ArrayList<SkillGap>();
			skills.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(requirement -> {
				Skill skill = requirement.getKey();
				int level = requirement.getValue();
				boolean fitLantern = stop == TOG_LENS && tears.lensNeedsBase()
					|| stop == WGS_LANTERN_SAPPHIRE && guthix.lantern.lensNeedsBase();
				boolean desertGate = stop.quest == DESERT_TREASURE && skill != FIREMAKING;
				boolean deviousGate = stop.quest == DEVIOUS_MINDS && skill == RUNECRAFT;
				boolean monasteryGate = stop == CURSE_DHALAK_MONASTERY || stop == SCR_MONASTERY;
				boolean minigameGate = stop.quest == MY_ARMS_BIG_ADVENTURE && skill == WOODCUTTING;
				boolean coldGate = stop == COLD_BONGOS || stop == COLD_START && skill != CRAFTING;
				boolean enakhraGate = stop.quest == ENAKHRAS_LAMENT && (skill == CRAFTING || skill == PRAYER);
				boolean baseRequired = stop == HALLOW_POTS || fitLantern || desertGate || deviousGate || monasteryGate || minigameGate
					|| stop == RAG2_BASILISK && skill == DEFENCE
					|| coldGate || stop == WEISS_START || enakhraGate || stop == RFD_M_NUTS || stop.quest == CABIN_FEVER
					|| stop.quest == THE_SLUG_MENACE || stop == FT2_STEAL
					|| stop.quest == THE_GREAT_BRAIN_ROBBERY || stop.quest == TAI_BWO_WANNAI_TRIO && skill == COOKING
					|| stop == CHOMPY_HUNT || stop == RFD_S_JUBBLY;
				if ((baseRequired ? levels : currentLevels).get(skill) >= level) return;
				if (stop.quest == SPIRITS_OF_THE_ELID && elid.boost(stop) != 0) return;
				if (desertGate && skill == SLAYER && projected.containsKey(PL_MASK))
				{
					dependencies.add(PL_MASK);
					return;
				}
				// A drained stat or Prayer-point requirement can recover without earning XP.
				boolean legendsBlessing = stop == LG_BLESS;
				if (levels.get(skill) < level && (skill != PRAYER || baseRequired || stop == RUM_BLESS || legendsBlessing))
				{
					int requiredXp = Experience.getXpForLevel(level) - xp.get(skill);
					if (requiredXp > 0)
					{
						var sources = projected.entrySet().stream()
							.filter(award -> award.getValue().getOrDefault(skill, 0) > 0)
							.sorted(Comparator.<Map.Entry<Stop, Map<Skill, Integer>>>comparingInt(award -> award.getValue().get(skill))
								.reversed().thenComparing(Map.Entry::getKey))
							.collect(java.util.stream.Collectors.toList());
						for (var source : sources)
						{
							dependencies.add(source.getKey());
							requiredXp -= source.getValue().get(skill);
							if (requiredXp <= 0) return;
						}
						if (skill != PRAYER || baseRequired || legendsBlessing)
						{
							gaps.add(new SkillGap(stop, skill, level, requiredXp));
						}
					}
				}
				String reason = monasteryGate ? "Have base Prayer 31 to climb the Edgeville Monastery ladder."
					: minigameGate ? "Have base Woodcutting 10 for Tai Bwo Wannai Cleanup."
					: enakhraGate || stop == RFD_M_NUTS || stop.quest == CABIN_FEVER || stop.quest == THE_GREAT_BRAIN_ROBBERY
						|| stop == CHOMPY_HUNT || stop == RFD_S_JUBBLY
						|| stop == TRIO_POISON || stop == FT2_STEAL
						? "Have base " + skill.getName() + " " + level + " for this checkpoint."
					: stop == RUM_BLESS ? "Have at least 47 current Prayer points before asking Davey to bless the wrench."
					: skill == PRAYER ? "Have at least 42 current Prayer points to bless the bowl."
					: baseRequired ? "Have base " + skill.getName() + " " + level
						+ (fitLantern ? " to replace a fitted bullseye lens." : desertGate || deviousGate
							? skill == SLAYER ? " for a facemask, or obtain the gas mask from Plague City." : " for this checkpoint."
							: " for the Meiyerditch rooftop route.")
					: "Have " + skill.getName() + " " + level + " here. Temporary boosts count.";
				var gap = gaps.isEmpty() ? null : gaps.get(gaps.size() - 1);
				reasons.add(gap != null && gap.getSkill() == skill
					? reason + " " + SkillGap.xpNeeded(gap.getXpAfterRewards()) + "." : reason);
			});
			if (!reasons.isEmpty())
			{
				if (gaps.size() == reasons.size()) checkpointSkillGaps.addAll(gaps);
				String reason = String.join(" ", reasons);
				stops.subList(index, stops.size()).forEach(next -> blocked.put(next, reason));
				return stops.subList(0, index);
			}
			if (!dependencies.isEmpty()) addDependencies(requires, stop, dependencies);
		}
		return stops;
	}

	private static void addDependencies(Map<Stop, Set<Stop>> requires, Stop stop, Set<Stop> dependencies)
	{
		var combined = new TreeSet<>(dependencies);
		combined.addAll(requires.getOrDefault(stop, Set.of()));
		requires.put(stop, Set.copyOf(combined));
	}

	private String fairyGate(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FT1_ENCHANT:
				return !owns(ItemID.VOLENCIA_MOSS) && fairyIngredients.stream().anyMatch(ingredient -> ingredient.getId() == ItemID.VOLENCIA_MOSS)
					&& !finished(JUNGLE_POTION) && stages.getOrDefault(JUNGLE_POTION, 0) < 7
					? "Advance Jungle Potion to the volencia moss step to collect Mortifer's untradeable ingredient." : null;
			case CheckpointId.FT2_RETURN:
				int growth = stages.get(FAIRYTALE_II__CURE_A_QUEEN);
				return growth > 0 && growth < 10 ? "Wait for the quest journal to confirm that Martin's crops have grown." : null;
			default:
				return null;
		}
	}

	private String favourGate(Stop stop)
	{
		// Check the current level at the actual action as well as the initial dialogue.
		if (stop == FAVOUR_TEA && progress(stop) < 85 && !owns(ItemID.CUP_GUTHIX_REST_3)
			&& currentLevels.get(HERBLORE) < 18)
		{
			return "Have Herblore 18 to make Guthix rest. Temporary boosts count.";
		}
		if (stop == FAVOUR_VANE && progress(stop) >= 180 && progress(stop) < 185 && currentLevels.get(SMITHING) < 30)
		{
			return "Have Smithing 30 to repair the weather vane. Temporary boosts count.";
		}
		if (stop == FAVOUR_POT && !owns(ItemID.POTLID) && !owns(ItemID.POTLID_UNFIRED)
			&& !owns(ItemID.FAVOUR_AIRTIGHT_POT) && currentLevels.get(CRAFTING) < 25)
		{
			return "Have Crafting 25 to make the pot lid. Temporary boosts count.";
		}
		return null;
	}

	private void addHeroes(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires, Set<Stop> skipped)
	{
		boolean starting = states.get(HEROES_QUEST) == NOT_STARTED;
		if (starting)
		{
			if (skipped.contains(HE_START)) return;
			chains.add(List.of(HE_START));
		}

		var finishes = new TreeSet<Stop>();
		if (starting) finishes.add(HE_START);
		boolean allProofsReachable = true;
		for (List<Stop> lane : heroes.lanes())
		{
			if (lane.isEmpty()) continue;
			var ready = new ArrayList<Stop>();
			String reason = null;
			for (Stop stop : lane)
			{
				if (reason == null)
				{
					if (skipped.contains(stop))
						reason = "Restore " + stop.title + " to complete this proof.";
					else
					{
						var gap = heroes.gate(stop);
						if (gap != null)
						{
							int missing = gap.getXpAfterRewards();
							reason = "Reach " + gap.getSkill().getName() + " " + gap.getLevel()
								+ (missing > 0 ? " (" + missing + " XP)" : "")
								+ ". Temporary boosts count.";
							if (missing > 0) checkpointSkillGaps.add(gap);
						}
					}
				}
				if (reason == null) ready.add(stop);
				else blocked.put(stop, reason);
			}
			if (!ready.isEmpty())
			{
				chains.add(List.copyOf(ready));
				if (starting) requires.put(ready.get(0), Set.of(HE_START));
				finishes.add(ready.get(ready.size() - 1));
			}
			if (reason != null) allProofsReachable = false;
		}

		if (!allProofsReachable) blocked.put(HE_FINISH, "Complete all three proofs for Achietties.");
		else if (!skipped.contains(HE_FINISH))
		{
			chains.add(List.of(HE_FINISH));
			if (!finishes.isEmpty()) requires.put(HE_FINISH, Set.copyOf(finishes));
		}
	}

	private List<String> blockers(Definition quest, Map<Stop, Map<Skill, Integer>> projected, Set<Stop> dependencies,
		List<List<Stop>> chains)
	{
		return blockers(quest, projected, dependencies, chains, null);
	}

	private List<String> blockers(Definition quest, Map<Stop, Map<Skill, Integer>> projected, Set<Stop> dependencies,
		List<List<Stop>> chains, List<SkillGap> skillGaps)
	{
		var reasons = new ArrayList<String>();
		if (quest.quest == BONE_VOYAGE && museum.kudos < MuseumProgress.BONE_VOYAGE_KUDOS && dependencies.isEmpty())
			reasons.add("Reach 100 Varrock Museum Kudos (" + museum.kudos + " observed)");
		for (Stop stop : quest.prerequisites)
		{
			if (stop == PIP_BLESS ? !hasSalvePassage() : !finished(stop.quest))
			{
				Stop projectedEnd = stop == HC_CERIL_FINISH && projected.containsKey(HC_HAZEEL_FINISH) ? HC_HAZEEL_FINISH : stop;
				if (projected.containsKey(projectedEnd))
				{
					dependencies.add(projectedEnd);
				}
				else
				{
					reasons.add(stop == PIP_BLESS ? "Complete Priest in Peril and obtain Drezel's blessing" : "Finish " + stop.quest.getName());
				}
			}
		}
		if (quest.quest == DREAM_MENTOR && !dreamCombatGate(projected, dependencies))
			reasons.add("Reach combat level 85 to start Dream Mentor (" + dream.combat(Map.of()) + " observed)");
		if (quest.quest == MONKEY_MADNESS_II && !grandTreeBalloon)
		{
			if (projected.containsKey(EJ_GRAND_TREE)) dependencies.add(EJ_GRAND_TREE);
			else reasons.add("Unlock the Grand Tree balloon route from Entrana.");
		}
		int requiredPoints = quest.quest == HEROES_QUEST ? 55
			: quest.quest == TEARS_OF_GUTHIX ? 43
			: quest.quest == BLACK_KNIGHTS_FORTRESS ? 12 : quest.quest == DRAGON_SLAYER_I || quest.quest == WANTED ? 32
			: quest.quest == BELOW_ICE_MOUNTAIN ? 16
			: quest.quest == LEGENDS_QUEST ? 107 : quest.quest == DRAGON_SLAYER_II ? 200
			: quest.quest == WHILE_GUTHIX_SLEEPS ? 180 : quest.quest == SWAN_SONG ? 100
			: quest.quest == RECIPE_FOR_DISASTER_FINALE ? 175 : quest.quest == ENLIGHTENED_JOURNEY ? 20 : 0;
		if (questPoints < requiredPoints)
		{
			int remainingPoints = requiredPoints - questPoints;
			var pointRewards = chains.stream().flatMap(List::stream).distinct()
				.filter(stop -> questPointsAt(stop) > 0)
				.sorted(Comparator.<Stop, Boolean>comparing(stop -> !dependencies.contains(stop))
					.thenComparing(Comparator.comparingInt(RegionalRoute::questPointsAt).reversed())
					.thenComparingInt(Stop::ordinal))
				.collect(java.util.stream.Collectors.toList());
			for (Stop stop : pointRewards)
			{
				dependencies.add(stop);
				remainingPoints -= questPointsAt(stop);
				if (remainingPoints <= 0) break;
			}
			if (remainingPoints > 0) reasons.add("Reach " + requiredPoints + " quest points to start " + quest.quest.getName());
		}
		var needs = new ArrayList<SkillGap>();
		quest.levels.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(gate -> {
			Skill skill = gate.getKey();
			if (levels.get(skill) >= gate.getValue()
				|| (quest.quest == ONE_SMALL_FAVOUR || quest.quest == EADGARS_RUSE || quest.quest == TROLL_ROMANCE)
					&& currentLevels.get(skill) >= gate.getValue())
			{
				return;
			}
			int deficit = Experience.getXpForLevel(gate.getValue()) - xp.get(skill);
			if (deficit <= 0)
			{
				reasons.add("Wait for base " + skill.getName() + " " + gate.getValue());
				return;
			}
			int requiredXp = deficit;
			var sources = projected.entrySet().stream()
				.filter(reward -> reward.getValue().getOrDefault(skill, 0) > 0)
				.sorted(Comparator.<Map.Entry<Stop, Map<Skill, Integer>>, Boolean>comparing(reward -> !dependencies.contains(reward.getKey()))
					.thenComparing(reward -> reward.getValue().get(skill) < requiredXp)
					.thenComparingInt(reward -> {
						int award = reward.getValue().get(skill);
						return award >= requiredXp ? award : -award;
					}))
				.collect(java.util.stream.Collectors.toList());
			for (var reward : sources)
			{
				deficit -= reward.getValue().get(skill);
				dependencies.add(reward.getKey());
				if (deficit <= 0)
				{
					return;
				}
			}
			reasons.add(SkillGap.describe(skill, gate.getValue(), deficit));
			needs.add(new SkillGap(quest.skillGateStop(), skill, gate.getValue(), deficit));
		});
		if (skillGaps != null && needs.size() == reasons.size()) skillGaps.addAll(needs);
		return reasons;
	}

	private static void addProjected(List<List<Stop>> chains, Map<Stop, Map<Skill, Integer>> rewards, Stop stop,
		Map<Skill, Integer> amounts)
	{
		if (chains.stream().anyMatch(chain -> chain.contains(stop)))
		{
			rewards.put(stop, amounts);
		}
	}

	private boolean dreamCombatGate(Map<Stop, Map<Skill, Integer>> projected, Set<Stop> dependencies)
	{
		if (dream.combat(Map.of()) >= DreamMentorProgress.REQUIRED_COMBAT) return true;
		var gains = new EnumMap<Skill, Integer>(Skill.class);
		var needed = new TreeSet<Stop>();
		var sources = projected.entrySet().stream()
			.filter(entry -> entry.getValue().keySet().stream().anyMatch(DreamMentorProgress.COMBAT_SKILLS::contains))
			.sorted(Comparator.<Map.Entry<Stop, Map<Skill, Integer>>, Boolean>comparing(entry -> !dependencies.contains(entry.getKey()))
				.thenComparing(Comparator.comparingInt((Map.Entry<Stop, Map<Skill, Integer>> entry) -> entry.getValue().entrySet().stream()
					.filter(reward -> DreamMentorProgress.COMBAT_SKILLS.contains(reward.getKey())).mapToInt(Map.Entry::getValue).sum()).reversed())
				.thenComparing(Map.Entry::getKey))
			.collect(java.util.stream.Collectors.toList());
		for (var reward : sources)
		{
			reward.getValue().forEach((skill, xpAward) -> gains.merge(skill, xpAward, Integer::sum));
			needed.add(reward.getKey());
			if (dream.combat(gains) >= DreamMentorProgress.REQUIRED_COMBAT)
			{
				dependencies.addAll(needed);
				return true;
			}
		}
		return false;
	}

	private void addRegionalProjection(List<List<Stop>> chains, Map<Stop, Map<Skill, Integer>> rewards, Definition quest)
	{
		if (quest.quest == HAZEEL_CULT)
		{
			addProjected(chains, rewards, HC_CERIL_FINISH, quest.rewards);
			addProjected(chains, rewards, HC_HAZEEL_FINISH, quest.rewards);
		}
		else if (quest.quest == PRIEST_IN_PERIL)
		{
			addProjected(chains, rewards, PIP_REWARD, quest.rewards);
			addProjected(chains, rewards, PIP_BLESS, Map.of());
		}
		else addProjected(chains, rewards, quest.finish(), quest.quest == OBSERVATORY_QUEST ? observatory.forecast() : quest.rewards);
		// The hand-in carries the points award. The last lamp is the prerequisite for later quests.
		if (quest.quest == ONE_SMALL_FAVOUR) addProjected(chains, rewards, FAVOUR_FINISH, Map.of());
		if (quest.quest == PLAGUE_CITY) addProjected(chains, rewards, PL_MASK, Map.of());
		if (quest.quest == CREATURE_OF_FENKENSTRAIN) addProjected(chains, rewards, FEN_MEMORIAL, Map.of());
		if (quest.quest == LEGENDS_QUEST) addProjected(chains, rewards, LG_START, Map.of());
		if (quest.quest == SWAN_SONG) addProjected(chains, rewards, SWAN_HERMAN, Map.of());
		if (quest.quest == DESERT_TREASURE)
		{
			addProjected(chains, rewards, DT1_SHADOW_RING, Map.of());
			addProjected(chains, rewards, DT1_SHADOW_REPLACE, Map.of());
		}
		if (quest.quest == PANDEMONIUM) addProjected(chains, rewards, PAND_DELIVER, Map.of(Skill.SAILING, 100));
		if (quest.quest == DADDYS_HOME)
			for (var piece : YarloProgress.Furniture.values())
				addProjected(chains, rewards, piece.stop, Map.of(CONSTRUCTION, piece.xp));
		if (quest.quest == PRYING_TIMES)
		{
			addProjected(chains, rewards, PT_DELIVER, Map.of(Skill.SAILING, 150));
			addProjected(chains, rewards, PT_STOUT, Map.of(Skill.SAILING, 75));
		}
		if (quest.quest == TROUBLED_TORTUGANS)
			for (var repair : ConchProgress.Repair.values())
				addProjected(chains, rewards, repair.stop, Map.of(CONSTRUCTION, 80));
		if (quest.quest == THE_PATH_OF_GLOUPHRIE)
			addProjected(chains, rewards, PATH_HAZELMERE, PATH_LAMP_XP);
		if (quest.quest == HIS_FAITHFUL_SERVANTS) addProjected(chains, rewards, HFS_LAMP, BarrowsProgress.LAMP_XP);
		if (quest.quest == RAG_AND_BONE_MAN_III)
		{
			addProjected(chains, rewards, RAG3_PRAYER, Map.of(PRAYER, RagThirdProgress.LAMP_XP));
			addProjected(chains, rewards, RAG3_SLAYER, Map.of(SLAYER, RagThirdProgress.LAMP_XP));
		}
		if (quest.quest == CONTACT)
			addProjected(chains, rewards, CT_LAMP, Map.of(contact.lampSkill, contact.wishes * ContactProgress.LAMP_XP));
	}

	private boolean guildAccess(Map<Stop, Map<Skill, Integer>> projected, Set<Stop> dependencies)
	{
		int baseAttack = levels.get(ATTACK);
		int baseStrength = levels.get(STRENGTH);
		if (hasWarriorsGuildAccess()) return true;
		int attackXp = xp.get(ATTACK);
		int strengthXp = xp.get(STRENGTH);
		var needed = new TreeSet<Stop>();
		for (var source : projected.entrySet())
		{
			int attackGain = source.getValue().getOrDefault(ATTACK, 0);
			int strengthGain = source.getValue().getOrDefault(STRENGTH, 0);
			if (attackGain <= 0 && strengthGain <= 0) continue;
			attackXp += attackGain;
			strengthXp += strengthGain;
			needed.add(source.getKey());
			if (guildLevels(Math.max(baseAttack, Experience.getLevelForXp(attackXp)),
				Math.max(baseStrength, Experience.getLevelForXp(strengthXp))))
			{
				dependencies.addAll(needed);
				return true;
			}
		}
		return false;
	}

	boolean hasWarriorsGuildAccess()
	{
		return members && guildLevels(levels.get(ATTACK), levels.get(STRENGTH));
	}

	private static boolean guildLevels(int attack, int strength)
	{
		return attack >= 99 || strength >= 99 || attack + strength >= 130;
	}

	// Count only reviewed point awards at scheduled claim steps. Other earned points come from the live varp.
	static int questPointsAt(Stop stop)
	{
		if (stop == MOR_FINISH) return 3;
		if (stop == HMI_FINISH || stop == SHF_FINISH) return 2;
		if (stop == DAD_FINISH || stop == RUFF_FINISH || stop == BAW_FINISH) return 1;
		if (stop == MYS_FINISH || stop == FDR_FINISH) return 1;
		if (stop == CORS_FINISH) return 2;
		if (stop == SCR_FINISH || stop == ANTI_FINISH || stop == MILK_FINISH) return 1;
		if (stop == LEAF_FINISH || stop == FFG_FINISH || stop == TRIO_FINISH) return 2;
		if (stop == GRIM_FINISH) return 1;
		if (stop == GA_FINISH || stop == MBA_FINISH || stop == WOTW_FINISH) return 1;
		if (stop == OBS_FINISH || stop == RAT_FINISH) return 2;
		if (stop == WT_FINISH || stop == MM2_FINISH) return 4;
		if (stop == EP_FINISH || stop == RR_FINISH) return 2;
		if (stop == AFL_FINISH || stop == EW1_FINISH || stop == EW2_FINISH
			|| stop == CW_FINISH || stop == MONK_FINISH || stop == TOT_FINISH || stop == SEA_FINISH || stop == SM_FINISH
			|| stop == TT_FINISH || stop == PT_FINISH || stop == CA_FINISH || stop == CQ_FINISH) return 1;
		switch (stop.ordinal())
		{
			case CheckpointId.MC_FINISH: return 6;
			case CheckpointId.GOBLIN_FINISH:
			case CheckpointId.ROMEO_FINISH:
			case CheckpointId.GRAND_STONE: return 5;
			case CheckpointId.WH_FINISH:
			case CheckpointId.ERNEST_FINISH: return 4;
			case CheckpointId.SONG_FINISH:
			case CheckpointId.HERD_FINISH:
			case CheckpointId.DRUID_FINISH:
			case CheckpointId.LG_FINISH: return 4;
			case CheckpointId.MM_SUSPECT: return 3;
			case CheckpointId.MM_REWARD:
			case CheckpointId.ALI_FINISH:
			case CheckpointId.BK_FINISH: return 3;
			case CheckpointId.BIO_FINISH:
			case CheckpointId.REG_FINISH:
			case CheckpointId.LC_FINISH:
			case CheckpointId.HISTORY_FINISH:
			case CheckpointId.DAWN_FINISH: return 3;
			case CheckpointId.UP_FINISH: return 5;
			case CheckpointId.HG_FINISH:
			case CheckpointId.DS_FINISH:
			case CheckpointId.CHOMPY_FINISH:
			case CheckpointId.ME1_FINISH:
			case CheckpointId.ME2_FINISH:
			case CheckpointId.FT1_FINISH:
			case CheckpointId.FT2_FINISH:
			case CheckpointId.ROMANCE_FINISH:
			case CheckpointId.NATURE_FINISH:
			case CheckpointId.AHOY_FINISH:
			case CheckpointId.SHILO_FINISH:
			case CheckpointId.FAVOUR_FINISH:
			case CheckpointId.MOON_FINISH:
			case CheckpointId.HEART_FINISH:
			case CheckpointId.SHAD_FINISH:
			case CheckpointId.ISLE_FINISH:
			case CheckpointId.PATH_HAZELMERE:
			case CheckpointId.IC_FINISH:
			case CheckpointId.BCS_FINISH:
			case CheckpointId.ELID_FINISH:
			case CheckpointId.DIV_FINISH:
			case CheckpointId.EYES_REPORT:
			case CheckpointId.TREE_REWARD:
			case CheckpointId.TC_FINISH: return 2;
			case CheckpointId.CT_FINISH:
			case CheckpointId.EJ_FINISH:
			case CheckpointId.FINISH_COOK:
			case CheckpointId.HELP_FRED:
			case CheckpointId.RETURN_NOTES:
			case CheckpointId.RETURN_CASKET:
			case CheckpointId.TUTORIAL_MAGIC:
			case CheckpointId.KOUREND_FINISH:
			case CheckpointId.QUEEN_HAND_IN:
			case CheckpointId.DEPTHS_RETURN:
			case CheckpointId.ASCENT_FINISH:
			case CheckpointId.TOWER_REPORT:
			case CheckpointId.TALE_FINISH:
			case CheckpointId.FROG_FINISH:
			case CheckpointId.PIP_REWARD:
			case CheckpointId.DORIC_DELIVER:
			case CheckpointId.REST_FINISH:
			case CheckpointId.ARRAV_FINISH:
			case CheckpointId.KR_FINISH:
			case CheckpointId.PL_FINISH:
			case CheckpointId.ROV_FINISH:
			case CheckpointId.DEATH_FINISH:
			case CheckpointId.TS_FINISH:
			case CheckpointId.EAD_FINISH:
			case CheckpointId.JUNGLE_FINISH:
			case CheckpointId.PORC_REWARD:
			case CheckpointId.SUN_FINISH:
			case CheckpointId.PROM_FINISH:
			case CheckpointId.MEAT_FINISH:
			case CheckpointId.EGG_FINISH:
			case CheckpointId.HE_FINISH:
			case CheckpointId.FALL_CHALICE:
			case CheckpointId.FC_FINISH:
			case CheckpointId.GC_FINISH:
			case CheckpointId.SLICE_FINISH:
			case CheckpointId.PAND_FINISH:
			case CheckpointId.BIM_FINISH:
			case CheckpointId.WLB_FINISH:
			case CheckpointId.SAND_FINISH:
			case CheckpointId.FEUD_FINISH:
			case CheckpointId.FISHCON_FINISH: case CheckpointId.CANNON_FINISH:
			case CheckpointId.AN_FINISH: return 1;
			case CheckpointId.ROCK_FINISH:
			case CheckpointId.LOTG_FINISH:
			case CheckpointId.DOV_FINISH:
			case CheckpointId.COA_FINISH:
			case CheckpointId.FA_FINISH:
			case CheckpointId.TOUR_FINISH:
			case CheckpointId.FORGET_FINISH:
			case CheckpointId.GIANT_FINISH:
			case CheckpointId.DG_FINISH: return 2;
			case CheckpointId.DT1_FINISH: return 3;
			case CheckpointId.DEV_FINISH: return 1;
			case CheckpointId.HC_CERIL_FINISH: case CheckpointId.HC_HAZEEL_FINISH: return 1;
			case CheckpointId.ARM_FINISH: return 1;
			case CheckpointId.SWAN_FINISH: return 2;
			case CheckpointId.COLD_FINISH: return 1;
			case CheckpointId.WEISS_FINISH: return 2;
			case CheckpointId.HFD_MOTHER:
			case CheckpointId.EL_FINISH:
			case CheckpointId.NORTH_FINISH: return 2;
			case CheckpointId.GD_FINISH: return 1;
			case CheckpointId.BV_FINISH: return 1;
			case CheckpointId.FR_FINISH: return 3;
			case CheckpointId.LD_FINISH: return 2;
			case CheckpointId.DM_FINISH: return 2;
			case CheckpointId.DT2_FINISH: case CheckpointId.D2_FINISH: case CheckpointId.WGS_FINISH: return 5;
			case CheckpointId.GLM_FINISH: case CheckpointId.STORM_FINISH: case CheckpointId.RFO_FINISH: case CheckpointId.TEMPLE_FINISH: return 1;
			case CheckpointId.RFD_D_FINISH: case CheckpointId.RFD_G_FINISH: case CheckpointId.RFD_P_FINISH: case CheckpointId.RFD_L_FINISH: return 1;
			case CheckpointId.RFD_E_FINISH: case CheckpointId.RFD_S_FINISH: return 1;
			case CheckpointId.RFD_A_FINISH: case CheckpointId.RFD_M_FINISH: case CheckpointId.RFD_F_FINISH: return 1;
			case CheckpointId.MIZGOG_FINISH: case CheckpointId.KNIGHT_FINISH: case CheckpointId.HETTY_FINISH: return 1;
			case CheckpointId.ZOG_FINISH: return 1;
			case CheckpointId.PTR_FINISH: return 2;
			case CheckpointId.RUM_FINISH: return 2;
			case CheckpointId.CFV_FINISH: return 2;
			case CheckpointId.BRA_FINISH: return 2;
			case CheckpointId.SOUL_FINISH: return 1;
			case CheckpointId.TOL_FINISH: return 2;
			case CheckpointId.RAG1_FINISH: case CheckpointId.RAG2_FINISH: return 1;
			case CheckpointId.RAG3_FINISH: return 3;
			case CheckpointId.THR_FINISH: case CheckpointId.ROY_FINISH: return 1;
			case CheckpointId.MD_FINISH: return 2;
			case CheckpointId.FI_FINISH: return 1;
			case CheckpointId.FX_FINISH: return 2;
			case CheckpointId.OL_FINISH: return 1;
			case CheckpointId.GY_FINISH: return 3;
			case CheckpointId.BLOOD_FINISH: return 4;
			case CheckpointId.FEN_FINISH: return 2;
			case CheckpointId.TRIBE_FINISH: return 1;
			case CheckpointId.DORG_FINISH: return 1;
			case CheckpointId.TOG_FINISH: return 1;
			case CheckpointId.GOT_FINISH: return 2;
			case CheckpointId.DEMON_BANISH:
			case CheckpointId.VAMP_FIGHT: return 3;
			case CheckpointId.IKOV_FINISH:
			case CheckpointId.RECRUIT_FINISH:
			case CheckpointId.HOPE_FINISH:
			case CheckpointId.WANTED_FINISH: return 1;
			case CheckpointId.SEARCH_FINISH:
			case CheckpointId.HALLOW_FINISH:
			case CheckpointId.SIN_FINISH:
			case CheckpointId.NIGHT_FINISH:
			case CheckpointId.AID_FINISH: return 2;
			default: return 0;
		}
	}

	private List<Stop> remaining(Definition definition)
	{
		int stage = stages.get(definition.quest);
		if (definition.quest == RECRUITMENT_DRIVE && stage == 1)
			return tail(definition, TempleKnightProgress.inTrials(player) ? RECRUIT_FINISH : RECRUIT_CLEAR);
		if (definition.quest == WANTED)
			return templeKnights.remaining(definition.stops);
		if (definition.quest == VAMPYRE_SLAYER)
		{
			if (stage == 1) return tail(definition, owns(ItemID.GARLIC) ? VAMP_HARLOW : VAMP_GARLIC);
			if (stage == 2 && items != null && !owns(ItemID.STAKE)) return tail(definition, VAMP_HARLOW);
		}
		if (definition.quest == ANOTHER_SLICE_OF_HAM) return sliceRemaining(definition, stage);
		if (definition.quest == LAND_OF_THE_GOBLINS) return goblinTempleRemaining(definition, stage);
		if (definition.quest == PANDEMONIUM) return pandemoniumRemaining(definition, stage);
		if (definition.quest == WHAT_LIES_BELOW) return whatLiesRemaining(definition, stage);
		if (definition.quest == DEFENDER_OF_VARROCK) return defenderRemaining(stage);
		if (definition.quest == THE_CURSE_OF_ARRAV) return curseArravRemaining(definition, stage);
		if (definition.quest == FIGHT_ARENA) return fightArenaRemaining(stage);
		if (definition.quest == THE_HAND_IN_THE_SAND) return handSandRemaining(stage);
		if (definition.quest == THE_FEUD) return feud.remaining(stage);
		if (definition.quest == THE_TOURIST_TRAP) return tourist.remaining(stage);
		if (definition.quest == DEVIOUS_MINDS) return devious.remaining();
		if (definition.quest == HAZEEL_CULT) return hazeel.remaining();
		if (definition.quest == MY_ARMS_BIG_ADVENTURE) return myArm.remaining();
		if (definition.quest == SWAN_SONG) return swan.remaining();
		if (definition.quest == COLD_WAR) return coldWar.remaining();
		if (definition.quest == MAKING_FRIENDS_WITH_MY_ARM) return weiss.remaining();
		if (definition.quest == ENAKHRAS_LAMENT) return enakhra.remaining();
		if (definition.quest == DESERT_TREASURE_II) return desertTwo.remaining();
		if (definition.quest == THE_GOLEM) return uzer.golem();
		if (definition.quest == SHADOW_OF_THE_STORM) return uzer.storm();
		if (definition.quest == WITCHS_HOUSE) return witchHouse.remaining();
		if (definition.quest == ALFRED_GRIMHANDS_BARCRAWL) return barcrawl.remaining();
		if (definition.quest == HORROR_FROM_THE_DEEP) return lighthouse.remaining();
		if (definition.quest == RECIPE_FOR_DISASTER_START) return feastOpening.remaining();
		if (FeastRescueProgress.covers(definition.quest)) return feastRescue.remaining(definition.quest, stage);
		if (definition.quest == SKIPPY_AND_THE_MOGRES) return remainingSkippy(stage);
		if (definition.quest == IMP_CATCHER) return EarlyQuestProgress.impCatcher(this::owns);
		if (definition.quest == THE_KNIGHTS_SWORD)
			return EarlyQuestProgress.knightsSword(stage, finished(THE_GIANT_DWARF), this::owns);
		if (definition.quest == WITCHS_POTION) return EarlyQuestProgress.witchsPotion(stage, this::owns);
		if (definition.quest == ZOGRE_FLESH_EATERS) return zogre.remaining(stage);
		if (definition.quest == PIRATES_TREASURE) return pirateTreasure.remaining(stage);
		if (definition.quest == RUM_DEAL) return rumDeal.remaining(stage);
		if (definition.quest == CABIN_FEVER) return cabinFever.remaining(stage);
		if (definition.quest == THE_GREAT_BRAIN_ROBBERY) return brainRobbery.remaining(stage);
		if (definition.quest == A_SOULS_BANE) return soulBane.remaining(stage);
		if (definition.quest == TOWER_OF_LIFE) return towerOfLife.remaining(stage);
		if (definition.quest == RAG_AND_BONE_MAN_I) return ragFirst.remaining(stage);
		if (definition.quest == RAG_AND_BONE_MAN_II) return ragSecond.remaining(stage);
		if (definition.quest == RAG_AND_BONE_MAN_III) return ragThird.remaining(stage);
		if (definition.quest == THRONE_OF_MISCELLANIA) return miscellania.throne(stage);
		if (definition.quest == ROYAL_TROUBLE) return miscellania.royal(stage);
		if (definition.quest == MOUNTAIN_DAUGHTER) return mountainDaughter.remaining(stage);
		if (definition.quest == THE_FREMENNIK_ISLES) return fremennikIsles.remaining(stage);
		if (definition.quest == OLAFS_QUEST) return olaf.remaining(stage);
		if (definition.quest == THE_GRAVEYARD) return graveyard.remaining();
		if (definition.quest == PRINCE_ALI_RESCUE) return princeAli.remaining();
		if (definition.quest == CONTACT) return contact.remaining();
		if (definition.quest == WATCHTOWER) return watchtower.remaining();
		if (definition.quest == MONKEY_MADNESS_II) return monkeyTwo.remaining();
		if (definition.quest == EAGLES_PEAK)
		{
			var route = new ArrayList<>(eaglesPeak.prefix());
			eaglesPeak.chambers().forEach(route::addAll);
			route.addAll(eaglesPeak.suffix());
			return route;
		}
		if (definition.quest == AT_FIRST_LIGHT) return firstLight.remaining();
		if (definition.quest == HAUNTED_MINE) return hauntedMine.remaining();
		if (definition.quest == SHADES_OF_MORTTON) return mortton.remaining();
		if (definition.quest == A_SHELL_OF_A_FRIEND) return snail.remaining();
		if (definition.quest == DADDYS_HOME) return yarlo.remaining();
		if (definition.quest == A_RUFF_SITUATION) return ruff.remaining();
		if (definition.quest == THE_BIRDS_AND_THE_WASPS) return beeFarm.remaining();
		if (definition.quest == MISTHALIN_MYSTERY) return manorMystery.remaining();
		if (definition.quest == THE_CORSAIR_CURSE) return corsair.remaining();
		if (definition.quest == SLEEPING_GIANTS) return foundry.remaining();
		if (definition.quest == OBSERVATORY_QUEST) return observatory.remaining();
		if (definition.quest == FALLEN_FROM_GRACE) return fallenGrace.remaining();
		if (definition.quest == GRIM_TALES) return grim.remaining();
		if (definition.quest == TAI_BWO_WANNAI_TRIO) return taiTrio.remaining();
		if (definition.quest == GETTING_AHEAD) return gettingAhead.remaining();
		if (definition.quest == MUDFOOTS_BIG_ADVENTURE) return mudfoot.remaining();
		if (definition.quest == THE_WRITINGS_ON_THE_WALL) return writing.remaining();
		if (definition.quest == A_NEW_LEAF) return leaf.remaining();
		if (definition.quest == ETHICALLY_ACQUIRED_ANTIQUITIES) return antiquities.remaining();
		if (definition.quest == THE_IDES_OF_MILK) return milk.remaining();
		if (definition.quest == SCORPION_CATCHER) return scorpions.remaining();
		if (definition.quest == RATCATCHERS) return ratcatchers.remaining();
		if (definition.quest == PRYING_TIMES) return earlySailing.prying();
		if (definition.quest == CURRENT_AFFAIRS) return earlySailing.affairs();
		if (definition.quest == CRAB_QUEST) return earlySailing.crab();
		if (definition.quest == TROUBLED_TORTUGANS) return conch.tortugans();
		if (definition.quest == THE_RED_REEF) return conch.reef();
		if (definition.quest == SEA_SLUG) return witchaven.sea();
		if (definition.quest == THE_SLUG_MENACE)
		{
			var stops = new ArrayList<>(witchaven.menacePrefix());
			if (witchaven.menaceStage < 12 && witchaven.missingBlanks() > 0) stops.add(SM_SHAPE);
			stops.addAll(witchaven.altars());
			stops.addAll(witchaven.menaceSuffix());
			return stops;
		}
		if (definition.quest == CLOCK_TOWER) return ardougneQuests.tower();
		if (definition.quest == MONKS_FRIEND) return ardougneQuests.monk();
		if (definition.quest == TRIBAL_TOTEM) return ardougneQuests.totem();
		if (definition.quest == ELEMENTAL_WORKSHOP_I) return elementalWorkshop.first();
		if (definition.quest == ELEMENTAL_WORKSHOP_II) return elementalWorkshop.second(false);
		if (definition.quest == BENEATH_CURSED_SANDS) return cursedSands.remaining();
		if (definition.quest == ENLIGHTENED_JOURNEY)
		{
			var plan = new ArrayList<>(journey.prefix());
			plan.addAll(journey.materials());
			plan.addAll(journey.willow());
			plan.addAll(journey.suffix());
			return plan;
		}
		if (definition.quest == SPIRITS_OF_THE_ELID)
		{
			var plan = new ArrayList<>(elid.prefix());
			for (var channel : ElidProgress.Channel.values()) plan.addAll(elid.lane(channel));
			plan.addAll(elid.suffix());
			return plan;
		}
		if (definition.quest == THE_FREMENNIK_EXILES)
		{
			var exiles = new ArrayList<>(fremennikExiles.prefix());
			if (fremennikExiles.needsSeal()) exiles.add(FX_SEAL);
			fremennikExiles.components().forEach(exiles::addAll);
			exiles.addAll(fremennikExiles.suffix());
			return exiles;
		}
		if (definition.quest == SECRETS_OF_THE_NORTH) return north.remaining();
		if (definition.quest == THE_GARDEN_OF_DEATH) return deathGarden.remaining();
		if (definition.quest == HIS_FAITHFUL_SERVANTS) return barrows.remaining();
		if (definition.quest == WHILE_GUTHIX_SLEEPS) return guthix.remaining(definition.stops, definition.boundaries);
		if (definition.quest == BETWEEN_A_ROCK) return betweenRockRemaining(definition, stage);
		if (definition.quest == FORGETTABLE_TALE) return forgettableRemaining(definition, stage);
		if (definition.quest == THE_GIANT_DWARF)
		{
			if (stage < 20)
			{
				var stops = new ArrayList<Stop>();
				if (stage < 5) stops.add(GIANT_START);
				if (stage < 10) stops.add(GIANT_VELDABAN);
				stops.add(GIANT_SCULPTOR);
				stops.addAll(giantDwarf.sculpture());
				return stops;
			}
			if (stage < 30) return giantDwarf.sculpture();
			// Orders and the director's hand-in share stage 30. Membership shows which is still due.
			if (stage < 40) return giantDwarf.company.isEmpty()
				? List.of(GIANT_ORDERS, GIANT_SUPPORT, GIANT_FINISH)
				: List.of(GIANT_SUPPORT, GIANT_FINISH);
			return List.of(GIANT_FINISH);
		}
		if (definition.quest == FISHING_CONTEST) return dwarven.fishingRemaining(stage, player);
		if (definition.quest == DWARF_CANNON)
		{
			Stop next = dwarven.cannonNext(stage);
			if (next != null) return tail(definition, next);
		}
		if (definition.quest == THE_BLOOD_MOON_RISES)
		{
			Stop next = bloodMoon.next();
			if (next != null) return tail(definition, next);
		}
		if (definition.quest == A_NIGHT_AT_THE_THEATRE)
		{
			List<Stop> remaining = theatre.remaining(definition.stops);
			if (remaining != null) return remaining;
		}
		if (definition.quest == SINS_OF_THE_FATHER && sins.next() != null)
			return tail(definition, sins.next());
		if (definition.quest == A_TASTE_OF_HOPE)
		{
			Stop next = tasteOfHope.next();
			if (next == HOPE_RECLAIM_ROD) return List.of(next, HOPE_ASSEMBLE, HOPE_ARM, HOPE_KAEL, HOPE_RANIS, HOPE_DEBRIEF, HOPE_FINISH);
			if (next != null) return tail(definition, next);
		}
		if (definition.quest == DARKNESS_OF_HALLOWVALE)
		{
			List<Stop> remaining = hallowvale.remaining(definition.stops, player);
			if (remaining != null) return remaining;
		}
		if (definition.quest == IN_SEARCH_OF_THE_MYREQUE || definition.quest == IN_AID_OF_THE_MYREQUE)
		{
			Stop next = myreque.next(definition.quest, player);
			if (next != null) return tail(definition, next);
		}
		if (definition.quest == GERTRUDES_CAT)
		{
			Stop next = cats.gertrudeStop(stage);
			if (next != null) return tail(definition, next);
		}
		if (definition.quest == FAMILY_CREST)
		{
			Stop next = crest.next(stage);
			if (next != null) return tail(definition, next);
		}
		if (definition.quest == LEGENDS_QUEST)
		{
			List<Stop> remaining = legends.remaining(definition.stops);
			if (remaining != null) return remaining;
		}
		if (definition.quest == HEROES_QUEST) return List.of(HE_START);
		if (definition.quest == DRAGON_SLAYER_I)
			return dragon.remaining(player, this::owns, owns(ItemID.ANTIDRAGONBREATHSHIELD));
		if (definition.quest == SHIELD_OF_ARRAV_PHOENIX_GANG)
			return arrav.remaining(this::owns, items == null ? 0
				: items.carried(ItemID.PHOENIX_CROSSBOW) + items.banked(ItemID.PHOENIX_CROSSBOW));
		int whistles = definition.quest == HOLY_GRAIL && items != null
			? items.carried(ItemID.MAGIC_WHISTLE) + items.banked(ItemID.MAGIC_WHISTLE) : 0;
		Stop camelot = CamelotProgress.next(definition.quest, stage, player, this::owns, whistles, murderEvidence);
		if (camelot != null) return tail(definition, camelot);
		if (definition.quest == SONG_OF_THE_ELVES)
		{
			List<Stop> remaining = song.remaining(definition.stops, this::owns);
			if (remaining != null) return remaining;
		}
		if (definition.quest == GOBLIN_DIPLOMACY) return goblinRemaining(stage);
		if (definition.quest == ERNEST_THE_CHICKEN && stage >= 1) return ernestRemaining();
		List<Stop> troll = trollRemaining(definition, stage);
		if (troll != null) return troll;
		List<Stop> fairy = fairyRemaining(definition, stage);
		if (fairy != null) return fairy;
		List<Stop> elf = elfRemaining(definition, stage);
		if (elf != null) return elf;
		List<Stop> mourningStops = mourningRemaining(definition, stage);
		if (mourningStops != null) return mourningStops;
		int index = definition.boundaries.length - 1;
		while (index > 0 && stage < definition.boundaries[index])
		{
			index--;
		}
		if (definition.quest == ICTHLARINS_LITTLE_HELPER)
			return cats.littleRoute(definition.stops, definition.stops.get(index), finished(GERTRUDES_CAT));
		if (definition.quest == A_TAIL_OF_TWO_CATS)
			return cats.tailRoute(definition.stops, definition.stops.get(index));
		if (definition.quest == ANIMAL_MAGNETISM)
			return ava.remaining(definition.stops, definition.stops.get(index));
		if (definition.quest == THE_DIG_SITE)
		{
			Stop head = stage == 2 ? DG_STUDY_ONE : stage == 3 ? DG_STUDY_TWO : stage == 4 ? DG_STUDY_THREE
				: digsite.head(definition.stops.get(index));
			return tail(definition, head);
		}
		if (definition.quest == BONE_VOYAGE)
			return boneVoyage.remaining(definition.stops, stage == 25 ? BV_CHARM : definition.stops.get(index));
		if (definition.quest == LUNAR_DIPLOMACY)
			return lunar.remaining(definition.stops, definition.stops.get(index));
		if (definition.quest == DREAM_MENTOR)
			return dream.remaining(definition.stops, definition.stops.get(index));
		if (definition.quest == DRAGON_SLAYER_II)
			return dragonTwo.remaining(definition.stops, definition.stops.get(index));
		if (definition.quest == CREATURE_OF_FENKENSTRAIN)
			return fenkenstrain.remaining(definition.stops, definition.stops.get(index));
		if (definition.quest == THE_LOST_TRIBE)
			return lostTribe.remaining(definition.stops, definition.stops.get(index));
		if (definition.quest == DEATH_TO_THE_DORGESHUUN)
			return dorgeshuun.remaining(definition.stops, definition.stops.get(index));
		if (definition.quest == TEARS_OF_GUTHIX)
			return tears.remaining();
		if (definition.quest == GARDEN_OF_TRANQUILLITY)
		{
			if (stage >= 50) return List.of(GOT_FINISH);
			var forecast = new ArrayList<>(definition.stops.subList(stage == 0 ? 0 : 1, definition.stops.size()));
			forecast.removeAll(List.of(GOT_CURE_MARIGOLD, GOT_CURE_ONIONS, GOT_CURE_CABBAGES, GOT_REPLACE_RING));
			if (stage > 0 && garden.ringMissing()) forecast.add(0, GOT_REPLACE_RING);
			return forecast;
		}
		if (definition.quest == DEMON_SLAYER) return demonSlayer.remaining(definition.stops);
		if (definition.quest == TEMPLE_OF_IKOV) return ikov.remaining();
		if (definition.quest == A_PORCINE_OF_INTEREST && stage == 30 && !haveSourhogFoot)
		{
			index = definition.stops.indexOf(PORC_TROPHY);
		}
		else if (definition.quest == DRUIDIC_RITUAL && stage == 2 && !enchantedMeats())
		{
			index = definition.stops.indexOf(DRUID_CAULDRON);
		}
		else if (definition.quest == JUNGLE_POTION && items != null && missingJungleHerb(definition.stops.get(index)))
		{
			// The journal can stay at the hand-in stage after the herb leaves the backpack.
			index--;
		}
		else if (definition.quest == SHILO_VILLAGE)
		{
			index = definition.stops.indexOf(shiloCheckpoint(stage));
		}
		else if (definition.quest == ONE_SMALL_FAVOUR && stage >= 275)
		{
			index = definition.stops.indexOf(holdsFavourLamp() ? FAVOUR_LAMPS : FAVOUR_FINISH);
		}
		else if (morytania != null && (definition.quest == PRIEST_IN_PERIL || definition.quest == GHOSTS_AHOY))
		{
			Stop next = morytania.checkpoint(definition.quest, stage);
			if (next != null) index = definition.stops.indexOf(next);
		}
		return definition.stops.subList(index, definition.stops.size());
	}

	private List<Stop> elfRemaining(Definition definition, int stage)
	{
		switch (definition.quest)
		{
			case PLAGUE_CITY:
				if (stage == 27 && !owns(ItemID.WARRANT) && !owns(ItemID.ELENAKEY)) return tail(definition, PL_BRAVEK);
				return null;
			case BIOHAZARD:
				if ((stage == 6 || stage == 7) && owns(ItemID.DISTILLATOR)) return tail(definition, BIO_ELENA);
				if (stage == 7) return tail(definition, BIO_DISTILLATOR);
				if (stage == 6) return tail(definition, owns(ItemID.DOCTOR_GOWN) ? BIO_DISTILLATOR : BIO_DISGUISE);
				if (stage == 12 && !withinBioVarrock() && (owns(ItemID.ETHENEA) || owns(ItemID.LIQUID_HONEY) || owns(ItemID.SULPHURIC_BROLINE)))
					return tail(definition, BIO_CHEMIST);
				return null;
			case UNDERGROUND_PASS:
				if (stage == 7 && owns(ItemID.IBANDOLL)) return tail(definition, UP_DOLL);
				return null;
			case REGICIDE:
				if (stage == 11)
				{
					if (owns(ItemID.REGICIDE_BARREL_LID_FUSED)) return tail(definition, REG_CATAPULT);
					if (owns(ItemID.REGICIDE_BARREL_NAPHTHA) || owns(ItemID.REGICIDE_BARREL_NAPHTHA_QUICKLIME_MIX)
						|| owns(ItemID.REGICIDE_BARREL_NAPHTHA_SULPHAR_MIX)
						|| owns(ItemID.REGICIDE_BARREL_LID)) return tail(definition, REG_ASSEMBLE);
					if (regicideStillLoaded) return tail(definition, REG_STILL);
					if (!regicideRecipeKnown) return tail(definition, REG_RECIPE);
					if (owns(ItemID.REGICIDE_BARREL_TAR)) return tail(definition, REG_STILL);
					return tail(definition, REG_TAR);
				}
				return null;
			case ROVING_ELVES:
				if (stage == 3 && owns(ItemID.ROVING_OLD_CONSECRATION_SEED)) return tail(definition, ROV_BLESS);
				if (stage == 4) return tail(definition, owns(ItemID.ROVING_NEW_CONSECRATION_SEED) ? ROV_PLANT : ROV_BLESS);
				if (stage <= 3)
				{
					var first = stage < 2 ? ROV_START : stage == 2 ? ROV_ELUNED : ROV_PEBBLE;
					var route = tail(definition, first);
					if (owns(ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST) || inGlarialsTomb())
					{
						var withPebble = new ArrayList<>(route);
						withPebble.remove(ROV_PEBBLE);
						return withPebble;
					}
					return route;
				}
				return null;
			default:
				return null;
		}
	}

	private boolean withinBioVarrock()
	{
		return player != null && within(3265, 3376, 3287, 3407);
	}

	private List<Stop> remainingSkippy(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage == 0) route.add(SKIP_SOBER);
		if (stage < 2)
		{
			if (!owns(ItemID.BOWL_NETTLETEA))
			{
				if (!owns(ItemID.BOWL_NETTLEWATER))
				{
					if (!owns(ItemID.NETTLES_PICKED)) route.add(SKIP_NETTLES);
					route.add(SKIP_WATER);
				}
				route.add(SKIP_BREW);
			}
			route.add(SKIP_TEA);
		}
		if (!owns(ItemID.HANGOVER_CURE))
		{
			if (!owns(ItemID.CHOCOLATY_MILK)) route.add(SKIP_MILK);
			route.add(SKIP_CURE);
		}
		route.add(SKIP_FINISH);
		return route;
	}

	private Skill contactLampSkill(Client client, boolean contactFinished, Set<Skill> preferredSkills)
	{
		// A spent lamp has no forecast. Skip re-scanning the quest catalogue on subsequent observations.
		int remainingWishes = contactFinished ? 2 - client.getVarbitValue(VarbitID.CONTACT_USED_REWARD_LAMP) : 2;
		if (remainingWishes <= 0) return MAGIC;
		var targets = new EnumMap<Skill, Integer>(Skill.class);
		for (var quest : activeQuests)
		{
			if (!finished(quest.quest)) quest.levels.forEach((skill, level) -> targets.merge(skill, level, Math::max));
		}
		var observedXp = new EnumMap<Skill, Integer>(Skill.class);
		var deficits = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : ContactProgress.LAMP_SKILLS)
		{
			int current = client.getSkillExperience(skill);
			observedXp.put(skill, current);
			deficits.put(skill, Math.max(0, Experience.getXpForLevel(targets.getOrDefault(skill, 1)) - current));
		}
		return ContactProgress.LAMP_SKILLS.stream().max(Comparator.<Skill, Boolean>comparing(skill ->
			preferredSkills.contains(skill) && deficits.get(skill) > 0)
			.thenComparingInt(skill -> Math.min(remainingWishes * ContactProgress.LAMP_XP, deficits.get(skill)))
			.thenComparingInt(skill -> -observedXp.get(skill))).orElse(MAGIC);
	}

	private int ownedQuantity(int itemId)
	{
		if (items == null) return 0;
		return items.banked(itemId) + carriedQuantity(itemId);
	}

	private int carriedQuantity(int itemId)
	{
		if (items == null) return 0;
		return items.carried(itemId) + equippedQuantity(itemId);
	}

	private int equippedQuantity(int itemId)
	{
		return items == null ? 0 : items.equipment.stream().filter(stack -> stack.itemId == itemId).mapToInt(stack -> stack.quantity).sum();
	}

	private List<Stop> mourningRemaining(Definition definition, int stage)
	{
		if (mourning == null) return null;
		switch (definition.quest)
		{
			case SHEEP_HERDER:
				if (stage >= 2) return tail(definition, mourning.sheepFinished ? HERD_FINISH
					: mourning.sheepNeedsFeed ? HERD_PEN : HERD_BONES);
				return null;
			case BIG_CHOMPY_BIRD_HUNTING:
				if (stage == 15) return tail(definition, MourningProgress.BELLOWS.stream().anyMatch(this::owns) ? CHOMPY_BAIT : CHOMPY_BELLOWS);
				if (stage == 45 && owns(ItemID.RAW_CHOMPY)) return tail(definition, CHOMPY_SEASON);
				if (stage >= 55 && owns(ItemID.COOKED_S_CHOMPY)) return List.of(CHOMPY_FINISH);
				return null;
			case MOURNINGS_END_PART_I:
				return mourningPartOne(definition, stage);
			case MOURNINGS_END_PART_II:
				if (stage >= 10 && stage < 30)
					return tail(definition, owns(ItemID.MOURNING_CRYSTAL_SAMPLE) ? ME2_RETURN : ME2_SAMPLE);
				if (stage == 40)
				{
					if (owns(ItemID.MOURNING_CRYSTAL_NEW_POWERED)) return tail(definition, ME2_SEAL);
					if (mourning.altarBarrier)
						return tail(definition, mourning.deathAccess || withinDeathAltar() ? ME2_CHARGE : ME2_DEATH);
					return tail(definition, List.of(ME2_LIGHT1, ME2_LIGHT2, ME2_LIGHT3, ME2_LIGHT4, ME2_LIGHT5, ME2_LIGHT6)
						.get(mourning.templeChests));
				}
				return null;
			default:
				return null;
		}
	}

	private List<Stop> mourningPartOne(Definition definition, int stage)
	{
		if (stage == 3)
		{
			if (!mourning.hasDisguiseLoot) return tail(definition, ME1_DISGUISE);
			if (!owns(ItemID.MOURNING_MOURNER_TOP)) return tail(definition, ME1_SOAP);
			return tail(definition, owns(ItemID.MOURNING_MOURNER_LEGS) ? ME1_ASSIGN : ME1_REPAIR);
		}
		if (stage == 4) return tail(definition, ME1_ASSIGN);
		if (stage == 5)
		{
			if (mourning.paintNeeded.isEmpty()) return tail(definition, ME1_REPORT);
			if (!mourning.ammoKnown) return tail(definition, ME1_GNOME);
			return tail(definition, mourning.toadsNeeded.isEmpty() ? ME1_SHEEP : ME1_TOADS);
		}
		if (stage == 6)
		{
			if (mourning.foodStores >= 2) return tail(definition, ME1_SECRET);
			if (owns(ItemID.MOURNING_APPLE_TOXIN)) return tail(definition, ME1_POISON);
			if (owns(ItemID.MOURNING_TOXIC_NAPHTHA) || owns(ItemID.MOURNING_APPLEBARREL_NAPHTHA_MUSH))
				return tail(definition, ME1_TOXIN);
			if (owns(ItemID.MOURNING_APPLEBARREL_MUSH))
				return tail(definition, owns(ItemID.REGICIDE_BARREL_NAPHTHA) ? ME1_TOXIN : ME1_DISTIL);
			var remaining = new ArrayList<>(tail(definition, mourning.elena >= 4 ? ME1_MUSH : ME1_APPLE));
			if (owns(ItemID.REGICIDE_BARREL_NAPHTHA)) remaining.remove(ME1_DISTIL);
			return remaining;
		}
		return null;
	}

	private boolean withinDeathAltar()
	{
		return player != null && within(2176, 4800, 2239, 4863);
	}

	boolean atDeathAltar()
	{
		return withinDeathAltar();
	}

	boolean inMournerTemple()
	{
		return MourningProgress.insideTemple(player);
	}

	boolean inFremennikTrial(Stop stop)
	{
		return FremennikProgress.interior(player) == stop;
	}

	boolean songInLibrary()
	{
		return SongProgress.inLibrary(player);
	}

	boolean songInFalls()
	{
		return SongProgress.inFalls(player);
	}

	private List<Stop> fightArenaRemaining(int stage)
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(FA_START);
		if (stage < 4 && (!fightArena.helmet || !fightArena.platebody)
			|| stage >= 4 && stage < 6 && !fightArena.keys && (!fightArena.helmet || !fightArena.platebody))
			stops.add(FA_ARMOUR);
		if (stage < 3) stops.add(FA_GUARD);
		if (stage < 4)
		{
			if (!fightArena.brew) stops.add(FA_BREW);
			stops.add(FA_BRIBE);
		}
		if (stage >= 4 && stage < 6 && !fightArena.keys) stops.add(FA_KEYS);
		if (stage < 6) stops.add(FA_FREE);
		else if (stage < 11 && !fightArena.inside) stops.add(FA_REENTER);
		if (stage < 7) stops.add(FA_OGRE);
		if (stage < 9 && !fightArena.cell) stops.add(FA_SURRENDER);
		if (stage < 9 || stage == 9 && fightArena.cell) stops.add(FA_HENGRAD);
		if (stage < 10) stops.add(FA_SCORPION);
		if (stage < 11) stops.add(FA_BOUNCER);
		if (stage < 11 || fightArena.inside) stops.add(FA_EXIT);
		stops.add(FA_FINISH);
		return stops;
	}

	private List<Stop> handSandRemaining(int stage)
	{
		var stops = new ArrayList<Stop>();
		if (stage < 10) stops.add(SAND_START);
		if (stage < 20) stops.add(SAND_CAPTAIN);
		if (stage < 30) stops.add(SAND_FIRST_BELL);
		if (stage < 40) stops.add(SAND_ROTA);
		if (stage < 50 || stage == 50 && handSand.knownStores && !handSand.sandyRota) stops.add(SAND_DESK);
		if (stage < 60)
		{
			if (!handSand.sand) stops.add(SAND_SAND);
			stops.add(SAND_SCROLL);
		}
		if (stage < 70) stops.add(SAND_ORB);
		if (stage < 80)
		{
			if (handSand.teleportAvailable && (stage < 70 || handSand.inYanille && !handSand.water
				&& !handSand.juice && !handSand.dye && !handSand.roseLens && !handSand.mixedByBetty)) stops.add(SAND_TELEPORT);
			if (!handSand.mixedByBetty && !handSand.serum)
			{
				if (!handSand.roseLens)
				{
					if (!handSand.dye)
					{
						if (!handSand.juice)
						{
							if (!handSand.water) stops.add(SAND_BETTY);
							stops.add(SAND_RED);
						}
						stops.add(SAND_WHITE);
					}
					stops.add(SAND_LENS);
				}
				if (!handSand.vialPlaced) stops.add(SAND_SET_VIAL);
				stops.add(SAND_LIGHT);
			}
			if (!handSand.serum)
			{
				if (stage >= 60 && !handSand.sand) stops.add(SAND_SAND_AGAIN);
				stops.add(SAND_FINISH_SERUM);
			}
		}
		else if (stage < 100 && handSand.knownStores && !handSand.serum) stops.add(SAND_RECOVER_SERUM);
		if (stage >= 80 && stage < 130 && handSand.knownStores && !handSand.orb && !handSand.recording)
			stops.add(SAND_RECOVER_ORB);
		if (stage < 90) stops.add(SAND_DISTRACT);
		if (stage < 100) stops.add(SAND_COFFEE);
		if (stage < 110 && !handSand.recording) stops.add(SAND_RECORD);
		if (stage < 120) stops.add(SAND_QUESTIONS);
		if (stage < 130) stops.add(SAND_REPORT);
		if (stage < 140) stops.add(SAND_RUNES);
		boolean needsMazion = stage < 150 || handSand.knownStores && !handSand.head;
		if (needsMazion)
		{
			if (stage < 140 || !handSand.onEntrana) stops.add(SAND_ENTRANA);
			stops.add(SAND_MAZION);
		}
		if (needsMazion || handSand.onEntrana) stops.add(SAND_RETURN);
		stops.add(SAND_FINISH);
		return stops;
	}

	private List<Stop> curseArravRemaining(Definition definition, int stage)
	{
		var stops = new ArrayList<Stop>();
		if (stage < 4) stops.add(COA_START);
		if (stage < 6 || stage < 16 && !curseArrav.inTomb) stops.add(COA_TOMB);
		if (stage < 10)
		{
			if (curseArrav.northLever == 0 && !curseArrav.northKey) stops.add(COA_NORTH_KEY);
			if (curseArrav.southLever == 0 && !curseArrav.southKey) stops.add(COA_SOUTH_KEY);
			if (curseArrav.southLever < 2) stops.add(COA_SOUTH_LEVER);
			if (curseArrav.northLever < 2) stops.add(COA_NORTH_LEVER);
		}
		if (stage < 12) stops.add(COA_GOLEM);
		if (stage < 16 && !curseArrav.inBasement) stops.add(COA_BASEMENT);
		if (stage < 16 && !curseArrav.puzzleDisabled) stops.add(COA_TILES);
		if (stage < 18 && !curseArrav.jar && !curseArrav.berries && !curseArrav.oil) stops.add(COA_JAR);
		if (stage < 16) stops.add(COA_MURAL);
		if (stage < 18 && !curseArrav.jar)
		{
			if (!curseArrav.berries) stops.add(COA_BERRIES);
			stops.add(COA_RING);
		}
		if (stage < 20) stops.add(COA_JAR_REPORT);
		if (stage < 30 && !curseArrav.inTunnels) stops.add(COA_TROLLHEIM);
		if (stage < 24) stops.add(COA_RUBBLE_ONE);
		if (stage < 26) stops.add(COA_RUBBLE_TWO);
		if (stage < 28) stops.add(COA_RUBBLE_THREE);
		if (stage < 30) stops.add(COA_RUBBLE_FOUR);
		if (stage < 32 && !curseArrav.inFort) stops.add(COA_FORT);
		if (stage < 34) stops.add(COA_ARRAV);
		if (stage < 36) stops.add(COA_TAPESTRY);
		if (stage >= 36 && stage < 46 && curseArrav.knownStores && (!curseArrav.key || stage < 38 && !curseArrav.plan))
			stops.add(COA_RECOVER_PLANS);
		if (stage < 42) stops.add(COA_PLANS);
		if (stage < 44) stops.add(COA_BASE);
		if (stage >= 42 && stage < 56 && !curseArrav.jar && curseArrav.knownStores
			&& (stage < 54 || !curseArrav.inBase))
			stops.add(COA_RECOVER_JAR);
		if (stage < 46) stops.add(COA_BASE_KEY);
		if (stage < 48) stops.add(COA_SEWER);
		if (stage < 52)
		{
			if (!curseArrav.code) stops.add(COA_CODE_KEY);
			if (!curseArrav.strips) stops.add(COA_STRIPS);
			stops.add(COA_DECODER);
		}
		if (stage < 54 && !curseArrav.pastFireTraps) stops.add(COA_GRAPPLE);
		if (stage < 54) stops.add(COA_HEART);
		stops.addAll(tail(definition, stage < 56 ? COA_FIGHT : stage < 58 ? COA_VICTORY : COA_FINISH));
		return stops;
	}

	private List<Stop> defenderRemaining(int stage)
	{
		var stops = new ArrayList<Stop>();
		if (stage < 4) stops.add(DOV_START);
		if (stage < 14)
		{
			if (stage >= 4 && !defender.following) stops.add(DOV_FOLLOWER);
			stops.addAll(defender.remainingTrail);
		}
		if (stage < 16 || stage <= 26 && !defender.inBase) stops.add(DOV_ENTER);
		if (stage < 18) stops.add(DOV_BALCONY);
		if (stage < 22) addDefenderGate(stops, true, stage >= 18);
		else if (stage == 22) stops.add(DOV_GATE_ONE);
		if (stage < 26) addDefenderGate(stops, false, stage >= 24);
		if (stage < 28) stops.add(DOV_ARMY);
		if (stage < 30) stops.add(DOV_REPORT);
		if (stage < 32) stops.add(DOV_ROVIN);
		if (stage < 34) stops.add(DOV_RAMARNO);
		if (defender.forgeScene) stops.add(DOV_DREAM);
		else if (stage < 36)
		{
			if (!defender.hasImbued)
			{
				if (!defender.hasDeposit) stops.add(DOV_MINE);
				if (!defender.hasCore) stops.add(DOV_CORE);
				stops.add(DOV_IMBUE);
			}
			stops.add(DOV_FORGE);
		}
		if (stage < 40) stops.add(DOV_INVASION);
		if (defender.lostShield) stops.add(DOV_SHIELD);
		if (stage < 42) stops.add(DOV_RELDO);
		if (stage < 44)
		{
			if (!defender.hasList) stops.add(DOV_SCROLLS);
			stops.add(DOV_LIST);
		}
		if (stage < 46 && !defender.readCensus) stops.add(DOV_CENSUS);
		if (stage < 48)
			stops.addAll(defender.remainingInterviews.isEmpty() ? List.of(DOV_HALEN) : defender.remainingInterviews);
		if (stage < 52) stops.add(DOV_DIM);
		stops.add(DOV_FINISH);
		return stops;
	}

	private void addDefenderGate(List<Stop> stops, boolean first, boolean currentGate)
	{
		int full = currentGate ? defender.full : 0;
		int empty = currentGate ? defender.empty : 0;
		if (full + empty < DefenderProgress.BOTTLES_PER_GATE) stops.add(first ? DOV_BOTTLES_ONE : DOV_BOTTLES_TWO);
		if (full < DefenderProgress.BOTTLES_PER_GATE) stops.add(first ? DOV_MIST_ONE : DOV_MIST_TWO);
		stops.add(first ? DOV_GATE_ONE : DOV_GATE_TWO);
	}

	private List<Stop> whatLiesRemaining(Definition definition, int stage)
	{
		var stops = new ArrayList<Stop>();
		if (stage < 10) stops.add(WLB_START);
		if (stage < 20 && !whatLies.fullFolder)
		{
			if (stage >= 10 && whatLies.lostFolder) stops.add(WLB_FOLDER);
			if (whatLies.papersNeeded > 0) stops.add(WLB_OUTLAWS);
			stops.add(WLB_FILE);
		}
		if (stage < 25) stops.add(WLB_DOCUMENTS);
		if (stage < 50) stops.add(WLB_SUROK);
		if (stage < 55 && !whatLies.hasInfusedWand || stage == 55 && whatLies.needsReplacementInfusion)
		{
			if (stage >= 50 && whatLies.lostWand) stops.add(WLB_WAND);
			if (!whatLies.inMaze) stops.add(whatLies.access);
			else if (!whatLies.atAltar) stops.add(WLB_MAZE);
			stops.add(WLB_INFUSE);
		}
		if (stage <= 55) stops.add(WLB_HAND_WAND);
		if (stage < 80) stops.add(WLB_REPORT);
		if (stage < 110) stops.add(WLB_ZAFF);
		else if (stage < 140 && whatLies.lostRing && !whatLies.inFight) stops.add(WLB_REPLACE_RING);
		stops.addAll(tail(definition, stage < 140 ? WLB_ROALD : WLB_FINISH));
		return stops;
	}

	private List<Stop> pandemoniumRemaining(Definition definition, int stage)
	{
		Stop next = pandemonium.next(items);
		if (next == PAND_REPLACE_CUP)
		{
			var outstanding = new ArrayList<Stop>();
			outstanding.add(next);
			outstanding.addAll(tail(definition, stage < 26 ? PAND_JIM : PAND_RAFT));
			return outstanding;
		}
		if (next == PAND_BOARD && stage >= 8)
		{
			var outstanding = new ArrayList<Stop>();
			outstanding.add(next);
			outstanding.addAll(tail(definition, stage >= 14 ? PAND_SALVAGE : stage >= 12 ? PAND_WRECK_BRIEF : PAND_HELM));
			return outstanding;
		}
		return tail(definition, next);
	}

	private List<Stop> goblinTempleRemaining(Definition definition, int stage)
	{
		var remaining = new ArrayList<Stop>();
		if (stage == 34)
		{
			goblinTemple.addOutstandingKeys(remaining);
			remaining.addAll(tail(definition, LOTG_SNOTHEAD));
		}
		else
		{
			int index = 0;
			// Shared varbit stages have separate inventory and position checks.
			while (index + 1 < definition.stops.size() && definition.boundaries[index + 1] <= stage)
				index++;
			Stop next = definition.stops.get(index);
			if (stage == 16 && !goblinTemple.needsPotion()) next = LOTG_TEMPLE;
			if (stage >= 22 && stage < 28 && !goblinTemple.hasBlackMail) next = LOTG_BLACK_MAIL;
			remaining.addAll(tail(definition, next));
			if (goblinTemple.hasPotion) remaining.remove(LOTG_POTION);
			if (goblinTemple.hasBlackMail) remaining.remove(LOTG_BLACK_MAIL);
		}
		Stop first = remaining.get(0);
		if (stage >= 16 && stage < 48 && first.destination.equals(GoblinTempleProgress.CAVE_ENTRANCE)
			&& goblinTemple.needsPotion())
		{
			remaining.add(0, LOTG_POTION);
		}
		return remaining;
	}

	private List<Stop> sliceRemaining(Definition definition, int stage)
	{
		var remaining = new ArrayList<Stop>();
		Stop next;
		switch (stage)
		{
			case 1: next = SLICE_TEGDAK; break;
			case 2:
				next = !slice.missing.isEmpty() ? SLICE_DIG : !slice.dirty.isEmpty() ? SLICE_CLEAN : SLICE_HANDIN;
				if (items != null && (next == SLICE_DIG && !owns(ItemID.TROWEL)
					|| next != SLICE_HANDIN && !owns(ItemID.SPECIMEN_BRUSH)))
					remaining.add(SLICE_TOOLS);
				break;
			case 3: next = slice.following ? SLICE_SCRIBE : SLICE_ZANIK; break;
			case 4: case 5:
				if (!slice.following) remaining.add(SLICE_ZANIK);
				next = stage == 4 || !slice.following ? SLICE_OLDAK : SLICE_GENERALS;
				break;
			case 6: next = SliceProgress.inTower(player) ? SLICE_SNIPERS : SLICE_COVER; break;
			case 7: next = SLICE_MACE; break;
			case 8:
				if (slice.needMace) remaining.add(SLICE_MACE_RECOVERY);
				next = SLICE_SERGEANTS;
				break;
			case 9:
				if (slice.needMace) remaining.add(SLICE_MACE_RECOVERY);
				if (SliceProgress.inFinalRoom(player)) next = slice.sigmundWeakened ? SLICE_FIGHT : SLICE_BREAK_PRAYER;
				else if (SliceProgress.inBase(player) || DorgeshuunProgress.inSwamp(player)) next = SLICE_STEALTH;
				else if (slice.specialEnergy < 1000 && remaining.isEmpty()) return List.of(SLICE_RECHARGE);
				else next = SLICE_SWAMP;
				break;
			default: next = stage >= 10 ? SLICE_FINISH : SLICE_START; break;
		}
		remaining.addAll(tail(definition, next));
		return remaining;
	}

	private List<Stop> betweenRockRemaining(Definition definition, int stage)
	{
		Stop observed = betweenRock.next();
		var remaining = new ArrayList<Stop>();
		if (observed == ROCK_REMAKE_HELMET)
		{
			remaining.add(ROCK_REMAKE_HELMET);
			remaining.addAll(tail(definition, ROCK_LAUNCH));
			return remaining;
		}
		if (stage == 60 && observed == ROCK_MOULD)
		{
			remaining.add(ROCK_MOULD);
			observed = ROCK_CANNONBALL;
		}
		if (observed == null)
		{
			int index = 0;
			while (index + 1 < definition.stops.size() && definition.boundaries[index + 1] <= stage) index++;
			observed = definition.stops.get(index);
		}
		if (items != null && !owns(ItemID.DWARF_ROCK_BOOK)
			&& (observed == ROCK_READ_BOOK || observed == ROCK_LORE_REPORT || observed == ROCK_BASE_PLAN))
			remaining.add(ROCK_LORE_RECOVERY);
		remaining.addAll(tail(definition, observed));
		if (observed == ROCK_ASSEMBLE && !owns(ItemID.DWARF_GOLDROCK_HELMET))
			remaining.add(remaining.indexOf(ROCK_ASSEMBLE) + 1, ROCK_REMAKE_HELMET);
		if (betweenRock.hasMould()) remaining.remove(ROCK_MOULD);
		if (stage == 30)
		{
			if (owns(ItemID.DWARF_ROCK_PAGE1)) remaining.remove(ROCK_SCORPION_PAGE);
			if (owns(ItemID.DWARF_ROCK_PAGE3)) remaining.remove(ROCK_MINING_PAGE);
		}
		if (stage == 80)
		{
			if (owns(ItemID.DWARF_GOLDROCK_HELMET)) remaining.remove(ROCK_HELMET);
			if (owns(ItemID.DWARF_ROCK_SCHEMATIC3)) remaining.remove(ROCK_KHORVAK);
		}
		return remaining;
	}

	private List<Stop> forgettableRemaining(Definition definition, int stage)
	{
		if (stage < 20) return tail(definition, stage == 0 ? FORGET_START : FORGET_DWARF);
		if (stage < 30) return tail(definition, forgettable.beerGiven ? FORGET_FIRST_SEED : FORGET_BEER);
		if (stage < 40)
		{
			var seeds = new ArrayList<>(forgettable.seeds());
			seeds.addAll(tail(definition, FORGET_PLANT));
			return seeds;
		}
		if (stage < 50)
		{
			Stop next = forgettable.farming();
			if (next == FORGET_GROW_WAIT) return List.of(next);
			if (next == FORGET_PLANT && items != null && available(ItemID.KELDA_HOP_SEED) < 4)
			{
				var recovery = new ArrayList<Stop>();
				recovery.add(FORGET_SEED_RECOVERY);
				recovery.addAll(tail(definition, next));
				return recovery;
			}
			return tail(definition, next);
		}
		if (stage < 60)
		{
			Stop next = forgettable.brewing();
			if (next == FORGET_BREW_WAIT) return List.of(next);
			if (next == FORGET_HOPS_RECOVERY || next == FORGET_CLEAR_VAT)
			{
				var recovery = new ArrayList<Stop>();
				recovery.add(next);
				Stop afterRecovery = forgettable.vat == 71 ? FORGET_VALVE
					: forgettable.vat == 2 ? FORGET_ADD_HOPS : forgettable.vat == 1 ? FORGET_MALT : FORGET_WATER;
				recovery.addAll(tail(definition, afterRecovery));
				return recovery;
			}
			return tail(definition, next);
		}
		if (stage < 65 && items != null && !owns(ItemID.KELDA_STOUT))
		{
			var recovery = new ArrayList<Stop>();
			recovery.add(FORGET_STOUT_RECOVERY);
			recovery.addAll(tail(definition, FORGET_STOUT));
			return recovery;
		}
		if (stage == 100)
			return tail(definition, ForgettableProgress.inTunnels(player) ? FORGET_TRACKS_ONE : FORGET_TUNNEL);
		int index = 0;
		while (index + 1 < definition.stops.size() && definition.boundaries[index + 1] <= stage) index++;
		return definition.stops.subList(index, definition.stops.size());
	}

	boolean passiveWait(Stop stop)
	{
		if (stop == EJ_WAIT_TREE || stop == EJ_WAIT_BRANCHES) return journey != null && journey.waitMinutes > 0;
		if (stop == RUM_WAIT) return rumDeal != null && rumDeal.waiting();
		if (stop == TC_WAIT) return cats != null && cats.waiting();
		if (stop == SLICE_RECHARGE) return slice != null && slice.specialEnergy < 1000;
		return ForgettableProgress.isWait(stop) && forgettable != null && progress(stop) >= 40;
	}

	private List<Stop> fairyRemaining(Definition definition, int stage)
	{
		if (definition.quest == LOST_CITY && stage >= 3)
		{
			if (owns(ItemID.DRAMEN_STAFF)) return List.of(LC_FINISH);
			return owns(ItemID.DRAMEN_BRANCH) ? List.of(LC_STAFF, LC_FINISH) : List.of(LC_BRANCH, LC_STAFF, LC_FINISH);
		}
		if (definition.quest == FAIRYTALE_I__GROWING_PAINS)
		{
			if (stage == 50 && owns(ItemID.FAIRY_SKULL))
				return tail(definition, FT1_MORTIFER);
			if (stage == 50)
				return tail(definition, FT1_SKULL);
			if (stage >= 70 && owns(ItemID.FAIRY_QUEEN_SECATEURS))
				return List.of(FT1_FINISH);
		}
		if (definition.quest == FAIRYTALE_II__CURE_A_QUEEN)
		{
			if (stage > 0 && stage < 10) return tail(definition, FT2_RETURN);
			if (stage >= 20 && stage < 50)
			{
				var stops = new ArrayList<>(tail(definition, FT2_CERT));
				if (certificateExamined && owns(ItemID.FAIRYTALE2_NUFFS_CERTIFICATE)) stops.remove(FT2_CERT);
				if (fairySignRead) stops.remove(FT2_SIGN);
				if (fairyPermission) stops.remove(FT2_PERMISSION);
				return stops;
			}
			if (stage >= 50 && stage < 65)
				return tail(definition, owns(ItemID.FAIRY_QUEEN_SECATEURS2) ? FT2_NUFF : FT2_STEAL);
			if (stage >= 70 && stage < 75)
			{
				if (hasMagicEssence()) return tail(definition, FT2_QUEEN);
				var stops = new ArrayList<>(tail(definition, FT2_FLOWER));
				if (owns(ItemID.FAIRYTALE2_FLOWER_HERBS) || stage >= 72 && owns(ItemID.FAIRYTALE2_STARFLOWERVIAL)) stops.remove(FT2_FLOWER);
				if (owns(ItemID.FAIRYTALE2_GORAK_CLAWS) || owns(ItemID.FAIRYTALE2_GROUND_GORAK_CLAWS)) stops.remove(FT2_CLAW);
				return stops;
			}
		}
		return null;
	}

	private static List<Stop> tail(Definition definition, Stop first)
	{
		return definition.stops.subList(definition.stops.indexOf(first), definition.stops.size());
	}

	private boolean hasMagicEssence()
	{
		return stages.get(FAIRYTALE_II__CURE_A_QUEEN) >= 73 && TripSupplies.MAGIC_ESSENCE.stream().anyMatch(this::owns);
	}

	boolean hasFairyStaff()
	{
		return diaryFairyTravel || items != null && usableFairyStaves.stream()
			.anyMatch(id -> carries(id) || items.equipment.stream().anyMatch(stack -> stack.itemId == id));
	}

	FairyTravel.Access fairyTravel(Set<Stop> visited)
	{
		return observeFairyTravel().project(visited);
	}

	FairyTravel.Observation observeFairyTravel()
	{
		if (carries(ItemID.ETHENEA) || carries(ItemID.LIQUID_HONEY) || carries(ItemID.SULPHURIC_BROLINE))
		{
			return FairyTravel.Observation.NONE;
		}
		return new FairyTravel.Observation(false, hasFairyStaff(), finished(LOST_CITY), fairyPermission, diaryFairyTravel,
			visitedKourend, necropolisRing, finished(TROUBLED_TORTUGANS) || stages.getOrDefault(TROUBLED_TORTUGANS, 0) >= 12);
	}

	int currentMining()
	{
		return currentLevels.getOrDefault(MINING, mining);
	}

	int thievingLevel()
	{
		return thieving;
	}

	boolean inTirannwn()
	{
		return ElfTravel.insideTirannwn(player);
	}

	boolean inGlarialsTomb()
	{
		return player != null && within(2496, 9798, 2559, 9857);
	}

	boolean inRovingBurialChamber()
	{
		return player != null && within(2599, 9901, 2608, 9916);
	}

	boolean pastWaterfallRopeCrossing()
	{
		return player != null && (within(2510, 3462, 2513, 3464)
			|| within(2556, 9861, 2595, 9920) || inRovingBurialChamber());
	}

	boolean inKourend()
	{
		return KourendRoute.inKourend(player);
	}

	boolean needsPassRope()
	{
		// Beyond the pit, the traps and orbs use the plank, so losing a spare rope cannot force another bank trip.
		return player == null || !ElfTravel.undergroundPass(player)
			|| within(2431, 9691, 2443, 9728)
			|| within(2445, 9710, 2500, 9727) || within(2457, 9704, 2481, 9712)
			|| within(2439, 9691, 2462, 9703);
	}

	private List<Stop> trollRemaining(Definition definition, int stage)
	{
		if (definition.quest == DEATH_PLATEAU && stage >= 70)
		{
			// The journal can distinguish the conversations. The live varplayer stays at 70.
			if (owns(ItemID.DEATH_SECRETWAYMAP)) return List.of(DEATH_FINISH);
			if (owns(ItemID.DEATH_SPIKEDBOOTS)) return List.of(DEATH_MAP, DEATH_FINISH);
			if (owns(ItemID.DEATH_ENTRANCECERT)) return List.of(DEATH_SPIKES, DEATH_MAP, DEATH_FINISH);
			return List.of(DEATH_PATH, DEATH_MAP, DEATH_FINISH);
		}
		if (definition.quest == TROLL_STRONGHOLD && stage >= 20)
		{
			if (stage >= 40 && freedEadgar) return List.of(TS_FINISH);
			return stage >= 30 || owns(ItemID.TROLL_KEY_PRISON)
				? List.of(TS_RESCUE, TS_FINISH) : List.of(TS_GENERAL, TS_RESCUE, TS_FINISH);
		}
		if (definition.quest == EADGARS_RUSE)
		{
			var remaining = new ArrayList<>(definition.stops);
			if (stage == 20)
			{
				// Cook dialogue taken first is a separate recovery state in the guide.
				remaining.removeAll(List.of(EAD_START, EAD_COOK));
				return remaining;
			}
			int index = stage == 30 ? definition.stops.indexOf(owns(ItemID.EADGAR_DRUNK_PARROT) ? EAD_PARROT : EAD_ZOO)
				: stage == 60 || stage == 70 ? definition.stops.indexOf(owns(ItemID.EADGAR_DIRTY_DRUID_ROBE) ? EAD_SUPPLIES : EAD_ROBE)
				: stage >= 90 ? definition.stops.indexOf(owns(ItemID.EADGAR_GOUTWEED_HERB) ? EAD_FINISH : EAD_GOUTWEED) : -1;
			if (index >= 0) return definition.stops.subList(index, definition.stops.size());
		}
		if (definition.quest == TROLL_ROMANCE && stage >= 22 && stage <= 25)
		{
			Stop next = owns(ItemID.TROLLROMANCE_RARE_FLOWER) ? ROMANCE_UG
				: stage >= 25 || owns(ItemID.TROLLROMANCE_TOBOGGON_WAXED) ? ROMANCE_FLOWER : ROMANCE_WAX;
			return definition.stops.subList(definition.stops.indexOf(next), definition.stops.size());
		}
		return null;
	}

	private List<Stop> goblinRemaining(int stage)
	{
		var remaining = new ArrayList<Stop>();
		if (stage < 4 && needsOrangeMail() || stage < 5 && needsBlueMail()) remaining.add(GOBLIN_DYES);
		if (stage < 4) remaining.add(GOBLIN_ORANGE);
		if (stage < 5) remaining.add(GOBLIN_BLUE);
		remaining.add(GOBLIN_FINISH);
		return remaining;
	}

	boolean needsOrangeMail()
	{
		return !owns(ItemID.GOBLIN_ARMOUR_ORANGE) && !owns(ItemID.ORANGEDYE)
			&& !(owns(ItemID.REDDYE) && owns(ItemID.YELLOWDYE));
	}

	boolean needsBlueMail()
	{
		return !owns(ItemID.GOBLIN_ARMOUR_DARKBLUE) && !owns(ItemID.BLUEDYE);
	}

	private List<Stop> ernestRemaining()
	{
		var remaining = new ArrayList<Stop>();
		if (!owns(ItemID.PRESSURE_GAUGE)) remaining.add(ERNEST_GAUGE);
		if (!owns(ItemID.RUBBER_TUBE)) remaining.add(ERNEST_TUBE);
		if (!owns(ItemID.OIL_CAN)) remaining.add(ERNEST_OIL);
		remaining.add(ERNEST_FINISH);
		return remaining;
	}

	private boolean carries(int id)
	{
		return items != null && items.carried(id) > 0;
	}

	boolean canCastTrollheim()
	{
		return canCastTrollheim;
	}

	private boolean enchantedMeats()
	{
		return owns(ItemID.ENCHANTED_RAT_MEAT) && owns(ItemID.ENCHANTED_BEAR_MEAT)
			&& owns(ItemID.ENCHANTED_BEEF) && owns(ItemID.ENCHANTED_CHICKEN);
	}

	private boolean missingJungleHerb(Stop handIn)
	{
		switch (handIn.ordinal())
		{
			case CheckpointId.JUNGLE_SNAKE_RETURN:
				return !owns(ItemID.SNAKE_WEED) && !owns(ItemID.UNIDENTIFIED_SNAKE_WEED);
			case CheckpointId.JUNGLE_PALM_RETURN:
				return !owns(ItemID.ARDRIGAL) && !owns(ItemID.UNIDENTIFIED_ARDRIGAL);
			case CheckpointId.JUNGLE_SOIL_RETURN:
				return !owns(ItemID.SITO_FOIL) && !owns(ItemID.UNIDENTIFIED_SITO_FOIL);
			case CheckpointId.JUNGLE_MOSS_RETURN:
				return !owns(ItemID.VOLENCIA_MOSS) && !owns(ItemID.UNIDENTIFIED_VOLENCIA_MOSS);
			case CheckpointId.JUNGLE_PURSE_RETURN:
				return !owns(ItemID.ROGUES_PURSE) && !owns(ItemID.UNIDENTIFIED_ROGUES_PURSE);
			default:
				return false;
		}
	}

	private Stop shiloCheckpoint(int stage)
	{
		if (stage == 0)
		{
			return owns(ItemID.MOSOL_WAMPUM_BELT) ? SHILO_BELT : SHILO_START;
		}
		if (stage < 6) return SHILO_FISSURE;
		if (stage < 10)
		{
			// Several item-driven actions share the same journal stage.
			if (owns(ItemID.ZQDEADBEADS)) return SHILO_DOOR;
			if (owns(ItemID.ZQBONESHARD) || owns(ItemID.ZQBEVSWORD) || owns(ItemID.ZQBONEBEADS)) return SHILO_CAIRN;
			return owns(ItemID.ZQZADIMUSBONES) && owns(ItemID.ZQBERVIRIUSSCROLL) && owns(ItemID.ZQRASHILIYIASCROLL)
				? SHILO_BURY : SHILO_SCROLLS;
		}
		if (stage < 12) return SHILO_OFFERING;
		return owns(ItemID.ZQCORPSE) ? SHILO_FINISH : SHILO_FIGHT;
	}

	private Map<Skill, Integer> shiloSkills(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.SHILO_FISSURE:
				return Map.of(AGILITY, 32);
			case CheckpointId.SHILO_SCROLLS:
				return within(2870, 9282, 2950, 9407) ? Map.of() : Map.of(AGILITY, 32);
			case CheckpointId.SHILO_CAIRN:
				var requirements = new EnumMap<Skill, Integer>(Skill.class);
				if (!within(2751, 9353, 2770, 9397) && !owns(ItemID.ZQBEVSWORD) && !owns(ItemID.ZQBONEBEADS))
					requirements.put(AGILITY, 32);
				requirements.put(CRAFTING, 20);
				if (items != null && items.ironman && (!items.bankAccess || items.bank.isPresent()) && !owns(ItemID.BRONZECRAFTWIRE))
					requirements.put(SMITHING, 4);
				return requirements;
			case CheckpointId.SHILO_DOOR:
				return owns(ItemID.ZQBONEKEY) ? Map.of() : Map.of(CRAFTING, 20);
			case CheckpointId.SHILO_FINISH:
				return within(2751, 9353, 2770, 9397) ? Map.of() : Map.of(AGILITY, 32);
			default:
				return Map.of();
		}
	}

	boolean inRashiliyiaTomb()
	{
		return within(2833, 9463, 2943, 9533);
	}

	private boolean owns(int id)
	{
		return items != null && (items.carried(id) > 0 || items.banked(id) > 0
			|| items.equipment.stream().anyMatch(stack -> stack.itemId == id));
	}

	private int available(int id)
	{
		return items == null ? 0 : items.carried(id) + items.banked(id);
	}

	private boolean holdsFavourLamp()
	{
		return items != null && items.carried(ItemID.THOSF_REWARD_LAMP) > 0;
	}

	Stop interiorStop(List<List<Stop>> chains)
	{
		if (grandTreeFlightActive && chains.contains(List.of(EJ_GRAND_TREE))) return EJ_GRAND_TREE;
		if (LighthouseProgress.inside(player) && items != null && items.carried(ItemID.HORROR_CASKET) > 0
			&& chains.contains(List.of(HFD_BOOK))) return HFD_BOOK;
		if (player == null)
		{
			return null;
		}
		return chains.stream().map(chain -> chain.get(0)).filter(stop -> states.get(stop.quest) == IN_PROGRESS)
			.filter(stop -> {
				switch (stop.quest)
				{
					case A_PORCINE_OF_INTEREST: return within(3152, 9669, 3181, 9720);
					case TWILIGHTS_PROMISE: return player.getRegionID() == 6804 || player.getRegionID() == 7316;
					case PERILOUS_MOON: return within(1300, 9502, 1540, 9749);
					case SHADOWS_OF_CUSTODIA:
						return player.getRegionID() == 5272 || player.getRegionID() == 5273 || player.getRegionID() == 5016;
					case THE_HEART_OF_DARKNESS:
						return within(1580, 9595, 1726, 9663) || within(1359, 4505, 1385, 4520)
							|| player.getPlane() > 0 && within(1635, 3216, 1650, 3230);
					case THE_PATH_OF_GLOUPHRIE:
						return player.getRegionID() == 11074 || within(2503, 9546, 2557, 9588)
							|| within(2560, 4426, 2627, 4477) || inGlouphrieSewer(player);
					case THE_FINAL_DAWN:
						return within(1660, 9680, 1725, 9720) || within(1643, 9486, 1657, 9500)
							|| within(1378, 9502, 1524, 9658) || within(1275, 9344, 1350, 9550);
					case DEATH_ON_THE_ISLE: return within(1400, 9290, 1490, 9370);
					case MEAT_AND_GREET: return within(1470, 9472, 1535, 9535) || player.getRegionID() == 7316;
					case SCRAMBLED: return stop == EGG_GATHER && VarlamoreTravel.inTalTeklanDragonNest(player);
					case DRUIDIC_RITUAL: return within(2816, 9668, 2973, 9855);
					case JUNGLE_POTION: return within(2824, 9462, 2883, 9533);
					case SHILO_VILLAGE:
						return within(2870, 9282, 2950, 9407) || within(2751, 9353, 2770, 9397)
							|| inRashiliyiaTomb();
					case ONE_SMALL_FAVOUR:
						return within(3140, 9600, 3190, 9655) || within(2945, 9760, 3067, 9850)
							|| within(2560, 9792, 2688, 9880);
					case THE_RESTLESS_GHOST: return within(3094, 9553, 3125, 9582);
					case ERNEST_THE_CHICKEN: return within(3090, 9745, 3118, 9767);
					case DEATH_PLATEAU: return within(2266, 4752, 2273, 4762);
					case PLAGUE_CITY:
					case BIOHAZARD: return within(2433, 3264, 2557, 3337) || within(2507, 9663, 2555, 9767);
					case UNDERGROUND_PASS: return ElfTravel.undergroundPass(player);
					case REGICIDE: return ElfTravel.undergroundPass(player) || inTirannwn();
					case ROVING_ELVES: return within(2496, 9798, 2559, 9857) || within(2555, 9864, 2600, 9917);
					case BIG_CHOMPY_BIRD_HUNTING: return within(2627, 9377, 2663, 9406);
					case MOURNINGS_END_PART_I:
					case MOURNINGS_END_PART_II: return MourningProgress.insideTemple(player);
					case SONG_OF_THE_ELVES: return song.inCheckpointArea(player);
					case DRAGON_SLAYER_I: return DragonProgress.inQuestInterior(player);
					case SHIELD_OF_ARRAV_PHOENIX_GANG: return ArravProgress.inPhoenixBase(player);
					case HEROES_QUEST:
						var proof = HeroesProgress.proof(stop);
						return proof == Proof.EEL && HeroesProgress.inTaverley(player)
							|| proof == Proof.FEATHER
								&& (HeroesProgress.inIceCave(player) || stop == HE_FIREBIRD && entranaIsland(player))
							|| proof == Proof.ARMBAND
								&& (heroes.insideMansion || ArravProgress.inPhoenixBase(player));
					case MERLINS_CRYSTAL: return CamelotProgress.inLeFaye(player);
					case HOLY_GRAIL: return CamelotProgress.inFirstRealm(player) || CamelotProgress.inRestoredRealm(player)
						|| entranaIsland(player) && stop == HG_HIGH_PRIEST;
					case FAMILY_CREST: return CrestProgress.underground(player);
					case ICTHLARINS_LITTLE_HELPER: return CatQuestProgress.inPyramid(player);
					case CONTACT: return contact != null && contact.layer != ContactProgress.Layer.SURFACE;
					case SPIRITS_OF_THE_ELID: return elid != null && elid.insideFor(stop);
					case WATCHTOWER: return watchtower != null && watchtower.insideFor(stop);
					case MONKEY_MADNESS_II: return monkeyTwo != null && monkeyTwo.insideFor(stop);
					case EAGLES_PEAK: return eaglesPeak != null && eaglesPeak.insideFor(stop);
					case AT_FIRST_LIGHT: return firstLight != null && firstLight.inBurrow;
					case SEA_SLUG: case THE_SLUG_MENACE: return witchaven != null && witchaven.insideFor(stop);
					case HAUNTED_MINE: return HauntedMineProgress.inside(player);
					case A_SHELL_OF_A_FRIEND: return snail != null && snail.onIsland;
					case A_RUFF_SITUATION: return ruff != null && ruff.inFight;
					case MISTHALIN_MYSTERY: return ManorMysteryProgress.island(player);
					case FALLEN_FROM_GRACE: return fallenGrace != null && (fallenGrace.cavern || fallenGrace.church);
					case GRIM_TALES: return grim != null && (grim.basement || grim.mouseArea || grim.cloud);
					case GETTING_AHEAD: return gettingAhead != null && gettingAhead.inCave && (stop == GA_FIGHT || stop == GA_EXIT);
					case THE_WRITINGS_ON_THE_WALL: return writing != null && (writing.inHideout && stop == WOTW_HIDEOUT
						|| writing.inBasement && (stop == WOTW_BASEMENT || stop == WOTW_BASEMENT_CLUES
							|| stop == WOTW_HOS_REPORT || stop == WOTW_PISC_TRAVEL));
					case A_NEW_LEAF: return stop == LEAF_FIGHT && leaf != null && leaf.inFight;
					case THE_IDES_OF_MILK: return stop == MILK_FIGHT && milk != null && milk.inFight;
					case THE_CORSAIR_CURSE: return corsair != null && corsair.stage >= 15 && corsair.inCove;
					case SLEEPING_GIANTS: return FoundryProgress.inside(player);
					case OBSERVATORY_QUEST: return ObservatoryProgress.dungeon(player) || ObservatoryProgress.tower(player);
					case SCORPION_CATCHER: return ScorpionProgress.tower(player) && (stop == SCR_START || stop == SCR_CAGE || stop == SCR_FINISH)
						|| ScorpionProgress.dungeon(player) && scorpions.taverley().contains(stop);
					case RATCATCHERS: return RatcatchersProgress.sewer(player) && (stop == RAT_PHING || stop == RAT_SEWER_CATCH || stop == RAT_PHING_REPORT)
						|| RatcatchersProgress.mansion(player) && (stop == RAT_TRELLIS || stop == RAT_UPSTAIRS || stop == RAT_DOWNSTAIRS)
						|| RatcatchersProgress.warehouse(player) && (stop == RAT_MIX_CHEESE || stop == RAT_BAIT || stop == RAT_KING)
						|| RatcatchersProgress.pits(player) && (stop == RAT_FELKRASH || stop == RAT_FINISH);
					case TROUBLED_TORTUGANS: case THE_RED_REEF: return conch != null && conch.insideFor(stop);
					case PRYING_TIMES: case CURRENT_AFFAIRS: case CRAB_QUEST:
						return earlySailing != null && earlySailing.insideFor(stop);
					case CLOCK_TOWER: return ardougneQuests != null && ardougneQuests.insideTower();
					case MONKS_FRIEND: return ArdougneQuestProgress.thievesDen(player);
					case TRIBAL_TOTEM: return ArdougneQuestProgress.mansion(player)
						|| stop == TOT_SEWER_EXIT && ArdougneQuestProgress.sewers(player);
					case ELEMENTAL_WORKSHOP_I: case ELEMENTAL_WORKSHOP_II:
						return elementalWorkshop != null && elementalWorkshop.downstairs();
					case ENLIGHTENED_JOURNEY: return journey != null && journey.flying && stop == EJ_FLIGHT;
					case BENEATH_CURSED_SANDS: return cursedSands != null
						&& (cursedSands.area != CursedSandsProgress.Area.SURFACE || cursedSands.insideSurfaceFight());
					case THE_DIG_SITE: return DigsiteProgress.surface(player) != player;
					case BONE_VOYAGE: return BoneVoyageProgress.sailing(player);
					case THE_FREMENNIK_TRIALS: return FremennikProgress.interior(player) == stop;
					case LUNAR_DIPLOMACY: return stop != LD_OIL && lunar != null && lunar.insideLunarWork()
						&& (LunarProgress.surface(player) != player || lunarPassage() < 125 && LunarTravel.cove(player));
					case DREAM_MENTOR: return stop != DM_GOUTWEED && (DreamMentorProgress.surface(player) != player
						|| LunarProgress.surface(player) == LD_ORE.destination);
					case CREATURE_OF_FENKENSTRAIN: return FenkenstrainProgress.inCave(player);
					case THE_LOST_TRIBE: return LostTribeProgress.inTunnels(player) || LostTribeProgress.inHamHideout(player);
					case DEATH_TO_THE_DORGESHUUN: return DorgeshuunProgress.entrance(player) != player
						|| LostTribeProgress.inTunnels(player) || LostTribeProgress.inHamHideout(player);
					case TEARS_OF_GUTHIX: return (stop == TOG_START || stop == TOG_CROSS || stop == TOG_MINE
						|| stop == TOG_CARVE || stop == TOG_FINISH) && (DorgeshuunProgress.inJunaRoom(player)
						|| DorgeshuunProgress.inSwamp(player) || tears.cellarShortcut && LostTribeProgress.inTunnels(player));
					case GARDEN_OF_TRANQUILLITY: return garden != null && garden.activeStatue() == stop;
					case RECRUITMENT_DRIVE: return stop == RECRUIT_FINISH && TempleKnightProgress.inTrials(player);
					case WANTED: return TempleKnightProgress.isInterior(stop, player);
					case DARKNESS_OF_HALLOWVALE: return HallowvaleProgress.interior(stop, player);
					case A_TASTE_OF_HOPE: return TasteOfHopeProgress.interior(stop, player);
					case VAMPYRE_SLAYER: return stop == VAMP_FIGHT && SinsProgress.vampyreBasement(player);
					case SINS_OF_THE_FATHER: return sins.interior(stop, player);
					case A_NIGHT_AT_THE_THEATRE: return theatre.interior(stop, player);
					case BELOW_ICE_MOUNTAIN: return belowIce.chamber
						&& (stop == BIM_GUARDIAN || stop == BIM_FINISH);
					case WHAT_LIES_BELOW: return whatLies.inFight && stop == WLB_ROALD
						|| whatLies.inMaze && (stop == WLB_MAZE || stop == WLB_INFUSE)
						|| whatLies.inRift && stop == WLB_RIFT;
					case DEFENDER_OF_VARROCK: return stop == DOV_DREAM
						|| defender.inBase && DefenderProgress.TRAPDOOR.equals(stop.destination)
						|| defender.inForge && (DefenderProgress.CAMDOZAAL_ENTRANCE.equals(stop.destination) || stop == DOV_IMBUE)
						|| defender.inInvasion && (stop == DOV_LIST || stop.ordinal() >= DOV_INVASION.ordinal() && stop.ordinal() <= DOV_DIM.ordinal());
					case THE_CURSE_OF_ARRAV: return curseArrav.inTomb
						&& (CurseArravProgress.MASTABA.equals(stop.destination) || stop == COA_BERRIES || stop == COA_RING || stop == COA_JAR_REPORT)
						|| (curseArrav.inTunnels || curseArrav.inFort) && CurseArravProgress.TROLLHEIM.equals(stop.destination)
						|| curseArrav.inBase && CurseArravProgress.BASE.equals(stop.destination);
					case FIGHT_ARENA: return fightArena.inside && stop != FA_FINISH && stop != FA_REENTER;
					case WHILE_GUTHIX_SLEEPS: return guthix.staysInside(stop);
					case THE_HAND_IN_THE_SAND: return handSand.onEntrana && (stop == SAND_MAZION || stop == SAND_RETURN);
					case THE_FEUD: return FeudProgress.inVilla(player) && (stop == FEUD_SAFE || stop == FEUD_JEWELS);
					case THE_TOURIST_TRAP: return tourist.staysInside(stop);
					case DESERT_TREASURE: return ancient.staysInside(stop);
					case DEVIOUS_MINDS: return devious.staysInside(stop);
					case CURSE_OF_THE_EMPTY_LORD: return curse.staysInside(stop);
					case THE_GENERALS_SHADOW: return generalsShadow.staysInside(stop);
					case HAZEEL_CULT: return hazeel.staysInside(stop);
					case MY_ARMS_BIG_ADVENTURE: return myArm.staysInside(stop);
					case SWAN_SONG: return swan.staysInside(stop);
					case COLD_WAR: return coldWar.staysInside(stop);
					case MAKING_FRIENDS_WITH_MY_ARM: return weiss.staysInside(stop);
					case SECRETS_OF_THE_NORTH: return north.staysInside(stop);
					case THE_GARDEN_OF_DEATH: return GardenDeathProgress.inRuin(player);
					case HIS_FAITHFUL_SERVANTS: return barrows.staysInside(stop);
					case ENAKHRAS_LAMENT: return EnakhraProgress.inside(player);
					case DESERT_TREASURE_II: return desertTwo.insideFor(stop);
					case THE_GOLEM: case SHADOW_OF_THE_STORM: return uzer.insideFor(stop);
					case WITCHS_HOUSE: return witchHouse.insideFor(stop);
					case HORROR_FROM_THE_DEEP: return lighthouse.insideFor(stop);
					case ZOGRE_FLESH_EATERS: return zogre.insideFor(stop);
					case RUM_DEAL: return RumDealProgress.onIsland(player) && RumDealProgress.onIsland(stop.destination);
					case CABIN_FEVER: return CabinFeverProgress.atSea(player) && CabinFeverProgress.atSea(stop.destination);
					case THE_GREAT_BRAIN_ROBBERY: return BrainRobberyProgress.harmony(player) && BrainRobberyProgress.harmony(stop.destination);
					case A_SOULS_BANE: return SoulBaneProgress.inRift(player) && SoulBaneProgress.inRift(stop.destination);
					case RAG_AND_BONE_MAN_III: return RagThirdProgress.illusionStop(stop)
						|| ragThird != null && ragThird.inAsylum && RagThirdProgress.inAsylum(stop.destination);
					case ROYAL_TROUBLE: return MiscellaniaProgress.inDungeon(player)
						&& (MiscellaniaProgress.inDungeon(stop.destination) || stop == ROY_DIARY);
					case MOUNTAIN_DAUGHTER: return MountainDaughterProgress.inCave(player)
						|| MountainDaughterProgress.lakeIsland(player) != 0;
					case THE_FREMENNIK_ISLES: return FremennikIslesProgress.inCaves(player) && FremennikIslesProgress.inCaves(stop.destination);
					case THE_FREMENNIK_EXILES: return FremennikExilesProgress.chamber(player)
						&& FremennikExilesProgress.chamber(stop.destination);
					case OLAFS_QUEST: return OlafsQuestProgress.inCave(player) && OlafsQuestProgress.inCave(stop.destination);
					case PRINCE_ALI_RESCUE: return stop == ALI_FREE && PrinceAliProgress.inCell(player);
					case THE_GRAVEYARD: return GraveyardProgress.inCave(player) && GraveyardProgress.inCave(stop.destination)
						|| GraveyardProgress.weissmere(player) && GraveyardProgress.weissmere(stop.destination)
						|| (GraveyardProgress.weissmere(player) || GraveyardProgress.inCave(player)) && stop == GY_EVAC
						|| GraveyardProgress.vision(player) && stop == GY_VISION
						|| OlafsQuestProgress.inCave(player) && OlafsQuestProgress.inCave(stop.destination)
						|| GraveyardProgress.inFireAltar(player) && stop == GY_FIRE;
					case TOWER_OF_LIFE: return TowerOfLifeProgress.inBasement(player) && stop == TOL_FINISH
						|| TowerOfLifeProgress.insideTower(player) && TowerOfLifeProgress.insideTower(stop.destination);
					case RECIPE_FOR_DISASTER_DWARF: case RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE:
					case RECIPE_FOR_DISASTER_PIRATE_PETE: case RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE:
					case RECIPE_FOR_DISASTER_EVIL_DAVE: case RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE:
					case RECIPE_FOR_DISASTER_SIR_AMIK_VARZE: case RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR:
					case RECIPE_FOR_DISASTER_FINALE:
						return feastRescue != null && feastRescue.insideFor(stop);
					case PANDEMONIUM: return pandemonium.interior() || PandemoniumProgress.onIsland(player)
						&& PandemoniumProgress.onIsland(stop.destination);
					case LAND_OF_THE_GOBLINS:
						return GoblinTempleProgress.inCaveOrTemple(player)
							&& GoblinTempleProgress.CAVE_ENTRANCE.equals(stop.destination)
							|| GoblinTempleProgress.inSouthDungeon(player) && (stop == LOTG_MACHINE || stop == LOTG_FINISH)
							|| stop == LOTG_FINISH && GoblinTempleProgress.inYubiusk(player);
					case ANOTHER_SLICE_OF_HAM:
						return DorgeshTransit.inStation(player) && stop != SLICE_MACE_RECOVERY
							|| SliceProgress.insideVillageScene(player) && (stop == SLICE_COVER || stop == SLICE_SNIPERS)
							|| (SliceProgress.inBase(player) || DorgeshuunProgress.inSwamp(player))
								&& (stop == SLICE_STEALTH || stop == SLICE_BREAK_PRAYER || stop == SLICE_FIGHT || stop == SLICE_FINISH);
					case BETWEEN_A_ROCK: return BetweenRockProgress.inRealm(player)
						|| BetweenRockProgress.dwarvenMine(player) && (stop == ROCK_CART_PAGE || stop == ROCK_SCORPION_PAGE
							|| stop == ROCK_MINING_PAGE || stop == ROCK_BOOK)
						|| stop == ROCK_KHORVAK && DwarvenProgress.inTunnel(player);
					case FORGETTABLE_TALE: return ForgettableProgress.inTunnels(player) && stop != FORGET_REPORT
						|| DwarvenProgress.inTunnel(player) && (stop == FORGET_KHORVAK || stop == FORGET_WOLF_BACK);
					case THE_GIANT_DWARF: return stop == GIANT_START && GiantDwarfProgress.inCaves(player)
						|| GiantDwarfProgress.inCity(player) && stop != GIANT_THURGO && stop != GIANT_IMCANDO;
					case DWARF_CANNON: return DwarvenProgress.cannonInterior(player);
					case FISHING_CONTEST:
						return (stop == FISHCON_PIPE || stop == FISHCON_CATCH || stop == FISHCON_CARP) && DwarvenProgress.inContest(player);
					case THE_BLOOD_MOON_RISES: return bloodMoon.interior(stop, player);
					case IN_SEARCH_OF_THE_MYREQUE: case IN_AID_OF_THE_MYREQUE:
						return MyrequeProgress.interior(stop, player);
					case DEMON_SLAYER: return stop == DEMON_SEWER && DemonSlayerProgress.inSewer(player)
						|| stop == DEMON_BANISH && demonSlayer.weakened;
					case TEMPLE_OF_IKOV: return IkovProgress.inDungeon(player)
						&& stop != IKOV_FINISH && stop != IKOV_LIGHTEN;
					case DRAGON_SLAYER_II:
						var anchor = DragonSlayerTwoProgress.surface(player);
						return stop == D2_HERB && DragonSlayerTwoProgress.inTrollStronghold(player)
							|| anchor != player && (anchor != D2_CRYPT.destination && anchor != D2_JUNGLE.destination
							|| stop == D2_CRYPT || stop == D2_JUNGLE);
					case LEGENDS_QUEST: return LegendsProgress.underground(player)
						|| LegendsProgress.inJungle(player) && stop != LG_BOWL && stop != LG_REPORT;
					case BLACK_KNIGHTS_FORTRESS: return CamelotProgress.inFortress(player);
					case MURDER_MYSTERY: return CamelotProgress.inManor(player) && stop != MM_POISON;
					case KINGS_RANSOM: return CamelotProgress.inKeep(player) || CamelotProgress.inFortressBasement(player)
						|| CamelotProgress.inCourt(player) || CamelotProgress.inManor(player) && stop == KR_CLUES;
					case LOST_CITY: return entranaIsland(player) || entranaDungeon(player);
					case FAIRYTALE_I__GROWING_PAINS: return FairyTravel.inZanaris(player) || within(3435, 9733, 3448, 9746);
					case FAIRYTALE_II__CURE_A_QUEEN:
						return FairyTravel.inZanaris(player) || within(2324, 4420, 2367, 4468)
							|| within(2060, 4806, 2098, 4862) || within(3009, 5312, 3072, 5380);
					case TROLL_STRONGHOLD:
					case TROLL_ROMANCE:
					case EADGARS_RUSE:
						return within(2820, 10048, 2901, 10110) || within(2904, 10019, 2927, 10037)
							|| within(2764, 10184, 2808, 10237);
					case PRIEST_IN_PERIL:
					case NATURE_SPIRIT:
					case GHOSTS_AHOY: return morytania != null && morytania.inside(stop);
					default: return false;
				}
			}).findFirst().orElse(null);
	}

	private boolean within(int west, int south, int east, int north)
	{
		return player.getX() >= west && player.getX() <= east && player.getY() >= south && player.getY() <= north;
	}

	private boolean inTrollStronghold()
	{
		return player != null && (within(2820, 3618, 2930, 3750)
			|| within(2820, 10048, 2901, 10110) || within(2904, 10019, 2927, 10037));
	}

	static boolean inGlouphrieSewer(WorldPoint point)
	{
		return point != null && point.getX() >= 1470 && point.getX() <= 1534 && point.getY() >= 4226 && point.getY() <= 4334;
	}

	static boolean entranaIsland(WorldPoint point)
	{
		return point != null && point.getX() >= 2798 && point.getX() <= 2878 && point.getY() >= 3327 && point.getY() <= 3394;
	}

	static boolean entranaDungeon(WorldPoint point)
	{
		return point != null && point.getX() >= 2817 && point.getX() <= 2879 && point.getY() >= 9722 && point.getY() <= 9784;
	}
}
