/*
 * Copyright (c) 2020, Zoinkwiz
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.questhelper.panel;

import com.questhelper.QuestHelperConfig;
import com.questhelper.QuestWeaverPlugin;
import com.questhelper.config.RewardFiltering;
import com.questhelper.config.SkillFiltering;
import com.questhelper.managers.QuestManager;
import com.questhelper.panel.regionfiltering.RegionFilterPanel;
import com.questhelper.panel.skillfiltering.SkillFilterPanel;
import com.questhelper.questhelpers.BasicQuestHelper;
import com.questhelper.questhelpers.QuestDetails;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.questinfo.QuestHelperQuest;
import com.questhelper.steps.QuestStep;
import com.questhelper.tools.Icon;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.client.config.ConfigManager;
import com.questweaver.planner.JusticiarTheme;
import com.questweaver.planner.TripPanel;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.util.LinkBrowser;
import net.runelite.client.util.Text;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.AWTEventListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class QuestHelperPanel extends PluginPanel
{
	private final ConfigManager configManager;

	private final QuestOverviewPanel questOverviewPanel;
	private TripPanel tripPanel;
	private final AssistLevelPanel assistLevelPanel = new AssistLevelPanel();
	private final JTextArea questListMessage;
	private final JPanel searchQuestsPanel;

	private final JPanel allDropdownSections = new JPanel();
	private final JPanel filterStackPanel = new JPanel();
	private final JComboBox<Enum> filterDropdown, difficultyDropdown, orderDropdown;
	private final JComboBox<String> stateDropdown = new JComboBox<>();
	private JPanel statePanel;

	private final JButton skillExpandButton = new JButton();
	private JPanel regionsFilterSection;
	private RegionFilterPanel regionFilterPanel;
	private final IconTextField searchBar = new IconTextField();
	private final FixedWidthPanel questListPanel = new FixedWidthPanel();
	private final FixedWidthPanel questListWrapper = new FixedWidthPanel();
	private final JScrollPane scrollableContainer;
	private final JPanel questCatalogue = new JPanel(new BorderLayout());
	private final JPanel focusedGuide = new JPanel(new BorderLayout());
	private final CardLayout viewportLayout = new CardLayout();
	private final JPanel viewportContent = new SidebarViewport();
	private final Map<String, Integer> scrollPositions = new HashMap<>();
	private final Map<String, JToggleButton> navigation = new LinkedHashMap<>();
	private int navigationRevision;
	private final javax.swing.Timer rewardPulse = new javax.swing.Timer(60, event -> paintRewardPulse());
	private long rewardPulseStart;
	private final AWTEventListener rewardActivity = this::noticeRewardActivity;
	private String returnFromSettings = VIEW_TRIP;

	private final class SidebarViewport extends JPanel implements Scrollable
	{
		SidebarViewport()
		{
			super(viewportLayout);
			setBackground(JusticiarTheme.BASE);
		}

		@Override
		public Dimension getPreferredSize()
		{
			for (Component component : getComponents())
			{
				if (component.isVisible())
				{
					return new Dimension(PANEL_WIDTH, component.getPreferredSize().height);
				}
			}
			return new Dimension(PANEL_WIDTH, 0);
		}

		@Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
		@Override public int getScrollableUnitIncrement(Rectangle bounds, int orientation, int direction) { return 20; }
		@Override public int getScrollableBlockIncrement(Rectangle bounds, int orientation, int direction) { return Math.max(20, bounds.height - 20); }
		@Override public boolean getScrollableTracksViewportWidth() { return true; }
		@Override public boolean getScrollableTracksViewportHeight() { return false; }
	}

	public static final int DROPDOWN_HEIGHT = 26;
	public volatile boolean questActive;
	private String activeView = VIEW_QUEST_LIST;

	private final ArrayList<QuestSelectPanel> questSelectPanels = new ArrayList<>();
	private List<QuestHelper> lastCatalogue = List.of();
	private Map<QuestHelperQuest, QuestState> lastStates = Map.of();
	private List<QuestHelperConfig.QuestFilter> lastSections = List.of();
	private boolean lastLoggedOut = true;
	private final JLabel catalogueProgress = JusticiarTheme.label("", JusticiarTheme.MUTED, false);
	private final JCheckBox completedQuestsToggle = new JCheckBox("Show completed quests");

	QuestWeaverPlugin questHelperPlugin;

	QuestManager questManager;

	private static final ImageIcon SETTINGS_ICON;
	private static final ImageIcon COLLAPSED_ICON;
	private static final ImageIcon EXPANDED_ICON;
	private static final String VIEW_QUEST_LIST = "quest_list";
	private static final String VIEW_TRIP = "trip";
	private static final String VIEW_REWARDS = "rewards";
	private static final String VIEW_GUIDE = "guide";
	private static final String VIEW_SETTINGS = "settings";

	static
	{
		SETTINGS_ICON = Icon.SETTINGS.getIcon();
		COLLAPSED_ICON = Icon.COLLAPSED.getIcon();
		EXPANDED_ICON = Icon.EXPANDED.getIcon();
	}

	public void setTripPanel(TripPanel trip)
	{
		tripPanel = trip;
		trip.mountGuide(questOverviewPanel);
		trip.onRewardAlert(this::pulseRewards);
		viewportContent.add(trip, VIEW_TRIP);
		viewportContent.add(trip.rewardsView(), VIEW_REWARDS);
		showView(VIEW_TRIP);
	}

	public QuestHelperPanel(QuestWeaverPlugin questHelperPlugin, QuestManager questManager, ConfigManager configManager)
	{
		super(false);

		this.questHelperPlugin = questHelperPlugin;
		this.questManager = questManager;
		this.configManager = configManager;

		setBackground(JusticiarTheme.BASE);
		setLayout(new BorderLayout());

		JPanel heading = new JPanel(new BorderLayout(4, 0));
		heading.setBackground(JusticiarTheme.BASE);
		heading.setBorder(new EmptyBorder(5, 6, 5, 6));
		JLabel title = new JLabel("QuestWeaver")
		{
			@Override
			public void setBounds(int x, int y, int width, int height)
			{
				int available = width - getIcon().getIconWidth() - getIconTextGap();
				Font font = new Font(Font.DIALOG, Font.BOLD, 16);
				while (font.getSize() > 12 && getFontMetrics(font).stringWidth(getText()) > available)
				{
					font = font.deriveFont(font.getSize2D() - 1);
				}
				if (!font.equals(getFont()))
				{
					setFont(font);
				}
				super.setBounds(x, y, width, height);
			}
		};
		title.setForeground(JusticiarTheme.TEXT);
		title.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
		title.setIcon(JusticiarTheme.SHIELD);
		heading.add(title);

		JButton settings = JusticiarTheme.button("");
		settings.setIcon(SETTINGS_ICON);
		settings.setToolTipText("Assistance settings");
		settings.getAccessibleContext().setAccessibleName("Assistance settings");
		settings.addActionListener(event -> {
			if (settingsPanelActive())
			{
				deactivateSettings();
			}
			else
			{
				assistLevelPanel.rebuild(null, configManager, this);
				JusticiarTheme.styleSurfaces(assistLevelPanel);
				activateSettings();
			}
		});
		JButton more = JusticiarTheme.button("");
		more.setIcon(moreIcon());
		more.setToolTipText("QuestWeaver links and credits");
		more.getAccessibleContext().setAccessibleName("QuestWeaver links and credits");
		JPopupMenu links = new JPopupMenu();
		addLink(links, "Report a bug or request a feature", "https://github.com/BlueBell-XA/OSRS-QuestWeaver/issues");
		addLink(links, "Support QuestWeaver on Ko-fi", "https://ko-fi.com/bluebell_downunder");
		links.addSeparator();
		JMenuItem about = JusticiarTheme.smoothText(new JMenuItem("About QuestWeaver"), 13);
		about.addActionListener(event -> JOptionPane.showMessageDialog(this,
			aboutText(),
			"About QuestWeaver", JOptionPane.INFORMATION_MESSAGE));
		links.add(about);
		more.addActionListener(event -> links.show(more, more.getWidth() - links.getPreferredSize().width, more.getHeight()));
		JPanel tools = new JPanel(new GridLayout(1, 2, 3, 0));
		tools.setOpaque(false);
		tools.add(settings);
		tools.add(more);
		heading.add(tools, BorderLayout.EAST);

		JPanel tabs = new JPanel(new GridLayout(1, 3, 3, 0));
		tabs.setBackground(JusticiarTheme.BASE);
		tabs.setBorder(new EmptyBorder(0, 6, 3, 6));
		addTab(tabs, VIEW_TRIP, "Trip");
		addTab(tabs, VIEW_QUEST_LIST, "Quests");
		addTab(tabs, VIEW_REWARDS, "Rewards");
		JPanel masthead = new JPanel(new BorderLayout());
		masthead.add(heading, BorderLayout.NORTH);
		masthead.add(tabs, BorderLayout.SOUTH);
		add(masthead, BorderLayout.NORTH);

		questListMessage = JGenerator.makeJTextArea("Sign in to see available quests");
		questListMessage.setForeground(JusticiarTheme.MUTED);

		/* Search bar */
		searchBar.setIcon(IconTextField.Icon.SEARCH);
		searchBar.setPreferredSize(new Dimension(PluginPanel.PANEL_WIDTH - 20, 30));
		searchBar.setBackground(JusticiarTheme.SURFACE);
		searchBar.setHoverBackgroundColor(JusticiarTheme.HEADER);
		searchBar.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				onSearchBarChanged();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				onSearchBarChanged();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				onSearchBarChanged();
			}
		});

		searchQuestsPanel = new JPanel();
		searchQuestsPanel.setBackground(JusticiarTheme.BASE);
		searchQuestsPanel.setLayout(new BorderLayout(0, BORDER_OFFSET));
		searchBar.getAccessibleContext().setAccessibleName("Search quests");
		searchBar.setToolTipText("Search quests by name");
		JPanel searchControls = new JPanel(new BorderLayout());
		searchControls.add(searchBar, BorderLayout.CENTER);
		JToggleButton filters = new JToggleButton(filterIcon());
		JusticiarTheme.button(filters);
		filters.setPreferredSize(new Dimension(28, 28));
		filters.setToolTipText("Show or hide quest filters and ordering.");
		filters.getAccessibleContext().setAccessibleName("Quest filters and ordering");
		filters.addItemListener(event -> allDropdownSections.setVisible(filters.isSelected()));
		searchControls.add(filters, BorderLayout.EAST);
		searchQuestsPanel.add(searchControls, BorderLayout.NORTH);
		JPanel catalogueStatus = JusticiarTheme.column();
		catalogueStatus.add(catalogueProgress);
		catalogueStatus.add(questListMessage);
		searchQuestsPanel.add(catalogueStatus, BorderLayout.SOUTH);

		questListPanel.setBackground(JusticiarTheme.BASE);
		questListPanel.setBorder(new EmptyBorder(6, 6, 0, 6));
		questListPanel.setLayout(new BoxLayout(questListPanel, BoxLayout.Y_AXIS));
		questListPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
		showMatchingQuests("");

		// Filters
		filterDropdown = makeNewDropdown(QuestHelperConfig.QuestFilter.displayFilters(), "filterListBy");
		JPanel filtersPanel = makeDropdownPanel(filterDropdown, "Filters");
		filtersPanel.setPreferredSize(new Dimension(PANEL_WIDTH, DROPDOWN_HEIGHT));

		difficultyDropdown = makeNewDropdown(Arrays.stream(QuestDetails.Difficulty.values())
			.filter(difficulty -> difficulty.displaySelection() == difficulty)
			.toArray(QuestDetails.Difficulty[]::new), "questDifficulty");
		JPanel difficultyPanel = makeDropdownPanel(difficultyDropdown, "Difficulty");
		difficultyPanel.setPreferredSize(new Dimension(PANEL_WIDTH, DROPDOWN_HEIGHT));

		orderDropdown = makeNewDropdown(QuestHelperConfig.QuestOrdering.values(), "orderListBy");
		JPanel orderPanel = makeDropdownPanel(orderDropdown, "Ordering");
		orderPanel.setPreferredSize(new Dimension(PANEL_WIDTH, DROPDOWN_HEIGHT));

		JusticiarTheme.smoothText(completedQuestsToggle, 12);
		completedQuestsToggle.setIcon(checkIcon());
		completedQuestsToggle.setIconTextGap(6);
		completedQuestsToggle.setOpaque(false);
		completedQuestsToggle.setForeground(Color.WHITE);
		completedQuestsToggle.setBorder(new EmptyBorder(0, 0, 0, 0));
		completedQuestsToggle.setToolTipText("Include quests you have already finished in the list.");
		completedQuestsToggle.setSelected(questHelperPlugin.getConfig().showCompletedQuests());
		completedQuestsToggle.addActionListener(event -> configManager.setConfiguration(
			QuestHelperConfig.QUEST_HELPER_GROUP, "showCompletedQuests", completedQuestsToggle.isSelected()));
		JPanel completedPanel = new JPanel(new BorderLayout());
		completedPanel.setBorder(new EmptyBorder(0, 0, BORDER_OFFSET, 0));
		completedPanel.add(completedQuestsToggle, BorderLayout.CENTER);

		// Skill filtering
		SkillFilterPanel skillFilterPanel = new SkillFilterPanel(questHelperPlugin.skillIconManager, questHelperPlugin.getConfigManager());
		skillFilterPanel.setVisible(false);

		JLabel filterName = JusticiarTheme.smoothText(JGenerator.makeJLabel("Skill filtering"), 12);
		filterName.setForeground(Color.WHITE);
		JusticiarTheme.smoothText(skillExpandButton, 12);
		skillExpandButton.setForeground(JusticiarTheme.MUTED);
		skillExpandButton.setIcon(COLLAPSED_ICON);
		skillExpandButton.setHorizontalTextPosition(SwingConstants.LEFT);
		skillExpandButton.setIconTextGap(10);
		skillExpandButton.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent mouseEvent)
			{
				skillFilterPanel.setVisible(!skillFilterPanel.isVisible());
				if (skillFilterPanel.isVisible())
				{
					skillExpandButton.setIcon(EXPANDED_ICON);
				}
				else
				{
					skillExpandButton.setIcon(COLLAPSED_ICON);
				}
			}
		});

		JPanel skillExpandBar = new JPanel();
		skillExpandBar.setLayout(new BorderLayout());
		skillExpandBar.setToolTipText("Choose skills to hide quests which would require them or reward experience in them, or to only show quests which reward experience in them");
		skillExpandBar.add(filterName, BorderLayout.CENTER);
		skillExpandBar.add(skillExpandButton, BorderLayout.EAST);

		JPanel skillsFilterPanel = new JPanel();
		skillsFilterPanel.setLayout(new BorderLayout());
		skillsFilterPanel.setBorder(new EmptyBorder(0, 0, BORDER_OFFSET, 0));
		skillsFilterPanel.setMinimumSize(new Dimension(PANEL_WIDTH, 0));
		skillsFilterPanel.add(skillExpandBar, BorderLayout.CENTER);
		skillsFilterPanel.add(skillFilterPanel, BorderLayout.SOUTH);
		skillExpandBar.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent mouseEvent)
			{
				skillFilterPanel.setVisible(!skillFilterPanel.isVisible());
				if (skillFilterPanel.isVisible())
				{
					skillExpandButton.setIcon(EXPANDED_ICON);
				}
				else
				{
					skillExpandButton.setIcon(COLLAPSED_ICON);
				}
			}
		});

		// Region filtering
		JButton regionExpandButton = new JButton();
		JusticiarTheme.smoothText(regionExpandButton, 12);
		regionExpandButton.setForeground(JusticiarTheme.MUTED);
		regionExpandButton.setIcon(COLLAPSED_ICON);
		regionExpandButton.setHorizontalTextPosition(SwingConstants.LEFT);
		regionExpandButton.setIconTextGap(10);

		regionFilterPanel = new RegionFilterPanel(questHelperPlugin.spriteManager, () -> {
			questHelperPlugin.getClientThread().invokeLater(questManager::updateQuestList);
			int count = regionFilterPanel.getSelectedCount();
			regionExpandButton.setText(count > 0 ? String.format("%d active", count) : "");
		});
		regionFilterPanel.setVisible(false);

		JLabel regionFilterName = JusticiarTheme.smoothText(JGenerator.makeJLabel("Region filtering"), 12);
		regionFilterName.setForeground(Color.WHITE);
		questHelperPlugin.spriteManager.getSpriteAsync(2214, 0, sprite -> {
			if (sprite != null)
			{
				SwingUtilities.invokeLater(() -> regionFilterName.setIcon(new ImageIcon(sprite)));
			}
		});

		JPanel regionExpandBar = new JPanel();
		regionExpandBar.setLayout(new BorderLayout());
		regionExpandBar.setToolTipText("Choose league regions to filter quests by");
		regionExpandBar.add(regionFilterName, BorderLayout.CENTER);
		regionExpandBar.add(regionExpandButton, BorderLayout.EAST);

		MouseAdapter regionExpandListener = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent mouseEvent)
			{
				regionFilterPanel.setVisible(!regionFilterPanel.isVisible());
				regionExpandButton.setIcon(regionFilterPanel.isVisible() ? EXPANDED_ICON : COLLAPSED_ICON);
			}
		};
		regionExpandButton.addMouseListener(regionExpandListener);
		regionExpandBar.addMouseListener(regionExpandListener);

		regionsFilterSection = new JPanel();
		regionsFilterSection.setLayout(new BorderLayout());
		regionsFilterSection.setMinimumSize(new Dimension(PANEL_WIDTH, 0));
		regionsFilterSection.add(regionExpandBar, BorderLayout.CENTER);
		regionsFilterSection.add(regionFilterPanel, BorderLayout.SOUTH);

		// Filter dropdown + search
		allDropdownSections.setLayout(new BoxLayout(allDropdownSections, BoxLayout.Y_AXIS));
		allDropdownSections.setBorder(new EmptyBorder(BORDER_OFFSET, BORDER_OFFSET, 0, BORDER_OFFSET));
		allDropdownSections.add(filtersPanel);
		allDropdownSections.add(difficultyPanel);
		allDropdownSections.add(orderPanel);
		allDropdownSections.add(completedPanel);
		allDropdownSections.add(skillsFilterPanel);
		allDropdownSections.add(regionsFilterSection);

		// Set initial visibility based on config and current world type
		updateRegionFilterVisibility(questHelperPlugin.getClient().getWorldType().contains(WorldType.SEASONAL));

		filterStackPanel.setLayout(new BoxLayout(filterStackPanel, BoxLayout.Y_AXIS));
		filterStackPanel.setOpaque(false);
		allDropdownSections.setVisible(false);
		filterStackPanel.add(allDropdownSections);

		searchQuestsPanel.add(filterStackPanel, BorderLayout.CENTER);

		// Wrapper
		questListWrapper.setLayout(new BorderLayout());
		questCatalogue.setBackground(JusticiarTheme.BASE);
		questCatalogue.setBorder(new EmptyBorder(0, 6, 0, 6));
		questCatalogue.add(searchQuestsPanel, BorderLayout.NORTH);
		questListWrapper.add(questCatalogue, BorderLayout.NORTH);
		questListWrapper.add(questListPanel, BorderLayout.CENTER);

		scrollableContainer = new JScrollPane(viewportContent);
		scrollableContainer.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);


		scrollableContainer.setBorder(BorderFactory.createEmptyBorder());
		JusticiarTheme.styleScrollbar(scrollableContainer.getVerticalScrollBar());
		scrollableContainer.getVerticalScrollBar().setUnitIncrement(20);
		scrollableContainer.getViewport().setBackground(JusticiarTheme.BASE);
		add(scrollableContainer, BorderLayout.CENTER);

		questOverviewPanel = new QuestOverviewPanel(questHelperPlugin, questManager);
		questOverviewPanel.onCloseView(() -> {
			if (VIEW_GUIDE.equals(activeView)) showView(VIEW_QUEST_LIST);
			else tripPanel.collapseGuide();
		});
		JButton allQuests = JusticiarTheme.button("‹ All quests");
		allQuests.setToolTipText("Return to the catalogue while this guide stays active.");
		allQuests.setHorizontalAlignment(SwingConstants.LEFT);
		allQuests.addActionListener(event -> showView(VIEW_QUEST_LIST));
		JButton resume = JusticiarTheme.button("Resume trip");
		resume.setToolTipText("Resume the planned route from your current progress.");
		resume.addActionListener(event -> {
			tripPanel.resumeTrip();
			showView(VIEW_TRIP);
		});
		focusedGuide.setBackground(JusticiarTheme.BASE);
		focusedGuide.setBorder(new EmptyBorder(6, 6, 6, 6));
		focusedGuide.add(allQuests, BorderLayout.NORTH);
		JPanel guideFooter = JusticiarTheme.column();
		resume.setAlignmentX(Component.LEFT_ALIGNMENT);
		resume.setMaximumSize(new Dimension(Integer.MAX_VALUE, resume.getPreferredSize().height));
		guideFooter.add(resume);
		focusedGuide.add(guideFooter, BorderLayout.SOUTH);
		viewportContent.add(focusedGuide, VIEW_GUIDE);
		viewportContent.add(questListWrapper, VIEW_QUEST_LIST);
		viewportContent.add(assistLevelPanel, VIEW_SETTINGS);

		if (questHelperPlugin.isDeveloperMode())
		{
			// A debugging override for the open guide. Players never see it.
			stateDropdown.setFocusable(false);
			stateDropdown.setToolTipText("Developer mode only. Preview the guide at an internal quest progress value. Choose none to follow live progress.");
			stateDropdown.addItemListener((ev) -> {
				if (ev.getStateChange() == ItemEvent.SELECTED)
				{
					var currentQuest = questHelperPlugin.getSelectedQuest();
					if (currentQuest instanceof BasicQuestHelper)
					{
						BasicQuestHelper basicQuest = (BasicQuestHelper) currentQuest;
						String selectedItem = (String) stateDropdown.getSelectedItem();
						if ("none".equals(selectedItem))
						{
							basicQuest.setSelectedStateOverride(null);
						}
						else if (selectedItem != null)
						{
							try
							{
								Integer stateValue = Integer.parseInt(selectedItem);
								basicQuest.setSelectedStateOverride(stateValue);
							}
							catch (NumberFormatException ignored) {}
						}
					}
				}
			});

			// Create a panel with label for the state dropdown
			statePanel = makeDropdownPanel(stateDropdown, "Debug progress");
			statePanel.setPreferredSize(new Dimension(PANEL_WIDTH, DROPDOWN_HEIGHT));
			statePanel.setVisible(false);
			statePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
			guideFooter.add(statePanel, 0);
		}

		refreshSkillFiltering();
		JusticiarTheme.styleSurfaces(this);
	}

	private static javax.swing.Icon filterIcon()
	{
		return new javax.swing.Icon()
		{
			@Override public int getIconWidth() { return 14; }
			@Override public int getIconHeight() { return 14; }

			@Override
			public void paintIcon(Component component, Graphics graphics, int x, int y)
			{
				Graphics2D g = (Graphics2D) graphics.create(x, y, 14, 14);
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.setColor(JusticiarTheme.TEXT);
				g.drawPolygon(new int[]{1, 12, 8, 8, 5, 5}, new int[]{2, 2, 7, 11, 12, 7}, 6);
				g.dispose();
			}
		};
	}

	private static javax.swing.Icon checkIcon()
	{
		return new javax.swing.Icon()
		{
			@Override public int getIconWidth() { return 14; }
			@Override public int getIconHeight() { return 14; }

			@Override
			public void paintIcon(Component component, Graphics graphics, int x, int y)
			{
				Graphics2D g = (Graphics2D) graphics.create(x, y, 14, 14);
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.setColor(JusticiarTheme.BASE);
				g.fillRect(0, 0, 13, 13);
				g.setColor(JusticiarTheme.SILVER);
				g.drawRect(0, 0, 13, 13);
				if (((AbstractButton) component).isSelected())
				{
					g.setColor(JusticiarTheme.GOLD);
					g.setStroke(new BasicStroke(2));
					g.drawPolyline(new int[]{3, 6, 11}, new int[]{7, 10, 4}, 3);
				}
				g.dispose();
			}
		};
	}

	private static javax.swing.Icon moreIcon()
	{
		return new javax.swing.Icon()
		{
			@Override public int getIconWidth() { return 14; }
			@Override public int getIconHeight() { return 14; }

			@Override
			public void paintIcon(Component component, Graphics graphics, int x, int y)
			{
				Graphics2D g = (Graphics2D) graphics.create(x, y, 14, 14);
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.setColor(JusticiarTheme.TEXT);
				for (int dot = 0; dot < 3; dot++)
				{
					g.fillOval(1 + dot * 5, 6, 3, 3);
				}
				g.dispose();
			}
		};
	}

	private static JTextArea aboutText()
	{
		JTextArea text = JusticiarTheme.smoothText(new JTextArea(
			"QuestWeaver combines a live Quest Cape route with quest guides.\n\n"
				+ "The guide engine and inherited quest content build on Quest Helper\n"
				+ "by Zoinkwiz and its contributors, under the BSD 2-Clause licence."), 13);
		text.setEditable(false);
		text.setOpaque(false);
		return text;
	}

	@Override
	public void paint(Graphics graphics)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		try
		{
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			super.paint(g);
		}
		finally
		{
			g.dispose();
		}
	}

	private void addTab(JPanel tabs, String view, String name)
	{
		JToggleButton tab = new JToggleButton(name);
		JusticiarTheme.button(tab);
		tab.setToolTipText(VIEW_TRIP.equals(view) ? "See the current trip, packing and itinerary."
			: VIEW_REWARDS.equals(view) ? "See where to use quest XP and which skills the quest cape still needs."
			: "Browse quests or return to the active guide.");
		tab.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(JusticiarTheme.STEEL),
			new EmptyBorder(4, 2, 4, 2)));
		tab.addActionListener(event -> {
			if (VIEW_REWARDS.equals(view)) tripPanel.acknowledgeRewards();
			showView(VIEW_QUEST_LIST.equals(view) && questOverviewPanel.getParent() == focusedGuide ? VIEW_GUIDE : view);
		});
		navigation.put(view, tab);
		tabs.add(tab);
	}

	private void pulseRewards(boolean unseen)
	{
		if (unseen == rewardPulse.isRunning()) return;
		if (unseen)
		{
			rewardPulseStart = System.nanoTime();
			rewardPulse.start();
			// Child controls consume their own clicks, so watch the whole view until the player responds.
			Toolkit.getDefaultToolkit().addAWTEventListener(rewardActivity,
				AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_WHEEL_EVENT_MASK);
		}
		else
		{
			rewardPulse.stop();
			Toolkit.getDefaultToolkit().removeAWTEventListener(rewardActivity);
			paintRewardsTab(0);
		}
	}

	private void paintRewardPulse()
	{
		double seconds = (System.nanoTime() - rewardPulseStart) / 1e9;
		paintRewardsTab(0.25 * (1 - Math.cos(seconds * Math.PI)));
	}

	private void paintRewardsTab(double glow)
	{
		JToggleButton tab = navigation.get(VIEW_REWARDS);
		Color base = tab.isSelected() ? JusticiarTheme.SELECTED : JusticiarTheme.HEADER;
		Color gold = JusticiarTheme.GOLD;
		tab.setBackground(new Color((int) (base.getRed() + (gold.getRed() - base.getRed()) * glow),
			(int) (base.getGreen() + (gold.getGreen() - base.getGreen()) * glow),
			(int) (base.getBlue() + (gold.getBlue() - base.getBlue()) * glow)));
	}

	private void noticeRewardActivity(AWTEvent event)
	{
		if ((event.getID() == MouseEvent.MOUSE_PRESSED || event.getID() == MouseEvent.MOUSE_WHEEL)
			&& VIEW_REWARDS.equals(activeView) && event.getSource() instanceof Component
			&& SwingUtilities.isDescendingFrom((Component) event.getSource(), scrollableContainer))
		{
			tripPanel.acknowledgeRewards();
		}
	}

	private static void addLink(JPopupMenu menu, String text, String url)
	{
		JMenuItem item = JusticiarTheme.smoothText(new JMenuItem(text), 13);
		item.addActionListener(event -> LinkBrowser.browse(url));
		menu.add(item);
	}

	private void onSearchBarChanged()
	{
		showMatchingQuests(searchBar.getText());
	}

	private JComboBox<Enum> makeNewDropdown(Enum[] values, String key)
	{
		JComboBox<Enum> dropdown = new JComboBox<>(values);
		dropdown.setFocusable(false);
		dropdown.setForeground(Color.WHITE);
		dropdown.setRenderer(new DropdownRenderer());
		dropdown.addItemListener(e ->
		{
			if (e.getStateChange() == ItemEvent.SELECTED)
			{
				Enum source = (Enum) e.getItem();
				questHelperPlugin.getConfigManager().setConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP, key,
					source);
			}
		});

		return dropdown;
	}

	private JPanel makeDropdownPanel(JComboBox<?> dropdown, String name)
	{
		// Filters
		JusticiarTheme.smoothText(dropdown, 12);
		JTextArea filterName = JusticiarTheme.smoothText(JGenerator.makeJTextArea(name), 12);
		filterName.setForeground(Color.WHITE);

		JPanel filtersPanel = new JPanel();
		filtersPanel.setLayout(new BorderLayout());
		filtersPanel.setBorder(new EmptyBorder(0, 0, BORDER_OFFSET, 0));
		filtersPanel.setMinimumSize(new Dimension(PANEL_WIDTH, BORDER_OFFSET));
		filtersPanel.add(filterName, BorderLayout.CENTER);
		filtersPanel.add(dropdown, BorderLayout.EAST);

		return filtersPanel;
	}

	private void showMatchingQuests(String text)
	{
		questListPanel.removeAll();

		if (text == null || text.isEmpty())
		{
			questSelectPanels.forEach(this::addCatalogueRow);
		}
		else
		{
			final String[] searchTerms = text.toLowerCase(Locale.ROOT).strip().split("\\s+");
			questSelectPanels.forEach(listItem ->
			{
				if (Text.matchesSearchTerms(Arrays.asList(searchTerms), listItem.getKeywords()))
				{
					addCatalogueRow(listItem);
				}
			});
		}
		boolean empty = questListPanel.getComponentCount() == 0;
		questListMessage.setText(lastLoggedOut ? "Sign in to see available quests"
			: completedQuestsToggle.isSelected() ? "No quests match your search and filters."
			: "No quests match your search and filters. Completed quests are hidden. You can show them from the filters.");
		questListMessage.setVisible(empty);
		revalidate();
		repaint();
	}

	private void addCatalogueRow(QuestSelectPanel row)
	{
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		questListPanel.add(row);
		questListPanel.add(Box.createVerticalStrut(4));
	}

	public void refresh(List<QuestHelper> questHelpers, boolean loggedOut,
						Map<QuestHelperQuest, QuestState> completedQuests, QuestHelperConfig.QuestFilter... questFilters)
	{
		completedQuestsToggle.setSelected(questHelperPlugin.getConfig().showCompletedQuests());
		var filter = questHelperPlugin.getConfig().filterListBy();
		var difficulty = questHelperPlugin.getConfig().difficulty();
		filterDropdown.setSelectedItem(filter.displaySelection());
		difficultyDropdown.setSelectedItem(difficulty.displaySelection());
		orderDropdown.setSelectedItem(questHelperPlugin.getConfig().orderListBy());
		var sections = List.of(questFilters);
		if (lastLoggedOut == loggedOut && lastCatalogue.equals(questHelpers)
			&& lastStates.equals(completedQuests) && lastSections.equals(sections))
		{
			return;
		}
		lastLoggedOut = loggedOut;
		lastCatalogue = List.copyOf(questHelpers);
		lastStates = Map.copyOf(completedQuests);
		lastSections = sections;
		long finished = completedQuests.entrySet().stream()
			.filter(entry -> entry.getValue() == QuestState.FINISHED
				&& (entry.getKey().getQuestType() == QuestDetails.Type.F2P || entry.getKey().getQuestType() == QuestDetails.Type.P2P))
			.count();
		catalogueProgress.setText(loggedOut ? "" : finished + (finished == 1 ? " quest" : " quests") + " complete");
		questListPanel.removeAll();
		questSelectPanels.clear();

		if (questFilters.length > 0)
		{
			for (QuestHelperConfig.QuestFilter questFilter : questFilters)
			{
				List<QuestHelper> filterList = questHelpers.stream()
					.filter(questFilter)
					.collect(Collectors.toList());

				if (!filterList.isEmpty())
				{
					questSelectPanels.add(new QuestSelectPanel(questFilter.getDisplayName()));
				}
				for (QuestHelper questHelper : filterList)
				{
					QuestState questState = completedQuests.getOrDefault(questHelper.getQuest(), QuestState.NOT_STARTED);
					questSelectPanels.add(new QuestSelectPanel(questHelperPlugin, this, questHelper, questState, questFilter != QuestHelperConfig.QuestFilter.MINIQUEST));
				}
			}
		}
		else
		{
			for (QuestHelper questHelper : questHelpers)
			{
				QuestState questState = completedQuests.getOrDefault(questHelper.getQuest(), QuestState.NOT_STARTED);
				questSelectPanels.add(new QuestSelectPanel(questHelperPlugin, this, questHelper, questState, true));
			}
		}

		showMatchingQuests(searchBar.getText() != null ? searchBar.getText() : "");
	}


	public void addQuest(QuestHelper quest, boolean isActive)
	{
		questOverviewPanel.addQuest(quest, isActive);
		JusticiarTheme.styleSurfaces(questOverviewPanel);
		tripPanel.showGuide(true);
		updateStateDropdown(quest);
		questActive = true;

		repaint();
		revalidate();
	}

	public void updateStepsTexts()
	{
		questOverviewPanel.updateStepsTexts();
	}

	public void focusManualGuide()
	{
		tripPanel.showGuide(false);
		focusedGuide.add(questOverviewPanel, BorderLayout.CENTER);
		scrollPositions.remove(VIEW_GUIDE);
		showView(VIEW_GUIDE);
	}

	public void updateHighlight(Client client, QuestStep newStep)
	{
		questOverviewPanel.updateHighlight(client, newStep);
	}

	public void updateLocks()
	{
		questOverviewPanel.updateLocks();
	}

	public void removeQuest()
	{
		questActive = false;
		questOverviewPanel.removeQuest();
		if (questOverviewPanel.getParent() == focusedGuide)
		{
			tripPanel.mountGuide(questOverviewPanel);
			if (VIEW_GUIDE.equals(activeView)) showView(VIEW_QUEST_LIST);
			if (VIEW_GUIDE.equals(returnFromSettings)) returnFromSettings = VIEW_QUEST_LIST;
		}
		tripPanel.showGuide(false);
		updateStateDropdown(null);

		repaint();
		revalidate();
	}

	private boolean settingsPanelActive()
	{
		return VIEW_SETTINGS.equals(activeView);
	}

	private void activateSettings()
	{
		if (!settingsPanelActive())
		{
			returnFromSettings = activeView;
		}
		showView(VIEW_SETTINGS);
	}

	private void deactivateSettings()
	{
		if (settingsPanelActive())
		{
			showView(returnFromSettings);
		}
	}

	private void showView(String viewName)
	{
		String selectedTab = VIEW_GUIDE.equals(viewName) ? VIEW_QUEST_LIST : viewName;
		navigation.forEach((view, button) -> button.setSelected(view.equals(selectedTab)));
		if (viewName.equals(activeView))
		{
			return;
		}

		scrollPositions.put(activeView, scrollableContainer.getVerticalScrollBar().getValue());
		viewportLayout.show(viewportContent, viewName);
		activeView = viewName;
		int revision = ++navigationRevision;
		SwingUtilities.invokeLater(() -> {
			if (revision == navigationRevision)
			{
				scrollableContainer.getVerticalScrollBar().setValue(scrollPositions.getOrDefault(viewName, 0));
			}
		});
	}

	private void updateStateDropdown(QuestHelper questHelper)
	{
		if (!questHelperPlugin.isDeveloperMode()) return;

		ItemListener[] listeners = stateDropdown.getItemListeners();
		for (ItemListener listener : listeners)
		{
			stateDropdown.removeItemListener(listener);
		}

		stateDropdown.removeAllItems();

		if (questHelper instanceof BasicQuestHelper)
		{
			BasicQuestHelper basicQuest = (BasicQuestHelper) questHelper;
			Map<Integer, QuestStep> steps = basicQuest.getStepList();

			if (steps != null && !steps.isEmpty())
			{
				stateDropdown.addItem("none");

				steps.keySet().stream()
					.sorted()
					.forEach(state -> stateDropdown.addItem(state.toString()));

				Integer currentOverride = basicQuest.getSelectedStateOverride();
				if (currentOverride != null)
				{
					stateDropdown.setSelectedItem(currentOverride.toString());
				}
				else
				{
					stateDropdown.setSelectedItem("none");
				}

				statePanel.setVisible(true);
			}
			else
			{
				statePanel.setVisible(false);
			}
		}
		else
		{
			statePanel.setVisible(false);
		}

		for (ItemListener listener : listeners)
		{
			stateDropdown.addItemListener(listener);
		}
	}

	public void setSelectedQuest(QuestHelper questHelper)
	{
		if (questHelperPlugin.getClient().getGameState() != GameState.LOGGED_IN || questHelper == null)
		{
			deactivateSettings();
			return;
		}

		if ("true".equals(configManager.getConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, "selected-assist-level")))
		{
			showView(VIEW_TRIP);
			questManager.startUpQuest(questHelper, true);
		}
		else
		{
			assistLevelPanel.rebuild(questHelper, configManager, this);
			JusticiarTheme.styleSurfaces(assistLevelPanel);
			activateSettings();
		}
	}

	public void updateItemRequirements(Client client)
	{
		questOverviewPanel.updateRequirements(client);
	}

	/**
	 * Refreshes the label showing the active skill filters
	 */
	public void refreshSkillFiltering()
	{
		var numFilteredSkills = 0;
		for (var skill : Skill.values())
		{
			var isFiltered = "true".equals(configManager.getConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, SkillFiltering.CONFIG_KEY_PREFIX + skill.getName()))
				|| "true".equals(configManager.getConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, RewardFiltering.CONFIG_KEY_PREFIX + skill.getName()));
			if (isFiltered)
			{
				numFilteredSkills += 1;
			}
		}

		String count = numFilteredSkills == 0 ? "" : numFilteredSkills + " active";
		JusticiarTheme.onEdt(() -> skillExpandButton.setText(count));
	}

	/**
	 * Updates visibility of the region filter section based on config and world type.
	 */
	public void updateRegionFilterVisibility(boolean isLeagueWorld)
	{
		QuestHelperConfig.RegionFilterVisibility visibility = questHelperPlugin.getConfig().regionFilterVisibility();
		boolean shouldShow;
		switch (visibility)
		{
			case SHOW:
				shouldShow = true;
				break;
			case HIDE:
				shouldShow = false;
				break;
			case AUTO:
			default:
				shouldShow = isLeagueWorld;
				break;
		}
		JusticiarTheme.onEdt(() -> {
			regionsFilterSection.setVisible(shouldShow);
			if (!shouldShow)
			{
				regionFilterPanel.clearSelection();
			}
		});
	}
}
