# ExamFlow API 设计

`contracts/openapi.yaml` 是 HTTP API 的权威契约，当前包含 29 个路径、40 个操作和 58 个组件 Schema。Swagger UI 位于 `/swagger-ui.html`。

## 1. 通用约定

- 基础路径：`/api`
- 认证：`Authorization: Bearer <JWT>`
- JSON 成功响应：`{"code":0,"message":"success","data":...}`
- 分页响应：`{"records":[],"total":0,"page":1,"size":20}`
- 业务错误使用正确 HTTP 状态码和稳定错误码。
- `40901`：答案版本冲突，`data` 返回最新答案和版本。
- `40902`：服务端截止时间冲突。
- `40000`、`40100`、`40300`、`40400`、`40900`、`50000` 分别表示参数、认证、权限、不存在、通用冲突和内部错误。

## 2. 接口域

### 认证与用户

- `POST /api/auth/register`、`POST /api/auth/login`、`POST /api/auth/logout`
- `GET|PUT /api/auth/me`、`PUT /api/auth/password`
- 管理员：`GET|POST /api/admin/users`、`PUT /api/admin/users/{id}`

### 题库

- `GET|POST /api/questions`
- `GET|PUT|DELETE /api/questions/{id}`
- `POST /api/questions/import`、`GET /api/questions/export`

### 试卷

- `GET|POST /api/papers`
- `GET|PUT|DELETE /api/papers/{id}`
- `POST /api/papers/random`

### 考试与作答

- 教师：考试 CRUD、`POST /api/exams/{id}/publish`、`POST /api/exams/{id}/cancel`
- 学生：`GET /api/exams/mine`、`POST /api/attempts/start/{examId}`、`GET /api/attempts/{id}`
- 保存：`PUT /api/attempts/{id}/answers`
- 交卷：`POST /api/attempts/{id}/submit`
- 成绩：`GET /api/attempts/{id}/result`、`GET /api/exams/{id}/results`
- 错题：`GET /api/wrong-questions`

### 仪表盘与目录

- `GET /api/dashboard`
- `GET /api/student-directory`

## 3. 契约一致性

`scripts/check_openapi.py` 执行：

1. OpenAPI 3.x 根字段。
2. 本地 `$ref` 全部可解析。
3. 每个操作有响应。
4. Java Controller 的 40 个映射全部存在于契约。
5. 契约中的 `/api/**` 操作都有 Controller 映射。

该检查在 `scripts/verify-all.ps1` 和 GitHub Actions 中运行。

