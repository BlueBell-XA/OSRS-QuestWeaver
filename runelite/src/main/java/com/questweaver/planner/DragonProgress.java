package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class DragonProgress
{
	final boolean thalzarSilkUsed;
	final boolean thalzarBowlUsed;
	final boolean thalzarPotUsed;
	final boolean thalzarBombUsed;
	final boolean shipBought;
	final int hullRepairs;
	final boolean shortcut;
	final boolean oracleConsulted;
	private final boolean briefingComplete;
	private final int stage;

	DragonProgress(Client client, int stage)
	{
		this.stage = stage;
		int flags = stage >= 2 ? client.getVarpValue(VarPlayerID.DRAGONQUESTVAR) : 0;
		// The legacy briefing bits are cleared on dialogue. The door item bits are set on consumption.
		briefingComplete = (flags & (0b11111 << 11)) == 0;
		thalzarSilkUsed = bit(flags, 17);
		thalzarBowlUsed = bit(flags, 18);
		thalzarPotUsed = bit(flags, 19);
		thalzarBombUsed = bit(flags, 20);
		shortcut = bit(flags, 6);
		oracleConsulted = stage >= 2 && client.getVarbitValue(VarbitID.DRAGONSLAYER_SECRET_TOLD) == 1;
		shipBought = stage >= 3;
		if (stage < 2) hullRepairs = 3;
		else if (client.getVarbitValue(VarbitID.DRAGONSLAYER_SHIP_FULLYFIXED) == 1) hullRepairs = 0;
		else if (client.getVarbitValue(VarbitID.DRAGONSLAYER_SHIP_TWOTHIRD_FIXED) == 1) hullRepairs = 1;
		else if (client.getVarbitValue(VarbitID.DRAGONSLAYER_SHIP_ONETHIRD_FIXED) == 1) hullRepairs = 2;
		else hullRepairs = 3;
	}

	List<Stop> remaining(WorldPoint position, IntPredicate owns, boolean hasShield)
	{
		if (stage >= 9 || owns.test(ItemID.DRAGON_SLAYER_QIP_ELVARGS_HEAD)) return List.of(DS_FINISH);
		if (stage == 8)
		{
			if (shortcut)
			{
				return atCrandor(position) ? List.of(DS_ELVARG, DS_FINISH)
					: List.of(DS_VOLCANO, DS_ELVARG, DS_FINISH);
			}
			return atCrandor(position) ? List.of(DS_SHORTCUT, DS_ELVARG, DS_FINISH)
				: List.of(DS_SAIL, DS_SHORTCUT, DS_ELVARG, DS_FINISH);
		}
		if (stage == 7) return List.of(DS_SAIL, DS_SHORTCUT, DS_ELVARG, DS_FINISH);

		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(DS_START);
		if (stage <= 1) stops.add(DS_OZIACH);
		if (stage <= 1 || !briefingComplete) stops.add(DS_BRIEF);
		if (!owns.test(ItemID.DRAGONMAP))
		{
			if (!owns.test(ItemID.MAPPART3))
			{
				if (!oracleConsulted) stops.add(DS_ORACLE);
				stops.add(DS_THALZAR);
			}
			if (!owns.test(ItemID.MAPPART2)) stops.add(DS_LOZAR);
			if (!owns.test(ItemID.MAPPART1)) stops.add(DS_MELZAR);
		}
		if (!hasShield) stops.add(DS_SHIELD);
		if (!shipBought) stops.add(DS_BUY_SHIP);
		if (hullRepairs > 0) stops.add(DS_REPAIR);
		stops.addAll(List.of(DS_NED, DS_SAIL, DS_SHORTCUT, DS_ELVARG, DS_FINISH));
		return stops;
	}

	private static boolean bit(int flags, int position)
	{
		return (flags & (1 << position)) != 0;
	}

	static boolean inMaze(WorldPoint point)
	{
		return within(point, 2921, 3237, 2940, 3257) || within(point, 2921, 9639, 2942, 9658);
	}

	static boolean atCrandor(WorldPoint point)
	{
		return within(point, 2810, 3228, 2867, 3312) || belowCrandor(point);
	}

	static boolean belowCrandor(WorldPoint point)
	{
		return within(point, 2821, 9600, 2872, 9663);
	}

	static boolean inQuestInterior(WorldPoint point)
	{
		return inMaze(point) || atCrandor(point) || within(point, 2960, 9696, 3062, 9854)
			|| within(point, 3041, 9639, 3050, 9641) || within(point, 2827, 9547, 2867, 9599);
	}

	static WorldPoint surfaceAnchor(WorldPoint point)
	{
		if (within(point, 2921, 9639, 2942, 9658)) return DS_MELZAR.destination;
		if (within(point, 2960, 9696, 3062, 9854)) return DS_THALZAR.destination;
		if (within(point, 3041, 9639, 3050, 9641)) return DS_REPAIR.destination;
		if (belowCrandor(point) || within(point, 2827, 9547, 2867, 9599)) return DS_VOLCANO.destination;
		return point;
	}

	private static boolean within(WorldPoint point, int west, int south, int east, int north)
	{
		return point != null && point.getX() >= west && point.getX() <= east && point.getY() >= south && point.getY() <= north;
	}
}
