package com.questweaver;

import java.util.Map;
import java.util.Set;
import lombok.Value;
import net.runelite.api.Skill;

/** What the plugin knows about the character. Taken on the client thread, then safe to use anywhere. */
@Value
class Progress
{
	/** Quests under way, with their progress value. */
	Map<Quest, Integer> started;
	Set<Quest> finished;
	Map<Skill, Integer> experience;
	int questPoints;
	int maximumPoints;
	boolean members;
	/** Rewards ready to assign, with how many. */
	Map<Lamp, Integer> held;
	/** Open steps that the game shows are done in another way, such as an item the player now holds. */
	Set<Step> checked;

	boolean done(Step step)
	{
		return passed(step) || checked.contains(step);
	}

	/** Whether the quest has moved past this step for good. */
	boolean passed(Step step)
	{
		return finished.contains(step.quest) || started.getOrDefault(step.quest, Integer.MIN_VALUE) > step.last;
	}
}
