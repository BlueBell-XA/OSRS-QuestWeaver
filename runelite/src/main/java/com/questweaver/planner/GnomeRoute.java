package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;
import static net.runelite.api.QuestState.*;

/** Routes the gnome quest chain and the nearby Waterfall visits from the observed resumable boundaries. */
final class GnomeRoute
{
	static final Stop GRAND_TREE_HAND_IN = GRAND_STONE;
	static final Stop TREE_VILLAGE_HAND_IN = TREE_REWARD;
	private static final List<Stop> VILLAGE = List.of(TREE_VILLAGE, TREE_LOGS, TREE_TRACKERS, TREE_FIRST_ORB,
		TREE_WARLORD, TREE_REWARD);
	private static final List<Stop> GRAND = List.of(GRAND_START, GRAND_HAZELMERE, GRAND_REPORT, GRAND_GLOUGH,
		GRAND_ESCAPE, GRAND_SHIPYARD, GRAND_ANITA, GRAND_PLANS, GRAND_TWIGS, GRAND_WATCHTOWER, GRAND_DEMON, GRAND_STONE);
	private static final List<Stop> FALLS = List.of(FALL_START, FALL_BOOK, FALL_PEBBLE, FALL_TOMB, FALL_ENTRY,
		FALL_PILLARS, FALL_CHALICE);
	private static final List<Stop> EYES = List.of(EYES_START, EYES_HAZELMERE, EYES_REPAIR, EYES_MACHINE,
		EYES_CREATURES, EYES_REPORT);
	static final int GRAND_MAGIC_XP = 2150;

	final QuestState village;
	final QuestState grand;
	final QuestState falls;
	final QuestState eyes;
	final MonkeyRoute monkey;
	final int grandStage;
	final int fallsStage;
	final int eyesStage;
	private final int villageStage;
	private final int agility;
	private final int agilityXp;
	private final int baseMagic;
	private final int magicXp;
	private final int construction;
	private final int constructionXp;
	private final TripSupplies.Snapshot items;
	private final WorldPoint position;

	GnomeRoute(Client client, TripSupplies.Snapshot items, WorldPoint position)
	{
		this(client, items, position, false);
	}

	GnomeRoute(Client client, TripSupplies.Snapshot items, WorldPoint position, boolean zooMonkeyDelivered)
	{
		village = TREE_GNOME_VILLAGE.getState(client);
		grand = THE_GRAND_TREE.getState(client);
		falls = WATERFALL_QUEST.getState(client);
		eyes = THE_EYES_OF_GLOUPHRIE.getState(client);
		villageStage = village == IN_PROGRESS ? TREE_GNOME_VILLAGE.getVar(client) : 0;
		grandStage = grand == IN_PROGRESS ? THE_GRAND_TREE.getVar(client) : 0;
		fallsStage = falls == IN_PROGRESS ? WATERFALL_QUEST.getVar(client) : 0;
		eyesStage = eyes == IN_PROGRESS ? THE_EYES_OF_GLOUPHRIE.getVar(client) : 0;
		agility = client.getBoostedSkillLevel(Skill.AGILITY);
		agilityXp = client.getSkillExperience(Skill.AGILITY);
		baseMagic = client.getRealSkillLevel(Skill.MAGIC);
		magicXp = client.getSkillExperience(Skill.MAGIC);
		construction = client.getRealSkillLevel(Skill.CONSTRUCTION);
		constructionXp = client.getSkillExperience(Skill.CONSTRUCTION);
		this.items = items;
		this.position = position;
		monkey = new MonkeyRoute(client, items, position, zooMonkeyDelivered);
	}

	static boolean supports(Stop stop)
	{
		switch (stop.quest)
		{
			case TREE_GNOME_VILLAGE: case THE_GRAND_TREE: case WATERFALL_QUEST: case THE_EYES_OF_GLOUPHRIE:
			case MONKEY_MADNESS_I:
				return true;
			default:
				return false;
		}
	}

	HouseRoute.Plan extend(HouseRoute.Plan prior, Set<Stop> skipped)
	{
		return extend(prior, skipped, false);
	}

	HouseRoute.Plan extend(HouseRoute.Plan prior, Set<Stop> skipped, boolean yarloRewardAvailable)
	{
		var chains = new ArrayList<>(prior.chains);
		var blocked = new TreeMap<Stop, String>();
		blocked.putAll(prior.blocked);
		var requires = new TreeMap<Stop, Set<Stop>>();
		requires.putAll(prior.requires);
		var skillGaps = new ArrayList<>(prior.skillGaps);
		if (village != FINISHED)
		{
			add(chains, VILLAGE, villageStage, skipped, 0, 1, 3, 6, 7, 8);
		}
		if (grand != FINISHED)
		{
			List<Stop> remaining = remaining(GRAND, grandStage, 0, 10, 20, 30, 70, 80, 90, 100, 110, 120, 130, 140);
			int watchtower = remaining.indexOf(GRAND_WATCHTOWER);
			boolean mustClimbAgain = watchtower < 0 && !inGrandTunnels(position) && !inWatchtower(position);
			if (agility < 25 && (watchtower >= 0 || mustClimbAgain) && !inWatchtower(position))
			{
				int allowed = Math.max(0, watchtower);
				var gated = remaining.subList(allowed, remaining.size());
				int xpToBase = Math.max(0, Experience.getXpForLevel(25) - agilityXp);
				String reason = "Reach Agility 25 before climbing the watchtower. Temporary boosts count."
					+ (xpToBase > 0 ? " Base level 25 is " + xpToBase + " XP away." : "");
				gated.forEach(stop -> blocked.put(stop, reason));
				if (xpToBase > 0 && !gated.isEmpty() && !skipped.contains(gated.get(0)))
				{
					skillGaps.add(new SkillGap(gated.get(0), Skill.AGILITY, 25, xpToBase));
				}
				remaining = remaining.subList(0, allowed);
			}
			LumbridgeTrip.addRemaining(chains, remaining, skipped);
		}
		if (falls != FINISHED)
		{
			LumbridgeTrip.addRemaining(chains, FALLS.subList(fallsIndex(), FALLS.size()), skipped);
		}
		monkey.extend(chains, blocked, requires, skipped, grand == FINISHED, village == FINISHED);
		if (eyes != FINISHED)
		{
			boolean grandScheduled = chains.stream().anyMatch(chain -> chain.contains(GRAND_TREE_HAND_IN));
			boolean grandNeeded = eyes == NOT_STARTED && grand != FINISHED;
			var remaining = remaining(EYES, eyesStage, 0, 5, 15, 25, 36, 50);
			if (grandNeeded && !grandScheduled)
			{
				remaining.forEach(stop -> blocked.put(stop, "Finish The Grand Tree."));
				return new HouseRoute.Plan(chains, requires, blocked, skillGaps);
			}
			if (eyesStage < 15 && baseMagic < 46)
			{
				int xpNeeded = Math.max(0, Experience.getXpForLevel(46) - magicXp - (grandScheduled ? GRAND_MAGIC_XP : 0));
				if (xpNeeded > 0 || !grandScheduled)
				{
					remaining = gateEyes(remaining, EYES_HAZELMERE, Skill.MAGIC, 46, xpNeeded, blocked, skillGaps, skipped);
				}
			}
			if (eyesStage < 25 && construction < 5 && remaining.contains(EYES_REPAIR))
			{
				int xpNeeded = Math.max(0, Experience.getXpForLevel(5) - constructionXp);
				int scheduled = yarloRewardAvailable ? RegionalRoute.rewards(DADDYS_HOME).get(Skill.CONSTRUCTION) : 0;
				if (scheduled > 0 && scheduled >= xpNeeded)
				{
					requires.put(EYES_REPAIR, Set.of(DAD_FINISH));
				}
				else
				{
					remaining = gateEyes(remaining, EYES_REPAIR, Skill.CONSTRUCTION, 5, xpNeeded - scheduled, blocked, skillGaps, skipped);
				}
			}
			if (!remaining.isEmpty() && !skipped.contains(remaining.get(0)) && grandNeeded)
			{
				requires.put(remaining.get(0), Set.of(GRAND_TREE_HAND_IN));
			}
			LumbridgeTrip.addRemaining(chains, remaining, skipped);
		}
		return new HouseRoute.Plan(chains, requires, blocked, skillGaps);
	}

	private static List<Stop> gateEyes(List<Stop> remaining, Stop checkpoint, Skill skill, int level, int xpNeeded,
		Map<Stop, String> blocked, List<SkillGap> skillGaps, Set<Stop> skipped)
	{
		int index = remaining.indexOf(checkpoint);
		String reason = SkillGap.describe(skill, level, xpNeeded) + ".";
		remaining.subList(index, remaining.size()).forEach(stop -> blocked.put(stop, reason));
		if (xpNeeded > 0 && !skipped.contains(checkpoint)) skillGaps.add(new SkillGap(checkpoint, skill, level, xpNeeded));
		return remaining.subList(0, index);
	}

	private int fallsIndex()
	{
		if (fallsStage < 3)
		{
			return fallsStage < 2 ? 0 : 1;
		}
		if (inside(position, 2599, 9890, 2608, 9916))
		{
			return 6;
		}
		if (inFalls(position))
		{
			return 5;
		}
		if (fallsStage >= 5 || has(ItemID.GLARIALS_URN_FULL_WATERFALL_QUEST) && has(ItemID.GLARIALS_AMULET_WATERFALL_QUEST))
		{
			return 4;
		}
		return has(ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST) || inside(position, 2524, 9801, 2557, 9849) ? 3 : 2;
	}

	private boolean has(int id)
	{
		return items != null && (items.carried(id) > 0 || items.banked(id) > 0
			|| items.equipment.stream().anyMatch(item -> item.itemId == id));
	}

	Stop interiorStop(List<List<Stop>> chains)
	{
		Stop monkeyInterior = monkey.interiorStop();
		if (monkeyInterior != null && chains.stream().anyMatch(chain -> chain.get(0) == monkeyInterior))
		{
			return monkeyInterior;
		}
		return chains.stream().map(chain -> chain.get(0)).filter(stop -> {
			switch (stop.quest)
			{
				case WATERFALL_QUEST:
					return falls == IN_PROGRESS && (inFalls(position) || inside(position, 2524, 9801, 2557, 9849)
						|| inside(position, 2497, 9552, 2559, 9593) || inside(position, 2510, 3462, 2515, 3482));
				case THE_GRAND_TREE:
					return grand == IN_PROGRESS && (inGrandTunnels(position) || inWatchtower(position) || nearShipyard(position));
				case THE_EYES_OF_GLOUPHRIE:
					return eyes == IN_PROGRESS && inside(position, 2379, 9806, 2415, 9832);
				default:
					return false;
			}
		}).findFirst().orElse(null);
	}

	private static boolean nearShipyard(WorldPoint point)
	{
		// The quest glider crashes west of the gate, outside the foreman's fenced area.
		return inside(point, 2800, 2960, 3007, 3105);
	}

	static boolean atQuestGlider(WorldPoint point)
	{
		return point != null && point.getPlane() == 3 && inside(point, 2438, 3478, 2493, 3511);
	}

	static boolean inFalls(WorldPoint point)
	{
		return inside(point, 2556, 9861, 2608, 9920);
	}

	static boolean inGrandTunnels(WorldPoint point)
	{
		return inside(point, 2431, 9856, 2500, 9920);
	}

	private static boolean inWatchtower(WorldPoint point)
	{
		return point != null && point.getPlane() == 2 && inside(point, 2482, 3459, 2491, 3469);
	}

	private static boolean inside(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}

	private static void add(List<List<Stop>> chains, List<Stop> stops, int stage, Set<Stop> skipped, int... milestones)
	{
		LumbridgeTrip.addRemaining(chains, remaining(stops, stage, milestones), skipped);
	}

	private static List<Stop> remaining(List<Stop> stops, int stage, int... milestones)
	{
		int index = milestones.length - 1;
		while (index > 0 && stage < milestones[index])
		{
			index--;
		}
		return stops.subList(index, stops.size());
	}
}
