# 项目开发约束

本文件约束后续自动化代理和开发者修改 ExamFlow。

## 必须先读

1. `docs/PROJECT_PROGRESS.md`
2. `docs/IMPLEMENTATION_CHECKPOINTS.md`
3. 修改领域对应的权威契约：
   - HTTP：`contracts/openapi.yaml`
   - 数据库：`database/migrations/`
   - 业务规则：`docs/BUSINESS_RULES.md`
   - 状态：`docs/EXAM_STATE_MACHINE.md`

## 不可破坏的不变量

- 已发布考试只使用 `exam_questions` 快照。
- 正确答案不在学生答题接口响应中返回。
- 客户端时间、答案版本外的字段不得决定截止或得分。
- 已应用迁移不可直接修改，只能新增迁移。
- 交卷、取消和阅卷必须使用数据库行锁、条件更新或唯一约束协调。
- 新接口必须先更新 OpenAPI 和测试。
- 不得提交 `.env`、真实密码、JWT 密钥或本机绝对路径。
- 不得删除或弱化已有权限、归属和版本冲突检查。
- 不得用 Mock、H2、静态页面或文档存在冒充真实运行验证。

## 修改流程

1. 对照进度文件检查真实状态。
2. 确定受影响契约与数据风险。
3. 做最小且完整的修改。
4. 运行相关测试及 `scripts/verify-all.ps1`。
5. 检查 `git diff`。
6. 更新进度和检查点，真实披露跳过与未验证项。

