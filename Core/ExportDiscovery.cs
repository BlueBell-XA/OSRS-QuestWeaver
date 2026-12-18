using System.Text.Json;

namespace QuestWeaver;

public record ExportFolder(string Path, bool HasStats, bool HasQuests, bool HasBank, bool HasInventory)
{
    public bool ReadyToConnect => HasStats && HasQuests;
    public string Name => System.IO.Path.GetFileName(Path);
}

public record ExportSearch(ExportFolder[] Folders, string[] Roots, bool FoundExportDirectory, bool Unreadable);

public static class ExportDiscovery
{
    private const string ExportDirectory = "character-exporter";

    public static string[] WindowsRoots(string profile, string? environmentProfile, string? home,
        string? driveHome, string localData, string roamingData)
    {
        var homes = new[] { profile, environmentProfile, home, driveHome }
            .Where(IsAbsolute).Select(p => p!).Distinct(StringComparer.OrdinalIgnoreCase).ToArray();
        var launchers = new[] { localData, roamingData }.Where(IsAbsolute)
            .Select(p => Path.Combine(p, "RuneLite")).ToArray();
        var customHomes = launchers.SelectMany(LauncherHomes);
        return homes.Concat(customHomes).Select(p => Path.Combine(p, ".runelite", ExportDirectory))
            .Concat(launchers.SelectMany(p => new[]
            {
                Path.Combine(p, ".runelite", ExportDirectory),
                Path.Combine(p, ExportDirectory)
            }))
            .Select(Path.GetFullPath).Distinct(StringComparer.OrdinalIgnoreCase).ToArray();
    }

    public static string[] BrowseRoots(string path)
    {
        var selected = Path.TrimEndingDirectorySeparator(Path.GetFullPath(path));
        return [selected, Path.Combine(selected, ExportDirectory), Path.Combine(selected, ".runelite", ExportDirectory)];
    }

    public static ExportSearch Find(IEnumerable<string> roots)
    {
        var locations = roots.Where(IsAbsolute).Select(p => Path.TrimEndingDirectorySeparator(Path.GetFullPath(p)))
            .Distinct(StringComparer.OrdinalIgnoreCase).ToArray();
        var folders = new Dictionary<string, ExportFolder>(StringComparer.OrdinalIgnoreCase);
        bool foundRoot = false;
        bool unreadable = false;
        foreach (var root in locations)
        {
            AddIfExport(root);
            // Only the exporter's immediate per-character directories are candidates.
            // A user-picked home or account folder never causes a recursive disk scan.
            if (!Path.GetFileName(root).Equals(ExportDirectory, StringComparison.OrdinalIgnoreCase)) continue;
            try
            {
                foreach (var child in Directory.EnumerateDirectories(root))
                {
                    foundRoot = true;
                    AddIfExport(child);
                }
                foundRoot = true;
            }
            catch (DirectoryNotFoundException) { }
            catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
            { unreadable = true; }
        }
        return new(folders.Values.OrderByDescending(f => f.ReadyToConnect)
            .ThenBy(f => f.Name, StringComparer.OrdinalIgnoreCase)
            .ThenBy(f => f.Path, StringComparer.OrdinalIgnoreCase).ToArray(), locations, foundRoot, unreadable);

        void AddIfExport(string path)
        {
            bool stats = File.Exists(Path.Combine(path, "character.json"));
            bool quests = File.Exists(Path.Combine(path, "quests.json"));
            bool bank = File.Exists(Path.Combine(path, "bank.json"));
            bool inventory = File.Exists(Path.Combine(path, "inventory.json"));
            if (stats || quests || bank || inventory)
                folders.TryAdd(path, new(path, stats, quests, bank, inventory));
        }
    }

    private static bool IsAbsolute(string? path) =>
        !string.IsNullOrWhiteSpace(path) && path.IndexOfAny(Path.GetInvalidPathChars()) < 0 &&
        Path.IsPathFullyQualified(path);

    private static string[] LauncherHomes(string directory)
    {
        try
        {
            using var stream = File.OpenRead(Path.Combine(directory, "settings.json"));
            if (stream.Length > 128_000) return [];
            using var document = JsonDocument.Parse(stream);
            if (document.RootElement.ValueKind != JsonValueKind.Object ||
                !document.RootElement.TryGetProperty("jvmArguments", out var arguments) ||
                arguments.ValueKind != JsonValueKind.Array) return [];
            const string prefix = "-Duser.home=";
            // Read the configured home as data. Do not invoke the launcher, Java or
            // a shell, and never consume unrelated arguments or RuneLite credentials.
            return arguments.EnumerateArray().Where(a => a.ValueKind == JsonValueKind.String)
                .Select(a => a.GetString()!.Trim().Trim('"'))
                .Where(a => a.StartsWith(prefix, StringComparison.Ordinal))
                .Select(a => a[prefix.Length..].Trim().Trim('"')).Where(IsAbsolute).Select(Path.GetFullPath).ToArray();
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or JsonException or ArgumentException)
        { return []; }
    }
}
