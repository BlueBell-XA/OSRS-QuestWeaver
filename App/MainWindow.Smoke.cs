using System.IO;
using System.Diagnostics;
using System.Net;
using System.Net.Http;
using System.Runtime.InteropServices;
using System.Text.Json;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Interop;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Threading;

namespace QuestWeaver.Desktop;

public partial class MainWindow
{
    private static readonly nint PerMonitorV2 = new(-4);

    private static IEnumerable<T> FindContent<T>(DependencyObject parent)
    {
        foreach (var child in LogicalTreeHelper.GetChildren(parent).OfType<DependencyObject>())
        {
            if (child is T match) yield return match;
            foreach (var descendant in FindContent<T>(child)) yield return descendant;
        }
    }

    [DllImport("user32.dll")]
    private static extern nint GetWindowDpiAwarenessContext(nint window);

    [DllImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static extern bool AreDpiAwarenessContextsEqual(nint context, nint expected);

    [DllImport("user32.dll")]
    private static extern uint GetDpiForWindow(nint window);

    [DllImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static extern bool SetWindowPos(nint window, nint insertAfter, int x, int y, int width, int height, uint flags);

    internal async Task<int> SmokeAsync(string root, bool preview)
    {
        try
        {
            using var process = Process.GetCurrentProcess();
            var modules = process.Modules.Cast<ProcessModule>().ToArray();
            var extraction = Environment.GetEnvironmentVariable("DOTNET_BUNDLE_EXTRACT_BASE_DIR") ??
                Path.Combine(Path.GetTempPath(), ".net");
            var prefix = Path.TrimEndingDirectorySeparator(Path.GetFullPath(extraction)) + Path.DirectorySeparatorChar;
            bool FromBundle(string path) => Path.GetFullPath(path).StartsWith(prefix, StringComparison.OrdinalIgnoreCase);
            if (RuntimeInformation.ProcessArchitecture != Architecture.X64) return 38;
            // CoreCLR can be linked into the app host. The WPF graphics library
            // must still come from the bundle's private native extraction.
            if (!modules.Any(m => m.ModuleName.Equals("wpfgfx_cor3.dll", StringComparison.OrdinalIgnoreCase) &&
                    FromBundle(m.FileName)) ||
                modules.Any(m => m.ModuleName.Equals("coreclr.dll", StringComparison.OrdinalIgnoreCase) &&
                    !FromBundle(m.FileName))) return 10;
            // Smoke verification deliberately inspects the result: an embedded
            // assembly reports an empty location because it was loaded from the EXE.
#pragma warning disable IL3000
            var managedLocations = new[] { typeof(object).Assembly.Location,
                typeof(Window).Assembly.Location, typeof(Planner).Assembly.Location };
#pragma warning restore IL3000
            if (managedLocations.Any(location => location.Length != 0 && !FromBundle(location))) return 39;
            var handle = new WindowInteropHelper(this).Handle;
            if (!AreDpiAwarenessContextsEqual(GetWindowDpiAwarenessContext(handle), PerMonitorV2)) return 34;
            int? nativePreviewDpi = null;
            if (preview && Environment.GetEnvironmentVariable("QUESTWEAVER_SMOKE_MONITOR") is { Length: > 0 } monitor)
            {
                var parts = monitor.Split(',');
                if (parts.Length != 3 || !int.TryParse(parts[0], out int x) ||
                    !int.TryParse(parts[1], out int y) || !int.TryParse(parts[2], out int expectedDpi)) return 41;
                // The coordinates are in physical desktop pixels. Move only this
                // smoke window and leave the host's scaling and focus alone.
                const uint noSize = 0x0001, noZOrder = 0x0004, noActivate = 0x0010;
                if (!SetWindowPos(handle, 0, x, y, 0, 0, noSize | noZOrder | noActivate)) return 41;
                await Dispatcher.Yield(DispatcherPriority.ApplicationIdle);
                if (GetDpiForWindow(handle) != expectedDpi || !AtPreviewDpi(expectedDpi)) return 42;
                nativePreviewDpi = expectedDpi;
            }
            if (preview)
                File.WriteAllText(Path.Combine(Environment.CurrentDirectory, "questweaver-native-dpi.txt"),
                    GetDpiForWindow(handle).ToString(System.Globalization.CultureInfo.InvariantCulture));
            await ScanFolders(interactive: true);
            if (Tabs.SelectedItem != SetupTab || ConnectCharacter.IsEnabled ||
                !DiscoveryMessage.Text.Contains("No exports found", StringComparison.Ordinal)) return 11;
            if (!Equals(CharacterExportPlugin.Content, "Character Export · required") ||
                !Equals(QuestHelperPlugin.Content, "Quest Helper · optional in-game guidance")) return 55;
            Width = 640;
            Height = 480;
            UpdateLayout();
            var onboardingDemo = FindContent<Button>(OnboardingCard).Single(b => Equals(b.Content, "Try _demo"));
            if (setupStage != SetupStage.Plugins || SetupPanels.Visibility != Visibility.Collapsed || !onboardingDemo.IsVisible)
                return 70;
            if (preview) SavePreview("onboarding-compact", nativePreviewDpi ?? 96);
            OnboardingNext.RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (setupStage != SetupStage.Sync || SyncStep.Visibility != Visibility.Visible || !onboardingDemo.IsVisible) return 71;
            OnboardingNext.RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (setupStage != SetupStage.Connect || SetupPanels.Visibility != Visibility.Visible || !onboardingDemo.IsVisible)
                return 72;
            await UseDiscoveryLocation(Path.Combine(root, "missing"));
            await ScanFolders();
            if (!MissingCharacterHelp.IsExpanded ||
                !LocationMessage.Text.Contains("could not be opened", StringComparison.Ordinal)) return 56;
            MissingCharacterHelp.IsExpanded = false;
            if (preview)
            {
                Width = 720;
                Height = 620;
                SavePreview("setup", 144);
            }
            StartDemo();
            if (!RenderedDemo || plan?.Trips.FirstOrDefault()?.Objectives.Length == 0) return 12;
            var singleStop = new StackPanel();
            const string stillAvailable = "Your saved next stop is still available.";
            AddTrip(singleStop, plan!.Trips[0] with
            {
                Objectives = [plan.Trips[0].Objectives[0]], Why = stillAvailable, LampRecommendations = []
            }, interactive: true);
            if (singleStop.Children.Count < 2 || singleStop.Children[1] is not DockPanel reason ||
                !FindContent<TextBlock>(reason).Any(text => text.Text == stillAvailable))
                return 82;
            var charterCard = new StackPanel();
            AddTrip(charterCard, plan!.Trips[0] with
            {
                Journey = new("Charter out of Port Tyras.", 5, 3200, PrepareAfterArrival: true),
                Supplies = [new("Keep for fare", "Coins", 3200), new("Withdraw", "Knife", 1)],
                BankVisit = true
            }, interactive: true);
            var departureText = FindContent<TextBlock>(charterCard).Select(t => t.Text).ToArray();
            var fareLine = Array.IndexOf(departureText, "Keep for fare · 3200 × Coins");
            var prepHeading = Array.IndexOf(departureText, "Pack after you leave Port Tyras");
            if (fareLine < 0 || prepHeading <= fareLine ||
                Array.IndexOf(departureText, "Withdraw 1 × Knife") <= prepHeading) return 67;
            if (plan is not { NextTraining: { } demoTraining, NextGuide: { TrainingXpSaved: > 0 } demoGuide } ||
                !FindContent<TextBlock>(Next).Any(t => t.Text ==
                    $"{plan.GuideRewards.Sum(source => source.TrainingXpSaved):N0} {demoTraining.Skill} XP covered · {demoTraining.Quest}") ||
                FindContent<Button>(Next).SingleOrDefault(b => Equals(b.Content, "View " + demoGuide.Quest.Name)) is not { } guideButton)
                return 46;
            QuestStatus.SelectedIndex = (int)QuestLogScope.Complete;
            guideButton.RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (Tabs.SelectedItem != QuestLogTab ||
                QuestStatus.SelectedIndex != (int)QuestLogScope.All ||
                QuestList.SelectedItem is not ListBoxItem { Tag: Quest chosenDemoGuide } ||
                chosenDemoGuide.Key != demoGuide.Quest.Key) return 47;
            if (routeTrips is not { } demoTrips ||
                demoTrips.Items.OfType<ListBoxItem>().FirstOrDefault(row => row.Tag is Trip t &&
                    t.Region != "Goblin Village" && t.Objectives.Any(o => o.Stop.Region == "Goblin Village")) is not { } walkTrip)
                return 48;
            demoTrips.SelectedItem = walkTrip;
            if (!FindContent<TextBlock>(routeDetail!).Any(t => t.Text == "Then walk to Goblin Village.")) return 48;
            var rewardTrip = demoTrips.Items.OfType<ListBoxItem>().FirstOrDefault(row => row.Tag is Trip t &&
                t.LampRecommendations.Any(recommendation => recommendation.RemainingXp > 0));
            if (rewardTrip?.Tag is not Trip rewardRoute) return 77;
            demoTrips.SelectedItem = rewardTrip;
            var impact = rewardRoute.LampRecommendations.Last();
            var rewardText = FindContent<TextBlock>(routeDetail!).Select(text => text.Text).ToArray();
            if (!rewardText.Any(text => text.StartsWith($"{impact.Award.Skill} · ", StringComparison.Ordinal)) ||
                !rewardText.Contains($"{impact.TargetQuest} · {impact.Award.Skill} {impact.RequiredLevel} · " +
                    (impact.RemainingXp == 0 ? "covered" : $"{impact.RemainingXp:N0} XP gap at this point"))) return 78;
            demoTrips.SelectedIndex = 0;
            var unresolvedButton = Route.Children.OfType<Button>()
                .Single(b => Equals(b.Content, "View quests that need attention"));
            unresolvedButton.RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            var unresolvedKeys = plan!.Unresolved.Select(p => p.Quest.Key).ToHashSet();
            if (Tabs.SelectedItem != QuestLogTab || QuestStatus.SelectedIndex != (int)QuestLogScope.NeedsAttention ||
                QuestList.Items.Count != unresolvedKeys.Count || QuestList.Items.OfType<ListBoxItem>()
                    .Any(row => row.Tag is not Quest quest || !unresolvedKeys.Contains(quest.Key))) return 73;
            Filter.Text = "mournings end part i";
            if (QuestList.Items.OfType<ListBoxItem>().FirstOrDefault()?.Tag is not Quest { Name: "Mourning's End Part I" })
                return 74;
            Filter.Text = "this name does not match any quest";
            if (QuestList.Items.Count != 0 || QuestFilterStatus.Visibility != Visibility.Visible) return 75;
            var lostCity = catalogue!.Entries.Single(q => q.Name == "Lost City");
            ShowQuest(lostCity);
            if (QuestList.SelectedItem is not ListBoxItem || questDetail is not { } lostCityDetails ||
                !lostCityDetails.Children.OfType<TextBlock>().Any(t => t.Text.Contains("The island of Entrana", StringComparison.Ordinal)) ||
                !lostCityDetails.Children.OfType<TextBlock>().Any(t => t.Text == "Listed unlocks · Access to Zanaris") ||
                QuestFilterStatus.Visibility != Visibility.Collapsed) return 76;

            foreach (var (size, dpi) in new[] { (new Size(640, 480), 144), (new Size(1280, 800), 96) })
            {
                Width = size.Width;
                Height = size.Height;
                Tabs.SelectedIndex = 0;
                UpdateLayout();
                if (nativePreviewDpi is int expected && !AtPreviewDpi(expected)) return 42;
                if (!Next.IsVisible || Next.ActualWidth <= 0) return 13;
                PreviewTab("next-trip");

                Tabs.SelectedItem = RouteTab;
                UpdateLayout();
                if (!Route.IsVisible || RouteViewport.ViewportHeight < 80 || Route.ActualWidth <= 0 ||
                    Route.Children.OfType<Expander>().Single().IsExpanded) return 35;
                PreviewTab("route");

                Tabs.SelectedItem = QuestLogTab;
                Filter.Text = "Priest in Peril";
                ShowQuest(catalogue!.Entries.Single(q => q.Name == "Priest in Peril"));
                UpdateLayout();
                if (!Filter.IsVisible || !QuestList.IsVisible || QuestList.ActualHeight < 80 ||
                    QuestList.SelectedItem is not ListBoxItem { IsVisible: true } ||
                    questDetail is not { } details ||
                    !details.Children.OfType<WrapPanel>().SelectMany(p => p.Children.OfType<Button>())
                        .Any(b => Equals(b.Content, "Open Wiki guide"))) return 36;
                PreviewTab("quest-log");

                Filter.Clear();
                Tabs.SelectedItem = SetupTab;
                UpdateLayout();
                if (!Folders.IsVisible || Folders.ActualWidth <= 0 || ConnectedExports.IsVisible) return 37;
                PreviewTab("setup");

                void PreviewTab(string tab)
                {
                    if (nativePreviewDpi is int nativeDpi) SavePreview($"native-{size.Width:0}-{tab}", nativeDpi);
                    else if (preview) SavePreview(tab, dpi);
                }
            }

            var exportRoot = Path.Combine(root, ".runelite", "character-exporter");
            var exports = Path.Combine(exportRoot, "Anonymous fixture");
            Tabs.SelectedItem = SetupTab;
            Directory.CreateDirectory(exports);
            var data = Demo.Create();
            var stamp = DateTimeOffset.UtcNow.AddMinutes(-2);
            const string sessionId = "smoke-initial";
            await Export("character", new { ExportedAt = stamp, SessionId = sessionId, Stats = data.Stats.Data });
            await Export("quests", new { ExportedAt = stamp, SessionId = sessionId, Quests = data.Quests.Data });
            await Export("bank", new { Kind = "bank", ExportedAt = stamp, SessionId = sessionId, Items = data.Bank.Data });
            await Export("inventory", new { Kind = "inventory", ExportedAt = stamp, SessionId = sessionId, Items = data.Inventory.Data });
            await Export("equipment", new { Kind = "equipment", ExportedAt = stamp, SessionId = sessionId, Items = data.Equipment.Data });
            for (var i = 0; i < 50 && Folders.Items.Count == 0; i++) await Task.Delay(100);
            if (Folders.Items.Count != 1 || folder != null || !ConnectCharacter.IsEnabled) return 20;
            var emptyLocation = Directory.CreateDirectory(Path.Combine(root, "No exports here")).FullName;
            await UseDiscoveryLocation(emptyLocation);
            await ScanFolders();
            if (folder != null || Folders.Items.Count != 1 ||
                !LocationMessage.Text.Contains("No Character Export files were found in this folder", StringComparison.Ordinal)) return 57;
            await UseDiscoveryLocation(exports);
            if (folder != null || Folders.SelectedItem is not FolderChoice picked || picked.Path != exports ||
                !LocationMessage.Text.Contains("Found a character here", StringComparison.Ordinal)) return 58;
            MissingCharacterHelp.IsExpanded = false;
            ShowSetupStage(SetupStage.Connect);
            UpdateLayout();
            Folders.IsDropDownOpen = true;
            UpdateLayout();
            if (Folders.Template.FindName("PART_Popup", Folders) is not System.Windows.Controls.Primitives.Popup { IsOpen: true })
                return 79;
            Folders.IsDropDownOpen = false;
            await ConnectSelected();
            if (setupStage != SetupStage.Settings || Tabs.SelectedIndex != 0 || !RenderedDemo ||
                snapshot?.Bank.Message != "Ready" || ConnectedFolderPath.Text != exports) return 14;
            if (preview) SavePreview("connected-next-trip", 96);
            RefreshWhenFreshnessChanges(stamp.AddHours(13));
            if (displayedFreshness is not { Bank: false } ||
                !Datasets.Text.Contains("Bank (bank.json) · Out of date", StringComparison.Ordinal) ||
                !Datasets.Text.Contains("Open the bank in RuneLite", StringComparison.Ordinal) ||
                !Summary.Text.Contains("Open the bank in RuneLite", StringComparison.Ordinal)) return 24;
            RefreshWhenFreshnessChanges(DateTimeOffset.UtcNow);
            if (displayedFreshness is not { Bank: true }) return 25;
            var firstPlan = plan;
            var firstTripContent = Next.Children[0];
            var oldStatus = Datasets.Text;
            var inventoryRefresh = DateTimeOffset.UtcNow;
            await Export("inventory", new { Kind = "inventory", ExportedAt = inventoryRefresh, SessionId = sessionId, Items = data.Inventory.Data });
            for (var i = 0; i < 50 && snapshot?.Inventory.Time != inventoryRefresh; i++) await Task.Delay(100);
            if (snapshot?.Inventory.Time != inventoryRefresh || !ReferenceEquals(plan, firstPlan) ||
                !ReferenceEquals(Next.Children[0], firstTripContent) || Datasets.Text == oldStatus) return 59;
            if (preview)
            {
                Tabs.SelectedItem = SetupTab;
                Width = 640;
                Height = 480;
                SavePreview("connected-setup", 144);
                Tabs.SelectedIndex = 0;
            }
            var clue = catalogue!.Entries.Single(q => q.Name == "X Marks the Spot");
            SaveCheckpoint(clue, 1);
            if (!HasCheckpoint()) return 15;
            ShowQuest(clue);

            // Exercise the file watcher through the same on-disk writer the plugin uses.
            var updated = data.Quests.Data!.Select(q => q.Name switch
            {
                "Cook's Assistant" => q with { State = QuestState.FINISHED },
                "X Marks the Spot" => q with { State = QuestState.IN_PROGRESS },
                _ => q
            }).ToArray();
            await Export("quests", new { ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Quests = updated });
            for (var i = 0; i < 50 && plan?.Finished == 0; i++) await Task.Delay(100);
            if (plan?.Finished != 1 || !HasCheckpoint() ||
                plan.Trips.SelectMany(t => t.Objectives).Any(o => o.Quest.Name == "Cook's Assistant")) return 16;
            if (QuestList.SelectedItem is not ListBoxItem { Tag: Quest detail } ||
                Planner.CheckpointKey(detail) != Planner.CheckpointKey(clue)) return 23;
            if (HasWoolWithdrawal()) return 26;
            var stockedBank = data.Bank.Data!.Append(new Item(3, 1759, 20, "Ball of wool")).ToArray();
            await Export("bank", new { Kind = "bank", ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Items = stockedBank });
            for (var i = 0; i < 50 && !HasWoolWithdrawal(); i++) await Task.Delay(100);
            if (!HasCheckpoint() || !HasWoolWithdrawal()) return 27;

            // Leave broken files on disk long enough for all read attempts to
            // finish, then repair them through the same watched path.
            await File.WriteAllTextAsync(Path.Combine(exports, "quests.json"), "{");
            await File.WriteAllTextAsync(Path.Combine(exports, "bank.json"), "{");
            for (var i = 0; i < 50 && (snapshot?.Quests.Message == "Ready" || snapshot?.Bank.Message == "Ready"); i++)
                await Task.Delay(100);
            if (plan?.Finished != 1 || !HasCheckpoint() || HasWoolWithdrawal() ||
                snapshot?.Bank.Data?.Any(item => item.Name == "Ball of wool") != true ||
                !Datasets.Text.Contains("Quests (quests.json) · Unreadable · using last good export", StringComparison.Ordinal) ||
                !Datasets.Text.Contains("Bank (bank.json) · Unreadable · using last good export", StringComparison.Ordinal) ||
                !Datasets.Text.Contains("Sync Available", StringComparison.Ordinal) ||
                !Summary.Text.Contains("Using last good progress", StringComparison.Ordinal)) return 51;
            await Export("quests", new { ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Quests = updated });
            await Export("bank", new { Kind = "bank", ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Items = stockedBank });
            for (var i = 0; i < 50 && (snapshot?.Quests.Message != "Ready" || !HasWoolWithdrawal()); i++) await Task.Delay(100);
            if (snapshot?.Quests.Message != "Ready" || !HasCheckpoint() || !HasWoolWithdrawal() ||
                !Summary.Text.Contains("Exports loaded", StringComparison.Ordinal)) return 52;

            // A second login inside the same RuneLite process reuses its export session ID.
            var relogAt = DateTimeOffset.UtcNow;
            await Export("quests", new { ExportedAt = relogAt, SessionId = sessionId,
                Reason = "game_state_changed", Quests = updated });
            await Export("character", new { ExportedAt = relogAt, SessionId = sessionId,
                Reason = "initial_game_tick", Stats = data.Stats.Data });
            for (var i = 0; i < 50 && HasWoolWithdrawal(); i++) await Task.Delay(100);
            if (!HasCheckpoint() || HasWoolWithdrawal() ||
                !Datasets.Text.Contains("Bank (bank.json) · Before latest RuneLite login", StringComparison.Ordinal)) return 80;
            await Export("bank", new { Kind = "bank", ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId,
                Reason = "item_container_changed", Items = stockedBank });
            for (var i = 0; i < 50 && !HasWoolWithdrawal(); i++) await Task.Delay(100);
            if (!HasCheckpoint() || !HasWoolWithdrawal()) return 81;

            var datasets = new[] { "character", "quests", "bank", "inventory", "equipment" };
            var retired = Path.Combine(root, "Displaced anonymous fixture");
            var selectedBeforeReplacement = reader;
            var originalWatcher = watcher;
            Directory.Move(exports, retired);
            for (var i = 0; i < 50 && snapshot?.Quests.Message == "Ready"; i++) await Task.Delay(100);
            if (snapshot?.Quests.Message != "Missing · using last good export" ||
                plan?.Finished != 1 || !HasCheckpoint() || HasWoolWithdrawal() || watcher != null ||
                !Datasets.Text.Contains("will retry watching this folder", StringComparison.Ordinal)) return 60;
            var replacement = Directory.CreateDirectory(Path.Combine(root, "Replacement anonymous fixture")).FullName;
            foreach (var file in datasets)
                File.Copy(Path.Combine(retired, file + ".json"), Path.Combine(replacement, file + ".json"));
            Directory.Move(replacement, exports);
            for (var i = 0; i < 50 && !HasWoolWithdrawal(); i++) await Task.Delay(100);
            if (!HasWoolWithdrawal() || !HasCheckpoint() || folder != exports || reader != selectedBeforeReplacement ||
                watcher == null || watcher == originalWatcher) return 61;

            // Miss a write deliberately by detaching both watchers. The periodic
            // reconciliation should see the new export and reattach the watchers.
            StopWatchingExports();
            var missedInventoryWrite = DateTimeOffset.UtcNow;
            await Export("inventory", new
                { Kind = "inventory", ExportedAt = missedInventoryWrite, SessionId = sessionId, Items = data.Inventory.Data });
            var normalInterval = freshnessTimer.Interval;
            freshnessTimer.Interval = TimeSpan.FromMilliseconds(150);
            try
            {
                for (var i = 0; i < 50 && snapshot?.Inventory.Time != missedInventoryWrite; i++) await Task.Delay(100);
                if (snapshot?.Inventory.Time != missedInventoryWrite || watcher == null ||
                    directoryWatcher == null || !HasCheckpoint()) return 62;
            }
            finally { freshnessTimer.Interval = normalInterval; }

            var alternate = Path.Combine(exportRoot, "Second anonymous fixture");
            Directory.CreateDirectory(alternate);
            foreach (var file in datasets)
                File.Copy(Path.Combine(exports, file + ".json"), Path.Combine(alternate, file + ".json"));
            var originalPreferences = PrefFile()!;
            Tabs.SelectedItem = SetupTab;
            await ScanFolders(interactive: true);
            if (Folders.Items.Count != 2 || folder != exports || ((FolderChoice?)Folders.SelectedItem)?.Path != exports)
                return 21;
            Folders.SelectedItem = Folders.Items.Cast<FolderChoice>().Single(c => c.Path == alternate);
            await ConnectSelected();
            var alternatePreferences = PrefFile()!;
            if (alternatePreferences == originalPreferences || HasCheckpoint() ||
                prefs.Checkpoints?.ContainsKey(Planner.CheckpointKey(clue)) == true) return 18;
            Folders.SelectedItem = Folders.Items.Cast<FolderChoice>().Single(c => c.Path == exports);
            await ConnectSelected();
            if (!HasCheckpoint() || prefs.CurrentTrip is not { Stops.Length: > 0 } savedTrip) return 19;
            var reopened = new MainWindow(smoke: true, smokeStorage: root);
            try
            {
                await reopened.ScanFolders(interactive: true);
                if (reopened.folder != null || reopened.plan != null || reopened.Tabs.SelectedItem != reopened.SetupTab ||
                    reopened.Folders.Items.Count != 2 || (reopened.Folders.SelectedItem as FolderChoice)?.Path != exports)
                    return 29;
                await reopened.ConnectSelected();
                if (reopened.prefs.CurrentTrip is not { } resumed || !resumed.Stops.SequenceEqual(savedTrip.Stops) ||
                    reopened.plan?.Trips.SelectMany(t => t.Objectives)
                        .FirstOrDefault(o => o.Quest.Key == clue.Key)?.Index != 1) return 30;
            }
            finally { reopened.Close(); }
            var fightArena = catalogue!.Entries.Single(q => q.Name == "Fight Arena");
            await File.WriteAllTextAsync(Path.Combine(alternate, "quests.json"), JsonSerializer.Serialize(new
            {
                ExportedAt = DateTimeOffset.UtcNow,
                SessionId = sessionId,
                Quests = new[] { new Progress(fightArena.RuneLiteId!.Value, fightArena.Name, QuestState.IN_PROGRESS) }
            }, ExportReader.Json));
            Folders.SelectedItem = Folders.Items.Cast<FolderChoice>().Single(c => c.Path == alternate);
            await ConnectSelected();
            if (plan?.Trips.Length != 0 || !Next.Children.OfType<TextBlock>()
                .Any(text => text.Text == "Guide handoff · Fight Arena")) return 22;
            var viewGuide = Next.Children.OfType<Button>().Single(b => Equals(b.Content, "View in Quest Log"));
            viewGuide.RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (QuestList.SelectedItem is not ListBoxItem { Tag: Quest selectedGuide } ||
                Planner.CheckpointKey(selectedGuide) != Planner.CheckpointKey(fightArena) ||
                questDetail is not { } fightDetail ||
                !FindContent<TextBlock>(fightDetail).Any(text => text.Text == "Start area · South Ardougne")) return 28;
            var sheepHerder = catalogue!.Entries.Single(q => q.Name == "Sheep Herder");
            await File.WriteAllTextAsync(Path.Combine(alternate, "quests.json"), JsonSerializer.Serialize(new
            {
                ExportedAt = DateTimeOffset.UtcNow,
                SessionId = sessionId,
                Quests = new[] { new Progress(sheepHerder.RuneLiteId!.Value, sheepHerder.Name, QuestState.IN_PROGRESS) }
            }, ExportReader.Json));
            Tabs.SelectedIndex = 0;
            for (var i = 0; i < 50 && plan?.NextGuide?.Quest.Name != sheepHerder.Name; i++) await Task.Delay(100);
            if (plan is not { Trips.Length: 0, NextGuide: { HasParsedRequirements: false, TrainingXpSaved: 0 } } ||
                !Next.Children.OfType<TextBlock>().Any(t => t.Text == "Guide handoff · Sheep Herder") ||
                !FindContent<TextBlock>(Next).Any(t => t.Text.Contains("where to resume", StringComparison.Ordinal))) return 53;
            var resumeGuide = Next.Children.OfType<Button>().Single(b => Equals(b.Content, "View in Quest Log"));
            resumeGuide.RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (QuestList.SelectedItem is not ListBoxItem { Tag: Quest selectedResumeGuide } ||
                Planner.CheckpointKey(selectedResumeGuide) != Planner.CheckpointKey(sheepHerder)) return 54;

            var deathPlateau = catalogue!.Entries.Single(q => q.Name == "Death Plateau");
            var trollStronghold = catalogue.Entries.Single(q => q.Name == "Troll Stronghold");
            var romeo = catalogue.Entries.Single(q => q.Name == "Romeo & Juliet");
            var lampStats = new Dictionary<string, Stat>(data.Stats.Data!)
                { ["Agility"] = new(Experience.Level(Experience.At(15) - 800),
                    Experience.Level(Experience.At(15) - 800), Experience.At(15) - 800) };
            await File.WriteAllTextAsync(Path.Combine(alternate, "character.json"), JsonSerializer.Serialize(new
            {
                ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Stats = lampStats
            }, ExportReader.Json));
            await File.WriteAllTextAsync(Path.Combine(alternate, "quests.json"), JsonSerializer.Serialize(new
            {
                ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Quests = new[]
                {
                    new Progress(clue.RuneLiteId!.Value, clue.Name, QuestState.FINISHED),
                    new Progress(romeo.RuneLiteId!.Value, romeo.Name, QuestState.FINISHED),
                    new Progress(deathPlateau.RuneLiteId!.Value, deathPlateau.Name, QuestState.FINISHED),
                    new Progress(trollStronghold.RuneLiteId!.Value, trollStronghold.Name, QuestState.NOT_STARTED)
                }
            }, ExportReader.Json));
            await File.WriteAllTextAsync(Path.Combine(alternate, "inventory.json"), JsonSerializer.Serialize(new
            {
                Kind = "inventory", ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId,
                Items = new[] { new Item(0, 23072, 1, "Antique lamp"), new Item(1, 34754, 1, "Antique lamp") }
            }, ExportReader.Json));
            Tabs.SelectedIndex = 0;
            for (var i = 0; i < 50 && plan?.HeldLamps.Length != 2; i++) await Task.Delay(100);
            if (plan?.HeldLamps is not [{ Xp: 500 }, { Xp: 300 }] ||
                !Next.Children.OfType<TextBlock>().Any(t => t.Text == "Use carried lamps before training") ||
                !FindContent<TextBlock>(Next).Any(t => t.Text == "800 Agility XP covered · Troll Stronghold")) return 60;
            lampStats["Agility"] = new(15, 15, Experience.At(15));
            await File.WriteAllTextAsync(Path.Combine(alternate, "character.json"), JsonSerializer.Serialize(new
            {
                ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Stats = lampStats
            }, ExportReader.Json));
            await File.WriteAllTextAsync(Path.Combine(alternate, "inventory.json"), JsonSerializer.Serialize(new
            {
                Kind = "inventory", ExportedAt = DateTimeOffset.UtcNow, SessionId = sessionId, Items = Array.Empty<Item>()
            }, ExportReader.Json));
            for (var i = 0; i < 50 && !RenderedDemo; i++) await Task.Delay(100);
            if (!RenderedDemo || plan?.NextHeldLamp != null ||
                plan?.Trips[0].Objectives[0].Quest.Key != trollStronghold.Key) return 61;

            var priest = catalogue!.Entries.Single(q => q.Name == "Priest in Peril");
            await File.WriteAllTextAsync(Path.Combine(alternate, "quests.json"), JsonSerializer.Serialize(new
            {
                ExportedAt = DateTimeOffset.UtcNow,
                SessionId = sessionId,
                Quests = new[] { new Progress(priest.RuneLiteId!.Value, priest.Name, QuestState.IN_PROGRESS) }
            }, ExportReader.Json));
            Tabs.SelectedIndex = 0;
            for (var i = 0; i < 50 && ResumeCheckpointButton() == null; i++) await Task.Delay(100);
            if (ResumeCheckpointButton() is not { } chooseCheckpoint || !Next.Children.OfType<TextBlock>()
                .Any(text => text.Text == "Resume Priest in Peril")) return 40;
            chooseCheckpoint.RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (Tabs.SelectedItem != QuestLogTab ||
                QuestList.SelectedItem is not ListBoxItem { Tag: Quest selectedPriest } ||
                questDetail is not { } priestDetail || selectedPriest.Key != priest.Key) return 31;
            priestDetail.Children.OfType<ComboBox>().Single().SelectedIndex = priest.Route!.DeliveryStart!.Value;
            priestDetail.Children.OfType<StackPanel>().Single().Children.OfType<TextBox>().Single().Text = "33";
            var editRefresh = DateTimeOffset.UtcNow;
            await File.WriteAllTextAsync(Path.Combine(alternate, "inventory.json"), JsonSerializer.Serialize(new
            {
                Kind = "inventory", ExportedAt = editRefresh, SessionId = sessionId,
                Items = new[] { new Item(0, 995, 1, "Coins") }
            }, ExportReader.Json));
            for (var i = 0; i < 50 && snapshot?.Inventory.Time != editRefresh; i++) await Task.Delay(100);
            if (snapshot?.Inventory.Time != editRefresh || prefs.Checkpoint(priest).Boundary != -1 ||
                QuestList.SelectedItem is not ListBoxItem { Tag: Quest refreshedPriest } ||
                questDetail is not { } refreshedDetail || refreshedPriest.Key != priest.Key ||
                ReferenceEquals(priestDetail, refreshedDetail) ||
                refreshedDetail.Children.OfType<ComboBox>().Single().SelectedIndex != priest.Route.DeliveryStart ||
                refreshedDetail.Children.OfType<StackPanel>().Single().Children.OfType<TextBox>().Single().Text != "33")
                return 43;
            refreshedDetail.Children.OfType<Button>().Single(b => Equals(b.Content, "Save checkpoint"))
                .RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (prefs.Checkpoint(priest).Delivered != 17 || plan?.Trips.First().Objectives.Single().Stop.DeliveredAfter != 37)
                return 32;
            FindContent<Button>(Next).Single(b => Equals(b.Content, "Mark step complete"))
                .RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
            if (prefs.Checkpoint(priest).Delivered != 37 || plan?.Trips.First().Objectives.Single().Stop.DeliveredAfter != 50)
                return 33;
            BotanicalPie.IsChecked = true;
            AxemanFolly.IsChecked = true;
            MushroomPie.IsChecked = true;
            TrainingRates.Text = "Agility=25000, Runecrafting=45000";
            SavePreferences(BotanicalPie, new RoutedEventArgs());
            string[] boostPreferences = ["Boost Herblore +4", "Boost Woodcutting +1", "Boost Crafting +4"];
            var savedBoosts = ReadPrefs().Unlocks ?? [];
            if (!boostPreferences.All(savedBoosts.Contains)) return 49;
            ShowPrefs();
            if (BotanicalPie.IsChecked != true || AxemanFolly.IsChecked != true || MushroomPie.IsChecked != true)
                return 49;
            if (ReadPrefs().TrainingXpPerHour("Agility") != 25000 ||
                ReadPrefs().TrainingXpPerHour("Runecraft") != 45000 ||
                TrainingRates.Text != "Agility=25000, Runecraft=45000") return 83;
            TrainingRates.Text = "Agility=0";
            SavePreferences(TrainingRates, new RoutedEventArgs());
            if (!SetupMessage.Text.Contains("training rates", StringComparison.Ordinal) ||
                ReadPrefs().TrainingXpPerHour("Agility") != 25000) return 83;
            TrainingRates.Clear();
            BotanicalPie.IsChecked = false;
            AxemanFolly.IsChecked = false;
            MushroomPie.IsChecked = false;
            SavePreferences(BotanicalPie, new RoutedEventArgs());
            var clearedBoosts = ReadPrefs().Unlocks ?? [];
            if (boostPreferences.Any(clearedBoosts.Contains) ||
                ReadPrefs().TrainingXpPerHour("Agility") != Preferences.DefaultTrainingXpPerHour) return 50;
            if (!await SmokeWikiFallbackAsync(root, corruptCache: false)) return 44;
            if (!await SmokeWikiFallbackAsync(root, corruptCache: true)) return 45;
            StopWatchingExports();
            freshnessTimer.Stop();
            debounce.Stop();
            foreach (var file in datasets)
            {
                File.Delete(Path.Combine(exports, file + ".json"));
                File.Delete(Path.Combine(alternate, file + ".json"));
                File.Delete(Path.Combine(retired, file + ".json"));
            }
            Directory.Delete(exports);
            Directory.Delete(alternate);
            Directory.Delete(retired);
            Directory.Delete(exportRoot);
            Directory.Delete(Path.GetDirectoryName(exportRoot)!);
            File.Delete(originalPreferences);
            File.Delete(alternatePreferences);
            File.Delete(Path.Combine(root, "last-connected.txt"));
            File.Delete(Path.Combine(root, "export-location.txt"));
            Directory.Delete(emptyLocation);
            Directory.Delete(root);
            return 0;

            Task Export<T>(string file, T payload) => File.WriteAllTextAsync(Path.Combine(exports, file + ".json"),
                JsonSerializer.Serialize(payload, ExportReader.Json));
            bool HasCheckpoint() => plan?.Trips.SelectMany(t => t.Objectives)
                .FirstOrDefault(o => o.Quest.Key == clue.Key)?.Index == 1;
            bool HasWoolWithdrawal() => plan?.Trips.Any(t =>
                t.Objectives.Any(o => o.Quest.Name == "Sheep Shearer") &&
                t.Supplies.Contains(new Line("Withdraw", "Ball of wool", 20))) == true;
            Button? ResumeCheckpointButton() =>
                Next.Children.OfType<Button>().SingleOrDefault(b => Equals(b.Content, "Choose checkpoint"));
            bool AtPreviewDpi(int dpi) => Math.Abs(VisualTreeHelper.GetDpi(this).PixelsPerInchX - dpi) < 0.1;
        }
        catch
        {
            return 17;
        }
    }

    private async Task<bool> SmokeWikiFallbackAsync(string root, bool corruptCache)
    {
        var cacheFolder = Path.Combine(root, "offline-wiki");
        Directory.CreateDirectory(cacheFolder);
        var cacheFile = Path.Combine(cacheFolder, "wiki.json");
        var shipped = Catalogue.Bundled();
        var offlineQuest = new Quest("wiki:900000001", "Offline smoke quest fixture", true, Revision: 900000001);
        var saved = shipped with
        {
            Entries = [.. shipped.Entries, offlineQuest],
            Refreshed = shipped.Refreshed!.Value.AddMinutes(1),
            FactsVersion = 0 // Force the production startup refresh with this newer cached index.
        };
        if (corruptCache)
        {
            var entry = saved.Entries.First(q => q.Facts != null);
            saved = saved with { Entries = saved.Entries.Select(q => q == entry
                ? q with { Facts = q.Facts! with { Prerequisites = null! } } : q).ToArray() };
        }
        var cacheContents = JsonSerializer.Serialize(saved, ExportReader.Json);
        await File.WriteAllTextAsync(cacheFile, cacheContents);
        using var request = new SmokeWikiRequest();
        using var client = new HttpClient(request);
        var offlineWindow = new MainWindow(smoke: true, smokeStorage: cacheFolder, smokeWikiClient: client)
            { Owner = this, ShowActivated = false, ShowInTaskbar = false };
        try
        {
            offlineWindow.Show();
            for (var i = 0; i < 50 && !request.Started; i++) await Task.Delay(100);
            if (!request.Started || offlineWindow.WikiRefresh.IsEnabled) return false;
            offlineWindow.StartDemo();
            if (!ExpectedCatalogue()) return false;
            if (corruptCache)
                request.Response.SetResult(new(HttpStatusCode.OK)
                {
                    Content = new StringContent("""{"parse":{"revid":1,"text":""}}""")
                });
            else request.Response.SetException(new HttpRequestException("Offline smoke fixture"));
            for (var i = 0; i < 50 && !offlineWindow.WikiRefresh.IsEnabled; i++) await Task.Delay(100);
            return offlineWindow.WikiRefresh.IsEnabled && ExpectedCatalogue() &&
                offlineWindow.SetupMessage.Text == "Wiki refresh failed. Continuing with the last available catalogue." &&
                await File.ReadAllTextAsync(cacheFile) == cacheContents;
        }
        finally
        {
            offlineWindow.Close();
            File.Delete(cacheFile);
            Directory.Delete(cacheFolder);
        }

        bool ExpectedCatalogue() => offlineWindow.RenderedDemo && offlineWindow.catalogue is { } index &&
            index.Entries.Any(q => q.Key == offlineQuest.Key) != corruptCache;
    }

    private sealed class SmokeWikiRequest : HttpMessageHandler
    {
        public bool Started { get; private set; }
        public TaskCompletionSource<HttpResponseMessage> Response { get; } =
            new(TaskCreationOptions.RunContinuationsAsynchronously);

        protected override Task<HttpResponseMessage> SendAsync(HttpRequestMessage request, CancellationToken token)
        {
            Started = true;
            return Response.Task.WaitAsync(token);
        }
    }

    private void SavePreview(string name, int dpi)
    {
        UpdateLayout();
        double scale = dpi / 96d;
        var bitmap = new RenderTargetBitmap((int)Math.Ceiling(ActualWidth * scale),
            (int)Math.Ceiling(ActualHeight * scale), dpi, dpi, PixelFormats.Pbgra32);
        bitmap.Render(this);
        var png = new PngBitmapEncoder();
        png.Frames.Add(BitmapFrame.Create(bitmap));
        using var file = File.Create(Path.Combine(Environment.CurrentDirectory, $"questweaver-{name}-{dpi}dpi.png"));
        png.Save(file);
    }
}
