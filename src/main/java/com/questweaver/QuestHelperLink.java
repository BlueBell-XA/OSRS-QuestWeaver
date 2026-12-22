package com.questweaver;

import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.runelite.client.events.PluginMessage;

/**
 * Asks Quest Helper to open the guide for the quest the route has moved to. Quest Helper ignores the request until it
 * accepts messages from other plugins (Zoinkwiz/quest-helper pull request 2756).
 */
final class QuestHelperLink
{
	private final Consumer<PluginMessage> post;
	private final BooleanSupplier enabled;
	private Quest announced;

	QuestHelperLink(Consumer<PluginMessage> post, BooleanSupplier enabled)
	{
		this.post = post;
		this.enabled = enabled;
	}

	/** Asks once each time the route's first step belongs to a different quest. */
	void follow(Quest quest)
	{
		if (quest == null || quest == announced) return;
		announced = quest;
		if (enabled.getAsBoolean()) post.accept(new PluginMessage("questhelper", "start", Map.of("quest", quest.name, "source", "QuestWeaver")));
	}

	void forget()
	{
		announced = null;
	}
}
