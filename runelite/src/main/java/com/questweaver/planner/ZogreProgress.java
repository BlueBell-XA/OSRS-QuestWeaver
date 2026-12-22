package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The investigation shares one quest stage. Its search and evidence flags resolve the individual actions. */
final class ZogreProgress
{
	private final WorldPoint player;
	private final IntPredicate owns;
	private final int coffin;
	final boolean hamShown;
	final boolean necroShown;
	final boolean portraitShown;
	final boolean tankardShownToWizard;
	private final boolean tankardShownToBartender;
	private final boolean transformed;
	private final boolean discussedDisease;
	private final boolean discussedArrows;
	private final boolean discussedBow;

	ZogreProgress(Client client, WorldPoint player, IntPredicate owns)
	{
		this.player = player;
		this.owns = owns;
		coffin = client.getVarbitValue(VarbitID.THZFE_PRISMSEARCH);
		hamShown = client.getVarbitValue(VarbitID.THZFE_SHOWNHAMBOOK) == 1;
		necroShown = client.getVarbitValue(VarbitID.THZFE_SHOWNNECROBOOK) == 1;
		portraitShown = client.getVarbitValue(VarbitID.THZFE_SHOWNSIGNEDPORTRAIT) == 1;
		tankardShownToWizard = client.getVarbitValue(VarbitID.THZFE_SHOWNTANKARD) == 1;
		tankardShownToBartender = client.getVarbitValue(VarbitID.THZFE_INNKEEPERMUGSHOWN) == 1;
		transformed = client.getVarbitValue(VarbitID.THZFE_SITHIK_TRANSFORMED) == 1;
		discussedDisease = client.getVarbitValue(VarbitID.THZFE_MAKECUREDISEASE) == 1;
		discussedArrows = client.getVarbitValue(VarbitID.THZFE_MAKEBRUTALARROW) == 1;
		discussedBow = client.getVarbitValue(VarbitID.THZFE_MAKECOMPOZOGREBOW) == 1;
	}

	List<Stop> remaining(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage < 2) route.add(ZOG_START);
		if (stage < 3) route.add(ZOG_GUARD);
		if (stage <= 3) investigation(route);
		if (stage < 6) route.add(ZOG_TEA);
		if (stage < 8 && !transformed) route.add(ZOG_TRANSFORM);
		if (stage < 8 || stage < 10 && (!discussedDisease || !discussedArrows)) route.add(ZOG_ANSWERS);
		if (stage < 10 || stage < 12 && !discussedBow) route.add(ZOG_KEY);
		if (!owns.test(ItemID.ZOGRE_ARTIFACTS))
		{
			if (stage < 12)
			{
				if (!bossRoom(player)) route.add(ZOG_GATE);
				route.add(ZOG_FIGHT);
			}
			route.add(ZOG_RELIC);
		}
		route.add(ZOG_FINISH);
		return route;
	}

	private void investigation(List<Stop> route)
	{
		boolean needTankard = !owns.test(ItemID.ZOGRE_DRAGON_TANKARD) && !tankardShownToWizard;
		boolean hasBackpack = owns.test(ItemID.ZOGRE_BRENTLE_VAHN_BACKPACK);
		boolean needPage = coffin < 4 && !owns.test(ItemID.ZOGRE_NECROMANTIC_PAGE);
		boolean needPrism = coffin < 4 && !owns.test(ItemID.ZOGRE_BLACK_PRISM);
		if (needTankard && hasBackpack) route.add(ZOG_BACKPACK);
		if (needTankard && !hasBackpack || needPage || needPrism)
		{
			if (!inTomb(player)) route.add(ZOG_ENTER);
			if (needTankard && !hasBackpack)
			{
				route.add(ZOG_SKELETON);
				route.add(ZOG_BACKPACK);
			}
			if (needPage) route.add(ZOG_PAGE);
			if (needPrism) route.add(ZOG_PRISM);
		}
		if (coffin < 4) route.add(ZOG_WIZARD);
		if (coffin < 5) route.add(ZOG_SITHIK);
		if (!hamShown && !owns.test(ItemID.ZOGRE_HAMBOOK)) route.add(ZOG_HAM);
		if (!necroShown && !owns.test(ItemID.ZOGRE_NECROBOOK)) route.add(ZOG_NECRO);
		if (!portraitShown && !owns.test(ItemID.ZOGRE_SITHIK_PORTRAIT_SIGNED))
		{
			if (!owns.test(ItemID.ZOGRE_SITHIK_PORTRAIT_GOOD)) route.add(ZOG_DRAW);
			if (!tankardShownToBartender) route.add(ZOG_MUG);
			route.add(ZOG_SIGN);
		}
		route.add(ZOG_PROOF);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inTomb(point) || bossRoom(point)) return ZOG_ENTER.destination;
		if (sithikRoom(point)) return new WorldPoint(2597, 3107, 0);
		return point;
	}

	boolean insideFor(Stop stop)
	{
		return inTomb(player) && inTomb(stop.destination) || bossRoom(player) && bossRoom(stop.destination)
			|| sithikRoom(player) && sithikRoom(stop.destination);
	}

	private static boolean inTomb(WorldPoint point)
	{
		return in(point, 2434, 9400, 2494, 9474, 2);
	}

	private static boolean bossRoom(WorldPoint point)
	{
		return in(point, 2432, 9409, 2492, 9465, 0);
	}

	private static boolean sithikRoom(WorldPoint point)
	{
		return in(point, 2590, 3102, 2598, 3108, 1);
	}

	private static boolean in(WorldPoint point, int minX, int minY, int maxX, int maxY, int plane)
	{
		return point != null && point.getPlane() == plane && point.getX() >= minX && point.getX() <= maxX
			&& point.getY() >= minY && point.getY() <= maxY;
	}
}
