using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Imaging;

namespace QuestWeaver.Desktop;

public partial class MainWindow
{
    private enum SetupStage { Plugins, Sync, Connect, Settings }

    private SetupStage setupStage;
    private bool compact;
    private StackPanel? questDetail;
    private Grid? nextTripColumns;
    private Grid? nextTripArt;
    private Grid? routeColumns;
    private ListBox? routeTrips;
    private StackPanel? routeDetail;

    private void ShowSetupStage(SetupStage stage)
    {
        setupStage = stage;
        bool settings = stage == SetupStage.Settings;
        bool connecting = stage == SetupStage.Connect;
        SetupTitle.Text = settings ? "Setup" : "Connect RuneLite";
        OnboardingLayout.Visibility = settings ? Visibility.Collapsed : Visibility.Visible;
        PluginStep.Visibility = stage == SetupStage.Plugins ? Visibility.Visible : Visibility.Collapsed;
        SyncStep.Visibility = stage == SetupStage.Sync ? Visibility.Visible : Visibility.Collapsed;
        ConnectStep.Visibility = connecting ? Visibility.Visible : Visibility.Collapsed;
        SetupPanels.Visibility = settings || connecting ? Visibility.Visible : Visibility.Collapsed;
        SetupPreferences.Visibility = settings ? Visibility.Visible : Visibility.Collapsed;
        Grid.SetColumnSpan(SetupConnection, connecting ? 2 : 1);
        OpenOnboardingButton.Visibility = SettingsDemo.Visibility = settings ? Visibility.Visible : Visibility.Collapsed;
        OnboardingBack.Visibility = stage == SetupStage.Plugins ? Visibility.Collapsed : Visibility.Visible;
        OnboardingNext.Visibility = connecting ? Visibility.Collapsed : Visibility.Visible;
        OnboardingNext.Content = stage == SetupStage.Plugins ? "_Continue to sync →" : "_Find my character →";
        OnboardingClose.Visibility = lastConnectedId != null || snapshot != null ? Visibility.Visible : Visibility.Collapsed;
        OnboardingProgress.Text = stage switch
        {
            SetupStage.Plugins => "Step 1 of 3 · Plugins",
            SetupStage.Sync => "Step 2 of 3 · Sync exports",
            SetupStage.Connect => "Step 3 of 3 · Connect character",
            _ => ""
        };
        SetupViewport.ScrollToTop();
    }

    private void OpenRuneLite(object sender, RoutedEventArgs e) => OpenPlugin("https://runelite.net/");
    private void OpenOnboarding(object sender, RoutedEventArgs e) => ShowSetupStage(SetupStage.Plugins);
    private void CloseOnboarding(object sender, RoutedEventArgs e) => ShowSetupStage(SetupStage.Settings);

    private void OnboardingBackClicked(object sender, RoutedEventArgs e) =>
        ShowSetupStage(setupStage == SetupStage.Connect ? SetupStage.Sync : SetupStage.Plugins);

    private async void OnboardingNextClicked(object sender, RoutedEventArgs e)
    {
        if (setupStage == SetupStage.Plugins)
        {
            ShowSetupStage(SetupStage.Sync);
            return;
        }
        if (setupStage != SetupStage.Sync) return;
        ShowSetupStage(SetupStage.Connect);
        await ScanFolders(interactive: true);
        if (setupStage == SetupStage.Connect && Folders.SelectedItem != null) Folders.Focus();
    }

    private void WindowSizeChanged(object sender, SizeChangedEventArgs e)
    {
        if (Tabs == null || SetupPanels == null || OnboardingArt == null) return;
        UpdateLayoutMode(e.NewSize.Width);
    }

    private void UpdateLayoutMode(double width)
    {
        compact = width < 890;
        Tabs.TabStripPlacement = compact ? Dock.Top : Dock.Left;
        QuestDetailWidth.Width = new GridLength(compact ? 0 : 1, compact ? GridUnitType.Pixel : GridUnitType.Star);
        QuestInspector.Visibility = compact ? Visibility.Collapsed : Visibility.Visible;
        ArrangePair(SetupPanels);
        ArrangePair(OnboardingLayout);
        OnboardingArt.Visibility = compact ? Visibility.Collapsed : Visibility.Visible;
        if (nextTripColumns != null) ArrangePair(nextTripColumns, secondFirstWhenCompact: true);
        if (nextTripArt != null) nextTripArt.MinHeight = compact ? 106 : 166;
        if (routeColumns != null) ArrangePair(routeColumns);
        PlaceQuestDetail();
    }

    private void ArrangePair(Grid pair, bool secondFirstWhenCompact = false)
    {
        var first = (FrameworkElement)pair.Children[0];
        var second = (FrameworkElement)pair.Children[1];
        bool reverse = compact && secondFirstWhenCompact;
        pair.ColumnDefinitions[1].Width = compact ? new GridLength(0) : new GridLength(1, GridUnitType.Star);
        Grid.SetRow(first, reverse ? 1 : 0);
        Grid.SetColumn(second, compact ? 0 : 1);
        Grid.SetRow(second, compact && !reverse ? 1 : 0);
        first.Margin = reverse ? new Thickness(0, 12, 0, 0) : new Thickness(0);
        second.Margin = compact ? new Thickness(0, reverse ? 0 : 12, 0, 0) : new Thickness(12, 0, 0, 0);
    }

    private Grid Pair(FrameworkElement first, FrameworkElement second, bool secondFirstWhenCompact = false)
    {
        var grid = new Grid { Margin = new Thickness(0, 0, 0, 12) };
        grid.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1.15, GridUnitType.Star) });
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
        grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
        grid.Children.Add(first);
        grid.Children.Add(second);
        ArrangePair(grid, secondFirstWhenCompact);
        return grid;
    }

    private Border Card(FrameworkElement content) =>
        new() { Child = content, Style = (Style)FindResource("Card") };

    private void Heading(StackPanel panel, string text) =>
        panel.Children.Add(new TextBlock { Text = text, Style = (Style)FindResource("SectionTitle") });

    private void PlaceQuestDetail()
    {
        if (questDetail == null || QuestList.SelectedItem is not ListBoxItem { Content: StackPanel row }) return;
        var host = compact ? row : QuestDetailHost;
        if (ReferenceEquals(questDetail.Parent, host)) return;
        if (questDetail.Parent is Panel previous) previous.Children.Remove(questDetail);
        QuestDetailHost.Children.Clear();
        host.Children.Add(questDetail);
    }

    private void UpdateCharacterStatus(Snapshot data, bool bankFresh, bool inventoryFresh)
    {
        if (folder == null)
        {
            Tag = "Anonymous demo\nExample profile";
            Summary.Text = "Anonymous demo · example character data";
            return;
        }
        var name = System.IO.Path.GetFileName(folder);
        var ready = data is { Stats.Message: "Ready", Quests.Message: "Ready", CoreSessionMismatch: false };
        Tag = name + "\n" + (ready ? "RuneLite Character Export" : "Check exports in Setup");
        bool hasLastGoodProgress = data is { Stats.Data: not null, Quests.Data: not null, CoreSessionMismatch: false };
        var status = !ready ? (hasLastGoodProgress ? "Using last good progress · Check Setup" : "Check exports in Setup") :
            !bankFresh ? "Open the bank in RuneLite to refresh supplies" :
            !inventoryFresh ? "Refresh inventory in RuneLite" : "Exports loaded";
        var progress = plan == null ? "" : $" · {plan.Finished}/{plan.KnownCapeQuests} cape quests";
        Summary.Text = $"{name} · {status}" + progress +
            (data.Stats.Time is { } time ? $" · Stats at {time.ToLocalTime():t}" : "");
    }

    private FrameworkElement TripBanner(Trip trip)
    {
        var title = new StackPanel { VerticalAlignment = VerticalAlignment.Bottom, Margin = new Thickness(16, 12, 16, 14) };
        Heading(title, trip.Region);
        Text(title, $"About {trip.Minutes} min · {trip.FreeSlots} planned free slots");
        var grid = new Grid { MinHeight = 74, ClipToBounds = true };
        if (trip.Region == "Lumbridge")
        {
            nextTripArt = grid;
            grid.MinHeight = compact ? 106 : 166;
            grid.Background = new ImageBrush(new BitmapImage(
                new Uri("pack://application:,,,/Assets/lumbridge-banner.png"))) { Stretch = Stretch.UniformToFill };
            grid.Children.Add(new Border
            {
                // Keep the trip heading readable even when the image crops in a narrow window.
                Background = new LinearGradientBrush(Color.FromArgb(242, 17, 29, 28), Color.FromArgb(34, 17, 29, 28), 0)
            });
        }
        grid.Children.Add(title);
        var border = Card(grid);
        border.Padding = new Thickness(0);
        border.Margin = new Thickness(0, 0, 0, 14);
        return border;
    }

    private void RenderTripList(Trip[] trips, (string Key, int Index)? selected)
    {
        if (trips.Length == 0)
        {
            Text(Route, "No planned trips. Check Next Trip for the next available action.");
            return;
        }

        routeTrips = new ListBox
        {
            MaxHeight = 385,
            HorizontalContentAlignment = HorizontalAlignment.Stretch
        };
        System.Windows.Automation.AutomationProperties.SetName(routeTrips, "Planned trips");
        ScrollViewer.SetHorizontalScrollBarVisibility(routeTrips, ScrollBarVisibility.Disabled);
        var upcoming = new StackPanel();
        Heading(upcoming, "Planned trips");
        upcoming.Children.Add(routeTrips);
        routeDetail = new StackPanel();

        foreach (var trip in trips)
        {
            var row = new StackPanel();
            row.Children.Add(new TextBlock { Text = $"{routeTrips.Items.Count + 1:00}   {trip.Region}", FontWeight = FontWeights.SemiBold });
            row.Children.Add(new TextBlock
            {
                Text = string.Join(", ", trip.Objectives.Select(o => o.Quest.Name).Distinct()) + $" · About {trip.Minutes} min",
                Foreground = (Brush)FindResource("Muted")
            });
            routeTrips.Items.Add(new ListBoxItem { Tag = trip, Content = row });
        }

        routeTrips.SelectionChanged += (_, _) =>
        {
            routeDetail.Children.Clear();
            if (routeTrips.SelectedItem is ListBoxItem { Tag: Trip trip })
                AddTrip(routeDetail, trip, interactive: false);
        };
        routeColumns = Pair(Card(upcoming), Card(routeDetail));
        Route.Children.Add(routeColumns);
        routeTrips.SelectedItem = routeTrips.Items.OfType<ListBoxItem>().FirstOrDefault(item =>
            item.Tag is Trip trip && selected == TripKey(trip)) ?? routeTrips.Items[0];
    }

    private static (string Key, int Index) TripKey(Trip trip) =>
        (trip.Objectives[0].Quest.Key, trip.Objectives[0].Index);

    private void ShowLampRewards(StackPanel panel, Trip trip)
    {
        if (trip.LampRecommendations.Length == 0) return;
        var rewards = new StackPanel();
        Heading(rewards, "Spend quest XP");
        foreach (var source in trip.LampRecommendations.GroupBy(impact => impact.Award.QuestKey))
        {
            Text(rewards, trip.Objectives.First(o => o.Quest.Key == source.Key).Quest.Name);
            ShowChoices(rewards, source);
        }
        var card = Card(rewards);
        card.Margin = new Thickness(0, 0, 0, 12);
        panel.Children.Add(card);
    }

    private void ShowChoices(StackPanel panel, IEnumerable<LampRecommendation> choices)
    {
        foreach (var group in choices.GroupBy(choice => (choice.Award.Skill, choice.TargetQuest, choice.RequiredLevel)))
        {
            var impact = group.Last();
            int count = group.Count();
            string selections = count == 1 ? "" : $" · {count} selections";
            IconLine(panel, "+", $"{impact.Award.Skill} · {group.Sum(choice => choice.Award.Xp):N0} XP{selections}");
            string gap = impact.RemainingXp == 0 ? "covered" : $"{impact.RemainingXp:N0} XP gap at this point";
            Text(panel, $"{impact.TargetQuest} · {impact.Award.Skill} {impact.RequiredLevel} · {gap}");
        }
    }

    private void IconLine(StackPanel panel, string icon, string label)
    {
        var row = new DockPanel { Margin = new Thickness(0, 0, 0, 4) };
        var glyph = new TextBlock { Text = icon, Width = 22, Foreground = (Brush)FindResource("Accent") };
        DockPanel.SetDock(glyph, Dock.Left);
        row.Children.Add(glyph);
        row.Children.Add(new TextBlock { Text = label, TextWrapping = TextWrapping.Wrap });
        panel.Children.Add(row);
    }

    private static (int Order, string Title) SupplySection(Line supply) => supply.Action switch
    {
        "Unknown / verify" => (0, "Check in RuneLite"),
        "Deposit" or "Deposit equipped" or "Withdraw" => (1, "At the bank"),
        "Keep" or "Keep equipped" => (3, "Already carried"),
        _ => (2, "Still needed")
    };

    private static string SupplyInstruction(Line supply)
    {
        var amount = supply.Quantity > 0 ? $"{supply.Quantity} × " : "";
        return supply.Action switch
        {
            "Buy on GE" => $"Buy {amount}{supply.Item} on the GE",
            "Keep" => $"{amount}{supply.Item}",
            "Keep equipped" => $"{amount}{supply.Item} · Equipped",
            "Deposit equipped" => $"Deposit {amount}{supply.Item} from equipment",
            "Obtain elsewhere" => $"Obtain {amount}{supply.Item} before leaving",
            "Unknown / verify" => $"{amount}{supply.Item}",
            _ => $"{supply.Action} {amount}{supply.Item}"
        };
    }
}
