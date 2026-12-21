package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The game selects one set of five locations after the player hears Valdez's story. */
final class GhostlyRobesProgress
{
	static final List<Integer> RINGS = List.of(ItemID.FD_RING_VISIBILITY, ItemID.RING_OF_SHADOWS, ItemID.RING_OF_SHADOWS_UNCHARGED);
	static final List<Integer> AMULETS = List.of(ItemID.AMULET_OF_GHOSTSPEAK, ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED);
	static final List<Integer> SPEAK = ItemCollections.GHOSTSPEAK.getItems();
	static final List<Integer> ROBES = List.of(ItemID.SECRET_GHOST_TOP, ItemID.SECRET_GHOST_GLOVES, ItemID.SECRET_GHOST_BOOTS,
		ItemID.SECRET_GHOST_BOTTOM, ItemID.SECRET_GHOST_HAT, ItemID.SECRET_GHOST_CLOAK);
	static final List<String> ROBE_NAMES = List.of("ghostly robe top", "ghostly gloves", "ghostly boots",
		"ghostly robe bottom", "ghostly hood", "ghostly cloak");
	private static final List<List<Stop>> ROUTES = List.of(
		List.of(CURSE_RENNARD_SHIP, CURSE_KHARRIM_ALTAR, CURSE_LENNISSA_ENTRANA, CURSE_DHALAK_TOWER, CURSE_VIGGORA_CASTLE),
		List.of(CURSE_RENNARD_BANDITS, CURSE_KHARRIM_GRAVEYARD, CURSE_LENNISSA_SARIM, CURSE_DHALAK_MONASTERY, CURSE_VIGGORA_SLAYER),
		List.of(CURSE_RENNARD_DESERT, CURSE_KHARRIM_MAZE, CURSE_LENNISSA_GNOMES, CURSE_DHALAK_PARTY, CURSE_VIGGORA_DUNGEON));
	private static final List<Integer> STORIES = List.of(VarbitID.SECRET_GHOST1_BACKSTORY, VarbitID.SECRET_GHOST2_BACKSTORY,
		VarbitID.SECRET_GHOST3_BACKSTORY, VarbitID.SECRET_GHOST4_BACKSTORY, VarbitID.SECRET_GHOST5_BACKSTORY,
		VarbitID.SECRET_GHOST6_BACKSTORY);
	static final WorldPoint EDGEVILLE_TRAPDOOR = new WorldPoint(3097, 3468, 0);

	private final List<Stop> route;
	private final boolean[] told = new boolean[STORIES.size()];
	private final IntPredicate owns;
	private final WorldPoint player;
	final boolean finished;
	final boolean storesKnown;
	final boolean ring;
	final boolean amulet;
	final boolean speaking;
	final boolean hasClaimedRing;

	GhostlyRobesProgress(Client client, TripSupplies.Snapshot items, IntPredicate owns, WorldPoint player,
		boolean questFinished, boolean desertTreasureFinished)
	{
		this.owns = owns;
		this.player = player;
		int path = client.getVarbitValue(VarbitID.SECRET_GHOST_RANDOMISER);
		route = path >= 1 && path <= ROUTES.size() ? ROUTES.get(path - 1) : List.of();
		for (int i = 0; i < told.length; i++) told[i] = client.getVarbitValue(STORIES.get(i)) > 0;
		finished = questFinished || told[told.length - 1];
		storesKnown = items != null && (!items.bankAccess || items.bank.isPresent());
		ring = RINGS.stream().anyMatch(owns::test);
		amulet = AMULETS.stream().anyMatch(owns::test);
		speaking = SPEAK.stream().anyMatch(owns::test);
		hasClaimedRing = desertTreasureFinished || client.getVarbitValue(VarbitID.FD_SHADOWWARRIOR_QUEST) >= 3;
	}

	boolean needsAmulet()
	{
		return !speaking || !amulet && !finished && !told[3] && route.contains(CURSE_LENNISSA_ENTRANA);
	}

	Stop finish()
	{
		return route.isEmpty() ? null : route.get(route.size() - 1);
	}

	List<Stop> remaining()
	{
		if (finished) return ROBES.stream().anyMatch(id -> !owns.test(id)) ? List.of(CURSE_RECLAIM) : List.of();
		var stops = new ArrayList<Stop>();
		if (!told[0] || route.isEmpty()) stops.add(CURSE_VALDEZ);
		boolean entrana = RegionalRoute.entranaIsland(player);
		for (int i = 0; i < route.size(); i++)
		{
			Stop next = route.get(i);
			if (next == CURSE_LENNISSA_ENTRANA)
			{
				if (!told[i + 1] && (!entrana || !told[2])) stops.add(CURSE_SAIL);
				if (!told[i + 1]) stops.add(next);
				if (!told[i + 1] || entrana) stops.add(CURSE_RETURN);
			}
			else if (!told[i + 1])
			{
				stops.add(next);
			}
		}
		if (!route.isEmpty() && storesKnown)
		{
			for (int i = 0; i < told.length; i++)
			{
				if (told[i] && !owns.test(ROBES.get(i)))
				{
					stops.add(CURSE_RECLAIM);
					break;
				}
			}
		}
		return stops;
	}

	boolean staysInside(Stop stop)
	{
		return stop == CURSE_VIGGORA_DUNGEON && inEarthWarriors(player)
			|| RegionalRoute.entranaIsland(player) && (stop == CURSE_LENNISSA_ENTRANA || stop == CURSE_RETURN);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inEarthWarriors(point) ? EDGEVILLE_TRAPDOOR : point;
	}

	private static boolean inEarthWarriors(WorldPoint point)
	{
		return LunarProgress.in(point, 3097, 9966, 3141, 10009);
	}
}
