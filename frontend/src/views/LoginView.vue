<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Check, Lock, UserFilled } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const mode = ref<'login' | 'register'>('login')
const loading = ref(false)
const formRef = ref<FormInstance>()
const loginForm = reactive({ username: 'teacher', password: '' })
const registerForm = reactive({ username: '', realName: '', email: '', password: '' })

const loginRules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}
const registerRules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{3,30}$/, message: '3-30 位字母、数字或下划线', trigger: 'blur' },
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, max: 72, message: '密码长度为 8-72 位', trigger: 'blur' },
  ],
}

async function submitLogin() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await auth.login(loginForm.username, loginForm.password)
    ElMessage.success('登录成功')
    router.replace(String(route.query.redirect || '/dashboard'))
  } finally {
    loading.value = false
  }
}

async function submitRegister() {
  await formRef.value?.validate()
  loading.value = true
  try {
    await auth.register(registerForm)
    ElMessage.success('注册成功，请登录')
    loginForm.username = registerForm.username
    loginForm.password = ''
    mode.value = 'login'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="story">
      <div class="story-inner">
        <div class="logo"><span>E</span><i>F</i></div>
        <p class="eyebrow">EXAMINATION, WITHOUT THE NOISE</p>
        <h1>让考试回归<br /><em>教学本身。</em></h1>
        <p class="lead">
          ExamFlow 把出题、组卷、发布、答题、阅卷和成绩分析放进一条清晰、可靠的工作流。
        </p>
        <div class="proof">
          <div>
            <el-icon><Check /></el-icon><span>服务端计时与自动保存</span>
          </div>
          <div>
            <el-icon><Check /></el-icon><span>不可变考试题目快照</span>
          </div>
          <div>
            <el-icon><Check /></el-icon><span>可自部署、可二次开发</span>
          </div>
        </div>
        <div class="quote">
          <span>01</span>
          <p>清晰的状态机，可靠的交卷，真实的统计。</p>
        </div>
      </div>
    </section>

    <section class="access">
      <div class="access-card">
        <div class="mobile-logo"><span>E</span><i>F</i> ExamFlow</div>
        <p class="kicker">{{ mode === 'login' ? 'WELCOME BACK' : 'JOIN EXAMFLOW' }}</p>
        <h2>{{ mode === 'login' ? '登录工作台' : '创建学生账号' }}</h2>
        <p class="hint">
          {{ mode === 'login' ? '使用你的账号继续今天的工作。' : '注册账号默认拥有学生角色。' }}
        </p>

        <el-form
          v-if="mode === 'login'"
          ref="formRef"
          :model="loginForm"
          :rules="loginRules"
          label-position="top"
          size="large"
          @keyup.enter="submitLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="loginForm.username"
              :prefix-icon="UserFilled"
              placeholder="请输入用户名"
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="loginForm.password"
              :prefix-icon="Lock"
              type="password"
              show-password
              placeholder="请输入密码"
            />
          </el-form-item>
          <el-button
            type="primary"
            class="submit"
            :loading="loading"
            data-testid="login-submit"
            @click="submitLogin"
          >
            进入 ExamFlow
          </el-button>
        </el-form>

        <el-form
          v-else
          ref="formRef"
          :model="registerForm"
          :rules="registerRules"
          label-position="top"
          size="large"
        >
          <div class="two-col">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="registerForm.username" placeholder="字母、数字或下划线" />
            </el-form-item>
            <el-form-item label="姓名" prop="realName">
              <el-input v-model="registerForm.realName" placeholder="你的姓名" />
            </el-form-item>
          </div>
          <el-form-item label="邮箱（可选）" prop="email">
            <el-input v-model="registerForm.email" placeholder="name@example.com" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="registerForm.password"
              type="password"
              show-password
              placeholder="至少 8 位"
            />
          </el-form-item>
          <el-button type="primary" class="submit" :loading="loading" @click="submitRegister">
            创建账号
          </el-button>
        </el-form>

        <div class="switch">
          {{ mode === 'login' ? '还没有学生账号？' : '已经有账号？' }}
          <button type="button" @click="mode = mode === 'login' ? 'register' : 'login'">
            {{ mode === 'login' ? '立即注册' : '返回登录' }}
          </button>
        </div>
        <p v-if="mode === 'login'" class="demo">
          演示账号：admin / teacher / student（密码见 README）
        </p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(420px, 1.08fr) minmax(420px, 0.92fr);
  background: #f5f8f6;
}
.story {
  position: relative;
  display: flex;
  align-items: center;
  padding: clamp(42px, 7vw, 110px);
  overflow: hidden;
  color: #fff;
  background:
    linear-gradient(145deg, rgba(7, 57, 62, 0.94), rgba(8, 77, 82, 0.92)),
    repeating-linear-gradient(115deg, transparent 0 36px, rgba(255, 255, 255, 0.04) 37px 38px);
}
.story::before,
.story::after {
  content: '';
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(163, 226, 219, 0.17);
}
.story::before {
  width: 470px;
  height: 470px;
  right: -260px;
  top: -160px;
  box-shadow: 0 0 0 70px rgba(151, 219, 213, 0.04);
}
.story::after {
  width: 240px;
  height: 240px;
  left: -130px;
  bottom: -80px;
  background: rgba(243, 181, 47, 0.09);
}
.story-inner {
  position: relative;
  z-index: 1;
  max-width: 680px;
}
.logo,
.mobile-logo {
  display: flex;
  align-items: center;
  font-family: Georgia, 'Songti SC', serif;
  font-weight: 800;
  font-size: 25px;
}
.logo span,
.mobile-logo span {
  width: 45px;
  height: 45px;
  display: inline-grid;
  place-items: center;
  margin-right: -1px;
  border-radius: 13px 0 0 13px;
  background: #f3b52f;
  color: #123b40;
}
.logo i,
.mobile-logo i {
  width: 45px;
  height: 45px;
  display: inline-grid;
  place-items: center;
  margin-right: 12px;
  border-radius: 0 13px 13px 0;
  background: #fff;
  color: #123b40;
  font-style: normal;
}
.eyebrow,
.kicker {
  margin: 60px 0 14px;
  color: #7bd4cb;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.22em;
}
h1 {
  margin: 0;
  font-family: Georgia, 'Songti SC', serif;
  font-size: clamp(48px, 6.2vw, 88px);
  line-height: 1.03;
  letter-spacing: -0.055em;
}
h1 em {
  color: #f4bd45;
  font-style: normal;
}
.lead {
  max-width: 560px;
  margin: 30px 0;
  color: #bdd6d4;
  font-size: 17px;
  line-height: 1.8;
}
.proof {
  display: grid;
  gap: 13px;
  color: #e2efed;
}
.proof div {
  display: flex;
  align-items: center;
  gap: 10px;
}
.proof .el-icon {
  width: 23px;
  height: 23px;
  border-radius: 50%;
  background: rgba(123, 212, 203, 0.15);
  color: #83ded5;
}
.quote {
  display: flex;
  gap: 17px;
  align-items: center;
  margin-top: 68px;
  padding-top: 24px;
  border-top: 1px solid rgba(255, 255, 255, 0.13);
  color: #9ebdbc;
}
.quote span {
  font-family: Georgia, serif;
  font-size: 29px;
  color: #f4bd45;
}
.quote p {
  margin: 0;
}
.access {
  display: grid;
  place-items: center;
  padding: 42px clamp(28px, 6vw, 92px);
}
.access-card {
  width: min(100%, 460px);
}
.mobile-logo {
  display: none;
  margin-bottom: 50px;
}
.access .kicker {
  margin: 0 0 10px;
  color: var(--brand);
}
h2 {
  margin: 0;
  font-family: Georgia, 'Songti SC', serif;
  font-size: 38px;
  letter-spacing: -0.04em;
}
.hint {
  margin: 10px 0 30px;
  color: var(--muted);
}
.submit {
  width: 100%;
  height: 48px;
  margin-top: 6px;
  border-radius: 11px;
  font-weight: 700;
}
.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
.switch {
  margin-top: 24px;
  text-align: center;
  color: var(--muted);
  font-size: 14px;
}
.switch button {
  border: 0;
  background: none;
  color: var(--brand);
  font: inherit;
  font-weight: 700;
  cursor: pointer;
}
.demo {
  margin-top: 22px;
  padding: 11px;
  border-radius: 10px;
  background: #edf4f2;
  color: #70817f;
  text-align: center;
  font-size: 11px;
}
@media (max-width: 880px) {
  .login-page {
    display: block;
  }
  .story {
    display: none;
  }
  .access {
    min-height: 100vh;
  }
  .mobile-logo {
    display: flex;
  }
}
</style>
