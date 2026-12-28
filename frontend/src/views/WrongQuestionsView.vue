<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import http from '@/api/http'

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
  try {
    const response = await http.get('/wrong-questions', { params: filters })
    records.value = response.data.data.records
    total.value = response.data.data.total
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
      <div v-loading="loading" class="wrong-list">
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
      <div class="pagination table-wrap">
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
  gap: 13px;
  min-height: 160px;
  padding: 0 18px 18px;
}
.wrong-card {
  padding: 22px;
  border: 1px solid var(--line);
  border-left: 4px solid #d56a55;
  border-radius: 14px;
  background: #fff;
}
.wrong-head,
.wrong-head > div {
  display: flex;
  align-items: center;
  gap: 8px;
}
.wrong-head {
  justify-content: space-between;
  color: var(--muted);
  font-size: 11px;
}
.number {
  font-weight: 800;
}
.wrong-card h3 {
  margin: 15px 0;
  font-family: Georgia, 'Songti SC', serif;
  line-height: 1.55;
}
.option-list {
  display: grid;
  gap: 7px;
}
.option-list > div {
  display: grid;
  grid-template-columns: 24px 1fr auto auto;
  gap: 8px;
  padding: 9px 11px;
  border: 1px solid #e3ebe9;
  border-radius: 9px;
  font-size: 12px;
}
.option-list > div.correct {
  border-color: #92c9b2;
  background: #eef8f3;
}
.option-list > div.chosen:not(.correct) {
  border-color: #e5a698;
  background: #fff2ef;
}
.option-list small {
  color: #39765f;
  font-size: 9px;
}
.wrong-foot {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-top: 14px;
  color: var(--muted);
  font-size: 11px;
}
.wrong-foot strong {
  color: var(--ink);
}
.analysis {
  margin-top: 13px;
  padding: 12px;
  border-radius: 9px;
  background: #f7f9f8;
  color: #586d6f;
  font-size: 12px;
  line-height: 1.6;
}
.analysis p {
  display: inline;
  margin: 0 0 0 8px;
}
</style>
