using System.IO.Enumeration;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace QuestWeaver;

public enum QuestState { NOT_STARTED, IN_PROGRESS, FINISHED }
public record Stat(int RealLevel, int BoostedLevel, int Experience);
public record Progress(int Id, string Name, QuestState State);
public record Item(int Slot, int Id, int Quantity, string Name);
public record Dataset<T>(T? Data, DateTimeOffset? Time, string Message) where T : class
{
    public bool Fresh(DateTimeOffset now, TimeSpan age) =>
        Message == "Ready" && Time is { } time && time <= now.AddMinutes(5) && now - time <= age;
}
public record Snapshot(Dataset<Dictionary<string, Stat>> Stats, Dataset<Progress[]> Quests,
    Dataset<Item[]> Bank, Dataset<Item[]> Inventory, Dataset<Item[]> Equipment);

public sealed class ExportReader(string folder)
{
    public static readonly JsonSerializerOptions Json = new()
    {
        PropertyNamingPolicy = JsonNamingPolicy.SnakeCaseLower,
        Converters = { new JsonStringEnumConverter(allowIntegerValues: false) }
    };

    private Snapshot? previous;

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
        return previous = new(await stats, await quests, await bank, await inventory, await equipment);
    }

    private static bool ValidStats(Dictionary<string, Stat> rows) =>
        rows.Count > 0 && rows.Values.All(x => x.Experience is >= 0 and <= 200_000_000 &&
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
                var data = root.GetProperty(field).Deserialize<T>(Json);
                if (data is null || !validate(data)) throw new JsonException();
                return new(data, time, "Ready");
            }
            catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or
                JsonException or KeyNotFoundException or InvalidOperationException or FormatException or NullReferenceException)
            {
                message = ex is FileNotFoundException or DirectoryNotFoundException ? "Missing" : "Unreadable";
                if (attempt < 2 && message != "Missing") await Task.Delay(125 * (attempt + 1), token);
            }
        }
        return new(last?.Data, last?.Time, message + (last?.Data is null ? "" : " · using last good export"));
    }

    public static bool IsExport(string? name) => name != null &&
        new[] { "character.json", "quests.json", "inventory.json", "bank.json", "equipment.json" }
            .Any(pattern => FileSystemName.MatchesSimpleExpression(pattern, name, true));
}
