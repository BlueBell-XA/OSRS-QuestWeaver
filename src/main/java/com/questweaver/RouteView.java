package com.questweaver;

import static com.questweaver.Theme.*;

import com.questweaver.RouteList.Entry;
import com.questweaver.RouteList.State;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/** The Route tab: the step to do now, the one after it, and every step left. */
final class RouteView extends JPanel
{
	private static final int PAGE_SIZE = 25;
	private final Sprites sprites;
	private final JPanel hero = column();
	private final JButton done = button("Mark done");
	private final JButton undo = button("Undo");
	private final JButton replan = button("Plan from here");
	private final JPanel buttons;
	private final JPanel bring = column();
	private final JPanel guide = column();
	private final JPanel nextStop = column();
	private final JPanel routeBody = column();
	private final JTextArea intro = prose("", MUTED, SMALL);
	private final JPanel journey = column();
	private final RouteList list;
	private final Pager topPager = new Pager();
	private final Pager bottomPager = new Pager();
	private final Disclosure routeCard = new Disclosure("Woven quest steps", routeBody);
	private List<Entry> entries = List.of();
	private final JPanel blockedBody = paddedColumn();
	/** Closed until the player opens it, like Woven quest steps. */
	private final Disclosure blocked = new Disclosure("Blocked for now", blockedBody);
	private final JButton showBlocked = button("Show blocked steps");
	private boolean blockedShown;
	private Planner.Result shownResult;
	private int page;
	private Step current;
	private List<Object> shown;

	RouteView(Sprites sprites, Actions actions)
	{
		this.sprites = sprites;
		list = new RouteList(sprites.quest());
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);
		hero.setOpaque(true);
		hero.setBackground(new Color(0x142E53));
		hero.setBorder(BorderFactory.createCompoundBorder(new LineBorder(SILVER, 1, true),
			BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 2, 0, 0, GOLD),
				new EmptyBorder(8, 7, 9, 8))));

		buttons = new JPanel(new GridLayout(1, 0, GAP, 0));
		buttons.setOpaque(false);
		buttons.add(done);
		undo.setToolTipText("Bring back the last step you marked as done.");
		replan.setToolTipText("Plan the route again from where you are standing.");
		done.addActionListener(event -> actions.markDone(current));
		undo.addActionListener(event -> actions.undo());
		replan.addActionListener(event -> actions.planFromHere());

		JPanel help = paddedColumn();
		addRow(help, intro);
		addRow(help, journey);
		routeCard.setHelp(help, "About the woven quest steps");
		routeCard.describe("Show or hide every step left on the way to your Quest point cape.");
		routeCard.onToggle(this::refreshPage);
		JPanel rows = surface(new BorderLayout());
		rows.setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		rows.add(list);
		addRow(routeBody, topPager);
		addRow(routeBody, rows);
		addRow(routeBody, bottomPager);
		gap(routeBody);

		addRow(this, hero);
		gap(this);
		addRow(this, buttons);
		gap(this);
		addRow(this, replan);
		replan.setMaximumSize(new Dimension(Integer.MAX_VALUE, replan.getPreferredSize().height));
		gap(this);
		addRow(this, guide);
		addRow(this, bring);
		addRow(this, nextStop);
		gap(this);
		addRow(this, routeCard);
		gap(this);
		blocked.describe("Show or hide where your route stops and what you need to go further.");
		blocked.setVisible(false);
		addRow(this, blocked);
		showBlocked.addActionListener(event -> {
			blockedShown = !blockedShown;
			entries = entries(shownResult, blockedShown);
			showBlocked.setText(blockedShown ? "Hide blocked steps" : "Show blocked steps");
			if (blockedShown)
			{
				// Open the steps at the page where the blocked ones begin.
				routeCard.setExpanded(true);
				page = shownResult.getRoute().size() / PAGE_SIZE;
			}
			refreshPage();
		});
	}

	void reset()
	{
		shown = null;
		page = 0;
		blockedShown = false;
		routeCard.setExpanded(false);
		blocked.setExpanded(false);
	}

	void update(Planner.Result result)
	{
		var route = result.getRoute();
		// Training changes the result often without changing the route. Rebuilding would reset what the player is reading.
		var key = List.of(route, result.getLocked(), result.isTicked(), result.getRewards().getJourney(), result.getPoints(), result.goal(),
			result.getProgress().getCarried(), result.getProgress().getBanked(), result.getProgress().getGuides());
		if (key.equals(shown)) return;
		shown = key;
		current = route.isEmpty() ? null : route.get(0);
		hero.removeAll();
		boolean waiting = current == null && !result.getLocked().isEmpty();
		addRow(hero, label(current != null ? "NOW" : waiting ? "NOTHING OPEN YET" : "ROUTE COMPLETE", GOLD, true));
		if (current == null)
		{
			addRow(hero, prose(waiting ? "Every step left needs something first. Woven quest steps lists what each one needs, "
				+ "and Rewards shows which skills to train." : "You have finished " + result.goal() + "."));
		}
		else
		{
			JPanel title = new JPanel(new BorderLayout(GAP, 0));
			title.setOpaque(false);
			title.add(new JLabel(sprites.quest()), BorderLayout.WEST);
			title.add(prose(current.quest.name, MUTED, STRONG));
			addRow(hero, title);
			addRow(hero, prose(current.title, TEXT, new Font(Font.DIALOG, Font.BOLD, 15)));
			addRow(hero, prose("◆ " + current.place, MUTED, new Font(Font.DIALOG, Font.ITALIC, 11)));
			gap(hero);
			// The guide's own step is more precise than the route's, when the plugin knows which one the player is on.
			var part = guidePart(current, result.getProgress());
			addRow(hero, prose(part != null ? part : current.text));
		}
		// The game always reports a finished quest, and later quests depend on it.
		boolean last = current != null && current.id.equals(current.quest.finish);
		buttons.setVisible(current != null);
		replan.setVisible(current != null);
		done.setEnabled(!last);
		done.setToolTipText(last ? "This finishes the quest. The route moves on when the game says so."
			: "Move on yourself when the game does not report this step.");
		if (result.isTicked()) buttons.add(undo);
		else buttons.remove(undo);

		updateGuide(current, result.getProgress());
		updateBring(current, result.getProgress());

		nextStop.removeAll();
		if (route.size() > 1)
		{
			JPanel preview = paddedColumn();
			addRow(preview, prose(route.get(1).quest.name, GOLD, new Font(Font.DIALOG, Font.BOLD, 11)));
			addRow(preview, prose(route.get(1).title));
			addRow(nextStop, section("Next", preview));
		}

		shownResult = result;
		entries = entries(result, blockedShown);
		routeCard.setVisible(!entries.isEmpty());
		updateBlocked(result);
		intro.setText(intro(route, result.goal()));
		updateJourney(result);
		refreshPage();
		revalidate();
		repaint();
	}

	private static String guidePart(Step step, Progress progress)
	{
		var position = step.quest.guide == null ? null : progress.getGuides().get(step.quest);
		if (position == null || position.get(1) < 0) return null;
		String text = step.quest.guide.get(position.get(0)).parts.get(position.get(1)).text;
		return text.isEmpty() ? null : text;
	}

	/** The finer steps of the current quest stage, from the quest's Quest Helper guide. */
	private void updateGuide(Step step, Progress progress)
	{
		guide.removeAll();
		if (step == null || step.quest.guide == null) return;
		var position = progress.getGuides().get(step.quest);
		if (position == null) return;
		var parts = step.quest.guide.get(position.get(0)).parts;
		int at = position.get(1);
		if (parts.size() < 2) return;
		JPanel rows = paddedColumn();
		if (at > 0) addRow(rows, prose("✓ " + at + (at == 1 ? " step done" : " steps done"), GREEN, SMALL));
		if (at < 0) addRow(rows, prose("The guide can’t tell yet which of these you’re on.", AMBER, SMALL));
		int from = Math.max(0, at);
		for (int i = from; i < Math.min(parts.size(), from + 4); i++)
		{
			boolean now = i == at;
			String text = parts.get(i).text.isEmpty() ? "Continue the quest." : parts.get(i).text;
			addRow(rows, prose((now ? "▶ " : "• ") + text, now ? GOLD : MUTED, now ? STRONG : SMALL));
		}
		if (parts.size() > from + 4) addRow(rows, prose("+ " + (parts.size() - from - 4) + " more", MUTED, SMALL));
		var card = section("Guide steps", rows);
		card.setToolTipText("These come from the quest’s Quest Helper guide and update as you play.");
		addRow(guide, card);
		gap(guide);
	}

	/** What to bring for the step in front of the player, ticked off as it is carried. */
	private void updateBring(Step step, Progress progress)
	{
		bring.removeAll();
		if (step == null || step.bring.isEmpty()) return;
		JPanel rows = paddedColumn();
		for (Step.Bring item : step.bring)
		{
			if (item.item == null)
			{
				addRow(rows, prose(item.tip, MUTED, SMALL));
				continue;
			}
			boolean have = has(progress.getCarried(), item);
			boolean banked = !have && has(progress.getBanked(), item);
			JPanel row = new JPanel(new BorderLayout(4, 0));
			row.setOpaque(false);
			row.setBorder(new EmptyBorder(2, 0, 2, 0));
			JLabel icon = new JLabel(sprites.item(item.item, 18));
			icon.setVerticalAlignment(SwingConstants.TOP);
			row.add(icon, BorderLayout.WEST);
			JPanel text = column();
			addRow(text, prose((item.qty > 1 ? item.qty + " × " : "") + item.name, have ? MUTED : TEXT, BODY));
			if (item.how != null && !have) addRow(text, prose(item.how, MUTED, SMALL));
			row.add(text);
			if (have || banked)
			{
				JLabel badge = label(have ? "Have" : "In bank", have ? GREEN : BLUE, true);
				badge.setFont(new Font(Font.DIALOG, Font.BOLD, 10));
				badge.setVerticalAlignment(SwingConstants.TOP);
				badge.setToolTipText(have ? "You’re carrying or wearing enough." : "Your bank had enough the last time you opened it.");
				row.add(badge, BorderLayout.EAST);
			}
			addRow(rows, row);
		}
		addRow(bring, section("Bring", rows));
		gap(bring);
	}

	private static boolean has(java.util.Map<Integer, Integer> items, Step.Bring item)
	{
		return items.getOrDefault(item.item, 0) >= item.qty || item.makes != null && items.getOrDefault(item.makes, 0) > 0;
	}

	/** The route, then the steps it cannot reach yet when the player asked to see them. */
	private static List<Entry> entries(Planner.Result result, boolean withBlocked)
	{
		var entries = new ArrayList<Entry>();
		for (Step step : result.getRoute())
			entries.add(new Entry(step.quest, step.title, entries.isEmpty() ? State.CURRENT : State.UPCOMING, step.id.equals(step.quest.finish)));
		if (!withBlocked) return entries;
		var shown = new HashSet<String>();
		result.getLocked().forEach((step, reason) -> {
			if (shown.add(step.quest.id + reason)) entries.add(new Entry(step.quest, step.title + " · " + reason, State.LOCKED, false));
		});
		return entries;
	}

	/**
	 * Where the route stops for now, and what would take it further. Levels, combat and quest points come first;
	 * quests that only wait for those quests are counted.
	 */
	private void updateBlocked(Planner.Result result)
	{
		blockedBody.removeAll();
		var locked = result.getLocked();
		blocked.setVisible(!locked.isEmpty());
		if (locked.isEmpty())
		{
			blockedShown = false;
			return;
		}
		var causes = new java.util.LinkedHashMap<String, java.util.TreeSet<String>>();
		var waiting = new java.util.TreeSet<String>();
		locked.forEach((step, reason) -> {
			if (reason.matches("needs (\\d+|combat level) .*") || reason.matches("needs \\d+ quest points"))
				causes.computeIfAbsent(cause(reason), key -> new java.util.TreeSet<>()).add(step.quest.name);
			else waiting.add(step.quest.name);
		});
		causes.values().forEach(waiting::removeAll);
		JPanel body = blockedBody;
		int steps = result.getRoute().size();
		addRow(body, prose(steps == 0 ? "Nothing more is open until you meet one of these:"
			: String.format(Locale.ENGLISH, "Your route stops after %,d %s. To go further, you need:", steps, steps == 1 ? "step" : "steps"),
			MUTED, SMALL));
		gap(body);
		// One heading per skill, with each level it needs and the quests at that level.
		var groups = new java.util.TreeMap<String, java.util.TreeMap<Integer, java.util.TreeSet<String>>>();
		causes.forEach((cause, quests) -> {
			var level = java.util.regex.Pattern.compile("([A-Za-z]+) (\\d+)").matcher(cause);
			if (level.matches()) groups.computeIfAbsent(level.group(1), key -> new java.util.TreeMap<>()).put(Integer.parseInt(level.group(2)), quests);
			else groups.computeIfAbsent(cause, key -> new java.util.TreeMap<>()).put(-1, quests);
		});
		var ordered = new ArrayList<>(groups.entrySet());
		ordered.sort(java.util.Comparator.comparingInt((java.util.Map.Entry<String, java.util.TreeMap<Integer, java.util.TreeSet<String>>> group) ->
			-group.getValue().values().stream().mapToInt(java.util.Set::size).sum()).thenComparing(java.util.Map.Entry::getKey));
		int shownGroups = 6;
		for (var group : ordered.subList(0, Math.min(shownGroups, ordered.size())))
		{
			addRow(body, prose(group.getKey(), AMBER, STRONG));
			group.getValue().forEach((level, quests) -> addRow(body, prose((level >= 0 ? "Level " + level + ": " : "")
				+ String.join(", ", quests), MUTED, SMALL)));
		}
		if (ordered.size() > shownGroups)
		{
			var rest = ordered.subList(shownGroups, ordered.size()).stream().map(java.util.Map.Entry::getKey).collect(java.util.stream.Collectors.joining(", "));
			addRow(body, prose("Also: " + rest + ".", MUTED, SMALL));
		}
		if (!waiting.isEmpty())
		{
			gap(body);
			addRow(body, prose(waiting.size() + (waiting.size() == 1 ? " more quest waits" : " more quests wait")
				+ " on those quests.", MUTED, SMALL));
		}
		gap(body);
		addRow(body, prose("Rewards shows the quickest way to train for them.", MUTED, SMALL));
		gap(body);
		showBlocked.setText(blockedShown ? "Hide blocked steps" : "Show blocked steps");
		showBlocked.setToolTipText("Add the steps you can’t reach yet to the end of Woven quest steps, with what each one needs.");
		showBlocked.setMaximumSize(new Dimension(Integer.MAX_VALUE, showBlocked.getPreferredSize().height));
		addRow(body, showBlocked);
	}

	/** A reason in a few words, such as "Magic 59". */
	private static String cause(String reason)
	{
		var level = java.util.regex.Pattern.compile("needs (\\d+) (\\w+)").matcher(reason);
		if (reason.startsWith("needs combat level")) return "Combat level " + reason.substring("needs combat level ".length());
		if (reason.endsWith("quest points")) return reason.substring("needs ".length());
		if (reason.contains("Attack and Strength")) return "Attack + Strength " + reason.replaceAll("\\D+", "") + " combined";
		if (level.matches()) return level.group(2) + " " + level.group(1);
		return Character.toUpperCase(reason.charAt(0)) + reason.substring(1);
	}

	private static String intro(List<Step> route, String goal)
	{
		long quests = route.stream().map(step -> step.quest).distinct().count();
		return String.format(Locale.ENGLISH, "Your plan for " + goal + ": %,d %s across %,d %s.\n\n"
			+ "Steps from different quests are woven together, so jobs in the same area share a trip. "
			+ "The aim is less walking than doing one quest at a time.\n\n"
			+ "An open scroll marks the last step of a quest. Steps you can’t reach yet are hidden. "
			+ "The Blocked card below the steps says what they need.",
			route.size(), route.size() == 1 ? "step" : "steps", quests, quests == 1 ? "quest" : "quests");
	}

	/** Uses the same result as the Rewards tab, so both name the same next quest. */
	private void updateJourney(Planner.Result result)
	{
		journey.removeAll();
		var reached = result.getRewards().getJourney();
		// The reward plan counts every quest point, so compare like with like.
		int points = result.getProgress().getQuestPoints();
		gap(journey);
		addRow(journey, label("Where this gets you", GOLD, true));
		addRow(journey, prose(reached.getCompleted().isEmpty() ? "You have " + points
				+ " quest points. You need to train before you can finish another quest."
			: "Finish these steps and put reward XP where the Rewards tab suggests, and you can go from " + points + " to "
				+ reached.getQuestPoints() + " quest points without extra training. More steps appear as quests open up.", MUTED, SMALL));
		gap(journey);
		var blocker = reached.getBlocker();
		if (blocker == null)
		{
			addRow(journey, prose("That covers " + result.goal() + ".", GREEN, SMALL));
			return;
		}
		addRow(journey, label("What stops you next", GOLD, true));
		addRow(journey, prose(blocker.getQuest().name, TEXT, STRONG));
		if (blocker.getQuestPoints() != null)
			addRow(journey, prose("It needs " + blocker.getQuestPoints() + " quest points.", MUTED, SMALL));
		else addRow(journey, prose(blocker.getCombatLevel() == null ? "Train these skills to continue:"
			: "It needs combat level " + blocker.getCombatLevel() + ". The quickest way there:", MUTED, SMALL));
		blocker.getSkills().forEach(need -> addRow(journey, sprites.row(need.getSkill(), String.format(Locale.ENGLISH,
			"%s to level %d (%,d XP)", need.getSkill().getName(), need.getLevel(), need.getTrainingXp()), TEXT)));
	}

	private void showPage(int next)
	{
		page = next;
		refreshPage();
		// Flipping from the lower pager should start the next page at its first step.
		SwingUtilities.invokeLater(() -> topPager.scrollRectToVisible(new Rectangle(topPager.getSize())));
	}

	private void refreshPage()
	{
		if (!routeCard.isExpanded()) return;
		int pages = Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
		page = Math.max(0, Math.min(page, pages - 1));
		int start = page * PAGE_SIZE;
		int end = Math.min(start + PAGE_SIZE, entries.size());
		topPager.show(page, pages, start, end, entries.size());
		bottomPager.show(page, pages, start, end, entries.size());
		list.setStops(entries.subList(start, end));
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
			setBorder(new EmptyBorder(GAP, GAP, 0, GAP));
			JPanel back = new JPanel(new GridLayout(1, 2, 3, 0));
			back.setOpaque(false);
			back.add(first);
			back.add(previous);
			JPanel forward = new JPanel(new GridLayout(1, 2, 3, 0));
			forward.setOpaque(false);
			forward.add(next);
			forward.add(last);
			range.setHorizontalAlignment(SwingConstants.CENTER);
			range.setFont(SMALL);
			add(back, BorderLayout.WEST);
			add(range);
			add(forward, BorderLayout.EAST);
			first.addActionListener(event -> showPage(0));
			previous.addActionListener(event -> showPage(page - 1));
			next.addActionListener(event -> showPage(page + 1));
			last.addActionListener(event -> showPage(pages - 1));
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
}
