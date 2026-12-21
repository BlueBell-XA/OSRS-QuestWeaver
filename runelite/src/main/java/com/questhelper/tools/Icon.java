/*
 *
 *  * Copyright (c) 2021, Senmori
 *  * All rights reserved.
 *  *
 *  * Redistribution and use in source and binary forms, with or without
 *  * modification, are permitted provided that the following conditions are met:
 *  *
 *  * 1. Redistributions of source code must retain the above copyright notice, this
 *  *    list of conditions and the following disclaimer.
 *  * 2. Redistributions in binary form must reproduce the above copyright notice,
 *  *    this list of conditions and the following disclaimer in the documentation
 *  *    and/or other materials provided with the distribution.
 *  *
 *  * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 *  * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 *  * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 *  * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 *  * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 *  * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 *  * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 *  * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 *  * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 *  * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 *
 */

package com.questhelper.tools;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;

/** Draws QuestWeaver's control and guide icons without loading artwork. */
public enum Icon
{
	CLOSE(18, 18),
	COLLAPSED(12, 12),
	EXPANDED(12, 12),
	SETTINGS(16, 16),
	ICON_BACKGROUND(32, 32),
	INFO_ICON(15, 15),
	QUEST_ICON(20, 20),
	HCW_RESET(16, 16),
	DRAG(18, 12);

	private final BufferedImage image;

	Icon(int width, int height)
	{
		image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
	}

	static
	{
		for (Icon icon : values())
		{
			icon.draw();
		}
	}

	private void draw()
	{
		Graphics2D g = image.createGraphics();
		try
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setColor(new Color(0xE1EAF4));
			g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			switch (this)
			{
				case CLOSE:
					g.drawLine(5, 5, 13, 13);
					g.drawLine(5, 13, 13, 5);
					break;
				case COLLAPSED:
					g.drawPolyline(new int[]{4, 8, 4}, new int[]{2, 6, 10}, 3);
					break;
				case EXPANDED:
					g.drawPolyline(new int[]{2, 6, 10}, new int[]{4, 8, 4}, 3);
					break;
				case SETTINGS:
					g.drawLine(3, 4, 13, 4);
					g.drawLine(3, 8, 13, 8);
					g.drawLine(3, 12, 13, 12);
					g.drawLine(6, 2, 6, 6);
					g.drawLine(10, 6, 10, 10);
					g.drawLine(7, 10, 7, 14);
					break;
				case ICON_BACKGROUND:
					g.setColor(new Color(0xE9122033, true));
					g.fillRoundRect(1, 1, 30, 30, 6, 6);
					g.setColor(new Color(0xF3CA73));
					g.drawRoundRect(1, 1, 29, 29, 6, 6);
					break;
				case INFO_ICON:
					g.drawOval(1, 1, 12, 12);
					g.fillOval(6, 4, 2, 2);
					g.drawLine(7, 8, 7, 10);
					break;
				case QUEST_ICON:
					g.setColor(new Color(0xF3CA73));
					g.drawRoundRect(4, 2, 12, 15, 3, 3);
					g.drawLine(7, 7, 13, 7);
					g.drawLine(7, 11, 13, 11);
					break;
				case HCW_RESET:
					g.drawArc(3, 3, 10, 10, 130, 285);
					g.drawPolyline(new int[]{3, 3, 7}, new int[]{2, 6, 6}, 3);
					break;
				case DRAG:
					g.drawLine(4, 3, 14, 3);
					g.drawLine(4, 6, 14, 6);
					g.drawLine(4, 9, 14, 9);
					break;
			}
		}
		finally
		{
			g.dispose();
		}
	}

	public BufferedImage getImage()
	{
		return image;
	}

	public ImageIcon getIcon()
	{
		return new ImageIcon(image);
	}
}
