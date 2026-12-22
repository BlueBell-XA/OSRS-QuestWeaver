package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Each bridge, lamp and wall component has an independent game flag. */
final class LighthouseProgress
{
	static final Map<Skill, Integer> XP = Map.of(Skill.MAGIC, 4662, Skill.STRENGTH, 4662, Skill.RANGED, 4662);
	static final int NAILS_PER_SIDE = 30;
	private final Client client;
	private final WorldPoint player;
	private final IntPredicate owns;
	private final boolean storesKnown;
	final int phase;

	LighthouseProgress(Client client, WorldPoint player, TripSupplies.Snapshot items, IntPredicate owns, int phase)
	{
		this.client = client;
		this.player = player;
		this.owns = owns;
		this.phase = phase;
		storesKnown = items != null && (!items.bankAccess || items.bank.isPresent());
	}

	int planksNeeded()
	{
		return phase >= 2 ? 0 : (done(VarbitID.HORRORBRIDGELEFT) ? 0 : 1) + (done(VarbitID.HORRORBRIDGERIGHT) ? 0 : 1);
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(HFD_START);
		if (phase < 2)
		{
			if (!done(VarbitID.HORRORBRIDGELEFT)) route.add(HFD_BRIDGE_W);
			if (!done(VarbitID.HORRORBRIDGERIGHT)) route.add(HFD_BRIDGE_E);
			if (!owns.test(ItemID.HORROR_KEY) && (!done(VarbitID.HORRORAGILITYKEY) || storesKnown)) route.add(HFD_KEY);
			if (!done(VarbitID.HORRORLIGHTHOUSEENTRANCE)) route.add(HFD_ENTER);
		}
		if (phase < 4)
		{
			if (!done(VarbitID.HORRORTAR)) route.add(HFD_TAR);
			if (!done(VarbitID.HORRORLIGHT)) route.add(HFD_LIGHT);
			if (!done(VarbitID.HORRORGLASS)) route.add(HFD_GLASS);
		}
		if (phase < 5)
		{
			route.addAll(wall());
			if (!dagannothInScene()) route.add(HFD_JOSSIK);
			route.add(HFD_DAGANNOTH);
		}
		route.add(HFD_MOTHER);
		route.add(HFD_BOOK);
		return route;
	}

	List<Stop> wall()
	{
		var steps = new ArrayList<Stop>();
		if (phase >= 5 || done(VarbitID.HORRORDOOR)) return steps;
		if (!done(VarbitID.HORRORAIR)) steps.add(HFD_AIR);
		if (!done(VarbitID.HORRORWATER)) steps.add(HFD_WATER);
		if (!done(VarbitID.HORROREARTH)) steps.add(HFD_EARTH);
		if (!done(VarbitID.HORRORFIRE)) steps.add(HFD_FIRE);
		if (!done(VarbitID.HORRORARROW)) steps.add(HFD_ARROW);
		if (!done(VarbitID.HORRORSWORD)) steps.add(HFD_SWORD);
		return steps;
	}

	List<Stop> lamp()
	{
		var steps = new ArrayList<Stop>();
		if (phase >= 4) return steps;
		if (!done(VarbitID.HORRORTAR)) steps.add(HFD_TAR);
		if (!done(VarbitID.HORRORLIGHT)) steps.add(HFD_LIGHT);
		if (!done(VarbitID.HORRORGLASS)) steps.add(HFD_GLASS);
		return steps;
	}

	Map<Skill, Integer> skills(Stop stop)
	{
		boolean nearGunnjorn = player != null && player.getPlane() == 0 && player.distanceTo2D(HFD_KEY.destination) <= 5;
		return stop == HFD_KEY && !nearGunnjorn ? Map.of(Skill.AGILITY, 35) : Map.of();
	}

	private boolean done(int flag)
	{
		return client.getVarbitValue(flag) > 0;
	}

	private boolean dagannothInScene()
	{
		if (!LunarProgress.in(player, 2506, 4627, 2539, 4670)) return false;
		var world = client.getTopLevelWorldView();
		if (world == null || world.npcs() == null) return false;
		for (var npc : world.npcs())
			if (npc != null && npc.getId() == NpcID.HORROR_DAGANNOTH_JR4) return true;
		return false;
	}

	boolean insideFor(Stop stop)
	{
		return inside(player) && (inside(stop.destination) || stop == HFD_BOOK);
	}

	static WorldPoint surface(WorldPoint point)
	{
		return inside(point) ? HFD_ENTER.destination : point;
	}

	static boolean inside(WorldPoint point)
	{
		return LunarProgress.in(point, 2440, 4596, 2449, 4605) || LunarProgress.in(point, 2506, 4610, 2522, 4626)
			|| LunarProgress.in(point, 2506, 4627, 2539, 4670)
			|| point != null && point.getPlane() > 0 && LunarProgress.in(point, 2504, 3636, 2513, 3645);
	}
}
