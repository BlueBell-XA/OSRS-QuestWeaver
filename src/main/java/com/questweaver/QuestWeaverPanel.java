package com.questweaver;

import static com.questweaver.Theme.*;

import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;

/** The sidebar. Use it on the Swing thread. */
final class QuestWeaverPanel extends PluginPanel
{
	private static final String KOFI = "https://ko-fi.com/bluebell_downunder";
	private static final String GITHUB = "https://github.com/BlueBell-XA/OSRS-QuestWeaver/tree/stripped-down-runelite-plugin";
	private final Sprites sprites = new Sprites();
	private final JPanel questPoints = column();
	private final JTextArea message = prose("");
	private final JPanel content = new Page();
	private final RouteView route;
	private final RewardsView rewards;
	private final JToggleButton routeTab = new JToggleButton("Route", true);
	private final JToggleButton rewardsTab = new JToggleButton("Rewards");
	/** The rewards the player had last time, to spot a new one. Null right after signing in. */
	private Map<Lamp, Integer> knownRewards;
	private boolean live;

	/** Fills the width of the sidebar and scrolls downwards only. */
	private static final class Page extends JPanel implements Scrollable
	{
		Page()
		{
			setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
			setBackground(BASE);
			setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		}

		@Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
		@Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 24; }
		@Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) { return visible.height; }
		@Override public boolean getScrollableTracksViewportWidth() { return true; }
		@Override public boolean getScrollableTracksViewportHeight() { return false; }
	}

	QuestWeaverPanel(Actions actions, ItemManager items, SkillIconManager skills, SpriteManager spriteManager)
	{
		super(false);
		sprites.use(items, skills, spriteManager, this::repaint);
		route = new RouteView(sprites, actions);
		rewards = new RewardsView(sprites, actions);
		setLayout(new BorderLayout());
		setBackground(BASE);

		JLabel title = label("QuestWeaver", TEXT, true);
		title.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
		title.setIcon(SHIELD);
		title.setBorder(new EmptyBorder(GAP, GAP, GAP, GAP));
		JPanel tabs = new JPanel(new GridLayout(1, 2, 3, 0));
		tabs.setBackground(BASE);
		tabs.setBorder(new EmptyBorder(0, GAP, 3, GAP));
		var group = new ButtonGroup();
		for (JToggleButton tab : new JToggleButton[]{routeTab, rewardsTab})
		{
			button(tab);
			tab.setBackground(tab.isSelected() ? SELECTED : HEADER);
			tab.addActionListener(event -> showTab());
			group.add(tab);
			tabs.add(tab);
		}
		JPanel masthead = new JPanel(new BorderLayout());
		masthead.setBackground(BASE);
		JPanel links = new JPanel(new GridLayout(1, 2, 3, 0));
		links.setOpaque(false);
		links.add(link("kofi.png", "Support QuestWeaver on Ko-fi", KOFI));
		links.add(link("github.png", "QuestWeaver on GitHub", GITHUB));
		JPanel heading = new JPanel(new BorderLayout());
		heading.setOpaque(false);
		heading.setBorder(new EmptyBorder(0, 0, 0, GAP));
		heading.add(title);
		JPanel right = new JPanel(new GridBagLayout());
		right.setOpaque(false);
		right.add(links);
		heading.add(right, BorderLayout.EAST);
		masthead.add(heading, BorderLayout.NORTH);
		masthead.add(tabs, BorderLayout.SOUTH);
		add(masthead, BorderLayout.NORTH);

		addRow(content, message);
		addRow(content, questPoints);
		addRow(content, route);
		addRow(content, rewards);
		var scroll = new JScrollPane(content, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(null);
		scroll.getViewport().setBackground(BASE);
		styleScrollbar(scroll.getVerticalScrollBar());
		add(scroll);
		disconnected("Sign in to plan your route.");
	}

	/** A small square button that opens a web page in the player's browser. */
	private static JButton link(String icon, String name, String url)
	{
		JButton button = new JButton(new ImageIcon(ImageUtil.loadImageResource(QuestWeaverPanel.class, icon)));
		button(button);
		button.setBorder(BorderFactory.createCompoundBorder(new javax.swing.border.LineBorder(STEEL, 1, true), new EmptyBorder(3, 3, 3, 3)));
		button.setToolTipText(name);
		button.getAccessibleContext().setAccessibleName(name);
		button.setFocusPainted(false);
		button.addActionListener(event -> LinkBrowser.browse(url));
		return button;
	}

	void disconnected(String text)
	{
		live = false;
		knownRewards = null;
		message.setText(text);
		showTab();
	}

	/** Forgets what the last character had open. */
	void reset()
	{
		route.reset();
		rewards.reset();
		rewardsTab.setForeground(TEXT);
		rewardsTab.setToolTipText(null);
		routeTab.setSelected(true);
		disconnected("Sign in to plan your route.");
	}

	void update(Planner.Result result)
	{
		live = true;
		var held = result.getProgress().getHeld();
		// Rewards already held at sign-in are not news.
		if (knownRewards != null && held.entrySet().stream()
			.anyMatch(entry -> entry.getValue() > knownRewards.getOrDefault(entry.getKey(), 0)))
		{
			rewardsTab.setForeground(GOLD);
			rewardsTab.setToolTipText("You have a new reward to assign.");
		}
		knownRewards = new HashMap<>(held);
		updateQuestPoints(result);
		route.update(result);
		rewards.update(result.getRewards(), result.goal());
		showTab();
	}

	private void showTab()
	{
		if (rewardsTab.isSelected())
		{
			rewardsTab.setForeground(TEXT);
			rewardsTab.setToolTipText(null);
		}
		message.setVisible(!live);
		questPoints.setVisible(live && routeTab.isSelected());
		route.setVisible(live && routeTab.isSelected());
		rewards.setVisible(live && rewardsTab.isSelected());
		revalidate();
		repaint();
	}

	private void updateQuestPoints(Planner.Result result)
	{
		int points = result.getPoints();
		int maximum = result.getGoalPoints();
		boolean free = result.getProgress().isFreeAccount();
		questPoints.removeAll();
		JPanel tally = column();
		tally.add(Box.createVerticalGlue());
		addRow(tally, prose(points + " / " + maximum + (free ? " free quest points" : " quest points"), MUTED, BODY));
		if (maximum > 0) addRow(tally, progress(maximum, points, 0));
		tally.add(Box.createVerticalGlue());
		JLabel cape = new JLabel(sprites.item(ItemID.SKILLCAPE_QP, 30));
		cape.setToolTipText("Your goal: the Quest point cape. Earn all " + maximum + " quest points to unlock it.");
		cape.setVisible(!free);
		JPanel goal = new JPanel(new BorderLayout(GAP, 0));
		goal.setOpaque(false);
		goal.add(tally);
		goal.add(cape, BorderLayout.EAST);
		addRow(questPoints, goal);
		if (!result.getProgress().isMembers())
		{
			addRow(questPoints, prose(free ? "Free account: your route covers every free quest."
				: "You’re on a free world, so members’ quests are hidden. Hop to a members’ world to plan them.", AMBER, SMALL));
		}
		gap(questPoints);
	}
}
