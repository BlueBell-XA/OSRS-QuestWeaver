package com.questweaver;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.runelite.api.Client;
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

	ProgressReader(Client client, Catalogue catalogue)
	{
		this.client = client;
		this.catalogue = catalogue;
	}

	Progress read()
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
		return new Progress(started, finished, experience, client.getVarpValue(VarPlayerID.QP),
			client.getVarbitValue(VarbitID.QP_MAX), members, held(started, finished, members));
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
