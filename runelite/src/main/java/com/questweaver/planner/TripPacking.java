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
	private boolean cookingEggMissing;
	private boolean expectFredCoins;
	private int allocatedCarriedCoins;
	private int allocatedBankedCoins;
	private boolean reservedFutureCoins;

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
		return take(id, required, label, false);
	}

	int takeStack(int id, int required, String label)
	{
		return take(id, required, label, true);
	}

	int reserveCoins()
	{
		if (reservedFutureCoins || items.carried(ItemID.COINS) > 0 || allocatedBankedCoins > 0) return 0;
		reservedFutureCoins = true;
		return 1;
	}

	/** Use when an NPC accepts either form. A withdrawal can join an existing noted stack. */
	int takeNoteCapable(int id, int noteId, int required, String label)
	{
		int noted = items.inventory.stream().filter(item -> item.itemId == noteId && item.noted)
			.mapToInt(item -> item.quantity).sum();
		int held = Math.min(required, items.carried(id) + noted);
		if (held > 0) add(Action.KEEP, id, held, label, "Notes accepted");
		int withdraw = Math.min(required - held, items.banked(id));
		if (withdraw > 0)
		{
			add(Action.WITHDRAW, id, withdraw, label, "Noted");
			if (noted == 0) departure++;
		}
		return held + withdraw;
	}

	private int take(int id, int required, String label, boolean stackable)
	{
		boolean coins = id == ItemID.COINS;
		int carried = items.carried(id);
		int held = Math.min(required, carried - (coins ? allocatedCarriedCoins : 0));
		if (held > 0)
		{
			Action action = held == required && (id == ItemID.EGG || id == ItemID.POT_FLOUR || id == ItemID.BUCKET_MILK
				|| id == ItemID.BOTTOMLESS_MILK_BUCKET_FILLED || id == ItemID.BALL_OF_WOOL) ? Action.READY : Action.KEEP;
			add(action, id, held, label, held < required ? "Carrying " + held + " of " + required : "");
		}
		int withdraw = Math.min(required - held, items.banked(id) - (coins ? allocatedBankedCoins : 0));
		if (withdraw > 0)
		{
			add(Action.WITHDRAW, id, withdraw, label, held + withdraw < required
				? "Unnoted · short " + (required - held - withdraw) : "Unnoted");
			if (stackable)
			{
				if (held == 0 && (!coins || carried == 0 && allocatedBankedCoins == 0)) departure++;
			}
			else departure += withdraw;
		}
		// Several costs in one pack can draw from the same stack only once.
		if (coins)
		{
			allocatedCarriedCoins += held;
			allocatedBankedCoins += withdraw;
		}
		if (id == ItemID.EGG && held + withdraw == 0)
		{
			add(Action.OBTAIN, id, 1, label, "Collect at the north farm");
			cookingEggMissing = true;
		}
		return held + withdraw;
	}

	void vessel(int id, String vessel, String spawn, int productId, String product, String source)
	{
		if (take(id, 1, vessel) == 0)
		{
			add(Action.OBTAIN, id, 1, vessel, spawn);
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
		int sheepPeak = departure + woolSlots;
		int afterFred = sheepPeak - woolDelivered + (expectFredCoins && !hasCoinStack ? 1 : 0);
		int cookPeak = cook ? afterFred + cookingSlots + (cookingEggMissing ? 1 : 0) : afterFred;
		int peak = Math.max(sheepPeak, cookPeak);
		reserve = Math.max(0, peak - departure);
		deposit = Math.max(0, peak - TripSupplies.INVENTORY_SIZE);
	}
}
