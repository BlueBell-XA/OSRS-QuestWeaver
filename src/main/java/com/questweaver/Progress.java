package com.questweaver;

import java.util.List;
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
	/** Whether this world is a members' world. */
	boolean members;
	/** Whether the account itself has no membership. Known only on a free world. */
	boolean freeAccount;
	/** Rewards ready to assign, with how many. */
	Map<Lamp, Integer> held;
	/** Open steps that the game shows are done in another way, such as an item the player now holds. */
	Set<Step> checked;
	/** For quests with a guide: the guide block and the part it is on. */
	Map<Quest, List<Integer>> guides;
	/** Items in the inventory and worn. */
	Map<Integer, Integer> carried;
	/** Items in the bank, from the last time it was open. Empty when unknown. */
	Map<Integer, Integer> banked;

	boolean done(Step step)
	{
		return passed(step) || checked.contains(step) || guided(step);
	}

	/** Whether the quest's guide, at this progress value, has moved past the guide step at this step's place. */
	boolean guided(Step step)
	{
		var position = step.guide == null ? null : guides.get(step.quest);
		return position != null && position.get(0) == step.guide[0] && position.get(1) > step.guide[1];
	}

	/** Whether the quest has moved past this step for good. */
	boolean passed(Step step)
	{
		return finished.contains(step.quest) || started.getOrDefault(step.quest, Integer.MIN_VALUE) > step.last;
	}
}
