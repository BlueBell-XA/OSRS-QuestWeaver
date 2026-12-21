package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Retains the four translation stages even when a tablet or tool is moved out of inventory. */
final class GardenDeathProgress
{
	static final List<Integer> SECATEURS = List.of(ItemID.SECATEURS, ItemID.FAIRY_ENCHANTED_SECATEURS);
	static final WorldPoint ISLAND = new WorldPoint(1369, 3641, 0);
	static final WorldPoint MOLCH_SHORE_ESTIMATE = new WorldPoint(1332, 3648, 0);
	private final WorldPoint player;
	private final IntPredicate owns;
	private final boolean knownStores;
	final int phase;

	GardenDeathProgress(WorldPoint player, int phase, TripSupplies.Snapshot items, IntPredicate owns)
	{
		this.player = player;
		this.phase = phase;
		this.owns = owns;
		knownStores = items != null && (!items.bankAccess || items.bank.isPresent());
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		boolean toolsMissing = SECATEURS.stream().noneMatch(owns::test);
		if (phase < 2 || phase == 2 && knownStores && !owns.test(ItemID.TGOD_JOURNAL)) route.add(GD_START);
		if (phase < 4) route.add(GD_JOURNAL);
		if (phase < 16)
		{
			if (toolsMissing && !inFirstRuin(player)) route.add(GD_SECATEURS);
			if (!inFirstRuin(player)) route.add(GD_FIRST_IN);
			if (!owns.test(ItemID.TGOD_TRANSLATIONS)) route.add(GD_FIRST_TABLET);
			route.add(GD_FIRST_TRANSLATE);
			if (toolsMissing && inFirstRuin(player)) route.add(GD_SECATEURS);
		}
		boolean needsTools = phase >= 16 && phase < 24 && toolsMissing && knownStores;
		if (phase < 30)
		{
			if (needsTools) route.add(GD_SECATEURS);
			if (phase < 16 || needsTools || !onIsland(player)) route.add(GD_MOLCH_BOAT);
			if (phase < 16 || needsTools || !inMolchRuin(player)) route.add(GD_MOLCH_IN);
			if (phase < 22) route.add(GD_VINES_SEARCH);
			if (phase < 24) route.add(GD_VINES_CUT);
			if (phase < 28 || knownStores && !owns.test(ItemID.TGOD_TABLET_2)) route.add(GD_MOLCH_TABLET);
			route.add(GD_MOLCH_TRANSLATE);
		}
		if (phase < 30 || onIsland(player) && phase < 40) route.add(GD_MOLCH_OUT);
		if (phase < 40)
		{
			if (!inShrineRuin(player)) route.add(GD_SHRINE_IN);
			if (phase < 38 || knownStores && !owns.test(ItemID.TGOD_TABLET_3)) route.add(GD_SHRINE_TABLET);
			route.add(GD_SHRINE_TRANSLATE);
		}
		boolean hasNote = owns.test(ItemID.TGOD_FINAL_NOTE);
		if (!hasNote)
		{
			if (!inMorraRuin(player)) route.add(GD_MORRA_IN);
			if (phase < 48 || knownStores && !owns.test(ItemID.TGOD_TABLET_4)) route.add(GD_MORRA_TABLET);
			if (phase < 50) route.add(GD_MORRA_TRANSLATE);
			route.add(GD_NOTE);
		}
		route.add(GD_FINISH);
		return route;
	}

	private static boolean inFirstRuin(WorldPoint player)
	{
		return LunarProgress.in(player, 1290, 9860, 1325, 9895);
	}

	private static boolean inMolchRuin(WorldPoint player)
	{
		return LunarProgress.in(player, 1362, 9990, 1388, 10036);
	}

	private static boolean inShrineRuin(WorldPoint player)
	{
		return LunarProgress.in(player, 1292, 9995, 1319, 10039);
	}

	private static boolean inMorraRuin(WorldPoint player)
	{
		return LunarProgress.in(player, 1419, 9812, 1460, 9836);
	}

	static boolean inRuin(WorldPoint player)
	{
		return inFirstRuin(player) || inMolchRuin(player) || inShrineRuin(player) || inMorraRuin(player);
	}

	static boolean onIsland(WorldPoint player)
	{
		return inMolchRuin(player) || LunarProgress.in(player, 1358, 3623, 1379, 3643);
	}

	static WorldPoint surface(WorldPoint point)
	{
		if (inFirstRuin(point)) return GD_FIRST_IN.destination;
		if (inMolchRuin(point)) return GD_MOLCH_IN.destination;
		if (inShrineRuin(point)) return GD_SHRINE_IN.destination;
		if (inMorraRuin(point)) return GD_MORRA_IN.destination;
		return point;
	}

	TravelLeg leaveIslandFor(Stop stop)
	{
		if (!onIsland(player) || inMolchRuin(player) || onIsland(stop.destination) || stop == GD_MOLCH_OUT) return null;
		return new TravelLeg(ISLAND, MOLCH_SHORE_ESTIMATE, "Molch Island jetty", "Board Boaty and choose Molch.",
			"Sail back to Molch", 25);
	}
}
