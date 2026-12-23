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
	/** The guide block and part at this step's place. Once the guide moves past that part, the step is done. */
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
		/** Shift a varp's value right by this many bits before testing it. */
		Integer shift;
		/** Count the checks here that hold, then test that count. */
		List<Check> of;
		/** NPCs nearby, with these IDs. */
		int[] npc;
		/** Where the NPC or object must be, as an area. */
		int[] within;
		/** The NPC must be outside {@code within} instead. */
		Boolean outside;
		/** An NPC with one of these IDs is talking to or fighting the player. */
		int[] talking;
		/** Scenery nearby with one of these IDs. */
		int[] object;
		/** An item on the ground nearby with one of these IDs, on the tile {@code on} when given. */
		int[] ground;
		int[] on;
		/** A widget's group, child and nested child, shown on screen, with one of {@code text} when given. */
		int[] widget;
		String[] text;
		/** Also look in the widget's children, from the first index up to the second. */
		int[] children;
		/** A line of NPC dialogue seen this session, from {@code talker} when given. */
		String[] dialog;
		String talker;
		/** A game message seen this session, and not followed by one of {@code reset}. */
		String[] chat;
		String[] reset;
		/** Whether the player is in an instance. */
		Boolean instance;
		/** A tile that must be in the loaded scene, as x, y and plane. */
		int[] loaded;
		/** Once this check has held, it keeps holding for the rest of the session. */
		boolean once;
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
