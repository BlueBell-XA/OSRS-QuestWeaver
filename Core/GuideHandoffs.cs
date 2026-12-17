namespace QuestWeaver;

public record GuideSuggestion(Quest Quest, int TrainingXpSaved)
{
    public bool HasParsedRequirements =>
        Quest.Facts is { RequirementsFieldFound: true, StructuredSkillGates: not null };
}

public record GuideReward(Quest Quest, Award[] Fixed, LampRecommendation[] Choices, int TrainingXpSaved, int Stage = 0)
{
    public bool HasXp => Fixed.Length > 0 || Choices.Length > 0;
}

public static class GuideHandoffs
{
    private sealed record GuideOverride(string? StartRegion, long ReviewedRevision, Lamp? ChoiceReward,
        string[]? ChoiceRewardSignatures);

    private static readonly Dictionary<string, GuideOverride> Overrides =
        Catalogue.Resource<Dictionary<string, GuideOverride>>("guide-overrides.json");

    public static string? StartRegion(Quest quest) =>
        Overrides.GetValueOrDefault(quest.Key)?.StartRegion ?? Travel.ResolveGuideRegion(quest.Facts?.StartRegion);

    public static bool ChoiceRewardNeedsReview(Quest quest) =>
        Overrides.GetValueOrDefault(quest.Key)?.ChoiceReward != null && ReviewedChoice(quest) == null;

    private static Lamp? ReviewedChoice(Quest quest)
    {
        if (Overrides.GetValueOrDefault(quest.Key) is not { ChoiceReward: { } reward } source ||
            quest.Facts is not { RequirementsFieldFound: true, StructuredSkillGates: not null }) return null;

        // A newer quest page can keep the reviewed XP only if the parser still
        // recognises the same reward and restrictions. An unrecognised bullet
        // is safe to use only on the exact revision reviewed by hand.
        if (quest.Revision == source.ReviewedRevision) return reward;
        return quest.Revision > source.ReviewedRevision &&
            source.ChoiceRewardSignatures is { Length: > 0 } signatures &&
            quest.Facts.ChoiceRewardSignatures is { } latest &&
            signatures.SequenceEqual(latest, StringComparer.Ordinal) ? reward : null;
    }

    public static GuideSuggestion? Suggest(Catalogue catalogue, Snapshot snapshot, Preferences preferences,
        Training? training = null) => Available(catalogue, snapshot, preferences, training).FirstOrDefault();

    internal static GuideSuggestion[] Available(Catalogue catalogue, Snapshot snapshot, Preferences preferences,
        Training? training = null)
    {
        if (snapshot.Stats.Data is not { } stats || snapshot.Quests.Data is not { } exports) return [];
        var manuallyCompleted = (preferences.ConfirmedComplete ?? []).ToHashSet(StringComparer.Ordinal);
        var completed = Planner.CompletedNames(catalogue, q => Planner.State(q, exports) == QuestState.FINISHED ||
            manuallyCompleted.Contains(Planner.CheckpointKey(q)));
        var points = QuestPoints.Count(catalogue, snapshot, preferences).Effective;
        var xp = stats.ToDictionary(s => Catalogue.Normalize(s.Key), s => s.Value.Experience);
        return Available(catalogue, snapshot, completed, points, xp, training, "");
    }

    internal static GuideSuggestion[] Available(Catalogue catalogue, Snapshot snapshot, HashSet<string> completed,
        int points, Dictionary<string, int> xp, Training? training, string region, bool includeBlocked = false)
    {
        if (snapshot is not { Stats: { Message: "Ready", Data: not null }, Quests.Message: "Ready" } ||
            snapshot.CoreSessionMismatch || snapshot.Quests.Data is not { } exports) return [];

        var progress = catalogue.Entries.ToDictionary(q => q.Key, q => Planner.State(q, exports));
        var work = Planner.RequiredWork(catalogue, completed)
            .Where(q => !completed.Contains(Catalogue.Normalize(q.Name))).ToArray();
        var requiredBy = work.SelectMany(q => Planner.Requirements(q).Select(Catalogue.Normalize).Distinct())
            .GroupBy(p => p).ToDictionary(g => g.Key, g => g.Count());
        var chapterParents = catalogue.Entries.Select(q => q.Parent).OfType<string>()
            .Select(Catalogue.Normalize).ToHashSet();

        var trainingSkill = Catalogue.Normalize(training?.Skill ?? "");
        // A started quest with incomplete facts can be resumed through its guide.
        // Only pages with parsed requirements can suggest a training saving.
        return work
            .Where(q => q is { Route: null, Classified: true } &&
                !chapterParents.Contains(Catalogue.Normalize(q.Name)) &&
                progress[q.Key] is QuestState.NOT_STARTED or QuestState.IN_PROGRESS)
            .Where(q => includeBlocked || KnownBlock(q.Facts, points, xp, completed) == null)
            .Select(q => new GuideSuggestion(q, 0))
            .Where(option => option.HasParsedRequirements || progress[option.Quest.Key] == QuestState.IN_PROGRESS)
            .Select(option => option.HasParsedRequirements && training != null
                ? option with { TrainingXpSaved = (int)Math.Min(training.Xp, option.Quest.Facts!.FixedRewards
                    .Where(a => Catalogue.Normalize(a.Skill) == trainingSkill).Sum(a => (long)a.Xp)) }
                : option)
            .OrderByDescending(option => option.TrainingXpSaved)
            .ThenBy(option => progress[option.Quest.Key] == QuestState.NOT_STARTED && StartRegion(option.Quest) is { } start
                ? Travel.GuideWalkMinutes(region, start) ?? int.MaxValue
                : int.MaxValue)
            .ThenByDescending(option => progress[option.Quest.Key] == QuestState.IN_PROGRESS)
            .ThenByDescending(option => option.HasParsedRequirements)
            .ThenByDescending(option => requiredBy.GetValueOrDefault(Catalogue.Normalize(option.Quest.Name)))
            .ThenBy(option => option.Quest.Name, StringComparer.Ordinal)
            .ToArray();
    }

    internal static GuideReward[] PlanRewards(Catalogue catalogue, GuideSuggestion[] candidates,
        (string Quest, Gate Gate)[] goals, Dictionary<string, int> xp, HashSet<string> completed, int points, HashSet<string> access,
        Preferences preferences, Training? training, int trainingGap)
    {
        if (candidates.Length == 0 || goals.Length == 0) return [];
        var balance = new Dictionary<string, int>(xp);
        string trainingSkill = Catalogue.Normalize(training?.Skill ?? "");
        if (training != null && balance.ContainsKey(trainingSkill))
            balance[trainingSkill] += training.Xp - trainingGap;
        var reached = new HashSet<string>(completed);
        var targets = goals.GroupBy(goal => Catalogue.Normalize(goal.Gate.Skill))
            .ToDictionary(group => group.Key, group =>
            {
                var best = group.MaxBy(goal => Planner.BaseLevelNeeded(goal.Gate, access));
                return (best.Quest, Level: Planner.BaseLevelNeeded(best.Gate, access));
            });

        var byName = candidates.Where(candidate => candidate.HasParsedRequirements)
            .GroupBy(candidate => Catalogue.Normalize(candidate.Quest.Name))
            .ToDictionary(group => group.Key, group => group.First());
        var prerequisites = RewardPrerequisites();
        int startingPoints = points;
        var projected = new List<(GuideReward Reward, int Points)>();
        for (int stage = 0; ; stage++)
        {
            var ready = byName.Where(option => !reached.Contains(option.Key) &&
                KnownBlock(option.Value.Quest.Facts, points, balance, reached) == null)
                .Select(option => option.Value).ToArray();
            var wave = PlanStage(ready);
            if (wave.Length == 0) break;

            // A named prerequisite can advance the chain even if its reward
            // is irrelevant to the current skill gaps.
            foreach (var reward in wave)
            {
                int earned = QuestPoints.ForCompletion(reward.Quest, reached, catalogue.Entries);
                points += earned;
                reached.Add(Catalogue.Normalize(reward.Quest.Name));
                projected.Add((reward with { Stage = stage }, earned));
            }
        }
        return KeepRewardPaths(projected, startingPoints);

        HashSet<string> RewardPrerequisites()
        {
            var relevant = byName.Values.Where(candidate =>
                candidate.Quest.Facts!.FixedRewards.Any(award => Gap(award.Skill) > 0) ||
                ReviewedChoice(candidate.Quest)?.Options.Any(skill => Gap(skill) > 0) == true);
            var pending = new Stack<string>(relevant.SelectMany(candidate => Planner.Requirements(candidate.Quest))
                .Select(Catalogue.Normalize));
            var names = new HashSet<string>();
            while (pending.TryPop(out var key))
            {
                if (completed.Contains(key) || !byName.TryGetValue(key, out var prerequisite) || !names.Add(key))
                    continue;
                foreach (var requirement in Planner.Requirements(prerequisite.Quest))
                    pending.Push(Catalogue.Normalize(requirement));
            }
            return names;
        }

        GuideReward[] PlanStage(GuideSuggestion[] ready)
        {
            var startingXp = new Dictionary<string, int>(balance);
            // Fixed rewards from this wave reduce the gaps first. A lamp
            // still uses the skill eligibility from before this wave.
            var rewards = ready.Select(option =>
            {
                var fixedAwards = option.Quest.Facts!.FixedRewards.Where(award =>
                    targets.ContainsKey(Catalogue.Normalize(award.Skill)) && Gap(award.Skill) > 0).ToArray();
                int saved = fixedAwards.Sum(Credit);
                return new GuideReward(option.Quest, fixedAwards, [], saved);
            }).ToArray();
            var choicesBySource = rewards.Select((reward, index) => (Index: index, Lamp: ReviewedChoice(reward.Quest)))
                .Where(source => source.Lamp != null).OrderBy(source => source.Lamp!.Options.Count());
            foreach (var (index, reviewed) in choicesBySource)
            {
                var source = rewards[index];
                var lamp = reviewed!;
                var choices = new List<LampRecommendation>();
                int saved = source.TrainingXpSaved;
                for (int awardIndex = 0; awardIndex < lamp.Count; awardIndex++)
                {
                    var skill = lamp.Options.Where(skill => lamp.CanUse(skill, startingXp, reached, access) && Gap(skill) > 0)
                        .OrderByDescending(skill => preferences.RewardMinutesFor(skill, Math.Min(lamp.Xp, Gap(skill))))
                        .ThenByDescending(skill => preferences.TrainingMinutesFor(skill, Gap(skill)))
                        .ThenBy(skill => skill, StringComparer.Ordinal).FirstOrDefault();
                    if (skill == null) break;
                    var target = targets[Catalogue.Normalize(skill)];
                    saved += Credit(new(skill, lamp.Xp));
                    choices.Add(new(new(source.Quest.Key, skill, lamp.Xp), target.Quest, target.Level, Gap(skill)));
                }
                rewards[index] = source with { Choices = [.. choices], TrainingXpSaved = saved };
            }
            return rewards.Where(reward => reward.HasXp || prerequisites.Contains(Catalogue.Normalize(reward.Quest.Name)))
                .OrderByDescending(reward => reward.TrainingXpSaved).ToArray();
        }

        int Gap(string skill)
        {
            var key = Catalogue.Normalize(skill);
            return targets.TryGetValue(key, out var target) && balance.TryGetValue(key, out int current)
                ? Math.Max(0, Experience.At(target.Level) - current) : 0;
        }

        int Credit(Award award)
        {
            var key = Catalogue.Normalize(award.Skill);
            if (!balance.TryGetValue(key, out int current)) return 0;
            int saved = 0;
            if (key == trainingSkill)
            {
                saved = Math.Min(trainingGap, award.Xp);
                trainingGap -= saved;
            }
            balance[key] = (int)Math.Min(200_000_000, (long)current + award.Xp);
            return saved;
        }
    }

    private static GuideReward[] KeepRewardPaths(List<(GuideReward Reward, int Points)> projected, int startingPoints)
    {
        var retained = projected.Where(entry => entry.Reward.HasXp)
            .Select(entry => Catalogue.Normalize(entry.Reward.Quest.Name)).ToHashSet();
        if (retained.Count == 0) return [];

        // Walk backwards so a newly retained prerequisite can in turn keep
        // its own earlier prerequisites and any required point sources.
        foreach (var (reward, _) in projected.AsEnumerable().Reverse())
        {
            if (!retained.Contains(Catalogue.Normalize(reward.Quest.Name))) continue;
            retained.UnionWith(Planner.Requirements(reward.Quest).Select(Catalogue.Normalize));
            int pointsNeeded = (reward.Quest.Facts?.MinimumQuestPoints ?? 0) - startingPoints;
            if (pointsNeeded <= 0) continue;
            var earlier = projected.TakeWhile(entry => entry.Reward.Stage < reward.Stage).Where(entry => entry.Points > 0);
            pointsNeeded -= earlier.Where(entry => retained.Contains(Catalogue.Normalize(entry.Reward.Quest.Name)))
                .Sum(entry => entry.Points);
            foreach (var entry in earlier)
            {
                if (pointsNeeded <= 0) break;
                if (retained.Add(Catalogue.Normalize(entry.Reward.Quest.Name))) pointsNeeded -= entry.Points;
            }
        }
        return projected.Where(entry => retained.Contains(Catalogue.Normalize(entry.Reward.Quest.Name)))
            .Select(entry => entry.Reward).ToArray();
    }

    public static Quest[] MissingPrerequisites(Quest target, Catalogue catalogue, Snapshot snapshot, Preferences preferences)
    {
        var required = Planner.Requirements(target).Select(Catalogue.Normalize).ToHashSet(StringComparer.Ordinal);
        var exports = snapshot.Quests.Data ?? [];
        var manual = (preferences.ConfirmedComplete ?? []).ToHashSet(StringComparer.Ordinal);
        var completed = Planner.CompletedNames(catalogue, q => Planner.State(q, exports) == QuestState.FINISHED ||
            manual.Contains(Planner.CheckpointKey(q)));
        return catalogue.Entries.Where(q => required.Contains(Catalogue.Normalize(q.Name)) &&
            !completed.Contains(Catalogue.Normalize(q.Name)))
            .OrderBy(q => q.Name, StringComparer.Ordinal).ToArray();
    }

    internal static string? KnownBlock(WikiFacts? facts, int points, Dictionary<string, int> xp,
        HashSet<string> completed)
    {
        if (facts == null) return null;
        var prerequisite = facts.Prerequisites.FirstOrDefault(q => !completed.Contains(Catalogue.Normalize(q)));
        if (prerequisite != null) return $"Complete {prerequisite} first.";
        if (facts.MinimumQuestPoints is int requiredPoints && points < requiredPoints)
            return $"Confirm or earn {requiredPoints} quest points.";
        foreach (var gate in facts.StructuredSkillGates ?? [])
        {
            if (!xp.TryGetValue(Catalogue.Normalize(gate.Skill), out int current))
                return $"Refresh {gate.Skill} XP.";
            if (current < Experience.At(gate.Level))
                return gate.Boostable == true ? $"{gate.Skill} {gate.Level} required. Check the guide for boost options." :
                    $"Reach {gate.Skill} {gate.Level}.";
        }
        return null;
    }
}
