package com.questweaver.planner;

import com.questweaver.planner.TripSupplies.Action;
import com.questweaver.planner.TripSupplies.Entry;
import com.questweaver.planner.TripSupplies.Snapshot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.runelite.api.gameval.ItemID;

final class DreamMentorFood
{
	private static final List<Food> OPTIONS = List.of(
		new Food(ItemID.POTATO, "potato", ItemID.SACK_POTATO_1),
		new Food(ItemID.ONION, "onion", ItemID.SACK_ONION_1),
		new Food(ItemID.CABBAGE, "cabbage", ItemID.SACK_CABBAGE_1),
		new Food(ItemID.COOKED_CHICKEN, "cooked chicken", 0),
		new Food(ItemID.TROUT, "trout", 0),
		new Food(ItemID.SALMON, "salmon", 0),
		new Food(ItemID.LOBSTER, "lobster", 0),
		new Food(ItemID.SWORDFISH, "swordfish", 0),
		new Food(ItemID.MONKFISH, "monkfish", 0),
		new Food(ItemID.SHARK, "shark", 0));

	private DreamMentorFood() {}

	static int pack(TripPacking packing, int feeds, boolean fresh, List<String> instructions)
	{
		if (feeds == 0) return 0;
		var options = new ArrayList<>(OPTIONS);
		int slots = 0;
		boolean usedSack = false;
		for (int index = 0; index < 3; index++)
		{
			// When resuming, any of the three foods may be next. An extra unit per type
			// in an incomplete rotation avoids guessing which food the server last accepted.
			int portions = (feeds + (fresh ? 2 - index : 2)) / 3;
			if (portions == 0) break;
			Food food = options.stream().max(Comparator.comparingInt(option -> option.score(packing.items, portions))).orElseThrow();
			options.remove(food);
			int carried = Math.min(portions, packing.items.carried(food.item));
			int sack = carried < portions ? food.sackCovering(packing.items, portions - carried) : 0;
			if (sack != 0)
			{
				packing.take(food.item, carried, food.name);
				packing.take(sack, 1, "sack of " + food.name + "s (" + food.sackSize(sack) + ")");
				usedSack = true;
			}
			else
			{
				int found = packing.take(food.item, portions, food.name);
				if (found < portions)
				{
					int missing = portions - found;
					packing.entries.add(new Entry(Action.OBTAIN, food.item, missing, food.name,
						"Pick it in Rellekka’s south-east vegetable patch or replace this whole food type with another edible food"));
					slots += missing;
				}
			}
		}
		instructions.add(feeds + " accepted feeds remain for this visit. Rotate between three different foods.");
		if (usedSack) instructions.add("Take one vegetable out of its sack before using it on Cyrisus.");
		return slots + (usedSack ? 1 : 0);
	}

	private static final class Food
	{
		final int item;
		final String name;
		final int firstSack;

		Food(int item, String name, int firstSack)
		{
			this.item = item;
			this.name = name;
			this.firstSack = firstSack;
		}

		int sackSize(int sack)
		{
			return (sack - firstSack) / 2 + 1;
		}

		int sackCovering(Snapshot items, int portions)
		{
			if (firstSack == 0) return 0;
			int banked = 0;
			// Separate item IDs encode the contents from one to ten vegetables.
			for (int size = portions; size <= 10; size++)
			{
				int sack = firstSack + 2 * (size - 1);
				if (items.carried(sack) > 0) return sack;
				if (banked == 0 && items.banked(sack) > 0) banked = sack;
			}
			return banked;
		}

		int score(Snapshot items, int portions)
		{
			int carried = Math.min(portions, items.carried(item));
			if (carried == portions) return 100 + carried;
			int sack = sackCovering(items, portions - carried);
			if (sack != 0 && items.carried(sack) > 0) return 100 + portions;
			int available = sack == 0 ? Math.min(portions, carried + items.banked(item)) : portions;
			// Prefer a complete type over buying a partial type. Vegetables are a reliable fallback.
			return available == portions ? 50 + carried : firstSack == 0 ? -1 : available;
		}
	}
}
