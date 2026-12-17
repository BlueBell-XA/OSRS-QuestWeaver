# RuneLite milestone verification

The branch started at `a6c2191a37ab6b6ced83af141f5743a26e7a4333`, which matched the remote `work` ref. The import commit `44be4a930e19f96712a169badbdd1e3597152946` matches the 788 upstream paths, modes and blobs after excluding the Gradle wrapper JAR. The RuneLite plugin is built and run separately from the Windows prototype.

## Automated

- `gradle -p runelite build` passed on JDK 21 and Gradle 9.7.1 with 116 tests, zero failures and zero skips.
- The replay drives the trip controller with anonymous quest and container data. It checks Cook → Fred → Cook, one guide across repeated ticks, logout cleanup, manual completion while away, an ambiguous Cook hand-in, stock Quest Helper suppression and isolation between profiles.
- The lifecycle test exercises the actual guide manager with mocked helpers. It verifies shutdown and event-bus unregistration before the replacement helper starts.
- `gradle -p runelite test --tests '*LumbridgeGuideTest'` runs the imported quest scripts with fixture progress and inventory. It verifies the Cook, Fred, egg pickup and Cook hand-in targets, the removal of previous step registrations and the cleanup of QuestWeaver markers while preserving an unrelated map marker.
- Packing tests cover current and unknown bank state, noted wool, equipped items, stackable coins, consumed wool, local gathering and an overfull inventory. The common-preparation baseline runs both orders with the same items and objectives.
- A signed-in replay checks the transition from an unresolved profile to the itinerary, then from missing item containers to a usable pack. It also verifies that the pack remains available while worn equipment is unavailable and that signing out restores the sign-in prompt.
- The Slayer fixture starts at the exact level-52 floor. Perilous Moons grants 40,000 XP and opens Shadows of Custodia. Shadows and The Heart of Darkness add 10,000 and 8,000 XP. The remaining Path of Glouphrie deficit is 2,380 XP. A second character has different completed quests, experience and lamp choices and receives a different projection.
- The catalogue test checks embedded quest IDs and names against the Windows reference snapshot. The model covers six quests in the Slayer forecast and the Lumbridge trip covers two quests.

## Development client

On 18 December 2026, the official RuneLite 1.13.10 development launch reached the game sign-in screen using `--developer-mode` and JVM assertions. A dedicated `QuestWeaver-dev` settings profile loaded the local plugin. RuneLite logged `QuestWeaver developer sidebar registered` on the AWT event thread and completed initialisation. Opening the sidebar at the sign-in screen showed QuestWeaver and its sign-in prompt.

The follow-up reached the signed-in game, where the sidebar still showed the sign-in prompt. The client log showed QuestWeaver reaching character setup. The original sidebar update returned early while either item container was unavailable, which reproduced the stale prompt in a fixture. The fixed sidebar shows the itinerary as soon as the profile is ready and reports inventory and equipment availability separately.

The live test paused before observing the bank or either handoff. The signed-in sidebar fix, NPC and object highlights, rendered map markers and guide transitions still need the [logged-in smoke test](README.md#logged-in-smoke-test). The next milestone is to complete that replay on an account with both quests unfinished and compare travel and preparation against the same bank and equipment in a quest-by-quest run.
