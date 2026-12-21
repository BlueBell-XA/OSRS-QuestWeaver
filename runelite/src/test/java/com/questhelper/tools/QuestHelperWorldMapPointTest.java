package com.questhelper.tools;

import java.awt.image.BufferedImage;
import net.runelite.api.Point;
import net.runelite.api.coords.WorldPoint;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuestHelperWorldMapPointTest
{
	@Test
	void edgeArrowsPointTowardsTheTargetAndRestoreTheAnchoredPin()
	{
		var questIcon = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
		questIcon.setRGB(10, 10, 0xFF00FF00);
		var marker = new QuestHelperWorldMapPoint(new WorldPoint(3200, 3200, 0), questIcon);
		var pin = marker.getImage();
		var anchor = new Point(pin.getWidth() / 2, pin.getHeight());
		assertEquals(anchor, marker.getImagePoint());
		assertEquals(0xFF00FF00, pin.getRGB(anchor.getX(), 15));
		assertTrue(marker.isSnapToEdge());
		assertTrue(marker.isJumpOnClick());

		marker.setCurrentlyEdgeSnapped(true);
		marker.onEdgeSnap();
		assertNull(marker.getImagePoint());
		for (int angle = 0; angle < 360; angle += 45)
		{
			marker.rotateArrow(angle);
			var arrow = marker.getImage();
			// Sample the wide arrowhead and the matching point outside its narrow tail.
			double radians = Math.toRadians(angle);
			assertTrue(opaque(arrow, radians, 5, 7), "Arrowhead at " + angle);
			assertFalse(opaque(arrow, radians, -5, 7), "Outside tail at " + angle);
		}

		marker.setCurrentlyEdgeSnapped(false);
		marker.onEdgeUnsnap();
		assertSame(pin, marker.getImage());
		assertEquals(anchor, marker.getImagePoint());
	}

	private static boolean opaque(BufferedImage arrow, double angle, int along, int across)
	{
		int x = arrow.getWidth() / 2 + (int) Math.round(along * Math.cos(angle) - across * Math.sin(angle));
		int y = arrow.getHeight() / 2 + (int) Math.round(along * Math.sin(angle) + across * Math.cos(angle));
		return (arrow.getRGB(x, y) >>> 24) > 127;
	}
}
