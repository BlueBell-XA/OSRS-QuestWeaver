namespace QuestWeaver;

public record GuideSuggestion(Quest Quest, int TrainingXpSaved)
{
    public bool HasParsedRequirements =>
        Quest.Facts is { RequirementsFieldFound: true, StructuredSkillGates: not null };
}

public static class GuideHandoffs
{
    public static GuideSuggestion? Suggest(Catalogue catalogue, Snapshot snapshot, Preferences preferences,
        Training? training = null)
    {
        if (snapshot.Stats.Data is not { } stats || snapshot.Quests.Data is not { } exports) return null;
        var manuallyCompleted = (preferences.ConfirmedComplete ?? []).ToHashSet(StringComparer.Ordinal);
        var completed = Planner.CompletedNames(catalogue, q => Planner.State(q, exports) == QuestState.FINISHED ||
            manuallyCompleted.Contains(Planner.CheckpointKey(q)));
        var points = QuestPoints.Count(catalogue, snapshot, preferences).Effective;
        var xp = stats.ToDictionary(s => Catalogue.Normalize(s.Key), s => s.Value.Experience);
        return Suggest(catalogue, snapshot, completed, points, xp, training);
    }

    internal static GuideSuggestion? Suggest(Catalogue catalogue, Snapshot snapshot, HashSet<string> completed,
        int points, Dictionary<string, int> xp, Training? training)
    {
        if (snapshot is not { Stats: { Message: "Ready", Data: not null }, Quests.Message: "Ready" } ||
            snapshot.CoreSessionMismatch || snapshot.Quests.Data is not { } exports) return null;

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
            .Where(q => KnownBlock(q.Facts, points, xp, completed) == null)
            .Select(q => new GuideSuggestion(q, 0))
            .Where(option => option.HasParsedRequirements || progress[option.Quest.Key] == QuestState.IN_PROGRESS)
            .Select(option => option.HasParsedRequirements && training != null
                ? option with { TrainingXpSaved = (int)Math.Min(training.Xp, option.Quest.Facts!.FixedRewards
                    .Where(a => Catalogue.Normalize(a.Skill) == trainingSkill).Sum(a => (long)a.Xp)) }
                : option)
            .OrderByDescending(option => option.TrainingXpSaved)
            .ThenByDescending(option => progress[option.Quest.Key] == QuestState.IN_PROGRESS)
            .ThenByDescending(option => option.HasParsedRequirements)
            .ThenByDescending(option => requiredBy.GetValueOrDefault(Catalogue.Normalize(option.Quest.Name)))
            .ThenBy(option => option.Quest.Name, StringComparer.Ordinal)
            .FirstOrDefault();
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
