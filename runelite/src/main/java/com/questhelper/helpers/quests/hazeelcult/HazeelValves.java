/*
 * Copyright (c) 2021, Zoinkwiz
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
package com.questhelper.helpers.quests.hazeelcult;

import com.questhelper.QuestHelperConfig;
import com.questhelper.questhelpers.QuestHelper;
import com.questhelper.requirements.AbstractRequirement;
import com.questhelper.requirements.Requirement;
import com.questhelper.steps.DetailedOwnerStep;
import com.questhelper.steps.DetailedQuestStep;
import com.questhelper.steps.ObjectStep;
import com.questhelper.steps.QuestStep;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;

public class HazeelValves extends DetailedOwnerStep
{
	public enum Valve
	{
		WEST_CLOCK_TOWER(ObjectID.SEWERVALVE1, 2562, 3247, true, "west of the Clock Tower"),
		MANSION_BRIDGE(ObjectID.SEWERVALVE2, 2572, 3263, true, "at the Carnillean bridge"),
		EAST_CLOCK_TOWER(ObjectID.SEWERVALVE3, 2585, 3245, false, "east of the Clock Tower"),
		ZOO(ObjectID.SEWERVALVE4, 2597, 3263, true, "by the zoo"),
		MONASTERY(ObjectID.SEWERVALVE5, 2611, 3242, true, "north of the monastery");

		private final int objectId;
		public final WorldPoint point;
		public final String direction;
		private final String location;

		Valve(int objectId, int x, int y, boolean right, String location)
		{
			this.objectId = objectId;
			point = new WorldPoint(x, y, 0);
			direction = right ? "right" : "left";
			this.location = location;
		}

		public boolean confirmed(int mask)
		{
			return (mask & bit()) != 0;
		}

		private int bit()
		{
			return 1 << ordinal();
		}
	}

	public static final int ALL_TURNED = (1 << Valve.values().length) - 1;
	private static final String KEY = "hazeelConfirmedValves";
	private static final String DENIED_KEY = "hazeelRaftDenied";
	private List<QuestStep> valveSteps;
	private QuestStep ready;
	private String lastMessage;
	public Requirement solved;

	public HazeelValves(QuestHelper questHelper)
	{
		super(questHelper, "Check the sewer valves before boarding the raft.");
	}

	public static int confirmed(ConfigManager config)
	{
		if (config == null || config.getRSProfileKey() == null) return 0;
		Integer mask = config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, KEY, Integer.class);
		return mask == null ? 0 : mask & ALL_TURNED;
	}

	public static boolean wasDenied(ConfigManager config)
	{
		return config != null && config.getRSProfileKey() != null
			&& Boolean.TRUE.equals(config.getRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, DENIED_KEY, Boolean.class));
	}

	public static void observe(ConfigManager config, WorldPoint player, String message)
	{
		if (config == null || config.getRSProfileKey() == null || player == null || message == null) return;
		int previous = confirmed(config);
		String text = Text.removeTags(message).strip().toLowerCase(Locale.ROOT);
		if (atEntrance(player) && text.contains("current is flowing against the raft"))
		{
			save(config, previous, 0);
			if (!wasDenied(config))
				config.setRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, DENIED_KEY, true);
			return;
		}
		if (player.getPlane() != 0) return;
		String direction = text.startsWith("you turn the valve to the right.") ? "right"
			: text.startsWith("you turn the valve to the left.") ? "left" : null;
		if (direction == null) return;
		for (Valve valve : Valve.values())
		{
			if (player.distanceTo2D(valve.point) > 2) continue;
			int mask = direction.equals(valve.direction) ? previous | valve.bit() : previous & ~valve.bit();
			save(config, previous, mask);
			return;
		}
	}

	public static boolean atEntrance(WorldPoint player)
	{
		return player != null && player.getPlane() == 0 && player.getX() >= 2565 && player.getX() <= 2572
			&& player.getY() >= 9678 && player.getY() <= 9685;
	}

	public static boolean inHideout(WorldPoint player)
	{
		return player != null && player.getPlane() == 0 && player.getX() >= 2600 && player.getX() <= 2615
			&& player.getY() >= 9666 && player.getY() <= 9693;
	}

	public static void observeCrossing(ConfigManager config, WorldPoint player)
	{
		if (config != null && config.getRSProfileKey() != null && inHideout(player))
		{
			save(config, confirmed(config), ALL_TURNED);
			if (wasDenied(config))
				config.unsetRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, DENIED_KEY);
		}
	}

	private static void save(ConfigManager config, int previous, int updated)
	{
		if (previous != updated)
			config.setRSProfileConfiguration(QuestHelperConfig.QUEST_BACKGROUND_GROUP, KEY, updated);
	}

	@Override
	protected void setupSteps()
	{
		valveSteps = new ArrayList<>();
		ready = new DetailedQuestStep(getQuestHelper(), "Return to the cave and board the raft.");
		solved = new AbstractRequirement()
		{
			@Override public boolean check(Client client) { return confirmed(getQuestHelper().getConfigManager()) == ALL_TURNED; }
			@Override public String getDisplayText() { return "Confirmed sewer valve directions"; }
		};
		for (Valve valve : Valve.values())
		{
			var step = new ObjectStep(getQuestHelper(), valve.objectId, valve.point,
				"Set the valve " + valve.location + " to the " + valve.direction + ".");
			step.addDialogStep("Turn it to the " + valve.direction + ".");
			valveSteps.add(step);
		}
		valveSteps.get(0).addSubSteps(ready);
	}

	@Override
	protected void updateSteps()
	{
		int mask = confirmed(getQuestHelper().getConfigManager());
		var preferred = ((HazeelCult) getQuestHelper()).preferredValve();
		if (preferred != null && !preferred.confirmed(mask))
		{
			startUpStep(valveSteps.get(preferred.ordinal()));
			return;
		}
		for (Valve valve : Valve.values())
		{
			if (valve.confirmed(mask)) continue;
			startUpStep(valveSteps.get(valve.ordinal()));
			return;
		}
		startUpStep(ready);
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		var widget = client.getWidget(InterfaceID.Messagebox.TEXT);
		String message = widget == null || widget.isHidden() ? null : widget.getText();
		if (message != null && !message.equals(lastMessage) && client.getLocalPlayer() != null)
			observe(getQuestHelper().getConfigManager(), client.getLocalPlayer().getWorldLocation(), message);
		lastMessage = message;
		updateSteps();
	}

	@Override
	public Collection<QuestStep> getSteps()
	{
		var steps = new ArrayList<>(valveSteps);
		steps.add(ready);
		return steps;
	}

	public List<QuestStep> getDisplaySteps()
	{
		return List.copyOf(valveSteps);
	}
}
