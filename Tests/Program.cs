using System.Net;
using System.Text.Json;
using QuestWeaver;

if (args.Contains("--live-wiki", StringComparer.Ordinal))
{
    using var client = WikiCatalogue.CreateClient();
    using var timeout = new CancellationTokenSource(TimeSpan.FromMinutes(3));
    var outputIndex = Array.IndexOf(args, "--write-catalogue");
    var temporary = outputIndex < 0;
    var cachePath = temporary ? Path.Combine(Path.GetTempPath(), "qw-wiki-" + Guid.NewGuid().ToString("N"), "wiki.json")
        : Path.GetFullPath(args[outputIndex + 1]);
    try
    {
        var live = await new WikiCatalogue(client, cachePath).Refresh(timeout.Token);
        Console.WriteLine($"Live Wiki index: {live.Entries.Count(q => q.Cape)} cape quests, " +
            $"{live.Entries.Count(q => !q.Cape && q.Parent == null)} miniquests, " +
            $"{live.Entries.Count(q => q.Parent != null)} chapters. " +
            $"{live.Entries.Count(q => q.Cape && q.Route is { Manual: false })} cape checkpoint routes, " +
            $"{live.Entries.Count(q => q.Cape && q.Route is { Manual: true })} modelled guide handoffs, " +
            $"{live.Entries.Count(q => q.Cape && q.Route is null)} guide-only cape quests.");
    }
    catch (Exception ex) when (ex is HttpRequestException or IOException or InvalidDataException or OperationCanceledException)
    {
        Console.Error.WriteLine("Live Wiki check failed: " + ex.Message);
        return 1;
    }
    finally
    {
        if (temporary && File.Exists(cachePath)) File.Delete(cachePath);
        if (temporary && Directory.Exists(Path.GetDirectoryName(cachePath)))
            Directory.Delete(Path.GetDirectoryName(cachePath)!);
    }
    return 0;
}

int checks = 0;
void Check(bool condition, string description)
{
    if (!condition) throw new InvalidOperationException(description);
    checks++;
    Console.WriteLine("PASS " + description);
}

string Fixture(string name) => Path.Combine(AppContext.BaseDirectory, "Fixtures", name);
var now = DateTimeOffset.Parse("2026-06-01T12:05:00+00:00");
var early = await new ExportReader(Fixture("early")).Refresh();
var advanced = await new ExportReader(Fixture("advanced")).Refresh();
var catalogue = Catalogue.Bundled();
var earlyPrefs = new Preferences(Ironman: false);
var advancedPrefs = new Preferences(QuestPoints: 180, Unlocks: ["Warriors’ Guild access"]);
var e = Planner.Build(catalogue, early, earlyPrefs, now);
var a = Planner.Build(catalogue, advanced, advancedPrefs, now);
var baseline = Planner.Build(catalogue, early, earlyPrefs, now, batch: false);
Check(e.Trips.FirstOrDefault() is { Objectives.Length: > 0 } && e.Trips.Any(t => t.Supplies.Length > 0),
    "Fresh export fixture produces a populated Next Trip and actionable supply lists");
Check(e.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest.Name == "Cook's Assistant"), "Early quest appears");
Check(a.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest.Name == "While Guthix Sleeps"), "WGS eligible at 65 Farming and 62 Hunter");
Check(!e.Trips.SelectMany(t => t.Objectives).Select(o => o.Quest.Key)
        .SequenceEqual(a.Trips.SelectMany(t => t.Objectives).Select(o => o.Quest.Key)) &&
    !e.Trips.SelectMany(t => t.Supplies).SequenceEqual(a.Trips.SelectMany(t => t.Supplies)), "Profiles change route and supplies");
Check(Feasibility.Validate(e, early, earlyPrefs, now, catalogue).Length == 0, "Early modelled route replay");
Check(Feasibility.Validate(a, advanced, advancedPrefs, now, catalogue).Length == 0, "Advanced modelled route replay");
Check(catalogue.Sources is { Length: 3 } && catalogue.Entries.Where(q => q.Cape).All(q => q.Revision > 0),
    "Bundled Wiki snapshot provides a sourced Cape index on first offline launch");
var published = catalogue.Entries.First(q => q is { Cape: true, ListedQuestPoints: > 0 });
var v2Quest = published with { ListedQuestPoints = null, Facts = published.Facts! with { StructuredSkillGates = null } };
var cachedNewQuest = new Quest("test:later-wiki", "New offline quest", true, Revision: 123);
var newerLegacy = catalogue with { Entries = [v2Quest, cachedNewQuest],
    Refreshed = catalogue.Refreshed!.Value.AddMinutes(1), FactsVersion = 2 };
var upgradedOffline = Catalogue.Available(newerLegacy);
Check(upgradedOffline.Entries.Any(q => q.Key == cachedNewQuest.Key) &&
    upgradedOffline.Entries.Single(q => q.Key == published.Key).ListedQuestPoints == published.ListedQuestPoints &&
    WikiCatalogue.NeedsRefresh(newerLegacy, newerLegacy.Refreshed!.Value),
    "Offline parser upgrades preserve newly cached quests and backfill matching published revisions");
Check(catalogue.Entries.Any(q => q.Name == "Recipe for Disaster" && q.Cape) &&
    catalogue.Entries.Any(q => q.Parent == "Recipe for Disaster" && !q.Cape && q.RuneLiteId != null),
    "Recipe for Disaster chapters remain visible without adding Cape quests");
var earlyCovered = e.Trips.SelectMany(t => t.Objectives).Select(o => o.Quest.Key)
    .Concat(e.Unresolved.Select(o => o.Quest.Key)).ToHashSet();
Check(catalogue.Entries.Where(q => q.Cape && Planner.State(q, early.Quests.Data!) != QuestState.FINISHED)
    .All(q => earlyCovered.Contains(q.Key)), "Every unfinished Cape quest is planned or visible as unresolved");
Check(e.Unresolved.All(x => x.Quest.Cape || x.Quest.Parent != null ||
    catalogue.Entries.Any(q => (q.Facts?.Prerequisites ?? []).Contains(x.Quest.Name))),
    "Standalone miniquests do not become Cape work unless needed");
Check(JsonSerializer.Serialize(e) == JsonSerializer.Serialize(Planner.Build(catalogue, early, earlyPrefs, now)), "Deterministic planning");
Check(e.Trips.Length < baseline.Trips.Length, "Shared-region batching beats baseline trip count");
Check(e.Trips.SelectMany(t => t.Supplies).Any(s => s.Action == "Withdraw" && s.Item == "Egg"), "Account for bank quantities");
Check(a.Trips.SelectMany(t => t.Supplies).All(s => s.Action != "Buy on GE"), "Ironman avoids purchases");
var stale = Planner.Build(catalogue, early, earlyPrefs, now.AddDays(1));
var missing = Planner.Build(catalogue, early with { Bank = new(null, null, "Missing") }, earlyPrefs, now);
Check(new[] { stale, missing }.All(p => p.Trips.SelectMany(t => t.Supplies).All(l => l.Action != "Buy on GE")), "Stale and missing bank never imply purchases");

var draynorErrand = new Quest("test:walk-draynor", "Draynor errand", true, RuneLiteId: 20720,
    Route: new("Draynor errand", [], [], [],
        [new("deliver", "Draynor Village", "Deliver one supply", [new("Draynor supply")])]));
var sarimErrand = new Quest("test:walk-sarim", "Port Sarim errand", true, RuneLiteId: 20721,
    Route: new("Port Sarim errand", [], [], [],
        [new("deliver", "Port Sarim", "Deliver one supply", [new("Sarim supply")])]));
var localWalkCatalogue = new Catalogue([draynorErrand, sarimErrand], null);
var localWalkProfile = early with
{
    Bank = early.Bank with { Data = [new(0, 20300, 1, "Draynor supply"), new(1, 20301, 1, "Sarim supply")] },
    Inventory = early.Inventory with { Data = [] },
    Quests = early.Quests with { Data = localWalkCatalogue.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() }
};
var localWalk = Planner.Build(localWalkCatalogue, localWalkProfile, earlyPrefs, now);
var localWalkBaseline = Planner.Build(localWalkCatalogue, localWalkProfile, earlyPrefs, now, batch: false);
Check(localWalk.Trips is [var sharedWalk] &&
    sharedWalk.Objectives.Select(o => o.Stop.Region).SequenceEqual(["Draynor Village", "Port Sarim"]) &&
    localWalk.BankVisits == 1 && localWalkBaseline.BankVisits == 2 && localWalkBaseline.Minutes - localWalk.Minutes == 3 &&
    Feasibility.Validate(localWalk, localWalkProfile, earlyPrefs, now, localWalkCatalogue).Length == 0 &&
    Feasibility.Validate(localWalkBaseline, localWalkProfile, earlyPrefs, now, localWalkCatalogue).Length == 0,
    "One bank departure covers a mapped walk between two ready quest objectives");
var walkAnchor = TripAnchor.From(localWalk.Trips.Single());
var retainedWalk = Planner.Build(localWalkCatalogue, localWalkProfile, earlyPrefs with { CurrentTrip = walkAnchor }, now);
var afterDraynor = localWalkProfile with { Quests = localWalkProfile.Quests with { Data = localWalkProfile.Quests.Data!
    .Select(q => q.Name == draynorErrand.Name ? q with { State = QuestState.FINISHED } : q).ToArray() } };
var resumedWalk = Planner.Build(localWalkCatalogue, afterDraynor, earlyPrefs with { CurrentTrip = walkAnchor }, now);
Check(TripAnchor.From(retainedWalk.Trips.Single()).Stops.SequenceEqual(walkAnchor.Stops) &&
    resumedWalk.Trips is [{ Region: "Port Sarim", Objectives: [{ Quest.Name: "Port Sarim errand" }] }] &&
    Feasibility.Validate(resumedWalk, afterDraynor, earlyPrefs, now, localWalkCatalogue).Length == 0,
    "A saved nearby trip retains its stop order and resumes from the remaining destination");
var loadedDraynor = draynorErrand with { Route = draynorErrand.Route! with
{
    Stops = [draynorErrand.Route.Stops[0] with
        { Needs = [new("Draynor supply", 12), new("Climbing boots", Consume: false, Worn: true)] }]
} };
var loadedSarim = sarimErrand with { Route = sarimErrand.Route! with
{
    Stops = [sarimErrand.Route.Stops[0] with { Needs = [new("Sarim supply", 12)] }]
} };
var loadedWalkCatalogue = new Catalogue([loadedDraynor, loadedSarim], null);
var loadedWalkProfile = localWalkProfile with
{
    Bank = localWalkProfile.Bank with { Data = [new(0, 20300, 12, "Draynor supply"), new(1, 20301, 12, "Sarim supply")] },
    Equipment = new([new(10, 3105, 1, "Climbing boots")], now, "Ready")
};
var loadedWalk = Planner.Build(loadedWalkCatalogue, loadedWalkProfile, earlyPrefs, now);
var changedWalkProfile = loadedWalkProfile with
{
    Inventory = new(Enumerable.Range(0, 12).Select(i => new Item(i, 20301, 1, "Sarim supply")).ToArray(), now, "Ready"),
    Equipment = new([], now, "Ready"),
    Bank = loadedWalkProfile.Bank with { Data = [new(0, 20300, 12, "Draynor supply"), new(1, 3105, 1, "Climbing boots")] }
};
var splitWalkPrefs = earlyPrefs with { CurrentTrip = TripAnchor.From(loadedWalk.Trips.First()) };
var splitWalk = Planner.Build(loadedWalkCatalogue, changedWalkProfile, splitWalkPrefs, now);
Check(loadedWalk.Trips is [{ Objectives.Length: 2 }] &&
    Planner.Build(loadedWalkCatalogue, changedWalkProfile, earlyPrefs, now).Trips[0].Region == "Port Sarim" &&
    splitWalk.Trips is [{ Region: "Draynor Village", Objectives.Length: 1 }, { Region: "Port Sarim", Objectives.Length: 1 }] &&
    Feasibility.Validate(splitWalk, changedWalkProfile, splitWalkPrefs, now, loadedWalkCatalogue).Length == 0,
    "An updated equipment export that forces a split keeps the first playable stop of the current trip");
var alreadyPackedWalk = localWalkProfile with { Inventory = localWalkProfile.Inventory with
    { Data = localWalkProfile.Bank.Data } };
Check(Planner.Build(localWalkCatalogue, alreadyPackedWalk, earlyPrefs, now).Trips.Length == 2,
    "A nearby stop stays separate when combining saves no supply preparation");
var forgedWalk = localWalk with { Minutes = localWalk.Minutes - 3,
    Trips = [localWalk.Trips.Single() with { Minutes = localWalk.Trips.Single().Minutes - 3 }] };
Check(Feasibility.Validate(forgedWalk, localWalkProfile, earlyPrefs, now, localWalkCatalogue)
    .Any(issue => issue.Contains("Trip time mismatch", StringComparison.Ordinal)),
    "Replay rejects a grouped trip that leaves out the internal walk time");
var banklessWalk = localWalk with { BankVisits = 0, Minutes = localWalk.Minutes - 3,
    Trips = [localWalk.Trips.Single() with { BankVisit = false, Minutes = localWalk.Minutes - 3 }] };
Check(Feasibility.Validate(banklessWalk, localWalkProfile, earlyPrefs, now, localWalkCatalogue)
    .Contains("Trip time mismatch at Draynor Village") &&
    Feasibility.Validate(localWalk with { Batch = false }, localWalkProfile, earlyPrefs, now, localWalkCatalogue)
        .Any(f => f.Contains("Quest-by-quest forecast groups checkpoints", StringComparison.Ordinal)),
    "Replay charges a required bank stop and rejects grouping in the quest-by-quest baseline");

var budgetQuest = new Quest("test:partial-budget", "Partial forecast errand", true, Route:
    new("Partial forecast errand", [], [], [],
        [new("start", "Varrock", "Begin the errand", Minutes: 8),
         new("finish", "Varrock", "Return with access", Unlock: "Unconfirmed access")]));
var budgetCatalogue = new Catalogue([draynorErrand, budgetQuest], null);
var budgetProfile = localWalkProfile with { Quests = localWalkProfile.Quests with
    { Data = [localWalkProfile.Quests.Data![0], new(20735, budgetQuest.Name, QuestState.NOT_STARTED)] } };
var budgetPlan = Planner.Build(budgetCatalogue, budgetProfile, earlyPrefs, now);
var onlyFinishedTrips = budgetPlan.Trips.Where(t => t.Objectives.Any(o => o.Final)).ToArray();
var shorterBudget = budgetPlan with { Trips = onlyFinishedTrips, Minutes = onlyFinishedTrips.Sum(t => t.Minutes),
    BankVisits = onlyFinishedTrips.Count(t => t.BankVisit) };
Check(budgetPlan.Trips.Length == 2 && shorterBudget.Trips.Length == 1 &&
    !budgetPlan.CoversSameCheckpoints(shorterBudget) &&
    Feasibility.Validate(shorterBudget, budgetProfile, earlyPrefs, now, budgetCatalogue).Length == 0 &&
    localWalk.CoversSameCheckpoints(localWalkBaseline),
    "Route comparison requires the same checkpoints even when the same quests finish");
Check(Feasibility.Validate(shorterBudget with { Unresolved = [], KnownCapeQuests = 1 },
        budgetProfile, earlyPrefs, now, budgetCatalogue) is var missingBudget &&
    missingBudget.Contains("Missing unfinished Cape quest " + budgetQuest.Name) &&
    missingBudget.Contains("Cape progress totals disagree with the catalogue and character progress."),
    "Replay reports unfinished Cape quests omitted from both the route and unresolved list");

var clockTower = catalogue.Entries.Single(q => q.Name == "Clock Tower");
var monksFriend = catalogue.Entries.Single(q => q.Name == "Monk's Friend");
var ardougneRewardCheck = new Quest("test:ardougne-rewards", "South Ardougne reward check", true,
    Route: new("South Ardougne reward check", [new("Firemaking", 10), new("Woodcutting", 14)], [], [],
        [new("deliver", "South Ardougne", "Use part of both rewards",
            [new("Coins", 500, Stack: true), new("Law rune", 6, Stack: true)])]));
var ardougneErrands = new Catalogue([clockTower, monksFriend, ardougneRewardCheck], null);
var errandsProfile = early with
{
    Quests = early.Quests with { Data = [new(clockTower.RuneLiteId!.Value, clockTower.Name, QuestState.NOT_STARTED),
        new(monksFriend.RuneLiteId!.Value, monksFriend.Name, QuestState.NOT_STARTED),
        new(20726, ardougneRewardCheck.Name, QuestState.NOT_STARTED)] },
    Stats = early.Stats with { Data = new(early.Stats.Data!)
        { ["Firemaking"] = new(2, 2, Experience.At(10) - 1000),
          ["Woodcutting"] = new(2, 2, Experience.At(14) - 2000) } },
    Bank = early.Bank with { Data = [new(0, 1937, 1, "Jug of water"), new(1, 960, 1, "Plank")] },
    Inventory = early.Inventory with { Data = [] }
};
var ardougnePlan = Planner.Build(ardougneErrands, errandsProfile, earlyPrefs, now);
var ardougneBaseline = Planner.Build(ardougneErrands, errandsProfile, earlyPrefs, now, batch: false);
Check(ardougnePlan.Trips.Any(t => t.Objectives.Any(o => o.Quest == clockTower) &&
        t.Objectives.Any(o => o.Quest == monksFriend)) &&
    ardougnePlan.Trips.Length < ardougneBaseline.Trips.Length &&
    ardougnePlan.Trips.SelectMany(t => t.Supplies).Contains(new("Withdraw", "Plank", 1)) &&
    ardougnePlan.Trips.SelectMany(t => t.Supplies).All(l => l.Item is not "Bucket of water" and not "Logs") &&
    ardougnePlan.Trips.Last().Supplies.SequenceEqual([new("Keep", "Coins", 500), new("Keep", "Law rune", 6)]) &&
    ardougnePlan.Unresolved.Length == 0 && ardougnePlan.TrainingXp == 0 &&
    Feasibility.Validate(ardougnePlan, errandsProfile, earlyPrefs, now, ardougneErrands).Length == 0 &&
    Feasibility.Validate(ardougneBaseline, errandsProfile, earlyPrefs, now, ardougneErrands).Length == 0,
    "South Ardougne errands weave both quests and use their exact XP, coins and runes before later gates");
var midwayArdougne = errandsProfile with
{
    Quests = errandsProfile.Quests with { Data = [.. errandsProfile.Quests.Data!.Select(q =>
        q.Name == ardougneRewardCheck.Name ? q : q with { State = QuestState.IN_PROGRESS })] },
    Bank = errandsProfile.Bank with { Data = [] }
};
var confirmedArdougne = earlyPrefs.WithCheckpoint(clockTower, 1, now).WithCheckpoint(monksFriend, 2, now);
Check(Planner.Build(ardougneErrands, midwayArdougne, earlyPrefs, now).Unresolved.Count(p => p.CanResumeWithCheckpoint) == 2 &&
    Planner.Build(ardougneErrands, midwayArdougne, confirmedArdougne, now).Trips.SelectMany(t => t.Objectives)
        .Select(o => o.Stop.Key).Order().SequenceEqual(["deliver", "remaining-cogs", "report-to-omad"]),
    "Confirmed South Ardougne checkpoints skip the finished black cog and omit the delivered cart supplies");

var alternateQuest = new Quest("test:alternate", "Supply alternatives", true, Route:
    new("Supply alternatives", [], [], [], [new("turn-in", "Test", "Deliver three",
        Needs: [new("Primary supply", 3, Alternatives: ["Alternate supply"])])]));
var alternateProfile = early with
{
    Quests = early.Quests with { Data = [new(20200, alternateQuest.Name, QuestState.NOT_STARTED)] },
    Inventory = early.Inventory with { Data = [new(0, 20201, 1, "Primary supply")] },
    Bank = early.Bank with { Data = [new(0, 20202, 3, "Alternate supply")] }
};
var alternativeCatalogue = new Catalogue([alternateQuest], null);
var alternatePlan = Planner.Build(alternativeCatalogue, alternateProfile, earlyPrefs, now);
Check(alternatePlan.Trips.Single().Supplies is [var withdrawal] &&
    withdrawal == new Line("Withdraw", "Alternate supply", 3) &&
    Feasibility.Validate(alternatePlan, alternateProfile, earlyPrefs, now, alternativeCatalogue).Length == 0,
    "Withdraw a sufficient owned alternative instead of buying the balance of a partially held item");
var oldContainers = alternateProfile with
{
    Inventory = alternateProfile.Inventory with { Message = "Previous RuneLite session",
        Data = Enumerable.Range(0, 28).Select(i => new Item(i, 20201, 1, "Primary supply")).ToArray() },
    Bank = alternateProfile.Bank with { Message = "Previous RuneLite session" }
};
var provisional = Planner.Build(alternativeCatalogue, oldContainers, earlyPrefs, now);
Check(provisional.Trips is [{ FreeSlots: 25, BankVisit: false } provisionalTrip] &&
    provisionalTrip.Supplies.SequenceEqual([new("Unknown / verify", "Current inventory and free slots", 0),
        new("Unknown / verify", "Primary supply", 3)]) &&
    Feasibility.Validate(provisional, oldContainers, earlyPrefs, now, alternativeCatalogue).Length == 0,
    "Old inventory cannot authorise keeping items or bank instructions, even when it was full");
var verifiedQuest = new Quest("test:in-region", "In-region delivery", true, Route:
    new("In-region delivery", [], [], [], [new("walk", "Test", "Speak to the guard", Minutes: 6)]));
var supplyCheckCatalogue = new Catalogue([alternateQuest, verifiedQuest], null);
var supplyCheckProfile = oldContainers with { Quests = oldContainers.Quests with
    { Data = [.. oldContainers.Quests.Data!, new(20203, verifiedQuest.Name, QuestState.NOT_STARTED)] } };
var beforePrep = Planner.Build(supplyCheckCatalogue, supplyCheckProfile, earlyPrefs, now);
Check(beforePrep.Trips.Length == 2 && beforePrep.Trips[0].Objectives.Single().Quest == verifiedQuest &&
    beforePrep.Trips[1].Objectives.Single().Quest == alternateQuest,
    "Group planning keeps a ready stop ahead of a nearby stop with unverified supplies");
var notedProfile = alternateProfile with
{
    Inventory = alternateProfile.Inventory with { Data = [new(0, 20201, 3, "Primary supply")] },
    Bank = alternateProfile.Bank with { Data = [] }
};
var noted = Planner.Build(new([alternateQuest], null), notedProfile, earlyPrefs, now).Trips.Single();
Check(noted.BankVisit && noted.FreeSlots == 25 &&
    noted.Supplies.Any(line => line.Item.StartsWith("Unnote", StringComparison.Ordinal)),
    "A canonicalised noted stack must be verified and occupies its unnoted slots");
var looseAlternativeProfile = notedProfile with { Inventory = notedProfile.Inventory with { Data =
    [.. notedProfile.Inventory.Data!, .. Enumerable.Range(1, 3).Select(slot =>
        new Item(slot, 20202, 1, "Alternate supply"))] } };
var looseAlternative = Planner.Build(alternativeCatalogue, looseAlternativeProfile, earlyPrefs, now);
Check(looseAlternative.Trips is [{ BankVisit: false } looseTrip] &&
    looseTrip.Supplies.SequenceEqual([new("Keep", "Alternate supply", 3)]) &&
    Feasibility.Validate(looseAlternative, looseAlternativeProfile, earlyPrefs, now, alternativeCatalogue).Length == 0,
    "A sufficient loose alternative avoids a bank visit to unnote the primary item");
var mixedNoteQuest = alternateQuest with { Route = alternateQuest.Route! with
    { Stops = [alternateQuest.Route!.Stops.Single() with
        { Needs = [new("Primary supply", 4, Alternatives: ["Alternate supply"], MixAlternatives: true)] }] } };
var mixedNoteCatalogue = new Catalogue([mixedNoteQuest], null);
var mixedNotePlan = Planner.Build(mixedNoteCatalogue, looseAlternativeProfile, earlyPrefs, now);
Check(mixedNotePlan.Trips is [var mixedNoteTrip] &&
    mixedNoteTrip.Supplies.Contains(new Line("Keep", "Alternate supply", 3)) &&
    mixedNoteTrip.Supplies.Contains(new Line("Unknown / verify", "Unnote Primary supply before leaving", 1)) &&
    Feasibility.Validate(mixedNotePlan, looseAlternativeProfile, earlyPrefs, now, mixedNoteCatalogue).Length == 0,
    "Mixed alternatives use the loose supply first and unnote only the remainder");
var oversizedNoteProfile = notedProfile with { Inventory = notedProfile.Inventory with { Data =
    [new(0, 20201, 50, "Primary supply"), new(1, 20204, 1, "Personal gear")] } };
var oversizedNotes = Planner.Build(alternativeCatalogue, oversizedNoteProfile, earlyPrefs, now);
Check(oversizedNotes.Trips is [{ BankVisit: true, FreeSlots: 24 } limitedLoad] &&
    limitedLoad.Supplies.Contains(new Line("Deposit", "Primary supply", 47)) &&
    limitedLoad.Supplies.Contains(new Line("Unknown / verify", "Unnote Primary supply before leaving", 3)) &&
    limitedLoad.Supplies.All(line => line.Item != "Personal gear") &&
    Feasibility.Validate(oversizedNotes, oversizedNoteProfile, earlyPrefs, now, alternativeCatalogue).Length == 0,
    "Unnoting a large stack deposits only the surplus and preserves unrelated carried gear");
var sameNameStock = notedProfile with { Inventory = notedProfile.Inventory with { Data =
    [new(0, 20201, 50, "Primary supply"), new(1, 20201, 1, "Primary supply"),
        new(2, 20201, 1, "Primary supply"), new(3, 20201, 1, "Primary supply")] } };
var sameNameLoose = Planner.Build(alternativeCatalogue, sameNameStock, earlyPrefs, now);
Check(sameNameLoose.Trips is [{ BankVisit: false, FreeSlots: 24 } sameNameLooseTrip] &&
    sameNameLooseTrip.Supplies.SequenceEqual([new("Keep", "Primary supply", 3)]) &&
    Feasibility.Validate(sameNameLoose, sameNameStock, earlyPrefs, now, alternativeCatalogue).Length == 0,
    "Enough loose units of the same item avoid unnoting and the unused note stack still occupies a slot");
var sameNameShort = sameNameStock with { Inventory = sameNameStock.Inventory with
    { Data = sameNameStock.Inventory.Data![..3] } };
var sameNameTopUp = Planner.Build(alternativeCatalogue, sameNameShort, earlyPrefs, now);
Check(sameNameTopUp.Trips is [{ BankVisit: true, FreeSlots: 25 } sameNameTopUpTrip] &&
    sameNameTopUpTrip.Supplies.SequenceEqual([new("Keep", "Primary supply", 2),
        new("Deposit", "Primary supply", 49), new("Unknown / verify", "Unnote Primary supply before leaving", 1)]) &&
    Feasibility.Validate(sameNameTopUp, sameNameShort, earlyPrefs, now, alternativeCatalogue).Length == 0,
    "When loose and noted stock share one item ID, unnote only the exact shortfall");

var practice = new Quest("test:ammo", "Archery stops", true, Route: new("Archery stops", [], [], [],
    [new("first", "Range", "Use the first stack", Needs: [new("Bronze arrow", 5, Stack: true, Worn: true)]),
     new("second", "Range", "Use the next stack", Needs: [new("Bronze arrow", 5, Stack: true, Worn: true)]),
     new("third", "Second range", "Use the last stack", Needs: [new("Bronze arrow", 5, Stack: true, Worn: true)])]));
var archeryCatalogue = new Catalogue([practice], null);
var archeryProfile = early with
{
    Quests = early.Quests with { Data = [new(20204, practice.Name, QuestState.NOT_STARTED)] },
    Equipment = early.Equipment with { Data = [new(13, 882, 7, "Bronze arrow")] },
    Inventory = early.Inventory with { Data = [] },
    Bank = early.Bank with { Data = [new(0, 882, 8, "Bronze arrow")] }
};
var archery = Planner.Build(archeryCatalogue, archeryProfile, earlyPrefs, now);
Check(archery.Trips is [var pairedRange, var nextRange] && pairedRange.Objectives.Length == 2 &&
    pairedRange.Supplies.SequenceEqual([new("Keep equipped", "Bronze arrow", 7), new("Withdraw", "Bronze arrow", 3)]) &&
    pairedRange.FreeSlots == 27 && nextRange.Supplies.SequenceEqual([new("Withdraw", "Bronze arrow", 5)]) &&
    Feasibility.Validate(archery, archeryProfile, earlyPrefs, now, archeryCatalogue).Length == 0,
    "Equipped ammo counts across grouped stops, takes no inventory slots and cannot be used after it is spent");
var oldQuiver = archeryProfile with { Equipment = archeryProfile.Equipment with { Message = "Previous RuneLite session" } };
Check(Planner.Build(archeryCatalogue, oldQuiver, earlyPrefs, now).Trips.SelectMany(t => t.Supplies)
        .All(line => line.Action != "Keep equipped"),
    "A previous-session equipment export cannot provide equipped ammo");

Check(WikiCatalogue.ExtractKnownSkillGates("==Requirements==\n* {{SCP|Farming|65}}\n==Rewards==\n{{SCP|Hunter|62}}").SequenceEqual(["Farming 65"]), "Wiki parser reads explicit gates only in requirements");
var mentions = new Dictionary<string, string> { ["runemysteries"] = "Rune Mysteries", ["entertheabyss"] = "Enter the Abyss",
    ["plaguecity"] = "Plague City", ["biohazard"] = "Biohazard", ["regicide"] = "Regicide" };
WikiFacts StartFacts(string start) => WikiCatalogue.ReadFacts(
    "{{Quest details\n|name=Example\n|start=" + start + "\n|requirements=\n}}", mentions);
Check(StartFacts("Talk to [[Reldo]] in the [[Varrock]] library within [[Varrock Castle]].").StartRegion == "Varrock" &&
    StartFacts("Talk to [[Lady Servil]] at [[Ardougne Monastery]].").StartRegion == "South Ardougne" &&
    StartFacts("Talk to [[Guard]] near [[Varrock|the city]] or at [[Falador]].").StartRegion == null &&
    StartFacts("Talk to [[Guard]] in [[Varrock]], then head to [[Falador]].").StartRegion == null &&
    StartFacts("Talk to [[Guard]] in [[Unmapped Area]].").StartRegion == null &&
    StartFacts("Talk to [[Herman Caranos]] in [[Piscatoris Fishing Colony]], accessed via a boat west of [[Tree Gnome Stronghold]].")
        .StartRegion == null &&
    WikiCatalogue.ReadFacts("==Walkthrough==\n|start=Talk to [[Guard]] in [[Varrock]].", mentions).StartRegion == null,
    "Discover a single mapped area only from the explicit quest start field");
var inlineReward = WikiCatalogue.ReadFacts("""
    ==Rewards==
    {{Quest rewards
    |name=Ghosts Ahoy|image=[[File:Ghosts Ahoy reward scroll.png|centre]]|qp=2|rewards=*{{SCP|Prayer|2,400}} [[Prayer]] [[experience]]
    *An optional lamp granting {{SCP|Magic|500}} experience
    }}
    """, mentions);
Check(inlineReward.QuestPoints == 2 && inlineReward.FixedRewards.SequenceEqual([new("Prayer", 2400)]),
    "Read the first fixed reward on an inline quest template field without counting a choice lamp");
var originalChoice = WikiCatalogue.ReadFacts("""
    ==Reward==
    {{Quest rewards
    |qp = 2
    |rewards = * Two [[Antique lamp (Example)|antique lamps]] of 10,000 XP each.
    ** Any skill at level 40 or higher.
    * 500 coins
    }}
    """, new Dictionary<string, string>());
var formattedChoice = WikiCatalogue.ReadFacts("""
    ==Rewards==
    * TWO antique lamps of 10000 XP each
    ** Any skill at level 40 or higher
    * 600 coins
    ==Changes==
    * The old lamps were different.
    """, new Dictionary<string, string>());
var restrictedChoice = WikiCatalogue.ReadFacts("""
    ==Rewards==
    * Two antique lamps of 10000 XP each
    ** Any skill at level 50 or higher
    """, new Dictionary<string, string>());
Check(originalChoice is { ChoiceRewardSignatures: [var choiceSignature], FixedRewards.Length: 0 } &&
    formattedChoice.ChoiceRewardSignatures!.SequenceEqual([choiceSignature]) &&
    !restrictedChoice.ChoiceRewardSignatures!.SequenceEqual([choiceSignature]),
    "Wiki reward tracking distinguishes a nested eligibility change from formatting and unrelated coin edits");
var factsWithQuestGates = WikiCatalogue.ReadFacts("""
    |requirements = *Completion of {{SCP|Quest}} [[Rune Mysteries]]
    * Completion of the following quests:
    ** [[Enter the Abyss]]
    *** {{SCP | Quest }} [[Plague City]]
    * Optional quest help:
    ** [[Biohazard]]
    * Either {{SCP|Quest}} [[Biohazard]] or {{SCP|Quest}} [[Regicide]]
    |recommended = *Complete [[Regicide]]
    """, mentions);
Check(factsWithQuestGates.Prerequisites.SequenceEqual(["Enter the Abyss", "Plague City", "Rune Mysteries"]),
    "Wiki quest gates include icon-marked prerequisites in single and nested lists without treating alternatives as gates");
var factsWithPartial = WikiCatalogue.ReadFacts("""
    |requirements = *Completion (or partial completion where stated) of the following quests:
    ** [[Plague City]]
    ** Started [[Regicide]] to gain access to Tirannwn
    *** [[Biohazard]]
    *Completion of [[Enter the Abyss]], which requires the following quests:
    ** [[Rune Mysteries]]
    """, mentions);
Check(factsWithPartial.Prerequisites.SequenceEqual(["Biohazard", "Enter the Abyss", "Plague City", "Rune Mysteries"]),
    "Keep required descendants and omit a partial completion from the list of full-quest gates");
var combined = a.Trips.SelectMany(t => t.Objectives).ToArray();
Check(combined.Any(o => o.Stop.Objective.Contains("second barrel")) &&
    combined.Any(o => o.Stop.Produces?.Count(i => i.Name == "Barrel of naphtha") == 2), "Regicide takes and distils the spare barrel");
var mourning = a.Trips.Single(t => t.Objectives.Any(o => o.Quest.Name == "Mourning's End Part I" && o.Final));
Check(combined.Any(o => o.Stop.Key == "bomb") &&
    mourning.Supplies.Any(x => x.Item == "Barrel of naphtha" && x.Action is "Keep" or "Withdraw"),
    "Carry or withdraw the spare plain naphtha for Mourning’s End after Regicide and Roving Elves");
var own = advanced with { Bank = advanced.Bank with { Data = [.. advanced.Bank.Data!, new(3, 3221, 1, "Barrel of naphtha")] } };
Check(!Planner.Build(catalogue, own, advancedPrefs, now).Trips.SelectMany(t => t.Objectives)
    .Any(o => o.Stop.Objective.Contains("second barrel")), "Do not source spare naphtha when owned");
var regicideStarted = advanced with { Quests = advanced.Quests with
    { Data = advanced.Quests.Data!.Select(q => q.Name == "Regicide" ? q with { State = QuestState.IN_PROGRESS } : q).ToArray() } };
Check(Planner.Build(catalogue, regicideStarted, advancedPrefs, now).Unresolved.Any(q =>
    q.Quest.Name == "Regicide" && q.CanResumeWithCheckpoint), "In-progress export needs a Regicide checkpoint");
var regicideBelowGate = regicideStarted with
{
    Stats = regicideStarted.Stats with { Data = new(regicideStarted.Stats.Data!)
        { ["Agility"] = new(1, 1, 0) } }
};
var blockedRegicide = Planner.Build(catalogue, regicideBelowGate, advancedPrefs, now)
    .Unresolved.Single(p => p.Quest.Name == "Regicide");
Check(!blockedRegicide.CanResumeWithCheckpoint && blockedRegicide.Reason.Contains("Agility", StringComparison.Ordinal),
    "A checkpoint prompt waits when an in-progress quest still has a known skill gate");
var confirmedTar = advancedPrefs.WithCheckpoint(catalogue.Entries.Single(q => q.Name == "Regicide"), 2, now);
var packedTar = regicideStarted with { Bank = regicideStarted.Bank with { Data =
    [new(0, 3220, 2, "Barrel of coal tar"), new(1, 3230, 1, "Big Book of Bangs"), new(2, 453, 18, "Coal")] } };
var resumedChemist = Planner.Build(catalogue, packedTar, confirmedTar, now);
var resumedDistillation = resumedChemist.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "distil"));
var singleTar = packedTar with { Bank = packedTar.Bank with
    { Data = [packedTar.Bank.Data![0] with { Quantity = 1 }, .. packedTar.Bank.Data[1..]] } };
Check(resumedDistillation.Supplies.Contains(new Line("Withdraw", "Barrel of coal tar", 2)) &&
    resumedDistillation.Objectives.Single(o => o.Stop.Key == "distil").Stop.Produces?.Length == 2 &&
    Planner.Build(catalogue, singleTar, confirmedTar, now).Trips.SelectMany(t => t.Objectives)
        .Single(o => o.Stop.Key == "distil").Stop.Produces?.Length == 1 &&
    Feasibility.Validate(resumedChemist, packedTar, confirmedTar, now, catalogue).Length == 0,
    "Resuming at the Chemist uses both exported tar barrels when owned and never invents a second one");
var regicideTrip = Planner.Build(catalogue, advanced, advancedPrefs with { Ironman = false }, now);
var still = regicideTrip.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "distil"));
var delivery = regicideTrip.Trips.Single(t => t.Objectives.Any(o => o.Quest.Name == "Regicide" && o.Stop.Key == "return"));
Check(still.Supplies.Any(l => l.Item == "Big Book of Bangs" && l.Action is "Keep" or "Withdraw") &&
    regicideTrip.Trips.SelectMany(t => t.Supplies).Any(l => l.Item == "Strip of cloth" && l.Action == "Obtain elsewhere") &&
    delivery.Supplies.Any(l => l.Item == "Cooked rabbit") && delivery.Supplies.Any(l => l.Item == "Bronze arrow") &&
    delivery.Objectives.All(o => !o.Final) &&
    regicideTrip.Trips.SelectMany(t => t.Objectives).Any(o => o.Stop.Key == "report-regicide" && o.Final),
    "Regicide carries the Chemist's book and return supplies, sources cloth away from the GE and unlocks travel at the castle");
var quiverProfile = advanced with
{
    Equipment = advanced.Equipment with { Data = [new(13, 884, 7, "Iron arrow")] },
    Bank = advanced.Bank with { Data = [.. advanced.Bank.Data!, new(3, 884, 3, "Iron arrow")] }
};
var suppliedRegicide = Planner.Build(catalogue, quiverProfile, advancedPrefs, now);
var firstCrossing = suppliedRegicide.Trips.Single(t => t.Objectives.Any(o => o.Quest.Name == "Regicide" && o.Stop.Key == "entry"));
var secondCrossing = suppliedRegicide.Trips.Single(t => t.Objectives.Any(o => o.Quest.Name == "Regicide" && o.Stop.Key == "return"));
Check(firstCrossing.Supplies.Contains(new Line("Keep equipped", "Iron arrow", 5)) &&
    secondCrossing.Supplies.Contains(new Line("Keep equipped", "Iron arrow", 2)) &&
    secondCrossing.Supplies.Contains(new Line("Withdraw", "Iron arrow", 3)) &&
    Feasibility.Validate(suppliedRegicide, quiverProfile, advancedPrefs, now, catalogue).Length == 0,
    "Regicide reuses compatible quiver ammo for both crossings and withdraws only the shortfall");
Check(!Travel.CanCharterTyras(true, false, true) && Travel.CanCharterTyras(false, false, true) &&
    Travel.CanCharterTyras(true, true, false), "Port Tyras charter direction and Regicide gate");
var transport = new Quest("test:tyras", "Charter itinerary", true, Route: new("Charter itinerary", [], [], [],
    [new("visit-chemist", "Rimmington", "Visit the Chemist", [new("Coins", 100, Ge: false, Stack: true)]),
     new("visit-tirannwn", "Tirannwn", "Continue in Tirannwn")]));
var cabinFever = catalogue.Entries.Single(q => q.Name == "Cabin Fever");
var transportCatalogue = new Catalogue([transport, catalogue.Entries.Single(q => q.Name == "Regicide"), cabinFever], null);
var transportProfile = advanced with
{
    Quests = advanced.Quests with { Data = [new(20201, transport.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 995, 6400, "Coins")], now, "Ready"),
    Bank = new([new(0, 995, 3300, "Coins")], now, "Ready")
};
var atPort = advancedPrefs with { AtPortTyras = true };
var beforeRegicide = Planner.Build(transportCatalogue, transportProfile, atPort, now);
Check(beforeRegicide.Trips is [var outwards, var returning] &&
    outwards.Journey!.Instruction.Contains("Charter out of Port Tyras", StringComparison.Ordinal) &&
    outwards.Journey is { FareCoins: 3200, PrepareAfterArrival: true } &&
    outwards.Supplies.SequenceEqual([new("Keep for fare", "Coins", 3200), new("Keep", "Coins", 100)]) &&
    returning.Journey is { FareCoins: 0 } && returning.Journey.Instruction.Contains("overland", StringComparison.Ordinal) &&
    Feasibility.Validate(beforeRegicide, transportProfile, atPort, now, transportCatalogue).Length == 0,
    "Before Regicide the itinerary can charter out from the confirmed port and must return overland");
var completedRegicide = transportProfile with { Quests = transportProfile.Quests with
    { Data = [.. transportProfile.Quests.Data!, new(119, "Regicide", QuestState.FINISHED)] } };
var afterRegicide = Planner.Build(transportCatalogue, completedRegicide, atPort, now);
Check(afterRegicide.Trips[1].Journey!.Instruction.Contains("charter to Port Tyras", StringComparison.Ordinal) &&
    afterRegicide.Trips[1].Supplies.Contains(new("Keep", "Coins", 3100)) &&
    afterRegicide.Trips[1].Supplies.Contains(new("Withdraw", "Coins", 100)) &&
    Feasibility.Validate(afterRegicide, completedRegicide, atPort, now, transportCatalogue).Length == 0 &&
    Feasibility.Validate(afterRegicide, transportProfile, atPort, now, transportCatalogue)
        .Any(issue => issue.Contains("Travel leg mismatch", StringComparison.Ordinal)),
    "Replay rejects the inbound charter if Regicide completion is removed");
var discountedProfile = completedRegicide with { Quests = completedRegicide.Quests with
    { Data = [.. completedRegicide.Quests.Data!, new(cabinFever.RuneLiteId!.Value, cabinFever.Name, QuestState.FINISHED)] } };
var discountedFares = Planner.Build(transportCatalogue, discountedProfile, atPort, now);
Check(discountedFares.Trips.All(t => t.Journey is { FareCoins: 1600 }) &&
    Feasibility.Validate(discountedFares, discountedProfile, atPort, now, transportCatalogue).Length == 0 &&
    Feasibility.Validate(discountedFares, completedRegicide, atPort, now, transportCatalogue)
        .Any(issue => issue.Contains("Travel leg mismatch", StringComparison.Ordinal)),
    "A verified Cabin Fever completion halves the fare and the validator rejects an unsupported discount");
var bankOnlyFare = completedRegicide with { Inventory = new([], now, "Ready") };
var bankOnlyPlan = Planner.Build(transportCatalogue, bankOnlyFare, atPort, now);
Check(bankOnlyPlan.Trips[0].Journey is { FareCoins: 0 } &&
    bankOnlyPlan.Trips[1].Journey is { FareCoins: 3200 } &&
    Feasibility.Validate(bankOnlyPlan, bankOnlyFare, atPort, now, transportCatalogue).Length == 0,
    "Banked coins cannot fund an outbound charter from the already occupied port");
var dockSupplyQuest = transport with { Route = transport.Route! with
    { Stops = [new("at-dock", "Port Sarim", "Visit the dock", [new("Knife", Consume: false)])] } };
var dockSupplyCatalogue = transportCatalogue with { Entries = [dockSupplyQuest, .. transportCatalogue.Entries.Skip(1)] };
var dockSupplyProfile = transportProfile with
{
    Inventory = new([new(0, 995, 3200, "Coins"),
        .. Enumerable.Range(1, 23).Select(slot => new Item(slot, 379, 1, "Lobster"))], now, "Ready"),
    Bank = new([new(0, 946, 1, "Knife")], now, "Ready")
};
var dockSupplyPlan = Planner.Build(dockSupplyCatalogue, dockSupplyProfile, atPort, now);
Check(dockSupplyPlan.Trips is [{ FreeSlots: 4, Journey: { FareCoins: 3200, PrepareAfterArrival: true } } dockTrip] &&
    dockTrip.Supplies.SequenceEqual([new("Keep for fare", "Coins", 3200), new("Withdraw", "Knife", 1)]) &&
    Feasibility.Validate(dockSupplyPlan, dockSupplyProfile, atPort, now, dockSupplyCatalogue).Length == 0,
    "A legal outbound charter frees its spent coin slot before bank withdrawals at Port Sarim");

var boostNames = new[] { "Regicide", "Roving Elves", "Underground Pass", "Waterfall Quest" };
var boostCatalogue = new Catalogue(catalogue.Entries.Where(q => boostNames.Contains(q.Name)).ToArray(), null);
var agilityStats = new Dictionary<string, Stat>(advanced.Stats.Data!) { ["Agility"] = new(50, 50, Experience.At(50)) };
var boostProfile = advanced with
{
    Stats = advanced.Stats with { Data = agilityStats },
    Quests = advanced.Quests with { Data = boostCatalogue.Entries.Select(q => new Progress(q.RuneLiteId!.Value, q.Name,
        q.Name is "Underground Pass" or "Waterfall Quest" ? QuestState.FINISHED : QuestState.NOT_STARTED)).ToArray() },
    Bank = advanced.Bank with { Data = [.. advanced.Bank.Data!, new(3, 7218, 3, "Summer pie")] }
};
var piePrefs = advancedPrefs with { Unlocks = [.. advancedPrefs.Unlocks!, "Boost Agility +5"] };
var piePlan = Planner.Build(boostCatalogue, boostProfile, piePrefs, now, projectTraining: true);
var entry = piePlan.Trips.Single(t => t.Objectives.Any(o => o.Quest.Name == "Regicide" && o.Stop.Key == "entry"));
var bombDelivery = piePlan.Trips.Single(t => t.Objectives.Any(o => o.Quest.Name == "Regicide" && o.Stop.Key == "return"));
var withoutPie = Planner.Build(boostCatalogue, boostProfile, advancedPrefs, now, projectTraining: true);
Check(piePlan.TrainingXp == Experience.At(51) - Experience.At(50) &&
    entry.Supplies.Contains(new Line("Withdraw", "Summer pie", 2)) &&
    bombDelivery.Supplies.Contains(new Line("Withdraw", "Summer pie", 1)) &&
    withoutPie.TrainingXp == Experience.At(56) - Experience.At(50) &&
    withoutPie.Trips.SelectMany(t => t.Supplies).All(l => l.Item != "Summer pie") &&
    Feasibility.Validate(piePlan, boostProfile, piePrefs, now, boostCatalogue).Length == 0 &&
    Feasibility.Validate(withoutPie, boostProfile, advancedPrefs, now, boostCatalogue).Length == 0,
    "Confirmed Regicide boosting projects level 51 and three pies, while the base route requires level 56 and packs none");
var rovingProfile = boostProfile with { Quests = boostProfile.Quests with
    { Data = boostProfile.Quests.Data!.Select(q => q.Name == "Regicide" ? q with { State = QuestState.FINISHED } : q).ToArray() } };
var charterRoving = Planner.Build(boostCatalogue, rovingProfile, advancedPrefs, now);
Check(charterRoving.Trips.Where(t => t.Region == "Tirannwn")
        .All(t => t.Journey is { FareCoins: 3200 } && t.Supplies.Any(l => l.Item == "Coins" && l.Quantity == 3200)) &&
    charterRoving.Trips.SelectMany(t => t.Objectives).Any(o => o.Final && o.Quest.Name == "Roving Elves") &&
    charterRoving.NextTraining == null &&
    Feasibility.Validate(charterRoving, rovingProfile, advancedPrefs, now, boostCatalogue).Length == 0,
    "Roving Elves uses the legal post-Regicide charter route below level 56 without projecting training");

var ardougneChain = new[] { "Plague City", "Biohazard", "Underground Pass", "Regicide" };
var ardougneCatalogue = new Catalogue(catalogue.Entries.Where(q => ardougneChain.Contains(q.Name)).ToArray(), null);
var lowRangedStats = new Dictionary<string, Stat>(advanced.Stats.Data!) { ["Ranged"] = new(21, 21, Experience.At(21)) };
var ardougneProfile = advanced with
{
    Stats = advanced.Stats with { Data = lowRangedStats },
    Quests = advanced.Quests with { Data = ardougneCatalogue.Entries
        .Select(q => new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() }
};
var ardougnePrefs = advancedPrefs with { Unlocks = [.. advancedPrefs.Unlocks!, "Boost Ranged +4"] };
var ardougne = Planner.Build(ardougneCatalogue, ardougneProfile, ardougnePrefs, now);
Check(ardougne.Trips.SelectMany(t => t.Objectives).Where(o => o.Final).Select(o => o.Quest.Name).SequenceEqual(ardougneChain) &&
    Feasibility.Validate(ardougne, ardougneProfile, ardougnePrefs, now, ardougneCatalogue).Length == 0,
    "A representative route advances from Plague City through Biohazard and Underground Pass to Regicide");
var passTrip = ardougne.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "iban-route"));
Check(passTrip.Supplies.Any(l => l.Item.StartsWith("Ranging potion", StringComparison.Ordinal)) &&
    ardougne.Trips.SelectMany(t => t.Supplies)
        .Where(l => l.Item is "Gas mask" or "Plague sample" or "Touch paper" or "Liquid honey")
        .All(l => l.Action is "Keep" or "Keep equipped" or "Deposit" or "Withdraw"),
    "The confirmed Underground Pass boost is packed and the Biohazard route carries forward its local quest items");

string[] elfChain = [.. ardougneChain, "Roving Elves", "Mourning's End Part I", "Mourning's End Part II"];
var elfPrerequisites = new[] { "Waterfall Quest", "Big Chompy Bird Hunting", "Sheep Herder" };
var nextAgilityLevel = Experience.Level(advanced.Stats.Data!["Agility"].Experience + 3_000 + 13_750) + 1;
var agilityTarget = new Quest("test:temple-agility", "Temple reward gate", true, RuneLiteId: 20708,
    Route: new("Temple reward gate", [new("Agility", nextAgilityLevel)], [], [], [new("check", "Test", "Finish")]));
var elfCatalogue = new Catalogue([.. catalogue.Entries.Where(q => elfChain.Contains(q.Name) ||
    elfPrerequisites.Contains(q.Name)), agilityTarget], null);
var elfProfile = advanced with { Quests = advanced.Quests with
    { Data = elfCatalogue.Entries.Select(q => new Progress(q.RuneLiteId!.Value, q.Name,
        elfPrerequisites.Contains(q.Name) ? QuestState.FINISHED : QuestState.NOT_STARTED)).ToArray() } };
var elfPlan = Planner.Build(elfCatalogue, elfProfile, advancedPrefs, now);
var elfObjectives = elfPlan.Trips.SelectMany(t => t.Objectives).ToArray();
Check(elfObjectives.Where(o => o.Final).Select(o => o.Quest.Name).SequenceEqual([.. elfChain, agilityTarget.Name]) &&
    Feasibility.Validate(elfPlan, elfProfile, advancedPrefs, now, elfCatalogue).Length == 0,
    "The full elf route carries the available quests through both Mourning chapters before a later Agility gate");
var temple = elfPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "light-puzzle"));
var plantSeed = elfPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "plant-seed"));
Check(temple.Supplies.Count(l => l.Item.StartsWith("Mourner ", StringComparison.Ordinal) &&
        l.Action is "Keep" or "Keep equipped" or "Withdraw") == 5 &&
    temple.Supplies.Any(l => l.Item == "Newly made crystal" && l.Action is "Keep" or "Withdraw") &&
    plantSeed.Supplies.Any(l => l.Item == "Consecration seed" && l.Action is "Keep" or "Withdraw") &&
    elfPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "mourners"))
        .Supplies.Any(l => l.Item == "Barrel of naphtha" && l.Action is "Keep" or "Withdraw"),
    "Roving Elves carries the tomb seed, and the Mourning chapters reuse the spare naphtha and repaired disguise");

var song = catalogue.Entries.Single(q => q.Name == "Song of the Elves");
var history = catalogue.Entries.Single(q => q.Name == "Making History");
var partTwo = elfCatalogue.Entries.Single(q => q.Name == "Mourning's End Part II");
var city = new Quest("test:prifddinas", "Prifddinas checkpoint", true, RuneLiteId: 20709,
    Route: new("Prifddinas checkpoint", [], [], [], [new("visit", "Prifddinas", "Enter", Unlock: "Prifddinas access")]));
var songRequirements = song.Route!.Requires.Concat(history.Route!.Requires).Concat(partTwo.Route!.Requires).ToHashSet();
var songCatalogue = new Catalogue([.. catalogue.Entries.Where(q => songRequirements.Contains(q.Name)),
    song, city], null);
var songStats = new Dictionary<string, Stat>(advanced.Stats.Data!);
foreach (var gate in song.Route.Gates) songStats[gate.Skill] = new(70, 70, Experience.At(70));
int agilityBeforeTemple = Experience.At(70) - 60_000;
int agilityLevelBeforeTemple = Experience.Level(agilityBeforeTemple);
songStats["Agility"] = new(agilityLevelBeforeTemple, agilityLevelBeforeTemple, agilityBeforeTemple);
var songProfile = advanced with
{
    Stats = advanced.Stats with { Data = songStats },
    Quests = advanced.Quests with { Data = songCatalogue.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name, q == partTwo ? QuestState.IN_PROGRESS :
            q == song || q == history || q == city ? QuestState.NOT_STARTED : QuestState.FINISHED)).ToArray() }
};
var afterTemple = advancedPrefs.WithCheckpoint(partTwo, partTwo.Route.Stops.Length - 1, now);
var songPlan = Planner.Build(songCatalogue, songProfile, afterTemple, now);
var songObjectives = songPlan.Trips.SelectMany(t => t.Objectives).ToArray();
int songStart = Array.FindIndex(songObjectives, o => o.Quest.Key == song.Key);
int historyFinish = Array.FindIndex(songObjectives, o => o.Quest.Key == history.Key && o.Final);
int templeFinish = Array.FindIndex(songObjectives, o => o.Quest.Key == partTwo.Key && o.Final);
Check(songPlan.Unresolved.Length == 0 && songPlan.TrainingXp == 0 &&
    templeFinish >= 0 && historyFinish >= 0 && songStart > Math.Max(templeFinish, historyFinish) &&
    songObjectives[^2] is { Stop.Key: "seren", Final: true } && songObjectives[^1].Quest == city &&
    Feasibility.Validate(songPlan, songProfile, afterTemple, now, songCatalogue).Length == 0,
    "Making History and the Part II Agility reward unlock Song of the Elves before confirmed city access");
var underLevel = new Dictionary<string, Stat>(songStats) { ["Hunter"] = new(69, 74, Experience.At(70) - 1) };
var levelPlan = Planner.Build(songCatalogue, songProfile with { Stats = songProfile.Stats with { Data = underLevel } },
    afterTemple, now);
Check(levelPlan.NextTraining is { Skill: "Hunter", Level: 70, Xp: 1 } &&
    levelPlan.Trips.All(t => t.Objectives.All(o => o.Quest != song && o.Quest != city)),
    "A temporary Hunter boost and Song of the Elves' own reward cannot satisfy its level 70 base gate");

var abyssNames = new[] { "Rune Mysteries", "Enter the Abyss", "Temple of the Eye" };
var abyssCatalogue = new Catalogue(catalogue.Entries.Where(q => abyssNames.Contains(q.Name)).ToArray(), null);
var abyssProfile = early with
{
    Quests = early.Quests with { Data = abyssCatalogue.Entries
        .Select(q => new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() }
};
var abyssPlan = Planner.Build(abyssCatalogue, abyssProfile, earlyPrefs, now, projectTraining: true);
Check(abyssPlan.Trips.SelectMany(t => t.Objectives).Where(o => o.Final).Select(o => o.Quest.Name).SequenceEqual(abyssNames) &&
    abyssPlan.TrainingXp == 0 &&
    abyssPlan.Trips.First(t => t.Objectives.Any(o => o.Quest.Name == "Temple of the Eye"))
        .TrainingBefore is { Length: 0 } &&
    Feasibility.Validate(abyssPlan, abyssProfile, earlyPrefs, now, abyssCatalogue).Length == 0,
    "Current Rune Mysteries and Enter the Abyss rewards reach level 10 before Temple of the Eye without training");
var preRewardRuneMysteries = abyssProfile with { Quests = abyssProfile.Quests with { Data = abyssProfile.Quests.Data!
    .Select(q => q.Name == "Rune Mysteries" ? q with { State = QuestState.FINISHED } : q).ToArray() } };
Check(Planner.Build(abyssCatalogue, preRewardRuneMysteries, earlyPrefs, now, projectTraining: true).TrainingXp
    == Experience.At(10) - 1000, "An already finished Rune Mysteries uses exported XP and receives no retroactive reward");
var runeMysteries = abyssCatalogue.Entries.Single(q => q.Name == "Rune Mysteries");
var guideEdit = runeMysteries with { Revision = runeMysteries.Revision + 1 };
var gateEdit = guideEdit with { Facts = runeMysteries.Facts! with { MinimumQuestPoints = 10 } };
var supplyEdit = guideEdit with { Facts = runeMysteries.Facts! with { ExplicitItems = [new("Rune essence", 2)] } };
var rewardEdit = guideEdit with { Facts = runeMysteries.Facts! with { FixedRewards = [new("Runecraft", 99_000)] } };
Check(Catalogue.WithRoutes(new([guideEdit], null)).Entries.Single() is { Route: not null, RouteNeedsReview: false } &&
    new[] { gateEdit, supplyEdit, rewardEdit }.All(q =>
        {
            var refreshed = Catalogue.WithRoutes(new([q], now));
            var revisedPlan = Planner.Build(refreshed, abyssProfile, earlyPrefs, now);
            return refreshed.Entries.Single() is { Route: null, RouteNeedsReview: true } &&
                revisedPlan.Trips.Length == 0 && revisedPlan.Unresolved.Single().Reason.Contains("needs route verification");
        }), "New Wiki gates, supplies or rewards suspend the old checkpoint route while editorial changes leave it available");
var explicitAccess = WikiCatalogue.ReadFacts("""
    ==Details==
    |requirements=
    *Access to [[Fairy rings]]
    ==Rewards==
    |rewards = * Access to the [[Fisher Realm|kingdom]] and [[Camelot]]
    * The ability to charter a [[Charter ship|ship]] to [[Port Tyras]] or dock a boat there with 66 [[Sailing]]
    * Access to [[Zanaris]] if you have a dramen staff
    **Access to [[Hidden cave]]
    ==Trivia==
    * Access to [[Varrock]]
    """, new Dictionary<string, string>());
Check(explicitAccess.AccessRewards!.SequenceEqual([new(WikiUnlockKind.Access, "Camelot"),
    new(WikiUnlockKind.Access, "Fisher Realm"), new(WikiUnlockKind.Charter, "Port Tyras")]),
    "Read explicit access and charter rewards without promoting requirements or conditional unlocks");
var reviewedRegicide = catalogue.Entries.Single(q => q.Name == "Regicide");
var changedAccess = reviewedRegicide with
{
    Revision = reviewedRegicide.Revision + 1,
    Facts = reviewedRegicide.Facts! with { AccessRewards = [] }
};
Check(reviewedRegicide.Facts!.AccessRewards?.Contains(new(WikiUnlockKind.Charter, "Port Tyras")) == true &&
    Catalogue.WithRoutes(new([changedAccess], now)).Entries.Single() is { Route: null, RouteNeedsReview: true },
    "Hold the Regicide model for review if the published charter unlock changes");
var quickOutline = reviewedRegicide.QuickGuideSections!;
var fullOutline = reviewedRegicide.Facts!.FullGuideSections!;
var newerRegicideGuide = reviewedRegicide with { GuideRevision = reviewedRegicide.GuideRevision + 1 };
var quickRouteChange = newerRegicideGuide with { QuickGuideSections = [.. quickOutline.Reverse()] };
var fullRouteChange = reviewedRegicide with
{
    Revision = reviewedRegicide.Revision + 1,
    Facts = reviewedRegicide.Facts with { FullGuideSections = [.. fullOutline.Skip(1)] }
};
var quickGuideFormatting = newerRegicideGuide with
{
    QuickGuideSections = [.. quickOutline.Select(title => title.ToUpperInvariant() + ".")]
};
var quickGuideReviewCatalogue = Catalogue.WithRoutes(catalogue with { Entries = [.. catalogue.Entries
    .Select(q => q.Key == reviewedRegicide.Key ? quickRouteChange : q)] });
var quickGuideReviewPlan = Planner.Build(quickGuideReviewCatalogue, packedTar, confirmedTar, now);
Check(quickOutline.Length > 1 && fullOutline.Length > 1 &&
    quickGuideReviewPlan.Unresolved.Any(p => p.Quest.Key == reviewedRegicide.Key &&
        p.Quest is { Route: null, RouteNeedsReview: true } && p.Quest.GuideRevision == newerRegicideGuide.GuideRevision &&
        p.Reason.Contains("needs route verification", StringComparison.Ordinal)) &&
    !quickGuideReviewPlan.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest.Key == reviewedRegicide.Key) &&
    Catalogue.WithRoutes(new([fullRouteChange], now)).Entries.Single() is { Route: null, RouteNeedsReview: true },
    "A changed full or quick guide outline holds existing Regicide checkpoints for review");
Check(Catalogue.WithRoutes(new([newerRegicideGuide, quickGuideFormatting], now)).Entries
        .All(q => q is { Route: not null, RouteNeedsReview: false }) &&
    Planner.Build(Catalogue.WithRoutes(catalogue with { Entries = [.. catalogue.Entries
        .Select(q => q.Key == reviewedRegicide.Key ? quickGuideFormatting : q)] }), packedTar, confirmedTar, now)
        .Trips.SelectMany(t => t.Objectives).First(o => o.Quest.Key == reviewedRegicide.Key).Stop.Key == "distil",
    "An editorial guide revision retains the reviewed model and resumes at the saved Chemist checkpoint");
var publishedLampQuest = catalogue.Entries.Single(q => q.Name == "Romeo & Juliet");
var changedLampQuest = publishedLampQuest with
{
    Revision = publishedLampQuest.Revision + 1,
    Facts = publishedLampQuest.Facts! with { ChoiceRewardSignatures = restrictedChoice.ChoiceRewardSignatures }
};
var rewardReviewProfile = early with { Quests = early.Quests with { Data =
    [new(publishedLampQuest.RuneLiteId!.Value, publishedLampQuest.Name, QuestState.IN_PROGRESS)] } };
var rewardReviewCatalogue = Catalogue.WithRoutes(new([changedLampQuest], now));
var rewardReviewPlan = Planner.Build(rewardReviewCatalogue, rewardReviewProfile, earlyPrefs, now);
Check(catalogue.Entries.Where(q => q.Route?.Lamp != null)
        .All(q => q.Facts?.ChoiceRewardSignatures is { Length: > 0 }) &&
    Catalogue.WithRoutes(new([publishedLampQuest with { Revision = changedLampQuest.Revision }], now))
        .Entries.Single().Route?.Lamp is { Xp: 500 } &&
    Catalogue.WithRoutes(new([changedLampQuest with { Facts = changedLampQuest.Facts! with
        { ChoiceRewardSignatures = null } }], now)).Entries.Single().RouteNeedsReview &&
    Catalogue.WithRoutes(new([guideEdit with { Facts = guideEdit.Facts! with
        { ChoiceRewardSignatures = originalChoice.ChoiceRewardSignatures } }], now)).Entries.Single().RouteNeedsReview &&
    rewardReviewPlan.Trips.Length == 0 &&
    rewardReviewPlan.NextGuide is { Quest.RouteNeedsReview: true, TrainingXpSaved: 0 },
    "A changed, new or unverified lamp reward sends the quest to its guide until the route is reviewed");
var alreadyFinishedTemple = abyssProfile with { Quests = abyssProfile.Quests with { Data =
    abyssProfile.Quests.Data!.Where(q => q.Name != "Enter the Abyss").Select(q => q with { State = QuestState.FINISHED }).ToArray() } };
Check(Planner.Build(abyssCatalogue, alreadyFinishedTemple, now: now, prefs: earlyPrefs).Unresolved.Length == 0,
    "A missing miniquest export does not become work once its dependent Cape quest is finished");

var deathPlateau = catalogue.Entries.Single(q => q.Name == "Death Plateau");
var trollStronghold = catalogue.Entries.Single(q => q.Name == "Troll Stronghold");
var trollRomance = catalogue.Entries.Single(q => q.Name == "Troll Romance");
var altarGate = new Quest("test:law-altar", "Law Altar access check", true, RuneLiteId: 20722,
    Route: new("Law Altar access check", [new("Attack", 15)], [], [],
        [new("enter", "Test", "Check access", Unlock: "Law Altar access")]));
var trollCatalogue = new Catalogue([deathPlateau, trollStronghold, trollRomance, altarGate], null);
int beforeTrollReward = Experience.At(28) - 2_000;
var trollProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!)
    {
        ["Agility"] = new(Experience.Level(beforeTrollReward), Experience.Level(beforeTrollReward), beforeTrollReward),
        ["Attack"] = new(1, 1, 0)
    } },
    Quests = early.Quests with { Data = trollCatalogue.Entries
        .Select(q => new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() },
    Bank = new([new(0, 2309, 10, "Bread"), new(1, 333, 10, "Trout")], now, "Ready"),
    Inventory = new([new(0, 995, 1_000, "Coins")], now, "Ready"),
    Equipment = new([new(10, 3105, 1, "Climbing boots")], now, "Ready")
};
var trollPrefs = earlyPrefs with { Ironman = true };
var trollPlan = Planner.Build(trollCatalogue, trollProfile, trollPrefs, now);
var trollStops = trollPlan.Trips.SelectMany(t => t.Objectives).ToArray();
int strongholdFinish = Array.FindIndex(trollStops, o => o.Quest == trollStronghold && o.Final);
Check(trollStops.First().Quest == deathPlateau && strongholdFinish >= 0 &&
    Array.FindIndex(trollStops, o => o.Quest == trollRomance) > strongholdFinish &&
    Array.FindIndex(trollStops, o => o.Quest == altarGate) > strongholdFinish &&
    Feasibility.Validate(trollPlan, trollProfile, trollPrefs, now, trollCatalogue).Length == 0,
    "Death Plateau and Troll Stronghold release the Attack, Law Altar and exact level-28 Agility gates");
var rationsTrip = trollPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "secret-path"));
var dadTrip = trollPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "dad"));
var rescueTrip = trollPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "prisoners"));
Check(rationsTrip.Supplies.Contains(new("Withdraw", "Bread", 10)) &&
    rationsTrip.Supplies.Contains(new("Withdraw", "Trout", 10)) &&
    rationsTrip.Supplies.Contains(new("Keep", "Combination", 1)) && rationsTrip.FreeSlots >= 4 &&
    dadTrip.Supplies.Contains(new("Keep equipped", "Climbing boots", 1)) &&
    rescueTrip.Objectives.Any(o => o.Stop.Key == "prison-key") &&
    rescueTrip.Supplies.All(l => l.Item != "Prison key"),
    "The Burthorpe route carry lists preserve the Combination and use equipped boots and the key found inside");
var underTrollGate = trollProfile with
{
    Stats = trollProfile.Stats with { Data = new(trollProfile.Stats.Data!)
        { ["Agility"] = new(14, 15, Experience.At(15) - 1) } }
};
var blockedTrolls = Planner.Build(trollCatalogue, underTrollGate, trollPrefs, now);
Check(blockedTrolls.Unresolved.Any(p => p.Quest == trollStronghold && p.Reason.Contains("Agility 15")) &&
    blockedTrolls.Trips.SelectMany(t => t.Objectives).All(o => o.Quest == deathPlateau),
    "The Troll Stronghold forecast uses base Agility and holds back downstream access");

var eadgar = catalogue.Entries.Single(q => q.Name == "Eadgar's Ruse");
var druidicRitual = catalogue.Entries.Single(q => q.Name == "Druidic Ritual");
var teleportItinerary = new Quest("test:teleport", "Teleport itinerary", true, Route:
    new("Teleport itinerary", [], [], [],
        [new("first", "Troll Stronghold", "Visit the kitchen"),
         new("law", "Burthorpe", "Use the last law rune", [new("Law rune", Stack: true)]),
         new("second", "Troll Stronghold", "Return to the kitchen")]));
var castXpGate = new Quest("test:teleport-xp", "Check the casting XP", true, Route:
    new("Check the casting XP", [new("Magic", 62)], [teleportItinerary.Name], [],
        [new("finish", "Troll Stronghold", "Confirm the next Magic level")]));
var teleportCatalogue = new Catalogue([eadgar, teleportItinerary, castXpGate], null);
var teleportProfile = advanced with
{
    Stats = advanced.Stats with { Data = new(advanced.Stats.Data!)
        { ["Magic"] = new(61, 61, Experience.At(62) - 68) } },
    Quests = advanced.Quests with { Data = [new(eadgar.RuneLiteId!.Value, eadgar.Name, QuestState.FINISHED),
        new(20724, teleportItinerary.Name, QuestState.NOT_STARTED), new(20725, castXpGate.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 554, 2, "Fire rune"), new(1, 563, 3, "Law rune")], now, "Ready"),
    Bank = new([], now, "Ready")
};
var teleportPrefs = advancedPrefs with { StandardSpellbook = true, ReserveSlots = 4 };
var teleportPlan = Planner.Build(teleportCatalogue, teleportProfile, teleportPrefs, now);
Check(teleportPlan.Trips is [var cast, var spendRune, var walkBack, var xpUnlocked] &&
    cast.Journey is { Spell: TravelSpell.Trollheim, Minutes: 2 } &&
    cast.Supplies.Contains(new("Keep", "Fire rune", 2)) && cast.Supplies.Contains(new("Keep", "Law rune", 2)) &&
    spendRune.Supplies.Contains(new("Keep", "Law rune", 1)) && walkBack.Journey is { Spell: TravelSpell.None } &&
    xpUnlocked.Objectives.Single().Quest == castXpGate &&
    Feasibility.Validate(teleportPlan, teleportProfile, teleportPrefs, now, teleportCatalogue).Length == 0,
    "Trollheim Teleport consumes two of each rune and its exact 68 Magic XP clears a later level gate");
var missingSpellRequirements = new[]
{
    (teleportProfile, teleportPrefs with { StandardSpellbook = false }),
    (teleportProfile with { Quests = teleportProfile.Quests with { Data = teleportProfile.Quests.Data![1..] } }, teleportPrefs),
    (teleportProfile with { Stats = teleportProfile.Stats with { Data = new(teleportProfile.Stats.Data!)
        { ["Magic"] = new(60, 61, Experience.At(61) - 1) } } }, teleportPrefs),
    (teleportProfile with { Inventory = new([new(0, 554, 2, "Fire rune")], now, "Ready") }, teleportPrefs)
};
Check(missingSpellRequirements.All(s =>
    Planner.Build(teleportCatalogue, s.Item1, s.Item2, now).Trips.All(t => t.Journey is { Spell: TravelSpell.None }) &&
    Feasibility.Validate(teleportPlan, s.Item1, s.Item2, now, teleportCatalogue)
        .Any(f => f.Contains("Travel leg mismatch", StringComparison.Ordinal))),
    "Replay rejects Trollheim Teleport without Eadgar's Ruse, base Magic, the standard spellbook or enough runes");
var bankedRunes = teleportProfile with
{
    Bank = teleportProfile.Bank with { Data = teleportProfile.Inventory.Data },
    Inventory = new([], now, "Ready")
};
var withBankedRunes = Planner.Build(teleportCatalogue, bankedRunes, teleportPrefs, now);
Check(withBankedRunes.Trips[0].Journey is { Spell: TravelSpell.Trollheim } && withBankedRunes.Trips[0].BankVisit &&
    withBankedRunes.Trips[0].Supplies.Contains(new("Withdraw", "Fire rune", 2)) &&
    withBankedRunes.Trips[0].Supplies.Contains(new("Withdraw", "Law rune", 2)) &&
    Planner.Build(teleportCatalogue, bankedRunes, teleportPrefs, now.AddDays(2)).Trips[0].Journey is { Spell: TravelSpell.None } &&
    Feasibility.Validate(withBankedRunes, bankedRunes, teleportPrefs, now, teleportCatalogue).Length == 0,
    "Only a fresh bank export can justify a rune withdrawal when it still saves time");
var heavyTeleport = teleportItinerary with { Route = teleportItinerary.Route! with
{
    Stops = [teleportItinerary.Route.Stops[0] with { Needs = [new("Lobster", 23)] }]
} };
var heavyCatalogue = new Catalogue([eadgar, heavyTeleport], null);
var packedProfile = bankedRunes with { Bank = bankedRunes.Bank with
    { Data = [.. bankedRunes.Bank.Data!, new(2, 379, 23, "Lobster")] } };
var packedWalk = Planner.Build(heavyCatalogue, packedProfile, teleportPrefs, now);
Check(packedWalk.Trips is [var packed] && packed.Journey is { Spell: TravelSpell.None } &&
    packed.Supplies.All(l => l.Item != "Law rune" && l.Item != "Fire rune") &&
    Feasibility.Validate(packedWalk, packedProfile, teleportPrefs, now, heavyCatalogue).Length == 0,
    "The 28-slot departure limit can make walking the only feasible way to reach Troll Stronghold");

var trollheimRewardGate = new Quest("test:trollheim", "Trollheim reward check", true, RuneLiteId: 20723,
    Route: new("Trollheim reward check", [new("Herblore", 35), new("Agility", 33), new("Magic", 61)], [], [],
        [new("arrive", "Troll Stronghold", "Check Trollheim access", Unlock: "Trollheim Teleport access")]));
var trollheimCatalogue = new Catalogue([druidicRitual, trollStronghold, eadgar, trollRomance, trollheimRewardGate], null);
var trollheimProfile = trollProfile with
{
    Stats = trollProfile.Stats with { Data = new(trollProfile.Stats.Data!)
        { ["Herblore"] = new(31, 31, Experience.At(31)), ["Agility"] = new(28, 28, Experience.At(28)),
          ["Magic"] = new(61, 61, Experience.At(61)) } },
    Quests = trollProfile.Quests with { Data = trollheimCatalogue.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name, q == druidicRitual || q == trollStronghold
            ? QuestState.FINISHED : QuestState.NOT_STARTED)).ToArray() },
    Bank = new([new(0, 1515, 1, "Yew logs"), new(1, 30, 1, "Bucket of wax")], now, "Ready")
};
var trollheim = Planner.Build(trollheimCatalogue, trollheimProfile, trollPrefs, now);
var trollheimStops = trollheim.Trips.SelectMany(t => t.Objectives).ToArray();
var introductions = trollheim.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "talk-to-ug"));
Check(introductions.Objectives.Select(o => o.Stop.Key).ToHashSet().SetEquals(["burntmeat", "talk-to-ug"]) &&
    introductions.Supplies.Count(l => l is { Action: "Keep equipped", Item: "Climbing boots" }) == 1 &&
    trollheim.Unresolved.Length == 0 && trollheim.TrainingXp == 0 &&
    trollheimStops.Last().Quest == trollheimRewardGate &&
    Feasibility.Validate(trollheim, trollheimProfile, trollPrefs, now, trollheimCatalogue).Length == 0,
    "The two Trollheim introductions share a trip and their final real rewards unlock the later gates");
var sledTrip = trollheim.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "waxed-sled"));
var mountainTrip = trollheim.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "trollweiss"));
var potionTrip = trollheim.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "goutweed"));
Check(sledTrip.Supplies.Contains(new("Withdraw", "Yew logs", 1)) &&
    !sledTrip.Supplies.Any(l => l.Item == "Maple logs") &&
    mountainTrip.Supplies.Contains(new("Keep", "Sled", 1)) &&
    potionTrip.Supplies.Contains(new("Keep", "Dirty robe", 1)) &&
    potionTrip.Supplies.Any(l => l is { Item: "Raw chicken", Quantity: 5 }) &&
    potionTrip.Supplies.Any(l => l is { Item: "Grain", Quantity: 10 }) &&
    trollheim.Trips.SelectMany(t => t.Supplies).All(l => l.Action != "Buy on GE"),
    "Trollheim carry lists use available yew, retain the sled and robe, and reserve the Ironman ingredient quantities");
var belowSledLevel = trollheimProfile with
{
    Stats = trollheimProfile.Stats with { Data = new(trollheimProfile.Stats.Data!)
        { ["Agility"] = new(27, 28, Experience.At(28) - 1) } }
};
var beforeDescent = Planner.Build(trollheimCatalogue, belowSledLevel, trollPrefs, now);
Check(beforeDescent.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == trollRomance)
        .Select(o => o.Stop.Key).SequenceEqual(["talk-to-ug", "waxed-sled"]) &&
    beforeDescent.NextTraining is { Quest: "Troll Romance", Skill: "Agility", Level: 28, Xp: 1 } &&
    Feasibility.Validate(beforeDescent, belowSledLevel, trollPrefs, now, trollheimCatalogue).Length == 0,
    "Troll Romance prepares the sled before asking for the one XP needed to start the descent");
var projectedDescent = Planner.Build(trollheimCatalogue, belowSledLevel, trollPrefs, now, projectTraining: true);
var trainingDeparture = projectedDescent.Trips.Single(t => t.TrainingBefore?.Length > 0);
Check(projectedDescent.Unresolved.Length == 0 && projectedDescent.TrainingXp == 1 &&
    trainingDeparture.Objectives.First().Stop.Key == "trollweiss" &&
    Feasibility.Validate(projectedDescent, belowSledLevel, trollPrefs, now, trollheimCatalogue).Length == 0 &&
    Feasibility.Validate(projectedDescent with
        { Trips = projectedDescent.Trips.Select(t => t == trainingDeparture ? t with { TrainingBefore = [] } : t).ToArray() },
        belowSledLevel, trollPrefs, now, trollheimCatalogue).Any(f => f.Contains("Troll Romance · Agility 28")),
    "Independent replay applies the checkpoint's training and rejects a descent that skips the gate");

var pieTrollheim = trollPrefs with { Unlocks = ["Boost Agility +5", "Boost Herblore +4"] };
var boostTrollheimProfile = trollheimProfile with
{
    Stats = trollheimProfile.Stats with { Data = new(trollheimProfile.Stats.Data!)
        { ["Herblore"] = new(27, 31, Experience.At(27)), ["Agility"] = new(23, 28, Experience.At(23)) } },
    Bank = trollheimProfile.Bank with { Data = [.. trollheimProfile.Bank.Data!,
        new(2, 19662, 1, "Botanical pie"), new(3, 7218, 1, "Summer pie")] }
};
var boostedTrollheim = Planner.Build(trollheimCatalogue, boostTrollheimProfile, pieTrollheim, now);
var boostDepartures = boostedTrollheim.Trips.Where(t => t.Supplies.Any(l =>
    l is { Action: "Withdraw", Item: "Botanical pie" or "Summer pie" })).ToArray();
Check(boostDepartures.Length == 2 &&
    boostDepartures.Single(t => t.Objectives.Any(o => o.Stop.Key == "sanfew")).Supplies.Contains(new("Withdraw", "Botanical pie", 1)) &&
    boostedTrollheim.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "goutweed")).Supplies
        .Contains(new("Keep", "Half a botanical pie", 1)) &&
    boostDepartures.Single(t => t.Objectives.Any(o => o.Stop.Key == "trollweiss")).Supplies.Contains(new("Withdraw", "Summer pie", 1)) &&
    boostedTrollheim.Trips.SelectMany(t => t.Objectives).Count(o => o.Final && (o.Quest == eadgar || o.Quest == trollRomance)) == 2 &&
    Feasibility.Validate(boostedTrollheim, boostTrollheimProfile, pieTrollheim, now, trollheimCatalogue).Length == 0,
    "One botanical pie covers both Herblore checks and its second bite stays on the carry list");

var repeatBite = new Supply("Botanical pie", Alternatives: ["Half a botanical pie"], Remainders:
    [new("Botanical pie", "Half a botanical pie"), new("Half a botanical pie", "Pie dish")]);
var biteReplayQuest = new Quest("test:pie-remainders", "Pie remainder case", true, RuneLiteId: 20725,
    Route: new("Pie remainder case", [], [], [],
        [new("eat-one", "Test", "Use the first bite", Needs: [repeatBite]),
         new("eat-two", "Test", "Use the second bite", Needs: [repeatBite]),
         new("return-dish", "Test", "Hand back the dish", Needs: [new("Pie dish")])]));
var biteCatalogue = new Catalogue([biteReplayQuest], null);
var biteProfile = boostTrollheimProfile with
{
    Quests = new([new(20725, biteReplayQuest.Name, QuestState.NOT_STARTED)], now, "Ready"),
    Inventory = new([], now, "Ready"),
    Bank = new([new(0, 19662, 1, "Botanical pie")], now, "Ready")
};
var bitePrefs = trollPrefs with { ReserveSlots = 27 };
var groupedBites = Planner.Build(biteCatalogue, biteProfile, bitePrefs, now);
Check(groupedBites.Trips is [{ Objectives.Length: 3, FreeSlots: 27 } groupedBiteTrip] &&
    groupedBiteTrip.Supplies.SequenceEqual([new("Withdraw", "Botanical pie", 1)]) &&
    Feasibility.Validate(groupedBites, biteProfile, bitePrefs, now, biteCatalogue).Length == 0,
    "Both bites and the resulting dish share one inventory slot and one departure");
var exportedHalf = biteProfile with
{
    Quests = new([new(20725, biteReplayQuest.Name, QuestState.IN_PROGRESS)], now, "Ready"),
    Inventory = new([new(0, 19664, 1, "Half a botanical pie")], now, "Ready")
};
var resumedBitePrefs = bitePrefs.WithCheckpoint(biteReplayQuest, 1, now);
var resumedBite = Planner.Build(biteCatalogue, exportedHalf, resumedBitePrefs, now);
Check(resumedBite.Trips is [{ Objectives.Length: 2, BankVisit: false } remainingBite] &&
    remainingBite.Supplies.SequenceEqual([new("Keep", "Half a botanical pie", 1)]) &&
    Feasibility.Validate(resumedBite, exportedHalf, resumedBitePrefs, now, biteCatalogue).Length == 0,
    "After a new export the half pie resumes from the saved checkpoint without withdrawing a full one");
var noPieStock = biteProfile with { Bank = new([], now, "Ready") };
var buyPiePrefs = bitePrefs with { Ironman = false };
var buyOnePie = Planner.Build(biteCatalogue, noPieStock, buyPiePrefs, now);
Check(buyOnePie.Trips.Single().Supplies.SequenceEqual([new("Buy on GE", "Botanical pie", 1)]) &&
    Feasibility.Validate(buyOnePie, noPieStock, buyPiePrefs, now, biteCatalogue).Length == 0,
    "The packed load buys a whole pie if neither a whole pie nor an owned half is available");
var boostRoundTrip = JsonSerializer.Deserialize<Plan>(JsonSerializer.Serialize(boostedTrollheim, ExportReader.Json), ExportReader.Json)!;
Check(Feasibility.Validate(boostRoundTrip, boostTrollheimProfile, pieTrollheim, now, trollheimCatalogue).Length == 0 &&
    Feasibility.Validate(boostRoundTrip, boostTrollheimProfile, trollPrefs, now, trollheimCatalogue)
        .Any(issue => issue.Contains("Herblore 31 required", StringComparison.Ordinal)),
    "The verifier reads boost supplies structurally and requires confirmation even if a temporary level is exported");
var shortOfPie = boostTrollheimProfile with { Stats = boostTrollheimProfile.Stats with
    { Data = new(boostTrollheimProfile.Stats.Data!) { ["Herblore"] = new(26, 31, Experience.At(27) - 1) } } };
var oneXpToPie = Planner.Build(trollheimCatalogue, shortOfPie, pieTrollheim, now, projectTraining: true);
var pieTraining = oneXpToPie.Trips.SelectMany(t => t.TrainingBefore ?? []).First(t => t.Quest == eadgar.Name);
Check(pieTraining is { Skill: "Herblore", Level: 27, Xp: 1 } &&
    Feasibility.Validate(oneXpToPie, shortOfPie, pieTrollheim, now, trollheimCatalogue).Length == 0,
    "A planned boost still requires the exact remaining base XP to reach its threshold");

var phasedQuest = new Quest("test:local-skill-gate", "Local checkpoint skill check", true, RuneLiteId: 20724,
    Route: new("Local checkpoint skill check", [], [], [new("Agility", 1000)],
        [new("prepare", "Test", "Prepare the equipment"),
            new("climb", "Test", "Use the equipment", Gates: [new("Agility", 28)])]));
var phasedCatalogue = new Catalogue([phasedQuest], null);
var phasedProfile = belowSledLevel with { Quests = belowSledLevel.Quests with
    { Data = [new(phasedQuest.RuneLiteId!.Value, phasedQuest.Name, QuestState.NOT_STARTED)] } };
var phased = Planner.Build(phasedCatalogue, phasedProfile, trollPrefs, now);
var phasedForecast = Planner.Build(phasedCatalogue, phasedProfile, trollPrefs, now, projectTraining: true);
Check(phased.Trips is [{ Objectives: [{ Stop.Key: "prepare" }] }] && phased.NextTraining?.Xp == 1 &&
    phasedForecast.Trips.Length == 2 && phasedForecast.Trips[1].TrainingBefore is [{ Xp: 1 }] &&
    Feasibility.Validate(phasedForecast, phasedProfile, trollPrefs, now, phasedCatalogue).Length == 0,
    "Same-destination batching stops at a skill gate and the quest cannot use its own reward to pass it");

var karamjaNames = new[] { "Druidic Ritual", "Jungle Potion", "Shilo Village" };
var karamjaRewardGate = new Quest("test:karamja-rewards", "Karamja reward gate", true, RuneLiteId: 20709,
    Route: new("Karamja reward gate", [new("Herblore", 9), new("Crafting", 25)], ["Shilo Village"], [],
        [new("arrival", "Tai Bwo Wannai", "Check access after the quest", Unlock: "Shilo Village access")]));
var karamjaCatalogue = new Catalogue(
    [.. catalogue.Entries.Where(q => karamjaNames.Contains(q.Name)), karamjaRewardGate], null);
var karamjaProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!) {
        ["Herblore"] = new(1, 1, 0), ["Crafting"] = new(20, 20, Experience.At(20)),
        ["Agility"] = new(32, 32, Experience.At(32)) } },
    Quests = early.Quests with { Data = karamjaCatalogue.Entries
        .Select(q => new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() }
};
var karamjaPrefs = earlyPrefs with { Ironman = true };
var karamja = Planner.Build(karamjaCatalogue, karamjaProfile, karamjaPrefs, now, projectTraining: true);
var karamjaStops = karamja.Trips.SelectMany(t => t.Objectives).ToArray();
Check(karamja.Unresolved.Length == 0 && karamja.TrainingXp == 0 &&
    karamjaStops.Where(o => o.Final).Select(o => o.Quest.Name).SequenceEqual([.. karamjaNames, karamjaRewardGate.Name]) &&
    Feasibility.Validate(karamja, karamjaProfile, karamjaPrefs, now, karamjaCatalogue).Length == 0,
    "Druidic Ritual and the Karamja quests release the Herblore, Crafting and Shilo access gates in order");
var rashiliyia = karamja.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "rashiliyia"));
var zadimus = karamja.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "zadimus"));
Check(zadimus.Supplies.Any(l => l is { Item: "Lit torch", Quantity: 1 }) &&
    rashiliyia.BankVisit && rashiliyia.Supplies.Any(l => l is { Item: "Bones", Quantity: 3 }) &&
    rashiliyia.Supplies.Any(l => l is { Action: "Keep", Item: "Locating crystal" }) &&
    rashiliyia.Supplies.Any(l => l is { Action: "Keep", Item: "Beads of the Dead" }) &&
    karamja.Trips.SelectMany(t => t.Supplies).All(l => l.Action != "Buy on GE"),
    "Ironman Shilo route accounts for the light, final fight supplies and items carried between tombs");
var preShiloFinish = karamjaProfile with { Quests = karamjaProfile.Quests with
    { Data = karamjaProfile.Quests.Data!.Where(q => q.Name != "Shilo Village").ToArray() } };
Check(Planner.Build(karamjaCatalogue, preShiloFinish, karamjaPrefs, now)
    .Unresolved.Any(p => p.Quest == karamjaRewardGate),
    "A missing Shilo quest state leaves the reward and access gate unresolved");
var shilo = karamjaCatalogue.Entries.Single(q => q.Name == "Shilo Village");
var beforeCairn = karamjaProfile with
{
    Stats = karamjaProfile.Stats with { Data = new(karamjaProfile.Stats.Data!)
        { ["Agility"] = new(31, 31, Experience.At(32) - 1) } }
};
var shiloPreparation = Planner.Build(karamjaCatalogue, beforeCairn, karamjaPrefs, now);
Check(shiloPreparation.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == shilo)
        .Select(o => o.Stop.Key).SequenceEqual(["wampum-belt", "zadimus"]) &&
    shiloPreparation.NextTraining is { Quest: "Shilo Village", Skill: "Agility", Xp: 1 } &&
    Feasibility.Validate(shiloPreparation, beforeCairn, karamjaPrefs, now, karamjaCatalogue).Length == 0,
    "Shilo Village can finish the first excavation before the Cairn Isle skill gates apply");
var afterCairn = beforeCairn with { Quests = beforeCairn.Quests with { Data = beforeCairn.Quests.Data!.Select(q =>
    q.Name == "Shilo Village" ? q with { State = QuestState.IN_PROGRESS } : q).ToArray() } };
var afterCairnPrefs = karamjaPrefs.WithCheckpoint(shilo, 3, now);
var shiloResume = Planner.Build(karamjaCatalogue, afterCairn, afterCairnPrefs, now);
Check(shiloResume.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == shilo)
        .Select(o => o.Stop.Key).SequenceEqual(["rashiliyia"]) && shiloResume.NextTraining == null &&
    Feasibility.Validate(shiloResume, afterCairn, afterCairnPrefs, now, karamjaCatalogue).Length == 0,
    "Resuming after Cairn Isle drops the Agility gate while retaining the final Crafting gate");
var halfPieProfile = beforeCairn with { Bank = beforeCairn.Bank with
    { Data = [new(0, 7220, 1, "Half a summer pie")] } };
var shiloPiePrefs = karamjaPrefs with { Unlocks = ["Boost Agility +5"] };
var shiloPie = Planner.Build(karamjaCatalogue, halfPieProfile, shiloPiePrefs, now);
Check(shiloPie.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "bervirius")).Supplies
        .Contains(new("Withdraw", "Half a summer pie", 1)) &&
    shiloPie.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest == shilo && o.Final) &&
    Feasibility.Validate(shiloPie, halfPieProfile, shiloPiePrefs, now, karamjaCatalogue).Length == 0,
    "The Cairn Isle entrance uses an owned half pie and leaves the Crafting check at base level");

var lostCity = catalogue.Entries.Single(q => q.Name == "Lost City");
var fairytale = catalogue.Entries.Single(q => q.Name == "Fairytale I - Growing Pains");
var natureSpirit = catalogue.Entries.Single(q => q.Name == "Nature Spirit");
var zanarisRewardCheck = new Quest("test:zanaris", "Zanaris reward check", true,
    Route: new("Zanaris reward check", [new("Crafting", 32), new("Woodcutting", 37)], [], [],
        [new("check", "Zanaris", "Check city access and reward XP", Unlock: "Zanaris access")]));
var zanarisCatalogue = new Catalogue([lostCity, fairytale, natureSpirit, zanarisRewardCheck], null);
var zanarisProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!)
    {
        ["Crafting"] = new(31, 31, Experience.At(32) - 1500),
        ["Woodcutting"] = new(36, 36, Experience.At(37) - 1500)
    } },
    Quests = early.Quests with { Data = [
        new(lostCity.RuneLiteId!.Value, lostCity.Name, QuestState.NOT_STARTED),
        new(fairytale.RuneLiteId!.Value, fairytale.Name, QuestState.NOT_STARTED),
        new(natureSpirit.RuneLiteId!.Value, natureSpirit.Name, QuestState.FINISHED),
        new(20737, zanarisRewardCheck.Name, QuestState.NOT_STARTED)] },
    Inventory = new([], now, "Ready"),
    Bank = new([new(0, 946, 1, "Knife")], now, "Ready")
};
var zanarisPlan = Planner.Build(zanarisCatalogue, zanarisProfile, earlyPrefs, now);
var zanarisStops = zanarisPlan.Trips.SelectMany(t => t.Objectives).ToArray();
int zanarisIndex = Array.FindIndex(zanarisStops, o => o.Stop.Key == "zanaris");
Check(zanarisStops.Where(o => o.Quest == lostCity).Select(o => o.Stop.Key)
        .SequenceEqual(["shamus", "dramen-branch", "dramen-staff", "zanaris"]) &&
    zanarisStops.Single(o => o.Stop.Key == "dramen-branch").GuideHandoff &&
    zanarisIndex >= 0 && Array.FindIndex(zanarisStops, o => o.Quest == zanarisRewardCheck) > zanarisIndex &&
    Array.FindIndex(zanarisStops, o => o.Quest == fairytale) > zanarisIndex &&
    zanarisPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "dramen-staff")).Supplies
        .Contains(new("Withdraw", "Knife", 1)) &&
    zanarisPlan.Trips.SelectMany(t => t.Supplies).All(l => l.Action is "Keep" or "Withdraw") &&
    zanarisPlan.TrainingXp == 0 && Feasibility.Validate(zanarisPlan, zanarisProfile, earlyPrefs, now, zanarisCatalogue).Length == 0,
    "Lost City takes the branch and staff through the route, then completes before granting access and XP");
var lowWoodcutting = zanarisProfile with { Stats = zanarisProfile.Stats with
    { Data = new(zanarisProfile.Stats.Data!) { ["Woodcutting"] = new(35, 36, Experience.At(36) - 1) } } };
var lostCityStart = Planner.Build(zanarisCatalogue, lowWoodcutting, earlyPrefs, now);
Check(lostCityStart.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == lostCity).Select(o => o.Stop.Key)
        .SequenceEqual(["shamus"]) &&
    lostCityStart.NextTraining is { Quest: "Lost City", Skill: "Woodcutting", Xp: 1 } &&
    !lostCityStart.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest == fairytale || o.Quest == zanarisRewardCheck),
    "Lost City can start without the Woodcutting gate and its own reward cannot get past that gate");
var lostCityBoosts = earlyPrefs with { Unlocks = ["Boost Woodcutting +1", "Boost Crafting +4"] };
var lowCrafting = lowWoodcutting with
{
    Stats = lowWoodcutting.Stats with { Data = new(lowWoodcutting.Stats.Data!) { ["Crafting"] = new(27, 27, Experience.At(27)) } },
    Bank = new([new(0, 946, 1, "Knife"), new(1, 21690, 1, "Mushroom pie")], now, "Ready")
};
var boostedLostCity = Planner.Build(zanarisCatalogue, lowCrafting, lostCityBoosts, now);
Check(boostedLostCity.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "dramen-branch"))
        .Supplies.Contains(new("Buy on GE", "Axeman's folly", 2)) &&
    boostedLostCity.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "dramen-staff"))
        .Supplies.Contains(new("Withdraw", "Mushroom pie", 1)) &&
    boostedLostCity.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest == lostCity && o.Final) &&
    Feasibility.Validate(boostedLostCity, lowCrafting, lostCityBoosts, now, zanarisCatalogue).Length == 0,
    "Confirmed Lost City boosts pack the two drinks and one pie at the matching stops");
var afterStaff = lowCrafting with
{
    Quests = lowCrafting.Quests with { Data = lowCrafting.Quests.Data!.Select(q => q.Name == lostCity.Name
        ? q with { State = QuestState.IN_PROGRESS } : q).ToArray() },
    Equipment = new([new(3, 772, 1, "Dramen staff")], now, "Ready")
};
var afterStaffPrefs = earlyPrefs.WithCheckpoint(lostCity, 3, now);
var afterStaffPlan = Planner.Build(zanarisCatalogue, afterStaff, afterStaffPrefs, now);
Check(afterStaffPlan.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == lostCity).Select(o => o.Stop.Key)
        .SequenceEqual(["zanaris"]) &&
    afterStaffPlan.Trips.Single(t => t.Objectives.Any(o => o.Quest == lostCity)).Supplies
        .Contains(new("Keep equipped", "Dramen staff", 1)) &&
    Feasibility.Validate(afterStaffPlan, afterStaff, afterStaffPrefs, now, zanarisCatalogue).Length == 0,
    "A saved staff checkpoint uses equipped gear and skips the Entrana and carving gates");

var merlinsCrystal = catalogue.Entries.Single(q => q.Name == "Merlin's Crystal");
var holyGrail = catalogue.Entries.Single(q => q.Name == "Holy Grail");
var camelotRewardCheck = new Quest("test:camelot", "Camelot reward check", true,
    Route: new("Camelot reward check", [new("Firemaking", 10), new("Defence", 40), new("Prayer", 35)], [], [],
        [new("check", "Camelot", "Check the completed rewards", Unlock: "Fisher Realm access")], MinPoints: 8));
var camelotCatalogue = new Catalogue([merlinsCrystal, holyGrail, camelotRewardCheck], null);
var camelotProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!)
    {
        ["Attack"] = new(20, 20, Experience.At(20)),
        ["Firemaking"] = new(2, 2, Experience.At(10) - 1000),
        ["Defence"] = new(34, 34, Experience.At(40) - 15300),
        ["Prayer"] = new(28, 28, Experience.At(35) - 11000)
    } },
    Quests = early.Quests with { Data = [
        new(merlinsCrystal.RuneLiteId!.Value, merlinsCrystal.Name, QuestState.NOT_STARTED),
        new(holyGrail.RuneLiteId!.Value, holyGrail.Name, QuestState.NOT_STARTED),
        new(20739, camelotRewardCheck.Name, QuestState.NOT_STARTED)] },
    Inventory = new([], now, "Ready"),
    Equipment = new([], now, "Ready"),
    Bank = new([new(0, 2309, 1, "Bread"), new(1, 590, 1, "Tinderbox")], now, "Ready")
};
var camelotPlan = Planner.Build(camelotCatalogue, camelotProfile, earlyPrefs, now);
var camelotStops = camelotPlan.Trips.SelectMany(t => t.Objectives).ToArray();
Check(camelotStops.Where(o => o.Final).Select(o => o.Quest).SequenceEqual([merlinsCrystal, holyGrail, camelotRewardCheck]) &&
    camelotPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "high-priest")).Supplies
        .Contains(new("Deposit", "Excalibur", 1)) &&
    camelotPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "fisher-king")).Supplies
        .Contains(new("Withdraw", "Excalibur", 1)) &&
    camelotPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "percival")).Supplies
        .Contains(new("Keep", "Magic whistle", 2)) &&
    camelotPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "retrieve-grail")).Supplies
        .Contains(new("Keep", "Magic whistle", 1)) &&
    camelotPlan.TrainingXp == 0 && camelotPlan.NextTraining == null &&
    camelotPlan.Trips.SelectMany(t => t.Lamps ?? []).Count() == 0 &&
    Feasibility.Validate(camelotPlan, camelotProfile, earlyPrefs, now, camelotCatalogue).Length == 0,
    "Camelot replay preserves Excalibur and both whistles and awards the exact completion XP and points");
var lowCamelotAttack = camelotProfile with { Stats = camelotProfile.Stats with
    { Data = new(camelotProfile.Stats.Data!) { ["Attack"] = new(19, 22, Experience.At(20) - 1) } } };
var gatedGrail = Planner.Build(camelotCatalogue, lowCamelotAttack, earlyPrefs, now);
Check(gatedGrail.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == holyGrail).Select(o => o.Stop.Key)
        .SequenceEqual(["grail-start", "high-priest", "galahad", "magic-whistles"]) &&
    gatedGrail.NextTraining is { Quest: "Holy Grail", Skill: "Attack", Xp: 1 } &&
    Feasibility.Validate(gatedGrail, lowCamelotAttack, earlyPrefs, now, camelotCatalogue).Length == 0,
    "Prepare the Holy Grail route below Attack 20 without trusting a boost or blocking Merlin's Crystal");
var afterFisherKing = lowCamelotAttack with
{
    Quests = lowCamelotAttack.Quests with { Data = [new(merlinsCrystal.RuneLiteId!.Value, merlinsCrystal.Name, QuestState.FINISHED),
        new(holyGrail.RuneLiteId!.Value, holyGrail.Name, QuestState.IN_PROGRESS),
        new(20739, camelotRewardCheck.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 16, 1, "Magic whistle")], now, "Ready")
};
var afterFisherPrefs = earlyPrefs.WithCheckpoint(holyGrail, 5, now);
var resumedGrail = Planner.Build(camelotCatalogue, afterFisherKing, afterFisherPrefs, now);
Check(resumedGrail.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == holyGrail)
        .Select(o => o.Stop.Key).SequenceEqual(["gold-feather", "percival", "retrieve-grail", "grail-report"]) &&
    resumedGrail.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "percival")).Supplies
        .Contains(new("Obtain elsewhere", "Magic whistle", 1)) &&
    resumedGrail.Trips.SelectMany(t => t.Supplies).All(l => l.Item != "Excalibur") &&
    Feasibility.Validate(resumedGrail, afterFisherKing, afterFisherPrefs, now, camelotCatalogue).Length == 0,
    "Resuming after the Fisher King skips the Titan and flags the missing second whistle before Percival");

var morytaniaNames = new[] { "The Restless Ghost", "Priest in Peril", "Nature Spirit", "Ghosts Ahoy", "Making History" };
var morytaniaCatalogue = new Catalogue(catalogue.Entries.Where(q => morytaniaNames.Contains(q.Name)).ToArray(), null);
var morytaniaProfile = advanced with
{
    Stats = advanced.Stats with { Data = new Dictionary<string, Stat>(advanced.Stats.Data!)
        { ["Cooking"] = new(20, 20, Experience.At(20)) } },
    Quests = advanced.Quests with { Data = morytaniaCatalogue.Entries
        .Select(q => new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() },
    Bank = advanced.Bank with { Data = [new(0, 1436, 50, "Rune essence")] }
};
var morytania = Planner.Build(morytaniaCatalogue, morytaniaProfile, advancedPrefs, now);
var morytaniaStops = morytania.Trips.SelectMany(t => t.Objectives).ToArray();
var priestLoads = morytania.Trips.Where(t => t.Objectives.Any(o => o.Stop.Key.StartsWith("essence-", StringComparison.Ordinal))).ToArray();
Check(morytania.Unresolved.Length == 0 && priestLoads.Length == 3 &&
    priestLoads.SelectMany(t => t.Supplies).Where(l => l.Action == "Withdraw" && l.Item == "Rune essence")
        .Select(l => l.Quantity).SequenceEqual([20, 20, 10]) &&
    Array.FindIndex(morytaniaStops, o => o.Quest.Name == "Priest in Peril" && o.Final) <
        Array.FindIndex(morytaniaStops, o => o.Quest.Name == "Nature Spirit") &&
    Feasibility.Validate(morytania, morytaniaProfile, advancedPrefs, now, morytaniaCatalogue).Length == 0,
    "Priest in Peril delivers all 50 unnoted essence in legal loads before dependent Morytania work");
var mixedEssenceProfile = morytaniaProfile with
{
    Inventory = morytaniaProfile.Inventory with
        { Data = Enumerable.Range(0, 4).Select(slot => new Item(slot, 7936, 1, "Pure essence")).ToArray() },
    Bank = morytaniaProfile.Bank with { Data = [new(0, 1436, 12, "Rune essence"), new(1, 7936, 34, "Pure essence")] }
};
var mixedEssence = Planner.Build(morytaniaCatalogue, mixedEssenceProfile, advancedPrefs, now);
var mixedLoads = mixedEssence.Trips.Where(t => t.Objectives.Any(o => o.Stop.Key.StartsWith("essence-", StringComparison.Ordinal)))
    .Select(t => t.Supplies.Where(l => l.Item is "Rune essence" or "Pure essence").ToArray()).ToArray();
Check(mixedLoads.Length == 3 && mixedLoads.Select(lines => lines.Sum(l => l.Quantity)).SequenceEqual([20, 20, 10]) &&
    mixedLoads[0].Contains(new Line("Keep", "Pure essence", 4)) &&
    mixedLoads.SelectMany(l => l).All(l => l.Action is "Keep" or "Withdraw") &&
    Feasibility.Validate(mixedEssence, mixedEssenceProfile, advancedPrefs, now, morytaniaCatalogue).Length == 0,
    "Priest in Peril uses carried pure essence and both bank stacks without sourcing extra essence");
var priest = morytaniaCatalogue.Entries.Single(q => q.Name == "Priest in Peril");
var priestCatalogue = new Catalogue([priest], null);
var underway = mixedEssenceProfile with { Quests = mixedEssenceProfile.Quests with
    { Data = [new(priest.RuneLiteId!.Value, priest.Name, QuestState.IN_PROGRESS)] } };
var confirmedDelivery = advancedPrefs.WithDelivery(priest, 17, now);
var reopenedDelivery = JsonSerializer.Deserialize<Preferences>(
    JsonSerializer.Serialize(confirmedDelivery, ExportReader.Json), ExportReader.Json)! with { ReserveSlots = 16 };
var resized = Planner.Build(priestCatalogue, underway, reopenedDelivery, now);
var legacyDelivery = advancedPrefs.WithCheckpoint(priest, 3, now) with { ReserveSlots = 16 };
var migrated = Planner.Build(priestCatalogue, underway, legacyDelivery, now);
var freshDelivery = Planner.Build(priestCatalogue, underway,
    reopenedDelivery.WithCheckpoint(priest, 2, now), now);
var roomyPrefs = reopenedDelivery.WithCheckpoint(priest, 2, now) with { ReserveSlots = 3 };
var roomyDelivery = Planner.Build(priestCatalogue, underway, roomyPrefs, now);
Check(resized.Trips.SelectMany(t => t.Objectives).Select(o => o.Stop.DeliveredAfter).SequenceEqual([29, 41, 50]) &&
    resized.Trips.All(trip => trip.FreeSlots >= 16) &&
    resized.Trips.SelectMany(t => t.Objectives).Where(o => o.Final).Single().Stop.DeliveredAfter == 50 &&
    Feasibility.Validate(resized, underway, reopenedDelivery, now, priestCatalogue).Length == 0 &&
    migrated.Trips.SelectMany(t => t.Objectives).Select(o => o.Stop.DeliveredAfter).SequenceEqual([32, 44, 50]) &&
    Feasibility.Validate(migrated, underway, legacyDelivery, now, priestCatalogue).Length == 0 &&
    freshDelivery.Trips.First().Objectives.Single().Stop.DeliveredAfter == 12 &&
    roomyDelivery.Trips.SelectMany(t => t.Objectives).Select(o => o.Stop.DeliveredAfter).SequenceEqual([25, 50]) &&
    Feasibility.Validate(roomyDelivery, underway, roomyPrefs, now, priestCatalogue).Length == 0,
    "Resize essence loads around the reported total, migrate old checkpoints and use two loads when 25 slots fit");

var essence = new Supply("Rune essence", 10, Alternatives: ["Pure essence"], MixAlternatives: true);
var groupedDelivery = new Quest("test:mixed-essence", "Mixed deliveries", true, Route:
    new("Mixed deliveries", [], [], [], [new("first", "Paterdomus", "Deliver ten", Needs: [essence]),
        new("second", "Paterdomus", "Deliver the remaining ten", Needs: [essence])]));
var groupedDeliveryCatalogue = new Catalogue([groupedDelivery], null);
var groupedDeliveryProfile = mixedEssenceProfile with
{
    Quests = mixedEssenceProfile.Quests with { Data = [new(20713, groupedDelivery.Name, QuestState.NOT_STARTED)] },
    Inventory = mixedEssenceProfile.Inventory with { Data = [] },
    Bank = mixedEssenceProfile.Bank with { Data = [new(0, 1436, 7, "Rune essence"), new(1, 7936, 13, "Pure essence")] }
};
var groupedEssence = Planner.Build(groupedDeliveryCatalogue, groupedDeliveryProfile, advancedPrefs, now);
Check(groupedEssence.Trips is [var groupedLoad] && groupedLoad.Objectives.Length == 2 &&
    groupedLoad.Supplies.SequenceEqual([new("Withdraw", "Rune essence", 7), new("Withdraw", "Pure essence", 13)]) &&
    Feasibility.Validate(groupedEssence, groupedDeliveryProfile, advancedPrefs, now, groupedDeliveryCatalogue).Length == 0,
    "Mixed requirements in a grouped trip reserve each bank unit only once");

var onlyMakingHistory = morytaniaProfile with { Quests = morytaniaProfile.Quests with { Data = morytaniaProfile.Quests.Data!
    .Select(q => q.Name == "Making History" ? q : q with { State = QuestState.FINISHED }).ToArray() } };
var portEntry = Planner.Build(morytaniaCatalogue, onlyMakingHistory, advancedPrefs, now)
    .Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "droalak"));
var gateStillCharged = onlyMakingHistory with { Quests = onlyMakingHistory.Quests with
    { Data = onlyMakingHistory.Quests.Data!.Where(q => q.Name != "Ghosts Ahoy").ToArray() } };
Check(portEntry.Supplies.All(l => l.Item != "Ecto-token") &&
    Planner.Build(morytaniaCatalogue, gateStillCharged, advancedPrefs, now)
        .Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "droalak"))
        .Supplies.Any(l => l.Item == "Ecto-token" && l.Quantity == 2),
    "Completing Ghosts Ahoy removes the two-token gate fee from the Making History carry list");

var lateQuest = new Quest("test:farming", "Synthetic farming gate", true, Route:
    new("Synthetic farming gate", [new("Farming", 66)], [], [], [new("done","Test","Complete")]));
var xpCatalogue = new Catalogue([.. catalogue.Entries, lateQuest], null);
var modified = advanced with { Quests = advanced.Quests with { Data = [.. advanced.Quests.Data!, new(20001, lateQuest.Name, QuestState.NOT_STARTED)] } };
var xpPlan = Planner.Build(xpCatalogue, modified, advancedPrefs, now);
var seq = xpPlan.Trips.SelectMany(t => t.Objectives).ToArray();
var wgs = seq.Where(o => o.Quest.Name == "While Guthix Sleeps").ToArray();
Check(wgs.Select(o => o.Stop.Key).SequenceEqual(
        new[] { "guide", "movario-notes", "fellowship", "recruitment", "fortress", "chasm", "idria" }) &&
    wgs.All(o => o.GuideHandoff) && wgs[..^1].All(o => !o.Final) && wgs[^1].Final &&
    Array.IndexOf(seq, wgs[^1]) < Array.FindIndex(seq, o => o.Quest.Key == lateQuest.Key),
    "WGS reward unlocks a later Farming gate only after the final guide checkpoint");
var chasm = xpPlan.Trips.Single(t => t.Objectives.Contains(wgs[^2]));
var finale = xpPlan.Trips.Single(t => t.Objectives.Contains(wgs[^1]));
Check(chasm.Supplies.Count(l => l.Action == "Keep" && l.Item.StartsWith("Dark squall ", StringComparison.Ordinal)) == 3 &&
    chasm.Supplies.Any(l => l.Item == "Sapphire lantern") && finale.BankVisit && wgs[^1].Stop.ExitRegion == "Falador" &&
    finale.Supplies.Any(l => l.Item == "Sapphire lantern" && l.Action == "Keep"),
    "Reuse the lantern after banking for the final fights and record the return to Falador");
Check(Feasibility.Validate(xpPlan, modified, advancedPrefs, now, xpCatalogue).Length == 0, "XP route replay");
var fortressQuest = wgs[0].Quest;
var fortressCatalogue = new Catalogue([fortressQuest, .. catalogue.Entries
    .Where(q => fortressQuest.Route!.Requires.Contains(q.Name))], null);
var fortressProfile = modified with
{
    Quests = modified.Quests with { Data = modified.Quests.Data!.Select(q => q.Name == fortressQuest.Name
        ? q with { State = QuestState.IN_PROGRESS } : q).ToArray() },
    Inventory = new([new(0, 554, 30, "Fire rune")], now, "Ready"),
    Bank = new([new(0, 567, 1, "Unpowered orb"), new(1, 564, 3, "Cosmic rune")], now, "Ready")
};
var fortressPrefs = advancedPrefs.WithCheckpoint(fortressQuest, 4, now);
var fortressPlan = Planner.Build(fortressCatalogue, fortressProfile, fortressPrefs, now);
var fortressTrip = fortressPlan.Trips.Single(t => t.Objectives.Any(o => o.Quest == fortressQuest && o.Stop.Key == "fortress"));
Check(fortressTrip.Supplies.SequenceEqual([
        new("Withdraw", "Unpowered orb", 1), new("Keep", "Fire rune", 30), new("Withdraw", "Cosmic rune", 3)]) &&
    fortressTrip.FreeSlots == 16 &&
    Feasibility.Validate(fortressPlan, fortressProfile, fortressPrefs, now, fortressCatalogue).Length == 0,
    "The fortress reserves one complete charge spell using owned elemental runes and sources the teleorb runes inside");
var robeReuse = new Quest("test:robe-reuse", "Banked robe check", true,
    Route: new("Banked robe check", [], [fortressQuest.Name], [], [
        new("verify", "Falador", "Retrieve the robe",
            [new("Dark squall robe bottom", Ge: false, Consume: false, Worn: true)])]));
var combatCatalogue = fortressCatalogue with { Entries = [.. fortressCatalogue.Entries, robeReuse] };
var combatProfile = fortressProfile with
{
    Quests = fortressProfile.Quests with { Data = [.. fortressProfile.Quests.Data!,
        new(20738, robeReuse.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 4702, 1, "Sapphire lantern"), new(1, 29566, 1, "Dark squall hood"),
        new(2, 29568, 1, "Dark squall robe top")], now, "Ready"),
    Equipment = new([new(7, 29570, 1, "Dark squall robe bottom")], now, "Ready"),
    Bank = fortressProfile.Bank with { Time = now.AddDays(-1) }
};
var combatPrefs = advancedPrefs.WithCheckpoint(fortressQuest, 6, now);
var combatPlan = Planner.Build(combatCatalogue, combatProfile, combatPrefs, now);
Check(combatPlan.Trips is [var combatTrip, var reuseTrip] && combatTrip.BankVisit && combatTrip.FreeSlots == 27 &&
    combatTrip.Supplies.SequenceEqual([new("Deposit", "Dark squall hood", 1),
        new("Deposit", "Dark squall robe top", 1), new("Deposit equipped", "Dark squall robe bottom", 1),
        new("Keep", "Sapphire lantern", 1)]) &&
    reuseTrip.Supplies.SequenceEqual([new("Withdraw", "Dark squall robe bottom", 1)]) &&
    Feasibility.Validate(combatPlan, combatProfile, combatPrefs, now, combatCatalogue).Length == 0,
    "Bank carried and equipped robes for combat and retain the deposits even with an old bank export");
var oldCombatEquipment = combatProfile with
    { Equipment = combatProfile.Equipment with { Message = "Previous RuneLite session" } };
var unknownEquipmentPlan = Planner.Build(combatCatalogue, oldCombatEquipment, combatPrefs, now);
Check(unknownEquipmentPlan.Trips is [var uncertainCombat, var uncertainReuse] &&
    uncertainCombat.Supplies.All(l => l.Action != "Deposit equipped") &&
    uncertainReuse.Supplies.SequenceEqual([new("Unknown / verify", "Dark squall robe bottom", 1)]),
    "Banking cannot claim equipped items from a previous RuneLite session");
var stretchQuest = lateQuest with
{
    Key = "test:stretch", Name = "Later farming training",
    Route = lateQuest.Route! with { Gates = [new("Farming", 70)], Rewards = [new("Farming", 100_000)] }
};
var stretchCatalogue = xpCatalogue with { Entries = [.. xpCatalogue.Entries, stretchQuest] };
var stretchProfile = modified with { Quests = modified.Quests with
    { Data = [.. modified.Quests.Data!, new(20002, stretchQuest.Name, QuestState.NOT_STARTED)] } };
var farmingPrefs = advancedPrefs with { PrioritySkills = ["Farming"] };
var projected = Planner.Build(stretchCatalogue, stretchProfile, farmingPrefs, now, projectTraining: true);
var stretchTrip = projected.Trips.Single(t => t.Objectives.Any(o => o.Quest.Key == stretchQuest.Key));
var farmingLamps = projected.Trips.TakeWhile(t => t != stretchTrip).SelectMany(t => t.Lamps ?? [])
    .Where(l => l.Skill == "Farming").ToArray();
Check(farmingLamps.Select(l => l.Xp).Order().SequenceEqual([300, 500, 500]) &&
    farmingLamps.Any(l => l.QuestKey == catalogue.Entries.Single(q => q.Name == "Ernest the Chicken").Key),
    "All three early general-purpose lamps are included in the later Farming forecast");
var deficit = Experience.At(70) - stretchProfile.Stats.Data!["Farming"].Experience - 75_000 - 1_300;
Check(stretchTrip.TrainingBefore is [var target] && target.Xp == deficit &&
    Feasibility.Validate(projected, stretchProfile, farmingPrefs, now, stretchCatalogue).Length == 0 &&
    Planner.Build(stretchCatalogue, stretchProfile, farmingPrefs, now).Unresolved.Any(p => p.Quest.Key == stretchQuest.Key),
    "Forecast trains only for the actual XP deficit after WGS rewards, with no credit for the gated quest's own reward");
var forged = projected with { Trips = projected.Trips.Select(t => t == stretchTrip
    ? t with { TrainingBefore = [t.TrainingBefore![0] with { Xp = deficit - 1 }] } : t).ToArray() };
Check(Feasibility.Validate(forged, stretchProfile, farmingPrefs, now, stretchCatalogue)
    .Any(issue => issue.Contains("Invalid training projection", StringComparison.Ordinal)),
    "Replay rejects a forged training amount");
var longTrainingQuest = new Quest("test:two-gates", "Quest with two training gates", true, RuneLiteId: 20714,
    Route: new("Quest with two training gates", [new("Attack", 65), new("Cooking", 20)], [], [],
        [new("finish", "Test", "Complete")]));
var shortTrainingQuest = new Quest("test:one-gate", "Quest with a reward after short training", true, RuneLiteId: 20715,
    Route: new("Quest with a reward after short training", [new("Crafting", 10)], [],
        [new("Attack", 1), new("Cooking", Experience.At(20))], [new("finish", "Test", "Complete")]));
var guildQuest = new Quest("test:guild", "Warriors’ Guild access check", true, RuneLiteId: 20716,
    Route: new("Warriors’ Guild access check", [], [], [],
        [new("enter", "Burthorpe", "Enter the guild", Unlock: "Warriors’ Guild access")]));
var trainingCatalogue = new Catalogue([longTrainingQuest, shortTrainingQuest, guildQuest], null);
var trainingProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!)
    {
        ["Attack"] = new(64, 65, Experience.At(65) - 1),
        ["Strength"] = new(65, 65, Experience.At(65)),
        ["Cooking"] = new(1, 1, 0),
        ["Crafting"] = new(9, 9, Experience.At(10) - 100)
    } },
    Quests = early.Quests with { Data = trainingCatalogue.Entries
        .Select(q => new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() }
};
var liveTraining = Planner.Build(trainingCatalogue, trainingProfile, earlyPrefs, now);
Check(liveTraining.Trips.Length == 0 &&
    liveTraining.NextTraining == new Training(shortTrainingQuest.Name, "Crafting", 10, 100, 0.2),
    "The next training target uses the cost of clearing all skill gates for a quest");
var trainingForecast = Planner.Build(trainingCatalogue, trainingProfile, earlyPrefs, now, projectTraining: true);
Check(trainingForecast.TrainingXp == 100 && trainingForecast.Unresolved.Length == 0 &&
    trainingForecast.Trips[0].Objectives.Single().Quest == shortTrainingQuest &&
    Feasibility.Validate(trainingForecast, trainingProfile, earlyPrefs, now, trainingCatalogue).Length == 0,
    "The cheaper training route earns rewards that clear both skill gates and release Warriors’ Guild access");
var differentRates = earlyPrefs with { TrainingRates = new() { ["Crafting"] = 600, ["Cooking"] = 60_000 } };
var ratedTraining = Planner.Build(trainingCatalogue, trainingProfile, differentRates, now, projectTraining: true);
Check(Planner.Build(trainingCatalogue, trainingProfile, differentRates, now).NextTraining?.Quest == longTrainingQuest.Name &&
    ratedTraining.Trips.SelectMany(trip => trip.Objectives).Select(objective => objective.Quest)
        .First(quest => quest == longTrainingQuest || quest == shortTrainingQuest) == longTrainingQuest,
    "Personal training rates can change which quest comes first");
Check(ratedTraining.Trips.SelectMany(trip => trip.TrainingBefore ?? []).Any(training =>
        training.Skill == "Cooking" && training.Minutes == Experience.At(20) / 1_000d) &&
    Feasibility.Validate(ratedTraining, trainingProfile, differentRates, now, trainingCatalogue).Length == 0 &&
    Feasibility.Validate(ratedTraining, trainingProfile, earlyPrefs, now, trainingCatalogue)
        .Any(issue => issue.Contains("Invalid training projection", StringComparison.Ordinal)),
    "The feasibility validator checks forecast durations against the selected rates");
var guildFirst = Planner.Build(new([guildQuest], null), trainingProfile, earlyPrefs, now);
Check(guildFirst.Trips.Length == 0 && guildFirst.Unresolved.Single().Reason.Contains("Warriors’ Guild access"),
    "A temporarily boosted Attack level does not qualify for the Warriors’ Guild");
var wgsEntry = catalogue.Entries.Single(q => q.Name == "While Guthix Sleeps");
var wgsRequirements = wgsEntry.Route!.Requires;
var waterfallGuildCatalogue = new Catalogue(catalogue.Entries.Where(q => q == wgsEntry ||
    q.Name == "Waterfall Quest" || wgsRequirements.Contains(q.Name)).ToArray(), null);
var waterfallGuildProfile = advanced with
{
    Stats = advanced.Stats with { Data = new(advanced.Stats.Data!)
    {
        ["Attack"] = trainingProfile.Stats.Data!["Attack"],
        ["Strength"] = trainingProfile.Stats.Data!["Strength"]
    } },
    Quests = advanced.Quests with { Data = waterfallGuildCatalogue.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name,
            wgsRequirements.Contains(q.Name) ? QuestState.FINISHED : QuestState.NOT_STARTED)).ToArray() }
};
var waterfallGuildPrefs = advancedPrefs with { Unlocks = [] };
var waterfallGuild = Planner.Build(waterfallGuildCatalogue, waterfallGuildProfile, waterfallGuildPrefs, now);
var waterfallGuildStops = waterfallGuild.Trips.SelectMany(t => t.Objectives).ToArray();
var waterfallFinish = Array.FindIndex(waterfallGuildStops, o => o.Quest.Name == "Waterfall Quest" && o.Final);
Check(waterfallGuild.Unresolved.Length == 0 &&
    waterfallFinish >= 0 &&
    Array.FindIndex(waterfallGuildStops, o => o.Quest == wgsEntry && o.Stop.Key == "recruitment") > waterfallFinish &&
    Feasibility.Validate(waterfallGuild, waterfallGuildProfile, waterfallGuildPrefs, now, waterfallGuildCatalogue).Length == 0,
    "Waterfall Quest's real Attack reward releases the While Guthix Sleeps recruitment checkpoint");

var otherTrip = a.Trips.First(t => t != a.Trips[0] && t.Objectives.All(o => o.Index == 0) &&
    t.Objectives.All(o => o.Quest.Route!.Requires.Length == 0 && o.Quest.Route.Gates.Length == 0 &&
        o.Quest.Route.MinPoints == 0));
var reordered = Planner.Build(catalogue, advanced, advancedPrefs, now, currentTrip: otherTrip);
Check(reordered.Trips[0].Objectives.Select(o => o.Quest.Key)
    .SequenceEqual(otherTrip.Objectives.Select(o => o.Quest.Key)) &&
    Feasibility.Validate(reordered, advanced, advancedPrefs, now, catalogue).Length == 0,
    "Keep a ready current trip first and replay supplies from the real snapshot");
var sharedTrip = e.Trips.First(t => t.Objectives.Length > 1 && t.Objectives.All(o => o.Index == 0));
var savedPrefs = JsonSerializer.Deserialize<Preferences>(
    JsonSerializer.Serialize(earlyPrefs with { CurrentTrip = TripAnchor.From(sharedTrip) }, ExportReader.Json),
    ExportReader.Json)!;
var completedStop = sharedTrip.Objectives[0].Quest;
var partiallyDoneProfile = early with { Quests = early.Quests with
    { Data = early.Quests.Data!.Select(q => q.Id == completedStop.RuneLiteId
        ? q with { State = QuestState.FINISHED } : q).ToArray() } };
var resumedTrip = Planner.Build(catalogue, partiallyDoneProfile, savedPrefs, now);
Check(resumedTrip.Trips[0].Objectives.Select(o => o.Quest.Key)
    .SequenceEqual(sharedTrip.Objectives.Skip(1).Select(o => o.Quest.Key)) &&
    Feasibility.Validate(resumedTrip, partiallyDoneProfile, savedPrefs, now, catalogue).Length == 0,
    "Saved trip resumes its remaining objectives after an export marks one complete");

var lampQuest = new Quest("test:lamp", "Lamp eligibility case", true, Route:
    new("Lamp eligibility case", [], [], [], [new("lamp", "Test", "Claim the lamp")],
        Lamp: new(1, 2500, 31, ["Cooking", "Farming"])));
var lockQuest = new Quest("test:lamp-lock", "Lamp training gate", true, Route:
    new("Lamp training gate", [new("Farming", 32)], [], [], [new("finish", "Test", "Complete")]));
var lightProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!) { ["Farming"] = new(31, 31, Experience.At(32) - 1000) } },
    Quests = early.Quests with { Data = [.. early.Quests.Data!,
        new(20100, lampQuest.Name, QuestState.NOT_STARTED), new(20101, lockQuest.Name, QuestState.NOT_STARTED)] }
};
var lampCatalogue = new Catalogue([lampQuest, lockQuest], null);
var lightPlan = Planner.Build(lampCatalogue, lightProfile, earlyPrefs, now);
Check(lightPlan.Trips.SelectMany(t => t.Lamps ?? []).Single().Skill == "Farming" &&
    lightPlan.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest == lockQuest) &&
    Feasibility.Validate(lightPlan, lightProfile, earlyPrefs, now, lampCatalogue).Length == 0, "Eligible lamp XP is allocated and validated");

var marksLampQuest = catalogue.Entries.Single(q => q.Name == "X Marks the Spot");
var romeoLampQuest = catalogue.Entries.Single(q => q.Name == "Romeo & Juliet");
var lampRuneMysteries = catalogue.Entries.Single(q => q.Name == "Rune Mysteries");
var lampDruidicRitual = catalogue.Entries.Single(q => q.Name == "Druidic Ritual");
var lampPandemonium = catalogue.Entries.Single(q => q.Name == "Pandemonium");
var lampDaddysHome = catalogue.Entries.Single(q => q.Name == "Daddy's Home");
var earlyLampGate = new Quest("test:early-lamps", "Early lamp gates", true, Route:
    new("Early lamp gates", [new("Prayer", 6), new("Firemaking", 8)], [], [],
        [new("finish", "Port Sarim", "Use eligible lamp XP")]));
var earlyLampCatalogue = new Catalogue([marksLampQuest, romeoLampQuest, earlyLampGate], null);
var earlyLampPrefs = earlyPrefs.WithCheckpoint(marksLampQuest, 2, now);
var earlyLampProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!)
        { ["Prayer"] = new(3, 3, Experience.At(6) - 300), ["Firemaking"] = new(4, 4, Experience.At(8) - 500) } },
    Inventory = early.Inventory with { Data = [new(0, 23071, 1, "Ancient casket")] },
    Quests = early.Quests with { Data = [new(marksLampQuest.RuneLiteId!.Value, marksLampQuest.Name, QuestState.IN_PROGRESS),
        new(romeoLampQuest.RuneLiteId!.Value, romeoLampQuest.Name, QuestState.NOT_STARTED),
        new(20727, earlyLampGate.Name, QuestState.NOT_STARTED)] }
};
var earlyLamps = Planner.Build(earlyLampCatalogue, earlyLampProfile, earlyLampPrefs, now, projectTraining: true);
Check(earlyLamps.Trips.SelectMany(t => t.Lamps ?? []).SequenceEqual(
    [new(romeoLampQuest.Key, "Firemaking", 500), new(marksLampQuest.Key, "Prayer", 300)]) &&
    earlyLamps.Trips.SelectMany(t => t.LampRecommendations).SequenceEqual([
        new(new(romeoLampQuest.Key, "Firemaking", 500), earlyLampGate.Name, 8, 0),
        new(new(marksLampQuest.Key, "Prayer", 300), earlyLampGate.Name, 6, 0)
    ]) && earlyLamps.TrainingXp == 0 && earlyLamps.Unresolved.Length == 0 &&
    Feasibility.Validate(earlyLamps, earlyLampProfile, earlyLampPrefs, now, earlyLampCatalogue).Length == 0,
    "Romeo & Juliet and X Marks the Spot use their exact lamp rewards to avoid two training targets");
var singleRewardCatalogue = new Catalogue([marksLampQuest, earlyLampGate], null);
var slowerPrayer = earlyLampPrefs with { TrainingRates = new() { ["Prayer"] = 6_000, ["Firemaking"] = 60_000 } };
Check(Planner.Build(singleRewardCatalogue, earlyLampProfile, earlyLampPrefs, now).Trips
        .SelectMany(trip => trip.Lamps ?? []).Single().Skill == "Firemaking" &&
    Planner.Build(singleRewardCatalogue, earlyLampProfile, slowerPrayer, now).Trips
        .SelectMany(trip => trip.Lamps ?? []).Single().Skill == "Prayer" &&
    (slowerPrayer with { TrainingRates = new() { ["Prayer"] = 0 } }).TrainingXpPerHour("Prayer") ==
        Preferences.DefaultTrainingXpPerHour,
    "Use flexible XP where it saves more training time and fall back from invalid saved rates");
var carriedLampGate = new Quest("test:carried-lamp", "Carried lamp check", true,
    Route: new("Carried lamp check", [new("Prayer", 2)], [], [], [new("verify", "Test", "Reach the Prayer gate")]));
var carriedLampCatalogue = new Catalogue([marksLampQuest, romeoLampQuest, carriedLampGate], null);
var carriedLampProfile = earlyLampProfile with
{
    Stats = earlyLampProfile.Stats with { Data = new(earlyLampProfile.Stats.Data!) { ["Prayer"] = new(1, 1, 0) } },
    Quests = earlyLampProfile.Quests with { Data = [new(marksLampQuest.RuneLiteId!.Value, marksLampQuest.Name, QuestState.FINISHED),
        new(romeoLampQuest.RuneLiteId!.Value, romeoLampQuest.Name, QuestState.FINISHED),
        new(20734, carriedLampGate.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 34754, 1, "Antique lamp"), new(1, 23072, 1, "Antique lamp")], now, "Ready")
};
var carriedLampPlan = Planner.Build(carriedLampCatalogue, carriedLampProfile, earlyPrefs, now);
var carriedLampForecast = Planner.Build(carriedLampCatalogue, carriedLampProfile, earlyPrefs, now, projectTraining: true);
Check(carriedLampPlan.Trips.Length == 0 && carriedLampPlan.NextTraining is { Xp: 83 } &&
    carriedLampPlan.NextHeldLamp == new HeldLampSuggestion(marksLampQuest, 300, 83) &&
    carriedLampForecast.TrainingXp == 83 && carriedLampForecast.NextHeldLamp == null &&
    Feasibility.Validate(carriedLampPlan, carriedLampProfile, earlyPrefs, now, carriedLampCatalogue).Length == 0,
    "Offer the smaller identified lamp before training and credit XP only after RuneLite exports it");
var unrecognisedLamp = carriedLampProfile with
{
    Inventory = new([new(0, 2528, 1, "Antique lamp")], now, "Ready"),
    Bank = new(carriedLampProfile.Inventory.Data, now, "Ready")
};
var usedLamp = carriedLampProfile with
{
    Inventory = carriedLampProfile.Inventory with { Data = [carriedLampProfile.Inventory.Data![0]] },
    Stats = carriedLampProfile.Stats with { Data = new(carriedLampProfile.Stats.Data!) { ["Prayer"] = new(4, 4, 300) } }
};
Check(Planner.Build(carriedLampCatalogue, unrecognisedLamp, earlyPrefs, now).NextHeldLamp == null &&
    Planner.Build(carriedLampCatalogue, carriedLampProfile, earlyPrefs, now.AddHours(13)).NextHeldLamp == null &&
    Planner.Build(carriedLampCatalogue, usedLamp, earlyPrefs, now) is
        { NextHeldLamp: null, NextTraining: null, Trips: [{ Objectives: [{ Quest.Name: "Carried lamp check" }] }] },
    "Ignore unknown or stale lamps and remove the advice once the export shows the XP");
var houseLampGate = carriedLampGate with { Route = carriedLampGate.Route! with { Gates = [new("Construction", 2)] } };
var houseLampCatalogue = new Catalogue([marksLampQuest, romeoLampQuest, houseLampGate], null);
var houseLampProfile = carriedLampProfile with { Stats = carriedLampProfile.Stats with
    { Data = new(carriedLampProfile.Stats.Data!) { ["Construction"] = new(1, 1, 0) } } };
Check(Planner.Build(houseLampCatalogue, houseLampProfile, earlyPrefs, now).NextHeldLamp == null &&
    Planner.Build(houseLampCatalogue, houseLampProfile, earlyPrefs with { Unlocks = ["Player-owned house"] }, now)
        .NextHeldLamp?.Quest == marksLampQuest,
    "Carried lamps obey the same skill unlocks as lamps allocated at quest completion");

var tailLamps = catalogue.Entries.Single(q => q.Name == "A Tail of Two Cats");
var agilityLampGate = carriedLampGate with { Route = carriedLampGate.Route! with { Gates = [new("Agility", 45)] } };
var finalAgilityReward = new Quest("test:lamp-follow-up", "Final Agility reward", true, RuneLiteId: 20792,
    Facts: new([], [], [new("Agility", 1_000)], 1, true, StructuredSkillGates: []));
var twoLampCatalogue = new Catalogue([tailLamps, agilityLampGate, finalAgilityReward], null);
int beforeLamps = Experience.At(45) - 5_500;
var twoLampProfile = carriedLampProfile with
{
    Stats = carriedLampProfile.Stats with { Data = new(carriedLampProfile.Stats.Data!)
        { ["Agility"] = new(Experience.Level(beforeLamps), Experience.Level(beforeLamps), beforeLamps) } },
    Quests = carriedLampProfile.Quests with { Data =
    [
        new(tailLamps.RuneLiteId!.Value, tailLamps.Name, QuestState.FINISHED),
        new(20734, agilityLampGate.Name, QuestState.NOT_STARTED),
        new(20792, finalAgilityReward.Name, QuestState.NOT_STARTED)
    ] },
    Inventory = new([new(0, 6543, 1, "Antique lamp"), new(1, 6543, 1, "Antique lamp")], now, "Ready")
};
var twoLamps = Planner.Build(twoLampCatalogue, twoLampProfile, earlyPrefs, now);
Check(twoLamps is { Trips.Length: 0, NextTraining.Xp: 5_500, HeldLamps.Length: 2 } &&
    twoLamps.HeldLamps.All(lamp => lamp == new HeldLampSuggestion(tailLamps, 2_500, 2_500)) &&
    twoLamps.GuideRewards is [{ TrainingXpSaved: 500 }] &&
    Feasibility.Validate(twoLamps, twoLampProfile, earlyPrefs, now, twoLampCatalogue).Length == 0,
    "Count both separately exported Tail of Two Cats lamps and apply guide XP only to the remaining gap");
var oneLampLeft = twoLampProfile with
{
    Stats = twoLampProfile.Stats with { Data = new(twoLampProfile.Stats.Data!)
        { ["Agility"] = new(Experience.Level(beforeLamps + 2_500), Experience.Level(beforeLamps + 2_500), beforeLamps + 2_500) } },
    Inventory = twoLampProfile.Inventory with { Data = [new(1, 6543, 1, "Antique lamp")] }
};
Check(Planner.Build(twoLampCatalogue, oneLampLeft, earlyPrefs, now) is
    { Trips.Length: 0, NextTraining.Xp: 3_000, HeldLamps: [{ Xp: 2_500 }], GuideRewards: [{ TrainingXpSaved: 500 }] },
    "Remove a spent lamp after the new export without losing the remaining reward advice");

var craftingAlternative = new Quest("test:crafting-alternative", "Crafting alternative", true, RuneLiteId: 20793,
    Route: new("Crafting alternative", [new("Crafting", 30)], [], [], [new("finish", "Test", "Complete")]));
var trainingAlternatives = twoLampCatalogue with { Entries = [.. twoLampCatalogue.Entries, craftingAlternative] };
var alternativesProfile = twoLampProfile with
{
    Stats = twoLampProfile.Stats with { Data = new(twoLampProfile.Stats.Data!)
        { ["Crafting"] = new(29, 29, Experience.At(30) - 100) } },
    Quests = twoLampProfile.Quests with { Data =
        [.. twoLampProfile.Quests.Data!, new(20793, craftingAlternative.Name, QuestState.NOT_STARTED)] }
};
var noCarriedRewards = alternativesProfile with { Inventory = alternativesProfile.Inventory with { Data = [] } };
var rankedRewards = Planner.Build(trainingAlternatives, alternativesProfile, earlyPrefs, now);
Check(Planner.Build(trainingAlternatives, noCarriedRewards, earlyPrefs, now).NextTraining
        is { Quest: "Crafting alternative", Xp: 100 } &&
    rankedRewards is { Trips.Length: 0, NextTraining.Quest: "Carried lamp check",
        HeldLamps.Length: 2, GuideRewards: [{ TrainingXpSaved: 500 }] } &&
    Feasibility.Validate(rankedRewards, alternativesProfile, earlyPrefs, now, trainingAlternatives).Length == 0,
    "Available quest XP can make a larger raw skill gap cheaper than a smaller training target");

var twoLampSkillGates = agilityLampGate with { Route = agilityLampGate.Route! with
    { Gates = [new("Agility", 45), new("Cooking", 35)] } };
var competingGates = twoLampCatalogue with { Entries = [tailLamps, twoLampSkillGates, craftingAlternative] };
var oneFlexibleLamp = alternativesProfile with
{
    Stats = alternativesProfile.Stats with { Data = new(alternativesProfile.Stats.Data!)
    {
        ["Agility"] = new(44, 44, Experience.At(45) - 4_500),
        ["Cooking"] = new(33, 33, Experience.At(35) - 4_500),
        ["Crafting"] = new(27, 27, Experience.At(30) - 5_000)
    } },
    Inventory = oneLampLeft.Inventory
};
Check(Planner.Build(competingGates, oneFlexibleLamp, earlyPrefs, now)
        is { NextTraining: { Quest: "Crafting alternative", Xp: 5_000 }, HeldLamps.Length: 0 },
    "A single flexible lamp cannot make two separate skill gates cheaper at the same stop");

var lampSpaceQuest = new Quest("test:lamp-space", "Lamp space check", true,
    Route: new("Lamp space check", [], [], [], [new("verify", "Test", "Pack food", [new("Lobster", 23)])]));
var lampSpaceCatalogue = new Catalogue([lampSpaceQuest], null);
var lampSpaceProfile = carriedLampProfile with
{
    Quests = carriedLampProfile.Quests with { Data = [new(20735, lampSpaceQuest.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 23072, 1, "Antique lamp"), new(1, 6543, 1, "Antique lamp")], now, "Ready"),
    Bank = new([new(0, 379, 24, "Lobster")], now, "Ready")
};
var lampSpacePrefs = earlyPrefs with { ReserveSlots = 4 };
var lampSpacePlan = Planner.Build(lampSpaceCatalogue, lampSpaceProfile, lampSpacePrefs, now);
Check(lampSpacePlan.Trips is [var lampSpaceTrip] && lampSpaceTrip.FreeSlots == 4 &&
    lampSpaceTrip.Supplies.Contains(new("Keep", "Antique lamp (X Marks the Spot) · cannot bank", 1)) &&
    lampSpaceTrip.Supplies.Where(line => line.Action == "Deposit").SequenceEqual([new("Deposit", "Antique lamp", 1)]) &&
    Feasibility.Validate(lampSpacePlan, lampSpaceProfile, lampSpacePrefs, now, lampSpaceCatalogue).Length == 0,
    "Deposit the bankable lamp and preserve the inventory slot of the same-named non-bankable lamp");
var fullLampSpaceQuest = lampSpaceQuest with { Route = lampSpaceQuest.Route! with
    { Stops = [lampSpaceQuest.Route.Stops[0] with { Needs = [new("Lobster", 24)] }] } };
var fullLampSpaceCatalogue = new Catalogue([fullLampSpaceQuest], null);
var fullLampSpacePlan = Planner.Build(fullLampSpaceCatalogue, lampSpaceProfile, lampSpacePrefs, now);
var freedLampSpaceProfile = lampSpaceProfile with { Inventory = lampSpaceProfile.Inventory with
    { Data = [lampSpaceProfile.Inventory.Data![1]] } };
Check(fullLampSpacePlan.Trips.Length == 0 &&
    fullLampSpacePlan.Unresolved.Any(item => item.Reason.Contains("lamps that cannot be banked: 1", StringComparison.Ordinal)) &&
    Planner.Build(fullLampSpaceCatalogue, freedLampSpaceProfile, lampSpacePrefs, now).Trips is [{ FreeSlots: 4 }],
    "Explain a blocked pack while the lamp occupies a slot and release the trip when it clears");

var clientOfKourend = catalogue.Entries.Single(q => q.Name == "Client of Kourend");
var kourendAccessCheck = new Quest("test:kourend-access", "Kourend access check", true,
    Route: new("Kourend access check", [new("Prayer", 9)], [], [],
        [new("verify", "Port Piscarilius", "Check unlocked travel", Unlock: "Kourend Castle Teleport access")]));
var kourendCatalogue = new Catalogue([marksLampQuest, clientOfKourend, kourendAccessCheck], null);
var kourendProfile = earlyLampProfile with
{
    Stats = earlyLampProfile.Stats with { Data = new(earlyLampProfile.Stats.Data!) { ["Prayer"] = new(1, 1, 0) } },
    Quests = earlyLampProfile.Quests with { Data =
        [earlyLampProfile.Quests.Data![0], new(clientOfKourend.RuneLiteId!.Value, clientOfKourend.Name, QuestState.NOT_STARTED),
         new(20728, kourendAccessCheck.Name, QuestState.NOT_STARTED)] },
    Inventory = earlyLampProfile.Inventory with { Data =
        [.. earlyLampProfile.Inventory.Data!, new(1, 10087, 1, "Stripy feather")] }
};
var kourendPlan = Planner.Build(kourendCatalogue, kourendProfile, earlyLampPrefs, now);
var kourendStops = kourendPlan.Trips.SelectMany(t => t.Objectives).ToArray();
var piscariliusStart = kourendPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "enchanted-quill"));
var shops = kourendPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "shopkeepers"));
var darkAltar = kourendPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "dark-altar"));
Check(kourendStops.First().Quest == marksLampQuest && kourendStops.Last().Quest == kourendAccessCheck &&
    piscariliusStart.Journey is { FareCoins: 0 } ferry && ferry.Instruction.Contains("Veos", StringComparison.Ordinal) &&
    piscariliusStart.Supplies.Contains(new("Keep", "Stripy feather", 1)) &&
    shops.Objectives.Single().GuideHandoff && shops.Supplies.Contains(new("Keep", "Enchanted quill", 1)) &&
    shops.Supplies.Contains(new("Keep", "Enchanted scroll", 1)) &&
    darkAltar.Supplies.Contains(new("Keep", "Mysterious orb (Client of Kourend)", 1)) &&
    kourendPlan.Trips.SelectMany(t => t.Lamps ?? []).Select(l => l.Xp).SequenceEqual([300, 500, 500]) &&
    kourendPlan.Unresolved.Length == 0 &&
    Feasibility.Validate(kourendPlan, kourendProfile, earlyLampPrefs, now, kourendCatalogue).Length == 0,
    "The Port Sarim finish leads to Veos's ship, carries the Kourend quest items and spends both lamps after the final report");
var atDarkAltar = kourendProfile with
{
    Quests = kourendProfile.Quests with { Data = [.. kourendProfile.Quests.Data!.Select(q => q.Name switch
    {
        "X Marks the Spot" => q with { State = QuestState.FINISHED },
        "Client of Kourend" => q with { State = QuestState.IN_PROGRESS },
        _ => q
    })] },
    Inventory = kourendProfile.Inventory with { Data = [new(0, 23069, 1, "Mysterious orb")] }
};
var altarPrefs = earlyLampPrefs.WithCheckpoint(clientOfKourend, 3, now);
var wrongOrb = Planner.Build(kourendCatalogue, atDarkAltar, altarPrefs, now);
var rightOrbProfile = atDarkAltar with
    { Inventory = atDarkAltar.Inventory with { Data = [.. atDarkAltar.Inventory.Data!, new(1, 21261, 1, "Mysterious orb")] } };
var rightOrb = Planner.Build(kourendCatalogue, rightOrbProfile, altarPrefs, now);
Check(Planner.Build(kourendCatalogue, atDarkAltar, earlyLampPrefs, now).Unresolved
        .Any(p => p.Quest == clientOfKourend && p.CanResumeWithCheckpoint) &&
    wrongOrb.Trips[0].Supplies.Contains(new("Obtain elsewhere", "Mysterious orb (Client of Kourend)", 1)) &&
    rightOrb.Trips[0].Supplies.Contains(new("Keep", "Mysterious orb (Client of Kourend)", 1)) &&
    rightOrb.Trips[0].Objectives.Single().Stop.Key == "dark-altar" &&
    Feasibility.Validate(rightOrb, rightOrbProfile, altarPrefs, now, kourendCatalogue).Length == 0,
    "The Dark Altar checkpoint distinguishes the two exported items named Mysterious orb");

var queenOfThieves = catalogue.Entries.Single(q => q.Name == "The Queen of Thieves");
var castleCastXpGate = new Quest("test:castle-cast-xp", "Castle casting XP check", true,
    Route: new("Castle casting XP check", [new("Magic", 49), new("Thieving", 22)], [queenOfThieves.Name], [],
        [new("verify", "Port Piscarilius", "Use the remaining law rune", [new("Law rune", Stack: true)])]));
var kingstownCatalogue = new Catalogue([marksLampQuest, clientOfKourend, queenOfThieves, castleCastXpGate], null);
var kingstownProfile = kourendProfile with
{
    Stats = kourendProfile.Stats with { Data = new(kourendProfile.Stats.Data!)
        { ["Magic"] = new(48, 48, Experience.At(49) - 58), ["Thieving"] = new(20, 20, Experience.At(20)) } },
    Quests = kourendProfile.Quests with { Data =
        [new(marksLampQuest.RuneLiteId!.Value, marksLampQuest.Name, QuestState.FINISHED),
         new(clientOfKourend.RuneLiteId!.Value, clientOfKourend.Name, QuestState.FINISHED),
         new(queenOfThieves.RuneLiteId!.Value, queenOfThieves.Name, QuestState.NOT_STARTED),
         new(20729, castleCastXpGate.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 2003, 1, "Stew"), new(1, 554, 1, "Fire rune"),
        new(2, 555, 1, "Water rune"), new(3, 563, 3, "Law rune")], now, "Ready"),
    Bank = new([], now, "Ready")
};
var kingstownPrefs = earlyPrefs with { StandardSpellbook = true };
var kingstownPlan = Planner.Build(kingstownCatalogue, kingstownProfile, kingstownPrefs, now);
Check(kingstownPlan.Trips is [var stewTrip, var castleCast, var evidenceTrip, var castXpTrip] &&
    stewTrip.Supplies.Contains(new("Keep", "Stew", 1)) &&
    castleCast.Journey is { Spell: TravelSpell.KourendCastle, Minutes: 1 } &&
    castleCast.Supplies.SequenceEqual([new("Keep", "Fire rune", 1), new("Keep", "Water rune", 1), new("Keep", "Law rune", 2)]) &&
    evidenceTrip.Supplies.Contains(new("Keep", "Letter (The Queen of Thieves)", 1)) &&
    castXpTrip.Supplies.Contains(new("Keep", "Law rune", 1)) && castXpTrip.Objectives.Single().Quest == castleCastXpGate &&
    Feasibility.Validate(kingstownPlan, kingstownProfile, kingstownPrefs, now, kingstownCatalogue).Length == 0,
    "Queen of Thieves uses Kourend Castle Teleport for the Kingstown evidence and carries the remaining rune and exact casting XP");
var kingstownAlternatives = new[]
{
    (kingstownProfile, kingstownPrefs with { StandardSpellbook = false }),
    (kingstownProfile with { Stats = kingstownProfile.Stats with { Data = new(kingstownProfile.Stats.Data!)
        { ["Magic"] = new(47, 48, Experience.At(48) - 1) } } }, kingstownPrefs),
    (kingstownProfile with { Inventory = new([kingstownProfile.Inventory.Data![0]], now, "Ready"),
        Bank = new(kingstownProfile.Inventory.Data![1..], now, "Ready") }, kingstownPrefs),
    (kingstownProfile with { Inventory = kingstownProfile.Inventory with
        { Data = [.. kingstownProfile.Inventory.Data!.Where(i => i.Name != "Water rune")] } }, kingstownPrefs)
};
Check(kingstownAlternatives.All(s =>
    Planner.Build(kingstownCatalogue, s.Item1, s.Item2, now).Trips[1].Journey is { Spell: TravelSpell.None, Minutes: 3 } &&
    Feasibility.Validate(kingstownPlan, s.Item1, s.Item2, now, kingstownCatalogue)
        .Any(f => f.Contains("Travel leg mismatch", StringComparison.Ordinal))),
    "Kingstown replay uses walking when the cast is ineligible or a rune withdrawal would cost more time");
var lowQueenProfile = kingstownProfile with { Stats = kingstownProfile.Stats with
    { Data = new(kingstownProfile.Stats.Data!) { ["Thieving"] = new(19, 20, Experience.At(20) - 1) } } };
var unfinishedClientProfile = kingstownProfile with { Quests = kingstownProfile.Quests with
    { Data = [.. kingstownProfile.Quests.Data!.Where(q => q.Name != clientOfKourend.Name)] } };
Check(Planner.Build(kingstownCatalogue, lowQueenProfile, kingstownPrefs, now).Unresolved
    .Any(p => p.Quest == queenOfThieves && p.Reason.Contains("Thieving 20")) &&
    Planner.Build(kingstownCatalogue, unfinishedClientProfile, kingstownPrefs, now).Unresolved
    .Any(p => p.Quest == queenOfThieves && p.Reason.Contains("Client of Kourend")),
    "The Queen of Thieves requires base Thieving and Client of Kourend before the first stop");

var depthsOfDespair = catalogue.Entries.Single(q => q.Name == "The Depths of Despair");
var ascentOfArceuus = catalogue.Entries.Single(q => q.Name == "The Ascent of Arceuus");
var kourendXpGate = new Quest("test:kourend-regional-xp", "Regional Kourend reward check", true,
    Route: new("Regional Kourend reward check", [new("Agility", 20), new("Hunter", 16), new("Runecraft", 5)], [], [],
        [new("verify", "Arceuus", "Look for the next quest after both rewards")]));
var kourendRegions = new Catalogue([clientOfKourend, depthsOfDespair, ascentOfArceuus, kourendXpGate], null);
var kourendRegionalProfile = kingstownProfile with
{
    Stats = kingstownProfile.Stats with { Data = new(kingstownProfile.Stats.Data!)
        { ["Agility"] = new(18, 18, Experience.At(18)), ["Hunter"] = new(12, 12, Experience.At(12)),
          ["Runecraft"] = new(1, 1, 0) } },
    Quests = kingstownProfile.Quests with { Data = [kingstownProfile.Quests.Data![1],
        new(depthsOfDespair.RuneLiteId!.Value, depthsOfDespair.Name, QuestState.NOT_STARTED),
        new(ascentOfArceuus.RuneLiteId!.Value, ascentOfArceuus.Name, QuestState.NOT_STARTED),
        new(20730, kourendXpGate.Name, QuestState.NOT_STARTED)] }
};
var kourendRegionalPlan = Planner.Build(kourendRegions, kourendRegionalProfile, kingstownPrefs, now);
var depthReport = kourendRegionalPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "return-accord"));
var castleVisit = kourendRegionalPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "ask-the-council"));
Check(depthReport.Supplies.Contains(new("Keep", "Royal Accord of Twill (The Depths of Despair)", 1)) &&
    castleVisit.Journey is { Spell: TravelSpell.KourendCastle } &&
    kourendRegionalPlan.Trips.SelectMany(t => t.Objectives).Last().Quest == kourendXpGate &&
    kourendRegionalPlan.TrainingXp == 0 && kourendRegionalPlan.Unresolved.Length == 0 &&
    Feasibility.Validate(kourendRegionalPlan, kourendRegionalProfile, kingstownPrefs, now, kourendRegions).Length == 0,
    "The Kourend routes visit the Castle, carry the original Accord and release later gates with both real rewards");
var kourendRegionalProgress = kourendRegionalProfile with { Quests = kourendRegionalProfile.Quests with
    { Data = [.. kourendRegionalProfile.Quests.Data!.Select(q => q.Name == depthsOfDespair.Name || q.Name == ascentOfArceuus.Name
        ? q with { State = QuestState.IN_PROGRESS } : q)] } };
var arceuusPrefs = kingstownPrefs.WithCheckpoint(depthsOfDespair, 1, now).WithCheckpoint(ascentOfArceuus, 2, now);
var arceuusVisit = Planner.Build(kourendRegions, kourendRegionalProgress, arceuusPrefs, now);
Check(arceuusVisit.Trips[0] is { Region: "Arceuus" } sharedArceuus &&
    sharedArceuus.Objectives.Any(o => o.Stop.Key == "read-envoy") &&
    sharedArceuus.Objectives.Any(o => o.Stop.Key == "return-to-mori") &&
    Feasibility.Validate(arceuusVisit, kourendRegionalProgress, arceuusPrefs, now, kourendRegions).Length == 0,
    "Both quest checkpoints can share an Arceuus visit after the opening errands are confirmed");
var returnAccordPrefs = arceuusPrefs.WithCheckpoint(depthsOfDespair, 3, now);
var returnAccordProfile = kourendRegionalProgress with { Inventory = new([new(0, 25817, 1, "Royal Accord of Twill"),
    new(1, 21758, 1, "Royal Accord of Twill")], now, "Ready") };
var returnAccordPlan = Planner.Build(kourendRegions, returnAccordProfile, returnAccordPrefs, now);
var returnAccordTrip = returnAccordPlan.Trips.Single(t => t.Objectives.Any(o => o.Quest == depthsOfDespair));
var wrongAccordPlan = Planner.Build(kourendRegions, returnAccordProfile with
    { Inventory = returnAccordProfile.Inventory with { Data = [returnAccordProfile.Inventory.Data![0]] } }, returnAccordPrefs, now);
Check(returnAccordTrip.Objectives.Single().Stop.Key == "return-accord" &&
    returnAccordTrip.Supplies.Contains(new("Keep", "Royal Accord of Twill (The Depths of Despair)", 1)) &&
    wrongAccordPlan.Trips.Any(t => t.Supplies.Contains(new("Obtain elsewhere", "Royal Accord of Twill (The Depths of Despair)", 1))) &&
    Feasibility.Validate(returnAccordPlan, returnAccordProfile, returnAccordPrefs, now, kourendRegions).Length == 0,
    "The last Hosidius stop skips the cave and distinguishes the original Accord from the later copy");

var forsakenTower = catalogue.Entries.Single(q => q.Name == "The Forsaken Tower");
var taleOfTheRighteous = catalogue.Entries.Single(q => q.Name == "Tale of the Righteous");
var kebosXpGate = new Quest("test:kebos-rewards", "Kebos reward check", true,
    Route: new("Kebos reward check", [new("Mining", 15), new("Smithing", 5)], [], [],
        [new("verify", "Shayzien Encampment", "Check both quest rewards")]));
var minecartCatalogue = new Catalogue([clientOfKourend, forsakenTower, taleOfTheRighteous, kebosXpGate], null);
var minecartProfile = kingstownProfile with
{
    Stats = kingstownProfile.Stats with { Data = new(kingstownProfile.Stats.Data!)
        { ["Strength"] = new(16, 16, Experience.At(16)), ["Mining"] = new(7, 7, Experience.At(10) - 500),
          ["Smithing"] = new(1, 1, 0) } },
    Quests = kingstownProfile.Quests with { Data = [kingstownProfile.Quests.Data![1],
        new(forsakenTower.RuneLiteId!.Value, forsakenTower.Name, QuestState.NOT_STARTED),
        new(taleOfTheRighteous.RuneLiteId!.Value, taleOfTheRighteous.Name, QuestState.NOT_STARTED),
        new(20731, kebosXpGate.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 995, 40, "Coins"), new(1, 954, 1, "Rope")], now, "Ready"),
    Equipment = new([new(3, 1267, 1, "Iron pickaxe")], now, "Ready")
};
var minecartPlan = Planner.Build(minecartCatalogue, minecartProfile, earlyPrefs, now);
var smithReport = minecartPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "report-to-vulcana"));
var kebosExpedition = minecartPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "expedition"));
var limitedFare = minecartProfile with { Inventory = minecartProfile.Inventory with
    { Data = [minecartProfile.Inventory.Data![0] with { Quantity = 20 }, minecartProfile.Inventory.Data[1]] } };
var limitedFarePlan = Planner.Build(minecartCatalogue, limitedFare, earlyPrefs, now);
var limitedReport = limitedFarePlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "report-to-vulcana"));
Check(minecartPlan.Trips[1].Journey is { FareCoins: 20 } && smithReport.Journey is { FareCoins: 20 } &&
    limitedReport.Journey is { FareCoins: 0 } unaffordable &&
    !unaffordable.Instruction.Contains("minecart", StringComparison.Ordinal) &&
    kebosExpedition.Journey is { FareCoins: 0 } freeRide && freeRide.Instruction.Contains("minecart", StringComparison.Ordinal) &&
    kebosExpedition.Supplies.Contains(new("Keep equipped", "Iron pickaxe", 1)) &&
    kebosExpedition.Supplies.Contains(new("Keep", "Rope", 1)) &&
    minecartPlan.Trips.SelectMany(t => t.Objectives).Last().Quest == kebosXpGate &&
    minecartPlan.TrainingXp == 0 && Feasibility.Validate(minecartPlan, minecartProfile, earlyPrefs, now, minecartCatalogue).Length == 0 &&
    Feasibility.Validate(minecartPlan, limitedFare, earlyPrefs, now, minecartCatalogue)
        .Any(f => f.Contains("Travel leg mismatch", StringComparison.Ordinal)),
    "Minecart fares spend carried coins and the first free ride follows the Forsaken Tower report");
var coinErrand = new Quest("test:minecart-coins", "Kourend coin errand", true, Route:
    new("Kourend coin errand", [], [], [], [new("depart", "Lovakengj", "Begin the errand"),
        new("pay", "Arceuus", "Use 30 coins", [new("Coins", 30, Ge: false, Stack: true)])]));
var coinErrandCatalogue = new Catalogue([coinErrand], null);
var coinErrandProfile = minecartProfile with { Quests = minecartProfile.Quests with
    { Data = [new(20732, coinErrand.Name, QuestState.NOT_STARTED)] } };
var coinErrandPlan = Planner.Build(coinErrandCatalogue, coinErrandProfile, earlyPrefs, now);
Check(coinErrandPlan.Trips[1].Journey is { FareCoins: 0, Minutes: 6 } &&
    coinErrandPlan.Trips[1].Supplies.Contains(new("Keep", "Coins", 30)) &&
    Feasibility.Validate(coinErrandPlan, coinErrandProfile, earlyPrefs, now, coinErrandCatalogue).Length == 0,
    "Walk when a 20-coin minecart fare would leave the next checkpoint short of coins");

var kingdomDivided = catalogue.Entries.Single(q => q.Name == "A Kingdom Divided");
var kingdomLampGate = new Quest("test:kingdom-lamp", "Kingdom lamp check", true,
    Route: new("Kingdom lamp check", [new("Smithing", 41)], [], [], [new("verify", "Test", "Reach the Smithing gate")]));
var kingdomLampCatalogue = new Catalogue([kingdomDivided, kingdomLampGate], null);
foreach (var itemId in new[] { 23082, 25820 })
{
    var kingdomLampProfile = carriedLampProfile with
    {
        Stats = carriedLampProfile.Stats with
            { Data = new(carriedLampProfile.Stats.Data!) { ["Smithing"] = new(40, 40, Experience.At(40)) } },
        Quests = carriedLampProfile.Quests with { Data = [
            new(kingdomDivided.RuneLiteId!.Value, kingdomDivided.Name, QuestState.FINISHED),
            new(20736, kingdomLampGate.Name, QuestState.NOT_STARTED)] },
        Inventory = new([new(0, itemId, 1, "Antique lamp")], now, "Ready")
    };
    Check(Planner.Build(kingdomLampCatalogue, kingdomLampProfile, earlyPrefs, now).NextHeldLamp ==
        new HeldLampSuggestion(kingdomDivided, 10000, Experience.At(41) - Experience.At(40)),
        $"Recognise A Kingdom Divided lamp item {itemId} for Smithing training");
}
var arceuusSpellbookCheck = new Quest("test:arceuus-spellbook", "Arceuus reward check", true,
    Route: new("Arceuus reward check", [new("Smithing", 44)], [], [],
        [new("verify", "Kourend Castle", "Use the expanded spellbook", Unlock: "Expanded Arceuus spellbook")]));
var kingdomPrerequisites = new[] { marksLampQuest, clientOfKourend, depthsOfDespair, ascentOfArceuus,
    queenOfThieves, forsakenTower, taleOfTheRighteous };
var kingdomCatalogue = new Catalogue([.. kingdomPrerequisites, kingdomDivided, arceuusSpellbookCheck], null);
var kingdomProfile = minecartProfile with
{
    Stats = minecartProfile.Stats with { Data = new(minecartProfile.Stats.Data!)
    {
        ["Mining"] = new(41, 41, Experience.At(42) - 1500),
        ["Agility"] = new(54, 54, Experience.At(54)),
        ["Thieving"] = new(52, 52, Experience.At(52)),
        ["Woodcutting"] = new(52, 52, Experience.At(52)),
        ["Herblore"] = new(50, 50, Experience.At(50)),
        ["Crafting"] = new(38, 38, Experience.At(38)),
        ["Magic"] = new(48, 48, Experience.At(48)),
        ["Smithing"] = new(40, 40, Experience.At(40)),
        ["Cooking"] = new(39, 39, Experience.At(40) - 1)
    } },
    Quests = minecartProfile.Quests with { Data =
        [.. kingdomPrerequisites.Select(q => new Progress(q.RuneLiteId!.Value, q.Name,
            q == taleOfTheRighteous ? QuestState.IN_PROGRESS : QuestState.FINISHED)),
        new(kingdomDivided.RuneLiteId!.Value, kingdomDivided.Name, QuestState.NOT_STARTED),
        new(20733, arceuusSpellbookCheck.Name, QuestState.NOT_STARTED)] },
    Inventory = new([new(0, 554, 5, "Fire rune"), new(1, 556, 3, "Air rune"), new(2, 562, 1, "Chaos rune"),
        new(3, 555, 1, "Water rune"), new(4, 563, 2, "Law rune")], now, "Ready"),
    Bank = new([new(0, 1351, 1, "Bronze axe"), new(1, 13571, 1, "Volcanic sulphur"),
        new(2, 2432, 1, "Defence potion(4)"), new(3, 1775, 1, "Molten glass"),
        new(4, 13446, 1, "Dark essence block")], now, "Ready")
};
var kingdomPrefs = kingstownPrefs.WithCheckpoint(taleOfTheRighteous, taleOfTheRighteous.Route!.Stops.Length - 1, now);
var kingdomPlan = Planner.Build(kingdomCatalogue, kingdomProfile, kingdomPrefs, now);
var kingdomStart = kingdomPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "investigate-hughes"));
var diaryTrip = kingdomPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "roses-diary"));
var fireBoltTrip = kingdomPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "melt-the-ice"));
var potionTripForKingdom = kingdomPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "prepare-shielding-potion"));
var doorsTrip = kingdomPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "reinforce-the-doors"));
var nullifierTrip = kingdomPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "chasm-nullifier"));
var lordReport = kingdomPlan.Trips.Single(t => t.Objectives.Any(o => o.Stop.Key == "royal-accord"));
Check(kingdomPlan.Trips[0].Objectives.Single().Quest == taleOfTheRighteous &&
    kingdomStart.Journey is { Spell: TravelSpell.KourendCastle } &&
    diaryTrip.Journey is { Minutes: 4, Instruction: "Walk from Kourend Castle to Arceuus." } &&
    fireBoltTrip.Supplies.Contains(new("Keep", "Fire rune", 4)) &&
    fireBoltTrip.Supplies.Contains(new("Keep", "Air rune", 3)) &&
    fireBoltTrip.Supplies.Contains(new("Keep", "Chaos rune", 1)) &&
    potionTripForKingdom.Supplies.Contains(new("Withdraw", "Defence potion(4)", 1)) &&
    potionTripForKingdom.Supplies.Contains(new("Keep", "Broken redirector", 1)) &&
    doorsTrip.Supplies.Contains(new("Keep", "Shielding potion", 1)) &&
    nullifierTrip.Supplies.Contains(new("Keep", "Dark nullifier", 1)) &&
    lordReport.Lamps?.SequenceEqual([new(kingdomDivided.Key, "Smithing", 10000), new(kingdomDivided.Key, "Smithing", 10000)]) == true &&
    kingdomPlan.Trips.Last().Objectives.Single().Quest == arceuusSpellbookCheck &&
    kingdomPlan.TrainingXp == 0 && kingdomPlan.Unresolved.Length == 0 &&
    Feasibility.Validate(kingdomPlan, kingdomProfile, kingdomPrefs, now, kingdomCatalogue).Length == 0,
    "A Kingdom Divided uses its prerequisite reward, carries the staged supplies and releases both lamps and spellbook access at the finish");
var forgedKingdom = kingdomPlan with { Trips = [.. kingdomPlan.Trips.Select(t => t == lordReport
    ? t with { Lamps = [new(kingdomDivided.Key, "Cooking", 10000), lordReport.Lamps![1]] } : t)] };
var blockedKingdomProfile = kingdomProfile with { Stats = kingdomProfile.Stats with
    { Data = new(kingdomProfile.Stats.Data!) { ["Agility"] = new(53, 54, Experience.At(54) - 1) } } };
Check(Planner.Build(kingdomCatalogue, blockedKingdomProfile, kingdomPrefs, now).Unresolved.Any(p =>
    p.Quest == kingdomDivided && p.Reason.Contains("Agility 54", StringComparison.Ordinal)) &&
    Feasibility.Validate(forgedKingdom, kingdomProfile, kingdomPrefs, now, kingdomCatalogue)
        .Any(f => f.Contains("Ineligible reward allocation for A Kingdom Divided", StringComparison.Ordinal)),
    "A Kingdom Divided uses base skill requirements and rejects its lamp on a skill below 40");
var midwayKingdom = kingdomProfile with
{
    Stats = kingdomProfile.Stats with { Data = new(kingdomProfile.Stats.Data!) { ["Mining"] = new(42, 42, Experience.At(42)) } },
    Quests = kingdomProfile.Quests with { Data = [.. kingdomProfile.Quests.Data!.Select(q => q.Name switch
    {
        "A Kingdom Divided" => q with { State = QuestState.IN_PROGRESS },
        "Tale of the Righteous" => q with { State = QuestState.FINISHED },
        _ => q
    })] }
};
var chasmCheckpoint = Array.FindIndex(kingdomDivided.Route!.Stops, s => s.Key == "chasm-nullifier");
var midwayKingdomPrefs = kingdomPrefs.WithCheckpoint(kingdomDivided, chasmCheckpoint, now);
var nullifierProfile = midwayKingdom with
    { Inventory = midwayKingdom.Inventory with { Data = [.. midwayKingdom.Inventory.Data!, new(5, 25815, 1, "Dark nullifier")] } };
var resumedKingdom = Planner.Build(kingdomCatalogue, nullifierProfile, midwayKingdomPrefs, now);
Check(Planner.Build(kingdomCatalogue, midwayKingdom, kingdomPrefs, now).Unresolved
        .Any(p => p.Quest == kingdomDivided && p.CanResumeWithCheckpoint) &&
    resumedKingdom.Trips.SelectMany(t => t.Objectives).Where(o => o.Quest == kingdomDivided).Select(o => o.Stop.Key)
        .SequenceEqual(["chasm-nullifier", "royal-accord"]) &&
    resumedKingdom.Trips.Any(t => t.Supplies.Contains(new("Keep", "Dark nullifier", 1))) &&
    Feasibility.Validate(resumedKingdom, nullifierProfile, midwayKingdomPrefs, now, kingdomCatalogue).Length == 0,
    "A confirmed nullifier checkpoint skips the earlier fights and uses the existing device");

foreach (var (skill, unlockQuest) in new[]
    { ("Runecraft", lampRuneMysteries), ("Herblore", lampDruidicRitual), ("Sailing", lampPandemonium), ("Construction", lampDaddysHome) })
{
    var skillGate = earlyLampGate with { Route = earlyLampGate.Route! with { Gates = [new(skill, 4)] } };
    var gatedLamps = new Catalogue([marksLampQuest, skillGate, unlockQuest], null);
    var lockedProfile = earlyLampProfile with
    {
        Stats = earlyLampProfile.Stats with { Data = new(earlyLampProfile.Stats.Data!) { [skill] = new(1, 1, 0) } }
    };
    var unlockedProfile = lockedProfile with { Quests = lockedProfile.Quests with
        { Data = [.. lockedProfile.Quests.Data!, new(unlockQuest.RuneLiteId!.Value, unlockQuest.Name, QuestState.FINISHED)] } };
    var lockedLampPlan = Planner.Build(gatedLamps, lockedProfile, earlyLampPrefs, now);
    var unlockedPlan = Planner.Build(gatedLamps, unlockedProfile, earlyLampPrefs, now);
    Check(lockedLampPlan.Trips.All(t => (t.Lamps ?? []).Length == 0) &&
        unlockedPlan.Trips.SelectMany(t => t.Lamps ?? []).SequenceEqual([new(marksLampQuest.Key, skill, 300)]) &&
        Feasibility.Validate(unlockedPlan, unlockedProfile, earlyLampPrefs, now, gatedLamps).Length == 0 &&
        Feasibility.Validate(unlockedPlan, lockedProfile, earlyLampPrefs, now, gatedLamps)
            .Any(f => f.Contains("Ineligible reward allocation", StringComparison.Ordinal)),
        $"{skill} lamp use requires its unlock in both the planner and replay");
    if (skill == "Construction")
    {
        var ownsHouse = earlyLampPrefs with { Unlocks = ["Player-owned house"] };
        var ownedHousePlan = Planner.Build(gatedLamps, lockedProfile, ownsHouse, now);
        Check(ownedHousePlan.Trips.SelectMany(t => t.Lamps ?? []).SequenceEqual([new(marksLampQuest.Key, skill, 300)]) &&
            Feasibility.Validate(ownedHousePlan, lockedProfile, ownsHouse, now, gatedLamps).Length == 0,
            "A confirmed player-owned house allows Construction lamps independently of Daddy's Home");
    }
}

var pointsParent = new Quest("test:parent", "Quest with chapters", true, RuneLiteId: 20700, ListedQuestPoints: 10);
var pointsChapter = new Quest("test:chapter", "First chapter", false, RuneLiteId: 20701, Parent: pointsParent.Name,
    ListedQuestPoints: 1);
var pointsOther = new Quest("test:points-other", "Completed guide quest", true, RuneLiteId: 20702,
    ListedQuestPoints: 11);
var gatedPoints = new Quest("test:qp-gate", "Points gate", true, RuneLiteId: 20703, ListedQuestPoints: 3,
    Route: new("Points gate", [], [], [], [new("complete", "Workshop", "Complete the objective")], MinPoints: 12));
var pointsCatalogue = new Catalogue([pointsParent, pointsChapter, pointsOther, gatedPoints], null);
var pointsProfile = early with { Quests = early.Quests with { Data =
    [new(20700, pointsParent.Name, QuestState.IN_PROGRESS), new(20701, pointsChapter.Name, QuestState.FINISHED),
     new(20702, pointsOther.Name, QuestState.FINISHED), new(20703, gatedPoints.Name, QuestState.NOT_STARTED)] } };
var pointsPlan = Planner.Build(pointsCatalogue, pointsProfile, earlyPrefs, now);
Check(QuestPoints.Count(pointsCatalogue, pointsProfile, earlyPrefs) == new QuestPointTally(12, 12, 0) &&
    pointsPlan.Trips.Single().Objectives.Single().Quest == gatedPoints &&
    Feasibility.Validate(pointsPlan, pointsProfile, earlyPrefs, now, pointsCatalogue).Length == 0,
    "Completed guide quests and partial chapter rewards can unlock a quest-point gate without manual entry");
var pointsBefore = pointsProfile with { Quests = pointsProfile.Quests with
    { Data = pointsProfile.Quests.Data!.Where(q => q.Id != 20701).ToArray() } };
Check(Planner.Build(pointsCatalogue, pointsBefore, earlyPrefs, now).Trips.Length == 0 &&
    Feasibility.Validate(pointsPlan, pointsBefore, earlyPrefs, now, pointsCatalogue).Any(f => f.Contains("12 quest points")),
    "A gated quest cannot use its own points to qualify");
var pointsAfter = pointsProfile with { Quests = pointsProfile.Quests with
    { Data = pointsProfile.Quests.Data!.Select(q => q.Id == 20700 ? q with { State = QuestState.FINISHED } : q).ToArray() } };
Check(QuestPoints.Count(pointsCatalogue, pointsAfter, earlyPrefs with { QuestPoints = 18 }) == new QuestPointTally(21, 21, 0) &&
    QuestPoints.Count(pointsCatalogue, pointsAfter, earlyPrefs with { QuestPoints = 23 }) == new QuestPointTally(21, 23, 0),
    "The completed parent replaces chapter points and a manual total is a floor rather than an addition");
var pendingGuide = new Quest("test:guide-handoff", "Journal handoff", true, RuneLiteId: 20704, ListedQuestPoints: 1,
    Facts: new(["Cooking 2"], [pointsOther.Name], [new("Cooking", 99_999)], 1, true,
        StructuredSkillGates: [new("Cooking", 2, false)], MinimumQuestPoints: 12));
var afterGuide = new Quest("test:after-guide", "Unblocked after handoff", true, RuneLiteId: 20705,
    Route: new("Unblocked after handoff", [], [pendingGuide.Name], [], [new("complete", "Workshop", "Finish")]));
var guideCatalogue = pointsCatalogue with { Entries = [.. pointsCatalogue.Entries, pendingGuide, afterGuide] };
var guideProfile = pointsProfile with { Quests = pointsProfile.Quests with { Data =
    [.. pointsProfile.Quests.Data!, new(20704, pendingGuide.Name, QuestState.IN_PROGRESS),
     new(20705, afterGuide.Name, QuestState.NOT_STARTED)] } };
Check(GuideHandoffs.Suggest(guideCatalogue, guideProfile, earlyPrefs)?.Quest == pendingGuide &&
    Planner.Build(guideCatalogue, guideProfile, earlyPrefs, now, projectTraining: true)
        .Unresolved.Any(p => p.Quest == afterGuide && p.Reason.Contains(pendingGuide.Name)),
    "A verified guide handoff can be suggested without inventing its completion or claiming its rewards");
var alternateGuide = pendingGuide with
{
    Key = "test:reward-guide", Name = "Useful Farming guide", RuneLiteId = 20706,
    Facts = pendingGuide.Facts! with { FixedRewards = [new("Farming", 80)] }
};
var rewardCatalogue = new Catalogue([.. guideCatalogue.Entries, alternateGuide], null);
var rewardProfile = guideProfile with { Quests = guideProfile.Quests with
    { Data = [.. guideProfile.Quests.Data!, new(20706, alternateGuide.Name, QuestState.NOT_STARTED)] } };
Check(GuideHandoffs.Suggest(rewardCatalogue, rewardProfile, earlyPrefs) is { Quest: var defaultGuide } &&
    defaultGuide == pendingGuide &&
    GuideHandoffs.Suggest(rewardCatalogue, rewardProfile, earlyPrefs, new("Farm gate", "Farming", 9, 40, 1))
        == new GuideSuggestion(alternateGuide, 40) &&
    GuideHandoffs.Suggest(rewardCatalogue, rewardProfile, earlyPrefs, new("Farm gate", "Farming", 9, 100, 1))
        == new GuideSuggestion(alternateGuide, 80),
    "A guide with useful fixed XP is prioritised before training, capped at the training deficit");
var insufficientGuide = guideProfile with { Quests = guideProfile.Quests with
    { Data = guideProfile.Quests.Data!.Where(q => q.Id != 20701).ToArray() } };
Check(GuideHandoffs.Suggest(guideCatalogue, insufficientGuide, earlyPrefs) == null &&
    GuideHandoffs.Suggest(guideCatalogue, guideProfile with { Stats = guideProfile.Stats with { Message = "Unreadable" } },
        earlyPrefs) == null &&
    Planner.Build(guideCatalogue, insufficientGuide, earlyPrefs, now).Unresolved
        .Single(p => p.Quest == pendingGuide).Reason.Contains("12 quest points"),
    "Known quest-point deficits and unreadable exports suppress the guide suggestion");
var finishedGuide = guideProfile with { Quests = guideProfile.Quests with
    { Data = guideProfile.Quests.Data!.Select(q => q.Id == 20704 ? q with { State = QuestState.FINISHED } : q).ToArray() } };
Check(GuideHandoffs.Suggest(guideCatalogue, finishedGuide, earlyPrefs) == null &&
    Planner.Build(guideCatalogue, finishedGuide, earlyPrefs, now).Trips.SelectMany(t => t.Objectives)
        .Any(o => o.Quest == afterGuide),
    "A completed export closes the guide handoff and releases the dependent checkpoint");

var guideUnlocker = new Quest("test:open-guide", "Modelled guide prerequisite", true, RuneLiteId: 20717,
    Route: new("Modelled guide prerequisite", [], [], [new("Cooking", 83)], [new("finish", "Test", "Complete")]));
var guideReward = new Quest("test:opened-guide", "Guide-only Farming reward", true, RuneLiteId: 20718,
    Facts: new(["Cooking 2"], [guideUnlocker.Name], [new("Farming", 83)], 1, true,
        StructuredSkillGates: [new("Cooking", 2, false)], MinimumQuestPoints: 1));
var guideTrainingTarget = new Quest("test:after-guide-xp", "Farming reward beneficiary", true, RuneLiteId: 20719,
    Route: new("Farming reward beneficiary", [new("Farming", 2)], [], [], [new("finish", "Test", "Complete")]));
guideUnlocker = guideUnlocker with { ListedQuestPoints = 1 };
var guideRewardChain = new Catalogue([guideUnlocker, guideReward, guideTrainingTarget], null);
var guideRewardProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!) { ["Cooking"] = new(1, 1, 0), ["Farming"] = new(1, 1, 0) } },
    Quests = early.Quests with { Data = guideRewardChain.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() }
};
var guideRewardPlan = Planner.Build(guideRewardChain, guideRewardProfile, earlyPrefs, now);
Check(GuideHandoffs.Suggest(guideRewardChain, guideRewardProfile, earlyPrefs) == null &&
    guideRewardPlan.Trips.Single().Objectives.Single().Quest == guideUnlocker &&
    guideRewardPlan.NextGuide == new GuideSuggestion(guideReward, 83) &&
    guideRewardPlan.NextTraining is { Skill: "Farming", Xp: 83 } &&
    Feasibility.Validate(guideRewardPlan, guideRewardProfile, earlyPrefs, now, guideRewardChain).Length == 0,
    "After the ready trip supplies the guide prerequisites, offer its reward before the projected training");
var guideRewardExported = guideRewardProfile with
{
    Stats = guideRewardProfile.Stats with { Data = new(guideRewardProfile.Stats.Data!)
        { ["Cooking"] = new(2, 2, 83), ["Farming"] = new(2, 2, 83) } },
    Quests = guideRewardProfile.Quests with { Data = guideRewardProfile.Quests.Data!.Select(q =>
        q.Name == guideTrainingTarget.Name ? q : q with { State = QuestState.FINISHED }).ToArray() }
};
var afterGuideReward = Planner.Build(guideRewardChain, guideRewardExported, earlyPrefs, now);
Check(afterGuideReward.NextTraining == null && afterGuideReward.NextGuide == null &&
    afterGuideReward.Trips.Single().Objectives.Single().Quest == guideTrainingTarget &&
    Feasibility.Validate(afterGuideReward, guideRewardExported, earlyPrefs, now, guideRewardChain).Length == 0,
    "The guide-only reward opens the target route after RuneLite exports its XP and completion");

var cookingHandoff = new Quest("test:cooking-handoff", "Cooking handoff", true, RuneLiteId: 20797,
    Facts: new([], [], [new("Cooking", 83)], 2, true, StructuredSkillGates: []), ListedQuestPoints: 2);
var farmingHandoff = guideReward with { Facts = guideReward.Facts! with
    { Prerequisites = [cookingHandoff.Name], MinimumQuestPoints = 2 } };
var selfGatedHandoff = new Quest("test:self-gated-handoff", "Self-gated handoff", true, RuneLiteId: 20798,
    Facts: new(["Farming 2"], ["Self-gated handoff"], [new("Farming", 10_000)], 1, true,
        StructuredSkillGates: [new("Farming", 2, false)]), ListedQuestPoints: 1);
var handoffChain = new Catalogue([cookingHandoff, farmingHandoff, guideTrainingTarget, selfGatedHandoff], null);
var handoffProfile = guideRewardProfile with
{
    Quests = guideRewardProfile.Quests with { Data = handoffChain.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() }
};
var projectedHandoffs = Planner.Build(handoffChain, handoffProfile, earlyPrefs, now);
Check(projectedHandoffs is
    {
        Trips.Length: 0,
        GuideRewards: [{ Stage: 0, Quest: var firstHandoff }, { Stage: 1, Quest: var followUpHandoff, TrainingXpSaved: 83 }]
    } &&
    firstHandoff == cookingHandoff && followUpHandoff == farmingHandoff &&
    projectedHandoffs.NextGuide?.Quest == cookingHandoff &&
    projectedHandoffs.AvailableGuides.Select(guide => guide.Quest).SequenceEqual([cookingHandoff]) &&
    Feasibility.Validate(projectedHandoffs, handoffProfile, earlyPrefs, now, handoffChain).Length == 0,
    "Guide reward advice follows prerequisite, XP and point gates without promoting a projected trip or a self-gated quest");
var cookingExport = handoffProfile with
{
    Stats = handoffProfile.Stats with { Data = new(handoffProfile.Stats.Data!) { ["Cooking"] = new(2, 2, 83) } },
    Quests = handoffProfile.Quests with { Data = handoffProfile.Quests.Data!.Select(q =>
        q.Id == cookingHandoff.RuneLiteId ? q with { State = QuestState.FINISHED } : q).ToArray() }
};
Check(Planner.Build(handoffChain, cookingExport, earlyPrefs, now) is
    { Trips.Length: 0, GuideRewards: [{ Stage: 0, Quest: var unblockedHandoff, TrainingXpSaved: 83 }] } &&
    unblockedHandoff == farmingHandoff,
    "The guide chain advances to the next real handoff when RuneLite exports its prerequisite");

var questBridge = new Quest("test:quest-bridge", "Reward quest prerequisite", true, RuneLiteId: 20800,
    Facts: new([], [], [], 1, true, StructuredSkillGates: []), ListedQuestPoints: 1);
var pointBridge = questBridge with { Key = "test:point-bridge", Name = "Quest-point prerequisite", RuneLiteId = 20801,
    ListedQuestPoints = 2 };
var unrelatedBridge = questBridge with { Key = "test:irrelevant-bridge", Name = "Unrelated prerequisite", RuneLiteId = 20802,
    ListedQuestPoints = 0 };
var bridgedReward = farmingHandoff with { Facts = farmingHandoff.Facts! with
    { SkillGates = [], StructuredSkillGates = [], Prerequisites = [questBridge.Name], MinimumQuestPoints = 3 } };
var distantReward = bridgedReward with { Key = "test:distant-reward", Name = "Distant reward", RuneLiteId = 20803,
    Facts = bridgedReward.Facts! with
    { Prerequisites = [pointBridge.Name, unrelatedBridge.Name], MinimumQuestPoints = 100 } };
var bridgedCatalogue = new Catalogue(
    [questBridge, pointBridge, unrelatedBridge, bridgedReward, distantReward, guideTrainingTarget], null);
var bridgedProfile = handoffProfile with { Quests = handoffProfile.Quests with { Data = bridgedCatalogue.Entries.Select(q =>
    new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() } };
var bridgedPlan = Planner.Build(bridgedCatalogue, bridgedProfile, earlyPrefs, now);
Check(bridgedPlan.Trips.Length == 0 &&
    bridgedPlan.GuideRewards.Where(reward => reward.Stage == 0 && !reward.HasXp).Select(reward => reward.Quest)
        .ToHashSet().SetEquals([questBridge, pointBridge]) &&
    bridgedPlan.GuideRewards.Where(reward => reward.Stage == 1 && reward.TrainingXpSaved == 83)
        .Select(reward => reward.Quest).SequenceEqual([bridgedReward]) &&
    bridgedPlan.GuideRewards.Length == 3 &&
    bridgedPlan.NextGuide?.Quest is { } firstBridge && (firstBridge == questBridge || firstBridge == pointBridge),
    "Keep the zero-XP prerequisite and required point source for a reachable reward, omitting unrelated quest chains");
var noPointExport = bridgedProfile with { Quests = bridgedProfile.Quests with
    { Data = bridgedProfile.Quests.Data!.Where(q => q.Id != pointBridge.RuneLiteId).ToArray() } };
Check(Planner.Build(bridgedCatalogue, noPointExport, earlyPrefs, now)
        is { GuideRewards.Length: 0, NextTraining.Xp: 83, Trips.Length: 0 },
    "A projected guide reward must wait if a required point source has no export");

var legends = catalogue.Entries.Single(q => q.Name == "Legends' Quest");
var favour = catalogue.Entries.Single(q => q.Name == "One Small Favour");
var xpGoal = new Quest("test:reward-first", "Agility gate", true, RuneLiteId: 20726,
    Route: new("Agility gate", [new("Agility", 75)], [], [], [new("finish", "Test", "Complete")]));
var rcGoal = new Quest("test:rc-goal", "Runecraft gate", true, RuneLiteId: 20727,
    Route: new("Runecraft gate", [new("Runecraft", 75)], [], [], [new("finish", "Test", "Complete")]));
var rewardPrerequisites = legends.Facts!.Prerequisites.Concat(favour.Facts!.Prerequisites)
    .Select(Catalogue.Normalize).ToHashSet();
var rewardPrerequisiteQuests = catalogue.Entries
    .Where(q => q.RuneLiteId != null && rewardPrerequisites.Contains(Catalogue.Normalize(q.Name))).ToArray();
var repeatableRewardCatalogue = new Catalogue([legends, favour, xpGoal, rcGoal, .. rewardPrerequisiteQuests], null);
int startingAgility = Experience.At(75) - 400_000;
var repeatableRewardProfile = early with
{
    Stats = early.Stats with { Data = new(early.Stats.Data!.ToDictionary(pair => pair.Key,
        _ => new Stat(99, 99, Experience.At(99))))
    {
        ["Agility"] = new(Experience.Level(startingAgility), Experience.Level(startingAgility), startingAgility),
        ["Runecraft"] = new(50, 50, Experience.At(50)),
        ["Woodcutting"] = new(99, 99, Experience.At(99))
    } },
    Quests = early.Quests with { Data = repeatableRewardCatalogue.Entries.Select(q => new Progress(q.RuneLiteId!.Value,
        q.Name, rewardPrerequisiteQuests.Contains(q) ? QuestState.FINISHED : QuestState.NOT_STARTED)).ToArray() }
};
var agilityPriority = earlyPrefs with { QuestPoints = 107, PrioritySkills = ["Agility"] };
var rewardFirst = Planner.Build(repeatableRewardCatalogue, repeatableRewardProfile, agilityPriority, now);
Check(rewardFirst is { Trips.Length: 0, NextTraining: { Skill: "Agility", Xp: 400_000 } } &&
    rewardFirst.GuideRewards.FirstOrDefault() is { Quest: var firstRewardQuest, Choices: { Length: 4 } legendsChoices } &&
    firstRewardQuest == legends &&
    legendsChoices.All(choice => choice.Award is { Skill: "Agility", Xp: 30_000 }) &&
    rewardFirst.GuideRewards.Sum(source => source.TrainingXpSaved) == 140_000,
    "Legends and One Small Favour collectively reduce a 400,000 XP Agility gap by 140,000 before manual training");
var runecraftFirst = Planner.Build(repeatableRewardCatalogue, repeatableRewardProfile,
    agilityPriority with { PrioritySkills = ["Runecraft"] }, now);
Check(runecraftFirst.GuideRewards.SingleOrDefault(reward => reward.Quest == favour) is
        { Choices: { Length: 2 } runecraftChoices } && runecraftChoices.All(choice => choice.Award.Skill == "Runecraft") &&
    runecraftFirst.GuideRewards.SingleOrDefault(reward => reward.Quest == legends) is
        { Choices: { Length: 4 } restrictedChoices } && restrictedChoices.All(choice => choice.Award.Skill == "Agility"),
    "A preferred Runecraft gate can take flexible rewards while Legends respects its restricted skill list");
var equalPriorities = agilityPriority with { PrioritySkills = [] };
var slowerAgility = equalPriorities with { TrainingRates = new() { ["Agility"] = 10_000, ["Runecraft"] = 80_000 } };
Check(Planner.Build(repeatableRewardCatalogue, repeatableRewardProfile, equalPriorities, now).GuideRewards
        .Single(reward => reward.Quest == favour).Choices.All(choice => choice.Award.Skill == "Runecraft") &&
    Planner.Build(repeatableRewardCatalogue, repeatableRewardProfile, slowerAgility, now).GuideRewards
        .Single(reward => reward.Quest == favour).Choices.All(choice => choice.Award.Skill == "Agility"),
    "Personal training rates also steer flexible guide rewards towards the slower skill");
var legendsBelowGate = repeatableRewardProfile with { Stats = repeatableRewardProfile.Stats with
    { Data = new(repeatableRewardProfile.Stats.Data!) { ["Agility"] = new(49, 49, Experience.At(49)) } } };
var withoutFavourExport = legendsBelowGate with { Quests = legendsBelowGate.Quests with
    { Data = legendsBelowGate.Quests.Data!.Where(q => q.Id != favour.RuneLiteId).ToArray() } };
var legendsAfterFavour = Planner.Build(repeatableRewardCatalogue, legendsBelowGate, agilityPriority, now);
Check(Planner.Build(repeatableRewardCatalogue, withoutFavourExport, agilityPriority, now).GuideRewards
        .All(reward => reward.Quest != legends) &&
    legendsAfterFavour.GuideRewards is [{ Stage: 0, Quest: var readyFavour }, { Stage: 1, Quest: var laterLegends }] &&
    readyFavour == favour && laterLegends == legends && legendsAfterFavour.NextGuide?.Quest == favour &&
    Feasibility.Validate(rewardFirst, repeatableRewardProfile, agilityPriority, now, repeatableRewardCatalogue).Length == 0,
    "One Small Favour can project the Agility gate for Legends, whose own reward cannot qualify it");

var renamedFavour = favour with { Name = "A Renamed Favour", Revision = favour.Revision + 1 };
var updatedLegends = legends with { Revision = legends.Revision + 1 };
var updatedRewards = repeatableRewardCatalogue with
{
    Entries = repeatableRewardCatalogue.Entries.Select(q =>
        q == favour ? renamedFavour : q == legends ? updatedLegends : q).ToArray()
};
var updatedRewardPlan = Planner.Build(updatedRewards, repeatableRewardProfile, agilityPriority, now);
Check(updatedRewardPlan.GuideRewards is [{ Quest: var safeReward, TrainingXpSaved: 20_000 }] &&
    safeReward == renamedFavour && GuideHandoffs.ChoiceRewardNeedsReview(updatedLegends) &&
    updatedRewardPlan.AvailableGuides.Any(guide => guide.Quest == updatedLegends),
    "Stable page IDs keep reviewed rewards through a rename, while unverifiable newer rewards keep their guides");
var changedFavour = renamedFavour with { Facts = favour.Facts! with { ChoiceRewardSignatures = [] } };
var changedRewards = updatedRewards with { Entries = updatedRewards.Entries.Select(q =>
    q == renamedFavour ? changedFavour : q).ToArray() };
var changedRewardPlan = Planner.Build(changedRewards, repeatableRewardProfile, agilityPriority, now);
Check(GuideHandoffs.ChoiceRewardNeedsReview(changedFavour) && changedRewardPlan.GuideRewards.Length == 0 &&
    changedRewardPlan.NextTraining is { Xp: 400_000 },
    "A changed choice reward cannot reduce the forecast training gap");

var fightArena = catalogue.Entries.Single(q => q.Name == "Fight Arena");
var nearbyQuest = guideUnlocker with { Route = guideUnlocker.Route! with
    { Stops = [new("finish", "South Ardougne", "Complete")] } };
var blockedHazeel = catalogue.Entries.Single(q => q.Name == "Hazeel Cult");
blockedHazeel = blockedHazeel with { Facts = blockedHazeel.Facts! with { Prerequisites = [nearbyQuest.Name] } };
var nearbyCatalogue = new Catalogue([nearbyQuest, fightArena, blockedHazeel], null);
var nearbyProfile = early with { Quests = early.Quests with { Data = nearbyCatalogue.Entries.Select(q =>
    new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() } };
var nearbyPlan = Planner.Build(nearbyCatalogue, nearbyProfile, earlyPrefs, now);
Check(nearbyPlan.NearbyGuides.Select(guide => guide.Quest).SequenceEqual([fightArena]) &&
    nearbyPlan.AvailableGuides.Any(guide => guide.Quest == blockedHazeel),
    "A nearby guide is suggested only when it meets the known requirements before the first trip");
var discoveredNearby = new Quest("test:wiki-start", "Guide with a Wiki location", true, RuneLiteId: 20794,
    Facts: StartFacts("Talk to [[Lady Servil]] at [[Ardougne Monastery]]."));
var elsewhere = discoveredNearby with { Key = "test:far-start", Name = "Guide elsewhere", RuneLiteId = 20795,
    Facts = StartFacts("Talk to [[Reldo]] in the [[Varrock]] library.") };
var underwayGuide = discoveredNearby with { Key = "test:underway", Name = "Guide in progress", RuneLiteId = 20796 };
var discoveredCatalogue = new Catalogue([nearbyQuest, discoveredNearby, elsewhere, underwayGuide], null);
var discoveredProfile = early with { Quests = early.Quests with { Data = discoveredCatalogue.Entries.Select(q =>
    new Progress(q.RuneLiteId!.Value, q.Name, q == underwayGuide ? QuestState.IN_PROGRESS : QuestState.NOT_STARTED)).ToArray() } };
var discoveredTrip = Planner.Build(discoveredCatalogue, discoveredProfile, earlyPrefs, now);
Check(discoveredTrip.NearbyGuides is [{ Quest: var discoveredGuide }] && discoveredGuide == discoveredNearby &&
    discoveredTrip.AvailableGuides.Any(guide => guide.Quest == underwayGuide),
    "A Wiki start can recommend a nearby unstarted quest while an active quest stays in the general guide list");

var incompleteGuide = guideReward with { Facts = guideReward.Facts! with
    { RequirementsFieldFound = false, Prerequisites = [], SkillGates = [], StructuredSkillGates = [], MinimumQuestPoints = null } };
var uncertainGuideCatalogue = new Catalogue([incompleteGuide, guideTrainingTarget], null);
var unstartedGuide = Planner.Build(uncertainGuideCatalogue, guideRewardProfile, earlyPrefs, now);
var startedGuideProfile = guideRewardProfile with { Quests = guideRewardProfile.Quests with
    { Data = [.. guideRewardProfile.Quests.Data!.Select(q => q.Name == incompleteGuide.Name
        ? q with { State = QuestState.IN_PROGRESS } : q)] } };
var startedGuide = Planner.Build(uncertainGuideCatalogue, startedGuideProfile, earlyPrefs, now);
Check(unstartedGuide.NextGuide == null &&
    startedGuide.NextGuide is { TrainingXpSaved: 0, HasParsedRequirements: false } uncertain &&
    uncertain.Quest == incompleteGuide && startedGuide.Trips.Length == 0 &&
    startedGuide.NextTraining is { Xp: 83 } &&
    startedGuide.Unresolved.Any(p => p.Quest == incompleteGuide),
    "An in-progress guide with incomplete requirements is actionable without promising its XP");
var partialGateGuide = incompleteGuide with { Facts = incompleteGuide.Facts! with
    { SkillGates = ["Cooking 10"], StructuredSkillGates = [new("Cooking", 10, false)] } };
var partialGatePlan = Planner.Build(new([partialGateGuide, guideTrainingTarget], null), startedGuideProfile, earlyPrefs, now);
Check(partialGatePlan.NextGuide == null &&
    partialGatePlan.Unresolved.Any(p => p.Quest == partialGateGuide && p.Reason.Contains("Cooking 10")),
    "Known requirements still block a guide handoff when the page has incomplete facts");

var supportingMini = new Quest("test:optional-mini", "Supporting miniquest", false, RuneLiteId: 20710,
    Facts: new([], [], [], 0, true, StructuredSkillGates: []));
var secondMini = new Quest("test:second-mini", "Dependent miniquest", false, RuneLiteId: 20711,
    Facts: new([], [supportingMini.Name], [], 0, true, StructuredSkillGates: []));
var laterCape = new Quest("test:mini-chain", "Cape quest using miniquests", true, RuneLiteId: 20712,
    Facts: new([], [secondMini.Name], [], 1, true, StructuredSkillGates: []));
var miniChain = new Catalogue([laterCape, secondMini, supportingMini], null);
var miniProfile = early with { Quests = early.Quests with { Data = miniChain.Entries
    .Select(q => new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() } };
Check(GuideHandoffs.Suggest(miniChain, miniProfile, earlyPrefs)?.Quest == supportingMini &&
    Planner.Build(miniChain, miniProfile, earlyPrefs, now).Unresolved
        .Single(p => p.Quest == laterCape).Reason.Contains($"Complete {secondMini.Name} first."),
    "Select the first guide in a transitive miniquest chain and show the immediate blocker");

var chapterNames = new[] { "Recipe for Disaster", "Recipe for Disaster/Another Cook's Quest", "Cook's Assistant" };
var recipe = new Catalogue(catalogue.Entries.Where(q => chapterNames.Contains(q.Name)).ToArray(), null);
var recipeProfile = early with { Quests = early.Quests with { Data = recipe.Entries.Select(q =>
    new Progress(q.RuneLiteId!.Value, q.Name, q.Name == "Cook's Assistant" ? QuestState.FINISHED :
        q.Parent == null ? QuestState.IN_PROGRESS : QuestState.NOT_STARTED)).ToArray() } };
Check(GuideHandoffs.Suggest(recipe, recipeProfile, earlyPrefs)?.Quest.Name == chapterNames[1],
    "Offer an available Recipe for Disaster chapter instead of the overall quest guide");

var timer = new Quest("test:timer", "Timer case", true, Route: new("Timer case", [], [], [],
    [new("plant", "Test", "Start timer", Minutes: 1, PassiveMinutes: 15), new("harvest", "Test", "Return after timer")]));
var filler = new Quest("test:filler", "Parallel case", true, Route: new("Parallel case", [], [], [],
    [new("visit", "Test", "Do another stop", Minutes: 10)]));
var timerProfile = early with { Quests = early.Quests with { Data = [.. early.Quests.Data!,
    new(20102, timer.Name, QuestState.NOT_STARTED), new(20103, filler.Name, QuestState.NOT_STARTED)] } };
var timed = Planner.Build(new([timer, filler], null), timerProfile, earlyPrefs, now, batch: false);
Check(timed.Trips.Select(t => t.Objectives[0].Stop.Key).SequenceEqual(["plant", "visit", "harvest"]) &&
    timed.Trips.Last().Why.Contains("5 min"), "Passive time overlaps another ready objective");
var fillerCatalogue = new Catalogue([filler], null);
var fillerTrip = Planner.Build(fillerCatalogue, timerProfile, earlyPrefs, now).Trips.Single();
var savedFillerTrip = Planner.Build(fillerCatalogue, timerProfile, earlyPrefs, now, currentTrip: fillerTrip).Trips.Single();
Check(savedFillerTrip.Why == "Your saved next stop is still available.",
    "A retained single stop explains why it stays first");

var garden = catalogue.Entries.Single(q => q.Name == "Garden of Tranquillity");
var gardenCatalogue = new Catalogue([garden, .. catalogue.Entries.Where(q => garden.Route!.Requires.Contains(q.Name))], null);
var gardenKey = Planner.CheckpointKey(garden);
var classicSupplyNames = new[] { "Witch's Potion", "Pirate's Treasure", "The Knight's Sword" };
var classicSupplyCatalogue = new Catalogue(catalogue.Entries.Where(q => classicSupplyNames.Contains(q.Name)).ToArray(), null);
var classicSupplyProfile = early with
{
    Quests = early.Quests with { Data = classicSupplyCatalogue.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name, QuestState.NOT_STARTED)).ToArray() },
    Stats = early.Stats with { Data = new(early.Stats.Data!) { ["Mining"] = new(10, 10, Experience.At(10)) } },
    Inventory = new([], now, "Ready"),
    Bank = new([], now, "Ready"),
    Equipment = new([new(3, 1275, 1, "Rune pickaxe")], now, "Ready")
};
var classicSupplyPlan = Planner.Build(classicSupplyCatalogue, classicSupplyProfile, earlyPrefs, now);
var classicCarry = classicSupplyPlan.Trips.SelectMany(t => t.Supplies).ToArray();
Check(classicCarry.Contains(new("Obtain elsewhere", "Burnt meat", 1)) &&
    classicCarry.Contains(new("Obtain elsewhere", "Coins", 60)) &&
    classicCarry.Contains(new("Buy on GE", "Bronze pickaxe", 1)) &&
    classicCarry.All(line => line.Item != "Rune pickaxe") &&
    Feasibility.Validate(classicSupplyPlan, classicSupplyProfile, earlyPrefs, now, classicSupplyCatalogue).Length == 0,
    "Non-GE supplies have a non-GE action, and a level 10 miner gets a purchasable and usable pickaxe");
var skilledMiner = classicSupplyProfile with { Stats = classicSupplyProfile.Stats with
    { Data = new(classicSupplyProfile.Stats.Data!) { ["Mining"] = new(41, 41, Experience.At(41)) } } };
var skilledMinerPrefs = earlyPrefs with { Ironman = true };
var skilledMinerPlan = Planner.Build(classicSupplyCatalogue, skilledMiner, skilledMinerPrefs, now);
Check(skilledMinerPlan.Trips.SelectMany(t => t.Supplies).Contains(new("Keep equipped", "Rune pickaxe", 1)) &&
    skilledMinerPlan.Trips.SelectMany(t => t.Supplies).All(line => line.Action != "Buy on GE") &&
    Feasibility.Validate(skilledMinerPlan, skilledMiner, skilledMinerPrefs, now, classicSupplyCatalogue).Length == 0,
    "An Ironman who meets the Mining gate keeps their equipped higher-tier pickaxe");
var gardenProfile = advanced with
{
    Quests = advanced.Quests with { Data = gardenCatalogue.Entries.Select(q =>
        new Progress(q.RuneLiteId!.Value, q.Name, q == garden ? QuestState.IN_PROGRESS : QuestState.FINISHED)).ToArray() }
};
var startGarden = advancedPrefs.WithCheckpoint(garden, 0, now) with { Ironman = false };
var gardenWatering = gardenProfile with
{
    Inventory = new([], now, "Ready"),
    Bank = new([], now, "Ready")
};
var gardenWithCan = gardenWatering with
    { Bank = new([new(0, 5336, 1, "Watering can(4)")], now, "Ready") };
var gardenWateringLines = Planner.Build(gardenCatalogue, gardenWatering, startGarden, now).Trips[0].Supplies;
var gardenOwnedLines = Planner.Build(gardenCatalogue, gardenWithCan, startGarden, now).Trips[0].Supplies;
Check(gardenWateringLines.Contains(new("Buy on GE", "Watering can", 1)) &&
    gardenOwnedLines.Contains(new("Withdraw", "Watering can(4)", 1)) &&
    gardenOwnedLines.All(line => line is not { Action: "Buy on GE", Item: "Watering can" }),
    "Garden of Tranquillity buys the GE-listed can only when the bank has no usable alternative");
var planted = advancedPrefs.WithCheckpoint(garden, 2, now);
var reopened = JsonSerializer.Deserialize<Preferences>(JsonSerializer.Serialize(planted, ExportReader.Json), ExportReader.Json)!;
var reopenedGarden = Planner.Build(gardenCatalogue, gardenProfile,
    reopened.WithCheckpoint(garden, 2, now.AddMinutes(3)), now.AddMinutes(3));
var grownGarden = Planner.Build(gardenCatalogue, gardenProfile, reopened, now.AddMinutes(15));
Check(reopenedGarden.Trips is [var returnToGarden] && returnToGarden.WaitMinutes == 6 &&
    returnToGarden.Objectives is [{ Stop.Key: "show-king" }] && grownGarden.Trips is [{ WaitMinutes: 0 }] &&
    Feasibility.Validate(reopenedGarden, gardenProfile, reopened, now.AddMinutes(3), gardenCatalogue).Length == 0 &&
    reopened.WithCheckpoint(garden, 1, now).CheckpointTimers?.ContainsKey(gardenKey) == false &&
    reopened.WithCheckpoint(garden, -1, now).Checkpoints?.ContainsKey(gardenKey) == false,
    "Palace growth survives reopening, overlaps the return travel and clears on rewind");
var missingGardenWait = reopenedGarden.Trips.Single() with { WaitMinutes = 0, Minutes = reopenedGarden.Minutes - 6 };
var waitlessGarden = reopenedGarden with { Trips = [missingGardenWait], Minutes = missingGardenWait.Minutes };
var waitFindings = Feasibility.Validate(waitlessGarden, gardenProfile, reopened, now.AddMinutes(3), gardenCatalogue);
Check(waitFindings.Any(f => f.StartsWith("Wait time mismatch", StringComparison.Ordinal)) &&
    waitFindings.Any(f => f.StartsWith("Trip time mismatch", StringComparison.Ordinal)),
    "Replay uses the actual remaining garden wait and rejects a forecast that drops that time");

var workOrder = new Quest("test:work-order", "Same workshop", true, Route: new("Same workshop", [], [], [],
    [new("prepare", "Workshop", "Prepare the order", Needs: [new("Raw fitting", 2)],
        Produces: [new("Prepared fitting", Ge: false)]),
     new("deliver", "Workshop", "Deliver the order", Needs: [new("Prepared fitting", Ge: false), new("Fastener")])]));
var workshop = new Catalogue([workOrder], null);
var workshopProfile = early with
{
    Quests = early.Quests with { Data = [new(20501, workOrder.Name, QuestState.NOT_STARTED)] },
    Inventory = early.Inventory with { Data = [] },
    Bank = early.Bank with { Data = [new(0, 20502, 2, "Raw fitting"), new(1, 20503, 1, "Fastener")] }
};
var combinedWorkshop = Planner.Build(workshop, workshopProfile, earlyPrefs, now);
var separateWorkshop = Planner.Build(workshop, workshopProfile, earlyPrefs, now, batch: false);
Check(combinedWorkshop.Trips is [var departure] && departure.Objectives.Select(o => o.Index).SequenceEqual([0, 1]) &&
    departure.Supplies.All(l => l.Item != "Prepared fitting") && departure.BankVisit &&
    separateWorkshop.BankVisits == 2 && Feasibility.Validate(combinedWorkshop, workshopProfile, earlyPrefs, now, workshop).Length == 0,
    "Consecutive checkpoints share one withdrawal and consume a fitting produced earlier in the trip");
var workshopTrip = combinedWorkshop.Trips.Single();
var originalOrder = workshopTrip.Objectives[0];
var forgedOrder = originalOrder with
{
    Stop = originalOrder.Stop with { Needs = [], Produces = [new("Prepared fitting", 15, Ge: false)] },
    Quest = workOrder with { Route = workOrder.Route! with { Rewards = [new("Smithing", 100_000)] } }
};
var tamperedWorkshop = combinedWorkshop with { Trips =
    [workshopTrip with { Objectives = [forgedOrder, workshopTrip.Objectives[1]] }] };
Check(Feasibility.Validate(tamperedWorkshop, workshopProfile, earlyPrefs, now, workshop)
        .Any(f => f.Contains("differs from the catalogue", StringComparison.Ordinal)) &&
    !Feasibility.Validate(tamperedWorkshop, workshopProfile, earlyPrefs, now, workshop)
        .Any(f => f.Contains("Inventory or supply mismatch", StringComparison.Ordinal)),
    "Feasibility flags fabricated checkpoint effects and replays supplies from the authoritative catalogue");
var ambiguousWorkshop = workshopProfile with
{
    Quests = workshopProfile.Quests with { Data = [new(20501, workOrder.Name, QuestState.IN_PROGRESS)] }
};
Check(Feasibility.Validate(combinedWorkshop, ambiguousWorkshop, earlyPrefs, now, workshop)
    .Any(f => f.Contains("Checkpoint needs confirmation", StringComparison.Ordinal)),
    "Feasibility rejects an assumed checkpoint for a started multi-stop quest");
var largeOrder = workOrder with { Route = workOrder.Route! with { Stops =
    [workOrder.Route!.Stops[0] with { Needs = [new("Raw fitting", 15)] },
     workOrder.Route!.Stops[1] with { Needs = [new("Prepared fitting", Ge: false), new("Fastener", 12)] }] } };
var largeWorkshop = new Catalogue([largeOrder], null);
var largeProfile = workshopProfile with { Bank = workshopProfile.Bank with
    { Data = [new(0, 20502, 15, "Raw fitting"), new(1, 20503, 12, "Fastener")] } };
var separateLoads = Planner.Build(largeWorkshop, largeProfile, earlyPrefs, now);
Check(separateLoads.Trips.Length == 2 && separateLoads.BankVisits == 2 &&
    Feasibility.Validate(separateLoads, largeProfile, earlyPrefs, now, largeWorkshop).Length == 0,
    "Keep two bank loads when combined staging would break the slot reserve");
var depositedOrder = workOrder with { Route = workOrder.Route! with { Stops =
    [new("dispatch", "Workshop", "Dispatch the parcel", Needs: [new("Parcel", 6)]),
     new("receipt", "Office", "Retrieve the permit", Needs: [new("Permit", Ge: false)])] } };
var depositedWorkshop = new Catalogue([depositedOrder], null);
var crowded = workshopProfile with
{
    Inventory = workshopProfile.Inventory with
    { Data = [.. Enumerable.Range(0, 20).Select(i => new Item(i, 20504, 1, "Junk")), new(20, 20505, 1, "Permit")] },
    Bank = workshopProfile.Bank with { Data = null, Message = "Missing" }
};
var deposited = Planner.Build(depositedWorkshop, crowded, earlyPrefs, now);
Check(deposited.Trips[0].Supplies.Contains(new Line("Deposit", "Permit", 1)) &&
    deposited.Trips[1].Supplies.Contains(new Line("Withdraw", "Permit", 1)) &&
    Feasibility.Validate(deposited, crowded, earlyPrefs, now, depositedWorkshop).Length == 0,
    "A planned deposit makes a known item withdrawable even with a missing original bank export");

var overflow = new Quest("overflow", "Overflow case", true, Route: new("Overflow case", [], [], [],
    [new("drop", "Test", "Obtain items", Produces: [new("Unstackable drop", 26)])]));
var moreStates = early with { Quests = early.Quests with { Data = [..early.Quests.Data!, new(99999, overflow.Name, QuestState.NOT_STARTED)] } };
var overflowPlan = Planner.Build(new([overflow], null), moreStates, earlyPrefs, now);
Check(overflowPlan.Trips.Length == 0 && overflowPlan.Unresolved.Single().Reason.Contains("inventory slot reserve"),
    "Reject 28-slot overflow after pickup and explain the block");
var locked = overflow with { Route = overflow.Route! with
    { Stops = [new("visit", "Guild", "Go inside", Unlock: "Guild invitation")] } };
var lockedPlan = Planner.Build(new([locked], null), moreStates, earlyPrefs, now);
Check(lockedPlan.Trips.Length == 0 && lockedPlan.Unresolved.Single().Reason == "Confirm Guild invitation before the stop in Guild.",
    "Name the missing access and destination when a checkpoint is locked");

var temp = Path.Combine(Path.GetTempPath(), "QuestWeaver-test-" + Guid.NewGuid().ToString("N"));
Directory.CreateDirectory(temp);
try
{
    var windowsHome = Path.Combine(temp, "Windows profile");
    var launcherHome = Path.Combine(temp, "Custom Java home");
    var local = Path.Combine(temp, "Local");
    var roaming = Path.Combine(temp, "Roaming");
    var launcher = Path.Combine(local, "RuneLite");
    Directory.CreateDirectory(launcher);
    await File.WriteAllTextAsync(Path.Combine(launcher, "settings.json"),
        JsonSerializer.Serialize(new { jvmArguments = new[] { "-Xmx768m", "-Duser.home=" + launcherHome } }));
    var roots = ExportDiscovery.WindowsRoots(windowsHome, windowsHome, null, null, local, roaming);
    var usualExports = Path.Combine(windowsHome, ".runelite", "character-exporter");
    var customExports = Path.Combine(launcherHome, ".runelite", "character-exporter");
    Check(roots.Count(r => r == usualExports) == 1 && roots.Contains(customExports) &&
        ExportDiscovery.Find(roots).Folders.Length == 0, "Discovery searches the Windows profile and the launcher's custom Java home once each");
    var usualProfile = Path.Combine(usualExports, "First example");
    var customProfile = Path.Combine(customExports, "Second example");
    Directory.CreateDirectory(usualProfile);
    Directory.CreateDirectory(customProfile);
    Directory.CreateDirectory(Path.Combine(usualExports, "No exports here"));
    File.Copy(Path.Combine(Fixture("early"), "character.json"), Path.Combine(usualProfile, "character.json"));
    File.Copy(Path.Combine(Fixture("early"), "quests.json"), Path.Combine(usualProfile, "quests.json"));
    File.Copy(Path.Combine(Fixture("advanced"), "bank.json"), Path.Combine(customProfile, "bank.json"));
    var discovered = ExportDiscovery.Find(roots);
    Check(discovered.Folders is [
        { Name: "First example", ReadyToConnect: true, HasBank: false },
        { Name: "Second example", ReadyToConnect: false, HasBank: true }],
        "Discovery surfaces complete and partial profiles, excluding empty directories");
    Check(ExportDiscovery.Find(ExportDiscovery.BrowseRoots(customProfile)).Folders.Single().Path == customProfile &&
        ExportDiscovery.Find(ExportDiscovery.BrowseRoots(Path.GetDirectoryName(usualExports)!)).Folders.Single().Path == usualProfile &&
        ExportDiscovery.Find(ExportDiscovery.BrowseRoots(usualExports)).Folders.Single().Path == usualProfile,
        "Browse accepts the plugin's opened character directory, exporter root and RuneLite root");

    foreach (var file in Directory.EnumerateFiles(Fixture("advanced")))
        File.Copy(file, Path.Combine(temp, Path.GetFileName(file)));
    var reader = new ExportReader(temp);
    _ = await reader.Refresh();
    var questsFile = Path.Combine(temp, "quests.json");
    var old = await File.ReadAllTextAsync(questsFile);
    await File.WriteAllTextAsync(questsFile, "{");
    var refresh = reader.Refresh();
    await Task.Delay(40);
    await File.WriteAllTextAsync(questsFile, old);
    Check((await refresh).Quests.Message == "Ready", "Retry partial writes");
    await File.WriteAllTextAsync(questsFile, "{");
    var kept = await reader.Refresh();
    Check(kept.Quests.Data != null && kept.Quests.Message.Contains("last good"), "Last good dataset after malformed file");
    Check(early.Quests.Data!.Any(q => q.Name == "Underground Pass" && q.State != QuestState.FINISHED) ||
        early.Quests.Data!.All(q => q.Name != "Underground Pass"), "Export readers isolate account data");
    var export = System.Text.Json.Nodes.JsonNode.Parse(old)!;
    var regicide = export["quests"]!.AsArray().Single(q => q!["name"]!.GetValue<string>() == "Regicide")!;
    regicide["state"] = "IN_PROGRESS";
    await File.WriteAllTextAsync(questsFile, export.ToJsonString());
    var updated = await reader.Refresh();
    var fromCheckpoint = Planner.Build(catalogue, updated, advancedPrefs with
        { Checkpoints = new() { ["rl:119"] = 1 } }, now);
    Check(fromCheckpoint.Trips.SelectMany(t => t.Objectives).First(o => o.Quest.Name == "Regicide").Index == 1 &&
          updated.Quests.Data!.Single(q => q.Name == "Regicide").State == QuestState.IN_PROGRESS,
        "Export update preserves a confirmed checkpoint");
    ((System.Text.Json.Nodes.JsonObject)regicide).Remove("state");
    await File.WriteAllTextAsync(questsFile, export.ToJsonString());
    Check((await reader.Refresh()).Quests.Data!.Single(q => q.Id == 119).State == QuestState.IN_PROGRESS,
        "Missing quest state does not turn an in-progress quest into NOT_STARTED");

    var newerStamp = now.AddSeconds(-2);
    var statsFile = Path.Combine(temp, "character.json");
    var stats = System.Text.Json.Nodes.JsonNode.Parse(await File.ReadAllTextAsync(statsFile))!;
    stats["session_id"] = "synthetic-login-two";
    stats["exported_at"] = newerStamp;
    await File.WriteAllTextAsync(statsFile, stats.ToJsonString());
    var splitSession = await reader.Refresh();
    Check(splitSession.CoreSessionMismatch && splitSession.Bank.Data is { Length: > 0 } &&
        !splitSession.Bank.Fresh(now, TimeSpan.FromHours(12)),
        "A recent bank from an earlier RuneLite session remains available context but cannot authorise purchases");
    export["session_id"] = "synthetic-login-two";
    export["exported_at"] = newerStamp;
    regicide["state"] = "IN_PROGRESS";
    await File.WriteAllTextAsync(questsFile, export.ToJsonString());
    var secondSession = await reader.Refresh();
    Check(!secondSession.CoreSessionMismatch && secondSession.Bank.Message == "Previous RuneLite session" &&
        secondSession.Inventory.Message == "Previous RuneLite session",
        "Matching login exports restore planning while old containers remain unconfirmed");
    var bankFile = Path.Combine(temp, "bank.json");
    var bank = System.Text.Json.Nodes.JsonNode.Parse(await File.ReadAllTextAsync(bankFile))!;
    bank["session_id"] = "synthetic-login-two";
    bank["exported_at"] = now;
    await File.WriteAllTextAsync(bankFile, bank.ToJsonString());
    Check((await reader.Refresh()).Bank.Fresh(now, TimeSpan.FromHours(12)),
        "Reopening the bank in the current RuneLite session restores freshness");
    await File.WriteAllTextAsync(questsFile, old);
    var rollback = await reader.Refresh();
    Check(rollback.Quests.Message.StartsWith("Older file", StringComparison.Ordinal) &&
        rollback.Quests.Data!.Single(q => q.Id == 119).State == QuestState.IN_PROGRESS,
        "An out-of-order export cannot overwrite a more recent last-known-good quest state");

    var relogAt = now.AddMinutes(5);
    stats["reason"] = "initial_game_tick";
    stats["exported_at"] = relogAt;
    export["reason"] = "game_state_changed";
    export["exported_at"] = relogAt;
    await File.WriteAllTextAsync(statsFile, stats.ToJsonString());
    await File.WriteAllTextAsync(questsFile, export.ToJsonString());
    var afterRelog = await reader.Refresh();
    var firstReadAfterRelog = await new ExportReader(temp).Refresh();
    Check(!afterRelog.CoreSessionMismatch && afterRelog.Bank.Data is { Length: > 0 } &&
        afterRelog.Bank.Message == "Before latest RuneLite login" &&
        firstReadAfterRelog.Bank.Message == afterRelog.Bank.Message &&
        !afterRelog.Bank.Fresh(relogAt, Snapshot.ContainerAge),
        "A same-session login marker suspends earlier bank data even on a fresh QuestWeaver launch");
    stats["reason"] = "stat_changed";
    stats["exported_at"] = relogAt.AddSeconds(5);
    export["reason"] = "manual_panel";
    export["exported_at"] = relogAt.AddSeconds(5);
    await File.WriteAllTextAsync(statsFile, stats.ToJsonString());
    await File.WriteAllTextAsync(questsFile, export.ToJsonString());
    Check((await reader.Refresh()).Bank.Message == "Before latest RuneLite login",
        "Ordinary exports after a same-session relog preserve the observed login boundary");
    bank["exported_at"] = relogAt.AddSeconds(10);
    await File.WriteAllTextAsync(bankFile, bank.ToJsonString());
    Check((await reader.Refresh()).Bank.Fresh(relogAt.AddSeconds(10), Snapshot.ContainerAge),
        "A bank opened after the same-session login is confirmed again");
    stats["reason"] = "initial_game_tick";
    stats["world"] = 321;
    stats["exported_at"] = relogAt.AddSeconds(20);
    await File.WriteAllTextAsync(statsFile, stats.ToJsonString());
    Check((await reader.Refresh()).Bank.Fresh(relogAt.AddSeconds(20), Snapshot.ContainerAge),
        "A stats-only world hop does not invalidate the confirmed bank");

    var wikiHandler = new MockWiki();
    using var simulatedWiki = new HttpClient(wikiHandler);
    var wiki = new WikiCatalogue(simulatedWiki, Path.Combine(temp, "wiki.json"));
    var fetched = await wiki.Refresh(default);
    Check(fetched.Entries.Any(q => q.Name == "New Cape Quest" && q.Cape && q.Route == null && q.ListedQuestPoints == 5),
        "New Wiki quest stays visible with the reward from its rendered index row");
    var offline = new WikiCatalogue(new HttpClient(), Path.Combine(temp, "wiki.json")).Cached();
    Check(offline?.Entries.Single().Revision == 99, "Offline catalogue reopens with revision");
    Check(fetched.Entries.Single() is { GuideRevision: null, Facts.FullGuideSections: ["Explore the island"] },
        "Missing quick guide falls back to walkthrough headings from the full quest page");
    wikiHandler.QuickRevision = 300;
    var withQuick = await wiki.Refresh(default);
    Check(withQuick.Entries.Single() is { GuideRevision: 300, QuickGuideSections: ["Meet the captain"], Route: null } &&
        wikiHandler.QuestRevisionReads == 1,
        "A newly added quick guide is fetched without downloading unchanged quest text or creating checkpoints");
    wikiHandler.QuickRevision = 301;
    Check((await wiki.Refresh(default)).Entries.Single() is { Revision: 99, GuideRevision: 301,
        QuickGuideSections: ["Return to the harbour"] } && wikiHandler.QuestRevisionReads == 1,
        "A guide-only edit updates the cached guide independently of its quest page");
    using var renamedClient = new HttpClient(new MockWiki(renamed: true));
    var renamed = await new WikiCatalogue(renamedClient, Path.Combine(temp, "wiki.json")).Refresh(default);
    Check(renamed.Entries.Single().Key == fetched.Entries.Single().Key &&
        renamed.Entries.Single().Name == "Renamed Cape Quest", "Renames retain the same Wiki page ID");
    using var failingClient = new HttpClient(new MockWiki(broken: true));
    var failingWiki = new WikiCatalogue(failingClient, Path.Combine(temp, "wiki.json"));
    try { await failingWiki.Refresh(default); }
    catch (HttpRequestException) { }
    Check(failingWiki.Cached()?.Entries.Single().Revision == 100, "Failed Wiki refresh preserves the last valid cache");
    var cachePath = Path.Combine(temp, "damaged-wiki.json");
    var damagedWiki = new WikiCatalogue(failingClient, cachePath);
    var damagedQuest = fetched.Entries.Single();
    foreach (var damaged in new[]
    {
        fetched with { Entries = [damagedQuest, damagedQuest] },
        fetched with { Entries = [damagedQuest with { Facts = damagedQuest.Facts! with { Prerequisites = null! } }] }
    })
    {
        await File.WriteAllTextAsync(cachePath, JsonSerializer.Serialize(damaged, ExportReader.Json));
        var recovered = Catalogue.Available(damagedWiki.Cached());
        Check(damagedWiki.Cached() == null && Planner.Build(recovered, early, earlyPrefs, now).Trips.Length > 0,
            "A structurally damaged Wiki cache falls back to a usable bundled route");
    }
    var fallback = Planner.Build(fetched, early, earlyPrefs, now).Unresolved.Single();
    Check(fallback.Reason.Contains("Check requirements and supplies in the guide.") &&
        fallback.Reason.Contains("Refresh the quest export") && fallback.Quest.Guide.Contains("New_Cape_Quest"),
        "Unsupported page has a visible guide and export fallback without assuming its requirements");
}
finally { Directory.Delete(temp, true); }

Console.WriteLine($"Early fixture: {e.Trips.Length}/{baseline.Trips.Length} trips, {e.BankVisits}/{baseline.BankVisits} bank visits, {e.Minutes}/{baseline.Minutes} minutes (batched/baseline).");
var advancedBaseline = Planner.Build(catalogue, advanced, advancedPrefs, now, batch: false);
if (Feasibility.Validate(baseline, early, earlyPrefs, now, catalogue).Length != 0 ||
    Feasibility.Validate(advancedBaseline, advanced, advancedPrefs, now, catalogue).Length != 0)
    throw new InvalidOperationException("A quest-by-quest baseline did not pass feasibility replay.");
Console.WriteLine($"Advanced fixture: {a.Trips.Length}/{advancedBaseline.Trips.Length} trips, {a.BankVisits}/{advancedBaseline.BankVisits} bank visits, {a.Minutes}/{advancedBaseline.Minutes} minutes (batched/baseline).");
Console.WriteLine($"Unresolved: early {e.Unresolved.Length}, advanced {a.Unresolved.Length}. Training target XP: early {e.NextTraining?.Xp}, advanced {a.NextTraining?.Xp}.");
foreach (var (label, profile, prefs) in new[] { ("Early", early, earlyPrefs), ("Advanced", advanced, advancedPrefs) })
{
    var grouped = Planner.Build(catalogue, profile, prefs, now, projectTraining: true);
    var separate = Planner.Build(catalogue, profile, prefs, now, batch: false, projectTraining: true);
    Check(Feasibility.Validate(grouped, profile, prefs, now, catalogue).Length == 0 &&
        Feasibility.Validate(separate, profile, prefs, now, catalogue).Length == 0,
        $"{label} training forecasts pass independent replay");
    Console.WriteLine($"{label} forecasts (grouped/baseline): {grouped.Trips.Length}/{separate.Trips.Length} trips, " +
        $"{grouped.BankVisits}/{separate.BankVisits} bank visits, {grouped.TrainingXp}/{separate.TrainingXp} training XP, " +
        $"{grouped.EstimatedTotalMinutes}/{separate.EstimatedTotalMinutes} total minutes. " +
        $"Same checkpoints: {grouped.CoversSameCheckpoints(separate)}.");
}
Console.WriteLine($"{checks} checks passed.");
return 0;

file sealed class MockWiki(bool renamed = false, bool broken = false) : HttpMessageHandler
{
    public int? QuickRevision { get; set; }
    public int QuestRevisionReads { get; private set; }

    protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken cancellationToken)
    {
        if (broken) return Task.FromResult(new HttpResponseMessage(HttpStatusCode.Forbidden));
        var query = request.RequestUri!.Query;
        var json = query.Contains("action=parse")
            ? """{"parse":{"revid":200,"text":"<tr data-rowid=\"New Cape Quest\"><td>1</td><td><a href=\"/w/New_Cape_Quest\" title=\"New Cape Quest\">Title</a></td><td>Novice</td><td>Short</td><td>5</td></tr>"}}"""
            : query.Contains("%2FQuick%20guide", StringComparison.OrdinalIgnoreCase) ||
                query.Contains("/Quick%20guide", StringComparison.OrdinalIgnoreCase)
                ? QuickRevision is int revision
                    ? """{"query":{"pages":[{"pageid":36,"title":"New Cape Quest/Quick guide","lastrevid":GUIDE_REV}]}}"""
                        .Replace("GUIDE_REV", revision.ToString(System.Globalization.CultureInfo.InvariantCulture), StringComparison.Ordinal)
                    : """{"query":{"pages":[{"title":"New Cape Quest/Quick guide","missing":true}]}}"""
                : query.Contains("revids=300", StringComparison.Ordinal)
                    ? """{"query":{"pages":[{"pageid":36,"revisions":[{"revid":300,"slots":{"main":{"content":"==Walkthrough==\n===Meet the captain===\n==Rewards=="}}}]}]}}"""
                : query.Contains("revids=301", StringComparison.Ordinal)
                    ? """{"query":{"pages":[{"pageid":36,"revisions":[{"revid":301,"slots":{"main":{"content":"==Walkthrough==\n===Return to the harbour===\n==Rewards=="}}}]}]}}"""
            : query.Contains("prop=info")
                ? """{"query":{"pages":[{"pageid":32,"title":"New Cape Quest","lastrevid":99}]}}"""
                : """{"query":{"pages":[{"pageid":32,"revisions":[{"revid":99,"slots":{"main":{"content":"unexpected layout\n==Walkthrough==\n===Explore the island===\n==Rewards=="}}}]}]}}""";
        if (query.Contains("revids=99", StringComparison.Ordinal) || query.Contains("revids=100", StringComparison.Ordinal))
            QuestRevisionReads++;
        if (renamed) json = json.Replace("New Cape Quest", "Renamed Cape Quest", StringComparison.Ordinal)
            .Replace("99", "100", StringComparison.Ordinal);
        return Task.FromResult(new HttpResponseMessage(HttpStatusCode.OK) { Content = new StringContent(json) });
    }
}
