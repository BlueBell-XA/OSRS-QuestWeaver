package com.questweaver.planner;

import com.questhelper.helpers.miniquests.thegeneralsshadow.TheGeneralsShadow.Scout;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Observes the seer's hand-in, four individual reports and the transition into Bouncer's lair. */
final class GeneralsShadowProgress
{
	private static final WorldPoint SEER_LADDER = new WorldPoint(2699, 3476, 0);
	private static final List<Stop> SCOUT_STOPS = List.of(GSH_KARAMJA, GSH_GNOME, GSH_FALADOR, GSH_SHANTAY);
	private static final List<Integer> SCOUT_FLAGS = List.of(VarbitID.SHADOW_MAJ_SCOUT1, VarbitID.SHADOW_MAJ_SCOUT2,
		VarbitID.SHADOW_MAJ_SCOUT3, VarbitID.SHADOW_MAJ_SCOUT4);
	private final WorldPoint player;
	private final int stage;
	private final IntPredicate owns;
	private final List<Stop> outstanding;
	final boolean paid;
	final boolean noteDelivered;

	GeneralsShadowProgress(Client client, WorldPoint player, int stage, IntPredicate owns)
	{
		this.player = player;
		this.stage = stage;
		this.owns = owns;
		int seer = client.getVarbitValue(VarbitID.SHADOW_MAJ_SEER);
		paid = seer > 0 || stage >= 10;
		noteDelivered = seer >= 2 || stage >= 10;
		var scouts = new ArrayList<Stop>();
		if (stage < 20)
		{
			for (int i = 0; i < SCOUT_STOPS.size(); i++)
				if (client.getVarbitValue(SCOUT_FLAGS.get(i)) == 0) scouts.add(SCOUT_STOPS.get(i));
		}
		outstanding = List.copyOf(scouts);
	}

	List<Stop> introduction()
	{
		var intro = new ArrayList<Stop>();
		if (stage < 5) intro.add(GSH_START);
		if (stage < 15)
		{
			if (!noteDelivered && !owns.test(ItemID.SHADOW_MAJ_SEERS_NOTE)) intro.add(GSH_SEER);
			intro.add(GSH_NOTE);
		}
		return intro;
	}

	List<Stop> scouts() { return outstanding; }

	List<Stop> finale()
	{
		var tail = new ArrayList<Stop>();
		if (stage < 25) tail.add(GSH_REPORT);
		if (!inBouncerCave(player) || stage < 25)
		{
			boolean retrieveLeg = stage >= 25 && !owns.test(ItemID.SHADOW_MAJ_SEVERED_LEG_INV);
			if (retrieveLeg) tail.add(GSH_LEG);
			if (!inGoblinCave(player) || retrieveLeg || stage < 25) tail.add(GSH_CAVE);
			tail.add(GSH_CRACK);
		}
		tail.add(GSH_BOUNCER);
		return tail;
	}

	static Scout scout(Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GSH_KARAMJA: return Scout.KARAMJA;
			case CheckpointId.GSH_GNOME: return Scout.GNOME;
			case CheckpointId.GSH_FALADOR: return Scout.FALADOR;
			case CheckpointId.GSH_SHANTAY: return Scout.SHANTAY;
			default: return null;
		}
	}

	boolean staysInside(Stop stop)
	{
		return stop == GSH_BOUNCER && inBouncerCave(player) || stop == GSH_CRACK && inGoblinCave(player)
			|| stop == GSH_SEER && upstairsAtSeer(player);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inBouncerCave(point) || inGoblinCave(point)) return GSH_CAVE.destination;
		return upstairsAtSeer(point) ? SEER_LADDER : point;
	}

	static boolean inBouncerCave(WorldPoint point)
	{
		return LunarProgress.in(point, 1756, 4697, 1767, 4713);
	}

	private static boolean inGoblinCave(WorldPoint point)
	{
		return LunarProgress.in(point, 2560, 9792, 2623, 9855);
	}

	private static boolean upstairsAtSeer(WorldPoint point)
	{
		return point != null && point.getPlane() == 1 && LunarProgress.in(point, 2696, 3469, 2707, 3479);
	}
}
