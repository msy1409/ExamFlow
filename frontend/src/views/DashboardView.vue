<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import EChart from '@/components/EChart.vue'
import {
  ArrowRight,
  Collection,
  Finished,
  Reading,
  Tickets,
  UserFilled,
} from '@element-plus/icons-vue'

const auth = useAuthStore()
const router = useRouter()
const loading = ref(true)
const data = ref<Record<string, any>>({})

const greeting = computed(() => {
  const hour = new Date().getHours()
  return hour < 12 ? '上午好' : hour < 18 ? '下午好' : '晚上好'
})
const palette = ['#006d77', '#f3a712', '#77b6ae', '#e27656', '#6c7da4', '#b1cf83']

const donutOption = computed(() => ({
  color: palette,
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, icon: 'circle', textStyle: { color: '#617577' } },
  series: [
    {
      type: 'pie',
      radius: ['48%', '70%'],
      center: ['50%', '44%'],
      itemStyle: { borderColor: '#fff', borderWidth: 4, borderRadius: 8 },
      label: { formatter: '{b}\n{c}', color: '#344c50' },
      data: (data.value.roleDistribution || []).map((x: any) => ({ name: x.name, value: x.value })),
    },
  ],
}))

const statusOption = computed(() => ({
  color: ['#006d77'],
  grid: { left: 15, right: 20, top: 24, bottom: 12, containLabel: true },
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: (data.value.examStatus || []).map((x: any) => x.status),
    axisLine: { lineStyle: { color: '#c9d8d5' } },
    axisTick: { show: false },
  },
  yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#edf3f1' } } },
  series: [
    {
      type: 'bar',
      barWidth: 34,
      data: (data.value.examStatus || []).map((x: any) => x.count),
      itemStyle: { borderRadius: [8, 8, 2, 2] },
    },
  ],
}))

const teacherTypeOption = computed(() => ({
  color: palette,
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, icon: 'circle' },
  series: [
    {
      type: 'pie',
      radius: ['45%', '68%'],
      center: ['50%', '44%'],
      label: { formatter: '{b} {c}' },
      data: (data.value.questionType || []).map((x: any) => ({ name: x.name, value: x.value })),
    },
  ],
}))

const examSummaryOption = computed(() => ({
  color: ['#006d77', '#f3a712'],
  tooltip: { trigger: 'axis' },
  legend: { top: 0, icon: 'circle' },
  grid: { left: 15, right: 15, bottom: 10, containLabel: true },
  xAxis: {
    type: 'category',
    data: (data.value.examSummaries || []).map((x: any) => x.title),
    axisLabel: { width: 70, overflow: 'truncate' },
    axisTick: { show: false },
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#edf3f1' } } },
  series: [
    {
      name: '指定人数',
      type: 'bar',
      barMaxWidth: 24,
      data: (data.value.examSummaries || []).map((x: any) => x.assigned),
      itemStyle: { borderRadius: [6, 6, 0, 0] },
    },
    {
      name: '已交卷',
      type: 'bar',
      barMaxWidth: 24,
      data: (data.value.examSummaries || []).map((x: any) => x.submitted),
      itemStyle: { borderRadius: [6, 6, 0, 0] },
    },
  ],
}))

const scoreOption = computed(() => ({
  color: ['#006d77'],
  tooltip: { trigger: 'axis' },
  grid: { left: 15, right: 20, bottom: 12, containLabel: true },
  xAxis: {
    type: 'category',
    data: (data.value.scoreTrend || []).map((x: any) => x.title),
    axisLabel: { width: 85, overflow: 'truncate' },
    axisTick: { show: false },
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#edf3f1' } } },
  series: [
    {
      type: 'line',
      smooth: 0.35,
      symbolSize: 8,
      areaStyle: { color: 'rgba(0,109,119,.12)' },
      data: (data.value.scoreTrend || []).map((x: any) => x.score),
    },
  ],
}))

onMounted(async () => {
  try {
    const response = await http.get('/dashboard')
    data.value = response.data.data
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page" v-loading="loading">
    <section class="page-head">
      <div>
        <p class="overline">EXAMFLOW / {{ auth.user?.role }}</p>
        <h1>{{ greeting }}，{{ auth.user?.realName }}</h1>
        <p>这里展示的是数据库中实时汇总的教学数据。</p>
      </div>
      <div class="date-chip">
        {{ new Date().toLocaleDateString('zh-CN', { dateStyle: 'full' }) }}
      </div>
    </section>

    <template v-if="auth.user?.role === 'ADMIN'">
      <section class="kpi-grid admin-kpis">
        <article class="kpi featured">
          <el-icon><UserFilled /></el-icon>
          <span>系统用户</span><strong>{{ data.userTotal || 0 }}</strong>
          <small>全部角色账号</small>
        </article>
        <article class="kpi">
          <el-icon><Collection /></el-icon>
          <span>教师</span><strong>{{ data.teacherTotal || 0 }}</strong
          ><small>教学组织者</small>
        </article>
        <article class="kpi">
          <el-icon><Reading /></el-icon>
          <span>学生</span><strong>{{ data.studentTotal || 0 }}</strong
          ><small>考试参与者</small>
        </article>
        <article class="kpi">
          <el-icon><Tickets /></el-icon>
          <span>考试</span><strong>{{ data.examTotal || 0 }}</strong
          ><small>全部考试记录</small>
        </article>
      </section>
      <section class="chart-grid two">
        <article class="surface chart-card">
          <div class="card-title">
            <h3>角色构成</h3>
            <span>真实用户分布</span>
          </div>
          <EChart :option="donutOption" height="310px" />
        </article>
        <article class="surface chart-card">
          <div class="card-title">
            <h3>考试状态</h3>
            <span>从草稿到闭环</span>
          </div>
          <EChart :option="statusOption" height="310px" />
        </article>
      </section>
    </template>

    <template v-else-if="auth.user?.role === 'TEACHER'">
      <section class="kpi-grid">
        <article class="kpi featured">
          <el-icon><Collection /></el-icon>
          <span>我的题目</span><strong>{{ data.questionTotal || 0 }}</strong
          ><small>可用题库</small>
        </article>
        <article class="kpi">
          <el-icon><Tickets /></el-icon>
          <span>考试总数</span><strong>{{ data.examTotal || 0 }}</strong>
          <small>{{ data.publishedTotal || 0 }} 场进行或已发布</small>
        </article>
        <article class="kpi">
          <el-icon><Finished /></el-icon>
          <span>已阅卷</span><strong>{{ data.submittedTotal || 0 }}</strong>
          <small>共指定 {{ data.assignedTotal || 0 }} 人次</small>
        </article>
        <article class="kpi">
          <el-icon><Reading /></el-icon>
          <span>平均成绩</span><strong>{{ data.averageScore || 0 }}</strong
          ><small>全部已阅卷考试</small>
        </article>
      </section>
      <section class="chart-grid teacher-grid">
        <article class="surface chart-card">
          <div class="card-title">
            <h3>题型资产</h3>
            <span>按题型统计题库</span>
          </div>
          <EChart :option="teacherTypeOption" height="300px" />
        </article>
        <article class="surface chart-card wide">
          <div class="card-title">
            <h3>最近考试参与度</h3>
            <span>指定与交卷人数对比</span>
          </div>
          <EChart :option="examSummaryOption" height="300px" />
        </article>
      </section>
      <article class="surface quick-panel">
        <div>
          <h3>下一步要做什么？</h3>
          <p>从题库组卷后，创建考试并指定学生，发布即生成不可变快照。</p>
        </div>
        <el-button type="primary" :icon="Collection" @click="router.push('/questions')"
          >管理题库</el-button
        >
        <el-button :icon="Tickets" @click="router.push('/exams')">创建考试</el-button>
      </article>
    </template>

    <template v-else>
      <section class="kpi-grid">
        <article class="kpi featured">
          <el-icon><Tickets /></el-icon>
          <span>分配给我的考试</span><strong>{{ data.assignedTotal || 0 }}</strong
          ><small>含历史考试</small>
        </article>
        <article class="kpi">
          <el-icon><Finished /></el-icon>
          <span>已完成</span><strong>{{ data.completedTotal || 0 }}</strong
          ><small>正式成绩已生成</small>
        </article>
        <article class="kpi">
          <el-icon><Reading /></el-icon>
          <span>平均成绩</span><strong>{{ data.averageScore || 0 }}</strong
          ><small>本人真实成绩</small>
        </article>
        <article class="kpi">
          <el-icon><Collection /></el-icon>
          <span>错题数</span><strong>{{ data.wrongTotal || 0 }}</strong>
          <small>{{ data.inProgressTotal || 0 }} 场正在答题</small>
        </article>
      </section>
      <section class="chart-grid two">
        <article class="surface chart-card">
          <div class="card-title">
            <h3>成绩走势</h3>
            <span>最近正式成绩</span>
          </div>
          <EChart :option="scoreOption" height="300px" />
        </article>
        <article class="surface recent-card">
          <div class="card-title">
            <h3>最近考试</h3>
            <span>按开始时间排序</span>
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
                  {{ item.attemptStatus || item.examStatus }} ·
                  {{ item.score == null ? '暂无成绩' : `${item.score} 分` }}
                </span>
              </div>
              <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
          <div v-else class="empty-state">暂无考试安排</div>
        </article>
      </section>
    </template>
  </div>
</template>

<style scoped>
.overline {
  margin: 0 0 8px !important;
  color: var(--brand) !important;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.18em;
}
.date-chip {
  padding: 9px 13px;
  border: 1px solid var(--line);
  border-radius: 999px;
  color: var(--muted);
  background: rgba(255, 255, 255, 0.7);
  font-size: 12px;
  white-space: nowrap;
}
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}
.kpi {
  position: relative;
  min-height: 164px;
  padding: 22px;
  border: 1px solid var(--line);
  border-radius: 17px;
  background: #fff;
  overflow: hidden;
}
.kpi::after {
  content: '';
  position: absolute;
  width: 84px;
  height: 84px;
  right: -30px;
  bottom: -30px;
  border-radius: 50%;
  background: var(--brand-soft);
}
.kpi.featured {
  color: #fff;
  border-color: transparent;
  background: linear-gradient(135deg, #123f44, #006d77);
  box-shadow: 0 15px 35px rgba(0, 89, 96, 0.2);
}
.kpi.featured::after {
  background: rgba(243, 181, 47, 0.15);
  border: 20px solid rgba(243, 181, 47, 0.08);
}
.kpi > .el-icon {
  position: absolute;
  top: 22px;
  right: 22px;
  font-size: 22px;
  color: var(--brand);
}
.kpi.featured > .el-icon {
  color: #8de0d6;
}
.kpi span,
.kpi strong,
.kpi small {
  display: block;
}
.kpi span {
  color: var(--muted);
  font-size: 12px;
}
.kpi.featured span,
.kpi.featured small {
  color: #b8d5d2;
}
.kpi strong {
  margin: 10px 0 6px;
  font-family: Georgia, 'Songti SC', serif;
  font-size: 42px;
  line-height: 1;
}
.kpi small {
  color: #91a09f;
  font-size: 11px;
}
.chart-grid {
  display: grid;
  gap: 16px;
}
.chart-grid.two {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}
.teacher-grid {
  grid-template-columns: minmax(280px, 0.75fr) minmax(0, 1.25fr);
}
.chart-card,
.recent-card {
  padding: 22px;
}
.card-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 4px;
}
.card-title h3 {
  margin: 0;
  font-family: Georgia, 'Songti SC', serif;
  font-size: 19px;
}
.card-title span {
  color: #8a9b9b;
  font-size: 11px;
}
.quick-panel {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 22px 26px;
}
.quick-panel div {
  flex: 1;
}
.quick-panel h3 {
  margin: 0 0 5px;
  font-family: Georgia, 'Songti SC', serif;
}
.quick-panel p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
}
.recent-list {
  display: grid;
  gap: 7px;
  margin-top: 15px;
}
.recent-list button {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 11px;
  border: 0;
  border-radius: 12px;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
}
.recent-list button:hover {
  background: #f1f8f6;
}
.date-box {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  align-content: center;
  border-radius: 11px;
  background: var(--brand-soft);
  color: var(--brand-dark);
}
.date-box strong,
.date-box span {
  line-height: 1.1;
}
.date-box span {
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
  text-overflow: ellipsis;
  white-space: nowrap;
}
.recent-copy span {
  margin-top: 4px;
  color: var(--muted);
  font-size: 11px;
}
@media (max-width: 1050px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .teacher-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 700px) {
  .chart-grid.two {
    grid-template-columns: 1fr;
  }
  .quick-panel {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
