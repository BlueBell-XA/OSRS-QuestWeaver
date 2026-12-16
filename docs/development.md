# Building and testing QuestWeaver

Run `pwsh -File scripts/Build-Release.ps1` with the .NET 10 SDK. The script runs the core checks and publishes `QuestWeaver.exe` and `QuestWeaver.exe.sha256` to `artifacts`. On Windows it also launches a copy of the EXE from an isolated directory and checks that the anonymous demo renders. The Windows GitHub Actions workflow uploads both files.

To check public catalogue discovery, run `dotnet run --project Tests -- --live-wiki`. See [quest data and sources](../Data/README.md) for attribution and coverage.

## Check Windows and RuneLite

1. On a standard Windows x64 account without a separately installed .NET runtime, copy only the EXE into an empty folder and launch it.
2. Choose **Try demo** and verify that **Next Trip** contains stops and supplies. Check the window at 100% and 150% Windows scaling.
3. Connect a real Character Export folder. Check the export timestamps, record a checkpoint, and refresh after an in-game export update. Verify that the remaining route advances and the checkpoint is preserved.

The CI smoke launch checks a copy of the executable on the CI runner. Use a clean Windows PC and a live RuneLite session for the remaining checks.
