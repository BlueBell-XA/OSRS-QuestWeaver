package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class PrinceAliProgress
{
	static final List<Integer> WATER = List.of(ItemID.BUCKET_WATER, ItemID.JUG_WATER);
	final int beersNeeded;
	private final int stage;
	private final boolean madeKey;
	private final boolean keliReturned;
	private final IntUnaryOperator owned;
	private final WorldPoint player;

	PrinceAliProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned, boolean keyEvidence)
	{
		this.stage = stage;
		this.player = player;
		this.owned = owned;
		madeKey = keyEvidence || has(ItemID.PRINCESKEY);
		// An initial conversation advances Joe to 31. Subsequent servings advance the quest towards 40.
		beersNeeded = stage >= 40 ? 0 : Math.max(0, Math.min(3, 34 - stage));
		keliReturned = stage >= 50 && stage < 100 && !inCell(player) && visibleKeli(client, player);
	}

	private boolean has(int itemId)
	{
		return owned.applyAsInt(itemId) > 0;
	}

	private static boolean visibleKeli(Client client, WorldPoint player)
	{
		if (player == null || player.distanceTo2D(ALI_TIE.destination) > 10) return false;
		var world = client.getTopLevelWorldView();
		if (world == null || world.npcs() == null) return false;
		for (var npc : world.npcs())
		{
			if (npc != null && (npc.getId() == NpcID.LADY_KELI_VIS || npc.getId() == NpcID.LADY_KELI)) return true;
		}
		return false;
	}

	static boolean inCell(WorldPoint player)
	{
		return player != null && player.getPlane() == 0 && player.getX() >= 3121 && player.getX() <= 3125
			&& player.getY() >= 3240 && player.getY() <= 3243;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<>(prefix());
		preparations().forEach(stops::addAll);
		stops.addAll(escape());
		return stops;
	}

	void addLanes(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires, Set<Stop> skipped)
	{
		var start = prefix();
		LumbridgeTrip.addRemaining(chains, start, skipped);
		if (start.stream().anyMatch(skipped::contains)) return;

		var prerequisites = new TreeSet<Stop>();
		if (!start.isEmpty()) prerequisites.add(start.get(start.size() - 1));
		boolean missingComponent = false;
		for (var branch : preparations())
		{
			LumbridgeTrip.addRemaining(chains, branch, skipped);
			if (!start.isEmpty() && !skipped.contains(branch.get(0)))
				requires.put(branch.get(0), Set.of(start.get(start.size() - 1)));
			missingComponent |= branch.stream().anyMatch(skipped::contains);
			prerequisites.add(branch.get(branch.size() - 1));
		}
		var escape = escape();
		if (missingComponent)
		{
			escape.forEach(stop -> blocked.put(stop, "Prepare the remaining rescue supplies before freeing Ali."));
			return;
		}
		if (!prerequisites.isEmpty() && !skipped.contains(escape.get(0)))
			requires.put(escape.get(0), prerequisites);
		LumbridgeTrip.addRemaining(chains, escape, skipped);
	}

	private List<Stop> prefix()
	{
		if (stage < 10) return List.of(ALI_START, ALI_OSMAN);
		if (stage < 20) return List.of(ALI_OSMAN);
		return List.of();
	}

	private List<List<Stop>> preparations()
	{
		if (stage >= 100) return List.of();
		var branches = new ArrayList<List<Stop>>();
		if (!has(ItemID.BLONDWIG))
		{
			var wig = new ArrayList<Stop>();
			if (!has(ItemID.PLAINWIG)) wig.add(ALI_WIG);
			if (!has(ItemID.YELLOWDYE)) wig.add(ALI_YELLOW);
			wig.add(ALI_DYE);
			branches.add(wig);
		}
		if (!has(ItemID.SKINPASTE)) branches.add(List.of(ALI_PASTE));
		if (!has(ItemID.PRINCESKEY) && !inCell(player))
		{
			if (madeKey) branches.add(List.of(ALI_REPLACE));
			else
			{
				boolean hasPrint = has(ItemID.KEYPRINT);
				WorldPoint departure = hasPrint ? player : ALI_PRINT.destination;
				Stop furnace = nearer(departure, ALI_KEY_EDGE, ALI_KEY_LUM) ? ALI_KEY_EDGE : ALI_KEY_LUM;
				branches.add(hasPrint ? List.of(furnace) : List.of(ALI_PRINT, furnace));
			}
		}
		return branches;
	}

	private static boolean nearer(WorldPoint departure, Stop first, Stop second)
	{
		return departure != null && departure.distanceTo2D(first.destination) < departure.distanceTo2D(second.destination);
	}

	private List<Stop> escape()
	{
		var route = new ArrayList<Stop>();
		if (stage < 30) route.add(ALI_LEELA);
		if (stage < 40) route.add(ALI_JOE);
		if (stage < 50 || keliReturned) route.add(ALI_TIE);
		if (stage < 100)
		{
			if (!inCell(player)) route.add(ALI_DOOR);
			route.add(ALI_FREE);
		}
		route.add(ALI_FINISH);
		return route;
	}
}
