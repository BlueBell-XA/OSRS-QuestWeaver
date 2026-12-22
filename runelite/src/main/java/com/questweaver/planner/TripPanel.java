package com.questweaver.planner;

import static com.questweaver.planner.JusticiarTheme.*;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.TripPresentation.*;
import java.awt.*;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;

/** Trip, reward and catalogue summary components share the same client-thread snapshot. */
public final class TripPanel extends JPanel
{
	private static final int ROUTE_PAGE_SIZE = 25;
	private final Sprites sprites = new Sprites();
	private final JPanel ribbon = column();
	private final JPanel now = column();
	private final JPanel hero = column();
	private final JLabel heroHeading = label("", GOLD, true);
	private final JPanel nextStop = column();
	private final JPanel route = column();
	private final JTextArea routeIntro = prose("", MUTED, new Font(Font.DIALOG, Font.PLAIN, 11));
	private final RouteList routeList = new RouteList(sprites.quest());
	private final Pager topPager = new Pager();
	private final Pager bottomPager = new Pager();
	private final JPanel pack = column();
	private final JPanel forecast = column();
	private final JPanel priority = column();
	private final JPanel guideBody = surface(new BorderLayout());
	private final JPanel summary = column();
	private final JPanel story = column();
	private final JPanel rewards = column();
	private final JPanel lampChoices = paddedColumn();
	private final JPanel otherSkillRequirements = column();
	private final JPanel prerequisites = paddedColumn();
	private final JPanel actions = column();
	private final JButton toggle = button("Continue");
	private final JButton skip = button("Skip step");
	private final JButton reset = button("Restore skipped");
	private final JButton confirm = button("Confirm Cook's list");
	private final JCheckBox lamp = new JCheckBox("X Marks lamp → Slayer");
	private final JCheckBox kourendLamps = new JCheckBox("Kourend lamps → Slayer");
	private final JButton rewardPriority = button("XP priority · Automatic");
	private final JButton rewardLink = button("View XP forecast  ›");
	private final Disclosure guide = new Disclosure("Detailed quest guide", guideBody);
	private final JComponent packingCard = section("Pack for this trip", pack);
	private final Disclosure routeCard = new Disclosure("Woven quest steps", route);
	private final Disclosure lampCard = new Disclosure("Lamp choices", lampChoices);
	private final Disclosure otherSkillsCard = new Disclosure("Other skill requirements", otherSkillRequirements);
	private final Disclosure prerequisitesCard = new Disclosure("Quest prerequisites", prerequisites);
	private final EnumSet<Skill> expandedSources = EnumSet.noneOf(Skill.class);
	private final TripController controller;
	private TripPresentation model;
	private TripPresentation displayed;
	private int routePage;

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
		actions.setBorder(new EmptyBorder(GAP, 0, 0, 0));
		addRow(actions, buttons);
		addRow(actions, reset);
		addRow(actions, confirm);
		addRow(now, hero);
		addRow(now, actions);
		skip.setToolTipText("Skip this step and plan around it.");
		reset.setToolTipText("Include previously skipped steps in the trip again.");
		confirm.setToolTipText("Record the ingredients the Cook says you already delivered.");
		rewardLink.setToolTipText("See which quest rewards contribute to your skill targets.");
		guide.describe("Show or hide the current quest's requirements, rewards and steps.");
		routeCard.describe("Show or hide every step left on the way to your Quest point cape.");
		toggle.addActionListener(e -> controller.toggle(model.getProfile()));
		skip.addActionListener(e -> controller.skip(model.getProfile()));
		reset.addActionListener(e -> controller.resetSkipped(model.getProfile()));
		confirm.addActionListener(e -> {
			String promptedProfile = model.getProfile();
			confirmCookList(value -> controller.confirmCook(promptedProfile, value));
		});

		lamp.setOpaque(false);
		lamp.setForeground(TEXT);
		lamp.setToolTipText("Allocate the X Marks the Spot lamp to Slayer in this character's forecast.");
		lamp.addActionListener(e -> controller.useLamp(model.getProfile(), lamp.isSelected()));
		rewards.setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		kourendLamps.setOpaque(false);
		kourendLamps.setForeground(TEXT);
		kourendLamps.setToolTipText("Include eligible Client of Kourend lamps in this character's Slayer forecast.");
		kourendLamps.addActionListener(e -> controller.useKourendLamps(model.getProfile(), kourendLamps.isSelected()));
		rewardPriority.setToolTipText("Choose which skill gaps to prioritise when assigning eligible quest XP.");
		rewardPriority.addActionListener(e -> chooseRewardPriorities(controller));
		addRow(rewards, forecast);
		gap(rewards);
		addRow(rewards, rewardPriority);
		gap(rewards);
		addRow(rewards, lampCard);
		gap(rewards);
		addRow(rewards, prerequisitesCard);
		gap(rewards);
		addRow(rewards, otherSkillsCard);

		routeIntro.setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		JPanel routeRows = surface(new BorderLayout());
		routeRows.setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		routeRows.add(routeList);
		addRow(route, routeIntro);
		addRow(route, topPager);
		addRow(route, routeRows);
		addRow(route, bottomPager);
		gap(route);
		JButton collapseRoute = button("Hide steps");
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

	public void linkRewards(Runnable open)
	{
		rewardLink.addActionListener(e -> open.run());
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
			routePage = 0;
			lampCard.setExpanded(false);
			otherSkillsCard.setExpanded(false);
			prerequisitesCard.setExpanded(false);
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
		if (first || !Objects.equals(previous.getPacking(), next.getPacking()))
		{
			updatePacking(next.getPacking());
		}
		if (first || !Objects.equals(previous.getForecast(), next.getForecast())
			|| !previous.getLampRecommendations().equals(next.getLampRecommendations())
			|| !Objects.equals(previous.getProfile(), next.getProfile()))
		{
			updateRewards(next);
		}
		if (first || !previous.getRoute().equals(next.getRoute()) || !Objects.equals(previous.getForecast(), next.getForecast())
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
			addRow(story, bankFirst ? packingCard : now);
			gap(story);
			addRow(story, bankFirst ? now : packingCard);
			gap(story);
			addRow(story, nextStop);
			gap(story);
			addRow(story, guide);
			gap(story);
			addRow(story, summary);
			gap(story);
			addRow(story, routeCard);
		}
		else if (bankFirst != oldBankFirst)
		{
			story.setComponentZOrder(bankFirst ? packingCard : now, 2);
			story.setComponentZOrder(bankFirst ? now : packingCard, 4);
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
		lamp.setVisible(live && !tutorial);
		lampCard.setVisible(live && !tutorial);
		lamp.setSelected(next.isSlayerLamp());
		kourendLamps.setVisible(live && !tutorial);
		kourendLamps.setSelected(next.isKourendSlayerLamps());
		rewardPriority.setVisible(live && !tutorial);
		int preferredSkills = next.getPreferredRewardSkills().size();
		rewardPriority.setText(preferredSkills == 0 ? "XP priority · Automatic"
			: "XP priority · " + preferredSkills + (preferredSkills == 1 ? " skill" : " skills"));
		summary.setVisible(next.getForecast() != null || !next.getLampRecommendations().isEmpty());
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
			addRow(hero, prose(phase == Phase.COMPLETE ? "All steps in this route are complete."
				: "Restore skipped steps to continue the route."));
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
			JPanel tally = column();
			tally.add(Box.createVerticalGlue());
			addRow(tally, label(points.getObserved() + total + " quest points", MUTED, false));
			if (points.getMaximum() > 0) addRow(tally, progress(points.getMaximum(), points.getObserved(), 0));
			tally.add(Box.createVerticalGlue());
			JLabel cape = new JLabel(sprites.item(ItemID.SKILLCAPE_QP, 1, 30));
			cape.setToolTipText("Your goal: the Quest point cape." + (points.getMaximum() > 0
				? " Earn all " + points.getMaximum() + " quest points to unlock it." : ""));
			cape.getAccessibleContext().setAccessibleName("Quest point cape");
			JPanel goal = new JPanel(new BorderLayout(GAP, 0));
			goal.setOpaque(false);
			goal.add(tally);
			goal.add(cape, BorderLayout.EAST);
			addRow(ribbon, goal);
		}
	}

	private void updateRoute(TripPresentation trip)
	{
		var stops = trip.getRoute();
		nextStop.removeAll();
		stops.stream().filter(stop -> stop.getState() == RouteState.UPCOMING).findFirst().ifPresent(stop -> {
			JPanel preview = paddedColumn();
			addRow(preview, prose(stop.getQuest().getName(), GOLD, new Font(Font.DIALOG, Font.BOLD, 11)));
			addRow(preview, prose(stop.getTitle()));
			addRow(nextStop, section("Next", preview));
		});
		refreshRoutePage();
	}

	private void showRoutePage(int page)
	{
		routePage = page;
		refreshRoutePage();
		// Flipping from the lower pager should start the next page at its first step.
		SwingUtilities.invokeLater(() -> topPager.scrollRectToVisible(new Rectangle(topPager.getSize())));
	}

	private void refreshRoutePage()
	{
		if (!routeCard.isExpanded()) return;

		List<RouteStop> stops = displayed.getRoute();
		int pages = Math.max(1, (stops.size() + ROUTE_PAGE_SIZE - 1) / ROUTE_PAGE_SIZE);
		routePage = Math.max(0, Math.min(routePage, pages - 1));
		int start = routePage * ROUTE_PAGE_SIZE;
		int end = Math.min(start + ROUTE_PAGE_SIZE, stops.size());
		topPager.show(routePage, pages, start, end, stops.size());
		bottomPager.show(routePage, pages, start, end, stops.size());
		routeIntro.setText(routeIntro(stops));
		routeList.setStops(stops.subList(start, end));
	}

	static String routeIntro(List<RouteStop> stops)
	{
		long left = stops.stream().filter(stop -> stop.getState() != RouteState.SKIPPED).count();
		long quests = stops.stream().map(RouteStop::getQuest).distinct().count();
		String steps = String.format("%,d %s left", left, left == 1 ? "step" : "steps");
		if (quests < 2) return steps + ".";
		return "Your plan for the Quest point cape: " + steps + " across " + quests + " quests.\n\n"
			+ "Steps from different quests are woven together, so jobs in the same area share a trip. "
			+ "The aim is less walking and banking than doing one quest at a time.\n\n"
			+ "Just follow NOW at the top. This list updates as you play.";
	}

	/** Page controls shown above and below the steps. */
	private final class Pager extends JPanel
	{
		private final JButton first = pageButton("«", "First steps");
		private final JButton previous = pageButton("‹", "Previous steps");
		private final JButton next = pageButton("›", "Next steps");
		private final JButton last = pageButton("»", "Last steps");
		private final JLabel range = label("", MUTED, false);
		private int pages;

		Pager()
		{
			super(new BorderLayout(4, 0));
			setOpaque(false);
			setBorder(new EmptyBorder(0, GAP, 0, GAP));
			JPanel back = new JPanel(new GridLayout(1, 2, 3, 0));
			back.setOpaque(false);
			back.add(first);
			back.add(previous);
			JPanel forward = new JPanel(new GridLayout(1, 2, 3, 0));
			forward.setOpaque(false);
			forward.add(next);
			forward.add(last);
			range.setHorizontalAlignment(SwingConstants.CENTER);
			range.setFont(new Font(Font.DIALOG, Font.PLAIN, 11));
			add(back, BorderLayout.WEST);
			add(range);
			add(forward, BorderLayout.EAST);
			first.addActionListener(event -> showRoutePage(0));
			previous.addActionListener(event -> showRoutePage(routePage - 1));
			next.addActionListener(event -> showRoutePage(routePage + 1));
			last.addActionListener(event -> showRoutePage(pages - 1));
		}

		void show(int page, int pages, int start, int end, int total)
		{
			this.pages = pages;
			setVisible(pages > 1);
			range.setText(String.format("Page %d / %d", page + 1, pages));
			range.setToolTipText(String.format("Steps %,d to %,d of %,d.", start + 1, end, total));
			first.setEnabled(page > 0);
			previous.setEnabled(page > 0);
			next.setEnabled(page + 1 < pages);
			last.setEnabled(page + 1 < pages);
		}
	}

	private static JButton pageButton(String text, String name)
	{
		JButton button = button(text);
		button.setToolTipText(name);
		button.getAccessibleContext().setAccessibleName(name);
		return button;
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

	private void updateRewards(TripPresentation trip)
	{
		forecast.removeAll();
		summary.removeAll();
		lampChoices.removeAll();
		otherSkillRequirements.removeAll();
		prerequisites.removeAll();
		otherSkillsCard.setVisible(false);
		prerequisitesCard.setVisible(false);
		var lamps = trip.getLampRecommendations();
		if (!lamps.isEmpty())
		{
			for (var lamp : lamps)
			{
				addRow(lampChoices, prose(lamp.instruction()));
				addRow(lampChoices, prose(lamp.outcome()));
				gap(lampChoices);
			}
			JPanel glance = paddedColumn();
			addRow(glance, prose(lamps.get(0).instruction()));
			addRow(glance, rewardLink);
			addRow(summary, section("Quest XP choice available", glance));
		}
		addRow(lampChoices, lamp);
		addRow(lampChoices, kourendLamps);
		var plan = trip.getForecast();
		if (plan == null)
		{
			addRow(forecast, prose(trip.getProfile() == null ? "Sign in to see your quest XP forecast."
				: "The Path of Glouphrie is complete."));
			return;
		}
		addRow(forecast, label("XP forecast", TEXT, true));
		addRow(forecast, prose("The Path of Glouphrie", MUTED, label("", MUTED, false).getFont()));
		gap(forecast);

		JPanel glance = paddedColumn();
		addRow(glance, prose(plan.trainingXp() == 0 ? "Projected XP reaches Slayer 56."
			: String.format("Slayer 56 · %,d XP to train", plan.trainingXp())));
		if (lamps.isEmpty()) addRow(glance, rewardLink);
		addRow(summary, section("Quest XP forecast", glance));

		plan.skills.stream().sorted(Comparator.comparingInt(gate -> gate.getSkill().ordinal())).forEachOrdered(gate -> {
			JPanel body = paddedColumn();
			JPanel hit = new JPanel(new BorderLayout(5, 0));
			hit.setOpaque(false);
			hit.add(new JLabel(sprites.skill(gate.getSkill())), BorderLayout.WEST);
			hit.add(label(gate.getSkill().getName() + " " + gate.getLevel(), TEXT, true));
			addRow(body, hit);
			addRow(body, progress(gate.target(), gate.getConfirmed(), gate.getProjected() - gate.getConfirmed()));
			addRow(body, xpLine("Confirmed XP", gate.getConfirmed(), BLUE));
			addRow(body, xpLine("Projected quest XP", gate.getProjected() - gate.getConfirmed(), GOLD));
			gap(body);
			addRow(body, label(gate.trainingXp() == 0 ? "No training required"
				: String.format("%,d XP left to train", gate.trainingXp()), gate.trainingXp() == 0 ? GREEN : TEXT, true));
			if (!gate.getContributions().isEmpty())
			{
				JPanel entries = paddedColumn();
				for (var source : gate.getContributions())
				{
					addRow(entries, prose(String.format("%s · +%,d XP%s", source.getQuest().getName(), source.getXp(),
						source.isLamp() ? " (lamp)" : "")));
				}
				gap(body);
				Disclosure sources = new Disclosure("Quest XP sources", entries);
				sources.setExpanded(expandedSources.contains(gate.getSkill()));
				sources.onToggle(() -> {
					if (sources.isExpanded()) expandedSources.add(gate.getSkill());
					else expandedSources.remove(gate.getSkill());
				});
				addRow(body, sources);
			}
			JPanel card = surface(new BorderLayout());
			card.setBorder(new LineBorder(STEEL, 1, true));
			card.add(body);
			JPanel target = gate.getSkill() == Skill.SLAYER ? forecast : otherSkillRequirements;
			addRow(target, card);
			gap(target);
		});
		otherSkillsCard.setVisible(otherSkillRequirements.getComponentCount() > 0);
		plan.prerequisites.forEach(quest -> addRow(prerequisites, prose(quest.getName())));
		prerequisitesCard.setVisible(!plan.prerequisites.isEmpty());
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
		var plan = trip.getForecast();
		if (plan != null && !plan.order.isEmpty())
		{
			addRow(body, prose("XP priority · " + plan.order.get(0).quest.getName()));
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

	private void chooseRewardPriorities(TripController controller)
	{
		String profile = model.getProfile();
		var selected = model.getPreferredRewardSkills();
		var options = new EnumMap<Skill, JCheckBox>(Skill.class);
		var grid = new JPanel(new GridLayout(0, 2, GAP, 0));
		for (Skill skill : Skill.values())
		{
			if (skill == Skill.OVERALL) continue;
			var checkbox = new JCheckBox(skill.getName(), selected.contains(skill));
			options.put(skill, checkbox);
			grid.add(checkbox);
		}
		Object[] fields = {"Choose skills to prioritise when a quest reward can help close a gap.",
			"Leave all skills clear for automatic recommendations.", grid};
		if (JOptionPane.showConfirmDialog(this, fields, "Quest XP priority", JOptionPane.OK_CANCEL_OPTION)
			== JOptionPane.OK_OPTION)
		{
			var skills = EnumSet.noneOf(Skill.class);
			options.forEach((skill, checkbox) -> {
				if (checkbox.isSelected()) skills.add(skill);
			});
			controller.preferRewardSkills(profile, skills);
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
