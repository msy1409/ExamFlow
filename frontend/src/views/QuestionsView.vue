<script setup lang="ts">
import { computed, h, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Download, Plus, Search, Upload } from '@element-plus/icons-vue'
import http from '@/api/http'
import ContentSkeleton from '@/components/ContentSkeleton.vue'
import ErrorState from '@/components/ErrorState.vue'

interface OptionItem {
  key: string
  text: string
}
interface Question {
  id?: number
  content: string
  type: 'SINGLE' | 'MULTIPLE' | 'TRUE_FALSE'
  options: OptionItem[]
  correctAnswers: string[]
  analysis?: string
  category: string
  difficulty: 'EASY' | 'MEDIUM' | 'HARD'
  updatedAt?: string
}

const loading = ref(false)
const loadError = ref('')
const saving = ref(false)
const importing = ref(false)
const dialogVisible = ref(false)
const editingId = ref<number>()
const records = ref<Question[]>([])
const total = ref(0)
const fileInput = ref<HTMLInputElement>()
const filters = reactive({ keyword: '', category: '', type: '', difficulty: '', page: 1, size: 12 })
const formRef = ref<FormInstance>()
const blankForm = (): Question => ({
  content: '',
  type: 'SINGLE',
  options: [
    { key: 'A', text: '' },
    { key: 'B', text: '' },
    { key: 'C', text: '' },
    { key: 'D', text: '' },
  ],
  correctAnswers: [],
  analysis: '',
  category: '',
  difficulty: 'MEDIUM',
})
const form = reactive<Question>(blankForm())
const rules: FormRules = {
  content: [{ required: true, message: '请输入题目内容', trigger: 'blur' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  category: [{ required: true, message: '请输入分类', trigger: 'blur' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
}
const singleAnswer = computed({
  get: () => form.correctAnswers[0] || '',
  set: (value: string) => (form.correctAnswers = value ? [value] : []),
})

const typeLabel: Record<string, string> = {
  SINGLE: '单选题',
  MULTIPLE: '多选题',
  TRUE_FALSE: '判断题',
}
const difficultyLabel: Record<string, string> = { EASY: '简单', MEDIUM: '中等', HARD: '困难' }
const difficultyClass: Record<string, string> = { EASY: 'easy', MEDIUM: 'medium', HARD: 'hard' }

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await http.get('/questions', { params: filters })
    records.value = response.data.data.records
    total.value = response.data.data.total
  } catch {
    loadError.value = '题库数据加载失败，请检查网络连接后重试。'
  } finally {
    loading.value = false
  }
}

async function search() {
  filters.page = 1
  await load()
}

function resetForm() {
  Object.assign(form, blankForm())
  editingId.value = undefined
  formRef.value?.clearValidate()
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

function formatOptions(options: OptionItem[]) {
  return options.map((option) => `${option.key}. ${option.text}`).join(' / ')
}

async function openEdit(row: Question) {
  resetForm()
  editingId.value = row.id
  Object.assign(form, JSON.parse(JSON.stringify(row)))
  dialogVisible.value = true
}

function onTypeChange(value: string) {
  form.correctAnswers = []
  if (value === 'TRUE_FALSE') {
    form.options = [
      { key: 'A', text: '正确' },
      { key: 'B', text: '错误' },
    ]
  } else if (form.options.length < 2) {
    form.options = [
      { key: 'A', text: '' },
      { key: 'B', text: '' },
    ]
  }
}

function addOption() {
  if (form.options.length >= 8) return
  const next = String.fromCharCode(65 + form.options.length)
  form.options.push({ key: next, text: '' })
}

function removeOption(index: number) {
  if (form.options.length <= 2) return
  const removed = form.options[index].key
  form.options.splice(index, 1)
  form.options.forEach((item, idx) => (item.key = String.fromCharCode(65 + idx)))
  form.correctAnswers = form.correctAnswers.filter((item) => item !== removed)
}

async function save() {
  await formRef.value?.validate()
  if (form.options.some((item) => !item.text.trim())) {
    ElMessage.warning('请填写全部选项内容')
    return
  }
  if (!form.correctAnswers.length) {
    ElMessage.warning('请选择正确答案')
    return
  }
  saving.value = true
  try {
    if (editingId.value) await http.put(`/questions/${editingId.value}`, form)
    else await http.post('/questions', form)
    ElMessage.success(editingId.value ? '题目已更新' : '题目已创建')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row: Question) {
  await ElMessageBox.confirm('删除后新试卷将不能选择此题，已发布考试的快照不受影响。', '删除题目', {
    type: 'warning',
    confirmButtonText: '确认删除',
  })
  await http.delete(`/questions/${row.id}`)
  ElMessage.success('题目已删除')
  await load()
}

async function importFile(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return
  importing.value = true
  try {
    const body = new FormData()
    body.append('file', file)
    const response = await http.post('/questions/import', body)
    const result = response.data.data
    if (result.failed) {
      ElMessageBox.alert(
        h('div', { class: 'import-result-message' }, [
          h('p', `成功 ${result.success} 条，失败 ${result.failed} 条。`),
          ...result.errors
            .slice(0, 8)
            .map((item: { row: number; message: string }) =>
              h('p', `第 ${item.row} 行：${item.message}`),
            ),
        ]),
        '导入结果',
      )
    } else {
      ElMessage.success(`成功导入 ${result.success} 道题`)
    }
    await load()
  } finally {
    importing.value = false
    target.value = ''
  }
}

async function exportFile() {
  const response = await http.get('/questions/export', { responseType: 'blob' })
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = 'examflow-questions.xlsx'
  link.click()
  URL.revokeObjectURL(url)
}

onMounted(load)
</script>

<template>
  <div class="page">
    <section class="page-head">
      <div>
        <h1>题库管理</h1>
        <p>统一维护题目、答案与解析，每次修改都不会改变已发布考试的题目快照。</p>
      </div>
      <el-button type="primary" :icon="Plus" data-testid="new-question" @click="openCreate"
        >新建题目</el-button
      >
    </section>

    <section class="surface">
      <div class="toolbar">
        <el-input
          v-model="filters.keyword"
          :prefix-icon="Search"
          clearable
          placeholder="搜索题目内容"
          style="width: 240px"
          @keyup.enter="search"
          @clear="load"
        />
        <el-input
          v-model="filters.category"
          clearable
          placeholder="分类"
          style="width: 130px"
          @keyup.enter="search"
        />
        <el-select
          v-model="filters.type"
          clearable
          placeholder="题型"
          style="width: 130px"
          @change="load"
        >
          <el-option label="单选题" value="SINGLE" />
          <el-option label="多选题" value="MULTIPLE" />
          <el-option label="判断题" value="TRUE_FALSE" />
        </el-select>
        <el-select
          v-model="filters.difficulty"
          clearable
          placeholder="难度"
          style="width: 120px"
          @change="load"
        >
          <el-option label="简单" value="EASY" />
          <el-option label="中等" value="MEDIUM" />
          <el-option label="困难" value="HARD" />
        </el-select>
        <el-button :icon="Search" @click="search">筛选</el-button>
        <span class="spacer" />
        <input
          ref="fileInput"
          hidden
          type="file"
          accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
          @change="importFile"
        />
        <el-button :icon="Upload" :loading="importing" @click="fileInput?.click()"
          >导入 Excel</el-button
        >
        <el-button :icon="Download" @click="exportFile">导出 Excel</el-button>
      </div>
      <div class="table-wrap">
        <ContentSkeleton v-if="loading && !records.length" variant="table" :columns="6" :rows="8" />
        <ErrorState
          v-else-if="loadError"
          title="题库加载失败"
          :description="loadError"
          @retry="load"
        />
        <template v-else>
          <el-table v-loading="loading && records.length > 0" :data="records" row-key="id">
            <el-table-column label="题目内容" min-width="330">
              <template #default="{ row }">
                <div class="question-cell">
                  <strong>{{ row.content }}</strong>
                  <span>{{ formatOptions(row.options) }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="题型" width="100" align="center">
              <template #default="{ row }">
                <span class="soft-tag">{{ typeLabel[row.type] }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="category" label="分类" width="120" show-overflow-tooltip />
            <el-table-column label="难度" width="90" align="center">
              <template #default="{ row }">
                <span class="difficulty" :class="difficultyClass[row.difficulty]">
                  {{ difficultyLabel[row.difficulty] }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="正确答案" width="105" align="center">
              <template #default="{ row }">{{ row.correctAnswers.join('、') }}</template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty><div class="empty-state">还没有符合条件的题目</div></template>
          </el-table>
          <div v-if="total > 0" class="pagination">
            <el-pagination
              v-model:current-page="filters.page"
              v-model:page-size="filters.size"
              :total="total"
              layout="total, prev, pager, next"
              @current-change="load"
            />
          </div>
        </template>
      </div>
    </section>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑题目' : '新建题目'"
      width="min(720px, 94vw)"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="题目内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="3"
            maxlength="5000"
            show-word-limit
          />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="题型" prop="type">
            <el-select v-model="form.type" style="width: 100%" @change="onTypeChange">
              <el-option label="单选题" value="SINGLE" />
              <el-option label="多选题" value="MULTIPLE" />
              <el-option label="判断题" value="TRUE_FALSE" />
            </el-select>
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-input v-model="form.category" placeholder="例如：计算机网络" />
          </el-form-item>
          <el-form-item label="难度" prop="difficulty">
            <el-select v-model="form.difficulty" style="width: 100%">
              <el-option label="简单" value="EASY" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="选项">
          <div class="option-editor">
            <div v-for="(option, index) in form.options" :key="option.key" class="option-row">
              <span class="option-key">{{ option.key }}</span>
              <el-input
                v-model="option.text"
                :disabled="form.type === 'TRUE_FALSE'"
                :placeholder="`选项 ${option.key}`"
              />
              <el-button
                v-if="form.type !== 'TRUE_FALSE'"
                :disabled="form.options.length <= 2"
                circle
                text
                @click="removeOption(index)"
                >−</el-button
              >
            </div>
            <el-button v-if="form.type !== 'TRUE_FALSE'" text type="primary" @click="addOption">
              + 添加选项
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="正确答案">
          <el-radio-group v-if="form.type !== 'MULTIPLE'" v-model="singleAnswer">
            <el-radio v-for="item in form.options" :key="item.key" :value="item.key">
              {{ item.key }}
            </el-radio>
          </el-radio-group>
          <el-checkbox-group v-else v-model="form.correctAnswers">
            <el-checkbox v-for="item in form.options" :key="item.key" :value="item.key">
              {{ item.key }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="答案解析">
          <el-input v-model="form.analysis" type="textarea" :rows="2" maxlength="10000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" data-testid="save-question" @click="save"
          >保存题目</el-button
        >
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.question-cell strong {
  display: -webkit-box;
  overflow: hidden;
  color: var(--ink);
  font-size: 13px;
  line-height: 1.5;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.question-cell span {
  display: block;
  margin-top: 5px;
  overflow: hidden;
  color: #879694;
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.difficulty {
  font-size: 12px;
  font-weight: 700;
}
.difficulty.easy {
  color: #2f8f71;
}
.difficulty.medium {
  color: #b47805;
}
.difficulty.hard {
  color: #cf594c;
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}
.option-editor {
  width: 100%;
}
.option-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}
.option-key {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 8px;
  background: var(--brand-soft);
  color: var(--brand-dark);
  font-weight: 800;
}
@media (max-width: 650px) {
  .form-grid {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
