package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** Uses already gathered material, including dew stripped before an interrupted trip. */
final class SnailProgress
{
	static final WorldPoint ISLAND_ENTRY = new WorldPoint(3568, 3488, 0);
	static final int LEAVES = 5, DEW = 10, STICKS = 5;

	final int stage, leaves, dew, branches, sticks;
	final boolean onIsland, leechPresent;

	SnailProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.stage = stage;
		leaves = owned.applyAsInt(ItemID.SNAILQUEST_FOOD);
		dew = owned.applyAsInt(ItemID.SNAILQUEST_HEALING_DEW);
		branches = owned.applyAsInt(ItemID.SNAILQUEST_HEALING_BRANCH);
		sticks = owned.applyAsInt(ItemID.SNAILQUEST_SHELTER);
		onIsland = island(player);
		var view = stage == 2 && onIsland ? client.getTopLevelWorldView() : null;
		boolean leech = false;
		if (view != null && view.npcs() != null)
			for (var npc : view.npcs())
				if (npc.getId() == NpcID.SNAILQUEST_LEECH) leech = true;
		leechPresent = leech;
	}

	int branchesNeeded() { return Math.max(0, (DEW - dew + 1) / 2 - branches); }

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage == 0)
		{
			if (!onIsland) out.add(SHF_CROSS);
			out.add(SHF_START);
		}
		if (stage <= 4)
		{
			if (stage == 2 && leechPresent) out.add(SHF_LEECH);
			if (leaves < LEAVES) out.add(SHF_LEAVES);
			if (stage < 4 && !leechPresent) out.add(SHF_LEECH);
			out.add(SHF_FEED);
		}
		if (stage <= 6)
		{
			if (branchesNeeded() > 0) out.add(SHF_BRANCHES);
			if (dew < DEW) out.add(SHF_STRIP);
			out.add(SHF_HEAL);
		}
		if (stage <= 10) out.add(SHF_NAME);
		if (stage <= 12)
		{
			if (sticks < STICKS) out.add(SHF_STICKS);
			out.add(SHF_SHELTER);
		}
		if (stage <= 16) out.add(SHF_SHELTER_TALK);
		if (stage <= 20)
		{
			if (leaves < LEAVES || stage <= 4) out.add(SHF_SECOND_LEAVES);
			out.add(SHF_RETURN_FOOD);
		}
		out.add(SHF_FINISH);
		return out;
	}

	static boolean island(WorldPoint p)
	{
		return p != null && p.getPlane() == 0 && p.getX() >= 3561 && p.getX() <= 3567
			&& p.getY() >= 3489 && p.getY() <= 3496;
	}
}
