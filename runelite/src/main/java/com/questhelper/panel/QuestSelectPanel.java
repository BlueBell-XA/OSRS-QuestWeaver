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

import static com.questweaver.planner.JusticiarTheme.*;

import com.questhelper.QuestHelperConfig;
import com.questhelper.QuestWeaverPlugin;
import com.questhelper.questhelpers.QuestDetails;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.requirements.Requirement;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.QuestState;

public class QuestSelectPanel extends JPanel
{
	private static final Icon PLAY = new Icon()
	{
		@Override public int getIconWidth() { return 12; }
		@Override public int getIconHeight() { return 12; }

		@Override
		public void paintIcon(Component component, Graphics graphics, int x, int y)
		{
			Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(BLUE);
			g.fillPolygon(new int[]{x + 2, x + 11, x + 2}, new int[]{y + 1, y + 6, y + 11}, 3);
			g.dispose();
		}
	};

	@Getter
	private final List<String> keywords = new ArrayList<>();

	@Getter
	private final QuestHelper questHelper;

	public QuestSelectPanel(QuestWeaverPlugin plugin, QuestHelperPanel sidebar, QuestHelper questHelper,
		QuestState questState, boolean showMiniquestPrefix)
	{
		super(new BorderLayout(6, 2));
		this.questHelper = questHelper;
		keywords.addAll(questHelper.getQuest().getKeywords());

		String name = questHelper.getQuest().getName();
		if (questHelper.getQuest().getQuestType() == QuestDetails.Type.MINIQUEST && showMiniquestPrefix)
		{
			name = "MQ: " + name;
		}
		boolean finished = questState == QuestState.FINISHED;
		boolean started = questState == QuestState.IN_PROGRESS;

		setBackground(SURFACE);
		setBorder(BorderFactory.createCompoundBorder(new LineBorder(HEADER, 1, true),
			BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 3, 0, 0, finished ? GREEN : started ? GOLD : STEEL),
				new EmptyBorder(5, 7, 4, 5))));

		JPanel title = new JPanel(new GridBagLayout());
		title.setOpaque(false);
		GridBagConstraints centred = new GridBagConstraints();
		centred.weightx = 1;
		centred.fill = GridBagConstraints.HORIZONTAL;
		title.add(prose(name, TEXT, new Font(Font.DIALOG, Font.BOLD, 12)), centred);
		add(title);

		JButton start = button("");
		start.setIcon(PLAY);
		start.setBorder(new EmptyBorder(5, 6, 5, 6));
		start.setToolTipText((started ? "Continue " : finished ? "Open the guide for " : "Start ") + name);
		start.getAccessibleContext().setAccessibleName("Guide me through " + name);
		start.addActionListener(event -> sidebar.setSelectedQuest(questHelper));
		JPanel controls = new JPanel(new GridBagLayout());
		controls.setOpaque(false);
		controls.add(start);
		add(controls, BorderLayout.EAST);

		JPanel footer = column();
		JPanel summary = new JPanel(new BorderLayout(4, 0));
		summary.setOpaque(false);
		summary.setAlignmentX(Component.LEFT_ALIGNMENT);
		JLabel status = label(finished ? "Complete" : started ? "In progress" : "Not started",
			finished ? GREEN : started ? GOLD : MUTED, false);
		status.setFont(new Font(Font.DIALOG, Font.PLAIN, 11));
		summary.add(status, BorderLayout.WEST);
		JButton requirements = link("Requirements  ›");
		requirements.setToolTipText("Check this quest's skill, item and combat requirements.");
		summary.add(requirements, BorderLayout.EAST);
		footer.add(summary);
		JPanel details = column();
		details.setAlignmentX(Component.LEFT_ALIGNMENT);
		details.setVisible(false);
		footer.add(details);
		add(footer, BorderLayout.SOUTH);

		// Initialise and read only on demand. Browsing leaves the active in-game guide alone.
		requirements.addActionListener(event -> {
			boolean open = !details.isVisible();
			details.setVisible(open);
			requirements.setText(open ? "Requirements  ▾" : "Requirements  ›");
			if (!open)
			{
				return;
			}
			details.removeAll();
			details.add(prose("Reading requirements…"));
			plugin.getClientThread().invokeLater(() -> {
				Client client = plugin.getClient();
				if (client.getGameState() != GameState.LOGGED_IN)
				{
					SwingUtilities.invokeLater(() -> showRequirements(details,
						Map.of("", List.of(new Line("Sign in to read requirements.", MUTED)))));
					return;
				}
				questHelper.initializeRequirements();
				var groups = new LinkedHashMap<String, List<Line>>();
				groups.put("Skills and quests", lines(questHelper.getGeneralRequirements(), client, plugin.getConfig()));
				groups.put("Items", lines(questHelper.getItemRequirements(), client, plugin.getConfig()));
				var enemies = questHelper.getCombatRequirements();
				groups.put("Enemies to defeat", enemies == null ? List.of()
					: enemies.stream().map(enemy -> new Line(enemy, TEXT)).collect(Collectors.toList()));
				groups.values().removeIf(List::isEmpty);
				SwingUtilities.invokeLater(() -> showRequirements(details, groups));
			});
		});
	}

	@lombok.Value
	private static class Line
	{
		String text;
		Color colour;
	}

	/** Uses the same met and unmet colours as the open guide. */
	private static List<Line> lines(List<? extends Requirement> requirements, Client client, QuestHelperConfig config)
	{
		return requirements == null ? List.of() : requirements.stream().filter(Objects::nonNull)
			.filter(requirement -> requirement.shouldDisplayText(client))
			.map(requirement -> new Line(requirement.getDisplayText(), requirement.getColor(client, config)))
			.collect(Collectors.toList());
	}

	private static void showRequirements(JPanel details, Map<String, List<Line>> groups)
	{
		details.removeAll();
		if (groups.isEmpty())
		{
			details.add(prose("This quest has no listed requirements."));
		}
		groups.forEach((heading, lines) -> {
			if (!heading.isEmpty())
			{
				var title = prose(heading, MUTED, new Font(Font.DIALOG, Font.BOLD, 11));
				title.setBorder(new EmptyBorder(4, 0, 1, 0));
				details.add(title);
			}
			lines.forEach(line -> details.add(prose(line.getText(), line.getColour(), new Font(Font.DIALOG, Font.PLAIN, 12))));
		});
		details.revalidate();
		details.repaint();
	}

	public QuestSelectPanel(String text)
	{
		super(new BorderLayout());
		questHelper = null;
		setBackground(HEADER);
		setBorder(new EmptyBorder(4, 6, 4, 6));
		add(prose(text, TEXT, new Font(Font.DIALOG, Font.BOLD, 12)));
	}
}
