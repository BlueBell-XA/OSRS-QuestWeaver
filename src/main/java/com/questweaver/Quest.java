package com.questweaver;

import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;

/** One quest or miniquest, as listed in route.json. */
final class Quest implements Comparable<Quest>
{
	String id;
	String name;
	/** Quest list ID for the game's own status script. Recipe for Disaster parts share one, so they have none. */
	int script = -1;
	int varbit = -1;
	int varp = -1;
	/** Progress value of a finished quest, for quests without a script. */
	int done = -1;
	boolean free;
	int points;
	/** Quest points needed to start. */
	int needPoints;
	/** Quest points the reward plan waits for, when that differs. */
	Integer rewardPoints;
	/** Every skill level the quest needs. */
	Map<Skill, Integer> levels = Map.of();
	/** The levels needed before the first step. Levels needed later sit on their step. */
	Map<Skill, Integer> start = Map.of();
	Map<Skill, Integer> xp = Map.of();
	List<String> after = List.of();
	String finish;
	transient int index;
	/** The quest's Quest Helper guide as data, when the plugin has it. */
	transient List<Guide.Block> guide;

	int pointsForRewards()
	{
		return rewardPoints == null ? needPoints : rewardPoints;
	}

	@Override
	public int compareTo(Quest other)
	{
		return Integer.compare(index, other.index);
	}

	@Override
	public String toString()
	{
		return id;
	}
}
