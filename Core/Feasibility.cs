namespace QuestWeaver;

public static class Feasibility
{
    public static string[] Validate(Plan plan, Snapshot profile, Preferences prefs, DateTimeOffset now, Catalogue catalogue)
    {
        var findings = new List<string>();
        var ledger = new Supplies(profile, prefs, now);
        var positions = new Dictionary<string, int>(prefs.Checkpoints ?? []);
        foreach (var quest in catalogue.Entries.Where(q => positions.ContainsKey(Planner.CheckpointKey(q))))
            positions[Planner.CheckpointKey(quest)] = prefs.Checkpoint(quest).Boundary;
        var initialPositions = new Dictionary<string, int>(positions);
        var entries = catalogue.Entries;
        var exports = profile.Quests.Data ?? [];
        var initialCompletions = Planner.CompletedNames(catalogue, q =>
            Planner.State(q, exports) == QuestState.FINISHED ||
            prefs.ConfirmedComplete?.Contains(Planner.CheckpointKey(q), StringComparer.Ordinal) == true);
        var done = new HashSet<string>(initialCompletions);
        var cape = entries.Where(q => q.Cape).ToArray();
        var questByKey = entries.ToDictionary(q => q.Key);
        var authoritativeStops = new Dictionary<string, Stop[]>();
        var xp = (profile.Stats.Data ?? []).ToDictionary(x => Catalogue.Normalize(x.Key), x => x.Value.Experience);
        var points = QuestPoints.Count(catalogue, profile, prefs).Effective;
        var access = (prefs.Unlocks ?? []).ToHashSet();
        Planner.InferAccess(xp, access);
        foreach (var q in entries.Where(q => done.Contains(Catalogue.Normalize(q.Name))))
            access.UnionWith(q.Route?.Unlocks ?? []);
        var readyAt = initialPositions.ToDictionary(p => p.Key, p => prefs.RemainingWait(p.Key, p.Value, now));
        var clock = 0;
        var region = prefs.AtPortTyras ? "Port Tyras" : "";
        if (plan.Minutes != plan.Trips.Sum(t => t.Minutes) || plan.BankVisits != plan.Trips.Count(t => t.BankVisit))
            findings.Add("Route totals disagree with its trips.");
        if (plan.KnownCapeQuests != cape.Length || plan.Finished != cape.Count(q => done.Contains(Catalogue.Normalize(q.Name))))
            findings.Add("Cape progress totals disagree with the catalogue and character progress.");
        foreach (var trip in plan.Trips)
        {
            if (trip.Objectives.Length == 0)
            {
                findings.Add("Trip has no checkpoints at " + trip.Region);
                continue;
            }
            if (!plan.Batch && trip.Objectives.Length != 1)
                findings.Add("Quest-by-quest forecast groups checkpoints at " + trip.Region);
            foreach (var training in trip.TrainingBefore ?? [])
            {
                var target = entries.FirstOrDefault(q => q.Name == training.Quest);
                var skill = Catalogue.Normalize(training.Skill);
                if (target?.Route is not { } route || done.Contains(Catalogue.Normalize(target.Name)) ||
                    route.Requires.Any(r => !done.Contains(Catalogue.Normalize(r))) || points < route.MinPoints ||
                    !xp.TryGetValue(skill, out var current) || training.Xp <= 0 ||
                    !TrainingGates(target, route).Any(g => Catalogue.Normalize(g.Skill) == skill &&
                        Planner.BaseLevelNeeded(g, access) == training.Level) ||
                    Experience.At(training.Level) - current != training.Xp ||
                    training.Minutes != prefs.TrainingMinutesFor(training.Skill, training.Xp))
                {
                    findings.Add("Invalid training projection for " + training.Quest);
                    continue;
                }
                Credit(training.Skill, training.Xp);
                Planner.InferAccess(xp, access);
                clock += (int)Math.Ceiling(training.Minutes);
            }
            var objectives = trip.Objectives.Select(Resolve).OfType<Objective>().ToArray();
            if (objectives.Length != trip.Objectives.Length) continue;
            if (trip.Region != objectives[0].Stop.Region)
                findings.Add("Trip does not start at its first checkpoint's destination.");
            var (journey, load) = Travel.Prepare(region, objectives, done, xp, ledger, prefs);
            if (trip.Journey != journey) findings.Add("Travel leg mismatch at " + trip.Region);
            var supplyMinutes = load == null ? 0 : Travel.SupplyMinutes(load.Bank, load.Lines);
            int departAt = clock;
            int firstReadyAt = readyAt.GetValueOrDefault(Planner.CheckpointKey(objectives[0].Quest));
            int expectedWait = Math.Max(0, firstReadyAt - clock - journey.Minutes - supplyMinutes);
            if (expectedWait != trip.WaitMinutes) findings.Add("Wait time mismatch at " + trip.Region);
            clock += expectedWait + journey.Minutes + supplyMinutes;
            if (load == null || load.FreeSlots != trip.FreeSlots || !load.Lines.SequenceEqual(trip.Supplies) ||
                load.Bank != trip.BankVisit)
                findings.Add("Inventory or supply mismatch at " + trip.Region);
            if (load != null) ledger = load.Ledger;
            if (journey.Spell != TravelSpell.None) Credit("magic", Travel.CastingXp(journey.Spell));
            foreach (var allocation in trip.Lamps ?? [])
                if (!objectives.Any(o => o.Final && o.Quest.Key == allocation.QuestKey))
                    findings.Add("Lamp allocation has no finishing checkpoint for " + allocation.QuestKey);
            region = objectives[0].Stop.Region;
            bool walkedBetweenStops = false;
            bool scriptedMove = false;
            foreach (var o in objectives)
            {
                if (scriptedMove) findings.Add("Trip continues after a regional handoff at " + o.Stop.Region);
                if (o.Stop.Region != region)
                {
                    if (walkedBetweenStops || !plan.Batch || Travel.LocalWalkMinutes(region, o.Stop.Region) is not int walk ||
                        objectives.Any(stop => stop.GuideHandoff || stop.Stop.Bank))
                        findings.Add("Unsupported walk between trip checkpoints for " + o.Quest.Name);
                    else clock += walk;
                    walkedBetweenStops = true;
                    region = o.Stop.Region;
                }
                var key = Planner.CheckpointKey(o.Quest);
                var model = o.Quest.Route!;
                if (Planner.Block(model, done, xp, points, access, o.Stop) is { } block)
                    findings.Add(o.Quest.Name + " · " + block);
                if (o.Stop.Unlock is { } unlock && !access.Contains(unlock))
                    findings.Add(o.Quest.Name + " · confirm " + unlock);
                if (readyAt.GetValueOrDefault(key) > clock)
                    findings.Add("Passive timer has not elapsed for " + o.Quest.Name);
                if (positions.GetValueOrDefault(key) != o.Index || done.Contains(Catalogue.Normalize(o.Quest.Name)))
                    findings.Add("Out-of-order checkpoint for " + o.Quest.Name);
                positions[key] = o.Index + 1;
                clock += o.Stop.Minutes;
                scriptedMove = o.Stop.ExitRegion != null;
                region = o.Stop.ExitRegion ?? o.Stop.Region;
                if (!o.Final)
                {
                    readyAt[key] = clock + Math.Max(0, o.Stop.PassiveMinutes);
                    continue;
                }
                points += QuestPoints.ForCompletion(o.Quest, done, entries);
                done.Add(Catalogue.Normalize(o.Quest.Name));
                access.UnionWith(model.Unlocks ?? []);
                foreach (var award in model.Rewards) Credit(award.Skill, award.Xp);
                var allocations = (trip.Lamps ?? []).Where(l => l.QuestKey == o.Quest.Key).ToArray();
                if (allocations.Length > (model.Lamp?.Count ?? 0))
                    findings.Add("Too many lamp allocations for " + o.Quest.Name);
                foreach (var lampUse in allocations)
                {
                    if (model.Lamp is not { } lamp || lampUse.Xp != lamp.Xp ||
                        !lamp.CanUse(lampUse.Skill, xp, done, access))
                        findings.Add("Ineligible reward allocation for " + o.Quest.Name);
                    else Credit(lampUse.Skill, lampUse.Xp);
                }
                Planner.InferAccess(xp, access);
            }
            if (clock - departAt != trip.Minutes) findings.Add("Trip time mismatch at " + trip.Region);
        }
        var pending = new HashSet<string>(StringComparer.Ordinal);
        foreach (var item in plan.Unresolved)
        {
            if (!questByKey.TryGetValue(item.Quest.Key, out var quest) || quest.Name != item.Quest.Name)
                findings.Add("Unrecognised unresolved quest " + item.Quest.Name);
            else if (!pending.Add(quest.Key) || done.Contains(Catalogue.Normalize(quest.Name)))
                findings.Add("Unexpected unresolved entry for " + quest.Name);
        }
        foreach (var quest in cape.Where(q => !done.Contains(Catalogue.Normalize(q.Name)) && !pending.Contains(q.Key)))
            findings.Add("Missing unfinished Cape quest " + quest.Name);
        return [.. findings];

        Objective? Resolve(Objective proposed)
        {
            if (!questByKey.TryGetValue(proposed.Quest.Key, out var quest) || quest.Route is not { } model ||
                proposed.Index < 0)
            {
                findings.Add("Unrecognised checkpoint for " + proposed.Quest.Name);
                return null;
            }
            var key = Planner.CheckpointKey(quest);
            var state = Planner.State(quest, exports);
            if (state == null || (state == QuestState.IN_PROGRESS && model.Stops.Length > 1 &&
                !initialPositions.ContainsKey(key)))
                findings.Add("Checkpoint needs confirmation for " + quest.Name);

            var stops = TrustedStops(quest);
            if (proposed.Index >= stops.Length)
            {
                findings.Add("Unrecognised checkpoint for " + proposed.Quest.Name);
                return null;
            }
            var checkpoint = Planner.StopForLevels(quest, stops[proposed.Index], xp, access);
            bool final = proposed.Index == stops.Length - 1;
            if (quest.Name != proposed.Quest.Name || quest.RuneLiteId != proposed.Quest.RuneLiteId ||
                final != proposed.Final || !SameStop(checkpoint, proposed.Stop) ||
                !SameModel(model, proposed.Quest.Route))
                findings.Add("Checkpoint differs from the catalogue for " + quest.Name);

            // Replay the trusted catalogue even when the displayed objective differs.
            return new(quest, checkpoint, proposed.Index, final);
        }

        IEnumerable<Gate> TrainingGates(Quest quest, Model model)
        {
            var stops = TrustedStops(quest);
            int index = positions.GetValueOrDefault(Planner.CheckpointKey(quest));
            if (index < 0 || index >= stops.Length) return [];
            var stop = Planner.StopForLevels(quest, stops[index], xp, access);
            return Planner.GatesFor(model, stop);
        }

        Stop[] TrustedStops(Quest quest)
        {
            if (!authoritativeStops.TryGetValue(quest.Key, out var stops))
            {
                stops = Planner.StopsFor(quest, profile, prefs, initialPositions.GetValueOrDefault(Planner.CheckpointKey(quest)),
                    now, initialCompletions, plan.Batch);
                authoritativeStops.Add(quest.Key, stops);
            }
            return stops;
        }

        void Credit(string skill, int amount)
        {
            string key = Catalogue.Normalize(skill);
            if (xp.ContainsKey(key)) xp[key] = Math.Min(200_000_000, xp[key] + amount);
        }
    }

    private static bool SameStop(Stop authoritative, Stop proposed) => authoritative == proposed ||
        authoritative with { Needs = null, Produces = null, Gates = null, DepositItems = null } ==
        proposed with { Needs = null, Produces = null, Gates = null, DepositItems = null } &&
        SameSupplies(authoritative.Needs, proposed.Needs) && SameSupplies(authoritative.Produces, proposed.Produces) &&
        SameGates(authoritative.Gates, proposed.Gates) &&
        (authoritative.DepositItems ?? []).SequenceEqual(proposed.DepositItems ?? []);

    private static bool SameSupplies(Supply[]? authoritative, Supply[]? proposed)
    {
        var actual = authoritative ?? [];
        var candidate = proposed ?? [];
        return actual.Length == candidate.Length && actual.Zip(candidate).All(pair => SameSupply(pair.First, pair.Second));
    }

    private static bool SameSupply(Supply? actual, Supply? candidate) => actual == candidate ||
        actual != null && candidate != null &&
        actual with { Alternatives = null, Remainders = null } == candidate with { Alternatives = null, Remainders = null } &&
        (actual.Alternatives ?? []).SequenceEqual(candidate.Alternatives ?? []) &&
        (actual.Remainders ?? []).SequenceEqual(candidate.Remainders ?? []);

    private static bool SameGates(Gate[]? actual, Gate[]? candidate)
    {
        Gate[] left = actual ?? [];
        Gate[] right = candidate ?? [];
        return left.Length == right.Length && left.Zip(right).All(pair =>
            pair.First with { BoostSupply = null } == pair.Second with { BoostSupply = null } &&
            SameSupply(pair.First.BoostSupply, pair.Second.BoostSupply));
    }

    private static bool SameModel(Model authoritative, Model? proposed)
    {
        if (authoritative == proposed) return true;
        return proposed != null && authoritative.Name == proposed.Name && authoritative.Points == proposed.Points &&
            authoritative.MinPoints == proposed.MinPoints && authoritative.Manual == proposed.Manual &&
            authoritative.DeliveryStart == proposed.DeliveryStart &&
            authoritative.Requires.SequenceEqual(proposed.Requires) && SameGates(authoritative.Gates, proposed.Gates) &&
            authoritative.Rewards.SequenceEqual(proposed.Rewards) &&
            (authoritative.Unlocks ?? []).SequenceEqual(proposed.Unlocks ?? []) &&
            SameLamp(authoritative.Lamp, proposed.Lamp) && authoritative.Stops.Length == proposed.Stops.Length &&
            authoritative.Stops.Zip(proposed.Stops).All(pair => SameStop(pair.First, pair.Second));
    }

    private static bool SameLamp(Lamp? authoritative, Lamp? proposed) => authoritative == proposed ||
        authoritative != null && proposed != null && authoritative.Count == proposed.Count &&
        authoritative.Xp == proposed.Xp && authoritative.MinimumLevel == proposed.MinimumLevel &&
        authoritative.Bankable == proposed.Bankable &&
        (authoritative.ItemIds ?? []).SequenceEqual(proposed.ItemIds ?? []) &&
        authoritative.Options.SequenceEqual(proposed.Options);
}
