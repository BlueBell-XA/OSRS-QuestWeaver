package com.questhelper.helpers.miniquests.themagearenaii;

import com.questhelper.MockedTest;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.requirements.item.ItemRequirement;
import com.questhelper.requirements.var.VarbitRequirement;
import net.runelite.api.ChatMessageType;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MageArenaLocatorTest extends MockedTest
{
	private static final String SHAKING = "The enchanted symbol is visibly shaking.";
	private static final MageArenaSpawnLocation SOUTH = MageArenaSpawnLocation.SOUTH_LAVA_DRAGON;

	private MageArenaBossStep step;
	private Widget options;
	private Widget saradomin;
	private Widget guthix;

	@BeforeEach
	@Override
	protected void setUp()
	{
		super.setUp();
		var helper = mock(QuestHelper.class);
		when(helper.getConfig()).thenReturn(questHelperConfig);
		when(questHelperConfig.showWorldMapPoint()).thenReturn(false);
		step = new MageArenaBossStep(helper, new ItemRequirement("Saradomin staff", ItemID.SARADOMIN_STAFF),
			"Saradomin", "", new VarbitRequirement(VarbitID.MA2_SARADOMIN_COMPONENT, 1),
			new VarbitRequirement(VarbitID.MA2_GUTHIX_COMPONENT, 1),
			new VarbitRequirement(VarbitID.MA2_ZAMORAK_COMPONENT, 1));
		injector.injectMembers(step);
		step.startUp();
		when(client.getLocalPlayer().getWorldLocation()).thenReturn(SOUTH.getWorldPoint());
		options = mock(Widget.class);
		saradomin = mock(Widget.class);
		guthix = mock(Widget.class);
		when(guthix.getText()).thenReturn("Guthix");
		when(saradomin.getText()).thenReturn("Saradomin");
		when(options.getChild(1)).thenReturn(guthix);
		when(options.getChild(2)).thenReturn(saradomin);
	}

	@Test
	void mouseChoiceOnlyAcceptsOneReadingAfterAnObservedActivation()
	{
		when(client.getWidget(InterfaceID.Chatmenu.OPTIONS)).thenReturn(options);
		clickChoice(2);
		read(SHAKING);
		assertNull(step.getDefinedPoint());

		activate();
		clickChoice(1);
		read(SHAKING);
		assertNull(step.getDefinedPoint(), "The fixed guide tracks Saradomin, not Guthix");

		activate();
		var chosen = clickChoice(2);
		assertFalse(chosen.isConsumed());
		assertNull(step.getDefinedPoint(), "The menu action alone grants no locator result");
		read(SHAKING);
		assertEquals(SOUTH.getWorldPoint(), step.getDefinedPoint().getWorldPoint());

		read("The enchanted symbol is very cold.");
		assertEquals(SOUTH.getWorldPoint(), step.getDefinedPoint().getWorldPoint());
		verify(options, never()).setHasListener(anyBoolean());
		verify(saradomin, never()).setOnClickListener(any(Object[].class));
	}

	@Test
	void keyboardChoiceUsesTheActualVisibleSlotAndIgnoresAKeyAlreadyHeld()
	{
		when(client.isKeyPressed(KeyCode.KC_2)).thenReturn(true);
		activate();
		when(client.getWidget(InterfaceID.Chatmenu.OPTIONS)).thenReturn(options);
		step.onClientTick(new ClientTick());
		read(SHAKING);
		assertNull(step.getDefinedPoint());

		when(client.isKeyPressed(KeyCode.KC_2)).thenReturn(false);
		step.onClientTick(new ClientTick());
		when(client.isKeyPressed(KeyCode.KC_2)).thenReturn(true);
		step.onClientTick(new ClientTick());
		read(SHAKING);
		assertEquals(SOUTH.getWorldPoint(), step.getDefinedPoint().getWorldPoint());
	}

	@Test
	void closingOptionsCancelsThePendingChoiceAndTheLastFollowerBypassesTheMenu()
	{
		activate();
		when(client.getWidget(InterfaceID.Chatmenu.OPTIONS)).thenReturn(options);
		step.onClientTick(new ClientTick());
		when(options.isHidden()).thenReturn(true);
		step.onClientTick(new ClientTick());
		when(options.isHidden()).thenReturn(false);
		clickChoice(2);
		read(SHAKING);
		assertNull(step.getDefinedPoint(), "A reopened unrelated dialogue cannot complete the old activation");

		when(client.getVarbitValue(VarbitID.MA2_GUTHIX_COMPONENT)).thenReturn(1);
		when(client.getVarbitValue(VarbitID.MA2_ZAMORAK_COMPONENT)).thenReturn(1);
		when(client.getWidget(InterfaceID.Chatmenu.OPTIONS)).thenReturn(null);
		activate();
		read(SHAKING);
		assertEquals(SOUTH.getWorldPoint(), step.getDefinedPoint().getWorldPoint());
	}

	private void activate()
	{
		var entry = mock(MenuEntry.class);
		when(entry.getItemId()).thenReturn(ItemID.MA2_SYMBOL);
		when(entry.getOption()).thenReturn("Activate");
		step.onMenuOptionClicked(new MenuOptionClicked(entry));
	}

	private MenuOptionClicked clickChoice(int index)
	{
		var entry = mock(MenuEntry.class);
		when(entry.getParam0()).thenReturn(index);
		when(entry.getParam1()).thenReturn(InterfaceID.Chatmenu.OPTIONS);
		when(entry.getType()).thenReturn(MenuAction.WIDGET_CONTINUE);
		var event = new MenuOptionClicked(entry);
		step.onMenuOptionClicked(event);
		return event;
	}

	private void read(String text)
	{
		var message = mock(ChatMessage.class);
		when(message.getType()).thenReturn(ChatMessageType.GAMEMESSAGE);
		when(message.getMessage()).thenReturn(text);
		step.onChatMessage(message);
	}
}
