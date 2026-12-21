package com.questweaver.planner;

import com.questhelper.helpers.miniquests.hisfaithfulservants.BarrowsBrother;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** A run uses live kill flags, plus any entrance identified by the current guide. */
final class BarrowsProgress
{
	private static final Map<BarrowsBrother, Stop> MOUNDS = new EnumMap<>(Map.of(BarrowsBrother.DHAROK, HFS_DHAROK,
		BarrowsBrother.AHRIM, HFS_AHRIM, BarrowsBrother.KARIL, HFS_KARIL, BarrowsBrother.GUTHAN, HFS_GUTHAN,
		BarrowsBrother.TORAG, HFS_TORAG, BarrowsBrother.VERAC, HFS_VERAC));
	static final Map<Skill, Integer> LAMP_XP = Map.of(Skill.PRAYER, 20000);
	private final EnumSet<BarrowsBrother> remaining = EnumSet.allOf(BarrowsBrother.class);
	private final WorldPoint player;
	private final BarrowsBrother tunnel;
	private final IntPredicate owns;
	private final boolean carriesTablet;
	private final boolean access;
	final int phase;

	BarrowsProgress(Client client, WorldPoint player, int phase, TripSupplies.Snapshot items, IntPredicate owns,
		BarrowsBrother tunnel, boolean access)
	{
		this.player = player;
		this.phase = phase;
		this.owns = owns;
		this.tunnel = tunnel;
		this.access = access;
		remaining.removeIf(brother -> client.getVarbitValue(brother.killedVarbit) > 0);
		carriesTablet = items != null && items.carried(ItemID.TELETAB_BARROWS) > 0;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(HFS_START);
		if (phase < 6 && !owns.test(ItemID.BARROWS_ICON))
		{
			if (inTunnels(player) && remaining.size() > 1) route.add(HFS_EXIT_EARLY);
			if (!inTunnels(player) || remaining.size() > 1)
			{
				// Finish a fight in the current room before asking the player to dig at another mound.
				for (var brother : remaining)
				{
					if (brother != tunnel && brother.inRoom(player)) route.add(MOUNDS.get(brother));
				}
				for (var brother : remaining)
				{
					if (brother != tunnel && !brother.inRoom(player)) route.add(MOUNDS.get(brother));
				}
				route.add(HFS_TUNNEL);
			}
			if (!remaining.isEmpty()) route.add(HFS_LAST);
			route.add(HFS_LOOT);
			route.add(HFS_EXIT);
		}
		else if (surface(player) != player) route.add(HFS_EXIT);
		route.add(HFS_FINISH);
		route.add(HFS_LAMP);
		route.add(HFS_MAP);
		return route;
	}

	List<Stop> heldRewards()
	{
		var route = new ArrayList<Stop>();
		if (owns.test(ItemID.HFS_REWARD_LAMP)) route.add(HFS_LAMP);
		if (owns.test(ItemID.BARROWS_MAP)) route.add(HFS_MAP);
		return route;
	}

	static boolean inTunnels(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && LunarProgress.in(point, 3520, 9660, 3597, 9733);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inTunnels(point)) return HFS_START.destination;
		for (var brother : BarrowsBrother.values()) if (brother.inRoom(point)) return brother.mound;
		return point;
	}

	boolean staysInside(Stop stop)
	{
		return surface(player) != player;
	}

	WorldPoint approach(Stop stop)
	{
		return stop == HFS_TUNNEL && tunnel != null ? tunnel.mound : surface(stop.destination);
	}

	TravelLeg teleport(Stop stop)
	{
		if (!access || !carriesTablet || player == null || staysInside(stop)
			|| player.distanceTo2D(HFS_START.destination) <= 30) return null;
		return new TravelLeg(player, HFS_START.destination, "Barrows teleport tablet", "Break the carried Barrows teleport tablet.",
			"Teleport to Barrows", 12);
	}
}
