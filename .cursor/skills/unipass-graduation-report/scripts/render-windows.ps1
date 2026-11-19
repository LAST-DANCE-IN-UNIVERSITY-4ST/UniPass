<#
  Renders every Mermaid diagram folder of the UniPass thesis into a Visual Paradigm project and PNG images.
  Run on Windows, in PowerShell, from anywhere (it finds the repo root itself):

    powershell -ExecutionPolicy Bypass -File .\.claude\skills\unipass-graduation-report\scripts\render-windows.ps1
    powershell -ExecutionPolicy Bypass -File .\.claude\skills\unipass-graduation-report\scripts\render-windows.ps1 -VpHome "C:\Program Files\Visual Paradigm CE 17.2"

  Needs: Node.js 20 or newer, and Visual Paradigm Community Edition 17.2 or newer (default install folder, or -VpHome).
  Add a folder to $jobs below when a new module gets its Mermaid files.
#>
param([string]$VpHome = "")

$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..\..\..")).Path
Set-Location $root

$node = Get-Command node -ErrorAction SilentlyContinue
if (-not $node) { throw "Node.js was not found. Install Node.js 20 or newer from https://nodejs.org and open a new PowerShell." }
Write-Host "Node $(node -v), repo $root"

$tool = ".claude/skills/unipass-graduation-report/scripts/mermaid-to-vpp.mjs"
$jobs = @(
  @{ Dir = "docs/specs/tuan-anh/uc/mermaid";  Project = "uc-thu"  },
  @{ Dir = "docs/specs/tuan-anh/uc/mermaid-do"; Project = "uc-do" },
  @{ Dir = "docs/specs/bao/uc/mermaid"; Project = "uc-bao" },
  @{ Dir = "docs/specs/db/mermaid"; Project = "db" },
  @{ Dir = "docs/specs/tuan-anh/seq/mermaid"; Project = "seq-thu" }
)

Write-Host "`n=== Database diagrams from the Flyway migrations"
node .claude/skills/unipass-graduation-report/scripts/db-diagrams.mjs docs/specs/db/mermaid
$failed = @()
foreach ($job in $jobs) {
  if (-not (Test-Path $job.Dir)) { Write-Host "SKIP $($job.Dir) (folder not found)"; continue }
  Write-Host "`n=== $($job.Project) from $($job.Dir)"
  $args = @($tool, $job.Dir, "--project", $job.Project)
  if ($VpHome) { $args += @("--vp-home", $VpHome) }
  & node @args
  if ($LASTEXITCODE -ne 0) { $failed += $job.Project }
}

Write-Host "`n=== Images"
foreach ($job in $jobs) {
  $img = Join-Path (Split-Path $job.Dir -Parent) "img"
  if (Test-Path $img) { Get-ChildItem $img -Filter *.png | ForEach-Object { Write-Host ("{0}  ({1} KB)" -f (Join-Path $img $_.Name), [math]::Round($_.Length / 1KB)) } }
}
if ($failed.Count) { Write-Host "`nFAILED: $($failed -join ', '). Read the first ERROR line above; it names the file and line to fix."; exit 1 }
Write-Host "`nDone. Open each PNG and check it before inserting it into the Google Doc."
