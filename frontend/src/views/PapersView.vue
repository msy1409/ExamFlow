<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import {
  ElMessage,
  ElMessageBox,
  type FormInstance,
  type FormRules,
  type TableInstance,
} from 'element-plus'
import { Delete, Plus, Search } from '@element-plus/icons-vue'
import http from '@/api/http'
import ContentSkeleton from '@/components/ContentSkeleton.vue'
import ErrorState from '@/components/ErrorState.vue'

interface Question {
  id: number
  content: string
  type: string
  category: string
  difficulty: string
}
interface Paper {
  id: number
  name: string
  description?: string
  durationMinutes: number
  passScore: number
  totalScore: number
  questions: Array<{ questionId: number; score: number; question: Question }>
  updatedAt?: string
}
interface RandomRule {
  category: string
  type: string
  difficulty: string
  count: number
  score: number
}

const loading = ref(false)
const loadError = ref('')
const saving = ref(false)
const dialogVisible = ref(false)
const dialogTab = ref<'manual' | 'random'>('manual')
const editingId = ref<number>()
const records = ref<Paper[]>([])
const total = ref(0)
const availableQuestions = ref<Question[]>([])
const questionTable = ref<TableInstance>()
const keyword = ref('')
const page = ref(1)
const formRef = ref<FormInstance>()
const selectedScores = reactive<Record<number, number>>({})
const selectedIds = ref<number[]>([])
const form = reactive({
  name: '',
  description: '',
  durationMinutes: 60,
  passScore: 60,
})
const randomForm = reactive({
  name: '',
  description: '',
  durationMinutes: 60,
  passScore: 60,
  rules: [
    { category: '', type: 'SINGLE', difficulty: 'MEDIUM', count: 5, score: 10 },
  ] as RandomRule[],
})
const rules: FormRules = {
  name: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
}
const typeLabel: Record<string, string> = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  TRUE_FALSE: '判断题',
}
const totalScore = computed(() =>
  selectedIds.value.reduce((sum, id) => sum + Number(selectedScores[id] || 0), 0),
)
const randomTotal = computed(() => randomForm.rules.reduce((sum, x) => sum + x.count * x.score, 0))

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await http.get('/papers', {
      params: { keyword: keyword.value, page: page.value, size: 12 },
    })
    records.value = response.data.data.records
    total.value = response.data.data.total
  } catch {
    loadError.value = '试卷数据加载失败，请检查网络连接后重试。'
  } finally {
    loading.value = false
  }
}

async function search() {
  page.value = 1
  await load()
}

async function loadQuestions() {
  const response = await http.get('/questions', { params: { page: 1, size: 100 } })
  availableQuestions.value = response.data.data.records
}

function reset() {
  editingId.value = undefined
  dialogTab.value = 'manual'
  Object.assign(form, { name: '', description: '', durationMinutes: 60, passScore: 60 })
  Object.assign(randomForm, {
    name: '',
    description: '',
    durationMinutes: 60,
    passScore: 60,
    rules: [{ category: '', type: 'SINGLE', difficulty: 'MEDIUM', count: 5, score: 10 }],
  })
  selectedIds.value = []
  Object.keys(selectedScores).forEach((key) => delete selectedScores[Number(key)])
}

async function openCreate(tab: 'manual' | 'random' = 'manual') {
  reset()
  dialogTab.value = tab
  await loadQuestions()
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

async function openEdit(row: Paper) {
  reset()
  const response = await http.get(`/papers/${row.id}`)
  const detail: Paper = response.data.data
  editingId.value = detail.id
  Object.assign(form, {
    name: detail.name,
    description: detail.description || '',
    durationMinutes: detail.durationMinutes,
    passScore: Number(detail.passScore),
  })
  await loadQuestions()
  selectedIds.value = detail.questions.map((x) => x.questionId)
  detail.questions.forEach((x) => (selectedScores[x.questionId] = Number(x.score)))
  dialogVisible.value = true
  await nextTick()
  const chosen = availableQuestions.value.filter((x) => selectedIds.value.includes(x.id))
  chosen.forEach((row) => questionTable.value?.toggleRowSelection(row, true))
}

function onSelectionChange(rows: Question[]) {
  selectedIds.value = rows.map((x) => x.id)
  for (const row of rows) {
    if (!selectedScores[row.id]) selectedScores[row.id] = 5
  }
}

async function saveManual() {
  await formRef.value?.validate()
  if (!selectedIds.value.length) {
    ElMessage.warning('请至少选择一道题')
    return
  }
  if (String(form.name).trim() !== String(randomForm.name).trim()) {
    randomForm.name = form.name
    randomForm.description = form.description
    randomForm.durationMinutes = form.durationMinutes
    randomForm.passScore = form.passScore
  }
  if (Number(form.passScore) > totalScore.value) {
    ElMessage.warning('及格分不能高于试卷总分')
    return
  }
  const payload = {
    ...form,
    questions: selectedIds.value.map((id) => ({
      questionId: id,
      score: Number(selectedScores[id]),
    })),
  }
  saving.value = true
  try {
    if (editingId.value) await http.put(`/papers/${editingId.value}`, payload)
    else await http.post('/papers', payload)
    ElMessage.success(editingId.value ? '试卷已更新' : '试卷已生成')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

function addRule() {
  randomForm.rules.push({ category: '', type: 'SINGLE', difficulty: 'MEDIUM', count: 1, score: 5 })
}

function removeRule(index: number) {
  if (randomForm.rules.length > 1) randomForm.rules.splice(index, 1)
}

async function saveRandom() {
  if (
    !randomForm.name.trim() ||
    randomForm.rules.some((x) => !x.category.trim() || x.count < 1 || x.score <= 0)
  ) {
    ElMessage.warning('请完整填写试卷名称和每条抽题规则')
    return
  }
  if (Number(randomForm.passScore) > randomTotal.value) {
    ElMessage.warning('及格分不能高于规则计算出的总分')
    return
  }
  saving.value = true
  try {
    await http.post('/papers/random', randomForm)
    ElMessage.success('随机组卷成功，所有规则已完整满足')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row: Paper) {
  await ElMessageBox.confirm('只有未被考试引用的试卷可以删除。', '删除试卷', {
    type: 'warning',
    confirmButtonText: '确认删除',
  })
  await http.delete(`/papers/${row.id}`)
  ElMessage.success('试卷已删除')
  await load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <section class="page-head">
      <div>
        <h1>试卷管理</h1>
        <p>手动选题或按规则随机抽题。题目不足时整体失败，绝不静默生成残缺试卷。</p>
      </div>
      <div>
        <el-button :icon="Plus" @click="openCreate('random')">随机组卷</el-button>
        <el-button
          type="primary"
          :icon="Plus"
          data-testid="new-paper"
          @click="openCreate('manual')"
        >
          手动组卷
        </el-button>
      </div>
    </section>
    <section class="surface">
      <div class="toolbar">
        <el-input
          v-model="keyword"
          :prefix-icon="Search"
          clearable
          placeholder="搜索试卷名称"
          style="width: 260px"
          @keyup.enter="search"
          @clear="load"
        />
        <el-button :icon="Search" @click="search">查询</el-button>
      </div>
      <div class="table-wrap">
        <ContentSkeleton v-if="loading && !records.length" variant="table" :columns="6" :rows="8" />
        <ErrorState
          v-else-if="loadError"
          title="试卷加载失败"
          :description="loadError"
          @retry="load"
        />
        <template v-else>
          <el-table v-loading="loading && records.length > 0" :data="records">
            <el-table-column label="试卷" min-width="260">
              <template #default="{ row }">
                <div class="paper-name">
                  <strong>{{ row.name }}</strong
                  ><span>{{ row.description || '暂无描述' }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="题目数" width="90" align="right">
              <template #default="{ row }">{{ row.questions.length }}</template>
            </el-table-column>
            <el-table-column label="总分 / 及格" width="130" align="right">
              <template #default="{ row }">{{ row.totalScore }} / {{ row.passScore }}</template>
            </el-table-column>
            <el-table-column label="时长" width="100" align="right">
              <template #default="{ row }">{{ row.durationMinutes }} 分钟</template>
            </el-table-column>
            <el-table-column label="状态" width="90" align="center">
              <template #default><span class="soft-tag">草稿</span></template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right" align="center">
              <template #default="{ row }">
                <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty><div class="empty-state">还没有试卷，从组卷开始吧</div></template>
          </el-table>
          <div v-if="total > 0" class="pagination">
            <el-pagination
              v-model:current-page="page"
              :total="total"
              :page-size="12"
              layout="total, prev, pager, next"
              @current-change="load"
            />
          </div>
        </template>
      </div>
    </section>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑试卷' : '创建试卷'"
      width="min(960px, 96vw)"
      destroy-on-close
    >
      <el-tabs v-if="!editingId" v-model="dialogTab" class="paper-tabs">
        <el-tab-pane label="手动选题" name="manual" />
        <el-tab-pane label="按规则随机组卷" name="random" />
      </el-tabs>

      <el-form
        v-if="dialogTab === 'manual'"
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
      >
        <div class="form-grid">
          <el-form-item label="试卷名称" prop="name" class="span-2">
            <el-input v-model="form.name" maxlength="160" placeholder="例如：数据结构期中考试" />
          </el-form-item>
          <el-form-item label="考试时长（分钟）">
            <el-input-number v-model="form.durationMinutes" :min="1" :max="600" />
          </el-form-item>
          <el-form-item label="及格分">
            <el-input-number
              v-model="form.passScore"
              :min="0"
              :max="totalScore || 10000"
              :precision="2"
            />
          </el-form-item>
          <el-form-item label="描述" class="span-2">
            <el-input v-model="form.description" maxlength="500" />
          </el-form-item>
        </div>
        <div class="selection-head">
          <div>
            <strong>选择题目</strong
            ><span>已选 {{ selectedIds.length }} 题，总分 {{ totalScore.toFixed(2) }}</span>
          </div>
          <el-tag :type="form.passScore <= totalScore ? 'success' : 'danger'">
            及格线 {{ form.passScore }} / {{ totalScore.toFixed(2) }}
          </el-tag>
        </div>
        <div class="question-pool">
          <el-table
            ref="questionTable"
            :data="availableQuestions"
            row-key="id"
            height="290"
            @selection-change="onSelectionChange"
          >
            <el-table-column type="selection" width="44" reserve-selection />
            <el-table-column prop="content" label="题目" min-width="330" show-overflow-tooltip />
            <el-table-column label="题型" width="82">
              <template #default="{ row }">{{ typeLabel[row.type] }}</template>
            </el-table-column>
            <el-table-column prop="category" label="分类" width="100" />
            <el-table-column label="分值" width="105">
              <template #default="{ row }">
                <el-input-number
                  v-if="selectedIds.includes(row.id)"
                  v-model="selectedScores[row.id]"
                  :min="0.01"
                  :precision="2"
                  size="small"
                  controls-position="right"
                  style="width: 84px"
                />
                <span v-else class="muted">先选择</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="dialog-actions">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" data-testid="save-paper" @click="saveManual">
            {{ editingId ? '保存修改' : '生成试卷' }}
          </el-button>
        </div>
      </el-form>

      <div v-else class="random-pane">
        <el-form label-position="top">
          <div class="form-grid">
            <el-form-item label="试卷名称" class="span-2">
              <el-input v-model="randomForm.name" maxlength="160" />
            </el-form-item>
            <el-form-item label="时长（分钟）">
              <el-input-number v-model="randomForm.durationMinutes" :min="1" :max="600" />
            </el-form-item>
            <el-form-item label="及格分">
              <el-input-number
                v-model="randomForm.passScore"
                :min="0"
                :max="randomTotal || 10000"
                :precision="2"
              />
            </el-form-item>
            <el-form-item label="描述" class="span-2">
              <el-input v-model="randomForm.description" maxlength="500" />
            </el-form-item>
          </div>
        </el-form>
        <div class="selection-head">
          <div><strong>抽题规则</strong><span>规则之间不会抽到同一道题</span></div>
          <el-tag type="success">规则总分 {{ randomTotal.toFixed(2) }}</el-tag>
        </div>
        <div class="rule-head">
          <span>分类</span><span>题型</span><span>难度</span><span>数量</span><span>单题分值</span
          ><span></span>
        </div>
        <div v-for="(rule, index) in randomForm.rules" :key="index" class="rule-row">
          <el-input v-model="rule.category" placeholder="分类" />
          <el-select v-model="rule.type">
            <el-option label="单选题" value="SINGLE" /><el-option label="多选题" value="MULTIPLE" />
            <el-option label="判断题" value="TRUE_FALSE" />
          </el-select>
          <el-select v-model="rule.difficulty">
            <el-option label="简单" value="EASY" /><el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
          <el-input-number v-model="rule.count" :min="1" :max="500" />
          <el-input-number v-model="rule.score" :min="0.01" :precision="2" />
          <el-button text type="danger" :icon="Delete" @click="removeRule(index)" />
        </div>
        <el-button text type="primary" :icon="Plus" @click="addRule">添加规则</el-button>
        <div class="random-note">
          提交时服务端会逐条检查可用题量。任意一条缺少题目，整个组卷事务都会失败并报告具体分类、题型与缺少数量。
        </div>
        <div class="dialog-actions">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="saveRandom">随机生成试卷</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped>
.paper-name strong,
.paper-name span {
  display: block;
}
.paper-name span {
  margin-top: 4px;
  color: var(--muted);
  font-size: 12px;
}
.form-grid {
  display: grid;
  grid-template-columns: 1.1fr 1fr 1fr;
  gap: 0 14px;
}
.span-2 {
  grid-column: span 2;
}
.selection-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 8px 0 10px;
}
.selection-head strong,
.selection-head span {
  display: block;
}
.selection-head span {
  margin-top: 3px;
  color: var(--muted);
  font-size: 11px;
}
.question-pool {
  border: 1px solid var(--line);
  border-radius: 12px;
  overflow: hidden;
}
.muted {
  color: #a2aeac;
  font-size: 11px;
}
.rule-head,
.rule-row {
  display: grid;
  grid-template-columns: 1.2fr 1fr 0.8fr 0.8fr 0.9fr 38px;
  gap: 8px;
  align-items: center;
}
.rule-head {
  padding: 0 4px 7px;
  color: #81928f;
  font-size: 11px;
}
.rule-row {
  margin-bottom: 8px;
}
.rule-row :deep(.el-input-number) {
  width: 100%;
}
.random-note {
  margin: 12px 0 18px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #fff7df;
  color: #87671d;
  font-size: 12px;
  line-height: 1.6;
}
.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}
@media (max-width: 700px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
  .span-2 {
    grid-column: auto;
  }
  .rule-head {
    display: none;
  }
  .rule-row {
    grid-template-columns: 1fr 1fr;
    padding: 12px;
    border: 1px solid var(--line);
    border-radius: 10px;
  }
}
</style>
