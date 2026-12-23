# Developing QuestWeaver

## Build and run

You need Java 11 or newer and Gradle.

```
gradle test
gradle run
```

`gradle run` starts a RuneLite development client with QuestWeaver switched on. You can also run `QuestWeaverDevClient` in `src/test` from your IDE.

## Where things are

| Where | What |
| --- | --- |
| `src/main/resources/com/questweaver/route.json` | Quests, steps, what comes before what, transport, done-when checks, bring lists, and each quest's Quest Helper guide |
| `src/main/resources/com/questweaver/rewards.json` | Lamps and choose-a-skill rewards |
| `ProgressReader.java` | Reads the character's progress on the client thread |
| `Checker.java`, `Memory.java` | Test done-when checks and guide conditions against the game |
| `Itinerary.java` | Which steps are open, and what holds up the rest |
| `RouteSearch.java`, `Travel.java` | The order that needs the least travel |
| `CapeJourney.java`, `CapeRewards.java` | Where reward XP goes |
| `QuestWeaverPanel.java`, `RouteView.java`, `RewardsView.java` | The sidebar |
| `QuestHelperLink.java` | Asks Quest Helper to open the route's next quest |

## Where the data comes from

The data files are generated from the full version of QuestWeaver on the `main` branch, which contains Quest Helper's code. The tools are in `tools/export` and are not part of the plugin. See [tools/export/README.md](../tools/export/README.md).

The sidebar's link icons are drawn by `tools/icons/make_icons.py`.

## Tests

`gradle test` checks that every reference in the data resolves, that routes never ask for a quest the character can't do yet, that progress and checks are read correctly, and that reward advice suits the account.
