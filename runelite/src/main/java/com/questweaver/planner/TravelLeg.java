package com.questweaver.planner;

import java.util.List;
import net.runelite.api.coords.WorldPoint;

/** One player-operated transport leg between two surface anchors. */
@lombok.EqualsAndHashCode
final class TravelLeg
{
	final WorldPoint departure;
	final WorldPoint arrival;
	final String location;
	final String instruction;
	final List<String> overlay;
	final int coins;
	private final int rideCost;

	TravelLeg(WorldPoint departure, WorldPoint arrival, String location, String instruction, String nextAction, int rideCost)
	{
		this(departure, arrival, location, instruction, nextAction, rideCost, 0);
	}

	TravelLeg(WorldPoint departure, WorldPoint arrival, String location, String instruction, String nextAction,
		int rideCost, int coins)
	{
		this.departure = departure;
		this.arrival = arrival;
		this.location = location;
		this.instruction = instruction;
		this.overlay = List.of(location, nextAction);
		this.rideCost = rideCost;
		this.coins = coins;
	}

	int cost(WorldPoint start, WorldPoint end)
	{
		return start.distanceTo2D(departure) + rideCost + arrival.distanceTo2D(end);
	}
}
