# 第三方依赖许可证概览

ExamFlow 自身使用 MIT License。第三方依赖继续遵循各自许可证；发布或商用前应以锁定版本对应的上游许可证原文为准。

| 依赖 | 主要许可证 |
| --- | --- |
| Spring Boot、Spring Framework、Spring Security Crypto | Apache-2.0 |
| MyBatis、MyBatis-Plus | Apache-2.0 |
| JJWT | Apache-2.0 |
| Springdoc OpenAPI / Swagger | Apache-2.0 |
| Apache POI | Apache-2.0 |
| Flyway Community | Apache-2.0 |
| Testcontainers | MIT |
| MySQL Connector/J | GPL-2.0 with Universal FOSS Exception |
| MySQL Server / 官方容器镜像 | 按 MySQL 上游许可与分发条款执行 |
| Vue、Vue Router、Pinia、Element Plus、Element Plus Icons | MIT |
| TypeScript | Apache-2.0 |
| Vite、Axios、ESLint、Prettier | MIT |
| ECharts | Apache-2.0 |
| Playwright | Apache-2.0 |

项目不直接分发被修改的第三方源码。Docker 构建会按 Dockerfile 中锁定的官方镜像标签获取运行时组件。
