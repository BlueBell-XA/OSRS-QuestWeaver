package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Arsen, Colin and Gnocci each retain progress independently while the main stage stays at 15. */
final class CorsairProgress
{
	static final WorldPoint RIMMINGTON = new WorldPoint(2910, 3226, 0);
	static final WorldPoint DOCK = new WorldPoint(2578, 2839, 0);
	static final WorldPoint TESS_ENTRANCE = new WorldPoint(2523, 2861, 0);
	static final WorldPoint TESS_EXIT = new WorldPoint(2012, 9005, 1);
	static final WorldPoint YUSUF_BANK = new WorldPoint(2569, 2865, 0);
	static final int PASSAGE_SECONDS = 60;
	final int stage, thief, cabinBoy, cook;
	final boolean inCove, hasSpade, hasTinderbox;
	private final boolean navigator, relic;

	CorsairProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.stage = stage;
		inCove = cove(player) || cavern(player);
		thief = client.getVarbitValue(VarbitID.CORSCURS_THIEF);
		cabinBoy = client.getVarbitValue(VarbitID.CORSCURS_CABINBOY);
		cook = client.getVarbitValue(VarbitID.CORSCURS_COOK);
		navigator = client.getVarbitValue(VarbitID.CORSCURS_NAVIGATOR) > 0;
		relic = owned.applyAsInt(ItemID.CORSCURS_RELIC) > 0;
		hasSpade = owned.applyAsInt(ItemID.SPADE) > 0;
		hasTinderbox = owned.applyAsInt(ItemID.TINDERBOX) > 0;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage <= 5) stops.add(CORS_START);
		if (stage <= 10 || !inCove) stops.add(CORS_SAIL);
		if (stage <= 15)
		{
			if (!navigator) stops.add(CORS_ITHOI);
			if (thief < 2) stops.add(CORS_ARSEN);
			if (cabinBoy < 1) stops.add(CORS_COLIN);
			if (cook < 1) stops.add(CORS_GNOCCI);
			if (thief < 4)
			{
				if (!relic) stops.add(CORS_RELIC);
				stops.add(CORS_TESS);
			}
			if (cook < 2)
			{
				if (!hasSpade) stops.add(CORS_SPADE);
				stops.add(CORS_DOLL);
			}
			if (cabinBoy < 2) stops.add(CORS_TELESCOPE);
			if (cook < 3) stops.add(CORS_DOLL_REPORT);
			if (thief < 6) stops.add(CORS_RELIC_REPORT);
			if (cabinBoy < 3) stops.add(CORS_TELESCOPE_REPORT);
		}
		if (stage <= 20) stops.add(CORS_THEORIES);
		if (stage <= 25) stops.add(CORS_MEAL);
		if (stage <= 30) stops.add(CORS_MOTIVE);
		if (stage <= 40) stops.add(CORS_CONFESSION);
		if (stage <= 45)
		{
			if (!hasTinderbox) stops.add(CORS_TINDERBOX);
			stops.add(CORS_FIRE);
		}
		if (stage <= 49) stops.add(CORS_SCENE);
		if (stage <= 50) stops.add(CORS_ACCUSATION);
		if (stage <= 52) stops.add(CORS_FIGHT);
		stops.add(CORS_FINISH);
		return stops;
	}

	static boolean cavern(WorldPoint p)
	{
		return p != null && p.getPlane() == 1 && p.getX() >= 1876 && p.getX() <= 2073
			&& p.getY() >= 8960 && p.getY() <= 9093;
	}

	static boolean cove(WorldPoint p)
	{
		return p != null && p.getX() >= 2495 && p.getX() <= 2585 && p.getY() >= 2831 && p.getY() <= 2873;
	}

	static TravelLeg ferry(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null || ferryArea(from) == ferryArea(to)) return null;
		if (ferryArea(from))
			return new TravelLeg(DOCK, RIMMINGTON, "Corsair Cove ship", "Board the ship and ask Cabin Boy Colin to return to Rimmington.",
				"Ask Colin to sail to Rimmington", PASSAGE_SECONDS);
		return new TravelLeg(RIMMINGTON, DOCK, "West Rimmington dock", "Speak to Cabin Boy Colin to sail to Corsair Cove.",
			"Ask Colin to sail to Corsair Cove", PASSAGE_SECONDS);
	}

	private static boolean ferryArea(WorldPoint point)
	{
		return cove(point) || LunarProgress.in(point, 2440, 2845, 2494, 2878);
	}
}
