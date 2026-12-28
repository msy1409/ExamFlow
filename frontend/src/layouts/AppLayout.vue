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
      group: 'overview',
      roles: ['ADMIN', 'TEACHER', 'STUDENT'],
    },
    {
      path: '/questions',
      label: '题库管理',
      icon: Collection,
      group: 'teaching',
      roles: ['ADMIN', 'TEACHER'],
    },
    {
      path: '/papers',
      label: '试卷管理',
      icon: Document,
      group: 'teaching',
      roles: ['ADMIN', 'TEACHER'],
    },
    {
      path: '/exams',
      label: '考试管理',
      icon: Tickets,
      group: 'teaching',
      roles: ['ADMIN', 'TEACHER'],
    },
    {
      path: '/exam-results',
      label: '成绩管理',
      icon: Grid,
      group: 'teaching',
      roles: ['ADMIN', 'TEACHER'],
    },
    {
      path: '/my-exams',
      label: '我的考试',
      icon: Reading,
      group: 'learning',
      roles: ['STUDENT'],
    },
    {
      path: '/wrong-questions',
      label: '错题本',
      icon: EditPen,
      group: 'learning',
      roles: ['STUDENT'],
    },
    { path: '/users', label: '用户管理', icon: User, group: 'admin', roles: ['ADMIN'] },
  ]
  return all.filter((item) => role && item.roles.includes(role))
})

const navGroups = computed(() => {
  const captions: Record<string, string> = {
    overview: '概览',
    teaching: '教学管理',
    learning: '学习中心',
    admin: '系统管理',
  }
  return Object.entries(captions)
    .map(([key, label]) => ({
      key,
      label,
      items: navItems.value.filter((item) => item.group === key),
    }))
    .filter((group) => group.items.length)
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
          <span>Online Assessment Cloud</span>
        </div>
      </div>

      <nav class="nav-scroll" aria-label="主导航">
        <section v-for="group in navGroups" :key="group.key" class="nav-group">
          <p class="nav-caption">{{ group.label }}</p>
          <el-menu :default-active="route.path" router class="nav-menu">
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
            </el-menu-item>
          </el-menu>
        </section>
      </nav>

      <div class="sidebar-note">
        <span class="note-icon"
          ><el-icon><List /></el-icon
        ></span>
        <div>
          <strong>本地优先 · 数据自主</strong>
          <p>考试数据由自有服务掌控</p>
        </div>
      </div>
    </aside>

    <section class="main">
      <header v-if="!route.meta.fullscreen" class="topbar">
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
          <i />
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
        <router-view v-slot="{ Component, route: viewRoute }">
          <transition name="route-fade" mode="out-in">
            <component :is="Component" :key="viewRoute.fullPath" />
          </transition>
        </router-view>
      </main>
    </section>

    <el-drawer v-model="mobileMenuOpen" direction="ltr" size="286px" :with-header="false">
      <div class="drawer-nav">
        <div class="brand">
          <div class="brand-mark">E<i>F</i></div>
          <div><strong>ExamFlow</strong><span>在线考试与评估</span></div>
        </div>
        <section v-for="group in navGroups" :key="group.key" class="drawer-group">
          <p class="nav-caption">{{ group.label }}</p>
          <el-menu :default-active="route.path" router @select="mobileMenuOpen = false">
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
            </el-menu-item>
          </el-menu>
        </section>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.shell {
  display: grid;
  width: 100%;
  grid-template-columns: 264px minmax(0, 1fr);
  min-height: 100vh;
}

.shell.exam-focus {
  grid-template-columns: minmax(0, 1fr);
}

.sidebar {
  position: sticky;
  top: 0;
  z-index: 30;
  display: flex;
  height: 100vh;
  flex-direction: column;
  padding: 24px 16px 18px;
  overflow: hidden;
  background:
    radial-gradient(circle at 10% 8%, rgba(45, 190, 179, 0.13), transparent 15rem),
    linear-gradient(180deg, #091d31 0%, #0c293f 58%, #0b344a 100%);
  color: #fff;
}

.sidebar::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.025) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.025) 1px, transparent 1px);
  background-size: 42px 42px;
  mask-image: linear-gradient(to bottom, black, transparent 75%);
}

.sidebar::after {
  content: '';
  position: absolute;
  right: -150px;
  bottom: -90px;
  width: 300px;
  height: 300px;
  border: 1px solid rgba(105, 215, 204, 0.13);
  border-radius: 50%;
  box-shadow:
    0 0 0 42px rgba(105, 215, 204, 0.035),
    0 0 0 84px rgba(105, 215, 204, 0.024);
  pointer-events: none;
}

.brand {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 8px 30px;
}

.brand-mark {
  display: grid;
  width: 44px;
  height: 44px;
  place-items: center;
  flex: 0 0 auto;
  border: 1px solid rgba(255, 255, 255, 0.26);
  border-radius: 14px;
  background: linear-gradient(145deg, #2fc7b6, #137f9a);
  box-shadow: 0 12px 28px rgba(0, 18, 35, 0.28);
  color: #fff;
  font-family: var(--font-display);
  font-size: 17px;
  font-weight: 850;
  letter-spacing: -4px;
}

.brand-mark i {
  color: #fff4c7;
  font-style: normal;
}

.brand strong {
  display: block;
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 760;
  letter-spacing: -0.035em;
}

.brand span {
  display: block;
  margin-top: 3px;
  color: #8eacbe;
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.nav-scroll {
  position: relative;
  z-index: 1;
  min-height: 0;
  flex: 1;
  padding-right: 2px;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: rgba(166, 198, 214, 0.22) transparent;
}

.nav-scroll::-webkit-scrollbar {
  width: 5px;
}

.nav-scroll::-webkit-scrollbar-thumb {
  border: 0;
  background: rgba(166, 198, 214, 0.22);
  background-clip: border-box;
}

.nav-caption {
  position: relative;
  z-index: 1;
  margin: 0 12px 5px;
  color: #9ab4c4;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.nav-group + .nav-group {
  margin-top: 13px;
}

.nav-menu {
  position: relative;
  z-index: 1;
  border: 0;
  background: transparent;
}

.nav-menu :deep(.el-menu-item),
.drawer-nav :deep(.el-menu-item) {
  height: 46px;
  margin: 5px 0;
  padding-left: 14px !important;
  border-radius: 11px;
  color: #afc4d1;
  font-size: 13px;
  font-weight: 560;
  transition:
    color 0.18s ease,
    background 0.18s ease,
    box-shadow 0.18s ease;
}

.nav-menu :deep(.el-menu-item .el-icon),
.drawer-nav :deep(.el-menu-item .el-icon) {
  margin-right: 11px;
  font-size: 17px;
}

.nav-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.055);
  color: #fff;
}

.nav-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(48, 199, 184, 0.2), rgba(48, 199, 184, 0.06));
  box-shadow: inset 3px 0 #43d0bf;
  color: #fff;
  font-weight: 720;
}

.nav-menu :deep(.el-menu-item.is-active .el-icon) {
  color: #67e0d2;
}

.sidebar-note {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-top: auto;
  flex: 0 0 auto;
  padding: 14px;
  border: 1px solid rgba(153, 197, 215, 0.11);
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.055);
  box-shadow: inset 0 1px rgba(255, 255, 255, 0.035);
}

.sidebar-note > div {
  min-width: 0;
}

.note-icon {
  display: grid;
  width: 30px;
  height: 30px;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 9px;
  background: rgba(67, 208, 191, 0.12);
  color: #63d9cc;
}

.sidebar-note strong {
  display: block;
  color: #e8f0f5;
  font-size: 11px;
  font-weight: 650;
}

.sidebar-note p {
  margin: 5px 0 0;
  color: #829fb0;
  font-size: 10px;
  line-height: 1.55;
  overflow-wrap: anywhere;
}

.main {
  min-width: 0;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  height: 72px;
  align-items: center;
  gap: 14px;
  padding: 0 clamp(22px, 2.4vw, 46px);
  border-bottom: 1px solid rgba(218, 227, 236, 0.9);
  background: rgba(249, 251, 253, 0.86);
  backdrop-filter: blur(18px) saturate(135%);
}

.top-title {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--ink-strong);
  font-size: 14px;
  font-weight: 720;
}

.top-title i {
  width: 1px;
  height: 14px;
  background: var(--line);
}

.top-title small {
  color: var(--muted);
  font-size: 11px;
  font-weight: 560;
}

.account {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: auto;
  padding: 5px 6px 5px 7px;
  border: 1px solid rgba(219, 228, 237, 0.88);
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.72);
  box-shadow: var(--shadow-xs);
}

.avatar {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 10px;
  background: linear-gradient(145deg, var(--brand-strong), var(--teal));
  box-shadow: 0 6px 14px rgba(13, 96, 122, 0.18);
  color: #fff;
  font-size: 13px;
  font-weight: 750;
}

.account-copy {
  min-width: 76px;
}

.account-copy strong,
.account-copy span {
  display: block;
  line-height: 1.25;
}

.account-copy strong {
  color: var(--ink);
  font-size: 11px;
  font-weight: 680;
}

.account-copy span {
  margin-top: 2px;
  color: var(--muted);
  font-size: 10px;
}

.account :deep(.el-button.is-text) {
  min-height: 30px;
  padding: 5px 8px;
  color: var(--muted);
  font-size: 11px;
}

.account :deep(.el-button.is-text:hover) {
  background: var(--danger-soft);
  color: var(--danger);
}

.content {
  width: 100%;
  max-width: 1840px;
  margin: 0 auto;
  padding: clamp(26px, 2.5vw, 48px);
}

.shell.exam-focus .content {
  max-width: none;
  padding: 0;
}

.mobile-toggle {
  display: none;
}

.drawer-nav {
  padding: 15px 4px;
  color: #fff;
}

.drawer-nav .brand {
  padding: 0 8px 30px;
}

.drawer-nav :deep(.el-menu) {
  margin-top: 3px;
  border: 0;
  background: transparent;
}

.drawer-group + .drawer-group {
  margin-top: 14px;
}

.drawer-nav :deep(.el-menu-item) {
  color: #afc4d1;
}

.drawer-nav :deep(.el-menu-item:hover),
.drawer-nav :deep(.el-menu-item.is-active) {
  background: rgba(67, 208, 191, 0.12);
  color: #fff;
}

.route-fade-enter-active,
.route-fade-leave-active {
  transition:
    opacity 0.16s ease,
    transform 0.16s ease;
}

.route-fade-enter-from {
  opacity: 0;
  transform: translateY(5px);
}

.route-fade-leave-to {
  opacity: 0;
  transform: translateY(-3px);
}

@media (max-width: 1024px) {
  .shell {
    grid-template-columns: 232px minmax(0, 1fr);
  }

  .sidebar {
    padding-right: 12px;
    padding-left: 12px;
  }
}

@media (max-height: 720px) {
  .sidebar {
    padding-top: 16px;
    padding-bottom: 12px;
  }

  .brand {
    padding-bottom: 18px;
  }

  .nav-menu :deep(.el-menu-item) {
    height: 42px;
    margin: 3px 0;
  }

  .nav-group + .nav-group {
    margin-top: 9px;
  }

  .sidebar-note {
    padding: 10px 11px;
  }

  .sidebar-note p {
    margin-top: 3px;
    font-size: 9px;
  }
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
    padding: 22px 18px 40px;
  }
}

@media (max-width: 560px) {
  .topbar {
    height: 64px;
    padding: 0 14px;
  }

  .top-title small,
  .top-title i {
    display: none;
  }

  .account {
    border: 0;
    background: transparent;
    box-shadow: none;
  }

  .account :deep(.el-button.is-text) {
    display: none;
  }

  .content {
    padding: 18px 14px 34px;
  }
}
</style>
