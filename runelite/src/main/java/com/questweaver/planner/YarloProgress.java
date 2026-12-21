package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The furniture flags survive interruptions between removing and replacing the pieces. */
final class YarloProgress
{
	enum Furniture
	{
		CARPET(DAD_CARPET, VarbitID.DADDYSHOME_CARPET, 0, 3, 0, 45),
		WEST_STOOL(DAD_WEST_STOOL, VarbitID.DADDYSHOME_STOOL_2, 1, 0, 2, 29),
		WEST_TABLE(DAD_WEST_TABLE, VarbitID.DADDYSHOME_TABLE_2, 3, 0, 4, 87),
		CHAIR(DAD_CHAIR, VarbitID.DADDYSHOME_CHAIR, 2, 0, 2, 58),
		EAST_STOOL(DAD_EAST_STOOL, VarbitID.DADDYSHOME_STOOL_1, 1, 0, 2, 29),
		EAST_TABLE(DAD_EAST_TABLE, VarbitID.DADDYSHOME_TABLE_1, 3, 0, 4, 87),
		BED(DAD_BED, VarbitID.DADDYSHOME_BED, 0, 2, 0, 207);

		final Stop stop;
		final int flag, planks, cloth, nails, xp;

		Furniture(Stop stop, int flag, int planks, int cloth, int nails, int xp)
		{
			this.stop = stop;
			this.flag = flag;
			this.planks = planks;
			this.cloth = cloth;
			this.nails = nails;
			this.xp = xp;
		}
	}

	final int stage, toRemove, waxLogs, waxPlanks;
	final EnumSet<Furniture> unbuilt = EnumSet.noneOf(Furniture.class);

	YarloProgress(Client client, int stage, IntUnaryOperator owned)
	{
		this.stage = stage;
		waxLogs = owned.applyAsInt(ItemID.DADDYSHOME_WAXWOOD_LOGS);
		waxPlanks = owned.applyAsInt(ItemID.DADDYSHOME_WAXWOOD_PLANK);
		int removals = 0;
		if (stage < 10)
		{
			for (var piece : Furniture.values())
			{
				int state = client.getVarbitValue(piece.flag);
				if (state < 2) removals++;
				if (state < 3) unbuilt.add(piece);
			}
		}
		toRemove = removals;
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage == 0) out.add(DAD_START);
		if (stage <= 1) out.add(DAD_YARLO);
		if (stage <= 2 && toRemove > 0) out.add(DAD_REMOVE);
		if (stage < 5) out.add(DAD_REPORT);
		if (unbuilt.contains(Furniture.BED) && waxPlanks < 3)
		{
			// Obtain the special timber before the mill trip so regular supplies can use the same visit.
			if (waxLogs < 3) out.add(DAD_LOGS);
			out.add(DAD_MILL);
		}
		for (var piece : unbuilt) out.add(piece.stop);
		if (stage < 10) out.add(DAD_INSPECT);
		out.add(DAD_FINISH);
		return out;
	}
}
