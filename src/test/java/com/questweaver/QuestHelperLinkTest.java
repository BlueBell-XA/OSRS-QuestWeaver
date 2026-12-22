package com.questweaver;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Map;
import net.runelite.client.events.PluginMessage;
import org.junit.jupiter.api.Test;

class QuestHelperLinkTest
{
	private final Catalogue catalogue = new Catalogue(new Gson());

	@Test
	void asksOncePerQuestChange()
	{
		var sent = new ArrayList<PluginMessage>();
		boolean[] on = {true};
		var link = new QuestHelperLink(sent::add, () -> on[0]);
		var sheep = catalogue.quest("SHEEP_SHEARER");
		var cook = catalogue.quest("COOKS_ASSISTANT");
		link.follow(sheep);
		link.follow(sheep);
		link.follow(null);
		link.follow(cook);
		assertEquals(2, sent.size());
		assertEquals("questhelper", sent.get(0).getNamespace());
		assertEquals("start", sent.get(0).getName());
		assertEquals(Map.of("quest", "Sheep Shearer", "source", "QuestWeaver"), sent.get(0).getData());
		assertEquals("Cook's Assistant", sent.get(1).getData().get("quest"));
		link.forget();
		link.follow(cook);
		assertEquals(3, sent.size(), "a new session asks again");
		on[0] = false;
		link.follow(sheep);
		assertEquals(3, sent.size(), "the setting turns it off");
	}
}
