<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import EChart from '@/components/EChart.vue'
import ErrorState from '@/components/ErrorState.vue'
import StatCard from '@/components/StatCard.vue'
import { useDashboardCharts } from '@/utils/dashboardCharts'
import {
  ArrowRight,
  Calendar,
  Collection,
  Finished,
  PieChart,
  Reading,
  Tickets,
  TrendCharts,
  UserFilled,
} from '@element-plus/icons-vue'

const auth = useAuthStore()
const router = useRouter()
const loading = ref(true)
const loadError = ref('')
const data = ref<Record<string, any>>({})

const greeting = computed(() => {
  const hour = new Date().getHours()
  return hour < 12 ? '上午好' : hour < 18 ? '下午好' : '晚上好'
})

const roleLabel = computed(
  () => ({ ADMIN: '系统管理员', TEACHER: '教师', STUDENT: '学生' })[auth.user?.role || 'STUDENT'],
)

const roleIntro = computed(() => {
  if (auth.user?.role === 'ADMIN') return '查看实时用户构成与考试运行状态，掌握平台整体动态。'
  if (auth.user?.role === 'TEACHER') return '从题库、试卷到考试参与度，重要教学数据都在这里汇总。'
  return '继续完成待参加考试，回顾成绩走势与需要巩固的知识点。'
})

const today = new Date().toLocaleDateString('zh-CN', {
  dateStyle: 'full',
})

const {
  donutOption,
  statusOption,
  teacherTypeOption,
  examSummaryOption,
  scoreOption,
  hasRoleData,
  hasStatusData,
  hasQuestionTypeData,
  hasExamSummaryData,
  hasScoreTrend,
  statusText,
} = useDashboardCharts(data)

async function loadDashboard() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await http.get('/dashboard')
    data.value = response.data.data
  } catch {
    loadError.value = '仪表盘数据加载失败，请检查网络连接后重试。'
  } finally {
    loading.value = false
  }
}

onMounted(loadDashboard)
</script>

<template>
  <div v-if="loading" class="dashboard-skeleton" aria-label="正在加载数据">
    <div class="skeleton skeleton-hero" />
    <div class="skeleton-grid">
      <div v-for="index in 4" :key="index" class="skeleton skeleton-card" />
    </div>
    <div class="skeleton-grid two">
      <div class="skeleton skeleton-chart" />
      <div class="skeleton skeleton-chart" />
    </div>
  </div>

  <ErrorState
    v-else-if="loadError"
    class="surface"
    title="仪表盘加载失败"
    :description="loadError"
    @retry="loadDashboard"
  />

  <div v-else class="page dashboard-page">
    <section class="welcome-panel">
      <div class="welcome-copy">
        <span class="workspace-label"><i />{{ auth.user?.role }} WORKSPACE</span>
        <h1>{{ greeting }}，{{ auth.user?.realName }}</h1>
        <p>{{ roleIntro }}</p>
        <div class="welcome-meta">
          <span
            ><el-icon><Calendar /></el-icon>{{ today }}</span
          >
          <span><i class="live-dot" />数据实时同步</span>
        </div>
      </div>
      <div class="identity-card">
        <span class="identity-role">{{ roleLabel }}</span>
        <strong>{{ auth.user?.realName }}</strong>
        <small>@{{ auth.user?.username }}</small>
        <div class="identity-mark">{{ auth.user?.realName?.slice(0, 1) }}</div>
      </div>
    </section>

    <template v-if="auth.user?.role === 'ADMIN'">
      <section class="kpi-grid">
        <StatCard
          label="系统用户"
          :value="data.userTotal || 0"
          hint="全部角色账号"
          :icon="UserFilled"
          tone="navy"
        />
        <StatCard
          label="教师"
          :value="data.teacherTotal || 0"
          hint="教学组织者"
          :icon="Collection"
          tone="teal"
        />
        <StatCard
          label="学生"
          :value="data.studentTotal || 0"
          hint="考试参与者"
          :icon="Reading"
          tone="sky"
        />
        <StatCard
          label="考试"
          :value="data.examTotal || 0"
          hint="全部考试记录"
          :icon="Tickets"
          tone="amber"
        />
      </section>

      <section class="chart-grid two">
        <article class="surface panel chart-card">
          <div class="panel-head">
            <div class="panel-title">
              <span class="panel-icon"
                ><el-icon><PieChart /></el-icon
              ></span>
              <div>
                <h3>角色构成</h3>
                <p>真实用户分布</p>
              </div>
            </div>
            <span class="panel-kicker">LIVE DATA</span>
          </div>
          <EChart v-if="hasRoleData" :option="donutOption" height="310px" />
          <div v-else class="chart-empty">暂无可展示的用户分布数据</div>
        </article>

        <article class="surface panel chart-card">
          <div class="panel-head">
            <div class="panel-title">
              <span class="panel-icon"
                ><el-icon><TrendCharts /></el-icon
              ></span>
              <div>
                <h3>考试状态</h3>
                <p>从草稿到完整闭环</p>
              </div>
            </div>
            <span class="panel-kicker">OVERVIEW</span>
          </div>
          <EChart v-if="hasStatusData" :option="statusOption" height="310px" />
          <div v-else class="chart-empty">暂无考试状态数据</div>
        </article>
      </section>
    </template>

    <template v-else-if="auth.user?.role === 'TEACHER'">
      <section class="kpi-grid">
        <StatCard
          label="我的题目"
          :value="data.questionTotal || 0"
          hint="可用题库"
          :icon="Collection"
          tone="navy"
        />
        <StatCard
          label="考试总数"
          :value="data.examTotal || 0"
          :hint="`${data.publishedTotal || 0} 场进行或已发布`"
          :icon="Tickets"
          tone="sky"
        />
        <StatCard
          label="已阅卷"
          :value="data.submittedTotal || 0"
          :hint="`共指定 ${data.assignedTotal || 0} 人次`"
          :icon="Finished"
          tone="teal"
        />
        <StatCard
          label="平均成绩"
          :value="data.averageScore || 0"
          hint="全部已阅卷考试"
          :icon="Reading"
          tone="amber"
        />
      </section>

      <section class="chart-grid teacher-grid">
        <article class="surface panel chart-card">
          <div class="panel-head">
            <div class="panel-title">
              <span class="panel-icon"
                ><el-icon><PieChart /></el-icon
              ></span>
              <div>
                <h3>题型资产</h3>
                <p>按题型统计题库</p>
              </div>
            </div>
          </div>
          <EChart v-if="hasQuestionTypeData" :option="teacherTypeOption" height="300px" />
          <div v-else class="chart-empty">题库中还没有题目</div>
        </article>

        <article class="surface panel chart-card wide">
          <div class="panel-head">
            <div class="panel-title">
              <span class="panel-icon"
                ><el-icon><TrendCharts /></el-icon
              ></span>
              <div>
                <h3>最近考试参与度</h3>
                <p>指定人数与交卷人数对比</p>
              </div>
            </div>
            <span class="panel-kicker">PARTICIPATION</span>
          </div>
          <EChart v-if="hasExamSummaryData" :option="examSummaryOption" height="300px" />
          <div v-else class="chart-empty">发布考试后将在这里展示参与趋势</div>
        </article>
      </section>

      <article class="surface quick-panel">
        <div class="quick-icon">
          <el-icon><Collection /></el-icon>
        </div>
        <div>
          <span class="panel-kicker">NEXT ACTION</span>
          <h3>准备下一场考试</h3>
          <p>从题库组卷后创建考试并指定学生，发布时会原子生成不可变题目快照。</p>
        </div>
        <div class="quick-actions">
          <el-button :icon="Collection" @click="router.push('/questions')">管理题库</el-button>
          <el-button type="primary" :icon="Tickets" @click="router.push('/exams')"
            >创建考试</el-button
          >
        </div>
      </article>
    </template>

    <template v-else>
      <section class="kpi-grid">
        <StatCard
          label="分配给我的考试"
          :value="data.assignedTotal || 0"
          hint="含历史考试"
          :icon="Tickets"
          tone="navy"
        />
        <StatCard
          label="已完成"
          :value="data.completedTotal || 0"
          hint="正式成绩已生成"
          :icon="Finished"
          tone="teal"
        />
        <StatCard
          label="平均成绩"
          :value="data.averageScore || 0"
          hint="本人真实成绩"
          :icon="Reading"
          tone="sky"
        />
        <StatCard
          label="错题数"
          :value="data.wrongTotal || 0"
          :hint="`${data.inProgressTotal || 0} 场正在答题`"
          :icon="Collection"
          tone="rose"
        />
      </section>

      <section class="chart-grid student-grid">
        <article class="surface panel chart-card">
          <div class="panel-head">
            <div class="panel-title">
              <span class="panel-icon"
                ><el-icon><TrendCharts /></el-icon
              ></span>
              <div>
                <h3>成绩走势</h3>
                <p>最近正式成绩</p>
              </div>
            </div>
            <span class="panel-kicker">PERFORMANCE</span>
          </div>
          <EChart v-if="hasScoreTrend" :option="scoreOption" height="300px" />
          <div v-else class="chart-empty">完成考试后将在这里生成成绩走势</div>
        </article>

        <article class="surface panel recent-card">
          <div class="panel-head">
            <div class="panel-title">
              <span class="panel-icon"
                ><el-icon><Calendar /></el-icon
              ></span>
              <div>
                <h3>最近考试</h3>
                <p>按开始时间排序</p>
              </div>
            </div>
          </div>
          <div v-if="data.recentExams?.length" class="recent-list">
            <button
              v-for="item in data.recentExams"
              :key="item.examId"
              type="button"
              @click="router.push('/my-exams')"
            >
              <div class="date-box">
                <strong>{{ new Date(item.startTime).getDate() }}</strong>
                <span>{{
                  new Date(item.startTime).toLocaleDateString('zh-CN', { month: 'short' })
                }}</span>
              </div>
              <div class="recent-copy">
                <strong>{{ item.title }}</strong>
                <span>
                  {{ statusText(item.attemptStatus || item.examStatus) }} ·
                  {{ item.score == null ? '暂无成绩' : `${item.score} 分` }}
                </span>
              </div>
              <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
          <div v-else class="chart-empty">暂无考试安排</div>
        </article>
      </section>
    </template>
  </div>
</template>

<style scoped>
.dashboard-page {
  gap: 22px;
}

.welcome-panel {
  position: relative;
  display: flex;
  min-height: 190px;
  align-items: center;
  justify-content: space-between;
  gap: 30px;
  padding: clamp(26px, 3vw, 42px);
  overflow: hidden;
  border: 1px solid rgba(25, 90, 112, 0.22);
  border-radius: 22px;
  background:
    radial-gradient(circle at 84% 20%, rgba(67, 208, 191, 0.2), transparent 18rem),
    radial-gradient(circle at 60% 120%, rgba(75, 136, 224, 0.18), transparent 20rem),
    linear-gradient(125deg, #09243a 0%, #0b3c54 58%, #0e5665 100%);
  box-shadow: 0 22px 55px rgba(7, 45, 67, 0.2);
  color: #fff;
}

.welcome-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: 38px 38px;
  mask-image: linear-gradient(90deg, black, transparent 78%);
  pointer-events: none;
}

.welcome-copy {
  position: relative;
  z-index: 1;
  max-width: 720px;
}

.workspace-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #76ded3;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.17em;
}

.workspace-label i {
  width: 18px;
  height: 1px;
  background: #56cfc3;
}

.welcome-copy h1 {
  margin: 12px 0 9px;
  color: #fff;
  font-family: var(--font-display);
  font-size: clamp(29px, 3vw, 43px);
  font-weight: 750;
  letter-spacing: -0.045em;
  line-height: 1.12;
}

.welcome-copy > p {
  max-width: 610px;
  margin: 0;
  color: #b8cfdb;
  font-size: 14px;
  line-height: 1.7;
}

.welcome-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  margin-top: 22px;
  color: #9fbdcc;
  font-size: 11px;
}

.welcome-meta span {
  display: inline-flex;
  align-items: center;
  gap: 7px;
}

.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #59dfcf;
  box-shadow: 0 0 0 4px rgba(89, 223, 207, 0.12);
}

.identity-card {
  position: relative;
  z-index: 1;
  width: min(250px, 26vw);
  min-width: 210px;
  flex: 0 0 auto;
  padding: 20px 21px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.13);
  border-radius: 17px;
  background: rgba(255, 255, 255, 0.075);
  box-shadow: inset 0 1px rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(10px);
}

.identity-role {
  display: block;
  color: #78dcd2;
  font-size: 10px;
  font-weight: 750;
  letter-spacing: 0.08em;
}

.identity-card strong {
  display: block;
  margin-top: 10px;
  color: #fff;
  font-size: 17px;
}

.identity-card small {
  display: block;
  margin-top: 3px;
  color: #9fbccb;
  font-size: 11px;
}

.identity-mark {
  position: absolute;
  right: -12px;
  bottom: -22px;
  color: rgba(255, 255, 255, 0.07);
  font-family: var(--font-display);
  font-size: 88px;
  font-weight: 800;
  line-height: 1;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.chart-grid {
  display: grid;
  gap: 16px;
}

.chart-grid.two {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.teacher-grid {
  grid-template-columns: minmax(300px, 0.78fr) minmax(0, 1.22fr);
}

.student-grid {
  grid-template-columns: minmax(0, 1.2fr) minmax(330px, 0.8fr);
}

.panel {
  padding: 21px 22px 18px;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 5px;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 11px;
}

.panel-icon {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  flex: 0 0 auto;
  border: 1px solid rgba(13, 96, 122, 0.08);
  border-radius: 10px;
  background: var(--brand-soft);
  color: var(--brand);
  font-size: 16px;
}

.panel-title h3 {
  margin: 0;
  color: var(--ink-strong);
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 720;
  letter-spacing: -0.02em;
}

.panel-title p {
  margin: 3px 0 0;
  color: var(--muted);
  font-size: 10px;
}

.panel-kicker {
  color: #98a7b7;
  font-size: 9px;
  font-weight: 750;
  letter-spacing: 0.14em;
}

.chart-empty {
  display: grid;
  min-height: 290px;
  place-items: center;
  color: var(--muted);
  font-size: 12px;
}

.quick-panel {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 21px 24px;
}

.quick-icon {
  display: grid;
  width: 44px;
  height: 44px;
  place-items: center;
  flex: 0 0 auto;
  border-radius: 13px;
  background: var(--teal-soft);
  color: var(--teal);
  font-size: 20px;
}

.quick-panel > div:nth-child(2) {
  flex: 1;
}

.quick-panel h3 {
  margin: 2px 0 4px;
  color: var(--ink-strong);
  font-family: var(--font-display);
  font-size: 16px;
}

.quick-panel p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
}

.quick-actions {
  display: flex;
  gap: 9px;
}

.recent-card {
  min-width: 0;
}

.recent-list {
  display: grid;
  gap: 5px;
  margin-top: 13px;
}

.recent-list button {
  display: flex;
  width: 100%;
  align-items: center;
  gap: 11px;
  padding: 10px 9px;
  border: 1px solid transparent;
  border-radius: 12px;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition:
    border-color 0.16s ease,
    background 0.16s ease,
    transform 0.16s ease;
}

.recent-list button:hover {
  border-color: var(--line);
  background: var(--paper-soft);
  transform: translateX(2px);
}

.date-box {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  align-content: center;
  flex: 0 0 auto;
  border-radius: 11px;
  background: var(--brand-soft);
  color: var(--brand-strong);
}

.date-box strong,
.date-box span {
  line-height: 1.08;
}

.date-box strong {
  font-size: 15px;
}

.date-box span {
  margin-top: 2px;
  font-size: 9px;
}

.recent-copy {
  flex: 1;
  min-width: 0;
}

.recent-copy strong,
.recent-copy span {
  display: block;
}

.recent-copy strong {
  overflow: hidden;
  color: var(--ink);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-copy span {
  margin-top: 4px;
  color: var(--muted);
  font-size: 10px;
}

.recent-list button > .el-icon {
  color: #9cabb9;
}

.dashboard-skeleton {
  display: grid;
  gap: 20px;
}

.skeleton {
  position: relative;
  overflow: hidden;
  border-radius: 18px;
  background: #e8eef4;
}

.skeleton::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(
    100deg,
    transparent 20%,
    rgba(255, 255, 255, 0.65) 50%,
    transparent 80%
  );
  animation: shimmer 1.4s infinite;
  transform: translateX(-100%);
}

.skeleton-hero {
  height: 190px;
}

.skeleton-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.skeleton-grid.two {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.skeleton-card {
  height: 154px;
}

.skeleton-chart {
  height: 365px;
}

@keyframes shimmer {
  to {
    transform: translateX(100%);
  }
}

@media (max-width: 1180px) {
  .kpi-grid,
  .skeleton-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .teacher-grid,
  .student-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .welcome-panel {
    align-items: flex-start;
    flex-direction: column;
  }

  .identity-card {
    width: 100%;
  }

  .chart-grid.two,
  .skeleton-grid.two {
    grid-template-columns: 1fr;
  }

  .quick-panel {
    align-items: flex-start;
    flex-wrap: wrap;
  }

  .quick-actions {
    width: 100%;
  }

  .quick-actions .el-button {
    flex: 1;
  }
}

@media (max-width: 560px) {
  .kpi-grid,
  .skeleton-grid {
    grid-template-columns: 1fr;
  }

  .panel {
    padding: 18px 15px 14px;
  }
}
</style>
