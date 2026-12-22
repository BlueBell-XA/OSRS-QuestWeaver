package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.questhelper.questinfo.QuestHelperQuest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.runelite.api.Experience;
import net.runelite.api.Skill;
import org.junit.jupiter.api.Test;

class CapeRewardsTest
{
	@Test
	void skillLevelsMatchThePinnedReference() throws Exception
	{
		var entries = new HashMap<String, JsonObject>();
		new JsonParser().parse(Files.readString(Path.of("../Data/wiki-index.json"))).getAsJsonObject().getAsJsonArray("entries")
			.forEach(entry -> entries.put(entry.getAsJsonObject().get("name").getAsString(), entry.getAsJsonObject()));
		for (var quest : CapeRewards.quests())
		{
			var entry = entries.get(CatalogueCoverageTest.referenceName(quest));
			assertNotNull(entry, quest.name());
			var expected = new HashMap<Skill, Integer>();
			var gates = entry.getAsJsonObject("facts").get("structured_skill_gates");
			if (gates != null && gates.isJsonArray()) gates.getAsJsonArray().forEach(gate -> {
				String name = gate.getAsJsonObject().get("skill").getAsString().toUpperCase(Locale.ROOT);
				if (!name.equals("COMBAT"))
					expected.merge(Skill.valueOf(name), gate.getAsJsonObject().get("level").getAsInt(), Math::max);
			});
			assertEquals(expected, CapeRewards.LEVELS.getOrDefault(quest, Map.of()), quest.name());
		}
		// Every quest the cape needs takes part in the plan, except the tutorial. Recipe for Disaster is planned by its parts.
		var planned = CapeRewards.quests().stream().map(CatalogueCoverageTest::referenceName).collect(Collectors.toSet());
		var missing = entries.values().stream().filter(entry -> entry.get("cape").getAsBoolean())
			.map(entry -> entry.get("name").getAsString()).filter(name -> !planned.contains(name)).collect(Collectors.toSet());
		assertEquals(Set.of("Learning the Ropes", "Recipe for Disaster"), missing);
	}

	@Test
	void newCharacterSeesTheHighestLevelForEachSkillInsteadOfOneQuest()
	{
		var plan = plan(experience(1), CapeRewards.quests(), Map.of(), Set.of());
		var needs = needs(plan);
		assertEquals(75, needs.get(Skill.MAGIC).getLevel());
		assertEquals(74, needs.get(Skill.SLAYER).getLevel());
		assertEquals(THE_BLOOD_MOON_RISES, needs.get(Skill.SLAYER).getQuest());
		assertEquals(70, needs.get(Skill.AGILITY).getLevel());
		assertEquals(SONG_OF_THE_ELVES, needs.get(Skill.AGILITY).getQuest());
		assertTrue(needs.size() > 15);
		// The largest amount of training comes first.
		var training = plan.getNeeds().stream().map(CapeRewards.SkillNeed::getTrainingXp).collect(Collectors.toList());
		assertEquals(training.stream().sorted((a, b) -> b - a).collect(Collectors.toList()), training);
	}

	@Test
	void openRewardsGoToTheSkillWithoutSetQuestXp()
	{
		// Heart of Darkness gives Slayer XP. Nothing left gives Agility XP, so the free choices belong there.
		var xp = experience(70);
		xp.put(Skill.SLAYER, Experience.getXpForLevel(56) - 5_000);
		xp.put(Skill.AGILITY, Experience.getXpForLevel(56) - 9_000);
		var unfinished = EnumSet.of(THE_PATH_OF_GLOUPHRIE, THE_HEART_OF_DARKNESS, REGICIDE, ONE_SMALL_FAVOUR);
		var plan = plan(xp, unfinished, Map.of(), Set.of());
		var needs = needs(plan);
		assertEquals(0, needs.get(Skill.SLAYER).getTrainingXp());
		assertEquals(0, needs.get(Skill.SLAYER).getChoiceXp());
		assertTrue(needs.get(Skill.SLAYER).getSources().stream().anyMatch(source -> source.getQuest() == THE_HEART_OF_DARKNESS));
		assertEquals(0, needs.get(Skill.AGILITY).getTrainingXp());
		var favour = plan.getUpcoming().stream().filter(choice -> choice.getName().equals(ONE_SMALL_FAVOUR.getName()))
			.findFirst().orElseThrow();
		assertEquals(Map.of(Skill.AGILITY, 1), favour.getSkills());
		assertEquals(1, favour.getUnassigned());
	}

	@Test
	void starredSkillsReceiveChoicesBeforeLargerGaps()
	{
		var xp = experience(70);
		xp.put(Skill.SLAYER, Experience.getXpForLevel(50));
		xp.put(Skill.AGILITY, Experience.getXpForLevel(50));
		var unfinished = EnumSet.of(THE_PATH_OF_GLOUPHRIE, REGICIDE, MONKEY_MADNESS_II);
		var held = Map.of(QuestLampPlan.Reward.FAVOUR, 2);
		var automatic = plan(xp, unfinished, held, Set.of());
		assertEquals(Map.of(Skill.SLAYER, 2), automatic.getReady().get(0).getSkills());

		var starred = plan(xp, unfinished, held, Set.of(Skill.AGILITY));
		assertEquals(Map.of(Skill.AGILITY, 2), starred.getReady().get(0).getSkills());
		assertEquals(Skill.AGILITY, starred.getNeeds().get(0).getSkill());
		assertEquals(needs(automatic).get(Skill.AGILITY).getTrainingXp() - 20_000,
			needs(starred).get(Skill.AGILITY).getTrainingXp());
		assertEquals(needs(automatic).get(Skill.SLAYER).getTrainingXp() + 20_000,
			needs(starred).get(Skill.SLAYER).getTrainingXp());
	}

	@Test
	void questsCannotPayForLevelsTheyAlreadyNeed()
	{
		// The Path of Glouphrie awards Slayer XP, but only after the player has reached 56.
		var xp = experience(70);
		xp.put(Skill.SLAYER, Experience.getXpForLevel(55));
		var alone = needs(plan(xp, EnumSet.of(THE_PATH_OF_GLOUPHRIE), Map.of(), Set.of())).get(Skill.SLAYER);
		assertTrue(alone.getSources().isEmpty());
		assertEquals(Experience.getXpForLevel(56) - Experience.getXpForLevel(55), alone.getTrainingXp());

		var later = needs(plan(xp, EnumSet.of(THE_PATH_OF_GLOUPHRIE, MONKEY_MADNESS_II), Map.of(), Set.of())).get(Skill.SLAYER);
		assertEquals(69, later.getLevel());
		assertEquals(20_000, later.questXp());
		assertNull(later.getMilestone());
	}

	@Test
	void keepsLampsForSkillsBelowTheirMinimumAndReleasesUnneededOnes()
	{
		var xp = experience(70);
		xp.put(Skill.HUNTER, Experience.getXpForLevel(20));
		var held = Map.of(QuestLampPlan.Reward.FAVOUR, 1);
		var keep = plan(xp, EnumSet.of(EAGLES_PEAK), held, Set.of()).getReady().get(0);
		assertTrue(keep.isKeep());
		assertEquals(30, keep.getMinimumLevel());
		assertEquals(1, keep.getUnassigned());

		var spare = plan(experience(70), EnumSet.of(EAGLES_PEAK), held, Set.of());
		assertTrue(spare.getNeeds().isEmpty());
		assertFalse(spare.getReady().get(0).isKeep());
	}

	@Test
	void aClaimableDialogueRewardIsNotCountedTwice()
	{
		var xp = experience(1);
		var plan = plan(xp, EnumSet.of(LEGENDS_QUEST, SONG_OF_THE_ELVES), Map.of(QuestLampPlan.Reward.LEGENDS, 1), Set.of());
		assertEquals(1, plan.getReady().size());
		assertTrue(plan.getUpcoming().isEmpty());
	}

	private static Map<Skill, CapeRewards.SkillNeed> needs(CapeRewards.Plan plan)
	{
		return plan.getNeeds().stream().collect(Collectors.toMap(CapeRewards.SkillNeed::getSkill, need -> need));
	}

	private static CapeRewards.Plan plan(Map<Skill, Integer> xp, Set<QuestHelperQuest> unfinished,
		Map<QuestLampPlan.Reward, Integer> held, Set<Skill> preferred)
	{
		var cape = new CapeRewards(xp, unfinished);
		var gaps = cape.gaps();
		gaps.forEach(gap -> assertNotNull(gap.getCheckpoint(), gap.toString()));
		var advice = QuestLampPlan.plan(List.of(), gaps, EnumSet.allOf(Skill.class), held,
			skill -> Experience.getLevelForXp(xp.get(skill)), preferred);
		return cape.plan(advice, held, preferred);
	}

	private static EnumMap<Skill, Integer> experience(int level)
	{
		var xp = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values()) xp.put(skill, Experience.getXpForLevel(level));
		return xp;
	}
}
