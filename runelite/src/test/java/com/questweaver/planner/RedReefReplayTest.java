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

import static com.questhelper.questinfo.QuestHelperQuest.THE_RED_REEF;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static com.questweaver.planner.TripSupplies.Action.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RedReefReplayTest
{
	private static final WorldPoint RALEY = new WorldPoint(3186, 2405, 0);
	private static final WorldPoint CONCH_DOCK = new WorldPoint(3174, 2367, 0);
	private static final WorldPoint RED_ROCK = new WorldPoint(2809, 2509, 0);
	private static final WorldPoint PAXTON = new WorldPoint(2795, 2517, 0);
	private static final WorldPoint FLEET = new WorldPoint(2834, 2357, 0);
	private static final WorldPoint LAST_LIGHT = new WorldPoint(2849, 2327, 0);
	private static final WorldPoint ZENITH = new WorldPoint(2874, 2506, 0);
	private static final WorldPoint DECK = new WorldPoint(2878, 2505, 0);
	private static final WorldPoint NORTH_DREDGER = new WorldPoint(2844, 8942, 1);
	static final List<Exhibit> EXHIBITS = List.of(
		new Exhibit(RR_CASE_ONE, VarbitID.TRR_DISPLAY_CASE_1, new WorldPoint(2796, 2522, 0)),
		new Exhibit(RR_CASE_TWO, VarbitID.TRR_DISPLAY_CASE_2, new WorldPoint(2794, 2524, 0)),
		new Exhibit(RR_CASE_THREE, VarbitID.TRR_DISPLAY_CASE_3, new WorldPoint(2789, 2523, 0)),
		new Exhibit(RR_CASE_FOUR, VarbitID.TRR_DISPLAY_CASE_4, new WorldPoint(2789, 2519, 0)));

	@TempDir Path directory;

	@ParameterizedTest
	@EnumSource(value = AccountType.class, names = {"NORMAL", "IRONMAN"})
	void followsTheInvestigationFleetAndDredgers(AccountType account) throws Exception
	{
		var run = new Replay(account);
		// Carry forward the Sailing reward from the preceding Troubled Tortugans fixture.
		int sailing = Experience.getXpForLevel(52) - 1_500 + 10_000;
		int smithing = Experience.getXpForLevel(48);
		run.game.xp.put(Skill.SAILING, sailing);
		run.game.xp.put(Skill.SMITHING, smithing);
		run.game.questStates.put(THE_RED_REEF, 1);
		run.game.worn = new Item[]{new Item(ItemID.MAGIC_SHORTBOW, 1), new Item(ItemID.RUNE_ARROW, 200)};
		run.add(ItemID.LOBSTER, 5);
		run.add(ItemID.BOAT_REPAIR_KIT_TEAK, 2);

		run.at(RR_START, RALEY);
		run.game.questStates.put(THE_RED_REEF, 0);
		run.stage(4);
		run.at(RR_FINN, new WorldPoint(3197, 2401, 0));
		run.stage(6);
		run.at(RR_KATT, new WorldPoint(3196, 2466, 0));
		run.stage(8);
		run.at(RR_FLOOPA, new WorldPoint(3194, 2490, 0));
		run.stage(10);
		run.voyage(RR_ROCK, CONCH_DOCK, RED_ROCK);
		run.stage(12);
		run.at(RR_RECEPTION, new WorldPoint(2792, 2522, 0));
		run.stage(14);
		// The player inspects the southern display early. Its flag should remove it from the itinerary.
		run.game.position = EXHIBITS.get(3).site;
		run.set(EXHIBITS.get(3).flag, 1);
		assertTrue(run.game.observe().getRoute().stream().noneMatch(entry -> entry.getTitle().equals(RR_CASE_FOUR.title)
			&& entry.getState() == TripPresentation.RouteState.UPCOMING));
		for (var exhibit : EXHIBITS.subList(0, 3))
		{
			run.at(exhibit.stop, exhibit.site);
			run.set(exhibit.flag, 1);
		}
		run.stage(16);
		run.at(RR_PAXTON, PAXTON);
		run.stage(18);

		var fleet = run.at(RR_SHIPS, RED_ROCK).getPacking().getPack();
		assertEquals(2, quantity(fleet, KEEP, ItemID.BOAT_REPAIR_KIT_TEAK));
		assertTrue(fleet.instructions.stream().anyMatch(text -> text.contains("Ranged or Magic")));
		run.aboard(true);
		run.at(RR_SHIPS, FLEET);
		run.remove(ItemID.BOAT_REPAIR_KIT_TEAK);
		run.remove(ItemID.LOBSTER);
		// A first approach ends without taking out both crews. The fleet checkpoint remains current.
		run.at(RR_SHIPS, new WorldPoint(2834, 2396, 0));
		run.at(RR_SHIPS, FLEET);
		run.stage(20);
		run.at(RR_LIGHT, LAST_LIGHT);
		run.aboard(false);
		run.stage(22);
		run.at(RR_PIRATES, new WorldPoint(2855, 2325, 0));
		run.stage(24);
		run.at(RR_BETHEL, new WorldPoint(2862, 2323, 2));
		run.remove(ItemID.LOBSTER);
		run.stage(26);
		run.voyage(RR_BACK_ROCK, LAST_LIGHT, RED_ROCK);
		run.at(RR_BACK_PAXTON, PAXTON);
		run.stage(28);

		if (!account.isIronman())
		{
			// This prepared account already assembled the medallion and stored it at the bank.
			run.game.bank = new Item[]{new Item(ItemID.MEDALLION_OF_THE_DEEP, 1)};
			run.game.bankOpen = true;
			var pack = run.at(RR_ZENITH, new WorldPoint(2807, 2521, 0)).getPacking().getPack();
			assertEquals(1, quantity(pack, WITHDRAW, ItemID.MEDALLION_OF_THE_DEEP));
			assertNoLoanGear(pack);
			run.add(ItemID.MEDALLION_OF_THE_DEEP, 1);
			run.game.bank = new Item[0];
			run.game.bankOpen = false;
		}
		run.voyage(RR_ZENITH, RED_ROCK, ZENITH);
		run.scene(NpcID.TRR_SPENCER_BRENTWOOD_VIS);
		if (account.isIronman())
		{
			var pack = run.at(RR_GEAR, DECK).getPacking().getPack();
			assertEquals(1, quantity(pack, OBTAIN, ItemID.TRR_DIVING_HELMET));
			assertEquals(1, quantity(pack, OBTAIN, ItemID.TRR_DIVING_BACKPACK));
			assertEquals(2, pack.leaveFree);
			run.add(ItemID.TRR_DIVING_HELMET, 1);
			run.add(ItemID.TRR_DIVING_BACKPACK, 1);
			run.equip(ItemID.TRR_DIVING_HELMET);
			run.equip(ItemID.TRR_DIVING_BACKPACK);
		}
		else
		{
			var pack = run.at(RR_DIVE, DECK).getPacking().getPack();
			assertEquals(1, quantity(pack, KEEP, ItemID.MEDALLION_OF_THE_DEEP));
			assertNoLoanGear(pack);
			run.equip(ItemID.MEDALLION_OF_THE_DEEP);
		}
		assertNoLoanGear(run.at(RR_DIVE, DECK).getPacking().getPack());
		run.stage(30);
		run.set(VarbitID.PLAYER_DIVING, 1);
		run.scene(NpcID.TRR_SPENCER_BRENTWOOD_DIVING_A);
		run.at(RR_SPENCER, new WorldPoint(2836, 8922, 1));
		run.stage(32);
		run.at(RR_FIRST_DREDGER, NORTH_DREDGER);
		run.scene(NpcID.TRR_GIANT_LOBSTER);
		run.at(RR_LOBSTER, NORTH_DREDGER);
		run.remove(ItemID.LOBSTER);
		run.stage(34);
		run.scene(0);
		run.at(RR_NORTH_DREDGER, NORTH_DREDGER);
		run.stage(36);
		run.at(RR_EAST_DREDGER, new WorldPoint(2857, 8915, 1));
		run.stage(38);
		run.set(VarbitID.PLAYER_DIVING, 0);
		if (account.isIronman()) run.game.worn = new Item[]{new Item(ItemID.MAGIC_SHORTBOW, 1), new Item(ItemID.RUNE_ARROW, 150)};
		run.scene(NpcID.TRR_SPENCER_BRENTWOOD_VIS);
		run.at(RR_ZENITH_REPORT, DECK);
		run.stage(40);
		run.at(RR_DISEMBARK, DECK);
		run.scene(0);
		run.aboard(true);
		run.at(RR_RETURN, ZENITH);
		run.at(RR_RETURN, CONCH_DOCK);
		run.aboard(false);
		var floopa = new WorldPoint(3185, 2405, 0);
		run.add(ItemID.POT_EMPTY, 28 - run.game.bag.length);
		assertEquals(1, run.at(RR_FINISH, floopa).getPacking().getPack().deposit);
		run.remove(ItemID.POT_EMPTY);
		assertEquals(0, run.at(RR_FINISH, floopa).getPacking().getPack().deposit);
		assertEquals(sailing, run.game.observedXp(Skill.SAILING));
		assertEquals(smithing, run.game.observedXp(Skill.SMITHING));
		run.game.questStates.put(THE_RED_REEF, 2);
		run.add(ItemID.LOST_SCHEMATIC_BOSUNS_WORKBENCH, 1);
		when(run.game.client.getVarpValue(VarPlayerID.QP)).thenReturn(2);
		run.game.xp.merge(Skill.SAILING, 15_000, Integer::sum);
		run.game.xp.merge(Skill.SMITHING, 5_000, Integer::sum);
		assertNull(run.game.observe().getCurrent());
	}

	private static void assertNoLoanGear(TripSupplies.Pack pack)
	{
		assertEquals(0, quantity(pack, OBTAIN, ItemID.TRR_DIVING_HELMET));
		assertEquals(0, quantity(pack, OBTAIN, ItemID.TRR_DIVING_BACKPACK));
	}

	private static int quantity(TripSupplies.Pack pack, TripSupplies.Action action, int id)
	{
		return pack.entries.stream().filter(item -> item.getAction() == action && item.getItemId() == id)
			.mapToInt(TripSupplies.Entry::getQuantity).sum();
	}

	private final class Replay
	{
		final SkillGapReplayTest.Scenario game;
		private final List<Item> backpack = new ArrayList<>();

		Replay(AccountType account) { game = new SkillGapReplayTest.Scenario(account, directory); }

		void stage(int value) { set(VarbitID.TRR, value); }
		void aboard(boolean aboard) { set(VarbitID.SAILING_BOARDED_BOAT, aboard ? 1 : 0); }
		void set(int flag, int value) { when(game.client.getVarbitValue(flag)).thenReturn(value); }

		void voyage(Stop stop, WorldPoint from, WorldPoint to) throws Exception
		{
			at(stop, from);
			aboard(true);
			at(stop, to);
			aboard(false);
		}

		void scene(int id)
		{
			var view = mock(WorldView.class);
			var npc = mock(NPC.class);
			when(npc.getId()).thenReturn(id);
			@SuppressWarnings("unchecked")
			IndexedObjectSet<NPC> npcs = mock(IndexedObjectSet.class);
			List<NPC> actors = id == 0 ? List.of() : List.of(npc);
			when(npcs.iterator()).thenAnswer(call -> actors.iterator());
			doReturn(npcs).when(view).npcs();
			var player = game.client.getLocalPlayer();
			when(player.getWorldView()).thenReturn(view);
		}

		TripPresentation at(Stop stop, WorldPoint site) throws Exception
		{
			game.position = site;
			var view = game.observe();
			assertNotNull(view.getCurrent(), () -> "Expected " + stop);
			assertEquals(THE_RED_REEF, view.getCurrent().getQuest());
			assertEquals(stop.title, view.getRoute().stream().filter(entry -> entry.getQuest() == THE_RED_REEF
				&& entry.getState() == TripPresentation.RouteState.CURRENT).findFirst().orElseThrow().getTitle());
			return view;
		}

		void add(int id, int count)
		{
			assertTrue(backpack.size() + count <= 28);
			for (int i = 0; i < count; i++) backpack.add(new Item(id, 1));
			game.bag = backpack.toArray(new Item[0]);
		}

		void remove(int id)
		{
			backpack.remove(backpack.stream().filter(item -> item.getId() == id).findFirst().orElseThrow());
			game.bag = backpack.toArray(new Item[0]);
		}

		void equip(int id)
		{
			remove(id);
			var worn = new ArrayList<>(List.of(game.worn));
			worn.add(new Item(id, 1));
			game.worn = worn.toArray(new Item[0]);
		}
	}

	static final class Exhibit
	{
		final Stop stop;
		final int flag;
		final WorldPoint site;

		Exhibit(Stop stop, int flag, WorldPoint site)
		{
			this.stop = stop;
			this.flag = flag;
			this.site = site;
		}
	}
}
