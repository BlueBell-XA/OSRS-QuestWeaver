package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.questinfo.QuestVarbits;
import com.questhelper.questinfo.QuestVarPlayer;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import org.junit.jupiter.api.Test;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MainlandStarterTest
{
	private final Client client = mock(Client.class);
	private final Map<QuestHelperQuest, Integer> states = new EnumMap<>(QuestHelperQuest.class);

	MainlandStarterTest()
	{
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = states.entrySet().stream().filter(entry -> entry.getKey().getId() == id)
				.mapToInt(Map.Entry::getValue).findFirst().orElse(2);
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
	}

	@Test
	void doricUsesOnlyTheMissingUnnotedOresAndAllowsIronFromDwarves()
	{
		states.put(DORICS_QUEST, 1);
		when(client.getRealSkillLevel(Skill.MINING)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.IRON_ORE, 1), stack(ItemID.COPPER_ORE, 2)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.IRON_ORE, 18, true), stack(ItemID.COPPER_ORE, 2),
				stack(ItemID.CLAY, 6))), true);
		var model = new RegionalRoute(client, items, DORIC_DELIVER.destination, false);
		assertEquals(List.of(List.of(DORIC_DELIVER)), model.extend(empty(), Set.of()).chains);
		var pack = TripSupplies.regionalPack(items, DORIC_DELIVER, model);
		assertEquals(List.of("Withdraw 6 × clay (unnoted)", "Withdraw 2 × copper ore (unnoted)"), pack.withdrawals);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
			&& entry.getItemId() == ItemID.IRON_ORE && entry.getQuantity() == 1 && entry.getDetail().contains("dwarves")));
	}

	@Test
	void goblinDiplomacySkipsTheDyedArmourAlreadyHandedInAndUsesBankedDye()
	{
		states.put(GOBLIN_DIPLOMACY, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_GOBLIN_DIPLOMACY.getId())).thenReturn(4);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.GOBLIN_ARMOUR, 1)), List.of(),
			Optional.of(List.of(stack(ItemID.BLUEDYE, 1))), true);
		var model = new RegionalRoute(client, items, GOBLIN_BLUE.destination, false);
		assertEquals(List.of(List.of(GOBLIN_BLUE, GOBLIN_FINISH)), model.extend(empty(), Set.of()).chains);
		assertEquals(List.of("Withdraw 1 × blue dye (unnoted)"),
			TripSupplies.regionalPack(items, GOBLIN_BLUE, model).withdrawals);

		var awayFromBank = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		model = new RegionalRoute(client, awayFromBank, GOBLIN_DYES.destination, false);
		var pack = TripSupplies.regionalPack(awayFromBank, GOBLIN_DYES, model);
		assertEquals(List.of(GOBLIN_DYES, GOBLIN_BLUE, GOBLIN_FINISH), model.extend(empty(), Set.of()).chains.get(0));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOADLEAF && entry.getQuantity() == 2));
		assertFalse(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.REDBERRIES));
	}

	@Test
	void ernestResumesInTheLeverMazeAndAllowsThePlayerToFinishWithTheThreeParts()
	{
		states.put(ERNEST_THE_CHICKEN, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_ERNEST_THE_CHICKEN.getId())).thenReturn(1);
		var basement = new WorldPoint(3100, 9755, 0);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.PRESSURE_GAUGE, 1), stack(ItemID.RUBBER_TUBE, 1)),
			List.of(), Optional.empty(), false);
		var model = new RegionalRoute(client, items, basement, false);
		var plan = model.extend(empty(), Set.of());
		assertEquals(List.of(List.of(ERNEST_OIL, ERNEST_FINISH)), plan.chains);
		assertEquals(ERNEST_OIL, model.interiorStop(plan.chains));

		var allParts = new TripSupplies.Snapshot(List.of(stack(ItemID.PRESSURE_GAUGE, 1), stack(ItemID.RUBBER_TUBE, 1),
			stack(ItemID.OIL_CAN, 1)), List.of(), Optional.empty(), false);
		assertEquals(List.of(List.of(ERNEST_FINISH)),
			new RegionalRoute(client, allParts, basement, false).extend(empty(), Set.of()).chains);
	}

	@Test
	void theNewStarterLampsUseDistinctIdsAndClearIndependently()
	{
		var both = new TripSupplies.Snapshot(List.of(stack(ItemID.ERNEST_CHICKEN_LAMP, 1), stack(ItemID.RANDJ_LAMP, 1)),
			List.of(), Optional.empty(), false);
		var model = new RegionalRoute(client, both, ROMEO_FINISH.destination, false);
		assertEquals(List.of(List.of(ERNEST_LAMP), List.of(ROMEO_LAMP)), model.extend(empty(), Set.of()).chains);
		assertTrue(RegionalRoute.inventoryAction(ERNEST_LAMP));

		var remaining = new TripSupplies.Snapshot(List.of(stack(ItemID.RANDJ_LAMP, 1)), List.of(), Optional.empty(), false);
		assertEquals(List.of(List.of(ROMEO_LAMP)),
			new RegionalRoute(client, remaining, ROMEO_FINISH.destination, false).extend(empty(), Set.of()).chains);
		var olderLamp = new TripSupplies.Snapshot(List.of(stack(ItemID.THOSF_REWARD_LAMP, 1)), List.of(), Optional.empty(), false);
		assertTrue(new RegionalRoute(client, olderLamp, ROMEO_FINISH.destination, false).extend(empty(), Set.of()).chains.isEmpty());
	}

	private static TripSupplies.Stack stack(int id, int quantity)
	{
		return new TripSupplies.Stack(id, quantity, false);
	}

	private static HouseRoute.Plan empty()
	{
		return new HouseRoute.Plan(List.of(), Map.of(), Map.of());
	}
}
