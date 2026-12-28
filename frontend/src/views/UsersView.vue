<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import ContentSkeleton from '@/components/ContentSkeleton.vue'
import ErrorState from '@/components/ErrorState.vue'

interface User {
  id: number
  username: string
  realName: string
  email?: string
  role: 'ADMIN' | 'TEACHER' | 'STUDENT'
  enabled: boolean
  createdAt: string
}

const auth = useAuthStore()
const loading = ref(false)
const loadError = ref('')
const saving = ref(false)
const dialogVisible = ref(false)
const records = ref<User[]>([])
const total = ref(0)
const formRef = ref<FormInstance>()
const filters = reactive({
  keyword: '',
  role: '',
  enabled: undefined as boolean | undefined,
  page: 1,
  size: 15,
})
const form = reactive({
  username: '',
  password: '',
  realName: '',
  email: '',
  role: 'STUDENT' as User['role'],
})
const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,30}$/, message: '3-30 位字母、数字或下划线', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 8, max: 72, message: '密码长度为 8-72 位', trigger: 'blur' },
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
}
const roleLabel: Record<string, string> = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await http.get('/admin/users', { params: filters })
    records.value = response.data.data.records
    total.value = response.data.data.total
  } catch {
    loadError.value = '用户数据加载失败，请检查网络连接后重试。'
  } finally {
    loading.value = false
  }
}

async function search() {
  filters.page = 1
  await load()
}

function openCreate() {
  Object.assign(form, { username: '', password: '', realName: '', email: '', role: 'STUDENT' })
  dialogVisible.value = true
}

async function create() {
  await formRef.value?.validate()
  saving.value = true
  try {
    await http.post('/admin/users', form)
    ElMessage.success('用户已创建')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function changeRole(user: User, role: User['role']) {
  if (user.id === auth.user?.id && role !== 'ADMIN') {
    ElMessage.warning('不能移除自己的管理员角色')
    return
  }
  await http.put(`/admin/users/${user.id}`, { role, enabled: user.enabled })
  ElMessage.success('角色已更新')
  await load()
}

async function toggleEnabled(user: User, enabled: boolean) {
  if (!enabled) {
    await ElMessageBox.confirm('停用后，该用户现有登录凭证会立即失效。', '停用账号', {
      type: 'warning',
      confirmButtonText: '确认停用',
    })
  }
  await http.put(`/admin/users/${user.id}`, { role: user.role, enabled })
  ElMessage.success(enabled ? '账号已启用' : '账号已停用')
  await load()
}

onMounted(load)
</script>

<template>
  <div class="page">
    <section class="page-head">
      <div>
        <h1>用户管理</h1>
        <p>管理员维护账号角色与启用状态。停用账号会立即阻止其继续访问系统。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">创建用户</el-button>
    </section>
    <section class="surface">
      <div class="toolbar">
        <el-input
          v-model="filters.keyword"
          :prefix-icon="Search"
          clearable
          placeholder="用户名、姓名或邮箱"
          style="width: 250px"
          @keyup.enter="search"
          @clear="load"
        />
        <el-select
          v-model="filters.role"
          clearable
          placeholder="角色"
          style="width: 130px"
          @change="load"
        >
          <el-option label="管理员" value="ADMIN" /><el-option label="教师" value="TEACHER" />
          <el-option label="学生" value="STUDENT" />
        </el-select>
        <el-select
          v-model="filters.enabled"
          clearable
          placeholder="状态"
          style="width: 120px"
          @change="load"
        >
          <el-option label="已启用" :value="true" /><el-option label="已停用" :value="false" />
        </el-select>
        <el-button :icon="Search" @click="search">查询</el-button>
      </div>
      <div class="table-wrap">
        <ContentSkeleton v-if="loading && !records.length" variant="table" :columns="4" :rows="9" />
        <ErrorState
          v-else-if="loadError"
          title="用户列表加载失败"
          :description="loadError"
          @retry="load"
        />
        <template v-else>
          <el-table v-loading="loading && records.length > 0" :data="records">
            <el-table-column label="用户" min-width="220">
              <template #default="{ row }">
                <div class="user-cell">
                  <span>{{ row.realName.slice(0, 1) }}</span>
                  <div>
                    <strong>{{ row.realName }}</strong
                    ><small>@{{ row.username }} · {{ row.email || '未填写邮箱' }}</small>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="角色" width="150" align="center">
              <template #default="{ row }">
                <el-select
                  :model-value="row.role"
                  size="small"
                  :disabled="row.id === auth.user?.id"
                  @change="changeRole(row, $event)"
                >
                  <el-option
                    v-for="(label, value) in roleLabel"
                    :key="value"
                    :label="label"
                    :value="value"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="启用状态" width="120" align="center">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.enabled"
                  :disabled="row.id === auth.user?.id"
                  inline-prompt
                  active-text="启用"
                  inactive-text="停用"
                  @change="toggleEnabled(row, Boolean($event))"
                />
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="180" align="right">
              <template #default="{ row }">
                {{
                  new Date(row.createdAt).toLocaleString('zh-CN', {
                    dateStyle: 'medium',
                    timeStyle: 'short',
                  })
                }}
              </template>
            </el-table-column>
            <template #empty>
              <div class="empty-state">没有符合条件的用户，可调整筛选条件或创建新账号</div>
            </template>
          </el-table>
          <div v-if="total > 0" class="pagination">
            <el-pagination
              v-model:current-page="filters.page"
              :page-size="filters.size"
              :total="total"
              layout="total, prev, pager, next"
              @current-change="load"
            />
          </div>
        </template>
      </div>
    </section>

    <el-dialog v-model="dialogVisible" title="创建用户" width="min(560px, 94vw)" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="用户名" prop="username"
            ><el-input v-model="form.username"
          /></el-form-item>
          <el-form-item label="姓名" prop="realName"
            ><el-input v-model="form.realName"
          /></el-form-item>
          <el-form-item label="初始密码" prop="password">
            <el-input v-model="form.password" type="password" show-password />
          </el-form-item>
          <el-form-item label="角色" prop="role">
            <el-select v-model="form.role" style="width: 100%">
              <el-option label="管理员" value="ADMIN" /><el-option label="教师" value="TEACHER" />
              <el-option label="学生" value="STUDENT" />
            </el-select>
          </el-form-item>
          <el-form-item label="邮箱（可选）" class="span-2"
            ><el-input v-model="form.email"
          /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="create">创建账号</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.user-cell > span {
  width: 35px;
  height: 35px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: linear-gradient(145deg, var(--brand-soft), var(--teal-soft));
  color: var(--brand-strong);
  font-weight: 750;
}
.user-cell strong,
.user-cell small {
  display: block;
}
.user-cell small {
  margin-top: 3px;
  color: var(--muted);
  font-size: 10px;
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
