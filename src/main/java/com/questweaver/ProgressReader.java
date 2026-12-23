package com.questweaver;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Reads the character's progress. Call it on the client thread. */
final class ProgressReader
{
	private final Client client;
	private final Catalogue catalogue;
	private final Memory memory;

	ProgressReader(Client client, Catalogue catalogue, Memory memory)
	{
		this.client = client;
		this.catalogue = catalogue;
		this.memory = memory;
	}

	Progress read(Map<Integer, Integer> bank)
	{
		return read(bank, null);
	}

	/**
	 * @param bank item counts from the last time the bank was open, or empty when unknown
	 * @param focus a quest not yet started whose guide should be followed too, such as the one the route starts with
	 */
	Progress read(Map<Integer, Integer> bank, Quest focus)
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
		var checker = new Checker(client, bank, memory);
		var guides = guides(started, focus, checker);
		return new Progress(started, finished, experience, client.getVarpValue(VarPlayerID.QP),
			client.getVarbitValue(VarbitID.QP_MAX), members, freeAccount, held(started, finished, members), checked(started, checker), guides,
			carried(), Map.copyOf(bank));
	}

	/** Where each unfinished quest's guide is, as its block and part. */
	/** Where the guide is for each quest under way, and for the focus quest. Other quests' guides are not needed yet. */
	private Map<Quest, List<Integer>> guides(Map<Quest, Integer> started, Quest focus, Checker checker)
	{
		var guides = new HashMap<Quest, List<Integer>>();
		var followed = new HashSet<>(started.keySet());
		if (focus != null && focus.guide != null) followed.add(focus);
		for (Quest quest : followed)
		{
			if (quest.guide == null) continue;
			int value = started.getOrDefault(quest, 0);
			for (int b = 0; b < quest.guide.size(); b++)
			{
				var block = quest.guide.get(b);
				if (!block.covers(value)) continue;
				int part = -1;
				int fallback = -1;
				int rank = Integer.MAX_VALUE;
				for (int p = 0; p < block.parts.size(); p++)
				{
					var candidate = block.parts.get(p);
					if (candidate.unknown) continue;
					if (candidate.when == null) fallback = fallback < 0 ? p : fallback;
					else if (candidate.rank < rank && checker.holds(candidate.when))
					{
						rank = candidate.rank;
						part = p;
					}
				}
				if (part < 0) part = fallback;
				guides.put(quest, List.of(b, part));
				break;
			}
		}
		return guides;
	}

	private Set<Step> checked(Map<Quest, Integer> started, Checker checker)
	{
		var checked = new HashSet<Step>();
		started.forEach((quest, value) -> {
			for (Step step : catalogue.steps(quest))
			{
				if (value > step.last) continue;
				for (Step.Check check : step.done)
				{
					if (value >= check.from && checker.holds(check))
					{
						checked.add(step);
						break;
					}
				}
			}
		});
		return checked;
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
