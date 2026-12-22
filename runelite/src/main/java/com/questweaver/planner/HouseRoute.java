package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static net.runelite.api.QuestState.*;

final class HouseRoute
{
	static final int TOWER_MINING_XP = 500;
	static final Stop CLIENT_HAND_IN = KOUREND_FINISH;
	private static final Set<QuestHelperQuest> QUESTS = EnumSet.of(THE_QUEEN_OF_THIEVES, THE_DEPTHS_OF_DESPAIR,
		THE_ASCENT_OF_ARCEUUS, THE_FORSAKEN_TOWER, TALE_OF_THE_RIGHTEOUS);

	private static final List<Definition> DEFINITIONS = List.of(
		new Definition(THE_QUEEN_OF_THIEVES, Map.of(Skill.THIEVING, 20),
			List.of(QUEEN_START, QUEEN_EVIDENCE, QUEEN_HAND_IN), 0, 10, 11),
		new Definition(THE_DEPTHS_OF_DESPAIR, Map.of(Skill.AGILITY, 18),
			List.of(DEPTHS_START, DEPTHS_BOOK, DEPTHS_CAVE, DEPTHS_RETURN), 0, 2, 4, 10),
		new Definition(THE_ASCENT_OF_ARCEUUS, Map.of(Skill.HUNTER, 12),
			List.of(ASCENT_MORI, ASCENT_COUNCIL, ASCENT_RETURN, ASCENT_TOWER, ASCENT_TASAKAAL, ASCENT_TRACK,
				ASCENT_DEVICE, ASCENT_FINISH), 0, 1, 2, 3, 7, 8, 12, 13),
		new Definition(THE_FORSAKEN_TOWER, Map.of(),
			List.of(TOWER_START, TOWER_UNDOR, TOWER_PUZZLES, TOWER_HAMMER, TOWER_REPORT), 0, 2, 3, 9, 10),
		new Definition(TALE_OF_THE_RIGHTEOUS, Map.of(Skill.STRENGTH, 16, Skill.MINING, 10),
			List.of(TALE_START, TALE_ARCHIVE, TALE_RIMOR, TALE_PERMISSION, TALE_EXPEDITION, TALE_REPORT,
				TALE_SEARCH, TALE_FINISH), 0, 1, 5, 6, 7, 14, 15, 16)
	);

	static Set<QuestHelperQuest> quests()
	{
		return Set.copyOf(QUESTS);
	}

	final boolean clientComplete;
	final boolean towerComplete;
	final int mining;
	final int cooking;
	private final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
	private final Map<QuestHelperQuest, QuestState> states = new EnumMap<>(QuestHelperQuest.class);
	private final Map<QuestHelperQuest, Integer> progress = new EnumMap<>(QuestHelperQuest.class);
	private final boolean hammerAvailable;

	HouseRoute(Client client, QuestState clientState, TripSupplies.Snapshot items)
	{
		clientComplete = clientState == FINISHED;
		mining = client.getRealSkillLevel(Skill.MINING);
		cooking = client.getRealSkillLevel(Skill.COOKING);
		hammerAvailable = items != null && (items.carried(ItemID.LOVAQUEST_HAMMER) > 0 || items.banked(ItemID.LOVAQUEST_HAMMER) > 0);
		for (Definition definition : DEFINITIONS)
		{
			var state = definition.quest.getState(client);
			states.put(definition.quest, state);
			progress.put(definition.quest, state == IN_PROGRESS ? definition.quest.getVar(client) : 0);
			for (Skill skill : definition.levels.keySet())
			{
				levels.put(skill, client.getRealSkillLevel(skill));
				xp.put(skill, client.getSkillExperience(skill));
			}
		}
		towerComplete = states.get(THE_FORSAKEN_TOWER) == FINISHED;
	}

	static boolean supports(Stop stop)
	{
		return QUESTS.contains(stop.quest);
	}

	boolean completed(QuestHelperQuest quest)
	{
		return states.get(quest) == FINISHED;
	}

	int progress(Stop stop)
	{
		return progress.get(stop.quest);
	}

	List<Definition> awaitingSkillRewards(Plan plan)
	{
		return DEFINITIONS.stream().filter(definition -> plan.skillGaps.stream()
			.anyMatch(gap -> gap.getCheckpoint() == definition.stops.get(0))).collect(java.util.stream.Collectors.toList());
	}

	int baseLevel(Skill skill)
	{
		return levels.get(skill);
	}

	int observedXp(Skill skill)
	{
		return xp.get(skill);
	}

	static final class Plan
	{
		final List<List<Stop>> chains;
		final Map<Stop, Set<Stop>> requires;
		final Map<Stop, String> blocked;
		final List<SkillGap> skillGaps;

		Plan(List<List<Stop>> chains, Map<Stop, Set<Stop>> requires, Map<Stop, String> blocked)
		{
			this(chains, requires, blocked, List.of());
		}

		Plan(List<List<Stop>> chains, Map<Stop, Set<Stop>> requires, Map<Stop, String> blocked,
			List<SkillGap> skillGaps)
		{
			this.chains = List.copyOf(chains);
			this.requires = Map.copyOf(requires);
			this.blocked = Map.copyOf(blocked);
			this.skillGaps = List.copyOf(skillGaps);
		}
	}

	Plan extend(List<List<Stop>> existing, Set<Stop> skipped)
	{
		var chains = new ArrayList<>(existing);
		var requires = new TreeMap<Stop, Set<Stop>>();
		var blocked = new TreeMap<Stop, String>();
		var skillGaps = new ArrayList<SkillGap>();
		boolean clientPlanned = contains(existing, CLIENT_HAND_IN);
		for (Definition definition : DEFINITIONS)
		{
			List<Stop> outstanding = remaining(definition);
			if (outstanding.isEmpty())
			{
				continue;
			}
			Stop head = outstanding.get(0);
			if (!clientComplete && !clientPlanned)
			{
				block(outstanding, blocked, "Complete Client of Kourend.");
				continue;
			}

			var dependencies = new TreeSet<Stop>();
			if (!clientComplete)
			{
				dependencies.add(CLIENT_HAND_IN);
			}
			if (states.get(definition.quest) == NOT_STARTED)
			{
				var missing = new ArrayList<String>();
				definition.levels.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(gate -> {
					Skill skill = gate.getKey();
					int level = gate.getValue();
					if (levels.get(skill) >= level)
					{
						return;
					}
					int deficit = Experience.getXpForLevel(level) - xp.get(skill);
					if (deficit <= 0)
					{
						missing.add("Wait for base " + skill.getName() + " " + level);
						return;
					}
					// Only credit the fixed award if its hand-in survives the current route and skip choices.
					if (skill == Skill.MINING && contains(chains, TOWER_REPORT))
					{
						deficit -= TOWER_MINING_XP;
						if (deficit <= 0)
						{
							dependencies.add(TOWER_REPORT);
							return;
						}
					}
					missing.add(SkillGap.describe(skill, level, deficit));
					if (!skipped.contains(head))
					{
						skillGaps.add(new SkillGap(head, skill, level, deficit));
					}
				});
				if (!missing.isEmpty())
				{
					block(outstanding, blocked, String.join(". ", missing) + ".");
					continue;
				}
			}
			LumbridgeTrip.addRemaining(chains, outstanding, skipped);
			if (!dependencies.isEmpty() && !skipped.contains(head))
			{
				requires.put(head, dependencies);
			}
		}
		return new Plan(chains, requires, blocked, skillGaps);
	}

	private static void block(List<Stop> stops, Map<Stop, String> blocked, String reason)
	{
		stops.forEach(stop -> blocked.put(stop, reason));
	}

	private static boolean contains(List<List<Stop>> chains, Stop stop)
	{
		return chains.stream().anyMatch(chain -> chain.contains(stop));
	}

	private List<Stop> remaining(Definition definition)
	{
		if (states.get(definition.quest) == FINISHED)
		{
			return List.of();
		}
		int observed = progress.get(definition.quest);
		int index = definition.boundaries.length - 1;
		while (index > 0 && observed < definition.boundaries[index])
		{
			index--;
		}
		if (definition.quest == THE_FORSAKEN_TOWER && observed == 8 && hammerAvailable)
		{
			index++;
		}
		return definition.stops.subList(index, definition.stops.size());
	}

	Stop interiorStop(WorldPoint point, List<List<Stop>> chains)
	{
		if (point == null)
		{
			return null;
		}
		for (List<Stop> chain : chains)
		{
			Stop stop = chain.get(0);
			if (supports(stop) && interior(stop.quest, point))
			{
				return stop;
			}
		}
		return null;
	}

	private static boolean interior(QuestHelperQuest quest, WorldPoint p)
	{
		switch (quest)
		{
			case THE_QUEEN_OF_THIEVES:
				return within(p, 1728, 10115, 1814, 10177);
			case THE_DEPTHS_OF_DESPAIR:
				return within(p, 1644, 9793, 1728, 9851) || within(p, 1670, 9742, 1701, 9763);
			case THE_ASCENT_OF_ARCEUUS:
				return within(p, 1280, 10185, 1338, 10239)
					|| p.getPlane() == 1 && within(p, 1576, 3815, 1597, 3826);
			case THE_FORSAKEN_TOWER:
				return within(p, 1373, 10210, 1390, 10236)
					|| p.getPlane() > 0 && within(p, 1375, 3817, 1388, 3830);
			case TALE_OF_THE_RIGHTEOUS:
				return within(p, 1538, 10186, 1591, 10237) || within(p, 1157, 9928, 1205, 9977);
			default:
				return false;
		}
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}

	static final class Definition
	{
		final QuestHelperQuest quest;
		final Map<Skill, Integer> levels;
		final List<Stop> stops;
		final int[] boundaries;

		Definition(QuestHelperQuest quest, Map<Skill, Integer> levels, List<Stop> stops, int... boundaries)
		{
			this.quest = quest;
			this.levels = levels;
			this.stops = stops;
			this.boundaries = boundaries;
		}
	}
}
