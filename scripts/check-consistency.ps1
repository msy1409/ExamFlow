$ErrorActionPreference = "Stop"

python "$PSScriptRoot/check_openapi.py"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
python "$PSScriptRoot/generate_openapi_types.py" --check
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
python "$PSScriptRoot/check_database.py"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
python "$PSScriptRoot/check_secrets.py"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Write-Output "Consistency checks passed: OpenAPI, generated TypeScript, database naming/isolation and secrets."

