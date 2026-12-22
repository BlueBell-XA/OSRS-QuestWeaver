package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntPredicate;
import net.runelite.api.gameval.ItemID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The chapter ends at the banquet scene. Ingredient sourcing ends as soon as the cook has accepted the hand-in. */
final class FeastOpeningProgress
{
	private final IntPredicate owns;
	final int phase;

	FeastOpeningProgress(IntPredicate owns, int phase)
	{
		this.owns = owns;
		this.phase = phase;
	}

	List<Stop> remaining()
	{
		var route = new ArrayList<Stop>();
		if (phase == 0) route.add(RFO_START);
		if (phase < 2)
		{
			if (!owns.test(ItemID.EYE_OF_NEWT)) route.add(RFO_NEWT);
			if (!owns.test(ItemID.GREENMANS_ALE)) route.add(RFO_ALE);
			if (!owns.test(ItemID.ROTTEN_TOMATO)) route.add(RFO_TOMATO);
			if (!owns.test(ItemID.HUNDRED_FRUIT_BLAST))
			{
				if (!owns.test(ItemID.FRUIT_BLAST)) route.add(RFO_FRUIT);
				if (!owns.test(ItemID.ASHES)) route.add(RFO_ASHES);
				route.add(RFO_DIRTY);
			}
			route.add(RFO_HAND_IN);
		}
		route.add(RFO_FINISH);
		return route;
	}

	void addLanes(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires, Set<Stop> skipped)
	{
		if (phase >= 2)
		{
			LumbridgeTrip.addRemaining(chains, List.of(RFO_FINISH), skipped);
			return;
		}
		if (phase == 0)
		{
			if (skipped.contains(RFO_START))
			{
				blocked.put(RFO_FINISH, "Restore the opening conversation with the cook.");
				return;
			}
			chains.add(List.of(RFO_START));
		}

		var handIn = new TreeSet<Stop>();
		var drink = new TreeSet<Stop>();
		var remaining = remaining();
		for (Stop source : List.of(RFO_NEWT, RFO_ALE, RFO_TOMATO, RFO_FRUIT, RFO_ASHES))
		{
			if (!remaining.contains(source)) continue;
			if (source == RFO_FRUIT || source == RFO_ASHES) drink.add(source);
			else handIn.add(source);
			if (!skipped.contains(source))
			{
				chains.add(List.of(source));
				if (phase == 0) requires.put(source, Set.of(RFO_START));
			}
		}
		if (remaining.contains(RFO_DIRTY))
		{
			handIn.add(RFO_DIRTY);
			if (drink.stream().noneMatch(skipped::contains) && !skipped.contains(RFO_DIRTY))
			{
				chains.add(List.of(RFO_DIRTY));
				if (!drink.isEmpty()) requires.put(RFO_DIRTY, Set.copyOf(drink));
				else if (phase == 0) requires.put(RFO_DIRTY, Set.of(RFO_START));
			}
		}
		if (handIn.stream().anyMatch(skipped::contains) || drink.stream().anyMatch(skipped::contains) || skipped.contains(RFO_HAND_IN))
		{
			blocked.put(RFO_FINISH, "Restore the skipped feast ingredient or cook hand-in.");
			return;
		}
		LumbridgeTrip.addRemaining(chains, List.of(RFO_HAND_IN, RFO_FINISH), skipped);
		if (!handIn.isEmpty()) requires.put(RFO_HAND_IN, Set.copyOf(handIn));
		else if (phase == 0) requires.put(RFO_HAND_IN, Set.of(RFO_START));
	}
}
