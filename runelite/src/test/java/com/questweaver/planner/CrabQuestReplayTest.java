package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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

import static com.questhelper.questinfo.QuestHelperQuest.CRAB_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.TROUBLED_TORTUGANS;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class CrabQuestReplayTest
{
	private static final WorldPoint PANDEMONIUM = new WorldPoint(3061, 2985, 0);
	private static final WorldPoint DOGNOSE = new WorldPoint(3048, 2648, 0);
	private static final WorldPoint BEACH = new WorldPoint(3055, 2639, 0);
	private static final WorldPoint NET = new WorldPoint(3061, 2646, 0);
	static final List<Shell> SHELLS = List.of(
		new Shell(CQ_SHELL_THREE, ItemID.CRAB_SHELL_3, VarbitID.CRAB_SEASHELL_3, new WorldPoint(3051, 2634, 0)),
		new Shell(CQ_SHELL_SIX, ItemID.CRAB_SHELL_6, VarbitID.CRAB_SEASHELL_6, new WorldPoint(3063, 2642, 0)),
		new Shell(CQ_SHELL_ONE, ItemID.CRAB_SHELL_1, VarbitID.CRAB_SEASHELL_1, new WorldPoint(3059, 2648, 0)),
		new Shell(CQ_SHELL_SEVEN, ItemID.CRAB_SHELL_7, VarbitID.CRAB_SEASHELL_7, new WorldPoint(3040, 2636, 0)),
		new Shell(CQ_SHELL_FOUR, ItemID.CRAB_SHELL_4, VarbitID.CRAB_SEASHELL_4, new WorldPoint(3036, 2643, 0)),
		new Shell(CQ_SHELL_TWO, ItemID.CRAB_SHELL_2, VarbitID.CRAB_SEASHELL_2, new WorldPoint(3044, 2652, 0)),
		new Shell(CQ_SHELL_FIVE, ItemID.CRAB_SHELL_5, VarbitID.CRAB_SEASHELL_5, new WorldPoint(3050, 2655, 0)));
	static final List<Recruit> LEADERS = List.of(
		new Recruit(CQ_BAND_SEVEN, VarbitID.CRAB_RECRUITED_BANDMATE_7, new WorldPoint(3049, 2657, 0)),
		new Recruit(CQ_BAND_FOUR, VarbitID.CRAB_RECRUITED_BANDMATE_4, new WorldPoint(3054, 2656, 0)),
		new Recruit(CQ_BAND_TEN, VarbitID.CRAB_RECRUITED_BANDMATE_10, new WorldPoint(3047, 2656, 0)),
		new Recruit(CQ_BAND_THREE, VarbitID.CRAB_RECRUITED_BANDMATE_3, new WorldPoint(3040, 2649, 0)),
		new Recruit(CQ_BAND_ELEVEN, VarbitID.CRAB_RECRUITED_BANDMATE_11, new WorldPoint(3039, 2647, 0)),
		new Recruit(CQ_BAND_FIVE, VarbitID.CRAB_RECRUITED_BANDMATE_5, new WorldPoint(3037, 2647, 0)));

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void completesTheIslandQuestAndObservesSailingXpBeforeTroubledTortugans(AccountType account) throws Exception
	{
		var run = new Replay(account);
		run.game.position = PANDEMONIUM;
		run.game.questStates.put(CRAB_QUEST, 1);
		run.game.questStates.put(TROUBLED_TORTUGANS, 1);
		int sailing = Experience.getXpForLevel(45) - 500;
		int fishing = 9_612 + 76 * 50;
		run.game.xp.put(Skill.FISHING, fishing);
		run.game.xp.put(Skill.SAILING, Experience.getXpForLevel(40) - 1);
		run.game.assertSkillGap(CRAB_QUEST, Skill.SAILING, 40, 1);
		run.game.xp.put(Skill.SAILING, sailing);
		for (int slot = 0; slot < 24; slot++) run.add(ItemID.BRONZE_DAGGER);

		var forecast = run.at(CQ_SAIL, PANDEMONIUM);
		assertTrue(forecast.getCurrent().getInstruction().contains("Board"));
		assertTrue(forecast.getRoute().stream().anyMatch(entry -> entry.getQuest() == TROUBLED_TORTUGANS
			&& entry.getState() == TripPresentation.RouteState.UPCOMING));
		assertEquals(4, forecast.getPacking().getPack().leaveFree);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 1);
		run.at(CQ_SAIL, DOGNOSE);
		run.set(VarbitID.SAILING_BOARDED_BOAT, 0);
		run.at(CQ_BOTTLE, BEACH);
		run.set(VarbitID.CRAB_PUT_BACK_IN_INSTANCE, 1);
		run.set(VarbitID.CRAB_MAIN, 5);
		run.game.questStates.put(CRAB_QUEST, 0);
		run.at(CQ_TALK, BEACH);
		run.set(VarbitID.CRAB_MAIN, 25);

		run.collect(SHELLS.subList(0, 4));
		run.at(CQ_SHELL_BATCH, BEACH);
		run.handIn(SHELLS.subList(0, 4));
		run.set(VarbitID.CRAB_PUT_BACK_IN_INSTANCE, 0);
		run.at(CQ_BOTTLE, BEACH);
		run.set(VarbitID.CRAB_PUT_BACK_IN_INSTANCE, 1);
		run.collect(SHELLS.subList(4, 7));
		run.add(ItemID.CRAB_SHELL_BAD1);
		var finalShells = run.at(CQ_SHELLS_HAND, BEACH);
		assertEquals(28, run.game.bag.length);
		assertTrue(finalShells.getRoute().stream().noneMatch(entry -> entry.getState() == TripPresentation.RouteState.UPCOMING
			&& entry.getTitle().equals(CQ_SHELL_BATCH.title)));
		assertEquals(CQ_SHELLS_HAND, run.localRecommendation());
		run.handIn(SHELLS.subList(4, 7));
		run.remove(ItemID.CRAB_SHELL_BAD1);
		run.set(VarbitID.CRAB_MAIN, 35);

		run.at(CQ_NET, NET);
		run.add(ItemID.BIG_NET);
		run.fish(CQ_BOWSTRING, ItemID.CRAB_BOWSTRING);
		run.fish(CQ_BARREL, ItemID.CRAB_BARREL);
		run.fish(CQ_PLANK, ItemID.CRAB_PLANK);
		run.set(VarbitID.CRAB_FLOATSAM_HIDDEN, 3);
		run.remove(ItemID.CRAB_BOWSTRING);
		run.at(CQ_FLOTSAM, BEACH);
		run.set(VarbitID.CRAB_FLOATSAM_HIDDEN, 0);
		run.fish(CQ_BOWSTRING, ItemID.CRAB_BOWSTRING);
		run.at(CQ_INSTRUMENT, BEACH);
		run.remove(ItemID.CRAB_BOWSTRING);
		run.remove(ItemID.CRAB_BARREL);
		run.remove(ItemID.CRAB_PLANK);
		run.add(ItemID.CRAB_BASS);
		run.set(VarbitID.CRAB_MAIN, 40);
		run.at(CQ_SHOW, BEACH);
		run.remove(ItemID.CRAB_BASS);
		run.set(VarbitID.CRAB_MAIN, 45);
		run.at(CQ_PLAY, BEACH);
		run.set(VarbitID.CRAB_MAIN, 47);

		run.at(CQ_SHY, new WorldPoint(3044, 2653, 0));
		run.set(VarbitID.CRAB_SHY, 2);
		run.at(CQ_PENGUIN, new WorldPoint(3048, 2658, 0));
		run.set(VarbitID.CRAB_KICKED_PENGUIN, 1);
		for (var leader : LEADERS)
		{
			run.at(leader.stop, leader.site);
			assertEquals(leader.stop, run.localRecommendation());
			run.set(leader.flag, 1);
		}
		run.set(VarbitID.CRAB_PARTIAL_COMPLETE, 1);
		while (run.game.bag.length < 28) run.add(ItemID.BRONZE_DAGGER);
		assertEquals(1, run.at(CQ_FINISH, BEACH).getPacking().getPack().deposit);
		run.remove(ItemID.BRONZE_DAGGER);
		assertEquals(0, run.at(CQ_FINISH, BEACH).getPacking().getPack().deposit);
		assertEquals(sailing, run.game.observedXp(Skill.SAILING));
		assertEquals(fishing, run.game.observedXp(Skill.FISHING));

		run.set(VarbitID.CRAB_MAIN, 65);
		run.set(VarbitID.CRAB_PUT_BACK_IN_INSTANCE, 0);
		run.game.questStates.put(CRAB_QUEST, 2);
		run.game.assertSkillGap(TROUBLED_TORTUGANS, Skill.SAILING, 45, 500);
		run.add(ItemID.CRAB_SHELL_CONTAINER);
		when(run.game.client.getVarpValue(VarPlayerID.QP)).thenReturn(1);
		run.game.xp.merge(Skill.SAILING, 10_000, Integer::sum);
		run.game.xp.merge(Skill.FISHING, 3_000, Integer::sum);
		var next = run.game.observe();
		assertEquals(TROUBLED_TORTUGANS, next.getCurrent().getQuest());
		assertEquals(sailing + 10_000, run.game.observedXp(Skill.SAILING));
		assertEquals(fishing + 3_000, run.game.observedXp(Skill.FISHING));
	}

	private final class Replay
	{
		final SkillGapReplayTest.Scenario game;
		private final List<Item> backpack = new ArrayList<>();

		Replay(AccountType account) { game = new SkillGapReplayTest.Scenario(account, directory); }

		void set(int varbit, int value) { when(game.client.getVarbitValue(varbit)).thenReturn(value); }

		TripPresentation at(Stop stop, WorldPoint location) throws Exception
		{
			game.position = location;
			var view = game.observe();
			assertTrue(view.getRoute().stream().anyMatch(entry -> entry.getState() == TripPresentation.RouteState.CURRENT
				&& entry.getQuest() == CRAB_QUEST && entry.getTitle().equals(stop.title)),
				() -> "Expected " + stop + ", found " + view.getCurrent());
			return view;
		}

		Stop localRecommendation()
		{
			var inventory = backpack.stream().map(item -> new TripSupplies.Stack(item.getId(), item.getQuantity(), false))
				.collect(java.util.stream.Collectors.toList());
			var snapshot = new TripSupplies.Snapshot(inventory, List.of(), Optional.empty(), game.client.getAccountType().isIronman());
			return new RegionalRoute(game.client, snapshot, game.position).earlySailing.crab().get(0);
		}

		void collect(List<Shell> shells) throws Exception
		{
			for (var shell : shells)
			{
				at(shell.stop, shell.site);
				assertEquals(shell.stop, localRecommendation());
				add(shell.item);
			}
		}

		void handIn(List<Shell> shells)
		{
			for (var shell : shells)
			{
				remove(shell.item);
				set(shell.flag, 1);
			}
		}

		void fish(Stop stop, int item) throws Exception
		{
			at(stop, BEACH);
			assertTrue(backpack.stream().anyMatch(entry -> entry.getId() == ItemID.BIG_NET));
			add(item);
		}

		void add(int id)
		{
			assertTrue(backpack.size() < 28);
			backpack.add(new Item(id, 1));
			game.bag = backpack.toArray(new Item[0]);
		}

		void remove(int id)
		{
			var item = backpack.stream().filter(entry -> entry.getId() == id).findFirst().orElseThrow();
			backpack.remove(item);
			game.bag = backpack.toArray(new Item[0]);
		}
	}

	static final class Shell
	{
		final Stop stop;
		final int item, flag;
		final WorldPoint site;

		Shell(Stop stop, int item, int flag, WorldPoint site)
		{
			this.stop = stop;
			this.item = item;
			this.flag = flag;
			this.site = site;
		}
	}

	static final class Recruit
	{
		final Stop stop;
		final int flag;
		final WorldPoint site;

		Recruit(Stop stop, int flag, WorldPoint site)
		{
			this.stop = stop;
			this.flag = flag;
			this.site = site;
		}
	}
}
