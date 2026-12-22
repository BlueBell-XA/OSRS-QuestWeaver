package com.questweaver;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(QuestWeaverConfig.GROUP)
public interface QuestWeaverConfig extends Config
{
	String GROUP = "questweaver";

	@ConfigItem(
		keyName = "openInQuestHelper",
		name = "Open quests in Quest Helper",
		description = "When the route moves on to another quest, ask Quest Helper to open its guide for that quest. "
			+ "This needs a Quest Helper version that accepts requests from other plugins."
	)
	default boolean openInQuestHelper()
	{
		return true;
	}
}
