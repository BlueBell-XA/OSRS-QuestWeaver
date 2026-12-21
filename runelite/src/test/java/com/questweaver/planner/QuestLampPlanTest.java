package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import net.runelite.api.Skill;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestLampPlanTest
{
	@Test
	void theatreLampsUseOnlyHeldCopiesForEligibleCombatGaps()
	{
		var prayer = new SkillGap(Stop.DT2_START, Skill.PRAYER, 60, 1_000);
		var attack = new SkillGap(Stop.SIN_START, Skill.ATTACK, 50, 1_710);
		var defence = new SkillGap(Stop.KR_START, Skill.DEFENCE, 65, 55_000);
		var advice = QuestLampPlan.plan(List.of(prayer, attack, defence), Set.of(Skill.PRAYER, Skill.ATTACK, Skill.DEFENCE),
			Map.of(QuestLampPlan.Reward.THEATRE, 2), skill -> skill == Skill.ATTACK ? 49 : 50, Set.of(Skill.PRAYER, Skill.ATTACK));
		assertEquals(List.of(defence, defence), advice.stream().map(QuestLampPlan.Recommendation::getTarget).collect(Collectors.toList()));
		assertEquals(List.of(35_000, 15_000), advice.stream().map(QuestLampPlan.Recommendation::getRemainingXp).collect(Collectors.toList()));
	}

	@Test
	void finalDawnLampCanCoverPrayerButRequiresBaseLevelFortyAndExcludesNonCombatSkills()
	{
		var prayer = new SkillGap(Stop.SIN_START, Skill.PRAYER, 43, 9_000);
		var defence = new SkillGap(Stop.KR_START, Skill.DEFENCE, 65, 30_000);
		var thieving = new SkillGap(Stop.HEART_START, Skill.THIEVING, 48, 500);
		var available = Map.of(QuestLampPlan.Reward.DAWN, 1);
		var plan = QuestLampPlan.plan(List.of(prayer, defence, thieving), Set.of(Skill.PRAYER, Skill.DEFENCE, Skill.THIEVING),
			available, skill -> skill == Skill.DEFENCE ? 39 : 40, Set.of(Skill.DEFENCE, Skill.THIEVING));

		assertEquals(1, plan.size());
		assertEquals(prayer, plan.get(0).getTarget());
		assertEquals(0, plan.get(0).getRemainingXp());
		assertEquals("Use the Final Dawn lamp for 55,000 Prayer XP.", plan.get(0).instruction());
	}

	@Test
	void blessedLampCanTargetNoncombatSkillsAboveThirty()
	{
		var construction = new SkillGap(Stop.TT_START, Skill.CONSTRUCTION, 48, 6_500);
		var crafting = new SkillGap(Stop.SONG_START, Skill.CRAFTING, 70, 4_500);
		var plan = QuestLampPlan.plan(List.of(construction, crafting), Set.of(Skill.CONSTRUCTION, Skill.CRAFTING),
			Map.of(QuestLampPlan.Reward.BLESSED, 1), skill -> skill == Skill.CONSTRUCTION ? 31 : 30, Set.of(Skill.CRAFTING));

		assertEquals(1, plan.size());
		assertEquals(construction, plan.get(0).getTarget());
		assertEquals(1_500, plan.get(0).getRemainingXp());
		assertEquals("Use the blessed lamp for 5,000 Construction XP.", plan.get(0).instruction());
	}

	@Test
	void usesBothDemonSlayerLampsForACombatGateAndExcludesNoncombatGaps()
	{
		var prayer = new SkillGap(Stop.SIN_START, Skill.PRAYER, 43, 1_200);
		var mining = new SkillGap(Stop.KNIGHT_ORE, Skill.MINING, 10, 200);
		var plan = QuestLampPlan.plan(List.of(mining, prayer), Set.of(Skill.MINING, Skill.PRAYER),
			Map.of(QuestLampPlan.Reward.DEMON, 2), skill -> 1);

		assertEquals(List.of(prayer, prayer), plan.stream().map(QuestLampPlan.Recommendation::getTarget).collect(Collectors.toList()));
		assertEquals(List.of(200, 0), plan.stream().map(QuestLampPlan.Recommendation::getRemainingXp).collect(Collectors.toList()));
	}

	@Test
	void suggestsAnEligibleShadowOfTheStormRewardInsteadOfTheSmallerPrayerGap()
	{
		var prayer = new SkillGap(Stop.SIN_START, Skill.PRAYER, 43, 200);
		var ranged = new SkillGap(Stop.COA_START, Skill.RANGED, 62, 8_000);
		var plan = QuestLampPlan.plan(List.of(prayer, ranged), Set.of(Skill.PRAYER, Skill.RANGED),
			Map.of(QuestLampPlan.Reward.STORM, 1), skill -> 20);

		assertEquals(1, plan.size());
		assertEquals(ranged, plan.get(0).getTarget());
		assertEquals(0, plan.get(0).getRemainingXp());
		assertEquals("Choose 10,000 Ranged XP in the Shadow of the Storm reward dialogue.", plan.get(0).instruction());
	}

	@Test
	void recommendsOneFremennikChoiceAndReranksAfterTheObservedExperience()
	{
		var ranged = new SkillGap(Stop.COA_START, Skill.RANGED, 62, 500);
		var strength = new SkillGap(Stop.LG_START, Skill.STRENGTH, 50, 12_000);
		var defence = new SkillGap(Stop.KR_START, Skill.DEFENCE, 65, 9_000);
		var skills = Set.of(Skill.RANGED, Skill.STRENGTH, Skill.DEFENCE);
		var available = Map.of(QuestLampPlan.Reward.ISLES, 1);
		var preferences = Set.of(Skill.STRENGTH, Skill.RANGED);
		var first = QuestLampPlan.plan(List.of(ranged, strength, defence), skills, available, skill -> 40, preferences);
		assertEquals(1, first.size());
		assertEquals(strength, first.get(0).getTarget());
		assertEquals(2_000, first.get(0).getRemainingXp());
		assertEquals("Choose 10,000 Strength XP in the Fremennik Isles reward dialogue.", first.get(0).instruction());

		var remainingStrength = new SkillGap(Stop.LG_START, Skill.STRENGTH, 50, 2_000);
		var next = QuestLampPlan.plan(List.of(ranged, remainingStrength, defence), skills, available, skill -> 40, Set.of());
		assertEquals(1, next.size());
		assertEquals(defence, next.get(0).getTarget());
	}

	@Test
	void appliesPreferencesToEachTouristTrapChoiceUsingOnlyEligibleSkillGaps()
	{
		var thieving = new SkillGap(Stop.FT2_STEAL, Skill.THIEVING, 40, 8_000);
		var smithing = new SkillGap(Stop.TOUR_SMITH, Skill.SMITHING, 20, 4_000);
		var crafting = new SkillGap(Stop.LC_STAFF, Skill.CRAFTING, 31, 4_600);
		var skills = Set.of(Skill.THIEVING, Skill.SMITHING, Skill.CRAFTING);
		var available = Map.of(QuestLampPlan.Reward.TOURIST, 1);
		var automatic = QuestLampPlan.plan(List.of(thieving, smithing, crafting), skills, available, skill -> 30);
		assertEquals(smithing, automatic.get(0).getTarget());
		var preferences = Set.of(Skill.THIEVING, Skill.CRAFTING);
		var first = QuestLampPlan.plan(List.of(thieving, smithing, crafting), skills, available, skill -> 30, preferences);
		assertEquals(1, first.size());
		assertEquals(thieving, first.get(0).getTarget());
		assertEquals(3_350, first.get(0).getRemainingXp());
		assertEquals("Choose 4,650 Thieving XP in the Tourist Trap reward dialogue.", first.get(0).instruction());

		var observed = new SkillGap(Stop.FT2_STEAL, Skill.THIEVING, 40, 3_350);
		var second = QuestLampPlan.plan(List.of(observed, smithing, crafting), skills, available, skill -> 30, preferences);
		assertEquals(observed, second.get(0).getTarget());
		assertEquals(0, second.get(0).getRemainingXp());
	}

	@Test
	void assignsEachHeldLampOnceAndAccountsForEarlierAwardsOnTheSameSkill()
	{
		var firemaking = new SkillGap(Stop.SEA_LIGHT, Skill.FIREMAKING, 30, 270);
		var sailing = new SkillGap(Stop.CA_START, Skill.SAILING, 22, 810);
		var fishing = new SkillGap(Stop.FISHCON_START, Skill.FISHING, 10, 130);

		var plan = QuestLampPlan.plan(List.of(fishing, sailing, firemaking), Set.of(Skill.FIREMAKING, Skill.SAILING),
			Map.of(QuestLampPlan.Reward.X_MARKS, 1, QuestLampPlan.Reward.KOUREND, 2), skill -> 20);

		assertEquals(List.of(300, 500, 500), plan.stream().map(QuestLampPlan.Recommendation::getXp).collect(Collectors.toList()));
		assertEquals(List.of(firemaking, sailing, sailing), plan.stream().map(QuestLampPlan.Recommendation::getTarget).collect(Collectors.toList()));
		assertEquals(List.of(0, 310, 0), plan.stream().map(QuestLampPlan.Recommendation::getRemainingXp).collect(Collectors.toList()));
	}

	@Test
	void recommendsAllHeldSharedAntiqueLampsAtTheBaseLevelThreshold()
	{
		var farming = new SkillGap(Stop.FT2_FLOWER, Skill.FARMING, 49, 8_000);
		var herblore = new SkillGap(Stop.FT2_POTION, Skill.HERBLORE, 57, 1_000);
		var lamps = QuestLampPlan.plan(List.of(farming, herblore), Set.of(Skill.FARMING, Skill.HERBLORE),
			Map.of(QuestLampPlan.Reward.ANTIQUE, 3), skill -> skill == Skill.FARMING ? 30 : 29, Set.of(Skill.HERBLORE));
		assertEquals(List.of(farming, farming, farming), lamps.stream().map(QuestLampPlan.Recommendation::getTarget)
			.collect(Collectors.toList()));
		assertEquals(500, lamps.get(2).getRemainingXp());
	}

	@Test
	void darknessTomeAssignsRemainingChaptersToEligibleSkillGaps()
	{
		var preferred = new SkillGap(Stop.MM2_START, Skill.SLAYER, 69, 3_250);
		var ineligible = new SkillGap(Stop.SIN_START, Skill.PRAYER, 43, 500);
		var other = new SkillGap(Stop.SONG_START, Skill.CRAFTING, 70, 1_100);
		var gaps = List.of(preferred, ineligible, other);
		var skills = Set.of(Skill.SLAYER, Skill.PRAYER, Skill.CRAFTING);
		var chapters = QuestLampPlan.plan(gaps, skills, Map.of(QuestLampPlan.Reward.HALLOW_TOME, 3),
			skill -> skill == Skill.PRAYER ? 29 : 30, Set.of(Skill.SLAYER, Skill.PRAYER));
		assertEquals(List.of(preferred, preferred, other), chapters.stream()
			.map(QuestLampPlan.Recommendation::getTarget).collect(Collectors.toList()));
		assertEquals(List.of(1_250, 0, 0), chapters.stream()
			.map(QuestLampPlan.Recommendation::getRemainingXp).collect(Collectors.toList()));
		assertEquals("Use the Darkness of Hallowvale tome for 2,000 Slayer XP.", chapters.get(0).instruction());

		var observed = new SkillGap(Stop.MM2_START, Skill.SLAYER, 69, 1_250);
		var last = QuestLampPlan.plan(List.of(observed, ineligible, other), skills,
			Map.of(QuestLampPlan.Reward.HALLOW_TOME, 1), skill -> skill == Skill.PRAYER ? 29 : 30, Set.of(Skill.SLAYER));
		assertEquals(List.of(observed), last.stream().map(QuestLampPlan.Recommendation::getTarget).collect(Collectors.toList()));
	}

	@Test
	void tasteOfHopeTomeRecommendsOneChapterAtATimeAndChecksLevelThirtyFive()
	{
		var mining = new SkillGap(Stop.DT2_START, Skill.MINING, 72, 3_100);
		var prayer = new SkillGap(Stop.SIN_START, Skill.PRAYER, 43, 650);
		var held = Map.of(QuestLampPlan.Reward.HOPE_TOME, 1);
		var advice = QuestLampPlan.plan(List.of(mining, prayer), Set.of(Skill.MINING, Skill.PRAYER), held,
			skill -> skill == Skill.PRAYER ? 34 : 35, Set.of(Skill.PRAYER));
		assertEquals(1, advice.size());
		assertEquals(mining, advice.get(0).getTarget());
		assertEquals(600, advice.get(0).getRemainingXp());
		assertEquals("Use the A Taste of Hope tome for 2,500 Mining XP.", advice.get(0).instruction());
	}

	@Test
	void sinsTomeUsesRealLevelSixtyAndReconsidersAfterEachChapter()
	{
		var mining = new SkillGap(Stop.DT2_START, Skill.MINING, 72, 12_000);
		var crafting = new SkillGap(Stop.SONG_START, Skill.CRAFTING, 70, 21_000);
		var slayer = new SkillGap(Stop.MM2_START, Skill.SLAYER, 69, 2_000);
		var held = Map.of(QuestLampPlan.Reward.SIN_TOME, 2);
		var skills = Set.of(Skill.MINING, Skill.CRAFTING, Skill.SLAYER);
		ToIntFunction<Skill> levels = skill -> skill == Skill.SLAYER ? 59 : 60;
		var first = QuestLampPlan.plan(List.of(mining, crafting, slayer), skills, held, levels, Set.of(Skill.SLAYER));
		assertEquals(1, first.size());
		assertEquals(mining, first.get(0).getTarget());
		assertEquals(15_000, first.get(0).getXp());
		assertEquals(0, first.get(0).getRemainingXp());

		var afterAward = QuestLampPlan.plan(List.of(crafting, slayer), skills, held, levels, Set.of(Skill.SLAYER));
		assertEquals(1, afterAward.size());
		assertEquals(crafting, afterAward.get(0).getTarget());
		assertEquals(6_000, afterAward.get(0).getRemainingXp());
	}

	@Test
	void favoursSelectedGapsOnlyWhenTheLampCanBeUsedForThem()
	{
		var mining = new SkillGap(Stop.KNIGHT_ORE, Skill.MINING, 10, 250);
		var ranged = new SkillGap(Stop.COA_START, Skill.RANGED, 62, 3_500);
		var eligible = Set.of(Skill.MINING, Skill.RANGED);
		var gaps = List.of(mining, ranged);
		var carried = Map.of(QuestLampPlan.Reward.DEMON, 1, QuestLampPlan.Reward.X_MARKS, 1);

		var automatic = QuestLampPlan.plan(gaps, eligible, carried, skill -> 30);
		assertEquals(List.of(ranged, mining), automatic.stream().map(QuestLampPlan.Recommendation::getTarget)
			.collect(Collectors.toList()));

		var preferRanged = QuestLampPlan.plan(gaps, eligible, carried, skill -> 30, Set.of(Skill.RANGED));
		assertEquals(List.of(ranged, ranged), preferRanged.stream().map(QuestLampPlan.Recommendation::getTarget)
			.collect(Collectors.toList()));
		assertEquals(2_200, preferRanged.get(1).getRemainingXp());

		var preferMining = QuestLampPlan.plan(gaps, eligible, carried, skill -> 30, Set.of(Skill.MINING));
		assertEquals(automatic, preferMining);
	}

	@Test
	void allocatesMuseumQuestLampsWithoutTreatingTheirLookalikesAsInterchangeable()
	{
		var runecraft = new SkillGap(Stop.SM_START, Skill.RUNECRAFT, 30, 2_653);
		var slayer = new SkillGap(Stop.SM_START, Skill.SLAYER, 30, 12_500);
		var plan = QuestLampPlan.plan(List.of(runecraft, slayer), Set.of(Skill.RUNECRAFT, Skill.SLAYER), Map.of(
			QuestLampPlan.Reward.MUSEUM_GHOSTS, 1, QuestLampPlan.Reward.MUSEUM_DEFENDER, 1,
			QuestLampPlan.Reward.MUSEUM_MERLIN, 1, QuestLampPlan.Reward.MUSEUM_ARRAV, 1,
			QuestLampPlan.Reward.MUSEUM_HISTORY, 1), skill -> skill == Skill.RUNECRAFT ? 27 : 19);

		assertEquals(List.of(QuestLampPlan.Reward.MUSEUM_MERLIN, QuestLampPlan.Reward.MUSEUM_ARRAV,
			QuestLampPlan.Reward.MUSEUM_HISTORY), plan.stream().map(QuestLampPlan.Recommendation::getReward).collect(Collectors.toList()));
		assertEquals(List.of(1_653, 653, 0), plan.stream().map(QuestLampPlan.Recommendation::getRemainingXp).collect(Collectors.toList()));
	}

	@Test
	void graveyardLampsUseTheFiveRewardSkillsAndIgnoreAnIneligiblePreference()
	{
		var magic = new SkillGap(Stop.D2_START, Skill.MAGIC, 75, 73_000);
		var ranged = new SkillGap(Stop.COA_START, Skill.RANGED, 62, 70_000);
		var defence = new SkillGap(Stop.KR_START, Skill.DEFENCE, 65, 65_000);
		var prayer = new SkillGap(Stop.WGS_START, Skill.PRAYER, 60, 52_000);
		var plan = QuestLampPlan.plan(List.of(magic, ranged, defence, prayer),
			Set.of(Skill.MAGIC, Skill.RANGED, Skill.DEFENCE, Skill.PRAYER), Map.of(QuestLampPlan.Reward.GRAVEYARD, 2),
			skill -> 35, Set.of(Skill.MAGIC, Skill.RANGED, Skill.PRAYER));
		assertEquals(List.of(prayer, defence), plan.stream().map(QuestLampPlan.Recommendation::getTarget).collect(Collectors.toList()));
		assertEquals(List.of(0, 0), plan.stream().map(QuestLampPlan.Recommendation::getRemainingXp).collect(Collectors.toList()));
	}

	@Test
	void mudfootAndGillieLampsUseOnlyEligibleCombatSkills()
	{
		var crafting = new SkillGap(Stop.LD_START, Skill.CRAFTING, 61, 100);
		var prayer = new SkillGap(Stop.WGS_START, Skill.PRAYER, 43, 1_850);
		var gaps = List.of(crafting, prayer);
		var eligible = Set.of(Skill.CRAFTING, Skill.PRAYER);
		var plan = QuestLampPlan.plan(gaps, eligible, Map.of(QuestLampPlan.Reward.MUDFOOT, 4), skill -> 42,
			Set.of(Skill.CRAFTING));
		assertEquals(List.of(prayer, prayer, prayer, prayer), plan.stream()
			.map(QuestLampPlan.Recommendation::getTarget).collect(Collectors.toList()));
		assertEquals(List.of(1_350, 850, 350, 0), plan.stream()
			.map(QuestLampPlan.Recommendation::getRemainingXp).collect(Collectors.toList()));
		assertEquals(3, QuestLampPlan.plan(gaps, eligible, Map.of(QuestLampPlan.Reward.MUDFOOT, 3), skill -> 42).size());
		var gillie = QuestLampPlan.plan(gaps, eligible, Map.of(QuestLampPlan.Reward.MILK, 1), skill -> 42,
			Set.of(Skill.CRAFTING));
		assertEquals(1, gillie.size());
		assertEquals(prayer, gillie.get(0).getTarget());
		assertEquals(850, gillie.get(0).getRemainingXp());
	}

	@Test
	void brassicanLampCanCloseTheEarlyAttackGapBeforeLevelFifty()
	{
		var attack = new SkillGap(Stop.SIN_START, Skill.ATTACK, 50, 710);
		var fletching = new SkillGap(Stop.SIN_START, Skill.FLETCHING, 60, 91_582);
		var slayer = new SkillGap(Stop.MM2_START, Skill.SLAYER, 69, 2_490);
		var advice = QuestLampPlan.plan(List.of(attack, fletching, slayer), Set.of(Skill.ATTACK, Skill.FLETCHING, Skill.SLAYER),
			Map.of(QuestLampPlan.Reward.LEAF, 1), skill -> 49, Set.of(Skill.FLETCHING, Skill.SLAYER));
		assertEquals(1, advice.size());
		assertEquals(attack, advice.get(0).getTarget());
		assertEquals(2_500, advice.get(0).getXp());
		assertEquals(0, advice.get(0).getRemainingXp());
	}

	@Test
	void respectsRestrictedSkillsBaseLevelsAndObservedQuantities()
	{
		var attack = new SkillGap(Stop.D2_START, Skill.ATTACK, 70, 97_000);
		var magic = new SkillGap(Stop.D2_START, Skill.MAGIC, 75, 12_000);
		var prayer = new SkillGap(Stop.WGS_START, Skill.PRAYER, 60, 200);
		var craft = new SkillGap(Stop.LD_START, Skill.CRAFTING, 61, 25_000);
		var allGaps = List.of(attack, magic, prayer, craft);
		var baseLevels = Map.of(Skill.ATTACK, 67, Skill.MAGIC, 74, Skill.PRAYER, 59, Skill.CRAFTING, 60);
		var carried = Map.of(QuestLampPlan.Reward.DREAM, 1, QuestLampPlan.Reward.ANCIENT, 1,
			QuestLampPlan.Reward.FAVOUR, 2);

		var plan = QuestLampPlan.plan(allGaps, baseLevels.keySet(), carried, baseLevels::get);

		assertEquals(List.of(magic, attack, prayer, craft), plan.stream().map(QuestLampPlan.Recommendation::getTarget)
			.collect(Collectors.toList()));
		assertEquals(List.of(0, 0, 0, 15_000), plan.stream().map(QuestLampPlan.Recommendation::getRemainingXp)
			.collect(Collectors.toList()));
	}
}
