namespace QuestWeaver;

public record QuestPointTally(int FromCompletedQuests, int Effective, int CompletedWithoutKnownPoints);

public static class QuestPoints
{
    public static QuestPointTally Count(Catalogue catalogue, Snapshot snapshot, Preferences prefs)
    {
        var progress = snapshot.Quests.Data ?? [];
        var confirmed = (prefs.ConfirmedComplete ?? []).ToHashSet(StringComparer.Ordinal);
        var completed = catalogue.Entries.Where(q => Planner.State(q, progress) == QuestState.FINISHED ||
            confirmed.Contains(Planner.CheckpointKey(q))).ToArray();
        var parentTotals = completed.Where(q => q.Cape && q.Parent == null)
            .Where(q => Award(q) != null)
            .Select(q => Catalogue.Normalize(q.Name)).ToHashSet();
        var points = 0;
        var unknown = 0;
        foreach (var quest in completed)
        {
            if (!quest.Cape && quest.Parent == null)
            {
                if (!quest.Classified) unknown++;
                continue;
            }

            // The parent award already includes all chapters. Partial progress awards
            // the completed chapter amounts while the parent is still in progress.
            if (quest.Parent is { } parent && parentTotals.Contains(Catalogue.Normalize(parent))) continue;
            if (Award(quest) is int award)
                points += award;
            else
                unknown++;
        }

        // A confirmed game total and inferred completed rewards both describe the
        // same account at a point in time. Taking their maximum avoids double credit.
        return new(points, Math.Max(points, prefs.QuestPoints), unknown);
    }

    internal static int ForCompletion(Quest quest, HashSet<string> completed, IEnumerable<Quest> entries)
    {
        if (!quest.Cape && quest.Parent == null) return 0;
        if (Award(quest) is not { } award) return 0;
        if (quest.Parent is { } parent)
            return entries.Any(q => q.Cape && Catalogue.Normalize(q.Name) == Catalogue.Normalize(parent) &&
                completed.Contains(Catalogue.Normalize(q.Name)) && Award(q) != null) ? 0 : award;

        var alreadyAwarded = entries.Where(q => q.Parent is { } group &&
            Catalogue.Normalize(group) == Catalogue.Normalize(quest.Name) &&
            completed.Contains(Catalogue.Normalize(q.Name))).Sum(q => Award(q) ?? 0);
        return Math.Max(0, award - alreadyAwarded);
    }

    private static int? Award(Quest quest) => (quest.ListedQuestPoints ?? quest.Route?.Points) is >= 0 and <= 99 and int points
        ? points : null;
}
