package com.questweaver.planner;

import com.questhelper.helpers.miniquests.alfredgrimhandsbarcrawl.BarcrawlPub;
import com.questhelper.collections.ItemCollections;
import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarPlayerID;

import static com.questweaver.planner.LumbridgeTrip.Stop.*;

/** The card records signatures independently, so each missing pub can be woven into the next trip. */
final class BarcrawlProgress
{
	static final WorldPoint OUTPOST_LANDING = new WorldPoint(2520, 3571, 0);
	private final EnumSet<BarcrawlPub> remaining = EnumSet.allOf(BarcrawlPub.class);
	private final Stop first;

	BarcrawlProgress(Client client, TripSupplies.Snapshot items, boolean ownsCard)
	{
		int card = client.getVarpValue(VarPlayerID.BARCRAWL);
		boolean issued = (card & 1) != 0;
		boolean bankKnown = items != null && (!items.bankAccess || items.bank.isPresent());
		first = !issued ? BC_START : ownsCard ? null : BC_REPLACE;
		// A confirmed loss resets the card when replaced. With an unknown bank, retain the observed signatures.
		if (issued && (ownsCard || !bankKnown)) remaining.removeIf(pub -> pub.signed(card));
	}

	List<Stop> remaining()
	{
		var result = new ArrayList<Stop>();
		if (first != null) result.add(first);
		for (var pub : remaining) result.add(stop(pub));
		result.add(BC_FINISH);
		return result;
	}

	int remainingCost()
	{
		return remaining.stream().mapToInt(pub -> pub.fare).sum();
	}

	void addLanes(List<List<Stop>> chains, Map<Stop, String> blocked, Map<Stop, Set<Stop>> requires, Set<Stop> skipped)
	{
		if (first != null && skipped.contains(first))
		{
			blocked.put(BC_FINISH, "Restore the Barcrawl card checkpoint before collecting signatures.");
			return;
		}
		if (first != null) chains.add(List.of(first));
		var signatures = new TreeSet<Stop>();
		for (var pub : remaining)
		{
			var stop = stop(pub);
			if (skipped.contains(stop))
				blocked.put(BC_FINISH, "Restore the skipped pub visit before handing in the Barcrawl card.");
			else
			{
				chains.add(List.of(stop));
				signatures.add(stop);
				if (first != null) requires.put(stop, Set.of(first));
			}
		}
		if (blocked.containsKey(BC_FINISH) || skipped.contains(BC_FINISH)) return;
		chains.add(List.of(BC_FINISH));
		if (!signatures.isEmpty()) requires.put(BC_FINISH, Set.copyOf(signatures));
		else if (first != null) requires.put(BC_FINISH, Set.of(first));
	}

	static BarcrawlPub pub(Stop stop)
	{
		if (stop.quest != BC_START.quest || stop == BC_START || stop == BC_REPLACE || stop == BC_FINISH) return null;
		return BarcrawlPub.valueOf(stop.name().substring(3));
	}

	private static Stop stop(BarcrawlPub pub)
	{
		return Stop.valueOf("BC_" + pub.name());
	}

	static TravelLeg outpostJourney(WorldPoint player, TripSupplies.Snapshot items)
	{
		if (player == null || player.getY() > 4000 || items == null || player.distanceTo2D(OUTPOST_LANDING) < 45) return null;
		var necklaces = ItemCollections.GAMES_NECKLACES.getItems();
		if (necklaces.stream().noneMatch(id -> items.carried(id) > 0)
			&& items.equipment.stream().noneMatch(item -> necklaces.contains(item.itemId))) return null;
		return new TravelLeg(player, OUTPOST_LANDING, "Games necklace", "Rub your charged games necklace and select Barbarian Outpost.",
			"Teleport to Barbarian Outpost", 12);
	}
}
