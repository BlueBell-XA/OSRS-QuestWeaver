# Data exporter

These classes write `route.json` and `rewards.json` from the full version of QuestWeaver on `main`. They are not part of the plugin and do not compile on this branch.

To run them, compile them into the `com.questweaver.planner` package together with `main`'s classes and its test classpath, then run `com.questweaver.planner.Export <output folder>`. It takes about 15 seconds.
