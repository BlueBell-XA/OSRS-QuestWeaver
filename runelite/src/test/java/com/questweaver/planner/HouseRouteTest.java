package com.questweaver.planner;

import com.questhelper.managers.QuestManager;
import com.questhelper.questinfo.QuestHelperQuest;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import net.runelite.api.QuestState;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HouseRouteTest
{
	@TempDir Path directory;

	@Test
	void queenStewBudgetUsesBankedStockBeforeReportingTheCashGap()
	{
		var client = mock(Client.class);
		states(client, Map.of(THE_QUEEN_OF_THIEVES, 1));
		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(25);
		var carried = List.of(new TripSupplies.Stack(ItemID.COINS, 2, false));
		var bank = new TripSupplies.Snapshot(carried, List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.COINS, 1, false))), true);
		var prepare = TripSupplies.housePack(bank, QUEEN_START, new HouseRoute(client, QuestState.FINISHED, bank));
		assertEquals("Make another 3 GP.", prepare.coinShortfallAdvice(false));
		assertEquals(List.of("Withdraw 1 coin"), prepare.withdrawals);
		assertTrue(prepare.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.STEW
			&& entry.getAction() == TripSupplies.Action.OBTAIN && entry.getDetail().isEmpty()));

		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(24);
		var buy = TripSupplies.housePack(bank, QUEEN_START, new HouseRoute(client, QuestState.FINISHED, bank));
		assertEquals("Make another 17 GP.", buy.coinShortfallAdvice(false));
		assertTrue(buy.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.STEW
			&& entry.getAction() == TripSupplies.Action.BUY && entry.getDetail().isEmpty()));

		var stocked = new TripSupplies.Snapshot(carried, List.of(), Optional.of(List.of(
			new TripSupplies.Stack(ItemID.STEW, 1, false))), true);
		var withdraw = TripSupplies.housePack(stocked, QUEEN_START, new HouseRoute(client, QuestState.FINISHED, stocked));
		assertEquals("", withdraw.coinShortfallAdvice(false));
		assertEquals(List.of("Withdraw 1 × stew (unnoted)"), withdraw.withdrawals);
	}

	@Test
	void observesEachBaseGateAndPlansTaleAfterBothRequiredCompletions()
	{
		var client = mock(Client.class);
		states(client, Map.of(THE_QUEEN_OF_THIEVES, 1, THE_ASCENT_OF_ARCEUUS, 1, THE_DEPTHS_OF_DESPAIR, 1,
			THE_FORSAKEN_TOWER, 1, TALE_OF_THE_RIGHTEOUS, 1));
		when(client.getRealSkillLevel(Skill.THIEVING)).thenReturn(19);
		when(client.getSkillExperience(Skill.THIEVING)).thenReturn(Experience.getXpForLevel(20) - 300);
		when(client.getBoostedSkillLevel(Skill.THIEVING)).thenReturn(21);
		when(client.getRealSkillLevel(Skill.AGILITY)).thenReturn(18);
		when(client.getRealSkillLevel(Skill.HUNTER)).thenReturn(12);
		when(client.getRealSkillLevel(Skill.STRENGTH)).thenReturn(16);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(8);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(700);

		var houses = new HouseRoute(client, QuestState.NOT_STARTED, null);
		var base = List.of(List.of(KOUREND_FINISH));
		var plan = houses.extend(base, Set.of());
		assertEquals(Set.of(KOUREND_FINISH), plan.requires.get(DEPTHS_START));
		assertEquals(Set.of(KOUREND_FINISH, TOWER_REPORT), plan.requires.get(TALE_START));
		assertEquals("Reach base Thieving 20 (300 XP after scheduled rewards).", plan.blocked.get(QUEEN_START));
		assertTrue(plan.skillGaps.contains(new SkillGap(QUEEN_START, Skill.THIEVING, 20, 300)));
		assertFalse(plan.blocked.containsKey(ASCENT_MORI));
		var route = CheckpointPlanner.plan(plan.chains, TALE_START.destination, null, 0, 0, false, false,
			null, null, null, houses, plan.requires).stops;
		assertEquals(KOUREND_FINISH, route.get(0));
		assertTrue(route.indexOf(TOWER_REPORT) < route.indexOf(TALE_START));
		assertEquals(plan.chains.stream().mapToInt(List::size).sum(), route.size());

		var withoutReward = houses.extend(base, Set.of(TOWER_REPORT));
		assertEquals("Reach base Mining 10 (454 XP after scheduled rewards).", withoutReward.blocked.get(TALE_START));
		assertTrue(withoutReward.skillGaps.contains(new SkillGap(TALE_START, Skill.MINING, 10, 454)));
	}

	@Test
	void resumesSeveralHouseQuestsFromIndependentProgress()
	{
		var client = mock(Client.class);
		states(client, Map.of(THE_QUEEN_OF_THIEVES, 0, THE_DEPTHS_OF_DESPAIR, 0, THE_ASCENT_OF_ARCEUUS, 0,
			THE_FORSAKEN_TOWER, 0, TALE_OF_THE_RIGHTEOUS, 0));
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_THE_QUEEN_OF_THIEVES.getId())).thenReturn(11);
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_THE_DEPTHS_OF_DESPAIR.getId())).thenReturn(8);
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_THE_ASCENT_OF_ARCEUUS.getId())).thenReturn(11);
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_THE_FORSAKEN_TOWER.getId())).thenReturn(8);
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_TALE_OF_THE_RIGHTEOUS.getId())).thenReturn(15);
		var items = snapshot(List.of(new TripSupplies.Stack(ItemID.LOVAQUEST_HAMMER, 1, false)));
		var houses = new HouseRoute(client, QuestState.FINISHED, items);
		var plan = houses.extend(List.of(), Set.of());
		assertEquals(List.of(QUEEN_HAND_IN, DEPTHS_CAVE, ASCENT_TRACK, TOWER_HAMMER, TALE_SEARCH),
			plan.chains.stream().map(chain -> chain.get(0)).collect(java.util.stream.Collectors.toList()));
		assertEquals(DEPTHS_CAVE, houses.interiorStop(new WorldPoint(1690, 9750, 0), plan.chains));
		assertTrue(TripSupplies.housePack(items, QUEEN_HAND_IN, houses).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.PISCQUEST_DOCUMENTS));
	}

	@Test
	void waitsForLiveMiningThenUsesTheConfirmedFreeCartAndReturnsToTheGuide() throws Exception
	{
		var client = mock(Client.class);
		var config = mock(ConfigManager.class);
		var player = mock(Player.class);
		var inventory = mock(ItemContainer.class);
		var definition = mock(ItemComposition.class);
		var manager = mock(QuestManager.class);
		var status = new HashMap<QuestHelperQuest, Integer>();
		status.put(THE_FORSAKEN_TOWER, 0);
		status.put(TALE_OF_THE_RIGHTEOUS, 1);
		states(client, status);

		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getAccountType()).thenReturn(AccountType.IRONMAN);
		when(config.getRSProfileKey()).thenReturn("houses-iron");
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
		when(player.getWorldLocation()).thenReturn(TOWER_REPORT.destination);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		when(client.getItemDefinition(anyInt())).thenReturn(definition);
		when(definition.getNote()).thenReturn(-1);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.ROPE, 1), new Item(ItemID.STEEL_PICKAXE, 1)});
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_THE_FORSAKEN_TOWER.getId())).thenReturn(10);
		when(client.getRealSkillLevel(Skill.STRENGTH)).thenReturn(16);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(8);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(700);
		var controller = new TripController(client, mock(ClientThread.class), config, manager,
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)));
		controller.tick(false);
		assertEquals(THE_FORSAKEN_TOWER, view(controller).getCurrent().getQuest());
		assertTrue(view(controller).getRoute().stream().anyMatch(row -> row.getTitle().equals(TALE_START.title)
			&& row.getState() == TripPresentation.RouteState.UPCOMING));

		status.put(THE_FORSAKEN_TOWER, 2);
		controller.tick(false);
		assertEquals(TripPresentation.Phase.BLOCKED, view(controller).getPhase());
		assertTrue(controller.inGameAdvice().get(0).contains("Mining 10"));
		verify(manager, never()).startTripQuest(TALE_OF_THE_RIGHTEOUS.getQuestHelper());

		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(10);
		when(client.getSkillExperience(Skill.MINING)).thenReturn(1200);
		status.put(TALE_OF_THE_RIGHTEOUS, 0);
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_TALE_OF_THE_RIGHTEOUS.getId())).thenReturn(7);
		when(player.getWorldLocation()).thenReturn(new WorldPoint(1590, 3620, 0));
		controller.tick(false);
		assertEquals("Shayzien East minecart station", view(controller).getCurrent().getLocation());
		assertTrue(controller.inGameAdvice().stream().anyMatch(line -> line.contains("free minecart to Mount Quidamortem")));
		verify(manager, never()).startTripQuest(TALE_OF_THE_RIGHTEOUS.getQuestHelper());

		when(player.getWorldLocation()).thenReturn(new WorldPoint(1255, 3548, 0));
		controller.tick(false);
		assertEquals(TALE_EXPEDITION.location, view(controller).getCurrent().getLocation());
		verify(manager).startTripQuest(TALE_OF_THE_RIGHTEOUS.getQuestHelper());
		assertTrue(view(controller).getPacking().getPack().entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.STEEL_PICKAXE && entry.getAction() == TripSupplies.Action.KEEP));
		assertNull(MinecartRoute.freeRide(new WorldPoint(1590, 3620, 0), TALE_EXPEDITION.destination, false));
	}

	@Test
	void ultimateIronmanPackingReservesSpaceWithoutPlanningABankVisit()
	{
		var client = mock(Client.class);
		states(client, Map.of(THE_QUEEN_OF_THIEVES, 0));
		when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_THE_QUEEN_OF_THIEVES.getId())).thenReturn(10);
		var full = java.util.Collections.nCopies(28, new TripSupplies.Stack(ItemID.LOGS, 1, false));
		var unavailable = new TripSupplies.Snapshot(full, List.of(),
			Optional.of(List.of(new TripSupplies.Stack(ItemID.STEW, 1, false))), true, false);
		var houses = new HouseRoute(client, QuestState.FINISHED, unavailable);
		var plan = houses.extend(List.of(), Set.of());
		var pack = TripSupplies.housePack(unavailable, QUEEN_EVIDENCE, houses);
		assertEquals(1, pack.deposit);
		assertFalse(pack.bankConfirmed);
		var route = CheckpointPlanner.plan(plan.chains, QUEEN_EVIDENCE.destination, unavailable, 0, 0,
			false, false, null, null, null, houses, plan.requires);
		assertEquals(0, route.bankVisits);
		assertTrue(route.preparation > 0);
	}

	private static TripSupplies.Snapshot snapshot(List<TripSupplies.Stack> items)
	{
		return new TripSupplies.Snapshot(items, List.of(), Optional.empty(), true);
	}

	private static void states(Client client, Map<QuestHelperQuest, Integer> statuses)
	{
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = statuses.entrySet().stream().filter(entry -> entry.getKey().getId() == id)
				.mapToInt(Map.Entry::getValue).findFirst().orElse(2);
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
	}

	private static TripPresentation view(TripController controller) throws Exception
	{
		var snapshot = new AtomicReference<TripPresentation>();
		SwingUtilities.invokeAndWait(() -> snapshot.set(controller.panel().model()));
		return snapshot.get();
	}
}
