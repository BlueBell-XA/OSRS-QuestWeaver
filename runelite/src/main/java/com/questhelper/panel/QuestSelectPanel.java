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

import com.questhelper.QuestWeaverPlugin;
import com.questhelper.questhelpers.QuestDetails;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.requirements.Requirement;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import lombok.Getter;
import net.runelite.api.GameState;
import net.runelite.api.QuestState;

public class QuestSelectPanel extends JPanel
{
	@Getter
	private final List<String> keywords = new ArrayList<>();

	@Getter
	private final QuestHelper questHelper;

	public QuestSelectPanel(QuestWeaverPlugin plugin, QuestHelperPanel sidebar, QuestHelper questHelper,
		QuestState questState, boolean showMiniquestPrefix)
	{
		super(new BorderLayout(4, 0));
		this.questHelper = questHelper;
		keywords.addAll(questHelper.getQuest().getKeywords());

		String name = questHelper.getQuest().getName();
		if (questHelper.getQuest().getQuestType() == QuestDetails.Type.MINIQUEST && showMiniquestPrefix)
		{
			name = "MQ: " + name;
		}

		setBackground(SURFACE);
		setBorder(BorderFactory.createCompoundBorder(new LineBorder(STEEL, 1, true), new EmptyBorder(5, 6, 5, 6)));
		JPanel info = column();
		info.add(prose(name, TEXT, new Font(Font.DIALOG, Font.BOLD, 12)));
		String state = questState == QuestState.FINISHED ? "Complete"
			: questState == QuestState.IN_PROGRESS ? "In progress" : "Not started";
		JLabel status = label(state, questState == QuestState.FINISHED ? GREEN : questState == QuestState.IN_PROGRESS
			? GOLD : MUTED, false);
		info.add(status);
		add(info);

		JPanel controls = column();
		JButton start = button("Guide");
		start.setToolTipText("Start " + name + " guidance");
		start.addActionListener(event -> sidebar.setSelectedQuest(questHelper));
		controls.add(start);
		add(controls, BorderLayout.EAST);

		JPanel details = column();
		details.setVisible(false);
		add(details, BorderLayout.SOUTH);

		// Initialise and read only on demand. Browsing leaves the active in-game guide alone.
		JButton requirements = button("Requirements  ›");
		requirements.setToolTipText("Check this quest's skill, item and combat requirements.");
		info.add(requirements);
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
				if (plugin.getClient().getGameState() != GameState.LOGGED_IN)
				{
					SwingUtilities.invokeLater(() -> showRequirements(details, List.of("Sign in to read requirements.")));
					return;
				}
				questHelper.initializeRequirements();
				var lines = new ArrayList<String>();
				append(lines, questHelper.getGeneralRequirements());
				append(lines, questHelper.getItemRequirements());
				if (questHelper.getCombatRequirements() != null)
				{
					lines.addAll(questHelper.getCombatRequirements());
				}
				SwingUtilities.invokeLater(() -> showRequirements(details, lines));
			});
		});
	}

	private static void append(List<String> lines, List<? extends Requirement> requirements)
	{
		if (requirements != null)
		{
			lines.addAll(requirements.stream().filter(Objects::nonNull).map(Requirement::getDisplayText)
				.collect(Collectors.toList()));
		}
	}

	private static void showRequirements(JPanel details, List<String> lines)
	{
		details.removeAll();
		if (lines.isEmpty())
		{
			details.add(prose("No requirements listed by Quest Helper."));
		}
		else
		{
			lines.forEach(line -> details.add(prose("• " + line)));
		}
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
