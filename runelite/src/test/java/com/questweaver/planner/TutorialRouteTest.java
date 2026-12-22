package com.questweaver.planner;

import com.questhelper.managers.QuestManager;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.vars.AccountType;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.questhelper.questinfo.QuestHelperQuest.COOKS_ASSISTANT;
import static com.questhelper.questinfo.QuestHelperQuest.LEARNING_THE_ROPES;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TutorialRouteTest
{
	@TempDir Path directory;
	private final Client client = mock(Client.class);
	private final Player player = mock(Player.class);
	private final Widget hint = mock(Widget.class);
	private int tutorialState;

	TutorialRouteTest()
	{
		when(client.getLocalPlayer()).thenReturn(player);
		when(player.getWorldLocation()).thenReturn(new WorldPoint(3094, 3107, 0));
		when(client.getAccountType()).thenReturn(AccountType.NORMAL);
		when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getWidget(InterfaceID.TutorialOverlay.HINT_TEXT_1)).thenReturn(hint);
		int[] stack = new int[1];
		when(client.getIntStack()).thenReturn(stack);
		doAnswer(call -> {
			int id = call.getArgument(1, Integer.class);
			stack[0] = id == LEARNING_THE_ROPES.getId() ? tutorialState : id == COOKS_ASSISTANT.getId() ? 1 : 2;
			return null;
		}).when(client).runScript(eq(ScriptID.QUEST_STATUS_GET), anyInt());
	}

	@Test
	void resumesFromNativePromptsAndTutorTargetsWithoutAStoredStage()
	{
		tutorialState = 1; // The quest journal is introduced after the first lessons.
		when(client.getWidget(InterfaceID.TutorialPlayerExperience.MAIN)).thenReturn(mock(Widget.class));
		assertEquals(TUTORIAL_BASICS, TutorialRoute.observe(client, null));

		when(client.getWidget(InterfaceID.TutorialPlayerExperience.MAIN)).thenReturn(null);
		when(hint.getText()).thenReturn("<col=ff0000>Use the copper ore and tin ore</col>.");
		assertEquals(TUTORIAL_MINING, TutorialRoute.observe(client, null));
		assertEquals(TUTORIAL_MAGIC, TutorialRoute.remaining(TUTORIAL_MINING).get(4));

		when(hint.getText()).thenReturn("");
		var tutor = mock(NPC.class);
		when(tutor.getId()).thenReturn(NpcID.TUT2_COMBAT_TUTOR);
		when(client.getHintArrowNpc()).thenReturn(tutor);
		assertEquals(TUTORIAL_COMBAT, TutorialRoute.observe(client, null));
		when(client.getHintArrowNpc()).thenReturn(null);
		assertEquals(TUTORIAL_COMBAT, TutorialRoute.observe(client, TUTORIAL_COMBAT));
		assertEquals(TUTORIAL_RESUME, TutorialRoute.observe(client, null));
	}

	@Test
	void completesGroupDepartureAndLeavesLaterVisitsToTheRegularPlanner()
	{
		tutorialState = 2;
		when(client.getAccountType()).thenReturn(AccountType.GROUP_IRONMAN);
		assertEquals(TUTORIAL_GROUP, TutorialRoute.observe(client, TUTORIAL_MAGIC));
		assertEquals(List.of(TUTORIAL_GROUP), TutorialRoute.remaining(TUTORIAL_GROUP));
		assertNull(TutorialRoute.observe(client, null));

		when(player.getWorldLocation()).thenReturn(MEET_COOK.destination);
		when(client.getWidget(InterfaceID.TutorialOverlay.HINT_LAYER)).thenReturn(mock(Widget.class));
		assertNull(TutorialRoute.observe(client, TUTORIAL_GROUP));
	}

	@Test
	void tutorialOnlyItineraryHandsOffToTheCookAfterArrivalAndClearsOnLogout() throws Exception
	{
		var config = mock(ConfigManager.class);
		when(config.getRSProfileKey()).thenReturn("tutorial-fixture");
		var manager = mock(QuestManager.class);
		var controller = new TripController(client, mock(ClientThread.class), config, manager,
			new LocalTripStore(Filepath.Unchecked.getRooted(directory)));
		when(hint.getText()).thenReturn("Cast Wind Strike on a chicken.");
		controller.tick(false);
		assertEquals(LEARNING_THE_ROPES, view(controller).getCurrent().getQuest());
		assertTrue(view(controller).getRoute().stream().allMatch(stop -> stop.getQuest() == LEARNING_THE_ROPES));
		assertTrue(controller.inGameAdvice().get(0).contains("Wind Strike"));
		verify(manager, never()).startTripQuest(COOKS_ASSISTANT.getQuestHelper());

		tutorialState = 2;
		when(hint.getText()).thenReturn("Use Lumbridge Home Teleport.");
		controller.tick(false);
		assertEquals(LEARNING_THE_ROPES, view(controller).getCurrent().getQuest());
		assertTrue(controller.inGameAdvice().get(0).contains("before leaving"));

		when(player.getWorldLocation()).thenReturn(MEET_COOK.destination);
		when(hint.getText()).thenReturn("");
		controller.tick(false);
		assertEquals(COOKS_ASSISTANT, view(controller).getCurrent().getQuest());
		verify(manager).startTripQuest(COOKS_ASSISTANT.getQuestHelper());

		controller.clearSession("Sign in to resume.");
		assertTrue(controller.inGameAdvice().isEmpty());
		assertEquals(TripPresentation.Phase.DISCONNECTED, view(controller).getPhase());
	}

	private static TripPresentation view(TripController controller) throws Exception
	{
		var view = new AtomicReference<TripPresentation>();
		SwingUtilities.invokeAndWait(() -> view.set(controller.panel().model()));
		return view.get();
	}
}
