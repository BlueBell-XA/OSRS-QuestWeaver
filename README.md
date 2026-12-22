# QuestWeaver for RuneLite

Work towards your **Quest point cape** without having to work out the next trip yourself. QuestWeaver reads your progress in RuneLite and does two things:

- **Route** weaves the steps you have left in every quest into one order, so jobs in the same area share a trip.
- **Rewards** shows where to use quest XP, and which skills you still need to train.

It doesn’t explain each step in detail or mark things in the game. Use it next to a quest guide such as Quest Helper.

This branch is the small version meant for the Plugin Hub. The full version, with its own quest guides and packing lists, is on `main`.

> **Prototype.** The route and rewards work, but nobody has played through it on a live account yet.

## How it works

The sidebar shows the step to do now, the next one, and the whole route under **Woven quest steps**. Steps you can’t reach yet are at the end of the list, with what they need.

The route moves on when a quest’s progress changes in the game. Some steps happen between two progress changes, so the game doesn’t report them. Press **Mark done** to move past one, and **Undo** to bring it back. **Plan from here** works out the route again from where you’re standing.

In **Rewards**, star the skills you’d rather not train by hand. They get lamps and other choose-a-skill rewards first.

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

The two data files were generated from the full version on `main` by the exporter in `tools/export`.

## Credits

The step data was built on [Quest Helper](https://github.com/Zoinkwiz/quest-helper) by Zoinkwiz and contributors, under the BSD 2-Clause licence. See `LICENSE` and `COPYRIGHT-NOTICES`.
