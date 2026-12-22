package com.questhelper.managers;

import com.questhelper.requirements.item.ItemRequirement;
import java.util.Arrays;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuestBankManagerTest
{
	private final QuestBankManager banks = new QuestBankManager();
	private final ItemRequirement wool = new ItemRequirement("Wool", ItemID.WOOL);

	@BeforeEach
	@AfterEach
	void clearSession()
	{
		banks.clearSession();
	}

	@Test
	void cachedRequirementsFollowRepeatedBankObservationsAndSessionReset()
	{
		var observed = new Item[]{new Item(ItemID.WOOL, 3)};
		banks.observeBank(observed);
		assertEquals(3, woolInBank());
		observed[0] = new Item(ItemID.WOOL, 9);
		QuestContainerManager.getBankData().getItems()[0] = new Item(ItemID.WOOL, 12);
		assertEquals(3, QuestContainerManager.getBankData().getItems()[0].getQuantity());

		// Several observations can arrive during the same game tick.
		banks.observeBank(new Item[]{new Item(ItemID.WOOL, 1)});
		assertEquals(1, woolInBank());
		banks.clearSession();
		assertEquals(0, woolInBank(), "The same guide must not keep counts from the prior profile");
		banks.observeBank(new Item[]{new Item(ItemID.WOOL, 2)});
		assertEquals(2, woolInBank());
	}

	@Test
	void groupStoragePublishesOnceTheMatchingPlayerInventoryArrives()
	{
		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 1)}, false);
		assertEquals(1, woolInGroupStorage());
		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 7)}, true);
		banks.observeGroupInventory(new Item[]{new Item(ItemID.BRONZE_AXE, 1)});
		banks.observePlayerInventory(inventory(ItemID.BRONZE_PICKAXE));
		assertEquals(1, woolInGroupStorage());

		banks.observePlayerInventory(inventory(ItemID.BRONZE_AXE));
		assertEquals(7, woolInGroupStorage());
		assertEquals(ItemID.WOOL, QuestContainerManager.getGroupStorageData().getItems()[0].getId());
		long committed = QuestContainerManager.getGroupStorageData().getSnapshot().getRevision();
		banks.observePlayerInventory(inventory(ItemID.BRONZE_AXE));
		assertEquals(committed, QuestContainerManager.getGroupStorageData().getSnapshot().getRevision());
	}

	@Test
	void profileResetForgetsUncommittedGroupEditsEvenWithAnIdenticalInventory()
	{
		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 4)}, false);
		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 6)}, true);
		banks.observeGroupInventory(new Item[]{new Item(ItemID.BRONZE_AXE, 1)});
		assertEquals(4, woolInGroupStorage());

		banks.clearSession();
		banks.observePlayerInventory(inventory(ItemID.BRONZE_AXE));
		assertEquals(0, woolInGroupStorage());
		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 2)}, false);
		assertEquals(2, woolInGroupStorage());
	}

	@Test
	void staleGroupEditsCannotOverwriteAFreshBankObservation()
	{
		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 6)}, true);
		banks.observeGroupInventory(new Item[]{new Item(ItemID.BRONZE_AXE, 1)});
		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 2)}, false);
		banks.observePlayerInventory(inventory(ItemID.BRONZE_AXE));
		assertEquals(2, woolInGroupStorage());

		banks.observeGroupStorage(new Item[]{new Item(ItemID.WOOL, 8)}, true);
		banks.observeGroupInventory(new Item[]{new Item(ItemID.BRONZE_AXE, 1)});
		banks.observePlayerInventory(inventory(ItemID.BRONZE_PICKAXE));
		banks.observePlayerInventory(inventory(ItemID.WOOL));
		banks.observePlayerInventory(inventory(ItemID.BRONZE_AXE));
		assertEquals(2, woolInGroupStorage());
	}

	private int woolInBank()
	{
		return wool.checkTotalMatchesInContainers(QuestContainerManager.getBankData());
	}

	private int woolInGroupStorage()
	{
		return wool.checkTotalMatchesInContainers(QuestContainerManager.getGroupStorageData());
	}

	private static Item[] inventory(int firstItem)
	{
		var items = new Item[28];
		Arrays.fill(items, new Item(-1, 0));
		items[0] = new Item(firstItem, 1);
		return items;
	}
}
