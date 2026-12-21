package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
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
import net.runelite.api.gameval.VarbitID;

import static com.questhelper.questinfo.QuestHelperQuest.A_KINGDOM_DIVIDED;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static net.runelite.api.QuestState.*;

final class KingdomRoute
{
	enum House
	{
		ARCEUUS(VarbitID.AKD_ARCEUUS_HELPED, List.of(DIV_SHIELDING, DIV_DOORS, DIV_ARCEUUS_REPORT), 8, 10, 12),
		HOSIDIUS(VarbitID.AKD_HOSIDIUS_HELPED, List.of(DIV_RESCUE, DIV_HOSIDIUS_REPORT), 8, 10),
		LOVAKENGJ(VarbitID.AKD_LOVAKENGJ_HELPED, List.of(DIV_FULLORE_LOVA, DIV_PRISON, DIV_DECLARATION, DIV_LOVA_REPORT), 4, 6, 14, 16),
		PISCARILIUS(VarbitID.AKD_PISCARILIUS_HELPED, List.of(DIV_NULLIFIER, DIV_CHASM, DIV_PISCARILIUS_REPORT), 8, 10, 12),
		SHAYZIEN(VarbitID.AKD_SHAYZIEN_HELPED, List.of(DIV_JOURNAL, DIV_SHAYZIEN_REPORT), 6, 8);

		final int varbit;
		final List<Stop> stops;
		private final int[] doneAt;

		House(int varbit, List<Stop> stops, int... doneAt)
		{
			this.varbit = varbit;
			this.stops = stops;
			this.doneAt = doneAt;
		}

		List<Stop> remaining(int progress)
		{
			int index = 0;
			while (index < doneAt.length && progress >= doneAt[index])
			{
				index++;
			}
			return stops.subList(index, stops.size());
		}
	}

	private static final List<Stop> PREFIX = List.of(DIV_START, DIV_SEARCH_HOME, DIV_FUGGY, DIV_JUDGE, DIV_JUDGE_REPORT,
		DIV_DIARY, DIV_READ_DIARY, DIV_FORTHOS, DIV_ICE, DIV_STATUES, DIV_SHACK, DIV_KAHT, DIV_EGG, DIV_TEMPLE, DIV_XAMPHUR,
		DIV_BURIAL, DIV_INVITE_ARCEUUS, DIV_INVITE_HOSIDIUS, DIV_INVITE_LOVAKENGJ, DIV_INVITE_PISCARILIUS,
		DIV_INVITE_SHAYZIEN, DIV_BRIEFINGS);
	private static final int[] PREFIX_PROGRESS = {0, 10, 12, 14, 20, 30, 34, 42, 54, 68, 78, 84, 88, 90, 96,
		106, 110, 112, 114, 116, 118, 120};
	private static final List<Stop> FINALE = List.of(DIV_CORONATION, DIV_FINISH);
	private static final Map<Stop, QuestHelperQuest> PREREQUISITES = Map.of(
		QUEEN_HAND_IN, QuestHelperQuest.THE_QUEEN_OF_THIEVES, DEPTHS_RETURN, QuestHelperQuest.THE_DEPTHS_OF_DESPAIR,
		ASCENT_FINISH, QuestHelperQuest.THE_ASCENT_OF_ARCEUUS, TOWER_REPORT, QuestHelperQuest.THE_FORSAKEN_TOWER,
		TALE_FINISH, QuestHelperQuest.TALE_OF_THE_RIGHTEOUS);

	static Set<Stop> prerequisiteStops()
	{
		return PREREQUISITES.keySet();
	}
	private static final Map<Skill, Integer> SKILLS = Map.of(Skill.AGILITY, 54, Skill.THIEVING, 52, Skill.WOODCUTTING, 52,
		Skill.HERBLORE, 50, Skill.MINING, 42, Skill.CRAFTING, 38, Skill.MAGIC, 35);

	final QuestState state;
	final int progress;
	final boolean standardSpellbook;
	private final Map<House, Integer> houseProgress = new EnumMap<>(House.class);
	private final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	private final Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
	private final Set<Stop> completed = new TreeSet<Stop>();
	private final boolean spokeToTomas;

	KingdomRoute(Client client, HouseRoute houses)
	{
		state = A_KINGDOM_DIVIDED.getState(client);
		progress = state == IN_PROGRESS ? A_KINGDOM_DIVIDED.getVar(client) : 0;
		standardSpellbook = client.getVarbitValue(VarbitID.SPELLBOOK) == 0;
		spokeToTomas = client.getVarbitValue(VarbitID.AKD_TOMAS_LIE) != 0;
		if (state != FINISHED)
		{
			for (House house : House.values())
			{
				houseProgress.put(house, progress >= 124 && progress < 134 ? client.getVarbitValue(house.varbit) : 0);
			}
			if (state == NOT_STARTED)
			{
				PREREQUISITES.forEach((stop, quest) -> {
					if (houses.completed(quest))
					{
						completed.add(stop);
					}
				});
				SKILLS.forEach((skill, level) -> {
					levels.put(skill, client.getRealSkillLevel(skill));
					xp.put(skill, client.getSkillExperience(skill));
				});
			}
		}
	}

	static boolean supports(Stop stop)
	{
		return stop.quest == A_KINGDOM_DIVIDED;
	}

	static House house(Stop stop)
	{
		for (House house : House.values())
		{
			if (house.stops.contains(stop))
			{
				return house;
			}
		}
		return null;
	}

	HouseRoute.Plan extend(HouseRoute.Plan base, Set<Stop> skipped)
	{
		if (state == FINISHED)
		{
			return base;
		}
		var chains = new ArrayList<>(base.chains);
		var requires = new TreeMap<Stop, Set<Stop>>();
		requires.putAll(base.requires);
		var locked = new TreeMap<Stop, String>();
		locked.putAll(base.blocked);
		var skillGaps = new ArrayList<>(base.skillGaps);
		var startNeeds = new TreeSet<Stop>();
		if (state == NOT_STARTED)
		{
			for (Stop stop : PREREQUISITES.keySet())
			{
				if (!completed.contains(stop))
				{
					startNeeds.add(stop);
				}
			}
			String blocker = startBlocker(base.chains, startNeeds, skipped.contains(DIV_START) ? new ArrayList<>() : skillGaps);
			if (!blocker.isEmpty())
			{
				PREFIX.forEach(stop -> locked.put(stop, blocker));
				for (House house : House.values())
				{
					house.stops.forEach(stop -> locked.put(stop, blocker));
				}
				FINALE.forEach(stop -> locked.put(stop, blocker));
				return new HouseRoute.Plan(chains, requires, locked, skillGaps);
			}
		}

		List<Stop> prefix = prefixRemaining();
		if (!prefix.isEmpty())
		{
			LumbridgeTrip.addRemaining(chains, prefix, skipped);
			if (!contains(chains, DIV_BRIEFINGS))
			{
			return new HouseRoute.Plan(chains, requires, locked, base.skillGaps);
			}
			require(requires, prefix.get(0), startNeeds);
		}

		var finalNeeds = new TreeSet<Stop>();
		boolean readyForFinale = true;
		if (progress < 134)
		{
			for (House house : House.values())
			{
				List<Stop> remaining = house.remaining(houseProgress.get(house));
				if (remaining.isEmpty())
				{
					continue;
				}
				LumbridgeTrip.addRemaining(chains, remaining, skipped);
				if (!prefix.isEmpty() && !skipped.contains(remaining.get(0)))
				{
					require(requires, remaining.get(0), Set.of(DIV_BRIEFINGS));
				}
				Stop report = remaining.get(remaining.size() - 1);
				if (contains(chains, report))
				{
					finalNeeds.add(report);
				}
				else
				{
					readyForFinale = false;
				}
			}
		}
		if (readyForFinale)
		{
			List<Stop> finale = progress >= 148 ? List.of(DIV_FINISH) : FINALE;
			LumbridgeTrip.addRemaining(chains, finale, skipped);
			if (!skipped.contains(finale.get(0)))
			{
				require(requires, finale.get(0), finalNeeds);
			}
		}
		return new HouseRoute.Plan(chains, requires, locked, base.skillGaps);
	}

	private List<Stop> prefixRemaining()
	{
		if (progress >= 134 || progress >= 124 && houseProgress.values().stream().noneMatch(stage -> stage == 0))
		{
			return List.of();
		}
		int observed = progress == 12 && !spokeToTomas ? 10 : progress == 10 && spokeToTomas ? 12 : progress;
		int index = PREFIX_PROGRESS.length - 1;
		while (index > 0 && observed < PREFIX_PROGRESS[index])
		{
			index--;
		}
		return PREFIX.subList(index, PREFIX.size());
	}

	private String startBlocker(List<List<Stop>> chains, Set<Stop> startNeeds, List<SkillGap> skillGaps)
	{
		var blockers = new ArrayList<String>();
		var projected = new EnumMap<Skill, Integer>(Skill.class);
		for (Stop stop : startNeeds)
		{
			if (contains(chains, stop))
			{
				RegionalRoute.completionRewards(stop).forEach((skill, amount) -> projected.merge(skill, amount, Integer::sum));
			}
			else
			{
				blockers.add("Finish " + stop.quest.getName());
			}
		}
		boolean prerequisitesPlanned = blockers.isEmpty();
		SKILLS.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(gate -> {
			Skill skill = gate.getKey();
			int level = gate.getValue();
			if (levels.get(skill) >= level)
			{
				return;
			}
			int scheduledXp = projected.getOrDefault(skill, 0);
			int needed = Experience.getXpForLevel(level) - xp.get(skill) - scheduledXp;
			if (needed > 0)
			{
				blockers.add(skill.getName() + " " + level + " (" + needed + " XP after planned rewards)");
				if (prerequisitesPlanned) skillGaps.add(new SkillGap(DIV_START, skill, level, needed));
			}
			else if (scheduledXp == 0)
			{
				blockers.add("Wait for base " + skill.getName() + " " + level);
			}
		});
		return blockers.isEmpty() ? "" : String.join(". ", blockers) + ".";
	}

	private static boolean contains(List<List<Stop>> chains, Stop stop)
	{
		return chains.stream().anyMatch(chain -> chain.contains(stop));
	}

	private static void require(Map<Stop, Set<Stop>> requires, Stop head, Set<Stop> prerequisites)
	{
		if (!prerequisites.isEmpty())
		{
			requires.put(head, Set.copyOf(prerequisites));
		}
	}

	boolean needsStandardSpellbook(Stop current)
	{
		return current == DIV_ICE && progress == 60 && !standardSpellbook;
	}

	int houseProgress(House house)
	{
		return houseProgress.getOrDefault(house, 0);
	}

	Stop interiorStop(WorldPoint point, List<List<Stop>> chains)
	{
		if (state != IN_PROGRESS || point == null)
		{
			return null;
		}
		var prefix = prefixRemaining();
		if (!prefix.isEmpty() && (within(point, 3026, 5895, 3047, 5943) || within(point, 1281, 10051, 1341, 10109)
			|| within(point, 1535, 10213, 1571, 10236) || within(point, 1181, 10262, 1200, 10270)))
		{
			return prefix.get(0);
		}
		House local = within(point, 1284, 10182, 1331, 10224) ? House.ARCEUUS
			: within(point, 1890, 9950, 1907, 9961) ? House.SHAYZIEN
			: within(point, 1422, 9935, 1448, 9968) ? House.LOVAKENGJ : null;
		return local == null ? null : chains.stream().map(chain -> chain.get(0))
			.filter(stop -> house(stop) == local).findFirst().orElse(null);
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
