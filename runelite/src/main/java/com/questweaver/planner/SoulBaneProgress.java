package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The journal stage records which rift rooms are cleared, independently of the player's current room. */
final class SoulBaneProgress
{
	private final WorldPoint player;
	private final boolean ropeAttached;

	SoulBaneProgress(Client client, WorldPoint player)
	{
		this.player = player;
		ropeAttached = client.getVarbitValue(VarbitID.SOULBANE_RIFTROPE_PRES) == 1;
	}

	List<Stop> remaining(int phase)
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(SOUL_START);
		if (phase < 12 && !inRift(player))
		{
			if (!ropeAttached) route.add(SOUL_ROPE);
			route.add(SOUL_ENTER);
		}
		if (phase < 3) route.add(SOUL_ANGER);
		if (phase < 5) route.add(SOUL_FEAR);
		if (phase < 7) route.add(SOUL_CONFUSION);
		if (phase < 9) route.add(SOUL_HOPELESS);
		if (phase < 11) route.add(SOUL_TOLNA);
		if (phase < 12) route.add(SOUL_RESCUE);
		route.add(SOUL_FINISH);
		return route;
	}

	static boolean inRift(WorldPoint point)
	{
		if (point == null) return false;
		if (point.getPlane() == 1)
			return point.getX() >= 2967 && point.getX() <= 2993 && point.getY() >= 5201 && point.getY() <= 5225;
		return point.getPlane() == 0 && point.getX() >= 3010 && point.getX() <= 3102
			&& point.getY() >= 5185 && point.getY() <= 5247;
	}
}
