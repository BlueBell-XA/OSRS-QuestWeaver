[CmdletBinding()]
param([string]$Output = (Join-Path $PSScriptRoot '../artifacts'))
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$Output = [System.IO.Path]::GetFullPath($Output)
dotnet run --project (Join-Path $root 'Tests/Tests.csproj') --configuration Release
if ($LASTEXITCODE -ne 0) { throw 'QuestWeaver tests failed.' }

$outputDirectory = (New-Item -ItemType Directory -Path $Output -Force).FullName
$stageName = '.questweaver-build-' + [guid]::NewGuid().ToString('N')
$stage = (New-Item -ItemType Directory -Path (Join-Path $outputDirectory $stageName)).FullName
try {
    $publish = Join-Path $stage 'publish'
    dotnet publish (Join-Path $root 'App/App.csproj') --configuration Release --runtime win-x64 --self-contained true `
      -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -p:DebugType=None --output $publish
    if ($LASTEXITCODE -ne 0) { throw 'QuestWeaver publish failed.' }
    $exe = Join-Path $publish 'QuestWeaver.exe'
    $hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $exe).Hash.ToLowerInvariant()
    if ($IsWindows) {
        $smokeDirectory = (New-Item -ItemType Directory -Path (Join-Path $stage 'portable')).FullName
        $extraction = (New-Item -ItemType Directory -Path (Join-Path $stage 'bundle')).FullName
        $emptyRuntime = (New-Item -ItemType Directory -Path (Join-Path $stage 'runtime')).FullName
        $copy = Join-Path $smokeDirectory 'QuestWeaver.exe'
        Copy-Item -LiteralPath $exe -Destination $copy
        if ((Get-FileHash -Algorithm SHA256 -LiteralPath $copy).Hash.ToLowerInvariant() -ne $hash) {
            throw 'The smoke copy does not match the published executable.'
        }

        $startup = [System.Diagnostics.ProcessStartInfo]::new($copy, '--smoke-test')
        $startup.UseShellExecute = $false
        $startup.WindowStyle = [System.Diagnostics.ProcessWindowStyle]::Hidden
        $startup.WorkingDirectory = $smokeDirectory
        $startup.Environment['DOTNET_BUNDLE_EXTRACT_BASE_DIR'] = $extraction
        $startup.Environment['DOTNET_ROOT'] = $emptyRuntime
        $startup.Environment['DOTNET_ROOT_X64'] = $emptyRuntime
        $startup.Environment['PATH'] = [Environment]::SystemDirectory
        foreach ($name in 'DOTNET_ADDITIONAL_DEPS', 'DOTNET_SHARED_STORE', 'DOTNET_STARTUP_HOOKS') {
            [void]$startup.Environment.Remove($name)
        }
        $process = [System.Diagnostics.Process]::Start($startup)
        try {
            if (!$process.WaitForExit(30000)) {
                $process.Kill()
                $process.WaitForExit()
                throw 'QuestWeaver smoke launch timed out.'
            }
            if ($process.ExitCode -ne 0) { throw "QuestWeaver smoke launch exited with $($process.ExitCode)." }
            Write-Output 'Portable smoke passed with fresh native extraction and empty .NET lookup directories.'
        } finally {
            $process.Dispose()
        }
    }
    $checksum = Join-Path $stage 'QuestWeaver.exe.sha256'
    Set-Content -LiteralPath $checksum -Value "$hash  QuestWeaver.exe" -Encoding ascii
    Move-Item -LiteralPath $exe -Destination (Join-Path $outputDirectory 'QuestWeaver.exe') -Force
    Move-Item -LiteralPath $checksum -Destination (Join-Path $outputDirectory 'QuestWeaver.exe.sha256') -Force
} finally {
    $resolvedStage = Get-Item -LiteralPath $stage -Force
    if ($resolvedStage.FullName -ne $stage -or $resolvedStage.Parent.FullName -ne $outputDirectory -or
        $resolvedStage.Name -ne $stageName -or ($resolvedStage.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw "Build scratch directory changed unexpectedly. Left it at $stage."
    }
    if (Get-ChildItem -LiteralPath $resolvedStage.FullName -Force -Recurse -Attributes ReparsePoint |
        Select-Object -First 1) {
        throw "Build scratch directory contains a link. Left it at $stage."
    }
    Remove-Item -LiteralPath $resolvedStage.FullName -Force -Recurse
}
