package com.questweaver.planner;

import com.questweaver.planner.LumbridgeTrip.Stop;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import lombok.Value;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;

/** Recommends skill choices for observed lamps and available quest hand-ins. */
final class QuestLampPlan
{
	// Assign restricted lamps before broad ones so they can cover eligible gaps first.
	enum Reward
	{
		DREAM(ItemID.DREAM_LANTERN, Stop.DM_LAMP, "dreamy lamp", 15_000, 1, 1,
			Set.of(Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS, Skill.RANGED, Skill.MAGIC)),
		ANCIENT(ItemID.DT2_REWARD_LAMP, Stop.DT2_LAMPS, "Desert Treasure II ancient lamp", 100_000, 3, 60,
			Set.copyOf(DreamMentorProgress.COMBAT_SKILLS)),
		DAWN(ItemID.VMQ4_REWARD_LAMP, null, "Final Dawn lamp", 55_000, 1, 40,
			Set.copyOf(DreamMentorProgress.COMBAT_SKILLS)),
		THEATRE(ItemID.TOBQUEST_LAMP, Stop.NIGHT_LAMPS, "A Night at the Theatre lamp", 20_000, 4,
			TheatreProgress.LAMP_MIN_LEVEL, Set.copyOf(TheatreProgress.LAMP_SKILLS)),
		DEMON(ItemID.DEMON_SLAYER_LAMP, Stop.DEMON_LAMPS, "Demon Slayer combat lamp", 1_000, 2, 1,
			Set.copyOf(DreamMentorProgress.COMBAT_SKILLS)),
		MUDFOOT(ItemID.MBA_LAMP, Stop.MBA_LAMPS, "Mudfoot combat lamp", 500, 4, 1,
			Set.copyOf(DreamMentorProgress.COMBAT_SKILLS)),
		KNIGHTS(ItemID.BKF_LAMP, null, "Black Knights’ Fortress lamp", 1_000, 2, 1,
			Set.copyOf(DreamMentorProgress.COMBAT_SKILLS)),
		LEAF(ItemID.ANL_COMBAT_LAMP, Stop.LEAF_LAMP, "Brassican combat lamp", 2_500, 1, 1,
			Set.copyOf(DreamMentorProgress.COMBAT_SKILLS)),
		MILK(ItemID.COWBOSS_REWARD_LAMP, Stop.MILK_LAMP, "Gillie’s combat lamp", 1_000, 1, 1,
			Set.copyOf(DreamMentorProgress.COMBAT_SKILLS)),
		ISLES(-1, Stop.FI_FINISH, "Fremennik Isles reward", 10_000, 1, 1,
			Set.of(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS)),
		TOURIST(-1, Stop.TOUR_FINISH, "Tourist Trap reward", TouristProgress.REWARD_XP, 1, 1,
			TouristProgress.REWARD_SKILLS),
		STORM(-1, Stop.STORM_FINISH, "Shadow of the Storm reward", 10_000, 1, 1,
			Set.of(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS, Skill.RANGED, Skill.MAGIC)),
		GRAVEYARD(ItemID.GRAVEYARD_REWARD_LAMP, Stop.GY_LAMP, "salt-crusted lamp", GraveyardProgress.LAMP_XP, 2, 1,
			Set.of(Skill.ATTACK, Skill.STRENGTH, Skill.DEFENCE, Skill.HITPOINTS, Skill.PRAYER)),
		LEGENDS(-1, Stop.LG_TRAIN, "Legends’ Quest reward", 30_000, 1, 1,
			Set.of(Skill.ATTACK, Skill.DEFENCE, Skill.STRENGTH, Skill.HITPOINTS, Skill.PRAYER, Skill.MAGIC,
				Skill.WOODCUTTING, Skill.CRAFTING, Skill.SMITHING, Skill.HERBLORE, Skill.AGILITY, Skill.THIEVING)),
		FEAST(ItemID.HUNDRED_REWARDLAMP, Stop.RFD_F_LAMP, "Recipe for Disaster lamp", 20_000, 1, 50, Set.of()),
		RANSOM(ItemID.KR_REWARD_LAMP, Stop.KR_LAMP, "King’s Ransom lamp", 5_000, 1, 50, Set.of()),
		BLESSED(ItemID.BRAIN_BLESSED_LAMP, Stop.BRA_LAMP, "blessed lamp", 5_000, 1, 31, Set.of()),
		FAVOUR(ItemID.THOSF_REWARD_LAMP, Stop.FAVOUR_LAMPS, "One Small Favour lamp", 10_000, 2, 30, Set.of()),
		KINGDOM(ItemID.AKD_LAMP, null, "A Kingdom Divided lamp", 10_000, 2, 40, Set.of()),
		ANTIQUE(ItemID.TWOCATS_REWARDLAMP, Stop.FT2_LAMP, "antique lamp", 2_500, 3, 30, Set.of()),
		HALLOW_TOME(ItemID.MYQ3_XP_TOME_3, Stop.HALLOW_TOME, "Darkness of Hallowvale tome", 2_000, 3, 30, Set.of()),
		HOPE_TOME(ItemID.MYQ4_XP_TOME, Stop.HOPE_TOME, "A Taste of Hope tome", 2_500, 1, 35, Set.of()),
		// The same item remains in the inventory between chapters. Re-evaluate after each observed award.
		SIN_TOME(ItemID.MYQ5_XP_TOME, Stop.SIN_TOME, "Sins of the Father tome", 15_000, 1, 60, Set.of()),
		BLOOD_TOME(ItemID.MYQ6_XP_TOME, Stop.BLOOD_TOME, "Blood Moon Rises tome", 30_000, 1, 70, Set.of()),
		MUSEUM_GHOSTS(ItemID.VM_REWARD_GHOSTS, null, "Curse of the Empty Lord museum lamp", 10_000, 1, 50, Set.of()),
		MUSEUM_DEFENDER(ItemID.VM_REWARD_DOV, null, "Defender of Varrock museum lamp", 5_000, 1, 30, Set.of()),
		MUSEUM_MERLIN(ItemID.VM_REWARD_MERLIN, null, "Merlin’s Crystal museum lamp", 1_000, 1, 20, Set.of()),
		MUSEUM_ARRAV(ItemID.VM_REWARD_ARRAV, null, "Shield of Arrav museum lamp", 1_000, 1, 20, Set.of()),
		MUSEUM_HISTORY(ItemID.VM_REWARD_HISTORY, null, "Making History museum lamp", 1_000, 1, 20, Set.of()),
		X_MARKS(ItemID.CLUEQUEST_LAMP, null, "X Marks the Spot lamp", 300, 1, 1, Set.of()),
		KOUREND(ItemID.VEOS_LAMP, null, "Client of Kourend lamp", 500, 2, 1, Set.of()),
		ERNEST(ItemID.ERNEST_CHICKEN_LAMP, Stop.ERNEST_LAMP, "Ernest the Chicken lamp", 500, 1, 1, Set.of()),
		ARRAV(ItemID.SOA_LAMP, null, "Shield of Arrav lamp", 500, 1, 1, Set.of()),
		ROMEO(ItemID.RANDJ_LAMP, Stop.ROMEO_LAMP, "Romeo & Juliet lamp", 500, 1, 1, Set.of());

		final int itemId;
		final Stop checkpoint;
		final String name;
		final int xp;
		final int maximumCount;
		final int minimumLevel;
		final Set<Skill> allowedSkills;

		Reward(int itemId, Stop checkpoint, String name, int xp, int maximumCount, int minimumLevel,
			Set<Skill> allowedSkills)
		{
			this.itemId = itemId;
			this.checkpoint = checkpoint;
			this.name = name;
			this.xp = xp;
			this.maximumCount = maximumCount;
			this.minimumLevel = minimumLevel;
			this.allowedSkills = allowedSkills;
		}

		String title()
		{
			return Character.toUpperCase(name.charAt(0)) + name.substring(1);
		}
	}

	@Value
	static class Recommendation
	{
		Reward reward;
		int xp;
		SkillGap target;
		int remainingXp;

		String instruction()
		{
			if (reward.itemId < 0)
			{
				return String.format(Locale.ENGLISH, "Choose %,d %s XP in the %s dialogue.",
					xp, target.getSkill().getName(), reward.name);
			}
			return String.format(Locale.ENGLISH, "Use the %s for %,d %s XP.",
				reward.name, xp, target.getSkill().getName());
		}

		String outcome()
		{
			String gate = target.getCheckpoint().quest.getName() + " · " + target.getSkill().getName() + " " + target.getLevel();
			return remainingXp == 0 ? gate + " · XP requirement covered by projected rewards"
				: String.format(Locale.ENGLISH, "%s · %,d XP still needed after this reward and scheduled rewards", gate, remainingXp);
		}
	}

	static List<Recommendation> plan(List<SkillGap> gaps, Set<Skill> eligible, Map<Reward, Integer> carried,
		ToIntFunction<Skill> realLevel)
	{
		return plan(gaps, eligible, carried, realLevel, Set.of());
	}

	static List<Recommendation> plan(List<SkillGap> gaps, Set<Skill> eligible, Map<Reward, Integer> carried,
		ToIntFunction<Skill> realLevel, Set<Skill> preferredSkills)
	{
		return plan(gaps, List.of(), eligible, carried, realLevel, preferredSkills);
	}

	/**
	 * @param gaps levels that hold up the current route
	 * @param capeGaps levels needed by any unfinished quest, used when a reward cannot help the route
	 */
	static List<Recommendation> plan(List<SkillGap> gaps, List<SkillGap> capeGaps, Set<Skill> eligible,
		Map<Reward, Integer> carried, ToIntFunction<Skill> realLevel, Set<Skill> preferredSkills)
	{
		Map<Skill, Integer> assigned = new EnumMap<>(Skill.class);
		List<Recommendation> result = new ArrayList<>();
		for (Reward reward : Reward.values())
		{
			int count = Math.min(carried.getOrDefault(reward, 0), reward.maximumCount);
			if (count == 0) continue;
			Predicate<SkillGap> usable = gap -> eligible.contains(gap.getSkill())
				&& (reward.allowedSkills.isEmpty() || reward.allowedSkills.contains(gap.getSkill()))
				&& realLevel.applyAsInt(gap.getSkill()) >= reward.minimumLevel;
			var targets = gaps.stream().filter(usable).collect(Collectors.toList());
			var later = capeGaps.stream().filter(usable).collect(Collectors.toList());
			for (int lamp = 0; lamp < count; lamp++) recommend(targets, later, assigned, result, reward, preferredSkills);
		}
		return List.copyOf(result);
	}

	private static void recommend(List<SkillGap> gaps, List<SkillGap> capeGaps, Map<Skill, Integer> assigned,
		List<Recommendation> result, Reward reward, Set<Skill> preferredSkills)
	{
		// Starred skills come first. After those, a level that holds up the route beats one needed later.
		Predicate<SkillGap> starred = gap -> preferredSkills.contains(gap.getSkill());
		routeGap(gaps, assigned, reward, starred)
			.or(() -> largestGap(capeGaps, assigned, starred))
			.or(() -> routeGap(gaps, assigned, reward, gap -> true))
			.or(() -> largestGap(capeGaps, assigned, gap -> true))
			.ifPresent(gap -> {
				assigned.merge(gap.getSkill(), reward.xp, Integer::sum);
				result.add(new Recommendation(reward, reward.xp, gap, Math.max(0, remaining(gap, assigned))));
			});
	}

	private static Optional<SkillGap> routeGap(List<SkillGap> gaps, Map<Skill, Integer> assigned, Reward reward,
		Predicate<SkillGap> wanted)
	{
		// Prefer a gate this lamp can finish. Otherwise favour a gap the reward covers the largest share of.
		return gaps.stream().filter(wanted).filter(gap -> remaining(gap, assigned) > 0)
			.min(Comparator.<SkillGap>comparingInt(gap -> {
				int left = remaining(gap, assigned);
				return left <= reward.xp ? reward.xp - left : left;
			}).thenComparing(SkillGap::getCheckpoint).thenComparing(SkillGap::getSkill));
	}

	private static Optional<SkillGap> largestGap(List<SkillGap> gaps, Map<Skill, Integer> assigned, Predicate<SkillGap> wanted)
	{
		return gaps.stream().filter(wanted).filter(gap -> remaining(gap, assigned) > 0)
			.max(Comparator.<SkillGap>comparingInt(gap -> remaining(gap, assigned))
				.thenComparing(SkillGap::getSkill, Comparator.reverseOrder()));
	}

	private static int remaining(SkillGap gap, Map<Skill, Integer> assigned)
	{
		return gap.getXpAfterRewards() - assigned.getOrDefault(gap.getSkill(), 0);
	}

	private QuestLampPlan() {}
}
