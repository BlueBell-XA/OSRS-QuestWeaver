package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import static com.questhelper.questinfo.QuestHelperQuest.A_PORCINE_OF_INTEREST;
import static com.questhelper.questinfo.QuestHelperQuest.CHILDREN_OF_THE_SUN;
import static com.questhelper.questinfo.QuestHelperQuest.CLIENT_OF_KOUREND;
import static com.questhelper.questinfo.QuestHelperQuest.PERILOUS_MOON;
import static com.questhelper.questinfo.QuestHelperQuest.SHADOWS_OF_CUSTODIA;
import static com.questhelper.questinfo.QuestHelperQuest.THE_EYES_OF_GLOUPHRIE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_GRAND_TREE;
import static com.questhelper.questinfo.QuestHelperQuest.THE_HEART_OF_DARKNESS;
import static com.questhelper.questinfo.QuestHelperQuest.TREE_GNOME_VILLAGE;
import static com.questhelper.questinfo.QuestHelperQuest.TWILIGHTS_PROMISE;
import static com.questhelper.questinfo.QuestHelperQuest.WATERFALL_QUEST;
import static com.questhelper.questinfo.QuestHelperQuest.X_MARKS_THE_SPOT;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.Experience;
import net.runelite.api.Client;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import static net.runelite.api.Skill.*;

/** The reviewed Slayer forecast, using fixed rewards and separately selected, eligible lamps. */
public final class SlayerForecast
{
	private static final int TARGET = Experience.getXpForLevel(56);
	private static final List<Source> SOURCES = List.of(
		regionalSource(PERILOUS_MOON, CHILDREN_OF_THE_SUN, TWILIGHTS_PROMISE),
		regionalSource(SHADOWS_OF_CUSTODIA, CHILDREN_OF_THE_SUN),
		regionalSource(THE_HEART_OF_DARKNESS, CHILDREN_OF_THE_SUN, TWILIGHTS_PROMISE),
		regionalSource(A_PORCINE_OF_INTEREST),
		new Source(X_MARKS_THE_SPOT, Map.of(SLAYER, 300), true, Set.of(), Map.of())
	);
	private static final Set<QuestHelperQuest> PATH_PREREQUISITES = Set.of(
		THE_EYES_OF_GLOUPHRIE, THE_GRAND_TREE, WATERFALL_QUEST, TREE_GNOME_VILLAGE);
	private static final Map<Skill, Integer> PATH_OTHER_SKILLS = Map.of(
		STRENGTH, 60, THIEVING, 56, RANGED, 47, AGILITY, 45);

	private SlayerForecast() {}

	private static Source regionalSource(QuestHelperQuest quest, QuestHelperQuest... prerequisites)
	{
		return new Source(quest, RegionalRoute.rewards(quest), false, Set.of(prerequisites), RegionalRoute.requirements(quest));
	}

	static Set<QuestHelperQuest> finishedInputs(Client client)
	{
		Set<QuestHelperQuest> inputs = EnumSet.copyOf(PATH_PREREQUISITES);
		for (Source source : SOURCES)
		{
			inputs.add(source.quest);
			inputs.addAll(source.prerequisites);
		}
		inputs.removeIf(quest -> quest.getState(client) != QuestState.FINISHED);
		return inputs;
	}

	public static Forecast forecast(Map<Skill, Integer> experience, Set<QuestHelperQuest> finished, boolean useLamp)
	{
		return forecast(experience, finished, useLamp, false);
	}

	static Forecast forecast(Map<Skill, Integer> experience, Set<QuestHelperQuest> finished, boolean useLamp,
		boolean heldLamp)
	{
		return forecast(experience, finished, useLamp, heldLamp, false, 0);
	}

	static Forecast forecast(Map<Skill, Integer> experience, Set<QuestHelperQuest> finished, boolean useLamp,
		boolean heldLamp, boolean useKourendLamps, int heldKourendLamps)
	{
		int confirmed = experience.getOrDefault(SLAYER, 0);
		Map<Skill, Integer> projected = new EnumMap<>(Skill.class);
		projected.putAll(experience);
		List<Source> available = new ArrayList<>(SOURCES);
		available.removeIf(source -> (finished.contains(source.quest) && !(source.lamp && heldLamp))
			|| (source.lamp && !useLamp) || !finished.containsAll(source.prerequisites));
		if (useKourendLamps && finished.contains(X_MARKS_THE_SPOT))
		{
			int count = finished.contains(CLIENT_OF_KOUREND) ? Math.max(0, Math.min(2, heldKourendLamps)) : 2;
			if (count > 0)
			{
				available.add(new Source(CLIENT_OF_KOUREND, Map.of(SLAYER, count * 500), true, Set.of(), Map.of()));
			}
		}
		List<Source> order = new ArrayList<>();
		// Sources are ordered by useful award. Recheck gates after each award, including a newly reachable Shadows.
		while (projected.getOrDefault(SLAYER, 0) < TARGET)
		{
			Source next = available.stream()
				.filter(source -> meets(source.levels, projected))
				.findFirst().orElse(null);
			if (next == null)
			{
				break;
			}
			available.remove(next);
			next.rewards.forEach((skill, xp) -> projected.merge(skill, xp, Integer::sum));
			order.add(next);
		}
		Map<Skill, Integer> gates = new EnumMap<>(Skill.class);
		gates.put(SLAYER, 56);
		gates.putAll(PATH_OTHER_SKILLS);
		var skills = gates.entrySet().stream().map(gate -> new SkillGate(gate.getKey(), gate.getValue(),
			experience.getOrDefault(gate.getKey(), 0), projected.getOrDefault(gate.getKey(), 0),
			order.stream().filter(source -> source.rewards.containsKey(gate.getKey()))
				.map(source -> new Contribution(source.quest, source.rewards.get(gate.getKey()), source.lamp))
				.collect(Collectors.toUnmodifiableList()))).collect(Collectors.toUnmodifiableList());
		var prerequisites = PATH_PREREQUISITES.stream().filter(quest -> !finished.contains(quest))
			.sorted(java.util.Comparator.comparing(QuestHelperQuest::getName)).collect(Collectors.toUnmodifiableList());
		return new Forecast(confirmed, projected.getOrDefault(SLAYER, 0), List.copyOf(order),
			prerequisites.isEmpty() && meets(PATH_OTHER_SKILLS, projected), skills, prerequisites);
	}

	private static boolean meets(Map<Skill, Integer> requirements, Map<Skill, Integer> experience)
	{
		return requirements.entrySet().stream().allMatch(gate ->
			experience.getOrDefault(gate.getKey(), 0)
				>= Experience.getXpForLevel(gate.getValue()));
	}

	public static final class Source
	{
		public final QuestHelperQuest quest;
		public final int slayerXp;
		public final boolean lamp;
		final Map<Skill, Integer> rewards;
		final Set<QuestHelperQuest> prerequisites;
		final Map<Skill, Integer> levels;

		private Source(QuestHelperQuest quest, Map<Skill, Integer> rewards, boolean lamp,
			Set<QuestHelperQuest> prerequisites, Map<Skill, Integer> levels)
		{
			this.quest = quest;
			this.slayerXp = rewards.get(SLAYER);
			this.rewards = rewards;
			this.lamp = lamp;
			this.prerequisites = prerequisites;
			this.levels = levels;
		}
	}

	@Value
	public static class Contribution
	{
		QuestHelperQuest quest;
		int xp;
		boolean lamp;
	}

	@Value
	public static class SkillGate
	{
		Skill skill;
		int level;
		int confirmed;
		int projected;
		List<Contribution> contributions;

		public int target()
		{
			return Experience.getXpForLevel(level);
		}

		public int trainingXp()
		{
			return Math.max(0, target() - projected);
		}
	}

	@Value
	public static class Forecast
	{
		public final int confirmed;
		public final int projected;
		public final List<Source> order;
		public final boolean otherPathGatesMet;
		public final List<SkillGate> skills;
		public final List<QuestHelperQuest> prerequisites;

		public int trainingXp()
		{
			return Math.max(0, TARGET - projected);
		}
	}
}
