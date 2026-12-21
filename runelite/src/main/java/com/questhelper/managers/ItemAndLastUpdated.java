/*
 * Copyright (c) 2024, Zoinkwiz <https://github.com/Zoinkwiz>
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

import com.questhelper.requirements.item.TrackedContainers;
import lombok.Getter;
import net.runelite.api.Item;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;

/** Publishes a container observation and its cache revision together. */
public class ItemAndLastUpdated
{
	private static final AtomicLong NEXT_REVISION = new AtomicLong();
	private static final Item[] EMPTY = new Item[0];

	@Getter
	private final TrackedContainers containerType;

	@Getter
	private volatile Snapshot snapshot = new Snapshot(EMPTY);

	public ItemAndLastUpdated(TrackedContainers containerType)
	{
		this.containerType = containerType;
	}

	public void update(Item[] items)
	{
		snapshot = new Snapshot(items == null ? EMPTY : items.clone());
	}

	public void clear()
	{
		snapshot = new Snapshot(EMPTY);
	}

	public void add(int itemId, int itemQuantity)
	{
		Item[] existing = snapshot.items;
		Item[] items = Arrays.copyOf(existing, existing.length + 1);
		items[existing.length] = new Item(itemId, itemQuantity);
		snapshot = new Snapshot(items);
	}

	public void removeByItemID(int itemId)
	{
		Item[] items = Arrays.stream(snapshot.items).filter(item -> item.getId() != itemId).toArray(Item[]::new);
		snapshot = new Snapshot(items);
	}

	public Item[] getItems()
	{
		return snapshot.getItems();
	}

	public static final class Snapshot
	{
		@Getter
		private final long revision = NEXT_REVISION.incrementAndGet();
		private final Item[] items;

		private Snapshot(Item[] items)
		{
			this.items = items;
		}

		public Item[] getItems()
		{
			return items.clone();
		}
	}
}
