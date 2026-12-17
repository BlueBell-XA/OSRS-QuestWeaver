package com.questweaver.planner;

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.QuestState;
import com.questhelper.questinfo.QuestHelperQuest;

/** Computes the remaining stops from authoritative quest state on every update. */
public final class LumbridgeTrip
{
	public enum Stop
	{
		MEET_COOK(QuestHelperQuest.COOKS_ASSISTANT, "Accept the Cook's request in Lumbridge Castle."),
		HELP_FRED(QuestHelperQuest.SHEEP_SHEARER, "Help Fred the Farmer north of Lumbridge."),
		FINISH_COOK(QuestHelperQuest.COOKS_ASSISTANT, "Gather the remaining ingredients and return to the Cook.");

		public final QuestHelperQuest quest;
		public final String instruction;

		Stop(QuestHelperQuest quest, String instruction)
		{
			this.quest = quest;
			this.instruction = instruction;
		}

		public int skipBit()
		{
			return 1 << ordinal();
		}
	}

	private LumbridgeTrip() {}

	public static List<Stop> remaining(QuestState cook, QuestState sheep, int skipped)
	{
		List<Stop> stops = new ArrayList<>(3);
		if (cook == QuestState.NOT_STARTED)
		{
			stops.add(Stop.MEET_COOK);
		}
		if (sheep != QuestState.FINISHED)
		{
			stops.add(Stop.HELP_FRED);
		}
		if (cook != QuestState.FINISHED)
		{
			stops.add(Stop.FINISH_COOK);
		}
		stops.removeIf(stop -> (stop.skipBit() & skipped) != 0);
		return List.copyOf(stops);
	}

	/** Sheep Shearer stores partial hand-ins in its quest varp, starting at 1. */
	public static int remainingWool(QuestState sheep, int progress)
	{
		if (sheep == QuestState.FINISHED)
		{
			return 0;
		}
		return sheep == QuestState.NOT_STARTED ? 20 : 20 - Math.max(0, Math.min(19, progress - 1));
	}
}
