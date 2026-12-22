package com.questweaver.planner;

import com.questhelper.questinfo.QuestHelperQuest;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.coords.WorldPoint;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static net.runelite.api.QuestState.*;

final class RunecraftRoute
{
	static final Stop MYSTERIES_HAND_IN = RETURN_NOTES;
	static final Stop ABYSS_HAND_IN = ABYSS_RETURN;
	static final int MYSTERIES_REWARD = 500;
	static final int ABYSS_REWARD = 1000;
	static final int TEMPLE_REWARD = 5000;
	static final int TEMPLE_START_XP = Experience.getXpForLevel(10);

	private static final int[] READING_VARBITS = {
		VarbitID.RCU_ESSENCESPOT_AUBURY, VarbitID.RCU_ESSENCESPOT_WIZARDSTOWER, VarbitID.RCU_ESSENCESPOT_CROMPERTY,
		VarbitID.RCU_ESSENCESPOT_BRIMSTAIL, VarbitID.RCU_ESSENCESPOT_WIZARDSGUILD
	};
	private static final List<Stop> READING_STOPS = List.of(ABYSS_AUBURY, ABYSS_SEDRIDOR, ABYSS_CROMPERTY);
	private static final List<Stop> TEMPLE_STOPS = List.of(TEMPLE_START, TEMPLE_TEA, TEMPLE_ABYSS, TEMPLE_RETURN,
		TEMPLE_TOWER, TEMPLE_TUTORIAL, TEMPLE_FINISH);

	final QuestState abyss;
	final QuestState temple;
	final int abyssProgress;
	final int templeProgress;
	final int runecraftXp;
	final boolean hasBaseLevel;
	final boolean herbertTeleportUsed;
	final boolean towerTeleportUsed;
	final List<Stop> abyssStops;
	final List<Stop> templeStops;

	private RunecraftRoute(Client client)
	{
		var enter = QuestHelperQuest.ENTER_THE_ABYSS;
		var eye = QuestHelperQuest.TEMPLE_OF_THE_EYE;
		abyss = enter.getState(client);
		temple = eye.getState(client);
		abyssProgress = abyss == IN_PROGRESS ? enter.getVar(client) : 0;
		templeProgress = temple == IN_PROGRESS ? eye.getVar(client) : 0;
		runecraftXp = Math.max(0, client.getSkillExperience(Skill.RUNECRAFT));
		hasBaseLevel = client.getRealSkillLevel(Skill.RUNECRAFT) >= 10 && runecraftXp >= TEMPLE_START_XP;
		herbertTeleportUsed = client.getVarbitValue(VarbitID.TOTE_ABYSS_TELEPORT_USED) != 0;
		towerTeleportUsed = client.getVarbitValue(VarbitID.TOTE_TOWER_TELEPORT_USED) != 0;

		int readings = 0;
		if (abyssProgress == 2)
		{
			for (int index = 0; index < READING_VARBITS.length; index++)
			{
				if (client.getVarbitValue(READING_VARBITS[index]) != 0)
				{
					readings |= 1 << index;
				}
			}
		}
		abyssStops = abyssStops(abyss, abyssProgress, readings);
		templeStops = templeStops(temple, templeProgress);
	}

	static RunecraftRoute observe(Client client)
	{
		return new RunecraftRoute(client);
	}

	static List<Stop> abyssStops(QuestState state, int progress, int readings)
	{
		if (state == FINISHED)
		{
			return List.of();
		}
		var stops = new ArrayList<Stop>();
		if (state == NOT_STARTED || progress < 1)
		{
			stops.add(ABYSS_CONTACT);
		}
		if (progress < 2)
		{
			stops.add(ABYSS_ORB);
		}
		int readingsNeeded = progress < 3 ? 3 - Integer.bitCount(readings) : 0;
		for (int index = 0; index < READING_STOPS.size() && readingsNeeded > 0; index++)
		{
			if ((readings & (1 << index)) == 0)
			{
				stops.add(READING_STOPS.get(index));
				readingsNeeded--;
			}
		}
		stops.add(ABYSS_HAND_IN);
		return List.copyOf(stops);
	}

	static List<Stop> templeStops(QuestState state, int progress)
	{
		if (state == FINISHED)
		{
			return List.of();
		}
		int index = progress < 10 ? 0 : progress < 25 ? 1 : progress < 45 ? 2
			: progress < 60 ? 3 : progress < 100 ? 4 : progress < 125 ? 5 : 6;
		return TEMPLE_STOPS.subList(index, TEMPLE_STOPS.size());
	}

	List<List<Stop>> extend(List<List<Stop>> chains, QuestState rune, Set<Stop> skipped)
	{
		var result = new ArrayList<>(chains);
		var runecraft = new ArrayList<Stop>();
		if (rune != FINISHED)
		{
			int index = 0;
			while (index < result.size() && result.get(index).get(0).quest != QuestHelperQuest.RUNE_MYSTERIES)
			{
				index++;
			}
			if (index == result.size() || !result.get(index).contains(MYSTERIES_HAND_IN))
			{
				// A skipped Rune Mysteries prerequisite closes the chain for this itinerary.
				return chains;
			}
			runecraft.addAll(result.remove(index));
		}
		runecraft.addAll(abyssStops);
		if (temple == IN_PROGRESS || hasBaseLevel
			|| abyss != FINISHED && templeStartForecast(rune) >= TEMPLE_START_XP)
		{
			runecraft.addAll(templeStops);
		}
		LumbridgeTrip.addRemaining(result, List.copyOf(runecraft), skipped);
		return List.copyOf(result);
	}

	List<Stop> unscheduled(List<List<Stop>> chains)
	{
		var scheduled = new ArrayList<Stop>();
		chains.forEach(scheduled::addAll);
		return templeStops.stream().filter(stop -> !scheduled.contains(stop))
			.collect(java.util.stream.Collectors.toUnmodifiableList());
	}

	int templeStartForecast(QuestState rune)
	{
		// Finishing a quest replaces its projection with the XP that the game reports.
		return runecraftXp + (rune == FINISHED ? 0 : MYSTERIES_REWARD) + (abyss == FINISHED ? 0 : ABYSS_REWARD);
	}

	String notice(QuestState rune, Stop current)
	{
		if (temple == FINISHED)
		{
			return "";
		}
		if (abyss == FINISHED && temple == NOT_STARTED && !hasBaseLevel)
		{
			int missing = Math.max(0, TEMPLE_START_XP - runecraftXp);
			return missing > 0 ? "Temple of the Eye needs " + missing + " more Runecraft XP (base level 10)."
				: "Waiting for the game to confirm base Runecraft level 10.";
		}
		if (current != null && (current.quest == QuestHelperQuest.RUNE_MYSTERIES || current.quest == QuestHelperQuest.ENTER_THE_ABYSS)
			&& !hasBaseLevel)
		{
			return "Projected Runecraft at Temple of the Eye: " + templeStartForecast(rune)
				+ " XP. The quest needs " + TEMPLE_START_XP + " live XP.";
		}
		if (current != null && current.quest == QuestHelperQuest.TEMPLE_OF_THE_EYE)
		{
			return "Completion projects " + TEMPLE_REWARD + " Runecraft XP. Tutorial XP updates live.";
		}
		return "";
	}

	int progress(Stop stop)
	{
		return stop.quest == QuestHelperQuest.ENTER_THE_ABYSS ? abyssProgress : templeProgress;
	}

	WorldPoint abyssApproach(WorldPoint player)
	{
		if (interiorStop(player) == TEMPLE_ABYSS) return null;
		return herbertTeleportUsed ? LumbridgeTrip.WILDERNESS_MAGE : LumbridgeTrip.VARROCK_MAGE;
	}

	Stop interiorStop(WorldPoint point)
	{
		if (temple == IN_PROGRESS && point != null)
		{
			if (templeProgress >= 25 && templeProgress < 55 && within(point, 3010, 4803, 3070, 4862))
			{
				return templeProgress < 45 ? TEMPLE_ABYSS : TEMPLE_RETURN;
			}
			if (templeProgress >= 100 && templeProgress < 125 && (within(point, 2370, 5627, 2425, 5682)
				|| within(point, 2433, 5698, 2495, 5760) || within(point, 2757, 4818, 2804, 4860)))
			{
				return TEMPLE_TUTORIAL;
			}
		}
		return null;
	}

	static String location(Stop stop, WorldPoint point)
	{
		if (within(point, 3010, 4803, 3070, 4862))
		{
			return "Inner Abyss";
		}
		if (point.distanceTo2D(LumbridgeTrip.WILDERNESS_MAGE) < 8)
		{
			return "Wilderness north of Edgeville";
		}
		if (point.distanceTo2D(LumbridgeTrip.PERSTEN) < 12)
		{
			return TEMPLE_START.location;
		}
		if (point.distanceTo2D(LumbridgeTrip.TOWER) < 15 || within(point, 3094, 9553, 3125, 9582))
		{
			return "Wizards' Tower";
		}
		if (point.distanceTo2D(LumbridgeTrip.VARROCK_MAGE) < 8)
		{
			return ABYSS_ORB.location;
		}
		if (within(point, 3266, 3404, 3277, 3417))
		{
			return "Varrock east gate tea stall";
		}
		return stop.location;
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}

	static boolean isRunecraftContinuation(Stop stop)
	{
		return stop.quest == QuestHelperQuest.ENTER_THE_ABYSS || stop.quest == QuestHelperQuest.TEMPLE_OF_THE_EYE;
	}
}
