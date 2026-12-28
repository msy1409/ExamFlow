param(
    [string]$Output = ".\examflow-backup-$(Get-Date -Format 'yyyyMMdd-HHmmss').sql",
    [string]$Database = "examflow"
)

$ErrorActionPreference = "Stop"
if (-not $env:MYSQL_PWD) {
    throw "请先为当前终端设置 MYSQL_PWD，不要把密码写在脚本或命令行参数中。"
}

& mysqldump --single-transaction --routines --triggers --default-character-set=utf8mb4 -u root $Database > $Output
if ($LASTEXITCODE -ne 0) {
    throw "数据库备份失败，退出码 $LASTEXITCODE"
}
Write-Output "备份已写入 $Output"
