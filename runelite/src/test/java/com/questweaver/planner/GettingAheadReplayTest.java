package com.questweaver.planner;

import com.questhelper.questhelpers.QuestHelper;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Experience;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.AT_FIRST_LIGHT;
import static com.questhelper.questinfo.QuestHelperQuest.GETTING_AHEAD;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GettingAheadReplayTest
{
	private static final WorldPoint DRAYNOR_BANK = new WorldPoint(3092, 3243, 0);
	private static final WorldPoint SARIM_FERRY = new WorldPoint(3055, 3245, 0);
	private static final WorldPoint LANDS_END_FERRY = new WorldPoint(1504, 3399, 0);
	private static final WorldPoint GORDON = new WorldPoint(1248, 3686, 0);
	private static final WorldPoint MARY = new WorldPoint(1237, 3678, 0);
	private static final WorldPoint FLOUR = new WorldPoint(1240, 3686, 1);
	private static final WorldPoint CATTLE_GATE = new WorldPoint(1257, 3686, 0);
	private static final WorldPoint CAVE_DOOR = new WorldPoint(1212, 3647, 0);
	private static final WorldPoint BEAST = new WorldPoint(1191, 10021, 0);
	private static final WorldPoint CAVE_EXIT = new WorldPoint(1190, 10029, 0);
	private static final WorldPoint CLAY_ROCK = new WorldPoint(1217, 3657, 0);
	private static final WorldPoint PLANK_SPAWN = new WorldPoint(1202, 3649, 0);
	private static final WorldPoint SINK = new WorldPoint(1240, 3677, 0);
	private static final WorldPoint KNIFE_SPAWN = new WorldPoint(1241, 3679, 0);
	private static final WorldPoint SEWING_SUPPLIES = new WorldPoint(1244, 3685, 1);
	private static final WorldPoint DYE_SHELVES = new WorldPoint(1240, 3688, 0);
	private static final WorldPoint HEAD_MOUNT = new WorldPoint(1240, 3683, 0);
	private static final WorldPoint WORKBENCH = new WorldPoint(1239, 3699, 0);

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void playsGettingAheadFromBaseLevelGateThroughObservedRewards(AccountType account) throws Exception
	{
		var replay = new Farm(account);
		replay.game.position = DRAYNOR_BANK;
		int baseConstruction = Experience.getXpForLevel(26);
		int baseCrafting = Experience.getXpForLevel(30);
		replay.game.xp.put(Skill.CRAFTING, baseCrafting);
		replay.game.xp.put(Skill.CONSTRUCTION, baseConstruction - 1);
		when(replay.game.client.getBoostedSkillLevel(Skill.CONSTRUCTION)).thenReturn(26);
		assertNull(replay.game.observe().getCurrent(), "A Construction boost cannot start Getting Ahead");
		replay.game.xp.put(Skill.CONSTRUCTION, baseConstruction);

		var crossing = replay.game.observe().getCurrent();
		assertEquals(GETTING_AHEAD, crossing.getQuest());
		assertEquals("Port Sarim north dock", crossing.getLocation());
		assertNull(replay.selected.get(), "The quest guide waits until the mainland crossing is complete");
		int coins = replay.count(ItemID.COINS);
		replay.game.position = SARIM_FERRY;
		replay.game.observe();
		assertTrue(replay.game.controller.inGameAdvice().stream()
			.anyMatch(line -> line.contains("ferry to Land's End with Veos")));
		// The public ferry boards at Port Sarim and arrives at Land's End without deducting a fare.
		replay.game.position = LANDS_END_FERRY;
		assertEquals(GA_START.location, replay.game.observe().getCurrent().getLocation());
		assertFalse(replay.game.controller.inGameAdvice().stream().anyMatch(line -> line.contains("ferry to")));
		assertEquals(coins, replay.count(ItemID.COINS));

		replay.at(GA_START, GORDON, 0);
		assertSame(GETTING_AHEAD.getQuestHelper(), replay.selected.get());
		replay.game.questStates.put(GETTING_AHEAD, 0);
		replay.stage = 2;
		replay.at(GA_MARY, MARY, 2);
		replay.stage = 4;

		var flour = replay.at(GA_FLOUR, FLOUR, 4);
		assertEquals(1, flour.leaveFree);
		replay.receive(ItemID.POT_FLOUR);
		replay.at(GA_TRACK, CATTLE_GATE, 4);
		replay.replace(ItemID.POT_FLOUR, ItemID.POT_EMPTY);
		replay.receive(ItemID.HAMMER);
		replay.stage = 6;

		var entry = replay.at(GA_ENTER, CAVE_DOOR, 6);
		assertTrue(entry.instructions.stream().anyMatch(line -> line.contains("Bring combat gear")));
		assertTrue(entry.entries.stream().anyMatch(item -> item.getItemId() == ItemID.TROUT
			&& item.getAction() == TripSupplies.Action.KEEP));
		assertEquals(ItemID.ADAMANT_SCIMITAR, replay.game.worn[0].getId());
		replay.inCave = true;
		replay.at(GA_FIGHT, BEAST, 6);
		replay.consume(ItemID.TROUT, 1);
		replay.stage = 14;
		replay.at(GA_EXIT, CAVE_EXIT, 14);
		replay.inCave = false;
		replay.game.position = CAVE_DOOR;

		if (account.isIronman())
		{
			var clay = replay.at(GA_CLAY, CLAY_ROCK, 14);
			assertTrue(clay.entries.stream().anyMatch(item -> item.getItemId() == ItemID.BRONZE_PICKAXE
				&& item.getAction() == TripSupplies.Action.OBTAIN));
			replay.receive(ItemID.BRONZE_PICKAXE);
			replay.receive(ItemID.CLAY);
			replay.at(GA_PLANKS, PLANK_SPAWN, 14);
			replay.receive(ItemID.WOODPLANK);
			replay.receive(ItemID.WOODPLANK);
		}
		replay.at(GA_REPORT, GORDON, 14);
		assertEquals(2, replay.count(ItemID.WOODPLANK));
		replay.stage = 16;
		replay.at(GA_MARY_PLAN, MARY, 16);
		replay.stage = 18;
		if (account.isIronman())
		{
			var soften = replay.at(GA_SOFTEN, SINK, 18);
			assertTrue(soften.entries.stream().anyMatch(item -> item.getItemId() == ItemID.BUCKET_EMPTY
				&& item.getAction() == TripSupplies.Action.OBTAIN));
			replay.receive(ItemID.BUCKET_EMPTY);
			replay.replace(ItemID.BUCKET_EMPTY, ItemID.BUCKET_WATER);
			replay.consume(ItemID.CLAY, 1);
			replay.replace(ItemID.BUCKET_WATER, ItemID.BUCKET_EMPTY);
			replay.receive(ItemID.SOFTCLAY);
		}
		replay.at(GA_SHAPE, KNIFE_SPAWN, 18);
		replay.receive(ItemID.KNIFE);
		replay.replace(ItemID.SOFTCLAY, ItemID.GA_CLAYHEAD);
		replay.stage = 20;
		replay.at(GA_SHOW_CLAY, GORDON, 20);
		assertEquals(1, replay.count(ItemID.GA_CLAYHEAD));
		replay.stage = 22;

		replay.at(GA_FUR, SEWING_SUPPLIES, 22);
		replay.receive(ItemID.NEEDLE);
		replay.receive(ItemID.THREAD, 1, true);
		if (account.isIronman())
		{
			// The player hunts a bear near the farm and returns to the same sewing supplies.
			assertEquals(ItemID.ADAMANT_SCIMITAR, replay.game.worn[0].getId());
			replay.receive(ItemID.FUR);
			replay.at(GA_FUR, SEWING_SUPPLIES, 22);
		}
		replay.consume(ItemID.FUR, 1);
		replay.consume(ItemID.THREAD, 1);
		replay.replace(ItemID.GA_CLAYHEAD, ItemID.GA_FURHEAD);
		replay.stage = 24;
		replay.at(GA_SHOW_FUR, GORDON, 24);
		assertEquals(1, replay.count(ItemID.GA_FURHEAD));
		replay.stage = 26;
		replay.at(GA_DYE, DYE_SHELVES, 26);
		replay.receive(ItemID.REDDYE);
		replay.consume(ItemID.REDDYE, 1);
		replay.replace(ItemID.GA_FURHEAD, ItemID.GA_BLOODHEAD);
		replay.stage = 28;
		replay.at(GA_SHOW_DYE, GORDON, 28);
		assertEquals(1, replay.count(ItemID.GA_BLOODHEAD));
		replay.stage = 30;

		var mount = replay.at(GA_MOUNT, HEAD_MOUNT, 30);
		if (account.isIronman())
		{
			assertEquals(6, outstandingNails(mount));
			replay.game.position = WORKBENCH;
			replay.receive(ItemID.POH_SAW);
			replay.receive(ItemID.NAILS_IRON, 20, true);
		}
		else
		{
			assertEquals(0, outstandingNails(mount));
			replay.consume(ItemID.NAILS_IRON, 1);
			assertEquals(1, outstandingNails(replay.at(GA_MOUNT, HEAD_MOUNT, 30)));
			replay.game.position = WORKBENCH;
			replay.receive(ItemID.NAILS_IRON, 20, true);
		}
		replay.at(GA_MOUNT, HEAD_MOUNT, 30);
		assertEquals(1, replay.count(ItemID.HAMMER));
		assertEquals(1, replay.count(ItemID.POH_SAW));
		replay.consume(ItemID.NAILS_IRON, 6);
		replay.consume(ItemID.WOODPLANK, 2);
		replay.consume(ItemID.GA_BLOODHEAD, 1);
		replay.stage = 32;

		var finish = replay.at(GA_FINISH, GORDON, 32);
		assertEquals(account.isIronman() ? 1 : 0, finish.leaveFree);
		assertEquals(0, replay.points);
		assertEquals(baseCrafting, replay.game.observedXp(Skill.CRAFTING));
		assertEquals(baseConstruction, replay.game.observedXp(Skill.CONSTRUCTION));
		replay.receive(ItemID.COINS, 3000, true);
		replay.points++;
		replay.game.xp.merge(Skill.CRAFTING, 4000, Integer::sum);
		replay.game.xp.merge(Skill.CONSTRUCTION, 3200, Integer::sum);
		replay.game.questStates.put(GETTING_AHEAD, 2);
		var completed = replay.game.observe();
		assertEquals(TripPresentation.Phase.COMPLETE, completed.getPhase());
		assertNull(completed.getCurrent());
		assertNull(replay.selected.get());
		assertTrue(replay.game.controller.inGameAdvice().isEmpty());
		assertEquals(1, replay.points);
		assertEquals(account.isIronman() ? 3000 : 3007, replay.count(ItemID.COINS));
		assertEquals(baseCrafting + 4000, replay.game.observedXp(Skill.CRAFTING));
		assertEquals(baseConstruction + 3200, replay.game.observedXp(Skill.CONSTRUCTION));
	}

	@Test
	void constructionRewardOpensAtFirstLightOnlyWhenTheXpIsObserved() throws Exception
	{
		var replay = new Farm(AccountType.IRONMAN);
		int construction = Experience.getXpForLevel(26);
		replay.stage = 32;
		replay.game.questStates.put(GETTING_AHEAD, 0);
		replay.game.questStates.put(AT_FIRST_LIGHT, 1);
		replay.game.xp.put(Skill.CONSTRUCTION, construction);
		var projected = replay.game.observe();
		assertEquals(GETTING_AHEAD, projected.getCurrent().getQuest());
		assertTrue(projected.getRoute().stream().anyMatch(stop -> stop.getQuest() == AT_FIRST_LIGHT
			&& stop.getState() == TripPresentation.RouteState.UPCOMING));

		replay.game.questStates.put(GETTING_AHEAD, 2);
		assertNull(replay.game.observe().getCurrent(), "A quest completion flag cannot stand in for observed XP");
		replay.game.xp.merge(Skill.CONSTRUCTION, 3200, Integer::sum);
		assertEquals(AT_FIRST_LIGHT, replay.game.observe().getCurrent().getQuest());
	}

	private static int outstandingNails(TripSupplies.Pack pack)
	{
		return pack.entries.stream().filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN
			&& entry.getItemId() == ItemID.NAILS_IRON).mapToInt(TripSupplies.Entry::getQuantity).sum();
	}

	private final class Farm
	{
		final SkillGapReplayTest.Scenario game;
		final AtomicReference<QuestHelper> selected = new AtomicReference<>();
		private int stage;
		private int points;
		private boolean inCave;

		Farm(AccountType account)
		{
			game = new SkillGapReplayTest.Scenario(account, directory);
			game.position = GORDON;
			game.questStates.put(GETTING_AHEAD, 1);
			game.worn = new Item[]{new Item(ItemID.ADAMANT_SCIMITAR, 1)};
			when(game.client.getVarbitValue(VarbitID.GA)).thenAnswer(call -> stage);
			when(game.client.getVarpValue(VarPlayerID.QP)).thenAnswer(call -> points);
			when(game.guides.getSelectedQuest()).thenAnswer(call -> selected.get());
			doAnswer(call -> {
				selected.set(call.getArgument(0));
				return null;
			}).when(game.guides).startTripQuest(any(QuestHelper.class));
			doAnswer(call -> {
				selected.set(null);
				return null;
			}).when(game.guides).shutDownQuest(false);
			receive(ItemID.TROUT);
			if (!account.isIronman())
			{
				receive(ItemID.SOFTCLAY);
				receive(ItemID.WOODPLANK);
				receive(ItemID.WOODPLANK);
				receive(ItemID.FUR);
				receive(ItemID.POH_SAW);
				receive(ItemID.NAILS_IRON, 6, true);
				receive(ItemID.COINS, 7, true);
			}
		}

		TripSupplies.Pack at(Stop expected, WorldPoint destination, int expectedStage) throws Exception
		{
			assertEquals(expectedStage, stage);
			assertEquals(inCave, destination.getY() > 10_000, "Enter or leave through the observed cave exit");
			game.position = destination;
			var snapshot = game.observe();
			assertEquals(GETTING_AHEAD, snapshot.getCurrent().getQuest());
			assertEquals(expected.title, snapshot.getRoute().stream()
				.filter(stop -> stop.getState() == TripPresentation.RouteState.CURRENT)
				.findFirst().orElseThrow().getTitle());
			assertTrue(snapshot.getCurrent().isCheckpoint());
			return snapshot.getPacking().getPack();
		}

		int count(int itemId)
		{
			return Arrays.stream(game.bag).filter(item -> item.getId() == itemId).mapToInt(Item::getQuantity).sum();
		}

		void receive(int itemId)
		{
			receive(itemId, 1, false);
		}

		void receive(int itemId, int quantity, boolean stackable)
		{
			var contents = new ArrayList<>(Arrays.asList(game.bag));
			if (stackable)
			{
				quantity += count(itemId);
				contents.removeIf(item -> item.getId() == itemId);
			}
			contents.add(new Item(itemId, quantity));
			assertTrue(contents.size() <= 28, "The item or reward must fit the backpack");
			game.bag = contents.toArray(new Item[0]);
		}

		void replace(int consumed, int received)
		{
			consume(consumed, 1);
			receive(received);
		}

		void consume(int itemId, int quantity)
		{
			assertTrue(count(itemId) >= quantity, "Must carry " + quantity + " of item " + itemId);
			var remaining = new ArrayList<Item>();
			int needed = quantity;
			for (var item : game.bag)
			{
				if (item.getId() != itemId || needed == 0)
				{
					remaining.add(item);
					continue;
				}
				int used = Math.min(needed, item.getQuantity());
				needed -= used;
				if (used < item.getQuantity())
					remaining.add(new Item(itemId, item.getQuantity() - used));
			}
			game.bag = remaining.toArray(new Item[0]);
		}
	}
}
