package com.questweaver.planner;

import com.questhelper.helpers.quests.makinghistory.MakingHistory;

import com.google.inject.testing.fieldbinder.Bind;
import com.questhelper.MockedTest;
import com.questhelper.QuestHelperConfig;
import com.questhelper.helpers.miniquests.curseoftheemptylord.CurseOfTheEmptyLord;
import com.questhelper.helpers.miniquests.thegeneralsshadow.TheGeneralsShadow;
import com.questhelper.helpers.quests.akingdomdivided.AKingdomDivided;
import com.questhelper.helpers.quests.cooksassistant.CooksAssistant;
import com.questhelper.helpers.quests.clientofkourend.ClientOfKourend;
import com.questhelper.helpers.quests.deserttreasure.DesertTreasure;
import com.questhelper.helpers.quests.deviousminds.DeviousMinds;
import com.questhelper.helpers.quests.hazeelcult.HazeelCult;
import com.questhelper.helpers.quests.hazeelcult.HazeelValves;
import com.questhelper.helpers.quests.monkeymadnessi.MonkeyMadnessI;
import com.questhelper.helpers.quests.myarmsbigadventure.MyArmsBigAdventure;
import com.questhelper.helpers.quests.makingfriendswithmyarm.MakingFriendsWithMyArm;
import com.questhelper.helpers.quests.runemysteries.RuneMysteries;
import com.questhelper.helpers.quests.swansong.SwanSong;
import com.questhelper.helpers.quests.secretsofthenorth.SecretsOfTheNorth;
import com.questhelper.helpers.quests.thegardenofdeath.TheGardenOfDeath;
import com.questhelper.helpers.miniquests.hisfaithfulservants.HisFaithfulServants;
import com.questhelper.helpers.quests.coldwar.ColdWar;
import com.questhelper.helpers.quests.sheepshearer.SheepShearer;
import com.questhelper.helpers.quests.waterfallquest.WaterfallQuest;
import com.questhelper.managers.QuestContainerManager;
import com.questhelper.managers.QuestManager;
import com.questhelper.panel.QuestHelperPanel;
import com.questhelper.questhelpers.BasicQuestHelper;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.questinfo.QuestVarPlayer;
import com.questhelper.steps.ConditionalStep;
import com.questhelper.steps.QuestStep;
import com.questhelper.tools.QuestHelperWorldMapPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.ui.overlay.worldmap.WorldMapPoint;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
	void cookGuideUsesFreeContainersAndExitsTheCellarAfterPickup()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var cook = prepare(new CooksAssistant(), QuestHelperQuest.COOKS_ASSISTANT);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarpValue(VarPlayerID.COOKQUEST)).thenReturn(1);
			var player = client.getLocalPlayer();
			when(player.getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			var view = client.getTopLevelWorldView();
			when(view.getBaseX()).thenReturn(3209);
			when(view.getBaseY()).thenReturn(3216);
			manager.startTripQuest(cook);
			assertTrue(String.join(" ", activeStep(cook).getText()).contains("kitchen trapdoor"));

			when(view.getBaseY()).thenReturn(9616);
			((ConditionalStep) cook.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(cook).getText()).contains("Pick up the empty bucket"));
			carry(1, new Item(ItemID.BUCKET_EMPTY, 1));
			((ConditionalStep) cook.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(cook).getText()).contains("ladder back to the kitchen"));

			when(view.getBaseY()).thenReturn(3216);
			((ConditionalStep) cook.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(cook).getText()).contains("pot from the kitchen table"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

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

	@Test
	void runeMysteriesGuideRecoversMissingNotesAndReturnsToTheTower()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var rune = prepare(new RuneMysteries(), QuestHelperQuest.RUNE_MYSTERIES);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();

		try
		{
			when(client.getVarpValue(QuestVarPlayer.QUEST_RUNE_MYSTERIES.getId())).thenReturn(5);
			when(client.getVarbitValue(VarbitID.RUNEMYSTERIES_NOTES)).thenReturn(1);
			carry(1);
			manager.startTripQuest(rune);
			var recovery = activeStep(rune);
			assertTrue(String.join(" ", recovery.getText()).contains("Talk to Aubury again"));

			carry(2, new Item(ItemID.RESEARCH_NOTES, 1));
			((ConditionalStep) rune.getCurrentStep()).onGameTick(new GameTick());
			verify(eventBus).unregister(recovery);
			assertTrue(String.join(" ", activeStep(rune).getText()).contains("Bring the research notes"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
		assertNull(manager.getSelectedQuest());
	}

	@Test
	void kourendGuideUsesTheChosenUnvisitedShop()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new ClientOfKourend(), QuestHelperQuest.CLIENT_OF_KOUREND);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.VEOS_PROGRESS)).thenReturn(1);
			carry(1, new Item(ItemID.VEOS_SCROLL, 1), new Item(ItemID.VEOS_QUILL, 1));
			helper.setPreferredStore(ClientOfKourend.Store.HOSIDIUS);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Horace"));

			// A completed store cannot remain selected even if the planner has not run its next tick.
			when(client.getVarbitValue(VarbitID.VEOS_HOSIDIUS)).thenReturn(1);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Leenz"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void kingdomGuideUsesTheChosenErrandAfterTheHouseBriefings()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new AKingdomDivided(), QuestHelperQuest.A_KINGDOM_DIVIDED);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.AKD)).thenReturn(124);
			when(client.getVarbitValue(VarbitID.AKD_ARCEUUS_HELPED)).thenReturn(2);
			when(client.getVarbitValue(VarbitID.AKD_HOSIDIUS_HELPED)).thenReturn(2);
			when(client.getVarbitValue(VarbitID.AKD_LOVAKENGJ_HELPED)).thenReturn(2);
			when(client.getVarbitValue(VarbitID.AKD_PISCARILIUS_HELPED)).thenReturn(8);
			when(client.getVarbitValue(VarbitID.AKD_SHAYZIEN_HELPED)).thenReturn(2);
			helper.setPreferredErrand(AKingdomDivided.Errand.PISCARILIUS);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Enter the Chasm of Fire"));

			helper.setPreferredErrand(AKingdomDivided.Errand.SHAYZIEN);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("eastern wine barrel"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void makingHistoryGuideUsesThePlannedInterviewAndFallsBackToTheManualOrder()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new MakingHistory(), QuestHelperQuest.MAKING_HISTORY);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.MAKINGHISTORY_PROG)).thenReturn(1);
			helper.setPreferredErrand(MakingHistory.Errand.WARRIOR);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Blanin"));

			helper.setPreferredErrand(MakingHistory.Errand.GHOST);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Droalak"));

			helper.setPreferredErrand(null);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Silver Merchant"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void natureSpiritGuideReplacesTheScrollBeforeReturningToTheLog()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.naturespirit.NatureSpirit(), QuestHelperQuest.NATURE_SPIRIT);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarpValue(QuestVarPlayer.QUEST_NATURE_SPIRIT.getId())).thenReturn(40);
			carry(1, new Item(ItemID.USED_BLOOM_SPELL, 1), new Item(ItemID.ROTTEN_FOOD, 1));
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("summon Filliman"));

			carry(2, new Item(ItemID.BLOOM_SPELL, 1), new Item(ItemID.USED_BLOOM_SPELL, 1));
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("next to a rotten log"));

			carry(3, new Item(ItemID.USED_BLOOM_SPELL, 2), new Item(ItemID.MORTMYREMUSHROOM, 1));
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("brown stone"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void belowIceMountainGuideUsesTheSelectedRecruitAndThenRestoresTheManualOrder()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.belowicemountain.BelowIceMountain(),
			QuestHelperQuest.BELOW_ICE_MOUNTAIN);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.BIM)).thenReturn(10);
			helper.setPreferredRecruit(BelowIceProgress.recruit(LumbridgeTrip.Stop.BIM_BURNTOF));
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Talk to Burntof"));

			helper.setPreferredRecruit(BelowIceProgress.recruit(LumbridgeTrip.Stop.BIM_MARLEY));
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Speak to Marley"));

			helper.setPreferredRecruit(null);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("recruit Checkal"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void waterfallGuideRecoversThePebbleAfterGolriesDialogueFlagWasSet()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new WaterfallQuest(), QuestHelperQuest.WATERFALL_QUEST);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarpValue(QuestVarPlayer.QUEST_WATERFALL_QUEST.getId())).thenReturn(4);
			when(client.getVarbitValue(VarbitID.WATERFALL_GOLRIE_CHAT)).thenReturn(1);
			carry(1);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("go down the ladder"));

			carry(2, new Item(ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST, 1));
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Glarial's Tombstone"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void monkeyMadnessTripGuideUsesOneTalismanForTheQuestGreegree()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new MonkeyMadnessI(), QuestHelperQuest.MONKEY_MADNESS_I);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarpValue(QuestVarPlayer.QUEST_MONKEY_MADNESS_I.getId())).thenReturn(3);
			when(client.getVarbitValue(VarbitID.MM_GARKOR)).thenReturn(2);
			carry(1, new Item(ItemID.MM_AMULET_OF_MONKEY_SPEAK, 1), new Item(ItemID.MM_MONKEY_TALISMAN, 1),
				new Item(ItemID.MM_NORMAL_MONKEY_BONES, 1));
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("get ready for Recipe for Disaster"));

			helper.setCapeTrip(true);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("return to Ape Atoll"));
			manager.stopGuidance();

			// A fresh manual guide still offers the existing optional collection route.
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("get ready for Recipe for Disaster"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void desertTreasureGuideFollowsThePlannedDiamondAndRestoresTheManualOrder()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new DesertTreasure(), QuestHelperQuest.DESERT_TREASURE);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.DESERTTREASURE)).thenReturn(11);
			helper.setTripRoute(DesertTreasure.Route.BLOOD, false);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Malak"));

			helper.setTripRoute(DesertTreasure.Route.SHADOW, false);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Rasolo"));

			carry(1, new Item(ItemID.FD_BLOOD_DIAMOND, 1));
			helper.setTripRoute(DesertTreasure.Route.BLOOD, true);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Place all"));

			helper.setTripRoute(null, false);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("smokey well"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void deviousMindsGuideChangesFromOrbRecoveryToThePreparedPouch()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new DeviousMinds(), QuestHelperQuest.DEVIOUS_MINDS);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.DEVIOUS_MAIN)).thenReturn(30);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("replacement orb"));

			carry(1, new Item(ItemID.DEVIOUS_GLOWINGORB, 1), new Item(ItemID.RCU_POUCH_COLOSSAL, 1));
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Use the Orb"));

			carry(2, new Item(ItemID.DEVIOUS_GLOWINGPOUCH_COLOSSAL, 1));
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Mage of Zamorak"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void curseGuideReceivesValdezsAssignmentWhileTheGuideIsOpen()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new CurseOfTheEmptyLord(), QuestHelperQuest.CURSE_OF_THE_EMPTY_LORD);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Glarial"));

			when(client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER)).thenReturn(2);
			when(client.getVarbitValue(VarbitID.SECRET_GHOST1_BACKSTORY)).thenReturn(1);
			helper.onVarbitChanged(new VarbitChanged());
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Bandit Camp in the Wilderness"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void generalsShadowGuideFollowsTheSelectedScoutAndSkipsAnObservedConversation()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new TheGeneralsShadow(), QuestHelperQuest.THE_GENERALS_SHADOW);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.SHADOW_MAJ_MAIN)).thenReturn(15);
			helper.setPreferredScout(TheGeneralsShadow.Scout.KARAMJA);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Tai Bwo Wannai"));

			when(client.getVarbitValue(VarbitID.SHADOW_MAJ_SCOUT1)).thenReturn(1);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("The Outpost"));

			helper.setPreferredScout(TheGeneralsShadow.Scout.SHANTAY);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Shantay Pass"));

			helper.setPreferredScout(null);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("The Outpost"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void hazeelValvesRememberConfirmedTurnsPerProfileAndClearThemWhenTheRaftIsDenied()
	{
		var profile = new String[]{"first"};
		var masks = new java.util.HashMap<String, Integer>();
		var denials = new java.util.HashSet<String>();
		when(configManager.getRSProfileKey()).thenAnswer(call -> profile[0]);
		when(configManager.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "hazeelConfirmedValves", Integer.class))
			.thenAnswer(call -> masks.get(profile[0]));
		doAnswer(call -> {
			masks.put(profile[0], call.getArgument(2));
			return null;
		}).when(configManager).setRSProfileConfiguration(eq(QuestHelperConfig.QUEST_BACKGROUND_GROUP), eq("hazeelConfirmedValves"), any(Integer.class));
		when(configManager.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "hazeelRaftDenied", Boolean.class))
			.thenAnswer(call -> denials.contains(profile[0]));
		doAnswer(call -> {
			denials.add(profile[0]);
			return null;
		}).when(configManager).setRSProfileConfiguration(eq(QuestHelperConfig.QUEST_BACKGROUND_GROUP), eq("hazeelRaftDenied"), eq(true));
		doAnswer(call -> {
			denials.remove(profile[0]);
			return null;
		}).when(configManager).unsetRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "hazeelRaftDenied");

		var west = HazeelValves.Valve.WEST_CLOCK_TOWER;
		var east = HazeelValves.Valve.EAST_CLOCK_TOWER;
		HazeelValves.observe(configManager, west.point, "Turn it to the right.");
		assertEquals(0, HazeelValves.confirmed(configManager));
		HazeelValves.observe(configManager, west.point, "<col=ff0000>You turn the valve to the right.</col>");
		assertTrue(west.confirmed(HazeelValves.confirmed(configManager)));
		HazeelValves.observe(configManager, east.point, "You turn the valve to the right.");
		assertTrue(!east.confirmed(HazeelValves.confirmed(configManager)));
		HazeelValves.observe(configManager, east.point, "You turn the valve to the left.");
		assertTrue(east.confirmed(HazeelValves.confirmed(configManager)));

		profile[0] = "second";
		assertEquals(0, HazeelValves.confirmed(configManager));
		profile[0] = "first";
		HazeelValves.observe(configManager, west.point, "You turn the valve to the left.");
		assertTrue(!west.confirmed(HazeelValves.confirmed(configManager)));
		assertTrue(east.confirmed(HazeelValves.confirmed(configManager)));
		HazeelValves.observeCrossing(configManager, new WorldPoint(2607, 9673, 0));
		assertEquals(HazeelValves.ALL_TURNED, HazeelValves.confirmed(configManager));
		HazeelValves.observe(configManager, new WorldPoint(2568, 9679, 0), "The current is flowing against the raft.");
		assertEquals(0, HazeelValves.confirmed(configManager));
		assertTrue(HazeelValves.wasDenied(configManager));
		profile[0] = "second";
		assertEquals(false, HazeelValves.wasDenied(configManager));
		profile[0] = "first";
		HazeelValves.observeCrossing(configManager, new WorldPoint(2607, 9673, 0));
		assertEquals(false, HazeelValves.wasDenied(configManager));
	}

	@Test
	void hazeelGuideHonoursTheSelectedValveAndAConfirmedTurnOnRestart()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new HazeelCult(), QuestHelperQuest.HAZEEL_CULT);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarpValue(VarPlayerID.HAZEELCULTQUEST)).thenReturn(4);
			when(client.getVarbitValue(VarbitID.HAZEELCULT_CLIVET_LOCATION)).thenReturn(1);
			when(configManager.getRSProfileKey()).thenReturn("character");
			helper.setPreferredValve(HazeelValves.Valve.MONASTERY);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("north of the monastery"));
			manager.stopGuidance();

			when(configManager.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "hazeelConfirmedValves", Integer.class))
				.thenReturn(1 << HazeelValves.Valve.MONASTERY.ordinal());
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("west of the Clock Tower"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void gardenDeathGuideRecoversTheJournalThenPromptsThePlayerToReadIt()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new TheGardenOfDeath(), QuestHelperQuest.THE_GARDEN_OF_DEATH);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.TGOD)).thenReturn(2);
			carry(1);
			manager.startTripQuest(helper);
			String missing = String.join(" ", activeStep(helper).getText());
			assertTrue(missing.contains("Search the tent"), missing);
			manager.stopGuidance();

			carry(2, new Item(ItemID.TGOD_JOURNAL, 1));
			manager.startTripQuest(helper);
			String recovered = String.join(" ", activeStep(helper).getText());
			assertTrue(recovered.contains("Read the journal"), recovered);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void barcrawlGuideFollowsTheSelectedUnsignedPub()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.miniquests.alfredgrimhandsbarcrawl.AlfredGrimhandsBarcrawl(),
			QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarpValue(net.runelite.api.gameval.VarPlayerID.BARCRAWL)).thenReturn(1);
			carry(1, new Item(ItemID.BARCRAWL_CARD, 1));
			helper.setTripPub(com.questhelper.helpers.miniquests.alfredgrimhandsbarcrawl.BarcrawlPub.DRAGON_INN);
			manager.startTripQuest(helper);
			String action = String.join(" ", activeStep(helper).getText());
			assertTrue(action.contains("Dragon Inn"), action);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void horrorGuideRecoversALostKeyAfterCompletingBothBridgeRepairs()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.horrorfromthedeep.HorrorFromTheDeep(), QuestHelperQuest.HORROR_FROM_THE_DEEP);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.HORRORQUEST)).thenReturn(1);
			when(client.getVarbitValue(VarbitID.HORRORBRIDGELEFT)).thenReturn(1);
			when(client.getVarbitValue(VarbitID.HORRORBRIDGERIGHT)).thenReturn(1);
			when(client.getVarbitValue(VarbitID.HORRORAGILITYKEY)).thenReturn(1);
			manager.startTripQuest(helper);
			String action = String.join(" ", activeStep(helper).getText());
			assertTrue(action.contains("Gunnjorn"), action);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void uzerGolemGuideReturnsToTheCabinetForALostStatuette()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.thegolem.TheGolem(), QuestHelperQuest.THE_GOLEM);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getLocalPlayer().getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(3257);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(3453);
			when(client.getTopLevelWorldView().getPlane()).thenReturn(1);
			when(client.getVarbitValue(com.questhelper.questinfo.QuestVarbits.QUEST_THE_GOLEM.getId())).thenReturn(3);
			when(client.getVarbitValue(VarbitID.GOLEM_RETRIEVED_STATUETTE)).thenReturn(1);
			carry(1, new Item(ItemID.GOLEM_STATUETTEKEY, 1));
			manager.startTripQuest(helper);
			String action = String.join(" ", activeStep(helper).getText());
			assertTrue(action.contains("display case"), action);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void witchHouseGuideReturnsToTheFountainAfterLosingTheBallAndShedKey()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.witchshouse.WitchsHouse(), QuestHelperQuest.WITCHS_HOUSE);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getLocalPlayer().getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(2904);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(3470);
			when(client.getVarpValue(net.runelite.api.gameval.VarPlayerID.BALLQUEST)).thenReturn(6);
			manager.startTripQuest(helper);
			String action = String.join(" ", activeStep(helper).getText());
			assertTrue(action.contains("search the fountain"), action);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void desertTwoGuideFollowsThePlannedExpeditionAndResumesTheFinalCutscene()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.deserttreasureii.DesertTreasureII(), QuestHelperQuest.DESERT_TREASURE_II);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.DT2)).thenReturn(42);
			helper.setTripExpedition(2);
			manager.startTripQuest(helper);
			String duke = String.join(" ", activeStep(helper).getText());
			assertTrue(duke.contains("basalt cave in Weiss"), duke);
			manager.stopGuidance();

			helper.setTripExpedition(null);
			when(client.getLocalPlayer().getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(3296);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(6444);
			when(client.getVarbitValue(VarbitID.DT2)).thenReturn(98);
			manager.startTripQuest(helper);
			String end = String.join(" ", activeStep(helper).getText());
			assertTrue(end.contains("defeat the wights"), end);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void enakhraGuideRecoversTheOriginalHeadAndRecognisesALitCandle()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.enakhraslament.EnakhrasLament(), QuestHelperQuest.ENAKHRAS_LAMENT);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getLocalPlayer().getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			var world = client.getTopLevelWorldView();
			when(world.getBaseX()).thenReturn(3127);
			when(world.getBaseY()).thenReturn(9324);
			when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(20);
			when(client.getVarbitValue(VarbitID.ENAKH_LAZIM_REALLYAMAGE)).thenReturn(1);
			when(client.getVarbitValue(VarbitID.ENAKH_FALLEN_STATUE_MULTIVAR)).thenReturn(63);
			manageEnakhraStep(manager, helper, "for the stone head");

			when(world.getBaseX()).thenReturn(3116);
			when(world.getBaseY()).thenReturn(9309);
			when(world.getPlane()).thenReturn(1);
			when(client.getVarbitValue(VarbitID.ENAKH_QUEST)).thenReturn(30);
			for (int flag : List.of(VarbitID.ENAKH_BLOOD_ROOM, VarbitID.ENAKH_ICE_ROOM, VarbitID.ENAKH_SMOKE_ROOM,
				VarbitID.ENAKH_BRAZIER_1_MULTIVAR, VarbitID.ENAKH_BRAZIER_2_MULTIVAR,
				VarbitID.ENAKH_BRAZIER_3_MULTIVAR, VarbitID.ENAKH_BRAZIER_4_MULTIVAR))
				when(client.getVarbitValue(flag)).thenReturn(1);
			carry(1, new Item(ItemID.UNLIT_CANDLE, 1), new Item(ItemID.TINDERBOX, 1));
			manageEnakhraStep(manager, helper, "Light the ordinary candle");
			carry(2, new Item(ItemID.LIT_CANDLE, 1));
			manageEnakhraStep(manager, helper, "Use a lit candle");
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	private void manageEnakhraStep(QuestManager manager, BasicQuestHelper helper, String expected)
	{
		manager.startTripQuest(helper);
		String description = String.join(" ", activeStep(helper).getText());
		assertTrue(description.contains(expected), description);
		manager.stopGuidance();
	}

	@Test
	void barrowsGuideResumesTheChestWithoutRediscoveringTheTunnelAfterALogin()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new HisFaithfulServants(), QuestHelperQuest.HIS_FAITHFUL_SERVANTS);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			var player = client.getLocalPlayer();
			when(player.getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(3551);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(9695);
			when(client.getVarbitValue(VarbitID.HFS)).thenReturn(2);
			for (int flag : List.of(VarbitID.BARROWS_KILLED_AHRIM, VarbitID.BARROWS_KILLED_DHAROK,
				VarbitID.BARROWS_KILLED_GUTHAN, VarbitID.BARROWS_KILLED_TORAG, VarbitID.BARROWS_KILLED_VERAC))
				when(client.getVarbitValue(flag)).thenReturn(1);
			manager.startTripQuest(helper);
			String spawn = String.join(" ", activeStep(helper).getText());
			assertTrue(spawn.contains("Open the chest"), spawn);
			manager.stopGuidance();

			when(client.getVarbitValue(VarbitID.BARROWS_KILLED_KARIL)).thenReturn(1);
			manager.startTripQuest(helper);
			String loot = String.join(" ", activeStep(helper).getText());
			assertTrue(loot.contains("Search the chest"), loot);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void secretsGuideDirectsPlayersToTheNorthernCluesWithPuzzleAnswersDisabled()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		when(questHelperConfig.solvePuzzles()).thenReturn(false);
		var helper = prepare(new SecretsOfTheNorth(), QuestHelperQuest.SECRETS_OF_THE_NORTH);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			var player = client.getLocalPlayer();
			when(player.getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(2917);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(10338);
			when(client.getVarbitValue(VarbitID.SOTN)).thenReturn(72);
			carry(1, new Item(ItemID.SOTN_GHORROCK_LEVER, 1));
			manager.startTripQuest(helper);
			String northGate = String.join(" ", activeStep(helper).getText());
			assertTrue(northGate.contains("ancient map"), northGate);
			manager.stopGuidance();

			when(client.getVarbitValue(VarbitID.SOTN_GHORROCK_GATE_1)).thenReturn(1);
			when(client.getVarbitValue(VarbitID.SOTN_GHORROCK_LEVER)).thenReturn(2);
			carry(2, new Item(ItemID.SOTN_GHORROCK_SHARD_1, 1));
			manager.startTripQuest(helper);
			String centre = String.join(" ", activeStep(helper).getText());
			assertTrue(centre.contains("Duke’s note"), centre);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void weissGuideRequestsMissingFireNotesBeforeShowingTheReadStep()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new MakingFriendsWithMyArm(), QuestHelperQuest.MAKING_FRIENDS_WITH_MY_ARM);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getVarbitValue(VarbitID.MY2ARM_STATUS)).thenReturn(195);
			carry(1);
			manager.startTripQuest(helper);
			String missing = String.join(" ", activeStep(helper).getText());
			assertTrue(missing.contains("Talk to Snowflake"), missing);
			manager.stopGuidance();

			carry(2, new Item(ItemID.MY2ARM_BOOK, 1));
			manager.startTripQuest(helper);
			String recovered = String.join(" ", activeStep(helper).getText());
			assertTrue(recovered.contains("Read the Weiss fire notes"), recovered);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void coldWarGuideResumesTheAgilityCourseFromOutsideTheAvalanche()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new ColdWar(), QuestHelperQuest.COLD_WAR);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			var player = client.getLocalPlayer();
			when(player.getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(2644);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(4008);
			when(client.getTopLevelWorldView().getPlane()).thenReturn(1);
			when(client.getVarbitValue(VarbitID.PENG_QUEST)).thenReturn(100);
			manager.startTripQuest(helper);
			String undisguised = String.join(" ", activeStep(helper).getText());
			assertTrue(undisguised.contains("Tuxedo-time Larry"), undisguised);
			manager.stopGuidance();

			when(client.getVarbitValue(VarbitID.PENG_TRANSMOG)).thenReturn(1);
			manager.startTripQuest(helper);
			String disguised = String.join(" ", activeStep(helper).getText());
			assertTrue(disguised.contains("Enter the avalanche"), disguised);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void swanSongGuideReentersTheColonyThenAsksFranklinForAMissingHammer()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new SwanSong(), QuestHelperQuest.SWAN_SONG);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			var player = client.getLocalPlayer();
			when(player.getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(2345);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(3651);
			when(client.getVarbitValue(VarbitID.SWANSONG)).thenReturn(70);
			when(client.getVarbitValue(VarbitID.SWANSONG_FRANKLIN)).thenReturn(3);
			when(client.getVarbitValue(VarbitID.SWANSONG_WALL_1)).thenReturn(1);
			carry(1, new Item(ItemID.IRON_SHEET, 4));
			manager.startTripQuest(helper);
			var entrance = String.join(" ", activeStep(helper).getText());
			assertTrue(entrance.contains("Enter the Fishing Colony"), entrance);
			manager.stopGuidance();

			when(client.getTopLevelWorldView().getBaseY()).thenReturn(3676);
			manager.startTripQuest(helper);
			var request = String.join(" ", activeStep(helper).getText());
			assertTrue(request.contains("ask for a hammer"), request);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void lunarGuideUsesTheOilAlreadyInTheStillBeforeLightingTheLantern()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.lunardiplomacy.LunarDiplomacy(),
			QuestHelperQuest.LUNAR_DIPLOMACY);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getLocalPlayer().getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(2934);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(3210);
			when(client.getVarbitValue(VarbitID.LUNAR_QUEST_MAIN)).thenReturn(110);
			var emptyLantern = new Item(ItemID.BULLSEYE_LANTERN_EMPTY_LUNAR_QUEST, 1);
			carry(1, emptyLantern, new Item(ItemID.SWAMP_TAR, 1));
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Use the swamp tar on the oil still"));

			when(client.getVarbitValue(VarbitID.LAMP_OIL_STILL_STATE)).thenReturn(1);
			carry(2, emptyLantern);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Use the empty emerald lantern"));

			when(client.getVarbitValue(VarbitID.LAMP_OIL_STILL_STATE)).thenReturn(0);
			carry(3, new Item(ItemID.BULLSEYE_LANTERN_UNLIT_LUNAR_QUEST, 1), new Item(ItemID.TINDERBOX, 1));
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Light the emerald lantern"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void meatAndGreetGuideReturnsToLeliaBeforeAndAfterTheMinotaur()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new com.questhelper.helpers.quests.meatandgreet.MeatAndGreet(),
			QuestHelperQuest.MEAT_AND_GREET);
		helper.setConfig(questHelperConfig);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			when(client.getLocalPlayer().getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			var view = client.getTopLevelWorldView();
			when(view.getBaseX()).thenReturn(1796);
			when(view.getBaseY()).thenReturn(3106);
			when(client.getVarbitValue(VarbitID.MAG)).thenReturn(16);
			carry(1, new Item(ItemID.MAG_COLOSSEUM_KEBAB, 1));
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Head into the Fortis Colosseum"));
			when(view.getBaseX()).thenReturn(1819);
			when(view.getBaseY()).thenReturn(9484);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("after letting her taste"));

			manager.stopGuidance();
			when(client.getVarbitValue(VarbitID.MAG)).thenReturn(22);
			when(view.getBaseX()).thenReturn(1796);
			when(view.getBaseY()).thenReturn(3106);
			carry(2);
			manager.startTripQuest(helper);
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("Head into the Fortis Colosseum"));
			when(view.getBaseX()).thenReturn(1819);
			when(view.getBaseY()).thenReturn(9484);
			((ConditionalStep) helper.getCurrentStep()).onGameTick(new GameTick());
			assertTrue(String.join(" ", activeStep(helper).getText()).contains("after defeating the Minotaur"));
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	@Test
	void myArmGuideFollowsTubersThenDibberThenCropCare()
	{
		doReturn(true).when(questHelperPlugin).canStartGuide();
		var helper = prepare(new MyArmsBigAdventure(), QuestHelperQuest.MY_ARMS_BIG_ADVENTURE);
		var manager = injector.getInstance(QuestManager.class);
		manager.startUp(mock(QuestHelperPanel.class));
		QuestContainerManager.clear();
		try
		{
			var farmer = client.getLocalPlayer();
			when(farmer.getWorldLocation()).thenReturn(new WorldPoint(2829, 3695, 0));
			when(farmer.getLocalLocation()).thenReturn(new LocalPoint(64, 64, -1));
			when(client.getTopLevelWorldView().getBaseX()).thenReturn(2829);
			when(client.getTopLevelWorldView().getBaseY()).thenReturn(3695);
			when(client.getVarbitValue(VarbitID.MYARM)).thenReturn(240);
			when(client.getVarbitValue(VarbitID.MYARM_FAKEPATCH)).thenReturn(6);
			manager.startTripQuest(helper);
			var tuberStep = String.join(" ", activeStep(helper).getText());
			assertTrue(tuberStep.contains("hardy gout tubers"), tuberStep);
			manager.stopGuidance();

			when(client.getVarbitValue(VarbitID.MYARM_TUBERS)).thenReturn(1);
			manager.startTripQuest(helper);
			var dibberStep = String.join(" ", activeStep(helper).getText());
			assertTrue(dibberStep.contains("seed dibber"), dibberStep);
			manager.stopGuidance();

			when(client.getVarbitValue(VarbitID.MYARM_FAKEPATCH)).thenReturn(9);
			manager.startTripQuest(helper);
			var careStep = String.join(" ", activeStep(helper).getText());
			assertTrue(careStep.contains("plant cure"), careStep);
		}
		finally
		{
			manager.stopGuidance();
			QuestContainerManager.clear();
		}
	}

	private <T extends QuestHelper> T prepare(T helper, QuestHelperQuest quest)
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

	private static QuestStep activeStep(QuestHelper helper)
	{
		return helper.getCurrentStep().getActiveStep();
	}

	private static void assertMarker(List<WorldMapPoint> points, WorldPoint expected)
	{
		assertEquals(List.of(expected), points.stream().filter(QuestHelperWorldMapPoint.class::isInstance)
			.map(WorldMapPoint::getWorldPoint).collect(Collectors.toList()));
	}
}
