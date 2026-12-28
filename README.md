# ExamFlow

ExamFlow 是一个轻量级、可自部署、可二次开发的在线考试系统。它面向学校、培训机构和教学组织，第一版聚焦单选、多选、判断题，提供从题库、组卷、发布、在线答题、自动保存、交卷、自动阅卷到成绩、错题和统计的完整闭环。

![清理后真实部署中的用户管理页面](docs/screenshots/release-clean-admin-users.png)

> 上图由本机 Edge 在清空 E2E/联调夹具、仅保留三个演示账号的真实部署中截取，不是静态设计稿或手机套壳。

## 核心功能

- 三类角色：`ADMIN`、`TEACHER`、`STUDENT`
- JWT 认证、BCrypt 密码、后端角色与资源归属校验
- 题库 CRUD、分页筛选、Excel 导入导出和错误行反馈
- 手动组卷、事务性随机组卷和缺题明细
- 考试草稿、指定学生、发布快照、取消与关闭
- 服务端截止时间、按题自动保存、刷新恢复、断网待同步提示
- 答案版本条件更新与 409 冲突反馈
- 幂等交卷、唯一正式成绩、自动阅卷
- 数据库阅卷租约、过期任务恢复和有限重试
- 考试成绩、逐题详情、错题本与 ECharts 真实统计
- 统一 SaaS 视觉设计系统、分组导航、响应式三角色工作台和专业化数据看板
- 共享表格/卡片骨架屏、空状态、错误重试、低饱和状态标签与收敛后的行内操作
- Docker Compose、Nginx、健康检查、Flyway 和 CI

## 技术栈

| 模块 | 技术 |
| --- | --- |
| 后端 | Java 21、Spring Boot 3.5.7、MyBatis-Plus 3.5.14 |
| 认证 | JJWT 0.12.6、Spring Security Crypto BCrypt |
| 数据库 | MySQL 8.4（目标镜像）、Flyway、Testcontainers 2.0.5 |
| 前端 | Vue 3.5、TypeScript 5.9、Vite 6、Element Plus、ECharts |
| 测试 | JUnit 5、Maven、Playwright、真实 MySQL 并发脚本 |
| 部署 | Docker Compose、Nginx |

完整版本和验证范围见 [docs/TECH_STACK.md](docs/TECH_STACK.md)。

## 系统架构

```text
Vue 3 SPA
   │ /api
   ▼
Nginx / Vite proxy
   │
   ▼
Spring Boot 模块化单体 ── MyBatis-Plus ── MySQL
   │
   └─ Spring 定时任务：超时交卷、阅卷恢复、考试关闭
```

发布考试时，`exam_questions` 固化题目内容、选项、答案、解析、分值和顺序。答题、阅卷、成绩与错题均读取该快照，题库后续修改不会改变历史考试。

## 数据库设计

数据库结构由 `database/migrations/` 中的 Flyway 迁移唯一管理，主要业务表如下：

| 表 | 职责 |
| --- | --- |
| `users` | 管理员、教师、学生账号与启用状态 |
| `questions` | 当前题库，支持软删除 |
| `papers` / `paper_questions` | 试卷头、题目、分值与顺序 |
| `exams` / `exam_students` | 考试窗口、状态、指定参加学生 |
| `exam_questions` | 发布时生成的不可变题目快照 |
| `attempts` | 每名学生每场考试的唯一参与记录与服务端截止时间 |
| `attempt_answers` | 每题作答、结果和乐观锁版本 |
| `grades` | 每份参与记录的唯一正式成绩与逐题明细 |
| `wrong_questions` | 与考试快照关联的个人错题 |
| `audit_logs` | 发布、取消等管理操作审计 |

核心唯一约束包括 `(exam_id, student_id)`、`(attempt_id, question_id)`、`attempt_id`（成绩）和 `(attempt_id, question_id)`（错题）。完整字段、索引和不变量见 [数据库设计](docs/DATABASE_DESIGN.md)。

## 核心业务流程

1. **题库准备**：教师创建单选、多选或判断题，也可用 Excel 批量导入；错误行会返回行号和原因。
2. **组卷**：手动选题并设置分值，或按分类、题型、难度、数量、单题分值随机抽题。随机组卷在单事务内执行，缺题时整体失败。
3. **发布考试**：教师设置时间窗口、时长和参加学生。发布时复制完整题目快照，快照与 `PUBLISHED` 状态原子提交。
4. **在线答题**：学生开始考试时由服务端计算 `deadline_at`；答案按题自动保存，每次更新原子递增版本号。
5. **异常恢复**：刷新后从服务端恢复答案与截止时间；断网答案只标记为本地待同步；多标签页版本冲突会载入最新服务端版本。
6. **交卷阅卷**：行锁确保首次合法交卷冻结答案；自动阅卷写入唯一成绩和错题；重复或并发交卷返回同一成绩。
7. **结果查询**：学生查看自己的成绩、逐题快照与错题；教师查看参与的统计、交卷和成绩；管理员查看全局数据。

## 项目目录

```text
ExamFlow/
├── backend/                 Spring Boot 后端与单元测试
├── frontend/                Vue 3 前端、Playwright
├── database/
│   ├── migrations/          Flyway 唯一结构来源
│   ├── seeds/               本地演示账号
│   └── README.md
├── contracts/openapi.yaml   HTTP API 权威契约
├── docs/                    产品、架构、安全、进度与验收文档
├── scripts/                 API、并发、一致性与备份脚本
├── .github/workflows/ci.yml
├── docker-compose.yml
├── backend/Dockerfile
├── frontend/Dockerfile
└── .env.example
```

## 环境要求

- Java 21
- Maven 3.9.x
- Node.js 22 LTS（npm 随 Node 安装）
- MySQL 8.4（本工程同时在真实 MySQL 8.0.43 上完成联调）
- Git
- Docker + Docker Compose（仅容器方式需要）
- Playwright 使用已安装的 Microsoft Edge，无需额外下载浏览器

## 本地启动

先获取代码：

```bash
git clone https://github.com/msy1409/ExamFlow.git
cd ExamFlow
```

### 1. 创建专用数据库

不要复用其他项目数据库。以有建库权限的 MySQL 账号执行：

```sql
CREATE DATABASE examflow
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

### 2. 设置后端环境变量

Linux/macOS：

```bash
export DB_HOST=127.0.0.1
export DB_PORT=3306
export DB_NAME=examflow
export DB_USERNAME=examflow
export DB_PASSWORD='替换为强密码'
export JWT_SECRET='至少32字节的随机密钥，不要使用示例值'
export CORS_ALLOWED_ORIGINS='http://localhost:5173,http://127.0.0.1:5173'
```

PowerShell：

```powershell
$env:DB_HOST='127.0.0.1'
$env:DB_PORT='3306'
$env:DB_NAME='examflow'
$env:DB_USERNAME='examflow'
$env:DB_PASSWORD='替换为强密码'
$env:JWT_SECRET='至少32字节的随机密钥，不要使用示例值'
$env:CORS_ALLOWED_ORIGINS='http://localhost:5173,http://127.0.0.1:5173'
```

### 3. 启动后端

在项目根目录执行：

```bash
mvn -pl backend spring-boot:run
```

Flyway 会自动读取 `database/migrations/`，首次启动从空库创建全部表。如果当前工作目录不同，设置：

```bash
export EXAMFLOW_MIGRATIONS_DIR=filesystem:/absolute/path/to/ExamFlow/database/migrations
```

后端：`http://localhost:8080`  
Swagger UI：`http://localhost:8080/swagger-ui.html`  
健康检查：`http://localhost:8080/actuator/health`

### 4. 写入演示账号

仅在本地演示/验收环境执行：

```bash
mysql --default-character-set=utf8mb4 -u examflow -p examflow < database/seeds/demo-data.sql
```

PowerShell 可使用：

```powershell
Get-Content -Raw database/seeds/demo-data.sql | mysql --default-character-set=utf8mb4 -u examflow -p examflow
```

### 5. 启动前端

```bash
cd frontend
npm ci
npm run dev
```

访问 `http://localhost:5173`。Vite 默认将 `/api` 代理到 `http://127.0.0.1:8080`；连接其他本地或虚拟化部署入口时，可通过 `VITE_API_PROXY_TARGET` 覆盖代理目标。

## 演示账号

以下账号由 `database/seeds/demo-data.sql` 实际写入，密码为本地演示用途：

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `Admin123!` |
| 教师 | `teacher` | `Teacher123!` |
| 学生 | `student` | `Student123!` |

这些密码只用于本地首次演示。任何可被他人访问的部署都必须在启用前为三个账号分别设置随机强密码，并同时替换数据库密码和 JWT 密钥。真实 `.env`、`.runtime/`、部署凭据和数据库卷均已由 `.gitignore` 排除，不得提交到 Git。

## Docker 部署

1. 复制环境模板并填写强密码与随机 JWT 密钥：

   ```bash
   cp .env.example .env
   ```

   `MYSQL_PASSWORD`、`MYSQL_ROOT_PASSWORD` 和 `JWT_SECRET` 必须使用独立生成的值。`.env` 已被 Git 忽略，不要提交真实配置。

2. 在 Docker 所在机器或虚拟机中执行：

   ```bash
   docker compose up -d --build
   ```

3. 查看服务状态：

   ```bash
   docker compose ps
   docker compose logs -f backend
   ```

4. 访问：
   - 应用：`http://localhost/`
   - Swagger：`http://localhost/swagger-ui.html`

Compose 使用 MySQL 健康检查控制后端启动顺序，后端再等待数据库可用并运行 Flyway。数据保存在 `examflow_mysql_data` 卷。演示账号不会由容器自动写入，需要在首次启动后显式执行种子。

容器首次启动后写入演示账号时必须显式指定 UTF-8，避免中文姓名乱码：

```bash
docker compose exec -T mysql sh -c \
  'mysql --default-character-set=utf8mb4 -u root -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' \
  < database/seeds/demo-data.sql
```

首次导入后应立即更换三个演示账号的密码；公开的种子密码不得用于公网部署。

### 参考部署验收记录

项目已在真实 Linux Docker 环境中完成以下验证，详细记录见 [项目进度](docs/PROJECT_PROGRESS.md)：

- Docker Engine 29.8.1、Docker Compose v5.5.0。
- MySQL 8.4.5、Spring Boot 3.5.7、Nginx 1.27.5 三个容器均为 `healthy`。
- Flyway 从空库成功应用 `V1__baseline.sql`，创建 12 张业务表和版本历史表。
- 在部署环境中完成 39 项真实 API 检查、29 项并发与恢复检查，以及管理员、教师、学生共 3 项 Edge E2E。
- Testcontainers 2.0.5 在 Docker 虚拟机中启动独立 MySQL 8.4.5，Flyway 迁移与唯一成绩约束测试 1/1 通过，无跳过。
- 数据库继续使用独立卷 `examflow_mysql_data`，不与其他项目共享。

Compose 与应用配置不依赖本机私有路径；可按实际网络环境配置 Maven、npm 或容器镜像源。

### 前端构建与交付说明

标准部署方式是执行 `docker compose build frontend`，由 `frontend/Dockerfile` 在 Node 22 阶段运行类型检查和生产构建。GitHub Actions 的 Linux runner 可直接按此流程构建。

在本次 VirtualBox 共享 CPU 环境中，源码构建阶段的 `vue-tsc` 约耗时 9 分半，连同镜像元数据和导出，单次 Compose 构建可能达到 15–20 分钟。最后一轮移动端样式微调在完成本地 lint、类型检查、格式检查和生产构建后，将这份经过相同检查的 `dist` 打成 Nginx 镜像用于立即部署；虚拟机中的源码也已同步。项目 Dockerfile 未改变，后续执行 `docker compose build frontend` 仍会从最终源码完整复现，只是需要预留上述构建时间。

## 数据库备份与恢复

备份当前终端需先安全设置 `MYSQL_PWD`：

```powershell
.\scripts\backup.ps1 -Database examflow
```

或直接执行：

```bash
mysqldump --single-transaction --routines --triggers -u examflow -p examflow > examflow-backup.sql
```

恢复前停止写入并确认目标是专用数据库：

```bash
mysql -u examflow -p examflow < examflow-backup.sql
```

## 测试与验证

GitHub Actions 已在公开仓库 `msy1409/ExamFlow` 真实运行成功：
[CI run 52232319216](https://github.com/msy1409/ExamFlow/actions/runs/52232319216)。
其中后端测试步骤包含 Testcontainers 独立 MySQL 8.4.5，不是宿主机的条件跳过结果。

### 后端单元测试

```bash
cd backend
mvn test
```

有 Docker 时，`MySqlMigrationTest` 会通过 Testcontainers 启动隔离的 MySQL 8.4.5，验证迁移与唯一成绩约束。没有 Docker 时该测试明确跳过，不会伪报通过。

### 前端检查

```bash
cd frontend
npm run lint
npm run typecheck
npm run format:check
npm run build
```

### 真实 API 闭环

后端已启动、演示种子已写入：

```powershell
.\scripts\verify-api.ps1
```

该脚本验证创建题目、组卷、发布快照、开始、保存、版本冲突、非法选项、恢复、交卷、阅卷、幂等、错题、权限和仪表盘。

### 真实 MySQL 并发与恢复

先为当前专用测试终端设置 `MYSQL_PWD`，然后：

```powershell
.\scripts\verify-concurrency.ps1
```

该脚本验证并发答案版本、并发交卷、取消/交卷竞争、自动交卷、过期阅卷租约恢复和唯一成绩。

### 浏览器 E2E

后端已启动且演示账号存在：

```bash
cd frontend
npx playwright test
```

测试默认使用 README 中的本地演示密码。若部署环境已轮换账号密码，可分别设置 `EXAMFLOW_ADMIN_PASSWORD`、`EXAMFLOW_TEACHER_PASSWORD`、`EXAMFLOW_STUDENT_PASSWORD`，并通过 `EXAMFLOW_BASE_URL` 指向实际部署地址。

测试使用本机 Edge，覆盖学生登录、进入考试、断网保存失败反馈、恢复重试、刷新恢复答案、交卷、阅卷和成绩页，并生成真实截图。

Playwright 会创建用户、题目、试卷和考试夹具。发布或截图前应使用专用测试库，或在验证结束后清理这些夹具并保留数据库备份；不要将 E2E 数据写入默认种子。

### 统一门禁

```powershell
.\scripts\verify-all.ps1
```

CI 在 `ubuntu-latest` 上执行密钥扫描、OpenAPI、后端格式与测试、真实空库迁移、前端检查、构建和 Compose 语法校验。

`frontend/src/types/openapi.generated.ts` 从权威 OpenAPI 文件生成；运行 `python scripts/generate_openapi_types.py --check` 可检查它是否过期。

## 权威契约

- HTTP：`contracts/openapi.yaml`
- 数据库：`database/migrations/`
- 业务规则：`docs/BUSINESS_RULES.md`
- 状态转换：`docs/EXAM_STATE_MACHINE.md`

发现实现与契约不一致时，应同步修正代码、契约、迁移和测试，不能只改文档掩盖问题。

## 常见问题

**后端提示 JWT_SECRET 长度不足**  
设置至少 32 字节的随机值。示例值只用于说明，不应直接用于部署。

**浏览器登录返回 403**  
检查 `CORS_ALLOWED_ORIGINS` 是否包含实际前端来源；使用 Vite 时应包含 `http://localhost:5173` 或 `http://127.0.0.1:5173`。

**Flyway 找不到迁移**  
确认运行目录正确设置，或显式设置 `EXAMFLOW_MIGRATIONS_DIR=filesystem:/绝对路径/database/migrations`。

**Node 版本不匹配**  
项目要求 Node.js 22 LTS。Node 20 虽可能在部分开发机完成构建，但不在支持和验收范围内。

**Docker 来自虚拟机**  
Docker 命令必须在安装 Docker Engine 的虚拟机内运行，或将该虚拟机 Docker daemon 安全暴露给受信客户端。不要把未加密的 Docker TCP 端口暴露到公网。

## 更多文档

- [产品需求](docs/PRD.md)
- [系统架构](docs/ARCHITECTURE.md)
- [数据库设计](docs/DATABASE_DESIGN.md)
- [API 设计](docs/API_DESIGN.md)
- [业务规则](docs/BUSINESS_RULES.md)
- [考试状态机](docs/EXAM_STATE_MACHINE.md)
- [安全审查](docs/SECURITY_REVIEW.md)
- [第三方依赖许可证概览](docs/DEPENDENCY_LICENSES.md)
- [项目进度](docs/PROJECT_PROGRESS.md)
- [实施检查点](docs/IMPLEMENTATION_CHECKPOINTS.md)

## 核心技术难点

- **考试快照一致性**：发布事务先锁定考试，再插入全部快照并变更状态；任一失败都会回滚。
- **服务端权威计时**：客户端倒计时只负责展示，保存、开始和交卷均由服务端时间与数据库状态判定。
- **多标签页并发保存**：`answer_version` 配合条件更新，冲突时返回 409 和最新服务端答案。
- **交卷幂等与成绩唯一**：答题记录行锁、条件状态转换、阅卷租约和成绩唯一约束共同防止重复结果。
- **阅卷中断恢复**：`GRADING` 租约包含开始时间、执行令牌和有限尝试次数；进程中断后由定时任务安全接管。
- **取消与交卷竞争**：数据库状态转换决定唯一结果，已完成提交不因后续取消被撤销。
- **真实数据库验证**：并发、行锁、唯一约束、阅卷恢复和 E2E 均使用真实 MySQL，不用 H2 或 Mock 代替。

## 后续规划

- 在目标部署环境启用 HTTPS、反向代理访问日志和自动备份策略。
- 增加主观题及人工阅卷工作流；该能力不属于第一版范围。
- 提供题库分类管理和更细粒度的班级/组织关系。
- 为大题库和大量并发考试增加分页优化、统计缓存及查询性能基准。
- 进一步拆分前端管理端公共组件，并持续检查路由级打包体积。
- 按实际运维需求评估 JWT 撤销、安全审计扩展和对象存储，不预先堆砌中间件。

## 许可证

本项目使用 [MIT License](LICENSE)。

