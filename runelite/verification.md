# RuneLite milestone verification

The branch started at `a6c2191a37ab6b6ced83af141f5743a26e7a4333`, which matched the remote `work` ref. The import commit `44be4a930e19f96712a169badbdd1e3597152946` matches the 788 upstream paths, modes and blobs after excluding the Gradle wrapper JAR. The RuneLite plugin is built and run separately from the Windows prototype.

## Automated

- `gradle -p runelite build` passed on JDK 21 and Gradle 9.7.1 with 116 tests, zero failures and zero skips.
- The replay drives the trip controller with anonymous quest and container data. It checks Cook → Fred → Cook, one guide across repeated ticks, logout cleanup, manual completion while away, an ambiguous Cook hand-in, stock Quest Helper suppression and isolation between profiles.
- The lifecycle test exercises the actual guide manager with mocked helpers. It verifies shutdown and event-bus unregistration before the replacement helper starts.
- `gradle -p runelite test --tests '*LumbridgeGuideTest'` runs the imported quest scripts with fixture progress and inventory. It verifies the Cook, Fred, egg pickup and Cook hand-in targets, the removal of previous step registrations and the cleanup of QuestWeaver markers while preserving an unrelated map marker.
- Packing tests cover current and unknown bank state, noted wool, equipped items, stackable coins, consumed wool, local gathering and an overfull inventory. The common-preparation baseline runs both orders with the same items and objectives.
- A signed-in replay checks the transition from an unresolved profile to the itinerary, then from missing item containers to a usable pack. It also verifies that the pack remains available while worn equipment is unavailable and that signing out restores the sign-in prompt.
- The replay starts a trip on a new profile without sidebar input, preserves a saved pause on a different profile and checks that withdrawal advice leads the sidebar while the bank is visible. Closing the bank clears the in-game advice even before the next trip tick.
- The Slayer fixture starts at the exact level-52 floor. Perilous Moons grants 40,000 XP and opens Shadows of Custodia. Shadows and The Heart of Darkness add 10,000 and 8,000 XP. The remaining Path of Glouphrie deficit is 2,380 XP. A second character has different completed quests, experience and lamp choices and receives a different projection.
- The catalogue test checks embedded quest IDs and names against the Windows reference snapshot. The model covers six quests in the Slayer forecast and the Lumbridge trip covers two quests.

## Development client

On 18 December 2026, the official RuneLite 1.13.10 development launch reached the game sign-in screen using `--developer-mode` and JVM assertions. A dedicated `QuestWeaver-dev` settings profile loaded the local plugin. RuneLite logged `QuestWeaver developer sidebar registered` on the AWT event thread and completed initialisation. Opening the sidebar at the sign-in screen showed QuestWeaver and its sign-in prompt.

The follow-up reached the signed-in game, where the sidebar still showed the sign-in prompt. The client log showed QuestWeaver reaching character setup. The original sidebar update returned early while either item container was unavailable, which reproduced the stale prompt in a fixture. The fixed sidebar shows the itinerary as soon as the profile is ready and reports inventory and equipment availability separately.

On the next live run, the itinerary correctly recognised that Cook's Assistant had started and showed Fred as the next stop. The old build still displayed the Cook guide because the itinerary started paused. The live bank confirmed the carried egg and correctly recommended withdrawing the banked milk and flour. The advice sat below the visible part of the sidebar. The player withdrew both items manually and clicked **Continue** once. The in-game overlay and detailed sidebar then switched to Sheep Shearer, and QuestWeaver outlined Fred and highlighted his quest dialogue option. The follow-up makes new profiles start their itinerary automatically and puts the withdrawal advice first in the sidebar and in the game overlay while the bank is open.

After Fred's dialogue, the live guide advanced to shearing, outlined nearby sheep, highlighted the spinning wheel after the player gathered wool and directed the player back to Fred after they spun 20 balls. When the Sheep Shearer completion scroll appeared, QuestWeaver had already switched the game overlay and sidebar to the Cook's Assistant hand-in. On completing Cook's Assistant, the sidebar showed **Lumbridge trip complete** and the game guidance cleared. The Sheep Shearer completion scroll showed 300 coins while the imported guide lists 60.

The updated in-game bank overlay and an automatic start on a new profile still need the [logged-in smoke test](README.md#logged-in-smoke-test). Compare travel and preparation against the same bank and equipment in a quest-by-quest run before attributing any savings to the weave.

## Justiciar sidebar

- The Option C fixture review checked the current action, route markers, bank-first packing, compact controls and collapsible detailed guide. The review led to a narrower dark scrollbar, stronger active-stop treatment and shorter navigation and Hardcore World controls.
- The sidebar fixture suite drives Trip, Quests and Rewards at 225 and 190 logical pixels. Cases include searchable long quest names, a 30-stop route, live and stale bank snapshots, bank data loading, missing inventory, insufficient slots, pause and completion. It checks navigation, scroll stability on unchanged snapshots, one scrollbar and control/text bounds. Reproduce the images with [Sidebar fixtures](README.md#sidebar-fixtures).
- The full RuneLite build and JAR packaging passed on JDK 21 and Gradle 9.7.1 with 120 tests, zero failures and zero skips.
- RuneLite 1.13.10 launched the built development JAR in an isolated profile. The client registered the sidebar on the Swing event dispatch thread. The new shield, three tabs and sign-in state were visible on the game sign-in screen. Signed-in trip, packing and reward states were exercised with fixtures.
- The shield is original Java2D artwork. Game item, skill and quest sprites are served by the running client. Fixture captures exercise the fallback for unavailable item images.
