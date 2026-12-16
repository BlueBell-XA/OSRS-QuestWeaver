using System.Net;
using System.Text.Json;
using QuestWeaver;

if (args.Contains("--live-wiki", StringComparer.Ordinal))
{
    using var client = WikiCatalogue.CreateClient();
    using var timeout = new CancellationTokenSource(TimeSpan.FromMinutes(3));
    var cachePath = Path.Combine(Path.GetTempPath(), "qw-wiki-" + Guid.NewGuid().ToString("N"), "wiki.json");
    try
    {
        var live = await new WikiCatalogue(client, cachePath).Refresh(timeout.Token);
        Console.WriteLine($"Live Wiki index: {live.Entries.Count(q => q.Cape)} cape entries");
    }
    catch (Exception ex) when (ex is HttpRequestException or IOException or OperationCanceledException)
    {
        Console.Error.WriteLine("Live Wiki check failed: " + ex.Message);
        return 1;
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
var catalogue = Catalogue.Offline();
var earlyPrefs = new Preferences(Ironman: false);
var advancedPrefs = new Preferences(QuestPoints: 180, Unlocks: ["Warriors’ Guild access"]);
var e = Planner.Build(catalogue, early, earlyPrefs, now);
var a = Planner.Build(catalogue, advanced, advancedPrefs, now);
var baseline = Planner.Build(catalogue, early, earlyPrefs, now, batch: false);
Check(e.Trips.Length > 0 && e.Trips[0].Supplies.Length > 0, "Fresh export fixture produces a populated Next Trip");
Check(e.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest.Name == "Cook's Assistant"), "Early quest appears");
Check(a.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest.Name == "While Guthix Sleeps"), "WGS eligible at 65 Farming and 62 Hunter");
Check(e.Trips.Length != a.Trips.Length && !e.Trips[0].Supplies.SequenceEqual(a.Trips[0].Supplies), "Profiles change route and supplies");
Check(Feasibility.Validate(e, early, earlyPrefs, now).Length == 0, "Early modelled route replay");
Check(Feasibility.Validate(a, advanced, advancedPrefs, now).Length == 0, "Advanced modelled route replay");
Check(JsonSerializer.Serialize(e) == JsonSerializer.Serialize(Planner.Build(catalogue, early, earlyPrefs, now)), "Deterministic planning");
Check(e.Trips.Length < baseline.Trips.Length, "Shared-region batching beats baseline trip count");
Check(e.Trips.SelectMany(t => t.Supplies).Any(s => s.Action == "Withdraw" && s.Item == "Egg"), "Account for bank quantities");
Check(a.Trips.SelectMany(t => t.Supplies).All(s => s.Action != "Buy on GE"), "Ironman avoids purchases");
var stale = Planner.Build(catalogue, early, earlyPrefs, now.AddDays(1));
var missing = Planner.Build(catalogue, early with { Bank = new(null, null, "Missing") }, earlyPrefs, now);
Check(new[] { stale, missing }.All(p => p.Trips.SelectMany(t => t.Supplies).All(l => l.Action != "Buy on GE")), "Stale and missing bank never imply purchases");

Check(WikiCatalogue.ExtractKnownSkillGates("==Requirements==\n* {{SCP|Farming|65}}\n==Rewards==\n{{SCP|Hunter|62}}").SequenceEqual(["Farming 65"]), "Wiki parser reads explicit gates only in requirements");
var combined = a.Trips.SelectMany(t => t.Objectives).ToArray();
Check(combined.Any(o => o.Stop.Objective.Contains("second barrel")) &&
    combined.Any(o => o.Stop.Produces?.Count(i => i.Name == "Naphtha") == 2), "Regicide takes and distils the spare barrel");
var mourning = a.Trips.Single(t => t.Objectives.Any(o => o.Quest.Name == "Mourning's End Part I"));
Check(combined.Any(o => o.Stop.Key == "bomb") &&
    mourning.Supplies.Any(x => x.Item == "Naphtha" && x.Action is "Keep" or "Withdraw"),
    "Carry or withdraw the spare plain naphtha for Mourning’s End after Regicide and Roving Elves");
var own = advanced with { Bank = advanced.Bank with { Data = [.. advanced.Bank.Data!, new(3, 3213, 1, "Naphtha")] } };
Check(!Planner.Build(catalogue, own, advancedPrefs, now).Trips.SelectMany(t => t.Objectives)
    .Any(o => o.Stop.Objective.Contains("second barrel")), "Do not source spare naphtha when owned");
var regicideStarted = advanced with { Quests = advanced.Quests with
    { Data = advanced.Quests.Data!.Select(q => q.Name == "Regicide" ? q with { State = QuestState.IN_PROGRESS } : q).ToArray() } };
Check(Planner.Build(catalogue, regicideStarted, advancedPrefs, now).Unresolved.Any(q =>
    q.Quest.Name == "Regicide" && q.Reason.Contains("Confirm")), "In-progress export needs a Regicide checkpoint");
Check(!Travel.CanCharterTyras(true, false, true) && Travel.CanCharterTyras(false, false, true) &&
    Travel.CanCharterTyras(true, true, false), "Port Tyras charter direction and Regicide gate");

var lateQuest = new Quest("test:farming", "Synthetic farming gate", true, Route:
    new("Synthetic farming gate", [new("Farming", 66)], [], [], [new("done","Test","Complete")]));
var xpCatalogue = new Catalogue([.. catalogue.Entries, lateQuest], null);
var modified = advanced with { Quests = advanced.Quests with { Data = [.. advanced.Quests.Data!, new(20001, lateQuest.Name, QuestState.NOT_STARTED)] } };
var xpPlan = Planner.Build(xpCatalogue, modified, advancedPrefs, now);
var seq = xpPlan.Trips.SelectMany(t => t.Objectives).Select(o => o.Quest.Name).ToList();
Check(seq.IndexOf("While Guthix Sleeps") >= 0 && seq.IndexOf(lateQuest.Name) > seq.IndexOf("While Guthix Sleeps"),
    "WGS reward unlocks a later farming gate before training");
Check(Feasibility.Validate(xpPlan, modified, advancedPrefs, now).Length == 0, "XP route replay");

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
var lightPlan = Planner.Build(new([lampQuest, lockQuest], null), lightProfile, earlyPrefs, now);
Check(lightPlan.Trips.SelectMany(t => t.Lamps ?? []).Single().Skill == "Farming" &&
    lightPlan.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest == lockQuest) &&
    Feasibility.Validate(lightPlan, lightProfile, earlyPrefs, now).Length == 0, "Eligible lamp XP is allocated and validated");

var timer = new Quest("test:timer", "Timer case", true, Route: new("Timer case", [], [], [],
    [new("plant", "Test", "Start timer", Minutes: 1, PassiveMinutes: 15), new("harvest", "Test", "Return after timer")]));
var filler = new Quest("test:filler", "Parallel case", true, Route: new("Parallel case", [], [], [],
    [new("visit", "Test", "Do another stop", Minutes: 10)]));
var timerProfile = early with { Quests = early.Quests with { Data = [.. early.Quests.Data!,
    new(20102, timer.Name, QuestState.NOT_STARTED), new(20103, filler.Name, QuestState.NOT_STARTED)] } };
var timed = Planner.Build(new([timer, filler], null), timerProfile, earlyPrefs, now, batch: false);
Check(timed.Trips.Select(t => t.Objectives[0].Stop.Key).SequenceEqual(["plant", "visit", "harvest"]) &&
    timed.Trips.Last().Why.Contains("5 min"), "Passive time overlaps another ready objective");

var overflow = new Quest("overflow", "Overflow case", true, Route: new("Overflow case", [], [], [],
    [new("drop", "Test", "Obtain items", Produces: [new("Unstackable drop", 26)])]));
var moreStates = early with { Quests = early.Quests with { Data = [..early.Quests.Data!, new(99999, overflow.Name, QuestState.NOT_STARTED)] } };
Check(Planner.Build(new([overflow], null), moreStates, earlyPrefs, now).Trips.Length == 0, "Reject 28-slot overflow after pickup");

var temp = Path.Combine(Path.GetTempPath(), "QuestWeaver-test-" + Guid.NewGuid().ToString("N"));
Directory.CreateDirectory(temp);
try
{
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
    await File.WriteAllTextAsync(questsFile, old.Replace("\"name\": \"Regicide\",\n      \"state\": \"NOT_STARTED\"",
        "\"name\": \"Regicide\",\n      \"state\": \"IN_PROGRESS\"", StringComparison.Ordinal));
    var updated = await reader.Refresh();
    var fromCheckpoint = Planner.Build(catalogue, updated, advancedPrefs with
        { Checkpoints = new() { ["rl:119"] = 1 } }, now);
    Check(fromCheckpoint.Trips.SelectMany(t => t.Objectives).First(o => o.Quest.Name == "Regicide").Index == 1 &&
          updated.Quests.Data!.Single(q => q.Name == "Regicide").State == QuestState.IN_PROGRESS,
        "Export update preserves a confirmed checkpoint");

    using var simulatedWiki = new HttpClient(new MockWiki());
    var wiki = new WikiCatalogue(simulatedWiki, Path.Combine(temp, "wiki.json"));
    var fetched = await wiki.Refresh(default);
    Check(fetched.Entries.Any(q => q.Name == "New Cape Quest" && q.Cape && q.Route == null), "New Wiki quest stays visible");
    var offline = new WikiCatalogue(new HttpClient(), Path.Combine(temp, "wiki.json")).Cached();
    Check(offline?.Entries.Single().Revision == 99, "Offline catalogue reopens with revision");
    using var renamedClient = new HttpClient(new MockWiki(renamed: true));
    var renamed = await new WikiCatalogue(renamedClient, Path.Combine(temp, "wiki.json")).Refresh(default);
    Check(renamed.Entries.Single().Key == fetched.Entries.Single().Key &&
        renamed.Entries.Single().Name == "Renamed Cape Quest", "Renames retain the same Wiki page ID");
    using var failingClient = new HttpClient(new MockWiki(broken: true));
    var failingWiki = new WikiCatalogue(failingClient, Path.Combine(temp, "wiki.json"));
    try { await failingWiki.Refresh(default); }
    catch (HttpRequestException) { }
    Check(failingWiki.Cached()?.Entries.Single().Revision == 100, "Failed Wiki refresh preserves the last valid cache");
    var fallback = Planner.Build(fetched, early, earlyPrefs, now).Unresolved.Single();
    Check(fallback.Reason.Contains("manual verification") && fallback.Quest.Guide.Contains("New_Cape_Quest"), "Unsupported page has visible guide fallback");
}
finally { Directory.Delete(temp, true); }

Console.WriteLine($"{checks} checks passed.");
Console.WriteLine($"Early fixture: {e.Trips.Length}/{baseline.Trips.Length} trips, {e.BankVisits}/{baseline.BankVisits} bank visits, {e.Minutes}/{baseline.Minutes} minutes (batched/baseline).");
var advancedBaseline = Planner.Build(catalogue, advanced, advancedPrefs, now, batch: false);
Console.WriteLine($"Advanced fixture: {a.Trips.Length}/{advancedBaseline.Trips.Length} trips, {a.BankVisits}/{advancedBaseline.BankVisits} bank visits, {a.Minutes}/{advancedBaseline.Minutes} minutes (batched/baseline).");
Console.WriteLine($"Unresolved: early {e.Unresolved.Length}, advanced {a.Unresolved.Length}. Training target XP: early {e.NextTraining?.Xp}, advanced {a.NextTraining?.Xp}.");
return 0;

file sealed class MockWiki(bool renamed = false, bool broken = false) : HttpMessageHandler
{
    protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken cancellationToken)
    {
        if (broken) return Task.FromResult(new HttpResponseMessage(HttpStatusCode.Forbidden));
        var query = request.RequestUri!.Query;
        var json = query.Contains("Category:Quests") ? """{"query":{"categorymembers":[{"pageid":32}]}}""" :
            query.Contains("Category:Miniquests") ? """{"query":{"categorymembers":[]}}""" :
            query.Contains("pageids=") ? """{"query":{"pages":[{"pageid":32,"title":"New Cape Quest","lastrevid":99}]}}""" :
            query.Contains("action=parse") ? """{"parse":{"sections":[]}}""" :
            """{"query":{"pages":[{"missing":true}]}}""";
        if (renamed) json = json.Replace("New Cape Quest", "Renamed Cape Quest", StringComparison.Ordinal)
            .Replace("99", "100", StringComparison.Ordinal);
        return Task.FromResult(new HttpResponseMessage(HttpStatusCode.OK) { Content = new StringContent(json) });
    }
}
