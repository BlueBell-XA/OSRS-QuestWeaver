# QuestWeaver for RuneLite

Work towards your **Quest point cape** without having to work out the next trip yourself. QuestWeaver reads your progress in RuneLite and does two things:

- **Route** weaves the steps you have left in every quest into one order, so jobs in the same area share a trip.
- **Rewards** shows where to use quest XP, and which skills you still need to train.

Each step comes with the matching steps from its quest’s Quest Helper guide, so you can see exactly what to do next. QuestWeaver doesn’t mark things in the game world, so keep Quest Helper running for that. When the route moves to another quest, QuestWeaver asks Quest Helper to open that quest’s guide. Quest Helper ignores the request until it accepts messages from other plugins ([Quest Helper pull request 2756](https://github.com/Zoinkwiz/quest-helper/pull/2756)). You can turn this off in QuestWeaver’s settings.

<img src="docs/sidebar.png" alt="QuestWeaver’s Route tab with Sheep Shearer’s guide steps, a Bring list, a free account’s goal, and the Rewards tab, with example characters">

## How it works

The sidebar shows the step to do now, the next one, and the whole route under **Woven quest steps**. Steps you can’t reach yet are at the end of the list, with what they need.

The route moves on as you play. Each step is ticked off from what the game shows: the quest’s progress, other game values, the items you carry, wear or had in the bank on your last visit, where you’re standing, nearby NPCs and objects, and messages and dialogue. **Guide steps** follows the quest’s Quest Helper guide the same way and shows the step you’re on. For the rare step with no sign at all, press **Mark done** to move past it, and **Undo** to bring it back. **Plan from here** works out the route again from where you’re standing.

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
| `src/main/resources/com/questweaver/route.json` | Quests, steps, what comes before what, transport, and each quest’s Quest Helper guide steps |
| `src/main/resources/com/questweaver/rewards.json` | Lamps and choose-a-skill rewards |
| `Itinerary.java` | Which steps are open, and what holds up the rest |
| `RouteSearch.java`, `Travel.java` | The order that needs the least travel |
| `CapeJourney.java` | Where reward XP goes |
| `Checker.java`, `Memory.java` | Test the done-when checks and guide conditions against the game |

The data files were generated from the full version of QuestWeaver by the exporter in `tools/export`, which also finds each step’s done-when checks and copies the Quest Helper guides.

## Help and credits

- The GitHub button at the top of the sidebar opens this page. [Report a bug or suggest an improvement](https://github.com/BlueBell-XA/OSRS-QuestWeaver/issues).
- The cup button opens [QuestWeaver on Ko-fi](https://ko-fi.com/bluebell_downunder).

### Credits

The step data, including each quest’s guide steps and their conditions, was built from [Quest Helper](https://github.com/Zoinkwiz/quest-helper) by Zoinkwiz and contributors, under the BSD 2-Clause licence. See `LICENSE` and `COPYRIGHT-NOTICES`.
