<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Clock, EditPen, Right } from '@element-plus/icons-vue'
import http from '@/api/http'

interface StudentExam {
  id: number
  title: string
  description?: string
  startTime: string
  endTime: string
  durationMinutes: number
  passScore: number
  totalScore: number
  status: string
  attemptId?: number
  attemptStatus?: string
  deadlineAt?: string
  score?: number
  passed?: boolean
  canStart: boolean
  serverNow: string
}

const router = useRouter()
const loading = ref(false)
const starting = ref<number>()
const records = ref<StudentExam[]>([])
const filter = ref<'all' | 'available' | 'history'>('all')

const filtered = computed(() => {
  if (filter.value === 'available')
    return records.value.filter((x) => x.canStart && x.attemptStatus !== 'GRADED')
  if (filter.value === 'history') return records.value.filter((x) => x.attemptId)
  return records.value
})

function format(value?: string) {
  return value
    ? new Date(value).toLocaleString('zh-CN', { dateStyle: 'medium', timeStyle: 'short' })
    : '—'
}

function stateText(exam: StudentExam) {
  if (exam.status === 'CANCELLED') return '考试已取消'
  if (exam.attemptStatus === 'IN_PROGRESS') return '正在答题'
  if (exam.attemptStatus === 'GRADING') return '阅卷处理中'
  if (exam.attemptStatus === 'GRADED') return exam.passed ? '已通过' : '未通过'
  if (exam.status === 'CLOSED') return '考试已结束'
  if (new Date(exam.serverNow) < new Date(exam.startTime)) return '即将开始'
  if (new Date(exam.serverNow) >= new Date(exam.endTime)) return '已结束'
  return '可以参加'
}

function stateClass(exam: StudentExam) {
  if (exam.attemptStatus === 'GRADED') return exam.passed ? 'pass' : 'fail'
  if (exam.canStart) return 'ready'
  return 'muted'
}

async function load() {
  loading.value = true
  try {
    const response = await http.get('/exams/mine')
    records.value = response.data.data
  } finally {
    loading.value = false
  }
}

async function start(exam: StudentExam) {
  starting.value = exam.id
  try {
    if (exam.attemptId && exam.attemptStatus !== 'GRADED') {
      router.push(`/take-exam/${exam.attemptId}`)
      return
    }
    if (exam.attemptStatus === 'GRADED') {
      router.push(`/results/${exam.attemptId}`)
      return
    }
    const response = await http.post(`/attempts/start/${exam.id}`)
    router.push(`/take-exam/${response.data.data.attemptId}`)
  } catch (error: any) {
    const message = error.response?.data?.message
    if (message) ElMessage.warning(message)
    await load()
  } finally {
    starting.value = undefined
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <section class="page-head">
      <div>
        <h1>我的考试</h1>
        <p>倒计时以服务端截止时间为准，刷新后答案和剩余时间会从服务端恢复。</p>
      </div>
      <el-segmented
        v-model="filter"
        :options="[
          { label: '全部', value: 'all' },
          { label: '可参加', value: 'available' },
          { label: '历史记录', value: 'history' },
        ]"
      />
    </section>

    <section v-loading="loading" class="exam-grid">
      <article v-for="exam in filtered" :key="exam.id" class="exam-card surface">
        <div class="card-accent" :class="stateClass(exam)" />
        <div class="card-top">
          <span class="state" :class="stateClass(exam)">{{ stateText(exam) }}</span>
          <span class="duration"
            ><el-icon><Clock /></el-icon>{{ exam.durationMinutes }} 分钟</span
          >
        </div>
        <h2>{{ exam.title }}</h2>
        <p>{{ exam.description || '请按时完成考试，交卷后答案不可修改。' }}</p>
        <div class="meta">
          <div>
            <span>开始时间</span><strong>{{ format(exam.startTime) }}</strong>
          </div>
          <div>
            <span>结束时间</span><strong>{{ format(exam.endTime) }}</strong>
          </div>
          <div>
            <span>试卷总分</span><strong>{{ exam.totalScore }} 分</strong>
          </div>
        </div>
        <div v-if="exam.attemptStatus === 'GRADED'" class="score-strip">
          <span>正式成绩</span><strong>{{ exam.score }}</strong
          ><small>/ {{ exam.totalScore }}</small>
        </div>
        <div v-if="exam.attemptStatus === 'IN_PROGRESS' && exam.deadlineAt" class="deadline">
          本次答题截止：{{ format(exam.deadlineAt) }}
        </div>
        <el-button
          v-if="exam.canStart || exam.attemptStatus === 'GRADED'"
          type="primary"
          size="large"
          :loading="starting === exam.id"
          @click="start(exam)"
        >
          <el-icon><EditPen v-if="exam.attemptStatus !== 'GRADED'" /><Right v-else /></el-icon>
          {{
            exam.attemptStatus === 'IN_PROGRESS'
              ? '继续答题'
              : exam.attemptStatus === 'GRADED'
                ? '查看成绩'
                : '进入考试'
          }}
        </el-button>
        <el-button v-else disabled size="large">{{ stateText(exam) }}</el-button>
      </article>
      <div v-if="!filtered.length && !loading" class="surface empty-state">
        <h3>暂时没有符合条件的考试</h3>
        <p>请等待教师发布并为你分配考试。</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.exam-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  min-height: 220px;
}
.exam-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 390px;
  padding: 24px;
  overflow: hidden;
}
.card-accent {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 4px;
  background: #bdc9c7;
}
.card-accent.ready {
  background: var(--brand);
}
.card-accent.pass {
  background: #3a9d78;
}
.card-accent.fail {
  background: #d96a56;
}
.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.state {
  padding: 5px 9px;
  border-radius: 999px;
  background: #edf2f1;
  color: #71817f;
  font-size: 11px;
  font-weight: 700;
}
.state.ready {
  background: var(--brand-soft);
  color: var(--brand-dark);
}
.state.pass {
  background: #e0f3e9;
  color: #287557;
}
.state.fail {
  background: #fce7e3;
  color: #b64f3f;
}
.duration {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--muted);
  font-size: 11px;
}
.exam-card h2 {
  margin: 20px 0 8px;
  font-family: Georgia, 'Songti SC', serif;
  font-size: 23px;
  letter-spacing: -0.03em;
}
.exam-card > p {
  min-height: 40px;
  margin: 0 0 20px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.65;
}
.meta {
  display: grid;
  gap: 10px;
  padding: 15px;
  border-radius: 12px;
  background: #f6f9f8;
}
.meta div {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 11px;
}
.meta span {
  color: var(--muted);
}
.meta strong {
  font-weight: 600;
  text-align: right;
}
.score-strip {
  display: flex;
  align-items: baseline;
  gap: 5px;
  margin-top: 14px;
  color: var(--brand-dark);
}
.score-strip span {
  margin-right: auto;
  color: var(--muted);
  font-size: 11px;
}
.score-strip strong {
  font-family: Georgia, serif;
  font-size: 30px;
}
.score-strip small {
  color: var(--muted);
}
.deadline {
  margin-top: 13px;
  color: #a66d04;
  font-size: 11px;
}
.exam-card .el-button {
  width: 100%;
  margin-top: auto;
  border-radius: 10px;
}
.empty-state {
  grid-column: 1 / -1;
}
@media (max-width: 1100px) {
  .exam-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 680px) {
  .exam-grid {
    grid-template-columns: 1fr;
  }
}
</style>
