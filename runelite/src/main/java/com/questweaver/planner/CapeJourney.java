package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static net.runelite.api.Skill.*;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.CapeRewards.Award;
import com.questweaver.planner.CapeRewards.Blocker;
import com.questweaver.planner.CapeRewards.Choice;
import com.questweaver.planner.CapeRewards.Contribution;
import com.questweaver.planner.CapeRewards.Journey;
import com.questweaver.planner.CapeRewards.Milestone;
import com.questweaver.planner.CapeRewards.Missing;
import com.questweaver.planner.CapeRewards.Plan;
import com.questweaver.planner.CapeRewards.SkillNeed;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Experience;
import net.runelite.api.Skill;

/**
 * Plays the remaining Quest Cape quests forward from the player's current XP.
 *
 * <p>Every quest that is open is finished first and its set XP counted, until no other quest opens. The free-choice
 * rewards earned by then go to starred skills, then to the quest that needs the least XP to open. The cycle repeats
 * with that quest. When the rewards cannot open anything, the player has to train. The plan assumes they do, so that
 * rewards from later quests get advice too. Rewards left at the end go to the lowest skill.
 */
final class CapeJourney
{
	private static final Map<Skill, QuestHelperQuest> UNLOCKED_BY =
		Map.of(RUNECRAFT, RUNE_MYSTERIES, HERBLORE, DRUIDIC_RITUAL, SAILING, PANDEMONIUM);
	/** Combined Attack and Strength for the Warriors' Guild, which While Guthix Sleeps visits. */
	static final int GUILD_LEVELS = 130;
	/** How much one level adds to the combat level. */
	private static final Map<Skill, Double> MELEE = Map.of(ATTACK, .325, STRENGTH, .325, DEFENCE, .25, HITPOINTS, .25, PRAYER, .125);
	private static final Map<Skill, Double> RANGE = Map.of(RANGED, .4875, DEFENCE, .25, HITPOINTS, .25, PRAYER, .125);
	private static final Map<Skill, Double> CASTING = Map.of(MAGIC, .4875, DEFENCE, .25, HITPOINTS, .25, PRAYER, .125);

	/** One choice of skill that the player has, or will earn. */
	private static final class Reward
	{
		final QuestLampPlan.Reward held;
		final Award award;
		final int xp;
		final int minimumLevel;
		final Set<Skill> skills;
		Skill skill;
		int order;
		/** The level this reward goes towards. Null when it is spare. */
		SkillGap target;

		Reward(QuestLampPlan.Reward held, Award award, int xp, int minimumLevel, Set<Skill> skills)
		{
			this.held = held;
			this.award = award;
			this.xp = xp;
			this.minimumLevel = minimumLevel;
			this.skills = skills;
		}
	}

	/** What it takes to open one quest with the rewards earned so far. */
	private static final class Attempt
	{
		final QuestHelperQuest quest;
		final Map<Skill, Integer> levels;
		final Map<Reward, Skill> spent = new LinkedHashMap<>();
		int needed;
		int training;

		Attempt(QuestHelperQuest quest, Map<Skill, Integer> levels)
		{
			this.quest = quest;
			this.levels = levels;
		}
	}

	/** The highest level that remaining quests need in a skill, and how the player gets there. */
	private static final class Goal
	{
		int level;
		QuestHelperQuest quest;
		int choiceXp;
		int trainingXp;
		Milestone first;
	}

	private final Map<Skill, Integer> start = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
	private final Set<QuestHelperQuest> open = EnumSet.noneOf(QuestHelperQuest.class);
	private final Set<QuestHelperQuest> lockedAtStart = EnumSet.noneOf(QuestHelperQuest.class);
	private final Set<QuestHelperQuest> claiming;
	private final Set<Skill> preferred;
	private final Set<Skill> usable;
	/** Use rewards in hand whenever they are enough, even if later rewards would fit the gap more closely. */
	private final boolean handFirst;
	private final Map<Skill, Goal> goals = new EnumMap<>(Skill.class);
	/** Set quest XP for each skill, with the XP the player had just before it. */
	private final Map<Skill, Map<Contribution, Integer>> questXp = new EnumMap<>(Skill.class);
	private final List<Reward> rewards = new ArrayList<>();
	private final List<Reward> pool = new ArrayList<>();
	private final List<QuestHelperQuest> completed = new ArrayList<>();
	private List<Integer> combatXp;
	private Map<Skill, Integer> combatLevels;
	private int questPoints;
	private Journey journey;

	CapeJourney(Map<Skill, Integer> experience, Set<QuestHelperQuest> unfinished, int questPoints,
		Map<QuestLampPlan.Reward, Integer> held, Set<Skill> usable, Set<Skill> preferred,
		boolean useToday, boolean handFirst)
	{
		this.handFirst = handFirst;
		for (Skill skill : Skill.values()) if (skill != OVERALL) start.put(skill, experience.getOrDefault(skill, 0));
		xp.putAll(start);
		open.addAll(unfinished);
		lockedAtStart.addAll(unfinished);
		this.questPoints = questPoints;
		this.usable = usable;
		this.preferred = Set.copyOf(preferred);
		for (var quest : open)
			CapeRewards.LEVELS.getOrDefault(quest, Map.of()).forEach((skill, level) -> {
				if (xp(skill) < Experience.getXpForLevel(level)) aim(skill, level, quest);
			});
		held.forEach((reward, count) -> {
			for (int i = 0; i < Math.min(count, reward.maximumCount); i++)
				earn(new Reward(reward, null, reward.xp, reward.minimumLevel, skillsFor(reward, useToday)));
		});
		// The dialogue already offers this reward, so do not count it again when the quest ends.
		claiming = held.keySet().stream().filter(reward -> reward.itemId < 0 && reward.checkpoint != null)
			.map(reward -> reward.checkpoint.quest).collect(Collectors.toSet());
	}

	Plan plan()
	{
		// A star claims the rewards in hand straight away, even if set XP would get there later.
		while (spendOnStars());
		while (true)
		{
			finishOpenQuests();
			if (open.isEmpty()) break;
			if (!spendOnStars()) openNextQuest();
		}
		if (journey == null) journey = new Journey(List.copyOf(completed), questPoints, null);
		spendSpares();
		return new Plan(needs(), readyChoices(), upcomingChoices(), preferred, recommendations(), journey);
	}

	private int xp(Skill skill)
	{
		return xp.get(skill);
	}

	private static Set<Skill> allowed(Set<Skill> skills, Set<Skill> usable)
	{
		var allowed = EnumSet.noneOf(Skill.class);
		allowed.addAll(usable);
		allowed.remove(OVERALL);
		if (!skills.isEmpty()) allowed.retainAll(skills);
		return allowed;
	}

	/** The skills a held reward may go to. With {@code useToday}, skills that are too low for it only count when no other will do. */
	private Set<Skill> skillsFor(QuestLampPlan.Reward reward, boolean useToday)
	{
		var skills = allowed(reward.allowedSkills, usable);
		var today = skills.stream().filter(skill -> usableNow(skill, reward.minimumLevel)).collect(Collectors.toSet());
		return useToday && !today.isEmpty() ? today : skills;
	}

	private void earn(Reward reward)
	{
		rewards.add(reward);
		pool.add(reward);
	}

	private Goal aim(Skill skill, int level, QuestHelperQuest quest)
	{
		var goal = goals.computeIfAbsent(skill, key -> new Goal());
		if (level > goal.level)
		{
			goal.level = level;
			goal.quest = quest;
		}
		return goal;
	}

	// Quests

	private void finishOpenQuests()
	{
		boolean opened = true;
		while (opened)
		{
			opened = false;
			for (var quest : List.copyOf(open))
			{
				if (!reachable(quest) || questPoints < CapeRewards.REQUIRED_POINTS.get(quest) || !missing(quest).isEmpty()) continue;
				finish(quest);
				opened = true;
			}
		}
	}

	private boolean reachable(QuestHelperQuest quest)
	{
		return Collections.disjoint(CapeRewards.PREREQUISITES.getOrDefault(quest, Set.of()), open);
	}

	private void finish(QuestHelperQuest quest)
	{
		open.remove(quest);
		completed.add(quest);
		questPoints += CapeRewards.QUEST_POINTS.getOrDefault(quest, 0);
		CapeRewards.FIXED_XP.getOrDefault(quest, Map.of()).forEach((skill, amount) -> {
			questXp.computeIfAbsent(skill, key -> new LinkedHashMap<>()).put(new Contribution(quest, amount), xp(skill));
			xp.merge(skill, amount, Integer::sum);
		});
		if (claiming.contains(quest)) return;
		for (var award : CapeRewards.AWARDS)
			if (award.getQuest() == quest)
				for (int i = 0; i < award.getCount(); i++)
					earn(new Reward(null, award, award.getXp(), award.getMinimumLevel(), allowed(award.getSkills(), xp.keySet())));
	}

	/** Skill levels that keep this quest from being finished. */
	private Map<Skill, Integer> missing(QuestHelperQuest quest)
	{
		var missing = new EnumMap<Skill, Integer>(Skill.class);
		CapeRewards.LEVELS.getOrDefault(quest, Map.of()).forEach((skill, level) -> {
			if (xp(skill) < Experience.getXpForLevel(level)) missing.put(skill, level);
		});
		if (quest == DREAM_MENTOR && combat(levels()) < DreamMentorProgress.REQUIRED_COMBAT)
			cheapestCombat().forEach((skill, level) -> missing.merge(skill, level, Math::max));
		if (quest == WHILE_GUTHIX_SLEEPS) guildLevels().forEach((skill, level) -> missing.merge(skill, level, Math::max));
		return missing;
	}

	private Map<Skill, Integer> levels()
	{
		var levels = new EnumMap<Skill, Integer>(Skill.class);
		xp.forEach((skill, amount) -> levels.put(skill, Experience.getLevelForXp(amount)));
		return levels;
	}

	private static int combat(Map<Skill, Integer> levels)
	{
		return Experience.getCombatLevel(real(levels, ATTACK), real(levels, STRENGTH), real(levels, DEFENCE),
			real(levels, HITPOINTS), real(levels, MAGIC), real(levels, RANGED), real(levels, PRAYER));
	}

	private static int real(Map<Skill, Integer> levels, Skill skill)
	{
		return Math.min(Experience.MAX_REAL_LEVEL, levels.get(skill));
	}

	private Map<Skill, Integer> cheapestCombat()
	{
		var now = DreamMentorProgress.COMBAT_SKILLS.stream().map(this::xp).collect(Collectors.toList());
		if (!now.equals(combatXp))
		{
			combatLevels = findCheapestCombat();
			combatXp = now;
		}
		return combatLevels;
	}

	private Map<Skill, Integer> findCheapestCombat()
	{
		Map<Skill, Integer> best = Map.of();
		long least = Long.MAX_VALUE;
		for (var style : List.of(MELEE, RANGE, CASTING))
		{
			var levels = levels();
			var raised = new EnumMap<Skill, Integer>(Skill.class);
			while (combat(levels) < DreamMentorProgress.REQUIRED_COMBAT)
			{
				Skill next = style.keySet().stream().filter(skill -> levels.get(skill) < Experience.MAX_REAL_LEVEL)
					.min(Comparator.<Skill>comparingDouble(skill -> stepXp(skill, levels.get(skill)) / style.get(skill))
						.thenComparing(Comparator.naturalOrder())).orElse(null);
				if (next == null) break;
				raised.put(next, levels.merge(next, 1, Integer::sum));
			}
			long cost = raised.entrySet().stream().mapToLong(gate -> Experience.getXpForLevel(gate.getValue()) - xp(gate.getKey())).sum();
			if (combat(levels) >= DreamMentorProgress.REQUIRED_COMBAT && cost < least)
			{
				least = cost;
				best = raised;
			}
		}
		return best;
	}

	private int stepXp(Skill skill, int level)
	{
		return Experience.getXpForLevel(level + 1) - Math.max(xp(skill), Experience.getXpForLevel(level));
	}

	private Map<Skill, Integer> guildLevels()
	{
		var levels = levels();
		var raised = new EnumMap<Skill, Integer>(Skill.class);
		if (levels.get(ATTACK) >= Experience.MAX_REAL_LEVEL || levels.get(STRENGTH) >= Experience.MAX_REAL_LEVEL) return raised;
		while (levels.get(ATTACK) + levels.get(STRENGTH) < GUILD_LEVELS)
		{
			Skill next = stepXp(ATTACK, levels.get(ATTACK)) <= stepXp(STRENGTH, levels.get(STRENGTH)) ? ATTACK : STRENGTH;
			raised.put(next, levels.merge(next, 1, Integer::sum));
		}
		return raised;
	}

	// Rewards

	private boolean spendOnStars()
	{
		if (pool.isEmpty() || preferred.isEmpty()) return false;
		// With several stars, the one that opens a quest soonest goes first. Otherwise the largest gap does.
		var targets = new ArrayList<SkillGap>();
		var later = new ArrayList<SkillGap>();
		for (var quest : open)
			if (reachable(quest) && questPoints >= CapeRewards.REQUIRED_POINTS.get(quest))
				missing(quest).forEach((skill, level) -> {
					if (preferred.contains(skill)) targets.add(gap(quest, skill, level));
				});
		targets.sort(Comparator.comparingInt(SkillGap::getXpAfterRewards));
		for (Skill skill : preferred)
		{
			var goal = goals.get(skill);
			if (goal != null && xp(skill) < Experience.getXpForLevel(goal.level)) later.add(gap(goal.quest, skill, goal.level));
		}
		later.sort(Comparator.comparingInt(SkillGap::getXpAfterRewards).reversed().thenComparing(SkillGap::getSkill));
		targets.addAll(later);
		for (var target : targets)
		{
			var chosen = choose(target.getSkill(), Experience.getXpForLevel(target.getLevel()), pool);
			if (chosen.isEmpty()) continue;
			chosen.forEach(reward -> spend(reward, target.getSkill(), target.getLevel(), target.getCheckpoint().quest));
			return true;
		}
		return false;
	}

	private SkillGap gap(QuestHelperQuest quest, Skill skill, int level)
	{
		return new SkillGap(CapeRewards.FIRST_STOPS.get(quest), skill, level,
			Math.max(0, Experience.getXpForLevel(level) - xp(skill)));
	}

	private void openNextQuest()
	{
		var attempts = open.stream().filter(this::reachable).filter(quest -> questPoints >= CapeRewards.REQUIRED_POINTS.get(quest))
			.map(quest -> new Attempt(quest, missing(quest))).collect(Collectors.toCollection(ArrayList::new));
		attempts.forEach(attempt -> attempt.levels.forEach((skill, level) ->
			attempt.needed += Experience.getXpForLevel(level) - xp(skill)));
		attempts.sort(Comparator.<Attempt>comparingInt(attempt -> attempt.needed).thenComparing(attempt -> attempt.quest));
		int available = pool.stream().mapToInt(reward -> reward.xp).sum();
		Attempt next = null;
		for (var attempt : attempts)
		{
			// The rest need more XP, so even every reward together could not beat this one.
			if (next != null && attempt.needed - available >= next.training) break;
			tryRewards(attempt);
			if (next == null || attempt.training < next.training) next = attempt;
			if (next.training == 0) break;
		}
		if (next == null)
		{
			// Quest points come only from quests, so nothing here can be trained or bought with a reward.
			var waiting = open.stream().filter(this::reachable)
				.min(Comparator.<QuestHelperQuest>comparingInt(CapeRewards.REQUIRED_POINTS::get).thenComparing(Comparator.naturalOrder()))
				.orElseThrow(() -> new IllegalStateException("Quest prerequisites form a loop: " + open));
			int required = CapeRewards.REQUIRED_POINTS.get(waiting);
			if (journey == null)
				journey = new Journey(List.copyOf(completed), questPoints, new Blocker(waiting, List.of(), null, required));
			questPoints = Math.max(questPoints, required);
			return;
		}
		for (var choice : next.spent.entrySet())
			spend(choice.getKey(), choice.getValue(), next.levels.get(choice.getValue()), next.quest);
		if (next.training > 0) train(next);
	}

	private void tryRewards(Attempt attempt)
	{
		var levels = attempt.levels;
		var left = new ArrayList<>(pool);
		// Skills that few rewards can go to choose first, then the smallest gaps.
		levels.keySet().stream().sorted(Comparator.<Skill>comparingInt(skill -> pool.stream()
			.filter(reward -> accepts(reward, skill)).mapToInt(reward -> reward.xp).sum())
			.thenComparingInt(skill -> Experience.getXpForLevel(levels.get(skill)) - xp(skill))
			.thenComparing(Comparator.naturalOrder())).forEachOrdered(skill -> {
				int target = Experience.getXpForLevel(levels.get(skill));
				var chosen = choose(skill, target, left);
				left.removeAll(chosen);
				chosen.forEach(reward -> attempt.spent.put(reward, skill));
				attempt.training += Math.max(0, target - xp(skill) - chosen.stream().mapToInt(reward -> reward.xp).sum());
			});
	}

	private boolean accepts(Reward reward, Skill skill)
	{
		return reward.skills.contains(skill) && !open.contains(UNLOCKED_BY.get(skill));
	}

	/** Picks rewards that take a skill to {@code target} XP, or everything usable when that is not enough. */
	private List<Reward> choose(Skill skill, int target, List<Reward> available)
	{
		var chosen = pick(skill, target, available);
		if (chosen.stream().allMatch(reward -> reward.held != null)) return chosen;
		// A reward in hand works now, so use it instead of one still to be earned when it costs no more.
		var inHand = pick(skill, target, available.stream().filter(reward -> reward.held != null).collect(Collectors.toList()));
		return reaches(skill, target, inHand) && (handFirst || total(inHand) <= total(chosen) && breadth(inHand) <= breadth(chosen))
			? inHand : chosen;
	}

	private static int total(List<Reward> chosen)
	{
		return chosen.stream().mapToInt(reward -> reward.xp).sum();
	}

	private static int breadth(List<Reward> chosen)
	{
		return chosen.stream().mapToInt(reward -> reward.skills.size()).max().orElse(0);
	}

	private List<Reward> pick(Skill skill, int target, List<Reward> available)
	{
		var left = available.stream().filter(reward -> accepts(reward, skill)).collect(Collectors.toCollection(ArrayList::new));
		var chosen = new ArrayList<Reward>();
		int total = xp(skill);
		// Rewards with fewer uses go first. Held ones win ties because the player can act on them now.
		var narrow = Comparator.<Reward>comparingInt(reward -> reward.skills.size());
		var held = Comparator.<Reward, Boolean>comparing(reward -> reward.held == null);
		while (total < target)
		{
			int gap = target - total;
			int level = Experience.getLevelForXp(total);
			var next = left.stream().filter(reward -> reward.minimumLevel <= level && reward.xp <= gap)
				.min(narrow.thenComparing(Comparator.<Reward>comparingInt(reward -> reward.xp).reversed()).thenComparing(held))
				.or(() -> left.stream().filter(reward -> reward.minimumLevel <= level)
					.min(Comparator.<Reward>comparingInt(reward -> reward.xp).thenComparing(narrow).thenComparing(held)))
				.orElse(null);
			if (next == null) return chosen;
			chosen.add(next);
			left.remove(next);
			total += next.xp;
		}
		// The reward that closed the gap can make earlier picks unnecessary.
		for (var reward : chosen.stream().sorted(narrow.reversed()).collect(Collectors.toList()))
		{
			var fewer = new ArrayList<>(chosen);
			fewer.remove(reward);
			if (reaches(skill, target, fewer)) chosen.remove(reward);
		}
		return chosen;
	}

	private boolean reaches(Skill skill, int target, List<Reward> chosen)
	{
		int total = xp(skill);
		for (var reward : chosen)
		{
			if (Experience.getLevelForXp(total) < reward.minimumLevel) return false;
			total += reward.xp;
		}
		return total >= target;
	}

	private void spend(Reward reward, Skill skill, int level, QuestHelperQuest quest)
	{
		aim(skill, level, quest).choiceXp += reward.xp;
		assign(reward, skill);
		reward.target = gap(quest, skill, level);
		heldUp(skill, level, quest);
	}

	private void assign(Reward reward, Skill skill)
	{
		pool.remove(reward);
		xp.merge(skill, reward.xp, Integer::sum);
		reward.skill = skill;
		reward.order = rewards.size() - pool.size();
	}

	private void heldUp(Skill skill, int level, QuestHelperQuest quest)
	{
		var goal = goals.get(skill);
		if (goal.first == null) goal.first = new Milestone(quest, level);
	}

	private void train(Attempt attempt)
	{
		var reached = List.copyOf(completed);
		int points = questPoints;
		boolean combat = attempt.quest == DREAM_MENTOR && combat(levels()) < DreamMentorProgress.REQUIRED_COMBAT;
		var missing = new ArrayList<Missing>();
		attempt.levels.forEach((skill, level) -> {
			int target = Experience.getXpForLevel(level);
			int trained = 0;
			while (xp(skill) < target)
			{
				// Train only as far as the next reward that needs a higher level, then use it.
				int from = xp(skill);
				int stop = pool.stream().filter(reward -> accepts(reward, skill)).mapToInt(reward -> Experience.getXpForLevel(reward.minimumLevel))
					.filter(needed -> needed > from && needed < target).min().orElse(target);
				aim(skill, level, attempt.quest).trainingXp += stop - from;
				heldUp(skill, level, attempt.quest);
				trained += stop - from;
				xp.put(skill, stop);
				choose(skill, target, pool).forEach(reward -> spend(reward, skill, level, attempt.quest));
			}
			if (trained > 0) missing.add(new Missing(skill, level, trained));
		});
		if (journey == null) journey = new Journey(reached, points, new Blocker(attempt.quest, List.copyOf(missing),
			combat ? DreamMentorProgress.REQUIRED_COMBAT : null, null));
	}

	private void spendSpares()
	{
		for (var reward : List.copyOf(pool))
		{
			var skills = reward.skills.stream().filter(skill -> accepts(reward, skill)).collect(Collectors.toList());
			var lowest = Comparator.<Skill>comparingInt(this::xp).thenComparing(Comparator.naturalOrder());
			// If no skill is high enough yet, keep the reward for the closest one.
			skills.stream().filter(skill -> Experience.getLevelForXp(xp(skill)) >= reward.minimumLevel).min(lowest)
				.or(() -> skills.stream().max(lowest)).ifPresent(skill -> assign(reward, skill));
		}
	}

	// Results

	private List<SkillNeed> needs()
	{
		return goals.entrySet().stream().map(entry -> {
			var skill = entry.getKey();
			var goal = entry.getValue();
			return new SkillNeed(skill, start.get(skill), goal.level, goal.quest,
				questXp.getOrDefault(skill, Map.of()).entrySet().stream()
				.filter(source -> source.getValue() < Experience.getXpForLevel(goal.level)).map(Map.Entry::getKey)
				.sorted(Comparator.comparingInt(Contribution::getXp).reversed().thenComparing(Contribution::getQuest))
				.collect(Collectors.toUnmodifiableList()), goal.choiceXp, goal.trainingXp,
				goal.first == null || goal.first.getLevel() == goal.level ? null : goal.first);
		}).sorted(Comparator.comparing((SkillNeed need) -> !preferred.contains(need.getSkill()))
			.thenComparing(Comparator.comparingInt(SkillNeed::getTrainingXp).reversed()).thenComparing(SkillNeed::getSkill))
			.collect(Collectors.toUnmodifiableList());
	}

	/** Whether a held reward can go to its skill today. The plan may count on quests or training that come first. */
	private boolean usableNow(Reward reward)
	{
		return usableNow(reward.skill, reward.minimumLevel);
	}

	private boolean usableNow(Skill skill, int minimumLevel)
	{
		return usable.contains(skill) && !lockedAtStart.contains(UNLOCKED_BY.get(skill))
			&& Experience.getLevelForXp(start.get(skill)) >= minimumLevel;
	}

	private List<Choice> readyChoices()
	{
		var choices = new ArrayList<Choice>();
		for (var type : QuestLampPlan.Reward.values())
		{
			var same = rewards.stream().filter(reward -> reward.held == type).collect(Collectors.toList());
			if (!same.isEmpty()) choices.add(choice(type.title(), type.xp, type.minimumLevel, same));
		}
		return List.copyOf(choices);
	}

	private List<Choice> upcomingChoices()
	{
		var choices = new ArrayList<Choice>();
		for (var award : CapeRewards.AWARDS)
		{
			var same = rewards.stream().filter(reward -> reward.award == award).collect(Collectors.toList());
			if (!same.isEmpty()) choices.add(choice(award.getQuest().getName(), award.getXp(), award.getMinimumLevel(), same));
		}
		return List.copyOf(choices);
	}

	private Choice choice(String name, int amount, int minimumLevel, List<Reward> same)
	{
		var needed = new EnumMap<Skill, Integer>(Skill.class);
		var spare = new EnumMap<Skill, Integer>(Skill.class);
		var keep = new EnumMap<Skill, Integer>(Skill.class);
		for (var reward : same)
		{
			if (reward.skill == null) continue;
			(reward.held != null && !usableNow(reward) ? keep : reward.target == null ? spare : needed)
				.merge(reward.skill, 1, Integer::sum);
		}
		return new Choice(name, amount, Collections.unmodifiableMap(needed), Collections.unmodifiableMap(spare),
			Collections.unmodifiableMap(keep), minimumLevel);
	}

	private List<QuestLampPlan.Recommendation> recommendations()
	{
		// A dialogue offers one choice at a time, so the next one can use the XP observed after the first.
		var dialogues = EnumSet.noneOf(QuestLampPlan.Reward.class);
		return rewards.stream().filter(reward -> reward.held != null && reward.skill != null && usableNow(reward))
			.sorted(Comparator.comparing((Reward reward) -> reward.held).thenComparingInt(reward -> reward.order))
			.filter(reward -> reward.held.itemId >= 0 || dialogues.add(reward.held))
			.map(reward -> {
				var target = reward.target != null ? reward.target
					: new SkillGap(null, reward.skill, Experience.getLevelForXp(start.get(reward.skill)), 0);
				return new QuestLampPlan.Recommendation(reward.held, reward.xp, target, target.getXpAfterRewards());
			})
			.collect(Collectors.toUnmodifiableList());
	}
}
