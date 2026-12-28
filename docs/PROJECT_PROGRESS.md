# ExamFlow 项目进度

更新时间：2026-12-28（Asia/Shanghai）

## 前端 SaaS 视觉与交互升级

- 已定位截图中页面只占左侧的根因：上一轮并排预览脚本为 Playwright 窗口设置了固定 `808px` 视口；正式页面同时改为 `100%` 宽度、可伸缩侧栏和最高 `1840px` 的居中内容容器，在宽屏上均衡利用空间。
- 建立集中式设计系统：颜色、字体、圆角、阴影、间距、按钮、输入框、表格、标签、分页、弹窗、加载遮罩和响应式规则统一在 `frontend/src/styles/global.css` 管理。
- 重做应用壳层：深海军蓝侧栏、产品化品牌区、清晰激活态、半透明顶栏、角色标识、账户区和页面切换动画；在线答题使用真正的沉浸式全屏布局。
- 仪表盘新增欢迎区、实时状态、角色化视觉卡片、加载骨架屏和无数据状态；统计卡抽为 `StatCard.vue`，ECharts 选项抽为 `dashboardCharts.ts`，全部数据仍来自现有 `/api/dashboard`。
- 管理员、教师、学生全部路由统一到新设计系统，并重点升级“我的考试”、在线答题、错题本、成绩详情、登录页、题库/试卷/考试/用户/成绩管理页。
- 管理员、教师、学生真实浏览器验收：
  - 生产部署地址 Playwright：3/3 通过，覆盖用户管理、Excel 导入、手动与随机组卷、考试发布、断网重试、刷新恢复、交卷和成绩。
  - 响应式宽度 390、768、1440、2560：48 个角色路由组合，整页横向溢出 0 项。
  - `npm run lint`、`npm run typecheck`、`npm run format:check`、`npm run build` 全部通过；仅保留 ECharts 懒加载路由包的既有大 chunk 提示。
- 新版前端生产镜像已在 VirtualBox 虚拟机重建并切换，frontend、backend、mysql 三个容器保持 `healthy`；E2E 过程中由真实浏览器生成的测试证据截图仅用于回归，最终发布截图另存为干净环境版本。
- 本轮修改尚未提交或推送，等待用户查看代码差异后授权。

### 第二轮 UI 精细化收口

- 导航按角色收敛为“概览 / 教学管理 / 学习中心 / 系统管理”分组；桌面侧栏与移动抽屉使用同一菜单模型，底部说明卡文案缩短后不再出现单字换行。
- 新增共享 `ContentSkeleton.vue` 与 `ErrorState.vue`：题库、试卷、考试、成绩、用户、我的考试、错题本和仪表盘统一使用骨架屏、可重试错误态；刷新已有数据时才保留低干扰 loading 遮罩，加载态不再覆盖初始空态。
- 空数据时隐藏冗余分页并保留明确引导；数字列统一右对齐和等宽数字，表头、行高、hover、标签和工具栏控件高度进一步收敛。
- 考试草稿行由“编辑 / 发布 / 取消 / 删除”四项收敛为“编辑 / 发布 / 更多”，取消与删除继续调用原有确认流；其他列表保留必要的主操作与危险操作边界。
- Axios 断网与超时提示统一中文化；409 版本冲突、自动保存状态和服务端截止时间逻辑未改动。
- 第二轮生产地址验证：Playwright 3/3；390、768、1440、2560 四档宽度 48/48 无整页横向溢出；状态专项确认初始骨架无转圈遮罩、空态分页为 0、错误重试可恢复、考试“更多”菜单含取消考试与删除草稿；移动抽屉宽度 286px，菜单分组与 5 个教师入口均可见。
- 最新生产资源哈希与本机最终 `dist` 一致，frontend、backend、mysql 三个容器均为 `healthy`。
- 本轮仍保留 ECharts 与 Element Plus 路由依赖对应的大 chunk 提示；未增加依赖，未修改后端、OpenAPI、迁移或默认种子。

### 发布前最终清理与核查

- 数据库清理前包含 41 道题、23 份试卷、20 场考试、14 条参与记录和 10 个测试账号；名称核对后确认全部为联调、并发、E2E 或 UI 验收夹具，默认种子只有 `admin`、`teacher`、`student`。
- 清理前已将完整数据库备份到 Git 忽略目录 `.runtime/db-before-test-cleanup-20261228.sql` 并限制为当前系统用户访问；随后清空业务夹具、删除 10 个测试账号并保留三个演示账号与 Flyway 历史。
- 清理后复核：users=3，questions/papers/exams/attempts/grades 均为 0，三个账号仍为 ADMIN、TEACHER、STUDENT。
- 导航分组标题颜色提升为 `rgb(154, 180, 196)`；增加低高度视口样式，600px 高度时底部说明卡底边为 588px，未超出侧栏或视口。
- 表格行内链接操作统一为 12px 字号、28px 可点击高度与 4px 间距；分页器增加横向防裁切处理。390px 宽度下“共 3 条”分页范围为 23–367px，完整位于视口内。
- 清理后生成不放宽页面/不套手机黑边的真实截图：部署数据库无测试夹具，管理员用户列表仅 3 个演示账号，教师题库/试卷/考试和学生学习数据均为干净空态。
- 干净发布截图收录为 `docs/screenshots/release-clean-admin-users.png`、`docs/screenshots/release-clean-login.png`；README 首图已切换为前者。原有 `admin-dashboard.png`、`teacher-exam-management.png`、`browser-full-flow-result.png` 保持为隔离的 E2E 测试证据，不将本轮 E2E 新脏数据混入发布差异。
- 最终容器使用本机通过 lint、类型检查、格式检查和生产构建的 `dist` 创建 Nginx 镜像；最终源码已同步到虚拟机，标准 `docker compose build frontend` 可复现，但共享 CPU 虚拟环境中源码构建阶段约 9–10 分钟。
- 清理后未重跑会写入夹具的 Playwright 业务 E2E；最后一次 E2E 3/3 在清理前通过，清理后执行了只读的 48 个响应式组合、移动导航、侧栏高度、分页可见性和线上资源哈希核对，全部通过且数据库保持干净。

## GitHub 发布与远程 CI 最终结果

- 公开仓库：<https://github.com/msy1409/ExamFlow>
- 首次提交：`7f215ab745a82b06b9a33b306076a0797240ba7b`，分支 `main`
- 部署凭据：Git Credential Manager 已授权账号 `msy1409`；真实令牌未写入项目或文档
- GitHub Actions 工作流：`CI`，Job `verify`
- 远程 CI 结论：`success`
- 最新成功运行：<https://github.com/msy1409/ExamFlow/actions/runs/52232319216>
- 首次成功运行：<https://github.com/msy1409/ExamFlow/actions/runs/52229198592>
- 成功步骤：密钥扫描、OpenAPI 校验、后端 Spotless、后端测试/Testcontainers、真实 MySQL 迁移、前端依赖、lint、类型检查、格式检查、生产构建、Docker Compose 语法检查

## 开源发布收口

- 仓库已按用户授权设为公开，保留 MIT License、问题反馈与部署文档，不公开任何运行凭据。
- 虚拟机上 `admin`、`teacher`、`student` 三个演示账号已分别轮换为独立随机强密码，并在真实数据库验证新密码登录成功、旧密码失效；凭据文件仅保存在 Git 忽略的本地 `.runtime/`，权限限制为当前系统用户。
- `.env`、真实环境变体、`.runtime/`、`.tools/`、构建产物、测试结果和数据库数据目录均未跟踪；Git 全历史路径检查未发现这些敏感文件。
- README 已改为常规源码本地启动与 Docker Compose 部署说明，不写入临时隧道域名或本机私有路径。
- 按用户决定，本次不购买域名，也不启用固定公网 HTTPS 隧道；开源仓库以本地验证、容器验收记录和 GitHub Actions 结果交付。

## 最终 Docker 部署状态

- VirtualBox `docker` 虚拟机：Ubuntu 22.04.5，6 CPU，约 5.8 GiB 内存，Docker Engine 29.8.1，Compose v5.5.0。
- 项目部署路径：虚拟机用户主目录下的 `ExamFlow/`；真实 `.env` 仅存在于虚拟机、权限 `600`，数据库与 JWT 密钥为随机生成，不进入 Git。
- 独立资源：卷 `examflow_mysql_data`、网络 `examflow_network`；没有复用或修改其他项目卷和数据。
- 实际镜像：`examflow-frontend`、`examflow-backend`、`mysql:8.4.5`，MySQL 实测 `Ver 8.4.5`。
- 实际端口：MySQL 仅绑定虚拟机 `127.0.0.1:3307`，后端仅绑定虚拟机 `127.0.0.1:8080`，前端虚拟机 `18081`；宿主机通过独立 VirtualBox NAT `127.0.0.1:18080 -> 虚拟机:18081` 访问。
- 最终状态：frontend、backend、mysql 三容器全部 `healthy`；Flyway 成功应用 V1，创建 12 张业务表；演示账号真实登录成功。

### 部署过程中发现并修复的问题

1. 前端 Docker 构建在慢网络下 npm 下载可能 ECONNRESET：为 `npm ci` 增加重试/退避参数与 BuildKit npm 缓存挂载。
2. 后端镜像构建在受限网络重复解析 Maven 依赖：改用阿里云公共 Maven 镜像、BuildKit Maven 缓存，并移除重复的 `dependency:go-offline` 阶段。
3. Compose 环境变量与 `application.yml` 重复拼接 `filesystem:`，导致 Flyway 找不到 `/migrations`：修正为完整迁移位置由 `EXAMFLOW_MIGRATIONS_DIR` 提供。
4. 慢虚拟机上 MySQL 首次初始化和 Spring 启动超过原健康检查窗口：延长 MySQL/后端启动宽限和 Hikari 连接等待，实际应用与数据库均健康。
5. MySQL 8.4 首次初始化生成时区表耗时过长：Compose 与 Testcontainers 设置官方 `MYSQL_INITDB_SKIP_TZINFO=1`；应用使用明确 `+08:00` 偏移，不依赖 MySQL 时区表。
6. 管理员、教师浏览器 E2E 发现手动组卷弹窗的 footer 插槽误嵌套在表单内，生成按钮未渲染：修正模板结构并重建镜像。
7. Element Plus 按需注册后缺少中文 Locale，弹窗按钮显示英文 OK：增加根级 `ElConfigProvider` 并设为 `zh-cn`。
8. Testcontainers 1.21.3 的 Docker API 1.32 与 Engine 29 最低 API 1.40 不兼容：升级到 2.0.5 及新模块坐标。
9. 手动 MySQL 容器证明初始化成功但耗时约 16 分钟，期间临时 mysqld 使用 `--skip-networking`，JDBC 只会在最终端口就绪后成功；默认桥接容器无法访问仅绑定宿主回环的动态映射端口，因此 VM 中运行 Testcontainers 使用宿主网络并跳过时区表生成。

### 部署环境实际验证结果

| 验证 | 结果 | 证据 |
| --- | --- | --- |
| 容器构建与启动 | 通过 | 三镜像真实构建，三容器均 healthy |
| Flyway/MySQL 8.4.5 | 通过 | `Successfully applied 1 migration ... now at version v1`；12 业务表 |
| 部署 API 闭环 | 39/39 | `verify-api.ps1 -BaseUrl http://127.0.0.1:18080` |
| 部署并发与恢复 | 29/29 | 8 并发保存、8 并发交卷、取消竞争、自动交卷、GRADING 租约恢复 |
| 部署浏览器 E2E | 3/3 | 管理员用户管理、教师 Excel/组卷/发布、学生答题/断网重试/刷新/成绩 |
| 数据库结果抽查 | 通过 | exam1 snapshots=2，attempt1 grades=1/score=10，wrong=1，Flyway=1 |
| 手动 MySQL 诊断 | 通过 | 容器 running、OOMKilled=false、exit=0、最终 3306 ready；宿主网络 SQL 返回 8.4.5 |
| Testcontainers 真 MySQL 集成 | 1/1 通过 | 本地 VirtualBox 与 GitHub Actions 均通过；独立 MySQL 8.4.5；Flyway V1 与唯一成绩约束通过 |

Testcontainers 最终测试报告：`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`。最终 Maven 进程退出码为 0。由于虚拟机的宿主 CPU 负载较高，独立 MySQL 首次初始化约 10 分钟、测试上下文与清理总耗时约 24 分钟；CI 的正常 GitHub runner 不应需要这一时长。

以下为 2026-12-25/26 各阶段保留下来的原始记录。

## 2026-12-26 夜间续作状态

- 已改用 VirtualBox 的 `docker` 虚拟机（6 CPU、约 5.8 GiB 内存、Ubuntu 22.04.5），Docker Engine 29.8.1、Compose v5.5.0 与 SSH 已配置。
- 项目已传输到虚拟机的 `ExamFlow/` 目录；虚拟机内 `.env` 权限为 `600`，数据库密码与 JWT 密钥均为随机生成，未回写到宿主机或 Git。
- 虚拟机没有 `examflow` 同名容器、卷或网络；未触碰其他项目的停止容器与数据卷。
- 新增 VirtualBox NAT 转发 `127.0.0.1:18080 -> 虚拟机:18081`，未修改其他转发规则。
- 首次 Docker 构建已完成大部分基础镜像下载：Node 与 JRE 基础层已缓存，Maven 大层已拉取；前端 `npm ci` 与后端运行时依赖安装尚未完成。
- 因用户要求关机，已取消构建客户端进程并将虚拟机以 `saved` 状态保存；明天从保存状态恢复后继续 `docker compose build`。
- 本地新增修复：阅卷失败释放租约时加入令牌/最大尝试次数原子保护；移除导入结果 HTML 渲染；修复管理员自保护字符串比较；ECharts 与 Element Plus 改为按需注册，主包由约 1,032 kB 降至约 625 kB，CSS 由约 342 kB 降至约 176 kB。
- 本地验证更新：真实 API 脚本 39/39，通过随机组卷缺题、管理员创建/停用/启用/自保护与角色隔离；并发脚本 29/29；Playwright 共 3 项通过（管理员、教师、学生）；后端 JUnit 13 通过、Testcontainers 1 项仍因宿主机无 Docker 跳过。

## 总体状态

项目已创建为独立 Git 仓库和可运行的前后端项目。核心考试闭环已经实现，并在真实 MySQL 8.0.43、真实 Spring Boot 进程、Vite/Edge 浏览器上验证。代码未自动提交或推送，符合不擅自提交的约束。

## 当前阶段

最终验收与交付文档阶段。P0 核心业务规则在当前可用环境中通过；Docker 位于虚拟机、目标 MySQL 8.4.5 容器与远程 GitHub Actions 尚未执行。

## 环境能力

| 能力 | 状态 | 实际证据 |
| --- | --- | --- |
| 工作区读写 | 可用且已验证 | 项目文件写入、构建输出和截图为证 |
| Shell | 可用且已验证 | PowerShell、Maven、npm、javac、MySQL 客户端实际执行 |
| Java | 可用且已验证 | Temurin 21.0.12.1，Maven 编译和运行成功 |
| Maven | 可用且已验证 | Apache Maven 3.9.16；测试与打包成功 |
| Node.js | 可用且已验证 | 项目验证使用 Node 22.17.0；前端构建成功 |
| npm | 可用且已验证 | 240 个依赖安装，`package-lock.json` 生成 |
| MySQL | 可用且已验证 | 本机 MySQL 8.0.43；迁移、API、并发和定时任务均连接专用 `examflow` 库 |
| Docker Engine | 不可用（当前宿主机） | 当前宿主无 `docker` CLI；用户说明 Docker 在虚拟机 |
| Docker Compose | 不可用（当前宿主机） | 未在本机执行容器构建或启动 |
| 网络 | 可用且已验证 | Maven Central、npm、Node 下载可达 |
| 浏览器 | 可用且已验证 | Microsoft Edge 159 |
| Playwright | 可用且已验证 | 本机 Edge 执行完整浏览器测试并生成截图 |
| Git | 可用且已验证 | 新建 `main` 分支仓库，未提交/推送 |

## 已完成模块

- 用户注册、登录、资料、修改密码、退出、JWT、BCrypt、账号停用和三角色权限。
- 题库 CRUD、筛选分页、统一 JSON 选项答案、软删除、Excel 导入导出与错误行反馈。
- 手动组卷、规则随机组卷、总分/及格分和缺题整体失败。
- 考试草稿、指定学生、发布快照、取消、关闭和真实统计。
- 服务端计时、开始/恢复、答案版本乐观锁、冲突响应、本地待同步提示与自动重试。
- 行锁交卷、幂等结果、自动阅卷、唯一成绩、阅卷租约、过期恢复与失败上限。
- 教师/学生成绩、逐题快照、错题本、三角色 ECharts 仪表盘。
- Vue 页面、响应式布局、加载/空/错误反馈、确认操作和角色路由。
- 从 OpenAPI 生成的 TypeScript 模型并由 CI 检查是否过期。
- Flyway、Testcontainers 测试定义、Dockerfile、Compose、Nginx、CI、备份脚本。

## 尚未实现或未验证

- 尚未在当前宿主机构建并启动 Docker Compose 服务，因为 Docker 在虚拟机。
- 尚未实际运行 MySQL 8.4.5 容器。当前真实数据库为 8.0.43；目标 Compose 与 CI 已锁定 8.4.5。
- Testcontainers 用例在当前机器因无 Docker 被明确跳过；有意保留，CI 的 Docker 环境会启用。
- GitHub Actions 未在本机远程平台触发；本地已执行等价门禁。
- 未由独立人工用户完成部署后手工验收；真实 Edge 自动化已通过。
- 构建有大 chunk 的性能提示。功能正确，后续可按路由进一步拆分 Element Plus/ECharts 依赖。

## 实际验证结果

### 自动化门禁

| 检查 | 总数 | 通过 | 失败 | 跳过/未执行 | 说明 |
| --- | ---: | ---: | ---: | ---: | --- |
| Maven/JUnit | 14 | 13 | 0 | 1 | Testcontainers 用例因当前宿主无 Docker 跳过；错误 0 |
| 前端 lint | 1 项门禁 | 1 | 0 | 0 | ESLint 退出码 0 |
| 前端类型检查 | 1 项门禁 | 1 | 0 | 0 | `vue-tsc -b` 退出码 0 |
| 前端格式检查 | 1 项门禁 | 1 | 0 | 0 | Prettier 全部匹配 |
| 前端生产构建 | 1 项门禁 | 1 | 0 | 0 | Vite 构建成功，有大 chunk 警告 |
| OpenAPI | 40 个操作 | 40 | 0 | 0 | 58 Schema，40 个 Controller 映射一致 |
| 真实空库迁移 | 12 张表 | 12 | 0 | 0 | 独立 `examflow_migration_check` 成功后删除 |
| 密钥扫描 | 153 个文件 | 153 | 0 | 0 | 未发现密钥或禁止的环境文件 |

### 真实业务验证

| 套件 | 结果 | 覆盖 |
| --- | --- | --- |
| `scripts/verify-api.ps1` | 27/27 通过 | 创建、组卷、发布快照、开始、保存、版本冲突、非法选项、恢复、交卷、阅卷、幂等、错题、统计、401、IDOR |
| `scripts/verify-concurrency.ps1` | 29/29 通过 | 8 并发保存、8 并发交卷、唯一成绩、取消/交卷竞争、自动交卷、过期 GRADING 恢复 |
| Playwright `full-flow.spec.ts` | 1/1 通过 | Edge 登录、进入考试、断网保存失败、重试、刷新恢复、交卷、成绩与截图 |
| Excel API 实测 | 通过 | 2 行中 1 合法成功、1 非法在第 3 行失败；导出 XLSX 4549 字节、ZIP 魔数有效 |

## 当前阻塞问题

没有阻塞当前宿主机上代码编译、真实 MySQL 业务、并发或浏览器验证的问题。容器运行验证需要进入用户所述 Docker 虚拟机。

## 下一步

1. 在 Docker 虚拟机中共享或拉取项目，配置 `.env`，执行 `docker compose up -d --build`。
2. 容器健康后执行演示种子，验证首页、Swagger、一次教师发布和学生作答。
3. 运行带 Docker 的 `mvn test`，让 `MySqlMigrationTest` 从“跳过”变为实际通过。
4. 配置 GitHub 仓库后运行 CI；按部署域名更新 CORS 与 HTTPS。

