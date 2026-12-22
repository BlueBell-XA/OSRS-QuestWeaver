package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import lombok.Value;
import net.runelite.api.Skill;

/** XP still needed at a quest checkpoint after scheduled fixed rewards. */
@Value
class SkillGap
{
	Stop checkpoint;
	Skill skill;
	int level;
	int xpAfterRewards;

	static String describe(Skill skill, int level, int xp)
	{
		return "Reach base " + skill.getName() + " " + level + " (" + xpNeeded(xp) + ")";
	}

	static String xpNeeded(int xp)
	{
		return xp + " XP after scheduled rewards";
	}
}
