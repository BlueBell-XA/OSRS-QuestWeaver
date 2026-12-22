package com.questweaver;

import java.util.List;
import java.util.Map;
import net.runelite.api.Skill;

/** One stop on the route, as listed in route.json. */
final class Step
{
	String id;
	String title;
	String place;
	String text;
	/** The last quest progress value at which this step is still open. Without one, it stays open until the quest ends. */
	int last = Integer.MAX_VALUE;
	/** Levels needed here that the quest does not need at its start. */
	Map<Skill, Integer> levels = Map.of();
	/** Steps that must come first, on top of the ones before it in its lane. */
	List<String> after = List.of();
	/** Travel-sized cost of gathering what the step needs. */
	int prep;
	/** Places to visit in order. Each is x, y, plane, region, and the entrance's x and y when it is indoors. */
	int[][] path = {};
	transient Quest quest;
	transient int index;

	@Override
	public String toString()
	{
		return id;
	}
}
