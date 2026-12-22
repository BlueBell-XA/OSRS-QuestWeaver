package com.questweaver;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Reads the character's progress. Call it on the client thread. */
final class ProgressReader
{
	private final Client client;
	private final Catalogue catalogue;

	ProgressReader(Client client, Catalogue catalogue)
	{
		this.client = client;
		this.catalogue = catalogue;
	}

	/** @param bank item counts from the last time the bank was open, or empty when unknown */
	Progress read(Map<Integer, Integer> bank)
	{
		var started = new HashMap<Quest, Integer>();
		var finished = new HashSet<Quest>();
		for (Quest quest : catalogue.quests)
		{
			int value = quest.varbit >= 0 ? client.getVarbitValue(quest.varbit) : client.getVarpValue(quest.varp);
			int status;
			if (quest.script >= 0)
			{
				// The game's own answer for its quest list: 2 is finished and 1 is not started.
				client.runScript(ScriptID.QUEST_STATUS_GET, quest.script);
				status = client.getIntStack()[0];
			}
			else
			{
				status = value >= quest.done ? 2 : value == 0 ? 1 : 0;
			}
			if (status == 2) finished.add(quest);
			else if (status != 1) started.put(quest, value);
		}
		var experience = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values()) experience.put(skill, client.getSkillExperience(skill));
		boolean members = client.getWorldType().contains(WorldType.MEMBERS);
		// The game keeps the membership days left, which shows a free account even on a free world.
		boolean freeAccount = !members && client.getVarpValue(VarPlayerID.ACCOUNT_CREDIT) == 0;
		return new Progress(started, finished, experience, client.getVarpValue(VarPlayerID.QP),
			client.getVarbitValue(VarbitID.QP_MAX), members, freeAccount, held(started, finished, members), checked(started, bank),
			carried(), Map.copyOf(bank));
	}

	private Set<Step> checked(Map<Quest, Integer> started, Map<Integer, Integer> bank)
	{
		var checked = new HashSet<Step>();
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		Player player = client.getLocalPlayer();
		WorldPoint at = player == null ? null : WorldPoint.fromLocalInstance(client, player.getLocalLocation());
		started.forEach((quest, value) -> {
			for (Step step : catalogue.steps(quest))
			{
				if (value > step.last) continue;
				for (Step.Check check : step.done)
				{
					if (value >= check.from && holds(check, inventory, worn, bank, at))
					{
						checked.add(step);
						break;
					}
				}
			}
		});
		return checked;
	}

	private boolean holds(Step.Check check, ItemContainer inventory, ItemContainer worn, Map<Integer, Integer> bank, WorldPoint at)
	{
		if (check.all != null) return check.all.stream().allMatch(part -> holds(part, inventory, worn, bank, at));
		if (check.area != null)
		{
			int[] a = check.area;
			return at != null && at.getPlane() == a[4] && at.getX() >= a[0] && at.getY() >= a[1] && at.getX() <= a[2] && at.getY() <= a[3];
		}
		if (check.item != null)
		{
			String where = check.where == null ? "inv,worn,bank" : check.where;
			int count = (where.contains("inv") ? count(inventory, check.item) : 0) + (where.contains("worn") ? count(worn, check.item) : 0)
				+ (where.contains("bank") ? bank.getOrDefault(check.item, 0) : 0);
			return count >= check.min;
		}
		int value = check.varbit != null ? client.getVarbitValue(check.varbit) : client.getVarpValue(check.varp);
		if (check.ge != null) return value >= check.ge;
		if (check.eq != null) return value == check.eq;
		if (check.bit != null) return (value & check.bit) != 0;
		return check.in != null && Arrays.stream(check.in).anyMatch(x -> x == value);
	}

	private Map<Integer, Integer> carried()
	{
		var carried = new HashMap<Integer, Integer>();
		for (int id : new int[]{InventoryID.INV, InventoryID.WORN})
		{
			ItemContainer container = client.getItemContainer(id);
			if (container == null) continue;
			for (Item item : container.getItems())
				if (item.getId() >= 0 && item.getQuantity() > 0) carried.merge(item.getId(), item.getQuantity(), Integer::sum);
		}
		return carried;
	}

	private static int count(ItemContainer container, int item)
	{
		return container == null ? 0 : container.count(item);
	}

	private Map<Lamp, Integer> held(Map<Quest, Integer> started, Set<Quest> finished, boolean members)
	{
		var held = new TreeMap<Lamp, Integer>();
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		for (Lamp lamp : catalogue.lamps)
		{
			if (!members && !lamp.free || lamp.after != null && !finished.contains(catalogue.quest(lamp.after))) continue;
			int count = 0;
			for (int i = 0; inventory != null && i < lamp.items.size(); i++)
				count += inventory.count(lamp.items.get(i)) * (lamp.chapters ? lamp.count - i : 1);
			if (lamp.quest != null)
			{
				int value = started.getOrDefault(catalogue.quest(lamp.quest), -1);
				if (value >= lamp.from && value <= lamp.to) count = Math.max(1, (lamp.end - value) / lamp.step);
			}
			int left = lamp.used >= 0 ? lamp.count - client.getVarbitValue(lamp.used) : lamp.count;
			if (Math.min(count, left) > 0) held.put(lamp, Math.min(count, left));
		}
		return held;
	}
}
