package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The bird counter and retained material stacks are independent after a loss or interruption. */
final class BeeFarmProgress
{
	static final int STINGS = 50, BIRDS = 5, FEATHERS = 50, DARTS = 50;
	final int stage, stings, birds, feathers, darts, snares;
	final boolean beeBox, hat, net, geared, waspDialogue, birdDialogue;

	BeeFarmProgress(Client client, int stage, IntUnaryOperator owned, IntUnaryOperator equipped)
	{
		this.stage = stage;
		beeBox = owned.applyAsInt(ItemID.BAW_BEE_BOX) > 0;
		hat = owned.applyAsInt(ItemID.BAW_BEE_HUNTER_HAT) > 0;
		net = owned.applyAsInt(ItemID.HUNTING_BUTTERFLY_NET) > 0;
		geared = equipped.applyAsInt(ItemID.BAW_BEE_HUNTER_HAT) > 0 && equipped.applyAsInt(ItemID.HUNTING_BUTTERFLY_NET) > 0;
		waspDialogue = client.getVarbitValue(VarbitID.BAW_SPOKEN_ABOUT_WASPS) > 0;
		birdDialogue = client.getVarbitValue(VarbitID.BAW_SPOKEN_ABOUT_BIRDS) > 0;
		birds = client.getVarbitValue(VarbitID.BAW_BIRDS_CAUGHT);
		stings = owned.applyAsInt(ItemID.BAW_WASP_STING);
		feathers = owned.applyAsInt(ItemID.BAW_BROWN_FEATHER);
		darts = owned.applyAsInt(ItemID.BAW_WASP_DART);
		snares = owned.applyAsInt(ItemID.HUNTING_OJIBWAY_BIRD_SNARE);
	}

	List<Stop> remaining()
	{
		var out = new ArrayList<Stop>();
		if (stage <= 5) out.add(BAW_START);
		if (stage <= 10 || stage == 15 && !beeBox) out.add(BAW_DEALER);
		if (stage <= 15) out.add(BAW_RETURN_BEES);
		if (stage <= 20) out.add(BAW_BEE_SCENE);
		if (stage < 25 || stage == 25 && !waspDialogue) out.add(BAW_WASP_TASK);
		if (stage <= 25 && stings < STINGS || stage >= 45 && stings < missingDarts())
		{
			if (!hat || !net) out.add(BAW_EQUIPMENT);
			if (!geared) out.add(BAW_EQUIP);
			out.add(BAW_CATCH_WASPS);
		}
		if (stage <= 25) out.add(BAW_WASP_REPORT);
		if (stage <= 30) out.add(BAW_BIRD_TASK);
		if (stage <= 35 && (birds < BIRDS || feathers < FEATHERS) || stage >= 45 && feathers < missingDarts())
		{
			// Once dialogue is complete, a snare missing from inventory could still be set on the ground.
			if (stage == 35 && !birdDialogue && snares == 0) out.add(BAW_SNARES);
			out.add(BAW_CATCH_BIRDS);
		}
		if (stage <= 35) out.add(BAW_BIRD_REPORT);
		if (stage <= 40) out.add(BAW_BIRD_SCENE);
		if (missingDarts() > 0) out.add(BAW_DARTS);
		out.add(BAW_FINISH);
		return out;
	}

	int missingDarts() { return Math.max(0, DARTS - darts); }
}
