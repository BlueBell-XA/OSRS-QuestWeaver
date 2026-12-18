package com.questweaver.planner;

import com.questweaver.planner.TripSupplies.Action;
import com.questweaver.planner.TripSupplies.Entry;
import com.questweaver.planner.TripSupplies.Snapshot;
import java.util.ArrayList;
import java.util.List;
import net.runelite.api.gameval.ItemID;

/** Accounts for departure withdrawals and separate peaks before and after handing the wool to Fred. */
final class TripPacking
{
	final Snapshot items;
	final List<Entry> entries = new ArrayList<>();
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

	private void add(Action action, int id, int quantity, String name, String detail)
	{
		entries.add(new Entry(action, id, quantity, name, detail));
	}

	int take(int id, int required, String label)
	{
		int held = Math.min(required, items.carried(id));
		if (held > 0)
		{
			Action action = held == required && (id == ItemID.EGG || id == ItemID.POT_FLOUR || id == ItemID.BUCKET_MILK
				|| id == ItemID.BOTTOMLESS_MILK_BUCKET_FILLED || id == ItemID.BALL_OF_WOOL) ? Action.READY : Action.KEEP;
			add(action, id, held, label, held < required ? "Carrying " + held + " of " + required : "");
		}
		int withdraw = Math.min(required - held, items.banked(id));
		if (withdraw > 0)
		{
			add(Action.WITHDRAW, id, withdraw, label, held + withdraw < required
				? "Unnoted · short " + (required - held - withdraw) : "Unnoted");
			departure += withdraw;
		}
		if (id == ItemID.EGG && held + withdraw == 0)
		{
			add(Action.OBTAIN, id, 1, label, "Collect at the north farm");
			cookingEggMissing = true;
		}
		return held + withdraw;
	}

	void vessel(int id, String vessel, int productId, String product, String source, int price)
	{
		if (take(id, 1, vessel) == 0)
		{
			add(items.ironman ? Action.OBTAIN : Action.BUY, id, 1, vessel, "Lumbridge General Store");
			coinsNeeded += price;
			cookingSlots++;
		}
		add(Action.OBTAIN, productId, 1, product, source);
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
				add(Action.OBTAIN, ItemID.SHEARS, 1, "shears", "Take from Fred's house");
				woolSlots++;
			}
			add(Action.OBTAIN, ItemID.WOOL, missing, "wool", "Shear sheep, then spin the wool");
		}
		// If Fred rewards coins, they join a carried stack or occupy a slot of their own.
	}

	void finish(boolean cook)
	{
		boolean hasCoinStack = items.carried(ItemID.COINS) > 0;
		if (coinsNeeded > 0)
		{
			int carried = items.carried(ItemID.COINS);
			if (carried > 0)
			{
				add(Action.KEEP, ItemID.COINS, carried, "coins", "");
			}
			int withdraw = expectFredCoins ? 0 : Math.min(Math.max(0, coinsNeeded - carried), items.banked(ItemID.COINS));
			if (withdraw > 0)
			{
				add(Action.WITHDRAW, ItemID.COINS, withdraw, "coins", "For the general store");
				if (!hasCoinStack)
				{
					departure++;
					hasCoinStack = true;
				}
			}
			if (!expectFredCoins && carried + withdraw < coinsNeeded)
			{
				add(Action.OBTAIN, ItemID.COINS, coinsNeeded - carried - withdraw, "coins", "For the general store");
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
