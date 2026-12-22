package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.runelite.api.Client;
import net.runelite.api.QuestState;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questhelper.questinfo.QuestHelperQuest.MONKEY_MADNESS_I;
import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Monkey Madness I progress from game flags and available quest items. */
final class MonkeyRoute
{
	private static final List<Stop> STOPS = List.of(MM_START, MM_SHIPYARD, MM_ORDERS, MM_DAERO, MM_HANGAR, MM_CROSSING,
		MM_GARKOR, MM_AMULET_PARTS, MM_BAR, MM_AMULET, MM_TALISMAN, MM_GREEGREE, MM_ZOO, MM_AUDIENCE, MM_SIGIL,
		MM_DEMON, MM_REWARD);
	private static final Set<Stop> APE_STOPS = Set.of(MM_CROSSING, MM_GARKOR, MM_AMULET_PARTS, MM_BAR,
		MM_AMULET, MM_TALISMAN, MM_GREEGREE, MM_AUDIENCE, MM_SIGIL);
	private static final WorldPoint DAERO_SURFACE = new WorldPoint(2466, 3495, 0);
	private static final WorldPoint ZOOKNOCK_ENTRANCE = new WorldPoint(2763, 2703, 0);
	final QuestState state;
	final int stage;
	private final int caranock;
	private final int narnode;
	private final int daero;
	private final int garkor;
	private final int zooknock;
	private final WorldPoint player;
	private final TripSupplies.Snapshot supplies;
	private final boolean zooMonkeyDelivered;

	MonkeyRoute(Client client, TripSupplies.Snapshot supplies, WorldPoint player)
	{
		this(client, supplies, player, false);
	}

	MonkeyRoute(Client client, TripSupplies.Snapshot supplies, WorldPoint player, boolean zooMonkeyDelivered)
	{
		state = MONKEY_MADNESS_I.getState(client);
		boolean active = state == QuestState.IN_PROGRESS;
		stage = active ? MONKEY_MADNESS_I.getVar(client) : 0;
		caranock = active ? client.getVarbitValue(VarbitID.MM_CARANOCK) : 0;
		narnode = active ? client.getVarbitValue(VarbitID.MM_NARNODE) : 0;
		daero = active ? client.getVarbitValue(VarbitID.MM_DAERO) : 0;
		garkor = active ? client.getVarbitValue(VarbitID.MM_GARKOR) : 0;
		zooknock = active ? client.getVarbitValue(VarbitID.MM_ZOOKNOCK) : 0;
		this.player = player;
		this.supplies = supplies;
		this.zooMonkeyDelivered = zooMonkeyDelivered;
	}

	void extend(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires, Set<Stop> skipped,
		boolean grandComplete, boolean villageComplete)
	{
		if (state == QuestState.FINISHED)
		{
			return;
		}
		if (state == QuestState.NOT_STARTED)
		{
			var prerequisites = new TreeSet<Stop>();
			if (!grandComplete)
			{
				prerequisites.add(GnomeRoute.GRAND_TREE_HAND_IN);
			}
			if (!villageComplete)
			{
				prerequisites.add(GnomeRoute.TREE_VILLAGE_HAND_IN);
			}
			for (Stop prerequisite : prerequisites)
			{
				if (chains.stream().noneMatch(chain -> chain.contains(prerequisite)))
				{
					STOPS.forEach(stop -> blocked.put(stop, "Finish " + prerequisite.quest.getName() + "."));
					return;
				}
			}
			if (!prerequisites.isEmpty() && !skipped.contains(MM_START))
			{
				requires.put(MM_START, prerequisites);
			}
		}
		int index = STOPS.indexOf(current());
		LumbridgeTrip.addRemaining(chains, STOPS.subList(index, STOPS.size()), skipped);
	}

	Stop current()
	{
		switch (stage)
		{
			case 0: return MM_START;
			case 1: case 2:
				if (caranock < 3)
				{
					return MM_SHIPYARD;
				}
				if (narnode < 7)
				{
					return MM_ORDERS;
				}
				return daero < 5 ? MM_DAERO : daero < 6 ? MM_HANGAR : MM_CROSSING;
			case 3:
				if (garkor < 2)
				{
					return MM_GARKOR;
				}
				if (has(ItemID.MM_MONKEY_TALISMAN) || has(ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_MONKEY)
					|| inTunnel(player) && has(ItemID.MM_AMULET_OF_MONKEY_SPEAK))
				{
					return MM_GREEGREE;
				}
				if (has(ItemID.MM_AMULET_OF_MONKEY_SPEAK))
				{
					return MM_TALISMAN;
				}
				if (has(ItemID.MM_ENCHANTED_GOLD_BAR) || has(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING))
				{
					return MM_AMULET;
				}
				// The journal, rather than absence of a reagent in the bag, identifies individual hand-ins.
				if (has(ItemID.MM_MONKEY_DENTURES) && has(ItemID.MM_MONKEY_AMULET_MOULD)
					|| zooknock >= 5 && inTunnel(player))
				{
					return MM_BAR;
				}
				return MM_AMULET_PARTS;
			case 4:
				return zooMonkeyDelivered ? MM_SIGIL : carryingZooMonkey() ? MM_AUDIENCE : MM_ZOO;
			case 5:
				return garkor >= 6 || inArena(player) ? MM_DEMON : MM_SIGIL;
			default:
				return MM_REWARD;
		}
	}

	static boolean supports(Stop stop)
	{
		return stop.quest == MONKEY_MADNESS_I;
	}

	Stop interiorStop()
	{
		return state == QuestState.IN_PROGRESS && (local(player) || stage < 3 && nearShipyard(player)
			|| stage == 4 && carryingZooMonkey()) ? current() : null;
	}

	boolean carryingZooMonkey()
	{
		return supplies != null && supplies.carried(ItemID.MM_MONKEY_IN_BACKPACK) > 0;
	}

	static boolean audienceRoad(Stop stop, WorldPoint player)
	{
		return stop == MM_AUDIENCE && !local(player);
	}

	boolean walksZooMonkeyToDaero()
	{
		return carryingZooMonkey() && audienceRoad(MM_AUDIENCE, player);
	}

	boolean inZooknockTunnel()
	{
		return inTunnel(player);
	}

	boolean inDemonArena()
	{
		return inArena(player);
	}

	static boolean onApeAtoll(WorldPoint point)
	{
		return within(point, 2682, 2687, 2820, 2817);
	}

	static boolean inTunnel(WorldPoint point)
	{
		return within(point, 2690, 9088, 2813, 9149);
	}

	static boolean inArena(WorldPoint point)
	{
		return within(point, 2671, 9151, 2749, 9214);
	}

	static boolean nearShipyard(WorldPoint point)
	{
		return within(point, 2880, 2960, 3008, 3080);
	}

	private static boolean local(WorldPoint point)
	{
		return onApeAtoll(point) || inTunnel(point) || inArena(point) || within(point, 2752, 9156, 2818, 9219)
			|| within(point, 2883, 2693, 2941, 2747) || within(point, 2380, 9869, 2406, 9913)
			|| within(point, 2635, 4492, 2662, 4533);
	}

	/** Local stages use the active guide inside the island and its staging areas. */
	static WorldPoint approach(Stop stop, WorldPoint from)
	{
		if (stop == MM_DEMON)
		{
			return from;
		}
		if (APE_STOPS.contains(stop) && !local(from))
		{
			return DAERO_SURFACE;
		}
		return stop.destination;
	}

	static int crossingCost(Stop stop, WorldPoint from)
	{
		if (APE_STOPS.contains(stop) && !local(from))
		{
			return 100;
		}
		return 0;
	}

	static WorldPoint estimateEnd(Stop stop, WorldPoint from)
	{
		if (stop == MM_DEMON)
		{
			return onApeAtoll(from) ? from : ZOOKNOCK_ENTRANCE;
		}
		return stop.destination;
	}

	private boolean has(int id)
	{
		return supplies != null && (supplies.carried(id) > 0 || supplies.banked(id) > 0
			|| supplies.equipment.stream().anyMatch(item -> item.itemId == id));
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
