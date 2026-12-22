package com.questhelper.helpers.quests.betweenarock;

import com.questhelper.MockedTest;
import com.questhelper.questhelpers.QuestHelper;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PuzzleStepTest extends MockedTest
{
	@Test
	void thirdSelectorHintDrawsWithoutResizingTheGameWidget()
	{
		var helper = mock(QuestHelper.class);
		when(helper.getConfig()).thenReturn(questHelperConfig);
		when(questHelperConfig.targetOverlayColor()).thenReturn(Color.ORANGE);
		var step = new PuzzleStep(helper, null);
		injector.injectMembers(step);
		step.hideRequirements = true;
		var first = piece(240, 170, 1856);
		var second = piece(235, 170, 1860);
		var third = piece(220, 160, 1864);
		when(client.getWidget(InterfaceID.DWARF_ROCK_SCHEMATICS, 11)).thenReturn(first);
		when(client.getWidget(InterfaceID.DWARF_ROCK_SCHEMATICS, 6)).thenReturn(second);
		when(client.getWidget(InterfaceID.DWARF_ROCK_SCHEMATICS, 8)).thenReturn(third);
		var selector = mock(Widget.class);
		var originalBounds = new Rectangle(20, 25, 0, 0);
		when(selector.getBounds()).thenReturn(originalBounds);
		when(client.getWidget(InterfaceID.DwarfRockSchematicsControl.DR_SELECT3)).thenReturn(selector);
		step.startUp();

		var frame = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
		var graphics = frame.createGraphics();
		try
		{
			step.makeWidgetOverlayHint(graphics, questHelperPlugin);
		}
		finally
		{
			graphics.dispose();
		}

		assertEquals(Color.ORANGE.getRGB(), frame.getRGB(20, 25));
		assertEquals(new Rectangle(20, 25, 0, 0), originalBounds);
		verify(selector).getBounds();
		verifyNoMoreInteractions(selector);
	}

	private static Widget piece(int x, int y, int animation)
	{
		var widget = mock(Widget.class);
		when(widget.getOriginalX()).thenReturn(x);
		when(widget.getOriginalY()).thenReturn(y);
		when(widget.getAnimationId()).thenReturn(animation);
		return widget;
	}
}
