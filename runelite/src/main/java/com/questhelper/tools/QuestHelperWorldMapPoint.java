/*
 * Copyright (c) 2018, Morgan Lewis <https://github.com/MESLewis>
 * Copyright (c) 2019, Trevor <https://github.com/Trevor159>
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
package com.questhelper.tools;

import com.questhelper.util.worldmap.WorldMapArea;
import com.questhelper.util.worldmap.WorldMapAreaChanged;
import com.questhelper.util.worldmap.WorldPointMapper;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import net.runelite.api.Point;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.worldmap.WorldMapPoint;

public class QuestHelperWorldMapPoint extends WorldMapPoint
{
	private static final Color MARKER = new Color(0xF3CA73);
	private static final Color OUTLINE = new Color(0x142238);
	private static final int DEGREES_PER_DIRECTION = 45;
	private static final BufferedImage[] ARROWS = drawArrows();

	private final BufferedImage questWorldImage;
	private final Point questWorldImagePoint;
	private final WorldMapArea worldMapArea;
	private BufferedImage activeQuestArrow = ARROWS[0];

	public QuestHelperWorldMapPoint(final WorldPoint worldPoint, BufferedImage image)
	{
		super(WorldPointMapper.getMapWorldPointFromRealWorldPoint(worldPoint).getWorldPoint(), null);
		worldMapArea = WorldPointMapper.getMapWorldPointFromRealWorldPoint(worldPoint).getWorldMapArea();
		questWorldImage = drawPin(image == null ? Icon.QUEST_ICON.getImage() : image);
		questWorldImagePoint = new Point(questWorldImage.getWidth() / 2, questWorldImage.getHeight());
		setName("QuestWeaver");
		setSnapToEdge(true);
		setJumpOnClick(true);
		setImage(questWorldImage);
		setImagePoint(questWorldImagePoint);
	}

	private static BufferedImage drawPin(BufferedImage questIcon)
	{
		var pin = new BufferedImage(34, 41, BufferedImage.TYPE_INT_ARGB);
		var g = pin.createGraphics();
		try
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			// The anchor remains below the quest image, at the point of the pin.
			var shape = new Polygon(new int[]{2, 32, 32, 17, 2}, new int[]{2, 2, 27, 39, 27}, 5);
			g.setColor(OUTLINE);
			g.fill(shape);
			g.setColor(MARKER);
			g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(shape);
			double scale = Math.min(1.0, 24.0 / Math.max(questIcon.getWidth(), questIcon.getHeight()));
			int width = Math.max(1, (int) Math.round(questIcon.getWidth() * scale));
			int height = Math.max(1, (int) Math.round(questIcon.getHeight() * scale));
			g.drawImage(questIcon, 17 - width / 2, 15 - height / 2, width, height, null);
		}
		finally
		{
			g.dispose();
		}
		return pin;
	}

	private static BufferedImage[] drawArrows()
	{
		var arrows = new BufferedImage[360 / DEGREES_PER_DIRECTION];
		var arrow = new Polygon(new int[]{-15, 2, 2, 17, 2, 2, -15}, new int[]{-4, -4, -11, 0, 11, 4, 4}, 7);
		for (int i = 0; i < arrows.length; i++)
		{
			arrows[i] = new BufferedImage(49, 49, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = arrows[i].createGraphics();
			try
			{
				g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
				g.translate(24, 24);
				// The overlay uses screen coordinates: zero points east, 90 points down.
				g.rotate(Math.toRadians(i * DEGREES_PER_DIRECTION));
				g.setColor(MARKER);
				g.fill(arrow);
				g.setColor(OUTLINE);
				g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g.draw(arrow);
			}
			finally
			{
				g.dispose();
			}
		}
		return arrows;
	}

	public void onWorldMapAreaChanged(WorldMapAreaChanged worldMapAreaChanged)
	{
		if (worldMapArea != null &&
			worldMapArea != WorldMapArea.ANY &&
			worldMapArea != worldMapAreaChanged.getWorldMapArea())
		{
			setImage(null);
		}
		else if (isCurrentlyEdgeSnapped())
		{
			onEdgeSnap();
		}
		else
		{
			onEdgeUnsnap();
		}
	}

	@Override
	public void onEdgeSnap()
	{
		setImage(activeQuestArrow);
		setImagePoint(null);
	}

	@Override
	public void onEdgeUnsnap()
	{
		setImage(questWorldImage);
		setImagePoint(questWorldImagePoint);
	}

	public void rotateArrow(int rotation)
	{
		if (rotation < 0 || rotation >= 360 || rotation % DEGREES_PER_DIRECTION != 0)
		{
			return;
		}
		BufferedImage newArrow = ARROWS[rotation / DEGREES_PER_DIRECTION];
		if (activeQuestArrow != newArrow)
		{
			activeQuestArrow = newArrow;
			if (isCurrentlyEdgeSnapped())
			{
				setImage(activeQuestArrow);
			}
		}
	}
}
