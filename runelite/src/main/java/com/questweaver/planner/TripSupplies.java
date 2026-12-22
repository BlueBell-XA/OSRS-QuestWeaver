package com.questweaver.planner;

import com.questhelper.helpers.quests.kingsransom.KingsRansom;
import com.questhelper.collections.ItemCollections;
import com.questhelper.helpers.quests.enakhraslament.EnakhrasLament;
import com.questhelper.helpers.quests.shadowsofcustodia.ShadowsOfCustodia;
import com.questhelper.helpers.quests.shadowofthestorm.ShadowOfTheStorm.DisguiseSlot;
import com.questhelper.helpers.quests.clientofkourend.ClientOfKourend;
import com.questhelper.helpers.quests.thefinaldawn.TheFinalDawn;
import com.questhelper.questinfo.QuestHelperQuest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;

import static com.questhelper.helpers.quests.thefremenniktrials.TheFremennikTrials.PlanningEvidence.*;

/** Read-only snapshot. An absent bank means that a live bank inventory could not be confirmed. */
public final class TripSupplies
{
	public static final int EGG_DELIVERED = 1;
	public static final int MILK_DELIVERED = 2;
	public static final int FLOUR_DELIVERED = 4;
	public static final int ALL_DELIVERED = EGG_DELIVERED | MILK_DELIVERED | FLOUR_DELIVERED;
	public static final int INVENTORY_SIZE = 28;
	static final List<Integer> MAGIC_ESSENCE = List.of(ItemID._1DOSEMAGICESS, ItemID._2DOSEMAGICESS,
		ItemID._3DOSEMAGICESS, ItemID._4DOSEMAGICESS);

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
			return "Withdraw " + quantity + (itemId == ItemID.COINS ? (quantity == 1 ? " coin" : " coins")
				: " × " + name + ("Noted".equals(detail) ? " (noted)" : " (unnoted)"));
		}

		boolean isCoinShortfall()
		{
			return itemId == ItemID.COINS && action == Action.OBTAIN;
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
		final boolean bankAccess;
		final boolean bankLive;

		public Snapshot(List<Stack> inventory, List<Stack> equipment, Optional<List<Stack>> bank, boolean ironman)
		{
			this(inventory, equipment, bank, ironman, true);
		}

		Snapshot(List<Stack> inventory, List<Stack> equipment, Optional<List<Stack>> bank, boolean ironman, boolean bankAccess)
		{
			this(inventory, equipment, bank, ironman, bankAccess, bank.isPresent());
		}

		Snapshot(List<Stack> inventory, List<Stack> equipment, Optional<List<Stack>> bank, boolean ironman, boolean bankAccess,
			boolean bankLive)
		{
			this.inventory = List.copyOf(inventory);
			this.equipment = List.copyOf(equipment);
			this.bank = bankAccess ? bank.map(List::copyOf) : Optional.empty();
			this.ironman = ironman;
			this.bankAccess = bankAccess;
			this.bankLive = bankAccess && bankLive;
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
		public final List<String> instructions;

		private Pack(List<Entry> entries, int leaveFree, int deposit, boolean bankConfirmed)
		{
			this(entries, leaveFree, deposit, bankConfirmed, List.of());
		}

		private Pack(List<Entry> entries, int leaveFree, int deposit, boolean bankConfirmed, List<String> instructions)
		{
			this.entries = List.copyOf(entries);
			this.instructions = List.copyOf(instructions);
			this.withdrawals = entries.stream().filter(entry -> entry.action == Action.WITHDRAW)
				.map(Entry::withdrawalAdvice).collect(Collectors.toUnmodifiableList());
			this.leaveFree = leaveFree;
			this.deposit = deposit;
			this.bankConfirmed = bankConfirmed;
		}

		String coinShortfallAdvice(boolean bankUnavailable)
		{
			long missing = entries.stream().filter(Entry::isCoinShortfall).mapToLong(Entry::getQuantity).sum();
			if (missing == 0) return "";
			String amount = String.format(java.util.Locale.ROOT, "%,d GP", missing);
			return bankConfirmed || bankUnavailable ? "Make another " + amount + "."
				: "Check your bank for the remaining " + amount + ".";
		}
	}

	private TripSupplies() {}

	static Pack capePack(Snapshot items)
	{
		var packing = new TripPacking(items);
		packing.cookingSlots = CapeCompletion.REWARD_SLOTS + coinBudget(packing, CapeCompletion.PRICE, "cape purchase coins",
			"The Wise Old Man charges 99,000 coins for the cape and hood.");
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent());
	}

	static int occupiedHands(net.runelite.api.Client client)
	{
		var equipment = client.getItemContainer(net.runelite.api.gameval.InventoryID.WORN);
		if (equipment == null) return 0;
		var weapon = equipment.getItem(net.runelite.api.EquipmentInventorySlot.WEAPON.getSlotIdx());
		var shield = equipment.getItem(net.runelite.api.EquipmentInventorySlot.SHIELD.getSlotIdx());
		return (weapon != null && weapon.getId() > 0 ? 1 : 0) + (shield != null && shield.getId() > 0 ? 1 : 0);
	}

	static Pack runePack(Snapshot items, LumbridgeTrip.Stop stop, int required)
	{
		TripPacking packing = new TripPacking(items);
		int extraSlot = stop == LumbridgeTrip.Stop.MEET_DUKE ? 1 : 0;
		if (required != 0)
		{
			String name;
			String source;
			switch (stop.ordinal())
			{
				case CheckpointId.GET_PACKAGE:
					name = "air talisman";
					source = "Ask Duke Horacio for another";
					break;
				case CheckpointId.GET_NOTES:
					name = "research package";
					source = "Ask Sedridor for another";
					break;
				default:
					name = "research notes";
					source = "Ask Aubury for another";
			}
			if (packing.take(required, 1, name) == 0)
			{
				packing.entries.add(new Entry(Action.OBTAIN, required, 1, name, source));
				extraSlot = 1;
			}
		}
		else if (stop == LumbridgeTrip.Stop.GET_PACKAGE || stop == LumbridgeTrip.Stop.RETURN_NOTES)
		{
			// The dialogue has consumed the input. Leave room for the item it gives next.
			extraSlot = 1;
		}
		packing.cookingSlots = extraSlot;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent());
	}

	static Pack treasurePack(Snapshot items, LumbridgeTrip.Stop stop, boolean needCasket)
	{
		TripPacking packing = new TripPacking(items);
		// The scroll fits in one slot and is replaced by other quest items at each dig.
		int extraSlots = stop == LumbridgeTrip.Stop.MEET_VEOS ? 1 : 0;
		if (stop == LumbridgeTrip.Stop.RETURN_CASKET)
		{
			// The hand-in gives a lamp, coins and potentially a scroll box. Allow for all three.
			extraSlots = items.carried(ItemID.COINS) > 0 ? 2 : 3;
			if (needCasket)
			{
				// Veos consumes the casket before granting the reward. Recover it if it is missing.
				extraSlots--;
				if (packing.take(ItemID.CLUEQUEST_CASKET, 1, "ancient casket") == 0)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.CLUEQUEST_CASKET, 1, "ancient casket",
						"Dig again in the Draynor pig pen"));
					extraSlots += 1 + takeSpade(packing);
				}
			}
		}
		else
		{
			extraSlots += takeSpade(packing);
		}
		packing.cookingSlots = extraSlots;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent());
	}

	private static int takeSpade(TripPacking packing)
	{
		if (packing.take(ItemID.SPADE, 1, "spade") > 0)
		{
			return 0;
		}
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.SPADE, 1, "spade",
			"Collect at Draynor Manor or buy for 3 coins at Lumbridge General Store"));
		return 1;
	}

	static Pack kourendPack(Snapshot items, LumbridgeTrip.Stop stop, int progress, boolean inKourend)
	{
		TripPacking packing = new TripPacking(items);
		int slots = 0;
		switch (stop.ordinal())
		{
			case CheckpointId.KOUREND_START:
				slots = 1 + takeFeather(packing, inKourend);
				break;
			case CheckpointId.KOUREND_QUILL:
				slots = questItem(packing, ItemID.VEOS_SCROLL, "enchanted scroll", "Ask Veos for a replacement scroll");
				if (packing.take(ItemID.VEOS_QUILL, 1, "enchanted quill") == 0)
				{
					slots += takeFeather(packing, inKourend);
					// A carried stack can survive the use of one feather. The quill then needs its own slot.
					if (ClientOfKourend.FEATHER_IDS.stream().anyMatch(id -> items.carried(id) > 1))
					{
						slots++;
					}
				}
				break;
			case CheckpointId.KOUREND_GET_ORB:
				if (progress < 3)
				{
					slots += questItem(packing, ItemID.VEOS_SCROLL, "enchanted scroll", "Ask Veos for a replacement scroll");
					slots += questItem(packing, ItemID.VEOS_QUILL, "enchanted quill", "Use a feather on the enchanted scroll");
				}
				else
				{
					slots = 1;
				}
				break;
			case CheckpointId.KOUREND_ALTAR:
				slots = questItem(packing, ItemID.VEOS_ORB, "mysterious orb", "Ask Veos to replace the Client of Kourend orb");
				break;
			case CheckpointId.KOUREND_FINISH:
				// Both unbankable lamps and Kharedst's memoirs need distinct inventory slots.
				slots = 3;
				break;
			default:
				if (KourendRoute.store(stop) != null)
				{
					slots += questItem(packing, ItemID.VEOS_SCROLL, "enchanted scroll", "Ask Veos for a replacement scroll");
					slots += questItem(packing, ItemID.VEOS_QUILL, "enchanted quill", "Use a feather on the enchanted scroll");
				}
				break;
		}
		packing.cookingSlots = slots;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent());
	}

	private static int takeFeather(TripPacking packing, boolean inKourend)
	{
		var ids = ClientOfKourend.FEATHER_IDS;
		int item = ids.stream().filter(id -> packing.items.carried(id) > 0).findFirst()
			.orElseGet(() -> ids.stream().filter(id -> packing.items.banked(id) > 0).findFirst().orElse(ItemID.FEATHER));
		if (packing.take(item, 1, "feather") > 0)
		{
			return 0;
		}
		boolean canBuy = !inKourend && packing.items.carried(ItemID.COINS) >= 2;
		String source = inKourend ? "Collect a feather at Mary and Gordon's farm in Kebos"
			: canBuy ? "Buy from Gerrant in Port Sarim for 2 coins" : "Collect from chickens or bring 2 coins for Gerrant";
		packing.entries.add(new Entry(canBuy ? Action.BUY : Action.OBTAIN, ItemID.FEATHER, 1, "feather", source));
		return 1;
	}

	static Pack runecraftPack(Snapshot items, LumbridgeTrip.Stop stop, int progress)
	{
		TripPacking packing = new TripPacking(items);
		int slots = 0;
		switch (stop.ordinal())
		{
			case CheckpointId.ABYSS_ORB:
			case CheckpointId.TEMPLE_START:
			case CheckpointId.TEMPLE_FINISH:
				slots = 1;
				break;
			case CheckpointId.ABYSS_AUBURY:
			case CheckpointId.ABYSS_SEDRIDOR:
			case CheckpointId.ABYSS_CROMPERTY:
				slots = questItem(packing, ItemID.SCRYING_ORB_EMPTY, "scrying orb",
					"Recover it from the Mage of Zamorak at the Varrock chapel");
				break;
			case CheckpointId.ABYSS_RETURN:
				// At progress 3 the orb has already been handed in. Leave room for the rewards.
				slots = progress >= 3 ? 2 : 1 + questItem(packing, ItemID.SCRYING_ORB_FULL, "charged scrying orb",
					"Recover the orb from the Mage of Zamorak");
				break;
			case CheckpointId.TEMPLE_TEA:
			case CheckpointId.TEMPLE_ABYSS:
				if (progress < 30)
				{
					slots += questItem(packing, ItemID.TOTE_AMULET, "Eye Amulet", "Recover it from Wizard Persten");
					if (packing.take(ItemID.BUCKET_WATER, 1, "bucket of water") == 0)
					{
						slots += questItem(packing, ItemID.BUCKET_EMPTY, "bucket",
							"Collect the bucket in the tent east of Al Kharid's silk trader");
						packing.entries.add(new Entry(Action.OBTAIN, ItemID.BUCKET_WATER, 1, "bucket of water",
							"Fill the bucket at a water source"));
					}
					if (progress < 20 && packing.take(ItemID.TOTE_CUP_OF_TEA_STRONG, 1, "strong tea") == 0)
					{
						packing.entries.add(new Entry(Action.OBTAIN, ItemID.TOTE_CUP_OF_TEA_STRONG, 1, "strong tea",
							"Ask the Tea Seller at Varrock's east gate"));
						slots++;
					}
				}
				else if (progress < 45)
				{
					slots += questItem(packing, ItemID.TOTE_AMULET, "Eye Amulet", "Recover it from Wizard Persten");
				}
				slots++;
				break;
			case CheckpointId.TEMPLE_RETURN:
			case CheckpointId.TEMPLE_TOWER:
				if (progress < 55)
				{
					slots += questItem(packing, ItemID.TOTE_AMULET, "Eye Amulet", "Recover it from Wizard Persten");
				}
				if (progress < 65)
				{
					slots += questItem(packing, ItemID.TOTE_INCANTATION, "Abyssal incantation",
						progress < 55 ? "Recover it from the Dark Mage in the Abyss" : "Recover it from Wizard Persten");
				}
				break;
			case CheckpointId.TEMPLE_TUTORIAL:
				// Keep room for the tools, essence and rune stacks named by the in-game tutorial.
				slots = 8;
				break;
			default:
				break;
		}
		packing.cookingSlots = slots;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent());
	}

	static Pack housePack(Snapshot items, LumbridgeTrip.Stop stop, HouseRoute houses)
	{
		int progress = houses.progress(stop);
		TripPacking packing = new TripPacking(items);
		var instructions = new java.util.ArrayList<String>();
		int reserve = 0;
		int rewardSpace = items.carried(ItemID.COINS) > 0 ? 1 : 2;
		switch (stop.ordinal())
		{
			case CheckpointId.QUEEN_START:
				if (progress < 4 && packing.take(ItemID.STEW, 1, "stew") == 0)
				{
					boolean canPrepareStew = houses.cooking >= 25;
					packing.entries.add(new Entry(canPrepareStew ? Action.OBTAIN : Action.BUY, ItemID.STEW, 1, "stew", ""));
					reserve = (canPrepareStew ? 3 : 1)
						+ coinBudget(packing, canPrepareStew ? 6 : 20, "stew money", "");
				}
				break;
			case CheckpointId.QUEEN_EVIDENCE:
			case CheckpointId.DEPTHS_BOOK:
				reserve = 1;
				break;
			case CheckpointId.QUEEN_HAND_IN:
				reserve = rewardSpace;
				if (progress < 12)
				{
					reserve = Math.max(0, reserve - 1) + questItem(packing, ItemID.PISCQUEST_DOCUMENTS,
						"Hughes's letter", "Retrieve the original letter from the upstairs chest in Kingstown");
				}
				break;
			case CheckpointId.DEPTHS_CAVE:
				reserve = 1;
				instructions.add("Bring a usable weapon and enough food for the Sand Snake.");
				break;
			case CheckpointId.DEPTHS_RETURN:
				reserve = Math.max(0, rewardSpace - 1) + questItem(packing, ItemID.HOSIDIUSQUEST_ACCORD,
					"original Royal Accord", "Recover the Accord from the chest in the Crabclaw Caves");
				break;
			case CheckpointId.ASCENT_TOWER:
			case CheckpointId.ASCENT_TRACK:
				instructions.add("Bring suitable combat gear and food for the souls.");
				break;
			case CheckpointId.ASCENT_FINISH:
			case CheckpointId.TOWER_REPORT:
			case CheckpointId.TALE_FINISH:
				reserve = rewardSpace;
				break;
			case CheckpointId.TOWER_PUZZLES:
				instructions.add("Use the tinderbox and jugs in the tower. Bring food and antipoison for the approach if needed.");
				reserve = 7;
				break;
			case CheckpointId.TOWER_HAMMER:
				reserve = questItem(packing, ItemID.LOVAQUEST_HAMMER, "Dinh's hammer", "Recover the hammer from the tower display case");
				break;
			case CheckpointId.TALE_ARCHIVE:
				instructions.add("Bring usable melee, ranged and magic attacks for the three crystals.");
				break;
			case CheckpointId.TALE_EXPEDITION:
				if (progress < 9)
				{
					reserve += questItem(packing, ItemID.ROPE, "rope", "Obtain a rope from a general store before the crevice");
				}
				if (progress < 10)
				{
					reserve += takePickaxe(packing, houses.mining);
				}
				reserve++;
				instructions.add("Bring combat gear, food and antipoison for the expedition.");
				break;
			default:
				break;
		}
		packing.cookingSlots = reserve;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent(), instructions);
	}

	static Pack regionalPack(Snapshot observed, LumbridgeTrip.Stop stop, RegionalRoute route)
	{
		var items = stop.quest == QuestHelperQuest.CABIN_FEVER && route.cabinFever != null && route.cabinFever.atSea()
			? new Snapshot(observed.inventory, observed.equipment, Optional.empty(), observed.ironman, false) : observed;
		var packing = new TripPacking(items);
		var instructions = new java.util.ArrayList<String>();
		int progress = route.progress(stop);
		int reserve = 0;
		int rockSpend = stop.quest == QuestHelperQuest.BETWEEN_A_ROCK ? route.betweenRock.fareFor(stop) : 0;
		if (stop == LumbridgeTrip.Stop.DEV_ILLUMINATE || stop == LumbridgeTrip.Stop.DEV_ABYSS
			|| stop == LumbridgeTrip.Stop.DEV_SAIL)
			instructions.add(items.bankAccess ? "Store prohibited weapons and armour before travelling to Entrana."
				: "Check carried and equipped items against Entrana’s restrictions before setting out.");
		switch (stop.ordinal())
		{
			case CheckpointId.FFG_VOYAGE: case CheckpointId.FFG_TOOLS: case CheckpointId.FFG_MINE: case CheckpointId.FFG_CORE:
			case CheckpointId.FFG_HAT: case CheckpointId.FFG_CAVERN: case CheckpointId.FFG_GOLEM: case CheckpointId.FFG_REPAIR:
			case CheckpointId.FFG_CHEST: case CheckpointId.FFG_EXTRACT: case CheckpointId.FFG_STAIRS: case CheckpointId.FFG_BODY: case CheckpointId.FFG_LETTER:
				reserve = fallenGracePack(packing, route, stop, instructions);
				break;
			case CheckpointId.GRIM_FEATHER: case CheckpointId.GRIM_FEATHER_REPORT: case CheckpointId.GRIM_BASEMENT:
			case CheckpointId.GRIM_SEARCH: case CheckpointId.GRIM_ROOT: case CheckpointId.GRIM_BREW: case CheckpointId.GRIM_SHRINK: case CheckpointId.GRIM_MOUSE:
			case CheckpointId.GRIM_PENDANT: case CheckpointId.GRIM_HELMET: case CheckpointId.GRIM_HELMET_REPORT:
			case CheckpointId.GRIM_BEANS: case CheckpointId.GRIM_PLANT: case CheckpointId.GRIM_WATER: case CheckpointId.GRIM_CLOUD:
			case CheckpointId.GRIM_GOBLIN: case CheckpointId.GRIM_GOLD_REPORT: case CheckpointId.GRIM_SHRINK_BEAN:
			case CheckpointId.GRIM_CHOP: case CheckpointId.GRIM_FINISH:
				reserve = grimTalesPack(packing, route, stop, instructions);
				break;
			case CheckpointId.TRIO_BAIT: case CheckpointId.TRIO_LUBUFU: case CheckpointId.TRIO_TIADECHE: case CheckpointId.TRIO_FISH:
			case CheckpointId.TRIO_POISON: case CheckpointId.TRIO_SPEAR: case CheckpointId.TRIO_POTION: case CheckpointId.TRIO_GIVE_SPEAR:
			case CheckpointId.TRIO_MONKEY: case CheckpointId.TRIO_SKIN: case CheckpointId.TRIO_SANDWICH: case CheckpointId.TRIO_JOGRE:
			case CheckpointId.TRIO_BURN: case CheckpointId.TRIO_FURNACE: case CheckpointId.TRIO_MARINATE: case CheckpointId.TRIO_RUM:
			case CheckpointId.TRIO_BANANA: case CheckpointId.TRIO_TINSAY: case CheckpointId.TRIO_MANUAL:
			case CheckpointId.TRIO_MANUAL_REPORT: case CheckpointId.TRIO_FINISH:
				reserve = taiTrioPack(packing, route.taiTrio, stop, instructions);
				break;
			case CheckpointId.GA_FLOUR: case CheckpointId.GA_TRACK: case CheckpointId.GA_ENTER: case CheckpointId.GA_CLAY: case CheckpointId.GA_PLANKS: case CheckpointId.GA_REPORT: case CheckpointId.GA_SOFTEN:
			case CheckpointId.GA_SHAPE: case CheckpointId.GA_SHOW_CLAY: case CheckpointId.GA_FUR: case CheckpointId.GA_SHOW_FUR: case CheckpointId.GA_DYE: case CheckpointId.GA_SHOW_DYE: case CheckpointId.GA_MOUNT:
			case CheckpointId.GA_FINISH:
				reserve = gettingAheadPack(packing, route.mining, stop, instructions);
				break;
			case CheckpointId.MBA_RANGER:
				instructions.add("Bring a melee weapon or get a bronze sword from Harlan. Leave room for the bow and arrows dropped by the ranger.");
				reserve = items.carried(ItemID.BRONZE_ARROW) > 0 ? 1 : 2;
				break;
			case CheckpointId.MBA_MAGE:
				instructions.add("Use the ranger’s shortbow and arrows or bring usable combat gear. Leave room for the staff and runes dropped by the mage.");
				reserve = 1 + (items.carried(ItemID.AIRRUNE) == 0 ? 1 : 0) + (items.carried(ItemID.MINDRUNE) == 0 ? 1 : 0);
				break;
			case CheckpointId.MBA_WARRIOR:
				instructions.add("Bring a usable ranged weapon and ammunition or a staff and runes. Take food if needed.");
				break;
			case CheckpointId.MBA_FINISH:
				reserve = 4 + (items.carried(ItemID.COINS) == 0 ? 1 : 0);
				break;
			case CheckpointId.WOTW_START:
				instructions.add("Leave room for the evidence gathered in Land’s End and Hosidius.");
				reserve = 5;
				break;
			case CheckpointId.WOTW_CERTIFICATE: case CheckpointId.WOTW_BUTCHER: case CheckpointId.WOTW_FINISH:
				reserve = 1;
				break;
			case CheckpointId.WOTW_BODY: case CheckpointId.WOTW_COMPOST:
				reserve = 2;
				break;
			case CheckpointId.LEAF_PICK: case CheckpointId.LEAF_EAT: case CheckpointId.LEAF_STEW: case CheckpointId.LEAF_CONTRACT_TURN:
			case CheckpointId.LEAF_GROW: case CheckpointId.LEAF_COOK: case CheckpointId.LEAF_FILL: case CheckpointId.LEAF_JANE: case CheckpointId.LEAF_SERGEANT:
			case CheckpointId.LEAF_MARY: case CheckpointId.LEAF_KONAR: case CheckpointId.LEAF_CABBAGE: case CheckpointId.LEAF_BOOK: case CheckpointId.LEAF_WATER:
			case CheckpointId.LEAF_BLESS: case CheckpointId.LEAF_MIX: case CheckpointId.LEAF_POTION: case CheckpointId.LEAF_SPIES: case CheckpointId.LEAF_FALADOR:
			case CheckpointId.LEAF_HOSIDIUS: case CheckpointId.LEAF_GNOME: case CheckpointId.LEAF_PHASMATYS: case CheckpointId.LEAF_AL_KHARID:
			case CheckpointId.LEAF_ENTER: case CheckpointId.LEAF_FINISH:
				reserve = newLeafPack(packing, route, stop, instructions);
				break;
			case CheckpointId.ANTI_SAIL: case CheckpointId.ANTI_REPAIR: case CheckpointId.ANTI_BETTY: case CheckpointId.ANTI_NOTES: case CheckpointId.ANTI_KEY: case CheckpointId.ANTI_CRATE:
				reserve = antiquitiesPack(packing, stop);
				break;
			case CheckpointId.MILK_BOOK: case CheckpointId.MILK_CASSIUS_BOOK: case CheckpointId.MILK_SAMPLE_ONE: case CheckpointId.MILK_SAMPLE_REPORT:
			case CheckpointId.MILK_REPLACE: case CheckpointId.MILK_DUKE: case CheckpointId.MILK_SAMPLE_TWO: case CheckpointId.MILK_ENTER: case CheckpointId.MILK_CLAIM:
				reserve = idesOfMilkPack(packing, route, stop, instructions);
				break;
			case CheckpointId.OBS_START: case CheckpointId.OBS_PLANKS: case CheckpointId.OBS_BRONZE: case CheckpointId.OBS_GLASS: case CheckpointId.OBS_DESCEND: case CheckpointId.OBS_KEY:
			case CheckpointId.OBS_GATE: case CheckpointId.OBS_GUARD: case CheckpointId.OBS_MOULD: case CheckpointId.OBS_MOULD_REPORT: case CheckpointId.OBS_MAKE_LENS:
			case CheckpointId.OBS_LENS_REPORT: case CheckpointId.OBS_FINISH:
				reserve = observatoryPack(packing, route.observatory, stop, instructions);
				break;
			case CheckpointId.SCR_START: case CheckpointId.SCR_CAGE: case CheckpointId.SCR_KEY_SHOP: case CheckpointId.SCR_DUNGEON: case CheckpointId.SCR_JAILER: case CheckpointId.SCR_VELRAK:
			case CheckpointId.SCR_DUSTY_GATE: case CheckpointId.SCR_PIPE: case CheckpointId.SCR_SPIKES: case CheckpointId.SCR_WALL: case CheckpointId.SCR_TAVERLEY:
			case CheckpointId.SCR_MONASTERY: case CheckpointId.SCR_OUTPOST: case CheckpointId.SCR_FINISH:
				reserve = scorpionPack(packing, route.scorpions, stop, instructions);
				break;
			case CheckpointId.RAT_CAT: case CheckpointId.RAT_AMULET: case CheckpointId.RAT_START: case CheckpointId.RAT_SEWER: case CheckpointId.RAT_PHING: case CheckpointId.RAT_SEWER_CATCH:
			case CheckpointId.RAT_JIMMY: case CheckpointId.RAT_DIRECTIONS: case CheckpointId.RAT_TRELLIS: case CheckpointId.RAT_UPSTAIRS: case CheckpointId.RAT_DOWNSTAIRS:
			case CheckpointId.RAT_POISON_CELLAR: case CheckpointId.RAT_JACK: case CheckpointId.RAT_MIX_CHEESE: case CheckpointId.RAT_BAIT: case CheckpointId.RAT_APOTHECARY:
			case CheckpointId.RAT_CURE: case CheckpointId.RAT_KING: case CheckpointId.RAT_JOE: case CheckpointId.RAT_WEEDS: case CheckpointId.RAT_LIGHT: case CheckpointId.RAT_SMOKE:
			case CheckpointId.RAT_CHARMER: case CheckpointId.RAT_PLAY:
				reserve = ratcatchersPack(packing, route.ratcatchers, stop, instructions);
				break;
			case CheckpointId.MYS_BUCKET: case CheckpointId.MYS_BARREL_SCENE: case CheckpointId.MYS_DRAIN: case CheckpointId.MYS_MANOR_KEY: case CheckpointId.MYS_ENTRY:
			case CheckpointId.MYS_KNIFE: case CheckpointId.MYS_NOTE_LIBRARY: case CheckpointId.MYS_READ_LIBRARY: case CheckpointId.MYS_PAINTING: case CheckpointId.MYS_RUBY_KEY:
			case CheckpointId.MYS_RUBY_DOOR: case CheckpointId.MYS_TINDERBOX: case CheckpointId.MYS_CANDLES: case CheckpointId.MYS_FUSE: case CheckpointId.MYS_NOTE_GARDEN:
			case CheckpointId.MYS_READ_GARDEN: case CheckpointId.MYS_EMERALD_KEY: case CheckpointId.MYS_EMERALD_DOOR: case CheckpointId.MYS_NOTE_KITCHEN:
			case CheckpointId.MYS_READ_KITCHEN: case CheckpointId.MYS_FIREPLACE: case CheckpointId.MYS_SAPPHIRE_KEY: case CheckpointId.MYS_SAPPHIRE_DOOR:
			case CheckpointId.MYS_KILLER_KNIFE: case CheckpointId.MYS_ABIGALE: case CheckpointId.MYS_FINISH:
				reserve = mysteryPack(packing, stop, instructions);
				break;
			case CheckpointId.CORS_SAIL: case CheckpointId.CORS_RELIC: case CheckpointId.CORS_TESS: case CheckpointId.CORS_SPADE: case CheckpointId.CORS_DOLL:
			case CheckpointId.CORS_TINDERBOX: case CheckpointId.CORS_FIRE: case CheckpointId.CORS_FIGHT:
				reserve = corsairPack(packing, route, stop, instructions);
				break;
			case CheckpointId.FDR_START: case CheckpointId.FDR_HAMMER_PICKUP: case CheckpointId.FDR_ENTER: case CheckpointId.FDR_REPAIR_WHEEL: case CheckpointId.FDR_REPAIR_GRIND:
			case CheckpointId.FDR_REPAIR_HAMMER: case CheckpointId.FDR_CRATE: case CheckpointId.FDR_FILL: case CheckpointId.FDR_WATER: case CheckpointId.FDR_TAKE: case CheckpointId.FDR_STORAGE:
				reserve = foundryPack(packing, route.foundry, stop, instructions);
				break;
			case CheckpointId.DAD_CRATE:
				packing.take(ItemID.DADDYSHOME_REWARD, 1, "Marlo’s crate");
				reserve = 7;
				break;
			case CheckpointId.DAD_LOGS: case CheckpointId.DAD_MILL: case CheckpointId.DAD_CARPET: case CheckpointId.DAD_WEST_STOOL: case CheckpointId.DAD_WEST_TABLE:
			case CheckpointId.DAD_CHAIR: case CheckpointId.DAD_EAST_STOOL: case CheckpointId.DAD_EAST_TABLE: case CheckpointId.DAD_BED: case CheckpointId.DAD_FINISH:
				reserve = yarloPack(packing, route.yarlo, stop, instructions);
				break;
			case CheckpointId.RUFF_SEW: case CheckpointId.RUFF_TRADE: case CheckpointId.RUFF_PUG: case CheckpointId.RUFF_CHALLENGE: case CheckpointId.RUFF_OUTLAWS:
			case CheckpointId.RUFF_PUPPIES: case CheckpointId.RUFF_DEN_GOODBYE: case CheckpointId.RUFF_FINISH:
				reserve = ruffPack(packing, route, stop, instructions);
				break;
			case CheckpointId.BAW_DEALER: case CheckpointId.BAW_RETURN_BEES: case CheckpointId.BAW_EQUIPMENT: case CheckpointId.BAW_EQUIP: case CheckpointId.BAW_CATCH_WASPS:
			case CheckpointId.BAW_WASP_REPORT: case CheckpointId.BAW_SNARES: case CheckpointId.BAW_CATCH_BIRDS: case CheckpointId.BAW_BIRD_REPORT: case CheckpointId.BAW_DARTS: case CheckpointId.BAW_FINISH:
				reserve = beeFarmPack(packing, route.beeFarm, stop, instructions);
				break;
			case CheckpointId.HMI_ZEALOT: case CheckpointId.HMI_LIFT_KEY: case CheckpointId.HMI_SOUTH: case CheckpointId.HMI_FUNGUS: case CheckpointId.HMI_CART_LOAD: case CheckpointId.HMI_CART_SEND:
			case CheckpointId.HMI_NORTH: case CheckpointId.HMI_COLLECT: case CheckpointId.HMI_CHISEL: case CheckpointId.HMI_VALVE: case CheckpointId.HMI_LIFT: case CheckpointId.HMI_DAYTH_STAIRS:
			case CheckpointId.HMI_DAYTH: case CheckpointId.HMI_CRYSTAL_KEY: case CheckpointId.HMI_CRYSTAL_STAIRS: case CheckpointId.HMI_FINISH:
				reserve = hauntedMinePack(packing, route.hauntedMine, stop, instructions);
				break;
			case CheckpointId.MOR_DIARY: case CheckpointId.MOR_READ: case CheckpointId.MOR_BREW: case CheckpointId.MOR_RAZ_CURE: case CheckpointId.MOR_RAZ_START: case CheckpointId.MOR_SHADES:
			case CheckpointId.MOR_RAZ_RECURE: case CheckpointId.MOR_RAZ_REPORT: case CheckpointId.MOR_ULS_CURE: case CheckpointId.MOR_ULS_REMAINS: case CheckpointId.MOR_ULS_TEMPLE:
			case CheckpointId.MOR_OIL_SUPPLY: case CheckpointId.MOR_REPAIR: case CheckpointId.MOR_LIGHT: case CheckpointId.MOR_SANCTITY: case CheckpointId.MOR_SACRED:
			case CheckpointId.MOR_PYRE_LOG: case CheckpointId.MOR_BURN: case CheckpointId.MOR_FINISH_CURE: case CheckpointId.MOR_FINISH:
				reserve = morttonPack(packing, route.mortton, stop, instructions);
				break;
			case CheckpointId.SHF_CROSS: case CheckpointId.SHF_START: case CheckpointId.SHF_LEAVES: case CheckpointId.SHF_LEECH: case CheckpointId.SHF_FEED: case CheckpointId.SHF_BRANCHES:
			case CheckpointId.SHF_STRIP: case CheckpointId.SHF_HEAL: case CheckpointId.SHF_NAME: case CheckpointId.SHF_AXE: case CheckpointId.SHF_STICKS: case CheckpointId.SHF_SHELTER:
			case CheckpointId.SHF_SHELTER_TALK: case CheckpointId.SHF_SECOND_LEAVES: case CheckpointId.SHF_RETURN_FOOD: case CheckpointId.SHF_FINISH:
				reserve = snailPack(packing, route.snail, stop, instructions);
				break;
			case CheckpointId.PT_START_PASSAGE: case CheckpointId.PT_KEY_PASSAGE: case CheckpointId.PT_RETURN:
			case CheckpointId.PT_START: case CheckpointId.PT_TASK: case CheckpointId.PT_COLLECT: case CheckpointId.PT_LOAD: case CheckpointId.PT_UNLOAD: case CheckpointId.PT_DELIVER: case CheckpointId.PT_TO_THURGO: case CheckpointId.PT_THURGO:
			case CheckpointId.PT_KEY: case CheckpointId.PT_TEST: case CheckpointId.PT_TEST_SAIL: case CheckpointId.PT_STOUT: case CheckpointId.PT_TEST_REPORT: case CheckpointId.PT_FINISH:
			case CheckpointId.CA_CATHERBY: case CheckpointId.CA_START: case CheckpointId.CA_COUNCIL: case CheckpointId.CA_CHARCOAL:
			case CheckpointId.CA_FILL: case CheckpointId.CA_FORM: case CheckpointId.CA_KIT: case CheckpointId.CA_CATCH: case CheckpointId.CA_MAYOR_SHOW: case CheckpointId.CA_MAYOR_RECOVER:
			case CheckpointId.CA_BYLAW: case CheckpointId.CA_SECOND_FORM: case CheckpointId.CA_SIGN: case CheckpointId.CA_RETURN_FORM: case CheckpointId.CA_DUCK: case CheckpointId.CA_BOARD: case CheckpointId.CA_DUCK_SAIL:
			case CheckpointId.CA_RELEASE: case CheckpointId.CA_DUCK_COLLECT: case CheckpointId.CA_FINISH:
			case CheckpointId.CQ_SAIL: case CheckpointId.CQ_BOTTLE: case CheckpointId.CQ_NET: case CheckpointId.CQ_BOWSTRING: case CheckpointId.CQ_BARREL: case CheckpointId.CQ_PLANK:
			case CheckpointId.CQ_INSTRUMENT: case CheckpointId.CQ_SHOW: case CheckpointId.CQ_SHELL_ONE: case CheckpointId.CQ_SHELL_TWO: case CheckpointId.CQ_SHELL_THREE: case CheckpointId.CQ_SHELL_FOUR:
			case CheckpointId.CQ_SHELL_FIVE: case CheckpointId.CQ_SHELL_SIX: case CheckpointId.CQ_SHELL_SEVEN: case CheckpointId.CQ_FINISH:
				reserve = earlySailingPack(packing, route.earlySailing, stop, instructions);
				break;
			case CheckpointId.TT_REMOTE: case CheckpointId.TT_PALM: case CheckpointId.TT_SEAWEED: case CheckpointId.TT_BANDAGE: case CheckpointId.TT_HEAL:
			case CheckpointId.TT_CONCH_SAIL: case CheckpointId.TT_RALEY:
			case CheckpointId.TT_SHELLS: case CheckpointId.TT_SCUTES: case CheckpointId.TT_LOGS: case CheckpointId.TT_KRILL_STALL: case CheckpointId.TT_KRILL_WALL: case CheckpointId.TT_STROM_WALL:
			case CheckpointId.TT_STROM_CRATES: case CheckpointId.TT_COCO_STALL: case CheckpointId.TT_COCO_CRATES: case CheckpointId.TT_CLEAR: case CheckpointId.TT_LAIR:
			case CheckpointId.TT_GRYPHON: case CheckpointId.TT_SHIELD: case CheckpointId.TT_PEARL_SAIL: case CheckpointId.TT_SHELLBANE: case CheckpointId.RR_SHIPS: case CheckpointId.RR_PIRATES: case CheckpointId.RR_BETHEL:
			case CheckpointId.RR_ZENITH: case CheckpointId.RR_GEAR: case CheckpointId.RR_DIVE: case CheckpointId.RR_SPENCER: case CheckpointId.RR_FIRST_DREDGER: case CheckpointId.RR_LOBSTER:
			case CheckpointId.RR_FINISH:
				reserve = conchPack(packing, route.conch, stop, instructions);
				break;
			case CheckpointId.SEA_START: case CheckpointId.SEA_PASTE: case CheckpointId.SEA_BAILEY: case CheckpointId.SEA_GLASS: case CheckpointId.SEA_STICKS:
			case CheckpointId.SEA_DRY: case CheckpointId.SEA_LIGHT: case CheckpointId.SEA_RESCUE: case CheckpointId.SEA_RESCUE_LADDER:
			case CheckpointId.SM_START: case CheckpointId.SM_SCAN: case CheckpointId.SM_SLUG: case CheckpointId.SM_JORRAL: case CheckpointId.SM_TRANSLATION:
			case CheckpointId.SM_PAGE_ONE: case CheckpointId.SM_PAGE_TWO: case CheckpointId.SM_FRAGMENTS: case CheckpointId.SM_PASTE: case CheckpointId.SM_SAIL: case CheckpointId.SM_GLUE:
			case CheckpointId.SM_REPAIR: case CheckpointId.SM_SHAPE: case CheckpointId.SM_AIR: case CheckpointId.SM_MIND: case CheckpointId.SM_WATER: case CheckpointId.SM_FIRE: case CheckpointId.SM_EARTH:
			case CheckpointId.SM_SEAL: case CheckpointId.SM_BOSS:
				reserve = witchavenPack(packing, route.witchaven, stop, instructions);
				break;
			case CheckpointId.SEA_FINISH:
				reserve = 1; // The oyster pearls occupy an unstackable reward slot.
				break;
			case CheckpointId.CW_WATER: case CheckpointId.CW_RED: case CheckpointId.CW_RED_FIT: case CheckpointId.CW_BLACK: case CheckpointId.CW_BLACK_FIT:
			case CheckpointId.CW_WHITE: case CheckpointId.CW_WHITE_FIT: case CheckpointId.CW_BLUE_LADDER: case CheckpointId.CW_BLUE: case CheckpointId.CW_BLUE_FIT:
			case CheckpointId.MONK_START: case CheckpointId.MONK_BLANKET_HAND: case CheckpointId.MONK_CEDRIC: case CheckpointId.MONK_WATER: case CheckpointId.MONK_WOOD:
			case CheckpointId.TOT_CRATE: case CheckpointId.TOT_FINISH:
				reserve = ardougnePack(packing, route.ardougneQuests, stop, instructions);
				break;
			case CheckpointId.BRA_PASSAGE: case CheckpointId.BRA_START: case CheckpointId.BRA_TUNNEL: case CheckpointId.BRA_STAIRS:
			case CheckpointId.BRA_READ: case CheckpointId.BRA_BOOK_RETURN: case CheckpointId.BRA_PRAY: case CheckpointId.BRA_RUFUS:
			case CheckpointId.BRA_CATS: case CheckpointId.BRA_WALLS: case CheckpointId.BRA_BOTTOM: case CheckpointId.BRA_FILL: case CheckpointId.BRA_WHISTLE: case CheckpointId.BRA_SHIP:
			case CheckpointId.BRA_DOCTOR_RETURN: case CheckpointId.BRA_SHIP_SUPPLIES: case CheckpointId.BRA_PLACE_KEG:
			case CheckpointId.BRA_PLACE_FUSE: case CheckpointId.BRA_OPEN_DOOR: case CheckpointId.BRA_SOREBONES:
			case CheckpointId.BRA_TOOLS_HAND_IN: case CheckpointId.BRA_BOSS: case CheckpointId.BRA_LAMP:
				reserve = brainRobberyPack(packing, route.brainRobbery, stop, instructions);
				break;
			case CheckpointId.CFV_START:
				reserve = combatFood(packing, route, instructions, 6);
				break;
			case CheckpointId.CFV_SAIL: case CheckpointId.CFV_SABOTAGE_KIT: case CheckpointId.CFV_SWING_OUT: case CheckpointId.CFV_SWING_BACK:
			case CheckpointId.CFV_ATTACH: case CheckpointId.CFV_LIGHT: case CheckpointId.CFV_REPAIR_KIT: case CheckpointId.CFV_PLANK_ONE: case CheckpointId.CFV_PLANK_TWO: case CheckpointId.CFV_PLANK_THREE:
			case CheckpointId.CFV_SEAL_ONE: case CheckpointId.CFV_SEAL_TWO: case CheckpointId.CFV_SEAL_THREE: case CheckpointId.CFV_LOOT_CROSS: case CheckpointId.CFV_LOOT:
			case CheckpointId.CFV_LOOT_RETURN: case CheckpointId.CFV_DEPOSIT: case CheckpointId.CFV_BARREL: case CheckpointId.CFV_RESTORE: case CheckpointId.CFV_CANISTER_KIT:
			case CheckpointId.CFV_CLEAN: case CheckpointId.CFV_CANISTER: case CheckpointId.CFV_BALL_KIT: case CheckpointId.CFV_FINISH:
				reserve = cabinPack(packing, route.cabinFever, stop, instructions);
				break;
			case CheckpointId.SOUL_ROPE:
				reserve = questItemQuantity(packing, ItemID.ROPE, 1, "rope", "Buy a rope from a general store");
				break;
			case CheckpointId.SOUL_ENTER: case CheckpointId.SOUL_FEAR: case CheckpointId.SOUL_CONFUSION: case CheckpointId.SOUL_HOPELESS: case CheckpointId.SOUL_TOLNA:
				instructions.add("Bring food and combat equipment suitable for Tolna’s rift.");
				break;
			case CheckpointId.TOL_SHIRT:
				reserve = remainingSupply(packing, ItemID.BEER, 1, "beer", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.TOL_DISGUISE: case CheckpointId.TOL_ENTER:
				reserve = towerOutfit(packing);
				break;
			case CheckpointId.TOL_PRESSURE_PARTS: case CheckpointId.TOL_PRESSURE_BUILD:
				reserve = towerMachinePack(packing, TowerOfLifeProgress.PRESSURE);
				break;
			case CheckpointId.TOL_PIPE_PARTS: case CheckpointId.TOL_PIPE_BUILD:
				reserve = towerMachinePack(packing, TowerOfLifeProgress.PIPES);
				break;
			case CheckpointId.TOL_CAGE_PARTS: case CheckpointId.TOL_CAGE_BUILD:
				reserve = towerMachinePack(packing, TowerOfLifeProgress.CAGE);
				break;
			case CheckpointId.RAG1_VINEGAR: case CheckpointId.RAG1_MIX: case CheckpointId.RAG1_BOIL: case CheckpointId.RAG1_HAND:
				reserve = ragBonePack(packing, route.ragFirst, stop, instructions);
				break;
			case CheckpointId.RAG2_VINEGAR: case CheckpointId.RAG2_MIX: case CheckpointId.RAG2_BOIL: case CheckpointId.RAG2_HAND:
			case CheckpointId.RAG2_GOBLIN: case CheckpointId.RAG2_MOGRE: case CheckpointId.RAG2_LIZARD: case CheckpointId.RAG2_VULTURE:
			case CheckpointId.RAG2_BASILISK: case CheckpointId.RAG2_MOSS: case CheckpointId.RAG2_FIRE: case CheckpointId.RAG2_ZOGRE:
				reserve = ragBonePack(packing, route.ragSecond, stop, instructions);
				break;
			case CheckpointId.RAG2_DAGANNOTH:
				if (!route.finished(QuestHelperQuest.THE_FREMENNIK_TRIALS))
					reserve = remainingStackSupply(packing, ItemID.COINS, 1000, "Waterbirth fare", Action.OBTAIN,
						"Bring coins to Jarvald at the Rellekka docks");
				break;
			case CheckpointId.RAG2_DRAGON:
				instructions.add("Use the Taverley pipe at 70 Agility or take the dusty-key route. Bring protection for the blue dragons.");
				break;
			case CheckpointId.RAG3_RETURN: case CheckpointId.RAG3_REENTER: case CheckpointId.RAG3_DESCEND: case CheckpointId.RAG3_BOSS:
				instructions.add("Bring food and a combat setup for the asylum. Consider a way to restore Prayer for the Skeletal Horror.");
				break;
			case CheckpointId.RAG3_BANSHEE:
				reserve = questItem(packing, ItemID.RAG3_KEY, "asylum key", "Search the desk in the asylum")
					+ takeOneOf(packing, ItemCollections.EAR_PROTECTION.getItems(), ItemID.SLAYER_EARMUFFS, "ear protection",
						"Search the asylum desk for earmuffs", true);
				break;
			case CheckpointId.RAG3_FINISH:
				reserve = 2;
				instructions.add("Leave two inventory slots for the Prayer and Slayer lamps.");
				break;
			case CheckpointId.RAG3_PRAYER: case CheckpointId.RAG3_SLAYER:
				reserve = questItem(packing, RagThirdProgress.LAMPS.get(stop),
					stop == LumbridgeTrip.Stop.RAG3_PRAYER ? "Prayer reward lamp" : "Slayer reward lamp",
					"Receive the reward from the Odd Old Man");
				break;
			case CheckpointId.THR_FLOWERS: case CheckpointId.THR_COURT: case CheckpointId.THR_CAKE: case CheckpointId.THR_BOW: case CheckpointId.THR_RING:
			case CheckpointId.THR_TRANSLATE: case CheckpointId.THR_TREATY: case CheckpointId.THR_REPORT: case CheckpointId.THR_NIB: case CheckpointId.THR_PEN: case CheckpointId.THR_PEN_REPORT:
			case CheckpointId.THR_MINE: case CheckpointId.THR_CHOP: case CheckpointId.THR_APPROVAL:
			case CheckpointId.ROY_SCROLL: case CheckpointId.ROY_ENTER: case CheckpointId.ROY_CREVICE: case CheckpointId.ROY_SCAFFOLD: case CheckpointId.ROY_FUEL:
			case CheckpointId.ROY_LIFT: case CheckpointId.ROY_TUNNEL: case CheckpointId.ROY_SWING: case CheckpointId.ROY_FIRE2: case CheckpointId.ROY_DIARY: case CheckpointId.ROY_BOSS:
			case CheckpointId.ROY_ESCAPE: case CheckpointId.ROY_RECOVER_BOX: case CheckpointId.ROY_BOX: case CheckpointId.ROY_FINISH:
				reserve = miscPack(packing, route.miscellania, stop, route.progress(stop), instructions);
				break;
			case CheckpointId.MD_ENTER: case CheckpointId.MD_MUD: case CheckpointId.MD_POLE: case CheckpointId.MD_TREE: case CheckpointId.MD_VAULT: case CheckpointId.MD_BRIDGE:
			case CheckpointId.MD_LEAVE: case CheckpointId.MD_ROCK: case CheckpointId.MD_GUARANTEE: case CheckpointId.MD_DELIVER: case CheckpointId.MD_FRUIT: case CheckpointId.MD_PEEL:
			case CheckpointId.MD_SEED: case CheckpointId.MD_POOL_BACK: case CheckpointId.MD_CAVE: case CheckpointId.MD_FIGHT: case CheckpointId.MD_CORPSE: case CheckpointId.MD_BODY_REPORT:
			case CheckpointId.MD_STONES: case CheckpointId.MD_NECKLACE: case CheckpointId.MD_BURY: case CheckpointId.MD_FINISH:
				reserve = mountainPack(packing, route.mountainDaughter, stop, instructions);
				break;
			case CheckpointId.FI_TUNA: case CheckpointId.FI_ORE: case CheckpointId.FI_OUTFIT: case CheckpointId.FI_SLUG_ONE: case CheckpointId.FI_SPY_ONE: case CheckpointId.FI_SLUG_TWO: case CheckpointId.FI_SPY_TWO:
			case CheckpointId.FI_ROPES: case CheckpointId.FI_SPLIT: case CheckpointId.FI_LOGS: case CheckpointId.FI_BRIDGE_W: case CheckpointId.FI_BRIDGE_E:
			case CheckpointId.FI_TAX_START: case CheckpointId.FI_TAX_HRING: case CheckpointId.FI_TAX_SKULI: case CheckpointId.FI_TAX_KEEPA: case CheckpointId.FI_TAX_VANLIGGA: case CheckpointId.FI_TAX_REPORT:
			case CheckpointId.FI_BEARD_RAUM: case CheckpointId.FI_BEARD_HRING: case CheckpointId.FI_BEARD_SKULI: case CheckpointId.FI_BEARD_KEEPA: case CheckpointId.FI_BEARD_FLOSI: case CheckpointId.FI_BEARD_REPORT:
			case CheckpointId.FI_DECREE: case CheckpointId.FI_DELIVER_DECREE: case CheckpointId.FI_HIDES: case CheckpointId.FI_ARMOUR: case CheckpointId.FI_MAKE_SHIELD: case CheckpointId.FI_SHIELD:
			case CheckpointId.FI_CAVE: case CheckpointId.FI_TROLLS: case CheckpointId.FI_KING: case CheckpointId.FI_HEAD: case CheckpointId.FI_HEAD_REPORT: case CheckpointId.FI_FINISH:
				reserve = islesPack(packing, route.fremennikIsles, stop, route.progress(stop), instructions);
				break;
			case CheckpointId.FX_KEGS: case CheckpointId.FX_RASOLO: case CheckpointId.FX_YOUNG: case CheckpointId.FX_LETTER: case CheckpointId.FX_FANG: case CheckpointId.FX_GLAND:
			case CheckpointId.FX_EVIDENCE: case CheckpointId.FX_SHIELD: case CheckpointId.FX_BARDUR: case CheckpointId.FX_SEAL: case CheckpointId.FX_GLASS: case CheckpointId.FX_ALTAR: case CheckpointId.FX_ORE:
			case CheckpointId.FX_BAR: case CheckpointId.FX_SIGIL: case CheckpointId.FX_BLESS: case CheckpointId.FX_GEYSER: case CheckpointId.FX_SOAK: case CheckpointId.FX_FISH: case CheckpointId.FX_COMBINE:
			case CheckpointId.FX_REPORT: case CheckpointId.FX_TOAST: case CheckpointId.FX_LONGHALL: case CheckpointId.FX_DEFEND: case CheckpointId.FX_SAIL: case CheckpointId.FX_ENTER: case CheckpointId.FX_TYPHOR: case CheckpointId.FX_JORM:
				reserve = exilesPack(packing, route.fremennikExiles, stop, instructions);
				break;
			case CheckpointId.OL_LOG: case CheckpointId.OL_CARVE: case CheckpointId.OL_REPLACE: case CheckpointId.OL_INGRID: case CheckpointId.OL_VOLF: case CheckpointId.OL_REPORT: case CheckpointId.OL_FIRE:
			case CheckpointId.OL_MAP: case CheckpointId.OL_ENTER: case CheckpointId.OL_KEY: case CheckpointId.OL_COAST_KEY: case CheckpointId.OL_WALL: case CheckpointId.OL_SUPPLIES: case CheckpointId.OL_REPAIR_W:
			case CheckpointId.OL_REPAIR_E: case CheckpointId.OL_GATE: case CheckpointId.OL_BOSS: case CheckpointId.OL_FINISH:
				reserve = olafPack(packing, route.olaf, stop, instructions);
				break;
			case CheckpointId.EW1_BOOK: case CheckpointId.EW1_READ: case CheckpointId.EW1_SLASH: case CheckpointId.EW1_KEY: case CheckpointId.EW1_SLASHED_BOOK:
			case CheckpointId.EW1_ENTER: case CheckpointId.EW1_WATER_RESET: case CheckpointId.EW1_WATER_EAST: case CheckpointId.EW1_WATER_WEST: case CheckpointId.EW1_WHEEL:
			case CheckpointId.EW1_NEEDLE: case CheckpointId.EW1_LEATHER: case CheckpointId.EW1_BELLOWS: case CheckpointId.EW1_AIR: case CheckpointId.EW1_BOWL:
			case CheckpointId.EW1_LAVA: case CheckpointId.EW1_FIRE: case CheckpointId.EW1_ORE: case CheckpointId.EW1_SMELT: case CheckpointId.EW1_FINISH:
			case CheckpointId.EW2_BOOK: case CheckpointId.EW2_READ: case CheckpointId.EW2_SCROLL: case CheckpointId.EW2_KEY: case CheckpointId.EW2_ENTER:
			case CheckpointId.EW2_HATCH_KEY: case CheckpointId.EW2_HATCH: case CheckpointId.EW2_SCHEMATICS: case CheckpointId.EW2_ORE: case CheckpointId.EW2_SMELT:
			case CheckpointId.EW2_CLAW: case CheckpointId.EW2_CRANE: case CheckpointId.EW2_PIPES: case CheckpointId.EW2_PARTS: case CheckpointId.EW2_TANK_PIPE:
			case CheckpointId.EW2_COGS: case CheckpointId.EW2_LOAD: case CheckpointId.EW2_HEAT: case CheckpointId.EW2_PRESS: case CheckpointId.EW2_QUENCH:
			case CheckpointId.EW2_DRY: case CheckpointId.EW2_PRIMED: case CheckpointId.EW2_EXTRACTOR: case CheckpointId.EW2_POWER: case CheckpointId.EW2_MIND_BAR:
			case CheckpointId.EW2_FINISH:
				reserve = elementalWorkshopPack(packing, route, stop, instructions);
				break;
			case CheckpointId.EP_START: case CheckpointId.EP_BOOK: case CheckpointId.EP_READ: case CheckpointId.EP_ENTER: case CheckpointId.EP_CALL:
			case CheckpointId.EP_FEATHERS: case CheckpointId.EP_TAILOR: case CheckpointId.EP_BRONZE_TRAP: case CheckpointId.EP_WINCHES: case CheckpointId.EP_BRONZE_TAKE:
			case CheckpointId.EP_TRACK: case CheckpointId.EP_ROCKS_WEST: case CheckpointId.EP_ROCKS_EAST: case CheckpointId.EP_OPENING: case CheckpointId.EP_KEBBIT:
			case CheckpointId.EP_SILVER_TAKE: case CheckpointId.EP_GOLD_PUZZLE: case CheckpointId.EP_GOLD_TAKE: case CheckpointId.EP_DOOR: case CheckpointId.EP_RESCUE:
			case CheckpointId.EP_TRAIN: case CheckpointId.EP_FERRET: case CheckpointId.EP_FINISH:
				reserve = eaglesPeakPack(packing, route.eaglesPeak, stop, instructions);
				break;
			case CheckpointId.AFL_START: case CheckpointId.AFL_VERITY: case CheckpointId.AFL_WOLF: case CheckpointId.AFL_MOUSE: case CheckpointId.AFL_DISTRACT:
			case CheckpointId.AFL_CHECK_BED: case CheckpointId.AFL_WOLF_REPORT: case CheckpointId.AFL_TRAP: case CheckpointId.AFL_FOX: case CheckpointId.AFL_SMOOTH:
			case CheckpointId.AFL_STICKY: case CheckpointId.AFL_TAILS: case CheckpointId.AFL_MIX: case CheckpointId.AFL_HEAL: case CheckpointId.AFL_SAMPLE:
			case CheckpointId.AFL_ATZA: case CheckpointId.AFL_HAMMER: case CheckpointId.AFL_REPAIR: case CheckpointId.AFL_TRIM: case CheckpointId.AFL_REPORT:
			case CheckpointId.AFL_NEEDLE: case CheckpointId.AFL_DELIVER: case CheckpointId.AFL_BED: case CheckpointId.AFL_FINISH:
				reserve = atFirstLightPack(packing, route.firstLight, stop);
				break;
			case CheckpointId.MM2_START: case CheckpointId.MM2_HANDKERCHIEF: case CheckpointId.MM2_ANITA: case CheckpointId.MM2_SEARCH: case CheckpointId.MM2_LEMON:
			case CheckpointId.MM2_HEAT: case CheckpointId.MM2_GRAPES: case CheckpointId.MM2_BOOK: case CheckpointId.MM2_TRANSLATE: case CheckpointId.MM2_KING_NOTE:
			case CheckpointId.MM2_ANITA_NOTE: case CheckpointId.MM2_RETURN_NOTE: case CheckpointId.MM2_LORI: case CheckpointId.MM2_AUGUSTE: case CheckpointId.MM2_ENTRANA_REPORT:
			case CheckpointId.MM2_GARKOR: case CheckpointId.MM2_AWOW: case CheckpointId.MM2_PLAN: case CheckpointId.MM2_ARCHER: case CheckpointId.MM2_TRACK:
			case CheckpointId.MM2_AGILITY: case CheckpointId.MM2_TANK: case CheckpointId.MM2_KRUK: case CheckpointId.MM2_PAW: case CheckpointId.MM2_GREEGREE:
			case CheckpointId.MM2_AWOW_KRUK: case CheckpointId.MM2_GARKOR_KRUK: case CheckpointId.MM2_KOB: case CheckpointId.MM2_KEEF: case CheckpointId.MM2_LEADERS:
			case CheckpointId.MM2_SMITH: case CheckpointId.MM2_FLEET: case CheckpointId.MM2_PLATFORM: case CheckpointId.MM2_CHARGES: case CheckpointId.MM2_GARKOR_LAB:
			case CheckpointId.MM2_BARS: case CheckpointId.MM2_LAB: case CheckpointId.MM2_ONYX: case CheckpointId.MM2_INCUBATOR: case CheckpointId.MM2_GARKOR_REPORT:
			case CheckpointId.MM2_AWOW_REPORT: case CheckpointId.MM2_GARKOR_LAST: case CheckpointId.MM2_NARNODE_SIEGE: case CheckpointId.MM2_NIEVE: case CheckpointId.MM2_BREACH:
			case CheckpointId.MM2_CAVERN: case CheckpointId.MM2_GLOUGH: case CheckpointId.MM2_EXIT: case CheckpointId.MM2_FINISH:
				reserve = monkeyTwoPack(packing, route, stop, instructions);
				break;
			case CheckpointId.WT_START: case CheckpointId.WT_NAILS: case CheckpointId.WT_CLUE: case CheckpointId.WT_OG: case CheckpointId.WT_GREW: case CheckpointId.WT_TOBAN_ENTER:
			case CheckpointId.WT_TOOTH: case CheckpointId.WT_BONES: case CheckpointId.WT_GOLD: case CheckpointId.WT_GREW_RETURN: case CheckpointId.WT_OG_RETURN: case CheckpointId.WT_RELIC:
			case CheckpointId.WT_GATE: case CheckpointId.WT_CAKE: case CheckpointId.WT_BRIDGE: case CheckpointId.WT_MAP: case CheckpointId.WT_CAVES: case CheckpointId.WT_MAD:
			case CheckpointId.WT_NIGHTSHADE: case CheckpointId.WT_SCOUT: case CheckpointId.WT_REPORT: case CheckpointId.WT_MIX: case CheckpointId.WT_ENCHANT: case CheckpointId.WT_REENTER:
			case CheckpointId.WT_SHAMANS: case CheckpointId.WT_MINE: case CheckpointId.WT_YELLOW: case CheckpointId.WT_MAGENTA: case CheckpointId.WT_CYAN: case CheckpointId.WT_CRYSTALS:
			case CheckpointId.WT_PILLARS: case CheckpointId.WT_FINISH: case CheckpointId.WT_SCROLL:
				reserve = watchtowerPack(packing, route, stop, instructions);
				break;
			case CheckpointId.EJ_START: case CheckpointId.EJ_STRUCTURE: case CheckpointId.EJ_CANDLE: case CheckpointId.EJ_PROTOTYPE: case CheckpointId.EJ_POTATO: case CheckpointId.EJ_AFTER:
			case CheckpointId.EJ_SAND: case CheckpointId.EJ_MATERIALS: case CheckpointId.EJ_BUY_BRANCHES: case CheckpointId.EJ_SAPLING: case CheckpointId.EJ_CHECK_TREE: case CheckpointId.EJ_CLEAR_TREE:
			case CheckpointId.EJ_PLANT: case CheckpointId.EJ_WAIT_TREE: case CheckpointId.EJ_CURE_TREE: case CheckpointId.EJ_CHECK_HEALTH: case CheckpointId.EJ_WAIT_BRANCHES: case CheckpointId.EJ_PRUNE:
			case CheckpointId.EJ_BASKET: case CheckpointId.EJ_LAUNCH: case CheckpointId.EJ_FINISH: case CheckpointId.EJ_GRAND_TREE:
				reserve = stop == LumbridgeTrip.Stop.EJ_GRAND_TREE && route.grandTreeFlightActive
					? 0 : journeyPack(packing, route.journey, stop, instructions);
				break;
			case CheckpointId.ELID_START: case CheckpointId.ELID_BALLAD: case CheckpointId.ELID_CUPBOARD: case CheckpointId.ELID_SEW_TOP: case CheckpointId.ELID_SEW_BOTTOM:
			case CheckpointId.ELID_KEY: case CheckpointId.ELID_ENTER: case CheckpointId.ELID_ROBE_DOOR: case CheckpointId.ELID_WHITE: case CheckpointId.ELID_GREY: case CheckpointId.ELID_BLACK:
			case CheckpointId.ELID_THIEVE: case CheckpointId.ELID_MINE: case CheckpointId.ELID_SHOOT: case CheckpointId.ELID_MAYOR: case CheckpointId.ELID_SHOES: case CheckpointId.ELID_SOLE:
			case CheckpointId.ELID_CREVICE: case CheckpointId.ELID_TRADE: case CheckpointId.ELID_FINISH:
				reserve = elidPack(packing, route, stop, instructions);
				break;
			case CheckpointId.BCS_START: case CheckpointId.BCS_MESSAGE: case CheckpointId.BCS_READ_MESSAGE: case CheckpointId.BCS_MAISA: case CheckpointId.BCS_COMMUNE: case CheckpointId.BCS_PYRAMID:
			case CheckpointId.BCS_GUARD_START: case CheckpointId.BCS_GUARD: case CheckpointId.BCS_AFTER_GUARD: case CheckpointId.BCS_CLIFFS:
			case CheckpointId.BCS_TINDERBOX: case CheckpointId.BCS_SPADE: case CheckpointId.BCS_RUINS_IN: case CheckpointId.BCS_FURNACE: case CheckpointId.BCS_COAL: case CheckpointId.BCS_FIRE:
			case CheckpointId.BCS_WELL: case CheckpointId.BCS_READ_TABLET: case CheckpointId.BCS_DIG: case CheckpointId.BCS_OPEN_CHEST: case CheckpointId.BCS_RUINS_BACK: case CheckpointId.BCS_CAST:
			case CheckpointId.BCS_PILLAR: case CheckpointId.BCS_ROTATE: case CheckpointId.BCS_ENTER: case CheckpointId.BCS_REENTER: case CheckpointId.BCS_MAGES:
			case CheckpointId.BCS_LEVER_S: case CheckpointId.BCS_LEVER_N: case CheckpointId.BCS_KEY: case CheckpointId.BCS_UNLOCK_BOSS: case CheckpointId.BCS_BOSS_DOOR:
			case CheckpointId.BCS_CHAMPION: case CheckpointId.BCS_NARDAH: case CheckpointId.BCS_BEEF: case CheckpointId.BCS_STONES: case CheckpointId.BCS_LILY: case CheckpointId.BCS_ZAHUR_LILY:
			case CheckpointId.BCS_GET_CURE: case CheckpointId.BCS_DELIVER_CURE: case CheckpointId.BCS_AKH_START: case CheckpointId.BCS_AKH: case CheckpointId.BCS_OSMAN: case CheckpointId.BCS_FINISH:
			case CheckpointId.BCS_PARTISAN: case CheckpointId.BCS_CIRCLET:
				reserve = cursedSandsPack(packing, route, stop, instructions);
				break;
			case CheckpointId.CT_START: case CheckpointId.CT_JEX: case CheckpointId.CT_ENTER: case CheckpointId.CT_LIGHT: case CheckpointId.CT_IGNITE: case CheckpointId.CT_MAZE: case CheckpointId.CT_LADDER:
			case CheckpointId.CT_PIT: case CheckpointId.CT_NOTES: case CheckpointId.CT_READ: case CheckpointId.CT_MAISA: case CheckpointId.CT_FIRST_CHASM_UP: case CheckpointId.CT_FIRST_MAZE_UP:
			case CheckpointId.CT_PLAN: case CheckpointId.CT_RETURN: case CheckpointId.CT_BOSS_MAZE: case CheckpointId.CT_BOSS_LADDER: case CheckpointId.CT_SCARAB:
			case CheckpointId.CT_KERIS: case CheckpointId.CT_CHASM_UP: case CheckpointId.CT_MAZE_UP: case CheckpointId.CT_REPLACE_LAMP: case CheckpointId.CT_FINISH: case CheckpointId.CT_LAMP:
				reserve = contactPack(packing, route, stop, instructions);
				break;
			case CheckpointId.ALI_WIG: case CheckpointId.ALI_YELLOW: case CheckpointId.ALI_DYE: case CheckpointId.ALI_PASTE: case CheckpointId.ALI_PRINT:
			case CheckpointId.ALI_KEY_LUM: case CheckpointId.ALI_KEY_EDGE: case CheckpointId.ALI_REPLACE:
			case CheckpointId.ALI_LEELA: case CheckpointId.ALI_JOE: case CheckpointId.ALI_TIE: case CheckpointId.ALI_DOOR: case CheckpointId.ALI_FREE:
				reserve = princeAliPack(packing, route.princeAli, stop, instructions);
				break;
			case CheckpointId.GY_START: case CheckpointId.GY_DIG: case CheckpointId.GY_KEY: case CheckpointId.GY_COAST_KEY: case CheckpointId.GY_GATE: case CheckpointId.GY_PARCHMENT:
			case CheckpointId.GY_OLAF: case CheckpointId.GY_VOLF: case CheckpointId.GY_BOARD: case CheckpointId.GY_AXE: case CheckpointId.GY_PROW: case CheckpointId.GY_CHEST: case CheckpointId.GY_SHOW:
			case CheckpointId.GY_SPY: case CheckpointId.GY_MAST: case CheckpointId.GY_MINIONS: case CheckpointId.GY_LOG_REPLACE: case CheckpointId.GY_READ: case CheckpointId.GY_REPORT_LOG:
			case CheckpointId.GY_FOSS: case CheckpointId.GY_ENCHANT_LOG: case CheckpointId.GY_CARVE: case CheckpointId.GY_ESSENCE: case CheckpointId.GY_FIRE: case CheckpointId.GY_ASTRAL:
			case CheckpointId.GY_ENCHANT: case CheckpointId.GY_SHOW_STAKES: case CheckpointId.GY_WARBAND: case CheckpointId.GY_STAKE_1: case CheckpointId.GY_STAKE_2:
			case CheckpointId.GY_STAKE_3: case CheckpointId.GY_SHORTCUT: case CheckpointId.GY_STAKE_4: case CheckpointId.GY_STAKE_5: case CheckpointId.GY_STAKE_6:
			case CheckpointId.GY_STAKE_7: case CheckpointId.GY_BOSS: case CheckpointId.GY_CLAIM: case CheckpointId.GY_LAMP:
				reserve = graveyardPack(packing, route.graveyard, stop, route.progress(stop), instructions);
				break;
			case CheckpointId.RUM_START: case CheckpointId.RUM_SEED: case CheckpointId.RUM_RAKE: case CheckpointId.RUM_PLANT: case CheckpointId.RUM_HARVEST:
			case CheckpointId.RUM_PLANT_REPORT: case CheckpointId.RUM_ADD_PLANT: case CheckpointId.RUM_WATER: case CheckpointId.RUM_ADD_WATER:
			case CheckpointId.RUM_FISH: case CheckpointId.RUM_SWABS: case CheckpointId.RUM_ADD_SLUGS: case CheckpointId.RUM_BLESS: case CheckpointId.RUM_CONTROL: case CheckpointId.RUM_SPIRIT:
			case CheckpointId.RUM_SPIDER: case CheckpointId.RUM_ADD_SPIDER: case CheckpointId.RUM_TAP: case CheckpointId.RUM_DONNIE:
				reserve = rumDealPack(packing, route.rumDeal, stop, instructions);
				if (stop == LumbridgeTrip.Stop.RUM_START) reserve += combatFood(packing, route, instructions, 7);
				break;
			case CheckpointId.PTR_SAIL: case CheckpointId.PTR_BUY: case CheckpointId.PTR_STASH: case CheckpointId.PTR_BANANAS: case CheckpointId.PTR_FILL: case CheckpointId.PTR_RETURN:
			case CheckpointId.PTR_APRON: case CheckpointId.PTR_SHOP: case CheckpointId.PTR_DELIVER: case CheckpointId.PTR_CHEST: case CheckpointId.PTR_READ: case CheckpointId.PTR_FINISH:
				reserve = pirateTreasurePack(packing, stop, instructions);
				break;
			case CheckpointId.ZOG_START: case CheckpointId.ZOG_ENTER: case CheckpointId.ZOG_SKELETON: case CheckpointId.ZOG_BACKPACK: case CheckpointId.ZOG_PRISM: case CheckpointId.ZOG_WIZARD: case CheckpointId.ZOG_DRAW:
			case CheckpointId.ZOG_MUG: case CheckpointId.ZOG_SIGN: case CheckpointId.ZOG_PROOF: case CheckpointId.ZOG_TEA: case CheckpointId.ZOG_GATE: case CheckpointId.ZOG_FIGHT: case CheckpointId.ZOG_RELIC: case CheckpointId.ZOG_FINISH:
				reserve = zogrePack(packing, route, stop, instructions);
				break;
			case CheckpointId.MIZGOG_BEADS: case CheckpointId.MIZGOG_FINISH: case CheckpointId.KNIGHT_PIE: case CheckpointId.KNIGHT_SHOW: case CheckpointId.KNIGHT_ORE: case CheckpointId.KNIGHT_FORGE: case CheckpointId.KNIGHT_FINISH:
			case CheckpointId.HETTY_HAND_IN:
				reserve = earlyQuestPack(packing, stop, instructions);
				break;
			case CheckpointId.BC_START: case CheckpointId.BC_REPLACE: case CheckpointId.BC_BLUE_MOON: case CheckpointId.BC_JOLLY_BOAR: case CheckpointId.BC_RISING_SUN:
			case CheckpointId.BC_RUSTY_ANCHOR: case CheckpointId.BC_KARAMJA: case CheckpointId.BC_DEAD_MANS_CHEST: case CheckpointId.BC_FLYING_HORSE:
			case CheckpointId.BC_FORESTERS: case CheckpointId.BC_BLURBERRY: case CheckpointId.BC_DRAGON_INN: case CheckpointId.BC_FINISH:
				reserve = barcrawlPack(packing, route, stop, instructions);
				break;
			case CheckpointId.HFD_START: case CheckpointId.HFD_BRIDGE_W: case CheckpointId.HFD_BRIDGE_E: case CheckpointId.HFD_KEY: case CheckpointId.HFD_ENTER:
			case CheckpointId.HFD_TAR: case CheckpointId.HFD_LIGHT: case CheckpointId.HFD_GLASS: case CheckpointId.HFD_AIR: case CheckpointId.HFD_WATER: case CheckpointId.HFD_EARTH:
			case CheckpointId.HFD_FIRE: case CheckpointId.HFD_ARROW: case CheckpointId.HFD_SWORD: case CheckpointId.HFD_JOSSIK: case CheckpointId.HFD_DAGANNOTH:
			case CheckpointId.HFD_MOTHER: case CheckpointId.HFD_BOOK:
				reserve = lighthousePack(packing, route.lighthouse, stop, instructions);
				break;
			case CheckpointId.RFO_NEWT: case CheckpointId.RFO_ALE: case CheckpointId.RFO_TOMATO: case CheckpointId.RFO_FRUIT: case CheckpointId.RFO_ASHES: case CheckpointId.RFO_DIRTY: case CheckpointId.RFO_HAND_IN:
				reserve = feastOpeningPack(packing, stop, instructions);
				break;
			case CheckpointId.SKIP_SOBER: case CheckpointId.SKIP_NETTLES: case CheckpointId.SKIP_WATER: case CheckpointId.SKIP_BREW:
			case CheckpointId.SKIP_TEA: case CheckpointId.SKIP_MILK: case CheckpointId.SKIP_CURE: case CheckpointId.SKIP_FINISH:
				reserve = skippyPack(packing, stop);
				break;
			case CheckpointId.RFD_D_RECIPE: case CheckpointId.RFD_D_ALES: case CheckpointId.RFD_D_ROHAK:
			case CheckpointId.RFD_D_ORDER: case CheckpointId.RFD_D_PAY: case CheckpointId.RFD_D_CAKE:
			case CheckpointId.RFD_D_ICE_GLOVES: case CheckpointId.RFD_D_ICEFIEND: case CheckpointId.RFD_D_FINISH:
			case CheckpointId.RFD_G_INSPECT: case CheckpointId.RFD_G_CHEF: case CheckpointId.RFD_G_CHARCOAL: case CheckpointId.RFD_G_REQUEST:
			case CheckpointId.RFD_G_BREAD: case CheckpointId.RFD_G_ORANGE: case CheckpointId.RFD_G_BAIT: case CheckpointId.RFD_G_SLOP: case CheckpointId.RFD_G_FINISH:
			case CheckpointId.RFD_P_GEAR: case CheckpointId.RFD_P_DIVE: case CheckpointId.RFD_P_ROCKS: case CheckpointId.RFD_P_CAVE: case CheckpointId.RFD_P_HIDES:
			case CheckpointId.RFD_P_REPORT: case CheckpointId.RFD_P_WIRE: case CheckpointId.RFD_P_CRAB: case CheckpointId.RFD_P_RECIPE:
			case CheckpointId.RFD_P_MIX: case CheckpointId.RFD_P_BAKE: case CheckpointId.RFD_P_FINISH:
			case CheckpointId.RFD_L_INSPECT: case CheckpointId.RFD_L_TRAILBORN:
			case CheckpointId.RFD_L_EGG: case CheckpointId.RFD_L_MILK: case CheckpointId.RFD_L_FLOUR:
			case CheckpointId.RFD_L_MIX: case CheckpointId.RFD_L_BAKE: case CheckpointId.RFD_L_FINISH:
			case CheckpointId.RFD_E_SPICES: case CheckpointId.RFD_E_TEST: case CheckpointId.RFD_E_APPROVE: case CheckpointId.RFD_E_FINISH:
			case CheckpointId.RFD_S_INSPECT: case CheckpointId.RFD_S_RANTZ: case CheckpointId.RFD_S_COAST:
			case CheckpointId.RFD_S_FELL: case CheckpointId.RFD_S_BOAT: case CheckpointId.RFD_S_CHOMPY: case CheckpointId.RFD_S_SWAMP: case CheckpointId.RFD_S_ROCK:
			case CheckpointId.RFD_S_BALLOON: case CheckpointId.RFD_S_JUBBLY: case CheckpointId.RFD_S_COOK: case CheckpointId.RFD_S_FINISH:
			case CheckpointId.RFD_A_VANILLA: case CheckpointId.RFD_A_BRANCH: case CheckpointId.RFD_A_SHRINE: case CheckpointId.RFD_A_EGG: case CheckpointId.RFD_A_DRAGON:
			case CheckpointId.RFD_A_MILK: case CheckpointId.RFD_A_CORN: case CheckpointId.RFD_A_POD: case CheckpointId.RFD_A_MIX_EGG: case CheckpointId.RFD_A_CINNAMON: case CheckpointId.RFD_A_FLAMBE: case CheckpointId.RFD_A_FINISH:
			case CheckpointId.RFD_M_ATOLL: case CheckpointId.RFD_M_KING: case CheckpointId.RFD_M_MONKEYS: case CheckpointId.RFD_M_BANANA_TIP: case CheckpointId.RFD_M_NUTS_TIP: case CheckpointId.RFD_M_DISGUISES:
			case CheckpointId.RFD_M_AMULET_PARTS: case CheckpointId.RFD_M_ENCHANT: case CheckpointId.RFD_M_FLAME:
			case CheckpointId.RFD_M_STRING: case CheckpointId.RFD_M_TALISMAN: case CheckpointId.RFD_M_FIRST_DISGUISE:
			case CheckpointId.RFD_M_SNAKE: case CheckpointId.RFD_M_BANANA: case CheckpointId.RFD_M_NUTS: case CheckpointId.RFD_M_PREP: case CheckpointId.RFD_M_COOK: case CheckpointId.RFD_M_FINISH:
			case CheckpointId.RFD_F_PORTAL: case CheckpointId.RFD_F_AGRITH: case CheckpointId.RFD_F_FLAMBEED: case CheckpointId.RFD_F_KARAMEL: case CheckpointId.RFD_F_DESSOURT:
			case CheckpointId.RFD_F_MOTHER: case CheckpointId.RFD_F_FINISH: case CheckpointId.RFD_F_LAMP:
				reserve = feastRescuePack(packing, route, stop, progress, instructions);
				break;
			case CheckpointId.GLM_START: case CheckpointId.GLM_REPAIR: case CheckpointId.GLM_LETTER: case CheckpointId.GLM_READ_LETTER:
			case CheckpointId.GLM_IMPLEMENT: case CheckpointId.GLM_NOTES: case CheckpointId.GLM_READ_NOTES: case CheckpointId.GLM_KEY:
			case CheckpointId.GLM_CABINET: case CheckpointId.GLM_INSTALL: case CheckpointId.GLM_MUSHROOM: case CheckpointId.GLM_INK:
			case CheckpointId.GLM_FEATHER: case CheckpointId.GLM_QUILL: case CheckpointId.GLM_PROGRAM: case CheckpointId.GLM_HEAD: case CheckpointId.GLM_FINISH:
			case CheckpointId.STORM_START: case CheckpointId.STORM_REPLACE: case CheckpointId.STORM_BADDEN: case CheckpointId.STORM_MUSHROOM: case CheckpointId.STORM_DYE:
			case CheckpointId.STORM_IMPLEMENT: case CheckpointId.STORM_DAVE: case CheckpointId.STORM_MOULD: case CheckpointId.STORM_SIGIL:
			case CheckpointId.STORM_BOOK: case CheckpointId.STORM_SHOW_BOOK: case CheckpointId.STORM_FIRST_RITUAL: case CheckpointId.STORM_GATHER_SIGILS:
			case CheckpointId.STORM_DAVE_BACK: case CheckpointId.STORM_BADDEN_BACK: case CheckpointId.STORM_REEN_BACK: case CheckpointId.STORM_REPROGRAM:
			case CheckpointId.STORM_READY: case CheckpointId.STORM_SUMMON: case CheckpointId.STORM_BOSS: case CheckpointId.STORM_FINISH:
				reserve = uzerPack(packing, route, stop, instructions);
				break;
			case CheckpointId.WH_START: case CheckpointId.WH_KEY: case CheckpointId.WH_ENTER: case CheckpointId.WH_MAGNET: case CheckpointId.WH_MOUSE:
			case CheckpointId.WH_DIARY: case CheckpointId.WH_FOUNTAIN: case CheckpointId.WH_SHED: case CheckpointId.WH_EXPERIMENT: case CheckpointId.WH_BALL: case CheckpointId.WH_FINISH:
				reserve = witchHousePack(packing, route.witchHouse, stop, instructions);
				break;
			case CheckpointId.DT2_START: case CheckpointId.DT2_BALANDO: case CheckpointId.DT2_WINCH: case CheckpointId.DT2_BANIKAN:
			case CheckpointId.DT2_PICKAXE: case CheckpointId.DT2_MINE: case CheckpointId.DT2_GUARDIAN: case CheckpointId.DT2_GOLEM:
			case CheckpointId.DT2_BLOOD: case CheckpointId.DT2_SHADOW: case CheckpointId.DT2_SMOKE: case CheckpointId.DT2_ICE:
			case CheckpointId.DT2_CELLS: case CheckpointId.DT2_IMBUE: case CheckpointId.DT2_CHARGE:
			case CheckpointId.DT2_V_NOTE: case CheckpointId.DT2_V_DRINK: case CheckpointId.DT2_V_BOAT: case CheckpointId.DT2_V_DEFEND: case CheckpointId.DT2_V_DEFEND_HERB:
			case CheckpointId.DT2_V_BOSS: case CheckpointId.DT2_V_KEY: case CheckpointId.DT2_V_FIGHT_K: case CheckpointId.DT2_V_MEDALLION:
			case CheckpointId.DT2_L_TEMPLE: case CheckpointId.DT2_L_DEMONS: case CheckpointId.DT2_L_PERSTEN: case CheckpointId.DT2_L_TABLET1:
			case CheckpointId.DT2_L_TETHER: case CheckpointId.DT2_L_CATALYST: case CheckpointId.DT2_L_GROWTH: case CheckpointId.DT2_L_BOAT1:
			case CheckpointId.DT2_L_TABLET2: case CheckpointId.DT2_L_AXON: case CheckpointId.DT2_L_NERVES: case CheckpointId.DT2_L_SUMMON: case CheckpointId.DT2_L_BOAT2:
			case CheckpointId.DT2_L_TABLET3: case CheckpointId.DT2_L_MEMORY: case CheckpointId.DT2_L_LEECH: case CheckpointId.DT2_L_TREE: case CheckpointId.DT2_L_BOAT3:
			case CheckpointId.DT2_L_READY: case CheckpointId.DT2_L_BOSS: case CheckpointId.DT2_L_MEDALLION:
			case CheckpointId.DT2_D_WEISS: case CheckpointId.DT2_D_PRISON: case CheckpointId.DT2_D_FIREWORK: case CheckpointId.DT2_D_JHALLAN:
			case CheckpointId.DT2_D_BOSS: case CheckpointId.DT2_D_MEDALLION:
			case CheckpointId.DT2_W_CAMDOZAAL: case CheckpointId.DT2_W_ROPE: case CheckpointId.DT2_W_KETLA: case CheckpointId.DT2_W_BLOCKER:
			case CheckpointId.DT2_W_TORCH: case CheckpointId.DT2_W_IDOL: case CheckpointId.DT2_W_SUPERIOR: case CheckpointId.DT2_W_ANIMA:
			case CheckpointId.DT2_W_PERFECT: case CheckpointId.DT2_W_VISION: case CheckpointId.DT2_W_BOSS: case CheckpointId.DT2_W_MEDALLION:
			case CheckpointId.DT2_V_RETURN: case CheckpointId.DT2_L_RETURN: case CheckpointId.DT2_D_RETURN: case CheckpointId.DT2_W_RETURN:
			case CheckpointId.DT2_AMBUSH: case CheckpointId.DT2_STRANGER: case CheckpointId.DT2_WIGHTS: case CheckpointId.DT2_FINISH: case CheckpointId.DT2_LAMPS:
				reserve = desertTwoPack(packing, route, stop, instructions);
				break;
			case CheckpointId.EL_START: case CheckpointId.EL_BASE_STONE: case CheckpointId.EL_BASE_CARVE: case CheckpointId.EL_BASE_PLACE:
			case CheckpointId.EL_BODY_STONE: case CheckpointId.EL_BODY_CARVE: case CheckpointId.EL_BODY_PLACE: case CheckpointId.EL_SHAPE:
			case CheckpointId.EL_CHOOSE: case CheckpointId.EL_GRANITE: case CheckpointId.EL_HEAD: case CheckpointId.EL_HANDOVER:
			case CheckpointId.EL_ENTER: case CheckpointId.EL_LAZIM: case CheckpointId.EL_LIMBS: case CheckpointId.EL_RECOVER_HEAD:
			case CheckpointId.EL_SIGIL_M: case CheckpointId.EL_DOOR_ARM_R: case CheckpointId.EL_SIGIL_Z: case CheckpointId.EL_DOOR_LEG_L:
			case CheckpointId.EL_SIGIL_K: case CheckpointId.EL_DOOR_ARM_L: case CheckpointId.EL_SIGIL_R: case CheckpointId.EL_DOOR_LEG_R:
			case CheckpointId.EL_CENTRE: case CheckpointId.EL_MOULD: case CheckpointId.EL_CAMEL: case CheckpointId.EL_FOOD:
			case CheckpointId.EL_FIRE: case CheckpointId.EL_AIR: case CheckpointId.EL_LOG: case CheckpointId.EL_OAK:
			case CheckpointId.EL_WILLOW: case CheckpointId.EL_MAPLE: case CheckpointId.EL_CANDLE: case CheckpointId.EL_COAL:
			case CheckpointId.EL_BARRIER: case CheckpointId.EL_BONEGUARD: case CheckpointId.EL_BONES: case CheckpointId.EL_PROTECT:
			case CheckpointId.EL_RUBBLE: case CheckpointId.EL_REPAIR: case CheckpointId.EL_TRIM: case CheckpointId.EL_FINISH:
				reserve = enakhraPack(packing, route, stop, instructions);
				break;
			case CheckpointId.GD_START: case CheckpointId.GD_JOURNAL: case CheckpointId.GD_SECATEURS: case CheckpointId.GD_FIRST_IN:
			case CheckpointId.GD_FIRST_TABLET: case CheckpointId.GD_FIRST_TRANSLATE: case CheckpointId.GD_MOLCH_BOAT: case CheckpointId.GD_MOLCH_IN:
			case CheckpointId.GD_VINES_SEARCH: case CheckpointId.GD_VINES_CUT: case CheckpointId.GD_MOLCH_TABLET: case CheckpointId.GD_MOLCH_TRANSLATE:
			case CheckpointId.GD_MOLCH_OUT: case CheckpointId.GD_SHRINE_IN: case CheckpointId.GD_SHRINE_TABLET: case CheckpointId.GD_SHRINE_TRANSLATE:
			case CheckpointId.GD_MORRA_IN: case CheckpointId.GD_MORRA_TABLET: case CheckpointId.GD_MORRA_TRANSLATE: case CheckpointId.GD_NOTE:
			case CheckpointId.GD_FINISH:
				reserve = gardenDeathPack(packing, stop, instructions);
				break;
			case CheckpointId.HFS_START: case CheckpointId.HFS_DHAROK: case CheckpointId.HFS_AHRIM: case CheckpointId.HFS_KARIL:
			case CheckpointId.HFS_GUTHAN: case CheckpointId.HFS_TORAG: case CheckpointId.HFS_VERAC: case CheckpointId.HFS_EXIT_EARLY:
			case CheckpointId.HFS_TUNNEL: case CheckpointId.HFS_LAST: case CheckpointId.HFS_LOOT: case CheckpointId.HFS_EXIT:
			case CheckpointId.HFS_FINISH: case CheckpointId.HFS_LAMP: case CheckpointId.HFS_MAP:
				reserve = barrowsPack(packing, route.barrows, stop, instructions);
				break;
			case CheckpointId.NORTH_START: case CheckpointId.NORTH_UPSTAIRS: case CheckpointId.NORTH_BODY: case CheckpointId.NORTH_WINDOW:
			case CheckpointId.NORTH_WALL: case CheckpointId.NORTH_CHEST: case CheckpointId.NORTH_REPORT: case CheckpointId.NORTH_BAR:
			case CheckpointId.NORTH_BARRELS: case CheckpointId.NORTH_BOULDER_ONE: case CheckpointId.NORTH_BUSH_ONE: case CheckpointId.NORTH_STUMP:
			case CheckpointId.NORTH_BOULDER_TWO: case CheckpointId.NORTH_BUSH_TWO: case CheckpointId.NORTH_EVELOT: case CheckpointId.NORTH_EVELOT_REPORT:
			case CheckpointId.NORTH_VALVE_WEST: case CheckpointId.NORTH_VALVE_BRIDGE: case CheckpointId.NORTH_VALVE_EAST: case CheckpointId.NORTH_VALVE_ZOO:
			case CheckpointId.NORTH_VALVE_MONASTERY: case CheckpointId.NORTH_RAFT: case CheckpointId.NORTH_CULTIST: case CheckpointId.NORTH_HAZEEL:
			case CheckpointId.NORTH_GUARD: case CheckpointId.NORTH_CLAUS: case CheckpointId.NORTH_SHELVES: case CheckpointId.NORTH_LOCK:
			case CheckpointId.NORTH_READ: case CheckpointId.NORTH_RAFT_RETURN: case CheckpointId.NORTH_SCROLL: case CheckpointId.NORTH_BIG_FISH:
			case CheckpointId.NORTH_SNOWFLAKE: case CheckpointId.NORTH_QUESTIONS: case CheckpointId.NORTH_DESCEND: case CheckpointId.NORTH_PRISON:
			case CheckpointId.NORTH_ASSASSIN: case CheckpointId.NORTH_KHAZARD: case CheckpointId.NORTH_VAULT_HAZEEL: case CheckpointId.NORTH_HANDLE:
			case CheckpointId.NORTH_CENTRE: case CheckpointId.NORTH_ICY_CHEST: case CheckpointId.NORTH_TINDERBOX: case CheckpointId.NORTH_BRAZIERS:
			case CheckpointId.NORTH_WEST_CHEST: case CheckpointId.NORTH_NORTH_GATE: case CheckpointId.NORTH_LEVER: case CheckpointId.NORTH_PULL:
			case CheckpointId.NORTH_PILLAR: case CheckpointId.NORTH_JEWEL: case CheckpointId.NORTH_KEY: case CheckpointId.NORTH_KEY_REPLACE:
			case CheckpointId.NORTH_SOUTH: case CheckpointId.NORTH_CREVICE: case CheckpointId.NORTH_CREATURE: case CheckpointId.NORTH_JHALLAN:
			case CheckpointId.NORTH_TELEPORT: case CheckpointId.NORTH_FINISH:
				reserve = secretsPack(packing, route.north, stop, instructions);
				break;
			case CheckpointId.WEISS_START: case CheckpointId.WEISS_MY_ARM: case CheckpointId.WEISS_LARRY: case CheckpointId.WEISS_LARRY_READY:
			case CheckpointId.WEISS_SAIL: case CheckpointId.WEISS_MINE_ATTEMPT: case CheckpointId.WEISS_WRECK: case CheckpointId.WEISS_CLIMB:
			case CheckpointId.WEISS_LEDGE: case CheckpointId.WEISS_BOULDER: case CheckpointId.WEISS_SNEAK: case CheckpointId.WEISS_STONES:
			case CheckpointId.WEISS_CLEAR: case CheckpointId.WEISS_MOTHER: case CheckpointId.WEISS_PLAN: case CheckpointId.WEISS_WISE:
			case CheckpointId.WEISS_BUILD_COFFIN: case CheckpointId.WEISS_POTION: case CheckpointId.WEISS_WISE_POTION: case CheckpointId.WEISS_COFFIN:
			case CheckpointId.WEISS_CAVE_RETURN: case CheckpointId.WEISS_DELIVERY: case CheckpointId.WEISS_PRISON_PLAN: case CheckpointId.WEISS_PRISON:
			case CheckpointId.WEISS_MUSHROOM: case CheckpointId.WEISS_SNOWFLAKE: case CheckpointId.WEISS_DONT_KNOW: case CheckpointId.WEISS_FILL:
			case CheckpointId.WEISS_EXTINGUISH: case CheckpointId.WEISS_FIGHT_MOTHER: case CheckpointId.WEISS_AFTER_MY_ARM: case CheckpointId.WEISS_AFTER_WISE:
			case CheckpointId.WEISS_AFTER_SNOW: case CheckpointId.WEISS_DUNG: case CheckpointId.WEISS_DUNG_HAND: case CheckpointId.WEISS_NOTES:
			case CheckpointId.WEISS_FINISH:
				reserve = weissPack(packing, route, stop, instructions);
				break;
			case CheckpointId.COLD_START: case CheckpointId.COLD_TELEPORT: case CheckpointId.COLD_BUILD: case CheckpointId.COLD_CAMOUFLAGE:
			case CheckpointId.COLD_WATCH: case CheckpointId.COLD_REPORT_HIDE: case CheckpointId.COLD_DOCK: case CheckpointId.COLD_CLOCKWORK:
			case CheckpointId.COLD_SUIT: case CheckpointId.COLD_SHOW_SUIT: case CheckpointId.COLD_RUINS: case CheckpointId.COLD_ZOO:
			case CheckpointId.COLD_ZOO_EXIT: case CheckpointId.COLD_SHEEP: case CheckpointId.COLD_ZOO_TRAVEL: case CheckpointId.COLD_PHRASE:
			case CheckpointId.COLD_TELL_SHEEP: case CheckpointId.COLD_FRED: case CheckpointId.COLD_COWBELL: case CheckpointId.COLD_OUTPOST:
			case CheckpointId.COLD_LARRY_ICE: case CheckpointId.COLD_KGP: case CheckpointId.COLD_NOODLE: case CheckpointId.COLD_TRADE:
			case CheckpointId.COLD_PAPERS: case CheckpointId.COLD_DEBRIEF: case CheckpointId.COLD_COURSE: case CheckpointId.COLD_ARMY:
			case CheckpointId.COLD_BARDS: case CheckpointId.COLD_BONGOS: case CheckpointId.COLD_INSTRUMENTS: case CheckpointId.COLD_CONTROLS:
			case CheckpointId.COLD_WAR_ROOM: case CheckpointId.COLD_ICELORDS: case CheckpointId.COLD_ESCAPE: case CheckpointId.COLD_FINISH:
				reserve = coldWarPack(packing, route.coldWar, stop, instructions);
				break;
			case CheckpointId.SWAN_START: case CheckpointId.SWAN_RUNES: case CheckpointId.SWAN_MEET: case CheckpointId.SWAN_AMBUSH:
			case CheckpointId.SWAN_HERMAN: case CheckpointId.SWAN_FRANKLIN: case CheckpointId.SWAN_FIREBOX: case CheckpointId.SWAN_PRESS:
			case CheckpointId.SWAN_WALL: case CheckpointId.SWAN_WALL_REPORT: case CheckpointId.SWAN_ARNOLD: case CheckpointId.SWAN_FISH:
			case CheckpointId.SWAN_COOK: case CheckpointId.SWAN_FEED: case CheckpointId.SWAN_TASKS: case CheckpointId.SWAN_FRUMSCONE:
			case CheckpointId.SWAN_MORTIFER: case CheckpointId.SWAN_APRON: case CheckpointId.SWAN_CRAFTER: case CheckpointId.SWAN_POTTERY:
			case CheckpointId.SWAN_SEAL: case CheckpointId.SWAN_SEEDS: case CheckpointId.SWAN_REPLACE_SEEDS: case CheckpointId.SWAN_ARMY:
			case CheckpointId.SWAN_READY: case CheckpointId.SWAN_QUEEN: case CheckpointId.SWAN_FINISH:
				reserve = swanSongPack(packing, route, stop, instructions);
				break;
			case CheckpointId.ARM_MACHETE: case CheckpointId.ARM_FAVOUR: case CheckpointId.ARM_BOOTS: case CheckpointId.ARM_START: case CheckpointId.ARM_MYARM: case CheckpointId.ARM_LUMP:
			case CheckpointId.ARM_LUMP_HAND: case CheckpointId.ARM_ROOF: case CheckpointId.ARM_MANUAL_REPLACE: case CheckpointId.ARM_MANUAL: case CheckpointId.ARM_BOOK_REPORT:
			case CheckpointId.ARM_SAUCE: case CheckpointId.ARM_DUNG_DESERT: case CheckpointId.ARM_DUNG_CAMEL: case CheckpointId.ARM_DUNG_PATCH: case CheckpointId.ARM_COMPOST_PATCH:
			case CheckpointId.ARM_TRIP: case CheckpointId.ARM_BARNABY: case CheckpointId.ARM_BRIMHAVEN: case CheckpointId.ARM_TAI: case CheckpointId.ARM_TUBERS: case CheckpointId.ARM_TUBERS_REPLACE:
			case CheckpointId.ARM_RETURN: case CheckpointId.ARM_ROC_PREP: case CheckpointId.ARM_RAKE: case CheckpointId.ARM_PLANT: case CheckpointId.ARM_DIBBER: case CheckpointId.ARM_CARE:
			case CheckpointId.ARM_BABY: case CheckpointId.ARM_GIANT: case CheckpointId.ARM_SPADE: case CheckpointId.ARM_HARVEST: case CheckpointId.ARM_BURNT: case CheckpointId.ARM_FINISH:
				reserve = myArmPack(packing, route, stop, instructions);
				break;
			case CheckpointId.HC_CHOOSE:
				reserve++;
				instructions.add("Ceril’s route needs a level-13 fight. Hazeel’s route uses quest items supplied in the mansion and cave.");
				break;
			case CheckpointId.HC_POISON: case CheckpointId.HC_MARK: case CheckpointId.HC_KEY: case CheckpointId.HC_ARMOUR:
				reserve++;
				break;
			case CheckpointId.HC_EXIT_POISON: case CheckpointId.HC_KITCHEN_POISON: case CheckpointId.HC_RANGE:
				reserve = questItem(packing, ItemID.POISON, "Clivet’s quest poison", "Ask Clivet in the cave for a replacement");
				break;
			case CheckpointId.HC_CONFRONT: case CheckpointId.HC_FIGHT:
				instructions.add("Bring a weapon you can use and food if needed for level-13 Alomone.");
				break;
			case CheckpointId.HC_HAND_ARMOUR:
				reserve = questItem(packing, ItemID.CARNILLEAN_ARMOUR, "Carnillean armour", "Search the chest in Alomone’s hideout");
				break;
			case CheckpointId.HC_KEY_EXIT: case CheckpointId.HC_WALL: case CheckpointId.HC_SCROLL:
				reserve = questItem(packing, ItemID.CARNILLEANCHESTKEY, "Carnillean chest key", "Search the mansion’s basement crate");
				if (stop == LumbridgeTrip.Stop.HC_SCROLL) reserve++;
				break;
			case CheckpointId.HC_RETURN_CAVE: case CheckpointId.HC_RETURN_SCROLL_RAFT: case CheckpointId.HC_HAZEEL_FINISH:
				if (!route.hazeel.deliveredScroll)
					reserve = questItem(packing, ItemID.HAZEEL_SCROLL, "Hazeel scroll", "Use the basement crate key on the hidden upstairs chest");
				break;
			case CheckpointId.HC_EVIDENCE:
				reserve = 2;
				break;
			case CheckpointId.GSH_START: case CheckpointId.GSH_SEER: case CheckpointId.GSH_NOTE: case CheckpointId.GSH_GNOME: case CheckpointId.GSH_FALADOR: case CheckpointId.GSH_SHANTAY:
			case CheckpointId.GSH_KARAMJA: case CheckpointId.GSH_REPORT: case CheckpointId.GSH_LEG: case CheckpointId.GSH_CAVE: case CheckpointId.GSH_CRACK: case CheckpointId.GSH_BOUNCER:
				reserve = generalsShadowPack(packing, route, stop, instructions);
				break;
			case CheckpointId.CURSE_RING:
				if (items.bankAccess && items.bank.isEmpty()) instructions.add("Check your bank for a visibility ring first.");
				reserve++;
				break;
			case CheckpointId.CURSE_AMULET:
				if (items.bankAccess && items.bank.isEmpty()) instructions.add("Check your bank for the Ghostspeak amulet first.");
				reserve++;
				break;
			case CheckpointId.CURSE_VALDEZ: case CheckpointId.CURSE_RENNARD_SHIP: case CheckpointId.CURSE_RENNARD_BANDITS: case CheckpointId.CURSE_RENNARD_DESERT:
			case CheckpointId.CURSE_KHARRIM_ALTAR: case CheckpointId.CURSE_KHARRIM_GRAVEYARD: case CheckpointId.CURSE_KHARRIM_MAZE:
			case CheckpointId.CURSE_LENNISSA_ENTRANA: case CheckpointId.CURSE_LENNISSA_SARIM: case CheckpointId.CURSE_LENNISSA_GNOMES:
			case CheckpointId.CURSE_DHALAK_TOWER: case CheckpointId.CURSE_DHALAK_MONASTERY: case CheckpointId.CURSE_DHALAK_PARTY:
			case CheckpointId.CURSE_VIGGORA_CASTLE: case CheckpointId.CURSE_VIGGORA_SLAYER: case CheckpointId.CURSE_VIGGORA_DUNGEON:
			case CheckpointId.CURSE_SAIL: case CheckpointId.CURSE_RECLAIM:
				reserve = ghostlyRobesPack(packing, route, stop, instructions);
				break;
			case CheckpointId.DEV_BLADE:
				if (packing.take(ItemID.MITHRIL_2H_SWORD, 1, "mithril two-handed sword") == 0)
				{
					packing.entries.add(new Entry(items.ironman ? Action.OBTAIN : Action.BUY, ItemID.MITHRIL_2H_SWORD, 1,
						"mithril two-handed sword", items.ironman ? "Buy from Gaius in Taverley for 2,600 coins" : "Buy on the Grand Exchange"));
					reserve++;
					if (items.ironman) reserve += coinBudget(packing, 2600, "sword money", "Buy from Gaius in Taverley");
				}
				break;
			case CheckpointId.DEV_STRING:
				reserve = questItem(packing, ItemID.DEVIOUS_SLENDERBLADE, "slender blade", "Grind a mithril two-handed sword on Doric’s whetstone");
				if (takeAvailableOne(packing, DeviousMindsProgress.STRINGS, "bow string or spool") == 0)
				{
					packing.entries.add(new Entry(items.ironman ? Action.OBTAIN : Action.BUY, ItemID.BOW_STRING, 1, "bow string",
						items.ironman ? "Spin flax at a spinning wheel with Crafting 10" : "Buy on the Grand Exchange"));
					reserve++;
				}
				break;
			case CheckpointId.DEV_WEAPON:
				reserve = questItem(packing, ItemID.DEVIOUS_BOWSWORD, "bow-sword", "Attach a bow string to the slender blade");
				break;
			case CheckpointId.DEV_ORB:
				reserve++;
				if (items.bankAccess && items.bank.isEmpty()) instructions.add("Check your bank for the orb and illuminated pouch before asking for a replacement.");
				break;
			case CheckpointId.DEV_POUCH: case CheckpointId.DEV_GUARDIAN:
				reserve = 1;
				if (items.carried(ItemID.RCU_POUCH_SMALL) + items.banked(ItemID.RCU_POUCH_SMALL) == 0) reserve++;
				if (List.of(ItemID.RCU_POUCH_MEDIUM, ItemID.RCU_POUCH_MEDIUM_DEGRADE).stream()
					.noneMatch(id -> items.carried(id) > 0 || items.banked(id) > 0)) reserve++;
				instructions.add("Leave space for pouch drops. Smaller essence pouches are awarded before the large pouch.");
				if (stop == LumbridgeTrip.Stop.DEV_POUCH)
					instructions.add("Bring food, combat gear and an escape teleport for the Wilderness and Abyssal creatures.");
				break;
			case CheckpointId.DEV_REPAIR:
				DeviousMindsProgress.DAMAGED_POUCHES.stream().filter(id -> items.carried(id) > 0).findFirst()
					.ifPresent(id -> packing.take(id, 1, "degraded large or colossal pouch"));
				instructions.add("Use NPC Contact on Lunar if available, or speak to the dark mage in the inner ring. The dark mage can repair banked pouches.");
				break;
			case CheckpointId.DEV_ILLUMINATE:
				reserve = questItem(packing, ItemID.DEVIOUS_GLOWINGORB, "orb", "Speak to the hooded monk by Paterdomus");
				if (takeAvailableOne(packing, DeviousMindsProgress.POUCHES, "working large or colossal pouch") == 0)
					instructions.add("Obtain or repair a large or colossal essence pouch before using the orb.");
				if (!items.bankAccess)
					instructions.add("Finish arranging your loadout before combining the pouch and orb. Both can be lost on death.");
				break;
			case CheckpointId.DEV_ABYSS:
				instructions.add("The mage is in the Wilderness. Entry drains Prayer, and Abyssal creatures can attack you.");
				takeAvailableOne(packing, DeviousMindsProgress.ILLUMINATED, "illuminated large or colossal pouch");
				break;
			case CheckpointId.DEV_RIFT: case CheckpointId.DEV_EXIT: case CheckpointId.DEV_ALTAR:
				takeAvailableOne(packing, DeviousMindsProgress.ILLUMINATED, "illuminated large or colossal pouch");
				break;
			case CheckpointId.DT1_START: case CheckpointId.DT1_ETCHINGS:
				reserve = ancientDesertApproach(packing, route, stop) + 1;
				break;
			case CheckpointId.DT1_EXPERT:
				// Giving Terry the etchings frees a slot. Returning later for the translation does not.
				int translationStage = route.progress(stop);
				if (translationStage == 1)
					reserve = questItem(packing, ItemID.FOUR_DIAMONDS_ETCHINGS, "etchings", "Ask Asgarnia Smith at the Bedabin Camp");
				else if (translationStage == 2 || translationStage == 3)
					reserve = 1;
				break;
			case CheckpointId.DT1_TRANSLATION:
				if (route.progress(stop) == 4)
					reserve = questItem(packing, ItemID.FOUR_DIAMONDS_TRANSLATION_PRIMER, "translation", "Ask Terry Balando at the Exam Centre");
				reserve += ancientDesertApproach(packing, route, stop);
				break;
			case CheckpointId.DT1_TAVERN:
				int drinkMoney = route.progress(stop) < 7 ? 650 : 0;
				boolean passNeeded = route.needsDesertPass(stop);
				boolean buyTicket = passNeeded && desertPassMissing(packing);
				reserve = coinBudget(packing, drinkMoney + (buyTicket ? 5 : 0), "bartender and pass money",
					"The bartender charges 650 coins for the quest drink. Shantay charges five for a pass.");
				if (buyTicket) reserve++;
				if (passNeeded) reserve += desertWater(packing, 4);
				instructions.add("Remove Saradomin and Zamorak equipment before entering the Bandit Camp.");
				break;
			case CheckpointId.DT1_EBLIS: case CheckpointId.DT1_MATERIALS:
				reserve = ancientMirrors(packing, route.ancient) + ancientDesertApproach(packing, route, stop);
				instructions.add("Eblis accepts noted logs, steel bars and glass. Hand in each missing material, then speak to him.");
				break;
			case CheckpointId.DT1_SMOKE_ENTRY: case CheckpointId.DT1_SMOKE_NE: case CheckpointId.DT1_SMOKE_SE: case CheckpointId.DT1_SMOKE_NW: case CheckpointId.DT1_SMOKE_SW:
			case CheckpointId.DT1_SMOKE_KEY: case CheckpointId.DT1_SMOKE_GATE: case CheckpointId.DT1_SMOKE_FIGHT: case CheckpointId.DT1_SMOKE_RECOVER:
				reserve = ancientSmokeMask(packing, route.ancient);
				if (stop == LumbridgeTrip.Stop.DT1_SMOKE_ENTRY) reserve += ancientDesertApproach(packing, route, stop);
				boolean torch = stop == LumbridgeTrip.Stop.DT1_SMOKE_NE || stop == LumbridgeTrip.Stop.DT1_SMOKE_SE
					|| stop == LumbridgeTrip.Stop.DT1_SMOKE_NW || stop == LumbridgeTrip.Stop.DT1_SMOKE_SW;
				if (torch || stop == LumbridgeTrip.Stop.DT1_SMOKE_ENTRY && route.ancient.needsSmokeTorches())
					reserve += questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy from a general store");
				if (stop == LumbridgeTrip.Stop.DT1_SMOKE_GATE && route.ancient.needsWarmKey())
					reserve += questItem(packing, ItemID.FD_FIREKEY, "warm key", "Retrieve it from the central chest");
				if (stop == LumbridgeTrip.Stop.DT1_SMOKE_ENTRY && route.ancient.needsWarmKey())
					packing.take(ItemID.FD_FIREKEY, 1, "warm key");
				if (stop == LumbridgeTrip.Stop.DT1_SMOKE_KEY || stop == LumbridgeTrip.Stop.DT1_SMOKE_FIGHT
					|| stop == LumbridgeTrip.Stop.DT1_SMOKE_RECOVER) reserve++;
				if (stop == LumbridgeTrip.Stop.DT1_SMOKE_FIGHT)
				{
					if (route.ancient.iceGloves)
						reserve += takeOneOf(packing, AncientTreasureProgress.ICE_GLOVES, ItemID.ICE_GLOVES, "ice gloves",
							"Obtain the gloves from the Ice Queen to wield weapons near Fareed", true);
					else
						instructions.add("Bring loose runes for a standard water spell. Cast from the spellbook, without relying on a staff.");
					instructions.add("Bring food and prayer supplies. Leave an inventory slot for the diamond.");
				}
				else if (torch || stop == LumbridgeTrip.Stop.DT1_SMOKE_ENTRY)
					instructions.add("Bring run restoration for the timed torches. Keep the mask equipped throughout the dungeon.");
				break;
			case CheckpointId.DT1_SHADOW_CROSS:
				reserve = ancientDesertApproach(packing, route, stop) + 1;
				if (!route.ancient.unlockedChest)
				{
					reserve += questItemQuantity(packing, ItemID.LOCKPICK, 18, "lockpicks",
						"Pickpocket Bandit Camp bandits or buy lockpicks from an accessible shop");
					instructions.add("Bring food and antipoison. Eighteen lockpicks are a first load. Tiles exchanges noted lockpicks at five coins each if you bring more.");
				}
				break;
			case CheckpointId.DT1_SHADOW_RING:
				reserve = questItem(packing, ItemID.FD_SWORD_CROSS, "gilded cross", "Search the secure chest in the Bandit Camp");
				break;
			case CheckpointId.DT1_SHADOW_REPLACE:
				reserve = 1;
				break;
			case CheckpointId.DT1_SHADOW_ENTER: case CheckpointId.DT1_SHADOW_FIGHT: case CheckpointId.DT1_SHADOW_RECOVER:
				if (stop == LumbridgeTrip.Stop.DT1_SHADOW_ENTER)
				{
					reserve = takeOneOf(packing, List.of(ItemID.FD_RING_VISIBILITY), ItemID.FD_RING_VISIBILITY,
						"ring of visibility", "Ask Rasolo south of Baxtorian Falls", true);
					instructions.add("Wear the ring to reveal the ladder.");
				}
				else reserve = 1;
				if (stop != LumbridgeTrip.Stop.DT1_SHADOW_RECOVER)
					instructions.add("Bring food and restores for Damis’s second phase, or use the guide’s safespot.");
				break;
			case CheckpointId.DT1_BLOOD_SEWER: case CheckpointId.DT1_BLOOD_POT:
				reserve = questItemQuantity(packing, ItemID.SILVER_BAR, 1, "silver bar", "Smelt silver ore at Smithing 20");
				break;
			case CheckpointId.DT1_BLOOD_SAIL: case CheckpointId.DT1_BLOOD_BLESS:
				reserve = questItem(packing, ItemID.FD_SILVER_POT, "silver pot", "Ask Ruantun in the Draynor sewers");
				if (stop == LumbridgeTrip.Stop.DT1_BLOOD_SAIL)
					instructions.add("Store restricted equipment and weapons before boarding the Entrana boat.");
				break;
			case CheckpointId.DT1_BLOOD_FILL:
				reserve = questItem(packing, ItemID.FD_SILVER_POT_BLESSED, "blessed silver pot", "Ask the High Priest of Entrana");
				instructions.add("Prepare to take damage when Malak fills the pot.");
				break;
			case CheckpointId.DT1_BLOOD_GARLIC:
				reserve = ancientBloodPot(packing, route.ancient)
					+ questItem(packing, ItemID.FD_CRUSHED_GARLIC, "crushed garlic", "Crush garlic with a pestle and mortar");
				break;
			case CheckpointId.DT1_BLOOD_SPICE:
				reserve = ancientBloodPot(packing, route.ancient)
					+ questItemQuantity(packing, ItemID.SPICESPOT, 1, "spice", "Buy spice at the Ardougne market");
				break;
			case CheckpointId.DT1_BLOOD_FIGHT:
				if (route.ancient.fightingDessous)
					instructions.add("Dessous is attacking you. Continue the fight.");
				else
				{
					reserve = questItem(packing, ItemID.FD_SILVER_POT_BLOOD_GARLIC_SPICED_BLESSED,
						"prepared blood pot", "Add crushed garlic and spice to Malak’s blood-filled pot");
					instructions.add("Bring food and combat gear. If the fight resets, ask Malak for a refill and prepare the pot again.");
				}
				break;
			case CheckpointId.DT1_BLOOD_CLAIM:
				reserve = 1;
				break;
			case CheckpointId.DT1_ICE_BOOTS:
				reserve = takeOneOf(packing, ItemCollections.CLIMBING_BOOTS.getItems(), ItemID.DEATH_CLIMBINGBOOTS,
					"climbing boots", "Buy from Tenzing after Death Plateau", true)
					+ questItemQuantity(packing, ItemID.IRON_BAR, 1, "iron bar", "Smelt iron ore at Smithing 15");
				break;
			case CheckpointId.DT1_ICE_CHILD:
				if (route.ancient.needsTreat())
					reserve = takeOneOf(packing, AncientTreasureProgress.SWEETS, ItemID.CHOCOLATE_BAR,
						"sweet treat", "Bring a chocolate bar or another suitable sweet", false);
				break;
			case CheckpointId.DT1_ICE_ENTRY: case CheckpointId.DT1_ICE_TROLLS: case CheckpointId.DT1_ICE_KAMIL:
				if (stop == LumbridgeTrip.Stop.DT1_ICE_ENTRY)
					packing.take(ItemID.DEATH_SPIKEDBOOTS, 1, "spiked boots for the upper path");
				instructions.add("Bring food, prayer supplies and restores for the cold and stat drain. Fire spells are effective against Kamil.");
				break;
			case CheckpointId.DT1_ICE_LEDGE:
				reserve = takeOneOf(packing, List.of(ItemID.DEATH_SPIKEDBOOTS), ItemID.DEATH_SPIKEDBOOTS, "spiked boots",
					"Take climbing boots and an iron bar to Dunstan", true);
				break;
			case CheckpointId.DT1_ICE_BLOCKS: case CheckpointId.DT1_ICE_RECOVER:
				reserve = 1;
				break;
			case CheckpointId.DT1_PLACE_BLOOD: case CheckpointId.DT1_PLACE_SMOKE: case CheckpointId.DT1_PLACE_ICE: case CheckpointId.DT1_PLACE_SHADOW:
				var diamond = AncientTreasureProgress.diamond(stop);
				reserve = questItem(packing, diamond.item, "required diamond", "Collect it from its respective diamond route")
					+ ancientDesertApproach(packing, route, stop);
				if (!route.ancient.ultimate)
					for (var extra : AncientTreasureProgress.Diamond.values())
						if (extra != diamond && !route.ancient.placed(extra))
							takeAvailableOne(packing, List.of(extra.item), extra.name().toLowerCase(java.util.Locale.ROOT) + " diamond");
				instructions.add("Carry antipoison and an exit teleport while transporting the diamonds.");
				break;
			case CheckpointId.DT1_PYRAMID:
				reserve = ancientDesertApproach(packing, route, stop);
				instructions.add("Bring food, antipoison and run restoration. A trap can eject you and require another attempt.");
				break;
			case CheckpointId.FEUD_GEAR: case CheckpointId.FEUD_LOCAL_GEAR: case CheckpointId.FEUD_DISGUISE:
				reserve = questItemQuantity(packing, ItemID.FEUD_KARIDIAN_TURBAN, 1, "Kharidian headpiece",
					"Buy from Ali Morrisane or the Pollnivneach market seller")
					+ questItemQuantity(packing, ItemID.FEUD_KARIDIAN_FAKEBEARD, 1, "fake beard",
						"Buy from Ali Morrisane or the Pollnivneach market seller");
				if (stop == LumbridgeTrip.Stop.FEUD_GEAR)
					reserve += coinBudget(packing, reserve, "disguise money", "Ali Morrisane charges one coin per piece at normal stock");
				break;
			case CheckpointId.FEUD_BEER:
				int beers = route.feud.beersLeft - packing.take(ItemID.BEER, route.feud.beersLeft, "beer");
				boolean crossing = route.needsDesertPass(stop);
				boolean buyPass = crossing && desertPassMissing(packing);
				// There is no bank in Pollnivneach. Pack the later quest payments before walking into the desert.
				int townPayments = crossing ? 500 + 10 + 1 : 0;
				reserve = beers + (buyPass ? 1 : 0) + coinBudget(packing, 2 * beers + (buyPass ? 5 : 0) + townPayments,
					crossing ? "Pollnivneach quest money" : "beer money", crossing
						? "Allow 500 coins for the camels, ten for the urchin and one for the snake charmer, plus any beer and pass costs"
						: "The bartender charges two coins per beer");
				if (beers > 0)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.BEER, beers, "beer", "Buy from the Pollnivneach bartender"));
				if (crossing)
				{
					reserve += desertWater(packing, 4) + feudGloves(packing);
					instructions.add("Bring combat gear and food for both encounters before leaving the bank.");
					if (!route.finished(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE))
					{
						int dungNeeded = route.myArm.dung - items.carried(ItemID.FEUD_CAMEL_POOH_BUCKET)
							- items.banked(ItemID.FEUD_CAMEL_POOH_BUCKET);
						if (dungNeeded > 0)
							instructions.add("Bring " + dungNeeded + " extra empty " + (dungNeeded == 1 ? "bucket" : "buckets")
								+ " to gather dung for My Arm’s Big Adventure during this trip.");
					}
				}
				break;
			case CheckpointId.FEUD_CAMELS:
				reserve = coinBudget(packing, 500, "camel payment", "Offer Ali the Camel Man 500 coins for both camels") + 1;
				break;
			case CheckpointId.FEUD_URCHIN:
				if (route.progress(stop) < 8)
					reserve = coinBudget(packing, 10, "urchin payment", "Pay the street urchin ten coins to distract the villager");
				break;
			case CheckpointId.FEUD_BLACKJACK:
				reserve = 1;
				break;
			case CheckpointId.FEUD_KNOCKOUT:
				reserve = takeOneOf(packing, List.of(ItemID.BLACKJACK_OAK), ItemID.BLACKJACK_OAK, "oak blackjack",
					"Ask Ali the Operator for advice", true);
				break;
			case CheckpointId.FEUD_HIDE: case CheckpointId.FEUD_SAFE:
				reserve = questItem(packing, ItemID.FEUD_MAYORS_HOUSE_KEYS, "mayor’s house keys", "Speak to Ali the Operator");
				if (stop == LumbridgeTrip.Stop.FEUD_HIDE)
					reserve += takeOneOf(packing, List.of(ItemID.FEUD_DESERT_DISGUISE), ItemID.FEUD_DESERT_DISGUISE,
						"desert disguise", "Combine a fake beard and Kharidian headpiece", true) + feudGloves(packing);
				else reserve++;
				break;
			case CheckpointId.FEUD_JEWELS:
				reserve = questItem(packing, ItemID.FEUD_MAYORS_JEWELS, "mayor’s jewels", "Open the safe behind the painting in the villa");
				break;
			case CheckpointId.FEUD_CHARM:
				reserve = coinBudget(packing, 1, "snake charmer payment", "Put one coin in the snake charmer’s pot")
					+ (items.carried(ItemID.SNAKE_FLUTE) > 0 ? 1 : 2);
				break;
			case CheckpointId.FEUD_SNAKE:
				reserve = questItem(packing, ItemID.SNAKE_FLUTE, "snake charm", "Use a coin on the snake charmer’s pot")
					+ questItem(packing, ItemID.BASKET_FOR_SNAKE, "snake basket", "Use a coin on the snake charmer’s pot");
				break;
			case CheckpointId.FEUD_SNAKE_HANDIN:
				reserve = questItem(packing, ItemID.BASKET_WITH_SNAKE, "full snake basket", "Catch a snake west of town");
				break;
			case CheckpointId.FEUD_SAUCE:
				reserve = 1;
				break;
			case CheckpointId.FEUD_DUNG:
				reserve = questItem(packing, ItemID.SUPERHOT_KEBAB_SAUCE, "red-hot sauce", "Ask Ali the Kebab Seller")
					+ questItemQuantity(packing, ItemID.BUCKET_EMPTY, 1, "bucket", "Pick one up in the building attached to the camel pen");
				if (!route.finished(QuestHelperQuest.MY_ARMS_BIG_ADVENTURE))
					instructions.add("You can fill three spare buckets for My Arm’s Big Adventure if you brought them.");
				break;
			case CheckpointId.FEUD_DUNG_HANDIN:
				reserve = questItem(packing, ItemID.FEUD_CAMEL_POOH_BUCKET, "bucket of Ugthanki dung", "Fill an empty bucket at the brown pile");
				break;
			case CheckpointId.FEUD_DRINK:
				reserve = questItem(packing, ItemID.POISON_FROM_HAG, "Hag’s potion", "Bring Ali the Hag the snake and Ugthanki dung");
				break;
			case CheckpointId.FEUD_TOUGH_GUY: case CheckpointId.FEUD_CHAMPION:
				instructions.add("Bring combat gear and food. Use ranged or magic if you plan to safespot.");
				break;
			case CheckpointId.TOUR_START: case CheckpointId.TOUR_CAPTAIN:
				reserve = touristOutfit(packing, false) + desertWater(packing, 8);
				if (route.needsDesertPass(stop) && desertPassMissing(packing))
					reserve += 1 + coinBudget(packing, 5, "Shantay pass money", "Buy a pass from Shantay for five coins");
				if (stop == LumbridgeTrip.Stop.TOUR_CAPTAIN)
				{
					reserve += 2;
					instructions.add("Prepare to defeat the level 47 captain. Keep room for the key and to stow combat gear before the gate.");
				}
				break;
			case CheckpointId.TOUR_GATE:
				reserve = touristGateKey(packing, route.tourist);
				if (route.progress(stop) < 8) reserve += touristOutfit(packing, false);
				else if (route.progress(stop) < 22) reserve += touristOutfit(packing, true);
				int wornGear = (int) items.equipment.stream()
					.filter(item -> !TouristProgress.DESERT_CLOTHES.contains(item.itemId) && !TouristProgress.SLAVE_CLOTHES.contains(item.itemId))
					.count();
				reserve += wornGear + 2;
				instructions.add("Stow weapons and combat armour before the gate. Ammunition may stay equipped. Wear the slave clothes before entering the mine.");
				break;
			case CheckpointId.TOUR_CAST_OFF:
				instructions.add("Use a carried cell door key if you have one. The window route works without a key.");
				break;
			case CheckpointId.TOUR_PRISON_WORK:
				reserve = takePickaxe(packing, route.mining);
				break;
			case CheckpointId.TOUR_RECOVER_KEY:
				reserve = 1;
				break;
			case CheckpointId.TOUR_RECOVER_GATE:
				reserve = desertWater(packing, 4) + 1;
				instructions.add("Challenge him through dialogue first. Bring combat gear and food for the rematch.");
				break;
			case CheckpointId.TOUR_CLOTHES:
				reserve = touristOutfit(packing, false);
				break;
			case CheckpointId.TOUR_MINE: case CheckpointId.TOUR_DEEP:
				reserve = touristOutfit(packing, true);
				break;
			case CheckpointId.TOUR_SHABIM:
				reserve = desertWater(packing, 4) + 1;
				break;
			case CheckpointId.TOUR_SIAD: case CheckpointId.TOUR_PLANS:
				reserve = questItem(packing, ItemID.THBEDOBINKEY, "Bedabin key", "Speak to Al Shabim at the Bedabin Camp");
				if (!route.tourist.inCamp) reserve += touristGateKey(packing, route.tourist);
				break;
			case CheckpointId.TOUR_REPORT_PLANS: case CheckpointId.TOUR_SMITH:
				reserve = questItem(packing, ItemID.THCAPTPLANS, "technical plans", "Search Siad’s chest with the Bedabin key")
					+ dragonTwoHammer(packing)
					+ questItemQuantity(packing, ItemID.BRONZE_BAR, 3, "bronze bars", "Buy from Shantay or smelt tin and copper");
				if (stop == LumbridgeTrip.Stop.TOUR_REPORT_PLANS)
					reserve += remainingStackSupply(packing, ItemID.FEATHER, 30, "feathers",
						items.ironman ? Action.OBTAIN : Action.BUY, "Buy from Shantay or collect feathers from chickens");
				instructions.add("One bar is needed on success. Spare bars are a retry allowance.");
				break;
			case CheckpointId.TOUR_FLETCH:
				reserve = questItem(packing, ItemID.THPROTODARTTIP, "prototype dart tip", "Use a bronze bar on Al Shabim’s anvil")
					+ remainingStackSupply(packing, ItemID.FEATHER, 30, "feathers",
						items.ironman ? Action.OBTAIN : Action.BUY, "Buy from Shantay or collect feathers from chickens");
				instructions.add("Ten feathers are used per attempt. Bring more for retries at low Fletching.");
				break;
			case CheckpointId.TOUR_PINEAPPLE:
				if (route.progress(stop) < 16)
					reserve = questItem(packing, ItemID.THCAPTPLANS, "technical plans", "Search Siad’s chest")
						+ questItem(packing, ItemID.THPROTODART, "prototype dart", "Feather the prototype dart tip");
				else reserve = 1;
				break;
			case CheckpointId.TOUR_BRIBE_GUARD:
				reserve = touristOutfit(packing, true)
					+ questItem(packing, ItemID.TENTIPINEAPPLE, "tenti pineapple", "Speak to Al Shabim at the Bedabin Camp");
				break;
			case CheckpointId.TOUR_BARREL: case CheckpointId.TOUR_FETCH_BARREL: case CheckpointId.TOUR_FETCH_SURFACE:
				reserve = 1;
				break;
			case CheckpointId.TOUR_CART_IN: case CheckpointId.TOUR_FIND_ANA:
				reserve = questItem(packing, ItemID.THMINEBARREL_EMPTY, "empty barrel", "Search the barrel near the west mine cart");
				break;
			case CheckpointId.TOUR_SEND_CART: case CheckpointId.TOUR_SEND_WINCH: case CheckpointId.TOUR_LOAD_CART:
				reserve = questItem(packing, ItemID.THANAINABARREL, "Ana’s barrel", "Retrieve the barrel from the previous part of the rescue");
				break;
			case CheckpointId.TOUR_DRIVER:
				instructions.add("Use the guide’s dialogue with the driver. Keep the bribe as an option if you already have 100 coins.");
				break;
			case CheckpointId.TOUR_FINISH:
				reserve = 2;
				instructions.add("Irena offers two rewards of 4,650 XP. You can choose the same skill twice.");
				break;
			case CheckpointId.WGS_ASSASSINS: case CheckpointId.WGS_MERCENARIES:
				instructions.add("Bring combat gear and food. The mercenaries use both Magic and Melee.");
				break;
			case CheckpointId.WGS_LAUNDERER: case CheckpointId.WGS_SHIRT:
				if (!route.guthix.laundererPaid && !equipped(items, List.of(ItemID.RING_OF_CHAROS_UNLOCKED))
					&& takeAvailableOne(packing, List.of(ItemID.RING_OF_CHAROS_UNLOCKED), "activated ring of charos") == 0)
					reserve = coinBudget(packing, 500, "launderer payment", "Pay 500 coins or wear an activated ring of charos");
				reserve++;
				break;
			case CheckpointId.WGS_HUNTER: case CheckpointId.WGS_TRAP:
				if (route.guthix.trap < 1)
				{
					reserve = questItemQuantity(packing, ItemID.KNIFE, 1, "knife", "Buy a knife at a general store")
						+ takeOneOf(packing, GuthixProgress.TRAP_LOGS, ItemID.LOGS, "log for the pit trap",
							"Borrow an axe from the Hunting Expert and chop a nearby tree", false);
				}
				if (route.guthix.trap < 2)
					reserve += questItemQuantity(packing, ItemID.MORTMYREMUSHROOM, 1, "Mort Myre fungus",
						"Collect the free bait from the Hunting Expert in Feldip Hills");
				if (stop == LumbridgeTrip.Stop.WGS_TRAP) reserve++;
				break;
			case CheckpointId.WGS_BROAV:
				reserve = questItem(packing, ItemID.WGS_BROAV_UNCONCIOUS, "unconscious broav", "Collect it from the baited pit trap");
				break;
			case CheckpointId.WGS_TRACK:
				reserve = questItem(packing, ItemID.WGS_BROAV, "trained broav", "Have the Hunting Expert train the trapped broav")
					+ questItem(packing, ItemID.WGS_DIRTYCLOTHES, "dirty shirt", "Ask the Khazard Launderer");
				break;
			case CheckpointId.WGS_DOOR:
				if (!route.guthix.recoveredRunes) reserve = 7;
				instructions.add("Use the base’s rune chest. If it is empty, bring air, water, earth, fire and mind runes for the clue.");
				instructions.add("Remove weight-reducing gear if needed. The library entrance requires at least 2 kg.");
				break;
			case CheckpointId.WGS_STUDY: reserve = 3; break;
			case CheckpointId.WGS_NOTES: reserve = 1; break;
			case CheckpointId.WGS_WEIGHT:
				reserve = 5;
				instructions.add("Keep both volumes and room for the balance weights. A failed escape can confiscate the notes.");
				break;
			case CheckpointId.WGS_REPORT:
				if (route.progress(stop) < 22)
					reserve = questItem(packing, ItemID.WGS_RESEARCHNOTES_1, "Movario’s first notes", "Search the desk in Movario’s study")
						+ questItem(packing, ItemID.WGS_RESEARCHNOTES_2, "Movario’s second notes", "Search the disarmed chest under the bed");
				break;
			case CheckpointId.WGS_DRAYNOR_LIFT: case CheckpointId.WGS_SPY:
				reserve = questItem(packing, ItemID.WGS_COM_TELE_ORB, "Akrisae’s teleorb", "Speak to Akrisae in Falador Castle");
				break;
			case CheckpointId.WGS_SEED:
				reserve = 1;
				break;
			case CheckpointId.WGS_SARIM_LIFT:
				reserve = questItem(packing, ItemID.SNAPDRAGON_SEED, "snapdragon seed", "Ask Thaerisk for the free seed");
				break;
			case CheckpointId.WGS_BETTY: case CheckpointId.WGS_LENS:
				if (stop == LumbridgeTrip.Stop.WGS_BETTY)
					reserve = questItem(packing, ItemID.SNAPDRAGON_SEED, "snapdragon seed", "Ask Thaerisk for the free seed in Falador Castle");
				if (takeAvailableOne(packing, List.of(ItemID.HANDSAND_ROSE_LENS), "rose-tinted lens") == 0)
				{
					reserve += sandLens(packing);
					if (takeAvailableOne(packing, List.of(ItemID.HANDSAND_PINK_DYE), "pink dye") == 0)
						reserve += coinBudget(packing, 20, "pink dye money", "Betty charges 20 coins for pink dye") + 1;
				}
				break;
			case CheckpointId.WGS_PLANT:
				reserve = questItem(packing, ItemID.WGS_RICH_SNAPDRAGON_SEED, "enriched snapdragon seed", "Search Betty’s counter");
				if (!route.guthix.barbarianFarming)
					reserve += questItemQuantity(packing, ItemID.DIBBER, 1, "seed dibber", "Buy a seed dibber at a farming shop");
				break;
			case CheckpointId.WGS_LUNAR: case CheckpointId.WGS_CONTACT:
				int casts = route.guthix.contactsLeft;
				reserve = guthixRune(packing, ItemID.ASTRALRUNE, casts, "astral runes")
					+ guthixRune(packing, ItemID.COSMICRUNE, casts, "cosmic runes")
					+ guthixRune(packing, ItemID.AIRRUNE, 2 * casts, "air runes");
				if (stop == LumbridgeTrip.Stop.WGS_LUNAR && !route.guthix.eliteFremennik) reserve += lunarSeal(packing);
				break;
			case CheckpointId.WGS_HARVEST:
				reserve = 1;
				break;
			case CheckpointId.WGS_SERUM:
				reserve = questItem(packing, ItemID.WGS_RICH_SNAPDRAGON_HERB, "enriched snapdragon", "Harvest it on the castle roof")
					+ questItem(packing, ItemID.WGS_TRUTH_SERUM, "truth serum", "Speak to Thaerisk in Falador Castle");
				break;
			case CheckpointId.WGS_INTERROGATE:
				if (route.progress(stop) < 44)
					reserve = questItem(packing, ItemID.WGS_SUPER_TRUTH_SERUM, "super truth serum", "Mix the enriched snapdragon and truth serum");
				reserve += 2;
				break;
			case CheckpointId.WGS_FORTRESS:
				reserve = guthixDisguise(packing, route.guthix);
				if (route.progress(stop) < 480) reserve += guthixChargeOrb(packing);
				if (route.progress(stop) == 597)
					reserve += questItem(packing, ItemID.WGS_COM_TELE_ORB_2, "Silif’s teleorb", "Speak to Silif at the map");
				break;
			case CheckpointId.WGS_CHARGE:
				reserve = guthixChargeOrb(packing);
				break;
			case CheckpointId.WGS_CATACOMBS: case CheckpointId.WGS_DISGUISES:
				reserve = 9;
				instructions.add("Bring two combat styles, food and prayer supplies. Keep room for the armour, robes, key and Silif’s supplies.");
				break;
			case CheckpointId.WGS_SILIF:
				if (route.progress(stop) < 520)
					reserve = questItem(packing, ItemID.WGS_CELLKEY, "cell key", "Search the headquarters key rack");
				if (!route.guthix.silifFed)
					reserve += questItem(packing, ItemID.LOBSTER, "lobster", "Search the headquarters table or use another food on Silif");
				if (!route.guthix.silifRestored)
					reserve += questItem(packing, ItemID._4DOSESTATRESTORE, "restore potion", "Search the headquarters table for Silif’s restore potion");
				reserve += questItem(packing, ItemID.ELITE_BLACK_FULL_HELM, "spare elite black full helm", "Search the headquarters wardrobe")
					+ questItem(packing, ItemID.ELITE_BLACK_PLATEBODY, "spare elite black platebody", "Search the headquarters wardrobe")
					+ questItem(packing, ItemID.ELITE_BLACK_PLATELEGS, "spare elite black platelegs", "Search the headquarters wardrobe");
				instructions.add("Keep your disguise equipped and bring a spare elite black armour set for Silif until he has received it.");
				break;
			case CheckpointId.WGS_SUROK:
				reserve = guthixSquallRobes(packing)
					+ questItem(packing, ItemID.WGS_COM_TELE_ORB_2, "Silif’s teleorb", "Speak to Silif at the map")
					+ guthixSurokRunes(packing) + 1;
				instructions.add("Use standard elemental combat spells. Bring magic gear, food and prayer restores. Adjust the example Blast rune budget to your staff and chosen spells.");
				break;
			case CheckpointId.WGS_SUROK_ORB:
				reserve = questItem(packing, ItemID.WGS_COM_TELE_ORB_2, "Silif’s teleorb", "Speak to Silif at the map");
				break;
			case CheckpointId.WGS_CELL:
				reserve = guthixSquallRobes(packing);
				break;
			case CheckpointId.WGS_TELEORB:
				reserve = guthixSquallRobes(packing)
					+ questItem(packing, ItemID.WGS_LUCIEN_TELEORB, "strange teleorb", "Search the headquarters table")
					+ guthixRune(packing, ItemID.LAWRUNE, 1, "law rune")
					+ guthixRune(packing, ItemID.DEATHRUNE, 1, "death rune");
				instructions.add("Keep the law and death runes loose in your inventory for the teleport.");
				break;
			case CheckpointId.WGS_MOVARIO: case CheckpointId.WGS_ABYSS:
				reserve = questItem(packing, ItemID.TOG_SAPPHIRE_LANTERN_LIT, "lit sapphire lantern",
					"Fuel and light a sapphire lantern before travelling to the chasm");
				if (stop == LumbridgeTrip.Stop.WGS_MOVARIO) reserve += guthixSquallRobes(packing);
				if (takeAvailableOne(packing, ItemCollections.GAMES_NECKLACES.getItems(), "charged games necklace") == 0)
					reserve += tearsRope(packing, route.guthix.lantern);
				instructions.add("Use a charged games necklace to reach Tears of Guthix, or take the Lumbridge Swamp caves.");
				break;
			case CheckpointId.WGS_SKULL:
				reserve = 4;
				instructions.add("Recover the spade, chisel and hammer from the remains. Leave a slot to handle each orb or block.");
				break;
			case CheckpointId.WGS_DOLMENS:
				reserve = 8;
				instructions.add("Collect the local pouch and sickle. Bring Prayer points for Bloom and use small batches of ingredients to stay within capacity.");
				break;
			case CheckpointId.WGS_BALANCE:
				instructions.add("Bring all three combat styles, food, super restores and an emergency teleport. Bank the disguise if you no longer need it.");
				break;
			case CheckpointId.WGS_DEMONS:
				instructions.add("Bring two combat styles to fight. You can also let the Guardians finish while you shelter behind the south-west pillar.");
				break;
			case CheckpointId.FA_ARMOUR: case CheckpointId.FA_GUARD: case CheckpointId.FA_BRIBE: case CheckpointId.FA_KEYS:
				reserve = takeOneOf(packing, List.of(ItemID.KHAZARD_HELMET), ItemID.KHAZARD_HELMET, "Khazard helmet",
					"Search the chest in the north-eastern building by the arena", true)
					+ takeOneOf(packing, List.of(ItemID.KHAZARD_PLATEMAIL), ItemID.KHAZARD_PLATEMAIL, "Khazard platebody",
						"Search the same chest by the arena", true);
				if (stop == LumbridgeTrip.Stop.FA_BRIBE)
					reserve += questItem(packing, ItemID.KHALI_BREW, "Khali brew", "Buy from the Fight Arena barkeeper for five coins");
				else if (stop == LumbridgeTrip.Stop.FA_KEYS) reserve++;
				break;
			case CheckpointId.FA_BREW:
				reserve = coinBudget(packing, 5, "Khali brew money", "The Fight Arena barkeeper charges five coins") + 1;
				break;
			case CheckpointId.FA_FREE:
				reserve = questItem(packing, ItemID.KHAZARD_CELLKEYS, "cell keys", "Ask the drunk Khazard guard");
				instructions.add("Bring food and ranged or magic supplies for the skeleton safespot, or gear for a melee fight.");
				break;
			case CheckpointId.FA_REENTER: case CheckpointId.FA_OGRE: case CheckpointId.FA_SCORPION: case CheckpointId.FA_BOUNCER:
				instructions.add("Bring food and ranged or magic supplies for the safespot. If fighting in melee, Protect from Melee helps.");
				break;
			case CheckpointId.SAND_START: case CheckpointId.SAND_ROTA: case CheckpointId.SAND_DESK: case CheckpointId.SAND_SAND: case CheckpointId.SAND_SAND_AGAIN: case CheckpointId.SAND_MAZION:
				reserve = 1;
				break;
			case CheckpointId.SAND_CAPTAIN:
				reserve = questItem(packing, ItemID.HANDSAND_SANDYHAND, "sandy hand", "Ask Bert for a replacement");
				if (packing.take(ItemID.BEER, 1, "beer") == 0)
					reserve += coinBudget(packing, 2, "beer money", "The Yanille bartender charges two coins") + 1;
				break;
			case CheckpointId.SAND_FIRST_BELL:
				reserve = questItem(packing, ItemID.HANDSAND_BEERHAND, "beer-soaked hand", "Talk to the captain of the guard in Yanille");
				break;
			case CheckpointId.SAND_SCROLL:
				reserve = questItem(packing, ItemID.HANDSAND_ROTA_BERT, "Bert’s rota", "Ask Bert in Yanille")
					+ questItem(packing, ItemID.HANDSAND_ROTA_SANDY, "Sandy’s rota", "Search Sandy’s desk in Brimhaven");
				break;
			case CheckpointId.SAND_ORB:
				reserve = questItem(packing, ItemID.HANDSAND_SCROLL_MAGIC, "magic scroll", "Ask Bert in Yanille") + 1;
				break;
			case CheckpointId.SAND_TELEPORT: case CheckpointId.SAND_BETTY:
				reserve = sandIngredients(packing, stop == LumbridgeTrip.Stop.SAND_TELEPORT ? 2 : 1);
				break;
			case CheckpointId.SAND_RED:
				reserve = questItem(packing, ItemID.HANDSAND_BOTTLE_WATER, "bottled water", "Ask Betty in Port Sarim")
					+ remainingSupply(packing, ItemID.REDBERRIES, 1, "redberries", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.SAND_WHITE:
				reserve = questItem(packing, ItemID.HANDSAND_REDBERRY_JUICE, "redberry juice", "Use redberries on Betty’s bottled water")
					+ sandWhiteBerries(packing);
				break;
			case CheckpointId.SAND_LENS:
				reserve = questItem(packing, ItemID.HANDSAND_PINK_DYE, "pink dye", "Use white berries on the redberry juice")
					+ sandLens(packing);
				break;
			case CheckpointId.SAND_SET_VIAL: case CheckpointId.SAND_LIGHT:
				reserve = questItem(packing, ItemID.HANDSAND_ROSE_LENS, "rose-tinted lens", "Use pink dye on a lantern lens");
				break;
			case CheckpointId.SAND_FINISH_SERUM:
				reserve = questItem(packing, ItemID.HANDSAND_SAND, "Sandy’s sand", "Pickpocket Sandy in Brimhaven");
				break;
			case CheckpointId.SAND_RECOVER_SERUM: case CheckpointId.SAND_RECOVER_ORB:
				reserve = 1;
				break;
			case CheckpointId.SAND_DISTRACT: case CheckpointId.SAND_COFFEE:
				reserve = questItem(packing, ItemID.HANDSAND_TRUTHSERUM, "truth serum", "Ask Betty to replace the serum");
				if (stop == LumbridgeTrip.Stop.SAND_DISTRACT)
					reserve += questItem(packing, ItemID.HANDSAND_ORB_STORAGE, "magical orb", "Ask Zavistic at the guild bell");
				break;
			case CheckpointId.SAND_RECORD:
				reserve = questItem(packing, ItemID.HANDSAND_ORB_STORAGE, "magical orb", "Ask Zavistic at the guild bell");
				break;
			case CheckpointId.SAND_QUESTIONS: case CheckpointId.SAND_REPORT:
				reserve = questItem(packing, ItemID.HANDSAND_ORB_RECORDING, "recording orb", "Activate the magical orb next to Sandy");
				break;
			case CheckpointId.SAND_RUNES:
				reserve = remainingStackSupply(packing, ItemID.EARTHRUNE, 5, "earth runes",
					items.ironman ? Action.OBTAIN : Action.BUY, "")
					+ remainingSupply(packing, ItemID.BUCKET_SAND, 1, "bucket of sand", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.SAND_ENTRANA:
				instructions.add("The monks refuse weapons and armour. Clear restricted items from your equipment and inventory before boarding.");
				break;
			case CheckpointId.SAND_FINISH:
				reserve = questItem(packing, ItemID.HANDSAND_WIZHEAD, "wizard’s head", "Speak to Mazion at the Entrana sandpit");
				break;
			case CheckpointId.COA_TOMB:
				reserve = Math.max(1, (route.curseArrav.northLever == 0 && !route.curseArrav.northKey ? 1 : 0)
					+ (route.curseArrav.southLever == 0 && !route.curseArrav.southKey ? 1 : 0));
				if (!route.curseArrav.jar)
				{
					reserve += curseRing(packing, instructions);
					if (!route.curseArrav.berries)
						reserve += questItemQuantity(packing, ItemID.DWELLBERRIES, 3, "dwellberries", "Pick dwellberries in McGrubor’s Wood");
				}
				instructions.add("Bring food and combat gear for the Golem guard. Crush is effective.");
				break;
			case CheckpointId.COA_NORTH_KEY: case CheckpointId.COA_SOUTH_KEY: case CheckpointId.COA_JAR: case CheckpointId.COA_CODE_KEY: case CheckpointId.COA_STRIPS:
				reserve = 1;
				break;
			case CheckpointId.COA_NORTH_LEVER:
				if (route.curseArrav.northLever == 0)
					reserve = questItem(packing, ItemID.COA_MASTABA_KEY_1, "north lever key", "Search the skeleton in the southern cave");
				break;
			case CheckpointId.COA_SOUTH_LEVER:
				if (route.curseArrav.southLever == 0)
					reserve = questItem(packing, ItemID.COA_MASTABA_KEY_2, "south lever key", "Search the skeleton east of the tomb entrance");
				break;
			case CheckpointId.COA_BERRIES:
				reserve = questItem(packing, ItemID.COA_CANOPIC_JAR_OIL, "oil-filled jar", "Search the shelves in the Mastaba burial chamber")
					+ questItemQuantity(packing, ItemID.DWELLBERRIES, 3, "dwellberries", "Pick three dwellberries in McGrubor’s Wood");
				break;
			case CheckpointId.COA_RING:
				reserve = questItem(packing, ItemID.COA_CANOPIC_JAR_OIL_BERRIES, "jar with oil and berries", "Put three dwellberries into the oil-filled jar");
				reserve += curseRing(packing, instructions);
				break;
			case CheckpointId.COA_JAR_REPORT:
				reserve = curseCanopicJar(packing);
				break;
			case CheckpointId.COA_TROLLHEIM: case CheckpointId.COA_RUBBLE_ONE: case CheckpointId.COA_RUBBLE_TWO: case CheckpointId.COA_RUBBLE_THREE: case CheckpointId.COA_RUBBLE_FOUR:
				reserve = takePickaxe(packing, 64, "Bring a pickaxe you can use for the Trollweiss rubble");
				break;
			case CheckpointId.COA_TAPESTRY: case CheckpointId.COA_RECOVER_PLANS:
				reserve = (route.curseArrav.plan || progress >= 38 ? 0 : 1) + (route.curseArrav.key ? 0 : 1);
				break;
			case CheckpointId.COA_PLANS:
				if (progress < 38)
					reserve = questItem(packing, ItemID.COA_BASE_PLANS, "base plans", "Search the tapestry in Zemouregal’s Fort");
				break;
			case CheckpointId.COA_BASE: case CheckpointId.COA_BASE_KEY: case CheckpointId.COA_SEWER: case CheckpointId.COA_GRAPPLE: case CheckpointId.COA_FIGHT:
				if (stop != LumbridgeTrip.Stop.COA_FIGHT || !route.curseArrav.arena)
				{
					reserve = takeOneOf(packing, List.of(ItemID.SLAYER_BOOTS), ItemID.SLAYER_BOOTS, "insulated boots",
						"Buy a pair from a Slayer equipment shop for 200 coins", true) + curseCanopicJar(packing);
					if (progress < 46)
						reserve += questItem(packing, ItemID.COA_BASE_KEY, "base key", "Search the tapestry in Zemouregal’s Fort");
					if (stop != LumbridgeTrip.Stop.COA_FIGHT && progress < 54)
						reserve += curseGrappleGear(packing, route.ranged);
					instructions.add("Wear the insulated boots in the sewer.");
				}
				if (stop == LumbridgeTrip.Stop.COA_BASE || stop == LumbridgeTrip.Stop.COA_FIGHT)
					instructions.add("Bring combat gear, food and an emergency teleport. Use ranged or Magic for the zombies.");
				break;
			case CheckpointId.COA_RECOVER_JAR:
				reserve = 1;
				break;
			case CheckpointId.COA_DECODER:
				reserve = questItem(packing, ItemID.COA_CODE_KEY, "code key", "Search the storage-room chest")
					+ questItem(packing, ItemID.COA_DECODER_STRIPS, "decoder strips", "Search the table outside the storage room");
				break;
			case CheckpointId.COA_GOLEM:
				instructions.add("Use crush against the Golem guard. Bring food and step away when the screen shakes.");
				break;
			case CheckpointId.COA_HEART:
				reserve = curseCanopicJar(packing);
				instructions.add("Bring an emergency teleport before touching the pedestal.");
				break;
			case CheckpointId.COA_VICTORY:
				if (!route.curseArrav.inBase)
					reserve = takeOneOf(packing, List.of(ItemID.SLAYER_BOOTS), ItemID.SLAYER_BOOTS, "insulated boots",
						"Buy a pair from a Slayer equipment shop for 200 coins", true);
				break;
			case CheckpointId.DOV_KEY:
				if (items.carried(ItemID.DOV_BASE_KEY) == 0) reserve = 1;
				break;
			case CheckpointId.DOV_ENTER: case CheckpointId.DOV_BOTTLES_ONE: case CheckpointId.DOV_MIST_ONE: case CheckpointId.DOV_BOTTLES_TWO: case CheckpointId.DOV_MIST_TWO:
				int defenderFull = packing.take(ItemID.DOV_MIST_BOTTLE_FULL, DefenderProgress.BOTTLES_PER_GATE, "full mist bottles");
				int defenderEmpty = packing.take(ItemID.DOV_MIST_BOTTLE_EMPTY,
					DefenderProgress.BOTTLES_PER_GATE - defenderFull, "empty mist bottles");
				int bottlesMissing = DefenderProgress.BOTTLES_PER_GATE - defenderFull - defenderEmpty;
				if (bottlesMissing > 0)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.DOV_MIST_BOTTLE_EMPTY, bottlesMissing,
						"empty mist bottles", "Collect the empty bottles beside the first gate in Zemouregal’s base"));
					reserve = bottlesMissing;
				}
				if (stop == LumbridgeTrip.Stop.DOV_ENTER)
					instructions.add("Bring combat gear and food for the armoured zombies. Elias can open the trapdoor if he took the key.");
				else if (defenderFull < DefenderProgress.BOTTLES_PER_GATE)
					instructions.add("Collect " + (DefenderProgress.BOTTLES_PER_GATE - defenderFull) + " more portions of mist for this gate.");
				break;
			case CheckpointId.DOV_GATE_ONE: case CheckpointId.DOV_GATE_TWO:
				packing.take(ItemID.DOV_MIST_BOTTLE_FULL, DefenderProgress.BOTTLES_PER_GATE, "full mist bottles");
				break;
			case CheckpointId.DOV_MINE:
				reserve = takePickaxe(packing, route.defender.mining, "Take the bronze pickaxe from the barrel near the Camdozaal rocks")
					+ 1 + (items.carried(ItemID.CAMDOZAAL_BARRONITE_SHARD) == 0 ? 1 : 0);
				break;
			case CheckpointId.DOV_CORE:
				reserve = 1;
				instructions.add("Bring combat gear and food for Chaos Golems until they drop a chaos core.");
				break;
			case CheckpointId.DOV_IMBUE:
				reserve = questItem(packing, ItemID.CAMDOZAAL_BARRONITE_DEPOSIT, "barronite deposit", "Mine a deposit west of the Sacred Forge")
					+ questItem(packing, ItemID.CAMDOZAAL_GOLEM_CORE_CHAOS, "chaos core", "Defeat Chaos Golems in the eastern cavern");
				break;
			case CheckpointId.DOV_FORGE:
				reserve = questItem(packing, ItemID.DOV_IMBUED_BARRONITE, "imbued barronite", "Use a chaos core on a barronite deposit");
				break;
			case CheckpointId.DOV_INVASION: case CheckpointId.DOV_SHIELD: case CheckpointId.DOV_SCROLLS:
				reserve = 1;
				break;
			case CheckpointId.DOV_LIST:
				reserve = questItem(packing, ItemID.DOV_NAME_LIST, "list of elders", "Search the loose library scrolls");
				break;
			case CheckpointId.DOV_DIM:
				if (progress < 50)
					reserve = questItem(packing, ItemID.DOV_SHIELD_OF_ARRAV, "Shield of Arrav", "Ask Captain Rovin on the second floor");
				break;
			case CheckpointId.WLB_START: case CheckpointId.WLB_FOLDER: case CheckpointId.WLB_WAND: case CheckpointId.WLB_ZAFF: case CheckpointId.WLB_REPLACE_RING:
				reserve = stop == LumbridgeTrip.Stop.WLB_WAND || stop == LumbridgeTrip.Stop.WLB_ZAFF ? 2 : 1;
				break;
			case CheckpointId.WLB_OUTLAWS: case CheckpointId.WLB_FILE:
				reserve = takeOneOf(packing, WhatLiesProgress.FOLDERS, ItemID.SUROK_RAT_EMPTYFOLDER,
					"Rat’s folder", "Ask Rat Burgiss for a replacement", false);
				packing.take(ItemID.SUROK_PAPER, route.whatLies.unfiled, "papers for the folder");
				if (stop == LumbridgeTrip.Stop.WLB_OUTLAWS)
				{
					reserve++;
					instructions.add("Defeat outlaws for " + route.whatLies.papersNeeded
						+ " more papers. Put each paper in the folder to reuse its inventory slot.");
				}
				break;
			case CheckpointId.WLB_DOCUMENTS:
				reserve = questItem(packing, ItemID.SUROK_RAT_FULLFOLDER, "full folder", "File five papers from the Outlaw Camp");
				break;
			case CheckpointId.WLB_TUNNEL: case CheckpointId.WLB_RIFT: case CheckpointId.WLB_RUINS: case CheckpointId.WLB_ABYSS: case CheckpointId.WLB_MAZE: case CheckpointId.WLB_INFUSE:
				reserve = questItem(packing, ItemID.SUROK_METALWAND, "uninfused wand", "Speak to Surok in the Varrock Palace library")
					+ remainingStackSupply(packing, ItemID.CHAOSRUNE, 15, "chaos runes", items.ironman ? Action.OBTAIN : Action.BUY, "");
				if (stop == LumbridgeTrip.Stop.WLB_TUNNEL || stop == LumbridgeTrip.Stop.WLB_RUINS)
				{
					var foci = stop == LumbridgeTrip.Stop.WLB_TUNNEL
						? WhatLiesProgress.TUNNEL_FOCUS : ItemCollections.CHAOS_ALTAR.getItems();
					if (!equipped(items, foci) && takeAvailableOne(packing, foci, "Chaos Altar focus") == 0)
						reserve += remainingSupply(packing, ItemID.CHAOS_TALISMAN, 1, "Chaos Altar focus",
							items.ironman ? Action.OBTAIN : Action.BUY, "");
				}
				if (stop == LumbridgeTrip.Stop.WLB_TUNNEL && !route.whatLies.tunnelOpen)
					reserve += questItem(packing, ItemID.BRONZE_PICKAXE, "bronze pickaxe", "Ask Anna Jones by the statue")
						+ questItem(packing, ItemID.SUROK_DIARY, "Sin’keth’s diary", "Speak to Surok in the Varrock Palace library");
				if (stop == LumbridgeTrip.Stop.WLB_RIFT)
					takeAvailableOne(packing, List.of(ItemID.GOTR_PORTAL_TALISMAN_CHAOS), "Chaos portal talisman");
				if (stop == LumbridgeTrip.Stop.WLB_ABYSS)
					instructions.add("The Abyss drains Prayer and normally skulls you. Bring a way out and supplies you can risk.");
				break;
			case CheckpointId.WLB_HAND_WAND:
				reserve = questItem(packing, ItemID.SUROK_GLOWINGWAND, "infused wand", "Use the wand at the Chaos Altar")
					+ remainingSupply(packing, ItemID.BOWL_EMPTY, 1, "empty bowl", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.WLB_ROALD:
				reserve = takeOneOf(packing, List.of(ItemID.SUROK_RING), ItemID.SUROK_RING,
					"Beacon ring", "Ask Zaff in the Varrock staff shop", true);
				instructions.add("Bring suitable combat gear and food. Operate the ring when the game prompts you to summon Zaff.");
				break;
			case CheckpointId.BIM_RECIPE: case CheckpointId.BIM_MAKE:
				if (packing.take(ItemID.BIM_STEAK_SANDWICH, 1, "steak sandwich") == 0)
					reserve = questItemQuantity(packing, ItemID.BREAD, 1, "bread", "Buy from a food shop or make bread from flour and water")
						+ questItemQuantity(packing, ItemID.KNIFE, 1, "knife", "Buy from a general store")
						+ questItemQuantity(packing, ItemID.COOKED_MEAT, 1, "cooked meat",
							"Take cooked meat from a Long Hall table in Barbarian Village");
				break;
			case CheckpointId.BIM_FEED:
				reserve = questItem(packing, ItemID.BIM_STEAK_SANDWICH, "steak sandwich",
					"Use bread on cooked meat with a knife in your inventory after learning the recipe");
				break;
			case CheckpointId.BIM_BURNTOF: case CheckpointId.BIM_BEER:
				if (takeAvailableOne(packing, BelowIceProgress.DRINKS, "accepted beer or ale") == 0)
				{
					reserve = coinBudget(packing, 3, "beer money", "Allow three coins for a drink")
						+ remainingSupply(packing, ItemID.BEER, 1, "accepted beer or ale", Action.OBTAIN, "");
				}
				break;
			case CheckpointId.BIM_ENTER: case CheckpointId.BIM_REENTER:
				if (route.belowIce.mining >= 10)
				{
					reserve = takePickaxe(packing, route.belowIce.mining, "Take the bronze pickaxe from the Barbarian Village spinning wheel room.");
					instructions.add("Bring food and keep Mining at 10 or higher to mine the four pillars.");
				}
				else
				{
					instructions.add("Bring food and combat gear for the level-25 Ancient Guardian. The eastern passage offers a ranged safespot.");
				}
				break;
			case CheckpointId.BIM_GUARDIAN:
				instructions.add(route.belowIce.mining >= 10
					? "Mine the four pillars if you have a pickaxe and current Mining 10. Combat remains available."
					: "Defeat the Ancient Guardian in combat. The eastern passage offers a ranged safespot.");
				break;
			case CheckpointId.PAND_CUP: case CheckpointId.PAND_REPLACE_CUP: case CheckpointId.PAND_LOG:
				reserve = 1;
				break;
			case CheckpointId.PAND_JIM: case CheckpointId.PAND_RAFT:
				reserve = questItem(packing, ItemID.SAILING_INTRO_CUP, "old cup", "Ask Steve Beanie at the pub");
				break;
			case CheckpointId.PAND_BUILD:
				reserve = takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
					"Pick up a hammer from the shipyard crate", false)
					+ takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "Pick up a saw from the shipyard crate", false);
				break;
			case CheckpointId.PAND_COLLECT: case CheckpointId.PAND_UNLOAD:
				reserve = route.pandemonium.occupiedHands;
				if (reserve > 0) instructions.add("Unequip your weapon and shield before collecting the crate.");
				break;
			case CheckpointId.PAND_REPORT:
				reserve = route.pandemonium.unclaimedRepairKitSlots;
				break;
			case CheckpointId.PAND_FINISH:
				reserve = route.pandemonium.unclaimedRepairKitSlots + 1
					+ (items.carried(ItemID.SAWMILL_COUPON) == 0 ? 1 : 0);
				break;
			case CheckpointId.LOTG_START: case CheckpointId.LOTG_ZANIK: case CheckpointId.LOTG_GUARDS:
				reserve = lostTribeLight(packing);
				break;
			case CheckpointId.LOTG_POTION:
				reserve = goblinPotionIngredients(packing);
				break;
			case CheckpointId.LOTG_TEMPLE: case CheckpointId.LOTG_BLACK_MAIL: case CheckpointId.LOTG_ZANIK_CELL: case CheckpointId.LOTG_BLACK_KEY:
				reserve = goblinTempleEntry(packing, route.goblinTemple, instructions);
				reserve += goblinBlackMail(packing);
				if (stop == LumbridgeTrip.Stop.LOTG_ZANIK_CELL || stop == LumbridgeTrip.Stop.LOTG_BLACK_KEY) reserve++;
				break;
			case CheckpointId.LOTG_BIGHEAD:
				reserve = goblinTempleEntry(packing, route.goblinTemple, instructions);
				break;
			case CheckpointId.LOTG_WHITEFISH:
				reserve = remainingSupply(packing, ItemID.FISHING_ROD, 1, "fishing rod", items.ironman ? Action.OBTAIN : Action.BUY, "")
					+ remainingSupply(packing, ItemID.MORT_SLIMEY_EEL, 1, "raw slimy eel", items.ironman ? Action.OBTAIN : Action.BUY, "")
					+ 1;
				break;
			case CheckpointId.LOTG_BLEACH:
				reserve = questItem(packing, ItemID.LOTG_WHITEFISH, "whitefish", "Catch a whitefish at Hemenster")
					+ questItem(packing, ItemID.GOBLIN_ARMOUR_BLACK, "black goblin mail", "Dye mail from the temple crate black")
					+ coinBudget(packing, 5, "Aggie’s fee", "Aggie charges five coins to bleach the mail");
				break;
			case CheckpointId.LOTG_PURPLE: case CheckpointId.LOTG_ORANGE: case CheckpointId.LOTG_BLUE: case CheckpointId.LOTG_YELLOW: case CheckpointId.LOTG_WHITE: case CheckpointId.LOTG_CRYPT:
				reserve = goblinTempleEntry(packing, route.goblinTemple, instructions)
					+ goblinTribalSupplies(packing, route.goblinTemple);
				instructions.add("Bring combat gear and food in your inventory before entering the temple.");
				break;
			case CheckpointId.LOTG_SNOTHEAD: case CheckpointId.LOTG_SNAILFEET: case CheckpointId.LOTG_MOSSCHIN: case CheckpointId.LOTG_REDEYES: case CheckpointId.LOTG_STRONGBONES:
				reserve = goblinTempleEntry(packing, route.goblinTemple, instructions);
				instructions.add("Equip your combat gear inside the crypt. Bring food for the remaining priests.");
				break;
			case CheckpointId.LOTG_OLDAK: case CheckpointId.LOTG_MACHINE: case CheckpointId.LOTG_FINISH:
				if (!route.goblinTemple.inMachineArea)
					reserve = lostTribeLight(packing);
				break;
			case CheckpointId.SLICE_START:
				reserve = lostTribeLight(packing) + 8;
				break;
			case CheckpointId.SLICE_TEGDAK:
				reserve = 2;
				break;
			case CheckpointId.SLICE_TOOLS:
				if (items.carried(ItemID.TROWEL) == 0) reserve++;
				if (items.carried(ItemID.SPECIMEN_BRUSH) == 0) reserve++;
				break;
			case CheckpointId.SLICE_DIG: case CheckpointId.SLICE_CLEAN: case CheckpointId.SLICE_HANDIN:
				if (stop == LumbridgeTrip.Stop.SLICE_DIG)
				{
					reserve += route.slice.missing.size();
					reserve += questItem(packing, ItemID.TROWEL, "trowel", "Ask Tegdak for a trowel");
				}
				if (stop != LumbridgeTrip.Stop.SLICE_HANDIN)
				{
					reserve += questItem(packing, ItemID.SPECIMEN_BRUSH, "specimen brush", "Ask Tegdak for a specimen brush");
					for (var find : route.slice.dirty)
						reserve += questItem(packing, find.dirty, "dirty " + find.name, "Excavate the marked railway site");
				}
				for (var find : route.slice.clean)
					reserve += questItem(packing, find.clean, "clean " + find.name, "Clean the artefact on the specimen table");
				break;
			case CheckpointId.SLICE_GENERALS: case CheckpointId.SLICE_COVER: case CheckpointId.SLICE_SNIPERS:
				instructions.add("Bring Ranged equipment and ammunition or Magic equipment and runes for the tower fight.");
				break;
			case CheckpointId.SLICE_MACE:
				reserve = 1;
				break;
			case CheckpointId.SLICE_MACE_RECOVERY:
				reserve = coinBudget(packing, 1000, "mace replacement", "The goblin generals replace the ancient mace for 1,000 coins") + 1;
				break;
			case CheckpointId.SLICE_SERGEANTS: case CheckpointId.SLICE_SWAMP:
				reserve = lostTribeLight(packing) + sliceMace(packing);
				if (!route.slice.ropePlaced)
					reserve += remainingSupply(packing, ItemID.ROPE, 1, "rope", items.ironman ? Action.OBTAIN : Action.BUY, "");
				instructions.add("Bring food and enter Sigmund’s room with 100% special attack energy.");
				break;
			case CheckpointId.SLICE_STEALTH: case CheckpointId.SLICE_BREAK_PRAYER:
				reserve = sliceMace(packing);
				if (route.slice.specialEnergy < 1000)
					instructions.add("Let your special attack energy recover to 100% before using the mace.");
				break;
			case CheckpointId.ROCK_MOULD:
				if (takeAvailableOne(packing, BetweenRockProgress.MOULDS, "ammo mould") == 0)
				{
					rockSpend += 5;
					packing.entries.add(new Entry(Action.BUY, ItemID.AMMO_MOULD, 1, "ammo mould", ""));
					reserve = 1;
				}
				break;
			case CheckpointId.ROCK_CART_PAGE: case CheckpointId.ROCK_SCORPION_PAGE: case CheckpointId.ROCK_MINING_PAGE:
				reserve = 1;
				packing.take(ItemID.DWARF_ROCK_PAGE1, 1, "page one");
				packing.take(ItemID.DWARF_ROCK_PAGE2, 1, "page two");
				packing.take(ItemID.DWARF_ROCK_PAGE3, 1, "page three");
				if (stop == LumbridgeTrip.Stop.ROCK_MINING_PAGE) reserve += takePickaxe(packing, route.mining);
				if (stop == LumbridgeTrip.Stop.ROCK_SCORPION_PAGE) instructions.add("Bring a weapon for level-14 scorpions.");
				break;
			case CheckpointId.ROCK_BOOK:
				if (packing.take(ItemID.DWARF_ROCK_PAGEX3, 1, "collected pages") == 0)
				{
					reserve = questItem(packing, ItemID.DWARF_ROCK_PAGE1, "page one", "Defeat scorpions in the Dwarven Mine")
						+ questItem(packing, ItemID.DWARF_ROCK_PAGE2, "page two", "Search carts in the Dwarven Mine")
						+ questItem(packing, ItemID.DWARF_ROCK_PAGE3, "page three", "Mine low-level rocks in the Dwarven Mine");
				}
				break;
			case CheckpointId.ROCK_LORE_RECOVERY:
				reserve = 1;
				break;
			case CheckpointId.ROCK_READ_BOOK: case CheckpointId.ROCK_LORE_REPORT: case CheckpointId.ROCK_BASE_PLAN:
				reserve = questItem(packing, ItemID.DWARF_ROCK_BOOK, "Dwarven lore", "Ask Rolad to replace a lost book");
				if (stop == LumbridgeTrip.Stop.ROCK_BASE_PLAN) reserve++;
				break;
			case CheckpointId.ROCK_SHOW_GOLD:
				reserve = takeOneOf(packing, List.of(ItemID.GOLD_BAR, ItemID.GOLD_ORE), ItemID.GOLD_BAR, "ordinary gold",
					"Use an ordinary bar or mine gold ore south of Dondakan at Mining 40", false);
				break;
			case CheckpointId.ROCK_CANNONBALL:
				int barsForCannonball = 1;
				if (packing.take(ItemID.AMMO_MOULD, 1, "ammo mould") == 0)
				{
					if (packing.take(ItemID.DOUBLE_AMMO_MOULD, 1, "double ammo mould") > 0)
						barsForCannonball = 2;
					else
					{
						packing.entries.add(new Entry(Action.BUY, ItemID.AMMO_MOULD, 1, "ammo mould", ""));
						rockSpend += 5;
						reserve++;
					}
				}
				reserve += questItemQuantity(packing, ItemID.GOLD_BAR, barsForCannonball, "gold bars", "Smelt gold ore at Smithing 40");
				break;
			case CheckpointId.ROCK_SHOOT_GOLD:
				reserve = questItem(packing, ItemID.DWARF_ROCK_CANNONBALL_GOLD, "golden cannonball", "Make one at a furnace with a gold bar");
				break;
			case CheckpointId.ROCK_ENGINEER_PLAN: case CheckpointId.ROCK_KHORVAK: case CheckpointId.ROCK_ASSEMBLE:
				reserve = questItem(packing, ItemID.DWARF_ROCK_BASE_SCHEMATIC, "base schematic", "Read the last page of Dwarven lore")
					+ questItem(packing, ItemID.DWARF_ROCK_SCHEMATIC1, "Dondakan’s schematic piece", "Ask Dondakan about the schematic");
				if (stop != LumbridgeTrip.Stop.ROCK_ENGINEER_PLAN)
					reserve += questItem(packing, ItemID.DWARF_ROCK_SCHEMATIC2, "engineer’s schematic piece", "Ask the engineer in Keldagrim");
				if (stop == LumbridgeTrip.Stop.ROCK_ASSEMBLE)
					reserve += questItem(packing, ItemID.DWARF_ROCK_SCHEMATIC3, "Khorvak’s schematic piece", "Ask Khorvak in White Wolf Tunnel");
				else reserve++;
				break;
			case CheckpointId.ROCK_HELMET: case CheckpointId.ROCK_REMAKE_HELMET:
				reserve = questItemQuantity(packing, ItemID.GOLD_BAR, 3, "gold bars", "Smelt gold ore at Smithing 40")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy a hammer at a general store", true);
				break;
			case CheckpointId.ROCK_LAUNCH:
				reserve = takePickaxe(packing, route.currentMining())
					+ takeOneOf(packing, List.of(ItemID.DWARF_GOLDROCK_HELMET), ItemID.DWARF_GOLDROCK_HELMET,
						"gold helmet", "Smith three gold bars at an anvil", true);
				if (progress < 90)
					reserve += questItem(packing, ItemID.DWARF_ROCK_SCHEMATIC_ASSEMBLED, "assembled schematic", "Combine the three schematic pieces");
				reserve += items.bankAccess ? 15 : 6;
				instructions.add("Equip the gold helmet. Keep room for at least six ore. With time and space, mine 15 to face the weakest avatar.");
				break;
			case CheckpointId.ROCK_MINE_GOLD:
				reserve = Math.max(0, 6 - route.betweenRock.goldOre);
				instructions.add("Keep the mined ore in your inventory. Removing the helmet exits the encounter.");
				break;
			case CheckpointId.ROCK_FLAME:
				if (route.betweenRock.goldOre < 15) instructions.add("Mine up to 15 gold ore if time and space allow for a weaker avatar.");
				break;
			case CheckpointId.FORGET_BEER: case CheckpointId.FORGET_GAUSS: case CheckpointId.FORGET_FINISH:
				boolean toast = stop == LumbridgeTrip.Stop.FORGET_GAUSS;
				int beerMissing = 1 - (toast
					? takeAvailableOne(packing, List.of(ItemID.BEER_GLASS, ItemID.BEER), "beer or empty beer glass")
					: packing.take(ItemID.BEER, 1, "beer"));
				int kebabMissing = stop == LumbridgeTrip.Stop.FORGET_FINISH ? 1 - packing.take(ItemID.KEBAB, 1, "kebab") : 0;
				if (beerMissing > 0)
					packing.entries.add(new Entry(Action.BUY, ItemID.BEER, 1, "beer", ""));
				if (kebabMissing > 0)
					packing.entries.add(new Entry(Action.BUY, ItemID.KEBAB, 1, "kebab", ""));
				reserve = beerMissing + kebabMissing
					+ coinBudget(packing, 2 * beerMissing + kebabMissing, "pub supplies", "Budget two coins for beer and one for the kebab");
				if (toast && items.carried(ItemID.KELDA_HOP_SEED) == 0) reserve++;
				break;
			case CheckpointId.FORGET_FIRST_SEED: case CheckpointId.FORGET_ROWDY: case CheckpointId.FORGET_KHORVAK: case CheckpointId.FORGET_SEED_RECOVERY:
				reserve = items.carried(ItemID.KELDA_HOP_SEED) == 0 ? 1 : 0;
				break;
			case CheckpointId.FORGET_WOLF_OUT: case CheckpointId.FORGET_WOLF_BACK:
				boolean outbound = stop == LumbridgeTrip.Stop.FORGET_WOLF_OUT;
				var dwarf = route.forgettable;
				int wolfCartCoins = (dwarf.returnTicket ? 0 : dwarf.wolfFare) + (outbound && !dwarf.outwardTicket ? dwarf.wolfFare : 0);
				if (outbound && dwarf.outwardTicket)
					packing.take(ItemID.DWARF_MINECART_TICKET_KELDA_WHITEWOLF, 1, "White Wolf Mountain ticket");
				if (dwarf.returnTicket)
					packing.take(ItemID.DWARF_MINECART_TICKET_WHITEWOLF_KELDA, 1, "Keldagrim ticket");
				reserve = coinBudget(packing, wolfCartCoins, "cart fare", outbound
					? "Bring coins for both rides if you lack tickets" : "Buy a return ticket at the tunnel conductor");
				if ((outbound ? !dwarf.outwardTicket : !dwarf.returnTicket)
					&& (items.carried(ItemID.COINS) > dwarf.wolfFare || outbound && !dwarf.returnTicket)) reserve++;
				break;
			case CheckpointId.FORGET_PLANT:
				int seeds = packing.takeStack(ItemID.KELDA_HOP_SEED, 4, "Kelda seeds");
				if (seeds < 4)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.KELDA_HOP_SEED, 4 - seeds,
						"Kelda seeds", "Ask the Drunken Dwarf to replace missing seeds"));
					if (seeds == 0) reserve++;
				}
				if (!route.forgettable.raked)
					reserve += questItem(packing, ItemID.RAKE, "rake", "Pick up the rake south of Rind’s plot");
				if (!route.forgettable.handPlanting)
					reserve += questItem(packing, ItemID.DIBBER, "seed dibber", "Buy a seed dibber from a farming shop");
				break;
			case CheckpointId.FORGET_HARVEST: case CheckpointId.FORGET_HOPS_RECOVERY: case CheckpointId.FORGET_STOUT_RECOVERY:
				reserve = 1;
				break;
			case CheckpointId.FORGET_CLEAR_VAT:
				instructions.add("Take a finished ordinary batch out with beer glasses or calquat kegs before brewing Kelda stout.");
				break;
			case CheckpointId.FORGET_WATER: case CheckpointId.FORGET_MALT: case CheckpointId.FORGET_ADD_HOPS: case CheckpointId.FORGET_YEAST:
				var batch = route.forgettable;
				if (batch.vat == 0)
					reserve += questItemQuantity(packing, ItemID.BUCKET_WATER, 2, "buckets of water", "Fill two empty buckets at a water source");
				if (batch.vat < 2)
					reserve += questItemQuantity(packing, ItemID.BARLEY_MALT, 2, "barley malt",
						"Cook barley on a cooking range outside Keldagrim");
				if (batch.vat < 68)
					reserve += questItem(packing, ItemID.KELDA_HOPS, "Kelda hops", "Harvest the hops or ask Rind for a replacement");
				if (packing.take(ItemID.ALE_YEAST, 1, "ale yeast") == 0)
				{
					reserve += questItem(packing, ItemID.POT_EMPTY, "empty pot", "Take the pot from the table in the brewing room")
						+ coinBudget(packing, 25, "ale yeast payment", "Blandebir fills a pot with ale yeast for 25 coins");
				}
				break;
			case CheckpointId.FORGET_VALVE: case CheckpointId.FORGET_DRAW:
				reserve = questItem(packing, ItemID.BEER_GLASS, "empty beer glass", "Use an empty glass, or buy and drink a beer to obtain one");
				break;
			case CheckpointId.FORGET_STOUT:
				reserve = questItem(packing, ItemID.KELDA_STOUT, "Kelda stout",
					"Fill a beer glass at the barrel or ask the Laughing Miner barmaid for a replacement");
				break;
			case CheckpointId.FORGET_TUNNEL: case CheckpointId.FORGET_TRACKS_ONE: case CheckpointId.FORGET_TRACKS_TWO: case CheckpointId.FORGET_TRACKS_THREE:
				reserve = 2 + route.forgettable.handsOccupied;
				break;
			case CheckpointId.GIANT_LIBRARY:
				reserve = 1;
				instructions.add("Climb a bookcase at 30 kg or less. Check your carried and equipped weight before climbing.");
				break;
			case CheckpointId.GIANT_BOOK:
				reserve = questItem(packing, ItemID.DWARF_LIBRARY_BOOK, "book on costumes", "Climb a bookcase in the Keldagrim library");
				break;
			case CheckpointId.GIANT_FUEL:
				reserve = questItem(packing, ItemID.COAL, "coal", "Buy coal from the Blast Furnace Ore Seller or mine it at Mining 30")
					+ takeOneOf(packing, GiantDwarfProgress.LOGS, ItemID.LOGS, "logs", "Chop ordinary logs from a tree", false)
					+ questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy a tinderbox from a general store");
				break;
			case CheckpointId.GIANT_LIGHT:
				reserve = questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy a tinderbox from a general store");
				break;
			case CheckpointId.GIANT_CLOTHES:
				reserve = coinBudget(packing, 200, "Vermundi’s payment", "Bring 200 coins for the clothes");
				if (items.carried(ItemID.COINS) > 200) reserve++;
				break;
			case CheckpointId.GIANT_LEFT_BOOT: case CheckpointId.GIANT_SANTIRI:
				reserve = 1;
				break;
			case CheckpointId.GIANT_RIGHT_BOOT:
				reserve = 1 + questItem(packing, ItemID.DWARF_PERFECT_LEFT_BOOT, "left boot", "Take the left boot from Dromund’s house")
					+ runeSupply(packing, ItemID.LAWRUNE, 1, "law rune");
				if (!equipped(items, ItemCollections.AIR_STAFF.getItems())
					&& takeAvailableOne(packing, ItemCollections.AIR_STAFF.getItems(), "air staff") == 0)
					reserve += runeSupply(packing, ItemID.AIRRUNE, 1, "air rune");
				instructions.add("Cast Telekinetic Grab from the standard spellbook at Magic 33 when Dromund looks away.");
				break;
			case CheckpointId.GIANT_GEMS:
				reserve = takeOneOf(packing, List.of(ItemID.DWARF_BATTLEAXE_OLD, ItemID.DWARF_BATTLEAXE_SHARPENED),
					ItemID.DWARF_BATTLEAXE_OLD, "damaged dwarven battleaxe", "Ask Santiri about the battleaxe", false)
					+ questItemQuantity(packing, ItemID.SAPPHIRE, 3, "cut sapphires", "Cut sapphires at Crafting 20 or buy cut sapphires from a gem shop");
				break;
			case CheckpointId.GIANT_IMCANDO: case CheckpointId.GIANT_THURGO:
				reserve = questItem(packing, ItemID.DWARF_BATTLEAXE_SAPPHIRES, "sapphire-set battleaxe", "Fit three sapphires to Santiri’s battleaxe")
					+ questItem(packing, ItemID.IRON_BAR, "iron bar", "Smelt iron ore at Smithing 15 or buy an iron bar");
				if (!route.giantDwarf.pieGiven)
					reserve += questItemQuantity(packing, ItemID.REDBERRY_PIE, 1, "redberry pie", "Bake a redberry pie at Cooking 10");
				break;
			case CheckpointId.GIANT_RIKI:
				if (!route.giantDwarf.clothesGiven)
					reserve += questItem(packing, ItemID.DWARF_CLOTHES, "exquisite clothes", "Buy the clothes from Vermundi");
				if (!route.giantDwarf.bootsGiven)
					reserve += questItem(packing, ItemID.DWARF_PERFECT_PAIR_OF_BOOTS, "exquisite boots", "Take the pair from Dromund’s house");
				if (!route.giantDwarf.axeGiven)
					reserve += questItem(packing, ItemID.DWARF_BATTLEAXE_NEW, "restored battleaxe", "Have Thurgo restore the axe");
				break;
			case CheckpointId.GIANT_ORDERS:
				var order = route.giantDwarf.order;
				if (order == null)
				{
					instructions.add("Ask the secretary or director of the company you started with for the current order. Choose a material you can supply within the time limit.");
				}
				else
				{
					String source = order.name.equals("clay") ? "Mine ordinary clay, for example at Rimmington"
						: order.ore() ? "Mine " + order.name + " or buy it from the Blast Furnace Ore Seller"
						: "Smelt " + order.name + " at a furnace with the required Smithing level";
					reserve = questItemQuantity(packing, order.item, order.quantity, order.name, source);
				}
				break;
			case CheckpointId.GIANT_SUPPORT:
				if (!route.giantDwarf.company.isEmpty())
					instructions.add("Your company is " + route.giantDwarf.company + ".");
				break;
			case CheckpointId.FISHCON_START: case CheckpointId.FISHCON_PASS: case CheckpointId.FISHCON_GARLIC: case CheckpointId.FISHCON_TROPHY:
				reserve = 1;
				break;
			case CheckpointId.FISHCON_WORMS:
				reserve = 1 + questItem(packing, ItemID.SPADE, "spade", "Buy a spade from Vanessa in Catherby or collect one inside Draynor Manor");
				break;
			case CheckpointId.FISHCON_ROD:
				reserve = 1 + coinBudget(packing, progress <= 1 ? 10 : 5, "Fishing Contest coins",
					"Bring five coins for Grandpa Jack’s rod and another five if the entry fee is still due");
				break;
			case CheckpointId.FISHCON_ENTER:
			case CheckpointId.FISHCON_FEE: case CheckpointId.FISHCON_PIPE: case CheckpointId.FISHCON_CATCH:
				if (stop == LumbridgeTrip.Stop.FISHCON_ENTER || progress <= 1)
				{
					reserve = questItem(packing, ItemID.FISHING_COMPETITION_PASS, "fishing pass", "Get a pass from either dwarf");
				}
				else
				{
					// Keep a known pass for re-entry after a bank visit.
					packing.take(ItemID.FISHING_COMPETITION_PASS, 1, "fishing pass");
				}
				if (stop == LumbridgeTrip.Stop.FISHCON_ENTER && (progress >= 4
					|| progress >= 2 && packing.take(ItemID.RAW_GIANT_CARP, 1, "giant carp") > 0)) break;
				if (progress <= 1) reserve += coinBudget(packing, 5, "contest entry fee", "Bring five coins for Bonzo");
				if (progress <= 2 && !route.dwarven.garlicPlaced)
					reserve += questItem(packing, ItemID.GARLIC, "garlic", "Pick up garlic in the house southwest of Seers’ Village bank");
				// One worm frees its slot on use. Multiple worms leave a stack alongside the catch.
				if (packing.items.carried(ItemID.RED_VINE_WORM) > 1) reserve++;
				reserve += questItem(packing, ItemID.RED_VINE_WORM, "red vine worm", "Check the McGrubor’s Wood red vine with a spade")
					+ takeOneOf(packing, DwarvenProgress.CONTEST_RODS, ItemID.FISHING_ROD,
						"fishing rod", "Buy a regular fishing rod from Grandpa Jack for five coins", true);
				break;
			case CheckpointId.FISHCON_CARP:
				reserve = questItem(packing, ItemID.RAW_GIANT_CARP, "giant carp", "Fish beside the Hemenster pipes");
				break;
			case CheckpointId.FISHCON_FINISH:
				reserve = questItem(packing, ItemID.HEMENSTER_FISHING_TROPHY, "fishing trophy", "Ask Bonzo for the trophy at Hemenster");
				break;
			case CheckpointId.CANNON_START:
				// Lawgof supplies the six railings in one stack.
				reserve = items.carried(ItemID.MCANNONRAILING1_OBJ) == 0 ? 1 : 0;
				break;
			case CheckpointId.CANNON_FENCE:
				reserve = takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
					"Pick up the hammer in the small building east of Lawgof", true);
				int railings = packing.takeStack(ItemID.MCANNONRAILING1_OBJ, route.dwarven.railingsLeft, "replacement railings");
				if (railings < route.dwarven.railingsLeft)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.MCANNONRAILING1_OBJ,
						route.dwarven.railingsLeft - railings, "replacement railings", "Ask Captain Lawgof for missing railings"));
					if (railings == 0) reserve++;
				}
				break;
			case CheckpointId.CANNON_TOWER: case CheckpointId.CANNON_TOOLKIT:
				reserve = 1;
				break;
			case CheckpointId.CANNON_REMAINS:
				reserve = questItem(packing, ItemID.MCANNONREMAINS, "dwarf remains", "Collect the remains at the top of the watchtower");
				break;
			case CheckpointId.CANNON_REPAIR:
				reserve = questItem(packing, ItemID.MCANNONTOOLKIT, "cannon toolkit", "Ask Captain Lawgof for the toolkit");
				break;
			case CheckpointId.CANNON_NULODION:
				reserve = (packing.items.carried(ItemID.NULODIONS_NOTES) > 0 ? 0 : 1)
					+ (packing.items.carried(ItemID.AMMO_MOULD) > 0 ? 0 : 1);
				break;
			case CheckpointId.CANNON_FINISH:
				reserve = questItem(packing, ItemID.NULODIONS_NOTES, "Nulodion’s notes", "Speak to Nulodion at the Black Guard camp")
					+ questItem(packing, ItemID.AMMO_MOULD, "ammo mould", "Speak to Nulodion at the Black Guard camp");
				break;
			case CheckpointId.BLOOD_IVAN:
				if (!equipped(items, List.of(ItemID.BLISTERWOOD_FLAIL)) && packing.take(ItemID.BLISTERWOOD_FLAIL, 1, "blisterwood flail") == 0)
					reserve = coinBudget(packing, 40000, "replacement flail", "Buy a replacement from Ivan in the hideout if needed") + 1;
				instructions.add("Use the hideout chest for any missing pieces of the vyre noble disguise.");
				break;
			case CheckpointId.BLOOD_AMBUSH:
				reserve = bloodMoonFlail(packing, ItemID.BLISTERWOOD_FLAIL)
					+ bloodMoonDisguise(packing);
				instructions.add("Bring food, Prayer supplies and a ranged weapon for acidic bloodvelds.");
				break;
			case CheckpointId.BLOOD_MANOR: case CheckpointId.BLOOD_DAEYALT:
				reserve = bloodMoonFlail(packing, ItemID.BLISTERWOOD_FLAIL);
				instructions.add("Bring melee gear, food and Prayer supplies for the vampyres.");
				break;
			case CheckpointId.BLOOD_PATER:
				reserve = 1;
				break;
			case CheckpointId.BLOOD_JOURNAL:
				reserve = questItem(packing, ItemID.MYQ6_SQUIRE_JOURNAL, "squire’s journal", "Talk to Ivan under the temple");
				break;
			case CheckpointId.BLOOD_PATER_MONKS:
				instructions.add("Bring a weapon and food for the monks.");
				break;
			case CheckpointId.BLOOD_PATER_BOOKS:
				reserve = Math.max(0, 7 - (int) List.of(ItemID.MYQ6_SARL_JOURNAL, ItemID.MYQ6_FRIAR_JOURNAL,
					ItemID.MYQ6_ERYSAIL_JOURNAL, ItemID.MYQ6_IRIANDUL_JOURNAL, ItemID.MYQ6_DERYGULL_JOURNAL,
					ItemID.MYQ6_ESSIANDAR_JOURNAL, ItemID.MYQ6_IVANDIS_WRITINGS).stream().filter(id -> items.carried(id) > 0).count());
				break;
			case CheckpointId.BLOOD_WRITINGS:
				if (progress >= 42)
					reserve = questItem(packing, ItemID.MYQ6_IVANDIS_WRITINGS, "Ivandis’s writings",
						"Ask Ivan after solving the temple puzzle");
				break;
			case CheckpointId.BLOOD_TOMB:
				reserve = bloodMoonFlail(packing, ItemID.BLISTERWOOD_FLAIL);
				reserve += takeOneOf(packing, List.of(ItemID.DRAKANS_MEDALLION), ItemID.DRAKANS_MEDALLION, "Drakan’s medallion",
					"Ask for a replacement before leaving for the castle", true);
				instructions.add("Bring combat supplies and a pickaxe.");
				break;
			case CheckpointId.BLOOD_TUNNEL:
				reserve = takePickaxe(packing, route.mining, "Ask Ivan for a bronze pickaxe if you need one");
				break;
			case CheckpointId.BLOOD_CASTLE_SHRINE:
				reserve = takeOneOf(packing, List.of(ItemID.DRAKANS_MEDALLION), ItemID.DRAKANS_MEDALLION, "Drakan’s medallion",
					"Bring your medallion to unlock the Castle Drakan option", true);
				break;
			case CheckpointId.BLOOD_STOCKPILE:
				reserve = questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Use the local castle supplies");
				break;
			case CheckpointId.BLOOD_BRIDGE:
				instructions.add("Collect supplies from Ivan before following Vanescula across the bridge.");
				break;
			case CheckpointId.BLOOD_DRAKAN_ONE: case CheckpointId.BLOOD_FOREST:
				instructions.add("Use the supplies provided in Vampyrium. Bring combat gear, food and Prayer supplies when re-entering.");
				break;
			case CheckpointId.BLOOD_STEW:
				reserve = 4;
				instructions.add("Collect leaves outside and take a bowl, potato and raw meat from the kitchen. Use the sink and range in the refuge.");
				break;
			case CheckpointId.BLOOD_FEED:
				if (progress <= 104) reserve = questItem(packing, ItemID.MYQ6_STEW, "amitire stew", "Add the leaves to the cooked stew");
				break;
			case CheckpointId.BLOOD_DIAMOND:
				var workshopSupplies = List.of(ItemID.HAMMER, ItemID.CHISEL, ItemID.KNIFE, ItemID.BLISTERWOOD_LOGS,
					ItemID.SILVER_SICKLE_BLESSED, ItemID.DIAMOND, ItemID.POH_TABLET_ENCHANTDIAMOND);
				reserve = (int) workshopSupplies.stream().filter(id -> items.carried(id) == 0).count();
				instructions.add("Collect missing tools from the workbench and the other ingredients from the crates and chests.");
				break;
			case CheckpointId.BLOOD_ENCHANT:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_DIAMOND, "diamond sickle", "Fit a diamond to a blessed sickle")
					+ questItemQuantity(packing, ItemID.POH_TABLET_ENCHANTDIAMOND, 1, "diamond enchantment tablet", "Take it from the western chest");
				break;
			case CheckpointId.BLOOD_CARVE:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_DIAMOND_ENCHANTED, "enchanted diamond sickle", "Use the tablet on the sickle")
					+ questItemQuantity(packing, ItemID.BLISTERWOOD_LOGS, 1, "blisterwood log", "Take one from the northern crate")
					+ questItemQuantity(packing, ItemID.KNIFE, 1, "knife", "Take one from the workbench");
				break;
			case CheckpointId.BLOOD_HALLOWED_FLAIL:
				reserve = questItem(packing, ItemID.BLISTERWOOD_SICKLE_ENHANCED, "enhanced blisterwood sickle", "Combine a log and the enchanted sickle")
					+ questItem(packing, ItemID.MYQ6_HALLOWED_MARKS, "quest hallowed marks", "Speak to Efaritay after giving Safalaan the stew")
					+ questItemQuantity(packing, ItemID.HAMMER, 1, "hammer", "Take one from the workbench")
					+ bloodMoonFlail(packing, ItemID.BLISTERWOOD_FLAIL);
				instructions.add("Unequip the blisterwood flail before using the anvil.");
				break;
			case CheckpointId.BLOOD_HELP_ALLIES:
				instructions.add("Use the refuge crates and a knife to fletch one set of five stakes for Ivan.");
				break;
			case CheckpointId.BLOOD_DEFEND:
				instructions.add("Use the kitchen supply table. Bring ranged or magic attacks for the portals and keep supplies for the next fight.");
				break;
			case CheckpointId.BLOOD_DRAKAN_TWO: case CheckpointId.BLOOD_WYRD: case CheckpointId.BLOOD_DRAKAN_THREE:
			case CheckpointId.BLOOD_FINAL_PORTAL: case CheckpointId.BLOOD_FINAL_SUPPLIES: case CheckpointId.BLOOD_FINAL_FIGHT:
				reserve = bloodMoonFlail(packing, ItemID.HALLOWED_FLAIL);
				instructions.add("Equip the hallowed flail and bring armour, food and Prayer supplies.");
				break;
			case CheckpointId.BLOOD_THEATRE: case CheckpointId.BLOOD_THEATRE_FIGHT:
				instructions.add("Bring melee gear and ranged and magic switches for the Nylocas and Maiden encounters.");
				break;
			case CheckpointId.BLOOD_FINISH:
				reserve = 2;
				break;
			case CheckpointId.BLOOD_TOME:
				instructions.add("Read the tome to choose a skill at base level 70 or higher for each 30,000 XP chapter.");
				break;
			case CheckpointId.NIGHT_CRYPT:
				reserve = takeOneOf(packing, List.of(ItemID.IVANDIS_FLAIL, ItemID.BLISTERWOOD_FLAIL), ItemID.IVANDIS_FLAIL,
					"vampyrebane flail", "Bring the flail from A Taste of Hope or Sins of the Father", true)
					+ nightSaw(packing) + 1;
				instructions.add("Equip the flail and defeat the Vyrewatch before collecting the key.");
				break;
			case CheckpointId.NIGHT_COFFIN:
				reserve = nightSaw(packing) + 1;
				break;
			case CheckpointId.NIGHT_HEAD:
				if (progress == 14)
					reserve = questItem(packing, ItemID.TOBQUEST_HEAD, "Ranis’s head", "Use a saw on the coffin in the crypt");
				break;
			case CheckpointId.NIGHT_NOTE:
				reserve = 1;
				instructions.add("Bring food and venom protection. Anti-venom works, or bring at least two doses of antipoison.");
				break;
			case CheckpointId.NIGHT_READ_NOTE:
				reserve = questItem(packing, ItemID.TOBQUEST_NOTE, "sticky note", "Search the skeleton inside the Araxyte cave");
				break;
			case CheckpointId.NIGHT_ACID:
				reserve = 1;
				break;
			case CheckpointId.NIGHT_EGGS:
				reserve = questItem(packing, ItemID.TOBQUEST_ACID, "sulphuric acid", "Ask Daer Krand in the Sanctuary beneath Slepe");
				instructions.add("Bring venom protection and food. You can avoid fighting the spiders.");
				break;
			case CheckpointId.NIGHT_EGG_REPORT:
				if (progress == 30)
					reserve = questItem(packing, ItemID.TOBQUEST_ARAXYTE_EGGS, "strange spider eggs", "Use sulphuric acid on the egg sac");
				break;
			case CheckpointId.NIGHT_GROTTO:
				var morytaniaLegs = List.of(ItemID.MORYTANIA_LEGS_MEDIUM, ItemID.MORYTANIA_LEGS_HARD, ItemID.MORYTANIA_LEGS_ELITE);
				if (!equipped(items, morytaniaLegs) && takeAvailableOne(packing, morytaniaLegs, "Morytania legs 2 or higher") == 0)
					reserve += takeOneOf(packing, ItemCollections.GHOSTSPEAK.getItems(), ItemID.AMULET_OF_GHOSTSPEAK,
						"ghostspeak amulet", "Ask Father Urhney in Lumbridge Swamp for a replacement", true);
				reserve += nightAxe(packing);
				instructions.add("Bring food and poison protection for the quest Hespori.");
				break;
			case CheckpointId.NIGHT_HESPORI:
				reserve = nightAxe(packing) + 1;
				instructions.add("Bring combat gear, food and poison protection. Kill each flower before returning to Hespori.");
				break;
			case CheckpointId.NIGHT_BARK:
				reserve = nightAxe(packing) + 1;
				break;
			case CheckpointId.NIGHT_BARK_REPORT:
				if (progress == 46)
					reserve = questItem(packing, ItemID.TOBQUEST_BARK, "Hespori bark", "Chop the Hespori east of the Nature Grotto");
				break;
			case CheckpointId.NIGHT_RAID:
				instructions.add("Check your melee, ranged and magic weapons, a way to inflict poison, food and prayer supplies before entering.");
				break;
			case CheckpointId.NIGHT_BLOAT: case CheckpointId.NIGHT_SOTETSEG:
				instructions.add("In Entry Mode, restock with bandages at the supply chest after this encounter.");
				break;
			case CheckpointId.NIGHT_FINISH:
				reserve = 4;
				break;
			case CheckpointId.NIGHT_LAMPS:
				instructions.add("Lamps carried: " + items.carried(ItemID.TOBQUEST_LAMP) + ". Eligible skills: "
					+ route.theatre.lampSkills.stream().map(skill -> skill.getName()).collect(Collectors.joining(", ")) + ".");
				break;
			case CheckpointId.VAMP_GARLIC:
				reserve = 1;
				break;
			case CheckpointId.VAMP_HARLOW:
				int harlowCost = packing.take(ItemID.BEER, 1, "beer for Harlow") == 0 ? 2 : 0;
				harlowCost += packing.take(ItemID.HAMMER, 1, "hammer") == 0 ? 1 : 0;
				if (harlowCost > 0)
				{
					reserve = coinBudget(packing, harlowCost, "Varrock supplies",
						"Buy beer for 2 coins at the Blue Moon Inn and a hammer for 1 coin at the north general store, as needed");
				}
				// Giving Harlow the beer frees space for the stake.
				reserve += items.carried(ItemID.STAKE) + items.banked(ItemID.STAKE) == 0 ? 1 : 0;
				break;
			case CheckpointId.VAMP_FIGHT:
				reserve = questItem(packing, ItemID.STAKE, "stake", "Ask Dr Harlow in Varrock for another stake")
					+ questItemQuantity(packing, ItemID.HAMMER, 1, "hammer", "Buy one at the Varrock general store");
				packing.take(ItemID.GARLIC, 1, "garlic to weaken Count Draynor");
				instructions.add("Bring combat gear and food. Garlic is optional and weakens the Count at the start of the fight.");
				break;
			case CheckpointId.SIN_KROY:
				instructions.add("Bring a weapon and food, then destroy both tables after defeating Kroy.");
				break;
			case CheckpointId.SIN_TREK:
				reserve = sinsFlail(packing, ItemID.IVANDIS_FLAIL) + 3;
				instructions.add("Bring combat gear and food for the escort. A knife and axe can be obtained during their encounters.");
				break;
			case CheckpointId.SIN_BLOODVELD:
				instructions.add("Bring a ranged attack to defeat the bloodveld.");
				break;
			case CheckpointId.SIN_BOOK:
				reserve = 1;
				break;
			case CheckpointId.SIN_DISGUISE:
				reserve = sinsOutfitPurchase(packing);
				break;
			case CheckpointId.SIN_DISGUISE_REPORT:
				reserve = questItem(packing, ItemID.VYRELORD_TORSO_UNF, "unscented noble top", "Ask Polmafi")
					+ questItem(packing, ItemID.VYRELORD_LEGS_UNF, "unscented noble legs", "Ask Polmafi")
					+ questItem(packing, ItemID.VYRELORD_SHOES_UNF, "unscented noble shoes", "Ask Polmafi");
				break;
			case CheckpointId.SIN_DAMIEN:
				reserve = sinsFlail(packing, ItemID.IVANDIS_FLAIL);
				instructions.add("Bring food and an antipoison for Damien. Equip the Ivandis flail.");
				break;
			case CheckpointId.SIN_DARKMEYER: case CheckpointId.SIN_LOGS:
				reserve = takeOneOf(packing, List.of(ItemID.VYRELORD_TORSO), ItemID.VYRELORD_TORSO,
					"noble top", "Have Vanescula scent Polmafi’s disguise", true)
					+ takeOneOf(packing, List.of(ItemID.VYRELORD_LEGS), ItemID.VYRELORD_LEGS,
						"noble legs", "Have Vanescula scent Polmafi’s disguise", true)
					+ takeOneOf(packing, List.of(ItemID.VYRELORD_SHOES), ItemID.VYRELORD_SHOES,
						"noble shoes", "Have Vanescula scent Polmafi’s disguise", true);
				if (stop == LumbridgeTrip.Stop.SIN_LOGS)
				{
					reserve += takeOneOf(packing, List.of(ItemID.BRONZE_AXE, ItemID.IRON_AXE, ItemID.STEEL_AXE,
						ItemID.BLACK_AXE, ItemID.MITHRIL_AXE, ItemID.ADAMANT_AXE, ItemID.RUNE_AXE, ItemID.DRAGON_AXE),
						ItemID.BRONZE_AXE, "usable axe", "Buy an axe from Bob in Lumbridge", true)
						+ Math.max(0, 8 - items.carried(ItemID.BLISTERWOOD_LOGS));
				}
				instructions.add("Wear all three pieces of the noble disguise.");
				break;
			case CheckpointId.SIN_VALVES:
				reserve = 1;
				break;
			case CheckpointId.SIN_VERTIDA:
				if (progress == 114)
					reserve = questItemQuantity(packing, ItemID.BLISTERWOOD_LOGS, 8, "unnoted blisterwood logs", "Cut them in the Arboretum");
				break;
			case CheckpointId.SIN_RUBY:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_BLESSED, "blessed sickle", "Search the crate by Vertida")
					+ questItemQuantity(packing, ItemID.RUBY, 1, "cut ruby", "Cut an uncut ruby or use banked stock")
					+ takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "Buy one at a general store", false);
				break;
			case CheckpointId.SIN_ENCHANT:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_RUBY, "ruby sickle", "Fit a cut ruby to a blessed sickle");
				if (route.sins.useTablet)
					reserve += remainingSupply(packing, ItemID.POH_TABLET_ENCHANTRUBY, 1, "enchant ruby tablet",
						items.ironman ? Action.OBTAIN : Action.BUY, "Make a tablet or switch to the standard spellbook with Magic 49");
				else
				{
					reserve += runeSupply(packing, ItemID.COSMICRUNE, 1, "cosmic rune");
					if (!equipped(items, ItemCollections.FIRE_STAFF.getItems()))
						reserve += runeSupply(packing, ItemID.FIRERUNE, 5, "fire runes");
				}
				break;
			case CheckpointId.SIN_CARVE:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_RUBY_ENCHANTED, "enchanted ruby sickle", "Use Lvl-3 Enchant or a ruby tablet")
					+ questItemQuantity(packing, ItemID.BLISTERWOOD_LOGS, 1, "blisterwood log", "Cut one at the Arboretum")
					+ questItemQuantity(packing, ItemID.KNIFE, 1, "knife", "Buy one from a general store");
				break;
			case CheckpointId.SIN_FLAIL:
				reserve = sinsFlail(packing, ItemID.IVANDIS_FLAIL)
					+ questItem(packing, ItemID.BLISTERWOOD_SICKLE, "blisterwood sickle", "Combine the enchanted ruby sickle and a log")
					+ 1;
				instructions.add("If the Ivandis flail is equipped, unequip it before combining it with the sickle.");
				break;
			case CheckpointId.SIN_ARM: case CheckpointId.SIN_BRIEF: case CheckpointId.SIN_VANSTROM:
				reserve = sinsFlail(packing, ItemID.BLISTERWOOD_FLAIL);
				if (stop != LumbridgeTrip.Stop.SIN_ARM)
					instructions.add("Equip the blisterwood flail. Bring food and Prayer supplies for both phases of the fight.");
				break;
			case CheckpointId.SIN_FINISH:
				reserve = 1;
				break;
			case CheckpointId.SIN_TOME:
				instructions.add("Read the tome to spend each remaining chapter on a skill with base level 60 or higher for 15,000 XP.");
				break;
			case CheckpointId.HOPE_START:
				reserve = hallowvaleBlade(packing, true);
				break;
			case CheckpointId.HOPE_HARPERT:
				reserve = coinBudget(packing, 1000, "Harpert’s payment", "Bring 1,000 coins for Harpert");
				break;
			case CheckpointId.HOPE_WATER:
				reserve = questItemQuantity(packing, ItemID.VIAL_EMPTY, 1, "empty vial", "Search the south-east crate in Serafina’s cellar");
				break;
			case CheckpointId.HOPE_TEST_POTION:
				if (items.carried(ItemID.MYQ4_POTION_WATER) + items.banked(ItemID.MYQ4_POTION_WATER) > 0)
					reserve = questItem(packing, ItemID.MYQ4_POTION_WATER, "water-based potion", "Mix it in Serafina’s cellar");
				else
					reserve = hopePotion(packing, ItemID.MYQ4_POTION_UNFINISHED_WATER, ItemID.VIAL_WATER, "vial of water",
						"Fill a vial at the broken fountain north of the house");
				break;
			case CheckpointId.HOPE_BLOOD:
				if (items.carried(ItemID.MYQ4_POTION) + items.banked(ItemID.MYQ4_POTION) > 0)
					reserve = questItem(packing, ItemID.MYQ4_POTION, "blood potion", "Mix it in Serafina’s cellar");
				else
					reserve = hopePotion(packing, ItemID.MYQ4_POTION_UNFINISHED, ItemID.MYQ4_BLOOD_VIAL, "vial of blood",
						"Bring an empty vial to Safalaan in Serafina’s cellar");
				break;
			case CheckpointId.HOPE_OLD_NOTES:
				reserve = questItem(packing, ItemID.MYQ4_NOTES, "old notes", "Search the chest behind Serafina’s door");
				break;
			case CheckpointId.HOPE_ABOMINATION:
				instructions.add("Bring a weapon and food. A long-ranged weapon can use the pillars for cover. A restore can help if your stats are drained.");
				break;
			case CheckpointId.HOPE_VERTIDA:
			case CheckpointId.HOPE_RECLAIM_ROD:
				reserve = 1;
				break;
			case CheckpointId.HOPE_GEM:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_BLESSED, "blessed silver sickle", "Search the north-west crate in Ral’s basement")
					+ questItem(packing, ItemID.MYQ4_CHAIN, "silver chain", "Search the south-east crate in Ral’s basement")
					+ remainingSupply(packing, ItemID.EMERALD, 1, "cut emerald", items.ironman ? Action.OBTAIN : Action.BUY, "")
					+ takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "", true);
				break;
			case CheckpointId.HOPE_ENCHANT:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_EMERALD, "emerald sickle", "Set a cut emerald into a blessed sickle")
					+ questItem(packing, ItemID.MYQ4_CHAIN, "silver chain", "Search the south-east crate in Ral’s basement");
				if (route.tasteOfHope.preferTablet)
				{
					reserve += remainingSupply(packing, ItemID.POH_TABLET_ENCHANTEMERALD, 1, "enchant emerald or jade tablet",
						items.ironman ? Action.OBTAIN : Action.BUY, "");
				}
				else
				{
					reserve += runeSupply(packing, ItemID.COSMICRUNE, 1, "cosmic rune");
					if (!equipped(items, ItemCollections.AIR_STAFF.getItems()))
						reserve += runeSupply(packing, ItemID.AIRRUNE, 3, "air runes");
				}
				break;
			case CheckpointId.HOPE_ASSEMBLE:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_ENCHANTED, "enchanted emerald sickle", "Use Lvl-2 Enchant or a tablet")
					+ questItem(packing, ItemID.MYQ4_CHAIN, "silver chain", "Search the south-east crate in Ral’s basement")
					+ takeOneOf(packing, ItemCollections.ROD_OF_IVANDIS.getItems(), ItemID.BURGH_ROD_COMMAND_FINAL_10,
						"Rod of Ivandis", "Ask Veliaf after reading Flaygian’s notes or make another rod", false);
				break;
			case CheckpointId.HOPE_ARM: case CheckpointId.HOPE_KAEL: case CheckpointId.HOPE_RANIS:
				reserve = takeOneOf(packing, List.of(ItemID.IVANDIS_FLAIL), ItemID.IVANDIS_FLAIL, "Ivandis flail",
					"Combine the enchanted emerald sickle, chain and Rod of Ivandis in the hideout", true);
				if (stop != LumbridgeTrip.Stop.HOPE_ARM)
					instructions.add("Equip the Ivandis flail and bring melee gear, food and Prayer supplies for Ranis.");
				break;
			case CheckpointId.HOPE_FINISH:
				reserve = 2;
				break;
			case CheckpointId.HOPE_TOME:
				instructions.add("Read the tome to spend each remaining chapter on a skill with base level 35 or higher for 2,500 XP.");
				break;
			case CheckpointId.HALLOW_BOAT: case CheckpointId.HALLOW_CHUTE:
				reserve = burghRepair(packing, stop == LumbridgeTrip.Stop.HALLOW_BOAT ? 2 : 1);
				break;
			case CheckpointId.HALLOW_POTS: case CheckpointId.HALLOW_HIDEOUT:
				reserve = hallowvaleBlade(packing, true) + 1;
				break;
			case CheckpointId.HALLOW_LADDER:
				reserve = 1;
				if (!route.hallowvale.doorOpen)
					reserve += questItem(packing, ItemID.MYQ3_AGIL_KEY_1, "rooftop door key", "Search the pots on the rooftop route");
				break;
			case CheckpointId.HALLOW_REPAIR:
				reserve = questItem(packing, ItemID.MYQ3_SANGUINE_LADDER_TOP, "ladder top", "Take it from the rooftop wall ladder");
				break;
			case CheckpointId.HALLOW_VELIAF_LETTER:
				if (progress == 90)
					reserve = questItem(packing, ItemID.SANG_VELIAF_MESSAGE, "Vertida’s message",
						"Ask Vertida in the Meiyerditch hideout for another message");
				break;
			case CheckpointId.HALLOW_RECOVER_LETTER: case CheckpointId.HALLOW_RECOVER_SEALED:
				reserve = 1;
				break;
			case CheckpointId.HALLOW_WITNESS:
				reserve = 3;
				break;
			case CheckpointId.HALLOW_RETURN:
				reserve = 4;
				instructions.add("Bring a pickaxe if using the mine shortcut.");
				instructions.add("Bring food or prepare Protect from Melee for Vanstrom’s ambush.");
				break;
			case CheckpointId.HALLOW_SAFALAAN:
				reserve = 4;
				instructions.add("Leave room for the charcoal and sketching supplies Safalaan gives you.");
				break;
			case CheckpointId.HALLOW_NORTH: case CheckpointId.HALLOW_WEST: case CheckpointId.HALLOW_SOUTH: case CheckpointId.HALLOW_LAST_SKETCH:
				reserve = questItem(packing, ItemID.CHARCOAL, "charcoal", "Ask Safalaan or buy charcoal at a general store")
					+ questItemQuantity(packing, ItemID.PAPYRUS, 1, "papyrus", "Use Safalaan’s supplies or buy papyrus from a charter trader");
				if (stop == LumbridgeTrip.Stop.HALLOW_SOUTH)
					instructions.add("Activate Protect from Melee after the cutscene if available. Otherwise bring food to survive Vanstrom’s five attacks.");
				break;
			case CheckpointId.HALLOW_FIREPLACE: case CheckpointId.HALLOW_HAND_SKETCHES:
				reserve = hallowvaleBlade(packing, false);
				if (!route.hallowvale.handedInSketches)
					reserve += questItem(packing, ItemID.MYQ3_CASTLE_SKETCH_1, "north-wall sketch", "Sketch the north-wall sickle mark")
						+ questItem(packing, ItemID.MYQ3_CASTLE_SKETCH_2, "west-wall sketch", "Sketch the west-wall sickle mark")
						+ questItem(packing, ItemID.MYQ3_CASTLE_SKETCH_3, "south-wall sketch", "Finish the south-wall sketch after the ambush");
				break;
			case CheckpointId.HALLOW_LAB_KEY:
				reserve = hallowvaleBlade(packing, false) + 1;
				break;
			case CheckpointId.HALLOW_LAB_OPEN:
				reserve = hallowvaleBlade(packing, false) + questItem(packing, ItemID.MYQ3_LAB_ORNATE_KEY, "ornate key",
					"Inspect the cut portrait near the fireplace");
				break;
			case CheckpointId.HALLOW_BOOK:
				if (route.hallowvale.foundLabRunes)
					reserve = runeSupply(packing, ItemID.LAWRUNE, 1, "law rune")
						+ (equipped(items, ItemCollections.AIR_STAFF.getItems()) ? 0 : runeSupply(packing, ItemID.AIRRUNE, 1, "air rune"));
				else if (items.carried(ItemID.LAWRUNE) == 0 || items.carried(ItemID.AIRRUNE) == 0
					&& !equipped(items, ItemCollections.AIR_STAFF.getItems()))
				{
					reserve = 2;
					instructions.add("Search the broken rune case in the lab for Telekinetic Grab runes.");
				}
				reserve++;
				break;
			case CheckpointId.HALLOW_HAND_BOOK:
				reserve = questItem(packing, ItemID.MYQ3_HAEMALCHEMY_VOL_1, "Haemalchemy book",
					"Cast Telekinetic Grab on the book in the lab");
				break;
			case CheckpointId.HALLOW_FINISH:
				reserve = questItem(packing, ItemID.MYQ3_SAFALAAN_MESSAGE, "sealed message", "Ask Safalaan for a replacement");
				break;
			case CheckpointId.HALLOW_TOME:
				instructions.add("Chapters remaining: " + route.hallowvale.chapters
					+ ". Each gives 2,000 XP in a skill with base level 30 or higher.");
				break;
			case CheckpointId.SEARCH_CYREG: case CheckpointId.SEARCH_BOAT:
				boolean arrangingBoat = stop == LumbridgeTrip.Stop.SEARCH_CYREG;
				int bridgeSections = route.myreque.bridgeSections;
				reserve = myrequeWeapons(packing) + myrequeBridge(packing, bridgeSections,
					bridgeSections + (arrangingBoat ? 3 : 0));
				if (!equipped(items, List.of(ItemID.RING_OF_CHAROS_UNLOCKED))
					&& takeAvailableOne(packing, List.of(ItemID.RING_OF_CHAROS_UNLOCKED), "activated ring of charos") == 0)
					reserve += coinBudget(packing, 10, "Cyreg’s boat fare", "Bring coins for the swamp boat");
				if (arrangingBoat)
				{
					reserve += takeOneOf(packing, List.of(ItemID.DRUID_POUCH, ItemID.DRUID_POUCH_EMPTY),
						ItemID.DRUID_POUCH_EMPTY, "druid pouch", "Recover a pouch in the Nature Grotto", false);
					instructions.add("Check the pouch has five charges when you speak to Cyreg. Bring spare Mort Myre produce or refill with the blessed sickle if needed.");
				}
				instructions.add("Bring combat gear and food for the Skeleton Hellhound.");
				break;
			case CheckpointId.SEARCH_BRIDGE:
				reserve = myrequeBridge(packing, route.myreque.bridgeSections, route.myreque.bridgeSections);
				break;
			case CheckpointId.SEARCH_WEAPONS:
				reserve = myrequeWeapons(packing);
				instructions.add("Have a weapon and food ready before handing over the six steel weapons.");
				break;
			case CheckpointId.SEARCH_FIGHT:
				instructions.add("Bring combat gear and food. You can attack from behind the chair with ranged or magic.");
				break;
			case CheckpointId.AID_CHEST:
				reserve = takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT,
					"food for the chest", "Bring an edible item to offer at the entrance", false);
				break;
			case CheckpointId.AID_TRAPDOOR:
				reserve = takePickaxe(packing, route.mining);
				break;
			case CheckpointId.AID_RUBBLE:
				reserve = takePickaxe(packing, route.mining) + takeSpade(packing)
					+ questItemQuantity(packing, ItemID.BUCKET_EMPTY, 1, "bucket", "Reuse one bucket or bring several to reduce trips");
				break;
			case CheckpointId.AID_ROOF: case CheckpointId.AID_SHOP_WALL: case CheckpointId.AID_BANK_WALL:
				reserve = burghRepair(packing, 3);
				break;
			case CheckpointId.AID_BOOTH:
				reserve = burghRepair(packing, 2) + remainingStackSupply(packing, ItemID.SWAMPPASTE, 1, "swamp paste",
					items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.AID_GET_CRATE:
				reserve = 1;
				break;
			case CheckpointId.AID_CRATE:
				reserve = burghCrate(packing, route.myreque);
				break;
			case CheckpointId.AID_FURNACE:
				reserve = myrequeHammer(packing) + questItemQuantity(packing, ItemID.STEEL_BAR, 2, "steel bars",
					"Smelt two steel bars, or bring steel bars from a quest reward");
				break;
			case CheckpointId.AID_COAL:
				reserve = questItemQuantity(packing, ItemID.COAL, 1, "coal", "Mine a coal rock at Mining 30 or collect from banked stock");
				break;
			case CheckpointId.AID_LIGHT:
				reserve = questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy from a general store");
				break;
			case CheckpointId.AID_HIDEOUT: case CheckpointId.AID_POLMAFI:
				if (route.myreque.followerOut || ItemCollections.CATS.getItems().stream().anyMatch(id -> items.carried(id) > 0))
					instructions.add(ivanFollowerAdvice(items));
				break;
			case CheckpointId.AID_SHOP_FIGHT: case CheckpointId.AID_IVAN:
				reserve = burghVampyreGear(packing);
				if (stop == LumbridgeTrip.Stop.AID_IVAN) instructions.add(ivanFollowerAdvice(items));
				instructions.add("Bring food and a way to damage juvinates. If using Efaritay’s aid, equip it and bring a weapon.");
				break;
			case CheckpointId.AID_DREZEL:
				reserve = 1;
				break;
			case CheckpointId.AID_LIBRARY:
				if (progress == 350)
					reserve = questItem(packing, ItemID.BURGH_KEY, "temple library key", "Ask Drezel about the library key");
				reserve++;
				break;
			case CheckpointId.AID_MOULD:
				reserve = (route.myreque.boardsRemoved ? 0 : myrequeHammer(packing))
					+ questItemQuantity(packing, ItemID.SOFTCLAY, 1, "soft clay", "Use a water vessel on clay");
				break;
			case CheckpointId.AID_CAST_ROD:
				reserve = questItem(packing, ItemID.BURGH_ROD_CLAY, "rod mould", "Use soft clay on Ivandis’s coffin")
					+ questItemQuantity(packing, ItemID.SILVER_BAR, 1, "silver bar", "Smelt silver ore at a furnace")
					+ questItemQuantity(packing, ItemID.MITHRIL_BAR, 1, "mithril bar", "Smelt one or bring a mithril bar from a monster drop")
					+ questItemQuantity(packing, ItemID.SAPPHIRE, 1, "cut sapphire", "Cut an uncut sapphire");
				break;
			case CheckpointId.AID_ENCHANT:
				reserve = questItem(packing, ItemID.BURGH_ROD_COMMAND1, "silvthrill rod", "Cast it at a furnace")
					+ runeSupply(packing, ItemID.COSMICRUNE, 1, "cosmic rune")
					+ runeSupply(packing, ItemID.WATERRUNE, 1, "water rune");
				break;
			case CheckpointId.AID_WELL:
				reserve = questItem(packing, ItemID.BURGH_ROD_COMMAND2, "enchanted rod", "Cast Lvl-1 Enchant on the silvthrill rod")
					+ questItemQuantity(packing, ItemID.ROPE, 1, "rope", "Buy from a general store");
				break;
			case CheckpointId.AID_FINISH:
				reserve = takeOneOf(packing, ItemCollections.ROD_OF_IVANDIS.getItems(), ItemID.BURGH_ROD_COMMAND_FINAL_10,
					"Rod of Ivandis", "Dip the enchanted rod in the Paterdomus well", false);
				break;
			case CheckpointId.RECRUIT_CLEAR:
				instructions.add(items.bankAccess ? "Unequip everything and deposit your entire inventory before entering the trials."
					: "Stow your belongings using your account’s available storage. Enter with an empty inventory and equipment.");
				return new Pack(List.of(), INVENTORY_SIZE, items.bankAccess ? items.inventory.size() : 0,
					items.bank.isPresent(), instructions);
			case CheckpointId.WANTED_RECLAIM:
				reserve = 1;
				break;
			case CheckpointId.WANTED_ORB:
				reserve = wantedCommorbComponents(packing);
				break;
			case CheckpointId.WANTED_ESSENCE:
				int essence = wantedEssence(items, route.mining);
				reserve = wantedCommorb(packing) + remainingSupply(packing, essence, 20,
					essence == ItemID.BLANKRUNE_HIGH ? "unnoted pure essence" : "unnoted rune essence",
					items.ironman ? Action.OBTAIN : Action.BUY,
					"Bring 20 of one essence type. Mine essence through a Rune Mysteries teleport provider");
				break;
			case CheckpointId.WANTED_MINE:
				reserve = wantedCommorb(packing) + lostTribeLight(packing) + 1;
				break;
			case CheckpointId.WANTED_SWAMP:
				reserve = wantedCommorb(packing) + lostTribeLight(packing) + 1;
				if (route.wantedNeedsRope())
					reserve += questItemQuantity(packing, ItemID.ROPE, 1, "rope", "Buy one at a general store");
				instructions.add("Wear a spiny or Slayer helmet for wall beasts if available.");
				break;
			case CheckpointId.WANTED_DAQUARIUS: case CheckpointId.WANTED_KNIGHT: case CheckpointId.WANTED_DEBRIEF:
				reserve = wantedCommorb(packing);
				instructions.add("Bring a weapon and food for a Black Knight.");
				break;
			case CheckpointId.WANTED_SOLUS:
				reserve = wantedCommorb(packing) + 1;
				instructions.add("Bring a weapon and food for Solus. Leave space for his hat.");
				break;
			case CheckpointId.WANTED_HAT:
				reserve = wantedCommorb(packing) + 1;
				break;
			case CheckpointId.WANTED_SAVANT:
				reserve = wantedCommorb(packing);
				break;
			case CheckpointId.WANTED_CANIFIS: case CheckpointId.WANTED_GUILD: case CheckpointId.WANTED_MUSA: case CheckpointId.WANTED_DRAYNOR: case CheckpointId.WANTED_GOBLIN:
			case CheckpointId.WANTED_ARDOUGNE: case CheckpointId.WANTED_TREE: case CheckpointId.WANTED_SHRINE: case CheckpointId.WANTED_ALI: case CheckpointId.WANTED_WIZARDS:
			case CheckpointId.WANTED_BRIMHAVEN: case CheckpointId.WANTED_CASTLE_WARS: case CheckpointId.WANTED_RELLEKKA: case CheckpointId.WANTED_WOOD:
			case CheckpointId.WANTED_TOWER: case CheckpointId.WANTED_YANILLE:
				reserve = wantedCommorb(packing) + 1;
				break;
			case CheckpointId.WANTED_FINISH:
				reserve = questItem(packing, ItemID.WANTED_SOLUS_TROPHY, "Solus’s hat", "Contact Savant about the current assignment");
				break;
			case CheckpointId.DEMON_START:
				reserve = coinBudget(packing, 1, "Aris’s fee", "Bring one coin for Aris") + 3;
				break;
			case CheckpointId.DEMON_ROVIN: case CheckpointId.DEMON_SEWER:
				reserve = 1;
				if (stop == LumbridgeTrip.Stop.DEMON_SEWER)
					instructions.add("If you collected the key before, check your bank or gravestone for it.");
				break;
			case CheckpointId.DEMON_DRAIN:
				if (takeAvailableOne(packing, List.of(ItemID.BUCKET_WATER, ItemID.JUG_WATER, ItemID.BOWL_WATER, ItemID.VIAL_WATER), "water") == 0)
				{
					if (packing.take(ItemID.BUCKET_EMPTY, 1, "bucket") == 0) reserve++;
					instructions.add("Collect an empty bucket upstairs from the palace kitchen and fill it at the sink.");
				}
				break;
			case CheckpointId.DEMON_TRAIBORN:
				int load = DemonSlayerProgress.boneLoad(items);
				reserve = remainingSupply(packing, ItemID.BONES, load, "unnoted bones", items.ironman ? Action.OBTAIN : Action.BUY,
					items.ironman ? "Collect regular bones from goblins south of Draynor Village" : "Buy regular bones or collect them from goblins");
				instructions.add(load == 0 ? "Free at least one slot and bring regular bones in batches."
					: "Traiborn accepts partial deliveries. Ask him how many he still needs if you have already brought bones.");
				break;
			case CheckpointId.DEMON_SWORD:
				if (!route.demonSlayer.silverlightUnlocked)
					for (int key : DemonSlayerProgress.KEYS) packing.take(key, 1, "Silverlight key");
				reserve = route.demonSlayer.hasSword ? 0 : 1;
				break;
			case CheckpointId.DEMON_FIGHT: case CheckpointId.DEMON_BANISH:
				reserve = takeOneOf(packing, List.of(ItemID.SILVERLIGHT), ItemID.SILVERLIGHT, "Silverlight",
					"Ask Sir Prysin for the sword or a replacement", true);
				instructions.add("Use Silverlight against Delrith. Bring armour and food if needed.");
				break;
			case CheckpointId.DEMON_CLAIM:
				reserve = 2;
				break;
			case CheckpointId.DEMON_LAMPS:
				packing.take(ItemID.DEMON_SLAYER_LAMP, Math.min(2, items.carried(ItemID.DEMON_SLAYER_LAMP)
					+ items.banked(ItemID.DEMON_SLAYER_LAMP)), "Demon Slayer combat lamp");
				instructions.add("Select a combat skill for each 1,000 XP lamp.");
				break;
			case CheckpointId.IKOV_START:
				reserve = 1;
				break;
			case CheckpointId.IKOV_BOOTS:
				Action ikovSupply = items.ironman ? Action.OBTAIN : Action.BUY;
				reserve = remainingSupply(packing, ItemID.KNIFE, 1, "knife", ikovSupply, "") + 1;
				var ikovLights = ItemCollections.LIGHT_SOURCES.getItems();
				if (!equipped(items, ikovLights) && takeAvailableOne(packing, ikovLights, "lit light source") == 0)
				{
					reserve += remainingSupply(packing, ItemID.UNLIT_CANDLE, 1, "candle", ikovSupply, "")
						+ remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", ikovSupply, "");
					instructions.add("Light the candle before entering the basement.");
				}
				instructions.add("Bank heavy supplies before tackling the bridge. The roots can be brought later.");
				break;
			case CheckpointId.IKOV_LIGHTEN: case CheckpointId.IKOV_BRIDGE:
				reserve = ikovLucienPendant(packing);
				if (route.ikov.hasBoots)
					takeOneOf(packing, List.of(ItemID.IKOV_BOOTSOFLIGHTNESS), ItemID.IKOV_BOOTSOFLIGHTNESS,
						"Boots of Lightness", "Collect another pair from the west basement", true);
				if (stop == LumbridgeTrip.Stop.IKOV_BRIDGE) reserve++;
				instructions.add("Equip weight-reducing gear and check that your displayed weight is −1 kg or less.");
				break;
			case CheckpointId.IKOV_LEVER:
				reserve = ikovLucienPendant(packing);
				packing.take(ItemID.IKOV_LEVER, 1, "loose lever");
				break;
			case CheckpointId.IKOV_ARROWS: case CheckpointId.IKOV_DISARM: case CheckpointId.IKOV_PULL_TRAP: case CheckpointId.IKOV_LESARKUS:
				reserve = ikovLucienPendant(packing);
				if (!equipped(items, List.of(ItemID.ICE_ARROW)))
					packing.takeStack(ItemID.ICE_ARROW, Math.max(1, route.ikov.arrowTarget()), "ice arrows");
				if (stop == LumbridgeTrip.Stop.IKOV_ARROWS && route.ikov.arrows == 0) reserve++;
				if (stop == LumbridgeTrip.Stop.IKOV_LESARKUS || stop == LumbridgeTrip.Stop.IKOV_ARROWS)
				{
					if (route.ikov.thrown)
					{
						int worn = Snapshot.available(items.equipment, route.ikov.weapon);
						reserve += remainingStackSupply(packing, route.ikov.weapon,
							Math.max(0, IkovProgress.THROWN_AMMO_TARGET - worn), "thrown weapon ammunition",
							items.ironman ? Action.OBTAIN : Action.BUY, "");
						instructions.add("Equip at least one ice arrow with your thrown weapon. Size your ammunition stack for your combat level.");
					}
					else
					{
						takeOneOf(packing, List.of(route.ikov.weapon), ItemID.YEW_SHORTBOW,
							"bow that fires ice arrows", "Bring a usable yew bow or better", true);
						instructions.add("Equip ice arrows and take a spare supply if using a bow.");
					}
					instructions.add("Choose food and protection appropriate to Lesarkus and the local monsters.");
				}
				break;
			case CheckpointId.IKOV_WINELDA:
				reserve = ikovLucienPendant(packing)
					+ remainingSupply(packing, ItemID.LIMPWURT_ROOT, 20, "unnoted limpwurt roots",
						items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.IKOV_KEY: case CheckpointId.IKOV_WALL: case CheckpointId.IKOV_PENDANT:
				if (packing.take(ItemID.IKOV_SHINYKEY, 1, "shiny key") == 0)
					reserve = stop == LumbridgeTrip.Stop.IKOV_KEY ? 1 : ikovLucienPendant(packing);
				break;
			case CheckpointId.IKOV_CHOICE:
				packing.take(ItemID.IKOV_SHINYKEY, 1, "shiny key");
				reserve = 1;
				instructions.add("The choice persists. The Guardians offer an Armadyl pendant. Helping Lucien requires taking the staff.");
				break;
			case CheckpointId.IKOV_FINISH:
				if (route.ikov.hasStaff)
					packing.take(ItemID.IKOV_STAFFOFARMARDYL, 1, "Staff of Armadyl");
				else
					reserve = takeOneOf(packing, List.of(ItemID.IKOV_PENDANTOFARMARDYL), ItemID.IKOV_PENDANTOFARMARDYL,
						"Armadyl pendant", "Ask a Guardian of Armadyl for a replacement", true);
				break;
			case CheckpointId.GOT_ACTIVATE:
				reserve = questItem(packing, ItemID.RING_OF_CHAROS, "Ring of Charos", "Pickpocket Dr Fenkenstrain for a replacement");
				break;
			case CheckpointId.GOT_ELSTAN: case CheckpointId.GOT_LYRA: case CheckpointId.GOT_KRAGEN: case CheckpointId.GOT_DANTAERA: case CheckpointId.GOT_ALTHRIC: case CheckpointId.GOT_BERNALD:
				reserve = gardenRing(packing);
				instructions.add("Equip the activated ring and choose the charm responses.");
				break;
			case CheckpointId.GOT_MARIGOLD: case CheckpointId.GOT_ONIONS: case CheckpointId.GOT_CABBAGES:
				reserve = gardenTools(packing, route.garden, true);
				int fieldSeed = stop == LumbridgeTrip.Stop.GOT_MARIGOLD ? ItemID.MARIGOLD_SEED
					: stop == LumbridgeTrip.Stop.GOT_ONIONS ? ItemID.ONION_SEED : ItemID.CABBAGE_SEED;
				int fieldCount = stop == LumbridgeTrip.Stop.GOT_MARIGOLD ? 1 : 3;
				reserve += remainingStackSupply(packing, fieldSeed, fieldCount, "crop seeds", Action.BUY,
					"Buy seeds from Olivia in Draynor Village or use seeds already owned");
				packing.take(ItemID.BUCKET_COMPOST, 1, "optional compost");
				break;
			case CheckpointId.GOT_CURE_MARIGOLD: case CheckpointId.GOT_CURE_ONIONS: case CheckpointId.GOT_CURE_CABBAGES: case CheckpointId.GOT_FIRST_CURE:
				reserve = questItemQuantity(packing, ItemID.PLANT_CURE, 1, "plant cure", "Buy from a farming shop");
				break;
			case CheckpointId.GOT_PICK_MARIGOLD:
				reserve = takeSpade(packing) + 1;
				break;
			case CheckpointId.GOT_DELPHINIUMS:
				if (route.garden.needsMarigold())
					reserve = questItemQuantity(packing, ItemID.MARIGOLD, 1, "marigold", "Harvest your mature marigold near Elstan");
				reserve++;
				break;
			case CheckpointId.GOT_ORCHIDS:
				reserve = 2;
				break;
			case CheckpointId.GOT_SNOWDROPS: case CheckpointId.GOT_VINE_SEEDS: case CheckpointId.GOT_TROLLEY: case CheckpointId.GOT_KING_PLACE: case CheckpointId.GOT_SARA_PLACE:
				reserve = 1;
				break;
			case CheckpointId.GOT_SHOOT:
				reserve = takeOneOf(packing, List.of(ItemID.SECATEURS, ItemID.FAIRY_ENCHANTED_SECATEURS), ItemID.SECATEURS,
					"secateurs", "Buy secateurs at a farming shop", true) + 1;
				break;
			case CheckpointId.GOT_POT:
				reserve = questItem(packing, ItemID.GARDEN_WHITE_TREE_SHOOT, "white tree cutting", "Use secateurs on the Ice Mountain tree")
					+ questItemQuantity(packing, ItemID.PLANTPOT_COMPOST, 1, "filled plant pot", "Buy from Vanessa in Catherby")
					+ questItemQuantity(packing, ItemID.GARDENING_TROWEL, 1, "gardening trowel", "Buy from a farming shop");
				break;
			case CheckpointId.GOT_WATER:
				reserve = questItem(packing, ItemID.GARDEN_WHITE_TREE_PLANTPOT_SHOOT, "potted white tree cutting", "Put the cutting in a filled plant pot")
					+ takeOneOf(packing, ItemCollections.WATERING_CANS.getItems(), ItemID.WATERING_CAN_1, "watering can with water",
					"Fill a watering can at a water source", false);
				break;
			case CheckpointId.GOT_WELL:
				reserve = questItem(packing, ItemID.RING_OF_CHAROS_UNLOCKED, "Ring of Charos(a)", "Activate the ring with the Wise Old Man");
				break;
			case CheckpointId.GOT_ROSES:
				for (var plot : List.of(GardenProgress.Plot.PINK_ROSE, GardenProgress.Plot.RED_ROSE, GardenProgress.Plot.WHITE_ROSE))
					if (!route.garden.planted(plot) && packing.takeStack(plot.seed, plot.quantity, "rose seeds") == 0) reserve++;
				instructions.add("Remove the Ring of Charos if you are wearing it before taking the rose seeds.");
				break;
			case CheckpointId.GOT_FISH:
				reserve = takeOneOf(packing, List.of(ItemID.FISHING_ROD, ItemID.FLY_FISHING_ROD), ItemID.FISHING_ROD,
					"fishing rod", "Buy a regular or fly fishing rod from a fishing shop", false) + 1;
				break;
			case CheckpointId.GOT_MIX_CURE:
				reserve = questItemQuantity(packing, ItemID.PLANT_CURE, 1, "plant cure", "Buy from a farming shop");
				if (packing.take(ItemID.RUNE_DUST, 1, "rune dust") == 0)
				{
					reserve += questItemQuantity(packing, ItemID.PESTLE_AND_MORTAR, 1, "pestle and mortar", "Buy from a herblore shop");
					if (packing.take(ItemID.RUNE_SHARDS, 1, "rune shards") == 0)
						reserve += dragonTwoHammer(packing) + takeOneOf(packing, List.of(ItemID.BLANKRUNE, ItemID.BLANKRUNE_HIGH),
							ItemID.BLANKRUNE, "rune or pure essence", "Mine essence from the Rune Essence Mine", false);
				}
				break;
			case CheckpointId.GOT_VINE_CURE:
				reserve = questItem(packing, ItemID.PLANT_CURE_STRONG, "strengthened plant cure", "Mix rune dust with ordinary plant cure");
				break;
			case CheckpointId.GOT_TREE:
				reserve = gardenTools(packing, route.garden, false)
					+ questItem(packing, ItemID.GARDEN_WHITE_TREE_PLANTPOT_SAPLING, "white tree sapling", "Let the watered cutting grow into a sapling");
				break;
			case CheckpointId.GOT_PLANT:
				reserve = gardenTools(packing, route.garden, true);
				for (GardenProgress.Plot plot : GardenProgress.Plot.values())
				{
					if (plot == GardenProgress.Plot.TREE || route.garden.planted(plot)) continue;
					reserve += remainingStackSupply(packing, plot.seed, plot.quantity, gardenSeedName(plot), Action.OBTAIN,
						"Ask the relevant gardener for replacement seeds");
				}
				int pots = (route.garden.needsCompost(GardenProgress.Plot.PINK_ORCHID) ? 1 : 0)
					+ (route.garden.needsCompost(GardenProgress.Plot.YELLOW_ORCHID) ? 1 : 0);
				for (int compost : List.of(ItemID.BUCKET_COMPOST, ItemID.BUCKET_SUPERCOMPOST, ItemID.BUCKET_ULTRACOMPOST))
					pots -= packing.take(compost, pots, "unnoted compost buckets");
				if (pots > 0)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.BUCKET_COMPOST, pots, "unnoted compost buckets",
						"Use ordinary compost, supercompost or ultracompost from buckets"));
					reserve += pots;
				}
				break;
			case CheckpointId.GOT_KING_LOAD: case CheckpointId.GOT_SARA_LOAD:
				reserve = questItem(packing, ItemID.GARDEN_TROLLEY_OBJ, "trolley", "Ask Ellamaria for another trolley");
				break;
			case CheckpointId.GOT_REPLACE_RING:
				reserve = 1;
				instructions.add(route.garden.movedDoctor ? "Pickpocket Dr Fenkenstrain in the Harmony Island windmill basement at Thieving 25."
					: "Pickpocket Dr Fenkenstrain on the upper floor of his castle at Thieving 25.");
				break;
			case CheckpointId.GOT_FINISH:
				reserve = gardenRing(packing) + 4;
				break;
			case CheckpointId.TOG_START:
				reserve = lostTribeLight(packing) + tearsRope(packing, route.tears);
				break;
			case CheckpointId.TOG_LENS: case CheckpointId.WGS_LANTERN_SAPPHIRE:
				int frame = (stop == LumbridgeTrip.Stop.TOG_LENS ? route.tears : route.guthix.lantern).frameItem();
				Action lanternSupply = items.ironman ? Action.OBTAIN : Action.BUY;
				reserve = remainingSupply(packing, ItemID.SAPPHIRE, 1, "cut sapphire", lanternSupply, "")
					+ remainingSupply(packing, frame, 1, "bullseye lantern or frame", lanternSupply, "");
				if (frame != ItemID.BULLSEYE_LANTERN_NOLENS) reserve++;
				if (frame == ItemID.BULLSEYE_LANTERN_LIT)
					instructions.add("Extinguish the bullseye lantern on the surface before changing its lens.");
				break;
			case CheckpointId.TOG_OIL: case CheckpointId.WGS_LANTERN_OIL:
				reserve = questItem(packing, ItemID.TOG_SAPPHIRE_LANTERN_EMPTY, "empty sapphire lantern",
					"Use a cut sapphire on an unfinished or empty bullseye lantern")
					+ remainingSupply(packing, ItemID.SWAMP_TAR, 1, "swamp tar", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.TOG_LIGHT: case CheckpointId.WGS_LANTERN_LIGHT:
				reserve = questItem(packing, ItemID.TOG_SAPPHIRE_LANTERN_UNLIT, "fuelled sapphire lantern",
					"Add lamp oil to the empty sapphire lantern")
					+ remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.TOG_CROSS:
				reserve = questItem(packing, ItemID.TOG_SAPPHIRE_LANTERN_LIT, "lit sapphire lantern",
					"Light a fuelled sapphire lantern at Firemaking 49")
					+ tearsRope(packing, route.tears) + takePickaxe(packing, route.mining) + tearsChisel(packing) + 1;
				break;
			case CheckpointId.TOG_MINE:
				reserve = lostTribeLight(packing) + takePickaxe(packing, route.mining) + tearsChisel(packing) + 1;
				break;
			case CheckpointId.TOG_CARVE:
				reserve = tearsChisel(packing) + questItem(packing, ItemID.TOG_STONE, "magic stone", "Mine the rocks across the Chasm of Tears");
				break;
			case CheckpointId.TOG_FINISH:
				reserve = lostTribeLight(packing) + tearsRope(packing, route.tears)
					+ questItem(packing, ItemID.TOG_BOWL, "stone bowl", "Carve the magic stone with a chisel");
				break;
			case CheckpointId.DORG_START:
				reserve = lostTribeLight(packing);
				break;
			case CheckpointId.DORG_ROBES: case CheckpointId.DORG_BUY: case CheckpointId.DORG_ZANIK:
				if (progress <= 2)
				{
					reserve = dorgeshuunDisguise(packing, route.dorgeshuun, 2);
					instructions.add("Carry both complete sets unnoted. Unequip any H.A.M. pieces before speaking to Zanik.");
				}
				else if (stop != LumbridgeTrip.Stop.DORG_ZANIK)
					reserve = dorgeshuunDisguise(packing, route.dorgeshuun, 1);
				break;
			case CheckpointId.DORG_HAM: case CheckpointId.DORG_DEACON: case CheckpointId.DORG_STORE:
				reserve = dorgeshuunDisguise(packing, route.dorgeshuun, 1);
				packing.take(ItemID.LOCKPICK, 1, "lockpick");
				break;
			case CheckpointId.DORG_BODY:
				reserve = 1;
				packing.take(ItemID.LOCKPICK, 1, "lockpick");
				break;
			case CheckpointId.DORG_RUBBLE: case CheckpointId.DORG_JUNA:
				reserve = lostTribeLight(packing) + questItem(packing, ItemID.DTTD_DEAD_ZANIK, "Zanik",
					"Recover Zanik just outside the H.A.M. hideout");
				if (stop == LumbridgeTrip.Stop.DORG_RUBBLE)
					reserve += takePickaxe(packing, route.mining);
				if (route.dorgeshuun.necklaceRoute)
				{
					takeOneOf(packing, ItemCollections.GAMES_NECKLACES.getItems(), ItemID.NECKLACE_OF_MINIGAMES_8,
						"games necklace", "Use the Tears of Guthix destination on a charged games necklace", true);
					instructions.add("A charged games necklace can take you directly to the Chasm of Tears.");
				}
				break;
			case CheckpointId.DORG_TEARS:
				reserve = lostTribeLight(packing);
				packing.take(ItemID.DTTD_DEAD_ZANIK, 1, "Zanik");
				if (!route.dorgeshuun.collectingTears) reserve += route.dorgeshuun.handsOccupied;
				instructions.add("Unequip your weapon and shield before asking Juna to start. Collect from the blue streams.");
				break;
			case CheckpointId.DORG_CRATE: case CheckpointId.DORG_MILL:
				reserve = dorgeshuunDisguise(packing, route.dorgeshuun, 1);
				if (stop == LumbridgeTrip.Stop.DORG_CRATE) reserve++;
				else reserve += questItem(packing, ItemID.DTTD_ZANIK_CRATE, "crate with Zanik",
					"Search an empty crate south of the watermill while Zanik is following you");
				instructions.add("Bring melee or magic combat gear and food for the mill. Keep your disguise equipped until you enter.");
				break;
			case CheckpointId.DORG_MILL_GUARDS: case CheckpointId.DORG_SIGMUND:
				instructions.add("Use melee or magic. Let Zanik draw Sigmund’s protection prayer before attacking him.");
				break;
			case CheckpointId.DORG_FINISH:
				if (!equipped(items, ItemCollections.LIGHT_SOURCES.getItems())
					&& takeAvailableOne(packing, ItemCollections.LIGHT_SOURCES.getItems(), "lit light source") == 0)
					reserve++;
				break;
			case CheckpointId.FEN_BRAIN:
				reserve = coinBudget(packing, 50, "pickled brain payment", "Bring 50 coins to Roavar at the Canifis pub")
					+ 1;
				break;
			case CheckpointId.FEN_STAR:
				if (packing.take(ItemID.FENK_OBSIDIAN_AMULET, 1, "obsidian amulet") == 0) reserve++;
				if (packing.take(ItemID.FENK_MARBLE_AMULET, 1, "marble amulet") == 0) reserve++;
				break;
			case CheckpointId.FEN_MEMORIAL:
				reserve = questItem(packing, ItemID.FENK_STAR_AMULET, "star amulet", "Combine the amulet pieces from the castle bookcases");
				break;
			case CheckpointId.FEN_GARDENER:
				reserve = fenkenstrainGhostspeak(packing);
				break;
			case CheckpointId.FEN_HEAD:
				packing.take(ItemID.FENK_BRAIN, 1, "pickled brain");
				if (packing.take(ItemID.FENK_HEAD_EMPTY, 1, "gardener’s head") == 0)
					reserve = questItemQuantity(packing, ItemID.SPADE, 1, "spade", "Buy one at a general store") + 1;
				break;
			case CheckpointId.FEN_EXPERIMENT:
				packing.take(ItemID.FENK_HEAD_FULL, 1, "prepared head");
				reserve++;
				instructions.add("Bring equipment and food for a level 51 Experiment. Pick up its cavern key.");
				break;
			case CheckpointId.FEN_GRAVES:
				reserve = questItemQuantity(packing, ItemID.SPADE, 1, "spade", "Buy one at a general store");
				packing.take(ItemID.FENK_MAUSOLEUM_KEY, 1, "cavern key");
				packing.take(ItemID.FENK_HEAD_FULL, 1, "prepared head");
				for (int part : List.of(ItemID.FENK_TORSO, ItemID.FENK_ARMS, ItemID.FENK_LEGS))
					if (!route.fenkenstrain.given(part) && packing.take(part, 1, "body part") == 0) reserve++;
				break;
			case CheckpointId.FEN_BODY:
				for (int part : List.of(ItemID.FENK_HEAD_FULL, ItemID.FENK_TORSO, ItemID.FENK_ARMS, ItemID.FENK_LEGS))
					if (!route.fenkenstrain.given(part)) packing.take(part, 1, "body part");
				break;
			case CheckpointId.FEN_SEW:
				if (route.fenkenstrain.needleNeeded)
					reserve = questItemQuantity(packing, ItemID.NEEDLE, 1, "needle", "Buy a regular needle from a crafting shop");
				reserve += remainingStackSupply(packing, ItemID.THREAD, route.fenkenstrain.threadNeeded, "thread", Action.BUY,
					"Buy thread at Canifis General Store");
				break;
			case CheckpointId.FEN_SHED:
				int extensions = 3 - route.fenkenstrain.brushLength;
				if (!route.fenkenstrain.shedOpen && packing.take(ItemID.FENK_SHED_KEY, 1, "shed key") == 0)
					reserve = fenkenstrainGhostspeak(packing) + 1;
				if (takeAvailableOne(packing, List.of(ItemID.FENK_BRUSH2, ItemID.FENK_BRUSH1, ItemID.FENK_BRUSH0), "garden brush") == 0)
					reserve++;
				reserve += questItemQuantity(packing, ItemID.BRONZECRAFTWIRE, extensions, "bronze wire", "Smith bronze bars into wire on an anvil at Smithing 4");
				reserve += extensions - packing.take(ItemID.FENK_CANE, extensions, "garden cane");
				break;
			case CheckpointId.FEN_MOULD:
				reserve = questItem(packing, ItemID.FENK_BRUSH3, "extended brush", "Use three garden canes and three bronze wire on the brush") + 1;
				break;
			case CheckpointId.FEN_CAST:
				reserve = questItem(packing, ItemID.FENK_LIGHTNING_MOULD, "conductor mould", "Sweep the castle’s upstairs fireplace")
					+ questItemQuantity(packing, ItemID.SILVER_BAR, 1, "silver bar", "Smelt silver ore at a furnace with Smithing 20");
				break;
			case CheckpointId.FEN_REPAIR:
				reserve = questItem(packing, ItemID.FENK_CONDUCTOR, "lightning rod", "Cast it at a furnace with a silver bar and the conductor mould");
				break;
			case CheckpointId.FEN_REPORT: case CheckpointId.FEN_FINISH:
				reserve = 1;
				break;
			case CheckpointId.FEN_CREATURE:
				if (!route.fenkenstrain.towerOpen)
					reserve = questItem(packing, ItemID.FENK_TOWER_KEY, "tower key", "Ask Dr Fenkenstrain about the repaired conductor");
				break;
			case CheckpointId.TRIBE_RUBBLE:
				reserve = takePickaxe(packing, route.mining) + lostTribeLight(packing) + 1;
				break;
			case CheckpointId.TRIBE_BROOCH:
				reserve = lostTribeLight(packing) + 1;
				break;
			case CheckpointId.TRIBE_BROOCH_DUKE:
				reserve = questItem(packing, ItemID.LOST_TRIBE_BROOCH, "goblin brooch", "Pick it up just inside the Lumbridge cellar tunnel");
				break;
			case CheckpointId.TRIBE_BOOK: case CheckpointId.TRIBE_KEY: case CheckpointId.TRIBE_HAM:
				reserve = 1;
				if (stop == LumbridgeTrip.Stop.TRIBE_HAM)
					packing.take(ItemID.LOCKPICK, 1, "lockpick");
				break;
			case CheckpointId.TRIBE_READ:
				reserve = questItem(packing, ItemID.LOST_TRIBE_BOOK, "goblin symbol book", "Search the north-west bookcase in Varrock Palace");
				break;
			case CheckpointId.TRIBE_MISTAG:
				reserve = lostTribeLight(packing);
				instructions.add("Follow the marked path to avoid cave traps.");
				break;
			case CheckpointId.TRIBE_CHEST:
				reserve = questItem(packing, ItemID.LOST_TRIBE_CHEST_KEY, "chest key", "Pickpocket Sigmund in Lumbridge Castle");
				reserve += 3;
				break;
			case CheckpointId.TRIBE_TREATY:
				reserve = progress >= 10 ? 1
					: questItem(packing, ItemID.LOST_TRIBE_SILVERWARE, "silverware", "Search the crates at the H.A.M. hideout entrance");
				break;
			case CheckpointId.TRIBE_FINISH:
				reserve = lostTribeLight(packing) + questItem(packing, ItemID.LOST_TRIBE_TREATY, "peace treaty", "Ask Duke Horacio for a replacement") + 1;
				break;
			case CheckpointId.D2_MUSA: case CheckpointId.D2_CRANDOR: case CheckpointId.D2_MINE:
				reserve = takePickaxe(packing, route.mining);
				instructions.add("Bring combat gear and food for the laboratory.");
				break;
			case CheckpointId.D2_SPAWN:
				instructions.add("Use your combat supplies to defeat the Spawn and continue the mural investigation.");
				break;
			case CheckpointId.D2_CHEST_ONE: case CheckpointId.D2_CHEST_TWO: case CheckpointId.D2_FUNGI: case CheckpointId.D2_BRIAR: case CheckpointId.D2_MUSHTREE:
				reserve = route.dragonTwo.mapMissing(stop);
				instructions.add("Give Dallas a partial batch if you need to free inventory slots.");
				break;
			case CheckpointId.D2_MAP_HAND:
				for (int piece : route.dragonTwo.mapHandInItems()) packing.take(piece, 1, "Fossil Island map piece");
				break;
			case CheckpointId.D2_ROWBOAT:
				var purchase = items.ironman ? Action.OBTAIN : Action.BUY;
				reserve = dragonTwoHammer(packing)
					+ takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "", true)
					+ remainingSupply(packing, ItemID.PLANK_OAK, 8, "oak planks", purchase, "")
					+ remainingStackSupply(packing, ItemID.SWAMPPASTE, 10, "swamp paste", Action.BUY, "");
				int nails = ItemCollections.NAILS.getItems().stream()
					.max(java.util.Comparator.comparingInt(id -> items.carried(id) + items.banked(id)))
					.orElse(ItemID.NAILS_IRON);
				int stock = items.carried(nails) + items.banked(nails);
				int nailTarget = Math.max(12, Math.min(stock, 16));
				if (stock == 0) nails = ItemID.NAILS_IRON;
				reserve += remainingStackSupply(packing, nails, nailTarget, "matching nails", purchase, "");
				instructions.add("Bring at least twelve matching nails. Pack spare nails in case any bend.");
				break;
			case CheckpointId.D2_BOB:
				reserve = takeOneOf(packing, List.of(ItemID.TWOCATS_AMULETOFCATSPEAK), ItemID.TWOCATS_AMULETOFCATSPEAK,
					"catspeak amulet (e)", "", true);
				break;
			case CheckpointId.D2_ONEIRO:
				reserve = route.dragonTwo.eliteFremennik ? 1 : lunarSeal(packing) + 1;
				break;
			case CheckpointId.D2_HERB:
				packing.take(ItemID.EADGAR_TROLL_STOREROOM_KEY, 1, "storeroom key");
				reserve = 1;
				instructions.add("Wear climbing boots for the route from Burthorpe if you cannot teleport to Trollheim.");
				break;
			case CheckpointId.D2_DREAM_POTION:
				reserve = dreamPotion(packing, route.dragonTwo::has);
				if (!route.dragonTwo.eliteFremennik) reserve += lunarSeal(packing);
				break;
			case CheckpointId.D2_DREAM_ENTER:
				if (!route.dragonTwo.eliteFremennik) reserve += lunarSeal(packing);
				if (!route.dragonTwo.brazierLit)
					reserve += questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
				packing.take(ItemID.DREAM_VIAL_FULL, 1, "dream potion");
				instructions.add("Bring melee gear and food for Robert. Use cover when he shouts.");
				break;
			case CheckpointId.D2_ROBERT:
				if (!route.dragonTwo.inDream && !route.dragonTwo.eliteFremennik) reserve += lunarSeal(packing);
				break;
			case CheckpointId.D2_CRYPT:
				reserve = dungeonLight(packing, "Buy a candle near the Lumbridge Swamp cave entrance, then light it before entering the Shayzien crypt") + 1;
				break;
			case CheckpointId.D2_RELDO:
				packing.take(ItemID.DS2_TRISTAN_BOOK, 1, "Varrock census records");
				break;
			case CheckpointId.D2_SARAH:
				reserve = takeOneOf(packing, ItemCollections.GHOSTSPEAK.getItems(), ItemID.AMULET_OF_GHOSTSPEAK,
					"Ghostspeak amulet or Morytania legs 2–4", "Ask Father Urhney in Lumbridge Swamp for a replacement amulet", true);
				break;
			case CheckpointId.D2_AVA:
				if (route.dragonTwo.mory < 46 && packing.take(ItemID.DS2_ORB_INERT, 1, "inert locator orb") == 0)
				{
					var missingOrbMaterial = items.ironman ? Action.OBTAIN : Action.BUY;
					reserve = remainingSupply(packing, ItemID.DRAGONSTONE, 1, "cut dragonstone", missingOrbMaterial, "")
						+ remainingSupply(packing, ItemID.MOLTEN_GLASS, 2, "molten glass", missingOrbMaterial, "")
						+ remainingSupply(packing, ItemID.GLASSBLOWINGPIPE, 1, "glassblowing pipe", Action.BUY, "");
				}
				break;
			case CheckpointId.D2_SWAMP:
				reserve = questItem(packing, ItemID.DS2_ORB, "locator orb", "Ask Ava to replace a lost orb")
					+ questItem(packing, ItemID.SPADE, "spade", "Buy from a general store") + 1;
				break;
			case CheckpointId.D2_TORFINN: case CheckpointId.D2_VORKATH:
				reserve = dragonTwoShield(packing);
				instructions.add("Bring healing, an antifire plan, and runes for Crumble Undead or a compatible staff charged with the spell.");
				if (!route.dragonTwo.standard) instructions.add("Switch to the standard spellbook to cast Crumble Undead.");
				break;
			case CheckpointId.D2_UNGAEL_KEY:
				reserve = 2;
				instructions.add("Keep enough run energy for the timed route from the lever to the east room.");
				break;
			case CheckpointId.D2_JUNGLE:
				reserve = 1;
				if (route.dragonTwo.agility < 79)
					reserve += takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "axe", "Bring an axe to clear the jungle", true)
						+ takeOneOf(packing, ItemCollections.MACHETE.getItems(), ItemID.MACHETTE, "machete", "Buy from Jiminua on Karamja", true);
				instructions.add("Bring healing and prayer restoration for the maze. Turn auto-retaliate off before entering.");
				break;
			case CheckpointId.D2_OTTO:
				reserve = takeOneOf(packing, ItemCollections.BOWS.getItems(), ItemID.SHORTBOW, "strung bow", "Buy a shortbow from an archery shop", true)
					+ questItem(packing, ItemID.OAK_LOGS, "oak logs", "Chop an oak or withdraw one set of logs");
				break;
			case CheckpointId.D2_FORGE_LIGHT:
				reserve = questItem(packing, ItemID.ANCIENT_CAVERN_KEY, "ancient key", "Recover it from the chest beneath Ungael")
					+ takeRunes(packing, ItemID.BLOODRUNE, route.dragonTwo.headsUnlit, "blood runes");
				if (!equipped(items, ItemCollections.FIRE_STAFF.getItems()))
					reserve += takeRunes(packing, ItemID.FIRERUNE, 7 * route.dragonTwo.headsUnlit, "fire runes");
				if (!equipped(items, ItemCollections.AIR_STAFF.getItems()))
					reserve += takeRunes(packing, ItemID.AIRRUNE, 5 * route.dragonTwo.headsUnlit, "air runes");
				if (!route.dragonTwo.standard) instructions.add("Switch to the standard spellbook before entering the cavern.");
				instructions.add("The pack budgets one Fire Wave per unlit head. Bring dragonfire protection for the cavern.");
				break;
			case CheckpointId.D2_FORGE:
				reserve = dragonTwoHammer(packing)
					+ questItem(packing, ItemID.DRAGONKIN_KEY_ZEAH, "Shayzien key piece", "Recover it from Camorra’s tomb")
					+ questItem(packing, ItemID.DRAGONKIN_KEY_MORY, "Mort Myre key piece", "Locate the burial with Ava’s orb")
					+ questItem(packing, ItemID.DRAGONKIN_KEY_FREM, "Ungael key piece", "Recover it from the laboratory chest")
					+ questItem(packing, ItemID.DRAGONKIN_KEY_KARAM, "Kharazi key piece", "Recover it from the maze plinth");
				break;
			case CheckpointId.D2_VAULT:
				if (route.dragonTwo.stage < 140)
					reserve = questItem(packing, ItemID.DRAGONKIN_KEY, "dragon key", "Forge the four pieces in the Ancient Cavern");
				break;
			case CheckpointId.D2_FLEET:
				reserve = dragonTwoShield(packing) + 4;
				instructions.add("Leave four slots free for ship-repair supplies. Bring healing, prayer restoration and dragonfire protection.");
				break;
			case CheckpointId.D2_WAVES: case CheckpointId.D2_GALVEK:
				instructions.add("Avoid the targeted fireballs. Restock before retrying if you run out of protection or food.");
				break;
			case CheckpointId.DM_SEAL:
				reserve = 1;
				instructions.add("If you are still in the mine, leave via the crawlspace and climb up the ladder before returning to Rellekka.");
				break;
			case CheckpointId.DM_START: case CheckpointId.DM_FEED20: case CheckpointId.DM_FEED40: case CheckpointId.DM_FEED70:
				reserve = lunarSeal(packing) + DreamMentorFood.pack(packing, route.dream.foodBeforeEquipment(),
					route.dream.health == 0, instructions);
				break;
			case CheckpointId.DM_JACK:
				reserve = lunarSeal(packing) + DreamMentorFood.pack(packing, route.dream.foodAfterEquipment(), false, instructions);
				if (packing.take(ItemID.DREAM_CHEST, 1, "Cyrisus’s equipment chest") == 0) reserve++;
				break;
			case CheckpointId.DM_GIVE:
				reserve = lunarSeal(packing) + DreamMentorFood.pack(packing, route.dream.foodAfterEquipment(), false, instructions)
					+ questItem(packing, ItemID.DREAM_CHEST, "Cyrisus’s equipment chest", "Ask Birds-Eye Jack after selecting Cyrisus’s gear");
				break;
			case CheckpointId.DM_FEED100:
				reserve = lunarSeal(packing) + DreamMentorFood.pack(packing, route.dream.foodAfterEquipment(), false, instructions);
				break;
			case CheckpointId.DM_ONEIRO:
				reserve = lunarSeal(packing) + 1;
				break;
			case CheckpointId.DM_GOUTWEED:
				reserve = 1;
				packing.take(ItemID.EADGAR_TROLL_STOREROOM_KEY, 1, "Troll Stronghold storeroom key");
				instructions.add("Use the kitchen drawers to replace the key if needed. Avoid the guards in the storeroom.");
				break;
			case CheckpointId.DM_WATER:
				reserve = lunarSeal(packing) + questItem(packing, ItemID.DREAM_VIAL_EMPTY, "dream vial", "Ask the Oneiromancer");
				break;
			case CheckpointId.DM_POTION:
				reserve = dreamPotion(packing, route.dream::has);
				break;
			case CheckpointId.DM_ENTER:
				reserve = lunarSeal(packing);
				if (!route.dream.encounterUnlocked)
					reserve += questItem(packing, ItemID.DREAM_VIAL_FULL, "dream potion", "Mix goutweed and ground astral rune in the dream vial");
				if (!route.dream.brazierLit)
					reserve += questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
			// The same equipment and exit constraints apply before entry and during the fight.
			case CheckpointId.DM_FIGHT:
				instructions.add("Use combat equipment, healing food and potions you can sustain for four bosses. Prayer is unavailable.");
				instructions.add("Use the lectern to leave the arena. Ordinary teleports are unavailable.");
				if (route.dream.hardcore) instructions.add("A death in Cyrisus’s dream can cost Hardcore status.");
				break;
			case CheckpointId.DM_FINISH:
				reserve = lunarSeal(packing) + 1;
				break;
			case CheckpointId.DM_RECLAIM:
				reserve = lunarSeal(packing) + 1;
				instructions.add("Check for a banked lamp before asking for a replacement.");
				break;
			case CheckpointId.DM_LAMP:
				reserve = questItem(packing, ItemID.DREAM_LANTERN, "dreamy lamp", "Ask the Oneiromancer if you lost the unspent lamp");
				break;
			case CheckpointId.LD_SEAL:
				reserve = 1;
				instructions.add("If you are on Lunar Isle without a seal, a Moon Clan citizen can send you back to Rellekka.");
				break;
			case CheckpointId.LD_BOARD:
				reserve = lunarSeal(packing) + questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
				takeAvailableOne(packing, LunarProgress.OILED_LAMPS, "fuelled lantern");
				instructions.add("A fuelled bullseye lantern avoids a trip to the oil still. The cabin boy and the ship’s tar barrel supply the other route.");
				break;
			case CheckpointId.LD_CABIN:
				reserve = 2;
				takeAvailableOne(packing, LunarProgress.EMPTY_LAMPS, "lantern frame");
				instructions.add("If you already have an empty lantern frame in your bank, withdraw it before speaking to the cabin boy.");
				break;
			case CheckpointId.LD_TAR:
				reserve = 1;
				break;
			case CheckpointId.LD_OIL:
				if (!route.lunar.oilReady)
					reserve = questItem(packing, ItemID.SWAMP_TAR, "swamp tar", "Take some from the ship’s tar barrel");
				if (packing.take(ItemID.BULLSEYE_LANTERN_EMPTY_LUNAR_QUEST, 1, "empty emerald lantern") == 0)
					reserve += takeOneOf(packing, LunarProgress.EMPTY_LAMPS, ItemID.BULLSEYE_LANTERN_NOLENS, "empty lantern or frame",
						"Collect the empty bullseye lantern frame from the cabin boy", false)
						+ questItem(packing, ItemID.BULLSEYE_LANTERN_LENS_LUNAR_QUEST, "emerald lens", "Ask the cabin boy");
				break;
			case CheckpointId.LD_LANTERN:
				reserve = questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
				if (packing.take(ItemID.BULLSEYE_LANTERN_UNLIT_LUNAR_QUEST, 1, "fuelled emerald lantern") == 0)
					reserve += takeOneOf(packing, List.of(ItemID.BULLSEYE_LANTERN_UNLIT, ItemID.BULLSEYE_LANTERN_LIT),
						ItemID.BULLSEYE_LANTERN_UNLIT, "fuelled bullseye lantern", "Bring a fuelled bullseye lantern", false)
						+ questItem(packing, ItemID.BULLSEYE_LANTERN_LENS_LUNAR_QUEST, "emerald lens", "Ask the cabin boy");
				break;
			case CheckpointId.LD_CANNON: case CheckpointId.LD_CHART: case CheckpointId.LD_CHEST: case CheckpointId.LD_PILLAR: case CheckpointId.LD_CRATE:
				reserve = questItem(packing, ItemID.BULLSEYE_LANTERN_LIT_LUNAR_QUEST, "lit emerald lantern", "Fuel and light the quest lantern");
				break;
			case CheckpointId.LD_SAIL: case CheckpointId.LD_TOWN: case CheckpointId.LD_ONEIRO: case CheckpointId.LD_METEORA: case CheckpointId.LD_SELENE:
				reserve = lunarSeal(packing);
				break;
			case CheckpointId.LD_YAGA: case CheckpointId.LD_CAPE:
				reserve = lunarSeal(packing) + 1;
				break;
			case CheckpointId.LD_TOOTH: case CheckpointId.LD_TIARA: case CheckpointId.LD_HIDES:
				reserve = lunarSeal(packing) + (stop == LumbridgeTrip.Stop.LD_HIDES ? 0 : 1) + route.lunar.hidesNeeded;
				instructions.add("Bring combat gear and food for level 111 Suqahs.");
				if (route.lunar.hidesNeeded > 0)
					instructions.add("Keep " + route.lunar.hidesNeeded + " more hides for the lunar outfit.");
				break;
			case CheckpointId.LD_POTION:
				reserve = lunarSeal(packing) + lunarPotion(packing, route.lunar);
				break;
			case CheckpointId.LD_POTION_REPORT:
				reserve = lunarSeal(packing) + questItem(packing, ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_FULL,
					"waking sleep vial", "Make the potion in the vial from Baba Yaga");
				break;
			case CheckpointId.LD_AIR:
				reserve = lunarAltar(packing, stop, ItemID.DRAMEN_STAFF, route);
				break;
			case CheckpointId.LD_FIRE:
				reserve = lunarAltar(packing, stop, ItemID.DRAMEN_STAFF_AIR, route);
				break;
			case CheckpointId.LD_WATER:
				reserve = lunarAltar(packing, stop, ItemID.DRAMEN_STAFF_FIRE, route);
				break;
			case CheckpointId.LD_EARTH:
				reserve = lunarAltar(packing, stop, ItemID.DRAMEN_STAFF_WATER, route);
				break;
			case CheckpointId.LD_STAFF_REPORT:
				reserve = lunarSeal(packing) + questItem(packing, ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF, "lunar staff",
					"Charge the staff at the air, fire, water and earth altars in order");
				break;
			case CheckpointId.LD_ORE:
				reserve = lunarSeal(packing) + takePickaxe(packing, route.mining) + 1;
				break;
			case CheckpointId.LD_BAR:
				reserve = questItem(packing, ItemID.QUEST_LUNAR_MAGIC_ORE, "lunar ore", "Mine a stalagmite in the north-east Lunar Isle mine");
				break;
			case CheckpointId.LD_HELM:
				reserve = questItem(packing, ItemID.QUEST_LUNAR_MAGIC_BAR, "lunar bar", "Smelt one lunar ore")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy from a general store", true);
				break;
			case CheckpointId.LD_AMULET:
				reserve = lunarSeal(packing) + questItem(packing, ItemID.LUNAR_TIARA, "special tiara", "Kill Suqahs after speaking to Meteora");
				break;
			case CheckpointId.LD_RING:
				reserve = lunarSeal(packing) + questItem(packing, ItemID.SPADE, "spade", "Buy from a general store") + 1;
				break;
			case CheckpointId.LD_CLOTHES:
				reserve = lunarSeal(packing) + lunarClothes(packing, route.lunar);
				if (route.lunar.tanningNeeded > 0)
					instructions.add("Rimae charges 100 coins per untanned hide. Carry only the hides you want to tan.");
				break;
			case CheckpointId.LD_OUTFIT:
				reserve = lunarSeal(packing) + lunarOutfit(packing, route.lunar, true);
				instructions.add("Unequip any pieces you still need to show. Allow eleven slots for the returned outfit and the other items.");
				break;
			case CheckpointId.LD_DREAM:
				reserve = lunarSeal(packing) + lunarOutfit(packing, route.lunar, false)
					+ takeOneOf(packing, List.of(ItemID.LUNAR_MOONCLAN_KINDLING_SOAKED, ItemID.LUNAR_MOONCLAN_KINDLING),
						ItemID.LUNAR_MOONCLAN_KINDLING, "dream kindling", "Ask the Oneiromancer for kindling", false)
					+ questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
				if (!route.lunar.has(ItemID.LUNAR_MOONCLAN_KINDLING_SOAKED))
					reserve += questItem(packing, ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_FULL, "waking sleep vial", "Ask the Oneiromancer for it");
				instructions.add("Equip all the ceremonial pieces and the lunar staff. Bring food and combat runes if using magic against your reflection.");
				break;
			case CheckpointId.LD_ME:
				instructions.add("Continue with the combat supplies brought into the dream, or return to restock if needed.");
				break;
			case CheckpointId.LD_FINISH:
				reserve = lunarSeal(packing) + 1;
				break;
			case CheckpointId.FR_LYRE_DROP:
				reserve = 1;
				instructions.add("Take combat gear and food. Lanzig’s lyre drop is about 1 in 17 per kill.");
				break;
			case CheckpointId.FR_ROCK:
				reserve = 1;
				break;
			case CheckpointId.FR_STEW:
				var flags = route.fremennik.evidence.flags;
				if (!flags.contains(ONION_ADDED))
					reserve += questItem(packing, ItemID.ONION, "onion", "Pick one in the vegetable patch in south-east Rellekka");
				if (!flags.contains(CABBAGE_ADDED))
					reserve += questItem(packing, ItemID.CABBAGE, "cabbage", "Pick one in the same vegetable patch");
				if (!flags.contains(POTATO_ADDED))
					reserve += questItem(packing, ItemID.POTATO, "potato", "Pick one in the same vegetable patch");
				if (!flags.contains(ROCK_ADDED))
					reserve += questItem(packing, ItemID.VT_USELESS_ROCK, "pet rock", "Ask Askeladden outside the longhall");
				break;
			case CheckpointId.FR_BRANCH:
				reserve = takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe",
					"Bring an axe you can use to cut the swaying tree", true) + 1;
				break;
			case CheckpointId.FR_SHAPE:
				reserve = questItem(packing, ItemID.KNIFE, "knife", "Buy a knife from a general store")
					+ questItem(packing, ItemID.VIKING_MUSICAL_TREE_BRANCH, "swaying-tree branch", "Cut the swaying tree east of Rellekka");
				break;
			case CheckpointId.FR_SPIN:
				reserve = questItem(packing, ItemID.VIKING_GOLDEN_FLEECE, "golden fleece", "Cook Lalli’s rock stew and ask him for his fleece");
				break;
			case CheckpointId.FR_STRING:
				reserve = questItem(packing, ItemID.VIKING_GOLDEN_WOOL, "golden wool", "Spin the golden fleece at a spinning wheel")
					+ questItem(packing, ItemID.VIKING_UNSTRUNG_LYRE, "unstrung lyre", "Use a knife on a swaying-tree branch");
				break;
			case CheckpointId.FR_ENCHANT:
				reserve = questItem(packing, ItemID.VIKING_STRUNG_LYRE, "lyre", "Make a lyre or obtain one from a Fremennik in Rellekka")
					+ takeOneOf(packing, List.of(ItemID.RAW_SHARK, ItemID.RAW_SEATURTLE, ItemID.RAW_MANTARAY), ItemID.RAW_SHARK,
						"raw fish offering", items.ironman
							? "Buy a raw shark from Frankie in Port Piscarilius or Rufus in Canifis if you have access"
							: "Buy one raw shark, manta ray or sea turtle from the Grand Exchange", false);
				break;
			case CheckpointId.FR_PERFORM:
				reserve = questItem(packing, ItemID.VIKING_ENCHANTED_STRUNG_LYRE, "enchanted lyre", "Offer a raw fish at Fossegrimen’s altar");
				break;
			case CheckpointId.FR_MANNI:
				reserve = 1;
				break;
			case CheckpointId.FR_OBJECT:
				reserve = takeOneOf(packing, List.of(ItemID.VIKING_TANKARD_FULL, ItemID.BEER), ItemID.VIKING_TANKARD_FULL,
					"beer for the workman", "Take a full beer tankard in the longhall", false);
				break;
			case CheckpointId.FR_LOW_KEG:
				reserve = coinBudget(packing, 250, "low-alcohol keg", "Bring 250 coins to the Poison Salesman in Seers’ Village") + 1;
				break;
			case CheckpointId.FR_PIPE:
				if (packing.take(ItemID.VIKING_FIRECRACKER_LIT, 1, "lit strange object") == 0)
					reserve = questItem(packing, ItemID.VIKING_FIRECRACKER, "strange object", "Give a beer to the council workman")
						+ questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
				break;
			case CheckpointId.FR_DRINK:
				if (!route.fremennik.evidence.flags.contains(BEER_REPLACED))
					reserve = questItem(packing, ItemID.VIKING_LOW_ALCAHOL_BEERKEG, "low-alcohol keg", "Buy from the Poison Salesman in Seers’ Village");
				if (packing.take(ItemID.VIKING_BEERKEG, 1, "beer keg") == 0) reserve++;
				break;
			case CheckpointId.FR_SIGLI:
				reserve = 1;
				break;
			case CheckpointId.FR_DRAUGEN:
				reserve = questItem(packing, ItemID.VIKING_DRAUGEN_TALISMAN_UNCHARGED, "hunter’s talisman", "Ask Sigli south of the longhall");
				instructions.add("Bring melee or magic equipment and food. Check the talisman for the Draugen’s current direction.");
				break;
			case CheckpointId.FR_RETURN_TALISMAN:
				reserve = questItem(packing, ItemID.VIKING_DRAUGEN_TALISMAN, "charged hunter’s talisman", "Defeat the Draugen with the talisman");
				break;
			case CheckpointId.FR_NOTE:
				reserve = coinBudget(packing, 5000, "promissory note deposit", "Bring 5,000 coins to Askeladden") + 1;
				break;
			case CheckpointId.FR_THORA: case CheckpointId.FR_COCKTAIL: case CheckpointId.FR_TOKEN: case CheckpointId.FR_CONTRACT: case CheckpointId.FR_FORECAST: case CheckpointId.FR_FISH_MAP:
			case CheckpointId.FR_FISH: case CheckpointId.FR_BOWSTRING: case CheckpointId.FR_HUNT_MAP: case CheckpointId.FR_STATEMENT: case CheckpointId.FR_TRADE_BOOTS: case CheckpointId.FR_BALLAD: case CheckpointId.FR_FLOWER:
				reserve = questItem(packing, FremennikProgress.exchangeItem(stop), "Sigmund’s current trade item",
					"Recover the last item from the previous trader using the embedded guide");
				break;
			case CheckpointId.FR_THORVALD:
				if (!route.inFremennikTrial(stop))
					instructions.add("Leave weapons, armour, runes and looting bags outside. Bring food, potions or rings of recoil.");
				instructions.add("Complete the first three forms before the fourth-form safe loss. A loss in the first three is a normal death.");
				break;
			case CheckpointId.FR_PEER:
				if (!route.inFremennikTrial(stop))
				{
					reserve = 28;
					instructions.add(route.fremennik.ultimate
						? "Enter with nothing carried or equipped. Peer cannot store your items on an Ultimate Ironman."
						: "Unequip everything and let Peer deposit your belongings before entering.");
				}
				break;
			case CheckpointId.FR_FINISH:
				reserve = 1;
				break;
			case CheckpointId.DG_START:
				reserve = 1;
				break;
			case CheckpointId.DG_LETTER:
				reserve = questItem(packing, ItemID.DIGPLAINLETTER, "unstamped letter", "Ask an examiner at the Exam Centre for the letter");
				break;
			case CheckpointId.DG_FIRST_ATTEMPT:
				reserve = questItem(packing, ItemID.RECOMMENDEDLETTER, "stamped letter", "Ask Curator Haig Halen at Varrock Museum");
				break;
			case CheckpointId.DG_STUDY_ONE:
				if (!route.digsite.teaGiven)
				{
					reserve = takeOneOf(packing, List.of(ItemID.CUP_OF_TEA, ItemID.BOWL_NETTLETEA, ItemID.CUP_OF_NETTLETEA),
						ItemID.CUP_OF_TEA, "tea for the panning guide", "Buy or steal tea at the Varrock tea stall", false);
				}
				packing.take(ItemID.ROCK_SAMPLE3, 1, "teddy bear");
				packing.take(ItemID.ROCK_SAMPLE2, 1, "special cup");
				packing.take(ItemID.ROCK_SAMPLE1, 1, "animal skull");
				packing.take(ItemID.SPECIMEN_BRUSH, 1, "specimen brush");
				instructions.add("Use the embedded guide for missing finds or answers. Pick up a panning tray by the river and pickpocket a workman for the skull and brush.");
				break;
			case CheckpointId.DG_STUDY_THREE:
				reserve = takeOneOf(packing, List.of(ItemID.OPAL, ItemID.UNCUT_OPAL), ItemID.UNCUT_OPAL,
					"opal for the student", "Find one by panning or pickpocketing H.A.M. members", false);
				break;
			case CheckpointId.DG_EXAM_THREE:
				reserve = 1;
				break;
			case CheckpointId.DG_TALISMAN:
				reserve = questItem(packing, ItemID.SPECIMEN_BRUSH, "specimen brush", "Pickpocket a Digsite workman")
					+ questItem(packing, ItemID.SPECIMEN_JAR, "specimen jar", "Search the Exam Centre’s west cupboard")
					+ questItem(packing, ItemID.TROWEL, "trowel", "Ask an examiner for a replacement after passing the third exam") + 1;
				break;
			case CheckpointId.DG_INVITATION:
				reserve = questItem(packing, ItemID.DIGTALISMAN, "ancient talisman", "Use the trowel at a level 3 digsite");
				break;
			case CheckpointId.DG_WINCH:
				packing.take(ItemID.DIGEXPERTSCROLL, 1, "invitation letter");
				reserve = elfRope(packing, (route.digsite.westRope ? 0 : 1) + (route.digsite.eastRope ? 0 : 1)) + 1;
				break;
			case CheckpointId.DG_DOUG:
				if (!route.digsite.eastRope) reserve = elfRope(packing, 1);
				reserve++;
				break;
			case CheckpointId.DG_REAGENTS:
				if (!route.digsite.powderIdentified && packing.take(ItemID.UNIDENTIFIED_POWDER, 1, "chemical powder") == 0)
				{
					reserve += questItem(packing, ItemID.DIGCHESTKEY, "chest key", "Ask Doug Deeping below the north-east winch") + 1;
				}
				if (!route.digsite.liquidIdentified && packing.take(ItemID.UNIDENTIFIED_LIQUID, 1, "unidentified liquid") == 0)
				{
					reserve += questItem(packing, ItemID.TROWEL, "trowel", "Ask an examiner for a replacement")
						+ questItem(packing, ItemID.VIAL_EMPTY, "empty vial", "Buy an empty vial from a herblore shop");
				}
				break;
			case CheckpointId.DG_ANALYSE:
				reserve = takeOneOf(packing, List.of(ItemID.AMMONIUM_NITRATE, ItemID.UNIDENTIFIED_POWDER), ItemID.UNIDENTIFIED_POWDER,
					"powder for analysis", "Search the chest in the Digsite tent", false)
					+ takeOneOf(packing, List.of(ItemID.NITROGLYCERIN, ItemID.UNIDENTIFIED_LIQUID), ItemID.UNIDENTIFIED_LIQUID,
						"liquid for analysis", "Fill an empty vial on the barrel west of the tent", false);
				break;
			case CheckpointId.DG_MIX:
				if (packing.take(ItemID.POSTCHARCOALMIXTURE, 1, "mixture with charcoal") == 0)
				{
					if (packing.take(ItemID.PRECHARCOALMIXTURE, 1, "mixed chemicals") == 0)
					{
						reserve += questItem(packing, ItemID.NITROGLYCERIN, "identified liquid", "Have Terry identify the liquid from the barrel")
							+ questItem(packing, ItemID.AMMONIUM_NITRATE, "identified powder", "Have Terry identify the powder from the chest");
					}
					if (packing.take(ItemID.GROUND_CHARCOAL, 1, "ground charcoal") == 0)
					{
						reserve += questItem(packing, ItemID.CHARCOAL, "charcoal", "Search the specimen tray north of the Digsite tent")
							+ questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from a herblore shop");
					}
				}
				reserve += questItem(packing, ItemID.ARCENIA_ROOT, "arcenia root", "Pick it up below the west winch");
				break;
			case CheckpointId.DG_CLEAR:
				reserve = questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
				if (route.progress(stop) < 7)
					reserve += questItem(packing, ItemID.DIGCOMPOUND, "prepared quest compound", "Follow the quest guide to prepare the mixture");
				break;
			case CheckpointId.DG_TABLET:
				reserve = 1;
				instructions.add("Take food if needed for the level 22 skeletons in the final chamber.");
				break;
			case CheckpointId.DG_FINISH:
				reserve = questItem(packing, ItemID.ZAROSSTONETABLET, "stone tablet", "Collect the tablet in the chamber below the west winch");
				break;
			case CheckpointId.BV_KUDOS_HISTORY:
				instructions.add("Current Kudos: " + route.museum.kudos + "/100.");
				instructions.add("Report: " + route.museum.readyReports.stream().map(report -> report.quest.getName())
					.collect(java.util.stream.Collectors.joining(", ")) + ".");
				var levelTwentyLampQuests = List.of(QuestHelperQuest.SHIELD_OF_ARRAV_PHOENIX_GANG,
					QuestHelperQuest.MAKING_HISTORY, QuestHelperQuest.MERLINS_CRYSTAL);
				int levelTwentyLamps = (int) route.museum.readyReports.stream()
					.filter(report -> levelTwentyLampQuests.contains(report.quest)).count();
				if (levelTwentyLamps > 0)
					instructions.add(levelTwentyLamps + " × 1,000 XP museum " + (levelTwentyLamps == 1 ? "lamp" : "lamps")
						+ " available for skills at base level 20 or higher.");
				reserve = levelTwentyLamps;
				if (route.museum.readyReports.stream().anyMatch(report -> report.quest == QuestHelperQuest.DEFENDER_OF_VARROCK))
				{
					instructions.add("The Defender of Varrock report also awards a 5,000 XP lamp for an eligible skill at base level 30.");
					reserve++;
				}
				break;
			case CheckpointId.BV_KUDOS_QUIZ:
				instructions.add("Current Kudos: " + route.museum.kudos + "/100. " + route.museum.remainingDisplays
					+ " displays still have questions. Completed plaques show the animal’s name.");
				break;
			case CheckpointId.BV_KUDOS_FINDS:
				instructions.add("Current Kudos: " + route.museum.kudos + "/100. Cases left: "
					+ String.join(", ", route.museum.outstandingFinds) + ".");
				reserve = takeOneOf(packing, List.of(ItemID.LEATHER_BOOTS), ItemID.LEATHER_BOOTS, "leather boots",
					"Take a pair from the museum specimen room tool rack", true)
					+ takeOneOf(packing, List.of(ItemID.LEATHER_GLOVES), ItemID.LEATHER_GLOVES, "leather gloves",
						"Take a pair from the museum specimen room tool rack", true)
					+ questItem(packing, ItemID.TROWEL, "trowel", "Take one from the museum specimen room tool rack")
					+ questItem(packing, ItemID.ROCKPICK, "rock pick", "Take one from the museum specimen room tool rack")
					+ questItem(packing, ItemID.SPECIMEN_BRUSH, "specimen brush", "Take one from the museum specimen room tool rack") + 1;
				break;
			case CheckpointId.BV_PROPOSAL:
			case CheckpointId.BV_CHARM:
				reserve = 1;
				break;
			case CheckpointId.BV_GATE:
			case CheckpointId.BV_GUILD:
				reserve = questItem(packing, ItemID.FOSSILQUEST_SAWMILL_PROPOSAL, "sawmill proposal", "Ask the Varrock sawmill operator");
				break;
			case CheckpointId.BV_AGREEMENT:
				reserve = questItem(packing, ItemID.FOSSILQUEST_SAWMILL_AGREEMENT, "signed sawmill agreement",
					"Ask the Woodcutting Guild’s sawmill operator or Berry at the east gate");
				break;
			case CheckpointId.BV_POTION:
				int vodka = packing.take(ItemID.VODKA, 2, "vodka");
				if (vodka < 2)
				{
					int missing = 2 - vodka;
					packing.entries.add(new Entry(Action.BUY, ItemID.VODKA, missing, "vodka",
						"Buy at Funch’s Fine Groceries in the Grand Tree or the Asp & Snake Bar in Pollnivneach"));
					reserve = missing + coinBudget(packing, 5 * missing, "vodka", "Bring at least 5 coins per bottle at base shop price");
				}
				reserve += questItemQuantity(packing, ItemID.MARRENTILLVIAL, 1, "marrentill potion (unf)",
					"With Herblore 5, mix clean marrentill into a vial of water. A finished antipoison cannot be used");
				break;
			case CheckpointId.BV_HAND_CHARM:
				reserve = questItem(packing, ItemID.FOSSILQUEST_BONE_CHARM, "bone charm", "Ask the Odd Old Man about the cursed voyage");
				break;
			case CheckpointId.BV_HAND_POTION:
				reserve = questItem(packing, ItemID.FOSSILQUEST_POTION, "potion of sealegs", "Ask the Apothecary in Varrock");
				break;
			case CheckpointId.GC_START:
			case CheckpointId.GC_CHILDREN:
				reserve = coinBudget(packing, 100, "payment for the children", "Bring 100 coins for the lumberyard lead");
				reserve += catMilk(packing, true) + seasonedFish(packing);
				break;
			case CheckpointId.GC_MILK:
				reserve = catMilk(packing, true) + seasonedFish(packing);
				break;
			case CheckpointId.GC_FISH:
				reserve = seasonedFish(packing);
				break;
			case CheckpointId.GC_NEST:
				reserve = 1;
				break;
			case CheckpointId.GC_REUNITE:
				reserve = questItem(packing, ItemID.GERTRUDEKITTENS, "Fluffs’ kitten", "Search the crates in the lumberyard");
				break;
			case CheckpointId.GC_FINISH:
				reserve = 3;
				break;
			case CheckpointId.IC_CAT:
			case CheckpointId.TC_CAT:
				reserve = coinBudget(packing, 100, "replacement kitten", "Bring 100 coins if you need a replacement from Gertrude") + 1;
				instructions.add("If your cat is banked, withdraw it instead. A kitten can do the quest without growing up first.");
				break;
			case CheckpointId.IC_START:
				reserve = catCompanion(packing, route);
				reserve += questItemQuantity(packing, ItemID.WATER_SKIN4, 1, "full waterskin to give away", "Buy or refill a waterskin at Shantay Pass");
				reserve += questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy from a general store");
				reserve += embalmingPack(packing, route, true);
				instructions.add("Take heat protection or spare water for the desert, plus combat supplies for the pyramid. Keep the full waterskin for the Wanderer.");
				break;
			case CheckpointId.IC_ROCK:
			case CheckpointId.IC_MEMORY:
			case CheckpointId.IC_SPHINX:
			case CheckpointId.IC_JAR:
			case CheckpointId.IC_RITUAL:
			case CheckpointId.IC_POSSESSED:
				reserve = catCompanion(packing, route);
				if (stop == LumbridgeTrip.Stop.IC_SPHINX)
				{
					instructions.add("Let the cat follow you before speaking to the Sphinx.");
					reserve++;
				}
				if (stop == LumbridgeTrip.Stop.IC_JAR)
				{
					instructions.add("Take food and combat supplies for the jar guardian. The guide selects your assigned jar.");
					reserve++;
				}
				if (stop == LumbridgeTrip.Stop.IC_POSSESSED) instructions.add("Bring combat supplies for the possessed priest.");
				if (stop == LumbridgeTrip.Stop.IC_RITUAL) packing.take(ItemID.ICS_LITTLE_HOLY_SYMBOL, 1, "carpenter’s holy symbol");
				break;
			case CheckpointId.IC_PRIEST:
				if (!route.cats.tokenGiven) reserve = questItem(packing, ItemID.ICS_LITTLE_SPHINXSTATUE, "Sphinx’s token", "Speak to the Sphinx with your cat following");
				break;
			case CheckpointId.IC_RETURN_JAR:
				takeAvailableOne(packing, CatQuestProgress.JARS, "assigned canopic jar");
				break;
			case CheckpointId.IC_LINEN:
				reserve = coinBudget(packing, 30, "linen payment", "Buy linen from Raetul in Sophanem");
				break;
			case CheckpointId.IC_SALTWATER:
				reserve = questItemQuantity(packing, ItemID.BUCKET_EMPTY, 1, "empty bucket", "Buy a bucket at a general store");
				break;
			case CheckpointId.IC_SUNTRAP:
				reserve = questItem(packing, ItemID.ICS_LITTLE_SALTWATERBUCKET, "bucket of salt water", "Fill a bucket at the lake north of Sophanem");
				break;
			case CheckpointId.IC_EMBALMER:
				reserve = embalmingPack(packing, route, false);
				break;
			case CheckpointId.IC_CARPENTER:
				if (!route.cats.logsGiven) reserve = questItemQuantity(packing, ItemID.WILLOW_LOGS, 1, "willow log", "Chop a willow at Woodcutting 30 or use an available shop");
				break;
			case CheckpointId.IC_FINISH:
				reserve = 1;
				break;
			case CheckpointId.TC_REPLACE:
				reserve = catCompanion(packing, route) + 1;
				instructions.add("Have your cat following you when asking the Sphinx for a replacement.");
				break;
			case CheckpointId.TC_HILD:
			case CheckpointId.TC_REENCHANT:
				reserve = questItem(packing, ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK, "catspeak amulet", "Ask the Sphinx while your cat is following");
				reserve += stackableSource(packing, ItemID.DEATHRUNE, 5, "death runes", "Buy death runes from a rune shop or obtain them through Runecraft or drops");
				break;
			case CheckpointId.TC_START:
			case CheckpointId.TC_BOB_FIRST:
			case CheckpointId.TC_GERTRUDE:
			case CheckpointId.TC_RELDO:
			case CheckpointId.TC_BOB_SECOND:
			case CheckpointId.TC_SPHINX:
			case CheckpointId.TC_REPORT:
			case CheckpointId.TC_APOTH:
			case CheckpointId.TC_BOB_LAST:
				reserve = catCompanion(packing, route) + takeCatspeak(packing);
				break;
			case CheckpointId.TC_GARDEN:
				if (route.cats.garden < 3)
					reserve = questItemQuantity(packing, ItemID.RAKE, 1, "rake", "Buy a rake or take one from a tool leprechaun");
				reserve += questItemQuantity(packing, ItemID.DIBBER, 1, "seed dibber", "Buy one at a Farming shop");
				reserve += stackableSource(packing, ItemID.POTATO_SEED, 4, "potato seeds", "Buy from a seed shop or pickpocket a master farmer");
				break;
			case CheckpointId.TC_CHORES:
				if (route.cats.fire == 0)
					reserve += takeOneOf(packing, ItemCollections.LOGS_FOR_FIRE.getItems(), ItemID.LOGS, "firewood", "Chop ordinary logs", false);
				if (route.cats.fire < 2)
					reserve += questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy one from a general store");
				if (route.cats.feed < 3)
					reserve += questItemQuantity(packing, ItemID.CHOCOLATE_CAKE, 1, "chocolate cake",
						"Bake a cake and add chocolate at Cooking 50, or buy a finished chocolate cake where available");
				if (route.cats.feed < 4) reserve += catMilk(packing, false);
				if (!route.cats.haircut) reserve += questItemQuantity(packing, ItemID.SHEARS, 1, "shears", "Take shears from Fred’s house or buy a pair");
				break;
			case CheckpointId.TC_CURE:
				reserve = catCompanion(packing, route) + takeCatspeak(packing);
				reserve += takeOneOf(packing, List.of(ItemID.TWOCATS_DOCTORS_HAT, ItemID.TWOCATS_NURSES_HAT),
					ItemID.TWOCATS_DOCTORS_HAT, "doctor’s or nurse’s hat", "Ask the Apothecary in Varrock", true);
				reserve += takeOneOf(packing, List.of(ItemID.DESERT_SHIRT, ItemID.DRUIDROBETOP, ItemID.DOCTOR_GOWN),
					ItemID.DESERT_SHIRT, "desert shirt, druid robe top or medical gown", "Buy a desert shirt at Shantay Pass", true);
				reserve += takeOneOf(packing, List.of(ItemID.DESERT_ROBE, ItemID.DRUIDROBEBOTTOM),
					ItemID.DESERT_ROBE, "desert robe or druid robe bottom", "Buy a desert robe at Shantay Pass", true);
				reserve += questItemQuantity(packing, ItemID.VIAL_WATER, 1, "vial of water", "Buy or fill a vial of water");
				instructions.add("Unequip your weapon and shield for the disguise.");
				break;
			case CheckpointId.TC_FINISH:
				reserve = 1;
				break;
			case CheckpointId.TC_PRESENT:
				packing.take(ItemID.TWOCATS_PRESENT, 1, "Unferth’s present");
				reserve = 2;
				break;
			case CheckpointId.TC_LAMP:
				int catLamps = items.carried(ItemID.TWOCATS_REWARDLAMP);
				packing.take(ItemID.TWOCATS_REWARDLAMP, catLamps, "antique lamps");
				instructions.add("Choose a skill at base level 30 or above for 2,500 XP per lamp.");
				break;
			case CheckpointId.AN_HUSBAND:
			case CheckpointId.AN_ALICE:
			case CheckpointId.AN_CRONE:
				reserve = ghostspeak(packing);
				break;
			case CheckpointId.AN_HAND_AMULET:
				reserve = ghostspeak(packing) + questItem(packing, ItemID.AMULET_OF_HUMANSPEAK, "crone-made amulet", "Speak to the Old Crone near the Slayer Tower");
				break;
			case CheckpointId.AN_ECTO:
				reserve = ghostspeak(packing) + ectoOfferings(packing, route.ava.offerings, instructions);
				break;
			case CheckpointId.AN_CHICKENS:
				reserve = ghostspeak(packing);
				reserve += stackableSource(packing, ItemID.ECTOTOKEN, route.ava.tokensNeeded, "ecto-tokens", "Worship the Ectofuntus and collect tokens from a ghost disciple");
				packing.take(ItemID.ANMA_CHICKEN_SACK_FULL, 2, "undead chickens already bought");
				reserve += route.ava.chickensNeeded;
				break;
			case CheckpointId.AN_DELIVER_CHICKENS:
				reserve = questItemQuantity(packing, ItemID.ANMA_CHICKEN_SACK_FULL, 2, "undead chickens", "Buy from Alice’s husband at ten ecto-tokens each");
				break;
			case CheckpointId.AN_WITCH:
				reserve = questItemQuantity(packing, ItemID.IRON_BAR, 5, "unnoted iron bars", "Smelt iron ore at Smithing 15 or obtain iron bars from a shop or drop");
				break;
			case CheckpointId.AN_MAGNET:
				reserve = questItem(packing, ItemID.ANMA_IRON_BAR, "selected iron bar", "Give the witch five iron bars");
				reserve += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy one from a general store", true);
				break;
			case CheckpointId.AN_DELIVER_MAGNET:
				reserve = questItem(packing, ItemID.ANMA_MAGNET, "bar magnet", "Hammer the selected bar in Rimmington while facing north");
				break;
			case CheckpointId.AN_TEST_TREE:
			case CheckpointId.AN_TURAEL:
				reserve = takeOneOf(packing, List.of(ItemID.MITHRIL_AXE), ItemID.MITHRIL_AXE, "mithril axe",
					items.ironman ? "Smith at Smithing 51, buy from Perry at Woodcutting 60, or obtain from a tree spirit"
						: "Buy a mithril axe at the Grand Exchange or smith one at Smithing 51", true);
				if (stop == LumbridgeTrip.Stop.AN_TURAEL)
					reserve += takeOneOf(packing, List.of(ItemID.BLESSEDSTAR), ItemID.BLESSEDSTAR, "blessed holy symbol",
						"String a holy symbol and have Brother Jered bless it at the Monastery", true);
				break;
			case CheckpointId.AN_TWIGS:
				reserve = takeOneOf(packing, List.of(ItemID.ANMA_AXE), ItemID.ANMA_AXE, "blessed axe", "Exchange a mithril axe and holy symbol with Turael", true) + 1;
				break;
			case CheckpointId.AN_NOTES:
				if (progress < 200) reserve = questItem(packing, ItemID.ANMA_WOOD, "undead twigs", "Chop an undead tree with the blessed axe");
				break;
			case CheckpointId.AN_TRANSLATE:
				reserve = questItem(packing, ItemID.RESEARCH_NOTES, "research notes", "Ask Ava after delivering the undead twigs");
				break;
			case CheckpointId.AN_PATTERN:
				reserve = questItem(packing, ItemID.ANMA_TRANS_NOTES, "translated research notes", "Translate Ava’s notes using the puzzle");
				break;
			case CheckpointId.AN_CONTAINER:
				reserve = questItem(packing, ItemID.ANMA_PATTERN, "Ava’s pattern", "Give Ava the translated research notes");
				reserve += questItemQuantity(packing, ItemID.HARD_LEATHER, 1, "hard leather", "Have a cowhide tanned into hard leather");
				if (packing.take(ItemID.ANMA_P_BUTTONS, 1, "polished buttons") == 0)
				{
					reserve += questItem(packing, ItemID.DIGSITEBUTTONS, "buttons", "Pickpocket a H.A.M. member at Thieving 15 or obtain polished buttons when available");
					instructions.add("Polish the buttons before combining them with the pattern.");
				}
				break;
			case CheckpointId.AN_FINISH:
				reserve = questItem(packing, ItemID.ANMA_CONTAINER, "Ava’s container", "Combine hard leather and polished buttons with Ava’s pattern");
				instructions.add(route.ranged >= 50 ? "Your current base Ranged level qualifies for Ava’s accumulator."
					: "Your current base Ranged level qualifies for Ava’s attractor.");
				break;
			case CheckpointId.FC_START:
			case CheckpointId.FC_CALEB:
				if (progress <= 2) reserve = calebFish(packing);
				break;
			case CheckpointId.FC_MINE:
				reserve = takePickaxe(packing, route.mining) + Math.max(0, route.crest.goldNeeded - route.crest.goldOre - route.crest.goldBars);
				instructions.add("Bring food for the hellhound room. Follow the lever sequence in the guide.");
				break;
			case CheckpointId.FC_SMELT:
				packing.take(ItemID.PERFECT_GOLD_ORE, route.crest.goldNeeded - Math.min(route.crest.goldBars, route.crest.goldNeeded), "perfect gold ore");
				packing.take(ItemID.PERFECT_GOLD_BAR, route.crest.goldNeeded, "perfect gold bar already smelted");
				break;
			case CheckpointId.FC_CRAFT:
				reserve = remainingSupply(packing, ItemID.PERFECT_GOLD_BAR, route.crest.goldNeeded, "perfect gold bar",
					Action.OBTAIN, "Smelt the perfect ore from Witchaven Dungeon at a furnace");
				reserve += crestRubies(packing, route.crest.goldNeeded, instructions);
				if (!route.crest.ring) reserve += questItemQuantity(packing, ItemID.RING_MOULD, 1, "ring mould", "Buy from a Crafting shop");
				if (!route.crest.necklace) reserve += questItemQuantity(packing, ItemID.NECKLACE_MOULD, 1, "necklace mould", "Buy from a Crafting shop");
				break;
			case CheckpointId.FC_DELIVER:
				reserve = questItem(packing, ItemID.PERFECT_RUBY_RING, "perfect ruby ring", "Make it with a perfect gold bar and ruby");
				reserve += questItem(packing, ItemID.PERFECT_RUBY_NECKLACE, "perfect ruby necklace", "Make it with a perfect gold bar and ruby");
				break;
			case CheckpointId.FC_JOHN:
				reserve = takeOneOf(packing, CrestProgress.POISON_CURES, ItemID._1DOSEANTIPOISON, "antipoison potion",
					"Obtain a poison cure. Use a one-dose vial if you have one.", false);
				instructions.add("Johnathon takes the whole vial. Keep a separate potion if you want one for the dungeon.");
				break;
			case CheckpointId.FC_CHRONOZON:
				reserve = crestBlastRunes(packing);
				instructions.add("Bring spare casts for misses. Use a separate dose of antipoison if needed for the poison spiders.");
				instructions.add("The fight is in the Wilderness section of Edgeville Dungeon. Use gear you are willing to lose.");
				reserve++;
				break;
			case CheckpointId.FC_ASSEMBLE:
				packing.take(ItemID.CALEB_CREST, 1, "Caleb’s crest piece");
				packing.take(ItemID.AVAN_CREST, 1, "Avan’s crest piece");
				packing.take(ItemID.JOHNATHON_CREST, 1, "Johnathon’s crest piece");
				break;
			case CheckpointId.FC_FINISH:
				reserve = questItem(packing, ItemID.FAMILY_CREST, "Family Crest", "Combine the three crest pieces");
				break;
			case CheckpointId.LG_START:
				reserve = 1;
				instructions.add("Leave room for Radimus’s notes.");
				break;
			case CheckpointId.LG_WEST:
			case CheckpointId.LG_MIDDLE:
			case CheckpointId.LG_EAST:
				reserve = legendsJungle(packing);
				reserve += questItemQuantity(packing, ItemID.PAPYRUS, route.legends.sheetsLeft(stop), "papyrus",
					"Collect papyrus at the Legends’ Guild or buy it in Shilo Village");
				reserve += questItemQuantity(packing, ItemID.CHARCOAL, 1, "charcoal", "Buy charcoal in Shilo Village");
				instructions.add("Take spare papyrus and charcoal for failed sketches. Read the notes if you mapped part of the jungle earlier.");
				break;
			case CheckpointId.LG_ROARER:
				reserve = questItem(packing, ItemID.THKARAMJAMAPCOMP, "completed Radimus notes", "Finish all three sections of the jungle map");
				break;
			case CheckpointId.LG_GUJUO:
			case CheckpointId.LG_CAVE:
			case CheckpointId.LG_SKETCH:
			case CheckpointId.LG_POOL_LEAD:
			case CheckpointId.LG_TOKEN:
				reserve = legendsJungle(packing) + legendsBullroarer(packing);
				if (stop == LumbridgeTrip.Stop.LG_SKETCH || stop == LumbridgeTrip.Stop.LG_TOKEN) reserve++;
				break;
			case CheckpointId.LG_BOOKCASE:
			case CheckpointId.LG_LOCK:
			case CheckpointId.LG_BOULDERS:
			case CheckpointId.LG_RUNES:
			case CheckpointId.LG_GEMS:
				reserve = legendsJungle(packing);
				if (stop == LumbridgeTrip.Stop.LG_BOOKCASE || stop == LumbridgeTrip.Stop.LG_LOCK || stop == LumbridgeTrip.Stop.LG_BOULDERS)
					reserve += legendsFirstGates(packing, route);
				if (stop != LumbridgeTrip.Stop.LG_GEMS || !route.legends.gemRoom)
				{
					if (route.legends.wallRunes < 1) reserve += runeSupply(packing, ItemID.SOULRUNE, 1, "soul rune");
					if (route.legends.wallRunes < 2) reserve += runeSupply(packing, ItemID.MINDRUNE, 1, "mind rune");
					if (route.legends.wallRunes < 3) reserve += runeSupply(packing, ItemID.EARTHRUNE, 1, "earth rune");
					if (route.legends.wallRunes < 5) reserve += runeSupply(packing, ItemID.LAWRUNE, Math.min(2, 5 - route.legends.wallRunes), "law runes");
				}
				reserve += legendsGems(packing, route.legends.gemRoom);
				if (route.legends.gemRoom) instructions.add("Check which gems are already on the carved rocks before going back for supplies.");
				break;
			case CheckpointId.LG_BOWL:
				reserve = questItem(packing, ItemID.GOLDBOWLPIC, "gold-bowl sketch", "Ask Gujuo about the vessel");
				reserve += questItemQuantity(packing, ItemID.GOLD_BAR, 2, "gold bars", "Smelt gold ore at a furnace");
				reserve += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy a hammer from a general store", true);
				instructions.add("Bring spare pairs of gold bars if your first attempt fails.");
				break;
			case CheckpointId.LG_BLESS:
				reserve = legendsJungle(packing) + legendsBullroarer(packing);
				reserve += questItem(packing, ItemID.GOLDBOWL_EMPTY, "gold bowl", "Smith it using Gujuo’s sketch");
				instructions.add("Start with at least 42 Prayer points. Bring a restore or prayer potion if you expect to need retries.");
				break;
			case CheckpointId.LG_WATER:
			case CheckpointId.LG_DRY_POOL:
				reserve = legendsJungle(packing) + legendsBowl(packing);
				packing.take(ItemID.REED_HOLLOW, 1, "hollow reed");
				break;
			case CheckpointId.LG_FREE:
			case CheckpointId.LG_SEEDS:
				reserve = legendsJungle(packing) + questItem(packing, ItemID.GOLDBOWLBLESS_PURE, "bowl of pure water",
					"Fill Gujuo’s blessed bowl at the sacred pool using a hollow reed");
				if (stop == LumbridgeTrip.Stop.LG_FREE)
				{
					reserve += questItem(packing, ItemID.BOOK_OF_BINDING, "binding book", "Solve the seven-gem puzzle in the shaman’s cave");
					instructions.add("Bring supplies for the first fight with Nezikchened.");
				}
				else packing.take(ItemID.YOMMISEEDS, 1, "Yommi seeds");
				break;
			case CheckpointId.LG_ARDRIGAL:
			case CheckpointId.LG_SNAKEWEED:
				reserve = 1;
				break;
			case CheckpointId.LG_BREW:
				if (packing.take(ItemID.ARDRIGAL_SOL, 1, "ardrigal mixture") == 0
					&& packing.take(ItemID.SNAKEWEED_SOL, 1, "snake weed mixture") == 0)
					reserve = questItem(packing, ItemID.VIAL_WATER, "vial of water", "Fill an empty vial or buy one from a Herblore shop");
				if (route.legends.ardrigalNeeded) reserve += questItem(packing, ItemID.ARDRIGAL, "ardrigal", "Search the palm trees on the Karamja coast");
				else takeAvailableOne(packing, List.of(ItemID.ARDRIGAL, ItemID.UNIDENTIFIED_ARDRIGAL), "ardrigal");
				if (route.legends.snakeWeedNeeded) reserve += questItem(packing, ItemID.SNAKE_WEED, "snake weed", "Search the vines in the Tai Bwo Wannai marsh");
				else takeAvailableOne(packing, List.of(ItemID.SNAKE_WEED, ItemID.UNIDENTIFIED_SNAKE_WEED), "snake weed");
				instructions.add("Clean the herbs first if they are grimy.");
				break;
			case CheckpointId.LG_ORB:
			case CheckpointId.LG_WINCH:
			case CheckpointId.LG_CRYSTALS:
			case CheckpointId.LG_HEART:
			case CheckpointId.LG_ECHNED:
			case CheckpointId.LG_SOURCE_FIGHT:
			case CheckpointId.LG_SOURCE:
				if (!route.legends.challengeCave) reserve = legendsJungle(packing);
				if (route.legends.needsOrb(stop))
				{
					if (!route.legends.gemRoom) reserve += legendsFirstGates(packing, route);
					reserve += legendsOrb(packing);
				}
				if (stop == LumbridgeTrip.Stop.LG_ORB || stop == LumbridgeTrip.Stop.LG_WINCH)
				{
					reserve += questItem(packing, ItemID.BRAVERY_POT, "bravery potion", "Mix ardrigal and snake weed into a vial of water");
					if (!route.legends.ropeReady)
						reserve += questItemQuantity(packing, ItemID.ROPE, 1, "rope for the winch", "Buy rope from a general store that stocks it");
					instructions.add("Bring rope if the winch is still bare. Check the rope and potion before descending.");
				}
				if (stop == LumbridgeTrip.Stop.LG_SOURCE) reserve += legendsBowl(packing);
				if (stop == LumbridgeTrip.Stop.LG_SOURCE_FIGHT)
				{
					takeAvailableOne(packing, List.of(ItemID.DEATHDAGGER, ItemID.DEATHDAGGERDONE, ItemID.HOLYFORCE), "dagger or Holy Force");
					instructions.add("Bring combat supplies. The guide follows your choice of the dagger or Holy Force.");
				}
				if (stop == LumbridgeTrip.Stop.LG_CRYSTALS) instructions.add("Bring combat supplies and leave space to collect three crystal pieces.");
				if (stop == LumbridgeTrip.Stop.LG_HEART)
					takeAvailableOne(packing, List.of(ItemID.HEARTCRYSTAL_GLOW, ItemID.HEARTCRYSTAL), "heart crystal");
				break;
			case CheckpointId.LG_TREE:
				reserve = legendsJungle(packing, true) + legendsBowl(packing);
				reserve += questItem(packing, ItemID.YOMMISEEDS_GERM, "germinated Yommi seeds", "Germinate Ungadulu’s seeds with pure water");
				instructions.add("Bring a full bowl of pure water to water the tree and enough supplies for the final fights.");
				break;
			case CheckpointId.LG_TOTEM:
			case CheckpointId.LG_REPLACE:
				reserve = legendsJungle(packing) + questItem(packing, ItemID.THTOTEMPOLE, "Yommi totem", "Grow and shape a Yommi tree");
				if (stop == LumbridgeTrip.Stop.LG_TOTEM) instructions.add("Bring combat supplies for Nezikchened and any warriors that appear.");
				break;
			case CheckpointId.LG_REPORT:
				reserve = questItem(packing, ItemID.THKARAMJAMAPCOMP, "completed Radimus notes", "Complete the three jungle sketches");
				reserve += questItem(packing, ItemID.THTOTEMPOLEGIFT, "gilded totem", "Ask Gujuo for the gilded totem after restoring his pole");
				break;
			case CheckpointId.LG_TRAIN:
				int left = route.legends.trainingLeft();
				instructions.add(left + " remaining training " + (left == 1 ? "choice" : "choices") + " of 30,000 XP. You can choose the same skill again.");
				break;
			case CheckpointId.HE_START:
				instructions.add("Arrange an opposite-gang partner for the Scarface Pete handoff. The other proofs can be completed independently.");
				break;
			case CheckpointId.HE_GERRANT:
			case CheckpointId.HE_OIL:
				reserve = takeOneOf(packing, List.of(ItemID.FISHING_ROD, ItemID.FISHINGROD_PEARL), ItemID.FISHING_ROD,
					"fishing rod", "Buy a fishing rod from Gerrant in Port Sarim", true);
				if (packing.take(ItemID.BLAMISH_OIL, 1, "blamish oil") == 0)
				{
					reserve += questItem(packing, ItemID.BLAMISH_SNAIL_SLIME, "blamish snail slime", "Ask Gerrant about lava eels in Port Sarim");
					if (packing.take(ItemID.HARRALANDERVIAL, 1, "unfinished harralander potion") == 0)
					{
						if (items.ironman)
						{
							reserve += questItem(packing, ItemID.HARRALANDER, "harralander", "Clean a grimy harralander from Farming or monster drops");
							reserve += questItem(packing, ItemID.VIAL_WATER, "vial of water", "Buy one from a Herblore shop or fill an empty vial at a water source");
						}
						else reserve += questItemQuantity(packing, ItemID.HARRALANDERVIAL, 1, "unfinished harralander potion",
							"Buy an unfinished harralander potion or combine clean harralander with a vial of water");
					}
				}
				break;
			case CheckpointId.HE_TAV_ENTRY:
			case CheckpointId.HE_DUSTY:
			case CheckpointId.HE_FISH:
				reserve = takeOneOf(packing, HeroesProgress.OILY_RODS, ItemID.OILY_FISHING_ROD, "oily fishing rod",
					"Apply blamish oil to a fishing rod", true);
				if (packing.takeStack(ItemID.FISHING_BAIT, 1, "fishing bait") == 0)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.FISHING_BAIT, 1, "fishing bait", "Buy bait from a fishing shop"));
					reserve++;
				}
				if (!route.heroes.deepTaverley && !route.heroes.pipe)
				{
					if (route.heroes.dustyOnRing)
						packing.take(ItemID.FAVOUR_KEY_RING, 1, "steel key ring holding the dusty key");
					else if (packing.take(ItemID.DUSTY_KEY, 1, "dusty key") == 0)
					{
						packing.take(ItemID.JAIL_KEY, 1, "jail key");
						instructions.add("Get the dusty key from Velrak before taking the long route past the blue-dragon gate.");
					}
				}
				instructions.add("Bring food and dragonfire protection.");
				reserve++;
				break;
			case CheckpointId.HE_COOK:
				reserve = questItem(packing, ItemID.RAW_LAVA_EEL, "raw lava eel", "Fish a lava eel with an oily rod and bait");
				instructions.add("Use a nearby fire or range. Bring ordinary logs and a tinderbox if you plan to light the fire yourself.");
				break;
			case CheckpointId.HE_TROBERT:
				reserve = 1;
				break;
			case CheckpointId.HE_MANSION:
				reserve = questItem(packing, ItemID.ID_PAPERS, "identity papers", "Ask Trobert in Brimhaven for the papers");
				int disguiseBudget = 0;
				for (var piece : List.of(Map.entry(ItemID.BLACK_FULL_HELM, "plain black full helm"),
					Map.entry(ItemID.BLACK_PLATEBODY, "plain black platebody"), Map.entry(ItemID.BLACK_PLATELEGS, "plain black platelegs")))
				{
					int id = piece.getKey();
					if (equipped(items, List.of(id))) continue;
					int missing = remainingSupply(packing, id, 1, piece.getValue(), Action.BUY, "");
					reserve += missing;
					disguiseBudget += missing * HeroesProgress.DISGUISE_PRICES.get(id);
				}
				reserve += coinBudget(packing, disguiseBudget, "disguise money", "");
				break;
			case CheckpointId.HE_BLACK_GRIP:
				packing.take(ItemID.MISC_KEY, 1, "miscellaneous key for your partner");
				instructions.add("Pass the key to your Phoenix partner. Search the cupboard to lure Grip once they are in the side room.");
				if (items.ironman) instructions.add("Use the miscellaneous key on your partner to hand it over.");
				reserve = 1;
				break;
			case CheckpointId.HE_CHEST:
				packing.take(ItemID.GRIP_KEYS, 1, "Grip’s keyring");
				instructions.add("Pick up Grip’s keyring if it is still on the floor, then personally collect the two candlesticks.");
				if (items.ironman) instructions.add("Use one candlestick on your partner to hand it over.");
				reserve = 2;
				break;
			case CheckpointId.HE_PHOENIX_KEY:
				instructions.add(items.ironman ? "Ask your Black Arm partner to use their miscellaneous key on you."
					: "Get the miscellaneous key from your Black Arm partner.");
				reserve = 1;
				break;
			case CheckpointId.HE_PHOENIX_GRIP:
				packing.take(ItemID.MISC_KEY, 1, "miscellaneous key");
				instructions.add("Bring a ranged weapon or combat spell for the attack through the side-room slit.");
				break;
			case CheckpointId.HE_PHOENIX_CANDLE:
				instructions.add("Wait for your Black Arm partner to retrieve and hand over a candlestick.");
				if (items.ironman) instructions.add("Ask your partner to use the candlestick on you.");
				reserve = 1;
				break;
			case CheckpointId.HE_KATRINE_RETURN:
			case CheckpointId.HE_STRAVEN_RETURN:
				if (!route.heroes.armbandEarned)
					reserve = questItem(packing, ItemID.PETECANDLESTICK, "Pete’s candlestick", "Collect your share from the Brimhaven heist");
				else reserve = 1;
				break;
			case CheckpointId.HE_ICE:
				if (!route.heroes.insideIceCave) reserve = takePickaxe(packing, route.mining);
				instructions.add("Bring food and combat supplies for the Ice Queen. Leave room for the gloves.");
				reserve++;
				break;
			case CheckpointId.HE_ENTRANA:
			case CheckpointId.HE_FIREBIRD:
				reserve = takeOneOf(packing, HeroesProgress.GLOVES, ItemID.ICE_GLOVES, "ice gloves or Smiths gloves (i)",
					"Defeat the Ice Queen for ice gloves", true);
				if (stop == LumbridgeTrip.Stop.HE_ENTRANA)
					instructions.add("Bank restricted weapons and armour before boarding. Keep the gloves for the feather.");
				instructions.add("Fight the firebird unarmed and equip the gloves before picking up the feather.");
				reserve++;
				break;
			case CheckpointId.HE_FINISH:
				reserve = questItem(packing, ItemID.LAVA_EEL, "cooked lava eel", "Cook a raw lava eel on a fire or range");
				reserve += questItem(packing, ItemID.HOT_FEATHER, "fire feather", "Defeat the Entrana firebird and pick up its feather with compatible gloves");
				reserve += questItem(packing, ItemID.MASTER_THIEF_ARMBAND, "master thieves’ armband", "Claim the armband from your gang leader");
				break;
			case CheckpointId.DS_ORACLE:
			case CheckpointId.DS_THALZAR:
				if (!route.dragon.thalzarSilkUsed)
					reserve += questItemQuantity(packing, ItemID.SILK, 1, "silk", "Buy from the silk trader in Al Kharid");
				if (!route.dragon.thalzarBowlUsed)
					reserve += questItemQuantity(packing, ItemID.BOWL_UNFIRED, 1, "unfired bowl",
						items.ironman ? "Shape soft clay at a pottery wheel at Crafting 8" : "Buy an unfired bowl or shape soft clay at Crafting 8");
				if (!route.dragon.thalzarPotUsed)
					reserve += questItemQuantity(packing, ItemID.LOBSTER_POT, 1, "lobster pot", "Buy from a fishing shop");
				if (!route.dragon.thalzarBombUsed)
					reserve += questItemQuantity(packing, ItemID.WIZARDS_MIND_BOMB, 1, "Wizard’s mind bomb", "Buy from the Rising Sun in Falador");
				break;
			case CheckpointId.DS_LOZAR:
				reserve = wormbrainPack(packing, route, instructions);
				break;
			case CheckpointId.DS_MELZAR:
				if (!route.inDragonMaze())
					reserve = questItem(packing, ItemID.MELZARKEY, "maze key", "Ask the Guildmaster for the key");
				instructions.add("Bring food and combat supplies through the maze, including for the lesser demon.");
				break;
			case CheckpointId.DS_SHIELD:
				reserve = 1;
				break;
			case CheckpointId.DS_BUY_SHIP:
				reserve = coinBudget(packing, 2000, "ship purchase", "Bring coins to buy Klarense’s ship");
				break;
			case CheckpointId.DS_REPAIR:
				reserve = dragonRepairs(packing, route.dragon.hullRepairs, route.members);
				break;
			case CheckpointId.DS_NED:
				if (packing.take(ItemID.DRAGONMAP, 1, "Crandor map") == 0)
				{
					reserve = questItem(packing, ItemID.MAPPART1, "Melzar’s map piece", "Search the chest at the end of Melzar’s Maze");
					reserve += questItem(packing, ItemID.MAPPART2, "Lozar’s map piece", "Obtain it from Wormbrain in Port Sarim jail");
					reserve += questItem(packing, ItemID.MAPPART3, "Thalzar’s map piece", "Search the chest beyond the magic door in the Dwarven Mine");
					instructions.add("Combine the three pieces before giving the map to Ned.");
				}
				break;
			case CheckpointId.DS_SAIL:
			case CheckpointId.DS_SHORTCUT:
			case CheckpointId.DS_VOLCANO:
			case CheckpointId.DS_ELVARG:
				reserve = takeOneOf(packing, List.of(ItemID.ANTIDRAGONBREATHSHIELD), ItemID.ANTIDRAGONBREATHSHIELD,
					"anti-dragon shield", "Ask Duke Horacio in Lumbridge Castle for the shield", true);
				if (stop == LumbridgeTrip.Stop.DS_SAIL && progress == 8 && !route.dragon.shortcut)
				{
					reserve += dragonRepairs(packing, route.dragon.hullRepairs, route.members);
					instructions.add("Repair the rebuilt hull if needed before asking Ned to sail again.");
				}
				instructions.add("Equip the shield before facing Elvarg. Bring food and leave a slot for the head.");
				reserve++;
				break;
			case CheckpointId.DS_FINISH:
				packing.take(ItemID.DRAGON_SLAYER_QIP_ELVARGS_HEAD, 1, "Elvarg’s head");
				break;
			case CheckpointId.ARRAV_START:
				instructions.add("Find an opposite-gang partner through the in-game Shield of Arrav grouping channel before joining a gang.");
				break;
			case CheckpointId.ARRAV_BARAEK:
				reserve = coinBudget(packing, 20, "Baraek’s fee", "Bring 20 coins if you take the Phoenix route");
				break;
			case CheckpointId.ARRAV_JOIN:
				reserve = questItem(packing, ItemID.INTELLIGENCE_REPORT, "intelligence report", "Defeat Jonny the Beard at the Blue Moon Inn");
				break;
			case CheckpointId.ARRAV_STOREROOM:
				reserve = questItem(packing, ItemID.PHOENIXKEY2, "weapon store key",
					items.ironman ? "Have your Phoenix partner use their key on you, then pick it up"
						: "Receive the key from your Phoenix partner");
				reserve += Math.max(0, 2 - packing.take(ItemID.PHOENIX_CROSSBOW, 2, "Phoenix crossbows"));
				instructions.add("Bring food or arrange help for the Weaponsmaster if needed.");
				break;
			case CheckpointId.ARRAV_CROSSBOWS:
				reserve = questItemQuantity(packing, ItemID.PHOENIX_CROSSBOW, 2, "Phoenix crossbows", "Pick up two in the Phoenix weapon storeroom");
				break;
			case CheckpointId.ARRAV_PHOENIX_SHIELD:
				packing.take(ItemID.PHOENIXKEY2, 1, "weapon store key");
				reserve = 1;
				break;
			case CheckpointId.ARRAV_BLACK_SHIELD:
				reserve = 1;
				break;
			case CheckpointId.ARRAV_CURATOR:
				takeAvailableOne(packing, List.of(ItemID.ARRAVSHIELD1, ItemID.ARRAVSHIELD2), "shield half");
				takeAvailableOne(packing, List.of(ItemID.ARRAVCERTIFICATE_LFT, ItemID.ARRAVCERTIFICATE_RHT), "certificate half already held");
				if (route.arrav.guide() == ArravProgress.QUEST) packing.take(ItemID.PHOENIXKEY2, 1, "key for your Black Arm partner");
				reserve = 1;
				instructions.add("Speak to Curator Haig for your halves. If you already handed over the shield, ask about the certificate.");
				break;
			case CheckpointId.ARRAV_TRADE:
			case CheckpointId.ARRAV_COMBINE:
				packing.take(ItemID.ARRAVCERTIFICATE_LFT, 1, "Phoenix certificate half");
				packing.take(ItemID.ARRAVCERTIFICATE_RHT, 1, "Black Arm certificate half");
				if (stop == LumbridgeTrip.Stop.ARRAV_TRADE)
				{
					instructions.add(items.ironman
						? "When together, each player uses their own half on the other player and picks up the half offered."
						: "Exchange one half with your partner. If trading is restricted, each player can use their half on the other.");
					reserve = 1;
				}
				break;
			case CheckpointId.ARRAV_FINISH:
				reserve = questItem(packing, ItemID.ARRAVCERTIFICATE, "combined certificate", "Use the left and right certificate halves together");
				if (items.carried(ItemID.COINS) == 0) reserve++;
				break;
			case CheckpointId.MC_KEEP:
				instructions.add("Bring combat gear and food for Sir Mordred. Leave a slot for bat bones after the fight.");
				reserve = 1;
				break;
			case CheckpointId.MC_BONES:
				reserve = questItem(packing, ItemID.BAT_BONES, "bat bones", "Kill a giant bat outside Keep Le Faye");
				break;
			case CheckpointId.MC_CANDLE:
				if (packing.take(ItemID.BUCKET_WAX, 1, "bucket of wax") == 0)
				{
					reserve = questItem(packing, ItemID.BUCKET_EMPTY, "bucket", "Collect the bucket by the apiary west of Catherby");
					reserve += questItem(packing, ItemID.INSECT_REPELLENT, "insect repellent", "Collect it from the house north of the Catherby bank");
				}
				break;
			case CheckpointId.MC_LADY:
			case CheckpointId.MC_BREAD:
				reserve = questItemQuantity(packing, ItemID.BREAD, 1, "bread", "Buy from a baker or cook bread at Cooking 1");
				break;
			case CheckpointId.MC_WORDS:
			case CheckpointId.MC_RITUAL:
				reserve = takeOneOf(packing, List.of(ItemID.LIT_BLACK_CANDLE, ItemID.UNLIT_BLACK_CANDLE), ItemID.UNLIT_BLACK_CANDLE,
					"black candle", "Trade a bucket of wax to the Catherby Candle Maker", false);
				if (items.carried(ItemID.LIT_BLACK_CANDLE) == 0 && items.banked(ItemID.LIT_BLACK_CANDLE) == 0)
					reserve += questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy a tinderbox from a general store");
				reserve += questItem(packing, ItemID.BAT_BONES, "bat bones", "Kill a giant bat outside Keep Le Faye");
				reserve += excalibur(packing, true);
				break;
			case CheckpointId.MC_CRYSTAL:
				reserve = excalibur(packing, true);
				break;
			case CheckpointId.HG_PRIEST:
				instructions.add("Before boarding, bank weapons, armour and other restricted items from your inventory and equipment.");
				break;
			case CheckpointId.HG_NAPKIN:
				reserve = 1;
				break;
			case CheckpointId.HG_WHISTLES:
				reserve = questItem(packing, ItemID.HOLY_TABLE_NAPKIN, "holy table napkin", "Speak to Galahad at his house near McGrubor’s Wood");
				reserve += Math.max(0, 2 - packing.take(ItemID.MAGIC_WHISTLE, 2, "magic whistles"));
				break;
			case CheckpointId.HG_TITAN:
				reserve = grailWhistles(packing, 2);
				reserve += excalibur(packing, false);
				instructions.add("Bring melee supplies and finish the Titan with Excalibur. Eat between attacks or use a flinch tactic if needed.");
				if (!route.inFirstFisherRealm()) reserve += grailPassage(packing, route.karamjaFare(stop));
				break;
			case CheckpointId.HG_FISHER:
				if (packing.take(ItemID.GRAIL_BELL, 1, "grail bell") == 0) reserve = 1;
				instructions.add("Collect the bell by the wall after finishing the fisherman’s dialogue.");
				break;
			case CheckpointId.HG_FEATHER:
				reserve = 1;
				break;
			case CheckpointId.HG_PERCIVAL:
				reserve = questItem(packing, ItemID.MAGIC_GOLDEN_FEATHER, "magic gold feather", "Speak to King Arthur after meeting the Fisher King");
				reserve += grailWhistles(packing, 2);
				break;
			case CheckpointId.HG_GRAIL:
				if (!route.inRestoredFisherRealm())
				{
					reserve = grailWhistles(packing, 1);
					reserve += grailPassage(packing, route.karamjaFare(stop));
				}
				reserve++;
				break;
			case CheckpointId.HG_FINISH:
				reserve = questItem(packing, ItemID.HOLY_GRAIL, "Holy Grail", "Take it from the restored castle’s east tower in the Fisher Realm");
				break;
			case CheckpointId.BK_LISTEN:
				reserve = fortressUniform(packing, true);
				reserve += questItem(packing, ItemID.CABBAGE, "regular cabbage", "Pick cabbage at the Edgeville Monastery or Falador farm");
				instructions.add("Bring food for the fortress guards. Use an ordinary cabbage for the potion.");
				break;
			case CheckpointId.BK_CABBAGE:
				if (!route.inCamelotFortress()) reserve = fortressUniform(packing, true);
				reserve += questItem(packing, ItemID.CABBAGE, "regular cabbage", "Pick cabbage at the Edgeville Monastery or Falador farm");
				break;
			case CheckpointId.BK_FINISH:
				reserve = items.carried(ItemID.COINS) == 0 ? 1 : 0;
				break;
			case CheckpointId.MURDER_START:
			case CheckpointId.MM_PRINTS:
				murderEvidencePack(packing);
				if (packing.take(ItemID.POT_FLOUR, 1, "pot of flour") == 0)
					reserve += questItem(packing, ItemID.POT_EMPTY, "pot", "Pick up the pot in the mansion kitchen and fill it at the flour barrel");
				instructions.add("Leave space to collect flypaper, the dagger, the suspect’s item and their prints as the guide requests them.");
				break;
			case CheckpointId.MM_POISON:
			case CheckpointId.MM_SUSPECT:
				murderEvidencePack(packing);
				break;
			case CheckpointId.KR_CLUES:
				if (!route.ransomCluesGiven.contains(ItemID.KR_CLUE_NOTE))
					reserve += questItem(packing, ItemID.KR_CLUE_NOTE, "scrap paper", "Pick it up on the ground floor of Sinclair Mansion");
				if (!route.ransomCluesGiven.contains(ItemID.KR_CLUE_FORM))
					reserve += questItem(packing, ItemID.KR_CLUE_FORM, "address form", "Pick it up upstairs in Sinclair Mansion");
				if (!route.ransomCluesGiven.contains(ItemID.KR_CLUE_ARMOUR))
					reserve += questItem(packing, ItemID.KR_CLUE_ARMOUR, "black knight helm clue", "Search the upstairs west bookcase");
				break;
			case CheckpointId.KR_STATUE:
			case CheckpointId.KR_ESCAPE:
				if (takeAvailableOne(packing, List.of(ItemID.LOCKPICK, ItemID.KR_HAIRCLIP), "lockpick or hair clip") == 0)
				{
					reserve = 1;
					instructions.add("Ask a knight in the cell for a lockpick. A supplied Telekinetic Grab cast can also obtain the hair clip.");
				}
				break;
			case CheckpointId.KR_GRAIL:
				reserve = 1;
				break;
			case CheckpointId.KR_SCROLL:
				reserve = Math.max(0, 1 - packing.take(ItemID.FAVOUR_ANIMATE_ROCK, 1, "Animate Rock scroll"));
				instructions.add("Finish Cromperty’s dialogue even if you already have a scroll from One Small Favour.");
				break;
			case CheckpointId.KR_ARTHUR:
				reserve = fortressUniform(packing, true);
				if (!route.inRansomBasement()) reserve += ransomArmour(packing);
				reserve += questItem(packing, ItemID.FAVOUR_ANIMATE_ROCK, "Animate Rock scroll", "Speak to Wizard Cromperty in East Ardougne");
				reserve += questItem(packing, ItemID.HOLY_GRAIL, "Holy Grail", "Take it from the round purple box in the keep");
				reserve += takeOneOf(packing, KingsRansom.GRANITE, ItemID.ENAKH_GRANITE_TINY, "granite",
					"", false, items.ironman ? Action.OBTAIN : Action.BUY);
				break;
			case CheckpointId.KR_UNIFORM:
				reserve = fortressUniform(packing, true);
				if (!route.inRansomBasement())
				{
					reserve += ransomArmour(packing);
				}
				else
				{
					int wornPieces = (int) items.equipment.stream()
						.filter(item -> item.itemId == ItemID.BRONZE_MED_HELM || item.itemId == ItemID.IRON_CHAINBODY).count();
					reserve += wornPieces;
					if (wornPieces > 0) instructions.add("Take off the guard uniform before giving it to Arthur.");
				}
				break;
			case CheckpointId.KR_FINISH:
				reserve = 1;
				break;
			case CheckpointId.KR_LAMP:
				packing.take(ItemID.KR_REWARD_LAMP, 1, "King’s Ransom reward lamp");
				instructions.add("Rub the lamp and choose a skill at base level 50 or higher for 5,000 XP.");
				break;
			case CheckpointId.DORIC_DELIVER:
				Action source = items.ironman ? Action.OBTAIN : Action.BUY;
				reserve = remainingSupply(packing, ItemID.CLAY, 6, "clay", source, items.ironman
					? "Mine clay in the Dwarven Mine at level 1" : "Buy at the Grand Exchange or mine at level 1");
				reserve += remainingSupply(packing, ItemID.COPPER_ORE, 4, "copper ore", source, items.ironman
					? "Mine copper in the Dwarven Mine at level 1" : "Buy at the Grand Exchange or mine at level 1");
				reserve += remainingSupply(packing, ItemID.IRON_ORE, 2, "iron ore", source,
					items.ironman ? route.mining >= 15 ? "Mine iron in the Dwarven Mine"
					: "Obtain iron ore from the dwarves outside the Dwarven Mine, or mine it once you reach level 15"
					: "Buy at the Grand Exchange or mine at level 15");
				break;
			case CheckpointId.DEATH_DRINK:
				reserve = questItem(packing, ItemID.ASGARNIAN_ALE, "Asgarnian ale", "Buy from the bar downstairs");
				break;
			case CheckpointId.PL_MASK:
				reserve = questItemQuantity(packing, ItemID.DWELLBERRIES, 1, "dwellberries", "Pick dwellberries in McGrubor's Wood");
				break;
			case CheckpointId.PL_WATER:
				reserve = questItemQuantity(packing, ItemID.BUCKET_WATER, Math.max(1, 7 - progress),
					"bucket of water", "Fill buckets at a sink or fountain");
				break;
			case CheckpointId.PL_DIG:
				reserve = elfSpade(packing);
				break;
			case CheckpointId.PL_GRILL:
				if (progress < 9) reserve = elfRope(packing, 1);
				break;
			case CheckpointId.PL_JETHICK:
				reserve = elfMask(packing);
				reserve += questItem(packing, ItemID.ELENA_PICTURE, "Elena's picture", "Take the picture from Edmond and Alrena's house");
				break;
			case CheckpointId.PL_BRAVEK:
				if (progress >= 27 || packing.take(ItemID.HANGOVER_CURE, 1, "hangover cure") > 0) break;
				reserve = questItemQuantity(packing, ItemID.SNAPE_GRASS, 1, "snape grass", "Collect snape grass west of the Crafting Guild");
				if (packing.take(ItemID.CHOCOLATY_MILK, 1, "chocolatey milk") == 0)
				{
					reserve += questItemQuantity(packing, ItemID.BUCKET_MILK, 1, "bucket of milk", "Milk a dairy cow with an empty bucket");
					reserve += questItemQuantity(packing, ItemID.CHOCOLATE_DUST, 1, "chocolate dust", "Grind a chocolate bar with a pestle and mortar");
				}
				break;
			case CheckpointId.PL_ELENA:
				packing.take(ItemID.ELENAKEY, 1, "Elena's cell key");
				if (items.carried(ItemID.ELENAKEY) + items.banked(ItemID.ELENAKEY) == 0)
					reserve = questItem(packing, ItemID.WARRANT, "warrant", "Ask Bravek for the warrant after giving him the cure");
				break;
			case CheckpointId.PL_SCROLL:
				instructions.add("Read Edmond's scroll to learn the Ardougne Teleport spell.");
				break;
			case CheckpointId.SONG_DISGUISE:
				reserve = songDisguise(packing, true, instructions);
				break;
			case CheckpointId.SONG_PRISON:
			case CheckpointId.SONG_RESCUE:
				reserve = songDisguise(packing, false, instructions);
				if (stop == LumbridgeTrip.Stop.SONG_RESCUE)
					reserve += questItem(packing, ItemID.SOTE_CHEMICAL_3, "clear liquid", "Search Elena's cabinet for the thick clear liquid");
				break;
			case CheckpointId.SONG_HIDEOUT:
			case CheckpointId.SONG_WEST:
				reserve = mournerOutfit(packing);
				if (stop == LumbridgeTrip.Stop.SONG_HIDEOUT || route.song.foodStoresLeft > 0)
					reserve += questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy a tinderbox from a general store");
				break;
			case CheckpointId.SONG_EAST:
				reserve = songDisguise(packing, false, instructions);
				instructions.add("Wear the Ardougne knight disguise while gathering support in East Ardougne.");
				break;
			case CheckpointId.SONG_UPRISING:
			case CheckpointId.SONG_BASEMENT:
			case CheckpointId.SONG_KNIGHTS:
				instructions.add("Bring combat gear, food and an emergency teleport. Elena can resume the battle if you leave.");
				break;
			case CheckpointId.SONG_FALLS:
				reserve = elfRope(packing, 1) + songOfferings(packing);
				packing.take(ItemID.BAXTORIAN_KEY_WATERFALL_QUEST, 1, "waterfall key");
				break;
			case CheckpointId.SONG_PILLARS:
				if (route.songInFalls())
				{
					// The placement dialogue can consume offerings before the main quest varbit advances.
					instructions.add("Check the placed offerings before replacing supplies. Follow the guide's six pillar clues.");
				}
				else
				{
					reserve = elfRope(packing, 1) + songOfferings(packing);
					instructions.add("If you started the puzzle, check which offerings are already placed before restocking.");
				}
				break;
			case CheckpointId.SONG_BAX:
				if (!route.songInFalls()) reserve = elfRope(packing, 1);
				break;
			case CheckpointId.SONG_PLANT:
				String cadantineSource = route.finished(QuestHelperQuest.HORROR_FROM_THE_DEEP)
					? "Possible drop from dagannoth beneath the Lighthouse, or from Farming contract seed packs"
					: "Obtain from Farming contract seed packs or monster drops such as aberrant spectres";
				reserve = questItemQuantity(packing, ItemID.CADANTINE_SEED, 1, "cadantine seed",
					cadantineSource);
				if (!route.song.canPlantByHand)
					reserve += questItemQuantity(packing, ItemID.DIBBER, 1, "seed dibber", "Buy from a farming shop or collect it from a tool leprechaun");
				break;
			case CheckpointId.SONG_TRAHAEARN:
				if (!route.song.clearedTrahaearnWall) reserve = takePickaxe(packing, route.mining);
				if (route.song.needsTrahaearnTools)
				{
					reserve += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy a hammer from a shop", true);
					reserve += remainingSupply(packing, ItemID.RUNITE_BAR, 1, "runite bar",
						items.ironman ? Action.OBTAIN : Action.BUY, "");
				}
				break;
			case CheckpointId.SONG_POTION:
				reserve = songPotion(packing);
				break;
			case CheckpointId.SONG_LIBRARY:
				reserve = 8;
				instructions.add("Leave eight slots for mirrors and crystals. Bring light gear and run energy supplies.");
				instructions.add("Bring the inversion potion if Arianwyn has not taken it yet.");
				packing.take(ItemID.INVERSION_POTION, 1, "inversion potion");
				break;
			case CheckpointId.SONG_FORGOTTEN:
			case CheckpointId.SONG_ITHELL:
			case CheckpointId.SONG_CADARN:
			case CheckpointId.SONG_CRWYS:
			case CheckpointId.SONG_AMLODD_SEAL:
			case CheckpointId.SONG_MEILYR:
			case CheckpointId.SONG_HEFIN:
			case CheckpointId.SONG_TRAHAEARN_SEAL:
			case CheckpointId.SONG_IORWERTH:
				if (!route.songInLibrary())
				{
					reserve = 8;
					instructions.add("Leave space for the puzzle pieces and return via Amlodd in Lletya. The game saves opened seals.");
				}
				break;
			case CheckpointId.SONG_FIND_CRWYS:
				reserve = takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe",
					"Bring an axe you can use at your Woodcutting level", true);
				break;
			case CheckpointId.SONG_ORB:
				instructions.add("Bring combat supplies for the Iorwerth guards and leave space for the orb of light.");
				break;
			case CheckpointId.SONG_ORB_RETURN:
				if (!route.song.orbDelivered())
				{
					reserve = takeOneOf(packing, List.of(ItemID.SOTE_ORB, ItemID.SOTE_ORB_OF_LIGHT), ItemID.SOTE_ORB,
						"orb of light", "Search the chest in the Iorwerth camp cave after defeating the guards", false);
				}
				break;
			case CheckpointId.SONG_CHILDREN:
			case CheckpointId.SONG_VILLAGE:
				instructions.add("Bring combat supplies for the village fight. Follow the guide through the battle area and back to the children.");
				break;
			case CheckpointId.SONG_STATUE:
				reserve = questItemQuantity(packing, ItemID.LIMESTONEBRICK, 8, "limestone brick", "Buy from the Keldagrim stonemason or chisel limestone at Crafting 12");
				reserve += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy a hammer from a shop", true);
				reserve += takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "Buy from the Sawmill operator", true);
				break;
			case CheckpointId.SONG_DIG_TYRAS:
			case CheckpointId.SONG_DIG_ZUL:
			case CheckpointId.SONG_DIG_PRIF:
				reserve = elfSpade(packing);
				instructions.add("Bring food and antipoison for the Isafdar trails.");
				break;
			case CheckpointId.SONG_MEILYR_FINISH:
				instructions.add("Leave room to remove all equipped items before doing the spin emote.");
				break;
			case CheckpointId.SONG_CAMP:
			case CheckpointId.SONG_EXPLOSIVES:
				reserve = 1;
				instructions.add("Leave one slot for Elena's stack of explosive potions. Bring combat supplies for defending the camp.");
				break;
			case CheckpointId.SONG_HOLES:
				reserve = songExplosives(packing, route.song.holesLeft);
				break;
			case CheckpointId.SONG_DEFEND:
				instructions.add("Bring food and combat supplies. Keep the attackers away from the gate during the defence.");
				break;
			case CheckpointId.SONG_ESSYLLT:
				instructions.add("Bring food and restore potions for Essyllt's stat drain. Use the guide for his attack changes.");
				break;
			case CheckpointId.SONG_SEREN_PREP:
			case CheckpointId.SONG_SEREN:
				instructions.add("Bring magic damage, healing and a teleport out. Restore enough health to survive the special attack.");
				instructions.add("A fast attack can clear healing whirlwinds. Bring prayer supplies if using Protect from Missiles.");
				break;
			case CheckpointId.HERD_OUTFIT:
				reserve = elfFare(packing, 100, "Doctor Orbon charges 100 coins for the protective set");
				break;
			case CheckpointId.HERD_PEN:
				reserve = takeOneOf(packing, List.of(ItemID.PLAGUE_JACKET), ItemID.PLAGUE_JACKET, "protective jacket",
					"Buy the protective set from Doctor Orbon", true);
				reserve += takeOneOf(packing, List.of(ItemID.PLAGUE_TROUSERS), ItemID.PLAGUE_TROUSERS, "protective trousers",
					"Buy the protective set from Doctor Orbon", true);
				reserve += questItem(packing, ItemID.POISONED_FEED, "poisoned feed", "Ask Halgrive for more poisoned feed");
				if (!route.mourning.sheepToHerd.isEmpty())
				{
					reserve += takeOneOf(packing, List.of(ItemID.CATTLEPROD), ItemID.CATTLEPROD, "cattle prod",
						"Pick up the cattle prod in the pen", true);
					instructions.add("Loose sheep: " + String.join(", ", route.mourning.sheepToHerd) + ".");
				}
				break;
			case CheckpointId.HERD_BONES:
				for (var sheep : route.mourning.sheepToIncinerate)
				{
					reserve = Math.max(reserve, questItem(packing, sheep.bones, sheep.colour + " sheep bones",
						"Collect the " + sheep.colour + " sheep bones in the pen"));
				}
				break;
			case CheckpointId.CHOMPY_START:
			case CheckpointId.CHOMPY_ARROWS:
				reserve = chompyArrows(packing, instructions);
				break;
			case CheckpointId.CHOMPY_BAIT:
				reserve = takeOneOf(packing, MourningProgress.BELLOWS, ItemID.EMPTY_OGRE_BELLOWS, "ogre bellows",
					"Search the chest in Rantz's cave", false);
				break;
			case CheckpointId.CHOMPY_HUNT:
				reserve = takeOneOf(packing, List.of(ItemID.OGRE_BOW), ItemID.OGRE_BOW, "ogre bow", "Talk to Rantz for the bow", true);
				if (!equipped(items, List.of(ItemID.OGRE_ARROW)) && packing.takeStack(ItemID.OGRE_ARROW, 4, "ogre arrows") == 0)
					reserve += questItemQuantity(packing, ItemID.OGRE_ARROW, 4, "ogre arrows", "Make them from achey shafts, feathers and wolf bone tips");
				packing.take(ItemID.BLOATED_TOAD, 1, "bloated toad");
				instructions.add("Bring spare arrows and another toad if the bird has despawned.");
				break;
			case CheckpointId.CHOMPY_SEASON:
			case CheckpointId.CHOMPY_COOK:
				reserve = questItem(packing, ItemID.RAW_CHOMPY, "raw chompy", "Hunt and pluck a chompy");
				if (stop == LumbridgeTrip.Stop.CHOMPY_COOK)
					instructions.add("Use the guide to recover the three requested seasonings. They differ by character.");
				break;
			case CheckpointId.CHOMPY_FINISH:
				reserve = questItem(packing, ItemID.COOKED_S_CHOMPY, "seasoned chompy", "Cook the chompy on Rantz's spit-roast");
				break;
			case CheckpointId.ME1_START:
				if (!route.inTirannwn() && route.elves.agility < 56)
					reserve = elfFare(packing, ElfTravel.CHARTER_FARE, "Budget the charter fare from Port Khazard to Port Tyras");
				break;
			case CheckpointId.ME1_DISGUISE:
				reserve = 7;
				instructions.add("The mourner reduces combat stats on the first hit. Bring suitable low-level combat or restore supplies.");
				instructions.add("Bring food if needed.");
				break;
			case CheckpointId.ME1_SOAP:
				reserve = questItem(packing, ItemID.MOURNING_BLOODY_MOURNER_TOP, "bloody mourner top", "Collect the mourner outfit on Arandar");
				reserve += questItemQuantity(packing, ItemID.BUCKET_WATER, 1, "bucket of water", "Fill a bucket at a water source");
				packing.take(ItemID.MOURNING_SOAP, 1, "Tegid's soap");
				break;
			case CheckpointId.ME1_REPAIR:
				reserve = questItem(packing, ItemID.MOURNING_RIPPED_MOURNER_LEGS, "ripped mourner trousers", "Collect the mourner outfit on Arandar");
				reserve += questItemQuantity(packing, ItemID.SILK, 2, "silk", "Buy silk from the Al Kharid silk trader");
				reserve += questItemQuantity(packing, ItemID.FUR, 1, "bear fur", "Defeat a bear near the Outpost and collect its fur");
				break;
			case CheckpointId.ME1_ASSIGN:
			case CheckpointId.ME1_REPORT:
			case CheckpointId.ME1_SECRET:
			case CheckpointId.ME2_KEY:
				reserve = mournerOutfit(packing);
				if (stop == LumbridgeTrip.Stop.ME2_KEY) reserve++;
				if (stop == LumbridgeTrip.Stop.ME1_ASSIGN && progress == 3)
					reserve += questItem(packing, ItemID.MOURNING_MOURNER_MESSAGE, "mourner's letter", "Collect the mourner outfit on Arandar");
				break;
			case CheckpointId.ME1_GNOME:
				reserve = mournerOutfit(packing);
				if (route.mourning.gnome < 5)
					reserve += questItemQuantity(packing, ItemID.FEATHER, 1, "feather", "Buy from a fishing shop or take a chicken drop");
				if (route.mourning.gnome < 9 && !equipped(items, List.of(ItemID.MOURNING_PAINT_GUN)) && items.carried(ItemID.MOURNING_PAINT_GUN) == 0)
				{
					reserve += takeOneOf(packing, List.of(ItemID.TOAD_CRUNCHIES, ItemID.PREMADE_TOAD_CRUNCHIES),
						ItemID.PREMADE_TOAD_CRUNCHIES, "toad crunchies", "Buy premade toad crunchies at the Grand Tree", false);
					reserve += questItemQuantity(packing, ItemID.MAGIC_LOGS, 1, "magic logs", "Chop a magic tree at Woodcutting 75");
					reserve += questItemQuantity(packing, ItemID.LEATHER, 1, "soft leather", "Tan a cowhide into soft leather");
					packing.take(ItemID.MOURNING_PAINT_GUN_BROKEN, 1, "broken device");
				}
				break;
			case CheckpointId.ME1_TOADS:
				reserve = mournerDevice(packing);
				if (!route.mourning.toadsNeeded.isEmpty())
				{
					var bellows = new java.util.ArrayList<>(MourningProgress.BELLOWS);
					for (var paint : route.mourning.toadsNeeded)
					{
						if (packing.take(paint.bellows, 1, paint.colour + " bellows") == 0)
							reserve += questItemQuantity(packing, paint.dye, 1, paint.colour + " dye", "Buy from Oronwen in Lletya");
						else
							bellows.add(paint.bellows);
					}
					if (bellows.size() == MourningProgress.BELLOWS.size())
						reserve += takeOneOf(packing, bellows, ItemID.EMPTY_OGRE_BELLOWS, "ogre bellows",
							"Recover bellows from Rantz's cave", false);
					reserve += route.mourning.toadsNeeded.size();
				}
				break;
			case CheckpointId.ME1_SHEEP:
				reserve = mournerDevice(packing);
				for (var paint : route.mourning.paintNeeded)
					packing.take(paint.toad, 1, paint.colour + " toad");
				instructions.add("Colours still outstanding: "
					+ route.mourning.paintNeeded.stream().map(paint -> paint.colour).collect(Collectors.joining(", ")) + ".");
				break;
			case CheckpointId.ME1_APPLE:
				if (route.mourning.elena < 2)
					reserve = questItem(packing, ItemID.ROTTENAPPLES, "rotten apple", "Pick up an apple outside the Mourner headquarters");
				break;
			case CheckpointId.ME1_MUSH:
				if (packing.take(ItemID.APPLEBARREL_FULL, 1, "barrel of rotten apples") == 0)
					reserve = questItem(packing, ItemID.REGICIDE_BARREL_EMPTY, "empty barrel", "Pick up an empty barrel in the orchard");
				break;
			case CheckpointId.ME1_DISTIL:
				reserve = questItem(packing, ItemID.REGICIDE_BARREL_TAR, "barrel of coal tar", "Collect coal tar in the Poison Waste");
				reserve += questItemQuantity(packing, ItemID.COAL, 10, "coal", "Mine coal at Mining 30 or unnote existing coal at Phials");
				instructions.add("Bring spare coal if you expect the still to overheat. Progress survives running out of coal.");
				break;
			case CheckpointId.ME1_TOXIN:
				reserve = 2;
				if (packing.take(ItemID.MOURNING_TOXIC_NAPHTHA, 1, "toxic naphtha") > 0) break;
				reserve += questItem(packing, ItemID.MOURNING_SIEVE, "Elena's sieve", "Speak to Elena in East Ardougne");
				if (packing.take(ItemID.MOURNING_APPLEBARREL_NAPHTHA_MUSH, 1, "naphtha apple mix") == 0)
				{
					reserve += questItem(packing, ItemID.MOURNING_APPLEBARREL_MUSH, "apple mush", "Press the rotten apples in the orchard");
					reserve += questItem(packing, ItemID.REGICIDE_BARREL_NAPHTHA, "barrel of naphtha", "Distil coal tar at the Rimmington still");
				}
				break;
			case CheckpointId.ME1_POISON:
				int stores = Math.max(0, 2 - route.mourning.foodStores);
				reserve = remainingSupply(packing, ItemID.MOURNING_APPLE_TOXIN, stores, "toxic powder", Action.OBTAIN,
					"Evaporate the toxic naphtha on a range");
				instructions.add("Food stores still needed: " + stores + ".");
				break;
			case CheckpointId.ME2_SAMPLE:
				reserve = (route.inMournerTemple() ? 0 : templeEntrance(packing, route.mourning)) + 2;
				reserve += takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "Buy a chisel at a general store", false);
				break;
			case CheckpointId.ME2_RETURN:
				reserve = questItem(packing, ItemID.MOURNING_CRYSTAL_SAMPLE, "blackened crystal", "Use a chisel on the temple's large crystal");
				break;
			case CheckpointId.ME2_LIGHT1:
			case CheckpointId.ME2_LIGHT2:
			case CheckpointId.ME2_LIGHT3:
			case CheckpointId.ME2_LIGHT4:
			case CheckpointId.ME2_LIGHT5:
			case CheckpointId.ME2_LIGHT6:
			case CheckpointId.ME2_DEATH:
			case CheckpointId.ME2_CHARGE:
			case CheckpointId.ME2_SEAL:
				reserve = templePack(packing, route, stop, instructions);
				break;
			case CheckpointId.BIO_BIRDS:
				reserve = questItem(packing, ItemID.BIRDFEED, "bird feed", "Search Jerico's cupboard");
				reserve += questItem(packing, ItemID.PIGEONS, "pigeon cage", "Pick up a cage behind Jerico's house");
				break;
			case CheckpointId.BIO_OMART:
				reserve = elfMask(packing);
				break;
			case CheckpointId.BIO_POISON:
				reserve = questItem(packing, ItemID.ROTTENAPPLES, "rotten apple", "Pick up a rotten apple by the Mourner headquarters");
				break;
			case CheckpointId.BIO_DISTILLATOR:
				reserve = takeOneOf(packing, List.of(ItemID.DOCTOR_GOWN), ItemID.DOCTOR_GOWN, "medical gown",
					"Search Sarah's cupboard in West Ardougne", true);
				packing.take(ItemID.MOURNERKEYTW, 1, "mourner's key");
				instructions.add("Bring combat supplies if you still need the mourner's key.");
				break;
			case CheckpointId.BIO_ELENA:
				reserve = questItem(packing, ItemID.DISTILLATOR, "distillator", "Search the upstairs crate in Mourner headquarters");
				break;
			case CheckpointId.BIO_CHEMIST:
				reserve = questItem(packing, ItemID.PLAGUESAMPLE, "plague sample", "Ask Elena for a replacement if you lost the sample");
				if (progress < 12)
				{
					reserve += questItem(packing, ItemID.ETHENEA, "Ethenea", "Ask Elena for the chemical");
					reserve += questItem(packing, ItemID.LIQUID_HONEY, "liquid honey", "Ask Elena for the chemical");
					reserve += questItem(packing, ItemID.SULPHURIC_BROLINE, "sulphuric broline", "Ask Elena for the chemical");
				}
				else
				{
					packing.take(ItemID.ETHENEA, 1, "Ethenea");
					packing.take(ItemID.LIQUID_HONEY, 1, "liquid honey");
					packing.take(ItemID.SULPHURIC_BROLINE, 1, "sulphuric broline");
				}
				instructions.add("Walk or use a compatible local route. Teleporting with the volatile chemicals can destroy them.");
				break;
			case CheckpointId.BIO_VARROCK:
				reserve = questItem(packing, ItemID.PLAGUESAMPLE, "plague sample", "Ask Elena for a replacement if needed");
				reserve += questItem(packing, ItemID.TOUCH_PAPER, "touch paper", "Ask the Chemist for a replacement");
				reserve += priestRobes(packing, route.biohazardFreeRobes);
				break;
			case CheckpointId.UP_START:
			case CheckpointId.UP_ENTER:
			case CheckpointId.UP_BRIDGE:
			case CheckpointId.REG_PASS:
				reserve = passBow(packing, route.ranged) + elfRope(packing, 2) + elfSpade(packing);
				instructions.add("Bring spare arrows, food and a teleport out. A plank, bucket and tinderbox are available in the pass.");
				if (stop == LumbridgeTrip.Stop.REG_PASS)
					instructions.add("Bring antipoison for the traps and forest across the pass.");
				break;
			case CheckpointId.UP_ORBS:
				if (route.needsPassRope()) reserve = elfRope(packing, 1);
				packing.take(ItemID.WOODPLANK, 1, "plank");
				instructions.add("Collect a plank inside for the flat-rock traps. Use the guide to resume the grid and orbs.");
				break;
			case CheckpointId.UP_MAZE:
				if (route.thievingLevel() < 50) reserve = elfSpade(packing);
				break;
			case CheckpointId.UP_WITCH:
				reserve = 4;
				instructions.add("Leave four inventory slots for the witch's chest.");
				break;
			case CheckpointId.UP_DOLL:
				reserve = questItem(packing, ItemID.IBANDOLL, "doll of Iban", "Search the witch's chest after returning her cat");
				packing.take(ItemID.BUCKET_EMPTY, 1, "bucket");
				packing.take(ItemID.TINDERBOX, 1, "tinderbox");
				instructions.add("Collect a bucket and tinderbox from the dwarfs if needed, and take food for the cavern.");
				break;
			case CheckpointId.UP_IBAN:
				reserve = questItem(packing, ItemID.IBANDOLL, "imbued doll", "Finish imbuing the doll in the cavern");
				reserve += takeOneOf(packing, List.of(ItemID.ZAMROBETOP), ItemID.ZAMROBETOP, "Zamorak monk top", "Defeat an Iban disciple", true);
				reserve += takeOneOf(packing, List.of(ItemID.ZAMROBEBOTTOM), ItemID.ZAMROBEBOTTOM, "Zamorak monk bottom", "Defeat an Iban disciple", true);
				break;
			case CheckpointId.REG_PENDANT:
				packing.take(ItemID.REGICIDE_CRYSTAL_PENDANT, 1, "crystal pendant");
				break;
			case CheckpointId.REG_GUARD:
			case CheckpointId.REG_TYRAS:
				instructions.add("Bring food and antipoison for the forest. Carry a suitable combat setup for the guard.");
				break;
			case CheckpointId.REG_TAR:
				packing.take(ItemID.REGICIDE_BARREL_EMPTY, 1, "empty barrel");
				instructions.add("Take a barrel from Tyras Camp. A second barrel can save a trip during Mourning's End Part I.");
				break;
			case CheckpointId.REG_STILL:
				reserve = regicideStill(packing, route, instructions);
				break;
			case CheckpointId.REG_ASSEMBLE:
				reserve = regicideAssembly(packing);
				break;
			case CheckpointId.REG_CATAPULT:
				reserve = questItem(packing, ItemID.REGICIDE_BARREL_LID_FUSED, "fused barrel bomb", "Assemble the bomb and attach a strip of cloth");
				reserve += questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy one from the Quartermaster in Tyras Camp before distracting the guard");
				if (!route.regicideRabbitGiven)
					reserve += questItem(packing, ItemID.COOKED_RABBIT, "cooked rabbit", "Catch a rabbit near Tyras Camp and cook it on the nearby fire");
				if (!route.inTirannwn()) reserve += passBow(packing, route.ranged) + elfRope(packing, 2) + elfSpade(packing);
				break;
			case CheckpointId.REG_ARIANWYN:
			case CheckpointId.REG_FINISH:
				reserve = questItem(packing, ItemID.REGICIDE_IORWERTH_MESSAGE, "Iorwerth's message", "Speak to Lord Iorwerth after using the catapult");
				break;
			case CheckpointId.ROV_START:
			case CheckpointId.ROV_ELUNED:
			case CheckpointId.ROV_BLESS:
			case CheckpointId.ROV_FINISH:
				if (!route.inTirannwn() && route.elves.agility < 56)
					reserve = elfFare(packing, ElfTravel.CHARTER_FARE, "Budget the full charter fare from Port Khazard to Port Tyras");
				if (stop == LumbridgeTrip.Stop.ROV_BLESS)
				{
					if (progress < 4)
						reserve += questItem(packing, ItemID.ROVING_OLD_CONSECRATION_SEED, "consecration seed", "Defeat the Moss Guardian");
					else
					{
						reserve++;
						instructions.add("Ask Eluned to replace the seed she already blessed.");
					}
				}
				if (stop == LumbridgeTrip.Stop.ROV_FINISH) reserve++;
				break;
			case CheckpointId.ROV_PEBBLE:
				reserve = 1;
				instructions.add("Leave a slot for Golrie’s pebble.");
				break;
			case CheckpointId.ROV_GUARD:
				reserve = 1;
				if (!route.inGlarialsTomb())
					reserve += questItem(packing, ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST, "Glarial's pebble", "Get a replacement from Golrie in Tree Gnome Village");
				instructions.add("Store weapons, armour and runes before entering Glarial's tomb. Bring food for the unarmed fight.");
				break;
			case CheckpointId.ROV_PLANT:
				reserve = questItem(packing, ItemID.ROVING_NEW_CONSECRATION_SEED, "blessed seed", "Ask Eluned to bless the consecration seed");
				reserve += elfSpade(packing);
				if (!route.pastWaterfallRopeCrossing()) reserve += elfRope(packing, 1);
				if (!route.inRovingBurialChamber())
					reserve += questItem(packing, ItemID.BAXTORIAN_KEY_WATERFALL_QUEST, "waterfall key", "Search the crate in the east room of the Waterfall Dungeon");
				break;
			case CheckpointId.LC_SHAMUS:
				reserve = takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe",
					"Buy a bronze axe or take one from a spawn", true);
				break;
			case CheckpointId.FT2_LAMP:
				instructions.add("Use each carried 2,500 XP lamp on a skill with base level 30 or higher.");
				break;
			case CheckpointId.LC_ENTRANA:
				instructions.add("Deposit weapons and armour before boarding. The monks check worn and carried items.");
				instructions.add("Bring legal spell supplies, food and a teleport out. Find an axe inside the dungeon.");
				break;
			case CheckpointId.LC_BRANCH:
				instructions.add("Bring an escape teleport if returning to the dungeon. You can get a bronze or iron axe from the zombies.");
				break;
			case CheckpointId.LC_STAFF:
				reserve = questItem(packing, ItemID.KNIFE, "knife", "Pick up a knife in the Lumbridge Castle cellar or buy from a shop");
				reserve += questItem(packing, ItemID.DRAMEN_BRANCH, "dramen branch", "Cut a branch from the dramen tree below Entrana");
				break;
			case CheckpointId.LC_FINISH:
				reserve = takeOneOf(packing, List.of(ItemID.DRAMEN_STAFF), ItemID.DRAMEN_STAFF, "dramen staff",
					"Use a knife on a dramen branch at Crafting 31", true);
				break;
			case CheckpointId.FT1_GODFATHER:
			case CheckpointId.FT1_NUFF:
			case CheckpointId.FT2_PERMISSION:
			case CheckpointId.FT2_STEAL:
				reserve = fairyStaff(packing, route);
				break;
			case CheckpointId.FT2_CERT:
			case CheckpointId.FT2_SIGN:
				reserve = fairyStaff(packing, route);
				if (stop == LumbridgeTrip.Stop.FT2_SIGN)
				{
					reserve += questItem(packing, ItemID.FAIRYTALE2_NUFFS_CERTIFICATE, "Nuff's certificate", "Search the shelves in Nuff's room");
				}
				else
				{
					packing.take(ItemID.FAIRYTALE2_NUFFS_CERTIFICATE, 1, "Nuff's certificate");
				}
				break;
			case CheckpointId.FT1_ZANDAR:
				reserve = questItem(packing, ItemID.FAIRY_SYMPTOMS_LIST, "symptoms list", "Ask Fairy Nuff in Zanaris for another copy");
				break;
			case CheckpointId.FT1_SKULL:
				reserve = questItem(packing, ItemID.SPADE, "spade", "Buy a spade or pick one up inside Draynor Manor");
				break;
			case CheckpointId.FT1_MORTIFER:
				reserve = questItem(packing, ItemID.FAIRY_SKULL, "Draynor skull", "Dig at the grave north of Draynor Manor");
				break;
			case CheckpointId.FT1_ENCHANT:
				reserve = ghostspeak(packing);
				reserve += questItem(packing, ItemID.SECATEURS, "secateurs", "Buy from Sarah's farming shop in South Falador");
				for (var ingredient : route.fairyIngredients)
				{
					int id = ingredient.getId();
					boolean tradeable = id != ItemID.CRUSHED_GEMSTONE && id != ItemID.VOLENCIA_MOSS && id != ItemID.RED_VINE_WORM;
					reserve += remainingSupply(packing, id, 1, ingredient.getName(),
						items.ironman || !tradeable ? Action.OBTAIN : Action.BUY, fairyIngredientSource(id));
				}
				if (route.fairyIngredients.size() < 3) instructions.add("Check the quest journal for the three ingredients Mortifer assigned.");
				instructions.add("A filled druid pouch can keep ghasts from spoiling food ingredients.");
				break;
			case CheckpointId.FT1_FIGHT:
				reserve = fairyStaff(packing, route);
				reserve += takeOneOf(packing, List.of(ItemID.FAIRY_ENCHANTED_SECATEURS), ItemID.FAIRY_ENCHANTED_SECATEURS,
					"magic secateurs", "Ask the Nature Spirit to enchant the secateurs", true);
				instructions.add("Bring food for Tanglefoot. Only magic secateurs can damage it.");
				break;
			case CheckpointId.FT1_FINISH:
				reserve = fairyStaff(packing, route);
				reserve += questItem(packing, ItemID.FAIRY_QUEEN_SECATEURS, "queen's secateurs", "Collect the Tanglefoot drop");
				break;
			case CheckpointId.FT2_HIDEOUT:
			case CheckpointId.FT2_NUFF:
			case CheckpointId.FT2_ESSENCE:
			case CheckpointId.FT2_FLOWER:
			case CheckpointId.FT2_CLAW:
			case CheckpointId.FT2_QUEEN:
			case CheckpointId.FT2_FINISH:
				reserve = fairyStaff(packing, route);
				reserve += questItem(packing, ItemID.FAIRYTALE2_NUFFS_CERTIFICATE, "Nuff's certificate", "Collect it from Nuff's room in Zanaris");
				if (stop == LumbridgeTrip.Stop.FT2_NUFF)
				{
					reserve += questItem(packing, ItemID.FAIRY_QUEEN_SECATEURS2, "queen's secateurs", "Pickpocket the Fairy Godfather");
				}
				if (stop == LumbridgeTrip.Stop.FT2_CLAW) instructions.add("Bring combat supplies for goraks. Protection prayers do not work against them.");
				if (stop == LumbridgeTrip.Stop.FT2_QUEEN) reserve += takeOneOf(packing, MAGIC_ESSENCE, ItemID._1DOSEMAGICESS,
					"magic essence", "Make magic essence after returning the secateurs to Fairy Nuff", false);
				break;
			case CheckpointId.FT2_POTION:
				if (progress < 72 || packing.take(ItemID.FAIRYTALE2_STARFLOWERVIAL, 1, "unfinished magic essence") == 0)
				{
					reserve = questItem(packing, ItemID.VIAL_WATER, "vial of water", "Fill a vial at a water source or buy one from a shop");
					reserve += questItem(packing, ItemID.FAIRYTALE2_FLOWER_HERBS, "star flower", "Pick a flower on the cosmic plane, CKP");
				}
				if (packing.take(ItemID.FAIRYTALE2_GROUND_GORAK_CLAWS, 1, "gorak claw powder") == 0)
				{
					reserve += questItem(packing, ItemID.FAIRYTALE2_GORAK_CLAWS, "gorak claws", "Defeat goraks on their plane, DIR");
					reserve += questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from an herblore shop");
				}
				break;
			case CheckpointId.DEATH_DICE:
				reserve = trollCoins(packing, 101, "Harold's wager after the optional Blurberry special");
				instructions.add("A Blurberry special can help with Harold's dice game. Bring spare coins if gambling normally.");
				break;
			case CheckpointId.DEATH_IOU:
				reserve = questItem(packing, ItemID.DEATH_IOU, "IOU", "Win Harold's dice game");
				break;
			case CheckpointId.DEATH_LOCK:
				reserve = questItem(packing, ItemID.DEATH_COMBINATION, "combination", "Read Harold's IOU");
				break;
			case CheckpointId.DEATH_PATH:
			case CheckpointId.DEATH_SPIKES:
				reserve = questItem(packing, ItemID.IRON_BAR, "iron bar", "Smelt iron ore at Smithing 15 or buy a bar from a shop");
				if (stop == LumbridgeTrip.Stop.DEATH_SPIKES)
				{
					reserve += questItem(packing, ItemID.DEATH_ENTRANCECERT, "certificate", "Get the certificate from Denulth");
					reserve += takeOneOf(packing, ItemCollections.CLIMBING_BOOTS.getItems(), ItemID.DEATH_CLIMBINGBOOTS,
						"climbing boots", "Ask Tenzing for climbing boots", false);
				}
				break;
			case CheckpointId.DEATH_MAP:
				reserve = questItem(packing, ItemID.DEATH_SPIKEDBOOTS, "spiked boots", "Take climbing boots and an iron bar to Dunstan");
				reserve += questItemQuantity(packing, ItemID.BREAD, 10, "bread", "Buy bread or cook bread dough on a range at Cooking 1");
				reserve += questItemQuantity(packing, ItemID.TROUT, 10, "cooked trout", "Catch trout at Fishing 20 and cook them at Cooking 15");
				break;
			case CheckpointId.DEATH_FINISH:
				reserve = questItem(packing, ItemID.DEATH_COMBINATION, "combination", "Keep the combination from Harold's IOU");
				reserve += questItem(packing, ItemID.DEATH_SECRETWAYMAP, "secret route map", "Bring Tenzing the spiked boots and food");
				break;
			case CheckpointId.TS_DAD:
			case CheckpointId.TS_GENERAL:
				instructions.add("Bring suitable combat gear and food. Consider Protect from Missiles for the thrower trolls.");
				if (stop == LumbridgeTrip.Stop.TS_DAD) reserve = trollBoots(packing);
				break;
			case CheckpointId.TS_RESCUE:
				if (progress < 30)
				{
					reserve = questItem(packing, ItemID.TROLL_KEY_PRISON, "prison key", "Defeat a Troll General");
				}
				instructions.add("Keep any cell keys already owned. Bring combat supplies if fighting the guards.");
				packing.take(ItemID.TROLL_KEY_GODRIC, 1, "Godric's cell key");
				packing.take(ItemID.TROLL_KEY_EADGAR, 1, "Eadgar's cell key");
				break;
			case CheckpointId.EAD_FIRST:
			case CheckpointId.EAD_COOK:
			case CheckpointId.EAD_IDEA:
			case CheckpointId.ROMANCE_START:
				reserve = trollBoots(packing);
				break;
			case CheckpointId.EAD_ZOO:
				if (items.carried(ItemID.EADGAR_ALCO_CHUNKS) + items.banked(ItemID.EADGAR_ALCO_CHUNKS) > 0)
				{
					packing.take(ItemID.EADGAR_ALCO_CHUNKS, 1, "alcoholic pineapple chunks");
					break;
				}
				reserve = questItem(packing, ItemID.VODKA, "vodka", "Buy vodka for 5 coins from Heckel Funch in the Grand Tree");
				if (packing.take(ItemID.PINEAPPLE_CHUNKS, 1, "pineapple chunks") == 0)
				{
					reserve += questItem(packing, ItemID.PINEAPPLE, "pineapple", "Buy a pineapple for 2 coins from Heckel Funch in the Grand Tree");
					reserve += questItem(packing, ItemID.KNIFE, "knife", "Use a knife on the pineapple to make chunks");
				}
				break;
			case CheckpointId.EAD_PARROT:
			case CheckpointId.EAD_RACK:
			case CheckpointId.EAD_MAN:
				reserve = questItem(packing, ItemID.EADGAR_DRUNK_PARROT, "parrot", "Recover the parrot at the current step in the quest guide");
				break;
			case CheckpointId.EAD_SUPPLIES:
				reserve = questItem(packing, ItemID.EADGAR_DIRTY_DRUID_ROBE, "dirty robe", "Ask Tegid in Taverley");
				reserve += questItemQuantity(packing, ItemID.GRAIN, 10, "grain", "Pick wheat from a field");
				reserve += questItemQuantity(packing, ItemID.RAW_CHICKEN, 5, "raw chicken", "Kill chickens or buy from a food shop");
				reserve += questItemQuantity(packing, ItemID.LOGS, 1, "logs", "Bring one ordinary log for the disguise");
				if (progress >= 60) instructions.add("Check the quest journal for any ingredients Eadgar already accepted.");
				break;
			case CheckpointId.EAD_POTION:
				reserve = trollPotion(packing);
				instructions.add("The nearby troll fire can dry the thistle without a tinderbox or logs.");
				break;
			case CheckpointId.EAD_DISTRACT:
				reserve = questItem(packing, ItemID.EADGAR_FAKE_MAN, "fake man", "Speak to Eadgar with the parrot");
				break;
			case CheckpointId.EAD_FETCH:
				reserve = 1;
				break;
			case CheckpointId.EAD_GOUTWEED:
				reserve = 1 + questItem(packing, ItemID.EADGAR_TROLL_STOREROOM_KEY, "storeroom key",
					"Search the kitchen drawers after Burntmeat tells you about the key");
				break;
			case CheckpointId.EAD_FINISH:
				reserve = questItem(packing, ItemID.EADGAR_GOUTWEED_HERB, "goutweed", "Take goutweed from the stronghold storeroom");
				break;
			case CheckpointId.ROMANCE_SLED:
				reserve = takeOneOf(packing, List.of(ItemID.MAPLE_LOGS, ItemID.YEW_LOGS), ItemID.MAPLE_LOGS, "maple or yew logs",
					items.ironman ? "Chop maple at Woodcutting 45 or yew at 60" : "Buy maple or yew logs at the Grand Exchange", false);
				reserve += questItem(packing, ItemID.IRON_BAR, "iron bar", "Smelt iron ore at Smithing 15 or buy a bar from a shop");
				reserve += questItem(packing, ItemID.ROPE, "rope", "Buy rope from Ned in Draynor Village");
				break;
			case CheckpointId.ROMANCE_WAX:
				reserve = questItem(packing, ItemID.TROLLROMANCE_TOBOGGON, "sled", "Bring Dunstan an iron bar, rope and maple or yew logs");
				if (packing.take(ItemID.TROLLROMANCE_WAX, 1, "prepared sled wax") == 0)
				{
					reserve += questItem(packing, ItemID.SWAMP_TAR, "swamp tar", "Pick up swamp tar in Lumbridge Swamp");
					reserve += questItem(packing, ItemID.BUCKET_WAX, "bucket of wax", "Use insect repellent, then a bucket, on a hive west of Catherby");
					reserve += questItem(packing, ItemID.CAKE_TIN, "cake tin", "Buy a cake tin from a general store such as the one in Port Sarim");
				}
				break;
			case CheckpointId.ROMANCE_FLOWER:
				reserve = takeOneOf(packing, List.of(ItemID.TROLLROMANCE_TOBOGGON_WAXED), ItemID.TROLLROMANCE_TOBOGGON_WAXED,
					"waxed sled", "Wax the sled Dunstan made", true);
				break;
			case CheckpointId.ROMANCE_UG:
				reserve = questItem(packing, ItemID.TROLLROMANCE_RARE_FLOWER, "trollweiss", "Take the sled down the Trollweiss slope");
				break;
			case CheckpointId.ROMANCE_ARRG:
				instructions.add("Bring suitable combat gear and food for Arrg. Use the guide to find the safespot.");
				break;
			case CheckpointId.ROMANCE_FINISH:
				reserve = 7;
				instructions.add("Leave seven inventory slots for Ug’s uncut gems.");
				break;
			case CheckpointId.GOBLIN_DYES:
				reserve = goblinDyes(packing, route, progress, instructions);
				break;
			case CheckpointId.GOBLIN_ORANGE:
				if (packing.take(ItemID.GOBLIN_ARMOUR_ORANGE, 1, "orange goblin mail") == 0)
				{
					if (packing.take(ItemID.ORANGEDYE, 1, "orange dye") == 0)
					{
						packing.take(ItemID.REDDYE, 1, "red dye");
						packing.take(ItemID.YELLOWDYE, 1, "yellow dye");
						instructions.add("Mix red and yellow dye before using the result on the mail.");
					}
					reserve = remainingSupply(packing, ItemID.GOBLIN_ARMOUR, 1, "brown goblin mail",
						Action.OBTAIN, "Search the crates in Goblin Village");
				}
				break;
			case CheckpointId.GOBLIN_BLUE:
				if (packing.take(ItemID.GOBLIN_ARMOUR_DARKBLUE, 1, "blue goblin mail") == 0)
				{
					packing.take(ItemID.BLUEDYE, 1, "blue dye");
					reserve = remainingSupply(packing, ItemID.GOBLIN_ARMOUR, 1, "brown goblin mail",
						Action.OBTAIN, "Search the crates in Goblin Village");
				}
				break;
			case CheckpointId.GOBLIN_FINISH:
				reserve = questItem(packing, ItemID.GOBLIN_ARMOUR, "brown goblin mail", "Search the crates in Goblin Village")
					+ 1;
				break;
			case CheckpointId.ERNEST_GAUGE:
				if (packing.take(ItemID.POISONED_FISH_FOOD, 1, "poisoned fish food") == 0)
				{
					packing.take(ItemID.FISH_FOOD, 1, "fish food");
					packing.take(ItemID.POISON, 1, "poison");
					instructions.add("If the fountain still has piranhas, collect the fish food upstairs and the poison from the north-west room.");
				}
				reserve = 2;
				break;
			case CheckpointId.ERNEST_TUBE:
				if (packing.take(ItemID.CLOSET_KEY, 1, "closet key") == 0)
				{
					packing.take(ItemID.SPADE, 1, "spade");
					instructions.add("Take the spade in the east room if needed, then search the compost heap for the key.");
				}
				reserve = 1;
				break;
			case CheckpointId.ERNEST_OIL:
				reserve = 1;
				break;
			case CheckpointId.ERNEST_FINISH:
				reserve = questItem(packing, ItemID.PRESSURE_GAUGE, "pressure gauge", "Recover it from the fountain")
					+ questItem(packing, ItemID.RUBBER_TUBE, "rubber tube", "Open the locked ground-floor room with the compost heap key")
					+ questItem(packing, ItemID.OIL_CAN, "oil can", "Solve the basement levers and collect the can");
				instructions.add("Veronica can reissue the 500 XP lamp after completion.");
				break;
			case CheckpointId.ERNEST_LAMP:
			case CheckpointId.ROMEO_LAMP:
				instructions.add("Use the carried 500 XP lamp on a skill of your choice.");
				break;
			case CheckpointId.ROMEO_JULIET:
				reserve = 1;
				break;
			case CheckpointId.ROMEO_LETTER:
				reserve = questItem(packing, ItemID.JULIETMESSAGE, "Juliet's letter", "Speak to Juliet upstairs");
				break;
			case CheckpointId.ROMEO_APOTHECARY:
				reserve = questItem(packing, ItemID.CADAVABERRIES, "cadava berries", "Pick them south-east of Varrock near the mine");
				break;
			case CheckpointId.ROMEO_POTION:
				reserve = questItem(packing, ItemID.CADAVA, "cadava potion", "Bring cadava berries to the Varrock Apothecary");
				break;
			case CheckpointId.ROMEO_FINISH:
				reserve = 1;
				instructions.add("Romeo can reissue the 500 XP lamp after completion.");
				break;
			case CheckpointId.REST_AMULET:
				if (items.bankAccess && items.bank.isEmpty()) instructions.add("Check your bank for the Ghostspeak amulet first.");
				reserve = 1;
				break;
			case CheckpointId.REST_SKULL:
				reserve = 1;
				break;
			case CheckpointId.REST_GHOST:
				reserve = ghostspeak(packing);
				break;
			case CheckpointId.REST_FINISH:
				reserve = questItem(packing, ItemID.GHOSTSKULL, "ghost's skull", "Recover it from the Wizards' Tower basement altar");
				break;
			case CheckpointId.PIP_GUARDIAN:
				instructions.add("Bring melee or ranged gear and food if needed. The guardian is immune to Magic.");
				break;
			case CheckpointId.PIP_DREZEL:
				instructions.add("Bring combat gear for the Monk of Zamorak and leave room for the golden key.");
				reserve = absentSlots(items, ItemID.PIPKEY_GOLD);
				break;
			case CheckpointId.PIP_KEYS:
				reserve = takeOneOf(packing, List.of(ItemID.PIPKEY_IRON, ItemID.PIPKEY_GOLD), ItemID.PIPKEY_GOLD,
					"golden or iron key", "Recover a golden key from a Monk of Zamorak in the temple", false);
				// The key and water continue into the coffin step.
			case CheckpointId.PIP_COFFIN:
				reserve += takeOneOf(packing, List.of(ItemID.BUCKET_BLESSEDWATER, ItemID.BUCKET_MURKYWATER, ItemID.BUCKET_EMPTY),
					ItemID.BUCKET_EMPTY, "bucket or prepared water", "Pick up a bucket at Varrock Palace or buy one from the general store", false);
				break;
			case CheckpointId.PIP_LOAD_ONE:
			case CheckpointId.PIP_LOAD_TWO:
			case CheckpointId.PIP_ESSENCE:
			case CheckpointId.PIP_MAUSOLEUM:
				reserve = priestEssence(packing, route.morytania, instructions);
				break;
			case CheckpointId.PIP_REWARD:
				reserve = 1;
				break;
			case CheckpointId.PIP_BLESS:
				instructions.add("Ask Drezel in the mausoleum for permission to cross the barrier.");
				break;
			case CheckpointId.NATURE_START:
				reserve = ghostspeak(packing) + 6;
				instructions.add("Leave six slots for Drezel’s pies.");
				break;
			case CheckpointId.NATURE_FILLIMAN:
			case CheckpointId.NATURE_MIRROR:
			case CheckpointId.NATURE_JOURNAL:
			case CheckpointId.NATURE_OFFER:
			case CheckpointId.NATURE_RITUAL:
				reserve = ghostspeak(packing);
				if (stop == LumbridgeTrip.Stop.NATURE_MIRROR) reserve += absentSlots(items, ItemID.BOWL_EMPTY_FILLIMAN, ItemID.MIRROR);
				if (stop == LumbridgeTrip.Stop.NATURE_JOURNAL) reserve += absentSlots(items, ItemID.FILLIMAN_JOURNAL);
				if (stop == LumbridgeTrip.Stop.NATURE_RITUAL)
				{
					reserve += takeOneOf(packing, List.of(ItemID.BLOOM_SPELL, ItemID.USED_BLOOM_SPELL), ItemID.BLOOM_SPELL,
						"Bloom spell card", "Recover it from Filliman", false) + 1;
					if (items.carried(ItemID.USED_BLOOM_SPELL) > 0 && items.carried(ItemID.MORTMYREMUSHROOM) == 0)
						instructions.add("If the fungus rotted before you placed it, ask Filliman for another Bloom scroll.");
				}
				break;
			case CheckpointId.NATURE_SICKLE:
				reserve = ghostspeak(packing)
					+ takeOneOf(packing, List.of(ItemID.SILVER_SICKLE, ItemID.SILVER_SICKLE_BLESSED), ItemID.SILVER_SICKLE,
						"silver sickle", items.ironman ? "Craft at 18 Crafting with a silver bar and sickle mould at a furnace"
							: "Buy from the Grand Exchange or craft with a silver bar and sickle mould at 18 Crafting", false)
					+ 1;
				break;
			case CheckpointId.NATURE_GHASTS:
				reserve = questItem(packing, ItemID.SILVER_SICKLE_BLESSED, "blessed sickle", "Return to the Nature Spirit")
					+ takeOneOf(packing, List.of(ItemID.DRUID_POUCH, ItemID.DRUID_POUCH_EMPTY), ItemID.DRUID_POUCH_EMPTY,
						"druid pouch", "Recover one in the grotto", false);
				instructions.add("Bring a weapon and Prayer points for Bloom. Fill the pouch, then reveal and defeat the remaining ghasts.");
				break;
			case CheckpointId.AHOY_START:
			case CheckpointId.AHOY_RETURN:
			case CheckpointId.AHOY_FINISH:
				reserve = ghostspeak(packing) + portTokens(packing, route.morytania, 0);
				if (stop == LumbridgeTrip.Stop.AHOY_FINISH) reserve++;
				break;
			case CheckpointId.AHOY_NECRO:
				reserve = ghostspeak(packing);
				break;
			case CheckpointId.AHOY_COMMAND:
				reserve = takeOneOf(packing, List.of(ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED), ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED,
					"enchanted Ghostspeak amulet", "Have the Old Crone enchant the amulet, then wear it", true);
				break;
			case CheckpointId.AHOY_TEA:
				reserve = ghostspeak(packing);
				if (route.morytania.owns(ItemID.CHINACUP_OF_NETTLETEA_MILKY) || route.morytania.owns(ItemID.BOWL_NETTLETEA_MILKY))
				{
					reserve += takeOneOf(packing, List.of(ItemID.CHINACUP_OF_NETTLETEA_MILKY, ItemID.BOWL_NETTLETEA_MILKY),
						ItemID.BOWL_NETTLETEA_MILKY, "milky nettle tea", "Add milk to prepared nettle tea", false);
				}
				else
				{
					reserve += questItem(packing, ItemID.BUCKET_MILK, "bucket of milk", "Milk a dairy cow using an empty bucket");
					reserve += takeOneOf(packing, List.of(ItemID.CHINACUP_OF_NETTLETEA, ItemID.BOWL_NETTLETEA), ItemID.BOWL_NETTLETEA,
						"nettle tea", "Pick nettles while wearing gloves, add them to a bowl of water and cook it", false);
				}
				instructions.add("Use the crone's porcelain cup. The guide follows the tea ingredients already combined.");
				break;
			case CheckpointId.AHOY_SHIP:
				reserve = 3;
				if (route.morytania.needsModelShip())
				{
					if (route.morytania.owns(ItemID.AHOY_TOY_BOAT_REPAIRED))
					{
						reserve += questItem(packing, ItemID.AHOY_TOY_BOAT_REPAIRED, "repaired model ship", "Repair the Old Crone’s model ship");
					}
					else
					{
						reserve += questItem(packing, ItemID.AHOY_TOY_BOAT, "model ship", "Speak to the Old Crone for the model ship");
						reserve += questItem(packing, ItemID.KNIFE, "knife", "Take one from a general store");
						reserve += questItem(packing, ItemID.SILK, "silk", "Buy silk from the Al Kharid silk trader");
						if (packing.take(ItemID.COSTUMENEEDLE, 1, "costume needle") == 0)
						{
							reserve += questItem(packing, ItemID.NEEDLE, "needle", "Buy one from a crafting shop");
							reserve += remainingStackSupply(packing, ItemID.THREAD, 1, "thread", Action.OBTAIN, "Buy it from a crafting shop");
						}
					}
					instructions.add("Bring red, yellow and blue dye for the model flags. The guide shows which mixtures to use.");
				}
				instructions.add("Use the guide for the map pieces and bring gear for the giant lobster.");
				break;
			case CheckpointId.AHOY_ISLAND:
				reserve = ghostspeak(packing) + questItem(packing, ItemID.SPADE, "spade", "Buy one at a general store")
					+ questItem(packing, ItemID.AHOY_MAP_COMPLETE, "treasure map", "Assemble the map scraps from the wreck")
					+ 1;
				if (!route.morytania.onDragontooth())
				{
					reserve += portTokens(packing, route.morytania, route.morytania.charos ? 10 : 25);
					if (route.morytania.charos)
					{
						reserve += takeOneOf(packing, List.of(ItemID.RING_OF_CHAROS_UNLOCKED), ItemID.RING_OF_CHAROS_UNLOCKED,
							"Ring of Charos (a)", "Wear it to receive the reduced boat fare", true);
					}
				}
				break;
			case CheckpointId.AHOY_MANUAL:
				reserve = ghostspeak(packing) + portTokens(packing, route.morytania, 0)
					+ takeOneOf(packing, List.of(ItemID.OAK_LONGBOW_SIGNED, ItemID.OAK_LONGBOW), ItemID.OAK_LONGBOW,
						"oak longbow", "Fletch and string a bow at 25 Fletching, or buy one at a ranged shop", false) + 1;
				break;
			case CheckpointId.AHOY_ROBES:
				reserve = ghostspeak(packing) + portTokens(packing, route.morytania, 0) + 2;
				instructions.add("Bring a bucket of slime. Follow the guide for the bedsheet, petition and bone key.");
				break;
			case CheckpointId.AHOY_CHARM:
				reserve = ghostspeak(packing) + questItem(packing, ItemID.AHOY_BOOK_OF_HARICANTO, "Book of Haricanto", "Dig on Dragontooth Island")
					+ questItem(packing, ItemID.AHOY_TRANSLATION_MANUAL, "translation manual", "Return to Ak-Haranu with the signed bow")
					+ questItem(packing, ItemID.AHOY_ROBES_OF_NECROVARUS, "mystical robes", "Return to the chest above the Ectofuntus");
				break;
			case CheckpointId.HISTORY_MERCHANT:
				reserve = 1;
				break;
			case CheckpointId.HISTORY_DIG:
				reserve = questItem(packing, ItemID.MAKINGHISTORY_KEY, "enchanted key", "Speak to the Ardougne silver merchant")
					+ questItem(packing, ItemID.SPADE, "spade", "Buy one at a general store") + 1;
				break;
			case CheckpointId.HISTORY_DROALAK:
			case CheckpointId.HISTORY_MELINA:
				reserve = ghostspeak(packing) + portTokens(packing, route.morytania, 0)
					+ questItem(packing, ItemID.STRUNG_SAPPHIRE_AMULET, "unenchanted sapphire amulet",
						"Craft at 24 Crafting with gold, sapphire and an amulet mould, then string it with a ball of wool");
				break;
			case CheckpointId.HISTORY_SCROLL:
				reserve = ghostspeak(packing) + portTokens(packing, route.morytania, 0) + 1;
				break;
			case CheckpointId.HISTORY_EVIDENCE:
				if (route.morytania.needsHistoryJournal())
					reserve += questItem(packing, ItemID.MAKINGHISTORY_JOURNAL, "journal", "Find the chest with Erin’s enchanted key");
				if (route.morytania.needsHistoryScroll())
					reserve += questItem(packing, ItemID.MAKINGHISTORY_SCROLL1, "Droalak’s scroll", "Return to Droalak after delivering the sapphire amulet");
				break;
			case CheckpointId.HISTORY_KING:
				reserve = questItem(packing, ItemID.MAKINGHISTORY_LETTER1, "Jorral's letter", "Ask Jorral for his letter to King Lathas");
				break;
			case CheckpointId.HISTORY_FINISH:
				reserve = questItem(packing, ItemID.MAKINGHISTORY_LETTER2, "the king's reply", "Return to King Lathas for the reply");
				break;
			case CheckpointId.DRUID_CAULDRON:
			case CheckpointId.DRUID_HAND_IN:
				boolean kourendMeat = route.inKourend();
				reserve = ritualMeat(packing, ItemID.RAW_RAT_MEAT, ItemID.ENCHANTED_RAT_MEAT, "rat meat",
					kourendMeat ? "Collect from a giant rat north of Land’s End" : "Kill a giant rat south-east of Varrock")
					+ ritualMeat(packing, ItemID.RAW_BEAR_MEAT, ItemID.ENCHANTED_BEAR_MEAT, "bear meat",
						kourendMeat ? "Collect from a bear near Land’s End" : "Kill a bear south-east of Varrock")
					+ ritualMeat(packing, ItemID.RAW_BEEF, ItemID.ENCHANTED_BEEF, "beef",
						kourendMeat ? "Collect from a cow in northern Hosidius" : "Kill a cow at the Lumbridge farm")
					+ ritualMeat(packing, ItemID.RAW_CHICKEN, ItemID.ENCHANTED_CHICKEN, "chicken",
						kourendMeat ? "Collect from a chicken near Land’s End" : "Kill a chicken at the Lumbridge farm");
				if (stop == LumbridgeTrip.Stop.DRUID_CAULDRON)
				{
					instructions.add("Use the guide to get past the armour guarding the cauldron.");
				}
				break;
			case CheckpointId.JUNGLE_SNAKE_RETURN:
				reserve = jungleHerb(packing, ItemID.SNAKE_WEED, ItemID.UNIDENTIFIED_SNAKE_WEED, "snake weed", "Search the marshy vine");
				break;
			case CheckpointId.JUNGLE_PALM_RETURN:
				reserve = jungleHerb(packing, ItemID.ARDRIGAL, ItemID.UNIDENTIFIED_ARDRIGAL, "ardrigal", "Search a coastal palm tree");
				break;
			case CheckpointId.JUNGLE_SOIL:
				instructions.add("Bring food or antipoison as needed for the tribesmen.");
				reserve = 1;
				break;
			case CheckpointId.JUNGLE_SOIL_RETURN:
				reserve = jungleHerb(packing, ItemID.SITO_FOIL, ItemID.UNIDENTIFIED_SITO_FOIL, "sito foil", "Search the scorched earth");
				break;
			case CheckpointId.JUNGLE_MOSS_RETURN:
				reserve = jungleHerb(packing, ItemID.VOLENCIA_MOSS, ItemID.UNIDENTIFIED_VOLENCIA_MOSS, "volencia moss", "Search rocks at the mine");
				break;
			case CheckpointId.JUNGLE_PURSE:
				instructions.add("Bring food if needed to pass the aggressive jogres.");
				reserve = 1;
				break;
			case CheckpointId.JUNGLE_PURSE_RETURN:
				reserve = jungleHerb(packing, ItemID.ROGUES_PURSE, ItemID.UNIDENTIFIED_ROGUES_PURSE, "rogue's purse",
					"Search the fungus in the Pothole Dungeon. Use the herb from the wall for Trufitus");
				break;
			case CheckpointId.JUNGLE_SNAKE:
			case CheckpointId.JUNGLE_PALM:
			case CheckpointId.JUNGLE_MOSS:
			case CheckpointId.SHILO_START:
				reserve = 1;
				break;
			case CheckpointId.SHILO_BELT:
				reserve = questItem(packing, ItemID.MOSOL_WAMPUM_BELT, "wampum belt", "Ask Mosol Rei outside Shilo Village");
				break;
			case CheckpointId.SHILO_FISSURE:
				if (progress <= 3)
				{
					reserve += questItem(packing, ItemID.SPADE, "spade", "Buy one from the Tai Bwo Wannai general store");
				}
				if (progress <= 4)
				{
					reserve += takeOneOf(packing, List.of(ItemID.TORCH_LIT, ItemID.LIT_CANDLE), ItemID.TORCH_LIT,
						"lit torch or candle", "Buy a torch or candle from the local store and light it with a tinderbox", false);
				}
				reserve += questItem(packing, ItemID.ROPE, "rope", "Buy rope from a general store");
				break;
			case CheckpointId.SHILO_SCROLLS:
				reserve = absentSlots(items, ItemID.ZQBERVIRIUSSCROLL, ItemID.ZQRASHILIYIASCROLL, ItemID.ZQZADIMUSBONES);
				instructions.add("Bring food for the undead. Follow the guide for the scrolls, corpse and cavern exit.");
				break;
			case CheckpointId.SHILO_BURY:
				reserve = questItem(packing, ItemID.ZQZADIMUSBONES, "Zadimus's corpse", "Recover it from Ah Za Rhoon")
					+ questItem(packing, ItemID.ZQBERVIRIUSSCROLL, "tattered scroll", "Search the loose rocks")
					+ questItem(packing, ItemID.ZQRASHILIYIASCROLL, "crumpled scroll", "Search the old sacks");
				break;
			case CheckpointId.SHILO_CAIRN:
				reserve = questItem(packing, ItemID.ZQBONESHARD, "bone shard", "Recover it after burying Zadimus")
					+ questItem(packing, ItemID.CHISEL, "chisel", "Buy one from the local general store")
					+ remainingSupply(packing, ItemID.BRONZECRAFTWIRE, 1, "bronze wire", items.ironman ? Action.OBTAIN : Action.BUY,
						items.ironman ? "Smith a bronze bar into wire with a hammer at Smithing 4"
							: "Buy at the Grand Exchange or smith it from a bronze bar");
				instructions.add("Read both scrolls and keep the quest items. Leave room for the Cairn Isle tomb items.");
				reserve += absentSlots(items, ItemID.ZQBEVSWORD) + 2;
				break;
			case CheckpointId.SHILO_DOOR:
				if (items.carried(ItemID.ZQBONEKEY) + items.banked(ItemID.ZQBONEKEY) > 0)
					packing.take(ItemID.ZQBONEKEY, 1, "bone key");
				else
					reserve = questItem(packing, ItemID.CHISEL, "chisel", "Buy one from the local general store")
						+ questItem(packing, ItemID.ZQBONESHARD, "bone shard", "Bury Zadimus to recover the shard, then carve it into the key");
				// The tomb supplies are needed whether the key is made outside or already carried.
			case CheckpointId.SHILO_OFFERING:
				reserve += takeOneOf(packing, List.of(ItemID.ZQDEADBEADS), ItemID.ZQDEADBEADS,
					"Beads of the Dead", "Craft them from bone beads and bronze wire", true);
				reserve += remainingSupply(packing, ItemID.BONES, 3, "bones", Action.OBTAIN,
					"Collect regular bones from chickens south of Trufitus");
				instructions.add("Bring gear and food for the three Nazastarool forms, and equip the Beads of the Dead.");
				break;
			case CheckpointId.SHILO_FIGHT:
				reserve = 1;
				if (!route.inRashiliyiaTomb())
				{
					reserve += questItem(packing, ItemID.ZQBONEKEY, "bone key", "Use the key to re-enter Rashiliyia’s tomb");
					reserve += takeOneOf(packing, List.of(ItemID.ZQDEADBEADS), ItemID.ZQDEADBEADS,
						"Beads of the Dead", "Equip the necklace to pass the gate", true);
				}
				instructions.add("Bring gear and food for all three Nazastarool forms. Follow the guide for the dolmen safespot.");
				break;
			case CheckpointId.SHILO_FINISH:
				reserve = questItem(packing, ItemID.ZQCORPSE, "Rashiliyia's corpse", "Collect it after defeating Nazastarool");
				break;
			case CheckpointId.FAVOUR_FORESTER:
			case CheckpointId.FAVOUR_BRIAN_BACK:
				reserve = 1;
				break;
			case CheckpointId.FAVOUR_BRIAN:
				reserve = questItem(packing, ItemID.FAVOUR_JUNGLEFORESTERAXE_BLUNT, "blunt axe", "Ask the jungle forester");
				break;
			case CheckpointId.FAVOUR_HORVIK:
				reserve = favourBar(packing, ItemID.STEEL_BAR, 3, "steel bar");
				break;
			case CheckpointId.FAVOUR_TEA:
				if (items.carried(ItemID.CUP_GUTHIX_REST_3) > 0 || items.banked(ItemID.CUP_GUTHIX_REST_3) > 0)
				{
					packing.take(ItemID.CUP_GUTHIX_REST_3, 1, "Guthix rest(3)");
				}
				else if (progress < 85)
				{
					instructions.add("Check the guide for which herbs are already in the cup. A fresh cup needs two guam, one marrentill and one harralander.");
					if (progress == 80)
					{
						Action action = items.ironman ? Action.OBTAIN : Action.BUY;
						reserve = 1 + remainingSupply(packing, ItemID.GUAM_LEAF, 2, "guam leaf", action, "")
							+ remainingSupply(packing, ItemID.MARENTILL, 1, "marrentill", action, "")
							+ remainingSupply(packing, ItemID.HARRALANDER, 1, "harralander", action, "");
					}
				}
				break;
			case CheckpointId.FAVOUR_LIGHTS:
				reserve = 1 + questItem(packing, ItemID.CHISEL, "chisel", "Buy one from a general store");
				instructions.add("Use the gems from the landing lights. Bring replacements only for gems that are lost or crushed.");
				break;
			case CheckpointId.FAVOUR_SLAGILITH:
				reserve = takePickaxe(packing, route.mining) + remainingSupply(packing, ItemID.PIGEONS, 5,
					"pigeon cages", Action.OBTAIN, "Take five cages behind Jerico's house in East Ardougne");
				instructions.add("Use the pickaxe against Slagilith and bring food.");
				break;
			case CheckpointId.FAVOUR_VANE:
				if (progress < 185)
				{
					reserve = takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy one at a general store", true);
					instructions.add("Check the guide for the vane pieces still needing repair. A complete repair uses one steel, bronze and iron bar.");
					if (progress < 180)
					{
						reserve += favourBar(packing, ItemID.STEEL_BAR, 1, "steel bar")
							+ favourBar(packing, ItemID.BRONZE_BAR, 1, "bronze bar")
							+ favourBar(packing, ItemID.IRON_BAR, 1, "iron bar");
					}
					else
					{
						reserve += repairVaneBar(packing, ItemID.FAVOUR_DIRECTIONALS_BROKEN, ItemID.STEEL_BAR, "steel bar")
							+ repairVaneBar(packing, ItemID.FAVOUR_ORNAMENT_BROKEN, ItemID.BRONZE_BAR, "bronze bar")
							+ repairVaneBar(packing, ItemID.FAVOUR_PILLAR_BROKEN, ItemID.IRON_BAR, "iron bar");
					}
				}
				break;
			case CheckpointId.FAVOUR_GANG:
				instructions.add("Bring combat gear and food for Hammerspike's three gang members.");
				break;
			case CheckpointId.FAVOUR_POT:
				reserve = takeOneOf(packing, List.of(ItemID.FAVOUR_AIRTIGHT_POT, ItemID.POTLID, ItemID.POTLID_UNFIRED, ItemID.SOFTCLAY),
					ItemID.SOFTCLAY, "pot lid, airtight pot or soft clay", "Use the soft clay from Tassie or add water to clay", false);
				break;
			case CheckpointId.FAVOUR_HORVIK_BACK:
				reserve = remainingSupply(packing, ItemID.PIGEONS, 5, "pigeon cages", Action.OBTAIN,
					"Take five cages behind Jerico's house in East Ardougne");
				if (progress < 245)
				{
					reserve += questItem(packing, ItemID.FAVOUR_BREATHING_SALTS, "breathing salts", "Collect them from the Apothecary")
						+ questItem(packing, ItemID.FAVOUR_HERBAL_TINCTURE, "herbal tincture", "Collect it from the Apothecary with the airtight pot");
				}
				break;
			case CheckpointId.FAVOUR_SETH_BACK:
				reserve = remainingSupply(packing, ItemID.FAVOUR_CHICKEN_CAGE, 5, "chicken cages", Action.OBTAIN, "Ask Horvik to prepare the cages");
				break;
			case CheckpointId.FAVOUR_FORESTER_BACK:
				reserve = questItem(packing, ItemID.FAVOUR_JUNGLEFORESTERAXE_SHARP, "sharpened axe", "Collect it from Brian");
				break;
			case CheckpointId.FAVOUR_FINISH:
				reserve = 2;
				if (items.carried(ItemID.FAVOUR_KEY_RING) == 0 && items.banked(ItemID.FAVOUR_KEY_RING) == 0)
				{
					// The delivered log can free a slot before Yanni awards the key ring and lamps.
					packing.take(ItemID.FAVOUR_MAHOGANY_LOG, 1, "red mahogany");
					instructions.add("Bring the red mahogany from the forester if Yanni still needs the log.");
				}
				break;
			case CheckpointId.FAVOUR_LAMPS:
				int lamps = items.carried(ItemID.THOSF_REWARD_LAMP);
				if (lamps > 0)
				{
					packing.take(ItemID.THOSF_REWARD_LAMP, lamps, "One Small Favour reward lamp");
					instructions.add("Spend each remaining lamp on an eligible skill for 10,000 XP.");
				}
				else
				{
					instructions.add("Check the quest journal and speak to Yanni if you still need to collect or replace a lamp.");
				}
				break;
			case CheckpointId.PORC_CAVE:
				if (progress < 15)
				{
					reserve = questItem(packing, ItemID.ROPE, "rope", "Buy rope from a general store");
				}
				break;
			case CheckpointId.PORC_SPRIA:
				reserve = 1;
				break;
			case CheckpointId.PORC_FIGHT:
				reserve += takeOneOf(packing, List.of(ItemID.SLAYER_REINFORCED_GOGGLES), ItemID.SLAYER_REINFORCED_GOGGLES,
					"reinforced goggles", "Ask Spria for the goggles, then equip them", true);
				instructions.add("Wear the reinforced goggles and bring food for Sourhog.");
				// The foot is cut with the same knife or blade prepared before this trip.
			case CheckpointId.PORC_TROPHY:
				reserve += 1 + takeOneOf(packing, List.of(ItemID.KNIFE, ItemID.BRONZE_SCIMITAR, ItemID.IRON_SCIMITAR,
					ItemID.STEEL_SCIMITAR, ItemID.MITHRIL_SCIMITAR, ItemID.ADAMANT_SCIMITAR, ItemID.RUNE_SCIMITAR,
					ItemID.DRAGON_SCIMITAR, ItemID.BRONZE_LONGSWORD, ItemID.IRON_LONGSWORD, ItemID.STEEL_LONGSWORD,
					ItemID.MITHRIL_LONGSWORD, ItemID.ADAMANT_LONGSWORD, ItemID.RUNE_LONGSWORD, ItemID.DRAGON_LONGSWORD),
					ItemID.KNIFE, "knife or suitable slashing weapon", "Take a knife from a general store", true);
				break;
			case CheckpointId.PORC_SARAH_RETURN:
				reserve = questItem(packing, ItemID.PORCINE_SOURHOG_TROPHY, "Sourhog foot", "Cut the foot from the Sourhog");
				reserve = Math.max(reserve, items.carried(ItemID.COINS) > 0 ? 0 : 1);
				break;
			case CheckpointId.PROM_CREST:
			case CheckpointId.PROM_LETTER:
				reserve = 1;
				break;
			case CheckpointId.PROM_KNIGHTS:
				reserve = 1 + questItem(packing, ItemID.VMQ2_CREST, "Varlamore crest", "Ask Ennius or Furia at the palace");
				instructions.add("Bring two combat styles or a poison-capable weapon for the knight, and food as needed.");
				break;
			case CheckpointId.PROM_DELIVER:
				if (progress == 28)
				{
					reserve = questItem(packing, ItemID.VMQ2_INCRIMINATING_LETTER, "incriminating letter",
						"Search the southern chest upstairs at Kualti Headquarters");
				}
				break;
			case CheckpointId.PROM_RENU:
				reserve = progress == 36
					? questItem(packing, ItemID.VMQ2_QUETZAL_FEED, "Renu's feed", "Ask Regulus Cento for the quest feed") : 1;
				break;
			case CheckpointId.PROM_CULTISTS:
				instructions.add("Bring usable combat gear and food for the eight cultists.");
				break;
			case CheckpointId.MOON_NAGUA:
				instructions.add("Bring a usable weapon and food for the Sulphur Nagua.");
				break;
			case CheckpointId.MOON_CAMPS:
				reserve = 5;
				instructions.add("Collect the hammer, saw and construction supplies inside Neypotzli.");
				break;
			case CheckpointId.MOON_TALISMANS:
				if (progress < 16)
					reserve = questItem(packing, ItemID.WATER_TALISMAN, "water talisman", "Return to Jessamine")
						+ questItem(packing, ItemID.EARTH_TALISMAN, "earth talisman", "Return to Jessamine");
				else
					reserve = questItem(packing, ItemID.ENCHANTED_WATER_TALISMAN, "enchanted water talisman", "Return to Nahta")
						+ questItem(packing, ItemID.ENCHANTED_EARTH_TALISMAN, "enchanted earth talisman", "Return to Nahta");
				break;
			case CheckpointId.MOON_WARDEN:
				reserve = questItem(packing, ItemID.INFUSED_WATER_TALISMAN, "infused water talisman",
					"Return to the Cam Torum blacksmith")
					+ questItem(packing, ItemID.INFUSED_EARTH_TALISMAN, "infused earth talisman",
						"Return to the Cam Torum blacksmith");
				break;
			case CheckpointId.MOON_RITUAL:
				int scales = progress < 24
					? questItem(packing, ItemID.PMOON_FISH_SCALES, "bream scales", "") : 0;
				int tail = progress < 25
					? questItem(packing, ItemID.PMOON_LIZARD_TAIL, "moss lizard tail", "") : 0;
				int paste = progress < 26
					? questItem(packing, ItemID.MOONLIGHT_GRUB_PASTE, "moonlight grub paste", "") : 0;
				reserve = scales + tail + paste;
				if (scales > 0) reserve += questItem(packing, ItemID.BIG_NET, "big fishing net", "");
				if (scales + tail > 0) reserve += questItem(packing, ItemID.KNIFE, "knife", "");
				if (tail > 0) reserve += questItem(packing, ItemID.ROPE, "rope", "");
				if (paste > 0) reserve += questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "");
				break;
			case CheckpointId.MOON_BOSSES:
				instructions.add("Use stab for Eclipse, slash for Blood and crush for Blue. Bring high-defence armour and use campsite supplies.");
				break;
			case CheckpointId.SHAD_TRAIL:
				reserve = 1;
				if (progress < 9)
				{
					reserve += takeOneOf(packing, ShadowsOfCustodia.TRAIL_RODS, ItemID.FISHING_ROD, "fishing rod", "", false);
				}
				break;
			case CheckpointId.SHAD_WALL:
				if (!route.custodiaWallDone)
				{
					reserve += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
						"", true);
					reserve += remainingSupply(packing, ItemID.MAPLE_LOGS, 4, "maple logs",
						items.ironman ? Action.OBTAIN : Action.BUY, "");
				}
				if (!route.custodiaBowsDone)
				{
					reserve += remainingSupply(packing, ItemID.WILLOW_LONGBOW, 4, "strung willow longbows", Action.BUY, "");
				}
				break;
			case CheckpointId.SHAD_FIGHT:
				instructions.add("Bring a usable weapon and food for the three creatures. Use Protect from Melee if available.");
				break;
			case CheckpointId.HEART_INN:
				if (progress < 14)
				{
					reserve = coinBudget(packing, 30, "coins", "Bring 30 coins for the room");
				}
				break;
			case CheckpointId.HEART_FIRST:
				reserve = 4;
				break;
			case CheckpointId.HEART_SECOND:
			case CheckpointId.HEART_FOURTH:
				instructions.add("Bring a usable weapon, food and Prayer restoration for the combat trial.");
				break;
			case CheckpointId.HEART_ROBES:
				reserve = 4;
				break;
			case CheckpointId.HEART_TEMPLE:
				reserve = emissaryRobes(packing);
				break;
			case CheckpointId.HEART_RUINS:
				if (progress < 60)
				{
					reserve = takePickaxe(packing, route.mining, "Take the pickaxe from the barrel in the ruins");
				}
				instructions.add("Bring combat gear, food and Prayer restoration before entering the ruins.");
				break;
			case CheckpointId.HEART_STATUES:
				reserve = 4;
				break;
			case CheckpointId.HEART_BOSS:
				instructions.add("Bring combat gear, food and Prayer restoration for the frost nagua.");
				break;
			case CheckpointId.PATH_GOLRIE:
				instructions.add("If you still use the old dungeon, search the crate for the key to Golrie's room.");
				break;
			case CheckpointId.PATH_MONOLITHS:
				reserve = 6;
				instructions.add("Leave room for the discs and storeroom items. Follow the guide through the monoliths.");
				break;
			case CheckpointId.PATH_MACHINE:
				reserve = 4;
				instructions.add("Follow the device puzzle, then make the crystal chime at the singing bowl.");
				break;
			case CheckpointId.PATH_LONGRAMBLE:
				reserve += takeOneOf(packing, grappleCrossbows(route.ranged), ItemID.XBOWS_CROSSBOW_BRONZE,
					"wieldable crossbow", "", true);
				reserve += takeOneOf(packing, List.of(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE),
					ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE, "mith grapple", "", true);
				reserve += crystalChime(packing);
				break;
			case CheckpointId.PATH_CHIME:
				reserve = crystalChime(packing);
				break;
			case CheckpointId.PATH_SEWER:
				reserve = crystalChime(packing) + takeOneOf(packing, ItemCollections.EAR_PROTECTION.getItems(),
					ItemID.SLAYER_EARMUFFS, "ear protection", "", true);
				instructions.add("Bring food and combat gear for the three warped terrorbirds.");
				break;
			case CheckpointId.PATH_HAZELMERE:
				reserve = 4;
				instructions.add("Keep four slots free for the fixed-skill magic lamps.");
				break;
			case CheckpointId.PATH_LAMPS:
				route.heldPathLamps.entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(lamp ->
					instructions.add("Rub the " + lamp.getKey().getName() + " lamp for " + lamp.getValue() + " XP."));
				break;
			case CheckpointId.DAWN_TEMPLE:
				reserve = 2 + emissaryRobes(packing);
				instructions.add("Wear the Emissary outfit and prepare for combat in the temple.");
				break;
			case CheckpointId.DAWN_ENFORCER:
				instructions.add("Bring a weapon and enough food for the enforcer. Protection prayers are unavailable in this fight.");
				reserve = 1;
				break;
			case CheckpointId.DAWN_HIDEOUT:
				if (progress < 17)
				{
					reserve += takeOneOf(packing, TheFinalDawn.DOG_TREATS, ItemID.BONES, "bones or meat",
						"Bring ordinary bones or suitable raw or cooked meat for the dog", false);
				}
				break;
			case CheckpointId.DAWN_JANUS:
				if (progress < 23)
				{
					reserve += questItem(packing, ItemID.KNIFE, "knife", "Use the knife available in the hideout");
				}
				reserve += 2;
				break;
			case CheckpointId.DAWN_GALNA:
				if (progress <= 31)
				{
					reserve = questItem(packing, ItemID.BEER, "beer", "Search the shelf in the Cam Torum basement");
				}
				break;
			case CheckpointId.DAWN_KEYSTONE:
			case CheckpointId.DAWN_CRYPT:
			case CheckpointId.DAWN_ENNIUS:
			case CheckpointId.DAWN_METZLI:
				instructions.add("Bring food, Prayer restoration and suitable combat gear before entering the encounter.");
				break;
			case CheckpointId.DAWN_TONALI:
				reserve = 6;
				instructions.add("Use the local puzzle supplies. Keep combat gear for the remaining fights.");
				break;
			case CheckpointId.DAWN_FINISH:
				reserve = 2;
				instructions.add("Leave room for the Arkan blade and the Final Dawn lamp.");
				break;
			case CheckpointId.ISLE_START:
				if (!route.finished(com.questhelper.questinfo.QuestHelperQuest.TWILIGHTS_PROMISE))
				{
					int fare = route.aldarinFare();
					reserve = coinBudget(packing, fare, "coins", "Antonia charges 20 coins per crossing between Aldarin and the Sunset Coast");
				}
				break;
			case CheckpointId.ISLE_UNIFORM:
				reserve = progress < 8 ? 2
					: takeOneOf(packing, List.of(ItemID.DOTI_BUTLERUNIFORM), ItemID.DOTI_BUTLERUNIFORM,
						"butler shirt", "Recover the uniform from the Aldarin wardrobe", true)
						+ takeOneOf(packing, List.of(ItemID.DOTI_BUTLERUNIFORM_LEGS), ItemID.DOTI_BUTLERUNIFORM_LEGS,
							"butler trousers", "Recover the uniform from the Aldarin wardrobe", true);
				instructions.add("The Head Butler holds your outside items during the villa investigation.");
				break;
			case CheckpointId.ISLE_EVIDENCE:
			case CheckpointId.ISLE_THEATRE:
				reserve = 3;
				break;
			case CheckpointId.MEAT_SUPPLY:
				instructions.add("Bring food and gear for the Dire Wolf Alpha and its pups.");
				break;
			case CheckpointId.MEAT_LELIA:
				reserve = progress < 14 ? 2 : remainingSupply(packing, ItemID.MAG_COLOSSEUM_KEBAB,
					progress < 16 ? 2 : 1, "Colosseum test kebab", Action.OBTAIN, "Quest supply from Emelio");
				instructions.add("Take the test kebabs from Emelio to Lelia at the Colosseum.");
				break;
			case CheckpointId.MEAT_ARENA:
				if (progress == 18)
					reserve = remainingSupply(packing, ItemID.MAG_COLOSSEUM_KEBAB, 1, "Colosseum test kebab",
						Action.OBTAIN, "Quest supply from Emelio");
				instructions.add("Bring food and gear for the Minotaur.");
				break;
			case CheckpointId.EGG_HELP:
				reserve = scrambledCompanionPack(packing, route);
				break;
			case CheckpointId.EGG_GATHER:
				reserve = 3;
				instructions.add("Bring food and suitable dragonfire protection for the egg collection.");
				break;
			case CheckpointId.FROG_PAD:
				if (progress < 12)
					reserve = takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe", "", true);
				break;
			case CheckpointId.FROG_PLUSH:
				reserve = 1;
				break;
			case CheckpointId.FROG_PLANT:
				reserve = remainingSupply(packing, ItemID.FROG_QUEST_PLUSHY, 1, "plush toy", Action.OBTAIN, "");
				break;
			default:
				break;
		}
		var pandemoniumReturn = route.pandemoniumRecovery(stop);
		if (stop.quest == QuestHelperQuest.THE_GOLEM || stop.quest == QuestHelperQuest.SHADOW_OF_THE_STORM)
			reserve += ancientDesertApproach(packing, route, stop);
		if (pandemoniumReturn != null)
			reserve += coinBudget(packing, pandemoniumReturn.coins, "Pandemonium passage", "Pay a Port Sarim sailor for the return crossing");
		// These quests combine their own crossing costs with other payments at the stop.
		int fare = stop.quest == QuestHelperQuest.ALFRED_GRIMHANDS_BARCRAWL || stop.quest == QuestHelperQuest.THE_GENERALS_SHADOW
			? 0 : route.karamjaFare(stop);
		reserve += coinBudget(packing, rockSpend, "Dondakan route coins", "Bring the required River Kelda fare and any ammo mould payment.");
		if (fare > 0)
		{
			reserve += coinBudget(packing, fare, "coins", "The Karamja ferry costs 30 coins");
		}
		packing.cookingSlots = reserve;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent(), instructions);
	}

	private static int scrambledCompanionPack(TripPacking packing, RegionalRoute route)
	{
		int reserve = 0;
		boolean repairCart = route.scrambledKauayotl < 3;
		if (repairCart || route.scrambledAcatzin < 4)
			reserve += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "", true);
		if (repairCart)
		{
			reserve += takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "", true)
				+ remainingSupply(packing, ItemID.WOODPLANK, 2, "planks", Action.OBTAIN, "");
			int remainingNails = 6;
			for (int nails : ItemCollections.NAILS.getItems())
			{
				remainingNails -= packing.takeStack(nails, remainingNails, "nails");
				if (remainingNails == 0) break;
			}
			if (remainingNails > 0)
			{
				packing.entries.add(new Entry(Action.OBTAIN, ItemID.NAILS_IRON, remainingNails, "nails", ""));
				if (packing.items.carried(ItemID.NAILS_IRON) + packing.items.banked(ItemID.NAILS_IRON) == 0) reserve++;
			}
		}
		if (route.scrambledNezketi < 7)
			reserve += takeOneOf(packing, List.of(ItemID.CUP_DAMIANA_TEA, ItemID.BOWL_DAMIANA_TEA, ItemID.BOWL_DAMIANA_WATER,
				ItemID.BOWL_WATER, ItemID.BOWL_EMPTY), ItemID.BOWL_WATER, "tea supplies", "", false);
		return reserve;
	}

	private static int catMilk(TripPacking packing, boolean acceptBottomless)
	{
		return takeOneOf(packing, acceptBottomless ? List.of(ItemID.BUCKET_MILK, ItemID.BOTTOMLESS_MILK_BUCKET_FILLED)
			: List.of(ItemID.BUCKET_MILK), ItemID.BUCKET_MILK, "bucket of milk", "Use a bucket on a dairy cow", false);
	}

	private static int seasonedFish(TripPacking packing)
	{
		if (packing.take(ItemID.SEASONED_SARDINE, 1, "seasoned sardine") > 0) return 0;
		return questItemQuantity(packing, ItemID.RAW_SARDINE, 1, "raw sardine", "Catch using a fishing rod and bait or buy from a fish shop")
			+ questItem(packing, ItemID.DOOGLELEAVES, "doogle leaves", "Pick the red leaves south of Gertrude’s house and use them on the raw sardine");
	}

	private static int catCompanion(TripPacking packing, RegionalRoute route)
	{
		if (route.cats.follower) return 0;
		return takeOneOf(packing, ItemCollections.CATS.getItems(), ItemID.KITTENOBJECT, "cat or kitten",
			"Check the bank or ask Gertrude for a replacement kitten", false);
	}

	private static int takeCatspeak(TripPacking packing)
	{
		return takeOneOf(packing, CatQuestProgress.CAT_AMULETS, ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK,
			"catspeak amulet", "Ask the Sphinx for a replacement while your cat follows you", true);
	}

	private static int embalmingPack(TripPacking packing, RegionalRoute route, boolean includeWillow)
	{
		int reserve = 0;
		if (!route.cats.sapGiven)
			reserve += questItem(packing, ItemID.ICS_LITTLE_SAP_BUCKET, "bucket of sap",
				"Use a knife on an evergreen tree with an empty bucket in your backpack");
		if (!route.cats.linenGiven && packing.take(ItemID.ICS_LITTLE_LINEN, 1, "linen") == 0)
			reserve += coinBudget(packing, 30, "linen payment", "Bring 30 coins for Raetul in Sophanem");
		if (!route.cats.saltGiven)
		{
			if (includeWillow)
			{
				if (takeAvailableOne(packing, List.of(ItemID.SLAYER_BAG_OF_SALT, ItemID.ICS_LITTLE_PILEOFSALT), "salt") == 0)
					reserve += questItemQuantity(packing, ItemID.BUCKET_EMPTY, 1, "empty bucket for salt",
						"Fill it at the salt lake and dry the water at Sophanem’s suntrap, or buy a bag of salt from a Slayer Master");
			}
			else reserve += takeOneOf(packing, List.of(ItemID.SLAYER_BAG_OF_SALT, ItemID.ICS_LITTLE_PILEOFSALT),
				ItemID.SLAYER_BAG_OF_SALT, "salt", "Buy a bag from a Slayer Master or dry salt water at the suntrap", false);
		}
		if (includeWillow && !route.cats.logsGiven)
			reserve += questItemQuantity(packing, ItemID.WILLOW_LOGS, 1, "willow log", "Chop a willow at Woodcutting 30 or obtain a willow log from a source you can use");
		return reserve;
	}

	private static int ectoOfferings(TripPacking packing, int offerings, List<String> instructions)
	{
		int bonemeal = 0;
		for (int pot : List.of(ItemID.POT_BONEMEAL, ItemID.POT_BONEMEAL_BIG, ItemID.POT_BONEMEAL_BAT, ItemID.POT_BONEMEAL_DRAGON))
			bonemeal += packing.take(pot, offerings - bonemeal, "prepared bonemeal");
		int grind = offerings - bonemeal;
		int reserve = 0;
		if (grind > 0)
		{
			reserve += questItemQuantity(packing, ItemID.POT_EMPTY, grind, "empty pots", "Buy pots from a general store");
			int bones = 0;
			for (int bone : List.of(ItemID.BONES, ItemID.BIG_BONES, ItemID.BAT_BONES, ItemID.DRAGON_BONES))
				bones += packing.take(bone, grind - bones, "bones to grind");
			if (bones < grind)
			{
				packing.entries.add(new Entry(Action.OBTAIN, ItemID.BONES, grind - bones, "ordinary bones",
					"Collect ordinary bones from creatures such as chickens"));
				reserve += grind - bones;
			}
		}
		int slime = packing.take(ItemID.BUCKET_ECTOPLASM, offerings, "buckets of slime");
		if (slime < offerings)
			reserve += questItemQuantity(packing, ItemID.BUCKET_EMPTY, offerings - slime, "empty buckets",
				"Buy buckets from a general store and fill them at the slime pool below the Ectofuntus");
		instructions.add("Ask a ghost disciple for any unclaimed tokens first. Each new offering uses one pot of bonemeal and one bucket of slime for five tokens.");
		return reserve;
	}

	private static int stackableSource(TripPacking packing, int id, int amount, String name, String source)
	{
		if (amount == 0) return 0;
		int taken = packing.takeStack(id, amount, name);
		if (taken == amount) return 0;
		packing.entries.add(new Entry(Action.OBTAIN, id, amount - taken, name, source));
		return taken == 0 ? 1 : 0;
	}

	private static int calebFish(TripPacking packing)
	{
		var action = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		int reserve = 0;
		for (var fish : CrestProgress.CALEB_FISH)
			reserve += remainingSupply(packing, fish.cooked, 1, "cooked " + fish.name, action, "");
		return reserve;
	}

	private static int crestBlastRunes(TripPacking packing)
	{
		var worn = packing.items;
		int reserve = runeSupply(packing, ItemID.DEATHRUNE, 4, "death runes");
		// Wind, Water and Earth use three air runes each. Fire Blast uses four.
		if (!equipped(worn, ItemCollections.AIR_STAFF.getItems())) reserve += runeSupply(packing, ItemID.AIRRUNE, 13, "air runes");
		if (!equipped(worn, ItemCollections.WATER_STAFF.getItems())) reserve += runeSupply(packing, ItemID.WATERRUNE, 3, "water runes");
		if (!equipped(worn, ItemCollections.EARTH_STAFF.getItems())) reserve += runeSupply(packing, ItemID.EARTHRUNE, 4, "earth runes");
		if (!equipped(worn, ItemCollections.FIRE_STAFF.getItems())) reserve += runeSupply(packing, ItemID.FIRERUNE, 5, "fire runes");
		return reserve;
	}

	private static int crestRubies(TripPacking packing, int quantity, List<String> instructions)
	{
		int missing = quantity - packing.take(ItemID.RUBY, quantity, "cut ruby");
		if (missing == 0) return 0;
		int uncut = packing.take(ItemID.UNCUT_RUBY, missing, "uncut ruby");
		int reserve = 0;
		if (uncut > 0 || packing.items.ironman)
		{
			reserve += questItem(packing, ItemID.CHISEL, "chisel", "Buy a chisel from a general or Crafting shop");
			instructions.add("Cut the uncut rubies before making the jewellery.");
		}
		missing -= uncut;
		if (missing == 0) return reserve;
		if (packing.items.ironman)
		{
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.UNCUT_RUBY, missing, "uncut ruby",
				"Use rubies from Misthalin Mystery or Troll Romance, or mine gem rocks in Shilo Village if unlocked"));
		}
		else
		{
			packing.entries.add(new Entry(Action.BUY, ItemID.RUBY, missing, "cut ruby", "Buy cut rubies at the Grand Exchange"));
		}
		return reserve + missing;
	}

	private static int runeSupply(TripPacking packing, int id, int amount, String name)
	{
		int taken = packing.takeStack(id, amount, name);
		if (taken == amount) return 0;
		packing.entries.add(new Entry(Action.OBTAIN, id, amount - taken, name,
			packing.items.ironman ? "Buy from a rune shop that stocks these runes or obtain them through Runecraft or drops"
				: "Buy from the Grand Exchange or a rune shop that stocks these runes"));
		return taken == 0 ? 1 : 0;
	}

	private static int legendsJungle(TripPacking packing)
	{
		return legendsJungle(packing, false);
	}

	private static int legendsJungle(TripPacking packing, boolean yommiAxe)
	{
		List<Integer> axes = yommiAxe ? List.of(ItemID.RUNE_AXE, ItemID.DRAGON_AXE, ItemID.INFERNAL_AXE, ItemID.INFERNAL_AXE_EMPTY)
			: ItemCollections.AXES.getItems();
		return takeOneOf(packing, List.of(ItemID.THKARAMJAMAPCOMP, ItemID.THKARAMJAMAP), ItemID.THKARAMJAMAP,
			"Radimus notes", "Get the notes from Radimus Erkle at the Legends’ Guild", false)
			+ takeOneOf(packing, axes, yommiAxe ? ItemID.RUNE_AXE : ItemID.BRONZE_AXE, yommiAxe ? "rune axe or higher" : "axe",
				yommiAxe ? "Buy a rune axe at the Woodcutting Guild or source one from a monster drop"
					: "Buy a bronze axe from Bob in Lumbridge", true)
			+ takeOneOf(packing, ItemCollections.MACHETE.getItems(), ItemID.MACHETTE, "machete",
				"Collect one from the Legends’ Guild cupboard or buy one in Shilo Village", true);
	}

	private static int legendsBullroarer(TripPacking packing)
	{
		return questItem(packing, ItemID.BULLROARER, "bullroarer", "Show the completed notes to a Jungle Forester");
	}

	private static int legendsBowl(TripPacking packing)
	{
		return takeOneOf(packing, LegendsProgress.BLESSED_BOWLS, ItemID.GOLDBOWLBLESS_EMPTY, "blessed gold bowl",
			"Ask Gujuo to bless a gold bowl", false);
	}

	private static int legendsFirstGates(TripPacking packing, RegionalRoute route)
	{
		return questItemQuantity(packing, ItemID.LOCKPICK, 1, "lockpick", "Buy a lockpick or steal one from a rogue")
			+ takePickaxe(packing, route.mining);
	}

	private static int legendsOrb(TripPacking packing)
	{
		int reserve = questItemQuantity(packing, ItemID.STAFFORB, 1, "unpowered orb", "Blow molten glass at Crafting 46");
		reserve += runeSupply(packing, ItemID.COSMICRUNE, 3, "cosmic runes");
		if (!equipped(packing.items, ItemCollections.WATER_STAFF.getItems()))
			reserve += runeSupply(packing, ItemID.WATERRUNE, 30, "water runes for Charge Water Orb");
		return reserve;
	}

	private static int legendsGems(TripPacking packing, boolean checkPlacements)
	{
		var gems = java.util.Map.of(ItemID.OPAL, "opal", ItemID.JADE, "jade", ItemID.RED_TOPAZ, "red topaz",
			ItemID.SAPPHIRE, "sapphire", ItemID.EMERALD, "emerald", ItemID.RUBY, "ruby", ItemID.DIAMOND, "diamond");
		int reserve = 0;
		for (var gem : List.of(ItemID.OPAL, ItemID.JADE, ItemID.RED_TOPAZ, ItemID.SAPPHIRE, ItemID.EMERALD, ItemID.RUBY, ItemID.DIAMOND))
		{
			String name = gems.get(gem);
			if (checkPlacements) packing.take(gem, 1, "cut " + name);
			else reserve += questItemQuantity(packing, gem, 1, "cut " + name,
				"Cut the rough gem or obtain a cut gem from a gem trader or another allowed source");
		}
		return reserve;
	}

	private static int excalibur(TripPacking packing, boolean merlinQuest)
	{
		return takeOneOf(packing, List.of(ItemID.EXCALIBUR), ItemID.EXCALIBUR, "Excalibur",
			merlinQuest ? "Follow the Lady of the Lake’s test, or ask her to replace a lost Excalibur for 500 coins"
				: "Buy a replacement for 500 coins from the Lady of the Lake in Taverley", true);
	}

	private static int grailWhistles(TripPacking packing, int quantity)
	{
		return questItemQuantity(packing, ItemID.MAGIC_WHISTLE, quantity, "magic whistles",
			"Collect the missing whistles upstairs at Draynor Manor with the holy table napkin");
	}

	private static int grailPassage(TripPacking packing, int fare)
	{
		return coinBudget(packing, fare, "ship fare", "Bring coins for the crossing to Karamja");
	}

	private static int coinBudget(TripPacking packing, int fare, String name, String source)
	{
		if (fare == 0) return 0;
		int taken = packing.takeStack(ItemID.COINS, fare, name);
		if (taken == fare) return 0;
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.COINS, fare - taken, name, source));
		return packing.reserveCoins();
	}

	private static int dragonRepairs(TripPacking packing, int sections, boolean members)
	{
		if (sections == 0) return 0;
		int reserve = questItemQuantity(packing, ItemID.WOODPLANK, sections, "ordinary planks", members
			? "Take ordinary logs to the Sawmill operator or collect planks beside the Port Khazard bank"
			: "After buying the ship, bring ordinary logs and coins to the Sawmill operator for quest planks");
		int needed = 30 * sections;
		int taken = packing.takeStack(ItemID.NAILS, needed, "steel nails");
		if (taken < needed)
		{
			String source = members ? "Buy from the Sawmill operator or smith 15 nails per steel bar at Smithing 34"
				: packing.items.ironman ? "Smith 15 nails per steel bar at Smithing 34"
				: "Buy at the Grand Exchange or smith 15 nails per steel bar at Smithing 34";
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.NAILS, needed - taken, "steel nails", source));
			if (taken == 0) reserve++;
		}
		return reserve + takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy a hammer from a general store", true);
	}

	private static int wormbrainPack(TripPacking packing, RegionalRoute route, List<String> instructions)
	{
		var items = packing.items;
		var airRunes = route.members ? ItemCollections.AIR_RUNE.getItems() : List.of(ItemID.AIRRUNE);
		var airStaves = route.members ? ItemCollections.AIR_STAFF.getItems() : List.of(ItemID.STAFF_OF_AIR);
		boolean haveAir = equipped(items, airStaves) || java.util.stream.Stream.concat(airRunes.stream(), airStaves.stream())
			.anyMatch(id -> items.carried(id) + items.banked(id) > 0);
		boolean canPay = items.carried(ItemID.COINS) + items.banked(ItemID.COINS) >= 10000;
		if (!route.standardTelegrab || canPay && (!haveAir || items.carried(ItemID.LAWRUNE) + items.banked(ItemID.LAWRUNE) == 0))
		{
			instructions.add("Ask Wormbrain to sell Lozar’s piece. Telekinetic Grab is an alternative with standard Magic 33.");
			return coinBudget(packing, 10000, "Wormbrain’s payment", "Bring 10,000 coins to buy the map piece from Wormbrain");
		}

		int reserve = 0;
		if (packing.takeStack(ItemID.LAWRUNE, 1, "law rune") == 0)
		{
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.LAWRUNE, 1, "law rune", items.ironman
				? "Obtain a law rune from a monster drop, such as an ogress"
				: "Buy a law rune at the Grand Exchange"));
			reserve++;
		}
		if (!equipped(items, airStaves) && takeAvailableOne(packing, airStaves, "air staff") == 0
			&& takeAvailableOne(packing, airRunes, "air rune") == 0)
		{
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.AIRRUNE, 1, "air rune", "Buy an air rune from a rune shop"));
			reserve++;
		}
		instructions.add("Bring a ranged or magic setup to defeat Wormbrain from outside the cell. Cast Telekinetic Grab on the piece.");
		return reserve;
	}

	private static int fortressUniform(TripPacking packing, boolean wear)
	{
		return takeOneOf(packing, List.of(ItemID.BRONZE_MED_HELM), ItemID.BRONZE_MED_HELM,
			"bronze med helm", "Collect in Draynor Manor or buy from Peksa in Barbarian Village", wear)
			+ takeOneOf(packing, List.of(ItemID.IRON_CHAINBODY), ItemID.IRON_CHAINBODY,
				"iron chainbody", "Buy from Wayne’s Chains in Falador or Horvik in Varrock", wear);
	}

	private static int ransomArmour(TripPacking packing)
	{
		return takeOneOf(packing, KingsRansom.BLACK_HELMS, ItemID.BLACK_FULL_HELM, "black full helm",
			"", true, Action.BUY)
			+ takeOneOf(packing, KingsRansom.BLACK_BODIES, ItemID.BLACK_PLATEBODY, "black platebody",
				"", true, Action.BUY)
			+ takeOneOf(packing, KingsRansom.BLACK_LEGS, ItemID.BLACK_PLATELEGS, "black platelegs or plateskirt",
				"", true, Action.BUY);
	}

	private static void murderEvidencePack(TripPacking packing)
	{
		takeAvailableOne(packing, List.of(ItemID.MURDERTHREADR, ItemID.MURDERTHREADG, ItemID.MURDERTHREADB), "clothing thread");
		packing.take(ItemID.MURDERPOT2, 1, "pungent pot");
		packing.take(ItemID.MURDERFINGERPRINT, 1, "matching fingerprint");
	}

	private static int takeAvailableOne(TripPacking packing, List<Integer> ids, String label)
	{
		return ids.stream().filter(id -> packing.items.carried(id) > 0).findFirst()
			.or(() -> ids.stream().filter(id -> packing.items.banked(id) > 0).findFirst())
			.map(id -> packing.take(id, 1, label)).orElse(0);
	}

	private static int dragonTwoHammer(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "", true);
	}

	private static int ancientDesertApproach(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop)
	{
		if (!route.needsDesertPass(stop)) return 0;
		int reserve = desertWater(packing, 4);
		return desertPassMissing(packing)
			? reserve + 1 + coinBudget(packing, 5, "Shantay pass money", "Buy a pass from Shantay for five coins") : reserve;
	}

	private static int barcrawlPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		int ferry = route.karamjaFare(stop);
		var pub = BarcrawlProgress.pub(stop);
		if (stop == LumbridgeTrip.Stop.BC_START || stop == LumbridgeTrip.Stop.BC_REPLACE)
		{
			instructions.add("Allow one slot for the Barcrawl card. The remaining drinks total " + route.barcrawl.remainingCost()
				+ " coins before travel fares.");
			return 1 + coinBudget(packing, ferry, "ferry fare", "Pay for the crossing to the Barbarian Outpost");
		}
		int reserve = questItem(packing, ItemID.BARCRAWL_CARD, "Barcrawl card", "Check the bank or ask the Barbarian Guard for the card");
		if (pub != null)
		{
			instructions.add("The remaining drinks total " + route.barcrawl.remainingCost() + " coins before travel fares. Bring food for damaging drinks.");
			return reserve + coinBudget(packing, pub.fare + ferry, "drink and travel coins",
				ferry == 0 ? "Pay the bartender " + pub.fare + " coins" : "Allow " + pub.fare + " coins for the drink and " + ferry + " for the ferry");
		}
		return reserve + coinBudget(packing, ferry, "ferry fare", "Pay for the crossing to return the signed card");
	}

	private static int lighthousePack(TripPacking packing, LighthouseProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.HFD_START: case CheckpointId.HFD_BRIDGE_W: case CheckpointId.HFD_BRIDGE_E:
				int planks = progress.planksNeeded();
				if (planks == 0) return 0;
				instructions.add("If walking from the Outpost, use the basalt stepping stones and bring food. Each unrepaired bridge side needs one plank and 30 steel nails.");
				return remainingSupply(packing, ItemID.WOODPLANK, planks, "regular plank", Action.OBTAIN,
					"Pick up planks along the Barbarian Outpost fence or order them from a sawmill")
					+ remainingStackSupply(packing, ItemID.NAILS, LighthouseProgress.NAILS_PER_SIDE * planks, "steel nails",
						Action.OBTAIN, "Buy steel nails from a sawmill shop or smith them from steel bars at Smithing 34")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy one from a general store", true);
			case CheckpointId.HFD_KEY:
				return 1 + lighthouseLamp(packing, progress.lamp()) + lighthouseWall(packing, progress.wall());
			case CheckpointId.HFD_ENTER:
				return questItem(packing, ItemID.HORROR_KEY, "lighthouse key", "Ask Gunnjorn at the Barbarian Agility Course")
					+ lighthouseLamp(packing, progress.lamp()) + lighthouseWall(packing, progress.wall());
			case CheckpointId.HFD_TAR: case CheckpointId.HFD_LIGHT: case CheckpointId.HFD_GLASS:
				return lighthouseLamp(packing, progress.lamp()) + lighthouseWall(packing, progress.wall());
			case CheckpointId.HFD_AIR: case CheckpointId.HFD_WATER: case CheckpointId.HFD_EARTH: case CheckpointId.HFD_FIRE: case CheckpointId.HFD_ARROW: case CheckpointId.HFD_SWORD:
				return lighthouseWall(packing, progress.wall());
			case CheckpointId.HFD_JOSSIK: case CheckpointId.HFD_DAGANNOTH: case CheckpointId.HFD_MOTHER:
				instructions.add("Bring a combat setup, food and enough runes or ammunition. More eligible styles reduce the wait for a vulnerable colour.");
				instructions.add("Leave one slot for the rusty casket if you want to take it immediately after the fight.");
				return 1;
			case CheckpointId.HFD_BOOK:
				return questItem(packing, ItemID.HORROR_CASKET, "rusty casket", "Speak to Jossik upstairs about the casket");
			default:
				return 0;
		}
	}

	private static int lighthouseLamp(TripPacking packing, List<LumbridgeTrip.Stop> remaining)
	{
		int reserve = 0;
		if (remaining.contains(LumbridgeTrip.Stop.HFD_TAR))
			reserve += remainingStackSupply(packing, ItemID.SWAMP_TAR, 1, "swamp tar", Action.OBTAIN, "Collect it in Lumbridge Swamp");
		if (remaining.contains(LumbridgeTrip.Stop.HFD_LIGHT))
			reserve += remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", Action.OBTAIN, "Buy from a general store");
		if (remaining.contains(LumbridgeTrip.Stop.HFD_GLASS))
			reserve += remainingSupply(packing, ItemID.MOLTEN_GLASS, 1, "molten glass", Action.OBTAIN,
				"Buy soda ash and a bucket of sand from a charter shop and use them at a furnace");
		return reserve;
	}

	private static int lighthouseWall(TripPacking packing, List<LumbridgeTrip.Stop> remaining)
	{
		int reserve = 0;
		if (remaining.contains(LumbridgeTrip.Stop.HFD_AIR)) reserve += runeSupply(packing, ItemID.AIRRUNE, 1, "air rune for the wall");
		if (remaining.contains(LumbridgeTrip.Stop.HFD_WATER)) reserve += runeSupply(packing, ItemID.WATERRUNE, 1, "water rune for the wall");
		if (remaining.contains(LumbridgeTrip.Stop.HFD_EARTH)) reserve += runeSupply(packing, ItemID.EARTHRUNE, 1, "earth rune for the wall");
		if (remaining.contains(LumbridgeTrip.Stop.HFD_FIRE)) reserve += runeSupply(packing, ItemID.FIRERUNE, 1, "fire rune for the wall");
		if (remaining.contains(LumbridgeTrip.Stop.HFD_ARROW))
			reserve += takeOneOf(packing, ItemCollections.METAL_ARROWS.getItems(), ItemID.BRONZE_ARROW, "ordinary arrow for the wall",
				"Buy one from an archery shop. Use an expendable arrow because the wall consumes it", false);
		if (remaining.contains(LumbridgeTrip.Stop.HFD_SWORD))
			reserve += takeOneOf(packing, ItemCollections.SWORDS.getItems(),
				ItemID.BRONZE_SWORD, "expendable plain sword", "Buy a bronze sword from a sword shop. The wall consumes the offer", false);
		return reserve;
	}

	private static int feastOpeningPack(TripPacking packing, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RFO_NEWT: return 1 + coinBudget(packing, 3, "eye of newt money", "Buy an eye of newt from Betty in Port Sarim");
			case CheckpointId.RFO_ALE: return 1 + coinBudget(packing, 10, "Greenman’s ale money", "Buy the ale in the Dragon Inn");
			case CheckpointId.RFO_TOMATO: return 1 + coinBudget(packing, 1, "rotten tomato money", "Buy the tomato from the pillory crate");
			case CheckpointId.RFO_FRUIT:
				boolean mixed = packing.items.carried(ItemID.UNFINISHED_FRUIT_BLAST1) + packing.items.banked(ItemID.UNFINISHED_FRUIT_BLAST1) > 0;
				boolean sliced = packing.items.carried(ItemID.LEMON_SLICES) + packing.items.banked(ItemID.LEMON_SLICES) > 0;
				int reserve = remainingSupply(packing, ItemID.COCKTAIL_GLASS_EMPTY, 1, "cocktail glass", Action.OBTAIN,
					"Take one by Heckel Funch’s shop upstairs in the Grand Tree");
				int fruit = 0;
				if (mixed) reserve += questItem(packing, ItemID.UNFINISHED_FRUIT_BLAST1, "mixed fruit blast", "Keep the mixed cocktail for pouring");
				else
				{
					reserve += remainingSupply(packing, ItemID.COCKTAIL_SHAKER, 1, "cocktail shaker", Action.OBTAIN, "Take one upstairs in the Grand Tree");
					fruit += remainingSupply(packing, ItemID.PINEAPPLE, 1, "pineapple", Action.OBTAIN, "Buy from a Grand Tree grocer");
					fruit += remainingSupply(packing, ItemID.ORANGE, 1, "orange", Action.OBTAIN, "Buy from a Grand Tree grocer");
				}
				int lemons = (mixed ? 0 : 1) + (sliced ? 0 : 1);
				fruit += remainingSupply(packing, ItemID.LEMON, lemons, "lemon", Action.OBTAIN, "Buy from a Grand Tree grocer");
				int knife = sliced ? 0 : remainingSupply(packing, ItemID.KNIFE, 1, "knife", Action.OBTAIN, "Buy from Heckel Funch or a general store");
				if (sliced) reserve += questItem(packing, ItemID.LEMON_SLICES, "lemon slices", "Slice a lemon with a knife");
				return reserve + fruit + knife + coinBudget(packing, 2 * fruit + 6 * knife, "cocktail supplies money",
					"Funch charges two coins per fruit and six for a knife at normal stock");
			case CheckpointId.RFO_ASHES:
				return remainingSupply(packing, ItemID.ASHES, 1, "ashes", Action.OBTAIN, "Collect ashes from a burnt-out fire");
			case CheckpointId.RFO_DIRTY:
				return questItem(packing, ItemID.FRUIT_BLAST, "regular fruit blast", "Mix a fruit blast in the Grand Tree")
					+ remainingSupply(packing, ItemID.ASHES, 1, "ashes", Action.OBTAIN, "Collect ashes from a burnt-out fire");
			case CheckpointId.RFO_HAND_IN:
				return remainingSupply(packing, ItemID.EYE_OF_NEWT, 1, "eye of newt", Action.OBTAIN, "Buy from Betty or a herblore supplier")
					+ remainingSupply(packing, ItemID.GREENMANS_ALE, 1, "Greenman’s ale", Action.OBTAIN, "Buy from the Dragon Inn in Yanille")
					+ remainingSupply(packing, ItemID.ROTTEN_TOMATO, 1, "rotten tomato", Action.OBTAIN, "Buy from a pillory crate")
					+ questItem(packing, ItemID.HUNDRED_FRUIT_BLAST, "dirty blast", "Use ashes on a regular fruit blast");
			default:
				return 0;
		}
	}

	private static int brainRobberyPack(TripPacking packing, BrainRobberyProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.BRA_PASSAGE: case CheckpointId.BRA_START:
				instructions.add("Pack diving gear and the stair repair supplies before travelling to Harmony Island.");
				return divingGear(packing) + (progress.stairs ? 0 : brainConstructionPack(packing, 20));
			case CheckpointId.BRA_TUNNEL:
				instructions.add("Equip diving gear and dismiss any follower before entering the water.");
				return divingGear(packing) + (progress.stairs ? 0 : brainConstructionPack(packing, 20));
			case CheckpointId.BRA_STAIRS:
				return divingGear(packing) + brainConstructionPack(packing, 20);
			case CheckpointId.BRA_READ:
				return questItem(packing, ItemID.BRAIN_FOG_BOOK, "prayer book", "Search the bookcase in Edgeville Monastery");
			case CheckpointId.BRA_BOOK_RETURN: case CheckpointId.BRA_PRAY:
				return questItem(packing, ItemID.BRAIN_FOG_BOOK, "prayer book", "Search the bookcase in Edgeville Monastery")
					+ takeOneOf(packing, List.of(ItemID.BLESSEDSTAR), ItemID.BLESSEDSTAR, "blessed holy symbol",
						"", true);
			case CheckpointId.BRA_RUFUS:
				return takeOneOf(packing, List.of(ItemID.RING_OF_CHAROS, ItemID.RING_OF_CHAROS_UNLOCKED), ItemID.RING_OF_CHAROS,
					"ring of charos", "Pickpocket Dr Fenkenstrain to recover the ring", true);
			case CheckpointId.BRA_CATS:
				int missing = progress.missingCats();
				var suitableFur = List.of(ItemID.FUR, ItemID.GREY_WOLF_FUR, ItemID.WEREWOLVE_FUR);
				int ownedFur = suitableFur.stream().mapToInt(id -> packing.items.carried(id) + packing.items.banked(id)).sum();
				int ownedPlanks = packing.items.carried(ItemID.WOODPLANK) + packing.items.banked(ItemID.WOODPLANK);
				if (!packing.items.ironman && (!progress.canCraftCats || ownedFur < missing || ownedPlanks < missing))
					return remainingSupply(packing, ItemID.BRAIN_INV_WOODEN_CAT, 10, "wooden cats", Action.BUY, "");
				int furs = missing;
				for (int fur : suitableFur)
					furs -= packing.take(fur, furs, "suitable fur");
				Action catSupply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
				if (furs > 0)
					packing.entries.add(new Entry(catSupply, ItemID.FUR, furs, "remaining furs", ""));
				return furs + remainingSupply(packing, ItemID.WOODPLANK, missing, "ordinary planks", catSupply, "");
			case CheckpointId.BRA_WALLS:
				return remainingSupply(packing, ItemID.BRAIN_INV_CRATE_PART, 6, "crate parts", Action.OBTAIN, "Collect crate parts from Rufus")
					+ brainConstructionPack(packing, 50);
			case CheckpointId.BRA_BOTTOM:
				return brainConstructionPack(packing, 50);
			case CheckpointId.BRA_FILL:
				return remainingSupply(packing, ItemID.BRAIN_INV_WOODEN_CAT, 10, "wooden cats",
					packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
			case CheckpointId.BRA_WHISTLE:
				if (equipped(packing.items, List.of(ItemID.HUNDRED_PIRATE_DIVING_HELMET)))
					instructions.add("Remove the fishbowl helmet before blowing the wolf whistle.");
				return questItem(packing, ItemID.BRAIN_INV_SILVER_WHISTLE, "wolf whistle", "Ask Rufus for a replacement whistle");
			case CheckpointId.BRA_SHIP:
				return questItem(packing, ItemID.BRAIN_INV_SHIPPING_ORDER, "shipping order", "Get the order from Rufus after he inspects the filled crate");
			case CheckpointId.BRA_DOCTOR_RETURN:
				return divingGear(packing) + (progress.hammers == 0 ? 0 : questItem(packing, ItemID.HAMMER,
					"regular hammer", "Bring a regular hammer for Dr Fenkenstrain"));
			case CheckpointId.BRA_SHIP_SUPPLIES:
				return divingGear(packing) + 3;
			case CheckpointId.BRA_PLACE_KEG:
				return questItem(packing, ItemID.BRAIN_INV_GUN_POWDER_BARREL, "quest keg", "Collect a keg from the Harmony wreck");
			case CheckpointId.BRA_PLACE_FUSE:
				return questItem(packing, ItemID.BRAIN_FUSE, "quest fuse", "Search the locker in the Harmony wreck");
			case CheckpointId.BRA_OPEN_DOOR:
				return questItem(packing, ItemID.TINDERBOX, "tinderbox", "Take a tinderbox from the Harmony wreck");
			case CheckpointId.BRA_SOREBONES:
				instructions.add("Bring food and combat equipment for the Sorebones. Collect only the tools still missing.");
				return 4;
			case CheckpointId.BRA_TOOLS_HAND_IN:
				return remainingSupply(packing, ItemID.BRAIN_INV_CRANIAL_CLAMP, progress.clamps, "cranial clamp", Action.OBTAIN, "Defeat the Sorebones")
					+ remainingSupply(packing, ItemID.BRAIN_INV_TONGS, progress.tongs, "brain tongs", Action.OBTAIN, "Defeat the Sorebones")
					+ remainingSupply(packing, ItemID.BRAIN_INV_BELL_JAR, progress.jars, "bell jars", Action.OBTAIN, "Defeat the Sorebones")
					+ remainingStackSupply(packing, ItemID.BRAIN_INV_SKULL_STAPLE, progress.staples, "skull staples", Action.OBTAIN, "Defeat the Sorebones")
					+ remainingSupply(packing, ItemID.HAMMER, progress.hammers, "hammer", Action.OBTAIN, "Buy a regular hammer from a general store");
			case CheckpointId.BRA_BOSS:
				instructions.add("Bring food and a ranged or magic setup if using the doorway safespot. Barrelchest can disable Prayers.");
				return 1;
			case CheckpointId.BRA_LAMP:
				return questItem(packing, ItemID.BRAIN_BLESSED_LAMP, "blessed lamp", "Withdraw the lamp if you banked it after speaking to Brother Tranquillity");
			default: return 0;
		}
	}

	private static int brainConstructionPack(TripPacking packing, int count)
	{
		int nails = ItemCollections.NAILS.getItems().stream()
			.max(java.util.Comparator.comparingInt(id -> packing.items.carried(id) + packing.items.banked(id)))
			.orElse(ItemID.NAILS_IRON);
		return questItem(packing, ItemID.HAMMER, "regular hammer", "Buy a regular hammer from a general store")
			+ questItemQuantity(packing, ItemID.WOODPLANK, 4, "ordinary planks", "Use a sawmill or pick up ordinary planks")
			+ remainingStackSupply(packing, nails, count, "matching nails", Action.OBTAIN, "Buy or smith nails. Allow spares for bent nails");
	}

	private static int fallenGracePack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FFG_VOYAGE:
				instructions.add("Use your own raft or skiff. Take combat gear and food before sailing if continuing into the cavern.");
				return 0;
			case CheckpointId.FFG_TOOLS:
				return (route.fallenGrace.pickaxe ? 0 : 1) + (route.fallenGrace.hammer ? 0 : 1) + (route.fallenGrace.chisel ? 0 : 1);
			case CheckpointId.FFG_MINE:
				return 1 + takePickaxe(packing, route.mining, "Take a pickaxe from the Wyrmscraig crafting tent");
			case CheckpointId.FFG_CORE:
				return remainingSupply(packing, ItemID.SUNSTONE, 1, "sunstone fragment", Action.OBTAIN, "Mine the coastal monolith")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Take one from the crafting tent", false)
					+ takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "Take one from the crafting tent", false);
			case CheckpointId.FFG_HAT:
				return 1 + sunstoneCore(packing);
			case CheckpointId.FFG_CAVERN:
				instructions.add("Sail in alone on your own raft or skiff and take combat gear for the cavern.");
				return route.progress(stop) <= 14 ? sunstoneCore(packing) : 0;
			case CheckpointId.FFG_GOLEM: case CheckpointId.FFG_REPAIR:
				return sunstoneCore(packing);
			case CheckpointId.FFG_CHEST: return 2;
			case CheckpointId.FFG_EXTRACT:
				return remainingSupply(packing, ItemID.FFG_OLD_GOLEM_CORE, 1, "ancient sunstone core",
					Action.OBTAIN, "Collect it from the cathedral chest");
			case CheckpointId.FFG_BODY: return 1;
			case CheckpointId.FFG_STAIRS:
				instructions.add("Prepare for the Mad Angel before climbing the stairs.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT, "combat food",
					"Cook or buy food for the Mad Angel", false);
			case CheckpointId.FFG_LETTER:
				return remainingSupply(packing, ItemID.FFG_FINAL_NOTE, 1, "final letter", Action.OBTAIN, "Search Keenan’s body in the church");
			default: return 0;
		}
	}

	private static int sunstoneCore(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.SUNSTONE_CORE, 1, "sunstone core", Action.OBTAIN, "Chisel a Wyrmscraig sunstone fragment");
	}

	private static int grimTalesPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GRIM_FEATHER: case CheckpointId.GRIM_HELMET: case CheckpointId.GRIM_BEANS:
			case CheckpointId.GRIM_MOUSE: case CheckpointId.GRIM_GOBLIN: case CheckpointId.GRIM_FINISH:
				return 1;
			case CheckpointId.GRIM_FEATHER_REPORT:
				return remainingSupply(packing, ItemID.GRIM_GRIFFIN_FEATHER, 1, "griffin feather", Action.OBTAIN, "Steal it after Grimgnash falls asleep");
			case CheckpointId.GRIM_BASEMENT:
				return remainingSupply(packing, ItemID.WITCHES_DOORKEY, 1, "witch’s house key", Action.OBTAIN, "Look under the flowerpot by the front door");
			case CheckpointId.GRIM_SEARCH: return 3;
			case CheckpointId.GRIM_ROOT:
				return remainingStackSupply(packing, ItemID.GRIM_TURNIP, route.grim.potionsNeeded, "shrunk ogleroot", Action.OBTAIN,
					"Collect it from Experiment No. 2 through the manhole near the witch’s door")
					+ takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT, "combat food",
						"Bring enough food for Experiment No. 2", false);
			case CheckpointId.GRIM_BREW:
				int doses = route.grim.potionsNeeded;
				return questItemQuantity(packing, ItemID.TARROMINVIAL, doses, "unfinished tarromin potion",
					"Add clean tarromin to a vial of water from Jatix in Taverley. Chaos druids drop grimy tarromin")
					+ remainingStackSupply(packing, ItemID.GRIM_TURNIP, doses, "shrunk ogleroot", Action.OBTAIN,
						route.grim.searchedPiano ? "Collect a replacement from Experiment No. 2" : "Search the witch’s piano");
			case CheckpointId.GRIM_SHRINK:
				return remainingSupply(packing, ItemID.GRIM_SHRINKING_POTION, 2, "shrinking potions", Action.OBTAIN,
					"Mix shrunk ogleroot with unfinished tarromin potions");
			case CheckpointId.GRIM_PENDANT:
				return route.grim.pendantHandedIn ? 0
					: remainingSupply(packing, ItemID.GRIM_PENDANT, 1, "Miazrqa’s pendant", Action.OBTAIN, "Collect it in the mouse area");
			case CheckpointId.GRIM_HELMET_REPORT:
				return remainingSupply(packing, ItemID.GRIM_HELMET, 1, "Rupert’s helmet", Action.OBTAIN, "Speak to Rupert after he is freed");
			case CheckpointId.GRIM_PLANT:
				return remainingSupply(packing, ItemID.GRIM_BEANS, 1, "magic beans", Action.OBTAIN, "Get the beans from Sylas")
					+ (route.grim.barbarianPlanting ? 0 : questItem(packing, ItemID.DIBBER, "seed dibber", "Ask the nearby tool leprechaun or buy a dibber"));
			case CheckpointId.GRIM_WATER:
				return takeOneOf(packing, ItemCollections.WATERING_CANS.getItems(), ItemID.WATERING_CAN_1,
					"watering can with water", "Fill a watering can at a water source", false);
			case CheckpointId.GRIM_CLOUD:
				instructions.add("Equip combat gear and pack enough food to fight Glod. Keep the second shrinking potion for the stalk.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT, "combat food",
					"Cook or buy food for Glod", false);
			case CheckpointId.GRIM_GOLD_REPORT:
				return remainingSupply(packing, ItemID.GRIM_GOLDEN_GOBLIN, 1, "golden goblin", Action.OBTAIN, "Collect it above the beanstalk");
			case CheckpointId.GRIM_SHRINK_BEAN:
				return remainingSupply(packing, ItemID.GRIM_SHRINKING_POTION, 1, "shrinking potion", Action.OBTAIN,
					"Use the potion saved during the mouse section, or make another");
			case CheckpointId.GRIM_CHOP:
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "axe", "Buy an axe from a shop", true);
			default: return 0;
		}
	}

	private static int taiTrioPack(TripPacking packing, TaiTrioProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.TRIO_BAIT: return 1 + questItem(packing, ItemID.NET, "small fishing net", "Buy from a fishing shop");
			case CheckpointId.TRIO_LUBUFU:
				return 2 + remainingStackSupply(packing, ItemID.TBWT_RAW_KARAMBWANJI, progress.bait, "raw karambwanji", Action.OBTAIN,
					"Net karambwanji south of Tai Bwo Wannai");
			case CheckpointId.TRIO_TIADECHE:
				if (!progress.needsFirstVessel) return 0;
				int baited = packing.take(ItemID.TBWT_KARAMBWAN_VESSEL_LOADED_WITH_KARAMBWANJI, 2, "baited vessels");
				int unbaited = remainingSupply(packing, ItemID.TBWT_KARAMBWAN_VESSEL, 2 - baited, "empty vessels",
					Action.OBTAIN, "Get any missing vessels from Lubufu. The spare for Tinsay may stay empty");
				if (baited > 0) return unbaited;
				instructions.add("Bait one vessel for Tiadeche. Keep the other for Tinsay.");
				return unbaited + remainingStackSupply(packing, ItemID.TBWT_RAW_KARAMBWANJI, 1,
					"raw karambwanji", Action.OBTAIN, "Net one at the pond south of Tai Bwo Wannai");
			case CheckpointId.TRIO_FISH:
				return 1 + remainingSupply(packing, ItemID.TBWT_KARAMBWAN_VESSEL_LOADED_WITH_KARAMBWANJI, 1, "baited vessel",
					Action.OBTAIN, "Get a vessel from Lubufu and bait it");
			case CheckpointId.TRIO_POISON:
				return remainingSupply(packing, ItemID.TBWT_RAW_KARAMBWAN, 1, "raw karambwan", packing.items.ironman ? Action.OBTAIN : Action.BUY,
					packing.items.ironman ? "Tiadeche gives one during the quest. If it burns, fish another at Fishing 65." : "Use Tiadeche’s quest fish or buy a spare");
			case CheckpointId.TRIO_SPEAR:
				boolean pasteReady = packing.take(ItemID.TBWT_POISONOUS_KARAMBWAN_PASTE, 1, "poison karambwan paste") == 1;
				return takeOneOf(packing, TaiTrioProgress.CLEAN_SPEARS, ItemID.IRON_SPEAR,
					"iron or better spear", "Obtain an eligible spear from monster drops, Smithing, or the Grand Exchange", false)
					+ (pasteReady ? 0 : remainingSupply(packing, ItemID.TBWT_POORLY_COOKED_KARAMBWAN, 1, "poison karambwan",
						Action.OBTAIN, "Cook a raw karambwan as poison karambwan")
						+ questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from a Herblore shop"));
			case CheckpointId.TRIO_POTION:
				return questItem(packing, ItemID._4DOSE1AGILITY, "agility potion (4)",
					"Make toadflax and toad’s legs at Herblore 34 and decant to four doses");
			case CheckpointId.TRIO_GIVE_SPEAR:
				return takeOneOf(packing, TaiTrioProgress.POISONED_SPEARS, ItemID.TBWT_IRON_SPEAR_KP,
					"karambwan-poisoned spear", "Use poison karambwan paste on a suitable spear", false);
			case CheckpointId.TRIO_MONKEY:
				instructions.add("Bring a usable Ranged or Magic setup to kill a monkey. Leave a space for its corpse.");
				return 1;
			case CheckpointId.TRIO_SKIN:
				return remainingSupply(packing, ItemID.TBWT_MONKEY_CORPSE, 1, "monkey corpse", Action.OBTAIN, "Defeat a nearby monkey with Ranged or Magic");
			case CheckpointId.TRIO_SANDWICH:
				return remainingSupply(packing, ItemID.TBWT_MONKEY_SKIN, 1, "monkey skin", Action.OBTAIN, "Give Tamayu the corpse")
					+ remainingSupply(packing, ItemID.SEAWEED, 1, "seaweed", Action.OBTAIN, "Collect it on the Karamja coast");
			case CheckpointId.TRIO_JOGRE: return 1;
			case CheckpointId.TRIO_BURN: case CheckpointId.TRIO_FURNACE:
				return remainingSupply(packing, ItemID.TBWT_JOGRE_BONES, 1, "jogre bones", Action.OBTAIN, "Collect from a jogre")
					+ (stop == LumbridgeTrip.Stop.TRIO_BURN ? questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store") : 0);
			case CheckpointId.TRIO_MARINATE:
				if (packing.take(ItemID.TBWT_BURNT_JOGRE_BONES_IN_RAW_KARAMBWANJI_PASTE, 1, "bones with raw karambwanji paste") > 0)
					return 0;
				return remainingSupply(packing, ItemID.TBWT_BURNT_JOGRE_BONES, 1, "burnt jogre bones", Action.OBTAIN, "Burn the bones")
					+ remainingStackSupply(packing, ItemID.TBWT_RAW_KARAMBWANJI, 1, "raw karambwanji", Action.OBTAIN, "Net one at the pond")
					+ questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from a Herblore shop");
			case CheckpointId.TRIO_RUM:
				return 1 + coinBudget(packing, 30, "rum money", "Buy Karamjan rum at the Musa Point bar");
			case CheckpointId.TRIO_BANANA:
				int rum = remainingSupply(packing, ItemID.KARAMJA_RUM, 1, "Karamjan rum", Action.OBTAIN, "Buy at the Musa Point bar");
				if (packing.take(ItemID.TBWT_SLICED_BANANA, 1, "sliced banana") > 0) return rum;
				return rum + remainingSupply(packing, ItemID.BANANA, 1, "banana", Action.OBTAIN, "Pick a banana at Musa Point")
					+ questItem(packing, ItemID.KNIFE, "knife", "Take a knife from the Musa Point general store");
			case CheckpointId.TRIO_TINSAY:
				return (progress.needsRum ? remainingSupply(packing, ItemID.TBWT_SLICED_BANANA_IN_KARAMJA_RUM, 1, "banana rum", Action.OBTAIN,
					"Add sliced banana to Karamjan rum") : 0)
					+ (progress.needsSandwich ? remainingSupply(packing, ItemID.TBWT_SEAWEED_IN_MONKEY_SKIN_SANDWICH, 1, "seaweed sandwich",
						Action.OBTAIN, "Use seaweed on monkey skin") : 0)
					+ (progress.needsBones ? remainingSupply(packing, ItemID.TBWT_BURNT_JOGRE_BONES_MARINATED_IN_KARAMBWANJI, 1,
						"marinated jogre bones", Action.OBTAIN, "Cook burnt bones coated with karambwanji paste") : 0);
			case CheckpointId.TRIO_MANUAL:
				return 1 + takeOneOf(packing, List.of(ItemID.TBWT_KARAMBWAN_VESSEL_LOADED_WITH_KARAMBWANJI, ItemID.TBWT_KARAMBWAN_VESSEL),
					ItemID.TBWT_KARAMBWAN_VESSEL, "spare vessel", "Ask Lubufu for a second vessel", false);
			case CheckpointId.TRIO_MANUAL_REPORT:
				return remainingSupply(packing, ItemID.TBWT_CRAFTING_MANUAL, 1, "crafting manual", Action.OBTAIN, "Take the spare vessel to Tinsay");
			case CheckpointId.TRIO_FINISH: return packing.items.carried(ItemID.COINS) == 0 ? 1 : 0;
			default: return 0;
		}
	}

	private static int gettingAheadPack(TripPacking packing, int mining, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GA_FLOUR:
				return 1;
			case CheckpointId.GA_FINISH:
				return packing.items.carried(ItemID.COINS) == 0 ? 1 : 0;
			case CheckpointId.GA_CLAY:
				return 1 + takePickaxe(packing, mining, "Take the bronze pickaxe near the clay rocks");
			case CheckpointId.GA_TRACK:
				return remainingSupply(packing, ItemID.POT_FLOUR, 1, "pot of flour", Action.OBTAIN, "Take flour upstairs in the farmhouse");
			case CheckpointId.GA_ENTER:
				instructions.add("Bring combat gear. Ranged or Magic can use the cave pond’s safespot.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT, "combat food",
					"Cook or buy food for the Headless Beast", false);
			case CheckpointId.GA_PLANKS:
				return gettingAheadPlanks(packing);
			case CheckpointId.GA_REPORT:
				return gettingAheadPlanks(packing) + takeOneOf(packing, List.of(ItemID.SOFTCLAY, ItemID.CLAY), ItemID.CLAY,
					"clay or soft clay", "Mine clay outside the beast’s cave", false);
			case CheckpointId.GA_SOFTEN:
				return remainingSupply(packing, ItemID.CLAY, 1, "clay", Action.OBTAIN, "Mine clay outside the beast’s cave")
					+ takeOneOf(packing, List.of(ItemID.BUCKET_WATER, ItemID.BUCKET_EMPTY), ItemID.BUCKET_EMPTY,
						"bucket of water or empty bucket", "Use the farmhouse bucket and sink", false);
			case CheckpointId.GA_SHAPE:
				return remainingSupply(packing, ItemID.SOFTCLAY, 1, "soft clay", Action.OBTAIN, "Use water on clay")
					+ remainingSupply(packing, ItemID.KNIFE, 1, "knife", Action.OBTAIN, "Take the knife by Mary");
			case CheckpointId.GA_SHOW_CLAY:
				return gettingAheadHead(packing, ItemID.GA_CLAYHEAD, "clay head", "Use a knife on soft clay");
			case CheckpointId.GA_FUR:
				int sewing = packing.take(ItemID.COSTUMENEEDLE, 1, "costume needle") != 0 ? 0
					: remainingSupply(packing, ItemID.NEEDLE, 1, "needle", Action.OBTAIN, "Collect upstairs in the farmhouse")
						+ remainingSupply(packing, ItemID.THREAD, 1, "thread", Action.OBTAIN, "Collect upstairs in the farmhouse");
				return sewing + gettingAheadHead(packing, ItemID.GA_CLAYHEAD, "clay head", "Use a knife on soft clay")
					+ takeOneOf(packing, List.of(ItemID.FUR, ItemID.GREY_WOLF_FUR, ItemID.WEREWOLVE_FUR), ItemID.FUR,
						"fur", "Defeat a bear near Gordon’s farm", false);
			case CheckpointId.GA_SHOW_FUR:
				return gettingAheadHead(packing, ItemID.GA_FURHEAD, "fur head", "Sew fur to the clay head");
			case CheckpointId.GA_DYE:
				return gettingAheadHead(packing, ItemID.GA_FURHEAD, "fur head", "Sew fur to the clay head")
					+ remainingSupply(packing, ItemID.REDDYE, 1, "red dye", Action.OBTAIN, "Take red dye from the farmhouse shelves");
			case CheckpointId.GA_SHOW_DYE:
				return gettingAheadHead(packing, ItemID.GA_BLOODHEAD, "dyed head", "Use red dye on the fur head");
			case CheckpointId.GA_MOUNT:
				instructions.add("Bring spare nails if available. Nails can bend during construction.");
				int needed = 6;
				for (int id : ItemCollections.NAILS.getItems())
				{
					needed -= packing.takeStack(id, needed, "nails");
					if (needed == 0) break;
				}
				if (needed > 0)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.NAILS_IRON, needed, "additional nails",
						"Take iron nails from the workbench north of the farmhouse"));
				int nails = needed > 0 && packing.items.carried(ItemID.NAILS_IRON) + packing.items.banked(ItemID.NAILS_IRON) == 0 ? 1 : 0;
				return nails + gettingAheadPlanks(packing)
					+ gettingAheadHead(packing, ItemID.GA_BLOODHEAD, "dyed head", "Use red dye on the fur head")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Take the hammer by the cattle gate", true)
					+ takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "Take the saw north of the farmhouse", true);
			default: return 0;
		}
	}

	private static int gettingAheadPlanks(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.WOODPLANK, 2, "ordinary planks", Action.OBTAIN, "Collect planks by the beast’s cave");
	}

	private static int gettingAheadHead(TripPacking packing, int item, String label, String source)
	{
		return remainingSupply(packing, item, 1, label, Action.OBTAIN, source);
	}

	private static int newLeafPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.LEAF_PICK: return 3;
			case CheckpointId.LEAF_EAT:
				return remainingSupply(packing, ItemID.ANL_COMMUNICATION_CABBAGE, 1, "communication cabbage",
					Action.OBTAIN, "Pick cabbages in the field south of Hosidius");
			case CheckpointId.LEAF_STEW: return 6;
			case CheckpointId.LEAF_GROW:
				instructions.add("Check the three patches before planting. Use the provided seeds and compost, and read the Prayer to Brassica.");
				return questItem(packing, ItemID.SPADE, "spade", "Buy from a farming shop")
					+ questItem(packing, ItemID.RAKE, "rake", "Buy from a farming shop if the patches need clearing")
					+ questItem(packing, ItemID.DIBBER, "seed dibber", "Buy from a farming shop")
					+ remainingSupply(packing, ItemID.ANL_PRAYER, 1, "Prayer to Brassica", Action.OBTAIN, "Ask Dennis about the stew");
			case CheckpointId.LEAF_COOK:
				return remainingSupply(packing, ItemID.ANL_PERFECT_CABBAGE, 1, "perfect cabbage", Action.OBTAIN, "Harvest the guild allotment")
					+ remainingSupply(packing, ItemID.ANL_PERFECT_POTATO, 1, "perfect potato", Action.OBTAIN, "Harvest the guild allotment")
					+ remainingSupply(packing, ItemID.ANL_PERFECT_ROSEMARY, 1, "perfect rosemary", Action.OBTAIN, "Harvest the guild flower patch");
			case CheckpointId.LEAF_FILL:
				return remainingSupply(packing, ItemID.BOWL_EMPTY, route.leaf.bowlsToFill, "empty bowls", Action.OBTAIN,
					"Collect one bowl per remaining serving from the farmhouse crates");
			case CheckpointId.LEAF_JANE: case CheckpointId.LEAF_SERGEANT: case CheckpointId.LEAF_MARY: case CheckpointId.LEAF_KONAR:
				return remainingSupply(packing, ItemID.ANL_PERFECT_STEW, 1, "perfect stew", Action.OBTAIN, "Fill a bowl from Dennis’s pot");
			case CheckpointId.LEAF_CABBAGE:
				return remainingSupply(packing, ItemID.CABBAGE, 2, "ordinary cabbages", Action.OBTAIN, "Pick cabbages outside Draynor Manor");
			case CheckpointId.LEAF_WATER:
				return remainingSupply(packing, ItemID.CABBAGE, 1, "ordinary cabbage", Action.OBTAIN, "Pick a cabbage outside Draynor Manor")
					+ questItem(packing, ItemID.VIAL_WATER, "vial of water", "Buy from a Herblore shop or fill an empty vial");
			case CheckpointId.LEAF_BLESS:
				return remainingSupply(packing, ItemID.BUCKET_COMPOST, 1, "ordinary compost", Action.OBTAIN, "Buy from a farming shop");
			case CheckpointId.LEAF_MIX:
				return remainingSupply(packing, ItemID.ANL_CABBAGE_WATER, 1, "cabbage water", Action.OBTAIN, "Use a cabbage on a vial of water")
					+ remainingSupply(packing, ItemID.ANL_BLESSED_COMPOST, 1, "blessed compost", Action.OBTAIN, "Ask Dennis to bless ordinary compost");
			case CheckpointId.LEAF_POTION:
				return remainingSupply(packing, ItemID.ANL_CABBAGE_POTION, 1, "Brassican sentience potion", Action.OBTAIN,
					"Mix blessed compost with cabbage water");
			case CheckpointId.LEAF_SPIES: return 6;
			case CheckpointId.LEAF_FALADOR: case CheckpointId.LEAF_HOSIDIUS: case CheckpointId.LEAF_GNOME: case CheckpointId.LEAF_PHASMATYS: case CheckpointId.LEAF_AL_KHARID:
				return remainingSupply(packing, ItemID.ANL_SPROUT_SPY, 1, "sprout spy", Action.OBTAIN, "Speak to Dennis about the spy task");
			case CheckpointId.LEAF_ENTER:
				instructions.add("Equip combat gear. Protect from Melee is optional and blocks the damage if available.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT, "combat food",
					"Cook or buy food for the fight", false);
			case CheckpointId.LEAF_BOOK: case CheckpointId.LEAF_CONTRACT_TURN: case CheckpointId.LEAF_FINISH: return 1;
			default: return 0;
		}
	}

	private static int antiquitiesPack(TripPacking packing, LumbridgeTrip.Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.ANTI_SAIL: case CheckpointId.ANTI_BETTY: case CheckpointId.ANTI_KEY: return 1;
			case CheckpointId.ANTI_REPAIR:
				return remainingSupply(packing, ItemID.EAA_TATTERED_SAIL, 1, "tattered sails", Action.OBTAIN, "Get the sails from the crewmember");
			case CheckpointId.ANTI_NOTES:
				return remainingSupply(packing, ItemID.EAA_RUNE_ORDER, 1, "Betty’s notes", Action.OBTAIN, "Speak to Betty in Port Sarim");
			case CheckpointId.ANTI_CRATE:
				return remainingSupply(packing, ItemID.EAA_STORE_ROOM_KEY, 1, "storeroom key", Action.OBTAIN, "Pickpocket Haig Halen");
			default: return 0;
		}
	}

	private static int idesOfMilkPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.MILK_BOOK: case CheckpointId.MILK_SAMPLE_REPORT: case CheckpointId.MILK_REPLACE: return 1;
			case CheckpointId.MILK_CLAIM: return 2;
			case CheckpointId.MILK_CASSIUS_BOOK:
				return route.progress(stop) < 5
					? remainingSupply(packing, ItemID.COWQUEST_HUSBANDRY_BOOK, 1, "husbandry book", Action.OBTAIN, "Search the shelf in Seth’s farmhouse")
					: 1;
			case CheckpointId.MILK_SAMPLE_ONE:
				return remainingSupply(packing, ItemID.COWQUEST_MILK_SAMPLE_1, 1, "first milk sample", Action.OBTAIN, "Ask Cassius for a sample");
			case CheckpointId.MILK_DUKE: case CheckpointId.MILK_SAMPLE_TWO:
				return remainingSupply(packing, ItemID.COWQUEST_MILK_SAMPLE_2, 1, "second milk sample", Action.OBTAIN, "Ask Cassius for a sample");
			case CheckpointId.MILK_ENTER:
				instructions.add("Equip combat gear and take enough food for Brutus.");
				var food = route.members ? ItemCollections.GOOD_EATING_FOOD.getItems()
					: List.of(ItemID.TROUT, ItemID.SALMON, ItemID.TUNA, ItemID.LOBSTER, ItemID.SWORDFISH);
				return takeOneOf(packing, food, ItemID.TROUT, "combat food", "Cook or buy food for Brutus", false);
			default: return 0;
		}
	}

	private static int observatoryPack(TripPacking packing, ObservatoryProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.OBS_START: case CheckpointId.OBS_PLANKS: case CheckpointId.OBS_BRONZE: case CheckpointId.OBS_GLASS:
				int planks = progress.stage <= 1 ? 3 : 0;
				int bronze = progress.stage <= 2 ? 1 : 0;
				return questItemQuantity(packing, ItemID.WOODPLANK, planks, "ordinary planks", "Mill ordinary logs at a sawmill")
					+ questItemQuantity(packing, ItemID.BRONZE_BAR, bronze, "bronze bar", "Smelt copper and tin ore")
					+ questItemQuantity(packing, ItemID.MOLTEN_GLASS, 1, "molten glass", "Smelt a bucket of sand with soda ash");
			case CheckpointId.OBS_DESCEND: case CheckpointId.OBS_GUARD:
				instructions.add("The guard can be lured away instead of fought. Take food and antipoison for the tunnels if needed.");
				return 0;
			case CheckpointId.OBS_KEY: case CheckpointId.OBS_MOULD:
				return 1;
			case CheckpointId.OBS_GATE:
				return remainingSupply(packing, ItemID.KEEP_KEY, 1, "goblin kitchen key", Action.OBTAIN, "Search the marked tunnel chests");
			case CheckpointId.OBS_MOULD_REPORT:
				return observatoryMould(packing) + 1;
			case CheckpointId.OBS_MAKE_LENS:
				return observatoryMould(packing) + questItemQuantity(packing, ItemID.MOLTEN_GLASS, 1,
					"molten glass", "Use the glass the professor returned, or smelt sand and soda ash to replace it");
			case CheckpointId.OBS_LENS_REPORT:
				return observatoryMould(packing) + remainingSupply(packing, ItemID.LENS, 1, "observatory lens", Action.OBTAIN,
					"Use molten glass on the quest mould");
			case CheckpointId.OBS_FINISH:
				return 4;
			default:
				return 0;
		}
	}

	private static int observatoryMould(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.LENS_MOULD, 1, "lens mould", Action.OBTAIN, "Search the goblin kitchen stove");
	}

	private static int scorpionPack(TripPacking packing, ScorpionProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		if (stop == LumbridgeTrip.Stop.SCR_START || stop == LumbridgeTrip.Stop.SCR_CAGE) return 1;
		if (stop == LumbridgeTrip.Stop.SCR_KEY_SHOP)
			return 1 + coinBudget(packing, 1, "dusty key money", "Buy from the Legends’ Guild shop");

		int cage = progress.cageMask < 0 ? ItemID.SCORPIONCAGEEMPTY : ScorpionProgress.CAGES.get(progress.cageMask);
		int slots = remainingSupply(packing, cage, 1, "scorpion cage", Action.OBTAIN, "Ask Thormac for a cage");
		switch (stop.ordinal())
		{
			case CheckpointId.SCR_DUNGEON: case CheckpointId.SCR_JAILER: case CheckpointId.SCR_VELRAK: case CheckpointId.SCR_DUSTY_GATE: case CheckpointId.SCR_PIPE: case CheckpointId.SCR_SPIKES:
				instructions.add("Bring food and antipoison for the spiders. Bring dragonfire protection for any route past the blue dragons.");
				break;
			default:
				break;
		}
		if (stop == LumbridgeTrip.Stop.SCR_JAILER) return slots + 1;
		if (stop == LumbridgeTrip.Stop.SCR_VELRAK)
			return slots + 1 + remainingSupply(packing, ItemID.JAIL_KEY, 1, "jail key", Action.OBTAIN, "Defeat the Jailer and collect the key");
		if (stop == LumbridgeTrip.Stop.SCR_DUSTY_GATE || stop == LumbridgeTrip.Stop.SCR_DUNGEON && progress.dustyKey && progress.agility < 70)
		{
			int key = progress.keyRing ? ItemID.FAVOUR_KEY_RING : ItemID.DUSTY_KEY;
			slots += remainingSupply(packing, key, 1, "dusty key", Action.OBTAIN, "Ask Velrak in the Taverley Dungeon jail");
		}
		return slots;
	}

	private static int ratcatchersPack(TripPacking packing, RatcatchersProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RAT_CAT:
				return coinBudget(packing, 100, "replacement kitten money", "Ask Gertrude for a kitten");
			case CheckpointId.RAT_AMULET:
				return 1 + ratCat(packing, progress, false);
			case CheckpointId.RAT_START:
				return ratCat(packing, progress, true) + ratAmulet(packing);
			case CheckpointId.RAT_SEWER: case CheckpointId.RAT_PHING: case CheckpointId.RAT_SEWER_CATCH: case CheckpointId.RAT_JIMMY: case CheckpointId.RAT_TRELLIS: case CheckpointId.RAT_UPSTAIRS: case CheckpointId.RAT_DOWNSTAIRS:
				if (stop == LumbridgeTrip.Stop.RAT_SEWER_CATCH)
					instructions.add("Catch " + progress.sewerRats + " more sewer rats with your cat.");
				return ratCat(packing, progress, true) + (stop == LumbridgeTrip.Stop.RAT_JIMMY ? 1 : 0);
			case CheckpointId.RAT_DIRECTIONS:
				return remainingSupply(packing, ItemID.RATCATCHERS_PARTY_DIRECTIONS, 1, "mansion directions", Action.OBTAIN,
					"Ask Jimmy Dazzler in East Ardougne") + ratCat(packing, progress, true);
			case CheckpointId.RAT_POISON_CELLAR:
				return remainingSupply(packing, ItemID.RAT_POISON, 1, "rat poison", Action.OBTAIN, "Collect from the Clock Tower cellar");
			case CheckpointId.RAT_JACK:
				int jack = ratCat(packing, progress, false);
				if (!progress.poison && progress.holes > progress.poisonedCheese && progress.poisonIngredients)
				{
					packing.take(ItemID.KWUARM, 1, "clean kwuarm");
					packing.take(ItemID.VIAL_EMPTY, 1, "empty vial");
					packing.take(ItemID.RED_SPIDERS_EGGS, 1, "red spiders’ eggs");
					jack++;
				}
				return jack;
			case CheckpointId.RAT_MIX_CHEESE:
				return questItemQuantity(packing, ItemID.CHEESE, Math.max(0, progress.holes - progress.poisonedCheese), "plain cheese",
					"Collect cheese in Draynor Village or buy it from a food shop")
					+ remainingSupply(packing, ItemID.RAT_POISON, 1, "rat poison", Action.OBTAIN, "Collect from the Clock Tower cellar or have Jack make it");
			case CheckpointId.RAT_BAIT:
				return remainingSupply(packing, ItemID.RATCATCHERS_POISONEDCHEESE, progress.holes, "poisoned cheese",
					Action.OBTAIN, "Use rat poison on ordinary cheese");
			case CheckpointId.RAT_APOTHECARY:
				if (progress.stage == 70)
				{
					instructions.add("Ask the Apothecary for a replacement cat antipoison.");
					return 1;
				}
				return questItemQuantity(packing, ItemID.MARENTILL, 1, "clean marrentill", "Clean a marrentill herb")
					+ questItemQuantity(packing, ItemID.UNICORN_HORN_DUST, 1, "unicorn horn dust", "Grind a unicorn horn")
					+ takeOneOf(packing, List.of(ItemID.BUCKET_MILK, ItemID.BOTTOMLESS_MILK_BUCKET_FILLED), ItemID.BUCKET_MILK,
						"milk", "Milk a dairy cow with a bucket", false);
			case CheckpointId.RAT_CURE:
				return progress.stage >= 75 ? 0 : remainingSupply(packing, ItemID.RATCATCHERS_CAT_ANTIPOISON, 1, "cat antipoison",
					Action.OBTAIN, "Ask the Varrock Apothecary");
			case CheckpointId.RAT_KING:
				instructions.add("Choose the careful dialogue and feed your cat by using fish on the wall opening.");
				return ratCat(packing, progress, false) + ratFish(packing);
			case CheckpointId.RAT_JOE:
				return ratCat(packing, progress, true) + ratAmulet(packing);
			case CheckpointId.RAT_WEEDS:
				return questItemQuantity(packing, ItemID.POT_EMPTY, 1, "empty pot", "Buy from a general store")
					+ questItemQuantity(packing, ItemID.WEEDS, 1, "weeds", "Rake a farming patch");
			case CheckpointId.RAT_LIGHT:
				return remainingSupply(packing, ItemID.RATCATCHERS_WEEDPOT, 1, "pot of weeds", Action.OBTAIN, "Use weeds on an empty pot")
					+ questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy from a general store");
			case CheckpointId.RAT_SMOKE:
				if (!progress.heardCat) instructions.add("After the first attempt, talk to your cat about ambushing the rats.");
				return ratCat(packing, progress, true) + ratAmulet(packing)
					+ remainingSupply(packing, ItemID.RATCATCHERS_SMOKEY_WEEDPOT, 1, "smouldering pot", Action.OBTAIN, "Light a pot of weeds");
			case CheckpointId.RAT_CHARMER:
				boolean charos = equipped(packing.items, List.of(ItemID.RING_OF_CHAROS_UNLOCKED))
					|| packing.take(ItemID.RING_OF_CHAROS_UNLOCKED, 1, "activated ring of charos") > 0;
				if (charos) instructions.add("Wear the activated ring of charos when bargaining for the tune.");
				return coinBudget(packing, charos ? 51 : 101, "charmer fee", "One coin for the money pot plus the negotiated purchase")
					+ (progress.charm ? 1 : 2);
			case CheckpointId.RAT_PLAY:
				return remainingSupply(packing, ItemID.SNAKE_FLUTE, 1, "snake charm", Action.OBTAIN, "Speak to the Snake Charmer")
					+ remainingSupply(packing, ItemID.RATCATCHERS_MUSIC, 1, "music scroll", Action.OBTAIN, "Speak to the Snake Charmer");
			default:
				return 0;
		}
	}

	private static int ratCat(TripPacking packing, RatcatchersProgress progress, boolean hunting)
	{
		if (hunting ? progress.huntingFollower : progress.anyCatFollower) return 0;
		return takeOneOf(packing, hunting ? ItemCollections.HUNTING_CATS.getItems() : ItemCollections.CATS.getItems(),
			ItemID.KITTENOBJECT, hunting ? "cat that can hunt" : "cat", "Ask Gertrude for a replacement kitten", false);
	}

	private static int ratAmulet(TripPacking packing)
	{
		return takeOneOf(packing, CatQuestProgress.CAT_AMULETS, ItemID.ICS_LITTLE_AMULET_OF_CATSPEAK,
			"catspeak amulet", "Ask the Sphinx for a replacement with your cat present", true);
	}

	private static int ratFish(TripPacking packing)
	{
		int remaining = 8 - packing.takeStack(ItemID.TBWT_RAW_KARAMBWANJI, 8, "raw karambwanji");
		var fish = new java.util.LinkedHashSet<>(ItemCollections.FISH_FOOD.getItems());
		fish.addAll(ItemCollections.RAW_FISH.getItems());
		fish.remove(ItemID.TBWT_RAW_KARAMBWANJI);
		for (int id : fish)
			if (remaining > 0) remaining -= packing.take(id, remaining, "fish for your cat");
		if (remaining > 0)
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.TROUT, remaining, "fish for your cat", "Catch or cook more fish in Varrock"));
		return remaining;
	}

	private static int mysteryPack(TripPacking packing, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.MYS_BUCKET: case CheckpointId.MYS_BARREL_SCENE: case CheckpointId.MYS_DRAIN:
				return remainingSupply(packing, ItemID.BUCKET_EMPTY, 1, "empty bucket", Action.OBTAIN, "Pick one up by the island fountain");
			case CheckpointId.MYS_ENTRY:
				return remainingSupply(packing, ItemID.MISTMYST_FRONTDOOR_KEY, 1, "manor key", Action.OBTAIN, "Search the emptied rain barrel");
			case CheckpointId.MYS_KNIFE: case CheckpointId.MYS_PAINTING: case CheckpointId.MYS_FIREPLACE:
				return remainingSupply(packing, ItemID.KNIFE, 1, "knife", Action.OBTAIN, "Pick up the knife from the table in the manor");
			case CheckpointId.MYS_RUBY_DOOR:
				return remainingSupply(packing, ItemID.MISTMYST_RUBY_KEY, 1, "ruby key", Action.OBTAIN, "Search the cut painting");
			case CheckpointId.MYS_TINDERBOX: case CheckpointId.MYS_CANDLES: case CheckpointId.MYS_FUSE:
				return remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", Action.OBTAIN, "Search the candle-room shelves");
			case CheckpointId.MYS_EMERALD_DOOR:
				return remainingSupply(packing, ItemID.MISTMYST_EMERALD_KEY, 1, "emerald key", Action.OBTAIN, "Search the piano after solving the riddle");
			case CheckpointId.MYS_SAPPHIRE_DOOR:
				return remainingSupply(packing, ItemID.MISTMYST_SAPPHIRE_KEY, 1, "sapphire key", Action.OBTAIN, "Search the solved fireplace");
			case CheckpointId.MYS_NOTE_LIBRARY: case CheckpointId.MYS_READ_LIBRARY:
				return remainingSupply(packing, ItemID.MISTMYST_CLUE_LIBRARY, 1, "library note", Action.OBTAIN, "Pick it up beside the pink door");
			case CheckpointId.MYS_NOTE_GARDEN: case CheckpointId.MYS_READ_GARDEN:
				return remainingSupply(packing, ItemID.MISTMYST_CLUE_OUTSIDE, 1, "garden note", Action.OBTAIN, "Pick it up by the garden fence");
			case CheckpointId.MYS_NOTE_KITCHEN: case CheckpointId.MYS_READ_KITCHEN:
				return remainingSupply(packing, ItemID.MISTMYST_CLUE_KITCHEN, 1, "third note", Action.OBTAIN, "Pick it up beside the diamond door");
			case CheckpointId.MYS_ABIGALE:
				return takeOneOf(packing, List.of(ItemID.MISTMYST_CUTSCENE_KNIFE), ItemID.MISTMYST_CUTSCENE_KNIFE, "killer’s knife",
					"Pick up the dropped knife in the sapphire room and equip it", true);
			case CheckpointId.MYS_FINISH:
				instructions.add("Leave three empty inventory slots for Mandy’s reward.");
				return 3;
			default:
				// The search and pickup checkpoints each award one new item.
				return 1;
		}
	}

	private static int corsairPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.CORS_SAIL: case CheckpointId.CORS_FIGHT:
				if (stop == LumbridgeTrip.Stop.CORS_SAIL && route.corsair.stage <= 52)
				{
					instructions.add("Bring food and combat gear before sailing. The Cove bank opens after the quest.");
					packing.take(ItemID.SPADE, 1, "spade");
					packing.take(ItemID.TINDERBOX, 1, "tinderbox");
				}
				if (route.corsair.stage > 52) return 0;
				var food = route.members ? ItemCollections.GOOD_EATING_FOOD.getItems()
					: List.of(ItemID.TROUT, ItemID.SALMON, ItemID.TUNA, ItemID.LOBSTER, ItemID.SWORDFISH);
				return takeOneOf(packing, food, ItemID.TROUT, "combat food", "Cook or buy enough food for Ithoi", false);
			case CheckpointId.CORS_RELIC:
				return 1;
			case CheckpointId.CORS_TESS:
				return remainingSupply(packing, ItemID.CORSCURS_RELIC, 1, "ogre relic", Action.OBTAIN, "Ask Captain Tock aboard the ship");
			case CheckpointId.CORS_SPADE: case CheckpointId.CORS_DOLL:
				return remainingSupply(packing, ItemID.SPADE, 1, "spade", Action.OBTAIN, "Take the spade south of Gnocci’s hut");
			case CheckpointId.CORS_TINDERBOX: case CheckpointId.CORS_FIRE:
				return remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", Action.OBTAIN, "Take the tinderbox upstairs next to Gnocci");
			default:
				return 0;
		}
	}

	private static int foundryPack(TripPacking packing, FoundryProgress foundry, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.FDR_HAMMER_PICKUP: case CheckpointId.FDR_START:
				return foundryHammer(packing);
			case CheckpointId.FDR_ENTER: case CheckpointId.FDR_REPAIR_WHEEL: case CheckpointId.FDR_REPAIR_GRIND: case CheckpointId.FDR_REPAIR_HAMMER:
				if (foundry.stage >= 20) return 0;
				int logs = (foundry.wheel ? 0 : 2) + (foundry.hammer ? 0 : 1);
				int nails = (foundry.wheel ? 0 : 5) + (foundry.hammer ? 0 : 5);
				int slots = logs == 0 ? 0 : foundryHammer(packing);
				if (!foundry.grindstone)
					slots += takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "Buy a chisel from a crafting shop", true);
				if (!foundry.wheel)
					slots += questItemQuantity(packing, ItemID.WOOL, 1, "unspun wool", "Shear a sheep with shears");
				for (int id : ItemCollections.NAILS.getItems())
					nails -= packing.takeStack(id, nails, "nails");
				if (nails > 0)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.NAILS_BRONZE, nails, "nails", "Buy nails at a sawmill or smith them"));
					if (packing.items.carried(ItemID.NAILS_BRONZE) + packing.items.banked(ItemID.NAILS_BRONZE) == 0) slots++;
				}
				return slots + questItemQuantity(packing, ItemID.OAK_LOGS, logs, "oak logs", "Cut an oak at Woodcutting 15");
			case CheckpointId.FDR_CRATE:
				instructions.add(packing.items.bankAccess ? "Use the Foundry bank chest to free 20 slots for the crate."
					: "Free 20 carrying slots before searching. Items left on the ground in the initial instance are lost when Kovac moves you.");
				return 20;
			case CheckpointId.FDR_FILL:
				if (foundry.crucibleRemaining == 0)
					instructions.add("The crucible is full. Continue with Kovac’s dialogue.");
				else
					instructions.add("Add " + foundry.crucibleRemaining + " bars’ worth from Kovac’s crate. Leave any surplus in your pack.");
				return 0;
			case CheckpointId.FDR_WATER: case CheckpointId.FDR_TAKE:
				int handSlots = stop == LumbridgeTrip.Stop.FDR_TAKE ? foundry.occupiedHands : 0;
				if (handSlots > 0) instructions.add("Clear the weapon and shield slots before lifting the preform.");
				if (equipped(packing.items, List.of(ItemID.ICE_GLOVES))) return handSlots;
				if (packing.take(ItemID.ICE_GLOVES, 1, "ice gloves") > 0)
				{
					instructions.add("Equip the ice gloves before lifting the preform.");
					return handSlots;
				}
				if (packing.take(ItemID.BUCKET_WATER, 1, "bucket of water") > 0) return handSlots;
				instructions.add("Fill a bucket at the Foundry waterfall before lifting the preform.");
				return handSlots + remainingSupply(packing, ItemID.BUCKET_EMPTY, 1, "bucket", Action.OBTAIN, "Pick one up from the Foundry pile");
			case CheckpointId.FDR_STORAGE:
				return 1;
			default:
				return 0;
		}
	}

	private static int foundryHammer(TripPacking packing)
	{
		return takeOneOf(packing, FoundryProgress.HAMMERS, ItemID.HAMMER, "hammer",
			"Take the hammer on Giants’ Plateau or buy one from a general store", true);
	}

	private static int yarloPack(TripPacking packing, YarloProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.DAD_LOGS:
				return remainingSupply(packing, ItemID.DADDYSHOME_WAXWOOD_LOGS, 3, "waxwood logs", Action.OBTAIN, "Search the kitchen crates");
			case CheckpointId.DAD_MILL:
				instructions.add("The sawmill converts all three waxwood logs free of charge.");
				int planks = progress.unbuilt.stream().mapToInt(piece -> piece.planks).sum();
				int cloth = progress.unbuilt.stream().mapToInt(piece -> piece.cloth).sum();
				int nails = progress.unbuilt.stream().mapToInt(piece -> piece.nails).sum();
				int toMill = planks - packing.take(ItemID.WOODPLANK, planks, "ordinary planks");
				int toBuy = cloth - packing.take(ItemID.CLOTH, cloth, "bolts of cloth");
				if (toBuy > 0)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.CLOTH, toBuy, "bolts of cloth", "Buy from the Varrock sawmill"));
				return remainingSupply(packing, ItemID.DADDYSHOME_WAXWOOD_LOGS, 3, "waxwood logs", Action.OBTAIN, "Search the kitchen crates")
					+ remainingSupply(packing, ItemID.LOGS, toMill, "ordinary logs", Action.OBTAIN, "Cut ordinary trees for the outstanding planks")
					+ toBuy + yarloNails(packing, nails, instructions)
					+ coinBudget(packing, 100 * toMill + 650 * toBuy, "sawmill money",
						"Ordinary plank conversion costs 100 coins each. Cloth costs 650 coins at normal stock. Bring extra coins for any nails you need.");
			case CheckpointId.DAD_FINISH:
				return 1;
			default:
				int slots = takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
					"Buy from a general store", true)
					+ takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw",
						"Take the saw from Marlo’s office or buy one at the sawmill", true);
				int regular = progress.unbuilt.stream().mapToInt(piece -> piece.planks).sum();
				int fabric = progress.unbuilt.stream().mapToInt(piece -> piece.cloth).sum();
				int fasteners = progress.unbuilt.stream().mapToInt(piece -> piece.nails).sum();
				if (progress.unbuilt.contains(YarloProgress.Furniture.BED))
					slots += remainingSupply(packing, ItemID.DADDYSHOME_WAXWOOD_PLANK, 3, "waxwood planks", Action.OBTAIN,
						"Take waxwood logs to the Sawmill Operator");
				return slots + questItemQuantity(packing, ItemID.WOODPLANK, regular, "ordinary planks", "Mill ordinary logs in Varrock")
					+ questItemQuantity(packing, ItemID.CLOTH, fabric, "bolts of cloth", "Buy from the Varrock sawmill")
					+ yarloNails(packing, fasteners, instructions);
		}
	}

	private static int yarloNails(TripPacking packing, int minimum, List<String> instructions)
	{
		if (minimum == 0) return 0;
		// The pinned guide lists 16 nails for the full job. The five wooden pieces account for 14 before bends.
		int remaining = minimum + 2;
		// A few tiers in hand can jointly meet the minimum. Each tier uses its own inventory slot.
		for (int id : ItemCollections.NAILS.getItems())
		{
			remaining -= packing.takeStack(id, remaining, "nails");
			if (remaining == 0) break;
		}
		instructions.add("Bring spare nails because bent nails are consumed. The required count assumes none bend.");
		if (remaining == 0) return 0;
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.NAILS_BRONZE, remaining, "nails",
			"Buy from the sawmill or smith them"));
		return packing.items.carried(ItemID.NAILS_BRONZE) + packing.items.banked(ItemID.NAILS_BRONZE) == 0 ? 1 : 0;
	}

	private static int ruffPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RUFF_SEW:
				boolean costume = packing.items.carried(ItemID.COSTUMENEEDLE) + packing.items.banked(ItemID.COSTUMENEEDLE) > 0;
				Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
				int sewing = costume ? remainingSupply(packing, ItemID.COSTUMENEEDLE, 1, "costume needle", Action.OBTAIN, "")
					: remainingSupply(packing, ItemID.NEEDLE, 1, "needle", supply, "")
						+ remainingStackSupply(packing, ItemID.THREAD, 1, "thread", supply, "");
				return sewing + takeOneOf(packing, List.of(ItemID.FUR, ItemID.WEREWOLVE_FUR, ItemID.GREY_WOLF_FUR,
					ItemID.HUNTING_FENNECFOX_FUR, ItemID.VARLAMORE_JAGUAR_FUR), ItemID.FUR, "fur", "", false)
					+ remainingSupply(packing, ItemID.GRAIN, 1, "grain", supply, "");
			case CheckpointId.RUFF_TRADE:
				return route.progress(stop) >= 66 ? 0 : remainingSupply(packing, ItemID.DOGQ_STUFFED_DOG, 1,
					"stuffed dog", Action.OBTAIN, "Make another from fur and grain with a needle and thread if needed");
			case CheckpointId.RUFF_PUG:
				return 1;
			case CheckpointId.RUFF_CHALLENGE: case CheckpointId.RUFF_OUTLAWS:
				instructions.add("Bring a combat loadout and food for the two outlaws.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT, "combat food", "", false);
			default:
				int slots = 0;
				for (int puppy : RuffProgress.PUPPIES)
					slots += remainingSupply(packing, puppy, 1, "rescued puppy", Action.OBTAIN, "Collect the missing puppy in the Varrock den");
				return slots;
		}
	}

	private static int beeFarmPack(TripPacking packing, BeeFarmProgress farm, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.BAW_DEALER:
				return 1;
			case CheckpointId.BAW_RETURN_BEES:
				instructions.add("Shake the box if an agitation message appears on the way to Farmer Bea.");
				return remainingSupply(packing, ItemID.BAW_BEE_BOX, 1, "bee box", Action.OBTAIN, "Collect a box from the Bee Dealer");
			case CheckpointId.BAW_EQUIPMENT:
				return (farm.hat ? 0 : 1) + (farm.net ? 0 : 1)
					+ (packing.items.carried(ItemID.INSECT_REPELLENT) > 0 ? 0 : 1);
			case CheckpointId.BAW_EQUIP: case CheckpointId.BAW_CATCH_WASPS:
				int gear = takeOneOf(packing, List.of(ItemID.BAW_BEE_HUNTER_HAT), ItemID.BAW_BEE_HUNTER_HAT,
					"bee hunter’s hat", "Take one from Farmer Bea’s equipment box", true)
					+ takeOneOf(packing, List.of(ItemID.HUNTING_BUTTERFLY_NET), ItemID.HUNTING_BUTTERFLY_NET,
						"insect net", "Take one from Farmer Bea’s equipment box", true);
				return stop == LumbridgeTrip.Stop.BAW_EQUIP ? gear
					: gear + (packing.items.carried(ItemID.BAW_WASP_STING) > 0 ? 0 : 1);
			case CheckpointId.BAW_WASP_REPORT:
				return remainingStackSupply(packing, ItemID.BAW_WASP_STING, BeeFarmProgress.STINGS, "wasp stings",
					Action.OBTAIN, "Net the wasps until you have 50 stings");
			case CheckpointId.BAW_SNARES:
				return 1;
			case CheckpointId.BAW_CATCH_BIRDS:
				instructions.add("Use one or more snares according to your Hunter level. Check any snares already set before obtaining replacements.");
				return questItemQuantity(packing, ItemID.HUNTING_OJIBWAY_BIRD_SNARE, 1, "bird snare",
					"Get a snare from Farmer Bea or replace it at a Hunter shop")
					+ (packing.items.carried(ItemID.BAW_BROWN_FEATHER) > 0 ? 0 : 1);
			case CheckpointId.BAW_BIRD_REPORT:
				return remainingStackSupply(packing, ItemID.BAW_BROWN_FEATHER, BeeFarmProgress.FEATHERS, "brown feathers",
					Action.OBTAIN, "Catch honey buzzards for feathers");
			case CheckpointId.BAW_DARTS:
				return remainingStackSupply(packing, ItemID.BAW_WASP_STING, farm.missingDarts(), "wasp stings",
					Action.OBTAIN, "Net wasps on the farm")
					+ remainingStackSupply(packing, ItemID.BAW_BROWN_FEATHER, farm.missingDarts(), "brown feathers",
						Action.OBTAIN, "Catch honey buzzards for feathers")
					+ (packing.items.carried(ItemID.BAW_WASP_DART) > 0 ? 0 : 1);
			case CheckpointId.BAW_FINISH:
				return remainingStackSupply(packing, ItemID.BAW_WASP_DART, BeeFarmProgress.DARTS, "wasp darts",
					Action.OBTAIN, "Use wasp stings on brown feathers");
			default:
				return 0;
		}
	}

	private static int hauntedMinePack(TripPacking packing, HauntedMineProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.HMI_LIFT_KEY: case CheckpointId.HMI_FUNGUS: case CheckpointId.HMI_COLLECT: case CheckpointId.HMI_CRYSTAL_KEY:
				return 1;
			case CheckpointId.HMI_NORTH: case CheckpointId.HMI_DAYTH_STAIRS: case CheckpointId.HMI_DAYTH:
				instructions.add("Bring combat equipment and enough food for Treus Dayth. Keep moving to avoid the machinery.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.SWORDFISH,
					"combat food", "", false);
			case CheckpointId.HMI_VALVE:
				instructions.add("Turn the valve, then run straight to the lift before it loses power.");
				return progress.needsLiftKey() ? questItemQuantity(packing, ItemID.HAUNTEDMINE_LIFT_KEY, 1,
					"Zealot’s key", "Pickpocket the Zealot after discussing the key") : 0;
			case CheckpointId.HMI_CRYSTAL_STAIRS: case CheckpointId.HMI_FINISH:
				int key = questItemQuantity(packing, ItemID.HAUNTEDMINE_REWARD_KEY, 1,
					"crystal-mine key", "Retrieve the key from the crate in Treus Dayth’s chamber");
				return stop == LumbridgeTrip.Stop.HMI_FINISH ? key + mineChisel(packing) + 1 : key;
			case CheckpointId.HMI_CHISEL:
				return mineChisel(packing);
			default:
				return 0;
		}
	}

	private static int mineChisel(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "", true);
	}

	private static int morttonPack(TripPacking packing, MorttonProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.MOR_DIARY: return 1;
			case CheckpointId.MOR_READ:
				return questItemQuantity(packing, ItemID.SERUM_BOOK, 1, "diary of Herbi Flax", "Search the table in the ruined house");
			case CheckpointId.MOR_BREW:
				int shortfall = Math.max(0, progress.neededDoses() - progress.serumDoses - progress.permanentDoses);
				int potions = Math.max(progress.stage <= 5 ? 1 : 0, (shortfall + 2) / 3);
				return remainingSupply(packing, ItemID.TARROMINVIAL, potions, "unfinished tarromin potion", Action.OBTAIN,
					"Add clean tarromin to a vial of water. Search the ruined house for tarromin and vials, and fill them at the eastern house")
					+ remainingSupply(packing, ItemID.ASHES, potions, "ashes", Action.OBTAIN, "Collect ashes after an ordinary fire burns out");
			case CheckpointId.MOR_RAZ_CURE: case CheckpointId.MOR_RAZ_RECURE: case CheckpointId.MOR_ULS_CURE: case CheckpointId.MOR_FINISH_CURE:
				return morttonSerum(packing);
			case CheckpointId.MOR_SHADES:
				instructions.add("The quest counts Loar shades killed after Razmire gives you the task. Keep the remains for the reports and the pyre.");
				return MorttonProgress.shadesLeft(progress.stage)
					+ takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT,
						"combat food", "Bring food for the Loar shades", false);
			case CheckpointId.MOR_RAZ_REPORT: case CheckpointId.MOR_ULS_REMAINS:
				int remains = stop == LumbridgeTrip.Stop.MOR_RAZ_REPORT ? 2 : 1;
				return questItemQuantity(packing, ItemID.SHADE_BONES1, remains, "Loar remains", "Collect them from Loar shades");
			case CheckpointId.MOR_OIL_SUPPLY:
				instructions.add("Bring coins for Razmire’s shop. If he relapses, give him another dose of serum.");
				return remainingSupply(packing, ItemID.OLIVEOIL4, 1, "olive oil", Action.OBTAIN, "Buy a vial from Razmire");
			case CheckpointId.MOR_REPAIR: case CheckpointId.MOR_SANCTITY:
				int sets = stop == LumbridgeTrip.Stop.MOR_REPAIR ? 5 : 1;
				instructions.add("World 377 is the Shades of Mort’ton activity world. Bring extra repair supplies for a solo rebuild.");
				return takeOneOf(packing, List.of(ItemID.HAMMER, ItemID.FLAMTAER_HAMMER), ItemID.HAMMER,
					"hammer", "Use an ordinary hammer or Flamtaer hammer", false)
					+ remainingSupply(packing, ItemID.TIMBERBEAM, sets, "timber beams", Action.OBTAIN, "Buy from Razmire’s builders’ store")
					+ remainingSupply(packing, ItemID.LIMESTONEBRICK, sets, "limestone bricks", Action.OBTAIN, "Buy from Razmire’s builders’ store")
					+ remainingStackSupply(packing, ItemID.SWAMPPASTE, 5 * sets, "swamp paste", Action.OBTAIN, "Buy from Razmire’s builders’ store");
			case CheckpointId.MOR_LIGHT:
				return morttonTinderbox(packing);
			case CheckpointId.MOR_SACRED:
				return takeMorttonDoses(packing, MorttonProgress.OLIVE_OIL, 2, "olive oil") >= 2 ? 0
					: remainingSupply(packing, ItemID.OLIVEOIL4, 1, "olive oil", Action.OBTAIN, "Buy a vial from Razmire");
			case CheckpointId.MOR_PYRE_LOG:
				int oil = takeMorttonDoses(packing, MorttonProgress.SACRED_OIL, 2, "sacred oil");
				if (oil < 2) instructions.add("Bless enough olive oil at the lit temple altar to have two sacred oil doses.");
				return (oil < 2 ? 1 : 0) + remainingSupply(packing, ItemID.LOGS, 1, "logs", Action.OBTAIN, "Cut an ordinary tree near the pyres");
			case CheckpointId.MOR_BURN:
				int tinderbox = morttonTinderbox(packing);
				if (progress.stage == 75)
				{
					instructions.add("Check the funeral pyre for the logs or remains already placed before gathering replacements.");
					return tinderbox;
				}
				return tinderbox + takeOneOf(packing, progress.eligiblePyreLogs(), ItemID.LOGS_PYRE,
					"pyre logs", "Use two doses of sacred oil on ordinary logs", false)
					+ questItemQuantity(packing, ItemID.SHADE_BONES1, 1, "Loar remains", "Collect them from a Loar shade");
			default:
				return 0;
		}
	}

	private static int morttonTinderbox(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", Action.OBTAIN, "Buy from a general store");
	}

	private static int morttonSerum(TripPacking packing)
	{
		if (takeMorttonDoses(packing, MorttonProgress.SERUM_208, 1, "Serum 208") > 0
			|| takeMorttonDoses(packing, MorttonProgress.SERUM_207, 1, "Serum 207") > 0) return 0;
		return remainingSupply(packing, ItemID.MORT_SERUM3, 1, "Serum 207", Action.OBTAIN,
			"Add ashes to an unfinished tarromin potion");
	}

	private static int takeMorttonDoses(TripPacking packing, List<Integer> types, int needed, String label)
	{
		int supplied = 0;
		for (int index = types.size() - 1; index >= 0 && supplied < needed; index--)
		{
			int size = index + 1;
			int vials = (needed - supplied + size - 1) / size;
			supplied += size * packing.take(types.get(index), vials, label + " (" + size + " doses)");
		}
		return supplied;
	}

	private static int snailPack(TripPacking packing, SnailProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.SHF_LEAVES: case CheckpointId.SHF_FEED: case CheckpointId.SHF_SECOND_LEAVES: case CheckpointId.SHF_RETURN_FOOD:
				return remainingSupply(packing, ItemID.SNAILQUEST_FOOD, SnailProgress.LEAVES, "slimy leaves",
					Action.OBTAIN, "Collect leaves from the nearby swamp plants");
			case CheckpointId.SHF_BRANCHES: case CheckpointId.SHF_STRIP:
				int branches = Math.max(0, (SnailProgress.DEW - progress.dew + 1) / 2);
				return remainingSupply(packing, ItemID.SNAILQUEST_HEALING_BRANCH, branches, "slimy branches",
					Action.OBTAIN, "Shake the slimy tree. Each branch yields two dew");
			case CheckpointId.SHF_HEAL:
				return remainingSupply(packing, ItemID.SNAILQUEST_HEALING_DEW, SnailProgress.DEW, "healing dew",
					Action.OBTAIN, "Strip dew from the slimy branches");
			case CheckpointId.SHF_AXE: case CheckpointId.SHF_STICKS: case CheckpointId.SHF_SHELTER:
				int axe = takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "axe", "", true);
				return stop == LumbridgeTrip.Stop.SHF_AXE ? axe : axe
					+ remainingSupply(packing, ItemID.SNAILQUEST_SHELTER, SnailProgress.STICKS, "strong sticks",
						Action.OBTAIN, "Chop sturdy branches around the swamp");
			case CheckpointId.SHF_LEECH:
				instructions.add("Bring a weapon to defeat the leech beside the snail.");
				return 0;
			case CheckpointId.SHF_FINISH:
				instructions.add("Bring combat equipment for SnelmLover500.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.TROUT, "combat food", "", false);
			default:
				return 0;
		}
	}

	private static int earlySailingPack(TripPacking packing, EarlySailingProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.PT_START_PASSAGE: case CheckpointId.PT_KEY_PASSAGE: case CheckpointId.PT_RETURN:
				if (!progress.preparePassengerService(stop)) return 0;
				return progress.charterCharm ? gardenRing(packing) : coinBudget(packing, progress.passengerFare(),
					"Pandemonium fare", "Bring 30 coins for Captain Tobias’s crossing from Port Sarim");
			case CheckpointId.PT_START: case CheckpointId.PT_TASK:
				return questItemQuantity(packing, ItemID.SAILING_LOG, 1, "captain’s log",
					"Recover your log at a Shipwright’s workbench or from the Sailing tutorial contacts");
			case CheckpointId.PT_COLLECT: case CheckpointId.PT_LOAD: case CheckpointId.PT_UNLOAD: case CheckpointId.PT_DELIVER:
				instructions.add("Use the crate of pirate looty for Steve’s task. Load or unload it through your boat’s cargo hold.");
				if (stop == LumbridgeTrip.Stop.PT_UNLOAD)
					instructions.add("If the crate is missing, check the original boat’s hold and the task entry before returning to the Port Sarim ledger.");
				boolean takingCargo = stop == LumbridgeTrip.Stop.PT_COLLECT || stop == LumbridgeTrip.Stop.PT_UNLOAD;
				if (takingCargo && progress.cargoHandsUsed > 0)
					instructions.add("Free both hands before taking the cargo from the ledger or hold.");
				return takingCargo ? progress.cargoHandsUsed : 0;
			case CheckpointId.PT_TO_THURGO: case CheckpointId.PT_THURGO:
				return takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
					"Pick up a hammer near Junior Jim’s shipyard", true)
					+ remainingSupply(packing, ItemID.STEEL_BAR, 1, "steel bar", packing.items.ironman ? Action.OBTAIN : Action.BUY,
						packing.items.ironman ? "Smelt one iron ore and two coal at a furnace with Smithing 30" : "Buy a steel bar on the Grand Exchange")
					+ remainingSupply(packing, ItemID.REDBERRY_PIE, 1, "redberry pie", packing.items.ironman ? Action.OBTAIN : Action.BUY,
						packing.items.ironman ? "Fill a pie shell with redberries and bake it on a range with Cooking 10"
							: "Buy a redberry pie on the Grand Exchange");
			case CheckpointId.PT_KEY: case CheckpointId.PT_TEST_SAIL: case CheckpointId.PT_TEST: case CheckpointId.PT_TEST_REPORT: case CheckpointId.PT_FINISH:
				boolean couponSlot = stop == LumbridgeTrip.Stop.PT_FINISH && packing.items.carried(ItemID.SAWMILL_COUPON_OAK) == 0;
				if (couponSlot) instructions.add("Leave space for the stack of oak sawmill coupons.");
				return (stop == LumbridgeTrip.Stop.PT_TEST || couponSlot ? 1 : 0)
					+ questItemQuantity(packing, ItemID.SAILING_CHARTING_CROWBAR, 1, "crowbar",
						"Ask Thurgo to make another crowbar");
			case CheckpointId.PT_STOUT:
				instructions.add("You can disembark to leave the Drink Troll behind.");
				return questItemQuantity(packing, ItemID.SAILING_CHARTING_DRINK_CRATE_PRYING_TIMES, 1, "fish bladder stout",
					"Pry open the sealed crate north-west of the Pandemonium");
			case CheckpointId.CA_CATHERBY: case CheckpointId.CA_START:
				return progress.currentStage <= 20 && !progress.kitPurchased
					? remainingStackSupply(packing, ItemID.COINS, EarlySailingProgress.MAYOR_KIT_COINS, "coins for Harry’s fishing kit",
						Action.OBTAIN, "Harry charges 50 coins for the first kit") : 0;
			case CheckpointId.CA_COUNCIL: case CheckpointId.CA_CHARCOAL: case CheckpointId.CA_SECOND_FORM: case CheckpointId.CA_MAYOR_RECOVER: case CheckpointId.CA_DUCK_COLLECT:
				return 1;
			case CheckpointId.CA_FINISH:
				boolean reserveCoupons = packing.items.carried(ItemID.SAWMILL_COUPON_OAK) == 0;
				boolean reserveMayor = !progress.hasInHand(ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY);
				if (reserveCoupons) instructions.add("Leave space for the stack of oak sawmill coupons.");
				if (reserveMayor) instructions.add("Leave a slot for the replacement mayor from Arhein.");
				return (reserveCoupons ? 1 : 0) + (reserveMayor ? 1 : 0);
			case CheckpointId.CA_FILL:
				return questItemQuantity(packing, ItemID.CURRENT_AFFAIRS_FORM, 1, "form cr-4p", "Ask Councillor Catherine")
					+ questItemQuantity(packing, ItemID.CHARCOAL, 1, "charcoal", "Search the cabinet by Catherine");
			case CheckpointId.CA_FORM:
				return questItemQuantity(packing, ItemID.CURRENT_AFFAIRS_FORM, 1, "completed form cr-4p", "Fill the form with charcoal");
			case CheckpointId.CA_KIT:
				return 2 + (progress.kitPurchased ? 0 : remainingStackSupply(packing, ItemID.COINS,
					EarlySailingProgress.MAYOR_KIT_COINS, "coins for the fishing kit", Action.OBTAIN, "Harry charges 50 coins for the first kit"));
			case CheckpointId.CA_CATCH:
				return questItemQuantity(packing, ItemID.TINY_NET, 1, "tiny net", "Speak to Harry")
					+ questItemQuantity(packing, ItemID.CURRENT_AFFAIRS_MAYORAL_FISHBOWL, 1, "mayoral fishbowl", "Speak to Harry");
			case CheckpointId.CA_MAYOR_SHOW: case CheckpointId.CA_BYLAW: case CheckpointId.CA_SIGN:
				int mayor = questItemQuantity(packing, ItemID.CURRENT_AFFAIRS_MAYOR_OF_CATHERBY, 1,
					"Mayor of Catherby", "Use the net at Harry’s aquarium or ask Arhein for a replacement");
				return stop == LumbridgeTrip.Stop.CA_SIGN ? mayor + questItemQuantity(packing, ItemID.CURRENT_AFFAIRS_FORM_2,
					1, "unsigned form 7r4-5h", "Ask Councillor Catherine") : mayor;
			case CheckpointId.CA_RETURN_FORM:
				return questItemQuantity(packing, ItemID.CURRENT_AFFAIRS_FORM_2_SIGNED, 1,
					"signed form 7r4-5h", "Use the form on the Mayor of Catherby");
			case CheckpointId.CA_DUCK: case CheckpointId.CA_BOARD: case CheckpointId.CA_DUCK_SAIL: case CheckpointId.CA_RELEASE:
				return questItemQuantity(packing, ItemID.SAILING_CHARTING_CURRENT_DUCK, 1, "current duck",
					"Check the boat’s cargo hold or ask Arhein for a replacement");
			case CheckpointId.CQ_SAIL: case CheckpointId.CQ_BOTTLE:
				if (progress.crabStage <= 30)
				{
					instructions.add("Make space for the net and three instrument parts. You can turn in shells in batches.");
					return 4;
				}
				if (progress.crabStage > 40 || progress.hasInHand(ItemID.CRAB_BASS)) return 0;
				int parts = (int) EarlySailingProgress.INSTRUMENT_PARTS.stream().filter(id -> !progress.hasInHand(id)).count();
				return parts > 0 && !progress.hasInHand(ItemID.BIG_NET) ? parts + 1 : parts;
			case CheckpointId.CQ_NET: case CheckpointId.CQ_SHELL_ONE: case CheckpointId.CQ_SHELL_TWO: case CheckpointId.CQ_SHELL_THREE: case CheckpointId.CQ_SHELL_FOUR:
			case CheckpointId.CQ_SHELL_FIVE: case CheckpointId.CQ_SHELL_SIX: case CheckpointId.CQ_SHELL_SEVEN:
				return 1;
			case CheckpointId.CQ_BOWSTRING: case CheckpointId.CQ_BARREL: case CheckpointId.CQ_PLANK:
				return 1 + questItemQuantity(packing, ItemID.BIG_NET, 1, "big fishing net", "Pick up the net on Dognose Island");
			case CheckpointId.CQ_INSTRUMENT:
				int missing = 0;
				for (int part : EarlySailingProgress.INSTRUMENT_PARTS)
					missing += questItemQuantity(packing, part, 1, "instrument part", "Fish from the flotsam with the big net");
				return missing;
			case CheckpointId.CQ_SHOW:
				return questItemQuantity(packing, ItemID.CRAB_BASS, 1, "assembled instrument", "Combine the three flotsam parts");
			case CheckpointId.CQ_FINISH:
				return 1; // The shell collection reward occupies one unstackable slot.
			default:
				return 0;
		}
	}

	private static int conchPack(TripPacking packing, ConchProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		var work = ConchProgress.work(stop);
		if (work != null)
		{
			int reserve = conchTools(packing);
			for (int i = 0; i < ConchProgress.MATERIALS.size(); i++)
				reserve += conchMaterial(packing, i, work.need[i]);
			return reserve;
		}
		int gather = ConchProgress.GATHER.indexOf(stop);
		if (gather >= 0)
		{
			int reserve = conchTools(packing);
			if (stop == LumbridgeTrip.Stop.TT_LOGS)
				reserve += conchAxe(packing);
			int[] batch = progress.collectionTarget();
			return reserve + conchMaterial(packing, gather, batch[gather]);
		}
		switch (stop.ordinal())
		{
			case CheckpointId.TT_REMOTE:
				instructions.add("Leave room for island supplies. If you already have seaweed, take one to make bandages.");
				return 2;
			case CheckpointId.TT_PALM: case CheckpointId.TT_SEAWEED:
				return 1;
			case CheckpointId.TT_BANDAGE:
				return questItemQuantity(packing, ItemID.PALM_LEAF, 1, "palm leaf", "Shake a palm on Remote Island")
					+ questItemQuantity(packing, ItemID.SEAWEED, 1, "seaweed", "Pick up seaweed on Remote Island’s shore");
			case CheckpointId.TT_HEAL:
				return questItemQuantity(packing, ItemID.TT_BANDAGES, 1, "makeshift bandages", "Use seaweed on a palm leaf");
			case CheckpointId.TT_CONCH_SAIL:
				instructions.add("The Summer Shore has a bank. Floopa’s town has local spawns for a hammer, saw and bronze axe.");
				return 0;
			case CheckpointId.TT_RALEY:
				instructions.add("Leave one slot for Elder Raley’s list of repairs.");
				return 1;
			case CheckpointId.TT_CLEAR:
				return conchAxe(packing);
			case CheckpointId.TT_LAIR: case CheckpointId.TT_GRYPHON:
				instructions.add("Wear your combat gear. At least 40 kg worn weight avoids the gryphon’s weight-based special attack.");
				return conchFood(packing);
			case CheckpointId.TT_SHIELD:
				if (!progress.freeShieldClaimed) return 1;
				return 1 + remainingStackSupply(packing, ItemID.COINS, ConchProgress.SHIELD_REPLACEMENT_COINS,
					"coins for the replacement shield", Action.OBTAIN, "Bring 2,500 coins to Elder Blunn’s stall");
			case CheckpointId.TT_PEARL_SAIL: case CheckpointId.TT_SHELLBANE:
				int shield = takeOneOf(packing, List.of(ItemID.TORTUGAN_SHIELD), ItemID.TORTUGAN_SHIELD,
					"Tortugan shield", "Speak to Elder Blunn at The Summer Shore", true);
				instructions.add("Wear the Tortugan shield in the cape slot. Bring food and prayer supplies for Shellbane.");
				return shield + conchFood(packing);
			case CheckpointId.RR_SHIPS:
				int kits = 0;
				for (int kit : ItemCollections.BOAT_REPAIR_KITS.getItems())
					kits += packing.take(kit, 5 - kits, "boat repair kit");
				instructions.add("Use mounted cannons with matching ammunition, or use Ranged or Magic to attack the crews.");
				instructions.add("Check the boat’s health. Take repair kits appropriate to your loadout from the bank or shipwright’s workbench.");
				return conchFood(packing);
			case CheckpointId.RR_PIRATES: case CheckpointId.RR_BETHEL:
				instructions.add("Bring suitable combat gear, food and prayer supplies for the fights at Last Light.");
				return conchFood(packing);
			case CheckpointId.RR_ZENITH: case CheckpointId.RR_GEAR: case CheckpointId.RR_DIVE: case CheckpointId.RR_SPENCER: case CheckpointId.RR_FIRST_DREDGER: case CheckpointId.RR_LOBSTER:
				int gear = 0;
				var medallion = List.of(ItemID.MEDALLION_OF_THE_DEEP);
				if (!equipped(packing.items, medallion) && takeAvailableOne(packing, medallion, "medallion of the deep") == 0)
				{
					gear += takeOneOf(packing, ConchProgress.REEF_DIVE_HELMETS, ItemID.TRR_DIVING_HELMET,
						"diving helmet", "Borrow a deep sea helmet from Spencer on the Zenith", true);
					gear += takeOneOf(packing, ConchProgress.REEF_DIVE_APPARATUS, ItemID.TRR_DIVING_BACKPACK,
						"diving apparatus", "Borrow a deep sea apparatus from Spencer on the Zenith", true);
				}
				if (stop == LumbridgeTrip.Stop.RR_GEAR || stop == LumbridgeTrip.Stop.RR_DIVE)
					instructions.add("Dismiss any follower before diving. Equip the Medallion of the Deep or the helmet and breathing apparatus.");
				if (stop == LumbridgeTrip.Stop.RR_FIRST_DREDGER || stop == LumbridgeTrip.Stop.RR_LOBSTER)
					instructions.add("Bring combat gear and food for the giant lobster. Move away from the blue particles.");
				return gear + conchFood(packing);
			case CheckpointId.RR_FINISH:
				instructions.add("Leave one slot for the Bosun’s workbench schematic.");
				return 1;
			default:
				return 0;
		}
	}

	private static int conchFood(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.LOBSTER,
			"combat food", "Bring enough cooked food for the fight", false);
	}

	private static int conchAxe(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "woodcutting axe",
			"Use an axe you can chop with or take the bronze axe north of the calquat patch", true);
	}

	private static int conchTools(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
			"Pick up a hammer in the blacksmith’s workshop", true)
			+ takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw",
				"Pick up a saw in Elder Raley’s house", true);
	}

	private static int conchMaterial(TripPacking packing, int material, int amount)
	{
		var names = List.of("sea shells", "Tortugan scutes", "jatoba logs");
		var sources = List.of("Pick them up on The Summer Shore beach", "Pick them up around the village",
			"Chop jatoba trees west of the village");
		return remainingSupply(packing, ConchProgress.MATERIALS.get(material), amount, names.get(material),
			Action.OBTAIN, sources.get(material));
	}

	private static int witchavenPack(TripPacking packing, WitchavenProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		var altar = WitchavenProgress.altar(stop);
		if (altar != null)
		{
			int blanks = Math.min(WitchavenProgress.ESSENCE_ALLOWANCE,
				packing.items.carried(altar.blank) + packing.items.banked(altar.blank));
			int room = remainingSupply(packing, altar.blank, Math.max(1, blanks), "blank quest rune", Action.OBTAIN,
				"Use the matching Shape option on its quest page");
			if (!altar.inside(progress.player))
			{
				if (progress.useAbyss(altar))
					instructions.add("Use the Mage of Zamorak north of Edgeville and enter the matching rift in the Abyss. Bring an escape teleport.");
				else
					room += takeOneOf(packing, altar.access, altar.talisman, "altar access",
						"Bring a matching talisman, tiara or other altar access item", true);
			}
			return room;
		}
		switch (stop.ordinal())
		{
			case CheckpointId.SEA_START: case CheckpointId.SEA_PASTE:
				return witchavenPaste(packing);
			case CheckpointId.SEA_BAILEY: case CheckpointId.SEA_GLASS: case CheckpointId.SEA_STICKS: case CheckpointId.SM_SLUG: case CheckpointId.SM_PAGE_ONE: case CheckpointId.SM_PAGE_TWO:
				return 1;
			case CheckpointId.SEA_DRY:
				return questItemQuantity(packing, ItemID.BROKEN_GLASS, 1, "broken glass", "Pick it up by Bailey")
					+ questItemQuantity(packing, ItemID.DAMP_STICKS, 1, "damp sticks", "Collect them beside the platform ladder");
			case CheckpointId.SEA_LIGHT:
				return questItemQuantity(packing, ItemID.DRY_STICKS, 1, "dry sticks", "Use broken glass on damp sticks")
					+ questItemQuantity(packing, ItemID.TORCH_UNLIT, 1, "unlit torch", "Ask Bailey for a torch");
			case CheckpointId.SEA_RESCUE: case CheckpointId.SEA_RESCUE_LADDER:
				return questItemQuantity(packing, ItemID.TORCH_LIT, 1, "lit torch", "Rub dry sticks together with Bailey’s torch");
			case CheckpointId.SM_START:
				return takeOneOf(packing, WitchavenProgress.COMMORBS, ItemID.WANTED_CRYSTAL_BALL,
					"Commorb", "Speak to Sir Tiffy for a replacement", false);
			case CheckpointId.SM_SCAN:
				return 1 + witchavenOrb(packing);
			case CheckpointId.SM_JORRAL:
				return 1 + witchavenOrb(packing) + questItemQuantity(packing, ItemID.SLUG2_TRANSCRIPT, 1,
					"door transcription", "Scan the imposing door with the Commorb v2");
			case CheckpointId.SM_TRANSLATION:
				return witchavenOrb(packing);
			case CheckpointId.SM_FRAGMENTS:
				return 3 + witchavenOrb(packing) + witchavenPaste(packing);
			case CheckpointId.SM_PASTE: case CheckpointId.SM_REPAIR:
				int room = witchavenOrb(packing);
				for (int id : WitchavenProgress.FRAGMENTS)
					room += questItemQuantity(packing, id, 1, "torn page fragment", "Ask Col. O’Niall for the torn page");
				return room + (stop == LumbridgeTrip.Stop.SM_PASTE ? witchavenPaste(packing)
					: questItemQuantity(packing, ItemID.SLUG2_SLUG_PASTE, 1, "sea-slug glue", "Ask Bailey on the Fishing Platform"));
			case CheckpointId.SM_SAIL: case CheckpointId.SM_GLUE:
				return witchavenOrb(packing) + questItemQuantity(packing, ItemID.SLUG2_SEASLUG_YOUNG, 1,
					"dead sea slug", "Pick up the slug near the imposing door");
			case CheckpointId.SM_SHAPE:
				var requiredPages = new java.util.LinkedHashSet<Integer>();
				for (var rune : WitchavenProgress.Altar.values())
					if (!progress.applied(rune) && !progress.owns(rune.charged) && !progress.owns(rune.blank)) requiredPages.add(rune.page);
				int missing = witchavenOrb(packing)
					+ takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "Get a chisel from a general store", false);
				for (int page : requiredPages)
					missing += questItemQuantity(packing, page, 1, "shaping page", "Recover the corresponding page in Witchaven");
				int essential = progress.missingBlanks();
				int desired = Math.max(essential, Math.min(essential * WitchavenProgress.ESSENCE_ALLOWANCE,
					packing.items.carried(ItemID.BLANKRUNE) + packing.items.carried(ItemID.BLANKRUNE_HIGH)
						+ Math.max(0, 28 - packing.items.inventory.size() - requiredPages.size() - 2)));
				int essence = packing.take(ItemID.BLANKRUNE, desired, "rune essence");
				essence += packing.take(ItemID.BLANKRUNE_HIGH, desired - essence, "pure essence");
				if (essence < desired)
				{
					packing.entries.add(new Entry(packing.items.ironman ? Action.OBTAIN : Action.BUY,
						ItemID.BLANKRUNE, desired - essence, "rune or pure essence",
						packing.items.ironman ? "Mine essence or collect it from eligible rewards" : "Buy essence or mine it"));
					missing += desired - essence;
				}
				instructions.add("Shape at least one blank of every outstanding type. Make spares as inventory space permits.");
				return missing;
			case CheckpointId.SM_SEAL:
				int slots = witchavenOrb(packing);
				for (var rune : WitchavenProgress.Altar.values())
					if (!progress.applied(rune))
						slots += questItemQuantity(packing, rune.charged, 1, "charged quest rune", "Charge the blank rune at its altar");
				instructions.add("Bring melee equipment and food for the Slug Prince after unsealing the door.");
				return slots;
			case CheckpointId.SM_BOSS:
				instructions.add("Only melee can damage the Slug Prince. Bring suitable equipment and food.");
				return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.LOBSTER,
					"combat food", "Bring cooked food you can replace on your account", false);
			default:
				return 0;
		}
	}

	private static int witchavenPaste(TripPacking packing)
	{
		return remainingStackSupply(packing, ItemID.SWAMPPASTE, 1, "swamp paste",
			packing.items.ironman ? Action.OBTAIN : Action.BUY,
			"Buy from Rasolo or the Port Khazard general store, or cook flour mixed with swamp tar");
	}

	private static int witchavenOrb(TripPacking packing)
	{
		return questItemQuantity(packing, ItemID.SLUG2_CRYSTAL_BALL, 1, "Commorb v2", "Ask Sir Tiffy for a replacement if lost");
	}

	private static int ardougnePack(TripPacking packing, ArdougneQuestProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.CW_WATER:
				return remainingSupply(packing, ItemID.BUCKET_EMPTY, 1, "bucket", Action.OBTAIN,
					"Pick up the bucket by Cedric’s well and fill it there");
			case CheckpointId.CW_BLACK:
				if (equipped(packing.items, ArdougneQuestProgress.COOLING_GLOVES)) return 1;
				int coolant = takeOneOf(packing, ArdougneQuestProgress.COOLANTS, ItemID.BUCKET_WATER, "black cog cooling supplies",
					"Fill a bucket at Cedric’s well or use a jug of water, ice gloves or smiths gloves (i)", false);
				instructions.add("Equip cooling gloves before taking the cog, or use water on the cog.");
				return coolant + 1;
			case CheckpointId.CW_WHITE:
				return packing.items.carried(ItemID.RAT_POISON) > 0 ? 1 : 2;
			case CheckpointId.CW_RED: case CheckpointId.CW_BLUE_LADDER: case CheckpointId.CW_BLUE:
				return 1;
			case CheckpointId.CW_RED_FIT: case CheckpointId.CW_BLACK_FIT: case CheckpointId.CW_WHITE_FIT: case CheckpointId.CW_BLUE_FIT:
				for (var cog : ArdougneQuestProgress.Cog.values())
					if (stop == cog.fit)
						return questItemQuantity(packing, cog.item, 1, cog.name().toLowerCase(java.util.Locale.ROOT) + " cog",
							"Recover this cog from its chamber");
				throw new IllegalArgumentException("No Clock Tower cog for " + stop);
			case CheckpointId.MONK_BLANKET_HAND:
				return questItemQuantity(packing, ItemID.CHILDS_BLANKET, 1, "child’s blanket", "Collect the blanket in the thieves’ den");
			case CheckpointId.MONK_START: case CheckpointId.MONK_CEDRIC: case CheckpointId.MONK_WATER:
				int water = packing.take(ItemID.JUG_WATER, 1, "jug of water") == 0
					? remainingSupply(packing, ItemID.JUG_EMPTY, 1, "empty jug", Action.OBTAIN,
						"Get a jug of water from Port Khazard’s general store") : 0;
				if (packing.items.carried(ItemID.JUG_WATER) + packing.items.banked(ItemID.JUG_WATER) == 0)
					instructions.add("Fill an empty jug at a sink or use a bucket of water on it. The well only fills the bucket.");
				if (progress.monkStage <= 40)
					water += takeOneOf(packing, ArdougneQuestProgress.CART_WOOD, ItemID.LOGS, "cart repair wood",
						"Cut a regular tree with an axe or collect a plank south-west of the Port Khazard bank chest", false);
				return water;
			case CheckpointId.MONK_WOOD:
				return takeOneOf(packing, ArdougneQuestProgress.CART_WOOD, ItemID.LOGS, "cart repair wood",
					"Cut a regular tree with an axe or collect a plank south-west of the Port Khazard bank chest", false);
			case CheckpointId.TOT_CRATE:
				return questItemQuantity(packing, ItemID.TRIBAL_TOTEM_LABEL, 1, "address label", "Investigate the north-eastern crate at the depot");
			case CheckpointId.TOT_FINISH:
				return questItemQuantity(packing, ItemID.TRIBAL_TOTEM, 1, "tribal totem", "Search the chest upstairs in Handelmort mansion");
			default:
				return 0;
		}
	}

	private static int elementalWorkshopPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		var progress = route.elementalWorkshop;
		switch (stop.ordinal())
		{
			case CheckpointId.EW1_BOOK: case CheckpointId.EW1_KEY: case CheckpointId.EW1_SLASHED_BOOK: case CheckpointId.EW1_NEEDLE: case CheckpointId.EW1_LEATHER: case CheckpointId.EW1_BOWL:
			case CheckpointId.EW2_BOOK: case CheckpointId.EW2_KEY: case CheckpointId.EW2_HATCH_KEY: case CheckpointId.EW2_PRIMED: case CheckpointId.EW2_MIND_BAR:
				return 1;
			case CheckpointId.EW1_READ:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK, "battered book",
					"Search the bookcase south-west of the Seers' Village bank");
			case CheckpointId.EW1_SLASH:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK, "battered book",
					"Search the bookcase south-west of the Seers' Village bank")
					+ takeOneOf(packing, ElementalWorkshopProgress.SLASH_TOOLS, ItemID.KNIFE, "knife or slash weapon",
						"Take a knife from the house north of the Seers' Village church", true);
			case CheckpointId.EW1_ENTER:
				int enter = workshopKey(packing, progress) + workshopHammer(packing)
					+ workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK_SLASHED, "slashed book",
						"Make the slashed book when you recover the battered key");
				if (!progress.bellows) enter += remainingStackSupply(packing, ItemID.THREAD, 1, "thread",
					packing.items.ironman ? Action.OBTAIN : Action.BUY, "Buy a spool of thread at a crafting shop");
				return enter + workshopMetalPrep(packing, route, progress.firstTarget);
			case CheckpointId.EW1_BELLOWS:
				return takeOneOf(packing, ElementalWorkshopProgress.NEEDLES, ItemID.NEEDLE, "needle",
					"Search the stacked crates in the west room", false)
					+ questItem(packing, ItemID.LEATHER, "leather", "Search the crate north-west of the hatch")
					+ remainingStackSupply(packing, ItemID.THREAD, 1, "thread",
						packing.items.ironman ? Action.OBTAIN : Action.BUY, "Buy a spool of thread at a crafting shop");
			case CheckpointId.EW1_LAVA:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_LAVA_BOWL, "stone bowl",
					"Search the crates north-east of the central hatch");
			case CheckpointId.EW1_FIRE:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_LAVA_BOWL_FULL, "bowl of lava", "Fill the bowl at the lava trough");
			case CheckpointId.EW1_ORE: case CheckpointId.EW2_ORE:
				int target = stop == LumbridgeTrip.Stop.EW1_ORE ? progress.firstTarget : progress.secondTarget;
				int missing = Math.max(0, target - progress.ore - progress.bars);
				instructions.add("Gather " + missing + " more elemental ore from the elementals awakened by mining the rocks.");
				return missing + workshopMetalPrep(packing, route, target);
			case CheckpointId.EW1_SMELT: case CheckpointId.EW2_SMELT:
				int wanted = stop == LumbridgeTrip.Stop.EW1_SMELT ? progress.firstTarget : progress.secondTarget;
				int toSmelt = Math.max(0, wanted - progress.bars);
				return workshopCoal(packing, toSmelt)
					+ remainingSupply(packing, ItemID.ELEMENTAL_WORKSHOP_ORE, toSmelt, "elemental ore", Action.OBTAIN,
						"Mine an elemental rock and defeat the awakened earth elemental for each missing ore");
			case CheckpointId.EW1_FINISH:
				instructions.add("Use one bar for the shield. Keep any spare elemental metal for Elemental Workshop II.");
				return workshopHammer(packing)
					+ workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_BAR, "elemental metal", "Smelt elemental ore with four coal")
					+ workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_SHIELD_BOOK_SLASHED, "slashed book", "Search the original bookcase again");
			case CheckpointId.EW2_READ:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK, "beaten book", "Search the Exam Centre bookcase");
			case CheckpointId.EW2_SCROLL:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_2_NOTE, "workshop scroll", "Read the beaten book");
			case CheckpointId.EW2_ENTER:
				return workshopKey(packing, progress) + workshopHammer(packing)
					+ workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK, "beaten book", "Search the Exam Centre bookcase")
					+ workshopMetalPrep(packing, route, progress.secondTarget);
			case CheckpointId.EW2_HATCH:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_2_KEY, "hatch key",
					"Read the scroll and search the machinery in the northern room");
			case CheckpointId.EW2_SCHEMATICS: return 2;
			case CheckpointId.EW2_CLAW:
				return workshopHammer(packing)
					+ workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_CLAW_BOOK, "crane schematic", "Search the lower workshop schematic crate")
					+ workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_BAR, "elemental metal", "Smelt elemental ore with four coal");
			case CheckpointId.EW2_CRANE:
				return workshopItem(packing, ItemID.ELEM_BROKEN_FINGER, "crane claw", "Make one claw on the central workbench");
			case CheckpointId.EW2_PARTS:
				return (progress.missingSmallCog ? 1 : 0) + (progress.missingMediumCog ? 1 : 0)
					+ (progress.missingLargeCog ? 1 : 0) + (!progress.pipeRepaired && !progress.has(ItemID.ELEM2_SPARE_PIPE) ? 1 : 0);
			case CheckpointId.EW2_TANK_PIPE:
				return workshopItem(packing, ItemID.ELEM2_SPARE_PIPE, "spare pipe", "Search the crates on the workshop catwalk");
			case CheckpointId.EW2_COGS:
				instructions.add("If a cog is fitted to the wrong peg, remove it before placing it on the right peg.");
				return (progress.missingSmallCog ? 1 : 0) + (progress.missingMediumCog ? 1 : 0) + (progress.missingLargeCog ? 1 : 0);
			case CheckpointId.EW2_LOAD:
				return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_BAR, "elemental metal", "Smelt elemental ore with four coal");
			case CheckpointId.EW2_EXTRACTOR:
				return workshopItem(packing, ItemID.ELEM_PRIMED_BAR, "primed bar", "Finish the four stations of the priming machine");
			case CheckpointId.EW2_POWER:
				instructions.add("Sit in the extractor chair when your current Magic level is at least 20.");
				return 0;
			case CheckpointId.EW2_FINISH:
				return workshopHammer(packing)
					+ workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_HELM_BOOK, "beaten book", "Search the Exam Centre bookcase")
					+ workshopItem(packing, ItemID.ELEM_MIND_BAR, "primed mind bar", "Collect it from the mind extractor");
			default: return 0;
		}
	}

	private static int workshopItem(TripPacking packing, int item, String name, String source)
	{
		return remainingSupply(packing, item, 1, name, Action.OBTAIN, source);
	}

	private static int workshopKey(TripPacking packing, ElementalWorkshopProgress progress)
	{
		if (progress.ringKey && packing.items.carried(ItemID.ELEMENTAL_WORKSHOP_KEY) == 0)
			return workshopItem(packing, ItemID.FAVOUR_KEY_RING, "steel key ring holding the battered key", "Check the key ring");
		return workshopItem(packing, ItemID.ELEMENTAL_WORKSHOP_KEY, "battered key", "Recover the key from the original bookcase");
	}

	private static int workshopHammer(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Get a hammer from a general store", true);
	}

	private static int workshopCoal(TripPacking packing, int bars)
	{
		return remainingSupply(packing, ItemID.COAL, ElementalWorkshopProgress.COAL_PER_BAR * bars, "coal",
			packing.items.ironman ? Action.OBTAIN : Action.BUY, "Mine coal at Mining 30 or bring coal you already own");
	}

	private static int workshopMetalPrep(TripPacking packing, RegionalRoute route, int target)
	{
		var progress = route.elementalWorkshop;
		int bars = Math.min(target, progress.bars);
		int ores = Math.min(target - bars, progress.ore);
		return (target > bars + ores ? takePickaxe(packing, route.currentMining()) : 0)
			+ workshopCoal(packing, target - bars)
			+ remainingSupply(packing, ItemID.ELEMENTAL_WORKSHOP_BAR, bars, "elemental metal",
				Action.OBTAIN, "Bring your existing elemental metal")
			+ remainingSupply(packing, ItemID.ELEMENTAL_WORKSHOP_ORE, ores, "elemental ore",
				Action.OBTAIN, "Bring any elemental ore you already own");
	}

	private static int eaglesPeakPack(TripPacking packing, EaglesPeakProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.EP_BOOK: return 1;
			case CheckpointId.EP_READ:
				return questItem(packing, ItemID.HUNTING_BOOK_OF_BIRDS, "bird book", "Search the books at Nickolaus's camp");
			case CheckpointId.EP_ENTER:
				return questItem(packing, ItemID.EAGLEPEAK_METAL_FEATHER, "metal feather", "Read the bird book or search the books again");
			case CheckpointId.EP_FEATHERS:
				instructions.add("Collect " + (progress.disguiseFeathers - progress.feathers) + " more feathers from the piles in the main cavern.");
				return 1;
			case CheckpointId.EP_TAILOR:
				instructions.add("Unequip your headgear and cape before the hand-in. Leave room for the two disguises.");
				return progress.disguiseSlots + remainingStackSupply(packing, ItemID.HUNTING_EAGLE_FEATHER, progress.disguiseFeathers, "eagle feathers",
					Action.OBTAIN, "Collect feathers from the main cavern")
					+ remainingSupply(packing, ItemID.YELLOWDYE, progress.disguiseMaterials, "yellow dye",
						packing.items.ironman ? Action.OBTAIN : Action.BUY, "")
					+ remainingStackSupply(packing, ItemID.SWAMP_TAR, progress.disguiseMaterials, "swamp tar",
						packing.items.ironman ? Action.OBTAIN : Action.BUY, "")
					+ coinBudget(packing, progress.disguiseFee, "disguise fee", "");
			case CheckpointId.EP_WINCHES:
				instructions.add("Operate the " + progress.winches + " remaining corner winches.");
				return 0;
			case CheckpointId.EP_GOLD_PUZZLE:
				instructions.add("Take odd birdseed from the holder inside the gold chamber. Bring up to six before starting the puzzle.");
				return Math.max(0, (progress.goldBirds == 5 ? 6 : 1) - packing.items.carried(ItemID.EAGLEPEAK_BIRD_SEED));
			case CheckpointId.EP_BRONZE_TAKE: case CheckpointId.EP_SILVER_TAKE: case CheckpointId.EP_GOLD_TAKE: return 1;
			case CheckpointId.EP_DOOR:
				int slots = 0;
				if (!progress.bronzeInserted)
					slots += questItem(packing, EaglesPeakProgress.FEATHER_IDS.get(0), "bronze feather", "Retrieve it from the winch chamber");
				if (!progress.silverInserted)
					slots += questItem(packing, EaglesPeakProgress.FEATHER_IDS.get(1), "silver feather", "Retrieve it from the kebbit's opening");
				if (!progress.goldInserted)
					slots += questItem(packing, EaglesPeakProgress.FEATHER_IDS.get(2), "gold feather", "Retrieve it from the mechanical eagle chamber");
				return slots;
			case CheckpointId.EP_RESCUE:
				instructions.add("Wear one disguise and bring the other set for Nickolaus.");
				int beaks = equipped(packing.items, List.of(ItemID.HUNTING_FAKE_BEAK)) ? 1 : 2;
				int capes = equipped(packing.items, List.of(ItemID.HUNTING_EAGLE_CAPE)) ? 1 : 2;
				return remainingSupply(packing, ItemID.HUNTING_FAKE_BEAK, beaks, "fake beak", Action.OBTAIN,
					"Ask Azyff to replace a lost disguise")
					+ remainingSupply(packing, ItemID.HUNTING_EAGLE_CAPE, capes, "eagle cape", Action.OBTAIN,
						"Ask Azyff to replace a lost disguise");
			case CheckpointId.EP_TRAIN: return 2;
			case CheckpointId.EP_FERRET:
				return 1 + questItem(packing, ItemID.HUNTING_BOX_TRAP, "box trap", "Get one from a Hunter shop if you lost Nickolaus's trap");
			case CheckpointId.EP_FINISH:
				return questItem(packing, ItemID.HUNTING_FERRET, "ferret", "Learn to trap ferrets from Nickolaus or replace one with a box trap");
			default: return 0;
		}
	}

	private static int atFirstLightPack(TripPacking packing, AtFirstLightProgress progress, LumbridgeTrip.Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.AFL_WOLF: case CheckpointId.AFL_SMOOTH: case CheckpointId.AFL_STICKY: case CheckpointId.AFL_SAMPLE: case CheckpointId.AFL_HAMMER: case CheckpointId.AFL_TRIM:
			case CheckpointId.AFL_REPORT: case CheckpointId.AFL_NEEDLE:
				return 1 + (stop == LumbridgeTrip.Stop.AFL_REPORT ? questItem(packing, ItemID.AFL_FUR_PREPPED,
					"trimmed fur", "Collect the trimmed fur from Atza") : 0);
			case CheckpointId.AFL_MOUSE:
				return questItem(packing, ItemID.POH_TOY_MOUSE_UNWOUND, "toy mouse", "Ask Wolf for a toy mouse");
			case CheckpointId.AFL_DISTRACT:
				return questItem(packing, ItemID.POH_TOY_MOUSE_WOUND, "wound toy mouse", "Wind up the toy mouse from Wolf");
			case CheckpointId.AFL_TRAP:
				return 1 + coinBudget(packing, 41, "box trap", "");
			case CheckpointId.AFL_FOX:
				if (progress.tails >= 2)
					return remainingStackSupply(packing, ItemID.HUNTING_JERBOA_TAIL, 2, "jerboa tails",
						packing.items.ironman ? Action.OBTAIN : Action.BUY, "Catch embertailed jerboas or bring two tails from bank");
				return questItem(packing, ItemID.HUNTING_BOX_TRAP, "box trap", "Use Nickolaus's box trap or buy one from Imia");
			case CheckpointId.AFL_TAILS:
				int wanted = progress.stage >= 6 || progress.has(ItemID.AFL_POULTICE) ? 1 : 2;
				return remainingStackSupply(packing, ItemID.HUNTING_JERBOA_TAIL, wanted, "jerboa tails", Action.OBTAIN, "")
					+ questItem(packing, ItemID.HUNTING_BOX_TRAP, "box trap", "");
			case CheckpointId.AFL_MIX:
				return questItem(packing, ItemID.AFL_LEAF1, "smooth leaf", "Search the bush near Fox")
					+ questItem(packing, ItemID.AFL_LEAF2, "sticky leaf", "Search the rough bush near Locus Oasis")
					+ remainingStackSupply(packing, ItemID.HUNTING_JERBOA_TAIL, 2, "jerboa tails",
						packing.items.ironman ? Action.OBTAIN : Action.BUY, "Catch embertailed jerboas. Save one tail for the bed");
			case CheckpointId.AFL_HEAL:
				return questItem(packing, ItemID.AFL_POULTICE, "makeshift poultice", "Combine one jerboa tail and both leaves");
			case CheckpointId.AFL_ATZA:
				return questItem(packing, ItemID.AFL_FUR, "fur sample", "Ask Fox for another fur sample");
			case CheckpointId.AFL_REPAIR:
				return takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
					"Pick up the hammer from the house north of Atza", true);
			case CheckpointId.AFL_DELIVER:
				return questItem(packing, ItemID.AFL_REPORT, "Fox's report", "Ask Fox for another copy of his report");
			case CheckpointId.AFL_BED:
				return takeOneOf(packing, AtFirstLightProgress.NEEDLES, ItemID.NEEDLE, "needle",
					"Collect the needle from the Hunter Guild's fur shop", false)
					+ questItem(packing, ItemID.AFL_FUR_PREPPED, "trimmed fur", "Speak to Atza")
					+ remainingStackSupply(packing, ItemID.HUNTING_JERBOA_TAIL, 1, "jerboa tail",
						packing.items.ironman ? Action.OBTAIN : Action.BUY, "Catch embertailed jerboas for a replacement tail");
			default: return 0;
		}
	}

	private static int monkeyTwoPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		var progress = route.monkeyTwo;
		var atoll = "Bring poison protection and an emergency teleport when travelling around Ape Atoll.";
		switch (stop.ordinal())
		{
			case CheckpointId.MM2_HANDKERCHIEF: case CheckpointId.MM2_BOOK: case CheckpointId.MM2_PAW:
				return 1;
			case CheckpointId.MM2_ANITA:
				return questItem(packing, ItemID.MM2_ANITAS_HANDKERCHIEF, "Anita's handkerchief",
					"Investigate the branch outside Glough's house");
			case CheckpointId.MM2_SEARCH: return 3;
			case CheckpointId.MM2_LEMON:
				return questItem(packing, ItemID.MM2_MYSTERIOUS_NOTE, "mysterious note", "Search the fireplace in Glough's hidden room")
					+ questItem(packing, ItemID.LEMON, "lemon", "Buy one from the Grand Tree food shop")
					+ questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Get one from a herblore shop");
			case CheckpointId.MM2_HEAT:
				return questItem(packing, ItemID.MM2_MYSTERIOUS_NOTE_LEMON, "lemon-treated note", "Use your pestle and mortar with the lemon and note");
			case CheckpointId.MM2_GRAPES:
				if (progress.note == 3)
					return questItem(packing, ItemID.MM2_GLOUGHS_NOTE, "scrawled note", "Read the note after revealing the hidden writing");
				int note = questItem(packing, ItemID.MM2_MYSTERIOUS_NOTE_HEATED, "heated note", "Use the treated note on the candles");
				if (progress.readyBrush)
					return note + questItem(packing, ItemID.MM2_BRUSH_GRAPEJUICE, "juice-coated brush", "Use a pestle and mortar with grapes and the brush");
				return note + questItem(packing, ItemID.MM2_BRUSH, "brush", "Search the crates in Glough's hidden room")
					+ questItem(packing, ItemID.GRAPES, "grapes", "Buy grapes at the Grand Tree food shop")
					+ questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Get one from a herblore shop");
			case CheckpointId.MM2_TRANSLATE:
				return questItem(packing, ItemID.GRANDTREE_TRANSLATIONBOOK, "translation book", "Ask King Narnode for a replacement")
					+ questItem(packing, ItemID.MM2_GLOUGHS_NOTE, "scrawled note", "Recover the note in Glough's house");
			case CheckpointId.MM2_KING_NOTE: case CheckpointId.MM2_ANITA_NOTE:
				return questItem(packing, ItemID.MM2_GLOUGHS_NOTE, "scrawled note", "Recover the note in Glough's house");
			case CheckpointId.MM2_RETURN_NOTE:
				return questItem(packing, ItemID.MM2_TRANSLATED_NOTE, "translated note", "Ask Anita to translate the note");
			case CheckpointId.MM2_LORI: case CheckpointId.MM2_AUGUSTE:
				instructions.add("Bank prohibited weapons and armour before travelling to Entrana. Use one unnoted regular log for the balloon or take the monks' boat from Port Sarim.");
				takeAvailableOne(packing, List.of(ItemID.LOGS), "regular log for the Entrana flight");
				return 0;
			case CheckpointId.MM2_ENTRANA_REPORT:
				takeAvailableOne(packing, List.of(ItemID.MAGIC_LOGS), "magic log for the Grand Tree flight");
				return 0;
			case CheckpointId.MM2_GARKOR: case CheckpointId.MM2_AWOW: case CheckpointId.MM2_PLAN: case CheckpointId.MM2_ARCHER:
				instructions.add(atoll);
				int kit = monkeyTwoDisguise(packing, false);
				if (stop == LumbridgeTrip.Stop.MM2_ARCHER && packing.take(ItemID.MM_MONKEY_TALISMAN, 1, "monkey talisman") == 0)
				{
					kit += remainingSupply(packing, ItemID.MM_MONKEY_TALISMAN, 1, "monkey talisman", Action.OBTAIN, "")
						+ coinBudget(packing, 1000, "coins for a monkey talisman", "Allow for the purchase when applicable");
				}
				return kit;
			case CheckpointId.MM2_TRACK: case CheckpointId.MM2_AGILITY: case CheckpointId.MM2_TANK: case CheckpointId.MM2_KRUK:
				int reserve = monkeyTwoCombat(packing, instructions)
					+ takeOneOf(packing, ItemCollections.LIGHT_SOURCES.getItems(), ItemID.LIT_CANDLE, "lit light source",
						"Light a candle or bring a covered lantern", true);
				if (stop == LumbridgeTrip.Stop.MM2_TANK || stop == LumbridgeTrip.Stop.MM2_TRACK && progress.tank)
				{
					instructions.add("Bring a weapon that cuts webs, a pickaxe and a plank for the southern tank route.");
					reserve += takePickaxe(packing, route.currentMining())
						+ questItem(packing, ItemID.WOODPLANK, "plank", "Buy a normal plank or have the sawmill operator cut a log")
						+ takeOneOf(packing, MonkeyMadnessTwoProgress.SLASH, ItemID.KNIFE, "web-cutting weapon",
							"Bring a weapon with Slash, or a knife for the webs", true);
				}
				if (stop == LumbridgeTrip.Stop.MM2_TRACK)
					reserve += monkeyTwoDisguise(packing, false) + 1;
				return reserve;
			case CheckpointId.MM2_GREEGREE:
				return monkeyTwoDisguise(packing, false)
					+ questItem(packing, ItemID.MM2_KRUK_REMAINS, "Kruk's paw", "Search Kruk's remains")
					+ questItem(packing, ItemID.MM_MONKEY_TALISMAN, "monkey talisman", "Buy from Tutab or ask the monkey child");
			case CheckpointId.MM2_AWOW_KRUK: case CheckpointId.MM2_GARKOR_KRUK: case CheckpointId.MM2_LEADERS: case CheckpointId.MM2_SMITH: case CheckpointId.MM2_FLEET:
			case CheckpointId.MM2_GARKOR_LAB: case CheckpointId.MM2_BARS: case CheckpointId.MM2_LAB: case CheckpointId.MM2_INCUBATOR:
			case CheckpointId.MM2_AWOW_REPORT: case CheckpointId.MM2_GARKOR_LAST:
				return monkeyTwoDisguise(packing, true);
			case CheckpointId.MM2_GARKOR_REPORT:
				instructions.add("Leave the laboratory and return to Marim.");
				return monkeyTwoDisguise(packing, true);
			case CheckpointId.MM2_PLATFORM: case CheckpointId.MM2_CHARGES:
				int satchels = packing.items.carried(ItemID.MM2_EXPLOSIVES_SATCHEL)
					+ packing.items.carried(ItemID.MM2_EXPLOSIVES_SATCHEL_FULL);
				instructions.add("Follow the platform guide to refill and place the remaining " + progress.charges + " charges.");
				return monkeyTwoDisguise(packing, true) + Math.max(0, progress.charges - satchels);
			case CheckpointId.MM2_KOB: case CheckpointId.MM2_KEEF:
				instructions.add("Prepare Protect from Melee before the challenge, and bring enough food to survive damage through prayer.");
				return monkeyTwoCombat(packing, instructions)
					+ (stop == LumbridgeTrip.Stop.MM2_KEEF && progress.agility < 71
						? coinBudget(packing, 20, "Gu'Tanoth bridge toll", "Bring coins for the western approach") : 0);
			case CheckpointId.MM2_ONYX:
				int disguise = monkeyTwoDisguise(packing, true);
				if (progress.deconstructedOnyx)
					return disguise + questItem(packing, ItemID.MM2_DECONSTRUCTED_ONYX, "deconstructed onyx", "Use a chisel on the charged onyx");
				disguise += questItem(packing, ItemID.CHISEL, "chisel", "Search the laboratory crate");
				if (progress.chargedOnyx)
					return disguise + questItem(packing, ItemID.MM2_CHARGED_ONYX, "charged onyx", "Tamper with the laboratory device");
				return disguise + questItem(packing, ItemID.HAMMER, "hammer", "Search the laboratory crate");
			case CheckpointId.MM2_NARNODE_SIEGE: case CheckpointId.MM2_NIEVE: case CheckpointId.MM2_BREACH: case CheckpointId.MM2_CAVERN:
				instructions.add("Bring equipment and ammunition or runes for two combat styles.");
				return monkeyTwoCombat(packing, instructions);
			case CheckpointId.MM2_GLOUGH:
				instructions.add("Prepare for three phases. Bring appropriate weapons, food and prayer supplies.");
				return monkeyTwoCombat(packing, instructions);
			case CheckpointId.MM2_FINISH:
				instructions.add("Duke offers two optional 50,000 XP combat choices after Daero's training.");
				return 1;
			default: return 0;
		}
	}

	private static int monkeyTwoDisguise(TripPacking packing, boolean kruk)
	{
		return takeOneOf(packing, kruk ? List.of(ItemID.MM2_KRUK_GREEGREE) : MonkeyMadnessTwoProgress.NINJA,
			kruk ? ItemID.MM2_KRUK_GREEGREE : ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_NINJA_MONKEY,
			kruk ? "Kruk greegree" : "ninja greegree", "Speak to Zooknock about making or recovering the disguise", true)
			+ takeOneOf(packing, List.of(ItemID.MM_AMULET_OF_MONKEY_SPEAK), ItemID.MM_AMULET_OF_MONKEY_SPEAK,
				"m'speak amulet", "Recover your Monkey Madness I amulet before entering Marim", true);
	}

	private static int monkeyTwoCombat(TripPacking packing, List<String> instructions)
	{
		instructions.add("Bring food, a way to restore Prayer and a one-click emergency teleport.");
		takeAvailableOne(packing, ItemCollections.PRAYER_POTIONS.getItems(), "prayer potion or restore");
		takeAvailableOne(packing, ItemCollections.ANTIPOISONS.getItems(), "poison protection");
		return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.SWORDFISH, "combat food",
			"Bring enough healing and recovery supplies for this part of the quest", false);
	}

	private static int watchtowerPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		var progress = route.watchtower;
		Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		switch (stop.ordinal())
		{
			case CheckpointId.WT_NAILS: case CheckpointId.WT_OG: case CheckpointId.WT_CAKE: return 1;
			case CheckpointId.WT_MAP:
				int toll = progress.atCityGuard ? 0 : coinBudget(packing, 20, "broken bridge toll",
					"Bring 20 coins to cross the bridge again, or use the Agility 71 shortcut");
				return progress.stage >= 6 ? 1 + toll : 1 + toll
					+ remainingStackSupply(packing, ItemID.DEATHRUNE, 1, "death rune", supply, "");
			case CheckpointId.WT_CLUE:
				return questItem(packing, ItemID.FINGERNAILS, "fingernails", "Search the north-west bush outside the Watchtower");
			case CheckpointId.WT_GREW: case CheckpointId.WT_YELLOW:
				return progress.atGrew ? 1 : 1 + remainingSupply(packing, ItemID.ROPE, 1, "rope", supply, "");
			case CheckpointId.WT_TOBAN_ENTER:
				instructions.add("Bring gear and food to defeat Gorad.");
				return progress.has(ItemID.RELICPART3) ? 1 : 1
					+ remainingSupply(packing, ItemID.DRAGON_BONES, 1, "dragon bones", supply, "");
			case CheckpointId.WT_TOOTH:
				instructions.add("Bring your normal combat gear and food for Gorad. Keep room for his tooth.");
				return 1 + takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.SWORDFISH,
					"combat food", "", false);
			case CheckpointId.WT_BONES:
				return remainingSupply(packing, ItemID.DRAGON_BONES, 1, "dragon bones", supply, "");
			case CheckpointId.WT_GOLD:
				return 1 + questItem(packing, ItemID.TOBAN_KEY, "Toban's key", "Get the key from Og north-west of Yanille");
			case CheckpointId.WT_GREW_RETURN:
				int rope = progress.atGrew ? 0 : remainingSupply(packing, ItemID.ROPE, 1, "rope", supply, "");
				return 1 + rope + questItem(packing, ItemID.OGRETOOTH, "Gorad's tooth",
					"Defeat Gorad on Toban's island and leave room for the tooth");
			case CheckpointId.WT_OG_RETURN:
				return questItem(packing, ItemID.STOLEN_GOLD, "Og's stolen gold", "Open Toban's chest with the key from Og");
			case CheckpointId.WT_RELIC:
				return questItem(packing, ItemID.RELICPART1, "Og's relic piece", "Return the stolen gold to Og")
					+ questItem(packing, ItemID.RELICPART2, "Grew's relic piece", "Trade Gorad's tooth to Grew")
					+ questItem(packing, ItemID.RELICPART3, "Toban's relic piece", "Give Toban dragon bones");
			case CheckpointId.WT_GATE:
				return questItem(packing, ItemID.OGRERELIC, "ogre relic", "Ask the Watchtower Wizard to combine the three relic pieces");
			case CheckpointId.WT_BRIDGE:
				return coinBudget(packing, 20, "broken bridge toll", "Bring coins for the guards at the broken bridge")
					+ (progress.pastCake ? 0 : questItem(packing, ItemID.ROCKCAKE, "ogre rock cake", "Steal from the Gu'Tanoth market stall"));
			case CheckpointId.WT_CAVES:
				return watchtowerCaveKit(packing);
			case CheckpointId.WT_MAD: case CheckpointId.WT_MAGENTA:
				return 1 + watchtowerCaveKit(packing)
					+ remainingSupply(packing, ItemID.GOLD_BAR, 1, "gold bar for the east gate", supply, "");
			case CheckpointId.WT_NIGHTSHADE:
				int required = progress.sawScene ? 1 : 2;
				instructions.add("Use the Skavid cave south of Yanille or the spawn in the Mad Skavid's cave. Pick up "
					+ Math.max(1, required - progress.nightshade) + " more cave nightshade before leaving.");
				return watchtowerCaveKit(packing) + Math.max(0, required - progress.nightshade);
			case CheckpointId.WT_SCOUT: case CheckpointId.WT_REENTER:
				instructions.add("Equip dragonfire protection. Bring food and an emergency teleport for the ogres and blue dragons.");
				return dragonTwoShield(packing) + questItem(packing, ItemID.NIGHTSHADE, "cave nightshade",
					"Pick from the Skavid cave south of Yanille or the Mad Skavid's cave")
					+ takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.SWORDFISH,
						"combat food", "", false);
			case CheckpointId.WT_MIX:
				int slots = progress.hasPartialMix
					? questItem(packing, ItemID.GUAMJANGERVIAL, "partially mixed ogre potion", "Add jangerberries to an unfinished guam potion")
					: remainingSupply(packing, ItemID.GUAMVIAL, 1, "unfinished guam potion", supply, "")
						+ remainingSupply(packing, ItemID.JANGERBERRIES, 1, "jangerberries", supply, "");
				if (progress.hasGroundBones)
					return slots + remainingSupply(packing, ItemID.GROUND_BAT_BONES, 1, "ground bat bones", supply, "");
				return slots + remainingSupply(packing, ItemID.PESTLE_AND_MORTAR, 1, "pestle and mortar", supply, "")
					+ remainingSupply(packing, ItemID.BAT_BONES, 1, "bat bones", supply, "");
			case CheckpointId.WT_ENCHANT:
				return questItem(packing, ItemID.OGRE_POTION, "ogre potion", "Add jangerberries and ground bat bones to unfinished guam potion");
			case CheckpointId.WT_SHAMANS:
				instructions.add("Keep dragonfire protection equipped. Use the potion on the remaining shamans and take the cyan crystal.");
				return 1 + dragonTwoShield(packing) + questItem(packing, ItemID.MAGIC_OGRE_POTION,
					"magic ogre potion", "Bring the mixed potion to the Watchtower Wizard");
			case CheckpointId.WT_MINE:
				return 1 + dragonTwoShield(packing) + takePickaxe(packing, route.currentMining());
			case CheckpointId.WT_CYAN: return 1 + dragonTwoShield(packing);
			case CheckpointId.WT_CRYSTALS: case CheckpointId.WT_PILLARS:
				int held = 0;
				var colours = List.of("yellow", "magenta", "cyan", "grey");
				for (int i = 0; i < WatchtowerProgress.CRYSTALS.size(); i++)
					if (!progress.placed(i))
						held += questItem(packing, WatchtowerProgress.CRYSTALS.get(i), colours.get(i) + " crystal",
							"Follow the recovery checkpoint for this crystal");
				return held;
			case CheckpointId.WT_FINISH: return 2;
			case CheckpointId.WT_SCROLL:
				return questItem(packing, ItemID.WATCHTOWERSPELL, "Watchtower spell scroll",
					"Ask the Watchtower Wizard for another copy if you lost the scroll");
			default: return 0;
		}
	}

	private static int watchtowerCaveKit(TripPacking packing)
	{
		return questItem(packing, ItemID.SKAVIDMAP, "Skavid map", "Ask a Gu'Tanoth city guard to replace your map")
			+ takeOneOf(packing, ItemCollections.LIGHT_SOURCES.getItems(), ItemID.LIT_CANDLE, "lit light source",
				"", true);
	}

	private static int journeyPack(TripPacking packing, JourneyProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		if (JourneyProgress.atTree(stop))
			instructions.add("Use the tree patch at " + progress.patch.name + ".");
		switch (stop.ordinal())
		{
			case CheckpointId.EJ_START:
				return questItemQuantity(packing, ItemID.PAPYRUS, 3, "papyrus", "Buy unnoted papyrus from a stocked general store")
					+ questItem(packing, ItemID.BALL_OF_WOOL, "ball of wool", "Shear a sheep and spin the wool")
					+ takeOneOf(packing, JourneyProgress.CANDLES, ItemID.UNLIT_CANDLE, "unlit candle",
						"Buy a candle or take one from the church on Entrana", false);
			case CheckpointId.EJ_STRUCTURE:
				return questItem(packing, ItemID.PAPYRUS, "papyrus", "Buy papyrus from a stocked general store")
					+ questItem(packing, ItemID.BALL_OF_WOOL, "ball of wool", "Spin wool at a spinning wheel");
			case CheckpointId.EJ_CANDLE:
				return takeOneOf(packing, JourneyProgress.CANDLES, ItemID.UNLIT_CANDLE, "unlit candle",
					"Buy a candle or take one from the church on Entrana", false)
					+ takeOneOf(packing, List.of(ItemID.ZEP_TEST_BALLOON_STRUC), ItemID.ZEP_TEST_BALLOON_STRUC, "balloon structure",
						"Use papyrus and a ball of wool", false);
			case CheckpointId.EJ_PROTOTYPE:
				return takeOneOf(packing, List.of(ItemID.ZEP_TEST_BALLOON), ItemID.ZEP_TEST_BALLOON, "origami balloon",
					"Add an unlit candle to the balloon frame", false);
			case CheckpointId.EJ_POTATO:
				return questItemQuantity(packing, ItemID.PAPYRUS, 2, "papyrus", "Buy two unnoted sheets of papyrus")
					+ journeyPotatoes(packing, instructions);
			case CheckpointId.EJ_AFTER: return progress.ironman && progress.branches > 0 ? 2 : 0;
			case CheckpointId.EJ_SAND:
				return questItemQuantity(packing, ItemID.SACK_EMPTY, 8 - progress.sandbags, "empty sacks",
					"Buy sacks from a farming shop and fill them at the Entrana sandpit");
			case CheckpointId.EJ_MATERIALS:
				int reserve = progress.wantsSand ? questItemQuantity(packing, ItemID.ZEP_SANDBAG, 8, "sandbags",
					"Fill empty sacks at the Entrana sandpit") : 0;
				if (progress.wantsSilk) reserve += questItemQuantity(packing, ItemID.SILK, 10, "unnoted silk", "Buy unnoted silk from a silk trader");
				if (progress.wantsRed) reserve += questItem(packing, ItemID.REDDYE, "red dye", "Ask Aggie to make dye from three redberries and five coins");
				if (progress.wantsYellow) reserve += questItem(packing, ItemID.YELLOWDYE, "yellow dye", "Ask Aggie to make dye from two onions and five coins");
				if (progress.wantsBowl) reserve += questItem(packing, ItemID.BOWL_EMPTY, "empty bowl", "Buy an empty bowl or collect one on Entrana");
				return reserve;
			case CheckpointId.EJ_BUY_BRANCHES: case CheckpointId.EJ_BASKET:
				int branchSlots = remainingSupply(packing, ItemID.WILLOW_BRANCH, 12, "unnoted willow branches",
					packing.items.ironman ? Action.OBTAIN : Action.BUY, packing.items.ironman
						? "Prune a player-grown willow with secateurs"
						: "Buy at the Grand Exchange, or prune a player-grown willow");
				return stop == LumbridgeTrip.Stop.EJ_BASKET ? branchSlots + journeyFuel(packing, instructions) : branchSlots;
			case CheckpointId.EJ_SAPLING:
				instructions.add("If Auguste has already supplied the quest sapling, bring an ordinary willow sapling or use a willow you already planted.");
				return 1;
			case CheckpointId.EJ_CLEAR_TREE:
				return questItem(packing, ItemID.SPADE, "spade", "Withdraw one from a leprechaun or buy from a farming shop");
			case CheckpointId.EJ_PLANT:
				int slots = takeOneOf(packing, JourneyProgress.SAPLINGS, ItemID.PLANTPOT_WILLOW_SAPLING, "willow sapling",
					"Use Auguste's sapling or plant and water a willow seed in a filled plant pot", false)
					+ questItem(packing, ItemID.RAKE, "rake", "Take a rake from a leprechaun or buy one from a farming shop");
				takeAvailableOne(packing, List.of(ItemID.BASKET_APPLE_5), "basket of apples for the gardener");
				return slots;
			case CheckpointId.EJ_CURE_TREE: case CheckpointId.EJ_PRUNE:
				return takeOneOf(packing, JourneyProgress.SECATEURS, ItemID.SECATEURS, "secateurs",
					"Use your leprechaun's stored secateurs or buy some from a farming shop", true)
					+ (stop == LumbridgeTrip.Stop.EJ_PRUNE ? Math.min(6, progress.branches) : 0);
			case CheckpointId.EJ_WAIT_TREE: case CheckpointId.EJ_WAIT_BRANCHES:
				instructions.add("Recheck " + progress.patch.name + " in about " + progress.waitMinutes
					+ " minutes. You can make progress on other quests while the tree grows.");
				return 0;
			case CheckpointId.EJ_LAUNCH: return journeyFuel(packing, instructions);
			case CheckpointId.EJ_FINISH: return 2;
			case CheckpointId.EJ_GRAND_TREE:
				instructions.add("Complete the first flight from Entrana. Keep your load at or below 40 kg and bank prohibited gear before travelling to Entrana.");
				return remainingSupply(packing, ItemID.MAGIC_LOGS, 3, "unnoted magic logs",
					packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
			default: return 0;
		}
	}

	private static int journeyPotatoes(TripPacking packing, List<String> instructions)
	{
		for (int count = 10; count >= 1; count--)
		{
			int item = ItemID.SACK_POTATO_1 + (count - 1) * 2;
			if (packing.take(item, 1, "sack of potatoes") == 0) continue;
			if (count < 10) instructions.add("Add " + (10 - count) + " potatoes from the Entrana patch to finish your sack.");
			return 0;
		}
		instructions.add("Fill an empty sack with ten potatoes from the Entrana patch east of Auguste.");
		return questItem(packing, ItemID.SACK_EMPTY, "potato sack", "Buy an empty sack from a farming shop") + 1;
	}

	private static int journeyFuel(TripPacking packing, List<String> instructions)
	{
		instructions.add("Bring ten unnoted regular logs for the first flight. Bank prohibited weapons and armour before entering Entrana.");
		return questItemQuantity(packing, ItemID.LOGS, 10, "regular logs", "Chop ordinary trees before taking the ferry")
			+ questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store");
	}

	private static int elidPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		var progress = route.elid;
		Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		int reserve = ancientDesertApproach(packing, route, stop);
		if (stop != LumbridgeTrip.Stop.ELID_ENTER) reserve += elidBoost(packing, progress, stop, instructions);
		switch (stop.ordinal())
		{
			case CheckpointId.ELID_BALLAD: case CheckpointId.ELID_SHOES:
				return reserve + 1;
			case CheckpointId.ELID_CUPBOARD:
				int pieces = (progress.topMissing && packing.items.carried(ItemID.ELID_ROBETOP_TORN)
					+ packing.items.banked(ItemID.ELID_ROBETOP_TORN) == 0 ? 1 : 0)
					+ (progress.bottomMissing && packing.items.carried(ItemID.ELID_ROBEBOTTOMS_TORN)
					+ packing.items.banked(ItemID.ELID_ROBEBOTTOMS_TORN) == 0 ? 1 : 0);
				return reserve + pieces;
			case CheckpointId.ELID_SEW_TOP: case CheckpointId.ELID_SEW_BOTTOM:
				int torn = stop == LumbridgeTrip.Stop.ELID_SEW_TOP ? ItemID.ELID_ROBETOP_TORN : ItemID.ELID_ROBEBOTTOMS_TORN;
				return reserve + takeOneOf(packing, List.of(torn), torn, "torn robe piece", "Search the Nardah shrine cupboard", false)
					+ remainingSupply(packing, ItemID.NEEDLE, 1, "sewing needle", supply, "")
					+ remainingStackSupply(packing, ItemID.THREAD, 1, "thread", supply, "");
			case CheckpointId.ELID_KEY:
				return reserve + 1 + elidAirRunes(packing, 1)
					+ remainingStackSupply(packing, ItemID.LAWRUNE, 1, "law rune", supply, "");
			case CheckpointId.ELID_ENTER: case CheckpointId.ELID_ROBE_DOOR:
				reserve += takeOneOf(packing, List.of(ItemID.ELID_ROBETOP), ItemID.ELID_ROBETOP, "repaired robe top",
					"Sew the torn top from the shrine cupboard", true)
					+ takeOneOf(packing, List.of(ItemID.ELID_ROBEBOTTOMS), ItemID.ELID_ROBEBOTTOMS, "repaired robe bottom",
						"Sew the torn bottom from the shrine cupboard", true)
					+ takeOneOf(packing, List.of(ItemID.ELID_KEY), ItemID.ELID_KEY, "ancestral key", "Telegrab the shrine key", false)
					+ takeOneOf(packing, List.of(ItemID.ELID_BALLAD), ItemID.ELID_BALLAD, "ballad", "Speak to Ghaslor in Nardah", false);
				instructions.add("Wear both robe pieces at the cave door.");
				if (stop == LumbridgeTrip.Stop.ELID_ROBE_DOOR) return reserve;
				if (!progress.ropeObservedAtSource)
					reserve += remainingSupply(packing, ItemID.ROPE, 1, "waterfall rope", supply, "");
				reserve += elidWeapons(packing, progress, null, instructions);
				for (var channel : ElidProgress.Channel.values())
					if (progress.pending(channel)) reserve += elidBoost(packing, progress, channel.clear, instructions);
				if (progress.pending(ElidProgress.Channel.SLASH)) reserve += takePickaxe(packing, route.currentMining(), "");
				if (progress.pending(ElidProgress.Channel.CRUSH)) reserve += elidTarget(packing, route, instructions);
				return reserve;
			case CheckpointId.ELID_WHITE: return reserve + elidWeapons(packing, progress, ElidProgress.Channel.STAB, instructions);
			case CheckpointId.ELID_GREY: return reserve + elidWeapons(packing, progress, ElidProgress.Channel.SLASH, instructions);
			case CheckpointId.ELID_BLACK: return reserve + elidWeapons(packing, progress, ElidProgress.Channel.CRUSH, instructions);
			case CheckpointId.ELID_MINE: return reserve + takePickaxe(packing, route.currentMining(), "");
			case CheckpointId.ELID_SHOOT: return reserve + elidTarget(packing, route, instructions);
			case CheckpointId.ELID_SOLE:
				return reserve + takeOneOf(packing, ElidProgress.KNIVES, ItemID.KNIFE, "knife or fletching knife",
					"", false)
					+ takeOneOf(packing, List.of(ItemID.ELID_SHOES), ItemID.ELID_SHOES, "mayor's shoes", "Take the shoes from the mayor's house", false);
			case CheckpointId.ELID_CREVICE:
				if (!progress.ropeObservedAtCrevice)
					reserve += remainingSupply(packing, ItemID.ROPE, 1, "crevice rope", supply, "");
				reserve += takeOneOf(packing, ContactProgress.LIT, ItemID.TORCH_LIT, "lit light source", "", true);
				// Keep the sole ready for the genie after entering.
			case CheckpointId.ELID_TRADE:
				if (progress.stage >= 55) return reserve;
				return reserve + takeOneOf(packing, List.of(ItemID.ELID_SOLE), ItemID.ELID_SOLE, "shoe sole",
					"Cut the sole from the mayor's shoes", false);
			case CheckpointId.ELID_FINISH:
				return reserve + takeOneOf(packing, List.of(ItemID.ELID_STATUETTE), ItemID.ELID_STATUETTE, "Elidinis statuette",
					"Speak to the genie in the crevice to recover the statuette", false);
			default: return reserve;
		}
	}

	private static int elidBoost(TripPacking packing, ElidProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		int item = progress.boost(stop);
		if (item == 0) return 0;
		Skill skill = ElidProgress.skills(stop).keySet().iterator().next();
		instructions.add("Save your " + skill.getName() + " boost until you reach this skill check.");
		packing.take(item, 1, skill.getName() + " boost");
		return 0;
	}

	private static int elidAirRunes(TripPacking packing, int quantity)
	{
		return equipped(packing.items, ItemCollections.AIR_STAFF.getItems()) ? 0
			: remainingStackSupply(packing, ItemID.AIRRUNE, quantity, "air runes",
				packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int elidTarget(TripPacking packing, RegionalRoute route, List<String> instructions)
	{
		Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		if (route.standardSpellbook && (packing.items.carried(ItemID.MINDRUNE) + packing.items.banked(ItemID.MINDRUNE) > 0))
		{
			instructions.add("Cast Wind Strike at the target while your Ranged is at least 37. Bring spare casts for misses.");
			return elidAirRunes(packing, 5)
				+ remainingStackSupply(packing, ItemID.MINDRUNE, 5, "mind runes", supply, "");
		}
		return takeOneOf(packing, List.of(ItemID.SHORTBOW, ItemID.LONGBOW), ItemID.SHORTBOW, "bow for the channel target", "", true)
			+ (equipped(packing.items, List.of(ItemID.BRONZE_ARROW, ItemID.IRON_ARROW)) ? 0
				: remainingStackSupply(packing, ItemID.BRONZE_ARROW, 5, "arrows for the channel target", supply, ""));
	}

	private static int elidWeapons(TripPacking packing, ElidProgress progress, ElidProgress.Channel only, List<String> instructions)
	{
		var needed = only == null ? java.util.Arrays.stream(ElidProgress.Channel.values()).filter(progress::needsCombat)
			.collect(Collectors.toList()) : List.of(only);
		if (needed.isEmpty()) return 0;
		var spears = new ArrayList<>(List.of(ItemID.BRONZE_SPEAR, ItemID.TBWT_BRONZE_SPEAR_KP,
			ItemID.IRON_SPEAR, ItemID.TBWT_IRON_SPEAR_KP));
		if (progress.attack >= 5) spears.addAll(List.of(ItemID.STEEL_SPEAR, ItemID.TBWT_STEEL_SPEAR_KP));
		if (progress.attack >= 20) spears.addAll(List.of(ItemID.MITHRIL_SPEAR, ItemID.TBWT_MITHRIL_SPEAR_KP));
		if (progress.attack >= 30) spears.addAll(List.of(ItemID.ADAMANT_SPEAR, ItemID.TBWT_ADAMANT_SPEAR_KP));
		if (progress.attack >= 40) spears.addAll(List.of(ItemID.RUNE_SPEAR, ItemID.TBWT_RUNE_SPEAR_KP));
		if (progress.attack >= 60) spears.addAll(List.of(ItemID.DRAGON_SPEAR, ItemID.TBWT_DRAGON_SPEAR_KP));
		instructions.add("Use each golem's required attack style. Bring food for the fights.");
		if (equipped(packing.items, spears) || takeAvailableOne(packing, spears, "spear with all three melee styles") > 0)
			return 0;
		int slots = 0;
		for (var channel : needed)
		{
			switch (channel)
			{
				case STAB:
					slots += takeOneOf(packing, List.of(ItemID.BRONZE_SWORD, ItemID.IRON_SWORD), ItemID.BRONZE_SWORD,
						"stab weapon", "", true);
					break;
				case SLASH:
					slots += takeOneOf(packing, List.of(ItemID.BRONZE_SCIMITAR, ItemID.IRON_SCIMITAR), ItemID.BRONZE_SCIMITAR,
						"slash weapon", "", true);
					break;
				case CRUSH:
					slots += takeOneOf(packing, List.of(ItemID.BRONZE_MACE, ItemID.IRON_MACE), ItemID.BRONZE_MACE,
						"crush weapon", "", true);
					break;
			}
		}
		return slots;
	}

	private static int cursedSandsPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		var items = packing.items;
		var progress = route.cursedSands;
		boolean shantay = route.needsDesertPass(stop);
		boolean buyPass = shantay && desertPassMissing(packing);
		boolean exposed = shantay || CursedSandsProgress.necropolis(stop.destination) || CursedSandsProgress.ullek(stop.destination)
			|| stop == LumbridgeTrip.Stop.BCS_MAISA || stop == LumbridgeTrip.Stop.BCS_CLIFFS
			|| stop == LumbridgeTrip.Stop.BCS_RUINS_IN || stop == LumbridgeTrip.Stop.BCS_RUINS_BACK;
		int reserve = exposed ? cursedSandsWater(packing, progress, route.nardahFountain, instructions) : 0;
		int cash = buyPass ? 5 : 0;
		if (buyPass) reserve++;
		switch (stop.ordinal())
		{
			case CheckpointId.BCS_START: case CheckpointId.BCS_MESSAGE: case CheckpointId.BCS_TINDERBOX: case CheckpointId.BCS_SPADE: case CheckpointId.BCS_WELL: case CheckpointId.BCS_KEY:
			case CheckpointId.BCS_LILY: case CheckpointId.BCS_GET_CURE: case CheckpointId.BCS_PARTISAN: case CheckpointId.BCS_CIRCLET:
				reserve++;
				break;
			case CheckpointId.BCS_READ_MESSAGE:
				reserve += takeOneOf(packing, List.of(ItemID.BCS_MAISA_MESSAGE), ItemID.BCS_MAISA_MESSAGE, "Maisa's message",
					"Ask Jamila for the message again", false);
				break;
			case CheckpointId.BCS_COMMUNE:
				reserve += takeOneOf(packing, CursedSandsProgress.SCEPTRES, ItemID.PHARAOHS_SCEPTRE, "Pharaoh's sceptre",
					"Bring a sceptre in your inventory and commune with the obelisk", true);
				instructions.add("Unequip the sceptre for the commune action if you are wielding it.");
				break;
			case CheckpointId.BCS_CLIFFS: case CheckpointId.BCS_RUINS_IN: case CheckpointId.BCS_FURNACE:
				if (progress.stage < 30) reserve += remainingSupply(packing, ItemID.COAL, 1, "coal", items.ironman ? Action.OBTAIN : Action.BUY, "");
				if (progress.stage < 36) reserve += remainingSupply(packing, ItemID.IRON_BAR, 1, "iron bar", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.BCS_COAL:
				reserve += remainingSupply(packing, ItemID.COAL, 1, "coal", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.BCS_FIRE:
				reserve += takeOneOf(packing, List.of(ItemID.TINDERBOX), ItemID.TINDERBOX, "tinderbox",
					"Search the camping equipment at Maisa's campsite", false);
				break;
			case CheckpointId.BCS_READ_TABLET:
				reserve += takeOneOf(packing, List.of(ItemID.BCS_TABLET), ItemID.BCS_TABLET, "stone tablet",
					"Search the well in the Ruins of Ullek", false);
				break;
			case CheckpointId.BCS_DIG:
				reserve += 1 + takeOneOf(packing, List.of(ItemID.SPADE), ItemID.SPADE, "spade",
					"Pick up the spade south of the campsite", false);
				break;
			case CheckpointId.BCS_OPEN_CHEST:
				reserve += takeOneOf(packing, List.of(ItemID.BCS_CHEST), ItemID.BCS_CHEST, "buried chest",
					"Dig by the southernmost ritual pillar again", false);
				break;
			case CheckpointId.BCS_CAST:
				reserve += takeOneOf(packing, List.of(ItemID.BCS_EMBLEM_MOULD), ItemID.BCS_EMBLEM_MOULD, "scarab mould",
					"Open the chest from the ritual pillars", false);
				reserve += remainingSupply(packing, ItemID.IRON_BAR, 1, "iron bar", items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.BCS_PILLAR:
				if (progress.stage < 36)
					reserve += takeOneOf(packing, List.of(ItemID.BCS_EMBLEM), ItemID.BCS_EMBLEM, "scarab emblem",
						"Craft it at the furnace from the mould and an iron bar", false);
				break;
			case CheckpointId.BCS_GUARD_START: case CheckpointId.BCS_GUARD:
				reserve += cursedSandsCombat(packing, instructions, "Use melee gear. Keep protection prayers off for the Head Menaphite Guard.");
				break;
			case CheckpointId.BCS_ENTER: case CheckpointId.BCS_MAGES:
				reserve += cursedSandsCombat(packing, instructions, "Prepare for two Scarab Mages and bring antipoison if available.");
				break;
			case CheckpointId.BCS_LEVER_S: case CheckpointId.BCS_LEVER_N:
				takeAvailableOne(packing, ItemCollections.STAMINA_POTIONS.getItems(), "stamina potion");
				instructions.add("Have enough run energy to reach the second lever before the first resets.");
				break;
			case CheckpointId.BCS_UNLOCK_BOSS:
				reserve += takeOneOf(packing, List.of(ItemID.BCS_TOMB_KEY), ItemID.BCS_TOMB_KEY, "rusty key",
					"Search the urn at the back of the inner tomb", false);
				// The same ranged preparation applies after the outer door is unlocked.
			case CheckpointId.BCS_BOSS_DOOR: case CheckpointId.BCS_CHAMPION:
				reserve += cursedSandsCombat(packing, instructions,
					"Use ranged gear for the Champion. Bring antipoison and enough food to handle the swarms and rifts.");
				break;
			case CheckpointId.BCS_BEEF:
				cash += 5;
				reserve++;
				break;
			case CheckpointId.BCS_STONES:
				reserve += takeOneOf(packing, CursedSandsProgress.MEAT, ItemID.COOKED_MEAT, "meat for the crocodile",
					"Buy cooked meat at the Nardah General Store", false);
				break;
			case CheckpointId.BCS_ZAHUR_LILY:
				reserve += takeOneOf(packing, List.of(ItemID.BCS_LILY), ItemID.BCS_LILY, "Lily of the Elid",
					"Return to the River Elid stepping stones for the lily", false);
				break;
			case CheckpointId.BCS_DELIVER_CURE:
				reserve += takeOneOf(packing, List.of(ItemID.BCS_CURE_CRATE), ItemID.BCS_CURE_CRATE, "cure crate",
					"Collect the cure from Zahur in Nardah", false);
				break;
			case CheckpointId.BCS_AKH_START: case CheckpointId.BCS_AKH:
				if (route.nardahRestoration)
					instructions.add("Pray at the restored Elidinis statuette before leaving Nardah to recover Hitpoints and Prayer.");
				reserve += cursedSandsCombat(packing, instructions,
					"Use accurate melee gear and bring food and spare prayer doses for the Menaphite Akh.");
				break;
			case CheckpointId.BCS_FINISH:
				reserve += 2;
				break;
			default:
				break;
		}
		return reserve + coinBudget(packing, cash, "Beneath Cursed Sands supplies and fees",
			"Bring five coins for a Shantay pass or for cooked meat where needed");
	}

	private static int cursedSandsWater(TripPacking packing, CursedSandsProgress progress, boolean nardahFountain,
		List<String> instructions)
	{
		if (progress.circletCharges >= 4
			&& (equipped(packing.items, List.of(ItemID.WATER_CIRCLET_CHARGED))
				|| takeAvailableOne(packing, List.of(ItemID.WATER_CIRCLET_CHARGED), "charged circlet of water") > 0))
		{
			instructions.add("Wear your charged circlet of water outside the settlements.");
			return 0;
		}
		return desertWater(packing, 4, nardahFountain);
	}

	private static int cursedSandsCombat(TripPacking packing, List<String> instructions, String advice)
	{
		instructions.add(advice);
		instructions.add("Bring an emergency teleport and enough food to finish the fight safely.");
		takeAvailableOne(packing, ItemCollections.PRAYER_POTIONS.getItems(), "prayer potion");
		takeAvailableOne(packing, ItemCollections.ANTIPOISONS.getItems(), "antipoison");
		return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.SWORDFISH,
			"combat food", "Bring suitable healing food", false);
	}

	private static int contactPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		var progress = route.contact;
		boolean desertApproach = route.needsDesertPass(stop);
		boolean buyPass = desertApproach && desertPassMissing(packing);
		int reserve = desertApproach ? desertWater(packing, 4) : 0;
		int cash = buyPass ? 5 : 0;
		if (buyPass) reserve++;
		switch (stop.ordinal())
		{
			case CheckpointId.CT_ENTER: case CheckpointId.CT_LIGHT: case CheckpointId.CT_RETURN:
				cash += (progress.torchNeeded ? 200 : 0) + (progress.tinderboxNeeded ? 50 : 0);
				if (progress.torchNeeded) reserve += remainingSupply(packing, ItemID.TORCH_UNLIT, 1, "unlit torch", Action.BUY, "");
				if (progress.tinderboxNeeded) reserve += remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", Action.BUY, "");
				reserve += contactLight(packing, progress, false);
				if (stop == LumbridgeTrip.Stop.CT_RETURN) reserve += contactCombat(packing, instructions);
				break;
			case CheckpointId.CT_IGNITE:
				reserve += takeOneOf(packing, ContactProgress.UNLIT, ItemID.TORCH_UNLIT, "unlit light source",
					"Use a torch or a fuelled unlit lantern", true);
				reserve += remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox",
					packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
				break;
			case CheckpointId.CT_BOSS_MAZE: case CheckpointId.CT_BOSS_LADDER:
				reserve += contactCombat(packing, instructions);
				reserve += contactLight(packing, progress, true);
				break;
			case CheckpointId.CT_MAZE: case CheckpointId.CT_LADDER:
				reserve += contactLight(packing, progress, true);
				break;
			case CheckpointId.CT_PIT:
				instructions.add("Prioritise getting out of the lower cavern. Use an emergency teleport if you cannot safely reach a ladder.");
				break;
			case CheckpointId.CT_NOTES: case CheckpointId.CT_KERIS: case CheckpointId.CT_FINISH: case CheckpointId.CT_REPLACE_LAMP:
				reserve++;
				break;
			case CheckpointId.CT_READ:
				reserve += takeOneOf(packing, List.of(ItemID.CONTACT_KALEEF_SCROLL), ItemID.CONTACT_KALEEF_SCROLL,
					"Kaleef's parchment", "Search Kaleef's body again", false);
				break;
			case CheckpointId.CT_SCARAB:
				reserve += contactCombat(packing, instructions);
				break;
			case CheckpointId.CT_LAMP:
				reserve += takeOneOf(packing, List.of(ItemID.CONTACT_LANTERN), ItemID.CONTACT_LANTERN, "combat lamp",
					"Check the bank or reclaim the lamp from the High Priest in Sophanem", false);
				instructions.add("Remaining wishes: " + progress.wishes + ". The planner projects 7,000 XP per wish in "
					+ progress.lampSkill.getName() + ".");
				break;
			default:
				break;
		}
		return reserve + coinBudget(packing, cash, "Contact! supplies and fees",
			"Bring enough coins for the listed guard purchases and the Shantay pass");
	}

	private static int contactLight(TripPacking packing, ContactProgress progress, boolean requireLit)
	{
		var safeLights = ContactProgress.LIT.stream().filter(ContactProgress::inextinguishable).collect(Collectors.toUnmodifiableList());
		if (equipped(packing.items, safeLights)
			|| safeLights.stream().anyMatch(item -> packing.items.carried(item) > 0 || packing.items.banked(item) > 0))
			return takeOneOf(packing, safeLights, ItemID.WINT_TORCH, "inextinguishable light source", "", true);
		int slots = requireLit || !progress.torchNeeded
			? takeOneOf(packing, requireLit ? ContactProgress.LIT
				: java.util.stream.Stream.concat(ContactProgress.LIT.stream(), ContactProgress.UNLIT.stream()).collect(Collectors.toUnmodifiableList()),
				ItemID.TORCH_LIT, "light source", "Light a torch or lantern before entering the maze", true)
			: 0;
		if (requireLit || !progress.tinderboxNeeded)
			slots += remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox",
				packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
		return slots;
	}

	private static int contactCombat(TripPacking packing, List<String> instructions)
	{
		instructions.add("Bring a full load of suitable food, combat gear and an emergency teleport. "
			+ "For the Giant Scarab, use a ranged or magic setup with Protect from Missiles if available.");
		takeAvailableOne(packing, ItemCollections.PRAYER_POTIONS.getItems(), "prayer potion");
		takeAvailableOne(packing, ItemCollections.ANTIPOISONS.getItems(), "antipoison");
		return takeOneOf(packing, ItemCollections.GOOD_EATING_FOOD.getItems(), ItemID.SWORDFISH,
			"combat food", "Bring enough food for the maze and the Scarab", false);
	}

	private static int princeAliPack(TripPacking packing, PrinceAliProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.ALI_WIG:
				return questItemQuantity(packing, ItemID.BALL_OF_WOOL, 3, "balls of wool", "Shear sheep and spin the wool on a spinning wheel");
			case CheckpointId.ALI_YELLOW:
				return Math.max(1, questItemQuantity(packing, ItemID.ONION, 2, "onions", "Pick onions west of the Draynor jail"))
					+ coinBudget(packing, 5, "yellow dye fee", "Pay Aggie in Draynor Village");
			case CheckpointId.ALI_DYE:
				return aliDisguiseItem(packing, ItemID.PLAINWIG, "plain wig", Action.OBTAIN, instructions)
					+ questItem(packing, ItemID.YELLOWDYE, "yellow dye", "Give Aggie two onions and five coins");
			case CheckpointId.ALI_PASTE:
				return questItem(packing, ItemID.REDBERRIES, "redberries", "Pick redberries south of Varrock")
					+ questItem(packing, ItemID.ASHES, "ashes", "Wait for a fire to burn out")
					+ questItem(packing, ItemID.POT_FLOUR, "pot of flour", "Mill grain or buy flour from a food shop")
					+ takeOneOf(packing, PrinceAliProgress.WATER, ItemID.BUCKET_WATER, "bucket or jug of water",
						"Fill a bucket or jug at a water source", false);
			case CheckpointId.ALI_PRINT:
				return questItem(packing, ItemID.SOFTCLAY, "soft clay", "Use clay on a water source");
			case CheckpointId.ALI_KEY_LUM: case CheckpointId.ALI_KEY_EDGE:
				return takeOneOf(packing, List.of(ItemID.KEYPRINT), ItemID.KEYPRINT, "key print",
					"Take another impression of Lady Keli's key using soft clay", false)
					+ questItem(packing, ItemID.BRONZE_BAR, "bronze bar", "Smelt copper and tin together at a furnace");
			case CheckpointId.ALI_REPLACE:
				return 1 + coinBudget(packing, 15, "replacement key", "Pay Leela east of Draynor");
			case CheckpointId.ALI_LEELA: case CheckpointId.ALI_JOE: case CheckpointId.ALI_TIE: case CheckpointId.ALI_DOOR: case CheckpointId.ALI_FREE:
				var action = packing.items.ironman ? Action.OBTAIN : Action.BUY;
				int slots = aliDisguiseItem(packing, ItemID.BLONDWIG, "dyed wig", Action.OBTAIN, instructions)
					+ takeOneOf(packing, List.of(ItemID.SKINPASTE), ItemID.SKINPASTE, "skin paste", "Have Aggie make the paste", false)
					+ aliDisguiseItem(packing, ItemID.PINK_SKIRT, "pink skirt", action, instructions);
				if (stop != LumbridgeTrip.Stop.ALI_FREE)
					slots += takeOneOf(packing, List.of(ItemID.PRINCESKEY), ItemID.PRINCESKEY, "bronze jail key",
						"Cast the key from the print or recover a forged key from Leela", false);
				if (stop == LumbridgeTrip.Stop.ALI_LEELA || stop == LumbridgeTrip.Stop.ALI_JOE || stop == LumbridgeTrip.Stop.ALI_TIE)
					slots += remainingSupply(packing, ItemID.ROPE, 1, "rope", action, "");
				if (progress.beersNeeded > 0)
					slots += remainingSupply(packing, ItemID.BEER, progress.beersNeeded, "beer for Joe", action, "");
				return slots;
			default: return 0;
		}
	}

	private static int aliDisguiseItem(TripPacking packing, int id, String label, Action action, List<String> instructions)
	{
		if (equipped(packing.items, List.of(id)))
		{
			instructions.add("Unequip the " + label + " so it is in your inventory.");
			return 1;
		}
		return remainingSupply(packing, id, 1, label, action, "");
	}

	private static int graveyardPack(TripPacking packing, GraveyardProgress progress, LumbridgeTrip.Stop stop, int stage,
		List<String> instructions)
	{
		if (progress == null) return 0;
		switch (stop.ordinal())
		{
			case CheckpointId.GY_START:
				if (!progress.parchment)
				{
					instructions.add("Ask Olaf where to recover the parchment if you no longer have it.");
					return 0;
				}
				return graveyardParchment(packing);
			case CheckpointId.GY_DIG:
				takeAvailableOne(packing, OlafsQuestProgress.KEYS, "shaped gate key");
				return 2 + questItem(packing, ItemID.SPADE, "spade", "Bring a spade to the windswept tree");
			case CheckpointId.GY_KEY: case CheckpointId.GY_COAST_KEY: case CheckpointId.GY_PARCHMENT: case CheckpointId.GY_CHEST: case CheckpointId.GY_AXE: case CheckpointId.GY_LOG_REPLACE: return 1;
			case CheckpointId.GY_GATE:
				if (olafMaterial(packing, OlafsQuestProgress.KEYS, 1, "shaped gate key", false) > 0) return 0;
				packing.entries.add(new Entry(Action.OBTAIN, ItemID.OLAF2_GATE_KEY_1, 1, "shaped gate key",
					"Defeat a skeleton Fremennik in this cavern"));
				return 1;
			case CheckpointId.GY_OLAF: return graveyardParchment(packing);
			case CheckpointId.GY_VOLF:
				instructions.add("Bring 5,000 coins if you plan to use Volf’s boat.");
				return (stage < 8 ? graveyardParchment(packing) : 0)
					+ coinBudget(packing, 5000, "Volf’s boat hire", "Bring coins if hiring Volf’s boat");
			case CheckpointId.GY_BOARD:
				instructions.add(progress.ownBoat ? "Board your own suitable boat and take a spyglass from its cargo hold."
					: "Ask Volf to take you to Weissmere. He can provide a spyglass after landing.");
				return 0;
			case CheckpointId.GY_PROW: case CheckpointId.GY_SHORTCUT:
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "axe",
					"Collect a bronze axe from the Weissmere supply crate", true);
			case CheckpointId.GY_SHOW:
				return questItem(packing, ItemID.GRAVEYARD_LOGBOOK_STORMBROW_SHUT, "sealed captain’s log",
					"Search the chest beyond the damaged prow");
			case CheckpointId.GY_SPY: return 1;
			case CheckpointId.GY_MAST:
				return questItem(packing, ItemID.SAILING_CHARTING_SPYGLASS, "spyglass",
					"Take it from your boat’s hold or ask Volf if you hired his boat");
			case CheckpointId.GY_MINIONS:
				instructions.add("Bring food and a suitable weapon for the skeleton minions.");
				return 0;
			case CheckpointId.GY_READ: case CheckpointId.GY_REPORT_LOG: case CheckpointId.GY_FOSS: case CheckpointId.GY_ENCHANT_LOG:
				return questItem(packing, ItemID.GRAVEYARD_LOGBOOK_STORMBROW, "captain’s log", "Ask Brundt for another copy if you lost the log");
			case CheckpointId.GY_CARVE:
				return graveyardLog(packing) + questItem(packing, ItemID.KNIFE, "knife", "Bring a knife for carving")
					+ questItemQuantity(packing, ItemID.ARCTIC_PINE_LOG, progress.stakesToCarve, "arctic pine logs",
						"Chop arctic pines at Neitiznot or near Rellekka");
			case CheckpointId.GY_ESSENCE:
				instructions.add("If you need more room, prepare and infuse the essence in batches at the altar.");
				return takeOneOf(packing, List.of(ItemID.CHISEL, ItemID.HAMMER), ItemID.CHISEL, "chisel or hammer",
					"Buy a chisel or hammer from a general supplier", false)
					+ remainingStackSupply(packing, ItemID.SOULRUNE, progress.essenceToMake, "soul runes",
						packing.items.ironman ? Action.OBTAIN : Action.BUY, "Use one soul rune for each remaining soul essence");
			case CheckpointId.GY_FIRE: case CheckpointId.GY_ASTRAL:
				int ready = progress.stakesReadyAtAltar();
				int batch = ready > 0 ? ready : progress.stakesToInfuse;
				if (ready > 0 && ready < progress.stakesToInfuse)
					instructions.add("Infuse the stakes you have essence for, then prepare more essence here.");
				int entry = stop == LumbridgeTrip.Stop.GY_FIRE
					? takeOneOf(packing, ItemCollections.FIRE_ALTAR.getItems(), ItemID.FIRE_TALISMAN, "Fire Altar access",
						"Bring a fire talisman, compatible tiara or Runecraft cape", true)
					: progress.eliteDiary ? 0 : questItem(packing, ItemID.LUNAR_SEAL_OF_PASSAGE, "seal of passage",
						"Ask Brundt for a seal before travelling to Lunar Isle");
				return entry + graveyardLog(packing)
					+ remainingSupply(packing, ItemID.GRAVEYARD_BASIC_STAKE, batch, "basic arctic pine stakes",
						Action.OBTAIN, "Carve the missing stakes using a knife")
					+ remainingStackSupply(packing, ItemID.GRAVEYARD_SOUL_ESSENCE, batch * GraveyardProgress.ESSENCE_PER_STAKE,
						"soul essence", Action.OBTAIN, "Make three soul essence per outstanding stake");
			case CheckpointId.GY_ENCHANT:
				instructions.add("Restore your health before enchanting. These actions can deal damage or drain stats.");
				return graveyardLog(packing)
					+ remainingSupply(packing, ItemID.GRAVEYARD_INFUSED_STAKE, progress.stakesToEnchant,
						"infused stakes", Action.OBTAIN, "Infuse the missing stakes at a suitable Runecraft altar");
			case CheckpointId.GY_SHOW_STAKES: return graveyardStakes(packing, progress.remainingStakes);
			case CheckpointId.GY_WARBAND:
				instructions.add("Bring combat supplies and a teleport for leaving early.");
				return graveyardStakes(packing, progress.remainingStakes);
			case CheckpointId.GY_STAKE_1: case CheckpointId.GY_STAKE_2: case CheckpointId.GY_STAKE_3: case CheckpointId.GY_STAKE_4: case CheckpointId.GY_STAKE_5: case CheckpointId.GY_STAKE_6: case CheckpointId.GY_STAKE_7:
				if (progress.captainDefeated(stop)) instructions.add("This echo’s captain is already defeated. Plant the stake.");
				return graveyardStakes(packing, 1);
			case CheckpointId.GY_BOSS:
				instructions.add("Bring food and Prayer restores. Follow the combat guide for Ræun’s attacks.");
				return 0;
			case CheckpointId.GY_CLAIM: return progress.missingLamps;
			case CheckpointId.GY_LAMP:
				packing.take(ItemID.GRAVEYARD_REWARD_LAMP, progress.carriedLamps, "salt-crusted lamps");
				instructions.add("Choose Attack, Strength, Defence, Hitpoints or Prayer for each 75,000 XP lamp.");
				return 0;
			default: return 0;
		}
	}

	private static int graveyardParchment(TripPacking packing)
	{
		return questItem(packing, ItemID.OLAF2_ULFRIC_NOTE, "Ulfric’s parchment", "Reclaim the parchment at the wreck in the Brine Rat Cavern");
	}

	private static int graveyardLog(TripPacking packing)
	{
		return questItem(packing, ItemID.GRAVEYARD_LOGBOOK_STORMBROW_ENCHANTED, "enchanted captain’s log",
			"Ask Fossegrimen to enchant the log");
	}

	private static int graveyardStakes(TripPacking packing, int count)
	{
		return remainingSupply(packing, ItemID.GRAVEYARD_ENCHANTED_STAKE, count, "binding stakes", Action.OBTAIN,
			"Carve, infuse and enchant one stake per remaining echo");
	}

	private static int olafPack(TripPacking packing, OlafsQuestProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		if (progress == null) return 0;
		switch (stop.ordinal())
		{
			case CheckpointId.OL_LOG:
				return 1 + takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe",
					"Bring an axe you can use at the windswept tree", true);
			case CheckpointId.OL_CARVE:
				return 1 + questItem(packing, ItemID.OLAF_WINDSWEPT_LOGS, "windswept log", "Cut the windswept tree");
			case CheckpointId.OL_REPLACE: return progress.missingCarvings;
			case CheckpointId.OL_INGRID:
				return questItem(packing, ItemID.OLAF_WOODCARVINGA, "crude carving", "Ask Olaf for a replacement carving");
			case CheckpointId.OL_VOLF:
				return questItem(packing, ItemID.OLAF_WOODCARVINGB, "cruder carving", "Ask Olaf for a replacement carving");
			case CheckpointId.OL_REPORT: case CheckpointId.OL_MAP: return 1;
			case CheckpointId.OL_FIRE:
				return questItem(packing, ItemID.OLAF_WOODPLANK, "damp planks", "Ask Olaf for the damp planks")
					+ questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy a tinderbox from a general store");
			case CheckpointId.OL_ENTER:
				instructions.add("Keep the spade for re-entry if the walkway sends you back to shore.");
				int key = takeAvailableOne(packing, OlafsQuestProgress.KEYS, "skeleton gate key");
				int map = packing.take(ItemID.OLAF_TREASUREMAP, 1, "Sven’s map");
				int remainingRopes = progress.repairs * OlafsQuestProgress.ROPES_PER_GAP;
				int ropes = olafMaterial(packing, OlafsQuestProgress.ROPES, remainingRopes, "rope", true);
				int barrels = olafMaterial(packing, OlafsQuestProgress.BARRELS, progress.repairs, "rotten barrel", true);
				return 1 + (key == 0 ? 1 : 0) + (map == 0 ? 1 : 0) + remainingRopes - ropes + progress.repairs - barrels
					+ questItem(packing, ItemID.SPADE, "spade", "Bring a spade to dig beside the windswept tree");
			case CheckpointId.OL_KEY: case CheckpointId.OL_COAST_KEY:
				instructions.add("Pick up the key before leaving the skeletons.");
				return 1;
			case CheckpointId.OL_WALL:
				if (progress.wallSolved) instructions.add("Open the picture wall to pass through again.");
				return 0;
			case CheckpointId.OL_SUPPLIES:
				return olafRepairs(packing, progress.repairs);
			case CheckpointId.OL_REPAIR_W: case CheckpointId.OL_REPAIR_E:
				instructions.add("Walk along the walkway. An Agility boost can help if you are slipping.");
				return olafRepairs(packing, 1);
			case CheckpointId.OL_GATE:
				if (olafMaterial(packing, OlafsQuestProgress.KEYS, 1, "shaped gate key", false) > 0) return 0;
				packing.entries.add(new Entry(Action.OBTAIN, ItemID.OLAF2_GATE_KEY_1, 1, "shaped gate key",
					"Defeat a skeleton Fremennik for a new key"));
				return 1;
			case CheckpointId.OL_BOSS:
				instructions.add("Bring suitable combat supplies. Ulfric can be fought from a safespot.");
				return 0;
			case CheckpointId.OL_FINISH:
				instructions.add("Keep the parchment from the chest for The Graveyard.");
				return packing.items.carried(ItemID.COINS) > 0 ? 5 : 6;
			default: return 0;
		}
	}

	private static int olafRepairs(TripPacking packing, int repairs)
	{
		int ropes = repairs * OlafsQuestProgress.ROPES_PER_GAP;
		int missingRopes = ropes - olafMaterial(packing, OlafsQuestProgress.ROPES, ropes, "rope", false);
		int missingBarrels = repairs - olafMaterial(packing, OlafsQuestProgress.BARRELS, repairs, "rotten barrel", false);
		if (missingRopes > 0)
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.ROPE, missingRopes, "rope", "Pick up loose rope in the cavern"));
		if (missingBarrels > 0)
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.OLAF2_WALKWAY_REPAIR_BARREL_INV, missingBarrels,
				"rotten barrel", "Pick up rotten barrels in the cavern"));
		return missingRopes + missingBarrels;
	}

	private static int olafMaterial(TripPacking packing, List<Integer> ids, int count, String name, boolean canWithdraw)
	{
		int taken = 0;
		for (int id : ids)
		{
			if (canWithdraw)
			{
				taken += packing.take(id, count - taken, name);
			}
			else
			{
				int held = Math.min(count - taken, packing.items.carried(id));
				if (held > 0) packing.entries.add(new Entry(Action.KEEP, id, held, name, ""));
				taken += held;
			}
		}
		return taken;
	}

	private static int exilesPack(TripPacking packing, FremennikExilesProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		if (progress == null) return 0;
		switch (stop.ordinal())
		{
			case CheckpointId.FX_KEGS: case CheckpointId.FX_RASOLO:
				int kegs = 2 - packing.take(ItemID.KEG_OF_BEER, 2, "kegs of beer");
				boolean rasolo = stop == LumbridgeTrip.Stop.FX_RASOLO;
				// A shop purchase needs a slot per keg. Stock may change the exact unit price.
				return kegs + coinBudget(packing, kegs * (rasolo ? 500 : 325), "coins for beer",
					rasolo ? "Buy the remaining kegs from Rasolo" : "Buy the remaining kegs from Thora");
			case CheckpointId.FX_YOUNG:
				instructions.add("Wear the mirror shield and bring a one-handed weapon.");
				return takeOneOf(packing, List.of(ItemID.SLAYER_MIRROR_SHIELD), ItemID.SLAYER_MIRROR_SHIELD, "mirror shield",
					"Buy it from a Slayer master", true) + 1;
			case CheckpointId.FX_LETTER: case CheckpointId.FX_FANG: case CheckpointId.FX_GLAND: case CheckpointId.FX_SEAL: return 1;
			case CheckpointId.FX_EVIDENCE:
				return takeOneOf(packing, FremennikExilesProgress.LETTERS, ItemID.VIKINGEXILE_LETTER, "basilisk’s letter",
					"Search the sandpit for a replacement and read it", false)
					+ questItem(packing, ItemID.VIKINGEXILE_FANG, "fang", "Search the rockslide")
					+ questItem(packing, ItemID.VIKINGEXILE_GLAND, "venom gland", "Search the boxes");
			case CheckpointId.FX_SHIELD:
				instructions.add("Bring combat gear and leave a slot for the Fremennik shield drop.");
				return 1;
			case CheckpointId.FX_BARDUR:
				int fee = progress.charos
					? takeOneOf(packing, List.of(ItemID.RING_OF_CHAROS_UNLOCKED), ItemID.RING_OF_CHAROS_UNLOCKED, "activated ring of charos",
						"Equip the ring before speaking to Bardur", true)
					: coinBudget(packing, 150_000, "coins for Bardur", "Bring the 150,000-coin fee for the shield");
				if (progress.bardurShortcut)
				{
					instructions.add("Use the Agility 85 shortcut near Jarvald on Waterbirth Island.");
					return fee + 1;
				}
				instructions.add("Use the pet rock on the pressure plate and the thrownaxe special attack on the door supports.");
				return fee + exilesRock(packing) + remainingStackSupply(packing, ItemID.RUNE_THROWNAXE, 1, "rune thrownaxe",
					Action.OBTAIN, "Bring a rune thrownaxe for the door supports and spares if available") + 1;
			case CheckpointId.FX_GLASS:
				return exilesSeal(packing, progress) + questItem(packing, ItemID.MOLTEN_GLASS, "molten glass", "Make or buy molten glass");
			case CheckpointId.FX_ALTAR:
				if (progress.astralsInPouch > 0)
					instructions.add("Keep the rune pouch with you. Astral runes in it count towards the 100 needed.");
				return exilesSeal(packing, progress)
					+ questItem(packing, ItemID.VIKINGEXILE_LUNARGLASS_IMBUED, "imbued molten glass", "Ask Baba Yaga to imbue the glass")
					+ remainingStackSupply(packing, ItemID.ASTRALRUNE, Math.max(0, 100 - progress.astralsInPouch),
						"astral runes", packing.items.ironman ? Action.OBTAIN : Action.BUY, "Craft astral runes or buy them from Baba Yaga’s shop");
			case CheckpointId.FX_ORE:
				instructions.add("Mine " + progress.oreNeeded + " more lunar ore.");
				return exilesSeal(packing, progress) + progress.oreNeeded
					+ takeOneOf(packing, ItemCollections.PICKAXES.getItems(), ItemID.BRONZE_PICKAXE, "usable pickaxe", "Bring a pickaxe to the Lunar Isle mine", true);
			case CheckpointId.FX_BAR:
				return remainingSupply(packing, ItemID.QUEST_LUNAR_MAGIC_ORE, progress.barsNeeded, "lunar ore", Action.OBTAIN, "Mine the missing lunar ore");
			case CheckpointId.FX_SIGIL:
				return remainingSupply(packing, ItemID.QUEST_LUNAR_MAGIC_BAR, 3, "lunar bars", Action.OBTAIN, "Smelt lunar ore at a furnace")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Bring a hammer to the anvil", true);
			case CheckpointId.FX_BLESS:
				return questItem(packing, ItemID.VIKINGEXILE_V_SIGIL_UNENCHANTED, "V’s sigil", "Smith the sigil from three lunar bars");
			case CheckpointId.FX_GEYSER: case CheckpointId.FX_SOAK: return exilesRock(packing);
			case CheckpointId.FX_FISH:
				instructions.add("Wear the ice gloves or smiths gloves (i) when you retrieve the rock.");
				return takeOneOf(packing, FremennikExilesProgress.GLOVES, ItemID.ICE_GLOVES, "ice-protective gloves",
					"Use ice gloves from Heroes’ Quest or smiths gloves (i)", true)
					+ takeOneOf(packing, FremennikExilesProgress.RODS, ItemID.FISHING_ROD, "fishing rod", "Bring a fishing rod, fly fishing rod or barbarian rod", false)
					+ 1;
			case CheckpointId.FX_COMBINE:
				return questItem(packing, ItemID.VIKING_SHIELD, "Fremennik shield", "Obtain it from Rellekka guards or Waterbirth Dungeon")
					+ questItem(packing, ItemID.VIKINGEXILE_LUNARGLASS_ENCHANTED, "lunar glass", "Finish the glass at the Astral Altar")
					+ questItem(packing, ItemID.VIKINGEXILE_V_SIGIL_ENCHANTED, "enchanted sigil", "Ask Fossegrimen to enchant the sigil")
					+ questItem(packing, ItemID.VIKINGEXILE_POLISHING_ROCK, "polishing rock", "Fish it out of the Mountain Camp geyser")
					+ questItem(packing, ItemID.GLASSBLOWINGPIPE, "glassblowing pipe", "Buy one from a charter trader or collect one from Grandpa Jack’s house in Hemenster");
			case CheckpointId.FX_TOAST:
				return questItemQuantity(packing, ItemID.KEG_OF_BEER, 2, "kegs of beer", "Buy beer from Rasolo if you have already been exiled");
			case CheckpointId.FX_DEFEND:
				if (progress.defenceRemaining == 0)
				{
					instructions.add("The invasion is complete. Speak to Brundt before boarding the boat.");
					return 0;
				}
				instructions.add(progress.defenceRemaining + " of 30 defence points remain. A regular basilisk counts for one, a monstrous one for three.");
				// The same shield is used throughout the defence and the Island of Stone fights.
				return exilesCombatPack(packing, instructions);
			case CheckpointId.FX_LONGHALL: case CheckpointId.FX_SAIL: case CheckpointId.FX_ENTER: case CheckpointId.FX_TYPHOR: case CheckpointId.FX_JORM:
				return exilesCombatPack(packing, instructions);
			case CheckpointId.FX_REPORT: return exilesShield(packing);
			default: return 0;
		}
	}

	private static int exilesCombatPack(TripPacking packing, List<String> instructions)
	{
		instructions.add("Equip V’s shield. Bring a one-handed weapon, high-healing food and stat restores suitable for the fight.");
		return exilesShield(packing);
	}

	private static int exilesShield(TripPacking packing)
	{
		return takeOneOf(packing, FremennikExilesProgress.SHIELDS, ItemID.VIKINGEXILE_V_SHIELD, "V’s shield",
			"Combine the shield components, or speak to Brundt if you lost it", true);
	}

	private static int exilesSeal(TripPacking packing, FremennikExilesProgress progress)
	{
		return progress.eliteDiary ? 0 : questItem(packing, ItemID.LUNAR_SEAL_OF_PASSAGE, "seal of passage",
			"Ask Brundt south-east of Rellekka for another seal before travelling to Lunar Isle");
	}

	private static int exilesRock(TripPacking packing)
	{
		return questItem(packing, ItemID.VT_USELESS_ROCK, "pet rock", "Ask Askeladden in Rellekka or on Waterbirth Island");
	}

	private static int islesPack(TripPacking packing, FremennikIslesProgress progress, LumbridgeTrip.Stop stop, int stage,
		List<String> instructions)
	{
		if (progress == null) return 0;
		switch (stop.ordinal())
		{
			case CheckpointId.FI_TUNA:
				return remainingSupply(packing, ItemID.RAW_TUNA, 1, "raw tuna", packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
			case CheckpointId.FI_ORE:
				String ore = progress.ore == ItemID.COAL ? "coal" : progress.ore == ItemID.TIN_ORE ? "tin ore" : "mithril ore";
				int missing = progress.oreCount - packing.takeNoteCapable(progress.ore, progress.oreNote, progress.oreCount, ore);
				if (missing > 0)
					packing.entries.add(new Entry(packing.items.ironman ? Action.OBTAIN : Action.BUY, progress.ore,
						missing, ore, "Gjuki accepts notes."));
				return missing;
			case CheckpointId.FI_OUTFIT: case CheckpointId.FI_SLUG_ONE: case CheckpointId.FI_SPY_ONE: case CheckpointId.FI_SLUG_TWO: case CheckpointId.FI_SPY_TWO:
				var pieces = List.of("silly jester hat", "silly jester top", "silly jester tights", "silly jester boots");
				int jester = 0;
				for (int i = 0; i < pieces.size(); i++)
				{
					int id = FremennikIslesProgress.JESTER.get(i);
					jester += takeOneOf(packing, List.of(id), id, pieces.get(i), "Search the chest behind Gjuki’s throne", true);
				}
				if (stop != LumbridgeTrip.Stop.FI_OUTFIT) instructions.add("Remove all other worn items before performing.");
				return jester;
			case CheckpointId.FI_ROPES: return islesRopes(packing, 8);
			case CheckpointId.FI_SPLIT:
				int split = progress.splitLogsMissing(stage);
				if (!progress.craftSplitLogs(split)) return questItemQuantity(packing, ItemID.ARCTIC_PINE_SPLIT,
					progress.splitLogsNeeded(stage), "split logs", "Buy ready-to-use split logs or cut and split arctic pine at Woodcutting 56");
				return islesPineLogs(packing, split);
			case CheckpointId.FI_LOGS:
				return remainingSupply(packing, ItemID.ARCTIC_PINE_SPLIT, 8, "split logs", Action.OBTAIN,
					"Use the split-log stock already gathered, or prepare more at the Neitiznot stump");
			case CheckpointId.FI_BRIDGE_W: case CheckpointId.FI_BRIDGE_E:
				instructions.add("Each repair uses four ropes and four split logs. Bring protection from the trolls.");
				return islesRopes(packing, 4)
					+ remainingSupply(packing, ItemID.ARCTIC_PINE_SPLIT, 4, "split logs", Action.OBTAIN, "Prepare the logs at Neitiznot")
					+ remainingSupply(packing, ItemID.KNIFE, 1, "knife", packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
			case CheckpointId.FI_TAX_START: case CheckpointId.FI_DECREE: case CheckpointId.FI_HEAD: return 1;
			case CheckpointId.FI_TAX_VANLIGGA:
				instructions.add("Paying 5,000 coins for Vanligga is optional and opens her yak supply shop.");
				return islesTaxBag(packing);
			case CheckpointId.FI_TAX_HRING: case CheckpointId.FI_TAX_SKULI: case CheckpointId.FI_TAX_KEEPA: case CheckpointId.FI_TAX_REPORT:
			case CheckpointId.FI_BEARD_RAUM: case CheckpointId.FI_BEARD_HRING: case CheckpointId.FI_BEARD_SKULI: case CheckpointId.FI_BEARD_KEEPA: case CheckpointId.FI_BEARD_FLOSI: case CheckpointId.FI_BEARD_REPORT:
				return islesTaxBag(packing);
			case CheckpointId.FI_DELIVER_DECREE:
				return questItem(packing, ItemID.FRISD_RECIEPT, "royal decree", "Ask Gjuki for the royal decree");
			case CheckpointId.FI_HIDES:
				if (!progress.ironman) return islesArmour(packing);
				int hides = progress.curedHidesNeeded();
				int uncured = hides - packing.take(ItemID.YAK_HIDE_CURED, hides, "cured yak hides");
				int kit = remainingSupply(packing, ItemID.YAK_HIDE, uncured, "raw yak hides", Action.OBTAIN, "Collect hides from the local yaks")
					+ coinBudget(packing, uncured * 5, "coins for curing hides", "Thakkrad charges five coins per hide");
				if (packing.take(ItemID.COSTUMENEEDLE, 1, "costume needle") > 0) return kit;
				int piecesNeeded = hides == 3 ? 2 : 1;
				return kit + remainingSupply(packing, ItemID.NEEDLE, 1, "needle", Action.OBTAIN, "")
					+ remainingStackSupply(packing, ItemID.THREAD, piecesNeeded, "thread", Action.OBTAIN, "");
			case CheckpointId.FI_ARMOUR: return islesArmour(packing);
			case CheckpointId.FI_MAKE_SHIELD:
				if (!progress.ironman) return islesShield(packing);
				return islesPineLogs(packing, 2) + islesRopes(packing, 1)
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy a hammer from a general store", true)
					+ remainingStackSupply(packing, ItemID.NAILS_BRONZE, 1, "bronze nail", Action.OBTAIN, "");
			case CheckpointId.FI_SHIELD: return islesShield(packing);
			case CheckpointId.FI_CAVE: case CheckpointId.FI_TROLLS: case CheckpointId.FI_KING:
				instructions.add("Bring suitable combat equipment and food. Ask Bork inside the cave about his supply allotment.");
				return islesShield(packing);
			case CheckpointId.FI_HEAD_REPORT:
				return questItem(packing, ItemID.FRISR_TROLLKINGHEAD, "Ice Troll King’s head", "Recover it from the defeated king in his lair");
			case CheckpointId.FI_FINISH:
				instructions.add("Choose the outstanding combat experience rewards in Mawnis’s dialogue. Each awards 10,000 XP.");
				return 0;
			default: return 0;
		}
	}

	private static int islesTaxBag(TripPacking packing)
	{
		return takeOneOf(packing, FremennikIslesProgress.TAX_BAGS, ItemID.FRISD_TAXBAG_EMPTY,
			"tax bag", "Speak to Gjuki about the current tax collection", false);
	}

	private static int islesRopes(TripPacking packing, int count)
	{
		return remainingSupply(packing, ItemID.ROPE, count, "ropes", packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int islesPineLogs(TripPacking packing, int count)
	{
		int shortage = remainingSupply(packing, ItemID.ARCTIC_PINE_LOG, count, "arctic pine logs", Action.OBTAIN, "Chop arctic pines in Neitiznot");
		return shortage == 0 ? 0 : shortage
			+ takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe", "Bring an axe to cut arctic pines", true);
	}

	private static int islesArmour(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.YAK_HIDE_ARMOUR_BODY), ItemID.YAK_HIDE_ARMOUR_BODY, "yak-hide top",
			"Buy from another player or sew from two cured yak hides", true)
			+ takeOneOf(packing, List.of(ItemID.YAK_HIDE_ARMOUR_GREAVES), ItemID.YAK_HIDE_ARMOUR_GREAVES, "yak-hide legs",
				"Buy from another player or sew from one cured yak hide", true);
	}

	private static int islesShield(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.FREMMENIK_ROUND_SHIELD), ItemID.FREMMENIK_ROUND_SHIELD, "Neitiznot shield",
			"Buy from another player or craft at the Neitiznot stump", true);
	}

	private static int mountainPack(TripPacking packing, MountainDaughterProgress progress, LumbridgeTrip.Stop stop,
		List<String> instructions)
	{
		if (progress == null) return 0;
		switch (stop.ordinal())
		{
			case CheckpointId.MD_ENTER: return questItemQuantity(packing, ItemID.ROPE, 1, "rope", "Buy rope from a general store");
			case CheckpointId.MD_MUD: case CheckpointId.MD_POLE: case CheckpointId.MD_CORPSE: case CheckpointId.MD_NECKLACE: return 1;
			case CheckpointId.MD_TREE: case CheckpointId.MD_VAULT: case CheckpointId.MD_POOL_BACK:
				if (progress.lakeIsland() < 2 && equipped(packing.items, MountainDaughterProgress.POLES))
					instructions.add("Free an inventory slot if you need to unequip your staff for the pole-vault.");
				return mountainLakePack(packing, progress.lakeIsland());
			case CheckpointId.MD_BRIDGE: case CheckpointId.MD_LEAVE:
				return takeOneOf(packing, MountainDaughterProgress.PLANKS, ItemID.WOODPLANK, "reusable plank",
					"Buy, make or pick up a plank before attempting the crossing", false);
			case CheckpointId.MD_ROCK:
				return takeOneOf(packing, ItemCollections.PICKAXES.getItems(), ItemID.BRONZE_PICKAXE, "usable pickaxe",
					"Use a pickaxe on the ancient rock in the southern tent", true) + 1;
			case CheckpointId.MD_GUARANTEE:
				return questItem(packing, ItemID.MDAUGHTER_HALF_ROCK, "ancient rock fragment", "Use a pickaxe on the ancient rock");
			case CheckpointId.MD_DELIVER:
				return questItem(packing, ItemID.MDAUGHTER_SAFETY_GUARANTEE, "safety guarantee", "Ask Brundt for a replacement");
			case CheckpointId.MD_FRUIT:
				instructions.add("Equip the gloves before picking the fruit, and leave space for the fruit.");
				return 1 + takeOneOf(packing, MountainDaughterProgress.GLOVES, ItemID.LEATHER_GLOVES, "protective gloves",
					"Bring a pair of ordinary leather gloves or another suitable pair", true);
			case CheckpointId.MD_PEEL:
				return questItem(packing, ItemID.MDAUGHTER_WHITE_PEARL_FRUIT, "white pearl fruit", "Pick it while wearing gloves");
			case CheckpointId.MD_SEED:
				return questItem(packing, ItemID.MDAUGHTER_WHITE_PEARL_SEED, "white pearl seed", "Eat the white pearl fruit");
			case CheckpointId.MD_CAVE:
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe",
					"Bring an axe to cut the dead trees in front of the cave", true);
			case CheckpointId.MD_FIGHT:
				instructions.add("Bring combat equipment and food suitable for the Kendal.");
				return 2;
			case CheckpointId.MD_BODY_REPORT:
				return questItem(packing, ItemID.MDAUGHTER_DAUGHTER_CORPSE, "Asleif’s remains", "Collect her remains in the Kendal’s lair");
			case CheckpointId.MD_STONES:
				return remainingSupply(packing, ItemID.MDAUGHTER_ROCK, 5, "muddy rocks", Action.OBTAIN, "Collect them around the goat pen");
			case CheckpointId.MD_FINISH:
				return mountainLakePack(packing, progress.lakeIsland())
					+ remainingSupply(packing, ItemID.MDAUGHTER_ROCK, 5, "muddy rocks", Action.OBTAIN, "Collect them around the goat pen");
			case CheckpointId.MD_BURY:
				return mountainLakePack(packing, progress.lakeIsland())
					+ questItem(packing, ItemID.MDAUGHTER_DAUGHTER_CORPSE, "Asleif’s remains", "Collect her remains in the Kendal’s lair")
					+ questItem(packing, ItemID.MDAUGHTER_NECKLACE, "Asleif’s necklace", "Ask Ragnar for her necklace");
			default: return 0;
		}
	}

	private static int mountainLakePack(TripPacking packing, int island)
	{
		int reserve = 0;
		if (island < 2)
		{
			reserve += takeOneOf(packing, MountainDaughterProgress.POLES, ItemID.MDAUGHTER_STICK, "pole or compatible staff",
				"Take a pole in the goat pen north of Hamal’s tent", true);
			if (equipped(packing.items, MountainDaughterProgress.POLES)
				&& MountainDaughterProgress.POLES.stream().noneMatch(id -> packing.items.carried(id) > 0)) reserve++;
		}
		if (island < 3)
			reserve += takeOneOf(packing, MountainDaughterProgress.PLANKS, ItemID.WOODPLANK, "reusable plank",
				"Buy, make or pick up a plank before attempting the crossing", false);
		return reserve;
	}

	private static int miscPack(TripPacking packing, MiscellaniaProgress progress, LumbridgeTrip.Stop stop, int phase,
		List<String> instructions)
	{
		if (progress == null) return 0;
		switch (stop.ordinal())
		{
			case CheckpointId.THR_FLOWERS:
				return 1 + remainingStackSupply(packing, ItemID.COINS, 15, "coins for flowers", Action.OBTAIN,
					"The Flower Girl charges 15 coins");
			case CheckpointId.THR_COURT:
				int flowers = progress.flowersGiven ? 0 : takeOneOf(packing, ItemCollections.FLOWERS.getItems(),
					ItemID.FLOWERS_WATERFALL_QUEST_MIXED, "flowers", "Buy mixed flowers from the Flower Girl for 15 coins", false);
				if (progress.heirGiftGiven) return flowers;
				return flowers + (progress.brand ? miscCake(packing) : miscBow(packing));
			case CheckpointId.THR_CAKE: return miscCake(packing);
			case CheckpointId.THR_BOW: return miscBow(packing);
			case CheckpointId.THR_RING:
				return takeOneOf(packing, MiscellaniaProgress.RINGS, ItemID.GOLD_RING,
					"ring for the heir", "Make or buy an ordinary gold or gemstone ring", false);
			case CheckpointId.THR_TRANSLATE: return questItem(packing, ItemID.MISC_AWFUL_ANTHEM, "draft anthem", "Ask Prince Brand for another draft");
			case CheckpointId.THR_TREATY: return questItem(packing, ItemID.MISC_GOOD_ANTHEM, "revised anthem", "Ask Advisor Ghrim to rewrite Brand’s draft");
			case CheckpointId.THR_REPORT: return questItem(packing, ItemID.MISC_TREATY, "treaty", "Ask Queen Sigrid for the treaty");
			case CheckpointId.THR_NIB: return questItemQuantity(packing, ItemID.IRON_BAR, 1, "iron bar", "Smelt or buy an iron bar");
			case CheckpointId.THR_PEN:
				return questItem(packing, ItemID.MISC_GIANT_NIB, "giant nib", "Give Derrik an iron bar")
					+ questItemQuantity(packing, ItemID.LOGS, 1, "ordinary logs", "Chop a nearby evergreen or bring ordinary logs");
			case CheckpointId.THR_PEN_REPORT: return questItem(packing, ItemID.MISC_GIANT_PEN, "giant pen", "Use the giant nib on ordinary logs");
			case CheckpointId.THR_MINE:
				return takeOneOf(packing, ItemCollections.PICKAXES.getItems(), ItemID.BRONZE_PICKAXE,
					"usable pickaxe", "Bring a pickaxe to the kingdom coal rocks", true);
			case CheckpointId.THR_CHOP:
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe",
					"Bring an axe to the kingdom maples", true);
			case CheckpointId.THR_APPROVAL:
				return 1 + remainingStackSupply(packing, ItemID.COINS, progress.approvalFlowerBudget(phase), "estimated coins for approval",
					Action.OBTAIN, "Buy mixed flowers for 15 coins each. The approval gained varies");
			case CheckpointId.ROY_SCROLL: return 1;
			case CheckpointId.ROY_ENTER:
				instructions.add("Bring food, combat equipment and a poison cure.");
				return royalCoal(packing, progress) + (progress.enteredDungeon ? 0 : questItem(packing, ItemID.ROYAL_OFFICIAL_SCROLL,
					"regent’s scroll", "Ask King Vargas for the scroll"));
			case CheckpointId.ROY_CREVICE:
				return progress.crevicePropped ? 0 : questItem(packing, ItemID.ROYAL_MINING_PROP, "mining prop", "Ask Donal for a replacement");
			case CheckpointId.ROY_SCAFFOLD:
				instructions.add("Take the beams, pulley beams and scaffold rope from the lift room crates.");
				return Math.max(0, 5 - progress.liftStage);
			case CheckpointId.ROY_FUEL: return royalCoal(packing, progress);
			case CheckpointId.ROY_LIFT: case CheckpointId.ROY_SWING:
				return progress.swingRoped ? 0 : questItem(packing, ItemID.ROPE, "swing rope", "Take a spare rope from the lift room crate");
			case CheckpointId.ROY_TUNNEL: case CheckpointId.ROY_FIRE2:
				return questItem(packing, ItemID.WOODPLANK, "loose plank", "Take the plank from the room above the lift");
			case CheckpointId.ROY_DIARY: return questItem(packing, ItemID.ROYAL_DIARY5, "complete burnt diary", "Search all five fire remains");
			case CheckpointId.ROY_BOSS:
				instructions.add("Bring food and a poison cure for the Giant Sea Snake. Keep Slayer at level 40 during the fight.");
				return 1;
			case CheckpointId.ROY_ESCAPE: return packing.take(ItemID.ROYAL_BOX, 1, "heavy box") == 0 ? 1 : 0;
			case CheckpointId.ROY_RECOVER_BOX: return 1;
			case CheckpointId.ROY_BOX:
				// The empty box stays in the player's inventory, so Sigrid's letter needs its own slot.
				return 1 + questItem(packing, ItemID.ROYAL_BOX, "heavy box", "Collect the box dropped by the Giant Sea Snake")
					+ (packing.items.carried(ItemID.COINS) == 0 ? 1 : 0);
			case CheckpointId.ROY_FINISH: return questItem(packing, ItemID.ROYAL_LETTER, "Sigrid’s letter", "Give Queen Sigrid the heavy box");
			default: return 0;
		}
	}

	private static int royalCoal(TripPacking packing, MiscellaniaProgress progress)
	{
		if (progress.coalNeeded == 0 || progress.liftStage >= 7) return 0;
		return progress.canMineCoal
			? remainingSupply(packing, ItemID.COAL, progress.coalNeeded, "coal for the lift", Action.OBTAIN,
				"Pick up the bronze pickaxe by the dwarves and mine the coal inside the crevice")
			: questItemQuantity(packing, ItemID.COAL, progress.coalNeeded, "coal for the lift", "Obtain coal before entering the dungeon");
	}

	private static int miscCake(TripPacking packing)
	{
		return takeOneOf(packing, MiscellaniaProgress.CAKES, ItemID.CAKE, "cake for Brand", "Bake a cake or buy one", false);
	}

	private static int miscBow(TripPacking packing)
	{
		return takeOneOf(packing, MiscellaniaProgress.BOWS, ItemID.SHORTBOW, "bow for Astrid",
			"Buy an ordinary bow from a ranged shop or fletch one", false);
	}

	private static int ragBonePack(TripPacking packing, RagBoneProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		if (progress == null) return 0;
		Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		switch (stop.ordinal())
		{
			case CheckpointId.RAG1_VINEGAR: case CheckpointId.RAG2_VINEGAR:
				int needed = progress.vinegarNeeded();
				if (needed > 0) packing.entries.add(new Entry(Action.OBTAIN, ItemID.RAG_VINEGAR, needed, "jugs of vinegar", ""));
				return remainingStackSupply(packing, ItemID.COINS, needed, "coins for vinegar", Action.OBTAIN,
					"Bring one coin for each jug of vinegar") + needed;
			case CheckpointId.RAG1_MIX: case CheckpointId.RAG2_MIX:
				var raw = progress.bones(RagBoneProgress.State.RAW);
				int ready = packing.take(ItemID.RAG_POT_VINEGAR, raw.size(), "pots of vinegar");
				int count = raw.size() - ready;
				for (var bone : raw)
					packing.take(bone.getBoneItem().getId(), 1, bone.getBoneItem().getName());
				return remainingSupply(packing, ItemID.POT_EMPTY, count, "empty pots", supply, "")
					+ remainingSupply(packing, ItemID.RAG_VINEGAR, count, "jugs of vinegar", Action.OBTAIN, "Buy from Fortunato");
			case CheckpointId.RAG1_BOIL: case CheckpointId.RAG2_BOIL:
				for (var bone : progress.bones(RagBoneProgress.State.POTTED))
					packing.take(bone.getBoneInVinegarItem().getId(), 1, bone.getBoneInVinegarItem().getName());
				int logs = progress.logsNeeded();
				instructions.add("Wait for each pot to boil before retrieving the bone.");
				return remainingSupply(packing, ItemID.LOGS, logs, "ordinary logs", supply, "")
					+ (progress.needsTinderbox() ? remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", supply, "") : 0);
			case CheckpointId.RAG1_HAND: case CheckpointId.RAG2_HAND:
				for (var bone : progress.bones(RagBoneProgress.State.POLISHED))
					packing.take(bone.getBoneCleanedItem().getId(), 1, bone.getBoneCleanedItem().getName());
				return 0;
			case CheckpointId.RAG2_GOBLIN:
				return takeOneOf(packing, ItemCollections.LIGHT_SOURCES.getItems(), ItemID.LIT_CANDLE, "lit light source",
					"Bring a lit light source into the Lumbridge caves", true)
					+ questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store")
					+ (progress.swampRope ? 0 : questItem(packing, ItemID.ROPE, "rope", "Bring rope to the swamp entrance"));
			case CheckpointId.RAG2_MOGRE:
				return takeOneOf(packing, List.of(ItemID.FISHING_EXPLOSIVE, ItemID.SLAYERGUIDE_FISHING_EXPLOSIVE),
					ItemID.FISHING_EXPLOSIVE, "fishing explosive", "Buy fishing explosives from a Slayer master. Bring spares for repeat kills", false);
			case CheckpointId.RAG2_LIZARD:
				instructions.add("Bring water and spare ice coolers for repeat kills.");
				return questItem(packing, ItemID.SLAYER_ICY_WATER, "ice cooler", "Buy from a Slayer master");
			case CheckpointId.RAG2_VULTURE:
				instructions.add("Use a ranged weapon and bring ammunition for the vultures.");
				return 1;
			case CheckpointId.RAG2_BASILISK:
				return takeOneOf(packing, List.of(ItemID.SLAYER_MIRROR_SHIELD, ItemID.VIKINGEXILE_V_SHIELD, ItemID.V_SHIELD),
					ItemID.SLAYER_MIRROR_SHIELD, "mirror shield", "Buy a mirror shield from a Slayer master", true);
			case CheckpointId.RAG2_MOSS: case CheckpointId.RAG2_FIRE:
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "axe", "Bring an axe for the dungeon vines", true)
					+ remainingStackSupply(packing, ItemID.COINS, 875, "Brimhaven Dungeon fare", Action.OBTAIN, "Bring the entry fee");
			case CheckpointId.RAG2_ZOGRE:
				instructions.add("Bring a usable ogre bow with suitable arrows, or Crumble Undead runes on the standard spellbook.");
				return 1;
			default: return 0;
		}
	}

	private static int towerOutfit(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.TOL_PLAYER_CONSTRUCTION_HARDHAT), ItemID.TOL_PLAYER_CONSTRUCTION_HARDHAT,
			"builder’s hard hat", "Answer Black-eye’s questions", true)
			+ takeOneOf(packing, List.of(ItemID.TOL_PLAYER_CONSTRUCTION_BOOTS), ItemID.TOL_PLAYER_CONSTRUCTION_BOOTS,
				"builder’s boots", "Pickpocket No fingers after speaking to him", true)
			+ takeOneOf(packing, List.of(ItemID.TOL_PLAYER_CONSTRUCTION_SHIRT), ItemID.TOL_PLAYER_CONSTRUCTION_SHIRT,
				"builder’s shirt", "Give The Guns a beer", true)
			+ takeOneOf(packing, List.of(ItemID.TOL_PLAYER_CONSTRUCTION_TROUSERS), ItemID.TOL_PLAYER_CONSTRUCTION_TROUSERS,
				"builder’s trousers", "Ask Gummy where he left them", true);
	}

	private static int towerMachinePack(TripPacking packing, java.util.Map<Integer, Integer> parts)
	{
		int reserved = takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
			"Buy a hammer at a general store", true)
			+ takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "Buy a saw at a sawmill", true);
		for (var part : new java.util.TreeMap<>(parts).entrySet())
		{
			reserved += remainingSupply(packing, part.getKey(), part.getValue(), TowerOfLifeProgress.PART_NAMES.get(part.getKey()),
				Action.OBTAIN, "Search the marked ground-floor crate");
		}
		return reserved;
	}

	private static int cabinPack(TripPacking packing, CabinFeverProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.CFV_SAIL:
				instructions.add("Bring food and leave space for repair supplies and ten plunder. The lockers on board supply the quest tools.");
				return 14;
			case CheckpointId.CFV_SABOTAGE_KIT:
				return remainingSupply(packing, ItemID.ROPE, 4, "ropes", Action.OBTAIN, "Search the repair locker in the hull")
					+ (progress.sabotageFuseAttached() ? 0 :
						remainingSupply(packing, ItemID.FEVER_FUSE, 1, "fuse", Action.OBTAIN, "Search the gun locker in the hull"))
					+ cabinTinderbox(packing);
			case CheckpointId.CFV_SWING_OUT: case CheckpointId.CFV_SWING_BACK: case CheckpointId.CFV_LOOT_RETURN:
				return remainingSupply(packing, ItemID.ROPE, 1, "rope for the crossing", Action.OBTAIN,
					"Take rope from the repair locker or the enemy deck");
			case CheckpointId.CFV_ATTACH:
				return remainingSupply(packing, ItemID.FEVER_FUSE, 1, "fuse", Action.OBTAIN, "Take a fuse from Bill’s gun locker");
			case CheckpointId.CFV_LIGHT:
				return cabinTinderbox(packing);
			case CheckpointId.CFV_REPAIR_KIT:
				return (progress.planks() == 0 ? 0 : cabinRepairSupplies(packing, progress.planks(), progress.tacks()))
					+ remainingStackSupply(packing, ItemID.SWAMPPASTE, progress.paste(), "swamp paste", Action.OBTAIN,
						"Take paste from the repair locker");
			case CheckpointId.CFV_PLANK_ONE: case CheckpointId.CFV_PLANK_TWO: case CheckpointId.CFV_PLANK_THREE:
				return cabinRepairSupplies(packing, 2, 10);
			case CheckpointId.CFV_SEAL_ONE: case CheckpointId.CFV_SEAL_TWO: case CheckpointId.CFV_SEAL_THREE:
				return questItem(packing, ItemID.SWAMPPASTE, "swamp paste", "Take paste from the repair locker");
			case CheckpointId.CFV_LOOT_CROSS:
				return remainingSupply(packing, ItemID.ROPE, 2, "ropes for both crossings", Action.OBTAIN, "Take rope from the repair locker");
			case CheckpointId.CFV_LOOT: case CheckpointId.CFV_DEPOSIT:
				return remainingSupply(packing, ItemID.FEVER_PLUNDER, 10, "plunder", Action.OBTAIN, "Search the enemy ship’s chest, crate and barrel");
			case CheckpointId.CFV_BARREL:
				return 1;
			case CheckpointId.CFV_RESTORE:
				return remainingSupply(packing, ItemID.FEVER_CANNON, 1, "replacement cannon barrel", Action.OBTAIN,
					"Take a replacement barrel from the gun locker");
			case CheckpointId.CFV_CANISTER_KIT: case CheckpointId.CFV_BALL_KIT:
				boolean canister = stop == LumbridgeTrip.Stop.CFV_CANISTER_KIT;
				return (progress.cannonAmmoLoaded(canister) ? 0 : remainingSupply(packing,
					canister ? ItemID.FEVER_CANNISTER : ItemID.FEVER_CANNON_BALL, 1,
					"quest ammunition", Action.OBTAIN, "Search the gun locker for enough ammunition to allow for misses"))
					+ (progress.cannonFuseAttached(canister) ? 0 :
						remainingSupply(packing, ItemID.FEVER_FUSE, 1, "fuse", Action.OBTAIN, "Take spare fuses from the gun locker"))
					+ remainingSupply(packing, ItemID.FEVER_CANNON_PROD, 1, "ramrod", Action.OBTAIN, "Take a ramrod from the gun locker")
					+ cabinTinderbox(packing);
			case CheckpointId.CFV_CLEAN:
				return remainingSupply(packing, ItemID.FEVER_CANNON_PROD, 1, "ramrod", Action.OBTAIN, "Take a ramrod from the gun locker");
			case CheckpointId.CFV_CANISTER: case CheckpointId.CFV_FINISH:
				instructions.add("Follow the guide’s current in-game loading step. Restock in the hull if you run out of ammunition.");
				if (stop == LumbridgeTrip.Stop.CFV_FINISH)
					instructions.add("Talk to Bill Teach after the cutscene to claim 10,000 coins.");
				return cabinTinderbox(packing);
			default: return 0;
		}
	}

	private static int cabinTinderbox(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.TINDERBOX, ItemID.FEVER_TINDERBOX), ItemID.TINDERBOX,
			"tinderbox", "Pick up the tinderbox at the south end of the Adventurous hull", false);
	}

	private static int cabinRepairSupplies(TripPacking packing, int planks, int tacks)
	{
		return takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Take a hammer from the repair locker", true)
			+ remainingSupply(packing, ItemID.FEVER_REPAIR_PLANK, planks, "repair planks", Action.OBTAIN, "Take planks from the repair locker")
			+ remainingStackSupply(packing, ItemID.FEVER_TACK, tacks, "tacks", Action.OBTAIN, "Take tacks from the repair locker");
	}

	private static int rumDealPack(TripPacking packing, RumDealProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.RUM_START:
				instructions.add("Bring combat gear. For melee against fever spiders, wear Slayer gloves.");
				return 1;
			case CheckpointId.RUM_SEED: case CheckpointId.RUM_HARVEST: return 1;
			case CheckpointId.RUM_RAKE:
				return questItem(packing, ItemID.RAKE, "rake", "Search the cupboard in the brewery basement");
			case CheckpointId.RUM_PLANT:
				return questItem(packing, ItemID.DEAL_BLINDWEED_SEED, "blindweed seed", "Speak to Captain Braindeath")
					+ questItem(packing, ItemID.DIBBER, "seed dibber", "Search the cupboard in the brewery basement");
			case CheckpointId.RUM_PLANT_REPORT: case CheckpointId.RUM_ADD_PLANT:
				return questItem(packing, ItemID.DEAL_BLINDWEED, "blindweed", "Harvest the grown crop on Braindeath Island");
			case CheckpointId.RUM_WATER: case CheckpointId.RUM_TAP:
				return questItem(packing, ItemID.BUCKET_EMPTY, "empty bucket", "Ask Captain Braindeath for another bucket");
			case CheckpointId.RUM_ADD_WATER:
				return questItem(packing, ItemID.DEAL_STAGNANT_BUCKET, "bucket of stagnant water", "Fill a bucket in the island’s northern pool");
			case CheckpointId.RUM_FISH:
				instructions.add("Catch " + progress.missingCreatures() + " more sea creatures.");
				return progress.missingCreatures() + questItem(packing, ItemID.FISHBOWL_NET, "fishbowl net", "Ask Captain Braindeath");
			case CheckpointId.RUM_SWABS:
				instructions.add("Collect " + progress.missingCreatures() + " more Karamthulhus from zombie drops. Bring food.");
				return progress.missingCreatures();
			case CheckpointId.RUM_ADD_SLUGS:
				int missing = progress.outstandingCreatures();
				for (int item : RumDealProgress.SEA_CREATURES)
				{
					missing -= packing.take(item, missing, item == ItemID.DEAL_SLUGLING ? "sluglings" : "Karamthulhus");
				}
				if (missing > 0)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.DEAL_SLUGLING, missing, "remaining sea creatures",
						"Fish for sluglings or collect Karamthulhus from the island’s zombies"));
				return missing;
			case CheckpointId.RUM_BLESS:
				instructions.add("Restore your Prayer points before asking Davey if your current Prayer is below 47.");
				return questItem(packing, ItemID.DEAL_WRENCH, "wrench", "Ask Captain Braindeath for the wrench");
			case CheckpointId.RUM_CONTROL:
				return questItem(packing, ItemID.DEAL_WRENCH_BLESSED, "holy wrench", "Have Davey bless the wrench");
			case CheckpointId.RUM_SPIRIT:
				instructions.add("Use Protect from Melee against the level 150 evil spirit, or use a safespot with a ranged attack.");
				return 0;
			case CheckpointId.RUM_SPIDER:
				instructions.add("Use Slayer gloves, bring disease protection, or fight from the safespot near the ladder.");
				return 1;
			case CheckpointId.RUM_ADD_SPIDER:
				return questItem(packing, ItemID.DEAL_SPIDER_BODY, "fever spider carcass", "Kill a fever spider in the brewery basement");
			case CheckpointId.RUM_DONNIE:
				return questItem(packing, ItemID.DEAL_BUCKET_SWILL, "bucket of unsanitary swill", "Fill a bucket at the output tap");
			default: return 0;
		}
	}

	private static int pirateTreasurePack(TripPacking packing, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.PTR_SAIL:
				return coinBudget(packing, 60, "outbound fare and rum money", "Bring 30 coins for the usual ferry fare and 30 for rum");
			case CheckpointId.PTR_BUY:
				return 1 + coinBudget(packing, 30, "rum money", "Buy a plain Karamjan rum from Zembo on Musa Point");
			case CheckpointId.PTR_STASH:
				return questItem(packing, ItemID.KARAMJA_RUM, "plain Karamjan rum", "Buy from Zembo on Musa Point");
			case CheckpointId.PTR_BANANAS: case CheckpointId.PTR_FILL:
				instructions.add("The crate holds ten bananas in total. Use fewer if you already put some inside.");
				return remainingSupply(packing, ItemID.BANANA, 10, "bananas", Action.OBTAIN,
					"Pick bananas from the plantation next to Luthas’s hut");
			case CheckpointId.PTR_RETURN:
				return coinBudget(packing, 30, "return fare", "Use the 30 coins paid by Luthas or an available free passage option");
			case CheckpointId.PTR_APRON:
				return 1;
			case CheckpointId.PTR_SHOP:
				return takeOneOf(packing, List.of(ItemID.WHITE_APRON), ItemID.WHITE_APRON, "white apron",
					"Collect the white apron at Gerrant’s fish shop", true);
			case CheckpointId.PTR_DELIVER:
				return questItem(packing, ItemID.KARAMJA_RUM, "plain Karamjan rum", "Recover the bottle from Wydin’s delivery crate");
			case CheckpointId.PTR_CHEST:
				return questItem(packing, ItemID.CHEST_KEY, "chest key", "Hand the Karamjan rum to Redbeard Frank");
			case CheckpointId.PTR_READ:
				return questItem(packing, ItemID.PIRATEMESSAGE, "pirate message", "Open the chest upstairs at the Blue Moon Inn");
			case CheckpointId.PTR_FINISH:
				return 1 + questItem(packing, ItemID.SPADE, "spade", "Take the spade in Falador’s estate agent office");
			default: return 0;
		}
	}

	/** Use available food first. The suggested quantity is a starting load for one encounter. */
	private static int combatFood(TripPacking packing, RegionalRoute route, List<String> instructions, int suggested)
	{
		instructions.add("Plan for about " + suggested + " pieces of healing food and adjust for your combat setup.");
		var foods = List.of(ItemID.SHARK, ItemID.POTATO_CHEESE, ItemID.MONKFISH, ItemID.TBWT_COOKED_KARAMBWAN,
			ItemID.MANTARAY, ItemID.DARK_CRAB, ItemID.POTATO_TUNA_SWEETCORN);
		// Reserve all carried food before allocating bank withdrawals across the available types.
		int carriedBudget = Math.min(suggested, foods.stream().mapToInt(packing.items::carried).sum());
		int remaining = suggested - carriedBudget;
		for (int food : foods)
		{
			int held = Math.min(carriedBudget, packing.items.carried(food));
			if (held + remaining == 0) break;
			remaining -= packing.take(food, held + remaining, "combat food") - held;
			carriedBudget -= held;
		}
		if (remaining == 0) return 0;
		if (route.hasWarriorsGuildAccess())
		{
			packing.entries.add(new Entry(Action.BUY, ItemID.POTATO_CHEESE, remaining, "combat food",
				"Buy potatoes with cheese from Lidio in the Warriors’ Guild if in stock"));
		}
		else
		{
			instructions.add("Bring " + remaining + " more pieces of suitable healing food.");
		}
		return remaining;
	}

	private static int zogrePack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.ZOG_START: return 5 + combatFood(packing, route, instructions, 8);
			case CheckpointId.ZOG_ENTER: case CheckpointId.ZOG_SKELETON:
				instructions.add("Bring food and prepare to defeat the zombie. A disease cure is helpful in the tomb.");
				return 2;
			case CheckpointId.ZOG_BACKPACK:
				return 2 + remainingSupply(packing, ItemID.ZOGRE_BRENTLE_VAHN_BACKPACK, 1, "ruined backpack", Action.OBTAIN,
					"Pick it up after defeating the zombie by Brentle’s skeleton");
			case CheckpointId.ZOG_PRISM:
				return 1 + questItem(packing, ItemID.KNIFE, "knife", "Buy a knife at a general store or take one from Lumbridge Castle cellar");
			case CheckpointId.ZOG_WIZARD:
				return questItem(packing, ItemID.ZOGRE_DRAGON_TANKARD, "Dragon Inn tankard", "Open Brentle Vahn’s backpack")
					+ questItem(packing, ItemID.ZOGRE_NECROMANTIC_PAGE, "torn page", "Search the broken lectern")
					+ questItem(packing, ItemID.ZOGRE_BLACK_PRISM, "black prism", "Pry open the coffin in the tomb");
			case CheckpointId.ZOG_DRAW:
				return questItem(packing, ItemID.PAPYRUS, "papyrus", "Search Sithik’s drawers")
					+ questItem(packing, ItemID.CHARCOAL, "charcoal", "Search Sithik’s room or buy charcoal in Shilo Village");
			case CheckpointId.ZOG_MUG:
				return questItem(packing, ItemID.ZOGRE_DRAGON_TANKARD, "Dragon Inn tankard", "Open Brentle Vahn’s backpack");
			case CheckpointId.ZOG_SIGN:
				return questItem(packing, ItemID.ZOGRE_SITHIK_PORTRAIT_GOOD, "accurate portrait", "Draw Sithik using papyrus and charcoal");
			case CheckpointId.ZOG_PROOF:
				var progress = route.zogre;
				return (progress.hamShown ? 0 : questItem(packing, ItemID.ZOGRE_HAMBOOK, "H.A.M. book", "Search Sithik’s wardrobe"))
					+ (progress.necroShown ? 0 : questItem(packing, ItemID.ZOGRE_NECROBOOK, "necromancy book", "Search Sithik’s cupboard"))
					+ (progress.tankardShownToWizard ? 0 : remainingSupply(packing, ItemID.ZOGRE_DRAGON_TANKARD, 1,
						"Dragon Inn tankard", Action.OBTAIN, "Open Brentle Vahn’s backpack"))
					+ (progress.portraitShown ? 0 : questItem(packing, ItemID.ZOGRE_SITHIK_PORTRAIT_SIGNED, "signed portrait",
						"Have the Dragon Inn bartender identify the portrait"));
			case CheckpointId.ZOG_TEA:
				return questItem(packing, ItemID.ZOGRE_OGRE_TRANS_POTION, "strange potion", "Ask Zavistic after showing him the evidence");
			case CheckpointId.ZOG_GATE: case CheckpointId.ZOG_FIGHT:
				instructions.add("Bring an ogre bow with compatible brutal arrows, or Crumble Undead at Magic 39 on the standard spellbook.");
				instructions.add("Take food and consider a disease cure. Slash Bash can drain Prayer.");
				return 2 + (stop == LumbridgeTrip.Stop.ZOG_GATE ? questItem(packing, ItemID.ZOGRE_TOMB_ARTEFACT_KEY, "ogre gate key",
					"Ask Grish after questioning transformed Sithik") : 0);
			case CheckpointId.ZOG_RELIC: return 1;
			case CheckpointId.ZOG_FINISH:
				return questItem(packing, ItemID.ZOGRE_ARTIFACTS, "ogre artefact", "Collect the artefact after defeating Slash Bash");
			default: return 0;
		}
	}

	private static int earlyQuestPack(TripPacking packing, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.MIZGOG_BEADS: case CheckpointId.MIZGOG_FINISH:
				var colours = List.of("black bead", "red bead", "white bead", "yellow bead");
				long missing = EarlyQuestProgress.BEADS.stream()
					.filter(id -> packing.items.carried(id) + packing.items.banked(id) == 0).count();
				int budget = (int) missing * EarlyQuestProgress.COINS_PER_BEAD;
				boolean buy = budget > 0 && !packing.items.ironman
					&& (long) packing.items.carried(ItemID.COINS) + packing.items.banked(ItemID.COINS) >= budget;
				if (buy) packing.takeStack(ItemID.COINS, budget, "coins for beads");
				int reserve = 0;
				for (int index = 0; index < EarlyQuestProgress.BEADS.size(); index++)
				{
					reserve += remainingSupply(packing, EarlyQuestProgress.BEADS.get(index), 1, colours.get(index),
						buy ? Action.BUY : Action.OBTAIN, buy ? "Check the current price at the Grand Exchange"
							: "Collect a random drop from the imps south of Falador");
				}
				return reserve;
			case CheckpointId.KNIGHT_PIE:
				return questItemQuantity(packing, ItemID.REDBERRY_PIE, 1, "redberry pie", "Bake a redberry pie at Cooking 10");
			case CheckpointId.KNIGHT_SHOW:
				return questItem(packing, ItemID.KNIGHTS_PORTRAIT, "sword portrait", "Search Sir Vyvin’s cupboard in Falador Castle");
			case CheckpointId.KNIGHT_ORE:
				instructions.add("Bring food if the ice warriors and ice giants can threaten your character.");
				return 1 + takeOneOf(packing, ItemCollections.PICKAXES.getItems(), ItemID.BRONZE_PICKAXE, "usable pickaxe",
					"Collect the bronze pickaxe upstairs in Rimmington or buy a pickaxe", true);
			case CheckpointId.KNIGHT_FORGE:
				return questItem(packing, ItemID.BLURITE_ORE, "blurite ore", "Mine one in the Asgarnian Ice Dungeon")
					+ questItemQuantity(packing, ItemID.IRON_BAR, 2, "iron bars", "Smelt iron ore at Smithing 15 or use the iron bar spawn west of the Graveyard of Shadows");
			case CheckpointId.KNIGHT_FINISH:
				return questItem(packing, ItemID.FALADIAN_SWORD, "Thurgo’s replacement sword", "Ask Thurgo to make the sword");
			case CheckpointId.HETTY_HAND_IN:
				var action = packing.items.ironman ? Action.OBTAIN : Action.BUY;
				return questItem(packing, ItemID.RATS_TAIL, "rat’s tail", "Kill a small rat after speaking to Hetty")
					+ questItem(packing, ItemID.BURNT_MEAT, "burnt meat", "")
					+ remainingSupply(packing, ItemID.EYE_OF_NEWT, 1, "eye of newt", action, "")
					+ remainingSupply(packing, ItemID.ONION, 1, "onion", action, "");
			default: return 0;
		}
	}

	private static int skippyPack(TripPacking packing, LumbridgeTrip.Stop stop)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.SKIP_SOBER:
				return questItem(packing, ItemID.BUCKET_WATER, "bucket of water", "Fill an empty bucket at a sink");
			case CheckpointId.SKIP_NETTLES:
				return takeOneOf(packing, ItemCollections.BELLADONNA_GLOVES.getItems(), ItemID.LEATHER_GLOVES,
					"gloves to pick nettles", "Collect leather gloves near Edgeville bank", true);
			case CheckpointId.SKIP_WATER:
				return questItem(packing, ItemID.NETTLES_PICKED, "nettles", "Pick nettles while wearing gloves")
					+ questItem(packing, ItemID.BOWL_WATER, "bowl of water", "Fill a bowl at a sink");
			case CheckpointId.SKIP_BREW:
				return questItem(packing, ItemID.BOWL_NETTLEWATER, "nettle-water", "Use nettles on a bowl of water");
			case CheckpointId.SKIP_TEA:
				return questItem(packing, ItemID.BOWL_NETTLETEA, "nettle tea", "Brew nettle-water at Cooking 20");
			case CheckpointId.SKIP_MILK:
				return catMilk(packing, false) + questItem(packing, ItemID.CHOCOLATE_DUST,
					"chocolate dust", "Crush chocolate with a pestle and mortar, or use a knife on the bar");
			case CheckpointId.SKIP_CURE:
				return questItem(packing, ItemID.SNAPE_GRASS, "snape grass", "Pick snape grass on the Hobgoblin Peninsula west of the Crafting Guild")
					+ questItem(packing, ItemID.CHOCOLATY_MILK, "chocolatey milk", "Use chocolate dust on a bucket of milk");
			case CheckpointId.SKIP_FINISH:
				return questItem(packing, ItemID.HANGOVER_CURE, "hangover cure", "Mix snape grass into chocolatey milk");
			default: return 0;
		}
	}

	private static int feastRescuePack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, int phase,
		List<String> instructions)
	{
		var supplies = packing.items;
		var ice = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
		switch (stop.ordinal())
		{
			case CheckpointId.RFD_D_RECIPE:
				var ring = List.of(ItemID.RING_OF_CHAROS_UNLOCKED);
				if (equipped(supplies, ring) || takeAvailableOne(packing, ring, "activated ring of charos") > 0) return 0;
				return coinBudget(packing, 200, "Kaylee’s recipe fee", "Pay Kaylee at the Rising Sun Inn");
			case CheckpointId.RFD_D_ALES:
				int missing = 4 - packing.take(ItemID.HUNDRED_DWARF_ASGARNIAN_ALE, 4, "Asgoldian ales");
				return questItemQuantity(packing, ItemID.ASGARNIAN_ALE, missing, "Asgarnian ales",
					"Buy at the Rising Sun Inn or take free ales from the Toad and Chicken")
					+ coinBudget(packing, missing, "coins to make Asgoldian ales", "Use one coin on each ale");
			case CheckpointId.RFD_D_ROHAK:
				return remainingSupply(packing, ItemID.HUNDRED_DWARF_ASGARNIAN_ALE, 4, "Asgoldian ales", Action.OBTAIN,
					"Add a coin to each Asgarnian ale after learning Kaylee’s recipe") + feastRockCakePack(packing);
			case CheckpointId.RFD_D_ORDER: case CheckpointId.RFD_D_PAY:
				return feastRockCakePack(packing);
			case CheckpointId.RFD_D_CAKE:
				return feastRockCakeGloves(packing);
			case CheckpointId.RFD_D_ICE_GLOVES:
				int gloves = equipped(supplies, ice) ? 0 : takeOneOf(packing, ice, ItemID.ICE_GLOVES, "ice gloves",
					"Obtain ice gloves from the Ice Queen beneath White Wolf Mountain", false);
				return gloves + questItem(packing, ItemID.HUNDRED_DWARF_HOT_ROCKCAKE, "hot rock cake", "Collect the cake from Rohak’s table");
			case CheckpointId.RFD_D_ICEFIEND:
				return questItem(packing, ItemID.HUNDRED_DWARF_HOT_ROCKCAKE, "hot rock cake", "Collect the cake from Rohak’s table");
			case CheckpointId.RFD_D_FINISH:
				return questItem(packing, ItemID.HUNDRED_DWARF_COOL_ROCKCAKE, "cooled rock cake", "Cool Rohak’s cake with ice gloves or by killing an icefiend");
			case CheckpointId.RFD_G_INSPECT: case CheckpointId.RFD_G_CHEF: case CheckpointId.RFD_G_CHARCOAL: case CheckpointId.RFD_G_REQUEST:
			case CheckpointId.RFD_G_BREAD: case CheckpointId.RFD_G_ORANGE: case CheckpointId.RFD_G_BAIT: case CheckpointId.RFD_G_SLOP:
				return feastGoblinPack(packing, phase);
			case CheckpointId.RFD_G_FINISH:
				return questItem(packing, ItemID._100GOBLIN_COMPROMISE_MUSH, "slop of compromise", "Have Mudknuckles make the dish");
			case CheckpointId.RFD_P_GEAR:
				return remainingSupply(packing, ItemID.FISHBOWL_EMPTY, 1, "empty fishbowl",
					packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
			case CheckpointId.RFD_P_DIVE:
				instructions.add("Equip your diving gear and keep your total weight under 28 kg.");
				instructions.add("Leave at least six free inventory spaces to collect rocks and kelp.");
				return 6 + divingGear(packing) + (phase < 80 ? feastPirateWire(packing) : 0);
			case CheckpointId.RFD_P_ROCKS:
				int rocks = route.feastRescue.pirateRocksMissing();
				if (rocks > 0)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.HUNDRED_PIRATE_ROCK, rocks, "underwater rocks",
						"Collect the remaining rocks near the mudskipper cave"));
				return rocks;
			case CheckpointId.RFD_P_CAVE:
				return remainingSupply(packing, ItemID.HUNDRED_PIRATE_ROCK, 5, "underwater rocks", Action.OBTAIN,
					"Gather five rocks in the Mogre Camp");
			case CheckpointId.RFD_P_HIDES:
				instructions.add("Bring light combat gear for the mudskippers.");
				return 5;
			case CheckpointId.RFD_P_REPORT:
				return remainingSupply(packing, ItemID.HUNDRED_PIRATE_MUDSKIPPER_HIDE, 5, "mudskipper hides", Action.OBTAIN,
					"Kill mudskippers in the nearby cave");
			case CheckpointId.RFD_P_WIRE: return feastPirateWire(packing);
			case CheckpointId.RFD_P_CRAB:
				instructions.add("Bring light combat gear and leave space for the crab meat.");
				return 1;
			case CheckpointId.RFD_P_RECIPE:
				int recipe = 0;
				Action pirateSupply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
				boolean grindCod = takeAvailableOne(packing, List.of(ItemID.HUNDRED_PIRATE_GROUND_COD), "ground cod") == 0;
				boolean grindKelp = takeAvailableOne(packing, List.of(ItemID.HUNDRED_PIRATE_GROUND_KELP), "ground kelp") == 0;
				boolean grindCrab = takeAvailableOne(packing, List.of(ItemID.HUNDRED_PIRATE_GROUND_GIANT_CRAB_MEAT), "ground crab meat") == 0;
				if (grindCod)
					recipe += remainingSupply(packing, ItemID.RAW_COD, 1, "raw cod", pirateSupply, "");
				if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_PIRATE_BREADCRUMBS), "breadcrumbs") == 0)
					recipe += remainingSupply(packing, ItemID.BREAD, 1, "bread", pirateSupply, "")
						+ remainingSupply(packing, ItemID.KNIFE, 1, "knife", pirateSupply, "");
				if (grindKelp)
					recipe += questItem(packing, ItemID.HUNDRED_PIRATE_KELP, "kelp", "Collect kelp in the Mogre Camp");
				if (grindCrab)
					recipe += takeOneOf(packing, List.of(ItemID.HUNDRED_PIRATE_GIANT_CRAB_MEAT, ItemID.CERT_HUNDRED_PIRATE_GIANT_CRAB_MEAT),
						ItemID.HUNDRED_PIRATE_GIANT_CRAB_MEAT, "raw crab meat", "Kill a crab in the Mogre Camp", false);
				if (grindCod || grindKelp || grindCrab)
					recipe += remainingSupply(packing, ItemID.PESTLE_AND_MORTAR, 1, "pestle and mortar", pirateSupply, "");
				return recipe;
			case CheckpointId.RFD_P_MIX:
				return questItem(packing, ItemID.HUNDRED_PIRATE_GROUND_COD, "ground cod", "Grind the raw cod")
					+ questItem(packing, ItemID.HUNDRED_PIRATE_GROUND_KELP, "ground kelp", "Grind kelp")
					+ questItem(packing, ItemID.HUNDRED_PIRATE_GROUND_GIANT_CRAB_MEAT, "ground crab meat", "Grind the raw crab meat")
					+ questItem(packing, ItemID.HUNDRED_PIRATE_BREADCRUMBS, "breadcrumbs", "Use a knife on bread");
			case CheckpointId.RFD_P_BAKE:
				return questItem(packing, ItemID.HUNDRED_PIRATE_RAW_FISHCAKE, "raw fishcake", "Combine all four prepared fishcake ingredients");
			case CheckpointId.RFD_P_FINISH:
				return questItem(packing, ItemID.HUNDRED_PIRATE_FISHCAKE, "cooked fishcake", "Cook a fishcake on the Lumbridge range");
			case CheckpointId.RFD_L_INSPECT:
			case CheckpointId.RFD_L_TRAILBORN: case CheckpointId.RFD_L_EGG: case CheckpointId.RFD_L_MILK: case CheckpointId.RFD_L_FLOUR:
				return feastQuizItem(packing, ItemID._100GUIDE_EGG, ItemID.EGG, "egg")
					+ feastQuizItem(packing, ItemID._100GUIDE_BUCKET_MILK, ItemID.BUCKET_MILK, "bucket of milk")
					+ feastQuizItem(packing, ItemID._100GUIDE_POT_FLOUR, ItemID.POT_FLOUR, "pot of flour")
					+ feastChestItem(packing, ItemID.CAKE_TIN, "cake tin");
			case CheckpointId.RFD_L_MIX:
				return questItem(packing, ItemID._100GUIDE_EGG, "enchanted egg", "Pass Traiborn’s egg quiz")
					+ questItem(packing, ItemID._100GUIDE_BUCKET_MILK, "enchanted milk", "Pass Traiborn’s milk quiz")
					+ questItem(packing, ItemID._100GUIDE_POT_FLOUR, "enchanted flour", "Pass Traiborn’s flour quiz")
					+ feastChestItem(packing, ItemID.CAKE_TIN, "cake tin");
			case CheckpointId.RFD_L_BAKE:
				return questItem(packing, ItemID._100GUIDE_GUIDECAKE_UNCOOKED, "raw cake of guidance", "Mix the three enchanted ingredients with a cake tin");
			case CheckpointId.RFD_L_FINISH:
				return questItem(packing, ItemID._100GUIDE_GUIDECAKE, "cake of guidance", "Bake the cake on the Lumbridge range");
			case CheckpointId.RFD_E_SPICES: case CheckpointId.RFD_E_TEST:
				instructions.add("Use up to nine plain stews for the full puzzle. Bring fewer if you already know some of the doses.");
				instructions.add("The full trial can use up to six doses per colour. Record each correct dose before testing the next colour.");
				daveSpicePack(packing, FeastRescueProgress.DAVE_MAX_TEST_DOSES);
				int daveReserve = 0;
				if (stop == LumbridgeTrip.Stop.RFD_E_SPICES)
				{
					instructions.add("Bring fish if you’re taking a kitten. Leave space for the missing spice colours.");
					daveReserve = feastHuntingCat(packing, route.feastRescue) + route.feastRescue.missingDaveColours();
				}
				int pubStews = Math.max(0, 9 - supplies.carried(ItemID.STEW) - supplies.banked(ItemID.STEW));
				return daveReserve
					+ questItemQuantity(packing, ItemID.STEW, 9, "plain stews", "Buy from a pub such as the Seers’ Village Forester’s Arms")
					+ coinBudget(packing, pubStews * 20, "coins for pub stews", "The Forester’s Arms charges 20 coins per stew");
			case CheckpointId.RFD_E_APPROVE:
				if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_DAVE_STEW), "prepared spicy stew") > 0) return 0;
				instructions.add("If needed, bring the recorded number of doses of each colour to make the full stew.");
				daveSpicePack(packing, 3);
				return questItem(packing, ItemID.STEW, "plain stew", "Buy a plain stew from a pub or cook one");
			case CheckpointId.RFD_E_FINISH:
				return questItem(packing, ItemID.HUNDRED_DAVE_STEW, "approved spicy stew", "Keep the leftovers after Dave approves the stew in Edgeville");
			case CheckpointId.RFD_S_INSPECT: case CheckpointId.RFD_S_RANTZ: case CheckpointId.RFD_S_COAST:
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe", "Buy an axe from an axe shop", true)
					+ feastSignalChompy(packing, route)
					+ takePickaxe(packing, route.mining)
					+ questItem(packing, ItemID.BALL_OF_WOOL, "ball of wool", "Spin wool or buy a ball of wool from a shop")
					+ takeOneOf(packing, MourningProgress.BELLOWS, ItemID.EMPTY_OGRE_BELLOWS, "ogre bellows",
						"Recover ogre bellows from Rantz’s cave", false)
					+ feastOgreHuntingKit(packing, route, true);
			case CheckpointId.RFD_S_FELL: case CheckpointId.RFD_S_BOAT:
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe", "Buy an axe from an axe shop", true);
			case CheckpointId.RFD_S_CHOMPY:
				return feastSignalChompy(packing, route);
			case CheckpointId.RFD_S_SWAMP:
				return takeOneOf(packing, MourningProgress.BELLOWS, ItemID.EMPTY_OGRE_BELLOWS, "ogre bellows",
					"Recover ogre bellows from the chest in Rantz’s cave", false);
			case CheckpointId.RFD_S_ROCK:
				return takePickaxe(packing, route.mining);
			case CheckpointId.RFD_S_BALLOON:
				return takeOneOf(packing, MourningProgress.BELLOWS.subList(1, MourningProgress.BELLOWS.size()), ItemID.FILLED_OGRE_BELLOW1,
					"filled ogre bellows", "Refill ogre bellows from the swamp bubbles", false)
					+ questItem(packing, ItemID.BALL_OF_WOOL, "ball of wool", "Spin wool at a spinning wheel or buy it from a shop")
					+ questItem(packing, ItemID.BLOATED_TOAD, "bloated toad", "Inflate a toad in the Feldip swamp")
					+ questItem(packing, ItemID.SWAMPROCKS1, "small rock", "Mine the rocks by the Feldip fairy ring");
			case CheckpointId.RFD_S_JUBBLY:
				return feastOgreHuntingKit(packing, route, false);
			case CheckpointId.RFD_S_COOK:
				return questItem(packing, ItemID._100_JUBBLY_MEAT_RAW, "raw jubbly", "Pluck a jubbly carcass near Rantz");
			case CheckpointId.RFD_S_FINISH:
				return questItem(packing, ItemID._100_JUBBLY_MEAT_COOKED, "cooked jubbly", "Roast a raw jubbly on Rantz’s spit");
			case CheckpointId.RFD_A_VANILLA:
				if (!route.finished(QuestHelperQuest.LEGENDS_QUEST)) return legendsJungle(packing);
				return takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "usable axe", "Buy an axe from Bob", true)
					+ takeOneOf(packing, ItemCollections.MACHETE.getItems(), ItemID.MACHETTE, "machete", "Buy a machete in Shilo Village", true);
			case CheckpointId.RFD_A_BRANCH:
				instructions.add("Deposit prohibited weapons and armour before boarding. Obtain a usable axe inside Entrana dungeon.");
				int branches = route.feastRescue.amikBranchesNeeded();
				int missingBranches = branches - packing.take(ItemID.DRAMEN_BRANCH, branches, "saved dramen branches");
				if (missingBranches > 0)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.DRAMEN_BRANCH, missingBranches, "dramen branches",
						"Cut the missing branches before leaving the Entrana dungeon"));
				return 1 + missingBranches;
			case CheckpointId.RFD_A_SHRINE:
				int zanaris = !route.feastRescue.usesZanarisStaff() || equipped(supplies, ItemCollections.FAIRY_STAFF.getItems()) ? 0
					: takeOneOf(packing, ItemCollections.FAIRY_STAFF.getItems(), ItemID.DRAMEN_STAFF, "dramen or lunar staff",
						"Use a knife on a dramen branch at Crafting 31 to recover access to Zanaris", false);
				int shrineBranches = route.feastRescue.amikBranchesNeeded();
				packing.take(ItemID.DRAMEN_BRANCH, shrineBranches, shrineBranches == 2 ? "branches for the staff and cinnamon" : "dramen branch");
				if (zanaris > 0)
					zanaris += questItem(packing, ItemID.KNIFE, "knife", "Buy a knife or collect one from Lumbridge Castle cellar");
				instructions.add("Use the Zanaris bank to prepare combat gear and food before offering the raw chicken.");
				return zanaris + feastDragonShield(packing)
					+ questItem(packing, ItemID.RAW_CHICKEN, "raw chicken", "Kill a chicken at the Lumbridge farm");
			case CheckpointId.RFD_A_EGG:
				instructions.add("Bring a combat setup and food for the Evil Chicken and protect against magic.");
				return 1;
			case CheckpointId.RFD_A_DRAGON:
				instructions.add("Bring a combat setup and food. Equip dragonfire protection before approaching the dragons.");
				return 1 + feastDragonShield(packing);
			case CheckpointId.RFD_A_MILK:
				return catMilk(packing, true) + questItem(packing, ItemID.POT_OF_CREAM, "pot of cream", "Buy cream at the Culinaromancer’s Chest");
			case CheckpointId.RFD_A_CORN:
				return feastCornflour(packing, route)
					+ questItem(packing, ItemID.CHICKENQUEST_MILKY_MIXTURE, "milky mixture", "Use milk on a pot of cream");
			case CheckpointId.RFD_A_POD:
				return questItem(packing, ItemID.CHICKENQUEST_VANILLA_POD, "vanilla pod", "Pick vanilla near the Kharazi pool")
					+ questItem(packing, ItemID.CHICKENQUEST_CORNFLOUR_MILKY_MIXTURE, "cornflour mixture", "Add cornflour to the milk mixture");
			case CheckpointId.RFD_A_MIX_EGG:
				return questItem(packing, ItemID.CHICKENQUEST_EVIL_CHICKEN_EGG, "Evil Chicken’s egg", "Defeat the Evil Chicken and collect its egg")
					+ questItem(packing, ItemID.CHICKENQUEST_BRULEE_MIXTURE, "vanilla brulee", "Add the vanilla pod to the cornflour mixture");
			case CheckpointId.RFD_A_CINNAMON:
				int cinnamon = 0;
				if (takeAvailableOne(packing, List.of(ItemID.CHICKENQUEST_CINAMON), "cinnamon") == 0)
					cinnamon = questItem(packing, ItemID.DRAMEN_BRANCH, "dramen branch", "Cut a dramen branch on Entrana")
						+ questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from a herblore shop");
				return cinnamon + questItem(packing, ItemID.CHICKENQUEST_BRULEE_MIXTURE_EGG, "brulee with egg", "Mix the egg into the vanilla brulee");
			case CheckpointId.RFD_A_FLAMBE:
				int protection = 0;
				if (!equipped(supplies, ice) && takeAvailableOne(packing, ice, "ice gloves") == 0)
				{
					instructions.add("Wear an anti-dragon shield and have enough Hitpoints to survive the flambé if you cannot wear ice gloves.");
					protection = feastDragonShield(packing);
				}
				return protection + questItem(packing, ItemID.CHICKENQUEST_DRAGON_COIN, "dragon token", "Pick up the token dropped by a black dragon in the Evil Chicken’s lair")
					+ questItem(packing, ItemID.CHICKENQUEST_BRULEE_MIXTURE_CINAMON, "uncooked brulee", "Add cinnamon to the brulee");
			case CheckpointId.RFD_A_FINISH:
				return questItem(packing, ItemID.CHICKENQUEST_BRULEE_MIXTURE_SUPREME, "brulee supreme", "Have the fairy dragon finish the brulee");
			case CheckpointId.RFD_M_ATOLL:
				int atoll = 0;
				var amulet = List.of(ItemID.MM_AMULET_OF_MONKEY_SPEAK);
				if (!equipped(supplies, amulet) && takeAvailableOne(packing, amulet, "M’speak amulet") == 0)
				{
					// Take mainland supplies before setting out, even when the first island stop is the crate.
					atoll += questItem(packing, ItemID.BALL_OF_WOOL, "ball of wool", "Spin wool or buy a ball of wool from a general store");
					if (takeAvailableOne(packing, List.of(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING), "unstrung M’speak amulet") == 0)
					{
						takeAvailableOne(packing, List.of(ItemID.MM_MONKEY_AMULET_MOULD), "M’amulet mould");
						if (takeAvailableOne(packing, List.of(ItemID.MM_ENCHANTED_GOLD_BAR), "enchanted gold bar") == 0)
						{
							takeAvailableOne(packing, List.of(ItemID.MM_MONKEY_DENTURES), "monkey dentures");
							atoll += awowogeiGoldBar(packing);
						}
					}
					instructions.add("Bring food, antipoison and an exit teleport to recover the amulet on Ape Atoll.");
				}
				if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_ILM_COOKED_STUFFED_SNAKE), "cooked stuffed snake") == 0)
				{
					packAvailableDisguise(packing, ItemCollections.GREEGREES.getItems(), "monkey greegree");
					int needed = route.feastRescue.missingDisguises();
					int held = packing.take(ItemID.MM_MONKEY_TALISMAN, needed, "monkey talismans");
					// The Monkey Child supplies the first talisman if the player has no disguise or talisman.
					int purchases = needed - (route.feastRescue.needsFirstMonkeyDisguise() ? Math.max(held, 1) : held);
					int nutsPrice = 0;
					if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE), "raw stuffed snake") == 0)
					{
						atoll += awowogeiIngredients(packing, true);
						nutsPrice = route.feastRescue.needsOrdinaryMonkeyNuts()
							&& takeAvailableOne(packing, List.of(ItemID.MM_MONKEY_NUTS), "monkey nuts") == 0 ? 3 : 0;
					}
					atoll += coinBudget(packing, Math.max(0, purchases) * 1_000 + nutsPrice, "coins for Ape Atoll supplies",
						"Bring coins for Tutab’s talismans and Solihib’s nuts as needed");
					if (route.feastRescue.needsZombieDisguise())
						takeAvailableOne(packing, FeastRescueProgress.ZOMBIE_BONES, "zombie monkey bones");
					packAvailableDisguise(packing, FeastRescueProgress.ZOMBIES, "zombie greegree");
				}
				return atoll;
			case CheckpointId.RFD_M_AMULET_PARTS:
				instructions.add("Bring food and antipoison. The island is hostile without a disguise.");
				return (takeAvailableOne(packing, List.of(ItemID.MM_MONKEY_DENTURES), "monkey dentures") == 0
						&& supplies.carried(ItemID.MM_ENCHANTED_GOLD_BAR) + supplies.banked(ItemID.MM_ENCHANTED_GOLD_BAR) == 0 ? 1 : 0)
					+ (takeAvailableOne(packing, List.of(ItemID.MM_MONKEY_AMULET_MOULD), "M’amulet mould") == 0 ? 1 : 0);
			case CheckpointId.RFD_M_ENCHANT:
				instructions.add("Bring food and antipoison for the tunnel. Have Zooknock return the mould with the enchanted bar.");
				return awowogeiGoldBar(packing)
					+ questItem(packing, ItemID.MM_MONKEY_DENTURES, "monkey dentures", "Search the crate in Marim")
					+ questItem(packing, ItemID.MM_MONKEY_AMULET_MOULD, "M’amulet mould", "Search the room below the building in Marim");
			case CheckpointId.RFD_M_FLAME:
				instructions.add("Bring protection for the temple basement. Leave a slot for the amulet if your pack is full.");
				return questItem(packing, ItemID.MM_ENCHANTED_GOLD_BAR, "enchanted gold bar", "Have Zooknock enchant a gold bar")
					+ questItem(packing, ItemID.MM_MONKEY_AMULET_MOULD, "M’amulet mould", "Search the room below the building in Marim");
			case CheckpointId.RFD_M_STRING:
				return questItem(packing, ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING, "unstrung M’speak amulet",
					"Use an enchanted gold bar on a wall of flame under the Temple of Marimbo")
					+ questItem(packing, ItemID.BALL_OF_WOOL, "ball of wool", "Spin wool or buy a ball of wool from a general store");
			case CheckpointId.RFD_M_TALISMAN:
				return 1 + monkeyAmulet(packing); // The replacement talisman needs an inventory slot.
			case CheckpointId.RFD_M_FIRST_DISGUISE:
				instructions.add("Bring food, poison protection and combat equipment for a zombie monkey if you need its bones.");
				return questItem(packing, ItemID.MM_MONKEY_TALISMAN, "monkey talisman", "Ask the Monkey Child for a replacement")
					+ takeOneOf(packing, FeastRescueProgress.ZOMBIE_BONES, ItemID.MM_SMALL_ZOMBIE_MONKEY_BONES,
						"zombie monkey bones", "Defeat a zombie monkey in Ape Atoll Dungeon", false);
			case CheckpointId.RFD_M_KING: case CheckpointId.RFD_M_MONKEYS: case CheckpointId.RFD_M_BANANA_TIP: case CheckpointId.RFD_M_NUTS_TIP:
				int monkey = monkeyDialoguePack(packing);
				if (stop == LumbridgeTrip.Stop.RFD_M_BANANA_TIP)
					monkey += questItem(packing, ItemID.BANANA, "banana", "Pick a banana in the Monkey Child’s garden");
				if (stop == LumbridgeTrip.Stop.RFD_M_NUTS_TIP)
					monkey += questItem(packing, ItemID.MM_MONKEY_NUTS, "monkey nuts", "Buy them from Solihib’s Food Stall");
				return monkey;
			case CheckpointId.RFD_M_DISGUISES:
				int talismans = route.feastRescue.missingDisguises();
				int toBuy = talismans - packing.take(ItemID.MM_MONKEY_TALISMAN, talismans, "monkey talismans");
				int suppliesForDisguises = monkeyDialoguePack(packing);
				if (route.feastRescue.needsGorillaDisguise())
					suppliesForDisguises += takeOneOf(packing, List.of(ItemID.MM_NORMAL_GORILLA_MONKEY_BONES, ItemID.MM_BEARDED_GORILLA_MONKEY_BONES),
						ItemID.MM_NORMAL_GORILLA_MONKEY_BONES, "gorilla bones", "Defeat a monkey guard at the Temple of Marimbo", false);
				if (route.feastRescue.needsNinjaDisguise())
					suppliesForDisguises += takeOneOf(packing, List.of(ItemID.MM_SMALL_NINJA_MONKEY_BONES, ItemID.MM_MEDIUM_NINJA_MONKEY_BONES),
						ItemID.MM_SMALL_NINJA_MONKEY_BONES, "ninja monkey bones", "Defeat a monkey archer in Marim", false);
				if (route.feastRescue.needsZombieDisguise())
					suppliesForDisguises += takeOneOf(packing, FeastRescueProgress.ZOMBIE_BONES, ItemID.MM_SMALL_ZOMBIE_MONKEY_BONES,
						"zombie monkey bones", "Defeat a zombie monkey in Ape Atoll Dungeon", false);
				if (toBuy > 0)
				{
					packing.entries.add(new Entry(Action.BUY, ItemID.MM_MONKEY_TALISMAN, toBuy, "monkey talismans",
						"Buy from Tutab for 1,000 coins each"));
					suppliesForDisguises += toBuy + coinBudget(packing, toBuy * 1_000, "talismans fare",
						"Bring coins for the missing monkey talismans");
				}
				return suppliesForDisguises;
			case CheckpointId.RFD_M_SNAKE:
				instructions.add("Bring food, antipoison and a combat setup suitable for the large snakes.");
				return 1;
			case CheckpointId.RFD_M_BANANA:
				return takeOneOf(packing, FeastRescueProgress.GORILLAS, ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_GORILLA,
					"gorilla greegree", "Take a monkey talisman and gorilla bones to Zooknock", true)
					+ questItem(packing, ItemID.ROPE, "rope", "Buy from a general store");
			case CheckpointId.RFD_M_NUTS:
				instructions.add("Pick up any follower before entering the Ape Atoll Agility course.");
				return takeOneOf(packing, FeastRescueProgress.NINJAS, ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_NINJA_MONKEY,
					"ninja greegree", "Take a monkey talisman and ninja monkey bones to Zooknock", true);
			case CheckpointId.RFD_M_PREP:
				return questItem(packing, ItemID.HUNDRED_ILM_SNAKE_CORPSE, "big snake corpse", "Defeat a big snake in the Crash Island pit")
					+ awowogeiIngredients(packing, false);
			case CheckpointId.RFD_M_COOK:
				return takeOneOf(packing, FeastRescueProgress.ZOMBIES, ItemID.MM_MONKEY_GREEGREE_FOR_SMALL_ZOMBIE_MONKEY,
					"zombie greegree", "Take a monkey talisman and zombie monkey bones to Zooknock", true)
					+ questItem(packing, ItemID.HUNDRED_ILM_CORRECTLY_STUFFED_SNAKE, "raw stuffed snake", "Stuff a big snake corpse with sliced red banana and nut paste");
			case CheckpointId.RFD_M_FINISH:
				instructions.add("Equip the M’speak amulet before using the cooked snake on Awowogei.");
				return monkeyAmulet(packing)
					+ questItem(packing, ItemID.HUNDRED_ILM_COOKED_STUFFED_SNAKE, "cooked stuffed snake", "Cook a stuffed snake on the Ape Atoll cooking rock");
			case CheckpointId.RFD_F_PORTAL: case CheckpointId.RFD_F_AGRITH: case CheckpointId.RFD_F_FLAMBEED: case CheckpointId.RFD_F_KARAMEL:
			case CheckpointId.RFD_F_DESSOURT: case CheckpointId.RFD_F_MOTHER: case CheckpointId.RFD_F_FINISH:
				return feastFinalPack(packing, route, stop, instructions);
			case CheckpointId.RFD_F_LAMP:
				return questItem(packing, ItemID.HUNDRED_REWARDLAMP, "Recipe for Disaster lamp", "Withdraw the lamp if you banked it after defeating the Culinaromancer");
			default: return 0;
		}
	}

	private static int monkeyDialoguePack(TripPacking packing)
	{
		return monkeyAmulet(packing)
			+ takeOneOf(packing, ItemCollections.GREEGREES.getItems(), ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_MONKEY, "monkey greegree",
				"Take monkey bones and a monkey talisman to Zooknock", true);
	}

	private static int awowogeiGoldBar(TripPacking packing)
	{
		return questItem(packing, ItemID.GOLD_BAR, "gold bar",
			"Use a quest reward, smelt gold ore at Smithing 40, or take one from a Keldagrim crafting stall at Thieving 5");
	}

	private static int awowogeiIngredients(TripPacking packing, boolean forCrossing)
	{
		int reserve = 0;
		if (forCrossing)
			takeAvailableOne(packing, List.of(ItemID.HUNDRED_ILM_SNAKE_CORPSE), "big snake corpse");
		if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_ILM_SLICED_RED_BANANA), "sliced red banana") == 0)
		{
			if (!forCrossing)
				reserve += questItem(packing, ItemID.HUNDRED_ILM_RED_BANANA, "red banana", "Collect a red banana while disguised as a gorilla");
			else if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_ILM_RED_BANANA), "red banana") == 0)
			{
				packAvailableDisguise(packing, FeastRescueProgress.GORILLAS, "gorilla greegree");
				reserve += questItem(packing, ItemID.ROPE, "rope", "Buy rope from Ned in Draynor Village");
			}
			reserve += questItem(packing, ItemID.KNIFE, "knife", "Collect a knife in the Lumbridge Castle basement");
		}
		if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUT_PASTE), "Tchiki nut paste") == 0)
		{
			if (!forCrossing)
				reserve += questItem(packing, ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUTS, "Tchiki monkey nuts", "Collect nuts from the Ape Atoll Agility course hole");
			else if (takeAvailableOne(packing, List.of(ItemID.HUNDRED_ILM_TCHIKI_MONKEY_NUTS), "Tchiki monkey nuts") == 0)
				packAvailableDisguise(packing, FeastRescueProgress.NINJAS, "ninja greegree");
			reserve += questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy one from Jatix’s Herblore Shop in Taverley");
		}
		return reserve;
	}

	private static int monkeyAmulet(TripPacking packing)
	{
		var amulet = List.of(ItemID.MM_AMULET_OF_MONKEY_SPEAK);
		return takeOneOf(packing, amulet, ItemID.MM_AMULET_OF_MONKEY_SPEAK,
			"M’speak amulet", "Replace the amulet through the Monkey Madness I process", true);
	}

	private static void packAvailableDisguise(TripPacking packing, List<Integer> forms, String label)
	{
		if (!equipped(packing.items, forms) && packing.entries.stream().noneMatch(entry -> forms.contains(entry.itemId)))
			takeAvailableOne(packing, forms, label);
	}

	private static int feastFinalPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		var fight = stop == LumbridgeTrip.Stop.RFD_F_PORTAL ? route.feastRescue.nextFight() : stop;
		instructions.add("Prayers are disabled in the arena. Restock between fights as needed.");
		if (!route.standardSpellbook && (stop == LumbridgeTrip.Stop.RFD_F_PORTAL || fight == LumbridgeTrip.Stop.RFD_F_FLAMBEED
			|| fight == LumbridgeTrip.Stop.RFD_F_KARAMEL || fight == LumbridgeTrip.Stop.RFD_F_MOTHER))
		{
			instructions.add("Switch to the standard spellbook before relying on elemental spells.");
		}
		int food = combatFood(packing, route, instructions, fight == LumbridgeTrip.Stop.RFD_F_MOTHER ? 10 : 8);
		switch (fight.ordinal())
		{
			case CheckpointId.RFD_F_FLAMBEED:
				var iceGloves = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
				return food + (equipped(packing.items, iceGloves) ? 0 : takeOneOf(packing, iceGloves, ItemID.ICE_GLOVES,
					"ice gloves", "", false));
			case CheckpointId.RFD_F_KARAMEL:
				return food + takeOneOf(packing, ItemCollections.RESTORE_POTIONS.getItems(), ItemID._4DOSESTATRESTORE,
					"restore potion", "", false);
			case CheckpointId.RFD_F_MOTHER:
				instructions.add("Bring runes for the elemental phases you plan to attack. Melee and ranged switches are optional.");
				return food;
			case CheckpointId.RFD_F_FINISH:
				instructions.add("Leave an inventory slot free for the reward lamp.");
				return food + 1;
			default: return food;
		}
	}

	private static int feastHuntingCat(TripPacking packing, FeastRescueProgress progress)
	{
		return progress.huntingCat ? 0 : takeOneOf(packing, ItemCollections.HUNTING_CATS.getItems(), ItemID.KITTENOBJECT,
			"hunting cat or kitten", "Check the bank or ask Gertrude for a replacement kitten", false);
	}

	private static void daveSpicePack(TripPacking packing, int doseBudget)
	{
		var colours = List.of("red spice", "orange spice", "yellow spice", "brown spice");
		for (int colour = 0; colour < colours.size(); colour++)
		{
			var jars = FeastRescueProgress.DAVE_SPICES.get(colour);
			int available = 0;
			// The jar IDs are ordered from one dose to four. Carried jars count before withdrawing extras.
			for (int index = 0; index < jars.size(); index++)
				available += (index + 1) * packing.items.carried(jars.get(index));
			for (int index = jars.size() - 1; index >= 0; index--)
			{
				int id = jars.get(index);
				int doses = index + 1;
				int needed = Math.max(0, doseBudget - available);
				int count = Math.min(packing.items.banked(id), (needed + doses - 1) / doses);
				packing.take(id, packing.items.carried(id) + count, colours.get(colour));
				available += count * doses;
			}
		}
	}

	private static int feastDragonShield(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.ANTIFIRE_SHIELDS.getItems(), ItemID.ANTIDRAGONBREATHSHIELD,
			"dragonfire shield", "Ask Duke Horacio for an anti-dragon shield", true);
	}

	private static int feastCornflour(TripPacking packing, RegionalRoute route)
	{
		if (packing.take(ItemID.CHICKENQUEST_POT_CORNFLOUR, 1, "pot of cornflour") > 0) return 0;
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.CHICKENQUEST_POT_CORNFLOUR, 1, "pot of cornflour",
			"Mill the sweetcorn and collect it with an empty pot"));
		String cornSource = route.finished(QuestHelperQuest.CHILDREN_OF_THE_SUN)
			? "Pick sweetcorn south of Civitas illa Fortis"
			: "Harvest a sweetcorn crop at Farming 20 or unlock Varlamore to pick sweetcorn there";
		return questItem(packing, ItemID.SWEETCORN, "sweetcorn", cornSource)
			+ questItem(packing, ItemID.POT_EMPTY, "empty pot", "Buy a pot from the Culinaromancer’s Chest");
	}

	private static int feastSignalChompy(TripPacking packing, RegionalRoute route)
	{
		int fire = questItem(packing, ItemID.TINDERBOX, "tinderbox", "Buy from a general store")
			+ takeOneOf(packing, ItemCollections.LOGS_FOR_FIRE.getItems(), ItemID.LOGS, "logs for the signal fire",
				"Chop a nearby tree", false);
		if (takeAvailableOne(packing, List.of(ItemID.SPIT_SKEWERED_CHOMPY), "skewered chompy") > 0) return fire;
		int reserve = fire + questItem(packing, ItemID.RAW_CHOMPY, "raw chompy", "Lure and shoot a chompy near Rantz");
		if (packing.take(ItemID.SPIT_IRON, 1, "iron spit") > 0) return reserve;
		if (packing.items.ironman && route.inWeiss())
			return reserve + questItem(packing, ItemID.SPIT_IRON, "iron spit", "Collect the iron spit from the ground in Weiss");
		if (!packing.items.ironman)
			return reserve + questItem(packing, ItemID.SPIT_IRON, "iron spit",
				"Buy an iron spit at the Grand Exchange or smith an iron bar at Smithing 17");
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.SPIT_IRON, 1, "iron spit",
			"Smith an iron bar at an anvil at Smithing 17, or collect the iron spit in Weiss if you have access"));
		return reserve + questItem(packing, ItemID.IRON_BAR, "iron bar", "Smelt iron ore at a furnace")
			+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy a hammer at a general store", true);
	}

	private static int feastOgreHuntingKit(TripPacking packing, RegionalRoute route, boolean axePacked)
	{
		var supplies = packing.items;
		var normalAmmo = List.of(ItemID.OGRE_ARROW, ItemID.ZOGRE_BRUTAL_BRONZE, ItemID.ZOGRE_BRUTAL_IRON,
			ItemID.ZOGRE_BRUTAL_STEEL, ItemID.ZOGRE_BRUTAL_BLACK, ItemID.ZOGRE_BRUTAL_MITHRIL);
		var strongerAmmo = List.of(ItemID.ZOGRE_BRUTAL_ADAMANT, ItemID.ZOGRE_BRUTAL_RUNE);
		var composite = List.of(ItemID.ZOGRE_BOW);
		boolean compositeEquipped = equipped(supplies, composite);
		boolean compositeAvailable = route.finished(QuestHelperQuest.ZOGRE_FLESH_EATERS)
			&& supplies.carried(ItemID.ZOGRE_BOW) + supplies.banked(ItemID.ZOGRE_BOW) > 0;
		boolean normalAmmoAvailable = normalAmmo.stream().anyMatch(id -> supplies.carried(id) + supplies.banked(id) > 0)
			|| equipped(supplies, normalAmmo);
		boolean strongerAmmoAvailable = strongerAmmo.stream().anyMatch(id -> supplies.carried(id) + supplies.banked(id) > 0)
			|| equipped(supplies, strongerAmmo);
		boolean useComposite = compositeEquipped || compositeAvailable && (strongerAmmoAvailable && !normalAmmoAvailable
			|| supplies.carried(ItemID.OGRE_BOW) + supplies.banked(ItemID.OGRE_BOW) == 0
				&& !equipped(supplies, List.of(ItemID.OGRE_BOW)));
		int bow = useComposite ? ItemID.ZOGRE_BOW : ItemID.OGRE_BOW;
		int reserve = takeOneOf(packing, List.of(bow), bow, "ogre bow", "Buy a replacement ogre bow from Rantz", true);
		if (reserve > 0)
		{
			reserve += remainingStackSupply(packing, ItemID.COINS, 600, "replacement bow money", Action.OBTAIN,
				"Bring up to 600 coins for a replacement bow from Rantz");
		}
		var eligibleAmmo = new ArrayList<>(normalAmmo);
		if (useComposite) eligibleAmmo.addAll(strongerAmmo);
		if (equipped(supplies, eligibleAmmo)) return reserve;
		var ammunition = eligibleAmmo.stream().filter(id -> supplies.carried(id) + supplies.banked(id) > 0).findFirst();
		if (ammunition.isPresent())
		{
			packing.takeStack(ammunition.get(), 6, "compatible ogre ammunition");
			return reserve;
		}
		if (supplies.ironman)
		{
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.OGRE_ARROW, 6, "ogre arrows",
				"Fletch achey shafts with feathers and wolfbone tips"));
			return reserve + ogreArrowMaterials(packing, 6, axePacked);
		}
		return reserve + remainingStackSupply(packing, ItemID.OGRE_ARROW, 6, "ogre arrows", Action.BUY,
			"Buy ogre arrows at the Grand Exchange");
	}

	private static int divingGear(TripPacking packing)
	{
		var items = packing.items;
		var medallion = List.of(ItemID.MEDALLION_OF_THE_DEEP);
		if (equipped(items, medallion) || takeAvailableOne(packing, medallion, "medallion of the deep") > 0) return 0;
		return (equipped(items, List.of(ItemID.HUNDRED_PIRATE_DIVING_HELMET)) ? 0
			: questItem(packing, ItemID.HUNDRED_PIRATE_DIVING_HELMET, "fishbowl helmet", "Trade an empty fishbowl to Murphy"))
			+ (equipped(items, List.of(ItemID.HUNDRED_PIRATE_DIVING_BACKPACK)) ? 0
			: questItem(packing, ItemID.HUNDRED_PIRATE_DIVING_BACKPACK, "diving apparatus", "Get the apparatus from Murphy"));
	}

	private static int feastPirateWire(TripPacking packing)
	{
		Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		return remainingSupply(packing, ItemID.BRONZECRAFTWIRE, 3, "bronze wire", supply, "")
			+ remainingSupply(packing, ItemID.NEEDLE, 1, "needle", supply, "");
	}

	private static int feastRockCakePack(TripPacking packing)
	{
		return feastChestItem(packing, ItemID.EGG, "egg")
			+ feastChestItem(packing, ItemID.BUCKET_MILK, "bucket of milk")
			+ feastChestItem(packing, ItemID.POT_FLOUR, "pot of flour")
			+ questItem(packing, ItemID.BOWL_WATER, "bowl of water", "Fill a bowl at a sink")
			+ coinBudget(packing, 100, "Rohak’s cooking fee", "Pay Rohak 100 coins with the ingredients")
			+ feastRockCakeGloves(packing);
	}

	private static int feastRockCakeGloves(TripPacking packing)
	{
		var iceGloves = List.of(ItemID.ICE_GLOVES, ItemID.SMITHING_UNIFORM_GLOVES_ICE);
		// Match the cooling route when ice gloves are available, even if leather gloves are already worn.
		if (equipped(packing.items, iceGloves) || takeAvailableOne(packing, iceGloves, "ice gloves") > 0) return 0;
		return takeOneOf(packing, List.of(ItemID.LEATHER_GLOVES), ItemID.LEATHER_GLOVES,
			"gloves for the rock cake", "Collect leather gloves near Edgeville bank", true);
	}

	private static int feastGoblinPack(TripPacking packing, int phase)
	{
		if (packing.take(ItemID._100GOBLIN_COMPROMISE_MUSH, 1, "slop of compromise") > 0) return 0;
		int reserve = 0;
		if (phase < 15)
		{
			reserve += takeOneOf(packing, List.of(ItemID.CHARCOAL, ItemID.GROUND_CHARCOAL), ItemID.CHARCOAL, "charcoal",
				"Buy charcoal in Keldagrim, Shilo Village or the Tai Bwo Wannai store", false);
		}
		if (packing.take(ItemID._100GOBLIN_SOGGY_BREAD, 1, "soggy bread") == 0)
		{
			reserve += questItem(packing, ItemID.BREAD, "bread", "Buy bread from a baker or bake bread dough")
				+ questItem(packing, ItemID.BUCKET_WATER, "bucket of water", "Fill an empty bucket at a sink");
		}
		if (packing.take(ItemID._100GOBLIN_DYED_ORANGES, 1, "dyed orange slices") == 0)
		{
			reserve += takeOneOf(packing, List.of(ItemID.BLUEDYE, ItemID.GREENDYE, ItemID.PURPLEDYE, ItemID.GOLEM_INK),
				ItemID.PURPLEDYE, "blue, green, purple or black dye", "Pick up purple dye near the spirit tree south of Ardougne", false);
			if (packing.take(ItemID.ORANGE_SLICES, 1, "orange slices") == 0)
			{
				reserve += questItem(packing, ItemID.ORANGE, "orange", "Buy an orange in the Grand Tree")
					+ questItem(packing, ItemID.KNIFE, "knife", "Buy a knife from a general store");
			}
		}
		if (packing.take(ItemID._100GOBLIN_SPICEY_MAGGOTS, 1, "spicy maggots") == 0)
		{
			reserve += takeOneOf(packing, List.of(ItemID.SPICESPOT, ItemID.GNOME_SPICE), ItemID.GNOME_SPICE, "spice",
				"Buy spice at the Culinaromancer’s Chest or gnome spice in the Grand Tree", false)
				+ questItem(packing, ItemID.FISHING_BAIT, "fishing bait", "Buy bait at a fishing shop");
		}
		return reserve;
	}

	private static int feastQuizItem(TripPacking packing, int enchanted, int ingredient, String name)
	{
		return packing.take(enchanted, 1, "enchanted " + name) > 0 ? 0 : feastChestItem(packing, ingredient, name);
	}

	private static int feastChestItem(TripPacking packing, int item, String name)
	{
		// The food shop opens with the banquet and serves both standard and restricted accounts.
		if (packing.items.carried(item) > 0 || packing.items.banked(item) > 0)
		{
			packing.take(item, 1, name);
			return 0;
		}
		packing.entries.add(new Entry(Action.BUY, item, 1, name, "Buy at the Culinaromancer’s Chest in Lumbridge Castle cellar"));
		return 1;
	}

	private static int uzerPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GLM_START: case CheckpointId.GLM_REPAIR:
				instructions.add("Take heat protection for the desert. Apply each piece of soft clay separately.");
				return remainingSupply(packing, ItemID.SOFTCLAY, route.uzer.clayNeeded(), "soft clay", Action.OBTAIN,
					"Wet clay with a container of water, or mine it at the nearby clay rocks wearing a charged bracelet of clay");
			case CheckpointId.GLM_LETTER: case CheckpointId.GLM_IMPLEMENT: case CheckpointId.GLM_NOTES: case CheckpointId.GLM_KEY: case CheckpointId.GLM_MUSHROOM: case CheckpointId.GLM_FEATHER:
			case CheckpointId.STORM_REPLACE: case CheckpointId.STORM_MUSHROOM: case CheckpointId.STORM_IMPLEMENT: case CheckpointId.STORM_MOULD: case CheckpointId.STORM_BOOK: case CheckpointId.STORM_DAVE_BACK:
				return 1;
			case CheckpointId.GLM_READ_LETTER:
				return questItem(packing, ItemID.GOLEM_LETTER, "Elissa’s letter", "Collect the letter west of the golem");
			case CheckpointId.GLM_READ_NOTES:
				return questItem(packing, ItemID.GOLEM_NOTES, "Varmen’s notes", "Search the bookcase in the Exam Centre");
			case CheckpointId.GLM_CABINET:
				return 1 + questItem(packing, ItemID.GOLEM_STATUETTEKEY, "cabinet key", "Pickpocket Curator Haig Halen");
			case CheckpointId.GLM_INSTALL:
				return questItem(packing, ItemID.GOLEM_STATUETTE, "statuette", "Unlock display case 30 in Varrock Museum");
			case CheckpointId.GLM_INK:
				return questItem(packing, ItemID.GOLEM_MUSHROOM, "black mushroom", "Pick it by the Uzer temple")
					+ remainingSupply(packing, ItemID.VIAL_EMPTY, 1, "empty vial", Action.OBTAIN, "Buy one from a herblore supplier")
					+ remainingSupply(packing, ItemID.PESTLE_AND_MORTAR, 1, "pestle and mortar", Action.OBTAIN, "Buy one from a herblore supplier");
			case CheckpointId.GLM_QUILL:
				return questItem(packing, ItemID.GOLEM_INK, "black mushroom ink", "Grind a black mushroom with an empty vial")
					+ questItem(packing, ItemID.GOLEM_PHOENIXFEATHER, "desert phoenix feather", "Steal one from the phoenix north-west of Uzer");
			case CheckpointId.GLM_PROGRAM:
				return questItem(packing, ItemID.GOLEM_PEN, "phoenix quill", "Dip a phoenix feather in black mushroom ink")
					+ remainingSupply(packing, ItemID.PAPYRUS, 1, "papyrus", Action.OBTAIN, "Buy it for 10 coins from Ali Morrisane");
			case CheckpointId.GLM_HEAD: case CheckpointId.STORM_REPROGRAM:
				return questItem(packing, ItemID.GOLEM_GOLEMKEY, "strange implement", "Pick it up inside the north-west corner of the Uzer temple");
			case CheckpointId.GLM_FINISH:
				return questItem(packing, ItemID.GOLEM_PROGRAM, "golem program", "Write the program on papyrus with the phoenix quill");
			case CheckpointId.STORM_START: case CheckpointId.STORM_BADDEN:
				instructions.add("Take heat protection and keep Silverlight for Badden. Father Reen can replace it if lost.");
				return stormSword(packing) + stormDisguise(packing, route.uzer, instructions);
			case CheckpointId.STORM_DYE:
				return takeOneOf(packing, List.of(ItemID.GOLEM_MUSHROOM, ItemID.GOLEM_INK), ItemID.GOLEM_MUSHROOM,
					"black mushroom or ink", "Pick a black mushroom by the Uzer steps", false) + stormSword(packing);
			case CheckpointId.STORM_DAVE:
				instructions.add("Equip dyed Silverlight and three black pieces in different slots before speaking to Evil Dave.");
				return stormSword(packing) + stormDisguise(packing, route.uzer, instructions);
			case CheckpointId.STORM_SIGIL:
				return questItem(packing, ItemID.AGRITH_SIGIL_MOULD, "demonic sigil mould", "Get it from Jennifer")
					+ remainingSupply(packing, ItemID.SILVER_BAR, 1, "silver bar", Action.OBTAIN,
						"Smelt silver ore with Smithing 20, buy a bar from a shop or obtain it as a drop");
			case CheckpointId.STORM_SHOW_BOOK:
				return questItem(packing, ItemID.AGRITH_BOOK, "demonic tome", "Search the Uzer kilns");
			case CheckpointId.STORM_FIRST_RITUAL: case CheckpointId.STORM_SUMMON:
				return questItem(packing, ItemID.AGRITH_SIGIL, "demonic sigil", "Recover another from the ritual or make one using the mould");
			case CheckpointId.STORM_GATHER_SIGILS:
				instructions.add("Keep one sigil for yourself. Each priest still outside needs one, and Evil Dave brings one back.");
				return route.uzer.sigilsToCollect();
			case CheckpointId.STORM_BADDEN_BACK: case CheckpointId.STORM_REEN_BACK:
				return questItemQuantity(packing, ItemID.AGRITH_SIGIL, 2, "demonic sigils", "Keep one and give the other to the priest");
			case CheckpointId.STORM_READY: case CheckpointId.STORM_BOSS:
				instructions.add("Bring healing and combat gear. Land the final hit on Agrith-Naar with dyed Silverlight.");
				return stormSword(packing);
			case CheckpointId.STORM_FINISH:
				instructions.add("Choose the 10,000 XP combat reward in the dialogue. Restore it by unequipping Darklight if interrupted.");
				return 0;
			default:
				return 0;
		}
	}

	private static int stormSword(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.SILVERLIGHT, ItemID.AGRITH_SILVERLIGHT_DYED), ItemID.SILVERLIGHT,
			"Silverlight", "Obtain it from Father Reen in Al Kharid", true);
	}

	private static int stormDisguise(TripPacking packing, UzerProgress progress, List<String> instructions)
	{
		var worn = java.util.EnumSet.noneOf(DisguiseSlot.class);
		int reserve = 0;
		var equipment = packing.items.equipment;
		for (var slot : DisguiseSlot.values())
			if (equipment.stream().anyMatch(item -> slot.items.contains(item.itemId))) worn.add(slot);
		for (var slot : DisguiseSlot.values())
		{
			if (worn.size() >= 3) return reserve;
			var usable = slot.items.stream().filter(progress::canWearDisguise).collect(java.util.stream.Collectors.toList());
			if (!worn.contains(slot) && takeAvailableOne(packing, usable, "black clothing for " + slot.name().toLowerCase(java.util.Locale.ROOT)) > 0)
				worn.add(slot);
		}
		for (var slot : List.of(DisguiseSlot.HEAD, DisguiseSlot.BODY, DisguiseSlot.LEGS))
		{
			if (worn.size() >= 3) break;
			if (!worn.add(slot)) continue;
			int id = slot.items.get(0);
			String source = slot == DisguiseSlot.HEAD ? "Buy from Betty’s Magic Emporium in Port Sarim"
				: "Buy priest robes from Thessalia in Varrock";
			packing.entries.add(new Entry(Action.OBTAIN, id, 1, slot == DisguiseSlot.HEAD ? "black wizard hat"
				: slot == DisguiseSlot.BODY ? "priest gown top" : "priest gown bottom", source));
			reserve++;
		}
		instructions.add("Check defence or skill requirements before equipping armour for the disguise.");
		return reserve;
	}

	private static int witchHousePack(TripPacking packing, WitchHouseProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.WH_START: case CheckpointId.WH_ENTER: case CheckpointId.WH_MAGNET: case CheckpointId.WH_MOUSE:
				int reserve = 0;
				if (stop == LumbridgeTrip.Stop.WH_ENTER)
					reserve += questItem(packing, ItemID.WITCHES_DOORKEY, "door key", "Look under the pot north of the front door");
				if (progress.phase < 3)
				{
					reserve += remainingSupply(packing, ItemID.CHEESE, 1, "cheese", Action.OBTAIN,
						"Take cheese from Aggie’s house in Draynor Village or buy it from a food shop");
					if (stop != LumbridgeTrip.Stop.WH_MOUSE && !equipped(packing.items, List.of(ItemID.LEATHER_GLOVES)))
						reserve += remainingSupply(packing, ItemID.LEATHER_GLOVES, 1, "leather gloves", Action.OBTAIN,
							"Search the witch’s basement boxes or bring leather gloves to wear through the gate");
					if (stop == LumbridgeTrip.Stop.WH_MOUSE)
						reserve += questItem(packing, ItemID.MAGNET, "magnet", "Search the basement cupboard");
					instructions.add("A spare piece of cheese lets you retry if the mouse disappears.");
				}
				return reserve + (stop == LumbridgeTrip.Stop.WH_MAGNET ? 1 : 0);
			case CheckpointId.WH_KEY: case CheckpointId.WH_DIARY: case CheckpointId.WH_FOUNTAIN: case CheckpointId.WH_BALL:
				return 1;
			case CheckpointId.WH_SHED:
				return questItem(packing, ItemID.WITCHES_SHEDKEY, "shed key", "Search the garden fountain again if the key was lost");
			case CheckpointId.WH_EXPERIMENT:
				instructions.add("Bring food and enough combat supplies for all four forms without leaving the shed.");
				return 1;
			case CheckpointId.WH_FINISH:
				return questItem(packing, ItemID.BALL, "the boy’s ball", "Collect it from the shed after defeating the experiment");
			default:
				return 0;
		}
	}

	private static int desertTwoPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		var expedition = DesertTwoProgress.expedition(stop);
		switch (stop.ordinal())
		{
			case CheckpointId.DT2_START:
				instructions.add("Take waterskins or other desert heat protection for vault visits.");
				return 0;
			case CheckpointId.DT2_BALANDO: case CheckpointId.DT2_WINCH: case CheckpointId.DT2_BANIKAN: case CheckpointId.DT2_GUARDIAN:
				instructions.add("Bring melee gear, healing and a pickaxe. Keep the pickaxe in your inventory during the guardian fight.");
				return takePickaxe(packing, route.mining, "Take a bronze pickaxe from the Digsite cavern crate")
					+ desertTwoRunes(packing, route.desertTwo.remainingTotems());
			case CheckpointId.DT2_PICKAXE: return 1;
			case CheckpointId.DT2_MINE: return takePickaxe(packing, route.mining, "Take a bronze pickaxe from the Digsite cavern crate");
			case CheckpointId.DT2_GOLEM: case CheckpointId.DT2_BLOOD: case CheckpointId.DT2_SHADOW: case CheckpointId.DT2_SMOKE: case CheckpointId.DT2_ICE:
				return desertTwoRunes(packing, route.desertTwo.remainingTotems());
			case CheckpointId.DT2_CELLS: return 1;
			case CheckpointId.DT2_IMBUE: return questItem(packing, ItemID.DT2_UNCHARGED_CELL, "uncharged golem cells", "Search the crate by the golem");
			case CheckpointId.DT2_CHARGE: return questItem(packing, ItemID.DT2_CHARGED_CELL, "charged golem cells", "Imbue the cells at the war-room altar");
			case CheckpointId.DT2_V_NOTE: return 2;
			case CheckpointId.DT2_V_DRINK: return questItem(packing, ItemID.DT2_KASONDE_POTION, "strange potion", "Search Kasonde’s desk in Kourend Castle");
			case CheckpointId.DT2_V_BOAT: case CheckpointId.DT2_V_DEFEND: case CheckpointId.DT2_V_DEFEND_HERB:
				instructions.add("Bring healing and stamina supplies. Use freezes if available to hold back the infected during the defence encounters.");
				return stop == LumbridgeTrip.Stop.DT2_V_BOAT ? 0 : 2;
			case CheckpointId.DT2_V_BOSS: case CheckpointId.DT2_V_FIGHT_K:
				instructions.add("Bring melee gear, healing and prayer restoration. Use the fight guide for mechanics.");
				return 1;
			case CheckpointId.DT2_V_KEY: case CheckpointId.DT2_V_MEDALLION: case CheckpointId.DT2_L_MEDALLION: case CheckpointId.DT2_D_MEDALLION: case CheckpointId.DT2_W_MEDALLION: return 1;
			case CheckpointId.DT2_L_BOSS:
				instructions.add("Bring ranged gear and prayer restoration. Prepare extra casts of a shadow spell for the Leviathan.");
				return 1 + desertTwoRunes(packing, List.of(LumbridgeTrip.Stop.DT2_SHADOW));
			case CheckpointId.DT2_D_WEISS: case CheckpointId.DT2_D_PRISON: case CheckpointId.DT2_D_FIREWORK: case CheckpointId.DT2_D_JHALLAN:
				instructions.add("Bring healing and prayer restoration for Jhallan. The prison supplies its own escape tools.");
				return 2;
			case CheckpointId.DT2_D_BOSS:
				instructions.add("Use melee gear and leave space for the poison ingredients. Retrieve any missing pestle and mortar from the asylum.");
				return 4;
			case CheckpointId.DT2_W_BOSS:
				instructions.add("Bring a magic setup, prayer restoration and healing for the Whisperer.");
				return 1;
			case CheckpointId.DT2_V_RETURN: case CheckpointId.DT2_L_RETURN: case CheckpointId.DT2_D_RETURN: case CheckpointId.DT2_W_RETURN:
				return questItem(packing, DesertTwoProgress.MEDALLIONS.get(expedition.ordinal()), "expedition medallion",
					"Take the medallion from the branch’s reward chest or remains");
			case CheckpointId.DT2_AMBUSH: case CheckpointId.DT2_STRANGER:
				instructions.add("Prepare healing and combat gear for the Mysterious Figure and keep an emergency teleport ready.");
				return 0;
			case CheckpointId.DT2_WIGHTS:
				instructions.add("Bring equipment for two combat styles, food and prayer restoration. Leaving resets the gauntlet.");
				return 0;
			case CheckpointId.DT2_FINISH:
				instructions.add("Allow space for the three lamps and the Ring of Shadows.");
				return 4;
			case CheckpointId.DT2_LAMPS:
				instructions.add("Spend each lamp on an eligible combat skill. The planner reads the actual XP after you select a skill.");
				return 0;
			default:
				if (expedition == DesertTwoProgress.Expedition.LEVIATHAN)
				{
					var masks = new java.util.ArrayList<>(ItemCollections.SLAYER_HELMETS.getItems());
					masks.add(ItemID.SLAYER_FACEMASK);
					masks.add(ItemID.GASMASK);
					instructions.add("Bring supplies for the Scar and leave space for items collected in each puzzle chamber.");
					int shadowRunes = stop == LumbridgeTrip.Stop.DT2_L_TEMPLE
						? desertTwoRunes(packing, List.of(LumbridgeTrip.Stop.DT2_SHADOW)) : 0;
					return 4 + shadowRunes + takeOneOf(packing, masks, ItemID.SLAYER_FACEMASK, "facemask or Slayer helmet",
						"Buy a facemask from a Slayer master or bring the gas mask from Plague City", true);
				}
				if (expedition == DesertTwoProgress.Expedition.WHISPERER)
				{
					instructions.add("Leave space for Lassar’s keys, schematics and devices. Collect the very long rope from Prescott.");
					return 4 + takeOneOf(packing, List.of(ItemID.FD_RING_VISIBILITY), ItemID.FD_RING_VISIBILITY, "ring of visibility",
						"Reclaim the ring from Rasolo after Desert Treasure I", true);
				}
				return 0;
		}
	}

	private static int desertTwoRunes(TripPacking packing, List<LumbridgeTrip.Stop> spells)
	{
		int reserve = runeSupply(packing, ItemID.DEATHRUNE, 2 * spells.size(), "death runes")
			+ runeSupply(packing, ItemID.CHAOSRUNE, 4 * spells.size(), "chaos runes");
		int air = 0;
		if (spells.contains(LumbridgeTrip.Stop.DT2_BLOOD)) reserve += runeSupply(packing, ItemID.BLOODRUNE, 2, "blood runes");
		if (spells.contains(LumbridgeTrip.Stop.DT2_SHADOW))
		{
			air++;
			reserve += runeSupply(packing, ItemID.SOULRUNE, 2, "soul runes");
		}
		if (spells.contains(LumbridgeTrip.Stop.DT2_SMOKE))
		{
			air += 2;
			if (!equipped(packing.items, ItemCollections.FIRE_STAFF.getItems()))
				reserve += runeSupply(packing, ItemID.FIRERUNE, 2, "fire runes");
		}
		if (spells.contains(LumbridgeTrip.Stop.DT2_ICE) && !equipped(packing.items, ItemCollections.WATER_STAFF.getItems()))
			reserve += runeSupply(packing, ItemID.WATERRUNE, 4, "water runes");
		if (air > 0 && !equipped(packing.items, ItemCollections.AIR_STAFF.getItems()))
			reserve += runeSupply(packing, ItemID.AIRRUNE, air, "air runes");
		return reserve;
	}

	private static int enakhraPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		var progress = route.enakhra;
		if (!progress.inside())
			instructions.add("Take waterskins or other heat protection for the trip to the quarry.");
		switch (stop.ordinal())
		{
			case CheckpointId.EL_START: case CheckpointId.EL_BASE_STONE: case CheckpointId.EL_BODY_STONE:
				return enakhraSandstone(packing, route, stop == LumbridgeTrip.Stop.EL_BODY_STONE ? 20 : 32, instructions);
			case CheckpointId.EL_BASE_CARVE:
				return enakhraChisel(packing) + questItem(packing, ItemID.ENAKH_SANDSTONE_HUGE_BASE_LEGS,
					"32 kg combined sandstone", "Collect the combined block from Lazim");
			case CheckpointId.EL_BODY_CARVE:
				return enakhraChisel(packing) + questItem(packing, ItemID.ENAKH_SANDSTONE_HUGE_BODY,
					"20 kg combined sandstone", "Collect the combined block from Lazim");
			case CheckpointId.EL_BASE_PLACE:
				return questItem(packing, ItemID.ENAKH_SANDSTONE_CRAFTED_BASE_LEGS, "sandstone base", "Chisel the combined block");
			case CheckpointId.EL_BODY_PLACE:
				return questItem(packing, ItemID.ENAKH_SANDSTONE_CRAFTED_BODY, "sandstone body", "Chisel the combined block");
			case CheckpointId.EL_SHAPE: case CheckpointId.EL_LIMBS: case CheckpointId.EL_TRIM:
				return enakhraChisel(packing) + (stop == LumbridgeTrip.Stop.EL_LIMBS ? 4 : 0);
			case CheckpointId.EL_GRANITE: case CheckpointId.EL_HEAD:
				return enakhraChisel(packing) + enakhraGranite(packing, route, progress.statueGraniteNeeded());
			case CheckpointId.EL_HANDOVER: case CheckpointId.EL_ENTER:
				return enakhraTemplePack(packing, route, progress.remaining(), instructions);
			case CheckpointId.EL_RECOVER_HEAD:
			case CheckpointId.EL_SIGIL_M: case CheckpointId.EL_SIGIL_Z: case CheckpointId.EL_SIGIL_K: case CheckpointId.EL_SIGIL_R:
			case CheckpointId.EL_RUBBLE:
				return 1;
			case CheckpointId.EL_REPAIR:
				return questItem(packing, ItemID.ENAKH_SANDSTONE_MEDIUM, "5 kg sandstone", "Take a block from the rubble by the wall");
			case CheckpointId.EL_PROTECT:
				instructions.add("Restore Prayer before speaking if you cannot keep Protect from Melee active for about five seconds.");
				return 0;
			default:
				return enakhraTemplePack(packing, route, List.of(stop), instructions);
		}
	}

	private static int enakhraSandstone(TripPacking packing, RegionalRoute route, int target, List<String> instructions)
	{
		int heldWeight = 0;
		for (int id : List.of(ItemID.ENAKH_SANDSTONE_LARGE, ItemID.ENAKH_SANDSTONE_MEDIUM,
			ItemID.ENAKH_SANDSTONE_SMALL, ItemID.ENAKH_SANDSTONE_TINY))
		{
			int kilos = EnakhraProgress.SANDSTONE.get(id);
			int wanted = Math.max(0, (target - heldWeight + kilos - 1) / kilos);
			heldWeight += kilos * packing.take(id, wanted, kilos + " kg sandstone block");
		}
		int reserve = enakhraChisel(packing);
		if (heldWeight < target)
		{
			boolean mine = route.enakhra.canMine(35) || packing.items.ironman;
			packing.entries.add(new Entry(mine ? Action.OBTAIN : Action.BUY, ItemID.ENAKH_SANDSTONE_MEDIUM, 1,
				"up to " + (target - heldWeight) + " kg additional sandstone", ""));
			if (mine) reserve += takePickaxe(packing, route.mining, "");
			// The weight per mining action varies. Leave space for a batch instead of assuming a fixed stack.
			reserve += Math.min(8, target - heldWeight);
		}
		instructions.add("Lazim accepts separate deliveries. Chisel oversized blocks if needed and check his outstanding weight before gathering more.");
		return reserve;
	}

	private static int enakhraGranite(TripPacking packing, RegionalRoute route, int quantity)
	{
		boolean mine = packing.items.ironman || route.enakhra.canMine(45);
		int missing = remainingSupply(packing, ItemID.ENAKH_GRANITE_MEDIUM, quantity, "5 kg granite block",
			mine ? Action.OBTAIN : Action.BUY, "");
		return missing + (missing > 0 && mine ? takePickaxe(packing, route.mining, "") : 0);
	}

	private static int enakhraChisel(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "", false);
	}

	private static int enakhraTemplePack(TripPacking packing, RegionalRoute route, List<LumbridgeTrip.Stop> remaining,
		List<String> instructions)
	{
		int reserve = 0;
		Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		if (remaining.stream().anyMatch(stop -> stop == LumbridgeTrip.Stop.EL_LIMBS || stop == LumbridgeTrip.Stop.EL_CAMEL
			|| stop == LumbridgeTrip.Stop.EL_TRIM))
			reserve += enakhraChisel(packing);
		if (remaining.contains(LumbridgeTrip.Stop.EL_HANDOVER))
			reserve += takeOneOf(packing, EnakhraProgress.STATUE_HEADS, ItemID.ENAKH_STATUE_HEAD_LAZIM,
				"chosen stone head", "Chisel a 5 kg granite block into the head you chose", false);
		if (remaining.contains(LumbridgeTrip.Stop.EL_MOULD))
			reserve += remainingSupply(packing, ItemID.SOFTCLAY, 1, "soft clay", supply, "");
		if (remaining.contains(LumbridgeTrip.Stop.EL_CAMEL)
			&& packing.items.carried(ItemID.ENAKH_STONE_HEAD_AKTHANAKOS) + packing.items.banked(ItemID.ENAKH_STONE_HEAD_AKTHANAKOS) == 0)
			reserve += enakhraGranite(packing, route, 1);
		if (remaining.contains(LumbridgeTrip.Stop.EL_FOOD))
			reserve += takeOneOf(packing, EnakhrasLament.PENTYN_FOOD, ItemID.BREAD, "whole food for Pentyn", "", false);
		if (remaining.contains(LumbridgeTrip.Stop.EL_LOG)) reserve += enakhraLog(packing, ItemID.LOGS, "regular log");
		if (remaining.contains(LumbridgeTrip.Stop.EL_OAK)) reserve += enakhraLog(packing, ItemID.OAK_LOGS, "oak log");
		if (remaining.contains(LumbridgeTrip.Stop.EL_WILLOW)) reserve += enakhraLog(packing, ItemID.WILLOW_LOGS, "willow log");
		if (remaining.contains(LumbridgeTrip.Stop.EL_MAPLE)) reserve += enakhraLog(packing, ItemID.MAPLE_LOGS, "maple log");
		if (remaining.contains(LumbridgeTrip.Stop.EL_COAL))
			reserve += remainingSupply(packing, ItemID.COAL, 1, "coal", supply, "");
		if (remaining.contains(LumbridgeTrip.Stop.EL_CANDLE))
		{
			boolean lit = packing.items.carried(ItemID.LIT_CANDLE) + packing.items.banked(ItemID.LIT_CANDLE) > 0;
			reserve += remainingSupply(packing, lit ? ItemID.LIT_CANDLE : ItemID.UNLIT_CANDLE, 1, "ordinary candle",
				supply, "");
			if (!lit) reserve += remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", supply, "");
		}
		int fire = remaining.contains(LumbridgeTrip.Stop.EL_FIRE) ? 1 : 0;
		int wind = remaining.contains(LumbridgeTrip.Stop.EL_AIR) ? 1 : 0;
		int crumble = remaining.contains(LumbridgeTrip.Stop.EL_BONEGUARD) ? 5 : 0;
		if (fire + wind + crumble > 0)
		{
			reserve += remainingStackSupply(packing, ItemID.CHAOSRUNE, fire + wind + crumble, "chaos runes", supply, "");
			if (!equipped(packing.items, ItemCollections.AIR_STAFF.getItems()))
				reserve += remainingStackSupply(packing, ItemID.AIRRUNE, 3 * fire + 2 * wind + 2 * crumble, "air runes", supply, "");
			if (fire > 0 && !equipped(packing.items, ItemCollections.FIRE_STAFF.getItems()))
				reserve += remainingStackSupply(packing, ItemID.FIRERUNE, 4 * fire, "fire runes", supply, "");
			if (crumble > 0 && !equipped(packing.items, ItemCollections.EARTH_STAFF.getItems()))
				reserve += remainingStackSupply(packing, ItemID.EARTHRUNE, 2 * crumble, "earth runes", supply, "");
			instructions.add("Switch to the standard spellbook before the temple spell puzzles. Bring extra Crumble Undead runes if your spells often splash.");
		}
		if (remaining.contains(LumbridgeTrip.Stop.EL_LIMBS) || remaining.stream().anyMatch(step ->
			step == LumbridgeTrip.Stop.EL_SIGIL_M || step == LumbridgeTrip.Stop.EL_SIGIL_K
				|| step == LumbridgeTrip.Stop.EL_SIGIL_R || step == LumbridgeTrip.Stop.EL_SIGIL_Z))
			reserve += 8;
		return reserve;
	}

	private static int enakhraLog(TripPacking packing, int id, String name)
	{
		return remainingSupply(packing, id, 1, name, packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int gardenDeathPack(TripPacking packing, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.GD_START: case CheckpointId.GD_FIRST_IN: case CheckpointId.GD_SHRINE_IN: case CheckpointId.GD_MORRA_IN:
				instructions.add("Bring food or poison protection if you need it when crossing lizardman territory.");
				return 2;
			case CheckpointId.GD_JOURNAL:
				return remainingSupply(packing, ItemID.TGOD_JOURNAL, 1, "Kasonde’s journal", Action.OBTAIN, "Search the tent at the campsite");
			case CheckpointId.GD_SECATEURS: case CheckpointId.GD_VINES_CUT:
				if (stop == LumbridgeTrip.Stop.GD_SECATEURS)
					instructions.add("If underground, climb out before travelling. The secateurs are in the camping equipment next to the tent.");
				return takeOneOf(packing, GardenDeathProgress.SECATEURS, ItemID.SECATEURS, "ordinary or magic secateurs",
					"Search the camping equipment south-east of Mount Quidamortem", true);
			case CheckpointId.GD_MOLCH_BOAT: case CheckpointId.GD_MOLCH_IN:
				return takeOneOf(packing, GardenDeathProgress.SECATEURS, ItemID.SECATEURS, "ordinary or magic secateurs",
					"Search the camping equipment south-east of Mount Quidamortem", true)
					+ gardenTranslations(packing);
			case CheckpointId.GD_FIRST_TABLET:
				return 2;
			case CheckpointId.GD_MOLCH_TABLET: case CheckpointId.GD_SHRINE_TABLET: case CheckpointId.GD_MORRA_TABLET: case CheckpointId.GD_VINES_SEARCH:
				return 1;
			case CheckpointId.GD_FIRST_TRANSLATE: case CheckpointId.GD_MOLCH_TRANSLATE: case CheckpointId.GD_SHRINE_TRANSLATE: case CheckpointId.GD_MORRA_TRANSLATE:
				instructions.add("Use the translation interface and read the tablet after the required words are recognised.");
				return gardenTranslations(packing);
			case CheckpointId.GD_NOTE:
				return remainingSupply(packing, ItemID.TGOD_TABLET_4, 1, "final stone tablet", Action.OBTAIN, "Search the southern stone table in Morra")
					+ (packing.items.carried(ItemID.TGOD_FINAL_NOTE) == 0 ? 1 : 0);
			case CheckpointId.GD_FINISH:
				return remainingSupply(packing, ItemID.TGOD_FINAL_NOTE, 1, "warning note", Action.OBTAIN, "Reread the final stone tablet in Morra");
			default:
				return 0;
		}
	}

	private static int gardenTranslations(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.TGOD_TRANSLATIONS, 1, "word translations", Action.OBTAIN,
			"Read a recovered stone tablet and collect the translation notes");
	}

	private static int barrowsPack(TripPacking packing, BarrowsProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		switch (stop.ordinal())
		{
			case CheckpointId.HFS_START: case CheckpointId.HFS_DHAROK: case CheckpointId.HFS_AHRIM: case CheckpointId.HFS_KARIL:
			case CheckpointId.HFS_GUTHAN: case CheckpointId.HFS_TORAG: case CheckpointId.HFS_VERAC: case CheckpointId.HFS_TUNNEL:
				instructions.add("Bring combat gear, healing and prayer restoration for the brothers. Leave six slots open before looting.");
				return questItem(packing, ItemID.SPADE, "spade", "Buy a spade from a general store before digging at Barrows") + 6;
			case CheckpointId.HFS_LAST:
				instructions.add("Open the chest to summon the last brother if needed. Defeat him before searching the chest.");
				return 6;
			case CheckpointId.HFS_LOOT:
				instructions.add("Keep six slots free. The strange icon is lost if the chest cannot place it in your pack.");
				return 6;
			case CheckpointId.HFS_FINISH:
				return (progress.phase >= 6 ? 0 : remainingSupply(packing, ItemID.BARROWS_ICON, 1, "strange icon", Action.OBTAIN,
					"Defeat all six brothers in the same run and loot the central chest")) + 2;
			case CheckpointId.HFS_LAMP:
				return remainingSupply(packing, ItemID.HFS_REWARD_LAMP, 1, "dusty lamp", Action.OBTAIN, "Ask the Strange Old Man for the lamp");
			case CheckpointId.HFS_MAP:
				return remainingSupply(packing, ItemID.BARROWS_MAP, 1, "crypt map", Action.OBTAIN, "Ask the Strange Old Man for the crypt map");
			default:
				return 0;
		}
	}

	private static int secretsPack(TripPacking packing, SecretsNorthProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		Snapshot items = packing.items;
		switch (stop.ordinal())
		{
			case CheckpointId.NORTH_BAR:
				instructions.add("Pack weapon, armour, healing and prayer restoration for Evelot before starting the trail.");
				return coinBudget(packing, 100, "coins for the barman", "Bring 100 coins for the information") + 5;
			case CheckpointId.NORTH_EVELOT:
				instructions.add("Bring healing and prayer restoration. Evelot’s special attack disables protection prayers and drains Prayer.");
				return 5;
			case CheckpointId.NORTH_VALVE_WEST: case CheckpointId.NORTH_VALVE_BRIDGE: case CheckpointId.NORTH_VALVE_EAST: case CheckpointId.NORTH_VALVE_ZOO: case CheckpointId.NORTH_VALVE_MONASTERY:
				instructions.add("Leave the sewers if needed, then set the valve in the indicated direction. Reading the game’s response confirms its position.");
				return 0;
			case CheckpointId.NORTH_CLAUS: case CheckpointId.NORTH_LOCK:
				return takeOneOf(packing, SecretsNorthProgress.LOCK_TOOLS, ItemID.LOCKPICK, "lockpick or hair clip",
					"", false);
			case CheckpointId.NORTH_READ: case CheckpointId.NORTH_RAFT_RETURN: case CheckpointId.NORTH_SCROLL:
				return progress.phase >= 52 ? 0 : remainingSupply(packing, ItemID.SOTN_CREST_SKETCH, 1, "dusty scroll",
					Action.OBTAIN, "Pick the lock on the chest in the Carnillean Mansion’s hidden passage");
			case CheckpointId.NORTH_DESCEND: case CheckpointId.NORTH_PRISON: case CheckpointId.NORTH_ASSASSIN:
				instructions.add("Bring combat gear, food, prayer restoration and poison protection. Draw the assassin into smoke before attacking.");
				return takeOneOf(packing, ItemCollections.ANTIPOISONS.getItems(), ItemID._1DOSEANTIPOISON, "antipoison", "", true) + 6;
			case CheckpointId.NORTH_HANDLE: case CheckpointId.NORTH_ICY_CHEST: case CheckpointId.NORTH_WEST_CHEST: case CheckpointId.NORTH_PILLAR: case CheckpointId.NORTH_KEY_REPLACE:
				return 1;
			case CheckpointId.NORTH_TINDERBOX:
				packing.entries.add(new Entry(Action.OBTAIN, ItemID.TINDERBOX, 1, "tinderbox", "Search the crate in the centre room"));
				return 1;
			case CheckpointId.NORTH_BRAZIERS:
				return items.carried(ItemID.TINDERBOX) > 0 ? 0 : 1;
			case CheckpointId.NORTH_LEVER:
				return remainingSupply(packing, ItemID.SOTN_GHORROCK_LEVER, 1, "lever handle", Action.OBTAIN,
					"Search the weapon barrel south of the centre room");
			case CheckpointId.NORTH_JEWEL:
				return remainingSupply(packing, ItemID.SOTN_GHORROCK_SHARD_2, 1, "west chest shard", Action.OBTAIN, "Open the west chest")
					+ remainingSupply(packing, ItemID.SOTN_GHORROCK_SHARD_1, 1, "pillar shard", Action.OBTAIN, "Inspect the south-west pillar after pulling the lever");
			case CheckpointId.NORTH_KEY:
				return remainingSupply(packing, ItemID.SOTN_GHORROCK_JEWEL, 1, "ancient jewel", Action.OBTAIN, "Combine the two jewel shards")
					+ remainingSupply(packing, ItemID.SOTN_GHORROCK_ICY_CHEST, 1, "icy chest", Action.OBTAIN, "Open the north chest in the centre room");
			case CheckpointId.NORTH_SOUTH:
				return remainingSupply(packing, ItemID.SOTN_GHORROCK_KEY, 1, "icy key", Action.OBTAIN, "Recheck the north chest for a replacement key");
			case CheckpointId.NORTH_CREVICE: case CheckpointId.NORTH_CREATURE:
				instructions.add("Bring a ranged setup, food, prayer restoration and stamina. A magic switch can help during the melee form.");
				instructions.add("Use cover for the shockwave. Smite or enchanted sapphire bolts can help drain the shield if available.");
				return 10;
			default:
				return 0;
		}
	}

	private static int weissPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		Snapshot items = packing.items;
		switch (stop.ordinal())
		{
			case CheckpointId.WEISS_START: case CheckpointId.WEISS_MY_ARM:
				if (route.weiss.insideStronghold()) return 0;
				return takeOneOf(packing, ItemCollections.CLIMBING_BOOTS.getItems(), ItemID.DEATH_CLIMBINGBOOTS,
					"climbing boots", "", true);
			case CheckpointId.WEISS_SAIL:
				instructions.add("Bring a pickaxe and rope if handy.");
				return 0;
			case CheckpointId.WEISS_WRECK:
				if (!route.weiss.hasPickaxe)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.BRONZE_PICKAXE, 1, "bronze pickaxe", "Search the wreck at the Weiss landing"));
				if (!route.weiss.hasRope)
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.ROPE, 1, "rope", "Search the wreck at the Weiss landing"));
				return (route.weiss.hasPickaxe ? 0 : 1) + (route.weiss.hasRope ? 0 : 1);
			case CheckpointId.WEISS_MINE_ATTEMPT: case CheckpointId.WEISS_CLEAR:
				return takePickaxe(packing, route.mining, "Search the wreck at the Weiss landing for a bronze pickaxe");
			case CheckpointId.WEISS_CLIMB:
				instructions.add("Bring healing for failed rockslide climbs. If boosting, save the dose until you reach the obstacle.");
				return remainingSupply(packing, ItemID.ROPE, 1, "rope", Action.OBTAIN, "Search the wreck at the Weiss landing") + 3;
			case CheckpointId.WEISS_LEDGE: case CheckpointId.WEISS_SNEAK: case CheckpointId.WEISS_STONES:
				instructions.add("Follow the embedded guide for the individual obstacles. Bring healing if needed.");
				return 3;
			case CheckpointId.WEISS_WISE: case CheckpointId.WEISS_BUILD_COFFIN:
				return remainingSupply(packing, ItemID.PLANK_MAHOGANY, 5, "mahogany planks", items.ironman ? Action.OBTAIN : Action.BUY, "")
					+ remainingSupply(packing, ItemID.CLOTH, 1, "bolt of cloth", Action.BUY, "")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "", true)
					+ takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "", true);
			case CheckpointId.WEISS_POTION:
				return remainingSupply(packing, ItemID.CADAVABERRIES, 1, "cadava berries", items.ironman ? Action.OBTAIN : Action.BUY, "");
			case CheckpointId.WEISS_WISE_POTION:
				return remainingSupply(packing, ItemID.MY2ARM_POTION, 1, "reduced cadava potion", Action.OBTAIN,
					"Give a cadava berry to the Apothecary and ask for the Making Friends with My Arm potion");
			case CheckpointId.WEISS_COFFIN:
				weissCombat(instructions);
				return 7;
			case CheckpointId.WEISS_CAVE_RETURN:
				if (route.weiss.phase >= 140) return 0;
				// The coffin can be withdrawn before the crossing if it was previously banked.
			case CheckpointId.WEISS_DELIVERY:
				weissCombat(instructions);
				return remainingSupply(packing, ItemID.MY2ARM_COFFIN, 1, "Old Man’s coffin", Action.OBTAIN,
					"Collect the coffin in the Wise Old Man’s house") + 6;
			case CheckpointId.WEISS_PRISON: case CheckpointId.WEISS_MUSHROOM: case CheckpointId.WEISS_SNOWFLAKE: case CheckpointId.WEISS_DONT_KNOW: case CheckpointId.WEISS_FIGHT_MOTHER:
				weissCombat(instructions);
				return 6;
			case CheckpointId.WEISS_FILL:
				return items.carried(ItemID.BUCKET_EMPTY) > 0 ? 0 : 1;
			case CheckpointId.WEISS_EXTINGUISH:
				return remainingSupply(packing, ItemID.BUCKET_WATER, 1, "bucket of water", Action.OBTAIN,
					"Take a bucket from the throne room pile and fill it at the adjacent barrel");
			case CheckpointId.WEISS_DUNG:
				return items.carried(ItemID.BUCKET_EMPTY) + items.carried(ItemID.BUCKET_WATER) > 0 ? 0 : 1;
			case CheckpointId.WEISS_DUNG_HAND:
				return route.weiss.phase >= 190 ? 1 : remainingSupply(packing, ItemID.MY2ARM_GOATPOO, 1, "bucket of goat dung",
					Action.OBTAIN, "Use an empty bucket on the goat dung in the north-east building");
			case CheckpointId.WEISS_NOTES:
				return remainingSupply(packing, ItemID.MY2ARM_BOOK, 1, "Weiss fire notes", Action.OBTAIN, "Ask Snowflake for a copy of the fire notes");
			default:
				return 0;
		}
	}

	private static void weissCombat(List<String> instructions)
	{
		instructions.add("Prepare melee or ranged equipment, healing and prayer restoration before entering the prison.");
	}

	private static int coldWarPack(TripPacking packing, ColdWarProgress progress, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		Snapshot items = packing.items;
		switch (stop.ordinal())
		{
			case CheckpointId.COLD_START: case CheckpointId.COLD_TELEPORT: case CheckpointId.COLD_BUILD:
				return questItemQuantity(packing, ItemID.PLANK_OAK, 10, "oak planks", "Take oak logs to a sawmill with 250 coins per plank")
					+ remainingStackSupply(packing, ItemID.NAILS, 10, "steel nails", items.ironman ? Action.OBTAIN : Action.BUY,
						items.ironman ? "Buy from a sawmill operator or smith a steel bar into 15 nails at Smithing 34" : "Buy on the Grand Exchange")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy one at a general store", true)
					+ questItem(packing, ItemID.SPADE, "spade", "Buy one at a general store");
			case CheckpointId.COLD_CAMOUFLAGE:
				return questItem(packing, ItemID.SPADE, "spade", "Buy one at a general store");
			case CheckpointId.COLD_WATCH:
				instructions.add("Watch the three gestures in order. The guide can highlight the current greeting from the character’s live quest state.");
				return 0;
			case CheckpointId.COLD_CLOCKWORK: case CheckpointId.COLD_SUIT:
				instructions.add(items.ironman
					? "Use your own crafting table 3 or 4, or an accessible group member’s table if you’re a Group Ironman."
					: "Use your own crafting table 3 or 4, or visit another player’s equipped workshop.");
				instructions.add("From an empty workshop, the table upgrades use four oak planks, three molten glass, a hammer and a saw. A new workshop costs 10,000 coins.");
				int mechanism = stop == LumbridgeTrip.Stop.COLD_CLOCKWORK
					? questItem(packing, ItemID.STEEL_BAR, "steel bar", "Smelt iron ore and two coal at Smithing 30")
					: questItem(packing, ItemID.POH_CLOCKWORK_MECHANISM, "clockwork", "Craft a steel bar at crafting table 2 or better");
				return mechanism + questItem(packing, ItemID.WOODPLANK, "regular plank", "Pick up a regular plank at Port Khazard")
					+ questItem(packing, ItemID.SILK, "silk", "Buy silk from the Al Kharid silk trader or steal it in Ardougne at Thieving 20");
			case CheckpointId.COLD_ZOO_TRAVEL: case CheckpointId.COLD_PHRASE:
				return coldSuit(packing, progress) + (equipped(items, List.of(ItemID.RING_OF_CHAROS_UNLOCKED)) ? 0
					: takeOneOf(packing, List.of(ItemID.RING_OF_CHAROS_UNLOCKED, ItemID.RAW_COD), ItemID.RAW_COD,
						"ring of charos(a) or raw cod", items.ironman
							? "Catch raw cod at Fishing 23 with a big net in Catherby, or use an activated ring of charos"
							: "Buy raw cod on the Grand Exchange or use an activated ring of charos", false));
			case CheckpointId.COLD_SHOW_SUIT: case CheckpointId.COLD_RUINS: case CheckpointId.COLD_ZOO: case CheckpointId.COLD_SHEEP: case CheckpointId.COLD_TELL_SHEEP: case CheckpointId.COLD_OUTPOST:
				return coldSuit(packing, progress);
			case CheckpointId.COLD_COWBELL:
				return 1;
			case CheckpointId.COLD_LARRY_ICE: case CheckpointId.COLD_KGP:
				return coldSuit(packing, progress) + coldTrade(packing)
					+ coldReports(packing, 2) + coldBandMaterials(packing);
			case CheckpointId.COLD_TRADE:
				return coldSuit(packing, progress) + coldTrade(packing)
					+ (items.carried(ItemID.PENG_ID) == 0 ? 1 : 0) + (items.carried(ItemID.PENG_REPORT_3) == 0 ? 1 : 0);
			case CheckpointId.COLD_PAPERS: case CheckpointId.COLD_DEBRIEF:
				return coldSuit(packing, progress) + coldIdentification(packing) + coldReports(packing, 3);
			case CheckpointId.COLD_COURSE:
				instructions.add("Bring food to recover from agility failures. Use the embedded guide for the individual obstacles.");
				return coldSuit(packing, progress) + 3;
			case CheckpointId.COLD_BONGOS:
				return coldBandMaterials(packing);
			case CheckpointId.COLD_BARDS: case CheckpointId.COLD_INSTRUMENTS:
				return coldSuit(packing, progress) + coldIdentification(packing)
					+ remainingSupply(packing, ItemID.PENG_COWBELL, 1, "cowbell", Action.OBTAIN, "Steal one from a dairy cow")
					+ (stop == LumbridgeTrip.Stop.COLD_BARDS ? coldBandMaterials(packing)
						: remainingSupply(packing, ItemID.PENG_BONGOS, 1, "penguin bongos", Action.OBTAIN, "Use a mahogany plank on leather outside the disguise"));
			case CheckpointId.COLD_CONTROLS: case CheckpointId.COLD_WAR_ROOM:
				instructions.add("Pack food and suitable combat gear before entering the war room. Keep both hand slots and your cape slot clear until captured.");
				return coldSuit(packing, progress) + 5;
			case CheckpointId.COLD_ICELORDS:
				instructions.add("Bring gear and food for up to three level-51 Icelords. Each kill during the quest grants 40 Attack XP.");
				return 5;
			default:
				return 0;
		}
	}

	private static int coldSuit(TripPacking packing, ColdWarProgress progress)
	{
		return progress.disguised ? 0 : takeOneOf(packing, ColdWarProgress.SUITS, ItemID.PENG_SUIT_UNWOUND,
			"clockwork suit", "Use a clockwork, silk and a regular plank at crafting table 3 or 4", true);
	}

	private static int coldTrade(TripPacking packing)
	{
		return remainingStackSupply(packing, ItemID.SWAMP_TAR, 1, "swamp tar", Action.OBTAIN, "Collect swamp tar in Lumbridge Swamp")
			+ remainingStackSupply(packing, ItemID.FEATHER, 5, "ordinary feathers", Action.OBTAIN, "Buy from a fishing shop or collect from chickens");
	}

	private static int coldIdentification(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.PENG_ID, 1, "KGP ID", Action.OBTAIN, "Exchange a swamp tar and five feathers with Noodle");
	}

	private static int coldReports(TripPacking packing, int count)
	{
		return remainingSupply(packing, ColdWarProgress.REPORTS.get(0), 1, "zoo mission report", Action.OBTAIN, "Speak to the zoo penguin")
			+ remainingSupply(packing, ColdWarProgress.REPORTS.get(1), 1, "Lumbridge mission report", Action.OBTAIN, "Speak to the sheep-penguins")
			+ (count < 3 ? 0 : remainingSupply(packing, ColdWarProgress.REPORTS.get(2), 1, "false mission report", Action.OBTAIN, "Trade with Noodle and check your inventory for both documents"));
	}

	private static int coldBandMaterials(TripPacking packing)
	{
		if (packing.take(ItemID.PENG_BONGOS, 1, "penguin bongos") > 0) return 0;
		return questItem(packing, ItemID.PLANK_MAHOGANY, "mahogany plank", "Cut mahogany at Woodcutting 50 and pay a sawmill 1,500 coins, or use an eligible reward source")
			+ questItem(packing, ItemID.LEATHER, "leather", "Tan an ordinary cowhide");
	}

	private static int swanSongPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		Snapshot items = packing.items;
		SwanSongProgress progress = route.swan;
		switch (stop.ordinal())
		{
			case CheckpointId.SWAN_START:
				instructions.add("Walking and fairy ring AKQ avoid the optional boat fare. If taking Kathy’s boat before starting, bring 50 coins or wear a ring of charos(a).");
				return 0;
			case CheckpointId.SWAN_RUNES:
				return swanRunes(packing, ItemID.MISTRUNE, 10, "mist runes")
					+ swanRunes(packing, ItemID.LAVARUNE, 10, "lava runes")
					+ swanRunes(packing, ItemID.BLOODRUNE, 5, "blood runes");
			case CheckpointId.SWAN_MEET: case CheckpointId.SWAN_AMBUSH:
				instructions.add("Bring combat gear and food for eight level-79 sea trolls. Keep any ordinary bones you can spare room for.");
				int missingBars = remainingSupply(packing, ItemID.IRON_BAR, progress.walls, "iron bars",
					items.ironman ? Action.OBTAIN : Action.BUY, "");
				return 4 + missingBars + (progress.fireboxLoaded ? 0
					: takeOneOf(packing, SwanSongProgress.LOGS, ItemID.LOGS, "logs", "", false));
			case CheckpointId.SWAN_FIREBOX:
				return (progress.fireboxLoaded ? 0 : takeOneOf(packing, SwanSongProgress.LOGS, ItemID.LOGS, "logs", "", false))
					+ remainingSupply(packing, ItemID.TINDERBOX, 1, "tinderbox", Action.OBTAIN, "");
			case CheckpointId.SWAN_PRESS:
				int sheets = packing.take(ItemID.IRON_SHEET, progress.walls, "iron sheets");
				return remainingSupply(packing, ItemID.IRON_BAR, progress.walls - sheets, "iron bars",
					items.ironman ? Action.OBTAIN : Action.BUY, "");
			case CheckpointId.SWAN_WALL:
				return remainingSupply(packing, ItemID.IRON_SHEET, progress.walls, "iron sheets", Action.OBTAIN, "Flatten iron bars at the heated Piscatoris press")
					+ takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
						"Show Franklin the iron sheets and ask for a hammer", true);
			case CheckpointId.SWAN_ARNOLD:
				return items.carried(ItemID.NET) == 0 ? 1 : 0;
			case CheckpointId.SWAN_FISH:
				int cooked = packing.take(ItemID.SWAN_MONKFISH, progress.fish, "cooked fresh monkfish");
				int raw = packing.take(ItemID.SWAN_RAW_MONKFISH, progress.fish - cooked, "raw fresh monkfish");
				instructions.add("Bring food and combat gear for the fishing trolls. If boosting to Fishing 62, bring enough doses to resume fishing between fights.");
				return remainingSupply(packing, ItemID.NET, 1, "small fishing net", Action.OBTAIN,
					"Ask Arnold for a small fishing net") + progress.fish - cooked - raw + 3;
			case CheckpointId.SWAN_COOK:
				int alreadyCooked = packing.take(ItemID.SWAN_MONKFISH, progress.fish, "cooked fresh monkfish");
				return remainingSupply(packing, ItemID.SWAN_RAW_MONKFISH, progress.fish - alreadyCooked, "raw fresh monkfish", Action.OBTAIN,
					"Net fresh monkfish in the north-west of the colony. Catch extra if you have room for potential burns.");
			case CheckpointId.SWAN_FEED:
				return remainingSupply(packing, ItemID.SWAN_MONKFISH, progress.fish, "cooked fresh monkfish", Action.OBTAIN,
					"Catch and cook the remaining fresh monkfish inside Piscatoris");
			case CheckpointId.SWAN_MORTIFER:
				instructions.add("Leave Saradomin equipment and items at the bank before approaching Malignius.");
				return remainingSupply(packing, ItemID.BONES, progress.bones, "ordinary bones",
					items.ironman ? Action.OBTAIN : Action.BUY, "") + (items.carried(ItemID.BROWN_APRON) == 0 ? 1 : 0);
			case CheckpointId.SWAN_APRON:
				instructions.add("Leave Saradomin equipment and items at the bank before approaching Malignius.");
				return 1;
			case CheckpointId.SWAN_CRAFTER: case CheckpointId.SWAN_POTTERY:
				int apron = takeOneOf(packing, List.of(ItemID.BROWN_APRON), ItemID.BROWN_APRON, "brown apron",
					"Ask Malignius Mortifer for a brown apron", true);
				return apron + swanPottery(packing);
			case CheckpointId.SWAN_SEAL:
				return questItem(packing, ItemID.POT_EMPTY, "empty pot", "Buy an empty pot or make one at a pottery wheel and oven")
					+ questItem(packing, ItemID.POTLID, "fired pot lid", "Make and fire a soft-clay lid at the Crafting Guild");
			case CheckpointId.SWAN_SEEDS: case CheckpointId.SWAN_REPLACE_SEEDS:
				instructions.add("Bank Saradomin items. Pack for the Queen before speaking to Malignius because the hand-in teleports you to Piscatoris.");
				return remainingSupply(packing, SwanSongProgress.AIRTIGHT_POT, 1, "airtight pot", Action.OBTAIN, "Use a fired pot lid on an empty pot") + 7;
			case CheckpointId.SWAN_ARMY:
				return remainingSupply(packing, ItemID.SWAN_ARMY, 1, "bone seeds", Action.OBTAIN, "Give another airtight pot to Malignius for replacement seeds");
			case CheckpointId.SWAN_READY: case CheckpointId.SWAN_QUEEN:
				instructions.add("Bring melee or ranged gear, food and prayer restoration. The Queen uses Magic and Melee and can drain Prayer.");
				return 7;
			case CheckpointId.SWAN_FINISH:
				return items.carried(ItemID.COINS) == 0 ? 1 : 0;
			default:
				return 0;
		}
	}

	private static int swanRunes(TripPacking packing, int itemId, int quantity, String name)
	{
		return remainingStackSupply(packing, itemId, quantity, name, packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int swanPottery(TripPacking packing)
	{
		if (packing.take(SwanSongProgress.AIRTIGHT_POT, 1, "airtight pot") > 0) return 0;
		int pot = packing.take(ItemID.POT_EMPTY, 1, "empty pot");
		int lid = packing.take(ItemID.POTLID, 1, "fired pot lid");
		if (pot == 0) pot = packing.take(ItemID.POT_UNFIRED, 1, "unfired pot");
		if (lid == 0) lid = packing.take(ItemID.POTLID_UNFIRED, 1, "unfired pot lid");
		int clay = 2 - pot - lid;
		return remainingSupply(packing, ItemID.SOFTCLAY, clay, "soft clay", packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int myArmPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		Snapshot items = packing.items;
		int coins = stop == LumbridgeTrip.Stop.ARM_BARNABY || stop == LumbridgeTrip.Stop.ARM_RETURN ? 0
			: route.karamjaFerryFare(stop);
		int reserve = 0;
		switch (stop.ordinal())
		{
			case CheckpointId.ARM_MACHETE: case CheckpointId.ARM_FAVOUR:
				if (!equipped(items, MyArmProgress.MACHETES) && takeAvailableOne(packing, MyArmProgress.MACHETES, "machete") == 0)
				{
					reserve += questItem(packing, ItemID.MACHETTE, "machete", "Buy from Jiminua’s Jungle Store");
					coins += 60;
				}
				if (stop == LumbridgeTrip.Stop.ARM_FAVOUR)
				{
					reserve += 4;
					instructions.add("Earn " + Math.max(0, 60 - route.myArm.favour) + " more percentage points of favour. Bring antipoison and food as needed.");
				}
				break;
			case CheckpointId.ARM_BOOTS: case CheckpointId.ARM_START: case CheckpointId.ARM_LUMP: case CheckpointId.ARM_ROC_PREP:
				var boots = ItemCollections.CLIMBING_BOOTS.getItems();
				if (!equipped(items, boots) && takeAvailableOne(packing, boots, "climbing boots") == 0)
				{
					reserve += questItem(packing, ItemID.DEATH_CLIMBINGBOOTS, "climbing boots", "Buy from Tenzing");
					coins += 12;
				}
				if (stop == LumbridgeTrip.Stop.ARM_LUMP)
					reserve += questItem(packing, ItemID.BUCKET_EMPTY, "empty bucket", "Take the bucket from the nearby hut on Death Plateau") + 1;
				if (stop == LumbridgeTrip.Stop.ARM_ROC_PREP)
				{
					// Larry's stocked prices total 69 coins for a rake, dibber, spade and cure.
					int rake = myArmTool(packing, ItemID.RAKE, "rake");
					int dibber = myArmTool(packing, ItemID.DIBBER, "seed dibber");
					int spade = myArmTool(packing, ItemID.SPADE, "spade");
					int cure = takeAvailableOne(packing, MyArmProgress.CROP_CARE, "plant cure or compost") == 0
						? myArmTool(packing, ItemID.PLANT_CURE, "plant cure") : 0;
					reserve += rake + dibber + spade + cure;
					coins += (rake + dibber) * 7 + spade * 3 + cure * 52;
					reserve += questItem(packing, ItemID.MYARM_HARDYTUBERS, "hardy gout tubers", "Speak to Murcaily in Tai Bwo Wannai");
					instructions.add("Bring usable combat gear and food for both Rocs.");
					instructions.add("Keep plant cure available if relying on compost. The crop can become diseased during the scene.");
				}
				break;
			case CheckpointId.ARM_LUMP_HAND:
				reserve = questItem(packing, ItemID.MYARM_LUMP, "goutweedy lump", "Use an empty bucket on the Death Plateau cooking pot");
				break;
			case CheckpointId.ARM_ROOF: case CheckpointId.ARM_MANUAL_REPLACE: case CheckpointId.ARM_SAUCE: case CheckpointId.ARM_TUBERS: case CheckpointId.ARM_TUBERS_REPLACE:
				reserve++;
				break;
			case CheckpointId.ARM_MANUAL:
				reserve = questItem(packing, ItemID.MYARM_BOOK, "farming manual", "Ask My Arm on the roof for another copy");
				break;
			case CheckpointId.ARM_DUNG_DESERT: case CheckpointId.ARM_DUNG_CAMEL:
				int outstanding = Math.max(0, route.myArm.dung - items.carried(ItemID.FEUD_CAMEL_POOH_BUCKET)
					- items.banked(ItemID.FEUD_CAMEL_POOH_BUCKET));
				reserve += questItemQuantity(packing, ItemID.BUCKET_EMPTY, outstanding, "empty buckets", "Buy buckets at a general store");
				reserve += questItem(packing, ItemID.SPADE, "spade", "Buy a spade from a farming shop or withdraw a stored one");
				if (stop == LumbridgeTrip.Stop.ARM_DUNG_DESERT)
					reserve += questItem(packing, ItemID.SUPERHOT_KEBAB_SAUCE, "red-hot sauce", "Ask Ali the Kebab Seller in Pollnivneach");
				else if (!equipped(items, List.of(ItemID.CAMULET)))
					reserve += questItem(packing, ItemID.CAMULET, "Camulet", "Equip the Camulet to speak to Al the Camel");
				break;
			case CheckpointId.ARM_DUNG_PATCH:
				reserve = questItemQuantity(packing, ItemID.FEUD_CAMEL_POOH_BUCKET, route.myArm.dung, "buckets of Ugthanki dung",
					"Gather the remaining dung in Pollnivneach or from Al the Camel");
				reserve += questItem(packing, ItemID.SPADE, "spade", "Buy a spade or retrieve a stored one before treating the patch");
				break;
			case CheckpointId.ARM_COMPOST_PATCH:
				reserve = questItemQuantity(packing, ItemID.BUCKET_SUPERCOMPOST, route.myArm.compost, "buckets of supercompost",
					"For each bucket still needed, combine a bucket of regular compost with three saltpetre. "
						+ "Buy regular compost from a farm shop and dig saltpetre with a spade south of Hosidius. "
						+ "Choose Supercompost when prompted. A compost bin is another source.");
				reserve += questItem(packing, ItemID.SPADE, "spade", "Buy a spade or retrieve a stored one before treating the patch");
				break;
			case CheckpointId.ARM_RAKE:
				if (items.carried(ItemID.RAKE_HANDLE) > 0 || items.banked(ItemID.RAKE_HANDLE) > 0)
				{
					packing.take(ItemID.RAKE_HANDLE, 1, "rake handle");
					if (packing.take(ItemID.RAKE_HEAD, 1, "rake head") == 0) reserve++;
					instructions.add("Pick up the detached rake head and combine both pieces before handing the rake back.");
				}
				else
				{
					reserve = myArmTool(packing, ItemID.RAKE, "rake");
					coins += reserve * 7;
				}
				break;
			case CheckpointId.ARM_PLANT:
				reserve = questItem(packing, ItemID.MYARM_HARDYTUBERS, "hardy gout tubers", "Ask Murcaily for more tubers");
				break;
			case CheckpointId.ARM_DIBBER:
				reserve = myArmTool(packing, ItemID.DIBBER, "seed dibber");
				coins += reserve * 7;
				break;
			case CheckpointId.ARM_CARE:
				if (takeAvailableOne(packing, MyArmProgress.CROP_CARE, "plant cure or compost") == 0)
				{
					reserve = myArmTool(packing, ItemID.PLANT_CURE, "plant cure");
					coins += reserve * 52;
				}
				instructions.add("Apply supercompost or ultracompost before growth, or use plant cure if the crop becomes diseased.");
				break;
			case CheckpointId.ARM_BABY: case CheckpointId.ARM_GIANT:
				instructions.add("Bring food and usable combat gear. Both Rocs are weak to air spells.");
				break;
			case CheckpointId.ARM_SPADE:
				reserve = myArmTool(packing, ItemID.SPADE, "spade");
				coins += reserve * 3;
				instructions.add("If Larry is away, climb down the ladder and return to the roof.");
				break;
			default:
				break;
		}
		if (stop == LumbridgeTrip.Stop.ARM_SAUCE || stop == LumbridgeTrip.Stop.ARM_DUNG_DESERT)
			reserve += ancientDesertApproach(packing, route, stop);
		return reserve + coinBudget(packing, coins, "trip coins", "Bring coins for the required purchases or public ferry");
	}

	private static int myArmTool(TripPacking packing, int id, String tool)
	{
		return questItem(packing, id, tool, "Withdraw it from the tool leprechaun or buy it from Larry on the roof");
	}

	private static int generalsShadowPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		int ferry = route.karamjaFerryFare(stop);
		int bribe = stop == LumbridgeTrip.Stop.GSH_SEER && !route.generalsShadow.paid ? 40 : 0;
		boolean crossDesertPass = stop == LumbridgeTrip.Stop.GSH_SHANTAY && route.needsDesertPass(stop);
		boolean buyPass = crossDesertPass && desertPassMissing(packing);
		int reserve = coinBudget(packing, ferry + bribe + (buyPass ? 5 : 0), "trip coins",
			"Bring the coins needed for the ferry, bribe or Shantay pass shown for this stop");
		if (crossDesertPass) reserve += desertWater(packing, 4) + (buyPass ? 1 : 0);
		switch (stop.ordinal())
		{
			case CheckpointId.GSH_SEER:
				if (bribe == 0) instructions.add("Ask for a replacement note. Check your bank first if it has not been observed.");
				return reserve + 1;
			case CheckpointId.GSH_CAVE: case CheckpointId.GSH_CRACK: case CheckpointId.GSH_BOUNCER:
				if (stop != LumbridgeTrip.Stop.GSH_BOUNCER)
					reserve += questItem(packing, ItemID.SHADOW_MAJ_SEVERED_LEG_INV, "severed leg", "Ask Khazard for another");
				instructions.add("Bring combat gear and food. Prayer is disabled in Bouncer’s lair. Ranged or Magic can use the south-east safespot.");
				instructions.add("Keep valuable items in your inventory or equipment during the encounter.");
				return reserve;
			default:
				break;
		}
		reserve += ghostSpeechPack(packing, true);
		for (int i = 0; i < GhostlyRobesProgress.ROBES.size(); i++)
		{
			int id = GhostlyRobesProgress.ROBES.get(i);
			if (!equipped(packing.items, List.of(id)))
				reserve += questItem(packing, id, GhostlyRobesProgress.ROBE_NAMES.get(i), "Collect the set during Curse of the Empty Lord or reclaim from Valdez");
		}
		instructions.add("Wear all six ghostly robe pieces, a visibility ring and a Ghostspeak amulet when speaking to Khazard or a scout.");
		if (stop == LumbridgeTrip.Stop.GSH_NOTE && !route.generalsShadow.noteDelivered)
			reserve += questItem(packing, ItemID.SHADOW_MAJ_SEERS_NOTE, "Sin Seer’s note", "Ask the Sin Seer in Seers’ Village");
		if (stop == LumbridgeTrip.Stop.GSH_REPORT || stop == LumbridgeTrip.Stop.GSH_LEG) reserve++;
		return reserve;
	}

	private static int ghostlyRobesPack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		boolean entrana = stop == LumbridgeTrip.Stop.CURSE_SAIL || stop == LumbridgeTrip.Stop.CURSE_LENNISSA_ENTRANA;
		int reserve = ghostSpeechPack(packing, entrana);
		instructions.add("Equip the visibility ring and Ghostspeak item before talking to a ghost.");
		if (stop == LumbridgeTrip.Stop.CURSE_SAIL)
			instructions.add(packing.items.bankAccess
				? "Bank the ghostly robe top and any other prohibited gear before boarding."
				: "Leave the ghostly robe top and other prohibited gear off the boat. Reclaim discarded robe pieces from Valdez later.");
		if (stop == LumbridgeTrip.Stop.CURSE_RENNARD_DESERT) reserve += ancientDesertApproach(packing, route, stop);
		if (stop == LumbridgeTrip.Stop.CURSE_KHARRIM_MAZE)
		{
			reserve += questItem(packing, ItemID.KNIFE, "knife", "Bring a knife to slash the Lava Maze webs");
			instructions.add("A usable slash weapon is an alternative to the knife.");
		}
		if (stop == LumbridgeTrip.Stop.CURSE_RECLAIM)
		{
			for (int i = 0; i < GhostlyRobesProgress.ROBES.size(); i++)
			{
				int id = GhostlyRobesProgress.ROBES.get(i);
				if (!equipped(packing.items, List.of(id)) && packing.take(id, 1, GhostlyRobesProgress.ROBE_NAMES.get(i)) == 0)
					reserve++;
			}
			instructions.add(packing.items.bankAccess
				? "Check your bank or magic wardrobe for any unobserved pieces. Ask Valdez for pieces you still need."
				: "Check your magic wardrobe for any unobserved pieces. Ask Valdez for pieces you still need.");
			return reserve;
		}
		if (stop == LumbridgeTrip.Stop.CURSE_VIGGORA_CASTLE || stop == LumbridgeTrip.Stop.CURSE_VIGGORA_SLAYER
			|| stop == LumbridgeTrip.Stop.CURSE_VIGGORA_DUNGEON)
			instructions.add("After completing the set, Historian Minas can award 10 Kudos and a 10,000 XP lamp for a skill at level 50 or higher.");
		return reserve + 1;
	}

	private static int ghostSpeechPack(TripPacking packing, boolean amuletOnly)
	{
		int reserve = 0;
		var rings = GhostlyRobesProgress.RINGS;
		if (!equipped(packing.items, rings) && takeAvailableOne(packing, rings, "visibility ring") == 0)
			reserve += questItem(packing, ItemID.FD_RING_VISIBILITY, "ring of visibility", "Obtain or reclaim it from Rasolo");
		var speech = amuletOnly ? GhostlyRobesProgress.AMULETS : GhostlyRobesProgress.SPEAK;
		if (!equipped(packing.items, speech) && takeAvailableOne(packing, speech, "Ghostspeak equipment") == 0)
			reserve += questItem(packing, ItemID.AMULET_OF_GHOSTSPEAK, "Ghostspeak amulet", "Ask Father Urhney for one");
		return reserve;
	}

	private static int ancientMirrors(TripPacking packing, AncientTreasureProgress ancient)
	{
		int[] due = ancient.mirrors;
		return ancientMaterial(packing, ItemID.MAGIC_LOGS, ItemID.Cert.MAGIC_LOGS, due[0], "magic logs",
			"Chop magic trees at Woodcutting 75, catch nature implings at Hunter 58, or claim Wintertodt rewards with Woodcutting 50")
			+ ancientMaterial(packing, ItemID.STEEL_BAR, ItemID.Cert.STEEL_BAR, due[1], "steel bars", "Smelt iron ore and coal at Smithing 30")
			+ ancientMaterial(packing, ItemID.MOLTEN_GLASS, ItemID.Cert.MOLTEN_GLASS, due[2], "molten glass", "Use soda ash and sand at a furnace")
			+ questItemQuantity(packing, ItemID.ASHES, due[3], "ashes", "Collect ashes from a burnt-out fire")
			+ questItemQuantity(packing, ItemID.CHARCOAL, due[4], "charcoal", "Buy charcoal from the Tai Bwo Wannai general store")
			+ remainingStackSupply(packing, ItemID.BLOODRUNE, due[5], "blood rune",
				packing.items.ironman ? Action.OBTAIN : Action.BUY, "Buy from a rune shop that stocks blood runes")
			+ questItemQuantity(packing, ItemID.BONES, due[6], "bones", "Collect ordinary bones from a common monster");
	}

	private static int ancientMaterial(TripPacking packing, int id, int noted, int quantity, String label, String source)
	{
		int missing = quantity - packing.takeNoteCapable(id, noted, quantity, label);
		if (missing > 0)
			packing.entries.add(new Entry(packing.items.ironman ? Action.OBTAIN : Action.BUY, id, missing, label,
				packing.items.ironman ? source : "Buy at the Grand Exchange or obtain directly"));
		// Eblis accepts notes, so missing materials need one slot unless they can join a noted stack.
		boolean notedStack = packing.items.banked(id) > 0
			|| packing.items.inventory.stream().anyMatch(item -> item.itemId == noted && item.noted);
		return missing > 0 && !notedStack ? 1 : 0;
	}

	private static int ancientSmokeMask(TripPacking packing, AncientTreasureProgress ancient)
	{
		int fallback = ancient.slayer >= 10 ? ItemID.SLAYER_FACEMASK : ItemID.GASMASK;
		return takeOneOf(packing, AncientTreasureProgress.MASKS, fallback, "suitable smoke mask",
			"Buy a facemask from a Slayer master at base Slayer 10, or obtain the gas mask from Plague City", true);
	}

	private static int ancientBloodPot(TripPacking packing, AncientTreasureProgress ancient)
	{
		int stage = Math.max(3, ancient.pot);
		return questItem(packing, AncientTreasureProgress.BLOOD_POTS.get(stage - 1), "blood-filled silver pot",
			"Bring the blessed pot to Malak before mixing the ingredients");
	}

	private static int feudGloves(TripPacking packing)
	{
		var gloves = new java.util.ArrayList<>(ItemCollections.GRACEFUL_GLOVES.getItems());
		gloves.add(ItemID.LEATHER_GLOVES);
		return takeOneOf(packing, gloves, ItemID.LEATHER_GLOVES, "leather or graceful gloves",
			"Use valid gloves such as leather gloves from a clothing shop", true);
	}

	private static int touristOutfit(TripPacking packing, boolean slave)
	{
		var pieces = slave ? TouristProgress.SLAVE_CLOTHES : TouristProgress.DESERT_CLOTHES;
		String set = slave ? "slave " : "desert ";
		String source = slave ? "Trade an ordinary desert outfit with the miner" : "Buy the ordinary desert outfit from Shantay";
		return takeOneOf(packing, List.of(pieces.get(0)), pieces.get(0), set + "shirt", source, true)
			+ takeOneOf(packing, List.of(pieces.get(1)), pieces.get(1), set + "robe", source, true)
			+ takeOneOf(packing, List.of(pieces.get(2)), pieces.get(2), set + "boots", source, true);
	}

	private static int touristGateKey(TripPacking packing, TouristProgress progress)
	{
		if (progress.keyringOnly)
			return questItem(packing, ItemID.FAVOUR_KEY_RING, "steel key ring", "Check that the metal gate key is attached");
		return questItem(packing, ItemID.METAL_KEY, "metal gate key", "Recover it from the camp table or challenge the captain");
	}

	private static boolean desertPassMissing(TripPacking packing)
	{
		if (packing.take(ItemID.SHANTAY_PASS, 1, "Shantay pass") > 0) return false;
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.SHANTAY_PASS, 1, "Shantay pass", "Buy from Shantay for five coins"));
		return true;
	}

	private static int desertWater(TripPacking packing, int charges)
	{
		return desertWater(packing, charges, false);
	}

	private static int desertWater(TripPacking packing, int charges, boolean nardahFountain)
	{
		if (equipped(packing.items, List.of(ItemID.DESERT_AMULET_ELITE))) return 0;

		var skins = List.of(ItemID.WATER_SKIN1, ItemID.WATER_SKIN2, ItemID.WATER_SKIN3, ItemID.WATER_SKIN4);
		for (int size = 4; size >= 1 && charges > 0; size--)
			charges -= size * packing.take(skins.get(size - 1), (charges + size - 1) / size, "waterskin (" + size + ")");
		int missing = (Math.max(0, charges) + 3) / 4;
		if (missing > 0)
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.WATER_SKIN4, missing, "full waterskins",
				nardahFountain ? "Refill owned skins at the restored Nardah fountain"
					: "Buy at the Shantay Pass shop, or refill owned skins with water or a cut cactus"));
		return missing;
	}

	private static int guthixRune(TripPacking packing, int id, int quantity, String name)
	{
		String source = id == ItemID.ASTRALRUNE ? "Buy astral runes from Baba Yaga on Lunar Isle or craft them at Runecraft 40"
			: id == ItemID.COSMICRUNE ? "Craft cosmic runes at Runecraft 27 or buy them from an accessible shop that stocks them"
			: "Buy from an accessible rune shop such as the Wizards’ Guild";
		return remainingStackSupply(packing, id, quantity, name, packing.items.ironman ? Action.OBTAIN : Action.BUY, source);
	}

	private static int guthixChargeOrb(TripPacking packing)
	{
		int reserve = questItemQuantity(packing, ItemID.STAFFORB, 1, "unpowered orb",
			"Blow molten glass into an unpowered orb at Crafting 46")
			+ guthixRune(packing, ItemID.COSMICRUNE, 3, "cosmic runes");
		if (!equipped(packing.items, ItemCollections.AIR_STAFF.getItems())
			&& takeAvailableOne(packing, ItemCollections.AIR_STAFF.getItems(), "air staff") == 0)
			reserve += guthixRune(packing, ItemID.AIRRUNE, 30, "air runes");
		return reserve;
	}

	private static int guthixSurokRunes(TripPacking packing)
	{
		// Example budget for 60 Wind Blasts, eight each of the other Blasts, and four casts of each utility counter.
		return guthixRune(packing, ItemID.AIRRUNE, 264, "air runes")
			+ guthixRune(packing, ItemID.WATERRUNE, 52, "water runes")
			+ guthixRune(packing, ItemID.EARTHRUNE, 56, "earth runes")
			+ guthixRune(packing, ItemID.FIRERUNE, 52, "fire runes")
			+ guthixRune(packing, ItemID.DEATHRUNE, 84, "death runes")
			+ guthixRune(packing, ItemID.BODYRUNE, 4, "body runes")
			+ guthixRune(packing, ItemID.NATURERUNE, 16, "nature runes")
			+ guthixRune(packing, ItemID.LAWRUNE, 4, "law runes");
	}

	private static int guthixDisguise(TripPacking packing, GuthixProgress progress)
	{
		if (progress.hasSquallRobes()) return guthixSquallRobes(packing);
		if (progress.hasEliteArmour())
			return guthixGear(packing, GuthixProgress.ELITE_ARMOUR, List.of("elite black full helm", "elite black platebody", "elite black platelegs"),
				"Pick up the armour drops from elite black knights in the catacombs");
		return guthixGear(packing, List.of(ItemID.BRONZE_MED_HELM, ItemID.IRON_CHAINBODY), List.of("bronze med helm", "iron chainbody"),
			"Buy the disguise at the Warriors’ Guild armoury");
	}

	private static int guthixSquallRobes(TripPacking packing)
	{
		return guthixGear(packing, GuthixProgress.SQUALL_ROBES, List.of("Dark Squall hood", "Dark Squall robe top", "Dark Squall robe bottom"),
			"Search the catacomb wardrobe, or ask Silif at the castle after reporting Surok’s defeat");
	}

	private static int guthixGear(TripPacking packing, List<Integer> items, List<String> names, String source)
	{
		int reserve = 0;
		for (int i = 0; i < items.size(); i++)
			reserve += takeOneOf(packing, List.of(items.get(i)), items.get(i), names.get(i), source, true);
		return reserve;
	}

	private static int sandLens(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.BULLSEYE_LANTERN_LENS, 1, "lantern lens",
			packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int sandWhiteBerries(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.WHITE_BERRIES, 1, "white berries",
			packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int sandIngredients(TripPacking packing, int vials)
	{
		Action supply = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		return remainingSupply(packing, ItemID.VIAL_EMPTY, vials, "empty vials", supply, "")
			+ remainingSupply(packing, ItemID.REDBERRIES, 1, "redberries", supply, "")
			+ sandWhiteBerries(packing) + sandLens(packing);
	}

	private static int curseRing(TripPacking packing, List<String> instructions)
	{
		if (equipped(packing.items, List.of(ItemID.RING_OF_LIFE)))
		{
			instructions.add("Unequip the ring of life before putting it into the jar.");
			return 1;
		}
		return questItemQuantity(packing, ItemID.RING_OF_LIFE, 1, "ring of life",
			"Use the ring rewarded by The Lost Tribe, or enchant a diamond ring at Magic 57");
	}

	private static int curseCanopicJar(TripPacking packing)
	{
		return questItem(packing, ItemID.COA_CANOPIC_JAR_COMPLETE, "filled canopic jar",
			"Prepare the jar in the Mastaba or ask Elias for a replacement during the heist");
	}

	private static int curseGrappleGear(TripPacking packing, int ranged)
	{
		return takeOneOf(packing, grappleCrossbows(ranged), ItemID.XBOWS_CROSSBOW_BRONZE, "compatible crossbow",
			"Buy a bronze crossbow from a crossbow shop or take another crossbow you can equip", true)
			+ takeOneOf(packing, List.of(ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE),
				ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE, "mith grapple", packing.items.ironman
					? "Make one at Smithing and Fletching 59 or hunt skeleton brutes in the Ancient Cavern after starting Barbarian Firemaking"
					: "Buy a mith grapple from the Grand Exchange or make one", true);
	}

	private static int goblinPotionIngredients(TripPacking packing)
	{
		return remainingSupply(packing, ItemID.TOADFLAXVIAL, 1, "unfinished toadflax potion",
			packing.items.ironman ? Action.OBTAIN : Action.BUY, "")
			+ questItem(packing, ItemID.LOTG_PHARMAKOS_BERRY, "pharmakos berries", "Pick berries outside the Makeover Mage’s house");
	}

	private static int goblinTempleEntry(TripPacking packing, GoblinTempleProgress temple, List<String> instructions)
	{
		if (!temple.needsTransformation()) return 0;
		takeAvailableOne(packing, GoblinTempleProgress.POTIONS, "goblin potion");
		instructions.add("Unequip all gear and dismiss any pet before drinking by the temple guards.");
		return packing.items.equipment.size() + lostTribeLight(packing);
	}

	private static int goblinBlackMail(TripPacking packing)
	{
		if (packing.items.equipment.stream().anyMatch(stack -> stack.itemId == ItemID.GOBLIN_ARMOUR_BLACK)
			|| packing.take(ItemID.GOBLIN_ARMOUR_BLACK, 1, "black goblin mail") > 0) return 0;
		// The crate supplies mail in the temple. The mushroom pickup and dye share a slot once mixed.
		int reserve = packing.take(ItemID.GOBLIN_ARMOUR, 1, "brown goblin mail") == 0 ? 1 : 0;
		if (packing.take(ItemID.GOLEM_INK, 1, "black dye") > 0) return reserve;
		Action source = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		return reserve + remainingSupply(packing, ItemID.VIAL_EMPTY, 1, "empty vial", source, "")
			+ remainingSupply(packing, ItemID.PESTLE_AND_MORTAR, 1, "pestle and mortar", source, "")
			+ questItem(packing, ItemID.GOLEM_MUSHROOM, "black mushroom", "Pick a mushroom by the goblin temple guards");
	}

	private static int goblinTribalSupplies(TripPacking packing, GoblinTempleProgress temple)
	{
		int reserve = temple.missingKeys.size();
		boolean needsDyeableMail = false;
		boolean hasDyeableMail = false;
		for (var tribe : GoblinTempleProgress.TRIBES)
		{
			if (!temple.missingKeys.contains(tribe))
			{
				packing.take(tribe.key, 1, tribe.colour + " tribal key");
			}
			else if (packing.items.equipment.stream().noneMatch(stack -> stack.itemId == tribe.mail)
				&& packing.take(tribe.mail, 1, tribe.colour + " goblin mail") == 0)
			{
				if (tribe.stop == LumbridgeTrip.Stop.LOTG_BLACK_KEY)
				{
					// The mail dyed black can be dyed again for the other priests.
					reserve += goblinBlackMail(packing);
					hasDyeableMail = true;
				}
				else if (tribe.stop == LumbridgeTrip.Stop.LOTG_WHITE)
					reserve += questItem(packing, tribe.mail, "white goblin mail", "Have Aggie bleach black mail using a Hemenster whitefish");
				else
				{
					needsDyeableMail = true;
					reserve += questItemQuantity(packing, tribe.dye, 1, tribe.colour + " dye", tribe.source);
				}
			}
		}
		if (needsDyeableMail && !hasDyeableMail && packing.take(ItemID.GOBLIN_ARMOUR, 1, "brown goblin mail") == 0) reserve++;
		return reserve;
	}

	private static int fenkenstrainGhostspeak(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.GHOSTSPEAK.getItems(), ItemID.AMULET_OF_GHOSTSPEAK,
			"Ghostspeak amulet or Morytania legs 2–4", "Speak to Father Urhney in Lumbridge Swamp during The Restless Ghost", true);
	}

	private static int bloodMoonFlail(TripPacking packing, int flail)
	{
		if (flail == ItemID.BLISTERWOOD_FLAIL)
			return takeOneOf(packing, List.of(flail), flail, "blisterwood flail", "Buy a replacement from Ivan in the hideout", true);
		return takeOneOf(packing, List.of(flail), flail, "hallowed flail", "Complete the flail upgrade in Efaritay’s refuge", true);
	}

	private static int bloodMoonDisguise(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.VYRELORD_TORSO), ItemID.VYRELORD_TORSO,
			"vyre noble top", "Take one from the hideout chest", true)
			+ takeOneOf(packing, List.of(ItemID.VYRELORD_LEGS), ItemID.VYRELORD_LEGS,
				"vyre noble legs", "Take them from the hideout chest", true)
			+ takeOneOf(packing, List.of(ItemID.VYRELORD_SHOES), ItemID.VYRELORD_SHOES,
				"vyre noble shoes", "Take them from the hideout chest", true);
	}

	private static int nightSaw(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw", "Buy one from a sawmill operator", true);
	}

	private static int nightAxe(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.BRONZE_AXE, ItemID.IRON_AXE, ItemID.STEEL_AXE, ItemID.BLACK_AXE,
			ItemID.MITHRIL_AXE, ItemID.ADAMANT_AXE, ItemID.RUNE_AXE, ItemID.DRAGON_AXE), ItemID.BRONZE_AXE,
			"usable woodcutting axe", "Buy an axe from Bob in Lumbridge", true);
	}

	private static int sinsFlail(TripPacking packing, int flail)
	{
		String name = flail == ItemID.IVANDIS_FLAIL ? "Ivandis flail" : "blisterwood flail";
		return takeOneOf(packing, List.of(flail), flail, name, "Recover the flail before continuing the fight route", true);
	}

	private static int sinsOutfitPurchase(TripPacking packing)
	{
		var regular = List.of(ItemID.VYRE_TORSO, ItemID.VYRE_LEGS, ItemID.VYRE_SHOES);
		var unscented = List.of(ItemID.VYRELORD_TORSO_UNF, ItemID.VYRELORD_LEGS_UNF, ItemID.VYRELORD_SHOES_UNF);
		int missing = 0;
		for (int index = 0; index < regular.size(); index++)
		{
			int unfinished = unscented.get(index);
			if (packing.items.carried(unfinished) + packing.items.banked(unfinished) > 0)
				packing.take(unfinished, 1, "unscented noble disguise piece");
			else if (!equipped(packing.items, List.of(regular.get(index)))
				&& packing.take(regular.get(index), 1, "Vyrewatch outfit piece") == 0)
				missing++;
		}
		return missing + (missing > 0 ? coinBudget(packing, missing * 650, "Vyrewatch clothing",
			"Buy the missing pieces from Trader Sven in southern Meiyerditch") : 0);
	}

	private static int hopePotion(TripPacking packing, int unfinished, int liquid, String name, String source)
	{
		boolean haveUnfinished = packing.items.carried(unfinished) + packing.items.banked(unfinished) > 0;
		int slots = haveUnfinished ? questItem(packing, unfinished, "unfinished potion", "Mix the herb with the required liquid")
			: questItem(packing, liquid, name, source)
				+ questItem(packing, ItemID.MYQ4_HERB, "mysterious herb", "Search the cellar barrel");
		if (packing.items.carried(ItemID.MYQ4_MEAT_CRUSHED) + packing.items.banked(ItemID.MYQ4_MEAT_CRUSHED) > 0)
			return slots + questItem(packing, ItemID.MYQ4_MEAT_CRUSHED, "crushed meat", "Crush the cellar meat with a pestle and mortar");

		return slots + questItem(packing, ItemID.MYQ4_MEAT, "mysterious meat", "Search the cellar meat crate")
			+ questItemQuantity(packing, ItemID.PESTLE_AND_MORTAR, 1, "pestle and mortar", "Search the crate by the cellar stairs");
	}

	private static int hallowvaleBlade(TripPacking packing, boolean sickleAccepted)
	{
		var tools = sickleAccepted ? List.of(ItemID.KNIFE, ItemID.SILVER_SICKLE, ItemID.SILVER_SICKLE_BLESSED)
			: List.of(ItemID.KNIFE);
		return takeOneOf(packing, tools, ItemID.KNIFE, "knife" + (sickleAccepted ? " or sickle" : ""),
			"Buy a knife or collect one in northern Meiyerditch", false);
	}

	private static int myrequeWeapons(TripPacking packing)
	{
		Action action = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		return remainingSupply(packing, ItemID.STEEL_LONGSWORD, 1, "steel longsword", action, "")
			+ remainingSupply(packing, ItemID.STEEL_SWORD, 2, "steel swords", action, "")
			+ remainingSupply(packing, ItemID.STEEL_MACE, 1, "steel mace", action, "")
			+ remainingSupply(packing, ItemID.STEEL_WARHAMMER, 1, "steel warhammer", action, "")
			+ remainingSupply(packing, ItemID.STEEL_DAGGER, 1, "steel dagger", action, "");
	}

	private static int myrequeHammer(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
			"Buy from a general store", true);
	}

	private static int myrequeBridge(TripPacking packing, int sections, int planks)
	{
		Action action = packing.items.ironman ? Action.OBTAIN : Action.BUY;
		int slots = remainingSupply(packing, ItemID.WOODPLANK, planks, "ordinary planks", action, "");
		if (sections == 0) return slots;
		return slots + takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "", true)
			+ remainingStackSupply(packing, ItemID.NAILS, sections * 75, "steel nails", action, "");
	}

	private static int burghRepair(TripPacking packing, int planks)
	{
		int nails = ItemCollections.NAILS.getItems().stream()
			.max(java.util.Comparator.comparingInt(id -> packing.items.carried(id) + packing.items.banked(id)))
			.orElse(ItemID.NAILS_IRON);
		if (packing.items.carried(nails) + packing.items.banked(nails) == 0) nails = ItemID.NAILS_IRON;
		return myrequeHammer(packing)
			+ questItemQuantity(packing, ItemID.WOODPLANK, planks, "ordinary planks", "Collect planks or use a sawmill")
			+ remainingStackSupply(packing, nails, planks * 4, "matching nails", Action.OBTAIN, "Buy or smith matching nails");
	}

	private static int burghCrate(TripPacking packing, MyrequeProgress progress)
	{
		int slots = questItem(packing, ItemID.BURGH_GENERALSTORE_CRATE, "supply crate", "Ask Aurel for the crate")
			+ questItemQuantity(packing, ItemID.BRONZE_AXE, progress.crateAxes, "bronze axes", "Buy from Bob in Lumbridge")
			+ questItemQuantity(packing, ItemID.TINDERBOX, progress.crateTinderboxes, "tinderboxes", "Buy from a general store");
		if (progress.crateMackerel)
			return slots + questItemQuantity(packing, ItemID.RAW_MACKEREL, progress.crateFood, "raw mackerel",
				"Fish with a big net at Fishing 16");

		int remaining = progress.crateFood;
		for (int snail : List.of(ItemID.SNAIL_CORPSE1, ItemID.SNAIL_CORPSE2, ItemID.SNAIL_CORPSE3))
			remaining -= packing.take(snail, remaining, "raw snail meat");
		if (remaining > 0)
		{
			packing.entries.add(new Entry(Action.OBTAIN, ItemID.SNAIL_CORPSE1, remaining, "raw snail meat",
				"Kill snails in Mort Myre; any of the three meat types counts"));
		}
		return slots + remaining;
	}

	private static int burghVampyreGear(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.DAGGER_WOLFBANE, ItemID.SILVER_SICKLE_BLESSED, ItemID.SILVER_SICKLE,
			ItemID.SILVERLIGHT, ItemID.DARKLIGHT, ItemID.ARCLIGHT, ItemID.VAMPYRE_RING),
			ItemID.DAGGER_WOLFBANE, "silver weapon or Efaritay’s aid", "Ask Drezel to replace Wolfbane", true);
	}

	private static String ivanFollowerAdvice(Snapshot items)
	{
		return items.bankAccess ? "Pick up any follower and bank it before escorting Ivan. Ivan also refuses carried pets."
			: "Stow any follower outside your inventory with the pet storage available to your account before escorting Ivan.";
	}

	private static int wantedCommorb(TripPacking packing)
	{
		return questItem(packing, ItemID.WANTED_CRYSTAL_BALL, "Commorb", "Ask Sir Tiffy to replace a lost Commorb");
	}

	private static int wantedCommorbComponents(TripPacking packing)
	{
		var items = packing.items;
		boolean haveComponents = List.of(ItemID.LAWRUNE, ItemID.SLAYER_GEM, ItemID.MOLTEN_GLASS).stream()
			.allMatch(item -> items.carried(item) + items.banked(item) > 0);
		if (!haveComponents && items.carried(ItemID.COINS) + items.banked(ItemID.COINS) >= 10000)
			return coinBudget(packing, 10000, "Commorb payment", "Pay Sir Tiffy in Falador Park");

		return remainingSupply(packing, ItemID.LAWRUNE, 1, "law rune", items.ironman ? Action.OBTAIN : Action.BUY,
			"Buy one at a rune shop that stocks law runes")
			+ questItemQuantity(packing, ItemID.SLAYER_GEM, 1, "enchanted gem", "Buy one from a Slayer master")
			+ remainingSupply(packing, ItemID.MOLTEN_GLASS, 1, "molten glass", items.ironman ? Action.OBTAIN : Action.BUY,
				"Use a bucket of sand and soda ash on a furnace");
	}

	private static int wantedEssence(Snapshot items, int mining)
	{
		// The mage checks one type independently. Prefer a complete carried batch before looking at the bank.
		int rune = ItemID.BLANKRUNE;
		int pure = ItemID.BLANKRUNE_HIGH;
		if (items.carried(rune) >= 20) return rune;
		if (items.carried(pure) >= 20) return pure;
		int runeAvailable = items.carried(rune) + items.banked(rune);
		int pureAvailable = items.carried(pure) + items.banked(pure);
		if (items.ironman && runeAvailable < 20 && pureAvailable < 20)
			return mining >= 30 ? pure : rune;
		return pureAvailable > runeAvailable ? pure : rune;
	}

	private static int lostTribeLight(TripPacking packing)
	{
		return dungeonLight(packing, "Buy one from the candle seller by the Lumbridge Swamp cave entrance, then light it before entering the cellar tunnels");
	}

	private static int dungeonLight(TripPacking packing, String candleSource)
	{
		var fragile = List.of(ItemID.LIT_CANDLE, ItemID.LIT_BLACK_CANDLE, ItemID.TORCH_LIT, ItemID.OIL_LAMP_LIT);
		var protectedLights = ItemCollections.LIGHT_SOURCES.getItems().stream().filter(id -> !fragile.contains(id))
			.collect(java.util.stream.Collectors.toList());
		if (equipped(packing.items, protectedLights) || takeAvailableOne(packing, protectedLights, "lit light source") > 0)
			return 0;

		int reserve = questItemQuantity(packing, ItemID.TINDERBOX, 1, "tinderbox", "Buy one at a general store");
		if (takeAvailableOne(packing, fragile, "lit light source") == 0)
			reserve += questItemQuantity(packing, ItemID.UNLIT_CANDLE, 1, "candle", candleSource);
		return reserve;
	}

	private static int sliceMace(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.ANCIENT_GOBLIN_MACE), ItemID.ANCIENT_GOBLIN_MACE, "ancient mace",
			"Ask the Goblin Village generals to replace a lost ancient mace", true);
	}

	private static int dorgeshuunDisguise(TripPacking packing, DorgeshuunProgress progress, int sets)
	{
		int reserve = 0;
		var names = List.of("H.A.M. hood", "H.A.M. shirt", "H.A.M. robe", "H.A.M. gloves", "H.A.M. boots",
			"H.A.M. cloak", "H.A.M. logo");
		for (int i = 0; i < DorgeshuunProgress.DISGUISE.size(); i++)
		{
			int id = DorgeshuunProgress.DISGUISE.get(i);
			int equipped = progress.equippedPieces(id);
			reserve += remainingSupply(packing, id, sets - equipped, names.get(i),
				packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
			if (sets == 2) reserve += equipped;
		}
		return reserve;
	}

	private static int tearsRope(TripPacking packing, TearsProgress progress)
	{
		return progress.needsRope() ? questItemQuantity(packing, ItemID.ROPE, 1, "rope", "Buy one at a general store") : 0;
	}

	private static int tearsChisel(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "Buy one at a general store", false);
	}

	private static int gardenRing(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.RING_OF_CHAROS_UNLOCKED), ItemID.RING_OF_CHAROS_UNLOCKED,
			"Ring of Charos(a)", "Recover the activated ring from the Edgeville well or Dr Fenkenstrain", true);
	}

	private static int ikovLucienPendant(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.IKOV_PENDANTOFLUCIEN), ItemID.IKOV_PENDANTOFLUCIEN,
			"Pendant of Lucien", "Ask Lucien in the Flying Horse Inn for a replacement", true);
	}

	private static int gardenTools(TripPacking packing, GardenProgress garden, boolean seeds)
	{
		int reserve = takeSpade(packing) + questItemQuantity(packing, ItemID.RAKE, 1, "rake", "Buy from a farming shop");
		if (seeds && !garden.barbarianPlanting)
			reserve += questItemQuantity(packing, ItemID.DIBBER, 1, "seed dibber", "Buy from a farming shop");
		return reserve;
	}

	private static String gardenSeedName(GardenProgress.Plot plot)
	{
		return plot.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ') + " seeds";
	}

	private static int dragonTwoShield(TripPacking packing)
	{
		return takeOneOf(packing, ItemCollections.ANTIFIRE_SHIELDS.getItems(), ItemID.ANTIDRAGONBREATHSHIELD,
			"dragonfire shield", "Ask Duke Horacio in Lumbridge for an anti-dragon shield", true);
	}

	private static int dreamPotion(TripPacking packing, java.util.function.IntPredicate has)
	{
		int vial = has.test(ItemID.DREAM_VIAL_WEED) ? ItemID.DREAM_VIAL_WEED
			: has.test(ItemID.DREAM_VIAL_WATER) ? ItemID.DREAM_VIAL_WATER : ItemID.DREAM_VIAL_EMPTY;
		int slots = questItem(packing, vial, "dream vial", "Ask the Oneiromancer for a vial and fill it with water");
		if (vial != ItemID.DREAM_VIAL_WEED)
			slots += questItem(packing, ItemID.EADGAR_GOUTWEED_HERB, "goutweed", "Collect it in the Troll Stronghold storeroom");
		if (packing.take(ItemID.DREAM_GROUNDASTRAL, 1, "ground astral rune") == 0)
		{
			slots += questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from a herblore shop");
			if (packing.take(ItemID.DREAM_ASTRAL_SHARDS, 1, "astral rune shards") == 0)
				slots += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer", "Buy from a general store", true)
					+ takeRunes(packing, ItemID.ASTRALRUNE, 1, "astral rune");
		}
		return slots;
	}

	private static int lunarSeal(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.LUNAR_SEAL_OF_PASSAGE), ItemID.LUNAR_SEAL_OF_PASSAGE, "seal of passage",
			"Ask Brundt in Rellekka for a replacement", true);
	}

	private static int lunarPotion(TripPacking packing, LunarProgress lunar)
	{
		int vial = LunarProgress.VIALS.stream().filter(lunar::has).findFirst().orElse(ItemID.LUNAR_MOONCLAN_LIMINAL_VIAL_EMPTY);
		int slots = questItem(packing, vial, "quest vial", "Ask Baba Yaga in the walking house for the special vial");
		if (vial != ItemID.LUNAR_MOONCLAN_LIMINAL_GUAMMARR)
		{
			if (vial != ItemID.LUNAR_MOONCLAN_LIMINAL_GUAM)
				slots += questItemQuantity(packing, ItemID.GUAM_LEAF, 1, "guam leaf", "Clean a grimy guam from Suqah drops or Farming");
			if (vial != ItemID.LUNAR_MOONCLAN_LIMINAL_MARR)
				slots += questItemQuantity(packing, ItemID.MARENTILL, 1, "marrentill", "Clean a grimy marrentill from Suqah drops or Farming");
		}
		if (packing.take(ItemID.LUNAR_GROUNDTOOTH, 1, "ground Suqah tooth") == 0)
			slots += questItem(packing, ItemID.SUQKA_TOOTH, "Suqah tooth", "Kill a Suqah for a tooth")
				+ questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from a herblore shop");
		return slots;
	}

	private static int lunarAltar(TripPacking packing, LumbridgeTrip.Stop stop, int staff, RegionalRoute route)
	{
		int slots = takeOneOf(packing, List.of(staff), staff, staff == ItemID.DRAMEN_STAFF ? "dramen staff" : "partly charged lunar staff",
			"Bring the dramen staff from Lost City or the staff from the preceding elemental altar", true);
		if (route.lunar.atAltar(stop.destination)) return slots;
		if (route.lunarViaAbyss(stop)) return slots + takePickaxe(packing, route.mining, "");
		var altar = LunarProgress.altar(stop);
		return slots + takeOneOf(packing, altar.access, altar.talisman, stop.location + " access", "", true);
	}

	private static int lunarClothes(TripPacking packing, LunarProgress lunar)
	{
		packing.take(ItemID.SUQKA_HIDE, lunar.garmentsNeeded, "tanned Suqah leather");
		int slots = remainingSupply(packing, ItemID.SUQKA_HIDE_UNTANNED, lunar.tanningNeeded, "untanned Suqah hide",
			Action.OBTAIN, "Collect one hide per piece still needed") + coinBudget(packing, lunar.tanningNeeded * 100,
				"hide tanning", "Bring 100 coins per hide Rimae still needs to tan");
		if (packing.take(ItemID.COSTUMENEEDLE, 1, "costume needle") == 0)
		{
			slots += questItem(packing, ItemID.NEEDLE, "needle", "Buy from Rimae Sirsalis")
				+ remainingSupply(packing, ItemID.THREAD, lunar.garmentsNeeded > 0 ? 2 : 0,
					"thread", Action.BUY, "Buy thread from Rimae Sirsalis");
		}
		return slots;
	}

	private static int lunarOutfit(TripPacking packing, LunarProgress lunar, boolean handIn)
	{
		var labels = List.of("lunar helm", "lunar cape", "lunar amulet", "lunar ring", "lunar torso", "lunar trousers",
			"lunar gloves", "lunar boots");
		int slots = handIn ? 3 : 0;
		for (int index = 0; index < LunarProgress.OUTFIT.length; index++)
		{
			int item = LunarProgress.OUTFIT[index];
			if (handIn && (lunar.handedIn(index) || equipped(packing.items, List.of(item)))) slots++;
			if (!handIn || !lunar.handedIn(index))
				slots += takeOneOf(packing, List.of(item), item, labels.get(index), "Recover this piece using the lunar outfit instructions", true);
		}
		if (!handIn)
			slots += takeOneOf(packing, List.of(ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF), ItemID.LUNAR_MOONCLAN_LIMINAL_STAFF,
				"lunar staff", "Recover the staff from the Oneiromancer", true);
		return slots;
	}

	private static int questItemQuantity(TripPacking packing, int item, int quantity, String name, String source)
	{
		return remainingSupply(packing, item, quantity, name, packing.items.ironman ? Action.OBTAIN : Action.BUY,
			packing.items.ironman ? source : "Buy at the Grand Exchange or obtain directly. " + source);
	}

	private static int elfMask(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.GASMASK), ItemID.GASMASK, "gas mask", "Search the cupboard in Edmond's house", true);
	}

	private static int elfSpade(TripPacking packing)
	{
		return questItemQuantity(packing, ItemID.SPADE, 1, "spade", "Buy a spade or pick one up inside Draynor Manor");
	}

	private static int elfRope(TripPacking packing, int count)
	{
		return questItemQuantity(packing, ItemID.ROPE, count, "rope", "Buy rope from Ned in Draynor Village");
	}

	private static int elfFare(TripPacking packing, int fare, String instruction)
	{
		return coinBudget(packing, fare, "coins", instruction);
	}

	private static int songDisguise(TripPacking packing, boolean preparing, List<String> instructions)
	{
		int reserve;
		if (preparing)
		{
			reserve = 0;
			if (!equipped(packing.items, List.of(ItemID.ARDOUGNE_KNIGHT_HELM))
				&& packing.take(ItemID.ARDOUGNE_KNIGHT_HELM, 1, "Ardougne knight helm") == 0)
			{
				reserve += questItemQuantity(packing, ItemID.STEEL_FULL_HELM, 1, "steel full helm",
					"Buy a steel full helm from Peksa in Barbarian Village or smith one");
				reserve += questItemQuantity(packing, ItemID.REDDYE, 1, "red dye",
					"Buy red dye from Oronwen in Lletya or ask Aggie to make it from redberries");
			}
			if (!equipped(packing.items, List.of(ItemID.ARDOUGNE_KNIGHT_BODY))
				&& packing.take(ItemID.ARDOUGNE_KNIGHT_BODY, 1, "Ardougne knight platebody") == 0)
			{
				reserve += questItemQuantity(packing, ItemID.STEEL_PLATEBODY, 1, "steel platebody",
					"Buy a steel platebody from Zenesha in East Ardougne or smith one");
				if (packing.take(ItemID.ARDOUGNE_KNIGHT_TABARD, 1, "Ardougne knight tabard") == 0)
				{
					reserve += questItemQuantity(packing, ItemID.PURPLEDYE, 1, "purple dye",
						"Buy purple dye from Oronwen in Lletya or mix red and blue dye");
					reserve += questItemQuantity(packing, ItemID.SILK, 1, "silk", "Buy silk from the Al Kharid silk trader");
				}
			}
		}
		else
		{
			reserve = takeOneOf(packing, List.of(ItemID.ARDOUGNE_KNIGHT_HELM), ItemID.ARDOUGNE_KNIGHT_HELM,
				"Ardougne knight helm", "Use red dye on a steel full helm", true);
			reserve += takeOneOf(packing, List.of(ItemID.ARDOUGNE_KNIGHT_BODY), ItemID.ARDOUGNE_KNIGHT_BODY,
				"Ardougne knight platebody", "Apply Alrena's tabard to a steel platebody", true);
		}
		reserve += takeOneOf(packing, List.of(ItemID.ARDOUGNE_KNIGHT_LEGS, ItemID.STEEL_PLATELEGS), ItemID.STEEL_PLATELEGS,
			"knight or steel platelegs", "Buy steel platelegs from Louie's shop in Al Kharid or smith them", true);
		instructions.add("If you have under 5 Defence, ask Edmond to polish the steel platelegs.");
		return reserve;
	}

	private static int songOfferings(TripPacking packing)
	{
		var flowers = new java.util.ArrayList<>(ItemCollections.FLOWERS.getItems());
		flowers.removeAll(List.of(ItemID.BREW_RED_FLOWER, ItemID.BREW_BLUE_FLOWER));
		flowers.addAll(List.of(ItemID.IRIT_LEAF, ItemID.UNIDENTIFIED_IRIT, ItemID.FLOWERS_WATERFALL_QUEST_BLUE));
		int reserve = remainingSupply(packing, ItemID.NATURERUNE, 1, "nature rune", Action.OBTAIN,
			"Buy one from a rune shop, such as the Wizards’ Guild after The Hand in the Sand");
		reserve += takeOneOf(packing, flowers, ItemID.IRIT_LEAF, "irit leaf or flowers",
			"Use irit or pick flowers planted from a mithril seed. The Legends’ Guild shop sells replacement seeds", false);
		reserve += takeOneOf(packing, List.of(ItemID.BLACK_KNIFE, ItemID.BLACK_KNIFE_P, ItemID.BLACK_KNIFE_P_, ItemID.BLACK_KNIFE_P__,
			ItemID.BLACK_DAGGER, ItemID.BLACK_DAGGER_P, ItemID.BLACK_DAGGER_P_, ItemID.BLACK_DAGGER_P__),
			ItemID.BLACK_DAGGER, "black knife or dagger", "Buy a black dagger for 240 coins at full stock at the Varrock sword shop", false);
		reserve += takeOneOf(packing, List.of(ItemID.WINE_OF_ZAMORAK, ItemID._4DOSEPOTIONOFZAMORAK), ItemID.WINE_OF_ZAMORAK,
			"Wine of Zamorak or Zamorak brew(4)", "Take Wine of Zamorak from a Chaos Temple or receive it from a monster drop", false);
		reserve += questItemQuantity(packing, ItemID.ADAMANT_CHAINBODY, 1, "adamant chainbody",
			"Buy from Wayne in Falador for 4,800 coins at full stock, or smith one at Smithing 81");
		return reserve + questItemQuantity(packing, ItemID.CABBAGE, 1, "cabbage", "Pick a cabbage in an Ardougne field");
	}

	private static int songPotion(TripPacking packing)
	{
		if (packing.take(ItemID.INVERSION_POTION, 1, "inversion potion") > 0) return 0;
		int reserve = 0;
		if (packing.take(ItemID.ELDER_CADANTINE_VIAL, 1, "unfinished elder cadantine potion") == 0)
		{
			reserve = questItemQuantity(packing, ItemID.VIAL_WATER, 1, "vial of water", "Fill a vial or buy one from a shop");
			reserve += questItem(packing, ItemID.ELDER_CADANTINE, "elder cadantine", "Speak to Elena after finding Amlodd and Trahaearn");
		}
		if (packing.take(ItemID.SOTE_CRYSTAL_DUST, 1, "crystal dust") == 0)
		{
			reserve += questItem(packing, ItemID.SOTE_CRYSTAL_SEED_OLD, "old crystal", "Talk to Arianwyn after getting elder cadantine");
			reserve += questItemQuantity(packing, ItemID.PESTLE_AND_MORTAR, 1, "pestle and mortar", "Buy from an herblore shop");
		}
		return reserve;
	}

	private static int songExplosives(TripPacking packing, int remainingHoles)
	{
		int taken = packing.takeStack(ItemID.SOTE_EXPLOSIVE_POTION, remainingHoles, "explosive potions");
		int missing = remainingHoles - taken;
		if (missing == 0) return 0;
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.SOTE_EXPLOSIVE_POTION, missing, "explosive potions", "Ask Elena in the dwarven camp"));
		return taken == 0 ? 1 : 0;
	}

	private static int chompyArrows(TripPacking packing, List<String> instructions)
	{
		// The inventory shows arrow count but cannot establish whether the player made the arrows.
		instructions.add("Use six arrows you made yourself after accepting Rantz’s request. If you already made them, try the hand-in.");
		return ogreArrowMaterials(packing, 10, false); // Six for Rantz and four for the hunt.
	}

	private static int ogreArrowMaterials(TripPacking packing, int target, boolean axePacked)
	{
		int reserve = 0;
		int needsFeathers = target - packing.takeStack(ItemID.OGRE_HEADLESS_ARROW, target, "flighted ogre shafts");
		if (needsFeathers > 0)
		{
			reserve += remainingStackSupply(packing, ItemID.FEATHER, needsFeathers * 4, "feathers", Action.BUY,
				"Buy from a fishing shop or collect chicken drops");
			int newShafts = needsFeathers - packing.takeStack(ItemID.OGRE_ARROW_SHAFT, needsFeathers, "ogre arrow shafts");
			if (newShafts > 0)
			{
				reserve += questItem(packing, ItemID.KNIFE, "knife", "Buy a knife or pick one up in Lumbridge Castle cellar");
				int logs = (newShafts + 1) / 2;
				int logsToCut = remainingSupply(packing, ItemID.ACHEY_TREE_LOGS, logs, "achey logs", Action.OBTAIN,
					"Cut achey trees near Rantz. Each log gives two to six shafts.");
				if (logsToCut > 0)
				{
					reserve += logsToCut;
				if (!axePacked)
					reserve += takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE,
						"usable axe", "Bring an axe for the nearby achey trees", true);
				}
			}
		}
		int newTips = target - packing.takeStack(ItemID.WOLFBONE_ARROWHEADS, target, "wolfbone tips");
		if (newTips > 0)
		{
			reserve += takeOneOf(packing, ItemCollections.CHISEL.getItems(), ItemID.CHISEL, "chisel", "Buy at a general store", false);
			reserve += questItemQuantity(packing, ItemID.WOLF_BONES, (newTips + 1) / 2, "wolf bones",
				"Collect from wolves near Rantz or in the Stronghold of Security. Each bone gives two to six tips.");
		}
		return reserve;
	}

	private static int mournerOutfit(TripPacking packing)
	{
		var labels = List.of("gas mask", "mourner top", "mourner trousers", "mourner boots", "mourner gloves", "mourner cloak");
		int reserve = 0;
		for (int i = 0; i < MourningProgress.DISGUISE.size(); i++)
		{
			int id = MourningProgress.DISGUISE.get(i);
			reserve += takeOneOf(packing, List.of(id), id, labels.get(i), "Recover the disguise from the mourner on Arandar", true);
		}
		return reserve;
	}

	private static int mournerDevice(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.MOURNING_PAINT_GUN), ItemID.MOURNING_PAINT_GUN,
			"repaired device", "Speak to the gnome in Mourner headquarters", true);
	}

	private static int templeEntrance(TripPacking packing, MourningProgress progress)
	{
		int reserve = mournerOutfit(packing);
		if (progress.excavationKeyOnRing)
		{
			packing.take(ItemID.FAVOUR_KEY_RING, 1, "key ring with the excavation key");
		}
		else
		{
			reserve += questItem(packing, ItemID.MOURNING_EXCAVATION_KEY, "new key", "Speak to Essyllt or search his desk");
		}
		return reserve;
	}

	private static int templePack(TripPacking packing, RegionalRoute route, LumbridgeTrip.Stop stop, List<String> instructions)
	{
		int reserve = route.inMournerTemple() ? 0 : templeEntrance(packing, route.mourning);
		if (stop == LumbridgeTrip.Stop.ME2_SEAL)
		{
			return reserve + questItem(packing, ItemID.MOURNING_CRYSTAL_NEW_POWERED, "charged crystal", "Use the new crystal on the Death Altar");
		}
		reserve += questItem(packing, ItemID.MOURNING_CRYSTAL_NEW_SAMPLE, "newly made crystal", "Ask Eluned to make a replacement crystal");
		if (!route.mourning.ropeInTemple && !route.mourning.altarBarrier)
		{
			reserve += elfRope(packing, 1);
		}
		if (route.mourning.deathAccess)
		{
			reserve += takeOneOf(packing, ItemCollections.DEATH_ALTAR.getItems(), ItemID.DEATH_TALISMAN, "Death Altar access",
				"Use a compatible altar talisman, tiara or other equipped altar access", true);
		}
		else if (!route.atDeathAltar())
		{
			if (!packing.items.ironman)
			{
				reserve += questItemQuantity(packing, ItemID.DEATH_TALISMAN, 1, "death talisman",
					"Buy a death talisman or use another compatible altar item");
			}
			else
			{
				if (stop == LumbridgeTrip.Stop.ME2_DEATH)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.DEATH_TALISMAN, 1, "Death Altar access", ""));
					reserve++;
				}
				instructions.add("Use compatible Death Altar access or bring Thorgel the remaining items on his list in batches.");
			}
		}
		if (!route.mourning.altarBarrier)
		{
			instructions.add("Leave room for mirrors and coloured crystals. Bring food and prayer or energy supplies for the temple.");
		}
		return reserve;
	}

	private static int priestRobes(TripPacking packing, boolean freeSet)
	{
		String source = freeSet ? "Ask Asyff in Varrock for the free priest set"
			: "Buy replacement priest robes from Asyff";
		return takeOneOf(packing, List.of(ItemID.PRIEST_GOWN), ItemID.PRIEST_GOWN, "priest gown top", source, true)
			+ takeOneOf(packing, List.of(ItemID.PRIEST_ROBE), ItemID.PRIEST_ROBE, "priest gown bottom", source, true);
	}

	private static int passBow(TripPacking packing, int ranged)
	{
		var bows = passBows(ranged);
		var held = bows.stream().filter(id -> equipped(packing.items, List.of(id))).findFirst()
			.or(() -> bows.stream().filter(id -> packing.items.carried(id) > 0).findFirst())
			.or(() -> bows.stream().filter(id -> packing.items.banked(id) > 0).findFirst());
		int bow = held.orElse(ItemID.SHORTBOW);
		int reserve = takeOneOf(packing, List.of(bow), ItemID.SHORTBOW, "usable bow", "Buy a shortbow from a ranged shop", true);
		var metal = ItemCollections.METAL_ARROWS.getItems();
		int firstArrow = bow == ItemID.SHORTBOW || bow == ItemID.LONGBOW ? 4
			: bow == ItemID.OAK_SHORTBOW || bow == ItemID.OAK_LONGBOW ? 3
			: bow == ItemID.WILLOW_SHORTBOW || bow == ItemID.WILLOW_LONGBOW ? 2
			: bow == ItemID.MAPLE_SHORTBOW || bow == ItemID.MAPLE_LONGBOW ? 1 : 0;
		// Prepared arrows keep the metal tier of the original shaft when wrapping or lighting them.
		var lit = List.of(ItemID.RUNE_LITARROW, ItemID.ADAMANT_LITARROW, ItemID.MITHRIL_LITARROW,
			ItemID.STEEL_LITARROW, ItemID.IRON_LITARROW, ItemID.LITARROW).subList(firstArrow, metal.size());
		var unlit = List.of(ItemID.RUNE_UNLITARROW, ItemID.ADAMANT_UNLITARROW, ItemID.MITHRIL_UNLITARROW,
			ItemID.STEEL_UNLITARROW, ItemID.IRON_UNLITARROW, ItemID.UNLITARROW).subList(firstArrow, metal.size());
		if (equipped(packing.items, lit)) return reserve;
		var prepared = java.util.stream.Stream.concat(lit.stream(), unlit.stream())
			.filter(id -> packing.items.carried(id) > 0 || packing.items.banked(id) > 0).findFirst();
		if (prepared.isPresent())
		{
			packing.takeStack(prepared.get(), 1, "prepared fire arrow");
			return reserve;
		}
		var compatible = metal.subList(firstArrow, metal.size());
		if (equipped(packing.items, compatible)) return reserve;
		var arrow = compatible.stream().filter(id -> packing.items.carried(id) > 0 || packing.items.banked(id) > 0).findFirst();
		if (arrow.isPresent())
		{
			packing.takeStack(arrow.get(), 1, "compatible metal arrow");
			return reserve;
		}
		return reserve + questItemQuantity(packing, ItemID.BRONZE_ARROW, 1, "bronze arrow", "Buy unpoisoned arrows from a ranged shop");
	}

	private static List<Integer> passBows(int ranged)
	{
		var bows = new java.util.ArrayList<>(List.of(ItemID.SHORTBOW, ItemID.LONGBOW));
		if (ranged >= 5) bows.addAll(List.of(ItemID.OAK_SHORTBOW, ItemID.OAK_LONGBOW));
		if (ranged >= 20) bows.addAll(List.of(ItemID.WILLOW_SHORTBOW, ItemID.WILLOW_LONGBOW));
		if (ranged >= 30) bows.addAll(List.of(ItemID.MAPLE_SHORTBOW, ItemID.MAPLE_LONGBOW));
		if (ranged >= 40) bows.addAll(List.of(ItemID.YEW_SHORTBOW, ItemID.YEW_LONGBOW));
		if (ranged >= 50) bows.addAll(List.of(ItemID.MAGIC_SHORTBOW, ItemID.MAGIC_SHORTBOW_I, ItemID.MAGIC_LONGBOW));
		if (ranged >= 60) bows.add(ItemID.DARKBOW);
		return bows;
	}

	private static int regicideStill(TripPacking packing, RegionalRoute route, List<String> instructions)
	{
		int reserve = questItem(packing, ItemID.REGICIDE_ALCHEMY, "Big Book of Bangs", "Return to Lord Iorwerth");
		if (!route.regicideStillLoaded)
			reserve += questItem(packing, ItemID.REGICIDE_BARREL_TAR, "barrel of coal tar", "Fill an empty barrel at the Poison Waste");
		reserve += questItemQuantity(packing, ItemID.COAL, 20, "coal", "Mine coal at Mining 30 or unnote existing coal at Phials");
		reserve += questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from an herblore shop");
		if (packing.take(ItemID.REGICIDE_QUICKLIME_DUST, 1, "pot of quicklime") == 0)
		{
			reserve += questItem(packing, ItemID.POT_EMPTY, "empty pot", "Buy or take an empty pot");
			if (packing.take(ItemID.REGICIDE_QUICKLIME, 1, "quicklime") == 0)
			{
				reserve += questItemQuantity(packing, ItemID.LIMESTONE, 1, "limestone", "Mine limestone at Mining 10 near the Silvarea trail");
				reserve += takeOneOf(packing, ItemCollections.QUICKLIME_GLOVES.getItems(), ItemID.LEATHER_GLOVES,
					"gloves", "Wear full gloves when heating limestone", true);
			}
		}
		if (packing.take(ItemID.REGICIDE_SULPHAR_DUST, 1, "ground sulphur") == 0)
			reserve += questItem(packing, ItemID.REGICIDE_SULPHAR, "sulphur", "Pick sulphur up by the Poison Waste tar");
		instructions.add("Bring the coal unnoted to the still. Phials can unnote it for 5 coins each.");
		return reserve;
	}

	private static int regicideAssembly(TripPacking packing)
	{
		int reserve = questItem(packing, ItemID.REGICIDE_CLOTH, "strip of cloth", "Weave four balls of wool at a loom with base Crafting 10");
		if (packing.take(ItemID.REGICIDE_BARREL_LID, 1, "unfused barrel bomb") > 0) return reserve;
		if (packing.take(ItemID.REGICIDE_BARREL_NAPHTHA_SULPHAR_MIX, 1, "naphtha and sulphur mix") > 0)
			return reserve + questItem(packing, ItemID.REGICIDE_QUICKLIME_DUST, "pot of quicklime", "Grind quicklime into an empty pot");
		if (packing.take(ItemID.REGICIDE_BARREL_NAPHTHA_QUICKLIME_MIX, 1, "naphtha mix") == 0)
		{
			reserve += questItem(packing, ItemID.REGICIDE_BARREL_NAPHTHA, "barrel of naphtha", "Distil coal tar at the Rimmington still");
			reserve += questItem(packing, ItemID.REGICIDE_QUICKLIME_DUST, "pot of quicklime", "Grind quicklime into an empty pot");
		}
		return reserve + questItem(packing, ItemID.REGICIDE_SULPHAR_DUST, "ground sulphur", "Grind sulphur from the Poison Waste");
	}

	private static int fairyStaff(TripPacking packing, RegionalRoute route)
	{
		return route.diaryFairyTravel ? 0 : takeOneOf(packing, route.usableFairyStaves, ItemID.DRAMEN_STAFF,
			"dramen or lunar staff", "Craft a dramen staff from a branch below Entrana", true);
	}

	private static String fairyIngredientSource(int id)
	{
		switch (id)
		{
			case ItemID.WHITE_BERRIES: return "Pick white berries near the southern edge of the Isafdar forest, or grow them at Farming 59";
			case ItemID.MORTMYREPEAR: return "Cast Bloom with a blessed silver sickle near a bush in Mort Myre";
			case ItemID.MORTMYREBUDDINGSTEM: return "Cast Bloom with a blessed silver sickle beside a rotten branch in Mort Myre";
			case ItemID.MORTMYREMUSHROOM: return "Cast Bloom with a blessed silver sickle beside a rotten log in Mort Myre";
			case ItemID.NATURE_TALISMAN: return "Obtain from Guardians of the Rift rewards or monster drops";
			case ItemID.AVANTOE: return "Obtain grimy avantoe from monster drops and clean it, or have Zahur clean it";
			case ItemID.IRIT_LEAF: return "Obtain grimy irit from monster drops and clean it, or have Zahur clean it";
			case ItemID.BLUE_DRAGON_SCALE: return "Pick up a scale in Taverley Dungeon near the blue dragons";
			case ItemID.MOSQUITO_PROBOSCIS: return "Defeat mosquitoes spawned during Tai Bwo Wannai Cleanup";
			case ItemID.JANGERBERRIES: return "Collect jangerberries on the Ogre Island west of Yanille. Bring a rope";
			case ItemID.CACTUS_POTATO: return "Collect from the Kalphite Lair or grow a potato cactus at Farming 64";
			case ItemID.CRUSHED_GEMSTONE: return "Fail to cut an uncut opal, jade or red topaz";
			case ItemID.SNAPDRAGON: return "Trade 10 Brimhaven Agility Arena vouchers for a clean snapdragon";
			case ItemID.BUCKET_SUPERCOMPOST: return "Make supercompost in a compost bin using suitable produce";
			case ItemID.VOLENCIA_MOSS: return "Search rocks at the Karamja Jungle Mine after advancing Jungle Potion, then clean the moss at Herblore 3";
			case ItemID.BABYDRAGON_BONES: return "Collect bones dropped by a baby dragon";
			case ItemID.UNCUT_DIAMOND: return "Mine gem rocks or obtain an uncut diamond from a monster drop";
			case ItemID.RAW_CAVE_EEL: return "Catch cave eels at Fishing 38 in the Lumbridge Swamp Caves. Bring a light source";
			case ItemID.EDIBLE_SEAWEED: return "Pick up edible seaweed on Fossil Island or Mos Le'Harmless, or obtain it from monster drops";
			case ItemID.OYSTERSHELL: return "Pan for an oyster at the Digsite or catch one with a big fishing net";
			case ItemID.CHARCOAL: return "Buy charcoal from Jiminua's Jungle Store";
			case ItemID.RED_VINE_WORM: return "Dig by the red vines in McGrubor's Wood with a spade";
			case ItemID.SNAIL_CORPSE3: return "Collect a fat snail from bruise blamish, blood blamish or similar fat snails in Mort Myre";
			case ItemID.RED_SPIDERS_EGGS: return "Pick up red spiders' eggs in Varrock Sewers or Edgeville Dungeon";
			case ItemID.MORT_SLIMEY_EEL: return "Catch a slimy eel at Fishing 28 in Mort Myre or the Lumbridge Swamp Caves";
			case ItemID.GRAPES: return "Buy grapes from an unlocked Culinaromancer's Chest or collect them from the Cooks' Guild at Cooking 32";
			case ItemID.UNCUT_RUBY: return "Mine gem rocks or obtain an uncut ruby from a monster drop";
			case ItemID.TBWT_JOGRE_BONES: return "Collect a drop from a jogre";
			case ItemID.KING_WORM: return "Pick up a king worm in the north-west of the Tree Gnome Stronghold or in southern Taverley";
			case ItemID.SNAPE_GRASS: return "Pick up snape grass on the Hobgoblin Peninsula west of the Crafting Guild";
			case ItemID.LIME: return "Buy a lime from Funch's Fine Groceries in the Grand Tree";
			default: return "Check the ingredient in the quest guide";
		}
	}

	private static int trollCoins(TripPacking packing, int quantity, String source)
	{
		return coinBudget(packing, quantity, "coins", source);
	}

	private static int trollBoots(TripPacking packing)
	{
		var boots = ItemCollections.CLIMBING_BOOTS.getItems();
		if (equipped(packing.items, boots)) return 0;
		for (int id : boots)
		{
			if (packing.items.carried(id) > 0 || packing.items.banked(id) > 0)
			{
				packing.take(id, 1, "climbing boots");
				return 0;
			}
		}
		return trollCoins(packing, 12, "Buy climbing boots from Tenzing");
	}

	private static int trollPotion(TripPacking packing)
	{
		if (packing.take(ItemID.EADGAR_GROUND_TROLL_THISTLE_POTION, 1, "troll potion") > 0) return 0;
		int reserve = questItem(packing, ItemID.RANARRVIAL, "unfinished ranarr potion", "Use a clean ranarr on a vial of water at Herblore 25");
		if (packing.take(ItemID.EADGAR_GROUND_TROLL_THISTLE, 1, "ground troll thistle") > 0) return reserve;
		reserve += questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar", "Buy from an herblore shop");
		if (packing.take(ItemID.EADGAR_DRIED_TROLL_THISTLE, 1, "dried troll thistle") > 0) return reserve;
		packing.take(ItemID.EADGAR_TROLL_THISTLE, 1, "troll thistle");
		return reserve;
	}

	private static int goblinDyes(TripPacking packing, RegionalRoute route, int progress, List<String> instructions)
	{
		int coins = 0;
		int slots = 0;
		if (route.needsBlueMail() && progress < 5)
		{
			slots += remainingSupply(packing, ItemID.WOADLEAF, 2, "woad leaves", Action.OBTAIN,
				"Offer Wyson in Falador Park 20 coins for two leaves");
			coins += packing.items.carried(ItemID.WOADLEAF) + packing.items.banked(ItemID.WOADLEAF) >= 2 ? 5 : 25;
		}
		if (route.needsOrangeMail() && progress < 4)
		{
			if (packing.take(ItemID.REDDYE, 1, "red dye") == 0)
			{
				slots += remainingSupply(packing, ItemID.REDBERRIES, 3, "redberries", Action.OBTAIN, "Pick them south-east of Varrock");
				coins += 5;
			}
			if (packing.take(ItemID.YELLOWDYE, 1, "yellow dye") == 0)
			{
				slots += remainingSupply(packing, ItemID.ONION, 2, "onions", Action.OBTAIN, "Pick them at the farm north of Rimmington");
				coins += 5;
			}
		}
		slots += coinBudget(packing, coins, "coins", "For Wyson and Aggie");
		instructions.add("Ask Aggie in Draynor to make the missing dyes. Mix the red and yellow dyes to make orange.");
		return slots;
	}

	private static int ghostspeak(TripPacking packing)
	{
		return takeOneOf(packing, List.of(ItemID.AMULET_OF_GHOSTSPEAK, ItemID.AMULET_OF_GHOSTSPEAK_ENCHANTED),
			ItemID.AMULET_OF_GHOSTSPEAK, "Ghostspeak amulet", "Ask Father Urhney in Lumbridge Swamp for a replacement", true);
	}

	private static int portTokens(TripPacking packing, MorytaniaRoute route, int boat)
	{
		int entry = route.freePort || route.inPort() ? 0 : 2;
		if (entry + boat == 0) return 0;
		int held = packing.takeStack(ItemID.ECTOTOKEN, entry + boat, "ecto-token");
		if (held == entry + boat) return 0;
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.ECTOTOKEN, entry + boat - held, "ecto-token",
			"Earn five per Ectofuntus worship using a pot of bonemeal and a bucket of slime, then claim them from a Ghost disciple"));
		return held == 0 ? 1 : 0;
	}

	private static int priestEssence(TripPacking packing, MorytaniaRoute route, List<String> instructions)
	{
		int load = route.essenceLoad();
		int carriedRune = Math.min(load, packing.items.carried(ItemID.BLANKRUNE));
		int carriedPure = Math.min(load - carriedRune, packing.items.carried(ItemID.BLANKRUNE_HIGH));
		int addRune = Math.min(load - carriedRune - carriedPure, packing.items.banked(ItemID.BLANKRUNE));
		int addPure = Math.min(load - carriedRune - carriedPure - addRune, packing.items.banked(ItemID.BLANKRUNE_HIGH));
		packing.take(ItemID.BLANKRUNE, carriedRune + addRune, "rune essence");
		packing.take(ItemID.BLANKRUNE_HIGH, carriedPure + addPure, "pure essence");
		int missing = load - carriedRune - carriedPure - addRune - addPure;
		if (missing > 0)
		{
			String source = packing.items.ironman ? route.canMineEssence ? "Ask Aubury to teleport you to the essence mine"
				: "Finish Rune Mysteries to mine essence with Aubury" : "Buy rune or pure essence at the Grand Exchange";
			packing.entries.add(new Entry(packing.items.ironman ? Action.OBTAIN : Action.BUY,
				ItemID.BLANKRUNE, missing, "unnoted rune or pure essence", source));
		}
		instructions.add("Drezel needs " + route.essenceRemaining() + " more. "
			+ (load == 0 ? "Free an inventory slot before gathering essence." : "Bring up to " + load + " unnoted essence in this load."));
		return missing;
	}

	private static int ritualMeat(TripPacking packing, int raw, int enchanted, String label, String source)
	{
		return packing.take(enchanted, 1, "enchanted " + label) > 0 ? 0 : questItem(packing, raw, "raw " + label, source);
	}

	private static int jungleHerb(TripPacking packing, int clean, int grimy, String label, String source)
	{
		return takeOneOf(packing, List.of(clean, grimy), grimy, label, source, false);
	}

	private static int absentSlots(Snapshot items, int... ids)
	{
		return (int) java.util.Arrays.stream(ids).filter(id -> items.carried(id) == 0).count();
	}

	private static int favourBar(TripPacking packing, int id, int quantity, String label)
	{
		return remainingSupply(packing, id, quantity, label, packing.items.ironman ? Action.OBTAIN : Action.BUY, "");
	}

	private static int repairVaneBar(TripPacking packing, int part, int bar, String label)
	{
		return packing.take(part, 1, "broken vane part") > 0 ? favourBar(packing, bar, 1, label) : 0;
	}

	private static int crystalChime(TripPacking packing)
	{
		return questItem(packing, ItemID.CRYSTAL_CHIME, "crystal chime",
			"Sing the crystal chime seed at the storeroom's singing bowl");
	}

	private static List<Integer> grappleCrossbows(int ranged)
	{
		var crossbows = new java.util.ArrayList<>(List.of(ItemID.XBOWS_CROSSBOW_BRONZE, ItemID.CROSSBOW));
		int[] ids = {ItemID.XBOWS_CROSSBOW_BLURITE, ItemID.XBOWS_CROSSBOW_IRON, ItemID.DTTD_BONE_CROSSBOW,
			ItemID.XBOWS_CROSSBOW_STEEL, ItemID.XBOWS_CROSSBOW_MITHRIL, ItemID.XBOWS_CROSSBOW_ADAMANTITE,
			ItemID.XBOWS_CROSSBOW_RUNITE, ItemID.ACB, ItemID.XBOWS_CROSSBOW_DRAGON, ItemID.DRAGONHUNTER_XBOW,
			ItemID.ZARYTE_XBOW};
		int[] minimum = {16, 26, 28, 31, 36, 46, 61, 70, 64, 70, 80};
		for (int index = 0; index < ids.length; index++)
		{
			if (ranged >= minimum[index])
			{
				crossbows.add(ids[index]);
			}
		}
		return crossbows;
	}

	private static int emissaryRobes(TripPacking packing)
	{
		String source = "Recover the disguise from the chest in the Tower of Ascension";
		return takeOneOf(packing, List.of(ItemID.VMQ3_CULTIST_HOOD), ItemID.VMQ3_CULTIST_HOOD, "Emissary hood", source, true)
			+ takeOneOf(packing, List.of(ItemID.VMQ3_CULTIST_ROBE_TOP), ItemID.VMQ3_CULTIST_ROBE_TOP, "Emissary top", source, true)
			+ takeOneOf(packing, List.of(ItemID.VMQ3_CULTIST_ROBE_BOTTOM), ItemID.VMQ3_CULTIST_ROBE_BOTTOM, "Emissary bottom", source, true)
			+ takeOneOf(packing, List.of(ItemID.VMQ3_CULTIST_SANDALS), ItemID.VMQ3_CULTIST_SANDALS, "Emissary sandals", source, true);
	}

	private static int remainingSupply(TripPacking packing, int id, int quantity, String name, Action action, String source)
	{
		int missing = quantity - packing.take(id, quantity, name);
		if (missing > 0)
		{
			packing.entries.add(new Entry(action, id, missing, name, source));
		}
		return missing;
	}

	private static int remainingStackSupply(TripPacking packing, int id, int quantity, String name, Action action, String source)
	{
		int taken = packing.takeStack(id, quantity, name);
		if (taken == quantity) return 0;
		packing.entries.add(new Entry(action, id, quantity - taken, name, source));
		return taken == 0 ? 1 : 0;
	}

	static Pack gnomePack(Snapshot items, LumbridgeTrip.Stop stop, GnomeRoute gnome)
	{
		if (MonkeyRoute.supports(stop))
		{
			return monkeyPack(items, stop, gnome.monkey);
		}
		var packing = new TripPacking(items);
		var instructions = new java.util.ArrayList<String>();
		int reserve = 0;
		switch (stop.ordinal())
		{
			case CheckpointId.TREE_LOGS:
				int missing = 6 - packing.take(ItemID.LOGS, 6, "ordinary logs");
				if (missing > 0)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.LOGS, missing, "ordinary logs",
						"Chop the nearby ordinary trees with an axe"));
					reserve = missing + takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE, "axe",
						"Obtain an axe or bring six ordinary logs", true);
				}
				break;
			case CheckpointId.TREE_TRACKERS:
				reserve = 1;
				break;
			case CheckpointId.TREE_FIRST_ORB:
				reserve = questItem(packing, ItemID.ORB_OF_PROTECTION, "first orb", "Check the chest in the Khazard stronghold");
				break;
			case CheckpointId.TREE_WARLORD:
				reserve = 1;
				instructions.add("Bring food and gear for the Khazard warlord. A ranged or magic safespot is available.");
				break;
			case CheckpointId.TREE_REWARD:
				reserve = questItem(packing, ItemID.ORBS_OF_PROTECTION, "stolen orbs", "Recover the orbs after defeating the Khazard warlord");
				break;
			case CheckpointId.GRAND_START:
				reserve = 2;
				break;
			case CheckpointId.GRAND_HAZELMERE:
				reserve = questItem(packing, ItemID.GRANDTREE_TRANSLATIONBOOK, "translation book", "Speak to King Narnode")
					+ questItem(packing, ItemID.GRANDTREE_BARKSAMPLE, "bark sample", "Speak to King Narnode");
				break;
			case CheckpointId.GRAND_REPORT:
				reserve = questItem(packing, ItemID.GRANDTREE_SCROLL, "Hazelmere's message", "Speak to Hazelmere");
				break;
			case CheckpointId.GRAND_SHIPYARD:
				reserve = 1;
				break;
			case CheckpointId.GRAND_ANITA:
				if (gnome.village != net.runelite.api.QuestState.FINISHED)
				{
					instructions.add("Use Femi at the Stronghold gate. Bring 1,000 coins if you previously refused to help.");
				}
				reserve = 1 + questItem(packing, ItemID.GRANDTREE_ORDER, "lumber order", "Recover the order from the shipyard foreman");
				break;
			case CheckpointId.GRAND_PLANS:
				reserve = 1 + questItem(packing, ItemID.GRANDTREE_GLOUGHSKEY, "Glough's key", "Visit Anita in her house");
				break;
			case CheckpointId.GRAND_TWIGS:
				reserve = 4 + questItem(packing, ItemID.GRANDTREE_INVASIONPLANS, "invasion plans", "Search Glough's chest");
				break;
			case CheckpointId.GRAND_WATCHTOWER:
				instructions.add("Bring any remaining T-U-Z-O twigs. The guide checks which ones you still need to place.");
				break;
			case CheckpointId.GRAND_DEMON:
				instructions.add("Bring food and combat gear for the Black demon. The guide marks a safespot for ranged or magic.");
				break;
			case CheckpointId.GRAND_STONE:
				reserve = questItem(packing, ItemID.GRANDTREE_DACONIAROCK, "Daconia rock", "Search the roots in the tunnels after speaking to King Narnode");
				break;
			case CheckpointId.FALL_BOOK:
				reserve = 1 + questItem(packing, ItemID.ROPE, "rope", "Buy from the Ardougne general store");
				break;
			case CheckpointId.FALL_PEBBLE:
				reserve = 2;
				instructions.add("Bring food for the village dungeon.");
				break;
			case CheckpointId.FALL_TOMB:
				reserve = 2 + questItem(packing, ItemID.GLARIALS_PEBBLE_WATERFALL_QUEST, "Glarial's pebble",
					"Ask Golrie for the pebble in the village dungeon");
				instructions.add(items.bankAccess
					? "Store weapons, armour, runes, ammunition and logs before entering the tomb. Keep the pebble and food."
					: "The tomb excludes weapons, armour, runes, ammunition and logs. Arrange storage before you go.");
				break;
			case CheckpointId.FALL_ENTRY:
				reserve = 1 + questItem(packing, ItemID.ROPE, "rope", "Buy from the Ardougne general store");
				if (!equipped(items, List.of(ItemID.GLARIALS_AMULET_WATERFALL_QUEST)))
				{
					reserve += questItem(packing, ItemID.GLARIALS_AMULET_WATERFALL_QUEST, "Glarial's amulet",
						"Search the chest in Glarial's Tomb");
				}
				reserve += questItem(packing, ItemID.GLARIALS_URN_FULL_WATERFALL_QUEST, "Glarial's urn",
					"Search the coffin in Glarial's Tomb");
				reserve += takeRunes(packing, ItemID.AIRRUNE, 6, "air runes");
				reserve += takeRunes(packing, ItemID.WATERRUNE, 6, "water runes");
				reserve += takeRunes(packing, ItemID.EARTHRUNE, 6, "earth runes");
				break;
			case CheckpointId.FALL_PILLARS:
				instructions.add("Use the actual runes on the pillars. If you have already started, check which pillars still need runes.");
				break;
			case CheckpointId.FALL_CHALICE:
				reserve = 5 + questItem(packing, ItemID.GLARIALS_URN_FULL_WATERFALL_QUEST, "Glarial's urn",
					"Search the coffin in Glarial's Tomb");
				break;
			case CheckpointId.EYES_REPAIR:
				reserve += questItem(packing, ItemID.OAK_LOGS, "oak log", "Chop an oak tree at Woodcutting 15");
				reserve += questItem(packing, ItemID.MAPLE_LOGS, "maple log", items.ironman
					? "Chop a maple at Woodcutting 45 or use a confirmed reward source" : "Buy a maple log or chop a maple tree");
				reserve += takeOneOf(packing, ItemCollections.HAMMER.getItems(), ItemID.HAMMER, "hammer",
					"Buy a hammer from a general store", true);
				reserve += takeOneOf(packing, ItemCollections.SAW.getItems(), ItemID.POH_SAW, "saw",
					"Buy a saw from a sawmill operator", true);
				if (items.carried(ItemID.EYEGLO_MAGIC_GLUE) > 0 || items.banked(ItemID.EYEGLO_MAGIC_GLUE) > 0)
				{
					packing.take(ItemID.EYEGLO_MAGIC_GLUE, 1, "magic glue");
				}
				else
				{
					if (items.carried(ItemID.ICS_LITTLE_SAP_BUCKET) + items.banked(ItemID.ICS_LITTLE_SAP_BUCKET) == 0)
					{
						reserve += questItem(packing, ItemID.KNIFE, "knife", "Buy a knife from a general store")
							+ questItem(packing, ItemID.BUCKET_EMPTY, "empty bucket", "Buy an empty bucket from a general store");
					}
					reserve += questItem(packing, ItemID.ICS_LITTLE_SAP_BUCKET, "bucket of sap",
						"Use a knife on an evergreen tree while carrying an empty bucket");
					if (items.carried(ItemID.EYEGLO_GROUND_MUD_RUNES) > 0 || items.banked(ItemID.EYEGLO_GROUND_MUD_RUNES) > 0)
					{
						packing.take(ItemID.EYEGLO_GROUND_MUD_RUNES, 1, "ground mud rune");
					}
					else
					{
						reserve += questItem(packing, ItemID.MUDRUNE, "mud rune", items.ironman
							? "Buy with Mage Training Arena points or craft at Runecraft 13. At the Earth Altar, use a water talisman with pure essence and water runes. Bring access to the altar."
							: "Buy a mud rune at the Grand Exchange");
						reserve += questItem(packing, ItemID.PESTLE_AND_MORTAR, "pestle and mortar",
							"Buy from a Herblore shop");
					}
				}
				break;
			case CheckpointId.EYES_MACHINE:
				instructions.add("Leave about eight inventory spaces for the machine discs and exchanges.");
				reserve = 8;
				break;
			case CheckpointId.EYES_CREATURES:
				instructions.add("Bring a weapon to kill six creatures with 1 hitpoint each.");
				break;
			default:
				break;
		}
		packing.cookingSlots = reserve;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent(), instructions);
	}

	private static Pack monkeyPack(Snapshot items, LumbridgeTrip.Stop stop, MonkeyRoute monkey)
	{
		var packing = new TripPacking(items);
		var instructions = new java.util.ArrayList<String>();
		int reserve = 0;
		switch (stop.ordinal())
		{
			case CheckpointId.MM_START:
				reserve = 1;
				break;
			case CheckpointId.MM_SHIPYARD:
				reserve = questItem(packing, ItemID.MM_GNOME_ROYAL_SEAL, "Gnome royal seal", "Ask King Narnode for the seal");
				instructions.add("Collect Karamjan monkey bones or a monkey corpse nearby for the later greegree.");
				break;
			case CheckpointId.MM_ORDERS:
				reserve = 1;
				break;
			case CheckpointId.MM_DAERO:
				reserve = questItem(packing, ItemID.MM_NARNODE_ORDERS, "Narnode's orders", "Ask King Narnode for another copy");
				break;
			case CheckpointId.MM_CROSSING:
			case CheckpointId.MM_GARKOR:
			case CheckpointId.MM_AMULET_PARTS:
				reserve = stop == LumbridgeTrip.Stop.MM_AMULET_PARTS ? 2 : 0;
				instructions.add("Bring food, poison protection and a usable exit teleport. Prayer protection helps on Ape Atoll.");
				if (stop != LumbridgeTrip.Stop.MM_AMULET_PARTS)
					packing.take(ItemID.LOCKPICK, 1, "optional lockpick for the jail escape");
				break;
			case CheckpointId.MM_BAR:
				if (monkey.inZooknockTunnel())
				{
					instructions.add("Check the quest journal for the parts you have already given to Zooknock.");
				}
				else
				{
					reserve += questItem(packing, ItemID.GOLD_BAR, "gold bar", "Smelt gold ore at Smithing 40 or use a quest reward");
					reserve += questItem(packing, ItemID.MM_MONKEY_DENTURES, "monkey dentures", "Search the crate in Marim");
					reserve += questItem(packing, ItemID.MM_MONKEY_AMULET_MOULD, "M'amulet mould", "Search the cave under the Marim crate");
				}
				instructions.add("Bring food and poison protection for the tunnel.");
				break;
			case CheckpointId.MM_AMULET:
				if (items.carried(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING) > 0
					|| items.banked(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING) > 0)
				{
					packing.take(ItemID.MM_AMULET_OF_MONKEY_SPEAK_WITHOUT_STRING, 1, "unstrung M'speak amulet");
				}
				else
				{
					reserve = questItem(packing, ItemID.MM_ENCHANTED_GOLD_BAR, "enchanted gold bar", "Collect it from Zooknock");
					reserve += questItem(packing, ItemID.MM_MONKEY_AMULET_MOULD, "M'amulet mould", "Recover it from the cave under the Marim crate");
				}
				reserve += questItem(packing, ItemID.BALL_OF_WOOL, "ball of wool", "Spin wool or buy a ball of wool from a general store");
				break;
			case CheckpointId.MM_TALISMAN:
				reserve = bringMonkeyAmulet(packing);
				int missing = 5 - packing.take(ItemID.BANANA, 5, "banana");
				if (missing > 0)
				{
					packing.entries.add(new Entry(Action.OBTAIN, ItemID.BANANA, missing, "banana", "Pick them near the Monkey Child"));
					reserve += missing;
				}
				break;
			case CheckpointId.MM_GREEGREE:
				if (monkey.inZooknockTunnel())
				{
					instructions.add("Check the quest journal for any materials already handed to Zooknock.");
				}
				else
				{
					reserve += questItem(packing, ItemID.MM_MONKEY_TALISMAN, "monkey talisman", "Ask the Monkey Child for his talisman");
					reserve += takeOneOf(packing, List.of(ItemID.MM_NORMAL_MONKEY_BONES, ItemID.TBWT_MONKEY_CORPSE),
						ItemID.MM_NORMAL_MONKEY_BONES, "Karamjan monkey remains", "Collect ordinary monkey bones or a corpse on Karamja", false);
				}
				break;
			case CheckpointId.MM_ZOO:
			case CheckpointId.MM_AUDIENCE:
			case CheckpointId.MM_SIGIL:
				reserve = bringMonkeyAmulet(packing);
				if (!equipped(items, List.of(ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_MONKEY)))
				{
					reserve += questItem(packing, ItemID.MM_MONKEY_GREEGREE_FOR_NORMAL_MONKEY, "Karamjan greegree",
						"Bring regular monkey remains and a talisman to Zooknock");
				}
				// A forced transformation can drop the equipped greegree if there is no room.
				if (stop == LumbridgeTrip.Stop.MM_ZOO || stop == LumbridgeTrip.Stop.MM_SIGIL)
				{
					reserve += 2;
				}
				else
				{
					if (monkey.walksZooMonkeyToDaero())
						instructions.add("Walk to Daero in the Stronghold and use the route through Crash Island. Teleports lose the monkey.");
				}
				break;
			case CheckpointId.MM_DEMON:
				if (!monkey.inDemonArena())
				{
					reserve = questItem(packing, ItemID.MM_SIGIL, "10th squad sigil", "Recover a lost sigil from Waymottin in Ape Atoll Dungeon");
				}
				instructions.add("Bring food and combat gear. Prepare outside the arena before wearing the sigil.");
				break;
			case CheckpointId.MM_REWARD:
				reserve = 3 + (items.carried(ItemID.COINS) > 0 ? 0 : 1);
				instructions.add("Daero offers a separate optional quest XP reward. Both choices grant Defence XP.");
				break;
			default:
				break;
		}
		packing.cookingSlots = reserve;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent(), instructions);
	}

	private static int bringMonkeyAmulet(TripPacking packing)
	{
		return equipped(packing.items, List.of(ItemID.MM_AMULET_OF_MONKEY_SPEAK)) ? 0
			: questItem(packing, ItemID.MM_AMULET_OF_MONKEY_SPEAK, "M'speak amulet", "Make and string the amulet at the Temple of Marimbo");
	}

	static Pack kingdomPack(Snapshot items, LumbridgeTrip.Stop stop, KingdomRoute kingdom)
	{
		var packing = new TripPacking(items);
		var instructions = new java.util.ArrayList<String>();
		int reserve = 0;
		switch (stop.ordinal())
		{
			case CheckpointId.DIV_SEARCH_HOME:
			case CheckpointId.DIV_DIARY:
			case CheckpointId.DIV_EGG:
				reserve = 1;
				break;
			case CheckpointId.DIV_JUDGE:
				instructions.add("Bring food and a melee weapon for the Judge of Yama.");
				break;
			case CheckpointId.DIV_READ_DIARY:
				if (kingdom.progress == 34)
				{
					reserve = questItem(packing, ItemID.AKD_ROSE_DIARY, "Rose's diary",
						"Recover the diary from the Historical Archive display case");
				}
				break;
			case CheckpointId.DIV_FORTHOS:
				reserve = 1;
				if (kingdom.progress < 46)
				{
					reserve += takeOneOf(packing, ItemCollections.AXES.getItems(), ItemID.BRONZE_AXE,
						"axe", "Take an axe you can use to cut the Forthos vines", true);
				}
				break;
			case CheckpointId.DIV_ICE:
				reserve = 1;
				instructions.add("Bring combat gear for the assassin and a Fire Bolt or stronger fire spell for the ice.");
				if (kingdom.progress <= 60)
				{
					if (!equipped(items, ItemCollections.AIR_STAFF.getItems()))
					{
						reserve += takeRunes(packing, ItemID.AIRRUNE, 3, "air runes");
					}
					if (!equipped(items, ItemCollections.FIRE_STAFF.getItems()))
					{
						reserve += takeRunes(packing, ItemID.FIRERUNE, 4, "fire runes");
					}
					reserve += takeRunes(packing, ItemID.CHAOSRUNE, 1, "chaos rune");
				}
				break;
			case CheckpointId.DIV_STATUES:
				reserve = 1;
				break;
			case CheckpointId.DIV_TEMPLE:
				if (kingdom.progress == 90)
				{
					reserve = questItem(packing, ItemID.AKD_LIZARDMAN_EGG, "lizardman egg",
						"Collect an egg from the Kebos Lowlands nest");
				}
				else if (kingdom.progress == 92)
				{
					reserve = questItem(packing, ItemID.AKD_LIZARDMAN_KEY, "damp key", "Speak to Kaht B'alam");
				}
				break;
			case CheckpointId.DIV_XAMPHUR:
				instructions.add("Bring food and ranged or melee gear for Xamphur. Avoid falling hands and Marks of Darkness.");
				break;
			case CheckpointId.DIV_SHIELDING:
				int stage = kingdom.houseProgress(KingdomRoute.House.ARCEUUS);
				if (stage <= 4)
				{
					reserve += questItem(packing, ItemID.AKD_BROKEN_REDIRECTOR, "broken redirector",
						"Speak to Lord Arceuus at Xeric's Lookout");
				}
				if (items.carried(ItemID.AKD_SULPHUR_POTION) + items.banked(ItemID.AKD_SULPHUR_POTION) > 0)
				{
					packing.take(ItemID.AKD_SULPHUR_POTION, 1, "sulphur potion");
				}
				else
				{
					reserve += takeOneOf(packing, List.of(ItemID._3DOSE1DEFENSE, ItemID._4DOSE1DEFENSE),
						ItemID._3DOSE1DEFENSE, "Defence potion (3) or (4)", items.ironman
							? "Make a Defence potion with ranarr weed and white berries"
							: "Buy or make a Defence potion", false);
					reserve += questItem(packing, ItemID.LOVAKENGJ_SULPHUR, "volcanic sulphur",
						"Mine volcanic sulphur at the Lovakengj sulphur mine");
				}
				break;
			case CheckpointId.DIV_DOORS:
				reserve = questItem(packing, ItemID.AKD_SHIELDING_POTION, "shielding potion", "Return to Kaal-Mej-San");
				break;
			case CheckpointId.DIV_RESCUE:
			case CheckpointId.DIV_DECLARATION:
				instructions.add("Bring a usable weapon and food for the fight.");
				reserve = stop == LumbridgeTrip.Stop.DIV_DECLARATION ? 1 : 0;
				break;
			case CheckpointId.DIV_NULLIFIER:
				reserve += questItem(packing, ItemID.MOLTEN_GLASS, "molten glass",
					"Use soda ash and a bucket of sand at a furnace");
				reserve += questItem(packing, ItemID.ARCEUUS_ESSENCE_BLOCK_DARK, "dark essence block",
					"Take a pickaxe and chisel to the Arceuus essence mine, then darken a block at the Dark Altar");
				break;
			case CheckpointId.DIV_CHASM:
				reserve = questItem(packing, ItemID.AKD_DARK_NULLIFIER, "dark nullifier", "Return to Mori");
				break;
			case CheckpointId.DIV_JOURNAL:
				reserve = 1;
				break;
			case CheckpointId.DIV_LOVA_REPORT:
				reserve = questItem(packing, ItemID.AKD_COUNCIL_DECLARATION, "council declaration",
					"Ask Jorra for another declaration at the Graveyard of Heroes");
				break;
			case CheckpointId.DIV_SHAYZIEN_REPORT:
				reserve = questItem(packing, ItemID.AKD_SHAYZIEN_JOURNAL, "Shayzien journal",
					"Recover the journal from the chest under the Hosidius vinery");
				break;
			case CheckpointId.DIV_FINISH:
				reserve = 3;
				instructions.add("Each lamp gives 10,000 XP to a skill at base level 40. The second depends on the earlier Architectural Alliance claim.");
				break;
			default:
				break;
		}
		packing.cookingSlots = reserve;
		packing.finish(true);
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent(), instructions);
	}

	private static boolean equipped(Snapshot items, List<Integer> ids)
	{
		return items.equipment.stream().anyMatch(item -> ids.contains(item.itemId));
	}

	private static int takeRunes(TripPacking packing, int id, int amount, String label)
	{
		return remainingStackSupply(packing, id, amount, label, Action.BUY, "Buy from a rune shop");
	}

	private static int takeOneOf(TripPacking packing, List<Integer> ids, int fallback, String label, String source,
		boolean allowEquipped)
	{
		return takeOneOf(packing, ids, fallback, label, source, allowEquipped, Action.OBTAIN);
	}

	private static int takeOneOf(TripPacking packing, List<Integer> ids, int fallback, String label, String source,
		boolean allowEquipped, Action missing)
	{
		if (allowEquipped && equipped(packing.items, ids))
		{
			return 0;
		}
		var carried = ids.stream().filter(id -> packing.items.carried(id) > 0).findFirst();
		var available = carried.or(() -> ids.stream().filter(id -> packing.items.banked(id) > 0).findFirst());
		if (available.isPresent())
		{
			packing.take(available.get(), 1, label);
			return 0;
		}
		packing.entries.add(new Entry(missing, fallback, 1, label, source));
		return 1;
	}

	private static int takePickaxe(TripPacking packing, int mining)
	{
		return takePickaxe(packing, mining, "Take a pickaxe you can use at your Mining level");
	}

	private static int takePickaxe(TripPacking packing, int mining, String source)
	{
		var tiers = List.of(ItemID.BRONZE_PICKAXE, ItemID.IRON_PICKAXE, ItemID.STEEL_PICKAXE, ItemID.BLACK_PICKAXE,
			ItemID.MITHRIL_PICKAXE, ItemID.ADAMANT_PICKAXE, ItemID.RUNE_PICKAXE);
		int[] levels = {1, 1, 6, 11, 21, 31, 41};
		var usable = new java.util.ArrayList<Integer>();
		for (int index = 0; index < levels.length; index++)
		{
			if (mining >= levels[index])
			{
				usable.add(tiers.get(index));
			}
		}
		if (packing.items.equipment.stream().anyMatch(item -> usable.contains(item.itemId)))
		{
			return 0;
		}
		for (int id : usable)
		{
			if (packing.items.carried(id) > 0)
			{
				packing.take(id, 1, "usable pickaxe");
				return 0;
			}
		}
		for (int id : usable)
		{
			if (packing.items.banked(id) > 0)
			{
				packing.take(id, 1, "usable pickaxe");
				return 0;
			}
		}
		packing.entries.add(new Entry(Action.OBTAIN, ItemID.BRONZE_PICKAXE, 1, "usable pickaxe", source));
		return 1;
	}

	private static int questItem(TripPacking packing, int id, String name, String source)
	{
		if (packing.take(id, 1, name) > 0)
		{
			return 0;
		}
		packing.entries.add(new Entry(Action.OBTAIN, id, 1, name, source));
		return 1;
	}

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
					packing.vessel(ItemID.BUCKET_EMPTY, "bucket", "Pick up from the Lumbridge Castle cellar",
						ItemID.BUCKET_MILK, "bucket of milk", "Fill at the dairy cow");
				}
			}
			if ((delivered & FLOUR_DELIVERED) == 0 && packing.take(ItemID.POT_FLOUR, 1, "pot of flour") == 0)
			{
					packing.vessel(ItemID.POT_EMPTY, "pot", "Pick up from the Lumbridge Castle kitchen table",
						ItemID.POT_FLOUR, "pot of flour", "Gather grain and mill it");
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
		return new Pack(packing.entries, packing.reserve, packing.deposit, items.bank.isPresent(), List.of());
	}
}
