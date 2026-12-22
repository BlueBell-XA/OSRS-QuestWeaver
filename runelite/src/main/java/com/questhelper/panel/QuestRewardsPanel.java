/*
 * Copyright (c) 2021, Zoinkwiz
 * Copyright (c) 2024, pajlada <https://github.com/pajlada>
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

import com.questhelper.QuestWeaverPlugin;
import com.questhelper.rewards.ExperienceReward;
import com.questhelper.rewards.ItemReward;
import com.questhelper.rewards.QuestPointReward;
import com.questhelper.rewards.Reward;
import com.questhelper.rewards.RewardType;
import com.questweaver.planner.JusticiarTheme;
import net.runelite.api.gameval.ItemID;

import javax.annotation.Nullable;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Locale;

/** Quest rewards as one icon row each, with a divider between kinds of reward. */
public class QuestRewardsPanel extends JPanel
{
	private static final int ICON_SIZE = 18;
	private final JusticiarTheme.Sprites sprites = new JusticiarTheme.Sprites();

	public QuestRewardsPanel(QuestWeaverPlugin plugin)
	{
		setBackground(JusticiarTheme.SURFACE);
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(new EmptyBorder(JusticiarTheme.GAP, JusticiarTheme.GAP, JusticiarTheme.GAP, JusticiarTheme.GAP));
		sprites.use(plugin.getItemManager(), plugin.skillIconManager, plugin.spriteManager, this::repaint);
	}

	public void setRewards(@Nullable List<Reward> rewards)
	{
		removeAll();
		if (rewards == null || rewards.isEmpty())
		{
			showMessage("None");
			return;
		}

		RewardType previous = null;
		for (Reward reward : rewards)
		{
			boolean divided = previous != null && previous != reward.rewardType();
			previous = reward.rewardType();
			add(row(reward, divided));
		}
		revalidate();
		repaint();
	}

	public void hideRewards()
	{
		removeAll();
		showMessage("Hidden by the \"Hide quest rewards\" config");
	}

	private void showMessage(String text)
	{
		add(JusticiarTheme.prose(text, JusticiarTheme.MUTED, new Font(Font.DIALOG, Font.PLAIN, 12)));
		revalidate();
		repaint();
	}

	private JPanel row(Reward reward, boolean divided)
	{
		String text = reward.getDisplayText();
		JPanel row = new JPanel(new BorderLayout(JusticiarTheme.GAP, 0));
		row.setOpaque(false);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		var padding = new EmptyBorder(divided ? 5 : 2, 0, 2, 0);
		row.setBorder(divided ? BorderFactory.createCompoundBorder(new EmptyBorder(3, 0, 0, 0),
			BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, JusticiarTheme.STEEL), padding)) : padding);

		// Some guides split one choice over several lines, such as "Experience after the quest:" and "or".
		boolean connector = text.endsWith(":") || text.equals("or");
		JLabel icon = new JLabel(connector ? null : icon(reward));
		icon.setPreferredSize(new Dimension(ICON_SIZE, ICON_SIZE));
		icon.setHorizontalAlignment(SwingConstants.CENTER);
		JPanel iconColumn = new JPanel(new BorderLayout());
		iconColumn.setOpaque(false);
		iconColumn.add(icon, BorderLayout.NORTH);
		row.add(iconColumn, BorderLayout.WEST);

		boolean headline = reward instanceof QuestPointReward || reward instanceof ExperienceReward;
		var label = JusticiarTheme.prose(text, connector ? JusticiarTheme.MUTED : headline ? JusticiarTheme.GOLD : JusticiarTheme.TEXT,
			new Font(Font.DIALOG, headline ? Font.BOLD : Font.PLAIN, 12));
		label.setBorder(new EmptyBorder(1, 0, 1, 0));
		row.add(label);
		return row;
	}

	private javax.swing.Icon icon(Reward reward)
	{
		if (reward instanceof QuestPointReward) return sprites.quest();
		if (reward instanceof ExperienceReward) return sprites.skill(((ExperienceReward) reward).getSkill());
		if (reward instanceof ItemReward)
		{
			var item = (ItemReward) reward;
			return sprites.item(item.getItemID(), item.getQuantity(), ICON_SIZE);
		}
		String text = reward.getDisplayText().toLowerCase(Locale.ROOT);
		int itemId = text.contains("teleport") ? ItemID.LAWRUNE
			: text.contains("experience") || text.contains(" xp") ? ItemID.THOSF_REWARD_LAMP : ItemID.CRYSTAL_KEY;
		return sprites.item(itemId, 1, ICON_SIZE);
	}
}
