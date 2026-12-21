package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class DemonSlayerProgress
{
	static final List<Integer> KEYS = List.of(ItemID.SILVERLIGHT_KEY_2, ItemID.SILVERLIGHT_KEY_3, ItemID.SILVERLIGHT_KEY_1);
	static final int BONES_REQUIRED = 25;
	static final WorldPoint SEWER_ENTRANCE = new WorldPoint(3237, 3458, 0);
	final int stage;
	final boolean drained;
	final boolean silverlightUnlocked;
	final boolean weakened;
	final boolean canClaimLamps;
	final boolean hasSword;
	private final IntPredicate owns;

	DemonSlayerProgress(Client client, IntPredicate owns, int stage, boolean finished)
	{
		this.stage = stage;
		this.owns = owns;
		drained = client.getVarbitValue(VarbitID.DELRITH_DRAIN_KEY) > 0;
		silverlightUnlocked = client.getVarbitValue(VarbitID.DELRITH_SILVERLIGHT_CASE) > 0;
		hasSword = owns.test(ItemID.SILVERLIGHT);
		weakened = stage == 2 && client.isInInstancedRegion() && weakenedDelrithPresent(client);
		canClaimLamps = finished && stage >= 3 && client.getVarbitValue(VarbitID.DEMON_SLAYER_LAMPS) == 0;
	}

	private static boolean weakenedDelrithPresent(Client client)
	{
		var player = client.getLocalPlayer();
		if (player == null) return false;
		var view = player.getWorldView();
		if (view == null) view = client.getTopLevelWorldView();
		if (view == null || view.npcs() == null) return false;
		for (var npc : view.npcs())
		{
			if (npc.getId() == NpcID.DELRITH_WEAKENED) return true;
		}
		return false;
	}

	List<List<Stop>> keyRoutes()
	{
		var trails = new ArrayList<List<Stop>>();
		if (!owns.test(KEYS.get(0))) trails.add(List.of(DEMON_ROVIN));
		if (!owns.test(KEYS.get(1))) trails.add(drained ? List.of(DEMON_SEWER) : List.of(DEMON_DRAIN, DEMON_SEWER));
		if (!owns.test(KEYS.get(2))) trails.add(List.of(DEMON_TRAIBORN));
		return trails;
	}

	List<Stop> remaining(List<Stop> quest)
	{
		if (stage < 2) return quest.subList(stage, quest.size());
		if (weakened) return List.of(DEMON_BANISH);
		if (hasSword) return List.of(DEMON_FIGHT, DEMON_BANISH);
		if (silverlightUnlocked) return List.of(DEMON_SWORD, DEMON_FIGHT, DEMON_BANISH);
		var route = new ArrayList<Stop>();
		keyRoutes().forEach(route::addAll);
		route.addAll(List.of(DEMON_SWORD, DEMON_FIGHT, DEMON_BANISH));
		return route;
	}

	static int boneLoad(TripSupplies.Snapshot stock)
	{
		if (stock.bankAccess) return BONES_REQUIRED;
		int otherItems = stock.inventory.size() - stock.carried(ItemID.BONES);
		return Math.max(0, Math.min(BONES_REQUIRED, TripSupplies.INVENTORY_SIZE - otherItems));
	}

	static boolean inSewer(WorldPoint point)
	{
		return LunarProgress.in(point, 3151, 9855, 3290, 9919);
	}
}
