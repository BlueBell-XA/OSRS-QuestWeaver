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

final class FallenGraceProgress
{
	private final Client client;
	private final int stage;
	private final IntUnaryOperator owned;
	final boolean island, cavern, church, boarded;
	final boolean pickaxe, hammer, chisel;

	FallenGraceProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned,
		boolean pickaxe, boolean hammer, boolean chisel)
	{
		this.client = client;
		this.stage = stage;
		this.owned = owned;
		this.pickaxe = pickaxe;
		this.hammer = hammer;
		this.chisel = chisel;
		island = player != null && player.getX() >= 2495 && player.getX() <= 2637
			&& player.getY() >= 2173 && player.getY() <= 2304;
		cavern = player != null && (player.getRegionID() == 10374 || player.getRegionID() == 10375);
		church = island && player.getX() >= 2529 && player.getX() <= 2541
			&& player.getY() >= 2210 && player.getY() <= 2221;
		boarded = flag(VarbitID.SAILING_BOARDED_BOAT);
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		boolean letter = owns(ItemID.FFG_FINAL_NOTE);
		if (!cavern && (!island || boarded && stage < 8) && (stage != 18 || !letter)) out.add(FFG_VOYAGE);
		if (stage < 8 && !flag(VarbitID.WYRMSCRAIG_ENTRY)) out.add(FFG_FFION);
		if (stage <= 2) out.add(FFG_START);
		if (stage <= 3) out.add(FFG_MURIEL);
		boolean core = owns(ItemID.SUNSTONE_CORE);
		if (stage <= 14 && !core && (stage < 8 || !cavern))
		{
			if (!pickaxe || !hammer || !chisel) out.add(FFG_TOOLS);
			if (stage <= 4) out.add(FFG_MONOLITH);
			if (!owns(ItemID.SUNSTONE)) out.add(FFG_MINE);
			out.add(FFG_CORE);
		}
		if (stage <= 5) out.add(FFG_HAT);
		if (stage <= 6) out.add(FFG_CORMAC);
		if (stage <= 18 && !letter)
		{
			if ((!cavern || boarded) && !church) out.add(FFG_CAVERN);
			if (stage <= 9) out.add(FFG_MORTIMER);
			if (stage <= 11)
			{
				if (!flag(VarbitID.FFG_TROLLS_KILLED)) out.add(FFG_TROLLS);
				out.add(FFG_TROLL_REPORT);
			}
			if (stage <= 13) out.add(FFG_GOLEM);
			if (stage <= 14) out.add(FFG_REPAIR);
			if (stage <= 15 && !flag(VarbitID.FFG_KEY_USED) && !owns(ItemID.FFG_STAIRCASE_KEY))
			{
				if (!owns(ItemID.FFG_OLD_GOLEM_CORE)) out.add(FFG_CHEST);
				out.add(FFG_EXTRACT);
			}
			if (!church) out.add(FFG_STAIRS);
			if (stage <= 16) out.add(FFG_ANGEL);
			out.add(FFG_BODY);
		}
		if (stage <= 18) out.add(FFG_LETTER);
		if (stage == 18 && letter && !island && !cavern) out.add(FFG_VOYAGE);
		out.add(FFG_FINISH);
		return out;
	}

	private boolean flag(int varbit)
	{
		return client.getVarbitValue(varbit) > 0;
	}

	private boolean owns(int item)
	{
		return owned.applyAsInt(item) > 0;
	}
}
