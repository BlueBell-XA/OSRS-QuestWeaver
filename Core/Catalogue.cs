using System.Net;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Text.RegularExpressions;

namespace QuestWeaver;

public record QuestRef(int Id, string Name);
public record Gate(string Skill, int Level, int Boost = 0, Supply? BoostSupply = null, string? BoostInstruction = null);
public record Award(string Skill, int Xp);
public record Lamp(int Count, int Xp, int MinimumLevel, string[]? Skills = null, int[]? ItemIds = null,
    bool Bankable = true)
{
    private static readonly string[] AllSkills =
    [
        "Attack", "Strength", "Defence", "Hitpoints", "Ranged", "Prayer", "Magic", "Cooking",
        "Woodcutting", "Fletching", "Fishing", "Firemaking", "Crafting", "Smithing", "Mining", "Herblore",
        "Agility", "Thieving", "Slayer", "Farming", "Runecraft", "Hunter", "Construction", "Sailing"
    ];

    internal IEnumerable<string> Options => Skills ?? AllSkills;

    public static string? FindSkill(string name)
    {
        var key = Catalogue.Normalize(name);
        if (key == "runecrafting") key = "runecraft";
        return AllSkills.FirstOrDefault(skill => Catalogue.Normalize(skill) == key);
    }

    internal bool CanUse(string skill, Dictionary<string, int> xp, HashSet<string> completed, HashSet<string> access)
    {
        var key = Catalogue.Normalize(skill);
        if (!Options.Contains(skill, StringComparer.Ordinal) ||
            xp.GetValueOrDefault(key, -1) < Experience.At(MinimumLevel)) return false;
        return key switch
        {
            "herblore" => completed.Contains("druidicritual"),
            "runecraft" => completed.Contains("runemysteries"),
            "sailing" => completed.Contains("pandemonium"),
            "construction" => access.Contains("Player-owned house") || completed.Contains("daddyshome"),
            _ => true
        };
    }
}
public record UseRemainder(string Input, string Output);
public record Supply(string Name, int Quantity = 1, bool Ge = true, bool Stack = false,
    bool Consume = true, string[]? Alternatives = null, bool Worn = false, bool MixAlternatives = false,
    UseRemainder[]? Remainders = null);
public record Stop(string Key, string Region, string Objective, Supply[]? Needs = null,
    Supply[]? Produces = null, bool Bank = false, int Minutes = 5, int PassiveMinutes = 0,
    string? Unlock = null, int TemporarySlots = 0, bool GuideHandoff = false, int? DeliveredAfter = null,
    Gate[]? Gates = null, string? ExitRegion = null, string[]? DepositItems = null);
public record Model(string Name, Gate[] Gates, string[] Requires, Award[] Rewards, Stop[] Stops,
    int Points = 0, Lamp? Lamp = null, int MinPoints = 0, string[]? Unlocks = null,
    bool Manual = false, int? DeliveryStart = null)
{
    [JsonIgnore]
    public int DeliveryTotal => DeliveryStart is int start ? Stops[start..].Sum(stop => stop.Needs![0].Quantity) : 0;
}
public record WikiItem(string Name, int Quantity);
public record WikiSkillGate(string Skill, int Level, bool? Boostable);
public enum WikiUnlockKind { Access, Charter }
public record WikiUnlock(WikiUnlockKind Kind, string Target);
public record WikiFacts(string[] SkillGates, string[] Prerequisites, Award[] FixedRewards, int? QuestPoints,
    bool RequirementsFieldFound, WikiItem[]? ExplicitItems = null, string[]? FullGuideSections = null,
    WikiSkillGate[]? StructuredSkillGates = null, int? MinimumQuestPoints = null, string[]? ChoiceRewardSignatures = null,
    WikiUnlock[]? AccessRewards = null, string? StartRegion = null);
public record Quest(string Key, string Name, bool Cape, long Revision = 0,
    string? GuideTitle = null, int? RuneLiteId = null, Model? Route = null, string? KnownGates = null,
    bool Classified = true, WikiFacts? Facts = null, string? Parent = null, long? GuideRevision = null,
    string[]? QuickGuideSections = null, int? ListedQuestPoints = null)
{
    [JsonIgnore]
    public bool RouteNeedsReview { get; init; }
    [JsonIgnore]
    public string Guide => "https://oldschool.runescape.wiki/w/" +
        string.Join('/', (GuideTitle ?? Name).Replace(' ', '_').Split('/').Select(Uri.EscapeDataString));
    [JsonIgnore]
    public string? RevisionLink => Revision > 0
        ? $"https://oldschool.runescape.wiki/index.php?oldid={Revision}" : null;
    [JsonIgnore]
    public string? GuideRevisionLink => GuideRevision is long revision
        ? $"https://oldschool.runescape.wiki/index.php?oldid={revision}" : RevisionLink;
}
public record WikiIndexSource(string Title, long Revision);
public record Catalogue(Quest[] Entries, DateTimeOffset? Refreshed, WikiIndexSource[]? Sources = null, int FactsVersion = 0)
{
    internal static T Resource<T>(string file)
    {
        using var stream = typeof(Catalogue).Assembly.GetManifestResourceNames()
            .Where(name => name.EndsWith("." + file, StringComparison.Ordinal)).Select(name =>
                typeof(Catalogue).Assembly.GetManifestResourceStream(name)!).Single();
        return JsonSerializer.Deserialize<T>(stream, ExportReader.Json)!;
    }
    public static readonly Dictionary<string, Model> Models = Resource<Model[]>("routes.json")
        .ToDictionary(x => Normalize(x.Name));
    public static readonly QuestRef[] RuneLite = Resource<QuestRef[]>("runelite-index.json");
    private static readonly Catalogue BundledIndex = Resource<Catalogue>("wiki-index.json");
    private static readonly Dictionary<string, Quest> BundledByKey = BundledIndex.Entries.ToDictionary(q => q.Key);
    internal static readonly Dictionary<string, int> WikiAliases = Resource<Dictionary<string, int>>("wiki-aliases.json");
    public static string Normalize(string name) =>
        Regex.Replace(name.ToLowerInvariant(), "[^a-z0-9]", "", RegexOptions.None, TimeSpan.FromMilliseconds(100));

    public static Catalogue Offline(IEnumerable<Progress>? exports = null)
    {
        var index = RuneLite.Concat(exports?.Select(x => new QuestRef(x.Id, x.Name)) ?? [])
            .GroupBy(x => x.Id).Select(x => x.Last());
        return new(index.Select(q => new Quest("rl:" + q.Id, q.Name, Models.ContainsKey(Normalize(q.Name)),
            RuneLiteId: q.Id, Route: Models.GetValueOrDefault(Normalize(q.Name)),
            Classified: Models.ContainsKey(Normalize(q.Name)))).ToArray(), null);
    }
    // The shipped Wiki snapshot and cache contain public facts only.
    public static Catalogue WithRoutes(Catalogue catalogue) => catalogue with
    {
        Entries = catalogue.Entries.Select(ApplyRoute).ToArray()
    };

    private static Quest ApplyRoute(Quest quest)
    {
        var route = Models.GetValueOrDefault(Normalize(quest.Name)) ??
            (quest.RuneLiteId is int id && RuneLite.FirstOrDefault(r => r.Id == id) is { } original
                ? Models.GetValueOrDefault(Normalize(original.Name)) : null);
        bool review = route != null && BundledByKey.GetValueOrDefault(quest.Key) is { } bundled &&
            (quest.Revision > bundled.Revision && bundled.Facts is { } published &&
                PlanningFactsChanged(published, quest.Facts, route) ||
             bundled.GuideRevision is { } reviewedGuide && quest.GuideRevision > reviewedGuide &&
                OutlineChanged(bundled.QuickGuideSections, quest.QuickGuideSections));
        return quest with
        {
            KnownGates = quest.Facts is { } facts ? WikiCatalogue.DescribeRequirements(facts) : quest.KnownGates,
            Route = review ? null : route,
            RouteNeedsReview = review
        };
    }

    // Section titles stay display-only. A different walkthrough order or outline
    // can invalidate a reviewed checkpoint boundary, even if the quest page did not change.
    private static bool OutlineChanged(string[]? reviewed, string[]? current) =>
        reviewed != null && (current == null || !reviewed.Select(Normalize)
            .SequenceEqual(current.Select(Normalize), StringComparer.Ordinal));

    private static bool PlanningFactsChanged(WikiFacts published, WikiFacts? latest, Model route) =>
        latest == null || published.RequirementsFieldFound != latest.RequirementsFieldFound ||
        published.QuestPoints != latest.QuestPoints ||
        published.MinimumQuestPoints != latest.MinimumQuestPoints ||
        !published.Prerequisites.Select(Normalize).ToHashSet().SetEquals(latest.Prerequisites.Select(Normalize)) ||
        !(published.StructuredSkillGates ?? []).Select(g => (Normalize(g.Skill), g.Level, g.Boostable)).ToHashSet()
            .SetEquals((latest.StructuredSkillGates ?? []).Select(g => (Normalize(g.Skill), g.Level, g.Boostable))) ||
        !(published.ExplicitItems ?? []).Select(i => (Normalize(i.Name), i.Quantity)).ToHashSet()
            .SetEquals((latest.ExplicitItems ?? []).Select(i => (Normalize(i.Name), i.Quantity))) ||
        !published.FixedRewards.Select(a => (Normalize(a.Skill), a.Xp)).ToHashSet()
            .SetEquals(latest.FixedRewards.Select(a => (Normalize(a.Skill), a.Xp))) ||
        ChoiceRewardsChanged(published.ChoiceRewardSignatures, latest.ChoiceRewardSignatures, route.Lamp != null) ||
        AccessRewardsChanged(published.AccessRewards, latest.AccessRewards, route.Unlocks is { Length: > 0 }) ||
        OutlineChanged(published.FullGuideSections, latest.FullGuideSections);

    private static bool AccessRewardsChanged(WikiUnlock[]? published, WikiUnlock[]? latest, bool modelsAccess)
    {
        if (published == null) return false;
        if (latest == null) return published.Length > 0 || modelsAccess;
        return !published.Select(reward => (reward.Kind, Normalize(reward.Target))).ToHashSet()
            .SetEquals(latest.Select(reward => (reward.Kind, Normalize(reward.Target))));
    }

    private static bool ChoiceRewardsChanged(string[]? published, string[]? latest, bool modelsLamp)
    {
        // Cached facts from the previous parser cannot verify a newer version
        // of a modelled lamp. Preserve the guide while the new parser refreshes.
        if (published == null || latest == null) return modelsLamp || latest is { Length: > 0 };
        return !published.SequenceEqual(latest, StringComparer.Ordinal);
    }

    public static Catalogue Bundled(IEnumerable<Progress>? exports = null) =>
        BundledIndex.Entries.Length == 0 ? Offline(exports) : WithRoutes(BundledIndex);

    public static Catalogue Available(Catalogue? cached, IEnumerable<Progress>? exports = null)
    {
        var bundled = Bundled(exports);
        if (cached == null || (bundled.Refreshed is { } shippedAt &&
            (cached.Refreshed is not { } cachedAt || shippedAt > cachedAt))) return bundled;
        if (bundled.FactsVersion <= cached.FactsVersion) return cached;

        // Preserve a newer cached index, including newly added quests. Backfill an
        // upgraded parser's facts only for revisions present in both snapshots.
        var shipped = bundled.Entries.ToDictionary(q => q.Key);
        return WithRoutes(cached with
        {
            Entries = cached.Entries.Select(q =>
                shipped.GetValueOrDefault(q.Key) is { } fallback && fallback.Revision == q.Revision
                    ? q with { Facts = fallback.Facts, ListedQuestPoints = q.ListedQuestPoints ?? fallback.ListedQuestPoints }
                    : q).ToArray()
        });
    }

    public Catalogue IncludeUnmatchedExports(Progress[]? exports)
    {
        var byId = Entries.Where(q => q.RuneLiteId.HasValue).Select(q => q.RuneLiteId!.Value).ToHashSet();
        var byName = Entries.Select(q => Normalize(q.Name)).ToHashSet();
        return this with { Entries = [.. Entries, .. (exports ?? [])
            .Where(q => !byId.Contains(q.Id) && !byName.Contains(Normalize(q.Name)))
            .Select(q => new Quest("rl:" + q.Id, q.Name, false, RuneLiteId: q.Id, Classified: false))] };
    }
}

public sealed partial class WikiCatalogue(HttpClient client, string cache)
{
    private const int CurrentFactsVersion = 9;
    private const string Endpoint = "https://oldschool.runescape.wiki/api.php?format=json&formatversion=2&maxlag=5&";
    public static HttpClient CreateClient()
    {
        var client = new HttpClient { Timeout = TimeSpan.FromSeconds(20) };
        client.DefaultRequestHeaders.UserAgent.ParseAdd("QuestWeaver/0.1 (+https://github.com/BlueBell-XA/OSRS-QuestWeaver)");
        return client;
    }

    public static bool NeedsRefresh(Catalogue? cached, DateTimeOffset now) =>
        cached == null || cached.FactsVersion != CurrentFactsVersion ||
        cached.Refreshed is not { } stamp || now - stamp > TimeSpan.FromDays(7);

    public Catalogue? Cached()
    {
        try
        {
            using var stream = File.OpenRead(cache);
            const int maxCacheBytes = 16_000_000;
            if (stream.Length > maxCacheBytes) return null;
            var stored = JsonSerializer.Deserialize<Catalogue>(stream, ExportReader.Json);
            // Older test builds used category membership, which includes unrelated pages.
            if (stored is not { Sources.Length: 3, Entries.Length: > 0 } ||
                !stored.Sources.All(source => source is { Title.Length: > 0, Revision: > 0 }) ||
                !stored.Entries.All(UsableCachedQuest) ||
                stored.Entries.Select(q => q.Key).Distinct(StringComparer.Ordinal).Count() != stored.Entries.Length)
                return null;
            return Catalogue.WithRoutes(stored);
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or JsonException or RegexMatchTimeoutException)
        { return null; }
    }

    private static bool UsableCachedQuest(Quest quest)
    {
        if (quest is not { Key.Length: > 0, Name.Length: > 0, Revision: > 0 }) return false;
        return quest.Facts == null ||
            (quest.Facts is { SkillGates: not null, Prerequisites: not null, FixedRewards: not null } facts &&
             facts.Prerequisites.All(p => !string.IsNullOrWhiteSpace(p)) &&
             facts.FixedRewards.All(a => a is { Skill.Length: > 0 }) &&
             (facts.StructuredSkillGates ?? []).All(g => g is { Skill.Length: > 0 }) &&
             (facts.ExplicitItems ?? []).All(i => i is { Name.Length: > 0 }) &&
             facts.StartRegion is null or { Length: > 0 and <= 80 } &&
             (facts.AccessRewards ?? []).All(reward => reward is { Target.Length: > 0 and <= 80 }) &&
             (facts.ChoiceRewardSignatures ?? []).All(s => s is { Length: 64 } && s.All(Uri.IsHexDigit)));
    }

    public async Task<Catalogue> Refresh(CancellationToken token)
    {
        var previous = Cached() ?? Catalogue.Bundled();
        var priorByKey = previous.Entries.ToDictionary(q => q.Key);
        var byName = Catalogue.RuneLite.ToDictionary(r => Catalogue.Normalize(r.Name), r => r.Id);
        var memberships = new Dictionary<string, (bool Cape, string? Parent, int? Points)>(StringComparer.OrdinalIgnoreCase);
        var sources = new List<WikiIndexSource>();

        // Read the published tables themselves. Category:Quests also contains index and
        // reference pages, and its membership alone does not identify released cape quests.
        foreach (var title in new[] { "Quests/Free-to-play", "Quests/Members", "Miniquests" })
        {
            using var index = await Request("action=parse&prop=text|revid&page=" + Uri.EscapeDataString(title), token);
            var parsed = index.RootElement.GetProperty("parse");
            sources.Add(new(title, parsed.GetProperty("revid").GetInt64()));
            var names = ReadIndex(parsed.GetProperty("text").GetString()!);
            if (names.Length == 0) throw new InvalidDataException($"No quest rows found on {title}.");
            foreach (var row in names)
            {
                string? parent = null;
                if (row.Chapter)
                {
                    int separator = row.Name.IndexOf('/');
                    if (separator < 1) throw new InvalidDataException("A Wiki quest chapter has no parent.");
                    parent = row.Name[..separator];
                }
                memberships.TryAdd(row.Name, (title != "Miniquests" && !row.Chapter, parent, row.Points));
            }
        }

        var pages = new List<Quest>();
        var namesByNormal = new Dictionary<string, string>(StringComparer.Ordinal);
        foreach (var batch in memberships.Keys.Chunk(20))
        {
            using var info = await Request("action=query&prop=info&redirects=1&titles=" + Titles(batch), token);
            foreach (var row in MatchPages(info, batch))
            {
                var id = row.Page.GetProperty("pageid").GetInt64();
                var revision = row.Page.GetProperty("lastrevid").GetInt64();
                var title = row.Page.GetProperty("title").GetString()!;
                var key = "wiki:" + id;
                var old = priorByKey.GetValueOrDefault(key);
                var runeId = Catalogue.WikiAliases.GetValueOrDefault(title,
                    byName.GetValueOrDefault(Catalogue.Normalize(title),
                        byName.GetValueOrDefault(Catalogue.Normalize(row.Requested), -1)));
                var membership = memberships[row.Requested];
                namesByNormal[Catalogue.Normalize(title)] = title;
                namesByNormal.TryAdd(Catalogue.Normalize(row.Requested), title);
                if (old is { } known) namesByNormal.TryAdd(Catalogue.Normalize(known.Name), title);
                if (runeId >= 0 && Catalogue.RuneLite.FirstOrDefault(q => q.Id == runeId) is { } runeQuest)
                    namesByNormal.TryAdd(Catalogue.Normalize(runeQuest.Name), title);
                pages.Add(new(key, title, membership.Cape, revision,
                    RuneLiteId: runeId >= 0 ? runeId : old?.RuneLiteId,
                    Facts: previous.FactsVersion == CurrentFactsVersion && old?.Revision == revision ? old.Facts : null,
                    Parent: membership.Parent, ListedQuestPoints: membership.Points));
            }
        }

        if (pages.Select(q => q.Key).Distinct().Count() != pages.Count)
            throw new InvalidDataException("Wiki index resolved multiple quest rows to the same page.");

        var text = await ReadRevisions(pages.Where(q => q.Facts == null).Select(q => q.Revision), token);

        var quickGuides = new Dictionary<string, long>(StringComparer.OrdinalIgnoreCase);
        foreach (var batch in pages.Select(q => q.Name + "/Quick guide").Chunk(20))
        {
            using var info = await Request("action=query&prop=info&titles=" + Titles(batch), token);
            foreach (var row in info.RootElement.GetProperty("query").GetProperty("pages").EnumerateArray())
                if (row.TryGetProperty("lastrevid", out var revision) && !row.TryGetProperty("redirect", out _))
                    quickGuides[row.GetProperty("title").GetString()!] = revision.GetInt64();
        }
        var unchangedGuides = priorByKey.Values.Where(q => q.GuideRevision.HasValue && q.QuickGuideSections != null)
            .GroupBy(q => q.GuideRevision!.Value).ToDictionary(g => g.Key, g => g.First().QuickGuideSections!);
        var quickText = await ReadRevisions(quickGuides.Values.Where(r => !unchangedGuides.ContainsKey(r)), token);
        for (var i = 0; i < pages.Count; i++)
        {
            var page = pages[i];
            if (text.TryGetValue(page.Revision, out var source))
                page = page with { Facts = ReadFacts(source, namesByNormal) };
            else if (page.Facts is { } saved)
                page = page with { Facts = saved with { Prerequisites = saved.Prerequisites
                    .Select(p => namesByNormal.GetValueOrDefault(Catalogue.Normalize(p), p))
                    .Distinct(StringComparer.Ordinal).Order(StringComparer.Ordinal).ToArray() } };
            var quick = page.Name + "/Quick guide";
            var exists = quickGuides.TryGetValue(quick, out var guideRevision);
            var sections = exists
                ? unchangedGuides.GetValueOrDefault(guideRevision) ?? ReadGuideSections(quickText[guideRevision], quick: true)
                : null;
            pages[i] = page with { GuideTitle = exists ? quick : null, GuideRevision = exists ? guideRevision : null,
                QuickGuideSections = sections };
        }

        var catalogue = new Catalogue(pages.OrderBy(q => q.Name, StringComparer.Ordinal).ToArray(),
            DateTimeOffset.UtcNow, [.. sources], CurrentFactsVersion);
        Directory.CreateDirectory(Path.GetDirectoryName(Path.GetFullPath(cache))!);
        var temporary = cache + "." + Guid.NewGuid().ToString("N") + ".tmp";
        try
        {
            await File.WriteAllTextAsync(temporary, JsonSerializer.Serialize(catalogue, ExportReader.Json), token);
            File.Move(temporary, cache, true);
        }
        finally { File.Delete(temporary); }
        return Catalogue.WithRoutes(catalogue);
    }

    private async Task<Dictionary<long, string>> ReadRevisions(IEnumerable<long> revisions, CancellationToken token)
    {
        var result = new Dictionary<long, string>();
        foreach (var batch in revisions.Distinct().Chunk(12))
        {
            using var data = await Request("action=query&prop=revisions&rvprop=ids|content&rvslots=main&revids=" +
                string.Join('|', batch), token);
            foreach (var row in data.RootElement.GetProperty("query").GetProperty("pages").EnumerateArray())
            foreach (var revision in row.GetProperty("revisions").EnumerateArray())
                result.Add(revision.GetProperty("revid").GetInt64(),
                    revision.GetProperty("slots").GetProperty("main").GetProperty("content").GetString()!);
            if (batch.Any(r => !result.ContainsKey(r)))
                throw new InvalidDataException("Wiki revision response was truncated.");
        }
        return result;
    }

    private static string Titles(IEnumerable<string> names) => Uri.EscapeDataString(string.Join('|', names));

    private static IEnumerable<(string Requested, JsonElement Page)> MatchPages(JsonDocument info,
        IEnumerable<string> requested)
    {
        var query = info.RootElement.GetProperty("query");
        var aliases = new Dictionary<string, string>(StringComparer.Ordinal);
        foreach (var property in new[] { "normalized", "redirects" })
            if (query.TryGetProperty(property, out var values))
                foreach (var value in values.EnumerateArray())
                    aliases[value.GetProperty("from").GetString()!] = value.GetProperty("to").GetString()!;
        var rows = query.GetProperty("pages").EnumerateArray()
            .ToDictionary(row => row.GetProperty("title").GetString()!, StringComparer.OrdinalIgnoreCase);
        foreach (var name in requested)
        {
            var target = name;
            var visited = new HashSet<string>(StringComparer.Ordinal);
            while (visited.Add(target) && aliases.TryGetValue(target, out var redirect)) target = redirect;
            if (!rows.TryGetValue(target, out var row) || row.TryGetProperty("missing", out _) ||
                !row.TryGetProperty("lastrevid", out _))
                throw new InvalidDataException($"Wiki index page {name} could not be resolved.");
            yield return (name, row);
        }
    }

    private async Task<JsonDocument> Request(string query, CancellationToken token)
    {
        for (var attempt = 0; ; attempt++)
        {
            using var requestTimeout = CancellationTokenSource.CreateLinkedTokenSource(token);
            requestTimeout.CancelAfter(TimeSpan.FromSeconds(25));
            var requestToken = requestTimeout.Token;
            using var response = await client.GetAsync(Endpoint + query, HttpCompletionOption.ResponseHeadersRead, requestToken);
            if (attempt < 2 && (response.StatusCode == HttpStatusCode.TooManyRequests ||
                (int)response.StatusCode >= 500))
            {
                var delay = response.Headers.RetryAfter?.Delta ?? TimeSpan.FromSeconds(2 << attempt);
                if (delay > TimeSpan.FromSeconds(30)) throw new HttpRequestException("Wiki requested a longer pause.");
                await Task.Delay(delay, token);
                continue;
            }
            response.EnsureSuccessStatusCode();
            await using var stream = await response.Content.ReadAsStreamAsync(requestToken);
            using var data = new MemoryStream();
            var buffer = new byte[8192];
            int read;
            while ((read = await stream.ReadAsync(buffer, requestToken)) > 0)
            {
                if (data.Length + read > 2_000_000) throw new InvalidDataException("Wiki response exceeded the size limit.");
                data.Write(buffer, 0, read);
            }
            var json = JsonDocument.Parse(data.ToArray());
            if (!json.RootElement.TryGetProperty("error", out var error)) return json;
            var maxlag = error.TryGetProperty("code", out var code) && code.GetString() == "maxlag";
            json.Dispose();
            if (!maxlag || attempt >= 2) throw new InvalidDataException("Wiki API returned an error.");
            await Task.Delay(TimeSpan.FromSeconds(2 << attempt), token);
        }
    }
}
