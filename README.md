# QuestWeaver

Work towards your **Quest point cape** without having to work out the next trip yourself. QuestWeaver reads your progress in RuneLite, groups nearby quest stops where it can, and shows you what to bring and where to go.

<p>
  <img src="docs/images/trip.png" width="225" align="top" alt="QuestWeaver Trip showing the current instruction, what to pack, and the next stop">
  <img src="docs/images/guide.png" width="225" align="top" alt="Sheep Shearer guide showing a crossed-out completed step, the current step, and an expanded tip">
  <img src="docs/images/rewards.png" width="225" align="top" alt="QuestWeaver Rewards listing each skill the quest cape still needs, its target level, and how much is left to train">
</p>

*QuestWeaver’s sidebar with an example character.*

## Get started

QuestWeaver is in local testing. Use the [RuneLite development setup](runelite/README.md#run-the-development-client) to try the current build.

1. Sign in to your character and click the **QuestWeaver shield** in the RuneLite sidebar.
2. Open **Trip** to see what to do now and what comes next. Expand **Woven quest steps** to browse every step left on the way to your Quest point cape. Steps from different quests are mixed together so nearby jobs share a trip, and an open scroll marks the last step of each quest. The **?** button beside the heading explains more, including how many quest points you can reach and what stops you next.
3. Open your bank once so QuestWeaver can check what you already own. Your packing list shows what to carry, withdraw or obtain. QuestWeaver remembers the bank stock it has seen for the session.

If you have stock Quest Helper enabled, switch it off while using QuestWeaver so you get one set of in-game guidance.

## Pick a quest from the catalogue

Open **Quests**, search for a quest, and press its play button to be guided through that quest from start to finish. **Requirements** on each quest shows what you meet and what you still need. Use the filter icon beside the search box to narrow or reorder the list, or to show completed quests. **Requirements** and **Quest rewards** open inside the guide, and **Step tips** appears when the current step has extra details.

Completed steps are crossed out as the guide observes your progress. **Now** marks the instruction to follow and **Next** shows the upcoming step when one is available. For supported NPC conversations, the suggested answer is tinted and shown with its keyboard number. You choose the answer yourself.

Use **Resume trip** to go back to the Cape route. You can close the guide view and reopen it without stopping the guide.

## Make quest XP count

Open **Rewards** to see which skills still hold back your quest cape. Each one shows the level you need, the quest that needs it, and what’s left to train after your remaining quest rewards. Expand **Reward XP** to see which quests contribute.

When you have a lamp or a choose-a-skill reward, **XP to assign now** suggests where to use it, and the Rewards button glows until you’ve had a look. **Rewards to come** does the same for quests you haven’t finished. Star the skills you’d rather not train by hand and they’ll get reward XP first.

## Help and credits

- [Report a bug or suggest an improvement](https://github.com/BlueBell-XA/OSRS-QuestWeaver/issues). Include the quest, the instruction you were on, and what you expected to happen.
- [Support QuestWeaver on Ko-fi](https://ko-fi.com/bluebell_downunder).
- QuestWeaver’s guide engine and inherited quest content build on [Quest Helper by Zoinkwiz and contributors](https://github.com/Zoinkwiz/quest-helper) under the [BSD 2-Clause licence](runelite/LICENSE).

[Development and testing](runelite/README.md) · [Project status](STATUS.md) · [Earlier Windows prototype](docs/windows-prototype.md)
