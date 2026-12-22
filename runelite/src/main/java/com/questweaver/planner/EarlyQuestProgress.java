package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Item evidence takes priority over repeated preparation for three early reward routes. */
final class EarlyQuestProgress
{
	static final List<Integer> BEADS = List.of(ItemID.BLACK_BEAD, ItemID.RED_BEAD, ItemID.WHITE_BEAD, ItemID.YELLOW_BEAD);
	static final WorldPoint FALADOR_IMPS = new WorldPoint(3011, 3318, 0);
	static final WorldPoint BEAD_EXCHANGE = new WorldPoint(3164, 3487, 0);
	static final int COINS_PER_BEAD = 1_500;
	static final WorldPoint ICE_DUNGEON_ENTRANCE = new WorldPoint(3008, 3150, 0);

	private EarlyQuestProgress()
	{
	}

	static List<Stop> impCatcher(IntPredicate owns)
	{
		return BEADS.stream().allMatch(owns::test) ? List.of(MIZGOG_FINISH) : List.of(MIZGOG_BEADS, MIZGOG_FINISH);
	}

	static boolean buyingBeads(TripSupplies.Pack pack)
	{
		return pack != null && pack.entries.stream().anyMatch(entry -> entry.getAction() == TripSupplies.Action.BUY
			&& BEADS.contains(entry.getItemId()));
	}

	static int beadPreparation(TripSupplies.Pack pack)
	{
		if (buyingBeads(pack)) return 45;
		int missing = pack == null ? BEADS.size() : (int) pack.entries.stream()
			.filter(entry -> entry.getAction() == TripSupplies.Action.OBTAIN && BEADS.contains(entry.getItemId()))
			.count();
		// At 5/128 per colour, the next useful drop takes 128/(5 * missing) kills on average.
		// Allow 60 walk-equivalent tiles (36 seconds) per kill for early gear and respawn time.
		double tiles = 0;
		for (int colours = missing; colours > 0; colours--)
		{
			tiles += 60.0 * 128 / (5 * colours);
		}
		return (int) Math.ceil(tiles);
	}

	static List<Stop> knightsSword(int stage, boolean knowsThurgo, IntPredicate owns)
	{
		var route = new ArrayList<Stop>();
		if (stage < 1) route.add(KNIGHT_SQUIRE);
		if (stage < 2 && !knowsThurgo) route.add(KNIGHT_RELDO);
		if (stage < 3) route.add(KNIGHT_PIE);
		if (stage < 4) route.add(KNIGHT_ASK);
		if (stage < 5) route.add(KNIGHT_PORTRAIT_TIP);
		if (stage < 6)
		{
			if (!owns.test(ItemID.KNIGHTS_PORTRAIT)) route.add(KNIGHT_PORTRAIT);
			route.add(KNIGHT_SHOW);
		}
		if (!owns.test(ItemID.FALADIAN_SWORD))
		{
			if (!owns.test(ItemID.BLURITE_ORE)) route.add(KNIGHT_ORE);
			route.add(KNIGHT_FORGE);
		}
		route.add(KNIGHT_FINISH);
		return route;
	}

	static List<Stop> witchsPotion(int stage, IntPredicate owns)
	{
		var route = new ArrayList<Stop>();
		if (stage < 1) route.add(HETTY_START);
		if (stage < 2)
		{
			if (!owns.test(ItemID.RATS_TAIL)) route.add(HETTY_TAIL);
			route.add(HETTY_HAND_IN);
		}
		route.add(HETTY_FINISH);
		return route;
	}

	static boolean iceDungeon(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && point.getX() >= 2979 && point.getX() <= 3069
			&& point.getY() >= 9538 && point.getY() <= 9602;
	}
}
