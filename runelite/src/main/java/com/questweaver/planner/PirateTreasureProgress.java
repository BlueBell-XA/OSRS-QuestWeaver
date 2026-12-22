package com.questweaver.planner;

import com.questhelper.helpers.quests.piratestreasure.RumSmugglingStep.PlanningProgress;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The guide reconciles the unexposed shipment state using the quest journal and game dialogue. */
final class PirateTreasureProgress
{
	static final WorldPoint MUSA_DOCK = new WorldPoint(2955, 3146, 0);
	private static final List<Stop> SHIPMENT = List.of(PTR_SAIL, PTR_BUY, PTR_JOB, PTR_STASH, PTR_BANANAS, PTR_FILL,
		PTR_REPORT, PTR_RETURN, PTR_APRON, PTR_SHOP, PTR_DELIVER);

	private final PlanningProgress progress;
	private final IntUnaryOperator quantity;

	PirateTreasureProgress(PlanningProgress progress, IntUnaryOperator quantity)
	{
		this.progress = progress;
		this.quantity = quantity;
	}

	List<Stop> remaining(int stage)
	{
		var route = new ArrayList<Stop>();
		if (stage == 0) route.add(PTR_START);
		if (stage < 2)
		{
			if (stage == 1 && progress == PlanningProgress.UNKNOWN) return List.of(PTR_SYNC);
			Stop head = firstShipmentStop(stage == 0 ? PlanningProgress.SAIL : progress);
			for (Stop stop : SHIPMENT.subList(SHIPMENT.indexOf(head), SHIPMENT.size()))
			{
				if (stop == PTR_BANANAS && quantity.applyAsInt(ItemID.BANANA) >= 10) continue;
				if (stop == PTR_APRON && quantity.applyAsInt(ItemID.WHITE_APRON) > 0) continue;
				route.add(stop);
			}
		}
		if (stage < 3)
		{
			if (quantity.applyAsInt(ItemID.PIRATEMESSAGE) == 0) route.add(PTR_CHEST);
			route.add(PTR_READ);
		}
		route.add(PTR_FINISH);
		return route;
	}

	private static Stop firstShipmentStop(PlanningProgress progress)
	{
		switch (progress)
		{
			case SAIL: return PTR_SAIL;
			case BUY: return PTR_BUY;
			case JOB: return PTR_JOB;
			case STASH: return PTR_STASH;
			case FILL: return PTR_BANANAS;
			case REPORT: return PTR_REPORT;
			case RETURN: return PTR_RETURN;
			case APRON: return PTR_APRON;
			case SHOP: return PTR_SHOP;
			case DELIVER: return PTR_DELIVER;
			default: throw new IllegalArgumentException(progress.name());
		}
	}
}
