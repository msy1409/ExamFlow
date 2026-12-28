# ExamFlow 系统架构

## 1. 总体结构

```mermaid
flowchart LR
    B[浏览器 / Vue 3 SPA] -->|/api| N[Nginx 或 Vite 开发代理]
    N --> A[Spring Boot 模块化单体]
    A --> M[(MySQL)]
    S[Spring 定时任务] --> A
```

后端采用 Controller、Service、Mapper、Entity、DTO、VO、Config、Exception、Common 分层。控制器只处理协议和校验，业务规则及事务位于 Service，MyBatis-Plus Mapper 访问 MySQL。

## 2. 后端模块

- `security/` 与 `config/AuthInterceptor`：JWT、BCrypt、角色注解、认证上下文。
- `service/AuthService`、`UserAdminService`：账号与用户管理。
- `service/QuestionService`、`QuestionExcelService`：题库和 Excel。
- `service/PaperService`：手动和随机组卷。
- `service/ExamService`：考试草稿、快照、发布、取消、统计。
- `service/AttemptService`：开始考试、恢复、服务端计时、答案版本保存。
- `service/AttemptLifecycleService`：用行锁执行唯一合法的交卷状态转换。
- `service/GradingService`、`GradingLeaseService`、`GradePersistenceService`：阅卷租约、幂等成绩和错题。
- `service/ExamScheduler`：过期自动交卷、中断阅卷恢复、结束考试关闭。
- `service/DashboardService`：按角色聚合真实数据库数据。

## 3. 关键一致性设计

### 发布快照

`ExamService.publish` 使用 `SELECT ... FOR UPDATE` 锁定考试，在一个事务内插入完整 `exam_questions` 并更新状态。任何插入失败会回滚全部快照和状态。

### 交卷与阅卷

交卷事务先锁 `attempts` 行并条件转换 `IN_PROGRESS → GRADING`。提交后由阅卷服务获取带过期时间的租约。阅卷事务再次校验状态和租约令牌，计算成绩、生成错题、插入唯一成绩并更新为 `GRADED`。进程中断会留下可识别的过期租约，由定时任务重试。

### 取消协调

取消先锁考试行，再条件更新未结束的答题记录。交卷持有答题记录行锁时，取消会等待并根据已提交状态决定是否可取消。`GRADING/GRADED` 等已经合法提交的记录不会被取消撤销。

### 答案并发

每个答案行保存 `answer_version`。保存 SQL 以 `WHERE id=? AND answer_version=?` 条件更新并原子递增版本；冲突请求返回 409 和最新答案。

## 4. 前端结构

- Pinia：登录会话。
- Vue Router：按角色限制路由。
- Axios：JWT 注入、401 处理、统一错误。
- Element Plus：表单、表格和反馈。
- ECharts：真实仪表盘图表。
- Playwright：通过本机 Edge 执行浏览器闭环。

## 5. 部署结构

Nginx 托管构建后的静态资源并将 `/api`、Swagger 资源代理至后端。后端容器等待 MySQL 健康后启动并执行 Flyway 迁移。MySQL 数据存放在命名数据卷 `examflow_mysql_data`。

