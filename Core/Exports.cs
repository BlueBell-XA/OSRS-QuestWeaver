using System.IO.Enumeration;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace QuestWeaver;

public enum QuestState { NOT_STARTED, IN_PROGRESS, FINISHED }
public record Stat([property: JsonRequired] int RealLevel, [property: JsonRequired] int BoostedLevel,
    [property: JsonRequired] int Experience);
public record Progress([property: JsonRequired] int Id, [property: JsonRequired] string Name,
    [property: JsonRequired] QuestState State);
public record Item([property: JsonRequired] int Slot, [property: JsonRequired] int Id,
    [property: JsonRequired] int Quantity, [property: JsonRequired] string Name);
public record Dataset<T>(T? Data, DateTimeOffset? Time, string Message, string? SessionId = null) where T : class
{
    internal string? Reason { get; init; }

    public bool Fresh(DateTimeOffset now, TimeSpan age) =>
        Message == "Ready" && Time is { } time && time <= now.AddMinutes(5) && now - time <= age;
}
public record Snapshot(Dataset<Dictionary<string, Stat>> Stats, Dataset<Progress[]> Quests,
    Dataset<Item[]> Bank, Dataset<Item[]> Inventory, Dataset<Item[]> Equipment)
{
    public static readonly TimeSpan ContainerAge = TimeSpan.FromHours(12);

    public bool CoreSessionMismatch =>
        Stats.SessionId is { } stats && Quests.SessionId is { } quests && stats != quests;

    public (bool Bank, bool Inventory, bool Equipment) ContainerFreshness(DateTimeOffset now) =>
        (Bank.Fresh(now, ContainerAge), Inventory.Fresh(now, ContainerAge), Equipment.Fresh(now, ContainerAge));

    // The caller checks freshness at render time. A new timestamp alone
    // should update Setup without rebuilding the trip and its controls.
    public bool HasSamePlanningData(Snapshot other) =>
        CoreSessionMismatch == other.CoreSessionMismatch &&
        Stats.Message == other.Stats.Message && Quests.Message == other.Quests.Message &&
        SameStats(Stats.Data, other.Stats.Data) && SameRows(Quests.Data, other.Quests.Data) &&
        SameRows(Bank.Data, other.Bank.Data) && SameRows(Inventory.Data, other.Inventory.Data) &&
        SameRows(Equipment.Data, other.Equipment.Data);

    private static bool SameStats(Dictionary<string, Stat>? first, Dictionary<string, Stat>? second) =>
        ReferenceEquals(first, second) || first != null && second != null &&
        first.Count == second.Count && first.All(entry =>
            second.TryGetValue(entry.Key, out var stat) && entry.Value == stat);

    private static bool SameRows<T>(T[]? first, T[]? second) =>
        ReferenceEquals(first, second) || first != null && second != null && first.SequenceEqual(second);
}

public sealed class ExportReader(string folder)
{
    public static readonly JsonSerializerOptions Json = new()
    {
        PropertyNamingPolicy = JsonNamingPolicy.SnakeCaseLower,
        Converters = { new JsonStringEnumConverter(allowIntegerValues: false) }
    };

    private Snapshot? previous;
    private (string Session, DateTimeOffset Time)? latestLogin;

    public async Task<Snapshot> Refresh(CancellationToken token = default)
    {
        var stats = Read("character", "stats", previous?.Stats, ValidStats, token);
        var quests = Read("quests", "quests", previous?.Quests,
            rows => rows.Length > 0 && rows.All(x => x.Id >= 0 && !string.IsNullOrWhiteSpace(x.Name))
                && rows.Select(x => x.Id).Distinct().Count() == rows.Length, token);
        var bank = Read("bank", "items", previous?.Bank, rows => ValidItems(rows, int.MaxValue), token);
        var inventory = Read("inventory", "items", previous?.Inventory, rows => ValidItems(rows, 28), token);
        var equipment = Read("equipment", "items", previous?.Equipment, rows => ValidItems(rows, 32), token);
        await Task.WhenAll(stats, quests, bank, inventory, equipment);
        token.ThrowIfCancellationRequested();
        var state = await stats;
        var progress = await quests;
        // Bank and inventory writes have independent schedules. At login an old file can
        // still be within the age limit while belonging to a different RuneLite session.
        var activeSession = state.Time >= progress.Time || progress.Time == null
            ? state.SessionId ?? progress.SessionId : progress.SessionId ?? state.SessionId;
        RememberLogin(state, "initial_game_tick");
        RememberLogin(progress, "game_state_changed");
        var bankData = InSession(await bank, activeSession);
        if (latestLogin is { } login && login.Session == activeSession && bankData is { Message: "Ready", Time: { } bankTime }
            && bankData.SessionId == login.Session && bankTime < login.Time)
            bankData = bankData with { Message = "Before latest RuneLite login" };
        return previous = new(InSession(state, activeSession), InSession(progress, activeSession),
            bankData, InSession(await inventory, activeSession),
            InSession(await equipment, activeSession));

        void RememberLogin<T>(Dataset<T> data, string loginReason) where T : class
        {
            // The plugin uses one session ID for its lifetime, so an observed
            // login marker must survive later ordinary exports in that session.
            if (activeSession != null && data is { Message: "Ready", Time: { } time } &&
                data.SessionId == activeSession && data.Reason == loginReason && time <= DateTimeOffset.UtcNow.AddMinutes(5) &&
                (latestLogin is not { } known || known.Session != activeSession || known.Time < time))
                latestLogin = (activeSession, time);
        }
    }

    private static Dataset<T> InSession<T>(Dataset<T> dataset, string? currentSession) where T : class =>
        dataset is { Message: "Ready", SessionId: { } session } && currentSession != null &&
        !string.Equals(session, currentSession, StringComparison.Ordinal)
            ? dataset with { Message = "Previous RuneLite session" }
            : dataset;

    private static bool ValidStats(Dictionary<string, Stat> rows) =>
        rows.Count > 0 && rows.Keys.Select(Catalogue.Normalize).Distinct().Count() == rows.Count &&
        rows.Values.All(x => x.Experience is >= 0 and <= 200_000_000 &&
            x.RealLevel is >= 1 and <= 99 && x.BoostedLevel is >= 0 and <= 126);

    private static bool ValidItems(Item[] rows, int slots) =>
        rows.All(x => x.Id > 0 && x.Slot >= 0 && x.Slot < slots && x.Quantity > 0 &&
            x.Name != null) && rows.Select(x => x.Slot).Distinct().Count() == rows.Length;

    private async Task<Dataset<T>> Read<T>(string file, string field, Dataset<T>? last,
        Func<T, bool> validate, CancellationToken token) where T : class
    {
        var message = "Missing";
        for (var attempt = 0; attempt < 3; attempt++)
        {
            try
            {
                await using var stream = new FileStream(Path.Combine(folder, file + ".json"), FileMode.Open,
                    FileAccess.Read, FileShare.ReadWrite | FileShare.Delete);
                if (stream.Length is <= 0 or > 16_000_000) throw new JsonException();
                using var json = await JsonDocument.ParseAsync(stream, cancellationToken: token);
                var root = json.RootElement;
                if (field == "items" && root.GetProperty("kind").GetString() != file) throw new JsonException();
                var time = root.GetProperty("exported_at").GetDateTimeOffset();
                var sessionId = root.TryGetProperty("session_id", out var session) && session.ValueKind == JsonValueKind.String
                    ? session.GetString() : null;
                var exportReason = root.TryGetProperty("reason", out var reason) && reason.ValueKind == JsonValueKind.String
                    ? reason.GetString() : null;
                var data = root.GetProperty(field).Deserialize<T>(Json);
                if (data is null || !validate(data)) throw new JsonException();
                if (last?.Time is { } lastTime && time < lastTime)
                    return last with { Message = "Older file · using last good export" };
                return new(data, time, "Ready", sessionId) { Reason = exportReason };
            }
            catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or
                JsonException or KeyNotFoundException or InvalidOperationException or FormatException or NullReferenceException)
            {
                message = ex is FileNotFoundException or DirectoryNotFoundException ? "Missing" : "Unreadable";
                if (attempt < 2 && message != "Missing") await Task.Delay(125 * (attempt + 1), token);
            }
        }
        return new(last?.Data, last?.Time, message + (last?.Data is null ? "" : " · using last good export"), last?.SessionId);
    }

    public static bool IsExport(string? name) => name != null &&
        new[] { "character.json", "quests.json", "inventory.json", "bank.json", "equipment.json" }
            .Any(pattern => FileSystemName.MatchesSimpleExpression(pattern, name, true));
}
