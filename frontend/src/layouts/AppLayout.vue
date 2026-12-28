<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  Collection,
  DataAnalysis,
  Document,
  EditPen,
  Grid,
  List,
  Menu,
  Reading,
  Tickets,
  User,
} from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const mobileMenuOpen = ref(false)

const navItems = computed(() => {
  const role = auth.user?.role
  const all = [
    {
      path: '/dashboard',
      label: '数据总览',
      icon: DataAnalysis,
      roles: ['ADMIN', 'TEACHER', 'STUDENT'],
    },
    { path: '/questions', label: '题库管理', icon: Collection, roles: ['ADMIN', 'TEACHER'] },
    { path: '/papers', label: '试卷管理', icon: Document, roles: ['ADMIN', 'TEACHER'] },
    { path: '/exams', label: '考试管理', icon: Tickets, roles: ['ADMIN', 'TEACHER'] },
    { path: '/exam-results', label: '成绩管理', icon: Grid, roles: ['ADMIN', 'TEACHER'] },
    { path: '/my-exams', label: '我的考试', icon: Reading, roles: ['STUDENT'] },
    { path: '/wrong-questions', label: '错题本', icon: EditPen, roles: ['STUDENT'] },
    { path: '/users', label: '用户管理', icon: User, roles: ['ADMIN'] },
  ]
  return all.filter((item) => role && item.roles.includes(role))
})

const roleLabel = computed(
  () => ({ ADMIN: '系统管理员', TEACHER: '教师', STUDENT: '学生' })[auth.user?.role || 'STUDENT'],
)

async function logout() {
  await ElMessageBox.confirm('确定退出当前账号吗？', '退出登录', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning',
  })
  await auth.logout()
  router.replace('/login')
}
</script>

<template>
  <div class="shell" :class="{ 'exam-focus': route.meta.fullscreen }">
    <aside v-if="!route.meta.fullscreen" class="sidebar">
      <div class="brand">
        <div class="brand-mark">E<i>F</i></div>
        <div>
          <strong>ExamFlow</strong>
          <span>考试，自有节奏</span>
        </div>
      </div>
      <p class="nav-caption">工作台</p>
      <el-menu :default-active="route.path" router class="nav-menu">
        <el-menu-item v-for="item in navItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </el-menu-item>
      </el-menu>
      <div class="sidebar-note">
        <el-icon><List /></el-icon>
        <p><strong>本地优先</strong><br />数据与成绩均由你的服务掌控</p>
      </div>
    </aside>

    <section class="main">
      <header class="topbar">
        <el-button
          v-if="!route.meta.fullscreen"
          class="mobile-toggle"
          circle
          :icon="Menu"
          aria-label="打开导航"
          @click="mobileMenuOpen = true"
        />
        <div class="top-title">
          <span>{{ String(route.meta.title || 'ExamFlow') }}</span>
          <small>{{ roleLabel }}</small>
        </div>
        <div class="account">
          <div class="avatar">{{ auth.user?.realName?.slice(0, 1) }}</div>
          <div class="account-copy">
            <strong>{{ auth.user?.realName }}</strong>
            <span>@{{ auth.user?.username }}</span>
          </div>
          <el-button text @click="logout">退出</el-button>
        </div>
      </header>
      <main class="content">
        <router-view />
      </main>
    </section>

    <el-drawer v-model="mobileMenuOpen" direction="ltr" size="280px" :with-header="false">
      <div class="drawer-nav">
        <div class="brand">
          <div class="brand-mark">E<i>F</i></div>
          <div><strong>ExamFlow</strong><span>轻量在线考试</span></div>
        </div>
        <el-menu :default-active="route.path" router @select="mobileMenuOpen = false">
          <el-menu-item v-for="item in navItems" :key="item.path" :index="item.path">
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
          </el-menu-item>
        </el-menu>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.shell {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  min-height: 100vh;
}
.shell.exam-focus {
  grid-template-columns: 1fr;
}
.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
  padding: 26px 18px;
  background: #123b40;
  color: #fff;
  overflow: hidden;
}
.sidebar::after {
  content: '';
  position: absolute;
  width: 260px;
  height: 260px;
  right: -130px;
  bottom: 20px;
  border: 1px solid rgba(130, 218, 212, 0.15);
  border-radius: 50%;
  box-shadow:
    0 0 0 35px rgba(130, 218, 212, 0.04),
    0 0 0 70px rgba(130, 218, 212, 0.03);
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 8px 28px;
}
.brand-mark {
  width: 43px;
  height: 43px;
  display: grid;
  place-items: center;
  border-radius: 13px;
  background: #f3b52f;
  color: #163237;
  font-family: Georgia, serif;
  font-weight: 900;
  font-size: 21px;
  letter-spacing: -5px;
}
.brand-mark i {
  color: #fff;
  transform: translateX(5px);
}
.brand strong {
  display: block;
  font-family: Georgia, 'Songti SC', serif;
  font-size: 21px;
  letter-spacing: -0.03em;
}
.brand span {
  display: block;
  margin-top: 2px;
  color: #91b8b7;
  font-size: 11px;
}
.nav-caption {
  margin: 0 10px 8px;
  color: #709a9c;
  font-size: 11px;
  letter-spacing: 0.14em;
}
.nav-menu {
  border: 0;
  background: transparent;
  z-index: 1;
}
.nav-menu :deep(.el-menu-item),
.drawer-nav :deep(.el-menu-item) {
  height: 46px;
  margin: 5px 0;
  border-radius: 11px;
  color: #c6dcda;
}
.nav-menu :deep(.el-menu-item:hover) {
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
}
.nav-menu :deep(.el-menu-item.is-active) {
  color: #133d41;
  background: #dff5ef;
  font-weight: 700;
}
.sidebar-note {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 9px;
  margin-top: auto;
  padding: 15px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.06);
  color: #a9c6c5;
  font-size: 12px;
  line-height: 1.55;
}
.sidebar-note p {
  margin: 0;
}
.sidebar-note strong {
  color: #fff;
}
.main {
  min-width: 0;
}
.topbar {
  height: 78px;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 0 clamp(20px, 4vw, 52px);
  border-bottom: 1px solid rgba(216, 228, 225, 0.9);
  background: rgba(248, 251, 250, 0.82);
  backdrop-filter: blur(14px);
  position: sticky;
  top: 0;
  z-index: 20;
}
.top-title {
  display: flex;
  align-items: baseline;
  gap: 9px;
  font-weight: 700;
}
.top-title small {
  font-weight: 400;
  color: var(--muted);
}
.account {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 9px;
}
.avatar {
  width: 35px;
  height: 35px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: var(--brand-soft);
  color: var(--brand-dark);
  font-weight: 800;
}
.account-copy strong,
.account-copy span {
  display: block;
  font-size: 12px;
}
.account-copy span {
  color: var(--muted);
  margin-top: 2px;
}
.content {
  max-width: 1500px;
  margin: 0 auto;
  padding: clamp(22px, 4vw, 46px);
}
.mobile-toggle {
  display: none;
}
.drawer-nav {
  padding: 8px;
}
.drawer-nav :deep(.el-menu) {
  margin-top: 28px;
  border: 0;
}
@media (max-width: 900px) {
  .shell {
    display: block;
  }
  .sidebar {
    display: none;
  }
  .mobile-toggle {
    display: inline-flex;
  }
  .account-copy {
    display: none;
  }
  .content {
    padding: 22px 16px 38px;
  }
}
</style>
