package com.questweaver.planner;

import com.questhelper.questinfo.QuestVarPlayer;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.runelite.api.Experience;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.FISHING_CONTEST;
import static com.questhelper.questinfo.QuestHelperQuest.SEA_SLUG;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class FishingContestReplayTest
{
	private static final WorldPoint WITCHAVEN = new WorldPoint(2717, 3303, 0);
	private static final WorldPoint VESTRI = new WorldPoint(2821, 3486, 0);
	private static final WorldPoint AUSTRI = new WorldPoint(2877, 3481, 0);
	private static final WorldPoint GARLIC_TABLE = new WorldPoint(2714, 3478, 0);
	private static final WorldPoint RED_VINE = new WorldPoint(2631, 3496, 0);
	private static final WorldPoint JACK = new WorldPoint(2649, 3451, 0);
	private static final WorldPoint OUTSIDE_GATE = new WorldPoint(2643, 3441, 0);
	private static final WorldPoint INSIDE_GATE = new WorldPoint(2641, 3441, 0);
	private static final WorldPoint PIPE = new WorldPoint(2638, 3446, 0);
	private static final WorldPoint PIPES_FISHING_SPOT = new WorldPoint(2637, 3444, 0);
	private static final WorldPoint BONZO = new WorldPoint(2641, 3437, 0);

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void observesSeaSlugExperienceThenWinsTheContestAndUsesTheTunnel(AccountType account) throws Exception
	{
		var game = new SkillGapReplayTest.Scenario(account, directory);
		int[] contestStage = {0};
		when(game.client.getVarpValue(QuestVarPlayer.QUEST_SEA_SLUG.getId())).thenReturn(11);
		when(game.client.getVarpValue(QuestVarPlayer.QUEST_FISHING_CONTEST.getId())).thenAnswer(call -> contestStage[0]);
		game.questStates.put(SEA_SLUG, 0);
		game.questStates.put(FISHING_CONTEST, 1);
		game.xp.put(Skill.FISHING, 0);
		var bag = new Backpack(game);
		bag.add(ItemID.SPADE);
		bag.add(ItemID.COINS, account.isIronman() ? 10 : 5);
		if (!account.isIronman()) bag.add(ItemID.FISHING_ROD);

		var projected = at(game, WITCHAVEN, SEA_FINISH);
		assertTrue(projected.getRoute().stream().anyMatch(stop -> stop.getQuest() == FISHING_CONTEST
			&& stop.getState() == TripPresentation.RouteState.UPCOMING));
		assertEquals(0, game.observedXp(Skill.FISHING));
		game.questStates.put(SEA_SLUG, 2);
		game.assertSkillGap(FISHING_CONTEST, Skill.FISHING, 10, Experience.getXpForLevel(10));
		bag.add(ItemID.BIGOYSTERPEARLS);
		game.xp.put(Skill.FISHING, 7_175);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(1);

		at(game, VESTRI, FISHCON_START);
		assertTrue(Experience.getLevelForXp(game.observedXp(Skill.FISHING)) >= 10);
		assertNull(tunnel(game, VESTRI, AUSTRI));
		game.questStates.put(FISHING_CONTEST, 0);
		contestStage[0] = 1;
		bag.add(ItemID.FISHING_COMPETITION_PASS);
		at(game, GARLIC_TABLE, FISHCON_GARLIC);
		bag.add(ItemID.GARLIC);
		at(game, RED_VINE, FISHCON_WORMS);
		assertTrue(bag.has(ItemID.SPADE));
		bag.add(ItemID.RED_VINE_WORM, 2);

		if (account.isIronman())
		{
			bag.fill();
			assertEquals(1, at(game, JACK, FISHCON_ROD).getPacking().getPack().deposit);
			bag.use(ItemID.BRONZE_DAGGER, 1);
			assertEquals(0, at(game, JACK, FISHCON_ROD).getPacking().getPack().deposit);
			bag.use(ItemID.COINS, 5);
			bag.add(ItemID.FISHING_ROD);
			bag.clearFiller();
		}
		at(game, OUTSIDE_GATE, FISHCON_ENTER);
		assertTrue(bag.has(ItemID.FISHING_COMPETITION_PASS));
		at(game, PIPE, FISHCON_PIPE);
		bag.use(ItemID.GARLIC, 1);
		when(game.client.getVarbitValue(VarbitID.FISHINGCOMPO_STRANGER)).thenReturn(1);
		at(game, BONZO, FISHCON_FEE);
		bag.use(ItemID.COINS, 5);
		contestStage[0] = 2;

		if (account.isIronman())
		{
			bag.use(ItemID.FISHING_COMPETITION_PASS, 1);
			at(game, OUTSIDE_GATE, FISHCON_PASS);
			at(game, VESTRI, FISHCON_PASS);
			bag.add(ItemID.FISHING_COMPETITION_PASS);
		}
		at(game, OUTSIDE_GATE, FISHCON_ENTER);
		assertTrue(bag.has(ItemID.FISHING_COMPETITION_PASS));
		bag.fill();
		assertEquals(1, at(game, INSIDE_GATE, FISHCON_CATCH).getPacking().getPack().deposit);
		bag.use(ItemID.BRONZE_DAGGER, 1);
		assertEquals(0, at(game, PIPES_FISHING_SPOT, FISHCON_CATCH).getPacking().getPack().deposit);
		assertTrue(bag.has(ItemID.FISHING_ROD));
		bag.use(ItemID.RED_VINE_WORM, 1);
		bag.add(ItemID.RAW_GIANT_CARP);
		contestStage[0] = 3;
		assertEquals(7_175, game.observedXp(Skill.FISHING));
		at(game, BONZO, FISHCON_CARP);
		bag.use(ItemID.RAW_GIANT_CARP, 1);
		bag.add(ItemID.HEMENSTER_FISHING_TROPHY);
		contestStage[0] = 4;

		at(game, VESTRI, FISHCON_FINISH);
		assertNull(tunnel(game, VESTRI, AUSTRI));
		bag.use(ItemID.HEMENSTER_FISHING_TROPHY, 1);
		game.xp.merge(Skill.FISHING, 2_437, Integer::sum);
		game.questStates.put(FISHING_CONTEST, 2);
		when(game.client.getVarpValue(VarPlayerID.QP)).thenReturn(2);
		assertNull(game.observe().getCurrent());
		assertEquals(9_612, game.observedXp(Skill.FISHING));
		assertFalse(bag.has(ItemID.COINS));
		assertEquals(AUSTRI, tunnel(game, VESTRI, AUSTRI).arrival);
		assertEquals(VESTRI, tunnel(game, AUSTRI, VESTRI).arrival);
	}

	private static TripPresentation at(SkillGapReplayTest.Scenario game, WorldPoint point, Stop expected) throws Exception
	{
		game.position = point;
		var view = game.observe();
		assertTrue(view.getRoute().stream().anyMatch(stop -> stop.getState() == TripPresentation.RouteState.CURRENT
			&& stop.getQuest() == expected.quest && stop.getTitle().equals(expected.title)),
			() -> "Expected " + expected + ", found " + view.getCurrent());
		return view;
	}

	private static TravelLeg tunnel(SkillGapReplayTest.Scenario game, WorldPoint from, WorldPoint to)
	{
		var regional = new RegionalRoute(game.client, null, from);
		var unlocked = CheckpointPlanner.transportUnlocks(Set.of(), regional.finished(FISHING_CONTEST), false);
		var access = new CheckpointPlanner.TravelAccess(false, false, false, false, false, false, false, false,
			false, false, FairyTravel.Access.NONE, ElfTravel.NONE, unlocked, true);
		return CheckpointPlanner.travelLeg(from, to, access);
	}

	private static final class Backpack
	{
		private final SkillGapReplayTest.Scenario game;
		private final List<Item> contents = new ArrayList<>();

		Backpack(SkillGapReplayTest.Scenario game) { this.game = game; }

		boolean has(int id) { return contents.stream().anyMatch(item -> item.getId() == id); }

		void add(int id) { add(id, 1); }

		void add(int id, int quantity)
		{
			contents.add(new Item(id, quantity));
			publish();
		}

		void use(int id, int quantity)
		{
			var item = contents.stream().filter(entry -> entry.getId() == id).findFirst().orElseThrow();
			assertTrue(item.getQuantity() >= quantity);
			contents.remove(item);
			if (item.getQuantity() > quantity) contents.add(new Item(id, item.getQuantity() - quantity));
			publish();
		}

		void fill()
		{
			while (contents.size() < 28) contents.add(new Item(ItemID.BRONZE_DAGGER, 1));
			publish();
		}

		void clearFiller()
		{
			contents.removeIf(item -> item.getId() == ItemID.BRONZE_DAGGER);
			publish();
		}

		private void publish()
		{
			assertTrue(contents.size() <= 28, "The observed action needs a free backpack slot");
			game.bag = contents.toArray(new Item[0]);
		}
	}
}
