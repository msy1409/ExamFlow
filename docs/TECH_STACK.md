# 技术栈与版本锁定

## 已锁定版本

| 层级 | 技术 | 版本 | 锁定位置 |
| --- | --- | --- | --- |
| 后端语言 | Java | 21 | `backend/pom.xml` |
| 后端框架 | Spring Boot | 3.5.7 | `backend/pom.xml` |
| 构建工具 | Maven | 3.9.16（本机实测） | Docker 构建镜像 `3.9.11`；兼容补丁版本 |
| ORM | MyBatis-Plus | 3.5.14 | `backend/pom.xml` |
| JWT | JJWT | 0.12.6 | `backend/pom.xml` |
| API 文档 | Springdoc | 2.8.14 | `backend/pom.xml` |
| Excel | Apache POI | 5.4.1 | `backend/pom.xml` |
| MySQL 驱动 | mysql-connector-j | Spring Boot BOM 管理 | `backend/pom.xml` |
| 集成测试 | Testcontainers | 2.0.5 | `backend/pom.xml` |
| 前端框架 | Vue | 3.5.22 | `frontend/package.json` |
| 语言 | TypeScript | 5.9.3 | `frontend/package.json` |
| 构建 | Vite | 6.1.0 | `frontend/package.json` |
| 路由/状态 | Vue Router / Pinia | 4.6.3 / 3.0.3 | `frontend/package.json` |
| UI | Element Plus | 2.11.4 | `frontend/package.json` |
| 图表 | ECharts | 5.6.0 | `frontend/package.json` |
| 浏览器 E2E | Playwright | 1.56.1 | `frontend/package.json` |
| Node.js | Node | 22.17.0 | `frontend/package.json` engines；Docker 镜像 |
| 数据库目标镜像 | MySQL | 8.4.5 | `docker-compose.yml` |
| 反向代理 | Nginx | 1.27.5 | `frontend/Dockerfile` |

JavaScript 依赖由 `frontend/package-lock.json` 完全锁定。Maven 依赖由直接版本、Spring Boot BOM 和构建环境锁定。

## 验证环境差异

宿主机没有 Docker CLI，Docker 位于 VirtualBox 的 Ubuntu 22.04.5 虚拟机。2026-12-27 已在虚拟机中实际构建并启动 `examflow-frontend`、`examflow-backend` 和 `mysql:8.4.5`，完成 Flyway 迁移、健康检查、真实 API 检查、并发检查与 Edge 浏览器流程。宿主机的旧开发库是 MySQL 8.0.43；最终容器验证使用真实 MySQL 8.4.5。

