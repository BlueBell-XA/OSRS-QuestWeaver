namespace QuestWeaver;

public record Preferences(bool Ironman = true, int ReserveSlots = 4, int QuestPoints = 0,
    Dictionary<string, int>? Checkpoints = null, string[]? Unlocks = null, bool AtPortTyras = false,
    string[]? ConfirmedComplete = null);
public record Line(string Action, string Item, int Quantity);
public record Objective(Quest Quest, Stop Stop, int Index, bool Final);
public record LampUse(string QuestKey, string Skill, int Xp);
public record Trip(string Region, Objective[] Objectives, Line[] Supplies, int FreeSlots,
    bool BankVisit, int Minutes, string Why, LampUse[]? Lamps = null);
public record Training(string Quest, string Skill, int Level, int Xp, double Minutes);
public record Pending(Quest Quest, string Reason);
public record Plan(Trip[] Trips, Pending[] Unresolved, Training? NextTraining,
    int Finished, int KnownCapeQuests, int Minutes, int BankVisits);

public static class Experience
{
    public static int At(int level)
    {
        var points = 0;
        for (var n = 1; n < level; n++) points += (int)Math.Floor(n + 300 * Math.Pow(2, n / 7d));
        return points / 4;
    }

    public static int Level(int xp) => Enumerable.Range(1, 99).Last(level => At(level) <= xp);
}

public static class Travel
{
    public static bool CanCharterTyras(bool inbound, bool regicideComplete, bool alreadyAtPort) =>
        inbound ? regicideComplete : alreadyAtPort;
}

public static class Planner
{
    private static string Name(string name) => Catalogue.Normalize(name);
    public static string CheckpointKey(Quest quest) => quest.RuneLiteId is int id ? "rl:" + id : quest.Key;

    public static Plan Build(Catalogue catalogue, Snapshot snapshot, Preferences prefs, DateTimeOffset now,
        bool batch = true)
    {
        var needed = catalogue.Entries.Where(q => q.Cape || !q.Classified ||
            catalogue.Entries.Any(other => other.Route?.Requires.Any(r => Name(r) == Name(q.Name)) == true))
            .OrderBy(q => q.Name, StringComparer.Ordinal).ToArray();
        var exported = snapshot.Quests.Data ?? [];
        var completed = needed.Where(q => State(q, exported) == QuestState.FINISHED ||
            prefs.ConfirmedComplete?.Contains(CheckpointKey(q), StringComparer.Ordinal) == true)
            .Select(q => Name(q.Name)).ToHashSet();
        var doneCount = needed.Count(q => q.Cape && completed.Contains(Name(q.Name)));
        var xp = (snapshot.Stats.Data ?? []).ToDictionary(e => Name(e.Key), e => e.Value.Experience);
        var unlocks = (prefs.Unlocks ?? []).ToHashSet(StringComparer.Ordinal);
        foreach (var q in needed.Where(q => completed.Contains(Name(q.Name))))
            unlocks.UnionWith(q.Route?.Unlocks ?? []);
        var qp = prefs.QuestPoints;
        var positions = new Dictionary<string, int>();
        var steps = new Dictionary<string, Stop[]>();
        var unresolved = new Dictionary<string, string>();
        foreach (var quest in needed.Where(q => !completed.Contains(Name(q.Name))))
        {
            if (quest.Route is not { } model)
            {
                unresolved.Add(quest.Key, (quest.Classified ? "" : "Cape status unverified. ") +
                    (quest.KnownGates ?? "Requirements need manual verification.") +
                    " Follow the guide and refresh after completion.");
                continue;
            }
            var known = (prefs.Checkpoints ?? []).TryGetValue(CheckpointKey(quest), out var index);
            if (State(quest, exported) is null)
            {
                unresolved.Add(quest.Key, "Completion status unknown. Refresh the quest export.");
                continue;
            }
            if (!known && State(quest, exported) == QuestState.IN_PROGRESS && model.Stops.Length > 1)
            {
                unresolved.Add(quest.Key, "Confirm the last completed stop before continuing.");
                continue;
            }
            if (index < 0 || index >= model.Stops.Length)
            {
                unresolved.Add(quest.Key, "Refresh after completion, or revert the saved checkpoint.");
                continue;
            }
            positions.Add(quest.Key, index);
            steps.Add(quest.Key, StopsFor(quest, snapshot, prefs, index, now, completed, batch));
        }

        var trips = new List<Trip>();
        var region = "";
        var focus = "";
        var ledger = new Supplies(snapshot, prefs, now);
        var availableAt = new Dictionary<string, int>();
        int clock = 0;
        int wait = 0;
        while (true)
        {
            var candidates = needed.Where(q => positions.ContainsKey(q.Key) && !completed.Contains(Name(q.Name)))
                .Where(q => Block(q.Route!, completed, xp, qp, unlocks) == null)
                .Select(q => new Objective(q, steps[q.Key][positions[q.Key]], positions[q.Key],
                    positions[q.Key] == steps[q.Key].Length - 1))
                .Where(o => o.Stop.Unlock == null || unlocks.Contains(o.Stop.Unlock))
                .OrderByDescending(o => batch && o.Stop.Region == region)
                .ThenByDescending(o => o.Quest.Key == focus)
                .ThenByDescending(o => RewardValue(o.Quest.Route!, needed, xp))
                .ThenBy(o => o.Stop.Minutes).ThenBy(o => o.Quest.Name, StringComparer.Ordinal).ToArray();
            var ready = candidates.Where(o => ledger.Prepare([o]) != null).ToArray();
            var selected = ready.FirstOrDefault(o => availableAt.GetValueOrDefault(o.Quest.Key) <= clock);
            if (selected == null)
            {
                if (ready.Length == 0) break;
                var next = ready.Min(o => availableAt.GetValueOrDefault(o.Quest.Key));
                wait = next - clock;
                clock = next;
                continue;
            }
            var group = new List<Objective> { selected };
            if (batch && !selected.Quest.Route!.Manual && !selected.Stop.Bank)
            {
                foreach (var candidate in candidates.Where(o => o.Stop.Region == selected.Stop.Region &&
                    o.Quest.Key != selected.Quest.Key && !o.Stop.Bank && !o.Quest.Route!.Manual &&
                    availableAt.GetValueOrDefault(o.Quest.Key) <= clock))
                {
                    if (ledger.Prepare([.. group, candidate]) != null) group.Add(candidate);
                }
            }
            var gear = ledger.Prepare([.. group])!;
            ledger = gear.Ledger;
            var travel = region == selected.Stop.Region ? 0 : 6;
            int elapsed = group.Sum(o => o.Stop.Minutes) + travel + (gear.Bank ? 3 : 0);
            var trip = new Trip(selected.Stop.Region, [.. group], gear.Lines, gear.FreeSlots, gear.Bank, elapsed + wait,
                group.Count > 1 ? "These ready objectives share a destination." :
                RewardValue(selected.Quest.Route!, needed, xp) > 0 ?
                    "Its XP can reduce a later training target." : "Its modelled requirements are met.");
            if (wait > 0) trip = trip with { Why = trip.Why + $" Allow about {wait} min for the passive timer." };
            clock += elapsed;
            wait = 0;
            var lamps = new List<LampUse>();
            region = selected.Stop.Region;
            focus = selected.Quest.Key;
            foreach (var o in group)
            {
                positions[o.Quest.Key]++;
                if (!o.Final)
                {
                    availableAt[o.Quest.Key] = clock + Math.Max(0, o.Stop.PassiveMinutes);
                    continue;
                }
                var route = o.Quest.Route!;
                completed.Add(Name(o.Quest.Name));
                qp += route.Points;
                unlocks.UnionWith(route.Unlocks ?? []);
                foreach (var a in route.Rewards) Credit(xp, a.Skill, a.Xp);
                if (route.Lamp is { } lamp)
                {
                    for (var i = 0; i < lamp.Count; i++)
                    {
                        var skill = lamp.Skills.Where(s => xp.GetValueOrDefault(Name(s), -1) >= Experience.At(lamp.MinimumLevel))
                            .OrderByDescending(s => Saving(needed, xp, s, lamp.Xp))
                            .ThenBy(s => s, StringComparer.Ordinal).FirstOrDefault();
                        if (skill != null && Saving(needed, xp, skill, lamp.Xp) > 0)
                        {
                            Credit(xp, skill, lamp.Xp);
                            lamps.Add(new(o.Quest.Key, skill, lamp.Xp));
                        }
                    }
                }
            }
            trips.Add(trip with { Lamps = [.. lamps] });
        }
        var training = new List<Training>();
        foreach (var q in needed.Where(q => positions.ContainsKey(q.Key) && !completed.Contains(Name(q.Name))))
        {
            var model = q.Route!;
            unresolved[q.Key] = Block(model, completed, xp, qp, unlocks) ??
                "Confirm access or make room for the next checkpoint.";
            if (model.Requires.All(r => completed.Contains(Name(r))) && qp >= model.MinPoints)
            {
                foreach (var gate in model.Gates)
                {
                    int level = Math.Max(1, gate.Level - gate.Boost);
                    if (!xp.TryGetValue(Name(gate.Skill), out var current)) continue;
                    int delta = Experience.At(level) - current;
                    if (delta > 0) training.Add(new(q.Name, gate.Skill, level, delta, delta / 500d));
                }
            }
        }
        return new([.. trips], needed.Where(q => unresolved.ContainsKey(q.Key))
                .Select(q => new Pending(q, unresolved[q.Key])).ToArray(),
            training.OrderBy(t => t.Minutes).ThenBy(t => t.Quest, StringComparer.Ordinal).FirstOrDefault(),
            doneCount, needed.Count(q => q.Cape), trips.Sum(t => t.Minutes), trips.Count(t => t.BankVisit));
    }

    public static QuestState? State(Quest q, Progress[] exported) => exported.FirstOrDefault(x =>
        x.Id == q.RuneLiteId || Name(x.Name) == Name(q.Name))?.State;

    internal static string? Block(Model model, HashSet<string> done, Dictionary<string, int> xp,
        int points, HashSet<string> unlocks)
    {
        foreach (var requirement in model.Requires)
            if (!done.Contains(Name(requirement))) return "Complete " + requirement;
        if (points < model.MinPoints) return $"Confirm or earn {model.MinPoints} quest points.";
        foreach (var gate in model.Gates)
        {
            if (!xp.TryGetValue(Name(gate.Skill), out var current)) return $"Refresh {gate.Skill} XP.";
            if (current < Experience.At(gate.Level))
            {
                if (gate.Boost > 0 && current >= Experience.At(Math.Max(1, gate.Level - gate.Boost)) &&
                    unlocks.Contains($"Boost {gate.Skill} +{gate.Boost}")) continue;
                return $"{gate.Skill} {gate.Level} required" + (gate.Boost > 0 ? " · confirm a usable boost or train." : ".");
            }
        }
        var access = model.Stops.FirstOrDefault(s => s.Unlock != null)?.Unlock;
        return access != null && !unlocks.Contains(access) ? "Confirm " + access : null;
    }

    private static void Credit(Dictionary<string, int> xp, string skill, int amount)
    {
        var key = Name(skill);
        if (xp.TryGetValue(key, out var current)) xp[key] = Math.Min(200_000_000, current + amount);
    }

    private static int Saving(Quest[] quests, Dictionary<string, int> xp, string skill, int award) =>
        xp.TryGetValue(Name(skill), out var current) ? Math.Min(award, quests.SelectMany(q => q.Route?.Gates ?? [])
            .Where(g => Name(g.Skill) == Name(skill)).Select(g => Math.Max(0, Experience.At(g.Level) - current))
            .DefaultIfEmpty().Max()) : 0;

    private static int RewardValue(Model model, Quest[] quests, Dictionary<string, int> xp) =>
        model.Rewards.Sum(x => Saving(quests, xp, x.Skill, x.Xp));

    private static Stop[] StopsFor(Quest quest, Snapshot snapshot, Preferences prefs, int index, DateTimeOffset now,
        HashSet<string> completed, bool weave)
    {
        var stops = quest.Route!.Stops;
        if (Name(quest.Name) != "regicide") return stops;
        var adjusted = (Stop[])stops.Clone();
        if (index == 2 && Travel.CanCharterTyras(false, false, prefs.AtPortTyras))
            adjusted[2] = adjusted[2] with { Objective = "You can charter out of Port Tyras where you are. " +
                adjusted[2].Objective };
        if (!weave || index > 2 || completed.Contains("mourningsendparti")) return adjusted;
        bool Owns(Item[]? items) => items?.Any(i => Name(i.Name) is "naphtha" or "barrelofnaphtha") == true;
        if (Owns(snapshot.Bank.Data) || Owns(snapshot.Inventory.Data)) return adjusted;
        if (!snapshot.Bank.Fresh(now, Supplies.BankAge) || snapshot.Inventory.Data == null)
        {
            adjusted[1] = adjusted[1] with { Objective = adjusted[1].Objective +
                " Check bank and inventory for plain naphtha before taking an extra barrel." };
            return adjusted;
        }
        if (index == 2 && (snapshot.Inventory.Data ?? []).Concat(snapshot.Bank.Data ?? [])
            .Where(i => Name(i.Name) == "barrelofcoaltar").Sum(i => (long)i.Quantity) < 2)
        {
            adjusted[2] = adjusted[2] with { Objective = adjusted[2].Objective +
                " If you already collected a second tar barrel, confirm it before planning to distil extra naphtha." };
            return adjusted;
        }
        var tar = new Supply("Barrel of coal-tar", Ge: false);
        var naphtha = new Supply("Naphtha", Ge: false);
        adjusted[1] = adjusted[1] with { Objective = adjusted[1].Objective +
            " Take and fill a second barrel for Mourning's End Part I.", Produces = [.. adjusted[1].Produces ?? [], tar] };
        adjusted[2] = adjusted[2] with { Objective = adjusted[2].Objective +
            " Distil both barrels. Keep the second plain naphtha for Mourning's End Part I.",
            Needs = [.. adjusted[2].Needs ?? [], tar],
            Produces = [.. adjusted[2].Produces ?? [], naphtha] };
        return adjusted;
    }
}
