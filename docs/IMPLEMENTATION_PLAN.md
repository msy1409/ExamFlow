# ExamFlow 实施计划与状态

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| 0 | 环境、Git、目录、架构、数据库和权威契约 | 已完成 |
| 1 | Spring Boot、JWT、BCrypt、异常、Flyway、MyBatis-Plus | 已完成 |
| 2 | 注册、登录、资料、密码、用户角色与启用状态 | 已完成 |
| 3 | 题库 CRUD、分页筛选、Excel、手动/随机组卷 | 已完成 |
| 4 | 考试草稿、指定学生、发布快照、取消、关闭 | 已完成 |
| 5 | 开始、恢复、服务端计时、版本保存、断网重试、交卷 | 已完成 |
| 6 | 自动阅卷、唯一成绩、租约恢复、成绩、统计、错题 | 已完成 |
| 7 | 三角色真实数据仪表盘与 ECharts | 已完成 |
| 8 | Vue 页面、前后端联调、权限与状态反馈 | 已完成并在 Edge 验证 |
| 9 | 单元、MySQL、并发、定时、浏览器 E2E、安全扫描 | 已完成；Testcontainers 已在 Docker 虚拟机真实通过 |
| 10 | Docker、Nginx、CI、README、许可证、截图 | Docker 已真实部署；私有 GitHub 仓库与远程 Actions 已验收成功 |
| 11 | 正确性、性能、安全、可维护性与 UI 审查 | 已完成本轮审查；残余项已披露 |

## 环境说明

- Docker Compose 构建、启动、MySQL 8.4.5、Flyway 与 Testcontainers 已在 VirtualBox Ubuntu 虚拟机中实际执行。
- 宿主机没有 Docker CLI，直接宿主执行 Maven 时 Testcontainers 会跳过；虚拟机或 CI 环境中启用。
- 私有 GitHub 仓库与远程 GitHub Actions 已执行成功；本地与远程门禁均已验证。

