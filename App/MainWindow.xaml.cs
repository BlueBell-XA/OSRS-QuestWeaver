using System.Net.Http;
using System.Diagnostics;
using System.IO;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Threading;
using Microsoft.Win32;

namespace QuestWeaver.Desktop;

public partial class MainWindow : Window
{
    private record FolderChoice(string Label, string Path);
    private readonly string storage = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "QuestWeaver");
    private readonly DispatcherTimer debounce = new() { Interval = TimeSpan.FromMilliseconds(450) };
    private readonly HttpClient http = WikiCatalogue.CreateClient();
    private readonly WikiCatalogue wiki;
    private readonly CancellationTokenSource lifetime = new();
    private CancellationTokenSource? refreshToken;
    private string? folder;
    private FileSystemWatcher? watcher;
    private ExportReader? reader;
    private Snapshot? snapshot;
    private Catalogue? cached;
    private Catalogue? catalogue;
    private Plan? plan;
    private Preferences prefs = new();
    private Trip? pinned;
    private readonly bool smoke;
    private bool closed;
    public bool RenderedDemo => plan?.Trips.Length > 0 && Next.Children.Count > 0;

    public MainWindow(bool smoke)
    {
        InitializeComponent();
        this.smoke = smoke;
        wiki = new(http, Path.Combine(storage, "wiki.json"));
        debounce.Tick += async (_, _) => { debounce.Stop(); await RefreshExports(); };
        Closed += (_, _) =>
        {
            closed = true;
            debounce.Stop();
            watcher?.Dispose();
            refreshToken?.Cancel();
            lifetime.Cancel();
            http.Dispose();
        };
        if (smoke) { StartDemo(); return; }
        cached = wiki.Cached();
        var root = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), ".runelite", "character-exporter");
        try
        {
            if (Directory.Exists(root))
                foreach (var dir in Directory.EnumerateDirectories(root).Order(StringComparer.OrdinalIgnoreCase))
                    Folders.Items.Add(new FolderChoice(Path.GetFileName(dir), dir));
        }
        catch (IOException) { SetupMessage.Text = "Cannot read the RuneLite export folder. Choose a folder manually."; }
        catch (UnauthorizedAccessException) { SetupMessage.Text = "Cannot read the RuneLite export folder. Choose a folder manually."; }
        Folders.SelectedIndex = Folders.Items.Count == 1 ? 0 : -1;
        Tabs.SelectedItem = SetupTab;
        Summary.Text = "Choose a character or try the anonymous demo";
        if (cached?.Refreshed is not { } stamp || DateTimeOffset.UtcNow - stamp > TimeSpan.FromDays(7))
            Loaded += async (_, _) => await RefreshWiki(WikiRefresh);
    }

    private async void UseSelected(object sender, RoutedEventArgs e)
    {
        if (Folders.SelectedItem is FolderChoice choice) await SelectFolder(choice.Path);
        else SetupMessage.Text = "Choose a character folder first.";
    }

    private async void Browse(object sender, RoutedEventArgs e)
    {
        var dialog = new OpenFolderDialog { Title = "Choose the folder containing character.json" };
        if (dialog.ShowDialog(this) == true) await SelectFolder(dialog.FolderName);
    }

    private async Task SelectFolder(string path)
    {
        watcher?.Dispose();
        refreshToken?.Cancel();
        pinned = null;
        folder = Path.GetFullPath(path);
        reader = new(folder);
        prefs = ReadPrefs();
        ShowPrefs();
        try
        {
            watcher = new(folder) { NotifyFilter = NotifyFilters.FileName | NotifyFilters.LastWrite | NotifyFilters.Size };
            watcher.Changed += OnExport;
            watcher.Created += OnExport;
            watcher.Deleted += OnExport;
            watcher.Renamed += OnExport;
            watcher.Error += (_, _) => Dispatcher.BeginInvoke(new Action(() =>
                SetupMessage.Text = "Automatic export watching was interrupted. Use Refresh exports or select this folder again."));
            watcher.EnableRaisingEvents = true;
        }
        catch (Exception ex) when (ex is IOException or ArgumentException or UnauthorizedAccessException)
        { SetupMessage.Text = "Automatic watching is unavailable. Use Refresh exports."; }
        await RefreshExports();
        if (snapshot?.Stats.Data != null && snapshot.Quests.Data != null) Tabs.SelectedIndex = 0;
    }

    private void OnExport(object sender, FileSystemEventArgs e)
    {
        if (!ExportReader.IsExport(e.Name) && !(e is RenamedEventArgs rename && ExportReader.IsExport(rename.OldName))) return;
        Dispatcher.BeginInvoke(new Action(() => { if (!closed) { debounce.Stop(); debounce.Start(); } }));
    }

    private async void RefreshClicked(object sender, RoutedEventArgs e) => await RefreshExports();
    private async Task RefreshExports()
    {
        if (reader == null) return;
        refreshToken?.Cancel();
        var tokenSource = CancellationTokenSource.CreateLinkedTokenSource(lifetime.Token);
        refreshToken = tokenSource;
        try
        {
            var fresh = await reader.Refresh(tokenSource.Token);
            if (!tokenSource.IsCancellationRequested)
            {
                snapshot = fresh;
                Render();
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
        watcher?.Dispose();
        watcher = null;
        refreshToken?.Cancel();
        reader = null;
        folder = null;
        pinned = null;
        prefs = new(Ironman: false);
        ShowPrefs();
        snapshot = Demo.Create();
        Render();
        Tabs.SelectedIndex = 0;
    }

    private string? PrefFile()
    {
        if (folder == null) return null;
        var id = Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(folder.TrimEnd(Path.DirectorySeparatorChar).ToUpperInvariant())));
        return Path.Combine(storage, id + ".json");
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
            var file = PrefFile();
            if (file != null)
            {
                Directory.CreateDirectory(storage);
                File.WriteAllText(file + ".tmp", JsonSerializer.Serialize(next, ExportReader.Json));
                File.Move(file + ".tmp", file, true);
            }
            prefs = next;
            Render();
            return true;
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
        { MessageBox.Show(this, "Could not save QuestWeaver preferences.", "QuestWeaver"); return false; }
    }

    private void ShowPrefs()
    {
        Iron.IsChecked = prefs.Ironman;
        Guild.IsChecked = prefs.Unlocks?.Contains("Warriors’ Guild access") == true;
        Pie.IsChecked = prefs.Unlocks?.Contains("Boost Agility +5") == true;
        Tyras.IsChecked = prefs.AtPortTyras;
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
        if (Persist(prefs with { Ironman = Iron.IsChecked == true, QuestPoints = points, ReserveSlots = slots, Unlocks = [.. unlocks], AtPortTyras = Tyras.IsChecked == true }))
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
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or HttpRequestException or
            JsonException or KeyNotFoundException or InvalidOperationException or OperationCanceledException)
        {
            if (!closed) SetupMessage.Text = "Wiki refresh failed. Continuing with the last available catalogue.";
        }
        finally { button.IsEnabled = true; }
    }

    private void Render()
    {
        if (snapshot is not { } data) return;
        DateTimeOffset now = DateTimeOffset.UtcNow;
        catalogue = cached ?? Catalogue.Offline(data.Quests.Data);
        plan = Planner.Build(catalogue, data, prefs, now);
        var baseline = Planner.Build(catalogue, data, prefs, now, false);
        var issues = Feasibility.Validate(plan, data, prefs, now, catalogue);
        var name = folder == null ? "Anonymous demo" : Path.GetFileName(folder);
        var synced = data.Stats.Message == "Ready" && data.Quests.Message == "Ready" ? "Exports loaded" : "Check exports in Setup";
        Summary.Text = $"{name}  ·  {plan.Finished}/{plan.KnownCapeQuests} classified cape quests  ·  {synced}";
        Datasets.Text = string.Join("\n", new[] { Status("Stats", data.Stats), Status("Quests", data.Quests),
            Status("Bank", data.Bank), Status("Inventory", data.Inventory), Status("Equipment", data.Equipment) });
        if (!data.Bank.Fresh(now, TimeSpan.FromHours(12))) Datasets.Text += "\nOpen the bank in RuneLite to confirm supplies.";
        Coverage.Text = $"Catalogue: {catalogue.Entries.Count(q => q.Cape)} cape, {catalogue.Entries.Count(q => !q.Classified)} unclassified. " +
            $"Local models: {catalogue.Entries.Count(q => q.Route is { Manual: false })} checkpoint routes, " +
            $"{catalogue.Entries.Count(q => q.Route is { Manual: true })} with guide handoffs, " +
            $"{catalogue.Entries.Count(q => q.Route == null)} guide only. " +
            (cached == null ? "Bundled RuneLite index. Refresh Wiki to check current coverage." :
                $"Wiki index {cached.Refreshed?.ToLocalTime():g}.");
        Next.Children.Clear();
        Route.Children.Clear();
        var trip = pinned == null ? null : plan.Trips.FirstOrDefault(t => SameStops(t, pinned));
        trip ??= plan.Trips.FirstOrDefault();
        pinned = trip;
        if (issues.Length > 0)
        {
            TitleText(Next, "Route needs verification");
            foreach (var issue in issues) Text(Next, issue);
        }
        else if (trip != null) AddTrip(Next, trip, interactive: true);
        else
        {
            TitleText(Next, "No ready trip");
            Text(Next, "Check Setup for missing exports, or open Quest Log for blocked quests and guide handoffs.");
        }
        if (plan.NextTraining is { } train)
            Text(Next, $"Next estimated training target · {train.Skill} {train.Level} ({train.Xp:N0} XP) for {train.Quest}.");
        TitleText(Route, "Remaining trips");
        Text(Route, $"Modelled route: {plan.Trips.Length} trips, {plan.BankVisits} bank visits, about {plan.Minutes} minutes. " +
            $"Quest-by-quest: {baseline.Trips.Length} trips, {baseline.BankVisits} bank visits, about {baseline.Minutes} minutes.");
        Text(Route, "Estimates include modelled stops, travel between regions and bank stops. Check guide supplies and combat readiness before departing.");
        foreach (var item in plan.Trips) AddTrip(Route, item, interactive: false);
        UpdateQuestList();
    }

    private static bool SameStops(Trip a, Trip b) =>
        a.Objectives.Select(x => (x.Quest.Key, x.Index)).SequenceEqual(b.Objectives.Select(x => (x.Quest.Key, x.Index)));

    private static string Status<T>(string label, Dataset<T> dataset) where T : class =>
        label + " · " + dataset.Message + (dataset.Time is { } time ? $" · {time.ToLocalTime():g}" : "");

    private void AddTrip(StackPanel panel, Trip trip, bool interactive)
    {
        TitleText(panel, interactive ? "Next Trip · " + trip.Region : trip.Region);
        Text(panel, $"{trip.Why}  About {trip.Minutes} min · {trip.FreeSlots} modelled free slots at tightest point");
        foreach (var objective in trip.Objectives)
        {
            Text(panel, objective.Quest.Name + " · " + objective.Stop.Objective);
            if (interactive)
            {
                Link(panel, objective.Quest);
                if (!objective.Final)
                {
                    var button = new Button { Content = "Mark this stop done", HorizontalAlignment = HorizontalAlignment.Left };
                    button.Click += (_, _) => SaveCheckpoint(objective.Quest, objective.Index + 1);
                    panel.Children.Add(button);
                }
                else Text(panel, "Finish in RuneLite and refresh the export to record quest completion.");
            }
        }
        foreach (var lamp in trip.Lamps ?? [])
            Text(panel, $"Suggested lamp use · {lamp.Skill} +{lamp.Xp:N0} XP after completion");
        foreach (var supply in trip.Supplies)
            Text(panel, $"{supply.Action} · {(supply.Quantity > 0 ? supply.Quantity + " × " : "")}{supply.Item}");
    }

    private void SaveCheckpoint(Quest q, int boundary)
    {
        var checkpoints = new Dictionary<string, int>(prefs.Checkpoints ?? []);
        checkpoints[Planner.CheckpointKey(q)] = boundary;
        if (boundary < 0) checkpoints.Remove(Planner.CheckpointKey(q));
        pinned = null;
        Persist(prefs with { Checkpoints = checkpoints });
    }

    private void FilterChanged(object sender, TextChangedEventArgs e) => UpdateQuestList();
    private void UpdateQuestList()
    {
        if (catalogue == null || Filter == null || QuestList == null) return;
        var pending = plan?.Unresolved.ToDictionary(q => q.Quest.Key) ?? [];
        QuestList.Items.Clear();
        foreach (var q in catalogue.Entries.Where(q => q.Name.Contains(Filter.Text, StringComparison.OrdinalIgnoreCase))
            .OrderBy(q => q.Name, StringComparer.OrdinalIgnoreCase))
        {
            var stack = new StackPanel { Margin = new Thickness(4) };
            var reason = Planner.State(q, snapshot?.Quests.Data ?? []) == QuestState.FINISHED
                ? "Complete" : prefs.ConfirmedComplete?.Contains(Planner.CheckpointKey(q), StringComparer.Ordinal) == true
                ? "Complete · confirmed manually" : pending.GetValueOrDefault(q.Key)?.Reason ?? "In the route";
            Text(stack, q.Name + " · " + reason);
            QuestList.Items.Add(new ListBoxItem { Content = stack, Tag = q });
        }
    }

    private void QuestSelected(object sender, SelectionChangedEventArgs e)
    {
        if (QuestList.SelectedItem is not ListBoxItem { Tag: Quest q, Content: StackPanel stack } || stack.Children.Count > 1) return;
        Link(stack, q);
        var key = Planner.CheckpointKey(q);
        bool manual = prefs.ConfirmedComplete?.Contains(key, StringComparer.Ordinal) == true;
        if (manual || Planner.State(q, snapshot?.Quests.Data ?? []) != QuestState.FINISHED)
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
        if (q.Route is not { } route || route.Stops.Length < 2) return;
        var options = new ComboBox { Margin = new Thickness(0, 4, 0, 4) };
        System.Windows.Automation.AutomationProperties.SetName(options, "Last completed stop");
        options.Items.Add("No stops completed");
        foreach (var stop in route.Stops.Take(route.Stops.Length - 1)) options.Items.Add("After " + stop.Region + " · " + stop.Key);
        options.SelectedIndex = Math.Clamp(prefs.Checkpoints?.GetValueOrDefault(Planner.CheckpointKey(q), -1) ?? -1,
            -1, options.Items.Count - 1);
        var save = new Button { Content = "Save checkpoint", HorizontalAlignment = HorizontalAlignment.Left };
        save.Click += (_, _) => { if (options.SelectedIndex >= 0) SaveCheckpoint(q, options.SelectedIndex); };
        var revert = new Button { Content = "Revert checkpoint", HorizontalAlignment = HorizontalAlignment.Left };
        revert.Click += (_, _) => SaveCheckpoint(q, -1);
        stack.Children.Add(options);
        stack.Children.Add(save);
        stack.Children.Add(revert);
    }

    private void Link(StackPanel panel, Quest quest)
    {
        var button = new Button { Content = "Open Wiki guide", HorizontalAlignment = HorizontalAlignment.Left };
        button.Click += (_, _) =>
        {
            if (smoke) return;
            try { Process.Start(new ProcessStartInfo(quest.Guide) { UseShellExecute = true }); }
            catch (System.ComponentModel.Win32Exception) { MessageBox.Show(this, quest.Guide, "Wiki guide"); }
        };
        panel.Children.Add(button);
        if (quest.Revision > 0) Text(panel, $"OSRS Wiki · source revision {quest.Revision}");
    }

    private static void TitleText(StackPanel panel, string value) =>
        panel.Children.Add(new TextBlock { Text = value, FontSize = 24, FontWeight = FontWeights.SemiBold,
            Margin = new Thickness(0, 9, 0, 7) });
    private static void Text(StackPanel panel, string value) =>
        panel.Children.Add(new TextBlock { Text = value, Margin = new Thickness(0, 2, 0, 4) });
}
