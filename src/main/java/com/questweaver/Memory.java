package com.questweaver;

import java.util.ArrayDeque;
import java.util.Deque;

/** Recent game messages and dialogue, which some guide steps watch for. Use it on the client thread. */
final class Memory
{
	private static final int KEPT = 400;

	/** One message, numbered in the order it arrived. */
	private static final class Line
	{
		final long order;
		final boolean dialogue;
		final String text;

		Line(long order, boolean dialogue, String text)
		{
			this.order = order;
			this.dialogue = dialogue;
			this.text = text;
		}
	}

	private final Deque<Line> lines = new ArrayDeque<>();
	/** Checks that stay met once met, which have been met. */
	private final java.util.Set<Step.Check> met = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
	private long count;

	void add(boolean dialogue, String text)
	{
		lines.addLast(new Line(++count, dialogue, text));
		if (lines.size() > KEPT) lines.removeFirst();
	}

	void clear()
	{
		lines.clear();
		met.clear();
	}

	boolean met(Step.Check check)
	{
		return met.contains(check);
	}

	void meet(Step.Check check)
	{
		met.add(check);
	}

	/** The order of the latest message containing any of these texts, or 0 when none has arrived. */
	long latest(boolean dialogue, String talker, String[] texts)
	{
		var it = lines.descendingIterator();
		while (it.hasNext())
		{
			var line = it.next();
			if (line.dialogue != dialogue) continue;
			// Dialogue arrives as "Name|text".
			if (talker != null && !line.text.contains(talker + "|")) continue;
			for (String text : texts) if (line.text.contains(text)) return line.order;
		}
		return 0;
	}
}
