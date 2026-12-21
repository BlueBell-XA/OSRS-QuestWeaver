package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questhelper.questinfo.QuestVarbits;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.Item;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GnomeRouteTest
{
	private final Client client = mock(Client.class);
	private final Map<QuestHelperQuest, Integer> statuses = new EnumMap<>(QuestHelperQuest.class);

	GnomeRouteTest()
	{
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = statuses.entrySet().stream().filter(entry -> entry.getKey().getId() == id)
				.mapToInt(Map.Entry::getValue).findFirst().orElse(2);
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(5);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(46);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(25);
	}

	@Test
	void treeGnomeVillagePointsRemainProjectedUntilTheLiveTallyOpensTearsOfGuthix(@TempDir Path directory) throws Exception
	{
		var game = new SkillGapReplayTest.Scenario(AccountType.NORMAL, directory);
		game.questStates.put(TREE_GNOME_VILLAGE, 0);
		game.questStates.put(TEARS_OF_GUTHIX, 1);
		game.position = new WorldPoint(2541, 3170, 0);
		game.bag = new Item[]{new Item(ItemID.ORBS_OF_PROTECTION, 1), new Item(ItemID.BULLSEYE_LANTERN_LIT, 1)};
		when(game.client.getVarpValue(QuestVarPlayer.QUEST_TREE_GNOME_VILLAGE.getId())).thenReturn(8);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(41);

		var projected = game.observe();
		assertEquals(TREE_GNOME_VILLAGE, projected.getCurrent().getQuest());
		assertTrue(projected.getRoute().stream().anyMatch(row -> row.getQuest() == TEARS_OF_GUTHIX
			&& row.getState() == TripPresentation.RouteState.UPCOMING && row.getTitle().equals(TOG_START.title)));

		game.questStates.put(TREE_GNOME_VILLAGE, 2);
		game.bag = new Item[]{new Item(ItemID.BULLSEYE_LANTERN_LIT, 1)};
		game.position = new WorldPoint(3252, 9517, 2);
		var awaitingPoints = game.observe();
		assertNull(awaitingPoints.getCurrent());
		assertTrue(awaitingPoints.getRoute().stream().anyMatch(row -> row.getQuest() == TEARS_OF_GUTHIX
			&& row.getState() == TripPresentation.RouteState.LOCKED && row.getTitle().contains("43 quest points")));

		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(43);
		var ready = game.observe();
		assertEquals(TEARS_OF_GUTHIX, ready.getCurrent().getQuest());
		assertTrue(ready.getRoute().stream().anyMatch(row -> row.getState() == TripPresentation.RouteState.CURRENT
			&& row.getTitle().equals(TOG_START.title)));
	}

	@Test
	void weavesTheFourQuestsAndGatesEyesOnTheConfirmedMagicLevelAfterTheReward()
	{
		statuses.put(TREE_GNOME_VILLAGE, 1);
		statuses.put(THE_GRAND_TREE, 1);
		statuses.put(WATERFALL_QUEST, 1);
		statuses.put(THE_EYES_OF_GLOUPHRIE, 1);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(45);
		when(client.getSkillExperience(Skill.MAGIC)).thenReturn(Experience.getXpForLevel(46) - 2150);
		var gnome = new GnomeRoute(client, null, EYES_START.destination);
		var plan = gnome.extend(emptyPlan(), Set.of());
		assertEquals(Set.of(GRAND_STONE), plan.requires.get(EYES_START));
		var route = CheckpointPlanner.plan(plan.chains, EYES_START.destination, null, 0, 0, false, false, null,
			null, null, null, null, gnome, plan.requires).stops;
		assertEquals(31, route.size());
		assertTrue(route.indexOf(GRAND_STONE) < route.indexOf(EYES_START));
		assertTrue(route.indexOf(FALL_TOMB) < route.indexOf(FALL_ENTRY));
		assertTrue(gnome.extend(emptyPlan(), Set.of(GRAND_ANITA)).blocked.get(EYES_START).contains("Finish The Grand Tree"));

		statuses.put(THE_GRAND_TREE, 2);
		var afterReward = new GnomeRoute(client, null, EYES_START.destination).extend(emptyPlan(), Set.of());
		assertTrue(afterReward.blocked.get(EYES_HAZELMERE).contains("2150 XP"));
		assertTrue(afterReward.chains.contains(List.of(EYES_START)));
		assertEquals(List.of(new SkillGap(EYES_HAZELMERE, Skill.MAGIC, 46, 2150)), afterReward.skillGaps);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(46);
		assertTrue(new GnomeRoute(client, null, EYES_START.destination).extend(emptyPlan(), Set.of()).chains.stream()
			.anyMatch(chain -> chain.get(0) == EYES_START));
	}

	@Test
	void exposesTheExactConstructionShortfallAtTheMachineAfterHazelmere()
	{
		statuses.put(THE_EYES_OF_GLOUPHRIE, 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_THE_EYES_OF_GLOUPHRIE.getId())).thenReturn(15);
		when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(45);
		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(4);
		when(client.getSkillExperience(Skill.CONSTRUCTION)).thenReturn(Experience.getXpForLevel(5) - 30);
		var blocked = new GnomeRoute(client, null, EYES_REPAIR.destination).extend(emptyPlan(), Set.of());
		assertEquals(List.of(new SkillGap(EYES_REPAIR, Skill.CONSTRUCTION, 5, 30)), blocked.skillGaps);
		assertTrue(blocked.blocked.get(EYES_REPAIR).contains("30 XP"));
		var projected = new GnomeRoute(client, null, EYES_REPAIR.destination).extend(emptyPlan(), Set.of(), true);
		assertEquals(Set.of(DAD_FINISH), projected.requires.get(EYES_REPAIR));
		assertTrue(projected.skillGaps.isEmpty());

		when(client.getRealSkillLevel(Skill.CONSTRUCTION)).thenReturn(5);
		var ready = new GnomeRoute(client, null, EYES_REPAIR.destination).extend(emptyPlan(), Set.of());
		assertTrue(ready.chains.stream().anyMatch(chain -> chain.get(0) == EYES_REPAIR));
		assertTrue(ready.skillGaps.isEmpty());
	}

	@Test
	void letsTheGrandTreeStartAtLowAgilityAndResumesAfterAValidBoost()
	{
		statuses.put(THE_GRAND_TREE, 0);
		int stage = QuestVarPlayer.QUEST_THE_GRAND_TREE.getId();
		when(client.getVarpValue(stage)).thenReturn(110);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(24);
		var plan = new GnomeRoute(client, null, GRAND_TWIGS.destination).extend(emptyPlan(), Set.of());
		assertEquals(List.of(List.of(GRAND_TWIGS)), plan.chains);
		assertTrue(plan.blocked.containsKey(GRAND_WATCHTOWER));

		when(client.getVarpValue(stage)).thenReturn(120);
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(25);
		assertEquals(GRAND_WATCHTOWER, new GnomeRoute(client, null, GRAND_WATCHTOWER.destination)
			.extend(emptyPlan(), Set.of()).chains.get(0).get(0));
		when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(24);
		var watchtower = new WorldPoint(2487, 3465, 2);
		assertEquals(GRAND_WATCHTOWER, new GnomeRoute(client, null, watchtower).extend(emptyPlan(), Set.of()).chains.get(0).get(0));
	}

	@Test
	void distinguishesTombRestrictionsFromTheFinalRuneKitAndResumesInsideTheDungeon()
	{
		statuses.put(WATERFALL_QUEST, 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_WATERFALL_QUEST.getId())).thenReturn(4);
		var tombKit = new TripSupplies.Snapshot(List.of(item(ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST, 1)), List.of(),
			Optional.empty(), true, false);
		var tomb = new GnomeRoute(client, tombKit, FALL_TOMB.destination);
		assertEquals(FALL_TOMB, tomb.extend(emptyPlan(), Set.of()).chains.get(0).get(0));
		var tombPack = TripSupplies.gnomePack(tombKit, FALL_TOMB, tomb);
		assertTrue(tombPack.instructions.get(0).contains("Arrange storage"));
		assertTrue(tombPack.withdrawals.isEmpty());
		var fallsKit = new TripSupplies.Snapshot(List.of(item(ItemID.GLARIALS_URN_FULL_WATERFALL_QUEST, 1),
			item(ItemID.ROPE, 1), item(ItemID.WATERRUNE, 2), item(ItemID.EARTHRUNE, 6)),
			List.of(item(ItemID.GLARIALS_AMULET_WATERFALL_QUEST, 1)),
			Optional.of(List.of(item(ItemID.AIRRUNE, 50), item(ItemID.WATERRUNE, 50))), false);
		var falls = new GnomeRoute(client, fallsKit, FALL_ENTRY.destination);
		assertEquals(FALL_ENTRY, falls.extend(emptyPlan(), Set.of()).chains.get(0).get(0));
		var fallsPack = TripSupplies.gnomePack(fallsKit, FALL_ENTRY, falls);
		assertEquals(List.of("Withdraw 6 × air runes (unnoted)", "Withdraw 4 × water runes (unnoted)"), fallsPack.withdrawals);

		var inDungeon = new GnomeRoute(client, fallsKit, new WorldPoint(2588, 9888, 0));
		var plan = inDungeon.extend(emptyPlan(), Set.of());
		assertEquals(FALL_PILLARS, inDungeon.interiorStop(plan.chains));
		var inChaliceRoom = new GnomeRoute(client, fallsKit, new WorldPoint(2604, 9911, 0));
		assertEquals(List.of(List.of(FALL_CHALICE)), inChaliceRoom.extend(emptyPlan(), Set.of()).chains);
	}

	@Test
	void comparesUnlockedSpiritTreeLegsAndChecksTheDirectionalStrongholdGate()
	{
		var exchange = new WorldPoint(3183, 3509, 0);
		var stronghold = new WorldPoint(2462, 3443, 0);
		assertNull(SpiritTreeRoute.best(exchange, stronghold, false, false));
		var inbound = SpiritTreeRoute.best(exchange, stronghold, true, false);
		assertEquals("Grand Exchange spirit tree", inbound.location);
		assertEquals(new WorldPoint(2461, 3444, 0), inbound.arrival);
		assertTrue(inbound.cost(exchange, stronghold) < exchange.distanceTo2D(stronghold));
		var beforeGrand = SpiritTreeRoute.best(stronghold, exchange, true, false);
		assertNotEquals("Tree Gnome Stronghold spirit tree", beforeGrand.location);
		assertEquals("Tree Gnome Stronghold spirit tree", SpiritTreeRoute.best(stronghold, exchange, true, true).location);
	}

	private static TripSupplies.Stack item(int id, int quantity)
	{
		return new TripSupplies.Stack(id, quantity, false);
	}

	private static HouseRoute.Plan emptyPlan()
	{
		return new HouseRoute.Plan(List.of(), Map.of(), Map.of());
	}
}
