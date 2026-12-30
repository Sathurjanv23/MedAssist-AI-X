<#
.SYNOPSIS
    Cross-platform local validation entrypoint for Windows PowerShell (5.1+ and 7+).
.EXAMPLE
    .\scripts\validate.ps1 -Target all
    .\scripts\validate.ps1 -Target backend
    .\scripts\validate.ps1 -Target frontend
    .\scripts\validate.ps1 -Target docker
#>
[CmdletBinding()]
param(
    [ValidateSet("all", "backend", "frontend", "docker")]
    [string]$Target = "all"
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot

function Invoke-Step {
    param([string]$Label, [scriptblock]$Action)
    Write-Host "==> $Label" -ForegroundColor Cyan
    & $Action
    if ($LASTEXITCODE -ne 0) {
        throw "Step failed with exit code ${LASTEXITCODE}: $Label"
    }
}

if ($Target -eq "all" -or $Target -eq "backend") {
    Push-Location (Join-Path $RepoRoot "medassist-backend")
    try {
        Invoke-Step "Backend Checkstyle & Spotless" { mvn -B -ntp checkstyle:check spotless:check }
        Invoke-Step "Backend Unit Tests" { mvn -B -ntp test }
    } finally {
        Pop-Location
    }
}

if ($Target -eq "all" -or $Target -eq "frontend") {
    Push-Location (Join-Path $RepoRoot "medassist-frontend")
    try {
        Invoke-Step "Frontend Lint" { npm run lint }
        Invoke-Step "Frontend Typecheck" { npm run typecheck }
        Invoke-Step "Frontend Unit Tests" { npm test }
        Invoke-Step "Frontend Production Build" { npm run build }
    } finally {
        Pop-Location
    }
}

if ($Target -eq "all" -or $Target -eq "docker") {
    Push-Location (Join-Path $RepoRoot "medassist-backend")
    try {
        Invoke-Step "Docker Compose Config Validation" { docker compose -f docker-compose.yml config --quiet }
    } finally {
        Pop-Location
    }
}

Write-Host "Validation succeeded for target: $Target" -ForegroundColor Green
