# Data exporter

These tools write the plugin's data files. Run them from a checkout of `main`, whose classes and test classpath they need.

These classes write `route.json` and `rewards.json` from the full version of QuestWeaver on `main`. They are not part of the plugin and do not compile on this branch.

To run them, compile them into the `com.questweaver.planner` package together with `main`'s classes and its test classpath, then run `com.questweaver.planner.Export <output folder>`. It takes about 15 seconds.

## Done-when checks

`Discover` adds a `done` list to steps in `route.json`. For each quest and stage it changes one varbit, varp, item or player position at a time, and records which steps the full version then drops. It needs a copy of `TripSupplies.java` from `main` whose private `available` method first calls `Log.item(id)`, compiled ahead of `main`'s classes, so it can see which items the full version asks about. Run `com.questweaver.planner.Discover <route.json> <output>`; it takes about a minute.

`Agree` then sets two of the found signals at once and compares the full version's open steps with what the checks say.

## Quest Helper guides

`QhWalk` loads Quest Helper's guides from `main` the way Quest Helper's own tests do (compile it with `main`'s `MockedTest` and `MockedTestBase` from `runelite/src/test`). For each quest it writes the guide's steps per progress value, in the guide's sidebar order, with the condition Quest Helper uses to pick each step and the order it tests them in. Conditions on nearby NPCs, objects, ground items, widgets, messages and dialogue become watcher checks. The guide's own settings and choices, which never ask the game, become their default answer. The few it still cannot express are marked `unknown`. Run `com.questhelper.QhWalk <guides.json> <QUEST,QUEST,...>`.

`merge_guides.py <route.json> <guides.json> <out.json>` adds those guides to `route.json` and links each step to the guide step at its place, so the step counts as done once the guide moves past it.

`QhAgree` sets random game values and items, then compares each converted condition with Quest Helper's own answer (99.82% agree on 44,652 states; the rest are in Heroes' Quest and Murder Mystery).
