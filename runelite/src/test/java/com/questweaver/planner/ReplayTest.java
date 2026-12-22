package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.COOKS_ASSISTANT;
import static com.questhelper.questinfo.QuestHelperQuest.SHEEP_SHEARER;
import static com.questhelper.questinfo.QuestHelperQuest.RUNE_MYSTERIES;
import static com.questhelper.questinfo.QuestHelperQuest.X_MARKS_THE_SPOT;
import static com.questhelper.questinfo.QuestHelperQuest.THE_PATH_OF_GLOUPHRIE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.questhelper.managers.QuestManager;
import com.questhelper.questhelpers.QuestHelper;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.AccountType;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;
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
		Player player = mock(Player.class);
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.Stop.MEET_COOK.destination);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getAccountType()).thenReturn(AccountType.NORMAL);
		int[] stack = {1};
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			stack[0] = call.getArgument(1, Integer.class) == COOKS_ASSISTANT.getId() ? 1 : 2;
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());

		var controller = new TripController(client, mock(ClientThread.class), config, mock(QuestManager.class),
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)));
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
		assertTrue(controller.inGameAdvice().contains("Need 1 × egg (bank stock unconfirmed)"));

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
		assertEquals(List.of("Withdraw 1 × pot of flour (unnoted)", "Obtain 1 × egg"), controller.bankAdvice());
		assertTrue(sidebarModel(controller).getPacking().isBankOpen());
		assertEquals(TripPresentation.BankState.LIVE, sidebarModel(controller).getPacking().getBank());

		when(bankWidget.isHidden()).thenReturn(true);
		assertTrue(controller.bankAdvice().isEmpty());
		controller.tick(false);
		var closed = sidebarModel(controller).getPacking();
		assertEquals(TripPresentation.BankState.REMEMBERED, closed.getBank());
		assertTrue(closed.getPack().withdrawals.contains("Withdraw 1 × pot of flour (unnoted)"));
		assertTrue(controller.bankAdvice().isEmpty());

		controller.observeBankChange(new Item[0]);
		controller.tick(false);
		assertTrue(sidebarModel(controller).getPacking().getPack().withdrawals.isEmpty());
		assertEquals(TripPresentation.BankState.REMEMBERED, sidebarModel(controller).getPacking().getBank());

		when(config.getRSProfileKey()).thenReturn("other-character");
		controller.tick(false);
		assertEquals(TripPresentation.BankState.UNCHECKED, sidebarModel(controller).getPacking().getBank());

		when(client.getAccountType()).thenReturn(AccountType.ULTIMATE_IRONMAN);
		when(bankWidget.isHidden()).thenReturn(false);
		controller.tick(false);
		assertTrue(controller.bankAdvice().isEmpty());
		assertEquals(TripPresentation.BankState.UNAVAILABLE, sidebarModel(controller).getPacking().getBank());
		assertTrue(controller.inGameAdvice().contains("Obtain 1 × egg"));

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
		Player player = mock(Player.class);
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.Stop.MEET_COOK.destination);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getAccountType()).thenReturn(AccountType.NORMAL);
		when(config.getRSProfileKey()).thenReturn("fixture-a");

		int[] statuses = {1, 1};
		int[] stack = {0};
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(invocation -> {
			int id = invocation.getArgument(1, Integer.class);
			stack[0] = id == COOKS_ASSISTANT.getId() ? statuses[0] : id == SHEEP_SHEARER.getId() ? statuses[1] : 2;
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
		LocalTripStore local = new LocalTripStore(Filepath.Unchecked.getRooted(preferences));
		var controller = new TripController(client, mock(ClientThread.class), config, manager, local);
		controller.tick(false);
		assertSame(COOKS_ASSISTANT.getQuestHelper(), selected.get());
		controller.tick(false);
		verify(manager, times(1)).startTripQuest(COOKS_ASSISTANT.getQuestHelper());

		statuses[0] = 0;
		// The player reaches Fred with both the wool and the free Cook containers already packed.
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.Stop.HELP_FRED.destination);
		var item = mock(ItemComposition.class);
		when(item.getNote()).thenReturn(-1);
		when(client.getItemDefinition(anyInt())).thenReturn(item);
		var fredSupplies = new Item[22];
		for (int index = 0; index < 20; index++) fredSupplies[index] = new Item(ItemID.BALL_OF_WOOL, 1);
		fredSupplies[20] = new Item(ItemID.BUCKET_EMPTY, 1);
		fredSupplies[21] = new Item(ItemID.POT_EMPTY, 1);
		when(empty.getItems()).thenReturn(fredSupplies);
		controller.tick(false);
		assertSame(SHEEP_SHEARER.getQuestHelper(), selected.get());
		controller.clearSession("Signed out");
		assertNull(selected.get());

		// Fred was completed manually after the logout. A new controller uses live progress and existing opt-in.
		statuses[1] = 2;
		when(empty.getItems()).thenReturn(new Item[0]);
		var restarted = new TripController(client, mock(ClientThread.class), config, manager,
			new LocalTripStore(Filepath.Unchecked.getRooted(preferences)));
		restarted.tick(false);
		assertNull(selected.get(), "An ambiguous Cook hand-in should wait for one confirmation");
		// Stock Quest Helper blocks QuestWeaver even when the player confirms or has all supplies.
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
		assertFalse(new LocalTripStore(Filepath.Unchecked.getRooted(preferences)).read("fixture-b").active);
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
		Player player = mock(Player.class);
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.Stop.MEET_COOK.destination);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getAccountType()).thenReturn(AccountType.NORMAL);
		int[] stack = {1};
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			stack[0] = call.getArgument(1, Integer.class) == COOKS_ASSISTANT.getId() ? 1 : 2;
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		when(config.getRSProfileKey()).thenReturn("fixture");

		var controller = new TripController(client, thread, config, guides,
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)));
		controller.tick(false);
		assertEquals(TripPresentation.Phase.GUIDING, sidebarModel(controller).getPhase());
		controller.toggle("fixture");
		controller.tick(false);
		assertEquals(TripPresentation.Phase.PAUSED, sidebarModel(controller).getPhase());
		controller.skip("fixture");
		controller.tick(false);
		assertEquals(TripPresentation.RouteState.SKIPPED, relevantCookStop(controller));
		assertTrue(sidebarModel(controller).isCanRestore());
		controller.resetSkipped("fixture");
		controller.toggle("fixture");
		controller.tick(false);
		assertEquals(TripPresentation.Phase.GUIDING, sidebarModel(controller).getPhase());
		assertEquals(TripPresentation.RouteState.CURRENT, relevantCookStop(controller));
		assertFalse(sidebarModel(controller).isCanRestore());
	}

	@Test
	void runeMysteriesResumesInVarrockAndReclaimsLostNotesAfterRelog() throws Exception
	{
		Client client = mock(Client.class);
		ConfigManager config = mock(ConfigManager.class);
		QuestManager manager = mock(QuestManager.class);
		ItemContainer inventory = mock(ItemContainer.class);
		Player player = mock(Player.class);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getAccountType()).thenReturn(AccountType.IRONMAN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.AUBURY);
		when(config.getRSProfileKey()).thenReturn("rune-fixture");
		var item = mock(ItemComposition.class);
		when(item.getNote()).thenReturn(-1);
		when(client.getItemDefinition(anyInt())).thenReturn(item);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.RESEARCH_PACKAGE, 1)});

		int[] status = {0};
		int[] stack = {0};
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			stack[0] = call.getArgument(1, Integer.class) == RUNE_MYSTERIES.getId() ? status[0] : 2;
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		when(client.getVarpValue(com.questhelper.questinfo.QuestVarPlayer.QUEST_RUNE_MYSTERIES.getId())).thenReturn(3);
		when(client.getVarbitValue(VarbitID.RUNEMYSTERIES_PACKAGE)).thenReturn(1);
		var controller = new TripController(client, mock(ClientThread.class), config, manager,
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)));
		controller.tick(false);
		var inVarrock = sidebarModel(controller);
		assertEquals(RUNE_MYSTERIES, inVarrock.getCurrent().getQuest());
		assertEquals(LumbridgeTrip.Stop.GET_NOTES.location, inVarrock.getCurrent().getLocation());
		verify(manager).startTripQuest(RUNE_MYSTERIES.getQuestHelper());

		controller.clearSession("Signed out");
		when(client.getVarpValue(com.questhelper.questinfo.QuestVarPlayer.QUEST_RUNE_MYSTERIES.getId())).thenReturn(5);
		when(client.getVarbitValue(VarbitID.RUNEMYSTERIES_NOTES)).thenReturn(1);
		when(inventory.getItems()).thenReturn(new Item[0]);
		controller.tick(false);
		var returnTrip = sidebarModel(controller);
		assertEquals(LumbridgeTrip.Stop.RETURN_NOTES.location, returnTrip.getCurrent().getLocation());
		assertTrue(returnTrip.getPacking().getPack().entries.stream().anyMatch(entry ->
			entry.getItemId() == ItemID.RESEARCH_NOTES && entry.getAction() == TripSupplies.Action.OBTAIN));
		status[0] = 2;
		controller.tick(false);
		assertEquals(TripPresentation.Phase.COMPLETE, sidebarModel(controller).getPhase());
		assertTrue(controller.bankAdvice().isEmpty());
	}

	@Test
	void treasureRouteResumesAtDraynorAndSpendingTheLampMovesXpFromProjectedToLive() throws Exception
	{
		Client client = mock(Client.class);
		ConfigManager config = mock(ConfigManager.class);
		ItemContainer inventory = mock(ItemContainer.class);
		Player player = mock(Player.class);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWorldType()).thenReturn(EnumSet.of(WorldType.MEMBERS));
		when(client.getAccountType()).thenReturn(AccountType.IRONMAN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.Stop.DIG_AT_MARKET.destination);
		when(config.getRSProfileKey()).thenReturn("treasure-fixture");
		var item = mock(ItemComposition.class);
		when(item.getNote()).thenReturn(-1);
		when(client.getItemDefinition(anyInt())).thenReturn(item);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.SPADE, 1)});
		var store = new LocalTripStore(Filepath.Unchecked.getRooted(directory));
		var prefs = new TripPreferences();
		prefs.preferredRewardSkills = Set.of(Skill.SLAYER);
		store.save("treasure-fixture", prefs);
		int[] status = {0};
		int[] stack = {0};
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = id == X_MARKS_THE_SPOT.getId() ? status[0] : id == THE_PATH_OF_GLOUPHRIE.getId() ? 1 : 2;
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
		int progress = com.questhelper.questinfo.QuestVarbits.QUEST_X_MARKS_THE_SPOT.getId();
		when(client.getVarbitValue(progress)).thenReturn(5);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(1_000);
		when(client.getRealSkillLevel(Skill.SLAYER)).thenReturn(9);
		var manager = mock(QuestManager.class);
		var controller = new TripController(client, mock(ClientThread.class), config, manager, store);
		controller.tick(false);
		var digging = sidebarModel(controller);
		assertEquals(LumbridgeTrip.Stop.DIG_AT_MARKET.location, digging.getCurrent().getLocation());
		verify(manager).startTripQuest(X_MARKS_THE_SPOT.getQuestHelper());
		assertTrue(digging.getRewards().getReady().isEmpty());

		when(client.getVarbitValue(progress)).thenReturn(6);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.SPADE, 1), new Item(ItemID.CLUEQUEST_CASKET, 1)});
		controller.tick(false);
		assertEquals(LumbridgeTrip.Stop.RETURN_CASKET.location, sidebarModel(controller).getCurrent().getLocation());
		status[0] = 2;
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.CLUEQUEST_LAMP, 1)});
		controller.tick(false);
		var holding = sidebarModel(controller).getRewards();
		assertEquals(1, holding.getReady().size());
		assertEquals(Map.of(Skill.SLAYER, 1), holding.getReady().get(0).getSkills());
		var slayer = holding.getNeeds().get(0);
		assertEquals(Skill.SLAYER, slayer.getSkill());
		assertEquals(THE_PATH_OF_GLOUPHRIE, slayer.getQuest());
		assertEquals(1_000, slayer.getXp());
		assertEquals(slayer.targetXp() - 1_300, slayer.getTrainingXp());

		when(inventory.getItems()).thenReturn(new Item[0]);
		when(client.getSkillExperience(Skill.SLAYER)).thenReturn(1_300);
		controller.tick(false);
		var spent = sidebarModel(controller).getRewards();
		assertTrue(spent.getReady().isEmpty());
		assertEquals(1_300, spent.getNeeds().get(0).getXp());
		assertEquals(slayer.getTrainingXp(), spent.getNeeds().get(0).getTrainingXp());
	}

	@Test
	void preferencesAreLocalAndPersistOnlyForTheirProfile() throws Exception
	{
		Path file = directory.resolve("trips");
		var store = new LocalTripStore(Filepath.Unchecked.getRooted(file));
		var a = new TripPreferences();
		a.active = true;
		a.skipped.addAll(List.of(LumbridgeTrip.Stop.HELP_FRED, LumbridgeTrip.Stop.GET_NOTES));
		a.cookDeliveries = TripSupplies.MILK_DELIVERED;
		a.preferredRewardSkills = Set.of(Skill.AGILITY, Skill.HERBLORE);
		store.save("fixture-a", a);

		var reloaded = new LocalTripStore(Filepath.Unchecked.getRooted(file));
		assertEquals(a.encode(), reloaded.read("fixture-a").encode());
		assertEquals(a.preferredRewardSkills, reloaded.read("fixture-a").preferredRewardSkills);
		assertEquals("100", reloaded.read("fixture-b").encode());
		assertTrue(reloaded.read("fixture-b").preferredRewardSkills.isEmpty());
		assertEquals("100|AGILITY", TripPreferences.read("100|AGILITY,UNKNOWN,AGILITY,OVERALL").encode());
		assertEquals("100", TripPreferences.read("999").encode());
	}

	private static TripPresentation.RouteState relevantCookStop(TripController controller) throws Exception
	{
		return sidebarModel(controller).getRoute().stream()
			.filter(stop -> stop.getTitle().equals(LumbridgeTrip.Stop.MEET_COOK.title))
			.findFirst().orElseThrow().getState();
	}

	private static TripPresentation sidebarModel(TripController controller) throws Exception
	{
		var content = new AtomicReference<TripPresentation>();
		SwingUtilities.invokeAndWait(() -> content.set(controller.panel().model()));
		return content.get();
	}
}
