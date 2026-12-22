package com.questweaver.planner;

import static com.questhelper.questinfo.QuestHelperQuest.*;
import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.questhelper.questinfo.QuestHelperQuest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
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
	void questPointsAndPrerequisitesMatchThePinnedReference() throws Exception
	{
		var entries = new HashMap<String, JsonObject>();
		new JsonParser().parse(Files.readString(Path.of("../Data/wiki-index.json"))).getAsJsonObject().getAsJsonArray("entries")
			.forEach(entry -> entries.put(entry.getAsJsonObject().get("name").getAsString(), entry.getAsJsonObject()));
		for (var quest : CapeRewards.quests())
		{
			var facts = entries.get(CatalogueCoverageTest.referenceName(quest)).getAsJsonObject("facts");
			assertEquals(number(facts, "quest_points"), CapeRewards.QUEST_POINTS.getOrDefault(quest, 0), quest.name());
			assertEquals(number(facts, "minimum_quest_points"), CapeRewards.REQUIRED_POINTS.get(quest), quest.name());
			var before = EnumSet.noneOf(QuestHelperQuest.class);
			var queue = new ArrayDeque<>(CapeRewards.PREREQUISITES.getOrDefault(quest, Set.of()));
			while (!queue.isEmpty())
			{
				var next = queue.pop();
				if (before.add(next)) queue.addAll(CapeRewards.PREREQUISITES.getOrDefault(next, Set.of()));
			}
			assertFalse(before.contains(quest), quest.name());
			assertTrue(CapeRewards.quests().containsAll(before), quest.name());
			var names = before.stream().map(CatalogueCoverageTest::referenceName).collect(Collectors.toSet());
			facts.getAsJsonArray("prerequisites").forEach(needed ->
				assertTrue(names.contains(needed.getAsString()), quest + " needs " + needed));
		}
	}

	private static int number(JsonObject facts, String name)
	{
		var value = facts.get(name);
		return value == null || value.isJsonNull() ? 0 : value.getAsInt();
	}

	@Test
	void rewardsUnlockTheNextQuestBeforeAnEndGameLevel()
	{
		// Slayer 74 for The Blood Moon Rises is the largest gap. A small Agility gap blocks Regicide.
		var xp = experience(80);
		xp.put(Skill.SLAYER, Experience.getXpForLevel(50));
		xp.put(Skill.AGILITY, Experience.getXpForLevel(56) - 9_000);
		var plan = plan(xp, EnumSet.of(REGICIDE, ROVING_ELVES, THE_BLOOD_MOON_RISES), Map.of(QuestLampPlan.Reward.FAVOUR, 2), Set.of());
		assertEquals(Map.of(Skill.AGILITY, 1, Skill.SLAYER, 1), plan.getReady().get(0).getSkills());
		assertEquals(REGICIDE, plan.getRecommendations().get(0).getTarget().getCheckpoint().quest);
		assertEquals(0, plan.getRecommendations().get(0).getRemainingXp());
		assertEquals(0, needs(plan).get(Skill.AGILITY).getTrainingXp());
		var journey = plan.getJourney();
		assertEquals(List.of(REGICIDE, ROVING_ELVES), journey.getCompleted());
		assertEquals(THE_BLOOD_MOON_RISES, journey.getBlocker().getQuest());
		assertFalse(journey.reachesCape());

		// A star overrides that order, even when it leaves Regicide to training.
		var starred = plan(xp, EnumSet.of(REGICIDE, ROVING_ELVES, THE_BLOOD_MOON_RISES), Map.of(QuestLampPlan.Reward.FAVOUR, 2),
			Set.of(Skill.SLAYER));
		assertEquals(Map.of(Skill.SLAYER, 2), starred.getReady().get(0).getSkills());
		assertEquals(REGICIDE, starred.getJourney().getBlocker().getQuest());
	}

	@Test
	void setQuestXpIsCountedBeforeAnyChoice()
	{
		// The Golem needs 25 Thieving. Biohazard's set XP covers the gap, so the lamp is spare.
		var fixed = CapeRewards.FIXED_XP.get(BIOHAZARD);
		assertEquals(Map.of(Skill.THIEVING, 1_250), fixed);
		var xp = experience(80);
		xp.put(Skill.THIEVING, Experience.getXpForLevel(25) - 1_250);
		xp.put(Skill.SLAYER, Experience.getXpForLevel(40));
		var plan = plan(xp, EnumSet.of(BIOHAZARD, THE_GOLEM), Map.of(QuestLampPlan.Reward.KOUREND, 1), Set.of());
		assertEquals(Set.of(BIOHAZARD, THE_GOLEM), Set.copyOf(plan.getJourney().getCompleted()));
		assertTrue(plan.getJourney().reachesCape());
		assertEquals(Map.of(), plan.getReady().get(0).getSkills());
		assertEquals(Map.of(Skill.THIEVING, 1), plan.getReady().get(0).getSpare());
	}

	@Test
	void questsThatOpenLaterPayForTheNextCycle()
	{
		// One lamp opens One Small Favour. Its two lamps then open Rag and Bone Man II.
		var xp = experience(80);
		xp.put(Skill.AGILITY, Experience.getXpForLevel(36) - 400);
		xp.put(Skill.SLAYER, Experience.getXpForLevel(40) - 19_000);
		var plan = plan(xp, EnumSet.of(ONE_SMALL_FAVOUR, RAG_AND_BONE_MAN_II), Map.of(QuestLampPlan.Reward.ERNEST, 1), Set.of());
		assertEquals(Map.of(Skill.AGILITY, 1), plan.getReady().get(0).getSkills());
		assertEquals(Map.of(Skill.SLAYER, 2), plan.getUpcoming().get(0).getSkills());
		assertEquals(List.of(ONE_SMALL_FAVOUR, RAG_AND_BONE_MAN_II), plan.getJourney().getCompleted());
		assertTrue(plan.getNeeds().stream().allMatch(need -> need.getTrainingXp() == 0));
	}

	@Test
	void aRewardInHandIsUsedBeforeTheSameXpFromALaterQuest()
	{
		// Dragon Slayer II also awards 75,000 XP that could go to Defence, but only after the quest.
		var xp = experience(85);
		xp.put(Skill.HITPOINTS, Experience.getXpForLevel(50) - 60_000);
		xp.put(Skill.DEFENCE, Experience.getXpForLevel(65) - 72_000);
		var plan = plan(xp, EnumSet.of(DRAGON_SLAYER_II, KINGS_RANSOM), Map.of(QuestLampPlan.Reward.GRAVEYARD, 2), Set.of());
		assertEquals(Map.of(Skill.HITPOINTS, 1, Skill.DEFENCE, 1), plan.getReady().get(0).getSkills());
		assertEquals(List.of(DRAGON_SLAYER_II, KINGS_RANSOM), plan.getJourney().getCompleted());
	}

	@Test
	void aRewardInHandIsNotSpareWhileALaterOneOpensAQuest()
	{
		// Two Fremennik Isles choices fit the gap exactly, but the lamp opens King's Ransom today.
		var xp = experience(80);
		xp.put(Skill.DEFENCE, Experience.getXpForLevel(65) - 20_000);
		var plan = plan(xp, EnumSet.of(THE_FREMENNIK_ISLES, KINGS_RANSOM), Map.of(QuestLampPlan.Reward.GRAVEYARD, 1), Set.of());
		assertEquals(Map.of(Skill.DEFENCE, 1), plan.getReady().get(0).getSkills());
		assertEquals(KINGS_RANSOM, plan.getRecommendations().get(0).getTarget().getCheckpoint().quest);
	}

	@Test
	void aStarClaimsARewardInHandBeforeSetQuestXp()
	{
		// Holy Grail's 11,000 Prayer XP would reach the level too. The player starred Prayer, so the lamp goes there now.
		var xp = experience(80);
		xp.put(Skill.PRAYER, Experience.getXpForLevel(50) - 5_000);
		var unfinished = EnumSet.of(HOLY_GRAIL, THE_GREAT_BRAIN_ROBBERY);
		var held = Map.of(QuestLampPlan.Reward.DAWN, 1);
		assertEquals(Set.of(), plan(xp, unfinished, held, Set.of()).getReady().get(0).getSkills().keySet());
		assertEquals(Map.of(Skill.PRAYER, 1), plan(xp, unfinished, held, Set.of(Skill.PRAYER)).getReady().get(0).getSkills());
	}

	@Test
	void leftoverRewardsRaiseTheLowestAllowedSkill()
	{
		var xp = experience(70);
		xp.put(Skill.RUNECRAFT, Experience.getXpForLevel(60));
		xp.put(Skill.PRAYER, Experience.getXpForLevel(65));
		var plan = plan(xp, EnumSet.noneOf(QuestHelperQuest.class),
			Map.of(QuestLampPlan.Reward.DAWN, 1, QuestLampPlan.Reward.FAVOUR, 2), Set.of());
		assertTrue(plan.getJourney().reachesCape());
		var advice = plan.getRecommendations();
		assertEquals(List.of(Skill.PRAYER, Skill.RUNECRAFT, Skill.RUNECRAFT),
			advice.stream().map(choice -> choice.getTarget().getSkill()).collect(Collectors.toList()));
		assertEquals("Use the Final Dawn lamp for 55,000 Prayer XP.", advice.get(0).instruction());
		assertTrue(advice.get(1).outcome().contains("lowest skill"));
	}

	@Test
	void aStarStopsAtTheQuestCapeLevel()
	{
		var xp = experience(80);
		xp.put(Skill.RUNECRAFT, Experience.getXpForLevel(60) - 15_000);
		xp.put(Skill.SLAYER, Experience.getXpForLevel(60));
		var plan = plan(xp, EnumSet.of(DESERT_TREASURE_II, THE_BLOOD_MOON_RISES), Map.of(QuestLampPlan.Reward.FAVOUR, 2,
			QuestLampPlan.Reward.RANSOM, 1), Set.of(Skill.RUNECRAFT));
		assertEquals(20_000, plan.getRecommendations().stream().filter(choice -> choice.getTarget().getSkill() == Skill.RUNECRAFT)
			.mapToInt(QuestLampPlan.Recommendation::getXp).sum() + 5_000);
		assertEquals(Skill.SLAYER, plan.getRecommendations().stream().map(choice -> choice.getTarget().getSkill())
			.filter(skill -> skill != Skill.RUNECRAFT).findFirst().orElseThrow());
		assertEquals(0, needs(plan).get(Skill.RUNECRAFT).getTrainingXp());
	}

	@Test
	void journeyNamesCombatAndQuestPointBlockers()
	{
		var xp = experience(60);
		var mentor = plan(xp, EnumSet.of(DREAM_MENTOR), Map.of(), Set.of()).getJourney().getBlocker();
		assertEquals(DREAM_MENTOR, mentor.getQuest());
		assertEquals(85, mentor.getCombatLevel());
		assertFalse(mentor.getSkills().isEmpty());

		var points = CapeRewards.plan(experience(99), EnumSet.of(LEGENDS_QUEST), 90, Map.of(), EnumSet.allOf(Skill.class), Set.of())
			.getJourney();
		assertEquals(90, points.getQuestPoints());
		assertEquals(new CapeRewards.Blocker(LEGENDS_QUEST, List.of(), null, 107), points.getBlocker());
	}

	@Test
	void adviceIsPlayableForManyCharacters()
	{
		var random = new Random(7);
		for (int run = 0; run < 150; run++)
		{
			var xp = new EnumMap<Skill, Integer>(Skill.class);
			int base = 1 + random.nextInt(70);
			for (Skill skill : Skill.values()) xp.put(skill, Experience.getXpForLevel(Math.max(1, base + random.nextInt(25) - 12)));
			var unfinished = EnumSet.copyOf(CapeRewards.quests());
			int keep = random.nextInt(101);
			unfinished.removeIf(quest -> random.nextInt(100) >= keep);
			var held = new EnumMap<QuestLampPlan.Reward, Integer>(QuestLampPlan.Reward.class);
			for (var reward : QuestLampPlan.Reward.values()) if (random.nextInt(4) == 0) held.put(reward, 1 + random.nextInt(reward.maximumCount));
			var preferred = random.nextBoolean() ? Set.<Skill>of() : Set.of(Skill.values()[random.nextInt(Skill.values().length - 1)]);
			var plan = plan(xp, unfinished, held, preferred);
			String profile = "run " + run;

			// Every reward has a home that accepts it, and nothing is counted twice.
			for (var choice : plan.getReady())
			{
				var reward = held.keySet().stream().filter(type -> type.title().equals(choice.getName())).findFirst().orElseThrow();
				assertEquals(held.get(reward), choice.count(), profile + choice);
			}
			for (var advice : plan.getRecommendations())
			{
				var skill = advice.getTarget().getSkill();
				assertTrue(advice.getReward().allowedSkills.isEmpty() || advice.getReward().allowedSkills.contains(skill), profile + advice);
				assertTrue(Experience.getLevelForXp(xp.get(skill)) >= advice.getReward().minimumLevel, profile + advice);
			}
			for (var choice : plan.getUpcoming())
			{
				var award = CapeRewards.AWARDS.stream().filter(entry -> entry.getQuest().getName().equals(choice.getName())).findFirst().orElseThrow();
				assertEquals(award.getCount(), choice.count(), profile + choice);
				for (var skill : choice.getSkills().keySet())
					assertTrue(award.getSkills().isEmpty() || award.getSkills().contains(skill), profile + choice);
			}
			for (var need : plan.getNeeds())
				assertTrue(need.getXp() + need.questXp() + need.getChoiceXp() + need.getTrainingXp() >= need.targetXp(), profile + need);

			// Up to the blocker, set XP and at most the rewards earned by then pay for every level.
			var journey = plan.getJourney();
			var open = EnumSet.copyOf(unfinished);
			var total = new EnumMap<>(xp);
			int pool = held.entrySet().stream().mapToInt(entry -> entry.getKey().xp * entry.getValue()).sum();
			int points = pointsFor(unfinished);
			for (var quest : journey.getCompleted())
			{
				assertTrue(open.remove(quest), profile + quest);
				assertTrue(CapeRewards.PREREQUISITES.getOrDefault(quest, Set.of()).stream().noneMatch(open::contains), profile + quest);
				assertTrue(points >= CapeRewards.REQUIRED_POINTS.get(quest), profile + quest);
				for (var level : CapeRewards.LEVELS.getOrDefault(quest, Map.of()).entrySet())
				{
					int missing = Experience.getXpForLevel(level.getValue()) - total.get(level.getKey());
					if (missing <= 0) continue;
					pool -= missing;
					total.merge(level.getKey(), missing, Integer::sum);
				}
				assertTrue(pool >= 0, profile + quest);
				points += CapeRewards.QUEST_POINTS.getOrDefault(quest, 0);
				CapeRewards.FIXED_XP.getOrDefault(quest, Map.of()).forEach((skill, amount) -> total.merge(skill, amount, Integer::sum));
				pool += CapeRewards.AWARDS.stream().filter(award -> award.getQuest() == quest)
					.mapToInt(award -> award.getXp() * award.getCount()).sum();
			}
			assertEquals(points, journey.getQuestPoints(), profile);
			assertEquals(open.isEmpty(), journey.reachesCape(), profile);
			if (!open.isEmpty()) assertTrue(open.contains(journey.getBlocker().getQuest()), profile);
		}
	}

	private static int pointsFor(Set<QuestHelperQuest> unfinished)
	{
		// The tutorial point comes on top of the planned quests.
		return 1 + CapeRewards.quests().stream().filter(quest -> !unfinished.contains(quest))
			.mapToInt(quest -> CapeRewards.QUEST_POINTS.getOrDefault(quest, 0)).sum();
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
		assertEquals(1, favour.getSpare().size());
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
		assertEquals(new CapeRewards.Milestone(THE_PATH_OF_GLOUPHRIE, 56), later.getMilestone());
	}

	@Test
	void keepsLampsForSkillsBelowTheirMinimumAndReleasesUnneededOnes()
	{
		var xp = experience(70);
		xp.put(Skill.HUNTER, Experience.getXpForLevel(20));
		var held = Map.of(QuestLampPlan.Reward.FAVOUR, 1);
		var keep = plan(xp, EnumSet.of(EAGLES_PEAK, SONG_OF_THE_ELVES), held, Set.of()).getReady().get(0);
		assertEquals(Map.of(Skill.HUNTER, 1), keep.getKeep());
		assertEquals(30, keep.getMinimumLevel());

		var spare = plan(experience(70), EnumSet.of(EAGLES_PEAK), held, Set.of());
		assertTrue(spare.getNeeds().isEmpty());
		assertEquals(1, spare.getReady().get(0).getSpare().size());
	}

	@Test
	void aClaimableDialogueRewardIsNotCountedTwice()
	{
		var xp = experience(1);
		var plan = plan(xp, EnumSet.of(LEGENDS_QUEST, SONG_OF_THE_ELVES), Map.of(QuestLampPlan.Reward.LEGENDS, 1), Set.of());
		assertEquals(1, plan.getReady().size());
		assertTrue(plan.getUpcoming().isEmpty());
	}

	@Test
	void aRewardGoesToASkillThatCanTakeItTodayWhenThatCostsNothing()
	{
		// Devious Minds is next, but Smithing is a level too low for the tome. Herblore needs the XP just as much.
		var xp = experience(80);
		xp.put(Skill.SMITHING, Experience.getXpForLevel(59));
		xp.put(Skill.HERBLORE, Experience.getXpForLevel(61));
		var held = Map.of(QuestLampPlan.Reward.SIN_TOME, 1);
		var tome = plan(xp, EnumSet.of(DEVIOUS_MINDS, SONG_OF_THE_ELVES), held, Set.of());
		assertEquals(Map.of(Skill.HERBLORE, 1), tome.getReady().get(0).getSkills());
		assertNull(tome.keepAdvice(QuestLampPlan.Reward.SIN_TOME));
		// With nothing else to use it on, it waits.
		assertEquals("Keep the Sins of the Father tome for Smithing. It needs level 60.",
			plan(xp, EnumSet.of(DEVIOUS_MINDS), held, Set.of()).keepAdvice(QuestLampPlan.Reward.SIN_TOME));
	}

	@Test
	void theRemainingDialogueChoicesArePlannedTogether()
	{
		// One choice leaves King's Ransom 13,000 XP short. The plan has to know that a second can finish the job.
		var xp = experience(80);
		xp.put(Skill.DEFENCE, Experience.getXpForLevel(65) - 43_000);
		var plan = plan(xp, EnumSet.of(LEGENDS_QUEST, KINGS_RANSOM), Map.of(QuestLampPlan.Reward.LEGENDS, 4), Set.of());
		var choice = plan.getReady().get(0);
		assertEquals(Map.of(Skill.DEFENCE, 2), choice.getSkills());
		assertEquals(4, choice.count());
		assertEquals(0, needs(plan).get(Skill.DEFENCE).getTrainingXp());
		// The dialogue still asks for one skill at a time.
		assertEquals(1, plan.getRecommendations().size());
		assertEquals(Skill.DEFENCE, plan.getRecommendations().get(0).getTarget().getSkill());
	}

	private static Map<Skill, CapeRewards.SkillNeed> needs(CapeRewards.Plan plan)
	{
		return plan.getNeeds().stream().collect(Collectors.toMap(CapeRewards.SkillNeed::getSkill, need -> need));
	}

	private static CapeRewards.Plan plan(Map<Skill, Integer> xp, Set<QuestHelperQuest> unfinished,
		Map<QuestLampPlan.Reward, Integer> held, Set<Skill> preferred)
	{
		return CapeRewards.plan(xp, unfinished, pointsFor(unfinished), held, EnumSet.allOf(Skill.class), preferred);
	}

	private static EnumMap<Skill, Integer> experience(int level)
	{
		var xp = new EnumMap<Skill, Integer>(Skill.class);
		for (Skill skill : Skill.values()) xp.put(skill, Experience.getXpForLevel(level));
		return xp;
	}
}
