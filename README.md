# QuestWeaver

Work towards your **Quest point cape** without planning every trip yourself. QuestWeaver reads your quest progress in RuneLite and gives you two things:

- **Route:** every step you have left, across all your quests, woven into one order. Jobs in the same area share a trip, so you walk and bank less than you would doing one quest at a time.
- **Rewards:** which skills still hold back your quest cape, and where to put lamps and other choose-a-skill XP so they open your next quests.

<img src="docs/with-quest-helper.png" alt="QuestWeaver's Route tab beside the game, with Quest Helper highlighting the NPC for the same Children of the Sun step">

*QuestWeaver's route on the right, with Quest Helper marking the same step in the game.*

## Get started

**You'll also want Quest Helper.** QuestWeaver plans your route, and Quest Helper shows you each step in the game: it marks the NPCs, objects and paths you need. Install both from the Plugin Hub.

1. Install **QuestWeaver** and **Quest Helper** from the Plugin Hub.
2. Sign in and click the **QuestWeaver shield** in the RuneLite sidebar. Your route appears once you've left Tutorial Island.
3. Open the quest that QuestWeaver shows under **NOW** in Quest Helper.
4. Open your bank once per session, so QuestWeaver knows which items you already have.

<img src="docs/sidebar.png" alt="The QuestWeaver sidebar: the Route tab on Sheep Shearer with its guide steps and bring list, the Route tab on Cook's Assistant with a bring list, and the Rewards tab with skill cards">

## Route

- **NOW** is the step to do next, with where to go. When the quest's Quest Helper guide has a more precise step, NOW shows that instead.
- **Guide steps** lists the quest's Quest Helper steps for this part of the quest. It shows how many are done, the one you're on, and what comes next.
- **Bring** lists the items the step needs and where to get each one. Items you carry are marked **Have**, and items that were in your bank are marked **In bank**.
- **Next** shows the step after this one.
- **Woven quest steps** lists every step you can do now, grouped under its quest. An open scroll marks a quest's last step. Press **?** to see how far your current levels and rewards can take you, and what stops you next.
- **Blocked for now** appears when quests need more than you have yet. It says where your route stops and what you need to go further, such as a skill level, a combat level or more quest points, with the quests each one opens. **Show blocked steps** adds those steps to the end of the list, with what each one needs. The **Rewards** tab shows the quickest way to get there.

Steps tick off by themselves as you play. QuestWeaver watches your quest progress, other game values, the items you carry, wear or had in your bank, where you're standing, nearby NPCs and objects, and game messages and dialogue.

- **Mark done** moves past a step the game gives no sign of. **Undo** brings it back.
- **Plan from here** works out the route again from where you're standing.

## Rewards

Rewards plays your remaining quests forward from the XP you have now. It counts each quest's set XP rewards, then places choose-a-skill rewards where they open the next quest, and repeats until you reach the cape or run out of rewards.

- **XP to assign now** shows lamps in your inventory, and reward choices waiting in a quest's dialogue, with the skill to choose. The **Rewards** tab turns gold when a new one arrives.
- Each **skill card** shows your level and the level you need, which quest needs it, the level your quest rewards would bring you to, and the XP left to train. **Reward XP** lists the quests that add to the skill.
- **Star** a skill you'd rather not train by hand, and choose-a-skill rewards go there first.
- **Rewards to come** suggests skills for the choose-a-skill rewards of quests you haven't finished.

## Free-to-play

On a free world, members' quests are hidden from the route. If your account has no membership, QuestWeaver aims for every free quest instead of the Quest point cape, and only suggests free skills for rewards.

<img src="docs/free-account.png" width="301" alt="The Route tab for a free account: 6 of 47 free quest points, a note that the route covers every free quest, and Misthalin Mystery as the next step">

## Quest Helper

When your route moves on to a different quest, QuestWeaver asks Quest Helper to open that quest's guide, so you never have to switch quests by hand. Quest Helper doesn't accept these requests from other plugins yet, so for now, open the guide in Quest Helper yourself.

**Help make it seamless.** The Quest Helper team has said they aren't sure players want this. If you'd like QuestWeaver and Quest Helper to switch quests together, say so: leave a comment on [Quest Helper pull request 2756](https://github.com/Zoinkwiz/quest-helper/pull/2756), or ask in the [RuneLite Discord](https://runelite.net/discord). It works in QuestWeaver as soon as Quest Helper adds it.

To stop QuestWeaver sending the request, turn off **Open quests in Quest Helper** in QuestWeaver's settings.

## Good to know

- A few steps leave no sign in the game, such as some conversations. Use **Mark done** for those.
- QuestWeaver sees your bank only after you open it, and only until you log out.
- Travel times are estimates. They count boats, fairy rings, spirit trees and other transport you've unlocked, but not teleport spells or jewellery.
- Guide steps come from Quest Helper's guides. A guide step that depends on something QuestWeaver can't see, such as a choice you made in Quest Helper, uses Quest Helper's default.
- QuestWeaver doesn't mark anything in the game world.

## Help and support

- Found a problem or have an idea? [Open an issue](https://github.com/BlueBell-XA/OSRS-QuestWeaver/issues). Say which quest and step you were on, and what you expected to happen.
- The GitHub button at the top of the sidebar opens this page.
- Enjoying QuestWeaver? You can support it on [Ko-fi](https://ko-fi.com/bluebell_downunder), or with the cup button at the top of the sidebar.

## Credits and licence

QuestWeaver's quest steps, guide steps and their conditions were built from [Quest Helper](https://github.com/Zoinkwiz/quest-helper) by Zoinkwiz and contributors. QuestWeaver is released under the BSD 2-Clause licence. See [LICENSE](LICENSE) and [COPYRIGHT-NOTICES](COPYRIGHT-NOTICES).

Developers: see [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for how to build and test QuestWeaver, and how its data is made.
