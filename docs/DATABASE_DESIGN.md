# ExamFlow 数据库设计

权威结构来源：`database/migrations/V1__baseline.sql`。本文解释表职责与约束，不替代迁移文件。

## 1. 表清单

| 表 | 职责 | 关键约束 |
| --- | --- | --- |
| `users` | 三类用户账号 | 用户名、邮箱唯一；角色检查 |
| `questions` | 当前题库，支持软删除 | 创建人外键；题型/难度检查 |
| `papers` | 试卷头 | 时长、及格分和总分检查 |
| `paper_questions` | 试卷题目、分值、顺序 | 同卷题目唯一；同卷顺序唯一 |
| `exams` | 考试窗口、状态、分数 | 开始/结束、时长、状态检查 |
| `exam_students` | 考试指定学生 | `(exam_id, student_id)` 唯一 |
| `exam_questions` | 发布时不可变题目快照 | 同卷顺序唯一；分值大于 0 |
| `attempts` | 一名学生对一场考试的唯一参与记录 | `(exam_id, student_id)` 唯一；状态检查 |
| `attempt_answers` | 每题作答及乐观锁版本 | `(attempt_id, question_id)` 唯一；版本非负 |
| `grades` | 每份参与记录的唯一正式成绩 | `attempt_id` 唯一 |
| `wrong_questions` | 与考试快照关联的错题 | `(attempt_id, question_id)` 唯一 |
| `audit_logs` | 高风险管理操作审计 | 按资源与操作者索引 |

## 2. 核心字段与不变量

### attempts

- `started_at`、`deadline_at`、`submitted_at` 均由服务端写入。
- `deadline_at` 不晚于考试 `end_time`，且由开始时间和考试时长共同约束。
- `exam_status` 包含 `IN_PROGRESS`、`SUBMITTED`、`GRADING`、`GRADED`、`GRADING_FAILED`、`CANCELLED`。
- `grading_started_at`、`grading_attempts`、`grading_lease_token`、`grading_status` 支持阅卷恢复和有限重试。
- `total_score`、`passed` 是完成阅卷后的冗余结果，与唯一 `grades` 行一致。

### attempt_answers

- `answer_content` 为 JSON 数组或 `NULL`。
- `answer_version` 单调递增，条件更新必须匹配旧版本。
- 阅卷后可写入 `correct` 与 `score`，但这些字段不参与客户端答案提交。

### grades

- `uk_grades_attempt` 使数据库层最终保证一份参与记录最多一份成绩。
- `breakdown_json` 保存逐题快照结果，成绩详情不依赖题库当前状态。

### exam_questions

- 内容、选项 JSON、正确答案 JSON、解析、分值和顺序在发布时固化。
- `original_question_id` 仅作来源追踪，不设删除级联；阅卷不读取原始题库。

## 3. 索引策略

- 题库按教师、删除标记、分类、题型、难度组合筛选。
- 考试按教师/状态和时间窗口索引。
- 答题记录按状态与截止时间索引，支持定时扫描。
- 阅卷恢复按状态和租约开始时间索引。
- 成绩按考试和分数索引，错题按学生与时间索引。

## 4. 迁移与种子

- 已应用迁移不可修改；结构修复必须增加新版本。
- Flyway 在执行前后校验校验和。
- 演示账号位于 `database/seeds/demo-data.sql`，使用 `INSERT IGNORE`，结构定义不进入种子。
- 测试夹具不从演示数据推导自增 ID，也不依赖测试执行顺序。

