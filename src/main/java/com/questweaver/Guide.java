package com.questweaver;

import java.util.Arrays;
import java.util.List;

/**
 * A quest's steps as its Quest Helper guide breaks them down, taken from the guide's own conditions.
 * Each block covers some progress values. Its parts are in the guide's order. The guide is on the part with the lowest
 * rank whose condition holds, or on the part without a condition when none does.
 */
final class Guide
{
	static final class Block
	{
		int[] stages;
		List<Part> parts;

		boolean covers(int value)
		{
			return Arrays.stream(stages).anyMatch(stage -> stage == value);
		}

		int last()
		{
			return Arrays.stream(stages).max().orElse(-1);
		}
	}

	static final class Part
	{
		String text;
		/** x, y and plane, when the guide names a place. */
		int[] at;
		/** When the guide is on this part. Absent for the part it starts on. */
		Step.Check when;
		/** The guide chooses this part from something QuestWeaver cannot see, such as a conversation. */
		boolean unknown;
		/** The order in which the guide tests the parts' conditions. */
		int rank;
	}

	private Guide() {}
}
