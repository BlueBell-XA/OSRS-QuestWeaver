namespace QuestWeaver;

public record Preferences(bool Ironman = true, int ReserveSlots = 4, int QuestPoints = 0,
    Dictionary<string, int>? Checkpoints = null, string[]? Unlocks = null, bool AtPortTyras = false,
    string[]? ConfirmedComplete = null, TripAnchor? CurrentTrip = null,
    Dictionary<string, CheckpointTimer>? CheckpointTimers = null, Dictionary<string, int>? Delivered = null,
    bool StandardSpellbook = false, string[]? PrioritySkills = null, Dictionary<string, int>? TrainingRates = null)
{
    public const int DefaultTrainingXpPerHour = 30_000;
    public static bool IsTrainingRateValid(int rate) => rate is >= 100 and <= 5_000_000;

    public int TrainingXpPerHour(string skill) =>
        TrainingRates?.GetValueOrDefault(skill) is int rate && IsTrainingRateValid(rate)
            ? rate : DefaultTrainingXpPerHour;

    internal double TrainingMinutesFor(string skill, long xp) => xp / (TrainingXpPerHour(skill) / 60d);

    public string[] RewardPriorities() => PrioritySkills ?? ["Agility", "Runecraft"];

    internal double RewardMinutesFor(string skill, int xp)
    {
        string key = Catalogue.Normalize(skill);
        int weight = RewardPriorities().Any(preferred => Catalogue.Normalize(preferred) == key) ? 3 : 1;
        return TrainingMinutesFor(skill, (long)xp * weight);
    }

    public Preferences WithCheckpoint(Quest quest, int boundary, DateTimeOffset now)
    {
        var key = Planner.CheckpointKey(quest);
        var checkpoints = new Dictionary<string, int>(Checkpoints ?? []);
        var timers = new Dictionary<string, CheckpointTimer>(CheckpointTimers ?? []);
        var deliveries = new Dictionary<string, int>(Delivered ?? []);
        deliveries.Remove(key);
        if (boundary < 0) checkpoints.Remove(key);
        else checkpoints[key] = boundary;

        // Saving the same boundary again preserves the original start time.
        if (quest.Route is { } route && boundary > 0 && boundary < route.Stops.Length &&
            route.Stops[boundary - 1].PassiveMinutes > 0)
        {
            if (!timers.TryGetValue(key, out var timer) || timer.Boundary != boundary)
                timers[key] = new(boundary, now.AddMinutes(route.Stops[boundary - 1].PassiveMinutes));
        }
        else timers.Remove(key);
        return this with { Checkpoints = checkpoints, CheckpointTimers = timers, Delivered = deliveries, AtPortTyras = false };
    }

    public (int Boundary, int Delivered) Checkpoint(Quest quest)
    {
        var key = Planner.CheckpointKey(quest);
        int boundary = Checkpoints?.GetValueOrDefault(key, -1) ?? -1;
        if (quest.Route is not { DeliveryStart: int start } route || boundary < start || boundary >= route.Stops.Length)
            return (boundary, 0);

        // Earlier versions saved the index of the next 20/20/10 load.
        int delivered = Delivered?.GetValueOrDefault(key, -1) ?? -1;
        if (delivered < 0) delivered = route.Stops[start..boundary].Sum(stop => stop.Needs![0].Quantity);
        return (start, Math.Clamp(delivered, 0, route.DeliveryTotal - 1));
    }

    public Preferences WithDelivery(Quest quest, int delivered, DateTimeOffset now)
    {
        if (quest.Route?.DeliveryStart is not int start) return this;
        var next = WithCheckpoint(quest, start, now);
        next.Delivered![Planner.CheckpointKey(quest)] = delivered;
        return next;
    }

    internal int RemainingWait(string key, int boundary, DateTimeOffset now) =>
        CheckpointTimers?.GetValueOrDefault(key) is { } timer && timer.Boundary == boundary
            ? (int)Math.Clamp(Math.Ceiling((timer.ReadyAt - now).TotalMinutes), 0, 1440) : 0;
}

public record CheckpointTimer(int Boundary, DateTimeOffset ReadyAt);
public record StopReference(string QuestKey, string StopKey, int Index, string? Region = null);
public record TripAnchor(string Region, StopReference[] Stops)
{
    public static TripAnchor From(Trip trip) => new(trip.Region, trip.Objectives
        .Select(o => new StopReference(Planner.CheckpointKey(o.Quest), o.Stop.Key, o.Index, o.Stop.Region)).ToArray());
}
public record Line(string Action, string Item, int Quantity);
public record Objective(Quest Quest, Stop Stop, int Index, bool Final)
{
    public bool GuideHandoff => Stop.GuideHandoff ||
        Quest.Route is { Manual: true } route && !route.Stops.Any(s => s.GuideHandoff);
}
public record LampUse(string QuestKey, string Skill, int Xp);
public record LampRecommendation(LampUse Award, string TargetQuest, int RequiredLevel, int RemainingXp);
public record HeldLampSuggestion(Quest Quest, int Xp, int TrainingXpSaved);
public enum TravelSpell { None, Trollheim, KourendCastle }
public record Journey(string Instruction, int Minutes, int FareCoins = 0, TravelSpell Spell = TravelSpell.None,
    bool PrepareAfterArrival = false);
public record Trip(string Region, Objective[] Objectives, Line[] Supplies, int FreeSlots,
    bool BankVisit, int Minutes, string Why, LampUse[]? Lamps = null, Training[]? TrainingBefore = null,
    int WaitMinutes = 0, Journey? Journey = null)
{
    public LampRecommendation[] LampRecommendations { get; init; } = [];
}
public record Training(string Quest, string Skill, int Level, int Xp, double Minutes);
public record Pending(Quest Quest, string Reason, bool CanResumeWithCheckpoint = false);
public record Plan(Trip[] Trips, Pending[] Unresolved, Training? NextTraining,
    int Finished, int KnownCapeQuests, int Minutes, int BankVisits, bool Batch = true, GuideSuggestion? NextGuide = null)
{
    public GuideSuggestion[] AvailableGuides { get; init; } = [];
    public GuideSuggestion[] NearbyGuides { get; init; } = [];
    public GuideReward[] GuideRewards { get; init; } = [];
    public HeldLampSuggestion[] HeldLamps { get; init; } = [];
    public HeldLampSuggestion? NextHeldLamp => HeldLamps.FirstOrDefault();
    public long TrainingXp => Trips.SelectMany(t => t.TrainingBefore ?? []).Sum(t => (long)t.Xp);
    public int TrainingMinutes => Trips.SelectMany(t => t.TrainingBefore ?? [])
        .Sum(t => (int)Math.Ceiling(t.Minutes));
    public int EstimatedTotalMinutes => Minutes + TrainingMinutes;

    public bool CoversSameCheckpoints(Plan other) => Trips.SelectMany(t => t.Objectives)
        .Select(o => (Quest: o.Quest.Key, o.Index, Stop: o.Stop.Key, o.Stop.DeliveredAfter)).ToHashSet()
        .SetEquals(other.Trips.SelectMany(t => t.Objectives)
            .Select(o => (Quest: o.Quest.Key, o.Index, Stop: o.Stop.Key, o.Stop.DeliveredAfter)));
}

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
    internal const int BankMinutes = 3;
    internal const int ExchangeMinutes = 4;
    private static readonly Dictionary<string, string> MappedRegions = Catalogue.Models.Values
        .SelectMany(model => model.Stops).Select(stop => stop.Region)
        .GroupBy(Catalogue.Normalize).ToDictionary(regions => regions.Key, regions => regions.First());

    internal static string? ResolveGuideRegion(string? area) => area == null ? null : Catalogue.Normalize(area) switch
    {
        "ardougnemonastery" => "South Ardougne",
        "draynor" => "Draynor Village",
        "lumbridgecastle" => "Lumbridge",
        "varrockcastle" => "Varrock",
        var name => MappedRegions.GetValueOrDefault(name)
    };

    internal static int? GuideWalkMinutes(string from, string to) =>
        LocalWalkMinutes(ResolveGuideRegion(from) ?? from, ResolveGuideRegion(to) ?? to);

    internal static int SupplyMinutes(bool bank, IEnumerable<Line> supplies) =>
        (bank ? BankMinutes : 0) + (supplies.Any(l => l.Action == "Buy on GE") ? ExchangeMinutes : 0);

    public static bool CanCharterTyras(bool inbound, bool regicideComplete, bool alreadyAtPort) =>
        inbound ? regicideComplete : alreadyAtPort;

    private static readonly Supply[] TrollheimRunes = [new("Fire rune", 2, Stack: true), new("Law rune", 2, Stack: true)];
    private static readonly Supply[] KourendRunes =
        [new("Fire rune", Stack: true), new("Water rune", Stack: true), new("Law rune", 2, Stack: true)];
    private static readonly Dictionary<string, string> MinecartStations = new(StringComparer.Ordinal)
    {
        ["Arceuus"] = "Arceuus",
        ["Kingstown"] = "Kingstown",
        ["Kourend Woodland"] = "Kourend Woodland",
        ["Lovakengj"] = "Lovakengj",
        ["Mount Quidamortem"] = "Mount Quidamortem",
        ["Port Piscarilius"] = "Port Piscarilius",
        ["Shayzien"] = "Shayzien East",
        ["Shayzien Encampment"] = "Shayzien West",
        ["Wintertodt Camp"] = "Northern Tundras"
    };

    internal static IReadOnlyList<Supply> SpellRunes(TravelSpell spell) => spell switch
    {
        TravelSpell.Trollheim => TrollheimRunes,
        TravelSpell.KourendCastle => KourendRunes,
        _ => []
    };

    internal static int CastingXp(TravelSpell spell) => spell switch
    {
        TravelSpell.Trollheim => 68,
        TravelSpell.KourendCastle => 58,
        _ => 0
    };

    internal static (Journey Journey, Supplies.Result? Load) Prepare(string from, Objective[] objectives,
        HashSet<string> completed, Dictionary<string, int> xp, Supplies ledger, Preferences prefs)
    {
        var destination = objectives[0].Stop.Region;
        var journey = Leg(from, objectives[0], completed, xp, ledger);
        var load = ledger.Prepare(objectives, journey);
        if (from != destination && MinecartStations.TryGetValue(from, out var originStation) &&
            MinecartStations.TryGetValue(destination, out var destinationStation))
        {
            int fare = completed.Contains("theforsakentower") ? 0 : 20;
            if (fare == 0 || ledger.Has("Coins", fare, includeBank: true))
            {
                string price = fare == 0 ? "free" : "20 coins";
                Consider(new($"Take the minecart from {originStation} to {destinationStation} ({price}).", 2, fare));
            }
        }

        // At the player-confirmed Port Tyras origin we cannot assume an
        // immediately accessible bank, so use the separate port route.
        if (!prefs.StandardSpellbook || from == "Port Tyras") return (journey, load);
        var magic = xp.GetValueOrDefault("magic");
        var teleport = destination switch
        {
            "Troll Stronghold" when from is not ("Troll Stronghold" or "Trollweiss Mountain") &&
                completed.Contains("eadgarsruse") && magic >= Experience.At(61) =>
                new Journey("Cast Trollheim Teleport, then walk down to Troll Stronghold.", 2, Spell: TravelSpell.Trollheim),
            "Kingstown" or "Kourend Castle" when from != destination &&
                completed.Contains("clientofkourend") && magic >= Experience.At(48) =>
                new Journey(destination == "Kingstown" ? "Cast Kourend Castle Teleport, then continue east into Kingstown."
                    : "Cast Kourend Castle Teleport to the courtyard.", 1, Spell: TravelSpell.KourendCastle),
            _ => null
        };
        if (teleport != null && SpellRunes(teleport.Spell).All(r => ledger.Has(r.Name, r.Quantity, includeBank: true)))
            Consider(teleport);
        return (journey, load);

        void Consider(Journey alternative)
        {
            var prepared = ledger.Prepare(objectives, alternative);
            if (prepared == null) return;
            // Paid travel spends from the same stack as quest supplies. Keep
            // the current leg if the alternative introduces a sourcing stop.
            if (load != null && (prepared.Lines.Any(line =>
                (line.Action is "Unknown / verify" or "Obtain elsewhere" or "Buy on GE") && !load.Lines.Contains(line)) ||
                alternative.Minutes + SupplyMinutes(prepared.Bank, prepared.Lines) >=
                    journey.Minutes + SupplyMinutes(load.Bank, load.Lines))) return;
            (journey, load) = (alternative, prepared);
        }
    }

    // These are estimates for the ordinary walking routes. They assume no
    // agility shortcuts, regional transport unlocks, or teleport supplies.
    internal static int? LocalWalkMinutes(string from, string to) => (from, to) switch
    {
        _ when from == to => 0,
        ("Draynor Village", "Wizards’ Tower") or ("Wizards’ Tower", "Draynor Village") => 2,
        ("Draynor Village", "Lumbridge") or ("Lumbridge", "Draynor Village") => 3,
        ("Draynor Village", "Port Sarim") or ("Port Sarim", "Draynor Village") => 3,
        ("Draynor Village", "Draynor Manor") or ("Draynor Manor", "Draynor Village") => 2,
        ("Falador", "Goblin Village") or ("Goblin Village", "Falador") => 3,
        ("Port Piscarilius", "Kingstown") or ("Kingstown", "Port Piscarilius") => 3,
        ("Arceuus", "Kourend Castle") or ("Kourend Castle", "Arceuus") => 4,
        ("Arceuus", "Dark Altar") or ("Dark Altar", "Arceuus") => 2,
        ("Hosidius", "Crabclaw Caves") or ("Crabclaw Caves", "Hosidius") => 4,
        ("Shayzien", "Shayzien Encampment") or ("Shayzien Encampment", "Shayzien") => 2,
        _ => null
    };

    private static Journey Leg(string from, Objective destination, HashSet<string> completed,
        Dictionary<string, int> xp, Supplies ledger)
    {
        string to = destination.Stop.Region;
        if (from == to || (from == "Port Tyras" && to == "Tirannwn")) return new("", 0);
        // Veos sails between the two ports. After A Kingdom Divided,
        // Cabin Boy Herbert takes over the same route.
        if ((from, to) is ("Port Sarim", "Port Piscarilius") or ("Port Piscarilius", "Port Sarim"))
        {
            string boatman = completed.Contains("akingdomdivided") ? "Cabin Boy Herbert" : "Veos";
            return new($"Take {boatman}’s ship from {from} to {to}.", 2);
        }
        if ((from, to) == ("Shayzien Encampment", "Mount Quidamortem"))
            return new("Follow the guide's overland route to Mount Quidamortem. Pack food and antipoison for the lizardmen.", 9);
        if ((from, to) == ("Mount Quidamortem", "Shayzien Encampment") &&
            Catalogue.Normalize(destination.Quest.Name) == "taleoftherighteous")
            return new("Use the Mountain Guide to return to Shayziens’ Wall, then walk to the war tent.", 4);
        bool regicideComplete = completed.Contains("regicide");
        // Cabin Fever is verifiable from the quest export. The optional
        // ring discount is outside this estimate.
        int fare = completed.Contains("cabinfever") ? 1600 : 3200;
        if (to is "Rimmington" or "Port Sarim" or "Draynor Village" &&
            CanCharterTyras(false, regicideComplete, from == "Port Tyras"))
        {
            if (!ledger.Has("Coins", fare, includeBank: false))
                return new($"The charter needs {fare:N0} coins at the port. Check the guide for the overland route.", 12,
                    PrepareAfterArrival: true);
            string onward = to == "Port Sarim" ? "." : $", then walk to {to}.";
            return new($"Charter out of Port Tyras to Port Sarim for {fare:N0} coins{onward}", to == "Port Sarim" ? 2 : 5,
                fare, PrepareAfterArrival: true);
        }
        bool needsCharter = Catalogue.Normalize(destination.Quest.Name) == "rovingelves" &&
            xp.GetValueOrDefault("agility") < Experience.At(56);
        bool nearPortSarim = from is "Rimmington" or "Port Sarim";
        if (to == "Tirannwn" && CanCharterTyras(true, regicideComplete, false) &&
            (needsCharter || (nearPortSarim && ledger.Has("Coins", fare, includeBank: true))))
        {
            int minutes = nearPortSarim ? 8 : 14;
            return new($"Use a charter to Port Tyras from Port Sarim for {fare:N0} coins, then continue on foot.", minutes, fare);
        }
        if ((nearPortSarim && to == "Tirannwn") ||
            (from is "Tirannwn" or "Port Tyras" && to == "Rimmington"))
            return new("Allow time for the overland journey between Tirannwn and Rimmington.", 12);
        return LocalWalkMinutes(from, to) is int walk
            ? new($"Walk from {from} to {to}.", walk)
            : new("", 6);
    }
}

public static class Planner
{
    private static string Name(string name) => Catalogue.Normalize(name);
    public static string CheckpointKey(Quest quest) => quest.RuneLiteId is int id ? "rl:" + id : quest.Key;

    public static Plan Build(Catalogue catalogue, Snapshot snapshot, Preferences prefs, DateTimeOffset now,
        bool batch = true, Trip? currentTrip = null, bool projectTraining = false)
    {
        var exported = snapshot.Quests.Data ?? [];
        var confirmed = (prefs.ConfirmedComplete ?? []).ToHashSet(StringComparer.Ordinal);
        var completed = CompletedNames(catalogue, q => State(q, exported) == QuestState.FINISHED ||
            confirmed.Contains(CheckpointKey(q)));
        var needed = RequiredWork(catalogue, completed);
        var doneCount = needed.Count(q => q.Cape && completed.Contains(Name(q.Name)));
        var xp = (snapshot.Stats.Data ?? []).ToDictionary(e => Name(e.Key), e => e.Value.Experience);
        var unlocks = (prefs.Unlocks ?? []).ToHashSet(StringComparer.Ordinal);
        InferAccess(xp, unlocks);
        foreach (var q in catalogue.Entries.Where(q => completed.Contains(Name(q.Name))))
            unlocks.UnionWith(q.Route?.Unlocks ?? []);
        var qp = QuestPoints.Count(catalogue, snapshot, prefs).Effective;
        var positions = new Dictionary<string, int>();
        var steps = new Dictionary<string, Stop[]>();
        var unresolved = new Dictionary<string, Pending>();
        foreach (var quest in needed.Where(q => !completed.Contains(Name(q.Name))))
        {
            if (quest.Route is not { } model)
            {
                var review = quest.RouteNeedsReview ? "The latest Wiki revision needs route verification. " : "";
                unresolved.Add(quest.Key, new(quest, review + (quest.Classified ? "" : "Cape status unverified. ") +
                    (GuideHandoffs.KnownBlock(quest.Facts, qp, xp, completed) ??
                        "Check requirements and supplies in the guide.") +
                    (State(quest, exported) == null ? " Refresh the quest export to confirm progress." :
                        " Follow the guide and refresh after completion.")));
                continue;
            }
            int boundary = prefs.Checkpoint(quest).Boundary;
            int index = Math.Max(0, boundary);
            if (State(quest, exported) is null)
            {
                unresolved.Add(quest.Key, new(quest, "Completion status unknown. Refresh the quest export."));
                continue;
            }
            if (boundary < 0 && State(quest, exported) == QuestState.IN_PROGRESS && model.Stops.Length > 1)
            {
                var blocker = Block(model, completed, xp, qp, unlocks);
                unresolved.Add(quest.Key, new(quest, blocker ??
                    "Confirm the last completed stop before continuing.", CanResumeWithCheckpoint: blocker == null));
                continue;
            }
            if (index >= model.Stops.Length)
            {
                unresolved.Add(quest.Key, new(quest, "Refresh after completion, or revert the saved checkpoint."));
                continue;
            }
            positions.Add(quest.Key, index);
            steps.Add(quest.Key, StopsFor(quest, snapshot, prefs, index, now, completed, batch));
        }

        var trips = new List<Trip>();
        var region = prefs.AtPortTyras ? "Port Tyras" : "";
        var focus = "";
        var ledger = new Supplies(snapshot, prefs, now);
        var availableAt = needed.Where(q => positions.ContainsKey(q.Key)).ToDictionary(q => q.Key,
            q => prefs.RemainingWait(CheckpointKey(q), positions[q.Key], now));
        var trainingBefore = new List<Training>();
        var anchor = batch ? currentTrip == null ? prefs.CurrentTrip : TripAnchor.From(currentTrip) : null;
        int clock = 0;
        while (true)
        {
            var remaining = needed.Where(q => positions.ContainsKey(q.Key) && !completed.Contains(Name(q.Name))).ToArray();
            var pendingGates = remaining.SelectMany(FutureGates).ToArray();
            var candidates = remaining
                .Select(q => new Objective(q, StopForLevels(q, steps[q.Key][positions[q.Key]], xp, unlocks), positions[q.Key],
                    positions[q.Key] == steps[q.Key].Length - 1))
                .Where(o => Block(o.Quest.Route!, completed, xp, qp, unlocks, o.Stop) == null)
                .Where(o => o.Stop.Unlock == null || unlocks.Contains(o.Stop.Unlock)).ToArray();
            // Prefer a trip the player can prepare now. Later trips can bundle
            // supplies the player has time to source before reaching that leg.
            bool immediate = batch && trips.Count == 0;
            var choices = candidates.Select(o => (Objective: o, Travel: Travel.Prepare(region, [o], completed, xp, ledger, prefs)))
                .Select(o => (o.Objective, o.Travel.Journey, Supplies: o.Travel.Load))
                .Where(o => o.Supplies != null)
                .Select(o => (o.Objective, Prep: o.Journey.Minutes +
                    Travel.SupplyMinutes(o.Supplies!.Bank, o.Supplies.Lines),
                    SupplyCheck: NeedsSupplyCheck(o.Supplies.Lines)))
                .OrderBy(o => immediate && o.SupplyCheck)
                .ThenBy(o => batch ? o.Prep : 0)
                .ThenByDescending(o => o.Objective.Quest.Key == focus)
                .ThenByDescending(o => RewardValue(o.Objective.Quest.Route!, pendingGates, xp, completed, unlocks, prefs))
                .ThenBy(o => o.Objective.Stop.Minutes)
                .ThenBy(o => o.Objective.Quest.Name, StringComparer.Ordinal).ToArray();
            if (choices.Length == 0)
            {
                if (!projectTraining || RankTraining(TrainingTargets(), prefs).FirstOrDefault() is not { } train) break;
                // Projection advances a copy of XP. Live planning still waits for a new export.
                Credit(xp, train.Skill, train.Xp);
                InferAccess(xp, unlocks);
                trainingBefore.Add(train);
                clock += (int)Math.Ceiling(train.Minutes);
                continue;
            }
            int WaitAfterPrep(Objective o, int prep) =>
                Math.Max(0, availableAt.GetValueOrDefault(o.Quest.Key) - clock - prep);
            var ready = choices.Where(o => WaitAfterPrep(o.Objective, o.Prep) == 0).Select(o => o.Objective).ToArray();
            var selected = ready.FirstOrDefault() ??
                choices.MinBy(o => WaitAfterPrep(o.Objective, o.Prep)).Objective;
            var pinned = trips.Count == 0 && anchor is { Stops.Length: > 0 }
                ? RetainCurrentTrip(anchor, ready.Where(o => availableAt.GetValueOrDefault(o.Quest.Key) <= clock)
                    .ToArray()) : null;
            var group = pinned ?? new List<Objective> { selected };
            var (journey, gear) = Travel.Prepare(region, [.. group], completed, xp, ledger, prefs);
            // A changed export can invalidate a shared load without making
            // the current stop unplayable. Split from the end so the next
            // stop stays pinned and only the later work returns to the queue.
            while (gear == null && group.Count > 1)
            {
                group.RemoveAt(group.Count - 1);
                (journey, gear) = Travel.Prepare(region, [.. group], completed, xp, ledger, prefs);
            }
            if (gear == null) throw new InvalidOperationException("The selected trip no longer fits its departure load.");
            selected = group[0];
            if (pinned == null && batch && !selected.GuideHandoff && !selected.Stop.Bank &&
                availableAt.GetValueOrDefault(selected.Quest.Key) <= clock)
            {
                foreach (var candidate in candidates.Where(o => o.Stop.Region == selected.Stop.Region &&
                    o.Quest.Key != selected.Quest.Key && !o.Stop.Bank && !o.GuideHandoff &&
                    availableAt.GetValueOrDefault(o.Quest.Key) <= clock))
                {
                    AddWhenFeasible(candidate, ref gear);
                }
            }
            if (batch && group[^1].Stop.Region == selected.Stop.Region)
            {
                // Work already staged in the same destination can carry into the next
                // checkpoint. Stop at explicit banks, changed access and passive waits.
                var route = steps[selected.Quest.Key];
                for (int index = selected.Index + 1; index < route.Length; index++)
                {
                    var next = StopForLevels(selected.Quest, route[index], xp, unlocks);
                    if (next.Region != selected.Stop.Region || next.Bank || route[index - 1].PassiveMinutes > 0 ||
                        (next.Unlock != null && !unlocks.Contains(next.Unlock))) break;
                    if (!AddWhenFeasible(new(selected.Quest, next, index, index == route.Length - 1), ref gear)) break;
                }
            }
            if (pinned == null && batch && group.All(o => !o.GuideHandoff && !o.Stop.Bank) &&
                availableAt.GetValueOrDefault(selected.Quest.Key) <= clock)
            {
                var nearby = candidates.Where(o => o.Stop.Region != selected.Stop.Region &&
                        Travel.LocalWalkMinutes(selected.Stop.Region, o.Stop.Region) != null &&
                        !o.Stop.Bank && !o.GuideHandoff && group.All(queued => queued.Quest.Key != o.Quest.Key) &&
                        availableAt.GetValueOrDefault(o.Quest.Key) <= clock)
                    .OrderBy(o => Travel.LocalWalkMinutes(selected.Stop.Region, o.Stop.Region))
                    .ThenBy(o => o.Quest.Name, StringComparer.Ordinal);
                foreach (var candidate in nearby)
                    if (AddWhenFeasible(candidate, ref gear, mustSavePrep: true)) break;
            }
            ledger = gear.Ledger;
            int prep = journey.Minutes + Travel.SupplyMinutes(gear.Bank, gear.Lines);
            int wait = WaitAfterPrep(selected, prep);
            int departAt = clock;
            string why;
            if (group.Count > 1)
                why = group[^1].Stop.Region == selected.Stop.Region
                    ? "These objectives share a destination and fit in one departure load."
                    : "One load covers both destinations and shares the supply preparation.";
            else
                why = RewardValue(selected.Quest.Route!, pendingGates, xp, completed, unlocks, prefs) > 0 ?
                    "Its XP can reduce a later training target." :
                    pinned != null ? "Your saved next stop is still available." :
                    "You meet the requirements QuestWeaver can check for this stop.";
            if (wait > 0) why += $" Allow about {wait} min for the passive timer.";
            clock += prep + wait;
            if (journey.Spell != TravelSpell.None) Credit(xp, "magic", Travel.CastingXp(journey.Spell));
            var lamps = new List<LampRecommendation>();
            region = selected.Stop.Region;
            focus = selected.Quest.Key;
            foreach (var o in group)
            {
                clock += Travel.LocalWalkMinutes(region, o.Stop.Region) ?? 0;
                region = o.Stop.ExitRegion ?? o.Stop.Region;
                clock += o.Stop.Minutes;
                positions[o.Quest.Key]++;
                if (!o.Final)
                {
                    availableAt[o.Quest.Key] = clock + Math.Max(0, o.Stop.PassiveMinutes);
                    continue;
                }
                var route = o.Quest.Route!;
                qp += QuestPoints.ForCompletion(o.Quest, completed, needed);
                completed.Add(Name(o.Quest.Name));
                unlocks.UnionWith(route.Unlocks ?? []);
                foreach (var a in route.Rewards) Credit(xp, a.Skill, a.Xp);
                if (route.Lamp is { } lamp)
                {
                    var questGates = RewardGoals(remaining).ToArray();
                    var targets = questGates.Select(target => target.Gate).ToArray();
                    for (var i = 0; i < lamp.Count; i++)
                    {
                        var skill = lamp.Options.Where(s => lamp.CanUse(s, xp, completed, unlocks))
                            .OrderByDescending(s => prefs.RewardMinutesFor(s, Saving(targets, xp, unlocks, s, lamp.Xp)))
                            .ThenByDescending(s => prefs.TrainingMinutesFor(s, Saving(targets, xp, unlocks, s, int.MaxValue)))
                            .ThenBy(s => s, StringComparer.Ordinal).FirstOrDefault();
                        if (skill != null && Saving(targets, xp, unlocks, skill, lamp.Xp) > 0)
                        {
                            // Explain the same outstanding gate that scored this lamp. Capture
                            // the gap before crediting it so multiple rewards report their own impact.
                            var target = questGates.Where(target => Name(target.Gate.Skill) == Name(skill))
                                .MaxBy(target => BaseLevelNeeded(target.Gate, unlocks));
                            int level = BaseLevelNeeded(target.Gate, unlocks);
                            int remainingXp = Math.Max(0, Experience.At(level) - xp[Name(skill)] - lamp.Xp);
                            Credit(xp, skill, lamp.Xp);
                            lamps.Add(new(new LampUse(o.Quest.Key, skill, lamp.Xp), target.Quest, level, remainingXp));
                        }
                    }
                }
                InferAccess(xp, unlocks);
            }
            trips.Add(new(selected.Stop.Region, [.. group], gear.Lines, gear.FreeSlots, gear.Bank, clock - departAt,
                why, lamps.Select(lamp => lamp.Award).ToArray(), [.. trainingBefore], wait, journey)
            {
                LampRecommendations = [.. lamps]
            });
            trainingBefore.Clear();

            bool AddWhenFeasible(Objective next, ref Supplies.Result current, bool mustSavePrep = false)
            {
                if (group[^1].Stop.ExitRegion != null) return false;
                if (Block(next.Quest.Route!, completed, xp, qp, unlocks, next.Stop) != null) return false;
                var (groupedJourney, grouped) = Travel.Prepare(region, [.. group, next], completed, xp, ledger, prefs);
                if (grouped == null ||
                    (immediate && !NeedsSupplyCheck(current.Lines) && NeedsSupplyCheck(grouped.Lines))) return false;
                var (_, separate) = Travel.Prepare(group[^1].Stop.Region, [next], completed, xp, current.Ledger, prefs);
                // Staging earlier can change the chosen alternative. Keep the later
                // pickup when combining would add confirmed or uncertain acquisitions.
                if (separate == null && mustSavePrep) return false;
                if (separate != null)
                {
                    int combinedPrep = Travel.SupplyMinutes(grouped.Bank, grouped.Lines);
                    int separatePrep = Travel.SupplyMinutes(current.Bank, current.Lines) +
                        Travel.SupplyMinutes(separate.Bank, separate.Lines);
                    if (combinedPrep > separatePrep || (mustSavePrep && combinedPrep == separatePrep)) return false;
                    var original = Acquisitions(current.Lines.Concat(separate.Lines));
                    if (Acquisitions(grouped.Lines).Any(l => l.Value > original.GetValueOrDefault(l.Key)))
                        return false;
                }
                group.Add(next);
                journey = groupedJourney;
                current = grouped;
                return true;
            }
        }
        foreach (var q in needed.Where(q => positions.ContainsKey(q.Key) && !completed.Contains(Name(q.Name))))
        {
            var model = q.Route!;
            var stop = steps[q.Key][positions[q.Key]];
            unresolved[q.Key] = new(q, Block(model, completed, xp, qp, unlocks, stop) ??
                (stop.Unlock is { } unlock && !unlocks.Contains(unlock)
                    ? $"Confirm {unlock} before the stop in {stop.Region}."
                    : $"Make room for the {stop.Region} stop or adjust the inventory slot reserve in Setup." +
                      (ledger.NonBankableSlots > 0 ? $" Slots occupied by lamps that cannot be banked: {ledger.NonBankableSlots}." : "")));
        }
        // Guide XP stays in a separate projection. Live trips wait for RuneLite.
        var guideCandidates = batch && !projectTraining
            ? GuideHandoffs.Available(catalogue, snapshot, completed, qp, xp, null, region, includeBlocked: true) : [];
        var guides = guideCandidates.Where(guide => GuideHandoffs.KnownBlock(guide.Quest.Facts, qp, xp, completed) == null).ToArray();
        var trainingTargets = TrainingTargets();
        var nextTraining = RankTraining(trainingTargets, prefs).FirstOrDefault();
        HeldLampSuggestion[] heldLamps = [];
        GuideReward[] guideRewards = [];
        if (batch && !projectTraining)
        {
            var goals = RewardGoals(needed.Where(q => positions.ContainsKey(q.Key))).ToArray();
            guideRewards = GuideHandoffs.PlanRewards(catalogue, guideCandidates, goals, xp, completed, qp, unlocks, prefs, null, 0);
            var guideCredits = RewardCredits(guideRewards);
            var candidateSkills = trainingTargets.SelectMany(gates => gates).Select(target => target.Skill)
                .Distinct(StringComparer.Ordinal).ToArray();
            var carried = CarriedLamps(catalogue, snapshot, prefs, now, candidateSkills);
            var options = new Dictionary<(string Skill, int Gap), (HeldLampSuggestion[] Lamps, Dictionary<string, long> Credits)>();
            foreach (var target in trainingTargets.SelectMany(gates => gates))
            {
                var key = (Skill: Name(target.Skill), Gap: target.Xp);
                if (options.ContainsKey(key)) continue;
                var lamps = FindHeldLamps(carried, target);
                if (lamps.Length == 0)
                {
                    options.Add(key, (lamps, guideCredits));
                    continue;
                }
                int lampXp = lamps.Sum(lamp => lamp.TrainingXpSaved);
                var remainingRewards = GuideHandoffs.PlanRewards(catalogue, guideCandidates, goals, xp, completed, qp, unlocks,
                    prefs, target, target.Xp - lampXp);
                var credits = RewardCredits(remainingRewards);
                credits[key.Skill] = credits.GetValueOrDefault(key.Skill) + lampXp;
                options.Add(key, (lamps, credits));
            }

            // Rank by the XP still needed for every skill gate on the stop.
            // Each option commits the carried lamps to just one skill, so
            // a quest with multiple gates cannot spend the same lamp twice.
            nextTraining = RankTraining(trainingTargets, prefs,
                target => options[(Name(target.Skill), target.Xp)].Credits).FirstOrDefault();
            if (nextTraining is { } targetSkill)
            {
                heldLamps = options[(Name(targetSkill.Skill), targetSkill.Xp)].Lamps;
                guideRewards = GuideHandoffs.PlanRewards(catalogue, guideCandidates, goals, xp, completed, qp, unlocks,
                    prefs, targetSkill, targetSkill.Xp - heldLamps.Sum(lamp => lamp.TrainingXpSaved));
            }
        }
        var immediateReward = guideRewards.FirstOrDefault(r => r is { Stage: 0, TrainingXpSaved: > 0 });
        if (immediateReward == null && guideRewards.Any(r => r is { Stage: > 0, TrainingXpSaved: > 0 }))
            immediateReward = guideRewards.FirstOrDefault(r => r.Stage == 0);
        var nextGuide = immediateReward is { } reward
            ? new GuideSuggestion(reward.Quest, reward.TrainingXpSaved) : guides.FirstOrDefault();
        // A nearby add-on must qualify now. Future checkpoints in the main
        // route may make other guides available later.
        var nearbyGuides = batch && !projectTraining && trips.FirstOrDefault() is { } nextTrip
            ? GuideHandoffs.Available(catalogue, snapshot, prefs).Where(guide =>
                guide.HasParsedRequirements && State(guide.Quest, exported) == QuestState.NOT_STARTED &&
                GuideHandoffs.StartRegion(guide.Quest) is { } start &&
                nextTrip.Objectives.Any(o => Travel.GuideWalkMinutes(o.Stop.Region, start) != null)).ToArray()
            : [];
        return new([.. trips], needed.Where(q => unresolved.ContainsKey(q.Key))
                .Select(q => unresolved[q.Key]).ToArray(), nextTraining,
            doneCount, needed.Count(q => q.Cape), trips.Sum(t => t.Minutes), trips.Count(t => t.BankVisit), batch,
            nextGuide)
        {
            AvailableGuides = guides, NearbyGuides = nearbyGuides, GuideRewards = guideRewards, HeldLamps = heldLamps
        };

        IEnumerable<Gate> FutureGates(Quest quest) => quest.Route!.Gates.Concat(
            steps[quest.Key].Skip(positions[quest.Key]).SelectMany(stop => stop.Gates ?? []));

        IEnumerable<(string Quest, Gate Gate)> RewardGoals(IEnumerable<Quest> modelled) => modelled
            .Where(q => !completed.Contains(Name(q.Name)))
            .SelectMany(q => FutureGates(q).Select(gate => (q.Name, gate)))
            .Concat(needed.Where(q => q.Route == null && !completed.Contains(Name(q.Name)) &&
                    q.Facts is { RequirementsFieldFound: true })
                .SelectMany(q => (q.Facts!.StructuredSkillGates ?? [])
                    .Select(gate => (q.Name, new Gate(gate.Skill, gate.Level)))));

        List<Training[]> TrainingTargets()
        {
            var targets = new List<Training[]>();
            foreach (var q in needed.Where(q => positions.ContainsKey(q.Key) && !completed.Contains(Name(q.Name))))
            {
                var model = q.Route!;
                var index = positions[q.Key];
                var stop = StopForLevels(q, steps[q.Key][index], xp, unlocks);
                var requiredGates = GatesFor(model, stop);
                var objective = new Objective(q, stop, index, index == steps[q.Key].Length - 1);
                if (!model.Requires.All(r => completed.Contains(Name(r))) || qp < model.MinPoints ||
                    (stop.Unlock != null && !unlocks.Contains(stop.Unlock)) ||
                    requiredGates.Any(g => !xp.ContainsKey(Name(g.Skill))) ||
                    Travel.Prepare(region, [objective], completed, xp, ledger, prefs).Load == null)
                    continue;

                // Compare the training needed to reach a playable stop. A small
                // deficit in one skill can sit alongside a much larger second gate.
                var deficits = new List<Training>();
                foreach (var gates in requiredGates.GroupBy(g => Name(g.Skill)))
                {
                    var gate = gates.MaxBy(g => BaseLevelNeeded(g, unlocks))!;
                    int level = BaseLevelNeeded(gate, unlocks);
                    int delta = Experience.At(level) - xp[gates.Key];
                    if (delta > 0) deficits.Add(new(q.Name, gate.Skill, level, delta, prefs.TrainingMinutesFor(gate.Skill, delta)));
                }
                if (deficits.Count > 0) targets.Add([.. deficits]);
            }
            return targets;
        }
    }

    private static Dictionary<string, long> RewardCredits(GuideReward[] rewards) =>
        rewards.SelectMany(source => source.Fixed.Select(award => (award.Skill, award.Xp))
                .Concat(source.Choices.Select(choice => (choice.Award.Skill, choice.Award.Xp))))
            .GroupBy(award => Name(award.Skill)).ToDictionary(skill => skill.Key, skill => skill.Sum(award => (long)award.Xp));

    private static IEnumerable<Training> RankTraining(IEnumerable<Training[]> targets, Preferences prefs,
        Func<Training, Dictionary<string, long>>? creditsFor = null)
    {
        return targets.SelectMany(gates => gates.Select(target =>
            {
                var credits = creditsFor?.Invoke(target);
                long Remaining(Training gate) => Math.Max(0, gate.Xp - (credits?.GetValueOrDefault(Name(gate.Skill)) ?? 0));
                double Time(Training gate) => prefs.TrainingMinutesFor(gate.Skill, Remaining(gate));
                return (Target: target, Minutes: gates.Sum(gate => (int)Math.Ceiling(Time(gate))),
                    ExactMinutes: gates.Sum(Time), TotalXp: gates.Sum(Remaining),
                    NextMinutes: Time(target), NextXp: Remaining(target));
            }))
            .OrderBy(option => option.Minutes).ThenBy(option => option.ExactMinutes).ThenBy(option => option.TotalXp)
            .ThenBy(option => option.Target.Quest, StringComparer.Ordinal)
            .ThenBy(option => option.NextMinutes).ThenBy(option => option.NextXp).ThenBy(option => option.Target.Xp)
            .ThenBy(option => option.Target.Skill, StringComparer.Ordinal).Select(option => option.Target);
    }

    private static Dictionary<(string Action, string Item), long> Acquisitions(IEnumerable<Line> lines) =>
        lines.Where(l => l.Quantity > 0 && l.Action is "Buy on GE" or "Obtain elsewhere" or "Unknown / verify")
            .GroupBy(l => (l.Action, Name(l.Item))).ToDictionary(g => g.Key, g => g.Sum(l => (long)l.Quantity));

    // An inventory-wide warning still applies to every available trip. Positive
    // quantities identify an extra item that must be checked or sourced first.
    private static bool NeedsSupplyCheck(Line[] lines) =>
        lines.Any(l => l.Quantity > 0 && l.Action is "Obtain elsewhere" or "Unknown / verify");

    private static List<Objective>? RetainCurrentTrip(TripAnchor current, Objective[] ready)
    {
        var group = new List<Objective>();
        bool crossed = false;
        foreach (var stop in current.Stops)
        {
            var match = ready.FirstOrDefault(o => CheckpointKey(o.Quest) == stop.QuestKey &&
                o.Index == stop.Index && o.Stop.Key == stop.StopKey && o.Stop.Region == (stop.Region ?? current.Region));
            if (match == null || group.Contains(match)) continue;
            if (group.Count > 0 && group[^1].Stop.ExitRegion != null) break;
            if (group.Count > 0 && group[^1].Stop.Region != match.Stop.Region)
            {
                if (crossed || Travel.LocalWalkMinutes(group[^1].Stop.Region, match.Stop.Region) == null) break;
                crossed = true;
            }
            group.Add(match);
        }
        if (crossed && group.Any(o => o.GuideHandoff || o.Stop.Bank)) return null;
        return group.Count > 0 ? group : null;
    }

    public static QuestState? State(Quest q, Progress[] exported) =>
        (exported.FirstOrDefault(x => x.Id == q.RuneLiteId) ??
        exported.FirstOrDefault(x => Name(x.Name) == Name(q.Name)))?.State;

    internal static HashSet<string> CompletedNames(Catalogue catalogue, Func<Quest, bool> finished)
    {
        var completed = catalogue.Entries.Where(finished).Select(q => Name(q.Name)).ToHashSet(StringComparer.Ordinal);
        foreach (var chapter in catalogue.Entries.Where(q => q.Parent != null && completed.Contains(Name(q.Parent))))
            completed.Add(Name(chapter.Name));
        return completed;
    }

    internal static IEnumerable<string> Requirements(Quest quest) =>
        (quest.Route?.Requires ?? []).Concat(quest.Facts?.Prerequisites ?? []);

    internal static Quest[] RequiredWork(Catalogue catalogue, HashSet<string> completed)
    {
        var required = catalogue.Entries.Where(q => q.Cape || !q.Classified)
            .Select(q => Name(q.Name)).ToHashSet(StringComparer.Ordinal);
        // Only follow requirements of unfinished goals, including the dependencies
        // of supporting miniquests and multipart quest chapters.
        int previousCount;
        do
        {
            previousCount = required.Count;
            foreach (var quest in catalogue.Entries)
            {
                var name = Name(quest.Name);
                if (quest.Parent is { } parent && required.Contains(Name(parent)) &&
                    !completed.Contains(Name(parent))) required.Add(name);
                if (required.Contains(name) && !completed.Contains(name))
                    required.UnionWith(Requirements(quest).Select(Name));
            }
        } while (previousCount != required.Count);
        return catalogue.Entries.Where(q => required.Contains(Name(q.Name)))
            .OrderBy(q => q.Name, StringComparer.Ordinal).ToArray();
    }

    internal static string? Block(Model model, HashSet<string> done, Dictionary<string, int> xp,
        int points, HashSet<string> unlocks, Stop? stop = null)
    {
        foreach (var requirement in model.Requires)
            if (!done.Contains(Name(requirement))) return "Complete " + requirement;
        if (points < model.MinPoints) return $"Confirm or earn {model.MinPoints} quest points.";
        foreach (var gate in GatesFor(model, stop))
        {
            if (!xp.TryGetValue(Name(gate.Skill), out var current)) return $"Refresh {gate.Skill} XP.";
            if (current < Experience.At(gate.Level))
            {
                if (current >= Experience.At(BaseLevelNeeded(gate, unlocks))) continue;
                return $"{gate.Skill} {gate.Level} required" + (gate.Boost > 0 ? " · confirm a usable boost or train." : ".");
            }
        }
        return null;
    }

    internal static IEnumerable<Gate> GatesFor(Model model, Stop? stop) =>
        stop?.Gates is { Length: > 0 } local ? model.Gates.Concat(local) : model.Gates;

    internal static int BaseLevelNeeded(Gate gate, HashSet<string> unlocks) =>
        gate.Boost > 0 && unlocks.Contains($"Boost {gate.Skill} +{gate.Boost}")
            ? Math.Max(1, gate.Level - gate.Boost) : gate.Level;

    internal static void InferAccess(Dictionary<string, int> xp, HashSet<string> unlocks)
    {
        int attack = Experience.Level(xp.GetValueOrDefault("attack"));
        int strength = Experience.Level(xp.GetValueOrDefault("strength"));
        if (attack == 99 || strength == 99 || attack + strength >= 130)
            unlocks.Add("Warriors’ Guild access");
    }

    private static void Credit(Dictionary<string, int> xp, string skill, int amount)
    {
        var key = Name(skill);
        if (xp.TryGetValue(key, out var current)) xp[key] = Math.Min(200_000_000, current + amount);
    }

    private static (Quest Quest, int Xp, int Slot, string[] Skills)[] CarriedLamps(Catalogue catalogue,
        Snapshot data, Preferences prefs, DateTimeOffset now, string[] skills)
    {
        if (skills.Length == 0 || data is not { Stats: { Message: "Ready", Data: { } stats },
                Quests: { Message: "Ready", Data: { } exports }, Inventory.Data: { } inventory } ||
            inventory.Length == 0 || data.CoreSessionMismatch || !data.ContainerFreshness(now).Inventory) return [];

        // Use exported XP and completion here. A lamp from a projected
        // completion may already be accounted for by the route's own rewards.
        var completed = CompletedNames(catalogue, q => State(q, exports) == QuestState.FINISHED);
        var xp = stats.ToDictionary(pair => Name(pair.Key), pair => pair.Value.Experience);
        var access = (prefs.Unlocks ?? []).ToHashSet(StringComparer.Ordinal);
        return catalogue.Entries.Where(q => q.Route?.Lamp is { ItemIds: not null } &&
                completed.Contains(Name(q.Name)))
            .Select(q => (Quest: q, Lamp: q.Route!.Lamp!))
            .Select(source => (source.Quest, source.Lamp,
                Skills: skills.Where(skill => source.Lamp.CanUse(skill, xp, completed, access)).ToArray()))
            .Where(source => source.Skills.Length > 0)
            .SelectMany(source => inventory.Where(item => item.Quantity == 1 && source.Lamp.ItemIds!.Contains(item.Id))
                .Take(source.Lamp.Count).Select(item => (source.Quest, source.Lamp.Xp, item.Slot, source.Skills)))
            .OrderBy(candidate => candidate.Xp).ThenBy(candidate => candidate.Quest.Key, StringComparer.Ordinal)
            .ThenBy(candidate => candidate.Slot).DistinctBy(candidate => candidate.Slot).ToArray();
    }

    private static HeldLampSuggestion[] FindHeldLamps((Quest Quest, int Xp, int Slot, string[] Skills)[] carried,
        Training training)
    {
        // Use the smallest lamp that closes the gap, or take the largest
        // available lamp and continue with the remaining XP.
        var candidates = carried.Where(candidate => candidate.Skills.Contains(training.Skill, StringComparer.Ordinal)).ToList();
        var recommended = new List<HeldLampSuggestion>();
        int gap = training.Xp;
        while (gap > 0 && candidates.Count > 0)
        {
            int index = candidates.FindIndex(candidate => candidate.Xp >= gap);
            if (index < 0) index = candidates.Count - 1;
            var lamp = candidates[index];
            int saved = Math.Min(gap, lamp.Xp);
            recommended.Add(new(lamp.Quest, lamp.Xp, saved));
            candidates.RemoveAt(index);
            gap -= saved;
        }
        return [.. recommended];
    }

    private static int Saving(Gate[] gates, Dictionary<string, int> xp, HashSet<string> unlocks, string skill, int award) =>
        xp.TryGetValue(Name(skill), out var current) ? Math.Min(award, gates
            .Where(g => Name(g.Skill) == Name(skill))
            .Select(g => Math.Max(0, Experience.At(BaseLevelNeeded(g, unlocks)) - current))
            .DefaultIfEmpty().Max()) : 0;

    private static double RewardValue(Model model, Gate[] gates, Dictionary<string, int> xp,
        HashSet<string> completed, HashSet<string> unlocks, Preferences prefs)
    {
        var fixedValue = model.Rewards.Sum(x => Estimate(x.Skill, x.Xp));
        if (model.Lamp is not { } lamp) return fixedValue;
        // Rank by the best verified use of one lamp. The planner assesses
        // subsequent lamps against the XP left after each allocation.
        return fixedValue + lamp.Options.Where(s => lamp.CanUse(s, xp, completed, unlocks))
            .Select(s => Estimate(s, lamp.Xp)).DefaultIfEmpty().Max();

        double Estimate(string skill, int award) => (double)Saving(gates, xp, unlocks, skill, award) *
            Preferences.DefaultTrainingXpPerHour / prefs.TrainingXpPerHour(skill);
    }

    internal static Stop StopForLevels(Quest quest, Stop stop, Dictionary<string, int> xp, HashSet<string> unlocks)
    {
        if (stop.Needs is { } needs && needs.Any(need => need.Name == "Bronze pickaxe"))
        {
            var mining = Experience.Level(xp.GetValueOrDefault("mining"));
            stop = stop with { Needs = [.. needs.Select(need =>
                need.Name == "Bronze pickaxe" && need.Alternatives is { } tools
                    ? need with { Alternatives = [.. tools.Where(tool => mining >= PickaxeMiningLevel(tool))] }
                    : need)] };
        }
        foreach (var gate in stop.Gates ?? [])
        {
            if (gate.BoostSupply is not { } supply || BaseLevelNeeded(gate, unlocks) == gate.Level ||
                xp.GetValueOrDefault(Name(gate.Skill)) >= Experience.At(gate.Level)) continue;
            stop = stop with
            {
                Needs = [.. stop.Needs ?? [], supply],
                Objective = stop.Objective + " " + (gate.BoostInstruction ??
                    $"Take {supply.Name} here and confirm level {gate.Level} {gate.Skill}.")
            };
        }
        var name = Name(quest.Name);
        if (name == "makinghistory" && stop.Key == "droalak" && !unlocks.Contains("Port Phasmatys free entry"))
        {
            return stop with
            {
                Objective = stop.Objective + " Bring two ecto-tokens for the town gate.",
                Needs = [.. stop.Needs ?? [], new Supply("Ecto-token", 2, Ge: false, Stack: true)]
            };
        }
        if (name == "undergroundpass" && stop.Key == "iban-route" && unlocks.Contains("Boost Ranged +4") &&
            xp.GetValueOrDefault("ranged") < Experience.At(25))
        {
            return stop with
            {
                Objective = stop.Objective + " Take a Ranging potion and use it at the bridge. Check that your boosted Ranged is at least 25.",
                Needs = [.. stop.Needs ?? [], new Supply("Ranging potion(1)",
                    Alternatives: ["Ranging potion(2)", "Ranging potion(3)", "Ranging potion(4)"])]
            };
        }
        if (name != "regicide" || xp.GetValueOrDefault("agility") >= Experience.At(56))
            return stop;
        if (unlocks.Contains("Boost Agility +5") && stop.Key is "entry" or "return")
        {
            // Budget the Wiki's three pies across the initial forest obstacles and
            // the later bomb delivery. The next live export takes stock of leftovers.
            int pies = stop.Key == "entry" ? 2 : 1;
            return stop with
            {
                Objective = stop.Objective + " Boost to at least 56 Agility before the dense forest. Check your level again at each crossing.",
                Needs = [.. stop.Needs ?? [], new Supply("Summer pie", pies)]
            };
        }
        return stop;
    }

    // The ability to wield a pickaxe does not give the Mining level needed to use it.
    private static int PickaxeMiningLevel(string name) => name switch
    {
        "Iron pickaxe" => 1,
        "Steel pickaxe" => 6,
        "Black pickaxe" => 11,
        "Mithril pickaxe" => 21,
        "Adamant pickaxe" => 31,
        "Rune pickaxe" => 41,
        "Dragon pickaxe" => 61,
        _ => int.MaxValue
    };

    internal static Stop[] StopsFor(Quest quest, Snapshot snapshot, Preferences prefs, int index, DateTimeOffset now,
        HashSet<string> completed, bool weave)
    {
        var model = quest.Route!;
        var stops = model.Stops;
        if (model.DeliveryStart is int deliveryStart)
            return DeliveryStops(stops, deliveryStart, model.DeliveryTotal, prefs.Checkpoint(quest).Delivered, prefs.ReserveSlots);
        var questName = Name(quest.Name);
        if (questName != "regicide") return stops;
        var adjusted = (Stop[])stops.Clone();
        if (!weave || index > 2 || completed.Contains("mourningsendparti")) return adjusted;
        bool Owns(Item[]? items) => items?.Any(i => Name(i.Name) is "naphtha" or "barrelofnaphtha") == true;
        var (bankCurrent, inventoryCurrent, _) = snapshot.ContainerFreshness(now);
        if ((bankCurrent && Owns(snapshot.Bank.Data)) || (inventoryCurrent && Owns(snapshot.Inventory.Data))) return adjusted;
        if (!bankCurrent || !inventoryCurrent)
        {
            var boundary = Math.Max(index, 1);
            adjusted[boundary] = adjusted[boundary] with { Objective = adjusted[boundary].Objective +
                " Refresh the bank and inventory to check if extra naphtha is needed for Mourning's End Part I." };
            return adjusted;
        }
        if (index == 2 && (snapshot.Inventory.Data ?? []).Concat(snapshot.Bank.Data ?? [])
            .Where(i => Name(i.Name) == "barrelofcoaltar").Sum(i => (long)i.Quantity) < 2)
        {
            adjusted[2] = adjusted[2] with { Objective = adjusted[2].Objective +
                " If you already collected a second tar barrel, confirm it before planning to distil extra naphtha." };
            return adjusted;
        }
        var tar = new Supply("Barrel of coal tar", Ge: false);
        var naphtha = new Supply("Barrel of naphtha", Ge: false);
        adjusted[1] = adjusted[1] with { Objective = adjusted[1].Objective +
            " Take and fill a second barrel for Mourning's End Part I.", Produces = [.. adjusted[1].Produces ?? [], tar] };
        adjusted[2] = adjusted[2] with { Objective = adjusted[2].Objective +
            " Distil both barrels. Keep the second plain naphtha for Mourning's End Part I.",
            Needs = [.. (adjusted[2].Needs ?? []).Select(s => s.Name == "Coal" ? s with { Quantity = 18 } : s), tar],
            Produces = [.. adjusted[2].Produces ?? [], naphtha], Minutes = adjusted[2].Minutes + 3 };
        return adjusted;
    }

    private static Stop[] DeliveryStops(Stop[] stops, int start, int total, int delivered, int reserve)
    {
        var route = new List<Stop>(stops[..start]);
        var loadTemplate = stops[start];
        var finalTemplate = stops[^1];
        var need = loadTemplate.Needs![0];
        int capacity = 28 - Math.Clamp(reserve, 0, 27);
        int loadSize = Math.Min(capacity, need.Quantity);
        int remaining = total - delivered;
        if ((remaining + loadSize - 1) / loadSize > (remaining + capacity - 1) / capacity)
            loadSize = capacity;
        int lastConfirmed = delivered;
        while (delivered < total)
        {
            int carry = Math.Min(loadSize, total - delivered);
            bool bank = delivered > lastConfirmed;
            delivered += carry;
            bool final = delivered == total;
            route.Add(loadTemplate with
            {
                Key = $"essence-{delivered}",
                Objective = final
                    ? $"Deliver the last {carry} unnoted essence. Ask Drezel to bless you before using the passage to Canifis."
                    : $"Deliver {carry} unnoted essence. Check that Drezel asks for {total - delivered} more before marking this stop done.",
                Needs = [need with { Quantity = carry }],
                Bank = bank,
                Produces = final ? finalTemplate.Produces : null,
                DeliveredAfter = delivered
            });
        }
        return [.. route];
    }
}
