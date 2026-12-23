package com.questweaver;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import lombok.Value;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/** The result of the reward plan: the levels the quest cape still needs, and where each reward should go. */
final class CapeRewards
{
	private CapeRewards() {}

	@Value
	static class Contribution
	{
		Quest quest;
		int xp;
	}

	/** One skill that is still below a level an unfinished quest needs. */
	@Value
	static class SkillNeed
	{
		Skill skill;
		int xp;
		int level;
		Quest quest;
		List<Contribution> sources;
		/** XP from free-choice rewards that this plan suggests for the skill. */
		int choiceXp;
		/** Training left after fixed and suggested rewards. */
		int trainingXp;
		/** The first level that holds up a quest, when it is lower than the final one. */
		Milestone milestone;

		/** The quest, plus the wider rule when it does not name a level in this skill. */
		String reason()
		{
			if (quest.levels.containsKey(skill)) return quest.name;
			return quest.name + (quest.id.equals("DREAM_MENTOR") ? ", which needs combat level " + CapeJourney.MENTOR_COMBAT
				: ", which needs " + CapeJourney.GUILD_LEVELS + " Attack and Strength levels combined");
		}

		int currentLevel()
		{
			return Experience.getLevelForXp(xp);
		}

		/** The level the quest XP and suggested reward choices counted here would bring the skill to. */
		int projectedLevel()
		{
			long total = (long) xp + questXp() + choiceXp;
			return Math.min(Experience.MAX_REAL_LEVEL, Experience.getLevelForXp((int) Math.min(Experience.MAX_SKILL_XP, total)));
		}

		int targetXp()
		{
			return Experience.getXpForLevel(level);
		}

		int questXp()
		{
			return sources.stream().mapToInt(Contribution::getXp).sum();
		}
	}

	@Value
	static class Milestone
	{
		Quest quest;
		int level;
	}

	/** Suggested skills for one quest's rewards. */
	@Value
	static class Choice
	{
		String name;
		int xp;
		/** Skills that a remaining quest needs. */
		Map<Skill, Integer> skills;
		/** The lowest skills, for rewards that no remaining quest needs. */
		Map<Skill, Integer> spare;
		/** Skills that should get a held reward later, once they are unlocked and reach {@code minimumLevel}. */
		Map<Skill, Integer> keep;
		int minimumLevel;

		int count()
		{
			return Stream.of(skills, spare, keep).flatMap(map -> map.values().stream()).mapToInt(Integer::intValue).sum();
		}
	}

	/** How far the player gets on quest XP and reward choices alone, before any skill needs training. */
	@Value
	static class Journey
	{
		/** Quests and supporting miniquests in the order they open up. */
		List<Quest> completed;
		int questPoints;
		/** The quest that stops the player, or null when every quest can be finished. */
		Blocker blocker;

		boolean reachesCape()
		{
			return blocker == null;
		}
	}

	@Value
	static class Blocker
	{
		Quest quest;
		/** Levels still missing, with the XP to train after every usable reward is spent. */
		List<Missing> skills;
		/** Set when the quest needs a combat level. The skills are then the shortest way to reach it. */
		Integer combatLevel;
		/** Set when only quest points are missing. */
		Integer questPoints;
	}

	@Value
	static class Missing
	{
		Skill skill;
		int level;
		int trainingXp;
	}

	@Value
	static class Plan
	{
		List<SkillNeed> needs;
		/** Rewards the player can assign now. */
		List<Choice> ready;
		/** Rewards from quests that are not finished yet. */
		List<Choice> upcoming;
		Set<Skill> preferred;
		Journey journey;

		private boolean costsNoMoreThan(Plan other)
		{
			return trainingXp() <= other.trainingXp() && journey.questPoints >= other.journey.questPoints;
		}

		private long trainingXp()
		{
			return needs.stream().mapToLong(SkillNeed::getTrainingXp).sum();
		}
	}

	/**
	 * @param questPoints points the player has now
	 * @param held rewards available now
	 * @param usable skills that this world lets the player put held rewards into
	 * @param claimable skills that rewards from quests still to come can go to
	 */
	static Plan plan(Catalogue catalogue, Map<Skill, Integer> experience, Set<Quest> unfinished, int questPoints,
		Map<Lamp, Integer> held, Set<Skill> usable, Set<Skill> claimable, Set<Skill> preferred)
	{
		var plan = new CapeJourney(catalogue, experience, unfinished, questPoints, held, usable, claimable, preferred, false, false).plan();
		boolean useToday = plan.ready.stream().anyMatch(choice -> !choice.keep.isEmpty());
		if (useToday)
		{
			// Another needed skill may take the reward now, instead of keeping it until the next quest's skill is high enough.
			var today = new CapeJourney(catalogue, experience, unfinished, questPoints, held, usable, claimable, preferred, true, false).plan();
			useToday = today.costsNoMoreThan(plan);
			if (useToday) plan = today;
		}
		if (plan.ready.stream().allMatch(choice -> choice.spare.isEmpty())) return plan;
		// A reward in hand should not go spare while a later one opens a quest. Swap them if that costs the player nothing.
		var handFirst = new CapeJourney(catalogue, experience, unfinished, questPoints, held, usable, claimable, preferred, useToday, true).plan();
		return handFirst.costsNoMoreThan(plan) ? handFirst : plan;
	}
}
