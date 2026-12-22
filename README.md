# QuestWeaver for RuneLite

Work towards your **Quest point cape** without having to work out the next trip yourself. QuestWeaver reads your progress in RuneLite and does two things:

- **Route** weaves the steps you have left in every quest into one order, so jobs in the same area share a trip.
- **Rewards** shows where to use quest XP, and which skills you still need to train.

It doesn’t explain each step in detail or mark things in the game. Use it next to a quest guide such as Quest Helper. When the route moves to another quest, QuestWeaver asks Quest Helper to open that quest’s guide. Quest Helper ignores the request until it accepts messages from other plugins ([Quest Helper pull request 2756](https://github.com/Zoinkwiz/quest-helper/pull/2756)). You can turn this off in QuestWeaver’s settings.

This branch is the small version meant for the Plugin Hub. The full version, with its own quest guides and packing lists, is on `main`.

<img src="docs/sidebar.png" alt="QuestWeaver's Route tab, the woven steps, the route help and the Rewards tab, with an example character">

## How it works

The sidebar shows the step to do now, the next one, and the whole route under **Woven quest steps**. Steps you can’t reach yet are at the end of the list, with what they need.

The route moves on when a quest’s progress changes in the game. Most steps in between are ticked off from other signs: a game value, an item in your inventory, worn or in the bank (from your last bank visit), or where you’re standing. For the few that have no sign, press **Mark done** to move past one, and **Undo** to bring it back. **Plan from here** works out the route again from where you’re standing.

When a step needs items, **Bring** lists them with where to get each one, and marks the ones you already carry or had in your bank.

On a free world, members’ quests are hidden. A free account is recognised from its membership days, and then the goal becomes every free quest instead of the Quest point cape.

**Rewards** plays your remaining quests forward from the XP you have now. It counts each quest’s set XP, then puts lamps and other choose-a-skill rewards where they open the next quest, and repeats until you reach the cape or run out of rewards. Each skill card shows the level you need, the level your quest rewards would bring you to, and what’s left to train. Star the skills you’d rather not train by hand, and they get choose-a-skill rewards first. Lamps in your inventory and reward choices waiting in a quest dialogue appear under **XP to assign now**.

## Build and run

You need Java 11 or newer.

```
gradle test
gradle run
```

`gradle run` starts a RuneLite development client with the plugin switched on.

| Where | What |
| --- | --- |
| `src/main/resources/com/questweaver/route.json` | Quests, steps, what comes before what, and transport |
| `src/main/resources/com/questweaver/rewards.json` | Lamps and choose-a-skill rewards |
| `Itinerary.java` | Which steps are open, and what holds up the rest |
| `RouteSearch.java`, `Travel.java` | The order that needs the least travel |
| `CapeJourney.java` | Where reward XP goes |

The two data files were generated from the full version on `main` by the exporter in `tools/export`, which also finds each step’s done-when checks.

## Credits

The step data was built on [Quest Helper](https://github.com/Zoinkwiz/quest-helper) by Zoinkwiz and contributors, under the BSD 2-Clause licence. See `LICENSE` and `COPYRIGHT-NOTICES`.
