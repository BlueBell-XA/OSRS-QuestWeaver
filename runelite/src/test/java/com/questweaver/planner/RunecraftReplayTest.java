package com.questweaver.planner;

import com.questhelper.managers.QuestManager;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questhelper.questinfo.QuestVarbits;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.QuestState;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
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

class RunecraftReplayTest
{
	@TempDir Path directory;

	@Test
	void templeTutorialXpAlreadyObservedDoesNotAlsoCountAtTheFinalReward() throws Exception
	{
		var game = new SkillGapReplayTest.Scenario(AccountType.IRONMAN, directory);
		game.questStates.put(TEMPLE_OF_THE_EYE, 0);
		game.questStates.put(WHAT_LIES_BELOW, 1);
		when(game.client.getVarbitValue(QuestVarbits.QUEST_TEMPLE_OF_THE_EYE.getId())).thenReturn(125);
		game.position = TEMPLE_FINISH.destination;
		int afterTutorial = 12_500 + 4_210;
		int remaining = Experience.getXpForLevel(35) - (afterTutorial + 5_000);
		game.xp.put(Skill.RUNECRAFT, afterTutorial);
		var beforeClaim = game.observe();
		assertEquals(TEMPLE_OF_THE_EYE, beforeClaim.getCurrent().getQuest());
		assertTrue(beforeClaim.getRoute().stream().anyMatch(row -> row.getQuest() == WHAT_LIES_BELOW
			&& row.getState() == TripPresentation.RouteState.LOCKED && row.getTitle().contains(remaining + " XP")));

		game.questStates.put(TEMPLE_OF_THE_EYE, 2);
		game.xp.merge(Skill.RUNECRAFT, 5_000, Integer::sum);
		game.assertSkillGap(WHAT_LIES_BELOW, Skill.RUNECRAFT, 35, remaining);
		game.xp.merge(Skill.RUNECRAFT, remaining, Integer::sum);
		assertEquals(WHAT_LIES_BELOW, game.observe().getCurrent().getQuest());
	}

	@Test
	void requiresThePrerequisitesAndLiveXpBeforeStartingTemple() throws Exception
	{
		Client client = mock(Client.class);
		var config = mock(ConfigManager.class);
		var guides = mock(QuestManager.class);
		var player = mock(Player.class);
		var inventory = mock(ItemContainer.class);
		var definition = mock(ItemComposition.class);
		var state = new HashMap<Integer, Integer>();
		state.put(RUNE_MYSTERIES.getId(), 1);
		state.put(ENTER_THE_ABYSS.getId(), 1);
		state.put(TEMPLE_OF_THE_EYE.getId(), 1);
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
		when(player.getWorldLocation()).thenReturn(LumbridgeTrip.TOWER);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		when(inventory.getItems()).thenReturn(new Item[0]);
		when(client.getItemDefinition(anyInt())).thenReturn(definition);
		when(definition.getNote()).thenReturn(-1);
		when(config.getRSProfileKey()).thenReturn("runecraft-route");
		when(client.getVarbitValue(VarbitID.PRIESTPERIL_SALVE_DIALOGUE)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.DREAM_LAMPUSED)).thenReturn(1);
		var controller = new TripController(client, mock(ClientThread.class), config, guides,
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)));

		controller.tick(false);
		var initial = view(controller);
		assertEquals(RUNE_MYSTERIES, initial.getCurrent().getQuest());
		assertTrue(initial.getNotice().contains("1500"));
		var upcoming = initial.getRoute().stream().filter(stop -> stop.getState() == TripPresentation.RouteState.UPCOMING)
			.map(TripPresentation.RouteStop::getTitle).collect(java.util.stream.Collectors.toList());
		assertTrue(upcoming.indexOf(RETURN_NOTES.title) < upcoming.indexOf(ABYSS_CONTACT.title));
		assertTrue(upcoming.indexOf(ABYSS_RETURN.title) < upcoming.indexOf(TEMPLE_START.title));
		verify(guides, never()).startTripQuest(ENTER_THE_ABYSS.getQuestHelper());

		state.put(RUNE_MYSTERIES.getId(), 2);
		when(client.getSkillExperience(Skill.RUNECRAFT)).thenReturn(500);
		controller.tick(false);
		assertEquals(ABYSS_CONTACT.location, view(controller).getCurrent().getLocation());
		assertTrue(view(controller).getNotice().contains("1500"));

		// An Ironman has already recorded two alternate readings. Only one reviewed source remains.
		state.put(ENTER_THE_ABYSS.getId(), 0);
		when(client.getVarpValue(QuestVarPlayer.QUEST_ENTER_THE_ABYSS.getId())).thenReturn(2);
		when(client.getVarbitValue(VarbitID.RCU_ESSENCESPOT_BRIMSTAIL)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.RCU_ESSENCESPOT_WIZARDSGUILD)).thenReturn(1);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.SCRYING_ORB_EMPTY, 1)});
		controller.clearSession("Signed out");
		controller.tick(false);
		var replay = view(controller);
		assertEquals(ABYSS_AUBURY.location, replay.getCurrent().getLocation());
		assertFalse(replay.getRoute().stream().anyMatch(stop -> stop.getState() == TripPresentation.RouteState.UPCOMING
			&& (stop.getTitle().equals(ABYSS_SEDRIDOR.title) || stop.getTitle().equals(ABYSS_CROMPERTY.title))));
		when(client.getVarbitValue(VarbitID.RCU_ESSENCESPOT_AUBURY)).thenReturn(1);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.SCRYING_ORB_FULL, 1)});
		controller.tick(false);
		assertEquals(ABYSS_RETURN.location, view(controller).getCurrent().getLocation());

		state.put(ENTER_THE_ABYSS.getId(), 2);
		controller.tick(false);
		var awaitingXp = view(controller);
		assertEquals(TripPresentation.Phase.BLOCKED, awaitingXp.getPhase());
		assertTrue(awaitingXp.getNotice().contains("more Runecraft XP"));
		assertEquals(List.of(awaitingXp.getNotice()), controller.inGameAdvice());
		verify(guides, never()).startTripQuest(TEMPLE_OF_THE_EYE.getQuestHelper());
		when(client.getSkillExperience(Skill.RUNECRAFT)).thenReturn(1500);
		when(client.getRealSkillLevel(Skill.RUNECRAFT)).thenReturn(11);
		controller.tick(false);
		assertEquals(TEMPLE_OF_THE_EYE, view(controller).getCurrent().getQuest());
		assertEquals("Al Kharid toll gate", view(controller).getCurrent().getLocation());
		when(player.getWorldLocation()).thenReturn(TEMPLE_START.destination);
		controller.tick(false);
		assertEquals(TEMPLE_START.location, view(controller).getCurrent().getLocation());

		state.put(TEMPLE_OF_THE_EYE.getId(), 0);
		when(client.getVarbitValue(QuestVarbits.QUEST_TEMPLE_OF_THE_EYE.getId())).thenReturn(15);
		when(inventory.getItems()).thenReturn(new Item[]{new Item(ItemID.TOTE_AMULET, 1), new Item(ItemID.BUCKET_EMPTY, 1)});
		controller.tick(false);
		assertEquals(TEMPLE_TEA.location, view(controller).getCurrent().getLocation());
		assertTrue(view(controller).getPacking().getPack().entries.stream().anyMatch(entry ->
			entry.getAction() == TripSupplies.Action.OBTAIN && entry.getItemId() == ItemID.TOTE_CUP_OF_TEA_STRONG));

		// The outside quest is at the head of another chain. Stay on the active guide inside the Abyss.
		state.put(COOKS_ASSISTANT.getId(), 1);
		when(client.getVarbitValue(QuestVarbits.QUEST_TEMPLE_OF_THE_EYE.getId())).thenReturn(45);
		when(player.getWorldLocation()).thenReturn(new net.runelite.api.coords.WorldPoint(3039, 4834, 0));
		controller.tick(false);
		assertEquals(TEMPLE_RETURN.location, view(controller).getCurrent().getLocation());
		state.put(COOKS_ASSISTANT.getId(), 2);

		when(client.getVarbitValue(QuestVarbits.QUEST_TEMPLE_OF_THE_EYE.getId())).thenReturn(115);
		controller.tick(false);
		assertEquals(TEMPLE_TUTORIAL.location, view(controller).getCurrent().getLocation());
		when(client.getVarbitValue(QuestVarbits.QUEST_TEMPLE_OF_THE_EYE.getId())).thenReturn(125);
		controller.tick(false);
		assertEquals(TEMPLE_FINISH.location, view(controller).getCurrent().getLocation());

		state.put(TEMPLE_OF_THE_EYE.getId(), 2);
		controller.tick(false);
		assertEquals(TripPresentation.Phase.COMPLETE, view(controller).getPhase());
		assertTrue(controller.inGameAdvice().isEmpty());
	}

	@Test
	void reservesWaterBucketAndTeaSlotsBeforeTheTeleport()
	{
		var full = new TripSupplies.Snapshot(java.util.Collections.nCopies(28, new TripSupplies.Stack(ItemID.LOGS, 1, false)),
			List.of(), Optional.empty(), true);
		assertEquals(4, TripSupplies.runecraftPack(full, TEMPLE_TEA, 15).deposit);
		var bankedWater = new TripSupplies.Snapshot(List.of(new TripSupplies.Stack(ItemID.TOTE_AMULET, 1, false)),
			List.of(), Optional.of(List.of(new TripSupplies.Stack(ItemID.BUCKET_WATER, 1, false))), true);
		var pack = TripSupplies.runecraftPack(bankedWater, TEMPLE_TEA, 20);
		assertEquals(List.of("Withdraw 1 × bucket of water (unnoted)"), pack.withdrawals);
		assertTrue(pack.entries.stream().noneMatch(entry -> entry.getItemId() == ItemID.TOTE_CUP_OF_TEA_STRONG));
	}

	@Test
	void respectsAnyThreeReadingsAndSkipsTheConsumedOrbAtFinalDialogue()
	{
		assertEquals(List.of(ABYSS_SEDRIDOR, ABYSS_RETURN),
			RunecraftRoute.abyssStops(QuestState.IN_PROGRESS, 2, 0b01001));
		assertEquals(List.of(ABYSS_RETURN), RunecraftRoute.abyssStops(QuestState.IN_PROGRESS, 3, 0));
		var pack = TripSupplies.runecraftPack(new TripSupplies.Snapshot(List.of(), List.of(), Optional.empty(), false),
			ABYSS_RETURN, 3);
		assertTrue(pack.entries.isEmpty());
		assertEquals(2, pack.leaveFree);
	}

	private static TripPresentation view(TripController controller) throws Exception
	{
		var snapshot = new AtomicReference<TripPresentation>();
		SwingUtilities.invokeAndWait(() -> snapshot.set(controller.panel().model()));
		return snapshot.get();
	}
}
