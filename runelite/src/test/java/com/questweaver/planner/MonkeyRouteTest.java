package com.questweaver.planner;

import com.questhelper.QuestHelperConfig;
import com.questhelper.helpers.quests.monkeymadnessi.MonkeyMadnessI;
import com.questhelper.questinfo.QuestHelperQuest;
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
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import org.junit.jupiter.api.Test;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MonkeyRouteTest
{
	private final Client client = mock(Client.class);
	private final Map<QuestHelperQuest, Integer> statuses = new EnumMap<>(QuestHelperQuest.class);

	MonkeyRouteTest()
	{
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = statuses.entrySet().stream().filter(entry -> entry.getKey().getId() == id)
				.mapToInt(Map.Entry::getValue).findFirst().orElse(2);
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(25);
	}

	@Test
	void schedulesAfterBothGnomeCompletionsAndHoldsWhenOneIsSkipped()
	{
		statuses.put(MONKEY_MADNESS_I, 1);
		statuses.put(TREE_GNOME_VILLAGE, 1);
		statuses.put(THE_GRAND_TREE, 1);
		var gnome = new GnomeRoute(client, null, MM_START.destination);
		var base = new HouseRoute.Plan(List.of(), Map.of(), Map.of());
		var proposed = gnome.extend(base, Set.of());
		assertEquals(Set.of(GRAND_STONE, TREE_REWARD), proposed.requires.get(MM_START));
		var route = CheckpointPlanner.plan(proposed.chains, MM_START.destination, null, 0, 0, false, false, null,
			null, null, null, null, gnome, proposed.requires).stops;
		assertEquals(35, route.size());
		assertTrue(route.indexOf(GRAND_STONE) < route.indexOf(MM_START));
		assertTrue(route.indexOf(TREE_REWARD) < route.indexOf(MM_START));
		assertTrue(route.indexOf(MM_GREEGREE) < route.indexOf(MM_ZOO));
		assertEquals("Finish Tree Gnome Village.", gnome.extend(base, Set.of(TREE_LOGS)).blocked.get(MM_START));
	}

	@Test
	void resumesAtTheHangarOrIslandAndPredictsGliderAccessOnlyAfterGrandTree()
	{
		observeStage(2);
		when(client.getVarbitValue(VarbitID.MM_CARANOCK)).thenReturn(3);
		when(client.getVarbitValue(VarbitID.MM_NARNODE)).thenReturn(7);
		when(client.getVarbitValue(VarbitID.MM_DAERO)).thenReturn(5);
		var hangar = new WorldPoint(2392, 9889, 0);
		assertEquals(MM_HANGAR, new MonkeyRoute(client, null, hangar).interiorStop());
		when(client.getVarbitValue(VarbitID.MM_DAERO)).thenReturn(7);
		assertEquals(MM_CROSSING, new MonkeyRoute(client, null, new WorldPoint(2891, 2724, 0)).interiorStop());
		assertEquals(new WorldPoint(2466, 3495, 0), MonkeyRoute.approach(MM_CROSSING, MM_START.destination));
		assertEquals(0, MonkeyRoute.crossingCost(MM_CROSSING, new WorldPoint(2891, 2724, 0)));

		var beforeUnlock = CheckpointPlanner.travelLeg(MM_START.destination, MM_SHIPYARD.destination, false, false, false);
		assertEquals(30, beforeUnlock.coins);
		assertEquals("East Ardougne dock", beforeUnlock.location);
		var outbound = CheckpointPlanner.travelLeg(MM_START.destination, MM_SHIPYARD.destination, false, true, true);
		assertEquals("Grand Tree top-floor glider", outbound.location);
		assertEquals(new WorldPoint(2972, 2965, 0), outbound.arrival);
		var inbound = CheckpointPlanner.travelLeg(MM_SHIPYARD.destination, MM_ORDERS.destination, false, true, true);
		assertEquals("Gandius glider", inbound.location);
	}

	@Test
	void resumesFromSuppliesAndDoesNotTreatAHandedOverPartAsMissingInTheTunnel()
	{
		observeStage(3);
		when(client.getVarbitValue(VarbitID.MM_GARKOR)).thenReturn(2);
		var onePart = inventory(ItemID.MM_MONKEY_AMULET_MOULD, ItemID.GOLD_BAR);
		var outside = new GnomeRoute(client, onePart, MM_AMULET_PARTS.destination);
		assertEquals(MM_AMULET_PARTS, outside.monkey.current());

		when(client.getVarbitValue(VarbitID.MM_ZOOKNOCK)).thenReturn(5);
		var tunnel = new GnomeRoute(client, onePart, new WorldPoint(2805, 9143, 0));
		assertEquals(MM_BAR, tunnel.monkey.interiorStop());
		assertFalse(TripSupplies.gnomePack(onePart, MM_BAR, tunnel).entries.stream()
			.anyMatch(entry -> entry.getItemId() == ItemID.MM_MONKEY_DENTURES));

		var corpse = inventory(ItemID.TBWT_MONKEY_CORPSE, ItemID.MM_MONKEY_TALISMAN, ItemID.MM_AMULET_OF_MONKEY_SPEAK);
		var returning = new GnomeRoute(client, corpse, MM_START.destination);
		assertEquals(MM_GREEGREE, returning.monkey.current());
		var pack = TripSupplies.gnomePack(corpse, MM_GREEGREE, returning);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.TBWT_MONKEY_CORPSE));
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.MM_NORMAL_MONKEY_BONES));
	}

	@Test
	void recoversALostZooMonkeyAndResumesAfterTheRecordedHandIn()
	{
		observeStage(4);
		when(client.getVarbitValue(VarbitID.MM_GARKOR)).thenReturn(3);
		var config = mock(ConfigManager.class);
		var zoo = MM_ZOO.destination;
		var empty = inventory();
		assertEquals(MM_ZOO, new MonkeyRoute(client, empty, zoo, MonkeyMadnessI.observedZooMonkeyDelivery(config)).current());

		var supplies = inventory(ItemID.MM_MONKEY_IN_BACKPACK);
		var carrying = new GnomeRoute(client, supplies, zoo);
		assertEquals(MM_AUDIENCE, carrying.monkey.interiorStop());
		assertTrue(carrying.monkey.walksZooMonkeyToDaero());
		assertTrue(TripSupplies.gnomePack(supplies, MM_AUDIENCE, carrying).instructions.stream()
			.anyMatch(instruction -> instruction.contains("Teleports lose the monkey")));
		assertFalse(new MonkeyRoute(client, supplies, MM_AUDIENCE.destination).walksZooMonkeyToDaero());

		when(config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "mm1givenmonkey")).thenReturn("true");
		assertEquals(MM_SIGIL, new MonkeyRoute(client, empty, MM_AUDIENCE.destination,
			MonkeyMadnessI.observedZooMonkeyDelivery(config)).current());
	}

	@Test
	void recoversMissingSigilAndKeepsOptionalCombatXpOutOfTheItinerary()
	{
		observeStage(5);
		when(client.getVarbitValue(VarbitID.MM_GARKOR)).thenReturn(6);
		var items = inventory();
		var ready = new GnomeRoute(client, items, MM_START.destination);
		assertEquals(MM_DEMON, ready.monkey.current());
		assertTrue(TripSupplies.gnomePack(items, MM_DEMON, ready).entries.get(0).getDetail().contains("Waymottin"));
		var arena = new GnomeRoute(client, items, new WorldPoint(2720, 9175, 0));
		assertEquals(MM_DEMON, arena.monkey.interiorStop());
		assertTrue(TripSupplies.gnomePack(items, MM_DEMON, arena).entries.isEmpty());

		observeStage(6);
		var finish = new GnomeRoute(client, items, MM_REWARD.destination);
		assertEquals(List.of(List.of(MM_REWARD)),
			finish.extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of()).chains);
		assertEquals(4, TripSupplies.gnomePack(items, MM_REWARD, finish).leaveFree);
		assertTrue(TripSupplies.gnomePack(items, MM_REWARD, finish).instructions.get(0).contains("Defence XP"));
		statuses.put(MONKEY_MADNESS_I, 2);
		assertTrue(new GnomeRoute(client, items, MM_REWARD.destination)
			.extend(new HouseRoute.Plan(List.of(), Map.of(), Map.of()), Set.of()).chains.isEmpty());
	}

	private void observeStage(int stage)
	{
		statuses.put(MONKEY_MADNESS_I, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_MONKEY_MADNESS_I.getId())).thenReturn(stage);
	}

	private static TripSupplies.Snapshot inventory(int... ids)
	{
		var stacks = java.util.Arrays.stream(ids).mapToObj(id -> new TripSupplies.Stack(id, 1, false))
			.collect(java.util.stream.Collectors.toList());
		return new TripSupplies.Snapshot(stacks, List.of(), Optional.empty(), true);
	}
}
