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

/** The tutorial varbit tracks the commission while repair and preform state remain separate. */
final class FoundryProgress
{
	static final WorldPoint ENTRANCE = new WorldPoint(3361, 3150, 0);
	static final WorldPoint BANK = new WorldPoint(3367, 11483, 0);
	static final int CAPACITY = 28;
	static final List<Integer> HAMMERS = List.of(ItemID.HAMMER, ItemID.IMCANDO_HAMMER);
	// Ordered by the standard metal tiers, from bronze to rune.
	static final List<Integer> METAL_COUNTS = List.of(VarbitID.GIANTS_FOUNDRY_BRONZE_COUNT,
		VarbitID.GIANTS_FOUNDRY_IRON_COUNT, VarbitID.GIANTS_FOUNDRY_STEEL_COUNT, VarbitID.GIANTS_FOUNDRY_MITHRIL_COUNT,
		VarbitID.GIANTS_FOUNDRY_ADAMANT_COUNT, VarbitID.GIANTS_FOUNDRY_RUNE_COUNT);
	final int stage, tutorial, work, crucibleRemaining, occupiedHands;
	final boolean inside, wheel, grindstone, hammer, stored, safetyGear;
	private final boolean hasHammer, preform;

	FoundryProgress(Client client, int stage, WorldPoint player, IntUnaryOperator owned)
	{
		this.stage = stage;
		inside = inside(player);
		tutorial = client.getVarbitValue(VarbitID.SLEEPING_GIANTS_TUTORIAL);
		work = tutorial < 50 ? 0 : client.getVarbitValue(VarbitID.GIANTS_FOUNDRY_PREFORM_COMPLETION);
		crucibleRemaining = Math.max(0, CAPACITY - METAL_COUNTS.stream().mapToInt(client::getVarbitValue).sum());
		occupiedHands = tutorial < 50 ? TripSupplies.occupiedHands(client) : 0;
		wheel = client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_POLISH) >= 2;
		grindstone = client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_GRIND) >= 2;
		hammer = client.getVarbitValue(VarbitID.SLEEPING_GIANTS_REPAIR_HAMMER) >= 2;
		stored = client.getVarbitValue(VarbitID.GIANTS_FOUNDRY_PREFORM_STORED) > 0;
		hasHammer = HAMMERS.stream().anyMatch(id -> owned.applyAsInt(id) > 0);
		preform = owned.applyAsInt(ItemID.GIANTS_FOUNDRY_PREFORM) > 0;
		safetyGear = owned.applyAsInt(ItemID.ICE_GLOVES) > 0 || owned.applyAsInt(ItemID.BUCKET_WATER) > 0;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0)
		{
			if (!hasHammer) stops.add(FDR_HAMMER_PICKUP);
			stops.add(FDR_START);
		}
		if (stage <= 5) stops.add(FDR_KOVAC);
		if (!inside) stops.add(FDR_ENTER);
		if (stage < 20)
		{
			if (!wheel) stops.add(FDR_REPAIR_WHEEL);
			if (!grindstone) stops.add(FDR_REPAIR_GRIND);
			if (!hammer) stops.add(FDR_REPAIR_HAMMER);
		}
		if (stage <= 20) stops.add(FDR_REPAIRS_DONE);
		if (tutorial < 10) stops.add(FDR_COMMISSION);
		if (tutorial < 15) stops.add(FDR_CRATE);
		if (tutorial < 25) stops.add(FDR_FILL);
		if (tutorial < 30) stops.add(FDR_MOULD_TALK);
		if (tutorial < 35) stops.add(FDR_MOULD);
		if (tutorial < 40) stops.add(FDR_POUR_TALK);
		if (tutorial < 45) stops.add(FDR_POUR);
		if (tutorial < 50)
		{
			if (!safetyGear) stops.add(FDR_WATER);
			stops.add(FDR_TAKE);
		}
		else if (tutorial < 55)
		{
			if (stored) stops.add(FDR_STORAGE);
			else if (!preform) stops.add(FDR_RECOVER);
		}
		if (tutorial < 55)
		{
			if (work < 333) stops.add(FDR_SHAPE_HAMMER);
			if (work < 666) stops.add(FDR_SHAPE_GRIND);
			if (work < 1000) stops.add(FDR_SHAPE_POLISH);
		}
		stops.add(FDR_FINISH);
		return stops;
	}

	static boolean inside(WorldPoint p)
	{
		return p != null && p.getX() >= 3357 && p.getX() <= 3380 && p.getY() >= 11480 && p.getY() <= 11510;
	}
}
