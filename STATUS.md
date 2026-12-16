# QuestWeaver working status

Work is on the assigned branch. The Hub currently pins Character Export at
0386dccc0a9f200127ac8180bf231a799a06e514. Its source was checked for the JSON
envelopes and container semantics. The public OSRS Wiki API returned HTTP 403
from the cloud environment, including a retry outside the shell sandbox.

Implemented a WPF app, standalone .NET planning core, local Character Export
reader, per-folder persistence, Wiki refresh/cache, fixture runner and Windows CI.
The offline RuneLite index has 221 entries. Local overrides cover 21 quests.
The rest remain guide fallbacks or unclassified until the Wiki confirms membership.
The Wiki proxy still returns HTTP 403. Windows execution, scaling and live RuneLite
checks need an external Windows session. See README for the smallest smoke test.

Core validation passed 31 checks. Early fixture: 15 vs 19 trips, 1 vs 1 banks,
237 vs 261 modelled minutes, 209 unresolved entries. Advanced: 25 vs 30 trips,
7 vs 7 banks, 768 vs 810 minutes, 189 unresolved entries. Estimated minutes
exclude unmodelled quest work and do not establish whole-cape training savings.
