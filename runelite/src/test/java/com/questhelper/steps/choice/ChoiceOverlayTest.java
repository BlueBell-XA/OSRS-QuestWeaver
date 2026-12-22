package com.questhelper.steps.choice;

import com.questhelper.MockedTest;
import com.questhelper.overlays.QuestHelperWidgetOverlay;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.steps.ConditionalStep;
import com.questhelper.steps.QuestStep;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Map;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChoiceOverlayTest extends MockedTest
{
	private static final Color HINT_COLOUR = new Color(221, 166, 52);
	private static final Rectangle FIRST = new Rectangle(63, 42, 101, 14);
	private static final Rectangle SECOND = new Rectangle(63, 65, 101, 14);
	private static final int DIALOG_GROUP = InterfaceID.CHATMENU;
	private static final int OPTIONS_CHILD = InterfaceID.Chatmenu.OPTIONS & 0xffff;

	private QuestStep step;
	private Widget parent;
	private Widget first;
	private Widget second;
	private QuestHelperWidgetOverlay overlay;
	private QuestHelper helper;

	@Override
	@BeforeEach
	protected void setUp()
	{
		super.setUp();
		helper = mock(QuestHelper.class);
		when(helper.getConfig()).thenReturn(questHelperConfig);
		step = new QuestStep(helper) {};
		injector.injectMembers(step);
		when(helper.getCurrentStep()).thenReturn(step);
		when(questHelperPlugin.getSelectedQuest()).thenReturn(helper);
		when(questHelperPlugin.getConfig()).thenReturn(questHelperConfig);
		when(questHelperConfig.showTextHighlight()).thenReturn(true);
		when(questHelperConfig.showWidgetHints()).thenReturn(false);
		when(questHelperConfig.textHighlightColor()).thenReturn(HINT_COLOUR);
		overlay = new QuestHelperWidgetOverlay(questHelperPlugin);
		parent = mock(Widget.class);
		first = option("Ask about the route.", FIRST);
		second = option("Leave.", SECOND);
		when(client.getWidget(DIALOG_GROUP, OPTIONS_CHILD)).thenReturn(parent);
		when(parent.getChildren()).thenReturn(new Widget[]{null, first, second});
	}

	@Test
	void dialogueHintFollowsLiveOptionsWithoutChangingTheirTextOrListeners()
	{
		step.addDialogStep("Ask about the route.");
		var firstFrame = render();
		assertEquals(HINT_COLOUR.getRGB(), firstFrame.getRGB(FIRST.x + 1, FIRST.y + 6));
		assertEquals(0, firstFrame.getRGB(SECOND.x + 1, SECOND.y + 6));
		// The option receives a translucent tint, keeping stock dialogue text readable.
		assertEquals(42, firstFrame.getRGB(FIRST.x + 12, FIRST.y + 5) >>> 24);
		assertTrue(hasShortcutMarker(firstFrame, FIRST));

		when(first.getText()).thenReturn("Leave.");
		when(second.getText()).thenReturn("Ask about the route.");
		var updatedFrame = render();
		assertEquals(0, updatedFrame.getRGB(FIRST.x + 1, FIRST.y + 6));
		assertEquals(HINT_COLOUR.getRGB(), updatedFrame.getRGB(SECOND.x + 1, SECOND.y + 6));

		when(parent.isHidden()).thenReturn(true);
		assertEquals(0, render().getRGB(SECOND.x + 1, SECOND.y + 6));
		verify(first, never()).setText(anyString());
		verify(second, never()).setTextColor(anyInt());
		verify(second, never()).setOnMouseLeaveListener(any(Object[].class));
	}

	@Test
	void conditionalOwnerRendersTheActiveChoiceWithPreviousLineAndLiveVarbit()
	{
		int puzzleAnswer = 256;
		step.addDialogConsideringLastLineAndVarbit("Tell me your answer", puzzleAnswer,
			Map.of(1, "Ask about the route.", 2, "Leave."));
		var owner = new ConditionalStep(helper, step);
		injector.injectMembers(owner);
		owner.startUp();
		when(helper.getCurrentStep()).thenReturn(owner);
		when(client.getVarbitValue(puzzleAnswer)).thenReturn(1);
		assertEquals(0, render().getRGB(FIRST.x + 1, FIRST.y + 6));

		var prompt = mock(ChatMessage.class);
		when(prompt.getType()).thenReturn(ChatMessageType.DIALOG);
		when(prompt.getMessage()).thenReturn("Tell me your answer, adventurer.");
		step.onChatMessage(prompt);
		assertEquals(HINT_COLOUR.getRGB(), render().getRGB(FIRST.x + 1, FIRST.y + 6));

		when(client.getVarbitValue(puzzleAnswer)).thenReturn(2);
		assertEquals(HINT_COLOUR.getRGB(), render().getRGB(SECOND.x + 1, SECOND.y + 6));
		owner.shutDown();
		assertEquals(0, render().getRGB(SECOND.x + 1, SECOND.y + 6));
	}

	@Test
	void invalidIndicesAndExcludedOptionsLeaveTheInterfaceAlone()
	{
		step.addDialogStep(12, "Ask about the route.");
		step.addDialogStepWithExclusion("Ask about the route.", "Leave.");
		assertEquals(0, render().getRGB(FIRST.x + 1, FIRST.y + 6));
		when(second.isHidden()).thenReturn(true);
		assertEquals(HINT_COLOUR.getRGB(), render().getRGB(FIRST.x + 1, FIRST.y + 6));

		when(questHelperConfig.showTextHighlight()).thenReturn(false);
		assertEquals(0, render().getRGB(FIRST.x + 1, FIRST.y + 6));
	}

	private static boolean hasShortcutMarker(BufferedImage frame, Rectangle option)
	{
		for (int y = option.y; y < option.y + option.height; y++)
		{
			for (int x = 0; x < option.x - 2; x++)
			{
				if ((frame.getRGB(x, y) >>> 24) > 128) return true;
			}
		}
		return false;
	}

	private static Widget option(String text, Rectangle bounds)
	{
		var widget = mock(Widget.class);
		when(widget.getText()).thenReturn(text);
		when(widget.getBounds()).thenReturn(bounds);
		return widget;
	}

	private BufferedImage render()
	{
		var frame = new BufferedImage(200, 110, BufferedImage.TYPE_INT_ARGB);
		var graphics = frame.createGraphics();
		try
		{
			overlay.render(graphics);
			return frame;
		}
		finally
		{
			graphics.dispose();
		}
	}
}
