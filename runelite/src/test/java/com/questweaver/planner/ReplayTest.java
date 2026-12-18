package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.COOKS_ASSISTANT;
import static com.questhelper.questinfo.QuestHelperQuest.SHEEP_SHEARER;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.questhelper.managers.QuestManager;
import com.questhelper.questhelpers.QuestHelper;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.vars.AccountType;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReplayTest
{
	@TempDir Path directory;

	@Test
	void signedInTripIsVisibleBeforeInventoryAndEquipmentArrive() throws Exception
	{
		Client client = mock(Client.class);
		ConfigManager config = mock(ConfigManager.class);
		when(client.getLocalPlayer()).thenReturn(mock(Player.class));
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getAccountType()).thenReturn(AccountType.NORMAL);
		when(client.getIntStack()).thenReturn(new int[]{1});

		var controller = new TripController(client, mock(ClientThread.class), config, mock(QuestManager.class),
			new LocalTripStore(directory));
		controller.tick(false);
		assertEquals("Waiting for your RuneScape profile.", sidebarModel(controller).getNotice());

		when(config.getRSProfileKey()).thenReturn("fixture");
		controller.tick(false);
		var pending = sidebarModel(controller);
		assertTrue(pending.getCurrent().getInstruction().contains("Accept the Cook's request"));
		assertNull(pending.getPacking().getPack());

		ItemContainer empty = mock(ItemContainer.class);
		when(empty.getItems()).thenReturn(new Item[0]);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(empty);
		controller.tick(false);
		var packing = sidebarModel(controller).getPacking();
		assertEquals(TripPresentation.BankState.UNCHECKED, packing.getBank());
		assertEquals(0, packing.getOccupied());
		assertNull(packing.getEquipped());

		when(client.getItemContainer(InventoryID.WORN)).thenReturn(empty);
		controller.tick(false);
		assertEquals(Integer.valueOf(0), sidebarModel(controller).getPacking().getEquipped());

		var bankWidget = mock(Widget.class);
		var bank = mock(ItemContainer.class);
		var item = mock(ItemComposition.class);
		when(item.getNote()).thenReturn(-1);
		when(client.getItemDefinition(anyInt())).thenReturn(item);
		when(client.getWidget(InterfaceID.Bankmain.ITEMS)).thenReturn(bankWidget);
		when(client.getItemContainer(InventoryID.BANK)).thenReturn(bank);
		when(bank.getItems()).thenReturn(new Item[]{new Item(ItemID.POT_FLOUR, 1)});
		controller.tick(false);
		assertEquals(List.of("Withdraw 1 × pot of flour (unnoted)"), controller.bankAdvice());
		assertTrue(sidebarModel(controller).getPacking().isBankOpen());
		assertEquals(TripPresentation.BankState.LIVE, sidebarModel(controller).getPacking().getBank());

		when(bankWidget.isHidden()).thenReturn(true);
		assertTrue(controller.bankAdvice().isEmpty());
		controller.tick(false);
		var closed = sidebarModel(controller).getPacking();
		assertEquals(TripPresentation.BankState.STALE, closed.getBank());
		assertTrue(closed.getPack().withdrawals.isEmpty());

		controller.clearSession("Sign in to plan your trip.");
		assertEquals("Sign in to plan your trip.", sidebarModel(controller).getNotice());
	}

	@Test
	void headlessReplayReusesOneGuideAcrossWeaveRelogAndStockConflict() throws Exception
	{
		Client client = mock(Client.class);
		ConfigManager config = mock(ConfigManager.class);
		ItemContainer empty = mock(ItemContainer.class);
		when(empty.getItems()).thenReturn(new Item[0]);
		when(client.getItemContainer(anyInt())).thenReturn(empty);
		when(client.getLocalPlayer()).thenReturn(mock(Player.class));
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getAccountType()).thenReturn(AccountType.NORMAL);
		when(config.getRSProfileKey()).thenReturn("fixture-a");

		int[] statuses = {1, 1};
		int[] stack = {0};
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(invocation -> {
			int id = invocation.getArgument(1, Integer.class);
			stack[0] = id == COOKS_ASSISTANT.getId() ? statuses[0] : statuses[1];
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());

		QuestManager manager = mock(QuestManager.class);
		AtomicReference<QuestHelper> selected = new AtomicReference<>();
		when(manager.getSelectedQuest()).thenAnswer(invocation -> selected.get());
		doAnswer(invocation -> {
			selected.set(invocation.getArgument(0));
			return null;
		}).when(manager).startTripQuest(any(QuestHelper.class));
		doAnswer(invocation -> {
			selected.set(null);
			return null;
		}).when(manager).shutDownQuest(false);

		Path preferences = directory.resolve("trips");
		LocalTripStore local = new LocalTripStore(preferences);
		var controller = new TripController(client, mock(ClientThread.class), config, manager, local);
		controller.tick(false);
		assertSame(COOKS_ASSISTANT.getQuestHelper(), selected.get());
		controller.tick(false);
		verify(manager, times(1)).startTripQuest(COOKS_ASSISTANT.getQuestHelper());

		statuses[0] = 0;
		controller.tick(false);
		assertSame(SHEEP_SHEARER.getQuestHelper(), selected.get());
		controller.clearSession("Signed out");
		assertNull(selected.get());

		// Fred was completed manually after the logout. A new controller uses live progress and existing opt-in.
		statuses[1] = 2;
		var restarted = new TripController(client, mock(ClientThread.class), config, manager, new LocalTripStore(preferences));
		restarted.tick(false);
		assertNull(selected.get(), "An ambiguous Cook hand-in should wait for one confirmation");
		// Stock Quest Helper blocks QuestWeaver even when the player confirms or has all supplies.
		when(client.getItemDefinition(anyInt())).thenReturn(mock(net.runelite.api.ItemComposition.class, invocation -> -1));
		when(empty.getItems()).thenReturn(new Item[]{
			new Item(net.runelite.api.gameval.ItemID.EGG, 1),
			new Item(net.runelite.api.gameval.ItemID.BUCKET_MILK, 1),
			new Item(net.runelite.api.gameval.ItemID.POT_FLOUR, 1)});
		restarted.tick(true);
		assertNull(selected.get());
		restarted.tick(false);
		assertSame(COOKS_ASSISTANT.getQuestHelper(), selected.get());

		var paused = new TripPreferences();
		paused.active = false;
		local.save("fixture-b", paused);
		when(config.getRSProfileKey()).thenReturn("fixture-b");
		restarted.tick(false);
		assertNull(selected.get());
		assertFalse(new LocalTripStore(preferences).read("fixture-b").active);
	}

	@Test
	void pauseSkipRestoreAndContinuePublishLiveRouteStates() throws Exception
	{
		Client client = mock(Client.class);
		ConfigManager config = mock(ConfigManager.class);
		ClientThread thread = mock(ClientThread.class);
		QuestManager guides = mock(QuestManager.class);
		doAnswer(call -> {
			call.<Runnable>getArgument(0).run();
			return null;
		}).when(thread).invokeLater(any(Runnable.class));
		when(client.getLocalPlayer()).thenReturn(mock(Player.class));
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getAccountType()).thenReturn(AccountType.NORMAL);
		when(client.getIntStack()).thenReturn(new int[]{1});
		when(config.getRSProfileKey()).thenReturn("fixture");

		var controller = new TripController(client, thread, config, guides, new LocalTripStore(directory));
		controller.tick(false);
		assertEquals(TripPresentation.Phase.GUIDING, sidebarModel(controller).getPhase());
		controller.toggle("fixture");
		controller.tick(false);
		assertEquals(TripPresentation.Phase.PAUSED, sidebarModel(controller).getPhase());
		controller.skip("fixture");
		controller.tick(false);
		assertEquals(TripPresentation.RouteState.SKIPPED, sidebarModel(controller).getRoute().get(0).getState());
		assertTrue(sidebarModel(controller).isCanRestore());
		controller.resetSkipped("fixture");
		controller.toggle("fixture");
		controller.tick(false);
		assertEquals(TripPresentation.Phase.GUIDING, sidebarModel(controller).getPhase());
		assertEquals(TripPresentation.RouteState.CURRENT, sidebarModel(controller).getRoute().get(0).getState());
		assertFalse(sidebarModel(controller).isCanRestore());
	}

	@Test
	void preferencesAreLocalAndPersistOnlyForTheirProfile() throws Exception
	{
		Path file = directory.resolve("trips");
		var store = new LocalTripStore(file);
		var a = new TripPreferences();
		a.active = true;
		a.skipped = LumbridgeTrip.Stop.HELP_FRED.skipBit();
		a.cookDeliveries = TripSupplies.MILK_DELIVERED;
		a.useSlayerLamp = true;
		store.save("fixture-a", a);

		var reloaded = new LocalTripStore(file);
		assertEquals(a.encode(), reloaded.read("fixture-a").encode());
		assertEquals("100", reloaded.read("fixture-b").encode());
		assertEquals("100", TripPreferences.read("999").encode());
	}

	private static TripPresentation sidebarModel(TripController controller) throws Exception
	{
		var content = new AtomicReference<TripPresentation>();
		SwingUtilities.invokeAndWait(() -> content.set(controller.panel().model()));
		return content.get();
	}
}
