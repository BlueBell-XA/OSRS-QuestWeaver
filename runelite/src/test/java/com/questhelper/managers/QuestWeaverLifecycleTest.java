package com.questhelper.managers;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

import com.questhelper.QuestHelperConfig;
import com.questhelper.QuestWeaverPlugin;
import com.questhelper.panel.QuestHelperPanel;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.steps.QuestStep;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import org.junit.jupiter.api.Test;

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
}
