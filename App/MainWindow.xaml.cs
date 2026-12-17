using System.Net.Http;
using System.Diagnostics;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Threading;
using Microsoft.Win32;

namespace QuestWeaver.Desktop;

public partial class MainWindow : Window
{
    private enum QuestLogScope { All, Planned, NeedsAttention, Complete }
    private record FolderChoice(string Label, string Path);
    private record CheckpointDraft(string QuestKey, int Boundary, string RemainingEssence);
    private readonly string storage;
    private readonly DispatcherTimer debounce = new() { Interval = TimeSpan.FromMilliseconds(450) };
    private readonly DispatcherTimer discoverTimer = new() { Interval = TimeSpan.FromSeconds(2) };
    private readonly DispatcherTimer freshnessTimer = new() { Interval = TimeSpan.FromSeconds(30) };
    private readonly HttpClient http;
    private readonly WikiCatalogue wiki;
    private readonly CancellationTokenSource lifetime = new();
    private CancellationTokenSource? refreshToken;
    private string? folder;
    private FileSystemWatcher? watcher;
    private FileSystemWatcher? directoryWatcher;
    private ExportReader? reader;
    private Snapshot? snapshot;
    private Catalogue? cached;
    private Catalogue? catalogue;
    private Plan? plan;
    private Preferences prefs = new();
    private CheckpointDraft? checkpointDraft;
    private readonly bool smoke;
    private bool closed;
    private bool searching;
    private int searchVersion;
    private string? customLocation;
    private string? lastConnectedId;
    private (bool Bank, bool Inventory, bool Equipment)? displayedFreshness;
    private string? displayedTimers;
    public bool RenderedDemo => plan?.Trips.Length > 0 && Next.Children.Count > 0;

    public MainWindow(bool smoke, string? smokeStorage = null, HttpClient? smokeWikiClient = null)
    {
        InitializeComponent();
        this.smoke = smoke;
        storage = smokeStorage ?? Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "QuestWeaver");
        http = smokeWikiClient ?? WikiCatalogue.CreateClient();
        wiki = new(http, Path.Combine(storage, "wiki.json"));
        debounce.Tick += async (_, _) => { debounce.Stop(); await RefreshExports(); };
        discoverTimer.Tick += async (_, _) => { if (Tabs.SelectedItem == SetupTab) await ScanFolders(); };
        freshnessTimer.Tick += async (_, _) =>
        {
            // Reconcile missed file notifications without interrupting an
            // export read already scheduled by the watcher.
            if (reader != null && refreshToken == null && !debounce.IsEnabled)
                await RefreshExports();
            else
                RefreshWhenFreshnessChanges(DateTimeOffset.UtcNow);
        };
        Closed += (_, _) =>
        {
            closed = true;
            debounce.Stop();
            discoverTimer.Stop();
            freshnessTimer.Stop();
            StopWatchingExports();
            refreshToken?.Cancel();
            lifetime.Cancel();
            http.Dispose();
        };
        Tabs.SelectedItem = SetupTab;
        Summary.Text = "Choose a character or try the anonymous demo";
        Loaded += async (_, _) =>
        {
            await ScanFolders();
            if (!closed)
            {
                discoverTimer.Start();
                freshnessTimer.Start();
            }
        };
        customLocation = ReadDiscoveryLocation();
        FolderAddress.Text = customLocation ?? "";
        lastConnectedId = ReadSetting("last-connected.txt");
        Tag = "RuneLite setup";
        ShowSetupStage(lastConnectedId == null ? SetupStage.Plugins : SetupStage.Settings);
        UpdateLayoutMode(Width);
        Text(Next, "Connect your RuneLite character in Setup or try the demo to see your next trip.");
        Text(Route, "Connect a character to see its quest route and training forecast.");
        Text(QuestDetailHost, "Connect a character or try the demo to browse quests.");
        cached = wiki.Cached();
        if ((!smoke || smokeWikiClient != null) && WikiCatalogue.NeedsRefresh(cached, DateTimeOffset.UtcNow))
            Loaded += async (_, _) => await RefreshWiki(WikiRefresh);
    }

    private async void UseSelected(object sender, RoutedEventArgs e)
        => await ConnectSelected();

    private async Task ConnectSelected()
    {
        if (Folders.SelectedItem is FolderChoice choice) await SelectFolder(choice.Path);
        else DiscoveryMessage.Text = "Choose your character from the list.";
    }

    private async void Browse(object sender, RoutedEventArgs e)
    {
        var dialog = new OpenFolderDialog { Title = "Choose a RuneLite, Character Export, or character folder" };
        if (dialog.ShowDialog(this) == true) await UseDiscoveryLocation(dialog.FolderName);
    }

    private async void FindExports(object sender, RoutedEventArgs e) => await ScanFolders(interactive: true);
    private async void FindAddress(object sender, RoutedEventArgs e) => await UseDiscoveryLocation(FolderAddress.Text);

    private void OpenCharacterExport(object sender, RoutedEventArgs e) =>
        OpenPlugin("https://runelite.net/plugin-hub/show/character-export");

    private void OpenQuestHelper(object sender, RoutedEventArgs e) =>
        OpenPlugin("https://runelite.net/plugin-hub/show/quest-helper");

    private void OpenConnectedFolder(object sender, RoutedEventArgs e)
    {
        if (smoke || folder == null) return;
        try { Process.Start(new ProcessStartInfo(folder) { UseShellExecute = true }); }
        catch (System.ComponentModel.Win32Exception)
        { SetupMessage.Text = "The connected export folder could not be opened. Check the path above using File Explorer."; }
    }

    private void OpenPlugin(string url)
    {
        if (smoke) return;
        try { Process.Start(new ProcessStartInfo(url) { UseShellExecute = true }); }
        catch (System.ComponentModel.Win32Exception)
        { DiscoveryMessage.Text = "Open this address in your browser: " + url; }
    }

    private async Task UseDiscoveryLocation(string address)
    {
        MissingCharacterHelp.IsExpanded = true;
        var path = Environment.ExpandEnvironmentVariables(address.Trim().Trim('"'));
        if (!Path.IsPathFullyQualified(path) || !Directory.Exists(path))
        {
            LocationMessage.Text = "That folder could not be opened. Copy its address from File Explorer or use Browse folders.";
            return;
        }
        customLocation = Path.TrimEndingDirectorySeparator(Path.GetFullPath(path));
        FolderAddress.Text = customLocation;
        LocationMessage.Text = "Checking this folder for Character Export files…";
        await ScanFolders(interactive: true, preferCustom: true);
        try
        {
            WriteSetting(Path.Combine(storage, "export-location.txt"), customLocation);
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
        { SetupMessage.Text = "QuestWeaver could not remember that folder for next time."; }
    }

    private string? ReadDiscoveryLocation()
    {
        var saved = ReadSetting("export-location.txt");
        return saved != null && Path.IsPathFullyQualified(saved) && Directory.Exists(saved) ? saved : null;
    }

    private string? ReadSetting(string name)
    {
        try
        {
            var file = new FileInfo(Path.Combine(storage, name));
            if (!file.Exists || file.Length > 4096) return null;
            return File.ReadAllText(file.FullName).Trim();
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or ArgumentException)
        { return null; }
    }

    private async Task ScanFolders(bool interactive = false, bool preferCustom = false)
    {
        if (closed || (searching && !interactive)) return;
        searching = true;
        var version = ++searchVersion;
        var custom = customLocation;
        if (interactive) DiscoveryMessage.Text = "Looking for Character Export files…";
        try
        {
            var result = await Task.Run(() =>
            {
                var recent = custom == null ? [] : ExportDiscovery.BrowseRoots(custom);
                var standard = smoke ? [Path.Combine(storage, ".runelite", "character-exporter")] :
                    ExportDiscovery.WindowsRoots(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile),
                        Environment.GetEnvironmentVariable("USERPROFILE"), Environment.GetEnvironmentVariable("HOME"),
                        Environment.GetEnvironmentVariable("HOMEDRIVE") + Environment.GetEnvironmentVariable("HOMEPATH"),
                        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData));
                return ExportDiscovery.Find(recent.Concat(standard));
            });
            if (closed || version != searchVersion) return;
            var previous = ((FolderChoice?)Folders.SelectedItem)?.Path ?? folder;
            var repeatedNames = result.Folders.GroupBy(f => f.Name, StringComparer.OrdinalIgnoreCase)
                .Where(g => g.Count() > 1).Select(g => g.Key).ToHashSet(StringComparer.OrdinalIgnoreCase);
            var choices = result.Folders.Select(f => new FolderChoice(
                $"{f.Name} · {(f.ReadyToConnect ? f.HasBank ? "bank file found" : "open bank in RuneLite" : "some exports missing")}" +
                (repeatedNames.Contains(f.Name) ? $" · {f.Path}" : ""), f.Path)).ToArray();
            var lastConnected = lastConnectedId == null ? null :
                choices.FirstOrDefault(c => FolderId(c.Path) == lastConnectedId);
            if (preferCustom && custom != null)
            {
                var prefix = Path.EndsInDirectorySeparator(custom) ? custom : custom + Path.DirectorySeparatorChar;
                var matching = choices.Where(c => c.Path.Equals(custom, StringComparison.OrdinalIgnoreCase) ||
                    c.Path.StartsWith(prefix, StringComparison.OrdinalIgnoreCase)).ToArray();
                LocationMessage.Text = matching.Length switch
                {
                    0 => "No Character Export files were found in this folder. Check the address from Open Folder in RuneLite.",
                    1 => "Found a character here. Choose Connect character to use these files.",
                    _ => $"Found {matching.Length} characters here. Choose the one you want to connect."
                };
                if (matching.Length == 1) previous = matching[0].Path;
                if (matching.Length > 1) previous = null;
            }
            if (!Folders.Items.Cast<FolderChoice>().SequenceEqual(choices) || preferCustom)
            {
                Folders.ItemsSource = choices;
                Folders.SelectedItem = choices.FirstOrDefault(c => string.Equals(c.Path, previous, StringComparison.OrdinalIgnoreCase)) ??
                    (!preferCustom && previous == null ? lastConnected : null) ??
                    (choices.Length == 1 ? choices[0] : null);
            }
            SearchLocations.Text = string.Join(Environment.NewLine, result.Roots);
            DiscoveryMessage.Text = choices.Length switch
            {
                0 when result.Unreadable => "An export folder could not be read. Use Open Folder in the plugin and browse to the address it opens.",
                0 when result.FoundExportDirectory => "Character Export’s folder exists. Sign in to RuneLite, open the bank and click Sync Available.",
                0 => "No exports found yet. If Character Export is enabled, use Open Folder in the plugin.",
                _ when folder == null && lastConnected != null && Equals(Folders.SelectedItem, lastConnected) =>
                    "Your last connected character is selected. Choose Connect character to resume.",
                1 => "Found one character. Check the name and choose Connect character.",
                _ => $"Found {choices.Length} exported characters. Choose the one you want to connect."
            };
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or ArgumentException)
        {
            if (!closed && version == searchVersion)
            {
                DiscoveryMessage.Text = "Automatic search could not finish. Use Open Folder in Character Export and browse to that address.";
                if (preferCustom) LocationMessage.Text = "Could not finish checking this folder. Try Browse folders.";
            }
        }
        finally { if (version == searchVersion) searching = false; }
    }

    private void ExportFolderSelected(object sender, SelectionChangedEventArgs e)
    {
        if (ConnectCharacter != null) ConnectCharacter.IsEnabled = Folders.SelectedItem is FolderChoice;
    }

    private async Task SelectFolder(string path)
    {
        StopWatchingExports();
        refreshToken?.Cancel();
        debounce.Stop();
        snapshot = null;
        plan = null;
        catalogue = null;
        checkpointDraft = null;
        Next.Children.Clear();
        Route.Children.Clear();
        QuestList.Items.Clear();
        QuestFilterStatus.Visibility = Visibility.Collapsed;
        Coverage.Text = "";
        ConnectedExports.Visibility = Visibility.Visible;
        Datasets.Text = "Reading exports…";
        folder = Path.GetFullPath(path);
        ConnectedFolderPath.Text = folder;
        Tag = Path.GetFileName(folder) + "\nReading exports";
        Summary.Text = Path.GetFileName(folder) + " · reading exports";
        var selectedReader = new ExportReader(folder);
        reader = selectedReader;
        prefs = ReadPrefs() with { AtPortTyras = false };
        ShowPrefs();
        await RefreshExports();
        if (!closed && reader == selectedReader && snapshot is { Stats.Data: not null, Quests.Data: not null, CoreSessionMismatch: false })
            Tabs.SelectedIndex = 0;
    }

    private void EnsureExportWatchers()
    {
        if (folder == null) return;
        // The file watcher follows an open directory handle. Watch its name from
        // the parent too, so a replacement at the same path gets a new handle.
        if (Path.GetDirectoryName(Path.TrimEndingDirectorySeparator(folder)) is { } parent)
            directoryWatcher ??= WatchPath(parent, NotifyFilters.DirectoryName, OnExportDirectory);
        if (Directory.Exists(folder))
            watcher ??= WatchPath(folder, NotifyFilters.FileName | NotifyFilters.LastWrite | NotifyFilters.Size, OnExport);
        else
        {
            watcher?.Dispose();
            watcher = null;
        }
    }

    private FileSystemWatcher? WatchPath(string path, NotifyFilters filter, FileSystemEventHandler changed)
    {
        FileSystemWatcher? candidate = null;
        try
        {
            candidate = new(path) { NotifyFilter = filter };
            candidate.Changed += changed;
            candidate.Created += changed;
            candidate.Deleted += changed;
            candidate.Renamed += (sender, args) => changed(sender, args);
            candidate.Error += (sender, _) => Dispatcher.BeginInvoke(new Action(() => ExportWatchInterrupted(sender)));
            candidate.EnableRaisingEvents = true;
            return candidate;
        }
        catch (Exception ex) when (ex is IOException or ArgumentException or UnauthorizedAccessException)
        {
            candidate?.Dispose();
            return null;
        }
    }

    private void StopWatchingExports()
    {
        watcher?.Dispose();
        watcher = null;
        directoryWatcher?.Dispose();
        directoryWatcher = null;
    }

    private void ExportWatchInterrupted(object sender)
    {
        if (closed) return;
        if (ReferenceEquals(sender, watcher))
        {
            watcher?.Dispose();
            watcher = null;
        }
        else if (ReferenceEquals(sender, directoryWatcher))
        {
            // A missed parent notification could have left the file watcher on a
            // displaced directory. Reopen both before taking a fresh snapshot.
            StopWatchingExports();
        }
        else return;
        QueueExportRefresh();
    }

    private void OnExportDirectory(object sender, FileSystemEventArgs e)
    {
        Dispatcher.BeginInvoke(new Action(() =>
        {
            if (closed || !ReferenceEquals(sender, directoryWatcher) || folder == null) return;
            var selectedPath = Path.TrimEndingDirectorySeparator(folder);
            if (string.Equals(e.FullPath, selectedPath, StringComparison.OrdinalIgnoreCase) ||
                e is RenamedEventArgs rename && string.Equals(rename.OldFullPath, selectedPath, StringComparison.OrdinalIgnoreCase))
            {
                watcher?.Dispose();
                watcher = null;
                QueueExportRefresh();
            }
        }));
    }

    private void OnExport(object sender, FileSystemEventArgs e)
    {
        if (!ExportReader.IsExport(e.Name) && !(e is RenamedEventArgs rename && ExportReader.IsExport(rename.OldName))) return;
        Dispatcher.BeginInvoke(new Action(() =>
        {
            if (!closed && ReferenceEquals(sender, watcher)) QueueExportRefresh();
        }));
    }

    private void QueueExportRefresh()
    {
        debounce.Stop();
        debounce.Start();
    }

    private async void RefreshClicked(object sender, RoutedEventArgs e) => await RefreshExports();
    private async Task RefreshExports()
    {
        if (reader == null) return;
        EnsureExportWatchers();
        refreshToken?.Cancel();
        var tokenSource = CancellationTokenSource.CreateLinkedTokenSource(lifetime.Token);
        refreshToken = tokenSource;
        try
        {
            var fresh = await reader.Refresh(tokenSource.Token);
            if (!tokenSource.IsCancellationRequested)
            {
                var now = DateTimeOffset.UtcNow;
                var freshness = fresh.ContainerFreshness(now);
                bool keepRoute = snapshot is { } previous && previous.HasSamePlanningData(fresh) &&
                    freshness == displayedFreshness && TimerMinutes(now) == displayedTimers;
                snapshot = fresh;
                if (fresh is { Stats.Message: "Ready", Quests.Message: "Ready", CoreSessionMismatch: false })
                {
                    RememberConnectedFolder();
                    if (setupStage == SetupStage.Connect)
                    {
                        ShowSetupStage(SetupStage.Settings);
                        if (Tabs.SelectedItem == SetupTab) Tabs.SelectedIndex = 0;
                    }
                }
                if (keepRoute) RenderExportStatus(fresh, freshness);
                else Render(now);
            }
        }
        catch (OperationCanceledException) { }
        finally
        {
            if (refreshToken == tokenSource) refreshToken = null;
            tokenSource.Dispose();
        }
    }

    private void DemoClicked(object sender, RoutedEventArgs e) => StartDemo();
    private void StartDemo()
    {
        StopWatchingExports();
        debounce.Stop();
        refreshToken?.Cancel();
        reader = null;
        folder = null;
        ConnectedExports.Visibility = Visibility.Collapsed;
        ShowSetupStage(SetupStage.Settings);
        prefs = new(Ironman: false);
        checkpointDraft = null;
        ShowPrefs();
        snapshot = Demo.Create();
        Render();
        Tabs.SelectedIndex = 0;
    }

    private static string FolderId(string path) =>
        Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(path.TrimEnd(Path.DirectorySeparatorChar).ToUpperInvariant())));

    private string? PrefFile() => folder == null ? null : Path.Combine(storage, FolderId(folder) + ".json");

    private void RememberConnectedFolder()
    {
        if (folder == null) return;
        var id = FolderId(folder);
        if (id == lastConnectedId) return;
        try
        {
            WriteSetting(Path.Combine(storage, "last-connected.txt"), id);
            lastConnectedId = id;
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
        { SetupMessage.Text = "QuestWeaver could not remember this character for next time."; }
    }

    private Preferences ReadPrefs()
    {
        try
        {
            var file = PrefFile();
            if (file != null && File.Exists(file))
                return JsonSerializer.Deserialize<Preferences>(File.ReadAllText(file), ExportReader.Json) ?? new();
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or JsonException)
        { SetupMessage.Text = "Saved preferences could not be read."; }
        return new();
    }

    private bool Persist(Preferences next)
    {
        try
        {
            WritePrefs(next);
            prefs = next;
            Render();
            return true;
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
        { MessageBox.Show(this, "Could not save QuestWeaver preferences.", "QuestWeaver"); return false; }
    }

    private void WritePrefs(Preferences next)
    {
        if (PrefFile() is not { } file) return;
        WriteSetting(file, JsonSerializer.Serialize(next, ExportReader.Json));
    }

    private void WriteSetting(string file, string content)
    {
        Directory.CreateDirectory(storage);
        var temporary = file + "." + Guid.NewGuid().ToString("N") + ".tmp";
        try
        {
            File.WriteAllText(temporary, content);
            File.Move(temporary, file, true);
        }
        finally { File.Delete(temporary); }
    }

    private void RememberTrip(Trip? trip)
    {
        if (trip == null || folder == null) return;
        var anchor = TripAnchor.From(trip);
        if (prefs.CurrentTrip is { Stops: { } stops } current && current.Region == anchor.Region &&
            stops.SequenceEqual(anchor.Stops)) return;
        var next = prefs with { CurrentTrip = anchor };
        try { WritePrefs(next); }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
        { SetupMessage.Text = "The current trip could not be saved for this character."; }
        prefs = next;
    }

    private void ShowPrefs()
    {
        Iron.IsChecked = prefs.Ironman;
        Guild.IsChecked = prefs.Unlocks?.Contains("Warriors’ Guild access") == true;
        Pie.IsChecked = prefs.Unlocks?.Contains("Boost Agility +5") == true;
        BotanicalPie.IsChecked = prefs.Unlocks?.Contains("Boost Herblore +4") == true;
        AxemanFolly.IsChecked = prefs.Unlocks?.Contains("Boost Woodcutting +1") == true;
        MushroomPie.IsChecked = prefs.Unlocks?.Contains("Boost Crafting +4") == true;
        RangedBoost.IsChecked = prefs.Unlocks?.Contains("Boost Ranged +4") == true;
        Tyras.IsChecked = prefs.AtPortTyras;
        StandardSpellbook.IsChecked = prefs.StandardSpellbook;
        PrioritySkills.Text = string.Join(", ", prefs.RewardPriorities());
        TrainingRates.Text = string.Join(", ", (prefs.TrainingRates ?? []).OrderBy(rate => rate.Key, StringComparer.Ordinal)
            .Select(rate => $"{rate.Key}={rate.Value}"));
        PlayerHouse.IsChecked = prefs.Unlocks?.Contains("Player-owned house") == true;
        Points.Text = prefs.QuestPoints.ToString(System.Globalization.CultureInfo.InvariantCulture);
        Slots.Text = prefs.ReserveSlots.ToString(System.Globalization.CultureInfo.InvariantCulture);
    }

    private void SavePreferences(object sender, RoutedEventArgs e)
    {
        if (!int.TryParse(Points.Text, out int points) || points is < 0 or > 1000 ||
            !int.TryParse(Slots.Text, out int slots) || slots is < 0 or > 27)
        { SetupMessage.Text = "Enter a valid quest-point total and a slot reserve from 0 to 27."; return; }
        var unlocks = new List<string>();
        if (Guild.IsChecked == true) unlocks.Add("Warriors’ Guild access");
        if (Pie.IsChecked == true) unlocks.Add("Boost Agility +5");
        if (BotanicalPie.IsChecked == true) unlocks.Add("Boost Herblore +4");
        if (AxemanFolly.IsChecked == true) unlocks.Add("Boost Woodcutting +1");
        if (MushroomPie.IsChecked == true) unlocks.Add("Boost Crafting +4");
        if (RangedBoost.IsChecked == true) unlocks.Add("Boost Ranged +4");
        if (PlayerHouse.IsChecked == true) unlocks.Add("Player-owned house");
        var enteredSkills = PrioritySkills.Text.Split(',', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries);
        var prioritySkills = new HashSet<string>(StringComparer.Ordinal);
        foreach (var entered in enteredSkills)
        {
            if (Lamp.FindSkill(entered) is not { } skill)
            {
                SetupMessage.Text = $"\"{entered}\" is not a skill. Check the spelling and save again.";
                PrioritySkills.Focus();
                return;
            }
            prioritySkills.Add(skill);
        }
        var trainingRates = new Dictionary<string, int>(StringComparer.Ordinal);
        foreach (var entered in TrainingRates.Text.Split(',', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries))
        {
            var pair = entered.Split('=', StringSplitOptions.TrimEntries);
            if (pair.Length != 2 || Lamp.FindSkill(pair[0]) is not { } skill ||
                !int.TryParse(pair[1], out int rate) || !Preferences.IsTrainingRateValid(rate))
            {
                SetupMessage.Text = "Enter training rates like Agility=25000, from 100 to 5,000,000 XP/hour.";
                TrainingRates.Focus();
                return;
            }
            if (!trainingRates.TryAdd(skill, rate))
            {
                SetupMessage.Text = $"Enter one training rate for {skill}.";
                TrainingRates.Focus();
                return;
            }
        }
        if (Persist(prefs with { Ironman = Iron.IsChecked == true, QuestPoints = points, ReserveSlots = slots,
            Unlocks = [.. unlocks], AtPortTyras = Tyras.IsChecked == true,
            StandardSpellbook = StandardSpellbook.IsChecked == true, PrioritySkills = [.. prioritySkills],
            TrainingRates = trainingRates }))
            SetupMessage.Text = "Preferences saved.";
    }

    private async void WikiClicked(object sender, RoutedEventArgs e) => await RefreshWiki((Button)sender);

    private async Task RefreshWiki(Button button)
    {
        if (!button.IsEnabled) return;
        button.IsEnabled = false;
        SetupMessage.Text = "Checking the public Wiki catalogue…";
        try
        {
            cached = await wiki.Refresh(lifetime.Token);
            SetupMessage.Text = $"Wiki index updated {cached.Refreshed?.ToLocalTime():g}.";
            Render();
        }
        catch (Exception ex) when (ex is IOException or InvalidDataException or UnauthorizedAccessException or HttpRequestException or
            JsonException or KeyNotFoundException or InvalidOperationException or OperationCanceledException)
        {
            if (!closed) SetupMessage.Text = "Wiki refresh failed. Continuing with the last available catalogue.";
        }
        finally { button.IsEnabled = true; }
    }

    private void RefreshWhenFreshnessChanges(DateTimeOffset now)
    {
        if (snapshot is { } data && (TimerMinutes(now) != displayedTimers ||
            (folder != null && data.ContainerFreshness(now) != displayedFreshness)))
            Render(now);
    }

    private string TimerMinutes(DateTimeOffset now) => string.Join(",",
        (prefs.CheckpointTimers ?? []).OrderBy(p => p.Key, StringComparer.Ordinal)
            .Select(p => Math.Max(0, Math.Ceiling((p.Value.ReadyAt - now).TotalMinutes))));

    private void RenderExportStatus(Snapshot data, (bool Bank, bool Inventory, bool Equipment) freshness)
    {
        var (bankFresh, inventoryFresh, equipmentFresh) = freshness;
        UpdateCharacterStatus(data, bankFresh, inventoryFresh);
        var status = new List<string>
        {
            Status("Stats (character.json)", data.Stats),
            Status("Quests (quests.json)", data.Quests),
            Status("Bank (bank.json)", data.Bank, bankFresh),
            Status("Inventory (inventory.json)", data.Inventory, inventoryFresh),
            Status("Equipment (optional)", data.Equipment, equipmentFresh)
        };
        if (data.Stats.Message != "Ready" || data.Quests.Message != "Ready" || !inventoryFresh)
            status.Add("Sign in to this character in RuneLite and click Sync Available in Character Export. Then click Refresh connected exports.");
        if (!bankFresh) status.Add("Open the bank in RuneLite to confirm supplies.");
        if (folder != null && watcher == null)
            status.Add("QuestWeaver will retry watching this folder automatically.");
        var text = string.Join("\n", status);
        if (Datasets.Text != text) Datasets.Text = text;
    }

    private void Render(DateTimeOffset? at = null)
    {
        if (snapshot is not { } data) return;
        var now = at ?? DateTimeOffset.UtcNow;
        var (bankFresh, inventoryFresh, equipmentFresh) = data.ContainerFreshness(now);
        displayedFreshness = (bankFresh, inventoryFresh, equipmentFresh);
        RenderExportStatus(data, (bankFresh, inventoryFresh, equipmentFresh));
        displayedTimers = TimerMinutes(now);
        var available = Catalogue.Available(cached, data.Quests.Data);
        catalogue = available.IncludeUnmatchedExports(data.Quests.Data);
        var points = QuestPoints.Count(catalogue, data, prefs);
        PointsMessage.Text = $"At least {points.FromCompletedQuests} quest points from completed quests. " +
            "Enter your in-game total if it is higher.";
        var name = folder == null ? "Anonymous demo" : Path.GetFileName(folder);

        var cape = catalogue.Entries.Where(q => q.Cape).ToArray();
        Coverage.Text = $"{cape.Length} cape quests · {cape.Count(q => q.Route is { Manual: false })} checkpoint routes · " +
            $"{cape.Count(q => q.Route is { Manual: true })} with guide handoffs · " +
            $"{cape.Count(q => q.Route == null)} guide only · {catalogue.Entries.Count(q => !q.Classified)} unclassified. " +
            $"Wiki index {available.Refreshed?.ToLocalTime():g}.";
        bool comparisonExpanded = Route.Children.OfType<Expander>().Any(e => e.IsExpanded);
        var routeSelection = routeTrips?.SelectedItem is ListBoxItem { Tag: Trip selectedTrip }
            ? TripKey(selectedTrip) : ((string Key, int Index)?)null;
        routeTrips = null;
        routeDetail = null;
        nextTripColumns = null;
        nextTripArt = null;
        routeColumns = null;
        Next.Children.Clear();
        Route.Children.Clear();
        if (data.CoreSessionMismatch || data.Stats.Data == null || data.Quests.Data == null)
        {
            plan = null;
            QuestList.Items.Clear();
            QuestFilterStatus.Visibility = Visibility.Collapsed;
            Summary.Text = $"{name} · Waiting for RuneLite exports";
            TitleText(Next, "Waiting for RuneLite");
            if (data.CoreSessionMismatch) Text(Next, "Stats and quests came from different RuneLite sessions.");
            Text(Next, "Sign in to this character and click Sync Available in Character Export. Check the export status in Setup.");
            return;
        }
        plan = Planner.Build(catalogue, data, prefs, now);
        UpdateCharacterStatus(data, bankFresh, inventoryFresh);
        var forecast = Planner.Build(catalogue, data, prefs, now, projectTraining: true);
        var baseline = Planner.Build(catalogue, data, prefs, now, batch: false, projectTraining: true);
        var issues = Feasibility.Validate(plan, data, prefs, now, catalogue);

        var trip = plan.Trips.FirstOrDefault();
        var training = plan.NextTraining;
        if (issues.Length > 0)
        {
            TitleText(Next, "Route needs verification");
            foreach (var issue in issues) Text(Next, issue);
            training = null;
        }
        else if (trip != null)
        {
            RememberTrip(trip);
            AddTrip(Next, trip, interactive: true);
            if (plan.NearbyGuides.Length > 0)
            {
                var nearby = new StackPanel();
                Heading(nearby, "Nearby quests");
                foreach (var guide in plan.NearbyGuides)
                    AddGuideDetailsButton(nearby, guide.Quest,
                        $"{guide.Quest.Name} · {GuideHandoffs.StartRegion(guide.Quest)}");
                Next.Children.Add(Card(nearby));
            }
            if (training is { } afterTripTarget && plan.HeldLamps.Length > 0)
                ShowHeldLamps(afterTripTarget, afterReadyTrips: true);
        }
        else if (plan.Unresolved.FirstOrDefault(p => p.CanResumeWithCheckpoint) is { Quest: var resumable })
        {
            TitleText(Next, "Resume " + resumable.Name);
            Text(Next, "Select your last completed step.");
            var checkpoint = new Button { Content = "Choose checkpoint", HorizontalAlignment = HorizontalAlignment.Left };
            checkpoint.Click += (_, _) => ShowQuest(resumable, focusCheckpoint: true);
            Next.Children.Add(checkpoint);
            training = null;
        }
        else if (training is { } lampTarget && plan.HeldLamps.Length > 0)
        {
            TitleText(Next, plan.HeldLamps.Length == 1
                ? "Use a carried lamp before training" : "Use carried lamps before training");
            ShowHeldLamps(lampTarget, afterReadyTrips: false);
        }
        else
        {
            var handoff = plan.NextGuide;
            if (handoff is { Quest: var guide })
            {
                TitleText(Next, "Guide handoff · " + guide.Name);
                IconLine(Next, "↗", handoff.HasParsedRequirements
                    ? "Known requirements met · Check the guide for supplies"
                    : "In progress · Check the guide for where to resume");
                if (guide.RouteNeedsReview) Text(Next, "The latest Wiki revision needs route verification.");
                Link(Next, guide, showRevision: false);
                AddGuideDetailsButton(Next, guide, "View in Quest Log");
            }
            else
            {
                TitleText(Next, "No ready trip");
                Text(Next, "Check Setup for exports or Quest Log for requirements.");
            }
        }
        if (issues.Length == 0)
        {
            ShowQuestXp(Next, training, trip != null);
            var guides = new StackPanel();
            var nearbyKeys = plan.NearbyGuides.Select(guide => guide.Quest.Key).ToHashSet();
            foreach (var guide in plan.AvailableGuides.Where(option => option.HasParsedRequirements &&
                !nearbyKeys.Contains(option.Quest.Key)))
            {
                var label = GuideHandoffs.StartRegion(guide.Quest) is { } start
                    ? $"{guide.Quest.Name} · {start}" : guide.Quest.Name;
                AddGuideDetailsButton(guides, guide.Quest, label);
            }
            if (guides.Children.Count > 0)
                Next.Children.Add(new Expander { Header = trip == null
                    ? $"Quest guides with known requirements met ({guides.Children.Count})"
                    : $"Quest guides after mapped trips ({guides.Children.Count})", Content = guides });
            if (plan.GuideRewards.Length > 0) ShowQuestXp(Route, plan.NextTraining, trip != null);
        }
        var forecastIssues = Feasibility.Validate(forecast, data, prefs, now, catalogue);
        if (forecastIssues.Length == 0)
        {
            Text(Route, $"Mapped forecast · {RouteTotals(forecast)}");
            var comparison = new StackPanel { Margin = new Thickness(0, 5, 0, 0) };
            var baselineIssues = Feasibility.Validate(baseline, data, prefs, now, catalogue);
            if (baselineIssues.Length == 0)
            {
                Text(comparison, $"Quest-by-quest forecast · {RouteTotals(baseline)}");
                if (!forecast.CoversSameCheckpoints(baseline))
                    Text(comparison, "These forecasts cover different checkpoints, so their totals can’t be compared directly.");
                else
                {
                    int difference = baseline.EstimatedTotalMinutes - forecast.EstimatedTotalMinutes;
                    Text(comparison, difference switch
                    {
                        > 0 => $"Grouping saves about {difference} minutes across the same checkpoints.",
                        < 0 => $"Grouping adds about {-difference} minutes across the same checkpoints.",
                        _ => "Both forecasts take about the same time across the same checkpoints."
                    });
                }
            }
            Text(comparison, $"Training uses your Setup rates, with {Preferences.DefaultTrainingXpPerHour:N0} XP/hour for other skills.");
            Text(comparison, "The mapped forecast excludes guide rewards, guide time and sourcing time outside the GE.");
            Route.Children.Add(new Expander { Header = "Compare routes and estimates", Content = comparison,
                IsExpanded = comparisonExpanded, Margin = new Thickness(0, 4, 0, 10) });
        }
        else Text(Route, "The training forecast needs verification. Showing the route before projected training.");
        if (plan.Unresolved.Length > 0)
        {
            var unresolved = new Button
            {
                Content = "View quests that need attention",
                HorizontalAlignment = HorizontalAlignment.Left
            };
            unresolved.Click += (_, _) =>
            {
                Filter.Clear();
                QuestStatus.SelectedIndex = (int)QuestLogScope.NeedsAttention;
                Tabs.SelectedItem = QuestLogTab;
                QuestList.Focus();
            };
            Route.Children.Add(unresolved);
        }
        RenderTripList(forecastIssues.Length == 0 ? forecast.Trips : plan.Trips, routeSelection);
        UpdateQuestList();

        void AddGuideDetailsButton(Panel parent, Quest quest, string label)
        {
            var details = new Button { Content = label, HorizontalAlignment = HorizontalAlignment.Left };
            details.Click += (_, _) => ShowQuest(quest);
            parent.Children.Add(details);
        }

        void ShowQuestXp(StackPanel parent, Training? target, bool afterReadyTrips)
        {
            var xp = new StackPanel();
            int guideSavings = plan.GuideRewards.Sum(source => source.TrainingXpSaved);
            if (plan.GuideRewards.Length > 0)
            {
                Heading(xp, afterReadyTrips ? "Quest XP after mapped trips" : "Quest XP before training");
                foreach (var stage in plan.GuideRewards.GroupBy(source => source.Stage))
                {
                    if (stage.Key > 0) IconLine(xp, "→", "After the quests above");
                    foreach (var source in stage)
                    {
                        AddGuideDetailsButton(xp, source.Quest, "View " + source.Quest.Name);
                        if (!source.HasXp) IconLine(xp, "→", "Needed for a reward quest below");
                        foreach (var award in source.Fixed.GroupBy(award => award.Skill))
                            IconLine(xp, "+", $"{award.Key} · {award.Sum(a => a.Xp):N0} XP");
                        ShowChoices(xp, source.Choices);
                    }
                }
            }
            if (target != null)
            {
                int savings = guideSavings + plan.HeldLamps.Sum(lamp => lamp.TrainingXpSaved);
                if (savings > 0)
                    IconLine(xp, "✓", $"{savings:N0} {target.Skill} XP covered · {target.Quest}");
                int gap = target.Xp - savings;
                if (gap > 0)
                    IconLine(xp, "↑", $"{target.Skill} {target.Level} · {gap:N0} XP {(savings > 0 ? "left after rewards" : "needed")} · {target.Quest}");
            }
            if (xp.Children.Count > 0) parent.Children.Add(Card(xp));
        }

        void ShowHeldLamps(Training target, bool afterReadyTrips)
        {
            if (afterReadyTrips) Heading(Next, "Carried quest XP");
            foreach (var source in plan.HeldLamps.GroupBy(lamp => lamp.Quest))
            {
                var quantity = source.Count() == 1 ? "lamp" : $"{source.Count()} lamps";
                IconLine(Next, "+", $"{source.Key.Name} · {quantity} · {target.Skill} · {source.Sum(lamp => lamp.Xp):N0} XP");
            }
        }
    }

    private static string RouteTotals(Plan plan) =>
        $"{plan.Trips.Length} trips, {plan.BankVisits} bank visits, {plan.TrainingXp:N0} training XP, " +
        $"about {plan.EstimatedTotalMinutes} minutes total.";

    private static string Status<T>(string label, Dataset<T> dataset, bool fresh = true) where T : class
    {
        var state = !fresh && dataset.Message == "Ready" ? "Out of date" : dataset.Message;
        return label + " · " + state + (dataset.Time is { } time ? $" · {time.ToLocalTime():g}" : "");
    }

    private void AddTrip(StackPanel panel, Trip trip, bool interactive)
    {
        foreach (var training in trip.TrainingBefore ?? [])
        {
            var time = training.Minutes < 1 ? "under 1 min" : $"about {Math.Ceiling(training.Minutes):N0} min";
            Text(panel, $"{training.Skill} {training.Level} · {training.Xp:N0} XP · {time} at " +
                $"{prefs.TrainingXpPerHour(training.Skill):N0} XP/hour · {training.Quest}");
        }
        if (interactive)
        {
            panel.Children.Add(TripBanner(trip));
            IconLine(panel, trip.WaitMinutes > 0 ? "◷" : "→", trip.Why);
        }
        else
        {
            Heading(panel, trip.Region);
            Text(panel, $"About {trip.Minutes} min · {trip.FreeSlots} planned free slots");
            if (trip.WaitMinutes > 0) IconLine(panel, "◷", $"Wait about {trip.WaitMinutes} min");
        }
        if (trip.Journey is { Instruction.Length: > 0 } journey) IconLine(panel, "→", journey.Instruction);
        foreach (var fare in trip.Supplies.Where(line => line.Action == "Keep for fare"))
            Text(panel, $"Keep for fare · {fare.Quantity} × {fare.Item}");

        var supplies = new StackPanel();
        bool prepareAfterArrival = trip.Journey?.PrepareAfterArrival == true;
        Heading(supplies, prepareAfterArrival ? "Pack after you leave Port Tyras" : "What to do in RuneLite");
        var pack = trip.Supplies.Where(line => line.Action != "Keep for fare").ToArray();
        if (interactive && trip.BankVisit && pack.All(l => l.Action is not ("Deposit" or "Deposit equipped" or "Withdraw")))
            Text(supplies, prepareAfterArrival ? "Visit a bank after you leave Port Tyras." : "Visit a bank before this stop.");
        if (pack.Length == 0)
            Text(supplies, trip.Objectives.Any(o => o.GuideHandoff)
                ? "Check the guide for supplies and gear." : "No extra supplies needed for these stops.");
        foreach (var section in pack.GroupBy(SupplySection).OrderBy(section => section.Key.Order))
        {
            supplies.Children.Add(new TextBlock
            {
                Text = section.Key.Title, FontWeight = FontWeights.SemiBold,
                Foreground = (Brush)FindResource("Accent"), Margin = new Thickness(0, 4, 0, 5)
            });
            foreach (var supply in section)
                IconLine(supplies, supply.Action switch
                {
                    "Keep" or "Keep equipped" => "✓",
                    "Deposit" or "Deposit equipped" => "↑",
                    "Withdraw" => "↓",
                    "Unknown / verify" => "?",
                    _ => "+"
                }, SupplyInstruction(supply));
        }

        var steps = new StackPanel();
        Heading(steps, "Quest steps");
        var activeCheckpoints = new HashSet<string>(StringComparer.Ordinal);
        string destination = trip.Region;
        foreach (var (objective, index) in trip.Objectives.Select((stop, index) => (stop, index)))
        {
            var step = new StackPanel();
            if (objective.Stop.Region != destination)
            {
                destination = objective.Stop.Region;
                Text(step, "Then walk to " + destination + ".");
            }
            step.Children.Add(new TextBlock
            {
                Text = $"{index + 1:00}   {objective.Quest.Name}", FontWeight = FontWeights.SemiBold,
                Foreground = (Brush)FindResource("Accent")
            });
            Text(step, objective.Stop.Objective);
            if (interactive)
            {
                var actions = new WrapPanel();
                step.Children.Add(actions);
                if (!activeCheckpoints.Add(objective.Quest.Key))
                    Text(step, "After the earlier step");
                else if (!objective.Final)
                {
                    var button = new Button { Content = "Mark step complete", Style = (Style)FindResource("Primary") };
                    button.Click += (_, _) =>
                    {
                        if (objective.Stop.DeliveredAfter is int delivered)
                            SaveDelivery(objective.Quest, delivered);
                        else SaveCheckpoint(objective.Quest, objective.Index + 1);
                    };
                    actions.Children.Add(button);
                }
                else IconLine(step, "✓", "Complete in RuneLite · Auto-sync");
                Link(actions, objective.Quest, showRevision: false);
            }
            steps.Children.Add(new Border
            {
                BorderBrush = (Brush)FindResource("Stroke"), BorderThickness = new Thickness(0, 0, 0, 1),
                Padding = new Thickness(0, 0, 0, 9), Margin = new Thickness(0, 0, 0, 10), Child = step
            });
        }
        if (interactive)
        {
            var preparation = Card(supplies);
            preparation.VerticalAlignment = VerticalAlignment.Top;
            nextTripColumns = Pair(Card(steps), preparation, secondFirstWhenCompact: true);
            panel.Children.Add(nextTripColumns);
        }
        else
        {
            panel.Children.Add(steps);
            var prep = new Expander { Header = "Supplies for this trip", Content = supplies, Margin = new Thickness(0, 5, 0, 12) };
            panel.Children.Add(prep);
        }

        ShowLampRewards(panel, trip);
    }

    private void SaveCheckpoint(Quest q, int boundary) =>
        ApplyCheckpoint(q, prefs.WithCheckpoint(q, boundary, DateTimeOffset.UtcNow));

    private void SaveDelivery(Quest q, int delivered) =>
        ApplyCheckpoint(q, prefs.WithDelivery(q, delivered, DateTimeOffset.UtcNow));

    private void ApplyCheckpoint(Quest quest, Preferences next)
    {
        var draft = checkpointDraft;
        if (draft?.QuestKey == Planner.CheckpointKey(quest)) checkpointDraft = null;
        if (Persist(next)) Tyras.IsChecked = false;
        else checkpointDraft = draft;
    }

    private void FilterChanged(object sender, TextChangedEventArgs e) => UpdateQuestList();
    private void QuestStatusChanged(object sender, SelectionChangedEventArgs e) => UpdateQuestList();

    private string? QuestCompletion(Quest quest)
    {
        var exports = snapshot?.Quests.Data ?? [];
        bool Manual(Quest q) => prefs.ConfirmedComplete?.Contains(Planner.CheckpointKey(q), StringComparer.Ordinal) == true;
        if (Planner.State(quest, exports) == QuestState.FINISHED) return "Complete";
        if (Manual(quest)) return "Complete · confirmed manually";
        if (quest.Parent is { } parent && catalogue?.Entries.FirstOrDefault(q => q.Name == parent) is { } parentQuest &&
            (Planner.State(parentQuest, exports) == QuestState.FINISHED || Manual(parentQuest)))
            return "Complete · parent quest finished";
        return null;
    }

    private void UpdateQuestList()
    {
        if (catalogue == null || Filter == null || QuestStatus == null || QuestList == null) return;
        var pending = plan?.Unresolved.ToDictionary(q => q.Quest.Key) ?? [];
        var planned = plan?.Trips.SelectMany(t => t.Objectives).Select(o => o.Quest.Key)
            .ToHashSet(StringComparer.Ordinal) ?? [];
        var query = Catalogue.Normalize(Filter.Text);
        var scope = (QuestLogScope)QuestStatus.SelectedIndex;
        var previousRow = QuestList.SelectedItem as ListBoxItem;
        var selectedKey = previousRow?.Tag is Quest previouslySelected
            ? Planner.CheckpointKey(previouslySelected) : null;
        var previousFocus = questDetail?.IsKeyboardFocusWithin == true ? Keyboard.FocusedElement : null;
        ListBoxItem? selectedRow = null;
        QuestList.Items.Clear();
        foreach (var q in catalogue.Entries.Where(q => Catalogue.Normalize(q.Name).Contains(query, StringComparison.Ordinal))
            .OrderBy(q => q.Name, StringComparer.OrdinalIgnoreCase))
        {
            var completion = QuestCompletion(q);
            var unresolved = pending.GetValueOrDefault(q.Key);
            bool inRoute = planned.Contains(q.Key);
            bool visible = scope switch
            {
                QuestLogScope.Planned => inRoute,
                QuestLogScope.NeedsAttention => unresolved != null,
                QuestLogScope.Complete => completion != null,
                _ => true
            };
            if (!visible) continue;
            var stack = new StackPanel { Margin = new Thickness(4) };
            var reason = completion ?? unresolved?.Reason ?? (inRoute ? "In the route" : "Optional for this route");
            Text(stack, q.Name + " · " + reason);
            var row = new ListBoxItem { Content = stack, Tag = q };
            QuestList.Items.Add(row);
            if (Planner.CheckpointKey(q) == selectedKey) selectedRow = row;
        }
        QuestFilterStatus.Visibility = QuestList.Items.Count == 0 ? Visibility.Visible : Visibility.Collapsed;
        if (selectedRow == null) return;
        QuestList.SelectedItem = selectedRow;
        if (questDetail is not { } detail) return;
        if (previousFocus is TextBox previousInput &&
            detail.Children.OfType<StackPanel>().SelectMany(p => p.Children.OfType<TextBox>())
                .FirstOrDefault() is { } input)
        {
            input.BringIntoView();
            input.Focus();
            input.CaretIndex = Math.Min(previousInput.CaretIndex, input.Text.Length);
        }
        else if (previousFocus is ComboBox && detail.Children.OfType<ComboBox>().FirstOrDefault() is { } picker)
        {
            picker.BringIntoView();
            picker.Focus();
        }
    }

    private void QuestSelected(object sender, SelectionChangedEventArgs e)
    {
        if (!ReferenceEquals(e.Source, QuestList)) return;
        if (questDetail?.Parent is Panel oldHost) oldHost.Children.Remove(questDetail);
        QuestDetailHost.Children.Clear();
        questDetail = null;
        if (QuestList.SelectedItem is not ListBoxItem { Tag: Quest q })
        {
            Text(QuestDetailHost, "Select a quest to see its requirements and rewards.");
            return;
        }
        var stack = new StackPanel();
        questDetail = stack;
        PlaceQuestDetail();
        QuestDetailViewport.ScrollToTop();
        Heading(stack, q.Name);
        var guideLinks = new WrapPanel();
        Link(guideLinks, q);
        stack.Children.Add(guideLinks);
        if (q.Route == null && GuideHandoffs.StartRegion(q) is { } start)
            IconLine(stack, "↗", $"Start area · {start}");
        if (GuideHandoffs.ChoiceRewardNeedsReview(q))
            IconLine(stack, "?", "Selectable XP needs review · Check the guide");
        if (q.KnownGates is { Length: > 0 } gates) Text(stack, gates);
        if ((q.QuickGuideSections is { Length: > 0 } quick ? quick : q.Facts?.FullGuideSections) is { Length: > 0 } sections)
            Text(stack, "Guide sections · " + string.Join(" · ", sections));
        if (q.Facts is { } facts)
        {
            if (facts.ExplicitItems is { Length: > 0 } items)
                Text(stack, "Listed supplies · " + string.Join(", ", items.Select(i => $"{i.Quantity} × {i.Name}")));
            if (facts.QuestPoints is > 0 || facts.FixedRewards.Length > 0)
                Text(stack, "Known rewards · " + string.Join(", ", facts.FixedRewards
                    .Select(a => $"{a.Xp:N0} {a.Skill} XP")
                    .Concat(facts.QuestPoints is > 0 ? [$"{facts.QuestPoints} quest points"] : [])));
            if (facts.AccessRewards is { Length: > 0 } access)
                Text(stack, "Listed unlocks · " + string.Join(" · ", access.Select(reward =>
                    reward.Kind == WikiUnlockKind.Charter ? "Charter to " + reward.Target : "Access to " + reward.Target)));
        }
        var key = Planner.CheckpointKey(q);
        bool manual = prefs.ConfirmedComplete?.Contains(key, StringComparer.Ordinal) == true;
        bool completed = QuestCompletion(q) != null;
        if (!completed && catalogue is { } index && snapshot is { } data &&
            GuideHandoffs.MissingPrerequisites(q, index, data, prefs) is { Length: > 0 } prerequisites)
        {
            Text(stack, "Check these prerequisites");
            var links = new WrapPanel();
            foreach (var prerequisite in prerequisites)
            {
                var open = new Button { Content = prerequisite.Name };
                open.Click += (_, _) => ShowQuest(prerequisite);
                links.Children.Add(open);
            }
            stack.Children.Add(links);
        }
        if (manual || !completed)
        {
            var completion = new Button { Content = manual ? "Revert manual completion" : "Confirm quest completed",
                HorizontalAlignment = HorizontalAlignment.Left };
            completion.Click += (_, _) =>
            {
                if (!manual && MessageBox.Show(this, $"Confirm you finished {q.Name} in game. Refresh your exports for new XP.",
                    "QuestWeaver", MessageBoxButton.OKCancel) != MessageBoxResult.OK) return;
                var finished = (prefs.ConfirmedComplete ?? []).Where(x => x != key).ToList();
                if (!manual) finished.Add(key);
                Persist(prefs with { ConfirmedComplete = [.. finished] });
            };
            stack.Children.Add(completion);
        }
        if (q.Route is not { } route || route.Stops.Length < 2 || completed) return;
        var options = new ComboBox { Margin = new Thickness(0, 4, 0, 4) };
        System.Windows.Automation.AutomationProperties.SetName(options, "Last completed stop");
        options.Items.Add("No stops completed");
        int lastBoundary = route.DeliveryStart ?? route.Stops.Length - 1;
        for (var i = 0; i < lastBoundary; i++)
            options.Items.Add($"After stop {i + 1} · {route.Stops[i].Region}");
        var checkpoint = prefs.Checkpoint(q);
        var draft = checkpointDraft?.QuestKey == key ? checkpointDraft : null;
        options.SelectedIndex = Math.Clamp(draft?.Boundary ?? checkpoint.Boundary, -1, lastBoundary);
        var deliveredPanel = new StackPanel();
        Text(deliveredPanel, "Essence Drezel still needs");
        var deliveredInput = new TextBox { Width = 80, HorizontalAlignment = HorizontalAlignment.Left,
            Text = draft?.RemainingEssence ??
                (route.DeliveryTotal - checkpoint.Delivered).ToString(System.Globalization.CultureInfo.InvariantCulture) };
        System.Windows.Automation.AutomationProperties.SetName(deliveredInput, "Essence Drezel still needs");
        deliveredPanel.Children.Add(deliveredInput);
        var checkpointDescription = new TextBlock { Margin = new Thickness(0, 0, 0, 4) };
        // Export refreshes recreate Quest Log rows. Keep the current edit in
        // memory until the player saves it or changes character.
        options.SelectionChanged += (_, _) =>
        {
            RememberDraft();
            DescribeCheckpoint();
        };
        deliveredInput.TextChanged += (_, _) => RememberDraft();
        DescribeCheckpoint();
        void RememberDraft() => checkpointDraft = new(key, options.SelectedIndex, deliveredInput.Text);
        void DescribeCheckpoint()
        {
            checkpointDescription.Text = options.SelectedIndex > 0
                ? route.Stops[options.SelectedIndex - 1].Objective : "Choose the last stop you completed in RuneLite.";
            deliveredPanel.Visibility = options.SelectedIndex == route.DeliveryStart ? Visibility.Visible : Visibility.Collapsed;
        }
        var save = new Button { Content = "Save checkpoint", HorizontalAlignment = HorizontalAlignment.Left };
        save.Click += (_, _) =>
        {
            if (options.SelectedIndex < 0) return;
            if (options.SelectedIndex != route.DeliveryStart) SaveCheckpoint(q, options.SelectedIndex);
            else if (int.TryParse(deliveredInput.Text, out int remaining) && remaining > 0 && remaining <= route.DeliveryTotal)
                SaveDelivery(q, route.DeliveryTotal - remaining);
            else checkpointDescription.Text = $"Enter the amount Drezel still needs, from 1 to {route.DeliveryTotal}.";
        };
        var revert = new Button { Content = "Revert checkpoint", HorizontalAlignment = HorizontalAlignment.Left };
        revert.Click += (_, _) => SaveCheckpoint(q, -1);
        Text(stack, "Last completed stop");
        stack.Children.Add(options);
        stack.Children.Add(checkpointDescription);
        if (route.DeliveryStart != null) stack.Children.Add(deliveredPanel);
        stack.Children.Add(save);
        stack.Children.Add(revert);
    }

    private void ShowQuest(Quest quest, bool focusCheckpoint = false)
    {
        var key = Planner.CheckpointKey(quest);
        var row = QuestList.Items.OfType<ListBoxItem>().FirstOrDefault(item =>
            item.Tag is Quest q && Planner.CheckpointKey(q) == key);
        if (row == null && (Filter.Text.Length > 0 || QuestStatus.SelectedIndex != (int)QuestLogScope.All))
        {
            Filter.Clear();
            QuestStatus.SelectedIndex = (int)QuestLogScope.All;
            row = QuestList.Items.OfType<ListBoxItem>().FirstOrDefault(item =>
                item.Tag is Quest q && Planner.CheckpointKey(q) == key);
        }
        if (row == null) return;
        Tabs.SelectedIndex = 2;
        QuestList.SelectedItem = row;
        QuestList.ScrollIntoView(row);
        if (focusCheckpoint && questDetail is { } stack &&
            stack.Children.OfType<ComboBox>().FirstOrDefault() is { } options)
        {
            UpdateLayout();
            options.BringIntoView();
            options.Focus();
        }
        else row.Focus();
    }

    private void Link(Panel panel, Quest quest, bool showRevision = true)
    {
        var button = new Button { Content = "Open Wiki guide", HorizontalAlignment = HorizontalAlignment.Left };
        button.Click += (_, _) =>
        {
            if (smoke) return;
            try { Process.Start(new ProcessStartInfo(quest.Guide) { UseShellExecute = true }); }
            catch (System.ComponentModel.Win32Exception) { MessageBox.Show(this, quest.Guide, "Wiki guide"); }
        };
        panel.Children.Add(button);
        if (showRevision && quest.RevisionLink is { } revision)
        {
            var source = new Button { Content = $"OSRS Wiki revision {quest.Revision}",
                HorizontalAlignment = HorizontalAlignment.Left };
            source.Click += (_, _) =>
            {
                if (smoke) return;
                try { Process.Start(new ProcessStartInfo(revision) { UseShellExecute = true }); }
                catch (System.ComponentModel.Win32Exception) { MessageBox.Show(this, revision, "Wiki revision"); }
            };
            panel.Children.Add(source);
        }
    }

    private static void TitleText(StackPanel panel, string value) =>
        panel.Children.Add(new TextBlock { Text = value, FontFamily = new FontFamily("Georgia"), FontSize = 24,
            Margin = new Thickness(0, 9, 0, 7) });
    private static void Text(StackPanel panel, string value) =>
        panel.Children.Add(new TextBlock { Text = value, Margin = new Thickness(0, 2, 0, 4) });
}
