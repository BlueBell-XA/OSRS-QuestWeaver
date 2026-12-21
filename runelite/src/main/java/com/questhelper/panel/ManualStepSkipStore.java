package com.questhelper.panel;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.questhelper.QuestHelperConfig;
import net.runelite.client.config.ConfigManager;

import java.util.HashMap;
import java.util.Map;

/**
 * Persists per-RuneScape-profile manual step skips under {@link QuestHelperConfig#QUEST_HELPER_GROUP},
 * one JSON map key per displayed helper name (same grouping as sidebar order).
 */
public final class ManualStepSkipStore
{
	private ManualStepSkipStore()
	{
	}

	public static String configKeyForQuest(String displayedQuestName)
	{
		return QuestHelperConfig.QUEST_HELPER_MANUAL_SKIPS_KEY_PREFIX + slug(displayedQuestName);
	}

	private static String slug(String name)
	{
		if (name == null)
		{
			return "helper";
		}
		String s = name.trim().replaceAll("[^a-zA-Z0-9_-]+", "_");
		if (s.length() > 96)
		{
			s = s.substring(0, 96);
		}
		return s.isEmpty() ? "helper" : s;
	}

	public static Map<String, Boolean> load(ConfigManager cm, Gson gson, String displayedQuestName)
	{
		if (cm == null || cm.getRSProfileKey() == null)
		{
			return new HashMap<>();
		}
		String ck = configKeyForQuest(displayedQuestName);
		// A legacy guide skip without a profile cannot be attributed to the signed-in player.
		String raw = cm.getRSProfileConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP, ck);
		if (raw == null || raw.isBlank())
		{
			return new HashMap<>();
		}
		try
		{
			JsonObject stored = gson.fromJson(raw, JsonObject.class);
			Map<String, Boolean> skips = new HashMap<>();
			if (stored == null)
			{
				return skips;
			}
			for (var entry : stored.entrySet())
			{
				var value = entry.getValue();
				if (value.isJsonNull())
				{
					skips.put(entry.getKey(), null);
					continue;
				}
				// Older Gson saves use the same object shape and may contain string booleans.
				var flag = value.getAsJsonPrimitive();
				if (!flag.isBoolean() && !flag.isString())
				{
					return new HashMap<>();
				}
				skips.put(entry.getKey(), flag.getAsBoolean());
			}
			return skips;
		}
		catch (RuntimeException e)
		{
			return new HashMap<>();
		}
	}

	public static void put(ConfigManager cm, Gson gson, String displayedQuestName, String slotKey, boolean skipped)
	{
		if (cm == null || cm.getRSProfileKey() == null || slotKey == null || slotKey.isBlank())
		{
			return;
		}
		String ck = configKeyForQuest(displayedQuestName);
		Map<String, Boolean> map = load(cm, gson, displayedQuestName);
		if (skipped)
		{
			map.put(slotKey, true);
		}
		else
		{
			map.remove(slotKey);
		}
		if (map.isEmpty())
		{
			cm.unsetRSProfileConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP, ck);
		}
		else
		{
			var stored = new JsonObject();
			map.forEach(stored::addProperty);
			cm.setRSProfileConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP, ck, gson.toJson(stored));
		}
	}

	public static void clearAll(ConfigManager cm, String displayedQuestName)
	{
		if (cm == null || cm.getRSProfileKey() == null)
		{
			return;
		}
		cm.unsetRSProfileConfiguration(QuestHelperConfig.QUEST_HELPER_GROUP, configKeyForQuest(displayedQuestName));
	}
}
