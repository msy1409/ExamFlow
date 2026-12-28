# 数据库

- `migrations/` 是数据库结构的唯一权威来源，由 Flyway 按版本顺序执行。
- `seeds/demo-data.sql` 只用于本地演示或验收环境，包含 `admin`、`teacher`、`student` 三个账号。
- 测试数据必须由测试夹具创建，不得写入演示库或迁移脚本。

演示账号密码见项目 README。任何非本地环境都应替换演示账号和密码。

备份：

```bash
mysqldump --single-transaction --routines --triggers -u examflow -p examflow > examflow-backup.sql
```

恢复前应停止应用写流量并确认目标数据库：

```bash
mysql -u examflow -p examflow < examflow-backup.sql
```
