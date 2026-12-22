package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Experience;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.NPC;
import net.runelite.api.Skill;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.questhelper.questinfo.QuestHelperQuest.CURRENT_AFFAIRS;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static com.questweaver.planner.TripSupplies.Action.KEEP;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CurrentAffairsReplayTest
{
	private static final WorldPoint HOME_LEDGER = new WorldPoint(3061, 2985, 0);
	private static final WorldPoint CATHERBY = new WorldPoint(2796, 3412, 0);
	private static final WorldPoint ARHEIN = new WorldPoint(2803, 3430, 0);
	private static final WorldPoint COUNCIL = new WorldPoint(2825, 3454, 0);
	private static final WorldPoint HARRY = new WorldPoint(2831, 3444, 0);
	private static final WorldPoint RIPPLE = new WorldPoint(2835, 3418, 0);
	private static final WorldPoint DUCK_END = new WorldPoint(2802, 3322, 0);
	private static final int[] FORM_ANSWERS = {VarbitID.CURRENT_AFFAIRS_FORM_Q1, VarbitID.CURRENT_AFFAIRS_FORM_Q2,
		VarbitID.CURRENT_AFFAIRS_FORM_Q3, VarbitID.CURRENT_AFFAIRS_FORM_Q4, VarbitID.CURRENT_AFFAIRS_FORM_Q5,
		VarbitID.CURRENT_AFFAIRS_FORM_Q6, VarbitID.CURRENT_AFFAIRS_FORM_Q7, VarbitID.CURRENT_AFFAIRS_FORM_Q8};

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void sailsFromTheCourierHandoffAndChartsTheCatherbyCurrent(AccountType account) throws Exception
	{
		var run = new Replay(account);
		run.game.questStates.put(CURRENT_AFFAIRS, 1);
		when(run.game.client.getVarpValue(VarPlayerID.QP)).thenReturn(3);
		int fishing = Experience.getXpForLevel(10);
		run.game.xp.put(Skill.FISHING, fishing);
		run.game.xp.put(Skill.SAILING, 2_673);
		run.add(ItemID.COINS, 50);

		int sailingGate = Experience.getXpForLevel(22);
		run.game.assertSkillGap(CURRENT_AFFAIRS, Skill.SAILING, 22, sailingGate - 2_673);
		run.game.xp.put(Skill.SAILING, sailingGate);
		int sailing = run.game.observedXp(Skill.SAILING);

		var departure = run.at(CA_CATHERBY, HOME_LEDGER);
		assertTrue(departure.getCurrent().getInstruction().contains("Board"));
		assertEquals(50, departure.getPacking().getPack().entries.stream().filter(entry -> entry.getItemId() == ItemID.COINS
			&& entry.getAction() == KEEP).mapToInt(TripSupplies.Entry::getQuantity).sum());
		run.aboard(true, 1);
		run.at(CA_CATHERBY, CATHERBY);
		run.aboard(true, 6);
		run.at(CA_CATHERBY, CATHERBY);
		run.aboard(false, 6);
		run.at(CA_START, ARHEIN);
		run.game.questStates.put(CURRENT_AFFAIRS, 0);
		run.stage(5);
		run.at(CA_COUNCIL, COUNCIL);
		run.add(ItemID.CURRENT_AFFAIRS_FORM, 1);
		run.stage(10);
		run.at(CA_CHARCOAL, new WorldPoint(2827, 3453, 0));
		run.add(ItemID.CHARCOAL, 1);
		run.at(CA_FILL, COUNCIL);
		// The same saved responses remain in the quest state when the player returns to the council.
		for (int index = 0; index < FORM_ANSWERS.length; index++) run.set(FORM_ANSWERS[index], 1 + index % 3);
		run.at(CA_FORM, COUNCIL);
		run.set(VarbitID.CURRENT_AFFAIRS_FORM_GIVEN, 1);
		run.at(CA_FORM_REPORT, COUNCIL);
		run.remove(ItemID.CURRENT_AFFAIRS_FORM);
		run.stage(15);
		run.at(CA_MAYOR_ASK, ARHEIN);
		run.stage(20);
		run.at(CA_KIT, HARRY);
		run.remove(ItemID.COINS);
		run.add(ItemID.TINY_NET, 1);
		run.add(ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL, 1);
		run.set(VarbitID.CURRENT_AFFAIRS_KIT_PURCHASED, 1);
		if (account.isIronman())
		{
			run.remove(ItemID.TINY_NET);
			run.remove(ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL);
			var replacement = run.at(CA_KIT, HARRY).getPacking().getPack();
			assertTrue(replacement.entries.stream().noneMatch(item -> item.getItemId() == ItemID.COINS));
			run.add(ItemID.TINY_NET, 1);
			run.add(ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL, 1);
		}
		run.at(CA_CATCH, HARRY);
		assertTrue(run.has(ItemID.TINY_NET));
		run.remove(ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL);
		run.add(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY, 1);
		run.at(CA_MAYOR_SHOW, ARHEIN);
		run.stage(25);
		if (account.isIronman())
		{
			run.remove(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY);
			run.at(CA_MAYOR_RECOVER, ARHEIN);
			run.add(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY, 1);
		}
		run.at(CA_BYLAW, COUNCIL);
		run.set(VarbitID.CURRENT_AFFAIRS_AUDIT_START, 1);
		run.at(CA_AUDIT, COUNCIL);
		run.stage(30);
		run.at(CA_SECOND_FORM, COUNCIL);
		run.add(ItemID.CURRENT_AFFAIRS_FORM_2, 1);
		run.at(CA_SIGN, COUNCIL);
		assertTrue(run.has(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY));
		run.remove(ItemID.CURRENT_AFFAIRS_FORM_2);
		run.add(ItemID.CURRENT_AFFAIRS_FORM_2_SIGNED, 1);
		run.at(CA_RETURN_FORM, COUNCIL);
		run.remove(ItemID.CURRENT_AFFAIRS_FORM_2_SIGNED);
		run.stage(35);
		run.at(CA_NEWS, ARHEIN);
		run.add(ItemID.SAILING_CHARTING_CURRENT_DUCK, 1);
		run.stage(40);
		run.at(CA_BOARD, CATHERBY);
		run.aboard(true, 6);
		run.at(CA_DUCK_SAIL, CATHERBY);
		run.at(CA_RELEASE, RIPPLE);
		run.remove(ItemID.SAILING_CHARTING_CURRENT_DUCK);
		run.scene(NpcID.SAILING_CHARTING_CURRENT_DUCK_MOVING, RIPPLE);
		run.at(CA_FOLLOW, RIPPLE);
		if (account.isIronman())
		{
			// The duck has despawned at the end. The boat's tools compartment can supply it again.
			run.scene(0, DUCK_END);
			run.at(CA_DUCK, DUCK_END);
			run.add(ItemID.SAILING_CHARTING_CURRENT_DUCK, 1);
			run.at(CA_DUCK_SAIL, DUCK_END);
			run.at(CA_RELEASE, RIPPLE);
			run.remove(ItemID.SAILING_CHARTING_CURRENT_DUCK);
		}
		run.scene(NpcID.SAILING_CHARTING_CURRENT_DUCK_STOPPED, DUCK_END);
		run.at(CA_DUCK_COLLECT, DUCK_END);
		run.add(ItemID.SAILING_CHARTING_CURRENT_DUCK, 1);
		run.set(VarbitID.SAILING_CHARTING_CURRENT_DUCK_CATHERBY_BAY_COMPLETE, 1);
		run.scene(0, DUCK_END);
		run.at(CA_SAIL_RETURN, DUCK_END);
		run.at(CA_SAIL_RETURN, CATHERBY);
		run.aboard(false, 6);
		if (account.isIronman()) run.remove(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY);
		while (run.bag.size() < 28) run.add(ItemID.POT_EMPTY, 1);
		int rewardSlots = account.isIronman() ? 2 : 1;
		assertEquals(rewardSlots, run.at(CA_FINISH, ARHEIN).getPacking().getPack().deposit);
		for (int slot = 0; slot < rewardSlots; slot++) run.remove(ItemID.POT_EMPTY);
		assertEquals(0, run.at(CA_FINISH, ARHEIN).getPacking().getPack().deposit);
		assertEquals(sailing, run.game.observedXp(Skill.SAILING));
		assertEquals(fishing, run.game.observedXp(Skill.FISHING));
		run.game.questStates.put(CURRENT_AFFAIRS, 2);
		if (account.isIronman()) run.add(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY, 1);
		run.add(ItemID.SAWMILL_COUPON_OAK, 25);
		when(run.game.client.getVarpValue(VarPlayerID.QP)).thenReturn(4);
		run.game.xp.merge(Skill.SAILING, 1_400, Integer::sum);
		run.game.xp.merge(Skill.FISHING, 1_000, Integer::sum);
		assertNull(run.game.observe().getCurrent());
	}

	private final class Replay
	{
		final SkillGapReplayTest.Scenario game;
		final List<Item> bag = new ArrayList<>();

		Replay(AccountType account) { game = new SkillGapReplayTest.Scenario(account, directory); }
		void stage(int value) { set(VarbitID.CURRENT_AFFAIRS, value); }
		void set(int flag, int value) { when(game.client.getVarbitValue(flag)).thenReturn(value); }

		void aboard(boolean aboard, int dock)
		{
			set(VarbitID.SAILING_BOARDED_BOAT, aboard ? 1 : 0);
			set(VarbitID.SAILING_BOARDED_BOAT_LAST_DOCK, dock);
		}

		void scene(int id, WorldPoint position)
		{
			var view = mock(WorldView.class);
			var npc = mock(NPC.class);
			when(npc.getId()).thenReturn(id);
			when(npc.getWorldLocation()).thenReturn(position);
			@SuppressWarnings("unchecked")
			IndexedObjectSet<NPC> npcs = mock(IndexedObjectSet.class);
			List<NPC> actors = id == 0 ? List.of() : List.of(npc);
			when(npcs.iterator()).thenAnswer(call -> actors.iterator());
			doReturn(npcs).when(view).npcs();
			when(game.client.getTopLevelWorldView()).thenReturn(view);
		}

		TripPresentation at(Stop stop, WorldPoint site) throws Exception
		{
			game.position = site;
			var view = game.observe();
			assertNotNull(view.getCurrent(), () -> "Expected " + stop);
			assertEquals(CURRENT_AFFAIRS, view.getCurrent().getQuest());
			assertEquals(stop.title, view.getRoute().stream().filter(entry -> entry.getQuest() == CURRENT_AFFAIRS
				&& entry.getState() == TripPresentation.RouteState.CURRENT).findFirst().orElseThrow().getTitle());
			return view;
		}

		void add(int id, int quantity)
		{
			assertTrue(bag.size() < 28);
			bag.add(new Item(id, quantity));
			game.bag = bag.toArray(new Item[0]);
		}

		boolean has(int id) { return bag.stream().anyMatch(item -> item.getId() == id); }

		void remove(int id)
		{
			bag.remove(bag.stream().filter(item -> item.getId() == id).findFirst().orElseThrow());
			game.bag = bag.toArray(new Item[0]);
		}
	}
}
