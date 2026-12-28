<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import http from '@/api/http'
import ContentSkeleton from '@/components/ContentSkeleton.vue'
import ErrorState from '@/components/ErrorState.vue'

interface Wrong {
  id: number
  examId: number
  examTitle: string
  attemptId: number
  content: string
  type: string
  options: Array<{ key: string; text: string }>
  correctAnswers: string[]
  analysis?: string
  userAnswers: string[]
  score: number
  maxScore: number
  createdAt: string
}

const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const records = ref<Wrong[]>([])
const total = ref(0)
const filters = reactive({ type: '', examId: undefined as number | undefined, page: 1, size: 10 })
const typeLabel: Record<string, string> = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  TRUE_FALSE: '判断题',
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await http.get('/wrong-questions', { params: filters })
    records.value = response.data.data.records
    total.value = response.data.data.total
  } catch {
    loadError.value = '错题数据加载失败，请检查网络连接后重试。'
  } finally {
    loading.value = false
  }
}

async function search() {
  filters.page = 1
  await load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <section class="page-head">
      <div>
        <h1>错题本</h1>
        <p>错题保存的是当次考试快照，原题库后续修改不会改变这里的内容。</p>
      </div>
    </section>
    <section class="surface">
      <div class="toolbar">
        <el-select
          v-model="filters.type"
          clearable
          placeholder="题型"
          style="width: 130px"
          @change="search"
        >
          <el-option label="单选题" value="SINGLE" /><el-option label="多选题" value="MULTIPLE" />
          <el-option label="判断题" value="TRUE_FALSE" />
        </el-select>
        <el-button :icon="Search" @click="load">筛选</el-button>
        <span class="spacer" />
        <el-button v-if="records.length" @click="router.push(`/results/${records[0].attemptId}`)"
          >查看最近成绩</el-button
        >
      </div>
      <ContentSkeleton v-if="loading && !records.length" variant="cards" :rows="4" />
      <ErrorState
        v-else-if="loadError"
        title="错题本加载失败"
        :description="loadError"
        @retry="load"
      />
      <div v-else v-loading="loading && records.length > 0" class="wrong-list">
        <article v-for="(item, index) in records" :key="item.id" class="wrong-card">
          <div class="wrong-head">
            <div>
              <span class="number">{{ (filters.page - 1) * filters.size + index + 1 }}</span>
              <span class="soft-tag">{{ typeLabel[item.type] }}</span>
            </div>
            <span
              >{{ item.examTitle }} ·
              {{ new Date(item.createdAt).toLocaleDateString('zh-CN') }}</span
            >
          </div>
          <h3>{{ item.content }}</h3>
          <div class="option-list">
            <div
              v-for="option in item.options"
              :key="option.key"
              :class="{
                correct: item.correctAnswers.includes(option.key),
                chosen: item.userAnswers.includes(option.key),
              }"
            >
              <strong>{{ option.key }}</strong
              ><span>{{ option.text }}</span>
              <small v-if="item.correctAnswers.includes(option.key)">正确答案</small>
              <small v-if="item.userAnswers.includes(option.key)">你的选择</small>
            </div>
          </div>
          <div class="wrong-foot">
            <span
              >你的答案：<strong>{{ item.userAnswers.join('、') || '未作答' }}</strong></span
            >
            <span
              >正确答案：<strong>{{ item.correctAnswers.join('、') }}</strong></span
            >
            <span
              >得分：<strong>{{ item.score }} / {{ item.maxScore }}</strong></span
            >
          </div>
          <div v-if="item.analysis" class="analysis">
            <strong>解析</strong>
            <p>{{ item.analysis }}</p>
          </div>
        </article>
        <div v-if="!records.length && !loading" class="empty-state">没有错题，继续保持！</div>
      </div>
      <div v-if="total > 0" class="pagination table-wrap">
        <el-pagination
          v-model:current-page="filters.page"
          :page-size="filters.size"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="load"
        />
      </div>
    </section>
  </div>
</template>

<style scoped>
.wrong-list {
  display: grid;
  gap: 16px;
  min-height: 160px;
  padding: 6px 18px 18px;
}
.wrong-card {
  padding: 24px;
  border: 1px solid var(--line);
  border-left: 3px solid #df6e79;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: var(--shadow-xs);
  transition:
    border-color 0.18s ease,
    box-shadow 0.18s ease;
}
.wrong-card:hover {
  border-color: #cdd9e5;
  border-left-color: #df6e79;
  box-shadow: var(--shadow-sm);
}
.wrong-head,
.wrong-head > div {
  display: flex;
  align-items: center;
  gap: 9px;
}
.wrong-head {
  justify-content: space-between;
  color: var(--muted);
  font-size: 10px;
}
.number {
  display: grid;
  width: 28px;
  height: 28px;
  place-items: center;
  border-radius: 9px;
  background: var(--ink-strong);
  color: #fff;
  font-size: 11px;
  font-weight: 750;
}
.wrong-card h3 {
  margin: 18px 0;
  color: var(--ink-strong);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: -0.02em;
  line-height: 1.55;
}
.option-list {
  display: grid;
  gap: 8px;
}
.option-list > div {
  display: grid;
  grid-template-columns: 28px 1fr auto auto;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid var(--line-soft);
  border-radius: 11px;
  background: var(--paper-soft);
  font-size: 12px;
}
.option-list strong {
  display: grid;
  width: 24px;
  height: 24px;
  place-items: center;
  border-radius: 7px;
  background: #e9eef4;
  color: var(--ink-soft);
}
.option-list > div.correct {
  border-color: #b6ddcf;
  background: var(--success-soft);
}
.option-list > div.correct strong {
  background: var(--success);
  color: #fff;
}
.option-list > div.chosen:not(.correct) {
  border-color: #efc1c7;
  background: var(--danger-soft);
}
.option-list > div.chosen:not(.correct) strong {
  background: var(--danger);
  color: #fff;
}
.option-list small {
  padding: 3px 7px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  color: var(--success);
  font-size: 9px;
  font-weight: 650;
}
.wrong-foot {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-top: 16px;
  padding: 11px 13px;
  border-radius: 10px;
  background: #fafbfd;
  color: var(--muted);
  font-size: 10px;
}
.wrong-foot strong {
  color: var(--ink-soft);
}
.analysis {
  margin-top: 13px;
  padding: 13px 14px;
  border: 1px solid #f0e2bd;
  border-radius: 11px;
  background: var(--amber-soft);
  color: #6d5a31;
  font-size: 11px;
  line-height: 1.7;
}
.analysis p {
  display: inline;
  margin: 0 0 0 8px;
}
</style>
