/*
 * Copyright (c) 2018, Eadgars Ruse <https://github.com/Eadgars-Ruse>
 * Copyright (c) 2019, Jordan Atwood <nightfirecat@protonmail.com>
 * Copyright (c) 2021, Zoinkwiz <https://github.com/Zoinkwiz>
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
package com.questhelper.helpers.miniquests.themagearenaii;

import com.google.inject.Inject;
import com.questhelper.QuestWeaverPlugin;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.requirements.Requirement;
import com.questhelper.requirements.item.ItemRequirement;
import com.questhelper.requirements.var.VarbitRequirement;
import com.questhelper.requirements.zone.Zone;
import com.questhelper.steps.DetailedQuestStep;
import com.questhelper.steps.tools.DefinedPoint;
import lombok.NonNull;
import net.runelite.api.ChatMessageType;
import net.runelite.api.KeyCode;
import net.runelite.api.MenuAction;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.PanelComponent;

import javax.annotation.Nullable;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class MageArenaBossStep extends DetailedQuestStep
{
	@Inject
	ItemManager itemManager;

	static String originalTextStart = "Use the Enchanted Symbol to locate the ";
	static String originalTextEnd = " boss. Only bring food and the symbol for this bit." +
		" Select the current boss in the game dialogue.";

	String goFightTextStart = "Gear up with your staff, food, potions and gear you're willing to " +
		"risk. Go to the location and use the device to spawn the boss. Protect from Magic and " +
		"defeat it. ";

	final String bossName;
	final String abilityDetail;

	final ItemRequirement staff;

	ItemRequirement[] baseRequirements;

	private God godToFind;

	private static final int LOCATOR_TIMEOUT_TICKS = 10;
	private static final int[] NUMBER_KEYS = {KeyCode.KC_1, KeyCode.KC_2, KeyCode.KC_3};
	private int choiceUntil = -1;
	private Widget locatorDialog;
	private int numberKeys;
	private God readingGod;
	private int readingUntil;

	private final Map<God, MageArenaSolver> mageArenaSolvers = new HashMap<>();

	boolean foundLocation = false;

	int currentVar = 0;

	boolean allowChangingBoss;


	/// If set, will be used when "Activate" is clicked to figure out whether it's the last option available (only a thing during MA2)
	private final @Nullable VarbitRequirement finishedSaradomin;

	/// If set, will be used when "Activate" is clicked to figure out whether it's the last option available (only a thing during MA2)
	private final @Nullable VarbitRequirement finishedGuthix;

	/// If set, will be used when "Activate" is clicked to figure out whether it's the last option available (only a thing during MA2)
	private final @Nullable VarbitRequirement finishedZamorak;

	public MageArenaBossStep(QuestHelper questHelper, ItemRequirement staff, String bossName,
							 String abilityDetail,
							 VarbitRequirement finishedSaradomin,
							 VarbitRequirement finishedGuthix,
							 VarbitRequirement finishedZamorak,
							 ItemRequirement... requirements)
	{
		super(questHelper, originalTextStart + bossName + originalTextEnd, requirements);
		this.bossName = bossName;
		this.abilityDetail = abilityDetail;
		this.staff = staff;
		this.baseRequirements = requirements;
		this.godToFind = God.getByName(bossName);

		this.finishedSaradomin = finishedSaradomin;
		this.finishedGuthix = finishedGuthix;
		this.finishedZamorak = finishedZamorak;
	}

	public MageArenaBossStep(QuestHelper questHelper, ItemRequirement staff,
							 String abilityDetail, ItemRequirement... requirements)
	{
		super(questHelper, originalTextStart + "desired" + originalTextEnd, requirements);
		this.bossName = "desired";
		this.abilityDetail = abilityDetail;
		this.staff = staff;
		this.baseRequirements = requirements;
		this.allowChangingBoss = true;
		this.godToFind = God.SARADOMIN;

		this.finishedSaradomin = null;
		this.finishedGuthix = null;
		this.finishedZamorak = null;
	}

	@Override
	public void makeOverlayHint(PanelComponent panelComponent, QuestWeaverPlugin plugin, @NonNull List<String> additionalText, @NonNull List<Requirement> additionalRequirements)
	{
		super.makeOverlayHint(panelComponent, plugin, additionalText, additionalRequirements);
		if (mageArenaSolvers == null)
		{
			return;
		}

		final Collection<MageArenaSpawnLocation> digLocations = mageArenaSolvers.get(godToFind).getPossibleLocations();
		List<String> locations = digLocations.stream()
			.map(MageArenaSpawnLocation::getArea)
			.distinct()
			.collect(Collectors.toList());

		if (digLocations.size() > 1)
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Possible locations:")
				.build());
		}
		else if (digLocations.isEmpty())
		{
			if (!foundLocation)
			{
				addRequirement(staff);
				setText(goFightTextStart + abilityDetail);
			}
			foundLocation = true;
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Unable to establish spawn location. Let the Quest Helper team know the location in Discord so " +
					"we can add it in")
				.build());
		}
		else
		{
			if (!foundLocation)
			{
				addRequirement(staff);
				setText(goFightTextStart + abilityDetail);
			}
			foundLocation = true;
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Spawn location:")
				.build());
		}

		locations.forEach((location -> panelComponent.getChildren().add(LineComponent.builder()
			.left("- " + location)
			.leftColor(Color.LIGHT_GRAY)
			.build())));
	}

	@Override
	public void onVarbitChanged(VarbitChanged varbitChanged)
	{
		super.onVarbitChanged(varbitChanged);
		int newState = client.getVarbitValue(VarbitID.MA2_TIMER_REMAINING);

		// If the position of the bosses changes, reset
		if (newState > currentVar)
		{
			foundLocation = false;
			setText("The bosses have changed locations. " + originalTextStart + bossName + originalTextEnd);
			setRequirements(Arrays.asList(baseRequirements));
			resetState();
		}
		currentVar = newState;
	}

	public void resetState()
	{
		clearLocator();
		setWorldPoint(DefinedPoint.of(null));
		Set<MageArenaSpawnLocation> locations =
			Arrays.stream(MageArenaSpawnLocation.values())
				.collect(Collectors.toSet());

		if (mageArenaSolvers == null) return;

		mageArenaSolvers.forEach(((god, mageArenaSolver) ->
			mageArenaSolver.resetSolver(new HashSet<>(locations))
		));

		if (mageArenaSolvers.get(godToFind).getPossibleLocations().size() == 1)
		{
			this.setWorldPoint(mageArenaSolvers.get(godToFind).getPossibleLocations().iterator().next().getWorldPoint());
		}
	}

	@Override
	public void setWorldPoint(DefinedPoint definedPoint)
	{
		super.setWorldPoint(definedPoint);

		if (definedPoint == null || definedPoint.getWorldPoint() == null)
		{
			setHighlightZone(java.util.Collections.emptyList());
			return;
		}

		final WorldPoint worldPoint = definedPoint.getWorldPoint();
		final int maxDistance = MageArenaTemperature.SHAKING.getMaxDistance();

		final WorldPoint minPoint = new WorldPoint(
			worldPoint.getX() - maxDistance,
			worldPoint.getY() - maxDistance,
			worldPoint.getPlane()
		);

		final WorldPoint maxPoint = new WorldPoint(
			worldPoint.getX() + maxDistance,
			worldPoint.getY() + maxDistance,
			worldPoint.getPlane()
		);

		setHighlightZone(new Zone(minPoint, maxPoint));
	}

	@Override
	public void makeWorldOverlayHint(Graphics2D graphics, QuestWeaverPlugin plugin)
	{
		super.makeWorldOverlayHint(graphics, plugin);

		if (definedPoint == null)
		{
			return;
		}

		LocalPoint localLocation = LocalPoint.fromWorld(client, definedPoint.getWorldPoint());

		if (localLocation == null)
		{
			return;
		}

		OverlayUtil.renderTileOverlay(client, graphics, localLocation, getSymbolLocation(), questHelper.getConfig().targetOverlayColor());
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (!choicePending()) return;

		int pressed = pressedNumberKeys();
		int newlyPressed = pressed & ~numberKeys;
		numberKeys = pressed;

		Widget dialog = visibleLocatorDialog();
		if (dialog == null)
		{
			// Once the tracked dialogue goes away, wait for a new activation.
			if (locatorDialog != null) clearLocator();
			return;
		}
		if (locatorDialog != null && locatorDialog != dialog)
		{
			clearLocator();
			return;
		}
		locatorDialog = dialog;
		if (Integer.bitCount(newlyPressed) == 1)
		{
			observeChoice(optionAt(dialog, Integer.numberOfTrailingZeros(newlyPressed) + 1));
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (event.isConsumed()) return;

		if (event.getItemId() == ItemID.MA2_SYMBOL && "Activate".equals(event.getMenuOption()))
		{
			activateLocator();
		}
		else if (choicePending() && event.getParam1() == InterfaceID.Chatmenu.OPTIONS
			&& (event.getMenuAction() == MenuAction.WIDGET_CONTINUE || event.getMenuAction() == MenuAction.CC_OP
				|| event.getMenuAction() == MenuAction.CC_OP_LOW_PRIORITY))
		{
			Widget dialog = visibleLocatorDialog();
			if (dialog != null && (locatorDialog == null || locatorDialog == dialog))
			{
				observeChoice(optionAt(dialog, event.getParam0()));
			}
		}
	}

	private void activateLocator()
	{
		clearLocator();
		if (finishedSaradomin != null && finishedGuthix != null && finishedZamorak != null)
		{
			boolean saradomin = !finishedSaradomin.check(client);
			boolean guthix = !finishedGuthix.check(client);
			boolean zamorak = !finishedZamorak.check(client);
			int remaining = (saradomin ? 1 : 0) + (guthix ? 1 : 0) + (zamorak ? 1 : 0);
			if (remaining == 1)
			{
				// The game skips the choice when only one follower remains.
				observeChoice(saradomin ? God.SARADOMIN : guthix ? God.GUTHIX : God.ZAMORAK);
				return;
			}
		}
		numberKeys = pressedNumberKeys();
		choiceUntil = client.getTickCount() + LOCATOR_TIMEOUT_TICKS;
	}

	private boolean choicePending()
	{
		if (choiceUntil < 0) return false;
		if (locatorDialog != null || client.getTickCount() <= choiceUntil) return true;
		clearLocator();
		return false;
	}

	private Widget visibleLocatorDialog()
	{
		Widget dialog = client.getWidget(InterfaceID.Chatmenu.OPTIONS);
		if (dialog == null || dialog.isHidden()) return null;
		int options = 0;
		for (int index = 1; index <= NUMBER_KEYS.length; index++)
		{
			if (optionAt(dialog, index) != null) options++;
		}
		return options >= 2 ? dialog : null;
	}

	private static God optionAt(Widget dialog, int index)
	{
		if (index < 1 || index > NUMBER_KEYS.length) return null;
		Widget widget = dialog.getChild(index);
		if (widget == null || widget.isHidden()) return null;
		String label = widget.getText();
		for (God god : God.values())
		{
			if (god.name.equals(label) || ("[" + index + "] " + god.name).equals(label)) return god;
		}
		return null;
	}

	private int pressedNumberKeys()
	{
		int pressed = 0;
		for (int index = 0; index < NUMBER_KEYS.length; index++)
		{
			if (client.isKeyPressed(NUMBER_KEYS[index])) pressed |= 1 << index;
		}
		return pressed;
	}

	private void observeChoice(God god)
	{
		if (god == null) return;
		clearLocator();
		readingGod = god;
		readingUntil = client.getTickCount() + LOCATOR_TIMEOUT_TICKS;
	}

	private void clearLocator()
	{
		choiceUntil = -1;
		locatorDialog = null;
		numberKeys = 0;
		readingGod = null;
	}

	@Override
	public void onChatMessage(ChatMessage chatMessage)
	{
		super.onChatMessage(chatMessage);

		if (chatMessage.getType() == ChatMessageType.GAMEMESSAGE)
		{
			update(chatMessage.getMessage());
		}
	}

	public void update(final String message)
	{
		if (readingGod == null || client.getTickCount() > readingUntil)
		{
			return;
		}

		final MageArenaTemperature temperature = MageArenaTemperature.getFromTemperatureSet(message);
		if (temperature == null)
		{
			return;
		}

		// A temperature reading belongs to one observed activation. Do not carry it to another boss.
		var observedGod = readingGod;
		readingGod = null;
		if ((!allowChangingBoss && observedGod != godToFind) || client.getLocalPlayer() == null)
		{
			return;
		}

		if (observedGod != godToFind)
		{
			godToFind = observedGod;
			// Relative readings across different targets cannot refine this follower's last point.
			mageArenaSolvers.get(godToFind).setLastWorldPoint(null);
			foundLocation = false;
			setRequirements(Arrays.asList(baseRequirements));
			setText(originalTextStart + godToFind.name + originalTextEnd);
		}
		final WorldPoint localWorld = client.getLocalPlayer().getWorldLocation();

		if (localWorld == null)
		{
			return;
		}

		final MageArenaSolver currentMageArenaSolver = mageArenaSolvers.get(godToFind);
		currentMageArenaSolver.signal(localWorld, temperature, MageArenaTemperatureChange.of(message));

		if (currentMageArenaSolver.getPossibleLocations().size() == 1)
		{
			this.setWorldPoint(currentMageArenaSolver.getPossibleLocations().iterator().next().getWorldPoint());
		}
		else
		{
			this.setWorldPoint(DefinedPoint.of(null));
		}

	}

	@Override
	public void startUp()
	{
		super.startUp();
		clearLocator();
		currentVar = client.getVarbitValue(VarbitID.MA2_TIMER_REMAINING);

		mageArenaSolvers.put(God.SARADOMIN, new MageArenaSolver(Arrays.stream(MageArenaSpawnLocation.values()).collect(Collectors.toSet())));
		mageArenaSolvers.put(God.GUTHIX, new MageArenaSolver(Arrays.stream(MageArenaSpawnLocation.values()).collect(Collectors.toSet())));
		mageArenaSolvers.put(God.ZAMORAK, new MageArenaSolver(Arrays.stream(MageArenaSpawnLocation.values()).collect(Collectors.toSet())));

		var locations = Arrays.stream(MageArenaSpawnLocation.values())
			.collect(Collectors.toSet());

		if (locations.size() == 1)
		{
			this.setWorldPoint(locations.iterator().next().getWorldPoint());
		}

	}

	@Override
	public void shutDown()
	{
		clearLocator();
		super.shutDown();
		this.setWorldPoint(DefinedPoint.of(null));
	}

	private BufferedImage getSymbolLocation()
	{
		return itemManager.getImage(ItemID.MA2_SYMBOL);
	}

	public void renderDebugOverlay(Graphics graphics, QuestWeaverPlugin plugin, PanelComponent panelComponent)
	{
		panelComponent.getChildren().add(LineComponent.builder()
			.left("God name")
			.leftColor(ColorScheme.BRAND_ORANGE_TRANSPARENT)
			.right(this.bossName)
			.rightColor(ColorScheme.BRAND_ORANGE_TRANSPARENT)
			.build()
		);

		panelComponent.getChildren().add(LineComponent.builder()
			.left("God to find")
			.leftColor(ColorScheme.BRAND_ORANGE_TRANSPARENT)
			.right(this.godToFind.name)
			.rightColor(ColorScheme.BRAND_ORANGE_TRANSPARENT)
			.build()
		);

		panelComponent.getChildren().add(LineComponent.builder()
			.left("Pending")
			.leftColor(ColorScheme.BRAND_ORANGE_TRANSPARENT)
			.right(choiceUntil >= 0 ? "y" : "n")
			.rightColor(ColorScheme.BRAND_ORANGE_TRANSPARENT)
			.build()
		);
	}

	enum God
	{
		SARADOMIN("Saradomin"),
		GUTHIX("Guthix"),
		ZAMORAK("Zamorak");

		final String name;

		God(String name)
		{
			this.name = name;
		}

		public static God getByName(String name)
		{
			for (God god : God.values())
			{
				if (god.name.equals(name)) return god;
			}
			// Failure catch
			return SARADOMIN;
		}
	}
}
