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
package com.questhelper.steps.choice;

import com.questhelper.QuestHelperConfig;
import lombok.Getter;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class WidgetChoiceStep
{
	protected final QuestHelperConfig config;

	@Getter
	private final String choice;

	private final Pattern pattern;

	protected List<String> excludedStrings;
	protected int excludedGroupId;
	protected int excludedChildId;

	private final int choiceById;

	@Getter
	protected final int groupId;
	protected final int childId;

	protected final int varbitId;
	protected final Map<Integer, String> varbitValueToAnswer;

	protected boolean shouldNumber = false;

	public WidgetChoiceStep(QuestHelperConfig config, String choice, int groupId, int childId)
	{
		this.config = config;
		this.choice = choice;
		this.choiceById = -1;
		this.groupId = groupId;
		this.childId = childId;
		this.pattern = null;
		this.varbitId = -1;
		this.varbitValueToAnswer = null;
	}

	public WidgetChoiceStep(QuestHelperConfig config, int groupId, int childId)
	{
		this.config = config;
		this.choice = null;
		this.choiceById = -1;
		this.groupId = groupId;
		this.childId = childId;
		this.pattern = null;
		this.varbitId = -1;
		this.varbitValueToAnswer = null;
	}

	public WidgetChoiceStep(QuestHelperConfig config, Pattern pattern, int groupId, int childId)
	{
		this.config = config;
		this.choice = null;
		this.choiceById = -1;
		this.groupId = groupId;
		this.childId = childId;
		this.pattern = pattern;
		this.varbitId = -1;
		this.varbitValueToAnswer = null;
	}

	public WidgetChoiceStep(QuestHelperConfig config, int choiceId, int groupId, int childId)
	{
		this.config = config;
		this.choice = null;
		this.choiceById = choiceId;
		this.groupId = groupId;
		this.childId = childId;
		this.pattern = null;
		this.varbitId = -1;
		this.varbitValueToAnswer = null;
	}

	public WidgetChoiceStep(QuestHelperConfig config, int choiceId, String choice, int groupId, int childId)
	{
		this.config = config;
		this.choice = choice;
		this.choiceById = choiceId;
		this.groupId = groupId;
		this.childId = childId;
		this.pattern = null;
		this.varbitId = -1;
		this.varbitValueToAnswer = null;
	}

	public WidgetChoiceStep(QuestHelperConfig config, int choiceId, Pattern pattern, int groupId, int childId)
	{
		this.config = config;
		this.choice = null;
		this.choiceById = choiceId;
		this.groupId = groupId;
		this.childId = childId;
		this.pattern = pattern;
		this.varbitId = -1;
		this.varbitValueToAnswer = null;
	}

	public WidgetChoiceStep(QuestHelperConfig config, int groupId, int childId, int varbitId, Map<Integer, String> varbitValueToAnswer)
	{
		this.config = config;
		this.choice = null;
		this.choiceById = -1;
		this.groupId = groupId;
		this.childId = childId;
		this.pattern = null;
		this.varbitId = varbitId;
		this.varbitValueToAnswer = varbitValueToAnswer;
	}

	public void addExclusion(int excludedGroupId, int excludedChildId, String excludedString)
	{
		this.excludedStrings = Collections.singletonList(excludedString);
		this.excludedGroupId = excludedGroupId;
		this.excludedChildId = excludedChildId;
	}

	public void addExclusions(int excludedGroupId, int excludedChildId, String... excludedStrings)
	{
		this.excludedStrings = Arrays.asList(excludedStrings);
		this.excludedGroupId = excludedGroupId;
		this.excludedChildId = excludedChildId;
	}

	public void renderChoice(Graphics2D graphics, Client client)
	{
		if (!config.showTextHighlight() || isExcluded(client))
		{
			return;
		}

		Widget parent = client.getWidget(groupId, childId);
		if (parent == null || parent.isHidden())
		{
			return;
		}
		if (highlightsContainer())
		{
			renderHint(graphics, parent, -1);
			return;
		}

		// Resolve the visible choice again each frame. A dialogue can replace its child widgets
		// without reopening the interface, and the guide must not keep painting an old choice.
		String target = varbitValueToAnswer == null ? choice : varbitValueToAnswer.get(client.getVarbitValue(varbitId));
		if (!renderMatch(graphics, parent.getChildren(), target))
		{
			renderMatch(graphics, parent.getNestedChildren(), target);
		}
	}

	private boolean isExcluded(Client client)
	{
		if (excludedStrings == null)
		{
			return false;
		}
		Widget exclusion = client.getWidget(excludedGroupId, excludedChildId);
		if (exclusion == null || exclusion.isHidden() || exclusion.getChildren() == null)
		{
			return false;
		}
		for (Widget child : exclusion.getChildren())
		{
			if (child == null || child.isHidden() || child.getText() == null)
			{
				continue;
			}
			for (String text : excludedStrings)
			{
				if (child.getText().contains(text))
				{
					return true;
				}
			}
		}
		return false;
	}

	private boolean renderMatch(Graphics2D graphics, Widget[] children, String target)
	{
		if (children == null || choiceById >= children.length)
		{
			return false;
		}
		if (choiceById >= 0)
		{
			Widget widget = children[choiceById];
			return matches(widget, target, true) && renderHint(graphics, widget, choiceById);
		}
		for (int index = 0; index < children.length; index++)
		{
			if (matches(children[index], target, false) && renderHint(graphics, children[index], index))
			{
				return true;
			}
		}
		return false;
	}

	private boolean matches(Widget widget, String target, boolean byIndex)
	{
		if (widget == null || widget.isHidden())
		{
			return false;
		}
		if (byIndex && target == null && pattern == null)
		{
			return true;
		}
		String text = widget.getText();
		return text != null && (text.equals(target) || pattern != null && pattern.matcher(text).find());
	}

	protected boolean highlightsContainer()
	{
		return false;
	}

	protected String hintText(int option)
	{
		return shouldNumber && option > 0 ? "[" + option + "]" : "";
	}

	private boolean renderHint(Graphics2D graphics, Widget widget, int option)
	{
		Rectangle bounds = widget.getBounds();
		if (bounds == null || bounds.isEmpty())
		{
			return false;
		}

		Graphics2D hint = (Graphics2D) graphics.create();
		try
		{
			Color colour = config.textHighlightColor();
			if (shouldNumber)
			{
				renderDialogueHint(hint, bounds, colour, hintText(option));
				return true;
			}
			hint.setColor(colour);
			hint.drawRect(bounds.x, bounds.y, bounds.width - 1, bounds.height - 1);
			String label = hintText(option);
			if (!label.isEmpty())
			{
				FontMetrics font = hint.getFontMetrics();
				int width = font.stringWidth(label) + 8;
				int height = font.getHeight();
				Rectangle clip = hint.getClipBounds();
				int leftEdge = clip == null ? 0 : clip.x;
				int topEdge = clip == null ? 0 : clip.y;
				int x = bounds.x - width - 3;
				int y = bounds.y + (bounds.height - height) / 2;
				if (x < leftEdge)
				{
					x = bounds.x;
					y = bounds.y - height - 2;
					if (y < topEdge) return true;
				}
				hint.setColor(new Color(25, 22, 16, 235));
				hint.fillRect(x, y, width, height);
				hint.setColor(Color.WHITE);
				hint.drawString(label, x + 4, y + font.getAscent());
			}
			return true;
		}
		finally
		{
			hint.dispose();
		}
	}

	/** Highlight the matched answer and show its native key without editing the chat widget. */
	private static void renderDialogueHint(Graphics2D hint, Rectangle bounds, Color colour, String label)
	{
		hint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		hint.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), 42));
		hint.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 5, 5);
		hint.setColor(colour);
		hint.fillRoundRect(bounds.x, bounds.y + 1, 2, Math.max(1, bounds.height - 2), 2, 2);
		if (label.isEmpty()) return;

		hint.setFont(hint.getFont().deriveFont(Font.BOLD, 11f));
		FontMetrics font = hint.getFontMetrics();
		int width = font.stringWidth(label) + 6;
		Rectangle clip = hint.getClipBounds();
		int leftEdge = clip == null ? 0 : clip.x;
		int x = bounds.x - width - 4;
		if (x < leftEdge)
		{
			// The normal chat widget centres answers across the row. Use its left gutter if needed.
			x = bounds.x + 5;
		}
		int y = bounds.y + (bounds.height - font.getHeight()) / 2;
		hint.setColor(new Color(248, 246, 234));
		hint.drawString(label, x + 4, y + font.getAscent() + 1);
		hint.setColor(new Color(22, 39, 62));
		hint.drawString(label, x + 3, y + font.getAscent());
	}
}
