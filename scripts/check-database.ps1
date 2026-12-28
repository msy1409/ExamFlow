param(
    [string]$Server = "127.0.0.1",
    [int]$Port = 3306,
    [string]$Username = "root"
)

$ErrorActionPreference = "Stop"
python "$PSScriptRoot/check_database.py"
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if (-not $env:MYSQL_PWD) {
    Write-Output "SKIPPED real MySQL migration execution: MYSQL_PWD is not set"
    Write-Output "Static migration checks passed; real MySQL verification is NOT claimed."
    exit 0
}

$schema = "examflow_migration_check"
& mysql --protocol=tcp -h $Server -P $Port -u $Username -e "DROP DATABASE IF EXISTS $schema; CREATE DATABASE $schema CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"
if ($LASTEXITCODE -ne 0) { throw "Failed to create isolated migration check database" }

try {
    Get-ChildItem -LiteralPath "$PSScriptRoot/../database/migrations" -Filter "*.sql" |
        Sort-Object Name |
        ForEach-Object {
            Get-Content -LiteralPath $_.FullName -Raw -Encoding UTF8 |
                mysql --protocol=tcp -h $Server -P $Port -u $Username $schema
            if ($LASTEXITCODE -ne 0) { throw "Migration failed: $($_.Name)" }
        }
    $tableCount = & mysql --protocol=tcp -h $Server -P $Port -u $Username -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$schema';"
    if ([int]$tableCount -lt 10) { throw "Expected at least 10 schema tables, found $tableCount" }
    Write-Output "Real MySQL migration verification passed: $tableCount tables in isolated schema $schema"
}
finally {
    if ($env:MYSQL_PWD) {
        & mysql --protocol=tcp -h $Server -P $Port -u $Username -e "DROP DATABASE IF EXISTS $schema;" | Out-Null
    }
}

