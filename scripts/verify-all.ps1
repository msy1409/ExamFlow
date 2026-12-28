$ErrorActionPreference = "Stop"

& "$PSScriptRoot/check-consistency.ps1"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& "$PSScriptRoot/check-database.ps1"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& "$PSScriptRoot/check-backend.ps1"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& "$PSScriptRoot/check-frontend.ps1"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Output "All executable checks passed. Unverified environment-specific gates must still be reviewed in docs/PROJECT_PROGRESS.md."

