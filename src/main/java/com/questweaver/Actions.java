package com.questweaver;

import net.runelite.api.Skill;

/** What the player can do from the sidebar. */
interface Actions
{
	void markDone(Step step);

	void undo();

	void planFromHere();

	void star(Skill skill, boolean starred);
}
