#!/usr/bin/env pwsh
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Version,
    [switch]$Commit
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$buildFile = Join-Path $root "app/build.gradle.kts"

if ($Version -notmatch '^(\d+)\.(\d+)\.(\d+)$') {
    throw "Version must be MAJOR.MINOR.PATCH, got '$Version'"
}
$newMajor = [int]$Matches[1]
$newMinor = [int]$Matches[2]
$newPatch = [int]$Matches[3]

$text = [IO.File]::ReadAllText($buildFile)
$nameMatch = [regex]::Match($text, 'versionName\s*=\s*"(\d+)\.(\d+)\.(\d+)"')
$codeMatch = [regex]::Match($text, 'versionCode\s*=\s*(\d+)')
if (-not $nameMatch.Success -or -not $codeMatch.Success) {
    throw "versionName/versionCode not found in $buildFile"
}
$oldMajor = [int]$nameMatch.Groups[1].Value
$oldMinor = [int]$nameMatch.Groups[2].Value
$oldPatch = [int]$nameMatch.Groups[3].Value
$oldCode = [int]$codeMatch.Groups[1].Value
$oldVersion = "$oldMajor.$oldMinor.$oldPatch"

if ($newMajor -lt $oldMajor -or
    ($newMajor -eq $oldMajor -and $newMinor -lt $oldMinor) -or
    ($newMajor -eq $oldMajor -and $newMinor -eq $oldMinor -and $newPatch -le $oldPatch)) {
    throw "Version $Version does not move forward from $oldVersion"
}
if ($newMajor -gt $oldMajor -and ($newMinor -ne 0 -or $newPatch -ne 0)) {
    throw "MAJOR bump must reset MINOR and PATCH to 0 (got $Version)"
}
if ($newMajor -eq $oldMajor -and $newMinor -gt $oldMinor -and $newPatch -ne 0) {
    throw "MINOR bump must reset PATCH to 0 (got $Version)"
}
if ($newMajor -gt $oldMajor + 1 -or ($newMajor -eq $oldMajor -and $newMinor -gt $oldMinor + 1)) {
    throw "Version must not skip a MAJOR/MINOR level ($oldVersion -> $Version)"
}
if ($newMajor -eq $oldMajor -and $newMinor -eq $oldMinor -and $newPatch -gt $oldPatch + 1) {
    throw "PATCH must increase by 1 ($oldVersion -> $Version)"
}

$newCode = $oldCode + 1
$updated = (
    $text.Replace($nameMatch.Value, "versionName = `"$Version`"")
).Replace($codeMatch.Value, "versionCode = $newCode")
[IO.File]::WriteAllText($buildFile, $updated, [Text.UTF8Encoding]::new($false))

Write-Host "app/build.gradle.kts: $oldVersion ($oldCode) -> $Version ($newCode)"
if ($Commit) {
    Push-Location $root
    try {
        git add app/build.gradle.kts
        git commit -m "chore(release): 版本号 $Version（versionCode $newCode）"
        if ($LASTEXITCODE -ne 0) { throw "git commit failed" }
    } finally {
        Pop-Location
    }
} else {
    Write-Host "Version bumped without commit. Commit with:"
    Write-Host "  chore(release): 版本号 $Version（versionCode $newCode）"
}
