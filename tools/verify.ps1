#!/usr/bin/env pwsh
[CmdletBinding()]
param(
    [switch]$Connected,
    [switch]$Assemble
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    $changed = @(git status --porcelain --untracked-files=all 2>$null)
    $tasks = @(":app:testDebugUnitTest")
    if ($Assemble) { $tasks += ":app:assembleDebug" }
    if ($Connected) { $tasks += ":app:connectedDebugAndroidTest" }

    Write-Host "Changed files: $($changed.Count)"
    Write-Host "Verification: $($tasks -join ' ')"
    $watch = [Diagnostics.Stopwatch]::StartNew()
    cmd.exe /c ("{0} --console=plain" -f (".\gradlew.bat " + ($tasks -join " ")))
    $exit = $LASTEXITCODE
    $watch.Stop()
    Write-Host ("Verification {0} in {1:n1}s" -f $(if ($exit -eq 0) { "passed" } else { "FAILED" }), $watch.Elapsed.TotalSeconds)

    if ($exit -ne 0) { exit $exit }

    $androidTestTouched = $changed | Where-Object { $_ -match "androidTest" }
    if ($androidTestTouched -and -not $Connected) {
        Write-Host "androidTest sources changed: rerun with -Connected on a dedicated emulator/device."
    }
    if (-not $Assemble) {
        Write-Host "APK not produced. Use -Assemble for release/on-device checks."
    }
} finally {
    Pop-Location
}
