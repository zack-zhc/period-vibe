$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    git config core.hooksPath tools/git-hooks
    if ($LASTEXITCODE -ne 0) { throw "git config failed" }
    Write-Host "commit-msg hook active: core.hooksPath = tools/git-hooks"
} finally {
    Pop-Location
}
