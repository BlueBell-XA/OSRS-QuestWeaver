package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class AntiquitiesProgress
{
	private final Client client;
	private final int stage;
	private final IntUnaryOperator owned;

	AntiquitiesProgress(Client client, int stage, IntUnaryOperator owned)
	{
		this.client = client;
		this.stage = stage;
		this.owned = owned;
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0) stops.add(ANTI_START);
		if (stage <= 2) stops.add(ANTI_CURATOR);
		if (stage <= 4)
		{
			if (!has(VarbitID.EAA_INVESTIGATED_TOOLS)) stops.add(ANTI_TOOLS);
			if (!has(VarbitID.EAA_INVESTIGATED_DISPLAY)) stops.add(ANTI_DISPLAY);
		}
		if (stage <= 6)
		{
			if (!has(VarbitID.EAA_QUESTIONED_CITIZEN)) stops.add(ANTI_CITIZEN);
			if (!has(VarbitID.EAA_QUESTIONED_ACADEMIC)) stops.add(ANTI_ACADEMIC);
			if (!has(VarbitID.EAA_QUESTIONED_TOURIST)) stops.add(ANTI_TOURIST);
		}
		if (stage <= 8) stops.add(ANTI_REGULUS);
		boolean fixed = owned.applyAsInt(ItemID.EAA_FIXED_SAIL) > 0;
		if (stage <= 10) stops.add(ANTI_SAIL);
		if (stage <= 12 && !fixed)
		{
			if (stage == 12 && owned.applyAsInt(ItemID.EAA_TATTERED_SAIL) == 0) stops.add(ANTI_SAIL);
			stops.add(ANTI_REPAIR);
		}
		if (stage <= 14) stops.add(ANTI_RETURN_SAIL);
		if (stage <= 16) stops.add(ANTI_STAN);
		if (stage <= 18 || stage == 20 && owned.applyAsInt(ItemID.EAA_RUNE_ORDER) == 0) stops.add(ANTI_BETTY);
		if (stage <= 20) stops.add(ANTI_NOTES);
		if (stage <= 22) stops.add(ANTI_HAIG);
		if (stage <= 26 && !has(VarbitID.EAA_CRATE_SEARCH))
		{
			if (owned.applyAsInt(ItemID.EAA_STORE_ROOM_KEY) == 0) stops.add(ANTI_KEY);
			stops.add(ANTI_CRATE);
		}
		if (stage <= 28) stops.add(ANTI_CONFRONT);
		if (stage <= 30) stops.add(ANTI_SHAME);
		if (stage <= 32) stops.add(ANTI_SCENE_START);
		if (stage <= 34) stops.add(ANTI_SCENE);
		stops.add(ANTI_FINISH);
		return stops;
	}

	private boolean has(int varbit)
	{
		return client.getVarbitValue(varbit) > 0;
	}
}
