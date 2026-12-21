package com.questweaver.planner;

import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class AtFirstLightProgress
{
	static final WorldPoint BURROW_ENTRANCE = new WorldPoint(1557, 3048, 0);
	static final List<Integer> NEEDLES = List.of(ItemID.NEEDLE, ItemID.COSTUMENEEDLE);
	final int stage, tails;
	final boolean inBurrow, hasTrap, hasNeedle, hasHammer;
	private final IntUnaryOperator owned;
	private final boolean mouseUsed, bedChecked, bedRepaired, reportDelivered;
	private final int house;

	AtFirstLightProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.owned = owned;
		this.stage = stage;
		tails = Math.min(2, owned.applyAsInt(ItemID.HUNTING_JERBOA_TAIL));
		inBurrow = burrow(player);
		hasTrap = has(ItemID.HUNTING_BOX_TRAP);
		hasNeedle = NEEDLES.stream().anyMatch(this::has);
		hasHammer = ItemCollections.HAMMER.getItems().stream().anyMatch(this::has);
		mouseUsed = client.getVarbitValue(VarbitID.AFL_CATDISTRACT) > 0;
		bedChecked = client.getVarbitValue(VarbitID.AFL_BEDCHECK) > 0;
		bedRepaired = client.getVarbitValue(VarbitID.AFL_BEDREPAIR) > 0;
		reportDelivered = client.getVarbitValue(VarbitID.AFL_REPORT) > 0;
		house = client.getVarbitValue(VarbitID.AFL_HOUSETRAPPED);
	}

	boolean has(int id) { return owned.applyAsInt(id) > 0; }

	static boolean burrow(WorldPoint point)
	{
		return point != null && point.getX() >= 1540 && point.getX() <= 1580 && point.getY() >= 9409 && point.getY() <= 9470;
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage == 0) out.add(AFL_START);
		if (stage <= 1) out.add(AFL_VERITY);
		if (stage <= 3) burrow(out);
		if (stage <= 4)
		{
			if (!hasTrap && tails < 2) out.add(AFL_TRAP);
			out.add(AFL_FOX);
		}
		if (stage <= 5) poultice(out);
		if (stage <= 6) out.add(AFL_SAMPLE);
		if (stage == 7 && !has(ItemID.AFL_FUR)) out.add(AFL_SAMPLE);
		if (stage <= 7) out.add(AFL_ATZA);
		if (stage <= 8 && house < 2)
		{
			if (!hasHammer) out.add(AFL_HAMMER);
			out.add(AFL_REPAIR);
		}
		if (stage <= 9 && !has(ItemID.AFL_FUR_PREPPED) || stage == 10 && !bedRepaired && !has(ItemID.AFL_FUR_PREPPED))
			out.add(AFL_TRIM);
		if (stage <= 9 || stage == 10 && !reportDelivered && !has(ItemID.AFL_REPORT)) out.add(AFL_REPORT);
		if (stage <= 10 && !bedRepaired)
		{
			if (stage >= 6 && tails == 0)
			{
				if (!hasTrap) out.add(AFL_TRAP);
				out.add(AFL_TAILS);
			}
			if (!hasNeedle) out.add(AFL_NEEDLE);
		}
		if (stage <= 10 && !reportDelivered) out.add(AFL_DELIVER);
		if (stage <= 10 && !bedRepaired) out.add(AFL_BED);
		out.add(AFL_FINISH);
		return out;
	}

	private void burrow(List<Stop> out)
	{
		boolean wound = has(ItemID.POH_TOY_MOUSE_WOUND);
		if (stage <= 2 || !mouseUsed && !bedChecked && !wound && !has(ItemID.POH_TOY_MOUSE_UNWOUND)) out.add(AFL_WOLF);
		if (!mouseUsed && !bedChecked)
		{
			if (!wound) out.add(AFL_MOUSE);
			out.add(AFL_DISTRACT);
		}
		if (!bedChecked) out.add(AFL_CHECK_BED);
		out.add(AFL_WOLF_REPORT);
	}

	private void poultice(List<Stop> out)
	{
		int required = has(ItemID.AFL_POULTICE) ? 1 : 2;
		if (!has(ItemID.AFL_POULTICE))
		{
			if (!has(ItemID.AFL_LEAF1)) out.add(AFL_SMOOTH);
			if (!has(ItemID.AFL_LEAF2)) out.add(AFL_STICKY);
		}
		if (tails < required)
		{
			if (stage == 5 && !hasTrap) out.add(AFL_TRAP);
			out.add(AFL_TAILS);
		}
		if (!has(ItemID.AFL_POULTICE)) out.add(AFL_MIX);
		out.add(AFL_HEAL);
	}
}
