$ErrorActionPreference = "Stop"
Push-Location "$PSScriptRoot/../backend"
try {
    mvn -q spotless:check
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    mvn -q test
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
finally {
    Pop-Location
}

