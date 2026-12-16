namespace QuestWeaver;

public static class Feasibility
{
    public static string[] Validate(Plan plan, Snapshot profile, Preferences prefs, DateTimeOffset now, Catalogue? catalogue = null)
    {
        var findings = new List<string>();
        var ledger = new Supplies(profile, prefs, now);
        var positions = new Dictionary<string, int>(prefs.Checkpoints ?? []);
        var entries = catalogue?.Entries ?? plan.Trips.SelectMany(t => t.Objectives).Select(o => o.Quest)
            .Concat(plan.Unresolved.Select(x => x.Quest)).DistinctBy(q => q.Key).ToArray();
        var done = (profile.Quests.Data ?? []).Where(q => q.State == QuestState.FINISHED)
            .Select(q => Catalogue.Normalize(q.Name)).ToHashSet();
        foreach (var q in entries.Where(q => prefs.ConfirmedComplete?.Contains(Planner.CheckpointKey(q),
            StringComparer.Ordinal) == true))
            done.Add(Catalogue.Normalize(q.Name));
        var xp = (profile.Stats.Data ?? []).ToDictionary(x => Catalogue.Normalize(x.Key), x => x.Value.Experience);
        var points = prefs.QuestPoints;
        var access = (prefs.Unlocks ?? []).ToHashSet();
        foreach (var model in Catalogue.Models.Values.Where(m => done.Contains(Catalogue.Normalize(m.Name))))
            access.UnionWith(model.Unlocks ?? []);
        foreach (var trip in plan.Trips)
        {
            var load = ledger.Prepare(trip.Objectives);
            if (load == null || load.FreeSlots != trip.FreeSlots || !load.Lines.SequenceEqual(trip.Supplies) ||
                load.Bank != trip.BankVisit)
                findings.Add("Inventory or supply mismatch at " + trip.Region);
            if (load != null) ledger = load.Ledger;
            foreach (var o in trip.Objectives)
            {
                var key = Planner.CheckpointKey(o.Quest);
                var model = o.Quest.Route!;
                if (Planner.Block(model, done, xp, points, access) is { } block)
                    findings.Add(o.Quest.Name + " · " + block);
                if (positions.GetValueOrDefault(key) != o.Index || done.Contains(Catalogue.Normalize(o.Quest.Name)))
                    findings.Add("Out-of-order checkpoint for " + o.Quest.Name);
                if (o.Stop.Key != model.Stops[o.Index].Key || o.Final != (o.Index == model.Stops.Length - 1))
                    findings.Add("Invalid checkpoint boundary for " + o.Quest.Name);
                positions[key] = o.Index + 1;
                if (!o.Final) continue;
                done.Add(Catalogue.Normalize(o.Quest.Name));
                points += model.Points;
                access.UnionWith(model.Unlocks ?? []);
                foreach (var award in model.Rewards) Credit(award.Skill, award.Xp);
                var allocations = (trip.Lamps ?? []).Where(l => l.QuestKey == o.Quest.Key).ToArray();
                if (allocations.Length > (model.Lamp?.Count ?? 0))
                    findings.Add("Too many lamp allocations for " + o.Quest.Name);
                foreach (var lampUse in allocations)
                {
                    if (model.Lamp is not { } lamp || lampUse.Xp != lamp.Xp || !lamp.Skills.Contains(lampUse.Skill) ||
                        xp.GetValueOrDefault(Catalogue.Normalize(lampUse.Skill), -1) < Experience.At(lamp.MinimumLevel))
                        findings.Add("Ineligible reward allocation for " + o.Quest.Name);
                    else Credit(lampUse.Skill, lampUse.Xp);
                }
            }
        }
        return [.. findings];

        void Credit(string skill, int amount)
        {
            string key = Catalogue.Normalize(skill);
            if (xp.ContainsKey(key)) xp[key] = Math.Min(200_000_000, xp[key] + amount);
        }
    }
}
