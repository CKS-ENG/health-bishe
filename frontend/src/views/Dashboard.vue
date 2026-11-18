<template>
  <div class="dashboard">
    <!-- ==================== 欢迎横幅 ==================== -->
    <section class="hero animate-up">
      <div class="hero-glow" />
      <div class="hero-main">
        <p class="hero-greeting">{{ greeting }}，{{ userStore.displayName }}</p>
        <h2 class="hero-title">今天也要<span class="hero-highlight">动起来</span></h2>
        <p class="hero-desc">{{ todayText }} · 坚持记录，让每一次汗水都有迹可循</p>
        <div class="hero-actions">
          <router-link to="/sportRecord" class="hero-btn hero-btn--solid">
            <el-icon><Plus /></el-icon>
            立即打卡
          </router-link>
          <router-link to="/aiAssistant" class="hero-btn hero-btn--ghost">
            <el-icon><MagicStick /></el-icon>
            AI 运动建议
          </router-link>
        </div>
      </div>
      <div class="hero-pulse">
        <svg viewBox="0 0 200 80" fill="none" aria-hidden="true">
          <path
            d="M0 56h30l14-30 20 48 16-38 12 20h24l14-26 16 26h54"
            stroke="rgba(255,255,255,0.9)"
            stroke-width="3"
            stroke-linecap="round"
            stroke-linejoin="round"
          />
        </svg>
      </div>
    </section>

    <!-- ==================== 数据总览（Bento Grid） ==================== -->
    <section class="stat-grid">
      <el-skeleton v-if="loading" :rows="2" animated class="stat-skeleton app-card glass-card" />

      <article
        v-for="(item, index) in statCards"
        v-else
        :key="item.label"
        class="app-card glass-card app-card--hover stat-card animate-up"
        :style="{ animationDelay: `${index * 70}ms` }"
      >
        <!-- 右下角巨型运动图标水印 -->
        <svg
          v-if="index === 0"
          class="stat-watermark"
          :style="{ color: item.color }"
          viewBox="0 0 24 24"
          fill="none"
          aria-hidden="true"
        >
          <path
            d="M2 13h4l2.4-6.4 4 13.8 2.8-8.6 2 3.2H21"
            stroke="currentColor"
            stroke-width="1.8"
            stroke-linecap="round"
            stroke-linejoin="round"
          />
        </svg>
        <svg
          v-else-if="index === 1"
          class="stat-watermark"
          :style="{ color: item.color }"
          viewBox="0 0 24 24"
          fill="none"
          aria-hidden="true"
        >
          <rect x="2.2" y="9" width="4.4" height="6" rx="1.4" stroke="currentColor" stroke-width="1.8" />
          <rect x="17.4" y="9" width="4.4" height="6" rx="1.4" stroke="currentColor" stroke-width="1.8" />
          <path d="M6.6 12h10.8" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" />
        </svg>
        <svg
          v-else-if="index === 2"
          class="stat-watermark"
          :style="{ color: item.color }"
          viewBox="0 0 24 24"
          fill="none"
          aria-hidden="true"
        >
          <path
            d="M2 16.5h11.6l3.6-2.2 2.6 3.1v2.1H2z"
            stroke="currentColor"
            stroke-width="1.6"
            stroke-linejoin="round"
          />
          <path
            d="M8.4 16.5 10 13.2m1.6 3.3 1.4-3.1M14 16.5l1.1-2.6"
            stroke="currentColor"
            stroke-width="1.4"
            stroke-linecap="round"
          />
        </svg>
        <svg
          v-else
          class="stat-watermark"
          :style="{ color: item.color }"
          viewBox="0 0 24 24"
          fill="none"
          aria-hidden="true"
        >
          <circle cx="12" cy="12" r="8.6" stroke="currentColor" stroke-width="1.6" />
          <circle cx="12" cy="12" r="4.6" stroke="currentColor" stroke-width="1.6" />
          <circle cx="12" cy="12" r="1.4" fill="currentColor" />
        </svg>

        <div class="stat-icon" :style="{ background: item.soft }">
          <el-icon :style="{ color: item.color }"><component :is="item.icon" /></el-icon>
        </div>
        <div class="stat-body">
          <p class="stat-label">{{ item.label }}</p>
          <p class="stat-value">
            {{ item.value }}<span class="stat-unit">{{ item.unit }}</span>
          </p>
          <div v-if="item.progress !== undefined" class="stat-progress">
            <span :style="{ width: `${item.progress}%` }" />
          </div>
          <p v-if="index === 0" class="stat-meta">
            <span class="stat-meta-text">
              平均每次
              {{
                (
                  (Number(overview.totalDurationMin || 0) / (Number(overview.totalCount) || 1)) || 0
                ).toFixed(0)
              }}
              分钟
            </span>
            <span
              v-if="trendList.length > 1"
              class="stat-trend"
              :class="
                Number(trendList[trendList.length - 1].totalDurationMin || 0) >=
                Number(trendList[trendList.length - 2].totalDurationMin || 0)
                  ? 'is-up'
                  : 'is-down'
              "
            >
              {{
                Number(trendList[trendList.length - 1].totalDurationMin || 0) >=
                Number(trendList[trendList.length - 2].totalDurationMin || 0)
                  ? '↑'
                  : '↓'
              }}
              {{ trendType === 'week' ? '较上周' : '较上月' }}
            </span>
          </p>
          <p v-else-if="index === 1" class="stat-meta">
            <span class="stat-meta-text">已累计的运动记录</span>
            <span
              v-if="trendList.length > 1"
              class="stat-trend"
              :class="
                Number(trendList[trendList.length - 1].recordCount || 0) >=
                Number(trendList[trendList.length - 2].recordCount || 0)
                  ? 'is-up'
                  : 'is-down'
              "
            >
              {{
                Number(trendList[trendList.length - 1].recordCount || 0) >=
                Number(trendList[trendList.length - 2].recordCount || 0)
                  ? '↑'
                  : '↓'
              }}
              {{ trendType === 'week' ? '较上周' : '较上月' }}
            </span>
          </p>
          <p v-else-if="index === 2" class="stat-meta">
            <span class="stat-meta-text">
              平均每次
              {{
                (
                  (Number(overview.totalDistanceKm || 0) / (Number(overview.totalCount) || 1)) || 0
                ).toFixed(2)
              }}
              km
            </span>
            <span class="stat-trend is-flat">累计里程</span>
          </p>
          <p v-else class="stat-meta">
            <span class="stat-meta-text">{{ item.hint }}</span>
            <span class="stat-trend is-flat">目标追踪</span>
          </p>
        </div>
      </article>
    </section>

    <!-- ==================== 图表区：一张全宽卡片，左右均分 ==================== -->
    <section class="app-card glass-card chart-card chart-panel animate-up" style="animation-delay: 300ms">
      <div class="chart-split">
        <!-- 折线图：运动趋势 -->
        <div class="chart-pane">
          <header class="section-head">
            <div>
              <h3>运动趋势</h3>
              <span>按{{ trendType === 'week' ? '周' : '月' }}聚合的运动时长与次数</span>
            </div>
            <el-radio-group v-model="trendType" size="small">
              <el-radio-button value="month">按月</el-radio-button>
              <el-radio-button value="week">按周</el-radio-button>
            </el-radio-group>
          </header>

          <el-skeleton v-if="trendLoading" :rows="5" animated />
          <BaseChart v-else-if="trendList.length" :option="trendOption" height="288px" />
          <el-empty v-else description="暂无趋势数据，先去打一次卡吧" :image-size="84" />
        </div>

        <!-- 饼图：项目分布 -->
        <div class="chart-pane">
          <header class="section-head">
            <div>
              <h3>项目分布</h3>
              <span>各运动项目的次数占比</span>
            </div>
          </header>

          <el-skeleton v-if="loading" :rows="5" animated />
          <div v-else-if="categoryList.length" class="donut-wrap">
            <BaseChart :option="categoryOption" height="288px" />
            <!-- 中心文字用 HTML 叠加，靠 CSS 居中，避免 ECharts title 在环形图里对不齐 -->
            <div class="donut-center">
              <strong>{{ categoryTotal }}</strong>
              <span>总次数</span>
            </div>
          </div>
          <el-empty v-else description="还没有运动记录" :image-size="84" />
        </div>
      </div>
    </section>

    <!-- ==================== 功能入口 ==================== -->
    <section class="app-card glass-card entrance animate-up" style="animation-delay: 440ms">
      <header class="section-head">
        <div>
          <h3>功能入口</h3>
          <span>快速前往各个模块</span>
        </div>
      </header>

      <div class="entrance-grid">
        <router-link
          v-for="item in entranceList"
          :key="item.path"
          :to="item.path"
          class="app-card app-card--gradient entrance-item"
        >
          <div class="entrance-icon">
            <el-icon><component :is="item.meta.icon" /></el-icon>
          </div>
          <div>
            <strong>{{ item.meta.title }}</strong>
            <span>{{ entranceDesc[item.path] }}</span>
          </div>
          <el-icon class="entrance-arrow"><ArrowRight /></el-icon>
        </router-link>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'

import { getCategory, getOverview, getTrend } from '@/api/stats'
import { listGoals } from '@/api/sportGoal'
import BaseChart from '@/components/BaseChart.vue'
import { menuRoutes } from '@/router'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

/** 图表配色：极光玻璃主题的多巴胺亮色 */
const CHART_COLORS = ['#0EA5E9', '#3B82F6', '#10B981', '#F97316', '#06B6D4', '#22D3EE']

/** 玻璃质感 tooltip：半透明白 + 亮边框 + 带蓝调投影 */
const LIGHT_TOOLTIP = {
  backgroundColor: 'rgba(255, 255, 255, 0.86)',
  borderColor: 'rgba(255, 255, 255, 0.9)',
  borderWidth: 1,
  padding: [10, 14],
  textStyle: { color: '#1F2937', fontSize: 12 },
  extraCssText:
    'border-radius:12px;box-shadow:0 12px 32px rgba(31,38,135,0.12);backdrop-filter:blur(12px);',
}

const loading = ref(true)
const trendLoading = ref(true)
const trendType = ref('month')

const overview = ref({
  totalCount: 0,
  totalDurationMin: 0,
  totalDistanceKm: 0,
  totalCalories: 0,
})
const trendList = ref([])
const categoryList = ref([])
const goalList = ref([])

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 11) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const todayText = computed(() => {
  const now = new Date()
  const week = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  return `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${week[now.getDay()]}`
})

/* -------------------- 目标完成率 -------------------- */
const activeGoals = computed(() => goalList.value.filter((item) => item.status === '进行中'))

/** 多个进行中目标时取平均完成率，单个目标封顶 100% */
const goalRate = computed(() => {
  if (!activeGoals.value.length) return 0
  const total = activeGoals.value.reduce((sum, item) => {
    const target = Number(item.targetValue) || 0
    if (target <= 0) return sum
    return sum + Math.min((Number(item.achievedValue) || 0) / target, 1)
  }, 0)
  return Math.round((total / activeGoals.value.length) * 100)
})

const goalHint = computed(() => {
  if (!goalList.value.length) return '尚未设定运动目标'
  if (!activeGoals.value.length) return '没有进行中的目标'
  return `${activeGoals.value.length} 个目标进行中`
})

/* -------------------- 数据卡片 -------------------- */
const statCards = computed(() => [
  {
    label: '总运动时长',
    value: (Number(overview.value.totalDurationMin || 0) / 60).toFixed(1),
    unit: '小时',
    icon: 'AlarmClock',
    color: '#00A8D6',
    soft: '#E0F7FF',
  },
  {
    label: '总运动次数',
    value: overview.value.totalCount ?? 0,
    unit: '次',
    icon: 'Timer',
    color: '#3B82F6',
    soft: '#EAF2FF',
  },
  {
    label: '总运动距离',
    value: Number(overview.value.totalDistanceKm || 0).toFixed(1),
    unit: 'km',
    icon: 'Guide',
    color: '#F59E0B',
    soft: '#FFF7E6',
  },
  {
    label: '目标完成率',
    value: goalRate.value,
    unit: '%',
    icon: 'Aim',
    color: '#10B981',
    soft: '#E8F9F2',
    progress: goalRate.value,
    hint: goalHint.value,
  },
])

/* -------------------- 折线图：运动趋势 -------------------- */
/** 2026-10 -> 10月；2026-W41 -> W41 */
function formatPeriod(period) {
  if (!period) return ''
  if (trendType.value === 'week') return period.replace(/^\d{4}-/, '')
  const month = period.replace(/^\d{4}-/, '')
  return `${Number(month)}月`
}

const trendOption = computed(() => {
  const periods = trendList.value.map((item) => formatPeriod(item.period))
  const durations = trendList.value.map((item) => Number(item.totalDurationMin || 0))
  const counts = trendList.value.map((item) => Number(item.recordCount || 0))

  return {
    backgroundColor: 'transparent',
    textStyle: { color: '#6B7280' },
    color: CHART_COLORS,
    // ECharts 6 起 containLabel 已废弃，等价写法见官方说明
    grid: {
      left: 10,
      right: 12,
      top: 44,
      bottom: 0,
      outerBoundsMode: 'same',
      outerBoundsContain: 'axisLabel',
    },
    tooltip: {
      ...LIGHT_TOOLTIP,
      trigger: 'axis',
      axisPointer: { type: 'line', lineStyle: { color: 'rgba(14, 165, 233, 0.35)', width: 2 } },
    },
    legend: {
      right: 0,
      top: 0,
      itemWidth: 10,
      itemHeight: 10,
      icon: 'roundRect',
      textStyle: { color: '#6B7280', fontSize: 12 },
    },
    xAxis: {
      type: 'category',
      data: periods,
      boundaryGap: false,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#D1D5DB' } },
      axisLabel: { color: '#6B7280', fontSize: 12 },
    },
    yAxis: [
      {
        type: 'value',
        name: '分钟',
        nameTextStyle: { color: '#9CA3AF', fontSize: 11 },
        splitLine: { lineStyle: { color: '#F3F4F6', type: 'dashed' } },
        axisLabel: { color: '#6B7280', fontSize: 12 },
      },
      {
        type: 'value',
        name: '次',
        nameTextStyle: { color: '#9CA3AF', fontSize: 11 },
        splitLine: { show: false },
        axisLabel: { color: '#6B7280', fontSize: 12 },
      },
    ],
    series: [
      {
        name: '运动时长',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        data: durations,
        lineStyle: {
          width: 3,
          color: '#0EA5E9',
          shadowBlur: 10,
          shadowColor: 'rgba(14, 165, 233, 0.5)',
        },
        itemStyle: { color: '#0EA5E9', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(14, 165, 233, 0.18)' },
              { offset: 1, color: 'rgba(14, 165, 233, 0)' },
            ],
          },
        },
      },
      {
        name: '运动次数',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        data: counts,
        lineStyle: {
          width: 3,
          color: '#10B981',
          shadowBlur: 10,
          shadowColor: 'rgba(16, 185, 129, 0.45)',
        },
        itemStyle: { color: '#10B981', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: 'rgba(16, 185, 129, 0.16)' },
              { offset: 1, color: 'rgba(16, 185, 129, 0)' },
            ],
          },
        },
      },
    ],
  }
})

/* -------------------- 饼图：项目分布 -------------------- */
/** 环形图中心展示的总次数 */
const categoryTotal = computed(() =>
  categoryList.value.reduce((sum, item) => sum + (Number(item.recordCount) || 0), 0),
)

const categoryOption = computed(() => {
  const data = categoryList.value.map((item) => ({
    name: item.sportName || '未命名项目',
    value: Number(item.recordCount || 0),
  }))

  return {
    backgroundColor: 'transparent',
    textStyle: { color: '#6B7280' },
    color: CHART_COLORS,
    tooltip: {
      ...LIGHT_TOOLTIP,
      trigger: 'item',
      formatter: '{b}<br/>{c} 次 · {d}%',
    },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: '#6B7280', fontSize: 12 },
    },
    series: [
      {
        type: 'pie',
        radius: ['46%', '66%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        /* 去掉死板的白色描边，用圆角切块保留呼吸感 */
        itemStyle: { borderWidth: 0, borderRadius: 8 },
        label: { show: false },
        labelLine: { show: false },
        emphasis: {
          scale: true,
          scaleSize: 8,
          itemStyle: { shadowBlur: 24, shadowColor: 'rgba(14, 165, 233, 0.3)' },
        },
        data,
      },
    ],
  }
})

/* -------------------- 功能入口 -------------------- */
const entranceList = menuRoutes.filter((item) => item.path !== '/dashboard')

const entranceDesc = {
  '/bodyInfo': '体重、体脂与 BMI 记录',
  '/sportRecord': '记录本次运动明细',
  '/sportGoal': '设定并追踪运动目标',
  '/stats': '趋势与项目分布图表',
  '/aiAssistant': '生成运动总结与建议',
}

/* -------------------- 数据加载 -------------------- */
async function loadTrend() {
  trendLoading.value = true
  try {
    const data = await getTrend({ type: trendType.value, limit: 12 })
    trendList.value = data || []
  } catch {
    trendList.value = []
  } finally {
    trendLoading.value = false
  }
}

async function loadAll() {
  loading.value = true
  try {
    const [overviewData, categoryData, goalData] = await Promise.all([
      getOverview(),
      getCategory(),
      listGoals(),
    ])
    overview.value = overviewData || overview.value
    categoryList.value = categoryData || []
    goalList.value = goalData || []
  } catch {
    // 拦截器已提示错误，这里保持默认值渲染
  } finally {
    loading.value = false
  }
}

watch(trendType, loadTrend)

onMounted(() => {
  if (!userStore.userInfo) {
    userStore.fetchProfile().catch(() => {})
  }
  loadAll()
  loadTrend()
})
</script>

<style lang="scss" scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;

  /* 所有顶级区块同宽同边距，保证左右边缘严格对齐 */
  > section {
    width: 100%;
    margin: 0;
  }
}

/* ==========================================================================
   欢迎横幅
   ========================================================================== */
.hero {
  position: relative;
  display: flex;
  align-items: center;
  overflow: hidden;
  padding: 32px 34px;
  border-radius: var(--radius-xl);
  /* 运动健康主色：科技蓝 → 荧光绿 */
  background: linear-gradient(120deg, #0ea5e9 0%, #10b981 100%);
  box-shadow: 0 20px 40px rgba(0, 180, 170, 0.28);
  color: var(--text-inverse);
}

.hero-glow {
  position: absolute;
  top: -90px;
  right: 60px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.28) 0%, transparent 70%);
  pointer-events: none;
}

.hero-main {
  position: relative;
  z-index: 1;
}

.hero-greeting {
  font-size: 14px;
  color: var(--text-inverse-2);
}

.hero-title {
  margin-top: 6px;
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.hero-highlight {
  margin-left: 6px;
  color: var(--text-inverse);
  background: rgba(255, 255, 255, 0.18);
  border-radius: var(--radius-sm);
  padding: 0 10px;
}

.hero-desc {
  margin-top: 10px;
  font-size: 13px;
  color: var(--text-inverse-2);
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 22px;
}

.hero-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 40px;
  padding: 0 20px;
  font-size: 13px;
  font-weight: 600;
  border-radius: var(--radius-full);
  transition: transform var(--transition-fast), box-shadow var(--transition-fast),
    background-color var(--transition-fast);

  &:hover {
    transform: translateY(-2px);
  }

  &--solid {
    color: var(--text-inverse);
    background: rgba(255, 255, 255, 0.18);
    border: 1px solid rgba(255, 255, 255, 0.5);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    box-shadow: 0 8px 20px rgba(3, 20, 60, 0.14);

    &:hover {
      background: rgba(255, 255, 255, 0.3);
    }
  }

  &--ghost {
    color: var(--text-inverse);
    background: rgba(255, 255, 255, 0.16);
    border: 1px solid rgba(255, 255, 255, 0.3);

    &:hover {
      background: rgba(255, 255, 255, 0.26);
    }
  }
}

.hero-pulse {
  position: absolute;
  right: 24px;
  bottom: 12px;
  width: 300px;
  opacity: 0.5;
  pointer-events: none;

  svg {
    width: 100%;
    height: auto;
  }
}

/* ==========================================================================
   数据总览
   ========================================================================== */
.stat-grid {
  display: grid;
  /* 首卡略宽，其余等分，避免文字被挤到换行 */
  grid-template-columns: 1.5fr 1fr 1fr 1fr;
  gap: 16px;
}

.stat-skeleton {
  grid-column: 1 / -1;
}

.stat-card {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 12px;
  min-height: 176px;
  padding: 20px;
  overflow: hidden;
  border: 1px solid var(--stroke-card);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);

  &:hover {
    transform: translateY(-2px);
    border-color: rgba(14, 165, 233, 0.35);
    box-shadow: var(--highlight-card), var(--shadow-e3);
  }
}

/* P1 品牌锚点由全局 .app-card::before 提供，这里不再重复绘制 */
.stat-card,
.chart-card {
  position: relative;
}

/* 图表卡 */
.stat-watermark {
  position: absolute;
  right: -6px;
  top: 50%;
  bottom: auto;
  width: 128px;
  height: 128px;
  opacity: 0.11;
  transform: translateY(-50%);
  pointer-events: none;
}

.stat-icon {
  flex: 0 0 auto;
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  font-size: 24px;
}

.stat-body {
  position: relative;
  z-index: 1;
  min-width: 0;
  flex: 1;
}

.stat-label {
  font-size: 13px;
  color: var(--text-sub);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stat-value {
  margin-top: 4px;
  font-size: 2.4rem;
  font-weight: 900;
  line-height: 1.1;
  letter-spacing: -0.03em;
  font-variant-numeric: tabular-nums;
  /* 渐变文字：深青 → 深绿，颜色更重更有分量 */
  background: linear-gradient(135deg, #0891b2, #047857);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  -webkit-text-fill-color: transparent;
}

.stat-unit {
  margin-left: 4px;
  font-size: 12px;
  font-weight: 500;
  /* 单位不参与渐变，保持次级灰 */
  color: var(--text-sub);
  -webkit-text-fill-color: var(--text-sub);
  background: none;
}

/* 数字下方的小字说明（真实派生数据，不编造同比） */
.stat-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
  font-size: 12px;
  color: var(--text-sub);

  &::before {
    content: '';
    width: 6px;
    height: 6px;
    flex: 0 0 auto;
    border-radius: 50%;
    background: linear-gradient(135deg, #0ea5e9, #10b981);
  }
}

.stat-meta-text {
  white-space: nowrap;
}

/* 对比趋势小标签：真实取自趋势接口最近两个周期 */
.stat-trend {
  display: inline-flex;
  align-items: center;
  height: 18px;
  padding: 0 7px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;

  &.is-up {
    color: #047857;
    background: rgba(16, 185, 129, 0.14);
  }

  &.is-down {
    /* 运动数据下降不用刺眼红色，改柔和浅橙 */
    color: #b45309;
    background: rgba(249, 115, 22, 0.12);
  }

  &.is-flat {
    color: #075985;
    background: rgba(14, 165, 233, 0.1);
  }
}

.stat-progress {
  margin-top: 10px;
  height: 6px;
  border-radius: var(--radius-full);
  background: rgba(14, 165, 233, 0.12);
  overflow: hidden;

  span {
    display: block;
    height: 100%;
    border-radius: var(--radius-full);
    background: linear-gradient(90deg, #0ea5e9 0%, #10b981 100%);
    box-shadow: 0 0 12px rgba(14, 165, 233, 0.45);
    transition: width var(--transition-slow);
  }
}

.stat-hint {
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-sub);
}

/* ==========================================================================
   图表区
   ========================================================================== */
.chart-panel {
  padding: 24px;

  .section-head h3 {
    display: flex;
    align-items: center;
    gap: 8px;

    &::before {
      content: '';
      width: 4px;
      height: 16px;
      border-radius: 4px;
      background: linear-gradient(180deg, #0ea5e9, #10b981);
    }
  }
}

/* 功能入口卡与图表卡使用同一内边距，保证视觉基线一致 */
.entrance {
  padding: 24px;
}

/* 一张全宽卡片内 60 / 40 分配，两块之间没有边框 */
.chart-split {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr);
  gap: 28px;
}

.chart-pane {
  min-width: 0;
}

.chart-card {
  min-width: 0;
  padding: 24px;
  border: 1px solid var(--stroke-card);
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
  /* 让顶部锚点线被卡片圆角裁住，否则 3px 的方头会戳出圆角 */
  overflow: hidden;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);

  &:hover {
    transform: translateY(-2px);
    border-color: rgba(14, 165, 233, 0.35);
    box-shadow: var(--highlight-card), var(--shadow-e3);
  }
}

/* 环形图中心文字：叠在图表上，位置与 pie.center（50%, 44%）对齐 */
.donut-wrap {
  position: relative;
}

.donut-center {
  position: absolute;
  left: 50%;
  top: 44%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  pointer-events: none;

  strong {
    font-size: 26px;
    font-weight: 800;
    line-height: 1.1;
    letter-spacing: -0.02em;
    font-variant-numeric: tabular-nums;
    background: linear-gradient(135deg, #0ea5e9, #10b981);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
    -webkit-text-fill-color: transparent;
  }

  span {
    font-size: 12px;
    color: var(--text-sub);
  }
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;

  h3 {
    font-size: 18px;
    font-weight: 800;
    letter-spacing: -0.01em;
    color: var(--text-main);
  }

  span {
    display: block;
    margin-top: 3px;
    font-size: 12px;
    color: var(--text-sub);
  }
}

/* ==========================================================================
   功能入口
   ========================================================================== */
.entrance-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.entrance-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  border-radius: 18px;
  background: var(--bg-panel);
  border: 1px solid var(--stroke-card);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  box-shadow: var(--highlight-card), 0 8px 24px -8px rgba(16, 32, 56, 0.12);
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);

  &:hover {
    transform: translateY(-6px);
    box-shadow: var(--highlight-card), var(--shadow-e3);
  }

  /* 四种浅色底循环，覆盖所有入口卡片 */
  &:nth-child(4n + 1) {
    background: rgba(59, 130, 246, 0.14);

    .entrance-icon {
      color: #2563eb;
      background: rgba(59, 130, 246, 0.24);
    }
  }

  &:nth-child(4n + 2) {
    background: rgba(16, 185, 129, 0.14);

    .entrance-icon {
      color: #059669;
      background: rgba(16, 185, 129, 0.24);
    }
  }

  &:nth-child(4n + 3) {
    background: rgba(249, 115, 22, 0.14);

    .entrance-icon {
      color: #ea580c;
      background: rgba(249, 115, 22, 0.24);
    }
  }

  &:nth-child(4n + 4) {
    background: rgba(6, 182, 212, 0.14);

    .entrance-icon {
      color: #0891b2;
      background: rgba(6, 182, 212, 0.24);
    }
  }

  div:not(.entrance-icon) {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  strong {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
  }

  span {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.entrance-icon {
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-size: 20px;
}

.entrance-arrow {
  margin-left: auto;
  font-size: 15px;
  color: #94a3b8;
  transition: transform var(--transition-fast), color var(--transition-fast);
}

.entrance-item:hover .entrance-arrow {
  color: var(--text-primary);
  transform: translateX(3px);
}

/* ==========================================================================
   响应式
   ========================================================================== */
@media (max-width: 1100px) {
  .chart-split {
    grid-template-columns: minmax(0, 1fr);
    gap: 22px;
  }
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .entrance-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .hero {
    padding: 24px;
  }

  .hero-title {
    font-size: 22px;
  }

  .hero-pulse {
    display: none;
  }

  .stat-grid,
  .entrance-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>