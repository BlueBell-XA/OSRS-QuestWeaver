package com.questweaver.planner;

import com.questhelper.managers.QuestManager;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.SEA_SLUG;
import static com.questhelper.questinfo.QuestHelperQuest.DRAGON_SLAYER_II;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SkillGapReplayTest
{
	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = QuestLampPlan.Reward.class, names = {"ERNEST", "ROMEO"})
	void freeQuestLampSuggestsMiningButWaitsForTheObservedReward(QuestLampPlan.Reward lamp) throws Exception
	{
		var game = new Scenario(AccountType.NORMAL, directory);
		var sword = QuestHelperQuest.THE_KNIGHTS_SWORD;
		when(game.client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(game.client.getVarpValue(QuestVarPlayer.QUEST_THE_KNIGHTS_SWORD.getId())).thenReturn(6);
		game.questStates.put(sword, 0);
		game.position = new WorldPoint(2999, 3145, 0);
		int beforeMining = Experience.getXpForLevel(10) - 300;
		game.xp.put(Skill.MINING, beforeMining);
		game.assertSkillGap(sword, Skill.MINING, 10, 300);

		game.bag = new Item[]{new Item(lamp.itemId, 1)};
		var projected = game.observe();
		assertEquals(1, projected.getLampRecommendations().size());
		var recommendation = projected.getLampRecommendations().get(0);
		assertEquals(lamp, recommendation.getReward());
		assertEquals(Skill.MINING, recommendation.getTarget().getSkill());
		assertEquals(0, recommendation.getRemainingXp());
		assertTrue(game.controller.inGameAdvice().contains(recommendation.instruction()));
		assertTrue(projected.getRoute().stream().anyMatch(row -> row.getQuest() == sword
			&& row.getState() == TripPresentation.RouteState.LOCKED));

		game.bag = new Item[]{new Item(ItemID.BRONZE_PICKAXE, 1)};
		game.xp.put(Skill.MINING, beforeMining + 500);
		var eligible = game.observe();
		assertEquals(sword, eligible.getCurrent().getQuest());
		assertTrue(eligible.getLampRecommendations().isEmpty());
	}

	@Test
	void recommendsOneLegendsQuestRewardAndUsesObservedXpForTheNextChoice() throws Exception
	{
		var game = new Scenario(AccountType.NORMAL, directory);
		var legends = QuestHelperQuest.LEGENDS_QUEST;
		game.questStates.put(legends, 0);
		game.questStates.put(DRAGON_SLAYER_II, 1);
		game.position = Stop.LG_TRAIN.destination;
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(200);
		int target = Experience.getXpForLevel(75);
		game.xp.put(Skill.MAGIC, target - 42_000);
		int progress = QuestVarPlayer.QUEST_LEGENDS_QUEST.getId();
		when(game.client.getVarpValue(progress)).thenReturn(45);
		assertTrue(game.observe().getLampRecommendations().isEmpty());

		when(game.client.getVarpValue(progress)).thenReturn(50);
		var trip = game.observe();
		assertEquals(4, trip.getRewards().getReady().get(0).count());
		var choices = trip.getLampRecommendations();
		assertEquals(1, choices.size());
		assertEquals(QuestLampPlan.Reward.LEGENDS, choices.get(0).getReward());
		assertEquals(Skill.MAGIC, choices.get(0).getTarget().getSkill());
		assertEquals(12_000, choices.get(0).getRemainingXp());
		assertTrue(game.controller.inGameAdvice().stream().anyMatch(line -> line.contains("30,000 Magic XP")));

		when(game.client.getVarpValue(progress)).thenReturn(55);
		assertEquals(12_000, game.observe().getLampRecommendations().get(0).getRemainingXp());
		game.xp.merge(Skill.MAGIC, 30_000, Integer::sum);
		assertEquals(0, game.observe().getLampRecommendations().get(0).getRemainingXp());
		assertEquals(3, game.observe().getRewards().getReady().get(0).count());
		when(game.client.getVarpValue(progress)).thenReturn(65);
		assertEquals(1, game.observe().getRewards().getReady().get(0).count());
		when(game.client.getVarpValue(progress)).thenReturn(70);
		assertTrue(game.observe().getLampRecommendations().isEmpty());
	}

	@Test
	void recommendsCarriedDreamyLampAndWaitsForObservedXpBeforeDragonSlayerTwo() throws Exception
	{
		var game = new Scenario(AccountType.IRONMAN, directory);
		game.questStates.put(DRAGON_SLAYER_II, 1);
		game.position = new WorldPoint(2099, 3920, 0);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(200);
		when(game.client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(0);
		int beforeMagic = Experience.getXpForLevel(75) - 8_000;
		game.xp.put(Skill.MAGIC, beforeMagic);

		var lamp = new Item(ItemID.DREAM_LANTERN, 1);
		game.bankOpen = true;
		game.bank = new Item[]{lamp};
		assertTrue(game.observe().getLampRecommendations().isEmpty());

		game.bankOpen = false;
		game.bank = new Item[0];
		game.bag = new Item[]{lamp};
		var projected = game.observe();
		assertEquals(1, projected.getLampRecommendations().size());
		var recommendation = projected.getLampRecommendations().get(0);
		assertEquals(QuestLampPlan.Reward.DREAM, recommendation.getReward());
		assertEquals(Skill.MAGIC, recommendation.getTarget().getSkill());
		assertEquals(0, recommendation.getRemainingXp());
		assertEquals(recommendation.instruction(), projected.getCurrent().getInstruction());
		assertTrue(game.controller.inGameAdvice().contains(recommendation.instruction()));
		assertTrue(projected.getRoute().stream().anyMatch(row -> row.getQuest() == DRAGON_SLAYER_II
			&& row.getState() == TripPresentation.RouteState.LOCKED));

		game.bag = new Item[0];
		when(game.client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
		game.assertSkillGap(DRAGON_SLAYER_II, Skill.MAGIC, 75, 8_000);
		game.xp.merge(Skill.MAGIC, 15_000, Integer::sum);
		var eligible = game.observe();
		assertEquals(DRAGON_SLAYER_II, eligible.getCurrent().getQuest());
		assertTrue(eligible.getLampRecommendations().isEmpty());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void countsOnlyObservedKingdomLampsAndRechecksTheGapAfterUse(AccountType account) throws Exception
	{
		var game = new Scenario(account, directory);
		game.questStates.put(DRAGON_SLAYER_II, 1);
		game.questStates.put(QuestHelperQuest.A_KINGDOM_DIVIDED, 2);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(200);
		game.position = new WorldPoint(2099, 3920, 0);
		int target = Experience.getXpForLevel(75);
		game.xp.put(Skill.MAGIC, target - 18_000);
		var kingdom = new Item(ItemID.AKD_LAMP, 1);
		var formerAlliance = new Item(ItemID.ARCHITECTURAL_ALLIANCE_LAMP, 1);
		assertTrue(game.observe().getLampRecommendations().isEmpty());

		game.bag = new Item[]{kingdom};
		game.xp.put(Skill.MAGIC, Experience.getXpForLevel(40) - 1);
		assertTrue(game.observe().getLampRecommendations().isEmpty());
		game.xp.put(Skill.MAGIC, target - 18_000);
		var one = game.observe().getLampRecommendations();
		assertEquals(1, one.size());
		assertEquals(8_000, one.get(0).getRemainingXp());
		assertEquals(QuestLampPlan.Reward.KINGDOM, one.get(0).getReward());
		assertEquals(Skill.MAGIC, one.get(0).getTarget().getSkill());
		game.bag = new Item[]{kingdom, formerAlliance};
		var two = game.observe().getLampRecommendations();
		assertEquals(2, two.size());
		assertEquals(0, two.get(1).getRemainingXp());
		assertEquals(target - 18_000, game.observedXp(Skill.MAGIC));
		assertTrue(game.controller.inGameAdvice().stream().anyMatch(line -> line.contains("10,000 Magic XP")));

		game.bag = new Item[]{formerAlliance};
		game.xp.merge(Skill.MAGIC, 10_000, Integer::sum);
		assertEquals(1, game.observe().getLampRecommendations().size());
		game.bag = new Item[0];
		game.assertSkillGap(DRAGON_SLAYER_II, Skill.MAGIC, 75, 8_000);
		game.xp.merge(Skill.MAGIC, 10_000, Integer::sum);
		assertTrue(game.observe().getLampRecommendations().isEmpty());
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void finalDawnLampProjectsAnEligibleGateUntilTheXpIsObserved(AccountType account) throws Exception
	{
		var game = new Scenario(account, directory);
		game.questStates.put(DRAGON_SLAYER_II, 1);
		game.questStates.put(QuestHelperQuest.THE_FINAL_DAWN, 2);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(200);
		game.position = new WorldPoint(2099, 3920, 0);
		int targetXp = Experience.getXpForLevel(75);
		int startingXp = targetXp - 50_000;
		game.xp.put(Skill.MAGIC, startingXp);
		assertTrue(game.observe().getLampRecommendations().isEmpty());

		game.bag = new Item[]{new Item(ItemID.VMQ4_REWARD_LAMP, 1)};
		game.xp.put(Skill.MAGIC, Experience.getXpForLevel(40) - 1);
		assertTrue(game.observe().getLampRecommendations().isEmpty());
		game.xp.put(Skill.MAGIC, startingXp);
		var projected = game.observe();
		assertEquals(1, projected.getLampRecommendations().size());
		var recommendation = projected.getLampRecommendations().get(0);
		assertEquals(QuestLampPlan.Reward.DAWN, recommendation.getReward());
		assertEquals(Skill.MAGIC, recommendation.getTarget().getSkill());
		assertEquals(0, recommendation.getRemainingXp());
		assertEquals(startingXp, game.observedXp(Skill.MAGIC));
		assertTrue(projected.getRoute().stream().anyMatch(row -> row.getQuest() == DRAGON_SLAYER_II
			&& row.getState() == TripPresentation.RouteState.LOCKED));

		game.bag = new Item[0];
		game.assertSkillGap(DRAGON_SLAYER_II, Skill.MAGIC, 75, 50_000);
		game.xp.merge(Skill.MAGIC, 55_000, Integer::sum);
		var confirmed = game.observe();
		assertEquals(DRAGON_SLAYER_II, confirmed.getCurrent().getQuest());
		assertTrue(confirmed.getLampRecommendations().isEmpty());
	}

	@Test
	void staysWithTheMoonGuideUntilTheObservedHandInThenShowsTheExit() throws Exception
	{
		var game = new Scenario(AccountType.NORMAL, directory);
		game.position = new WorldPoint(1440, 9639, 1);
		game.questStates.put(QuestHelperQuest.PERILOUS_MOON, 0);
		game.questStates.put(QuestHelperQuest.THE_HEART_OF_DARKNESS, 1);
		when(game.client.getVarbitValue(VarbitID.PMOON_QUEST)).thenReturn(17);
		game.bag = new Item[]{new Item(ItemID.INFUSED_WATER_TALISMAN, 1), new Item(ItemID.INFUSED_EARTH_TALISMAN, 1)};
		assertEquals(QuestHelperQuest.PERILOUS_MOON, game.observe().getCurrent().getQuest());
		assertFalse(game.controller.inGameAdvice().contains("Neypotzli south exit"));

		game.questStates.put(QuestHelperQuest.PERILOUS_MOON, 2);
		game.bag = new Item[0];
		assertEquals(QuestHelperQuest.THE_HEART_OF_DARKNESS, game.observe().getCurrent().getQuest());
		assertTrue(game.controller.inGameAdvice().contains("Neypotzli south exit"));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void graveyardLampsFollowEligibleQuestGapsAndRecalculateAfterObservedXp(AccountType account) throws Exception
	{
		var game = new Scenario(account, directory);
		var defenceQuest = QuestHelperQuest.KINGS_RANSOM;
		var graveyard = QuestHelperQuest.THE_GRAVEYARD;
		game.questStates.put(defenceQuest, 1);
		game.questStates.put(DRAGON_SLAYER_II, 1);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(200);
		when(game.client.getVarbitValue(VarbitID.GRAVEYARD)).thenReturn(66);
		game.xp.put(Skill.DEFENCE, Experience.getXpForLevel(65) - 72_000);
		game.xp.put(Skill.HITPOINTS, Experience.getXpForLevel(50) - 60_000);
		if (account.isIronman())
		{
			var preferences = new TripPreferences();
			preferences.preferredRewardSkills = Set.of(Skill.HITPOINTS);
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)).save("quest-replay-profile", preferences);
		}

		var unclaimed = game.observe();
		assertTrue(unclaimed.getLampRecommendations().isEmpty());
		assertTrue(unclaimed.getRoute().stream().anyMatch(row -> row.getQuest() == graveyard && row.getTitle().equals(Stop.GY_CLAIM.title)));

		var lamp = new Item(ItemID.GRAVEYARD_REWARD_LAMP, 1);
		game.bag = new Item[]{lamp, lamp};
		var forecast = game.observe();
		// Dragon Slayer II is 60,000 XP away and King's Ransom 72,000, so Hitpoints comes first with or without the star.
		var first = Skill.HITPOINTS;
		var second = Skill.DEFENCE;
		var firstQuest = DRAGON_SLAYER_II;
		var secondQuest = defenceQuest;
		assertEquals(2, forecast.getLampRecommendations().size());
		assertEquals(first, forecast.getLampRecommendations().get(0).getTarget().getSkill());
		assertEquals(second, forecast.getLampRecommendations().get(1).getTarget().getSkill());
		assertTrue(forecast.getLampRecommendations().stream().allMatch(choice ->
			choice.getReward() == QuestLampPlan.Reward.GRAVEYARD && choice.getRemainingXp() == 0));
		assertEquals(forecast.getLampRecommendations().get(0).instruction(), forecast.getCurrent().getInstruction());
		assertTrue(forecast.getRoute().stream().anyMatch(row -> row.getQuest() == firstQuest
			&& row.getState() == TripPresentation.RouteState.LOCKED));

		when(game.client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS)).thenReturn(1);
		game.bag = new Item[]{lamp};
		var beforeAward = game.observe();
		assertEquals(1, beforeAward.getLampRecommendations().size());
		assertTrue(beforeAward.getRoute().stream().anyMatch(row -> row.getQuest() == firstQuest
			&& row.getState() == TripPresentation.RouteState.LOCKED));

		game.xp.merge(first, 75_000, Integer::sum);
		var afterAward = game.observe();
		assertEquals(second, afterAward.getLampRecommendations().get(0).getTarget().getSkill());
		assertTrue(afterAward.getRoute().stream().noneMatch(row -> row.getQuest() == firstQuest
			&& row.getState() == TripPresentation.RouteState.LOCKED));
		assertTrue(afterAward.getRoute().stream().anyMatch(row -> row.getQuest() == secondQuest
			&& row.getState() == TripPresentation.RouteState.LOCKED));

		game.xp.merge(second, 75_000, Integer::sum);
		when(game.client.getVarbitValue(VarbitID.GRAVEYARD_REWARD_LAMPS)).thenReturn(2);
		game.bag = new Item[0];
		var completed = game.observe();
		assertTrue(completed.getLampRecommendations().isEmpty());
		assertTrue(completed.getRoute().stream().noneMatch(row -> row.getQuest() == secondQuest
			&& row.getState() == TripPresentation.RouteState.LOCKED));
	}

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void seaSlugResumesAtTheTorchAfterObservedFiremakingXp(AccountType account) throws Exception
	{
		var game = new Scenario(account, directory);
		int[] stage = {6};
		when(game.client.getVarpValue(QuestVarPlayer.QUEST_SEA_SLUG.getId())).thenAnswer(call -> stage[0]);
		game.questStates.put(SEA_SLUG, 0);
		int beforeFiremaking = Experience.getXpForLevel(30) - 60;
		int beforeFishing = Experience.getXpForLevel(10);
		game.xp.put(Skill.FIREMAKING, beforeFiremaking);
		game.xp.put(Skill.FISHING, beforeFishing);
		var torch = new Item(ItemID.TORCH_UNLIT, 1);
		var sticks = new Item(ItemID.DRY_STICKS, 1);
		var tinderbox = new Item(ItemID.TINDERBOX, 1);
		game.bag = new Item[]{torch, sticks, tinderbox};

		game.position = new WorldPoint(2765, 3289, 1);
		game.assertSkillGap(SEA_SLUG, Skill.FIREMAKING, 30, 60);
		assertTrue(game.controller.inGameAdvice().stream().anyMatch(line -> line.contains("60 XP")));
		game.bag = new Item[]{torch, sticks, tinderbox, new Item(ItemID.CLUEQUEST_LAMP, 1)};
		var projected = game.observe();
		assertNull(projected.getCurrent());
		assertEquals(Skill.FIREMAKING, projected.getLampRecommendations().get(0).getTarget().getSkill());
		assertEquals(beforeFiremaking, game.observedXp(Skill.FIREMAKING));

		var witchavenDock = new WorldPoint(2717, 3303, 0);
		game.position = new WorldPoint(3095, 3246, 0);
		game.bag = new Item[]{torch, sticks, tinderbox};
		game.xp.merge(Skill.FIREMAKING, 300, Integer::sum);
		var available = seaStop(game, Stop.SEA_SAIL);
		assertTrue(available.getLampRecommendations().isEmpty());
		assertEquals("Witchaven landing", available.getCurrent().getLocation());
		assertTrue(available.getCurrent().getInstruction().contains("Holgart to take you to the Fishing Platform"));
		game.position = witchavenDock;
		seaStop(game, Stop.SEA_SAIL);
		game.position = new WorldPoint(2781, 3274, 0);
		var light = seaStop(game, Stop.SEA_LIGHT);
		assertEquals(1, packedQuantity(light, TripSupplies.Action.KEEP, ItemID.TORCH_UNLIT));
		assertEquals(1, packedQuantity(light, TripSupplies.Action.KEEP, ItemID.DRY_STICKS));
		game.bag = new Item[]{new Item(ItemID.TORCH_LIT, 1), tinderbox};
		seaStop(game, Stop.SEA_RESCUE_LADDER);
		game.position = new WorldPoint(2784, 3286, 1);
		stage[0] = 7;
		seaStop(game, Stop.SEA_RESCUE);
		stage[0] = 8;
		seaStop(game, Stop.SEA_WALL);
		stage[0] = 9;
		seaStop(game, Stop.SEA_TELL);
		stage[0] = 10;
		game.position = new WorldPoint(2772, 3289, 1);
		seaStop(game, Stop.SEA_CRANE);
		stage[0] = 11;
		seaStop(game, Stop.SEA_RETURN);
		game.position = witchavenDock;
		game.bag = Arrays.copyOf(game.bag, 28);
		Arrays.fill(game.bag, 2, 28, new Item(ItemID.BRONZE_DAGGER, 1));
		assertEquals(1, seaStop(game, Stop.SEA_FINISH).getPacking().getPack().deposit);
		game.bag = Arrays.copyOf(game.bag, 27);
		assertEquals(0, seaStop(game, Stop.SEA_FINISH).getPacking().getPack().deposit);
		assertEquals(beforeFishing, game.observedXp(Skill.FISHING));
		game.bag = Arrays.copyOf(game.bag, 28);
		game.bag[27] = new Item(ItemID.BIGOYSTERPEARLS, 1);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(1);
		game.xp.merge(Skill.FISHING, 7_175, Integer::sum);
		game.questStates.put(SEA_SLUG, 2);
		var complete = game.observe();
		assertNull(complete.getCurrent());
		assertTrue(game.controller.inGameAdvice().isEmpty());
		assertEquals(1, game.client.getVarpValue(VarPlayerID.QP));
		assertEquals(beforeFishing + 7_175, game.observedXp(Skill.FISHING));
	}

	private static TripPresentation seaStop(Scenario game, Stop stop) throws Exception
	{
		var view = game.observe();
		assertEquals(SEA_SLUG, view.getCurrent().getQuest());
		assertTrue(view.getRoute().stream().anyMatch(entry -> entry.getState() == TripPresentation.RouteState.CURRENT
			&& entry.getTitle().equals(stop.title)), () -> "Expected " + stop + ", found " + view.getCurrent());
		return view;
	}

	private static int packedQuantity(TripPresentation plan, TripSupplies.Action action, int item)
	{
		return plan.getPacking().getPack().entries.stream().filter(entry -> entry.getAction() == action
			&& entry.getItemId() == item).mapToInt(TripSupplies.Entry::getQuantity).sum();
	}

	static final class Scenario
	{
		final Client client = mock(Client.class);
		final Map<QuestHelperQuest, Integer> questStates = new EnumMap<>(QuestHelperQuest.class);
		final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		final QuestManager guides = mock(QuestManager.class);
		final ConfigManager config = mock(ConfigManager.class);
		final TripController controller;
		WorldPoint position = new WorldPoint(3201, 3268, 0);
		Item[] bag = new Item[0];
		Item[] bank = new Item[0];
		Item[] worn = new Item[0];
		boolean bankOpen;

		Scenario(AccountType account, Path directory)
		{
			var player = mock(Player.class);
			var item = mock(ItemComposition.class);
			var inventory = mock(ItemContainer.class);
			var bankContainer = mock(ItemContainer.class);
			var equipment = mock(ItemContainer.class);
			var bankWidget = mock(Widget.class);
			when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
			when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
			when(client.getAccountType()).thenReturn(account);
			when(client.getLocalPlayer()).thenReturn(player);
			when(player.getWorldLocation()).thenAnswer(call -> position);
			when(config.getRSProfileKey()).thenReturn("quest-replay-profile");
			when(client.getItemDefinition(anyInt())).thenReturn(item);
			when(item.getNote()).thenReturn(-1);
			when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
			when(client.getItemContainer(InventoryID.WORN)).thenReturn(equipment);
			when(client.getItemContainer(InventoryID.BANK)).thenReturn(bankContainer);
			when(client.getWidget(InterfaceID.Bankmain.ITEMS)).thenReturn(bankWidget);
			when(bankWidget.isHidden()).thenAnswer(call -> !bankOpen);
			when(inventory.getItems()).thenAnswer(call -> bag);
			when(equipment.getItems()).thenAnswer(call -> worn);
			when(bankContainer.getItems()).thenAnswer(call -> bank);
			when(client.getRealSkillLevel(any(Skill.class))).thenAnswer(call -> Experience.getLevelForXp(observedXp(call.getArgument(0))));
			when(client.getBoostedSkillLevel(any(Skill.class))).thenAnswer(call -> Experience.getLevelForXp(observedXp(call.getArgument(0))));
			when(client.getSkillExperience(any(Skill.class))).thenAnswer(call -> observedXp(call.getArgument(0)));
			when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
			when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
			int[] stack = {0};
			when(client.getIntStack()).thenReturn(stack);
			doAnswer(call -> {
				int id = call.getArgument(1, Integer.class);
				stack[0] = questStates.entrySet().stream().filter(quest -> quest.getKey().getId() == id)
					.mapToInt(Map.Entry::getValue).findFirst().orElse(2);
				return null;
			}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
			controller = new TripController(client, mock(ClientThread.class), config, guides,
				new LocalTripStore(Filepath.Unchecked.getRooted(directory)));
		}

		int observedXp(Skill skill)
		{
			return xp.getOrDefault(skill, Experience.getXpForLevel(85));
		}

		void assertSkillGap(QuestHelperQuest quest, Skill skill, int level, int xpNeeded) throws Exception
		{
			var view = observe();
			assertEquals(TripPresentation.Phase.BLOCKED, view.getPhase());
			assertNull(view.getCurrent());
			assertNull(view.getPacking());
			assertTrue(view.getRoute().stream().anyMatch(row -> row.getQuest() == quest
				&& row.getState() == TripPresentation.RouteState.LOCKED
				&& row.getTitle().contains(skill.getName() + " " + level)
				&& row.getTitle().contains(xpNeeded + " XP")), view.getRoute()::toString);
		}

		TripPresentation observe() throws Exception
		{
			var before = Map.copyOf(xp);
			controller.tick(false);
			var snapshot = new AtomicReference<TripPresentation>();
			SwingUtilities.invokeAndWait(() -> snapshot.set(controller.panel().model()));
			assertEquals(before, xp);
			// The simulated state and stubs drive the next observation. Call history has no role across ticks.
			clearInvocations(client);
			return snapshot.get();
		}
	}
}
