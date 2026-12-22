package com.questhelper.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

import com.questhelper.QuestHelperConfig;
import com.questhelper.QuestWeaverPlugin;
import com.questhelper.panel.QuestHelperPanel;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.statemanagement.PlayerStateManager;
import com.questhelper.steps.QuestStep;
import com.questweaver.planner.TripController;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.RuneScapeProfileChanged;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class QuestWeaverLifecycleTest
{
	@Test
	void shutsDownAndUnregistersTheOldGuideBeforeRegisteringTheNext()
	{
		QuestManager manager = new QuestManager();
		manager.eventBus = mock(EventBus.class);
		manager.config = mock(QuestHelperConfig.class);
		manager.clientThread = mock(ClientThread.class);
		manager.questHelperPlugin = mock(QuestWeaverPlugin.class);
		manager.startUp(mock(QuestHelperPanel.class));
		when(manager.questHelperPlugin.canStartGuide()).thenReturn(true);
		QuestHelper cook = mock(QuestHelper.class);
		QuestHelper fred = mock(QuestHelper.class);
		when(cook.getCurrentStep()).thenReturn(mock(QuestStep.class));
		when(fred.getCurrentStep()).thenReturn(mock(QuestStep.class));

		manager.startTripQuest(cook);
		manager.startTripQuest(cook); // a second game tick should not register the guide twice
		assertSame(cook, manager.getSelectedQuest());
		manager.startTripQuest(fred);
		assertSame(fred, manager.getSelectedQuest());
		manager.startTripQuest(cook);
		manager.stopGuidance();
		assertNull(manager.getSelectedQuest());

		var ordered = inOrder(manager.eventBus, cook, fred);
		ordered.verify(manager.eventBus).register(cook);
		ordered.verify(cook).startUp(manager.config);
		ordered.verify(cook).shutDown();
		ordered.verify(manager.eventBus).unregister(cook);
		ordered.verify(manager.eventBus).register(fred);
		ordered.verify(fred).startUp(manager.config);
		ordered.verify(fred).shutDown();
		ordered.verify(manager.eventBus).unregister(fred);
		ordered.verify(manager.eventBus).register(cook);
		ordered.verify(cook).startUp(manager.config);
		ordered.verify(cook).shutDown();
		ordered.verify(manager.eventBus).unregister(cook);
		verify(manager.eventBus, times(2)).register(cook);
		verify(manager.eventBus, times(1)).register(fred);

		when(manager.questHelperPlugin.canStartGuide()).thenReturn(false);
		manager.startTripQuest(fred);
		assertNull(manager.getSelectedQuest());
		verify(manager.eventBus, times(1)).register(fred);
	}

	private static void set(QuestWeaverPlugin plugin, String field, Object value) throws Exception
	{
		var target = QuestWeaverPlugin.class.getDeclaredField(field);
		target.setAccessible(true);
		target.set(plugin, value);
	}

	@ParameterizedTest
	@EnumSource(value = GameState.class, names = {"LOADING", "HOPPING", "CONNECTION_LOST", "LOGIN_SCREEN"})
	void onlySigningOutClearsTheSession(GameState state) throws Exception
	{
		var plugin = new QuestWeaverPlugin();
		var trip = mock(TripController.class);
		var guides = mock(QuestManager.class);
		set(plugin, "trip", trip);
		set(plugin, "questManager", guides);
		set(plugin, "questBankManager", new QuestBankManager());
		set(plugin, "playerStateManager", mock(PlayerStateManager.class));
		set(plugin, "panel", mock(QuestHelperPanel.class));
		QuestContainerManager.getBankData().update(new Item[]{new Item(995, 100)});
		var event = new GameStateChanged();
		event.setGameState(state);
		plugin.onGameStateChanged(event);

		boolean signedOut = state == GameState.LOGIN_SCREEN;
		assertEquals(signedOut ? 0 : 1, QuestContainerManager.getBankData().getItems().length);
		verify(trip, times(signedOut ? 1 : 0)).clearSession(anyString());
		verify(guides, times(signedOut ? 1 : 0)).stopGuidance();
	}

	@Test
	void profileResetIgnoresTheKeyDroppingOutDuringAHop() throws Exception
	{
		var plugin = new QuestWeaverPlugin();
		var trip = mock(TripController.class);
		var config = mock(ConfigManager.class);
		var thread = mock(ClientThread.class);
		doAnswer(call -> { ((Runnable) call.getArgument(0)).run(); return null; }).when(thread).invoke(any(Runnable.class));
		set(plugin, "trip", trip);
		set(plugin, "configManager", config);
		set(plugin, "clientThread", thread);
		set(plugin, "questManager", mock(QuestManager.class));
		set(plugin, "questBankManager", new QuestBankManager());
		set(plugin, "playerStateManager", mock(PlayerStateManager.class));
		set(plugin, "running", true);
		set(plugin, "sessionProfile", "first");
		var changed = QuestWeaverPlugin.class.getDeclaredMethod("onRuneScapeProfileChanged", RuneScapeProfileChanged.class);
		changed.setAccessible(true);
		for (String key : new String[]{null, "first"})
		{
			when(config.getRSProfileKey()).thenReturn(key);
			changed.invoke(plugin, new RuneScapeProfileChanged(null, key));
		}
		verify(trip, never()).clearSession(anyString());
		when(config.getRSProfileKey()).thenReturn("second");
		changed.invoke(plugin, new RuneScapeProfileChanged(null, "second"));
		verify(trip).clearSession(anyString());
	}

	@Test
	void aGuideThatCannotStartLeavesTheTripRunning()
	{
		QuestManager manager = new QuestManager();
		manager.eventBus = mock(EventBus.class);
		manager.config = mock(QuestHelperConfig.class);
		manager.clientThread = mock(ClientThread.class);
		manager.questHelperPlugin = mock(QuestWeaverPlugin.class);
		manager.client = mock(Client.class);
		when(manager.client.isClientThread()).thenReturn(true);
		when(manager.questHelperPlugin.suspendTripForManualGuide()).thenReturn(true);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestHelper finished = mock(QuestHelper.class); // No step for its current state.

		manager.startUpQuest(finished, true);
		verify(manager.questHelperPlugin, never()).suspendTripForManualGuide();

		when(manager.questHelperPlugin.canStartGuide()).thenReturn(true);
		manager.startUpQuest(finished, true);
		assertNull(manager.getSelectedQuest());
		verify(manager.questHelperPlugin).resumeTripAfterFailedGuide();

		QuestHelper cook = mock(QuestHelper.class);
		when(cook.getCurrentStep()).thenReturn(mock(QuestStep.class));
		manager.startUpQuest(cook, true);
		assertSame(cook, manager.getSelectedQuest());
		verify(manager.questHelperPlugin, times(1)).resumeTripAfterFailedGuide();
	}
}
