# Requires the agent gate file. Missing file = allow (no task open).
$ErrorActionPreference = "Stop"
$raw = [Console]::In.ReadToEnd()
if ([string]::IsNullOrWhiteSpace($raw)) { $raw = "" }

function Allow {
  Write-Output '{"permission":"allow"}'
  exit 0
}

function Deny([string]$message) {
  $payload = @{
    permission    = "deny"
    user_message  = $message
    agent_message = $message
  } | ConvertTo-Json -Compress
  Write-Output $payload
  [Console]::Error.WriteLine($message)
  exit 2
}

$gatePath = Join-Path (Get-Location) ".cursor\agent-gate.json"
if (-not (Test-Path -LiteralPath $gatePath)) { Allow }

$gate = Get-Content -LiteralPath $gatePath -Raw | ConvertFrom-Json
$step = [int]($gate.step)
$approved = [int]($gate.approvedThrough)
$waiting = [bool]($gate.awaitingApproval)

$blob = $raw.ToLowerInvariant()
$isTest = $blob -match "pytest|mvn(\.cmd)?\s+test|mvnw(\.cmd)?\s+test|gradle\s+test|gradlew(\.cmd)?\s+test|npm\s+test|pnpm\s+test|jest|vitest|playwright|go\s+test|dotnet\s+test"
$isCodeWrite = $blob -match "src[\\/]|[\\/]test|tests[\\/]|backend[\\/]|frontend[\\/]|app[\\/]|web[\\/]|api[\\/]|server[\\/]" -and $blob -match "write|strreplace|edit|apply_patch"
$isCommit = $blob -match "git\s+commit|git\s+push"
$isGitAdd = $blob -match "git\s+add"

if ($isCommit) {
  Deny "Do not commit or push. Give the human the message '<jira-key>: description' and leave the commit to them."
}
if ($isGitAdd -and ($waiting -or $approved -lt 4)) {
  Deny "Step 4 (tests) is not accepted yet. Do not stage files."
}
if ($waiting -and ($isCodeWrite -or $isTest)) {
  Deny "Step $step is waiting for approval. Reply 'approve $step' or 'dong y buoc $step' before editing code or running tests."
}
if ($isCodeWrite -and $approved -lt 2) {
  Deny "Step 2 (plan and test cases) is not approved. Do not edit code."
}
if ($isTest -and $approved -lt 3) {
  Deny "Step 3 (code review) is not approved. Do not run tests."
}
Allow
