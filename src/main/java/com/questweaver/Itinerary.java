package com.questweaver;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/**
 * Works out which steps the player can still do, and what holds up the rest.
 *
 * <p>It plays the open quests forward. Finishing one adds its XP and quest points, which can open another.
 */
final class Itinerary
{
	/** Combined Attack and Strength for the Warriors' Guild, which While Guthix Sleeps visits. */
	private static final Set<String> GUILD_STEPS = Set.of("WGS_HARRALLAK", "WGS_SLOANE");
	private static final String COMBAT_QUEST = "DREAM_MENTOR";

	/** Open steps, grouped so that each one follows the step before it. */
	final List<List<Step>> lanes = new ArrayList<>();
	/** Steps in other lanes that must come first. */
	final Map<Step, Set<Step>> requires = new HashMap<>();
	/** The first step of each lane that is out of reach, with the reason. */
	final Map<Step, String> locked = new LinkedHashMap<>();
	/** Transport links that are open now, and the ones a step on this route opens. */
	final BitSet open = new BitSet();
	final Map<Step, BitSet> opens = new HashMap<>();

	private final Catalogue catalogue;
	private final Progress progress;
	private final Set<Step> done = new HashSet<>();
	private final Set<Step> planned = new HashSet<>();
	private final Map<Skill, Integer> experience;
	private int questPoints;
	/** Steps that finish quests, in the order they can happen, for tracing where XP and points come from. */
	private final List<Step> finishes = new ArrayList<>();

	/** @param ticked steps the player marked as done, because the game does not report them */
	Itinerary(Catalogue catalogue, Progress progress, Set<String> ticked)
	{
		this.catalogue = catalogue;
		this.progress = progress;
		experience = new HashMap<>(progress.getExperience());
		questPoints = progress.getQuestPoints();
		for (Step step : catalogue.steps)
			if (progress.done(step) || ticked.contains(step.id)) done.add(step);

		var waiting = new ArrayList<List<Step>>();
		for (var lane : catalogue.lanes)
		{
			// A free world cannot reach members' quests, so they are left out rather than listed as locked.
			if (!progress.isMembers() && !lane.get(0).quest.free) continue;
			var left = new ArrayList<>(lane);
			left.removeAll(done);
			if (!left.isEmpty()) waiting.add(left);
		}
		var reached = new int[waiting.size()];
		boolean moved = true;
		while (moved)
		{
			moved = false;
			for (int i = 0; i < reached.length; i++)
			{
				var lane = waiting.get(i);
				while (reached[i] < lane.size() && obstacle(lane.get(reached[i])) == null)
				{
					add(lane.get(reached[i]++));
					moved = true;
				}
			}
		}
		for (int i = 0; i < reached.length; i++)
		{
			var lane = waiting.get(i);
			if (reached[i] > 0) lanes.add(List.copyOf(lane.subList(0, reached[i])));
			if (reached[i] < lane.size()) locked.put(lane.get(reached[i]), obstacle(lane.get(reached[i])));
		}
		for (int i = 0; i < catalogue.links.size(); i++)
		{
			String need = catalogue.links.get(i).need;
			Step step = need == null ? null : catalogue.step(need);
			if (step == null || done.contains(step)) open.set(i);
			else if (planned.contains(step)) opens.computeIfAbsent(step, key -> new BitSet()).set(i);
		}
	}

	/** Why this step cannot join the route yet, or null when it can. */
	private String obstacle(Step step)
	{
		Quest quest = step.quest;
		if (starts(step))
		{
			if (questPoints < quest.needPoints) return "needs " + quest.needPoints + " quest points";
			String level = missing(quest.start);
			if (level != null) return level;
			if (quest.id.equals(COMBAT_QUEST) && combat() < CapeJourney.MENTOR_COMBAT)
				return "needs combat level " + CapeJourney.MENTOR_COMBAT;
		}
		String level = missing(step.levels);
		if (level != null) return level;
		if (GUILD_STEPS.contains(step.id) && guild() < CapeJourney.GUILD_LEVELS)
			return "needs " + CapeJourney.GUILD_LEVELS + " Attack and Strength levels combined";
		for (String id : step.after)
		{
			Step before = catalogue.step(id);
			if (!done.contains(before) && !planned.contains(before))
				return before.quest == quest ? "waits for “" + before.title + "”" : "needs " + before.quest.name;
		}
		return null;
	}

	/** Whether this step begins a quest, so the quest's starting requirements apply. */
	private boolean starts(Step step)
	{
		return !progress.getStarted().containsKey(step.quest);
	}

	private String missing(Map<Skill, Integer> levels)
	{
		for (var need : levels.entrySet())
			if (level(need.getKey()) < need.getValue()) return "needs " + need.getValue() + " " + need.getKey().getName();
		return null;
	}

	private int level(Skill skill)
	{
		return Experience.getLevelForXp(experience.getOrDefault(skill, 0));
	}

	private int real(Skill skill)
	{
		return Math.min(Experience.MAX_REAL_LEVEL, level(skill));
	}

	private int combat()
	{
		return Experience.getCombatLevel(real(Skill.ATTACK), real(Skill.STRENGTH), real(Skill.DEFENCE),
			real(Skill.HITPOINTS), real(Skill.MAGIC), real(Skill.RANGED), real(Skill.PRAYER));
	}

	private int guild()
	{
		int attack = real(Skill.ATTACK);
		int strength = real(Skill.STRENGTH);
		return Math.max(attack, strength) == Experience.MAX_REAL_LEVEL ? CapeJourney.GUILD_LEVELS : attack + strength;
	}

	private void add(Step step)
	{
		var before = new HashSet<Step>();
		for (String id : step.after)
		{
			Step other = catalogue.step(id);
			if (!done.contains(other)) before.add(other);
		}
		if (starts(step))
		{
			step.quest.start.forEach((skill, level) -> earnedBy(skill, level, before));
			pointsFrom(step.quest.needPoints, before);
			if (step.quest.id.equals(COMBAT_QUEST)) CapeJourney.COMBAT.forEach(skill -> earnedBy(skill, level(skill), before));
		}
		step.levels.forEach((skill, level) -> earnedBy(skill, level, before));
		if (GUILD_STEPS.contains(step.id))
			for (Skill skill : List.of(Skill.ATTACK, Skill.STRENGTH)) earnedBy(skill, level(skill), before);
		if (!before.isEmpty()) requires.put(step, before);
		planned.add(step);
		if (step.id.equals(step.quest.finish))
		{
			finishes.add(step);
			questPoints += step.quest.points;
			step.quest.xp.forEach((skill, amount) -> experience.merge(skill, amount, Integer::sum));
		}
	}

	/** Adds the quests whose XP lifts the player to this level, so the step waits for them. */
	private void earnedBy(Skill skill, int level, Set<Step> before)
	{
		int xp = progress.getExperience().getOrDefault(skill, 0);
		int target = Experience.getXpForLevel(Math.min(level, Experience.MAX_VIRT_LEVEL));
		for (int i = 0; xp < target && i < finishes.size(); i++)
		{
			Integer amount = finishes.get(i).quest.xp.get(skill);
			if (amount == null) continue;
			xp += amount;
			before.add(finishes.get(i));
		}
	}

	private void pointsFrom(int needed, Set<Step> before)
	{
		int points = progress.getQuestPoints();
		for (int i = 0; points < needed && i < finishes.size(); i++)
		{
			if (finishes.get(i).quest.points == 0) continue;
			points += finishes.get(i).quest.points;
			before.add(finishes.get(i));
		}
	}
}
