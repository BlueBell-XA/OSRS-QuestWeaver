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

	boolean done(Step step)
	{
		return finished.contains(step.quest) || started.getOrDefault(step.quest, Integer.MIN_VALUE) > step.last;
	}
}
