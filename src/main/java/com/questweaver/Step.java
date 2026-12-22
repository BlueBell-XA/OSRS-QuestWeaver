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
	/** Ways the game shows the step is done before the quest's progress value moves on. Any one is enough. */
	List<Check> done = List.of();
	/** What to bring, and where to get it for a player who owns none of it. */
	List<Bring> bring = List.of();
	/** The guide block and part done at this step's place. Once the guide moves past it, so has the player. */
	int[] guide;
	/** Places to visit in order. Each is x, y, plane, region, and the entrance's x and y when it is indoors. */
	int[][] path = {};
	transient Quest quest;
	transient int index;

	/**
	 * One sign that a step is done: a varbit or varp value, an item the player has, or standing in an area.
	 * It counts only once the quest's progress value reaches {@code from}.
	 */
	static final class Check
	{
		int from;
		Integer varbit;
		Integer varp;
		Integer ge;
		Integer eq;
		Integer bit;
		int[] in;
		Integer item;
		/** Where the item may be: any of inv, worn and bank. All three when not given. */
		String where;
		int min = 1;
		/** x1, y1, x2, y2 and plane. */
		int[] area;
		/** Checks that must all hold at once. */
		List<Check> all;
		/** Checks of which any one is enough. */
		List<Check> any;
		/** A check that must not hold. */
		Check not;
		Integer gt;
		Integer lt;
		Integer le;
		Integer ne;
		/** Other items that count as the same, such as charged versions. */
		int[] items;
	}

	/** One item to bring, or a tip about what to take. */
	static final class Bring
	{
		Integer item;
		int qty = 1;
		String name;
		String how;
		String tip;
		/** What this item is used to make, such as a pot for a pot of flour. Having that counts too. */
		@com.google.gson.annotations.SerializedName("for")
		Integer makes;
	}

	@Override
	public String toString()
	{
		return id;
	}
}
