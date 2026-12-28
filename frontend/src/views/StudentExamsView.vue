<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Clock, EditPen, Right } from '@element-plus/icons-vue'
import http from '@/api/http'
import ContentSkeleton from '@/components/ContentSkeleton.vue'
import ErrorState from '@/components/ErrorState.vue'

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
const loadError = ref('')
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
  loadError.value = ''
  try {
    const response = await http.get('/exams/mine')
    records.value = response.data.data
  } catch {
    loadError.value = '考试安排加载失败，请检查网络连接后重试。'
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

    <ContentSkeleton v-if="loading && !records.length" variant="cards" :rows="6" />
    <ErrorState
      v-else-if="loadError"
      title="考试安排加载失败"
      :description="loadError"
      @retry="load"
    />
    <section v-else v-loading="loading && records.length > 0" class="exam-grid">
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
  grid-template-columns: repeat(auto-fill, minmax(315px, 1fr));
  gap: 18px;
  min-height: 220px;
}
.exam-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 408px;
  padding: 22px 22px 20px;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.97);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}
.exam-card::before {
  content: '';
  position: absolute;
  top: -80px;
  right: -70px;
  width: 180px;
  height: 180px;
  border: 26px solid rgba(13, 96, 122, 0.035);
  border-radius: 50%;
  pointer-events: none;
}
.exam-card:hover {
  border-color: rgba(176, 195, 211, 0.95);
  box-shadow: 0 18px 42px rgba(20, 44, 72, 0.1);
  transform: translateY(-3px);
}
.card-accent {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 3px;
  background: #b6c5d2;
}
.card-accent.ready {
  background: linear-gradient(90deg, var(--brand), var(--brand-bright));
}
.card-accent.pass {
  background: linear-gradient(90deg, var(--teal), #43c4a7);
}
.card-accent.fail {
  background: linear-gradient(90deg, #dd6d72, #e99b88);
}
.card-top {
  position: relative;
  z-index: 1;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.state {
  padding: 5px 10px;
  border: 1px solid rgba(111, 130, 149, 0.1);
  border-radius: 999px;
  background: #f0f4f7;
  color: #617488;
  font-size: 10px;
  font-weight: 750;
}
.state.ready {
  background: var(--brand-soft);
  color: var(--brand-strong);
}
.state.pass {
  background: var(--success-soft);
  color: var(--success);
}
.state.fail {
  background: var(--danger-soft);
  color: var(--danger);
}
.duration {
  display: flex;
  align-items: center;
  gap: 5px;
  color: var(--muted);
  font-size: 10px;
  font-weight: 600;
}
.exam-card h2 {
  position: relative;
  z-index: 1;
  margin: 19px 0 8px;
  color: var(--ink-strong);
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 730;
  letter-spacing: -0.035em;
  line-height: 1.35;
}
.exam-card > p {
  position: relative;
  z-index: 1;
  min-height: 42px;
  margin: 0 0 18px;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.7;
}
.meta {
  position: relative;
  z-index: 1;
  display: grid;
  gap: 0;
  padding: 5px 14px;
  border: 1px solid var(--line-soft);
  border-radius: 13px;
  background: var(--paper-soft);
}
.meta div {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px solid var(--line-soft);
  font-size: 10px;
}
.meta div:last-child {
  border-bottom: 0;
}
.meta span {
  color: var(--muted);
}
.meta strong {
  color: var(--ink-soft);
  font-weight: 650;
  text-align: right;
}
.score-strip {
  display: flex;
  align-items: baseline;
  gap: 5px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--line-soft);
  color: var(--brand-strong);
}
.score-strip span {
  margin-right: auto;
  color: var(--muted);
  font-size: 10px;
  font-weight: 650;
}
.score-strip strong {
  font-family: var(--font-display);
  font-size: 29px;
  font-weight: 760;
  letter-spacing: -0.04em;
}
.score-strip small {
  color: var(--muted);
}
.deadline {
  margin-top: 13px;
  padding: 9px 11px;
  border-radius: 9px;
  background: var(--warning-soft);
  color: var(--warning);
  font-size: 10px;
  font-weight: 600;
}
.exam-card .el-button {
  width: 100%;
  margin-top: auto;
  border-radius: 11px;
}
.empty-state {
  grid-column: 1 / -1;
}
@media (max-width: 680px) {
  .exam-grid {
    grid-template-columns: 1fr;
  }
}
</style>
