package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class GettingAheadProgress
{
	private final int stage;
	private final IntUnaryOperator owned;
	final boolean inCave;

	GettingAheadProgress(int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.stage = stage;
		this.owned = owned;
		inCave = player != null && player.getX() >= 1174 && player.getX() <= 1215
			&& player.getY() >= 10000 && player.getY() <= 10035 && player.getPlane() == 0;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(GA_START);
		if (stage <= 2) stops.add(GA_MARY);
		if (stage <= 4)
		{
			if (!owns(ItemID.POT_FLOUR)) stops.add(GA_FLOUR);
			stops.add(GA_TRACK);
		}
		if (stage <= 12)
		{
			if (!inCave) stops.add(GA_ENTER);
			stops.add(GA_FIGHT);
		}
		if (stage <= 12 || inCave) stops.add(GA_EXIT);
		boolean clayHead = owns(ItemID.GA_CLAYHEAD);
		boolean softClay = owns(ItemID.SOFTCLAY);
		if (stage <= 18 && !clayHead && !softClay && !owns(ItemID.CLAY)) stops.add(GA_CLAY);
		boolean planksMissing = owned.applyAsInt(ItemID.WOODPLANK) < 2;
		if (stage <= 14)
		{
			if (planksMissing) stops.add(GA_PLANKS);
			stops.add(GA_REPORT);
		}
		if (stage <= 16) stops.add(GA_MARY_PLAN);
		if (stage <= 18 && !clayHead)
		{
			if (!softClay) stops.add(GA_SOFTEN);
			stops.add(GA_SHAPE);
		}
		if (stage <= 20) stops.add(GA_SHOW_CLAY);
		if (stage <= 22 && !owns(ItemID.GA_FURHEAD)) stops.add(GA_FUR);
		if (stage <= 24) stops.add(GA_SHOW_FUR);
		if (stage <= 26 && !owns(ItemID.GA_BLOODHEAD)) stops.add(GA_DYE);
		if (stage <= 28) stops.add(GA_SHOW_DYE);
		if (stage <= 30)
		{
			if (stage > 14 && planksMissing) stops.add(GA_PLANKS);
			stops.add(GA_MOUNT);
		}
		stops.add(GA_FINISH);
		return stops;
	}

	private boolean owns(int id)
	{
		return owned.applyAsInt(id) > 0;
	}
}
