package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

final class NewLeafProgress
{
	private static final List<Stop> STEW_STOPS = List.of(LEAF_JANE, LEAF_SERGEANT, LEAF_MARY, LEAF_KONAR);
	private static final int[] STEW_FLAGS = {VarbitID.ANL_STEW_GIVEN_JANE, VarbitID.ANL_STEW_GIVEN_SERGEANT,
		VarbitID.ANL_STEW_GIVEN_MARY, VarbitID.ANL_STEW_GIVEN_KONAR};
	private static final List<Stop> SPY_STOPS = List.of(LEAF_FALADOR, LEAF_HOSIDIUS, LEAF_GNOME,
		LEAF_PHASMATYS, LEAF_AL_KHARID);
	private static final int[] SPY_FLAGS = {VarbitID.ANL_SPY_1_PLACED, VarbitID.ANL_SPY_2_PLACED,
		VarbitID.ANL_SPY_3_PLACED, VarbitID.ANL_SPY_4_PLACED, VarbitID.ANL_SPY_5_PLACED};
	private final Client client;
	private final IntUnaryOperator owned;
	private final int stage;
	private final List<Stop> deliveries, spies;
	final int bowlsToFill;
	final boolean inFight;

	NewLeafProgress(Client client, int stage, IntUnaryOperator owned)
	{
		this.client = client;
		this.stage = stage;
		this.owned = owned;
		deliveries = unfinished(STEW_STOPS, STEW_FLAGS);
		spies = unfinished(SPY_STOPS, SPY_FLAGS);
		bowlsToFill = Math.max(0, deliveries.size() - owned.applyAsInt(ItemID.ANL_PERFECT_STEW));
		var view = stage == 50 ? client.getTopLevelWorldView() : null;
		inFight = view != null && view.isInstance();
	}

	List<Stop> remaining()
	{
		var stops = new ArrayList<Stop>();
		if (stage == 0)
		{
			if (!owns(ItemID.ANL_COMMUNICATION_CABBAGE)) stops.add(LEAF_PICK);
			stops.add(LEAF_EAT);
		}
		if (stage <= 10) stops.add(LEAF_START);

		// The stew crops use instant growth. A separate guild contract can start while the stew is in progress.
		boolean needsContract = stage <= 20 && !has(VarbitID.FARMGUILD_CONTRACT_COUNT);
		boolean ready = has(VarbitID.FARMGUILD_CONTRACT_COMPLETE);
		boolean assigned = has(VarbitID.FARMGUILD_CONTRACT_TYPE) || has(VarbitID.FARMGUILD_CONTRACT_LEVEL);
		if (needsContract && !ready && !assigned) stops.add(LEAF_CONTRACT);
		if (stage <= 35) addStew(stops);
		if (stage <= 15)
		{
			if (!has(VarbitID.ANL_TOLD_TO_GET_CABBAGE)) stops.add(LEAF_POTION_ASK);
			stops.add(LEAF_CABBAGE);
		}
		if (stage <= 20)
		{
			if (!has(VarbitID.ANL_TOLD_TO_GET_BOOK)) stops.add(LEAF_BOOK_ASK);
			if (needsContract)
			{
				if (!ready) stops.add(LEAF_CONTRACT_WORK);
				stops.add(LEAF_CONTRACT_TURN);
			}
			stops.add(LEAF_BOOK);
		}
		if (stage <= 25)
		{
			if (!owns(ItemID.ANL_CABBAGE_POTION))
			{
				if (!owns(ItemID.ANL_CABBAGE_WATER)) stops.add(LEAF_WATER);
				if (!owns(ItemID.ANL_BLESSED_COMPOST)) stops.add(LEAF_BLESS);
				stops.add(LEAF_MIX);
			}
			stops.add(LEAF_POTION);
		}
		if (stage <= 30) stops.add(LEAF_SPIES);
		if (stage <= 35)
		{
			if (stage == 35 && owned.applyAsInt(ItemID.ANL_SPROUT_SPY) < spies.size())
				stops.add(LEAF_REPLACE_SPIES);
			stops.addAll(spies);
			stops.add(LEAF_SPIES_REPORT);
		}
		if (stage <= 50)
		{
			if (!inFight) stops.add(LEAF_ENTER);
			stops.add(LEAF_FIGHT);
		}
		stops.add(LEAF_FINISH);
		return stops;
	}

	private void addStew(List<Stop> stops)
	{
		int stew = client.getVarbitValue(VarbitID.ANL_STEW_STATE);
		if (stew >= 15) return;
		if (stew == 0) stops.add(LEAF_STEW);
		if (stew < 10)
		{
			if (!owns(ItemID.ANL_PERFECT_CABBAGE) || !owns(ItemID.ANL_PERFECT_POTATO)
				|| !owns(ItemID.ANL_PERFECT_ROSEMARY)) stops.add(LEAF_GROW);
			stops.add(LEAF_COOK);
		}
		if (!has(VarbitID.ANL_STEW_TOLD_WHO_TO_DELIVER_TO)) stops.add(LEAF_RECIPIENTS);
		if (bowlsToFill > 0) stops.add(LEAF_FILL);
		stops.addAll(deliveries);
		stops.add(LEAF_STEW_REPORT);
	}

	private List<Stop> unfinished(List<Stop> candidates, int[] flags)
	{
		var stops = new ArrayList<Stop>();
		for (int i = 0; i < candidates.size(); i++)
			if (!has(flags[i])) stops.add(candidates.get(i));
		return stops;
	}

	private boolean has(int varbit)
	{
		return client.getVarbitValue(varbit) > 0;
	}

	private boolean owns(int item)
	{
		return owned.applyAsInt(item) > 0;
	}
}
