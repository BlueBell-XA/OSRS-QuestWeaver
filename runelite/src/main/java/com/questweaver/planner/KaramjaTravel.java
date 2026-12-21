package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import net.runelite.api.coords.WorldPoint;

/** Public sailings used when the route crosses between Karamja and the mainland. */
final class KaramjaTravel
{
	static final WorldPoint SARIM = new WorldPoint(3027, 3222, 0);
	private static final WorldPoint MUSA = new WorldPoint(2954, 3147, 0);
	private static final WorldPoint ARDOUGNE = new WorldPoint(2683, 3275, 0);
	private static final WorldPoint BRIMHAVEN = new WorldPoint(2772, 3228, 0);

	private KaramjaTravel() {}

	static boolean island(WorldPoint point)
	{
		if (point == null || point.getY() < 2890)
		{
			return false;
		}
		int x = point.getX();
		int y = point.getY();
		// The Holy Grail tower sits on a headland north of the general coastline.
		// Keep the eastern boundary separate so Rimmington stays on the mainland.
		return point.distanceTo2D(Stop.HG_TITAN.destination) <= 4
			|| x >= 2700 && x <= 2800 && y <= 3234
			|| x > 2800 && x <= 2880 && y <= 3200
			|| x > 2880 && x <= 2969 && y <= 3170
			|| x > 2969 && x <= 3008 && y <= 3095;
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to)
	{
		if (from == null || to == null || from.getY() >= 6400 || to.getY() >= 6400 || island(from) == island(to))
		{
			return null;
		}
		boolean inbound = island(to);
		var sarim = inbound
			? ferry(SARIM, MUSA, "Port Sarim Karamja dock", "Pay a sailor 30 coins to sail to Musa Point.")
			: ferry(MUSA, SARIM, "Musa Point dock", "Ask the Customs Officer for the 30-coin crossing to Port Sarim.");
		if (VarlamoreTravel.inVarlamore(to) || KourendRoute.inKourend(to))
		{
			return sarim;
		}
		var ardougne = inbound
			? ferry(ARDOUGNE, BRIMHAVEN, "East Ardougne dock", "Pay Captain Barnaby 30 coins to sail to Brimhaven.")
			: ferry(BRIMHAVEN, ARDOUGNE, "Brimhaven dock", "Pay Captain Barnaby 30 coins to sail to East Ardougne.");
		return ardougne.cost(from, to) < sarim.cost(from, to) ? ardougne : sarim;
	}

	static TravelLeg bestCrossing(WorldPoint from, WorldPoint to, boolean grandComplete)
	{
		TravelLeg ferry = crossing(from, to);
		if (ferry == null)
		{
			return null;
		}
		TravelLeg glider = GnomeGliderRoute.best(from, to, grandComplete);
		return glider != null && glider.cost(from, to) < ferry.cost(from, to) ? glider : ferry;
	}

	private static TravelLeg ferry(WorldPoint from, WorldPoint to, String location, String action)
	{
		return new TravelLeg(from, to, location, action, action, 30, 30);
	}
}
