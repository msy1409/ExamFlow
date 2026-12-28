<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import http from '@/api/http'
import ContentSkeleton from '@/components/ContentSkeleton.vue'
import ErrorState from '@/components/ErrorState.vue'

interface Exam {
  id: number
  title: string
  status: string
  totalScore: number
  passScore: number
}
interface Row {
  attemptId: number
  studentId: number
  username: string
  studentName: string
  examStatus: string
  startedAt: string
  submittedAt?: string
  score?: number
  passed?: boolean
}

const route = useRoute()
const router = useRouter()
const exams = ref<Exam[]>([])
const rows = ref<Row[]>([])
const total = ref(0)
const loading = ref(false)
const loadError = ref('')
const filters = reactive({
  examId: route.query.examId ? Number(route.query.examId) : (undefined as number | undefined),
  status: '',
  page: 1,
  size: 15,
})
const statusLabel: Record<string, string> = {
  IN_PROGRESS: '答题中',
  GRADING: '阅卷中',
  GRADED: '已阅卷',
  GRADING_FAILED: '阅卷异常',
  CANCELLED: '已取消',
  SUBMITTED: '已提交',
}

function format(value?: string) {
  return value
    ? new Date(value).toLocaleString('zh-CN', { dateStyle: 'short', timeStyle: 'short' })
    : '—'
}

async function loadExams() {
  const response = await http.get('/exams', {
    params: { page: 1, size: 100, status: 'PUBLISHED' },
  })
  const closed = await http.get('/exams', { params: { page: 1, size: 100, status: 'CLOSED' } })
  exams.value = [...response.data.data.records, ...closed.data.data.records]
  if (!filters.examId && exams.value.length) filters.examId = exams.value[0].id
}

async function loadResults() {
  loadError.value = ''
  if (!filters.examId) {
    rows.value = []
    total.value = 0
    return
  }
  loading.value = true
  try {
    const response = await http.get(`/exams/${filters.examId}/results`, {
      params: { status: filters.status, page: filters.page, size: filters.size },
    })
    rows.value = response.data.data.records
    total.value = response.data.data.total
  } catch {
    loadError.value = '成绩记录加载失败，请检查网络连接后重试。'
  } finally {
    loading.value = false
  }
}

async function onExamChange() {
  filters.page = 1
  await loadResults()
}

async function reload() {
  try {
    await loadExams()
  } catch {
    loadError.value = '考试列表加载失败，请稍后重试。'
    return
  }
  await loadResults()
}

onMounted(reload)
</script>

<template>
  <div class="page">
    <section class="page-head">
      <div>
        <h1>成绩管理</h1>
        <p>参与情况、交卷状态与成绩均直接查询正式数据库记录。</p>
      </div>
    </section>
    <section class="surface">
      <div class="toolbar">
        <el-select
          v-model="filters.examId"
          filterable
          placeholder="选择考试"
          style="width: 300px"
          @change="onExamChange"
        >
          <el-option v-for="exam in exams" :key="exam.id" :label="exam.title" :value="exam.id" />
        </el-select>
        <el-select
          v-model="filters.status"
          clearable
          placeholder="答题状态"
          style="width: 140px"
          @change="onExamChange"
        >
          <el-option label="答题中" value="IN_PROGRESS" />
          <el-option label="阅卷中" value="GRADING" />
          <el-option label="已阅卷" value="GRADED" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
        <el-button @click="loadResults">刷新</el-button>
      </div>
      <div class="table-wrap">
        <ContentSkeleton v-if="loading && !rows.length" variant="table" :columns="7" :rows="9" />
        <ErrorState
          v-else-if="loadError"
          title="成绩记录加载失败"
          :description="loadError"
          @retry="reload"
        />
        <template v-else>
          <el-table v-loading="loading && rows.length > 0" :data="rows">
            <el-table-column label="学生" min-width="180">
              <template #default="{ row }">
                <div class="student">
                  <strong>{{ row.studentName }}</strong
                  ><span>@{{ row.username }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="110" align="center">
              <template #default="{ row }">
                <el-tag
                  :type="
                    row.examStatus === 'GRADED'
                      ? 'success'
                      : row.examStatus === 'CANCELLED'
                        ? 'danger'
                        : 'warning'
                  "
                  effect="plain"
                >
                  {{ statusLabel[row.examStatus] || row.examStatus }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="开始作答" width="150" align="center">
              <template #default="{ row }">{{ format(row.startedAt) }}</template>
            </el-table-column>
            <el-table-column label="交卷时间" width="150" align="center">
              <template #default="{ row }">{{ format(row.submittedAt) }}</template>
            </el-table-column>
            <el-table-column label="成绩" width="90" align="right">
              <template #default="{ row }">
                <strong class="score">{{ row.score ?? '—' }}</strong>
              </template>
            </el-table-column>
            <el-table-column label="结果" width="90" align="center">
              <template #default="{ row }">
                <span v-if="row.passed === true" class="pass">通过</span>
                <span v-else-if="row.passed === false" class="fail">未通过</span>
                <span v-else>—</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right" align="center">
              <template #default="{ row }">
                <el-button
                  v-if="row.score != null"
                  link
                  type="primary"
                  @click="router.push(`/results/${row.attemptId}`)"
                >
                  答题详情
                </el-button>
              </template>
            </el-table-column>
            <template #empty><div class="empty-state">该考试暂无参与记录</div></template>
          </el-table>
          <div v-if="total > 0" class="pagination">
            <el-pagination
              v-model:current-page="filters.page"
              :page-size="filters.size"
              :total="total"
              layout="total, prev, pager, next"
              @current-change="loadResults"
            />
          </div>
        </template>
      </div>
    </section>
  </div>
</template>

<style scoped>
.student strong,
.student span {
  display: block;
}
.student span {
  margin-top: 3px;
  color: var(--muted);
  font-size: 11px;
}
.score {
  font-family: var(--font-display);
  font-size: 19px;
  font-weight: 720;
}
.pass {
  color: #27805e;
  font-weight: 700;
}
.fail {
  color: #c05441;
  font-weight: 700;
}
</style>
