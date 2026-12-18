# Building and testing QuestWeaver

Run `pwsh -File scripts/Build-Release.ps1` with the .NET 10 SDK. Pass `-Output artifacts/next` to keep a previous candidate available for testing. The script runs the core checks and stages a single-file Windows x64 build. On Windows it launches a SHA-256-matched copy of the EXE from an isolated directory with an empty native extraction cache and empty .NET lookup directories. The smoke test checks bundled runtime loading, all four tabs at 640 × 480 and 1280 × 800 logical pixels, Per-Monitor V2 DPI awareness, profile switching, checkpoint persistence and watched quest and bank updates. A fresh window reads the saved selection, then restores its route and checkpoint after an explicit connection. After verification, the script moves `QuestWeaver.exe` and `QuestWeaver.exe.sha256` to the output directory, which defaults to `artifacts`. The Windows GitHub Actions workflow uploads both files.

The packaged smoke test also checks that startup can produce a demo route while a Wiki refresh is pending. A simulated connection failure keeps a usable cache. A damaged cache and an invalid index response leave the bundled route available.

The export watcher smoke replaces the connected folder at the same path and checks that the saved checkpoint survives. A separate case detaches the watchers during an inventory write and verifies that periodic reconciliation reads the export and reconnects. QuestWeaver reconciles the connected exports every 30 seconds while running. The smoke also replays a second login within one RuneLite session. The older bank stops authorising withdrawals until a new bank export arrives.

To check public catalogue discovery, run `dotnet run --project Tests -- --live-wiki`. To generate a replacement snapshot, add `--write-catalogue artifacts/wiki-live.json`. Review its added or removed titles and coverage before replacing `Data/wiki-index.json`. See [quest data and sources](../Data/README.md) for attribution.

## Check Windows and RuneLite

1. On a standard Windows x64 account without a separately installed .NET runtime, copy only the EXE into an empty folder and launch it.
2. Choose **Try demo** and verify that **Next Trip** contains stops and supplies. Check the window at 100% and 150% Windows scaling.
3. Follow **Setup** to install or enable Character Export. Sign into RuneLite, open the bank and click **Sync Available** in the plugin panel. Verify QuestWeaver finds the character without browsing. If RuneLite uses a custom location, use **Open Folder** in the plugin panel and paste the displayed path into QuestWeaver. Choose **Connect character**.
4. Check the file timestamps and **Next Trip**. Record one non-final stop, finish a quest or change inventory in RuneLite, then verify that the automatic update changes the remaining route and retains the checkpoint. If **Next Trip** shows **Resume**, use **Choose checkpoint** to find the checkpoint picker for that quest. Use an actual export without copying it into the project.

The CI smoke launch checks a copy of the executable on the CI runner. Use a clean Windows PC and a live RuneLite session for the remaining checks.

For an automated preview on an existing display, launch the published EXE with `--smoke-test --smoke-preview` from a writable preview folder. In the process environment set `QUESTWEAVER_SMOKE_MONITOR` to the physical desktop X and Y coordinates of a point inside the monitor, followed by its expected DPI, all separated by commas. Use 96 for 100% or 144 for 150%. The smoke run moves only its test window, checks the Windows and WPF DPI, and writes the four tab previews for each window size to the working directory.

The Route comparison reports savings only when replay accepts both forecasts and they cover the same checkpoints, including partial quest progress. Each total includes estimated training, travel, banking, GE and passive wait time. Guide-only quests and time spent sourcing other supplies fall outside the forecast.

Training estimates use per-character XP/hour settings with a 30,000 XP/hour default. The planner applies the selected rates to the time remaining after known rewards and to the time avoided by choosing a flexible reward. The feasibility replay verifies both the XP gap and its duration.

The Next Trip reward estimate can show follow-up guide quests when earlier projected XP, quest points or completion satisfy their known requirements. Each stage checks its gates before applying rewards. The projected stages remain advisory and the live trip still uses fresh RuneLite exports.
