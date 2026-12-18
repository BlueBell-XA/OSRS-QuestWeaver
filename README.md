# QuestWeaver

The `runelite-pivot` branch builds QuestWeaver as one RuneLite plugin. [Build and test the RuneLite milestone](runelite/README.md). The Windows prototype below remains here as a reference.

**More quests. Fewer trips.**

QuestWeaver is a Windows companion for Old School RuneScape. It uses your RuneLite exports to suggest where to go next, which quests you can work on together, and what to pack before you leave the bank.

**Windows test build.** QuestWeaver includes the full Quest Cape list from its bundled Wiki snapshot. Supported quests have planned trips. The rest appear in **Quest Log** with a guide, known requirements and a completion check. The app can refresh the list as new quests are released.

## Get QuestWeaver

This build is for **64-bit Windows on an Intel or AMD PC**. Double-click `QuestWeaver.exe`. It includes the runtime and uses your Windows profile for writable data. Choose **Try demo** to explore with an anonymous example character, even without RuneLite.

A public download has yet to be published. When a Windows build is available on GitHub, open a successful **QuestWeaver Windows** run and look under **Artifacts** for **QuestWeaver-win-x64**. Sign in to GitHub if prompted, unzip the download, and run `QuestWeaver.exe`. [Windows builds](https://github.com/BlueBell-XA/OSRS-QuestWeaver/actions/workflows/windows.yml)

## Connect your character

1. In RuneLite, open the **Plugin Hub** and install and enable **Character Export**. Quest Helper is optional. [Character Export](https://runelite.net/plugin-hub/show/character-export)
2. Sign into your character, open its bank, then click **Sync Available** in the **Character Export** side panel.
3. Follow QuestWeaver’s setup walkthrough through **Find my character**. Choose your character and click **Connect character**. You can try the demo from any walkthrough step. If your character is missing, click **Open Folder** in the RuneLite Character Export panel and paste the address in **Can’t find your character?** in QuestWeaver. After connecting, **Open connected export folder** shows the files QuestWeaver is watching.
4. Open **Next Trip** to see where to go, what to bring and how many slots to leave free. Use the linked Wiki guide or the optional **Quest Helper** plugin for the in-game steps.

**Nearby quests** lists additional guides with known requirements met and a start area close to one of your planned stops.

For example, if **Cook’s Assistant** and **Sheep Shearer** are both ready, QuestWeaver can group them into one Lumbridge trip so you can pack the ingredients and wool together.

## While you play

- Open **Route** for later trips. Choose **View quests that need attention** to see blocked quests and guide handoffs in **Quest Log**. You can filter by quest name and status there. When there’s no modelled trip ready, QuestWeaver can suggest a guide for a quest, a required miniquest or a Recipe for Disaster chapter. Open **View in Quest Log** to check listed requirements and supplies. Finish the quest or chapter in RuneLite to update your export and unlock dependent trips.
- An in-progress quest can still get a guide link in **Next Trip** if QuestWeaver has incomplete requirements. Check the guide for the remaining supplies and where to resume.
- If QuestWeaver asks where you left off, select the quest and confirm the last stop you completed. You can revert it in **Quest Log**.
- If the bank is missing, out of date, or from a previous RuneLite session, reopen it in RuneLite. Use **Refresh exports** in **Setup** if the update has yet to appear. After playing on mobile, log in through RuneLite again to update your local exports.
- If **Setup** shows unreadable stats, quests or inventory, sign into the character and click **Sync Available** in RuneLite’s Character Export panel. Then click **Refresh connected exports** in QuestWeaver. The status shows the last good export time when one is available.
- If you’re an Ironman or gathering your own supplies, keep **Avoid GE purchases** checked in **Setup**. QuestWeaver counts quest points from completed quests. You can enter a higher in-game total if needed and choose how many inventory slots to reserve.
- In **Setup**, enable summer pies if you can bring them to Regicide, the Troll Romance sled descent or the entrance to the Tomb of Bervirius in Shilo Village. Enable botanical pies if you can bring them to start Eadgar’s Ruse and mix its truth potion. Roving Elves can use the Port Tyras charter after Regicide if your Agility is below 56.
- Enable the standard spellbook in **Setup → Planning preferences** to let QuestWeaver plan Trollheim or Kourend Castle Teleport when you meet the quest and Magic requirements and have the runes. Update the preference if you change spellbooks.
- In **Route**, select a trip with a lamp reward to see which skill to choose, the quest requirement it helps, and any XP still needed. **Next Trip** can combine recognised lamps already in your inventory. Use the lamps in RuneLite and let Character Export update your XP. Use a members’ world for members’ skills. Confirm your player-owned house in **Setup → Planning preferences** if you bought one, so the planner can suggest Construction.
- Look for **Quest XP before training** in **Next Trip**. It lists available rewards and can show which quests to do next if those rewards meet another quest’s known requirements. Change **Skills to prioritise for quest XP** in **Setup → Planning preferences** to decide where flexible rewards should go. The default priorities are Agility and Runecraft.
- Set **Training rates (XP/hour)** to compare skills by the time they take you to train. For example, enter `Agility=25000, Runecraft=35000`. Skills without a custom rate use an estimate of 30,000 XP/hour.

## Your data stays on your PC

QuestWeaver reads your RuneLite exports locally. Your character name, stats, bank and inventory stay on your PC. Wiki refreshes look up public quest pages, and linked guides open in your browser. QuestWeaver reads game progress from exports. You play the character yourself.

QuestWeaver saves each character’s current trip and checkpoints separately. When you reopen it, Setup selects the last character it connected to if the exports are still available. Choose **Connect character** to resume. To clear its saved preferences, trips, checkpoints and Wiki cache, close it, paste `%LOCALAPPDATA%` into File Explorer, and delete the **QuestWeaver** folder. Your RuneLite exports are stored separately.

If **Next Trip** shows **Resume** for a quest already underway, choose **Choose checkpoint** to open its Quest Log entry. Select the last stop you completed and save it. Return to **Next Trip** for the updated carry list and stops.

## Contributing

[Build and test instructions](docs/development.md) · [Coverage and test results](STATUS.md) · [Quest data and sources](Data/README.md)
