package com.questweaver.planner;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.questhelper.QuestHelperConfig;
import com.questhelper.collections.ItemCollections;
import com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother;
import com.questhelper.helpers.quests.hazeelcult.HazeelValves;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.requirements.util.Port;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questhelper.questinfo.QuestVarbits;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Experience;
import net.runelite.api.GameObject;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.Scene;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL;
import static com.questhelper.questinfo.QuestHelperQuest.DESERT_TREASURE;
import static com.questhelper.questinfo.QuestHelperQuest.DRAGON_SLAYER_II;
import static com.questhelper.questinfo.QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD;
import static com.questhelper.questinfo.QuestHelperQuest.DREAM_MENTOR;
import static com.questhelper.questinfo.QuestHelperQuest.ENTER_THE_ABYSS;
import static com.questhelper.questinfo.QuestHelperQuest.HORROR_FROM_THE_DEEP;
import static com.questhelper.questinfo.QuestHelperQuest.HIS_FAITHFUL_SERVANTS;
import static com.questhelper.questinfo.QuestHelperQuest.LUNAR_DIPLOMACY;
import static com.questhelper.questinfo.QuestHelperQuest.TEMPLE_OF_THE_EYE;
import static com.questhelper.questinfo.QuestHelperQuest.TEMPLE_OF_IKOV;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GARDEN_OF_DEATH;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GENERALS_SHADOW;
import static com.questhelper.questinfo.QuestHelperQuest.THE_CORSAIR_CURSE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_TOURIST_TRAP;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Replay with a journal whose completed awards independently add up to the starting tally. */
class MidCapeReplayTest
{
	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void touristTrapRecommendationsObserveTheFirstChoiceBeforeRecommendingTheSecond(AccountType account,
		@TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.client.position = IRENA;
		game.journal.put(THE_TOURIST_TRAP.getId(), 0);
		game.touristProgress = 27;
		game.completedFlags.add(VarbitID.TOURTRAP_ANA_VISIBLE_SHANTY_PASS);
		game.client.xp.put(Skill.THIEVING, THIEVING_70 - 8_000);
		assertTouristThievingAdvice(game.observe());
		game.claimFirstTouristReward();
		assertTouristThievingAdvice(game.observe());
	}

	private static final WorldPoint ONEIROMANCER = new WorldPoint(2151, 3867, 0);
	private static final WorldPoint ALEC_KINCADE = new WorldPoint(2458, 2869, 0);
	private static final WorldPoint COVE_BANK = new WorldPoint(2569, 2865, 0);
	private static final WorldPoint IRENA = new WorldPoint(3304, 3112, 0);
	private static final WorldPoint SHANTAY_BANK = new WorldPoint(3308, 3121, 0);
	private static final WorldPoint SMOKE_DUNGEON_ARRIVAL = new WorldPoint(3205, 9379, 0);
	private static final WorldPoint SHADOW_DUNGEON_ARRIVAL = new WorldPoint(2629, 5072, 0);
	private static final WorldPoint SEERS_BANK = new WorldPoint(2726, 3493, 0);
	private static final WorldPoint EAST_ARDOUGNE_BANK = new WorldPoint(2615, 3332, 0);
	private static final WorldPoint EAST_FALADOR_BANK = new WorldPoint(3013, 3355, 0);
	private static final List<Integer> GHOST_STORIES = List.of(VarbitID.SECRET_GHOST1_BACKSTORY, VarbitID.SECRET_GHOST2_BACKSTORY,
		VarbitID.SECRET_GHOST3_BACKSTORY, VarbitID.SECRET_GHOST4_BACKSTORY, VarbitID.SECRET_GHOST5_BACKSTORY, VarbitID.SECRET_GHOST6_BACKSTORY);
	private static final Map<Stop, Integer> KHAZARD_SCOUTS = Map.of(Stop.GSH_KARAMJA, VarbitID.SHADOW_MAJ_SCOUT1,
		Stop.GSH_GNOME, VarbitID.SHADOW_MAJ_SCOUT2, Stop.GSH_FALADOR, VarbitID.SHADOW_MAJ_SCOUT3, Stop.GSH_SHANTAY, VarbitID.SHADOW_MAJ_SCOUT4);
	private static final Map<Stop, Integer> SMOKE_TORCHES = Map.of(Stop.DT1_SMOKE_NE, VarbitID.FD_TORCH_COUNT1,
		Stop.DT1_SMOKE_SE, VarbitID.FD_TORCH_COUNT2, Stop.DT1_SMOKE_NW, VarbitID.FD_TORCH_COUNT4,
		Stop.DT1_SMOKE_SW, VarbitID.FD_TORCH_COUNT3);
	private static final Map<Integer, Integer> MIRROR_NOTES = Map.of(ItemID.MAGIC_LOGS, ItemID.Cert.MAGIC_LOGS,
		ItemID.STEEL_BAR, ItemID.Cert.STEEL_BAR, ItemID.MOLTEN_GLASS, ItemID.Cert.MOLTEN_GLASS);
	private static final int THIEVING_70 = Experience.getXpForLevel(70);
	private static final int THIEVING_BEFORE_DRAGON_SLAYER_TWO = THIEVING_70 - 58_000;
	private static final WorldPoint DALLAS_AT_MUSA_POINT = new WorldPoint(2924, 3146, 0);
	private static final WorldPoint BLOCKED_PASSAGE = new WorldPoint(2860, 9648, 0);
	private static final WorldPoint DRAGONKIN_MURAL = new WorldPoint(2867, 9680, 0);
	private static final WorldPoint DALLAS_ON_FOSSIL_ISLAND = new WorldPoint(3762, 3868, 0);
	private static final WorldPoint FOSSIL_MAP = new WorldPoint(3764, 3869, 0);
	private static final WorldPoint JARDRIC = new WorldPoint(3719, 3812, 0);
	private static final WorldPoint MUSEUM_BANK = new WorldPoint(3741, 3805, 0);
	private static final WorldPoint ROWBOAT = new WorldPoint(3659, 3849, 0);
	private static final WorldPoint DALLAS_AT_ROWBOAT = new WorldPoint(3663, 3849, 0);
	private static final WorldPoint LITHKREN_LANDING = new WorldPoint(3583, 3973, 0);
	private static final WorldPoint DALLAS_BENEATH_LITHKREN = new WorldPoint(3549, 10419, 0);
	private static final WorldPoint AIVAS_SKELETON = new WorldPoint(3555, 10419, 0);
	private static final WorldPoint DIGSITE = new WorldPoint(3362, 3445, 0);
	private static final WorldPoint BOB_AT_CATHERBY = new WorldPoint(2824, 3441, 0);
	private static final WorldPoint SPHINX = new WorldPoint(3301, 2785, 0);
	private static final WorldPoint LUNAR_BANK = new WorldPoint(2098, 3920, 0);
	private static final WorldPoint LUNAR_SINK = new WorldPoint(2091, 3922, 0);
	private static final WorldPoint BRAZIER = new WorldPoint(2073, 3912, 0);
	private static final WorldPoint DREAM_BOB = new WorldPoint(1824, 5209, 2);
	private static final WorldPoint ROBERT = new WorldPoint(1824, 5224, 2);
	private static final WorldPoint TROLL_KITCHEN = new WorldPoint(2853, 10050, 1);
	private static final WorldPoint GOUTWEED_CRATE = new WorldPoint(2857, 10074, 0);
	private static final WorldPoint PORT_SARIM = new WorldPoint(3054, 3245, 0);
	private static final WorldPoint AMELIA = new WorldPoint(1540, 3545, 0);
	private static final WorldPoint SHAYZIEN_CRYPT = new WorldPoint(1483, 3548, 0);
	private static final WorldPoint CRYPT_TOP_LADDER = new WorldPoint(1524, 9967, 3);
	private static final WorldPoint CRYPT_STAIRS = new WorldPoint(1511, 9979, 2);
	private static final WorldPoint CAMORRA_TOMB = new WorldPoint(1504, 9939, 1);
	private static final WorldPoint VARROCK_BANK = new WorldPoint(3185, 3436, 0);
	private static final WorldPoint RELDO = new WorldPoint(3209, 3492, 0);
	private static final WorldPoint SARAH = new WorldPoint(3674, 3469, 0);
	private static final WorldPoint DRAYNOR_BANK = new WorldPoint(3092, 3245, 0);
	private static final WorldPoint AVA = new WorldPoint(3093, 3357, 0);
	private static final WorldPoint MORT_MYRE_GATE = new WorldPoint(3444, 3458, 0);
	private static final WorldPoint TRISTAN_DIG_SPOT = new WorldPoint(3493, 3390, 0);
	private static final WorldPoint TORFINN = new WorldPoint(2640, 3696, 0);
	private static final WorldPoint UNGAEL = new WorldPoint(2277, 4034, 0);
	private static final WorldPoint UNGAEL_CHEST = new WorldPoint(2293, 10467, 0);
	private static final WorldPoint SHILO_BANK = new WorldPoint(2852, 2955, 0);
	private static final WorldPoint KHARAZI_MAZE = new WorldPoint(2944, 2895, 0);
	private static final WorldPoint MITHRIL_DOOR = new WorldPoint(1759, 5343, 1);
	private static final WorldPoint DRAGON_FORGE = new WorldPoint(1748, 5288, 1);
	private static final WorldPoint LITHKREN_VAULT = new WorldPoint(1566, 5099, 0);
	private static final WorldPoint REPAIR_SHIP = new WorldPoint(1701, 5543, 1);
	private static final WorldPoint FLAGSHIP = new WorldPoint(1621, 5666, 0);
	private static final WorldPoint WILDERNESS_MAGE = new WorldPoint(3102, 3557, 0);
	private static final WorldPoint VARROCK_MAGE = new WorldPoint(3259, 3383, 0);
	private static final WorldPoint INNER_ABYSS = new WorldPoint(3039, 4834, 0);
	private static final WorldPoint WIZARDS_TOWER = new WorldPoint(3104, 9574, 0);
	private static final WorldPoint RIFT_LOBBY = new WorldPoint(2400, 5667, 0);
	private static final WorldPoint PERSTEN = new WorldPoint(3285, 3232, 0);
	private static final int RUNECRAFT_60 = Experience.getXpForLevel(60);
	private static final int STARTING_RUNECRAFT_XP = RUNECRAFT_60 - 9_000;
	private static final int MUSA_FARE = 30;
	private static final int MAGIC_75 = Experience.getXpForLevel(75);
	private static final int CAPE_POINTS = 357;
	private static final int BARCRAWL_BUDGET = 208 + 2 * MUSA_FARE;
	private static final int PREPARED_FOOD = 18;
	private static final List<MapSearch> FOSSIL_MAP_SEARCHES = List.of(
		new MapSearch(Stop.D2_CHEST_ONE, new WorldPoint(3765, 3873, 0), List.of(
			new Piece(ItemID.FOSSIL_MAP_PIECE_A1, VarbitID.FOSSIL_MAP_PIECE_A1), new Piece(ItemID.FOSSIL_MAP_PIECE_A3, VarbitID.FOSSIL_MAP_PIECE_A3),
			new Piece(ItemID.FOSSIL_MAP_PIECE_A4, VarbitID.FOSSIL_MAP_PIECE_A4), new Piece(ItemID.FOSSIL_MAP_PIECE_A6, VarbitID.FOSSIL_MAP_PIECE_A6),
			new Piece(ItemID.FOSSIL_MAP_PIECE_B1, VarbitID.FOSSIL_MAP_PIECE_B1))),
		new MapSearch(Stop.D2_CHEST_TWO, new WorldPoint(3767, 3874, 1), List.of(
			new Piece(ItemID.FOSSIL_MAP_PIECE_B2, VarbitID.FOSSIL_MAP_PIECE_B2), new Piece(ItemID.FOSSIL_MAP_PIECE_B4, VarbitID.FOSSIL_MAP_PIECE_B4),
			new Piece(ItemID.FOSSIL_MAP_PIECE_B5, VarbitID.FOSSIL_MAP_PIECE_B5))),
		new MapSearch(Stop.D2_FUNGI, new WorldPoint(3755, 3873, 0), List.of(
			new Piece(ItemID.FOSSIL_MAP_PIECE_C1, VarbitID.FOSSIL_MAP_PIECE_C1), new Piece(ItemID.FOSSIL_MAP_PIECE_C3, VarbitID.FOSSIL_MAP_PIECE_C3),
			new Piece(ItemID.FOSSIL_MAP_PIECE_C4, VarbitID.FOSSIL_MAP_PIECE_C4), new Piece(ItemID.FOSSIL_MAP_PIECE_C5, VarbitID.FOSSIL_MAP_PIECE_C5))),
		new MapSearch(Stop.D2_BRIAR, new WorldPoint(3765, 3862, 0), List.of(
			new Piece(ItemID.FOSSIL_MAP_PIECE_D2, VarbitID.FOSSIL_MAP_PIECE_D2), new Piece(ItemID.FOSSIL_MAP_PIECE_D4, VarbitID.FOSSIL_MAP_PIECE_D4),
			new Piece(ItemID.FOSSIL_MAP_PIECE_D5, VarbitID.FOSSIL_MAP_PIECE_D5), new Piece(ItemID.FOSSIL_MAP_PIECE_D6, VarbitID.FOSSIL_MAP_PIECE_D6),
			new Piece(ItemID.FOSSIL_MAP_PIECE_E1, VarbitID.FOSSIL_MAP_PIECE_E1), new Piece(ItemID.FOSSIL_MAP_PIECE_E2, VarbitID.FOSSIL_MAP_PIECE_E2),
			new Piece(ItemID.FOSSIL_MAP_PIECE_E3, VarbitID.FOSSIL_MAP_PIECE_E3))),
		new MapSearch(Stop.D2_MUSHTREE, new WorldPoint(3791, 3877, 0), List.of(
			new Piece(ItemID.FOSSIL_MAP_PIECE_E5, VarbitID.FOSSIL_MAP_PIECE_E5), new Piece(ItemID.FOSSIL_MAP_PIECE_F2, VarbitID.FOSSIL_MAP_PIECE_F2),
			new Piece(ItemID.FOSSIL_MAP_PIECE_F4, VarbitID.FOSSIL_MAP_PIECE_F4), new Piece(ItemID.FOSSIL_MAP_PIECE_F5, VarbitID.FOSSIL_MAP_PIECE_F5),
			new Piece(ItemID.FOSSIL_MAP_PIECE_F6, VarbitID.FOSSIL_MAP_PIECE_F6))));

	@TempDir Path directory;

	static EarlyCapeReplayTest.ReplayState replayTheRemainingKourendHouses(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before, int sword) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		assertEquals(2, game.journal.get(QuestHelperQuest.THE_QUEEN_OF_THIEVES.getId()));
		game.openBankAt(DRAYNOR_BANK);
		game.withdrawCombatStock(sword, 1);
		game.equipGhostItem(sword);
		game.client.bankOpen = false;
		var ferry = KourendRoute.ferry(game.client.position, Stop.DEPTHS_START.destination);
		assertNotNull(ferry);
		assertEquals(0, ferry.coins);
		game.client.position = ferry.departure;
		game.client.position = ferry.arrival;
		game.finishTheDepthsOfDespair(sword);
		game.finishTheKourendHouseInvestigations(sword);
		game.finishTheKingdomInvestigation(sword);
		assertEquals(before.questPoints + 5, game.points);

		game.openBankAt(new WorldPoint(1748, 3601, 0));
		game.depositExcept(Set.of(ItemID.BOOK_OF_THE_DEAD, ItemID.AKD_LAMP, ItemID.ARCHITECTURAL_ALLIANCE_LAMP));
		game.depositWornEquipment();
		game.client.bankOpen = false;
		var back = KourendRoute.ferry(game.client.position, DRAYNOR_BANK);
		assertNotNull(back);
		assertEquals(0, back.coins);
		game.client.position = back.departure;
		game.client.position = back.arrival;
		var flags = new LinkedHashMap<>(before.varbits);
		for (int id : List.of(VarbitID.HOSIDIUSQUEST, VarbitID.ARCQUEST, VarbitID.SHAYZIENQUEST, VarbitID.AKD))
			flags.put(id, game.client.client.getVarbitValue(id));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayTempleOfIkov(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		int rangedBefore = game.client.observedXp(Skill.RANGED);
		int fletchingBefore = game.client.observedXp(Skill.FLETCHING);
		game.startIkovAndRecoverBoots();
		game.crossBridgeAndCollectIceArrows();
		game.disarmLeverAndDefeatFireWarrior();
		game.payWineldaAndChooseGuardians();
		game.defeatLucien();
		assertEquals(before.questPoints + 1, game.points);
		assertEquals(rangedBefore + 10_500, game.client.observedXp(Skill.RANGED));
		assertEquals(fletchingBefore + 8_000, game.client.observedXp(Skill.FLETCHING));
		game.openBankAt(VARROCK_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		return game.replayState(before.varbits);
	}

	static EarlyCapeReplayTest.ReplayState replayWhatLiesBelow(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before, int weapon, int food) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		int runecraft = game.client.observedXp(Skill.RUNECRAFT);
		int defence = game.client.observedXp(Skill.DEFENCE);
		game.replayWhatLiesBelow(VARROCK_BANK, weapon, food);
		assertEquals(before.questPoints + 1, game.points);
		assertEquals(runecraft + 8_000, game.client.observedXp(Skill.RUNECRAFT));
		assertEquals(defence + 2_000, game.client.observedXp(Skill.DEFENCE));
		game.openBankAt(VARROCK_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		return game.replayState(before.varbits);
	}

	static EarlyCapeReplayTest.ReplayState replayTheHandInTheSand(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		int crafting = game.client.observedXp(Skill.CRAFTING);
		int thieving = game.client.observedXp(Skill.THIEVING);
		game.replayTheHandInTheSand();
		assertEquals(before.questPoints + 1, game.points);
		assertEquals(crafting + 9_000, game.client.observedXp(Skill.CRAFTING));
		assertEquals(thieving + 1_000, game.client.observedXp(Skill.THIEVING));
		var flags = new LinkedHashMap<>(before.varbits);
		for (int id : List.of(VarbitID.HANDSAND_QUEST, VarbitID.HANDSAND_TELE, VarbitID.HANDSAND_COUNTER_MULTI, VarbitID.HANDSAND_SERUM))
			flags.put(id, game.client.client.getVarbitValue(id));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayCrabQuest(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		assertEquals(2, game.journal.get(QuestHelperQuest.CURRENT_AFFAIRS.getId()));
		game.completeCrabQuestOnDognose();
		assertEquals(before.questPoints + 1, game.points);
		var flags = new LinkedHashMap<>(before.varbits);
		for (int id : List.of(VarbitID.SAILING_BOARDED_BOAT, VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK, VarbitID.CRAB_MAIN,
			VarbitID.CRAB_PUT_BACK_IN_INSTANCE, VarbitID.CRAB_SHY, VarbitID.CRAB_KICKED_PENGUIN, VarbitID.CRAB_PARTIAL_COMPLETE))
			flags.put(id, game.client.client.getVarbitValue(id));
		for (var shell : CrabQuestReplayTest.SHELLS) flags.put(shell.flag, game.client.client.getVarbitValue(shell.flag));
		for (var recruit : CrabQuestReplayTest.LEADERS) flags.put(recruit.flag, game.client.client.getVarbitValue(recruit.flag));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayPirateQuests(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.solveTheJiggigInvestigation();
		int observedPrayer = game.client.observedXp(Skill.PRAYER);
		int prayerAtGate = Experience.getXpForLevel(47);
		if (observedPrayer < prayerAtGate)
		{
			var plan = game.midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			assertTrue(plan.blocked.getOrDefault(Stop.RUM_BLESS, "").contains("47 current Prayer points")
				|| !plan.requires.getOrDefault(Stop.RUM_BLESS, Set.of()).isEmpty());
			// This profile supplies the missing points through a later independently observed level increase.
			game.client.xp.put(Skill.PRAYER, prayerAtGate);
		}
		game.finishBraindeathsBrew();
		game.sailWithBillTeach();
		game.collectBillsPay();
		assertEquals(before.questPoints + 5, game.points);
		assertTrue(BrainRobberyProgress.mos(game.client.position));
		assertEquals(2, game.journal.get(QuestHelperQuest.CABIN_FEVER.getId()));
		// Bill’s unlocked return trip puts these profiles back at the Port Phasmatys docks.
		game.client.position = Stop.BRA_PASSAGE.destination;
		game.openBankAt(new WorldPoint(3688, 3466, 0));
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		for (int id : List.of(VarbitID.ZOGRE, VarbitID.DEAL_FARMING, VarbitID.DEAL_BARREL))
			flags.put(id, game.client.client.getVarbitValue(id));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayPiratePete(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before, int weapon) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.sourcePiratePeteSupplies();
		game.freePiratePete(weapon);
		assertEquals(before.questPoints + 1, game.points);
		var flags = new LinkedHashMap<>(before.varbits);
		for (int id : List.of(VarbitID._100_PIRATE_QUEST_VAR, VarbitID.HUNDRED_PIRATE_MEAT_INTRO,
			VarbitID.HUNDRED_PIRATE_CRUMB_INTRO, VarbitID.HUNDRED_PIRATE_COD_INTRO))
			flags.put(id, game.client.client.getVarbitValue(id));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayTheGreatBrainRobbery(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		int prayer = game.client.observedXp(Skill.PRAYER);
		assertTrue(prayer >= Experience.getXpForLevel(50));
		game.prepareHarmonySupplies();
		game.reachHarmonyAndBlessTheWindmill();
		// Both profiles use the crafting table in Fenkenstrain’s castle after their visit to Rufus.
		game.clockmakersBenchUsed = true;
		game.shipFenkenstrainToHarmony();
		game.saveTheMonksAndDefeatBarrelchest(false);
		assertEquals(prayer + 6_000, game.client.observedXp(Skill.PRAYER));
		assertEquals(1, game.quantity(ItemID.BRAIN_BLESSED_LAMP));
		assertEquals(before.questPoints + 2, game.points);
		assertEquals(1, game.quantity(ItemID.ECTOPHIAL));
		game.client.position = new WorldPoint(3659, 3523, 0); // Observe the Ectophial return to the mainland.
		game.openBankAt(new WorldPoint(3688, 3466, 0));
		game.depositExcept(Set.of(ItemID.BRAIN_BLESSED_LAMP));
		game.depositWornEquipment();
		return game.replayState(before.varbits);
	}

	static EarlyCapeReplayTest.ReplayState replayDefenderOfVarrock(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before, int weapon, int food) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.replayDefenderOfVarrock(weapon, food);
		assertEquals(before.questPoints + 2, game.points);
		game.openBankAt(MUSEUM_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		for (int completed : game.completedFlags) flags.put(completed, 1);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayContact(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		int thieving = game.client.observedXp(Skill.THIEVING);
		game.replayContact(true);
		assertEquals(thieving + 7_000, game.client.observedXp(Skill.THIEVING));
		game.spendContactWishes();
		assertEquals(before.questPoints + 1, game.points);
		game.openBankAt(ContactProgress.BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.CONTACT, game.contactStage);
		flags.put(VarbitID.CONTACT_USED_REWARD_LAMP, game.contactWishesSpent);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayTearsOfGuthix(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		int crafting = game.client.observedXp(Skill.CRAFTING);
		game.replayTearsOfGuthix();
		assertEquals(before.questPoints + 1, game.points);
		assertEquals(crafting + 1_000, game.client.observedXp(Skill.CRAFTING));
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.TOG_JUNA_BOWL, game.tearsStage);
		flags.put(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE, game.client.client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayFeastFinale(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.startFeastFinaleAfterTheRescues();
		game.defeatTheCulinaromancer();
		assertEquals(before.questPoints + 1, game.points);
		game.openBankAt(new WorldPoint(3209, 3220, 2));
		game.depositExcept(Set.of(ItemID.HUNDRED_REWARDLAMP));
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		for (int flag : List.of(VarbitID.HUNDRED_MAIN_QUEST_VAR, VarbitID.HUNDRED_MINIONSKILLED_TALLY))
			flags.put(flag, game.client.client.getVarbitValue(flag));
		return game.replayState(flags);
	}

	static Map<Integer, Integer> feastFinaleRunes()
	{
		return Map.of(ItemID.AIRRUNE, 152, ItemID.WATERRUNE, 48, ItemID.FIRERUNE, 96,
			ItemID.EARTHRUNE, 24, ItemID.CHAOSRUNE, 64);
	}

	static EarlyCapeReplayTest.ReplayState replayColdWar(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.replayColdWar();
		assertEquals(before.questPoints + 1, game.points);
		game.openBankAt(EAST_ARDOUGNE_BANK);
		game.depositExcept(Set.of());
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.PENG_QUEST, game.coldWarStage);
		for (int flag : List.of(VarbitID.PENG_MULTI_HIDE, VarbitID.PENG_MULTI_KGP, VarbitID.PENG_TRANSMOG))
			flags.put(flag, game.client.client.getVarbitValue(flag));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayDeviousMinds(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.replayDeviousMinds(true);
		assertEquals(before.questPoints + 1, game.points);
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.DEVIOUS_MAIN, game.deviousStage);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayFremennikExiles(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.investigateTheRellekkaSandpit();
		game.collectExilesLunarMaterials();
		game.restoreVsShield();
		game.defendRellekkaAndDefeatTheJormungand();
		assertEquals(before.questPoints + 2, game.points);
		game.openBankAt(EAST_ARDOUGNE_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		int stage = QuestVarbits.QUEST_THE_FREMENNIK_EXILES.getId();
		flags.put(stage, game.client.client.getVarbitValue(stage));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayMakingFriendsWithMyArm(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.replayMakingFriendsWithMyArm(true);
		assertEquals(before.questPoints + 2, game.points);
		game.openBankAt(EAST_ARDOUGNE_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.MY2ARM_STATUS, game.weissStage);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayBeneathCursedSands(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		var stock = new UllekCombatStock(ItemID.SWORDFISH, ItemID.DTTD_BONE_CROSSBOW, ItemID.DTTD_BONE_CROSSBOW_BOLT,
			28, 150, 112);
		game.openTheUllekTomb(stock);
		game.meetTheHighPriestOfScabaras(stock);
		game.finishBeneathCursedSands(stock);
		assertEquals(before.questPoints + 2, game.points);
		assertEquals(before.xp.get(Skill.AGILITY) + 50_000, game.client.observedXp(Skill.AGILITY));
		game.openBankAt(ContactProgress.BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.BCS, game.cursedSandsStage);
		flags.put(VarbitID.BCS_FOUND_MOULD, game.scarabMouldEvidence);
		flags.put(VarbitID.BCS_INVESTIGATED_ENTRY, 1);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replaySecretsOfTheNorth(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.replaySecretsOfTheNorth(true);
		assertEquals(before.questPoints + 2, game.points);
		assertEquals(before.xp.get(Skill.AGILITY) + 60_000, game.client.observedXp(Skill.AGILITY));
		assertEquals(before.xp.get(Skill.THIEVING) + 50_000, game.client.observedXp(Skill.THIEVING));
		assertEquals(Math.max(before.xp.get(Skill.HUNTER), Experience.getXpForLevel(56)) + 40_000,
			game.client.observedXp(Skill.HUNTER));
		game.openBankAt(EAST_ARDOUGNE_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.SOTN, game.northStage);
		flags.put(VarbitID.SOTN_GHORROCK_LEVER, game.northLever);
		for (int flag : game.completedFlags) flags.put(flag, game.client.client.getVarbitValue(flag));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayTheGeneralsShadow(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.prepareToSeeValdez();
		game.collectGhostlyRobes();
		game.startGeneralsShadow(true);
		game.visitKhazardsScouts(true);
		game.defeatBouncersGhost(true);
		assertEquals(before.questPoints, game.points);
		assertEquals(before.xp.get(Skill.SLAYER) + 2_000, game.client.observedXp(Skill.SLAYER));
		game.openBankAt(EAST_ARDOUGNE_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.SPELLBOOK, game.activeSpellbook);
		flags.put(VarbitID.SECRET_GHOST_RANDOMISER, game.ghostPath);
		flags.put(VarbitID.SHADOW_MAJ_SEER, game.seerProgress);
		flags.put(VarbitID.SHADOW_MAJ_MAIN, game.generalsStage);
		for (int flag : game.completedFlags) flags.put(flag, game.client.client.getVarbitValue(flag));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayTheGreatConch(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.restoreTheGreatConch(true);
		game.investigateTheRedReef(true);
		assertEquals(before.questPoints + 3, game.points);
		assertEquals(before.xp.get(Skill.SLAYER) + 8_000, game.client.observedXp(Skill.SLAYER));
		assertEquals(Experience.getXpForLevel(52) + 15_000, game.client.observedXp(Skill.SAILING));
		game.openBankAt(ConchProgress.CONCH_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		for (int flag : List.of(VarbitID.TT, VarbitID.TT_FREE_SHIELD, VarbitID.TRR, VarbitID.PLAYER_DIVING,
			VarbitID.SAILING_BOARDED_BOAT, VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK))
			flags.put(flag, game.client.client.getVarbitValue(flag));
		for (var repair : TroubledTortugansReplayTest.REPAIRS) flags.put(repair.flag, 2);
		for (var clue : TroubledTortugansReplayTest.TRAIL) flags.put(clue.flag, 1);
		for (var exhibit : RedReefReplayTest.EXHIBITS) flags.put(exhibit.flag, 1);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayFallenFromGrace(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.resolveTheDisappearancesOnWyrmscraig(true);
		assertEquals(before.questPoints + 2, game.points);
		game.client.position = Port.WYRMSCRAIG.getGangplankLocation();
		game.setSailingBoat(true, Port.WYRMSCRAIG);
		game.client.position = Port.THE_SUMMER_SHORE.getGangplankLocation();
		game.setSailingBoat(false, Port.THE_SUMMER_SHORE);
		var flags = new LinkedHashMap<>(before.varbits);
		for (int flag : List.of(VarbitID.FFG, VarbitID.WYRMSCRAIG_ENTRY, VarbitID.FFG_TROLLS_KILLED,
			VarbitID.FFG_KEY_USED, VarbitID.SAILING_BOARDED_BOAT, VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK))
			flags.put(flag, game.client.client.getVarbitValue(flag));
		game.openBankAt(ConchProgress.CONCH_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayGraveyard(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.completeTheGraveyardExpedition(ItemID.SWORDFISH);
		assertEquals(before.questPoints + 3, game.points);
		game.openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
		game.depositExcept(Set.of(ItemID.GRAVEYARD_REWARD_LAMP));
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		for (int flag : List.of(VarbitID.GRAVEYARD, VarbitID.GRAVEYARD_REWARD_LAMPS,
			VarbitID.GRAVEYARD_SHORTCUT_UNLOCKED, VarbitID.SAILING_BOARDED_BOAT))
		{
			flags.put(flag, game.client.client.getVarbitValue(flag));
		}
		return game.replayState(flags);
	}

	static int graveyardSoulRuneCost(int missing)
	{
		return java.util.stream.IntStream.range(0, missing).map(index -> 300 + 3 * index / 10).sum();
	}

	static EarlyCapeReplayTest.ReplayState replayWhileGuthixSleeps(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		when(game.client.client.getVarbitValue(VarbitID.SPELLBOOK)).thenAnswer(call -> game.activeSpellbook);
		game.reportMovariosResearch(true);
		game.recruitTheGuardians(true);
		game.rescueSilif(true);
		game.resolveSurokAndReachChapel(true);
		game.finishWhileGuthixSleeps(true);
		assertEquals(before.questPoints + 5, game.points);
		game.openBankAt(new WorldPoint(3012, 3356, 0));
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		for (int completed : game.completedFlags) flags.put(completed, 1);
		flags.put(VarbitID.WGS, game.guthixStage);
		flags.put(VarbitID.SPELLBOOK, game.activeSpellbook);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replaySongOfTheElves(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.earlySong = true;
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		when(game.client.client.getVarbitValue(VarbitID.SPELLBOOK)).thenAnswer(call -> game.activeSpellbook);
		game.freeElenaFromTheCastle();
		game.recruitArdougneSupport();
		game.followTheArdougneUprising();
		game.solveBaxtoriansPillars();
		game.plantCadantineAndFindAmlodd();
		game.repairTrahaearnsExoskeleton();
		game.prepareTheInversionPotion();
		game.enterTheGrandLibrary();
		game.openTheIthellAndCadarnSeals();
		game.openTheCrwysSeal();
		game.openTheAmloddSeal();
		game.openTheMeilyrSeal();
		game.openTheHefinSeal();
		game.openTheTrahaearnSeal();
		game.openTheIorwerthSeal();
		game.findTheEldersAndRecoverTheOrb();
		game.followYsgawynAndDefendLletya();
		game.reuniteIthellAndMeilyr();
		game.defendTheDwarvenCamp();
		game.defeatSerenAndEnterPrifddinas();
		assertEquals(before.questPoints + 4, game.points);
		game.openBankAt(EAST_ARDOUGNE_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
		flags.put(stage, game.client.client.getVarbitValue(stage));
		flags.put(VarbitID.SPELLBOOK, game.activeSpellbook);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayDragonSlayerTwoOpening(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.earlyDragon = true;
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.openBankAt(DRAYNOR_BANK);
		game.withdrawCombatStock(ItemID.BLISTERWOOD_FLAIL, 1);
		game.consume(ItemID.BLISTERWOOD_FLAIL, 1);
		game.client.worn = new Item[]{new Item(ItemID.BLISTERWOOD_FLAIL, 1)};
		game.withdrawCombatStock(ItemID.COINS, MUSA_FARE);
		game.withdrawCombatStock(ItemID.SWORDFISH, 12);
		game.client.bankOpen = false;
		assertEquals(2, game.journal.get(THE_CORSAIR_CURSE.getId()));
		game.client.position = ALEC_KINCADE;
		assertTrue(queuedIndex(game.observe(), Stop.D2_START) >= 0);
		game.startDragonSlayerTwo();
		game.replayDragonMuralAndMap();
		assertTrue(game.mapBatches.size() > 1);
		game.askJardricAboutBoat();
		game.openMuseumBank();
		var boatPack = game.rowboatPack();
		game.nails = boatPack.entries.stream().filter(entry -> ItemCollections.NAILS.getItems().contains(entry.getItemId()))
			.filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() >= 13)
			.findFirst().orElseThrow().getItemId();
		game.packRowboatMaterials(boatPack);
		game.bendNailAtRowboat();
		game.openMuseumBank();
		game.withdraw(game.rowboatPack(), game.nails, 1);
		game.buildRowboat();
		game.reportRowboatToDallas();
		assertEquals(70, game.dragonStage);
		assertTrue(queuedIndex(game.observe(), Stop.D2_LITHKREN) >= 0);
		assertEquals(before.questPoints, game.points);
		game.openBankAt(MUSEUM_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		game.client.position = DALLAS_AT_ROWBOAT;
		var flags = new LinkedHashMap<>(before.varbits);
		for (var search : FOSSIL_MAP_SEARCHES)
			for (var piece : search.pieces) flags.put(piece.handedInFlag, 1);
		flags.put(VarbitID.DS2, game.dragonStage);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayDragonSlayerTwoKeys(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.earlyDragon = true;
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.dragonStage = before.varbits.getOrDefault(VarbitID.DS2, 0);
		when(game.client.client.getVarbitValue(VarbitID.DS2)).thenAnswer(call -> game.dragonStage);
		when(game.client.client.getVarbitValue(VarbitID.LUNAR_BRAZIER_LIT)).thenAnswer(call -> game.brazierLit ? 1 : 0);
		assertEquals(70, game.dragonStage);
		assertEquals(0, game.journal.get(DRAGON_SLAYER_II.getId()));
		assertTrue(queuedIndex(game.observe(), Stop.D2_LITHKREN) >= 0);
		game.visitLithkren();
		game.leaveLithkrenBeforeReading();
		game.assertLithkrenApproach();
		game.readDiaryAndReport();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_BOB));
		game.returnToFossilIsland();
		game.withdrawEnchantedAmulet();
		game.takeBargeAndSpeakToBob();
		game.speakToSphinx();
		game.sailToLunarIsleAndGetDreamVial();
		game.collectGoutweed();
		game.withdrawDreamSupplies();
		game.addGoutweedAndCrushRune();
		assertTrue(game.packFor(Stop.D2_DREAM_POTION).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.DREAM_ASTRAL_SHARDS
			&& entry.getAction() == TripSupplies.Action.KEEP));
		game.finishDreamPotion();
		game.lightBrazierAndEnter();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_ROBERT));
		game.speakToBobInDreamAndLeave();
		game.assertDreamReentry();
		game.reenterAndDefeatRobert();
		game.speakToBobAfterFight();
		game.prepareCryptLightAndSpeakToAmelia();
		game.inspectCamorraTomb();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_CRYPT));
		game.openTombAndCollectCamorraKey();
		game.returnToMainlandAndFindCensus();
		game.reportCensusAndSpeakToSarah();
		game.makeAndActivateLocatorOrb();
		game.collectTristanKey();
		assertEquals(1, game.quantity(ItemID.DRAGONKIN_KEY_ZEAH));
		assertEquals(1, game.quantity(ItemID.DRAGONKIN_KEY_MORY));
		var plan = game.observe();
		assertEquals(-1, queuedIndex(plan, Stop.D2_SWAMP));
		assertTrue(queuedIndex(plan, Stop.D2_BRUNDT) >= 0);
		assertEquals(before.questPoints, game.points);
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.DS2, game.dragonStage);
		flags.put(VarbitID.DS2_ZEAH, game.camorraProgress);
		flags.put(VarbitID.DS2_MORY, game.tristanProgress);
		flags.put(VarbitID.LUNAR_BRAZIER_LIT, 1);
		game.openBankAt(VARROCK_BANK);
		game.depositExcept(Set.of(ItemID.DRAGONKIN_KEY_ZEAH, ItemID.DRAGONKIN_KEY_MORY));
		game.depositWornEquipment();
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayDragonSlayerTwoFinale(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.earlyDragon = true;
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.dragonStage = before.varbits.getOrDefault(VarbitID.DS2, 0);
		when(game.client.client.getVarbitValue(VarbitID.DS2)).thenAnswer(call -> game.dragonStage);
		game.activeSpellbook = before.varbits.getOrDefault(VarbitID.SPELLBOOK, 0);
		assertEquals(0, game.activeSpellbook, "Crumble Undead and Fire Wave use the standard spellbook");
		assertEquals(125, game.dragonStage);
		assertEquals(1, game.quantity(ItemID.DRAGONKIN_KEY_ZEAH));
		assertEquals(1, game.quantity(ItemID.DRAGONKIN_KEY_MORY));
		game.prepareVorkathAndTakeBoat();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_VORKATH));
		game.defeatVorkathAndRestock();
		assertTrue(queuedIndex(game.observe(), Stop.D2_UNGAEL_KEY) >= 0);
		game.reenterUngaelAndSearchChest();
		game.collectKharaziKey();
		game.learnPyreShipsAndForgeKey();
		assertTrue(queuedIndex(game.observe(), Stop.D2_VAULT) >= 0);
		game.openVaultAndMeetDallas();
		game.speakToBobAndRecruitCouncil();
		assertTrue(queuedIndex(game.observe(), Stop.D2_COUNCIL) >= 0);
		game.finishCouncilAndBoardFleet();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_REPAIR));
		game.repairShipAndReachFlagship();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_WAVES));
		game.clearWavesAndDefeatGalvek();
		assertTrue(queuedIndex(game.observe(), Stop.D2_FINISH) >= 0);
		var awards = Map.of(Skill.SMITHING, 80_000, Skill.MINING, 60_000, Skill.AGILITY, 50_000, Skill.THIEVING, 50_000);
		var priorXp = new EnumMap<Skill, Integer>(Skill.class);
		awards.keySet().forEach(skill -> priorXp.put(skill, game.client.observedXp(skill)));
		game.finishDragonSlayerTwo();
		assertEquals(before.questPoints, game.points);
		game.observePointReward();
		assertEquals(before.questPoints + 5, game.points);
		awards.forEach((skill, xp) -> assertEquals(priorXp.get(skill) + xp, game.client.observedXp(skill)));
		assertEquals(-1, queuedIndex(game.observe(), Stop.D2_FINISH));
		var flags = new LinkedHashMap<>(before.varbits);
		for (int flag : game.completedFlags) flags.put(flag, 1);
		flags.remove(VarbitID.DS2); // Completion is observed in the journal, which supersedes the route stage.
		flags.put(VarbitID.DS2_FREM, game.ungaelProgress);
		flags.put(VarbitID.DS2_KARAM, game.kharaziProgress);
		game.openBankAt(COVE_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayDesertTreasureTwo(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.earlyDesert = true;
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		when(game.client.client.getVarbitValue(VarbitID.SPELLBOOK)).thenAnswer(call -> game.activeSpellbook);
		// A completed earlier quest can leave a cached observation of this shared inventory flag.
		when(game.client.client.getVarbitValue(VarbitID.HOLDING_INVENTORY_LOCATION))
			.thenAnswer(call -> game.completedFlags.contains(VarbitID.HOLDING_INVENTORY_LOCATION) ? 1 : 0);
		if (game.journal.getOrDefault(HIS_FAITHFUL_SERVANTS.getId(), 1) != 2)
		{
			game.replayBarrows();
			assertEquals(before.questPoints, game.points);
		}
		game.researchDesertTreasureTwo();
		var opening = game.observe();
		for (Stop expedition : List.of(Stop.DT2_V_ELISSA, Stop.DT2_L_TEMPLE, Stop.DT2_D_WEISS, Stop.DT2_W_CAMDOZAAL))
			assertTrue(queuedIndex(opening, expedition) >= 0);
		game.replayVardorvisExpedition();
		assertEquals(-1, queuedIndex(game.observe(), Stop.DT2_V_RETURN));
		game.replayLeviathanExpedition();
		assertEquals(-1, queuedIndex(game.observe(), Stop.DT2_L_RETURN));
		game.replayDukeExpedition();
		assertEquals(-1, queuedIndex(game.observe(), Stop.DT2_D_RETURN));
		game.replayWhispererExpedition();
		assertTrue(queuedIndex(game.observe(), Stop.DT2_AMBUSH) >= 0);
		assertEquals(before.questPoints, game.points);
		var beforeLamps = new EnumMap<Skill, Integer>(game.client.xp);
		game.finishDesertTreasureTwo();
		assertEquals(before.questPoints + 5, game.points);
		assertEquals(beforeLamps, game.client.xp);
		assertTrue(queuedIndex(game.observe(), Stop.DT2_LAMPS) >= 0);
		game.openBankAt(DRAYNOR_BANK);
		game.depositExcept(Set.of(ItemID.DT2_REWARD_LAMP));
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		for (int flag : game.completedFlags) flags.put(flag, game.client.client.getVarbitValue(flag));
		flags.put(VarbitID.SPELLBOOK, game.activeSpellbook);
		flags.put(VarbitID.DT2_STRANGLEWOOD, game.vardorvisStage);
		flags.put(VarbitID.DT2_SCAR, game.leviathanStage);
		flags.put(VarbitID.DT2_GHORROCK, game.dukeStage);
		flags.put(VarbitID.DT2_LASSAR, game.whispererStage);
		if (game.barrowsStage > 0) flags.put(VarbitID.HFS, game.barrowsStage);
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayTheBloodMoonRisesAndBuyCape(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.activeSpellbook = before.varbits.getOrDefault(VarbitID.SPELLBOOK, 0);
		when(game.client.client.getVarbitValue(VarbitID.MYQ6)).thenAnswer(call -> game.bloodMoonStage);
		for (int flag : List.of(VarbitID.CASTLE_DRAKAN_TELEPORT, VarbitID.IN_VAMPYRIUM,
			VarbitID.MYQ6_VANESCULA_DRAKAN_FOUND_THE_COG))
			when(game.client.client.getVarbitValue(flag)).thenAnswer(call -> game.completedFlags.contains(flag) ? 1 : 0);
		game.openTheBloodMoonRoute();
		game.crossCastleDrakanAndEscape();
		game.prepareTheHallowedFlailAndDefendTheRefuge();
		game.completeBloodMoonFinale();
		assertEquals(before.questPoints + 4, game.points);
		assertEquals(CAPE_POINTS, game.points);
		assertEquals(1, game.quantity(ItemID.MYQ6_XP_TOME));
		game.crossBloodMoonGraveyard(Stop.SIN_GRAVE_BOAT.destination);
		game.buyTheQuestPointCape(Set.of(ItemID.MYQ6_XP_TOME));
		assertEquals(1, game.quantity(ItemID.SKILLCAPE_QP));
		assertEquals(1, game.quantity(ItemID.SKILLCAPE_QP_HOOD));
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.MYQ6, game.bloodMoonStage);
		flags.put(VarbitID.CASTLE_DRAKAN_TELEPORT, 1);
		return game.replayState(flags);
	}

	private static final Map<Integer, Integer> RANSOM_ARMOUR_PRICES = Map.of(
		ItemID.BLACK_FULL_HELM, 1_372, ItemID.BLACK_PLATEBODY, 3_840, ItemID.BLACK_PLATELEGS, 2_496);

	static int ransomArmourCost(Map<Integer, Integer> bank)
	{
		return RANSOM_ARMOUR_PRICES.entrySet().stream().filter(item -> bank.getOrDefault(item.getKey(), 0) == 0)
			.mapToInt(Map.Entry::getValue).sum();
	}

	static EarlyCapeReplayTest.ReplayState replayKingsRansom(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.freeKingArthur();
		assertEquals(before.questPoints + 1, game.points);
		game.openBankAt(SEERS_BANK);
		game.depositExcept(Set.of(ItemID.KR_REWARD_LAMP));
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.KR_QUEST, game.client.client.getVarbitValue(VarbitID.KR_QUEST));
		return game.replayState(flags);
	}

	static EarlyCapeReplayTest.ReplayState replayCurseOfArrav(AccountType account, Path directory,
		EarlyCapeReplayTest.ReplayState before) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.clear();
		game.client.worn = new Item[0];
		game.adoptReplayState(before);
		game.preserveArravsHeartJar(ArravStock.EARLY);
		game.recoverZemouregalsPlans(ArravStock.EARLY);
		game.finishTheCurseOfArrav(ArravStock.EARLY);
		assertEquals(before.questPoints + 2, game.points);
		game.openBankAt(VARROCK_BANK);
		game.depositExcept(Set.of());
		game.depositWornEquipment();
		var flags = new LinkedHashMap<>(before.varbits);
		flags.put(VarbitID.COA, game.curseArravStage);
		flags.put(VarbitID.COA_FLOOR_PUZZLE_DISABLED, 1);
		return game.replayState(flags);
	}

	private static final class ArravStock
	{
		private static final ArravStock EARLY = new ArravStock(ItemID.DTTD_BONE_CROSSBOW,
			ItemID.DTTD_BONE_CROSSBOW_BOLT, ItemID.SWORDFISH, 65, 180, 10);
		private static final ArravStock MID = new ArravStock(ItemID.XBOWS_CROSSBOW_RUNITE,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, ItemID.SHARK, 28, 40, 6);
		final int crossbow;
		final int bolts;
		final int food;
		final int mastabaBolts;
		final int vaultBolts;
		final int vaultMeals;

		ArravStock(int crossbow, int bolts, int food, int mastabaBolts, int vaultBolts, int vaultMeals)
		{
			this.crossbow = crossbow;
			this.bolts = bolts;
			this.food = food;
			this.mastabaBolts = mastabaBolts;
			this.vaultBolts = vaultBolts;
			this.vaultMeals = vaultMeals;
		}
	}

	private static final class UllekCombatStock
	{
		private static final UllekCombatStock MID_GAME = new UllekCombatStock(ItemID.SHARK, ItemID.XBOWS_CROSSBOW_RUNITE,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 61, 45, 35);
		final int food;
		final int crossbow;
		final int bolts;
		final int rangedLevel;
		final int drawn;
		final int spent;

		UllekCombatStock(int food, int crossbow, int bolts, int rangedLevel, int drawn, int spent)
		{
			this.food = food;
			this.crossbow = crossbow;
			this.bolts = bolts;
			this.rangedLevel = rangedLevel;
			this.drawn = drawn;
			this.spent = spent;
		}
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void midGameRouteObservesRewardsAndUnlocksDesertTreasure(AccountType account) throws Exception
	{
		var game = new Game(account, directory);
		// Both profiles already own these gifts and treaty materials when this replay opens.
		game.bankStock.putAll(Map.of(ItemID.GOLD_RING, 1, ItemID.IRON_BAR, 1, ItemID.LOGS, 1));
		if (account.isIronman()) game.bankStock.put(ItemID.CHOCOLATE_CAKE, 2);
		else game.bankStock.putAll(Map.of(ItemID.SHORTBOW, 1, ItemID.FLOWERS_WATERFALL_QUEST_MIXED, 1));
		game.client.xp.put(Skill.DEFENCE, Experience.getXpForLevel(63));
		var opening = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(198, CAPE_POINTS), opening.getQuestPoints());
		assertEquals(74, game.magicLevel());
		assertTrue(queuedIndex(opening, Stop.DM_FINISH) >= 0, opening.getRoute()::toString);
		assertTrue(queuedIndex(opening, Stop.D2_START) > queuedIndex(opening, Stop.DM_FINISH), opening.getRoute()::toString);
		assertFalse(currentIs(opening, DRAGON_SLAYER_II));

		game.finishDreamMentor();
		game.travelToMythsGuild();
		var beforePointRefresh = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(198, CAPE_POINTS), beforePointRefresh.getQuestPoints());
		assertEquals(75, game.magicLevel());
		assertFalse(currentIs(beforePointRefresh, DRAGON_SLAYER_II));
		assertEquals(1, game.quantity(ItemID.DREAM_LANTERN));

		game.observeDreamMentorPoints();
		var unlocked = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(200, CAPE_POINTS), unlocked.getQuestPoints());
		assertTrue(queuedIndex(unlocked, Stop.D2_START) >= 0, unlocked.getRoute()::toString);
		assertEquals(-1, queuedIndex(unlocked, Stop.DM_FINISH));

		game.startDragonSlayerTwo();
		var started = game.observe();
		assertEquals(-1, queuedIndex(started, Stop.D2_START));
		assertTrue(queuedIndex(started, Stop.D2_MUSA) >= 0, started.getRoute()::toString);
		assertEquals(new TripPresentation.QuestPointProgress(200, CAPE_POINTS), started.getQuestPoints());
		assertTrue(queuedIndex(started, Stop.DM_LAMP) >= 0);
		game.useDreamLampOnMagic();
		assertEquals(-1, queuedIndex(game.observe(), Stop.DM_LAMP));

		game.replayDragonMuralAndMap();
		assertEquals(List.of(8, 4, 7, 5), game.mapBatches);
		assertTrue(queuedIndex(game.observe(), Stop.D2_JARDRIC) >= 0);
		game.askJardricAboutBoat();
		game.openMuseumBank();
		var boatPlan = game.observe();
		assertTrue(queuedIndex(boatPlan, Stop.D2_ROWBOAT) >= 0);
		game.packRowboatMaterials(game.rowboatPack());
		game.bendNailAtRowboat();
		assertTrue(queuedIndex(game.observe(), Stop.D2_ROWBOAT) >= 0);

		game.openMuseumBank();
		var recovery = game.observe();
		assertTrue(queuedIndex(recovery, Stop.D2_ROWBOAT) >= 0);
		var replacement = game.rowboatPack();
		assertEquals(1, replacement.withdrawals.size());
		game.withdraw(replacement, game.nails, 1);
		game.buildRowboat();
		assertTrue(queuedIndex(game.observe(), Stop.D2_ROWBOAT_DALLAS) >= 0);
		game.reportRowboatToDallas();
		assertTrue(queuedIndex(game.observe(), Stop.D2_LITHKREN) >= 0);

		game.visitLithkren();
		game.leaveLithkrenBeforeReading();
		var resume = game.observe();
		assertTrue(queuedIndex(resume, Stop.D2_DIARY) >= 0);
		game.assertLithkrenApproach();

		game.readDiaryAndReport();
		var afterDiary = game.observe();
		assertEquals(-1, queuedIndex(afterDiary, Stop.D2_DIARY));
		assertEquals(0, queuedIndex(afterDiary, Stop.D2_BOB));
		assertTrue(afterDiary.getCurrent().getInstruction().contains("Retrace the stairs and trapdoor"));
		assertTrue(game.client.controller.inGameAdvice().stream().anyMatch(line -> line.contains("south-east rowboat")));
		var amulet = afterDiary.getPacking().getPack().entries.stream()
			.filter(entry -> entry.getItemId() == ItemID.TWOCATS_AMULETOFCATSPEAK).findFirst().orElseThrow();
		assertEquals(TripSupplies.Action.OBTAIN, amulet.getAction());
		assertTrue(amulet.getDetail().isEmpty());
		game.returnToFossilIsland();
		game.withdrawEnchantedAmulet();
		game.takeBargeAndSpeakToBob();
		var afterBob = game.observe();
		assertEquals(-1, queuedIndex(afterBob, Stop.D2_BOB));
		assertTrue(queuedIndex(afterBob, Stop.D2_SPHINX) >= 0);
		game.speakToSphinx();
		assertTrue(queuedIndex(game.observe(), Stop.D2_ONEIRO) >= 0);
		game.sailToLunarIsleAndGetDreamVial();
		var afterVial = game.observe();
		assertEquals(-1, queuedIndex(afterVial, Stop.D2_ONEIRO));
		assertTrue(queuedIndex(afterVial, Stop.D2_HERB) >= 0);
		assertTrue(queuedIndex(afterVial, Stop.D2_DREAM_POTION) > queuedIndex(afterVial, Stop.D2_HERB));
		game.collectGoutweed();
		assertEquals(-1, queuedIndex(game.observe(), Stop.D2_HERB));
		game.withdrawDreamSupplies();
		game.addGoutweedAndCrushRune();
		var groundRunePack = game.packFor(Stop.D2_DREAM_POTION);
		assertFalse(groundRunePack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ASTRALRUNE
			|| entry.getItemId() == ItemID.HAMMER || entry.getItemId() == ItemID.EADGAR_GOUTWEED_HERB));
		assertTrue(groundRunePack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.DREAM_ASTRAL_SHARDS
			&& entry.getAction() == TripSupplies.Action.KEEP));
		game.finishDreamPotion();
		assertEquals(-1, queuedIndex(game.observe(), Stop.D2_DREAM_POTION));
		game.lightBrazierAndEnter();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_ROBERT));
		game.speakToBobInDreamAndLeave();
		game.assertDreamReentry();
		assertTrue(queuedIndex(game.observe(), Stop.D2_ROBERT) >= 0);
		game.reenterAndDefeatRobert();
		assertTrue(queuedIndex(game.observe(), Stop.D2_DREAM_BOB) >= 0);
		game.speakToBobAfterFight();
		var keys = game.observe();
		assertEquals(-1, queuedIndex(keys, Stop.D2_ROBERT));
		assertEquals(-1, queuedIndex(keys, Stop.D2_DREAM_BOB));
		assertTrue(queuedIndex(keys, Stop.D2_AMELIA) >= 0);
		assertTrue(queuedIndex(keys, Stop.D2_RELDO) >= 0);
		game.prepareCryptLightAndSpeakToAmelia();
		var afterAmelia = game.observe();
		assertEquals(-1, queuedIndex(afterAmelia, Stop.D2_AMELIA));
		assertTrue(queuedIndex(afterAmelia, Stop.D2_CRYPT) >= 0);
		game.inspectCamorraTomb();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_CRYPT));
		game.openTombAndCollectCamorraKey();
		var afterCamorra = game.observe();
		assertEquals(-1, queuedIndex(afterCamorra, Stop.D2_CRYPT));
		assertEquals("Shayzien crypt exit", afterCamorra.getCurrent().getLocation());
		game.returnToMainlandAndFindCensus();
		assertTrue(queuedIndex(game.observe(), Stop.D2_RELDO) >= 0);
		game.reportCensusAndSpeakToSarah();
		var afterSarah = game.observe();
		assertEquals(-1, queuedIndex(afterSarah, Stop.D2_RELDO));
		assertEquals(-1, queuedIndex(afterSarah, Stop.D2_SARAH));
		assertTrue(queuedIndex(afterSarah, Stop.D2_AVA) >= 0);
		game.makeAndActivateLocatorOrb();
		var afterAva = game.observe();
		assertEquals(-1, queuedIndex(afterAva, Stop.D2_AVA));
		assertTrue(queuedIndex(afterAva, Stop.D2_SWAMP) >= 0);
		game.collectTristanKey();
		var afterTristan = game.observe();
		assertEquals(-1, queuedIndex(afterTristan, Stop.D2_SWAMP));
		assertEquals(1, game.quantity(ItemID.DRAGONKIN_KEY_ZEAH));
		assertEquals(1, game.quantity(ItemID.DRAGONKIN_KEY_MORY));
		assertTrue(queuedIndex(afterTristan, Stop.D2_BRUNDT) >= 0);
		assertTrue(queuedIndex(afterTristan, Stop.D2_JUNGLE) >= 0);
		assertTrue(queuedIndex(afterTristan, Stop.D2_FORGE) > queuedIndex(afterTristan, Stop.D2_JUNGLE));
		assertEquals(new TripPresentation.QuestPointProgress(200, CAPE_POINTS), afterTristan.getQuestPoints());
		game.prepareVorkathAndTakeBoat();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_VORKATH));
		game.defeatVorkathAndRestock();
		var ungaelReturn = game.observe();
		assertEquals(-1, queuedIndex(ungaelReturn, Stop.D2_VORKATH));
		assertTrue(queuedIndex(ungaelReturn, Stop.D2_UNGAEL_KEY) >= 0);
		game.reenterUngaelAndSearchChest();
		game.collectKharaziKey();
		var afterFourPieces = game.observe();
		assertEquals(-1, queuedIndex(afterFourPieces, Stop.D2_JUNGLE));
		assertTrue(queuedIndex(afterFourPieces, Stop.D2_OTTO) >= 0);
		game.learnPyreShipsAndForgeKey();
		var afterForge = game.observe();
		assertEquals(-1, queuedIndex(afterForge, Stop.D2_FORGE));
		assertTrue(queuedIndex(afterForge, Stop.D2_VAULT) >= 0);
		game.openVaultAndMeetDallas();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_VAULT));
		game.speakToBobAndRecruitCouncil();
		assertTrue(queuedIndex(game.observe(), Stop.D2_COUNCIL) >= 0);
		game.finishCouncilAndBoardFleet();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_REPAIR));
		game.repairShipAndReachFlagship();
		assertEquals(0, queuedIndex(game.observe(), Stop.D2_WAVES));
		game.clearWavesAndDefeatGalvek();
		assertTrue(queuedIndex(game.observe(), Stop.D2_FINISH) >= 0);
		game.finishDragonSlayerTwo();
		var afterHandIn = game.observe();
		assertFalse(currentIs(afterHandIn, DRAGON_SLAYER_II));
		assertEquals(-1, queuedIndex(afterHandIn, Stop.D2_FINISH));
		assertEquals(new TripPresentation.QuestPointProgress(200, CAPE_POINTS), afterHandIn.getQuestPoints());
		game.observePointReward();
		var afterDragon = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(205, CAPE_POINTS), afterDragon.getQuestPoints());
		assertTrue(queuedIndex(afterDragon, Stop.ABYSS_CONTACT) >= 0);
		assertTrue(queuedIndex(afterDragon, Stop.TEMPLE_START) > queuedIndex(afterDragon, Stop.ABYSS_RETURN));

		game.obtainScryingOrb();
		game.takeFirstTwoReadings();
		var twoReadings = game.observe();
		assertEquals(-1, queuedIndex(twoReadings, Stop.ABYSS_AUBURY));
		assertTrue(queuedIndex(twoReadings, account.isIronman() ? Stop.ABYSS_SEDRIDOR : Stop.ABYSS_CROMPERTY) >= 0);
		game.takeFinalReadingAndHandInOrb();
		var abyssDone = game.observe();
		assertEquals(-1, queuedIndex(abyssDone, Stop.ABYSS_RETURN));
		assertTrue(queuedIndex(abyssDone, Stop.TEMPLE_START) >= 0);
		assertEquals(STARTING_RUNECRAFT_XP + 1_000, game.client.observedXp(Skill.RUNECRAFT));

		game.prepareForTempleAbyss();
		var beforeTeleport = game.observe();
		assertEquals(-1, queuedIndex(beforeTeleport, Stop.TEMPLE_TEA));
		assertTrue(queuedIndex(beforeTeleport, Stop.TEMPLE_ABYSS) >= 0);
		game.enterTempleAbyssAndFindIncantation();
		assertEquals(0, queuedIndex(game.observe(), Stop.TEMPLE_RETURN));
		game.returnToPerstenAndReachTemple();
		assertEquals(0, queuedIndex(game.observe(), Stop.TEMPLE_TUTORIAL));
		game.completeRiftTutorial();
		assertTrue(queuedIndex(game.observe(), Stop.TEMPLE_FINISH) >= 0);
		assertTrue(game.client.observedXp(Skill.RUNECRAFT) < RUNECRAFT_60);
		game.finishTemple();
		assertEquals(-1, queuedIndex(game.observe(), Stop.TEMPLE_FINISH));
		assertEquals(STARTING_RUNECRAFT_XP + 10_210, game.client.observedXp(Skill.RUNECRAFT));
		assertEquals(60, game.client.client.getRealSkillLevel(Skill.RUNECRAFT));

		game.startGardenAndReadFirstTablet();
		assertTrue(queuedIndex(game.observe(), Stop.GD_MOLCH_BOAT) >= 0);
		game.translateMolchTablet();
		var molch = game.observe();
		assertEquals(-1, queuedIndex(molch, Stop.GD_VINES_CUT));
		assertTrue(queuedIndex(molch, Stop.GD_MOLCH_OUT) >= 0);
		game.translateShrineAndMorraTablets();
		assertTrue(queuedIndex(game.observe(), Stop.GD_FINISH) >= 0);
		game.finishGarden();
		var gardenDone = game.observe();
		assertEquals(-1, queuedIndex(gardenDone, Stop.GD_FINISH));
		assertEquals(new TripPresentation.QuestPointProgress(207, CAPE_POINTS), gardenDone.getQuestPoints());

		game.startTouristTrapAndEnterMine();
		assertTrue(queuedIndex(game.observe(), Stop.TOUR_SHABIM) >= 0);
		game.retrieveTechnicalPlans();
		assertTrue(queuedIndex(game.observe(), Stop.TOUR_SMITH) >= 0);
		game.makePrototypeAndOpenDeepMine();
		assertTrue(queuedIndex(game.observe(), Stop.TOUR_BARREL) >= 0);
		game.sendAnaAcrossTheMine();
		var anaSent = game.observe();
		assertEquals(-1, queuedIndex(anaSent, Stop.TOUR_SEND_CART));
		assertTrue(queuedIndex(anaSent, Stop.TOUR_FETCH_BARREL) >= 0);
		game.raiseBarrelAndEscape();
		var bothChoices = game.observe();
		assertTrue(queuedIndex(bothChoices, Stop.TOUR_FINISH) >= 0);
		assertTouristThievingAdvice(bothChoices);
		assertEquals(THIEVING_70 - 8_000, game.client.observedXp(Skill.THIEVING));
		game.claimFirstTouristReward();
		var firstChoice = game.observe();
		assertTrue(queuedIndex(firstChoice, Stop.TOUR_FINISH) >= 0);
		assertEquals(207, firstChoice.getQuestPoints().getObserved());
		assertEquals(THIEVING_70 - 3_350, game.client.observedXp(Skill.THIEVING));
		assertTouristThievingAdvice(firstChoice);
		game.finishTouristTrap();
		var touristDone = game.observe();
		assertEquals(-1, queuedIndex(touristDone, Stop.TOUR_FINISH));
		assertEquals(new TripPresentation.QuestPointProgress(209, CAPE_POINTS), touristDone.getQuestPoints());
		assertEquals(THIEVING_70 + 1_300, game.client.observedXp(Skill.THIEVING));

		game.bankStock.putAll(Map.of(ItemID.YEW_SHORTBOW, 1, ItemID.KNIFE, 1, ItemID.LIMPWURT_ROOT, 22));
		game.startIkovAndRecoverBoots();
		assertEquals(-1, queuedIndex(game.observe(), Stop.IKOV_BOOTS));
		game.crossBridgeAndCollectIceArrows();
		assertEquals(-1, queuedIndex(game.observe(), Stop.IKOV_ARROWS));
		game.disarmLeverAndDefeatFireWarrior();
		assertTrue(queuedIndex(game.observe(), Stop.IKOV_WINELDA) >= 0);
		game.payWineldaAndChooseGuardians();
		assertTrue(queuedIndex(game.observe(), Stop.IKOV_FINISH) >= 0);
		game.defeatLucien();
		var ikovDone = game.observe();
		assertEquals(-1, queuedIndex(ikovDone, Stop.IKOV_FINISH));
		assertTrue(queuedIndex(ikovDone, Stop.DT1_START) >= 0);
		assertEquals(new TripPresentation.QuestPointProgress(210, CAPE_POINTS), ikovDone.getQuestPoints());
		assertEquals(Experience.getXpForLevel(85) + 10_500, game.client.observedXp(Skill.RANGED));
		assertEquals(Experience.getXpForLevel(85) + 8_000, game.client.observedXp(Skill.FLETCHING));

		int magicBeforeDesertTreasure = game.client.observedXp(Skill.MAGIC);
		game.startDesertTreasure();
		assertEquals(-1, queuedIndex(game.observe(), Stop.DT1_START));
		if (account.isIronman())
		{
			game.loseEtchings();
			var etchingsRecovery = game.observe();
			assertTrue(queuedIndex(etchingsRecovery, Stop.DT1_ETCHINGS) >= 0);
			assertTrue(queuedIndex(etchingsRecovery, Stop.DT1_ETCHINGS) < queuedIndex(etchingsRecovery, Stop.DT1_EXPERT));
			game.recoverEtchings();
		}
		game.giveTerryEtchings();
		assertEquals(0, game.packFor(Stop.DT1_EXPERT).deposit);
		game.returnToTerryWithFullBackpack();
		assertEquals(1, game.packFor(Stop.DT1_EXPERT).deposit);
		game.collectTranslation();
		assertEquals(-1, queuedIndex(game.observe(), Stop.DT1_EXPERT));
		game.agreeToHelpAndAskAboutDiamonds();
		assertTrue(queuedIndex(game.observe(), Stop.DT1_EBLIS) >= 0);
		game.giveEblisFirstMaterials();
		var partial = game.observe();
		assertTrue(queuedIndex(partial, Stop.DT1_MATERIALS) >= 0);
		game.giveEblisRemainingMaterials();
		var mirrors = game.observe();
		assertEquals(-1, queuedIndex(mirrors, Stop.DT1_MATERIALS));
		assertTrue(queuedIndex(mirrors, Stop.DT1_MIRRORS) >= 0);
		game.askEblisAboutMirrorLocations();
		var diamondHunt = game.observe();
		assertEquals(-1, queuedIndex(diamondHunt, Stop.DT1_MIRRORS));
		assertTrue(queuedIndex(diamondHunt, Stop.DT1_SHADOW_CROSS) >= 0);
		assertTrue(queuedIndex(diamondHunt, Stop.DT1_SMOKE_ENTRY) >= 0);
		assertEquals(new TripPresentation.QuestPointProgress(210, CAPE_POINTS), diamondHunt.getQuestPoints());
		assertEquals(magicBeforeDesertTreasure, game.client.observedXp(Skill.MAGIC));

		game.prepareSmokeDungeon();
		game.collectWarmKey();
		game.defeatFareed();
		var smokeDone = game.observe();
		assertEquals(1, game.quantity(ItemID.FD_DIAMOND_FIRE));
		assertEquals(-1, queuedIndex(smokeDone, Stop.DT1_SMOKE_FIGHT));

		game.prepareShadowChest();
		game.recoverAndExchangeCross();
		game.defeatDamis();
		assertEquals(1, game.quantity(ItemID.FD_DARK_DIAMOND));
		var twoDiamonds = game.bankSmokeAndShadow();
		assertEquals(-1, queuedIndex(twoDiamonds, Stop.DT1_SMOKE_FIGHT));
		assertEquals(-1, queuedIndex(twoDiamonds, Stop.DT1_SHADOW_FIGHT));
		assertTrue(queuedIndex(twoDiamonds, Stop.DT1_BLOOD_MALAK) >= 0);
		assertTrue(queuedIndex(twoDiamonds, Stop.DT1_ICE_BOOTS) >= 0);
		assertEquals(new TripPresentation.QuestPointProgress(210, CAPE_POINTS), twoDiamonds.getQuestPoints());

		game.blessDessousPot();
		game.prepareDessousOffering();
		game.defeatDessous();
		var threeDiamonds = game.observe();
		assertEquals(1, game.quantity(ItemID.FD_BLOOD_DIAMOND));
		assertEquals(-1, queuedIndex(threeDiamonds, Stop.DT1_BLOOD_FIGHT));
		assertEquals(-1, queuedIndex(threeDiamonds, Stop.DT1_BLOOD_CLAIM));
		assertTrue(queuedIndex(threeDiamonds, Stop.DT1_ICE_BOOTS) >= 0);
		assertEquals(new TripPresentation.QuestPointProgress(210, CAPE_POINTS), threeDiamonds.getQuestPoints());

		game.prepareIcePath();
		game.freeTheTrollParents();
		game.placeAncientDiamonds();
		game.reachAzzanadra();
		int magicBeforeAzzanadra = game.client.observedXp(Skill.MAGIC);
		assertEquals(new TripPresentation.QuestPointProgress(210, CAPE_POINTS), game.observe().getQuestPoints());
		game.claimDesertTreasureReward();
		var desertTreasureDone = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(213, CAPE_POINTS), desertTreasureDone.getQuestPoints());
		assertEquals(magicBeforeAzzanadra + 20_006, game.client.observedXp(Skill.MAGIC));
		assertEquals(1, game.client.client.getVarbitValue(VarbitID.SPELLBOOK));
		assertTrue(desertTreasureDone.getRoute().stream().noneMatch(row -> row.getQuest() == DESERT_TREASURE));

		game.prepareToSeeValdez();
		game.collectGhostlyRobes();
		game.startGeneralsShadow();
		game.visitKhazardsScouts();
		int slayerBeforeBouncer = game.client.observedXp(Skill.SLAYER);
		game.defeatBouncersGhost();
		var shadowDone = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(213, CAPE_POINTS), shadowDone.getQuestPoints());
		assertEquals(slayerBeforeBouncer + 2_000, game.client.observedXp(Skill.SLAYER));
		assertEquals(1, game.quantity(ItemID.SHADOW_MAJ_SHADOW_SWORD));
		assertTrue(shadowDone.getRoute().stream().noneMatch(row -> row.getQuest() == THE_GENERALS_SHADOW));

		game.finishBarcrawl();
		var outpost = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(213, CAPE_POINTS), outpost.getQuestPoints());
		assertTrue(outpost.getRoute().stream().noneMatch(row -> row.getQuest() == ALFRED_GRIMHANDS_BARCRAWL));
		assertTrue(queuedIndex(outpost, Stop.HFD_START) >= 0);

		game.repairLighthouse();
		game.openLighthouseWall();
		game.defeatLighthouseDagannoth();
		game.defeatDagannothMother();
		var beforeLighthouseReward = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(213, CAPE_POINTS), beforeLighthouseReward.getQuestPoints());
		var skills = List.of(Skill.MAGIC, Skill.STRENGTH, Skill.RANGED);
		var before = skills.stream().map(game.client::observedXp).collect(Collectors.toList());
		game.observeLighthouseRewards();
		var afterLighthouseReward = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(215, CAPE_POINTS), afterLighthouseReward.getQuestPoints());
		for (int index = 0; index < skills.size(); index++)
			assertEquals(before.get(index) + 4_662, game.client.observedXp(skills.get(index)));
		assertEquals(-1, queuedIndex(afterLighthouseReward, Stop.HFD_MOTHER));
		assertEquals(0, queuedIndex(afterLighthouseReward, Stop.HFD_BOOK));
		game.claimDamagedBook();
		assertEquals(-1, queuedIndex(game.observe(), Stop.HFD_BOOK));
		assertEquals(1, game.quantity(ItemID.UNFINISHED_SARADOMINBOOK));
		game.replayBarrows();
		game.replayDoricsErrand();
		game.replayRecruitmentDrive();
		assertEquals(new TripPresentation.QuestPointProgress(217, CAPE_POINTS), game.observe().getQuestPoints());
		var falador = new RegionalRoute(game.client.client, game.snapshots(), game.client.position);
		var plan = falador.extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
		assertEquals(Set.of(Stop.TRIBE_FINISH), plan.requires.get(Stop.WANTED_START));
		game.replayTheLostTribe();
		var treatyComplete = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(218, CAPE_POINTS), treatyComplete.getQuestPoints());
		assertTrue(queuedIndex(treatyComplete, Stop.WANTED_START) >= 0);
		int slayerBeforeWanted = game.client.observedXp(Skill.SLAYER);
		game.replayWanted();
		var wantedComplete = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(219, CAPE_POINTS), wantedComplete.getQuestPoints());
		assertEquals(slayerBeforeWanted + 5_000, game.client.observedXp(Skill.SLAYER));
		assertTrue(queuedIndex(wantedComplete, Stop.DEV_START) >= 0);
		int runecraftBeforeDevious = game.client.observedXp(Skill.RUNECRAFT);
		game.replayDeviousMinds();
		assertEquals(new TripPresentation.QuestPointProgress(220, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(runecraftBeforeDevious + 5_000, game.client.observedXp(Skill.RUNECRAFT));
		int thievingBeforeHazeel = game.client.observedXp(Skill.THIEVING);
		game.replayHazeelCult();
		assertEquals(new TripPresentation.QuestPointProgress(221, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(thievingBeforeHazeel + 1_500, game.client.observedXp(Skill.THIEVING));
		int thievingBeforeFeud = game.client.observedXp(Skill.THIEVING);
		game.replayTheFeud();
		assertEquals(new TripPresentation.QuestPointProgress(222, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(thievingBeforeFeud + 15_000, game.client.observedXp(Skill.THIEVING));
		int farmingBeforeMyArm = game.client.observedXp(Skill.FARMING);
		game.replayMyArmsBigAdventure();
		assertEquals(new TripPresentation.QuestPointProgress(223, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(farmingBeforeMyArm + 5_000, game.client.observedXp(Skill.FARMING));
		int agilityBeforeColdWar = game.client.observedXp(Skill.AGILITY);
		game.replayColdWar();
		var afterColdWar = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(224, CAPE_POINTS), afterColdWar.getQuestPoints());
		assertEquals(agilityBeforeColdWar + 5_000, game.client.observedXp(Skill.AGILITY));
		assertTrue(queuedIndex(afterColdWar, Stop.WEISS_START) >= 0);
		int miningBeforeWeiss = game.client.observedXp(Skill.MINING);
		game.replayMakingFriendsWithMyArm();
		var afterWeiss = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(226, CAPE_POINTS), afterWeiss.getQuestPoints());
		assertEquals(miningBeforeWeiss + 50_000, game.client.observedXp(Skill.MINING));
		assertTrue(queuedIndex(afterWeiss, Stop.NORTH_START) >= 0);
		int thievingBeforeSecrets = game.client.observedXp(Skill.THIEVING);
		game.replaySecretsOfTheNorth();
		assertEquals(new TripPresentation.QuestPointProgress(228, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(thievingBeforeSecrets + 50_000, game.client.observedXp(Skill.THIEVING));
		game.researchDesertTreasureTwo();
		var research = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(228, CAPE_POINTS), research.getQuestPoints());
		for (Stop expedition : List.of(Stop.DT2_V_ELISSA, Stop.DT2_L_TEMPLE, Stop.DT2_D_WEISS, Stop.DT2_W_CAMDOZAAL))
			assertTrue(queuedIndex(research, expedition) >= 0);
		game.replayVardorvisExpedition();
		var afterVardorvis = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(228, CAPE_POINTS), afterVardorvis.getQuestPoints());
		assertEquals(-1, queuedIndex(afterVardorvis, Stop.DT2_V_RETURN));
		assertTrue(queuedIndex(afterVardorvis, Stop.DT2_L_TEMPLE) >= 0);
		game.replayLeviathanExpedition();
		var afterLeviathan = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(228, CAPE_POINTS), afterLeviathan.getQuestPoints());
		assertEquals(-1, queuedIndex(afterLeviathan, Stop.DT2_L_RETURN));
		assertTrue(queuedIndex(afterLeviathan, Stop.DT2_D_WEISS) >= 0);
		game.replayDukeExpedition();
		var afterDuke = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(228, CAPE_POINTS), afterDuke.getQuestPoints());
		assertEquals(-1, queuedIndex(afterDuke, Stop.DT2_D_RETURN));
		assertTrue(queuedIndex(afterDuke, Stop.DT2_W_CAMDOZAAL) >= 0);
		game.replayWhispererExpedition();
		assertTrue(queuedIndex(game.observe(), Stop.DT2_AMBUSH) >= 0);
		game.finishDesertTreasureTwo();
		var desertComplete = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(233, CAPE_POINTS), desertComplete.getQuestPoints());
		assertTrue(queuedIndex(desertComplete, Stop.DT2_LAMPS) >= 0);
		int attackBeforeLamp = game.client.observedXp(Skill.ATTACK);
		game.observeDesertTwoLampSpent(Skill.ATTACK);
		assertEquals(attackBeforeLamp + 100_000, game.client.observedXp(Skill.ATTACK));
		assertEquals(2, game.quantity(ItemID.DT2_REWARD_LAMP));
		assertTrue(queuedIndex(game.observe(), Stop.DT2_LAMPS) >= 0);
		int craftingBeforeTears = game.client.observedXp(Skill.CRAFTING);
		game.replayTearsOfGuthix();
		assertEquals(new TripPresentation.QuestPointProgress(234, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(craftingBeforeTears + 1_000, game.client.observedXp(Skill.CRAFTING));
		int craftingBeforeSand = game.client.observedXp(Skill.CRAFTING);
		game.replayTheHandInTheSand();
		assertEquals(new TripPresentation.QuestPointProgress(235, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(craftingBeforeSand + 9_000, game.client.observedXp(Skill.CRAFTING));
		int runecraftBeforeRat = game.client.observedXp(Skill.RUNECRAFT);
		int defenceBeforeRat = game.client.observedXp(Skill.DEFENCE);
		game.replayWhatLiesBelow(MUSEUM_BANK, ItemID.RUNE_SWORD, ItemID.SHARK);
		assertEquals(new TripPresentation.QuestPointProgress(236, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(runecraftBeforeRat + 8_000, game.client.observedXp(Skill.RUNECRAFT));
		assertEquals(defenceBeforeRat + 2_000, game.client.observedXp(Skill.DEFENCE));
		int smithingBeforeDefender = game.client.observedXp(Skill.SMITHING);
		int hunterBeforeDefender = game.client.observedXp(Skill.HUNTER);
		game.replayDefenderOfVarrock(ItemID.RUNE_SWORD, ItemID.SHARK);
		assertEquals(new TripPresentation.QuestPointProgress(238, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(smithingBeforeDefender + 15_000, game.client.observedXp(Skill.SMITHING));
		assertEquals(hunterBeforeDefender + 15_000, game.client.observedXp(Skill.HUNTER));
		game.reportMovariosResearch();
		game.recruitTheGuardians();
		game.rescueSilif();
		assertEquals(new TripPresentation.QuestPointProgress(238, CAPE_POINTS), game.observe().getQuestPoints());
		game.resolveSurokAndReachChapel();
		int hunterBeforeGuthix = game.client.observedXp(Skill.HUNTER);
		int farmingBeforeGuthix = game.client.observedXp(Skill.FARMING);
		int herbloreBeforeGuthix = game.client.observedXp(Skill.HERBLORE);
		int thievingBeforeGuthix = game.client.observedXp(Skill.THIEVING);
		game.finishWhileGuthixSleeps();
		assertEquals(new TripPresentation.QuestPointProgress(243, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(hunterBeforeGuthix + 50_000, game.client.observedXp(Skill.HUNTER));
		assertEquals(farmingBeforeGuthix + 75_000, game.client.observedXp(Skill.FARMING));
		assertEquals(herbloreBeforeGuthix + 75_000, game.client.observedXp(Skill.HERBLORE));
		assertEquals(thievingBeforeGuthix + 80_000, game.client.observedXp(Skill.THIEVING));
		game.preserveArravsHeartJar();
		game.recoverZemouregalsPlans();
		assertEquals(new TripPresentation.QuestPointProgress(243, CAPE_POINTS), game.observe().getQuestPoints());
		int miningBeforeArrav = game.client.observedXp(Skill.MINING);
		int thievingBeforeArrav = game.client.observedXp(Skill.THIEVING);
		int agilityBeforeArrav = game.client.observedXp(Skill.AGILITY);
		game.finishTheCurseOfArrav();
		assertEquals(new TripPresentation.QuestPointProgress(245, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(miningBeforeArrav + 40_000, game.client.observedXp(Skill.MINING));
		assertEquals(thievingBeforeArrav + 40_000, game.client.observedXp(Skill.THIEVING));
		assertEquals(agilityBeforeArrav + 40_000, game.client.observedXp(Skill.AGILITY));
		int thievingBeforeContact = game.client.observedXp(Skill.THIEVING);
		game.replayContact(false);
		assertEquals(new TripPresentation.QuestPointProgress(246, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(thievingBeforeContact + 7_000, game.client.observedXp(Skill.THIEVING));
		game.spendContactWishes();
		game.openTheUllekTomb();
		assertEquals(new TripPresentation.QuestPointProgress(246, CAPE_POINTS), game.observe().getQuestPoints());
		int agilityBeforeCure = game.client.observedXp(Skill.AGILITY);
		game.meetTheHighPriestOfScabaras();
		game.finishBeneathCursedSands();
		assertEquals(new TripPresentation.QuestPointProgress(248, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(agilityBeforeCure + 50_000, game.client.observedXp(Skill.AGILITY));
		int strengthBeforeElves = game.client.observedXp(Skill.STRENGTH);
		game.consecrateGlarialsRestingPlace();
		assertEquals(new TripPresentation.QuestPointProgress(249, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(strengthBeforeElves + 10_000, game.client.observedXp(Skill.STRENGTH));
		game.enterTheMournerHeadquarters();
		assertEquals(new TripPresentation.QuestPointProgress(249, CAPE_POINTS), game.observe().getQuestPoints());
		game.dyeTheMournerSheep();
		int thievingBeforeMourners = game.client.observedXp(Skill.THIEVING);
		int hitpointsBeforeMourners = game.client.observedXp(Skill.HITPOINTS);
		game.reportTheMournerPlot();
		assertEquals(new TripPresentation.QuestPointProgress(251, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(thievingBeforeMourners + 40_000, game.client.observedXp(Skill.THIEVING));
		assertEquals(hitpointsBeforeMourners + 25_000, game.client.observedXp(Skill.HITPOINTS));
		game.openTheTempleOfLight();
		assertEquals(new TripPresentation.QuestPointProgress(251, CAPE_POINTS), game.observe().getQuestPoints());
		int agilityBeforeTemple = game.client.observedXp(Skill.AGILITY);
		game.openTheDeathAltar();
		game.sealTheTempleOfLight();
		assertEquals(new TripPresentation.QuestPointProgress(253, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(agilityBeforeTemple + 60_000, game.client.observedXp(Skill.AGILITY));
		game.freeElenaFromTheCastle();
		game.recruitArdougneSupport();
		game.followTheArdougneUprising();
		assertEquals(new TripPresentation.QuestPointProgress(253, CAPE_POINTS), game.observe().getQuestPoints());
		game.claimTheTowerRewardForTheOfferings();
		game.solveBaxtoriansPillars();
		game.plantCadantineAndFindAmlodd();
		game.repairTrahaearnsExoskeleton();
		game.prepareTheInversionPotion();
		game.enterTheGrandLibrary();
		game.openTheIthellAndCadarnSeals();
		game.openTheCrwysSeal();
		game.openTheAmloddSeal();
		game.openTheMeilyrSeal();
		game.openTheHefinSeal();
		game.openTheTrahaearnSeal();
		game.openTheIorwerthSeal();
		game.findTheEldersAndRecoverTheOrb();
		game.followYsgawynAndDefendLletya();
		game.reuniteIthellAndMeilyr();
		game.spyOnMawnis();
		game.repairTheNeitiznotBridges();
		game.defendTheDwarvenCamp();
		game.defeatSerenAndEnterPrifddinas();
		assertEquals(new TripPresentation.QuestPointProgress(258, CAPE_POINTS), game.observe().getQuestPoints());
		game.collectTheJatizsoTaxes();
		game.deliverTheFremennikDecree();
		game.prepareTheNeitiznotArmour();
		game.defeatTheIceTrollKing();
		assertEquals(new TripPresentation.QuestPointProgress(259, CAPE_POINTS), game.observe().getQuestPoints());
		game.investigateTheRellekkaSandpit();
		game.collectExilesLunarMaterials();
		game.restoreVsShield();
		game.defendRellekkaAndDefeatTheJormungand();
		assertEquals(new TripPresentation.QuestPointProgress(261, CAPE_POINTS), game.observe().getQuestPoints());
		game.recoverSvensParchment();
		assertEquals(new TripPresentation.QuestPointProgress(262, CAPE_POINTS), game.observe().getQuestPoints());
		game.completePandemoniumCourierTrip();
		assertEquals(new TripPresentation.QuestPointProgress(263, CAPE_POINTS), game.observe().getQuestPoints());
		game.replaceTheKnightsSwordForPryingTimes();
		game.completePryingTimesTrial();
		assertEquals(new TripPresentation.QuestPointProgress(265, CAPE_POINTS), game.observe().getQuestPoints());
		game.completeCurrentAffairsAudit();
		assertEquals(new TripPresentation.QuestPointProgress(266, CAPE_POINTS), game.observe().getQuestPoints());
		game.completeCrabQuestOnDognose();
		assertEquals(new TripPresentation.QuestPointProgress(267, CAPE_POINTS), game.observe().getQuestPoints());
		game.restoreTheGreatConch();
		assertEquals(new TripPresentation.QuestPointProgress(268, CAPE_POINTS), game.observe().getQuestPoints());
		game.investigateTheRedReef();
		assertEquals(new TripPresentation.QuestPointProgress(270, CAPE_POINTS), game.observe().getQuestPoints());
		game.resolveTheDisappearancesOnWyrmscraig();
		assertEquals(new TripPresentation.QuestPointProgress(272, CAPE_POINTS), game.observe().getQuestPoints());
		game.completeTheGraveyardExpedition();
		assertEquals(new TripPresentation.QuestPointProgress(275, CAPE_POINTS), game.observe().getQuestPoints());
		game.useGraveyardLampsForKingArthur();
		game.freeKingArthur();
		assertEquals(new TripPresentation.QuestPointProgress(276, CAPE_POINTS), game.observe().getQuestPoints());
		game.solveTheJiggigInvestigation();
		assertEquals(new TripPresentation.QuestPointProgress(277, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishBraindeathsBrew();
		assertEquals(new TripPresentation.QuestPointProgress(279, CAPE_POINTS), game.observe().getQuestPoints());
		game.sailWithBillTeach();
		assertEquals(new TripPresentation.QuestPointProgress(281, CAPE_POINTS), game.observe().getQuestPoints());
		game.collectBillsPay();
		game.completeTheCookAndOpenTheBanquet();
		assertEquals(new TripPresentation.QuestPointProgress(283, CAPE_POINTS), game.observe().getQuestPoints());
		game.sourcePiratePeteSupplies();
		game.freePiratePete(ItemID.RUNE_SWORD);
		assertEquals(new TripPresentation.QuestPointProgress(284, CAPE_POINTS), game.observe().getQuestPoints());
		game.assertMidCheckpoint(Stop.BRA_PASSAGE);
		game.prepareHarmonySupplies();
		game.reachHarmonyAndBlessTheWindmill();
		game.shipFenkenstrainToHarmony();
		game.saveTheMonksAndDefeatBarrelchest(true);
		assertEquals(new TripPresentation.QuestPointProgress(286, CAPE_POINTS), game.observe().getQuestPoints());
		game.freeTheLumbridgeGuide();
		assertEquals(new TripPresentation.QuestPointProgress(287, CAPE_POINTS), game.observe().getQuestPoints());
		game.freeTheGoblinGenerals();
		assertEquals(new TripPresentation.QuestPointProgress(288, CAPE_POINTS), game.observe().getQuestPoints());
		game.winTheFishingContest();
		game.freeTheMountainDwarf();
		assertEquals(new TripPresentation.QuestPointProgress(290, CAPE_POINTS), game.observe().getQuestPoints());
		game.freeSkrach();
		assertEquals(new TripPresentation.QuestPointProgress(291, CAPE_POINTS), game.observe().getQuestPoints());
		game.freeSirAmik();
		assertEquals(new TripPresentation.QuestPointProgress(292, CAPE_POINTS), game.observe().getQuestPoints());
		game.freeAwowogei();
		assertEquals(new TripPresentation.QuestPointProgress(293, CAPE_POINTS), game.observe().getQuestPoints());
		game.restoreTheGolem();
		assertEquals(new TripPresentation.QuestPointProgress(294, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishShadowOfTheStorm();
		assertEquals(new TripPresentation.QuestPointProgress(295, CAPE_POINTS), game.observe().getQuestPoints());
		game.freeEvilDave();
		assertEquals(new TripPresentation.QuestPointProgress(296, CAPE_POINTS), game.observe().getQuestPoints());
		game.startFeastFinaleAfterTheRescues();
		game.defeatTheCulinaromancer();
		assertEquals(new TripPresentation.QuestPointProgress(297, CAPE_POINTS), game.observe().getQuestPoints());
		game.rescueKennithFromTheMidGamePlatform();
		assertEquals(new TripPresentation.QuestPointProgress(298, CAPE_POINTS), game.observe().getQuestPoints());
		game.investigateTheMidGameSlugShrine();
		game.prepareTheMidGameSlugRunes();
		game.closeTheMidGameSlugShrine();
		assertEquals(new TripPresentation.QuestPointProgress(299, CAPE_POINTS), game.observe().getQuestPoints());
		game.escortZanikIntoTheMidGameStoreroom();
		game.stopTheMidGameDrill();
		assertEquals(new TripPresentation.QuestPointProgress(300, CAPE_POINTS), game.observe().getQuestPoints());
		game.openTheDorgeshKaanRailway();
		assertEquals(new TripPresentation.QuestPointProgress(301, CAPE_POINTS), game.observe().getQuestPoints());
		game.prepareYubiuskSupplies();
		int goblinLight = game.reachTheGoblinTemple();
		game.collectTheTempleKeys(goblinLight);
		game.followTheHighPriestsToYubiusk();
		assertEquals(new TripPresentation.QuestPointProgress(303, CAPE_POINTS), game.observe().getQuestPoints());
		game.client.position = Stop.LOTG_MACHINE.destination; // Oldak returns the player to the southern caves.
		game.returnThormacsScorpions();
		assertEquals(new TripPresentation.QuestPointProgress(304, CAPE_POINTS), game.observe().getQuestPoints());
		game.helpTheArdougneMonks();
		assertEquals(new TripPresentation.QuestPointProgress(305, CAPE_POINTS), game.observe().getQuestPoints());
		game.recoverTheRantukiTotem(120);
		assertEquals(new TripPresentation.QuestPointProgress(306, CAPE_POINTS), game.observe().getQuestPoints());
		game.reopenTheKourendHouseInvestigations();
		assertEquals(new TripPresentation.QuestPointProgress(308, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheKourendHouseInvestigations();
		assertEquals(new TripPresentation.QuestPointProgress(310, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheKingdomInvestigation();
		assertEquals(new TripPresentation.QuestPointProgress(312, CAPE_POINTS), game.observe().getQuestPoints());
		game.reopenTheElementalWorkshops(directory);
		assertEquals(new TripPresentation.QuestPointProgress(314, CAPE_POINTS), game.observe().getQuestPoints());
		game.followTheKeldagrimRoute(directory);
		assertEquals(new TripPresentation.QuestPointProgress(319, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheLumbridgeDetour(directory);
		assertEquals(new TripPresentation.QuestPointProgress(321, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheLumbridgeSideQuests(directory);
		assertEquals(new TripPresentation.QuestPointProgress(325, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheMiscellaniaQuests(directory);
		assertEquals(new TripPresentation.QuestPointProgress(327, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheVarrockAndCustodiaQuests(directory);
		assertEquals(new TripPresentation.QuestPointProgress(330, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishSleepingGiants(directory);
		assertEquals(new TripPresentation.QuestPointProgress(331, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishEnlightenedJourney(directory);
		assertEquals(new TripPresentation.QuestPointProgress(332, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishGrimTales(directory);
		assertEquals(new TripPresentation.QuestPointProgress(333, CAPE_POINTS), game.observe().getQuestPoints());
		EarlyCapeReplayTest.verifyCapeLedger(account, "Mid-game", game.client.client, game.journal, game.points);
		game.finishTheRagBoneManPair(directory);
		assertEquals(new TripPresentation.QuestPointProgress(337, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishMonkeyMadnessTwo(directory);
		assertEquals(new TripPresentation.QuestPointProgress(341, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheLandsEndQuests(directory);
		assertEquals(new TripPresentation.QuestPointProgress(343, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishTheNeypotzliExpedition(directory);
		var cape = game.observe();
		assertEquals(new TripPresentation.QuestPointProgress(CAPE_POINTS, CAPE_POINTS), cape.getQuestPoints());
		assertNotNull(cape.getCurrent());
		assertEquals("Quest point cape", cape.getCurrent().title());
		EarlyCapeReplayTest.verifyCapeLedger(account, "Mid-game", game.client.client, game.journal, game.points);
		game.buyTheQuestPointCapeAfterFinalDawn();
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void carriesTheMidGameBankThroughTheArdougneQuests(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		if (!account.isIronman()) game.bankStock.putAll(Map.of(ItemID.JUG_WATER, 1, ItemID.LOGS, 1, ItemID.COINS, 90));
		int points = game.points;
		int woodcutting = game.client.observedXp(Skill.WOODCUTTING);
		int thieving = game.client.observedXp(Skill.THIEVING);
		game.helpTheArdougneMonks();
		assertEquals(woodcutting + 2_000, game.client.observedXp(Skill.WOODCUTTING));
		assertEquals(8, game.quantity(ItemID.LAWRUNE));
		game.recoverTheRantukiTotem(90);
		assertEquals(thieving + 1_775, game.client.observedXp(Skill.THIEVING));
		assertEquals(5, game.quantity(ItemID.SWORDFISH));
		assertEquals(8, game.quantity(ItemID.LAWRUNE));
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void carriesTheMidGameProfileThroughTheKourendInvestigations(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.client.position = DRAYNOR_BANK;
		if (!account.isIronman()) game.bankStock.put(ItemID.STEW, 1);
		int points = game.points;
		int agility = game.client.observedXp(Skill.AGILITY);
		int thieving = game.client.observedXp(Skill.THIEVING);
		game.reopenTheKourendHouseInvestigations();
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(agility + 1_500, game.client.observedXp(Skill.AGILITY));
		assertEquals(thieving + 2_000, game.client.observedXp(Skill.THIEVING));
		assertEquals(6_000, game.quantity(ItemID.COINS));
		// The full itinerary earns Tower earlier. This focused case starts with its minecart unlock.
		game.journal.put(QuestHelperQuest.THE_FORSAKEN_TOWER.getId(), 2);
		game.bankStock.putAll(Map.of(ItemID.SHORTBOW, 1, ItemID.BRONZE_ARROW, 1, ItemID.AIRRUNE, 1,
			ItemID.MINDRUNE, 1, ItemID.ROPE, 1, game.pickaxe, 1));
		if (account.isIronman())
		{
			game.bankStock.remove(ItemID.BRONZE_ARROW);
			game.bankStock.remove(ItemID.MINDRUNE);
		}
		int hunter = game.client.observedXp(Skill.HUNTER);
		int runecraft = game.client.observedXp(Skill.RUNECRAFT);
		int mining = game.client.observedXp(Skill.MINING);
		game.finishTheKourendHouseInvestigations();
		assertEquals(new TripPresentation.QuestPointProgress(points + 4, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(hunter + 1_500, game.client.observedXp(Skill.HUNTER));
		assertEquals(runecraft + 500, game.client.observedXp(Skill.RUNECRAFT));
		assertEquals(mining + 1_500, game.client.observedXp(Skill.MINING));
		assertEquals(account.isIronman() ? 15_996 : 16_000, game.quantity(ItemID.COINS));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void finishesTheKingdomFromTheFiveObservedHouseCompletions(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		for (Stop prerequisite : KingdomRoute.prerequisiteStops()) game.journal.put(prerequisite.quest.getId(), 2);
		game.client.position = Stop.TALE_FINISH.destination;
		game.bankStock.putAll(Map.of(ItemID.BRONZE_AXE, 1, ItemID.AIRRUNE, 3, ItemID.FIRERUNE, 4, ItemID.CHAOSRUNE, 1,
			ItemID.MOLTEN_GLASS, 1, ItemID.LOVAKENGJ_SULPHUR, 1, ItemID.ARCEUUS_ESSENCE_BLOCK_DARK, 1,
			ItemID._4DOSE1DEFENSE, 1, ItemID.SWORDFISH, 8));
		int points = game.points;
		game.finishTheKingdomInvestigation();
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(1, game.quantity(ItemID.BOOK_OF_THE_DEAD));
		assertEquals(1, game.quantity(ItemID.AKD_LAMP));
		assertEquals(1, game.quantity(ItemID.ARCHITECTURAL_ALLIANCE_LAMP));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void completesBothWorkshopsWithObservedMidGameSupplies(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.client.position = Stop.DIV_FINISH.destination;
		game.bankStock.putAll(Map.of(game.pickaxe, 1, ItemID.HAMMER, 1, ItemID.THREAD, 1, ItemID.COINS, 50));
		if (account.isIronman()) game.bankStock.put(ItemID.BRONZE_PICKAXE, 1);
		game.receiveGhostItem(ItemID.AKD_LAMP);
		game.receiveGhostItem(ItemID.ARCHITECTURAL_ALLIANCE_LAMP);
		int smithing = game.client.observedXp(Skill.SMITHING);
		int crafting = game.client.observedXp(Skill.CRAFTING);
		int points = game.points;
		int coins = game.quantity(ItemID.COINS) + game.bankStock.get(ItemID.COINS);
		game.reopenTheElementalWorkshops(directory);
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(smithing + 12_500, game.client.observedXp(Skill.SMITHING));
		assertEquals(crafting + 12_500, game.client.observedXp(Skill.CRAFTING));
		assertEquals(1, game.quantity(ItemID.ELEM_MIND_HELM));
		assertEquals(1, game.bankStock.get(ItemID.ELEMENTAL_SHIELD));
		assertEquals(coins, game.bankStock.get(ItemID.COINS));
		assertEquals(1, game.quantity(ItemID.AKD_LAMP));
		assertEquals(1, game.quantity(ItemID.ARCHITECTURAL_ALLIANCE_LAMP));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void followsTheKeldagrimRouteWithoutRepeatingTheGiantDwarf(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.put(QuestHelperQuest.FISHING_CONTEST.getId(), 2);
		game.points++;
		game.client.position = Stop.EW2_FINISH.destination;
		game.bankStock.putAll(Map.of(game.pickaxe, 1, ItemID.HAMMER, 1, ItemID.TROUT, 5, ItemID.COINS, 425));
		if (!account.isIronman())
		{
			game.bankStock.putAll(Map.of(ItemID.GOLD_BAR, 4, ItemID.BEER, 2, ItemID.BUCKET_WATER, 2,
				ItemID.BARLEY_MALT, 2, ItemID.RAKE, 1, ItemID.DIBBER, 1, ItemID.ALE_YEAST, 1, ItemID.KEBAB, 1));
			game.receiveGhostItem(ItemID.HAMMER);
		}
		int points = game.points;
		int crafting = game.client.observedXp(Skill.CRAFTING);
		int mining = game.client.observedXp(Skill.MINING);
		int farming = game.client.observedXp(Skill.FARMING);
		game.followTheKeldagrimRoute(directory);
		assertEquals(new TripPresentation.QuestPointProgress(points + 5, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(crafting + 750, game.client.observedXp(Skill.CRAFTING));
		assertEquals(mining + 5_000, game.client.observedXp(Skill.MINING));
		assertEquals(farming + 5_000, game.client.observedXp(Skill.FARMING));
		assertEquals(2, game.quantity(ItemID.MATURE_DWARVEN_STOUT));
		assertEquals(1, game.bankStock.get(ItemID.DWARF_GOLDROCK_HELMET));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void returnsFromKeldagrimForSheepShearerAndMisthalinMystery(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.openBankAt(GiantDwarfProgress.BANK);
		game.depositWornEquipment();
		game.client.position = Stop.FORGET_FINISH.destination;
		game.client.bankOpen = false;
		int wool = account.isIronman() ? 0 : 12;
		if (wool > 0) game.bankStock.put(ItemID.BALL_OF_WOOL, wool);
		int crafting = game.client.observedXp(Skill.CRAFTING);
		int points = game.points;
		game.finishTheLumbridgeDetour(directory);
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(crafting + 750 + (20 - wool) * 5 / 2, game.client.observedXp(Skill.CRAFTING));
		assertEquals(1, game.quantity(ItemID.UNCUT_EMERALD));
		assertEquals(1, game.quantity(ItemID.UNCUT_SAPPHIRE));
		assertEquals(1, game.quantity(ItemID.UNCUT_RUBY));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void carriesObservedBankStockFromLumbridgeThroughMiscellaniaAndCustodia(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.client.position = ManorMysteryProgress.BOAT;
		game.client.worn = new Item[]{new Item(ItemID.RUNE_SWORD, 1), new Item(ItemID.CAMULET, 1)};
		game.bankStock.putAll(Map.ofEntries(Map.entry(ItemID.GOLD_RING, 1), Map.entry(ItemID.LOGS, 1),
			Map.entry(ItemID.COINS, 500), Map.entry(ItemID.STEEL_PICKAXE, 1), Map.entry(ItemID.BRONZE_AXE, 1),
			Map.entry(ItemID.HAMMER, 1), Map.entry(ItemID.TROUT, 24), Map.entry(ItemID.SHEARS, 1)));
		if (account.isIronman()) game.bankStock.put(ItemID.CHOCOLATE_CAKE, 1);
		else game.bankStock.putAll(Map.of(ItemID.SHORTBOW, 1, ItemID.FLOWERS_WATERFALL_QUEST_MIXED, 1));
		int points = game.points;
		int prayer = game.client.observedXp(Skill.PRAYER);
		int slayer = game.client.observedXp(Skill.SLAYER);
		int construction = game.client.observedXp(Skill.CONSTRUCTION);

		game.finishTheLumbridgeSideQuests(directory);
		assertEquals(points + 4, game.points);
		assertEquals(prayer + 3_000, game.client.observedXp(Skill.PRAYER));
		game.finishTheMiscellaniaQuests(directory);
		assertEquals(points + 6, game.points);
		assertEquals(slayer + 5_000, game.client.observedXp(Skill.SLAYER));
		game.finishTheVarrockAndCustodiaQuests(directory);
		assertEquals(new TripPresentation.QuestPointProgress(points + 9, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(slayer + 15_000, game.client.observedXp(Skill.SLAYER));
		assertEquals(construction + 3_942, game.client.observedXp(Skill.CONSTRUCTION));
		assertTrue(game.bankStock.getOrDefault(ItemID.NAILS_MITHRIL, 0) >= 50);
		assertTrue(game.bankStock.containsKey(ItemID.CAMULET));
		int smithing = game.client.observedXp(Skill.SMITHING);
		game.finishSleepingGiants(directory);
		assertEquals(points + 10, game.points);
		assertEquals(smithing + 6_000, game.client.observedXp(Skill.SMITHING));
		int firemaking = game.client.observedXp(Skill.FIREMAKING);
		game.finishEnlightenedJourney(directory);
		assertEquals(points + 11, game.points);
		assertEquals(firemaking + 4_000, game.client.observedXp(Skill.FIREMAKING));
		int woodcutting = game.client.observedXp(Skill.WOODCUTTING);
		game.finishGrimTales(directory);
		assertEquals(points + 12, game.points);
		assertTrue(game.client.observedXp(Skill.WOODCUTTING) >= woodcutting + 60_000);
		game.finishTheLandsEndQuests(directory);
		assertEquals(new TripPresentation.QuestPointProgress(points + 14, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(construction + 7_142, game.client.observedXp(Skill.CONSTRUCTION));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void carriesTheKeldagrimPickaxeThroughTheVarlamoreQuestChain(AccountType account, @TempDir Path directory)
		throws Exception
	{
		var game = new Game(account, directory);
		game.client.worn = new Item[0]; // The previous route stowed the combat gear before the manor.
		game.client.position = ManorMysteryProgress.BOAT;
		game.client.bankOpen = false;
		int sword = account.isIronman() ? game.lighthouseSword() : ItemID.RUNE_SWORD;
		game.bankStock.putAll(Map.of(sword, 1, ItemID.RUNE_PICKAXE, 1, ItemID.COINS, 300));
		if (!account.isIronman())
			game.bankStock.putAll(Map.of(ItemID.TROUT, 22, ItemID.AIRRUNE, 20, ItemID.MINDRUNE, 20, ItemID._4DOSEPRAYERRESTORE, 1));
		int slayer = game.client.observedXp(Skill.SLAYER);
		int thieving = game.client.observedXp(Skill.THIEVING);
		int fletching = game.client.observedXp(Skill.FLETCHING);
		int points = game.points;
		game.finishTheNeypotzliExpedition(directory);
		assertEquals(new TripPresentation.QuestPointProgress(points + 14, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(slayer + 48_000, game.client.observedXp(Skill.SLAYER));
		assertEquals(thieving + 72_000, game.client.observedXp(Skill.THIEVING));
		assertEquals(fletching + 250 + 25_000, game.client.observedXp(Skill.FLETCHING));
		assertEquals(1, game.quantity(ItemID.VMQ4_REWARD_LAMP));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void returnsThormacsFullCageUsingObservedOutpostAccess(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.put(ALFRED_GRIMHANDS_BARCRAWL.getId(), 2);
		game.client.xp.put(Skill.AGILITY, Experience.getXpForLevel(account.isIronman() ? 75 : 80));
		game.client.xp.put(Skill.PRAYER, Experience.getXpForLevel(31));
		game.bankStock.put(ItemID.ANTIDRAGONBREATHSHIELD, 1);
		int points = game.points;
		int strength = game.client.observedXp(Skill.STRENGTH);
		game.returnThormacsScorpions();
		assertEquals(new TripPresentation.QuestPointProgress(points + 1, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(strength + 6_625, game.client.observedXp(Skill.STRENGTH));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void rescuesKennithFromTheMidGameProfile(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.client.xp.put(Skill.FIREMAKING, Experience.getXpForLevel(30));
		game.openBankAt(new WorldPoint(2612, 3093, 0));
		assertTrue(game.packFor(Stop.SEA_START).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SWAMPPASTE
			&& entry.getAction() == (account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
			&& entry.getQuantity() == 1));
		if (account.isIronman()) game.bankStock.put(ItemID.COINS, 42);
		else game.bankStock.put(ItemID.SWAMPPASTE, 1);
		int points = game.points;
		int fishing = game.client.observedXp(Skill.FISHING);
		game.rescueKennithFromTheMidGamePlatform();
		assertEquals(new TripPresentation.QuestPointProgress(points + 1, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(fishing + 7_175, game.client.observedXp(Skill.FISHING));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void closesTheSlugShrineAfterSeaSlug(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		// The standalone chapter starts with observed records and stock from the prerequisite quests.
		for (var prerequisite : List.of(QuestHelperQuest.BLACK_KNIGHTS_FORTRESS, QuestHelperQuest.DRUIDIC_RITUAL,
			QuestHelperQuest.GOBLIN_DIPLOMACY, QuestHelperQuest.PRIEST_IN_PERIL, QuestHelperQuest.RECRUITMENT_DRIVE,
			QuestHelperQuest.RUNE_MYSTERIES, QuestHelperQuest.THE_LOST_TRIBE, QuestHelperQuest.ENTER_THE_ABYSS,
			QuestHelperQuest.WANTED))
		{
			if (game.journal.getOrDefault(prerequisite.getId(), 1) == 2) continue;
			game.journal.put(prerequisite.getId(), 2);
			var facts = game.referenceQuests.get(CatalogueCoverageTest.referenceName(prerequisite)).getAsJsonObject("facts");
			if (!facts.get("quest_points").isJsonNull()) game.points += facts.get("quest_points").getAsInt();
		}
		for (var skill : List.of(Skill.FIREMAKING, Skill.CRAFTING, Skill.THIEVING, Skill.SLAYER))
			game.client.xp.merge(skill, Experience.getXpForLevel(30), Math::max);
		game.bankStock.putAll(Map.of(ItemID.SWAMPPASTE, 2, ItemID.WANTED_CRYSTAL_BALL, 1, ItemID.CHISEL, 1,
			ItemID.BLANKRUNE_HIGH, 15, ItemID.BRONZE_PICKAXE, 1, ItemID.LOBSTER, 2));
		int points = game.points;
		game.rescueKennithFromTheMidGamePlatform();
		game.investigateTheMidGameSlugShrine();
		game.prepareTheMidGameSlugRunes();
		game.closeTheMidGameSlugShrine();
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void linksTheDorgeshKaanQuestChainThroughYubiusk(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		for (var quest : List.of(QuestHelperQuest.THE_LOST_TRIBE, QuestHelperQuest.FISHING_CONTEST))
		{
			game.journal.put(quest.getId(), 2);
			game.points++;
		}
		for (var skill : Map.of(Skill.AGILITY, 38, Skill.FISHING, 40, Skill.THIEVING, 45, Skill.HERBLORE, 48,
			Skill.PRAYER, 25, Skill.RANGED, 61).entrySet())
			game.client.xp.merge(skill.getKey(), Experience.getXpForLevel(skill.getValue()), Math::max);
		game.bankStock.putAll(Map.of(ItemID.LIT_CANDLE, 1, ItemID.COINS, 5, ItemID.LOBSTER, account.isIronman() ? 4 : 9));
		game.bankStock.putAll(Map.of(ItemID.BRONZE_PICKAXE, 1, ItemID.ROPE, 1, ItemID.XBOWS_CROSSBOW_RUNITE, 1,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 8));
		if (!account.isIronman())
			for (int piece : DorgeshuunProgress.DISGUISE) game.bankStock.put(piece, 2);
		if (account.isIronman())
		{
			// This snapshot already has access to Oronwen’s shop after the western elf chain.
			for (var quest : List.of(QuestHelperQuest.SHEEP_HERDER, QuestHelperQuest.REGICIDE,
				QuestHelperQuest.ROVING_ELVES, QuestHelperQuest.MOURNINGS_END_PART_I))
			{
				if (game.journal.getOrDefault(quest.getId(), 1) == 2) continue;
				game.journal.put(quest.getId(), 2);
				game.points += game.referenceQuests.get(CatalogueCoverageTest.referenceName(quest))
					.getAsJsonObject("facts").get("quest_points").getAsInt();
			}
		}
		else
		{
			game.bankStock.putAll(Map.of(ItemID.TOADFLAXVIAL, 1, ItemID.FISHING_ROD, 1, ItemID.MORT_SLIMEY_EEL, 1));
			for (var tribe : GoblinTempleProgress.TRIBES)
				if (tribe.stop != Stop.LOTG_WHITE) game.bankStock.put(tribe.mail, 1);
		}
		int points = game.points;
		game.escortZanikIntoTheMidGameStoreroom();
		game.stopTheMidGameDrill();
		assertEquals(new TripPresentation.QuestPointProgress(points + 1, CAPE_POINTS), game.observe().getQuestPoints());
		game.openTheDorgeshKaanRailway();
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
		game.prepareYubiuskSupplies();
		int goblinLight = game.reachTheGoblinTemple();
		game.collectTheTempleKeys(goblinLight);
		game.followTheHighPriestsToYubiusk();
		assertEquals(new TripPresentation.QuestPointProgress(points + 4, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void opensDorgeshKaanAndTheRailwayFromObservedHandIns(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.journal.put(QuestHelperQuest.THE_LOST_TRIBE.getId(), 2);
		game.points++;
		game.client.xp.merge(Skill.THIEVING, Experience.getXpForLevel(23), Math::max);
		game.client.xp.merge(Skill.AGILITY, Experience.getXpForLevel(23), Math::max);
		game.client.xp.merge(Skill.PRAYER, Experience.getXpForLevel(25), Math::max);
		game.client.xp.merge(Skill.RANGED, Experience.getXpForLevel(61), Math::max);
		game.bankStock.putAll(Map.of(ItemID.LIT_CANDLE, 1, ItemID.BRONZE_PICKAXE, 1, ItemID.LOBSTER, 4,
			ItemID.ROPE, 1, ItemID.XBOWS_CROSSBOW_RUNITE, 1, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 8));
		if (!account.isIronman())
			for (int piece : DorgeshuunProgress.DISGUISE) game.bankStock.put(piece, 2);
		int points = game.points;
		game.escortZanikIntoTheMidGameStoreroom();
		game.stopTheMidGameDrill();
		assertEquals(new TripPresentation.QuestPointProgress(points + 1, CAPE_POINTS), game.observe().getQuestPoints());
		game.openTheDorgeshKaanRailway();
		assertEquals(new TripPresentation.QuestPointProgress(points + 2, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void finishesTheFeastAfterRestockingAndUsesTheObservedLamp(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.startAtTheFeastFinale();
		if (account.isIronman())
		{
			game.activeSpellbook = 1;
			game.bankStock.keySet().removeAll(Set.of(ItemID.SHARK, ItemID.CHAOSRUNE, ItemID._4DOSESTATRESTORE));
			game.bankStock.putAll(Map.of(ItemID.HARRALANDER, 1, ItemID.VIAL_WATER, 1));
		}
		int points = game.points;
		game.defeatTheCulinaromancer();
		assertEquals(new TripPresentation.QuestPointProgress(points + 1, CAPE_POINTS), game.observe().getQuestPoints());
		game.useFeastLampToOpenKingsRansom();
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void restoresTheGolemAndBanishesAgrithNaar(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.bankStock.putAll(Map.of(ItemID.COINS, 160, game.pickaxe, 1, ItemID.LOBSTER, 6));
		if (!account.isIronman()) game.bankStock.put(ItemID.SOFTCLAY, 4);
		game.restoreTheGolem();
		assertEquals(new TripPresentation.QuestPointProgress(199, CAPE_POINTS), game.observe().getQuestPoints());
		game.finishShadowOfTheStorm();
		assertEquals(new TripPresentation.QuestPointProgress(200, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesEvilDaveWithObservedJarsAndStewApproval(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		// This chapter fixture starts after the prerequisite desert quests are complete.
		game.journal.put(QuestHelperQuest.THE_GOLEM.getId(), 2);
		game.journal.put(QuestHelperQuest.SHADOW_OF_THE_STORM.getId(), 2);
		game.points += 2;
		game.completeTheCookAndOpenTheBanquet();
		if (account.isIronman()) game.bankStock.put(ItemID.RAW_SHRIMP, 1);
		else game.bankStock.put(ItemID.GROWNCATOBJECT, 1);
		game.bankStock.merge(ItemID.COINS, 280, Integer::sum);
		int before = game.client.observedXp(Skill.COOKING);
		game.freeEvilDave();
		assertEquals(new TripPresentation.QuestPointProgress(203, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(before + 7_000, game.client.observedXp(Skill.COOKING));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesSkrachAfterTheSignalFireAndPersonalRoast(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.completeTheCookAndOpenTheBanquet();
		// The standard snapshot has saved gear. The Ironman must replace the missing kit with their cash reserve.
		if (account.isIronman()) game.bankStock.merge(ItemID.COINS, 1_000, Integer::sum);
		else game.bankStock.putAll(Map.of(ItemID.BRONZE_AXE, 1, ItemID.BRONZE_PICKAXE, 1, ItemID.TINDERBOX, 1,
			ItemID.LOGS, 1, ItemID.RAW_CHOMPY, 1, ItemID.SPIT_IRON, 1, ItemID.BALL_OF_WOOL, 1,
			ItemID.OGRE_BOW, 1, ItemID.OGRE_ARROW, 6));
		game.freeSkrach();
		assertEquals(new TripPresentation.QuestPointProgress(201, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesAwowogeiWithTheObservedDisguisesAndIngredients(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.completeTheCookAndOpenTheBanquet();
		game.bankStock.putAll(Map.of(ItemID.BANANA, 1, ItemID.ROPE, 1, ItemID.KNIFE, 1, ItemID.PESTLE_AND_MORTAR, 1,
			ItemID.TROUT, 18, ItemID.RUNE_SWORD, 1));
		if (account.isIronman())
		{
			game.bankStock.remove(ItemID.ROPE);
			game.bankStock.remove(ItemID.KNIFE);
			game.bankStock.remove(ItemID.PESTLE_AND_MORTAR);
		}
		game.bankStock.put(ItemID.COINS, account.isIronman() ? 500 : 2_003);
		if (!account.isIronman()) game.bankStock.putAll(Map.of(ItemID.MM_AMULET_OF_MONKEY_SPEAK, 1, ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_MONKEY, 1,
			ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_GORILLA, 1, ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_ZOMBIE_MONKEY, 1,
			ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_NINJA_MONKEY, 1));
		game.client.xp.put(Skill.COOKING, Experience.getXpForLevel(70) - (account.isIronman() ? 200 : 0));
		if (account.isIronman()) game.client.xp.put(Skill.AGILITY, Experience.getXpForLevel(48) - 100);
		game.freeAwowogei();
		assertEquals(new TripPresentation.QuestPointProgress(201, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesSirAmikWithTheEvilChickenAndDragonDrops(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.completeTheCookAndOpenTheBanquet();
		// Prepared observations from Lost City, Dragon Slayer I and ordinary supply trips.
		game.bankStock.putAll(Map.of(ItemID.KNIFE, 1, ItemID.ANTIDRAGONBREATHSHIELD, 1,
			ItemID.RAW_CHICKEN, 2, ItemID.BRONZE_AXE, 1, ItemID.MACHETTE, 1, ItemID.SWEETCORN, 1,
			ItemID.PESTLE_AND_MORTAR, 1, ItemID.RUNE_SWORD, 1, ItemID.TROUT, 12));
		game.bankStock.merge(ItemID.COINS, 100, Integer::sum);
		if (!account.isIronman())
		{
			game.bankStock.put(ItemID.DRAMEN_STAFF, 1);
			game.bankStock.put(ItemID.DRAMEN_BRANCH, 1);
			game.bankStock.put(ItemID.ICE_GLOVES, 1);
		}
		game.freeSirAmik();
		assertEquals(new TripPresentation.QuestPointProgress(201, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesTheMountainDwarfAfterWinningTheFishingContest(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.completeTheCookAndOpenTheBanquet();
		game.bankStock.merge(ItemID.COINS, 400, Integer::sum);
		if (account.isIronman()) game.bankStock.put(ItemID.LEATHER_GLOVES, 1);
		else game.bankStock.put(ItemID.ICE_GLOVES, 1);
		game.winTheFishingContest();
		game.freeTheMountainDwarf();
		assertEquals(new TripPresentation.QuestPointProgress(202, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesTheGoblinGeneralsWithTheRemainingIngredients(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.completeTheCookAndOpenTheBanquet();
		game.freeTheLumbridgeGuide();
		// Preserve different observed progress on the two accounts before starting the rescue.
		if (account.isIronman()) game.bankStock.putAll(Map.of(ItemID.BREAD, 1, ItemID.BUCKET_WATER, 1));
		else game.bankStock.put(ItemID.ORANGE_SLICES, 1);
		// Opening provided a small budget. These are ordinary banked coins in this prepared mid-game snapshot.
		game.bankStock.merge(ItemID.COINS, 200, Integer::sum);
		game.freeTheGoblinGenerals();
		assertEquals(new TripPresentation.QuestPointProgress(202, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesTheLumbridgeGuideAfterPackingForAllThreeQuizzes(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.completeTheCookAndOpenTheBanquet();
		game.freeTheLumbridgeGuide();
		assertEquals(new TripPresentation.QuestPointProgress(201, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void opensTheBanquetBeforeFreeingPiratePete(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.completeTheCookAndOpenTheBanquet();
		assertEquals(new TripPresentation.QuestPointProgress(200, CAPE_POINTS), game.observe().getQuestPoints());
		// The standard account sources its diving and recipe supplies. The Ironman already owns a medallion and ingredients.
		game.bankStock.putAll(Map.of(ItemID.NEEDLE, 1, ItemID.PESTLE_AND_MORTAR, 1));
		if (account.isIronman())
		{
			game.bankStock.putAll(Map.of(ItemID.BRONZECRAFTWIRE, 3, ItemID.RAW_COD, 1, ItemID.BREAD, 1,
				ItemID.MEDALLION_OF_THE_DEEP, 1));
		}
		else
		{
			game.bankStock.put(ItemID.BIG_NET, 1);
			game.bankStock.remove(ItemID.RAW_COD);
			game.sourcePiratePeteSupplies();
		}
		game.freePiratePete(ItemID.RUNE_SWORD);
		assertEquals(new TripPresentation.QuestPointProgress(201, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void completesTheGreatBrainRobbery(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		// Prepared arrival with the three completed quests already matched against the observed journal and chapter stage.
		game.journal.put(QuestHelperQuest.CABIN_FEVER.getId(), 2);
		game.journal.put(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN.getId(), 2);
		game.journal.put(QuestHelperQuest.RECIPE_FOR_DISASTER_START.getId(), 0);
		when(game.client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(game.client.client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(110);
		game.client.xp.put(Skill.PRAYER, Experience.getXpForLevel(50));
		game.bankStock.putAll(Map.of(ItemID.HAMMER, 1, ItemID.WOODPLANK, 4, ItemID.NAILS, 20, ItemID.BLESSEDSTAR, 1,
			ItemID.ECTOPHIAL, 1, ItemID.STAFF_OF_AIR, 1, ItemID.CHAOSRUNE, 80, ItemID.SHARK, 10));
		if (account.isIronman())
		{
			game.bankStock.remove(ItemID.BLESSEDSTAR);
			game.bankStock.putAll(Map.of(ItemID.MEDALLION_OF_THE_DEEP, 1, ItemID.COINS, 10_000, ItemID.RUNE_AXE, 1,
				ItemID.SILVER_BAR, 1, ItemID.HOLY_SYMBOL_MOULD, 1, ItemID.BALL_OF_WOOL, 1));
			game.prepareHarmonySupplies();
		}
		else game.bankStock.putAll(Map.of(ItemID.HUNDRED_PIRATE_DIVING_HELMET, 1, ItemID.HUNDRED_PIRATE_DIVING_BACKPACK, 1));
		game.clockmakersBenchUsed = true;
		int before = game.points;
		game.reachHarmonyAndBlessTheWindmill();
		assertEquals(Experience.getXpForLevel(50), game.client.observedXp(Skill.PRAYER));
		if (!account.isIronman()) game.bankStock.putAll(Map.of(ItemID.RING_OF_CHAROS, 1, ItemID.WOODPLANK, 4,
			ItemID.NAILS, 50, ItemID.BRAIN_INV_WOODEN_CAT, 10));
		game.shipFenkenstrainToHarmony();
		assertEquals(new TripPresentation.QuestPointProgress(before, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(Experience.getXpForLevel(50), game.client.observedXp(Skill.PRAYER));
		game.saveTheMonksAndDefeatBarrelchest(true);
		assertEquals(new TripPresentation.QuestPointProgress(before + 2, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void finishesCabinFeverWithObservedShipProgress(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		// This prepared arrival already completed the Jiggig and Braindeath chain.
		game.journal.put(QuestHelperQuest.ZOGRE_FLESH_EATERS.getId(), 2);
		game.journal.put(QuestHelperQuest.RUM_DEAL.getId(), 2);
		game.points += 3;
		game.bankStock.put(account.isIronman() ? ItemID.POTATO_CHEESE : ItemID.SHARK, 8);
		game.client.position = Stop.CFV_START.destination;
		game.sailWithBillTeach();
		assertEquals(new TripPresentation.QuestPointProgress(203, CAPE_POINTS), game.observe().getQuestPoints());
		int coinsOnArrival = game.quantity(ItemID.COINS);
		game.collectBillsPay();
		assertEquals(coinsOnArrival + 10_000, game.quantity(ItemID.COINS));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void completesTheJiggigAndBraindeathChain(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		// This prepared profile has both quest prerequisites, the standard spellbook and observed bank stock.
		game.bankStock.putAll(Map.of(ItemID.COINS, 2_000, ItemID.STAFF_OF_AIR, 1, ItemID.EARTHRUNE, 96,
			ItemID.CHAOSRUNE, 84, ItemID.SHARK, 16, ItemID.RAKE, 1, ItemID.DIBBER, 1, ItemID.BUCKET_EMPTY, 1));
		if (account.isIronman())
		{
			game.client.xp.put(Skill.FISHING, Experience.getXpForLevel(49));
			game.bankStock.put(ItemID.EARTHRUNE, 92);
			game.bankStock.put(ItemID.CHAOSRUNE, 48); // Use the cheaper melee setup after spending these runes in Jiggig.
		}
		game.solveTheJiggigInvestigation();
		game.finishBraindeathsBrew();
		assertEquals(new TripPresentation.QuestPointProgress(201, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void recommendsOnlyTheObservedCombatFoodShortfall(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		game.bankStock.put(ItemID.SHARK, 2);
		game.bankStock.remove(ItemID.POTATO_CHEESE);
		game.receiveGhostItem(ItemID.POTATO_CHEESE);
		game.openBankAt(DRAYNOR_BANK);
		game.client.xp.put(Skill.ATTACK, Experience.getXpForLevel(65));
		game.client.xp.put(Skill.STRENGTH, Experience.getXpForLevel(64));
		assertFalse(game.packFor(Stop.RUM_START).entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.BUY));
		game.client.xp.put(Skill.STRENGTH, Experience.getXpForLevel(65));
		var food = game.packFor(Stop.RUM_START).entries.stream()
			.filter(entry -> entry.getName().equals("combat food")).collect(java.util.stream.Collectors.toList());
		assertEquals(3, food.size());
		assertTrue(food.stream().anyMatch(entry -> entry.getItemId() == ItemID.POTATO_CHEESE
			&& entry.getAction() == TripSupplies.Action.KEEP && entry.getQuantity() == 1));
		assertTrue(food.stream().anyMatch(entry -> entry.getItemId() == ItemID.SHARK
			&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() == 2));
		assertTrue(food.stream().anyMatch(entry -> entry.getItemId() == ItemID.POTATO_CHEESE
			&& entry.getAction() == TripSupplies.Action.BUY && entry.getQuantity() == 4));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void freesKingArthurAfterObservingTheGraveyardLamp(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		// This isolated start carries the two lamps and supplies observed after The Graveyard.
		game.journal.put(QuestHelperQuest.THE_GRAVEYARD.getId(), 2);
		game.points += 3;
		game.client.xp.put(Skill.DEFENCE, Experience.getXpForLevel(65) - 68_000);
		game.bankStock.putAll(Map.of(ItemID.COINS, 9_000, ItemID.BRONZE_MED_HELM, 1, ItemID.IRON_CHAINBODY, 1,
			ItemID.CAMULET, 1, game.pickaxe, 1, ItemID.LOCKPICK, 1));
		for (int lamp = 0; lamp < 2; lamp++) game.receiveGhostItem(ItemID.GRAVEYARD_REWARD_LAMP);
		game.useGraveyardLampsForKingArthur();
		game.freeKingArthur();
		assertEquals(new TripPresentation.QuestPointProgress(202, CAPE_POINTS), game.observe().getQuestPoints());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void completesTrollRomanceFromAnUnstartedMidGameSnapshot(AccountType account, @TempDir Path directory) throws Exception
	{
		var game = new Game(account, directory);
		// Use the mid-game prerequisites and remove only the two points contributed by the quest under test.
		assertEquals(2, game.journal.remove(QuestHelperQuest.TROLL_ROMANCE.getId()));
		game.points -= 2;
		game.bankStock.put(ItemID.COINS, 500);
		game.bankStock.put(ItemID.RUNE_AXE, 1);
		game.bankStock.put(game.pickaxe, 1);
		game.bankStock.put(ItemID.SHARK, 8);
		if (account == AccountType.IRONMAN)
		{
			// This profile lost the boots after Troll Stronghold and needs to buy another pair.
			game.client.worn = new Item[]{new Item(ItemID.RUNE_SWORD, 1)};
		}
		int pointsBeforeRomance = game.points;
		int agilityBeforeRomance = game.client.observedXp(Skill.AGILITY);
		int strengthBeforeRomance = game.client.observedXp(Skill.STRENGTH);
		game.replayTrollRomance();
		assertEquals(new TripPresentation.QuestPointProgress(pointsBeforeRomance + 2, CAPE_POINTS), game.observe().getQuestPoints());
		assertEquals(agilityBeforeRomance + 8_000, game.client.observedXp(Skill.AGILITY));
		assertEquals(strengthBeforeRomance + 4_000, game.client.observedXp(Skill.STRENGTH));
	}

	private static void assertExactMapHandIn(Game game) throws Exception
	{
		game.returnToDallas();
		var route = game.observe();
		assertEquals(0, queuedIndex(route, Stop.D2_MAP_HAND), () -> "Current instruction: " + route.getCurrent());
		var mapEntries = route.getPacking().getPack().entries.stream().filter(entry -> entry.getName().equals("Fossil Island map piece"))
			.map(TripSupplies.Entry::getItemId).collect(Collectors.toSet());
		assertEquals(Set.copyOf(game.carriedMapPieces()), mapEntries);
	}

	private static final class Piece
	{
		final int item;
		final int handedInFlag;

		Piece(int item, int handedInFlag)
		{
			this.item = item;
			this.handedInFlag = handedInFlag;
		}
	}

	private static final class MapSearch
	{
		final Stop stop;
		final WorldPoint position;
		final List<Piece> pieces;

		MapSearch(Stop stop, WorldPoint position, List<Piece> pieces)
		{
			this.stop = stop;
			this.position = position;
			this.pieces = pieces;
		}
	}

	private static boolean currentIs(TripPresentation trip, QuestHelperQuest quest)
	{
		return trip.getCurrent() != null && trip.getCurrent().getQuest() == quest;
	}

	private static void assertTouristThievingAdvice(TripPresentation trip)
	{
		var recommendations = trip.getLampRecommendations().stream()
			.filter(advice -> advice.getReward() == QuestLampPlan.Reward.TOURIST)
			.collect(Collectors.toList());
		assertEquals(1, recommendations.size(), trip.getLampRecommendations()::toString);
		var recommendation = recommendations.get(0);
		assertEquals(Skill.THIEVING, recommendation.getTarget().getSkill());
		// Set XP from quests that are already open covers Thieving, so the choice goes to the lowest skill it accepts.
		assertNull(recommendation.getTarget().getCheckpoint());
	}

	private static int queuedIndex(TripPresentation trip, Stop stop)
	{
		for (int i = 0; i < trip.getRoute().size(); i++)
		{
			var row = trip.getRoute().get(i);
			if ((row.getState() == TripPresentation.RouteState.CURRENT || row.getState() == TripPresentation.RouteState.UPCOMING)
				&& row.getQuest() == stop.quest && row.getTitle().equals(stop.title)) return i;
		}
		return -1;
	}

	private static final class Game
	{
		private final SkillGapReplayTest.Scenario client;
		private final AccountType account;
		private final int pickaxe;
		private int nails;
		private boolean earlyDragon;
		private boolean earlyDesert;
		private int bloodMoonStage;
		private final Map<Integer, Integer> journal = new HashMap<>();
		private final Map<Integer, Integer> inventory = new LinkedHashMap<>();
		private final Map<Integer, Integer> bankStock = new LinkedHashMap<>();
		private final Set<Integer> mapHandedIn = new HashSet<>();
		private final Set<Integer> libraryLights = new HashSet<>();
		private final List<Integer> mapBatches = new ArrayList<>();
		private int points;
		private int pendingPoints;
		private int dreamStage = 26;
		private int dragonStage;
		private int camorraProgress;
		private int tristanProgress;
		private int ungaelProgress;
		private int kharaziProgress;
		private int abyssProgress;
		private int templeProgress;
		private int gardenProgress;
		private int touristProgress;
		private int ikovProgress;
		private int ikovWeapon;
		private int ikovWeaponQuantity;
		private int ikovArrowQuantity;
		private int desertTreasureStage;
		private int shadowDiamondStage;
		private int bloodDiamondStage;
		private int iceDiamondStage;
		private int iceTrollsKilled;
		private int activeSpellbook;
		private int ghostPath;
		private int generalsStage;
		private int barcrawlSignatures;
		private int lighthouseStage;
		private int barrowsStage;
		private int recruitmentStage;
		private int tribeStage;
		private int tribeHamEvidence;
		private int wantedStage;
		private int daquariusHint;
		private int deviousStage;
		private int hazeelStage;
		private int alomoneStage;
		private int feudStage;
		private int feudBeers;
		private int feudGangs;
		private int feudHagStage;
		private int myArmStage;
		private int myArmFavour;
		private int myArmDung;
		private int myArmCompost;
		private int myArmPlanting;
		private int coldWarStage;
		private boolean clockmakersBenchUsed;
		private boolean collectedCabinFeverPay;
		private int weissStage;
		private boolean weissInstance;
		private int northStage;
		private int northLever;
		private int desertTwoStage;
		private int vardorvisStage;
		private int leviathanStage;
		private int dukeStage;
		private int whispererStage;
		private int tearsStage;
		private int sandStage;
		private int romanceStage;
		private int curseArravStage;
		private int mastabaNorthLever;
		private int mastabaSouthLever;
		private int contactStage;
		private int contactWishesSpent;
		private int cursedSandsStage;
		private int scarabMouldEvidence;
		private boolean bettyMixedSerum;
		private int surokStage;
		private int surokPapersFiled;
		private boolean surokFight;
		private int defenderStage;
		private boolean eliasFollowing;
		private boolean defenderDream;
		private int guthixStage;
		private boolean earlySong;
		private int laundererStage;
		private int broavTrapStage;
		private int seerProgress;
		private int mirrorLogs;
		private int mirrorBars;
		private int measuredWeight;
		private final Set<Integer> completedFlags = new HashSet<>();
		private final Map<String, JsonObject> referenceQuests = new HashMap<>();
		private final Map<String, Object> profileObservations = new HashMap<>();
		private boolean dreamLampUsed;
		private boolean brazierLit;

		Game(AccountType account, Path directory) throws Exception
		{
			this.account = account;
			pickaxe = account.isIronman() ? ItemID.STEEL_PICKAXE : ItemID.BRONZE_PICKAXE;
			nails = account.isIronman() ? ItemID.NAILS_IRON : ItemID.NAILS;
			client = new SkillGapReplayTest.Scenario(account, directory);
			loadCompletedQuests();
			// This starting snapshot predates Pandemonium. Supply the observed Sailing XP instead of the generic skill fixture's default.
			client.xp.put(Skill.SAILING, 0);
			journal.put(DREAM_MENTOR.getId(), 0);
			int[] script = {0};
			when(client.client.getIntStack()).thenReturn(script);
			doAnswer(call -> {
				script[0] = journal.getOrDefault(call.getArgument(1), 1);
				return null;
			}).when(client.client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
			when(client.client.getVarpValue(VarPlayerID.QP)).thenAnswer(call -> points);
			when(client.client.getVarpValue(VarPlayerID.BARCRAWL)).thenAnswer(call -> barcrawlSignatures);
			when(client.client.getVarbitValue(VarbitID.HORRORQUEST)).thenAnswer(call -> lighthouseStage);
			when(client.client.getVarbitValue(VarbitID.HFS)).thenAnswer(call -> barrowsStage);
			when(client.client.getVarbitValue(VarbitID.RD_MAIN)).thenAnswer(call -> recruitmentStage);
			when(client.client.getVarbitValue(VarbitID.LOST_TRIBE_QUEST)).thenAnswer(call -> tribeStage);
			when(client.client.getVarbitValue(VarbitID.LOST_TRIBE_HAM)).thenAnswer(call -> tribeHamEvidence);
			when(client.client.getVarbitValue(VarbitID.WANTED_MAIN)).thenAnswer(call -> wantedStage);
			when(client.client.getVarbitValue(VarbitID.DEVIOUS_MAIN)).thenAnswer(call -> deviousStage);
			when(client.client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenAnswer(call -> hazeelStage);
			when(client.client.getVarbitValue(VarbitID.HAZEELCULT_ALOMONE_VIS)).thenAnswer(call -> alomoneStage);
			when(client.client.getVarbitValue(VarbitID.FEUD_VAR)).thenAnswer(call -> feudStage);
			when(client.client.getVarbitValue(VarbitID.FEUD_VAR_DRINK)).thenAnswer(call -> feudBeers);
			when(client.client.getVarbitValue(VarbitID.FEUD_VAR_TALK_GANGS)).thenAnswer(call -> feudGangs);
			when(client.client.getVarbitValue(VarbitID.FEUD_HAG_LIST)).thenAnswer(call -> feudHagStage);
			when(client.client.getVarbitValue(VarbitID.MYARM)).thenAnswer(call -> myArmStage);
			when(client.client.getVarbitValue(VarbitID.FAVOUR_PERCENTAGE)).thenAnswer(call -> myArmFavour);
			when(client.client.getVarbitValue(VarbitID.MYARM_DUNG)).thenAnswer(call -> myArmDung);
			when(client.client.getVarbitValue(VarbitID.MYARM_SUPERCOMPOST)).thenAnswer(call -> myArmCompost);
			when(client.client.getVarbitValue(VarbitID.MYARM_FAKEPATCH)).thenAnswer(call -> myArmPlanting);
			when(client.client.getVarbitValue(VarbitID.PENG_QUEST)).thenAnswer(call -> coldWarStage);
			when(client.client.getVarbitValue(VarbitID.PENG_MULTI_KGP)).thenAnswer(call -> coldWarStage >= 120 ? 2 : 0);
			when(client.client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenAnswer(call -> weissStage);
			when(client.client.isInInstancedRegion()).thenAnswer(call -> weissInstance);
			when(client.client.getVarbitValue(VarbitID.SOTN)).thenAnswer(call -> northStage);
			when(client.client.getVarbitValue(VarbitID.SOTN_GHORROCK_LEVER)).thenAnswer(call -> northLever);
			when(client.client.getVarbitValue(VarbitID.DT2)).thenAnswer(call -> desertTwoStage);
			when(client.client.getVarbitValue(VarbitID.DT2_STRANGLEWOOD)).thenAnswer(call -> vardorvisStage);
			when(client.client.getVarbitValue(VarbitID.DT2_SCAR)).thenAnswer(call -> leviathanStage);
			when(client.client.getVarbitValue(VarbitID.DT2_GHORROCK)).thenAnswer(call -> dukeStage);
			when(client.client.getVarbitValue(VarbitID.DT2_LASSAR)).thenAnswer(call -> whispererStage);
			when(client.client.getVarbitValue(VarbitID.TOG_JUNA_BOWL)).thenAnswer(call -> tearsStage);
			when(client.client.getVarbitValue(VarbitID.HANDSAND_QUEST)).thenAnswer(call -> sandStage);
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_TROLL_ROMANCE.getId())).thenAnswer(call -> romanceStage);
			when(client.client.getVarbitValue(VarbitID.COA)).thenAnswer(call -> curseArravStage);
			when(client.client.getVarbitValue(VarbitID.COA_MASTABA_LEVER_1)).thenAnswer(call -> mastabaNorthLever);
			when(client.client.getVarbitValue(VarbitID.COA_MASTABA_LEVER_2)).thenAnswer(call -> mastabaSouthLever);
			when(client.client.getVarbitValue(VarbitID.CONTACT)).thenAnswer(call -> contactStage);
			when(client.client.getVarbitValue(VarbitID.CONTACT_USED_REWARD_LAMP)).thenAnswer(call -> contactWishesSpent);
			when(client.client.getVarbitValue(VarbitID.BCS)).thenAnswer(call -> cursedSandsStage);
			when(client.client.getVarbitValue(VarbitID.BCS_FOUND_MOULD)).thenAnswer(call -> scarabMouldEvidence);
			when(client.client.getVarbitValue(VarbitID.BCS_INVESTIGATED_ENTRY)).thenAnswer(call ->
				completedFlags.contains(VarbitID.BCS_INVESTIGATED_ENTRY) ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.COA_FLOOR_PUZZLE_DISABLED)).thenAnswer(call ->
				completedFlags.contains(VarbitID.COA_FLOOR_PUZZLE_DISABLED) ? 1 : 0);
			for (int flag : List.of(VarbitID.MOURNING_DYE_CHAT, VarbitID.MOURNING_SHEEP_GREEN, VarbitID.MOURNING_SHEEP_RED,
				VarbitID.MOURNING_SHEEP_YELLOW, VarbitID.MOURNING_SHEEP_BLUE, VarbitID.MOURNING_FOOD_POISON1,
				VarbitID.MOURNING_FOOD_POISON2, VarbitID.MOURNING_FOOD_POISON3, VarbitID.MOURNING_TEMPLE_ROPE,
				VarbitID.MOURNING_TEMPLE_PARTS_2, VarbitID.MOURNING_TEMPLE_PARTS_3, VarbitID.MOURNING_TEMPLE_PARTS_4,
				VarbitID.MOURNING_TEMPLE_PARTS_5, VarbitID.MOURNING_TEMPLE_PARTS_6,
				VarbitID.MOURNING_LIGHT_DOOR_1_C_FIRST_TIME))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.HANDSAND_SERUM)).thenAnswer(call -> bettyMixedSerum ? 5 : 0);
			when(client.client.getVarbitValue(VarbitID.SUROK_QUEST)).thenAnswer(call -> surokStage);
			when(client.client.getVarbitValue(VarbitID.SUROK_FOLDERCHECK)).thenAnswer(call -> surokPapersFiled);
			when(client.client.getVarbitValue(VarbitID.MINIMAP_STATE)).thenAnswer(call -> surokFight ? 2 : 0);
			when(client.client.getVarbitValue(VarbitID.WGS)).thenAnswer(call -> guthixStage);
			when(client.client.getVarbitValue(VarbitID.WGS_WASHERMAN)).thenAnswer(call -> laundererStage);
			when(client.client.getVarbitValue(VarbitID.WGS_PIT_TRAP_BROAV)).thenAnswer(call -> broavTrapStage);
			for (int flag : List.of(VarbitID.WGS_DRAYNOR_TELEPORT_USED, VarbitID.WGS_SARIM_TELEPORT_USED,
				VarbitID.WGS_SNAPDRAGON_SEED_GIVEN, VarbitID.WGS_MOVARIO_RUNE_CHEST, VarbitID.WGS_CYRISUS_RECRUIT,
				VarbitID.WGS_TURAEL_RECRUIT, VarbitID.WGS_MAZCHNA_RECRUIT, VarbitID.WGS_DURADEL_RECRUIT,
				VarbitID.WGS_GHOMMAL_RECRUIT, VarbitID.WGS_HARRALLAK_RECRUIT, VarbitID.WGS_SLOANE_RECRUIT,
				VarbitID.WGS_SILIF_GIVEN_FOOD, VarbitID.WGS_SILIF_GIVEN_POTION))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_1)).thenAnswer(call ->
				completedFlags.contains(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_1) ? 2 : 0);
			when(client.client.getVarbitValue(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_2)).thenAnswer(call ->
				completedFlags.contains(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_2) ? 1 : 0);
			for (int flag : List.of(VarbitID.SOTN_INSPECTED_BODY, VarbitID.SOTN_INSPECTED_WINDOW, VarbitID.SOTN_INSPECTED_WALL,
				VarbitID.SOTN_INSPECTED_CHEST, VarbitID.SOTN_HUNTING_TRAIL_1, VarbitID.SOTN_HUNTING_TRAIL_2,
				VarbitID.SOTN_HUNTING_TRAIL_3, VarbitID.SOTN_HUNTING_TRAIL_4, VarbitID.SOTN_HUNTING_TRAIL_5,
				VarbitID.SOTN_HUNTING_TRAIL_6, VarbitID.SOTN_GHORROCK_GATE_1, VarbitID.SOTN_GHORROCK_GATE_2,
				VarbitID.SOTN_GHORROCK_BRAZIER_CHEST, VarbitID.SOTN_ARDOUGNE_TELEPORT))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			for (int flag : List.of(VarbitID.DT2_VAULT_PLAQUE, VarbitID.DT2_VAULT_STATUE_VARDORVIS,
				VarbitID.DT2_VAULT_STATUE_WHISPERER, VarbitID.DT2_VAULT_STATUE_SUCELLUS, VarbitID.DT2_VAULT_STATUE_PERSERIYA,
				VarbitID.DT2_WAR_ROOM_BLOOD_TOTEM, VarbitID.DT2_WAR_ROOM_SHADOW_TOTEM,
				VarbitID.DT2_WAR_ROOM_SMOKE_TOTEM, VarbitID.DT2_WAR_ROOM_ICE_TOTEM,
				VarbitID.DT2_SCAR_MAZE_CHALLENGE_1_DONE, VarbitID.DT2_SCAR_MAZE_CHALLENGE_2_DONE,
				VarbitID.DT2_SCAR_MAZE_CHALLENGE_3_DONE, VarbitID.DT2_LASSAR_SHADOW_BLOCKER_SCHEMATIC,
				VarbitID.DT2_LASSAR_SHADOW_TORCH_T1_SCHEMATIC, VarbitID.DT2_LASSAR_REVITALISING_IDOL_SCHEMATIC,
				VarbitID.DT2_LASSAR_SHADOW_TORCH_T2_SCHEMATIC, VarbitID.DT2_LASSAR_ANIMA_PORTAL_SCHEMATIC,
				VarbitID.DT2_LASSAR_SHADOW_TORCH_T3_SCHEMATIC, VarbitID.DT2_HIDEOUT_GATE_UNLOCKED,
				VarbitID.HOLDING_INVENTORY_LOCATION, VarbitID.SWAMP_CAVES_ROPED_ENTRANCE,
				VarbitID.HANDSAND_COUNTER_MULTI, VarbitID.HANDSAND_TELE))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			for (int record : List.of(VarbitID.DT2_WAR_ROOM_SEARCH_VARDORVIS, VarbitID.DT2_WAR_ROOM_SEARCH_PERSERIYA,
				VarbitID.DT2_WAR_ROOM_SEARCH_SUCELLUS, VarbitID.DT2_WAR_ROOM_SEARCH_WHISPERER))
				when(client.client.getVarbitValue(record)).thenAnswer(call -> completedFlags.contains(record) ? 2 : 0);
			for (int flag : List.of(VarbitID.HAZEELCULT_CLIVET_LOCATION, VarbitID.HAZEELCULT_GIVEN_ARMOUR,
				VarbitID.HAZEELCULT_JONES_CUTSCENE, VarbitID.FEUD_VAR_COMP_GANGS, VarbitID.FEUD_VAR_DRINK_FOUND,
				VarbitID.MYARM_TUBERS, VarbitID.PENG_MULTI_HIDE, VarbitID.PENG_TRANSMOG))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			when(client.config.getRSProfileConfiguration(eq(QuestHelperConfig.QUEST_BACKGROUND_GROUP),
				anyString(), eq(Integer.class))).thenAnswer(call -> profileObservations.get(call.getArgument(1)));
			doAnswer(call -> {
				profileObservations.put(call.getArgument(1), call.getArgument(2));
				return null;
			}).when(client.config).setRSProfileConfiguration(eq(QuestHelperConfig.QUEST_BACKGROUND_GROUP), anyString(), any());
			when(client.client.getVarbitValue(VarbitID.WANTED_DAQUARIUS_HINT)).thenAnswer(call -> daquariusHint);
			for (int flag : List.of(VarbitID.WANTED_COMMORB_INTEL, VarbitID.WANTED_LORD_D_EXPOSITION,
				VarbitID.WANTED_MISSION2, VarbitID.WANTED_MISSION3, VarbitID.WANTED_MISSION4, VarbitID.WANTED_MISSION6,
				VarbitID.WANTED_MISSION7, VarbitID.WANTED_MISSION8, VarbitID.WANTED_MISSION9, VarbitID.WANTED_MISSION12,
				VarbitID.WANTED_MISSION18))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			for (var brother : BarrowsBrother.values())
				when(client.client.getVarbitValue(brother.killedVarbit))
					.thenAnswer(call -> completedFlags.contains(brother.killedVarbit) ? 1 : 0);
			for (int flag : List.of(VarbitID.HORRORBRIDGELEFT, VarbitID.HORRORBRIDGERIGHT, VarbitID.HORRORAGILITYKEY,
				VarbitID.HORRORLIGHTHOUSEENTRANCE, VarbitID.HORRORTAR, VarbitID.HORRORLIGHT, VarbitID.HORRORGLASS,
				VarbitID.HORRORAIR, VarbitID.HORRORWATER, VarbitID.HORROREARTH, VarbitID.HORRORFIRE,
				VarbitID.HORRORARROW, VarbitID.HORRORSWORD, VarbitID.HORRORDOOR))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.QP_MAX)).thenReturn(CAPE_POINTS);
			when(client.client.getVarbitValue(VarbitID.DREAM_PROG)).thenAnswer(call -> dreamStage);
			when(client.client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenAnswer(call -> dreamLampUsed ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.DS2)).thenAnswer(call -> dragonStage);
			when(client.client.getVarbitValue(VarbitID.DS2_ZEAH)).thenAnswer(call -> camorraProgress);
			when(client.client.getVarbitValue(VarbitID.DS2_MORY)).thenAnswer(call -> tristanProgress);
			when(client.client.getVarbitValue(VarbitID.DS2_FREM)).thenAnswer(call -> ungaelProgress);
			when(client.client.getVarbitValue(VarbitID.DS2_KARAM)).thenAnswer(call -> kharaziProgress);
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_ENTER_THE_ABYSS.getId())).thenAnswer(call -> abyssProgress);
			when(client.client.getVarbitValue(QuestVarbits.QUEST_TEMPLE_OF_THE_EYE.getId())).thenAnswer(call -> templeProgress);
			when(client.client.getVarbitValue(QuestVarbits.QUEST_THE_GARDEN_OF_DEATH.getId())).thenAnswer(call -> gardenProgress);
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_THE_TOURIST_TRAP.getId())).thenAnswer(call -> touristProgress);
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_TEMPLE_OF_IKOV.getId())).thenAnswer(call -> ikovProgress);
			when(client.client.getVarbitValue(VarbitID.DESERTTREASURE)).thenAnswer(call -> desertTreasureStage);
			when(client.client.getVarbitValue(VarbitID.FD_SHADOWWARRIOR_QUEST)).thenAnswer(call -> shadowDiamondStage);
			when(client.client.getVarbitValue(VarbitID.FDVW_SUBQUEST)).thenAnswer(call -> bloodDiamondStage);
			when(client.client.getVarbitValue(VarbitID.FD_ICEWARRIOR_SUBQUEST)).thenAnswer(call -> iceDiamondStage);
			when(client.client.getVarbitValue(VarbitID.FD_ICEWARRIOR_TROLLSKILLED)).thenAnswer(call -> iceTrollsKilled);
			when(client.client.getVarbitValue(VarbitID.SPELLBOOK)).thenAnswer(call -> activeSpellbook);
			when(client.client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER)).thenAnswer(call -> ghostPath);
			when(client.client.getVarbitValue(VarbitID.SHADOW_MAJ_MAIN)).thenAnswer(call -> generalsStage);
			when(client.client.getVarbitValue(VarbitID.SHADOW_MAJ_SEER)).thenAnswer(call -> seerProgress);
			for (int flag : GHOST_STORIES)
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			for (int flag : KHAZARD_SCOUTS.values())
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			for (int flag : List.of(VarbitID.FD_FIRECHEST, VarbitID.FD_FIREWARGATE, VarbitID.FD_KILLED_FIREWARRIOR,
				VarbitID.FD_BANDITCHEST_DISARMED, VarbitID.FD_TORCH_COUNT1, VarbitID.FD_TORCH_COUNT2,
				VarbitID.FD_TORCH_COUNT3, VarbitID.FD_TORCH_COUNT4, VarbitID.FD_COLUMN_FIRE, VarbitID.FD_COLUMN_SHADOW,
				VarbitID.FD_COLUMN_BLOOD, VarbitID.FD_COLUMN_ICE))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.FD_MAGICLOG)).thenAnswer(call -> mirrorLogs);
			when(client.client.getVarbitValue(VarbitID.FD_STEELBAR)).thenAnswer(call -> mirrorBars);
			when(client.client.getVarbitValue(VarbitID.FD_GLASS)).thenAnswer(call -> desertTreasureStage >= 10 ? 6 : 0);
			for (int material : List.of(VarbitID.FD_ASH, VarbitID.FD_CHARCOAL, VarbitID.FD_BLOODRUNE, VarbitID.FD_BONES))
				when(client.client.getVarbitValue(material)).thenAnswer(call -> desertTreasureStage >= 10 ? 1 : 0);
			MIRROR_NOTES.forEach((item, note) -> {
				var definition = mock(ItemComposition.class);
				when(definition.getNote()).thenReturn(799);
				when(client.client.getItemDefinition(note)).thenReturn(definition);
			});
			when(client.client.getWeight()).thenAnswer(call -> measuredWeight);
			for (int flag : List.of(VarbitID.RCU_ESSENCESPOT_AUBURY, VarbitID.RCU_ESSENCESPOT_BRIMSTAIL,
				VarbitID.RCU_ESSENCESPOT_WIZARDSTOWER, VarbitID.RCU_ESSENCESPOT_CROMPERTY,
				VarbitID.TOTE_ABYSS_TELEPORT_USED, VarbitID.TOTE_TOWER_TELEPORT_USED, VarbitID.TOURTRAP_QIP_ANA_STATE,
				VarbitID.TOURTRAP_QIP_ANA_WINCHSIDE_BARREL, VarbitID.TOURTRAP_QIP_FLATBACK_CART_ANA,
				VarbitID.TOURTRAP_ANA_VISIBLE_SHANTY_PASS))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			for (int flag : List.of(VarbitID.BRUT_CRAFT_SHIP, VarbitID.DS2_DRAGON_HEAD_WEST, VarbitID.DS2_DRAGON_HEAD_NORTH,
				VarbitID.DS2_DRAGON_HEAD_EAST, VarbitID.DS2_BRUNDT, VarbitID.DS2_AMIK, VarbitID.DS2_LATHAS))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.LUNAR_BRAZIER_LIT)).thenAnswer(call -> brazierLit ? 1 : 0);
			for (MapSearch search : FOSSIL_MAP_SEARCHES)
			{
				for (Piece piece : search.pieces)
				{
					when(client.client.getVarbitValue(piece.handedInFlag)).thenAnswer(call -> mapHandedIn.contains(piece.item) ? 1 : 0);
				}
			}
			client.xp.put(Skill.MAGIC, MAGIC_75 - 9_000);
			client.xp.put(Skill.RUNECRAFT, STARTING_RUNECRAFT_XP);
			// The Dragon Slayer II hand-in earlier in this replay gives 50,000 Thieving XP.
			client.xp.put(Skill.THIEVING, THIEVING_BEFORE_DRAGON_SLAYER_TWO);
			if (account.isIronman()) client.xp.put(Skill.AGILITY, Experience.getXpForLevel(75));
			client.position = ONEIROMANCER;
			inventory.put(ItemID.LUNAR_SEAL_OF_PASSAGE, 1);
			inventory.put(ItemID.COINS, MUSA_FARE);
			client.worn = new Item[]{new Item(ItemID.RUNE_SWORD, 1), new Item(ItemID.DEATH_CLIMBINGBOOTS, 1)};
			inventory.put(ItemID.LOBSTER, PREPARED_FOOD);
			inventory.put(ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK, 1);
			if (account.isIronman()) inventory.put(pickaxe, 1);
			else client.bank = new Item[]{new Item(pickaxe, 1)};
			updateBag();
		}

		private void loadCompletedQuests() throws Exception
		{
			try (var reader = Files.newBufferedReader(Path.of("..", "Data", "wiki-index.json")))
			{
				for (var entry : new JsonParser().parse(reader).getAsJsonObject().getAsJsonArray("entries"))
				{
					var quest = entry.getAsJsonObject();
					referenceQuests.put(quest.get("name").getAsString(), quest);
				}
			}
			var completed = new ArrayList<String>();
			try (var names = new BufferedReader(new InputStreamReader(
				MidCapeReplayTest.class.getResourceAsStream("mid-cape-completed-quests.txt"), StandardCharsets.UTF_8)))
			{
				for (String name; (name = names.readLine()) != null; )
				{
					var entry = referenceQuests.get(name);
					assertNotNull(entry, name);
					assertTrue(entry.get("cape").getAsBoolean(), name);
					var facts = entry.getAsJsonObject("facts");
					assertPrerequisites(entry, completed);
					var gate = facts.get("minimum_quest_points");
					assertTrue(gate == null || gate.isJsonNull() || points >= gate.getAsInt(), name);
					assertNull(journal.put(entry.get("rune_lite_id").getAsInt(), 2), name);
					points += facts.get("quest_points").getAsInt();
					completed.add(name);
				}
			}
			assertEquals(198, points);
			assertFalse(journal.containsKey(DREAM_MENTOR.getId()));
			assertFalse(journal.containsKey(DRAGON_SLAYER_II.getId()));
			assertPrerequisites(referenceQuests.get("Dream Mentor"), completed);
			completed.add("Dream Mentor"); // The hand-in closes the only outstanding quest prerequisite for Dragon Slayer II.
			assertPrerequisites(referenceQuests.get("Dragon Slayer II"), completed);
		}

		private static void assertPrerequisites(JsonObject entry, List<String> completed)
		{
			for (var prerequisite : entry.getAsJsonObject("facts").getAsJsonArray("prerequisites"))
			{
				assertTrue(completed.contains(prerequisite.getAsString()), () -> entry.get("name") + " needs " + prerequisite);
			}
		}

		private void assertReviewedQuestStart(QuestHelperQuest quest)
		{
			assertReviewedQuestStart(quest, true);
		}

		private void assertReviewedQuestStart(QuestHelperQuest quest, boolean checkSkills)
		{
			String name = CatalogueCoverageTest.referenceName(quest);
			var reference = referenceQuests.get(name);
			assertNotNull(reference, name);
			var completed = referenceQuests.entrySet().stream()
				.filter(entry -> entry.getValue().has("rune_lite_id") && !entry.getValue().get("rune_lite_id").isJsonNull()
					&& journal.getOrDefault(entry.getValue().get("rune_lite_id").getAsInt(), 1) == 2)
				.map(Map.Entry::getKey).collect(Collectors.toList());
			// The opening chapter is complete when the banquet opens. The parent journal remains in progress.
			if (client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR) >= 3)
				completed.add(CatalogueCoverageTest.referenceName(QuestHelperQuest.RECIPE_FOR_DISASTER_START));
			assertPrerequisites(reference, completed);
			var facts = reference.getAsJsonObject("facts");
			var minimum = facts.get("minimum_quest_points");
			if (minimum != null && !minimum.isJsonNull()) assertTrue(points >= minimum.getAsInt(), name);
			if (!checkSkills) return;
			for (var requirement : facts.getAsJsonArray("structured_skill_gates"))
			{
				var gate = requirement.getAsJsonObject();
				var skill = Skill.valueOf(gate.get("skill").getAsString().toUpperCase(Locale.ROOT));
				var boostable = gate.get("boostable");
				int level = boostable != null && !boostable.isJsonNull() && boostable.getAsBoolean()
					? client.client.getBoostedSkillLevel(skill)
					: client.client.getRealSkillLevel(skill);
				assertTrue(level >= gate.get("level").getAsInt(), () -> name + " requires " + gate);
			}
		}

		private void claimReviewedRewards(QuestHelperQuest quest, int pointReward, Map<Skill, Integer> fixedXp)
		{
			assertEquals(0, journal.put(quest.getId(), 2), quest.getName());
			recordReviewedRewards(quest, pointReward, fixedXp);
		}

		private void recordReviewedRewards(QuestHelperQuest quest, int pointReward, Map<Skill, Integer> fixedXp)
		{
			String name = CatalogueCoverageTest.referenceName(quest);
			var entry = referenceQuests.get(name);
			assertNotNull(entry, name);
			assertEquals(pointReward, entry.getAsJsonObject("facts").get("quest_points").getAsInt(), name);
			var expected = CatalogueCoverageTest.referenceFixedRewards(name, entry);
			assertEquals(expected, fixedXp.entrySet().stream().collect(Collectors.toMap(
				reward -> reward.getKey().getName().toLowerCase(Locale.ROOT), Map.Entry::getValue)), name);
			points += pointReward;
			fixedXp.forEach((skill, award) -> client.xp.put(skill, client.observedXp(skill) + award));
		}

		TripPresentation observe() throws Exception
		{
			var before = Map.copyOf(journal);
			var items = List.of(client.bag.clone());
			int observedPoints = points;
			var route = client.observe();
			assertEquals(before, journal);
			assertEquals(items, List.of(client.bag));
			assertEquals(observedPoints, points);
			return route;
		}

		int magicLevel()
		{
			return Experience.getLevelForXp(client.observedXp(Skill.MAGIC));
		}

		int quantity(int item)
		{
			return inventory.getOrDefault(item, 0);
		}

		void finishDreamMentor()
		{
			assertEquals(ONEIROMANCER, client.position);
			assertEquals(26, dreamStage);
			assertEquals(0, journal.get(DREAM_MENTOR.getId()));
			assertEquals(1, quantity(ItemID.LUNAR_SEAL_OF_PASSAGE));
			assertTrue(client.bag.length < 28);
			inventory.put(ItemID.DREAM_LANTERN, 1);
			updateBag();
			dreamStage = 28;
			journal.put(DREAM_MENTOR.getId(), 2);
			client.xp.put(Skill.MAGIC, client.observedXp(Skill.MAGIC) + 10_000);
			client.xp.put(Skill.HITPOINTS, client.observedXp(Skill.HITPOINTS) + 15_000);
			pendingPoints = 2;
		}

		void observeDreamMentorPoints()
		{
			assertEquals(2, pendingPoints);
			points += pendingPoints;
			pendingPoints = 0;
		}

		void useDreamLampOnMagic()
		{
			assertEquals(2, journal.get(DREAM_MENTOR.getId()));
			assertEquals(1, quantity(ItemID.DREAM_LANTERN));
			assertFalse(dreamLampUsed);
			inventory.remove(ItemID.DREAM_LANTERN);
			client.xp.put(Skill.MAGIC, client.observedXp(Skill.MAGIC) + 15_000);
			dreamLampUsed = true;
			updateBag();
		}

		void travelToMythsGuild()
		{
			// Lunar Isle passenger ship, mainland roads and Colin’s ferry from Rimmington to Corsair Cove.
			assertEquals(ONEIROMANCER, client.position);
			assertEquals(2, journal.get(LUNAR_DIPLOMACY.getId()));
			assertEquals(2, journal.get(THE_CORSAIR_CURSE.getId()));
			client.position = ALEC_KINCADE;
		}

		void startDragonSlayerTwo()
		{
			assertEquals(ALEC_KINCADE, client.position);
			assertReviewedQuestStart(DRAGON_SLAYER_II);
			assertNull(journal.put(DRAGON_SLAYER_II.getId(), 0));
			dragonStage = 5;
		}

		void replayDragonMuralAndMap() throws Exception
		{
			preparePickaxe();
			meetDallasAtMusaPoint();
			assertTrue(queuedIndex(observe(), Stop.D2_CRANDOR) >= 0);
			meetDallasBelowCrandor();
			var passage = observe();
			assertEquals(0, queuedIndex(passage, Stop.D2_MINE));
			assertTrue(passage.getPacking().getPack().entries.stream().anyMatch(entry -> entry.getItemId() == dragonPickaxe()
				&& (entry.getAction() == TripSupplies.Action.KEEP || entry.getAction() == TripSupplies.Action.READY)));
			minePassage();
			assertEquals(0, queuedIndex(observe(), Stop.D2_MURAL));
			inspectMural();
			assertEquals(0, queuedIndex(observe(), Stop.D2_SPAWN));
			defeatSpawn();
			assertEquals(0, queuedIndex(observe(), Stop.D2_MURAL_RETURN));
			finishMuralInvestigation();
			assertTrue(queuedIndex(observe(), Stop.D2_HOUSE) >= 0);
			beginFossilMap();
			for (MapSearch search : FOSSIL_MAP_SEARCHES)
			{
				if (freeSlots() < search.pieces.size())
				{
					assertExactMapHandIn(this);
					handInMapPieces();
				}
				assertTrue(queuedIndex(observe(), search.stop) >= 0);
				searchMapPieces(search);
			}
			assertExactMapHandIn(this);
			handInMapPieces();
			assertEquals(24, mapHandedIn.size());
			assertEquals(0, queuedIndex(observe(), Stop.D2_MAP_PUZZLE));
			solveMapAndTalkToDallas();
		}

		private int dragonPickaxe()
		{
			return earlyDragon ? ItemID.BRONZE_PICKAXE : pickaxe;
		}

		void preparePickaxe()
		{
			assertEquals(5, dragonStage);
			assertEquals(ALEC_KINCADE, client.position);
			if (earlyDragon)
			{
				openBankAt(COVE_BANK);
				withdraw(packFor(Stop.D2_MUSA), dragonPickaxe(), 1);
				client.bankOpen = false;
			}
			else if (!account.isIronman())
			{
				client.position = COVE_BANK;
				assertEquals(1, client.bank.length);
				assertEquals(pickaxe, client.bank[0].getId());
				assertTrue(client.bag.length < 28);
				inventory.put(pickaxe, 1);
				client.bank = new Item[0];
				updateBag();
			}
			assertEquals(1, quantity(dragonPickaxe()));
		}

		void meetDallasAtMusaPoint()
		{
			assertEquals(5, dragonStage);
			assertTrue(ALEC_KINCADE.equals(client.position) || COVE_BANK.equals(client.position));
			assertEquals(2, journal.get(THE_CORSAIR_CURSE.getId()));
			assertEquals(MUSA_FARE, quantity(ItemID.COINS));
			inventory.remove(ItemID.COINS);
			updateBag();
			client.position = DALLAS_AT_MUSA_POINT;
			dragonStage = 10;
		}

		void meetDallasBelowCrandor()
		{
			assertEquals(10, dragonStage);
			assertEquals(DALLAS_AT_MUSA_POINT, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.DRAGON_SLAYER_I.getId()));
			client.position = BLOCKED_PASSAGE;
			dragonStage = 15;
		}

		void minePassage()
		{
			assertEquals(15, dragonStage);
			assertEquals(BLOCKED_PASSAGE, client.position);
			assertEquals(1, quantity(dragonPickaxe()));
			assertTrue(Experience.getLevelForXp(client.observedXp(Skill.MINING)) >= 6);
			client.position = DRAGONKIN_MURAL;
			dragonStage = 17;
		}

		void inspectMural()
		{
			assertEquals(DRAGONKIN_MURAL, client.position);
			assertEquals(17, dragonStage);
			dragonStage = 22;
		}

		void defeatSpawn()
		{
			assertEquals(DRAGONKIN_MURAL, client.position);
			assertEquals(22, dragonStage);
			assertTrue(wearing(earlyDragon ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD));
			consume(earlyDragon ? ItemID.SWORDFISH : ItemID.LOBSTER, 1);
			updateBag();
			dragonStage = 25;
		}

		void finishMuralInvestigation()
		{
			assertEquals(DRAGONKIN_MURAL, client.position);
			assertEquals(25, dragonStage);
			dragonStage = 35;
		}

		void beginFossilMap()
		{
			assertEquals(35, dragonStage);
			assertEquals(2, journal.get(QuestHelperQuest.BONE_VOYAGE.getId()));
			client.position = DALLAS_ON_FOSSIL_ISLAND;
			dragonStage = 40;
		}

		int freeSlots()
		{
			return 28 - client.bag.length;
		}

		List<Integer> carriedMapPieces()
		{
			var carried = new ArrayList<Integer>();
			for (MapSearch search : FOSSIL_MAP_SEARCHES)
			{
				for (Piece piece : search.pieces)
				{
					if (quantity(piece.item) > 0) carried.add(piece.item);
				}
			}
			return carried;
		}

		void searchMapPieces(MapSearch search)
		{
			assertEquals(40, dragonStage);
			assertTrue(freeSlots() >= search.pieces.size());
			client.position = search.position;
			for (Piece piece : search.pieces)
			{
				assertFalse(mapHandedIn.contains(piece.item));
				assertNull(inventory.put(piece.item, 1));
			}
			updateBag();
		}

		void returnToDallas()
		{
			assertEquals(40, dragonStage);
			client.position = DALLAS_ON_FOSSIL_ISLAND;
		}

		void handInMapPieces()
		{
			assertEquals(DALLAS_ON_FOSSIL_ISLAND, client.position);
			var handedIn = carriedMapPieces();
			assertFalse(handedIn.isEmpty());
			for (int piece : handedIn)
			{
				assertTrue(mapHandedIn.add(piece));
				inventory.remove(piece);
			}
			mapBatches.add(handedIn.size());
			updateBag();
			if (mapHandedIn.size() == 24)
			{
				dragonStage = 45;
				client.position = FOSSIL_MAP;
			}
		}

		void solveMapAndTalkToDallas()
		{
			assertEquals(45, dragonStage);
			assertEquals(FOSSIL_MAP, client.position);
			assertEquals(24, mapHandedIn.size());
			// The fixture supplies the solved puzzle and ensuing dialogue as observed game events.
			client.position = DALLAS_ON_FOSSIL_ISLAND;
			dragonStage = 55;
		}

		void askJardricAboutBoat()
		{
			assertEquals(55, dragonStage);
			client.position = JARDRIC;
			dragonStage = 60;
			if (earlyDragon) return;
			// Supplies and the completed Museum Camp bank are part of this mid-game character's history.
			bankStock.put(ItemID.PLANK_OAK, 18);
			bankStock.put(ItemID.SWAMPPASTE, 10);
			bankStock.put(nails, 13);
			bankStock.put(ItemID.HAMMER, 1);
			bankStock.put(ItemID.POH_SAW, 1);
			bankStock.put(ItemID.TWOCATS_AMULETOFCATSPEAK, 1);
			bankStock.put(ItemID.ASTRALRUNE, 5);
			bankStock.put(ItemID.PESTLE_AND_MORTAR, 1);
			bankStock.put(ItemID.TINDERBOX, 1);
			bankStock.put(account.isIronman() ? ItemID.UNLIT_CANDLE : ItemID.OIL_LANTERN_LIT, 1);
			bankStock.put(ItemID.AMULET_OF_GHOSTSPEAK, 1);
			bankStock.put(ItemID.DRAGONSTONE, 1);
			bankStock.put(ItemID.MOLTEN_GLASS, 3);
			bankStock.put(ItemID.GLASSBLOWINGPIPE, 1);
			bankStock.put(ItemID.SPADE, 1);
			bankStock.put(ItemID.ANTIDRAGONBREATHSHIELD, 1);
			bankStock.put(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			bankStock.put(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 400);
			bankStock.put(ItemID.MITHRIL_BAR, 2);
			bankStock.put(ItemID.ECTOPHIAL, 1);
			bankStock.put(ItemID._4DOSE4ANTIDRAGON, 2);
			bankStock.put(ItemID.ANTIVENOM4, 1);
			bankStock.put(ItemID.RUNE_AXE, 1);
			bankStock.put(ItemID.MACHETTE, 1);
			bankStock.put(ItemID.SHORTBOW, 1);
			bankStock.put(ItemID.OAK_LOGS, 1);
			bankStock.put(ItemID.FIRERUNE, 21);
			bankStock.put(ItemID.AIRRUNE, 25);
			bankStock.put(ItemID.COSMICRUNE, 7);
			bankStock.put(ItemID.BLOODRUNE, 3);
			bankStock.put(ItemID.EARTHRUNE, 4);
			bankStock.put(ItemID.CHAOSRUNE, 421);
			bankStock.put(ItemID.SHARK, 160);
			bankStock.put(ItemID.BUCKET_WATER, 1);
			bankStock.put(ItemID.LEATHER_GLOVES, 1);
			bankStock.put(ItemID.LOCKPICK, 1);
			bankStock.put(ItemID.RUNE_SWORD, 1);
			if (!account.isIronman()) bankStock.put(ItemID.DEATH_TALISMAN, 1);
			bankStock.put(ItemID.GASMASK, 1);
			bankStock.put(ItemID.STAFF_OF_WATER, 1);
			bankStock.putAll(Map.of(ItemID.OIL_LANTERN_LIT, 1, ItemID.SAPPHIRE, 1, ItemID.ROPE, 1, ItemID.CHISEL, 1));
			bankStock.put(ItemID.STEEL_BAR, 1);
			bankStock.putAll(Map.of(ItemID.REDBERRIES, 1, ItemID.WHITE_BERRIES, 1, ItemID.BULLSEYE_LANTERN_LENS, 2,
				ItemID.VIAL_EMPTY, 2, ItemID.BUCKET_SAND, 1));
			bankStock.put(ItemID.BOWL_EMPTY, 1);
			bankStock.putAll(Map.of(ItemID.KNIFE, 1, ItemID.LOGS, 1));
			bankStock.putAll(Map.of(ItemID.BRONZE_MED_HELM, 1, ItemID.IRON_CHAINBODY, 1,
				ItemID.STAFF_OF_AIR, 1, ItemID.STAFFORB, 1));
			bankStock.put(ItemID.SOULRUNE, 4);
			bankStock.put(ItemID.DEATHRUNE, 294);
			bankStock.putAll(Map.of(ItemID.BODYRUNE, 4, ItemID.NATURERUNE, 16, ItemID.LAWRUNE, 4));
			bankStock.putAll(Map.of(ItemID.CAMULET, 1, ItemID.BUCKET_EMPTY, 3, ItemID.BUCKET_SUPERCOMPOST, 8,
				ItemID.RAKE, 1, ItemID.DIBBER, 1));
			// These reserves include supplies gathered before the fixture and an existing house workshop.
			bankStock.putAll(Map.of(ItemID.POH_CLOCKWORK_MECHANISM, 1, ItemID.WOODPLANK, 1, ItemID.SILK, 1,
				ItemID.RAW_COD, 1, ItemID.SWAMP_TAR, 1, ItemID.FEATHER, 5, ItemID.PLANK_MAHOGANY, 6, ItemID.LEATHER, 1, ItemID.CLOTH, 1));
		}

		void openMuseumBank()
		{
			assertEquals(60, dragonStage);
			assertEquals(2, journal.get(QuestHelperQuest.BONE_VOYAGE.getId()));
			assertTrue(Experience.getLevelForXp(client.observedXp(Skill.CONSTRUCTION)) >= 21);
			client.position = MUSEUM_BANK;
			client.bankOpen = true;
			if (quantity(ItemID.LOBSTER) > 4)
			{
				bankStock.put(ItemID.LOBSTER, quantity(ItemID.LOBSTER) - 4);
				inventory.put(ItemID.LOBSTER, 4);
			}
			updateBag();
			observeBank();
		}

		void packRowboatMaterials(TripSupplies.Pack pack)
		{
			withdraw(pack, ItemID.PLANK_OAK, 8);
			withdraw(pack, ItemID.SWAMPPASTE, 10);
			withdraw(pack, ItemID.HAMMER, 1);
			withdraw(pack, ItemID.POH_SAW, 1);
			withdraw(pack, nails, 12); // This attempt takes the minimum and leaves the spare at camp.
		}

		void withdraw(TripSupplies.Pack pack, int item, int quantity)
		{
			withdraw(pack, item, quantity, item);
		}

		private void withdraw(TripSupplies.Pack pack, int item, int quantity, int inventoryItem)
		{
			assertTrue(client.bankOpen);
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == item
				&& entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getQuantity() >= quantity
				&& (item == inventoryItem || entry.withdrawalAdvice().endsWith("(noted)"))),
				() -> "Expected withdrawal of " + quantity + " for item " + item + " with stock " + bankStock.getOrDefault(item, 0));
			assertTrue(bankStock.getOrDefault(item, 0) >= quantity, () -> "Insufficient bank stock for item " + item);
			bankStock.compute(item, (id, available) -> available == quantity ? null : available - quantity);
			inventory.merge(inventoryItem, quantity, Integer::sum);
			updateBag();
			observeBank();
		}

		private void observeBank()
		{
			client.bank = bankStock.entrySet().stream().map(entry -> new Item(entry.getKey(), entry.getValue())).toArray(Item[]::new);
		}

		TripSupplies.Pack rowboatPack()
		{
			// At camp the complete itinerary may choose another quest first. Inspect the pack for the chosen detour.
			assertTrue(client.bankOpen);
			return packFor(Stop.D2_ROWBOAT);
		}

		void assertLithkrenApproach()
		{
			assertEquals(80, dragonStage);
			assertEquals(ROWBOAT, client.position);
			var travel = observedTravel();
			assertNull(CheckpointPlanner.travelLeg(ROWBOAT, DALLAS_BENEATH_LITHKREN, travel));
			assertNull(CheckpointPlanner.travelLeg(LITHKREN_LANDING, DALLAS_BENEATH_LITHKREN, travel));
			var approach = CheckpointPlanner.travelLeg(new WorldPoint(3362, 3445, 0), DALLAS_BENEATH_LITHKREN, travel);
			assertNotNull(approach);
			assertEquals(new WorldPoint(3724, 3807, 0), approach.arrival);
		}

		private TripSupplies.Snapshot snapshots()
		{
			return new TripSupplies.Snapshot(stacks(client.bag), stacks(client.worn),
				client.bankOpen ? Optional.of(stacks(client.bank)) : Optional.empty(), account.isIronman());
		}

		private static List<TripSupplies.Stack> stacks(Item[] items)
		{
			return Arrays.stream(items).map(item -> new TripSupplies.Stack(item.getId(), item.getQuantity(),
				MIRROR_NOTES.containsValue(item.getId())))
				.collect(Collectors.toList());
		}

		void bendNailAtRowboat()
		{
			arriveWithBoatMaterials();
			// The first attempt bends a nail before the game advances the build stage.
			inventory.put(nails, quantity(nails) - 1);
			updateBag();
		}

		void buildRowboat()
		{
			arriveWithBoatMaterials();
			inventory.remove(ItemID.PLANK_OAK);
			inventory.remove(ItemID.SWAMPPASTE);
			inventory.remove(nails);
			updateBag();
			dragonStage = 65;
		}

		private void arriveWithBoatMaterials()
		{
			assertEquals(60, dragonStage);
			assertEquals(MUSEUM_BANK, client.position);
			assertEquals(8, quantity(ItemID.PLANK_OAK));
			assertEquals(10, quantity(ItemID.SWAMPPASTE));
			assertEquals(12, quantity(nails));
			assertEquals(1, quantity(ItemID.HAMMER));
			assertEquals(1, quantity(ItemID.POH_SAW));
			client.bankOpen = false;
			client.position = ROWBOAT;
		}

		void reportRowboatToDallas()
		{
			assertEquals(65, dragonStage);
			assertEquals(ROWBOAT, client.position);
			client.position = DALLAS_AT_ROWBOAT;
			dragonStage = 70;
		}

		void visitLithkren()
		{
			assertEquals(70, dragonStage);
			assertEquals(DALLAS_AT_ROWBOAT, client.position);
			client.position = DALLAS_BENEATH_LITHKREN;
			dragonStage = 80;
		}

		void leaveLithkrenBeforeReading()
		{
			assertEquals(80, dragonStage);
			assertEquals(DALLAS_BENEATH_LITHKREN, client.position);
			assertEquals(0, quantity(ItemID.LITHKREN_DIARY));
			client.position = ROWBOAT;
		}

		void readDiaryAndReport()
		{
			assertEquals(80, dragonStage);
			assertEquals(ROWBOAT, client.position);
			client.position = AIVAS_SKELETON;
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.LITHKREN_DIARY, 1);
			updateBag();
			dragonStage = 85;
			client.position = DALLAS_BENEATH_LITHKREN;
			dragonStage = 90;
		}

		void returnToFossilIsland()
		{
			assertEquals(90, dragonStage);
			assertEquals(DALLAS_BENEATH_LITHKREN, client.position);
			var travel = observedTravel();
			var exit = CheckpointPlanner.travelLeg(LITHKREN_LANDING, DIGSITE, travel);
			assertNotNull(exit);
			assertEquals(LITHKREN_LANDING, exit.departure);
			assertEquals(ROWBOAT, exit.arrival);
			client.position = ROWBOAT;
		}

		void withdrawEnchantedAmulet()
		{
			assertEquals(ROWBOAT, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.BONE_VOYAGE.getId()));
			client.position = MUSEUM_BANK;
			client.bankOpen = true;
			observeBank();
			withdraw(packFor(Stop.D2_BOB), ItemID.TWOCATS_AMULETOFCATSPEAK, 1);
			if (earlyDragon)
			{
				for (int item : List.of(ItemID.BLISTERWOOD_FLAIL, ItemID.DEATH_CLIMBINGBOOTS, ItemID.LUNAR_SEAL_OF_PASSAGE,
					ItemID.HAMMER)) withdrawCombatStock(item, 1);
				withdrawCombatStock(ItemID.SWORDFISH, 12);
				consume(ItemID.BLISTERWOOD_FLAIL, 1);
				consume(ItemID.DEATH_CLIMBINGBOOTS, 1);
			}
			client.bankOpen = false;
		}

		void takeBargeAndSpeakToBob()
		{
			assertEquals(90, dragonStage);
			assertEquals(MUSEUM_BANK, client.position);
			var crossing = CheckpointPlanner.travelLeg(client.position, DIGSITE, observedTravel());
			assertNotNull(crossing);
			assertEquals(DIGSITE, crossing.arrival);
			assertEquals(0, crossing.coins);
			client.position = DIGSITE;
			assertEquals(1, quantity(ItemID.TWOCATS_AMULETOFCATSPEAK));
			inventory.remove(ItemID.TWOCATS_AMULETOFCATSPEAK);
			client.worn = new Item[]{new Item(earlyDragon ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD, 1),
				new Item(ItemID.TWOCATS_AMULETOFCATSPEAK, 1),
				new Item(ItemID.DEATH_CLIMBINGBOOTS, 1)};
			updateBag();
			assertFalse(packFor(Stop.D2_BOB).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TWOCATS_AMULETOFCATSPEAK
				&& (entry.getAction() == TripSupplies.Action.OBTAIN || entry.getAction() == TripSupplies.Action.WITHDRAW)));
			client.position = BOB_AT_CATHERBY; // This session's amulet indicates Bob is in Catherby.
			dragonStage = 95;
		}

		void speakToSphinx()
		{
			assertEquals(95, dragonStage);
			assertEquals(BOB_AT_CATHERBY, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER.getId()));
			client.position = SPHINX;
			dragonStage = 100;
		}

		void sailToLunarIsleAndGetDreamVial()
		{
			assertEquals(100, dragonStage);
			assertEquals(SPHINX, client.position);
			sailFromRellekka();
			client.position = ONEIROMANCER;
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.DREAM_VIAL_EMPTY, 1);
			updateBag();
			dragonStage = 105;
		}

		private void sailFromRellekka()
		{
			assertEquals(2, journal.get(LUNAR_DIPLOMACY.getId()));
			assertEquals(1, quantity(ItemID.LUNAR_SEAL_OF_PASSAGE));
			var travel = observedTravel();
			var lokar = CheckpointPlanner.travelLeg(new WorldPoint(2620, 3693, 0), ONEIROMANCER, travel);
			assertNotNull(lokar);
			assertEquals(new WorldPoint(2213, 3795, 0), lokar.arrival);
			var bentley = CheckpointPlanner.travelLeg(lokar.arrival, ONEIROMANCER, travel);
			assertNotNull(bentley);
			assertEquals(new WorldPoint(2118, 3894, 0), bentley.arrival);
			client.position = bentley.arrival;
		}

		void collectGoutweed()
		{
			assertEquals(105, dragonStage);
			assertEquals(ONEIROMANCER, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.EADGARS_RUSE.getId()));
			var travel = observedTravel();
			var departure = CheckpointPlanner.travelLeg(client.position, new WorldPoint(2839, 3690, 0), travel);
			assertNotNull(departure);
			assertEquals(new WorldPoint(2222, 3796, 2), departure.arrival);
			var lokar = CheckpointPlanner.travelLeg(departure.arrival, new WorldPoint(2839, 3690, 0), travel);
			assertNotNull(lokar);
			assertEquals(new WorldPoint(2620, 3693, 0), lokar.arrival);
			assertTrue(Arrays.stream(client.worn).anyMatch(item -> item.getId() == ItemID.DEATH_CLIMBINGBOOTS));
			client.position = TROLL_KITCHEN;
			assertEquals(0, quantity(ItemID.EADGAR_TROLL_STOREROOM_KEY));
			assertTrue(freeSlots() >= 2);
			inventory.put(ItemID.EADGAR_TROLL_STOREROOM_KEY, 1);
			client.position = GOUTWEED_CRATE;
			inventory.put(ItemID.EADGAR_GOUTWEED_HERB, 1);
			updateBag();
		}

		TripSupplies.Pack packFor(Stop stop)
		{
			var items = snapshots();
			return TripSupplies.regionalPack(items, stop, new RegionalRoute(client.client, items, client.position));
		}

		void withdrawDreamSupplies()
		{
			assertEquals(GOUTWEED_CRATE, client.position);
			var exit = CheckpointPlanner.travelLeg(client.position, LUNAR_SINK, observedTravel());
			assertNotNull(exit);
			assertEquals(new WorldPoint(2839, 3690, 0), exit.arrival);
			sailFromRellekka();
			client.position = LUNAR_BANK;
			client.bankOpen = true;
			observeBank();
			var pack = packFor(Stop.D2_DREAM_POTION);
			assertEquals(1, quantity(ItemID.HAMMER));
			assertEquals(1, pack.entries.stream().filter(entry -> entry.getItemId() == ItemID.ASTRALRUNE
				&& entry.getAction() == TripSupplies.Action.WITHDRAW).mapToInt(TripSupplies.Entry::getQuantity).sum());
			int bankedAstrals = bankStock.getOrDefault(ItemID.ASTRALRUNE, 0);
			withdraw(pack, ItemID.ASTRALRUNE, 1);
			assertEquals(bankedAstrals - 1, bankStock.getOrDefault(ItemID.ASTRALRUNE, 0));
			withdraw(pack, ItemID.PESTLE_AND_MORTAR, 1);
			withdraw(packFor(Stop.D2_DREAM_ENTER), ItemID.TINDERBOX, 1);
			client.bankOpen = false;
		}

		void addGoutweedAndCrushRune()
		{
			assertEquals(105, dragonStage);
			assertEquals(LUNAR_BANK, client.position);
			assertEquals(1, quantity(ItemID.DREAM_VIAL_EMPTY));
			assertEquals(1, quantity(ItemID.EADGAR_GOUTWEED_HERB));
			assertEquals(1, quantity(ItemID.ASTRALRUNE));
			assertEquals(1, quantity(ItemID.HAMMER));
			client.position = LUNAR_SINK;
			inventory.remove(ItemID.DREAM_VIAL_EMPTY);
			inventory.remove(ItemID.EADGAR_GOUTWEED_HERB);
			inventory.remove(ItemID.ASTRALRUNE);
			inventory.put(ItemID.DREAM_VIAL_WEED, 1);
			inventory.put(ItemID.DREAM_ASTRAL_SHARDS, 1);
			updateBag();
		}

		void finishDreamPotion()
		{
			assertEquals(LUNAR_SINK, client.position);
			assertEquals(1, quantity(ItemID.PESTLE_AND_MORTAR));
			assertEquals(1, quantity(ItemID.DREAM_ASTRAL_SHARDS));
			assertEquals(1, quantity(ItemID.DREAM_VIAL_WEED));
			inventory.remove(ItemID.DREAM_ASTRAL_SHARDS);
			inventory.remove(ItemID.DREAM_VIAL_WEED);
			inventory.put(ItemID.DREAM_VIAL_FULL, 1);
			updateBag();
		}

		void lightBrazierAndEnter()
		{
			assertEquals(105, dragonStage);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			assertEquals(1, quantity(ItemID.DREAM_VIAL_FULL));
			client.position = BRAZIER;
			brazierLit = true;
			assertFalse(packFor(Stop.D2_DREAM_ENTER).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TINDERBOX));
			inventory.remove(ItemID.DREAM_VIAL_FULL);
			updateBag();
			client.position = DREAM_BOB;
			dragonStage = 110;
		}

		void speakToBobInDreamAndLeave()
		{
			assertEquals(110, dragonStage);
			assertEquals(DREAM_BOB, client.position);
			dragonStage = 111;
			client.position = BRAZIER;
		}

		void assertDreamReentry()
		{
			assertEquals(BRAZIER, client.position);
			assertEquals(0, quantity(ItemID.DREAM_VIAL_FULL));
			var travel = observedTravel();
			assertNull(CheckpointPlanner.travelLeg(BRAZIER, ROBERT, travel));
			var passage = CheckpointPlanner.travelLeg(new WorldPoint(2620, 3693, 0), ROBERT, travel);
			assertNotNull(passage);
			assertEquals(new WorldPoint(2213, 3795, 0), passage.arrival);
			assertFalse(packFor(Stop.D2_ROBERT).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.DREAM_VIAL_FULL));
		}

		void reenterAndDefeatRobert()
		{
			assertEquals(111, dragonStage);
			assertEquals(BRAZIER, client.position);
			assertEquals(0, quantity(ItemID.DREAM_VIAL_FULL));
			assertTrue(wearing(earlyDragon ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD));
			client.position = ROBERT;
			consume(earlyDragon ? ItemID.SWORDFISH : ItemID.LOBSTER, earlyDragon ? 6 : 2);
			updateBag();
			client.position = BRAZIER;
			dragonStage = 115;
		}

		void speakToBobAfterFight()
		{
			assertEquals(115, dragonStage);
			assertEquals(BRAZIER, client.position);
			dragonStage = 125;
		}

		void prepareCryptLightAndSpeakToAmelia()
		{
			assertEquals(125, dragonStage);
			assertEquals(BRAZIER, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.CLIENT_OF_KOUREND.getId()));
			openBankAt(LUNAR_BANK);
			var pack = packFor(Stop.D2_CRYPT);
			int light = earlyDragon ? ItemID.TOG_SAPPHIRE_LANTERN_LIT : bankStock.getOrDefault(ItemID.OIL_LANTERN_LIT, 0) > 0
				? ItemID.OIL_LANTERN_LIT : ItemID.UNLIT_CANDLE;
			withdraw(pack, light, 1);
			client.bankOpen = false;
			var crossing = CheckpointPlanner.travelLeg(PORT_SARIM, AMELIA, observedTravel());
			assertNotNull(crossing);
			assertEquals(PORT_SARIM, crossing.departure);
			assertEquals(0, crossing.coins);
			client.position = AMELIA;
			camorraProgress = 20;
		}

		void inspectCamorraTomb()
		{
			assertEquals(20, camorraProgress);
			assertEquals(AMELIA, client.position);
			client.position = SHAYZIEN_CRYPT;
			if (quantity(ItemID.UNLIT_CANDLE) > 0)
			{
				assertEquals(1, quantity(ItemID.TINDERBOX));
				assertEquals(1, quantity(ItemID.UNLIT_CANDLE));
				inventory.remove(ItemID.UNLIT_CANDLE);
				inventory.put(ItemID.LIT_CANDLE, 1);
				updateBag();
			}
			assertEquals(1, quantity(ItemID.LIT_CANDLE) + quantity(ItemID.OIL_LANTERN_LIT) + quantity(ItemID.TOG_SAPPHIRE_LANTERN_LIT));
			descendToCamorraTomb();
			camorraProgress = 25;
		}

		private void descendToCamorraTomb()
		{
			assertEquals(SHAYZIEN_CRYPT, client.position);
			for (var floor : List.of(CRYPT_TOP_LADDER, CRYPT_STAIRS, CAMORRA_TOMB))
			{
				client.position = floor;
				assertTrue(DragonSlayerTwoProgress.inShayzienCrypt(client.position));
			}
		}

		void openTombAndCollectCamorraKey()
		{
			assertEquals(25, camorraProgress);
			assertEquals(CAMORRA_TOMB, client.position);
			assertTrue(freeSlots() >= 4); // The puzzle briefly needs space for all four busts.
			camorraProgress = 30;
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.DRAGONKIN_KEY_ZEAH, 1);
			updateBag();
			camorraProgress = 35;
		}

		void returnToMainlandAndFindCensus()
		{
			assertEquals(35, camorraProgress);
			assertEquals(CAMORRA_TOMB, client.position);
			var travel = observedTravel();
			var exit = CheckpointPlanner.travelLeg(client.position, RELDO, travel);
			assertNotNull(exit);
			assertEquals(SHAYZIEN_CRYPT, exit.arrival);
			client.position = SHAYZIEN_CRYPT;
			var boat = CheckpointPlanner.travelLeg(client.position, RELDO, travel);
			assertNotNull(boat);
			assertEquals(PORT_SARIM, boat.arrival);
			// An account that has already handed the census to Reldo needs the same crossing for Sarah.
			var boatToSarah = CheckpointPlanner.travelLeg(client.position, SARAH, travel);
			assertNotNull(boatToSarah);
			assertEquals(PORT_SARIM, boatToSarah.arrival);
			assertEquals(0, tristanProgress);
			openBankAt(VARROCK_BANK);
			withdraw(packFor(Stop.D2_SARAH), ItemID.AMULET_OF_GHOSTSPEAK, 1);
			client.bankOpen = false;
			client.position = RELDO;
			tristanProgress = 10;
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.DS2_TRISTAN_BOOK, 1);
			updateBag();
			tristanProgress = 15;
		}

		void reportCensusAndSpeakToSarah()
		{
			assertEquals(15, tristanProgress);
			assertEquals(RELDO, client.position);
			assertEquals(1, quantity(ItemID.DS2_TRISTAN_BOOK));
			assertTrue(packFor(Stop.D2_RELDO).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.DS2_TRISTAN_BOOK
				&& entry.getAction() == TripSupplies.Action.KEEP));
			inventory.remove(ItemID.DS2_TRISTAN_BOOK);
			tristanProgress = 25;
			assertEquals(2, journal.get(QuestHelperQuest.GHOSTS_AHOY.getId()));
			assertEquals(1, quantity(ItemID.AMULET_OF_GHOSTSPEAK));
			inventory.remove(ItemID.AMULET_OF_GHOSTSPEAK);
			if (earlyDragon) inventory.merge(ItemID.TWOCATS_AMULETOFCATSPEAK, 1, Integer::sum);
			client.worn = new Item[]{new Item(earlyDragon ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD, 1),
				new Item(ItemID.AMULET_OF_GHOSTSPEAK, 1),
				new Item(ItemID.DEATH_CLIMBINGBOOTS, 1)};
			updateBag();
			client.position = SARAH;
			tristanProgress = 35;
		}

		void makeAndActivateLocatorOrb()
		{
			assertEquals(35, tristanProgress);
			assertEquals(SARAH, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.ANIMAL_MAGNETISM.getId()));
			openBankAt(DRAYNOR_BANK);
			var pack = packFor(Stop.D2_AVA);
			withdraw(pack, ItemID.GLASSBLOWINGPIPE, 1);
			withdraw(pack, ItemID.DRAGONSTONE, 1);
			int bankedGlass = bankStock.getOrDefault(ItemID.MOLTEN_GLASS, 0);
			withdraw(pack, ItemID.MOLTEN_GLASS, 2);
			assertEquals(bankedGlass - 2, bankStock.getOrDefault(ItemID.MOLTEN_GLASS, 0));
			withdraw(packFor(Stop.D2_SWAMP), ItemID.SPADE, 1);
			client.bankOpen = false;
			client.position = AVA;
			tristanProgress = 40;
			assertEquals(1, quantity(ItemID.GLASSBLOWINGPIPE));
			assertEquals(1, quantity(ItemID.DRAGONSTONE));
			assertEquals(2, quantity(ItemID.MOLTEN_GLASS));
			inventory.remove(ItemID.DRAGONSTONE);
			inventory.remove(ItemID.MOLTEN_GLASS);
			inventory.put(ItemID.DS2_ORB_INERT, 1);
			updateBag();
			assertTrue(packFor(Stop.D2_AVA).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.DS2_ORB_INERT
				&& entry.getAction() == TripSupplies.Action.KEEP));
			inventory.remove(ItemID.DS2_ORB_INERT);
			inventory.put(ItemID.DS2_ORB, 1);
			updateBag();
			tristanProgress = 50;
		}

		void collectTristanKey()
		{
			assertEquals(50, tristanProgress);
			assertEquals(AVA, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.NATURE_SPIRIT.getId()));
			assertEquals(1, quantity(ItemID.DS2_ORB));
			assertEquals(1, quantity(ItemID.SPADE));
			var transit = CheckpointPlanner.travelLeg(client.position, MORT_MYRE_GATE, observedTravel());
			assertNotNull(transit);
			assertTrue(MorytaniaRoute.eastOfSalve(transit.arrival));
			assertEquals(0, transit.coins);
			client.position = MORT_MYRE_GATE;
			client.position = TRISTAN_DIG_SPOT; // The locator's signal selects this spot in the fixture.
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.DRAGONKIN_KEY_MORY, 1);
			updateBag();
			tristanProgress = 55;
		}

		private void openBankAt(WorldPoint bank)
		{
			client.position = bank;
			client.bankOpen = true;
			observeBank();
		}

		void prepareVorkathAndTakeBoat()
		{
			assertEquals(125, dragonStage);
			if (!earlyDragon) assertEquals(TRISTAN_DIG_SPOT, client.position);
			openBankAt(DRAYNOR_BANK);
			depositExcept(Set.of(ItemID.DRAGONKIN_KEY_ZEAH, ItemID.DRAGONKIN_KEY_MORY));
			withdraw(packFor(Stop.D2_TORFINN), ItemID.ANTIDRAGONBREATHSHIELD, 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			int arrows = earlyDragon ? 200 : 75;
			int spells = earlyDragon ? 4 : 1;
			withdrawCombatStock(dragonBolts(), arrows);
			withdrawCombatStock(earlyDragon ? ItemID._4DOSE2ANTIPOISON : ItemID.ANTIVENOM4, 1);
			withdrawCombatStock(dragonAntifire(), 1);
			withdrawCombatStock(ItemID.EARTHRUNE, 2 * spells);
			withdrawCombatStock(ItemID.CHAOSRUNE, spells);
			withdrawCombatStock(dragonFood(), earlyDragon ? 16 : 7);
			withdrawCombatStock(ItemID.AIRRUNE, 2 * spells);
			client.bankOpen = false;
			consume(ItemID.ANTIDRAGONBREATHSHIELD, 1);
			consume(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			consume(dragonBolts(), arrows);
			client.worn = new Item[]{new Item(ItemID.ANTIDRAGONBREATHSHIELD, 1), new Item(ItemID.XBOWS_CROSSBOW_RUNITE, 1),
				new Item(dragonBolts(), arrows)};
			updateBag();
			client.position = new WorldPoint(2658, 3666, 0);
			ungaelProgress = 10;
			client.position = TORFINN;
			var voyage = CheckpointPlanner.travelLeg(client.position, UNGAEL, observedTravel());
			assertNotNull(voyage);
			assertEquals(UNGAEL, voyage.arrival);
			client.position = UNGAEL;
			ungaelProgress = 20;
		}

		void defeatVorkathAndRestock()
		{
			assertEquals(20, ungaelProgress);
			assertEquals(UNGAEL, client.position);
			assertTrue(wearing(ItemID.ANTIDRAGONBREATHSHIELD));
			assertTrue(wearing(ItemID.XBOWS_CROSSBOW_RUNITE));
			assertTrue(wearing(dragonBolts()));
			assertEquals(1, quantity(earlyDragon ? ItemID._4DOSE2ANTIPOISON : ItemID.ANTIVENOM4));
			assertEquals(1, quantity(dragonAntifire()));
			int casts = earlyDragon ? 3 : 1;
			if (earlyDragon)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= 61);
				if (account.isIronman()) assertTrue(client.client.getRealSkillLevel(Skill.SLAYER) >= 55);
				assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 39);
				consume(dragonAntifire(), 1);
				inventory.merge(ItemID._2DOSE1ANTIDRAGON, 1, Integer::sum);
				consume(ItemID._4DOSE2ANTIPOISON, 1);
				inventory.merge(ItemID._2DOSE2ANTIPOISON, 1, Integer::sum);
				spendDragonBolts(116);
			}
			consume(dragonFood(), earlyDragon ? 11 : 3);
			consume(ItemID.AIRRUNE, 2 * casts);
			consume(ItemID.EARTHRUNE, 2 * casts);
			consume(ItemID.CHAOSRUNE, casts);
			ungaelProgress = 30;
			updateBag();
			var routeBack = CheckpointPlanner.travelLeg(client.position, TORFINN, observedTravel());
			assertNotNull(routeBack);
			assertEquals(TORFINN, routeBack.arrival);
			client.position = TORFINN;
		}

		private int dragonBolts()
		{
			if (!earlyDragon) return ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE;
			return account.isIronman() ? ItemID.SLAYER_BROAD_BOLT : ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED;
		}

		private int dragonFood()
		{
			return earlyDragon ? ItemID.SWORDFISH : ItemID.SHARK;
		}

		private int dragonAntifire()
		{
			return earlyDragon ? ItemID._3DOSE1ANTIDRAGON : ItemID._4DOSE4ANTIDRAGON;
		}

		private void spendDragonBolts(int count)
		{
			for (int slot = 0; slot < client.worn.length; slot++)
			{
				var item = client.worn[slot];
				if (item.getId() != dragonBolts()) continue;
				assertTrue(item.getQuantity() > count);
				client.worn[slot] = new Item(item.getId(), item.getQuantity() - count);
				return;
			}
			fail("No equipped ammunition for Dragon Slayer II");
		}

		private void loadDragonBolts(int count)
		{
			withdrawCombatStock(dragonBolts(), count);
			consume(dragonBolts(), count);
			for (int slot = 0; slot < client.worn.length; slot++)
			{
				var item = client.worn[slot];
				if (item.getId() != dragonBolts()) continue;
				client.worn[slot] = new Item(item.getId(), item.getQuantity() + count);
				return;
			}
			fail("No equipped ammunition stack to replenish");
		}

		void reenterUngaelAndSearchChest()
		{
			assertEquals(30, ungaelProgress);
			assertEquals(TORFINN, client.position);
			var voyage = CheckpointPlanner.travelLeg(client.position, new WorldPoint(2249, 4078, 0), observedTravel());
			assertNotNull(voyage);
			assertEquals(UNGAEL, voyage.arrival);
			client.position = UNGAEL_CHEST;
			assertTrue(freeSlots() >= 2);
			inventory.put(ItemID.DRAGONKIN_KEY_FREM, 1);
			inventory.put(ItemID.ANCIENT_CAVERN_KEY, 1);
			updateBag();
			ungaelProgress = 35;
		}

		void collectKharaziKey()
		{
			assertEquals(35, ungaelProgress);
			assertEquals(2, journal.get(QuestHelperQuest.LEGENDS_QUEST.getId()));
			openBankAt(SHILO_BANK);
			depositExcept(Set.of(ItemID.DRAGONKIN_KEY_ZEAH, ItemID.DRAGONKIN_KEY_MORY, ItemID.DRAGONKIN_KEY_FREM, ItemID.ANCIENT_CAVERN_KEY));
			var pack = packFor(Stop.D2_JUNGLE);
			if (client.client.getBoostedSkillLevel(Skill.AGILITY) < 79)
			{
				withdraw(pack, ItemID.RUNE_AXE, 1);
				withdraw(pack, ItemID.MACHETTE, 1);
			}
			else
			{
				assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 79);
				assertTrue(pack.withdrawals.isEmpty());
			}
			withdrawCombatStock(dragonFood(), 4);
			client.bankOpen = false;
			client.position = KHARAZI_MAZE;
			consume(dragonFood(), 1);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.DRAGONKIN_KEY_KARAM, 1);
			updateBag();
			kharaziProgress = 20;
			dragonStage = 130;
		}

		void learnPyreShipsAndForgeKey()
		{
			assertEquals(130, dragonStage);
			openBankAt(DRAYNOR_BANK);
			var lesson = packFor(Stop.D2_OTTO);
			withdraw(lesson, ItemID.SHORTBOW, 1);
			withdraw(lesson, ItemID.OAK_LOGS, 1);
			var forgePack = packFor(Stop.D2_FORGE_LIGHT);
			withdraw(forgePack, ItemID.BLOODRUNE, 3);
			withdraw(forgePack, ItemID.FIRERUNE, 21);
			withdraw(forgePack, ItemID.AIRRUNE, 15);
			withdraw(packFor(Stop.D2_FORGE), ItemID.HAMMER, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(2501, 3489, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.FIREMAKING) >= 35);
			consume(ItemID.OAK_LOGS, 1);
			completedFlags.add(VarbitID.BRUT_CRAFT_SHIP);
			assertEquals(1, quantity(ItemID.ANCIENT_CAVERN_KEY));
			client.position = MITHRIL_DOOR;
			for (int head : List.of(VarbitID.DS2_DRAGON_HEAD_WEST, VarbitID.DS2_DRAGON_HEAD_NORTH, VarbitID.DS2_DRAGON_HEAD_EAST))
			{
				consume(ItemID.BLOODRUNE, 1);
				consume(ItemID.FIRERUNE, 7);
				consume(ItemID.AIRRUNE, 5);
				completedFlags.add(head);
			}
			client.position = DRAGON_FORGE;
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 70);
			assertEquals(1, quantity(ItemID.HAMMER));
			for (int piece : List.of(ItemID.DRAGONKIN_KEY_ZEAH, ItemID.DRAGONKIN_KEY_MORY, ItemID.DRAGONKIN_KEY_FREM, ItemID.DRAGONKIN_KEY_KARAM))
				consume(piece, 1);
			inventory.put(ItemID.DRAGONKIN_KEY, 1);
			updateBag();
			dragonStage = 135;
		}

		void openVaultAndMeetDallas()
		{
			assertEquals(135, dragonStage);
			assertEquals(DRAGON_FORGE, client.position);
			var cavernExit = CheckpointPlanner.travelLeg(client.position, ROWBOAT, observedTravel());
			assertNotNull(cavernExit);
			assertEquals("Ancient Cavern exit", cavernExit.location);
			assertEquals(2, journal.get(QuestHelperQuest.BONE_VOYAGE.getId()));
			client.position = ROWBOAT;
			client.position = LITHKREN_LANDING;
			consume(ItemID.DRAGONKIN_KEY, 1);
			updateBag();
			client.position = LITHKREN_VAULT;
			dragonStage = 140;
		}

		void speakToBobAndRecruitCouncil()
		{
			assertEquals(140, dragonStage);
			assertEquals(LITHKREN_VAULT, client.position);
			dragonStage = 150;
			client.position = DALLAS_BENEATH_LITHKREN;
			dragonStage = 155;
			var exit = CheckpointPlanner.travelLeg(client.position, new WorldPoint(3222, 3473, 0), observedTravel());
			assertNotNull(exit);
			assertEquals(ROWBOAT, exit.arrival);
			client.position = new WorldPoint(3222, 3473, 0);
			dragonStage = 160;
			completedFlags.addAll(List.of(VarbitID.DS2_BRUNDT, VarbitID.DS2_AMIK, VarbitID.DS2_LATHAS));
			dragonStage = 161;
		}

		void finishCouncilAndBoardFleet()
		{
			assertEquals(161, dragonStage);
			assertEquals(new WorldPoint(3222, 3473, 0), client.position);
			dragonStage = 170;
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of());
			assertTrue(wearing(ItemID.ANTIDRAGONBREATHSHIELD));
			withdrawCombatStock(dragonAntifire(), 1);
			withdrawCombatStock(dragonFood(), earlyDragon ? 19 : 10);
			if (earlyDragon)
			{
				loadDragonBolts(200);
				withdrawCombatStock(ItemID.ECTOPHIAL, 1);
			}
			client.bankOpen = false;
			client.position = TORFINN;
			assertTrue(freeSlots() >= 4);
			client.position = REPAIR_SHIP;
			dragonStage = 175;
		}

		void repairShipAndReachFlagship()
		{
			assertEquals(175, dragonStage);
			assertEquals(REPAIR_SHIP, client.position);
			assertTrue(freeSlots() >= 4);
			dragonStage = 180;
			consume(dragonFood(), 2);
			updateBag();
			client.position = FLAGSHIP;
			dragonStage = 185;
		}

		void clearWavesAndDefeatGalvek() throws Exception
		{
			assertEquals(185, dragonStage);
			assertEquals(FLAGSHIP, client.position);
			assertTrue(wearing(ItemID.ANTIDRAGONBREATHSHIELD));
			assertEquals(1, quantity(dragonAntifire()));
			if (earlyDragon)
			{
				consume(dragonAntifire(), 1);
				inventory.merge(ItemID._1DOSE1ANTIDRAGON, 1, Integer::sum);
			}
			for (int wave : List.of(190, 195, 200))
			{
				consume(dragonFood(), earlyDragon ? 4 : 1);
				if (earlyDragon) spendDragonBolts(70);
				dragonStage = wave;
			}
			if (earlyDragon)
			{
				// The final wave checkpoint allows a fresh bank trip before facing Galvek.
				assertEquals(0, queuedIndex(observe(), Stop.D2_GALVEK));
				assertEquals(2, journal.get(QuestHelperQuest.GHOSTS_AHOY.getId()));
				assertEquals(1, quantity(ItemID.ECTOPHIAL));
				client.position = new WorldPoint(3660, 3522, 0); // The teleport refills at the Ectofuntus.
				openBankAt(VARROCK_BANK);
				depositExcept(Set.of());
				loadDragonBolts(300);
				withdrawCombatStock(dragonFood(), 21);
				withdrawCombatStock(dragonAntifire(), 1);
				withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 2);
				withdrawCombatStock(ItemID.ECTOPHIAL, 1);
				client.bankOpen = false;
				client.position = TORFINN;
				assertTrue(queuedIndex(observe(), Stop.D2_GALVEK) >= 0);
				client.position = FLAGSHIP;
				consume(dragonAntifire(), 1);
				inventory.merge(ItemID._1DOSE1ANTIDRAGON, 1, Integer::sum);
				consume(ItemID._3DOSEPRAYERRESTORE, 1);
				inventory.merge(ItemID._1DOSEPRAYERRESTORE, 1, Integer::sum);
				for (int shots : List.of(55, 65, 65, 80))
				{
					spendDragonBolts(shots);
					consume(dragonFood(), 4);
				}
			}
			else consume(ItemID.SHARK, 3);
			updateBag();
			client.position = earlyDragon ? new WorldPoint(2919, 3559, 0) : TORFINN;
			dragonStage = 205;
		}

		void finishDragonSlayerTwo()
		{
			assertEquals(205, dragonStage);
			assertEquals(0, journal.get(DRAGON_SLAYER_II.getId()));
			client.position = ALEC_KINCADE;
			journal.put(DRAGON_SLAYER_II.getId(), 2);
			Map.of(Skill.SMITHING, 80_000, Skill.MINING, 60_000, Skill.AGILITY, 50_000, Skill.THIEVING, 50_000)
				.forEach((skill, reward) -> client.xp.put(skill, client.observedXp(skill) + reward));
			pendingPoints = 5;
		}

		void observePointReward()
		{
			assertEquals(5, pendingPoints);
			points += pendingPoints;
			pendingPoints = 0;
		}

		void obtainScryingOrb()
		{
			assertEquals(205, points);
			assertEquals(ALEC_KINCADE, client.position);
			assertEquals(2, journal.get(QuestHelperQuest.RUNE_MYSTERIES.getId()));
			assertEquals(2, journal.get(THE_CORSAIR_CURSE.getId()));
			var crossing = CheckpointPlanner.travelLeg(client.position, WILDERNESS_MAGE, observedTravel());
			assertNotNull(crossing);
			assertEquals(new WorldPoint(2910, 3226, 0), crossing.arrival);
			assertEquals(0, crossing.coins);
			openBankAt(DRAYNOR_BANK);
			depositExcept(Set.of());
			for (var item : client.worn) bankStock.merge(item.getId(), item.getQuantity(), Integer::sum);
			client.worn = new Item[0];
			observeBank();
			client.bankOpen = false;
			client.position = WILDERNESS_MAGE;
			abyssProgress = 1;
			journal.put(ENTER_THE_ABYSS.getId(), 0);
			client.position = VARROCK_MAGE;
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.SCRYING_ORB_EMPTY, 1);
			updateBag();
			abyssProgress = 2;
		}

		void takeFirstTwoReadings()
		{
			recordEssenceReading(new WorldPoint(3253, 3401, 0), VarbitID.RCU_ESSENCESPOT_AUBURY);
			if (account.isIronman())
			{
				assertEquals(2, journal.get(QuestHelperQuest.THE_GRAND_TREE.getId()));
				recordEssenceReading(new WorldPoint(2407, 9816, 0), VarbitID.RCU_ESSENCESPOT_BRIMSTAIL);
			}
			else recordEssenceReading(WIZARDS_TOWER, VarbitID.RCU_ESSENCESPOT_WIZARDSTOWER);
		}

		private void recordEssenceReading(WorldPoint wizard, int reading)
		{
			assertEquals(2, abyssProgress);
			assertEquals(1, quantity(ItemID.SCRYING_ORB_EMPTY));
			client.position = wizard;
			assertTrue(completedFlags.add(reading), "A scrying source counts only once");
		}

		void takeFinalReadingAndHandInOrb()
		{
			if (account.isIronman()) recordEssenceReading(WIZARDS_TOWER, VarbitID.RCU_ESSENCESPOT_WIZARDSTOWER);
			else recordEssenceReading(new WorldPoint(2684, 3323, 0), VarbitID.RCU_ESSENCESPOT_CROMPERTY);
			assertEquals(3, java.util.stream.IntStream.of(VarbitID.RCU_ESSENCESPOT_AUBURY, VarbitID.RCU_ESSENCESPOT_WIZARDSTOWER,
				VarbitID.RCU_ESSENCESPOT_CROMPERTY, VarbitID.RCU_ESSENCESPOT_BRIMSTAIL).filter(completedFlags::contains).count());
			consume(ItemID.SCRYING_ORB_EMPTY, 1);
			inventory.put(ItemID.SCRYING_ORB_FULL, 1);
			updateBag();
			client.position = VARROCK_MAGE;
			assertEquals(1, quantity(ItemID.SCRYING_ORB_FULL));
			assertTrue(freeSlots() >= 2);
			consume(ItemID.SCRYING_ORB_FULL, 1);
			inventory.put(ItemID.RCU_POUCH_SMALL, 1);
			inventory.put(ItemID.RCU_INSTRUCTION_BOOK, 1);
			updateBag();
			abyssProgress = 3;
			journal.put(ENTER_THE_ABYSS.getId(), 2);
			client.xp.merge(Skill.RUNECRAFT, 1_000, Integer::sum);
		}

		void prepareForTempleAbyss()
		{
			assertEquals(2, journal.get(ENTER_THE_ABYSS.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.RUNECRAFT) >= 10);
			client.position = PERSTEN;
			journal.put(TEMPLE_OF_THE_EYE.getId(), 0);
			inventory.put(ItemID.TOTE_AMULET, 1);
			updateBag();
			templeProgress = 15;
			client.position = new WorldPoint(3270, 3411, 0);
			inventory.put(ItemID.TOTE_CUP_OF_TEA_STRONG, 1);
			updateBag();
			openBankAt(VARROCK_BANK);
			if (account.isIronman()) depositExcept(Set.of(ItemID.TOTE_AMULET));
			var pack = TripSupplies.runecraftPack(snapshots(), Stop.TEMPLE_TEA, templeProgress);
			withdraw(pack, ItemID.BUCKET_WATER, 1);
			if (account.isIronman()) withdraw(pack, ItemID.TOTE_CUP_OF_TEA_STRONG, 1);
			client.bankOpen = false;
			client.position = VARROCK_MAGE;
			assertEquals(1, quantity(ItemID.TOTE_AMULET));
			consume(ItemID.TOTE_CUP_OF_TEA_STRONG, 1);
			updateBag();
			templeProgress = 25;
		}

		void enterTempleAbyssAndFindIncantation()
		{
			assertEquals(25, templeProgress);
			assertEquals(VARROCK_MAGE, client.position);
			assertEquals(VARROCK_MAGE, RunecraftRoute.observe(client.client).abyssApproach(client.position));
			assertTrue(completedFlags.add(VarbitID.TOTE_ABYSS_TELEPORT_USED));
			client.position = INNER_ABYSS;
			if (account.isIronman())
			{
				// Leave voluntarily before waking the Dark Mage and return by the regular entrance.
				client.position = VARROCK_MAGE;
				assertEquals(WILDERNESS_MAGE, RunecraftRoute.observe(client.client).abyssApproach(client.position));
				assertEquals(2, journal.get(ENTER_THE_ABYSS.getId()));
				client.position = WILDERNESS_MAGE;
				client.position = INNER_ABYSS;
			}
			assertNull(RunecraftRoute.observe(client.client).abyssApproach(client.position));
			assertEquals(1, quantity(ItemID.TOTE_AMULET));
			consume(ItemID.BUCKET_WATER, 1);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.TOTE_INCANTATION, 1);
			updateBag();
			templeProgress = 45;
		}

		void returnToPerstenAndReachTemple()
		{
			assertEquals(45, templeProgress);
			assertEquals(INNER_ABYSS, client.position);
			assertEquals(1, quantity(ItemID.TOTE_AMULET));
			assertEquals(1, quantity(ItemID.TOTE_INCANTATION));
			client.position = PERSTEN;
			templeProgress = 60;
			assertTrue(completedFlags.add(VarbitID.TOTE_TOWER_TELEPORT_USED));
			client.position = WIZARDS_TOWER;
			consume(ItemID.TOTE_INCANTATION, 1);
			updateBag();
			client.position = RIFT_LOBBY;
			templeProgress = 115;
		}

		void completeRiftTutorial()
		{
			assertEquals(115, templeProgress);
			assertEquals(RIFT_LOBBY, client.position);
			assertTrue(freeSlots() >= 8);
			client.xp.merge(Skill.RUNECRAFT, 4_210, Integer::sum);
			client.position = WIZARDS_TOWER;
			templeProgress = 125;
		}

		void finishTemple()
		{
			assertEquals(125, templeProgress);
			assertEquals(WIZARDS_TOWER, client.position);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.RCU_POUCH_MEDIUM, 1);
			updateBag();
			journal.put(TEMPLE_OF_THE_EYE.getId(), 2);
			client.xp.merge(Skill.RUNECRAFT, 5_000, Integer::sum);
			points++;
			// This Ironman snapshot observes a catalytic talisman from a later Rewards Guardian pull.
			// Death talisman drops are still locked by Mourning's End Part II at this point.
			if (account.isIronman()) bankStock.put(ItemID.CATALYTIC_TALISMAN, 1);
		}

		void startGardenAndReadFirstTablet()
		{
			assertEquals(206, points);
			assertTrue(client.client.getRealSkillLevel(Skill.FARMING) >= 20);
			assertEquals(2, journal.get(QuestHelperQuest.CLIENT_OF_KOUREND.getId()));
			var ship = CheckpointPlanner.travelLeg(PORT_SARIM, new WorldPoint(1314, 3470, 0), observedTravel());
			assertNotNull(ship);
			assertEquals(PORT_SARIM, ship.departure);
			assertEquals(0, ship.coins);
			client.position = new WorldPoint(1314, 3470, 0);
			assertTrue(freeSlots() >= 4);
			inventory.put(ItemID.TGOD_JOURNAL, 1);
			inventory.put(ItemID.SECATEURS, 1);
			journal.put(THE_GARDEN_OF_DEATH.getId(), 0);
			client.position = new WorldPoint(1306, 9885, 0);
			inventory.put(ItemID.TGOD_TABLET_1, 1);
			inventory.put(ItemID.TGOD_TRANSLATIONS, 1);
			updateBag();
			gardenProgress = 16;
		}

		void translateMolchTablet()
		{
			assertEquals(16, gardenProgress);
			assertEquals(1, quantity(ItemID.SECATEURS));
			assertEquals(1, quantity(ItemID.TGOD_TRANSLATIONS));
			client.position = new WorldPoint(1369, 3641, 0);
			client.position = new WorldPoint(1375, 10024, 0);
			gardenProgress = 22;
			client.position = new WorldPoint(1373, 10014, 0);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.TGOD_TABLET_2, 1);
			updateBag();
			gardenProgress = 30;
			client.position = new WorldPoint(1369, 3641, 0);
		}

		void translateShrineAndMorraTablets()
		{
			assertEquals(30, gardenProgress);
			assertEquals(new WorldPoint(1369, 3641, 0), client.position);
			assertEquals(1, quantity(ItemID.TGOD_TRANSLATIONS));
			client.position = new WorldPoint(1311, 10018, 0);
			assertTrue(freeSlots() >= 3);
			inventory.put(ItemID.TGOD_TABLET_3, 1);
			gardenProgress = 40;
			client.position = new WorldPoint(1440, 9816, 0);
			inventory.put(ItemID.TGOD_TABLET_4, 1);
			inventory.put(ItemID.TGOD_FINAL_NOTE, 1);
			updateBag();
			gardenProgress = 50;
		}

		void finishGarden()
		{
			assertEquals(50, gardenProgress);
			assertEquals(1, quantity(ItemID.TGOD_FINAL_NOTE));
			journal.put(THE_GARDEN_OF_DEATH.getId(), 2);
			client.xp.put(Skill.FARMING, client.observedXp(Skill.FARMING) + 10_000);
			points++;
		}

		void startTouristTrapAndEnterMine()
		{
			assertEquals(207, points);
			assertEquals(1, journal.getOrDefault(THE_TOURIST_TRAP.getId(), 1));
			openBankAt(new WorldPoint(3270, 3167, 0));
			depositExcept(Set.of());
			// Both snapshots include ordinary Shantay supplies and materials from earlier play.
			var outfit = List.of(ItemID.DESERT_SHIRT, ItemID.DESERT_ROBE, ItemID.DESERT_BOOTS);
			outfit.forEach(piece -> bankStock.put(piece, 1));
			bankStock.put(ItemID.WATER_SKIN4, 2);
			bankStock.put(ItemID.SHANTAY_PASS, 1);
			bankStock.put(ItemID.BRONZE_BAR, 3);
			bankStock.put(ItemID.FEATHER, 30);
			bankStock.putIfAbsent(ItemID.HAMMER, 1);
			bankStock.putIfAbsent(ItemID.RUNE_SWORD, 1);
			observeBank();
			var start = packFor(Stop.TOUR_START);
			for (int piece : outfit) withdraw(start, piece, 1);
			withdraw(start, ItemID.WATER_SKIN4, 2);
			var smith = packFor(Stop.TOUR_REPORT_PLANS);
			withdraw(smith, ItemID.BRONZE_BAR, 3);
			withdraw(smith, ItemID.FEATHER, 30);
			withdraw(smith, ItemID.HAMMER, 1);
			withdrawCombatStock(ItemID.SHANTAY_PASS, 1);
			withdrawCombatStock(ItemID.RUNE_SWORD, 1);
			client.bankOpen = false;
			consume(ItemID.SHANTAY_PASS, 1);
			client.position = IRENA;
			journal.put(THE_TOURIST_TRAP.getId(), 0);
			touristProgress = 1;
			client.position = new WorldPoint(3271, 3029, 0);
			assertEquals(1, quantity(ItemID.RUNE_SWORD));
			assertTrue(freeSlots() >= 1);
			inventory.put(ItemID.METAL_KEY, 1);
			touristProgress = 4;
			client.worn = new Item[0]; // Approach the camp gate with combat gear stowed.
			assertEquals(1, quantity(ItemID.METAL_KEY));
			client.position = new WorldPoint(3302, 3027, 0);
			for (int piece : outfit) consume(piece, 1);
			client.worn = new Item[]{new Item(ItemID.SLAVE_SHIRT, 1), new Item(ItemID.SLAVE_ROBE, 1),
				new Item(ItemID.SLAVE_BOOTS, 1)};
			assertTrue(wearing(ItemID.SLAVE_SHIRT) && wearing(ItemID.SLAVE_ROBE) && wearing(ItemID.SLAVE_BOOTS));
			client.position = new WorldPoint(3278, 9415, 0);
			touristProgress = 10;
			updateBag();
		}

		void retrieveTechnicalPlans()
		{
			assertEquals(10, touristProgress);
			assertEquals(1, quantity(ItemID.METAL_KEY));
			client.position = new WorldPoint(3171, 3028, 0);
			inventory.put(ItemID.THBEDOBINKEY, 1);
			touristProgress = 11;
			client.position = new WorldPoint(3292, 3033, 1);
			assertEquals(1, quantity(ItemID.THBEDOBINKEY));
			assertTrue(freeSlots() >= 1);
			inventory.put(ItemID.THCAPTPLANS, 1);
			touristProgress = 12;
			updateBag();
			client.position = new WorldPoint(3171, 3028, 0);
			touristProgress = 13;
		}

		void makePrototypeAndOpenDeepMine()
		{
			assertEquals(13, touristProgress);
			assertEquals(1, quantity(ItemID.THCAPTPLANS));
			assertEquals(1, quantity(ItemID.HAMMER));
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 20);
			client.position = new WorldPoint(3171, 3048, 0);
			consume(ItemID.BRONZE_BAR, 1);
			inventory.put(ItemID.THPROTODARTTIP, 1);
			touristProgress = 14;
			assertTrue(client.client.getRealSkillLevel(Skill.FLETCHING) >= 10);
			consume(ItemID.FEATHER, 10);
			consume(ItemID.THPROTODARTTIP, 1);
			inventory.put(ItemID.THPROTODART, 1);
			touristProgress = 15;
			client.position = new WorldPoint(3171, 3028, 0);
			consume(ItemID.THPROTODART, 1);
			inventory.put(ItemID.TENTIPINEAPPLE, 1);
			touristProgress = 16;
			assertEquals(1, quantity(ItemID.METAL_KEY));
			assertTrue(wearing(ItemID.SLAVE_SHIRT) && wearing(ItemID.SLAVE_ROBE) && wearing(ItemID.SLAVE_BOOTS));
			client.position = new WorldPoint(3278, 9415, 0);
			consume(ItemID.TENTIPINEAPPLE, 1);
			touristProgress = 17;
			client.position = new WorldPoint(3303, 9418, 0);
			updateBag();
		}

		void sendAnaAcrossTheMine()
		{
			assertEquals(17, touristProgress);
			assertEquals(new WorldPoint(3303, 9418, 0), client.position);
			assertTrue(freeSlots() >= 1);
			inventory.put(ItemID.THMINEBARREL_EMPTY, 1);
			client.position = new WorldPoint(3297, 9464, 0);
			consume(ItemID.THMINEBARREL_EMPTY, 1);
			inventory.put(ItemID.THANAINABARREL, 1);
			client.position = new WorldPoint(3318, 9430, 0);
			consume(ItemID.THANAINABARREL, 1);
			assertTrue(completedFlags.add(VarbitID.TOURTRAP_QIP_ANA_STATE));
			touristProgress = 19;
			updateBag();
		}

		void raiseBarrelAndEscape()
		{
			assertEquals(19, touristProgress);
			assertTrue(completedFlags.remove(VarbitID.TOURTRAP_QIP_ANA_STATE));
			client.position = new WorldPoint(3303, 9418, 0);
			assertTrue(freeSlots() >= 1);
			inventory.put(ItemID.THANAINABARREL, 1);
			client.position = new WorldPoint(3292, 9423, 0);
			consume(ItemID.THANAINABARREL, 1);
			touristProgress = 22;
			client.position = new WorldPoint(3279, 3018, 0);
			assertTrue(completedFlags.add(VarbitID.TOURTRAP_QIP_ANA_WINCHSIDE_BARREL));
			assertTrue(completedFlags.remove(VarbitID.TOURTRAP_QIP_ANA_WINCHSIDE_BARREL));
			inventory.put(ItemID.THANAINABARREL, 1);
			client.position = new WorldPoint(3288, 3024, 0);
			consume(ItemID.THANAINABARREL, 1);
			assertTrue(completedFlags.add(VarbitID.TOURTRAP_QIP_FLATBACK_CART_ANA));
			// The driver accepts the jokes and takes the cart out without a bribe.
			assertTrue(completedFlags.remove(VarbitID.TOURTRAP_QIP_FLATBACK_CART_ANA));
			assertTrue(completedFlags.add(VarbitID.TOURTRAP_ANA_VISIBLE_SHANTY_PASS));
			client.position = IRENA;
			touristProgress = 27;
			updateBag();
		}

		void claimFirstTouristReward()
		{
			assertEquals(IRENA, client.position);
			assertEquals(27, touristProgress);
			assertTrue(completedFlags.contains(VarbitID.TOURTRAP_ANA_VISIBLE_SHANTY_PASS));
			client.xp.put(Skill.THIEVING, client.observedXp(Skill.THIEVING) + 4_650);
			touristProgress = 28;
		}

		void finishTouristTrap()
		{
			assertEquals(28, touristProgress);
			assertEquals(IRENA, client.position);
			client.xp.put(Skill.THIEVING, client.observedXp(Skill.THIEVING) + 4_650);
			journal.put(THE_TOURIST_TRAP.getId(), 2);
			points += 2;
		}

		void startIkovAndRecoverBoots()
		{
			assertEquals(1, journal.getOrDefault(TEMPLE_OF_IKOV.getId(), 1));
			assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= 40);
			assertTrue(client.client.getRealSkillLevel(Skill.THIEVING) >= 42);
			client.position = new WorldPoint(2573, 3321, 0);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.IKOV_PENDANTOFLUCIEN, 1);
			journal.put(TEMPLE_OF_IKOV.getId(), 0);
			ikovProgress = 10;
			openBankAt(new WorldPoint(2655, 3283, 0));
			depositExcept(Set.of(ItemID.IKOV_PENDANTOFLUCIEN));
			var boots = packFor(Stop.IKOV_BOOTS);
			int light = boots.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& entry.getName().equals("lit light source")).findFirst().orElseThrow().getItemId();
			withdraw(boots, light, 1);
			withdraw(boots, ItemID.KNIFE, 1);
			var combat = packFor(Stop.IKOV_ARROWS);
			var weapon = combat.entries.stream().filter(entry -> entry.getName().equals("thrown weapon ammunition")
				|| entry.getName().equals("bow that fires ice arrows")).findFirst().orElseThrow();
			var missingWeapon = combat.entries.stream().filter(entry -> entry.getItemId() == weapon.getItemId()
				&& (entry.getAction() == TripSupplies.Action.OBTAIN || entry.getAction() == TripSupplies.Action.BUY)).findFirst();
			if (missingWeapon.isPresent())
			{
				var missing = missingWeapon.orElseThrow();
				assertEquals(account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY, missing.getAction());
				assertEquals("", missing.getDetail());
				// Observe a stock change after the player fulfils the packing shortfall.
				bankStock.merge(missing.getItemId(), missing.getQuantity(), Integer::sum);
				observeBank();
				combat = packFor(Stop.IKOV_ARROWS);
			}
			ikovWeapon = weapon.getItemId();
			boolean thrown = weapon.getName().equals("thrown weapon ammunition");
			ikovWeaponQuantity = thrown ? IkovProgress.THROWN_AMMO_TARGET : 1;
			ikovArrowQuantity = thrown ? 1 : 20;
			withdraw(combat, ikovWeapon, ikovWeaponQuantity);
			client.bankOpen = false;
			consume(ItemID.IKOV_PENDANTOFLUCIEN, 1);
			client.worn = new Item[]{new Item(ItemID.IKOV_PENDANTOFLUCIEN, 1)};
			client.position = new WorldPoint(2639, 9764, 0);
			assertEquals(1, quantity(ItemID.KNIFE));
			assertEquals(1, quantity(light));
			assertTrue(freeSlots() > 0);
			client.worn = new Item[]{new Item(ItemID.IKOV_PENDANTOFLUCIEN, 1), new Item(ItemID.IKOV_BOOTSOFLIGHTNESS, 1)};
			measuredWeight = -1;
			updateBag();
		}

		void crossBridgeAndCollectIceArrows()
		{
			assertEquals(10, ikovProgress);
			assertTrue(wearing(ItemID.IKOV_PENDANTOFLUCIEN) && wearing(ItemID.IKOV_BOOTSOFLIGHTNESS));
			assertTrue(client.client.getWeight() < 0);
			assertTrue(freeSlots() > 0);
			client.position = new WorldPoint(2637, 9819, 0);
			inventory.put(ItemID.IKOV_LEVER, 1);
			client.position = new WorldPoint(2671, 9804, 0);
			consume(ItemID.IKOV_LEVER, 1);
			client.position = new WorldPoint(2662, 9799, 0);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.ICE_ARROW, ikovArrowQuantity);
			updateBag();
		}

		void disarmLeverAndDefeatFireWarrior()
		{
			assertEquals(10, ikovProgress);
			assertTrue(client.client.getRealSkillLevel(Skill.THIEVING) >= 42);
			client.position = new WorldPoint(2665, 9855, 0);
			ikovProgress = 20;
			consume(ikovWeapon, ikovWeaponQuantity);
			consume(ItemID.ICE_ARROW, ikovArrowQuantity);
			client.worn = new Item[]{new Item(ItemID.IKOV_PENDANTOFLUCIEN, 1), new Item(ItemID.IKOV_BOOTSOFLIGHTNESS, 1),
				new Item(ikovWeapon, ikovWeaponQuantity), new Item(ItemID.ICE_ARROW, ikovArrowQuantity)};
			ikovProgress = 30;
			client.position = new WorldPoint(2646, 9866, 0);
			assertTrue(wearing(ikovWeapon) && wearing(ItemID.ICE_ARROW));
			spendIkovShots(ikovArrowQuantity > 1 ? 8 : 30);
			client.worn[2] = new Item(ikovWeapon, ikovWeaponQuantity);
			client.worn[3] = new Item(ItemID.ICE_ARROW, ikovArrowQuantity);
			ikovProgress = 40;
			updateBag();
		}

		private void spendIkovShots(int shots)
		{
			if (ikovArrowQuantity > 1)
			{
				assertTrue(ikovArrowQuantity > shots);
				ikovArrowQuantity -= shots;
			}
			else
			{
				assertTrue(ikovWeaponQuantity > shots);
				ikovWeaponQuantity -= shots;
			}
		}

		void payWineldaAndChooseGuardians()
		{
			assertEquals(40, ikovProgress);
			assertTrue(wearing(ItemID.IKOV_PENDANTOFLUCIEN));
			openBankAt(new WorldPoint(2655, 3283, 0));
			depositExcept(Set.of());
			var winelda = packFor(Stop.IKOV_WINELDA);
			int roots = bankStock.getOrDefault(ItemID.LIMPWURT_ROOT, 0);
			if (roots < 20)
			{
				assertTrue(winelda.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LIMPWURT_ROOT
					&& entry.getQuantity() == 20 - roots && entry.getDetail().isEmpty()
					&& entry.getAction() == (account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)));
				bankStock.put(ItemID.LIMPWURT_ROOT, 20);
				observeBank();
				winelda = packFor(Stop.IKOV_WINELDA);
			}
			withdraw(winelda, ItemID.LIMPWURT_ROOT, 20);
			assertEquals(Math.max(0, roots - 20), bankStock.getOrDefault(ItemID.LIMPWURT_ROOT, 0));
			client.bankOpen = false;
			client.position = new WorldPoint(2655, 9876, 0);
			consume(ItemID.LIMPWURT_ROOT, 20);
			ikovProgress = 60;
			client.position = new WorldPoint(2628, 9859, 0);
			assertTrue(freeSlots() >= 3);
			inventory.put(ItemID.IKOV_SHINYKEY, 1);
			client.position = new WorldPoint(2643, 9897, 0);
			client.worn = new Item[]{new Item(ItemID.IKOV_BOOTSOFLIGHTNESS, 1),
				new Item(ikovWeapon, ikovWeaponQuantity), new Item(ItemID.ICE_ARROW, ikovArrowQuantity)};
			inventory.put(ItemID.IKOV_PENDANTOFLUCIEN, 1);
			inventory.put(ItemID.IKOV_PENDANTOFARMARDYL, 1);
			ikovProgress = 70;
			updateBag();
		}

		void defeatLucien()
		{
			assertEquals(70, ikovProgress);
			assertEquals(1, quantity(ItemID.IKOV_SHINYKEY));
			client.position = new WorldPoint(2659, 3492, 0);
			client.position = new WorldPoint(3122, 3484, 0);
			consume(ItemID.IKOV_PENDANTOFARMARDYL, 1);
			spendIkovShots(4);
			client.worn = new Item[]{new Item(ItemID.IKOV_PENDANTOFARMARDYL, 1), new Item(ikovWeapon, ikovWeaponQuantity),
				new Item(ItemID.IKOV_BOOTSOFLIGHTNESS, 1), new Item(ItemID.ICE_ARROW, ikovArrowQuantity)};
			journal.put(TEMPLE_OF_IKOV.getId(), 2);
			client.xp.put(Skill.RANGED, client.observedXp(Skill.RANGED) + 10_500);
			client.xp.put(Skill.FLETCHING, client.observedXp(Skill.FLETCHING) + 8_000);
			points++;
			updateBag();
		}

		void startDesertTreasure()
		{
			assertEquals(210, points);
			assertTrue(magicLevel() >= 50);
			openBankAt(SHANTAY_BANK);
			depositExcept(Set.of());
			// Stock already owned before this leg. Neither replay acquires supplies at the Grand Exchange.
			bankStock.put(ItemID.SHANTAY_PASS, account.isIronman() ? 3 : 2);
			bankStock.put(ItemID.WATER_SKIN4, 2);
			bankStock.put(ItemID.COINS, 880 + BARCRAWL_BUDGET);
			bankStock.put(ItemID.LOBSTER, 28);
			bankStock.merge(ItemID.STEEL_BAR, 6, Integer::sum);
			bankStock.putAll(Map.of(ItemID.MAGIC_LOGS, 13, ItemID.MOLTEN_GLASS, 6,
				ItemID.ASHES, 1, ItemID.CHARCOAL, 1, ItemID.BLOODRUNE, 1, ItemID.BONES, 1));
			observeBank();
			takeShantayPass(Stop.DT1_START);
			assertTrue(freeSlots() > 0);
			journal.put(DESERT_TREASURE.getId(), 0);
			desertTreasureStage = 1;
			inventory.put(ItemID.FOUR_DIAMONDS_ETCHINGS, 1);
			updateBag();
		}

		private void takeShantayPass(Stop stop)
		{
			var pack = packFor(stop);
			withdraw(pack, ItemID.SHANTAY_PASS, 1);
			withdraw(pack, ItemID.WATER_SKIN4, 1);
			client.bankOpen = false;
			consume(ItemID.SHANTAY_PASS, 1);
			client.position = stop.destination;
			updateBag();
		}

		void loseEtchings()
		{
			consume(ItemID.FOUR_DIAMONDS_ETCHINGS, 1);
			openBankAt(SHANTAY_BANK);
			depositExcept(Set.of());
		}

		void recoverEtchings()
		{
			takeShantayPass(Stop.DT1_ETCHINGS);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.FOUR_DIAMONDS_ETCHINGS, 1);
			updateBag();
		}

		void giveTerryEtchings()
		{
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of(ItemID.FOUR_DIAMONDS_ETCHINGS));
			withdrawCombatStock(ItemID.LOBSTER, 27);
			client.bankOpen = false;
			client.position = Stop.DT1_EXPERT.destination;
			assertEquals(0, freeSlots());
			assertEquals(0, packFor(Stop.DT1_EXPERT).deposit);
			consume(ItemID.FOUR_DIAMONDS_ETCHINGS, 1);
			desertTreasureStage = 2;
			updateBag();
		}

		void returnToTerryWithFullBackpack()
		{
			openBankAt(VARROCK_BANK);
			withdrawCombatStock(ItemID.LOBSTER, 1);
			client.bankOpen = false;
			client.position = Stop.DT1_EXPERT.destination;
			assertEquals(0, freeSlots());
		}

		void collectTranslation()
		{
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of());
			client.bankOpen = false;
			client.position = Stop.DT1_EXPERT.destination;
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.FOUR_DIAMONDS_TRANSLATION_PRIMER, 1);
			desertTreasureStage = 4;
			updateBag();
		}

		void agreeToHelpAndAskAboutDiamonds()
		{
			openBankAt(SHANTAY_BANK);
			withdraw(packFor(Stop.DT1_TAVERN), ItemID.COINS, 650);
			var pack = packFor(Stop.DT1_MATERIALS);
			MIRROR_NOTES.forEach((item, note) -> withdraw(pack, item, item == ItemID.MAGIC_LOGS ? 12 : 6, note));
			for (int item : List.of(ItemID.ASHES, ItemID.CHARCOAL, ItemID.BLOODRUNE, ItemID.BONES))
				withdraw(pack, item, 1);
			takeShantayPass(Stop.DT1_TRANSLATION);
			consume(ItemID.FOUR_DIAMONDS_TRANSLATION_PRIMER, 1);
			desertTreasureStage = 6;
			client.position = Stop.DT1_TAVERN.destination;
			consume(ItemID.COINS, 650);
			desertTreasureStage = 8;
			updateBag();
		}

		void giveEblisFirstMaterials()
		{
			assertEquals(8, desertTreasureStage);
			client.position = Stop.DT1_EBLIS.destination;
			desertTreasureStage = 9;
			consume(ItemID.Cert.MAGIC_LOGS, 7);
			consume(ItemID.Cert.STEEL_BAR, 6);
			mirrorLogs = 7;
			mirrorBars = 6;
			updateBag();
		}

		void giveEblisRemainingMaterials()
		{
			var pack = packFor(Stop.DT1_MATERIALS);
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MAGIC_LOGS
				&& entry.getAction() == TripSupplies.Action.KEEP && entry.getQuantity() == 5));
			assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.STEEL_BAR));
			assertTrue(pack.entries.stream().noneMatch(entry -> entry.getAction() == TripSupplies.Action.BUY
				|| entry.getAction() == TripSupplies.Action.OBTAIN));
			for (int item : List.of(ItemID.Cert.MOLTEN_GLASS, ItemID.ASHES, ItemID.CHARCOAL, ItemID.BLOODRUNE, ItemID.BONES))
				consume(item, item == ItemID.Cert.MOLTEN_GLASS ? 6 : 1);
			consume(ItemID.Cert.MAGIC_LOGS, 5);
			mirrorLogs = 12;
			desertTreasureStage = 10;
			updateBag();
		}

		void askEblisAboutMirrorLocations()
		{
			assertEquals(10, desertTreasureStage);
			client.position = Stop.DT1_MIRRORS.destination;
			desertTreasureStage = 11;
		}

		void prepareSmokeDungeon() throws Exception
		{
			assertEquals(11, desertTreasureStage);
			assertTrue(magicLevel() >= 65);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			openBankAt(SHANTAY_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			int mask = account.isIronman() ? ItemID.GASMASK : ItemID.SLAYER_FACEMASK;
			if (account.isIronman()) assertEquals(2, journal.get(QuestHelperQuest.PLAGUE_CITY.getId()));
			else assertTrue(client.client.getRealSkillLevel(Skill.SLAYER) >= 10);
			// Previously acquired supplies are available in these mid-game banks.
			bankStock.putAll(Map.of(mask, 1, ItemID.SHANTAY_PASS, 3, ItemID.TINDERBOX, 1, ItemID._4DOSE2ENERGY, 1,
				ItemID.AIRRUNE, 400, ItemID.WATERRUNE, 168, ItemID.BLOODRUNE, 80, ItemID._4DOSEPRAYERRESTORE, 3));
			observeBank();
			var entry = packFor(Stop.DT1_SMOKE_ENTRY);
			withdraw(entry, mask, 1);
			withdraw(entry, ItemID.TINDERBOX, 1);
			withdrawCombatStock(ItemID._4DOSE2ENERGY, 1);
			withdrawCombatStock(ItemID.AIRRUNE, 120);
			withdrawCombatStock(ItemID.WATERRUNE, 168);
			withdrawCombatStock(ItemID.BLOODRUNE, 24);
			withdrawCombatStock(ItemID._4DOSEPRAYERRESTORE, 1);
			withdrawCombatStock(ItemID.LOBSTER, 4);
			consume(mask, 1);
			client.worn = new Item[]{new Item(mask, 1)};
			updateBag();
			takeShantayPass(Stop.DT1_SMOKE_ENTRY);
			enterSmokeDungeon();
			assertTrue(queuedIndex(observe(), Stop.DT1_SMOKE_NE) >= 0);
		}

		private void enterSmokeDungeon()
		{
			assertEquals(Stop.DT1_SMOKE_ENTRY.destination, client.position);
			assertTrue(AncientTreasureProgress.MASKS.stream().anyMatch(this::wearing));
			client.position = SMOKE_DUNGEON_ARRIVAL;
		}

		void collectWarmKey() throws Exception
		{
			assertTrue(client.client.getBoostedSkillLevel(Skill.FIREMAKING) >= 50);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			for (var torch : List.of(Stop.DT1_SMOKE_NE, Stop.DT1_SMOKE_SE, Stop.DT1_SMOKE_NW, Stop.DT1_SMOKE_SW))
			{
				client.position = torch.destination;
				completedFlags.add(SMOKE_TORCHES.get(torch));
			}
			consume(ItemID._4DOSE2ENERGY, 1);
			inventory.put(ItemID._3DOSE2ENERGY, 1);
			updateBag();
			var lit = observe();
			assertEquals(-1, queuedIndex(lit, Stop.DT1_SMOKE_NE));
			assertTrue(queuedIndex(lit, Stop.DT1_SMOKE_KEY) >= 0);
			takeWarmKeyFromChest();
			if (account.isIronman())
			{
				consume(ItemID.FD_FIREKEY, 1);
				completedFlags.removeAll(SMOKE_TORCHES.values());
				updateBag();
				var lostKey = observe();
				assertTrue(queuedIndex(lostKey, Stop.DT1_SMOKE_KEY) >= 0);
				for (var torch : SMOKE_TORCHES.keySet()) assertEquals(-1, queuedIndex(lostKey, torch));
				takeWarmKeyFromChest();
			}
		}

		private void takeWarmKeyFromChest()
		{
			client.position = Stop.DT1_SMOKE_KEY.destination;
			assertTrue(completedFlags.contains(VarbitID.FD_FIRECHEST) || completedFlags.containsAll(SMOKE_TORCHES.values()));
			assertTrue(freeSlots() > 0);
			completedFlags.add(VarbitID.FD_FIRECHEST);
			inventory.put(ItemID.FD_FIREKEY, 1);
			updateBag();
		}

		void defeatFareed() throws Exception
		{
			client.position = Stop.DT1_SMOKE_GATE.destination;
			consume(ItemID.FD_FIREKEY, 1);
			completedFlags.add(VarbitID.FD_FIREWARGATE);
			client.position = Stop.DT1_SMOKE_FIGHT.destination;
			updateBag();
			assertTrue(queuedIndex(observe(), Stop.DT1_SMOKE_FIGHT) >= 0);
			consume(ItemID.AIRRUNE, 24 * 5);
			consume(ItemID.WATERRUNE, 24 * 7);
			consume(ItemID.BLOODRUNE, 24);
			client.xp.merge(Skill.MAGIC, 24 * 75 / 2 + 299, Integer::sum); // 130 damage, with Fareed's XP bonus.
			client.xp.merge(Skill.HITPOINTS, 199, Integer::sum);
			completedFlags.add(VarbitID.FD_KILLED_FIREWARRIOR);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.FD_DIAMOND_FIRE, 1);
			updateBag();
			if (!account.isIronman()) return;

			consume(ItemID.FD_DIAMOND_FIRE, 1);
			client.position = Stop.DT1_SMOKE_ENTRY.destination;
			enterSmokeDungeon();
			updateBag();
			var recovery = observe();
			assertEquals(-1, queuedIndex(recovery, Stop.DT1_SMOKE_KEY));
			assertTrue(queuedIndex(recovery, Stop.DT1_SMOKE_GATE) >= 0);
			assertTrue(queuedIndex(recovery, Stop.DT1_SMOKE_RECOVER) > queuedIndex(recovery, Stop.DT1_SMOKE_GATE));
			client.position = Stop.DT1_SMOKE_RECOVER.destination;
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.FD_DIAMOND_FIRE, 1);
			updateBag();
		}

		void prepareShadowChest() throws Exception
		{
			openBankAt(SHANTAY_BANK);
			depositExcept(Set.of());
			observe();
			client.bankOpen = false;
			client.position = Stop.DT1_SHADOW_RASOLO.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_SHADOW_RASOLO) >= 0);
			shadowDiamondStage = 2;
			assertTrue(client.client.getRealSkillLevel(Skill.THIEVING) >= 53);
			openBankAt(SHANTAY_BANK);
			bankStock.put(ItemID.LOCKPICK, 18);
			bankStock.put(ItemID._4DOSEANTIPOISON, 1);
			observeBank();
			withdraw(packFor(Stop.DT1_SHADOW_CROSS), ItemID.LOCKPICK, 18);
			withdrawCombatStock(ItemID._4DOSEANTIPOISON, 1);
			withdrawCombatStock(ItemID.LOBSTER, 4);
			takeShantayPass(Stop.DT1_SHADOW_CROSS);
		}

		void recoverAndExchangeCross() throws Exception
		{
			assertTrue(queuedIndex(observe(), Stop.DT1_SHADOW_CROSS) >= 0);
			consume(ItemID.LOCKPICK, 3); // Three failed attempts break the lockpicks; the next succeeds.
			completedFlags.add(VarbitID.FD_BANDITCHEST_DISARMED);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.FD_SWORD_CROSS, 1);
			updateBag();
			if (account.isIronman())
			{
				consume(ItemID.FD_SWORD_CROSS, 1);
				updateBag();
				assertTrue(queuedIndex(observe(), Stop.DT1_SHADOW_CROSS) >= 0);
				assertTrue(packFor(Stop.DT1_SHADOW_CROSS).entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.LOCKPICK));
				inventory.put(ItemID.FD_SWORD_CROSS, 1);
			}
			client.position = Stop.DT1_SHADOW_RING.destination;
			consume(ItemID.FD_SWORD_CROSS, 1);
			inventory.put(ItemID.FD_RING_VISIBILITY, 1);
			shadowDiamondStage = 3;
			updateBag();
		}

		void defeatDamis() throws Exception
		{
			openBankAt(new WorldPoint(2615, 3332, 0));
			depositExcept(Set.of(ItemID.FD_RING_VISIBILITY));
			depositWornEquipment();
			withdrawCombatStock(ItemID.AIRRUNE, 250);
			withdrawCombatStock(ItemID.BLOODRUNE, 50);
			withdrawCombatStock(ItemID._4DOSEPRAYERRESTORE, 2);
			withdrawCombatStock(ItemID.LOBSTER, 5);
			client.bankOpen = false;
			client.position = Stop.DT1_SHADOW_ENTER.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_SHADOW_ENTER) >= 0);
			consume(ItemID.FD_RING_VISIBILITY, 1);
			client.worn = new Item[]{new Item(ItemID.FD_RING_VISIBILITY, 1)};
			client.position = SHADOW_DUNGEON_ARRIVAL;
			updateBag();
			if (account.isIronman())
			{
				// The ring is needed for the ladder; a player already inside can continue after losing it.
				client.worn = new Item[0];
				var afterLoss = observe();
				assertEquals(-1, queuedIndex(afterLoss, Stop.DT1_SHADOW_REPLACE));
				assertTrue(queuedIndex(afterLoss, Stop.DT1_SHADOW_FIGHT) >= 0);
			}
			var combat = packFor(Stop.DT1_SHADOW_FIGHT);
			assertEquals(1, combat.leaveFree);
			assertTrue(combat.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.FD_RING_VISIBILITY));
			client.position = Stop.DT1_SHADOW_FIGHT.destination;
			assertTrue(magicLevel() >= 62);
			// Simulated hits use 15 casts for Damis's first form and 31 for his second.
			consume(ItemID.AIRRUNE, (15 + 31) * 5);
			consume(ItemID.BLOODRUNE, 15 + 31);
			client.xp.merge(Skill.MAGIC, (15 + 31) * 36 + 189 + 400, Integer::sum);
			client.xp.merge(Skill.HITPOINTS, 392, Integer::sum);
			shadowDiamondStage = 5;
			updateBag();
			var pickup = observe();
			assertEquals(-1, queuedIndex(pickup, Stop.DT1_SHADOW_FIGHT));
			assertTrue(queuedIndex(pickup, Stop.DT1_SHADOW_RECOVER) >= 0);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.FD_DARK_DIAMOND, 1);
			updateBag();
		}

		TripPresentation bankSmokeAndShadow() throws Exception
		{
			openBankAt(new WorldPoint(2615, 3332, 0));
			depositExcept(Set.of());
			assertEquals(1, bankStock.get(ItemID.FD_DIAMOND_FIRE));
			assertEquals(1, bankStock.get(ItemID.FD_DARK_DIAMOND));
			return observe();
		}

		void blessDessousPot() throws Exception
		{
			client.bankOpen = false;
			client.position = Stop.DT1_BLOOD_MALAK.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_BLOOD_MALAK) >= 0);
			bloodDiamondStage = 2;
			openBankAt(DRAYNOR_BANK);
			depositWornEquipment();
			depositExcept(Set.of());
			bankStock.put(ItemID.SILVER_BAR, 1);
			observeBank();
			withdraw(packFor(Stop.DT1_BLOOD_SEWER), ItemID.SILVER_BAR, 1);
			client.bankOpen = false;
			client.position = Stop.DT1_BLOOD_SEWER.destination;
			client.position = Stop.DT1_BLOOD_POT.destination;
			consume(ItemID.SILVER_BAR, 1);
			inventory.put(ItemID.FD_SILVER_POT, 1);
			updateBag();
			client.position = Stop.DT1_BLOOD_SEWER.destination;
			client.position = Stop.DT1_BLOOD_SAIL.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_BLOOD_SAIL) >= 0);
			assertEquals(Set.of(ItemID.FD_SILVER_POT), inventory.keySet());
			assertEquals(0, client.worn.length);
			client.position = Stop.DT1_BLOOD_RETURN.destination;
			assertTrue(RegionalRoute.entranaIsland(client.position));
			assertEquals(-1, queuedIndex(observe(), Stop.DT1_BLOOD_SAIL));
			client.position = Stop.DT1_BLOOD_BLESS.destination;
			consume(ItemID.FD_SILVER_POT, 1);
			inventory.put(ItemID.FD_SILVER_POT_BLESSED, 1);
			updateBag();
			assertTrue(queuedIndex(observe(), Stop.DT1_BLOOD_RETURN) >= 0);
			client.position = Stop.DT1_BLOOD_RETURN.destination;
			client.position = Stop.DT1_BLOOD_SAIL.destination;
		}

		void prepareDessousOffering()
		{
			openBankAt(DRAYNOR_BANK);
			bankStock.put(ItemID.GARLIC, 1);
			bankStock.put(ItemID.PESTLE_AND_MORTAR, 1);
			bankStock.put(ItemID.SPICESPOT, 1);
			bankStock.merge(ItemID.AIRRUNE, 150, Integer::sum);
			bankStock.merge(ItemID.BLOODRUNE, 30, Integer::sum);
			observeBank();
			withdrawCombatStock(ItemID.GARLIC, 1);
			withdrawCombatStock(ItemID.PESTLE_AND_MORTAR, 1);
			withdrawCombatStock(ItemID.SPICESPOT, 1);
			withdrawCombatStock(ItemID.AIRRUNE, 150);
			withdrawCombatStock(ItemID.BLOODRUNE, 30);
			withdrawCombatStock(ItemID.LOBSTER, 10);
			withdrawCombatStock(ItemID._4DOSEPRAYERRESTORE, 1);
			client.bankOpen = false;
			client.position = Stop.DT1_BLOOD_FILL.destination;
			consume(ItemID.FD_SILVER_POT_BLESSED, 1);
			inventory.put(ItemID.FD_SILVER_POT_BLOOD_BLESSED, 1);
			consume(ItemID.GARLIC, 1);
			assertEquals(1, quantity(ItemID.PESTLE_AND_MORTAR));
			inventory.put(ItemID.FD_CRUSHED_GARLIC, 1);
			var garlicFirst = !account.isIronman();
			consume(ItemID.FD_SILVER_POT_BLOOD_BLESSED, 1);
			consume(garlicFirst ? ItemID.FD_CRUSHED_GARLIC : ItemID.SPICESPOT, 1);
			int partial = garlicFirst ? ItemID.FD_SILVER_POT_BLOOD_GARLIC_BLESSED : ItemID.FD_SILVER_POT_BLOOD_SPICED_BLESSED;
			inventory.put(partial, 1);
			updateBag();
			var remaining = packFor(garlicFirst ? Stop.DT1_BLOOD_SPICE : Stop.DT1_BLOOD_GARLIC);
			assertTrue(remaining.entries.stream().noneMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
			consume(partial, 1);
			consume(garlicFirst ? ItemID.SPICESPOT : ItemID.FD_CRUSHED_GARLIC, 1);
			inventory.put(ItemID.FD_SILVER_POT_BLOOD_GARLIC_SPICED_BLESSED, 1);
			updateBag();
		}

		@SuppressWarnings("unchecked")
		void defeatDessous() throws Exception
		{
			assertTrue(magicLevel() >= 62);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			client.position = Stop.DT1_BLOOD_FIGHT.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_BLOOD_FIGHT) >= 0);
			consume(ItemID.FD_SILVER_POT_BLOOD_GARLIC_SPICED_BLESSED, 1);
			inventory.put(ItemID.FD_SILVER_POT_BLESSED, 1);
			updateBag();

			var scene = mock(WorldView.class);
			IndexedObjectSet<NPC> npcs = mock(IndexedObjectSet.class);
			var dessous = mock(NPC.class);
			when(dessous.getId()).thenReturn(NpcID.BLOODDIAMOND_VAMPIREWARRIOR);
			when(npcs.iterator()).thenAnswer(call -> List.of(dessous).iterator());
			doReturn(npcs).when(scene).npcs();
			when(client.client.getTopLevelWorldView()).thenReturn(scene);
			var otherPlayer = mock(Player.class);
			when(dessous.getInteracting()).thenReturn(otherPlayer);
			assertTrue(queuedIndex(observe(), Stop.DT1_BLOOD_FILL) >= 0);
			var local = client.client.getLocalPlayer();
			when(dessous.getInteracting()).thenReturn(local);
			var active = observe();
			assertTrue(queuedIndex(active, Stop.DT1_BLOOD_FIGHT) >= 0);
			assertEquals(-1, queuedIndex(active, Stop.DT1_BLOOD_FILL));
			assertTrue(packFor(Stop.DT1_BLOOD_FIGHT).entries.stream().noneMatch(
				entry -> entry.getItemId() == ItemID.FD_SILVER_POT_BLOOD_GARLIC_SPICED_BLESSED));

			// Simulated close-range combat uses a supply of Wind Wave casts and food.
			consume(ItemID.AIRRUNE, 125);
			consume(ItemID.BLOODRUNE, 25);
			consume(ItemID.LOBSTER, 5);
			client.xp.merge(Skill.MAGIC, 25 * 36 + 300, Integer::sum);
			client.xp.merge(Skill.HITPOINTS, 200, Integer::sum);
			bloodDiamondStage = 3;
			when(client.client.getTopLevelWorldView()).thenReturn(null);
			updateBag();
			client.position = Stop.DT1_BLOOD_CLAIM.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_BLOOD_CLAIM) >= 0);
			consume(ItemID.FD_SILVER_POT_BLESSED, 1);
			assertTrue(freeSlots() > 0);
			inventory.put(ItemID.FD_BLOOD_DIAMOND, 1);
			updateBag();
		}

		void prepareIcePath() throws Exception
		{
			var burthorpe = new WorldPoint(2892, 3536, 0);
			openBankAt(burthorpe);
			depositExcept(Set.of());
			bankStock.putAll(Map.of(ItemID.DEATH_CLIMBINGBOOTS, 1, ItemID.IRON_BAR, 2, ItemID.CHOCOLATE_BAR, 1,
				ItemID.AIRRUNE, 400, ItemID.FIRERUNE, 500, ItemID._4DOSE2RESTORE, 4));
			bankStock.merge(ItemID.DEATHRUNE, 100, Integer::sum);
			observeBank();
			var dunstan = packFor(Stop.DT1_ICE_BOOTS);
			for (int item : List.of(ItemID.DEATH_CLIMBINGBOOTS, ItemID.IRON_BAR)) withdraw(dunstan, item, 1);
			client.bankOpen = false;
			client.position = Stop.DT1_ICE_BOOTS.destination;
			consume(ItemID.DEATH_CLIMBINGBOOTS, 1);
			consume(ItemID.IRON_BAR, 1);
			inventory.put(ItemID.DEATH_SPIKEDBOOTS, 1);
			updateBag();
			openBankAt(burthorpe);
			var iceChildPack = packFor(Stop.DT1_ICE_CHILD);
			int sweet = iceChildPack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW)
				.mapToInt(TripSupplies.Entry::getItemId).filter(AncientTreasureProgress.SWEETS::contains).findFirst().orElseThrow();
			withdraw(iceChildPack, sweet, 1);
			withdrawCombatStock(ItemID.AIRRUNE, 400);
			withdrawCombatStock(ItemID.FIRERUNE, 500);
			withdrawCombatStock(ItemID.DEATHRUNE, 100);
			withdrawCombatStock(ItemID._4DOSE2RESTORE, 4);
			withdrawCombatStock(ItemID.LOBSTER, 12);
			client.bankOpen = false;
			client.position = Stop.DT1_ICE_CHILD.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_ICE_CHILD) >= 0);
			consume(sweet, 1);
			iceDiamondStage = 2;
			updateBag();
			client.position = Stop.DT1_ICE_ENTRY.destination;
			client.position = Stop.DT1_ICE_TROLLS.destination;
			when(client.client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(magicLevel() - 8);
		}

		void freeTheTrollParents() throws Exception
		{
			assertEquals(0, activeSpellbook);
			assertTrue(queuedIndex(observe(), Stop.DT1_ICE_TROLLS) >= 0);
			spendIceCombatSupplies(30, 3, 1);
			iceTrollsKilled = 3;
			updateBag();
			assertTrue(queuedIndex(observe(), Stop.DT1_ICE_TROLLS) >= 0);
			spendIceCombatSupplies(24, 2, 1);
			iceTrollsKilled = 5;
			updateBag();
			var passage = observe();
			assertEquals(-1, queuedIndex(passage, Stop.DT1_ICE_TROLLS));
			assertTrue(queuedIndex(passage, Stop.DT1_ICE_CAVE) >= 0);
			client.position = Stop.DT1_ICE_CAVE.destination;
			client.position = Stop.DT1_ICE_KAMIL.destination;
			spendIceCombatSupplies(25, 5, 1);
			iceDiamondStage = 3;
			updateBag();
			assertTrue(queuedIndex(observe(), Stop.DT1_ICE_LEDGE) >= 0);
			consume(ItemID.DEATH_SPIKEDBOOTS, 1);
			client.worn = new Item[]{new Item(ItemID.DEATH_SPIKEDBOOTS, 1)};
			updateBag();
			client.position = Stop.DT1_ICE_LEDGE.destination;
			client.position = new WorldPoint(2837, 3804, 1);
			assertEquals(-1, queuedIndex(observe(), Stop.DT1_ICE_LEDGE));
			client.position = Stop.DT1_ICE_BRIDGE.destination;
			client.position = Stop.DT1_ICE_BLOCKS.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_ICE_BLOCKS) >= 0);
			// Both blocks break and the parents lead the player back to the troll child.
			assertTrue(wearing(ItemID.DEATH_SPIKEDBOOTS));
			assertTrue(freeSlots() > 0);
			iceDiamondStage = 5;
			client.position = Stop.DT1_ICE_CHILD.destination;
			when(client.client.getBoostedSkillLevel(Skill.MAGIC)).thenAnswer(call -> magicLevel());
			inventory.put(ItemID.FD_ICEDIAMOND, 1);
			updateBag();
		}

		private void spendIceCombatSupplies(int casts, int food, int restores)
		{
			assertTrue(client.client.getBoostedSkillLevel(Skill.MAGIC) >= 59);
			consume(ItemID.AIRRUNE, casts * 4);
			consume(ItemID.FIRERUNE, casts * 5);
			consume(ItemID.DEATHRUNE, casts);
			consume(ItemID.LOBSTER, food);
			consume(ItemID._4DOSE2RESTORE, restores);
			inventory.merge(ItemID.VIAL_EMPTY, restores, Integer::sum);
			client.xp.merge(Skill.MAGIC, casts * 69 / 2 + casts * 12, Integer::sum);
		}

		void placeAncientDiamonds() throws Exception
		{
			openBankAt(SHANTAY_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			var diamonds = List.of(AncientTreasureProgress.Diamond.BLOOD, AncientTreasureProgress.Diamond.SMOKE,
				AncientTreasureProgress.Diamond.ICE, AncientTreasureProgress.Diamond.SHADOW);
			var pack = packFor(diamonds.get(0).placement);
			for (var diamond : diamonds) withdraw(pack, diamond.item, 1);
			withdrawCombatStock(ItemID.LOBSTER, 4);
			withdrawCombatStock(ItemID._4DOSEANTIPOISON, 1);
			takeShantayPass(diamonds.get(0).placement);
			for (var diamond : diamonds)
			{
				client.position = diamond.placement.destination;
				assertTrue(magicLevel() >= 50);
				assertTrue(queuedIndex(observe(), diamond.placement) >= 0);
				consume(diamond.item, 1);
				completedFlags.add(diamond.column);
				updateBag();
			}
			desertTreasureStage = 13;
		}

		void reachAzzanadra() throws Exception
		{
			client.position = Stop.DT1_PYRAMID.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_PYRAMID) >= 0);
			client.position = Stop.DT1_PYRAMID_1.destination;
			assertEquals(-1, queuedIndex(observe(), Stop.DT1_PYRAMID));
			client.position = Stop.DT1_PYRAMID_2.destination;
			if (account.isIronman())
			{
				client.position = Stop.DT1_PYRAMID.destination;
				var ejected = observe();
				assertTrue(queuedIndex(ejected, Stop.DT1_PYRAMID) >= 0);
				assertEquals(-1, queuedIndex(ejected, Stop.DT1_PLACE_SHADOW));
				client.position = Stop.DT1_PYRAMID_1.destination;
				client.position = Stop.DT1_PYRAMID_2.destination;
			}
			assertEquals(-1, queuedIndex(observe(), Stop.DT1_PYRAMID_1));
			client.position = Stop.DT1_PYRAMID_3.destination;
			client.position = Stop.DT1_PYRAMID_DOOR.destination;
			client.position = Stop.DT1_FINISH.destination;
			assertTrue(queuedIndex(observe(), Stop.DT1_FINISH) >= 0);
		}

		void claimDesertTreasureReward()
		{
			assertEquals(Stop.DT1_FINISH.destination, client.position);
			journal.put(DESERT_TREASURE.getId(), 2);
			client.xp.merge(Skill.MAGIC, 20_006, Integer::sum);
			points += 3;
			activeSpellbook = 1;
		}

		void prepareToSeeValdez() throws Exception
		{
			assertEquals(Stop.DT1_FINISH.destination, client.position);
			activeSpellbook = 0; // Switch back at the altar before leaving through the unlocked rear exit.
			openBankAt(SEERS_BANK);
			depositWornEquipment();
			depositExcept(Set.of());
			var bankPlan = observe();
			if (bankStock.containsKey(ItemID.FD_RING_VISIBILITY))
			{
				assertEquals(-1, queuedIndex(bankPlan, Stop.CURSE_RING));
				withdraw(packFor(Stop.CURSE_VALDEZ), ItemID.FD_RING_VISIBILITY, 1);
			}
			else
			{
				assertTrue(queuedIndex(bankPlan, Stop.CURSE_RING) >= 0);
				client.bankOpen = false;
				client.position = Stop.CURSE_RING.destination;
				receiveGhostItem(ItemID.FD_RING_VISIBILITY);
				openBankAt(SEERS_BANK);
			}
			int amulet = GhostlyRobesProgress.AMULETS.stream().filter(bankStock::containsKey).findFirst()
				.orElse(ItemID.AMULET_OF_GHOSTSPEAK);
			if (bankStock.containsKey(amulet))
				withdraw(packFor(Stop.CURSE_VALDEZ), amulet, 1);
			else
			{
				assertTrue(queuedIndex(observe(), Stop.CURSE_AMULET) >= 0);
				assertEquals(2, journal.get(QuestHelperQuest.THE_RESTLESS_GHOST.getId()));
				client.bankOpen = false;
				client.position = Stop.CURSE_AMULET.destination;
				receiveGhostItem(ItemID.AMULET_OF_GHOSTSPEAK);
			}
			client.bankOpen = false;
			equipGhostItem(ItemID.FD_RING_VISIBILITY);
			equipGhostItem(amulet);
			client.position = Stop.CURSE_VALDEZ.destination;
		}

		void collectGhostlyRobes() throws Exception
		{
			var unknown = observe();
			assertTrue(queuedIndex(unknown, Stop.CURSE_VALDEZ) >= 0);
			assertEquals(-1, queuedIndex(unknown, Stop.CURSE_RENNARD_SHIP));
			assertEquals(-1, queuedIndex(unknown, Stop.CURSE_RENNARD_BANDITS));
			journal.put(CURSE_OF_THE_EMPTY_LORD.getId(), 0);
			hearGhost(Stop.CURSE_VALDEZ, 0);

			// The standard and Ironman accounts hear different clues from Valdez.
			ghostPath = account.isIronman() ? 2 : 1;
			var chosen = observe();
			assertTrue(queuedIndex(chosen, account.isIronman() ? Stop.CURSE_RENNARD_BANDITS : Stop.CURSE_RENNARD_SHIP) >= 0);
			assertEquals(-1, queuedIndex(chosen, account.isIronman() ? Stop.CURSE_RENNARD_SHIP : Stop.CURSE_RENNARD_BANDITS));
			hearGhost(account.isIronman() ? Stop.CURSE_RENNARD_BANDITS : Stop.CURSE_RENNARD_SHIP, 1);
			hearGhost(account.isIronman() ? Stop.CURSE_KHARRIM_GRAVEYARD : Stop.CURSE_KHARRIM_ALTAR, 2);

			if (account.isIronman())
			{
				hearGhost(Stop.CURSE_LENNISSA_SARIM, 3);
				assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 31);
				hearGhost(Stop.CURSE_DHALAK_MONASTERY, 4);
				hearGhost(Stop.CURSE_VIGGORA_SLAYER, 5);
				consume(ItemID.SECRET_GHOST_GLOVES, 1);
				updateBag();
			}
			else
			{
				openBankAt(DRAYNOR_BANK);
				depositExcept(Set.of(ItemID.SECRET_GHOST_GLOVES, ItemID.SECRET_GHOST_BOOTS));
				assertEquals(1, bankStock.get(ItemID.SECRET_GHOST_TOP));
				client.bankOpen = false;
				client.position = Stop.CURSE_SAIL.destination;
				assertTrue(queuedIndex(observe(), Stop.CURSE_SAIL) >= 0);
				assertEquals(Set.of(ItemID.SECRET_GHOST_GLOVES, ItemID.SECRET_GHOST_BOOTS), inventory.keySet());
				client.position = Stop.CURSE_RETURN.destination;
				hearGhost(Stop.CURSE_LENNISSA_ENTRANA, 3);
				var departure = observe();
				assertEquals(-1, queuedIndex(departure, Stop.CURSE_SAIL));
				assertTrue(queuedIndex(departure, Stop.CURSE_RETURN) >= 0);
				client.position = Stop.CURSE_RETURN.destination;
				client.position = Stop.CURSE_SAIL.destination;
				hearGhost(Stop.CURSE_DHALAK_TOWER, 4);
				hearGhost(Stop.CURSE_VIGGORA_CASTLE, 5);
			}
			journal.put(CURSE_OF_THE_EMPTY_LORD.getId(), 2);
		}

		private void hearGhost(Stop stop, int story)
		{
			assertTrue(wearing(ItemID.FD_RING_VISIBILITY));
			assertTrue(GhostlyRobesProgress.AMULETS.stream().anyMatch(this::wearing));
			for (int index = 0; index < story; index++)
				assertTrue(completedFlags.contains(GHOST_STORIES.get(index)));
			client.position = stop.destination;
			completedFlags.add(GHOST_STORIES.get(story));
			receiveGhostItem(GhostlyRobesProgress.ROBES.get(story));
		}

		private void receiveGhostItem(int item)
		{
			assertTrue(freeSlots() > 0);
			inventory.merge(item, 1, Integer::sum);
			updateBag();
		}

		private void equipGhostItem(int item)
		{
			consume(item, 1);
			var equipment = new ArrayList<>(Arrays.asList(client.worn));
			equipment.add(new Item(item, 1));
			client.worn = equipment.toArray(new Item[0]);
			updateBag();
		}

		void startGeneralsShadow() throws Exception
		{
			startGeneralsShadow(false);
		}

		private void startGeneralsShadow(boolean fromEarlyGame) throws Exception
		{
			openBankAt(SEERS_BANK);
			if (account.isIronman())
			{
				var missingGloves = observe();
				assertTrue(queuedIndex(missingGloves, Stop.CURSE_RECLAIM) >= 0);
				client.bankOpen = false;
				client.position = Stop.CURSE_RECLAIM.destination;
				receiveGhostItem(ItemID.SECRET_GHOST_GLOVES);
				openBankAt(SEERS_BANK);
			}
			else
			{
				var pack = packFor(Stop.GSH_START);
				withdraw(pack, ItemID.SECRET_GHOST_TOP, 1);
			}
			for (int robe : GhostlyRobesProgress.ROBES) equipGhostItem(robe);
			// The existing account has coin savings beyond the earlier desert trip budget.
			if (!fromEarlyGame) bankStock.merge(ItemID.COINS, 200, Integer::sum);
			observeBank();
			withdrawCombatStock(ItemID.COINS, 200);
			client.bankOpen = false;
			client.position = Stop.GSH_START.destination;
			assertEquals(2, journal.get(QuestHelperQuest.FIGHT_ARENA.getId()));
			assertTrue(queuedIndex(observe(), Stop.GSH_START) >= 0);
			journal.put(THE_GENERALS_SHADOW.getId(), 0);
			generalsStage = 5;
			client.position = Stop.GSH_SEER.destination;
			assertTrue(packFor(Stop.GSH_SEER).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS
				&& entry.getQuantity() == 40));
			consume(ItemID.COINS, 40);
			seerProgress = 1;
			receiveGhostItem(ItemID.SHADOW_MAJ_SEERS_NOTE);
			if (account.isIronman())
			{
				consume(ItemID.SHADOW_MAJ_SEERS_NOTE, 1);
				updateBag();
				assertTrue(queuedIndex(observe(), Stop.GSH_SEER) >= 0);
				assertTrue(packFor(Stop.GSH_SEER).entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.COINS));
				receiveGhostItem(ItemID.SHADOW_MAJ_SEERS_NOTE);
			}
			client.position = Stop.GSH_NOTE.destination;
			consume(ItemID.SHADOW_MAJ_SEERS_NOTE, 1);
			seerProgress = 2;
			generalsStage = 15;
			updateBag();
		}

		void visitKhazardsScouts() throws Exception
		{
			visitKhazardsScouts(false);
		}

		private void visitKhazardsScouts(boolean fromEarlyGame) throws Exception
		{
			var order = account.isIronman() ? List.of(Stop.GSH_SHANTAY, Stop.GSH_FALADOR, Stop.GSH_KARAMJA, Stop.GSH_GNOME)
				: List.of(Stop.GSH_GNOME, Stop.GSH_KARAMJA, Stop.GSH_FALADOR, Stop.GSH_SHANTAY);
			for (var scout : order)
			{
				if (KaramjaTravel.island(client.position) != KaramjaTravel.island(scout.destination))
				{
					var items = snapshots();
					var gnome = new GnomeRoute(client.client, items, client.position);
					var region = new RegionalRoute(client.client, items, client.position);
					var access = CheckpointPlanner.observeTravel(null, gnome, region, false).project(Set.of(), true);
					var crossing = CheckpointPlanner.travelLeg(client.position, scout.destination, access);
					assertNotNull(crossing);
					assertEquals(KaramjaTravel.island(scout.destination), KaramjaTravel.island(crossing.arrival));
					if (scout == Stop.GSH_KARAMJA)
					{
						int expectedFare = account.isIronman() ? 30 : 0;
						if (!fromEarlyGame) assertEquals(expectedFare, crossing.coins);
						int packedFare = packFor(scout).entries.stream().filter(entry -> entry.getItemId() == ItemID.COINS)
							.mapToInt(TripSupplies.Entry::getQuantity).sum();
						assertEquals(crossing.coins, packedFare);
					}
					client.position = crossing.departure;
					if (crossing.coins > 0) consume(ItemID.COINS, crossing.coins);
					client.position = crossing.arrival;
					updateBag();
				}
				if (scout == Stop.GSH_SHANTAY) crossShantayForScout();
				client.position = scout.destination;
				assertTrue(queuedIndex(observe(), scout) >= 0);
				assertTrue(GhostlyRobesProgress.ROBES.stream().allMatch(this::wearing));
				assertTrue(wearing(ItemID.FD_RING_VISIBILITY) && GhostlyRobesProgress.AMULETS.stream().anyMatch(this::wearing));
				completedFlags.add(KHAZARD_SCOUTS.get(scout));
				assertEquals(-1, queuedIndex(observe(), scout));
			}
			generalsStage = 20;
			client.position = Stop.GSH_REPORT.destination;
			assertTrue(queuedIndex(observe(), Stop.GSH_REPORT) >= 0);
			receiveGhostItem(ItemID.SHADOW_MAJ_SEVERED_LEG_INV);
			generalsStage = 25;
			if (account.isIronman())
			{
				consume(ItemID.SHADOW_MAJ_SEVERED_LEG_INV, 1);
				updateBag();
				assertTrue(queuedIndex(observe(), Stop.GSH_LEG) >= 0);
				receiveGhostItem(ItemID.SHADOW_MAJ_SEVERED_LEG_INV);
			}
		}

		private void crossShantayForScout()
		{
			openBankAt(SHANTAY_BANK);
			var pack = packFor(Stop.GSH_SHANTAY);
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SHANTAY_PASS
				&& entry.getAction() == TripSupplies.Action.OBTAIN));
			withdraw(pack, ItemID.WATER_SKIN4, 1);
			client.bankOpen = false;
			consume(ItemID.COINS, 5);
			receiveGhostItem(ItemID.SHANTAY_PASS);
			consume(ItemID.SHANTAY_PASS, 1);
			updateBag();
		}

		void defeatBouncersGhost() throws Exception
		{
			defeatBouncersGhost(false);
		}

		private void defeatBouncersGhost(boolean fromEarlyGame) throws Exception
		{
			openBankAt(EAST_ARDOUGNE_BANK);
			depositWornEquipment();
			depositExcept(Set.of(ItemID.SHADOW_MAJ_SEVERED_LEG_INV));
			if (!fromEarlyGame)
			{
				bankStock.merge(ItemID.AIRRUNE, 80, Integer::sum);
				bankStock.merge(ItemID.BLOODRUNE, 16, Integer::sum);
			}
			observeBank();
			withdrawCombatStock(ItemID.AIRRUNE, 80);
			withdrawCombatStock(ItemID.BLOODRUNE, 16);
			withdrawCombatStock(fromEarlyGame ? ItemID.SWORDFISH : ItemID.LOBSTER, 4);
			client.bankOpen = false;
			client.position = Stop.GSH_CAVE.destination;
			assertTrue(queuedIndex(observe(), Stop.GSH_CAVE) >= 0);
			client.position = Stop.GSH_CRACK.destination;
			assertTrue(queuedIndex(observe(), Stop.GSH_CRACK) >= 0);
			client.position = Stop.GSH_BOUNCER.destination;
			assertTrue(queuedIndex(observe(), Stop.GSH_BOUNCER) >= 0);
			assertEquals(0, activeSpellbook);
			assertTrue(magicLevel() >= 62);
			// Simulate Wind Wave from a safespot with Prayer disabled, then the automatic distraction.
			consume(ItemID.AIRRUNE, 80);
			consume(ItemID.BLOODRUNE, 16);
			consume(ItemID.SHADOW_MAJ_SEVERED_LEG_INV, 1);
			updateBag();
			var nearDefeat = observe();
			assertEquals(-1, queuedIndex(nearDefeat, Stop.GSH_LEG));
			assertTrue(queuedIndex(nearDefeat, Stop.GSH_BOUNCER) >= 0);
			client.xp.merge(Skill.MAGIC, 16 * 36 + 220, Integer::sum);
			client.xp.put(Skill.HITPOINTS, client.observedXp(Skill.HITPOINTS) + 146);
			client.xp.put(Skill.SLAYER, client.observedXp(Skill.SLAYER) + 2_000);
			receiveGhostItem(ItemID.SHADOW_MAJ_SHADOW_SWORD);
			generalsStage = 30;
			journal.put(THE_GENERALS_SHADOW.getId(), 2);
		}

		void finishBarcrawl() throws Exception
		{
			client.position = Stop.GSH_CAVE.destination;
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.LOBSTER));
			withdrawCombatStock(ItemID.COINS, BARCRAWL_BUDGET);
			client.bankOpen = false;
			client.position = Stop.BC_START.destination;
			assertTrue(queuedIndex(observe(), Stop.BC_START) >= 0);
			assertTrue(client.bag.length < 28);
			barcrawlSignatures = 1;
			journal.put(ALFRED_GRIMHANDS_BARCRAWL.getId(), 0);
			inventory.put(ItemID.BARCRAWL_CARD, 1);
			updateBag();

			var pubVisits = List.of(Map.entry(Stop.BC_BLURBERRY, 10), Map.entry(Stop.BC_DRAGON_INN, 12),
				Map.entry(Stop.BC_FLYING_HORSE, 8), Map.entry(Stop.BC_DEAD_MANS_CHEST, 15),
				Map.entry(Stop.BC_KARAMJA, 7), Map.entry(Stop.BC_RUSTY_ANCHOR, 8), Map.entry(Stop.BC_RISING_SUN, 70),
				Map.entry(Stop.BC_BLUE_MOON, 50), Map.entry(Stop.BC_JOLLY_BOAR, 10), Map.entry(Stop.BC_FORESTERS, 18));
			int drinksPaid = 0;
			for (var visit : pubVisits)
			{
				Stop pub = visit.getKey();
				if (KaramjaTravel.island(client.position) != KaramjaTravel.island(pub.destination))
				{
					var crossing = KaramjaTravel.crossing(client.position, pub.destination);
					assertNotNull(crossing);
					assertEquals(30, crossing.coins);
					client.position = crossing.departure;
					consume(ItemID.COINS, 30);
					client.position = crossing.arrival;
					updateBag();
				}
				client.position = pub.destination;
				assertTrue(queuedIndex(observe(), pub) >= 0, pub::name);
				int fare = visit.getValue();
				assertTrue(packFor(pub).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS
					&& entry.getQuantity() == fare), pub::name);
				assertEquals(1, quantity(ItemID.BARCRAWL_CARD));
				consume(ItemID.COINS, fare);
				drinksPaid += fare;
				barcrawlSignatures |= 1 << BarcrawlProgress.pub(pub).bit;
				updateBag();
				assertEquals(-1, queuedIndex(observe(), pub), pub::name);
			}
			assertEquals(208, drinksPaid);
			assertEquals(0, quantity(ItemID.COINS));
			assertEquals(8_185, barcrawlSignatures);
			client.position = Stop.BC_FINISH.destination;
			assertTrue(queuedIndex(observe(), Stop.BC_FINISH) >= 0);
			consume(ItemID.BARCRAWL_CARD, 1);
			journal.put(ALFRED_GRIMHANDS_BARCRAWL.getId(), 2);
			updateBag();
		}

		void repairLighthouse() throws Exception
		{
			int sword = lighthouseSword();
			openBankAt(SEERS_BANK);
			depositExcept(Set.of());
			// These are existing bank supplies. The repair planks are collected at the Outpost.
			bankStock.putAll(Map.ofEntries(Map.entry(ItemID.NAILS, 70), Map.entry(ItemID.HAMMER, 1),
				Map.entry(ItemID.SWAMP_TAR, 1), Map.entry(ItemID.TINDERBOX, 1), Map.entry(ItemID.MOLTEN_GLASS, 1),
				Map.entry(ItemID.AIRRUNE, 397), Map.entry(ItemID.WATERRUNE, 57), Map.entry(ItemID.EARTHRUNE, 230),
				Map.entry(ItemID.FIRERUNE, 55), Map.entry(ItemID.BRONZE_ARROW, 1), Map.entry(sword, 1),
				Map.entry(ItemID.BLOODRUNE, 26)));
			observeBank();
			var bridge = packFor(Stop.HFD_START);
			withdraw(bridge, ItemID.NAILS, 60);
			withdraw(bridge, ItemID.HAMMER, 1);
			withdrawCombatStock(ItemID.LOBSTER, 4);
			client.bankOpen = false;
			client.position = new WorldPoint(2544, 3574, 0); // Plank spawns along the Outpost fence.
			receiveGhostItem(ItemID.WOODPLANK);
			receiveGhostItem(ItemID.WOODPLANK);
			client.position = Stop.HFD_START.destination; // Walk via the basalt stepping stones.
			assertTrue(queuedIndex(observe(), Stop.HFD_START) >= 0);
			journal.put(HORROR_FROM_THE_DEEP.getId(), 0);
			lighthouseStage = 1;
			repairBridgeSide(Stop.HFD_BRIDGE_W, VarbitID.HORRORBRIDGELEFT);
			var eastSide = packFor(Stop.HFD_BRIDGE_E);
			assertTrue(eastSide.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.NAILS && entry.getQuantity() == 30));
			assertEquals(1, quantity(ItemID.WOODPLANK));
			repairBridgeSide(Stop.HFD_BRIDGE_E, VarbitID.HORRORBRIDGERIGHT);
			assertEquals(0, quantity(ItemID.NAILS));
			assertTrue(queuedIndex(observe(), Stop.HFD_KEY) >= 0);
			client.position = Stop.HFD_KEY.destination;
			assertEquals(2, journal.get(ALFRED_GRIMHANDS_BARCRAWL.getId()));
			assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 35);
			completedFlags.add(VarbitID.HORRORAGILITYKEY);
			receiveGhostItem(ItemID.HORROR_KEY);

			openBankAt(SEERS_BANK);
			if (account.isIronman())
			{
				consume(ItemID.HORROR_KEY, 1);
				updateBag();
				assertTrue(queuedIndex(observe(), Stop.HFD_KEY) >= 0);
				client.bankOpen = false;
				client.position = Stop.HFD_KEY.destination;
				receiveGhostItem(ItemID.HORROR_KEY);
				openBankAt(SEERS_BANK);
			}
			var combined = packFor(Stop.HFD_ENTER);
			for (int item : List.of(ItemID.SWAMP_TAR, ItemID.TINDERBOX, ItemID.MOLTEN_GLASS, ItemID.AIRRUNE,
				ItemID.WATERRUNE, ItemID.EARTHRUNE, ItemID.FIRERUNE, ItemID.BRONZE_ARROW, sword))
				withdraw(combined, item, 1);
			withdrawCombatStock(ItemID.AIRRUNE, 120);
			withdrawCombatStock(ItemID.EARTHRUNE, 168);
			withdrawCombatStock(ItemID.BLOODRUNE, 24);
			client.bankOpen = false;
			client.position = Stop.HFD_ENTER.destination;
			assertTrue(queuedIndex(observe(), Stop.HFD_ENTER) >= 0);
			completedFlags.add(VarbitID.HORRORLIGHTHOUSEENTRANCE);
			lighthouseStage = 2;
			client.position = Stop.HFD_TAR.destination;
			assertEquals(0, queuedIndex(observe(), Stop.HFD_TAR));
			consume(ItemID.SWAMP_TAR, 1);
			completedFlags.add(VarbitID.HORRORTAR);
			updateBag();
			assertEquals(0, queuedIndex(observe(), Stop.HFD_LIGHT));
			assertEquals(1, quantity(ItemID.TINDERBOX));
			completedFlags.add(VarbitID.HORRORLIGHT);
			lighthouseStage = 3;
			assertEquals(0, queuedIndex(observe(), Stop.HFD_GLASS));
			consume(ItemID.MOLTEN_GLASS, 1);
			completedFlags.add(VarbitID.HORRORGLASS);
			lighthouseStage = 4;
			updateBag();
		}

		private int lighthouseSword()
		{
			return account.isIronman() ? ItemID.STEEL_LONGSWORD : ItemID.BRONZE_SWORD;
		}

		private void repairBridgeSide(Stop side, int flag) throws Exception
		{
			client.position = side.destination;
			assertTrue(queuedIndex(observe(), side) >= 0);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.WOODPLANK, 1);
			consume(ItemID.NAILS, 30);
			completedFlags.add(flag);
			updateBag();
			assertEquals(-1, queuedIndex(observe(), side));
		}

		void openLighthouseWall() throws Exception
		{
			client.position = new WorldPoint(2515, 4626, 0);
			installWallItem(Stop.HFD_AIR, ItemID.AIRRUNE, VarbitID.HORRORAIR);
			installWallItem(Stop.HFD_WATER, ItemID.WATERRUNE, VarbitID.HORRORWATER);
			var partial = packFor(Stop.HFD_EARTH);
			assertTrue(partial.entries.stream().noneMatch(entry -> List.of(ItemID.AIRRUNE, ItemID.WATERRUNE,
				ItemID.SWAMP_TAR, ItemID.TINDERBOX, ItemID.MOLTEN_GLASS).contains(entry.getItemId())));
			installWallItem(Stop.HFD_EARTH, ItemID.EARTHRUNE, VarbitID.HORROREARTH);
			installWallItem(Stop.HFD_FIRE, ItemID.FIRERUNE, VarbitID.HORRORFIRE);
			installWallItem(Stop.HFD_ARROW, ItemID.BRONZE_ARROW, VarbitID.HORRORARROW);
			installWallItem(Stop.HFD_SWORD, lighthouseSword(), VarbitID.HORRORSWORD);
			completedFlags.add(VarbitID.HORRORDOOR);
			client.position = Stop.HFD_JOSSIK.destination;
			assertEquals(0, queuedIndex(observe(), Stop.HFD_JOSSIK));
		}

		private void installWallItem(Stop stop, int item, int flag) throws Exception
		{
			assertEquals(0, queuedIndex(observe(), stop));
			consume(item, 1);
			completedFlags.add(flag);
			updateBag();
		}

		void defeatLighthouseDagannoth() throws Exception
		{
			var scene = mock(WorldView.class);
			var dagannoth = mock(NPC.class);
			when(dagannoth.getId()).thenReturn(NpcID.HORROR_DAGANNOTH_JR4);
			var npcs = mock(IndexedObjectSet.class);
			when(npcs.iterator()).thenAnswer(call -> List.of(dagannoth).iterator());
			doReturn(npcs).when(scene).npcs();
			when(client.client.getTopLevelWorldView()).thenReturn(scene);
			client.position = Stop.HFD_DAGANNOTH.destination;
			assertEquals(0, queuedIndex(observe(), Stop.HFD_DAGANNOTH));
			castEarthWaveAtDagannoth();
			lighthouseStage = 5;
			when(client.client.getTopLevelWorldView()).thenReturn(null);
		}

		void defeatDagannothMother() throws Exception
		{
			assertEquals(0, queuedIndex(observe(), Stop.HFD_MOTHER));
			assertTrue(freeSlots() > 0);
			// Simulate casts during the brown phases. Wait between phases while she is immune to Earth Wave.
			castEarthWaveAtDagannoth();
		}

		private void castEarthWaveAtDagannoth()
		{
			assertEquals(0, activeSpellbook);
			assertTrue(magicLevel() >= 70);
			int casts = 12;
			consume(ItemID.AIRRUNE, 5 * casts);
			consume(ItemID.EARTHRUNE, 7 * casts);
			consume(ItemID.BLOODRUNE, casts);
			// The scripted encounter deals 120 damage. Apply cast XP and damage XP before the quest reward.
			client.xp.merge(Skill.MAGIC, 40 * casts + 2 * 120, Integer::sum);
			updateBag();
		}

		void observeLighthouseRewards()
		{
			lighthouseStage = 6;
			journal.put(HORROR_FROM_THE_DEEP.getId(), 2);
			points += 2;
			for (Skill skill : List.of(Skill.MAGIC, Skill.STRENGTH, Skill.RANGED))
				client.xp.put(skill, client.observedXp(skill) + 4_662);
			receiveGhostItem(ItemID.HORROR_CASKET);
		}

		void claimDamagedBook()
		{
			client.position = Stop.HFD_BOOK.destination;
			consume(ItemID.HORROR_CASKET, 1);
			receiveGhostItem(ItemID.UNFINISHED_SARADOMINBOOK);
		}

		void replayBarrows() throws Exception
		{
			int startingPoints = points;
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of());
			withdraw(packFor(Stop.HFS_START), ItemID.SPADE, 1);
			if (earlyDesert)
			{
				assertEquals(0, activeSpellbook);
				withdrawCombatStock(ItemID.STAFF_OF_AIR, 1);
				withdrawCombatStock(ItemID.CHAOSRUNE, 96);
				withdrawCombatStock(ItemID.SWORDFISH, 13);
				withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 2);
				equipGhostItem(ItemID.STAFF_OF_AIR);
			}
			client.bankOpen = false;
			client.position = Stop.HFS_START.destination;
			assertTrue(queuedIndex(observe(), Stop.HFS_START) >= 0);
			assertEquals(1, client.client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE));
			journal.put(HIS_FAITHFUL_SERVANTS.getId(), 0);
			barrowsStage = 2;

			// The fixture changes the same kill flags the client exposes, within a single chest run.
			// For Ironman, Karil's crypt reveals the tunnel before the surface fights are done.
			if (account.isIronman())
			{
				client.position = Stop.HFS_LOOT.destination;
				assertEquals(Stop.HFS_EXIT_EARLY, nextBarrowsStop());
			}
			defeatBarrowsBrother(BarrowsBrother.DHAROK, Stop.HFS_DHAROK);
			defeatBarrowsBrother(BarrowsBrother.AHRIM, Stop.HFS_AHRIM);
			defeatBarrowsBrother(BarrowsBrother.GUTHAN, Stop.HFS_GUTHAN);
			defeatBarrowsBrother(BarrowsBrother.TORAG, Stop.HFS_TORAG);
			if (account.isIronman()) defeatBarrowsBrother(BarrowsBrother.VERAC, Stop.HFS_VERAC);
			else defeatBarrowsBrother(BarrowsBrother.KARIL, Stop.HFS_KARIL);

			client.position = Stop.HFS_LOOT.destination;
			assertEquals(Stop.HFS_LAST, nextBarrowsStop());
			var tunnelBrother = account.isIronman() ? BarrowsBrother.KARIL : BarrowsBrother.VERAC;
			if (earlyDesert) observeEarlyBarrowsCombat();
			assertTrue(completedFlags.add(tunnelBrother.killedVarbit));
			assertEquals(Stop.HFS_LOOT, nextBarrowsStop());
			assertEquals(6, packFor(Stop.HFS_LOOT).leaveFree);
			assertTrue(freeSlots() >= 6);
			receiveGhostItem(ItemID.BARROWS_ICON);
			barrowsStage = 4;
			assertEquals(Stop.HFS_EXIT, nextBarrowsStop());
			client.position = Stop.HFS_FINISH.destination;
			assertEquals(Stop.HFS_FINISH, nextBarrowsStop());

			int prayerBefore = client.observedXp(Skill.PRAYER);
			consume(ItemID.BARROWS_ICON, 1);
			barrowsStage = 6;
			journal.put(HIS_FAITHFUL_SERVANTS.getId(), 2);
			receiveGhostItem(ItemID.HFS_REWARD_LAMP);
			receiveGhostItem(ItemID.BARROWS_MAP);
			var handedIn = observe();
			assertEquals(new TripPresentation.QuestPointProgress(startingPoints, CAPE_POINTS), handedIn.getQuestPoints());
			assertEquals(-1, queuedIndex(handedIn, Stop.HFS_FINISH));
			assertTrue(queuedIndex(handedIn, Stop.HFS_LAMP) >= 0);
			assertTrue(queuedIndex(handedIn, Stop.HFS_MAP) >= 0);
			assertEquals(prayerBefore, client.observedXp(Skill.PRAYER));

			consume(ItemID.HFS_REWARD_LAMP, 1);
			client.xp.put(Skill.PRAYER, prayerBefore + 20_000);
			updateBag();
			var afterLamp = observe();
			assertEquals(new TripPresentation.QuestPointProgress(startingPoints, CAPE_POINTS), afterLamp.getQuestPoints());
			assertEquals(prayerBefore + 20_000, client.observedXp(Skill.PRAYER));
			assertEquals(-1, queuedIndex(afterLamp, Stop.HFS_LAMP));
			assertTrue(queuedIndex(afterLamp, Stop.HFS_MAP) >= 0);
			consume(ItemID.BARROWS_MAP, 1);
			updateBag();
			assertNull(new RegionalRoute(client.client, snapshots(), client.position).barrows);
		}

		private void defeatBarrowsBrother(BarrowsBrother brother, Stop mound)
		{
			client.position = brother.mound;
			assertTrue(quantity(ItemID.SPADE) > 0);
			assertTrue(new RegionalRoute(client.client, snapshots(), client.position).barrows.remaining().contains(mound));
			if (earlyDesert) observeEarlyBarrowsCombat();
			assertTrue(completedFlags.add(brother.killedVarbit));
			assertFalse(new RegionalRoute(client.client, snapshots(), client.position).barrows.remaining().contains(mound));
		}

		private void observeEarlyBarrowsCombat()
		{
			assertTrue(wearing(ItemID.STAFF_OF_AIR));
			assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 17);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			consume(ItemID.CHAOSRUNE, 16);
			consume(ItemID.SWORDFISH, 2);
			int meals = quantity(ItemID.SWORDFISH);
			if (meals == 9 || meals == 5) observeDesertTwoPrayerDose();
			updateBag();
		}

		private Stop nextBarrowsStop()
		{
			return new RegionalRoute(client.client, snapshots(), client.position).barrows.remaining().get(0);
		}

		void replayDoricsErrand() throws Exception
		{
			var quest = QuestHelperQuest.DORICS_QUEST;
			assertEquals(1, journal.getOrDefault(quest.getId(), 1));
			openBankAt(EAST_FALADOR_BANK);
			depositExcept(Set.of());
			client.bankOpen = false;
			client.position = Stop.DORIC_DELIVER.destination;
			assertTrue(queuedIndex(observe(), Stop.DORIC_DELIVER) >= 0);
			journal.put(quest.getId(), 0);
			receiveGhostItem(ItemID.BRONZE_PICKAXE); // Doric provides one after accepting the request.
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 15);
			int miningBefore = client.observedXp(Skill.MINING);
			client.position = new WorldPoint(3019, 9850, 0); // Dwarven Mine ladder from Ice Mountain.
			for (int count = 0; count < 6; count++) receiveGhostItem(ItemID.CLAY);
			for (int count = 0; count < 4; count++) receiveGhostItem(ItemID.COPPER_ORE);
			for (int count = 0; count < 2; count++) receiveGhostItem(ItemID.IRON_ORE);
			client.xp.put(Skill.MINING, miningBefore + 170);
			client.position = new WorldPoint(3019, 3450, 0);
			client.position = Stop.DORIC_DELIVER.destination;
			consume(ItemID.CLAY, 6);
			consume(ItemID.COPPER_ORE, 4);
			consume(ItemID.IRON_ORE, 2);
			inventory.merge(ItemID.COINS, 180, Integer::sum);
			client.xp.put(Skill.MINING, miningBefore + 170 + 1_300);
			journal.put(quest.getId(), 2);
			points++;
			updateBag();
		}

		void replayRecruitmentDrive() throws Exception
		{
			assertEquals(2, journal.get(QuestHelperQuest.BLACK_KNIGHTS_FORTRESS.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.DRUIDIC_RITUAL.getId()));
			var quest = QuestHelperQuest.RECRUITMENT_DRIVE;
			assertEquals(1, journal.getOrDefault(quest.getId(), 1));
			client.position = new WorldPoint(2957, 3339, 2); // Sir Amik's room in the western tower.
			journal.put(quest.getId(), 0);
			recruitmentStage = 1;
			assertEquals(28, packFor(Stop.RECRUIT_CLEAR).leaveFree);
			assertEquals(0, client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC));
			openBankAt(EAST_FALADOR_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			client.bankOpen = false;
			client.position = Stop.RECRUIT_CLEAR.destination;
			assertTrue(queuedIndex(observe(), Stop.RECRUIT_CLEAR) >= 0);
			assertEquals(28, freeSlots());
			assertEquals(0, client.worn.length);

			var trialRooms = List.of(new WorldPoint(2475, 4956, 0), new WorldPoint(2460, 4965, 0),
				new WorldPoint(2478, 4971, 0), new WorldPoint(2470, 4941, 0), new WorldPoint(2449, 4940, 0));
			// Native guide puzzles and the unarmed Sir Leye fight resolve inside the trial instance.
			for (WorldPoint room : trialRooms)
			{
				client.position = room;
				var route = new RegionalRoute(client.client, snapshots(), client.position);
				var itinerary = route.extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
				assertEquals(Stop.RECRUIT_FINISH, route.interiorStop(itinerary.chains));
			}
			for (Skill skill : List.of(Skill.AGILITY, Skill.HERBLORE, Skill.PRAYER))
				client.xp.put(skill, client.observedXp(skill) + 1_000);
			client.position = Stop.RECRUIT_CLEAR.destination;
			journal.put(quest.getId(), 2);
			points++;
			inventory.merge(ItemID.COINS, 3_000, Integer::sum);
			receiveGhostItem(ItemID.BASIC_TK_HELM);
		}

		void replayTheLostTribe()
		{
			assertEquals(2, journal.get(QuestHelperQuest.GOBLIN_DIPLOMACY.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.RUNE_MYSTERIES.getId()));
			assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 13);
			assertTrue(client.client.getBoostedSkillLevel(Skill.THIEVING) >= 13);
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 17);
			var quest = QuestHelperQuest.THE_LOST_TRIBE;
			openBankAt(LumbridgeTrip.CASTLE_BANK);
			depositExcept(Set.of(ItemID.COINS));
			withdrawCombatStock(ItemID.BRONZE_PICKAXE, 1);
			withdrawCombatStock(ItemID.TINDERBOX, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3199, 3169, 0); // Candle seller.
			consume(ItemID.COINS, 1_000);
			receiveGhostItem(ItemID.UNLIT_CANDLE);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			consume(ItemID.UNLIT_CANDLE, 1);
			receiveGhostItem(ItemID.LIT_CANDLE);

			visitMidCheckpoint(Stop.TRIBE_START);
			journal.put(quest.getId(), 0);
			tribeStage = 1;
			visitMidCheckpoint(Stop.TRIBE_WITNESS);
			tribeStage = 2;
			visitMidCheckpoint(Stop.TRIBE_DUKE);
			tribeStage = 3;
			visitMidCheckpoint(Stop.TRIBE_RUBBLE);
			client.position = new WorldPoint(3219, 9618, 0);
			tribeStage = 4;
			visitMidCheckpoint(Stop.TRIBE_BROOCH);
			receiveGhostItem(ItemID.LOST_TRIBE_BROOCH);
			client.position = Stop.TRIBE_RUBBLE.destination;
			visitMidCheckpoint(Stop.TRIBE_BROOCH_DUKE);
			tribeStage = 5;
			visitMidCheckpoint(Stop.TRIBE_BOOK);
			receiveGhostItem(ItemID.LOST_TRIBE_BOOK);
			visitMidCheckpoint(Stop.TRIBE_READ);
			tribeStage = 6;
			visitMidCheckpoint(Stop.TRIBE_GENERALS);
			tribeStage = 7;
			client.position = Stop.TRIBE_RUBBLE.destination;
			client.position = new WorldPoint(3219, 9618, 0);
			visitMidCheckpoint(Stop.TRIBE_MISTAG);
			tribeStage = 8;
			client.position = Stop.TRIBE_RUBBLE.destination;
			visitMidCheckpoint(Stop.TRIBE_REPORT);
			tribeStage = 9;
			visitMidCheckpoint(Stop.TRIBE_KEY);
			receiveGhostItem(ItemID.LOST_TRIBE_CHEST_KEY);
			visitMidCheckpoint(Stop.TRIBE_CHEST);
			consume(ItemID.LOST_TRIBE_CHEST_KEY, 1);
			tribeHamEvidence = 1;
			updateBag();
			visitMidCheckpoint(Stop.TRIBE_HAM);
			client.position = new WorldPoint(3152, 9645, 0);
			receiveGhostItem(ItemID.LOST_TRIBE_SILVERWARE);
			tribeHamEvidence = 3;
			client.position = Stop.TRIBE_HAM.destination;
			visitMidCheckpoint(Stop.TRIBE_TREATY);
			consume(ItemID.LOST_TRIBE_SILVERWARE, 1);
			receiveGhostItem(ItemID.LOST_TRIBE_TREATY);
			tribeStage = 10;
			client.position = Stop.TRIBE_RUBBLE.destination;
			client.position = new WorldPoint(3230, 9610, 0);
			visitMidCheckpoint(Stop.TRIBE_FINISH);
			consume(ItemID.LOST_TRIBE_TREATY, 1);
			receiveGhostItem(ItemID.RING_OF_LIFE);
			client.xp.put(Skill.MINING, client.observedXp(Skill.MINING) + 3_000);
			journal.put(quest.getId(), 2);
			tribeStage = 11;
			points++;
			updateBag();
		}

		void replayWanted()
		{
			assertTrue(points >= 32);
			var quest = QuestHelperQuest.WANTED;
			visitMidCheckpoint(Stop.WANTED_START);
			journal.put(quest.getId(), 0);
			wantedStage = 3;
			visitMidCheckpoint(Stop.WANTED_SQUIRE);
			wantedStage = 4;
			visitMidCheckpoint(Stop.WANTED_TIFFY);
			wantedStage = 5;
			visitMidCheckpoint(Stop.WANTED_AMIK);
			wantedStage = 6;
			visitMidCheckpoint(Stop.WANTED_ASSIGN);
			wantedStage = 7;

			openBankAt(EAST_FALADOR_BANK);
			depositExcept(Set.of(ItemID.COINS, ItemID.LIT_CANDLE, ItemID.TINDERBOX));
			withdrawCombatStock(ItemID.SHADOW_MAJ_SHADOW_SWORD, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(2931, 3536, 0); // Slayer master in Burthorpe.
			consume(ItemID.COINS, 1);
			receiveGhostItem(ItemID.SLAYER_GEM);
			client.position = new WorldPoint(2597, 3087, 1); // Wizards' Guild rune shop.
			assertTrue(magicLevel() >= 66);
			consume(ItemID.COINS, 240);
			receiveGhostItem(ItemID.LAWRUNE);
			client.position = new WorldPoint(2674, 3144, 0); // Port Khazard charter shop.
			consume(ItemID.COINS, 10);
			receiveGhostItem(ItemID.SODA_ASH);
			receiveGhostItem(ItemID.BUCKET_SAND);
			client.position = new WorldPoint(2614, 3326, 0); // East Ardougne furnace.
			consume(ItemID.SODA_ASH, 1);
			consume(ItemID.BUCKET_SAND, 1);
			receiveGhostItem(ItemID.MOLTEN_GLASS);
			visitMidCheckpoint(Stop.WANTED_ORB);
			consume(ItemID.SLAYER_GEM, 1);
			consume(ItemID.LAWRUNE, 1);
			consume(ItemID.MOLTEN_GLASS, 1);
			receiveGhostItem(ItemID.WANTED_CRYSTAL_BALL);
			wantedStage = 8;

			visitMidCheckpoint(Stop.WANTED_SAVANT);
			completedFlags.add(VarbitID.WANTED_COMMORB_INTEL);
			visitMidCheckpoint(Stop.WANTED_DAQUARIUS);
			daquariusHint = 1;
			visitMidCheckpoint(Stop.WANTED_KNIGHT);
			assertEquals(1, quantity(ItemID.SHADOW_MAJ_SHADOW_SWORD));
			daquariusHint = 2;
			visitMidCheckpoint(Stop.WANTED_DEBRIEF);
			completedFlags.add(VarbitID.WANTED_LORD_D_EXPOSITION);

			openBankAt(VARROCK_BANK);
			depositExcept(Set.of(ItemID.COINS, ItemID.WANTED_CRYSTAL_BALL, ItemID.SHADOW_MAJ_SHADOW_SWORD,
				ItemID.LIT_CANDLE, ItemID.TINDERBOX));
			withdrawCombatStock(ItemID.BRONZE_PICKAXE, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3253, 3402, 0); // Aubury's teleport to the essence mine.
			assertEquals(2, journal.get(QuestHelperQuest.RUNE_MYSTERIES.getId()));
			client.position = new WorldPoint(2911, 4832, 0);
			assertTrue(freeSlots() >= 20);
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 30);
			for (int count = 0; count < 20; count++) receiveGhostItem(ItemID.BLANKRUNE_HIGH);
			client.xp.put(Skill.MINING, client.observedXp(Skill.MINING) + 100);
			client.position = new WorldPoint(3253, 3402, 0);
			visitMidCheckpoint(Stop.WANTED_ESSENCE);
			consume(ItemID.BLANKRUNE_HIGH, 20);
			for (int count = 0; count < 20; count++) receiveGhostItem(ItemID.BLANKRUNE_HIGH);
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of(ItemID.COINS, ItemID.WANTED_CRYSTAL_BALL, ItemID.SHADOW_MAJ_SHADOW_SWORD,
				ItemID.LIT_CANDLE, ItemID.TINDERBOX));
			client.bankOpen = false;

			wantedStage = 9;
			visitMidCheckpoint(Stop.WANTED_CANIFIS);
			var scanLocations = account.isIronman()
				? List.of(Stop.WANTED_GOBLIN, Stop.WANTED_GUILD, Stop.WANTED_TREE, Stop.WANTED_MINE, Stop.WANTED_YANILLE, Stop.WANTED_SOLUS)
				: List.of(Stop.WANTED_DRAYNOR, Stop.WANTED_GUILD, Stop.WANTED_ARDOUGNE, Stop.WANTED_MINE, Stop.WANTED_WIZARDS, Stop.WANTED_SOLUS);
			var scanFlags = account.isIronman()
				? List.of(VarbitID.WANTED_MISSION7, VarbitID.WANTED_MISSION2, VarbitID.WANTED_MISSION9,
					VarbitID.WANTED_MISSION3, VarbitID.WANTED_MISSION18, VarbitID.WANTED_MISSION4)
				: List.of(VarbitID.WANTED_MISSION6, VarbitID.WANTED_MISSION2, VarbitID.WANTED_MISSION8,
					VarbitID.WANTED_MISSION3, VarbitID.WANTED_MISSION12, VarbitID.WANTED_MISSION4);
			for (int index = 0; index < scanLocations.size(); index++)
			{
				int flag = scanFlags.get(index);
				completedFlags.add(flag);
				visitMidCheckpoint(scanLocations.get(index));
				assertEquals(1, quantity(ItemID.WANTED_CRYSTAL_BALL));
				assertTrue(freeSlots() > 0);
				if (index == 0) client.position = new WorldPoint(2758, 3478, 0); // Solus sends the player to Camelot.
				if (index == 2) client.position = new WorldPoint(2965, 3340, 0); // Savant returns the player to Falador.
				if (scanLocations.get(index) == Stop.WANTED_MINE) assertEquals(1, quantity(ItemID.LIT_CANDLE));
				completedFlags.remove(flag);
			}
			assertEquals(1, quantity(ItemID.SHADOW_MAJ_SHADOW_SWORD));
			receiveGhostItem(ItemID.WANTED_SOLUS_TROPHY);
			wantedStage = 10;
			visitMidCheckpoint(Stop.WANTED_FINISH);
			consume(ItemID.WANTED_SOLUS_TROPHY, 1);
			client.xp.put(Skill.SLAYER, client.observedXp(Skill.SLAYER) + 5_000);
			journal.put(quest.getId(), 2);
			points++;
			updateBag();
		}

		void replayDeviousMinds()
		{
			replayDeviousMinds(false);
		}

		private void replayDeviousMinds(boolean observeEarlySmithingGap)
		{
			var quest = QuestHelperQuest.DEVIOUS_MINDS;
			assertTrue(client.client.getRealSkillLevel(Skill.RUNECRAFT) >= 50);
			assertTrue(client.client.getBoostedSkillLevel(Skill.FLETCHING) >= 50);
			assertReviewedQuestStart(quest, false);
			visitMidCheckpoint(Stop.DEV_START);
			journal.put(quest.getId(), 0);
			deviousStage = 10;
			if (observeEarlySmithingGap && client.client.getBoostedSkillLevel(Skill.SMITHING) < 65)
			{
				var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
				var gap = plan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint() == Stop.DEV_BLADE
					&& candidate.getSkill() == Skill.SMITHING).findFirst().orElseThrow();
				int xpNeeded = Experience.getXpForLevel(65) - client.observedXp(Skill.SMITHING);
				assertEquals(65, gap.getLevel());
				assertTrue(gap.getXpAfterRewards() > 0 && gap.getXpAfterRewards() <= xpNeeded);
				assertTrue(plan.blocked.get(Stop.DEV_BLADE).contains(SkillGap.xpNeeded(gap.getXpAfterRewards())));
				client.xp.merge(Skill.SMITHING, xpNeeded, Integer::sum); // Observe independently earned XP before smithing.
			}
			assertTrue(client.client.getBoostedSkillLevel(Skill.SMITHING) >= 65);

			openBankAt(EAST_FALADOR_BANK);
			depositExcept(Set.of());
			withdrawCombatStock(ItemID.BRONZE_PICKAXE, 1);
			withdrawCombatStock(ItemID.HAMMER, 1);
			withdrawCombatStock(ItemID.RCU_POUCH_SMALL, 1);
			int weapon = bankStock.getOrDefault(ItemID.SHADOW_MAJ_SHADOW_SWORD, 0) > 0
				? ItemID.SHADOW_MAJ_SHADOW_SWORD : ItemID.ADAMANT_SCIMITAR;
			withdrawCombatStock(weapon, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3019, 9850, 0); // Dwarven Mine.
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 55);
			assertTrue(freeSlots() >= 15);
			for (int count = 0; count < 3; count++) receiveGhostItem(ItemID.MITHRIL_ORE);
			// Collect one extra coal for the later Ullek furnace.
			for (int count = 0; count < 13; count++) receiveGhostItem(ItemID.COAL);
			client.xp.put(Skill.MINING, client.observedXp(Skill.MINING) + 3 * 80 + 13 * 50);
			client.position = new WorldPoint(2973, 3369, 0); // Falador furnace.
			consume(ItemID.MITHRIL_ORE, 3);
			consume(ItemID.COAL, 12);
			for (int count = 0; count < 3; count++) receiveGhostItem(ItemID.MITHRIL_BAR);
			client.position = new WorldPoint(3187, 3425, 0); // Anvil near Varrock's west bank.
			consume(ItemID.MITHRIL_BAR, 3);
			receiveGhostItem(ItemID.MITHRIL_2H_SWORD);
			client.xp.put(Skill.SMITHING, client.observedXp(Skill.SMITHING) + 3 * 30 + 150);
			client.position = new WorldPoint(2740, 3447, 0); // Seers' flax field.
			receiveGhostItem(ItemID.FLAX);
			client.position = new WorldPoint(2711, 3470, 1); // Seers' spinning wheel.
			assertTrue(client.client.getBoostedSkillLevel(Skill.CRAFTING) >= 10);
			consume(ItemID.FLAX, 1);
			receiveGhostItem(ItemID.BOW_STRING);
			client.xp.put(Skill.CRAFTING, client.observedXp(Skill.CRAFTING) + 15);
			visitMidCheckpoint(Stop.DEV_BLADE);
			consume(ItemID.MITHRIL_2H_SWORD, 1);
			receiveGhostItem(ItemID.DEVIOUS_SLENDERBLADE);
			deviousStage = 20;
			visitMidCheckpoint(Stop.DEV_STRING);
			consume(ItemID.DEVIOUS_SLENDERBLADE, 1);
			consume(ItemID.BOW_STRING, 1);
			receiveGhostItem(ItemID.DEVIOUS_BOWSWORD);
			visitMidCheckpoint(Stop.DEV_GUARDIAN);
			// The player chooses the Abyss drops instead of the Guardian's rewards.
			client.position = Stop.DEV_ABYSS.destination;
			client.position = new WorldPoint(3013, 4828, 0);
			assertEquals(1, quantity(ItemID.RCU_POUCH_SMALL));
			assertEquals(1, quantity(weapon));
			receiveGhostItem(ItemID.RCU_POUCH_MEDIUM);
			receiveGhostItem(ItemID.RCU_POUCH_LARGE);
			client.position = Stop.DEV_ABYSS.destination;
			visitMidCheckpoint(Stop.DEV_WEAPON);
			consume(ItemID.DEVIOUS_BOWSWORD, 1);
			receiveGhostItem(ItemID.DEVIOUS_GLOWINGORB);
			deviousStage = 30;
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of(ItemID.DEVIOUS_GLOWINGORB, ItemID.RCU_POUCH_LARGE));
			depositWornEquipment();
			client.bankOpen = false;
			visitMidCheckpoint(Stop.DEV_ILLUMINATE);
			consume(ItemID.DEVIOUS_GLOWINGORB, 1);
			consume(ItemID.RCU_POUCH_LARGE, 1);
			receiveGhostItem(ItemID.DEVIOUS_GLOWINGPOUCH);
			deviousStage = 40;
			visitMidCheckpoint(Stop.DEV_ABYSS);
			client.position = new WorldPoint(3013, 4828, 0);
			visitMidCheckpoint(Stop.DEV_RIFT);
			client.position = Stop.DEV_EXIT.destination;
			visitMidCheckpoint(Stop.DEV_EXIT);
			client.position = new WorldPoint(2858, 3381, 0);
			assertEquals(0, client.worn.length);
			assertEquals(Set.of(ItemID.DEVIOUS_GLOWINGPOUCH), inventory.keySet());
			visitMidCheckpoint(Stop.DEV_ALTAR);
			consume(ItemID.DEVIOUS_GLOWINGPOUCH, 1);
			updateBag();
			deviousStage = 50;
			visitMidCheckpoint(Stop.DEV_LEAVE);
			client.position = Stop.DEV_SAIL.destination;
			visitMidCheckpoint(Stop.DEV_BODY);
			deviousStage = 60;
			visitMidCheckpoint(Stop.DEV_SAIL);
			client.position = SandProgress.ENTRANA_DOCK;
			visitMidCheckpoint(Stop.DEV_PRIEST);
			deviousStage = 70;
			visitMidCheckpoint(Stop.DEV_RETURN);
			client.position = Stop.DEV_SAIL.destination;
			visitMidCheckpoint(Stop.DEV_FINISH);
			claimReviewedRewards(quest, 1, Map.of(Skill.RUNECRAFT, 5_000, Skill.FLETCHING, 5_000, Skill.SMITHING, 6_500));
		}

		void replayHazeelCult()
		{
			var quest = QuestHelperQuest.HAZEEL_CULT;
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			withdrawCombatStock(ItemID.SHADOW_MAJ_SHADOW_SWORD, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.HC_START);
			journal.put(quest.getId(), 0);
			hazeelStage = 2;
			visitMidCheckpoint(Stop.HC_CAVE_INTRO);
			client.position = Stop.HC_CHOOSE.destination;
			visitMidCheckpoint(Stop.HC_CHOOSE);
			completedFlags.add(VarbitID.HAZEELCULT_CLIVET_LOCATION);
			hazeelStage = 4;
			visitMidCheckpoint(Stop.HC_EXIT_VALVES);
			client.position = Stop.HC_CAVE_INTRO.destination;
			for (Stop valve : List.of(Stop.HC_EAST, Stop.HC_WEST, Stop.HC_BRIDGE, Stop.HC_MONASTERY, Stop.HC_ZOO))
			{
				var region = midRegionalRoute();
				assertTrue(region.extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of()).chains.contains(List.of(valve)));
				client.position = valve.destination;
				String direction = valve == Stop.HC_EAST ? "left" : "right";
				HazeelValves.observe(client.config, client.position, "You turn the valve to the " + direction + ".");
			}
			assertEquals(HazeelValves.ALL_TURNED, HazeelValves.confirmed(client.config));
			visitMidCheckpoint(Stop.HC_CAVE_VISIT);
			client.position = Stop.HC_CHOOSE.destination;
			visitMidCheckpoint(Stop.HC_RAFT);
			client.position = Stop.HC_RETURN_RAFT.destination;
			visitMidCheckpoint(Stop.HC_CONFRONT);
			alomoneStage = 1;
			visitMidCheckpoint(Stop.HC_FIGHT);
			assertEquals(1, quantity(ItemID.SHADOW_MAJ_SHADOW_SWORD));
			alomoneStage = 2;
			hazeelStage = 6;
			visitMidCheckpoint(Stop.HC_ARMOUR);
			receiveGhostItem(ItemID.CARNILLEAN_ARMOUR);
			visitMidCheckpoint(Stop.HC_RETURN_RAFT);
			client.position = Stop.HC_CHOOSE.destination;
			visitMidCheckpoint(Stop.HC_CAVE_OUT);
			client.position = Stop.HC_CAVE_INTRO.destination;
			visitMidCheckpoint(Stop.HC_HAND_ARMOUR);
			consume(ItemID.CARNILLEAN_ARMOUR, 1);
			inventory.merge(ItemID.COINS, 5, Integer::sum);
			updateBag();
			completedFlags.add(VarbitID.HAZEELCULT_GIVEN_ARMOUR);
			hazeelStage = 7;
			visitMidCheckpoint(Stop.HC_EVIDENCE);
			completedFlags.add(VarbitID.HAZEELCULT_JONES_CUTSCENE);
			visitMidCheckpoint(Stop.HC_CERIL_FINISH);
			client.xp.put(Skill.THIEVING, client.observedXp(Skill.THIEVING) + 1_500);
			inventory.merge(ItemID.COINS, 2_000, Integer::sum);
			journal.put(quest.getId(), 2);
			points++;
			updateBag();
		}

		void replayTheFeud()
		{
			var quest = QuestHelperQuest.THE_FEUD;
			assertTrue(client.client.getRealSkillLevel(Skill.THIEVING) >= 30);
			openBankAt(new WorldPoint(3269, 3167, 0));
			depositExcept(Set.of());
			withdrawCombatStock(ItemID.COINS, 2);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 10);
			withdrawCombatStock(ItemID.SHARK, 2);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.FEUD_START);
			journal.put(quest.getId(), 0);
			feudStage = 1;
			visitMidCheckpoint(Stop.FEUD_GEAR);
			consume(ItemID.COINS, 2);
			receiveGhostItem(ItemID.FEUD_KARIDIAN_TURBAN);
			receiveGhostItem(ItemID.FEUD_KARIDIAN_FAKEBEARD);
			visitMidCheckpoint(Stop.FEUD_DISGUISE);
			consume(ItemID.FEUD_KARIDIAN_TURBAN, 1);
			consume(ItemID.FEUD_KARIDIAN_FAKEBEARD, 1);
			receiveGhostItem(ItemID.FEUD_DESERT_DISGUISE);
			openBankAt(SHANTAY_BANK);
			assertTrue(new RegionalRoute(client.client, snapshots(), client.position).needsDesertPass(Stop.FEUD_BEER));
			boolean bankedPass = bankStock.containsKey(ItemID.SHANTAY_PASS);
			var departure = packFor(Stop.FEUD_BEER);
			assertTrue(departure.instructions.stream().anyMatch(text -> text.contains("3 extra empty buckets")));
			withdraw(departure, ItemID.COINS, 517 + (bankedPass ? 0 : 5));
			withdraw(departure, ItemID.LEATHER_GLOVES, 1);
			withdraw(departure, ItemID.WATER_SKIN4, 1);
			if (bankedPass) withdraw(departure, ItemID.SHANTAY_PASS, 1);
			if (!account.isIronman()) withdrawCombatStock(ItemID.BUCKET_EMPTY, 3);
			client.bankOpen = false;
			if (bankedPass) consume(ItemID.SHANTAY_PASS, 1);
			else consume(ItemID.COINS, 5);
			client.position = Stop.FEUD_BEER.destination;
			visitMidCheckpoint(Stop.FEUD_BEER);
			consume(ItemID.COINS, 2);
			feudBeers = 1;
			var beerPacking = packFor(Stop.FEUD_BEER);
			assertTrue(beerPacking.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BEER && entry.getQuantity() == 2));
			consume(ItemID.COINS, 4);
			feudBeers = 3;
			feudStage = 2;
			updateBag();
			visitMidCheckpoint(Stop.FEUD_MENAPHITE);
			feudGangs = 2;
			visitMidCheckpoint(Stop.FEUD_BANDIT);
			feudGangs = 3;
			feudStage = 3;
			visitMidCheckpoint(Stop.FEUD_CAMELS);
			consume(ItemID.COINS, 500);
			feudStage = 4;
			visitMidCheckpoint(Stop.FEUD_BANDIT_DEAL);
			completedFlags.add(VarbitID.FEUD_VAR_COMP_GANGS);
			visitMidCheckpoint(Stop.FEUD_MENAPHITE_DEAL);
			feudStage = 5;
			visitMidCheckpoint(Stop.FEUD_OPERATOR);
			feudStage = 6;
			visitMidCheckpoint(Stop.FEUD_PICKPOCKET);
			feudStage = 7;
			visitMidCheckpoint(Stop.FEUD_URCHIN);
			consume(ItemID.COINS, 10);
			feudStage = 8;
			visitMidCheckpoint(Stop.FEUD_URCHIN);
			feudStage = 9;
			visitMidCheckpoint(Stop.FEUD_BLACKJACK);
			receiveGhostItem(ItemID.BLACKJACK_OAK);
			visitMidCheckpoint(Stop.FEUD_KNOCKOUT);
			assertEquals(1, quantity(ItemID.BLACKJACK_OAK));
			feudStage = 12;
			visitMidCheckpoint(Stop.FEUD_HEIST);
			receiveGhostItem(ItemID.FEUD_MAYORS_HOUSE_KEYS);
			feudStage = 13;
			visitMidCheckpoint(Stop.FEUD_HIDE);
			assertEquals(1, quantity(ItemID.FEUD_DESERT_DISGUISE));
			assertEquals(1, quantity(ItemID.LEATHER_GLOVES));
			feudStage = 14;
			visitMidCheckpoint(Stop.FEUD_SAFE);
			assertEquals(1, quantity(ItemID.FEUD_MAYORS_HOUSE_KEYS));
			receiveGhostItem(ItemID.FEUD_MAYORS_JEWELS);
			feudStage = 15;
			visitMidCheckpoint(Stop.FEUD_JEWELS);
			consume(ItemID.FEUD_MAYORS_JEWELS, 1);
			feudStage = 16;
			visitMidCheckpoint(Stop.FEUD_TRAITOR);
			feudStage = 17;
			visitMidCheckpoint(Stop.FEUD_BARMAN);
			completedFlags.add(VarbitID.FEUD_VAR_DRINK_FOUND);
			visitMidCheckpoint(Stop.FEUD_HAG);
			feudHagStage = 1;
			visitMidCheckpoint(Stop.FEUD_CHARM);
			consume(ItemID.COINS, 1);
			receiveGhostItem(ItemID.SNAKE_FLUTE);
			receiveGhostItem(ItemID.BASKET_FOR_SNAKE);
			visitMidCheckpoint(Stop.FEUD_SNAKE);
			consume(ItemID.BASKET_FOR_SNAKE, 1);
			receiveGhostItem(ItemID.BASKET_WITH_SNAKE);
			visitMidCheckpoint(Stop.FEUD_SNAKE_HANDIN);
			consume(ItemID.BASKET_WITH_SNAKE, 1);
			feudStage = 18;
			visitMidCheckpoint(Stop.FEUD_SAUCE);
			receiveGhostItem(ItemID.SUPERHOT_KEBAB_SAUCE);
			visitMidCheckpoint(Stop.FEUD_DUNG);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			consume(ItemID.BUCKET_EMPTY, 1);
			consume(ItemID.SUPERHOT_KEBAB_SAUCE, 1);
			receiveGhostItem(ItemID.FEUD_CAMEL_POOH_BUCKET);
			if (!account.isIronman())
			{
				consume(ItemID.BUCKET_EMPTY, 3);
				for (int bucket = 0; bucket < 3; bucket++) receiveGhostItem(ItemID.FEUD_CAMEL_POOH_BUCKET);
			}
			visitMidCheckpoint(Stop.FEUD_DUNG_HANDIN);
			consume(ItemID.FEUD_CAMEL_POOH_BUCKET, 1);
			receiveGhostItem(ItemID.POISON_FROM_HAG);
			feudStage = 22;
			visitMidCheckpoint(Stop.FEUD_DRINK);
			consume(ItemID.POISON_FROM_HAG, 1);
			feudStage = 23;
			visitMidCheckpoint(Stop.FEUD_REPORT);
			feudStage = 24;
			visitMidCheckpoint(Stop.FEUD_TOUGH_GUY);
			assertEquals(1, quantity(ItemID.XBOWS_CROSSBOW_RUNITE));
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 3);
			consume(ItemID.SHARK, 1);
			feudStage = 25;
			visitMidCheckpoint(Stop.FEUD_CHAMPION);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 5);
			consume(ItemID.SHARK, 1);
			feudStage = 26;
			visitMidCheckpoint(Stop.FEUD_MAYOR);
			feudStage = 27;
			visitMidCheckpoint(Stop.FEUD_FINISH);
			assertEquals(0, quantity(ItemID.COINS));
			inventory.put(ItemID.COINS, 500);
			updateBag();
			client.xp.put(Skill.THIEVING, client.observedXp(Skill.THIEVING) + 15_000);
			journal.put(quest.getId(), 2);
			points++;
		}

		void replayMyArmsBigAdventure()
		{
			var quest = QuestHelperQuest.MY_ARMS_BIG_ADVENTURE;
			for (var prerequisite : List.of(QuestHelperQuest.THE_FEUD, QuestHelperQuest.EADGARS_RUSE, QuestHelperQuest.JUNGLE_POTION))
				assertEquals(2, journal.get(prerequisite.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.WOODCUTTING) >= 10);
			assertTrue(client.client.getBoostedSkillLevel(Skill.FARMING) >= 29);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.COINS));
			withdraw(packFor(Stop.ARM_FAVOUR), ItemID.MACHETTE, 1);
			client.bankOpen = false;
			assertTrue(KaramjaTravel.island(Stop.ARM_FAVOUR.destination));
			consume(ItemID.COINS, 30);
			visitMidCheckpoint(Stop.ARM_FAVOUR);
			myArmFavour = 60;
			consume(ItemID.COINS, 30);
			updateBag();

			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.COINS));
			depositWornEquipment();
			var boots = com.questhelper.collections.ItemCollections.CLIMBING_BOOTS.getItems();
			int ownedBoots = boots.stream().filter(item -> bankStock.getOrDefault(item, 0) > 0).findFirst().orElse(0);
			if (ownedBoots > 0) withdraw(packFor(Stop.ARM_START), ownedBoots, 1);
			if (ownedBoots == 0)
			{
				assertTrue(packFor(Stop.ARM_BOOTS).entries.stream().anyMatch(entry ->
					entry.getItemId() == ItemID.DEATH_CLIMBINGBOOTS && entry.getAction() == TripSupplies.Action.OBTAIN));
				visitMidCheckpoint(Stop.ARM_BOOTS);
				client.bankOpen = false;
				consume(ItemID.COINS, 12);
				receiveGhostItem(ItemID.DEATH_CLIMBINGBOOTS);
				ownedBoots = ItemID.DEATH_CLIMBINGBOOTS;
			}
			client.bankOpen = false;
			equipGhostItem(ownedBoots);
			assertTrue(wearing(ownedBoots));
			visitMidCheckpoint(Stop.ARM_START);
			journal.put(quest.getId(), 0);
			myArmStage = 40;
			visitMidCheckpoint(Stop.ARM_MYARM);
			myArmStage = 60;
			visitMidCheckpoint(Stop.ARM_LUMP);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.MYARM_LUMP);
			visitMidCheckpoint(Stop.ARM_LUMP_HAND);
			consume(ItemID.MYARM_LUMP, 1);
			myArmStage = 80;
			visitMidCheckpoint(Stop.ARM_ROOF);
			receiveGhostItem(ItemID.MYARM_BOOK);
			myArmStage = 90;
			visitMidCheckpoint(Stop.ARM_MANUAL);
			assertEquals(1, quantity(ItemID.MYARM_BOOK));
			myArmStage = 100;
			visitMidCheckpoint(Stop.ARM_BOOK_REPORT);
			myArmStage = 110;

			openBankAt(new WorldPoint(3269, 3167, 0));
			depositExcept(Set.of(ItemID.COINS, ownedBoots));
			if (account.isIronman())
			{
				var camel = packFor(Stop.ARM_DUNG_CAMEL);
				withdraw(camel, ItemID.BUCKET_EMPTY, 3);
				withdraw(camel, ItemID.CAMULET, 1);
				client.bankOpen = false;
				equipGhostItem(ItemID.CAMULET);
				visitMidCheckpoint(Stop.ARM_DUNG_CAMEL);
				assertTrue(wearing(ItemID.CAMULET));
				consume(ItemID.BUCKET_EMPTY, 3);
				for (int bucket = 0; bucket < 3; bucket++) receiveGhostItem(ItemID.FEUD_CAMEL_POOH_BUCKET);
				openBankAt(new WorldPoint(3269, 3167, 0));
			}
			else withdraw(packFor(Stop.ARM_DUNG_PATCH), ItemID.FEUD_CAMEL_POOH_BUCKET, 3);
			withdraw(packFor(Stop.ARM_DUNG_PATCH), ItemID.SPADE, 1);
			withdraw(packFor(Stop.ARM_COMPOST_PATCH), ItemID.BUCKET_SUPERCOMPOST, 7);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ARM_DUNG_PATCH);
			consume(ItemID.FEUD_CAMEL_POOH_BUCKET, 3);
			myArmDung = 3;
			visitMidCheckpoint(Stop.ARM_COMPOST_PATCH);
			consume(ItemID.BUCKET_SUPERCOMPOST, 4);
			myArmCompost = 4;
			updateBag();
			assertTrue(packFor(Stop.ARM_COMPOST_PATCH).entries.stream().anyMatch(entry ->
				entry.getItemId() == ItemID.BUCKET_SUPERCOMPOST && entry.getQuantity() == 3));
			consume(ItemID.BUCKET_SUPERCOMPOST, 3);
			myArmCompost = 7;
			myArmStage = 120;
			updateBag();
			visitMidCheckpoint(Stop.ARM_TRIP);
			myArmStage = 150;
			visitMidCheckpoint(Stop.ARM_BARNABY);
			myArmStage = 160;
			client.position = Stop.ARM_BRIMHAVEN.destination;
			visitMidCheckpoint(Stop.ARM_BRIMHAVEN);
			myArmStage = 170;
			visitMidCheckpoint(Stop.ARM_TAI);
			myArmStage = 180;
			visitMidCheckpoint(Stop.ARM_TUBERS);
			assertEquals(60, myArmFavour);
			myArmFavour = 0;
			myArmStage = 190;
			visitMidCheckpoint(Stop.ARM_TUBERS);
			receiveGhostItem(ItemID.MYARM_HARDYTUBERS);
			myArmStage = 210;
			visitMidCheckpoint(Stop.ARM_RETURN);
			myArmStage = 220;
			client.position = Stop.ARM_BARNABY.destination;

			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ownedBoots, ItemID.MYARM_HARDYTUBERS, ItemID.SPADE));
			var equipment = packFor(Stop.ARM_ROC_PREP);
			withdraw(equipment, ItemID.RAKE, 1);
			withdraw(equipment, ItemID.DIBBER, 1);
			withdraw(equipment, ItemID.BUCKET_SUPERCOMPOST, 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 30);
			withdrawCombatStock(ItemID.SHARK, 7);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ARM_ROC_PREP);
			myArmStage = 240;
			visitMidCheckpoint(Stop.ARM_RAKE);
			consume(ItemID.RAKE, 1);
			myArmPlanting = 6;
			visitMidCheckpoint(Stop.ARM_PLANT);
			consume(ItemID.MYARM_HARDYTUBERS, 1);
			completedFlags.add(VarbitID.MYARM_TUBERS);
			visitMidCheckpoint(Stop.ARM_DIBBER);
			consume(ItemID.DIBBER, 1);
			myArmPlanting = 9;
			visitMidCheckpoint(Stop.ARM_CARE);
			consume(ItemID.BUCKET_SUPERCOMPOST, 1);
			myArmStage = 250;
			visitMidCheckpoint(Stop.ARM_BABY);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 6);
			consume(ItemID.SHARK, 2);
			myArmStage = 260;
			visitMidCheckpoint(Stop.ARM_GIANT);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 17);
			consume(ItemID.SHARK, 4);
			myArmStage = 270;
			visitMidCheckpoint(Stop.ARM_SPADE);
			consume(ItemID.SPADE, 1);
			myArmStage = 280;
			visitMidCheckpoint(Stop.ARM_HARVEST);
			for (int tool : List.of(ItemID.SPADE, ItemID.RAKE, ItemID.DIBBER)) receiveGhostItem(tool);
			myArmStage = 290;
			visitMidCheckpoint(Stop.ARM_BURNT);
			myArmStage = 310;
			visitMidCheckpoint(Stop.ARM_FINISH);
			client.xp.put(Skill.FARMING, client.observedXp(Skill.FARMING) + 5_000);
			client.xp.put(Skill.HERBLORE, client.observedXp(Skill.HERBLORE) + 10_000);
			journal.put(quest.getId(), 2);
			points++;
		}

		void replayColdWar()
		{
			var quest = QuestHelperQuest.COLD_WAR;
			Map.of(Skill.HUNTER, 10, Skill.AGILITY, 30, Skill.CRAFTING, 30, Skill.CONSTRUCTION, 34, Skill.THIEVING, 15)
				.forEach((skill, level) -> assertTrue(client.client.getRealSkillLevel(skill) >= level));
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			var lookout = packFor(Stop.COLD_START);
			withdraw(lookout, ItemID.PLANK_OAK, 10);
			withdraw(lookout, ItemID.NAILS, 10);
			withdraw(lookout, ItemID.HAMMER, 1);
			withdraw(lookout, ItemID.SPADE, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.COLD_START);
			journal.put(quest.getId(), 0);
			coldWarStage = 5;
			visitMidCheckpoint(Stop.COLD_TELEPORT);
			client.position = ColdWarProgress.LANDING;
			visitMidCheckpoint(Stop.COLD_BUILD);
			consume(ItemID.PLANK_OAK, 10);
			consume(ItemID.NAILS, 10);
			completedFlags.add(VarbitID.PENG_MULTI_HIDE);
			updateBag();
			visitMidCheckpoint(Stop.COLD_CAMOUFLAGE);
			assertEquals(1, quantity(ItemID.SPADE));
			coldWarStage = 10;
			visitMidCheckpoint(Stop.COLD_WATCH);
			coldWarStage = 15;
			visitMidCheckpoint(Stop.COLD_REPORT_HIDE);
			coldWarStage = 20;
			assertNotNull(midRegionalRoute().coldWar.boat(Stop.COLD_DOCK));
			visitMidCheckpoint(Stop.COLD_DOCK);
			coldWarStage = 25;

			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			var suit = packFor(Stop.COLD_SUIT);
			for (int ingredient : List.of(ItemID.POH_CLOCKWORK_MECHANISM, ItemID.WOODPLANK, ItemID.SILK))
				withdraw(suit, ingredient, 1);
			withdrawCombatStock(ItemID.RAW_COD, 1);
			withdrawCombatStock(ItemID.FEATHER, 5);
			withdrawCombatStock(ItemID.PLANK_MAHOGANY, 1);
			withdrawCombatStock(ItemID.LEATHER, 1);
			boolean crossbow = bankStock.getOrDefault(ItemID.XBOWS_CROSSBOW_RUNITE, 0) > 0
				&& bankStock.getOrDefault(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 0) >= 9 && client.client.getRealSkillLevel(Skill.RANGED) >= 61;
			int weapon = crossbow ? ItemID.XBOWS_CROSSBOW_RUNITE : ItemID.SHORTBOW;
			int ammunition = crossbow ? ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE : ItemID.BRONZE_ARROW;
			int shots = crossbow ? 9 : 40;
			int food = bankStock.getOrDefault(ItemID.SHARK, 0) >= 3 ? ItemID.SHARK : ItemID.TROUT;
			withdrawCombatStock(weapon, 1);
			withdrawCombatStock(ammunition, shots);
			withdrawCombatStock(food, 3);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.COLD_SUIT);
			for (int ingredient : List.of(ItemID.POH_CLOCKWORK_MECHANISM, ItemID.WOODPLANK, ItemID.SILK)) consume(ingredient, 1);
			receiveGhostItem(ItemID.PENG_SUIT_UNWOUND);
			clockmakersBenchUsed = true;
			visitMidCheckpoint(Stop.COLD_SHOW_SUIT);
			coldWarStage = 30;
			client.position = ColdWarProgress.LANDING;
			visitMidCheckpoint(Stop.COLD_RUINS);
			coldWarStage = 35;
			client.position = Stop.COLD_SHOW_SUIT.destination;
			assertEquals(0, client.worn.length);
			setPenguinDisguise(true);
			visitMidCheckpoint(Stop.COLD_ZOO);
			receiveGhostItem(ItemID.PENG_REPORT_1);
			coldWarStage = 45;
			visitMidCheckpoint(Stop.COLD_ZOO_EXIT);
			setPenguinDisguise(false);
			visitMidCheckpoint(Stop.COLD_SHEEP);
			setPenguinDisguise(true);
			coldWarStage = 50;
			visitMidCheckpoint(Stop.COLD_ZOO_TRAVEL);
			setPenguinDisguise(false);
			client.position = Stop.COLD_SHOW_SUIT.destination;
			setPenguinDisguise(true);
			visitMidCheckpoint(Stop.COLD_PHRASE);
			consume(ItemID.RAW_COD, 1);
			coldWarStage = 55;
			setPenguinDisguise(false);
			visitMidCheckpoint(Stop.COLD_TELL_SHEEP);
			setPenguinDisguise(true);
			receiveGhostItem(ItemID.PENG_REPORT_2);
			coldWarStage = 60;
			setPenguinDisguise(false);
			visitMidCheckpoint(Stop.COLD_FRED);
			coldWarStage = 65;
			visitMidCheckpoint(Stop.COLD_COWBELL);
			receiveGhostItem(ItemID.PENG_COWBELL);
			visitMidCheckpoint(Stop.COLD_OUTPOST);
			setPenguinDisguise(true);
			coldWarStage = 70;
			setPenguinDisguise(false);
			assertTrue(packFor(Stop.COLD_LARRY_ICE).entries.stream().anyMatch(entry ->
				entry.getItemId() == ItemID.SWAMP_TAR && entry.getAction() == TripSupplies.Action.OBTAIN));
			client.position = new WorldPoint(3206, 3171, 0); // The earlier lighthouse repair used the banked swamp tar.
			receiveGhostItem(ItemID.SWAMP_TAR);
			client.position = Stop.COLD_LARRY_ICE.destination;
			visitMidCheckpoint(Stop.COLD_LARRY_ICE);
			client.position = ColdWarProgress.LANDING;
			setPenguinDisguise(true);
			visitMidCheckpoint(Stop.COLD_KGP);
			coldWarStage = 75;
			visitMidCheckpoint(Stop.COLD_NOODLE);
			coldWarStage = 80;
			visitMidCheckpoint(Stop.COLD_TRADE);
			consume(ItemID.SWAMP_TAR, 1);
			consume(ItemID.FEATHER, 5);
			receiveGhostItem(ItemID.PENG_ID);
			receiveGhostItem(ItemID.PENG_REPORT_3);
			coldWarStage = 85;
			visitMidCheckpoint(Stop.COLD_PAPERS);
			assertEquals(1, quantity(ItemID.PENG_ID));
			coldWarStage = 90;
			visitMidCheckpoint(Stop.COLD_DEBRIEF);
			for (int report : ColdWarProgress.REPORTS) consume(report, 1);
			coldWarStage = 100;
			visitMidCheckpoint(Stop.COLD_COURSE);
			coldWarStage = 105;
			setPenguinDisguise(false);
			client.position = ColdWarProgress.LANDING;
			visitMidCheckpoint(Stop.COLD_ARMY);
			coldWarStage = 110;
			setPenguinDisguise(true);
			visitMidCheckpoint(Stop.COLD_BARDS);
			coldWarStage = 115;
			setPenguinDisguise(false);
			client.position = ColdWarProgress.LANDING;
			visitMidCheckpoint(Stop.COLD_BONGOS);
			consume(ItemID.PLANK_MAHOGANY, 1);
			consume(ItemID.LEATHER, 1);
			receiveGhostItem(ItemID.PENG_BONGOS);
			setPenguinDisguise(true);
			visitMidCheckpoint(Stop.COLD_INSTRUMENTS);
			consume(ItemID.PENG_BONGOS, 1);
			consume(ItemID.PENG_COWBELL, 1);
			coldWarStage = 120;
			visitMidCheckpoint(Stop.COLD_CONTROLS);
			client.position = Stop.COLD_WAR_ROOM.destination;
			visitMidCheckpoint(Stop.COLD_WAR_ROOM);
			setPenguinDisguise(false);
			consume(ItemID.PENG_SUIT_UNWOUND, 1);
			coldWarStage = 125;
			visitMidCheckpoint(Stop.COLD_ICELORDS);
			assertEquals(1, quantity(weapon));
			consume(ammunition, shots);
			consume(food, 3);
			coldWarStage = 130;
			visitMidCheckpoint(Stop.COLD_ESCAPE);
			client.position = ColdWarProgress.LANDING;
			visitMidCheckpoint(Stop.COLD_FINISH);
			Map.of(Skill.AGILITY, 5_000, Skill.CRAFTING, 2_000, Skill.CONSTRUCTION, 1_500)
				.forEach((skill, reward) -> client.xp.put(skill, client.observedXp(skill) + reward));
			journal.put(quest.getId(), 2);
			points++;
		}

		private void setPenguinDisguise(boolean disguised)
		{
			if (disguised)
			{
				assertEquals(0, client.worn.length);
				assertEquals(1, quantity(ItemID.PENG_SUIT_UNWOUND));
				completedFlags.add(VarbitID.PENG_TRANSMOG);
			}
			else completedFlags.remove(VarbitID.PENG_TRANSMOG);
			updateBag();
		}

		void replayMakingFriendsWithMyArm()
		{
			replayMakingFriendsWithMyArm(false);
		}

		private void replayMakingFriendsWithMyArm(boolean fromEarlyGame)
		{
			var quest = QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM;
			for (var prerequisite : List.of(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE, QuestHelperQuest.COLD_WAR,
				QuestHelperQuest.SWAN_SONG, QuestHelperQuest.ROMEO__JULIET))
				assertEquals(2, journal.get(prerequisite.getId()));
			if (fromEarlyGame) observeCheckpointSkillGate(Stop.WEISS_START, Skill.FIREMAKING, 66, false);
			assertTrue(client.client.getRealSkillLevel(Skill.FIREMAKING) >= 66);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			withdraw(packFor(Stop.WEISS_START), ItemID.DEATH_CLIMBINGBOOTS, 1);
			equipGhostItem(ItemID.DEATH_CLIMBINGBOOTS);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WEISS_START);
			journal.put(quest.getId(), 0);
			weissStage = 10;
			visitMidCheckpoint(Stop.WEISS_MY_ARM);
			weissStage = 20;
			visitMidCheckpoint(Stop.WEISS_LARRY);
			weissStage = 25;
			visitMidCheckpoint(Stop.WEISS_LARRY_READY);
			weissStage = 30;
			visitMidCheckpoint(Stop.WEISS_SAIL);
			weissStage = 35;
			client.position = WeissProgress.LANDING;
			visitMidCheckpoint(Stop.WEISS_WRECK);
			var salvage = packFor(Stop.WEISS_WRECK);
			for (int tool : List.of(ItemID.ROPE, ItemID.BRONZE_PICKAXE))
			{
				assertTrue(salvage.entries.stream().anyMatch(entry -> entry.getItemId() == tool && entry.getAction() == TripSupplies.Action.OBTAIN));
				receiveGhostItem(tool);
			}
			visitMidCheckpoint(Stop.WEISS_MINE_ATTEMPT);
			weissStage = 40;
			if (fromEarlyGame) observeCheckpointSkillGate(Stop.WEISS_CLIMB, Skill.AGILITY, 68, true);
			visitMidCheckpoint(Stop.WEISS_CLIMB);
			assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 68);
			consume(ItemID.ROPE, 1);
			weissStage = 45;
			visitMidCheckpoint(Stop.WEISS_LEDGE);
			weissStage = 46;
			visitMidCheckpoint(Stop.WEISS_BOULDER);
			weissStage = 50;
			visitMidCheckpoint(Stop.WEISS_SNEAK);
			weissStage = 65;
			visitMidCheckpoint(Stop.WEISS_STONES);
			observeWeissStoneScene();
			weissStage = 70;
			if (fromEarlyGame) observeCheckpointSkillGate(Stop.WEISS_CLEAR, Skill.MINING, 72, true);
			visitMidCheckpoint(Stop.WEISS_CLEAR);
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 72);
			assertEquals(1, quantity(ItemID.BRONZE_PICKAXE));
			weissStage = 75;
			client.position = Stop.WEISS_BOULDER.destination;
			visitMidCheckpoint(Stop.WEISS_MOTHER);
			weissStage = 85;
			visitMidCheckpoint(Stop.WEISS_PLAN);
			weissStage = 110;
			openBankAt(new WorldPoint(3092, 3245, 0));
			depositExcept(Set.of());
			var materials = packFor(Stop.WEISS_WISE);
			withdraw(materials, ItemID.PLANK_MAHOGANY, 5);
			for (int item : List.of(ItemID.CLOTH, ItemID.HAMMER, ItemID.POH_SAW)) withdraw(materials, item, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WEISS_WISE);
			weissStage = 120;
			visitMidCheckpoint(Stop.WEISS_BUILD_COFFIN);
			assertTrue(client.client.getBoostedSkillLevel(Skill.CONSTRUCTION) >= 35);
			consume(ItemID.PLANK_MAHOGANY, 5);
			consume(ItemID.CLOTH, 1);
			client.xp.merge(Skill.CONSTRUCTION, 715, Integer::sum);
			weissStage = 122;
			client.position = new WorldPoint(3273, 3370, 0);
			receiveGhostItem(ItemID.CADAVABERRIES);
			visitMidCheckpoint(Stop.WEISS_POTION);
			consume(ItemID.CADAVABERRIES, 1);
			receiveGhostItem(ItemID.MY2ARM_POTION);
			weissStage = 132;
			visitMidCheckpoint(Stop.WEISS_WISE_POTION);
			consume(ItemID.MY2ARM_POTION, 1);
			weissStage = 135;
			openBankAt(new WorldPoint(3092, 3245, 0));
			depositExcept(Set.of());
			int weapon = fromEarlyGame ? ItemID.BLISTERWOOD_FLAIL : ItemID.XBOWS_CROSSBOW_RUNITE;
			int food = fromEarlyGame ? ItemID.SWORDFISH : ItemID.SHARK;
			withdrawCombatStock(weapon, 1);
			if (fromEarlyGame) equipGhostItem(weapon);
			else withdrawCombatStock(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 18);
			withdrawCombatStock(food, fromEarlyGame ? 10 : 5);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WEISS_COFFIN);
			receiveGhostItem(ItemID.MY2ARM_COFFIN);
			client.position = WeissProgress.DOCK;
			assertEquals(WeissProgress.LANDING, midRegionalRoute().weiss.boat(Stop.WEISS_CAVE_RETURN).arrival);
			visitMidCheckpoint(Stop.WEISS_CAVE_RETURN);
			client.position = Stop.WEISS_BOULDER.destination;
			visitMidCheckpoint(Stop.WEISS_DELIVERY);
			consume(ItemID.MY2ARM_COFFIN, 1);
			weissStage = 140;
			visitMidCheckpoint(Stop.WEISS_PRISON_PLAN);
			weissStage = 145;
			visitMidCheckpoint(Stop.WEISS_PRISON);
			client.position = Stop.WEISS_MUSHROOM.destination;
			weissInstance = true;
			visitMidCheckpoint(Stop.WEISS_MUSHROOM);
			weissStage = 150;
			visitMidCheckpoint(Stop.WEISS_SNOWFLAKE);
			weissStage = 155;
			visitMidCheckpoint(Stop.WEISS_DONT_KNOW);
			if (fromEarlyGame) assertTrue(wearing(weapon));
			else
			{
				assertEquals(1, quantity(weapon));
				consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 7);
			}
			consume(food, fromEarlyGame ? 4 : 2);
			weissStage = 160;
			client.position = Stop.WEISS_FILL.destination;
			visitMidCheckpoint(Stop.WEISS_FILL);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.BUCKET_WATER);
			weissStage = 165;
			visitMidCheckpoint(Stop.WEISS_EXTINGUISH);
			consume(ItemID.BUCKET_WATER, 1);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			weissStage = 170;
			visitMidCheckpoint(Stop.WEISS_FIGHT_MOTHER);
			if (!fromEarlyGame) consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 11);
			consume(food, fromEarlyGame ? 6 : 3);
			weissStage = 175;
			weissInstance = false;
			visitMidCheckpoint(Stop.WEISS_AFTER_MY_ARM);
			weissStage = 178;
			visitMidCheckpoint(Stop.WEISS_AFTER_WISE);
			weissStage = 180;
			visitMidCheckpoint(Stop.WEISS_AFTER_SNOW);
			weissStage = 185;
			visitMidCheckpoint(Stop.WEISS_DUNG);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.MY2ARM_GOATPOO);
			visitMidCheckpoint(Stop.WEISS_DUNG_HAND);
			consume(ItemID.MY2ARM_GOATPOO, 1);
			weissStage = 190;
			visitMidCheckpoint(Stop.WEISS_DUNG_HAND);
			receiveGhostItem(ItemID.MY2ARM_BOOK);
			weissStage = 195;
			visitMidCheckpoint(Stop.WEISS_NOTES);
			assertEquals(1, quantity(ItemID.MY2ARM_BOOK));
			weissStage = 196;
			visitMidCheckpoint(Stop.WEISS_FINISH);
			Map.of(Skill.MINING, 50_000, Skill.AGILITY, 50_000, Skill.FIREMAKING, 40_000, Skill.CONSTRUCTION, 10_000)
				.forEach((skill, reward) -> client.xp.put(skill, client.observedXp(skill) + reward));
			journal.put(quest.getId(), 2);
			weissStage = 200;
			points += 2;
		}

		private void observeWeissStoneScene()
		{
			var world = mock(WorldView.class);
			var scene = mock(Scene.class);
			when(client.client.getTopLevelWorldView()).thenReturn(world);
			when(world.getScene()).thenReturn(scene);
			when(world.getBaseX()).thenReturn(4800);
			when(world.getBaseY()).thenReturn(6000);
			when(world.getSizeX()).thenReturn(16);
			when(world.getSizeY()).thenReturn(16);
			when(world.isInstance()).thenReturn(true);
			int templateX = (2736 / 8) << 14;
			when(world.getInstanceTemplateChunks()).thenReturn(new int[][][] {
				{{templateX | ((5800 / 8) << 3), templateX | ((5808 / 8) << 3)}, {-1, -1}}
			});
			var tiles = new Tile[1][16][16];
			for (int y = 3; y < 9; y++)
			{
				var tile = mock(Tile.class);
				var stone = mock(GameObject.class);
				when(stone.getId()).thenReturn(ObjectID.MY2ARM_CAVE_STEPPINGSTONE_0);
				when(tile.getGameObjects()).thenReturn(new GameObject[]{stone});
				tiles[0][1][y] = tile;
			}
			when(scene.getTiles()).thenReturn(tiles);
		}

		void replaySecretsOfTheNorth()
		{
			replaySecretsOfTheNorth(false);
		}

		private void replaySecretsOfTheNorth(boolean fromEarlyGame)
		{
			var quest = QuestHelperQuest.SECRETS_OF_THE_NORTH;
			for (var prerequisite : List.of(QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM, QuestHelperQuest.HAZEEL_CULT,
				QuestHelperQuest.DEVIOUS_MINDS, QuestHelperQuest.THE_GENERALS_SHADOW))
				assertEquals(2, journal.get(prerequisite.getId()), prerequisite.getName());
			if (fromEarlyGame) observeCheckpointSkillGate(Stop.NORTH_START, Skill.HUNTER, 56, false);
			Map.of(Skill.AGILITY, 69, Skill.THIEVING, 64, Skill.HUNTER, 56)
				.forEach((skill, level) -> assertTrue(client.client.getRealSkillLevel(skill) >= level));
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			withdraw(packFor(Stop.NORTH_BAR), ItemID.COINS, 100);
			withdraw(packFor(Stop.NORTH_LOCK), ItemID.LOCKPICK, 1);
			int bow = fromEarlyGame ? ItemID.DTTD_BONE_CROSSBOW : ItemID.XBOWS_CROSSBOW_RUNITE;
			int bolts = fromEarlyGame ? ItemID.DTTD_BONE_CROSSBOW_BOLT : ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE;
			int food = fromEarlyGame ? ItemID.SWORDFISH : ItemID.SHARK;
			int poison = fromEarlyGame ? ItemID._2DOSEANTIPOISON : ItemID.ANTIVENOM4;
			withdrawCombatStock(bow, 1);
			if (fromEarlyGame) equipGhostItem(bow);
			withdrawCombatStock(bolts, fromEarlyGame ? 260 : 34);
			withdrawCombatStock(food, fromEarlyGame ? 15 : 9);
			withdrawCombatStock(poison, 1);
			if (fromEarlyGame)
			{
				for (int rune : List.of(ItemID.WATERRUNE, ItemID.CHAOSRUNE, ItemID.DEATHRUNE)) withdrawCombatStock(rune, 120);
				withdrawCombatStock(ItemID._2DOSEPRAYERRESTORE, 4);
			}
			client.bankOpen = false;

			visitMidCheckpoint(Stop.NORTH_START);
			journal.put(quest.getId(), 0);
			northStage = 2;
			visitMidCheckpoint(Stop.NORTH_UPSTAIRS);
			northStage = 6;
			visitMidCheckpoint(Stop.NORTH_BODY);
			completedFlags.add(VarbitID.SOTN_INSPECTED_BODY);
			visitMidCheckpoint(Stop.NORTH_WINDOW);
			completedFlags.add(VarbitID.SOTN_INSPECTED_WINDOW);
			visitMidCheckpoint(Stop.NORTH_WALL);
			completedFlags.add(VarbitID.SOTN_INSPECTED_WALL);
			visitMidCheckpoint(Stop.NORTH_CHEST);
			completedFlags.add(VarbitID.SOTN_INSPECTED_CHEST);
			northStage = 8;
			visitMidCheckpoint(Stop.NORTH_REPORT);
			northStage = 14;
			visitMidCheckpoint(Stop.NORTH_BAR);
			consume(ItemID.COINS, 100);
			northStage = 20;
			var trail = List.of(Stop.NORTH_BARRELS, Stop.NORTH_BOULDER_ONE, Stop.NORTH_BUSH_ONE,
				Stop.NORTH_STUMP, Stop.NORTH_BOULDER_TWO, Stop.NORTH_BUSH_TWO);
			var clues = List.of(VarbitID.SOTN_HUNTING_TRAIL_1, VarbitID.SOTN_HUNTING_TRAIL_2, VarbitID.SOTN_HUNTING_TRAIL_3,
				VarbitID.SOTN_HUNTING_TRAIL_4, VarbitID.SOTN_HUNTING_TRAIL_5, VarbitID.SOTN_HUNTING_TRAIL_6);
			for (int index = 0; index < trail.size(); index++)
			{
				visitMidCheckpoint(trail.get(index));
				completedFlags.add(clues.get(index));
			}
			visitMidCheckpoint(Stop.NORTH_EVELOT);
			consume(bolts, fromEarlyGame ? 30 : 7);
			consume(food, fromEarlyGame ? 3 : 2);
			if (fromEarlyGame) observeNorthPrayerRestore();
			northStage = 28;
			visitMidCheckpoint(Stop.NORTH_EVELOT_REPORT);
			northStage = 30;
			visitMidCheckpoint(Stop.NORTH_RAFT);
			client.position = Stop.NORTH_CULTIST.destination;
			visitMidCheckpoint(Stop.NORTH_CULTIST);
			northStage = 32;
			visitMidCheckpoint(Stop.NORTH_HAZEEL);
			northStage = 36;
			client.position = Stop.NORTH_RAFT.destination;
			visitMidCheckpoint(Stop.NORTH_GUARD);
			northStage = 38;
			visitMidCheckpoint(Stop.NORTH_CLAUS);
			northStage = 40;
			visitMidCheckpoint(Stop.NORTH_SHELVES);
			northStage = 42;
			visitMidCheckpoint(Stop.NORTH_LOCK);
			assertEquals(1, quantity(ItemID.LOCKPICK));
			receiveGhostItem(ItemID.SOTN_CREST_SKETCH);
			northStage = 48;
			visitMidCheckpoint(Stop.NORTH_READ);
			northStage = 50;
			visitMidCheckpoint(Stop.NORTH_RAFT_RETURN);
			client.position = Stop.NORTH_HAZEEL.destination;
			visitMidCheckpoint(Stop.NORTH_SCROLL);
			northStage = 54;

			client.position = WeissProgress.DOCK;
			assertEquals(WeissProgress.LANDING, midRegionalRoute().north.toWeiss(Stop.NORTH_BIG_FISH).arrival);
			client.position = WeissProgress.LANDING;
			visitMidCheckpoint(Stop.NORTH_BIG_FISH);
			northStage = 56;
			visitMidCheckpoint(Stop.NORTH_SNOWFLAKE);
			northStage = 58;
			visitMidCheckpoint(Stop.NORTH_QUESTIONS);
			northStage = 62;
			visitMidCheckpoint(Stop.NORTH_DESCEND);
			client.position = Stop.NORTH_PRISON.destination;
			visitMidCheckpoint(Stop.NORTH_PRISON);
			client.position = Stop.NORTH_ASSASSIN.destination;
			visitMidCheckpoint(Stop.NORTH_ASSASSIN);
			assertEquals(1, quantity(poison));
			consume(poison, 1);
			receiveGhostItem(fromEarlyGame ? ItemID._1DOSEANTIPOISON : ItemID.ANTIVENOM3);
			consume(bolts, fromEarlyGame ? 72 : 9);
			consume(food, fromEarlyGame ? 5 : 3);
			if (fromEarlyGame) observeNorthPrayerRestore();
			northStage = 68;
			visitMidCheckpoint(Stop.NORTH_KHAZARD);
			northStage = 70;
			visitMidCheckpoint(Stop.NORTH_VAULT_HAZEEL);
			northStage = 72;
			visitMidCheckpoint(Stop.NORTH_HANDLE);
			receiveGhostItem(ItemID.SOTN_GHORROCK_LEVER);
			visitMidCheckpoint(Stop.NORTH_NORTH_GATE);
			completedFlags.add(VarbitID.SOTN_GHORROCK_GATE_1);
			visitMidCheckpoint(Stop.NORTH_LEVER);
			consume(ItemID.SOTN_GHORROCK_LEVER, 1);
			northLever = 1;
			visitMidCheckpoint(Stop.NORTH_PULL);
			northLever = 2;
			visitMidCheckpoint(Stop.NORTH_PILLAR);
			receiveGhostItem(ItemID.SOTN_GHORROCK_SHARD_1);
			visitMidCheckpoint(Stop.NORTH_CENTRE);
			completedFlags.add(VarbitID.SOTN_GHORROCK_GATE_2);
			visitMidCheckpoint(Stop.NORTH_ICY_CHEST);
			receiveGhostItem(ItemID.SOTN_GHORROCK_ICY_CHEST);
			visitMidCheckpoint(Stop.NORTH_TINDERBOX);
			receiveGhostItem(ItemID.TINDERBOX);
			visitMidCheckpoint(Stop.NORTH_BRAZIERS);
			completedFlags.add(VarbitID.SOTN_GHORROCK_BRAZIER_CHEST);
			visitMidCheckpoint(Stop.NORTH_WEST_CHEST);
			receiveGhostItem(ItemID.SOTN_GHORROCK_SHARD_2);
			visitMidCheckpoint(Stop.NORTH_JEWEL);
			consume(ItemID.SOTN_GHORROCK_SHARD_1, 1);
			consume(ItemID.SOTN_GHORROCK_SHARD_2, 1);
			receiveGhostItem(ItemID.SOTN_GHORROCK_JEWEL);
			visitMidCheckpoint(Stop.NORTH_KEY);
			consume(ItemID.SOTN_GHORROCK_JEWEL, 1);
			consume(ItemID.SOTN_GHORROCK_ICY_CHEST, 1);
			receiveGhostItem(ItemID.SOTN_GHORROCK_KEY);
			northStage = 76;
			visitMidCheckpoint(Stop.NORTH_SOUTH);
			assertEquals(1, quantity(ItemID.SOTN_GHORROCK_KEY));
			northStage = 78;
			visitMidCheckpoint(Stop.NORTH_CREVICE);
			client.position = Stop.NORTH_CREATURE.destination;
			visitMidCheckpoint(Stop.NORTH_CREATURE);
			if (fromEarlyGame) fightTheStrangeCreatureWithEarlySupplies(bow, bolts, food);
			else
			{
				consume(bolts, 18);
				consume(food, 4);
			}
			northStage = 82;
			visitMidCheckpoint(Stop.NORTH_JHALLAN);
			northStage = 86;
			client.position = Stop.NORTH_TELEPORT.destination;
			visitMidCheckpoint(Stop.NORTH_TELEPORT);
			completedFlags.add(VarbitID.SOTN_ARDOUGNE_TELEPORT);
			client.position = Stop.NORTH_FINISH.destination;
			northStage = 88;
			visitMidCheckpoint(Stop.NORTH_FINISH);
			Map.of(Skill.AGILITY, 60_000, Skill.THIEVING, 50_000, Skill.HUNTER, 40_000)
				.forEach((skill, reward) -> client.xp.put(skill, client.observedXp(skill) + reward));
			journal.put(quest.getId(), 2);
			points += 2;
		}

		private void observeNorthPrayerRestore()
		{
			int dose = quantity(ItemID._1DOSEPRAYERRESTORE) > 0 ? ItemID._1DOSEPRAYERRESTORE : ItemID._2DOSEPRAYERRESTORE;
			consume(dose, 1);
			receiveGhostItem(dose == ItemID._2DOSEPRAYERRESTORE ? ItemID._1DOSEPRAYERRESTORE : ItemID.VIAL_EMPTY);
		}

		private void fightTheStrangeCreatureWithEarlySupplies(int bow, int bolts, int food)
		{
			assertTrue(wearing(bow));
			assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 58);
			assertEquals(1, client.client.getVarbitValue(VarbitID.SPELLBOOK));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 52);
			// Observe the melee form and its spell costs before the ranged form, shield and final ranged phase.
			for (int rune : List.of(ItemID.WATERRUNE, ItemID.CHAOSRUNE, ItemID.DEATHRUNE)) consume(rune, 120);
			consume(food, 3);
			observeNorthPrayerRestore();
			consume(bolts, 95);
			consume(food, 2);
			observeNorthPrayerRestore();
			consume(bolts, 20);
			observeNorthPrayerRestore();
			consume(bolts, 30);
			consume(food, 2);
			observeNorthPrayerRestore();
		}

		void openTheBloodMoonRoute() throws Exception
		{
			var quest = QuestHelperQuest.THE_BLOOD_MOON_RISES;
			assertReviewedQuestStart(quest);
			openBankAt(DRAYNOR_BANK);
			depositExcept(Set.of());
			withdrawCombatStock(ItemID.DRAKANS_MEDALLION, 1);
			withdrawCombatStock(ItemID.BLISTERWOOD_FLAIL, 1);
			withdrawCombatStock(ItemID.DTTD_BONE_CROSSBOW, 1);
			withdrawCombatStock(ItemID.DTTD_BONE_CROSSBOW_BOLT, 60);
			withdrawCombatStock(ItemID.SWORDFISH, 14);
			withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 2);
			var disguise = List.of(ItemID.VYRELORD_TORSO, ItemID.VYRELORD_LEGS, ItemID.VYRELORD_SHOES);
			for (int piece : disguise)
				if (bankStock.getOrDefault(piece, 0) > 0) withdrawCombatStock(piece, 1);
			client.bankOpen = false;
			client.position = Stop.SIN_GRAVE_BOAT.destination;
			crossBloodMoonGraveyard(Stop.BLOOD_START.destination);
			bloodStep(Stop.BLOOD_START, 4);
			journal.put(quest.getId(), 0);
			crossBloodMoonGraveyard(Stop.BLOOD_IVAN.destination);
			bloodStep(Stop.BLOOD_IVAN, 6);
			for (int piece : disguise)
			{
				if (quantity(piece) == 0) receiveGhostItem(piece);
				equipGhostItem(piece);
			}
			bloodStep(Stop.BLOOD_HIDEOUT_SHRINE, 10);
			assertTrue(disguise.stream().allMatch(this::wearing));
			visitMidCheckpoint(Stop.BLOOD_AMBUSH);
			client.position = BloodMoonProgress.ambushArrival();
			assertEquals(1, quantity(ItemID.BLISTERWOOD_FLAIL));
			assertEquals(1, quantity(ItemID.DTTD_BONE_CROSSBOW));
			consume(ItemID.DTTD_BONE_CROSSBOW_BOLT, 42);
			consume(ItemID.SWORDFISH, 7);
			observeBloodMoonPrayerDose();
			bloodMoonStage = 14;
			bloodStep(Stop.BLOOD_AMBUSH_REPORT, 16);
			bloodStep(Stop.BLOOD_SLEPE, 18);
			bloodStep(Stop.BLOOD_ROY, 20);
			bloodStep(Stop.BLOOD_MANOR, 26);
			consume(ItemID.SWORDFISH, 3);
			bloodStep(Stop.BLOOD_PATER, 28);
			receiveGhostItem(ItemID.MYQ6_SQUIRE_JOURNAL);
			bloodStep(Stop.BLOOD_JOURNAL, 30);
			assertEquals(1, quantity(ItemID.MYQ6_SQUIRE_JOURNAL));
			bloodStep(Stop.BLOOD_DISCUSS_JOURNAL, 32);
			bloodStep(Stop.BLOOD_PATER_MONKS, 38);
			consume(ItemID.SWORDFISH, 2);
			bloodStep(Stop.BLOOD_PATER_BOOKS, 40);
			var plinthOrder = List.of(ItemID.MYQ6_ERYSAIL_JOURNAL, ItemID.MYQ6_FRIAR_JOURNAL, ItemID.MYQ6_DERYGULL_JOURNAL,
				ItemID.MYQ6_IRIANDUL_JOURNAL, ItemID.MYQ6_SARL_JOURNAL, ItemID.MYQ6_ESSIANDAR_JOURNAL);
			for (int book : plinthOrder) receiveGhostItem(book);
			for (int book : plinthOrder) consume(book, 1);
			receiveGhostItem(ItemID.MYQ6_IVANDIS_WRITINGS);
			bloodStep(Stop.BLOOD_WRITINGS, 46);
			assertEquals(1, quantity(ItemID.MYQ6_IVANDIS_WRITINGS));
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of(ItemID.DRAKANS_MEDALLION, ItemID.BLISTERWOOD_FLAIL));
			depositWornEquipment();
			withdraw(packFor(Stop.BLOOD_TUNNEL), ItemID.BRONZE_PICKAXE, 1);
			withdrawCombatStock(ItemID.SWORDFISH, 12);
			withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 1);
			withdrawCombatStock(ItemID.TINDERBOX, 1);
			withdrawCombatStock(ItemID.RUNE_AXE, 1);
			client.bankOpen = false;
			bloodStep(Stop.BLOOD_TOMB, 50);
			bloodStep(Stop.BLOOD_TUNNEL, 54);
			assertEquals(1, quantity(ItemID.BRONZE_PICKAXE));
			bloodStep(Stop.BLOOD_DAEYALT, 66);
			consume(ItemID.SWORDFISH, 5);
			observeBloodMoonPrayerDose();
			assertFalse(midRegionalRoute().bloodMoon.castleTeleportUnlocked);
			bloodStep(Stop.BLOOD_CASTLE_SHRINE, 68);
			assertEquals(1, quantity(ItemID.DRAKANS_MEDALLION));
			completedFlags.add(VarbitID.CASTLE_DRAKAN_TELEPORT);
			assertTrue(midRegionalRoute().bloodMoon.castleTeleportUnlocked);
		}

		private void crossBloodMoonGraveyard(WorldPoint destination)
		{
			var boat = SinsProgress.graveyardBoat(client.position, destination);
			assertNotNull(boat);
			assertEquals(0, boat.coins);
			client.position = boat.departure;
			client.position = boat.arrival;
		}

		private void bloodStep(Stop checkpoint, int nextStage)
		{
			visitMidCheckpoint(checkpoint);
			bloodMoonStage = nextStage;
		}

		private void observeBloodMoonPrayerDose()
		{
			consume(ItemID._3DOSEPRAYERRESTORE, 1);
			inventory.merge(ItemID._2DOSEPRAYERRESTORE, 1, Integer::sum);
			updateBag();
		}

		void crossCastleDrakanAndEscape()
		{
			bloodStep(Stop.BLOOD_PORTAL, 72);
			completedFlags.add(VarbitID.IN_VAMPYRIUM);
			bloodStep(Stop.BLOOD_CASTLE_GALLERY, 74);
			bloodStep(Stop.BLOOD_CASTLE_FREE, 76);
			bloodStep(Stop.BLOOD_CASTLE_IVAN, 78);
			visitMidCheckpoint(Stop.BLOOD_STOCKPILE);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			assertTrue(freeSlots() >= 8);
			var basinOrder = List.of(ItemID.CASTLE_DRAKAN_CLOUDY_GREY_POTION, ItemID.CASTLE_DRAKAN_WEIGHTLESS_BLACK_POTION,
				ItemID.CASTLE_DRAKAN_THICK_RED_POTION, ItemID.CASTLE_DRAKAN_COLD_WHITE_POTION);
			for (int potion : basinOrder) receiveGhostItem(potion);
			for (int potion : basinOrder) consume(potion, 1);
			receiveGhostItem(ItemID.CASTLE_DRAKAN_ANCIENT_SYMBOL);
			receiveGhostItem(ItemID.CASTLE_DRAKAN_ANCIENT_SHIELD);
			consume(ItemID.CASTLE_DRAKAN_ANCIENT_SYMBOL, 1);
			consume(ItemID.CASTLE_DRAKAN_ANCIENT_SHIELD, 1);
			receiveGhostItem(ItemID.CASTLE_DRAKAN_SHIELD_WITH_SYMBOL);
			consume(ItemID.CASTLE_DRAKAN_SHIELD_WITH_SYMBOL, 1);
			receiveGhostItem(ItemID.CASTLE_DRAKAN_LAB_KEY);
			assertEquals(1, quantity(ItemID.CASTLE_DRAKAN_LAB_KEY));
			inventory.put(ItemID.CASTLE_DRAKAN_VIAL_OF_BLOOD, 3);
			inventory.put(ItemID.CASTLE_DRAKAN_PURE_ESSENCE, 3);
			inventory.put(ItemID.CASTLE_DRAKAN_VIAL_OF_WATER, 2);
			updateBag();
			int potential = 0;
			for (int pair = 0; pair < 2; pair++)
			{
				potential += refineBloodMoonVial(ItemID.CASTLE_DRAKAN_VIAL_OF_BLOOD, ItemID.CASTLE_DRAKAN_PURE_ESSENCE, 17);
			}
			potential += refineBloodMoonVial(ItemID.CASTLE_DRAKAN_VIAL_OF_BLOOD, ItemID.CASTLE_DRAKAN_VIAL_OF_WATER, 13);
			potential += refineBloodMoonVial(ItemID.CASTLE_DRAKAN_PURE_ESSENCE, ItemID.CASTLE_DRAKAN_VIAL_OF_WATER, 6);
			assertEquals(53, potential);
			consume(ItemID.CASTLE_DRAKAN_LAB_KEY, 1);
			bloodMoonStage = 82;
			bloodStep(Stop.BLOOD_LEAVE_CASTLE, 84);
			visitMidCheckpoint(Stop.BLOOD_COG);
			receiveGhostItem(ItemID.SANGVESTI_CRANK_WHEEL);
			receiveGhostItem(ItemID.SANGVESTI_VITUR_KEY);
			receiveGhostItem(ItemID.SANGVESTI_BOLT_CUTTERS);
			receiveGhostItem(ItemID.SANGVESTI_MYRMEL_KEY_TOOTH);
			receiveGhostItem(ItemID.SANGVESTI_MYRMEL_KEY_LOOP);
			consume(ItemID.SANGVESTI_MYRMEL_KEY_TOOTH, 1);
			consume(ItemID.SANGVESTI_MYRMEL_KEY_LOOP, 1);
			receiveGhostItem(ItemID.SANGVESTI_MYRMEL_KEY);
			receiveGhostItem(ItemID.SANGVESTI_JOVKAI_KEY);
			for (int tool : List.of(ItemID.SANGVESTI_CRANK_WHEEL, ItemID.SANGVESTI_VITUR_KEY, ItemID.SANGVESTI_BOLT_CUTTERS,
				ItemID.SANGVESTI_MYRMEL_KEY, ItemID.SANGVESTI_JOVKAI_KEY)) consume(tool, 1);
			receiveGhostItem(ItemID.SANGVESTI_COG);
			completedFlags.add(VarbitID.MYQ6_VANESCULA_DRAKAN_FOUND_THE_COG);
			bloodStep(Stop.BLOOD_BRIDGE, 90);
			consume(ItemID.SANGVESTI_COG, 1);
			takeVampyriumSupplies(3, 1, 0);
			bloodStep(Stop.BLOOD_DRAKAN_ONE, 92);
			assertEquals(1, quantity(ItemID.BLISTERWOOD_FLAIL));
			consume(ItemID.VAMPYRIUM_SLIMY_POTION_4, 2);
			consume(ItemID.VAMPYRIUM_CHUNKY_POTION_4, 1);
			bloodStep(Stop.BLOOD_FOREST, 98);
			assertEquals(1, quantity(ItemID.RUNE_AXE));
			consume(ItemID.VAMPYRIUM_SLIMY_POTION_4, 1);
			inventory.put(ItemID.SOTFA_FOREST_DEAD_BLOOD_SERPENT, 3);
			updateBag();
			consume(ItemID.SOTFA_FOREST_DEAD_BLOOD_SERPENT, 3);
			receiveGhostItem(ItemID.SOTFA_FOREST_ROPE);
			consume(ItemID.SOTFA_FOREST_ROPE, 1);
			updateBag();
		}

		private int refineBloodMoonVial(int first, int second, int potential)
		{
			consume(first, 1);
			consume(second, 1);
			receiveGhostItem(ItemID.CASTLE_DRAKAN_CHEMICAL_VIAL);
			consume(ItemID.CASTLE_DRAKAN_CHEMICAL_VIAL, 1);
			return potential;
		}

		private void takeVampyriumSupplies(int slimy, int chunky, int frothy)
		{
			assertTrue(completedFlags.contains(VarbitID.IN_VAMPYRIUM));
			assertTrue(freeSlots() >= slimy + chunky + frothy);
			if (slimy > 0) inventory.merge(ItemID.VAMPYRIUM_SLIMY_POTION_4, slimy, Integer::sum);
			if (chunky > 0) inventory.merge(ItemID.VAMPYRIUM_CHUNKY_POTION_4, chunky, Integer::sum);
			if (frothy > 0) inventory.merge(ItemID.VAMPYRIUM_FROTHY_POTION_4, frothy, Integer::sum);
			updateBag();
		}

		void prepareTheHallowedFlailAndDefendTheRefuge()
		{
			bloodStep(Stop.BLOOD_EFARITAY, 102);
			visitMidCheckpoint(Stop.BLOOD_STEW);
			for (int item : List.of(ItemID.MYQ6_LEAVES, ItemID.BOWL_EMPTY, ItemID.POTATO, ItemID.RAW_IMPALER_MEAT)) receiveGhostItem(item);
			assertTrue(client.client.getRealSkillLevel(Skill.COOKING) >= 72);
			consume(ItemID.BOWL_EMPTY, 1);
			receiveGhostItem(ItemID.BOWL_WATER);
			consume(ItemID.BOWL_WATER, 1);
			consume(ItemID.POTATO, 1);
			receiveGhostItem(ItemID.STEW1);
			consume(ItemID.RAW_IMPALER_MEAT, 1);
			receiveGhostItem(ItemID.COOKED_MEAT);
			consume(ItemID.STEW1, 1);
			consume(ItemID.COOKED_MEAT, 1);
			receiveGhostItem(ItemID.UNCOOKED_STEW);
			consume(ItemID.UNCOOKED_STEW, 1);
			receiveGhostItem(ItemID.STEW);
			consume(ItemID.STEW, 1);
			consume(ItemID.MYQ6_LEAVES, 1);
			receiveGhostItem(ItemID.MYQ6_STEW);
			bloodStep(Stop.BLOOD_FEED, 106);
			consume(ItemID.MYQ6_STEW, 1);
			receiveGhostItem(ItemID.MYQ6_HALLOWED_MARKS);
			bloodMoonStage = 110;
			visitMidCheckpoint(Stop.BLOOD_DIAMOND);
			assertTrue(freeSlots() >= packFor(Stop.BLOOD_DIAMOND).leaveFree);
			for (int item : List.of(ItemID.HAMMER, ItemID.CHISEL, ItemID.KNIFE, ItemID.BLISTERWOOD_LOGS,
				ItemID.SILVER_SICKLE_BLESSED, ItemID.DIAMOND, ItemID.POH_TABLET_ENCHANTDIAMOND)) receiveGhostItem(item);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 64);
			consume(ItemID.SILVER_SICKLE_BLESSED, 1);
			consume(ItemID.DIAMOND, 1);
			receiveGhostItem(ItemID.SILVER_SICKLE_DIAMOND);
			visitMidCheckpoint(Stop.BLOOD_ENCHANT);
			consume(ItemID.SILVER_SICKLE_DIAMOND, 1);
			consume(ItemID.POH_TABLET_ENCHANTDIAMOND, 1);
			receiveGhostItem(ItemID.SILVER_SICKLE_DIAMOND_ENCHANTED);
			visitMidCheckpoint(Stop.BLOOD_CARVE);
			consume(ItemID.SILVER_SICKLE_DIAMOND_ENCHANTED, 1);
			consume(ItemID.BLISTERWOOD_LOGS, 1);
			receiveGhostItem(ItemID.BLISTERWOOD_SICKLE_ENHANCED);
			visitMidCheckpoint(Stop.BLOOD_HALLOWED_FLAIL);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 72);
			assertFalse(wearing(ItemID.BLISTERWOOD_FLAIL));
			for (int item : List.of(ItemID.BLISTERWOOD_SICKLE_ENHANCED, ItemID.BLISTERWOOD_FLAIL, ItemID.MYQ6_HALLOWED_MARKS)) consume(item, 1);
			receiveGhostItem(ItemID.HALLOWED_FLAIL);
			bloodStep(Stop.BLOOD_HELP_ALLIES, 114);
			assertTrue(client.client.getRealSkillLevel(Skill.FLETCHING) >= 70);
			receiveGhostItem(ItemID.BLISTERWOOD_LOGS);
			consume(ItemID.BLISTERWOOD_LOGS, 1);
			inventory.put(ItemID.BLISTERWOOD_STAKE, 5);
			consume(ItemID.BLISTERWOOD_STAKE, 5);
			visitMidCheckpoint(Stop.BLOOD_DEFEND);
			takeVampyriumSupplies(5, 2, 1);
			receiveGhostItem(ItemID.MYQ6_BALLISTA);
			consume(ItemID.MYQ6_BALLISTA, 1);
			consume(ItemID.VAMPYRIUM_SLIMY_POTION_4, 2);
			bloodMoonStage = 122;
			visitMidCheckpoint(Stop.BLOOD_DRAKAN_TWO);
			equipGhostItem(ItemID.HALLOWED_FLAIL);
			assertTrue(wearing(ItemID.HALLOWED_FLAIL));
			consume(ItemID.VAMPYRIUM_SLIMY_POTION_4, 3);
			consume(ItemID.VAMPYRIUM_CHUNKY_POTION_4, 1);
			consume(ItemID.VAMPYRIUM_FROTHY_POTION_4, 1);
			completedFlags.remove(VarbitID.IN_VAMPYRIUM);
			bloodMoonStage = 126;
			updateBag();
		}

		void completeBloodMoonFinale() throws Exception
		{
			bloodStep(Stop.BLOOD_WOODS, 128);
			bloodStep(Stop.BLOOD_BURGH, 132);
			openBankAt(MorytaniaRoute.BURGH_BANK);
			depositExcept(Set.of(ItemID.DRAKANS_MEDALLION));
			depositWornEquipment();
			withdrawCombatStock(ItemID.ARKAN_BLADE, 1);
			withdrawCombatStock(ItemID.DTTD_BONE_CROSSBOW, 1);
			withdrawCombatStock(ItemID.DTTD_BONE_CROSSBOW_BOLT, 100);
			withdrawCombatStock(ItemID.STAFF_OF_WATER, 1);
			withdrawCombatStock(ItemID.CHAOSRUNE, 72);
			withdrawCombatStock(ItemID.DEATHRUNE, 36);
			withdrawCombatStock(ItemID.SWORDFISH, 16);
			withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 2);
			client.bankOpen = false;
			bloodStep(Stop.BLOOD_THEATRE, 136);
			visitMidCheckpoint(Stop.BLOOD_THEATRE_FIGHT);
			assertEquals(1, quantity(ItemID.ARKAN_BLADE));
			assertEquals(1, quantity(ItemID.DTTD_BONE_CROSSBOW));
			assertEquals(1, quantity(ItemID.STAFF_OF_WATER));
			assertEquals(1, activeSpellbook);
			// Two Nylocas waves, then the observed style switches against Vasilias.
			for (int wave : List.of(18, 18, 36))
			{
				consume(ItemID.DTTD_BONE_CROSSBOW_BOLT, wave);
				consume(ItemID.CHAOSRUNE, 24);
				consume(ItemID.DEATHRUNE, 12);
				consume(ItemID.SWORDFISH, 3);
			}
			consume(ItemID.SWORDFISH, 4); // The Maiden fight uses the melee setup.
			observeBloodMoonPrayerDose();
			bloodMoonStage = 138;
			bloodStep(Stop.BLOOD_THEATRE_REPORT, 140);
			resupplyBloodMoonMelee(12);
			bloodStep(Stop.BLOOD_WYRD, 148);
			assertTrue(wearing(ItemID.HALLOWED_FLAIL));
			consume(ItemID.SWORDFISH, 8);
			observeBloodMoonPrayerDose();
			bloodStep(Stop.BLOOD_FENCE, 152);
			resupplyBloodMoonMelee(16);
			bloodStep(Stop.BLOOD_DRAKAN_THREE, 156);
			assertTrue(wearing(ItemID.HALLOWED_FLAIL));
			consume(ItemID.SWORDFISH, 11);
			observeBloodMoonPrayerDose();
			bloodStep(Stop.BLOOD_DRAKAN_REPORT, 158);
			var castle = BloodMoonProgress.medallion(client.position, Stop.BLOOD_CASTLE_REPORT.destination);
			assertNotNull(castle);
			assertTrue(midRegionalRoute().bloodMoon.castleTeleportUnlocked);
			assertEquals(1, quantity(ItemID.DRAKANS_MEDALLION));
			client.position = castle.arrival;
			bloodStep(Stop.BLOOD_CASTLE_REPORT, 164);
			client.position = Stop.SIN_GRAVE_BOAT.destination;
			crossBloodMoonGraveyard(Stop.BLOOD_FINAL_PORTAL.destination);
			bloodStep(Stop.BLOOD_FINAL_PORTAL, 168);
			completedFlags.add(VarbitID.IN_VAMPYRIUM);
			bloodStep(Stop.BLOOD_FINAL_SUPPLIES, 170);
			takeVampyriumSupplies(9, 3, 1);
			visitMidCheckpoint(Stop.BLOOD_FINAL_FIGHT);
			assertTrue(wearing(ItemID.HALLOWED_FLAIL));
			// Observe supply use through the opening, blood-wave and spear-dash phases.
			for (int slimy : List.of(2, 3, 4))
			{
				consume(ItemID.VAMPYRIUM_SLIMY_POTION_4, slimy);
				consume(ItemID.VAMPYRIUM_CHUNKY_POTION_4, 1);
				updateBag();
			}
			consume(ItemID.VAMPYRIUM_FROTHY_POTION_4, 1);
			completedFlags.remove(VarbitID.IN_VAMPYRIUM);
			bloodMoonStage = 174;
			updateBag();
			bloodStep(Stop.BLOOD_FINISH, 176);
			assertTrue(freeSlots() >= 2);
			receiveGhostItem(ItemID.MYQ6_XP_TOME);
			receiveGhostItem(ItemID.SUNSPEAR);
			claimReviewedRewards(QuestHelperQuest.THE_BLOOD_MOON_RISES, 4, Map.of());
			assertEquals(-1, queuedIndex(observe(), Stop.BLOOD_FINISH));
		}

		private void resupplyBloodMoonMelee(int portions)
		{
			openBankAt(MorytaniaRoute.BURGH_BANK);
			depositExcept(Set.of(ItemID.DRAKANS_MEDALLION));
			if (!wearing(ItemID.HALLOWED_FLAIL))
			{
				withdrawCombatStock(ItemID.HALLOWED_FLAIL, 1);
				equipGhostItem(ItemID.HALLOWED_FLAIL);
			}
			withdrawCombatStock(ItemID.SWORDFISH, portions);
			withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 1);
			client.bankOpen = false;
		}

		void researchDesertTreasureTwo()
		{
			var quest = QuestHelperQuest.DESERT_TREASURE_II;
			for (var prerequisite : List.of(QuestHelperQuest.DESERT_TREASURE, QuestHelperQuest.SECRETS_OF_THE_NORTH,
				QuestHelperQuest.ENAKHRAS_LAMENT, QuestHelperQuest.TEMPLE_OF_THE_EYE, QuestHelperQuest.THE_GARDEN_OF_DEATH,
				QuestHelperQuest.BELOW_ICE_MOUNTAIN, QuestHelperQuest.HIS_FAITHFUL_SERVANTS))
				assertEquals(2, journal.get(prerequisite.getId()));
			Map.of(Skill.MAGIC, 75, Skill.FIREMAKING, 75, Skill.THIEVING, 70,
				Skill.HERBLORE, 62, Skill.RUNECRAFT, 60, Skill.CONSTRUCTION, 60)
				.forEach((skill, level) -> assertTrue(client.client.getRealSkillLevel(skill) >= level));

			activeSpellbook = 0;
			visitMidCheckpoint(Stop.DT2_BOOK);
			activeSpellbook = 1;
			visitMidCheckpoint(Stop.DT2_START);
			journal.put(quest.getId(), 0);
			desertTwoStage = 4;
			visitMidCheckpoint(Stop.DT2_ASGARNIA);
			desertTwoStage = 6;
			var inspect = new LinkedHashMap<Stop, Integer>();
			inspect.put(Stop.DT2_PLAQUE, VarbitID.DT2_VAULT_PLAQUE);
			inspect.put(Stop.DT2_STATUE_V, VarbitID.DT2_VAULT_STATUE_VARDORVIS);
			inspect.put(Stop.DT2_STATUE_W, VarbitID.DT2_VAULT_STATUE_WHISPERER);
			inspect.put(Stop.DT2_STATUE_D, VarbitID.DT2_VAULT_STATUE_SUCELLUS);
			inspect.put(Stop.DT2_STATUE_L, VarbitID.DT2_VAULT_STATUE_PERSERIYA);
			inspect.forEach((checkpoint, flag) -> {
				visitMidCheckpoint(checkpoint);
				completedFlags.add(flag);
			});
			desertTwoStage = 8;
			visitMidCheckpoint(Stop.DT2_REPORT);
			desertTwoStage = 10;
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(desertTwoBlade(), 1);
			withdrawCombatStock(desertTwoFood(), 3);
			var warRoom = packFor(Stop.DT2_BALANDO);
			if (earlyDesert)
			{
				warRoom.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
					&& ItemCollections.PICKAXES.getItems().contains(entry.getItemId())).findFirst()
					.ifPresent(entry -> withdraw(warRoom, entry.getItemId(), 1));
			}
			Map.of(ItemID.DEATHRUNE, 8, ItemID.CHAOSRUNE, 16, ItemID.AIRRUNE, 3, ItemID.BLOODRUNE, 2,
				ItemID.SOULRUNE, 2, ItemID.FIRERUNE, 2, ItemID.WATERRUNE, 4)
				.forEach((rune, amount) -> withdraw(warRoom, rune, amount));
			client.bankOpen = false;
			visitMidCheckpoint(Stop.DT2_BALANDO);
			desertTwoStage = 12;
			visitMidCheckpoint(Stop.DT2_WINCH);
			client.position = Stop.DT2_BANIKAN.destination;
			visitMidCheckpoint(Stop.DT2_BANIKAN);
			desertTwoStage = 18;
			if (ItemCollections.PICKAXES.getItems().stream().noneMatch(item -> quantity(item) > 0))
			{
				visitMidCheckpoint(Stop.DT2_PICKAXE);
				receiveGhostItem(ItemID.BRONZE_PICKAXE);
			}
			visitMidCheckpoint(Stop.DT2_MINE);
			desertTwoStage = 20;
			client.position = Stop.DT2_GUARDIAN.destination;
			visitMidCheckpoint(Stop.DT2_GUARDIAN);
			assertTrue(ItemCollections.PICKAXES.getItems().stream().anyMatch(item -> quantity(item) > 0));
			assertEquals(1, quantity(desertTwoBlade()));
			consume(desertTwoFood(), 2);
			desertTwoStage = 24;
			visitMidCheckpoint(Stop.DT2_BANIKAN_DOWN);
			desertTwoStage = 28;
			visitMidCheckpoint(Stop.DT2_GOLEM);
			desertTwoStage = 30;
			castAtTotem(Stop.DT2_BLOOD, VarbitID.DT2_WAR_ROOM_BLOOD_TOTEM, Map.of(ItemID.BLOODRUNE, 2));
			castAtTotem(Stop.DT2_SHADOW, VarbitID.DT2_WAR_ROOM_SHADOW_TOTEM, Map.of(ItemID.AIRRUNE, 1, ItemID.SOULRUNE, 2));
			castAtTotem(Stop.DT2_SMOKE, VarbitID.DT2_WAR_ROOM_SMOKE_TOTEM, Map.of(ItemID.AIRRUNE, 2, ItemID.FIRERUNE, 2));
			castAtTotem(Stop.DT2_ICE, VarbitID.DT2_WAR_ROOM_ICE_TOTEM, Map.of(ItemID.WATERRUNE, 4));
			visitMidCheckpoint(Stop.DT2_CELLS);
			receiveGhostItem(ItemID.DT2_UNCHARGED_CELL);
			visitMidCheckpoint(Stop.DT2_IMBUE);
			consume(ItemID.DT2_UNCHARGED_CELL, 1);
			receiveGhostItem(ItemID.DT2_CHARGED_CELL);
			visitMidCheckpoint(Stop.DT2_CHARGE);
			consume(ItemID.DT2_CHARGED_CELL, 1);
			updateBag();
			desertTwoStage = 32;
			visitMidCheckpoint(Stop.DT2_PUZZLE);
			desertTwoStage = 34;
			visitMidCheckpoint(Stop.DT2_OPERATE);
			desertTwoStage = 36;
			var records = new LinkedHashMap<Stop, Integer>();
			records.put(Stop.DT2_RECORD_V, VarbitID.DT2_WAR_ROOM_SEARCH_VARDORVIS);
			records.put(Stop.DT2_RECORD_L, VarbitID.DT2_WAR_ROOM_SEARCH_PERSERIYA);
			records.put(Stop.DT2_RECORD_D, VarbitID.DT2_WAR_ROOM_SEARCH_SUCELLUS);
			records.put(Stop.DT2_RECORD_W, VarbitID.DT2_WAR_ROOM_SEARCH_WHISPERER);
			records.forEach((checkpoint, flag) -> {
				visitMidCheckpoint(checkpoint);
				completedFlags.add(flag);
			});
			desertTwoStage = 38;
			visitMidCheckpoint(Stop.DT2_FROST);
			desertTwoStage = 42;
		}

		private void castAtTotem(Stop totem, int flag, Map<Integer, Integer> extraRunes)
		{
			visitMidCheckpoint(totem);
			assertEquals(1, activeSpellbook);
			consume(ItemID.DEATHRUNE, 2);
			consume(ItemID.CHAOSRUNE, 4);
			extraRunes.forEach(this::consume);
			completedFlags.add(flag);
			updateBag();
		}

		void replayVardorvisExpedition()
		{
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			withdrawCombatStock(desertTwoBlade(), 1);
			withdrawCombatStock(desertTwoFood(), earlyDesert ? 17 : 8);
			if (earlyDesert)
			{
				withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 1);
				withdrawCombatStock(ItemID.DEATHRUNE, 24);
				withdrawCombatStock(ItemID.CHAOSRUNE, 48);
				withdrawCombatStock(ItemID.WATERRUNE, 48);
			}
			client.bankOpen = false;
			visitDesertTwoExpedition(Stop.DT2_V_ELISSA);
			vardorvisStage = 4;
			visitDesertTwoExpedition(Stop.DT2_V_BARUS);
			vardorvisStage = 6;
			visitDesertTwoExpedition(Stop.DT2_V_NOTE);
			receiveGhostItem(ItemID.DT2_KASONDE_POTION);
			vardorvisStage = 8;
			visitDesertTwoExpedition(Stop.DT2_V_DRINK);
			consume(ItemID.DT2_KASONDE_POTION, 1);
			vardorvisStage = 10;
			visitDesertTwoExpedition(Stop.DT2_V_BOAT);
			vardorvisStage = 16;
			client.position = Stop.DT2_V_KASONDE.destination;
			visitDesertTwoExpedition(Stop.DT2_V_KASONDE);
			vardorvisStage = 18;
			visitDesertTwoExpedition(Stop.DT2_V_DEFEND);
			assertEquals(1, quantity(desertTwoBlade()));
			if (earlyDesert)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 60);
				observeDesertTwoFreezes(7);
			}
			consume(desertTwoFood(), earlyDesert ? 3 : 1);
			vardorvisStage = 22;
			visitDesertTwoExpedition(Stop.DT2_V_REPORT);
			vardorvisStage = 24;
			visitDesertTwoExpedition(Stop.DT2_V_HERB);
			receiveGhostItem(ItemID.DT2_STRANGLEWOOD_HERB);
			completedFlags.add(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_1);
			visitDesertTwoExpedition(Stop.DT2_V_BERRY);
			receiveGhostItem(ItemID.DT2_STRANGLEWOOD_BERRIES);
			completedFlags.add(VarbitID.DT2_STRANGLEWOOD_INGREDIENT_2);
			visitDesertTwoExpedition(Stop.DT2_V_DEFEND_HERB);
			if (earlyDesert) observeDesertTwoFreezes(5);
			consume(desertTwoFood(), earlyDesert ? 3 : 2);
			vardorvisStage = 34;
			visitDesertTwoExpedition(Stop.DT2_V_SERUM);
			receiveGhostItem(ItemID.DT2_STRANGLEWOOD_POTION_UNFINISHED_1);
			consume(ItemID.DT2_STRANGLEWOOD_POTION_UNFINISHED_1, 1);
			consume(ItemID.DT2_STRANGLEWOOD_HERB, 1);
			consume(ItemID.DT2_STRANGLEWOOD_BERRIES, 1);
			receiveGhostItem(ItemID.DT2_STRANGLEWOOD_POTION);
			consume(ItemID.DT2_STRANGLEWOOD_POTION, 1);
			vardorvisStage = 38;
			visitDesertTwoExpedition(Stop.DT2_V_BOSS);
			if (earlyDesert) equipGhostItem(desertTwoBlade());
			consume(desertTwoFood(), earlyDesert ? 7 : 3);
			if (earlyDesert) observeDesertTwoPrayerDose();
			vardorvisStage = 42;
			visitDesertTwoExpedition(Stop.DT2_V_KEY);
			receiveGhostItem(ItemID.DT2_STRANGLEWOOD_KEY);
			client.position = Stop.DT2_V_FIGHT_K.destination;
			consume(ItemID.DT2_STRANGLEWOOD_KEY, 1);
			vardorvisStage = 48;
			visitDesertTwoExpedition(Stop.DT2_V_FIGHT_K);
			consume(desertTwoFood(), earlyDesert ? 4 : 2);
			vardorvisStage = 50;
			visitDesertTwoExpedition(Stop.DT2_V_MEDALLION);
			receiveGhostItem(ItemID.DT2_MEDALLION_VARDORVIS);
			vardorvisStage = 54;
			visitDesertTwoExpedition(Stop.DT2_V_RETURN);
			consume(ItemID.DT2_MEDALLION_VARDORVIS, 1);
			updateBag();
			vardorvisStage = 56;
		}

		private int desertTwoBlade()
		{
			return earlyDesert ? ItemID.ARKAN_BLADE : ItemID.RUNE_SWORD;
		}

		private int desertTwoFood()
		{
			return earlyDesert ? ItemID.SWORDFISH : ItemID.SHARK;
		}

		private int desertTwoBolts()
		{
			if (!earlyDesert) return ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE;
			return account.isIronman() ? ItemID.SLAYER_BROAD_BOLT : ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED;
		}

		private void observeDesertTwoFreezes(int casts)
		{
			assertEquals(1, activeSpellbook);
			assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 70);
			consume(ItemID.DEATHRUNE, casts * 2);
			consume(ItemID.CHAOSRUNE, casts * 4);
			consume(ItemID.WATERRUNE, casts * 4);
		}

		private void observeDesertTwoPrayerDose()
		{
			consume(ItemID._3DOSEPRAYERRESTORE, 1);
			inventory.merge(ItemID._2DOSEPRAYERRESTORE, 1, Integer::sum);
			updateBag();
		}

		void replayLeviathanExpedition()
		{
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			if (earlyDesert) depositWornEquipment();
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			withdrawCombatStock(desertTwoBolts(), earlyDesert ? 75 : 24);
			withdrawCombatStock(desertTwoFood(), earlyDesert ? 16 : 8);
			if (earlyDesert) withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 1);
			var leviathanEquipment = packFor(Stop.DT2_L_TEMPLE);
			// The standard profile banked its facemask after Desert Treasure I. The Ironman used a gas mask.
			int mask = account.isIronman() ? ItemID.GASMASK : ItemID.SLAYER_FACEMASK;
			if (earlyDesert)
			{
				mask = leviathanEquipment.entries.stream()
					.filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
						&& AncientTreasureProgress.MASKS.contains(entry.getItemId()))
					.findFirst().orElseThrow().getItemId();
			}
			withdraw(leviathanEquipment, mask, 1);
			var shadowRunes = Map.of(ItemID.DEATHRUNE, 2, ItemID.CHAOSRUNE, 4, ItemID.SOULRUNE, 2, ItemID.AIRRUNE, 1);
			shadowRunes
				.forEach((rune, amount) -> withdraw(leviathanEquipment, rune, amount));
			if (earlyDesert) shadowRunes.forEach((rune, amount) -> withdrawCombatStock(rune, 3 * amount));
			client.bankOpen = false;
			visitDesertTwoExpedition(Stop.DT2_L_TEMPLE);
			leviathanStage = 4;
			client.position = Stop.DT2_L_DEMONS.destination;
			visitDesertTwoExpedition(Stop.DT2_L_DEMONS);
			equipGhostItem(mask);
			assertTrue(wearing(mask));
			consume(desertTwoBolts(), 5);
			consume(desertTwoFood(), 2);
			leviathanStage = 8;
			visitDesertTwoExpedition(Stop.DT2_L_PERSTEN);
			leviathanStage = 14;
			replayScarChamber(Stop.DT2_L_TABLET1, Stop.DT2_L_TETHER, Stop.DT2_L_CATALYST, Stop.DT2_L_GROWTH,
				Stop.DT2_L_BOAT1, ItemID.DT2_SCAR_MAZE_1_TABLET, 18);
			replayScarChamber(Stop.DT2_L_TABLET2, Stop.DT2_L_AXON, Stop.DT2_L_NERVES, Stop.DT2_L_SUMMON,
				Stop.DT2_L_BOAT2, ItemID.DT2_SCAR_MAZE_2_TABLET, 26);
			replayScarChamber(Stop.DT2_L_TABLET3, Stop.DT2_L_MEMORY, Stop.DT2_L_LEECH, Stop.DT2_L_TREE,
				Stop.DT2_L_BOAT3, ItemID.DT2_SCAR_MAZE_3_TABLET, 34);
			visitDesertTwoExpedition(Stop.DT2_L_READY);
			leviathanStage = 38;
			visitDesertTwoExpedition(Stop.DT2_L_BOSS);
			assertEquals(1, quantity(ItemID.XBOWS_CROSSBOW_RUNITE));
			assertEquals(1, activeSpellbook);
			shadowRunes.forEach((rune, amount) -> consume(rune, amount * (earlyDesert ? 4 : 1)));
			consume(desertTwoBolts(), earlyDesert ? 70 : 19);
			consume(desertTwoFood(), earlyDesert ? 11 : 6);
			if (earlyDesert) observeDesertTwoPrayerDose();
			leviathanStage = 42;
			visitDesertTwoExpedition(Stop.DT2_L_MEDALLION);
			receiveGhostItem(ItemID.DT2_MEDALLION_PERSERIYA);
			leviathanStage = 48;
			visitDesertTwoExpedition(Stop.DT2_L_RETURN);
			consume(ItemID.DT2_MEDALLION_PERSERIYA, 1);
			updateBag();
			leviathanStage = 50;
		}

		private void replayScarChamber(Stop entry, Stop first, Stop second, Stop third, Stop exit, int tablet, int tabletPhase)
		{
			// Challenge flags from the previous room can remain set until the next tablet is read.
			visitDesertTwoExpedition(entry);
			var completionFlags = List.of(VarbitID.DT2_SCAR_MAZE_CHALLENGE_1_DONE,
				VarbitID.DT2_SCAR_MAZE_CHALLENGE_2_DONE, VarbitID.DT2_SCAR_MAZE_CHALLENGE_3_DONE);
			completedFlags.removeAll(completionFlags);
			leviathanStage = tabletPhase;
			var challenges = List.of(first, second, third);
			for (int index = 0; index < challenges.size(); index++)
			{
				visitDesertTwoExpedition(challenges.get(index));
				completedFlags.add(completionFlags.get(index));
			}
			visitDesertTwoExpedition(exit);
			// The fixture observes only the in-game item receipts and consumption during the guided room exit.
			for (int supplies : List.of(ItemID.DT2_SCAR_CHEST_KEY, tablet, ItemID.DT2_SCAR_GUNPOWDER)) receiveGhostItem(supplies);
			if (quantity(ItemID.TINDERBOX) == 0) receiveGhostItem(ItemID.TINDERBOX);
			consume(ItemID.DT2_SCAR_CHEST_KEY, 1);
			consume(ItemID.DT2_SCAR_GUNPOWDER, 1);
			updateBag();
			leviathanStage = tabletPhase + 2;
			client.position = Stop.DT2_L_PERSTEN.destination;
		}

		void replayDukeExpedition()
		{
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(desertTwoBlade(), 1);
			withdrawCombatStock(desertTwoFood(), earlyDesert ? 16 : 8);
			if (earlyDesert) withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 1);
			client.bankOpen = false;
			client.position = WeissProgress.DOCK;
			assertEquals(WeissProgress.LANDING, WeissProgress.arrival(client.position, false).arrival);
			client.position = WeissProgress.LANDING;
			visitDesertTwoExpedition(Stop.DT2_D_WEISS);
			client.position = Stop.DT2_D_PRISON.destination;
			visitDesertTwoExpedition(Stop.DT2_D_PRISON);
			dukeStage = 10;
			var confiscated = Map.copyOf(inventory);
			inventory.clear();
			updateBag();
			client.position = Stop.DT2_D_CELL.destination;
			visitDesertTwoExpedition(Stop.DT2_D_CELL);
			assertEquals(0, client.bag.length);
			receiveGhostItem(ItemID.DT2_GHORROCK_CELL_NOTE);
			receiveGhostItem(ItemID.DT2_GHORROCK_CELL_KNIFE);
			receiveGhostItem(ItemID.DT2_GHORROCK_LOCKPICK);
			dukeStage = 20;
			visitDesertTwoExpedition(Stop.DT2_D_GATE);
			assertEquals(1, quantity(ItemID.DT2_GHORROCK_LOCKPICK));
			dukeStage = 24;
			visitDesertTwoExpedition(Stop.DT2_D_SAPPHIRE);
			receiveGhostItem(ItemID.DT2_GHORROCK_SAPPHIRE_KEY);
			visitDesertTwoExpedition(Stop.DT2_D_EMERALD);
			receiveGhostItem(ItemID.DT2_GHORROCK_EMERALD_KEY);
			visitDesertTwoExpedition(Stop.DT2_D_RUBY);
			receiveGhostItem(ItemID.DT2_GHORROCK_RUBY_KEY);
			visitDesertTwoExpedition(Stop.DT2_D_DIAMOND);
			receiveGhostItem(ItemID.DT2_GHORROCK_DIAMOND_KEY);
			visitDesertTwoExpedition(Stop.DT2_D_RECORDS);
			assertEquals(1, quantity(ItemID.DT2_GHORROCK_DIAMOND_KEY));
			confiscated.forEach((item, count) -> inventory.merge(item, count, Integer::sum));
			updateBag();
			dukeStage = 50;
			visitDesertTwoExpedition(Stop.DT2_D_FIREWORK);
			dukeStage = 54;
			visitDesertTwoExpedition(Stop.DT2_D_JHALLAN);
			consume(desertTwoFood(), earlyDesert ? 5 : 3);
			dukeStage = 58;
			visitDesertTwoExpedition(Stop.DT2_D_BOSS);
			assertEquals(1, quantity(desertTwoBlade()));
			consume(desertTwoFood(), earlyDesert ? 8 : 5);
			if (earlyDesert) observeDesertTwoPrayerDose();
			dukeStage = 64;
			visitDesertTwoExpedition(Stop.DT2_D_MEDALLION);
			receiveGhostItem(ItemID.DT2_DUKE_MEDALLION_KEY);
			consume(ItemID.DT2_DUKE_MEDALLION_KEY, 1);
			receiveGhostItem(ItemID.DT2_MEDALLION_SUCELLUS);
			dukeStage = 68;
			visitDesertTwoExpedition(Stop.DT2_D_RETURN);
			consume(ItemID.DT2_MEDALLION_SUCELLUS, 1);
			updateBag();
			dukeStage = 70;
		}

		void replayWhispererExpedition()
		{
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdraw(packFor(Stop.DT2_W_CAMDOZAAL), ItemID.FD_RING_VISIBILITY, 1);
			withdrawCombatStock(ItemID.STAFF_OF_WATER, 1);
			withdrawCombatStock(ItemID.CHAOSRUNE, 280);
			withdrawCombatStock(ItemID.DEATHRUNE, 140);
			withdrawCombatStock(desertTwoFood(), earlyDesert ? 14 : 10);
			if (earlyDesert) withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 2);
			client.bankOpen = false;
			visitDesertTwoExpedition(Stop.DT2_W_CAMDOZAAL);
			assertEquals(2, journal.get(QuestHelperQuest.BELOW_ICE_MOUNTAIN.getId()));
			receiveGhostItem(ItemID.DT2_LASSAR_ROPE);
			whispererStage = 4;
			visitDesertTwoExpedition(Stop.DT2_W_ROPE);
			consume(ItemID.DT2_LASSAR_ROPE, 1);
			whispererStage = 6;
			equipGhostItem(ItemID.FD_RING_VISIBILITY);
			visitDesertTwoExpedition(Stop.DT2_W_BLOCKER);
			receiveGhostItem(ItemID.DT2_LASSAR_SHADOW_BLOCKER_SCHEMATIC);
			completedFlags.add(VarbitID.DT2_LASSAR_SHADOW_BLOCKER_SCHEMATIC);
			visitDesertTwoExpedition(Stop.DT2_W_KETLA);
			consume(ItemID.DT2_LASSAR_SHADOW_BLOCKER_SCHEMATIC, 1);
			receiveGhostItem(ItemID.DT2_SHADOW_BLOCKER);
			receiveGhostItem(ItemID.BLACKSTONE_FRAGMENT);
			whispererStage = 16;
			visitDesertTwoExpedition(Stop.DT2_W_TORCH);
			completedFlags.add(VarbitID.DT2_LASSAR_SHADOW_TORCH_T1_SCHEMATIC);
			receiveGhostItem(ItemID.DT2_SHADOW_TORCH_T1);
			visitDesertTwoExpedition(Stop.DT2_W_IDOL);
			completedFlags.add(VarbitID.DT2_LASSAR_REVITALISING_IDOL_SCHEMATIC);
			receiveGhostItem(ItemID.DT2_REVITALISING_IDOL);
			visitDesertTwoExpedition(Stop.DT2_W_SUPERIOR);
			completedFlags.add(VarbitID.DT2_LASSAR_SHADOW_TORCH_T2_SCHEMATIC);
			consume(ItemID.DT2_SHADOW_TORCH_T1, 1);
			receiveGhostItem(ItemID.DT2_SHADOW_TORCH_T2);
			visitDesertTwoExpedition(Stop.DT2_W_ANIMA);
			completedFlags.add(VarbitID.DT2_LASSAR_ANIMA_PORTAL_SCHEMATIC);
			receiveGhostItem(ItemID.DT2_ANIMA_PORTAL);
			whispererStage = 26;
			visitDesertTwoExpedition(Stop.DT2_W_PERFECT);
			receiveGhostItem(ItemID.DT2_LASSAR_SHADOW_TORCH_T3_SCHEMATIC_FAKE);
			whispererStage = 28;
			visitDesertTwoExpedition(Stop.DT2_W_VISION);
			completedFlags.add(VarbitID.DT2_LASSAR_SHADOW_TORCH_T3_SCHEMATIC);
			consume(ItemID.DT2_LASSAR_SHADOW_TORCH_T3_SCHEMATIC_FAKE, 1);
			consume(ItemID.DT2_SHADOW_TORCH_T2, 1);
			receiveGhostItem(ItemID.DT2_SHADOW_TORCH_T3);
			whispererStage = 42;
			visitDesertTwoExpedition(Stop.DT2_W_BOSS);
			equipGhostItem(ItemID.STAFF_OF_WATER);
			assertTrue(wearing(ItemID.STAFF_OF_WATER));
			assertEquals(1, activeSpellbook);
			consume(ItemID.CHAOSRUNE, 280);
			consume(ItemID.DEATHRUNE, 140);
			consume(desertTwoFood(), earlyDesert ? 11 : 8);
			if (earlyDesert) observeDesertTwoPrayerDose();
			whispererStage = 44;
			visitDesertTwoExpedition(Stop.DT2_W_MEDALLION);
			receiveGhostItem(ItemID.DT2_MEDALLION_WHISPERER);
			whispererStage = 46;
			desertTwoStage = 86;
		}

		void finishDesertTreasureTwo()
		{
			var quest = QuestHelperQuest.DESERT_TREASURE_II;
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of(ItemID.DT2_MEDALLION_WHISPERER));
			depositWornEquipment();
			withdrawCombatStock(desertTwoBlade(), 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			withdrawCombatStock(desertTwoBolts(), earlyDesert ? 30 : 15);
			withdrawCombatStock(desertTwoFood(), earlyDesert ? 18 : 12);
			if (earlyDesert) withdrawCombatStock(ItemID._3DOSEPRAYERRESTORE, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.DT2_AMBUSH);
			assertEquals(1, quantity(ItemID.DT2_MEDALLION_WHISPERER));
			consume(ItemID.DT2_MEDALLION_WHISPERER, 1);
			var confiscated = Map.copyOf(inventory);
			inventory.clear();
			updateBag();
			completedFlags.add(VarbitID.HOLDING_INVENTORY_LOCATION);
			desertTwoStage = 88;
			client.position = Stop.DT2_HAIRPIN.destination;
			visitMidCheckpoint(Stop.DT2_HAIRPIN);
			receiveGhostItem(ItemID.DT2_PURSUER_HAIRCLIP);
			visitMidCheckpoint(Stop.DT2_CELL);
			completedFlags.add(VarbitID.DT2_HIDEOUT_GATE_UNLOCKED);
			visitMidCheckpoint(Stop.DT2_GEAR);
			confiscated.forEach((item, count) -> inventory.merge(item, count, Integer::sum));
			updateBag();
			completedFlags.remove(VarbitID.HOLDING_INVENTORY_LOCATION);
			desertTwoStage = 90;
			visitMidCheckpoint(Stop.DT2_ALTAR);
			desertTwoStage = 92;
			visitMidCheckpoint(Stop.DT2_STRANGER);
			consume(desertTwoFood(), earlyDesert ? 4 : 3);
			desertTwoStage = 94;
			visitMidCheckpoint(Stop.DT2_FINAL_MED);
			receiveGhostItem(ItemID.DT2_MEDALLION_WHISPERER);
			visitMidCheckpoint(Stop.DT2_DESCEND);
			consume(ItemID.DT2_MEDALLION_WHISPERER, 1);
			desertTwoStage = 98;
			client.position = Stop.DT2_WIGHTS.destination;
			visitMidCheckpoint(Stop.DT2_WIGHTS);
			assertEquals(1, quantity(desertTwoBlade()));
			assertEquals(1, quantity(ItemID.XBOWS_CROSSBOW_RUNITE));
			consume(desertTwoBolts(), earlyDesert ? 30 : 15);
			consume(desertTwoFood(), earlyDesert ? 11 : 9);
			if (earlyDesert) observeDesertTwoPrayerDose();
			updateBag();
			desertTwoStage = 112;
			visitMidCheckpoint(Stop.DT2_FINISH);
			assertTrue(freeSlots() >= 4);
			int magicBefore = client.observedXp(Skill.MAGIC);
			receiveGhostItem(ItemID.RING_OF_SHADOWS);
			for (int lamp = 0; lamp < 3; lamp++) receiveGhostItem(ItemID.DT2_REWARD_LAMP);
			journal.put(quest.getId(), 2);
			points += 5;
			assertEquals(magicBefore, client.observedXp(Skill.MAGIC));
			assertEquals(3, quantity(ItemID.DT2_REWARD_LAMP));
		}

		void observeDesertTwoLampSpent(Skill chosenSkill)
		{
			assertTrue(List.of(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS, Skill.RANGED,
				Skill.MAGIC, Skill.PRAYER).contains(chosenSkill));
			assertTrue(client.client.getRealSkillLevel(chosenSkill) >= 60);
			consume(ItemID.DT2_REWARD_LAMP, 1);
			client.xp.put(chosenSkill, client.observedXp(chosenSkill) + 100_000);
			updateBag();
		}

		void replayTearsOfGuthix()
		{
			var quest = QuestHelperQuest.TEARS_OF_GUTHIX;
			assertTrue(points >= 43);
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			var startPack = packFor(Stop.TOG_START);
			int light = startPack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW)
				.mapToInt(TripSupplies.Entry::getItemId).filter(ContactProgress.LIT::contains).findFirst().orElseThrow();
			withdraw(startPack, light, 1);
			boolean needsRope = midRegionalRoute().tears.needsRope();
			if (needsRope) withdraw(packFor(Stop.TOG_START), ItemID.ROPE, 1);
			client.bankOpen = false;
			if (needsRope)
			{
				client.position = new WorldPoint(3169, 3172, 0);
				consume(ItemID.ROPE, 1);
				completedFlags.add(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE);
				when(client.client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE)).thenReturn(1);
			}
			visitMidCheckpoint(Stop.TOG_START);
			journal.put(quest.getId(), 0);
			tearsStage = 1;

			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of(light));
			withdraw(packFor(Stop.TOG_LENS), ItemID.SAPPHIRE, 1);
			withdraw(packFor(Stop.TOG_LIGHT), ItemID.TINDERBOX, 1);
			withdraw(packFor(Stop.TOG_MINE), ItemID.CHISEL, 1);
			int minePickaxe = bankStock.getOrDefault(ItemID.BRONZE_PICKAXE, 0) > 0 ? ItemID.BRONZE_PICKAXE : pickaxe;
			withdraw(packFor(Stop.TOG_MINE), minePickaxe, 1);
			if (account.isIronman())
			{
				// This player already has the materials to make the ordinary frame outside the itinerary.
				withdrawCombatStock(ItemID.HAMMER, 1);
				withdrawCombatStock(ItemID.STEEL_BAR, 1);
				client.bankOpen = false;
				assertTrue(client.client.getBoostedSkillLevel(Skill.SMITHING) >= 49);
				assertEquals(1, quantity(ItemID.HAMMER));
				consume(ItemID.STEEL_BAR, 1);
				receiveGhostItem(ItemID.BULLSEYE_LANTERN_NOLENS);
				visitMidCheckpoint(Stop.TOG_LENS);
				consume(ItemID.BULLSEYE_LANTERN_NOLENS, 1);
				consume(ItemID.SAPPHIRE, 1);
				receiveGhostItem(ItemID.TOG_SAPPHIRE_LANTERN_EMPTY);
				client.position = new WorldPoint(3206, 3171, 0);
				receiveGhostItem(ItemID.SWAMP_TAR);
				visitMidCheckpoint(Stop.TOG_OIL);
				consume(ItemID.SWAMP_TAR, 1);
				consume(ItemID.TOG_SAPPHIRE_LANTERN_EMPTY, 1);
				receiveGhostItem(ItemID.TOG_SAPPHIRE_LANTERN_UNLIT);
			}
			else
			{
				withdrawCombatStock(ItemID.COINS, 1_000);
				client.bankOpen = false;
				// The fixture records an assumed sale at 1,000 coins.
				consume(ItemID.COINS, 1_000);
				receiveGhostItem(ItemID.BULLSEYE_LANTERN_UNLIT);
				visitMidCheckpoint(Stop.TOG_LENS);
				assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 20);
				consume(ItemID.BULLSEYE_LANTERN_UNLIT, 1);
				consume(ItemID.SAPPHIRE, 1);
				receiveGhostItem(ItemID.TOG_SAPPHIRE_LANTERN_UNLIT);
			}
			int minimumFiremakingXp = Experience.getXpForLevel(49);
			if (client.observedXp(Skill.FIREMAKING) < minimumFiremakingXp)
			{
				var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
				int deficit = minimumFiremakingXp - client.observedXp(Skill.FIREMAKING);
				var gap = plan.skillGaps.stream().filter(need -> need.getCheckpoint() == Stop.TOG_LIGHT
					&& need.getSkill() == Skill.FIREMAKING).findFirst().orElseThrow();
				assertEquals(deficit, gap.getXpAfterRewards());
				// The replay observes the player's remaining Firemaking XP gain before the lantern is lit.
				client.xp.put(Skill.FIREMAKING, minimumFiremakingXp);
			}
			visitMidCheckpoint(Stop.TOG_LIGHT);
			assertTrue(client.client.getRealSkillLevel(Skill.FIREMAKING) >= 49);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			consume(ItemID.TOG_SAPPHIRE_LANTERN_UNLIT, 1);
			receiveGhostItem(ItemID.TOG_SAPPHIRE_LANTERN_LIT);
			visitMidCheckpoint(Stop.TOG_CROSS);
			client.position = Stop.TOG_MINE.destination;
			visitMidCheckpoint(Stop.TOG_MINE);
			assertEquals(1, quantity(minePickaxe));
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 20);
			receiveGhostItem(ItemID.TOG_STONE);
			visitMidCheckpoint(Stop.TOG_CARVE);
			assertEquals(1, quantity(ItemID.CHISEL));
			consume(ItemID.TOG_STONE, 1);
			receiveGhostItem(ItemID.TOG_BOWL);
			visitMidCheckpoint(Stop.TOG_FINISH);
			consume(ItemID.TOG_BOWL, 1);
			updateBag();
			tearsStage = 2;
			journal.put(quest.getId(), 2);
			client.xp.put(Skill.CRAFTING, client.observedXp(Skill.CRAFTING) + 1_000);
			points++;
		}

		void replayTheHandInTheSand()
		{
			var quest = QuestHelperQuest.THE_HAND_IN_THE_SAND;
			assertTrue(client.client.getRealSkillLevel(Skill.THIEVING) >= 17);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 49);
			openBankAt(new WorldPoint(2612, 3093, 0));
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(ItemID.COINS, 122);
			withdrawCombatStock(ItemID.REDBERRIES, 1);
			withdrawCombatStock(ItemID.WHITE_BERRIES, 1);
			withdrawCombatStock(ItemID.BULLSEYE_LANTERN_LENS, 1);
			withdrawCombatStock(ItemID.VIAL_EMPTY, 2);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SAND_START);
			journal.put(quest.getId(), 0);
			receiveGhostItem(ItemID.HANDSAND_SANDYHAND);
			sandStage = 10;
			visitMidCheckpoint(Stop.SAND_CAPTAIN);
			consume(ItemID.COINS, 2);
			consume(ItemID.HANDSAND_SANDYHAND, 1);
			receiveGhostItem(ItemID.HANDSAND_BEERHAND);
			sandStage = 20;
			visitMidCheckpoint(Stop.SAND_FIRST_BELL);
			consume(ItemID.HANDSAND_BEERHAND, 1);
			sandStage = 30;
			visitMidCheckpoint(Stop.SAND_ROTA);
			receiveGhostItem(ItemID.HANDSAND_ROTA_BERT);
			sandStage = 40;
			crossForSandy(Stop.SAND_DESK);
			visitMidCheckpoint(Stop.SAND_DESK);
			receiveGhostItem(ItemID.HANDSAND_ROTA_SANDY);
			sandStage = 50;
			visitMidCheckpoint(Stop.SAND_SAND);
			receiveGhostItem(ItemID.HANDSAND_SAND);
			crossForSandy(Stop.SAND_SCROLL);
			visitMidCheckpoint(Stop.SAND_SCROLL);
			consume(ItemID.HANDSAND_ROTA_SANDY, 1);
			consume(ItemID.HANDSAND_ROTA_BERT, 1);
			receiveGhostItem(ItemID.HANDSAND_SCROLL_MAGIC);
			sandStage = 60;
			visitMidCheckpoint(Stop.SAND_ORB);
			consume(ItemID.HANDSAND_SCROLL_MAGIC, 1);
			receiveGhostItem(ItemID.HANDSAND_ORB_STORAGE);
			sandStage = 70;
			visitMidCheckpoint(Stop.SAND_TELEPORT);
			consume(ItemID.VIAL_EMPTY, 1);
			completedFlags.add(VarbitID.HANDSAND_TELE);
			client.position = SandProgress.BETTY;
			visitMidCheckpoint(Stop.SAND_BETTY);
			consume(ItemID.VIAL_EMPTY, 1);
			receiveGhostItem(ItemID.HANDSAND_BOTTLE_WATER);
			visitMidCheckpoint(Stop.SAND_RED);
			consume(ItemID.HANDSAND_BOTTLE_WATER, 1);
			consume(ItemID.REDBERRIES, 1);
			receiveGhostItem(ItemID.HANDSAND_REDBERRY_JUICE);
			visitMidCheckpoint(Stop.SAND_WHITE);
			consume(ItemID.HANDSAND_REDBERRY_JUICE, 1);
			consume(ItemID.WHITE_BERRIES, 1);
			receiveGhostItem(ItemID.HANDSAND_PINK_DYE);
			visitMidCheckpoint(Stop.SAND_LENS);
			consume(ItemID.HANDSAND_PINK_DYE, 1);
			consume(ItemID.BULLSEYE_LANTERN_LENS, 1);
			receiveGhostItem(ItemID.HANDSAND_ROSE_LENS);
			visitMidCheckpoint(Stop.SAND_SET_VIAL);
			completedFlags.add(VarbitID.HANDSAND_COUNTER_MULTI);
			visitMidCheckpoint(Stop.SAND_LIGHT);
			bettyMixedSerum = true;
			visitMidCheckpoint(Stop.SAND_FINISH_SERUM);
			consume(ItemID.HANDSAND_SAND, 1);
			receiveGhostItem(ItemID.HANDSAND_TRUTHSERUM);
			sandStage = 80;
			crossForSandy(Stop.SAND_DISTRACT);
			visitMidCheckpoint(Stop.SAND_DISTRACT);
			sandStage = 90;
			visitMidCheckpoint(Stop.SAND_COFFEE);
			consume(ItemID.HANDSAND_TRUTHSERUM, 1);
			sandStage = 100;
			updateBag();
			visitMidCheckpoint(Stop.SAND_RECORD);
			consume(ItemID.HANDSAND_ORB_STORAGE, 1);
			receiveGhostItem(ItemID.HANDSAND_ORB_RECORDING);
			sandStage = 110;
			visitMidCheckpoint(Stop.SAND_QUESTIONS);
			sandStage = 120;
			crossForSandy(Stop.SAND_REPORT);
			visitMidCheckpoint(Stop.SAND_REPORT);
			consume(ItemID.HANDSAND_ORB_RECORDING, 1);
			sandStage = 130;
			openBankAt(new WorldPoint(2612, 3093, 0));
			withdraw(packFor(Stop.SAND_RUNES), ItemID.EARTHRUNE, 5);
			withdraw(packFor(Stop.SAND_RUNES), ItemID.BUCKET_SAND, 1);
			client.bankOpen = false;
			client.position = SandProgress.BERT;
			visitMidCheckpoint(Stop.SAND_RUNES);
			consume(ItemID.BUCKET_SAND, 1);
			consume(ItemID.EARTHRUNE, 5);
			sandStage = 140;
			visitMidCheckpoint(Stop.SAND_ENTRANA);
			assertEquals(0, client.worn.length);
			assertEquals(0, quantity(ItemID.RUNE_SWORD));
			client.position = SandProgress.ENTRANA_DOCK;
			visitMidCheckpoint(Stop.SAND_MAZION);
			receiveGhostItem(ItemID.HANDSAND_WIZHEAD);
			sandStage = 150;
			visitMidCheckpoint(Stop.SAND_RETURN);
			client.position = SandProgress.SARIM;
			visitMidCheckpoint(Stop.SAND_FINISH);
			consume(ItemID.HANDSAND_WIZHEAD, 1);
			updateBag();
			sandStage = 160;
			journal.put(quest.getId(), 2);
			client.xp.put(Skill.THIEVING, client.observedXp(Skill.THIEVING) + 1_000);
			client.xp.put(Skill.CRAFTING, client.observedXp(Skill.CRAFTING) + 9_000);
			points++;
		}

		private void crossForSandy(Stop destination)
		{
			var crossing = KaramjaTravel.crossing(client.position, destination.destination);
			assertNotNull(crossing);
			assertEquals(30, crossing.coins);
			consume(ItemID.COINS, crossing.coins);
			client.position = crossing.arrival;
			updateBag();
		}

		private void visitDesertTwoExpedition(Stop checkpoint)
		{
			var expedition = DesertTwoProgress.expedition(checkpoint);
			var regional = midRegionalRoute();
			var plan = regional.extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			assertEquals(checkpoint, plan.chains.stream().flatMap(List::stream)
				.filter(stop -> DesertTwoProgress.expedition(stop) == expedition).findFirst().orElseThrow());
			if (checkpoint.destination != null && !RegionalRoute.inventoryAction(checkpoint)) client.position = checkpoint.destination;
		}

		private RegionalRoute midRegionalRoute()
		{
			// Release earlier client reads when an itinerary is inspected directly between controller ticks.
			clearInvocations(client.client);
			return new RegionalRoute(client.client, snapshots(), client.position, true,
				com.questhelper.helpers.quests.murdermystery.MurderMystery.Evidence.UNKNOWN, false,
				com.questhelper.helpers.quests.legendsquest.LegendsQuest.PlanningProgress.UNKNOWN,
				com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.PlanningEvidence.UNKNOWN,
				HazeelValves.confirmed(client.config));
		}

		void replayWhatLiesBelow(WorldPoint bank, int weapon, int food)
		{
			var quest = QuestHelperQuest.WHAT_LIES_BELOW;
			assertEquals(2, journal.get(QuestHelperQuest.RUNE_MYSTERIES.getId()));
			assertEquals(2, journal.get(TEMPLE_OF_THE_EYE.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.RUNECRAFT) >= 35);
			openBankAt(bank);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(weapon, 1);
			withdrawCombatStock(food, 6);
			client.bankOpen = false;
			equipGhostItem(weapon);
			visitMidCheckpoint(Stop.WLB_START);
			journal.put(quest.getId(), 0);
			receiveGhostItem(ItemID.SUROK_RAT_EMPTYFOLDER);
			surokStage = 10;
			visitMidCheckpoint(Stop.WLB_OUTLAWS);
			assertTrue(wearing(weapon));
			for (int paper = 0; paper < 5; paper++)
			{
				receiveGhostItem(ItemID.SUROK_PAPER);
				consume(ItemID.SUROK_PAPER, 1);
				surokPapersFiled++;
				if (paper == 0)
				{
					consume(ItemID.SUROK_RAT_EMPTYFOLDER, 1);
					receiveGhostItem(ItemID.SUROK_RAT_HALFFOLDER);
				}
			}
			consume(ItemID.SUROK_RAT_HALFFOLDER, 1);
			receiveGhostItem(ItemID.SUROK_RAT_FULLFOLDER);
			surokStage = 20;
			visitMidCheckpoint(Stop.WLB_DOCUMENTS);
			consume(ItemID.SUROK_RAT_FULLFOLDER, 1);
			receiveGhostItem(ItemID.SUROK_LETTER1);
			surokStage = 25;
			visitMidCheckpoint(Stop.WLB_SUROK);
			consume(ItemID.SUROK_LETTER1, 1);
			receiveGhostItem(ItemID.SUROK_DIARY);
			receiveGhostItem(ItemID.SUROK_METALWAND);
			surokStage = 50;

			openBankAt(bank);
			withdraw(packFor(Stop.WLB_RIFT), ItemID.CHAOSRUNE, 15);
			withdraw(packFor(Stop.WLB_HAND_WAND), ItemID.BOWL_EMPTY, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WLB_RIFT);
			// This observation follows the active Guardian of Chaos portal during the minigame.
			client.position = WhatLiesProgress.ALTAR;
			visitMidCheckpoint(Stop.WLB_INFUSE);
			consume(ItemID.CHAOSRUNE, 15);
			consume(ItemID.SUROK_METALWAND, 1);
			receiveGhostItem(ItemID.SUROK_GLOWINGWAND);
			surokStage = 55;
			visitMidCheckpoint(Stop.WLB_HAND_WAND);
			consume(ItemID.SUROK_GLOWINGWAND, 1);
			consume(ItemID.BOWL_EMPTY, 1);
			receiveGhostItem(ItemID.SUROK_LETTER2);
			surokStage = 60;
			visitMidCheckpoint(Stop.WLB_REPORT);
			consume(ItemID.SUROK_LETTER2, 1);
			updateBag();
			surokStage = 80;
			visitMidCheckpoint(Stop.WLB_ZAFF);
			receiveGhostItem(ItemID.SUROK_RING);
			surokStage = 110;
			visitMidCheckpoint(Stop.WLB_ROALD);
			surokFight = true;
			consume(food, 2);
			updateBag();
			visitMidCheckpoint(Stop.WLB_ROALD);
			assertEquals(1, quantity(ItemID.SUROK_RING));
			surokFight = false;
			surokStage = 140;
			visitMidCheckpoint(Stop.WLB_FINISH);
			journal.put(quest.getId(), 2);
			client.xp.put(Skill.RUNECRAFT, client.observedXp(Skill.RUNECRAFT) + 8_000);
			client.xp.put(Skill.DEFENCE, client.observedXp(Skill.DEFENCE) + 2_000);
			points++;
		}

		void replayDefenderOfVarrock(int weapon, int food)
		{
			var quest = QuestHelperQuest.DEFENDER_OF_VARROCK;
			for (var prerequisite : List.of(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG, QuestHelperQuest.TEMPLE_OF_IKOV,
				QuestHelperQuest.BELOW_ICE_MOUNTAIN, QuestHelperQuest.FAMILY_CREST, QuestHelperQuest.GARDEN_OF_TRANQUILLITY,
				QuestHelperQuest.WHAT_LIES_BELOW, QuestHelperQuest.ROMEO__JULIET, QuestHelperQuest.DEMON_SLAYER))
				assertEquals(2, journal.get(prerequisite.getId()), prerequisite.toString());
			assertTrue(client.client.getRealSkillLevel(Skill.HUNTER) >= 52);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 55);
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(weapon, 1);
			withdrawCombatStock(food, 8);
			equipGhostItem(weapon);
			client.bankOpen = false;
			observeDefenderProgress();
			visitMidCheckpoint(Stop.DOV_START);
			journal.put(quest.getId(), 0);
			defenderStage = 4;
			eliasFollowing = true;
			var trail = List.of(Stop.DOV_PLANT, Stop.DOV_ROCK, Stop.DOV_SOUTH_PLANT, Stop.DOV_KEY,
				Stop.DOV_BUSH, Stop.DOV_NORTH_BUSH);
			var trailFlags = List.of(VarbitID.DOV_HUNTING_TRAIL_1, VarbitID.DOV_HUNTING_TRAIL_2,
				VarbitID.DOV_HUNTING_TRAIL_3, VarbitID.DOV_HUNTING_TRAIL_4, VarbitID.DOV_HUNTING_TRAIL_5, VarbitID.DOV_HUNTING_TRAIL_6);
			for (int step = 0; step < trail.size(); step++)
			{
				visitMidCheckpoint(trail.get(step));
				if (trail.get(step) == Stop.DOV_KEY) receiveGhostItem(ItemID.DOV_BASE_KEY);
				completedFlags.add(trailFlags.get(step));
			}
			defenderStage = 14;
			visitMidCheckpoint(Stop.DOV_ENTER);
			consume(ItemID.DOV_BASE_KEY, 1);
			updateBag();
			defenderStage = 16;
			visitDefenderBase(Stop.DOV_BALCONY, new WorldPoint(3564, 4569, 0));
			defenderStage = 18;
			eliasFollowing = false;
			visitDefenderBase(Stop.DOV_BOTTLES_ONE, new WorldPoint(3537, 4572, 0));
			for (int bottle = 0; bottle < 3; bottle++) receiveGhostItem(ItemID.DOV_MIST_BOTTLE_EMPTY);
			visitDefenderBase(Stop.DOV_MIST_ONE, new WorldPoint(3538, 4572, 0));
			fillDefenderBottles(weapon, food);
			defenderStage = 20;
			visitDefenderBase(Stop.DOV_GATE_ONE, new WorldPoint(3536, 4571, 0));
			emptyDefenderBottles();
			defenderStage = 24;
			visitDefenderBase(Stop.DOV_MIST_TWO, new WorldPoint(3539, 4596, 0));
			fillDefenderBottles(weapon, food);
			visitDefenderBase(Stop.DOV_GATE_TWO, new WorldPoint(3540, 4597, 0));
			emptyDefenderBottles();
			defenderStage = 26;
			visitDefenderBase(Stop.DOV_ARMY, new WorldPoint(3562, 4591, 0));
			defenderStage = 28;
			visitMidCheckpoint(Stop.DOV_REPORT);
			defenderStage = 30;
			visitMidCheckpoint(Stop.DOV_ROVIN);
			defenderStage = 32;
			visitMidCheckpoint(Stop.DOV_RAMARNO);
			client.position = new WorldPoint(2959, 5809, 0);
			defenderStage = 34;
			visitMidCheckpoint(Stop.DOV_MINE);
			client.position = new WorldPoint(2941, 5810, 0);
			receiveGhostItem(ItemID.BRONZE_PICKAXE);
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 14);
			receiveGhostItem(ItemID.CAMDOZAAL_BARRONITE_DEPOSIT);
			visitMidCheckpoint(Stop.DOV_CORE);
			assertTrue(wearing(weapon));
			consume(food, 2);
			receiveGhostItem(ItemID.CAMDOZAAL_GOLEM_CORE_CHAOS);
			visitMidCheckpoint(Stop.DOV_IMBUE);
			consume(ItemID.CAMDOZAAL_BARRONITE_DEPOSIT, 1);
			consume(ItemID.CAMDOZAAL_GOLEM_CORE_CHAOS, 1);
			receiveGhostItem(ItemID.DOV_IMBUED_BARRONITE);
			visitMidCheckpoint(Stop.DOV_FORGE);
			consume(ItemID.DOV_IMBUED_BARRONITE, 1);
			updateBag();
			defenderStage = 36;
			defenderDream = true;
			visitMidCheckpoint(Stop.DOV_DREAM);
			defenderDream = false;
			defenderStage = 38;
			visitMidCheckpoint(Stop.DOV_INVASION);
			receiveGhostItem(ItemID.DOV_SHIELD_OF_ARRAV);
			defenderStage = 40;
			visitMidCheckpoint(Stop.DOV_RELDO);
			defenderStage = 42;
			visitMidCheckpoint(Stop.DOV_SCROLLS);
			receiveGhostItem(ItemID.DOV_NAME_LIST);
			visitMidCheckpoint(Stop.DOV_LIST);
			defenderStage = 44;
			visitMidCheckpoint(Stop.DOV_CENSUS);
			completedFlags.add(VarbitID.DOV_READ_CENSUS);
			defenderStage = 46;
			var interviews = List.of(Stop.DOV_ROALD, Stop.DOV_AEONISIG, Stop.DOV_PRYSIN, Stop.DOV_ROMEO, Stop.DOV_HORVIK, Stop.DOV_HALEN);
			var interviewFlags = List.of(VarbitID.DOV_SHIELD_ROALD, VarbitID.DOV_SHIELD_AEONISIG, VarbitID.DOV_SHIELD_PRYSIN,
				VarbitID.DOV_SHIELD_ROMEO, VarbitID.DOV_SHIELD_HORVIK, VarbitID.DOV_SHIELD_HAIG);
			for (int step = 0; step < interviews.size(); step++)
			{
				visitMidCheckpoint(interviews.get(step));
				completedFlags.add(interviewFlags.get(step));
			}
			defenderStage = 48;
			visitMidCheckpoint(Stop.DOV_DIM);
			consume(ItemID.DOV_SHIELD_OF_ARRAV, 1);
			updateBag();
			defenderStage = 52;
			visitMidCheckpoint(Stop.DOV_FINISH);
			journal.put(quest.getId(), 2);
			client.xp.put(Skill.HUNTER, client.observedXp(Skill.HUNTER) + 15_000);
			client.xp.put(Skill.SMITHING, client.observedXp(Skill.SMITHING) + 15_000);
			points += 2;
		}

		private void observeDefenderProgress()
		{
			// The quest changes the follower, cutscene and trail observations from the imported account state.
			when(client.client.getVarbitValue(VarbitID.DOV)).thenAnswer(call -> defenderStage);
			when(client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenAnswer(call ->
				eliasFollowing ? NpcID.DOV_ELIAS_WHITE_FOLLOWER << 16 : 0);
			when(client.client.getVarbitValue(VarbitID.CUTSCENE_STATUS)).thenAnswer(call -> defenderDream ? 1 : 0);
			for (int flag : List.of(VarbitID.DOV_HUNTING_TRAIL_1, VarbitID.DOV_HUNTING_TRAIL_2, VarbitID.DOV_HUNTING_TRAIL_3,
				VarbitID.DOV_HUNTING_TRAIL_4, VarbitID.DOV_HUNTING_TRAIL_5, VarbitID.DOV_HUNTING_TRAIL_6, VarbitID.DOV_READ_CENSUS,
				VarbitID.DOV_SHIELD_ROALD, VarbitID.DOV_SHIELD_AEONISIG, VarbitID.DOV_SHIELD_PRYSIN, VarbitID.DOV_SHIELD_ROMEO,
				VarbitID.DOV_SHIELD_HORVIK, VarbitID.DOV_SHIELD_HAIG))
				when(client.client.getVarbitValue(flag)).thenAnswer(call -> completedFlags.contains(flag) ? 1 : 0);
		}

		private void visitDefenderBase(Stop stop, WorldPoint scene)
		{
			assertTrue(DefenderProgress.inBase(scene));
			client.position = scene;
			visitMidCheckpoint(stop);
			// Base checkpoints use the surface map anchor. The observed character stays inside the base.
			client.position = scene;
		}

		private void fillDefenderBottles(int weapon, int food)
		{
			assertTrue(wearing(weapon));
			consume(food, 3);
			consume(ItemID.DOV_MIST_BOTTLE_EMPTY, 3);
			for (int bottle = 0; bottle < 3; bottle++) receiveGhostItem(ItemID.DOV_MIST_BOTTLE_FULL);
		}

		private void emptyDefenderBottles()
		{
			consume(ItemID.DOV_MIST_BOTTLE_FULL, 3);
			for (int bottle = 0; bottle < 3; bottle++) receiveGhostItem(ItemID.DOV_MIST_BOTTLE_EMPTY);
		}

		void reportMovariosResearch()
		{
			reportMovariosResearch(false);
		}

		private void reportMovariosResearch(boolean early)
		{
			var quest = QuestHelperQuest.WHILE_GUTHIX_SLEEPS;
			int weapon = early ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			int food = early ? ItemID.SWORDFISH : ItemID.SHARK;
			assertTrue(points >= 180);
			for (var prerequisite : List.of(QuestHelperQuest.DEFENDER_OF_VARROCK, DREAM_MENTOR, QuestHelperQuest.TEARS_OF_GUTHIX,
				QuestHelperQuest.THE_HAND_IN_THE_SAND, QuestHelperQuest.WANTED, TEMPLE_OF_THE_EYE, QuestHelperQuest.THE_PATH_OF_GLOUPHRIE,
				QuestHelperQuest.A_TAIL_OF_TWO_CATS, QuestHelperQuest.EADGARS_RUSE, QuestHelperQuest.TROLL_STRONGHOLD))
				assertEquals(2, journal.get(prerequisite.getId()), prerequisite.toString());
			for (var requirement : Map.of(Skill.AGILITY, 66, Skill.FARMING, 65, Skill.HERBLORE, 65, Skill.HUNTER, 62,
				Skill.MAGIC, 67, Skill.THIEVING, 72).entrySet())
			{
				int floor = Experience.getXpForLevel(requirement.getValue());
				int current = client.observedXp(requirement.getKey());
				if (current >= floor) continue;
				// Record the player's subsequent observed XP without projecting or choosing a training method.
				client.xp.put(requirement.getKey(), floor);
			}
			openBankAt(MUSEUM_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(weapon, 1);
			withdrawCombatStock(food, 4);
			equipGhostItem(weapon);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WGS_START);
			journal.put(quest.getId(), 0);
			guthixStage = 2;
			visitMidCheckpoint(Stop.WGS_ASSASSINS);
			assertTrue(wearing(weapon));
			consume(food, 2);
			updateBag();
			guthixStage = 3;
			visitMidCheckpoint(Stop.WGS_THAERISK);
			guthixStage = 4;

			openBankAt(new WorldPoint(2612, 3093, 0));
			var payment = packFor(Stop.WGS_LAUNDERER);
			int ring = ItemID.RING_OF_CHAROS_UNLOCKED;
			boolean useCharos = bankStock.getOrDefault(ring, 0) > 0;
			if (useCharos)
			{
				withdraw(payment, ring, 1);
				equipGhostItem(ring);
			}
			else withdraw(payment, ItemID.COINS, 500);
			withdraw(packFor(Stop.WGS_HUNTER), ItemID.KNIFE, 1);
			withdraw(packFor(Stop.WGS_HUNTER), ItemID.LOGS, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WGS_LAUNDERER);
			if (useCharos) assertTrue(wearing(ring));
			else consume(ItemID.COINS, 500);
			receiveGhostItem(ItemID.WGS_DIRTYCLOTHES);
			laundererStage = 4;
			visitMidCheckpoint(Stop.WGS_HUNTER);
			receiveGhostItem(ItemID.MORTMYREMUSHROOM);
			guthixStage = 5;
			visitMidCheckpoint(Stop.WGS_TRAP);
			assertEquals(1, quantity(ItemID.KNIFE));
			consume(ItemID.LOGS, 1);
			broavTrapStage = 1;
			assertFalse(packFor(Stop.WGS_TRAP).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LOGS));
			consume(ItemID.MORTMYREMUSHROOM, 1);
			updateBag();
			broavTrapStage = 4;
			receiveGhostItem(ItemID.WGS_BROAV_UNCONCIOUS);
			visitMidCheckpoint(Stop.WGS_BROAV);
			consume(ItemID.WGS_BROAV_UNCONCIOUS, 1);
			receiveGhostItem(ItemID.WGS_BROAV);
			guthixStage = 6;
			visitMidCheckpoint(Stop.WGS_TRACK);
			assertEquals(1, quantity(ItemID.WGS_DIRTYCLOTHES));
			assertEquals(1, quantity(ItemID.WGS_BROAV));
			guthixStage = 9;
			visitMidCheckpoint(Stop.WGS_BASE);
			client.position = new WorldPoint(4124, 4984, 0);
			guthixStage = 10;
			assertTrue(freeSlots() >= 7);
			for (int rune : List.of(ItemID.AIRRUNE, ItemID.WATERRUNE, ItemID.EARTHRUNE, ItemID.FIRERUNE, ItemID.MINDRUNE))
				receiveGhostItem(rune);
			completedFlags.add(VarbitID.WGS_MOVARIO_RUNE_CHEST);
			visitMidCheckpoint(Stop.WGS_DOOR);
			consume(ItemID.WATERRUNE, 1);
			measuredWeight = 9;
			assertTrue(client.client.getWeight() >= 2);
			updateBag();
			guthixStage = 12;
			visitMidCheckpoint(Stop.WGS_LIBRARY);
			guthixStage = 14;
			visitMidCheckpoint(Stop.WGS_STUDY);
			receiveGhostItem(ItemID.WGS_RESEARCHNOTES_1);
			receiveGhostItem(ItemID.WGS_WASTEPAPERBASKET_INV);
			receiveGhostItem(ItemID.WGS_KEY_RUBY);
			guthixStage = 16;
			visitMidCheckpoint(Stop.WGS_NOTES);
			assertEquals(1, quantity(ItemID.WGS_KEY_RUBY));
			receiveGhostItem(ItemID.WGS_RESEARCHNOTES_2);
			guthixStage = 21;
			visitMidCheckpoint(Stop.WGS_WEIGHT);
			assertTrue(freeSlots() >= 5);
			client.position = GuthixProgress.MOVARIO_ENTRY;
			visitMidCheckpoint(Stop.WGS_REPORT);
			consume(ItemID.WGS_RESEARCHNOTES_1, 1);
			consume(ItemID.WGS_RESEARCHNOTES_2, 1);
			updateBag();
			guthixStage = 22;
			visitMidCheckpoint(Stop.WGS_REPORT);
			guthixStage = 23;
			visitMidCheckpoint(Stop.WGS_MERCENARIES);
		}

		void recruitTheGuardians()
		{
			recruitTheGuardians(false);
		}

		private void recruitTheGuardians(boolean early)
		{
			visitMidCheckpoint(Stop.WGS_MERCENARIES);
			assertTrue(wearing(early ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD));
			consume(early ? ItemID.SWORDFISH : ItemID.SHARK, 2);
			updateBag();
			guthixStage = 25;
			visitMidCheckpoint(Stop.WGS_IDRIA);
			guthixStage = 26;
			visitMidCheckpoint(Stop.WGS_AKRISAE);
			receiveGhostItem(ItemID.WGS_COM_TELE_ORB);
			guthixStage = 30;
			visitMidCheckpoint(Stop.WGS_DRAYNOR_LIFT);
			completedFlags.add(VarbitID.WGS_DRAYNOR_TELEPORT_USED);
			client.position = GuthixProgress.DRAYNOR;
			visitMidCheckpoint(Stop.WGS_SPY);
			consume(ItemID.WGS_COM_TELE_ORB, 1);
			updateBag();
			guthixStage = 31;
			visitMidCheckpoint(Stop.WGS_SPY_REPORT);
			guthixStage = 35;
			visitMidCheckpoint(Stop.WGS_SEED);
			receiveGhostItem(ItemID.SNAPDRAGON_SEED);
			completedFlags.add(VarbitID.WGS_SNAPDRAGON_SEED_GIVEN);
			openBankAt(new WorldPoint(2946, 3368, 0));
			depositExcept(Set.of(ItemID.SNAPDRAGON_SEED));
			var lensPack = packFor(Stop.WGS_BETTY);
			boolean reuseRoseLens = bankStock.getOrDefault(ItemID.HANDSAND_ROSE_LENS, 0) > 0;
			if (reuseRoseLens)
			{
				withdraw(lensPack, ItemID.HANDSAND_ROSE_LENS, 1);
				assertFalse(lensPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COINS
					|| entry.getItemId() == ItemID.BULLSEYE_LANTERN_LENS));
			}
			else
			{
				withdraw(lensPack, ItemID.COINS, 20);
				withdraw(lensPack, ItemID.BULLSEYE_LANTERN_LENS, 1);
			}
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WGS_SARIM_LIFT);
			completedFlags.add(VarbitID.WGS_SARIM_TELEPORT_USED);
			client.position = GuthixProgress.SARIM;
			visitMidCheckpoint(Stop.WGS_BETTY);
			consume(ItemID.SNAPDRAGON_SEED, 1);
			if (!reuseRoseLens)
			{
				consume(ItemID.COINS, 20);
				receiveGhostItem(ItemID.HANDSAND_PINK_DYE);
			}
			guthixStage = 36;
			visitMidCheckpoint(Stop.WGS_LENS);
			if (!reuseRoseLens)
			{
				consume(ItemID.HANDSAND_PINK_DYE, 1);
				consume(ItemID.BULLSEYE_LANTERN_LENS, 1);
				receiveGhostItem(ItemID.HANDSAND_ROSE_LENS);
			}
			assertEquals(1, quantity(ItemID.HANDSAND_ROSE_LENS));
			receiveGhostItem(ItemID.WGS_RICH_SNAPDRAGON_SEED);
			guthixStage = 38;
			openBankAt(new WorldPoint(3012, 3356, 0));
			withdraw(packFor(Stop.WGS_PLANT), ItemID.DIBBER, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WGS_PLANT);
			assertEquals(1, quantity(ItemID.DIBBER));
			consume(ItemID.WGS_RICH_SNAPDRAGON_SEED, 1);
			updateBag();
			guthixStage = 39;
			visitMidCheckpoint(Stop.WGS_RECRUIT_ORDER);
			guthixStage = 40;
			openBankAt(new WorldPoint(3012, 3356, 0));
			withdraw(packFor(Stop.WGS_CONTACT), ItemID.ASTRALRUNE, 4);
			withdraw(packFor(Stop.WGS_CONTACT), ItemID.COSMICRUNE, 4);
			withdraw(packFor(Stop.WGS_CONTACT), ItemID.AIRRUNE, 8);
			if (early) withdraw(packFor(Stop.WGS_LUNAR), ItemID.LUNAR_SEAL_OF_PASSAGE, 1);
			client.bankOpen = false;
			if (early) sailFromRellekka();
			visitMidCheckpoint(Stop.WGS_LUNAR);
			activeSpellbook = 2;
			assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 67);
			for (int recruit : List.of(VarbitID.WGS_CYRISUS_RECRUIT, VarbitID.WGS_TURAEL_RECRUIT, VarbitID.WGS_MAZCHNA_RECRUIT,
				VarbitID.WGS_DURADEL_RECRUIT))
			{
				visitMidCheckpoint(Stop.WGS_CONTACT);
				consume(ItemID.ASTRALRUNE, 1);
				consume(ItemID.COSMICRUNE, 1);
				consume(ItemID.AIRRUNE, 2);
				completedFlags.add(recruit);
				updateBag();
			}
			if (early)
			{
				// Switch back while the altar is still accessible, before leaving for Falador.
				assertEquals(Stop.WGS_LUNAR.destination, client.position);
				activeSpellbook = 0;
				returnFromLunarIsle();
			}
			guthixStage = 41;
			visitMidCheckpoint(Stop.WGS_HARVEST);
			receiveGhostItem(ItemID.WGS_RICH_SNAPDRAGON_HERB);
			guthixStage = 42;
			visitMidCheckpoint(Stop.WGS_SERUM);
			receiveGhostItem(ItemID.WGS_TRUTH_SERUM);
			consume(ItemID.WGS_TRUTH_SERUM, 1);
			consume(ItemID.WGS_RICH_SNAPDRAGON_HERB, 1);
			receiveGhostItem(ItemID.WGS_SUPER_TRUTH_SERUM);
			visitMidCheckpoint(Stop.WGS_INTERROGATE);
			consume(ItemID.WGS_SUPER_TRUTH_SERUM, 1);
			receiveGhostItem(ItemID.PAPYRUS);
			receiveGhostItem(ItemID.CHARCOAL);
			guthixStage = 44;
			visitMidCheckpoint(Stop.WGS_SKETCH);
			consume(ItemID.PAPYRUS, 1);
			consume(ItemID.CHARCOAL, 1);
			receiveGhostItem(ItemID.WGS_DARKSQUALL_PORTRAIT);
			consume(ItemID.WGS_DARKSQUALL_PORTRAIT, 1);
			updateBag();
			guthixStage = 440;
			visitMidCheckpoint(Stop.WGS_GHOMMAL);
			completedFlags.add(VarbitID.WGS_GHOMMAL_RECRUIT);
			visitMidCheckpoint(Stop.WGS_HARRALLAK);
			completedFlags.add(VarbitID.WGS_HARRALLAK_RECRUIT);
			visitMidCheckpoint(Stop.WGS_SLOANE);
			completedFlags.add(VarbitID.WGS_SLOANE_RECRUIT);
			guthixStage = 450;
			visitMidCheckpoint(Stop.WGS_INFILTRATION);
			guthixStage = 465;
			if (!early)
			{
				visitMidCheckpoint(Stop.WGS_STANDARD);
				activeSpellbook = 0;
			}
			visitMidCheckpoint(Stop.WGS_FORTRESS);
		}

		void rescueSilif()
		{
			rescueSilif(false);
		}

		private void rescueSilif(boolean early)
		{
			int weapon = early ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			int food = early ? ItemID.SWORDFISH : ItemID.SHARK;
			openBankAt(new WorldPoint(3012, 3356, 0));
			depositExcept(Set.of());
			depositWornEquipment();
			var departure = packFor(Stop.WGS_FORTRESS);
			withdraw(departure, ItemID.BRONZE_MED_HELM, 1);
			withdraw(departure, ItemID.IRON_CHAINBODY, 1);
			withdraw(departure, ItemID.STAFFORB, 1);
			withdraw(departure, ItemID.STAFF_OF_AIR, 1);
			withdraw(departure, ItemID.COSMICRUNE, 3);
			withdrawCombatStock(weapon, 1);
			withdrawCombatStock(food, 4);
			client.bankOpen = false;
			for (int equipment : List.of(ItemID.BRONZE_MED_HELM, ItemID.IRON_CHAINBODY, ItemID.STAFF_OF_AIR))
				equipGhostItem(equipment);
			visitMidCheckpoint(Stop.WGS_FORTRESS);
			guthixStage = 470;
			client.position = Stop.WGS_CHARGE.destination;
			visitMidCheckpoint(Stop.WGS_CHARGE);
			assertTrue(wearing(ItemID.STAFF_OF_AIR));
			assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 66);
			consume(ItemID.COSMICRUNE, 3);
			consume(ItemID.STAFFORB, 1);
			updateBag();
			guthixStage = 480;
			assertTrue(freeSlots() >= 9);
			visitGuthixCatacombs(Stop.WGS_CATACOMBS, new WorldPoint(4136, 4694, 0));
			guthixStage = 500;
			visitGuthixCatacombs(Stop.WGS_DISGUISES, new WorldPoint(4109, 4803, 0));
			assertEquals(1, quantity(weapon));
			consume(food, 2);
			for (int armour : GuthixProgress.ELITE_ARMOUR) receiveGhostItem(armour);
			for (int robes : GuthixProgress.SQUALL_ROBES) receiveGhostItem(robes);
			receiveGhostItem(ItemID.WGS_CELLKEY);
			receiveGhostItem(ItemID.LOBSTER);
			receiveGhostItem(ItemID._4DOSESTATRESTORE);
			guthixStage = 520;
			visitGuthixCatacombs(Stop.WGS_SILIF, new WorldPoint(4130, 4764, 0));
			consume(ItemID.WGS_CELLKEY, 1);
			consume(ItemID.LOBSTER, 1);
			completedFlags.add(VarbitID.WGS_SILIF_GIVEN_FOOD);
			consume(ItemID._4DOSESTATRESTORE, 1);
			receiveGhostItem(ItemID._3DOSESTATRESTORE);
			completedFlags.add(VarbitID.WGS_SILIF_GIVEN_POTION);
			for (int armour : GuthixProgress.ELITE_ARMOUR) consume(armour, 1);
			// Swap the surface disguise for the Dark Squall robes before escorting Silif.
			client.worn = new Item[]{new Item(ItemID.STAFF_OF_AIR, 1)};
			receiveGhostItem(ItemID.BRONZE_MED_HELM);
			receiveGhostItem(ItemID.IRON_CHAINBODY);
			for (int robes : GuthixProgress.SQUALL_ROBES) equipGhostItem(robes);
			guthixStage = 550;
			visitGuthixCatacombs(Stop.WGS_ESCORT, new WorldPoint(4109, 4803, 0));
			assertTrue(GuthixProgress.SQUALL_ROBES.stream().allMatch(this::wearing));
			receiveGhostItem(ItemID.WGS_COM_TELE_ORB_2);
			guthixStage = 580;
			visitGuthixCatacombs(Stop.WGS_SUROK, new WorldPoint(4109, 4803, 0));
			assertTrue(packFor(Stop.WGS_SUROK).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BODYRUNE
				&& entry.getQuantity() == 4));
		}

		private void visitGuthixCatacombs(Stop stop, WorldPoint scene)
		{
			assertTrue(GuthixProgress.inFortress(scene));
			client.position = scene;
			visitMidCheckpoint(stop);
			// The planner's map pin stays at the entrance while the embedded guide handles the interior.
			client.position = scene;
		}

		void resolveSurokAndReachChapel()
		{
			resolveSurokAndReachChapel(false);
		}

		private void resolveSurokAndReachChapel(boolean early)
		{
			int food = early ? ItemID.SWORDFISH : ItemID.SHARK;
			openBankAt(new WorldPoint(3012, 3356, 0));
			depositExcept(Set.of(ItemID.WGS_COM_TELE_ORB_2));
			var runes = Map.of(ItemID.AIRRUNE, 264, ItemID.WATERRUNE, 52, ItemID.EARTHRUNE, 56,
				ItemID.FIRERUNE, 52, ItemID.DEATHRUNE, 84, ItemID.BODYRUNE, 4, ItemID.NATURERUNE, 16, ItemID.LAWRUNE, 4);
			var combat = packFor(Stop.WGS_SUROK);
			runes.forEach((rune, quantity) -> withdraw(combat, rune, quantity));
			withdrawCombatStock(food, early ? 12 : 10);
			if (early) withdrawCombatStock(ItemID._1DOSEPRAYERRESTORE, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WGS_FORTRESS);
			visitGuthixCatacombs(Stop.WGS_SUROK, new WorldPoint(4145, 4850, 2));
			assertEquals(0, activeSpellbook);
			assertTrue(GuthixProgress.SQUALL_ROBES.stream().allMatch(this::wearing));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 37);
			if (early) consume(ItemID._1DOSEPRAYERRESTORE, 1);
			consume(food, early ? 10 : 6);
			// This observed fight used elemental spells and the utility counters from the departure pack.
			Map.of(ItemID.AIRRUNE, 100, ItemID.WATERRUNE, 12, ItemID.EARTHRUNE, 16, ItemID.FIRERUNE, 12,
				ItemID.DEATHRUNE, early ? 60 : 31, ItemID.BODYRUNE, 1, ItemID.NATURERUNE, 4, ItemID.LAWRUNE, 1).forEach(this::consume);
			updateBag();
			guthixStage = 597;
			visitGuthixCatacombs(Stop.WGS_SUROK_ORB, new WorldPoint(4145, 4850, 2));
			consume(ItemID.WGS_COM_TELE_ORB_2, 1);
			updateBag();
			guthixStage = 600;
			visitMidCheckpoint(Stop.WGS_SILIF_REPORT);
			guthixStage = 620;
			visitMidCheckpoint(Stop.WGS_CELL);
			guthixStage = 630;
			visitMidCheckpoint(Stop.WGS_FORTRESS);
			client.position = new WorldPoint(4119, 4844, 1);
			receiveGhostItem(ItemID.WGS_LUCIEN_TELEORB);
			visitGuthixCatacombs(Stop.WGS_TELEORB, new WorldPoint(4145, 4850, 2));
			assertPackIncludes(Stop.WGS_TELEORB, ItemID.LAWRUNE, 1);
			assertPackIncludes(Stop.WGS_TELEORB, ItemID.DEATHRUNE, 1);
			consume(ItemID.WGS_LUCIEN_TELEORB, 1);
			consume(ItemID.LAWRUNE, 1);
			consume(ItemID.DEATHRUNE, 1);
			updateBag();
			client.position = new WorldPoint(2943, 3822, 1);
			guthixStage = 660;
			visitMidCheckpoint(Stop.WGS_CHAPEL);
			guthixStage = 670;
			visitMidCheckpoint(Stop.WGS_CHAPEL_REPORT);
		}

		private void assertPackIncludes(Stop stop, int item, int quantity)
		{
			assertTrue(packFor(stop).entries.stream().anyMatch(entry -> entry.getItemId() == item && entry.getQuantity() == quantity));
		}

		void finishWhileGuthixSleeps()
		{
			finishWhileGuthixSleeps(false);
		}

		private void finishWhileGuthixSleeps(boolean early)
		{
			var quest = QuestHelperQuest.WHILE_GUTHIX_SLEEPS;
			int weapon = early ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			int crossbow = early ? ItemID.DTTD_BONE_CROSSBOW : ItemID.XBOWS_CROSSBOW_RUNITE;
			int bolts = early ? ItemID.DTTD_BONE_CROSSBOW_BOLT : ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE;
			int food = early ? ItemID.SWORDFISH : ItemID.SHARK;
			visitMidCheckpoint(Stop.WGS_CHAPEL_REPORT);
			guthixStage = 690;
			openBankAt(new WorldPoint(3012, 3356, 0));
			depositExcept(Set.of(ItemID.AIRRUNE, ItemID.DEATHRUNE));
			withdraw(packFor(Stop.WGS_MOVARIO), ItemID.TOG_SAPPHIRE_LANTERN_LIT, 1);
			withdrawCombatStock(weapon, 1);
			withdrawCombatStock(crossbow, 1);
			withdrawCombatStock(bolts, early ? 140 : 24);
			withdrawCombatStock(food, early ? 11 : 8);
			if (early)
			{
				withdrawCombatStock(ItemID.DEATHRUNE, 50 - quantity(ItemID.DEATHRUNE));
				withdrawCombatStock(ItemID._2DOSEPRAYERRESTORE, 1);
			}
			client.bankOpen = false;
			visitMidCheckpoint(Stop.WGS_MOVARIO);
			assertTrue(GuthixProgress.SQUALL_ROBES.stream().allMatch(this::wearing));
			guthixStage = 710;
			visitMidCheckpoint(Stop.WGS_ABYSS);
			assertEquals(1, quantity(ItemID.TOG_SAPPHIRE_LANTERN_LIT));
			client.position = new WorldPoint(4059, 4574, 0);
			guthixStage = 740;
			visitGuthixTemple(Stop.WGS_SKULL, new WorldPoint(4059, 4574, 0));
			assertTrue(freeSlots() >= 4);
			for (int tool : List.of(ItemID.SPADE, ItemID.CHISEL, ItemID.HAMMER)) receiveGhostItem(tool);
			openGuthixianTemple();
			guthixStage = 760;
			visitGuthixTemple(Stop.WGS_DOLMENS, new WorldPoint(4078, 4441, 0));
			for (int tool : List.of(ItemID.SPADE, ItemID.CHISEL, ItemID.HAMMER)) consume(tool, 1);
			receiveGhostItem(ItemID.SILVER_SICKLE_BLESSED);
			receiveGhostItem(ItemID.DRUID_POUCH);
			placeTheDolmens();
			guthixStage = 780;
			var stone = new WorldPoint(4139, 4383, 0);
			visitGuthixTemple(Stop.WGS_BALANCE, stone);
			assertEquals(1, quantity(weapon));
			assertEquals(1, quantity(crossbow));
			assertTrue(wearing(ItemID.STAFF_OF_AIR));
			// The lower-powered pack accounts for more casts and shots against the same 750-HP encounter.
			consume(bolts, early ? 80 : 16);
			consume(ItemID.DEATHRUNE, early ? 45 : 24);
			consume(food, early ? 10 : 6);
			if (early)
			{
				consume(ItemID._2DOSEPRAYERRESTORE, 1);
				receiveGhostItem(ItemID._1DOSEPRAYERRESTORE);
			}
			updateBag();
			guthixStage = 840;
			visitGuthixTemple(Stop.WGS_STONE, stone);
			guthixStage = 880;
			visitGuthixTemple(Stop.WGS_DEMONS, stone);
			// This observation follows the guide’s shelter route while the Guardians finish the encounter.
			guthixStage = 890;
			visitGuthixTemple(Stop.WGS_RETURN, new WorldPoint(4133, 4381, 0));
			client.position = GuthixProgress.FALADOR;
			visitMidCheckpoint(Stop.WGS_FINISH);
			guthixStage = 900;
			claimReviewedRewards(quest, 5, Map.of(Skill.THIEVING, 80_000, Skill.FARMING, 75_000,
				Skill.HERBLORE, 75_000, Skill.HUNTER, 50_000));
		}

		private void openGuthixianTemple()
		{
			assertEquals(1, quantity(ItemID.CHISEL));
			assertEquals(1, quantity(ItemID.HAMMER));
			assertEquals(1, quantity(ItemID.SPADE));
			var orbs = List.of(ItemID.AIR_ORB, ItemID.EARTH_ORB, ItemID.WATER_ORB, ItemID.FIRE_ORB);
			var keys = List.of(ItemID.WGS_GUTHIX_TEMPLE_ELEMENTAL_KEY_AIR, ItemID.WGS_GUTHIX_TEMPLE_ELEMENTAL_KEY_EARTH,
				ItemID.WGS_GUTHIX_TEMPLE_ELEMENTAL_KEY_WATER, ItemID.WGS_GUTHIX_TEMPLE_ELEMENTAL_KEY_FIRE);
			for (int element = 0; element < orbs.size(); element++)
			{
				receiveGhostItem(orbs.get(element));
				consume(orbs.get(element), 1);
				receiveGhostItem(keys.get(element));
			}
			// The cavities require the held weapon and shield slots to be clear.
			client.worn = Arrays.stream(client.worn).filter(item -> item.getId() != ItemID.STAFF_OF_AIR).toArray(Item[]::new);
			receiveGhostItem(ItemID.STAFF_OF_AIR);
			for (int key : keys) consume(key, 1);
			equipGhostItem(ItemID.STAFF_OF_AIR);
		}

		private void placeTheDolmens()
		{
			// Eight possible statues are active for this fixture. Each spirit supplies one of its ingredient sets.
			int[][] statues = {
				{ItemID.WGS_HENGE_PIECE_AGILITY, ItemID.TOADFLAX, ItemID.TOADS_LEGS},
				{ItemID.WGS_HENGE_PIECE_ENERGY, ItemID.HARRALANDER, ItemID.CHOCOLATE_DUST},
				{ItemID.WGS_HENGE_PIECE_ATTACK, ItemID.GUAM_LEAF, ItemID.EYE_OF_NEWT},
				{ItemID.WGS_HENGE_PIECE_STRENGTH, ItemID.TARROMIN, ItemID.LIMPWURT_ROOT},
				{ItemID.WGS_HENGE_PIECE_DEFENCE, ItemID.RANARR_WEED, ItemID.WHITE_BERRIES},
				{ItemID.WGS_HENGE_PIECE_RANGED, ItemID.DWARF_WEED, ItemID.WINE_OF_ZAMORAK},
				{ItemID.WGS_HENGE_PIECE_PRAYER, ItemID.RANARR_WEED, ItemID.SNAPE_GRASS},
				{ItemID.WGS_HENGE_PIECE_MAGIC, ItemID.LANTADYME, ItemID.CACTUS_POTATO}
			};
			int charges = 6;
			for (int[] statue : statues)
			{
				if (charges == 0)
				{
					consume(ItemID.DRUID_POUCH, 1);
					receiveGhostItem(ItemID.DRUID_POUCH_EMPTY);
					for (int flower = 0; flower < 3; flower++) receiveGhostItem(ItemID.WGS_VINE_FLOWER);
					consume(ItemID.WGS_VINE_FLOWER, 3);
					consume(ItemID.DRUID_POUCH_EMPTY, 1);
					receiveGhostItem(ItemID.DRUID_POUCH);
					charges = 3;
				}
				charges--;
				receiveGhostItem(statue[1]);
				receiveGhostItem(statue[2]);
				consume(statue[1], 1);
				consume(statue[2], 1);
				receiveGhostItem(statue[0]);
				consume(statue[0], 1);
			}
			updateBag();
		}

		private void visitGuthixTemple(Stop stop, WorldPoint scene)
		{
			assertTrue(GuthixProgress.inTemple(scene));
			client.position = scene;
			visitMidCheckpoint(stop);
			client.position = scene;
		}

		void replayTrollRomance()
		{
			var quest = QuestHelperQuest.TROLL_ROMANCE;
			assertEquals(2, journal.get(QuestHelperQuest.TROLL_STRONGHOLD.getId()));
			assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 28);
			int sledLog = collectTrollRomanceSupplies();
			visitMidCheckpoint(Stop.ROMANCE_START);
			assertTrue(wearing(ItemID.DEATH_CLIMBINGBOOTS));
			client.position = new WorldPoint(2827, 10064, 1);
			journal.put(quest.getId(), 0);
			romanceStage = 5;
			visitMidCheckpoint(Stop.ROMANCE_AGA);
			client.position = new WorldPoint(2828, 10104, 1);
			romanceStage = 10;
			visitMidCheckpoint(Stop.ROMANCE_TENZING);
			romanceStage = 15;
			visitMidCheckpoint(Stop.ROMANCE_SLED);
			romanceStage = 20;
			visitMidCheckpoint(Stop.ROMANCE_SLED);
			consume(sledLog, 1);
			consume(ItemID.IRON_BAR, 1);
			consume(ItemID.ROPE, 1);
			receiveGhostItem(ItemID.TROLLROMANCE_TOBOGGON);
			romanceStage = 22;
			visitMidCheckpoint(Stop.ROMANCE_WAX);
			consume(ItemID.BUCKET_WAX, 1);
			consume(ItemID.SWAMP_TAR, 1);
			consume(ItemID.CAKE_TIN, 1);
			receiveGhostItem(ItemID.TROLLROMANCE_WAX);
			assertFalse(packFor(Stop.ROMANCE_WAX).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SWAMP_TAR));
			consume(ItemID.TROLLROMANCE_WAX, 1);
			consume(ItemID.TROLLROMANCE_TOBOGGON, 1);
			receiveGhostItem(ItemID.TROLLROMANCE_TOBOGGON_WAXED);
			romanceStage = 25;
			visitMidCheckpoint(Stop.ROMANCE_FLOWER);
			client.position = new WorldPoint(2772, 10233, 0);
			consume(ItemID.SHARK, 2);
			client.position = new WorldPoint(2773, 3835, 0);
			assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 28);
			assertEquals(1, quantity(ItemID.TROLLROMANCE_TOBOGGON_WAXED));
			client.position = new WorldPoint(2781, 3783, 0);
			receiveGhostItem(ItemID.TROLLROMANCE_RARE_FLOWER);
			romanceStage = 30;
			visitMidCheckpoint(Stop.ROMANCE_UG);
			client.position = new WorldPoint(2827, 10064, 1);
			consume(ItemID.TROLLROMANCE_RARE_FLOWER, 1);
			updateBag();
			romanceStage = 35;
			visitMidCheckpoint(Stop.ROMANCE_ARRG);
			client.position = new WorldPoint(2829, 10095, 1);
			client.position = new WorldPoint(2912, 3624, 0);
			assertTrue(wearing(ItemID.RUNE_SWORD));
			consume(ItemID.SHARK, 4);
			updateBag();
			romanceStage = 40;
			visitMidCheckpoint(Stop.ROMANCE_FINISH);
			client.position = new WorldPoint(2827, 10064, 1);
			assertEquals(7, packFor(Stop.ROMANCE_FINISH).leaveFree);
			assertTrue(freeSlots() >= 7);
			for (int gem : List.of(ItemID.UNCUT_DIAMOND, ItemID.UNCUT_RUBY, ItemID.UNCUT_RUBY,
				ItemID.UNCUT_EMERALD, ItemID.UNCUT_EMERALD, ItemID.UNCUT_EMERALD, ItemID.UNCUT_EMERALD)) receiveGhostItem(gem);
			journal.put(quest.getId(), 2);
			client.xp.put(Skill.AGILITY, client.observedXp(Skill.AGILITY) + 8_000);
			client.xp.put(Skill.STRENGTH, client.observedXp(Skill.STRENGTH) + 4_000);
			points += 2;
		}

		private int collectTrollRomanceSupplies()
		{
			openBankAt(EAST_FALADOR_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(ItemID.COINS, 100);
			withdrawCombatStock(ItemID.RUNE_SWORD, 1);
			withdrawCombatStock(ItemID.RUNE_AXE, 1);
			withdrawCombatStock(pickaxe, 1);
			withdrawCombatStock(ItemID.SHARK, 8);
			if (bankStock.getOrDefault(ItemID.DEATH_CLIMBINGBOOTS, 0) > 0)
			{
				withdraw(packFor(Stop.ROMANCE_START), ItemID.DEATH_CLIMBINGBOOTS, 1);
			}
			else
			{
				client.bankOpen = false;
				client.position = Stop.ROMANCE_TENZING.destination;
				consume(ItemID.COINS, 12);
				receiveGhostItem(ItemID.DEATH_CLIMBINGBOOTS);
			}
			equipGhostItem(ItemID.DEATH_CLIMBINGBOOTS);
			equipGhostItem(ItemID.RUNE_SWORD);
			client.bankOpen = false;
			client.position = new WorldPoint(2970, 3239, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 15);
			receiveGhostItem(ItemID.IRON_ORE);
			client.position = new WorldPoint(2975, 3369, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 15);
			consume(ItemID.IRON_ORE, 1);
			receiveGhostItem(ItemID.IRON_BAR); // Observed successful smelt.
			client.position = new WorldPoint(3097, 3259, 0);
			consume(ItemID.COINS, 18);
			receiveGhostItem(ItemID.ROPE);
			client.position = new WorldPoint(3174, 3177, 0);
			receiveGhostItem(ItemID.SWAMP_TAR);
			int sledLog = account.isIronman() ? ItemID.MAPLE_LOGS : ItemID.YEW_LOGS;
			client.position = account.isIronman() ? new WorldPoint(2725, 3500, 0) : new WorldPoint(2710, 3464, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.WOODCUTTING) >= (account.isIronman() ? 45 : 60));
			receiveGhostItem(sledLog);
			client.position = new WorldPoint(2807, 3414, 0);
			receiveGhostItem(ItemID.INSECT_REPELLENT);
			client.position = new WorldPoint(2760, 3445, 0);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.BUCKET_WAX);
			client.position = new WorldPoint(2792, 3414, 0);
			consume(ItemID.COINS, 25);
			receiveGhostItem(ItemID.CAKE_TIN);
			return sledLog;
		}

		void preserveArravsHeartJar()
		{
			preserveArravsHeartJar(ArravStock.MID);
		}

		private void preserveArravsHeartJar(ArravStock stock)
		{
			var quest = QuestHelperQuest.THE_CURSE_OF_ARRAV;
			for (var prerequisite : List.of(QuestHelperQuest.TROLL_ROMANCE, QuestHelperQuest.DEFENDER_OF_VARROCK))
				assertEquals(2, journal.get(prerequisite.getId()), prerequisite.toString());
			for (var gate : Map.of(Skill.MINING, 64, Skill.RANGED, 62, Skill.THIEVING, 62, Skill.AGILITY, 61,
				Skill.STRENGTH, 58, Skill.SLAYER, 37).entrySet())
				assertTrue(client.client.getRealSkillLevel(gate.getKey()) >= gate.getValue(), gate.getKey().getName());
			openBankAt(SEERS_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdraw(packFor(Stop.COA_TOMB), ItemID.RING_OF_LIFE, 1);
			withdrawCombatStock(ItemID.COINS, 10);
			withdrawCombatStock(ItemID.WATER_SKIN4, 1);
			withdrawCombatStock(stock.crossbow, 1);
			withdrawCombatStock(stock.bolts, stock.mastabaBolts + 2);
			withdrawCombatStock(stock.food, 6);
			equipGhostItem(stock.crossbow);
			client.bankOpen = false;
			client.position = new WorldPoint(2640, 3477, 0);
			for (int berry = 0; berry < 3; berry++) receiveGhostItem(ItemID.DWELLBERRIES);
			walkFromShantayToUzer(ItemID.WATER_SKIN4, ItemID.WATER_SKIN3);
			visitMidCheckpoint(Stop.COA_START);
			journal.put(quest.getId(), 0);
			curseArravStage = 4;
			visitMidCheckpoint(Stop.COA_TOMB);
			assertTrue(freeSlots() >= 2);
			assertEquals(3, quantity(ItemID.DWELLBERRIES));
			client.position = new WorldPoint(3848, 4577, 0);
			curseArravStage = 6;
			assertMidCheckpoint(Stop.COA_NORTH_KEY);
			client.position = new WorldPoint(3875, 4554, 0);
			receiveGhostItem(ItemID.COA_MASTABA_KEY_1);
			assertMidCheckpoint(Stop.COA_SOUTH_KEY);
			client.position = new WorldPoint(3880, 4585, 0);
			receiveGhostItem(ItemID.COA_MASTABA_KEY_2);
			assertMidCheckpoint(Stop.COA_SOUTH_LEVER);
			client.position = new WorldPoint(3894, 4553, 0);
			consume(ItemID.COA_MASTABA_KEY_2, 1);
			mastabaSouthLever = 1;
			updateBag();
			assertMidCheckpoint(Stop.COA_SOUTH_LEVER);
			assertFalse(packFor(Stop.COA_SOUTH_LEVER).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COA_MASTABA_KEY_2));
			mastabaSouthLever = 2;
			assertMidCheckpoint(Stop.COA_NORTH_LEVER);
			client.position = new WorldPoint(3894, 4598, 0);
			consume(ItemID.COA_MASTABA_KEY_1, 1);
			mastabaNorthLever = 2;
			updateBag();
			curseArravStage = 10;
			assertMidCheckpoint(Stop.COA_GOLEM);
			client.position = new WorldPoint(3860, 4595, 0);
			assertTrue(wearing(stock.crossbow));
			consume(stock.bolts, stock.mastabaBolts);
			consume(stock.food, 4);
			updateBag();
			curseArravStage = 12;
			assertMidCheckpoint(Stop.COA_BASEMENT);
			client.position = new WorldPoint(3894, 4714, 0);
			assertMidCheckpoint(Stop.COA_TILES);
			completedFlags.add(VarbitID.COA_FLOOR_PUZZLE_DISABLED);
			assertMidCheckpoint(Stop.COA_JAR);
			client.position = new WorldPoint(3854, 4722, 0);
			receiveGhostItem(ItemID.COA_CANOPIC_JAR_OIL);
			assertMidCheckpoint(Stop.COA_MURAL);
			client.position = new WorldPoint(3852, 4687, 0);
			curseArravStage = 16;
			assertMidCheckpoint(Stop.COA_BERRIES);
			consume(ItemID.DWELLBERRIES, 3);
			consume(ItemID.COA_CANOPIC_JAR_OIL, 1);
			receiveGhostItem(ItemID.COA_CANOPIC_JAR_OIL_BERRIES);
			assertMidCheckpoint(Stop.COA_RING);
			consume(ItemID.RING_OF_LIFE, 1);
			consume(ItemID.COA_CANOPIC_JAR_OIL_BERRIES, 1);
			receiveGhostItem(ItemID.COA_CANOPIC_JAR_COMPLETE);
			curseArravStage = 18;
			client.position = new WorldPoint(3894, 4714, 0);
			client.position = new WorldPoint(3848, 4577, 0);
			client.position = CurseArravProgress.MASTABA;
			visitMidCheckpoint(Stop.COA_JAR_REPORT);
			assertEquals(1, quantity(ItemID.COA_CANOPIC_JAR_COMPLETE));
			curseArravStage = 20;
			assertMidCheckpoint(Stop.COA_TROLLHEIM);
		}

		void recoverZemouregalsPlans()
		{
			recoverZemouregalsPlans(ArravStock.MID);
		}

		private void recoverZemouregalsPlans(ArravStock stock)
		{
			openBankAt(EAST_FALADOR_BANK);
			depositExcept(Set.of(ItemID.COA_CANOPIC_JAR_COMPLETE, ItemID.COINS, ItemID.WATER_SKIN3));
			depositWornEquipment();
			var pack = packFor(Stop.COA_TROLLHEIM);
			int usablePickaxe = pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& entry.getName().equals("usable pickaxe")).findFirst().orElseThrow().getItemId();
			withdraw(pack, usablePickaxe, 1);
			withdrawCombatStock(ItemID.DEATH_CLIMBINGBOOTS, 1);
			withdrawCombatStock(stock.food, 4);
			equipGhostItem(ItemID.DEATH_CLIMBINGBOOTS);
			client.bankOpen = false;
			assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 15);
			assertTrue(wearing(ItemID.DEATH_CLIMBINGBOOTS));
			visitMidCheckpoint(Stop.COA_TROLLHEIM);
			client.position = new WorldPoint(2772, 10233, 0);
			consume(stock.food, 2);
			updateBag();
			client.position = new WorldPoint(2809, 3861, 0);
			var rubbleStages = List.of(Stop.COA_RUBBLE_ONE, Stop.COA_RUBBLE_TWO, Stop.COA_RUBBLE_THREE, Stop.COA_RUBBLE_FOUR);
			var caveRooms = List.of(new WorldPoint(2764, 10266, 0), new WorldPoint(2766, 10279, 0),
				new WorldPoint(2787, 10267, 0), new WorldPoint(2789, 10285, 0));
			for (int room = 0; room < rubbleStages.size(); room++)
			{
				client.position = caveRooms.get(room);
				assertTrue(CurseArravProgress.inTunnels(client.position));
				assertMidCheckpoint(rubbleStages.get(room));
				assertEquals(1, quantity(usablePickaxe));
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 64);
				// Each section must remain cleared in the journal before the planner advances to the next puzzle.
				curseArravStage = 24 + 2 * room;
			}
			client.position = new WorldPoint(2811, 10267, 0);
			assertMidCheckpoint(Stop.COA_FORT);
			client.position = new WorldPoint(2856, 3871, 0);
			curseArravStage = 32;
			assertMidCheckpoint(Stop.COA_ARRAV);
			curseArravStage = 34;
			assertMidCheckpoint(Stop.COA_TAPESTRY);
			client.position = new WorldPoint(2861, 3865, 0);
			assertTrue(freeSlots() >= 2);
			receiveGhostItem(ItemID.COA_BASE_PLANS);
			receiveGhostItem(ItemID.COA_BASE_KEY);
			curseArravStage = 36;
			assertMidCheckpoint(Stop.COA_PLANS);
			walkFromShantayToUzer(ItemID.WATER_SKIN3, ItemID.WATER_SKIN2);
			visitMidCheckpoint(Stop.COA_PLANS);
			assertEquals(1, quantity(ItemID.COA_BASE_KEY));
			consume(ItemID.COA_BASE_PLANS, 1);
			updateBag();
			curseArravStage = 38;
			assertMidCheckpoint(Stop.COA_PLANS);
			curseArravStage = 42;
			assertMidCheckpoint(Stop.COA_BASE);
		}

		private void walkFromShantayToUzer(int fullSkin, int remainingSkin)
		{
			client.position = SHANTAY_BANK;
			consume(ItemID.COINS, 5);
			receiveGhostItem(ItemID.SHANTAY_PASS);
			consume(ItemID.SHANTAY_PASS, 1);
			consume(fullSkin, 1);
			receiveGhostItem(remainingSkin);
			// The northern bridge across the River Elid permits a walking route to Uzer.
			client.position = new WorldPoint(3380, 3054, 0);
		}

		void finishTheCurseOfArrav()
		{
			finishTheCurseOfArrav(ArravStock.MID);
		}

		private void finishTheCurseOfArrav(ArravStock stock)
		{
			var quest = QuestHelperQuest.THE_CURSE_OF_ARRAV;
			prepareArravHeist(stock);
			visitMidCheckpoint(Stop.COA_BASE);
			curseArravStage = 44;
			client.position = new WorldPoint(3536, 4571, 0);
			assertMidCheckpoint(Stop.COA_BASE_KEY);
			client.position = new WorldPoint(3540, 4597, 0);
			client.position = new WorldPoint(3576, 4604, 0);
			consume(ItemID.COA_BASE_KEY, 1);
			updateBag();
			curseArravStage = 46;
			assertMidCheckpoint(Stop.COA_SEWER);
			crossArravSewer();
			curseArravStage = 48;
			assertMidCheckpoint(Stop.COA_CODE_KEY);
			client.position = new WorldPoint(3609, 4565, 0);
			assertTrue(freeSlots() >= 2);
			receiveGhostItem(ItemID.COA_CODE_KEY);
			assertMidCheckpoint(Stop.COA_STRIPS);
			client.position = new WorldPoint(3612, 4575, 0);
			receiveGhostItem(ItemID.COA_DECODER_STRIPS);
			curseArravStage = 50;
			assertMidCheckpoint(Stop.COA_DECODER);
			assertEquals(1, quantity(ItemID.COA_CODE_KEY));
			assertEquals(1, quantity(ItemID.COA_DECODER_STRIPS));
			curseArravStage = 52;
			client.position = new WorldPoint(3615, 4582, 0);
			assertMidCheckpoint(Stop.COA_GRAPPLE);
			equipGhostItem(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE);
			assertTrue(wearing(stock.crossbow));
			assertTrue(wearing(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE));
			client.position = new WorldPoint(3638, 4582, 0);
			assertMidCheckpoint(Stop.COA_HEART);
			curseArravStage = 54;
			assertMidCheckpoint(Stop.COA_FIGHT);
			assertEquals(1, quantity(ItemID.COA_CANOPIC_JAR_COMPLETE));
			assertEquals(2, journal.get(QuestHelperQuest.GHOSTS_AHOY.getId()));
			assertEquals(1, quantity(ItemID.ECTOPHIAL));
			client.position = new WorldPoint(3661, 3522, 0);
			openBankAt(VARROCK_BANK);
			depositWornEquipment();
			depositExcept(Set.of(ItemID.COA_CANOPIC_JAR_COMPLETE, stock.bolts, stock.food));
			var retry = packFor(Stop.COA_FIGHT);
			assertFalse(retry.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE));
			withdraw(retry, ItemID.SLAYER_BOOTS, 1);
			withdrawCombatStock(stock.crossbow, 1);
			equipGhostItem(ItemID.SLAYER_BOOTS);
			equipGhostItem(stock.crossbow);
			client.bankOpen = false;
			client.position = CurseArravProgress.BASE;
			assertMidCheckpoint(Stop.COA_FIGHT);
			crossArravSewer();
			client.position = new WorldPoint(3615, 4582, 0);
			assertMidCheckpoint(Stop.COA_FIGHT);
			assertFalse(wearing(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE));
			assertTrue(wearing(stock.crossbow));
			// The combat observations account for the bolts used against Arrav and the zombies.
			consume(stock.bolts, stock.vaultBolts);
			consume(stock.food, stock.vaultMeals);
			updateBag();
			curseArravStage = 56;
			assertMidCheckpoint(Stop.COA_VICTORY);
			consume(ItemID.COA_CANOPIC_JAR_COMPLETE, 1);
			receiveGhostItem(ItemID.COA_CANOPIC_JAR_LIQUID_HEART);
			client.position = CurseArravProgress.OASIS; // Elias takes both characters back to Uzer after the scene.
			curseArravStage = 58;
			assertMidCheckpoint(Stop.COA_FINISH);
			consume(ItemID.COA_CANOPIC_JAR_LIQUID_HEART, 1);
			updateBag();
			claimReviewedRewards(quest, 2, Map.of(Skill.MINING, 40_000, Skill.THIEVING, 40_000, Skill.AGILITY, 40_000));
		}

		private void prepareArravHeist(ArravStock stock)
		{
			openBankAt(VARROCK_BANK);
			depositExcept(Set.of(ItemID.COA_CANOPIC_JAR_COMPLETE, ItemID.COA_BASE_KEY));
			depositWornEquipment();
			withdrawCombatStock(ItemID.COINS, 250);
			withdrawCombatStock(ItemID.ECTOPHIAL, 1);
			withdrawCombatStock(stock.crossbow, 1);
			withdrawCombatStock(stock.bolts, stock.vaultBolts + 5);
			withdrawCombatStock(stock.food, 12);
			int grapple = ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE;
			if (bankStock.getOrDefault(grapple, 0) > 0)
			{
				withdrawCombatStock(grapple, 1);
			}
			else
			{
				withdrawCombatStock(ItemID.MITHRIL_BAR, 2);
				withdrawCombatStock(ItemID.HAMMER, 1);
				client.bankOpen = false;
				makeArravGrapple();
			}
			client.bankOpen = false;
			client.position = new WorldPoint(2931, 3536, 0);
			consume(ItemID.COINS, 200);
			receiveGhostItem(ItemID.SLAYER_BOOTS);
			equipGhostItem(ItemID.SLAYER_BOOTS);
			equipGhostItem(stock.crossbow);
		}

		private void makeArravGrapple()
		{
			client.position = new WorldPoint(3013, 3223, 0);
			consume(ItemID.COINS, 20);
			for (int feather = 0; feather < 10; feather++) receiveGhostItem(ItemID.FEATHER);
			client.position = new WorldPoint(3097, 3259, 0);
			consume(ItemID.COINS, 18);
			receiveGhostItem(ItemID.ROPE);
			client.position = new WorldPoint(2919, 3574, 0);
			assertTrue(client.client.getBoostedSkillLevel(Skill.SMITHING) >= 59);
			assertTrue(client.client.getBoostedSkillLevel(Skill.FLETCHING) >= 59);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.MITHRIL_BAR, 2);
			receiveGhostItem(ItemID.XBOWS_GRAPPLE_TIP_MITHRIL);
			for (int bolt = 0; bolt < 10; bolt++) receiveGhostItem(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_UNFEATHERED);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_UNFEATHERED, 10);
			consume(ItemID.FEATHER, 10);
			for (int bolt = 0; bolt < 10; bolt++) receiveGhostItem(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL, 1);
			consume(ItemID.XBOWS_GRAPPLE_TIP_MITHRIL, 1);
			receiveGhostItem(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL);
			consume(ItemID.ROPE, 1);
			consume(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL, 1);
			receiveGhostItem(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE);
		}

		private void crossArravSewer()
		{
			client.position = new WorldPoint(3609, 4598, 0);
			assertTrue(wearing(ItemID.SLAYER_BOOTS));
			client.position = new WorldPoint(3741, 4573, 0);
			client.position = new WorldPoint(3609, 4572, 0);
		}

		void replayContact(boolean useMagic)
		{
			var quest = QuestHelperQuest.CONTACT;
			assertEquals(2, journal.get(QuestHelperQuest.PRINCE_ALI_RESCUE.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.ICTHLARINS_LITTLE_HELPER.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 40);
			openBankAt(SHANTAY_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(ItemID.COINS, 320);
			if (useMagic)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 59);
				assertEquals(0, client.client.getVarbitValue(VarbitID.SPELLBOOK));
				withdrawCombatStock(ItemID.STAFF_OF_AIR, 1);
				withdrawCombatStock(ItemID.FIRERUNE, 120);
				withdrawCombatStock(ItemID.DEATHRUNE, 30);
				withdrawCombatStock(ItemID._3DOSEANTIPOISON, 1);
				withdrawCombatStock(ItemID.TROUT, 16);
				equipGhostItem(ItemID.STAFF_OF_AIR);
			}
			else
			{
				withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
				withdrawCombatStock(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 30);
				withdrawCombatStock(ItemID.ANTIVENOM3, 1);
				withdrawCombatStock(ItemID.SHARK, 10);
				equipGhostItem(ItemID.XBOWS_CROSSBOW_RUNITE);
			}
			if (account.isIronman()) withdrawCombatStock(ItemID.TINDERBOX, 1);
			client.bankOpen = false;
			consume(ItemID.COINS, 60);
			for (int skin = 0; skin < 2; skin++) receiveGhostItem(ItemID.WATER_SKIN4);
			walkToSophanem(ItemID.WATER_SKIN4, ItemID.WATER_SKIN2);
			visitMidCheckpoint(Stop.CT_START);
			journal.put(quest.getId(), 0);
			contactStage = 30;
			visitMidCheckpoint(Stop.CT_JEX);
			contactStage = 40;
			visitMidCheckpoint(Stop.CT_ENTER);
			client.position = ContactProgress.BANK;
			assertMidCheckpoint(Stop.CT_LIGHT);
			consume(ItemID.COINS, 200);
			receiveGhostItem(ItemID.TORCH_UNLIT);
			if (!account.isIronman())
			{
				consume(ItemID.COINS, 50);
				receiveGhostItem(ItemID.TINDERBOX);
			}
			relightSophanemTorch();
			visitMidCheckpoint(Stop.CT_MAZE);
			client.position = new WorldPoint(2166, 4409, 2);
			assertMidCheckpoint(Stop.CT_LADDER);
			client.position = new WorldPoint(2140, 4383, 1);
			consume(ItemID.TORCH_LIT, 1);
			receiveGhostItem(ItemID.TORCH_UNLIT);
			relightSophanemTorch();
			assertMidCheckpoint(Stop.CT_PIT);
			client.position = new WorldPoint(2140, 4383, 2);
			visitMidCheckpoint(Stop.CT_LADDER);
			client.position = Stop.CT_NOTES.destination;
			assertMidCheckpoint(Stop.CT_NOTES);
			receiveGhostItem(ItemID.CONTACT_KALEEF_SCROLL);
			assertMidCheckpoint(Stop.CT_READ);
			contactStage = 50;
			visitMidCheckpoint(Stop.CT_MAISA);
			contactStage = 60;
			leaveSophanemChasm(false);
			consume(ItemID.WATER_SKIN2, 1);
			receiveGhostItem(ItemID.WATER_SKIN1);
			client.position = DesertTravel.PASS_SOUTH;
			visitMidCheckpoint(Stop.CT_OSMAN);
			contactStage = 70;
			walkToSophanem(ItemID.WATER_SKIN4, ItemID.WATER_SKIN2);
			visitMidCheckpoint(Stop.CT_PLAN);
			contactStage = 80;
			visitMidCheckpoint(Stop.CT_RETURN);
			client.position = ContactProgress.BANK;
			visitMidCheckpoint(Stop.CT_BOSS_MAZE);
			client.position = new WorldPoint(2166, 4409, 2);
			visitMidCheckpoint(Stop.CT_BOSS_LADDER);
			client.position = Stop.CT_SCARAB.destination;
			assertMidCheckpoint(Stop.CT_SCARAB);
			assertEquals(1, quantity(ItemID.TORCH_LIT));
			if (useMagic)
			{
				assertTrue(wearing(ItemID.STAFF_OF_AIR));
				consume(ItemID.DEATHRUNE, 24);
				consume(ItemID.FIRERUNE, 96);
				consume(ItemID.TROUT, 13);
				consume(ItemID._3DOSEANTIPOISON, 1);
				receiveGhostItem(ItemID._2DOSEANTIPOISON);
			}
			else
			{
				assertTrue(wearing(ItemID.XBOWS_CROSSBOW_RUNITE));
				consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 26);
				consume(ItemID.SHARK, 6);
				consume(ItemID.ANTIVENOM3, 1);
				receiveGhostItem(ItemID.ANTIVENOM2);
			}
			contactStage = 110;
			assertMidCheckpoint(Stop.CT_REPORT);
			contactStage = 120;
			leaveSophanemChasm(true);
			assertMidCheckpoint(Stop.CT_FINISH);
			assertTrue(freeSlots() >= 2);
			receiveGhostItem(ItemID.CONTACT_KERIS);
			receiveGhostItem(ItemID.CONTACT_LANTERN);
			journal.put(quest.getId(), 2);
			contactStage = 130;
			client.xp.put(Skill.THIEVING, client.observedXp(Skill.THIEVING) + 7_000);
			points++;
		}

		private void walkToSophanem(int waterBefore, int waterAfter)
		{
			client.position = DesertTravel.NORTHERN_SHOP;
			consume(ItemID.COINS, 5);
			receiveGhostItem(ItemID.SHANTAY_PASS);
			consume(ItemID.SHANTAY_PASS, 1);
			consume(waterBefore, 1);
			receiveGhostItem(waterAfter);
			client.position = new WorldPoint(3306, 2804, 0);
		}

		private void relightSophanemTorch()
		{
			assertMidCheckpoint(Stop.CT_IGNITE);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			consume(ItemID.TORCH_UNLIT, 1);
			receiveGhostItem(ItemID.TORCH_LIT);
		}

		private void leaveSophanemChasm(boolean afterFight)
		{
			visitMidCheckpoint(afterFight ? Stop.CT_CHASM_UP : Stop.CT_FIRST_CHASM_UP);
			client.position = Stop.CT_BOSS_LADDER.destination;
			visitMidCheckpoint(afterFight ? Stop.CT_MAZE_UP : Stop.CT_FIRST_MAZE_UP);
			client.position = ContactProgress.BANK;
			visitMidCheckpoint(afterFight ? Stop.CT_BANK_UP : Stop.CT_FIRST_BANK_UP);
			client.position = ContactProgress.TEMPLE;
		}

		void spendContactWishes()
		{
			for (int wishes = 2; wishes > 0; wishes--)
			{
				assertMidCheckpoint(Stop.CT_LAMP);
				var lamp = midRegionalRoute().contact;
				assertEquals(wishes, lamp.wishes);
				assertTrue(ContactProgress.LAMP_SKILLS.contains(lamp.lampSkill));
				int before = client.observedXp(lamp.lampSkill);
				client.xp.put(lamp.lampSkill, before + ContactProgress.LAMP_XP);
				contactWishesSpent++;
				assertEquals(before + ContactProgress.LAMP_XP, client.observedXp(lamp.lampSkill));
			}
			consume(ItemID.CONTACT_LANTERN, 1);
			updateBag();
			assertTrue(midRegionalRoute().contact.rewards().isEmpty());
		}

		void openTheUllekTomb()
		{
			openTheUllekTomb(UllekCombatStock.MID_GAME);
		}

		private void openTheUllekTomb(UllekCombatStock stock)
		{
			var quest = QuestHelperQuest.BENEATH_CURSED_SANDS;
			assertEquals(2, journal.get(QuestHelperQuest.CONTACT.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.AGILITY) >= 62);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 55);
			assertTrue(client.client.getRealSkillLevel(Skill.FIREMAKING) >= 55);
			openBankAt(ContactProgress.BANK);
			depositExcept(Set.of(ItemID.CONTACT_KERIS, ItemID.TINDERBOX, ItemID.WATER_SKIN1, ItemID.WATER_SKIN2));
			depositWornEquipment();
			for (int item : List.of(ItemID.CONTACT_KERIS, ItemID.TINDERBOX))
				if (quantity(item) == 0) withdrawCombatStock(item, 1);
			if (quantity(ItemID.WATER_SKIN1) + quantity(ItemID.WATER_SKIN2) == 0)
				withdrawCombatStock(ItemID.WATER_SKIN4, 1);
			var excavation = packFor(Stop.BCS_FURNACE);
			withdraw(excavation, ItemID.COAL, 1);
			withdraw(excavation, ItemID.IRON_BAR, 1);
			withdrawCombatStock(stock.food, 16);
			withdrawCombatStock(stock.crossbow, 1);
			withdrawCombatStock(stock.bolts, stock.drawn);
			withdrawCombatStock(ItemID.COINS, 60);
			assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 50);
			equipGhostItem(ItemID.CONTACT_KERIS);
			client.bankOpen = false;
			client.position = ContactProgress.TEMPLE;
			visitMidCheckpoint(Stop.BCS_START);
			journal.put(quest.getId(), 0);
			cursedSandsStage = 2;
			visitMidCheckpoint(Stop.BCS_MESSAGE);
			receiveGhostItem(ItemID.BCS_MAISA_MESSAGE);
			cursedSandsStage = 4;
			visitMidCheckpoint(Stop.BCS_READ_MESSAGE);
			assertEquals(1, quantity(ItemID.BCS_MAISA_MESSAGE));
			cursedSandsStage = 6;
			visitMidCheckpoint(Stop.BCS_MAISA);
			cursedSandsStage = 14;
			visitMidCheckpoint(Stop.BCS_PYRAMID);
			completedFlags.add(VarbitID.BCS_INVESTIGATED_ENTRY);
			cursedSandsStage = 16;
			visitMidCheckpoint(Stop.BCS_GUARD_START);
			cursedSandsStage = 18;
			when(client.client.isInInstancedRegion()).thenReturn(true);
			assertMidCheckpoint(Stop.BCS_GUARD);
			assertFalse(client.client.isPrayerActive(net.runelite.api.Prayer.PROTECT_FROM_MELEE));
			assertFalse(client.client.isPrayerActive(net.runelite.api.Prayer.PROTECT_FROM_MAGIC));
			assertFalse(client.client.isPrayerActive(net.runelite.api.Prayer.PROTECT_FROM_MISSILES));
			assertTrue(wearing(ItemID.CONTACT_KERIS));
			consume(stock.food, 5);
			updateBag();
			cursedSandsStage = 20;
			when(client.client.isInInstancedRegion()).thenReturn(false);
			visitMidCheckpoint(Stop.BCS_AFTER_GUARD);
			cursedSandsStage = 22;
			visitMidCheckpoint(Stop.BCS_CLIFFS);
			cursedSandsStage = 26;
			visitMidCheckpoint(Stop.BCS_SPADE);
			receiveGhostItem(ItemID.SPADE);
			visitMidCheckpoint(Stop.BCS_RUINS_IN);
			client.position = new WorldPoint(3411, 2802, 0);
			visitMidCheckpoint(Stop.BCS_FURNACE);
			cursedSandsStage = 28;
			visitMidCheckpoint(Stop.BCS_COAL);
			consume(ItemID.COAL, 1);
			updateBag();
			cursedSandsStage = 30;
			visitMidCheckpoint(Stop.BCS_FIRE);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			cursedSandsStage = 32;
			visitMidCheckpoint(Stop.BCS_WELL);
			receiveGhostItem(ItemID.BCS_TABLET);
			visitMidCheckpoint(Stop.BCS_READ_TABLET);
			scarabMouldEvidence = 2;
			visitMidCheckpoint(Stop.BCS_RUINS_OUT_DIG);
			client.position = new WorldPoint(3419, 2803, 0);
			visitMidCheckpoint(Stop.BCS_DIG);
			assertEquals(1, quantity(ItemID.SPADE));
			receiveGhostItem(ItemID.BCS_CHEST);
			cursedSandsStage = 34;
			assertMidCheckpoint(Stop.BCS_OPEN_CHEST);
			assertEquals(1, quantity(ItemID.BCS_TABLET));
			consume(ItemID.BCS_CHEST, 1);
			receiveGhostItem(ItemID.BCS_EMBLEM_MOULD);
			visitMidCheckpoint(Stop.BCS_RUINS_BACK);
			client.position = new WorldPoint(3411, 2802, 0);
			visitMidCheckpoint(Stop.BCS_CAST);
			consume(ItemID.IRON_BAR, 1);
			receiveGhostItem(ItemID.BCS_EMBLEM);
			cursedSandsStage = 36;
			visitMidCheckpoint(Stop.BCS_PILLAR);
			consume(ItemID.BCS_EMBLEM, 1);
			updateBag();
			var scarabPuzzle = mock(net.runelite.api.widgets.Widget.class);
			when(client.client.getWidget(750, 3)).thenReturn(scarabPuzzle);
			assertMidCheckpoint(Stop.BCS_ROTATE);
			when(client.client.getWidget(750, 3)).thenReturn(null);
			cursedSandsStage = 38;
			visitMidCheckpoint(Stop.BCS_ENTER);
		}

		void meetTheHighPriestOfScabaras()
		{
			meetTheHighPriestOfScabaras(UllekCombatStock.MID_GAME);
		}

		private void meetTheHighPriestOfScabaras(UllekCombatStock stock)
		{
			client.position = Stop.BCS_MAGES.destination;
			assertMidCheckpoint(Stop.BCS_MAGES);
			assertTrue(wearing(ItemID.CONTACT_KERIS));
			consume(stock.food, 3);
			updateBag();
			cursedSandsStage = 42;
			visitMidCheckpoint(Stop.BCS_DOWN);
			client.position = Stop.BCS_UP.destination;
			cursedSandsStage = 44;
			visitMidCheckpoint(Stop.BCS_LEVER_S);
			var view = mock(WorldView.class);
			var scene = mock(Scene.class);
			var tile = mock(Tile.class);
			var lever = mock(GameObject.class);
			when(view.getScene()).thenReturn(scene);
			when(view.getBaseX()).thenReturn(3392);
			when(view.getBaseY()).thenReturn(9216);
			when(view.getSizeX()).thenReturn(104);
			when(view.getSizeY()).thenReturn(104);
			var tiles = new Tile[4][104][104];
			var south = Stop.BCS_LEVER_S.destination;
			tiles[0][south.getX() - 3392][south.getY() - 9216] = tile;
			when(scene.getTiles()).thenReturn(tiles);
			when(tile.getGameObjects()).thenReturn(new GameObject[]{lever});
			when(lever.getId()).thenReturn(ObjectID.BCS_TOMB_LEVER_ON);
			when(client.client.getTopLevelWorldView()).thenReturn(view);
			visitMidCheckpoint(Stop.BCS_LEVER_N);
			cursedSandsStage = 46;
			when(client.client.getTopLevelWorldView()).thenReturn(null);
			visitMidCheckpoint(Stop.BCS_RIDDLE_DOOR);
			visitMidCheckpoint(Stop.BCS_RIDDLE);
			cursedSandsStage = 48;
			visitMidCheckpoint(Stop.BCS_TOMB_DOOR);
			visitMidCheckpoint(Stop.BCS_SPIRIT);
			cursedSandsStage = 54;
			visitMidCheckpoint(Stop.BCS_KEY);
			receiveGhostItem(ItemID.BCS_TOMB_KEY);
			cursedSandsStage = 56;
			visitMidCheckpoint(Stop.BCS_TOMB_BACK);
			client.position = new WorldPoint(3390, 9248, 0);
			visitMidCheckpoint(Stop.BCS_RIDDLE_BACK);
			client.position = new WorldPoint(3406, 9248, 0);
			visitMidCheckpoint(Stop.BCS_UP);
			client.position = Stop.BCS_DOWN.destination;
			visitMidCheckpoint(Stop.BCS_UNLOCK_BOSS);
			assertEquals(1, quantity(ItemID.BCS_TOMB_KEY));
			assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= stock.rangedLevel);
			assertTrue(wearing(ItemID.CONTACT_KERIS));
			client.worn = new Item[0];
			receiveGhostItem(ItemID.CONTACT_KERIS);
			equipGhostItem(stock.crossbow);
			consume(stock.bolts, stock.drawn);
			client.worn = new Item[]{new Item(stock.crossbow, 1), new Item(stock.bolts, stock.drawn)};
			consume(ItemID.BCS_TOMB_KEY, 1);
			cursedSandsStage = 58;
			visitMidCheckpoint(Stop.BCS_BOSS_DOOR);
			client.position = new WorldPoint(3431, 9248, 2);
			visitMidCheckpoint(Stop.BCS_PRIEST_INNER);
			assertMidCheckpoint(Stop.BCS_CHAMPION);
			assertTrue(wearing(stock.crossbow));
			assertTrue(wearing(stock.bolts));
			client.worn = new Item[]{new Item(stock.crossbow, 1), new Item(stock.bolts, stock.drawn - stock.spent)};
			consume(stock.food, 6);
			updateBag();
			cursedSandsStage = 62;
			visitMidCheckpoint(Stop.BCS_SCABARAS);
			cursedSandsStage = 68;
			visitMidCheckpoint(Stop.BCS_LEAVE_ARENA);
			client.position = new WorldPoint(3431, 9248, 2);
			visitMidCheckpoint(Stop.BCS_LEAVE_PASSAGE);
			visitMidCheckpoint(Stop.BCS_LEAVE_DUNGEON);
			client.position = CursedSandsProgress.ULLEK_ENTRANCE;
			visitMidCheckpoint(Stop.BCS_RUINS_OUT);
			visitMidCheckpoint(Stop.BCS_NARDAH);
			cursedSandsStage = 72;
		}

		void finishBeneathCursedSands()
		{
			finishBeneathCursedSands(UllekCombatStock.MID_GAME);
		}

		private void finishBeneathCursedSands(UllekCombatStock stock)
		{
			visitMidCheckpoint(Stop.BCS_BEEF);
			consume(ItemID.COINS, 5);
			receiveGhostItem(ItemID.COOKED_MEAT);
			visitMidCheckpoint(Stop.BCS_STONES);
			cursedSandsStage = 74;
			assertMidCheckpoint(Stop.BCS_STONES);
			consume(ItemID.COOKED_MEAT, 1);
			updateBag();
			cursedSandsStage = 76;
			visitMidCheckpoint(Stop.BCS_LILY);
			receiveGhostItem(ItemID.BCS_LILY);
			visitMidCheckpoint(Stop.BCS_ZAHUR_LILY);
			consume(ItemID.BCS_LILY, 1);
			updateBag();
			cursedSandsStage = 80;
			visitMidCheckpoint(Stop.BCS_ZAHUR);
			cursedSandsStage = 82;
			visitMidCheckpoint(Stop.BCS_CHEMISTRY);
			cursedSandsStage = 84;
			visitMidCheckpoint(Stop.BCS_GET_CURE);
			receiveGhostItem(ItemID.BCS_CURE_CRATE);
			cursedSandsStage = 88;
			visitMidCheckpoint(Stop.BCS_DELIVER_CURE);
			consume(ItemID.BCS_CURE_CRATE, 1);
			updateBag();
			cursedSandsStage = 90;
			visitMidCheckpoint(Stop.BCS_SOPHANEM);
			cursedSandsStage = 92;
			openBankAt(ContactProgress.BANK);
			depositWornEquipment();
			depositExcept(Set.of(ItemID.WATER_SKIN1, ItemID.WATER_SKIN2, ItemID.WATER_SKIN4));
			withdrawCombatStock(ItemID.CONTACT_KERIS, 1);
			withdrawCombatStock(stock.food, 9);
			equipGhostItem(ItemID.CONTACT_KERIS);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.BCS_AKH_START);
			cursedSandsStage = 98;
			assertMidCheckpoint(Stop.BCS_AKH_START);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			assertMidCheckpoint(Stop.BCS_AKH);
			assertTrue(wearing(ItemID.CONTACT_KERIS));
			consume(stock.food, 6);
			updateBag();
			when(client.client.isInInstancedRegion()).thenReturn(false);
			cursedSandsStage = 100;
			visitMidCheckpoint(Stop.BCS_OSMAN);
			cursedSandsStage = 102;
			visitMidCheckpoint(Stop.BCS_FINISH);
			assertTrue(freeSlots() >= 2);
			receiveGhostItem(ItemID.KERIS_PARTISAN);
			receiveGhostItem(ItemID.WATER_CIRCLET_CHARGED);
			journal.put(QuestHelperQuest.BENEATH_CURSED_SANDS.getId(), 2);
			cursedSandsStage = 104;
			client.xp.put(Skill.AGILITY, client.observedXp(Skill.AGILITY) + 50_000);
			points += 2;
		}

		void consecrateGlarialsRestingPlace()
		{
			var quest = QuestHelperQuest.ROVING_ELVES;
			int stage = QuestVarPlayer.QUEST_ROVING_ELVES.getId();
			assertReviewedQuestStart(quest);
			openBankAt(SEERS_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			client.bankOpen = false;
			crossArandar(Stop.ROV_START);
			visitMidCheckpoint(Stop.ROV_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.ROV_ELUNED);
			when(client.client.getVarpValue(stage)).thenReturn(3);
			client.position = new WorldPoint(2526, 9584, 0); // Golrie in the Tree Gnome Village dungeon.
			receiveGhostItem(ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST);
			openBankAt(SEERS_BANK);
			withdrawCombatStock(ItemID.SHARK, 8);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ROV_GUARD);
			assertEquals(Set.of(ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST, ItemID.SHARK), inventory.keySet());
			assertEquals(0, client.worn.length);
			assertTrue(freeSlots() >= 1);
			client.position = new WorldPoint(2515, 9844, 0);
			consume(ItemID.SHARK, 5);
			receiveGhostItem(ItemID.ROVING_OLD_CONSECRATION_SEED);
			client.position = Stop.ROV_GUARD.destination;
			crossArandar(Stop.ROV_BLESS);
			visitMidCheckpoint(Stop.ROV_BLESS);
			consume(ItemID.ROVING_OLD_CONSECRATION_SEED, 1);
			receiveGhostItem(ItemID.ROVING_NEW_CONSECRATION_SEED);
			when(client.client.getVarpValue(stage)).thenReturn(4);
			if (account.isIronman())
			{
				consume(ItemID.ROVING_NEW_CONSECRATION_SEED, 1);
				updateBag();
				visitMidCheckpoint(Stop.ROV_BLESS);
				assertTrue(packFor(Stop.ROV_BLESS).entries.stream()
					.noneMatch(entry -> entry.getItemId() == ItemID.ROVING_OLD_CONSECRATION_SEED));
				receiveGhostItem(ItemID.ROVING_NEW_CONSECRATION_SEED);
			}
			openBankAt(SEERS_BANK);
			depositExcept(Set.of(ItemID.ROVING_NEW_CONSECRATION_SEED, ItemID.SHARK));
			var waterfall = packFor(Stop.ROV_PLANT);
			withdraw(waterfall, ItemID.SPADE, 1);
			withdrawRopeOrBuy(Stop.ROV_PLANT);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ROV_PLANT);
			assertEquals(1, quantity(ItemID.ROPE));
			client.position = new WorldPoint(2511, 3464, 0); // Raft, rope to the rock, then rope down the tree.
			client.position = new WorldPoint(2589, 9888, 0);
			receiveGhostItem(ItemID.BAXTORIAN_KEY_WATERFALL_QUEST);
			assertEquals(1, quantity(ItemID.BAXTORIAN_KEY_WATERFALL_QUEST));
			client.position = new WorldPoint(2603, 9907, 0);
			assertEquals(1, quantity(ItemID.SPADE));
			consume(ItemID.ROVING_NEW_CONSECRATION_SEED, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(5);
			client.position = new WorldPoint(2511, 3464, 0);
			crossArandar(Stop.ROV_FINISH);
			visitMidCheckpoint(Stop.ROV_FINISH);
			assertTrue(freeSlots() >= 1);
			receiveGhostItem(account.isIronman() ? ItemID.ROVING_CRYSTAL_SHIELD_500 : ItemID.ROVING_CRYSTAL_BOW_500);
			claimReviewedRewards(quest, 1, Map.of(Skill.STRENGTH, 10_000));
			assertMidCheckpoint(Stop.ME1_START);
		}

		private void crossArandar(Stop next)
		{
			assertEquals(0, quantity(ItemID.COINS));
			client.position = new WorldPoint(2396, 3306, 0);
			var pass = midRegionalRoute().elves.best(client.position, next.destination, Set.of(), true);
			assertNotNull(pass);
			assertEquals(0, pass.coins);
			assertEquals(next.destination.getPlane(), pass.arrival.getPlane());
			assertTrue(ElfTravel.insideTirannwn(pass.arrival));
			client.position = pass.arrival;
		}

		private void withdrawRopeOrBuy(Stop next)
		{
			var pack = packFor(next);
			if (bankStock.getOrDefault(ItemID.ROPE, 0) > 0)
			{
				withdraw(pack, ItemID.ROPE, 1);
				return;
			}
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ROPE
				&& entry.getQuantity() == 1 && entry.getDetail().contains("Ned")));
			withdrawCombatStock(ItemID.COINS, 18);
			client.bankOpen = false;
			client.position = new WorldPoint(3098, 3258, 0);
			consume(ItemID.COINS, 18);
			receiveGhostItem(ItemID.ROPE);
		}

		void enterTheMournerHeadquarters()
		{
			var quest = QuestHelperQuest.MOURNINGS_END_PART_I;
			int stage = QuestVarPlayer.QUEST_MOURNINGS_END_PART_I.getId();
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.ME1_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(2);
			client.position = ElfTravel.LLETYA;
			visitMidCheckpoint(Stop.ME1_ARIANWYN);
			receiveGhostItem(ItemID.MOURNING_TELEPORT_CRYSTAL_4);
			when(client.client.getVarpValue(stage)).thenReturn(3);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.MOURNING_TELEPORT_CRYSTAL_4, ItemID.SHARK));
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 12);
			withdrawCombatStock(ItemID.COINS, 20);
			int food = ItemID.SHARK;
			if (quantity(food) + bankStock.getOrDefault(food, 0) >= 5)
			{
				int needed = Math.max(0, 5 - quantity(food));
				if (needed > 0) withdrawCombatStock(food, needed);
			}
			else
			{
				int attack = client.client.getRealSkillLevel(Skill.ATTACK);
				int strength = client.client.getRealSkillLevel(Skill.STRENGTH);
				assertTrue(attack + strength >= 130 || attack == 99 || strength == 99);
				withdrawCombatStock(ItemID.COINS, 45);
				client.bankOpen = false;
				client.position = Stop.WGS_HARRALLAK.destination; // Enter the Warriors' Guild and walk to Lidio.
				food = ItemID.POTATO_CHEESE;
				for (int count = 0; count < 5; count++)
				{
					consume(ItemID.COINS, 9);
					receiveGhostItem(food);
				}
			}
			assertTrue(client.client.getBoostedSkillLevel(Skill.RANGED) >= 61);
			equipGhostItem(ItemID.XBOWS_CROSSBOW_RUNITE);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 12);
			client.worn = new Item[]{new Item(ItemID.XBOWS_CROSSBOW_RUNITE, 1),
				new Item(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 12)};
			updateBag();
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ME1_DISGUISE);
			assertTrue(freeSlots() >= 7);
			assertTrue(packFor(Stop.ME1_DISGUISE).leaveFree >= 7);
			assertTrue(wearing(ItemID.XBOWS_CROSSBOW_RUNITE));
			int baseRanged = client.client.getRealSkillLevel(Skill.RANGED);
			when(client.client.getBoostedSkillLevel(Skill.RANGED)).thenReturn(20);
			assertEquals(baseRanged, client.client.getRealSkillLevel(Skill.RANGED));
			assertMidCheckpoint(Stop.ME1_DISGUISE);
			consume(food, 3);
			client.worn = new Item[]{new Item(ItemID.XBOWS_CROSSBOW_RUNITE, 1),
				new Item(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 3)};
			when(client.client.getBoostedSkillLevel(Skill.RANGED)).thenAnswer(call -> client.client.getRealSkillLevel(Skill.RANGED));
			for (int piece : List.of(ItemID.GASMASK, ItemID.MOURNING_BLOODY_MOURNER_TOP, ItemID.MOURNING_RIPPED_MOURNER_LEGS,
				ItemID.MOURNING_MOURNER_BOOTS, ItemID.MOURNING_MOURNER_GLOVES, ItemID.MOURNING_MOURNER_CLOAK,
				ItemID.MOURNING_MOURNER_MESSAGE)) receiveGhostItem(piece);
			visitMidCheckpoint(Stop.ME1_SOAP);
			receiveGhostItem(ItemID.MOURNING_SOAP);
			// Buy a bucket from the nearby general store, then fill it at water.
			consume(ItemID.COINS, 2);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.BUCKET_WATER);
			consume(ItemID.MOURNING_SOAP, 1);
			consume(ItemID.BUCKET_WATER, 1);
			consume(ItemID.MOURNING_BLOODY_MOURNER_TOP, 1);
			receiveGhostItem(ItemID.MOURNING_MOURNER_TOP);
			client.position = new WorldPoint(3289, 3190, 0); // Silk trader in Al Kharid.
			consume(ItemID.COINS, 6);
			receiveGhostItem(ItemID.SILK);
			receiveGhostItem(ItemID.SILK);
			client.position = new WorldPoint(3092, 3421, 0); // Fur obtained from the bear south of Edgeville.
			receiveGhostItem(ItemID.FUR);
			var crystal = midRegionalRoute().elves.best(client.position, Stop.ME1_REPAIR.destination, Set.of(), true);
			assertNotNull(crystal);
			assertEquals(ElfTravel.LLETYA, crystal.arrival);
			consume(ItemID.MOURNING_TELEPORT_CRYSTAL_4, 1);
			receiveGhostItem(ItemID.MOURNING_TELEPORT_CRYSTAL_3);
			client.position = crystal.arrival;
			visitMidCheckpoint(Stop.ME1_REPAIR);
			consume(ItemID.MOURNING_RIPPED_MOURNER_LEGS, 1);
			consume(ItemID.SILK, 2);
			consume(ItemID.FUR, 1);
			receiveGhostItem(ItemID.MOURNING_MOURNER_LEGS);
			for (int piece : MourningProgress.DISGUISE) equipGhostItem(piece);
			visitMidCheckpoint(Stop.ME1_ASSIGN);
			assertTrue(MourningProgress.DISGUISE.stream().allMatch(this::wearing));
			consume(ItemID.MOURNING_MOURNER_MESSAGE, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(4);
			assertMidCheckpoint(Stop.ME1_ASSIGN);
			when(client.client.getVarpValue(stage)).thenReturn(5);
			receiveGhostItem(ItemID.MOURNING_GNOME_KEY);
			receiveGhostItem(ItemID.MOURNING_PAINT_GUN_BROKEN);
			assertMidCheckpoint(Stop.ME1_GNOME);
		}

		void dyeTheMournerSheep()
		{
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.MOURNING_TELEPORT_CRYSTAL_3, ItemID.MOURNING_GNOME_KEY,
				ItemID.MOURNING_PAINT_GUN_BROKEN));
			withdrawCombatStock(ItemID.MAGIC_LOGS, 1);
			withdrawCombatStock(ItemID.COINS, 140);
			client.bankOpen = false;
			client.position = new WorldPoint(2462, 3501, 1);
			consume(ItemID.COINS, 85);
			receiveGhostItem(ItemID.PREMADE_TOAD_CRUNCHIES);
			client.position = new WorldPoint(3231, 3296, 0); // Collect one hide and feather from the Lumbridge farms.
			receiveGhostItem(ItemID.COW_HIDE);
			receiveGhostItem(ItemID.FEATHER);
			client.position = new WorldPoint(3275, 3192, 0);
			consume(ItemID.COINS, 1);
			consume(ItemID.COW_HIDE, 1);
			receiveGhostItem(ItemID.LEATHER);
			visitMidCheckpoint(Stop.ME1_GNOME);
			client.position = new WorldPoint(2035, 4630, 0);
			assertEquals(1, quantity(ItemID.MOURNING_GNOME_KEY));
			when(client.client.getVarbitValue(VarbitID.MOURNING_GNOME)).thenReturn(5);
			assertEquals(1, quantity(ItemID.FEATHER));
			consume(ItemID.MOURNING_PAINT_GUN_BROKEN, 1);
			consume(ItemID.MAGIC_LOGS, 1);
			consume(ItemID.LEATHER, 1);
			consume(ItemID.PREMADE_TOAD_CRUNCHIES, 1);
			receiveGhostItem(ItemID.MOURNING_PAINT_GUN);
			when(client.client.getVarbitValue(VarbitID.MOURNING_GNOME)).thenReturn(9);
			completedFlags.add(VarbitID.MOURNING_DYE_CHAT);
			consume(ItemID.MOURNING_TELEPORT_CRYSTAL_3, 1);
			receiveGhostItem(ItemID.MOURNING_TELEPORT_CRYSTAL_2);
			client.position = ElfTravel.LLETYA;
			var paint = List.copyOf(midRegionalRoute().mourning.paintNeeded);
			assertEquals(4, paint.size());
			for (var colour : paint)
			{
				consume(ItemID.COINS, 6);
				receiveGhostItem(colour.dye);
			}
			client.position = new WorldPoint(2641, 3032, 0); // Rantz's cave supplies replacement bellows.
			receiveGhostItem(ItemID.EMPTY_OGRE_BELLOWS);
			visitMidCheckpoint(Stop.ME1_TOADS);
			for (var colour : paint)
			{
				consume(ItemID.EMPTY_OGRE_BELLOWS, 1);
				consume(colour.dye, 1);
				receiveGhostItem(colour.bellows);
				consume(colour.bellows, 1);
				receiveGhostItem(colour.toad);
				receiveGhostItem(ItemID.EMPTY_OGRE_BELLOWS);
			}
			visitMidCheckpoint(Stop.ME1_SHEEP);
			var ammo = Map.of("red", 1, "green", 2, "blue", 3, "yellow", 4);
			for (var colour : paint)
			{
				consume(colour.toad, 1);
				updateBag();
				when(client.client.getVarbitValue(VarbitID.MOURNING_GUN_AMMO)).thenReturn(ammo.get(colour.colour));
				assertMidCheckpoint(Stop.ME1_SHEEP);
				assertTrue(midRegionalRoute().mourning.toadsNeeded.isEmpty());
				completedFlags.add(colour.sheepFlag);
				when(client.client.getVarbitValue(VarbitID.MOURNING_GUN_AMMO)).thenReturn(0);
			}
			visitMidCheckpoint(Stop.ME1_REPORT);
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_MOURNINGS_END_PART_I.getId())).thenReturn(6);
		}

		void reportTheMournerPlot()
		{
			int stage = QuestVarPlayer.QUEST_MOURNINGS_END_PART_I.getId();
			visitMidCheckpoint(Stop.ME1_APPLE);
			client.position = new WorldPoint(2529, 3330, 0); // Rotten apple from the orchard.
			receiveGhostItem(ItemID.ROTTENAPPLES);
			visitMidCheckpoint(Stop.ME1_APPLE);
			consume(ItemID.ROTTENAPPLES, 1);
			receiveGhostItem(ItemID.MOURNING_SIEVE);
			when(client.client.getVarbitValue(VarbitID.MOURNING_ELENA)).thenReturn(4);
			visitMidCheckpoint(Stop.ME1_MUSH);
			receiveGhostItem(ItemID.REGICIDE_BARREL_EMPTY);
			consume(ItemID.REGICIDE_BARREL_EMPTY, 1);
			receiveGhostItem(ItemID.APPLEBARREL_FULL);
			consume(ItemID.APPLEBARREL_FULL, 1);
			receiveGhostItem(ItemID.MOURNING_APPLEBARREL_MUSH);
			assertMidCheckpoint(Stop.ME1_DISTIL);
			receiveGhostItem(ItemID.REGICIDE_BARREL_EMPTY);
			var toTar = new WorldPoint(2205, 3123, 0);
			client.position = new WorldPoint(2396, 3306, 0);
			var access = midRegionalRoute().elves.best(client.position, toTar, Set.of(), true);
			assertNotNull(access);
			assertEquals(0, access.coins);
			client.position = toTar;
			consume(ItemID.REGICIDE_BARREL_EMPTY, 1);
			receiveGhostItem(ItemID.REGICIDE_BARREL_TAR);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.MOURNING_TELEPORT_CRYSTAL_2, ItemID.MOURNING_SIEVE,
				ItemID.MOURNING_APPLEBARREL_MUSH, ItemID.REGICIDE_BARREL_TAR));
			withdrawCombatStock(ItemID.BRONZE_PICKAXE, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3038, 9806, 0);
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 30);
			for (int coal = 0; coal < 10; coal++) receiveGhostItem(ItemID.COAL);
			visitMidCheckpoint(Stop.ME1_DISTIL);
			assertTrue(packFor(Stop.ME1_DISTIL).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.COAL
				&& entry.getQuantity() == 10));
			consume(ItemID.COAL, 10);
			consume(ItemID.REGICIDE_BARREL_TAR, 1);
			receiveGhostItem(ItemID.REGICIDE_BARREL_NAPHTHA);
			visitMidCheckpoint(Stop.ME1_TOXIN);
			consume(ItemID.MOURNING_APPLEBARREL_MUSH, 1);
			consume(ItemID.REGICIDE_BARREL_NAPHTHA, 1);
			receiveGhostItem(ItemID.MOURNING_APPLEBARREL_NAPHTHA_MUSH);
			consume(ItemID.MOURNING_APPLEBARREL_NAPHTHA_MUSH, 1);
			receiveGhostItem(ItemID.MOURNING_TOXIC_NAPHTHA);
			assertTrue(freeSlots() >= 2);
			assertTrue(packFor(Stop.ME1_TOXIN).leaveFree >= 2);
			consume(ItemID.MOURNING_TOXIC_NAPHTHA, 1);
			receiveGhostItem(ItemID.MOURNING_APPLE_TOXIN);
			receiveGhostItem(ItemID.MOURNING_APPLE_TOXIN);
			visitMidCheckpoint(Stop.ME1_POISON);
			consume(ItemID.MOURNING_APPLE_TOXIN, 1);
			completedFlags.add(VarbitID.MOURNING_FOOD_POISON1);
			updateBag();
			assertMidCheckpoint(Stop.ME1_POISON);
			consume(ItemID.MOURNING_APPLE_TOXIN, 1);
			completedFlags.add(account.isIronman() ? VarbitID.MOURNING_FOOD_POISON3 : VarbitID.MOURNING_FOOD_POISON2);
			updateBag();
			visitMidCheckpoint(Stop.ME1_SECRET);
			when(client.client.getVarpValue(stage)).thenReturn(8);
			consume(ItemID.MOURNING_TELEPORT_CRYSTAL_2, 1);
			receiveGhostItem(ItemID.MOURNING_TELEPORT_CRYSTAL_1);
			client.position = ElfTravel.LLETYA;
			visitMidCheckpoint(Stop.ME1_FINISH);
			claimReviewedRewards(QuestHelperQuest.MOURNINGS_END_PART_I, 2, Map.of(Skill.THIEVING, 40_000, Skill.HITPOINTS, 25_000));
			assertMidCheckpoint(Stop.ME2_START);
		}

		void openTheTempleOfLight()
		{
			var quest = QuestHelperQuest.MOURNINGS_END_PART_II;
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.ME2_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.MOURNING_QUEST_MAIN)).thenReturn(5);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.MOURNING_TELEPORT_CRYSTAL_1));
			withdraw(packFor(Stop.ME2_SAMPLE), ItemID.CHISEL, 1);
			withdrawCombatStock(ItemID.SHARK, 3);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ME2_KEY);
			assertTrue(MourningProgress.DISGUISE.stream().allMatch(this::wearing));
			assertTrue(packFor(Stop.ME2_KEY).leaveFree >= 1);
			receiveGhostItem(ItemID.MOURNING_EXCAVATION_KEY);
			when(client.client.getVarbitValue(VarbitID.MOURNING_QUEST_MAIN)).thenReturn(10);
			assertTrue(packFor(Stop.ME2_SAMPLE).leaveFree >= 2);
			visitMidCheckpoint(Stop.ME2_SAMPLE);
			assertEquals(1, quantity(ItemID.MOURNING_EXCAVATION_KEY));
			receiveGhostItem(ItemID.MOURNING_EDERNS_JOURNAL);
			when(client.client.getVarbitValue(VarbitID.MOURNING_QUEST_MAIN)).thenReturn(15);
			assertMidCheckpoint(Stop.ME2_SAMPLE);
			client.position = new WorldPoint(1909, 4639, 2);
			assertEquals(1, quantity(ItemID.CHISEL));
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_SAMPLE);
			when(client.client.getVarbitValue(VarbitID.MOURNING_QUEST_MAIN)).thenReturn(20);
			assertMidCheckpoint(Stop.ME2_RETURN);
			consume(ItemID.MOURNING_TELEPORT_CRYSTAL_1, 1);
			receiveGhostItem(ItemID.ELF_CRYSTAL_TINY);
			client.position = ElfTravel.LLETYA;
			visitMidCheckpoint(Stop.ME2_RETURN);
			when(client.client.getVarbitValue(VarbitID.MOURNING_QUEST_MAIN)).thenReturn(30);
			visitMidCheckpoint(Stop.ME2_ELUNED);
			consume(ItemID.MOURNING_CRYSTAL_SAMPLE, 1);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_NEW_SAMPLE);
			when(client.client.getVarbitValue(VarbitID.MOURNING_QUEST_MAIN)).thenReturn(40);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.MOURNING_CRYSTAL_NEW_SAMPLE, ItemID.MOURNING_EXCAVATION_KEY, ItemID.SHARK));
			int altarAccess = account.isIronman() ? ItemID.CATALYTIC_TALISMAN : ItemID.DEATH_TALISMAN;
			withdraw(packFor(Stop.ME2_LIGHT1), altarAccess, 1);
			withdrawRopeOrBuy(Stop.ME2_LIGHT1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ME2_LIGHT1);
			assertTrue(MourningProgress.DISGUISE.stream().allMatch(this::wearing));
			assertEquals(1, quantity(ItemID.MOURNING_EXCAVATION_KEY));
			client.position = new WorldPoint(1876, 4620, 1);
			consume(ItemID.ROPE, 1);
			updateBag();
			completedFlags.add(VarbitID.MOURNING_TEMPLE_ROPE);
			client.position = new WorldPoint(1913, 4639, 1);
			assertTrue(freeSlots() >= 5);
			for (int mirror = 0; mirror < 4; mirror++) receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_YELLOW);
			consume(ItemID.MOURNING_MIRROR, 4);
			consume(ItemID.MOURNING_CRYSTAL_YELLOW, 1);
			receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_CYAN);
			completedFlags.add(VarbitID.MOURNING_TEMPLE_PARTS_2);
			assertMidCheckpoint(Stop.ME2_LIGHT2);
			for (int mirror = 0; mirror < 4; mirror++) receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_YELLOW);
			assertEquals(6, quantity(ItemID.MOURNING_MIRROR));
			consume(ItemID.MOURNING_MIRROR, 4);
			consume(ItemID.MOURNING_CRYSTAL_YELLOW, 1);
			consume(ItemID.MOURNING_CRYSTAL_CYAN, 1);
			receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_MIRROR);
			completedFlags.add(VarbitID.MOURNING_TEMPLE_PARTS_3);
			assertMidCheckpoint(Stop.ME2_LIGHT3);
		}

		void openTheDeathAltar()
		{
			assertMidCheckpoint(Stop.ME2_LIGHT3);
			assertEquals(4, quantity(ItemID.MOURNING_MIRROR));
			// The third and fourth chests use the existing mirror layout rather than resetting the dispenser.
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_YELLOW);
			consume(ItemID.MOURNING_MIRROR, 3);
			receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_FRACTURED_CRYSTAL_1);
			completedFlags.add(VarbitID.MOURNING_TEMPLE_PARTS_5);
			assertMidCheckpoint(Stop.ME2_LIGHT4);
			assertTrue(completedFlags.contains(VarbitID.MOURNING_TEMPLE_ROPE));
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_CYAN);
			consume(ItemID.MOURNING_CRYSTAL_YELLOW, 1);
			consume(ItemID.MOURNING_MIRROR, 1);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_BLUE);
			completedFlags.add(VarbitID.MOURNING_TEMPLE_PARTS_4);
			assertMidCheckpoint(Stop.ME2_LIGHT5);
			assertTrue(freeSlots() >= 9);
			for (int mirror = 0; mirror < 8; mirror++) receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_YELLOW);
			assertEquals(10, quantity(ItemID.MOURNING_MIRROR));
			consume(ItemID.MOURNING_MIRROR, 10);
			consume(ItemID.MOURNING_CRYSTAL_YELLOW, 1);
			consume(ItemID.MOURNING_CRYSTAL_BLUE, 1);
			consume(ItemID.MOURNING_FRACTURED_CRYSTAL_1, 1);
			for (int mirror = 0; mirror < 3; mirror++) receiveGhostItem(ItemID.MOURNING_MIRROR);
			receiveGhostItem(ItemID.MOURNING_FRACTURED_CRYSTAL_2);
			completedFlags.add(VarbitID.MOURNING_TEMPLE_PARTS_6);
			assertMidCheckpoint(Stop.ME2_LIGHT6);
			assertTrue(freeSlots() >= 13);
			for (int mirror = 0; mirror < 10; mirror++) receiveGhostItem(ItemID.MOURNING_MIRROR);
			for (int crystal : List.of(ItemID.MOURNING_CRYSTAL_YELLOW, ItemID.MOURNING_CRYSTAL_BLUE,
				ItemID.MOURNING_FRACTURED_CRYSTAL_1)) receiveGhostItem(crystal);
			assertEquals(13, quantity(ItemID.MOURNING_MIRROR));
			consume(ItemID.MOURNING_MIRROR, 13);
			for (int crystal : List.of(ItemID.MOURNING_CRYSTAL_YELLOW, ItemID.MOURNING_CRYSTAL_BLUE,
				ItemID.MOURNING_FRACTURED_CRYSTAL_1, ItemID.MOURNING_FRACTURED_CRYSTAL_2)) consume(crystal, 1);
			updateBag();
			completedFlags.add(VarbitID.MOURNING_LIGHT_DOOR_1_C_FIRST_TIME);
			client.position = Stop.ME2_DEATH.destination;
			assertMidCheckpoint(Stop.ME2_CHARGE);
		}

		void sealTheTempleOfLight()
		{
			assertEquals(1, quantity(account.isIronman() ? ItemID.CATALYTIC_TALISMAN : ItemID.DEATH_TALISMAN));
			visitMidCheckpoint(Stop.ME2_CHARGE);
			assertTrue(midRegionalRoute().atDeathAltar());
			consume(ItemID.MOURNING_CRYSTAL_NEW_SAMPLE, 1);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_NEW_POWERED);
			client.position = Stop.ME2_DEATH.destination;
			visitMidCheckpoint(Stop.ME2_SEAL);
			client.position = new WorldPoint(1909, 4639, 2);
			consume(ItemID.MOURNING_CRYSTAL_NEW_POWERED, 1);
			consume(ItemID.MOURNING_CRYSTAL_CYAN, 1); // Temple puzzle tools do not leave with the player.
			updateBag();
			when(client.client.getVarbitValue(VarbitID.MOURNING_QUEST_MAIN)).thenReturn(50);
			client.position = Stop.ME2_KEY.destination;
			crossArandar(Stop.ME2_FINISH);
			visitMidCheckpoint(Stop.ME2_FINISH);
			receiveGhostItem(ItemID.MOURNING_CRYSTAL_TRINKET);
			claimReviewedRewards(QuestHelperQuest.MOURNINGS_END_PART_II, 2, Map.of(Skill.AGILITY, 60_000));
		}

		void freeElenaFromTheCastle()
		{
			var quest = QuestHelperQuest.SONG_OF_THE_ELVES;
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			for (var prerequisite : List.of(QuestHelperQuest.MOURNINGS_END_PART_II, QuestHelperQuest.MAKING_HISTORY,
				QuestHelperQuest.DRUIDIC_RITUAL))
			{
				assertEquals(2, journal.get(prerequisite.getId()), prerequisite.getName());
			}
			var gateSkills = List.of(Skill.AGILITY, Skill.CONSTRUCTION, Skill.FARMING, Skill.HERBLORE, Skill.HUNTER,
				Skill.MINING, Skill.SMITHING, Skill.WOODCUTTING);
			var gatePlan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			for (Skill skill : gateSkills)
			{
				int observedXp = client.observedXp(skill);
				int deficit = Experience.getXpForLevel(70) - observedXp;
				if (deficit <= 0) continue;
				var gap = gatePlan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint() == Stop.SONG_START
					&& candidate.getSkill() == skill).findFirst();
				if (gap.isPresent())
				{
					assertEquals(70, gap.get().getLevel());
					assertTrue(gap.get().getXpAfterRewards() > 0 && gap.get().getXpAfterRewards() <= deficit);
				}
				else
				{
					assertTrue(gatePlan.requires.containsKey(Stop.SONG_START));
				}
				// The player can return with the required XP from independent activity.
				client.xp.put(skill, observedXp + deficit);
			}
			assertReviewedQuestStart(quest);

			openBankAt(ElfTravel.LLETYA);
			depositExcept(Set.of());
			depositWornEquipment();
			boolean buyBody = bankStock.getOrDefault(ItemID.COINS, 0) >= 3_567;
			withdrawCombatStock(ItemID.COINS, buyBody ? 3_567 : 1_567);
			client.bankOpen = false;
			consume(ItemID.COINS, 12);
			receiveGhostItem(ItemID.REDDYE);
			receiveGhostItem(ItemID.PURPLEDYE);
			visitMidCheckpoint(Stop.SONG_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.SONG_KING);
			assertFalse(MourningProgress.DISGUISE.stream().anyMatch(this::wearing));
			client.position = new WorldPoint(2572, 3296, 1);
			when(client.client.getVarbitValue(stage)).thenReturn(4);
			visitMidCheckpoint(Stop.SONG_PLAN);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			var disguise = packFor(Stop.SONG_DISGUISE);
			for (int item : List.of(ItemID.STEEL_FULL_HELM, ItemID.STEEL_PLATEBODY, ItemID.STEEL_PLATELEGS, ItemID.SILK))
				assertTrue(disguise.entries.stream().anyMatch(entry -> entry.getItemId() == item), "Missing disguise supply " + item);
			if (buyBody)
			{
				client.position = new WorldPoint(2652, 3295, 0); // Zenesha's armour shop.
				consume(ItemID.COINS, 2_000);
				receiveGhostItem(ItemID.STEEL_PLATEBODY);
			}
			else
			{
				assertTrue(disguise.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.STEEL_PLATEBODY
					&& entry.getDetail().contains("smith one")));
				smithArdougneDisguiseBody();
			}
			client.position = new WorldPoint(3075, 3430, 0); // Peksa's helmet shop.
			consume(ItemID.COINS, 550);
			receiveGhostItem(ItemID.STEEL_FULL_HELM);
			client.position = new WorldPoint(3315, 3175, 0); // Louie's platelegs shop.
			consume(ItemID.COINS, 1_000);
			receiveGhostItem(ItemID.STEEL_PLATELEGS);
			client.position = new WorldPoint(3289, 3190, 0); // Al Kharid silk trader.
			consume(ItemID.COINS, 3);
			receiveGhostItem(ItemID.SILK);
			visitMidCheckpoint(Stop.SONG_DISGUISE);
			consume(ItemID.REDDYE, 1);
			consume(ItemID.STEEL_FULL_HELM, 1);
			receiveGhostItem(ItemID.ARDOUGNE_KNIGHT_HELM);
			consume(ItemID.PURPLEDYE, 1);
			consume(ItemID.SILK, 1);
			receiveGhostItem(ItemID.ARDOUGNE_KNIGHT_TABARD);
			when(client.client.getVarbitValue(stage)).thenReturn(16);
			assertMidCheckpoint(Stop.SONG_DISGUISE);
			consume(ItemID.ARDOUGNE_KNIGHT_TABARD, 1);
			consume(ItemID.STEEL_PLATEBODY, 1);
			receiveGhostItem(ItemID.ARDOUGNE_KNIGHT_BODY);
			for (int item : List.of(ItemID.ARDOUGNE_KNIGHT_HELM, ItemID.ARDOUGNE_KNIGHT_BODY, ItemID.STEEL_PLATELEGS))
				equipGhostItem(item);
			assertTrue(client.client.getRealSkillLevel(Skill.DEFENCE) >= 5);
			when(client.client.getVarbitValue(stage)).thenReturn(18);
			visitMidCheckpoint(Stop.SONG_PRISON);
			client.position = new WorldPoint(2571, 9709, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(22);
			visitMidCheckpoint(Stop.SONG_LIQUID);
			receiveGhostItem(ItemID.SOTE_CHEMICAL_3);
			when(client.client.getVarbitValue(stage)).thenReturn(24);
			visitMidCheckpoint(Stop.SONG_RESCUE);
			client.position = new WorldPoint(2571, 9709, 0);
			consume(ItemID.SOTE_CHEMICAL_3, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(26);
			visitMidCheckpoint(Stop.SONG_REPORT);
			when(client.client.getVarbitValue(stage)).thenReturn(28);
			assertMidCheckpoint(Stop.SONG_HIDEOUT);
		}

		private void smithArdougneDisguiseBody()
		{
			openBankAt(EAST_ARDOUGNE_BANK);
			int ownedPickaxe = bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE;
			withdrawCombatStock(ownedPickaxe, 1);
			withdrawCombatStock(ItemID.HAMMER, 1);
			client.bankOpen = false;
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 30);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 48);
			client.position = new WorldPoint(3038, 9806, 0); // Dwarven Mine.
			for (int ore = 0; ore < 5; ore++) receiveGhostItem(ItemID.IRON_ORE);
			for (int ore = 0; ore < 10; ore++) receiveGhostItem(ItemID.COAL);
			client.xp.put(Skill.MINING, client.observedXp(Skill.MINING) + 5 * 35 + 10 * 50);
			client.position = new WorldPoint(3109, 3499, 0); // Edgeville furnace.
			for (int bar = 0; bar < 5; bar++)
			{
				consume(ItemID.IRON_ORE, 1);
				consume(ItemID.COAL, 2);
				receiveGhostItem(ItemID.STEEL_BAR);
			}
			client.position = new WorldPoint(3187, 3425, 0); // Varrock anvil.
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.STEEL_BAR, 5);
			receiveGhostItem(ItemID.STEEL_PLATEBODY);
			client.xp.put(Skill.SMITHING, client.observedXp(Skill.SMITHING) + 275); // Five smelts and one platebody.
		}

		void recruitArdougneSupport()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			var knightGear = List.of(ItemID.ARDOUGNE_KNIGHT_HELM, ItemID.ARDOUGNE_KNIGHT_BODY, ItemID.STEEL_PLATELEGS);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositWornEquipment();
			var westPack = packFor(Stop.SONG_HIDEOUT);
			for (int piece : MourningProgress.DISGUISE)
			{
				withdraw(westPack, piece, 1);
				equipGhostItem(piece);
			}
			if (bankStock.getOrDefault(ItemID.TINDERBOX, 0) > 0)
			{
				withdraw(westPack, ItemID.TINDERBOX, 1);
			}
			else
			{
				assertTrue(westPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TINDERBOX
					&& entry.getDetail().contains("general store")));
				assertTrue(quantity(ItemID.COINS) >= 1);
				client.position = new WorldPoint(2613, 3292, 0); // Aemad's general store.
				consume(ItemID.COINS, 1);
				receiveGhostItem(ItemID.TINDERBOX);
			}
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SONG_HIDEOUT);
			client.position = new WorldPoint(2545, 9746, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(40);
			client.position = Stop.SONG_WEST.destination;
			assertMidCheckpoint(Stop.SONG_WEST);
			assertTrue(MourningProgress.DISGUISE.stream().allMatch(this::wearing));
			int support = 0;
			var western = Map.of(VarbitID.SOTE_WEST_FOOD1, 8, VarbitID.SOTE_WEST_CHURCH, 6,
				VarbitID.SOTE_WEST_FOOD2, 8, VarbitID.SOTE_WEST_NURSE, 6,
				VarbitID.SOTE_WEST_FOOD3, 8, VarbitID.SOTE_WEST_GENERAL_STORE, 4);
			for (int flag : List.of(VarbitID.SOTE_WEST_FOOD1, VarbitID.SOTE_WEST_CHURCH,
				VarbitID.SOTE_WEST_FOOD2, VarbitID.SOTE_WEST_NURSE, VarbitID.SOTE_WEST_FOOD3, VarbitID.SOTE_WEST_GENERAL_STORE))
			{
				assertMidCheckpoint(Stop.SONG_WEST);
				assertEquals(1, quantity(ItemID.TINDERBOX));
				when(client.client.getVarbitValue(flag)).thenReturn(1);
				support += western.get(flag);
			}
			assertEquals(40, support);
			assertMidCheckpoint(Stop.SONG_EAST);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositWornEquipment();
			var eastPack = packFor(Stop.SONG_EAST);
			for (int piece : knightGear)
			{
				withdraw(eastPack, piece, 1);
				equipGhostItem(piece);
			}
			visitMidCheckpoint(Stop.SONG_EAST);
			assertTrue(knightGear.stream().allMatch(this::wearing));
			var market = Map.of(VarbitID.SOTE_EAST_SILVER_STORE, 2, VarbitID.SOTE_EAST_BAKER_STORE, 4,
				VarbitID.SOTE_EAST_BAKER_STORE2, 4, VarbitID.SOTE_EAST_GEM_STORE, 2,
				VarbitID.SOTE_EAST_FUR_STORE, 2, VarbitID.SOTE_EAST_SPICE_STORE, 2,
				VarbitID.SOTE_EAST_SILK_STORE, 2, VarbitID.SOTE_EAST_TOWN_CRIER, 8);
			for (var visit : market.entrySet())
			{
				when(client.client.getVarbitValue(visit.getKey())).thenReturn(1);
				support += visit.getValue();
			}
			var townspeople = Map.of(VarbitID.SOTE_EAST_ARMOUR_STORE, 3, VarbitID.SOTE_EAST_ESTATE_AGENT, 2,
				VarbitID.SOTE_EAST_PET_STORE, 2, VarbitID.SOTE_EAST_GENERAL_STORE, 4);
			for (var visit : townspeople.entrySet())
			{
				when(client.client.getVarbitValue(visit.getKey())).thenReturn(1);
				support += visit.getValue();
			}
			assertEquals(77, support);
			assertMidCheckpoint(Stop.SONG_EAST);
			when(client.client.getVarbitValue(VarbitID.SOTE_EAST_CHURCH)).thenReturn(1);
			support += 6;
			assertTrue(support >= 80);
			when(client.client.getVarbitValue(stage)).thenReturn(42);
			visitMidCheckpoint(Stop.SONG_UPRISING);
		}

		void followTheArdougneUprising()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			int weapon = earlySong ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			int food = earlySong ? ItemID.SWORDFISH : ItemID.SHARK;
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(weapon, 1);
			equipGhostItem(weapon);
			withdrawCombatStock(food, 3);
			client.bankOpen = false;
			assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 40);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);

			visitMidCheckpoint(Stop.SONG_UPRISING);
			client.position = new WorldPoint(2545, 9746, 0);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			client.position = new WorldPoint(2549, 3314, 0);
			assertSongBattlePinned(Stop.SONG_UPRISING);
			consume(food, 1); // The fixture abstracts the West Ardougne encounter.
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(45);
			assertSongBattlePinned(Stop.SONG_BASEMENT);
			client.position = new WorldPoint(2040, 4639, 0);
			assertSongBattlePinned(Stop.SONG_BASEMENT);
			consume(food, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(46);
			when(client.client.isInInstancedRegion()).thenReturn(false);
			client.position = Stop.SONG_UPRISING.destination;
			assertMidCheckpoint(Stop.SONG_KNIGHTS);
			assertNull(midRegionalRoute().interiorStop(List.of(List.of(Stop.SONG_KNIGHTS))));

			client.position = new WorldPoint(2545, 9746, 0); // Re-enter via Elena after leaving the instance.
			when(client.client.isInInstancedRegion()).thenReturn(true);
			client.position = new WorldPoint(2585, 3297, 0);
			assertSongBattlePinned(Stop.SONG_KNIGHTS);
			client.position = new WorldPoint(2585, 3297, 1);
			assertSongBattlePinned(Stop.SONG_KNIGHTS);
			consume(food, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			assertSongBattlePinned(Stop.SONG_CONFRONT);
			when(client.client.getVarbitValue(stage)).thenReturn(56);
			when(client.client.isInInstancedRegion()).thenReturn(false);
			client.position = ElfTravel.LLETYA; // The cutscene moves the player to Lletya.
			visitMidCheckpoint(Stop.SONG_LLETYA);
			when(client.client.getVarbitValue(stage)).thenReturn(58);
			client.position = new WorldPoint(2346, 3166, 1);
			assertMidCheckpoint(Stop.SONG_LLETYA);
			when(client.client.getVarbitValue(stage)).thenReturn(60);
			client.position = new WorldPoint(2336, 3155, 0);
			assertMidCheckpoint(Stop.SONG_LLETYA);
			when(client.client.getVarbitValue(stage)).thenReturn(64);
			visitMidCheckpoint(Stop.SONG_LLETYA);
			when(client.client.getVarbitValue(stage)).thenReturn(66);
			assertMidCheckpoint(Stop.SONG_FALLS);
		}

		private void assertSongBattlePinned(Stop expected)
		{
			assertMidCheckpoint(expected);
			var route = midRegionalRoute();
			assertEquals(expected, route.interiorStop(List.of(List.of(expected))));
		}

		void claimTheTowerRewardForTheOfferings()
		{
			var quest = QuestHelperQuest.THE_FORSAKEN_TOWER;
			assertReviewedQuestStart(quest);
			var outward = KourendRoute.ferry(client.position, Stop.TOWER_START.destination);
			assertNotNull(outward);
			assertEquals(0, outward.coins);
			client.position = outward.departure;
			client.position = outward.arrival;
			assertTrue(KourendRoute.inKourend(client.position));
			assertHouseCheckpoint(Stop.TOWER_START);
			client.position = Stop.TOWER_START.destination;
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST)).thenReturn(2);
			assertHouseCheckpoint(Stop.TOWER_UNDOR);
			client.position = Stop.TOWER_UNDOR.destination;
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST)).thenReturn(3);
			assertHouseCheckpoint(Stop.TOWER_PUZZLES);
			client.position = new WorldPoint(1382, 3817, 0);
			assertTrue(freeSlots() >= 7);
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST_FOUNDHAMMER)).thenReturn(1);
			client.position = new WorldPoint(1387, 10228, 0);
			receiveGhostItem(ItemID.LOVAQUEST_CRANK);
			client.position = new WorldPoint(1382, 10219, 0);
			assertEquals(1, quantity(ItemID.LOVAQUEST_CRANK));
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST_ELECTRICITY)).thenReturn(2);
			client.position = new WorldPoint(1382, 10225, 0);
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST_ELECTRICITY)).thenReturn(4);

			client.position = new WorldPoint(1382, 3825, 0);
			receiveGhostItem(ItemID.LOVAQUEST_JUG_SMALL);
			receiveGhostItem(ItemID.LOVAQUEST_JUG_LARGE);
			if (quantity(ItemID.TINDERBOX) == 0) receiveGhostItem(ItemID.TINDERBOX);
			int smallJug = 5;
			int largeJug = smallJug;
			smallJug = 5;
			int firstTopUp = Math.min(smallJug, 8 - largeJug);
			smallJug -= firstTopUp; // Empty the large jug before transferring the remaining two gallons.
			largeJug = smallJug + 5;
			smallJug = 5;
			smallJug -= Math.min(smallJug, 8 - largeJug);
			assertEquals(4, smallJug);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST_FURNACE)).thenReturn(4);

			client.position = new WorldPoint(1382, 3825, 1);
			receiveGhostItem(ItemID.LOVAQUEST_FLUID_NOTE);
			var correctFluid = account.isIronman() ? ItemID.LOVAQUEST_CLEANSING_FLUID_3 : ItemID.LOVAQUEST_CLEANSING_FLUID_5;
			receiveGhostItem(correctFluid); // The character's note identifies this bottle.
			consume(correctFluid, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST_REFINERY)).thenReturn(4);

			client.position = new WorldPoint(1382, 3827, 2);
			var pylons = List.of(new ArrayDeque<>(List.of(1, 2, 3, 4)), new ArrayDeque<Integer>(), new ArrayDeque<Integer>());
			for (String move : List.of("02", "01", "21", "02", "10", "12", "02", "01",
				"21", "20", "10", "21", "02", "01", "21"))
			{
				var from = pylons.get(move.charAt(0) - '0');
				var to = pylons.get(move.charAt(1) - '0');
				int disk = from.removeFirst();
				assertTrue(to.isEmpty() || disk < to.getFirst());
				to.addFirst(disk);
			}
			assertEquals(List.of(1, 2, 3, 4), List.copyOf(pylons.get(1)));
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST_ALTAR)).thenReturn(2);
			client.position = new WorldPoint(1382, 3821, 0);
			receiveGhostItem(ItemID.LOVAQUEST_HAMMER);
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST)).thenReturn(9);
			assertHouseCheckpoint(Stop.TOWER_HAMMER);
			client.position = Stop.TOWER_HAMMER.destination;
			consume(ItemID.LOVAQUEST_HAMMER, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.LOVAQUEST)).thenReturn(10);
			assertHouseCheckpoint(Stop.TOWER_REPORT);
			client.position = Stop.TOWER_REPORT.destination;
			int coinsBefore = quantity(ItemID.COINS);
			inventory.merge(ItemID.COINS, 6_000, Integer::sum);
			updateBag();
			claimReviewedRewards(quest, 1, Map.of(Skill.MINING, 500, Skill.SMITHING, 500));
			assertEquals(coinsBefore + 6_000, quantity(ItemID.COINS));
			assertTrue(new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, snapshots()).towerComplete);
			var returnTrip = KourendRoute.ferry(client.position, Stop.SONG_FALLS.destination);
			assertNotNull(returnTrip);
			assertEquals(0, returnTrip.coins);
			client.position = returnTrip.departure;
			client.position = returnTrip.arrival;
			assertMidCheckpoint(Stop.SONG_FALLS);
		}

		private void assertHouseCheckpoint(Stop expected)
		{
			var houseRoute = new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, snapshots());
			var plan = houseRoute.extend(List.of(), Set.of());
			assertEquals(expected, plan.chains.stream().flatMap(List::stream)
				.filter(stop -> stop.quest == expected.quest).findFirst().orElse(null));
		}

		void solveBaxtoriansPillars()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			assertEquals(2, journal.get(QuestHelperQuest.WATERFALL_QUEST.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.THE_HAND_IN_THE_SAND.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.LEGENDS_QUEST.getId()));
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.COINS));
			if (earlySong) withdrawCombatStock(ItemID.COINS, 6_000);
			assertTrue(quantity(ItemID.COINS) >= 6_000);
			withdrawRopeOrBuy(Stop.SONG_FALLS);
			client.bankOpen = false;
			client.position = new WorldPoint(2972, 3312, 0); // Wayne's Chains, Falador.
			consume(ItemID.COINS, 4_800);
			receiveGhostItem(ItemID.ADAMANT_CHAINBODY);
			client.position = new WorldPoint(3203, 3399, 0); // Varrock sword shop.
			consume(ItemID.COINS, 240);
			receiveGhostItem(ItemID.BLACK_DAGGER);
			client.position = new WorldPoint(2732, 3377, 1); // Legends' Guild shop.
			consume(ItemID.COINS, 300);
			receiveGhostItem(ItemID.MITHRIL_SEED);
			client.position = new WorldPoint(2741, 3374, 0);
			consume(ItemID.MITHRIL_SEED, 1);
			int flower = account.isIronman() ? ItemID.FLOWERS_WATERFALL_QUEST_PURPLE : ItemID.FLOWERS_WATERFALL_QUEST_RED;
			receiveGhostItem(flower);
			client.position = new WorldPoint(2568, 3337, 0); // Pick a cabbage near Edmond.
			receiveGhostItem(ItemID.CABBAGE);
			assertTrue(client.client.getBoostedSkillLevel(Skill.MAGIC) >= 66);
			assertEquals(0, activeSpellbook);
			client.position = new WorldPoint(2597, 3087, 1); // Wizard Akutha in Yanille.
			consume(ItemID.COINS, 180 + 240 + 4);
			receiveGhostItem(ItemID.NATURERUNE);
			receiveGhostItem(ItemID.LAWRUNE);
			receiveGhostItem(ItemID.AIRRUNE);
			client.position = new WorldPoint(2934, 3515, 0); // Telekinetic Grab from outside the Chaos Temple.
			consume(ItemID.LAWRUNE, 1);
			consume(ItemID.AIRRUNE, 1);
			receiveGhostItem(ItemID.WINE_OF_ZAMORAK);
			client.xp.put(Skill.MAGIC, client.observedXp(Skill.MAGIC) + 43);

			var offerings = List.of(ItemID.NATURERUNE, flower, ItemID.BLACK_DAGGER, ItemID.WINE_OF_ZAMORAK,
				ItemID.ADAMANT_CHAINBODY, ItemID.CABBAGE);
			var packed = packFor(Stop.SONG_FALLS);
			for (int item : offerings)
				assertTrue(packed.entries.stream().anyMatch(entry -> entry.getItemId() == item && entry.getQuantity() == 1));
			visitMidCheckpoint(Stop.SONG_FALLS);
			assertEquals(1, quantity(ItemID.ROPE));
			client.position = new WorldPoint(2512, 3463, 0); // Raft, then use the rope on the rock and tree.
			client.position = new WorldPoint(2589, 9888, 0);
			receiveGhostItem(ItemID.BAXTORIAN_KEY_WATERFALL_QUEST);
			assertEquals(1, quantity(ItemID.BAXTORIAN_KEY_WATERFALL_QUEST));
			client.position = Stop.SONG_PILLARS.destination;
			when(client.client.getVarbitValue(stage)).thenReturn(68);
			receiveGhostItem(ItemID.SOTE_BAXTORIAN_BOOK);
			var placements = account.isIronman() ? List.of(5, 4, 1, 3, 0, 2) : List.of(0, 4, 5, 2, 3, 1);
			for (int offering : placements)
			{
				assertMidCheckpoint(Stop.SONG_PILLARS);
				assertFalse(packFor(Stop.SONG_PILLARS).entries.stream()
					.anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
				consume(offerings.get(offering), 1);
				updateBag();
			}
			for (int item : offerings) assertEquals(0, quantity(item));
			when(client.client.getVarbitValue(stage)).thenReturn(70);
			visitMidCheckpoint(Stop.SONG_BAX);
			when(client.client.getVarbitValue(stage)).thenReturn(72);
			assertMidCheckpoint(Stop.SONG_PLANT);
		}

		void plantCadantineAndFindAmlodd()
		{
			int weapon = earlySong ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			assertEquals(2, journal.get(HORROR_FROM_THE_DEEP.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.FARMING) >= 70);
			openBankAt(EAST_ARDOUGNE_BANK);
			assertTrue(packFor(Stop.SONG_PLANT).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.CADANTINE_SEED
				&& entry.getAction() == (account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
				&& entry.getDetail().contains("Lighthouse")));
			depositExcept(Set.of());
			withdraw(packFor(Stop.SONG_PLANT), ItemID.DIBBER, 1);
			assertTrue(wearing(weapon));
			assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 40);
			int food = prepareCombatFood(1);
			client.bankOpen = false;
			client.position = Stop.HFD_ENTER.destination;
			client.position = Stop.HFD_AIR.destination;
			client.position = Stop.HFD_DAGANNOTH.destination;
			consume(food, 1);
			// An ordinary post-quest dagannoth dropped a seed in this replay. The drop is probabilistic.
			receiveGhostItem(ItemID.CADANTINE_SEED);
			assertFalse(packFor(Stop.SONG_PLANT).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.CADANTINE_SEED
				&& (entry.getAction() == TripSupplies.Action.OBTAIN || entry.getAction() == TripSupplies.Action.BUY)));

			assertMidCheckpoint(Stop.SONG_PLANT);
			client.position = new WorldPoint(2354, 3170, 0); // Return through the elven lands to speak to Arianwyn.
			when(client.client.getVarbitValue(stage)).thenReturn(74);
			client.position = new WorldPoint(2324, 3152, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(76);
			visitMidCheckpoint(Stop.SONG_PLANT);
			consume(ItemID.CADANTINE_SEED, 1);
			updateBag();
			assertEquals(1, quantity(ItemID.DIBBER));
			when(client.client.getVarbitValue(stage)).thenReturn(78);

			visitMidCheckpoint(Stop.SONG_AMLODD);
			receiveGhostItem(ItemID.SOTE_CRYSTAL_SEED);
			when(client.client.getVarbitValue(VarbitID.SOTE_AMLODD)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(80);
			client.position = new WorldPoint(2322, 3160, 0);
			assertEquals(1, quantity(ItemID.SOTE_CRYSTAL_SEED));
			when(client.client.getVarbitValue(VarbitID.SOTE_AMLODD)).thenReturn(2);
			assertNull(midRegionalRoute().interiorStop(List.of(List.of(Stop.SONG_AMLODD))));
			client.position = new WorldPoint(3050, 4483, 0); // Rub the enchanted seed to reach the cliff.
			assertMidCheckpoint(Stop.SONG_AMLODD);
			assertEquals(Stop.SONG_AMLODD, midRegionalRoute().interiorStop(List.of(List.of(Stop.SONG_AMLODD))));
			client.position = SongProgress.AMLODD_FIGURE;
			client.position = Stop.SONG_AMLODD.destination; // The Mysterious Figure returns the player to Lletya.
			when(client.client.getVarbitValue(stage)).thenReturn(82);
			assertMidCheckpoint(Stop.SONG_TRAHAEARN);
		}

		void repairTrahaearnsExoskeleton()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			var tools = packFor(Stop.SONG_TRAHAEARN);
			if (earlySong)
			{
				withdraw(tools, ItemID.RUNITE_BAR, 1);
			}
			else
			{
				collectTrahaearnsRuniteBarFromLithkren(tools);
			}
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.RUNITE_BAR));
			tools = packFor(Stop.SONG_TRAHAEARN);
			int tool = tools.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& ItemCollections.PICKAXES.getItems().contains(entry.getItemId()))
				.mapToInt(TripSupplies.Entry::getItemId).findFirst().orElseThrow();
			withdraw(tools, tool, 1);
			withdraw(tools, ItemID.HAMMER, 1);
			client.bankOpen = false;
			client.position = Stop.SONG_AMLODD.destination;
			when(client.client.getVarbitValue(VarbitID.SOTE_TRAH)).thenReturn(1); // Ask Baxtorian about Trahaearn.
			visitMidCheckpoint(Stop.SONG_TRAHAEARN);
			client.position = new WorldPoint(2341, 9616, 0);
			assertEquals(client.position, midRegionalRoute().song.trahaearnApproach(client.position));
			assertEquals(Stop.SONG_TRAHAEARN, midRegionalRoute().interiorStop(List.of(List.of(Stop.SONG_TRAHAEARN))));
			assertEquals(1, quantity(tool));
			when(client.client.getVarbitValue(VarbitID.SOTE_TRAH)).thenReturn(3);
			assertFalse(packFor(Stop.SONG_TRAHAEARN).entries.stream().anyMatch(entry -> ItemCollections.PICKAXES.getItems().contains(entry.getItemId())));
			client.position = new WorldPoint(2334, 9574, 0);
			assertEquals(client.position, midRegionalRoute().song.trahaearnApproach(client.position));
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.RUNITE_BAR, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.SOTE_TRAH)).thenReturn(5);
			assertTrue(packFor(Stop.SONG_TRAHAEARN).entries.isEmpty());
			when(client.client.getVarbitValue(stage)).thenReturn(84);
			assertMidCheckpoint(Stop.SONG_ELDER_HERB);
		}

		private void collectTrahaearnsRuniteBarFromLithkren(TripSupplies.Pack tools)
		{
			assertEquals(2, journal.get(DRAGON_SLAYER_II.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.BONE_VOYAGE.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= 61);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			assertTrue(tools.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.RUNITE_BAR
				&& entry.getQuantity() == 1
				&& entry.getAction() == (account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)));

			withdrawCombatStock(ItemID.ANTIDRAGONBREATHSHIELD, 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			int bolts = ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE;
			withdrawCombatStock(bolts, 80);
			withdrawCombatStock(ItemID._4DOSE4ANTIDRAGON, 1);
			equipGhostItem(ItemID.ANTIDRAGONBREATHSHIELD);
			equipGhostItem(ItemID.XBOWS_CROSSBOW_RUNITE);
			int food = prepareCombatFood(16);
			client.bankOpen = false;
			assertTrue(freeSlots() >= 1);
			assertTrue(wearing(ItemID.ANTIDRAGONBREATHSHIELD));
			assertTrue(wearing(ItemID.XBOWS_CROSSBOW_RUNITE));
			client.position = ROWBOAT;
			client.position = LITHKREN_LANDING;
			client.position = LITHKREN_VAULT;
			// The observed fight uses one antifire dose and a batch of bolts, then drops the bar.
			consume(ItemID._4DOSE4ANTIDRAGON, 1);
			receiveGhostItem(ItemID._3DOSE4ANTIDRAGON);
			consume(bolts, account.isIronman() ? 75 : 68);
			consume(food, account.isIronman() ? 14 : 12);
			receiveGhostItem(ItemID.RUNITE_BAR);
			var exit = CheckpointPlanner.travelLeg(LITHKREN_LANDING, DIGSITE, observedTravel());
			assertNotNull(exit);
			assertEquals(ROWBOAT, exit.arrival);
			client.position = ROWBOAT;

		}

		private int prepareCombatFood(int meals)
		{
			if (earlySong && bankStock.getOrDefault(ItemID.SWORDFISH, 0) >= meals)
			{
				withdrawCombatStock(ItemID.SWORDFISH, meals);
				return ItemID.SWORDFISH;
			}
			if (bankStock.getOrDefault(ItemID.SHARK, 0) >= meals)
			{
				withdrawCombatStock(ItemID.SHARK, meals);
				return ItemID.SHARK;
			}
			int attack = client.client.getRealSkillLevel(Skill.ATTACK);
			int strength = client.client.getRealSkillLevel(Skill.STRENGTH);
			assertTrue(attack + strength >= 130 || attack == 99 || strength == 99);
			int stored = Math.min(meals, bankStock.getOrDefault(ItemID.POTATO_CHEESE, 0));
			if (stored > 0) withdrawCombatStock(ItemID.POTATO_CHEESE, stored);
			int toBuy = meals - stored;
			if (toBuy == 0) return ItemID.POTATO_CHEESE;
			withdrawCombatStock(ItemID.COINS, 9 * toBuy);
			client.bankOpen = false;
			client.position = Stop.WGS_HARRALLAK.destination;
			for (int count = 0; count < toBuy; count++)
			{
				consume(ItemID.COINS, 9);
				receiveGhostItem(ItemID.POTATO_CHEESE);
			}
			return ItemID.POTATO_CHEESE;
		}

		void prepareTheInversionPotion()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			withdraw(packFor(Stop.SONG_POTION), ItemID.PESTLE_AND_MORTAR, 1);
			withdrawCombatStock(ItemID.COINS, 2);
			client.bankOpen = false;
			client.position = new WorldPoint(2613, 3292, 0);
			consume(ItemID.COINS, 2); // Aemad's vial of water.
			receiveGhostItem(ItemID.VIAL_WATER);
			visitMidCheckpoint(Stop.SONG_ELDER_HERB);
			receiveGhostItem(ItemID.ELDER_CADANTINE);
			when(client.client.getVarbitValue(stage)).thenReturn(86);
			visitMidCheckpoint(Stop.SONG_POTION);
			receiveGhostItem(ItemID.SOTE_CRYSTAL_SEED_OLD);
			assertEquals(1, quantity(ItemID.PESTLE_AND_MORTAR));
			consume(ItemID.SOTE_CRYSTAL_SEED_OLD, 1);
			receiveGhostItem(ItemID.SOTE_CRYSTAL_DUST);
			consume(ItemID.ELDER_CADANTINE, 1);
			consume(ItemID.VIAL_WATER, 1);
			receiveGhostItem(ItemID.ELDER_CADANTINE_VIAL);
			assertFalse(packFor(Stop.SONG_POTION).entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN));
			consume(ItemID.SOTE_CRYSTAL_DUST, 1);
			consume(ItemID.ELDER_CADANTINE_VIAL, 1);
			receiveGhostItem(ItemID.INVERSION_POTION);
			assertMidCheckpoint(Stop.SONG_POTION);
			consume(ItemID.INVERSION_POTION, 1); // Hand the finished potion to Arianwyn.
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(88);
			assertMidCheckpoint(Stop.SONG_LIBRARY);
		}

		void enterTheGrandLibrary()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			visitMidCheckpoint(Stop.SONG_LIBRARY);
			assertTrue(freeSlots() >= 8);
			when(client.client.getVarbitValue(stage)).thenReturn(90);
			assertMidCheckpoint(Stop.SONG_LIBRARY);
			client.position = new WorldPoint(2623, 6088, 1); // Amlodd admits the player to the library entrance.
			when(client.client.isInInstancedRegion()).thenReturn(true);
			when(client.client.getVarbitValue(stage)).thenReturn(92);
			assertEquals(Stop.SONG_FORGOTTEN, midRegionalRoute().interiorStop(List.of(List.of(Stop.SONG_FORGOTTEN))));
			visitMidCheckpoint(Stop.SONG_FORGOTTEN); // The first seal is already unlocked.
			when(client.client.getVarbitValue(stage)).thenReturn(94); // The memory ends.
			assertMidCheckpoint(Stop.SONG_ITHELL);
			assertEquals(Stop.SONG_ITHELL.destination, midRegionalRoute().song.libraryApproach(client.position, Stop.SONG_ITHELL.destination));

			client.position = Stop.SONG_LIBRARY.destination; // A relog returns the character to Lletya.
			when(client.client.isInInstancedRegion()).thenReturn(false);
			assertMidCheckpoint(Stop.SONG_ITHELL);
			assertEquals(client.position, midRegionalRoute().song.libraryApproach(client.position, Stop.SONG_ITHELL.destination));
			when(client.client.isInInstancedRegion()).thenReturn(true);
			client.position = new WorldPoint(2623, 6088, 1);
			assertEquals(Stop.SONG_ITHELL, midRegionalRoute().interiorStop(List.of(List.of(Stop.SONG_ITHELL))));
		}

		void openTheIthellAndCadarnSeals()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			assertMidCheckpoint(Stop.SONG_ITHELL);
			// The Ithell mirrors are already mounted. Follow their actual beam from the room entrance.
			var ithell = List.of(new WorldPoint(2651, 6102, 1), new WorldPoint(2651, 6098, 1),
				new WorldPoint(2655, 6098, 1), new WorldPoint(2655, 6106, 1), new WorldPoint(2659, 6106, 1),
				new WorldPoint(2659, 6110, 1), new WorldPoint(2663, 6110, 1), new WorldPoint(2663, 6098, 1),
				new WorldPoint(2659, 6098, 1), new WorldPoint(2659, 6094, 1), new WorldPoint(2667, 6094, 1),
				new WorldPoint(2667, 6098, 1), new WorldPoint(2671, 6098, 1), new WorldPoint(2671, 6102, 1),
				new WorldPoint(2675, 6102, 1), Stop.SONG_ITHELL.destination);
			for (int index = 1; index < ithell.size(); index++)
			{
				var previous = ithell.get(index - 1);
				var next = ithell.get(index);
				assertTrue(previous.getX() == next.getX() ^ previous.getY() == next.getY());
				client.position = next;
			}
			assertEquals(Stop.SONG_ITHELL.destination, client.position);
			when(client.client.getVarbitValue(stage)).thenReturn(95);
			assertMidCheckpoint(Stop.SONG_ITHELL);
			when(client.client.getVarbitValue(stage)).thenReturn(96); // Touch the seal and hear the memory.

			client.position = new WorldPoint(2623, 6118, 1);
			assertMidCheckpoint(Stop.SONG_CADARN);
			for (int count = 0; count < 7; count++) receiveGhostItem(ItemID.SOTE_MIRROR);
			receiveGhostItem(ItemID.SOTE_CRYSTAL_RED);
			// The colour and the exposed next edge are independent observations from the beam.
			var cadarn = List.of(
				new Beam(new WorldPoint(2609, 6158, 1), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_D_5_TO_1_E_5, 4),
				new Beam(new WorldPoint(2623, 6158, 1), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_E_5_TO_1_E_5, 4),
				new Beam(new WorldPoint(2623, 6158, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_E_4_TO_0_E_5, 4),
				new Beam(new WorldPoint(2623, 6130, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_D_3_TO_0_E_3, 3),
				new Beam(new WorldPoint(2609, 6130, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_D_2_TO_0_D_3, 3),
				new Beam(new WorldPoint(2609, 6116, 0), 0, -1, 0, ItemID.SOTE_CRYSTAL_RED, VarbitID.SOTE_LIGHT_0_D_1_TO_0_D_2, 4),
				new Beam(new WorldPoint(2609, 6102, 0), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_D_1_TO_0_E_1, 4),
				new Beam(new WorldPoint(2623, 6102, 0), 0, -1, 0, ItemID.SOTE_MIRROR, 0, 4));
			followLibraryBeam(Stop.SONG_CADARN, cadarn, Stop.SONG_CADARN.destination, new WorldPoint(2626, 6153, 0));
			assertEquals(0, quantity(ItemID.SOTE_MIRROR));
			assertEquals(0, quantity(ItemID.SOTE_CRYSTAL_RED));
			when(client.client.getVarbitValue(stage)).thenReturn(97);
			visitMidCheckpoint(Stop.SONG_CADARN);
			when(client.client.getVarbitValue(stage)).thenReturn(98);
			assertMidCheckpoint(Stop.SONG_CRWYS);
		}

		void openTheCrwysSeal()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			client.position = new WorldPoint(2623, 6118, 1);
			assertMidCheckpoint(Stop.SONG_CRWYS);
			assertEquals(4, client.client.getVarbitValue(VarbitID.SOTE_LIGHT_1_D_5_TO_1_E_5));
			// Pull the dispenser lever before collecting the next puzzle's set.
			resetLibraryLights();
			for (int count = 0; count < 10; count++) receiveGhostItem(ItemID.SOTE_MIRROR);
			for (int crystal : List.of(ItemID.SOTE_CRYSTAL_RED, ItemID.SOTE_CRYSTAL_FRACTURED, ItemID.SOTE_CRYSTAL_GREEN, ItemID.SOTE_CRYSTAL_CYAN))
				receiveGhostItem(crystal);

			var crwys = List.of(
				new Beam(new WorldPoint(2609, 6144, 1), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_C_4_TO_1_D_4, 4),
				new Beam(new WorldPoint(2595, 6144, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_C_4_TO_1_C_5, 4),
				new Beam(new WorldPoint(2595, 6158, 1), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_C_5_TO_1_B_5, 4),
				new Beam(new WorldPoint(2581, 6158, 1), -1, 0, 0, ItemID.SOTE_CRYSTAL_FRACTURED,
					VarbitID.SOTE_LIGHT_1_B_5_TO_1_A_5, 4, VarbitID.SOTE_LIGHT_1_B_5_TO_1_B_6),
				new Beam(new WorldPoint(2567, 6158, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_A_5_TO_1_A_6, 4),
				new Beam(new WorldPoint(2567, 6172, 1), 0, 1, 0, ItemID.SOTE_CRYSTAL_GREEN, VarbitID.SOTE_LIGHT_1_A_6_TO_1_A_8, 1),
				new Beam(new WorldPoint(2567, 6200, 1), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_A_8_TO_1_A_8, 1),
				new Beam(new WorldPoint(2567, 6200, 0), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_A_8_TO_0_B_8, 1),
				new Beam(new WorldPoint(2581, 6200, 0), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_B_8_TO_1_B_8, 1),
				new Beam(new WorldPoint(2581, 6200, 1), 0, 0, 1, ItemID.SOTE_CRYSTAL_CYAN, VarbitID.SOTE_PILLAR_1_B_8_TO_2_B_8, 2),
				new Beam(new WorldPoint(2581, 6200, 2), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_B_7_TO_2_B_8, 2),
				new Beam(new WorldPoint(2581, 6186, 2), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_1_B_7_TO_2_B_7, 2),
				new Beam(new WorldPoint(2581, 6186, 1), 0, -1, 0, ItemID.SOTE_MIRROR, 0, 2));
			followLibraryBeam(Stop.SONG_CRWYS, crwys, new WorldPoint(2581, 6172, 1), new WorldPoint(2581, 6203, 0));
			assertEquals(4, client.client.getVarbitValue(VarbitID.SOTE_LIGHT_1_B_5_TO_1_B_6));
			assertEquals(0, quantity(ItemID.SOTE_MIRROR));
			assertEquals(1, quantity(ItemID.SOTE_CRYSTAL_RED)); // This layout does not use the spare red crystal.
			when(client.client.getVarbitValue(stage)).thenReturn(99);
			visitMidCheckpoint(Stop.SONG_CRWYS);
			when(client.client.getVarbitValue(stage)).thenReturn(100);
			assertMidCheckpoint(Stop.SONG_AMLODD_SEAL);
		}

		void openTheAmloddSeal()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			client.position = new WorldPoint(2623, 6118, 1);
			assertMidCheckpoint(Stop.SONG_AMLODD_SEAL);
			assertEquals(4, client.client.getVarbitValue(VarbitID.SOTE_LIGHT_1_B_5_TO_1_A_5));
			resetLibraryLights();
			if (quantity(ItemID.SOTE_CRYSTAL_RED) > 0) consume(ItemID.SOTE_CRYSTAL_RED, 1);
			for (int count = 0; count < 16; count++) receiveGhostItem(ItemID.SOTE_MIRROR);
			for (int crystal : List.of(ItemID.SOTE_CRYSTAL_FRACTURED, ItemID.SOTE_CRYSTAL_RED, ItemID.SOTE_CRYSTAL_GREEN, ItemID.SOTE_CRYSTAL_YELLOW))
				receiveGhostItem(crystal);

			var westernBeam = List.of(
				new Beam(new WorldPoint(2609, 6144, 1), -1, 0, 0, ItemID.SOTE_CRYSTAL_FRACTURED,
					VarbitID.SOTE_LIGHT_1_C_4_TO_1_D_4, 4, VarbitID.SOTE_LIGHT_1_D_4_TO_1_D_5),
				new Beam(new WorldPoint(2595, 6144, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_C_4_TO_1_C_5, 4),
				new Beam(new WorldPoint(2595, 6158, 1), 0, 1, 0, ItemID.SOTE_CRYSTAL_RED, VarbitID.SOTE_LIGHT_1_C_5_TO_1_C_6, 5),
				new Beam(new WorldPoint(2595, 6172, 1), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_C_6_TO_1_D_6, 5),
				new Beam(new WorldPoint(2609, 6172, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_D_6_TO_1_D_7, 5),
				new Beam(new WorldPoint(2609, 6186, 1), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_D_7_TO_1_C_7, 5),
				new Beam(new WorldPoint(2595, 6186, 1), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_C_7_TO_1_C_7, 5),
				new Beam(new WorldPoint(2595, 6186, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_C_6_TO_0_C_7, 5));
			var northStairs = new WorldPoint(2581, 6203, 0);
			var redTurn = new WorldPoint(2595, 6172, 0);
			followLibraryBeam(Stop.SONG_AMLODD_SEAL, westernBeam, redTurn, northStairs);
			assertEquals(10, quantity(ItemID.SOTE_MIRROR));
			assertEquals(4, client.client.getVarbitValue(VarbitID.SOTE_LIGHT_1_D_4_TO_1_D_5));

			// Return to the split. The north branch takes the other beam down through the central stairs.
			client.position = new WorldPoint(northStairs.getX(), northStairs.getY(), 1);
			var northernBeam = List.of(
				new Beam(new WorldPoint(2609, 6158, 1), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_D_5_TO_1_E_5, 4),
				new Beam(new WorldPoint(2623, 6158, 1), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_E_5_TO_1_E_5, 4),
				new Beam(new WorldPoint(2623, 6158, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_E_4_TO_0_E_5, 4),
				new Beam(new WorldPoint(2623, 6130, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_D_3_TO_0_E_3, 3),
				new Beam(new WorldPoint(2609, 6130, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_D_2_TO_0_D_3, 3),
				new Beam(new WorldPoint(2609, 6116, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_C_2_TO_0_D_2, 3),
				new Beam(new WorldPoint(2595, 6116, 0), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_C_2_TO_0_C_3, 3),
				new Beam(new WorldPoint(2595, 6130, 0), 0, 1, 0, ItemID.SOTE_CRYSTAL_GREEN, VarbitID.SOTE_LIGHT_0_C_3_TO_0_C_4, 2),
				new Beam(new WorldPoint(2595, 6144, 0), 0, 1, 0, ItemID.SOTE_CRYSTAL_YELLOW, VarbitID.SOTE_LIGHT_0_C_4_TO_0_C_5, 7),
				new Beam(new WorldPoint(2595, 6158, 0), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_C_5_TO_0_D_5, 7));
			var receiver = new WorldPoint(2609, 6158, 0);
			followLibraryBeam(Stop.SONG_AMLODD_SEAL, northernBeam, receiver, new WorldPoint(2626, 6153, 0));
			assertEquals(2, quantity(ItemID.SOTE_MIRROR));
			followLibraryBeam(Stop.SONG_AMLODD_SEAL, List.of(
				new Beam(redTurn, 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_C_6_TO_0_D_6, 5),
				new Beam(new WorldPoint(2609, 6172, 0), 0, -1, 0, ItemID.SOTE_MIRROR, 0, 5)), receiver, northStairs);
			assertEquals(0, quantity(ItemID.SOTE_MIRROR));
			assertEquals(5, client.client.getVarbitValue(VarbitID.SOTE_LIGHT_0_C_6_TO_0_D_6));
			assertEquals(7, client.client.getVarbitValue(VarbitID.SOTE_LIGHT_0_C_5_TO_0_D_5));
			when(client.client.getVarbitValue(stage)).thenReturn(101);
			visitMidCheckpoint(Stop.SONG_AMLODD_SEAL);
			when(client.client.getVarbitValue(stage)).thenReturn(102);
			assertMidCheckpoint(Stop.SONG_MEILYR);
		}

		void openTheMeilyrSeal()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			client.position = new WorldPoint(2623, 6118, 1);
			assertMidCheckpoint(Stop.SONG_MEILYR);
			resetLibraryLights();
			for (int count = 0; count < 18; count++) receiveGhostItem(ItemID.SOTE_MIRROR);
			var crystals = List.of(ItemID.SOTE_CRYSTAL_RED, ItemID.SOTE_CRYSTAL_FRACTURED, ItemID.SOTE_CRYSTAL_GREEN,
				ItemID.SOTE_CRYSTAL_CYAN, ItemID.SOTE_CRYSTAL_YELLOW);
			for (int item : crystals) receiveGhostItem(item);

			var westOfGap = new WorldPoint(2581, 6130, 0);
			routeTheLibraryBeamAcrossTheWestGap(Stop.SONG_MEILYR);
			assertEquals(10, quantity(ItemID.SOTE_MIRROR));
			client.position = new WorldPoint(2626, 6153, 1);
			client.position = new WorldPoint(2584, 6137, 0); // Reach the far side via the middle floor and south-west stairs.
			followLibraryBeam(Stop.SONG_MEILYR, List.of(
				new Beam(westOfGap, 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_B_4_TO_0_B_3, 3),
				new Beam(new WorldPoint(2581, 6144, 0), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_B_4_TO_1_B_4, 3),
				new Beam(new WorldPoint(2581, 6144, 1), 0, 0, 1, ItemID.SOTE_CRYSTAL_RED, VarbitID.SOTE_PILLAR_1_B_4_TO_2_B_4, 4),
				new Beam(new WorldPoint(2581, 6144, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_B_4_TO_2_B_5, 4)),
				new WorldPoint(2581, 6158, 2), new WorldPoint(2584, 6137, 0));
			client.position = new WorldPoint(2584, 6137, 1);
			var upperReceiver = new WorldPoint(2581, 6158, 2);
			followLibraryBeam(Stop.SONG_MEILYR, List.of(
				new Beam(new WorldPoint(2637, 6144, 1), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_1_F_4_TO_2_F_4, 6),
				new Beam(new WorldPoint(2637, 6144, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_F_4_TO_2_F_5, 6),
				new Beam(new WorldPoint(2637, 6158, 2), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_D_5_TO_2_F_5, 6)),
				new WorldPoint(2609, 6158, 2), new WorldPoint(2682, 6144, 1));
			assertTrue(client.client.getRealSkillLevel(Skill.AGILITY) >= 70);
			client.position = new WorldPoint(2609, 6158, 2); // Cross the floating books to follow the yellow beam.
			followLibraryBeam(Stop.SONG_MEILYR, List.of(
				new Beam(new WorldPoint(2609, 6158, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_D_6_TO_2_D_5, 6),
				new Beam(new WorldPoint(2609, 6172, 2), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_C_6_TO_2_D_6, 6),
				new Beam(new WorldPoint(2595, 6172, 2), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_C_5_TO_2_C_6, 6),
				new Beam(new WorldPoint(2595, 6158, 2), -1, 0, 0, ItemID.SOTE_MIRROR, 0, 6)),
				upperReceiver, new WorldPoint(2682, 6144, 1));
			assertEquals(0, quantity(ItemID.SOTE_MIRROR));
			assertEquals(0, quantity(ItemID.SOTE_CRYSTAL_RED));
			for (int item : crystals.subList(1, crystals.size())) assertEquals(1, quantity(item));
			when(client.client.getVarbitValue(stage)).thenReturn(103);
			visitMidCheckpoint(Stop.SONG_MEILYR);
			when(client.client.getVarbitValue(stage)).thenReturn(104);
			assertMidCheckpoint(Stop.SONG_HEFIN);
		}

		private void routeTheLibraryBeamAcrossTheWestGap(Stop seal)
		{
			followLibraryBeam(seal, List.of(
				new Beam(new WorldPoint(2609, 6158, 1), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_D_5_TO_1_E_5, 4),
				new Beam(new WorldPoint(2623, 6158, 1), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_E_5_TO_1_E_5, 4),
				new Beam(new WorldPoint(2623, 6158, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_E_4_TO_0_E_5, 4),
				new Beam(new WorldPoint(2623, 6130, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_D_3_TO_0_E_3, 3),
				new Beam(new WorldPoint(2609, 6130, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_D_2_TO_0_D_3, 3),
				new Beam(new WorldPoint(2609, 6116, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_C_2_TO_0_D_2, 3),
				new Beam(new WorldPoint(2595, 6116, 0), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_C_2_TO_0_C_3, 3),
				new Beam(new WorldPoint(2595, 6130, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_B_3_TO_0_C_3, 3)),
				new WorldPoint(2581, 6130, 0), new WorldPoint(2626, 6153, 0));
		}

		void openTheHefinSeal()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			client.position = new WorldPoint(2623, 6118, 1);
			assertMidCheckpoint(Stop.SONG_HEFIN);
			resetLibraryLights();
			for (int count = 0; count < 20; count++) receiveGhostItem(ItemID.SOTE_MIRROR);
			if (quantity(ItemID.SOTE_CRYSTAL_RED) == 0) receiveGhostItem(ItemID.SOTE_CRYSTAL_RED);
			routeTheLibraryBeamAcrossTheWestGap(Stop.SONG_HEFIN);
			assertEquals(12, quantity(ItemID.SOTE_MIRROR));

			var westStairs = new WorldPoint(2584, 6137, 0);
			client.position = new WorldPoint(2626, 6153, 1); // Back to the middle floor for the white beam.
			routeTheLibraryBeamUnderTheWestGap(Stop.SONG_HEFIN);
			followLibraryBeam(Stop.SONG_HEFIN, List.of(
				new Beam(new WorldPoint(2581, 6130, 0), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_B_4_TO_0_B_3, 3),
				new Beam(new WorldPoint(2581, 6144, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_A_4_TO_0_B_4, 3),
				new Beam(new WorldPoint(2567, 6144, 0), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_A_4_TO_1_A_4, 3)),
				new WorldPoint(2567, 6144, 1), westStairs);
			assertEquals(3, quantity(ItemID.SOTE_MIRROR));
			client.position = new WorldPoint(westStairs.getX(), westStairs.getY(), 1);
			client.position = new WorldPoint(westStairs.getX(), westStairs.getY(), 2);
			var greenReceiver = new WorldPoint(2567, 6130, 2);
			followLibraryBeam(Stop.SONG_HEFIN, List.of(
				new Beam(new WorldPoint(2581, 6116, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_B_2_TO_2_B_3, 7),
				new Beam(new WorldPoint(2581, 6130, 2), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_B_3_TO_2_A_3, 7)),
				greenReceiver, westStairs);
			followLibraryBeam(Stop.SONG_HEFIN, List.of(
				new Beam(new WorldPoint(2567, 6144, 2), 0, -1, 0, ItemID.SOTE_MIRROR, 0, 3)), greenReceiver, westStairs);
			assertEquals(0, quantity(ItemID.SOTE_MIRROR));
			assertEquals(1, quantity(ItemID.SOTE_CRYSTAL_RED));
			when(client.client.getVarbitValue(stage)).thenReturn(105);
			visitMidCheckpoint(Stop.SONG_HEFIN);
			when(client.client.getVarbitValue(stage)).thenReturn(106);
			assertMidCheckpoint(Stop.SONG_TRAHAEARN_SEAL);
		}

		private void routeTheLibraryBeamUnderTheWestGap(Stop seal)
		{
			followLibraryBeam(seal, List.of(
				new Beam(new WorldPoint(2595, 6102, 1), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_C_0_TO_1_C_1, 1),
				new Beam(new WorldPoint(2595, 6088, 1), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_A_0_TO_1_C_0, 1),
				new Beam(new WorldPoint(2567, 6088, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_A_0_TO_1_A_1, 1),
				new Beam(new WorldPoint(2567, 6116, 1), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_A_2_TO_1_A_2, 7),
				new Beam(new WorldPoint(2567, 6116, 0), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_A_2_TO_0_B_2, 7),
				new Beam(new WorldPoint(2581, 6116, 0), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_B_2_TO_1_B_2, 7)),
				new WorldPoint(2581, 6116, 1), new WorldPoint(2584, 6137, 0));
		}

		void openTheTrahaearnSeal()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			client.position = new WorldPoint(2623, 6118, 1);
			assertMidCheckpoint(Stop.SONG_TRAHAEARN_SEAL);
			resetLibraryLights();
			for (int count = 0; count < 22; count++) receiveGhostItem(ItemID.SOTE_MIRROR);
			receiveGhostItem(ItemID.SOTE_CRYSTAL_BLUE);
			routeTheLibraryBeamUnderTheWestGap(Stop.SONG_TRAHAEARN_SEAL);
			assertEquals(16, quantity(ItemID.SOTE_MIRROR));
			var westStairs = new WorldPoint(2584, 6137, 1);
			client.position = westStairs;
			client.position = new WorldPoint(westStairs.getX(), westStairs.getY(), 2);
			var acrossTheBooks = new WorldPoint(2609, 6130, 2);
			followLibraryBeam(Stop.SONG_TRAHAEARN_SEAL, List.of(
				new Beam(new WorldPoint(2581, 6116, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_B_2_TO_2_B_3, 7),
				new Beam(new WorldPoint(2581, 6130, 2), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_B_3_TO_2_D_3, 7)),
				acrossTheBooks, westStairs);
			client.position = westStairs; // The blocked floor forces a return through the middle and south-east stairs.
			var eastStairs = new WorldPoint(2682, 6144, 1);
			client.position = new WorldPoint(eastStairs.getX(), eastStairs.getY(), 2);
			assertTrue(client.client.getRealSkillLevel(Skill.AGILITY) >= 70);
			client.position = acrossTheBooks;
			var otherSide = new WorldPoint(2651, 6102, 2);
			followLibraryBeam(Stop.SONG_TRAHAEARN_SEAL, List.of(
				new Beam(acrossTheBooks, 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_D_1_TO_2_D_3, 7),
				new Beam(new WorldPoint(2609, 6102, 2), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_D_1_TO_2_F_1, 7),
				new Beam(new WorldPoint(2637, 6102, 2), 1, 0, 0, ItemID.SOTE_CRYSTAL_BLUE, VarbitID.SOTE_LIGHT_2_F_1_TO_2_G_1, 2)),
				otherSide, eastStairs);
			client.position = otherSide; // Cross back over the book handholds after placing the blue crystal.
			followLibraryBeam(Stop.SONG_TRAHAEARN_SEAL, List.of(
				new Beam(otherSide, 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_G_1_TO_2_G_0, 2),
				new Beam(new WorldPoint(2651, 6094, 2), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_G_0_TO_2_H_0, 2),
				new Beam(new WorldPoint(2665, 6094, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_H_0_TO_2_H_2, 2),
				new Beam(new WorldPoint(2665, 6110, 2), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_H_2_TO_2_G_2, 2),
				new Beam(new WorldPoint(2651, 6110, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_G_2_TO_2_G_3, 2)),
				new WorldPoint(2651, 6130, 2), eastStairs);

			client.position = eastStairs; // The next pillar is on the middle floor where the yellow light emerges.
			followLibraryBeam(Stop.SONG_TRAHAEARN_SEAL, List.of(
				new Beam(new WorldPoint(2651, 6130, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_G_3_TO_1_G_4, 6),
				new Beam(new WorldPoint(2651, 6144, 1), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_G_4_TO_1_H_4, 6),
				new Beam(new WorldPoint(2665, 6144, 1), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_1_H_4_TO_2_H_4, 6),
				new Beam(new WorldPoint(2665, 6144, 2), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_H_4_TO_2_I_4, 6),
				new Beam(new WorldPoint(2679, 6144, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_I_4_TO_2_I_5, 6),
				new Beam(new WorldPoint(2679, 6158, 2), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_I_5_TO_2_G_5, 6),
				new Beam(new WorldPoint(2651, 6158, 2), 0, -1, 0, ItemID.SOTE_MIRROR, 0, 6)),
				new WorldPoint(2651, 6144, 2), eastStairs);
			assertEquals(0, quantity(ItemID.SOTE_MIRROR));
			assertEquals(0, quantity(ItemID.SOTE_CRYSTAL_BLUE));
			when(client.client.getVarbitValue(stage)).thenReturn(107);
			visitMidCheckpoint(Stop.SONG_TRAHAEARN_SEAL);
			when(client.client.getVarbitValue(stage)).thenReturn(108);
			assertMidCheckpoint(Stop.SONG_IORWERTH);
		}

		void openTheIorwerthSeal()
		{
			var seal = Stop.SONG_IORWERTH;
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			client.position = new WorldPoint(2623, 6118, 1);
			assertMidCheckpoint(seal);
			resetLibraryLights();
			assertTrue(freeSlots() >= 8); // The mirrors stack and the seven crystals occupy one slot each.
			int unusedGreenCrystals = quantity(ItemID.SOTE_CRYSTAL_GREEN);
			for (int count = 0; count < 26; count++) receiveGhostItem(ItemID.SOTE_MIRROR);
			for (int crystal : List.of(ItemID.SOTE_CRYSTAL_CYAN, ItemID.SOTE_CRYSTAL_BLUE,
				ItemID.SOTE_CRYSTAL_FRACTURED, ItemID.SOTE_CRYSTAL_YELLOW, ItemID.SOTE_CRYSTAL_MAGENTA,
				ItemID.SOTE_CRYSTAL_RED, ItemID.SOTE_CRYSTAL_GREEN))
			{
				receiveGhostItem(crystal);
			}
			var northEastStairs = new WorldPoint(2640, 6166, 1);
			followLibraryBeam(seal, List.of(
				new Beam(new WorldPoint(2637, 6144, 1), 0, 1, 0, ItemID.SOTE_CRYSTAL_CYAN, VarbitID.SOTE_LIGHT_1_F_4_TO_1_F_5, 7),
				new Beam(new WorldPoint(2637, 6158, 1), 0, 1, 0, ItemID.SOTE_CRYSTAL_BLUE, VarbitID.SOTE_LIGHT_1_F_5_TO_1_F_6, 2),
				new Beam(new WorldPoint(2637, 6172, 1), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_F_6_TO_1_E_6, 2),
				new Beam(new WorldPoint(2623, 6172, 1), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_E_6_TO_1_E_6, 2),
				new Beam(new WorldPoint(2623, 6172, 0), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_E_6_TO_0_E_7, 2),
				new Beam(new WorldPoint(2623, 6186, 0), 0, 1, 0, ItemID.SOTE_CRYSTAL_FRACTURED,
					VarbitID.SOTE_LIGHT_0_E_7_TO_0_E_8, 2, VarbitID.SOTE_LIGHT_0_E_7_TO_0_F_7),
				new Beam(new WorldPoint(2623, 6200, 0), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_E_8_TO_0_F_8, 2),
				new Beam(new WorldPoint(2637, 6200, 0), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_F_8_TO_1_F_8, 2)),
				new WorldPoint(2637, 6200, 1), northEastStairs);
			// Follow the east branch of the split beam to feed the other side of the magenta crystal.
			followLibraryBeam(seal, List.of(
				new Beam(new WorldPoint(2637, 6186, 0), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_F_7_TO_0_F_6, 2),
				new Beam(new WorldPoint(2637, 6172, 0), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_F_6_TO_0_G_6, 2),
				new Beam(new WorldPoint(2651, 6172, 0), 1, 0, 0, ItemID.SOTE_CRYSTAL_YELLOW, VarbitID.SOTE_LIGHT_0_G_6_TO_0_H_6, 7),
				new Beam(new WorldPoint(2665, 6172, 0), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_H_6_TO_0_H_7, 7),
				new Beam(new WorldPoint(2665, 6186, 0), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_H_7_TO_0_G_7, 7),
				new Beam(new WorldPoint(2651, 6186, 0), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_0_G_7_TO_0_G_8, 7),
				new Beam(new WorldPoint(2651, 6200, 0), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_0_G_8_TO_1_G_8, 7),
				new Beam(new WorldPoint(2651, 6200, 1), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_G_8_TO_1_G_7, 7)),
				new WorldPoint(2651, 6186, 1), northEastStairs);
			followLibraryBeam(seal, List.of(
				new Beam(new WorldPoint(2637, 6200, 1), 0, 0, 1, ItemID.SOTE_CRYSTAL_MAGENTA, VarbitID.SOTE_PILLAR_1_F_8_TO_2_F_8, 3)),
				new WorldPoint(2637, 6200, 2), northEastStairs);

			var upperStairs = new WorldPoint(2668, 6166, 1);
			followLibraryBeam(seal, List.of(
				new Beam(new WorldPoint(2651, 6130, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_G_3_TO_1_G_4, 6),
				new Beam(new WorldPoint(2651, 6144, 1), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_G_4_TO_1_H_4, 6),
				new Beam(new WorldPoint(2665, 6144, 1), 1, 0, 0, ItemID.SOTE_CRYSTAL_RED, VarbitID.SOTE_LIGHT_1_H_4_TO_1_I_4, 5),
				new Beam(new WorldPoint(2679, 6144, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_I_4_TO_1_I_5, 5),
				new Beam(new WorldPoint(2679, 6158, 1), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_I_5_TO_1_H_5, 5),
				new Beam(new WorldPoint(2665, 6158, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_H_5_TO_1_H_6, 5),
				new Beam(new WorldPoint(2665, 6172, 1), 1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_H_6_TO_1_I_6, 5),
				new Beam(new WorldPoint(2679, 6172, 1), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_1_I_6_TO_1_I_7, 5),
				new Beam(new WorldPoint(2679, 6186, 1), 0, 0, 1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_1_I_7_TO_2_I_7, 5),
				new Beam(new WorldPoint(2679, 6186, 2), 0, 1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_I_7_TO_2_I_8, 5),
				new Beam(new WorldPoint(2679, 6200, 2), -1, 0, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_I_8_TO_2_H_8, 5),
				new Beam(new WorldPoint(2665, 6200, 2), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_H_8_TO_2_H_7, 5),
				new Beam(new WorldPoint(2665, 6186, 2), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_1_H_7_TO_2_H_7, 5)),
				new WorldPoint(2665, 6186, 1), upperStairs);
			followLibraryBeam(seal, List.of(
				new Beam(new WorldPoint(2637, 6200, 2), 0, -1, 0, ItemID.SOTE_MIRROR, VarbitID.SOTE_LIGHT_2_F_7_TO_2_F_8, 3),
				new Beam(new WorldPoint(2637, 6186, 2), 0, 0, -1, ItemID.SOTE_MIRROR, VarbitID.SOTE_PILLAR_1_F_7_TO_2_F_7, 3)),
				new WorldPoint(2637, 6186, 1), upperStairs);
			assertEquals(0, quantity(ItemID.SOTE_MIRROR));
			assertEquals(unusedGreenCrystals + 1, quantity(ItemID.SOTE_CRYSTAL_GREEN));
			when(client.client.getVarbitValue(stage)).thenReturn(109);
			visitMidCheckpoint(seal);
			when(client.client.getVarbitValue(stage)).thenReturn(110);
			assertMidCheckpoint(Stop.SONG_LIBRARY_RETURN);
		}

		void findTheEldersAndRecoverTheOrb()
		{
			int weapon = earlySong ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			var report = Stop.SONG_LIBRARY_RETURN;
			assertMidCheckpoint(report);
			assertEquals(new WorldPoint(2623, 6088, 1), midRegionalRoute().song.libraryApproach(client.position, report.destination));
			client.position = new WorldPoint(2623, 6088, 1);
			client.position = Stop.SONG_LIBRARY.destination;
			when(client.client.isInInstancedRegion()).thenReturn(false);
			when(client.client.getVarbitValue(stage)).thenReturn(112);
			assertEquals(report.destination, midRegionalRoute().song.libraryApproach(client.position, report.destination));
			visitMidCheckpoint(report); // Arianwyn hears what happened in the library.
			when(client.client.getVarbitValue(stage)).thenReturn(114);
			visitMidCheckpoint(report);
			when(client.client.getVarbitValue(stage)).thenReturn(116);
			visitMidCheckpoint(Stop.SONG_ELDER_LEADS);
			when(client.client.getVarbitValue(VarbitID.SOTE_CRWYS)).thenReturn(1);
			assertMidCheckpoint(Stop.SONG_ELDER_LEADS);
			when(client.client.getVarbitValue(VarbitID.SOTE_HEFIN)).thenReturn(1);
			assertTrue(client.client.getRealSkillLevel(Skill.AGILITY) >= 70);
			client.position = new WorldPoint(2299, 3114, 0);
			visitMidCheckpoint(Stop.SONG_FIND_HEFIN);
			when(client.client.getVarbitValue(VarbitID.SOTE_HEFIN)).thenReturn(3);

			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			var crwysGear = packFor(Stop.SONG_FIND_CRWYS);
			int axe = crwysGear.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& ItemCollections.AXES.getItems().contains(entry.getItemId()))
				.mapToInt(TripSupplies.Entry::getItemId).findFirst().orElseThrow();
			withdraw(crwysGear, axe, 1);
			withdrawCombatStock(weapon, 1);
			assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 40);
			equipGhostItem(weapon);
			int food = prepareCombatFood(10);
			client.bankOpen = false;
			when(client.client.getVarbitValue(stage)).thenReturn(118);
			visitMidCheckpoint(Stop.SONG_FIND_CRWYS);
			assertTrue(quantity(axe) > 0);
			when(client.client.getVarbitValue(VarbitID.SOTE_CRWYS)).thenReturn(2);
			assertMidCheckpoint(Stop.SONG_FIND_CRWYS); // Revealing him does not finish the conversation.
			client.position = new WorldPoint(2177, 3210, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(120);
			visitMidCheckpoint(Stop.SONG_ELDER_REPORT);
			when(client.client.getVarbitValue(stage)).thenReturn(124);
			visitMidCheckpoint(Stop.SONG_ORB);
			client.position = new WorldPoint(2200, 9678, 0);
			assertTrue(wearing(weapon));
			consume(food, 2); // The guard fights are simulated separately from opening the chest.
			when(client.client.getVarbitValue(stage)).thenReturn(126);
			assertMidCheckpoint(Stop.SONG_ORB);
			consume(food, 2);
			when(client.client.getVarbitValue(stage)).thenReturn(128);
			assertMidCheckpoint(Stop.SONG_ORB);
			assertTrue(freeSlots() > 0);
			client.position = new WorldPoint(2200, 9681, 0);
			receiveGhostItem(ItemID.SOTE_ORB);
			visitMidCheckpoint(Stop.SONG_ORB_RETURN);
			when(client.client.getVarbitValue(stage)).thenReturn(130);
			consume(ItemID.SOTE_ORB, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(134);
			assertMidCheckpoint(Stop.SONG_ORB_RETURN);
			assertTrue(packFor(Stop.SONG_ORB_RETURN).entries.isEmpty());
			client.position = new WorldPoint(2324, 3152, 0); // Elena explains how to find Ysgawyn.
			when(client.client.getVarbitValue(stage)).thenReturn(136);
			assertMidCheckpoint(Stop.SONG_TRAIL);
		}

		void followYsgawynAndDefendLletya()
		{
			int weapon = earlySong ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			visitMidCheckpoint(Stop.SONG_TRAIL);
			when(client.client.getVarbitValue(stage)).thenReturn(138);
			var trail = Map.of(
				VarbitID.SOTE_HUNTING_TRAIL_2, new WorldPoint(2291, 3187, 0),
				VarbitID.SOTE_HUNTING_TRAIL_3, new WorldPoint(2277, 3184, 0),
				VarbitID.SOTE_HUNTING_TRAIL_4, new WorldPoint(2269, 3164, 0),
				VarbitID.SOTE_HUNTING_TRAIL_5, new WorldPoint(2259, 3158, 0),
				VarbitID.SOTE_HUNTING_TRAIL_6, new WorldPoint(2244, 3170, 0));
			for (int part : List.of(VarbitID.SOTE_HUNTING_TRAIL_2, VarbitID.SOTE_HUNTING_TRAIL_3,
				VarbitID.SOTE_HUNTING_TRAIL_4, VarbitID.SOTE_HUNTING_TRAIL_5, VarbitID.SOTE_HUNTING_TRAIL_6))
			{
				client.position = trail.get(part);
				assertMidCheckpoint(Stop.SONG_TRAIL);
				when(client.client.getVarbitValue(part)).thenReturn(1);
			}
			client.position = new WorldPoint(2256, 3168, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(140);
			assertMidCheckpoint(Stop.SONG_TRAIL);
			when(client.client.getVarbitValue(stage)).thenReturn(142);
			visitMidCheckpoint(Stop.SONG_CHILDREN);
			client.position = new WorldPoint(2916, 6166, 0);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			assertMidCheckpoint(Stop.SONG_CHILDREN);
			when(client.client.getVarbitValue(VarbitID.SOTE_LLETYA_EOIN_FOUND)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(144);
			client.position = new WorldPoint(2911, 6168, 0);
			client.position = new WorldPoint(2915, 6164, 1); // Search the pots upstairs and find Iona.
			assertMidCheckpoint(Stop.SONG_CHILDREN);
			when(client.client.getVarbitValue(stage)).thenReturn(146);
			assertMidCheckpoint(Stop.SONG_VILLAGE);
			var food = quantity(ItemID.SWORDFISH) > 0 ? ItemID.SWORDFISH
				: quantity(ItemID.SHARK) > 0 ? ItemID.SHARK : ItemID.POTATO_CHEESE;
			assertTrue(quantity(food) >= 5);
			assertTrue(wearing(weapon));
			consume(food, 2); // The simulated village fight has separate waves and an Arianwyn encounter.
			when(client.client.getVarbitValue(stage)).thenReturn(152);
			client.position = new WorldPoint(2906, 6179, 0);
			assertMidCheckpoint(Stop.SONG_VILLAGE);
			consume(food, 3);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(154);
			visitMidCheckpoint(Stop.SONG_VILLAGE);
			client.position = new WorldPoint(2801, 6116, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(160);
			assertMidCheckpoint(Stop.SONG_ITHELL_CLUE);
		}

		void reuniteIthellAndMeilyr()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			assertMidCheckpoint(Stop.SONG_ITHELL_CLUE);
			when(client.client.getVarbitValue(VarbitID.SOTE_ITHELL)).thenReturn(1);
			assertMidCheckpoint(Stop.SONG_ITHELL_CLUE);
			when(client.client.getVarbitValue(VarbitID.SOTE_MEILYR)).thenReturn(1);
			var symbols = List.of(new WorldPoint(2798, 6107, 0), new WorldPoint(2771, 6109, 0),
				new WorldPoint(2789, 6127, 0), new WorldPoint(2783, 6129, 1), new WorldPoint(2800, 6118, 1));
			var symbolFlags = List.of(VarbitID.SOTE_SYMBOL_5, VarbitID.SOTE_SYMBOL_3, VarbitID.SOTE_SYMBOL_4,
				VarbitID.SOTE_SYMBOL_2, VarbitID.SOTE_SYMBOL_1);
			for (int index = 0; index < symbols.size(); index++)
			{
				client.position = symbols.get(index);
				assertMidCheckpoint(Stop.SONG_SYMBOLS);
				when(client.client.getVarbitValue(symbolFlags.get(index))).thenReturn(2);
			}
			when(client.client.getVarbitValue(VarbitID.SOTE_ITHELL)).thenReturn(2);
			when(client.client.isInInstancedRegion()).thenReturn(false);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			var supplies = packFor(Stop.SONG_STATUE);
			var sourcing = account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY;
			assertTrue(supplies.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.LIMESTONEBRICK
				&& entry.getAction() == sourcing && entry.getQuantity() == 8));
			withdraw(supplies, ItemID.HAMMER, 1);
			withdraw(supplies, ItemID.POH_SAW, 1);
			withdrawCombatStock(ItemID.CHISEL, 1);
			withdrawCombatStock(bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3371, 3507, 0); // Limestone quarry on the Silvarea trail.
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 10);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 40);
			for (int count = 0; count < 8; count++)
			{
				receiveGhostItem(ItemID.LIMESTONE);
				consume(ItemID.LIMESTONE, 1);
				receiveGhostItem(ItemID.LIMESTONEBRICK);
			}
			visitMidCheckpoint(Stop.SONG_STATUE);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			client.position = new WorldPoint(2786, 6116, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.CONSTRUCTION) >= 70);
			consume(ItemID.LIMESTONEBRICK, 8);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.SOTE_ITHELL)).thenReturn(3);
			client.position = new WorldPoint(2783, 6115, 0);
			assertMidCheckpoint(Stop.SONG_ITHELL_TALK);
			when(client.client.getVarbitValue(VarbitID.SOTE_ITHELL)).thenReturn(4);
			when(client.client.isInInstancedRegion()).thenReturn(false);

			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			withdraw(packFor(Stop.SONG_DIG_TYRAS), ItemID.SPADE, 1);
			client.bankOpen = false;
			int mark = 1;
			for (Stop dig : List.of(Stop.SONG_DIG_TYRAS, Stop.SONG_DIG_ZUL, Stop.SONG_DIG_PRIF))
			{
				visitMidCheckpoint(dig);
				assertEquals(1, quantity(ItemID.SPADE));
				when(client.client.getVarbitValue(VarbitID.SOTE_MEILYR)).thenReturn(++mark);
			}
			openBankAt(EAST_ARDOUGNE_BANK);
			depositWornEquipment();
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SONG_MEILYR_FINISH);
			assertEquals(0, client.worn.length);
			when(client.client.getVarbitValue(VarbitID.SOTE_MEILYR)).thenReturn(5); // Spin before speaking to Meilyr.
			assertMidCheckpoint(Stop.SONG_MEILYR_FINISH);
			client.position = new WorldPoint(2311, 3215, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(164);
			assertMidCheckpoint(Stop.SONG_CAMP);
		}

		void defendTheDwarvenCamp()
		{
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			int weapon = earlySong ? ItemID.BLISTERWOOD_FLAIL : ItemID.RUNE_SWORD;
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			withdrawCombatStock(weapon, 1);
			equipGhostItem(weapon);
			int restore = earlySong ? ItemID._3DOSEPRAYERRESTORE : ItemID._4DOSE2RESTORE;
			withdrawCombatStock(restore, 1);
			int food = prepareCombatFood(16);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SONG_CAMP);
			assertTrue(freeSlots() > 0);
			client.position = new WorldPoint(2342, 9623, 0); // The Well of Voyage is the route from Isafdar.
			client.position = new WorldPoint(2016, 4712, 1);
			client.position = new WorldPoint(2150, 4545, 1);
			client.position = new WorldPoint(2444, 6092, 0);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			when(client.client.getVarbitValue(stage)).thenReturn(166);
			visitMidCheckpoint(Stop.SONG_EXPLOSIVES);
			int beforePotions = freeSlots();
			for (int count = 0; count < 7; count++) receiveGhostItem(ItemID.SOTE_EXPLOSIVE_POTION);
			assertEquals(beforePotions - 1, freeSlots());
			when(client.client.getVarbitValue(stage)).thenReturn(167);
			var holes = List.of(VarbitID.SOTE_UPASS_HOLE_1, VarbitID.SOTE_UPASS_HOLE_2, VarbitID.SOTE_UPASS_HOLE_3,
				VarbitID.SOTE_UPASS_HOLE_4, VarbitID.SOTE_UPASS_HOLE_5, VarbitID.SOTE_UPASS_HOLE_6, VarbitID.SOTE_UPASS_HOLE_7);
			var positions = List.of(new WorldPoint(2457, 6109, 0), new WorldPoint(2459, 6114, 0),
				new WorldPoint(2456, 6119, 0), new WorldPoint(2452, 6122, 0), new WorldPoint(2450, 6127, 0),
				new WorldPoint(2444, 6129, 0), new WorldPoint(2439, 6126, 0));
			for (int index = 0; index < holes.size(); index++)
			{
				int holeIndex = account.isIronman() ? holes.size() - 1 - index : index;
				client.position = positions.get(holeIndex);
				assertMidCheckpoint(Stop.SONG_HOLES);
				int remaining = holes.size() - index;
				assertEquals(remaining, midRegionalRoute().song.holesLeft);
				var explosives = packFor(Stop.SONG_HOLES).entries.stream()
					.filter(entry -> entry.getItemId() == ItemID.SOTE_EXPLOSIVE_POTION).collect(Collectors.toList());
				assertEquals(1, explosives.size());
				assertEquals(TripSupplies.Action.KEEP, explosives.get(0).getAction());
				assertEquals(remaining, explosives.get(0).getQuantity());
				consume(ItemID.SOTE_EXPLOSIVE_POTION, 1);
				updateBag();
				when(client.client.getVarbitValue(holes.get(holeIndex))).thenReturn(2);
			}
			visitMidCheckpoint(Stop.SONG_DEFEND); // Filling all holes advances the route before the main varbit changes.
			when(client.client.getVarbitValue(stage)).thenReturn(172);
			assertMidCheckpoint(Stop.SONG_DEFEND);
			assertTrue(wearing(weapon));
			consume(food, account.isIronman() ? 6 : 5);
			when(client.client.getVarbitValue(stage)).thenReturn(176);
			visitMidCheckpoint(Stop.SONG_ESSYLLT);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			consume(food, 6);
			consume(restore, 1);
			receiveGhostItem(earlySong ? ItemID._2DOSEPRAYERRESTORE : ItemID._3DOSE2RESTORE);
			when(client.client.getVarbitValue(stage)).thenReturn(180);
			assertMidCheckpoint(Stop.SONG_SEREN_PREP);
		}

		void defeatSerenAndEnterPrifddinas()
		{
			var quest = QuestHelperQuest.SONG_OF_THE_ELVES;
			int pointsBefore = points;
			int stage = QuestVarbits.QUEST_SONG_OF_THE_ELVES.getId();
			var rewards = Map.of(Skill.AGILITY, 40_000, Skill.CONSTRUCTION, 40_000, Skill.FARMING, 40_000,
				Skill.HERBLORE, 40_000, Skill.HUNTER, 40_000, Skill.MINING, 40_000, Skill.SMITHING, 40_000, Skill.WOODCUTTING, 40_000);
			var initialXp = new EnumMap<Skill, Integer>(Skill.class);
			rewards.keySet().forEach(skill -> initialXp.put(skill, client.observedXp(skill)));
			assertEquals(2, journal.get(QuestHelperQuest.DESERT_TREASURE.getId()));
			if (earlySong)
				client.xp.merge(Skill.MAGIC, Experience.getXpForLevel(68), Math::max);
			assertTrue(magicLevel() >= 68);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 40);
			int fullHealth = client.client.getRealSkillLevel(Skill.HITPOINTS);
			assertTrue(fullHealth > 1);
			int castsPerRound = 20;
			int rounds = 6;
			int casts = castsPerRound * rounds;
			replenishSerenRunes(casts);
			when(client.client.isInInstancedRegion()).thenReturn(false);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(ItemID.STAFF_OF_AIR, 1);
			equipGhostItem(ItemID.STAFF_OF_AIR); // Blood Burst is manually selected when using a standard staff.
			withdrawCombatStock(ItemID.BLOODRUNE, casts * 2);
			withdrawCombatStock(ItemID.DEATHRUNE, casts * 2);
			withdrawCombatStock(ItemID.CHAOSRUNE, casts * 4);
			withdrawCombatStock(ItemID.ECTOPHIAL, 1);
			int restore = earlySong ? ItemID._3DOSEPRAYERRESTORE : ItemID._4DOSEPRAYERRESTORE;
			withdrawCombatStock(restore, 2);
			int food = prepareCombatFood(18);
			int heal = food == ItemID.SHARK ? 20 : food == ItemID.SWORDFISH ? 14 : 16;
			client.bankOpen = false;
			client.position = new WorldPoint(3232, 2895, 0);
			activeSpellbook = 1; // Access to the Ancient Magicks altar comes from the observed Desert Treasure I completion.
			assertEquals(1, client.client.getVarbitValue(VarbitID.SPELLBOOK));
			visitMidCheckpoint(Stop.SONG_SEREN_PREP);
			assertTrue(wearing(ItemID.STAFF_OF_AIR));
			assertTrue(quantity(ItemID.ECTOPHIAL) > 0);
			assertTrue(packFor(Stop.SONG_SEREN_PREP).instructions.stream().anyMatch(line -> line.contains("special attack")));
			when(client.client.getVarbitValue(stage)).thenReturn(186);
			visitMidCheckpoint(Stop.SONG_SEREN);
			client.position = new WorldPoint(3298, 5928, 0);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			assertEquals(Stop.SONG_SEREN, midRegionalRoute().interiorStop(List.of(List.of(Stop.SONG_SEREN))));
			int hitpoints = fullHealth;
			int damage = 0;
			for (int round = 0; round < rounds; round++)
			{
				// Track the clone and the increased number of healing targets as Seren loses health.
				int healingTargets = damage >= 667 ? 4 : damage >= 334 ? 3 : 2;
				consume(ItemID.BLOODRUNE, castsPerRound * 2);
				consume(ItemID.DEATHRUNE, castsPerRound * 2);
				consume(ItemID.CHAOSRUNE, castsPerRound * 4);
				int landedDamage = round == rounds - 1 ? 175 : 165;
				assertTrue(landedDamage <= (castsPerRound - healingTargets - 1) * 21);
				damage += landedDamage;
				hitpoints = Math.min(fullHealth, hitpoints + landedDamage / 4) - 7;
				if (damage >= 1_000) break;
				int specialHit = fullHealth - (damage >= 667 ? 1 : damage >= 334 ? 3 : 5);
				while (hitpoints <= specialHit)
				{
					consume(food, 1);
					hitpoints = Math.min(fullHealth, hitpoints + heal);
				}
				hitpoints -= specialHit;
				assertTrue(hitpoints > 0);
				if (round == 2 || round == 4)
				{
					consume(restore, 1);
					receiveGhostItem(earlySong ? ItemID._2DOSEPRAYERRESTORE : ItemID._3DOSEPRAYERRESTORE);
				}
			}
			assertEquals(1_000, damage);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(188);
			when(client.client.isInInstancedRegion()).thenReturn(false);
			assertMidCheckpoint(Stop.SONG_FINISH);
			assertEquals(pointsBefore, points);
			rewards.keySet().forEach(skill -> assertEquals(initialXp.get(skill).intValue(), client.observedXp(skill)));
			visitMidCheckpoint(Stop.SONG_FINISH);
			claimReviewedRewards(quest, 4, rewards);
			when(client.client.getVarbitValue(stage)).thenReturn(192);
			rewards.forEach((skill, amount) -> assertEquals(initialXp.get(skill) + amount, client.observedXp(skill)));
			assertTrue(midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of()).chains.stream()
				.flatMap(List::stream).noneMatch(stop -> stop.quest == quest));
		}

		private boolean enoughSerenRunes(int casts)
		{
			return bankStock.getOrDefault(ItemID.BLOODRUNE, 0) >= casts * 2
				&& bankStock.getOrDefault(ItemID.DEATHRUNE, 0) >= casts * 2
				&& bankStock.getOrDefault(ItemID.CHAOSRUNE, 0) >= casts * 4;
		}

		private void replenishSerenRunes(int casts)
		{
			if (enoughSerenRunes(casts)) return;
			assertEquals(2, journal.get(HIS_FAITHFUL_SERVANTS.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.NATURE_SPIRIT.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.IN_AID_OF_THE_MYREQUE.getId()));
			when(client.client.isInInstancedRegion()).thenReturn(false);
			var burghBank = new WorldPoint(3499, 3211, 0);
			// Sample possible chest outcomes, including chests with no blood or chaos runes.
			// Each row uses a subset of the chest's seven rolls after all six brothers and the tunnel kills.
			var bloodLoot = List.of(41, 81, 0, 42, 40, 80, 41);
			var deathLoot = List.of(74, 78, 0, 155, 76, 81, 72);
			var chaosLoot = List.of(125, 0, 246, 123, 0, 247, 126);
			int boltCasts = 58;
			for (int chest = 0; chest < bloodLoot.size() && !enoughSerenRunes(casts); chest++)
			{
				openBankAt(burghBank);
				depositExcept(Set.of());
				depositWornEquipment();
				if (bankStock.getOrDefault(ItemID.CHAOSRUNE, 0) < boltCasts)
				{
					int missing = boltCasts - bankStock.getOrDefault(ItemID.CHAOSRUNE, 0);
					// Aubury restocks the single runes. Only the shortfall is purchased.
					withdrawCombatStock(ItemID.COINS, missing * 90);
					client.bankOpen = false;
					client.position = new WorldPoint(3253, 3401, 0);
					consume(ItemID.COINS, missing * 90);
					inventory.merge(ItemID.CHAOSRUNE, missing, Integer::sum);
					updateBag();
					openBankAt(burghBank);
					depositExcept(Set.of());
				}
				withdrawCombatStock(ItemID.STAFF_OF_AIR, 1);
				withdrawCombatStock(ItemID.RUNE_SWORD, 1);
				withdrawCombatStock(ItemID.SPADE, 1);
				withdrawCombatStock(ItemID.CHAOSRUNE, boltCasts);
				int food = prepareCombatFood(8);
				client.bankOpen = false;
				activeSpellbook = 0;
				assertTrue(magicLevel() >= 17);
				client.position = new WorldPoint(3441, 9738, 1); // Restore prayer at the unlocked Nature Grotto altar.
				for (var brother : BarrowsBrother.values()) completedFlags.remove(brother.killedVarbit);
				for (var brother : BarrowsBrother.values())
				{
					client.position = brother.mound;
					assertEquals(1, quantity(ItemID.SPADE));
					if (brother == BarrowsBrother.AHRIM || brother == BarrowsBrother.KARIL)
					{
						assertEquals(1, quantity(ItemID.RUNE_SWORD));
						consume(food, 2);
					}
					assertTrue(completedFlags.add(brother.killedVarbit));
				}
				consume(ItemID.CHAOSRUNE, boltCasts); // Cast Wind Bolt with the air staff for the melee brothers and tunnel enemies.
				consume(food, 3);
				client.position = Stop.HFS_LOOT.destination;
				assertTrue(java.util.Arrays.stream(BarrowsBrother.values()).allMatch(brother -> completedFlags.contains(brother.killedVarbit)));
				assertTrue(freeSlots() >= 3);
				var loot = Map.of(ItemID.BLOODRUNE, bloodLoot.get(chest), ItemID.DEATHRUNE, deathLoot.get(chest),
					ItemID.CHAOSRUNE, chaosLoot.get(chest));
				loot.forEach((item, amount) -> { if (amount > 0) inventory.merge(item, amount, Integer::sum); });
				updateBag();
				client.position = BarrowsBrother.DHAROK.mound; // Leave by the tunnel exit and return to the bank.
				openBankAt(burghBank);
				depositExcept(Set.of());
			}
			assertTrue(enoughSerenRunes(casts), "The sampled Barrows chests need to cover the observed rune shortfall");
		}

		void spyOnMawnis()
		{
			var quest = QuestHelperQuest.THE_FREMENNIK_ISLES;
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_ISLES.getId();
			assertReviewedQuestStart(quest);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(ItemID.COINS, 44);
			withdrawCombatStock(pickaxe, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.FI_START);
			ferryToFremennikIsland(FremennikIslesProgress.JATIZSO_DOCK);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			assertMidCheckpoint(Stop.FI_TUNA);
			client.position = new WorldPoint(2424, 3805, 0); // Flosi's raw tuna costs 44 coins at full stock.
			consume(ItemID.COINS, 44);
			receiveGhostItem(ItemID.RAW_TUNA);
			visitMidCheckpoint(Stop.FI_TUNA);
			consume(ItemID.RAW_TUNA, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(20);
			visitMidCheckpoint(Stop.FI_ASK_ORE);
			when(client.client.getVarbitValue(stage)).thenReturn(30);
			var orePack = packFor(Stop.FI_ORE);
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 55);
			assertTrue(orePack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MITHRIL_ORE && entry.getQuantity() == 6));
			client.position = new WorldPoint(2378, 10221, 0); // The mine beneath Jatizso contains mithril rocks.
			assertEquals(1, quantity(pickaxe));
			for (int count = 0; count < 6; count++) receiveGhostItem(ItemID.MITHRIL_ORE);
			visitMidCheckpoint(Stop.FI_ORE);
			consume(ItemID.MITHRIL_ORE, 6);
			inventory.merge(ItemID.COINS, 5_000, Integer::sum);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(40);
			visitMidCheckpoint(Stop.FI_JESTER_ORDER);
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			visitMidCheckpoint(Stop.FI_OUTFIT);
			for (int piece : FremennikIslesProgress.JESTER)
			{
				receiveGhostItem(piece);
				equipGhostItem(piece);
			}
			ferryToFremennikIsland(FremennikIslesProgress.NEITIZNOT_DOCK);
			visitMidCheckpoint(Stop.FI_SLUG_ONE);
			assertEquals(FremennikIslesProgress.JESTER.size(), client.worn.length);
			assertTrue(FremennikIslesProgress.JESTER.stream().allMatch(this::wearing));
			when(client.client.getVarbitValue(VarbitID.MINIMAP_STATE)).thenReturn(2);
			visitMidCheckpoint(Stop.FI_SPY_ONE);
			when(client.client.getVarbitValue(stage)).thenReturn(55);
			assertMidCheckpoint(Stop.FI_SPY_ONE);
			when(client.client.getVarbitValue(stage)).thenReturn(60);
			when(client.client.getVarbitValue(VarbitID.MINIMAP_STATE)).thenReturn(0);
			visitMidCheckpoint(Stop.FI_REPORT_ONE);
			inventory.merge(ItemID.COINS, 2_500, Integer::sum);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(90);
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			client.bankOpen = false;
			visitMidCheckpoint(Stop.FI_MAWNIS);
			when(client.client.getVarbitValue(stage)).thenReturn(100);
			assertMidCheckpoint(Stop.FI_ROPES);
		}

		void repairTheNeitiznotBridges()
		{
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_ISLES.getId();
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			int stored = Math.min(8, bankStock.getOrDefault(ItemID.ROPE, 0));
			if (stored > 0) withdraw(packFor(Stop.FI_ROPES), ItemID.ROPE, stored);
			int ropesToBuy = 9 - stored;
			if (ropesToBuy > 0)
			{
				int price = 15 * ropesToBuy;
				withdrawCombatStock(ItemID.COINS, price);
				client.bankOpen = false;
				ferryToFremennikIsland(FremennikIslesProgress.MARIA_MAINLAND);
				client.position = Stop.DS_NED.destination;
				consume(ItemID.COINS, price);
				for (int rope = 0; rope < ropesToBuy; rope++) receiveGhostItem(ItemID.ROPE);
				ferryToFremennikIsland(FremennikIslesProgress.NEITIZNOT_DOCK);
			}
			visitMidCheckpoint(Stop.FI_ROPES);
			assertEquals(9, quantity(ItemID.ROPE)); // The extra rope is for the later shield.
			when(client.client.getVarbitValue(stage)).thenReturn(110);
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			withdrawCombatStock(ItemID.RUNE_AXE, 1);
			withdrawCombatStock(ItemID.KNIFE, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(2342, 3824, 0);
			assertTrue(client.client.getBoostedSkillLevel(Skill.WOODCUTTING) >= 56);
			for (int log = 0; log < 8; log++) receiveGhostItem(ItemID.ARCTIC_PINE_LOG);
			visitMidCheckpoint(Stop.FI_SPLIT);
			consume(ItemID.ARCTIC_PINE_LOG, 4);
			for (int log = 0; log < 4; log++) receiveGhostItem(ItemID.ARCTIC_PINE_SPLIT);
			assertMidCheckpoint(Stop.FI_SPLIT);
			consume(ItemID.ARCTIC_PINE_LOG, 4);
			for (int log = 0; log < 4; log++) receiveGhostItem(ItemID.ARCTIC_PINE_SPLIT);
			visitMidCheckpoint(Stop.FI_LOGS);
			assertEquals(8, quantity(ItemID.ARCTIC_PINE_SPLIT));
			when(client.client.getVarbitValue(stage)).thenReturn(130);
			visitMidCheckpoint(Stop.FI_BRIEF);
			when(client.client.getVarbitValue(stage)).thenReturn(140);
			assertEquals(8, midRegionalRoute().fremennikIsles.splitLogsNeeded(140));
			visitMidCheckpoint(Stop.FI_BRIDGE_W);
			assertTrue(client.client.getBoostedSkillLevel(Skill.CONSTRUCTION) >= 20);
			assertEquals(1, quantity(ItemID.KNIFE));
			consume(ItemID.ROPE, 4);
			consume(ItemID.ARCTIC_PINE_SPLIT, 4);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FRIS_M_B3)).thenReturn(1);
			assertEquals(4, midRegionalRoute().fremennikIsles.splitLogsNeeded(140));
			visitMidCheckpoint(Stop.FI_BRIDGE_E);
			consume(ItemID.ROPE, 4);
			consume(ItemID.ARCTIC_PINE_SPLIT, 4);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FRIS_M_B4)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(150);
			visitMidCheckpoint(Stop.FI_BRIDGE_REPORT);
			inventory.merge(ItemID.COINS, 1_500, Integer::sum);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(160);
			assertMidCheckpoint(Stop.FI_TAX_START);
		}

		void collectTheJatizsoTaxes()
		{
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_ISLES.getId();
			ferryToFremennikIsland(FremennikIslesProgress.JATIZSO_DOCK);
			visitMidCheckpoint(Stop.FI_TAX_START);
			assertTrue(freeSlots() > 0);
			receiveGhostItem(ItemID.FRISD_TAXBAG_EMPTY);
			when(client.client.getVarbitValue(stage)).thenReturn(200);
			var windowTax = List.of(Map.entry(Stop.FI_TAX_HRING, VarbitID.FRISD_OREMERCHANT_TAXCOLLECTED),
				Map.entry(Stop.FI_TAX_SKULI, VarbitID.FRISD_WEAPONMERCHANT_TAXCOLLECTED),
				Map.entry(Stop.FI_TAX_KEEPA, VarbitID.FRISD_COOK_TAXCOLLECTED),
				Map.entry(Stop.FI_TAX_VANLIGGA, VarbitID.FRISD_PUB_TAXCOLLECTED));
			completeTaxRound(windowTax, Stop.FI_TAX_REPORT);
			for (var tax : windowTax) when(client.client.getVarbitValue(tax.getValue())).thenReturn(0);
			when(client.client.getVarbitValue(stage)).thenReturn(210);
			receiveGhostItem(ItemID.FRISD_TAXBAG_EMPTY);
			var beardTax = List.of(Map.entry(Stop.FI_BEARD_RAUM, VarbitID.FRISD_ARMOURMERCHANT_TAXCOLLECTED),
				Map.entry(Stop.FI_BEARD_HRING, VarbitID.FRISD_OREMERCHANT_TAXCOLLECTED),
				Map.entry(Stop.FI_BEARD_SKULI, VarbitID.FRISD_WEAPONMERCHANT_TAXCOLLECTED),
				Map.entry(Stop.FI_BEARD_KEEPA, VarbitID.FRISD_COOK_TAXCOLLECTED),
				Map.entry(Stop.FI_BEARD_FLOSI, VarbitID.FRISD_FISHMONGER_TAXCOLLECTED));
			completeTaxRound(beardTax, Stop.FI_BEARD_REPORT);
			when(client.client.getVarbitValue(stage)).thenReturn(230);
			assertMidCheckpoint(Stop.FI_OUTFIT);
			openBankAt(FremennikIslesProgress.JATIZSO_BANK);
			assertMidCheckpoint(Stop.FI_SLUG_TWO);
		}

		private void completeTaxRound(List<Map.Entry<Stop, Integer>> visits, Stop report)
		{
			int bag = ItemID.FRISD_TAXBAG_EMPTY;
			int coins = quantity(ItemID.COINS);
			for (int index = 0; index < visits.size(); index++)
			{
				var visit = visits.get(account.isIronman() ? visits.size() - 1 - index : index);
				var checkpoint = visit.getKey();
				var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
				assertTrue(plan.chains.stream().anyMatch(chain -> chain.contains(checkpoint)));
				assertTrue(packFor(checkpoint).entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.KEEP
					&& FremennikIslesProgress.TAX_BAGS.contains(entry.getItemId())));
				client.position = checkpoint.destination;
				when(client.client.getVarbitValue(visit.getValue())).thenReturn(1);
				assertFalse(midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of()).chains.stream()
					.anyMatch(chain -> chain.contains(checkpoint)));
				consume(bag, 1);
				bag = FremennikIslesProgress.TAX_BAGS.get(Math.min(index + 1, FremennikIslesProgress.TAX_BAGS.size() - 1));
				receiveGhostItem(bag);
			}
			assertEquals(coins, quantity(ItemID.COINS)); // Taxes belong to Gjuki and never become spendable route funds.
			visitMidCheckpoint(report);
			consume(bag, 1);
			updateBag();
		}

		void deliverTheFremennikDecree()
		{
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_ISLES.getId();
			openBankAt(FremennikIslesProgress.JATIZSO_BANK);
			depositExcept(Set.of());
			// An interleaved combat trip can leave a weapon equipped between the two performances.
			depositWornEquipment();
			for (int piece : FremennikIslesProgress.JESTER)
			{
				withdraw(packFor(Stop.FI_SLUG_TWO), piece, 1);
				equipGhostItem(piece);
			}
			client.bankOpen = false;
			ferryToFremennikIsland(FremennikIslesProgress.NEITIZNOT_DOCK);
			visitMidCheckpoint(Stop.FI_SLUG_TWO);
			when(client.client.getVarbitValue(stage)).thenReturn(235);
			visitMidCheckpoint(Stop.FI_SPY_TWO);
			assertEquals(FremennikIslesProgress.JESTER.size(), client.worn.length);
			when(client.client.getVarbitValue(stage)).thenReturn(240);
			visitMidCheckpoint(Stop.FI_REPORT_TWO);
			inventory.merge(ItemID.COINS, 2_500, Integer::sum);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(260);
			ferryToFremennikIsland(FremennikIslesProgress.JATIZSO_DOCK);
			visitMidCheckpoint(Stop.FI_DECREE);
			receiveGhostItem(ItemID.FRISD_RECIEPT);
			when(client.client.getVarbitValue(stage)).thenReturn(270);
			ferryToFremennikIsland(FremennikIslesProgress.NEITIZNOT_DOCK);
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositWornEquipment();
			client.bankOpen = false;
			visitMidCheckpoint(Stop.FI_DELIVER_DECREE);
			consume(ItemID.FRISD_RECIEPT, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(275);
			visitMidCheckpoint(Stop.FI_RITES);
			when(client.client.getVarbitValue(stage)).thenReturn(280);
			assertMidCheckpoint(Stop.FI_HIDES);
		}

		void prepareTheNeitiznotArmour()
		{
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_ISLES.getId();
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositExcept(Set.of());
			withdrawCombatStock(ItemID.RUNE_SWORD, 1);
			equipGhostItem(ItemID.RUNE_SWORD);
			withdrawCombatStock(ItemID.COINS, 18);
			client.bankOpen = false;
			client.position = new WorldPoint(2328, 3805, 0); // Jofridr's supplies.
			consume(ItemID.COINS, 3);
			receiveGhostItem(ItemID.NEEDLE);
			receiveGhostItem(ItemID.THREAD);
			receiveGhostItem(ItemID.THREAD);
			client.position = new WorldPoint(2324, 3790, 0);
			assertTrue(wearing(ItemID.RUNE_SWORD));
			for (int yak = 0; yak < 3; yak++) receiveGhostItem(ItemID.YAK_HIDE);
			visitMidCheckpoint(Stop.FI_HIDES);
			for (int hide = 0; hide < 3; hide++)
			{
				consume(ItemID.COINS, 5);
				consume(ItemID.YAK_HIDE, 1);
				receiveGhostItem(ItemID.YAK_HIDE_CURED);
			}
			assertTrue(client.client.getBoostedSkillLevel(Skill.CRAFTING) >= 46);
			consume(ItemID.YAK_HIDE_CURED, 2);
			consume(ItemID.THREAD, 1);
			receiveGhostItem(ItemID.YAK_HIDE_ARMOUR_BODY);
			equipGhostItem(ItemID.YAK_HIDE_ARMOUR_BODY);
			consume(ItemID.YAK_HIDE_CURED, 1);
			consume(ItemID.THREAD, 1);
			receiveGhostItem(ItemID.YAK_HIDE_ARMOUR_GREAVES);
			equipGhostItem(ItemID.YAK_HIDE_ARMOUR_GREAVES);
			visitMidCheckpoint(Stop.FI_ARMOUR);
			when(client.client.getVarbitValue(stage)).thenReturn(290);

			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			withdrawCombatStock(ItemID.RUNE_AXE, 1);
			withdrawCombatStock(ItemID.HAMMER, 1);
			withdrawCombatStock(ItemID.ROPE, 1);
			int bronzeNails = ItemID.NAILS_BRONZE;
			if (bankStock.getOrDefault(bronzeNails, 0) == 0)
			{
				withdrawCombatStock(pickaxe, 1);
				client.bankOpen = false;
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 1);
				assertTrue(client.client.getBoostedSkillLevel(Skill.SMITHING) >= 4);
				client.position = new WorldPoint(2378, 10221, 0);
				receiveGhostItem(ItemID.COPPER_ORE);
				receiveGhostItem(ItemID.TIN_ORE);
				client.position = new WorldPoint(2345, 3808, 0); // Neitiznot's furnace.
				consume(ItemID.COPPER_ORE, 1);
				consume(ItemID.TIN_ORE, 1);
				receiveGhostItem(ItemID.BRONZE_BAR);
				ferryToFremennikIsland(FremennikIslesProgress.MORD_MAINLAND);
				client.position = new WorldPoint(2659, 3671, 0); // The Rellekka smithy.
				consume(ItemID.BRONZE_BAR, 1);
				for (int nail = 0; nail < 15; nail++) receiveGhostItem(bronzeNails);
				ferryToFremennikIsland(FremennikIslesProgress.NEITIZNOT_DOCK);
			}
			else
			{
				withdrawCombatStock(bronzeNails, 1);
			}
			client.bankOpen = false;
			client.position = new WorldPoint(2342, 3824, 0);
			assertTrue(client.client.getBoostedSkillLevel(Skill.WOODCUTTING) >= 56);
			receiveGhostItem(ItemID.ARCTIC_PINE_LOG);
			receiveGhostItem(ItemID.ARCTIC_PINE_LOG);
			visitMidCheckpoint(Stop.FI_MAKE_SHIELD);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.ARCTIC_PINE_LOG, 2);
			consume(ItemID.ROPE, 1);
			consume(bronzeNails, 1);
			receiveGhostItem(ItemID.FREMMENIK_ROUND_SHIELD);
			equipGhostItem(ItemID.FREMMENIK_ROUND_SHIELD);
			visitMidCheckpoint(Stop.FI_SHIELD);
			when(client.client.getVarbitValue(stage)).thenReturn(300);
			assertMidCheckpoint(Stop.FI_CAVE);
		}

		void defeatTheIceTrollKing()
		{
			var quest = QuestHelperQuest.THE_FREMENNIK_ISLES;
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_ISLES.getId();
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositExcept(Set.of());
			withdrawCombatStock(ItemID.ECTOPHIAL, 1);
			int food = prepareCombatFood(9);
			client.bankOpen = false;
			if (FremennikIslesProgress.side(client.position) != FremennikIslesProgress.Side.NEITIZNOT)
			{
				ferryToFremennikIsland(FremennikIslesProgress.NEITIZNOT_DOCK);
			}
			visitMidCheckpoint(Stop.FI_CAVE);
			assertTrue(wearing(ItemID.FREMMENIK_ROUND_SHIELD));
			assertTrue(wearing(ItemID.YAK_HIDE_ARMOUR_BODY));
			assertTrue(wearing(ItemID.YAK_HIDE_ARMOUR_GREAVES));
			assertTrue(wearing(ItemID.RUNE_SWORD));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			client.position = new WorldPoint(2385, 10274, 1);
			when(client.client.getVarbitValue(stage)).thenReturn(310);
			when(client.client.getVarbitValue(VarbitID.FRIS_TASK)).thenReturn(10);
			assertMidCheckpoint(Stop.FI_TROLLS);
			assertTrue(freeSlots() >= 10);
			for (int count = 0; count < 8; count++) receiveGhostItem(ItemID.TUNA);
			receiveGhostItem(ItemID._3DOSEPRAYERRESTORE);
			receiveGhostItem(ItemID._3DOSEPRAYERRESTORE);
			for (int trollsLeft = 9; trollsLeft >= 0; trollsLeft--)
			{
				assertMidCheckpoint(Stop.FI_TROLLS);
				if (trollsLeft % 2 == 0) consume(food, 1);
				when(client.client.getVarbitValue(VarbitID.FRIS_TASK)).thenReturn(trollsLeft);
			}
			consume(ItemID._3DOSEPRAYERRESTORE, 1);
			receiveGhostItem(ItemID._2DOSEPRAYERRESTORE);
			visitMidCheckpoint(Stop.FI_KING);
			consume(ItemID.TUNA, account.isIronman() ? 7 : 6);
			consume(ItemID._3DOSEPRAYERRESTORE, 1);
			receiveGhostItem(ItemID._2DOSEPRAYERRESTORE);
			when(client.client.getVarbitValue(stage)).thenReturn(320);
			visitMidCheckpoint(Stop.FI_HEAD);
			receiveGhostItem(ItemID.FRISR_TROLLKINGHEAD);
			when(client.client.getVarbitValue(stage)).thenReturn(325);
			visitMidCheckpoint(Stop.FI_HEAD_REPORT);
			consume(ItemID.FRISR_TROLLKINGHEAD, 1);
			receiveGhostItem(ItemID.FRIS_KINGLY_HELM);
			when(client.client.getVarbitValue(stage)).thenReturn(330);
			visitMidCheckpoint(Stop.FI_FINISH);
			int strength = client.observedXp(Skill.STRENGTH);
			int defence = client.observedXp(Skill.DEFENCE);
			client.xp.put(Skill.STRENGTH, strength + 10_000);
			when(client.client.getVarbitValue(stage)).thenReturn(331);
			assertMidCheckpoint(Stop.FI_FINISH);
			var secondChoice = account.isIronman() ? Skill.STRENGTH : Skill.DEFENCE;
			client.xp.put(secondChoice, client.observedXp(secondChoice) + 10_000);
			when(client.client.getVarbitValue(stage)).thenReturn(332);
			assertEquals(strength + (account.isIronman() ? 20_000 : 10_000), client.observedXp(Skill.STRENGTH));
			assertEquals(defence + (account.isIronman() ? 0 : 10_000), client.observedXp(Skill.DEFENCE));
			assertEquals(1, quantity(ItemID.FRIS_KINGLY_HELM));
			// The fixture records the final dialogue after the two separately observed XP choices.
			claimReviewedRewards(quest, 1, Map.of(Skill.CONSTRUCTION, 5_000, Skill.CRAFTING, 5_000, Skill.WOODCUTTING, 10_000));
		}

		private int exilesWeapon()
		{
			return wearing(ItemID.RUNE_SWORD) || bankStock.containsKey(ItemID.RUNE_SWORD)
				? ItemID.RUNE_SWORD : ItemID.BLISTERWOOD_FLAIL;
		}

		void investigateTheRellekkaSandpit()
		{
			var quest = QuestHelperQuest.THE_FREMENNIK_EXILES;
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_EXILES.getId();
			assertReviewedQuestStart(quest);
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			int mirror = ItemID.SLAYER_MIRROR_SHIELD;
			int cost = bankStock.getOrDefault(mirror, 0) == 0 ? 5_000 : 0;
			withdrawCombatStock(ItemID.COINS, 650 + cost);
			int weapon = exilesWeapon();
			withdrawCombatStock(weapon, 1);
			equipGhostItem(weapon);
			if (cost == 0)
			{
				withdrawCombatStock(mirror, 1);
			}
			else
			{
				client.bankOpen = false;
				ferryToFremennikIsland(FremennikIslesProgress.MORD_MAINLAND);
				client.position = new WorldPoint(2931, 3536, 0); // Turael sells the mirror shield outside the Fremennik lands.
				consume(ItemID.COINS, cost);
				receiveGhostItem(mirror);
			}
			assertTrue(client.client.getRealSkillLevel(Skill.DEFENCE) >= 20);
			assertTrue(client.client.getRealSkillLevel(Skill.SLAYER) >= 25);
			equipGhostItem(mirror);
			client.bankOpen = false;
			ferryToFremennikIsland(FremennikIslesProgress.MORD_MAINLAND);
			visitMidCheckpoint(Stop.FX_KEGS);
			consume(ItemID.COINS, 650);
			receiveGhostItem(ItemID.KEG_OF_BEER);
			receiveGhostItem(ItemID.KEG_OF_BEER);
			visitMidCheckpoint(Stop.FX_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.FX_FREY);
			when(client.client.getVarbitValue(stage)).thenReturn(15);
			visitMidCheckpoint(Stop.FX_YOUNG);
			assertTrue(wearing(mirror));
			assertTrue(wearing(weapon));
			when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_YOUNGLING_KILLED)).thenReturn(1);
			visitMidCheckpoint(Stop.FX_LETTER);
			receiveGhostItem(ItemID.VIKINGEXILE_LETTER);
			assertMidCheckpoint(Stop.FX_LETTER);
			when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_LETTER_READ)).thenReturn(1);
			consume(ItemID.VIKINGEXILE_LETTER, 1);
			receiveGhostItem(ItemID.VIKINGEXILE_LETTERREADONLY);
			visitMidCheckpoint(Stop.FX_FANG);
			receiveGhostItem(ItemID.VIKINGEXILE_FANG);
			visitMidCheckpoint(Stop.FX_GLAND);
			receiveGhostItem(ItemID.VIKINGEXILE_GLAND);
			visitMidCheckpoint(Stop.FX_EVIDENCE);
			for (int evidence : List.of(ItemID.VIKINGEXILE_LETTERREADONLY, ItemID.VIKINGEXILE_FANG, ItemID.VIKINGEXILE_GLAND))
				consume(evidence, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(20);
			visitMidCheckpoint(Stop.FX_BRUNDT);
			when(client.client.getVarbitValue(stage)).thenReturn(35);
			visitMidCheckpoint(Stop.FX_EXILE);
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			for (int part : List.of(VarbitID.VIKINGEXILE_SHIELD_INFO, VarbitID.VIKINGEXILE_GLASS_INFO,
				VarbitID.VIKINGEXILE_SIGIL_INFO, VarbitID.VIKINGEXILE_ROCK_INFO))
			{
				assertMidCheckpoint(Stop.FX_EXILE);
				when(client.client.getVarbitValue(part)).thenReturn(1);
			}
			var next = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			assertTrue(next.chains.stream().anyMatch(chain -> chain.contains(Stop.FX_SHIELD)));
			assertTrue(next.chains.stream().anyMatch(chain -> chain.contains(Stop.FX_GLASS)));
			assertTrue(next.chains.stream().anyMatch(chain -> chain.contains(Stop.FX_ORE)));
			assertTrue(next.chains.stream().anyMatch(chain -> chain.contains(Stop.FX_GEYSER)));
		}

		void collectExilesLunarMaterials()
		{
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.KEG_OF_BEER));
			int pickaxe = bankStock.containsKey(this.pickaxe) ? this.pickaxe : ItemID.BRONZE_PICKAXE;
			withdrawCombatStock(pickaxe, 1);
			withdrawCombatStock(ItemID.HAMMER, 1);
			if (bankStock.getOrDefault(ItemID.MOLTEN_GLASS, 0) > 0)
			{
				withdrawCombatStock(ItemID.MOLTEN_GLASS, 1);
			}
			else
			{
				withdrawCombatStock(ItemID.COINS, 10);
				client.bankOpen = false;
				client.position = new WorldPoint(2674, 3144, 0); // The Port Khazard charter trader sells sand and soda ash.
				consume(ItemID.COINS, 10);
				receiveGhostItem(ItemID.BUCKET_SAND);
				receiveGhostItem(ItemID.SODA_ASH);
				client.position = new WorldPoint(2614, 3326, 0);
				consume(ItemID.BUCKET_SAND, 1);
				consume(ItemID.SODA_ASH, 1);
				receiveGhostItem(ItemID.MOLTEN_GLASS);
				openBankAt(EAST_ARDOUGNE_BANK);
			}
			int seal = ItemID.LUNAR_SEAL_OF_PASSAGE;
			if (bankStock.getOrDefault(seal, 0) > 0)
			{
				withdrawCombatStock(seal, 1);
			}
			else
			{
				client.bankOpen = false;
				visitExilesComponent(Stop.FX_SEAL);
				receiveGhostItem(seal);
				openBankAt(EAST_ARDOUGNE_BANK);
			}
			int storedAstrals = Math.min(100, bankStock.getOrDefault(ItemID.ASTRALRUNE, 0));
			if (storedAstrals > 0) withdrawCombatStock(ItemID.ASTRALRUNE, storedAstrals);
			client.bankOpen = false;
			sailFromRellekka();
			visitExilesComponent(Stop.FX_GLASS);
			consume(ItemID.MOLTEN_GLASS, 1);
			receiveGhostItem(ItemID.VIKINGEXILE_LUNARGLASS_IMBUED);
			int missing = 100 - quantity(ItemID.ASTRALRUNE);
			if (missing > 0)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.RUNECRAFT) >= 40);
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 30);
				for (int left = missing; left > 0; )
				{
					returnFromLunarIsle();
					client.position = VARROCK_MAGE;
					client.position = new WorldPoint(2906, 4810, 0); // Aubury's essence mine.
					int batch = Math.min(left, freeSlots() - 1);
					assertTrue(batch > 0 && quantity(pickaxe) > 0);
					for (int count = 0; count < batch; count++) receiveGhostItem(ItemID.BLANKRUNE_HIGH);
					client.position = VARROCK_MAGE; // Use the mine portal before returning to Lokar's boat.
					sailFromRellekka();
					client.position = Stop.FX_ALTAR.destination;
					consume(ItemID.BLANKRUNE_HIGH, batch);
					int made = batch * (client.client.getRealSkillLevel(Skill.RUNECRAFT) >= 82 ? 2 : 1);
					inventory.merge(ItemID.ASTRALRUNE, made, Integer::sum);
					updateBag();
					left -= made;
				}
			}
			visitExilesComponent(Stop.FX_ALTAR);
			assertTrue(quantity(ItemID.ASTRALRUNE) >= 100);
			consume(ItemID.VIKINGEXILE_LUNARGLASS_IMBUED, 1);
			consume(ItemID.ASTRALRUNE, 100);
			receiveGhostItem(ItemID.VIKINGEXILE_LUNARGLASS_ENCHANTED);
			visitExilesComponent(Stop.FX_ORE);
			client.position = new WorldPoint(2142, 9944, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 60);
			for (int ore = 0; ore < 3; ore++) receiveGhostItem(ItemID.QUEST_LUNAR_MAGIC_ORE);
			client.position = Stop.FX_ORE.destination;
			returnFromLunarIsle();
			visitExilesComponent(Stop.FX_BAR);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 60);
			consume(ItemID.QUEST_LUNAR_MAGIC_ORE, 3);
			for (int bar = 0; bar < 3; bar++) receiveGhostItem(ItemID.QUEST_LUNAR_MAGIC_BAR);
			visitExilesComponent(Stop.FX_SIGIL);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.QUEST_LUNAR_MAGIC_BAR, 3);
			receiveGhostItem(ItemID.VIKINGEXILE_V_SIGIL_UNENCHANTED);
			visitExilesComponent(Stop.FX_BLESS);
			consume(ItemID.VIKINGEXILE_V_SIGIL_UNENCHANTED, 1);
			receiveGhostItem(ItemID.VIKINGEXILE_V_SIGIL_ENCHANTED);
			var remaining = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			assertTrue(remaining.chains.stream().flatMap(List::stream).noneMatch(stop -> List.of(Stop.FX_GLASS, Stop.FX_BLESS).contains(stop)));
		}

		private void returnFromLunarIsle()
		{
			var access = observedTravel();
			var captain = CheckpointPlanner.travelLeg(client.position, LunarTravel.RELLEKKA, access);
			assertNotNull(captain);
			assertEquals(LunarTravel.CAPTAIN, captain.arrival);
			var lokar = CheckpointPlanner.travelLeg(captain.arrival, LunarTravel.RELLEKKA, access);
			assertNotNull(lokar);
			assertEquals(LunarTravel.RELLEKKA, lokar.arrival);
			client.position = lokar.arrival;
		}

		void restoreVsShield()
		{
			openBankAt(EAST_ARDOUGNE_BANK);
			var parts = Set.of(ItemID.KEG_OF_BEER, ItemID.VIKINGEXILE_LUNARGLASS_ENCHANTED,
				ItemID.VIKINGEXILE_V_SIGIL_ENCHANTED);
			depositExcept(parts);
			int pipe = ItemID.GLASSBLOWINGPIPE;
			if (bankStock.getOrDefault(pipe, 0) > 0) withdrawCombatStock(pipe, 1);
			int weapon = exilesWeapon();
			assertTrue(wearing(weapon));
			int rod = ItemID.FISHING_ROD;
			if (bankStock.getOrDefault(rod, 0) > 0)
			{
				withdrawCombatStock(rod, 1);
			}
			else
			{
				withdrawCombatStock(ItemID.COINS, 5);
				client.bankOpen = false;
				client.position = new WorldPoint(3012, 3222, 0); // Gerrant's fishing shop in Port Sarim.
				consume(ItemID.COINS, 5);
				receiveGhostItem(rod);
				openBankAt(EAST_ARDOUGNE_BANK);
			}
			if (quantity(pipe) == 0)
			{
				withdrawCombatStock(ItemID.COINS, 5);
				client.bankOpen = false;
				client.position = new WorldPoint(2674, 3144, 0); // The Port Khazard charter trader also sells pipes.
				consume(ItemID.COINS, 5);
				receiveGhostItem(pipe);
				openBankAt(EAST_ARDOUGNE_BANK);
			}
			int gloves = ItemID.ICE_GLOVES;
			if (bankStock.getOrDefault(gloves, 0) > 0)
			{
				withdrawCombatStock(gloves, 1);
			}
			else
			{
				withdrawCombatStock(bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE, 1);
				client.bankOpen = false;
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 50);
				assertTrue(wearing(weapon));
				client.position = new WorldPoint(2865, 9948, 0); // The Ice Queen under White Wolf Mountain.
				receiveGhostItem(gloves);
			}
			equipGhostItem(gloves);
			client.bankOpen = false;
			visitExilesComponent(Stop.FX_SHIELD);
			assertTrue(wearing(weapon));
			receiveGhostItem(ItemID.VIKING_SHIELD); // One possible observed Rellekka guard drop.
			assertFalse(inventory.containsKey(ItemID.VIKINGEXILE_V_SHIELD));
			int rock = ItemID.VT_USELESS_ROCK;
			assertEquals(2, journal.get(QuestHelperQuest.THE_FREMENNIK_TRIALS.getId()));
			client.position = new WorldPoint(2658, 3660, 0); // Ask Askeladden for a replacement pet rock.
			receiveGhostItem(rock);
			visitExilesComponent(Stop.FX_GEYSER);
			assertEquals(1, quantity(rock));
			when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_INFO)).thenReturn(2);
			visitExilesComponent(Stop.FX_PEER);
			when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_INFO)).thenReturn(3);
			visitExilesComponent(Stop.FX_SOAK);
			consume(rock, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_GONE)).thenReturn(1);
			visitExilesComponent(Stop.FX_FISH);
			assertTrue(wearing(gloves));
			assertEquals(1, quantity(rod));
			receiveGhostItem(ItemID.VIKINGEXILE_POLISHING_ROCK);
			when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_ROCK_GONE)).thenReturn(0);
			visitMidCheckpoint(Stop.FX_COMBINE);
			assertEquals(1, quantity(pipe));
			for (int part : List.of(ItemID.VIKING_SHIELD, ItemID.VIKINGEXILE_LUNARGLASS_ENCHANTED,
				ItemID.VIKINGEXILE_V_SIGIL_ENCHANTED, ItemID.VIKINGEXILE_POLISHING_ROCK))
			{
				consume(part, 1);
			}
			receiveGhostItem(rock);
			receiveGhostItem(ItemID.VIKINGEXILE_V_SHIELD);
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_EXILES.getId();
			visitMidCheckpoint(Stop.FX_REPORT);
			when(client.client.getVarbitValue(stage)).thenReturn(55);
			visitMidCheckpoint(Stop.FX_TOAST);
			consume(ItemID.KEG_OF_BEER, 2);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(70);
			assertMidCheckpoint(Stop.FX_LONGHALL);
		}

		void defendRellekkaAndDefeatTheJormungand()
		{
			var quest = QuestHelperQuest.THE_FREMENNIK_EXILES;
			int stage = QuestVarbits.QUEST_THE_FREMENNIK_EXILES.getId();
			int shield = ItemID.VIKINGEXILE_V_SHIELD;
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(shield));
			depositWornEquipment();
			int weapon = exilesWeapon();
			withdrawCombatStock(weapon, 1);
			equipGhostItem(weapon);
			equipGhostItem(shield);
			int potion = bankStock.getOrDefault(ItemID._2DOSEPRAYERRESTORE, 0) >= 2
				? ItemID._2DOSEPRAYERRESTORE : ItemID._1DOSEPRAYERRESTORE;
			withdrawCombatStock(potion, 2);
			int food = ItemID.SWORDFISH;
			if (bankStock.getOrDefault(food, 0) >= 19) withdrawCombatStock(food, 19);
			else food = prepareCombatFood(19);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.FX_LONGHALL);
			assertTrue(wearing(shield) && wearing(weapon));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 37);
			client.position = new WorldPoint(2644, 3677, 0);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			when(client.client.getVarbitValue(stage)).thenReturn(77);
			int defencePoints = 0;
			int monsters = account.isIronman() ? 6 : 8;
			for (int i = 0; i < monsters; i++)
			{
				assertMidCheckpoint(Stop.FX_DEFEND);
				defencePoints += 3; // A monstrous basilisk counts for three.
				when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_BASILISK_KILLS)).thenReturn(defencePoints);
				if (i % 2 == 0) consume(food, 1);
			}
			while (defencePoints < 30)
			{
				assertMidCheckpoint(Stop.FX_DEFEND);
				when(client.client.getVarbitValue(VarbitID.VIKINGEXILE_BASILISK_KILLS)).thenReturn(++defencePoints);
			}
			assertMidCheckpoint(Stop.FX_DEFEND);
			var defended = packFor(Stop.FX_DEFEND);
			assertTrue(defended.instructions.stream().anyMatch(line -> line.contains("Speak to Brundt")));
			when(client.client.isInInstancedRegion()).thenReturn(false);
			when(client.client.getVarbitValue(stage)).thenReturn(85);
			visitMidCheckpoint(Stop.FX_SAIL);
			client.position = new WorldPoint(2468, 3992, 0);
			visitMidCheckpoint(Stop.FX_ISLE);
			when(client.client.getVarbitValue(stage)).thenReturn(90);
			visitMidCheckpoint(Stop.FX_PUZZLE);
			// A wrong arrangement leaves the puzzle active. The game advances only on a solved lock.
			assertMidCheckpoint(Stop.FX_PUZZLE);
			when(client.client.getVarbitValue(stage)).thenReturn(95);
			visitMidCheckpoint(Stop.FX_ENTER);
			client.position = new WorldPoint(2457, 10384, 0);
			when(client.client.isInInstancedRegion()).thenReturn(true);
			assertMidCheckpoint(Stop.FX_TYPHOR);
			assertTrue(wearing(shield));
			consume(food, account.isIronman() ? 5 : 6);
			consume(potion, 1);
			if (potion == ItemID._2DOSEPRAYERRESTORE) receiveGhostItem(ItemID._1DOSEPRAYERRESTORE);
			when(client.client.getVarbitValue(stage)).thenReturn(105);
			assertMidCheckpoint(Stop.FX_JORM);
			assertTrue(wearing(shield));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 37);
			consume(food, 8);
			consume(potion, 1);
			if (potion == ItemID._2DOSEPRAYERRESTORE) receiveGhostItem(ItemID._1DOSEPRAYERRESTORE);
			when(client.client.getVarbitValue(stage)).thenReturn(115);
			assertMidCheckpoint(Stop.FX_FINALE);
			assertEquals(0, journal.get(quest.getId()));
			client.position = new WorldPoint(2658, 3669, 0);
			when(client.client.isInInstancedRegion()).thenReturn(false);
			when(client.client.getVarbitValue(stage)).thenReturn(120);
			visitMidCheckpoint(Stop.FX_FINISH);
			claimReviewedRewards(quest, 2, Map.of(Skill.CRAFTING, 50_000, Skill.SLAYER, 50_000, Skill.RUNECRAFT, 30_000));
		}

		void recoverSvensParchment()
		{
			var quest = QuestHelperQuest.OLAFS_QUEST;
			int stage = QuestVarbits.QUEST_OLAFS_QUEST.getId();
			assertReviewedQuestStart(quest);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			for (int item : List.of(ItemID.RUNE_AXE, ItemID.TINDERBOX, ItemID.SPADE))
				withdrawCombatStock(item, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.OL_START);
			assertEquals(1, journal.getOrDefault(quest.getId(), 1));
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.OL_LOG);
			assertTrue(client.client.getBoostedSkillLevel(Skill.WOODCUTTING) >= 50);
			assertEquals(1, quantity(ItemID.RUNE_AXE));
			receiveGhostItem(ItemID.OLAF_WINDSWEPT_LOGS);
			visitMidCheckpoint(Stop.OL_CARVE);
			consume(ItemID.OLAF_WINDSWEPT_LOGS, 1);
			receiveGhostItem(ItemID.OLAF_WOODCARVINGA);
			receiveGhostItem(ItemID.OLAF_WOODCARVINGB);
			when(client.client.getVarbitValue(stage)).thenReturn(20);
			visitMidCheckpoint(Stop.OL_INGRID);
			consume(ItemID.OLAF_WOODCARVINGA, 1);
			receiveGhostItem(ItemID.BREAD);
			when(client.client.getVarbitValue(VarbitID.OLAF_INGRID_QUEST)).thenReturn(1);
			visitMidCheckpoint(Stop.OL_VOLF);
			consume(ItemID.OLAF_WOODCARVINGB, 1);
			receiveGhostItem(ItemID.SHARK);
			when(client.client.getVarbitValue(VarbitID.OLAF_VOLF_QUEST)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(30);
			visitMidCheckpoint(Stop.OL_REPORT);
			receiveGhostItem(ItemID.OLAF_WOODPLANK);
			when(client.client.getVarbitValue(stage)).thenReturn(40);
			visitMidCheckpoint(Stop.OL_FIRE);
			assertTrue(client.client.getBoostedSkillLevel(Skill.FIREMAKING) >= 40);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			consume(ItemID.OLAF_WOODPLANK, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			visitMidCheckpoint(Stop.OL_MAP);
			if (account.isIronman()) consume(ItemID.BREAD, 1);
			receiveGhostItem(ItemID.OLAF_TREASUREMAP);
			when(client.client.getVarbitValue(stage)).thenReturn(60);
			visitMidCheckpoint(Stop.OL_ENTER);
			assertEquals(1, quantity(ItemID.SPADE));
			client.position = new WorldPoint(2697, 10119, 0);
			visitMidCheckpoint(Stop.OL_KEY);
			assertTrue(wearing(ItemID.RUNE_SWORD));
			int key = ItemID.OLAF2_GATE_KEY_2;
			receiveGhostItem(key);
			visitMidCheckpoint(Stop.OL_WALL);
			when(client.client.getVarbitValue(VarbitID.OLAF2_GATE_COMPLETED)).thenReturn(1);
			client.position = new WorldPoint(2708, 10150, 0);
			int rope = ItemID.OLAF2_WALKWAY_REPAIR_ROPE;
			int barrel = ItemID.OLAF2_WALKWAY_REPAIR_BARREL_INV;
			visitMidCheckpoint(Stop.OL_SUPPLIES);
			assertTrue(freeSlots() >= 8);
			receiveGhostItem(barrel);
			for (int count = 0; count < 3; count++) receiveGhostItem(rope);
			assertMidCheckpoint(Stop.OL_SUPPLIES); // The other gap also needs a barrel and three ropes.
			receiveGhostItem(barrel);
			for (int count = 0; count < 3; count++) receiveGhostItem(rope);
			visitMidCheckpoint(Stop.OL_REPAIR_W);
			consume(barrel, 1);
			consume(rope, 3);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.OLAF2_WALKWAY_1)).thenReturn(1);
			visitMidCheckpoint(Stop.OL_REPAIR_E);
			consume(barrel, 1);
			consume(rope, 3);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.OLAF2_WALKWAY_2)).thenReturn(1);
			visitMidCheckpoint(Stop.OL_GATE);
			consume(key, 1);
			updateBag();
			if (account.isIronman())
			{
				client.position = new WorldPoint(2722, 3727, 0); // A fall washes the player out by Olaf.
				visitMidCheckpoint(Stop.OL_ENTER);
				client.position = new WorldPoint(2697, 10119, 0);
				visitMidCheckpoint(Stop.OL_KEY);
				receiveGhostItem(ItemID.OLAF2_GATE_KEY_4);
				visitMidCheckpoint(Stop.OL_WALL);
				client.position = new WorldPoint(2708, 10150, 0);
				visitMidCheckpoint(Stop.OL_GATE);
				consume(ItemID.OLAF2_GATE_KEY_4, 1);
				updateBag();
			}
			client.position = new WorldPoint(2727, 10168, 0);
			visitMidCheckpoint(Stop.OL_BOSS);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			assertTrue(wearing(ItemID.RUNE_SWORD));
			consume(ItemID.SHARK, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.OLAF2_KILLED_ULFRIC)).thenReturn(1);
			visitMidCheckpoint(Stop.OL_FINISH);
			assertTrue(freeSlots() >= 6);
			inventory.merge(ItemID.COINS, 20_000, Integer::sum);
			for (int ruby = 0; ruby < 4; ruby++) receiveGhostItem(ItemID.RUBY);
			receiveGhostItem(ItemID.OLAF2_ULFRIC_NOTE);
			claimReviewedRewards(quest, 1, Map.of(Skill.DEFENCE, 12_000));
		}

		private void visitExilesComponent(Stop checkpoint)
		{
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			assertTrue(plan.chains.stream().anyMatch(chain -> chain.contains(checkpoint)),
				() -> "The Exiles route is missing " + checkpoint + " at " + client.position + ": " + plan.blocked.get(checkpoint));
			client.position = checkpoint.destination;
		}

		private void ferryToFremennikIsland(WorldPoint destination)
		{
			while (FremennikIslesProgress.side(client.position) != FremennikIslesProgress.side(destination))
			{
				var ferry = FremennikIslesProgress.ferry(client.position, destination, true);
				assertNotNull(ferry);
				assertEquals(0, ferry.coins);
				client.position = ferry.departure;
				client.position = ferry.arrival;
			}
		}

		private void resetLibraryLights()
		{
			for (int id : libraryLights) when(client.client.getVarbitValue(id)).thenReturn(0);
			libraryLights.clear();
		}

		private void setLibraryLight(int id, int colour)
		{
			if (id == 0) return;
			libraryLights.add(id);
			when(client.client.getVarbitValue(id)).thenReturn(colour);
		}

		private void followLibraryBeam(Stop seal, List<Beam> layout, WorldPoint receiver, WorldPoint stairs)
		{
			for (int index = 0; index < layout.size(); index++)
			{
				var beam = layout.get(index);
				if (beam.pillar.getPlane() != client.position.getPlane())
				{
					assertEquals(1, Math.abs(client.position.getPlane() - beam.pillar.getPlane()));
					client.position = new WorldPoint(stairs.getX(), stairs.getY(), beam.pillar.getPlane());
				}
				client.position = beam.pillar;
				assertMidCheckpoint(seal);
				consume(beam.item, 1);
				updateBag();
				setLibraryLight(beam.flag, beam.colour);
				setLibraryLight(beam.splitFlag, beam.colour);
				var next = index + 1 < layout.size() ? layout.get(index + 1).pillar : receiver;
				assertEquals(beam.directionX, Integer.signum(next.getX() - beam.pillar.getX()));
				assertEquals(beam.directionY, Integer.signum(next.getY() - beam.pillar.getY()));
				assertEquals(beam.directionPlane, Integer.signum(next.getPlane() - beam.pillar.getPlane()));
			}
		}

		private static final class Beam
		{
			final WorldPoint pillar;
			final int directionX;
			final int directionY;
			final int directionPlane;
			final int item;
			final int flag;
			final int colour;
			final int splitFlag;

			Beam(WorldPoint pillar, int directionX, int directionY, int directionPlane, int item, int flag, int colour)
			{
				this(pillar, directionX, directionY, directionPlane, item, flag, colour, 0);
			}

			Beam(WorldPoint pillar, int directionX, int directionY, int directionPlane, int item, int flag, int colour, int splitFlag)
			{
				this.pillar = pillar;
				this.directionX = directionX;
				this.directionY = directionY;
				this.directionPlane = directionPlane;
				this.item = item;
				this.flag = flag;
				this.colour = colour;
				this.splitFlag = splitFlag;
			}
		}

		void completePandemoniumCourierTrip()
		{
			var quest = QuestHelperQuest.PANDEMONIUM;
			int previousXp = client.observedXp(Skill.SAILING);
			assertEquals(0, previousXp);
			openBankAt(new WorldPoint(3093, 3244, 0)); // The courier cannot take a crate while holding a weapon.
			depositExcept(Set.of());
			depositWornEquipment();
			client.bankOpen = false;
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.PAND_START);
			journal.put(quest.getId(), 0);
			advancePandemonium(4, Stop.PAND_BOARD);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
			advancePandemonium(6, Stop.PAND_BRIEF);
			advancePandemonium(8, Stop.PAND_HELM);
			when(client.client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_HELM_STATUS)).thenReturn(2);
			when(client.client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_BOAT_MOVE_MODE)).thenReturn(1);
			visitMidCheckpoint(Stop.PAND_WRECK);
			when(client.client.getVarbitValue(VarbitID.SAILING_INTRO_REACHED_WRECK)).thenReturn(1);
			advancePandemonium(12, Stop.PAND_WRECK_BRIEF);
			advancePandemonium(14, Stop.PAND_SALVAGE);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_HELM_STATUS)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_BOAT_MOVE_MODE)).thenReturn(0);
			client.position = PandemoniumProgress.PUB;
			advancePandemonium(16, Stop.PAND_STEVE);
			advancePandemonium(18, Stop.PAND_ANNE);
			advancePandemonium(20, Stop.PAND_RIBS);
			advancePandemonium(22, Stop.PAND_CUP);
			receiveGhostItem(ItemID.SAILING_INTRO_CUP);
			advancePandemonium(24, Stop.PAND_JIM);
			advancePandemonium(26, Stop.PAND_RAFT);
			consume(ItemID.SAILING_INTRO_CUP, 1);
			updateBag();
			advancePandemonium(28, Stop.PAND_BUILD);
			when(client.client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_SHIPYARD_MODE)).thenReturn(1);
			receiveGhostItem(ItemID.HAMMER);
			receiveGhostItem(ItemID.POH_SAW);
			when(client.client.getVarbitValue(VarbitID.SAILING_SIDEPANEL_SHIPYARD_MODE)).thenReturn(0);
			advancePandemonium(30, Stop.PAND_LOG);
			receiveGhostItem(ItemID.SAILING_LOG);
			advancePandemonium(32, Stop.PAND_JOB);
			advancePandemonium(34, Stop.PAND_RAFT_BOARD);
			setSailingBoat(true, Port.PANDEMONIUM);
			advancePandemonium(36, Stop.PAND_SAIL_SARIM);
			setSailingBoat(true, Port.PORT_SARIM);
			visitMidCheckpoint(Stop.PAND_SHORE_SARIM);
			setSailingBoat(false, Port.PORT_SARIM);
			visitMidCheckpoint(Stop.PAND_COLLECT);
			assertEquals(0, client.worn.length);
			when(client.client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_CARGO_TAKEN)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(1);
			advancePandemonium(38, Stop.PAND_LOAD);
			setSailingBoat(true, Port.PORT_SARIM);
			when(client.client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(0);
			advancePandemonium(40, Stop.PAND_SAIL_HOME);
			setSailingBoat(true, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PAND_UNLOAD);
			when(client.client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(1);
			advancePandemonium(42, Stop.PAND_SHORE_HOME);
			setSailingBoat(false, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PAND_DELIVER);
			when(client.client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_CARGO_DELIVERED)).thenReturn(1);
			client.xp.put(Skill.SAILING, previousXp + 100);
			advancePandemonium(44, Stop.PAND_REPORT);
			advancePandemonium(46, Stop.PAND_GROG);
			advancePandemonium(48, Stop.PAND_FINISH);
			claimReviewedRewards(quest, 1, Map.of(Skill.SAILING, 300));
			when(client.client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(50);
			assertEquals(previousXp + 400, client.observedXp(Skill.SAILING));
			assertEquals(1, quantity(ItemID.SAILING_LOG));
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var gap = plan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint() == Stop.GY_START
				&& candidate.getSkill() == Skill.SAILING).findFirst().orElseThrow();
			assertEquals(65, gap.getLevel());
			assertTrue(gap.getXpAfterRewards() > 0 && gap.getXpAfterRewards()
				<= Experience.getXpForLevel(65) - client.observedXp(Skill.SAILING));
			assertTrue(plan.blocked.get(Stop.GY_START).contains(SkillGap.xpNeeded(gap.getXpAfterRewards())));
			assertEquals(previousXp + 400, client.observedXp(Skill.SAILING));
		}

		private void advancePandemonium(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.SAILING_INTRO)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		void replaceTheKnightsSwordForPryingTimes()
		{
			var quest = QuestHelperQuest.THE_KNIGHTS_SWORD;
			int progress = QuestVarPlayer.QUEST_THE_KNIGHTS_SWORD.getId();
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.KNIGHT_SQUIRE);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(progress)).thenReturn(1);
			if (journal.getOrDefault(QuestHelperQuest.THE_GIANT_DWARF.getId(), 1) != 2)
			{
				visitMidCheckpoint(Stop.KNIGHT_RELDO);
				when(client.client.getVarpValue(progress)).thenReturn(2);
			}
			prepareThurgosTwoPiesAndMetal();
			visitMidCheckpoint(Stop.KNIGHT_PIE);
			consume(ItemID.REDBERRY_PIE, 1);
			updateBag();
			when(client.client.getVarpValue(progress)).thenReturn(3);
			visitMidCheckpoint(Stop.KNIGHT_ASK);
			when(client.client.getVarpValue(progress)).thenReturn(4);
			visitMidCheckpoint(Stop.KNIGHT_PORTRAIT_TIP);
			when(client.client.getVarpValue(progress)).thenReturn(5);
			visitMidCheckpoint(Stop.KNIGHT_PORTRAIT);
			receiveGhostItem(ItemID.KNIGHTS_PORTRAIT);
			visitMidCheckpoint(Stop.KNIGHT_SHOW);
			consume(ItemID.KNIGHTS_PORTRAIT, 1);
			updateBag();
			when(client.client.getVarpValue(progress)).thenReturn(6);
			client.position = new WorldPoint(3008, 3150, 0); // Enter the Asgarnian Ice Dungeon from the surface.
			visitMidCheckpoint(Stop.KNIGHT_ORE);
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 10);
			assertEquals(1, quantity(pickaxe));
			receiveGhostItem(ItemID.BLURITE_ORE);
			client.position = new WorldPoint(3008, 3150, 0);
			visitMidCheckpoint(Stop.KNIGHT_FORGE);
			consume(ItemID.BLURITE_ORE, 1);
			consume(ItemID.IRON_BAR, 2);
			receiveGhostItem(ItemID.FALADIAN_SWORD);
			visitMidCheckpoint(Stop.KNIGHT_FINISH);
			consume(ItemID.FALADIAN_SWORD, 1);
			updateBag();
			claimReviewedRewards(quest, 1, Map.of(Skill.SMITHING, 12_725));
			when(client.client.getVarpValue(progress)).thenReturn(7);
		}

		private void prepareThurgosTwoPiesAndMetal()
		{
			var draynorBank = new WorldPoint(3093, 3244, 0);
			openBankAt(draynorBank);
			depositExcept(Set.of(ItemID.SAILING_LOG, ItemID.HAMMER));
			withdrawCombatStock(pickaxe, 1);
			withdrawCombatStock(ItemID.COINS, 3);
			client.bankOpen = false;
			client.position = new WorldPoint(3209, 3247, 0); // Lumbridge general store.
			consume(ItemID.COINS, 3);
			for (int item : List.of(ItemID.POT_EMPTY, ItemID.POT_EMPTY, ItemID.JUG_EMPTY)) receiveGhostItem(item);
			client.position = new WorldPoint(3160, 3293, 0); // Two pieces of wheat for Mill Lane Mill.
			for (int count = 0; count < 2; count++) receiveGhostItem(ItemID.GRAIN);
			for (int count = 0; count < 2; count++)
			{
				client.position = new WorldPoint(3166, 3307, 2);
				consume(ItemID.GRAIN, 1);
				client.position = new WorldPoint(3166, 3307, 0);
				consume(ItemID.POT_EMPTY, 1);
				receiveGhostItem(ItemID.POT_FLOUR);
			}
			client.position = new WorldPoint(3212, 3474, 0); // Varrock Palace kitchen pie-dish spawn.
			for (int count = 0; count < 2; count++) receiveGhostItem(ItemID.PIEDISH);
			client.position = new WorldPoint(3273, 3370, 0);
			for (int count = 0; count < 2; count++) receiveGhostItem(ItemID.REDBERRIES);
			client.position = new WorldPoint(3208, 3213, 0); // Lumbridge kitchen sink and range.
			assertTrue(client.client.getRealSkillLevel(Skill.COOKING) >= 45);
			for (int count = 0; count < 2; count++)
			{
				consume(ItemID.JUG_EMPTY, 1);
				receiveGhostItem(ItemID.JUG_WATER);
				for (int item : List.of(ItemID.POT_FLOUR, ItemID.JUG_WATER, ItemID.PIEDISH, ItemID.REDBERRIES)) consume(item, 1);
				receiveGhostItem(ItemID.POT_EMPTY);
				receiveGhostItem(ItemID.JUG_EMPTY);
				receiveGhostItem(ItemID.REDBERRY_PIE);
			}
			client.xp.put(Skill.COOKING, client.observedXp(Skill.COOKING) + 156);
			client.position = new WorldPoint(3019, 3450, 0);
			client.position = new WorldPoint(3036, 9834, 0); // Dwarven Mine, entered from Ice Mountain.
			assertTrue(client.client.getBoostedSkillLevel(Skill.MINING) >= 30);
			for (int count = 0; count < 4; count++) receiveGhostItem(ItemID.IRON_ORE);
			for (int count = 0; count < 2; count++) receiveGhostItem(ItemID.COAL);
			client.position = new WorldPoint(3019, 3450, 0);
			client.position = new WorldPoint(2975, 3368, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 30);
			consume(ItemID.IRON_ORE, 3); // Two successful iron bars and one failed smelt.
			for (int count = 0; count < 2; count++) receiveGhostItem(ItemID.IRON_BAR);
			consume(ItemID.IRON_ORE, 1);
			consume(ItemID.COAL, 2);
			receiveGhostItem(ItemID.STEEL_BAR);
			openBankAt(draynorBank);
			depositExcept(Set.of(ItemID.SAILING_LOG, ItemID.HAMMER, ItemID.REDBERRY_PIE, ItemID.IRON_BAR, ItemID.STEEL_BAR, pickaxe));
			client.bankOpen = false;
		}

		void completePryingTimesTrial()
		{
			var quest = QuestHelperQuest.PRYING_TIMES;
			int observedXp = client.observedXp(Skill.SAILING);
			int requiredXp = Experience.getXpForLevel(12);
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var gap = plan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint().quest == quest
				&& candidate.getSkill() == Skill.SAILING).findFirst().orElseThrow();
			assertEquals(12, gap.getLevel());
			assertEquals(requiredXp - observedXp, gap.getXpAfterRewards());
			assertTrue(plan.blocked.get(gap.getCheckpoint()).contains(SkillGap.xpNeeded(gap.getXpAfterRewards())));
			assertEquals(observedXp, client.observedXp(Skill.SAILING));
			client.xp.put(Skill.SAILING, requiredXp); // Independent XP gain observed before the player starts the next quest.

			openBankAt(new WorldPoint(3093, 3244, 0));
			depositExcept(Set.of(ItemID.SAILING_LOG, ItemID.HAMMER, ItemID.REDBERRY_PIE, ItemID.STEEL_BAR));
			withdraw(packFor(Stop.PT_START_PASSAGE), ItemID.COINS, 30);
			client.bankOpen = false;
			assertReviewedQuestStart(quest);
			assertMidCheckpoint(Stop.PT_START_PASSAGE);
			var passage = midRegionalRoute().earlySailing.passage(Stop.PT_START_PASSAGE);
			assertNotNull(passage);
			assertEquals("Captain Tobias at Port Sarim", passage.location);
			client.position = passage.departure;
			consume(ItemID.COINS, 30);
			updateBag();
			client.position = passage.arrival;
			visitMidCheckpoint(Stop.PT_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(5);
			visitMidCheckpoint(Stop.PT_TASK);
			when(client.client.getVarbitValue(VarbitID.PORT_TASK_SLOT_0_ID)).thenReturn(901);
			when(client.client.getVarbitValue(VarbitID.PORT_TASK_EXTRA_SLOTS_UNLOCKED)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.PORT_TASK_SLOT_1_ID)).thenReturn(EarlySailingProgress.LOOTY_TASK);
			setSailingBoat(true, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PT_SARIM);
			setSailingBoat(false, Port.PORT_SARIM);
			visitMidCheckpoint(Stop.PT_COLLECT);
			assertEquals(0, client.worn.length);
			when(client.client.getVarbitValue(VarbitID.PORT_TASK_SLOT_1_CARGO_TAKEN)).thenReturn(1);
			setHeldLooty(true);
			visitMidCheckpoint(Stop.PT_LOAD);
			setSailingBoat(true, Port.PORT_SARIM);
			setHeldLooty(false);
			visitMidCheckpoint(Stop.PT_CARGO_SAIL);
			setSailingBoat(true, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PT_UNLOAD);
			setHeldLooty(true);
			setSailingBoat(false, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PT_DELIVER);
			setHeldLooty(false);
			when(client.client.getVarbitValue(VarbitID.PORT_TASK_SLOT_1_CARGO_DELIVERED)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(10);
			client.xp.put(Skill.SAILING, requiredXp + 150);
			visitMidCheckpoint(Stop.PT_REPORT);
			when(client.client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(15);
			setSailingBoat(true, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PT_TO_THURGO);
			setSailingBoat(false, Port.PORT_SARIM);
			client.position = PandemoniumProgress.SARIM_DOCK;
			visitMidCheckpoint(Stop.PT_THURGO);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.STEEL_BAR, 1);
			consume(ItemID.REDBERRY_PIE, 1);
			receiveGhostItem(ItemID.SAILING_CHARTING_CROWBAR);
			when(client.client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(20);
			setSailingBoat(true, Port.PORT_SARIM);
			visitMidCheckpoint(Stop.PT_KEY_PASSAGE);
			setSailingBoat(false, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PT_KEY);
			when(client.client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(25);
			visitMidCheckpoint(Stop.PT_TEST_SAIL);
			setSailingBoat(true, Port.PANDEMONIUM);
			client.position = Stop.PT_TEST.destination;
			visitMidCheckpoint(Stop.PT_TEST);
			receiveGhostItem(ItemID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES);
			visitMidCheckpoint(Stop.PT_STOUT);
			consume(ItemID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES_COMPLETE)).thenReturn(1);
			client.xp.put(Skill.SAILING, requiredXp + 225);
			visitMidCheckpoint(Stop.PT_RETURN);
			setSailingBoat(false, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.PT_TEST_REPORT);
			when(client.client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(30);
			visitMidCheckpoint(Stop.PT_FINISH);
			assertTrue(freeSlots() > 0);
			claimReviewedRewards(quest, 1, Map.of(Skill.SAILING, 800, Skill.SMITHING, 1_000));
			inventory.merge(ItemID.SAWMILL_COUPON_OAK, 25, Integer::sum);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.QUEST_PRY)).thenReturn(35);
			assertEquals(requiredXp + 1_025, client.observedXp(Skill.SAILING));
		}

		void completeCurrentAffairsAudit()
		{
			var quest = QuestHelperQuest.CURRENT_AFFAIRS;
			int sailingStart = Experience.getXpForLevel(22);
			int fishingStart = client.observedXp(Skill.FISHING);
			int sailingObserved = client.observedXp(Skill.SAILING);
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var gap = plan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint().quest == quest
				&& candidate.getSkill() == Skill.SAILING).findFirst().orElseThrow();
			assertEquals(22, gap.getLevel());
			assertEquals(sailingStart - sailingObserved, gap.getXpAfterRewards());
			assertTrue(plan.blocked.get(gap.getCheckpoint()).contains(SkillGap.xpNeeded(gap.getXpAfterRewards())));
			assertEquals(sailingObserved, client.observedXp(Skill.SAILING));
			client.xp.put(Skill.SAILING, sailingStart); // Independent XP observed after the remaining requirement was shown.
			openBankAt(PandemoniumProgress.ISLAND_LEDGER);
			depositExcept(Set.of(ItemID.SAILING_LOG, ItemID.SAWMILL_COUPON_OAK));
			withdraw(packFor(Stop.CA_CATHERBY), ItemID.COINS, 50);
			client.bankOpen = false;
			setSailingBoat(true, Port.PANDEMONIUM);
			visitMidCheckpoint(Stop.CA_CATHERBY);
			setSailingBoat(false, Port.CATHERBY);
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.CA_START);
			journal.put(quest.getId(), 0);
			advanceCurrentAffairs(5, Stop.CA_COUNCIL);
			receiveGhostItem(ItemID.CURRENT_AFFAIRS_FORM);
			advanceCurrentAffairs(10, Stop.CA_CHARCOAL);
			receiveGhostItem(ItemID.CHARCOAL);
			visitMidCheckpoint(Stop.CA_FILL);
			for (int answer : List.of(VarbitID.CURRENT_AFFAIRS_FORM_Q1, VarbitID.CURRENT_AFFAIRS_FORM_Q2,
				VarbitID.CURRENT_AFFAIRS_FORM_Q3, VarbitID.CURRENT_AFFAIRS_FORM_Q4, VarbitID.CURRENT_AFFAIRS_FORM_Q5,
				VarbitID.CURRENT_AFFAIRS_FORM_Q6, VarbitID.CURRENT_AFFAIRS_FORM_Q7, VarbitID.CURRENT_AFFAIRS_FORM_Q8))
				when(client.client.getVarbitValue(answer)).thenReturn(1);
			visitMidCheckpoint(Stop.CA_FORM);
			when(client.client.getVarbitValue(VarbitID.CURRENT_AFFAIRS_FORM_GIVEN)).thenReturn(1);
			visitMidCheckpoint(Stop.CA_FORM_REPORT);
			consume(ItemID.CURRENT_AFFAIRS_FORM, 1);
			updateBag();
			advanceCurrentAffairs(15, Stop.CA_MAYOR_ASK);
			advanceCurrentAffairs(20, Stop.CA_KIT);
			consume(ItemID.COINS, 50);
			receiveGhostItem(ItemID.TINY_NET);
			receiveGhostItem(ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL);
			when(client.client.getVarbitValue(VarbitID.CURRENT_AFFAIRS_KIT_PURCHASED)).thenReturn(1);
			visitMidCheckpoint(Stop.CA_CATCH);
			assertEquals(1, quantity(ItemID.TINY_NET));
			consume(ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL, 1);
			receiveGhostItem(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY);
			visitMidCheckpoint(Stop.CA_MAYOR_SHOW);
			advanceCurrentAffairs(25, Stop.CA_BYLAW);
			when(client.client.getVarbitValue(VarbitID.CURRENT_AFFAIRS_AUDIT_START)).thenReturn(1);
			visitMidCheckpoint(Stop.CA_AUDIT);
			advanceCurrentAffairs(30, Stop.CA_SECOND_FORM);
			receiveGhostItem(ItemID.CURRENT_AFFAIRS_FORM_2);
			visitMidCheckpoint(Stop.CA_SIGN);
			consume(ItemID.CURRENT_AFFAIRS_FORM_2, 1);
			receiveGhostItem(ItemID.CURRENT_AFFAIRS_FORM_2_SIGNED);
			visitMidCheckpoint(Stop.CA_RETURN_FORM);
			consume(ItemID.CURRENT_AFFAIRS_FORM_2_SIGNED, 1);
			updateBag();
			advanceCurrentAffairs(35, Stop.CA_NEWS);
			receiveGhostItem(ItemID.SAILING_CHARTING_CURRENT_DUCK);
			advanceCurrentAffairs(40, Stop.CA_BOARD);
			setSailingBoat(true, Port.CATHERBY);
			visitMidCheckpoint(Stop.CA_DUCK_SAIL);
			client.position = EarlySailingProgress.DUCK_START;
			visitMidCheckpoint(Stop.CA_RELEASE);
			consume(ItemID.SAILING_CHARTING_CURRENT_DUCK, 1);
			updateBag();
			observeCurrentDuck(NpcID.SAILING_CHARTING_CURRENT_DUCK_MOVING);
			visitMidCheckpoint(Stop.CA_FOLLOW);
			client.position = EarlySailingProgress.DUCK_END;
			observeCurrentDuck(NpcID.SAILING_CHARTING_CURRENT_DUCK_STOPPED);
			visitMidCheckpoint(Stop.CA_DUCK_COLLECT);
			receiveGhostItem(ItemID.SAILING_CHARTING_CURRENT_DUCK);
			when(client.client.getVarbitValue(VarbitID.SAILING_CHARTING_CURRENT_DUCK_CATHERBY_BAY_COMPLETE)).thenReturn(1);
			when(client.client.getTopLevelWorldView()).thenReturn(null);
			visitMidCheckpoint(Stop.CA_SAIL_RETURN);
			setSailingBoat(false, Port.CATHERBY);
			visitMidCheckpoint(Stop.CA_FINISH);
			claimReviewedRewards(quest, 1, Map.of(Skill.SAILING, 1_400, Skill.FISHING, 1_000));
			inventory.merge(ItemID.SAWMILL_COUPON_OAK, 25, Integer::sum);
			updateBag();
			assertEquals(sailingStart + 1_400, client.observedXp(Skill.SAILING));
			assertEquals(fishingStart + 1_000, client.observedXp(Skill.FISHING));
			assertEquals(50, quantity(ItemID.SAWMILL_COUPON_OAK));
		}

		void completeCrabQuestOnDognose()
		{
			var quest = QuestHelperQuest.CRAB_QUEST;
			int sailingStart = Experience.getXpForLevel(40);
			int fishingStart = client.observedXp(Skill.FISHING);
			int sailingObserved = client.observedXp(Skill.SAILING);
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var gap = plan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint().quest == quest
				&& candidate.getSkill() == Skill.SAILING).findFirst().orElseThrow();
			assertEquals(40, gap.getLevel());
			assertEquals(sailingStart - sailingObserved, gap.getXpAfterRewards());
			assertTrue(plan.blocked.get(gap.getCheckpoint()).contains(SkillGap.xpNeeded(gap.getXpAfterRewards())));
			assertEquals(sailingObserved, client.observedXp(Skill.SAILING));
			client.xp.put(Skill.SAILING, sailingStart); // Independently observed XP at the exact entry gate.
			assertReviewedQuestStart(quest);

			assertEquals(Port.CATHERBY.getId(), client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK));
			assertMidCheckpoint(Stop.CQ_SAIL);
			setSailingBoat(true, Port.CATHERBY);
			visitMidCheckpoint(Stop.CQ_SAIL);
			assertMidCheckpoint(Stop.CQ_SAIL);
			setSailingBoat(false, Port.CATHERBY);
			visitMidCheckpoint(Stop.CQ_BOTTLE);
			when(client.client.getVarbitValue(VarbitID.CRAB_PUT_BACK_IN_INSTANCE)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(5);
			journal.put(quest.getId(), 0);
			visitMidCheckpoint(Stop.CQ_TALK);
			when(client.client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(25);
			for (var shell : CrabQuestReplayTest.SHELLS)
			{
				assertEquals(shell.site, shell.stop.destination);
				visitMidCheckpoint(shell.stop);
				receiveGhostItem(shell.item);
			}
			visitMidCheckpoint(Stop.CQ_SHELLS_HAND);
			for (var shell : CrabQuestReplayTest.SHELLS)
			{
				consume(shell.item, 1);
				when(client.client.getVarbitValue(shell.flag)).thenReturn(1);
			}
			updateBag();
			when(client.client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(35);
			visitMidCheckpoint(Stop.CQ_NET);
			receiveGhostItem(ItemID.BIG_NET);
			visitMidCheckpoint(Stop.CQ_BOWSTRING);
			receiveGhostItem(ItemID.CRAB_BOWSTRING);
			visitMidCheckpoint(Stop.CQ_BARREL);
			receiveGhostItem(ItemID.CRAB_BARREL);
			visitMidCheckpoint(Stop.CQ_PLANK);
			receiveGhostItem(ItemID.CRAB_PLANK);
			visitMidCheckpoint(Stop.CQ_INSTRUMENT);
			for (int part : List.of(ItemID.CRAB_BOWSTRING, ItemID.CRAB_BARREL, ItemID.CRAB_PLANK))
				consume(part, 1);
			receiveGhostItem(ItemID.CRAB_BASS);
			when(client.client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(40);
			visitMidCheckpoint(Stop.CQ_SHOW);
			consume(ItemID.CRAB_BASS, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(45);
			visitMidCheckpoint(Stop.CQ_PLAY);
			when(client.client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(47);
			visitMidCheckpoint(Stop.CQ_SHY);
			when(client.client.getVarbitValue(VarbitID.CRAB_SHY)).thenReturn(2);
			visitMidCheckpoint(Stop.CQ_PENGUIN);
			when(client.client.getVarbitValue(VarbitID.CRAB_KICKED_PENGUIN)).thenReturn(1);
			for (var recruit : CrabQuestReplayTest.LEADERS)
			{
				assertEquals(recruit.site, recruit.stop.destination);
				visitMidCheckpoint(recruit.stop);
				when(client.client.getVarbitValue(recruit.flag)).thenReturn(1);
			}
			when(client.client.getVarbitValue(VarbitID.CRAB_PARTIAL_COMPLETE)).thenReturn(1);
			visitMidCheckpoint(Stop.CQ_FINISH);
			assertTrue(client.bag.length < 28);
			assertEquals(sailingStart, client.observedXp(Skill.SAILING));
			assertEquals(fishingStart, client.observedXp(Skill.FISHING));
			when(client.client.getVarbitValue(VarbitID.CRAB_MAIN)).thenReturn(65);
			when(client.client.getVarbitValue(VarbitID.CRAB_PUT_BACK_IN_INSTANCE)).thenReturn(0);
			receiveGhostItem(ItemID.CRAB_SHELL_CONTAINER);
			claimReviewedRewards(quest, 1, Map.of(Skill.SAILING, 10_000, Skill.FISHING, 3_000));
			assertEquals(sailingStart + 10_000, client.observedXp(Skill.SAILING));
			assertEquals(fishingStart + 3_000, client.observedXp(Skill.FISHING));
			var nextPlan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var nextGap = nextPlan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint().quest == QuestHelperQuest.TROUBLED_TORTUGANS
				&& candidate.getSkill() == Skill.SAILING).findFirst().orElseThrow();
			assertEquals(45, nextGap.getLevel());
			assertEquals(Experience.getXpForLevel(45) - client.observedXp(Skill.SAILING), nextGap.getXpAfterRewards());
		}

		void restoreTheGreatConch()
		{
			restoreTheGreatConch(false);
		}

		private void restoreTheGreatConch(boolean fromEarlyGame)
		{
			var quest = QuestHelperQuest.TROUBLED_TORTUGANS;
			int sailingStart = Experience.getXpForLevel(45);
			assertTrue(EarlySailingProgress.dognose(client.position));
			if (fromEarlyGame)
			{
				observeCheckpointSkillGate(Stop.TT_REMOTE, Skill.SAILING, 45, false);
				observeCheckpointSkillGate(Stop.TT_REMOTE, Skill.CONSTRUCTION, 48, false);
			}
			else
			{
				assertTrue(client.observedXp(Skill.SAILING) < sailingStart);
				client.xp.put(Skill.SAILING, sailingStart); // Independently observed XP before leaving Dognose.
			}
			assertReviewedQuestStart(quest);
			int slayerStart = client.observedXp(Skill.SLAYER);
			int constructionStart = client.observedXp(Skill.CONSTRUCTION);
			advanceConchVoyage(Stop.TT_REMOTE);
			visitMidCheckpoint(Stop.TT_START);
			journal.put(quest.getId(), 0);
			advanceTortugans(4, Stop.TT_PALM);
			receiveGhostItem(ItemID.PALM_LEAF);
			visitMidCheckpoint(Stop.TT_SEAWEED);
			receiveGhostItem(ItemID.SEAWEED);
			visitMidCheckpoint(Stop.TT_BANDAGE);
			consume(ItemID.PALM_LEAF, 1);
			consume(ItemID.SEAWEED, 1);
			receiveGhostItem(ItemID.TT_BANDAGES);
			visitMidCheckpoint(Stop.TT_HEAL);
			consume(ItemID.TT_BANDAGES, 1);
			updateBag();
			advanceTortugans(6, Stop.TT_FLOOPA);
			when(client.client.getVarbitValue(VarbitID.TT)).thenReturn(8);
			advanceConchVoyage(Stop.TT_CONCH_SAIL);
			advanceTortugans(12, Stop.TT_KOREL);
			advanceTortugans(14, Stop.TT_RALEY);
			receiveGhostItem(ItemID.TT_REPAIRS_LIST);
			when(client.client.getVarbitValue(VarbitID.TT)).thenReturn(18);
			openBankAt(ConchProgress.CONCH_BANK);
			depositExcept(Set.of(ItemID.TT_REPAIRS_LIST, ItemID.BIG_NET));
			depositWornEquipment();
			if (account.isIronman() && !fromEarlyGame)
			{
				client.bankOpen = false;
				var pack = packFor(Stop.TT_LOGS);
				for (int tool : List.of(ItemID.HAMMER, ItemID.POH_SAW, ItemID.BRONZE_AXE))
				{
					assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == tool
						&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 1));
					receiveGhostItem(tool); // The guide's local workshop, house and calquat patch spawns.
				}
			}
			else
			{
				withdrawCombatStock(ItemID.HAMMER, 1);
				withdrawCombatStock(ItemID.POH_SAW, 1);
				withdrawCombatStock(ItemID.RUNE_AXE, 1);
				client.bankOpen = false;
			}
			repairTheConchTown();
			assertEquals(constructionStart + 480, client.observedXp(Skill.CONSTRUCTION));
			advanceTortugans(20, Stop.TT_REPAIR_REPORT);
			when(client.client.getVarbitValue(VarbitID.TT)).thenReturn(22);
			for (var clue : TroubledTortugansReplayTest.TRAIL)
			{
				assertEquals(clue.site, clue.stop.destination);
				visitMidCheckpoint(clue.stop);
				when(client.client.getVarbitValue(clue.flag)).thenReturn(1);
			}
			advanceTortugans(26, Stop.TT_CLEAR);
			assertTrue(quantity(ItemID.BRONZE_AXE) + quantity(ItemID.RUNE_AXE) > 0);
			openBankAt(ConchProgress.CONCH_BANK);
			depositExcept(Set.of(ItemID.TT_REPAIRS_LIST, ItemID.BIG_NET, ItemID.BRONZE_AXE, ItemID.RUNE_AXE));
			int weapon = fromEarlyGame ? ItemID.DTTD_BONE_CROSSBOW : ItemID.XBOWS_CROSSBOW_RUNITE;
			int ammunition = fromEarlyGame ? ItemID.DTTD_BONE_CROSSBOW_BOLT : ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE;
			withdrawCombatStock(weapon, 1);
			int bolts = Math.min(fromEarlyGame ? 520 : 32, bankStock.getOrDefault(ammunition, 0));
			assertTrue(bolts >= 25, "Both encounters need at least 25 starting bolts with the observed recoveries");
			withdrawCombatStock(ammunition, bolts);
			withdrawCombatStock(ItemID.TINDERBOX, 1);
			consume(weapon, 1);
			consume(ammunition, bolts);
			client.worn = new Item[]{new Item(weapon, 1), new Item(ammunition, bolts)};
			updateBag();
			client.bankOpen = false;
			cookConchCombatFood(4);
			advanceTortugans(28, Stop.TT_LAIR);
			assertTrue(packFor(Stop.TT_LAIR).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BASS
				&& entry.getAction() == TripSupplies.Action.KEEP));
			when(client.client.getVarbitValue(VarbitID.TT)).thenReturn(30);
			client.position = new WorldPoint(3167, 8874, 0);
			visitMidCheckpoint(Stop.TT_GRYPHON);
			assertEquals(bolts, client.worn[1].getQuantity());
			int firstShots = fromEarlyGame ? 38 : 12;
			client.worn[1] = new Item(ammunition, bolts - firstShots);
			consume(ItemID.BASS, 1);
			updateBag();
			client.worn[1] = new Item(ammunition, bolts - firstShots + 9);
			advanceTortugans(32, Stop.TT_GRYPHON_REPORT);
			advanceTortugans(34, Stop.TT_SHIELD);
			receiveGhostItem(ItemID.TORTUGAN_SHIELD);
			when(client.client.getVarbitValue(VarbitID.TT_FREE_SHIELD)).thenReturn(1);
			equipGhostItem(ItemID.TORTUGAN_SHIELD); // This occupies the cape slot alongside the crossbow.
			when(client.client.getVarbitValue(VarbitID.TT)).thenReturn(36);
			advanceConchVoyage(Stop.TT_PEARL_SAIL);
			advanceTortugans(38, Stop.TT_SHELLBANE);
			assertTrue(wearing(ItemID.TORTUGAN_SHIELD) && wearing(weapon));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 40);
			int atShellbane = client.worn[1].getQuantity();
			assertEquals(bolts - firstShots + 9, atShellbane);
			client.worn[1] = new Item(ammunition, atShellbane - (fromEarlyGame ? 28 : 10));
			// Seven bolts are observed on the ground after the opening volleys during the Shellbane fight.
			int remaining = client.worn[1].getQuantity() + 7 - (fromEarlyGame ? 38 : 16);
			assertTrue(remaining > 0);
			client.worn[1] = new Item(ammunition, remaining);
			consume(ItemID.BASS, 1);
			updateBag();
			advanceTortugans(40, Stop.TT_PEARL_REPORT);
			when(client.client.getVarbitValue(VarbitID.TT)).thenReturn(42);
			advanceConchVoyage(Stop.TT_RETURN);
			visitMidCheckpoint(Stop.TT_FINISH);
			assertEquals(sailingStart, client.observedXp(Skill.SAILING));
			assertEquals(slayerStart, client.observedXp(Skill.SLAYER));
			claimReviewedRewards(quest, 1, Map.of(Skill.SAILING, 10_000, Skill.SLAYER, 8_000));
			assertEquals(sailingStart + 10_000, client.observedXp(Skill.SAILING));
			assertEquals(slayerStart + 8_000, client.observedXp(Skill.SLAYER));
			assertTrue(midRegionalRoute().fairyTravel(Set.of()).greatConch);
			var nextPlan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var nextGap = nextPlan.skillGaps.stream().filter(gap -> gap.getCheckpoint().quest == QuestHelperQuest.THE_RED_REEF
				&& gap.getSkill() == Skill.SAILING).findFirst().orElseThrow();
			assertEquals(52, nextGap.getLevel());
			assertEquals(Experience.getXpForLevel(52) - client.observedXp(Skill.SAILING), nextGap.getXpAfterRewards());
		}

		void investigateTheRedReef()
		{
			investigateTheRedReef(false);
		}

		private void investigateTheRedReef(boolean fromEarlyGame)
		{
			var quest = QuestHelperQuest.THE_RED_REEF;
			int sailingStart = Experience.getXpForLevel(52);
			assertTrue(client.observedXp(Skill.SAILING) < sailingStart);
			client.xp.put(Skill.SAILING, sailingStart); // The quest's exact shortfall was checked at the previous hand-in.
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.RR_START);
			journal.put(quest.getId(), 0);
			advanceRedReef(4, Stop.RR_FINN);
			advanceRedReef(6, Stop.RR_KATT);
			advanceRedReef(8, Stop.RR_FLOOPA);
			if (!fromEarlyGame) prepareReefAmmunition();
			int bolts = fromEarlyGame ? ItemID.DTTD_BONE_CROSSBOW_BOLT : ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL;
			assertTrue(wearing(fromEarlyGame ? ItemID.DTTD_BONE_CROSSBOW : ItemID.XBOWS_CROSSBOW_RUNITE));
			cookConchCombatFood(4);
			int smithingBeforeReward = client.observedXp(Skill.SMITHING);

			when(client.client.getVarbitValue(VarbitID.TRR)).thenReturn(10);
			advanceConchVoyage(Stop.RR_ROCK);
			advanceRedReef(12, Stop.RR_RECEPTION);
			when(client.client.getVarbitValue(VarbitID.TRR)).thenReturn(14);
			for (var exhibit : RedReefReplayTest.EXHIBITS)
			{
				assertEquals(exhibit.site, exhibit.stop.destination);
				visitMidCheckpoint(exhibit.stop);
				when(client.client.getVarbitValue(exhibit.flag)).thenReturn(1);
			}
			advanceRedReef(16, Stop.RR_PAXTON);
			when(client.client.getVarbitValue(VarbitID.TRR)).thenReturn(18);
			assertMidCheckpoint(Stop.RR_SHIPS);
			assertTrue(packFor(Stop.RR_SHIPS).instructions.stream().anyMatch(line -> line.contains("Ranged or Magic")));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 40);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
			visitMidCheckpoint(Stop.RR_SHIPS);
			// The simulated ranged encounters use the bow or stern approach to avoid the crews' cannon arcs.
			fireReefBolts(bolts, fromEarlyGame ? 110 : 72);
			assertMidCheckpoint(Stop.RR_SHIPS); // One crew defeated cannot advance the fleet stage.
			fireReefBolts(bolts, fromEarlyGame ? 110 : 72);
			advanceRedReef(20, Stop.RR_LIGHT);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(0);
			advanceRedReef(22, Stop.RR_PIRATES);
			fireReefBolts(bolts, fromEarlyGame ? 35 : 24);
			consume(ItemID.BASS, 1);
			updateBag();
			advanceRedReef(24, Stop.RR_BETHEL);
			fireReefBolts(bolts, fromEarlyGame ? 55 : 36);
			consume(ItemID.BASS, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.TRR)).thenReturn(26);
			advanceConchVoyage(Stop.RR_BACK_ROCK);
			visitMidCheckpoint(Stop.RR_BACK_PAXTON);
			when(client.client.getVarbitValue(VarbitID.TRR)).thenReturn(28);
			advanceConchVoyage(Stop.RR_ZENITH);
			observeReefActor(NpcID.TRR_SPENCER_BRENTWOOD_VIS);
			visitMidCheckpoint(Stop.RR_GEAR);
			client.worn = Arrays.stream(client.worn).filter(item -> item.getId() != ItemID.TORTUGAN_SHIELD).toArray(Item[]::new);
			receiveGhostItem(ItemID.TORTUGAN_SHIELD); // Free the cape slot for the loaned apparatus.
			var divePack = packFor(Stop.RR_GEAR);
			assertTrue(divePack.leaveFree >= 2);
			for (int item : List.of(ItemID.TRR_DIVING_HELMET, ItemID.TRR_DIVING_BACKPACK))
			{
				assertTrue(divePack.entries.stream().anyMatch(entry -> entry.getItemId() == item
					&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getQuantity() == 1));
				receiveGhostItem(item);
				equipGhostItem(item);
			}
			visitMidCheckpoint(Stop.RR_DIVE);
			when(client.client.getVarbitValue(VarbitID.PLAYER_DIVING)).thenReturn(1);
			observeReefActor(NpcID.TRR_SPENCER_BRENTWOOD_DIVING_A);
			advanceRedReef(30, Stop.RR_SPENCER);
			advanceRedReef(32, Stop.RR_FIRST_DREDGER);
			observeReefActor(NpcID.TRR_GIANT_LOBSTER);
			visitMidCheckpoint(Stop.RR_LOBSTER);
			fireReefBolts(bolts, fromEarlyGame ? 40 : 24);
			consume(ItemID.BASS, 1);
			updateBag();
			observeReefActor(0);
			advanceRedReef(34, Stop.RR_NORTH_DREDGER);
			advanceRedReef(36, Stop.RR_EAST_DREDGER);
			when(client.client.getVarbitValue(VarbitID.PLAYER_DIVING)).thenReturn(0);
			client.worn = Arrays.stream(client.worn)
				.filter(item -> item.getId() != ItemID.TRR_DIVING_HELMET && item.getId() != ItemID.TRR_DIVING_BACKPACK)
				.toArray(Item[]::new); // The quest loans disappear on resurfacing.
			client.position = Stop.RR_ZENITH_REPORT.destination;
			observeReefActor(NpcID.TRR_SPENCER_BRENTWOOD_VIS);
			advanceRedReef(38, Stop.RR_ZENITH_REPORT);
			advanceRedReef(40, Stop.RR_DISEMBARK);
			observeReefActor(0);
			advanceConchVoyage(Stop.RR_RETURN);
			visitMidCheckpoint(Stop.RR_FINISH);
			assertTrue(freeSlots() >= 1);
			assertEquals(sailingStart, client.observedXp(Skill.SAILING));
			assertEquals(smithingBeforeReward, client.observedXp(Skill.SMITHING));
			receiveGhostItem(ItemID.LOST_SCHEMATIC_BOSUNS_WORKBENCH);
			claimReviewedRewards(quest, 2, Map.of(Skill.SAILING, 15_000, Skill.SMITHING, 5_000));
			assertEquals(sailingStart + 15_000, client.observedXp(Skill.SAILING));
			assertEquals(smithingBeforeReward + 5_000, client.observedXp(Skill.SMITHING));
			when(client.client.getLocalPlayer().getWorldView()).thenReturn(null);
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var gap = plan.skillGaps.stream().filter(entry -> entry.getCheckpoint().quest == QuestHelperQuest.FALLEN_FROM_GRACE
				&& entry.getSkill() == Skill.SAILING).findFirst().orElseThrow();
			assertEquals(62, gap.getLevel());
			assertEquals(Experience.getXpForLevel(62) - client.observedXp(Skill.SAILING), gap.getXpAfterRewards());
		}

		void resolveTheDisappearancesOnWyrmscraig()
		{
			resolveTheDisappearancesOnWyrmscraig(false);
		}

		private void resolveTheDisappearancesOnWyrmscraig(boolean fromEarlyGame)
		{
			var quest = QuestHelperQuest.FALLEN_FROM_GRACE;
			int sailingStart = Experience.getXpForLevel(62);
			assertTrue(client.observedXp(Skill.SAILING) < sailingStart);
			if (fromEarlyGame) observeCheckpointSkillGate(Stop.FFG_VOYAGE, Skill.SAILING, 62, false);
			else client.xp.put(Skill.SAILING, sailingStart); // The amount was checked after The Red Reef.
			assertReviewedQuestStart(quest);
			int prayerPotion = packForWyrmscraig();
			int craftingStart = client.observedXp(Skill.CRAFTING);
			int runecraftStart = client.observedXp(Skill.RUNECRAFT);
			int miningStart = client.observedXp(Skill.MINING);

			advanceConchVoyage(Stop.FFG_VOYAGE);
			visitMidCheckpoint(Stop.FFG_FFION);
			when(client.client.getVarbitValue(VarbitID.WYRMSCRAIG_ENTRY)).thenReturn(1);
			advanceFallenGrace(2, Stop.FFG_START);
			journal.put(quest.getId(), 0);
			advanceFallenGrace(3, Stop.FFG_MURIEL);
			when(client.client.getVarbitValue(VarbitID.FFG)).thenReturn(4);
			if (account.isIronman())
			{
				visitMidCheckpoint(Stop.FFG_TOOLS);
				assertEquals(3, packFor(Stop.FFG_TOOLS).leaveFree);
				for (int tool : List.of(ItemID.BRONZE_PICKAXE, ItemID.HAMMER, ItemID.CHISEL)) receiveGhostItem(tool);
			}
			visitMidCheckpoint(Stop.FFG_MONOLITH);
			advanceFallenGrace(5, Stop.FFG_MINE);
			assertTrue(ItemCollections.PICKAXES.getItems().stream().anyMatch(item -> quantity(item) > 0));
			receiveGhostItem(ItemID.SUNSTONE);
			visitMidCheckpoint(Stop.FFG_CORE);
			assertEquals(1, quantity(ItemID.HAMMER));
			assertEquals(1, quantity(ItemID.CHISEL));
			consume(ItemID.SUNSTONE, 1);
			receiveGhostItem(ItemID.SUNSTONE_CORE);
			visitMidCheckpoint(Stop.FFG_HAT);
			receiveGhostItem(ItemID.FFG_KEENANS_HAT);
			advanceFallenGrace(6, Stop.FFG_CORMAC);
			when(client.client.getVarbitValue(VarbitID.FFG)).thenReturn(8);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
			visitMidCheckpoint(Stop.FFG_CAVERN);
			client.position = Stop.FFG_MORTIMER.destination;
			assertMidCheckpoint(Stop.FFG_CAVERN);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(0);
			advanceFallenGrace(9, Stop.FFG_MORTIMER);
			advanceFallenGrace(11, Stop.FFG_TROLLS);
			assertTrue(wearing(ItemID.MITHRIL_WARHAMMER));
			consume(ItemID.BASS, 2);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FFG_TROLLS_KILLED)).thenReturn(1);
			visitMidCheckpoint(Stop.FFG_TROLL_REPORT);
			advanceFallenGrace(13, Stop.FFG_GOLEM);
			advanceFallenGrace(14, Stop.FFG_REPAIR);
			consume(ItemID.SUNSTONE_CORE, 1);
			updateBag();
			advanceFallenGrace(15, Stop.FFG_CHEST);
			assertEquals(2, packFor(Stop.FFG_CHEST).leaveFree);
			receiveGhostItem(ItemID.FFG_OLD_GOLEM_CORE);
			receiveGhostItem(ItemID.WYRMSCRAIG_GOLEM_PRIMER);
			visitMidCheckpoint(Stop.FFG_EXTRACT);
			assertEquals(0, packFor(Stop.FFG_EXTRACT).leaveFree);
			consume(ItemID.FFG_OLD_GOLEM_CORE, 1);
			receiveGhostItem(ItemID.FFG_STAIRCASE_KEY);
			visitMidCheckpoint(Stop.FFG_STAIRS);
			consume(ItemID.FFG_STAIRCASE_KEY, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FFG_KEY_USED)).thenReturn(1);
			client.position = Stop.FFG_ANGEL.destination;
			advanceFallenGrace(16, Stop.FFG_ANGEL);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			assertTrue(freeSlots() >= 1);
			consume(ItemID.BASS, 5);
			consume(prayerPotion, 1);
			int remainingDose = prayerPotion == ItemID._4DOSEPRAYERRESTORE ? ItemID._3DOSEPRAYERRESTORE
				: prayerPotion == ItemID._3DOSEPRAYERRESTORE ? ItemID._2DOSEPRAYERRESTORE
				: prayerPotion == ItemID._2DOSEPRAYERRESTORE ? ItemID._1DOSEPRAYERRESTORE : ItemID.VIAL_EMPTY;
			receiveGhostItem(remainingDose);
			advanceFallenGrace(18, Stop.FFG_BODY);
			receiveGhostItem(ItemID.FFG_FINAL_NOTE);
			visitMidCheckpoint(Stop.FFG_LETTER);
			advanceFallenGrace(19, Stop.FFG_FINISH);
			assertEquals(sailingStart, client.observedXp(Skill.SAILING));
			claimReviewedRewards(quest, 2, Map.of(Skill.SAILING, 12_500, Skill.CRAFTING, 10_000,
				Skill.MINING, 5_000, Skill.RUNECRAFT, 5_000));
			assertEquals(sailingStart + 12_500, client.observedXp(Skill.SAILING));
			assertEquals(craftingStart + 10_000, client.observedXp(Skill.CRAFTING));
			assertEquals(runecraftStart + 5_000, client.observedXp(Skill.RUNECRAFT));
			assertTrue(client.observedXp(Skill.MINING) >= miningStart + 5_000);
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var gap = plan.skillGaps.stream().filter(entry -> entry.getCheckpoint().quest == QuestHelperQuest.THE_GRAVEYARD
				&& entry.getSkill() == Skill.SAILING).findFirst();
			if (gap.isPresent())
			{
				assertEquals(65, gap.get().getLevel());
				assertEquals(Experience.getXpForLevel(65) - client.observedXp(Skill.SAILING), gap.get().getXpAfterRewards());
			}
			else
			{
				assertTrue(fromEarlyGame);
				assertEquals(1, journal.getOrDefault(QuestHelperQuest.THE_FREMENNIK_EXILES.getId(), 1));
			}
		}

		private int packForWyrmscraig()
		{
			openBankAt(ConchProgress.CONCH_BANK);
			depositExcept(Set.of(ItemID.BIG_NET, ItemID.TINDERBOX, ItemID.BASS, ItemID.BRONZE_AXE, ItemID.RUNE_AXE));
			depositWornEquipment();
			int currentPickaxe = bankStock.containsKey(pickaxe) ? pickaxe : ItemID.RUNE_PICKAXE;
			withdrawCombatStock(currentPickaxe, 1);
			withdrawCombatStock(ItemID.HAMMER, 1);
			int potion = List.of(ItemID._4DOSEPRAYERRESTORE, ItemID._3DOSEPRAYERRESTORE,
				ItemID._2DOSEPRAYERRESTORE, ItemID._1DOSEPRAYERRESTORE).stream()
				.filter(item -> bankStock.getOrDefault(item, 0) > 0).findFirst().orElseThrow();
			withdrawCombatStock(potion, 1);
			int bankedBars = Math.min(3, bankStock.getOrDefault(ItemID.MITHRIL_BAR, 0));
			if (bankedBars > 0) withdrawCombatStock(ItemID.MITHRIL_BAR, bankedBars);
			client.bankOpen = false;
			for (int bar = bankedBars; bar < 3; bar++) smeltConchMithrilBar();
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 59);
			assertTrue(client.client.getRealSkillLevel(Skill.STRENGTH) >= 20);
			consume(ItemID.MITHRIL_BAR, 3);
			receiveGhostItem(ItemID.MITHRIL_WARHAMMER);
			client.xp.put(Skill.SMITHING, client.observedXp(Skill.SMITHING) + 150);
			equipGhostItem(ItemID.MITHRIL_WARHAMMER);
			cookConchCombatFood(10);
			openBankAt(ConchProgress.CONCH_BANK);
			var supplies = Set.of(ItemID.BASS, potion);
			depositExcept(account.isIronman() ? supplies : Set.of(ItemID.BASS, potion, currentPickaxe, ItemID.HAMMER));
			if (!account.isIronman()) withdrawCombatStock(ItemID.CHISEL, 1);
			client.bankOpen = false;
			return potion;
		}

		void completeTheGraveyardExpedition()
		{
			completeTheGraveyardExpedition(ItemID.BASS);
		}

		private void completeTheGraveyardExpedition(int crossingFood)
		{
			var quest = QuestHelperQuest.THE_GRAVEYARD;
			int sailing = Experience.getXpForLevel(65);
			int before = client.observedXp(Skill.SAILING);
			assertTrue(before < sailing);
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			assertTrue(plan.skillGaps.stream().anyMatch(gap -> gap.getCheckpoint().quest == quest
				&& gap.getSkill() == Skill.SAILING && gap.getXpAfterRewards() == sailing - before));
			client.xp.put(Skill.SAILING, sailing); // Independent skill observation before departure.
			assertReviewedQuestStart(quest);
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositExcept(Set.of(crossingFood));
			depositWornEquipment();
			withdraw(packFor(Stop.GY_START), ItemID.OLAF2_ULFRIC_NOTE, 1);
			withdrawCombatStock(ItemID.COINS, 5_000);
			int foodNeeded = 4 - quantity(crossingFood);
			if (foodNeeded > 0) withdrawCombatStock(crossingFood, foodNeeded);
			int weapon = bankStock.containsKey(ItemID.RUNE_SWORD) ? ItemID.RUNE_SWORD : ItemID.BLISTERWOOD_FLAIL;
			withdrawCombatStock(weapon, 1);
			equipGhostItem(weapon);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.GY_START);
			journal.put(quest.getId(), 0);
			advanceGraveyard(6, Stop.GY_VOLF);
			assertEquals(1, quantity(ItemID.OLAF2_ULFRIC_NOTE));
			// At level 65 the hire provides the suitable boat for the first voyage.
			consume(ItemID.COINS, 5_000);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD_VOLF_BOAT)).thenReturn(1);
			advanceGraveyard(14, Stop.GY_BOARD);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
			advanceGraveyard(16, Stop.GY_SAIL);
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(17);
			assertMidCheckpoint(Stop.GY_SAIL);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(0);
			visitMidCheckpoint(Stop.GY_AXE);
			receiveGhostItem(ItemID.BRONZE_AXE);
			visitMidCheckpoint(Stop.GY_PROW);
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD_STAGING_DOOR_UNBLOCKED)).thenReturn(1);
			visitMidCheckpoint(Stop.GY_INTRO);
			advanceGraveyard(18, Stop.GY_CHEST);
			receiveGhostItem(ItemID.GRAVEYARD_LOGBOOK_STORMBROW_SHUT);
			visitMidCheckpoint(Stop.GY_SHOW);
			advanceGraveyard(19, Stop.GY_SPY);
			receiveGhostItem(ItemID.SAILING_CHARTING_SPYGLASS);
			visitMidCheckpoint(Stop.GY_MAST);
			advanceGraveyard(20, Stop.GY_MINIONS);
			assertTrue(wearing(weapon));
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 43);
			consume(crossingFood, 2);
			updateBag();
			advanceGraveyard(23, Stop.GY_FIRST_RETURN);
			consume(ItemID.GRAVEYARD_LOGBOOK_STORMBROW_SHUT, 1);
			receiveGhostItem(ItemID.GRAVEYARD_LOGBOOK_STORMBROW);
			client.position = Stop.GY_BRUNDT.destination;
			advanceGraveyard(26, Stop.GY_BRUNDT);
			advanceGraveyard(28, Stop.GY_READ);
			advanceGraveyard(30, Stop.GY_REPORT_LOG);
			advanceGraveyard(32, Stop.GY_FOSS);
			advanceGraveyard(36, Stop.GY_ENCHANT_LOG);
			consume(ItemID.GRAVEYARD_LOGBOOK_STORMBROW, 1);
			receiveGhostItem(ItemID.GRAVEYARD_LOGBOOK_STORMBROW_ENCHANTED);
			prepareGraveyardBindingStakes(crossingFood);

			advanceGraveyard(42, Stop.GY_SHOW_STAKES);
			int food = prepareGraveyardWarband();
			advanceGraveyard(43, Stop.GY_WARBAND);
			assertEquals(7, quantity(ItemID.GRAVEYARD_ENCHANTED_STAKE));
			client.position = Stop.GY_SAIL.destination;
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(47);
			plantGraveyardEchoes(0, 3, food);
			visitMidCheckpoint(Stop.GY_SHORTCUT);
			assertEquals(1, quantity(ItemID.BRONZE_AXE));
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD_SHORTCUT_UNLOCKED)).thenReturn(1);
			visitMidCheckpoint(Stop.GY_CAVE);
			client.position = Stop.GY_STAKE_4.destination;
			plantGraveyardEchoes(3, 6, food);
			advanceGraveyard(56, Stop.GY_STAKE_7);
			consume(ItemID.GRAVEYARD_ENCHANTED_STAKE, 1);
			updateBag();
			advanceGraveyard(58, Stop.GY_BOSS);
			assertTrue(wearing(weapon));
			consume(food, 4);
			updateBag();
			advanceGraveyard(60, Stop.GY_RETURN);
			client.position = Stop.GY_WARBAND.destination;
			visitMidCheckpoint(Stop.GY_REPORT);
			advanceGraveyard(62, Stop.GY_BARD);
			advanceGraveyard(64, Stop.GY_MEMORIAL);
			client.position = Stop.GY_VISION.destination;
			visitMidCheckpoint(Stop.GY_VISION);
			client.position = Stop.GY_FINISH.destination;
			advanceGraveyard(66, Stop.GY_FINISH);
			assertEquals(sailing, client.observedXp(Skill.SAILING));
			int prayer = client.observedXp(Skill.PRAYER);
			claimReviewedRewards(quest, 3, Map.of(Skill.SAILING, 35_000, Skill.AGILITY, 35_000,
				Skill.RUNECRAFT, 15_000, Skill.FLETCHING, 10_000));
			assertEquals(sailing + 35_000, client.observedXp(Skill.SAILING));
			for (int lamp = 0; lamp < 2; lamp++) receiveGhostItem(ItemID.GRAVEYARD_REWARD_LAMP);
			visitMidCheckpoint(Stop.GY_LAMP);
			assertEquals(2, midRegionalRoute().graveyard.carriedLamps);
			assertEquals(prayer, client.observedXp(Skill.PRAYER));
		}

		void useGraveyardLampsForKingArthur() throws Exception
		{
			var quest = QuestHelperQuest.KINGS_RANSOM;
			int before = client.observedXp(Skill.DEFENCE);
			int missing = Experience.getXpForLevel(65) - before;
			assertTrue(missing > 0 && missing <= GraveyardProgress.LAMP_XP);
			var advice = observe();
			assertTrue(advice.getLampRecommendations().stream().anyMatch(lamp ->
				lamp.getReward() == QuestLampPlan.Reward.GRAVEYARD && lamp.getTarget().getSkill() == Skill.DEFENCE
					&& lamp.getTarget().getCheckpoint() == Stop.KR_START && lamp.getRemainingXp() == 0));
			assertTrue(advice.getRoute().stream().anyMatch(row -> row.getQuest() == quest
				&& row.getState() == TripPresentation.RouteState.LOCKED));
			consume(ItemID.GRAVEYARD_REWARD_LAMP, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS)).thenReturn(1);
			var beforeAward = observe();
			assertTrue(beforeAward.getRoute().stream().anyMatch(row -> row.getQuest() == quest
				&& row.getState() == TripPresentation.RouteState.LOCKED));
			assertEquals(1, midRegionalRoute().graveyard.carriedLamps);
			client.xp.put(Skill.DEFENCE, before + GraveyardProgress.LAMP_XP);
			assertMidCheckpoint(Stop.KR_START);
			int prayer = client.observedXp(Skill.PRAYER);
			// The player chooses Prayer for the remaining lamp after the Defence gate has cleared.
			consume(ItemID.GRAVEYARD_REWARD_LAMP, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS)).thenReturn(2);
			client.xp.put(Skill.PRAYER, prayer + GraveyardProgress.LAMP_XP);
			assertNull(midRegionalRoute().graveyard);
			assertTrue(observe().getLampRecommendations().stream().noneMatch(lamp -> lamp.getReward() == QuestLampPlan.Reward.GRAVEYARD));
		}

		void freeKingArthur()
		{
			var quest = QuestHelperQuest.KINGS_RANSOM;
			openBankAt(SEERS_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			if (!account.isIronman()) withdraw(packFor(Stop.KR_ESCAPE), ItemID.LOCKPICK, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.KR_START);
			assertReviewedQuestStart(quest);
			journal.put(quest.getId(), 0);
			setRansomStage(5, Stop.KR_GUARD);
			setRansomStage(10, Stop.KR_CLUES);
			for (var clue : Map.of(ItemID.KR_CLUE_NOTE, VarbitID.KR_CLUE_NOTE, ItemID.KR_CLUE_FORM, VarbitID.KR_CLUE_FORM,
				ItemID.KR_CLUE_ARMOUR, VarbitID.KR_CLUE_ARMOUR).entrySet())
			{
				assertPackIncludes(Stop.KR_CLUES, clue.getKey(), 1);
				receiveGhostItem(clue.getKey());
				client.position = Stop.KR_GUARD.destination;
				consume(clue.getKey(), 1);
				updateBag();
				when(client.client.getVarbitValue(clue.getValue())).thenReturn(1);
				assertTrue(packFor(Stop.KR_CLUES).entries.stream().noneMatch(entry -> entry.getItemId() == clue.getKey()));
			}
			setRansomStage(15, Stop.KR_GOSSIP);
			setRansomStage(25, Stop.KR_TRIAL);
			client.position = new WorldPoint(1820, 4276, 0);
			when(client.client.getVarbitValue(VarbitID.KR_QUEST)).thenReturn(30);
			assertMidCheckpoint(Stop.KR_TRIAL);
			when(client.client.getVarbitValue(VarbitID.KR_COURT_THREAD)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.KR_COURT_DOG_PROOF)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.KR_COURT_BUTL_PROOF)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.KR_COURT_MAID_PROOF)).thenReturn(1);
			setRansomStage(35, Stop.KR_TRIAL);
			setRansomStage(40, Stop.KR_STATUE);
			assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 45);
			client.position = new WorldPoint(1904, 4273, 0);
			setRansomStage(45, Stop.KR_ESCAPE);
			setRansomStage(55, Stop.KR_ESCAPE);
			if (account.isIronman())
			{
				client.position = SEERS_BANK; // The player left the cell before picking the lock.
				visitMidCheckpoint(Stop.KR_STATUE);
				client.position = new WorldPoint(1904, 4273, 0);
				assertMidCheckpoint(Stop.KR_ESCAPE);
				// The knights can supply a Telekinetic Grab cast when asked in the cell.
				receiveGhostItem(ItemID.AIRRUNE);
				receiveGhostItem(ItemID.LAWRUNE);
				consume(ItemID.AIRRUNE, 1);
				consume(ItemID.LAWRUNE, 1);
				receiveGhostItem(ItemID.KR_HAIRCLIP);
			}
			assertTrue(quantity(ItemID.LOCKPICK) + quantity(ItemID.KR_HAIRCLIP) > 0);
			client.position = new WorldPoint(1696, 4260, 0); // The embedded guide handles the cell lock.
			setRansomStage(65, Stop.KR_GRAIL);
			receiveGhostItem(ItemID.HOLY_GRAIL);
			client.position = Stop.KR_STATUE.destination;
			setRansomStage(70, Stop.KR_SCROLL);
			receiveGhostItem(ItemID.FAVOUR_ANIMATE_ROCK);
			prepareRansomFortressSupplies();
			setRansomStage(75, Stop.KR_ARTHUR);
			equipGhostItem(ItemID.BRONZE_MED_HELM);
			equipGhostItem(ItemID.IRON_CHAINBODY);
			assertFalse(packFor(Stop.KR_ARTHUR).entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
				&& (entry.getItemId() == ItemID.BRONZE_MED_HELM || entry.getItemId() == ItemID.IRON_CHAINBODY)));
			client.position = new WorldPoint(3016, 3515, 0);
			client.worn = new Item[0];
			receiveGhostItem(ItemID.BRONZE_MED_HELM);
			receiveGhostItem(ItemID.IRON_CHAINBODY);
			for (int item : List.of(ItemID.BLACK_FULL_HELM, ItemID.BLACK_PLATEBODY, ItemID.BLACK_PLATELEGS))
				equipGhostItem(item);
			client.position = new WorldPoint(3016, 3518, 0);
			assertTrue(wearing(ItemID.BLACK_FULL_HELM) && wearing(ItemID.BLACK_PLATEBODY) && wearing(ItemID.BLACK_PLATELEGS));
			client.position = new WorldPoint(1867, 4233, 0);
			assertEquals(1, quantity(ItemID.FAVOUR_ANIMATE_ROCK));
			assertEquals(1, quantity(ItemID.HOLY_GRAIL));
			assertEquals(1, quantity(ItemID.ENAKH_GRANITE_TINY));
			setRansomStage(80, Stop.KR_UNIFORM);
			consume(ItemID.BRONZE_MED_HELM, 1);
			consume(ItemID.IRON_CHAINBODY, 1);
			updateBag();
			client.position = Stop.KR_ARTHUR.destination;
			setRansomStage(85, Stop.KR_FINISH);
			assertTrue(freeSlots() >= 1);
			claimReviewedRewards(quest, 1, Map.of(Skill.DEFENCE, 33_000, Skill.MAGIC, 5_000));
			consume(ItemID.FAVOUR_ANIMATE_ROCK, 1);
			receiveGhostItem(ItemID.KR_REWARD_LAMP);
			visitMidCheckpoint(Stop.KR_LAMP);
		}

		private void setRansomStage(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.KR_QUEST)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void prepareRansomFortressSupplies()
		{
			openBankAt(SEERS_BANK);
			depositExcept(Set.of(ItemID.HOLY_GRAIL, ItemID.FAVOUR_ANIMATE_ROCK));
			withdraw(packFor(Stop.KR_ARTHUR), ItemID.BRONZE_MED_HELM, 1);
			withdraw(packFor(Stop.KR_ARTHUR), ItemID.IRON_CHAINBODY, 1);
			int cost = ransomArmourCost(bankStock);
			if (cost > 0) withdrawCombatStock(ItemID.COINS, cost);
			withdrawCombatStock(ItemID.CAMULET, 1);
			int tool = bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE;
			withdrawCombatStock(tool, 1);
			var armour = packFor(Stop.KR_ARTHUR);
			for (int item : RANSOM_ARMOUR_PRICES.keySet())
				if (bankStock.getOrDefault(item, 0) > 0) withdraw(armour, item, 1);
			client.bankOpen = false;
			for (var item : RANSOM_ARMOUR_PRICES.entrySet())
			{
				if (quantity(item.getKey()) > 0) continue;
				boolean guild = item.getKey() != ItemID.BLACK_PLATEBODY;
				if (guild) assertTrue(points >= 32);
				client.position = guild ? new WorldPoint(3191, 3360, 1) : new WorldPoint(3229, 3434, 0);
				consume(ItemID.COINS, item.getValue());
				receiveGhostItem(item.getKey());
			}
			// The Camulet travels to the temple beside the quarry. The fixture mines one granite block.
			assertEquals(2, journal.get(QuestHelperQuest.ENAKHRAS_LAMENT.getId()));
			consume(ItemID.CAMULET, 1);
			client.worn = new Item[]{new Item(ItemID.CAMULET, 1)};
			client.position = new WorldPoint(3165, 2909, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 45);
			assertEquals(1, quantity(tool));
			receiveGhostItem(ItemID.ENAKH_GRANITE_TINY);
			openBankAt(SEERS_BANK);
			depositWornEquipment();
			depositExcept(Set.of(ItemID.HOLY_GRAIL, ItemID.FAVOUR_ANIMATE_ROCK, ItemID.BRONZE_MED_HELM,
				ItemID.IRON_CHAINBODY, ItemID.BLACK_FULL_HELM, ItemID.BLACK_PLATEBODY, ItemID.BLACK_PLATELEGS, ItemID.ENAKH_GRANITE_TINY));
			client.bankOpen = false;
		}

		void solveTheJiggigInvestigation()
		{
			var quest = QuestHelperQuest.ZOGRE_FLESH_EATERS;
			openBankAt(SEERS_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(ItemID.STAFF_OF_AIR, 1);
			equipGhostItem(ItemID.STAFF_OF_AIR);
			int food = preparePirateCombatFood(8);
			if (!client.bankOpen) openBankAt(SEERS_BANK);
			preparePirateChainRunes(48, 96);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.ZOG_START);
			assertReviewedQuestStart(quest);
			assertTrue(freeSlots() >= 5);
			journal.put(quest.getId(), 0);
			setZogreStage(2, Stop.ZOG_GUARD);
			setZogreStage(3, Stop.ZOG_ENTER);
			client.position = new WorldPoint(2484, 9418, 2);
			visitMidCheckpoint(Stop.ZOG_SKELETON);
			consume(food, 1);
			receiveGhostItem(ItemID.ZOGRE_BRENTLE_VAHN_BACKPACK);
			if (account.isIronman()) client.position = Stop.ZOG_ENTER.destination;
			visitMidCheckpoint(Stop.ZOG_BACKPACK);
			consume(ItemID.ZOGRE_BRENTLE_VAHN_BACKPACK, 1);
			receiveGhostItem(ItemID.ZOGRE_DRAGON_TANKARD);
			receiveGhostItem(ItemID.KNIFE);
			if (account.isIronman())
			{
				visitMidCheckpoint(Stop.ZOG_ENTER);
				client.position = new WorldPoint(2484, 9418, 2);
			}
			visitMidCheckpoint(Stop.ZOG_PAGE);
			receiveGhostItem(ItemID.ZOGRE_NECROMANTIC_PAGE);
			for (int clueStage = 1; clueStage <= 3; clueStage++)
			{
				visitMidCheckpoint(Stop.ZOG_PRISM);
				when(client.client.getVarbitValue(VarbitID.THZFE_PRISMSEARCH)).thenReturn(clueStage);
			}
			assertEquals(1, quantity(ItemID.KNIFE));
			receiveGhostItem(ItemID.ZOGRE_BLACK_PRISM);
			client.position = Stop.ZOG_ENTER.destination;
			visitMidCheckpoint(Stop.ZOG_WIZARD);
			when(client.client.getVarbitValue(VarbitID.THZFE_PRISMSEARCH)).thenReturn(4);
			visitMidCheckpoint(Stop.ZOG_SITHIK);
			when(client.client.getVarbitValue(VarbitID.THZFE_PRISMSEARCH)).thenReturn(5);
			visitMidCheckpoint(Stop.ZOG_HAM);
			receiveGhostItem(ItemID.ZOGRE_HAMBOOK);
			visitMidCheckpoint(Stop.ZOG_NECRO);
			receiveGhostItem(ItemID.ZOGRE_NECROBOOK);
			visitMidCheckpoint(Stop.ZOG_DRAW);
			receiveGhostItem(ItemID.PAPYRUS);
			receiveGhostItem(ItemID.CHARCOAL);
			consume(ItemID.PAPYRUS, 1);
			receiveGhostItem(ItemID.ZOGRE_SITHIK_PORTRAIT_GOOD);
			visitMidCheckpoint(Stop.ZOG_MUG);
			when(client.client.getVarbitValue(VarbitID.THZFE_INNKEEPERMUGSHOWN)).thenReturn(1);
			visitMidCheckpoint(Stop.ZOG_SIGN);
			consume(ItemID.ZOGRE_SITHIK_PORTRAIT_GOOD, 1);
			receiveGhostItem(ItemID.ZOGRE_SITHIK_PORTRAIT_SIGNED);
			showZogreProof();
			setZogreStage(4, Stop.ZOG_TEA);
			consume(ItemID.ZOGRE_OGRE_TRANS_POTION, 1);
			updateBag();
			setZogreStage(6, Stop.ZOG_TRANSFORM);
			client.position = new WorldPoint(2597, 3107, 0);
			when(client.client.getVarbitValue(VarbitID.THZFE_SITHIK_TRANSFORMED)).thenReturn(1);
			visitMidCheckpoint(Stop.ZOG_ANSWERS);
			setZogreStage(8, Stop.ZOG_ANSWERS);
			when(client.client.getVarbitValue(VarbitID.THZFE_MAKECUREDISEASE)).thenReturn(1);
			assertMidCheckpoint(Stop.ZOG_ANSWERS);
			when(client.client.getVarbitValue(VarbitID.THZFE_MAKEBRUTALARROW)).thenReturn(1);
			visitMidCheckpoint(Stop.ZOG_KEY);
			receiveGhostItem(ItemID.ZOGRE_TOMB_ARTEFACT_KEY);
			setZogreStage(10, Stop.ZOG_KEY);
			when(client.client.getVarbitValue(VarbitID.THZFE_MAKECOMPOZOGREBOW)).thenReturn(1);
			client.position = new WorldPoint(2484, 9418, 2);
			visitMidCheckpoint(Stop.ZOG_GATE);
			assertEquals(1, quantity(ItemID.ZOGRE_TOMB_ARTEFACT_KEY));
			client.position = new WorldPoint(2442, 9433, 0);
			visitMidCheckpoint(Stop.ZOG_FIGHT);
			assertTrue(wearing(ItemID.STAFF_OF_AIR));
			assertTrue(client.client.getRealSkillLevel(Skill.MAGIC) >= 39);
			consume(ItemID.EARTHRUNE, 96);
			consume(ItemID.CHAOSRUNE, 48);
			consume(food, 5);
			updateBag();
			setZogreStage(12, Stop.ZOG_RELIC);
			receiveGhostItem(ItemID.ZOGRE_ARTIFACTS);
			client.position = Stop.ZOG_ENTER.destination;
			visitMidCheckpoint(Stop.ZOG_FINISH);
			consume(ItemID.ZOGRE_ARTIFACTS, 1);
			updateBag();
			claimReviewedRewards(quest, 1, Map.of(Skill.FLETCHING, 2_000, Skill.RANGED, 2_000, Skill.HERBLORE, 2_000));
		}

		private void preparePirateChainRunes(int chaosRequired, int earthRequired)
		{
			int chaos = Math.min(chaosRequired, bankStock.getOrDefault(ItemID.CHAOSRUNE, 0));
			int earth = Math.min(earthRequired, bankStock.getOrDefault(ItemID.EARTHRUNE, 0));
			if (chaos > 0) withdrawCombatStock(ItemID.CHAOSRUNE, chaos);
			if (earth > 0) withdrawCombatStock(ItemID.EARTHRUNE, earth);
			int missingChaos = chaosRequired - chaos;
			int missingEarth = earthRequired - earth;
			int coins = missingChaos * 90 + missingEarth * 4;
			if (coins == 0) return;
			withdrawCombatStock(ItemID.COINS, coins);
			client.bankOpen = false;
			client.position = new WorldPoint(3253, 3401, 0); // Use Aubury’s full-stock prices for the shortfall.
			consume(ItemID.COINS, coins);
			if (missingChaos > 0) inventory.merge(ItemID.CHAOSRUNE, missingChaos, Integer::sum);
			if (missingEarth > 0) inventory.merge(ItemID.EARTHRUNE, missingEarth, Integer::sum);
			updateBag();
		}

		private int preparePirateCombatFood(int meals)
		{
			if (bankStock.getOrDefault(ItemID.TROUT, 0) < meals) return prepareCombatFood(meals);
			withdrawCombatStock(ItemID.TROUT, meals);
			return ItemID.TROUT;
		}

		private void showZogreProof()
		{
			visitMidCheckpoint(Stop.ZOG_PROOF);
			for (var entry : Map.of(ItemID.ZOGRE_HAMBOOK, VarbitID.THZFE_SHOWNHAMBOOK, ItemID.ZOGRE_NECROBOOK, VarbitID.THZFE_SHOWNNECROBOOK,
				ItemID.ZOGRE_DRAGON_TANKARD, VarbitID.THZFE_SHOWNTANKARD, ItemID.ZOGRE_SITHIK_PORTRAIT_SIGNED, VarbitID.THZFE_SHOWNSIGNEDPORTRAIT).entrySet())
			{
				assertPackIncludes(Stop.ZOG_PROOF, entry.getKey(), 1);
				when(client.client.getVarbitValue(entry.getValue())).thenReturn(1);
				assertTrue(packFor(Stop.ZOG_PROOF).entries.stream().noneMatch(item -> item.getItemId() == entry.getKey()));
			}
			for (int item : List.of(ItemID.ZOGRE_HAMBOOK, ItemID.ZOGRE_NECROBOOK, ItemID.ZOGRE_DRAGON_TANKARD, ItemID.ZOGRE_SITHIK_PORTRAIT_SIGNED))
				consume(item, 1);
			receiveGhostItem(ItemID.ZOGRE_OGRE_TRANS_POTION);
		}

		private void setZogreStage(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.ZOGRE)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		void finishBraindeathsBrew()
		{
			var quest = QuestHelperQuest.RUM_DEAL;
			openBankAt(DRAYNOR_BANK);
			depositExcept(Set.of());
			if (bankStock.getOrDefault(ItemID.ECTOPHIAL, 0) > 0) withdrawCombatStock(ItemID.ECTOPHIAL, 1);
			if (!account.isIronman())
			{
				withdraw(packFor(Stop.RUM_RAKE), ItemID.RAKE, 1);
				withdraw(packFor(Stop.RUM_PLANT), ItemID.DIBBER, 1);
			}
			boolean useMagic = bankStock.getOrDefault(ItemID.CHAOSRUNE, 0) >= 36;
			if (useMagic)
			{
				assertTrue(wearing(ItemID.STAFF_OF_AIR));
				withdrawCombatStock(ItemID.CHAOSRUNE, 36);
			}
			else
			{
				depositWornEquipment();
				withdrawCombatStock(ItemID.RUNE_SWORD, 1);
				equipGhostItem(ItemID.RUNE_SWORD);
				if (bankStock.getOrDefault(ItemID.SLAYERGUIDE_SLAYER_GLOVES, 0) > 0)
				{
					withdrawCombatStock(ItemID.SLAYERGUIDE_SLAYER_GLOVES, 1);
				}
				else
				{
					withdrawCombatStock(ItemID.COINS, 200);
					client.bankOpen = false;
					client.position = Stop.PORC_SPRIA.destination;
					consume(ItemID.COINS, 200);
					receiveGhostItem(ItemID.SLAYERGUIDE_SLAYER_GLOVES);
				}
				equipGhostItem(ItemID.SLAYERGUIDE_SLAYER_GLOVES);
			}
			if (!client.bankOpen) openBankAt(DRAYNOR_BANK);
			int food = preparePirateCombatFood(7);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RUM_START);
			assertEquals(2, journal.get(QuestHelperQuest.ZOGRE_FLESH_EATERS.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.PRIEST_IN_PERIL.getId()));
			assertTrue(client.client.getRealSkillLevel(Skill.SLAYER) >= 42);
			journal.put(quest.getId(), 0);
			client.position = RumDealProgress.LANDING;
			setRumStage(2, Stop.RUM_SEED);
			receiveGhostItem(ItemID.DEAL_BLINDWEED_SEED);
			if (account.isIronman())
			{
				client.position = new WorldPoint(2147, 5097, 0); // The brewery basement cupboard stocks both tools.
				receiveGhostItem(ItemID.RAKE);
				receiveGhostItem(ItemID.DIBBER);
			}
			setRumStage(3, Stop.RUM_RAKE);
			assertEquals(1, quantity(ItemID.RAKE));
			when(client.client.getVarbitValue(VarbitID.DEAL_FARMING)).thenReturn(3);
			visitMidCheckpoint(Stop.RUM_PLANT);
			assertTrue(client.client.getBoostedSkillLevel(Skill.FARMING) >= 40);
			assertEquals(1, quantity(ItemID.DIBBER));
			consume(ItemID.DEAL_BLINDWEED_SEED, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.DEAL_FARMING)).thenReturn(4);
			setRumStage(4, Stop.RUM_WAIT);
			when(client.client.getVarbitValue(VarbitID.DEAL_FARMING)).thenReturn(5);
			visitMidCheckpoint(Stop.RUM_HARVEST);
			receiveGhostItem(ItemID.DEAL_BLINDWEED);
			setRumStage(5, Stop.RUM_PLANT_REPORT);
			setRumStage(6, Stop.RUM_ADD_PLANT);
			consume(ItemID.DEAL_BLINDWEED, 1);
			updateBag();
			setRumStage(7, Stop.RUM_WATER_REPORT);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			setRumStage(8, Stop.RUM_WATER);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.DEAL_STAGNANT_BUCKET);
			setRumStage(9, Stop.RUM_ADD_WATER);
			consume(ItemID.DEAL_STAGNANT_BUCKET, 1);
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			setRumStage(10, Stop.RUM_SLUG_REPORT);
			receiveGhostItem(ItemID.FISHBOWL_NET);
			fillBraindeathPressureBarrel();
			setRumStage(12, Stop.RUM_SPIRIT_REPORT);
			receiveGhostItem(ItemID.DEAL_WRENCH);
			setRumStage(13, Stop.RUM_BLESS);
			assertTrue(client.client.getBoostedSkillLevel(Skill.PRAYER) >= 47);
			consume(ItemID.DEAL_WRENCH, 1);
			receiveGhostItem(ItemID.DEAL_WRENCH_BLESSED);
			visitMidCheckpoint(Stop.RUM_CONTROL);
			assertTrue(client.client.getBoostedSkillLevel(Skill.CRAFTING) >= 42);
			observeBrewerySpirit(NpcID.DEAL_EVIL_SPIRIT);
			visitMidCheckpoint(Stop.RUM_SPIRIT);
			if (useMagic) consume(ItemID.CHAOSRUNE, 24);
			else
			{
				assertTrue(wearing(ItemID.RUNE_SWORD));
				assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 40);
				assertTrue(client.client.getBoostedSkillLevel(Skill.PRAYER) >= 43);
			}
			consume(food, 4);
			updateBag();
			observeBrewerySpirit(0);
			setRumStage(14, Stop.RUM_SPIDER_REPORT);
			setRumStage(15, Stop.RUM_SPIDER);
			if (useMagic) consume(ItemID.CHAOSRUNE, 12);
			else assertTrue(wearing(ItemID.SLAYERGUIDE_SLAYER_GLOVES));
			receiveGhostItem(ItemID.DEAL_SPIDER_BODY);
			visitMidCheckpoint(Stop.RUM_ADD_SPIDER);
			consume(ItemID.DEAL_SPIDER_BODY, 1);
			updateBag();
			setRumStage(16, Stop.RUM_BREW_REPORT);
			setRumStage(17, Stop.RUM_TAP);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.DEAL_BUCKET_SWILL);
			visitMidCheckpoint(Stop.RUM_DONNIE);
			consume(ItemID.DEAL_BUCKET_SWILL, 1);
			updateBag();
			setRumStage(18, Stop.RUM_FINISH);
			claimReviewedRewards(quest, 2, Map.of(Skill.FISHING, 7_000, Skill.PRAYER, 7_000, Skill.FARMING, 7_000));
			assertEquals(1, quantity(ItemID.DEAL_WRENCH_BLESSED));
		}

		private void fillBraindeathPressureBarrel()
		{
			boolean canFish = client.client.getBoostedSkillLevel(Skill.FISHING) >= 50;
			setRumStage(11, canFish ? Stop.RUM_FISH : Stop.RUM_SWABS);
			assertEquals(5, midRegionalRoute().rumDeal.missingCreatures());
			int catchItem = canFish ? ItemID.DEAL_SLUGLING : ItemID.DEAL_KARAMTHULHU;
			for (int creature = 0; creature < 5; creature++) receiveGhostItem(catchItem);
			visitMidCheckpoint(Stop.RUM_ADD_SLUGS);
			consume(catchItem, 2);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.DEAL_BARREL)).thenReturn(2);
			visitMidCheckpoint(Stop.RUM_ADD_SLUGS);
			assertPackIncludes(Stop.RUM_ADD_SLUGS, catchItem, 3);
			consume(catchItem, 3);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.DEAL_BARREL)).thenReturn(5);
			visitMidCheckpoint(Stop.RUM_LEVER);
		}

		private void setRumStage(int stage, Stop stop)
		{
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_RUM_DEAL.getId())).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void observeBrewerySpirit(int npcId)
		{
			observeReefActor(npcId);
			var world = client.client.getLocalPlayer().getWorldView();
			when(client.client.getTopLevelWorldView()).thenReturn(world);
		}

		void sailWithBillTeach()
		{
			var quest = QuestHelperQuest.CABIN_FEVER;
			if (RumDealProgress.onIsland(client.position))
			{
				assertEquals(1, quantity(ItemID.ECTOPHIAL));
				client.position = new WorldPoint(3659, 3523, 0); // The filled Ectophial returns the player to the Ectofuntus.
			}
			openBankAt(new WorldPoint(3688, 3466, 0));
			depositExcept(Set.of());
			depositWornEquipment();
			int food = preparePirateCombatFood(6);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.CFV_START);
			assertReviewedQuestStart(quest);
			journal.put(quest.getId(), 0);
			cabinStage(10, Stop.CFV_SAIL);
			client.position = CabinFeverProgress.DECK;
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON)).thenReturn(1);
			cabinStage(30, Stop.CFV_SABOTAGE_KIT);
			for (int rope = 0; rope < 4; rope++) receiveGhostItem(ItemID.ROPE);
			receiveGhostItem(ItemID.FEVER_FUSE);
			receiveGhostItem(ItemID.TINDERBOX);
			visitMidCheckpoint(Stop.CFV_SWING_OUT);
			assertTrue(client.client.getRealSkillLevel(Skill.AGILITY) >= 42);
			consume(ItemID.ROPE, 1);
			updateBag();
			client.position = Stop.CFV_ATTACH.destination;
			visitMidCheckpoint(Stop.CFV_ATTACH);
			consume(ItemID.FEVER_FUSE, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FEVER_GUNPOWDER_BARREL)).thenReturn(2);
			visitMidCheckpoint(Stop.CFV_LIGHT);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			when(client.client.getVarbitValue(VarbitID.FEVER_GUNPOWDER_BARREL)).thenReturn(1);
			cabinStage(40, Stop.CFV_SWING_BACK);
			cabinReturnToAdventurous(food);
			visitMidCheckpoint(Stop.CFV_SABOTAGE_REPORT);
			cabinStage(50, Stop.CFV_REPAIR_KIT);
			repairAdventurousHull();
			cabinStage(60, Stop.CFV_REPAIR_REPORT);
			cabinStage(70, Stop.CFV_LOOT_CROSS);
			collectAdventurousPlunder(food);
			cabinStage(80, Stop.CFV_LOOT_REPORT);
			cabinStage(90, Stop.CFV_BARREL);
			receiveGhostItem(ItemID.FEVER_CANNON);
			visitMidCheckpoint(Stop.CFV_RESTORE);
			consume(ItemID.FEVER_CANNON, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON)).thenReturn(2);
			cabinStage(100, Stop.CFV_GUN_REPORT);
			cabinStage(110, Stop.CFV_CANISTER_KIT);
			receiveGhostItem(ItemID.FEVER_CANNON_PROD);
			receiveGhostItem(ItemID.FEVER_CANNISTER);
			receiveGhostItem(ItemID.FEVER_CANNISTER);
			receiveGhostItem(ItemID.FEVER_FUSE);
			receiveGhostItem(ItemID.FEVER_FUSE);
			if (account.isIronman())
			{
				// Resume after a canister was placed into the game cannon before tamping.
				consume(ItemID.FEVER_CANNISTER, 1);
				updateBag();
				when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_AMMO)).thenReturn(2);
				when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_GONNA_BLOW)).thenReturn(1);
				visitMidCheckpoint(Stop.CFV_RESET);
				when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_AMMO)).thenReturn(0);
				when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_GONNA_BLOW)).thenReturn(0);
			}
			fireCabinRound(Stop.CFV_CANISTER, ItemID.FEVER_CANNISTER, 2);
			if (!account.isIronman())
			{
				// The first shot misses and leaves the cannon dirty at the same quest phase.
				cleanCabinCannon();
				fireCabinRound(Stop.CFV_CANISTER, ItemID.FEVER_CANNISTER, 2);
			}
			cabinStage(120, Stop.CFV_BALL_REPORT);
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_CABIN_FEVER.getId())).thenReturn(130);
			cleanCabinCannon();
			visitMidCheckpoint(Stop.CFV_BALL_KIT);
			for (int next = quantity(ItemID.FEVER_FUSE); next < 3; next++) receiveGhostItem(ItemID.FEVER_FUSE);
			for (int next = 0; next < 3; next++) receiveGhostItem(ItemID.FEVER_CANNON_BALL);
			for (int hit = 1; hit <= 3; hit++)
			{
				if (hit > 1) cleanCabinCannon();
				fireCabinRound(Stop.CFV_FINISH, ItemID.FEVER_CANNON_BALL, 1);
			}
			claimReviewedRewards(quest, 2, Map.of(Skill.SMITHING, 7_000, Skill.CRAFTING, 7_000, Skill.AGILITY, 7_000));
			receiveGhostItem(ItemID.FEVER_PIRACY_BOOK);
			// The ending cutscene disembarks at The Other Inn. Walk down to the harbour after it clears.
			client.position = BrainRobberyProgress.MOS_HARBOUR;
			assertNull(midRegionalRoute().cabinFever);
		}

		void collectBillsPay()
		{
			assertEquals(2, journal.get(QuestHelperQuest.CABIN_FEVER.getId()));
			assertTrue(BrainRobberyProgress.mos(client.position));
			assertFalse(collectedCabinFeverPay);
			// Speak to Bill after completing the quest and observe the separate payment.
			inventory.merge(ItemID.COINS, 10_000, Integer::sum);
			updateBag();
			collectedCabinFeverPay = true;
		}

		void completeTheCookAndOpenTheBanquet() throws Exception
		{
			var cook = QuestHelperQuest.COOKS_ASSISTANT;
			var banquet = QuestHelperQuest.RECIPE_FOR_DISASTER_START;
			// The fixture takes Lumbridge Home Teleport after completing the preceding trip.
			openBankAt(new WorldPoint(3209, 3220, 2));
			depositExcept(Set.of());
			client.bankOpen = false;
			client.position = Stop.MEET_COOK.destination;
			assertTrue(queuedIndex(observe(), Stop.MEET_COOK) >= 0);
			assertReviewedQuestStart(cook);
			journal.put(cook.getId(), 0);
			receiveGhostItem(ItemID.POT_EMPTY);
			client.position = new WorldPoint(3209, 9616, 0); // Castle cellar bucket.
			receiveGhostItem(ItemID.BUCKET_EMPTY);
			client.position = new WorldPoint(3177, 3296, 0);
			receiveGhostItem(ItemID.EGG);
			client.position = new WorldPoint(3254, 3275, 0);
			consume(ItemID.BUCKET_EMPTY, 1);
			receiveGhostItem(ItemID.BUCKET_MILK);
			client.position = new WorldPoint(3160, 3293, 0);
			receiveGhostItem(ItemID.GRAIN);
			client.position = new WorldPoint(3166, 3307, 2);
			consume(ItemID.GRAIN, 1);
			client.position = new WorldPoint(3166, 3307, 0);
			consume(ItemID.POT_EMPTY, 1);
			receiveGhostItem(ItemID.POT_FLOUR);
			client.position = Stop.FINISH_COOK.destination;
			assertTrue(queuedIndex(observe(), Stop.FINISH_COOK) >= 0);
			for (int item : List.of(ItemID.EGG, ItemID.BUCKET_MILK, ItemID.POT_FLOUR)) consume(item, 1);
			updateBag();
			claimReviewedRewards(cook, 1, Map.of(Skill.COOKING, 300));

			visitMidCheckpoint(Stop.RFO_START);
			assertReviewedQuestStart(banquet);
			journal.put(banquet.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(1);
			inventory.merge(ItemID.COINS, 100, Integer::sum); // Budget issued by the Cook for the ingredients.
			updateBag();
			var ingredients = Map.of(Stop.RFO_NEWT, ItemID.EYE_OF_NEWT, Stop.RFO_ALE, ItemID.GREENMANS_ALE,
				Stop.RFO_TOMATO, ItemID.ROTTEN_TOMATO);
			var prices = Map.of(Stop.RFO_NEWT, 3, Stop.RFO_ALE, 10, Stop.RFO_TOMATO, 1);
			for (var stop : List.of(Stop.RFO_TOMATO, Stop.RFO_NEWT, Stop.RFO_ALE))
			{
				var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
				assertTrue(plan.chains.stream().anyMatch(chain -> chain.contains(stop)));
				client.position = stop.destination;
				consume(ItemID.COINS, prices.get(stop));
				receiveGhostItem(ingredients.get(stop));
			}
			visitMidCheckpoint(Stop.RFO_FRUIT);
			consume(ItemID.COINS, 14); // Two lemons, an orange and a pineapple, plus a knife.
			for (int item : List.of(ItemID.LEMON, ItemID.LEMON, ItemID.ORANGE, ItemID.PINEAPPLE, ItemID.KNIFE,
				ItemID.COCKTAIL_SHAKER, ItemID.COCKTAIL_GLASS_EMPTY)) receiveGhostItem(item);
			assertTrue(client.client.getBoostedSkillLevel(Skill.COOKING) >= 6);
			for (int item : List.of(ItemID.LEMON, ItemID.ORANGE, ItemID.PINEAPPLE, ItemID.COCKTAIL_SHAKER)) consume(item, 1);
			receiveGhostItem(ItemID.UNFINISHED_FRUIT_BLAST1);
			consume(ItemID.LEMON, 1);
			receiveGhostItem(ItemID.LEMON_SLICES);
			for (int item : List.of(ItemID.COCKTAIL_GLASS_EMPTY, ItemID.LEMON_SLICES, ItemID.UNFINISHED_FRUIT_BLAST1)) consume(item, 1);
			receiveGhostItem(ItemID.COCKTAIL_SHAKER);
			receiveGhostItem(ItemID.FRUIT_BLAST);
			visitMidCheckpoint(Stop.RFO_ASHES);
			receiveGhostItem(ItemID.ASHES);
			visitMidCheckpoint(Stop.RFO_DIRTY);
			consume(ItemID.ASHES, 1);
			consume(ItemID.FRUIT_BLAST, 1);
			receiveGhostItem(ItemID.HUNDRED_FRUIT_BLAST);
			visitMidCheckpoint(Stop.RFO_HAND_IN);
			for (int item : ingredients.values()) consume(item, 1);
			consume(ItemID.HUNDRED_FRUIT_BLAST, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(2);
			visitMidCheckpoint(Stop.RFO_FINISH);
			// The aggregate RFD journal stays started. Only the opening chapter’s varbit completes.
			when(client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
			recordReviewedRewards(banquet, 1, Map.of());
			assertMidCheckpoint(Stop.RFD_P_INSPECT);
		}

		void freeTheLumbridgeGuide()
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_LUMBRIDGE_GUIDE;
			int stage = VarbitID._100GUIDE_PROG;
			assertEquals(3, client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR));
			assertReviewedQuestStart(quest);
			int cookingBefore = client.observedXp(Skill.COOKING);
			int magicBefore = client.observedXp(Skill.MAGIC);
			openBankAt(new WorldPoint(3209, 3220, 2));
			depositExcept(Set.of());
			var prices = Map.of(ItemID.EGG, 5, ItemID.BUCKET_MILK, 7, ItemID.POT_FLOUR, 13, ItemID.CAKE_TIN, 13);
			var preparation = packFor(Stop.RFD_L_INSPECT);
			int cost = 0;
			for (int item : prices.keySet())
			{
				if (bankStock.getOrDefault(item, 0) > 0) withdraw(preparation, item, 1);
				else cost += prices.get(item);
			}
			if (cost > 0) withdrawCombatStock(ItemID.COINS, cost);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_L_INSPECT);
			assertTrue(client.client.getBoostedSkillLevel(Skill.COOKING) >= 40);
			when(client.client.getVarbitValue(stage)).thenReturn(1);
			client.position = new WorldPoint(3218, 9623, 0); // Culinaromancer’s food chest in the castle cellar.
			var missing = packFor(Stop.RFD_L_TRAILBORN);
			for (var entry : prices.entrySet())
			{
				int item = entry.getKey();
				if (quantity(item) > 0) continue;
				assertTrue(missing.entries.stream().anyMatch(supply -> supply.getItemId() == item
					&& supply.getAction() == TripSupplies.Action.BUY));
				consume(ItemID.COINS, entry.getValue());
				receiveGhostItem(item);
			}
			visitMidCheckpoint(Stop.RFD_L_TRAILBORN);
			when(client.client.getVarbitValue(stage)).thenReturn(2);
			var quizzes = List.of(Stop.RFD_L_EGG, Stop.RFD_L_MILK, Stop.RFD_L_FLOUR);
			var ingredients = List.of(ItemID.EGG, ItemID.BUCKET_MILK, ItemID.POT_FLOUR);
			var enchanted = List.of(ItemID._100GUIDE_EGG, ItemID._100GUIDE_BUCKET_MILK, ItemID._100GUIDE_POT_FLOUR);
			for (int i = 0; i < quizzes.size(); i++)
			{
				visitMidCheckpoint(quizzes.get(i));
				assertTrue(packFor(quizzes.get(i)).entries.stream().allMatch(entry ->
					entry.getAction() == TripSupplies.Action.KEEP || entry.getAction() == TripSupplies.Action.READY));
				client.position = new WorldPoint(2579, 4625, 0); // Observe the private quiz scene.
				assertTrue(midRegionalRoute().feastRescue.insideFor(quizzes.get(i)));
				consume(ingredients.get(i), 1);
				receiveGhostItem(enchanted.get(i)); // The player answered that quiz correctly.
				client.position = quizzes.get(i).destination;
			}
			when(client.client.getVarbitValue(stage)).thenReturn(3);
			visitMidCheckpoint(Stop.RFD_L_MIX);
			assertTrue(client.client.getBoostedSkillLevel(Skill.COOKING) >= 40);
			for (int item : enchanted) consume(item, 1);
			consume(ItemID.CAKE_TIN, 1);
			receiveGhostItem(ItemID._100GUIDE_GUIDECAKE_UNCOOKED);
			visitMidCheckpoint(Stop.RFD_L_BAKE);
			assertTrue(client.client.getBoostedSkillLevel(Skill.COOKING) >= 40);
			consume(ItemID._100GUIDE_GUIDECAKE_UNCOOKED, 1);
			receiveGhostItem(ItemID._100GUIDE_GUIDECAKE);
			receiveGhostItem(ItemID.CAKE_TIN);
			visitMidCheckpoint(Stop.RFD_L_FINISH);
			assertEquals(cookingBefore, client.observedXp(Skill.COOKING));
			assertEquals(magicBefore, client.observedXp(Skill.MAGIC));
			consume(ItemID._100GUIDE_GUIDECAKE, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			recordReviewedRewards(quest, 1, Map.of(Skill.COOKING, 2_500, Skill.MAGIC, 2_500));
			assertEquals(cookingBefore + 2_500, client.observedXp(Skill.COOKING));
			assertEquals(magicBefore + 2_500, client.observedXp(Skill.MAGIC));
		}

		void freeTheGoblinGenerals()
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_WARTFACE_AND_BENTNOZE;
			int stage = VarbitID._100GOBLIN;
			assertReviewedQuestStart(quest);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			var preparation = packFor(Stop.RFD_G_INSPECT);
			for (var entry : preparation.entries)
			{
				if (entry.getAction() == TripSupplies.Action.WITHDRAW)
					withdraw(preparation, entry.getItemId(), entry.getQuantity());
			}
			buyCompromiseSupplies();
			assertTrue(packFor(Stop.RFD_G_CHEF).entries.stream().allMatch(entry ->
				entry.getAction() == TripSupplies.Action.KEEP || entry.getAction() == TripSupplies.Action.READY));
			visitMidCheckpoint(Stop.RFD_G_INSPECT);
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			visitMidCheckpoint(Stop.RFD_G_CHEF);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.RFD_G_CHARCOAL);
			consume(quantity(ItemID.CHARCOAL) > 0 ? ItemID.CHARCOAL : ItemID.GROUND_CHARCOAL, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(15); // The kitchen changes scene after the explosion.
			visitMidCheckpoint(Stop.RFD_G_REQUEST);
			when(client.client.getVarbitValue(stage)).thenReturn(30);
			if (quantity(ItemID._100GOBLIN_SOGGY_BREAD) == 0)
			{
				visitMidCheckpoint(Stop.RFD_G_BREAD);
				consume(ItemID.BREAD, 1);
				consume(ItemID.BUCKET_WATER, 1);
				receiveGhostItem(ItemID.BUCKET_EMPTY);
				receiveGhostItem(ItemID._100GOBLIN_SOGGY_BREAD);
			}
			if (quantity(ItemID._100GOBLIN_DYED_ORANGES) == 0)
			{
				visitMidCheckpoint(Stop.RFD_G_ORANGE);
				if (quantity(ItemID.ORANGE_SLICES) == 0)
				{
					assertEquals(1, quantity(ItemID.KNIFE));
					consume(ItemID.ORANGE, 1);
					receiveGhostItem(ItemID.ORANGE_SLICES);
				}
				int dye = List.of(ItemID.BLUEDYE, ItemID.GREENDYE, ItemID.PURPLEDYE, ItemID.GOLEM_INK).stream()
					.filter(item -> quantity(item) > 0).findFirst().orElseThrow();
				consume(dye, 1);
				consume(ItemID.ORANGE_SLICES, 1);
				receiveGhostItem(ItemID._100GOBLIN_DYED_ORANGES);
			}
			if (quantity(ItemID._100GOBLIN_SPICEY_MAGGOTS) == 0)
			{
				visitMidCheckpoint(Stop.RFD_G_BAIT);
				assertTrue(quantity(ItemID.GNOME_SPICE) > 0 || quantity(ItemID.SPICESPOT) > 0);
				consume(ItemID.FISHING_BAIT, 1);
				receiveGhostItem(ItemID._100GOBLIN_SPICEY_MAGGOTS);
			}
			visitMidCheckpoint(Stop.RFD_G_SLOP);
			for (int item : List.of(ItemID._100GOBLIN_SOGGY_BREAD, ItemID._100GOBLIN_DYED_ORANGES, ItemID._100GOBLIN_SPICEY_MAGGOTS))
				consume(item, 1);
			receiveGhostItem(ItemID._100GOBLIN_COMPROMISE_MUSH);
			when(client.client.getVarbitValue(stage)).thenReturn(35);
			visitMidCheckpoint(Stop.RFD_G_FINISH);
			consume(ItemID._100GOBLIN_COMPROMISE_MUSH, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(40);
			recordReviewedRewards(quest, 1, Map.of(Skill.COOKING, 1_000, Skill.CRAFTING, 1_000, Skill.FARMING, 1_000));
		}

		private void buyCompromiseSupplies()
		{
			boolean charcoal = quantity(ItemID.CHARCOAL) + quantity(ItemID.GROUND_CHARCOAL) == 0;
			boolean bread = quantity(ItemID.BREAD) == 0 && quantity(ItemID._100GOBLIN_SOGGY_BREAD) == 0;
			boolean water = quantity(ItemID.BUCKET_WATER) == 0 && quantity(ItemID._100GOBLIN_SOGGY_BREAD) == 0;
			boolean bucket = water && bankStock.getOrDefault(ItemID.BUCKET_EMPTY, 0) == 0;
			boolean orange = quantity(ItemID.ORANGE_SLICES) + quantity(ItemID.ORANGE) == 0 && quantity(ItemID._100GOBLIN_DYED_ORANGES) == 0;
			boolean knife = (orange || quantity(ItemID.ORANGE) > 0) && quantity(ItemID.KNIFE) == 0;
			boolean maggots = quantity(ItemID._100GOBLIN_SPICEY_MAGGOTS) == 0;
			boolean bait = maggots && quantity(ItemID.FISHING_BAIT) == 0;
			boolean spice = maggots && quantity(ItemID.GNOME_SPICE) + quantity(ItemID.SPICESPOT) == 0;
			int cost = (charcoal ? 58 : 0) + (bread ? 12 : 0) + (bucket ? 2 : 0) + (orange ? 2 : 0)
				+ (knife ? 6 : 0) + (bait ? 3 : 0) + (spice ? 2 : 0);
			if (cost > 0) withdrawCombatStock(ItemID.COINS, cost);
			if (water && !bucket) withdrawCombatStock(ItemID.BUCKET_EMPTY, 1);
			client.bankOpen = false;
			if (charcoal)
			{
				assertEquals(2, journal.get(QuestHelperQuest.THE_GIANT_DWARF.getId()));
				client.position = new WorldPoint(3138, 3505, 0); // Free minecart to Keldagrim from the Grand Exchange.
				client.position = new WorldPoint(2831, 10183, 0); // Keldagrim arrival. The fixture abstracts the local walk to Gunslik.
				consume(ItemID.COINS, 58);
				receiveGhostItem(ItemID.CHARCOAL);
				client.position = new WorldPoint(3138, 3505, 0);
			}
			if (bread)
			{
				client.position = new WorldPoint(2669, 3310, 0);
				consume(ItemID.COINS, 12);
				receiveGhostItem(ItemID.BREAD);
			}
			if (water)
			{
				client.position = new WorldPoint(3218, 9623, 0);
				if (bucket)
				{
					consume(ItemID.COINS, 2);
					receiveGhostItem(ItemID.BUCKET_EMPTY);
				}
				client.position = Stop.FINISH_COOK.destination;
				consume(ItemID.BUCKET_EMPTY, 1);
				receiveGhostItem(ItemID.BUCKET_WATER);
			}
			if (bait)
			{
				client.position = new WorldPoint(3013, 3223, 0);
				consume(ItemID.COINS, 3);
				receiveGhostItem(ItemID.FISHING_BAIT);
			}
			if (orange || knife || spice)
			{
				client.position = Stop.RFO_FRUIT.destination;
				if (orange)
				{
					consume(ItemID.COINS, 2);
					receiveGhostItem(ItemID.ORANGE);
				}
				if (knife)
				{
					consume(ItemID.COINS, 6);
					receiveGhostItem(ItemID.KNIFE);
				}
				if (spice)
				{
					consume(ItemID.COINS, 2);
					receiveGhostItem(ItemID.GNOME_SPICE);
				}
			}
			if (quantity(ItemID._100GOBLIN_DYED_ORANGES) == 0
				&& List.of(ItemID.BLUEDYE, ItemID.GREENDYE, ItemID.PURPLEDYE, ItemID.GOLEM_INK).stream().noneMatch(item -> quantity(item) > 0))
			{
				client.position = new WorldPoint(2600, 3240, 0); // Observe the purple dye spawn north of the Clock Tower.
				receiveGhostItem(ItemID.PURPLEDYE);
			}
		}

		void winTheFishingContest()
		{
			var quest = QuestHelperQuest.FISHING_CONTEST;
			int stage = QuestVarPlayer.QUEST_FISHING_CONTEST.getId();
			int fishingBefore = client.observedXp(Skill.FISHING);
			assertReviewedQuestStart(quest);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			int rod = DwarvenProgress.CONTEST_RODS.stream().filter(item -> bankStock.getOrDefault(item, 0) > 0)
				.findFirst().orElse(0);
			withdrawCombatStock(ItemID.COINS, rod == 0 ? 10 : 5);
			boolean bankedSpade = bankStock.getOrDefault(ItemID.SPADE, 0) > 0;
			if (bankedSpade) withdrawCombatStock(ItemID.SPADE, 1);
			if (rod != 0) withdrawCombatStock(rod, 1);
			client.bankOpen = false;
			if (!bankedSpade)
			{
				client.position = new WorldPoint(2990, 3376, 0); // Falador estate agent’s office spade.
				receiveGhostItem(ItemID.SPADE);
			}
			visitMidCheckpoint(Stop.FISHCON_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(1);
			receiveGhostItem(ItemID.FISHING_COMPETITION_PASS);
			visitMidCheckpoint(Stop.FISHCON_GARLIC);
			receiveGhostItem(ItemID.GARLIC);
			visitMidCheckpoint(Stop.FISHCON_WORMS);
			assertEquals(1, quantity(ItemID.SPADE));
			receiveGhostItem(ItemID.RED_VINE_WORM);
			receiveGhostItem(ItemID.RED_VINE_WORM);
			if (rod == 0)
			{
				visitMidCheckpoint(Stop.FISHCON_ROD);
				consume(ItemID.COINS, 5);
				receiveGhostItem(ItemID.FISHING_ROD);
				rod = ItemID.FISHING_ROD;
			}
			visitMidCheckpoint(Stop.FISHCON_ENTER);
			assertTrue(packFor(Stop.FISHCON_ENTER).entries.stream()
				.allMatch(entry -> entry.getAction() == TripSupplies.Action.KEEP || entry.getAction() == TripSupplies.Action.READY));
			client.position = new WorldPoint(2641, 3441, 0); // Morris admits the holder of the contest pass.
			visitMidCheckpoint(Stop.FISHCON_PIPE);
			consume(ItemID.GARLIC, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FISHINGCOMPO_STRANGER)).thenReturn(1);
			visitMidCheckpoint(Stop.FISHCON_FEE);
			consume(ItemID.COINS, 5);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.FISHCON_CATCH);
			assertEquals(1, quantity(rod));
			consume(ItemID.RED_VINE_WORM, 1);
			receiveGhostItem(ItemID.RAW_GIANT_CARP);
			when(client.client.getVarpValue(stage)).thenReturn(3);
			visitMidCheckpoint(Stop.FISHCON_CARP);
			consume(ItemID.RAW_GIANT_CARP, 1);
			receiveGhostItem(ItemID.HEMENSTER_FISHING_TROPHY);
			when(client.client.getVarpValue(stage)).thenReturn(4);
			visitMidCheckpoint(Stop.FISHCON_FINISH);
			assertEquals(fishingBefore, client.observedXp(Skill.FISHING));
			consume(ItemID.HEMENSTER_FISHING_TROPHY, 1);
			updateBag();
			claimReviewedRewards(quest, 1, Map.of(Skill.FISHING, 2_437));
		}

		void freeTheMountainDwarf()
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_DWARF;
			int stage = VarbitID.HUNDRED_DWARF_QUEST;
			assertReviewedQuestStart(quest);
			int cookingBefore = client.observedXp(Skill.COOKING);
			int slayerBefore = client.observedXp(Skill.SLAYER);
			openBankAt(new WorldPoint(3209, 3220, 2));
			depositExcept(Set.of());
			depositWornEquipment();
			var kit = packFor(Stop.RFD_D_ROHAK);
			int cash = 316;
			var groceries = Map.of(ItemID.EGG, 5, ItemID.POT_FLOUR, 13, ItemID.BUCKET_MILK, 7);
			for (var item : groceries.entrySet())
			{
				if (bankStock.getOrDefault(item.getKey(), 0) > 0) withdraw(kit, item.getKey(), 1);
				else cash += item.getValue();
			}
			boolean filledBowl = bankStock.getOrDefault(ItemID.BOWL_WATER, 0) > 0;
			boolean emptyBowl = !filledBowl && bankStock.getOrDefault(ItemID.BOWL_EMPTY, 0) > 0;
			if (filledBowl) withdraw(kit, ItemID.BOWL_WATER, 1);
			else if (emptyBowl) withdrawCombatStock(ItemID.BOWL_EMPTY, 1);
			else cash += 5; // The Culinaromancer’s Chest sells an ordinary bowl.
			int gloves = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE, ItemID.LEATHER_GLOVES).stream()
				.filter(item -> bankStock.getOrDefault(item, 0) > 0).findFirst().orElse(0);
			if (gloves != 0) withdraw(kit, gloves, 1);
			if (gloves == 0 || gloves == ItemID.LEATHER_GLOVES)
			{
				withdrawCombatStock(ItemID.RUNE_SWORD, 1);
				assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 40);
				equipGhostItem(ItemID.RUNE_SWORD);
			}
			withdrawCombatStock(ItemID.COINS, cash);
			client.bankOpen = false;
			client.position = new WorldPoint(3218, 9623, 0);
			for (var item : groceries.entrySet())
			{
				if (quantity(item.getKey()) > 0) continue;
				consume(ItemID.COINS, item.getValue());
				receiveGhostItem(item.getKey());
			}
			if (!filledBowl)
			{
				if (!emptyBowl)
				{
					consume(ItemID.COINS, 5);
					receiveGhostItem(ItemID.BOWL_EMPTY);
				}
				client.position = Stop.FINISH_COOK.destination;
				consume(ItemID.BOWL_EMPTY, 1);
				receiveGhostItem(ItemID.BOWL_WATER);
			}
			visitMidCheckpoint(Stop.RFD_D_INSPECT);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.RFD_D_RECIPE);
			consume(ItemID.COINS, 200);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_DWARF_BEER)).thenReturn(1);
			visitMidCheckpoint(Stop.RFD_D_ALES);
			if (account.isIronman()) client.position = new WorldPoint(2898, 3545, 0); // Free ales at the Toad and Chicken.
			else consume(ItemID.COINS, 12);
			for (int i = 0; i < 4; i++) receiveGhostItem(ItemID.ASGARNIAN_ALE);
			consume(ItemID.ASGARNIAN_ALE, 4);
			consume(ItemID.COINS, 4);
			for (int i = 0; i < 4; i++) receiveGhostItem(ItemID.HUNDRED_DWARF_ASGARNIAN_ALE);
			if (gloves == 0)
			{
				client.position = new WorldPoint(3096, 3495, 0); // The leather gloves spawn near Edgeville bank.
				gloves = ItemID.LEATHER_GLOVES;
				receiveGhostItem(gloves);
			}
			assertTrue(packFor(Stop.RFD_D_ROHAK).entries.stream().allMatch(entry ->
				entry.getAction() == TripSupplies.Action.KEEP || entry.getAction() == TripSupplies.Action.READY));
			client.position = DwarvenProgress.EAST_TUNNEL;
			visitMidCheckpoint(Stop.RFD_D_ROHAK);
			assertTrue(DwarvenProgress.inTunnel(client.position));
			consume(ItemID.HUNDRED_DWARF_ASGARNIAN_ALE, 4);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_DWARF_DRUNK)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(30);
			updateBag();
			visitMidCheckpoint(Stop.RFD_D_ORDER);
			when(client.client.getVarbitValue(stage)).thenReturn(40);
			visitMidCheckpoint(Stop.RFD_D_PAY);
			consume(ItemID.COINS, 100);
			for (int item : List.of(ItemID.EGG, ItemID.POT_FLOUR, ItemID.BUCKET_MILK, ItemID.BOWL_WATER)) consume(item, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			visitMidCheckpoint(Stop.RFD_D_CAKE);
			equipGhostItem(gloves);
			if (gloves == ItemID.LEATHER_GLOVES)
			{
				receiveGhostItem(ItemID.HUNDRED_DWARF_HOT_ROCKCAKE);
				assertMidCheckpoint(Stop.RFD_D_ICEFIEND);
				var exit = DwarvenProgress.passage(client.position, Stop.RFD_D_ICEFIEND.destination);
				assertNotNull(exit);
				client.position = exit.arrival;
				visitMidCheckpoint(Stop.RFD_D_ICEFIEND);
				assertTrue(wearing(ItemID.RUNE_SWORD));
				consume(ItemID.HUNDRED_DWARF_HOT_ROCKCAKE, 1); // Observe the cake cooling after the icefiend encounter.
			}
			receiveGhostItem(ItemID.HUNDRED_DWARF_COOL_ROCKCAKE);
			visitMidCheckpoint(Stop.RFD_D_FINISH);
			consume(ItemID.HUNDRED_DWARF_COOL_ROCKCAKE, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(60);
			recordReviewedRewards(quest, 1, Map.of(Skill.COOKING, 1_000, Skill.SLAYER, 1_000));
			assertEquals(cookingBefore + 1_000, client.observedXp(Skill.COOKING));
			assertEquals(slayerBefore + 1_000, client.observedXp(Skill.SLAYER));
		}

		void freeSkrach()
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_SKRACH_UGLOGWEE;
			int stage = VarbitID._100_OGRE_PROG;
			assertReviewedQuestStart(quest);
			openBankAt(new WorldPoint(3209, 3220, 2));
			depositExcept(Set.of());
			depositWornEquipment();
			var kit = packFor(Stop.RFD_S_INSPECT);
			int axe = kit.entries.stream().mapToInt(TripSupplies.Entry::getItemId)
				.filter(ItemCollections.AXES.getItems()::contains).findFirst().orElseThrow();
			int skrachPickaxe = kit.entries.stream().mapToInt(TripSupplies.Entry::getItemId)
				.filter(ItemCollections.PICKAXES.getItems()::contains).findFirst().orElseThrow();
			prepareSkrachSupplies(kit, axe, skrachPickaxe);

			visitMidCheckpoint(Stop.RFD_S_INSPECT);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.RFD_S_RANTZ);
			if (quantity(ItemID.OGRE_BOW) == 0)
			{
				consume(ItemID.COINS, 550);
				receiveGhostItem(ItemID.OGRE_BOW);
			}
			if (quantity(ItemID.OGRE_ARROW) == 0)
			{
				// Gather near Rantz and use the minimum yield of two shafts per log and two tips per bone.
				client.position = new WorldPoint(2598, 2974, 0);
				for (int i = 0; i < 3; i++)
				{
					receiveGhostItem(ItemID.ACHEY_TREE_LOGS);
					receiveGhostItem(ItemID.WOLF_BONES);
				}
				assertTrue(client.client.getBoostedSkillLevel(Skill.FLETCHING) >= 5);
				assertEquals(1, quantity(ItemID.KNIFE));
				assertEquals(1, quantity(ItemID.CHISEL));
				consume(ItemID.ACHEY_TREE_LOGS, 3);
				consume(ItemID.WOLF_BONES, 3);
				consume(ItemID.FEATHER, 24);
				inventory.merge(ItemID.OGRE_ARROW, 6, Integer::sum);
				updateBag();
			}
			if (quantity(ItemID.RAW_CHOMPY) == 0)
			{
				// Recover bellows, inflate a swamp toad and use it as bait before leaving Feldip Hills.
				client.position = Stop.RFD_S_BELLOWS.destination;
				receiveGhostItem(ItemID.EMPTY_OGRE_BELLOWS);
				client.position = Stop.RFD_S_SWAMP.destination;
				consume(ItemID.EMPTY_OGRE_BELLOWS, 1);
				receiveGhostItem(ItemID.FILLED_OGRE_BELLOW2);
				receiveGhostItem(ItemID.BLOATED_TOAD);
				client.position = Stop.RFD_S_JUBBLY.destination;
				assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= 30);
				equipGhostItem(ItemID.OGRE_BOW);
				consume(ItemID.BLOATED_TOAD, 1);
				consume(ItemID.OGRE_ARROW, 3); // Simulate several hits on the chompy.
				receiveGhostItem(ItemID.RAW_CHOMPY);
			}
			when(client.client.getVarbitValue(stage)).thenReturn(30);
			visitMidCheckpoint(Stop.RFD_S_COAST);
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			visitMidCheckpoint(Stop.RFD_S_FELL);
			assertEquals(1, quantity(axe));
			when(client.client.getVarbitValue(stage)).thenReturn(60);
			visitMidCheckpoint(Stop.RFD_S_BOAT);
			when(client.client.getVarbitValue(stage)).thenReturn(70);
			visitMidCheckpoint(Stop.RFD_S_SIGNAL);
			when(client.client.getVarbitValue(stage)).thenReturn(80);
			assertMidCheckpoint(Stop.RFD_S_CHOMPY);
			client.position = PORT_SARIM;
			consume(ItemID.COINS, 30);
			updateBag();
			client.position = new WorldPoint(2956, 3146, 0); // Arrive at Musa Point by ferry before walking west.
			visitMidCheckpoint(Stop.RFD_S_CHOMPY);
			assertTrue(client.client.getBoostedSkillLevel(Skill.FIREMAKING) >= 20);
			assertTrue(client.client.getBoostedSkillLevel(Skill.COOKING) >= 30);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			consume(ItemID.LOGS, 1);
			consume(ItemID.RAW_CHOMPY, 1);
			consume(ItemID.SPIT_IRON, 1);
			receiveGhostItem(ItemID.SPIT_SKEWERED_CHOMPY);
			consume(ItemID.SPIT_SKEWERED_CHOMPY, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(90);
			visitMidCheckpoint(Stop.RFD_S_RETURN);
			client.position = Stop.RFD_S_SIGNAL.destination; // The children return to the carved boat landing.
			visitMidCheckpoint(Stop.RFD_S_REPORT);
			when(client.client.getVarbitValue(stage)).thenReturn(110);

			if (quantity(ItemID.FILLED_OGRE_BELLOW2) == 0)
			{
				visitMidCheckpoint(Stop.RFD_S_BELLOWS);
				receiveGhostItem(ItemID.EMPTY_OGRE_BELLOWS);
			}
			visitMidCheckpoint(Stop.RFD_S_SWAMP);
			if (quantity(ItemID.EMPTY_OGRE_BELLOWS) > 0) consume(ItemID.EMPTY_OGRE_BELLOWS, 1);
			else consume(ItemID.FILLED_OGRE_BELLOW2, 1);
			receiveGhostItem(ItemID.FILLED_OGRE_BELLOW2);
			receiveGhostItem(ItemID.BLOATED_TOAD);
			visitMidCheckpoint(Stop.RFD_S_ROCK);
			assertEquals(1, quantity(skrachPickaxe));
			receiveGhostItem(ItemID.SWAMPROCKS1);
			visitMidCheckpoint(Stop.RFD_S_BALLOON);
			for (int item : List.of(ItemID.FILLED_OGRE_BELLOW2, ItemID.BLOATED_TOAD,
				ItemID.SWAMPROCKS1, ItemID.BALL_OF_WOOL))
			{
				consume(item, 1);
			}
			receiveGhostItem(ItemID.FILLED_OGRE_BELLOW1);
			receiveGhostItem(ItemID._100_JUBBLY_BALLOON_TOAD_BROWN);
			visitMidCheckpoint(Stop.RFD_S_JUBBLY);
			assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= 30);
			if (!wearing(ItemID.OGRE_BOW)) equipGhostItem(ItemID.OGRE_BOW);
			consume(ItemID._100_JUBBLY_BALLOON_TOAD_BROWN, 1);
			consume(ItemID.OGRE_ARROW, 3); // Simulate several hits and plucking the jubbly.
			receiveGhostItem(ItemID._100_JUBBLY_MEAT_RAW);
			visitMidCheckpoint(Stop.RFD_S_COOK);
			assertTrue(client.client.getBoostedSkillLevel(Skill.COOKING) >= 41);
			consume(ItemID._100_JUBBLY_MEAT_RAW, 1);
			receiveGhostItem(ItemID._100_JUBBLY_MEAT_COOKED);
			int beforeRoast = client.observedXp(Skill.COOKING);
			client.xp.put(Skill.COOKING, beforeRoast + 160);
			when(client.client.getVarbitValue(stage)).thenReturn(160);
			visitMidCheckpoint(Stop.RFD_S_FINISH);
			consume(ItemID._100_JUBBLY_MEAT_COOKED, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(170);
			recordReviewedRewards(quest, 1, Map.of(Skill.COOKING, 1_500, Skill.CRAFTING, 1_500,
				Skill.RANGED, 1_500, Skill.WOODCUTTING, 1_500));
			assertEquals(beforeRoast + 160 + 1_500, client.observedXp(Skill.COOKING));
		}

		private void prepareSkrachSupplies(TripSupplies.Pack kit, int axe, int skrachPickaxe)
		{
			for (var entry : kit.entries)
			{
				if (entry.getAction() == TripSupplies.Action.WITHDRAW && entry.getItemId() != ItemID.COINS)
					withdraw(kit, entry.getItemId(), entry.getQuantity());
			}
			boolean makeSpit = quantity(ItemID.SPIT_IRON) == 0;
			boolean makeArrows = quantity(ItemID.OGRE_ARROW) == 0;
			var generalStore = new LinkedHashMap<Integer, Integer>();
			if (quantity(ItemID.TINDERBOX) == 0) generalStore.put(ItemID.TINDERBOX, 1);
			if (makeSpit && quantity(ItemID.HAMMER) == 0)
			{
				if (bankStock.getOrDefault(ItemID.HAMMER, 0) > 0) withdrawCombatStock(ItemID.HAMMER, 1);
				else generalStore.put(ItemID.HAMMER, 1);
			}
			if (makeArrows && quantity(ItemID.KNIFE) == 0) generalStore.put(ItemID.KNIFE, 7);
			if (makeArrows && quantity(ItemID.CHISEL) == 0) generalStore.put(ItemID.CHISEL, 1);
			boolean buyFeathers = makeArrows && quantity(ItemID.FEATHER) < 24;
			boolean buyAxe = quantity(axe) == 0;
			boolean buyPickaxe = quantity(skrachPickaxe) == 0;
			boolean makeWool = quantity(ItemID.BALL_OF_WOOL) == 0;
			if (makeWool) generalStore.put(ItemID.SHEARS, 1);
			if (makeSpit && quantity(ItemID.IRON_BAR) == 0 && bankStock.getOrDefault(ItemID.IRON_BAR, 0) > 0)
				withdrawCombatStock(ItemID.IRON_BAR, 1);
			int coins = 30 + (quantity(ItemID.OGRE_BOW) == 0 ? 600 : 0)
				+ (buyAxe ? 16 : 0) + (buyPickaxe ? 1 : 0) + (buyFeathers ? 200 : 0)
				+ generalStore.values().stream().mapToInt(Integer::intValue).sum();
			withdrawCombatStock(ItemID.COINS, coins);
			client.bankOpen = false;
			client.position = new WorldPoint(3212, 3247, 0);
			for (var item : generalStore.entrySet())
			{
				consume(ItemID.COINS, item.getValue());
				receiveGhostItem(item.getKey());
			}
			if (buyAxe)
			{
				client.position = new WorldPoint(3230, 3203, 0); // Bob’s Brilliant Axes.
				consume(ItemID.COINS, 16);
				receiveGhostItem(ItemID.BRONZE_AXE);
			}
			if (buyPickaxe)
			{
				client.position = new WorldPoint(2995, 9836, 0); // Nurmof’s shop in the Dwarven Mine.
				consume(ItemID.COINS, 1);
				receiveGhostItem(ItemID.BRONZE_PICKAXE);
			}
			if (buyFeathers)
			{
				client.position = Stop.HE_GERRANT.destination;
				consume(ItemID.COINS, 200);
				inventory.merge(ItemID.FEATHER, 100, Integer::sum);
				updateBag();
			}
			if (makeWool)
			{
				client.position = new WorldPoint(3201, 3268, 0); // Sheep at Fred’s farm.
				assertEquals(1, quantity(ItemID.SHEARS));
				receiveGhostItem(ItemID.WOOL);
				client.position = new WorldPoint(3209, 3213, 1);
				consume(ItemID.WOOL, 1);
				receiveGhostItem(ItemID.BALL_OF_WOOL);
			}
			if (makeSpit)
			{
				if (quantity(ItemID.IRON_BAR) == 0)
				{
					client.position = new WorldPoint(2970, 3239, 0); // Rimmington mine.
					assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 15);
					assertEquals(1, quantity(skrachPickaxe));
					receiveGhostItem(ItemID.IRON_ORE);
					client.position = new WorldPoint(2975, 3369, 0); // Falador furnace.
					assertTrue(client.client.getBoostedSkillLevel(Skill.SMITHING) >= 15);
					consume(ItemID.IRON_ORE, 1);
					receiveGhostItem(ItemID.IRON_BAR); // Simulate a successful smelt.
				}
				client.position = new WorldPoint(3187, 3425, 0); // Varrock west anvil.
				assertTrue(client.client.getBoostedSkillLevel(Skill.SMITHING) >= 17);
				assertEquals(1, quantity(ItemID.HAMMER));
				consume(ItemID.IRON_BAR, 1);
				receiveGhostItem(ItemID.SPIT_IRON);
			}
			if (quantity(ItemID.LOGS) == 0)
			{
				client.position = new WorldPoint(3206, 3244, 0); // Ordinary tree north of the castle.
				assertEquals(1, quantity(axe));
				receiveGhostItem(ItemID.LOGS);
			}
		}

		void freeSirAmik()
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_SIR_AMIK_VARZE;
			int stage = VarbitID.CHICKENQUEST;
			assertReviewedQuestStart(quest);
			var castleBank = new WorldPoint(3209, 3220, 2);
			openBankAt(castleBank);
			depositExcept(Set.of());
			depositWornEquipment();
			var jungle = packFor(Stop.RFD_A_VANILLA);
			int axe = jungle.entries.stream().mapToInt(TripSupplies.Entry::getItemId)
				.filter(ItemCollections.AXES.getItems()::contains).findFirst().orElseThrow();
			withdraw(jungle, axe, 1);
			withdraw(jungle, ItemID.MACHETTE, 1);
			withdrawCombatStock(ItemID.COINS, 70);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_A_INSPECT);
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			visitMidCheckpoint(Stop.RFD_A_COOK);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.RFD_A_WOM);
			when(client.client.getVarbitValue(VarbitID.CHICKENQUEST_WOM_WARNING)).thenReturn(1);
			assertMidCheckpoint(Stop.RFD_A_VANILLA);
			var outbound = KaramjaTravel.crossing(client.position, Stop.RFD_A_VANILLA.destination);
			assertNotNull(outbound);
			client.position = outbound.departure;
			consume(ItemID.COINS, outbound.coins);
			updateBag();
			client.position = outbound.arrival;
			visitMidCheckpoint(Stop.RFD_A_VANILLA);
			assertEquals(1, quantity(axe));
			assertEquals(1, quantity(ItemID.MACHETTE));
			receiveGhostItem(ItemID.CHICKENQUEST_VANILLA_POD);
			var inbound = KaramjaTravel.crossing(client.position, PORT_SARIM);
			assertNotNull(inbound);
			client.position = inbound.departure;
			consume(ItemID.COINS, inbound.coins);
			updateBag();
			client.position = inbound.arrival;

			openBankAt(castleBank);
			depositExcept(Set.of(ItemID.COINS, ItemID.CHICKENQUEST_VANILLA_POD));
			boolean carveStaff = bankStock.getOrDefault(ItemID.DRAMEN_STAFF, 0) == 0;
			int branchTarget = carveStaff ? 2 : 1;
			int branchesToCut = branchTarget - bankStock.getOrDefault(ItemID.DRAMEN_BRANCH, 0);
			if (branchesToCut > 0)
			{
				// Entrana checks both inventory and worn equipment. The dungeon provides the bronze axe.
				assertEquals(Set.of(ItemID.COINS, ItemID.CHICKENQUEST_VANILLA_POD), inventory.keySet());
				assertEquals(0, client.worn.length);
				client.bankOpen = false;
				client.position = PORT_SARIM;
				client.position = SandProgress.ENTRANA_DOCK;
				visitMidCheckpoint(Stop.RFD_A_BRANCH);
				assertTrue(client.client.getBoostedSkillLevel(Skill.WOODCUTTING) >= 36);
				receiveGhostItem(ItemID.BRONZE_AXE); // Simulate the Entrana zombie's axe drop.
				for (int count = 0; count < branchesToCut; count++) receiveGhostItem(ItemID.DRAMEN_BRANCH);
				client.position = new WorldPoint(3104, 9826, 0); // Leave via the dungeon’s Wilderness exit.
				openBankAt(castleBank);
				depositExcept(Set.of(ItemID.COINS, ItemID.CHICKENQUEST_VANILLA_POD));
			}

			int chickens = account.isIronman() ? 2 : 1;
			while (bankStock.getOrDefault(ItemID.RAW_CHICKEN, 0) + quantity(ItemID.RAW_CHICKEN) < chickens)
			{
				client.bankOpen = false;
				client.position = new WorldPoint(3232, 3298, 0); // Ordinary chickens north of Lumbridge.
				receiveGhostItem(ItemID.RAW_CHICKEN);
			}
			openBankAt(castleBank);
			depositExcept(Set.of(ItemID.COINS, ItemID.CHICKENQUEST_VANILLA_POD));
			var shrine = packFor(Stop.RFD_A_SHRINE);
			if (carveStaff)
			{
				withdraw(shrine, ItemID.DRAMEN_BRANCH, 2);
				withdraw(shrine, ItemID.KNIFE, 1);
				assertTrue(client.client.getBoostedSkillLevel(Skill.CRAFTING) >= 31);
				consume(ItemID.DRAMEN_BRANCH, 1);
				receiveGhostItem(ItemID.DRAMEN_STAFF);
			}
			else
			{
				withdraw(shrine, ItemID.DRAMEN_STAFF, 1);
				withdraw(shrine, ItemID.DRAMEN_BRANCH, 1);
			}
			withdraw(shrine, ItemID.RAW_CHICKEN, 1);
			withdraw(shrine, ItemID.ANTIDRAGONBREATHSHIELD, 1);
			withdrawCombatStock(ItemID.RUNE_SWORD, 1);
			int food;
			if (bankStock.getOrDefault(ItemID.TROUT, 0) >= 12)
			{
				withdrawCombatStock(ItemID.TROUT, 12);
				food = ItemID.TROUT;
			}
			else food = prepareCombatFood(12);
			assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= 40);
			client.bankOpen = false;
			client.position = new WorldPoint(3201, 3169, 0); // Enter the Lumbridge Swamp shed with the staff.
			equipGhostItem(ItemID.DRAMEN_STAFF);
			assertTrue(wearing(ItemID.DRAMEN_STAFF));
			visitMidCheckpoint(Stop.RFD_A_SHRINE);
			consume(ItemID.RAW_CHICKEN, 1);
			client.worn = new Item[0]; // Switch weapons and keep the staff in the backpack.
			receiveGhostItem(ItemID.DRAMEN_STAFF);
			equipGhostItem(ItemID.RUNE_SWORD);
			equipGhostItem(ItemID.ANTIDRAGONBREATHSHIELD);
			client.position = new WorldPoint(2460, 4359, 0);
			visitMidCheckpoint(Stop.RFD_A_EGG);
			consume(food, 4); // Simulate the Evil Chicken fight.
			receiveGhostItem(ItemID.CHICKENQUEST_EVIL_CHICKEN_EGG);
			if (account.isIronman())
			{
				// Leaving the instance keeps the egg, but re-entry consumes another chicken.
				openBankAt(new WorldPoint(2381, 4457, 0));
				assertMidCheckpoint(Stop.RFD_A_SHRINE);
				withdraw(packFor(Stop.RFD_A_SHRINE), ItemID.RAW_CHICKEN, 1);
				client.bankOpen = false;
				visitMidCheckpoint(Stop.RFD_A_SHRINE);
				consume(ItemID.RAW_CHICKEN, 1);
				updateBag();
				client.position = new WorldPoint(2460, 4359, 0);
			}
			visitMidCheckpoint(Stop.RFD_A_DRAGON);
			assertTrue(wearing(ItemID.ANTIDRAGONBREATHSHIELD));
			consume(food, 6); // Simulate the shielded black dragon fight.
			receiveGhostItem(ItemID.CHICKENQUEST_DRAGON_COIN);
			client.position = Stop.RFD_A_SHRINE.destination;

			if (bankStock.getOrDefault(ItemID.SWEETCORN, 0) == 0)
			{
				assertEquals(2, journal.get(QuestHelperQuest.CHILDREN_OF_THE_SUN.getId()));
				var field = new WorldPoint(1697, 3078, 0); // Fields south of Civitas illa Fortis.
				var flight = VarlamoreTravel.best(PORT_SARIM, field, true, false, false);
				assertNotNull(flight);
				client.position = flight.departure;
				client.position = flight.arrival;
				client.position = field;
				receiveGhostItem(ItemID.SWEETCORN);
				var home = VarlamoreTravel.best(field, PORT_SARIM, true, false, false);
				assertNotNull(home);
				client.position = home.departure;
				client.position = home.arrival;
				openBankAt(castleBank);
				depositExcept(Set.of(ItemID.COINS, ItemID.CHICKENQUEST_VANILLA_POD, ItemID.DRAMEN_BRANCH,
					ItemID.CHICKENQUEST_EVIL_CHICKEN_EGG, ItemID.CHICKENQUEST_DRAGON_COIN));
			}
			else openBankAt(castleBank);
			withdraw(packFor(Stop.RFD_A_CORN), ItemID.SWEETCORN, 1);
			withdrawCombatStock(ItemID.PESTLE_AND_MORTAR, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3218, 9623, 0); // Culinaromancer’s Chest.
			consume(ItemID.COINS, 10);
			for (int item : List.of(ItemID.BUCKET_MILK, ItemID.POT_OF_CREAM, ItemID.POT_EMPTY)) receiveGhostItem(item);
			visitMidCheckpoint(Stop.RFD_A_MILK);
			consume(ItemID.BUCKET_MILK, 1);
			consume(ItemID.POT_OF_CREAM, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_MILKY_MIXTURE);
			visitMidCheckpoint(Stop.RFD_A_CORN);
			client.position = new WorldPoint(3166, 3307, 2); // Mill Lane hopper.
			consume(ItemID.SWEETCORN, 1);
			client.position = new WorldPoint(3166, 3307, 0);
			consume(ItemID.POT_EMPTY, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_POT_CORNFLOUR);
			consume(ItemID.CHICKENQUEST_POT_CORNFLOUR, 1);
			consume(ItemID.CHICKENQUEST_MILKY_MIXTURE, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_CORNFLOUR_MILKY_MIXTURE);
			visitMidCheckpoint(Stop.RFD_A_POD);
			consume(ItemID.CHICKENQUEST_CORNFLOUR_MILKY_MIXTURE, 1);
			consume(ItemID.CHICKENQUEST_VANILLA_POD, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_BRULEE_MIXTURE);
			visitMidCheckpoint(Stop.RFD_A_MIX_EGG);
			consume(ItemID.CHICKENQUEST_BRULEE_MIXTURE, 1);
			consume(ItemID.CHICKENQUEST_EVIL_CHICKEN_EGG, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_BRULEE_MIXTURE_EGG);
			visitMidCheckpoint(Stop.RFD_A_CINNAMON);
			assertEquals(1, quantity(ItemID.PESTLE_AND_MORTAR));
			consume(ItemID.DRAMEN_BRANCH, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_CINAMON);
			consume(ItemID.CHICKENQUEST_CINAMON, 1);
			consume(ItemID.CHICKENQUEST_BRULEE_MIXTURE_EGG, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_BRULEE_MIXTURE_CINAMON);
			if (bankStock.getOrDefault(ItemID.ICE_GLOVES, 0) > 0)
			{
				openBankAt(castleBank);
				withdraw(packFor(Stop.RFD_A_FLAMBE), ItemID.ICE_GLOVES, 1);
				client.bankOpen = false;
				equipGhostItem(ItemID.ICE_GLOVES);
			}
			visitMidCheckpoint(Stop.RFD_A_FLAMBE);
			assertTrue(wearing(ItemID.ICE_GLOVES) || wearing(ItemID.ANTIDRAGONBREATHSHIELD)
				&& client.client.getBoostedSkillLevel(Skill.HITPOINTS) > 10);
			consume(ItemID.CHICKENQUEST_BRULEE_MIXTURE_CINAMON, 1);
			consume(ItemID.CHICKENQUEST_DRAGON_COIN, 1);
			receiveGhostItem(ItemID.CHICKENQUEST_BRULEE_MIXTURE_SUPREME);
			visitMidCheckpoint(Stop.RFD_A_FINISH);
			consume(ItemID.CHICKENQUEST_BRULEE_MIXTURE_SUPREME, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(20);
			recordReviewedRewards(quest, 1, Map.of(Skill.COOKING, 4_000, Skill.HITPOINTS, 4_000));
		}

		void rescueKennithFromTheMidGamePlatform()
		{
			var quest = QuestHelperQuest.SEA_SLUG;
			int stage = QuestVarPlayer.QUEST_SEA_SLUG.getId();
			assertReviewedQuestStart(quest);
			int fishing = client.observedXp(Skill.FISHING);
			var bankSite = new WorldPoint(2612, 3093, 0);
			openBankAt(bankSite);
			depositExcept(Set.of());
			obtainWitchavenPaste(Stop.SEA_START, bankSite);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SEA_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(1);
			visitMidCheckpoint(Stop.SEA_HOLGART);
			when(client.client.getVarpValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.SEA_PASTE);
			consume(ItemID.SWAMPPASTE, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(3);
			visitMidCheckpoint(Stop.SEA_SAIL);
			var crossing = WitchavenProgress.boardFishingPlatform();
			assertEquals(client.position, crossing.departure);
			client.position = crossing.arrival;
			visitMidCheckpoint(Stop.SEA_LADDER);
			client.position = new WorldPoint(2784, 3286, 1);
			visitMidCheckpoint(Stop.SEA_KENNITH);
			when(client.client.getVarpValue(stage)).thenReturn(4);
			visitMidCheckpoint(Stop.SEA_KENT_SAIL);
			client.position = new WorldPoint(2801, 3320, 0);
			assertTrue(WitchavenProgress.island(client.position));
			when(client.client.getVarpValue(stage)).thenReturn(5);
			visitMidCheckpoint(Stop.SEA_KENT);
			when(client.client.getVarpValue(stage)).thenReturn(6);
			visitMidCheckpoint(Stop.SEA_KENT_RETURN);
			client.position = crossing.arrival;
			visitMidCheckpoint(Stop.SEA_BAILEY);
			receiveGhostItem(ItemID.TORCH_UNLIT);
			visitMidCheckpoint(Stop.SEA_GLASS);
			receiveGhostItem(ItemID.BROKEN_GLASS);
			visitMidCheckpoint(Stop.SEA_STICKS);
			receiveGhostItem(ItemID.DAMP_STICKS);
			visitMidCheckpoint(Stop.SEA_DRY);
			assertEquals(1, quantity(ItemID.BROKEN_GLASS));
			consume(ItemID.DAMP_STICKS, 1);
			receiveGhostItem(ItemID.DRY_STICKS);
			assertTrue(client.client.getBoostedSkillLevel(Skill.FIREMAKING) >= 30);
			visitMidCheckpoint(Stop.SEA_LIGHT);
			consume(ItemID.TORCH_UNLIT, 1);
			receiveGhostItem(ItemID.TORCH_LIT);
			visitMidCheckpoint(Stop.SEA_RESCUE_LADDER);
			client.position = new WorldPoint(2784, 3286, 1);
			when(client.client.getVarpValue(stage)).thenReturn(7);
			visitMidCheckpoint(Stop.SEA_RESCUE);
			when(client.client.getVarpValue(stage)).thenReturn(8);
			visitMidCheckpoint(Stop.SEA_WALL);
			when(client.client.getVarpValue(stage)).thenReturn(9);
			visitMidCheckpoint(Stop.SEA_TELL);
			when(client.client.getVarpValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.SEA_CRANE);
			when(client.client.getVarpValue(stage)).thenReturn(11);
			visitMidCheckpoint(Stop.SEA_RETURN);
			client.position = crossing.departure;
			visitMidCheckpoint(Stop.SEA_FINISH);
			assertEquals(fishing, client.observedXp(Skill.FISHING));
			assertTrue(packFor(Stop.SEA_FINISH).leaveFree >= 1);
			receiveGhostItem(ItemID.BIGOYSTERPEARLS);
			claimReviewedRewards(quest, 1, Map.of(Skill.FISHING, 7_175));
		}

		private void obtainWitchavenPaste(Stop stop, WorldPoint bankSite)
		{
			var pack = packFor(stop);
			if (bankStock.getOrDefault(ItemID.SWAMPPASTE, 0) > 0)
			{
				withdraw(pack, ItemID.SWAMPPASTE, 1);
				return;
			}
			assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.SWAMPPASTE
				&& entry.getAction() == (account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
				&& entry.getQuantity() == 1));
			topUpQuestCash(bankSite, 42 - bankStock.getOrDefault(ItemID.COINS, 0));
			withdrawCombatStock(ItemID.COINS, 42);
			client.bankOpen = false;
			client.position = new WorldPoint(2675, 3143, 0); // The fixture independently observes a purchase.
			consume(ItemID.COINS, 42);
			receiveGhostItem(ItemID.SWAMPPASTE);
		}

		void investigateTheMidGameSlugShrine()
		{
			var quest = QuestHelperQuest.THE_SLUG_MENACE;
			int stage = VarbitID.SLUG2_MAIN;
			assertReviewedQuestStart(quest);
			openBankAt(new WorldPoint(3013, 3355, 0));
			depositExcept(Set.of());
			withdraw(packFor(Stop.SM_START), ItemID.WANTED_CRYSTAL_BALL, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SM_START);
			journal.put(quest.getId(), 0);
			consume(ItemID.WANTED_CRYSTAL_BALL, 1);
			receiveGhostItem(ItemID.SLUG2_CRYSTAL_BALL);
			when(client.client.getVarbitValue(stage)).thenReturn(1);
			visitMidCheckpoint(Stop.SM_NIALL);
			when(client.client.getVarbitValue(stage)).thenReturn(2);
			var witnesses = new ArrayList<>(List.of(Map.entry(Stop.SM_MALEDICT, VarbitID.SLUG2_NPC_TRACK3),
				Map.entry(Stop.SM_HOBB, VarbitID.SLUG2_NPC_TRACK2), Map.entry(Stop.SM_HOLGART, VarbitID.SLUG2_NPC_TRACK1)));
			if (account.isIronman()) java.util.Collections.reverse(witnesses);
			for (var witness : witnesses)
			{
				assertTrue(midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of())
					.chains.stream().anyMatch(chain -> chain.contains(witness.getKey())));
				client.position = witness.getKey().destination;
				assertEquals(1, quantity(ItemID.SLUG2_CRYSTAL_BALL));
				when(client.client.getVarbitValue(witness.getValue())).thenReturn(1);
			}
			visitMidCheckpoint(Stop.SM_REPORT);
			when(client.client.getVarbitValue(stage)).thenReturn(3);
			visitMidCheckpoint(Stop.SM_RUINS);
			client.position = new WorldPoint(2697, 9683, 0);
			visitMidCheckpoint(Stop.SM_WALL);
			when(client.client.getVarbitValue(VarbitID.SLUG2_DOORBIT)).thenReturn(1);
			visitMidCheckpoint(Stop.SM_SCAN);
			receiveGhostItem(ItemID.SLUG2_TRANSCRIPT);
			when(client.client.getVarbitValue(stage)).thenReturn(4);
			visitMidCheckpoint(Stop.SM_SLUG);
			receiveGhostItem(ItemID.SLUG2_SEASLUG_YOUNG);
			visitMidCheckpoint(Stop.SM_JORRAL);
			assertEquals(1, quantity(ItemID.SLUG2_TRANSCRIPT));
			assertEquals(1, quantity(ItemID.SLUG2_SEASLUG_YOUNG));
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			visitMidCheckpoint(Stop.SM_TRANSLATION);
			when(client.client.getVarbitValue(stage)).thenReturn(7);
			visitMidCheckpoint(Stop.SM_BOOK);
			when(client.client.getVarbitValue(stage)).thenReturn(8);
			visitMidCheckpoint(Stop.SM_BOOK);
			when(client.client.getVarbitValue(stage)).thenReturn(9);
		}

		void prepareTheMidGameSlugRunes()
		{
			int stage = VarbitID.SLUG2_MAIN;
			assertTrue(client.client.getRealSkillLevel(Skill.THIEVING) >= 30);
			visitMidCheckpoint(Stop.SM_PAGE_ONE);
			receiveGhostItem(ItemID.SLUG2_PAGE1);
			visitMidCheckpoint(Stop.SM_PAGE_TWO);
			receiveGhostItem(ItemID.SLUG2_PAGE2);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.SLUG2_CRYSTAL_BALL, ItemID.SLUG2_PAGE1, ItemID.SLUG2_PAGE2,
				ItemID.SLUG2_SEASLUG_YOUNG));
			obtainWitchavenPaste(Stop.SM_FRAGMENTS, EAST_ARDOUGNE_BANK);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SM_FRAGMENTS);
			assertTrue(freeSlots() >= WitchavenProgress.FRAGMENTS.size());
			for (int fragment : WitchavenProgress.FRAGMENTS) receiveGhostItem(fragment);
			when(client.client.getVarbitValue(VarbitID.SLUG2_TORNPAGES)).thenReturn(1);
			visitMidCheckpoint(Stop.SM_PASTE);
			assertEquals(1, quantity(ItemID.SWAMPPASTE)); // Savant interrupts the repair without consuming it.
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.SM_SAIL);
			client.position = WitchavenProgress.boardFishingPlatform().arrival;
			visitMidCheckpoint(Stop.SM_GLUE);
			consume(ItemID.SLUG2_SEASLUG_YOUNG, 1);
			receiveGhostItem(ItemID.SLUG2_SLUG_PASTE);
			when(client.client.getVarbitValue(stage)).thenReturn(11);
			visitMidCheckpoint(Stop.SM_REPAIR);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 30);
			for (int fragment : WitchavenProgress.FRAGMENTS) consume(fragment, 1);
			consume(ItemID.SLUG2_SLUG_PASTE, 1);
			receiveGhostItem(ItemID.SLUG2_PAGE3);
			when(client.client.getVarbitValue(VarbitID.SLUG2_FIXED_PAGE)).thenReturn(1);
			visitMidCheckpoint(Stop.SM_RETURN);
			client.position = Stop.SM_SAIL.destination;

			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.SLUG2_CRYSTAL_BALL, ItemID.SLUG2_PAGE1, ItemID.SLUG2_PAGE2, ItemID.SLUG2_PAGE3));
			var shapePack = packFor(Stop.SM_SHAPE);
			withdraw(shapePack, ItemID.CHISEL, 1);
			withdraw(shapePack, ItemID.BLANKRUNE_HIGH, 15);
			withdrawCombatStock(ItemID.BRONZE_PICKAXE, 1);
			client.bankOpen = false;
			for (var altar : WitchavenProgress.Altar.values())
			{
				assertEquals(1, quantity(altar.page));
				assertEquals(1, quantity(ItemID.CHISEL));
				consume(ItemID.BLANKRUNE_HIGH, 1);
				if (altar == WitchavenProgress.Altar.MIND)
				{
					assertTrue(midRegionalRoute().witchaven.needsBlank(altar)); // An observed shaping attempt shatters.
					consume(ItemID.BLANKRUNE_HIGH, 1);
				}
				receiveGhostItem(altar.blank);
			}
			assertEquals(0, midRegionalRoute().witchaven.missingBlanks());
		}

		void closeTheMidGameSlugShrine()
		{
			assertEquals(2, journal.get(QuestHelperQuest.ENTER_THE_ABYSS.getId()));
			var altars = new ArrayList<>(Arrays.asList(WitchavenProgress.Altar.values()));
			if (account.isIronman()) java.util.Collections.reverse(altars);
			for (var altar : altars)
			{
				client.position = WitchavenProgress.ABYSS_MAGE;
				assertTrue(midRegionalRoute().witchaven.abyssUnlocked);
				assertEquals(1, quantity(ItemID.BRONZE_PICKAXE));
				client.position = new WorldPoint(3039, 4830, 0);
				assertTrue(midRegionalRoute().witchaven.useAbyss(altar));
				client.position = new WorldPoint(altar.west + 24, 4828, 0);
				assertEquals(altar.charge, midRegionalRoute().interiorStop(List.of(List.of(altar.charge))));
				consume(altar.blank, 1);
				receiveGhostItem(altar.charged);
				assertFalse(midRegionalRoute().witchaven.altars().contains(altar.charge));
				client.position = altar.entrance;
			}
			openBankAt(EAST_ARDOUGNE_BANK);
			int food = ItemCollections.GOOD_EATING_FOOD.getItems().stream()
				.filter(item -> bankStock.getOrDefault(item, 0) >= 2).findFirst().orElse(-1);
			if (food >= 0) withdrawCombatStock(food, 2);
			else food = prepareCombatFood(2);
			client.bankOpen = false;
			for (var altar : altars)
			{
				visitMidCheckpoint(Stop.SM_SEAL);
				consume(altar.charged, 1);
				updateBag();
				when(client.client.getVarbitValue(altar.appliedFlag)).thenReturn(1);
			}
			visitMidCheckpoint(Stop.SM_BOSS);
			assertTrue(wearing(ItemID.RUNE_SWORD) || wearing(ItemID.SHADOW_MAJ_SHADOW_SWORD));
			consume(food, 2);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.SLUG2_MAIN)).thenReturn(12);
			visitMidCheckpoint(Stop.SM_FINISH);
			claimReviewedRewards(QuestHelperQuest.THE_SLUG_MENACE, 1,
				Map.of(Skill.CRAFTING, 3_500, Skill.RUNECRAFT, 3_500, Skill.THIEVING, 3_500));
		}

		void escortZanikIntoTheMidGameStoreroom()
		{
			var quest = QuestHelperQuest.DEATH_TO_THE_DORGESHUUN;
			int stage = VarbitID.DTTD_MAIN;
			assertReviewedQuestStart(quest);
			openBankAt(LumbridgeTrip.CASTLE_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			var light = packFor(Stop.DORG_START).entries.stream()
				.filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW).findFirst().orElseThrow();
			withdraw(packFor(Stop.DORG_START), light.getItemId(), 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3230, 9610, 0); // Kazgar's passage from the cleared cellar tunnel.
			visitMidCheckpoint(Stop.DORG_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(stage)).thenReturn(1);
			openBankAt(LumbridgeTrip.CASTLE_BANK);
			var supplyCheck = account.isIronman() ? Stop.DORG_ROBES : Stop.DORG_BUY;
			var packing = packFor(supplyCheck);
			for (int piece : DorgeshuunProgress.DISGUISE)
			{
				int banked = Math.min(2, bankStock.getOrDefault(piece, 0));
				if (banked > 0) withdraw(packing, piece, banked);
				if (banked == 2) continue;
				assertTrue(packing.entries.stream().anyMatch(entry -> entry.getItemId() == piece
					&& entry.getAction() == (account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
					&& entry.getQuantity() == 2 - banked && entry.getDetail().isEmpty()));
			}
			client.bankOpen = false;
			if (DorgeshuunProgress.DISGUISE.stream().anyMatch(piece -> quantity(piece) < 2))
			{
				assertMidCheckpoint(supplyCheck);
				assertTrue(client.client.getRealSkillLevel(Skill.THIEVING) >= 15);
				client.position = new WorldPoint(3166, 9625, 0);
				// Both accounts can independently obtain the remaining pieces from recorded pickpocket drops.
				for (int piece : DorgeshuunProgress.DISGUISE)
					while (quantity(piece) < 2) receiveGhostItem(piece);
			}
			visitMidCheckpoint(Stop.DORG_ZANIK);
			for (int piece : DorgeshuunProgress.DISGUISE) consume(piece, 1);
			updateBag();
			when(client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(NpcID.DTTD_ZANIK_FOLLOWER << 16);
			when(client.client.getVarbitValue(stage)).thenReturn(3);
			client.position = new WorldPoint(3209, 3218, 0);
			var tour = List.of(Stop.DORG_DUKE, Stop.DORG_SUN, Stop.DORG_CITIZEN, Stop.DORG_CHURCH, Stop.DORG_GOBLIN, Stop.DORG_SHOP);
			var introductions = List.of(VarbitID.DTTD_TOUR_DUKE, VarbitID.DTTD_TOUR_SUN, VarbitID.DTTD_TOUR_CITIZENS,
				VarbitID.DTTD_TOUR_PRIEST, VarbitID.DTTD_TOUR_GOBLINS, VarbitID.DTTD_TOUR_SHOP);
			for (int index = 0; index < tour.size(); index++)
			{
				visitMidCheckpoint(tour.get(index));
				when(client.client.getVarbitValue(introductions.get(index))).thenReturn(1);
			}
			visitMidCheckpoint(Stop.DORG_MARK);
			when(client.client.getVarbitValue(stage)).thenReturn(4);
			for (int piece : DorgeshuunProgress.DISGUISE) equipGhostItem(piece);
			when(client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(NpcID.DTTD_ZANIK_FOLLOWER_HAM << 16);
			visitMidCheckpoint(Stop.DORG_HAM);
			client.position = new WorldPoint(3166, 9625, 0);
			when(client.client.getVarbitValue(VarbitID.DTTD_TOUR_HAM_JOHANHUS)).thenReturn(1);
			visitMidCheckpoint(Stop.DORG_DEACON);
			when(client.client.getVarbitValue(VarbitID.DTTD_TOUR_HAM_DEACON)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			visitMidCheckpoint(Stop.DORG_STORE);
			assertTrue(client.client.getBoostedSkillLevel(Skill.THIEVING) >= 23);
			assertTrue(DorgeshuunProgress.DISGUISE.stream().allMatch(this::wearing));
			client.position = new WorldPoint(2569, 5189, 0);
		}

		void stopTheMidGameDrill()
		{
			int stage = VarbitID.DTTD_MAIN;
			var guards = List.of(Stop.DORG_GUARD_ONE, Stop.DORG_GUARD_TWO, Stop.DORG_GUARD_THREE,
				Stop.DORG_GUARD_FOUR, Stop.DORG_GUARD_FIVE);
			var flags = List.of(VarbitID.DTTD_GUARD_1_DEAD, VarbitID.DTTD_GUARD_2_DEAD, VarbitID.DTTD_GUARD_3_DEAD,
				VarbitID.DTTD_GUARD_4_DEAD, VarbitID.DTTD_GUARD_5_DEAD);
			for (int index = 0; index < guards.size(); index++)
			{
				visitMidCheckpoint(guards.get(index));
				if (index == 1) assertTrue(client.client.getBoostedSkillLevel(Skill.AGILITY) >= 23);
				when(client.client.getVarbitValue(flags.get(index))).thenReturn(1);
			}
			visitMidCheckpoint(Stop.DORG_LISTEN);
			when(client.client.getVarbitValue(stage)).thenReturn(6);
			when(client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(0);
			visitMidCheckpoint(Stop.DORG_BODY);
			receiveGhostItem(ItemID.DTTD_DEAD_ZANIK);
			openBankAt(LumbridgeTrip.CASTLE_BANK);
			withdraw(packFor(Stop.DORG_RUBBLE), ItemID.BRONZE_PICKAXE, 1);
			client.bankOpen = false;
			client.position = new WorldPoint(3221, 9618, 0);
			visitMidCheckpoint(Stop.DORG_RUBBLE);
			when(client.client.getVarbitValue(VarbitID.LOST_TRIBE_HOLE_2_DUG)).thenReturn(1);
			client.position = new WorldPoint(3224, 9598, 0);
			visitMidCheckpoint(Stop.DORG_JUNA);
			when(client.client.getVarbitValue(stage)).thenReturn(7);
			visitMidCheckpoint(Stop.DORG_TEARS);
			assertTrue(Arrays.stream(client.worn).allMatch(item -> DorgeshuunProgress.DISGUISE.contains(item.getId())));
			assertEquals(0, TripSupplies.occupiedHands(client.client));
			consume(ItemID.DTTD_DEAD_ZANIK, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(8);
			visitMidCheckpoint(Stop.DORG_STORY);
			when(client.client.getVarbitValue(stage)).thenReturn(9);
			when(client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(NpcID.DTTD_ZANIK_FOLLOWER_HAM << 16);
			openBankAt(LumbridgeTrip.CASTLE_BANK);
			withdrawCombatStock(ItemID.RUNE_SWORD, 1);
			int food = ItemCollections.GOOD_EATING_FOOD.getItems().stream()
				.filter(item -> bankStock.getOrDefault(item, 0) >= 2).findFirst().orElse(-1);
			if (food >= 0) withdrawCombatStock(food, 2);
			else food = prepareCombatFood(2);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.DORG_CRATE);
			assertTrue(freeSlots() > 0);
			receiveGhostItem(ItemID.DTTD_ZANIK_CRATE);
			when(client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(0);
			visitMidCheckpoint(Stop.DORG_MILL);
			assertTrue(DorgeshuunProgress.DISGUISE.stream().allMatch(this::wearing));
			client.position = new WorldPoint(2009, 5090, 0);
			consume(ItemID.DTTD_ZANIK_CRATE, 1);
			equipGhostItem(ItemID.RUNE_SWORD);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.DORG_MILL_GUARDS);
			consume(food, 1);
			when(client.client.getVarbitValue(VarbitID.DTTD_MILL_GUARDS_DEAD)).thenReturn(3);
			visitMidCheckpoint(Stop.DORG_SIGMUND);
			assertTrue(wearing(ItemID.RUNE_SWORD));
			consume(food, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(11);
			visitMidCheckpoint(Stop.DORG_DRILL);
			when(client.client.getVarbitValue(stage)).thenReturn(12);
			visitMidCheckpoint(Stop.DORG_FINISH);
			assertNull(CheckpointPlanner.travelLeg(DorgeshTransit.MINE_DOOR, DorgeshTransit.CITY_BANK, observedTravel()));
			claimReviewedRewards(QuestHelperQuest.DEATH_TO_THE_DORGESHUUN, 1, Map.of(Skill.THIEVING, 2_000, Skill.RANGED, 2_000));
			when(client.client.getVarbitValue(stage)).thenReturn(13);
			var passage = CheckpointPlanner.travelLeg(DorgeshTransit.MINE_DOOR, DorgeshTransit.CITY_BANK, observedTravel());
			assertNotNull(passage);
			assertEquals(DorgeshTransit.CITY_ENTRY, passage.arrival);
			assertMidCheckpoint(Stop.SLICE_START);
		}

		void openTheDorgeshKaanRailway()
		{
			var quest = QuestHelperQuest.ANOTHER_SLICE_OF_HAM;
			int stage = VarbitID.SLICE_QUEST;
			assertReviewedQuestStart(quest);
			assertFalse(observedTravel().completed.contains(Stop.SLICE_FINISH));
			var city = CheckpointPlanner.travelLeg(DorgeshTransit.MINE_DOOR, DorgeshTransit.CITY_BANK, observedTravel());
			assertNotNull(city);
			client.position = city.arrival;
			openBankAt(DorgeshTransit.CITY_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_RUNITE, 1);
			withdrawCombatStock(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 8);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SLICE_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(stage)).thenReturn(1);
			visitMidCheckpoint(Stop.SLICE_TEGDAK);
			receiveGhostItem(ItemID.TROWEL);
			receiveGhostItem(ItemID.SPECIMEN_BRUSH);
			when(client.client.getVarbitValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.SLICE_DIG);
			var finds = midRegionalRoute().slice.missing;
			assertEquals(6, finds.size());
			for (var find : finds)
			{
				assertEquals(1, quantity(ItemID.TROWEL));
				assertTrue(freeSlots() > 0);
				receiveGhostItem(find.dirty);
				when(client.client.getVarbitValue(find.flag)).thenReturn(1);
			}
			visitMidCheckpoint(Stop.SLICE_CLEAN);
			for (var find : finds)
			{
				assertEquals(1, quantity(ItemID.SPECIMEN_BRUSH));
				consume(find.dirty, 1);
				receiveGhostItem(find.clean);
			}
			visitMidCheckpoint(Stop.SLICE_HANDIN);
			for (var find : finds)
			{
				consume(find.clean, 1);
				when(client.client.getVarbitValue(find.flag)).thenReturn(2);
			}
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(3);
			when(client.client.getVarbitValue(VarbitID.SLICE_ZANIK_AT_DIG)).thenReturn(1);
			visitMidCheckpoint(Stop.SLICE_ZANIK);
			when(client.client.getVarpValue(VarPlayerID.FOLLOWER_NPC)).thenReturn(NpcID.SLICE_ZANIK_FOLLOWER << 16);
			visitMidCheckpoint(Stop.SLICE_SCRIBE);
			when(client.client.getVarbitValue(stage)).thenReturn(4);
			visitMidCheckpoint(Stop.SLICE_OLDAK);
			client.position = SliceProgress.GOBLIN_VILLAGE;
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			visitMidCheckpoint(Stop.SLICE_GENERALS);
			when(client.client.getVarbitValue(stage)).thenReturn(6);
			visitMidCheckpoint(Stop.SLICE_COVER);
			client.position = new WorldPoint(2443, 5417, 2);
			assertMidCheckpoint(Stop.SLICE_SNIPERS);
			assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= 61);
			equipGhostItem(ItemID.XBOWS_CROSSBOW_RUNITE);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, 8);
			when(client.client.getVarbitValue(stage)).thenReturn(7);
			visitMidCheckpoint(Stop.SLICE_MACE);
			receiveGhostItem(ItemID.ANCIENT_GOBLIN_MACE);
			when(client.client.getVarbitValue(stage)).thenReturn(8);
			releaseZanikFromSigmund();
		}

		private void releaseZanikFromSigmund()
		{
			int stage = VarbitID.SLICE_QUEST;
			openBankAt(LumbridgeTrip.CASTLE_BANK);
			depositExcept(Set.of(ItemID.ANCIENT_GOBLIN_MACE));
			depositWornEquipment();
			var pack = packFor(Stop.SLICE_SERGEANTS);
			boolean needsRope = !midRegionalRoute().slice.ropePlaced;
			if (needsRope) withdraw(pack, ItemID.ROPE, 1);
			var lamp = pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& ItemCollections.LIGHT_SOURCES.getItems().contains(entry.getItemId())).findFirst().orElseThrow();
			withdraw(pack, lamp.getItemId(), 1);
			int food = ItemCollections.GOOD_EATING_FOOD.getItems().stream()
				.filter(item -> bankStock.getOrDefault(item, 0) >= 2).findFirst().orElse(-1);
			if (food >= 0) withdrawCombatStock(food, 2);
			else food = prepareCombatFood(2);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.SLICE_SERGEANTS);
			when(client.client.getVarbitValue(stage)).thenReturn(9);
			when(client.client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(900);
			assertMidCheckpoint(Stop.SLICE_RECHARGE);
			when(client.client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(1000);
			visitMidCheckpoint(Stop.SLICE_SWAMP);
			if (needsRope)
			{
				consume(ItemID.ROPE, 1);
				completedFlags.add(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE);
				updateBag();
			}
			client.position = new WorldPoint(2404, 5537, 0);
			assertMidCheckpoint(Stop.SLICE_STEALTH);
			client.position = new WorldPoint(2543, 5511, 0);
			assertMidCheckpoint(Stop.SLICE_BREAK_PRAYER);
			equipGhostItem(ItemID.ANCIENT_GOBLIN_MACE);
			assertEquals(1000, client.client.getVarpValue(VarPlayerID.SA_ENERGY));
			when(client.client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(0);
			var player = client.client.getLocalPlayer();
			var previousWorld = player == null ? client.client.getTopLevelWorldView() : player.getWorldView();
			var npc = mock(NPC.class);
			when(npc.getId()).thenReturn(NpcID.SLICE_SIGMUND_NOPRAYER);
			@SuppressWarnings("unchecked")
			IndexedObjectSet<NPC> npcs = mock(IndexedObjectSet.class);
			when(npcs.iterator()).thenAnswer(call -> List.of(npc).iterator());
			var world = mock(WorldView.class);
			doReturn(npcs).when(world).npcs();
			if (player == null) when(client.client.getTopLevelWorldView()).thenReturn(world);
			else when(player.getWorldView()).thenReturn(world);
			assertMidCheckpoint(Stop.SLICE_FIGHT);
			consume(food, 2);
			updateBag();
			if (player == null) when(client.client.getTopLevelWorldView()).thenReturn(previousWorld);
			else when(player.getWorldView()).thenReturn(previousWorld);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			assertMidCheckpoint(Stop.SLICE_FINISH);
			claimReviewedRewards(QuestHelperQuest.ANOTHER_SLICE_OF_HAM, 1, Map.of(Skill.MINING, 3_000, Skill.PRAYER, 3_000));
			var rail = CheckpointPlanner.travelLeg(DorgeshTransit.CITY_STATION, DorgeshTransit.KELDAGRIM_STATION, observedTravel());
			assertNotNull(rail);
			assertEquals(DorgeshTransit.KELDAGRIM_STATION, rail.arrival);
			assertEquals(0, rail.coins);
		}

		void prepareYubiuskSupplies()
		{
			var returnBank = LumbridgeTrip.CASTLE_BANK;
			openBankAt(returnBank);
			depositExcept(Set.of());
			depositWornEquipment();
			boolean unfinished = !bankStock.containsKey(ItemID.TOADFLAXVIAL);
			boolean needsHerb = unfinished && !bankStock.containsKey(ItemID.TOADFLAX);
			boolean filledVial = unfinished && !bankStock.containsKey(ItemID.VIAL_WATER);
			boolean black = !bankStock.containsKey(ItemID.GOBLIN_ARMOUR_BLACK);
			boolean emptyVial = black && !bankStock.containsKey(ItemID.VIAL_EMPTY);
			boolean mortar = black && !bankStock.containsKey(ItemID.PESTLE_AND_MORTAR);
			boolean rod = !bankStock.containsKey(ItemID.FISHING_ROD);
			boolean eel = !bankStock.containsKey(ItemID.MORT_SLIMEY_EEL);
			boolean bait = eel && !bankStock.containsKey(ItemID.FISHING_BAIT);
			var missingDyes = GoblinTempleProgress.TRIBES.subList(1, 5).stream()
				.filter(tribe -> !bankStock.containsKey(tribe.mail) && !bankStock.containsKey(tribe.dye))
				.collect(Collectors.toList());
			// These are the shop prices and fares observed in the fixture, with stock available at each stop.
			int herbBudget = needsHerb ? 200 + 2 * MUSA_FARE : 0;
			int cost = herbBudget + (filledVial ? 2 : 0) + (emptyVial ? 2 : 0) + (mortar ? 4 : 0)
				+ (rod ? 5 : 0) + (bait ? 3 : 0) + 6 * missingDyes.size();
			int mealBudget = bankedYubiuskFood() >= 0 ? 0 : 9 * (5 - bankStock.getOrDefault(ItemID.POTATO_CHEESE, 0));
			topUpQuestCash(returnBank, cost + 5 + mealBudget - bankStock.getOrDefault(ItemID.COINS, 0));
			if (cost > 0) withdrawCombatStock(ItemID.COINS, cost);
			if (unfinished && !needsHerb) withdrawCombatStock(ItemID.TOADFLAX, 1);
			if (unfinished && !filledVial) withdrawCombatStock(ItemID.VIAL_WATER, 1);
			if (eel && !rod) withdrawCombatStock(ItemID.FISHING_ROD, 1);
			if (eel && !bait) withdrawCombatStock(ItemID.FISHING_BAIT, 1);
			client.bankOpen = false;
			if (needsHerb) observeBrimhavenToadflax();
			if (filledVial || emptyVial || mortar)
			{
				client.position = new WorldPoint(2898, 3429, 0); // Observed stock at Jatix’s shop.
				if (filledVial) observeYubiuskPurchase(ItemID.VIAL_WATER, 2);
				if (emptyVial) observeYubiuskPurchase(ItemID.VIAL_EMPTY, 2);
				if (mortar) observeYubiuskPurchase(ItemID.PESTLE_AND_MORTAR, 4);
			}
			if (unfinished)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.HERBLORE) >= 48);
				consume(ItemID.TOADFLAX, 1);
				consume(ItemID.VIAL_WATER, 1);
				receiveGhostItem(ItemID.TOADFLAXVIAL);
			}
			if (rod || bait)
			{
				client.position = new WorldPoint(3013, 3223, 0); // Observed fishing shop stock.
				if (rod) observeYubiuskPurchase(ItemID.FISHING_ROD, 5);
				if (bait) observeYubiuskPurchase(ItemID.FISHING_BAIT, 3);
			}
			if (eel)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.FISHING) >= 40);
				assertEquals(1, quantity(ItemID.FISHING_ROD));
				client.position = new WorldPoint(2714, 5222, 3);
				assertTrue(GoblinTempleProgress.inSouthDungeon(client.position));
				consume(ItemID.FISHING_BAIT, 1);
				receiveGhostItem(ItemID.MORT_SLIMEY_EEL);
				client.xp.put(Skill.FISHING, client.observedXp(Skill.FISHING) + 80);
			}
			if (!missingDyes.isEmpty())
			{
				assertEquals(2, journal.get(QuestHelperQuest.MOURNINGS_END_PART_I.getId()));
				client.position = Stop.ME1_REPAIR.destination;
				for (var tribe : missingDyes) observeYubiuskPurchase(tribe.dye, 6);
			}
			assertEquals(0, quantity(ItemID.COINS));
			openBankAt(returnBank);
			depositExcept(Set.of());
		}

		private void observeBrimhavenToadflax()
		{
			// The fixture uses the paid Port Sarim crossing in both directions and observes three active tags.
			client.position = new WorldPoint(3027, 3217, 0);
			consume(ItemID.COINS, MUSA_FARE);
			client.position = DALLAS_AT_MUSA_POINT;
			client.position = new WorldPoint(2809, 3194, 0);
			consume(ItemID.COINS, 200);
			assertTrue(client.client.getRealSkillLevel(Skill.AGILITY) >= 38);
			for (int tag = 0; tag < 3; tag++)
			{
				receiveGhostItem(ItemID.AGILITYARENA_VOUCHER);
				receiveGhostItem(ItemID.AGILITYARENA_TICKET_NEW);
			}
			client.position = new WorldPoint(2810, 3192, 0);
			consume(ItemID.AGILITYARENA_VOUCHER, 3);
			receiveGhostItem(ItemID.TOADFLAX);
			client.position = DALLAS_AT_MUSA_POINT;
			consume(ItemID.COINS, MUSA_FARE);
			client.position = new WorldPoint(3027, 3217, 0);
		}

		private void observeYubiuskPurchase(int item, int price)
		{
			consume(ItemID.COINS, price);
			receiveGhostItem(item);
		}

		private int bankedYubiuskFood()
		{
			return ItemCollections.GOOD_EATING_FOOD.getItems().stream()
				.filter(item -> bankStock.getOrDefault(item, 0) >= 5).findFirst().orElse(-1);
		}

		int reachTheGoblinTemple()
		{
			var quest = QuestHelperQuest.LAND_OF_THE_GOBLINS;
			int stage = VarbitID.LOTG;
			assertReviewedQuestStart(quest);
			openBankAt(DorgeshTransit.CITY_BANK);
			depositExcept(Set.of());
			depositWornEquipment();
			var lightPack = packFor(Stop.LOTG_START);
			var light = lightPack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& ItemCollections.LIGHT_SOURCES.getItems().contains(entry.getItemId())).findFirst().orElseThrow();
			withdraw(lightPack, light.getItemId(), 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.LOTG_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.LOTG_ZANIK);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.LOTG_GUARDS);
			client.position = new WorldPoint(2580, 9851, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(12);
			visitMidCheckpoint(Stop.LOTG_RECIPE);
			when(client.client.getVarbitValue(stage)).thenReturn(16);
			openBankAt(new WorldPoint(2946, 3368, 0));
			withdraw(packFor(Stop.LOTG_POTION), ItemID.TOADFLAXVIAL, 1);
			var templePack = packFor(Stop.LOTG_TEMPLE);
			if (bankStock.containsKey(ItemID.GOBLIN_ARMOUR_BLACK)) withdraw(templePack, ItemID.GOBLIN_ARMOUR_BLACK, 1);
			else
			{
				withdraw(templePack, ItemID.VIAL_EMPTY, 1);
				withdraw(templePack, ItemID.PESTLE_AND_MORTAR, 1);
			}
			client.bankOpen = false;
			assertMidCheckpoint(Stop.LOTG_POTION);
			client.position = Stop.LOTG_RECIPE.destination;
			receiveGhostItem(ItemID.LOTG_PHARMAKOS_BERRY);
			consume(ItemID.LOTG_PHARMAKOS_BERRY, 1);
			consume(ItemID.TOADFLAXVIAL, 1);
			receiveGhostItem(ItemID.LOTG_3DOSEGOBLIN);
			visitMidCheckpoint(Stop.LOTG_TEMPLE);
			client.position = new WorldPoint(2580, 9851, 0);
			consume(ItemID.LOTG_3DOSEGOBLIN, 1);
			receiveGhostItem(ItemID.LOTG_2DOSEGOBLIN);
			assertEquals(0, client.worn.length);
			when(client.client.getVarbitValue(VarbitID.LOTG_PLAYER_IS_A_GOBLIN)).thenReturn(1);
			client.position = new WorldPoint(3747, 4322, 0);
			when(client.client.getVarbitValue(stage)).thenReturn(22);
			if (quantity(ItemID.GOBLIN_ARMOUR_BLACK) == 0)
			{
				assertMidCheckpoint(Stop.LOTG_BLACK_MAIL);
				assertEquals(1, quantity(ItemID.PESTLE_AND_MORTAR));
				receiveGhostItem(ItemID.GOLEM_MUSHROOM);
				consume(ItemID.GOLEM_MUSHROOM, 1);
				consume(ItemID.VIAL_EMPTY, 1);
				receiveGhostItem(ItemID.GOLEM_INK);
				receiveGhostItem(ItemID.GOBLIN_ARMOUR);
				consume(ItemID.GOLEM_INK, 1);
				consume(ItemID.GOBLIN_ARMOUR, 1);
				receiveGhostItem(ItemID.GOBLIN_ARMOUR_BLACK);
			}
			assertMidCheckpoint(Stop.LOTG_ZANIK_CELL);
			equipGhostItem(ItemID.GOBLIN_ARMOUR_BLACK);
			receiveGhostItem(ItemID.DORGESH_TELEPORT_ARTIFACT);
			consume(ItemID.DORGESH_TELEPORT_ARTIFACT, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(28);
			assertMidCheckpoint(Stop.LOTG_BIGHEAD);
			when(client.client.getVarbitValue(stage)).thenReturn(34);
			return light.getItemId();
		}

		void collectTheTempleKeys(int light)
		{
			assertMidCheckpoint(Stop.LOTG_BLACK_KEY);
			assertTrue(wearing(ItemID.GOBLIN_ARMOUR_BLACK));
			receiveGhostItem(ItemID.LOTG_KEY_BLACK);
			when(client.client.getVarbitValue(VarbitID.LOTG_PLAYER_IS_A_GOBLIN)).thenReturn(0);
			visitMidCheckpoint(Stop.LOTG_AGGIE);
			when(client.client.getVarbitValue(VarbitID.LOTG_KNOW_ABOUT_FISH)).thenReturn(1);
			openBankAt(new WorldPoint(3092, 3245, 0));
			depositWornEquipment();
			depositExcept(Set.of(light, ItemID.LOTG_KEY_BLACK, ItemID.LOTG_2DOSEGOBLIN));
			var fishPack = packFor(Stop.LOTG_WHITEFISH);
			withdraw(fishPack, ItemID.FISHING_ROD, 1);
			withdraw(fishPack, ItemID.MORT_SLIMEY_EEL, 1);
			withdrawCombatStock(ItemID.COINS, 5);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.LOTG_WHITEFISH);
			consume(ItemID.MORT_SLIMEY_EEL, 1);
			receiveGhostItem(ItemID.LOTG_WHITEFISH);
			openBankAt(new WorldPoint(3092, 3245, 0));
			withdraw(packFor(Stop.LOTG_BLEACH), ItemID.GOBLIN_ARMOUR_BLACK, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.LOTG_BLEACH);
			consume(ItemID.COINS, 5);
			consume(ItemID.GOBLIN_ARMOUR_BLACK, 1);
			consume(ItemID.LOTG_WHITEFISH, 1);
			receiveGhostItem(ItemID.GOBLIN_ARMOUR_WHITE);
			openBankAt(new WorldPoint(3092, 3245, 0));
			depositExcept(Set.of(light, ItemID.LOTG_KEY_BLACK, ItemID.LOTG_2DOSEGOBLIN, ItemID.GOBLIN_ARMOUR_WHITE));
			var entry = packFor(Stop.LOTG_PURPLE);
			for (var tribe : GoblinTempleProgress.TRIBES.subList(1, 5))
			{
				int supply = bankStock.containsKey(tribe.mail) ? tribe.mail : tribe.dye;
				withdraw(entry, supply, 1);
			}
			withdrawCombatStock(ItemID.RUNE_SWORD, 1);
			int food = bankedYubiuskFood();
			if (food >= 0) withdrawCombatStock(food, 5);
			else food = prepareCombatFood(5);
			client.bankOpen = false;
			client.position = new WorldPoint(2580, 9851, 0);
			consume(ItemID.LOTG_2DOSEGOBLIN, 1);
			receiveGhostItem(ItemID.LOTG_1DOSEGOBLIN);
			when(client.client.getVarbitValue(VarbitID.LOTG_PLAYER_IS_A_GOBLIN)).thenReturn(1);
			client.position = new WorldPoint(3747, 4322, 0);
			for (var tribe : GoblinTempleProgress.TRIBES.subList(1, 6))
			{
				assertMidCheckpoint(tribe.stop);
				if (quantity(tribe.mail) == 0)
				{
					receiveGhostItem(ItemID.GOBLIN_ARMOUR);
					consume(ItemID.GOBLIN_ARMOUR, 1);
					consume(tribe.dye, 1);
					receiveGhostItem(tribe.mail);
				}
				for (var previous : client.worn) receiveGhostItem(previous.getId());
				client.worn = new Item[0];
				equipGhostItem(tribe.mail);
				receiveGhostItem(tribe.key);
			}
			assertMidCheckpoint(Stop.LOTG_CRYPT);
			var keys = GoblinTempleProgress.TRIBES;
			assertTrue(keys.stream().allMatch(tribe -> quantity(tribe.key) == 1));
			for (var tribe : keys) consume(tribe.key, 1);
			client.position = new WorldPoint(3742, 4389, 0);
			when(client.client.getVarbitValue(VarbitID.LOTG)).thenReturn(36);
			when(client.client.getVarbitValue(VarbitID.LOTG_PLAYER_IS_A_GOBLIN)).thenReturn(0);
			client.worn = new Item[0];
			equipGhostItem(ItemID.RUNE_SWORD);
			var priests = List.of(Stop.LOTG_SNOTHEAD, Stop.LOTG_SNAILFEET, Stop.LOTG_MOSSCHIN, Stop.LOTG_REDEYES,
				Stop.LOTG_STRONGBONES);
			for (int index = 0; index < priests.size(); index++)
			{
				assertMidCheckpoint(priests.get(index));
				consume(food, 1);
				updateBag();
				when(client.client.getVarbitValue(VarbitID.LOTG)).thenReturn(40 + 2 * index);
			}
		}

		void followTheHighPriestsToYubiusk()
		{
			int stage = VarbitID.LOTG;
			visitMidCheckpoint(Stop.LOTG_OLDAK);
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			visitMidCheckpoint(Stop.LOTG_MACHINE);
			client.position = new WorldPoint(2714, 5222, 3);
			assertTrue(GoblinTempleProgress.inSouthDungeon(client.position));
			when(client.client.getVarbitValue(VarbitID.LOTG_CONNECTORS_1)).thenReturn(9);
			when(client.client.getVarbitValue(VarbitID.LOTG_CONNECTORS_2)).thenReturn(4);
			when(client.client.getVarbitValue(VarbitID.LOTG_CONNECTORS_3)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.LOTG_FAIRY_RING_ANIMATING)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(52);
			client.position = new WorldPoint(3537, 4389, 0);
			assertTrue(GoblinTempleProgress.inYubiusk(client.position));
			assertMidCheckpoint(Stop.LOTG_FINISH);
			claimReviewedRewards(QuestHelperQuest.LAND_OF_THE_GOBLINS, 2,
				Map.of(Skill.AGILITY, 8_000, Skill.FISHING, 8_000, Skill.THIEVING, 8_000, Skill.HERBLORE, 8_000));
		}

		void returnThormacsScorpions()
		{
			var quest = QuestHelperQuest.SCORPION_CATCHER;
			int stage = QuestVarPlayer.QUEST_SCORPION_CATCHER.getId();
			assertEquals(2, journal.get(ALFRED_GRIMHANDS_BARCRAWL.getId()));
			assertReviewedQuestStart(quest, false); // The base Prayer gate applies later at the monastery.
			int agility = client.client.getBoostedSkillLevel(Skill.AGILITY);
			assertTrue(agility >= 70);
			if (agility < 80 && !wearing(ItemID.ANTIDRAGONBREATHSHIELD))
			{
				openBankAt(EAST_ARDOUGNE_BANK);
				depositExcept(Set.of(ItemID.LOBSTER));
				depositWornEquipment();
				if (bankStock.getOrDefault(ItemID.ANTIDRAGONBREATHSHIELD, 0) == 0)
				{
					assertEquals(2, journal.get(QuestHelperQuest.DRAGON_SLAYER_I.getId()));
					client.position = new WorldPoint(3209, 3222, 1); // Duke Horacio replaces a lost shield.
					client.bankOpen = false;
					receiveGhostItem(ItemID.ANTIDRAGONBREATHSHIELD);
				}
				else withdrawCombatStock(ItemID.ANTIDRAGONBREATHSHIELD, 1);
				equipGhostItem(ItemID.ANTIDRAGONBREATHSHIELD);
				client.bankOpen = false;
			}

			visitMidCheckpoint(Stop.SCR_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(1);
			receiveGhostItem(ItemID.SCORPIONCAGEEMPTY);
			visitMidCheckpoint(Stop.SCR_SEER);
			when(client.client.getVarpValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.SCR_DUNGEON);
			client.position = ScorpionProgress.TAVERLEY_LADDER;
			if (agility < 80) assertTrue(wearing(ItemID.ANTIDRAGONBREATHSHIELD));
			visitMidCheckpoint(agility >= 80 ? Stop.SCR_SPIKES : Stop.SCR_PIPE);
			client.position = new WorldPoint(2878, 9807, 0);
			assertTrue(ScorpionProgress.deep(client.position));
			visitMidCheckpoint(Stop.SCR_WALL);
			client.position = Stop.SCR_TAVERLEY.destination;
			visitMidCheckpoint(Stop.SCR_TAVERLEY);
			consume(ItemID.SCORPIONCAGEEMPTY, 1);
			receiveGhostItem(ItemID.SCORPIONCAGEA);

			var exit = CheckpointPlanner.travelLeg(client.position, Stop.SCR_MONASTERY.destination, observedTravel());
			assertNotNull(exit);
			assertEquals(ScorpionProgress.TAVERLEY_LADDER, exit.departure);
			assertEquals(ScorpionProgress.TAVERLEY, exit.arrival);
			client.position = exit.arrival;
			visitMidCheckpoint(Stop.SCR_MONASTERY);
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 31);
			client.position = new WorldPoint(3057, 3483, 1);
			consume(ItemID.SCORPIONCAGEA, 1);
			receiveGhostItem(ItemID.SCORPIONCAGEAC);
			visitMidCheckpoint(Stop.SCR_OUTPOST);
			consume(ItemID.SCORPIONCAGEAC, 1);
			receiveGhostItem(ItemID.SCORPIONCAGEFULL);
			visitMidCheckpoint(Stop.SCR_FINISH);
			consume(ItemID.SCORPIONCAGEFULL, 1);
			updateBag();
			claimReviewedRewards(quest, 1, Map.of(Skill.STRENGTH, 6_625));
		}

		void helpTheArdougneMonks()
		{
			var quest = QuestHelperQuest.MONKS_FRIEND;
			int stage = QuestVarPlayer.QUEST_MONKS_FRIEND.getId();
			assertReviewedQuestStart(quest);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			if (bankStock.getOrDefault(ItemID.JUG_WATER, 0) > 0)
				withdraw(packFor(Stop.MONK_START), ItemID.JUG_WATER, 1);
			if (bankStock.getOrDefault(ItemID.LOGS, 0) > 0)
				withdraw(packFor(Stop.MONK_START), ItemID.LOGS, 1);
			client.bankOpen = false;
			if (quantity(ItemID.JUG_WATER) == 0)
			{
				client.position = new WorldPoint(2670, 3147, 0); // The jug in the Port Khazard general store.
				receiveGhostItem(ItemID.JUG_WATER);
			}
			if (quantity(ItemID.LOGS) == 0)
			{
				client.position = new WorldPoint(2650, 3156, 0);
				receiveGhostItem(ItemID.WOODPLANK);
			}
			visitMidCheckpoint(Stop.MONK_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.MONK_DEN);
			client.position = Stop.MONK_DEN_EXIT.destination;
			visitMidCheckpoint(Stop.MONK_BLANKET);
			receiveGhostItem(ItemID.CHILDS_BLANKET);
			visitMidCheckpoint(Stop.MONK_DEN_EXIT);
			client.position = Stop.MONK_DEN.destination;
			visitMidCheckpoint(Stop.MONK_BLANKET_HAND);
			consume(ItemID.CHILDS_BLANKET, 1);
			updateBag();
			for (var transition : List.of(Map.entry(20, Stop.MONK_STORY), Map.entry(30, Stop.MONK_CEDRIC),
				Map.entry(40, Stop.MONK_WATER)))
			{
				when(client.client.getVarpValue(stage)).thenReturn(transition.getKey());
				visitMidCheckpoint(transition.getValue());
			}
			consume(ItemID.JUG_WATER, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(50);
			visitMidCheckpoint(Stop.MONK_CART);
			when(client.client.getVarpValue(stage)).thenReturn(60);
			visitMidCheckpoint(Stop.MONK_WOOD);
			consume(quantity(ItemID.LOGS) > 0 ? ItemID.LOGS : ItemID.WOODPLANK, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(70);
			visitMidCheckpoint(Stop.MONK_FINISH);
			claimReviewedRewards(quest, 1, Map.of(Skill.WOODCUTTING, 2_000));
			inventory.merge(ItemID.LAWRUNE, 8, Integer::sum);
			updateBag();
		}

		void recoverTheRantukiTotem(int fareBudget)
		{
			var quest = QuestHelperQuest.TRIBAL_TOTEM;
			int stage = QuestVarPlayer.QUEST_TRIBAL_TOTEM.getId();
			assertReviewedQuestStart(quest, false); // Thieving applies at the trapped stairs.
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of(ItemID.LAWRUNE));
			int bankedFare = Math.min(fareBudget, bankStock.getOrDefault(ItemID.COINS, 0));
			if (bankedFare > 0) withdrawCombatStock(ItemID.COINS, bankedFare);
			if (bankedFare < fareBudget)
			{
				// Observe the missing GP in inventory before leaving for the ferries.
				inventory.merge(ItemID.COINS, fareBudget - bankedFare, Integer::sum);
				updateBag();
			}
			client.bankOpen = false;
			takeRantukiFerry(Stop.TOT_START);
			visitMidCheckpoint(Stop.TOT_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(1);
			takeRantukiFerry(Stop.TOT_LABEL);
			visitMidCheckpoint(Stop.TOT_LABEL);
			receiveGhostItem(ItemID.TRIBAL_TOTEM_LABEL);
			visitMidCheckpoint(Stop.TOT_CRATE);
			consume(ItemID.TRIBAL_TOTEM_LABEL, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(2);
			visitMidCheckpoint(Stop.TOT_DISPATCH);
			when(client.client.getVarpValue(stage)).thenReturn(3);
			visitMidCheckpoint(Stop.TOT_TELEPORT);
			when(client.client.getVarpValue(stage)).thenReturn(4);
			client.position = ArdougneQuestProgress.MANSION;
			visitMidCheckpoint(Stop.TOT_DOOR);
			client.position = Stop.TOT_STAIRS.destination;
			visitMidCheckpoint(Stop.TOT_STAIRS);
			assertTrue(client.client.getBoostedSkillLevel(Skill.THIEVING) >= 21);
			client.position = Stop.TOT_CHEST.destination;
			visitMidCheckpoint(Stop.TOT_CHEST);
			receiveGhostItem(ItemID.TRIBAL_TOTEM);
			visitMidCheckpoint(Stop.TOT_EXIT);
			client.position = new WorldPoint(2643, 3324, 0);
			takeRantukiFerry(Stop.TOT_FINISH);
			visitMidCheckpoint(Stop.TOT_FINISH);
			consume(ItemID.TRIBAL_TOTEM, 1);
			assertEquals(fareBudget - 90, quantity(ItemID.COINS));
			claimReviewedRewards(quest, 1, Map.of(Skill.THIEVING, 1_775));
			inventory.merge(ItemID.SWORDFISH, 5, Integer::sum);
			updateBag();
		}

		private void takeRantukiFerry(Stop destination)
		{
			var ferry = KaramjaTravel.crossing(client.position, destination.destination);
			assertNotNull(ferry);
			assertEquals(30, ferry.coins);
			client.position = ferry.departure;
			consume(ItemID.COINS, 30);
			client.position = ferry.arrival;
			updateBag();
		}

		void reopenTheKourendHouseInvestigations()
		{
			var queen = QuestHelperQuest.THE_QUEEN_OF_THIEVES;
			assertReviewedQuestStart(queen);
			if (KaramjaTravel.island(client.position)) takeRantukiFerry(Stop.QUEEN_START);
			openBankAt(DRAYNOR_BANK);
			depositExcept(Set.of(ItemID.LOBSTER, ItemID.SWORDFISH));
			var supplies = snapshots();
			var pack = TripSupplies.housePack(supplies, Stop.QUEEN_START,
				new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, supplies));
			if (bankStock.getOrDefault(ItemID.STEW, 0) > 0) withdraw(pack, ItemID.STEW, 1);
			else
			{
				assertTrue(client.client.getRealSkillLevel(Skill.COOKING) >= 25);
				int banked = Math.min(6, bankStock.getOrDefault(ItemID.COINS, 0));
				if (banked > 0) withdraw(pack, ItemID.COINS, banked);
				if (banked < 6)
				{
					assertEquals("Make another " + (6 - banked) + " GP.", pack.coinShortfallAdvice(false));
					inventory.merge(ItemID.COINS, 6 - banked, Integer::sum);
					updateBag();
				}
			}
			var usableSwords = List.of(ItemID.RUNE_SWORD, lighthouseSword());
			if (usableSwords.stream().noneMatch(this::wearing))
			{
				int sword = usableSwords.stream().filter(id -> bankStock.getOrDefault(id, 0) > 0).findFirst().orElseThrow();
				withdrawCombatStock(sword, 1);
				equipGhostItem(sword);
			}
			client.bankOpen = false;
			var ferry = KourendRoute.ferry(client.position, Stop.QUEEN_START.destination);
			assertNotNull(ferry);
			assertEquals(0, ferry.coins);
			client.position = ferry.departure;
			client.position = ferry.arrival;
			assertHouseCheckpoint(Stop.QUEEN_START);
			client.position = Stop.QUEEN_START.destination;
			journal.put(queen.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.PISCQUEST)).thenReturn(3);
			client.position = new WorldPoint(1794, 3757, 0);
			if (quantity(ItemID.STEW) == 0)
			{
				consume(ItemID.COINS, 6);
				// The preparation occurs in Piscarilius before O'Reilly sees the finished stew.
				receiveGhostItem(ItemID.STEW);
			}
			consume(ItemID.STEW, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.PISCQUEST)).thenReturn(4);
			client.position = new WorldPoint(1767, 10146, 0); // Speak to Devan in the Warrens.
			when(client.client.getVarbitValue(VarbitID.PISCQUEST)).thenReturn(6);
			client.position = new WorldPoint(1847, 3734, 0); // Return above ground to confront Conrad.
			when(client.client.getVarbitValue(VarbitID.PISCQUEST)).thenReturn(7);
			client.position = new WorldPoint(1764, 10158, 0);
			when(client.client.getVarbitValue(VarbitID.PISCQUEST)).thenReturn(10);
			assertHouseCheckpoint(Stop.QUEEN_EVIDENCE);
			client.position = new WorldPoint(1681, 3677, 1);
			receiveGhostItem(ItemID.PISCQUEST_DOCUMENTS);
			when(client.client.getVarbitValue(VarbitID.PISCQUEST)).thenReturn(11);
			assertHouseCheckpoint(Stop.QUEEN_HAND_IN);
			client.position = Stop.QUEEN_HAND_IN.destination;
			consume(ItemID.PISCQUEST_DOCUMENTS, 1);
			when(client.client.getVarbitValue(VarbitID.PISCQUEST)).thenReturn(12);
			client.position = new WorldPoint(1764, 10158, 0);
			claimReviewedRewards(queen, 1, Map.of(Skill.THIEVING, 2_000));
			inventory.merge(ItemID.COINS, 2_000, Integer::sum);
			updateBag();
			client.position = new WorldPoint(1813, 3745, 0); // Exit the Warrens before walking to Hosidius.
			finishTheDepthsOfDespair(usableSwords.stream().filter(this::wearing).findFirst().orElseThrow());
		}

		void finishTheDepthsOfDespair(int sword)
		{
			var depths = QuestHelperQuest.THE_DEPTHS_OF_DESPAIR;
			assertReviewedQuestStart(depths);
			assertHouseCheckpoint(Stop.DEPTHS_START);
			client.position = Stop.DEPTHS_START.destination;
			journal.put(depths.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.HOSIDIUSQUEST)).thenReturn(2);
			assertHouseCheckpoint(Stop.DEPTHS_BOOK);
			client.position = Stop.DEPTHS_BOOK.destination;
			when(client.client.getVarbitValue(VarbitID.HOSIDIUSQUEST)).thenReturn(3);
			receiveGhostItem(ItemID.HOSIDIUSQUEST_BOOK);
			assertHouseCheckpoint(Stop.DEPTHS_BOOK); // Picking up the book is separate from reading it.
			when(client.client.getVarbitValue(VarbitID.HOSIDIUSQUEST)).thenReturn(4);
			assertHouseCheckpoint(Stop.DEPTHS_CAVE);
			client.position = new WorldPoint(1690, 9750, 0);
			var houses = new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, snapshots());
			assertEquals(Stop.DEPTHS_CAVE, houses.interiorStop(client.position, houses.extend(List.of(), Set.of()).chains));
			assertTrue(wearing(sword));
			when(client.client.getVarbitValue(VarbitID.HOSIDIUSQUEST)).thenReturn(9); // Artur was found and the Sand Snake defeated.
			receiveGhostItem(ItemID.HOSIDIUSQUEST_ACCORD);
			when(client.client.getVarbitValue(VarbitID.HOSIDIUSQUEST)).thenReturn(10);
			assertHouseCheckpoint(Stop.DEPTHS_RETURN);
			client.position = Stop.DEPTHS_RETURN.destination;
			consume(ItemID.HOSIDIUSQUEST_ACCORD, 1);
			claimReviewedRewards(depths, 1, Map.of(Skill.AGILITY, 1_500));
			inventory.merge(ItemID.COINS, 4_000, Integer::sum);
			updateBag();
		}

		void finishTheKourendHouseInvestigations()
		{
			finishTheKourendHouseInvestigations(wearing(lighthouseSword()) ? lighthouseSword() : ItemID.RUNE_SWORD);
		}

		void finishTheKourendHouseInvestigations(int sword)
		{
			var ascent = QuestHelperQuest.THE_ASCENT_OF_ARCEUUS;
			var tale = QuestHelperQuest.TALE_OF_THE_RIGHTEOUS;
			assertReviewedQuestStart(ascent);
			assertReviewedQuestStart(tale);
			var houses = new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, snapshots());
			var before = new KingdomRoute(client.client, houses).extend(houses.extend(List.of(), Set.of()), Set.of());
			assertEquals(Set.of(Stop.ASCENT_FINISH, Stop.TALE_FINISH), before.requires.get(Stop.DIV_START));

			visitHouseCheckpoint(Stop.ASCENT_MORI);
			journal.put(ascent.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(1);
			visitHouseCheckpoint(Stop.ASCENT_COUNCIL);
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(2);
			visitHouseCheckpoint(Stop.ASCENT_RETURN);
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(3);
			visitHouseCheckpoint(Stop.ASCENT_TOWER);
			client.position = new WorldPoint(1585, 3821, 0);
			assertTrue(wearing(sword));
			for (int stage : List.of(4, 5, 6))
			{
				when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(stage);
				assertHouseCheckpoint(Stop.ASCENT_TOWER);
			}
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(7);
			visitHouseCheckpoint(Stop.ASCENT_TASAKAAL);
			client.position = new WorldPoint(1312, 10211, 0);
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(8);
			visitHouseCheckpoint(Stop.ASCENT_TRACK);
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(9);
			for (int trail : List.of(VarbitID.ARCQUEST_HUNTING_TRAIL_2, VarbitID.ARCQUEST_HUNTING_TRAIL_3,
				VarbitID.ARCQUEST_HUNTING_TRAIL_4, VarbitID.ARCQUEST_HUNTING_TRAIL_5, VarbitID.ARCQUEST_HUNTING_TRAIL_6))
			{
				when(client.client.getVarbitValue(trail)).thenReturn(1);
				assertHouseCheckpoint(Stop.ASCENT_TRACK);
			}
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(10);
			assertHouseCheckpoint(Stop.ASCENT_TRACK); // The trapped soul and the Tasakaal report share this checkpoint.
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(11);
			client.position = new WorldPoint(1312, 10211, 0);
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(12);
			visitHouseCheckpoint(Stop.ASCENT_DEVICE);
			when(client.client.getVarbitValue(VarbitID.ARCQUEST)).thenReturn(13);
			visitHouseCheckpoint(Stop.ASCENT_FINISH);
			client.position = new WorldPoint(1580, 3821, 1);
			claimReviewedRewards(ascent, 1, Map.of(Skill.HUNTER, 1_500, Skill.RUNECRAFT, 500));
			inventory.merge(ItemID.COINS, 2_000, Integer::sum);
			updateBag();

			openBankAt(new WorldPoint(1748, 3601, 0));
			depositExcept(Set.of(ItemID.COINS, ItemID.LOBSTER, ItemID.SWORDFISH));
			int mineTool = bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE;
			var prices = Map.of(ItemID.SHORTBOW, 50, ItemID.BRONZE_ARROW, 1, ItemID.AIRRUNE, 4, ItemID.MINDRUNE, 3,
				ItemID.ROPE, 22, mineTool, 1);
			var missing = new HashSet<Integer>();
			for (int item : prices.keySet())
			{
				if (bankStock.getOrDefault(item, 0) > 0) withdrawCombatStock(item, 1);
				else missing.add(item);
			}
			client.bankOpen = false;
			// Purchases are observed in the fixture as the player passes through the towns on the route.
			buyTaleSupplies(prices, missing, ItemID.ROPE); // Horace in Hosidius.
			buyTaleSupplies(prices, missing, ItemID.SHORTBOW, ItemID.BRONZE_ARROW); // Daryl in Shayzien.
			visitHouseCheckpoint(Stop.TALE_START);
			journal.put(tale.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(1);
			visitHouseCheckpoint(Stop.TALE_ARCHIVE);
			buyTaleSupplies(prices, missing, ItemID.AIRRUNE, ItemID.MINDRUNE); // Thyria in Arceuus.
			client.position = new WorldPoint(1553, 10223, 0);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(2);
			assertHouseCheckpoint(Stop.TALE_ARCHIVE);
			client.position = new WorldPoint(1580, 10199, 0);
			assertTrue(wearing(sword));
			assertEquals(0, activeSpellbook);
			consume(ItemID.AIRRUNE, 1);
			consume(ItemID.MINDRUNE, 1);
			// The device takes the Magic and melee hits on the west side, then the ranged hit on the east.
			var meleeGear = client.worn;
			consume(ItemID.SHORTBOW, 1);
			client.worn = new Item[]{new Item(ItemID.SHORTBOW, 1)};
			consume(ItemID.BRONZE_ARROW, 1);
			client.worn = meleeGear;
			receiveGhostItem(ItemID.SHORTBOW);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(4);
			client.position = new WorldPoint(1577, 10213, 0); // Examine the skeleton after solving the crystals.
			assertHouseCheckpoint(Stop.TALE_ARCHIVE);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(5);
			visitHouseCheckpoint(Stop.TALE_RIMOR);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(6);
			visitHouseCheckpoint(Stop.TALE_PERMISSION);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(7);
			buyTaleSupplies(prices, missing, mineTool); // Toothy in Lovakengj.
			assertTrue(missing.isEmpty());
			visitHouseCheckpoint(Stop.TALE_EXPEDITION);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(8);
			client.position = new WorldPoint(1215, 3559, 0);
			consume(ItemID.ROPE, 1);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(9);
			client.position = new WorldPoint(1182, 9974, 0);
			assertEquals(1, quantity(mineTool));
			client.position = new WorldPoint(1201, 9960, 0); // Through the rockfall and past the corrupt lizardman.
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(10);
			assertHouseCheckpoint(Stop.TALE_EXPEDITION);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(11);
			client.position = new WorldPoint(1215, 3559, 0);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(12);
			client.position = new WorldPoint(1182, 9974, 0);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(13);
			assertHouseCheckpoint(Stop.TALE_EXPEDITION); // Hear Gnosi’s account before returning to Shiro.
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(14);
			visitHouseCheckpoint(Stop.TALE_REPORT);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(15);
			visitHouseCheckpoint(Stop.TALE_SEARCH);
			when(client.client.getVarbitValue(VarbitID.SHAYZIENQUEST)).thenReturn(16);
			visitHouseCheckpoint(Stop.TALE_FINISH);
			claimReviewedRewards(tale, 1, Map.of(Skill.MINING, 1_500));
			inventory.merge(ItemID.COINS, 8_000, Integer::sum);
			updateBag();

			assertReviewedQuestStart(QuestHelperQuest.A_KINGDOM_DIVIDED);
			houses = new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, snapshots());
			var after = new KingdomRoute(client.client, houses).extend(houses.extend(List.of(), Set.of()), Set.of());
			assertTrue(after.chains.stream().anyMatch(chain -> chain.get(0) == Stop.DIV_START));
			assertTrue(after.requires.getOrDefault(Stop.DIV_START, Set.of()).isEmpty());
		}

		private void buyTaleSupplies(Map<Integer, Integer> prices, Set<Integer> missing, int... stock)
		{
			for (int item : stock)
			{
				if (!missing.remove(item)) continue;
				consume(ItemID.COINS, prices.get(item));
				receiveGhostItem(item);
			}
		}

		private void visitHouseCheckpoint(Stop stop)
		{
			assertHouseCheckpoint(stop);
			client.position = stop.destination;
		}

		void finishTheKingdomInvestigation()
		{
			finishTheKingdomInvestigation(wearing(lighthouseSword()) ? lighthouseSword() : ItemID.RUNE_SWORD);
		}

		void finishTheKingdomInvestigation(int sword)
		{
			var quest = QuestHelperQuest.A_KINGDOM_DIVIDED;
			assertReviewedQuestStart(quest);
			var hosidiusBank = new WorldPoint(1748, 3601, 0);
			openBankAt(hosidiusBank);
			depositExcept(Set.of(ItemID.COINS));
			assertTrue(wearing(sword));
			int fish = Math.min(8, bankStock.getOrDefault(ItemID.SWORDFISH, 0));
			if (fish > 0) withdrawCombatStock(ItemID.SWORDFISH, fish);
			int harpoonPrice = 5;
			if (fish < 8 && bankStock.containsKey(ItemID.HARPOON))
			{
				withdrawCombatStock(ItemID.HARPOON, 1);
				harpoonPrice = 0;
			}
			int axe = List.of(ItemID.RUNE_AXE, ItemID.STEEL_AXE, ItemID.BRONZE_AXE).stream()
				.filter(bankStock::containsKey).findFirst().orElse(ItemID.BRONZE_AXE);
			if (bankStock.containsKey(axe)) withdrawCombatStock(axe, 1);
			var spell = Map.of(ItemID.AIRRUNE, 3, ItemID.FIRERUNE, 4, ItemID.CHAOSRUNE, 1);
			for (var rune : spell.entrySet())
			{
				int banked = Math.min(rune.getValue(), bankStock.getOrDefault(rune.getKey(), 0));
				if (banked > 0) withdrawCombatStock(rune.getKey(), banked);
			}
			client.bankOpen = false;
			if (fish < 8)
			{
				var outbound = KourendRoute.ferry(client.position, new WorldPoint(2804, 3437, 0));
				assertNotNull(outbound);
				assertEquals(0, outbound.coins);
				client.position = outbound.arrival;
				client.position = new WorldPoint(2836, 3430, 0); // Harry in Catherby.
				if (harpoonPrice > 0)
				{
					consume(ItemID.COINS, harpoonPrice);
					receiveGhostItem(ItemID.HARPOON);
				}
				assertTrue(client.client.getRealSkillLevel(Skill.FISHING) >= 50);
				assertTrue(client.client.getRealSkillLevel(Skill.COOKING) >= 45);
				for (int caught = fish; caught < 8; caught++)
				{
					client.position = new WorldPoint(2838, 3430, 0);
					receiveGhostItem(ItemID.RAW_SWORDFISH);
					client.position = new WorldPoint(2817, 3443, 0);
					consume(ItemID.RAW_SWORDFISH, 1);
					receiveGhostItem(ItemID.SWORDFISH);
				}
				var inbound = KourendRoute.ferry(client.position, hosidiusBank);
				assertNotNull(inbound);
				assertEquals(0, inbound.coins);
				client.position = inbound.arrival;
			}
			if (quantity(axe) == 0)
			{
				// Perry's stock is public and the bronze axe has no Woodcutting requirement.
				consume(ItemID.COINS, 51);
				receiveGhostItem(axe);
			}

			visitKingdomCheckpoint(Stop.DIV_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(10);
			visitKingdomCheckpoint(Stop.DIV_SEARCH_HOME);
			client.position = new WorldPoint(1676, 3680, 1);
			receiveGhostItem(ItemID.AKD_HUGHES_RECEIPT);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(12);
			visitKingdomCheckpoint(Stop.DIV_SEARCH_HOME); // Reading the receipt does not replace speaking to Tomas.
			when(client.client.getVarbitValue(VarbitID.AKD_TOMAS_LIE)).thenReturn(1);
			visitKingdomCheckpoint(Stop.DIV_FUGGY);
			consume(ItemID.AKD_HUGHES_RECEIPT, 1);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(14);
			visitKingdomCheckpoint(Stop.DIV_JUDGE);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(18);
			assertTrue(wearing(sword));
			consume(ItemID.SWORDFISH, 2); // Observed melee victory over the Judge of Yama.
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(20);
			visitKingdomCheckpoint(Stop.DIV_JUDGE_REPORT);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(30);
			visitKingdomCheckpoint(Stop.DIV_DIARY);
			var runePrices = Map.of(ItemID.AIRRUNE, 4, ItemID.FIRERUNE, 4, ItemID.CHAOSRUNE, 90);
			for (var rune : spell.entrySet())
			{
				int missing = rune.getValue() - quantity(rune.getKey());
				if (missing == 0) continue;
				// Thyria stocks elemental and chaos runes in Arceuus.
				consume(ItemID.COINS, missing * runePrices.get(rune.getKey()));
				inventory.merge(rune.getKey(), missing, Integer::sum);
			}
			client.position = new WorldPoint(1553, 10223, 0);
			receiveGhostItem(ItemID.AKD_ROSE_KEY);
			consume(ItemID.AKD_ROSE_KEY, 1);
			receiveGhostItem(ItemID.AKD_ROSE_DIARY);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(34);
			visitKingdomCheckpoint(Stop.DIV_READ_DIARY);
			consume(ItemID.AKD_ROSE_DIARY, 1);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(42);
			visitKingdomCheckpoint(Stop.DIV_FORTHOS);
			assertEquals(1, quantity(axe));
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(54);
			visitKingdomCheckpoint(Stop.DIV_ICE);
			consume(ItemID.SWORDFISH, 1); // The assassin precedes the Fire Bolt checkpoint.
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(60);
			var houses = new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, snapshots());
			assertFalse(new KingdomRoute(client.client, houses).needsStandardSpellbook(Stop.DIV_ICE));
			spell.forEach(this::consume);
			receiveGhostItem(ItemID.AKD_SETTLEMENT_RUINS_KEY);
			consume(ItemID.AKD_SETTLEMENT_RUINS_KEY, 1);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(68);
			visitKingdomCheckpoint(Stop.DIV_STATUES);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(78);
			visitKingdomCheckpoint(Stop.DIV_SHACK);
			client.position = new WorldPoint(1190, 10266, 0);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(84);
			visitKingdomCheckpoint(Stop.DIV_KAHT);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(88);
			visitKingdomCheckpoint(Stop.DIV_EGG);
			receiveGhostItem(ItemID.AKD_LIZARDMAN_EGG);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(90);
			visitKingdomCheckpoint(Stop.DIV_TEMPLE);
			client.position = new WorldPoint(1323, 10080, 0);
			consume(ItemID.AKD_LIZARDMAN_EGG, 1);
			receiveGhostItem(ItemID.AKD_LIZARDMAN_KEY);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(92);
			assertKingdomCheckpoint(Stop.DIV_TEMPLE);
			consume(ItemID.AKD_LIZARDMAN_KEY, 1);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(96);
			visitKingdomCheckpoint(Stop.DIV_XAMPHUR);
			client.position = new WorldPoint(3036, 5921, 0);
			assertTrue(wearing(sword));
			consume(ItemID.SWORDFISH, 2);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(104);
			assertKingdomCheckpoint(Stop.DIV_XAMPHUR); // The lab must still be searched after the fight.
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(106);
			visitKingdomCheckpoint(Stop.DIV_BURIAL);
			for (var invite : List.of(Map.entry(110, Stop.DIV_INVITE_ARCEUUS), Map.entry(112, Stop.DIV_INVITE_HOSIDIUS),
				Map.entry(114, Stop.DIV_INVITE_LOVAKENGJ), Map.entry(116, Stop.DIV_INVITE_PISCARILIUS),
				Map.entry(118, Stop.DIV_INVITE_SHAYZIEN)))
			{
				when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(invite.getKey());
				visitKingdomCheckpoint(invite.getValue());
			}
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(120);
			visitKingdomCheckpoint(Stop.DIV_BRIEFINGS);
			receiveGhostItem(ItemID.AKD_BROKEN_REDIRECTOR);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(124);
			for (var house : KingdomRoute.House.values()) when(client.client.getVarbitValue(house.varbit)).thenReturn(2);
			finishTheKingdomHouseErrands(hosidiusBank);

			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(134);
			visitKingdomCheckpoint(Stop.DIV_CORONATION);
			when(client.client.getVarbitValue(VarbitID.AKD)).thenReturn(148);
			visitKingdomCheckpoint(Stop.DIV_FINISH);
			assertTrue(freeSlots() >= 3);
			claimReviewedRewards(quest, 2, Map.of());
			receiveGhostItem(ItemID.BOOK_OF_THE_DEAD);
			receiveGhostItem(ItemID.AKD_LAMP);
			receiveGhostItem(ItemID.ARCHITECTURAL_ALLIANCE_LAMP);
		}

		private void finishTheKingdomHouseErrands(WorldPoint bank)
		{
			openBankAt(bank);
			depositExcept(Set.of(ItemID.COINS, ItemID.AKD_BROKEN_REDIRECTOR, ItemID.SWORDFISH));
			for (int item : List.of(ItemID.MOLTEN_GLASS, ItemID._4DOSE1DEFENSE, ItemID.LOVAKENGJ_SULPHUR, ItemID.ARCEUUS_ESSENCE_BLOCK_DARK))
				if (bankStock.containsKey(item)) withdrawCombatStock(item, 1);
			client.bankOpen = false;
			// An isolated fixture starts with these special supplies. The continuous profile resolves missing stock below.
			prepareKingdomErrandSupplies(bank);
			updateBag();
			visitKingdomCheckpoint(Stop.DIV_NULLIFIER);
			consume(ItemID.MOLTEN_GLASS, 1);
			consume(ItemID.ARCEUUS_ESSENCE_BLOCK_DARK, 1);
			receiveGhostItem(ItemID.AKD_DARK_NULLIFIER);
			var piscarilius = KingdomRoute.House.PISCARILIUS;
			when(client.client.getVarbitValue(piscarilius.varbit)).thenReturn(8);
			visitKingdomCheckpoint(Stop.DIV_CHASM);
			consume(ItemID.AKD_DARK_NULLIFIER, 1);
			when(client.client.getVarbitValue(piscarilius.varbit)).thenReturn(10);
			visitKingdomCheckpoint(Stop.DIV_PISCARILIUS_REPORT);
			when(client.client.getVarbitValue(piscarilius.varbit)).thenReturn(12);

			visitKingdomCheckpoint(Stop.DIV_SHIELDING);
			client.position = new WorldPoint(1312, 10211, 0);
			consume(ItemID.LOVAKENGJ_SULPHUR, 1);
			consume(quantity(ItemID._4DOSE1DEFENSE) > 0 ? ItemID._4DOSE1DEFENSE : ItemID._3DOSE1DEFENSE, 1);
			receiveGhostItem(ItemID.AKD_SULPHUR_POTION);
			consume(ItemID.AKD_SULPHUR_POTION, 1);
			consume(ItemID.AKD_BROKEN_REDIRECTOR, 1);
			receiveGhostItem(ItemID.AKD_SHIELDING_POTION);
			var arceuus = KingdomRoute.House.ARCEUUS;
			when(client.client.getVarbitValue(arceuus.varbit)).thenReturn(8);
			visitKingdomCheckpoint(Stop.DIV_DOORS);
			consume(ItemID.AKD_SHIELDING_POTION, 1);
			when(client.client.getVarbitValue(arceuus.varbit)).thenReturn(10);
			visitKingdomCheckpoint(Stop.DIV_ARCEUUS_REPORT);
			when(client.client.getVarbitValue(arceuus.varbit)).thenReturn(12);

			visitKingdomCheckpoint(Stop.DIV_RESCUE);
			consume(ItemID.SWORDFISH, 1);
			var hosidius = KingdomRoute.House.HOSIDIUS;
			when(client.client.getVarbitValue(hosidius.varbit)).thenReturn(8);
			visitKingdomCheckpoint(Stop.DIV_HOSIDIUS_REPORT);
			when(client.client.getVarbitValue(hosidius.varbit)).thenReturn(10);

			visitKingdomCheckpoint(Stop.DIV_FULLORE_LOVA);
			var lovakengj = KingdomRoute.House.LOVAKENGJ;
			when(client.client.getVarbitValue(lovakengj.varbit)).thenReturn(4);
			visitKingdomCheckpoint(Stop.DIV_PRISON);
			client.position = new WorldPoint(1437, 9946, 0);
			when(client.client.getVarbitValue(lovakengj.varbit)).thenReturn(6);
			visitKingdomCheckpoint(Stop.DIV_DECLARATION);
			consume(ItemID.SWORDFISH, 2);
			receiveGhostItem(ItemID.AKD_COUNCIL_DECLARATION);
			when(client.client.getVarbitValue(lovakengj.varbit)).thenReturn(14);
			visitKingdomCheckpoint(Stop.DIV_LOVA_REPORT);
			consume(ItemID.AKD_COUNCIL_DECLARATION, 1);
			when(client.client.getVarbitValue(lovakengj.varbit)).thenReturn(16);

			visitKingdomCheckpoint(Stop.DIV_JOURNAL);
			client.position = new WorldPoint(1898, 9957, 0);
			receiveGhostItem(ItemID.AKD_SHAYZIEN_JOURNAL);
			var shayzien = KingdomRoute.House.SHAYZIEN;
			when(client.client.getVarbitValue(shayzien.varbit)).thenReturn(6);
			visitKingdomCheckpoint(Stop.DIV_SHAYZIEN_REPORT);
			consume(ItemID.AKD_SHAYZIEN_JOURNAL, 1);
			when(client.client.getVarbitValue(shayzien.varbit)).thenReturn(8);
		}

		private void prepareKingdomErrandSupplies(WorldPoint bank)
		{
			if (quantity(ItemID.MOLTEN_GLASS) == 0 || quantity(ItemID._4DOSE1DEFENSE) == 0)
			{
				var outbound = KourendRoute.ferry(client.position, EAST_ARDOUGNE_BANK);
				assertNotNull(outbound);
				assertEquals(0, outbound.coins);
				client.position = outbound.arrival;
				if (quantity(ItemID.MOLTEN_GLASS) == 0)
				{
					client.position = new WorldPoint(2674, 3144, 0);
					consume(ItemID.COINS, 10);
					receiveGhostItem(ItemID.BUCKET_SAND);
					receiveGhostItem(ItemID.SODA_ASH);
					client.position = new WorldPoint(2614, 3326, 0);
					consume(ItemID.BUCKET_SAND, 1);
					consume(ItemID.SODA_ASH, 1);
					receiveGhostItem(ItemID.MOLTEN_GLASS);
				}
				if (quantity(ItemID._4DOSE1DEFENSE) == 0)
				{
					assertTrue(client.client.getRealSkillLevel(Skill.HERBLORE) >= 30);
					client.position = new WorldPoint(2931, 9848, 0); // Observed grimy ranarr drop from a Taverley chaos druid.
					receiveGhostItem(ItemID.UNIDENTIFIED_RANARR);
					consume(ItemID.UNIDENTIFIED_RANARR, 1);
					receiveGhostItem(ItemID.RANARR_WEED);
					client.position = new WorldPoint(2218, 3146, 0); // White berries in Isafdar.
					receiveGhostItem(ItemID.WHITE_BERRIES);
					client.position = new WorldPoint(2607, 3102, 0); // Vial of water from the Yanille herblore shop.
					consume(ItemID.COINS, 2);
					receiveGhostItem(ItemID.VIAL_WATER);
					consume(ItemID.VIAL_WATER, 1);
					consume(ItemID.RANARR_WEED, 1);
					receiveGhostItem(ItemID.RANARRVIAL);
					consume(ItemID.RANARRVIAL, 1);
					consume(ItemID.WHITE_BERRIES, 1);
					receiveGhostItem(ItemID._3DOSE1DEFENSE);
				}
				var inbound = KourendRoute.ferry(client.position, bank);
				assertNotNull(inbound);
				assertEquals(0, inbound.coins);
				client.position = inbound.arrival;
			}
			if (quantity(ItemID.LOVAKENGJ_SULPHUR) == 0 || quantity(ItemID.ARCEUUS_ESSENCE_BLOCK_DARK) == 0)
			{
				openBankAt(bank);
				int tool = bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE;
				withdrawCombatStock(tool, 1);
				if (bankStock.containsKey(ItemID.SLAYER_FACEMASK)) withdrawCombatStock(ItemID.SLAYER_FACEMASK, 1);
				client.bankOpen = false;
			}
			if (quantity(ItemID.LOVAKENGJ_SULPHUR) == 0)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 42);
				if (quantity(ItemID.SLAYER_FACEMASK) == 0)
				{
					client.position = new WorldPoint(1309, 3810, 0); // Konar's Slayer equipment shop.
					consume(ItemID.COINS, 200);
					receiveGhostItem(ItemID.SLAYER_FACEMASK);
				}
				assertTrue(client.client.getRealSkillLevel(Skill.SLAYER) >= 10);
				equipGhostItem(ItemID.SLAYER_FACEMASK);
				client.position = new WorldPoint(1448, 3887, 0);
				receiveGhostItem(ItemID.LOVAKENGJ_SULPHUR);
			}
			if (quantity(ItemID.ARCEUUS_ESSENCE_BLOCK_DARK) == 0)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 38);
				assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 38);
				client.position = new WorldPoint(1762, 3854, 0);
				receiveGhostItem(ItemID.CHISEL);
				receiveGhostItem(ItemID.ARCEUUS_ESSENCE_BLOCK);
				client.xp.merge(Skill.MINING, 12, Integer::sum);
				client.xp.merge(Skill.CRAFTING, 8, Integer::sum);
				client.position = new WorldPoint(1713, 3884, 0);
				consume(ItemID.ARCEUUS_ESSENCE_BLOCK, 1);
				receiveGhostItem(ItemID.ARCEUUS_ESSENCE_BLOCK_DARK);
			}
		}

		private void visitKingdomCheckpoint(Stop stop)
		{
			assertKingdomCheckpoint(stop);
			client.position = stop.destination;
		}

		private void assertKingdomCheckpoint(Stop stop)
		{
			updateBag();
			var houses = new HouseRoute(client.client, net.runelite.api.QuestState.FINISHED, snapshots());
			var plan = new KingdomRoute(client.client, houses).extend(houses.extend(List.of(), Set.of()), Set.of());
			assertTrue(plan.chains.stream().anyMatch(chain -> chain.get(0) == stop),
				() -> "Expected " + stop + " after AKD stage " + client.client.getVarbitValue(VarbitID.AKD));
			assertTrue(plan.requires.getOrDefault(stop, Set.of()).isEmpty(), () -> "Still waiting on " + plan.requires.get(stop));
		}

		void reopenTheElementalWorkshops(Path directory)
		{
			assertEquals(1, journal.getOrDefault(QuestHelperQuest.ELEMENTAL_WORKSHOP_I.getId(), 1));
			assertEquals(1, journal.getOrDefault(QuestHelperQuest.ELEMENTAL_WORKSHOP_II.getId(), 1));
			var crossing = KourendRoute.ferry(client.position, Stop.EW1_BOOK.destination);
			assertNotNull(crossing);
			assertEquals(0, crossing.coins);
			client.position = crossing.departure;
			client.position = crossing.arrival;
			int weapon = wearing(lighthouseSword()) ? lighthouseSword() : ItemID.RUNE_SWORD;
			assertTrue(wearing(weapon));
			int tool = inventory.containsKey(pickaxe) || bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE;
			var after = EarlyCapeReplayTest.replayElementalWorkshops(account, directory, replayState(Map.of()), tool, weapon);
			assertEquals(points + 2, after.questPoints);
			adoptReplayState(after);
		}

		void followTheKeldagrimRoute(Path directory) throws Exception
		{
			assertEquals(2, journal.get(QuestHelperQuest.THE_GIANT_DWARF.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.FISHING_CONTEST.getId()));
			int weapon = wearing(lighthouseSword()) ? lighthouseSword() : ItemID.RUNE_SWORD;
			assertTrue(wearing(weapon));
			int tool = inventory.containsKey(pickaxe) || bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE;
			// This mid-game account was already a member of the Green Gemstone company at the start.
			var before = replayState(Map.of(VarbitID.GIANTDWARF_CURRENT_COMPANY, 4));
			var after = EarlyCapeReplayTest.replayKeldagrim(account, directory, before, tool, weapon);
			assertEquals(points + 5, after.questPoints);
			// The observed tunnel restriction required the sword to be stowed in the backpack.
			client.worn = Arrays.stream(client.worn).filter(item -> item.getId() != weapon).toArray(Item[]::new);
			adoptReplayState(after);
		}

		private EarlyCapeReplayTest.ReplayState replayState(Map<Integer, Integer> initialVarbits)
		{
			var observedXp = new EnumMap<Skill, Integer>(Skill.class);
			for (Skill skill : Skill.values())
				if (skill != Skill.OVERALL) observedXp.put(skill, client.observedXp(skill));
			return new EarlyCapeReplayTest.ReplayState(points, client.position, Map.copyOf(journal), observedXp,
				Map.copyOf(inventory), Map.copyOf(bankStock), Map.of(), initialVarbits);
		}

		void finishTheLumbridgeDetour(Path directory)
		{
			assertFalse(wearing(lighthouseSword()) || wearing(ItemID.RUNE_SWORD));
			var after = EarlyCapeReplayTest.replayTheLumbridgeDetour(account, directory, replayState(Map.of()));
			assertEquals(points + 2, after.questPoints);
			adoptReplayState(after);
		}

		void finishTheMiscellaniaQuests(Path directory)
		{
			assertEquals(0, client.worn.length);
			var after = EarlyCapeReplayTest.replayTheMiscellaniaQuests(account, directory, replayState(Map.of()));
			assertEquals(points + 2, after.questPoints);
			adoptReplayState(after);
		}

		void finishTheLumbridgeSideQuests(Path directory)
		{
			openBankAt(DRAYNOR_BANK);
			depositWornEquipment();
			var after = EarlyCapeReplayTest.replayTheLumbridgeSideQuests(account, directory, replayState(Map.of()));
			assertEquals(points + 4, after.questPoints);
			adoptReplayState(after);
		}

		void finishTheVarrockAndCustodiaQuests(Path directory)
		{
			assertEquals(0, client.worn.length);
			var after = EarlyCapeReplayTest.replayTheVarrockAndCustodiaQuests(account, directory, replayState(Map.of()));
			assertEquals(points + 3, after.questPoints);
			adoptReplayState(after);
		}

		void finishTheLandsEndQuests(Path directory)
		{
			assertEquals(0, client.worn.length);
			var after = EarlyCapeReplayTest.replayTheLandsEndQuests(account, directory, replayState(Map.of()));
			assertEquals(points + 2, after.questPoints);
			adoptReplayState(after);
		}

		void finishSleepingGiants(Path directory)
		{
			assertEquals(0, client.worn.length);
			var after = EarlyCapeReplayTest.replaySleepingGiants(account, directory, replayState(Map.of()));
			assertEquals(points + 1, after.questPoints);
			adoptReplayState(after);
		}

		void finishEnlightenedJourney(Path directory)
		{
			assertEquals(0, client.worn.length);
			var after = EarlyCapeReplayTest.replayEnlightenedJourney(account, directory, replayState(Map.of()));
			assertEquals(points + 1, after.questPoints);
			adoptReplayState(after);
		}

		void finishGrimTales(Path directory)
		{
			assertEquals(0, client.worn.length);
			var after = EarlyCapeReplayTest.replayGrimTales(account, directory, replayState(Map.of()));
			assertEquals(points + 1, after.questPoints);
			adoptReplayState(after);
		}

		void finishTheRagBoneManPair(Path directory)
		{
			assertEquals(0, client.worn.length);
			var requirements = Map.of(
				VarbitID.PRIESTPERIL_SALVE_DIALOGUE, client.client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE),
				VarbitID.FENK_COFFIN, client.client.getVarbitValue(VarbitID.FENK_COFFIN),
				VarbitID.SWAMP_CAVES_ROPED_ENTRANCE, client.client.getVarbitValue(VarbitID.SWAMP_CAVES_ROPED_ENTRANCE));
			var after = EarlyCapeReplayTest.replayTheRagBoneManPair(account, directory, replayState(requirements));
			assertEquals(points + 4, after.questPoints);
			adoptReplayState(after);
		}

		void finishMonkeyMadnessTwo(Path directory)
		{
			assertEquals(0, client.worn.length);
			var travel = Map.of(VarbitID.MM_DAERO, client.client.getVarbitValue(VarbitID.MM_DAERO),
				VarbitID.MM_LUMDO, client.client.getVarbitValue(VarbitID.MM_LUMDO),
				VarbitID.HUNDRED_ILM_QUEST, client.client.getVarbitValue(VarbitID.HUNDRED_ILM_QUEST),
				VarbitID.ZEP_QUEST, client.client.getVarbitValue(VarbitID.ZEP_QUEST));
			var after = EarlyCapeReplayTest.replayMonkeyMadnessTwo(account, directory, replayState(travel));
			assertEquals(points + 4, after.questPoints);
			adoptReplayState(after);
		}

		void finishTheNeypotzliExpedition(Path directory)
		{
			assertFalse(wearing(lighthouseSword()) || wearing(ItemID.RUNE_SWORD));
			int sword = bankStock.containsKey(ItemID.RUNE_SWORD) ? ItemID.RUNE_SWORD : lighthouseSword();
			var after = EarlyCapeReplayTest.replayTheNeypotzliExpedition(account, directory, replayState(Map.of()), sword);
			assertEquals(points + 14, after.questPoints);
			adoptReplayState(after);
		}

		void buyTheQuestPointCapeAfterFinalDawn() throws Exception
		{
			assertEquals(2, journal.get(QuestHelperQuest.THE_FINAL_DAWN.getId()));
			assertEquals(new WorldPoint(1315, 9355, 2), client.position);
			var lift = CheckpointPlanner.travelLeg(client.position, DRAYNOR_BANK, observedTravel());
			assertNotNull(lift);
			assertEquals("Crypt of Tonali lift", lift.location);
			assertEquals(lift.location, observe().getCurrent().getLocation());
			client.position = lift.departure;
			client.position = lift.arrival;
			var flight = CheckpointPlanner.travelLeg(client.position, DRAYNOR_BANK, observedTravel());
			assertNotNull(flight);
			assertEquals("Sunrise Palace landing site", flight.location);
			assertEquals(0, flight.coins);
			client.position = flight.departure;
			client.position = flight.arrival;
			buyTheQuestPointCape(Set.of(ItemID.VMQ4_REWARD_LAMP));
		}

		private void buyTheQuestPointCape(Set<Integer> keepsakes) throws Exception
		{
			openBankAt(DRAYNOR_BANK);
			var keep = new java.util.HashSet<>(keepsakes);
			keep.add(ItemID.COINS);
			depositExcept(keep);
			int price = 99_000;
			int needed = price - Math.min(price, quantity(ItemID.COINS));
			int shortfall = Math.max(0, needed - bankStock.getOrDefault(ItemID.COINS, 0));
			var pack = observe().getPacking().getPack();
			if (shortfall > 0)
			{
				String advice = String.format(Locale.ROOT, "Make another %,d GP.", shortfall);
				assertEquals(advice, pack.coinShortfallAdvice(false));
				assertTrue(client.controller.bankAdvice().contains(advice));
				// A later bank observation records the player’s extra coins.
				bankStock.merge(ItemID.COINS, shortfall, Integer::sum);
				observeBank();
				pack = observe().getPacking().getPack();
			}
			assertEquals("", pack.coinShortfallAdvice(false));
			if (needed > 0) withdraw(pack, ItemID.COINS, needed);
			client.bankOpen = false;
			assertTrue(client.controller.bankAdvice().isEmpty());
			client.position = CapeCompletion.SELLER;
			var purchase = observe();
			assertEquals("Quest point cape", purchase.getCurrent().title());
			assertTrue(freeSlots() >= 2);
			assertTrue(quantity(ItemID.COINS) >= price);
			consume(ItemID.COINS, price);
			receiveGhostItem(ItemID.SKILLCAPE_QP);
			receiveGhostItem(ItemID.SKILLCAPE_QP_HOOD);
			assertEquals(TripPresentation.Phase.COMPLETE, observe().getPhase());
		}

		private void adoptReplayState(EarlyCapeReplayTest.ReplayState after)
		{
			points = after.questPoints;
			client.position = after.position;
			journal.putAll(after.journal);
			client.xp.putAll(after.xp);
			inventory.clear();
			inventory.putAll(after.inventory);
			bankStock.clear();
			bankStock.putAll(after.bank);
			after.varps.forEach((id, value) -> when(client.client.getVarpValue(id)).thenReturn(value));
			after.varbits.forEach((id, value) -> when(client.client.getVarbitValue(id)).thenReturn(value));
			client.bankOpen = false;
			updateBag();
		}

		void startAtTheFeastFinale()
		{
			// This near-Cape snapshot has a single future skill gate, so other projected quests cannot pre-empt the lamp.
			var finale = QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE;
			var kingsRansom = QuestHelperQuest.KINGS_RANSOM;
			points = 0;
			for (var entry : referenceQuests.values())
			{
				if (!entry.get("cape").getAsBoolean()) continue;
				var id = entry.get("rune_lite_id");
				if (id == null || id.isJsonNull() || id.getAsInt() == finale.getId() || id.getAsInt() == kingsRansom.getId()) continue;
				journal.put(id.getAsInt(), 2);
				points += entry.getAsJsonObject("facts").get("quest_points").getAsInt();
			}
			journal.put(kingsRansom.getId(), 1);
			journal.put(finale.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(4);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(60);
			when(client.client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(40);
			when(client.client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR)).thenReturn(110);
			when(client.client.getVarbitValue(VarbitID._100GUIDE_PROG)).thenReturn(5);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_DAVE_MAIN)).thenReturn(5);
			when(client.client.getVarbitValue(VarbitID._100_OGRE_PROG)).thenReturn(170);
			when(client.client.getVarbitValue(VarbitID.CHICKENQUEST)).thenReturn(20);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_ILM_QUEST)).thenReturn(50);
			points += 9; // The banquet opening and the eight rescues share the parent journal ID.
			assertEquals(CAPE_POINTS - 2, points);
			client.xp.put(Skill.MAGIC, Experience.getXpForLevel(75));
			// Leave an eligible, reachable Defence gate for the observed lamp to close.
			client.xp.put(Skill.DEFENCE, Experience.getXpForLevel(65) - 20_000);
			client.position = Stop.RFD_F_PORTAL.destination;
			bankStock.putAll(Map.of(ItemID.SHARK, 30, ItemID.ICE_GLOVES, 1, ItemID._4DOSESTATRESTORE, 1,
				ItemID.AIRRUNE, 152, ItemID.WATERRUNE, 48, ItemID.FIRERUNE, 96, ItemID.EARTHRUNE, 24,
				ItemID.CHAOSRUNE, 64));
		}

		void startFeastFinaleAfterTheRescues()
		{
			// The arena opens after Aris restarts time. Reconcile the completed rescues separately from the shared journal entry.
			assertEquals(3, client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR));
			var rescues = Map.of(VarbitID.HUNDRED_DWARF_QUEST, 60, VarbitID._100GOBLIN, 40,
				VarbitID._100_PIRATE_QUEST_VAR, 110, VarbitID._100GUIDE_PROG, 5, VarbitID.HUNDRED_DAVE_MAIN, 5,
				VarbitID._100_OGRE_PROG, 170, VarbitID.CHICKENQUEST, 20, VarbitID.HUNDRED_ILM_QUEST, 20);
			rescues.forEach((flag, complete) -> assertTrue(client.client.getVarbitValue(flag) >= complete, () -> "Rescue incomplete: " + flag));
			assertEquals(2, journal.get(HORROR_FROM_THE_DEEP.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.DESERT_TREASURE.getId()));
			client.position = Stop.RFD_F_PORTAL.destination;
			when(client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(4);
		}

		void defeatTheCulinaromancer() throws Exception
		{
			var finale = QuestHelperQuest.RECIPE_FOR_DISASTER_FINALE;
			assertTrue(points >= 175);
			assertMidCheckpoint(Stop.RFD_F_PORTAL);
			var castleBank = new WorldPoint(3209, 3220, 2);
			openBankAt(castleBank);
			depositExcept(Set.of());
			depositWornEquipment();
			if (activeSpellbook != 0) switchToStandardForTheFeast(castleBank);
			prepareFinaleBank(castleBank);
			int meleeWeapon = bankStock.containsKey(ItemID.RUNE_SWORD) ? ItemID.RUNE_SWORD : ItemID.IVANDIS_FLAIL;
			assertTrue(client.client.getRealSkillLevel(Skill.ATTACK) >= (meleeWeapon == ItemID.RUNE_SWORD ? 40 : 20));
			withdrawCombatStock(meleeWeapon, 1);
			withdrawFinaleFood(packFor(Stop.RFD_F_PORTAL), 8);
			equipGhostItem(meleeWeapon);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_F_PORTAL);
			client.position = Stop.RFD_F_AGRITH.destination;
			visitMidCheckpoint(Stop.RFD_F_AGRITH);
			eatFinaleFood(3);
			updateBag();
			int minions = VarbitID.HUNDRED_MINIONSKILLED_TALLY;
			when(client.client.getVarbitValue(minions)).thenReturn(1);

			// Leaving the arena after a defeat keeps the tally and changes the next portal pack.
			client.position = Stop.RFD_F_PORTAL.destination;
			openBankAt(castleBank);
			var flambeed = packFor(Stop.RFD_F_PORTAL);
			var gloves = bankStock.getOrDefault(ItemID.ICE_GLOVES, 0) > 0 ? ItemID.ICE_GLOVES : ItemID.SMITHING_UNIFORM_GLOVES_ICE;
			withdraw(flambeed, gloves, 1);
			withdrawFinaleFood(flambeed, 3);
			equipGhostItem(gloves);
			for (var runes : feastFinaleRunes().entrySet())
				withdrawCombatStock(runes.getKey(), runes.getValue());
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_F_PORTAL);
			client.position = Stop.RFD_F_FLAMBEED.destination;
			visitMidCheckpoint(Stop.RFD_F_FLAMBEED);
			assertTrue(wearing(gloves));
			assertTrue(magicLevel() >= 23 && activeSpellbook == 0);
			consume(ItemID.AIRRUNE, 32); // Sixteen Water Bolts.
			consume(ItemID.WATERRUNE, 32);
			consume(ItemID.CHAOSRUNE, 16);
			eatFinaleFood(3);
			updateBag();
			when(client.client.getVarbitValue(minions)).thenReturn(2);
			client.position = Stop.RFD_F_PORTAL.destination;
			openBankAt(castleBank);
			var karamel = packFor(Stop.RFD_F_PORTAL);
			var restore = karamel.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& ItemCollections.RESTORE_POTIONS.getItems().contains(entry.getItemId())).findFirst().orElseThrow();
			withdraw(karamel, restore.getItemId(), 1);
			withdrawFinaleFood(karamel, 3);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_F_PORTAL);
			client.position = Stop.RFD_F_KARAMEL.destination;
			visitMidCheckpoint(Stop.RFD_F_KARAMEL);
			consume(restore.getItemId(), 1);
			receiveGhostItem(remainingRestore(restore.getItemId()));
			consume(ItemID.AIRRUNE, 48); // Sixteen Fire Bolts after restoring drained Magic.
			consume(ItemID.FIRERUNE, 64);
			consume(ItemID.CHAOSRUNE, 16);
			eatFinaleFood(2);
			updateBag();
			when(client.client.getVarbitValue(minions)).thenReturn(3);
			visitMidCheckpoint(Stop.RFD_F_DESSOURT);
			assertTrue(wearing(meleeWeapon));
			eatFinaleFood(2);
			updateBag();
			when(client.client.getVarbitValue(minions)).thenReturn(4);
			client.position = Stop.RFD_F_PORTAL.destination;
			openBankAt(castleBank);
			withdrawFinaleFood(packFor(Stop.RFD_F_PORTAL), 6);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_F_PORTAL);
			client.position = Stop.RFD_F_MOTHER.destination;
			visitMidCheckpoint(Stop.RFD_F_MOTHER);
			assertTrue(magicLevel() >= 35);
			// Use eight elemental Bolts in each of the four matching colours.
			consume(ItemID.AIRRUNE, 72);
			consume(ItemID.WATERRUNE, 16);
			consume(ItemID.EARTHRUNE, 24);
			consume(ItemID.FIRERUNE, 32);
			consume(ItemID.CHAOSRUNE, 32);
			eatFinaleFood(4);
			updateBag();
			when(client.client.getVarbitValue(minions)).thenReturn(5);
			visitMidCheckpoint(Stop.RFD_F_FINISH);
			assertTrue(packFor(Stop.RFD_F_FINISH).leaveFree >= 1);
			assertTrue(freeSlots() >= 1);
			eatFinaleFood(2);
			assertFalse(observe().getLampRecommendations().stream().anyMatch(advice -> advice.getReward() == QuestLampPlan.Reward.FEAST));
			client.position = Stop.RFD_F_PORTAL.destination;
			claimReviewedRewards(finale, 1, Map.of());
			receiveGhostItem(ItemID.HUNDRED_REWARDLAMP);
		}

		private void switchToStandardForTheFeast(WorldPoint castleBank)
		{
			assertEquals(1, activeSpellbook);
			assertEquals(2, journal.get(DESERT_TREASURE.getId()));
			assertTrue(packFor(Stop.RFD_F_PORTAL).instructions.stream().anyMatch(line -> line.contains("standard spellbook")));
			int cost = bankStock.getOrDefault(ItemID.WATER_SKIN4, 0) == 0 ? 35 : 5;
			topUpQuestCash(castleBank, cost - bankStock.getOrDefault(ItemID.COINS, 0));
			withdrawCombatStock(ItemID.COINS, cost);
			if (cost == 5) withdrawCombatStock(ItemID.WATER_SKIN4, 1);
			client.bankOpen = false;
			client.position = SHANTAY_BANK;
			if (cost == 35)
			{
				consume(ItemID.COINS, 30);
				receiveGhostItem(ItemID.WATER_SKIN4);
			}
			consume(ItemID.COINS, 5);
			receiveGhostItem(ItemID.SHANTAY_PASS);
			consume(ItemID.SHANTAY_PASS, 1);
			client.position = DesertTravel.PASS_SOUTH;
			client.position = new WorldPoint(3233, 2890, 0); // South tunnel of the completed Ancient Pyramid.
			consume(ItemID.WATER_SKIN4, 1);
			receiveGhostItem(ItemID.WATER_SKIN3);
			client.position = Stop.DT1_FINISH.destination;
			activeSpellbook = 0;
			client.position = new WorldPoint(3222, 3218, 0); // Standard Lumbridge Home Teleport.
			openBankAt(castleBank);
			depositExcept(Set.of());
			assertFalse(packFor(Stop.RFD_F_PORTAL).instructions.stream().anyMatch(line -> line.contains("standard spellbook")));
		}

		private static List<Integer> finaleFood()
		{
			return List.of(ItemID.SHARK, ItemID.POTATO_CHEESE, ItemID.MONKFISH, ItemID.TBWT_COOKED_KARAMBWAN,
				ItemID.MANTARAY, ItemID.DARK_CRAB, ItemID.POTATO_TUNA_SWEETCORN);
		}

		private void withdrawFinaleFood(TripSupplies.Pack pack, int expected)
		{
			var withdrawals = pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW
				&& finaleFood().contains(entry.getItemId())).collect(Collectors.toList());
			assertEquals(expected, withdrawals.stream().mapToInt(TripSupplies.Entry::getQuantity).sum());
			for (var entry : withdrawals) withdraw(pack, entry.getItemId(), entry.getQuantity());
		}

		private void eatFinaleFood(int pieces)
		{
			for (int food : finaleFood())
			{
				int toEat = Math.min(pieces, quantity(food));
				if (toEat > 0) consume(food, toEat);
				pieces -= toEat;
			}
			assertEquals(0, pieces, "Insufficient food for the scripted encounter");
		}

		private static int remainingRestore(int potion)
		{
			switch (potion)
			{
				case ItemID._4DOSE2RESTORE: return ItemID._3DOSE2RESTORE;
				case ItemID._3DOSE2RESTORE: return ItemID._2DOSE2RESTORE;
				case ItemID._2DOSE2RESTORE: return ItemID._1DOSE2RESTORE;
				case ItemID._4DOSESTATRESTORE: return ItemID._3DOSESTATRESTORE;
				case ItemID._3DOSESTATRESTORE: return ItemID._2DOSESTATRESTORE;
				case ItemID._2DOSESTATRESTORE: return ItemID._1DOSESTATRESTORE;
				default: return ItemID.VIAL_EMPTY;
			}
		}

		private void prepareFinaleBank(WorldPoint castleBank)
		{
			var missingRunes = new LinkedHashMap<Integer, Integer>();
			feastFinaleRunes().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
				int missing = entry.getValue() - bankStock.getOrDefault(entry.getKey(), 0);
				if (missing > 0) missingRunes.put(entry.getKey(), missing);
			});
			int food = Math.max(0, 20 - finaleFood().stream().mapToInt(item -> bankStock.getOrDefault(item, 0)).sum());
			// The fixture uses stocked rune and food shops. These costs are scenario inputs, not live quotes.
			int cost = missingRunes.entrySet().stream().mapToInt(entry -> entry.getValue() * (entry.getKey() == ItemID.CHAOSRUNE ? 90 : 4)).sum()
				+ food * 9;
			if (cost > 0)
			{
				topUpQuestCash(castleBank, cost - bankStock.getOrDefault(ItemID.COINS, 0));
				withdrawCombatStock(ItemID.COINS, cost);
				client.bankOpen = false;
				if (!missingRunes.isEmpty())
				{
					assertEquals(2, journal.get(QuestHelperQuest.THE_HAND_IN_THE_SAND.getId()));
					assertTrue(magicLevel() >= 66);
					client.position = new WorldPoint(2596, 3087, 1); // The Yanille Wizards’ Guild rune shop.
					for (var entry : missingRunes.entrySet())
					{
						consume(ItemID.COINS, entry.getValue() * (entry.getKey() == ItemID.CHAOSRUNE ? 90 : 4));
						inventory.merge(entry.getKey(), entry.getValue(), Integer::sum);
						updateBag();
					}
				}
				if (food > 0)
				{
					assertTrue(midRegionalRoute().hasWarriorsGuildAccess());
					client.position = Stop.WGS_HARRALLAK.destination; // The Warriors’ Guild food shop.
					consume(ItemID.COINS, 9 * food);
					for (int count = 0; count < food; count++) receiveGhostItem(ItemID.POTATO_CHEESE);
				}
				openBankAt(castleBank);
				depositExcept(Set.of());
			}
			if (bankStock.getOrDefault(ItemID.ICE_GLOVES, 0) == 0 && bankStock.getOrDefault(ItemID.SMITHING_UNIFORM_GLOVES_ICE, 0) == 0)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 50);
				withdrawCombatStock(bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE, 1);
				withdrawCombatStock(ItemID.RUNE_SWORD, 1);
				int foodForQueen = finaleFood().stream().filter(item -> bankStock.getOrDefault(item, 0) > 0).findFirst().orElseThrow();
				withdrawCombatStock(foodForQueen, Math.min(3, bankStock.get(foodForQueen)));
				client.bankOpen = false;
				client.position = new WorldPoint(2865, 9948, 0); // One observed Ice Queen kill.
				receiveGhostItem(ItemID.ICE_GLOVES);
				openBankAt(castleBank);
				depositExcept(Set.of());
			}
			if (ItemCollections.RESTORE_POTIONS.getItems().stream().noneMatch(item -> bankStock.getOrDefault(item, 0) > 0))
			{
				prepareFinaleRestore(castleBank);
			}
		}

		private void prepareFinaleRestore(WorldPoint castleBank)
		{
			assertTrue(client.client.getBoostedSkillLevel(Skill.HERBLORE) >= 22);
			if (bankStock.getOrDefault(ItemID.HARRALANDERVIAL, 0) > 0) withdrawCombatStock(ItemID.HARRALANDERVIAL, 1);
			if (bankStock.getOrDefault(ItemID.RED_SPIDERS_EGGS, 0) > 0) withdrawCombatStock(ItemID.RED_SPIDERS_EGGS, 1);
			if (quantity(ItemID.HARRALANDERVIAL) == 0)
			{
				if (bankStock.getOrDefault(ItemID.HARRALANDER, 0) > 0) withdrawCombatStock(ItemID.HARRALANDER, 1);
				if (bankStock.getOrDefault(ItemID.VIAL_WATER, 0) > 0) withdrawCombatStock(ItemID.VIAL_WATER, 1);
				if (quantity(ItemID.VIAL_WATER) == 0)
				{
					withdrawCombatStock(ItemID.COINS, 2);
					client.bankOpen = false;
					client.position = new WorldPoint(2613, 3292, 0); // Aemad’s general store.
					consume(ItemID.COINS, 2);
					receiveGhostItem(ItemID.VIAL_WATER);
				}
				if (quantity(ItemID.HARRALANDER) == 0)
				{
					client.bankOpen = false;
					client.position = new WorldPoint(3116, 9939, 0); // A harralander drop from an Edgeville Dungeon chaos druid.
					receiveGhostItem(ItemID.UNIDENTIFIED_HARRALANDER);
					consume(ItemID.UNIDENTIFIED_HARRALANDER, 1);
					receiveGhostItem(ItemID.HARRALANDER);
				}
				consume(ItemID.VIAL_WATER, 1);
				consume(ItemID.HARRALANDER, 1);
				receiveGhostItem(ItemID.HARRALANDERVIAL);
			}
			if (quantity(ItemID.RED_SPIDERS_EGGS) == 0)
			{
				client.bankOpen = false;
				client.position = new WorldPoint(3111, 9946, 0); // Edgeville Dungeon spider eggs.
				receiveGhostItem(ItemID.RED_SPIDERS_EGGS);
			}
			consume(ItemID.HARRALANDERVIAL, 1);
			consume(ItemID.RED_SPIDERS_EGGS, 1);
			receiveGhostItem(ItemID._3DOSESTATRESTORE);
			client.xp.merge(Skill.HERBLORE, 62, Integer::sum);
			openBankAt(castleBank);
			depositExcept(Set.of());
		}

		void useFeastLampToOpenKingsRansom() throws Exception
		{
			var trip = observe();
			var lamp = trip.getLampRecommendations().stream().filter(advice -> advice.getReward() == QuestLampPlan.Reward.FEAST)
				.findFirst().orElseThrow(() -> new AssertionError("Expected a feast lamp recommendation with King's Ransom still outstanding: " + trip.getRoute()));
			var skill = lamp.getTarget().getSkill();
			assertEquals(Skill.DEFENCE, skill);
			assertEquals(Stop.KR_START, lamp.getTarget().getCheckpoint());
			assertEquals(0, lamp.getRemainingXp());
			assertTrue(client.client.getRealSkillLevel(skill) >= 50);
			int before = client.observedXp(skill);
			consume(ItemID.HUNDRED_REWARDLAMP, 1);
			client.xp.put(skill, before + 20_000);
			updateBag();
			assertEquals(before + 20_000, client.observedXp(skill));
			assertMidCheckpoint(Stop.KR_START);
			assertFalse(observe().getLampRecommendations().stream().anyMatch(advice -> advice.getReward() == QuestLampPlan.Reward.FEAST));
		}

		void restoreTheGolem()
		{
			var quest = QuestHelperQuest.THE_GOLEM;
			assertReviewedQuestStart(quest);
			prepareGolemMaterials();
			var ruins = Stop.GLM_ENTER.destination;
			var temple = new WorldPoint(2722, 4887, 0);
			walkFromShantayToUzer(ItemID.WATER_SKIN4, ItemID.WATER_SKIN3);
			visitMidCheckpoint(Stop.GLM_START);
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(VarbitID.GOLEM_A)).thenReturn(1);
			for (int repaired = 1; repaired <= 4; repaired++)
			{
				visitMidCheckpoint(Stop.GLM_REPAIR);
				assertEquals(5 - repaired, quantity(ItemID.SOFTCLAY));
				consume(ItemID.SOFTCLAY, 1);
				updateBag();
				when(client.client.getVarbitValue(VarbitID.GOLEM_CLAY)).thenReturn(repaired);
			}
			when(client.client.getVarbitValue(VarbitID.GOLEM_A)).thenReturn(2);
			visitMidCheckpoint(Stop.GLM_LETTER);
			receiveGhostItem(ItemID.GOLEM_LETTER);
			visitMidCheckpoint(Stop.GLM_READ_LETTER);
			when(client.client.getVarbitValue(VarbitID.GOLEM_B)).thenReturn(1);
			visitMidCheckpoint(Stop.GLM_ENTER);
			client.position = temple;
			when(client.client.getVarbitValue(VarbitID.GOLEM_SEEN_UNDERGROUND)).thenReturn(1);
			visitMidCheckpoint(Stop.GLM_IMPLEMENT);
			receiveGhostItem(ItemID.GOLEM_GOLEMKEY);
			client.position = ruins;
			client.position = SHANTAY_BANK;
			visitMidCheckpoint(Stop.GLM_ELISSA);
			when(client.client.getVarbitValue(VarbitID.GOLEM_B)).thenReturn(2);
			visitMidCheckpoint(Stop.GLM_NOTES);
			receiveGhostItem(ItemID.GOLEM_NOTES);
			visitMidCheckpoint(Stop.GLM_READ_NOTES);
			when(client.client.getVarbitValue(VarbitID.GOLEM_B)).thenReturn(3);
			visitMidCheckpoint(Stop.GLM_CURATOR);
			when(client.client.getVarbitValue(VarbitID.GOLEM_B)).thenReturn(4);
			when(client.client.getVarbitValue(VarbitID.GOLEM_A)).thenReturn(3);
			visitMidCheckpoint(Stop.GLM_KEY);
			receiveGhostItem(ItemID.GOLEM_STATUETTEKEY);
			visitMidCheckpoint(Stop.GLM_CABINET);
			consume(ItemID.GOLEM_STATUETTEKEY, 1);
			receiveGhostItem(ItemID.GOLEM_STATUETTE);
			when(client.client.getVarbitValue(VarbitID.GOLEM_RETRIEVED_STATUETTE)).thenReturn(1);
			walkFromShantayToUzer(ItemID.WATER_SKIN3, ItemID.WATER_SKIN2);
			client.position = Stop.GLM_FEATHER.destination;
			receiveGhostItem(ItemID.GOLEM_PHOENIXFEATHER);
			client.position = ruins;
			client.position = temple;
			visitMidCheckpoint(Stop.GLM_INSTALL);
			consume(ItemID.GOLEM_STATUETTE, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.GOLEM_A)).thenReturn(4);
			when(client.client.getVarbitValue(VarbitID.GOLEM_STATUETTESTATUSC)).thenReturn(1);
			visitMidCheckpoint(Stop.GLM_EAST_S);
			when(client.client.getVarbitValue(VarbitID.GOLEM_STATUETTESTATUSD)).thenReturn(2);
			visitMidCheckpoint(Stop.GLM_EAST_N);
			when(client.client.getVarbitValue(VarbitID.GOLEM_STATUETTESTATUSC)).thenReturn(0);
			visitMidCheckpoint(Stop.GLM_WEST_S);
			when(client.client.getVarbitValue(VarbitID.GOLEM_STATUETTESTATUSB)).thenReturn(1);
			visitMidCheckpoint(Stop.GLM_WEST_N);
			when(client.client.getVarbitValue(VarbitID.GOLEM_STATUETTESTATUSA)).thenReturn(1);
			when(client.client.getVarbitValue(VarbitID.GOLEM_A)).thenReturn(5);
			visitMidCheckpoint(Stop.GLM_THRONE);
			when(client.client.getVarbitValue(VarbitID.GOLEM_A)).thenReturn(6);
			client.position = temple;
			client.position = ruins;
			visitMidCheckpoint(Stop.GLM_REPORT);
			when(client.client.getVarbitValue(VarbitID.GOLEM_A)).thenReturn(7);
			visitMidCheckpoint(Stop.GLM_MUSHROOM);
			receiveGhostItem(ItemID.GOLEM_MUSHROOM);
			visitMidCheckpoint(Stop.GLM_INK);
			assertEquals(1, quantity(ItemID.PESTLE_AND_MORTAR));
			consume(ItemID.GOLEM_MUSHROOM, 1);
			consume(ItemID.VIAL_EMPTY, 1);
			receiveGhostItem(ItemID.GOLEM_INK);
			visitMidCheckpoint(Stop.GLM_QUILL);
			consume(ItemID.GOLEM_INK, 1);
			consume(ItemID.GOLEM_PHOENIXFEATHER, 1);
			receiveGhostItem(ItemID.GOLEM_PEN);
			visitMidCheckpoint(Stop.GLM_PROGRAM);
			consume(ItemID.PAPYRUS, 1);
			receiveGhostItem(ItemID.GOLEM_PROGRAM);
			visitMidCheckpoint(Stop.GLM_HEAD);
			assertEquals(1, quantity(ItemID.GOLEM_GOLEMKEY));
			when(client.client.getVarbitValue(VarbitID.GOLEM_HEAD_OPEN)).thenReturn(1);
			visitMidCheckpoint(Stop.GLM_FINISH);
			consume(ItemID.GOLEM_PROGRAM, 1);
			updateBag();
			claimReviewedRewards(quest, 1, Map.of(Skill.CRAFTING, 1_000, Skill.THIEVING, 1_000));
		}

		private void prepareGolemMaterials()
		{
			var varrockBank = new WorldPoint(3185, 3436, 0);
			openBankAt(varrockBank);
			depositExcept(Set.of());
			topUpQuestCash(varrockBank, 60 - bankStock.getOrDefault(ItemID.COINS, 0));
			int clay = Math.min(4, bankStock.getOrDefault(ItemID.SOFTCLAY, 0));
			if (clay > 0) withdraw(packFor(Stop.GLM_START), ItemID.SOFTCLAY, clay);
			int tool = bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE;
			if (clay < 4) withdrawCombatStock(tool, 1);
			withdrawCombatStock(ItemID.COINS, 60);
			client.bankOpen = false;
			client.position = new WorldPoint(2899, 3429, 0); // Jatix’s Herblore Shop.
			consume(ItemID.COINS, 6);
			receiveGhostItem(ItemID.PESTLE_AND_MORTAR);
			receiveGhostItem(ItemID.VIAL_EMPTY);
			client.position = new WorldPoint(2970, 3239, 0); // Rimmington clay mine.
			for (int i = clay; i < 4; i++) receiveGhostItem(ItemID.CLAY);
			client.position = new WorldPoint(3301, 3211, 0); // Ali Morrisane.
			consume(ItemID.COINS, 10);
			receiveGhostItem(ItemID.PAPYRUS);
			client.position = SHANTAY_BANK;
			consume(ItemID.COINS, 30);
			receiveGhostItem(ItemID.WATER_SKIN4);
			for (int i = clay; i < 4; i++)
			{
				consume(ItemID.COINS, 1);
				receiveGhostItem(ItemID.JUG_WATER);
				consume(ItemID.JUG_WATER, 1);
				consume(ItemID.CLAY, 1);
				receiveGhostItem(ItemID.JUG_EMPTY);
				receiveGhostItem(ItemID.SOFTCLAY);
			}
		}

		void finishShadowOfTheStorm() throws Exception
		{
			var quest = QuestHelperQuest.SHADOW_OF_THE_STORM;
			int phase = VarbitID.AGRITH_QUEST;
			var ruins = Stop.GLM_ENTER.destination;
			var temple = new WorldPoint(2722, 4887, 0);
			int food = prepareShadowMaterials();
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.STORM_START);
			if (!wearing(ItemID.SILVERLIGHT))
			{
				// Father Reen can replace Silverlight during the opening conversation.
				receiveGhostItem(ItemID.SILVERLIGHT);
				equipGhostItem(ItemID.SILVERLIGHT);
			}
			journal.put(quest.getId(), 0);
			when(client.client.getVarbitValue(phase)).thenReturn(10);
			walkFromShantayToUzer(ItemID.WATER_SKIN4, ItemID.WATER_SKIN3);
			visitMidCheckpoint(Stop.STORM_BADDEN);
			when(client.client.getVarbitValue(phase)).thenReturn(20);
			visitMidCheckpoint(Stop.STORM_MUSHROOM);
			receiveGhostItem(ItemID.GOLEM_MUSHROOM);
			visitMidCheckpoint(Stop.STORM_DYE);
			consume(ItemID.GOLEM_MUSHROOM, 1);
			client.worn = Arrays.stream(client.worn).filter(item -> item.getId() != ItemID.SILVERLIGHT).toArray(Item[]::new);
			receiveGhostItem(ItemID.AGRITH_SILVERLIGHT_DYED);
			equipGhostItem(ItemID.AGRITH_SILVERLIGHT_DYED);
			client.position = temple;
			visitMidCheckpoint(Stop.STORM_DAVE);
			assertTrue(wearing(ItemID.BLACKWIZHAT) && wearing(ItemID.PRIEST_GOWN) && wearing(ItemID.PRIEST_ROBE));
			when(client.client.getVarbitValue(phase)).thenReturn(30);
			visitMidCheckpoint(Stop.STORM_DENATH);
			when(client.client.getVarbitValue(phase)).thenReturn(40);
			visitMidCheckpoint(Stop.STORM_MOULD);
			receiveGhostItem(ItemID.AGRITH_SIGIL_MOULD);
			visitMidCheckpoint(Stop.STORM_MATTHEW);
			when(client.client.getVarbitValue(phase)).thenReturn(50);
			client.position = ruins;
			client.position = new WorldPoint(3380, 3054, 0); // Public bridge across the Elid.
			visitMidCheckpoint(Stop.STORM_SIGIL);
			assertTrue(client.client.getBoostedSkillLevel(Skill.CRAFTING) >= 30);
			consume(ItemID.SILVER_BAR, 1);
			receiveGhostItem(ItemID.AGRITH_SIGIL);
			client.xp.merge(Skill.CRAFTING, 50, Integer::sum);
			walkFromShantayToUzer(ItemID.WATER_SKIN3, ItemID.WATER_SKIN2);
			visitMidCheckpoint(Stop.STORM_GOLEM);
			when(client.client.getVarbitValue(phase)).thenReturn(60);
			visitMidCheckpoint(Stop.STORM_BOOK);
			client.position = new WorldPoint(3498, 3104, 0);
			receiveGhostItem(ItemID.AGRITH_BOOK);
			client.position = temple;
			visitMidCheckpoint(Stop.STORM_SHOW_BOOK);
			when(client.client.getVarbitValue(phase)).thenReturn(70);
			visitMidCheckpoint(Stop.STORM_FIRST_RITUAL);
			assertEquals(1, quantity(ItemID.AGRITH_SIGIL));
			when(client.client.getVarbitValue(phase)).thenReturn(90);
			visitMidCheckpoint(Stop.STORM_GATHER_SIGILS);
			assertTrue(packFor(Stop.STORM_GATHER_SIGILS).leaveFree >= 1);
			receiveGhostItem(ItemID.AGRITH_SIGIL);
			visitMidCheckpoint(Stop.STORM_DAVE_BACK);
			receiveGhostItem(ItemID.AGRITH_SIGIL);
			when(client.client.getVarbitValue(VarbitID.AGRITH_CONVINCED_DAVE)).thenReturn(2);
			visitMidCheckpoint(Stop.STORM_BADDEN_BACK);
			consume(ItemID.AGRITH_SIGIL, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.AGRITH_BADDEN_UZER)).thenReturn(2);
			visitMidCheckpoint(Stop.STORM_REEN_BACK);
			consume(ItemID.AGRITH_SIGIL, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.AGRITH_REEN_UZER)).thenReturn(2);
			visitMidCheckpoint(Stop.STORM_GOLEM_BACK);
			when(client.client.getVarbitValue(VarbitID.AGRITH_CONVINCED_GOLEM)).thenReturn(1);
			visitMidCheckpoint(Stop.STORM_REPROGRAM);
			assertEquals(1, quantity(ItemID.GOLEM_GOLEMKEY));
			when(client.client.getVarbitValue(VarbitID.AGRITH_CONVINCED_GOLEM)).thenReturn(2);
			visitMidCheckpoint(Stop.STORM_INVITE_GOLEM);
			when(client.client.getVarbitValue(VarbitID.AGRITH_CONVINCED_GOLEM)).thenReturn(3);
			visitMidCheckpoint(Stop.STORM_READY);
			when(client.client.getVarbitValue(phase)).thenReturn(110);
			visitMidCheckpoint(Stop.STORM_SUMMON);
			assertEquals(1, quantity(ItemID.AGRITH_SIGIL));
			when(client.client.getVarbitValue(phase)).thenReturn(120);
			visitMidCheckpoint(Stop.STORM_BOSS);
			consume(food, 3);
			assertTrue(wearing(ItemID.AGRITH_SILVERLIGHT_DYED));
			when(client.client.getVarbitValue(phase)).thenReturn(124);
			visitMidCheckpoint(Stop.STORM_FINISH);
			client.worn = Arrays.stream(client.worn).filter(item -> item.getId() != ItemID.AGRITH_SILVERLIGHT_DYED).toArray(Item[]::new);
			receiveGhostItem(ItemID.DARKLIGHT);
			var skill = observe().getLampRecommendations().stream()
				.filter(advice -> advice.getReward() == QuestLampPlan.Reward.STORM)
				.map(advice -> advice.getTarget().getSkill()).findFirst().orElse(Skill.RANGED);
			assertTrue(QuestLampPlan.Reward.STORM.allowedSkills.contains(skill));
			int previousXp = client.observedXp(skill);
			claimReviewedRewards(quest, 1, Map.of());
			client.xp.put(skill, previousXp + 10_000);
			assertFalse(observe().getLampRecommendations().stream()
				.anyMatch(advice -> advice.getReward() == QuestLampPlan.Reward.STORM));
		}

		private int prepareShadowMaterials()
		{
			var varrockBank = new WorldPoint(3185, 3436, 0);
			openBankAt(varrockBank);
			depositExcept(Set.of(ItemID.GOLEM_GOLEMKEY));
			depositWornEquipment();
			topUpQuestCash(varrockBank, 52 - bankStock.getOrDefault(ItemID.COINS, 0));
			withdrawCombatStock(ItemID.COINS, 52);
			if (bankStock.getOrDefault(ItemID.SILVERLIGHT, 0) > 0)
			{
				withdraw(packFor(Stop.STORM_START), ItemID.SILVERLIGHT, 1);
				equipGhostItem(ItemID.SILVERLIGHT);
			}
			boolean mineSilver = bankStock.getOrDefault(ItemID.SILVER_BAR, 0) == 0;
			if (mineSilver) withdrawCombatStock(bankStock.containsKey(pickaxe) ? pickaxe : ItemID.BRONZE_PICKAXE, 1);
			else withdraw(packFor(Stop.STORM_SIGIL), ItemID.SILVER_BAR, 1);
			int food;
			if (bankStock.getOrDefault(ItemID.LOBSTER, 0) >= 6)
			{
				food = ItemID.LOBSTER;
				withdrawCombatStock(food, 6);
			}
			else food = prepareCombatFood(6);
			client.bankOpen = false;
			client.position = new WorldPoint(3205, 3419, 0); // Thessalia’s clothing shop.
			consume(ItemID.COINS, 10);
			for (int item : List.of(ItemID.PRIEST_GOWN, ItemID.PRIEST_ROBE))
			{
				receiveGhostItem(item);
				equipGhostItem(item);
			}
			client.position = new WorldPoint(3013, 3259, 0); // Betty’s Magic Emporium.
			consume(ItemID.COINS, 2);
			receiveGhostItem(ItemID.BLACKWIZHAT);
			equipGhostItem(ItemID.BLACKWIZHAT);
			if (mineSilver)
			{
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 20);
				client.position = new WorldPoint(3299, 3297, 0); // Al Kharid mine.
				receiveGhostItem(ItemID.SILVER_ORE);
				assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 20);
				client.position = Stop.STORM_SIGIL.destination;
				consume(ItemID.SILVER_ORE, 1);
				receiveGhostItem(ItemID.SILVER_BAR);
			}
			client.position = SHANTAY_BANK;
			consume(ItemID.COINS, 30);
			receiveGhostItem(ItemID.WATER_SKIN4);
			return food;
		}

		void freeEvilDave()
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_EVIL_DAVE;
			int phase = VarbitID.HUNDRED_DAVE_MAIN;
			assertReviewedQuestStart(quest);
			visitMidCheckpoint(Stop.RFD_E_INSPECT);
			when(client.client.getVarbitValue(phase)).thenReturn(1);
			visitMidCheckpoint(Stop.RFD_E_DAVE);
			when(client.client.getVarbitValue(phase)).thenReturn(2);
			visitMidCheckpoint(Stop.RFD_E_DORIS);
			when(client.client.getVarbitValue(phase)).thenReturn(3);

			var bankSite = new WorldPoint(3094, 3492, 0);
			openBankAt(bankSite);
			depositExcept(Set.of());
			depositWornEquipment();
			var huntingItems = com.questhelper.collections.ItemCollections.HUNTING_CATS.getItems();
			int cat = huntingItems.stream().filter(item -> bankStock.getOrDefault(item, 0) > 0).findFirst().orElse(0);
			int stored = Math.min(9, bankStock.getOrDefault(ItemID.STEW, 0));
			int toBuy = 9 - stored;
			int cash = (cat == 0 ? 105 : 0) + toBuy * 20;
			topUpQuestCash(bankSite, cash - bankStock.getOrDefault(ItemID.COINS, 0));
			if (cat == 0)
			{
				assertTrue(packFor(Stop.RFD_E_SPICES).entries.stream().anyMatch(entry ->
					entry.getItemId() == ItemID.KITTENOBJECT && entry.getAction() == TripSupplies.Action.OBTAIN));
				withdrawCombatStock(ItemID.COINS, 100);
				client.bankOpen = false;
				client.position = new WorldPoint(3148, 3413, 0); // The replay chooses to buy a kitten from Gertrude.
				consume(ItemID.COINS, 100);
				cat = ItemID.KITTENOBJECT;
				receiveGhostItem(cat);
				openBankAt(bankSite);
			}
			else withdraw(packFor(Stop.RFD_E_SPICES), cat, 1);

			if (stored > 0) withdraw(packFor(Stop.RFD_E_SPICES), ItemID.STEW, stored);
			if (toBuy > 0)
			{
				var groceries = packFor(Stop.RFD_E_SPICES);
				assertTrue(groceries.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.STEW
					&& entry.getAction() == (account.isIronman() ? TripSupplies.Action.OBTAIN : TripSupplies.Action.BUY)
					&& entry.getQuantity() == toBuy));
				withdraw(groceries, ItemID.COINS, toBuy * 20);
				client.bankOpen = false;
				client.position = Stop.BC_FORESTERS.destination;
				consume(ItemID.COINS, toBuy * 20);
				for (int count = 0; count < toBuy; count++) receiveGhostItem(ItemID.STEW);
				openBankAt(bankSite);
			}
			if (cat == ItemID.KITTENOBJECT)
			{
				if (bankStock.getOrDefault(ItemID.RAW_SHRIMP, 0) > 0) withdrawCombatStock(ItemID.RAW_SHRIMP, 1);
				else
				{
					assertEquals(2, journal.get(QuestHelperQuest.CLIENT_OF_KOUREND.getId()));
					withdrawCombatStock(ItemID.COINS, 5);
					client.bankOpen = false;
					client.position = new WorldPoint(3054, 3245, 0); // Veos’s free crossing from Port Sarim.
					client.position = new WorldPoint(1854, 3658, 0); // Frankie’s fishing shop.
					consume(ItemID.COINS, 5);
					receiveGhostItem(ItemID.RAW_SHRIMP);
					client.position = new WorldPoint(3054, 3245, 0);
				}
			}

			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_E_SPICES);
			consume(cat, 1);
			var follower = mock(NPC.class);
			boolean kitten = cat == ItemID.KITTENOBJECT;
			when(follower.getId()).thenReturn(kitten ? NpcID.KITTENPET1 : NpcID.GROWNCAT);
			when(client.client.getFollower()).thenReturn(follower);
			int catches = 0;
			for (var jars : FeastRescueProgress.DAVE_SPICES)
			{
				receiveGhostItem(jars.get(3));
				receiveGhostItem(jars.get(1));
				catches += 2;
				if (kitten && catches == 4) consume(ItemID.RAW_SHRIMP, 1);
				if (catches >= 7) when(follower.getId()).thenReturn(kitten ? NpcID.KITTENPET_HELL : NpcID.GROWNCAT_HELL);
			}
			visitMidCheckpoint(Stop.RFD_E_TEST);
			// The scenario holds Dave’s preferences. QuestWeaver sees only the jars and the approval phase.
			var recipe = account.isIronman() ? List.of(3, 3, 3, 3) : List.of(1, 2, 3, 1);
			for (int colour = 0; colour < recipe.size(); colour++)
			{
				for (int offered = 1; offered <= Math.min(2, recipe.get(colour)); offered++)
				{
					consume(ItemID.STEW, 1);
					useDaveSpice(FeastRescueProgress.DAVE_SPICES.get(colour), offered);
				}
			}
			consume(ItemID.STEW, 1);
			for (int colour = 0; colour < recipe.size(); colour++)
				useDaveSpice(FeastRescueProgress.DAVE_SPICES.get(colour), recipe.get(colour));
			receiveGhostItem(ItemID.HUNDRED_DAVE_STEW);
			visitMidCheckpoint(Stop.RFD_E_APPROVE);
			if (account.isIronman()) assertEquals(0, quantity(ItemID.STEW));
			when(client.client.getVarbitValue(phase)).thenReturn(4);
			visitMidCheckpoint(Stop.RFD_E_FINISH);
			consume(ItemID.HUNDRED_DAVE_STEW, 1);
			when(client.client.getVarbitValue(phase)).thenReturn(5);
			when(client.client.getFollower()).thenReturn(null);
			receiveGhostItem(kitten ? ItemID.KITTENOBJECT_HELL : ItemID.GROWNCATOBJECT_HELL);
			recordReviewedRewards(quest, 1, Map.of(Skill.COOKING, 7_000));
		}

		private void useDaveSpice(List<Integer> jars, int remaining)
		{
			while (remaining > 0)
			{
				int doses = 1;
				while (doses <= jars.size() && quantity(jars.get(doses - 1)) == 0) doses++;
				assertTrue(doses <= jars.size(), () -> "Missing spice doses for jars " + jars);
				consume(jars.get(doses - 1), 1);
				int used = Math.min(remaining, doses);
				remaining -= used;
				if (doses > used) receiveGhostItem(jars.get(doses - used - 1));
			}
			updateBag();
		}

		private void topUpQuestCash(WorldPoint returnBank, int shortfall)
		{
			if (shortfall <= 0) return;
			assertTrue(client.bankOpen);
			assertTrue(quantity(ItemID.COINS) > 0 || freeSlots() > 0);
			client.bankOpen = false;
			// The two profiles can claim these rewards. This is the fixture's choice of funds.
			client.position = new WorldPoint(3081, 3420, 0); // Barbarian Village entrance.
			client.position = new WorldPoint(1863, 5238, 0); // First-floor portal.
			client.position = new WorldPoint(1907, 5222, 0); // Gift of Peace.
			int proceeds = 0;
			if (client.client.getVarbitValue(VarbitID.SOS_EMOTE_FLAP) == 0)
			{
				proceeds = 2_000;
				when(client.client.getVarbitValue(VarbitID.SOS_EMOTE_FLAP)).thenReturn(1);
			}
			if (shortfall > proceeds)
			{
				client.position = new WorldPoint(1902, 5222, 0); // Ladder to Catacomb of Famine.
				client.position = new WorldPoint(2021, 5216, 0); // Grain of Plenty.
				if (client.client.getVarbitValue(VarbitID.SOS_EMOTE_DOH) == 0)
				{
					proceeds += 3_000;
					when(client.client.getVarbitValue(VarbitID.SOS_EMOTE_DOH)).thenReturn(1);
				}
			}
			if (shortfall > proceeds)
			{
				assertEquals(0, client.client.getVarbitValue(VarbitID.SOS_EMOTE_IDEA));
				client.position = new WorldPoint(2026, 5218, 0); // Ladder to Pit of Pestilence.
				client.position = new WorldPoint(2144, 5280, 0); // Box of Health.
				proceeds += 5_000;
				when(client.client.getVarbitValue(VarbitID.SOS_EMOTE_IDEA)).thenReturn(1);
			}
			assertTrue(proceeds >= shortfall);
			inventory.merge(ItemID.COINS, proceeds, Integer::sum);
			updateBag();
			openBankAt(returnBank);
			consume(ItemID.COINS, proceeds);
			bankStock.merge(ItemID.COINS, proceeds, Integer::sum);
			updateBag();
			observeBank();
		}

		void freeAwowogei()
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_MONKEY_AMBASSADOR;
			int stage = VarbitID.HUNDRED_ILM_QUEST;
			assertReviewedQuestStart(quest, false);
			int normal = ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_MONKEY;
			int gorilla = ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_GORILLA;
			int ninja = ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_NINJA_MONKEY;
			int zombie = ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_ZOMBIE_MONKEY;
			int snake = ItemID.HUNDRED_ILM_SNAKE_CORPSE;
			int sliced = ItemID.HUNDRED_ILM_SLICED_RED_BANANA;
			int paste = ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUT_PASTE;
			int raw = ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE;
			var castleBank = new WorldPoint(3209, 3220, 2);
			openBankAt(castleBank);
			depositExcept(Set.of());
			depositWornEquipment();
			boolean replaceAmulet = bankStock.getOrDefault(ItemID.MM_AMULET_OF_MONKEY_SPEAK, 0) == 0;
			if (replaceAmulet) prepareAwowogeiAmuletSupplies(castleBank);
			prepareAwowogeiMealTools(castleBank);
			var missingCoins = packFor(Stop.RFD_M_ATOLL).entries.stream()
				.filter(entry -> entry.getItemId() == ItemID.COINS && entry.getAction() == TripSupplies.Action.OBTAIN)
				.findFirst();
			if (missingCoins.isPresent())
			{
				topUpQuestCash(castleBank, missingCoins.get().getQuantity());
				assertTrue(packFor(Stop.RFD_M_ATOLL).entries.stream().noneMatch(entry ->
					entry.getItemId() == ItemID.COINS && entry.getAction() == TripSupplies.Action.OBTAIN));
			}
			var atoll = packFor(Stop.RFD_M_ATOLL);
			if (replaceAmulet)
			{
				withdraw(atoll, ItemID.GOLD_BAR, 1);
				withdraw(atoll, ItemID.BALL_OF_WOOL, 1);
			}
			else withdraw(atoll, ItemID.MM_AMULET_OF_MONKEY_SPEAK, 1);
			boolean firstDisguise = List.of(normal, gorilla, ninja, zombie).stream().noneMatch(item -> bankStock.getOrDefault(item, 0) > 0);
			if (bankStock.getOrDefault(normal, 0) > 0) withdraw(atoll, normal, 1);
			for (int item : List.of(ItemID.ROPE, ItemID.KNIFE, ItemID.PESTLE_AND_MORTAR))
				withdraw(atoll, item, 1);
			withdrawCombatStock(ItemID.RUNE_SWORD, 1);
			if (bankStock.getOrDefault(ItemID.BANANA, 0) > 0) withdrawCombatStock(ItemID.BANANA, 1);
			var bonesFor = Map.of(gorilla, ItemID.MM_NORMAL_GORILLA_MONKEY_BONES, ninja, ItemID.MM_SMALL_NINJA_MONKEY_BONES,
				zombie, ItemID.MM_SMALL_ZOMBIE_MONKEY_BONES);
			var missingForms = new ArrayList<Integer>();
			for (int form : List.of(gorilla, ninja, zombie))
			{
				if (bankStock.getOrDefault(form, 0) > 0) withdraw(atoll, form, 1);
				else if (!firstDisguise || form != zombie) missingForms.add(form);
			}
			withdraw(atoll, ItemID.COINS, missingForms.size() * 1_000 + 3);
			int food;
			if (bankStock.getOrDefault(ItemID.TROUT, 0) >= 12)
			{
				withdrawCombatStock(ItemID.TROUT, 12);
				food = ItemID.TROUT;
			}
			else food = prepareCombatFood(12);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_M_INSPECT);
			when(client.client.getVarbitValue(stage)).thenReturn(5);
			visitMidCheckpoint(Stop.RFD_M_ATOLL);
			assertEquals(2, journal.get(QuestHelperQuest.MONKEY_MADNESS_I.getId()));
			when(client.client.getVarbitValue(VarbitID.MM_DAERO)).thenReturn(7);
			when(client.client.getVarbitValue(VarbitID.MM_LUMDO)).thenReturn(3);
			client.position = Stop.RFD_M_RETURN.destination;
			client.position = Stop.RFD_M_CRASH.destination; // Daero, Waydar and Lumdo take the player to Ape Atoll.
			if (replaceAmulet)
			{
				visitMidCheckpoint(Stop.RFD_M_AMULET_PARTS);
				receiveGhostItem(ItemID.MM_MONKEY_DENTURES);
				client.position = new WorldPoint(2782, 9172, 0);
				assertMidCheckpoint(Stop.RFD_M_AMULET_PARTS);
				receiveGhostItem(ItemID.MM_MONKEY_AMULET_MOULD);
				visitMidCheckpoint(Stop.RFD_M_ENCHANT);
				client.position = new WorldPoint(2805, 9143, 0);
				consume(ItemID.GOLD_BAR, 1);
				consume(ItemID.MM_MONKEY_DENTURES, 1);
				receiveGhostItem(ItemID.MM_ENCHANTED_GOLD_BAR);
				visitMidCheckpoint(Stop.RFD_M_FLAME);
				client.position = new WorldPoint(2810, 9209, 0);
				consume(ItemID.MM_ENCHANTED_GOLD_BAR, 1);
				receiveGhostItem(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING);
				visitMidCheckpoint(Stop.RFD_M_STRING);
				consume(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING, 1);
				consume(ItemID.BALL_OF_WOOL, 1);
				receiveGhostItem(ItemID.MM_AMULET_OF_MONKEY_SPEAK);
			}
			equipGhostItem(ItemID.MM_AMULET_OF_MONKEY_SPEAK);
			if (firstDisguise)
			{
				visitMidCheckpoint(Stop.RFD_M_TALISMAN);
				assertTrue(wearing(ItemID.MM_AMULET_OF_MONKEY_SPEAK));
				receiveGhostItem(ItemID.MM_MONKEY_TALISMAN);
				visitMidCheckpoint(Stop.RFD_M_FIRST_DISGUISE);
				switchAwowogeiDisguise(ItemID.RUNE_SWORD);
				consume(food, 2);
				receiveGhostItem(ItemID.MM_SMALL_ZOMBIE_MONKEY_BONES);
				client.position = new WorldPoint(2805, 9143, 0);
				consume(ItemID.MM_MONKEY_TALISMAN, 1);
				consume(ItemID.MM_SMALL_ZOMBIE_MONKEY_BONES, 1);
				receiveGhostItem(zombie);
			}
			int dialogueForm = quantity(normal) > 0 ? normal : List.of(gorilla, ninja, zombie).stream()
				.filter(item -> quantity(item) > 0).findFirst().orElseThrow();
			switchAwowogeiDisguise(dialogueForm);
			visitMidCheckpoint(Stop.RFD_M_KING);
			assertTrue(wearing(dialogueForm) && wearing(ItemID.MM_AMULET_OF_MONKEY_SPEAK));
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.RFD_M_MONKEYS);
			when(client.client.getVarbitValue(stage)).thenReturn(15);
			if (quantity(ItemID.BANANA) == 0)
			{
				client.position = Stop.RFD_M_TALISMAN.destination;
				receiveGhostItem(ItemID.BANANA);
			}
			visitMidCheckpoint(Stop.RFD_M_BANANA_TIP);
			consume(ItemID.BANANA, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.HUNDRED_ILM_BANANA)).thenReturn(10);
			client.position = new WorldPoint(2759, 2777, 0); // Solihib’s food stall.
			consume(ItemID.COINS, 3);
			receiveGhostItem(ItemID.MM_MONKEY_NUTS);
			visitMidCheckpoint(Stop.RFD_M_NUTS_TIP);
			consume(ItemID.MM_MONKEY_NUTS, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.HUNDRED_ILM_NUTS)).thenReturn(10);

			if (!missingForms.isEmpty())
			{
				var disguises = packFor(Stop.RFD_M_DISGUISES);
				assertTrue(disguises.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MM_MONKEY_TALISMAN
					&& entry.getAction() == TripSupplies.Action.BUY && entry.getQuantity() == missingForms.size()));
				for (int form : missingForms)
					assertTrue(disguises.entries.stream().anyMatch(entry -> entry.getItemId() == bonesFor.get(form)
						&& entry.getAction() == TripSupplies.Action.OBTAIN));
				visitMidCheckpoint(Stop.RFD_M_DISGUISES);
				client.position = new WorldPoint(2758, 2763, 0); // Tutab’s market shop.
				assertTrue(wearing(dialogueForm) && wearing(ItemID.MM_AMULET_OF_MONKEY_SPEAK));
				consume(ItemID.COINS, missingForms.size() * 1_000);
				for (int ignored : missingForms) receiveGhostItem(ItemID.MM_MONKEY_TALISMAN);
				switchAwowogeiDisguise(ItemID.RUNE_SWORD);
				for (int form : missingForms)
				{
					consume(food, 3); // Simulate a successful fight for the corresponding bones.
					receiveGhostItem(bonesFor.get(form));
				}
				switchAwowogeiDisguise(dialogueForm);
				client.position = new WorldPoint(2807, 9145, 0); // Zooknock at the far end of the Ape Atoll tunnel.
				for (int form : missingForms)
				{
					consume(ItemID.MM_MONKEY_TALISMAN, 1);
					consume(bonesFor.get(form), 1);
					receiveGhostItem(form);
				}
				client.position = Stop.RFD_M_CRASH.destination;
			}
			visitMidCheckpoint(Stop.RFD_M_CRASH);
			client.position = Stop.RFD_M_RETURN.destination;
			visitMidCheckpoint(Stop.RFD_M_SNAKE);
			switchAwowogeiDisguise(ItemID.RUNE_SWORD);
			int attempts = account.isIronman() ? 2 : 1;
			for (int index = 0; index < attempts; index++)
			{
				consume(food, 2); // Simulate a successful encounter with a big snake.
				receiveGhostItem(snake);
			}
			visitMidCheckpoint(Stop.RFD_M_RETURN);
			client.position = Stop.RFD_M_CRASH.destination;
			switchAwowogeiDisguise(gorilla);
			visitMidCheckpoint(Stop.RFD_M_BANANA);
			assertTrue(wearing(gorilla));
			assertEquals(1, quantity(ItemID.ROPE));
			for (int index = 0; index < attempts; index++)
			{
				receiveGhostItem(ItemID.HUNDRED_ILM_RED_BANANA);
				assertEquals(1, quantity(ItemID.KNIFE));
				consume(ItemID.HUNDRED_ILM_RED_BANANA, 1);
				receiveGhostItem(sliced);
			}
			switchAwowogeiDisguise(ninja);
			observeCheckpointSkillGate(Stop.RFD_M_NUTS, Skill.AGILITY, 48, false);
			visitMidCheckpoint(Stop.RFD_M_NUTS);
			assertTrue(wearing(ninja) && client.client.getRealSkillLevel(Skill.AGILITY) >= 48);
			client.position = new WorldPoint(3021, 5458, 0); // Enter the nut hole after the rope swing.
			assertMidCheckpoint(Stop.RFD_M_NUTS);
			for (int index = 0; index < attempts; index++)
			{
				receiveGhostItem(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUTS);
				assertEquals(1, quantity(ItemID.PESTLE_AND_MORTAR));
				consume(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUTS, 1);
				receiveGhostItem(paste);
			}
			client.position = Stop.RFD_M_NUTS.destination;
			for (int index = 0; index < attempts; index++)
			{
				visitMidCheckpoint(Stop.RFD_M_PREP);
				for (int item : List.of(snake, sliced, paste)) consume(item, 1);
				receiveGhostItem(raw);
				switchAwowogeiDisguise(zombie);
				observeCheckpointSkillGate(Stop.RFD_M_COOK, Skill.COOKING, 70, true);
				visitMidCheckpoint(Stop.RFD_M_COOK);
				assertTrue(wearing(zombie) && client.client.getBoostedSkillLevel(Skill.COOKING) >= 70);
				consume(raw, 1);
				updateBag();
				if (index == attempts - 1) receiveGhostItem(ItemID.HUNDRED_ILM_COOKED_STUFFED_SNAKE);
			}
			visitMidCheckpoint(Stop.RFD_M_FINISH);
			assertTrue(wearing(ItemID.MM_AMULET_OF_MONKEY_SPEAK));
			consume(ItemID.HUNDRED_ILM_COOKED_STUFFED_SNAKE, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			recordReviewedRewards(quest, 1, Map.of(Skill.AGILITY, 10_000, Skill.COOKING, 10_000));
		}

		private void observeCheckpointSkillGate(Stop stop, Skill skill, int level, boolean boostable)
		{
			int observed = boostable ? client.client.getBoostedSkillLevel(skill) : client.client.getRealSkillLevel(skill);
			if (observed >= level) return;
			int target = Experience.getXpForLevel(level);
			int deficit = target - client.observedXp(skill);
			assertTrue(deficit > 0);
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			var gap = plan.skillGaps.stream().filter(candidate -> candidate.getCheckpoint() == stop && candidate.getSkill() == skill).findFirst();
			if (gap.isPresent())
			{
				assertEquals(skill, gap.get().getSkill());
				assertEquals(level, gap.get().getLevel());
				assertTrue(gap.get().getXpAfterRewards() <= deficit);
				assertTrue(plan.blocked.get(stop).contains(SkillGap.xpNeeded(gap.get().getXpAfterRewards())));
			}
			else assertFalse(plan.requires.getOrDefault(stop, Set.of()).isEmpty());
			// Observe the player's independently earned XP only when the next checkpoint needs it.
			client.xp.put(skill, target);
		}

		private void prepareAwowogeiAmuletSupplies(WorldPoint castleBank)
		{
			if (bankStock.getOrDefault(ItemID.GOLD_BAR, 0) == 0)
			{
				withdrawCombatStock(pickaxe, 1);
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 40 && client.client.getRealSkillLevel(Skill.SMITHING) >= 40);
				client.bankOpen = false;
				client.position = new WorldPoint(3300, 3309, 0); // Al Kharid mine.
				receiveGhostItem(ItemID.GOLD_ORE);
				client.position = new WorldPoint(3275, 3186, 0); // Al Kharid furnace.
				consume(ItemID.GOLD_ORE, 1);
				receiveGhostItem(ItemID.GOLD_BAR);
				openBankAt(castleBank);
				depositExcept(Set.of());
			}
			if (bankStock.getOrDefault(ItemID.BALL_OF_WOOL, 0) == 0)
			{
				// Only the wool for the replacement is acquired on this trip.
				if (bankStock.getOrDefault(ItemID.SHEARS, 0) > 0) withdrawCombatStock(ItemID.SHEARS, 1);
				client.bankOpen = false;
				if (quantity(ItemID.SHEARS) == 0)
				{
					client.position = new WorldPoint(3190, 3272, 0); // Fred's farmhouse has a set of shears.
					receiveGhostItem(ItemID.SHEARS);
				}
				client.position = new WorldPoint(3200, 3271, 0); // Sheep pen.
				receiveGhostItem(ItemID.WOOL);
				client.position = new WorldPoint(3209, 3213, 1); // Lumbridge Castle spinning wheel.
				consume(ItemID.WOOL, 1);
				receiveGhostItem(ItemID.BALL_OF_WOOL);
				openBankAt(castleBank);
				depositExcept(Set.of());
			}
		}

		private void prepareAwowogeiMealTools(WorldPoint castleBank)
		{
			if (bankStock.getOrDefault(ItemID.ROPE, 0) == 0)
			{
				withdrawCombatStock(ItemID.COINS, 15);
				client.bankOpen = false;
				client.position = new WorldPoint(3100, 3258, 0); // Buy one rope through Ned's dialogue.
				consume(ItemID.COINS, 15);
				receiveGhostItem(ItemID.ROPE);
				// Ned gives a spare through dialogue once The Fremennik Isles is complete.
				if (journal.getOrDefault(QuestHelperQuest.THE_FREMENNIK_ISLES.getId(), 1) == 2) receiveGhostItem(ItemID.ROPE);
				openBankAt(castleBank);
				depositExcept(Set.of());
			}
			if (bankStock.getOrDefault(ItemID.KNIFE, 0) == 0)
			{
				client.bankOpen = false;
				client.position = new WorldPoint(3210, 9622, 0); // Take a knife in the Lumbridge Castle basement.
				receiveGhostItem(ItemID.KNIFE);
				openBankAt(castleBank);
				depositExcept(Set.of());
			}
			if (bankStock.getOrDefault(ItemID.PESTLE_AND_MORTAR, 0) == 0)
			{
				withdrawCombatStock(ItemID.COINS, 4);
				client.bankOpen = false;
				client.position = new WorldPoint(2897, 3428, 0); // Jatix's Herblore Shop.
				consume(ItemID.COINS, 4);
				receiveGhostItem(ItemID.PESTLE_AND_MORTAR);
				openBankAt(castleBank);
				depositExcept(Set.of());
			}
		}

		private void switchAwowogeiDisguise(int weapon)
		{
			if (wearing(weapon)) return;
			var retained = new ArrayList<Item>();
			for (var worn : client.worn)
			{
				if (ItemCollections.GREEGREES.getItems().contains(worn.getId()) || worn.getId() == ItemID.RUNE_SWORD)
					receiveGhostItem(worn.getId());
				else retained.add(worn);
			}
			client.worn = retained.toArray(new Item[0]);
			equipGhostItem(weapon);
		}

		void sourcePiratePeteSupplies()
		{
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			int wire = ItemID.BRONZECRAFTWIRE;
			int missingWire = Math.max(0, 3 - bankStock.getOrDefault(wire, 0));
			if (missingWire > 0)
			{
				int bars = Math.min(missingWire, bankStock.getOrDefault(ItemID.BRONZE_BAR, 0));
				if (bars > 0) withdrawCombatStock(ItemID.BRONZE_BAR, bars);
				if (bars < missingWire && bankStock.getOrDefault(pickaxe, 0) > 0)
				{
					withdrawCombatStock(pickaxe, 1);
				}
				if (bankStock.getOrDefault(ItemID.HAMMER, 0) > 0)
				{
					withdrawCombatStock(ItemID.HAMMER, 1);
				}
				else
				{
					withdrawCombatStock(ItemID.COINS, 1);
					client.bankOpen = false;
					client.position = new WorldPoint(3212, 3247, 0); // Lumbridge general store.
					consume(ItemID.COINS, 1);
					receiveGhostItem(ItemID.HAMMER);
				}
				if (bars < missingWire)
				{
					client.bankOpen = false;
					client.position = new WorldPoint(3229, 3148, 0); // The south-east Lumbridge Swamp mine has tin and copper.
					if (quantity(pickaxe) == 0) receiveGhostItem(ItemID.BRONZE_PICKAXE); // The Mining tutor supplies a basic tool.
					for (int i = bars; i < missingWire; i++)
					{
						receiveGhostItem(ItemID.COPPER_ORE);
						receiveGhostItem(ItemID.TIN_ORE);
					}
					client.position = new WorldPoint(3227, 3255, 0); // Smelt the ores at Lumbridge furnace.
					for (int i = bars; i < missingWire; i++)
					{
						consume(ItemID.COPPER_ORE, 1);
						consume(ItemID.TIN_ORE, 1);
						receiveGhostItem(ItemID.BRONZE_BAR);
					}
				}
				client.bankOpen = false;
				client.position = new WorldPoint(3227, 3255, 0); // The Lumbridge furnace building also has a bronze anvil.
				assertTrue(client.client.getBoostedSkillLevel(Skill.SMITHING) >= 4);
				for (int i = 0; i < missingWire; i++)
				{
					consume(ItemID.BRONZE_BAR, 1);
					receiveGhostItem(wire);
				}
				openBankAt(EAST_ARDOUGNE_BANK);
				depositExcept(Set.of());
			}
			if (bankStock.getOrDefault(ItemID.RAW_COD, 0) == 0)
			{
				withdrawCombatStock(ItemID.BIG_NET, 1);
				client.bankOpen = false;
				client.position = new WorldPoint(2846, 3430, 0); // Catherby big-net fishing spots.
				assertTrue(client.client.getBoostedSkillLevel(Skill.FISHING) >= 23);
				receiveGhostItem(ItemID.RAW_COD);
				client.xp.put(Skill.FISHING, client.observedXp(Skill.FISHING) + 45);
				openBankAt(EAST_ARDOUGNE_BANK);
				depositExcept(Set.of());
			}
			if (bankStock.getOrDefault(ItemID.BREAD, 0) == 0)
			{
				withdrawCombatStock(ItemID.COINS, 12);
				client.bankOpen = false;
				client.position = new WorldPoint(2668, 3310, 0); // East Ardougne baker.
				consume(ItemID.COINS, 12);
				receiveGhostItem(ItemID.BREAD);
				openBankAt(EAST_ARDOUGNE_BANK);
				depositExcept(Set.of());
			}
			assertTrue(bankStock.getOrDefault(ItemID.NEEDLE, 0) > 0);
			assertTrue(bankStock.getOrDefault(ItemID.PESTLE_AND_MORTAR, 0) > 0);
			int pipe = ItemID.GLASSBLOWINGPIPE;
			if (bankStock.getOrDefault(pipe, 0) > 0) withdrawCombatStock(pipe, 1);
			if (bankStock.getOrDefault(ItemID.MOLTEN_GLASS, 0) > 0) withdrawCombatStock(ItemID.MOLTEN_GLASS, 1);
			int glassCost = quantity(ItemID.MOLTEN_GLASS) == 0 ? 10 : 0;
			int pipeCost = quantity(pipe) == 0 ? 5 : 0;
			if (glassCost + pipeCost > 0)
			{
				withdrawCombatStock(ItemID.COINS, glassCost + pipeCost);
				client.bankOpen = false;
				client.position = new WorldPoint(2674, 3144, 0); // Port Khazard charter trader.
				consume(ItemID.COINS, glassCost + pipeCost);
				if (pipeCost > 0) receiveGhostItem(pipe);
				if (glassCost > 0)
				{
					receiveGhostItem(ItemID.BUCKET_SAND);
					receiveGhostItem(ItemID.SODA_ASH);
					client.position = new WorldPoint(2614, 3326, 0); // West Ardougne furnace.
					consume(ItemID.BUCKET_SAND, 1);
					consume(ItemID.SODA_ASH, 1);
					receiveGhostItem(ItemID.MOLTEN_GLASS);
				}
			}
			assertTrue(client.client.getBoostedSkillLevel(Skill.CRAFTING) >= 42);
			assertEquals(1, quantity(pipe));
			consume(ItemID.MOLTEN_GLASS, 1);
			receiveGhostItem(ItemID.FISHBOWL_EMPTY);
			client.xp.put(Skill.CRAFTING, client.observedXp(Skill.CRAFTING) + 42);
			openBankAt(EAST_ARDOUGNE_BANK);
			depositExcept(Set.of());
			client.bankOpen = false;
		}

		void freePiratePete(int weapon)
		{
			var quest = QuestHelperQuest.RECIPE_FOR_DISASTER_PIRATE_PETE;
			int stage = VarbitID._100_PIRATE_QUEST_VAR;
			assertEquals(3, client.client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR));
			assertEquals(2, journal.get(QuestHelperQuest.COOKS_ASSISTANT.getId()));
			visitMidCheckpoint(Stop.RFD_P_INSPECT);
			when(client.client.getVarbitValue(stage)).thenReturn(10);
			visitMidCheckpoint(Stop.RFD_P_COOK);
			for (int intro : List.of(VarbitID.HUNDRED_PIRATE_MEAT_INTRO, VarbitID.HUNDRED_PIRATE_CRUMB_INTRO,
				VarbitID.HUNDRED_PIRATE_COD_INTRO)) when(client.client.getVarbitValue(intro)).thenReturn(1);
			when(client.client.getVarbitValue(stage)).thenReturn(30);
			var khazardBank = new WorldPoint(2660, 3162, 0);
			openBankAt(khazardBank);
			depositExcept(Set.of());
			depositWornEquipment();
			withdrawCombatStock(weapon, 1);
			equipGhostItem(weapon);
			boolean hasMedallion = bankStock.getOrDefault(ItemID.MEDALLION_OF_THE_DEEP, 0) > 0;
			if (hasMedallion)
			{
				withdraw(packFor(Stop.RFD_P_DIVE), ItemID.MEDALLION_OF_THE_DEEP, 1);
				equipGhostItem(ItemID.MEDALLION_OF_THE_DEEP);
			}
			else
			{
				assertMidCheckpoint(Stop.RFD_P_GEAR);
				withdraw(packFor(Stop.RFD_P_GEAR), ItemID.FISHBOWL_EMPTY, 1);
			}
			withdraw(packFor(Stop.RFD_P_DIVE), ItemID.BRONZECRAFTWIRE, 3);
			withdraw(packFor(Stop.RFD_P_DIVE), ItemID.NEEDLE, 1);
			client.bankOpen = false;
			if (!hasMedallion)
			{
				visitMidCheckpoint(Stop.RFD_P_GEAR);
				consume(ItemID.FISHBOWL_EMPTY, 1);
				receiveGhostItem(ItemID.HUNDRED_PIRATE_DIVING_HELMET);
				receiveGhostItem(ItemID.HUNDRED_PIRATE_DIVING_BACKPACK);
				equipGhostItem(ItemID.HUNDRED_PIRATE_DIVING_HELMET);
				equipGhostItem(ItemID.HUNDRED_PIRATE_DIVING_BACKPACK);
			}
			visitMidCheckpoint(Stop.RFD_P_DIVE);
			assertTrue(freeSlots() >= 6);
			assertTrue(client.client.getWeight() < 28);
			assertTrue(wearing(ItemID.MEDALLION_OF_THE_DEEP)
				|| wearing(ItemID.HUNDRED_PIRATE_DIVING_HELMET) && wearing(ItemID.HUNDRED_PIRATE_DIVING_BACKPACK));
			client.position = Stop.RFD_P_EXIT.destination;
			when(client.client.getVarbitValue(stage)).thenReturn(40);
			visitMidCheckpoint(Stop.RFD_P_KELP);
			receiveGhostItem(ItemID.HUNDRED_PIRATE_KELP);
			visitMidCheckpoint(Stop.RFD_P_NUNG);
			when(client.client.getVarbitValue(stage)).thenReturn(50);
			for (int rock = 0; rock < 5; rock++)
			{
				visitMidCheckpoint(Stop.RFD_P_ROCKS);
				receiveGhostItem(ItemID.HUNDRED_PIRATE_ROCK);
				when(client.client.getVarbitValue(VarbitID.HUNDRED_PIRATE_ROCKS)).thenReturn(rock + 1);
			}
			visitMidCheckpoint(Stop.RFD_P_CAVE);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_PIRATE_UNDERWATER_ONFLOOR)).thenReturn(1);
			visitMidCheckpoint(Stop.RFD_P_HIDES);
			assertTrue(wearing(weapon));
			for (int hide = 0; hide < 5; hide++) receiveGhostItem(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE);
			visitMidCheckpoint(Stop.RFD_P_REPORT);
			consume(ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE, 5);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(60);
			visitMidCheckpoint(Stop.RFD_P_REPORT);
			when(client.client.getVarbitValue(stage)).thenReturn(70);
			visitMidCheckpoint(Stop.RFD_P_WIRE);
			assertEquals(1, quantity(ItemID.NEEDLE));
			consume(ItemID.BRONZECRAFTWIRE, 3);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(80);
			visitMidCheckpoint(Stop.RFD_P_CRAB);
			receiveGhostItem(ItemID.HUNDRED_PIRATE_GIANT_CRAB_MEAT);
			visitMidCheckpoint(Stop.RFD_P_EXIT);
			consume(ItemID.HUNDRED_PIRATE_ROCK, 5);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.HUNDRED_PIRATE_UNDERWATER_ONFLOOR)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.HUNDRED_PIRATE_ROCKS)).thenReturn(0);
			openBankAt(khazardBank);
			depositExcept(Set.of(ItemID.HUNDRED_PIRATE_KELP, ItemID.HUNDRED_PIRATE_GIANT_CRAB_MEAT));
			depositWornEquipment();
			var recipe = packFor(Stop.RFD_P_RECIPE);
			for (int item : List.of(ItemID.RAW_COD, ItemID.BREAD, ItemID.PESTLE_AND_MORTAR, ItemID.KNIFE))
				withdraw(recipe, item, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.RFD_P_RECIPE);
			var prepared = Map.of(ItemID.RAW_COD, ItemID.HUNDRED_PIRATE_GROUND_COD,
				ItemID.HUNDRED_PIRATE_KELP, ItemID.HUNDRED_PIRATE_GROUND_KELP,
				ItemID.HUNDRED_PIRATE_GIANT_CRAB_MEAT, ItemID.HUNDRED_PIRATE_GROUND_GIANT_CRAB_MEAT,
				ItemID.BREAD, ItemID.HUNDRED_PIRATE_BREADCRUMBS);
			for (var ingredient : prepared.entrySet())
			{
				consume(ingredient.getKey(), 1);
				receiveGhostItem(ingredient.getValue());
			}
			when(client.client.getVarbitValue(stage)).thenReturn(100);
			visitMidCheckpoint(Stop.RFD_P_MIX);
			for (int item : prepared.values()) consume(item, 1);
			receiveGhostItem(ItemID.HUNDRED_PIRATE_RAW_FISHCAKE);
			visitMidCheckpoint(Stop.RFD_P_BAKE);
			assertTrue(client.client.getBoostedSkillLevel(Skill.COOKING) >= 31);
			consume(ItemID.HUNDRED_PIRATE_RAW_FISHCAKE, 1);
			receiveGhostItem(ItemID.HUNDRED_PIRATE_FISHCAKE);
			visitMidCheckpoint(Stop.RFD_P_FINISH);
			consume(ItemID.HUNDRED_PIRATE_FISHCAKE, 1);
			updateBag();
			when(client.client.getVarbitValue(stage)).thenReturn(110);
			recordReviewedRewards(quest, 1, Map.of(Skill.COOKING, 1_000, Skill.CRAFTING, 1_000,
				Skill.FISHING, 1_000, Skill.SMITHING, 1_000));
		}

		void prepareHarmonySupplies()
		{
			var varrockBank = new WorldPoint(3254, 3420, 0);
			openBankAt(varrockBank);
			depositExcept(Set.of());
			int missingPlanks = Math.max(0, 18 - bankStock.getOrDefault(ItemID.WOODPLANK, 0));
			int missingNails = Math.max(0, 70 - bankStock.getOrDefault(ItemID.NAILS, 0));
			if (missingPlanks > 0 || missingNails > 0)
			{
				withdrawCombatStock(ItemID.COINS, missingPlanks * 100 + missingNails * 3);
				if (missingPlanks > 0)
				{
					int axe = bankStock.getOrDefault(ItemID.RUNE_AXE, 0) > 0 ? ItemID.RUNE_AXE : ItemID.BRONZE_AXE;
					withdrawCombatStock(axe, 1);
					assertTrue(client.client.getRealSkillLevel(Skill.WOODCUTTING) >= (axe == ItemID.RUNE_AXE ? 41 : 1));
					client.bankOpen = false;
					client.position = new WorldPoint(3291, 3484, 0); // Ordinary trees outside the lumber yard.
					for (int log = 0; log < missingPlanks; log++) receiveGhostItem(ItemID.LOGS);
					client.xp.put(Skill.WOODCUTTING, client.observedXp(Skill.WOODCUTTING) + missingPlanks * 25);
				}
				client.bankOpen = false;
				client.position = new WorldPoint(3302, 3492, 0);
				consume(ItemID.COINS, missingPlanks * 100 + missingNails * 3);
				if (missingPlanks > 0)
				{
					consume(ItemID.LOGS, missingPlanks);
					inventory.merge(ItemID.WOODPLANK, missingPlanks, Integer::sum);
				}
				if (missingNails > 0) inventory.merge(ItemID.NAILS, missingNails, Integer::sum);
				updateBag();
				openBankAt(varrockBank);
				depositExcept(Set.of());
			}
			int cats = bankStock.getOrDefault(ItemID.BRAIN_INV_WOODEN_CAT, 0);
			int furs = bankStock.getOrDefault(ItemID.FUR, 0);
			int missingFur = Math.max(0, 10 - cats - furs);
			if (missingFur > 0)
			{
				withdrawCombatStock(ItemID.COINS, 20 * missingFur);
				client.bankOpen = false;
				client.position = new WorldPoint(3217, 3434, 0); // Baraek sells bear fur in Varrock Square.
				for (int fur = 0; fur < missingFur; fur++)
				{
					consume(ItemID.COINS, 20);
					receiveGhostItem(ItemID.FUR);
				}
				openBankAt(varrockBank);
				depositExcept(Set.of());
			}
			if (bankStock.getOrDefault(ItemID.BLESSEDSTAR, 0) == 0) sourceHolySymbol(varrockBank);
			preparePirateChainRunes(80, 0);
			if (!client.bankOpen) openBankAt(varrockBank);
			depositExcept(Set.of());
			preparePirateCombatFood(10);
			if (!client.bankOpen) openBankAt(varrockBank);
			depositExcept(Set.of());
			client.bankOpen = false;
		}

		private void sourceHolySymbol(WorldPoint bank)
		{
			if (bankStock.getOrDefault(ItemID.SILVER_BAR, 0) > 0) withdrawCombatStock(ItemID.SILVER_BAR, 1);
			else
			{
				int silverPickaxe = List.of(pickaxe, ItemID.BRONZE_PICKAXE, ItemID.IRON_PICKAXE, ItemID.STEEL_PICKAXE).stream()
					.filter(id -> bankStock.getOrDefault(id, 0) > 0).findFirst().orElseThrow();
				withdrawCombatStock(silverPickaxe, 1);
			}
			if (bankStock.getOrDefault(ItemID.HOLY_SYMBOL_MOULD, 0) > 0) withdrawCombatStock(ItemID.HOLY_SYMBOL_MOULD, 1);
			else
			{
				withdrawCombatStock(ItemID.COINS, 5);
				client.bankOpen = false;
				client.position = new WorldPoint(3321, 3194, 0); // Dommik’s crafting shop in Al Kharid.
				consume(ItemID.COINS, 5);
				receiveGhostItem(ItemID.HOLY_SYMBOL_MOULD);
			}
			if (quantity(ItemID.SILVER_BAR) == 0)
			{
				client.bankOpen = false;
				client.position = new WorldPoint(3299, 3294, 0); // Al Kharid mine.
				assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 20);
				receiveGhostItem(ItemID.SILVER_ORE);
				client.position = new WorldPoint(3275, 3186, 0); // Al Kharid furnace.
				assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 20);
				consume(ItemID.SILVER_ORE, 1);
				receiveGhostItem(ItemID.SILVER_BAR);
			}
			client.bankOpen = false;
			client.position = new WorldPoint(3275, 3186, 0);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 16);
			consume(ItemID.SILVER_BAR, 1);
			receiveGhostItem(ItemID.NOSTRINGSTAR);
			if (bankStock.getOrDefault(ItemID.BALL_OF_WOOL, 0) > 0)
			{
				openBankAt(bank);
				withdrawCombatStock(ItemID.BALL_OF_WOOL, 1);
				client.bankOpen = false;
			}
			else
			{
				client.position = new WorldPoint(3189, 3271, 0); // Collect shears at Fred’s farm.
				receiveGhostItem(ItemID.SHEARS);
				client.position = new WorldPoint(3201, 3268, 0);
				receiveGhostItem(ItemID.WOOL);
				client.position = new WorldPoint(3209, 3213, 1); // Spin the wool on the castle’s wheel.
				consume(ItemID.WOOL, 1);
				receiveGhostItem(ItemID.BALL_OF_WOOL);
			}
			consume(ItemID.BALL_OF_WOOL, 1);
			consume(ItemID.NOSTRINGSTAR, 1);
			receiveGhostItem(ItemID.STRINGSTAR);
			client.position = new WorldPoint(3051, 3486, 1); // Brother Jered upstairs at the Edgeville Monastery.
			assertTrue(client.client.getRealSkillLevel(Skill.PRAYER) >= 31);
			consume(ItemID.STRINGSTAR, 1);
			receiveGhostItem(ItemID.BLESSEDSTAR);
			openBankAt(bank);
			depositExcept(Set.of());
		}

		void reachHarmonyAndBlessTheWindmill()
		{
			var quest = QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY;
			int stage = QuestVarPlayer.QUEST_THE_GREAT_BRAIN_ROBBERY.getId();
			var portBank = new WorldPoint(3688, 3466, 0);
			openBankAt(portBank);
			depositExcept(Set.of());
			depositWornEquipment();
			var passage = packFor(Stop.BRA_PASSAGE);
			withdraw(passage, ItemID.WOODPLANK, 4);
			int repairNails = plannedHarmonyNails(passage);
			withdraw(passage, repairNails, 20);
			withdraw(passage, ItemID.HAMMER, 1);
			var breathingGear = bankStock.getOrDefault(ItemID.MEDALLION_OF_THE_DEEP, 0) > 0
				? List.of(ItemID.MEDALLION_OF_THE_DEEP)
				: List.of(ItemID.HUNDRED_PIRATE_DIVING_HELMET, ItemID.HUNDRED_PIRATE_DIVING_BACKPACK);
			for (int item : breathingGear) withdraw(passage, item, 1);
			withdrawCombatStock(ItemID.BLESSEDSTAR, 1);
			withdrawCombatStock(ItemID.ECTOPHIAL, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.BRA_PASSAGE);
			client.position = BrainRobberyProgress.MOS_HARBOUR;
			visitMidCheckpoint(Stop.BRA_START);
			assertEquals(2, journal.get(QuestHelperQuest.CABIN_FEVER.getId()));
			assertEquals(2, journal.get(QuestHelperQuest.CREATURE_OF_FENKENSTRAIN.getId()));
			assertEquals(110, client.client.getVarbitValue(VarbitID._100_PIRATE_QUEST_VAR));
			journal.put(quest.getId(), 0);
			when(client.client.getVarpValue(stage)).thenReturn(10);
			client.position = Stop.BRA_REPORT.destination; // Brother Tranquillity brought the player inside the windmill.
			visitMidCheckpoint(Stop.BRA_TUNNEL);
			for (int item : breathingGear) equipGhostItem(item);
			assertNull(client.client.getFollower());
			client.position = new WorldPoint(3785, 9254, 1);
			visitMidCheckpoint(Stop.BRA_STAIRS);
			assertTrue(breathingGear.stream().allMatch(this::wearing));
			assertTrue(client.client.getRealSkillLevel(Skill.CONSTRUCTION) >= 30);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.WOODPLANK, 4);
			consume(repairNails, 8);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.BRAIN_BROKEN_STEPS)).thenReturn(1);
			visitMidCheckpoint(Stop.BRA_SPY);
			when(client.client.getVarpValue(stage)).thenReturn(20);
			visitMidCheckpoint(Stop.BRA_REPORT);
			when(client.client.getVarpValue(stage)).thenReturn(30);
			assertEquals(1, quantity(ItemID.ECTOPHIAL));
			client.position = new WorldPoint(3659, 3523, 0); // Empty the Ectophial and refill it at the Ectofuntus.
			visitMidCheckpoint(Stop.BRA_BOOK);
			receiveGhostItem(ItemID.BRAIN_FOG_BOOK);
			visitMidCheckpoint(Stop.BRA_READ);
			when(client.client.getVarbitValue(VarbitID.BRAIN_READ_PRAYERS)).thenReturn(1);
			assertTrue(packFor(Stop.BRA_BOOK_RETURN).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.BLESSEDSTAR
				&& entry.getAction() == TripSupplies.Action.KEEP));
			client.position = Stop.BRA_PASSAGE.destination;
			client.position = BrainRobberyProgress.MOS_HARBOUR;
			visitMidCheckpoint(Stop.BRA_BOOK_RETURN);
			client.position = Stop.BRA_REPORT.destination;
			visitMidCheckpoint(Stop.BRA_PRAY);
			if (wearing(ItemID.MEDALLION_OF_THE_DEEP))
			{
				// The holy symbol and medallion use the same neck slot.
				client.worn = Arrays.stream(client.worn).filter(item -> item.getId() != ItemID.MEDALLION_OF_THE_DEEP).toArray(Item[]::new);
				receiveGhostItem(ItemID.MEDALLION_OF_THE_DEEP);
			}
			equipGhostItem(ItemID.BLESSEDSTAR);
			assertTrue(wearing(ItemID.BLESSEDSTAR));
			when(client.client.getVarpValue(stage)).thenReturn(50);
			visitMidCheckpoint(Stop.BRA_CURE_REPORT);
		}

		void shipFenkenstrainToHarmony()
		{
			int stage = QuestVarPlayer.QUEST_THE_GREAT_BRAIN_ROBBERY.getId();
			int crate = VarbitID.BRAIN_CRATE;
			int arrangements = VarbitID.BRAIN_FENK_PUZZLE;
			when(client.client.getVarpValue(stage)).thenReturn(60);
			assertEquals(1, quantity(ItemID.ECTOPHIAL));
			client.position = new WorldPoint(3659, 3523, 0);
			visitMidCheckpoint(Stop.BRA_DOCTOR);
			when(client.client.getVarbitValue(arrangements)).thenReturn(2);
			if (bankStock.getOrDefault(ItemID.RING_OF_CHAROS, 0) + bankStock.getOrDefault(ItemID.RING_OF_CHAROS_UNLOCKED, 0) == 0)
			{
				// Recover the missing ring directly from Fenkenstrain while he is still in his castle.
				receiveGhostItem(ItemID.RING_OF_CHAROS);
			}
			var canifisBank = new WorldPoint(3512, 3480, 0);
			openBankAt(canifisBank);
			depositWornEquipment();
			depositExcept(Set.of(ItemID.ECTOPHIAL));
			var rufus = packFor(Stop.BRA_RUFUS);
			int ring = rufus.entries.stream().filter(entry -> entry.getItemId() == ItemID.RING_OF_CHAROS
				|| entry.getItemId() == ItemID.RING_OF_CHAROS_UNLOCKED).mapToInt(TripSupplies.Entry::getItemId).findFirst().orElseThrow();
			withdraw(rufus, ring, 1);
			equipGhostItem(ring);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.BRA_RUFUS);
			for (int part = 0; part < 6; part++) receiveGhostItem(ItemID.BRAIN_INV_CRATE_PART);
			receiveGhostItem(ItemID.BRAIN_INV_SILVER_WHISTLE);
			when(client.client.getVarbitValue(arrangements)).thenReturn(3);
			assertEquals(0, quantity(ItemID.BRAIN_INV_SHIPPING_ORDER));
			int storedCats = Math.min(10, bankStock.getOrDefault(ItemID.BRAIN_INV_WOODEN_CAT, 0));
			int neededCats = 10 - storedCats;
			if (neededCats > 0)
			{
				openBankAt(canifisBank);
				depositExcept(Set.of(ItemID.ECTOPHIAL));
				visitMidCheckpoint(Stop.BRA_CATS);
				var cats = packFor(Stop.BRA_CATS);
				withdraw(cats, ItemID.WOODPLANK, neededCats);
				withdraw(cats, ItemID.FUR, neededCats);
				withdrawCombatStock(ItemID.HAMMER, 1);
				client.bankOpen = false;
				assertTrue(clockmakersBenchUsed);
				assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 16);
				for (int cat = 0; cat < neededCats; cat++)
				{
					consume(ItemID.WOODPLANK, 1);
					consume(ItemID.FUR, 1);
					receiveGhostItem(ItemID.BRAIN_INV_WOODEN_CAT);
				}
				openBankAt(canifisBank);
				withdrawCombatStock(ItemID.BRAIN_INV_CRATE_PART, 6);
				withdrawCombatStock(ItemID.BRAIN_INV_SILVER_WHISTLE, 1);
			}
			else openBankAt(canifisBank);
			if (storedCats > 0) withdraw(packFor(Stop.BRA_FILL), ItemID.BRAIN_INV_WOODEN_CAT, storedCats);
			var framing = packFor(Stop.BRA_WALLS);
			withdraw(framing, ItemID.WOODPLANK, 4);
			int crateNails = plannedHarmonyNails(framing);
			withdraw(framing, crateNails, 50);
			if (quantity(ItemID.HAMMER) == 0) withdraw(framing, ItemID.HAMMER, 1);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.BRA_WALLS);
			consume(ItemID.BRAIN_INV_CRATE_PART, 6);
			updateBag();
			when(client.client.getVarbitValue(crate)).thenReturn(2);
			visitMidCheckpoint(Stop.BRA_BOTTOM);
			assertTrue(client.client.getRealSkillLevel(Skill.CONSTRUCTION) >= 30);
			consume(ItemID.WOODPLANK, 4);
			consume(crateNails, 30);
			updateBag();
			when(client.client.getVarbitValue(crate)).thenReturn(3);
			visitMidCheckpoint(Stop.BRA_FILL);
			consume(ItemID.BRAIN_INV_WOODEN_CAT, 10);
			updateBag();
			when(client.client.getVarbitValue(crate)).thenReturn(4);
			visitMidCheckpoint(Stop.BRA_WHISTLE);
			assertTrue(wearing(ring));
			assertFalse(wearing(ItemID.HUNDRED_PIRATE_DIVING_HELMET));
			assertEquals(1, quantity(ItemID.BRAIN_INV_SILVER_WHISTLE));
			receiveGhostItem(ItemID.BRAIN_INV_SHIPPING_ORDER);
			when(client.client.getVarbitValue(crate)).thenReturn(5);
			visitMidCheckpoint(Stop.BRA_SHIP);
			consume(ItemID.BRAIN_INV_SHIPPING_ORDER, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(70);
			visitMidCheckpoint(Stop.BRA_DOCTOR_RETURN);
		}

		private static int plannedHarmonyNails(TripSupplies.Pack pack)
		{
			return pack.entries.stream().filter(entry -> ItemCollections.NAILS.getItems().contains(entry.getItemId()))
				.mapToInt(TripSupplies.Entry::getItemId).findFirst().orElseThrow();
		}

		void saveTheMonksAndDefeatBarrelchest(boolean useCraftingLamp)
		{
			int stage = QuestVarPlayer.QUEST_THE_GREAT_BRAIN_ROBBERY.getId();
			int door = VarbitID.BRAIN_BARREL_SETUP;
			assertEquals(1, quantity(ItemID.ECTOPHIAL));
			client.position = new WorldPoint(3659, 3523, 0);
			client.position = Stop.BRA_PASSAGE.destination;
			client.position = BrainRobberyProgress.MOS_HARBOUR;
			openBankAt(new WorldPoint(3681, 2983, 0)); // Mos Le’Harmless bank before returning to Harmony.
			depositExcept(Set.of(ItemID.ECTOPHIAL));
			depositWornEquipment();
			var passage = packFor(Stop.BRA_DOCTOR_RETURN);
			var breathingGear = bankStock.getOrDefault(ItemID.MEDALLION_OF_THE_DEEP, 0) > 0
				? List.of(ItemID.MEDALLION_OF_THE_DEEP)
				: List.of(ItemID.HUNDRED_PIRATE_DIVING_HELMET, ItemID.HUNDRED_PIRATE_DIVING_BACKPACK);
			for (int item : breathingGear)
			{
				withdraw(passage, item, 1);
				equipGhostItem(item);
			}
			withdraw(passage, ItemID.HAMMER, 1);
			withdrawCombatStock(ItemID.STAFF_OF_AIR, 1);
			equipGhostItem(ItemID.STAFF_OF_AIR);
			withdrawCombatStock(ItemID.CHAOSRUNE, 80);
			int food = preparePirateCombatFood(10);
			client.bankOpen = false;
			visitMidCheckpoint(Stop.BRA_DOCTOR_RETURN);
			client.position = Stop.BRA_REPORT.destination;
			visitMidCheckpoint(Stop.BRA_TOOLS_LIST);
			when(client.client.getVarpValue(stage)).thenReturn(80);
			visitMidCheckpoint(Stop.BRA_SHIP_SUPPLIES);
			assertTrue(breathingGear.stream().allMatch(this::wearing));
			receiveGhostItem(ItemID.BRAIN_FUSE);
			client.position = new WorldPoint(3802, 2873, 1);
			receiveGhostItem(ItemID.BRAIN_INV_GUN_POWDER_BARREL);
			receiveGhostItem(ItemID.TINDERBOX);
			visitMidCheckpoint(Stop.BRA_PLACE_KEG);
			consume(ItemID.BRAIN_INV_GUN_POWDER_BARREL, 1);
			updateBag();
			when(client.client.getVarbitValue(door)).thenReturn(2);
			visitMidCheckpoint(Stop.BRA_PLACE_FUSE);
			consume(ItemID.BRAIN_FUSE, 1);
			updateBag();
			when(client.client.getVarbitValue(door)).thenReturn(3);
			visitMidCheckpoint(Stop.BRA_OPEN_DOOR);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			when(client.client.getVarbitValue(door)).thenReturn(4);
			assertMidCheckpoint(Stop.BRA_OPEN_DOOR);
			when(client.client.getVarbitValue(door)).thenReturn(5);
			when(client.client.getVarpValue(stage)).thenReturn(90);
			var surgicalTools = Map.of(ItemID.BRAIN_INV_CRANIAL_CLAMP, 1, ItemID.BRAIN_INV_TONGS, 1,
				ItemID.BRAIN_INV_BELL_JAR, 3, ItemID.BRAIN_INV_SKULL_STAPLE, 30);
			for (var tool : surgicalTools.entrySet())
			{
				visitMidCheckpoint(Stop.BRA_SOREBONES);
				consume(ItemID.CHAOSRUNE, 10);
				inventory.put(tool.getKey(), tool.getValue());
				updateBag();
			}
			visitMidCheckpoint(Stop.BRA_TOOLS_HAND_IN);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.BRAIN_INV_BELL_JAR, 2);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.BRAIN_JARS_GIVEN)).thenReturn(2);
			assertMidCheckpoint(Stop.BRA_TOOLS_HAND_IN);
			assertEquals(1, midRegionalRoute().brainRobbery.jars);
			for (int item : surgicalTools.keySet()) consume(item, quantity(item));
			consume(ItemID.HAMMER, 1);
			updateBag();
			when(client.client.getVarpValue(stage)).thenReturn(100);
			visitMidCheckpoint(Stop.BRA_MONKS_REPORT);
			when(client.client.getVarpValue(stage)).thenReturn(110);
			visitMidCheckpoint(Stop.BRA_MIGOR);
			when(client.client.getVarbitValue(VarbitID.BRAIN_SEEN_WALLBREAKER)).thenReturn(1);
			visitMidCheckpoint(Stop.BRA_BOSS);
			assertTrue(wearing(ItemID.STAFF_OF_AIR));
			assertTrue(breathingGear.stream().allMatch(this::wearing));
			consume(ItemID.CHAOSRUNE, 40);
			consume(food, 5);
			receiveGhostItem(ItemID.BRAIN_BROKEN_ANCHOR);
			when(client.client.getVarpValue(stage)).thenReturn(120);
			visitMidCheckpoint(Stop.BRA_FINISH);
			assertEquals(1, quantity(ItemID.BRAIN_BROKEN_ANCHOR));
			claimReviewedRewards(QuestHelperQuest.THE_GREAT_BRAIN_ROBBERY, 2,
				Map.of(Skill.PRAYER, 6_000, Skill.CRAFTING, 3_000, Skill.CONSTRUCTION, 2_000));
			receiveGhostItem(ItemID.BRAIN_BLESSED_LAMP);
			assertMidCheckpoint(Stop.BRA_LAMP);
			if (!useCraftingLamp) return;
			int beforeLamp = client.observedXp(Skill.CRAFTING);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) > 30);
			consume(ItemID.BRAIN_BLESSED_LAMP, 1);
			client.xp.put(Skill.CRAFTING, beforeLamp + 5_000);
			updateBag();
			assertFalse(midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of())
				.chains.stream().anyMatch(chain -> chain.contains(Stop.BRA_LAMP)));
		}

		private void repairAdventurousHull()
		{
			var pack = packFor(Stop.CFV_REPAIR_KIT);
			assertPackIncludes(Stop.CFV_REPAIR_KIT, ItemID.FEVER_REPAIR_PLANK, 6);
			assertPackIncludes(Stop.CFV_REPAIR_KIT, ItemID.FEVER_TACK, 30);
			assertTrue(pack.leaveFree <= 9, "The tacks and paste occupy one slot per stack");
			receiveGhostItem(ItemID.HAMMER);
			for (int i = 0; i < 6; i++) receiveGhostItem(ItemID.FEVER_REPAIR_PLANK);
			inventory.merge(ItemID.FEVER_TACK, 30, Integer::sum);
			inventory.merge(ItemID.SWAMPPASTE, 3, Integer::sum);
			updateBag();
			repairCabinHole(Stop.CFV_PLANK_ONE, Stop.CFV_SEAL_ONE, VarbitID.FEVER_HOLE_1);
			if (account.isIronman())
			{
				// Resume with the first hole sealed and the ship-specific planks and tacks left behind.
				consume(ItemID.FEVER_REPAIR_PLANK, 4);
				consume(ItemID.FEVER_TACK, 20);
				updateBag();
				client.position = Stop.CFV_SAIL.destination;
				visitMidCheckpoint(Stop.CFV_SAIL);
				client.position = CabinFeverProgress.DECK;
				visitMidCheckpoint(Stop.CFV_REPAIR_KIT);
				assertPackIncludes(Stop.CFV_REPAIR_KIT, ItemID.FEVER_REPAIR_PLANK, 4);
				assertPackIncludes(Stop.CFV_REPAIR_KIT, ItemID.FEVER_TACK, 20);
				for (int i = 0; i < 4; i++) receiveGhostItem(ItemID.FEVER_REPAIR_PLANK);
				inventory.merge(ItemID.FEVER_TACK, 20, Integer::sum);
				updateBag();
			}
			repairCabinHole(Stop.CFV_PLANK_TWO, Stop.CFV_SEAL_TWO, VarbitID.FEVER_HOLE_2);
			repairCabinHole(Stop.CFV_PLANK_THREE, Stop.CFV_SEAL_THREE, VarbitID.FEVER_HOLE_3);
			visitMidCheckpoint(Stop.CFV_REPAIR_REPORT);
		}

		private void repairCabinHole(Stop plank, Stop seal, int holeFlag)
		{
			visitMidCheckpoint(plank);
			assertTrue(client.client.getRealSkillLevel(Skill.CRAFTING) >= 45);
			assertEquals(1, quantity(ItemID.HAMMER));
			consume(ItemID.FEVER_REPAIR_PLANK, 2);
			consume(ItemID.FEVER_TACK, 10);
			updateBag();
			when(client.client.getVarbitValue(holeFlag)).thenReturn(1);
			visitMidCheckpoint(seal);
			consume(ItemID.SWAMPPASTE, 1);
			updateBag();
			when(client.client.getVarbitValue(holeFlag)).thenReturn(2);
		}

		private void collectAdventurousPlunder(int food)
		{
			assertTrue(quantity(ItemID.ROPE) >= 2);
			consume(ItemID.ROPE, 1);
			updateBag();
			client.position = new WorldPoint(1824, 4829, 1);
			visitMidCheckpoint(Stop.CFV_LOOT);
			for (int count = 0; count < 6; count++) receiveGhostItem(ItemID.FEVER_PLUNDER);
			for (int flag : List.of(VarbitID.FEVER_CHEST, VarbitID.FEVER_CRATE, VarbitID.FEVER_BARREL))
				when(client.client.getVarbitValue(flag)).thenReturn(1);
			// One pass yields six from the three containers. Wait for the chest and barrel to respawn.
			assertPackIncludes(Stop.CFV_LOOT, ItemID.FEVER_PLUNDER, 4);
			when(client.client.getVarbitValue(VarbitID.FEVER_CHEST)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.FEVER_BARREL)).thenReturn(0);
			visitMidCheckpoint(Stop.CFV_LOOT);
			for (int count = 0; count < 4; count++) receiveGhostItem(ItemID.FEVER_PLUNDER);
			visitMidCheckpoint(Stop.CFV_LOOT_RETURN);
			cabinReturnToAdventurous(food);
			visitMidCheckpoint(Stop.CFV_DEPOSIT);
			consume(ItemID.FEVER_PLUNDER, 10);
			updateBag();
		}

		private void cabinReturnToAdventurous(int food)
		{
			consume(ItemID.ROPE, 1);
			consume(food, 2);
			updateBag();
			client.position = CabinFeverProgress.DECK;
		}

		private void fireCabinRound(Stop stop, int ammunition, int ammoFlag)
		{
			visitMidCheckpoint(stop);
			receiveGhostItem(ItemID.FEVER_GUNPOWDER);
			consume(ItemID.FEVER_GUNPOWDER, 1);
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_POWDER)).thenReturn(1);
			assertEquals(1, quantity(ItemID.FEVER_CANNON_PROD));
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_TAMP)).thenReturn(1);
			consume(ammunition, 1);
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_AMMO)).thenReturn(ammoFlag);
			consume(ItemID.FEVER_FUSE, 1);
			updateBag();
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON)).thenReturn(3);
			assertMidCheckpoint(stop);
			assertEquals(1, quantity(ItemID.TINDERBOX));
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON)).thenReturn(2);
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_POWDER)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_TAMP)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_AMMO)).thenReturn(0);
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_CLEAN)).thenReturn(1);
		}

		private void cleanCabinCannon()
		{
			visitMidCheckpoint(Stop.CFV_CLEAN);
			assertEquals(1, quantity(ItemID.FEVER_CANNON_PROD));
			when(client.client.getVarbitValue(VarbitID.FEVER_CANNON_CLEAN)).thenReturn(0);
		}

		private void cabinStage(int stage, Stop stop)
		{
			when(client.client.getVarpValue(QuestVarPlayer.QUEST_CABIN_FEVER.getId())).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void prepareGraveyardBindingStakes(int crossingFood)
		{
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositExcept(Set.of(ItemID.GRAVEYARD_LOGBOOK_STORMBROW_ENCHANTED, crossingFood, ItemID.BRONZE_AXE));
			withdrawCombatStock(ItemID.KNIFE, 1);
			withdrawCombatStock(ItemID.CHISEL, 1);
			withdrawCombatStock(ItemID.LUNAR_SEAL_OF_PASSAGE, 1);
			int runes = Math.min(21, bankStock.getOrDefault(ItemID.SOULRUNE, 0));
			if (runes > 0) withdrawCombatStock(ItemID.SOULRUNE, runes);
			int missing = 21 - runes;
			int price = graveyardSoulRuneCost(missing);
			if (price > 0) withdrawCombatStock(ItemID.COINS, price);
			client.bankOpen = false;
			client.position = new WorldPoint(2328, 3852, 0); // Arctic pines near the Neitiznot bank.
			assertTrue(client.client.getRealSkillLevel(Skill.WOODCUTTING) >= 56);
			for (int log = 0; log < 7; log++) receiveGhostItem(ItemID.ARCTIC_PINE_LOG);
			visitMidCheckpoint(Stop.GY_CARVE);
			for (int stake = 0; stake < 7; stake++)
			{
				consume(ItemID.ARCTIC_PINE_LOG, 1);
				receiveGhostItem(ItemID.GRAVEYARD_BASIC_STAKE);
			}
			sailFromRellekka();
			if (missing > 0)
			{
				client.position = new WorldPoint(2094, 3922, 0); // Buy the shortfall at Baba Yaga's shop.
				consume(ItemID.COINS, price);
				inventory.merge(ItemID.SOULRUNE, missing, Integer::sum);
				updateBag();
			}
			assertEquals(21, quantity(ItemID.SOULRUNE));
			client.position = Stop.GY_ASTRAL.destination;
			int maxBatch = account.isIronman() ? 2 : 3;
			for (int remaining = 7; remaining > 0;)
			{
				visitMidCheckpoint(Stop.GY_ESSENCE);
				int batch = Math.min(remaining, maxBatch);
				int essence = batch * GraveyardProgress.ESSENCE_PER_STAKE;
				consume(ItemID.SOULRUNE, essence);
				for (int rune = 0; rune < essence; rune++) receiveGhostItem(ItemID.GRAVEYARD_SOUL_ESSENCE);
				assertEquals(batch, midRegionalRoute().graveyard.stakesReadyAtAltar());
				visitMidCheckpoint(Stop.GY_ASTRAL);
				for (int stake = 0; stake < batch; stake++)
				{
					consume(ItemID.GRAVEYARD_BASIC_STAKE, 1);
					consume(ItemID.GRAVEYARD_SOUL_ESSENCE, GraveyardProgress.ESSENCE_PER_STAKE);
					receiveGhostItem(ItemID.GRAVEYARD_INFUSED_STAKE);
				}
				remaining -= batch;
			}
			assertEquals(0, quantity(ItemID.SOULRUNE));
			assertEquals(0, quantity(ItemID.GRAVEYARD_SOUL_ESSENCE));
			visitMidCheckpoint(Stop.GY_ENCHANT);
			for (int stake = 0; stake < 7; stake++)
			{
				consume(ItemID.GRAVEYARD_INFUSED_STAKE, 1);
				receiveGhostItem(ItemID.GRAVEYARD_ENCHANTED_STAKE);
			}
			consume(crossingFood, 2); // Food consumed while observing the enchantment effects.
			updateBag();
			client.position = Stop.GY_SHOW_STAKES.destination;
		}

		private int prepareGraveyardWarband()
		{
			openBankAt(FremennikIslesProgress.NEITIZNOT_BANK);
			depositExcept(Set.of(ItemID.GRAVEYARD_ENCHANTED_STAKE, ItemID.BRONZE_AXE));
			int food = ItemID.SWORDFISH;
			if (bankStock.getOrDefault(food, 0) >= 12) withdrawCombatStock(food, 12);
			else food = prepareCombatFood(12);
			client.bankOpen = false;
			client.position = Stop.GY_WARBAND.destination;
			return food;
		}

		private void plantGraveyardEchoes(int start, int end, int food)
		{
			int[] captains = {VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_1, VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_2,
				VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_3, VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_4,
				VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_5, VarbitID.GRAVEYARD_ECHO_CAPTAIN_DEAD_6};
			int[] stakes = {VarbitID.GRAVEYARD_ECHO_STAKED_1, VarbitID.GRAVEYARD_ECHO_STAKED_2,
				VarbitID.GRAVEYARD_ECHO_STAKED_3, VarbitID.GRAVEYARD_ECHO_STAKED_4,
				VarbitID.GRAVEYARD_ECHO_STAKED_5, VarbitID.GRAVEYARD_ECHO_STAKED_6};
			for (int echo = start; echo < end; echo++)
			{
				var stop = GraveyardProgress.ECHOES.get(echo);
				visitMidCheckpoint(stop);
				consume(food, 1);
				updateBag();
				when(client.client.getVarbitValue(captains[echo])).thenReturn(1);
				assertMidCheckpoint(stop); // Defeating the captain alone does not mark this stake as planted.
				consume(ItemID.GRAVEYARD_ENCHANTED_STAKE, 1);
				updateBag();
				when(client.client.getVarbitValue(stakes[echo])).thenReturn(1);
			}
		}

		private void advanceGraveyard(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void advanceFallenGrace(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.FFG)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void prepareReefAmmunition()
		{
			assertTrue(wearing(ItemID.XBOWS_CROSSBOW_RUNITE));
			assertTrue(client.client.getRealSkillLevel(Skill.RANGED) >= 61);
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 55);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 53);
			assertTrue(client.client.getRealSkillLevel(Skill.FLETCHING) >= 54);
			int required = 240;
			openBankAt(ConchProgress.CONCH_BANK);
			depositExcept(Set.of(ItemID.BIG_NET, ItemID.BASS, ItemID.TINDERBOX, ItemID.BRONZE_AXE, ItemID.RUNE_AXE));
			withdrawCombatStock(pickaxe, 1);
			withdrawCombatStock(ItemID.HAMMER, 1);
			int bankedBolts = Math.min(required, bankStock.getOrDefault(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL, 0));
			if (bankedBolts > 0) withdrawCombatStock(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL, bankedBolts);
			int barsNeeded = (required - bankedBolts + 9) / 10;
			int bankedBars = Math.min(Math.min(barsNeeded, freeSlots() - 2), bankStock.getOrDefault(ItemID.MITHRIL_BAR, 0));
			if (bankedBars > 0) withdrawCombatStock(ItemID.MITHRIL_BAR, bankedBars);
			int feathers = barsNeeded * 10;
			int bankedFeathers = Math.min(feathers, bankStock.getOrDefault(ItemID.FEATHER, 0));
			if (bankedFeathers > 0) withdrawCombatStock(ItemID.FEATHER, bankedFeathers);
			int packs = (feathers - bankedFeathers + 99) / 100;
			if (packs > 0)
			{
				int price = 200 * packs + 2 * packs * (packs - 1);
				withdrawCombatStock(ItemID.COINS, price);
				client.position = Stop.TT_KRILL_STALL.destination;
				consume(ItemID.COINS, price);
				inventory.merge(ItemID.FEATHER, packs * 100, Integer::sum);
				updateBag();
			}
			client.bankOpen = false;
			// Smelt and smith at the Summer Shore workshop. Mine shortages from the nearby Northern Conch coal and mithril rocks.
			for (int bar = 0; bar < barsNeeded; bar++)
			{
				if (quantity(ItemID.MITHRIL_BAR) == 0) smeltConchMithrilBar();
				consume(ItemID.MITHRIL_BAR, 1);
				inventory.merge(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_UNFEATHERED, 10, Integer::sum);
				client.xp.put(Skill.SMITHING, client.observedXp(Skill.SMITHING) + 50);
				consume(ItemID.FEATHER, 10);
				consume(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_UNFEATHERED, 10);
				inventory.merge(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL, 10, Integer::sum);
				client.xp.put(Skill.FLETCHING, client.observedXp(Skill.FLETCHING) + 50);
				updateBag();
			}
			int ammunition = quantity(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL);
			assertTrue(ammunition >= required);
			consume(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL, ammunition);
			for (int slot = 0; slot < client.worn.length; slot++)
			{
				var stack = client.worn[slot];
				if (stack.getId() != ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE) continue;
				inventory.merge(stack.getId(), stack.getQuantity(), Integer::sum);
				client.worn[slot] = new Item(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL, ammunition);
			}
			assertTrue(wearing(ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL));
			updateBag();
		}

		private void fireReefBolts(int ammunition, int amount)
		{
			for (int slot = 0; slot < client.worn.length; slot++)
			{
				var stack = client.worn[slot];
				if (stack.getId() != ammunition) continue;
				assertTrue(stack.getQuantity() > amount);
				client.worn[slot] = new Item(stack.getId(), stack.getQuantity() - amount);
				return;
			}
			fail("The fight needs equipped crossbow ammunition");
		}

		private void observeReefActor(int npcId)
		{
			var world = mock(WorldView.class);
			var actor = mock(NPC.class);
			when(actor.getId()).thenReturn(npcId);
			IndexedObjectSet<NPC> npcs = mock(IndexedObjectSet.class);
			when(npcs.iterator()).thenAnswer(call -> (npcId == 0 ? List.<NPC>of() : List.of(actor)).iterator());
			doReturn(npcs).when(world).npcs();
			when(client.client.getLocalPlayer().getWorldView()).thenReturn(world);
		}

		private void advanceRedReef(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.TRR)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void smeltConchMithrilBar()
		{
			assertTrue(ItemCollections.PICKAXES.getItems().stream().anyMatch(item -> quantity(item) > 0));
			assertTrue(client.client.getRealSkillLevel(Skill.MINING) >= 55);
			assertTrue(client.client.getRealSkillLevel(Skill.SMITHING) >= 50);
			assertTrue(freeSlots() >= 5);
			receiveGhostItem(ItemID.MITHRIL_ORE);
			for (int coal = 0; coal < 4; coal++) receiveGhostItem(ItemID.COAL);
			client.xp.put(Skill.MINING, client.observedXp(Skill.MINING) + 280);
			consume(ItemID.MITHRIL_ORE, 1);
			consume(ItemID.COAL, 4);
			receiveGhostItem(ItemID.MITHRIL_BAR);
			client.xp.put(Skill.SMITHING, client.observedXp(Skill.SMITHING) + 30);
		}

		private void cookConchCombatFood(int meals)
		{
			assertEquals(1, quantity(ItemID.BIG_NET)); // The reusable net came from Crab Quest.
			assertEquals(1, quantity(ItemID.TINDERBOX));
			assertTrue(quantity(ItemID.BRONZE_AXE) + quantity(ItemID.RUNE_AXE) > 0);
			assertTrue(client.client.getRealSkillLevel(Skill.FISHING) >= 46);
			assertTrue(client.client.getRealSkillLevel(Skill.COOKING) >= 43);
			client.position = ConchProgress.CONCH; // Big net fishing spots on the southern shore.
			for (int catchIndex = 0; catchIndex < meals; catchIndex++) receiveGhostItem(ItemID.RAW_BASS);
			receiveGhostItem(ItemID.LOGS);
			consume(ItemID.LOGS, 1);
			for (int meal = 0; meal < meals; meal++)
			{
				consume(ItemID.RAW_BASS, 1);
				receiveGhostItem(ItemID.BASS);
			}
		}

		private void repairTheConchTown()
		{
			var outstanding = new ArrayList<>(TroubledTortugansReplayTest.REPAIRS);
			int[] gathered = new int[3];
			for (int action = 0; action < 24 && !outstanding.isEmpty(); action++)
			{
				var next = midRegionalRoute().conch.tortugans().get(0);
				var source = TroubledTortugansReplayTest.MATERIALS.stream().filter(item -> item.stop == next).findFirst();
				visitMidCheckpoint(next);
				if (source.isPresent())
				{
					var material = source.get();
					assertEquals(material.site, material.stop.destination);
					int amount = packFor(next).entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
						&& entry.getItemId() == material.id).mapToInt(TripSupplies.Entry::getQuantity).sum();
					assertTrue(amount > 0 && amount <= freeSlots());
					if (material.id == ItemID.JATOBA_LOGS)
						assertTrue(quantity(ItemID.BRONZE_AXE) + quantity(ItemID.RUNE_AXE) > 0);
					for (int item = 0; item < amount; item++) receiveGhostItem(material.id);
					gathered[TroubledTortugansReplayTest.MATERIALS.indexOf(material)] += amount;
					continue;
				}
				var repair = outstanding.stream().filter(work -> work.stop == next).findFirst().orElseThrow();
				assertTrue(quantity(ItemID.HAMMER) == 1 && quantity(ItemID.POH_SAW) == 1);
				if (repair.shells > 0) consume(ItemID.SEA_SHELL, repair.shells);
				if (repair.scutes > 0) consume(ItemID.TORTUGAN_SCUTE, repair.scutes);
				consume(ItemID.JATOBA_LOGS, repair.logs);
				updateBag();
				when(client.client.getVarbitValue(repair.flag)).thenReturn(2);
				client.xp.put(Skill.CONSTRUCTION, client.observedXp(Skill.CONSTRUCTION) + 80);
				outstanding.remove(repair);
			}
			assertTrue(outstanding.isEmpty());
			assertArrayEquals(new int[]{6, 6, 10}, gathered);
		}

		private void advanceConchVoyage(Stop stop)
		{
			assertMidCheckpoint(stop);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(1);
			visitMidCheckpoint(stop);
			assertMidCheckpoint(stop);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(0);
		}

		private void advanceTortugans(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.TT)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void advanceCurrentAffairs(int stage, Stop stop)
		{
			when(client.client.getVarbitValue(VarbitID.CURRENT_AFFAIRS)).thenReturn(stage);
			visitMidCheckpoint(stop);
		}

		private void observeCurrentDuck(int npcId)
		{
			var world = mock(WorldView.class);
			var duck = mock(NPC.class);
			IndexedObjectSet<NPC> npcs = mock(IndexedObjectSet.class);
			when(duck.getId()).thenReturn(npcId);
			when(duck.getWorldLocation()).thenReturn(client.position);
			when(npcs.iterator()).thenAnswer(call -> List.of(duck).iterator());
			doReturn(npcs).when(world).npcs();
			when(client.client.getTopLevelWorldView()).thenReturn(world);
		}

		private void setSailingBoat(boolean boarded, Port dock)
		{
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT)).thenReturn(boarded ? 1 : 0);
			when(client.client.getVarbitValue(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK)).thenReturn(dock.getId());
		}

		private void setHeldLooty(boolean carrying)
		{
			when(client.client.getVarbitValue(VarbitID.SAILING_CARRYING_CARGO)).thenReturn(carrying ? 1 : 0);
			client.worn = carrying ? new Item[]{new Item(ItemID.PRYING_TIMES_CARGO_CRATE, 1)} : new Item[0];
		}

		private void visitMidCheckpoint(Stop expected)
		{
			assertMidCheckpoint(expected);
			if (expected.destination != null && !RegionalRoute.inventoryAction(expected)) client.position = expected.destination;
		}

		private void assertMidCheckpoint(Stop expected)
		{
			var plan = midRegionalRoute().extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of());
			assertEquals(expected, plan.chains.stream().flatMap(List::stream)
				.filter(stop -> stop.quest == expected.quest).findFirst().orElse(null),
				() -> "Expected " + expected + " at " + client.position + " with blockers " + plan.blocked.get(expected));
		}

		private void consume(int item, int amount)
		{
			assertTrue(quantity(item) >= amount, () -> "Missing consumable " + item);
			inventory.compute(item, (id, held) -> held == amount ? null : held - amount);
		}

		private boolean wearing(int item)
		{
			return Arrays.stream(client.worn).anyMatch(stack -> stack.getId() == item && stack.getQuantity() > 0);
		}

		private void depositExcept(Set<Integer> kept)
		{
			assertTrue(client.bankOpen);
			for (var entry : Map.copyOf(inventory).entrySet())
			{
				if (kept.contains(entry.getKey())) continue;
				bankStock.merge(entry.getKey(), entry.getValue(), Integer::sum);
				inventory.remove(entry.getKey());
			}
			updateBag();
			observeBank();
		}

		private void depositWornEquipment()
		{
			assertTrue(client.bankOpen);
			for (var item : client.worn) bankStock.merge(item.getId(), item.getQuantity(), Integer::sum);
			client.worn = new Item[0];
			observeBank();
		}

		private void withdrawCombatStock(int item, int count)
		{
			assertTrue(client.bankOpen);
			assertTrue(bankStock.getOrDefault(item, 0) >= count,
				() -> "Need " + count + " of banked item " + item + ", have " + bankStock.getOrDefault(item, 0));
			bankStock.compute(item, (id, amount) -> amount == count ? null : amount - count);
			inventory.merge(item, count, Integer::sum);
			updateBag();
			observeBank();
		}

		private CheckpointPlanner.TravelAccess observedTravel()
		{
			var region = new RegionalRoute(client.client, snapshots(), client.position);
			return CheckpointPlanner.observeTravel(null, null, region, false).project(Set.of(), true);
		}

		private void updateBag()
		{
			var slots = new ArrayList<Item>();
			for (var entry : inventory.entrySet())
			{
				if (entry.getKey() == nails || entry.getKey() == ItemID.NAILS || entry.getKey() == ItemID.NAILS_BRONZE
					|| MIRROR_NOTES.containsValue(entry.getKey())
					|| ItemCollections.DARTS.getItems().contains(entry.getKey())
					|| ItemCollections.THROWING_KNIVES.getItems().contains(entry.getKey())
					|| ItemCollections.THROWING_AXES.getItems().contains(entry.getKey())
					|| List.of(ItemID.COINS, ItemID.SAWMILL_COUPON_OAK, ItemID.SWAMPPASTE, ItemID.FEVER_TACK, ItemID.BRAIN_INV_SKULL_STAPLE, ItemID.ASTRALRUNE, ItemID.AIRRUNE,
					ItemID.EARTHRUNE, ItemID.CHAOSRUNE, ItemID.FIRERUNE, ItemID.BLOODRUNE, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, ItemID.DTTD_BONE_CROSSBOW_BOLT,
					ItemID.SLAYER_BROAD_BOLT, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED,
					ItemID.FEATHER, ItemID.BRONZE_ARROW, ItemID.ICE_ARROW, ItemID.OGRE_ARROW, ItemID.WATERRUNE, ItemID.DEATHRUNE, ItemID.SOULRUNE,
						ItemID.BODYRUNE, ItemID.NATURERUNE, ItemID.LAWRUNE, ItemID.MINDRUNE, ItemID.COSMICRUNE,
					ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL, ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_UNFEATHERED, ItemID.SOTE_MIRROR,
					ItemID.SOTE_EXPLOSIVE_POTION)
					.contains(entry.getKey()))
					slots.add(new Item(entry.getKey(), entry.getValue()));
				else for (int i = 0; i < entry.getValue(); i++) slots.add(new Item(entry.getKey(), 1));
			}
			assertTrue(slots.size() <= 28);
			client.bag = slots.toArray(new Item[0]);
		}
	}
}
