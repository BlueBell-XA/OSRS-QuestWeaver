package com.questweaver.planner;

import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

/** Approximates local walking routes between the two sides of the Al Kharid fence. */
final class AlKharidTravel
{
	private static final WorldPoint WEST = new WorldPoint(3267, 3228, 0);
	private static final WorldPoint EAST = new WorldPoint(3269, 3228, 0);
	private static final WorldPoint NORTH = new WorldPoint(3273, 3300, 0);
	private static final int TOLL = 10;

	private AlKharidTravel() {}

	static int committedCoins(TripSupplies.Pack pack)
	{
		// Preserve the carried portion of any coin budget needed at the destination.
		return pack == null ? 0 : pack.entries.stream()
			.filter(entry -> entry.getItemId() == ItemID.COINS
				&& entry.getAction() == TripSupplies.Action.KEEP)
			.mapToInt(TripSupplies.Entry::getQuantity).sum();
	}

	static TravelLeg crossing(WorldPoint from, WorldPoint to, boolean free, int carriedCoins)
	{
		boolean eastbound = westOfFence(from) && eastOfFence(to);
		if (!eastbound && !(eastOfFence(from) && westOfFence(to))) return null;

		var walk = new TravelLeg(NORTH, NORTH, "North of the Al Kharid fence",
			"Follow the road around the north end of the fence.", "Walk around the fence", 4);
		if (!free && carriedCoins < TOLL) return walk;

		String action = free ? "Pass through the toll gate for free" : "Pay 10 coins at the toll gate";
		var gate = new TravelLeg(eastbound ? WEST : EAST, eastbound ? EAST : WEST, "Al Kharid toll gate",
			action + ".", action, 4, free ? 0 : TOLL);
		return gate.cost(from, to) <= walk.cost(from, to) ? gate : walk;
	}

	private static boolean westOfFence(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && point.getX() >= 3020 && point.getX() <= WEST.getX()
			&& point.getY() >= 3140 && point.getY() < 3296;
	}

	private static boolean eastOfFence(WorldPoint point)
	{
		return point != null && point.getPlane() == 0 && point.getX() >= EAST.getX() && point.getX() <= 3340
			&& point.getY() >= 3116 && point.getY() < 3296;
	}
}
