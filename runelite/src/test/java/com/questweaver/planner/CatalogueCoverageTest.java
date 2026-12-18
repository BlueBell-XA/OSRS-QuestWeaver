package com.questweaver.planner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonParser;
import com.questhelper.questinfo.QuestHelperQuest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CatalogueCoverageTest
{
	@Test
	void countsTheEmbeddedCapeGuidesAgainstThePrototypeCatalogue() throws Exception
	{
		Path reference = Path.of("..", "Data", "wiki-index.json");
		assumeTrue(Files.isRegularFile(reference), "Needs the Windows prototype catalogue from this repository");
		var guidedIds = Arrays.stream(QuestHelperQuest.values()).filter(quest -> quest.getId() != -1)
			.map(QuestHelperQuest::getId).collect(Collectors.toSet());
		var namedGuides = Arrays.stream(QuestHelperQuest.values())
			.filter(quest -> quest.getQuestType() == com.questhelper.questhelpers.QuestDetails.Type.P2P
				|| quest.getQuestType() == com.questhelper.questhelpers.QuestDetails.Type.F2P)
			.map(QuestHelperQuest::getName).collect(Collectors.toSet());
		int cape = 0;
		var missing = new java.util.ArrayList<String>();
		try (var reader = Files.newBufferedReader(reference))
		{
			for (var entry : new JsonParser().parse(reader).getAsJsonObject().getAsJsonArray("entries"))
			{
				var quest = entry.getAsJsonObject();
				if (quest.get("cape").getAsBoolean())
				{
					cape++;
					var id = quest.get("rune_lite_id");
					String name = quest.get("name").getAsString();
					if ((id.isJsonNull() || !guidedIds.contains(id.getAsInt())) && !namedGuides.contains(name))
					{
						missing.add(name);
					}
				}
			}
		}
		System.out.println((cape - missing.size()) + "/" + cape + " Cape entries match embedded guides. Missing: " + missing);
		assertEquals(192, cape, "Catalogue baseline changed. Review the coverage statement.");
		assertEquals(List.of("Learning the Ropes"), missing, "Review changes to embedded guide coverage.");
	}
}
