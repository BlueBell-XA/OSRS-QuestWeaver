# QuestWeaver for RuneLite

QuestWeaver combines a Lumbridge trip planner and embedded quest guides in one plugin. The itinerary starts automatically for a new QuestWeaver profile. It starts with the Cook, hands off to Fred the Farmer, and returns to Cook's Assistant using the current in-game substep. The pack list updates from the signed-in character. Pick another quest in the embedded guide list to pause the itinerary and guide that quest. **Continue** restores a paused trip from live quest progress.

- **Trip** shows the current instruction and destination, the woven route, packing advice and a collapsible detailed guide. Opening the bank moves packing to the top. Withdrawals come from the open bank's current inventory.
- **Quests** shows the character's current trip and XP priorities above the searchable guide catalogue. Expand **Requirements** on a quest before choosing **Guide**. Completed quests can be shown from the catalogue.
- **Rewards** shows confirmed XP in blue and projected quest XP in gold. Each skill requirement for The Path of Glouphrie lists its contributing rewards and remaining training. The X Marks the Spot lamp allocation is saved per character.

## Run the development client

Use JDK 21 and a local Gradle installation. This branch was tested with Gradle 9.7.1 and RuneLite 1.13.10. Run from the repository root in PowerShell:

```powershell
gradle -p runelite clean build
gradle -p runelite run '--args=--developer-mode --profile=QuestWeaver-dev'
```

The `run` task enables JVM assertions and starts the official RuneLite client dependency. `QuestWeaverDevClient` registers the one local plugin before calling the RuneLite entry point. This follows the [Plugin Hub example](https://github.com/runelite/example-plugin) and the [developer tools guide](https://github.com/runelite/runelite/wiki/Using-the-client-developer-tools). For IntelliJ, import `runelite/build.gradle` as a Gradle project, select JDK 21 as the Gradle JVM, and run the same task.

On the Windows development machine, Gradle 9.7.1 is cached. This command uses that copy when `gradle` is absent from PATH:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21.0.10'
$gradle = Get-ChildItem "$env:USERPROFILE\.gradle\wrapper\dists\gradle-9.7.1-all" -Recurse -Filter gradle.bat |
    Select-Object -First 1 -ExpandProperty FullName
& $gradle -p runelite run '--args=--developer-mode --profile=QuestWeaver-dev'
```

For a Jagex Account, open the development client's Jagex auth panel, choose **Add Jagex Account**, sign in there, select a character and choose **Play Now**. Use an account with both Lumbridge quests unfinished for the full smoke test. [RuneLite Jagex account guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts)

If RuneLite rejects the pinned build after a game update, run the build and smoke test with `-PruneLiteVersion=latest.release` and record the client version reported on launch. For example, `gradle -p runelite -PruneLiteVersion=latest.release run`.

## Logged-in smoke test

1. Open QuestWeaver's **Trip** view after signing in. **Do this now** should appear once the character profile is ready. With both quests untouched, the route should show Cook, Fred, Cook. The pack list can show **Waiting for inventory data** until the inventory arrives. It should then prompt you to open the bank.
2. Bank at least 20 unnoted balls of wool, a bucket of milk and a pot of flour. Leave the egg unbanked and out of your inventory. Open the bank. Check that **Pack for Lumbridge** appears above the instructions and in the game overlay, with **Withdraw** for the banked items and **Obtain** for the egg. Withdraw manually, close the bank and check **Ready** for the carried ingredients. The bank overlay and withdrawal rows should clear and the sidebar should flag the stale bank data.
3. Check that the Cook target starts without pressing **Continue** on a new QuestWeaver profile. Speak to the Cook and accept the quest. Check that the next tick selects Fred and clears the Cook's target. Deliver the wool to Fred. A partial hand-in should lower the pack quantity without moving past Fred.
4. Check that Fred's target clears and that the Cook's Assistant guide returns at the missing ingredient, with the map marker and in-world highlight. Collect the egg and finish Cook's Assistant. Verify the sidebar detects completion and clears the guide.
5. Repeat the resume check by logging out after accepting Cook's Assistant or after a partial wool hand-in. On login, verify progress reflects the character's current quests and inventory. If Cook's Assistant resumes with an ambiguous hand-in, ask the Cook what remains and use **Confirm Cook's list** once. Check that the guide uses the remaining ingredients.
6. Try **Pause**, **Skip stop**, **Restore skipped** and **Continue**. Start a different quest in the guide list. Log out during an active guide, disable QuestWeaver, and confirm the step, map point and overlays clear. Sign in as a second character and verify its own progress, bank status and settings.
7. In the development profile, enable stock Quest Helper if installed. Check that QuestWeaver displays its conflict notice and clears its guidance. Disable stock Quest Helper and verify QuestWeaver resumes the selected itinerary. Check a nearly full backpack and an Ironman account before expanding the itinerary.

## Sidebar fixtures

The Swing fixtures cover the signed-in views at 225 and 190 logical pixels. The tests render the real sidebar using anonymous quest, XP and inventory data. Set the output path to an existing directory to save the captures:

```powershell
$env:QUESTWEAVER_SCREENSHOTS = (New-Item -ItemType Directory -Path 'runelite/build/sidebar-fixtures' -Force).FullName
gradle -p runelite test --tests '*SidebarPresentationTest' --rerun
```

The fixture captures use the RuneLite skill images and the item's fallback icon. In-game item sprites are requested using RuneLite's item manager.

## Coverage and evidence

- **Cape catalogue** has embedded guide entries for 191 of the 192 Cape entries in this checkout's reference snapshot. Learning the Ropes lacks an embedded guide. Catalogue matching checks IDs and named varbit-backed guides.
- **Prerequisite and reward planning** covers 6 Cape entries in the Slayer forecast. The plan uses exact XP, reviewed quests and skill gates, fixed rewards and the opt-in X Marks the Spot lamp. The Path of Glouphrie Slayer requirement is the target. Other quests remain available as guide handoffs.
- **Step-level weaving** covers 2 Cape quests in automated replays. The replays cover Cook → Fred → Cook, manual progress, a relog, profile switching, guide cleanup, unknown bank, inventory pressure and an Ironman pack. Signed-in observations are recorded separately in [verification.md](verification.md).

The baseline replay gives the same character the same set of materials and objectives in Cook → Cook → Fred order. Both routes can complete with one bank preparation in that fixture. Walk and completion times remain unmeasured.

## Upstream and data provenance

[Plugin Hub's Quest Helper manifest](https://github.com/runelite/plugin-hub/blob/master/plugins/quest-helper) pinned [Quest Helper b7cd9948b4c8ecadaa6856e5b9df5c089f75bc33](https://github.com/Zoinkwiz/quest-helper/tree/b7cd9948b4c8ecadaa6856e5b9df5c089f75bc33) when imported. Local commit `44be4a9` keeps the upstream source, documentation and resources in one tree. The upstream Gradle wrapper JAR was excluded from Git. Use installed Gradle. [Upstream BSD 2-Clause licence](LICENSE)

The original quest scripts, panel, icons, map arrows and other PNGs come from that revision. The pin has no separate asset licence file. Keep its notices and verify rights to any third-party or game-derived artwork before distribution. The JAR includes the upstream licence. The Windows reference files under [Data](../Data/README.md) contain OSRS Wiki-derived material under CC BY-NC-SA 3.0, with author and revision provenance recorded there. The Java runtime does not package those files. The catalogue coverage test reads the local reference snapshot only during testing. [OSRS Wiki licensing](https://meta.weirdgloop.org/w/Licensing)

The Java planner uses reviewed facts from the upstream helper definitions and the reference fixtures for [Cook's Assistant](https://oldschool.runescape.wiki/index.php?oldid=15421926), [Sheep Shearer](https://oldschool.runescape.wiki/index.php?oldid=15421927), [Perilous Moons](https://oldschool.runescape.wiki/index.php?oldid=15422216), [Shadows of Custodia](https://oldschool.runescape.wiki/index.php?oldid=15391626), [The Heart of Darkness](https://oldschool.runescape.wiki/index.php?oldid=15391669), [A Porcine of Interest](https://oldschool.runescape.wiki/index.php?oldid=15367468), [The Path of Glouphrie](https://oldschool.runescape.wiki/index.php?oldid=15374620) and the [X Marks the Spot lamp](https://oldschool.runescape.wiki/w/Antique_lamp_(X_Marks_the_Spot)). The checked-in model is the only source of runtime itinerary and forecast rules.

QuestWeaver's trip settings are local and keyed to RuneLite's RuneScape profile. Only trip preferences and confirmed Cook hand-ins are persisted. Exact XP, equipment, inventory and the current bank are read from RuneLite during play. The bank list uses account-local observations while the bank widget is open.
