<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Back, Check, Clock, Close } from '@element-plus/icons-vue'
import http from '@/api/http'

interface OptionItem {
  key: string
  text: string
}
interface AnswerDetail {
  questionId: number
  content: string
  type: string
  options: OptionItem[]
  correctAnswers: string[]
  analysis?: string
  userAnswers: string[]
  correct: boolean
  score: number
  maxScore: number
}
interface GradeView {
  attemptId: number
  examId: number
  examTitle: string
  studentId: number
  studentName: string
  score: number
  passScore: number
  totalScore: number
  passed: boolean
  examStatus: string
  submittedAt: string
  gradedAt: string
  details: AnswerDetail[]
  answersPublished: boolean
}

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const grading = ref(false)
const result = ref<GradeView>()
const attemptId = Number(route.params.attemptId)
const percentage = computed(() =>
  result.value
    ? Math.round((Number(result.value.score) / Number(result.value.totalScore)) * 100)
    : 0,
)
const typeLabel: Record<string, string> = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  TRUE_FALSE: '判断题',
}

function format(value: string) {
  return new Date(value).toLocaleString('zh-CN', { dateStyle: 'medium', timeStyle: 'short' })
}

function printResult() {
  window.print()
}

async function load() {
  loading.value = true
  grading.value = false
  try {
    const response = await http.get(`/attempts/${attemptId}/result`)
    result.value = response.data.data
  } catch (error: any) {
    if (error.response?.status === 409) grading.value = true
  } finally {
    loading.value = false
  }
}

async function retryGrading() {
  try {
    await http.post(`/attempts/${attemptId}/submit`)
  } catch {
    // The normal error handler presents the server message.
  }
  await load()
}

function isUser(option: string, detail: AnswerDetail) {
  return detail.userAnswers.includes(option)
}
function isCorrect(option: string, detail: AnswerDetail) {
  return detail.correctAnswers.includes(option)
}

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <section class="page-head no-print">
      <div>
        <el-button text :icon="Back" @click="router.back()">返回</el-button>
        <h1>成绩详情</h1>
        <p>成绩与逐题结果来自正式阅卷记录和考试快照。</p>
      </div>
      <el-button @click="printResult">打印成绩单</el-button>
    </section>

    <section v-if="grading" class="surface grading-state">
      <el-icon class="is-loading"><Clock /></el-icon>
      <h2>阅卷正在处理中</h2>
      <p>答案已经冻结。阅卷失败或进程中断后会由定时任务安全重试。</p>
      <el-button type="primary" @click="retryGrading">刷新阅卷结果</el-button>
    </section>

    <template v-else-if="result">
      <section class="result-hero surface">
        <div
          class="score-ring"
          :class="{ failed: !result.passed }"
          :style="{ '--progress': `${percentage * 3.6}deg` }"
        >
          <div>
            <strong>{{ result.score }}</strong
            ><span>/ {{ result.totalScore }}</span>
          </div>
        </div>
        <div class="hero-copy">
          <span class="result-label" :class="{ failed: !result.passed }">
            {{ result.passed ? '考试通过' : '未达及格线' }}
          </span>
          <h2>{{ result.examTitle }}</h2>
          <p>{{ result.studentName }} · 交卷于 {{ format(result.submittedAt) }}</p>
          <div class="result-facts">
            <div>
              <span>得分率</span><strong>{{ percentage }}%</strong>
            </div>
            <div>
              <span>及格线</span><strong>{{ result.passScore }}</strong>
            </div>
            <div>
              <span>正确答案</span
              ><strong>{{ result.details.filter((x) => x.correct).length }} 题</strong>
            </div>
            <div>
              <span>错题 / 未答</span
              ><strong>{{ result.details.filter((x) => !x.correct).length }} 题</strong>
            </div>
          </div>
        </div>
      </section>

      <section class="review-heading">
        <div>
          <h2>逐题回顾</h2>
          <p>多选题需完全匹配才得分，少选和错选均不得分。</p>
        </div>
        <el-tag :type="result.answersPublished ? 'success' : 'info'">
          {{ result.answersPublished ? '答案与解析已公开' : '仅显示成绩' }}
        </el-tag>
      </section>

      <section class="details">
        <article
          v-for="(detail, index) in result.details"
          :key="detail.questionId"
          class="surface detail-card"
          :class="{ incorrect: !detail.correct }"
        >
          <div class="detail-head">
            <span class="number">{{ index + 1 }}</span>
            <div class="detail-title">
              <div>
                <span class="soft-tag">{{ typeLabel[detail.type] }}</span>
                <small>{{ detail.score }} / {{ detail.maxScore }} 分</small>
              </div>
              <h3>{{ detail.content }}</h3>
            </div>
            <span class="verdict" :class="{ wrong: !detail.correct }">
              <el-icon><Check v-if="detail.correct" /><Close v-else /></el-icon>
              {{ detail.correct ? '回答正确' : '回答错误' }}
            </span>
          </div>
          <div class="review-options">
            <div
              v-for="option in detail.options"
              :key="option.key"
              class="review-option"
              :class="{
                correct: isCorrect(option.key, detail),
                chosen: isUser(option.key, detail),
              }"
            >
              <span class="letter">{{ option.key }}</span>
              <span>{{ option.text }}</span>
              <small v-if="isCorrect(option.key, detail)">正确答案</small>
              <small v-if="isUser(option.key, detail)">你的选择</small>
            </div>
          </div>
          <div class="answer-summary">
            <span
              >你的答案：<strong>{{ detail.userAnswers.join('、') || '未作答' }}</strong></span
            >
            <span
              >正确答案：<strong>{{ detail.correctAnswers.join('、') }}</strong></span
            >
          </div>
          <div v-if="detail.analysis" class="analysis">
            <strong>题目解析</strong>
            <p>{{ detail.analysis }}</p>
          </div>
        </article>
      </section>
    </template>
  </div>
</template>

<style scoped>
.no-print {
  align-items: flex-end;
}
.no-print > div > .el-button {
  margin-bottom: 5px;
}
.grading-state {
  padding: 70px 20px;
  text-align: center;
}
.grading-state > .el-icon {
  font-size: 45px;
  color: var(--brand);
}
.grading-state h2 {
  font-family: Georgia, 'Songti SC', serif;
}
.grading-state p {
  color: var(--muted);
}
.result-hero {
  display: flex;
  align-items: center;
  gap: clamp(28px, 5vw, 70px);
  padding: clamp(28px, 5vw, 56px);
  background: radial-gradient(circle at 92% 10%, rgba(243, 167, 18, 0.12), transparent 26%), #fff;
}
.score-ring {
  --progress: 0deg;
  width: 180px;
  height: 180px;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 50%;
  background: conic-gradient(var(--brand) var(--progress), #e6efed 0);
}
.score-ring::before {
  content: '';
  position: absolute;
}
.score-ring.failed {
  background: conic-gradient(#d8614d var(--progress), #f0e8e5 0);
}
.score-ring div {
  width: 145px;
  height: 145px;
  display: grid;
  place-content: center;
  border-radius: 50%;
  background: #fff;
  text-align: center;
}
.score-ring strong,
.score-ring span {
  display: block;
}
.score-ring strong {
  font-family: Georgia, serif;
  font-size: 49px;
  color: var(--brand-dark);
}
.score-ring.failed strong {
  color: #b74d3d;
}
.score-ring span {
  color: var(--muted);
  font-size: 11px;
}
.hero-copy {
  flex: 1;
}
.result-label {
  color: #29805f;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.12em;
}
.result-label.failed {
  color: #bd523f;
}
.hero-copy h2 {
  margin: 8px 0;
  font-family: Georgia, 'Songti SC', serif;
  font-size: clamp(27px, 4vw, 42px);
  letter-spacing: -0.04em;
}
.hero-copy > p {
  margin: 0;
  color: var(--muted);
}
.result-facts {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-top: 27px;
}
.result-facts div {
  padding: 12px;
  border-radius: 11px;
  background: #f3f8f7;
}
.result-facts span,
.result-facts strong {
  display: block;
}
.result-facts span {
  color: var(--muted);
  font-size: 10px;
}
.result-facts strong {
  margin-top: 5px;
  font-family: Georgia, 'Songti SC', serif;
  font-size: 19px;
}
.review-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
}
.review-heading h2 {
  margin: 0;
  font-family: Georgia, 'Songti SC', serif;
}
.review-heading p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 12px;
}
.details {
  display: grid;
  gap: 15px;
}
.detail-card {
  padding: 25px;
  border-left: 4px solid #52a486;
}
.detail-card.incorrect {
  border-left-color: #d86b56;
}
.detail-head {
  display: flex;
  align-items: flex-start;
  gap: 15px;
}
.number {
  width: 35px;
  height: 35px;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 10px;
  background: #edf4f2;
  font-weight: 800;
}
.detail-title {
  flex: 1;
}
.detail-title > div {
  display: flex;
  align-items: center;
  gap: 9px;
}
.detail-title small {
  color: var(--muted);
}
.detail-title h3 {
  margin: 11px 0 0;
  font-family: Georgia, 'Songti SC', serif;
  font-size: 18px;
  line-height: 1.55;
}
.verdict {
  display: flex;
  align-items: center;
  gap: 4px;
  color: #2c8766;
  font-size: 11px;
  font-weight: 700;
}
.verdict.wrong {
  color: #c05340;
}
.review-options {
  display: grid;
  gap: 8px;
  margin: 20px 0 17px 50px;
}
.review-option {
  display: grid;
  grid-template-columns: 28px 1fr auto auto;
  align-items: center;
  gap: 9px;
  padding: 10px 12px;
  border: 1px solid #e1eae8;
  border-radius: 10px;
  font-size: 12px;
}
.review-option.correct {
  border-color: #8cc8ae;
  background: #edf8f2;
}
.review-option.chosen:not(.correct) {
  border-color: #e8a99d;
  background: #fff3f0;
}
.letter {
  font-weight: 800;
}
.review-option small {
  padding: 3px 6px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.75);
  color: #427a67;
  font-size: 9px;
}
.review-option.chosen:not(.correct) small {
  color: #af4c3b;
}
.answer-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-left: 50px;
  color: var(--muted);
  font-size: 11px;
}
.answer-summary strong {
  color: var(--ink);
}
.analysis {
  margin: 17px 0 0 50px;
  padding: 14px 16px;
  border-radius: 10px;
  background: #f7f9f8;
  color: #53696b;
  font-size: 12px;
  line-height: 1.7;
}
.analysis p {
  margin: 5px 0 0;
}
@media (max-width: 760px) {
  .result-hero {
    flex-direction: column;
    text-align: center;
  }
  .result-facts {
    grid-template-columns: repeat(2, 1fr);
  }
  .detail-head {
    flex-wrap: wrap;
  }
  .verdict {
    margin-left: 50px;
  }
  .review-options,
  .answer-summary,
  .analysis {
    margin-left: 0;
  }
  .review-option {
    grid-template-columns: 28px 1fr;
  }
}
@media print {
  .no-print {
    display: none;
  }
  .detail-card {
    break-inside: avoid;
  }
}
</style>
