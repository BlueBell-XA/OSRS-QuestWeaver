package com.questweaver;

import java.util.List;
import java.util.Set;
import net.runelite.api.Skill;

/** An XP reward the player can hold, or claim from a dialogue that is open to them now. */
final class Lamp implements Comparable<Lamp>
{
	String name;
	/** Empty for a dialogue choice. */
	List<Integer> items = List.of();
	/** Each item in the list has one fewer use than the one before it. */
	boolean chapters;
	int xp;
	/** The most the player can have at once. */
	int count;
	/** The lowest skill level it works on. */
	int level;
	/** Skills it can go to. Empty means any. */
	Set<Skill> skills = Set.of();
	/** Whether it works on a free-to-play world. */
	boolean free;
	/** A quest that must be finished before the item counts. */
	String after;
	/** A varbit that counts the uses, for an item that stays in the inventory after use. */
	int used = -1;
	/** For a dialogue choice: its quest, the progress values that offer it, and how those values count down the choices left. */
	String quest;
	int from;
	int to;
	int end;
	int step;
	transient int index;

	String title()
	{
		return Character.toUpperCase(name.charAt(0)) + name.substring(1);
	}

	@Override
	public int compareTo(Lamp other)
	{
		return Integer.compare(index, other.index);
	}
}
