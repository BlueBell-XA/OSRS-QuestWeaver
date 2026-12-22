package com.questweaver.planner;

import com.questhelper.managers.QuestManager;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.QuestState;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class KourendReplayTest
{
	@TempDir Path directory;

	@Test
	void scoresTheCloserMainlandFerryInBothDirections()
	{
		var draynor = new WorldPoint(3092, 3243, 0);
		var westernFarm = new WorldPoint(1248, 3686, 0);
		var landsEnd = new WorldPoint(1504, 3399, 0);
		var outbound = CheckpointPlanner.travelLeg(draynor, westernFarm, false, false, false);
		assertEquals(landsEnd, outbound.arrival);
		assertEquals(0, outbound.coins);
		var returning = CheckpointPlanner.travelLeg(westernFarm, draynor, false, false, false);
		assertEquals(landsEnd, returning.departure);
		assertTrue(returning.instruction.contains("Captain Magoro"));
		assertEquals(0, returning.coins);
		int previousEstimate = draynor.distanceTo2D(LumbridgeTrip.PORT_SARIM_DOCK) + 200
			+ LumbridgeTrip.PISCARILIUS_DOCK.distanceTo2D(westernFarm);
		assertEquals(289, previousEstimate - outbound.cost(draynor, westernFarm));
		assertEquals(outbound.cost(draynor, westernFarm), returning.cost(westernFarm, draynor));
		assertNull(KourendRoute.ferry(landsEnd, westernFarm));
	}

	@Test
	void completesThePrerequisiteThenUsesTheFerryAndResumesFromLiveStoreReadings() throws Exception
	{
		Client client = mock(Client.class);
		var config = mock(ConfigManager.class);
		var guides = mock(QuestManager.class);
		var player = mock(Player.class);
		var inventory = mock(ItemContainer.class);
		var definition = mock(ItemComposition.class);
		var state = new HashMap<Integer, Integer>();
		state.put(X_MARKS_THE_SPOT.getId(), 0);
		state.put(CLIENT_OF_KOUREND.getId(), 1);
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			stack[0] = state.getOrDefault(call.getArgument(1, Integer.class), 2);
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		when(client.getAccountType()).thenReturn(AccountType.IRONMAN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.PORT_SARIM_DOCK);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		when(client.getItemDefinition(anyInt())).thenReturn(definition);
		when(definition.getNote()).thenReturn(-1);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.CLUEQUEST_CASKET, 1), new Item(ItemID.FEATHER, 1)});
		when(config.getRSProfileKey()).thenReturn("kourend-fixture");
		when(client.getVarbitValue(VarbitID.CLUEQUEST)).thenReturn(6);
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
		var controller = new TripController(client, mock(ClientThread.class), config, guides,
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)));

		controller.tick(false);
		assertEquals(X_MARKS_THE_SPOT, view(controller).getCurrent().getQuest());
		verify(guides, never()).startTripQuest(CLIENT_OF_KOUREND.getQuestHelper());
		state.put(X_MARKS_THE_SPOT.getId(), 2);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.FEATHER, 1)});
		controller.tick(false);
		assertEquals("Port Sarim north dock", view(controller).getCurrent().getLocation());
		assertTrue(controller.inGameAdvice().stream().anyMatch(line -> line.contains("ferry to Port Piscarilius")));
		verify(guides, never()).startTripQuest(CLIENT_OF_KOUREND.getQuestHelper());

		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.PISCARILIUS_DOCK);
		controller.tick(false);
		assertEquals(KOUREND_START.location, view(controller).getCurrent().getLocation());
		verify(guides).startTripQuest(CLIENT_OF_KOUREND.getQuestHelper());

		state.put(CLIENT_OF_KOUREND.getId(), 0);
		when(client.getVarbitValue(VarbitID.VEOS_PROGRESS)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VEOS_PISCARILIUS)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VEOS_ARCEUUS)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.VEOS_LOVAKENGJ)).thenReturn(1);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.VEOS_SCROLL, 1), new Item(ItemID.VEOS_QUILL, 1)});
		when(player.getWorldLocation()).thenReturn(KOUREND_SHAYZIEN.destination);
		controller.clearSession("Signed out");
		controller.tick(false);
		assertEquals(KOUREND_SHAYZIEN.location, view(controller).getCurrent().getLocation());
		when(client.getVarbitValue(VarbitID.VEOS_SHAYZIEN)).thenReturn(1);
		when(player.getWorldLocation()).thenReturn(KOUREND_HOSIDIUS.destination);
		controller.tick(false);
		assertEquals(KOUREND_HOSIDIUS.location, view(controller).getCurrent().getLocation());
		var observed = view(controller).getRoute();
		assertTrue(observed.stream().noneMatch(row -> row.getTitle().equals(KOUREND_SHAYZIEN.title)));

		when(client.getVarbitValue(VarbitID.VEOS_PROGRESS)).thenReturn(4);
		when(player.getWorldLocation()).thenReturn(KOUREND_ALTAR.destination);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.CLUEQUEST_CLUE3, 1)});
		controller.tick(false);
		assertEquals(KOUREND_ALTAR.location, view(controller).getCurrent().getLocation());
		assertTrue(view(controller).getPacking().getPack().entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.VEOS_ORB && entry.getAction() == TripSupplies.Action.OBTAIN));

		state.put(CLIENT_OF_KOUREND.getId(), 2);
		controller.tick(false);
		assertEquals(TripPresentation.Phase.COMPLETE, view(controller).getPhase());
		assertTrue(controller.inGameAdvice().isEmpty());
	}

	@Test
	void selectsTheShorterShopTourAndKeepsUnskippedShopsPlayable()
	{
		var shops = List.of(KOUREND_HOSIDIUS, KOUREND_SHAYZIEN);
		var start = KOUREND_SHAYZIEN.destination;
		var tour = KourendRoute.shopTour(shops, start, null);
		assertEquals(List.of(KOUREND_SHAYZIEN, KOUREND_HOSIDIUS), tour);
		assertTrue(KourendRoute.roundTripCost(tour, start) < KourendRoute.roundTripCost(shops, start));
		Client client = mock(Client.class);
		when(client.getIntStack()).thenReturn(new int[]{0});
		when(client.getVarbitValue(VarbitID.VEOS_PROGRESS)).thenReturn(1);
		var items = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.VEOS_SCROLL, 1, false),
			new TripSupplies.Stack(ItemID.VEOS_QUILL, 1, false)), List.of(), Optional.empty(), false);
		var route = KourendRoute.observe(client, items).extend(List.of(), QuestState.FINISHED, start, null, Set.of(KOUREND_SHAYZIEN));
		assertEquals(4, route.get(0).size());
		assertTrue(route.get(0).contains(KOUREND_HOSIDIUS));
		assertFalse(route.get(0).contains(KOUREND_GET_ORB));
		assertTrue(KourendRoute.travelCost(LumbridgeTrip.PORT_SARIM_DOCK, LumbridgeTrip.PISCARILIUS_DOCK) > 0);
		assertTrue(KourendRoute.travelCost(LumbridgeTrip.PORT_SARIM_DOCK, LumbridgeTrip.PISCARILIUS_DOCK)
			< LumbridgeTrip.PORT_SARIM_DOCK.distanceTo2D(LumbridgeTrip.PISCARILIUS_DOCK));
	}

	@Test
	void leavesRoomWhenCraftingFromAStackAndBeforeCollectingBothLamps()
	{
		var slots = new java.util.ArrayList<>(java.util.Collections.nCopies(26,
			new TripSupplies.Stack(ItemID.LOGS, 1, false)));
		slots.add(new TripSupplies.Stack(ItemID.VEOS_SCROLL, 1, false));
		slots.add(new TripSupplies.Stack(ItemID.FEATHER, 20, false));
		var inventory = new TripSupplies.Snapshot(slots, List.of(), Optional.empty(), true);
		assertEquals(1, TripSupplies.kourendPack(inventory, KOUREND_QUILL, 1, true).deposit);
		assertEquals(3, TripSupplies.kourendPack(inventory, KOUREND_FINISH, 5, true).deposit);
	}

	@Test
	void keepsSeparateLampConsentAndReplacesSpentLampsWithObservedXp()
	{
		var restComplete = EnumSet.of(X_MARKS_THE_SPOT, PERILOUS_MOON, SHADOWS_OF_CUSTODIA,
			THE_HEART_OF_DARKNESS, A_PORCINE_OF_INTEREST);
		var base = Map.of(Skill.SLAYER, 1_000);
		assertEquals(1_000, SlayerForecast.forecast(base, restComplete, false, false, false, 0).projected);
		assertEquals(2_000, SlayerForecast.forecast(base, restComplete, false, false, true, 0).projected);
		restComplete.add(CLIENT_OF_KOUREND);
		assertEquals(2_000, SlayerForecast.forecast(Map.of(Skill.SLAYER, 1_500), restComplete, false, false, true, 1).projected);
		assertEquals(2_000, SlayerForecast.forecast(Map.of(Skill.SLAYER, 2_000), restComplete, false, false, true, 0).projected);

		var legacy = TripPreferences.read("3:34:1");
		assertEquals(Set.of(HELP_FRED, GET_NOTES), legacy.skipped);
		assertTrue(legacy.useSlayerLamp);
		assertFalse(legacy.useKourendSlayerLamps);
		legacy.skipped.add(KOUREND_FINISH);
		legacy.useKourendSlayerLamps = true;
		var loaded = TripPreferences.read(legacy.encode());
		assertEquals(legacy.skipped, loaded.skipped);
		assertTrue(loaded.useKourendSlayerLamps);
	}

	private static TripPresentation view(TripController controller) throws Exception
	{
		var snapshot = new AtomicReference<TripPresentation>();
		SwingUtilities.invokeAndWait(() -> snapshot.set(controller.panel().model()));
		return snapshot.get();
	}
}
