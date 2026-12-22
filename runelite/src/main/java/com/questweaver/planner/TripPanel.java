package com.questweaver.planner;

import static com.questweaver.planner.JusticiarTheme.*;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.TripPresentation.*;
import java.awt.*;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;

/** Trip, reward and catalogue summary components share the same client-thread snapshot. */
public final class TripPanel extends JPanel
{
	private static final int ROUTE_PAGE_SIZE = 20;
	private static final int SKILLS_SHOWN = 6;
	private final Sprites sprites = new Sprites();
	private final JPanel ribbon = column();
	private final JPanel hero = column();
	private final JLabel heroHeading = label("", GOLD, true);
	private final JPanel nextStop = column();
	private final JPanel route = column();
	private final JPanel routeRows = paddedColumn();
	private final JPanel routeNavigation = surface(new BorderLayout(GAP, 0));
	private final JLabel routePageCount = label("", MUTED, false);
	private final SpinnerNumberModel routePage = new SpinnerNumberModel(1, 1, 1, 1);
	private final JPanel pack = column();
	private final JPanel priority = column();
	private final JPanel guideBody = surface(new BorderLayout());
	private final JPanel story = column();
	private final JPanel rewards = column();
	private final JPanel rewardMessage = column();
	private final JPanel readyRewards = column();
	private final JPanel neededSkills = column();
	private final JPanel moreSkills = column();
	private final JPanel coveredSkills = column();
	private final JPanel upcomingRewards = paddedColumn();
	private final JPanel actions = column();
	private final JButton toggle = button("Continue");
	private final JButton skip = button("Skip stop");
	private final JButton reset = button("Restore skipped");
	private final JButton confirm = button("Confirm Cook's list");
	private final Disclosure guide = new Disclosure("Detailed quest guide", guideBody);
	private final JComponent packingCard = section("Pack for this trip", pack);
	private final Disclosure routeCard = new Disclosure("Trip route", route);
	private final Disclosure moreSkillsCard = new Disclosure("More skills", moreSkills);
	private final Disclosure coveredCard = new Disclosure("Covered by quest rewards", coveredSkills);
	private final Disclosure upcomingCard = new Disclosure("Rewards still to come", upcomingRewards);
	private final EnumSet<Skill> expandedSources = EnumSet.noneOf(Skill.class);
	private final TripController controller;
	private TripPresentation model;
	private TripPresentation displayed;
	private boolean settingRoutePage;
	private String rewardProfile;
	private Map<String, Integer> knownRewards;
	private boolean unseenReward;
	private Consumer<Boolean> rewardAlert = unseen -> {};

	public TripPanel(TripController controller)
	{
		super(new BorderLayout());
		this.controller = controller;
		setBackground(BASE);
		setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		hero.setOpaque(true);
		hero.setBackground(new Color(0x142E53));
		hero.setBorder(BorderFactory.createCompoundBorder(new LineBorder(SILVER, 1, true),
			BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 2, 0, 0, GOLD),
				new EmptyBorder(8, 7, 9, 8))));
		JPanel buttons = surface(new GridLayout(1, 2, GAP, 0));
		buttons.add(toggle);
		buttons.add(skip);
		addRow(actions, buttons);
		addRow(actions, reset);
		addRow(actions, confirm);
		skip.setToolTipText("Skip this stop and plan around it.");
		reset.setToolTipText("Include previously skipped stops in the trip again.");
		confirm.setToolTipText("Record the ingredients the Cook says you already delivered.");
		guide.describe("Show or hide the current quest's requirements, rewards and steps.");
		routeCard.describe("Show or hide the itinerary. Long routes are shown in pages.");
		toggle.addActionListener(e -> controller.toggle(model.getProfile()));
		skip.addActionListener(e -> controller.skip(model.getProfile()));
		reset.addActionListener(e -> controller.resetSkipped(model.getProfile()));
		confirm.addActionListener(e -> {
			String promptedProfile = model.getProfile();
			confirmCookList(value -> controller.confirmCook(promptedProfile, value));
		});

		rewards.setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		moreSkillsCard.describe("Show or hide the skills with less XP left to train.");
		coveredCard.describe("Show or hide skills that your remaining quest rewards already cover.");
		upcomingCard.describe("Show or hide where to put choose-a-skill rewards from unfinished quests.");
		addRow(rewards, rewardMessage);
		addRow(rewards, readyRewards);
		addRow(rewards, neededSkills);
		addRow(rewards, moreSkillsCard);
		addRow(rewards, coveredCard);
		addRow(rewards, upcomingCard);

		JSpinner routePageField = new JSpinner(routePage);
		JSpinner.NumberEditor pageEditor = new JSpinner.NumberEditor(routePageField, "0");
		pageEditor.getTextField().setColumns(3);
		routePageField.setEditor(pageEditor);
		routePageField.getAccessibleContext().setAccessibleName("Route page");
		routePageField.setToolTipText("Choose a route page, or type its number and press Enter.");
		routePage.addChangeListener(event -> refreshRoutePage());
		routeNavigation.setBorder(new EmptyBorder(GAP, GAP, 0, GAP));
		routeNavigation.add(routePageCount, BorderLayout.CENTER);
		routeNavigation.add(routePageField, BorderLayout.EAST);
		addRow(route, routeNavigation);
		addRow(route, routeRows);
		JButton collapseRoute = button("Collapse route");
		collapseRoute.addActionListener(event -> routeCard.setExpanded(false));
		addRow(route, collapseRoute);
		routeCard.onToggle(this::refreshRoutePage);
		guide.setVisible(false);
		add(story, BorderLayout.NORTH);
		update(TripPresentation.disconnected("Sign in to plan your trip."));
	}

	public void useGameIcons(ItemManager items, SkillIconManager skills, SpriteManager spriteManager, Runnable repaint)
	{
		sprites.use(items, skills, spriteManager, repaint);
	}

	public JPanel rewardsView()
	{
		return rewards;
	}

	public JPanel priorityView()
	{
		return priority;
	}

	/** Reports whether the player has a new reward to assign that they have not looked at yet. */
	public void onRewardAlert(Consumer<Boolean> listener)
	{
		rewardAlert = listener;
	}

	public void acknowledgeRewards()
	{
		unseenReward = false;
		rewardAlert.accept(false);
	}

	public void mountGuide(JComponent details)
	{
		guideBody.add(details);
	}

	public void showGuide(boolean present)
	{
		guide.setVisible(present);
		if (!present) guide.setExpanded(false);
	}

	public void resumeTrip()
	{
		controller.resume(model.getProfile());
	}

	public void collapseGuide()
	{
		guide.setExpanded(false);
	}

	TripPresentation model()
	{
		return model;
	}

	void update(TripPresentation next)
	{
		if (next.equals(model))
		{
			return;
		}
		model = next;
		noticeNewRewards(next);
		TripPresentation previous = displayed;
		// Keep the previous itinerary mounted while a new search runs. Emptying the view
		// temporarily would let Swing clamp the scroll position to the top.
		if (next.getPhase() == Phase.PLANNING && previous != null && !previous.getRoute().isEmpty()
			&& Objects.equals(previous.getProfile(), next.getProfile()) && previous.isActive() == next.isActive())
		{
			heroHeading.setText("UPDATING ROUTE");
			heroHeading.setToolTipText("Showing your last itinerary while the planner checks the route.");
			skip.setEnabled(false);
			return;
		}
		displayed = next;
		updateHeroHeading(next.getPhase());
		skip.setEnabled(next.getPhase() != Phase.PLANNING);
		boolean first = previous == null;
		if (!first && !Objects.equals(previous.getProfile(), next.getProfile()))
		{
			routeCard.setExpanded(false);
			routePage.setValue(1);
			moreSkillsCard.setExpanded(false);
			coveredCard.setExpanded(false);
			upcomingCard.setExpanded(false);
			expandedSources.clear();
		}
		boolean live = next.getProfile() != null;
		boolean hasStops = next.getCurrent() != null;
		boolean bankFirst = hasStops && next.getPacking() != null && next.getPacking().isBankOpen();
		if (first || previous.getPhase() != next.getPhase() || !previous.getNotice().equals(next.getNotice())
			|| !Objects.equals(previous.getCurrent(), next.getCurrent()) || previous.isSaveFailed() != next.isSaveFailed())
		{
			updateHero(next);
		}
		if (first || !Objects.equals(previous.getQuestPoints(), next.getQuestPoints()))
		{
			updateQuestPoints(next.getQuestPoints());
		}
		if (first || !previous.getRoute().equals(next.getRoute()))
		{
			updateRoute(next);
		}
		long remaining = next.getRoute().stream().filter(stop -> stop.getState() != RouteState.SKIPPED).count();
		routeCard.setTitle("Trip route · " + remaining + " left");
		if (first || !Objects.equals(previous.getPacking(), next.getPacking()))
		{
			updatePacking(next.getPacking());
		}
		if (first || !Objects.equals(previous.getRewards(), next.getRewards())
			|| next.getRewards() == null || !Objects.equals(previous.getProfile(), next.getProfile()))
		{
			updateRewards(next);
		}
		if (first || !previous.getRoute().equals(next.getRoute()) || !Objects.equals(previous.getRewards(), next.getRewards())
			|| !Objects.equals(previous.getProfile(), next.getProfile()))
		{
			updatePriority(next);
		}

		boolean oldBankFirst = !first && previous.getCurrent() != null && previous.getPacking() != null
			&& previous.getPacking().isBankOpen();
		if (first)
		{
			addRow(story, ribbon);
			gap(story);
			addRow(story, bankFirst ? packingCard : hero);
			gap(story);
			addRow(story, bankFirst ? hero : packingCard);
			gap(story);
			addRow(story, nextStop);
			gap(story);
			addRow(story, actions);
			gap(story);
			addRow(story, guide);
			gap(story);
			addRow(story, routeCard);
		}
		else if (bankFirst != oldBankFirst)
		{
			story.setComponentZOrder(bankFirst ? packingCard : hero, 2);
			story.setComponentZOrder(bankFirst ? hero : packingCard, 4);
		}
		ribbon.setVisible(live);
		routeCard.setVisible(live && !next.getRoute().isEmpty());
		boolean tutorial = hasStops && next.getCurrent().getQuest() == QuestHelperQuest.LEARNING_THE_ROPES;
		packingCard.setVisible(hasStops && !tutorial);
		actions.setVisible(hasStops || next.isCanRestore());
		toggle.setVisible(hasStops);
		skip.setVisible(hasStops && !tutorial && next.getCurrent().isCheckpoint());
		toggle.setText(next.isActive() ? "Pause" : "Continue");
		toggle.setToolTipText(next.isActive() ? "Pause trip guidance so you can play freely." : "Resume trip guidance from your current progress.");
		reset.setVisible(next.isCanRestore());
		confirm.setVisible(next.isNeedsConfirmation());
		revalidate();
		repaint();
	}

	private static void addRow(JPanel column, JComponent component)
	{
		component.setAlignmentX(Component.LEFT_ALIGNMENT);
		column.add(component);
	}

	private static JPanel paddedColumn()
	{
		JPanel column = column();
		column.setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		return column;
	}

	private static void gap(JPanel column)
	{
		column.add(Box.createVerticalStrut(GAP));
	}

	private void updateHeroHeading(Phase phase)
	{
		String heading;
		switch (phase)
		{
			case GUIDING: heading = "NOW"; break;
			case PLANNING: heading = "PLANNING TRIP"; break;
			case PAUSED: heading = "TRIP PAUSED"; break;
			case BLOCKED: heading = "GUIDANCE ON HOLD"; break;
			case COMPLETE: heading = "TRIP COMPLETE"; break;
			case SKIPPED: heading = "ITINERARY ENDED"; break;
			default: heading = "QUEST ROUTE"; break;
		}
		heroHeading.setText(heading);
		heroHeading.setToolTipText(null);
	}

	private void updateHero(TripPresentation trip)
	{
		hero.removeAll();
		Phase phase = trip.getPhase();
		addRow(hero, heroHeading);
		var current = trip.getCurrent();
		if (current != null)
		{
			var title = prose(current.title(), MUTED, new Font(Font.DIALOG, Font.BOLD, 12));
			JPanel titleRow = new JPanel(new BorderLayout(GAP, 0));
			titleRow.setOpaque(false);
			titleRow.add(new JLabel(sprites.quest()), BorderLayout.WEST);
			titleRow.add(title);
			addRow(hero, titleRow);
		}
		if (!trip.getNotice().isEmpty())
		{
			addRow(hero, prose(trip.getNotice(), AMBER, label("", TEXT, false).getFont()));
		}
		if (current != null)
		{
			addRow(hero, prose(current.getInstruction(), TEXT, new Font(Font.DIALOG, Font.BOLD, 15)));
			addRow(hero, prose("◆ " + current.getLocation(), MUTED, new Font(Font.DIALOG, Font.ITALIC, 11)));
		}
		else if (phase == Phase.SKIPPED || phase == Phase.COMPLETE && trip.getNotice().isEmpty())
		{
			addRow(hero, prose(phase == Phase.COMPLETE ? "All stops in this route are complete."
				: "Restore skipped stops to continue the route."));
		}
		if (trip.isSaveFailed())
		{
			gap(hero);
			addRow(hero, prose("Local trip preferences could not be read or saved."));
		}
	}

	private void updateQuestPoints(QuestPointProgress points)
	{
		ribbon.removeAll();
		if (points != null)
		{
			String total = points.getMaximum() > 0 ? " / " + points.getMaximum() : "";
			addRow(ribbon, label(points.getObserved() + total + " quest points", MUTED, false));
			if (points.getMaximum() > 0) addRow(ribbon, progress(points.getMaximum(), points.getObserved(), 0));
		}
	}

	private void updateRoute(TripPresentation trip)
	{
		var stops = trip.getRoute();
		nextStop.removeAll();
		stops.stream().filter(stop -> stop.getState() == RouteState.UPCOMING).findFirst().ifPresent(stop -> {
			JPanel preview = paddedColumn();
			addRow(preview, prose(stop.getTitle()));
			addRow(nextStop, section("Next", preview));
		});
		refreshRoutePage();
	}

	private void refreshRoutePage()
	{
		if (!routeCard.isExpanded() || settingRoutePage) return;

		List<RouteStop> stops = displayed.getRoute();
		int pages = Math.max(1, (stops.size() + ROUTE_PAGE_SIZE - 1) / ROUTE_PAGE_SIZE);
		int page = Math.min(routePage.getNumber().intValue(), pages);
		settingRoutePage = true;
		try
		{
			routePage.setMaximum(pages);
			routePage.setValue(page);
		}
		finally
		{
			settingRoutePage = false;
		}
		routeNavigation.setVisible(pages > 1);
		routePageCount.setText("Page " + page + " of " + pages);

		// Each row contains a wrapping text component. Keep the number Swing lays out
		// bounded even when a full Cape itinerary contains thousands of checkpoints.
		routeRows.removeAll();
		int start = (page - 1) * ROUTE_PAGE_SIZE;
		int end = Math.min(start + ROUTE_PAGE_SIZE, stops.size());
		for (int i = start; i < end; i++)
		{
			var stop = stops.get(i);
			var row = new JPanel(new BorderLayout(4, 0));
			row.setOpaque(false);
			row.add(new RouteMarker(stop.getState(), i > 0, i + 1 < stops.size()), BorderLayout.WEST);
			var content = surface(new BorderLayout(5, 0));
			content.setBackground(stop.getState() == RouteState.CURRENT ? SELECTED : SURFACE);
			content.setBorder(BorderFactory.createCompoundBorder(
				stop.getState() == RouteState.CURRENT ? new LineBorder(STEEL, 1, true) : new EmptyBorder(1, 1, 1, 1),
				new EmptyBorder(2, 2, 2, 2)));
			content.add(new JLabel(sprites.quest()), BorderLayout.WEST);
			String text = stop.getTitle() + (stop.getState() == RouteState.SKIPPED ? " (skipped)"
				: stop.getState() == RouteState.PENDING ? " (waiting for its prerequisite)" : "");
			content.add(prose(text, stop.getState() == RouteState.SKIPPED ? MUTED : TEXT, label("", TEXT, false).getFont()));
			row.getAccessibleContext().setAccessibleName(text + ", " + stop.getState().name().toLowerCase(java.util.Locale.ROOT));
			row.add(content);
			addRow(routeRows, row);
		}
		routeRows.revalidate();
		routeRows.repaint();
	}

	private void updatePacking(Packing packing)
	{
		pack.removeAll();
		if (packing == null)
		{
			return;
		}
		JPanel rows = paddedColumn();
		addRow(pack, rows);
		var supplies = packing.getPack();
		if (supplies == null)
		{
			addRow(rows, prose("Waiting for inventory data."));
			return;
		}
		if (!supplies.bankConfirmed || packing.getBank() == BankState.LOADING)
		{
			String text = packing.getBank() == BankState.UNAVAILABLE ? "Bank storage is unavailable on Ultimate Ironman."
				: packing.getBank() == BankState.LOADING ? "Bank data is loading. Sourcing is provisional."
				: "Open your bank to check stock.";
			addRow(rows, prose(text, AMBER, label("", TEXT, false).getFont()));
			gap(rows);
		}
		if (supplies.deposit > 0)
		{
			addRow(rows, prose("Free " + supplies.deposit + " inventory slots before packing.", AMBER,
				label("", TEXT, true).getFont()));
			gap(rows);
		}
		var entries = supplies.entries.stream().filter(entry -> !entry.isCoinShortfall()).sorted(Comparator.comparingInt(entry -> {
			switch (entry.getAction())
			{
				case WITHDRAW: return 0;
				case BUY: case OBTAIN: return 1;
				default: return 2;
			}
		}));
		if (supplies.entries.isEmpty() && supplies.instructions.isEmpty())
		{
			addRow(rows, prose("No more items to pack."));
		}
		entries.forEachOrdered(entry -> addRow(rows, packingRow(entry)));
		String coinAdvice = supplies.coinShortfallAdvice(packing.getBank() == BankState.UNAVAILABLE);
		if (!coinAdvice.isEmpty()) addRow(rows, prose(coinAdvice, AMBER, label("", TEXT, true).getFont()));
		supplies.instructions.forEach(instruction -> addRow(rows, prose(instruction)));
		gap(rows);
		addRow(rows, label("Inventory · " + packing.getOccupied() + "/28", TEXT, true));
		addRow(rows, progress(TripSupplies.INVENTORY_SIZE, packing.getOccupied(), 0));
		addRow(rows, prose((supplies.leaveFree == 0 ? "No extra slots reserved."
			: "Leave " + supplies.leaveFree + " slots free after withdrawals.")
			+ (packing.getEquipped() == null ? " Equipment data unavailable." : "")));
	}

	private JPanel packingRow(TripSupplies.Entry entry)
	{
		JPanel row = surface(new BorderLayout(4, 0));
		row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BASE),
			new EmptyBorder(3, 0, 3, 0)));
		JLabel icon = new JLabel(sprites.item(entry.getItemId()));
		icon.setVerticalAlignment(SwingConstants.TOP);
		row.add(icon, BorderLayout.WEST);
		JPanel text = column();
		addRow(text, prose(entry.getQuantity() + " × " + entry.getName()));
		String detail = entry.getAction() == TripSupplies.Action.OBTAIN || entry.getAction() == TripSupplies.Action.BUY
			? "" : entry.getDetail();
		if (!detail.isEmpty() && !detail.equals("Unnoted"))
		{
			addRow(text, prose(detail, MUTED, new Font(Font.DIALOG, Font.PLAIN, 11)));
		}
		row.setToolTipText(detail.isEmpty() ? null : detail);
		row.add(text);
		Color colour = entry.getAction() == TripSupplies.Action.WITHDRAW ? BLUE
			: entry.getAction() == TripSupplies.Action.READY || entry.getAction() == TripSupplies.Action.KEEP ? GREEN : AMBER;
		JLabel badge = label(entry.getAction().label, colour, true);
		badge.setFont(new Font(Font.DIALOG, Font.BOLD, 10));
		badge.setBackground(HEADER);
		badge.setOpaque(true);
		badge.setBorder(new EmptyBorder(2, 4, 2, 4));
		JPanel end = new JPanel(new BorderLayout());
		end.setOpaque(false);
		end.add(badge, BorderLayout.NORTH);
		row.add(end, BorderLayout.EAST);
		return row;
	}

	private void noticeNewRewards(TripPresentation trip)
	{
		var plan = trip.getRewards();
		if (plan != null)
		{
			var held = new HashMap<String, Integer>();
			plan.getReady().forEach(choice -> held.merge(choice.getName(), choice.count(), Integer::sum));
			// Rewards already held at sign-in are not news.
			if (!Objects.equals(rewardProfile, trip.getProfile())) unseenReward = false;
			else if (held.entrySet().stream().anyMatch(entry -> entry.getValue() > knownRewards.getOrDefault(entry.getKey(), 0)))
				unseenReward = true;
			if (held.isEmpty()) unseenReward = false;
			rewardProfile = trip.getProfile();
			knownRewards = held;
		}
		rewardAlert.accept(unseenReward && Objects.equals(rewardProfile, trip.getProfile()));
	}

	private void updateRewards(TripPresentation trip)
	{
		var plan = trip.getRewards();
		for (JPanel section : List.of(rewardMessage, readyRewards, neededSkills, moreSkills, coveredSkills, upcomingRewards))
			section.removeAll();
		moreSkillsCard.setVisible(false);
		coveredCard.setVisible(false);
		upcomingCard.setVisible(false);
		if (plan == null)
		{
			addRow(rewardMessage, prose(missingRewardsMessage(trip)));
			return;
		}

		if (!plan.getReady().isEmpty())
		{
			JPanel choices = paddedColumn();
			plan.getReady().forEach(choice -> addChoice(choices, choice, true));
			addRow(readyRewards, section("XP to assign now", choices));
			gap(readyRewards);
		}

		// Starred skills stay in view even when rewards cover them, so the player can see what the star did.
		var covered = plan.getNeeds().stream().filter(need -> need.getTrainingXp() == 0
			&& !plan.getPreferred().contains(need.getSkill())).collect(Collectors.toList());
		var shown = plan.getNeeds().stream().filter(need -> !covered.contains(need)).collect(Collectors.toList());
		addRow(neededSkills, label("Skills for the quest cape", TEXT, true));
		addRow(neededSkills, prose(plan.getNeeds().isEmpty() ? "You have every skill level your remaining quests need."
			: shown.isEmpty() ? "Your remaining quest rewards cover every skill level you need."
			: "Star a skill to send reward XP there first.", MUTED, new Font(Font.DIALOG, Font.PLAIN, 11)));
		gap(neededSkills);
		for (int i = 0; i < shown.size(); i++)
		{
			JPanel target = i < SKILLS_SHOWN ? neededSkills : moreSkills;
			addRow(target, skillCard(shown.get(i), plan.getPreferred()));
			gap(target);
		}
		showGroup(moreSkillsCard, "More skills", shown.size() - SKILLS_SHOWN);
		for (var need : covered)
		{
			addRow(coveredSkills, skillCard(need, plan.getPreferred()));
			gap(coveredSkills);
		}
		showGroup(coveredCard, "Covered by rewards", covered.size());
		plan.getUpcoming().forEach(choice -> addChoice(upcomingRewards, choice, false));
		showGroup(upcomingCard, "Rewards to come", plan.getUpcoming().size());
	}

	private static void showGroup(Disclosure group, String title, int size)
	{
		group.setVisible(size > 0);
		if (size > 0) group.setTitle(title + " · " + size);
	}

	private static String missingRewardsMessage(TripPresentation trip)
	{
		if (trip.getProfile() == null) return "Sign in to see where to use your quest XP.";
		if (trip.getCurrent() != null && trip.getCurrent().getQuest() == QuestHelperQuest.LEARNING_THE_ROPES)
			return "Reward advice starts when you reach the mainland.";
		// Buying the cape, or owning it, means every quest is done.
		if (trip.getPhase() == Phase.COMPLETE || trip.getCurrent() != null && trip.getCurrent().getQuest() == null)
			return "All quests are complete. There are no more quest cape skills to plan for.";
		return trip.getPhase() == Phase.BLOCKED && !trip.getNotice().isEmpty() ? trip.getNotice()
			: "Working out which skills your remaining quests need.";
	}

	private void addChoice(JPanel target, CapeRewards.Choice choice, boolean ready)
	{
		if (target.getComponentCount() > 0) gap(target);
		addRow(target, prose(choice.getName(), TEXT, new Font(Font.DIALOG, Font.BOLD, 12)));
		choice.getSkills().forEach((skill, count) -> {
			JPanel row = new JPanel(new BorderLayout(5, 0));
			row.setOpaque(false);
			row.add(new JLabel(sprites.skill(skill)), BorderLayout.WEST);
			row.add(prose(amount(count, choice.getXp()) + " to " + skill.getName(), ready ? GOLD : MUTED,
				label("", TEXT, false).getFont()));
			addRow(target, row);
		});
		if (choice.getUnassigned() == 0) return;
		String advice = !choice.isKeep() ? "Your choice. No quest cape skill needs it."
			: choice.getMinimumLevel() > 1 ? "Keep it until a skill you need reaches level " + choice.getMinimumLevel() + "."
			: "Keep it until you unlock a skill that needs it.";
		addRow(target, prose(amount(choice.getUnassigned(), choice.getXp()) + " · " + advice, MUTED,
			new Font(Font.DIALOG, Font.PLAIN, 11)));
	}

	private static String amount(int count, int xp)
	{
		return (count > 1 ? count + " × " : "") + String.format(Locale.ENGLISH, "%,d XP", xp);
	}

	private JPanel skillCard(CapeRewards.SkillNeed need, Set<Skill> preferred)
	{
		Skill skill = need.getSkill();
		var small = new Font(Font.DIALOG, Font.PLAIN, 11);
		JPanel body = paddedColumn();
		JPanel heading = new JPanel(new BorderLayout(5, 0));
		heading.setOpaque(false);
		heading.add(new JLabel(sprites.skill(skill)), BorderLayout.WEST);
		heading.add(label(skill.getName() + " " + need.currentLevel() + " → " + need.getLevel(), TEXT, true));
		heading.add(star(skill, preferred.contains(skill)), BorderLayout.EAST);
		addRow(body, heading);
		addRow(body, prose("For " + need.getQuest().getName(), MUTED, small));
		addRow(body, progress(need.targetXp(), need.getXp(), need.questXp() + need.getChoiceXp()));
		addRow(body, label(need.getTrainingXp() == 0 ? "No training needed"
			: String.format(Locale.ENGLISH, "%,d XP left to train", need.getTrainingXp()),
			need.getTrainingXp() == 0 ? GREEN : TEXT, true));
		if (need.getMilestone() != null)
		{
			addRow(body, prose("Needed first: level " + need.getMilestone().getLevel() + " for "
				+ need.getMilestone().getQuest().getName(), MUTED, small));
		}
		if (need.questXp() > 0 || need.getChoiceXp() > 0)
		{
			JPanel entries = paddedColumn();
			for (var source : need.getSources()) addRow(entries, xpLine(source.getQuest().getName(), source.getXp(), MUTED));
			if (need.getChoiceXp() > 0) addRow(entries, xpLine("Suggested reward choices", need.getChoiceXp(), GOLD));
			gap(body);
			Disclosure sources = new Disclosure("Reward XP", entries);
			sources.describe("Show or hide the quest rewards counted for " + skill.getName() + ".");
			sources.setExpanded(expandedSources.contains(skill));
			sources.onToggle(() -> {
				if (sources.isExpanded()) expandedSources.add(skill);
				else expandedSources.remove(skill);
			});
			addRow(body, sources);
		}
		JPanel card = surface(new BorderLayout());
		card.setBorder(new LineBorder(preferred.contains(skill) ? GOLD : STEEL, 1, true));
		card.add(body);
		return card;
	}

	private JToggleButton star(Skill skill, boolean selected)
	{
		var star = new JToggleButton(selected ? "★" : "☆", selected);
		button(star);
		star.setForeground(selected ? GOLD : MUTED);
		star.setBorder(new EmptyBorder(1, 4, 1, 4));
		String action = selected ? "Stop prioritising " + skill.getName() : "Prioritise " + skill.getName();
		star.setToolTipText(action + " for lamps and other choose-a-skill rewards.");
		star.getAccessibleContext().setAccessibleName(action);
		star.addActionListener(event -> {
			star.setText(star.isSelected() ? "★" : "☆");
			star.setForeground(star.isSelected() ? GOLD : MUTED);
			controller.starRewardSkill(model.getProfile(), skill, star.isSelected());
		});
		return star;
	}

	private static JPanel xpLine(String title, int value, Color colour)
	{
		JPanel row = new JPanel(new BorderLayout(GAP, 0));
		row.setOpaque(false);
		row.add(prose(title, colour, new Font(Font.DIALOG, Font.PLAIN, 11)));
		row.add(label(String.format("%,d", value), TEXT, false), BorderLayout.EAST);
		return row;
	}

	private void updatePriority(TripPresentation trip)
	{
		priority.removeAll();
		if (trip.getProfile() == null)
		{
			return;
		}
		JPanel body = paddedColumn();
		var routeStop = trip.getRoute().stream().filter(stop -> stop.getState() == RouteState.CURRENT).findFirst();
		routeStop.ifPresent(stop -> addRow(body, prose("Trip · " + stop.getQuest().getName())));
		var plan = trip.getRewards();
		if (plan != null)
		{
			plan.getNeeds().stream().filter(need -> need.getTrainingXp() > 0).findFirst().ifPresent(need ->
				addRow(body, prose("Skill to train · " + need.getSkill().getName() + " " + need.getLevel())));
		}
		if (body.getComponentCount() > 0)
		{
			addRow(priority, section("For your character", body));
		}
	}

	private static JComponent progress(int maximum, int confirmed, int potential)
	{
		JProgressBar bar = new JProgressBar(0, maximum)
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				int width = getWidth();
				int total = Math.min(maximum, confirmed + potential) * width / maximum;
				int earned = Math.min(maximum, confirmed) * width / maximum;
				g.setColor(BASE);
				g.fillRect(0, 0, width, getHeight());
				g.setColor(GOLD);
				g.fillRect(0, 0, total, getHeight());
				g.setColor(BLUE);
				g.fillRect(0, 0, earned, getHeight());
			}
		};
		bar.setValue(Math.min(maximum, confirmed));
		bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 7));
		bar.setPreferredSize(new Dimension(80, 7));
		bar.setBorder(new LineBorder(STEEL, 1, true));
		bar.setToolTipText(confirmed + " confirmed" + (potential > 0 ? " + " + potential + " projected" : "") + " / " + maximum);
		return bar;
	}

	private static final class RouteMarker extends JComponent
	{
		private final RouteState state;
		private final boolean before;
		private final boolean after;

		RouteMarker(RouteState state, boolean before, boolean after)
		{
			this.state = state;
			this.before = before;
			this.after = after;
			setPreferredSize(new Dimension(15, 20));
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			int center = getHeight() / 2;
			g.setColor(STEEL);
			if (before) { g.drawLine(7, 0, 7, center - 5); }
			if (after) { g.drawLine(7, center + 5, 7, getHeight()); }
			g.setColor(state == RouteState.CURRENT ? BLUE : state == RouteState.SKIPPED ? STEEL : GOLD);
			g.drawOval(3, center - 4, 8, 8);
			if (state == RouteState.CURRENT)
			{
				g.fillOval(5, center - 2, 5, 5);
			}
			if (state == RouteState.SKIPPED)
			{
				g.drawLine(3, center, 11, center);
			}
			g.dispose();
		}
	}

	private void confirmCookList(IntConsumer accept)
	{
		JCheckBox egg = new JCheckBox("Egg already delivered");
		JCheckBox milk = new JCheckBox("Milk already delivered");
		JCheckBox flour = new JCheckBox("Flour already delivered");
		Object[] fields = {"Ask the Cook which ingredients he still needs. Tick only the ones already delivered.",
			egg, milk, flour};
		if (JOptionPane.showConfirmDialog(this, fields, "Cook's Assistant", JOptionPane.OK_CANCEL_OPTION)
			== JOptionPane.OK_OPTION)
		{
			int delivered = (egg.isSelected() ? TripSupplies.EGG_DELIVERED : 0)
				| (milk.isSelected() ? TripSupplies.MILK_DELIVERED : 0)
				| (flour.isSelected() ? TripSupplies.FLOUR_DELIVERED : 0);
			accept.accept(delivered);
		}
	}
}
