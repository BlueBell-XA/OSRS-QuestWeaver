/*
 * Copyright (c) 2023, Zoinkwiz <https://github.com/Zoinkwiz>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.questhelper.managers;

import net.runelite.api.Item;

import javax.inject.Singleton;
import java.util.Arrays;

/** Publishes observed bank contents for guide item checks. Pending group edits stay private to the session. */
@Singleton
public class QuestBankManager
{
	private static final int INVENTORY_SIZE = 28;
	private static final int INVENTORY_EVENTS_BEFORE_DISCARD = 2;
	private static final Item EMPTY_SLOT = new Item(-1, 0);

	private Item[] pendingGroupStorage;
	private Item[] pendingGroupInventory;
	private int inventoryChangeEvents;

	public void observeBank(Item[] items)
	{
		QuestContainerManager.getBankData().update(items);
	}

	public void observeGroupStorage(Item[] items, boolean editing)
	{
		if (editing)
		{
			pendingGroupStorage = items == null ? null : items.clone();
		}
		else
		{
			discardGroupEdit();
			QuestContainerManager.getGroupStorageData().update(items);
		}
	}

	public void observeGroupInventory(Item[] items)
	{
		if (items.length > INVENTORY_SIZE)
		{
			discardGroupEdit();
			return;
		}
		inventoryChangeEvents = 0;
		pendingGroupInventory = Arrays.copyOf(items, INVENTORY_SIZE);
		Arrays.fill(pendingGroupInventory, items.length, INVENTORY_SIZE, EMPTY_SLOT);
	}

	/** A group edit can produce a player inventory event before the committed inventory arrives. */
	public void observePlayerInventory(Item[] items)
	{
		if (pendingGroupStorage == null || pendingGroupInventory == null)
		{
			return;
		}
		if (Arrays.equals(items, pendingGroupInventory))
		{
			QuestContainerManager.getGroupStorageData().update(pendingGroupStorage);
			discardGroupEdit();
		}
		else if (++inventoryChangeEvents >= INVENTORY_EVENTS_BEFORE_DISCARD)
		{
			discardGroupEdit();
		}
	}

	public void clearBanks()
	{
		discardGroupEdit();
		QuestContainerManager.getBankData().clear();
		QuestContainerManager.getGroupStorageData().clear();
	}

	public void clearSession()
	{
		discardGroupEdit();
		QuestContainerManager.clear();
	}

	private void discardGroupEdit()
	{
		pendingGroupStorage = null;
		pendingGroupInventory = null;
		inventoryChangeEvents = 0;
	}
}
