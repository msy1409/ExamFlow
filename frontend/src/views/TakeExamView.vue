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
            color="#006d77"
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
  background: #f4f7f5;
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
  font-family: Georgia, 'Songti SC', serif;
}
.load-error p {
  color: var(--muted);
}
.exam-header {
  height: 82px;
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 0 clamp(18px, 3vw, 48px);
  color: #fff;
  background: #123b40;
  box-shadow: 0 8px 25px rgba(10, 48, 52, 0.16);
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
  background: #f3b52f;
  color: #15383d;
  font-family: Georgia, serif;
  font-weight: 900;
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
}
.exam-brand small {
  margin-top: 3px;
  color: #91b7b5;
  font-size: 10px;
}
.save-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-left: auto;
  color: #9bbdbb;
  font-size: 11px;
}
.save-summary span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.save-summary .pending {
  color: #f5c45c;
}
.save-summary .all-saved {
  color: #82d8c8;
}
.countdown {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 9px 14px;
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.08);
}
.countdown span {
  color: #a5c4c2;
  font-size: 10px;
}
.countdown strong {
  min-width: 63px;
  font-family: Georgia, serif;
  font-size: 23px;
  font-variant-numeric: tabular-nums;
}
.countdown.urgent strong {
  color: #ffbd75;
}
.exam-body {
  display: grid;
  grid-template-columns: 260px minmax(0, 850px);
  justify-content: center;
  gap: 22px;
  padding: 28px 20px 60px;
}
.question-nav {
  position: sticky;
  top: 110px;
  align-self: start;
  padding: 21px;
  border: 1px solid var(--line);
  border-radius: 17px;
  background: #fff;
}
.nav-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 14px;
}
.nav-head span {
  color: var(--muted);
  font-size: 11px;
}
.nav-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
  margin: 18px 0;
}
.nav-grid button {
  aspect-ratio: 1;
  border: 1px solid #d8e3e1;
  border-radius: 9px;
  background: #fff;
  color: #6e807f;
  font-weight: 700;
  cursor: pointer;
}
.nav-grid button.answered {
  border-color: #a7d2cc;
  background: #e3f3f0;
  color: #075c63;
}
.nav-grid button.active {
  border-color: var(--brand);
  box-shadow: 0 0 0 2px rgba(0, 109, 119, 0.14);
}
.nav-grid button.error {
  border-color: #e38a77;
  background: #fff0ec;
  color: #bd503e;
}
.legend {
  display: flex;
  gap: 10px;
  color: var(--muted);
  font-size: 9px;
}
.legend span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.legend i {
  width: 9px;
  height: 9px;
  border: 1px solid #cad8d6;
  border-radius: 3px;
}
.legend i.answered {
  background: #d9efeb;
  border-color: #8fc7bf;
}
.legend i.error {
  background: #fbdcd6;
  border-color: #df7c68;
}
.focus-note {
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid #e8efed;
  color: #8b9a99;
  font-size: 10px;
  line-height: 1.6;
}
.question-pane {
  min-height: 610px;
  padding: clamp(28px, 5vw, 56px);
  border: 1px solid var(--line);
  border-radius: 20px;
  background: #fff;
  box-shadow: var(--shadow);
}
.question-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: var(--muted);
  font-size: 12px;
}
.question-meta div {
  display: flex;
  align-items: center;
  gap: 11px;
}
.question-meta strong {
  color: var(--brand-dark);
}
.question-pane h1 {
  margin: 24px 0 32px;
  font-family: Georgia, 'Songti SC', serif;
  font-size: clamp(24px, 3vw, 34px);
  line-height: 1.55;
  letter-spacing: -0.025em;
}
.options {
  display: grid;
  gap: 11px;
}
.option {
  width: 100%;
  display: grid;
  grid-template-columns: 40px 1fr 20px;
  align-items: center;
  gap: 14px;
  padding: 15px 18px;
  border: 1px solid #dce7e4;
  border-radius: 13px;
  background: #fff;
  color: var(--ink);
  text-align: left;
  cursor: pointer;
  transition: 0.16s ease;
}
.option:hover {
  border-color: #8abdb7;
  transform: translateY(-1px);
}
.option.chosen {
  border-color: var(--brand);
  background: #eef8f6;
  box-shadow: inset 4px 0 var(--brand);
}
.option-letter {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border: 1px solid #d4e0de;
  border-radius: 9px;
  font-weight: 800;
}
.option.chosen .option-letter {
  border-color: var(--brand);
  background: var(--brand);
  color: #fff;
}
.option-text {
  line-height: 1.55;
}
.radio-mark {
  width: 17px;
  height: 17px;
  border: 2px solid #c5d4d1;
  border-radius: 50%;
}
.option.chosen .radio-mark {
  border: 5px solid var(--brand);
}
.multi-options {
  display: grid;
  gap: 11px;
}
.multi-options :deep(.el-checkbox) {
  width: 100%;
  height: auto;
  margin: 0;
  padding: 14px 17px;
  border-radius: 12px;
  white-space: normal;
}
.multi-options :deep(.el-checkbox.is-checked) {
  background: #eef8f6;
}
.answer-status {
  display: flex;
  align-items: center;
  gap: 6px;
  min-height: 22px;
  margin-top: 22px;
  color: var(--muted);
  font-size: 11px;
}
.answer-status.saved {
  color: #398568;
}
.answer-status.error,
.answer-status.conflict {
  color: #c45d47;
}
.pager {
  display: flex;
  justify-content: space-between;
  margin-top: 34px;
  padding-top: 22px;
  border-top: 1px solid #e8efed;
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
