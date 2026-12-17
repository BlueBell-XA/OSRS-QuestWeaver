package com.questweaver.planner;

import com.questweaver.planner.TripSupplies.Action;
import com.questweaver.planner.TripSupplies.Snapshot;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.gameval.ItemID;

/** Accounts for departure withdrawals and separate peaks before and after handing the wool to Fred. */
final class TripPacking
{
	final Snapshot items;
	final List<String> lines = new ArrayList<>();
	final List<String> withdrawals = new ArrayList<>();
	int cookingSlots;
	int reserve;
	int deposit;

	private int departure;
	private int woolSlots;
	private int woolDelivered;
	private int coinsNeeded;
	private boolean cookingEggMissing;
	private boolean expectFredCoins;

	TripPacking(Snapshot items)
	{
		this.items = items;
		departure = items.inventory.size();
	}

	private void add(Action action, String item)
	{
		String line = action.label + " " + item;
		lines.add(line);
		if (action == Action.WITHDRAW)
		{
			withdrawals.add(line);
		}
	}

	int take(int id, int required, String label)
	{
		int held = Math.min(required, items.carried(id));
		if (held > 0)
		{
			add(Action.KEEP, held + " × " + label);
		}
		int withdraw = Math.min(required - held, items.banked(id));
		if (withdraw > 0)
		{
			add(Action.WITHDRAW, withdraw + " × " + label + " (unnoted)");
			departure += withdraw;
		}
		if (id == ItemID.EGG && held + withdraw == 0)
		{
			add(Action.OBTAIN, "an egg at the north farm");
			cookingEggMissing = true;
		}
		return held + withdraw;
	}

	void vessel(int id, String vessel, String source, int price)
	{
		if (take(id, 1, vessel) == 0)
		{
			if (items.ironman)
			{
				add(Action.OBTAIN, "a " + vessel + " at the Lumbridge General Store");
			}
			else
			{
				add(Action.BUY, "a " + vessel + " from the Lumbridge General Store");
			}
			coinsNeeded += price;
			cookingSlots++;
		}
		add(Action.OBTAIN, source);
	}

	void wool(int need)
	{
		int balls = take(ItemID.BALL_OF_WOOL, need, "ball of wool");
		int raw = take(ItemID.WOOL, need - balls, "wool to spin");
		int missing = need - balls - raw;
		woolDelivered = need;
		expectFredCoins = true;
		woolSlots = missing;
		if (missing > 0)
		{
			if (take(ItemID.SHEARS, 1, "shears") == 0)
			{
				add(Action.OBTAIN, "shears from Fred's house");
				woolSlots++;
			}
			add(Action.OBTAIN, missing + " wool from the sheep, then spin it");
		}
		// Sheep Shearer returns 60 coins. A current stack keeps both the initial and reward coins in one slot.
	}

	void finish(boolean cook)
	{
		boolean hasCoinStack = items.carried(ItemID.COINS) > 0;
		if (coinsNeeded > 0)
		{
			int carried = items.carried(ItemID.COINS);
			if (carried > 0)
			{
				add(Action.KEEP, "coins already carried");
			}
			int withdraw = expectFredCoins ? 0 : Math.min(Math.max(0, coinsNeeded - carried), items.banked(ItemID.COINS));
			if (withdraw > 0)
			{
				add(Action.WITHDRAW, withdraw + " coins");
				if (!hasCoinStack)
				{
					departure++;
					hasCoinStack = true;
				}
			}
			if (!expectFredCoins && carried + withdraw < coinsNeeded)
			{
				add(Action.OBTAIN, (coinsNeeded - carried - withdraw) + " coins for the general store");
				if (!hasCoinStack)
				{
					cookingSlots++;
				}
			}
		}
		int sheepPeak = departure + woolSlots;
		int afterFred = sheepPeak - woolDelivered + (expectFredCoins && !hasCoinStack ? 1 : 0);
		int cookPeak = cook ? afterFred + cookingSlots + (cookingEggMissing ? 1 : 0) : afterFred;
		int peak = Math.max(sheepPeak, cookPeak);
		reserve = Math.max(0, peak - departure);
		deposit = Math.max(0, peak - TripSupplies.INVENTORY_SIZE);
	}
}
