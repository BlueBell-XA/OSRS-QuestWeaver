package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Experience;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.CURRENT_AFFAIRS;
import static com.questhelper.questinfo.QuestHelperQuest.PRYING_TIMES;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static com.questweaver.planner.TripSupplies.Action.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PryingTimesReplayTest
{
	private static final WorldPoint STEVE = new WorldPoint(3050, 2966, 0);
	private static final WorldPoint SARIM = new WorldPoint(3051, 3193, 0);
	private static final WorldPoint SARIM_LEDGER = new WorldPoint(3028, 3194, 0);
	private static final WorldPoint HOME = new WorldPoint(3070, 2987, 0);
	private static final WorldPoint HOME_LEDGER = new WorldPoint(3061, 2985, 0);
	private static final WorldPoint THURGO = new WorldPoint(3000, 3145, 0);
	private static final WorldPoint SEA_CRATE = new WorldPoint(3013, 2998, 0);
	private static final WorldPoint CHEST = new WorldPoint(3048, 2965, 0);

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void turnsBeginnerCourierXpIntoACompletedQuestAndTheNextSailingGap(AccountType account) throws Exception
	{
		var run = new Replay(account);
		int startingSailing = 400 + 16 * 78;
		int smithing = Experience.getXpForLevel(30);
		int preparationSmithing = account.isIronman() ? 35 : 0;
		run.game.xp.put(Skill.SAILING, startingSailing);
		run.game.xp.put(Skill.SMITHING, smithing);
		run.game.xp.put(Skill.COOKING, Experience.getXpForLevel(10));
		run.game.xp.put(Skill.FISHING, Experience.getXpForLevel(10));
		run.game.questStates.put(PRYING_TIMES, 1);
		run.game.questStates.put(CURRENT_AFFAIRS, 1);
		when(run.game.client.getVarpValue(VarPlayerID.QP)).thenReturn(2);
		run.add(ItemID.SAILING_LOG, 1);
		run.at(PT_START, STEVE);
		run.game.questStates.put(PRYING_TIMES, 0);
		run.stage(5);
		run.at(PT_TASK, STEVE);
		// A different task already occupies the first slot. Its flags cannot advance Steve's task.
		run.set(VarbitID.PORT_TASK_SLOT_0_ID, 901);
		run.set(VarbitID.PORT_TASK_SLOT_0_CARGO_DELIVERED, 1);
		run.set(VarbitID.PORT_TASK_EXTRA_SLOTS_UNLOCKED, 1);
		run.set(VarbitID.PORT_TASK_SLOT_1_ID, 600);
		run.at(PT_SARIM, HOME);
		run.aboard(true, 1);
		run.at(PT_SARIM, SARIM);
		run.aboard(true, 0);
		run.at(PT_SARIM, SARIM);
		run.aboard(false, 0);
		run.at(PT_COLLECT, SARIM_LEDGER);
		run.set(VarbitID.PORT_TASK_SLOT_1_CARGO_TAKEN, 1);
		run.set(VarbitID.SAILING_CARRYING_CARGO, 1);
		var worn = run.game.client.getItemContainer(InventoryID.WORN);
		int weaponSlot = EquipmentInventorySlot.WEAPON.getSlotIdx();
		when(worn.getItem(weaponSlot)).thenReturn(new Item(ItemID.PRYING_TIMES_CARGO_CRATE, 1));
		assertEquals(0, run.at(PT_LOAD, SARIM_LEDGER).getPacking().getPack().leaveFree);
		run.aboard(true, 0);
		run.at(PT_LOAD, SARIM);
		run.set(VarbitID.SAILING_CARRYING_CARGO, 0);
		when(worn.getItem(weaponSlot)).thenReturn(null);
		run.at(PT_CARGO_SAIL, HOME);
		run.aboard(true, 1);
		run.at(PT_UNLOAD, HOME);
		run.set(VarbitID.SAILING_CARRYING_CARGO, 1);
		when(worn.getItem(weaponSlot)).thenReturn(new Item(ItemID.PRYING_TIMES_CARGO_CRATE, 1));
		assertEquals(0, run.at(PT_DELIVER, HOME).getPacking().getPack().leaveFree);
		run.aboard(false, 1);
		run.at(PT_DELIVER, HOME_LEDGER);
		assertEquals(startingSailing, run.game.observedXp(Skill.SAILING));
		run.set(VarbitID.SAILING_CARRYING_CARGO, 0);
		when(worn.getItem(weaponSlot)).thenReturn(null);
		run.set(VarbitID.PORT_TASK_SLOT_1_CARGO_DELIVERED, 1);
		run.stage(10);
		run.game.xp.merge(Skill.SAILING, 150, Integer::sum);
		run.at(PT_REPORT, STEVE);
		run.stage(15);

		if (account.isIronman())
		{
			var pack = run.at(PT_TO_THURGO, HOME_LEDGER).getPacking().getPack();
			assertEquals(1, quantity(pack, OBTAIN, ItemID.HAMMER));
			assertEquals(1, quantity(pack, OBTAIN, ItemID.STEEL_BAR));
			assertEquals(1, quantity(pack, OBTAIN, ItemID.REDBERRY_PIE));
			// Take the local hammer, then make the two consumables from available ingredients on the mainland.
			run.add(ItemID.HAMMER, 1);
			run.add(ItemID.IRON_ORE, 2);
			run.add(ItemID.COAL, 4);
			run.add(ItemID.PIE_SHELL, 1);
			run.add(ItemID.REDBERRIES, 1);
			run.aboard(true, 1);
			run.at(PT_TO_THURGO, SARIM);
			run.aboard(false, 0);
			assertTrue(Experience.getLevelForXp(run.game.observedXp(Skill.SMITHING)) >= 30);
			for (int bar = 0; bar < 2; bar++)
			{
				run.consume(ItemID.IRON_ORE);
				run.consume(ItemID.COAL);
				run.consume(ItemID.COAL);
				run.add(ItemID.STEEL_BAR, 1);
			}
			// Two bars account for both 17.5 XP awards using the client's integer XP total.
			run.game.xp.merge(Skill.SMITHING, preparationSmithing, Integer::sum);
			assertTrue(Experience.getLevelForXp(run.game.observedXp(Skill.COOKING)) >= 10);
			run.consume(ItemID.PIE_SHELL);
			run.consume(ItemID.REDBERRIES);
			run.add(ItemID.REDBERRY_PIE, 1);
			run.game.xp.merge(Skill.COOKING, 78, Integer::sum);
		}
		else
		{
			run.game.bankOpen = true;
			run.game.bank = new Item[]{new Item(ItemID.HAMMER, 1), new Item(ItemID.STEEL_BAR, 1), new Item(ItemID.REDBERRY_PIE, 1)};
			var pack = run.at(PT_TO_THURGO, new WorldPoint(3050, 2982, 0)).getPacking().getPack();
			for (var item : run.game.bank)
			{
				assertEquals(1, quantity(pack, WITHDRAW, item.getId()));
				run.add(item.getId(), 1);
			}
			run.game.bank = new Item[0];
			run.game.bankOpen = false;
			run.aboard(true, 1);
			run.at(PT_TO_THURGO, SARIM);
			run.aboard(false, 0);
		}

		run.at(PT_THURGO, THURGO);
		assertTrue(run.has(ItemID.HAMMER));
		run.consume(ItemID.STEEL_BAR);
		run.consume(ItemID.REDBERRY_PIE);
		run.add(ItemID.SAILING_CHARTING_CROWBAR, 1);
		run.stage(20);
		run.at(PT_KEY_PASSAGE, SARIM);
		run.aboard(true, 0);
		run.at(PT_KEY_PASSAGE, HOME);
		run.aboard(false, 1);
		run.at(PT_KEY, STEVE);
		run.stage(25);
		run.at(PT_TEST_SAIL, HOME);
		run.aboard(true, 1);
		run.at(PT_TEST, SEA_CRATE);
		run.add(ItemID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES, 1);
		// Drink at the home mooring so the player can disembark when the troll appears.
		run.aboard(false, 1);
		run.at(PT_STOUT_BOARD, HOME);
		run.aboard(true, 1);
		run.at(PT_STOUT, HOME);
		assertEquals(startingSailing + 150, run.game.observedXp(Skill.SAILING));
		run.consume(ItemID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES);
		run.set(VarbitID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES_COMPLETE, 1);
		run.game.xp.merge(Skill.SAILING, 75, Integer::sum);
		run.aboard(false, 1);
		run.at(PT_TEST_REPORT, STEVE);
		run.stage(30);
		run.add(ItemID.POT_EMPTY, 28 - run.game.bag.length);
		assertEquals(1, run.at(PT_FINISH, CHEST).getPacking().getPack().deposit);
		run.consume(ItemID.POT_EMPTY);
		assertEquals(0, run.at(PT_FINISH, CHEST).getPacking().getPack().deposit);
		assertEquals(smithing + preparationSmithing, run.game.observedXp(Skill.SMITHING));
		assertEquals(startingSailing + 225, run.game.observedXp(Skill.SAILING));

		run.game.questStates.put(PRYING_TIMES, 2);
		run.addStack(ItemID.SAWMILL_COUPON_OAK, 25);
		when(run.game.client.getVarpValue(VarPlayerID.QP)).thenReturn(3);
		run.game.xp.merge(Skill.SAILING, 800, Integer::sum);
		run.game.xp.merge(Skill.SMITHING, 1_000, Integer::sum);
		assertEquals(smithing + preparationSmithing + 1_000, run.game.observedXp(Skill.SMITHING));
		int remaining = Experience.getXpForLevel(22) - (startingSailing + 1_025);
		run.game.assertSkillGap(CURRENT_AFFAIRS, Skill.SAILING, 22, remaining);
	}

	private static int quantity(TripSupplies.Pack pack, TripSupplies.Action action, int id)
	{
		return pack.entries.stream().filter(item -> item.getAction() == action && item.getItemId() == id)
			.mapToInt(TripSupplies.Entry::getQuantity).sum();
	}

	private final class Replay
	{
		final SkillGapReplayTest.Scenario game;
		private final List<Item> bag = new ArrayList<>();

		Replay(AccountType account) { game = new SkillGapReplayTest.Scenario(account, directory); }
		void stage(int value) { set(VarbitID.QUEST_PRY, value); }
		void set(int flag, int value) { when(game.client.getVarbitValue(flag)).thenReturn(value); }

		void aboard(boolean aboard, int dock)
		{
			set(VarbitID.SAILING_BOARDED_BOAT, aboard ? 1 : 0);
			set(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK, dock);
		}

		TripPresentation at(Stop stop, WorldPoint site) throws Exception
		{
			game.position = site;
			var view = game.observe();
			assertNotNull(view.getCurrent(), () -> "Expected " + stop);
			assertEquals(PRYING_TIMES, view.getCurrent().getQuest());
			assertEquals(stop.title, view.getRoute().stream().filter(entry -> entry.getQuest() == PRYING_TIMES
				&& entry.getState() == TripPresentation.RouteState.CURRENT).findFirst().orElseThrow().getTitle());
			return view;
		}

		void add(int id, int quantity)
		{
			assertTrue(bag.size() + quantity <= 28);
			for (int i = 0; i < quantity; i++) bag.add(new Item(id, 1));
			observeBag();
		}

		void addStack(int id, int quantity)
		{
			assertTrue(bag.size() < 28);
			bag.add(new Item(id, quantity));
			observeBag();
		}

		boolean has(int id) { return bag.stream().anyMatch(item -> item.getId() == id); }

		void consume(int id)
		{
			bag.remove(bag.stream().filter(item -> item.getId() == id).findFirst().orElseThrow());
			observeBag();
		}

		void observeBag() { game.bag = bag.toArray(new Item[0]); }
	}
}
