package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class AnimalMagnetismProgress
{
	final int chickensNeeded;
	final int tokensNeeded;
	final int offerings;
	private final int stage;
	private final IntUnaryOperator available;

	AnimalMagnetismProgress(int stage, IntUnaryOperator available)
	{
		this.stage = stage;
		this.available = available;
		chickensNeeded = Math.max(0, 2 - available.applyAsInt(ItemID.ANMA_CHICKEN_SACK_FULL));
		tokensNeeded = 10 * chickensNeeded;
		offerings = (Math.max(0, tokensNeeded - available.applyAsInt(ItemID.ECTOTOKEN)) + 4) / 5;
	}

	List<Stop> remaining(List<Stop> route, Stop stageHead)
	{
		Stop first = stageHead;
		if (stage >= 100 && stage < 120)
			first = chickensNeeded == 0 ? AN_DELIVER_CHICKENS : offerings > 0 ? AN_ECTO : AN_CHICKENS;
		else if (stage == 140)
			first = available.applyAsInt(ItemID.ANMA_MAGNET) > 0 ? AN_DELIVER_MAGNET : AN_MAGNET;
		else if (stage >= 180 && stage < 200)
			first = available.applyAsInt(ItemID.ANMA_WOOD) > 0 ? AN_NOTES : AN_TWIGS;
		else if (stage == 200 && available.applyAsInt(ItemID.ANMA_TRANS_NOTES) > 0)
			first = AN_PATTERN;
		else if (stage == 220 && available.applyAsInt(ItemID.ANMA_CONTAINER) > 0)
			first = AN_FINISH;

		var stops = new ArrayList<>(route.subList(route.indexOf(first), route.size()));
		if (offerings == 0) stops.remove(AN_ECTO);
		if (chickensNeeded == 0) stops.remove(AN_CHICKENS);
		return stops;
	}
}
