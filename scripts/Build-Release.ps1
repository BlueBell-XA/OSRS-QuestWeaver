[CmdletBinding()]
param([string]$Output = (Join-Path $PSScriptRoot '../artifacts'))
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$Output = [System.IO.Path]::GetFullPath($Output)
dotnet run --project (Join-Path $root 'Tests/Tests.csproj') --configuration Release
if ($LASTEXITCODE -ne 0) { throw 'QuestWeaver tests failed.' }
dotnet publish (Join-Path $root 'App/App.csproj') --configuration Release --runtime win-x64 --self-contained true `
  -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -p:DebugType=None --output $Output
if ($LASTEXITCODE -ne 0) { throw 'QuestWeaver publish failed.' }
$exe = Join-Path $Output 'QuestWeaver.exe'
$hash = (Get-FileHash -Algorithm SHA256 $exe).Hash.ToLowerInvariant()
Set-Content -Path (Join-Path $Output 'QuestWeaver.exe.sha256') -Value "$hash  QuestWeaver.exe" -Encoding ascii
if ($IsWindows) {
    $smokeDirectory = Join-Path ([System.IO.Path]::GetTempPath()) ("QuestWeaverSmoke-" + [guid]::NewGuid())
    New-Item -ItemType Directory $smokeDirectory | Out-Null
    try {
        $copy = Join-Path $smokeDirectory 'QuestWeaver.exe'
        Copy-Item $exe $copy
        $process = Start-Process $copy -ArgumentList '--smoke-test' -WorkingDirectory $smokeDirectory -PassThru
        if (!$process.WaitForExit(30000)) {
            $process.Kill()
            throw 'QuestWeaver smoke launch timed out.'
        }
        if ($process.ExitCode -ne 0) { throw "QuestWeaver smoke launch exited with $($process.ExitCode)." }
    } finally {
        Remove-Item -LiteralPath $smokeDirectory -Recurse -Force
    }
}
