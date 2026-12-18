package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static org.junit.jupiter.api.Assertions.*;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Experience;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import org.junit.jupiter.api.Test;

class PlannerTest
{
	@Test
	void ordersAnActualWeaveAndRecalculatesFromManualProgress()
	{
		assertEquals(List.of(Stop.MEET_COOK, Stop.HELP_FRED, Stop.FINISH_COOK),
			LumbridgeTrip.remaining(QuestState.NOT_STARTED, QuestState.NOT_STARTED, 0));
		assertEquals(List.of(Stop.HELP_FRED, Stop.FINISH_COOK),
			LumbridgeTrip.remaining(QuestState.IN_PROGRESS, QuestState.IN_PROGRESS, 0));
		assertEquals(List.of(Stop.FINISH_COOK),
			LumbridgeTrip.remaining(QuestState.IN_PROGRESS, QuestState.FINISHED, 0));
		assertEquals(List.of(Stop.HELP_FRED),
			LumbridgeTrip.remaining(QuestState.FINISHED, QuestState.NOT_STARTED, 0));
		assertEquals(List.of(Stop.FINISH_COOK),
			LumbridgeTrip.remaining(QuestState.IN_PROGRESS, QuestState.IN_PROGRESS, Stop.HELP_FRED.skipBit()));
		assertEquals(12, LumbridgeTrip.remainingWool(QuestState.IN_PROGRESS, 9));
	}

	@Test
	void distinguishesLiveBankUnopenedAndClosedBank()
	{
		var bank = List.of(stack(ItemID.BALL_OF_WOOL, 20), stack(ItemID.EGG, 1),
			stack(ItemID.BUCKET_MILK, 1), stack(ItemID.POT_FLOUR, 1));
		var fresh = TripSupplies.pack(snapshot(List.of(), Optional.of(bank), false), 20, true, 0);
		assertTrue(fresh.bankConfirmed);
		assertTrue(fresh.withdrawals.contains("Withdraw 20 × ball of wool (unnoted)"));
		assertTrue(fresh.withdrawals.contains("Withdraw 1 × egg (unnoted)"));
		assertEquals(0, fresh.leaveFree);
		var unknown = TripSupplies.pack(snapshot(List.of(), Optional.empty(), false), 20, true, 0);
		assertFalse(unknown.bankConfirmed);
		assertTrue(unknown.withdrawals.isEmpty());
		assertTrue(contains(unknown, TripSupplies.Action.OBTAIN, ItemID.WOOL, 20));
		assertEquals(21, unknown.leaveFree);
		var knownEmpty = TripSupplies.pack(snapshot(List.of(), Optional.of(List.of()), false), 20, true, 0);
		assertTrue(knownEmpty.bankConfirmed);
	}

	@Test
	void notedWoolStillOccupiesASlotAndEquipmentIsSeparate()
	{
		var inv = List.of(new TripSupplies.Stack(ItemID.BALL_OF_WOOL, 20, true), stack(ItemID.COINS, 600));
		var equipment = Collections.nCopies(11, stack(ItemID.RUNE_FULL_HELM, 1));
		var data = new TripSupplies.Snapshot(inv, equipment, Optional.empty(), true);
		var pack = TripSupplies.pack(data, 20, true, 0);
		assertEquals(21, pack.leaveFree);
		assertEquals(0, pack.deposit);
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getAction() == TripSupplies.Action.BUY));
		assertTrue(contains(pack, TripSupplies.Action.OBTAIN, ItemID.WOOL, 20));
	}

	@Test
	void accountsForPeakWhenWoolIsConsumedBeforeFlourAndMilk()
	{
		var nearlyFull = Collections.nCopies(12, stack(ItemID.LOGS, 1));
		var overfull = TripSupplies.pack(snapshot(nearlyFull, Optional.empty(), false), 20, true, 0);
		assertEquals(5, overfull.deposit);
		assertEquals(21, overfull.leaveFree);
		var later = TripSupplies.pack(snapshot(nearlyFull, Optional.empty(), false), 0, true,
			TripSupplies.EGG_DELIVERED | TripSupplies.MILK_DELIVERED);
		assertEquals(0, later.deposit);
		assertTrue(later.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.EGG || entry.getItemId() == ItemID.BUCKET_MILK));
	}

	@Test
	void theSameTwoQuestsCanUseOnePreparationInEitherOrder()
	{
		var bank = List.of(stack(ItemID.BALL_OF_WOOL, 20), stack(ItemID.BUCKET_MILK, 1),
			stack(ItemID.POT_FLOUR, 1));
		var departure = TripSupplies.pack(snapshot(List.of(), Optional.of(bank), false), 20, true, 0);
		assertEquals(0, departure.deposit);
		assertTrue(contains(departure, TripSupplies.Action.OBTAIN, ItemID.EGG, 1));

		// Compare Cook → Fred → Cook with Cook → Cook → Fred. Both start with the same single withdrawal.
		for (var order : List.of(List.of(Stop.MEET_COOK, Stop.HELP_FRED, Stop.FINISH_COOK),
			List.of(Stop.MEET_COOK, Stop.FINISH_COOK, Stop.HELP_FRED)))
		{
			var inventory = new java.util.ArrayList<>(bank);
			for (Stop stop : order)
			{
				if (stop == Stop.FINISH_COOK)
				{
					inventory.add(stack(ItemID.EGG, 1));
					assertTrue(snapshot(inventory, Optional.empty(), false).hasAllIngredients(0));
					inventory.removeIf(item -> item.itemId != ItemID.BALL_OF_WOOL && item.itemId != ItemID.COINS);
				}
				else if (stop == Stop.HELP_FRED)
				{
					assertEquals(20, snapshot(inventory, Optional.empty(), false).carried(ItemID.BALL_OF_WOOL));
					inventory.removeIf(item -> item.itemId == ItemID.BALL_OF_WOOL);
					inventory.add(stack(ItemID.COINS, 60));
				}
			}
			assertEquals(1, inventory.size());
			assertEquals(ItemID.COINS, inventory.get(0).itemId);
		}
	}

	@Test
	void eligibleMoonsUnlocksShadowsAndApproachesGlouphrieAtTheLevel52Floor()
	{
		var xp = characterExperience(52);
		// Moons' Fishing award can satisfy a second Shadows gate as well as Slayer.
		xp.put(Skill.FISHING, Experience.getXpForLevel(45) - 4_000);
		var completed = Set.of(CHILDREN_OF_THE_SUN, TWILIGHTS_PROMISE, A_PORCINE_OF_INTEREST, X_MARKS_THE_SPOT,
			THE_EYES_OF_GLOUPHRIE, THE_GRAND_TREE, TREE_GNOME_VILLAGE, WATERFALL_QUEST);
		var result = SlayerForecast.forecast(xp, completed, false);
		assertEquals(List.of(PERILOUS_MOON, SHADOWS_OF_CUSTODIA, THE_HEART_OF_DARKNESS),
			result.order.stream().map(source -> source.quest).collect(Collectors.toList()));
		assertEquals(Experience.getXpForLevel(52), result.confirmed);
		assertEquals(result.confirmed + 58_000, result.projected);
		assertEquals(2_380, result.trainingXp());
		assertTrue(result.otherPathGatesMet);
	}

	@Test
	void secondCharacterDoesNotGetCompletedOrSelfUnlockingRewards()
	{
		var xp = characterExperience(53);
		var completed = Set.of(CHILDREN_OF_THE_SUN, PERILOUS_MOON, THE_HEART_OF_DARKNESS, A_PORCINE_OF_INTEREST);
		var result = SlayerForecast.forecast(xp, completed, true);
		assertEquals(List.of(X_MARKS_THE_SPOT), result.order.stream().map(s -> s.quest).collect(Collectors.toList()));
		assertEquals(result.confirmed + 300, result.projected);
		assertTrue(result.trainingXp() > 2_380);
		assertFalse(result.otherPathGatesMet);
	}

	private static EnumMap<Skill, Integer> characterExperience(int slayer)
	{
		var result = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values())
		{
			result.put(skill, Experience.getXpForLevel(60));
		}
		result.put(Skill.SLAYER, Experience.getXpForLevel(slayer));
		return result;
	}

	private static boolean contains(TripSupplies.Pack pack, TripSupplies.Action action, int id, int quantity)
	{
		return pack.entries.stream().anyMatch(entry -> entry.getAction() == action
			&& entry.getItemId() == id && entry.getQuantity() == quantity);
	}

	private static TripSupplies.Stack stack(int id, int qty)
	{
		return new TripSupplies.Stack(id, qty, false);
	}

	private static TripSupplies.Snapshot snapshot(List<TripSupplies.Stack> inv,
		Optional<List<TripSupplies.Stack>> bank, boolean iron)
	{
		return new TripSupplies.Snapshot(inv, List.of(), bank, iron);
	}
}
