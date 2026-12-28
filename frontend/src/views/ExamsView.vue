<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { ArrowDown, Plus, Search } from '@element-plus/icons-vue'
import http from '@/api/http'
import ContentSkeleton from '@/components/ContentSkeleton.vue'
import ErrorState from '@/components/ErrorState.vue'

interface Paper {
  id: number
  name: string
  durationMinutes: number
  passScore: number
  totalScore: number
  questions: unknown[]
}
interface Student {
  id: number
  username: string
  realName: string
}
interface Exam {
  id: number
  paperId: number
  title: string
  description?: string
  startTime: string
  endTime: string
  durationMinutes: number
  passScore: number
  totalScore: number
  status: string
  studentIds: number[]
  stats: {
    assignedCount: number
    startedCount: number
    submittedCount: number
    averageScore: number
    passRate: number
  }
}

const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref<number>()
const records = ref<Exam[]>([])
const total = ref(0)
const papers = ref<Paper[]>([])
const students = ref<Student[]>([])
const filters = reactive({ keyword: '', status: '', page: 1, size: 12 })
const formRef = ref<FormInstance>()
const form = reactive({
  paperId: undefined as number | undefined,
  title: '',
  description: '',
  startTime: '',
  endTime: '',
  durationMinutes: 60,
  studentIds: [] as number[],
})
const rules: FormRules = {
  paperId: [{ required: true, message: '请选择试卷', trigger: 'change' }],
  title: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
}
const statusLabel: Record<string, string> = {
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  CANCELLED: '已取消',
  CLOSED: '已关闭',
}
const statusType: Record<string, 'info' | 'success' | 'danger' | 'warning'> = {
  DRAFT: 'info',
  PUBLISHED: 'success',
  CANCELLED: 'danger',
  CLOSED: 'warning',
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await http.get('/exams', { params: filters })
    records.value = response.data.data.records
    total.value = response.data.data.total
  } catch {
    loadError.value = '考试数据加载失败，请检查网络连接后重试。'
  } finally {
    loading.value = false
  }
}

async function search() {
  filters.page = 1
  await load()
}

async function loadOptions() {
  const [paperResponse, studentResponse] = await Promise.all([
    http.get('/papers', { params: { page: 1, size: 100 } }),
    http.get('/student-directory'),
  ])
  papers.value = paperResponse.data.data.records
  students.value = studentResponse.data.data
}

function reset() {
  editingId.value = undefined
  Object.assign(form, {
    paperId: undefined,
    title: '',
    description: '',
    startTime: '',
    endTime: '',
    durationMinutes: 60,
    studentIds: [],
  })
  formRef.value?.clearValidate()
}

async function openCreate() {
  reset()
  await loadOptions()
  dialogVisible.value = true
}

function onPaperChange(id: number) {
  const paper = papers.value.find((item) => item.id === id)
  if (paper) form.durationMinutes = paper.durationMinutes
}

async function openEdit(row: Exam) {
  reset()
  await loadOptions()
  editingId.value = row.id
  Object.assign(form, {
    paperId: row.paperId,
    title: row.title,
    description: row.description || '',
    startTime: row.startTime,
    endTime: row.endTime,
    durationMinutes: row.durationMinutes,
    studentIds: [...row.studentIds],
  })
  dialogVisible.value = true
}

async function save() {
  await formRef.value?.validate()
  if (form.endTime <= form.startTime) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  saving.value = true
  try {
    if (editingId.value) await http.put(`/exams/${editingId.value}`, form)
    else await http.post('/exams', form)
    ElMessage.success(editingId.value ? '考试草稿已更新' : '考试草稿已创建')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function publish(row: Exam) {
  await ElMessageBox.confirm(
    '发布后将冻结题目内容、选项、正确答案、解析和分值，并生成不可变快照。发布后不能再修改题目和参与人。',
    '发布考试',
    { type: 'warning', confirmButtonText: '确认发布' },
  )
  await http.post(`/exams/${row.id}/publish`)
  ElMessage.success('考试已发布，题目快照创建完成')
  await load()
}

async function cancel(row: Exam) {
  await ElMessageBox.confirm(
    '取消后学生不能开始或继续答题；已经完成的成绩和错题会保留，且第一版不支持恢复。',
    '取消考试',
    { type: 'warning', confirmButtonText: '确认取消考试', confirmButtonClass: 'el-button--danger' },
  )
  await http.post(`/exams/${row.id}/cancel`)
  ElMessage.success('考试已取消')
  await load()
}

async function remove(row: Exam) {
  await ElMessageBox.confirm('只允许删除尚未发布的草稿。', '删除考试草稿', { type: 'warning' })
  await http.delete(`/exams/${row.id}`)
  ElMessage.success('草稿已删除')
  await load()
}

function handleRowCommand(row: Exam, command: string) {
  if (command === 'cancel') void cancel(row)
  if (command === 'remove') void remove(row)
}

onMounted(load)
</script>

<template>
  <div class="page">
    <section class="page-head">
      <div>
        <h1>考试管理</h1>
        <p>安排考试窗口、指定学生并发布。状态转换和题目快照由服务端事务保证。</p>
      </div>
      <el-button type="primary" :icon="Plus" data-testid="new-exam" @click="openCreate"
        >创建考试</el-button
      >
    </section>
    <section class="surface">
      <div class="toolbar">
        <el-input
          v-model="filters.keyword"
          :prefix-icon="Search"
          clearable
          placeholder="搜索考试名称"
          style="width: 260px"
          @keyup.enter="search"
          @clear="load"
        />
        <el-select
          v-model="filters.status"
          clearable
          placeholder="状态"
          style="width: 130px"
          @change="load"
        >
          <el-option label="草稿" value="DRAFT" /><el-option label="已发布" value="PUBLISHED" />
          <el-option label="已取消" value="CANCELLED" /><el-option label="已关闭" value="CLOSED" />
        </el-select>
        <el-button :icon="Search" @click="search">查询</el-button>
      </div>
      <div class="table-wrap">
        <ContentSkeleton v-if="loading && !records.length" variant="table" :columns="6" :rows="8" />
        <ErrorState
          v-else-if="loadError"
          title="考试加载失败"
          :description="loadError"
          @retry="load"
        />
        <template v-else>
          <el-table v-loading="loading && records.length > 0" :data="records">
            <el-table-column label="考试" min-width="230">
              <template #default="{ row }">
                <div class="exam-title">
                  <strong>{{ row.title }}</strong>
                  <span>{{ formatTime(row.startTime) }} 至 {{ formatTime(row.endTime) }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="92" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType[row.status]" effect="plain">{{
                  statusLabel[row.status]
                }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="参与情况" width="145" align="right">
              <template #default="{ row }">
                <div class="stat-cell">
                  <strong>{{ row.stats.submittedCount }} / {{ row.stats.assignedCount }}</strong>
                  <span>已交卷 / 已指定</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="平均分" width="90" align="right">
              <template #default="{ row }">{{ row.stats.averageScore }}</template>
            </el-table-column>
            <el-table-column label="及格率" width="90" align="right">
              <template #default="{ row }">{{ row.stats.passRate }}%</template>
            </el-table-column>
            <el-table-column label="操作" min-width="245" fixed="right" align="center">
              <template #default="{ row }">
                <el-button v-if="row.status === 'DRAFT'" link type="primary" @click="openEdit(row)"
                  >编辑</el-button
                >
                <el-button v-if="row.status === 'DRAFT'" link type="success" @click="publish(row)"
                  >发布</el-button
                >
                <el-dropdown
                  v-if="row.status === 'DRAFT'"
                  trigger="click"
                  @command="handleRowCommand(row, $event)"
                >
                  <el-button link class="more-actions">
                    更多<el-icon><ArrowDown /></el-icon>
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="cancel">取消考试</el-dropdown-item>
                      <el-dropdown-item command="remove" divided>删除草稿</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
                <el-button
                  v-if="row.status === 'PUBLISHED'"
                  link
                  type="warning"
                  @click="cancel(row)"
                >
                  取消
                </el-button>
                <el-button
                  v-if="['PUBLISHED', 'CLOSED', 'CANCELLED'].includes(row.status)"
                  link
                  @click="router.push({ path: '/exam-results', query: { examId: row.id } })"
                >
                  成绩
                </el-button>
              </template>
            </el-table-column>
            <template #empty><div class="empty-state">暂无考试</div></template>
          </el-table>
          <div v-if="total > 0" class="pagination">
            <el-pagination
              v-model:current-page="filters.page"
              :total="total"
              :page-size="filters.size"
              layout="total, prev, pager, next"
              @current-change="load"
            />
          </div>
        </template>
      </div>
    </section>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑考试草稿' : '创建考试'"
      width="min(700px, 95vw)"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="考试名称" prop="title" class="span-2">
            <el-input v-model="form.title" maxlength="180" data-testid="exam-title" />
          </el-form-item>
          <el-form-item label="试卷" prop="paperId">
            <el-select v-model="form.paperId" style="width: 100%" @change="onPaperChange">
              <el-option
                v-for="paper in papers"
                :key="paper.id"
                :label="paper.name"
                :value="paper.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="开始时间" prop="startTime" class="span-2">
            <el-date-picker
              v-model="form.startTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="选择开始时间"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="结束时间" prop="endTime">
            <el-date-picker
              v-model="form.endTime"
              type="datetime"
              value-format="YYYY-MM-DDTHH:mm:ss"
              placeholder="选择结束时间"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="答题时长（分钟）">
            <el-input-number
              v-model="form.durationMinutes"
              :min="1"
              :max="600"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="参加学生" class="span-2">
            <el-select
              v-model="form.studentIds"
              multiple
              filterable
              collapse-tags
              collapse-tags-tooltip
              style="width: 100%"
            >
              <el-option
                v-for="student in students"
                :key="student.id"
                :label="`${student.realName} (@${student.username})`"
                :value="student.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="考试说明" class="span-2">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
            />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" data-testid="save-exam" @click="save"
          >保存草稿</el-button
        >
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.exam-title strong,
.exam-title span,
.stat-cell strong,
.stat-cell span {
  display: block;
}
.exam-title span,
.stat-cell span {
  margin-top: 4px;
  color: var(--muted);
  font-size: 11px;
}
.stat-cell strong {
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 720;
}
.more-actions .el-icon {
  margin-left: 3px;
  font-size: 12px;
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 0 14px;
}
.span-2 {
  grid-column: span 2;
}
@media (max-width: 600px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
  .span-2 {
    grid-column: auto;
  }
}
</style>
