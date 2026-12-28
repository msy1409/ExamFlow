<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Clock, DocumentChecked, WarningFilled } from '@element-plus/icons-vue'
import http from '@/api/http'

interface OptionItem {
  key: string
  text: string
}
interface TakeQuestion {
  id: number
  content: string
  type: 'SINGLE' | 'MULTIPLE' | 'TRUE_FALSE'
  options: OptionItem[]
  score: number
  sortOrder: number
  answers: string[]
  answerVersion: number
}
interface AnswerState {
  answers: string[]
  version: number
  status: 'saved' | 'pending' | 'saving' | 'error' | 'conflict'
  error?: string
}

const route = useRoute()
const router = useRouter()
const attemptId = Number(route.params.attemptId)
const loading = ref(true)
const loadError = ref('')
const submitting = ref(false)
const submitted = ref(false)
const exam = ref<any>(null)
const questions = ref<TakeQuestion[]>([])
const states = reactive<Record<number, AnswerState>>({})
const activeIndex = ref(0)
const timers = new Map<number, number>()
const savingSet = new Set<number>()
const deadlineAt = ref(0)
const clockOffset = ref(0)
const remainingSeconds = ref(0)
let countdownTimer: number | undefined
let conflictDialogOpen = false
let offlineWarned = false

const activeQuestion = computed(() => questions.value[activeIndex.value])
const answeredCount = computed(
  () => questions.value.filter((q) => (states[q.id]?.answers.length || 0) > 0).length,
)
const savedCount = computed(
  () =>
    questions.value.filter((q) => states[q.id]?.status === 'saved' && states[q.id]?.answers.length)
      .length,
)
const pendingCount = computed(
  () =>
    questions.value.filter((q) =>
      ['pending', 'saving', 'error', 'conflict'].includes(states[q.id]?.status),
    ).length,
)
const progress = computed(() =>
  questions.value.length ? Math.round((answeredCount.value / questions.value.length) * 100) : 0,
)
const timeText = computed(() => {
  const value = Math.max(0, remainingSeconds.value)
  const hours = Math.floor(value / 3600)
  const minutes = Math.floor((value % 3600) / 60)
  const seconds = value % 60
  return hours > 0
    ? `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
    : `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
})
const urgent = computed(() => remainingSeconds.value <= 300)

function parseLocalDate(value: string) {
  return new Date(value).getTime()
}

function setupStates(items: TakeQuestion[]) {
  for (const question of items) {
    states[question.id] = {
      answers: [...question.answers],
      version: Number(question.answerVersion || 0),
      status: 'saved',
    }
  }
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await http.get(`/attempts/${attemptId}`)
    const data = response.data.data
    if (data.examStatus !== 'IN_PROGRESS') {
      router.replace(data.examStatus === 'GRADED' ? `/results/${attemptId}` : '/my-exams')
      return
    }
    exam.value = data
    questions.value = data.questions
    setupStates(data.questions)
    const serverNow = parseLocalDate(data.serverNow)
    const localNow = Date.now()
    clockOffset.value = serverNow - localNow
    deadlineAt.value = parseLocalDate(data.deadlineAt)
    tick()
    countdownTimer = window.setInterval(tick, 1000)
  } catch (error: any) {
    loadError.value = error.response?.data?.message || '考试恢复失败，请检查网络后重试'
  } finally {
    loading.value = false
  }
}

function tick() {
  const serverEstimate = Date.now() + clockOffset.value
  remainingSeconds.value = Math.max(0, Math.floor((deadlineAt.value - serverEstimate) / 1000))
  if (
    remainingSeconds.value === 0 &&
    !submitting.value &&
    !submitted.value &&
    questions.value.length
  ) {
    submit(true)
  }
}

function isSingle(question: TakeQuestion) {
  return question.type !== 'MULTIPLE'
}

function chooseSingle(question: TakeQuestion, value: string | number | boolean | undefined) {
  const state = states[question.id]
  state.answers = value ? [String(value)] : []
  changeAnswer(question)
}

function changeAnswer(question: TakeQuestion) {
  const state = states[question.id]
  state.status = 'pending'
  state.error = undefined
  if (timers.has(question.id)) window.clearTimeout(timers.get(question.id))
  timers.set(
    question.id,
    window.setTimeout(() => {
      timers.delete(question.id)
      saveQuestion(question)
    }, 650),
  )
}

async function saveQuestion(question: TakeQuestion, silent = false): Promise<boolean> {
  const state = states[question.id]
  if (savingSet.has(question.id) || submitted.value) return false
  const payloadKey = JSON.stringify(state.answers)
  savingSet.add(question.id)
  state.status = 'saving'
  state.error = undefined
  try {
    const response = await http.put(`/attempts/${attemptId}/answers`, {
      questionId: question.id,
      answers: [...state.answers],
      version: state.version,
    })
    const saved = response.data.data
    state.version = Number(saved.version)
    if (JSON.stringify(state.answers) === payloadKey) {
      state.answers = saved.answers
      state.status = 'saved'
    } else {
      state.status = 'pending'
      window.setTimeout(() => saveQuestion(question), 100)
    }
    offlineWarned = false
    return true
  } catch (error: any) {
    if (error.response?.status === 409 && error.response?.data?.code === 40901) {
      state.status = 'conflict'
      state.error = error.response.data.message
      if (!conflictDialogOpen && !silent) {
        conflictDialogOpen = true
        const conflict = error.response.data.data
        await ElMessageBox.alert(
          `${conflict.message}。已采用云端版本 v${conflict.latestVersion}；请确认后再继续作答。`,
          '答案版本冲突',
          { confirmButtonText: '载入最新答案' },
        ).finally(async () => {
          state.answers = conflict.latestAnswers || []
          state.version = Number(conflict.latestVersion)
          state.status = 'saved'
          state.error = undefined
          conflictDialogOpen = false
        })
      }
      return false
    }
    state.status = 'error'
    state.error =
      error.response?.status === 409
        ? error.response?.data?.message || '答题时间已结束'
        : navigator.onLine
          ? '自动保存失败，请重试'
          : '网络已断开，答案仅暂存在本机'
    if (!offlineWarned) {
      offlineWarned = true
      if (!silent) ElMessage.warning(state.error)
    }
    return false
  } finally {
    savingSet.delete(question.id)
  }
}

async function flushPending() {
  for (const question of questions.value) {
    const state = states[question.id]
    if (state.status === 'saved') continue
    if (timers.has(question.id)) {
      window.clearTimeout(timers.get(question.id))
      timers.delete(question.id)
    }
    const result = await saveQuestion(question, true)
    if (!result) return false
  }
  return true
}

async function submit(auto: boolean) {
  if (submitting.value || submitted.value) return
  if (!auto) {
    if (pendingCount.value) {
      const flushed = await flushPending()
      if (!flushed) {
        await ElMessageBox.alert(
          '仍有答案未成功保存到服务端。请先处理版本冲突或恢复网络，避免丢失答案。',
          '尚不能交卷',
          { type: 'warning' },
        )
        return
      }
    }
    await ElMessageBox.confirm(
      `已作答 ${answeredCount.value} / ${questions.value.length} 题。交卷后答案将被冻结，不能继续修改。`,
      '确认交卷',
      { confirmButtonText: '确认交卷', cancelButtonText: '继续检查', type: 'warning' },
    )
  }
  submitting.value = true
  try {
    await http.post(`/attempts/${attemptId}/submit`)
    submitted.value = true
    timers.forEach((timer) => window.clearTimeout(timer))
    ElMessage.success(auto ? '答题时间已到，系统已自动交卷' : '交卷成功')
    await waitForGrade()
  } finally {
    submitting.value = false
  }
}

async function waitForGrade() {
  for (let i = 0; i < 12; i++) {
    try {
      const response = await http.get(`/attempts/${attemptId}/result`)
      if (response.data.data) {
        router.replace(`/results/${attemptId}`)
        return
      }
    } catch (error: any) {
      if (error.response?.status !== 409) throw error
      await http.post(`/attempts/${attemptId}/submit`)
      await new Promise((resolve) => window.setTimeout(resolve, 1200))
    }
  }
  router.replace('/my-exams')
}

function retrySave(question: TakeQuestion) {
  saveQuestion(question)
}

function goto(index: number) {
  activeIndex.value = index
}

function onOnline() {
  ElMessage.success('网络已恢复，正在重新校验考试并同步待保存答案')
  for (const question of questions.value) {
    if (['pending', 'error'].includes(states[question.id].status)) saveQuestion(question)
  }
}

function beforeUnload(event: BeforeUnloadEvent) {
  if (pendingCount.value || submitting.value) {
    event.preventDefault()
    event.returnValue = ''
  }
}

onBeforeRouteLeave(async () => {
  if (submitted.value || !questions.value.length) return true
  if (timers.size || pendingCount.value) {
    try {
      await ElMessageBox.confirm(
        '还有答案正在保存或尚未同步，离开页面可能丢失本地作答。',
        '离开考试',
        {
          type: 'warning',
          confirmButtonText: '仍然离开',
          cancelButtonText: '留在本页',
        },
      )
    } catch {
      return false
    }
  }
  return true
})

onMounted(() => {
  window.addEventListener('online', onOnline)
  window.addEventListener('beforeunload', beforeUnload)
  load()
})
onBeforeUnmount(() => {
  if (countdownTimer) window.clearInterval(countdownTimer)
  timers.forEach((timer) => window.clearTimeout(timer))
  window.removeEventListener('online', onOnline)
  window.removeEventListener('beforeunload', beforeUnload)
})
</script>

<template>
  <div class="exam-screen" v-loading="loading">
    <div v-if="loadError" class="load-error">
      <el-icon><WarningFilled /></el-icon>
      <h1>无法恢复考试</h1>
      <p>{{ loadError }}</p>
      <el-button type="primary" @click="load">重新加载</el-button>
      <el-button @click="router.push('/my-exams')">返回我的考试</el-button>
    </div>
    <template v-else-if="exam">
      <header class="exam-header">
        <div class="exam-brand">
          <span class="mini-logo">EF</span>
          <div>
            <strong>{{ exam.examTitle }}</strong
            ><small>{{ exam.description || '在线考试' }}</small>
          </div>
        </div>
        <div class="save-summary">
          <span v-if="pendingCount" class="pending"
            ><el-icon><Clock /></el-icon>{{ pendingCount }} 题待同步</span
          >
          <span v-else class="all-saved"
            ><el-icon><Check /></el-icon>答案已同步</span
          >
          <span>已保存 {{ savedCount }} 题</span>
        </div>
        <div class="countdown" :class="{ urgent }">
          <span>剩余时间</span><strong>{{ timeText }}</strong>
        </div>
        <el-button
          type="primary"
          :loading="submitting"
          data-testid="submit-exam"
          @click="submit(false)"
        >
          交卷
        </el-button>
      </header>

      <div class="exam-body">
        <aside class="question-nav">
          <div class="nav-head">
            <strong>答题卡</strong><span>{{ answeredCount }} / {{ questions.length }}</span>
          </div>
          <el-progress
            :percentage="progress"
            :show-text="false"
            :stroke-width="6"
            color="#0d607a"
          />
          <div class="nav-grid">
            <button
              v-for="(question, index) in questions"
              :key="question.id"
              type="button"
              :class="{
                active: index === activeIndex,
                answered: states[question.id]?.answers.length,
                error: ['error', 'conflict'].includes(states[question.id]?.status),
              }"
              @click="goto(index)"
            >
              {{ index + 1 }}
            </button>
          </div>
          <div class="legend">
            <span><i class="answered" />已答</span><span><i />未答</span>
            <span><i class="error" />未同步</span>
          </div>
          <div class="focus-note">
            倒计时由服务端时间计算。本地只负责显示，不参与交卷合法性判断。
          </div>
        </aside>

        <main v-if="activeQuestion" class="question-pane">
          <div class="question-meta">
            <span>第 {{ activeIndex + 1 }} 题 / 共 {{ questions.length }} 题</span>
            <div>
              <span class="soft-tag">
                {{
                  activeQuestion.type === 'SINGLE'
                    ? '单选题'
                    : activeQuestion.type === 'MULTIPLE'
                      ? '多选题'
                      : '判断题'
                }}
              </span>
              <strong>{{ activeQuestion.score }} 分</strong>
            </div>
          </div>
          <h1>{{ activeQuestion.content }}</h1>

          <div class="options">
            <template v-if="isSingle(activeQuestion)">
              <button
                v-for="option in activeQuestion.options"
                :key="option.key"
                type="button"
                class="option"
                :class="{ chosen: states[activeQuestion.id].answers.includes(option.key) }"
                @click="chooseSingle(activeQuestion, option.key)"
              >
                <span class="option-letter">{{ option.key }}</span>
                <span class="option-text">{{ option.text }}</span>
                <span class="radio-mark" />
              </button>
            </template>
            <el-checkbox-group
              v-else
              v-model="states[activeQuestion.id].answers"
              class="multi-options"
              @change="changeAnswer(activeQuestion)"
            >
              <el-checkbox
                v-for="option in activeQuestion.options"
                :key="option.key"
                :value="option.key"
                border
              >
                <strong>{{ option.key }}.</strong>{{ option.text }}
              </el-checkbox>
            </el-checkbox-group>
          </div>

          <div class="answer-status" :class="states[activeQuestion.id].status">
            <template v-if="states[activeQuestion.id].status === 'saved'">
              <el-icon><DocumentChecked /></el-icon>
              {{ states[activeQuestion.id].answers.length ? '服务端已保存' : '尚未作答' }} · v{{
                states[activeQuestion.id].version
              }}
            </template>
            <template v-else-if="states[activeQuestion.id].status === 'saving'">
              <el-icon class="is-loading"><Clock /></el-icon>正在保存到服务端…
            </template>
            <template v-else-if="states[activeQuestion.id].status === 'pending'">
              本地已记录，等待同步
            </template>
            <template v-else>
              <el-icon><WarningFilled /></el-icon>
              {{ states[activeQuestion.id].error }}
              <el-button link type="primary" @click="retrySave(activeQuestion)">重试保存</el-button>
            </template>
          </div>

          <div class="pager">
            <el-button :disabled="activeIndex === 0" @click="goto(activeIndex - 1)"
              >上一题</el-button
            >
            <el-button
              v-if="activeIndex < questions.length - 1"
              type="primary"
              @click="goto(activeIndex + 1)"
            >
              下一题
            </el-button>
            <el-button v-else type="primary" @click="submit(false)">检查并交卷</el-button>
          </div>
        </main>
      </div>
    </template>
  </div>
</template>

<style scoped>
.exam-screen {
  min-height: 100vh;
  background:
    radial-gradient(circle at 80% 0, rgba(22, 132, 160, 0.07), transparent 28rem), var(--bg);
}
.load-error {
  min-height: 80vh;
  display: grid;
  place-content: center;
  justify-items: center;
  text-align: center;
}
.load-error > .el-icon {
  font-size: 45px;
  color: #d47059;
}
.load-error h1 {
  margin: 16px 0 7px;
  font-family: var(--font-display);
}
.load-error p {
  color: var(--muted);
}
.exam-header {
  height: 78px;
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 0 clamp(20px, 2.8vw, 46px);
  color: #fff;
  background:
    radial-gradient(circle at 80% -20%, rgba(65, 207, 192, 0.18), transparent 24rem),
    linear-gradient(120deg, #081f33, #0b3c53 62%, #0d5663);
  box-shadow: 0 10px 28px rgba(7, 35, 54, 0.18);
}
.exam-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 230px;
}
.mini-logo {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  background: linear-gradient(145deg, #31c8b6, #1684a0);
  box-shadow: 0 9px 20px rgba(0, 18, 33, 0.24);
  color: #fff;
  font-family: var(--font-display);
  font-weight: 800;
}
.exam-brand strong,
.exam-brand small {
  display: block;
}
.exam-brand strong {
  max-width: 320px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 680;
}
.exam-brand small {
  margin-top: 3px;
  color: #91afc0;
  font-size: 10px;
}
.save-summary {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
  color: #a7c1cf;
  font-size: 10px;
}
.save-summary span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 9px;
  border: 1px solid rgba(255, 255, 255, 0.07);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.055);
}
.save-summary .pending {
  color: #ffd27a;
}
.save-summary .all-saved {
  color: #78e0d5;
}
.countdown {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 8px 13px;
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.075);
}
.countdown span {
  color: #9dbbc9;
  font-size: 10px;
}
.countdown strong {
  min-width: 63px;
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 720;
  font-variant-numeric: tabular-nums;
}
.countdown.urgent strong {
  color: #ffb2b7;
}
.countdown.urgent {
  border-color: rgba(255, 146, 155, 0.24);
  background: rgba(216, 76, 101, 0.16);
}
.exam-body {
  display: grid;
  width: 100%;
  max-width: 1780px;
  grid-template-columns: 286px minmax(0, 1fr);
  gap: 24px;
  margin: 0 auto;
  padding: 28px clamp(18px, 2.4vw, 42px) 64px;
}
.question-nav {
  position: sticky;
  top: 104px;
  align-self: start;
  padding: 21px 20px;
  border: 1px solid var(--line);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.97);
  box-shadow: var(--shadow-sm);
}
.nav-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
}
.nav-head strong {
  color: var(--ink-strong);
  font-size: 14px;
}
.nav-head span {
  padding: 3px 7px;
  border-radius: 999px;
  background: var(--brand-soft);
  color: var(--brand-strong);
  font-size: 11px;
  font-weight: 700;
}
.nav-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
  margin: 17px 0 15px;
}
.nav-grid button {
  aspect-ratio: 1;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--paper-soft);
  color: var(--muted);
  font-size: 11px;
  font-weight: 720;
  cursor: pointer;
  transition:
    transform 0.14s ease,
    border-color 0.14s ease,
    background 0.14s ease,
    color 0.14s ease;
}
.nav-grid button:hover {
  border-color: #9eb6c7;
  background: #fff;
  color: var(--brand-strong);
  transform: translateY(-1px);
}
.nav-grid button.answered {
  border-color: #b6ddd6;
  background: var(--teal-soft);
  color: var(--teal-strong);
}
.nav-grid button.active {
  border-color: var(--brand);
  background: var(--brand-strong);
  box-shadow: 0 7px 16px rgba(13, 96, 122, 0.22);
  color: #fff;
}
.nav-grid button.error {
  border-color: #edb6bf;
  background: var(--danger-soft);
  color: var(--danger);
}
.legend {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  color: var(--muted);
  font-size: 10px;
}
.legend span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.legend i {
  width: 10px;
  height: 10px;
  border: 1px solid var(--line);
  border-radius: 4px;
  background: var(--paper-soft);
}
.legend i.answered {
  background: var(--teal-soft);
  border-color: #9bd0c7;
}
.legend i.error {
  background: var(--danger-soft);
  border-color: #e5a4af;
}
.focus-note {
  margin-top: 19px;
  padding: 12px 13px;
  border: 1px solid rgba(13, 96, 122, 0.08);
  border-radius: 11px;
  background: var(--brand-soft);
  color: #577183;
  font-size: 10px;
  line-height: 1.65;
}
.question-pane {
  min-height: 640px;
  padding: clamp(30px, 4.2vw, 56px);
  border: 1px solid var(--line);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.98);
  box-shadow:
    var(--shadow-sm),
    0 18px 48px rgba(20, 44, 72, 0.065);
}
.question-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: var(--muted);
  font-size: 11px;
  font-weight: 600;
}
.question-meta div {
  display: flex;
  align-items: center;
  gap: 10px;
}
.question-meta strong {
  padding: 5px 9px;
  border-radius: 999px;
  background: var(--amber-soft);
  color: var(--warning);
  font-size: 11px;
}
.question-pane h1 {
  margin: 25px 0 32px;
  color: var(--ink-strong);
  font-family: var(--font-display);
  font-size: clamp(23px, 2.2vw, 31px);
  font-weight: 680;
  line-height: 1.52;
  letter-spacing: -0.03em;
}
.options {
  display: grid;
  gap: 12px;
}
.option {
  width: 100%;
  display: grid;
  grid-template-columns: 42px 1fr 20px;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: var(--paper);
  color: var(--ink);
  text-align: left;
  cursor: pointer;
  transition:
    transform 0.16s ease,
    border-color 0.16s ease,
    background 0.16s ease,
    box-shadow 0.16s ease;
}
.option:hover {
  border-color: #97b7c7;
  background: #fbfdfe;
  transform: translateY(-1px);
}
.option:focus-visible,
.nav-grid button:focus-visible {
  outline: 3px solid rgba(22, 132, 160, 0.2);
  outline-offset: 2px;
}
.option.chosen {
  border-color: var(--brand);
  background: var(--brand-soft);
  box-shadow:
    inset 4px 0 var(--brand),
    0 8px 20px rgba(13, 96, 122, 0.07);
}
.option-letter {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--paper-soft);
  color: var(--ink-soft);
  font-weight: 750;
}
.option.chosen .option-letter {
  border-color: var(--brand);
  background: var(--brand);
  color: #fff;
}
.option-text {
  color: var(--ink);
  font-size: 14px;
  line-height: 1.65;
}
.radio-mark {
  width: 18px;
  height: 18px;
  border: 2px solid #bed0de;
  border-radius: 50%;
}
.option.chosen .radio-mark {
  border: 5px solid var(--brand);
}
.multi-options {
  display: grid;
  gap: 12px;
}
.multi-options :deep(.el-checkbox) {
  width: 100%;
  height: auto;
  margin: 0;
  padding: 15px 18px;
  border-color: var(--line);
  border-radius: 14px;
  background: var(--paper);
  white-space: normal;
  transition:
    border-color 0.16s ease,
    background 0.16s ease,
    box-shadow 0.16s ease;
}
.multi-options :deep(.el-checkbox__inner) {
  width: 18px;
  height: 18px;
  border-radius: 5px;
}
.multi-options :deep(.el-checkbox__label) {
  color: var(--ink);
  font-size: 14px;
  line-height: 1.65;
  white-space: normal;
}
.multi-options :deep(.el-checkbox.is-checked) {
  border-color: var(--brand);
  background: var(--brand-soft);
  box-shadow: inset 4px 0 var(--brand);
}
.answer-status {
  display: flex;
  width: fit-content;
  align-items: center;
  gap: 6px;
  min-height: 22px;
  margin-top: 20px;
  padding: 7px 10px;
  border-radius: 9px;
  background: var(--paper-soft);
  color: var(--muted);
  font-size: 10px;
  font-weight: 600;
}
.answer-status.saved {
  background: var(--success-soft);
  color: var(--success);
}
.answer-status.saving,
.answer-status.pending {
  background: var(--warning-soft);
  color: var(--warning);
}
.answer-status.error,
.answer-status.conflict {
  background: var(--danger-soft);
  color: var(--danger);
}
.pager {
  display: flex;
  justify-content: space-between;
  margin-top: 32px;
  padding-top: 22px;
  border-top: 1px solid var(--line-soft);
}
@media (max-width: 900px) {
  .exam-header {
    height: auto;
    min-height: 76px;
    flex-wrap: wrap;
    gap: 10px;
    padding-top: 10px;
    padding-bottom: 10px;
  }
  .exam-brand {
    flex: 1;
  }
  .save-summary {
    order: 3;
    width: 100%;
    margin: 0;
  }
  .exam-body {
    display: flex;
    flex-direction: column-reverse;
    padding-top: 14px;
  }
  .question-nav {
    position: static;
  }
  .nav-grid {
    grid-template-columns: repeat(10, 1fr);
  }
  .focus-note {
    display: none;
  }
}
@media (max-width: 560px) {
  .question-pane {
    padding: 24px 18px;
  }
  .nav-grid {
    grid-template-columns: repeat(8, 1fr);
  }
  .countdown span {
    display: none;
  }
}
</style>
