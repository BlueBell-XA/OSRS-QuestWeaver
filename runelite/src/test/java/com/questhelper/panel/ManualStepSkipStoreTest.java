package com.questhelper.panel;

import com.google.gson.Gson;
import java.util.Map;
import net.runelite.client.config.ConfigManager;
import org.junit.jupiter.api.Test;

import static com.questhelper.QuestHelperConfig.QUEST_HELPER_GROUP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ManualStepSkipStoreTest
{
	@Test
	void updatesExistingBooleanValuesAndClearsAnEmptyProfileEntry()
	{
		ConfigManager config = mock(ConfigManager.class);
		Gson gson = new Gson();
		String quest = "Making History";
		String key = ManualStepSkipStore.configKeyForQuest(quest);
		when(config.getRSProfileKey()).thenReturn("profile-a");
		when(config.getRSProfileConfiguration(QUEST_HELPER_GROUP, key)).thenReturn("{\"old-step\":\"true\"}");
		assertEquals(Map.of("old-step", true), ManualStepSkipStore.load(config, gson, quest));
		when(config.getRSProfileConfiguration(QUEST_HELPER_GROUP, key)).thenReturn("{\"old-step\":false}");
		ManualStepSkipStore.put(config, gson, quest, "old-step", true);
		verify(config).setRSProfileConfiguration(QUEST_HELPER_GROUP, key, "{\"old-step\":true}");
		when(config.getRSProfileConfiguration(QUEST_HELPER_GROUP, key)).thenReturn("{\"old-step\":true}");
		ManualStepSkipStore.put(config, gson, quest, "old-step", false);
		verify(config).unsetRSProfileConfiguration(QUEST_HELPER_GROUP, key);
	}

	@Test
	void usesOnlySkipsAttributedToTheActiveProfile()
	{
		ConfigManager config = mock(ConfigManager.class);
		Gson gson = new Gson();
		String quest = "Making History";
		String key = ManualStepSkipStore.configKeyForQuest(quest);
		String legacy = "{\"legacy-step\":true}";
		when(config.getConfiguration(QUEST_HELPER_GROUP, key)).thenReturn(legacy);
		when(config.getRSProfileKey()).thenReturn("profile-a");
		when(config.getRSProfileConfiguration(QUEST_HELPER_GROUP, key)).thenReturn("{\"hand-in\":true}");
		assertEquals(Map.of("hand-in", true), ManualStepSkipStore.load(config, gson, quest));

		when(config.getRSProfileKey()).thenReturn("profile-b");
		when(config.getRSProfileConfiguration(QUEST_HELPER_GROUP, key)).thenReturn(null);
		assertTrue(ManualStepSkipStore.load(config, gson, quest).isEmpty());
		verify(config, never()).setRSProfileConfiguration(QUEST_HELPER_GROUP, key, legacy);
		verify(config, never()).unsetConfiguration(QUEST_HELPER_GROUP, key);
	}
}
