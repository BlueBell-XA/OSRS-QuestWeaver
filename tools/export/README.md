# Data exporter

These classes write `route.json` and `rewards.json` from the full version of QuestWeaver on `main`. They are not part of the plugin and do not compile on this branch.

To run them, compile them into the `com.questweaver.planner` package together with `main`'s classes and its test classpath, then run `com.questweaver.planner.Export <output folder>`. It takes about 15 seconds.

## Done-when checks

`Discover` adds a `done` list to steps in `route.json`. For each quest and stage it changes one varbit, varp, item or player position at a time, and records which steps the full version then drops. It needs a copy of `TripSupplies.java` from `main` whose private `available` method first calls `Log.item(id)`, compiled ahead of `main`'s classes, so it can see which items the full version asks about. Run `com.questweaver.planner.Discover <route.json> <output>`; it takes about a minute.

`Agree` then sets two of the found signals at once and compares the full version's open steps with what the checks say.
