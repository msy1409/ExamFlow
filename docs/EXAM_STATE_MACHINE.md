# ExamFlow 状态机

## 1. 考试状态

| 状态 | 含义 | 可执行行为 |
| --- | --- | --- |
| `DRAFT` | 考试草稿，尚无快照 | 修改、删除、指定学生、发布 |
| `PUBLISHED` | 快照完整，可参加 | 学生开始/继续、保存、交卷、取消 |
| `CANCELLED` | 已取消且不可恢复 | 只读、历史结果查询 |
| `CLOSED` | 时间窗口结束且无进行中阅卷 | 只读、结果查询 |

合法转换：

```text
DRAFT ──publish──> PUBLISHED ──cancel──> CANCELLED
  │                     │
  ├──delete──> (删除)    └──end_time 且无活动记录──> CLOSED
  └──cancel──> CANCELLED
```

`CANCELLED → PUBLISHED`、`CANCELLED → IN_PROGRESS`、`CLOSED → DRAFT` 均被禁止。

## 2. 参与记录状态

| 状态 | 含义 |
| --- | --- |
| `IN_PROGRESS` | 已开始，可保存答案 |
| `SUBMITTED` | 预留的显式提交中间态；当前实现原子转换到 `GRADING` |
| `GRADING` | 答案已冻结，等待或正在阅卷 |
| `GRADED` | 正式成绩已生成 |
| `GRADING_FAILED` | 超过有限重试次数，需人工诊断 |
| `CANCELLED` | 尚未提交时考试被取消，答题数据保留审计 |

合法转换：

```text
IN_PROGRESS ──submit / timeout──> GRADING ──grade success──> GRADED
IN_PROGRESS ──cancel wins───────> CANCELLED
GRADING ──lease retry───────────> GRADING
GRADING ──max attempts──────────> GRADING_FAILED
```

## 3. 并发仲裁

- 交卷使用 `SELECT ... FOR UPDATE` 后条件更新 `IN_PROGRESS → GRADING`。
- 取消与交卷竞争时，以首先提交的合法数据库状态转换作为结果。
- 交卷先发生时，取消保留已经提交的 `GRADING/GRADED` 记录。
- 取消先发生时，`IN_PROGRESS` 记录变为 `CANCELLED`，交卷返回 409。
- 成绩以 `uk_grades_attempt` 唯一约束作最终保护。
- 阅卷执行权必须持有当前 `grading_lease_token`；过期租约由定时任务重新获取。

