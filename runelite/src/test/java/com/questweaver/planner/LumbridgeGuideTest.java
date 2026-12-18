package com.questweaver.planner;

import com.google.inject.testing.fieldbinder.Bind;
import com.questhelper.MockedTest;
import com.questhelper.helpers.quests.cooksassistant.CooksAssistant;
import com.questhelper.helpers.quests.sheepshearer.SheepShearer;
import com.questhelper.managers.QuestContainerManager;
import com.questhelper.managers.QuestManager;
import com.questhelper.panel.QuestHelperPanel;
import com.questhelper.questhelpers.BasicQuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.steps.ConditionalStep;
import com.questhelper.steps.QuestStep;
import com.questhelper.tools.QuestHelperWorldMapPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.ui.overlay.worldmap.WorldMapPoint;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LumbridgeGuideTest extends MockedTest
{
	@Bind
	private final WorldMapPointManager worldMap = mock(WorldMapPointManager.class);

	@Test
	void handoffsUseTheRealStepsAndReplaceOnlyQuestMarkers()
	{
		var points = new ArrayList<WorldMapPoint>();
		var unrelated = mock(WorldMapPoint.class);
		points.add(unrelated);
		doAnswer(call -> {
			points.add(call.getArgument(0));
			return null;
		}).when(worldMap).add(any());
		doAnswer(call -> {
			Predicate<WorldMapPoint> remove = call.getArgument(0);
			points.removeIf(remove);
			return null;
		}).when(worldMap).removeIf(any());
		doReturn(true).when(questHelperPlugin).canStartGuide();
		doReturn(true).when(questHelperConfig).showWorldMapPoint();

		var cook = prepare(new CooksAssistant(), QuestHelperQuest.COOKS_ASSISTANT);
		var fred = prepare(new SheepShearer(), QuestHelperQuest.SHEEP_SHEARER);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();

		try
		{
			manager.startTripQuest(cook);
			QuestStep cookIntro = activeStep(cook);
			assertTrue(String.join(" ", cookIntro.getText()).contains("agree to help"));
			assertMarker(points, new WorldPoint(3206, 3214, 0));

			manager.startTripQuest(fred);
			verify(eventBus).unregister(cookIntro);
			assertTrue(String.join(" ", activeStep(fred).getText()).contains("Talk to Fred"));
			assertMarker(points, new WorldPoint(3190, 3273, 0));

			// Resume Cook's Assistant from the live varp, with milk and flour already carried.
			QuestStep fredIntro = activeStep(fred);
			when(client.getVarpValue(VarPlayerID.COOKQUEST)).thenReturn(1);
			carry(1, new Item(ItemID.BUCKET_MILK, 1), new Item(ItemID.POT_FLOUR, 1));
			manager.startTripQuest(cook);
			verify(eventBus).unregister(fredIntro);
			QuestStep eggStep = activeStep(cook);
			assertTrue(String.join(" ", eggStep.getText()).contains("Grab an egg"));
			assertMarker(points, new WorldPoint(3177, 3296, 0));

			carry(2, new Item(ItemID.EGG, 1), new Item(ItemID.BUCKET_MILK, 1), new Item(ItemID.POT_FLOUR, 1));
			((ConditionalStep) cook.getCurrentStep()).onGameTick(new GameTick());
			verify(eventBus).unregister(eggStep);
			assertTrue(String.join(" ", activeStep(cook).getText()).contains("Give the Cook"));
			assertMarker(points, new WorldPoint(3206, 3214, 0));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
		assertNull(manager.getSelectedQuest());
		assertEquals(List.of(unrelated), points);
	}

	private <T extends BasicQuestHelper> T prepare(T helper, QuestHelperQuest quest)
	{
		injector.injectMembers(helper);
		helper.setQuest(quest);
		helper.setInjector(injector);
		helper.setQuestHelperPlugin(questHelperPlugin);
		return helper;
	}

	private void carry(int tick, Item... items)
	{
		when(client.getTickCount()).thenReturn(tick);
		ItemContainer inventory = mock(ItemContainer.class);
		when(inventory.getItems()).thenReturn(items);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		QuestContainerManager.updateInventory(client);
	}

	private static QuestStep activeStep(BasicQuestHelper helper)
	{
		return helper.getCurrentStep().getActiveStep();
	}

	private static void assertMarker(List<WorldMapPoint> points, WorldPoint expected)
	{
		assertEquals(List.of(expected), points.stream().filter(QuestHelperWorldMapPoint.class::isInstance)
			.map(WorldMapPoint::getWorldPoint).collect(Collectors.toList()));
	}
}
