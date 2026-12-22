package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Experience;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class AsgarniaRewardReplayTest
{
	private static final WorldPoint DORIC = new WorldPoint(2951, 3451, 0);
	private static final WorldPoint THURGO = new WorldPoint(3000, 3145, 0);
	private static final WorldPoint BLURITE = new WorldPoint(3049, 9566, 0);
	private static final WorldPoint SQUIRE = new WorldPoint(2978, 3341, 0);
	private static final WorldPoint PLATEAU = new WorldPoint(3361, 3147, 0);
	private static final WorldPoint FOUNDRY = new WorldPoint(3366, 11485, 0);
	private static final WorldPoint PORT_SARIM = new WorldPoint(3051, 3193, 0);
	private static final WorldPoint STEVE = new WorldPoint(3050, 2966, 0);

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void observedDoricKnightAndFoundryRewardsOpenThePryingTimesGate(AccountType account) throws Exception
	{
		var replay = new Replay(account, directory);
		var game = replay.game;
		game.questStates.put(DORICS_QUEST, 1);
		game.questStates.put(THE_KNIGHTS_SWORD, 0);
		game.questStates.put(SLEEPING_GIANTS, 1);
		game.questStates.put(PRYING_TIMES, 1);
		when(game.client.getVarpValue(QuestVarPlayer.QUEST_THE_KNIGHTS_SWORD.getId())).thenReturn(6);
		game.xp.put(Skill.MINING, 0);
		game.xp.put(Skill.SMITHING, 0);
		game.xp.put(Skill.SAILING, Experience.getXpForLevel(12));
		replay.add(ItemID.BRONZE_PICKAXE, 1);
		replay.add(ItemID.CLAY, 6);
		replay.add(ItemID.COPPER_ORE, 4);
		replay.add(ItemID.IRON_ORE, 2);
		replay.add(ItemID.IRON_BAR, 2);
		replay.add(ItemID.HAMMER, 1);

		var opening = replay.at(DORIC_DELIVER, DORIC);
		assertTrue(opening.getRoute().stream().anyMatch(row -> row.getQuest() == THE_KNIGHTS_SWORD
			&& row.getState() == TripPresentation.RouteState.UPCOMING && row.getTitle().equals(KNIGHT_ORE.title)));
		assertEquals(0, game.observedXp(Skill.MINING));
		replay.use(ItemID.CLAY, 6);
		replay.use(ItemID.COPPER_ORE, 4);
		replay.use(ItemID.IRON_ORE, 2);
		game.questStates.put(DORICS_QUEST, 2);
		game.assertSkillGap(THE_KNIGHTS_SWORD, Skill.MINING, 10, Experience.getXpForLevel(10));
		replay.reward(DORICS_QUEST, Skill.MINING, 1_300);
		replay.add(ItemID.COINS, 180);

		replay.at(KNIGHT_ORE, BLURITE);
		assertTrue(Experience.getLevelForXp(game.observedXp(Skill.MINING)) >= 10);
		assertEquals(1, replay.quantity(ItemID.BRONZE_PICKAXE));
		replay.add(ItemID.BLURITE_ORE, 1);
		replay.at(KNIGHT_FORGE, THURGO);
		replay.use(ItemID.BLURITE_ORE, 1);
		replay.use(ItemID.IRON_BAR, 2);
		replay.add(ItemID.FALADIAN_SWORD, 1);
		replay.at(KNIGHT_FINISH, SQUIRE);
		replay.use(ItemID.FALADIAN_SWORD, 1);
		game.questStates.put(THE_KNIGHTS_SWORD, 2);
		game.assertSkillGap(SLEEPING_GIANTS, Skill.SMITHING, 15, Experience.getXpForLevel(15));
		replay.reward(THE_KNIGHTS_SWORD, Skill.SMITHING, 12_725);

		replay.add(ItemID.OAK_LOGS, 3);
		replay.add(ItemID.NAILS_BRONZE, 10);
		replay.add(ItemID.WOOL, 1);
		replay.add(ItemID.CHISEL, 1);
		replay.at(FDR_START, PLATEAU);
		assertTrue(Experience.getLevelForXp(game.observedXp(Skill.SMITHING)) >= 15);
		assertTrue(Experience.getLevelForXp(game.observedXp(Skill.SMITHING)) < 30);
		game.questStates.put(SLEEPING_GIANTS, 0);
		replay.varbit(VarbitID.SLEEPING_GIANTS, 5);
		replay.at(FDR_KOVAC, PLATEAU);
		replay.varbit(VarbitID.SLEEPING_GIANTS, 10);
		replay.at(FDR_ENTER, new WorldPoint(3361, 3150, 0));
		replay.varbit(VarbitID.SLEEPING_GIANTS, 15);
		replay.at(FDR_REPAIR_WHEEL, FOUNDRY);
		replay.use(ItemID.OAK_LOGS, 2);
		replay.use(ItemID.NAILS_BRONZE, 5);
		replay.use(ItemID.WOOL, 1);
		replay.varbit(VarbitID.SLEEPING_GIANTS_REPAIR_POLISH, 2);
		replay.at(FDR_REPAIR_GRIND, FOUNDRY);
		assertEquals(1, replay.quantity(ItemID.CHISEL));
		replay.varbit(VarbitID.SLEEPING_GIANTS_REPAIR_GRIND, 2);
		replay.at(FDR_REPAIR_HAMMER, FOUNDRY);
		replay.use(ItemID.OAK_LOGS, 1);
		replay.use(ItemID.NAILS_BRONZE, 5);
		replay.varbit(VarbitID.SLEEPING_GIANTS_REPAIR_HAMMER, 2);
		replay.varbit(VarbitID.SLEEPING_GIANTS, 20);
		replay.at(FDR_REPAIRS_DONE, FOUNDRY);
		replay.varbit(VarbitID.SLEEPING_GIANTS, 25);
		replay.at(FDR_COMMISSION, FOUNDRY);
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 10);

		replay.add(ItemID.POT_EMPTY, 5);
		var crate = replay.at(FDR_CRATE, FOUNDRY).getPacking().getPack();
		assertEquals(9, replay.bag.size());
		assertEquals(20, crate.leaveFree);
		assertEquals(1, crate.deposit);
		game.bankOpen = true;
		replay.use(ItemID.POT_EMPTY, 1);
		game.bank = new Item[]{new Item(ItemID.POT_EMPTY, 1)};
		game.bankOpen = false;
		assertEquals(0, replay.at(FDR_CRATE, FOUNDRY).getPacking().getPack().deposit);
		assertEquals(20, 28 - replay.bag.size());
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 20);
		replay.varbit(VarbitID.GIANTS_FOUNDRY_BRONZE_COUNT, 10);
		var fill = replay.at(FDR_FILL, FOUNDRY).getPacking().getPack();
		assertTrue(fill.instructions.stream().anyMatch(line -> line.contains("18 bars")));
		replay.varbit(VarbitID.GIANTS_FOUNDRY_IRON_COUNT, 18);
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 25);
		replay.at(FDR_MOULD_TALK, FOUNDRY);
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 30);
		replay.at(FDR_MOULD, FOUNDRY);
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 35);
		replay.at(FDR_POUR_TALK, FOUNDRY);
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 40);
		replay.at(FDR_POUR, FOUNDRY);
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 45);
		replay.at(FDR_WATER, FOUNDRY);
		replay.add(ItemID.BUCKET_WATER, 1);
		replay.at(FDR_TAKE, FOUNDRY);
		replay.use(ItemID.BUCKET_WATER, 1);
		replay.add(ItemID.BUCKET_EMPTY, 1);
		replay.add(ItemID.GIANTS_FOUNDRY_PREFORM, 1);
		replay.varbit(VarbitID.SLEEPING_GIANTS_TUTORIAL, 50);
		replay.at(FDR_SHAPE_HAMMER, FOUNDRY);
		replay.varbit(VarbitID.GIANTS_FOUNDRY_PREFORM_COMPLETION, 333);
		replay.at(FDR_SHAPE_GRIND, FOUNDRY);
		replay.varbit(VarbitID.GIANTS_FOUNDRY_PREFORM_COMPLETION, 666);
		replay.at(FDR_SHAPE_POLISH, FOUNDRY);
		replay.varbit(VarbitID.GIANTS_FOUNDRY_PREFORM_COMPLETION, 1_000);
		replay.at(FDR_FINISH, FOUNDRY);
		assertEquals(12_725, game.observedXp(Skill.SMITHING));
		replay.use(ItemID.GIANTS_FOUNDRY_PREFORM, 1);
		game.questStates.put(SLEEPING_GIANTS, 2);
		game.assertSkillGap(PRYING_TIMES, Skill.SMITHING, 30, Experience.getXpForLevel(30) - 12_725);
		replay.reward(SLEEPING_GIANTS, Skill.SMITHING, 6_000);
		var departure = game.observe();
		assertEquals(PRYING_TIMES, departure.getCurrent().getQuest());
		assertEquals("Giants’ Foundry exit", departure.getCurrent().getLocation());
		assertTrue(game.controller.inGameAdvice().stream().anyMatch(line -> line.contains("Leave Giants’ Foundry")));
		var passage = replay.at(PT_START_PASSAGE, PORT_SARIM);
		assertEquals("Captain Tobias at Port Sarim", passage.getCurrent().getLocation());
		assertTrue(passage.getCurrent().getInstruction().contains("30 coins"));
		replay.use(ItemID.COINS, 30);
		replay.at(PT_START, STEVE);
		assertEquals(150, replay.quantity(ItemID.COINS));
		assertEquals(18_725, game.observedXp(Skill.SMITHING));
		assertEquals(3, replay.points);
	}

	@Test
	void anObservedGiantDwarfCompletionSendsTheKnightToThurgo() throws Exception
	{
		var replay = new Replay(AccountType.NORMAL, directory);
		replay.game.questStates.put(THE_KNIGHTS_SWORD, 0);
		when(replay.game.client.getVarpValue(QuestVarPlayer.QUEST_THE_KNIGHTS_SWORD.getId())).thenReturn(1);
		replay.at(KNIGHT_PIE, THURGO);
		replay.game.questStates.put(THE_GIANT_DWARF, 1);
		replay.game.xp.put(Skill.MAGIC, 0);
		replay.at(KNIGHT_RELDO, new WorldPoint(3211, 3494, 0));
	}

	private static final class Replay
	{
		final SkillGapReplayTest.Scenario game;
		final List<Item> bag = new ArrayList<>();
		int points;

		Replay(AccountType account, Path directory)
		{
			game = new SkillGapReplayTest.Scenario(account, directory);
			when(game.client.getVarpValue(VarPlayerID.QP)).thenAnswer(call -> points);
		}

		TripPresentation at(Stop stop, WorldPoint location) throws Exception
		{
			game.position = location;
			var trip = game.observe();
			assertNotNull(trip.getCurrent(), trip::getNotice);
			assertTrue(trip.getRoute().stream().anyMatch(row -> row.getState() == TripPresentation.RouteState.CURRENT
				&& row.getQuest() == stop.quest && row.getTitle().equals(stop.title)), () -> "Expected " + stop + ", got " + trip.getCurrent());
			return trip;
		}

		void varbit(int id, int value)
		{
			when(game.client.getVarbitValue(id)).thenReturn(value);
		}

		void reward(QuestHelperQuest quest, Skill skill, int xp)
		{
			assertEquals(2, game.questStates.get(quest).intValue());
			game.xp.merge(skill, xp, Integer::sum);
			points++;
		}

		void add(int id, int count)
		{
			boolean stackable = id == ItemID.NAILS_BRONZE || id == ItemID.COINS;
			assertTrue(bag.size() + (stackable ? 1 : count) <= 28);
			if (stackable) bag.add(new Item(id, count));
			else for (int i = 0; i < count; i++) bag.add(new Item(id, 1));
			game.bag = bag.toArray(new Item[0]);
		}

		int quantity(int id)
		{
			return bag.stream().filter(item -> item.getId() == id).mapToInt(Item::getQuantity).sum();
		}

		void use(int id, int count)
		{
			assertTrue(quantity(id) >= count);
			for (int i = 0; count > 0; )
			{
				Item item = bag.get(i);
				if (item.getId() != id)
				{
					i++;
					continue;
				}
				int used = Math.min(count, item.getQuantity());
				if (used == item.getQuantity()) bag.remove(i);
				else bag.set(i, new Item(id, item.getQuantity() - used));
				count -= used;
			}
			game.bag = bag.toArray(new Item[0]);
		}
	}
}
