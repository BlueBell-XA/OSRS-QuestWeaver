package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.questinfo.QuestVarPlayer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import org.junit.jupiter.api.Test;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MorytaniaRouteTest
{
	private final Client client = mock(Client.class);
	private final Map<QuestHelperQuest, Integer> statuses = new EnumMap<>(QuestHelperQuest.class);

	MorytaniaRouteTest()
	{
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = statuses.entrySet().stream().filter(entry -> entry.getKey().getId() == id)
				.mapToInt(Map.Entry::getValue).findFirst().orElse(2);
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(50);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(50);
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
	}

	@Test
	void ordersBothPrerequisitesBeforeTheThreeMorytaniaQuests()
	{
		for (QuestHelperQuest quest : List.of(THE_RESTLESS_GHOST, PRIEST_IN_PERIL, NATURE_SPIRIT, GHOSTS_AHOY, MAKING_HISTORY))
		{
			statuses.put(quest, 1);
		}
		var model = new RegionalRoute(client, null, REST_START.destination);
		var forecast = model.extend(empty(), Set.of());
		var gate = Set.of(REST_FINISH, PIP_BLESS);
		assertEquals(gate, forecast.requires.get(NATURE_START));
		assertEquals(gate, forecast.requires.get(AHOY_START));
		assertEquals(gate, forecast.requires.get(HISTORY_START));
		var route = CheckpointPlanner.plan(forecast.chains, REST_START.destination, null, 0, 0, false, false,
			null, null, null, null, null, null, model, forecast.requires);
		assertEquals(50, route.stops.size());
		assertTrue(route.stops.indexOf(PIP_BLESS) < route.stops.indexOf(AHOY_START));
		assertTrue(route.stops.indexOf(REST_FINISH) < route.stops.indexOf(NATURE_START));

		var skipped = model.extend(empty(), Set.of(PIP_BLESS));
		assertTrue(skipped.blocked.get(HISTORY_START).contains("Drezel's blessing"));
	}

	@Test
	void resumesMixedEssenceFromTheObservedVarpAndIgnoresNotedStock()
	{
		statuses.put(PRIEST_IN_PERIL, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_PRIEST_IN_PERIL.getId())).thenReturn(37);
		var carried = Collections.nCopies(5, stack(ItemID.BLANKRUNE_HIGH));
		var stock = List.of(new TripSupplies.Stack(ItemID.BLANKRUNE, 99, true), new TripSupplies.Stack(ItemID.BLANKRUNE, 10, false),
			new TripSupplies.Stack(ItemID.BLANKRUNE_HIGH, 8, false));
		var items = new TripSupplies.Snapshot(carried, List.of(), Optional.of(stock), true);
		var player = new WorldPoint(3439, 9896, 0);
		var model = new RegionalRoute(client, items, player);
		var plan = model.extend(empty(), Set.of());
		assertEquals(23, model.morytania.essenceRemaining());
		assertEquals(PIP_ESSENCE, model.interiorStop(plan.chains));
		var pack = TripSupplies.regionalPack(items, PIP_ESSENCE, model);
		assertEquals(List.of("Withdraw 10 × rune essence (unnoted)", "Withdraw 8 × pure essence (unnoted)"), pack.withdrawals);
		assertEquals(List.of("Drezel needs 23 more. Bring up to 23 unnoted essence in this load."), pack.instructions);

		when(client.getVarbitValue(VarbitID.PRIESTPERIL_ALL_ESSENCE_DELIVERED)).thenReturn(1);
		model = new RegionalRoute(client, items, player);
		assertEquals(PIP_REWARD, model.extend(empty(), Set.of()).chains.get(0).get(0));
		assertEquals(0, model.morytania.essenceRemaining());
	}

	@Test
	void essenceLoadUsesRestrictedInventoryAndRecalculatesAfterAnExternalHandIn()
	{
		statuses.put(PRIEST_IN_PERIL, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_PRIEST_IN_PERIL.getId())).thenReturn(10);
		var carried = new ArrayList<>(Collections.nCopies(25, stack(ItemID.TROUT)));
		carried.add(stack(ItemID.BLANKRUNE));
		var items = new TripSupplies.Snapshot(carried, List.of(), Optional.of(List.of(stack(ItemID.BLANKRUNE_HIGH))), true, false);
		var model = new RegionalRoute(client, items, PIP_ESSENCE.destination);
		assertEquals(3, model.morytania.essenceLoad());
		assertEquals(PIP_LOAD_ONE, model.extend(empty(), Set.of()).chains.get(0).get(0));
		var pack = TripSupplies.regionalPack(items, PIP_LOAD_ONE, model);
		assertTrue(pack.withdrawals.isEmpty());
		assertEquals(2, pack.entries.stream().filter(e -> e.getAction() == TripSupplies.Action.OBTAIN)
			.mapToInt(TripSupplies.Entry::getQuantity).sum());

		when(client.getVarpValue(QuestVarPlayer.QUEST_PRIEST_IN_PERIL.getId())).thenReturn(57);
		model = new RegionalRoute(client, items, PIP_ESSENCE.destination);
		assertEquals(PIP_ESSENCE, model.extend(empty(), Set.of()).chains.get(0).get(0));
		assertEquals(3, model.morytania.essenceRemaining());
	}

	@Test
	void aCompletedPriestQuestStillNeedsTheBlessingBeforeTheCrossing()
	{
		statuses.put(NATURE_SPIRIT, 1);
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(0);
		var before = new RegionalRoute(client, null, PIP_BLESS.destination);
		assertFalse(before.hasSalvePassage());
		var plan = before.extend(empty(), Set.of());
		assertTrue(plan.chains.contains(List.of(PIP_BLESS)));
		assertEquals(Set.of(PIP_BLESS), plan.requires.get(NATURE_START));
		assertNull(MorytaniaRoute.travel(PIP_BLESS.destination, NATURE_FILLIMAN.destination, before.hasSalvePassage(), false));

		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
		var after = new RegionalRoute(client, null, PIP_BLESS.destination);
		assertTrue(after.hasSalvePassage());
		assertFalse(after.extend(empty(), Set.of()).chains.contains(List.of(PIP_BLESS)));
		assertEquals(MorytaniaRoute.TEMPLE_EAST,
			MorytaniaRoute.travel(PIP_BLESS.destination, NATURE_FILLIMAN.destination, after.hasSalvePassage(), false).arrival);
	}

	@Test
	void ahoyResumesFromTheMapOrBookAndAppliesBoostsAtTheActualBlockers()
	{
		statuses.put(GHOSTS_AHOY, 1);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(19);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(24);
		var early = new RegionalRoute(client, null, AHOY_START.destination).extend(empty(), Set.of());
		assertEquals(List.of(AHOY_START, AHOY_NECRO, AHOY_RETURN), early.chains.get(0));
		assertTrue(early.blocked.get(AHOY_TEA).contains("Cooking 20"));
		statuses.put(GHOSTS_AHOY, 0);
		when(client.getVarbitValue(VarbitID.AHOY_QUESTVAR)).thenReturn(4);
		var map = new TripSupplies.Snapshot(List.of(stack(ItemID.AHOY_MAP_COMPLETE)), List.of(), Optional.empty(), true);
		var island = new WorldPoint(3803, 3530, 0);
		var model = new RegionalRoute(client, map, island);
		var plan = model.extend(empty(), Set.of());
		assertEquals(AHOY_ISLAND, model.interiorStop(plan.chains));
		assertFalse(TripSupplies.regionalPack(map, AHOY_ISLAND, model).entries.stream().anyMatch(e -> e.getItemId() == ItemID.ECTOTOKEN));
		assertNull(MorytaniaRoute.returnFromDragontooth(island, MorytaniaRoute.DRAGONTOOTH_DIG));
		var access = CheckpointPlanner.observeTravel(null, null, model, false).project(Set.of(), true);
		var boat = CheckpointPlanner.travelLeg(island, AHOY_MANUAL.destination, access);
		assertNotNull(boat);
		assertEquals(new WorldPoint(3791, 3559, 0), boat.departure);
		assertEquals(AHOY_ISLAND.destination, boat.arrival);
		assertEquals(0, boat.coins);

		var book = new TripSupplies.Snapshot(List.of(stack(ItemID.AHOY_BOOK_OF_HARICANTO)), List.of(), Optional.empty(), false);
		model = new RegionalRoute(client, book, AHOY_MANUAL.destination);
		assertEquals(AHOY_MANUAL, model.extend(empty(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void ahoyCountsScheduledCookingRewardsAndWaitsForTheObservedLevel()
	{
		statuses.put(GHOSTS_AHOY, 0);
		statuses.put(RECIPE_FOR_DISASTER_START, 0);
		when(client.getVarbitValue(VarbitID.AHOY_QUESTVAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_MAIN_QUEST_VAR)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(50);
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(35);
		int cookingTarget = Experience.getXpForLevel(20);
		int[] cooking = {cookingTarget - 2_150};
		when(client.getSkillExperience(Skill.COOKING)).thenAnswer(call -> cooking[0]);
		when(client.getRealSkillLevel(Skill.COOKING)).thenAnswer(call -> Experience.getLevelForXp(cooking[0]));
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenAnswer(call -> Experience.getLevelForXp(cooking[0]));
		var supplies = new TripSupplies.Snapshot(List.of(stack(ItemID.HUNDRED_DWARF_COOL_ROCKCAKE),
			stack(ItemID._100GOBLIN_COMPROMISE_MUSH)), List.of(), Optional.empty(), true);
		var skipped = Set.of(RFD_P_FINISH, RFD_L_FINISH, RFD_E_FINISH, RFD_S_FINISH, RFD_A_FINISH, RFD_M_FINISH);

		var shortfall = new RegionalRoute(client, supplies, AHOY_TEA.destination).extend(empty(), skipped);
		assertTrue(shortfall.skillGaps.contains(new SkillGap(AHOY_TEA, Skill.COOKING, 20, 150)),
			() -> "Skill gaps " + shortfall.skillGaps + ", tea blocker " + shortfall.blocked.get(AHOY_TEA)
				+ ", dwarf blocker " + shortfall.blocked.get(RFD_D_FINISH) + ", goblin blocker " + shortfall.blocked.get(RFD_G_FINISH));
		assertTrue(shortfall.blocked.get(AHOY_TEA).contains("150 XP after scheduled rewards"));

		cooking[0] = cookingTarget - 1_850;
		var forecast = new RegionalRoute(client, supplies, AHOY_TEA.destination).extend(empty(), skipped);
		assertEquals(Set.of(RFD_D_FINISH, RFD_G_FINISH), forecast.requires.get(AHOY_TEA));
		assertFalse(forecast.blocked.containsKey(AHOY_TEA));

		when(client.getVarbitValue(VarbitID.HUNDRED_DWARF_QUEST)).thenReturn(60);
		when(client.getVarbitValue(VarbitID._100GOBLIN)).thenReturn(40);
		var beforeXp = new RegionalRoute(client, null, AHOY_TEA.destination).extend(empty(), skipped);
		assertTrue(beforeXp.skillGaps.contains(new SkillGap(AHOY_TEA, Skill.COOKING, 20, 1_850)));

		cooking[0] += 2_000;
		var observed = new RegionalRoute(client, null, AHOY_TEA.destination).extend(empty(), skipped);
		assertFalse(observed.blocked.containsKey(AHOY_TEA));
		assertTrue(observed.chains.stream().flatMap(List::stream).anyMatch(stop -> stop == AHOY_TEA));
	}

	@Test
	void ahoyWithdrawsPreparedTeaAndUsesTheOutstandingModelShipSupplies()
	{
		statuses.put(GHOSTS_AHOY, 0);
		when(client.getVarbitValue(VarbitID.AHOY_QUESTVAR)).thenReturn(3);
		when(client.getRealSkillLevel(Skill.COOKING)).thenReturn(17);
		when(client.getBoostedSkillLevel(Skill.COOKING)).thenReturn(17);
		when(client.getSkillExperience(Skill.COOKING)).thenReturn(Experience.getXpForLevel(17));
		var tea = new TripSupplies.Snapshot(List.of(), List.of(), Optional.of(List.of(stack(ItemID.CHINACUP_OF_NETTLETEA_MILKY))), true);
		var model = new RegionalRoute(client, tea, AHOY_TEA.destination);
		assertFalse(model.extend(empty(), Set.of()).blocked.containsKey(AHOY_TEA));
		var teaPack = TripSupplies.regionalPack(tea, AHOY_TEA, model);
		assertTrue(teaPack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.CHINACUP_OF_NETTLETEA_MILKY
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(teaPack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.BUCKET_MILK));

		when(client.getVarbitValue(VarbitID.AHOY_QUESTVAR)).thenReturn(4);
		var sewing = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.AHOY_TOY_BOAT), stack(ItemID.COSTUMENEEDLE))), true);
		model = new RegionalRoute(client, sewing, AHOY_SHIP.destination);
		var repair = TripSupplies.regionalPack(sewing, AHOY_SHIP, model);
		for (int item : List.of(ItemID.AHOY_TOY_BOAT, ItemID.COSTUMENEEDLE))
			assertTrue(repair.entries.stream().anyMatch(entry -> entry.getItemId() == item && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(repair.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.NEEDLE || entry.getItemId() == ItemID.THREAD));

		when(client.getVarbitValue(VarbitID.AHOY_SUBQUEST_TOYBOAT)).thenReturn(2);
		model = new RegionalRoute(client, sewing, AHOY_SHIP.destination);
		var afterCaptain = TripSupplies.regionalPack(sewing, AHOY_SHIP, model);
		assertTrue(afterCaptain.entries.stream().noneMatch(entry -> List.of(ItemID.AHOY_TOY_BOAT, ItemID.SILK,
			ItemID.COSTUMENEEDLE, ItemID.NEEDLE, ItemID.THREAD).contains(entry.getItemId())));
	}

	@Test
	void ahoyUnlocksTheGateBeforeClaimingTheEctophialAndPacksTheEnchantedAmulet()
	{
		statuses.put(GHOSTS_AHOY, 0);
		when(client.getVarbitValue(VarbitID.AHOY_QUESTVAR)).thenReturn(6);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.ECTOPHIAL)), List.of(stack(ItemID.AMULET_OF_GHOSTSPEAK)),
			Optional.of(List.of(stack(ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED))), true);
		var model = new RegionalRoute(client, items, AHOY_NECRO.destination);
		assertTrue(TripSupplies.regionalPack(items, AHOY_COMMAND, model).entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED && entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertTrue(TripSupplies.regionalPack(items, AHOY_FINISH, model).entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.ECTOTOKEN));

		when(client.getVarbitValue(VarbitID.AHOY_QUESTVAR)).thenReturn(7);
		model = new RegionalRoute(client, items, AHOY_NECRO.destination);
		assertFalse(model.hasChargedEctophial());
		assertTrue(TripSupplies.regionalPack(items, AHOY_FINISH, model).entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.ECTOTOKEN));
	}

	@Test
	void historyKeepsObservedEvidenceProgressAndWithdrawsOnlyOutstandingHandIns()
	{
		statuses.put(MAKING_HISTORY, 0);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_PROG)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_TRADER_PROG)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_WARR_PROG)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_GHOST_PROG)).thenReturn(5);
		var closed = new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), true);
		var position = HISTORY_EVIDENCE.destination;
		var route = new RegionalRoute(client, closed, position).extend(empty(), Set.of());
		assertTrue(route.requires.getOrDefault(HISTORY_EVIDENCE, Set.of()).isEmpty());
		assertFalse(route.chains.stream().anyMatch(chain -> chain.contains(HISTORY_DIG)));

		var open = new TripSupplies.Snapshot(List.of(), List.of(),
			Optional.of(List.of(stack(ItemID.MAKINGHISTORY_JOURNAL), stack(ItemID.MAKINGHISTORY_SCROLL1))), true);
		var model = new RegionalRoute(client, open, position);
		var both = TripSupplies.regionalPack(open, HISTORY_EVIDENCE, model);
		assertEquals(2, both.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.WITHDRAW).count());

		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_GHOST_PROG)).thenReturn(6);
		model = new RegionalRoute(client, open, position);
		var partial = TripSupplies.regionalPack(open, HISTORY_EVIDENCE, model);
		assertTrue(partial.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MAKINGHISTORY_JOURNAL
			&& entry.getAction() == TripSupplies.Action.WITHDRAW));
		assertFalse(partial.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.MAKINGHISTORY_SCROLL1));
	}

	@Test
	void makingHistoryResumesTheGhostBranchAndUsesOnlyAChargedEctophial()
	{
		statuses.put(MAKING_HISTORY, 0);
		statuses.put(GHOSTS_AHOY, 1);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_PROG)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_TRADER_PROG)).thenReturn(4);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_WARR_PROG)).thenReturn(3);
		var player = new WorldPoint(3659, 3523, 0);
		var items = new TripSupplies.Snapshot(List.of(stack(ItemID.AMULET_OF_GHOSTSPEAK), stack(ItemID.ECTOPHIAL)),
			List.of(), Optional.empty(), false);
		var paid = new RegionalRoute(client, items, player);
		assertEquals(HISTORY_DROALAK, paid.extend(empty(), Set.of()).chains.get(0).get(0));
		assertTrue(TripSupplies.regionalPack(items, HISTORY_DROALAK, paid).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.ECTOTOKEN && e.getQuantity() == 2));
		assertFalse(paid.hasChargedEctophial());

		statuses.put(GHOSTS_AHOY, 2);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_GHOST_PROG)).thenReturn(3);
		var free = new RegionalRoute(client, items, player);
		assertEquals(HISTORY_SCROLL, free.extend(empty(), Set.of()).chains.get(0).get(0));
		assertFalse(TripSupplies.regionalPack(items, HISTORY_SCROLL, free).entries.stream()
			.anyMatch(e -> e.getItemId() == ItemID.ECTOTOKEN));
		assertEquals("Ectophial", MorytaniaRoute.travel(HISTORY_START.destination, HISTORY_DROALAK.destination,
			free.hasSalvePassage(), free.hasChargedEctophial()).location);

		var emptyPhial = new TripSupplies.Snapshot(List.of(stack(ItemID.ECTOPHIAL_EMPTY)), List.of(), Optional.empty(), false);
		assertFalse(new RegionalRoute(client, emptyPhial, player).hasChargedEctophial());
	}

	@Test
	void makingHistoryKeepsTheThreeBranchesIndependentUntilTheEvidenceHandIn()
	{
		statuses.put(MAKING_HISTORY, 0);
		when(client.getVarbitValue(VarbitID.MAKINGHISTORY_PROG)).thenReturn(1);
		var model = new RegionalRoute(client, null, HISTORY_BLANIN.destination);
		var plan = model.extend(empty(), Set.of());
		assertEquals(List.of(List.of(HISTORY_MERCHANT, HISTORY_DIG), List.of(HISTORY_BLANIN, HISTORY_DRON),
			List.of(HISTORY_DROALAK, HISTORY_MELINA, HISTORY_SCROLL), List.of(HISTORY_EVIDENCE, HISTORY_KING, HISTORY_FINISH)),
			plan.chains);
		assertEquals(Set.of(HISTORY_DIG, HISTORY_DRON, HISTORY_SCROLL), plan.requires.get(HISTORY_EVIDENCE));
		var skipped = model.extend(empty(), Set.of(HISTORY_DRON));
		assertTrue(skipped.chains.contains(List.of(HISTORY_DROALAK, HISTORY_MELINA, HISTORY_SCROLL)));
		assertTrue(skipped.blocked.containsKey(HISTORY_EVIDENCE));
	}

	@Test
	void restlessGhostIsPlayableOnFreeWorlds()
	{
		statuses.put(THE_RESTLESS_GHOST, 1);
		statuses.put(PRIEST_IN_PERIL, 1);
		var model = new RegionalRoute(client, null, REST_START.destination, false);
		assertEquals(List.of(List.of(REST_START, REST_AMULET, REST_GHOST, REST_SKULL, REST_FINISH)),
			model.extend(empty(), Set.of()).chains);
		verify(client, never()).getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE);
	}

	private static TripSupplies.Stack stack(int id)
	{
		return new TripSupplies.Stack(id, 1, false);
	}

	private static HouseRoute.Plan empty()
	{
		return new HouseRoute.Plan(List.of(), Map.of(), Map.of());
	}
}
