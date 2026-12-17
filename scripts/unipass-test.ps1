# UniPass Maven tests on Windows (same idea as scripts/unipass.sh test).
# Loads .env into this process only; does not print secret values.
#
#   .\scripts\unipass-test.ps1
#   .\scripts\unipass-test.ps1 -TestClasses "TapRideScenarioTest,RideQueryScenarioTest"
param(
    [string]$TestClasses = ""
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$ServerDir = Join-Path $Root "server"
$EnvFile = Join-Path $Root ".env"

if (-not (Test-Path $EnvFile)) {
    Write-Error ".env not found. Run: node scripts/init-env.mjs"
}

Get-Content $EnvFile | ForEach-Object {
    if ($_ -match '^\s*([^#=\s]+)\s*=\s*(.*)$') {
        $v = $matches[2].Trim().Trim('"').Trim("'")
        if ($v -ne "") {
            Set-Item -Path "env:$($matches[1])" -Value $v
        }
    }
}

if (-not $env:POSTGRES_HOST) { $env:POSTGRES_HOST = "localhost" }
if (-not $env:POSTGRES_PORT) { $env:POSTGRES_PORT = "5432" }

Push-Location $Root
$prevEap = $ErrorActionPreference
$ErrorActionPreference = "Continue"
try {
    docker compose up -d postgres 2>&1 | Out-Null
    $mapped = (docker compose port postgres 5432 2>&1) | Out-String
    if ($mapped -match ':(\d+)\s*$') {
        $env:POSTGRES_PORT = $Matches[1]
    }
}
finally {
    $ErrorActionPreference = $prevEap
    Pop-Location
}

if (-not $env:POSTGRES_USER) {
    Write-Error "POSTGRES_USER is missing after loading .env. Check $EnvFile"
}

Push-Location $ServerDir
try {
    if ($TestClasses -ne "") {
        & .\mvnw.cmd -B "-Dtest=$TestClasses" test
    }
    else {
        & .\mvnw.cmd -B test
    }
    exit $LASTEXITCODE
}
finally {
    Pop-Location
}
