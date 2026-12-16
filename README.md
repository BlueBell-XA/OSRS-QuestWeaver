# QuestWeaver

**More quests. Fewer trips.**

QuestWeaver is a Windows companion for Old School RuneScape. It uses your RuneLite exports to suggest where to go next, which quests you can work on together, and what to pack before you leave the bank.

**Current status · Windows test build.** QuestWeaver can plan trips for supported quests. Other quests appear in **Quest Log** with a Wiki guide and any requirements QuestWeaver knows about. Full Quest Cape routing and testing on a clean Windows PC are still in progress.

## Get QuestWeaver

This build is for **64-bit Windows on an Intel or AMD PC**. If you have a test copy of `QuestWeaver.exe`, put it in a folder you can write to and double-click it. The executable includes the runtime it needs. You can pick **Try demo** to explore with an example character, even without RuneLite.

A public download has yet to be published. When a Windows build is available on GitHub, open a successful **QuestWeaver Windows** run and look under **Artifacts** for **QuestWeaver-win-x64**. Sign in to GitHub if prompted, unzip the download, and run `QuestWeaver.exe`. [Windows builds](https://github.com/BlueBell-XA/OSRS-QuestWeaver/actions/workflows/windows.yml)

## Connect your character

1. In RuneLite, open the **Plugin Hub** and install **Character Export**. [Character Export](https://runelite.net/plugin-hub/show/character-export)
2. Log into the character you want to plan for and open its bank once so the plugin can save a bank snapshot.
3. Open **Setup** in QuestWeaver. Choose your character, then click **Use selected**. If your character is missing, click **Browse…** and choose its folder inside `%USERPROFILE%\.runelite\character-exporter`. You can paste that path into File Explorer.
4. Open **Next Trip**. Check the stops, what to bring, and how many inventory slots to leave free. The supply list distinguishes between things to keep, withdraw, buy, obtain elsewhere, and double-check. Use the linked Wiki guide or RuneLite’s optional **Quest Helper** plugin for the in-game steps.

For example, if **Cook’s Assistant** and **Sheep Shearer** are both ready, QuestWeaver can group them into one Lumbridge trip so you can pack the ingredients and wool together.

## While you play

- Open **Route** to see later trips and **Quest Log** to see what’s blocked or needs a guide. If QuestWeaver asks where you left off, select the quest in **Quest Log** and confirm the last stop you completed. You can revert it there too.
- If the bank is missing or out of date, reopen it in RuneLite, then click **Refresh exports** in **Setup**. The timestamps show which files have updated. After playing on mobile, log in through RuneLite again to refresh your local exports.
- If you’re an Ironman or gathering your own supplies, keep **Avoid GE purchases** checked in **Setup**. That screen also lets you enter your quest points and choose how many inventory slots to reserve.

## Your data stays on your PC

QuestWeaver reads your RuneLite exports locally. Your character name, stats, bank and inventory stay on your PC. Wiki refreshes look up public quest pages, and linked guides open in your browser. QuestWeaver reads game progress from exports. You play the character yourself.

To clear QuestWeaver’s saved preferences, quest checkpoints and cached quest catalogue, close it, paste `%LOCALAPPDATA%` into File Explorer, and delete the **QuestWeaver** folder. Your RuneLite exports are stored separately.

## Contributing

[Build and test instructions](docs/development.md) · [Quest data and sources](Data/README.md)
