package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static com.questweaver.planner.TripPresentation.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.questhelper.QuestHelperConfig;
import com.questhelper.QuestWeaverPlugin;
import com.questhelper.managers.QuestManager;
import com.questhelper.panel.PanelDetails;
import com.questhelper.panel.QuestHelperPanel;
import com.questhelper.panel.QuestSelectPanel;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.requirements.player.SkillRequirement;
import com.questhelper.rewards.ExperienceReward;
import com.questhelper.rewards.ItemReward;
import com.questhelper.rewards.QuestPointReward;
import com.questhelper.rewards.UnlockReward;
import com.questhelper.steps.DetailedQuestStep;
import java.awt.Component;
import java.awt.Container;
import java.awt.Toolkit;
import java.awt.event.AWTEventListenerProxy;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import javax.swing.*;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.util.Filepath;
import org.junit.jupiter.api.Test;

class SidebarPresentationTest
{
	@Test
	void routeDistinguishesLiveProgressFromPlayerSkips()
	{
		var live = LumbridgeTrip.chains(QuestState.IN_PROGRESS, QuestState.NOT_STARTED, QuestState.FINISHED, 0, false, false, Set.of());
		var filtered = List.of(FINISH_COOK);
		String missingKourend = "Finish Client of Kourend.";
		var gated = new TreeMap<>(Map.of(TALE_START, missingKourend, TALE_REPORT, missingKourend));
		var route = TripPresentation.route(live, filtered, Set.of(HELP_FRED), gated);
		assertEquals(3, route.size());
		assertEquals(RouteState.CURRENT, route.get(0).getState());
		assertTrue(route.stream().noneMatch(stop -> stop.getQuest() == RUNE_MYSTERIES));
		assertEquals(RouteState.SKIPPED, route.get(1).getState());
		assertEquals(new RouteStop(TALE_OF_THE_RIGHTEOUS, TALE_START.title + " · " + missingKourend, RouteState.LOCKED),
			route.get(2));
		assertEquals(RouteState.CURRENT, route.stream().filter(stop -> stop.getTitle().equals(FINISH_COOK.title))
			.findFirst().orElseThrow().getState());
		assertEquals("Lumbridge mill · floor 2", TripPresentation.location(FINISH_COOK, new WorldPoint(3166, 3305, 2)));
	}

	@Test
	void routeMarksTheStepThatEndsEachQuest()
	{
		var remaining = List.of(MEET_COOK, HELP_FRED, FINISH_COOK);
		var route = TripPresentation.route(List.of(remaining), remaining, Set.of());
		assertEquals(List.of(false, true, true), route.stream().map(RouteStop::isQuestEnd).collect(Collectors.toList()));

		// Skipping or locking a later step means the quest does not finish on this route.
		var skipped = TripPresentation.route(List.of(remaining), List.of(MEET_COOK, HELP_FRED), Set.of(FINISH_COOK));
		assertEquals(List.of(false, true, false), skipped.stream().map(RouteStop::isQuestEnd).collect(Collectors.toList()));
		var locked = TripPresentation.route(List.of(), List.of(TALE_START), Set.of(), Map.of(TALE_REPORT, "Locked."));
		assertTrue(locked.stream().noneMatch(RouteStop::isQuestEnd));
	}

	@Test
	void tutorialCurrentStepRendersWithoutPackingAndUsesObservedQuestPoints() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var fixture = new SidebarFixture();
			var lesson = new CurrentAction(LEARNING_THE_ROPES, "Finish the Magic lesson.", "Tutorial Island");
			var remaining = List.of(new RouteStop(LEARNING_THE_ROPES, "Finish the Magic lesson", RouteState.CURRENT));
			fixture.trip.update(new TripPresentation("fixture", Phase.GUIDING, "", lesson, remaining, null, null,
				true, false, false, false, List.of(), new QuestPointProgress(0, 357), Set.of()));
			fixture.layout(225, 630);
			assertTrue(activeText(fixture.sidebar).contains("Finish the Magic lesson"));
			assertTrue(activeText(fixture.sidebar).contains("0 / 357 quest points"));
			assertFalse(activeText(fixture.sidebar).contains("Pack for this trip"));

			fixture.trip.update(new TripPresentation("fixture", Phase.GUIDING, "", lesson, remaining, null, null,
				true, false, false, false, List.of(), new QuestPointProgress(1, 357), Set.of()));
			assertTrue(activeText(fixture.sidebar).contains("1 / 357 quest points"));
			fixture.capture("tutorial", 225, 400);
		});
	}

	@Test
	void packingAndForecastDistinguishQuantitiesAndXpSources()
	{
		var received = List.of(new TripSupplies.Stack(ItemID.EGG, 1, false));
		var bank = List.of(new TripSupplies.Stack(ItemID.BALL_OF_WOOL, 12, false));
		var pack = TripSupplies.pack(new TripSupplies.Snapshot(received, List.of(), Optional.of(bank), false), 20, true, 0);
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.EGG
			&& entry.getAction() == TripSupplies.Action.READY));
		assertTrue(pack.entries.stream().anyMatch(entry -> entry.getItemId() == ItemID.WOOL && entry.getQuantity() == 8
			&& entry.getAction() == TripSupplies.Action.OBTAIN));
		assertEquals("Withdraw 12 × ball of wool (unnoted)", pack.withdrawals.get(0));
		assertEquals(3, slayerNeed().getSources().size());
		assertEquals(58_000, slayerNeed().questXp());
		assertEquals(2_380, slayerNeed().getTrainingXp());
	}

	@Test
	void fixtureViewsUseOneScrollerAndKeepTheSelectedViewOnTripUpdates() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var fixture = new SidebarFixture();
			var active = snapshot(Phase.GUIDING, false, false);
			fixture.trip.update(active);
			mountExampleGuide(fixture);
			fixture.layout(225, 700);
			fixture.assertLayout();
			fixture.capture("trip", 225, 650);
			fixture.trip.update(snapshot(Phase.GUIDING, true, false));
			fixture.capture("bank", 225, 720);
			fixture.trip.update(active);
			fixture.layout(225, 700);
			var skip = findButton(fixture.sidebar, "Skip step");
			var scroll = descendants(fixture.sidebar, JScrollPane.class).get(0);
			scroll.getVerticalScrollBar().setValue(32);
			int position = scroll.getVerticalScrollBar().getValue();
			fixture.trip.update(active);
			assertSame(skip, findButton(fixture.sidebar, "Skip step"));
			assertEquals(position, scroll.getVerticalScrollBar().getValue());
			fixture.trip.update(new TripPresentation("fixture", Phase.PLANNING, "Calculating", null,
				List.of(), null, null, true, false, false, false));
			fixture.layout(225, 700);
			assertTrue(activeText(fixture.sidebar).contains("Pack for this trip"));
			assertSame(skip, findButton(fixture.sidebar, "Skip step"));
			assertFalse(skip.isEnabled());
			assertEquals(position, scroll.getVerticalScrollBar().getValue());
			fixture.trip.update(active);
			assertTrue(skip.isEnabled());

			findButton(fixture.sidebar, "Quests").doClick(0);
			fixture.capture("quests", 225, 650);
			assertTrue(activeText(fixture.sidebar).contains("In progress"));
			assertFalse(activeText(fixture.sidebar).contains("For your character"));
			var search = descendants(fixture.sidebar, net.runelite.client.ui.components.IconTextField.class).get(0);
			var filters = descendants(fixture.sidebar, JToggleButton.class).stream()
				.filter(button -> "Quest filters and ordering".equals(button.getAccessibleContext().getAccessibleName()))
				.findFirst().orElseThrow();
			assertSame(search.getParent(), filters.getParent());
			assertFalse(activeText(fixture.sidebar).contains("Ordering"));
			var completed = findButton(fixture.sidebar, "Show completed quests");
			assertFalse(isShowingInFixture(completed));
			assertFalse(completed.isSelected());
			filters.doClick(0);
			assertTrue(activeText(fixture.sidebar).contains("Ordering"));
			assertTrue(isShowingInFixture(completed));
			fixture.layout(190, 650);
			fixture.assertLayout();
			fixture.capture("quest-filters", 225, 650);
			filters.doClick(0);
			search.setText("darkness");
			fixture.layout(190, 600);
			assertTrue(activeText(fixture.sidebar).contains(THE_HEART_OF_DARKNESS.getName()));
			assertFalse(activeText(fixture.sidebar).contains("Fred · Sheep Shearer"));
			findButton(fixture.sidebar, "Rewards").doClick(0);
			fixture.trip.update(snapshot(Phase.PAUSED, true, true));
			fixture.layout(190, 655);
			assertTrue(activeText(fixture.sidebar).contains("2,380 XP left to train"));
			assertFalse(activeText(fixture.sidebar).contains("TRIP PAUSED"));
			fixture.assertLayout();
			fixture.capture("rewards", 225, 390);

			findButton(fixture.sidebar, "Trip").doClick(0);
			fixture.sidebar.removeQuest();
			fixture.layout(190, 730);
			fixture.assertLayout();
			var text = activeText(fixture.sidebar);
			assertTrue(text.indexOf("Pack for this trip") < text.indexOf("TRIP PAUSED"));
			assertTrue(text.contains("Free ") && text.contains("Bank data is loading"));
			fixture.capture("paused-bank", 190, 835);

			var largeRoute = new ArrayList<RouteStop>();
			for (int i = 1; i <= 1_200; i++)
			{
				largeRoute.add(new RouteStop(THE_HEART_OF_DARKNESS, "Checkpoint " + i,
					i == 1 ? RouteState.CURRENT : RouteState.UPCOMING, i == 12 || i == 1_200));
			}
			fixture.trip.update(new TripPresentation("fixture", Phase.GUIDING, "",
				new CurrentAction(THE_PATH_OF_GLOUPHRIE, "Return to the highlighted target.", "Tree Gnome Stronghold"),
				largeRoute, new Packing(null, BankState.REMEMBERED, false, 0, null), rewardPlan(false, Set.of()), true, false, false, false));
			fixture.layout(190, 640);
			fixture.assertLayout();
			assertTrue(scroll.getVerticalScrollBar().getMaximum() < 1_000);
			findButton(fixture.sidebar, "Woven quest steps  ›").doClick(0);
			fixture.layout(190, 640);
			fixture.assertLayout();
			assertFalse(activeText(fixture.sidebar).contains("1,200 steps left."));
			fixture.capture("route", 225, 1100);
			var about = pageButton(fixture, "About the woven quest steps");
			about.doClick(0);
			fixture.layout(190, 640);
			fixture.assertLayout();
			assertTrue(activeText(fixture.sidebar).contains("1,200 steps left."));
			assertTrue(activeText(fixture.sidebar).contains("open scroll"));
			fixture.capture("route-about", 225, 1100);
			about.doClick(0);
			assertFalse(activeText(fixture.sidebar).contains("1,200 steps left."));
			assertTrue(activeText(fixture.sidebar).contains("Page 1 / 48"));
			assertTrue(routeText(fixture).contains("Checkpoint 25"));
			assertFalse(routeText(fixture).contains("Checkpoint 26"));
			assertTrue(activeText(fixture.sidebar).contains("Waiting for inventory data."));
			assertFalse(pageButton(fixture, "Previous steps").isEnabled());
			pageButton(fixture, "Next steps").doClick(0);
			assertTrue(routeText(fixture).contains("Checkpoint 26\n"));
			pageButton(fixture, "Last steps").doClick(0);
			fixture.layout(190, 640);
			assertTrue(routeText(fixture).endsWith("Checkpoint 1200 (last step of this quest)"));
			assertFalse(pageButton(fixture, "Next steps").isEnabled());
			findButton(fixture.sidebar, "Hide steps").doClick(0);
			fixture.layout(190, 640);
			assertTrue(scroll.getVerticalScrollBar().getMaximum() < 1_000);
			findButton(fixture.sidebar, "Woven quest steps  ›").doClick(0);
			assertTrue(routeText(fixture).endsWith("Checkpoint 1200 (last step of this quest)"));

			fixture.trip.update(new TripPresentation("fixture", Phase.COMPLETE, "", null,
				TripPresentation.route(List.of(), List.of(), Set.of()), null, null, true, false, false, false));
			fixture.layout(190, 420);
			fixture.assertLayout();
			assertTrue(activeText(fixture.sidebar).contains("TRIP COMPLETE"));
			assertFalse(isShowingInFixture(skip));
			fixture.capture("complete", 190, 420);
		});
	}

	@Test
	void questRowShowsRequirementsWithoutStartingTheGuide() throws Exception
	{
		var fixture = new SidebarFixture[1];
		SwingUtilities.invokeAndWait(() -> {
			fixture[0] = new SidebarFixture();
			when(fixture[0].plugin.getClientThread()).thenReturn(fixture[0].clientThread);
			when(fixture[0].plugin.getClient().getGameState()).thenReturn(GameState.LOGGED_IN);
			when(fixture[0].plugin.getClient().getRealSkillLevel(Skill.MINING)).thenReturn(60);
			doAnswer(call -> {
				((Runnable) call.getArgument(0)).run();
				return null;
			}).when(fixture[0].clientThread).invokeLater(any(Runnable.class));
			findButton(fixture[0].sidebar, "Quests").doClick(0);
			var row = fixture[0].row(THE_HEART_OF_DARKNESS);
			when(row.getQuestHelper().getGeneralRequirements()).thenReturn(List.of(
				new SkillRequirement(Skill.MINING, 55), new SkillRequirement(Skill.SLAYER, 48)));
			when(row.getQuestHelper().getCombatRequirements()).thenReturn(List.of("Amoxliatl"));
			findButton(row, "Requirements  ›").doClick(0);
		});
		SwingUtilities.invokeAndWait(() -> {
			var row = fixture[0].row(THE_HEART_OF_DARKNESS);
			fixture[0].layout(190, 650);
			fixture[0].assertLayout();
			var text = activeText(row);
			assertTrue(text.contains("Skills and quests") && text.contains("55 Mining") && text.contains("48 Slayer"));
			assertTrue(text.contains("Enemies to defeat") && text.contains("Amoxliatl"));
			assertFalse(text.contains("Items"));
			var colours = descendants(row, JTextArea.class).stream()
				.collect(java.util.stream.Collectors.toMap(JTextArea::getText, JTextArea::getForeground));
			assertNotEquals(colours.get("55 Mining"), colours.get("48 Slayer"));
			verify(fixture[0].manager, never()).startUpQuest(any(), anyBoolean());
			fixture[0].capture("quest-requirements", 225, 650);
		});
	}

	@Test
	void wovenStepsHelpNamesTheQuestThatStopsThePlayer() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var fixture = new SidebarFixture();
			var remaining = List.of(MEET_COOK, HELP_FRED, FINISH_COOK);
			var route = TripPresentation.route(List.of(remaining), remaining, Set.of());
			var trained = journeyPlan(new CapeRewards.Journey(List.of(COOKS_ASSISTANT, SHEEP_SHEARER), 142,
				new CapeRewards.Blocker(SONG_OF_THE_ELVES, List.of(new CapeRewards.Missing(Skill.AGILITY, 70, 101_333),
					new CapeRewards.Missing(Skill.HERBLORE, 70, 43_250)), null, null)));
			fixture.trip.update(journeySnapshot(route, trained));
			var about = pageButton(fixture, "About the woven quest steps");
			assertFalse(activeText(fixture.sidebar).contains("Where this gets you"));
			about.doClick(0);
			fixture.layout(190, 640);
			fixture.assertLayout();
			var text = activeText(fixture.sidebar);
			assertTrue(text.contains("from 18 to 142 quest points"));
			assertTrue(text.contains(SONG_OF_THE_ELVES.getName()));
			assertTrue(text.contains("Agility to level 70 (101,333 XP)") && text.contains("Herblore to level 70 (43,250 XP)"));
			assertFalse(text.contains("skipped"));
			findButton(fixture.sidebar, "Woven quest steps  ›").doClick(0);
			fixture.capture("route-journey", 225, 1000);

			// The open explanation follows new rewards, even when the steps stay the same.
			fixture.trip.update(journeySnapshot(route, journeyPlan(new CapeRewards.Journey(List.of(), 18,
				new CapeRewards.Blocker(DREAM_MENTOR, List.of(new CapeRewards.Missing(Skill.STRENGTH, 72, 9_000)), 85, null)))));
			text = activeText(fixture.sidebar);
			assertTrue(text.contains("You have 18 quest points.") && text.contains("combat level 85"));
			assertFalse(text.contains(SONG_OF_THE_ELVES.getName()));

			fixture.trip.update(journeySnapshot(route, journeyPlan(new CapeRewards.Journey(List.of(COOKS_ASSISTANT), 100,
				new CapeRewards.Blocker(LEGENDS_QUEST, List.of(), null, 107)))));
			assertTrue(activeText(fixture.sidebar).contains("It needs 107 quest points."));

			var skipped = TripPresentation.route(List.of(remaining), List.of(MEET_COOK, HELP_FRED), Set.of(FINISH_COOK));
			fixture.trip.update(journeySnapshot(skipped, journeyPlan(new CapeRewards.Journey(List.of(COOKS_ASSISTANT), 357, null))));
			text = activeText(fixture.sidebar);
			assertTrue(text.contains("every quest you need for the Quest point cape") && text.contains("steps you skipped"));
			assertFalse(text.contains("What stops you next"));

			fixture.trip.update(journeySnapshot(route, null));
			assertFalse(activeText(fixture.sidebar).contains("Where this gets you"));
		});
	}

	private static CapeRewards.Plan journeyPlan(CapeRewards.Journey journey)
	{
		return new CapeRewards.Plan(List.of(), List.of(), List.of(), Set.of(), List.of(), journey);
	}

	private static TripPresentation journeySnapshot(List<RouteStop> route, CapeRewards.Plan plan)
	{
		return new TripPresentation("fixture", Phase.GUIDING, "",
			new CurrentAction(COOKS_ASSISTANT, "Talk to the Cook.", "Lumbridge Castle kitchen"), route, null, plan,
			true, false, false, false, List.of(), new QuestPointProgress(18, 357), Set.of());
	}

	@Test
	void finishedQuestsHaveNoPlayButton() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var fixture = new SidebarFixture();
			assertTrue(playButton(fixture.row(COOKS_ASSISTANT)).isPresent());
			assertTrue(playButton(fixture.row(SHEEP_SHEARER)).isPresent());
			assertTrue(playButton(fixture.row(PERILOUS_MOON)).isEmpty());
			findButton(fixture.sidebar, "Quests").doClick(0);
			fixture.layout(190, 650);
			fixture.assertLayout();
			fixture.capture("quests-completed", 225, 650);
		});
	}

	private static Optional<AbstractButton> playButton(QuestSelectPanel row)
	{
		return descendants(row, AbstractButton.class).stream()
			.filter(button -> String.valueOf(button.getAccessibleContext().getAccessibleName()).startsWith("Guide me through")).findFirst();
	}

	@Test
	void routeListPaintsAnyLengthWithoutAddingComponents() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var stops = new ArrayList<RouteStop>();
			for (int i = 0; i < 5_000; i++)
			{
				stops.add(new RouteStop(i % 20 < 10 ? SHEEP_SHEARER : COOKS_ASSISTANT, "Take the supplies to checkpoint " + i, RouteState.UPCOMING));
			}
			var list = new RouteList(new ImageIcon(new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB)));
			list.setStops(stops);
			list.setSize(190, list.getPreferredSize().height);
			assertEquals(0, list.getComponentCount());
			assertTrue(list.getPreferredSize().height > 5_000 * 15);
			int wide = list.getPreferredSize().height;
			list.setSize(90, wide);
			assertTrue(list.getPreferredSize().height > wide);
			var intro = TripPanel.routeIntro(stops);
			assertTrue(intro.contains("5,000 steps left across 2 quests"));
		});
	}

	@Test
	void labelsDoNotScrollTheSidebar() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var requests = new java.util.concurrent.atomic.AtomicInteger();
			var parent = new JPanel()
			{
				@Override public void scrollRectToVisible(java.awt.Rectangle area) { requests.incrementAndGet(); }
			};
			var label = JusticiarTheme.prose("A step");
			parent.add(label);
			label.setSize(100, 20);
			label.setText("Another step");
			label.setCaretPosition(3);
			assertEquals(0, requests.get());
		});
	}

	@Test
	void rewardsShowOneRowEach() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var plugin = mock(QuestWeaverPlugin.class);
			plugin.skillIconManager = new SkillIconManager();
			var panel = new com.questhelper.panel.QuestRewardsPanel(plugin);
			panel.setRewards(List.of(new QuestPointReward(1), new ExperienceReward(Skill.COOKING, 300),
				new ItemReward("Coins", ItemID.COINS, 5_000), new UnlockReward("Permission to use The Cook's range.")));
			assertEquals(List.of("1 Quest Point", "300 Cooking Experience", "5,000 × Coins", "Permission to use The Cook's range."),
				descendants(panel, JTextArea.class).stream().map(JTextArea::getText).collect(java.util.stream.Collectors.toList()));
			assertEquals(4, panel.getComponentCount());
			panel.setRewards(null);
			assertTrue(activeText(panel).startsWith("None"));
		});
	}

	@Test
	void rewardsTabShowsWhereToUseXpAndPulsesUntilThePlayerLooks() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var fixture = new SidebarFixture();
			var tab = findButton(fixture.sidebar, "Rewards");
			var calm = tab.getBackground();
			fixture.trip.update(rewardSnapshot(Phase.PLANNING, null, Set.of()));
			tab.doClick(0);
			assertTrue(activeText(fixture.sidebar).contains("Working out which skills"));
			assertFalse(activeText(fixture.sidebar).contains("complete"));
			// The route can be ready before the inventory loads.
			fixture.trip.update(new TripPresentation("fixture", Phase.GUIDING, "",
				new CurrentAction(SHEEP_SHEARER, "Talk to Fred.", "Lumbridge farm"), List.of(), null, null, true, false, false, false));
			assertTrue(activeText(fixture.sidebar).contains("Working out which skills"));
			findButton(fixture.sidebar, "Trip").doClick(0);

			// A lamp that was already in the inventory at sign-in is not new.
			fixture.trip.update(rewardSnapshot(Phase.GUIDING, rewardPlan(true, Set.of()), Set.of()));
			assertFalse(pulsing());
			fixture.trip.update(rewardSnapshot(Phase.GUIDING, rewardPlan(false, Set.of()), Set.of()));
			fixture.trip.update(rewardSnapshot(Phase.GUIDING, rewardPlan(true, Set.of()), Set.of()));
			assertTrue(pulsing());
			assertFalse(activeText(fixture.sidebar).contains("Dreamy lamp"));
			assertFalse(activeText(fixture.sidebar).contains("XP forecast"));
			fixture.trip.update(TripPresentation.disconnected("Sign in to plan your trip."));
			assertFalse(pulsing());
			fixture.trip.update(rewardSnapshot(Phase.GUIDING, rewardPlan(true, Set.of()), Set.of()));
			assertTrue(pulsing());
			tab.doClick(0);
			assertFalse(pulsing());
			fixture.layout(225, 700);
			fixture.assertLayout();
			var text = activeText(fixture.sidebar);
			assertTrue(text.contains("XP to assign now") && text.contains("Dreamy lamp"));
			assertTrue(text.contains("15,000 XP to "));
			fixture.capture("rewards-lamp", 225, 900);

			// While the tab is open, a click or scroll inside it is enough.
			for (int event : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_WHEEL})
			{
				fixture.trip.update(rewardSnapshot(Phase.GUIDING, rewardPlan(false, Set.of()), Set.of()));
				fixture.trip.update(rewardSnapshot(Phase.GUIDING, rewardPlan(true, Set.of()), Set.of()));
				assertTrue(pulsing());
				var target = fixture.trip.rewardsView();
				target.dispatchEvent(event == MouseEvent.MOUSE_WHEEL
					? new MouseWheelEvent(target, event, 0, 0, 5, 5, 0, false, 0, 3, 1)
					: new MouseEvent(target, event, 0, 0, 5, 5, 1, false));
				assertFalse(pulsing());
			}
			assertNotEquals(calm, tab.getBackground());
			findButton(fixture.sidebar, "Trip").doClick(0);
			assertEquals(calm, tab.getBackground());
		});
	}

	@Test
	void freshCharacterRewardsStayShortAndReadable() throws Exception
	{
		SwingUtilities.invokeAndWait(() -> {
			var fixture = new SidebarFixture();
			var xp = new EnumMap<Skill, Integer>(Skill.class);
			xp.put(Skill.HITPOINTS, Experience.getXpForLevel(10));
			var plan = CapeRewards.plan(xp, CapeRewards.quests(), 1, Map.of(),
				EnumSet.allOf(Skill.class), Set.of(Skill.AGILITY));
			fixture.trip.update(rewardSnapshot(Phase.GUIDING, plan, Set.of(Skill.AGILITY)));
			findButton(fixture.sidebar, "Rewards").doClick(0);
			for (int width : new int[]{190, 225})
			{
				fixture.layout(width, 700);
				fixture.assertLayout();
			}
			assertEquals(1, descendants(fixture.sidebar, JToggleButton.class).stream()
				.filter(button -> "★".equals(button.getText())).count());
			fixture.capture("rewards-new", 225, 900);
			descendants(fixture.sidebar, JToggleButton.class).stream().filter(button -> button.getText() != null
				&& (button.getText().startsWith("Rewards to come") || button.getText().startsWith("Reward XP"))
				&& isShowingInFixture(button)).collect(Collectors.toList()).forEach(button -> button.doClick(0));
			fixture.layout(190, 700);
			fixture.assertLayout();
			fixture.capture("rewards-new-open", 225, 3600);
		});
	}

	private static boolean pulsing()
	{
		// The panel listens for player input only while its Rewards tab is pulsing.
		return Arrays.stream(Toolkit.getDefaultToolkit().getAWTEventListeners())
			.map(listener -> listener instanceof AWTEventListenerProxy ? ((AWTEventListenerProxy) listener).getListener() : listener)
			.anyMatch(listener -> listener.getClass().getName().startsWith(QuestHelperPanel.class.getName()));
	}

	private static TripPresentation rewardSnapshot(Phase phase, CapeRewards.Plan plan, Set<Skill> preferred)
	{
		return new TripPresentation("fixture", phase, "", null, List.of(), null, plan, true, false, false, false,
			List.of(), new QuestPointProgress(18, 357), preferred);
	}

	/** A character with a Dream Mentor lamp, six unfinished quests and Slayer as the last gap. */
	private static CapeRewards.Plan rewardPlan(boolean lamp, Set<Skill> preferred)
	{
		var xp = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values()) xp.put(skill, Experience.getXpForLevel(60));
		xp.put(Skill.SLAYER, Experience.getXpForLevel(52));
		var held = lamp ? Map.of(QuestLampPlan.Reward.DREAM, 1) : Map.<QuestLampPlan.Reward, Integer>of();
		return CapeRewards.plan(xp, EnumSet.of(PERILOUS_MOON, SHADOWS_OF_CUSTODIA, THE_HEART_OF_DARKNESS,
			THE_PATH_OF_GLOUPHRIE, LEGENDS_QUEST, SWAN_SONG), 300, held, EnumSet.allOf(Skill.class), preferred);
	}

	private static CapeRewards.SkillNeed slayerNeed()
	{
		return rewardPlan(false, Set.of()).getNeeds().stream().filter(need -> need.getSkill() == Skill.SLAYER)
			.findFirst().orElseThrow();
	}

	private static TripPresentation snapshot(Phase phase, boolean bankOpen, boolean overfull)
	{
		var bank = List.of(new TripSupplies.Stack(ItemID.BALL_OF_WOOL, 20, false),
			new TripSupplies.Stack(ItemID.BUCKET_MILK, 1, false), new TripSupplies.Stack(ItemID.POT_FLOUR, 1, false));
		List<TripSupplies.Stack> inventory = new ArrayList<>();
		if (overfull)
		{
			inventory.addAll(Collections.nCopies(24, new TripSupplies.Stack(ItemID.LOGS, 1, false)));
		}
		else
		{
			inventory.add(new TripSupplies.Stack(ItemID.EGG, 1, false));
			if (!bankOpen)
			{
				inventory.addAll(Collections.nCopies(20, new TripSupplies.Stack(ItemID.BALL_OF_WOOL, 1, false)));
				inventory.add(new TripSupplies.Stack(ItemID.BUCKET_MILK, 1, false));
				inventory.add(new TripSupplies.Stack(ItemID.POT_FLOUR, 1, false));
			}
		}
		var pack = TripSupplies.pack(new TripSupplies.Snapshot(inventory, List.of(),
			overfull ? Optional.empty() : Optional.of(bank), false, true, bankOpen && !overfull), 20, true, 0);
		var remaining = List.of(HELP_FRED, FINISH_COOK);
		return new TripPresentation("fixture", phase, "",
			new CurrentAction(SHEEP_SHEARER, "Talk to Fred the Farmer to start Sheep Shearer.", "Lumbridge farm"),
			TripPresentation.route(List.of(remaining), remaining, Set.of()),
			new Packing(pack, overfull ? BankState.LOADING : bankOpen ? BankState.LIVE : BankState.REMEMBERED,
				bankOpen, inventory.size(), 0),
			rewardPlan(false, Set.of()), phase == Phase.GUIDING, false, false, false, List.of(), new QuestPointProgress(18, 357), Set.of());
	}

	private static void mountExampleGuide(SidebarFixture fixture)
	{
		QuestHelper helper = guide(SHEEP_SHEARER);
		var step = new DetailedQuestStep(helper, "Talk to Fred the Farmer at his house north of Lumbridge Castle.");
		var next = new DetailedQuestStep(helper, "Shear the sheep.");
		next.setOverlayText("Bring shears to the field.");
		var last = new DetailedQuestStep(helper, "Return to Fred with the wool.");
		when(helper.getCurrentStep()).thenReturn(step);
		when(helper.getConfigs()).thenReturn(null);
		when(helper.getPanels()).thenReturn(List.of(new PanelDetails("Starting out", List.of(step, next, last))));
		fixture.sidebar.addQuest(helper, true);
		assertFalse(activeText(fixture.sidebar).contains("Starting out"));
		findButton(fixture.sidebar, "Detailed quest guide  ›").doClick(0);
		assertTrue(activeText(fixture.sidebar).contains("Starting out"));
		var close = descendants(fixture.sidebar, AbstractButton.class).stream()
			.filter(button -> "Close guide view".equals(button.getAccessibleContext().getAccessibleName()))
			.findFirst().orElseThrow();
		close.doClick(0);
		assertFalse(activeText(fixture.sidebar).contains("Starting out"));
		findButton(fixture.sidebar, "Detailed quest guide  ›").doClick(0);
		assertTrue(activeText(fixture.sidebar).contains("Starting out"));
		fixture.sidebar.focusManualGuide();
		Client client = mock(Client.class);
		fixture.sidebar.updateHighlight(client, step);
		fixture.sidebar.updateHighlight(client, next);
		assertTrue(activeText(fixture.sidebar).contains("Starting out"));
		assertTrue(activeText(fixture.sidebar).contains("✓ Done"));
		assertTrue(activeText(fixture.sidebar).contains("NOW"));
		assertTrue(activeText(fixture.sidebar).contains("NEXT"));
		assertFalse(activeText(fixture.sidebar).contains("Bring shears to the field."));
		findButton(fixture.sidebar, "Step tips  ›").doClick(0);
		assertTrue(activeText(fixture.sidebar).contains("Bring shears to the field."));
		assertFalse(activeText(fixture.sidebar).contains("Pack for this trip"));
		assertFalse(activeText(fixture.sidebar).contains("Item requirements:"));
		findButton(fixture.sidebar, "Requirements  ›").doClick(0);
		assertTrue(activeText(fixture.sidebar).contains("Item requirements:"));
		findButton(fixture.sidebar, "Requirements  ▾").doClick(0);
		fixture.layout(225, 670);
		fixture.assertLayout();
		fixture.capture("guide", 225, 580);
		fixture.sidebar.removeQuest();
		findButton(fixture.sidebar, "Trip").doClick(0);
	}

	private static QuestHelper guide(QuestHelperQuest quest)
	{
		QuestHelper helper = mock(QuestHelper.class);
		when(helper.getQuest()).thenReturn(quest);
		return helper;
	}

	private static final class SidebarFixture
	{
		final QuestHelperPanel sidebar;
		final TripPanel trip;
		final QuestWeaverPlugin plugin = mock(QuestWeaverPlugin.class);
		final ClientThread clientThread = mock(ClientThread.class);
		final QuestManager manager = mock(QuestManager.class);

		SidebarFixture()
		{
			Client client = mock(Client.class);
			ConfigManager config = mock(ConfigManager.class);
			plugin.skillIconManager = new SkillIconManager();
			plugin.spriteManager = mock(SpriteManager.class);
			when(plugin.getClient()).thenReturn(client);
			when(plugin.getConfig()).thenReturn(mock(QuestHelperConfig.class, CALLS_REAL_METHODS));
			when(plugin.getConfigManager()).thenReturn(config);
			when(client.getWorldType()).thenReturn(EnumSet.noneOf(WorldType.class));
			sidebar = new QuestHelperPanel(plugin, manager, config);
			trip = new TripController(client, clientThread, config, manager, mock(Filepath.class)).panel();
			trip.useGameIcons(null, plugin.skillIconManager, null, sidebar::repaint);
			sidebar.setTripPanel(trip);
			sidebar.refresh(List.of(guide(COOKS_ASSISTANT), guide(SHEEP_SHEARER), guide(THE_HEART_OF_DARKNESS),
				guide(THE_PATH_OF_GLOUPHRIE), guide(PERILOUS_MOON)), false,
				Map.of(COOKS_ASSISTANT, QuestState.IN_PROGRESS, SHEEP_SHEARER, QuestState.NOT_STARTED,
					THE_HEART_OF_DARKNESS, QuestState.NOT_STARTED, THE_PATH_OF_GLOUPHRIE, QuestState.NOT_STARTED,
					PERILOUS_MOON, QuestState.FINISHED));
		}

		QuestSelectPanel row(QuestHelperQuest quest)
		{
			return descendants(sidebar, QuestSelectPanel.class).stream()
				.filter(row -> row.getQuestHelper() != null && row.getQuestHelper().getQuest() == quest)
				.findFirst().orElseThrow();
		}

		void layout(int width, int height)
		{
			sidebar.setSize(width, height);
			// A headless component has no validate root driven by the event loop.
			for (int pass = 0; pass < 8; pass++)
			{
				layoutTree(sidebar);
			}
		}

		void assertLayout()
		{
			var scroll = descendants(sidebar, JScrollPane.class);
			assertEquals(1, scroll.size());
			assertFalse(scroll.get(0).getHorizontalScrollBar().isVisible());
			var title = descendants(sidebar, JLabel.class).stream()
				.filter(label -> "QuestWeaver".equals(label.getText())).findFirst().orElseThrow();
			int titleWidth = title.getFontMetrics(title.getFont()).stringWidth(title.getText())
				+ title.getIcon().getIconWidth() + title.getIconTextGap();
			assertTrue(title.getWidth() >= titleWidth, "Clipped QuestWeaver heading");
			for (AbstractButton button : descendants(sidebar, AbstractButton.class))
			{
				if (isShowingInFixture(button) && button.getText() != null && !button.getText().isBlank())
				{
					assertTrue(button.getWidth() >= button.getPreferredSize().width,
						() -> "Clipped button: " + button.getText() + " at " + button.getWidth());
				}
			}
			for (JTextArea text : descendants(sidebar, JTextArea.class))
			{
				if (isShowingInFixture(text) && text.getClass().getEnclosingClass() == JusticiarTheme.class)
				{
					assertTrue(text.getHeight() >= text.getPreferredSize().height,
						() -> "Clipped text: " + text.getText());
				}
			}
		}

		void capture(String name, int width, int height)
		{
			String target = System.getenv("QUESTWEAVER_SCREENSHOTS");
			if (target == null)
			{
				return;
			}
			layout(width, height);
			var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
			var graphics = image.createGraphics();
			sidebar.printAll(graphics);
			graphics.dispose();
			assertDoesNotThrow(() -> ImageIO.write(image, "PNG", Path.of(target, "justiciar-" + name + ".png").toFile()));
		}
	}

	private static void layoutTree(Container root)
	{
		root.invalidate();
		root.doLayout();
		for (Component child : root.getComponents())
		{
			if (child.isVisible() && child instanceof Container)
			{
				layoutTree((Container) child);
			}
		}
	}

	private static AbstractButton pageButton(SidebarFixture fixture, String name)
	{
		return descendants(fixture.sidebar, AbstractButton.class).stream()
			.filter(button -> name.equals(button.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
	}

	private static String routeText(SidebarFixture fixture)
	{
		return descendants(fixture.sidebar, RouteList.class).get(0).getAccessibleContext().getAccessibleName();
	}

	private static AbstractButton findButton(Component root, String text)
	{
		return descendants(root, AbstractButton.class).stream().filter(button -> text.equals(button.getText()))
			.findFirst().orElseThrow(() -> new AssertionError("Missing button: " + text));
	}

	private static String activeText(Component root)
	{
		var text = new StringBuilder();
		descendants(root, JTextArea.class).stream().filter(SidebarPresentationTest::isShowingInFixture)
			.forEach(label -> text.append(label.getText()).append('\n'));
		descendants(root, JLabel.class).stream().filter(SidebarPresentationTest::isShowingInFixture)
			.forEach(label -> text.append(label.getText()).append('\n'));
		descendants(root, JTextPane.class).stream().filter(SidebarPresentationTest::isShowingInFixture)
			.forEach(label -> text.append(label.getText()).append('\n'));
		return text.toString();
	}

	private static boolean isShowingInFixture(Component component)
	{
		for (Component node = component; node != null; node = node.getParent())
		{
			if (!node.isVisible())
			{
				return false;
			}
		}
		return component != null;
	}

	private static <T extends Component> List<T> descendants(Component root, Class<T> type)
	{
		var matches = new ArrayList<T>();
		if (type.isInstance(root))
		{
			matches.add(type.cast(root));
		}
		if (root instanceof Container)
		{
			for (Component child : ((Container) root).getComponents())
			{
				matches.addAll(descendants(child, type));
			}
		}
		return matches;
	}
}
