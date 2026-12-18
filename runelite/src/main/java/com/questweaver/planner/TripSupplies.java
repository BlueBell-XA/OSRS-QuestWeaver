package com.questweaver.planner;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.gameval.ItemID;

/** Read-only snapshot. An absent bank means that a live bank inventory could not be confirmed. */
public final class TripSupplies
{
	public static final int EGG_DELIVERED = 1;
	public static final int MILK_DELIVERED = 2;
	public static final int FLOUR_DELIVERED = 4;
	public static final int ALL_DELIVERED = EGG_DELIVERED | MILK_DELIVERED | FLOUR_DELIVERED;
	public static final int INVENTORY_SIZE = 28;

	public enum Action
	{
		READY("Ready"), KEEP("Keep"), WITHDRAW("Withdraw"), BUY("Buy"), OBTAIN("Obtain");

		public final String label;

		Action(String label)
		{
			this.label = label;
		}
	}

	@Value
	public static class Entry
	{
		Action action;
		int itemId;
		int quantity;
		String name;
		String detail;

		String withdrawalAdvice()
		{
			return "Withdraw " + quantity + (itemId == ItemID.COINS ? " coins" : " × " + name + " (unnoted)");
		}
	}

	public static final class Stack
	{
		public final int itemId;
		public final int quantity;
		public final boolean noted;

		public Stack(int itemId, int quantity, boolean noted)
		{
			this.itemId = itemId;
			this.quantity = quantity;
			this.noted = noted;
		}
	}

	public static final class Snapshot
	{
		final List<Stack> inventory;
		final List<Stack> equipment;
		final Optional<List<Stack>> bank;
		final boolean ironman;

		public Snapshot(List<Stack> inventory, List<Stack> equipment, Optional<List<Stack>> bank, boolean ironman)
		{
			this.inventory = List.copyOf(inventory);
			this.equipment = List.copyOf(equipment);
			this.bank = bank.map(List::copyOf);
			this.ironman = ironman;
		}

		int carried(int id)
		{
			return available(inventory, id);
		}

		int banked(int id)
		{
			return bank.map(items -> available(items, id)).orElse(0);
		}

		private static int available(List<Stack> items, int id)
		{
			return items.stream().filter(item -> item.itemId == id && !item.noted).mapToInt(item -> item.quantity).sum();
		}

		public boolean hasAllIngredients(int delivered)
		{
			return ((delivered & EGG_DELIVERED) != 0 || carried(ItemID.EGG) != 0)
				&& ((delivered & MILK_DELIVERED) != 0 || carried(ItemID.BUCKET_MILK) != 0
					|| carried(ItemID.BOTTOMLESS_MILK_BUCKET_FILLED) != 0)
				&& ((delivered & FLOUR_DELIVERED) != 0 || carried(ItemID.POT_FLOUR) != 0);
		}
	}

	@Value
	public static class Pack
	{
		public final List<Entry> entries;
		public final List<String> withdrawals;
		public final int leaveFree;
		public final int deposit;
		public final boolean bankConfirmed;

		private Pack(List<Entry> entries, int leaveFree, int deposit, boolean bankConfirmed)
		{
			this.entries = List.copyOf(entries);
			this.withdrawals = entries.stream().filter(entry -> entry.action == Action.WITHDRAW)
				.map(Entry::withdrawalAdvice).collect(Collectors.toUnmodifiableList());
			this.leaveFree = leaveFree;
			this.deposit = deposit;
			this.bankConfirmed = bankConfirmed;
		}
	}

	private TripSupplies() {}

	public static Pack pack(Snapshot items, int woolNeeded, boolean finishCook, int delivered)
	{
		TripPacking packing = new TripPacking(items);
		if (finishCook)
		{
			if ((delivered & EGG_DELIVERED) == 0)
			{
				packing.take(ItemID.EGG, 1, "egg");
			}
			if ((delivered & MILK_DELIVERED) == 0
				&& (packing.take(ItemID.BUCKET_MILK, 1, "bucket of milk") == 0))
			{
				if (packing.take(ItemID.BOTTOMLESS_MILK_BUCKET_FILLED, 1, "bottomless milk bucket") == 0)
				{
					packing.vessel(ItemID.BUCKET_EMPTY, "bucket", ItemID.BUCKET_MILK, "bucket of milk", "Fill at the dairy cow", 2);
				}
			}
			if ((delivered & FLOUR_DELIVERED) == 0 && packing.take(ItemID.POT_FLOUR, 1, "pot of flour") == 0)
			{
				packing.vessel(ItemID.POT_EMPTY, "pot", ItemID.POT_FLOUR, "pot of flour", "Gather grain and mill it", 1);
				if (items.carried(ItemID.GRAIN) == 0)
				{
					packing.cookingSlots++;
				}
			}
		}
		if (woolNeeded > 0)
		{
			packing.wool(woolNeeded);
		}
		packing.finish(finishCook);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent());
	}
}
