using System.Net;
using System.Text.Json;
using System.Text.RegularExpressions;

namespace QuestWeaver;

public record QuestRef(int Id, string Name);
public record Gate(string Skill, int Level, int Boost = 0);
public record Award(string Skill, int Xp);
public record Lamp(int Count, int Xp, int MinimumLevel, string[] Skills);
public record Supply(string Name, int Quantity = 1, bool Ge = true, bool Stack = false,
    bool Consume = true, string[]? Alternatives = null, bool Worn = false);
public record Stop(string Key, string Region, string Objective, Supply[]? Needs = null,
    Supply[]? Produces = null, bool Bank = false, int Minutes = 5, int PassiveMinutes = 0,
    string? Unlock = null);
public record Model(string Name, Gate[] Gates, string[] Requires, Award[] Rewards, Stop[] Stops,
    int Points = 0, Lamp? Lamp = null, int MinPoints = 0, string[]? Unlocks = null,
    bool Manual = false);
public record Quest(string Key, string Name, bool Cape, long Revision = 0,
    string? GuideTitle = null, int? RuneLiteId = null, Model? Route = null, string? KnownGates = null,
    bool Classified = true)
{
    public string Guide => "https://oldschool.runescape.wiki/w/" +
        Uri.EscapeDataString((GuideTitle ?? Name).Replace(' ', '_'));
}
public record Catalogue(Quest[] Entries, DateTimeOffset? Refreshed)
{
    private static T Resource<T>(string file)
    {
        using var stream = typeof(Catalogue).Assembly.GetManifestResourceNames()
            .Where(name => name.EndsWith("." + file, StringComparison.Ordinal)).Select(name =>
                typeof(Catalogue).Assembly.GetManifestResourceStream(name)!).Single();
        return JsonSerializer.Deserialize<T>(stream, ExportReader.Json)!;
    }
    public static readonly Dictionary<string, Model> Models = Resource<Model[]>("routes.json")
        .ToDictionary(x => Normalize(x.Name));
    public static readonly QuestRef[] RuneLite = Resource<QuestRef[]>("runelite-index.json");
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
}

public sealed class WikiCatalogue(HttpClient client, string cache)
{
    private const string Endpoint = "https://oldschool.runescape.wiki/api.php?format=json&formatversion=2&maxlag=5&";
    public static HttpClient CreateClient()
    {
        var client = new HttpClient { Timeout = TimeSpan.FromSeconds(20) };
        client.DefaultRequestHeaders.UserAgent.ParseAdd("QuestWeaver/0.1 (+https://github.com/BlueBell-XA/OSRS-QuestWeaver)");
        return client;
    }

    public Catalogue? Cached()
    {
        try { return JsonSerializer.Deserialize<Catalogue>(File.ReadAllText(cache), ExportReader.Json); }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or JsonException) { return null; }
    }

    public async Task<Catalogue> Refresh(CancellationToken token)
    {
        var previous = Cached()?.Entries.ToDictionary(q => q.Key) ?? [];
        var members = await Categories("Quests", token);
        if (members.Count == 0) throw new InvalidDataException("The Wiki returned an empty quest index.");
        var miniquests = await Categories("Miniquests", token);
        var pages = new List<Quest>();
        foreach (var batch in members.Concat(miniquests).Distinct().Order().Chunk(25))
        {
            using var info = await Request("action=query&prop=info&pageids=" + string.Join('|', batch), token);
            var rows = info.RootElement.GetProperty("query").GetProperty("pages");
            if (rows.GetArrayLength() != batch.Length) throw new InvalidDataException("Wiki index was truncated.");
            foreach (var row in rows.EnumerateArray())
            {
                var id = row.GetProperty("pageid").GetInt64();
                var revision = row.GetProperty("lastrevid").GetInt64();
                var title = row.GetProperty("title").GetString()!;
                var key = "wiki:" + id;
                var name = Catalogue.Normalize(title);
                var runeId = Catalogue.RuneLite.FirstOrDefault(x => Catalogue.Normalize(x.Name) == name)?.Id;
                var old = previous.GetValueOrDefault(key);
                pages.Add(new(key, title, members.Contains(id), revision, old?.GuideTitle,
                    runeId ?? old?.RuneLiteId, Catalogue.Models.GetValueOrDefault(name) ?? old?.Route,
                    old?.Revision == revision ? old.KnownGates : null));
            }
        }

        // Limit per-refresh enrichment to avoid sending hundreds of requests on first setup.
        foreach (var index in Enumerable.Range(0, pages.Count)
            .Where(i => pages[i].KnownGates == null).Take(24))
        {
            var page = pages[index];
            using var parsed = await Request("action=parse&prop=wikitext|sections&oldid=" + page.Revision, token);
            var sections = parsed.RootElement.GetProperty("parse").GetProperty("sections");
            var requirement = sections.EnumerateArray().FirstOrDefault(x =>
                x.GetProperty("line").GetString()?.Equals("Requirements", StringComparison.OrdinalIgnoreCase) == true);
            var parsedPage = parsed.RootElement.GetProperty("parse");
            var levels = parsedPage.TryGetProperty("wikitext", out var source) && source.ValueKind == JsonValueKind.String
                ? ExtractKnownSkillGates(source.GetString()!) : [];
            var detail = levels.Length > 0 ? "Known skill gates: " + string.Join(", ", levels) +
                ". Verify remaining gates in the guide." : requirement.ValueKind == JsonValueKind.Undefined
                ? "Requirements need manual verification in the guide."
                : "See the Requirements section of the linked guide.";
            var quick = page.Name + "/Quick guide";
            using var guide = await Request("action=query&prop=info&titles=" + Uri.EscapeDataString(quick), token);
            var exists = guide.RootElement.GetProperty("query").GetProperty("pages")[0]
                .TryGetProperty("pageid", out _);
            pages[index] = page with { KnownGates = detail, GuideTitle = exists ? quick : page.Name };
        }
        var catalogue = new Catalogue(pages.ToArray(), DateTimeOffset.UtcNow);
        Directory.CreateDirectory(Path.GetDirectoryName(cache)!);
        await File.WriteAllTextAsync(cache + ".tmp", JsonSerializer.Serialize(catalogue, ExportReader.Json), token);
        File.Move(cache + ".tmp", cache, true);
        return catalogue;
    }

    public static string[] ExtractKnownSkillGates(string wikitext)
    {
        // Only read explicit skill templates in the requirements field or section.
        var lines = wikitext.Split('\n');
        bool inRequirements = false;
        var result = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        foreach (var line in lines)
        {
            var value = line.TrimStart();
            if (value.StartsWith('|'))
                inRequirements = Regex.IsMatch(value, @"^\|\s*requirements\s*=", RegexOptions.IgnoreCase, TimeSpan.FromMilliseconds(100));
            else if (value.StartsWith("==", StringComparison.Ordinal))
                inRequirements = string.Equals(value.Trim('=', ' ', '\r'), "Requirements", StringComparison.OrdinalIgnoreCase);
            else if (value.StartsWith("}}", StringComparison.Ordinal)) inRequirements = false;
            if (!inRequirements) continue;
            foreach (Match match in Regex.Matches(value,
                @"\{\{\s*SCP\s*\|\s*([A-Za-z]+)\s*\|\s*([1-9][0-9]?)\s*(?:\||\}\})",
                RegexOptions.IgnoreCase, TimeSpan.FromMilliseconds(100)))
                result.Add(match.Groups[1].Value + " " + match.Groups[2].Value);
        }
        return result.Order(StringComparer.OrdinalIgnoreCase).ToArray();
    }

    private async Task<HashSet<long>> Categories(string name, CancellationToken token)
    {
        HashSet<long> ids = [];
        var continuation = "";
        for (var page = 0; page < 12; page++)
        {
            using var json = await Request("action=query&list=categorymembers&cmtype=page&cmnamespace=0&cmlimit=100&cmtitle=Category:" +
                name + continuation, token);
            var root = json.RootElement;
            foreach (var row in root.GetProperty("query").GetProperty("categorymembers").EnumerateArray())
                ids.Add(row.GetProperty("pageid").GetInt64());
            if (!root.TryGetProperty("continue", out var next)) return ids;
            continuation = "&cmcontinue=" + Uri.EscapeDataString(next.GetProperty("cmcontinue").GetString()!);
        }
        throw new InvalidDataException("Wiki category exceeded the request limit.");
    }

    private async Task<JsonDocument> Request(string query, CancellationToken token)
    {
        for (var attempt = 0; ; attempt++)
        {
            using var response = await client.GetAsync(Endpoint + query, HttpCompletionOption.ResponseHeadersRead, token);
            if (attempt < 2 && (response.StatusCode == HttpStatusCode.TooManyRequests ||
                (int)response.StatusCode >= 500))
            {
                var delay = response.Headers.RetryAfter?.Delta ?? TimeSpan.FromSeconds(2 << attempt);
                if (delay > TimeSpan.FromSeconds(30)) throw new HttpRequestException("Wiki requested a longer pause.");
                await Task.Delay(delay, token);
                continue;
            }
            response.EnsureSuccessStatusCode();
            await using var stream = await response.Content.ReadAsStreamAsync(token);
            using var data = new MemoryStream();
            var buffer = new byte[8192];
            int read;
            while ((read = await stream.ReadAsync(buffer, token)) > 0)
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
