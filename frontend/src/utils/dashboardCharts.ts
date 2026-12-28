import { computed, type Ref } from 'vue'

const chartText = '#6b7c90'
const chartAxis = '#93a2b3'
const chartGrid = '#e9eff5'
const chartPalette = ['#0d607a', '#18a39a', '#e3a33c', '#5b7cfa', '#d85b72', '#8b6fcb']
const tooltipStyle = {
  backgroundColor: 'rgba(8, 27, 47, 0.94)',
  borderWidth: 0,
  padding: [10, 13],
  textStyle: { color: '#f4f8fb', fontSize: 12 },
  extraCssText: 'border-radius: 11px; box-shadow: 0 12px 32px rgba(8, 27, 47, .22);',
}
const axisLabel = { color: chartText, fontSize: 11 }
const axisLine = { lineStyle: { color: '#d7e1eb' } }
const splitLine = { lineStyle: { color: chartGrid, type: 'dashed' } }

const sumValues = (items: any[] | undefined, key = 'value') =>
  (items || []).reduce((total, item) => total + Number(item[key] || 0), 0)

export function useDashboardCharts(data: Ref<Record<string, any>>) {
  const hasRoleData = computed(() => sumValues(data.value.roleDistribution) > 0)
  const hasStatusData = computed(() => sumValues(data.value.examStatus, 'count') > 0)
  const hasQuestionTypeData = computed(() => sumValues(data.value.questionType) > 0)
  const hasExamSummaryData = computed(() => (data.value.examSummaries || []).length > 0)
  const hasScoreTrend = computed(() => (data.value.scoreTrend || []).length > 0)

  const donutOption = computed(() => ({
    color: chartPalette,
    animationDuration: 700,
    tooltip: {
      ...tooltipStyle,
      trigger: 'item',
      formatter: '{b}<br/>{c} 人 · {d}%',
    },
    title: {
      text: String(data.value.userTotal || 0),
      subtext: '平台用户',
      left: 'center',
      top: '32%',
      textStyle: {
        color: '#14263d',
        fontSize: 28,
        fontWeight: 750,
        fontFamily: 'Inter, Segoe UI, sans-serif',
      },
      subtextStyle: { color: chartAxis, fontSize: 11, lineHeight: 18 },
    },
    legend: {
      bottom: 3,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 22,
      textStyle: { color: chartText, fontSize: 11 },
    },
    series: [
      {
        type: 'pie',
        radius: ['57%', '77%'],
        center: ['50%', '43%'],
        avoidLabelOverlap: true,
        itemStyle: {
          borderColor: '#fff',
          borderRadius: 7,
          borderWidth: 3,
        },
        label: { show: false },
        emphasis: { scaleSize: 5 },
        data: (data.value.roleDistribution || []).map((item: any) => ({
          name: item.name,
          value: item.value,
        })),
      },
    ],
  }))

  const statusLabels: Record<string, string> = {
    DRAFT: '草稿',
    PUBLISHED: '已发布',
    CANCELLED: '已取消',
    CLOSED: '已关闭',
  }

  const statusOption = computed(() => ({
    animationDuration: 700,
    grid: { left: 10, right: 16, top: 28, bottom: 8, containLabel: true },
    tooltip: {
      ...tooltipStyle,
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(13, 96, 122, .05)' } },
    },
    xAxis: {
      type: 'category',
      data: (data.value.examStatus || []).map(
        (item: any) => statusLabels[item.status] || item.status,
      ),
      axisLine,
      axisTick: { show: false },
      axisLabel,
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLabel,
      splitLine,
    },
    series: [
      {
        type: 'bar',
        barMaxWidth: 38,
        data: (data.value.examStatus || []).map((item: any) => item.count),
        showBackground: true,
        backgroundStyle: { color: '#f4f7fa', borderRadius: [8, 8, 3, 3] },
        itemStyle: {
          borderRadius: [8, 8, 3, 3],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: '#1684a0' },
              { offset: 1, color: '#0b4a62' },
            ],
          },
        },
        label: { show: true, position: 'top', color: chartText, fontSize: 11 },
      },
    ],
  }))

  const teacherTypeOption = computed(() => ({
    color: chartPalette,
    animationDuration: 700,
    tooltip: {
      ...tooltipStyle,
      trigger: 'item',
      formatter: '{b}<br/>{c} 题 · {d}%',
    },
    title: {
      text: String(data.value.questionTotal || 0),
      subtext: '题库总量',
      left: 'center',
      top: '31%',
      textStyle: {
        color: '#14263d',
        fontSize: 27,
        fontWeight: 750,
        fontFamily: 'Inter, Segoe UI, sans-serif',
      },
      subtextStyle: { color: chartAxis, fontSize: 11, lineHeight: 18 },
    },
    legend: {
      bottom: 2,
      left: 'center',
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 18,
      textStyle: { color: chartText, fontSize: 11 },
    },
    series: [
      {
        type: 'pie',
        radius: ['54%', '75%'],
        center: ['50%', '42%'],
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 7 },
        label: { show: false },
        emphasis: { scaleSize: 5 },
        data: (data.value.questionType || []).map((item: any) => ({
          name: item.name,
          value: item.value,
        })),
      },
    ],
  }))

  const examSummaryOption = computed(() => ({
    animationDuration: 700,
    color: ['#a9c3d2', '#0f8a83'],
    tooltip: {
      ...tooltipStyle,
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(13, 96, 122, .05)' } },
    },
    legend: {
      top: 0,
      right: 6,
      icon: 'circle',
      itemWidth: 8,
      itemHeight: 8,
      itemGap: 18,
      textStyle: { color: chartText, fontSize: 11 },
    },
    grid: { left: 10, right: 12, top: 38, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category',
      data: (data.value.examSummaries || []).map((item: any) => item.title),
      axisLabel: { ...axisLabel, width: 68, overflow: 'truncate' },
      axisLine,
      axisTick: { show: false },
    },
    yAxis: { type: 'value', minInterval: 1, axisLabel, splitLine },
    series: [
      {
        name: '指定人数',
        type: 'bar',
        barMaxWidth: 18,
        barGap: '24%',
        data: (data.value.examSummaries || []).map((item: any) => item.assigned),
        itemStyle: { borderRadius: [6, 6, 2, 2] },
      },
      {
        name: '已交卷',
        type: 'bar',
        barMaxWidth: 18,
        data: (data.value.examSummaries || []).map((item: any) => item.submitted),
        itemStyle: {
          borderRadius: [6, 6, 2, 2],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: '#22aaa0' },
              { offset: 1, color: '#0c736d' },
            ],
          },
        },
      },
    ],
  }))

  const scoreOption = computed(() => ({
    animationDuration: 750,
    tooltip: {
      ...tooltipStyle,
      trigger: 'axis',
      formatter: '{b}<br/>正式成绩：{c}',
      axisPointer: { type: 'line', lineStyle: { color: '#8bb6c4', type: 'dashed' } },
    },
    grid: { left: 10, right: 18, top: 26, bottom: 10, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: (data.value.scoreTrend || []).map((item: any) => item.title),
      axisLabel: { ...axisLabel, width: 78, overflow: 'truncate' },
      axisLine,
      axisTick: { show: false },
    },
    yAxis: {
      type: 'value',
      axisLabel,
      splitLine,
    },
    series: [
      {
        type: 'line',
        smooth: 0.36,
        symbol: 'circle',
        symbolSize: 8,
        showSymbol: true,
        lineStyle: {
          width: 3,
          color: '#0f8194',
          shadowBlur: 8,
          shadowColor: 'rgba(15,129,148,.2)',
        },
        itemStyle: { color: '#fff', borderColor: '#0f8194', borderWidth: 3 },
        emphasis: { scale: 1.35 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(22, 145, 157, .28)' },
              { offset: 1, color: 'rgba(22, 145, 157, .015)' },
            ],
          },
        },
        data: (data.value.scoreTrend || []).map((item: any) => item.score),
      },
    ],
  }))

  function statusText(value: string) {
    return (
      {
        IN_PROGRESS: '答题中',
        GRADING: '阅卷中',
        GRADED: '已阅卷',
        CANCELLED: '已取消',
        CLOSED: '已结束',
        PUBLISHED: '已发布',
        DRAFT: '草稿',
      }[value] || value
    )
  }

  return {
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
  }
}
