package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class BoneVoyageProgress
{
	final boolean guildAccess;
	final boolean charmDelivered;
	final boolean potionDelivered;
	private final boolean haveCharm;
	private final boolean havePotion;
	private final int stage;

	BoneVoyageProgress(Client client, int stage, IntPredicate owns)
	{
		this.stage = stage;
		guildAccess = client.getBoostedSkillLevel(Skill.WOODCUTTING) >= 60;
		charmDelivered = client.getVarbitValue(VarbitID.FOSSILQUEST_LUCKY_CHARM) >= 2;
		potionDelivered = client.getVarbitValue(VarbitID.FOSSILQUEST_POTION) >= 3;
		haveCharm = owns.test(ItemID.FOSSILQUEST_BONE_CHARM);
		havePotion = owns.test(ItemID.FOSSILQUEST_POTION);
	}

	List<Stop> remaining(List<Stop> stops, Stop head)
	{
		var route = new ArrayList<>(stops.subList(stops.indexOf(head), stops.size()));
		if (guildAccess && route.contains(BV_GATE)) route.set(route.indexOf(BV_GATE), BV_GUILD);
		if (stage == 25)
		{
			if (charmDelivered || haveCharm) route.remove(BV_CHARM);
			if (potionDelivered || havePotion) route.remove(BV_POTION);
			if (charmDelivered) route.remove(BV_HAND_CHARM);
			if (potionDelivered) route.remove(BV_HAND_POTION);
		}
		return route;
	}

	static boolean sailing(WorldPoint point)
	{
		return point != null && point.getX() >= 1812 && point.getX() <= 1840
			&& point.getY() >= 4750 && point.getY() <= 4774;
	}
}
