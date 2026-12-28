# ExamFlow 实施检查点

## 检查点 1：环境、Git 与契约基线

- 阶段名称：项目基线
- 时间：2026-12-25
- 涉及模块：仓库、文档、OpenAPI、数据库迁移
- 新增文件：`.gitignore`、`.env.example`、`README.md`、`LICENSE`、`docs/`、`contracts/openapi.yaml`、`database/migrations/V1__baseline.sql`
- 修改文件：无
- 数据库变化：新增 `V1__baseline.sql`，12 张业务表
- API 变化：定义认证、用户、题库、试卷、考试、答题、成绩、错题和仪表盘接口
- 业务规则变化：固化快照、计时、版本保存、交卷、取消、阅卷恢复、随机组卷规则
- 实际执行命令：环境版本、端口、服务、浏览器、网络检查；`git init -b main`
- 测试：环境检查；无业务测试
- 未解决问题：当前宿主 Docker 不可用；MySQL 版本为 8.0.43
- 下一阶段：后端基础设施与业务
- 当前代码状态：未提交

## 检查点 2：后端完整业务与首次启动

- 阶段名称：后端实现与真实迁移
- 时间：2026-12-25
- 涉及模块：`backend/src/main/java/com/examflow/**`、迁移和种子
- 新增文件：Controller、Service、Mapper、Entity、DTO、Security、Config、Scheduler、`demo-data.sql`
- 修改文件：`backend/pom.xml`、`application.yml`
- 数据库变化：在专用 `examflow` 库执行 V1，创建 12 张表；写入 3 个演示账号
- API 变化：实现 29 个路径、40 个操作
- 业务规则变化：行锁交卷、答案版本、成绩唯一、阅卷租约、取消协调
- 实际执行命令：`mvn -DskipTests package`、`java -jar backend/target/examflow-backend-1.0.0.jar`、MySQL 种子导入
- 测试：首次编译发现 7 类类型错误并修复；管理员真实登录成功
- 未解决问题：初版前端尚未实现
- 下一阶段：Vue 前端与联调
- 当前代码状态：后端已编译、已运行

## 检查点 3：Vue 前端与角色页面

- 阶段名称：前端完整页面
- 时间：2026-12-25
- 涉及模块：`frontend/src/**`
- 新增文件：登录、布局、Dashboard、题库、试卷、考试、学生考试、在线答题、成绩、错题、用户页面；HTTP/Auth/Router
- 修改文件：`frontend/package.json`、Vite、ESLint、Prettier、TypeScript 配置
- 数据库变化：无
- API 变化：前端按 OpenAPI 字段接入全部角色接口
- 业务规则变化：前端显示本地待同步/服务端已保存，冲突载入最新答案，截止倒计时只作显示
- 实际执行命令：Node 22.17 下 `npm install`、`npm run format`、`npm run lint`、`npm run typecheck`、`npm run build`
- 测试：修复模板 TypeScript 表达式与隐式类型后，lint、类型、构建全部通过
- 未解决问题：Vite 提示 Element Plus/ECharts 大 chunk
- 下一阶段：真实 API 与浏览器联调
- 当前代码状态：前端生产构建成功

## 检查点 4：真实数据库、并发与定时恢复

- 阶段名称：真实 MySQL 业务验证
- 时间：2026-12-25
- 涉及模块：API 脚本、并发脚本、Scheduler、GradingLease
- 新增文件：`scripts/verify-api.ps1`、`scripts/verify-concurrency.ps1`
- 修改文件：`AttemptService` 增加并发阅卷等待；租约恢复验证使用真实数据库
- 数据库变化：验证脚本仅创建独立业务夹具；迁移检查使用独立临时 Schema 后删除
- API 变化：无
- 业务规则变化：并发重复交卷等待同一正式成绩返回
- 实际执行命令：`scripts/verify-api.ps1`、`scripts/verify-concurrency.ps1`、Excel 导入导出 API 调用
- 测试总数：56
- 通过数量：56
- 失败数量：0
- 跳过数量：0
- 未执行数量：0
- 执行错误数量：0
- 未解决问题：无当前阻塞
- 下一阶段：浏览器 E2E 与部署材料
- 当前代码状态：真实 MySQL 业务流程通过

## 检查点 5：浏览器 E2E 与真实截图

- 阶段名称：Edge 端到端验证
- 时间：2026-12-25
- 涉及模块：Playwright 配置、浏览器闭环、成绩详情 UI
- 新增文件：`frontend/playwright.config.ts`、`frontend/e2e/full-flow.spec.ts`、`docs/screenshots/browser-full-flow-result.png`
- 修改文件：修复开发来源 CORS 白名单；修复 E2E 在开考后刷新状态
- 数据库变化：E2E 创建题目、试卷、考试、答题、成绩和错题夹具
- API 变化：无
- 业务规则变化：无
- 实际执行命令：`npx playwright test --reporter=list`
- 测试总数：1
- 通过数量：1
- 失败数量：0
- 跳过数量：0
- 未执行数量：0
- 执行错误数量：0
- 未解决问题：无
- 下一阶段：统一门禁与交付
- 当前代码状态：Edge 完整闭环通过

## 检查点 6：统一门禁与最终打包

- 阶段名称：最终验收
- 时间：2026-12-25 22:11
- 涉及模块：CI、脚本、全部前后端、文档
- 新增文件：`scripts/check_*.py`、`check-*.ps1`、`generate_openapi_types.py`、`verify-all.ps1`、`.github/workflows/ci.yml`、Testcontainers 测试、生成的前端类型、完整文档
- 修改文件：CORS、Excel 导入规范化与逐行事务、管理员无邮箱创建查询、README、架构说明
- 数据库变化：无新增迁移
- API 变化：契约 40 操作与 Controller 一致
- 业务规则变化：无核心语义变化；Excel 导入复用统一校验和规范化
- 实际执行命令：设置 Node 22 与专用测试 `MYSQL_PWD` 后执行 `scripts/verify-all.ps1`；最终 `mvn -q -DskipTests package`
- 测试总数：后端 14 + API 27 + 并发 29 + E2E 1 + 前端 4 项门禁 + OpenAPI/数据库/密钥 3 项门禁
- 通过数量：后端 13；API 27；并发 29；E2E 1；其余静态/集成门禁通过
- 失败数量：0
- 跳过数量：1（Testcontainers，无 Docker）
- 未执行数量：Docker Compose 运行、MySQL 8.4.5 容器、远程 GitHub Actions
- 执行错误数量：0
- 未解决问题：虚拟机容器部署待执行；大 chunk 仅性能警告
- 下一阶段：在 Docker 虚拟机完成部署验收
- 当前代码状态：Git `main`，工作区为交付文件，未提交、未推送；前后端开发服务与 MySQL 为本次真实验证运行中

## 检查点 7：VirtualBox Docker 部署与最终验收

- 阶段名称：真实 Docker 部署、业务验收和 Testcontainers
- 时间：2026-12-27
- 涉及模块：Dockerfile、Compose、Flyway、Nginx、Vue 手动组卷、Element Plus Locale、Testcontainers 与验证脚本
- 新增文件：`.dockerignore`、`docker/maven-settings.xml`、`docs/DEPENDENCY_LICENSES.md`
- 修改文件：`backend/Dockerfile`、`frontend/Dockerfile`、`docker-compose.yml`、`application.yml`、`AttemptMapper`/阅卷租约、`MySqlMigrationTest`、`PapersView.vue`、Element 按需插件、Playwright 配置、验证脚本、README 和运行文档
- 数据库变化：未修改迁移；部署 MySQL 8.4.5 实际执行 V1，含 12 张业务表；Testcontainers 独立库再次执行 V1 并通过唯一约束断言
- API 变化：无 HTTP 契约变化
- 业务规则变化：无核心语义变化；阅卷失败释放租约增加令牌与最大尝试次数原子保护
- 实际执行命令：虚拟机 `docker compose build`、`docker compose up -d`；宿主机部署 API/并发/Playwright；虚拟机 Testcontainers `mvn compiler:testCompile surefire:test`
- 测试总数：部署 API 39 + 并发 29 + Edge E2E 3 + Testcontainers/JUnit 14 + 宿主前端 4 项门禁 + OpenAPI/数据库/密钥一致性门禁
- 通过数量：部署 API 39、并发 29、E2E 3、JUnit 14（虚拟机含 Testcontainers 1，0 跳过）、其他门禁全部通过
- 失败数量：最终运行 0；排查过程中曾发现网络、Flyway 路径、组卷按钮、Locale 和测试启动问题，均已修复并复验
- 跳过数量：0（虚拟机 Testcontainers）；宿主机直接执行 Maven 时仍按环境条件跳过 1
- 未执行数量：0
- 执行错误数量：0
- 未解决问题：MySQL 8.4 上 Flyway 11.7.2 给出“高于已测试 8.1”的警告，但真实迁移和集成测试通过
- 下一阶段：根据需要补充产品功能或切换仓库公开状态
- 当前代码状态：私有仓库已提交推送；随后新增 CI 结果文档提交；虚拟机三个容器 healthy

## 检查点 8：GitHub 初始私有仓库与远程 CI

- 阶段名称：GitHub 发布和 CI 验收
- 时间：2026-12-28
- 涉及模块：Git、GitHub 仓库、GitHub Actions、README/进度记录
- 新增文件：无应用代码文件；新增文档记录
- 修改文件：`README.md`、`docs/PROJECT_PROGRESS.md`、`docs/IMPLEMENTATION_PLAN.md`、`docs/IMPLEMENTATION_CHECKPOINTS.md`
- 数据库变化：无
- API 变化：无
- 业务规则变化：无
- 实际执行命令：GitHub API 创建私有仓库；`git add .`；首次提交；`git push -u origin main`；查询 Actions API
- 测试总数：远程 CI 1 个 Job、全部步骤执行成功
- 通过数量：CI success
- 失败数量：0
- 跳过数量：0
- 未执行数量：0
- 执行错误数量：0
- 未解决问题：仓库创建时按稳妥策略设为私有；后续用户明确授权公开，见检查点 9
- 下一阶段：提交本次 CI 结果文档并确认后续 CI
- 当前代码状态：远端可访问，工作流成功

## 检查点 9：开源仓库发布收口

- 阶段名称：敏感信息复核、README 整理与公开仓库推送
- 时间：2026-12-28
- 涉及模块：Git、GitHub 仓库、README、项目进度与实施检查点
- 新增文件：无应用代码文件
- 修改文件：`README.md`、`docs/PROJECT_PROGRESS.md`、`docs/IMPLEMENTATION_CHECKPOINTS.md`
- 数据库变化：无
- API 变化：无
- 业务规则变化：无
- 实际执行命令：Git 路径与内容历史扫描、`scripts/check-consistency.ps1`、`git diff --check`
- 安全复核：确认 `.env`、`.runtime/`、部署凭据、构建产物和数据库目录均被忽略且未进入 Git 历史；文档未记录真实密码、JWT 密钥或访问令牌
- 部署说明：README 使用常规本地启动和 Docker Compose 说明，不使用或写死临时公网域名
- 未解决问题：未配置自有域名与固定公网 HTTPS；该事项按用户最新决定不纳入开源交付
- 下一阶段：将本次文档提交推送至 `main` 并确认真实 GitHub Actions 结果
- 当前代码状态：提交并推送至公开仓库，等待远程 CI 复核

## 检查点 10：前端 SaaS 视觉与交互升级

- 阶段名称：三角色前端设计系统、宽屏布局与核心页面改造
- 时间：2026-12-28
- 涉及模块：全局样式、应用布局、登录、仪表盘、考试、答题、成绩、错题与数据表格
- 新增文件：`frontend/src/components/StatCard.vue`、`frontend/src/utils/dashboardCharts.ts`
- 修改文件：全局设计系统、`AppLayout.vue`、全部页面视图、`EChart.vue`、Playwright 配置与用例、三张真实页面截图
- 数据库变化：无
- API 变化：无；前端请求地址、JWT 与三角色权限保持不变
- 业务规则变化：无；在线答题仍以服务端截止时间、答案版本和幂等交卷为准
- 布局问题根因：旧并排预览使用固定 `808px` Playwright 视口，窗口放大后产生右侧空白；正式壳层同步改为全宽自适应和均衡最大宽度
- 实际执行命令：前端 lint、类型检查、格式检查、生产构建；生产容器浏览器 E2E；四档宽度响应式检查
- 测试总数：前端 4 项门禁 + Playwright 3 项 + 响应式 48 个页面组合
- 通过数量：4 项门禁、Playwright 3/3、48/48 无整页横向溢出
- 失败数量：0
- 跳过数量：0
- 执行错误数量：0
- 未解决问题：生产构建保留 ECharts 路由 chunk 大于 500 kB 的性能提示；不影响功能和响应式验收
- 下一阶段：展示代码差异并取得用户提交授权
- 当前代码状态：新版前端已部署到本地虚拟机并验证通过，工作区修改未提交

## 检查点 11：前端第二轮精细化与跨端状态收口

- 阶段名称：导航分组、列表密度、加载/空/错误状态与移动抽屉收敛
- 时间：2026-12-28
- 涉及模块：全局样式、应用壳层、Element Plus 按需组件、HTTP 反馈、题库/试卷/考试/成绩/用户/我的考试/错题本/仪表盘
- 新增文件：`frontend/src/components/ContentSkeleton.vue`、`frontend/src/components/ErrorState.vue`
- 修改文件：`AppLayout.vue`、`global.css`、`http.ts`、`plugins/element.ts`、相关列表与仪表盘视图、README、进度与检查点
- 数据库变化：无
- API 变化：无；仅将网络/超时默认提示统一为中文
- 业务规则变化：无；快照、计时、答案版本、409、断网同步、幂等交卷与阅卷恢复均未改动
- 实际执行命令：前端 lint、类型检查、格式检查、生产构建；生产地址 Playwright；响应式与状态互斥专项；移动抽屉导航检查
- 测试总数：前端 4 项门禁 + Playwright 3 项 + 响应式 48 个路由组合 + 状态互斥 5 项断言 + 移动抽屉专项
- 通过数量：4 项门禁、Playwright 3/3、响应式 48/48、状态断言全部通过、移动抽屉分组与入口数量通过
- 失败数量：0
- 跳过数量：0
- 执行错误数量：0
- 未解决问题：ECharts 与 Element Plus 依赖包仍触发构建大 chunk 提示；需后续以依赖分组或进一步路由拆分优化
- 下一阶段：展示完整差异并等待用户授权提交与推送
- 当前代码状态：最终生产产物已部署到本地虚拟机并复验通过，工作区修改未提交

## 检查点 12：发布前数据清理与最终核查

- 阶段名称：测试夹具清理、导航/操作列/分页可用性与交付说明收口
- 时间：2026-12-28
- 涉及模块：部署数据库、侧栏、全局表格/分页样式、README、进度与检查点
- 数据库变化：未修改结构或迁移；清理 E2E/联调夹具并删除 10 个测试账号，保留三个演示账号和 Flyway 历史
- 清理前备份：`.runtime/db-before-test-cleanup-20261228.sql`，Git 忽略且限制当前用户访问
- 清理后数据：users=3；questions、papers、exams、attempts、grades 均为 0
- API/契约变化：无
- 实际执行命令：只读数据库核查、完整备份、夹具清理、前端 lint/typecheck/format:check/build、清理后真实截图、响应式与移动导航只读复测、资源哈希核对
- 视觉核查：导航标题对比度提高；600px 高度底部卡片未裁切；390px 分页完整可见
- 截图：`.runtime/release-clean-screenshots/`，来自清理后真实数据库与真实 Edge，不使用手机套壳；发布用图片同步为 `docs/screenshots/release-clean-admin-users.png` 与 `docs/screenshots/release-clean-login.png`
- 业务 E2E：清理前最后一次 3/3 通过；清理后为保持部署数据干净未重跑，属于有意不重跑而非跳过
- 未解决问题：大 chunk 提示；VirtualBox 源码 Docker 构建较慢
- 部署说明：最终运行容器使用本机完整校验后的 `dist` 镜像，最终源码已同步，标准 Compose 构建流程保持可复现
- 当前代码状态：生产页面、数据与文档均已收口，工作区修改仍等待授权提交
