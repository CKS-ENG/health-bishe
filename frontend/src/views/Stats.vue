<template>
  <div class="stats">
    <!-- ==================== 页头 ==================== -->
    <header class="dash-head animate-up">
      <div class="dash-title">
        <h2>数据统计</h2>
        <p>从打卡频率到项目结构，全景复盘你的每一次训练</p>
      </div>
      <div class="dash-meta">
        <span class="live-dot" />
        <span>累计 {{ overview.totalCount ?? 0 }} 条记录</span>
        <el-button class="refresh-btn" text @click="refreshAll">
          <el-icon><Refresh /></el-icon>
          刷新
        </el-button>
      </div>
    </header>

    <!-- 一条记录都没有时的引导条 -->
    <div v-if="!baseLoading && isEmpty" class="guide-bar animate-up">
      <el-icon><InfoFilled /></el-icon>
      <span>还没有任何运动记录，先去打卡一次，这里就会热闹起来。</span>
      <router-link class="guide-link" to="/sportRecord">去打卡 →</router-link>
    </div>

    <!-- ==================== KPI 概览 ==================== -->
    <section class="kpi-grid">
      <template v-if="baseLoading">
        <div v-for="n in 4" :key="n" class="panel glass-card kpi">
          <el-skeleton animated :rows="2" />
        </div>
      </template>
      <template v-else>
        <article
          v-for="(item, index) in kpiCards"
          :key="item.label"
          class="panel glass-card kpi animate-up"
          :style="{
            '--kpi-color': item.color,
            '--kpi-soft': item.soft,
            '--kpi-glow': item.glow,
            animationDelay: `${index * 60}ms`,
          }"
        >
          <div class="kpi-glow" />
          <div class="kpi-head">
            <span class="kpi-icon">
              <el-icon><component :is="item.icon" /></el-icon>
            </span>
            <span class="kpi-label">{{ item.label }}</span>
          </div>
          <p class="kpi-value">
            {{ item.value }}<span class="kpi-unit">{{ item.unit }}</span>
          </p>
          <p class="kpi-hint">{{ item.hint }}</p>
        </article>
      </template>
    </section>

    <!-- ==================== 打卡日历热力图 ==================== -->
    <section class="panel glass-card block animate-up" style="animation-delay: 240ms">
      <header class="panel-head">
        <div>
          <h3>打卡日历热力图</h3>
          <span>最近 {{ calendarRangeText }}每天的运动时长（分钟），颜色越亮代表当天运动时间越长</span>
        </div>
        <div class="panel-controls">
          <el-radio-group v-model="calendarRange" size="small">
            <el-radio-button v-for="item in CALENDAR_RANGES" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
          <div class="panel-stat">
            <strong>{{ activeDays }}</strong>
            <span>个活跃日</span>
          </div>
        </div>
      </header>

      <div ref="calendarBoxRef" class="calendar-box">
        <el-skeleton v-if="calendarLoading" animated :rows="5" />
        <ChartState
          v-else-if="calendarError"
          type="error"
          :title="calendarError"
          desc="后端统计接口暂时不可用，请稍后重试"
          height="266px"
          retry
          @retry="reloadCalendar"
        />
        <ChartState
          v-else-if="!hasDaily"
          type="empty"
          title="这段时间还没有打卡记录"
          desc="完成一次运动打卡，热力图上就会亮起一个小方块"
          height="266px"
        />
        <BaseChart v-else :option="calendarOption" height="266px" />
      </div>
    </section>

    <!-- ==================== 趋势柱状图 ==================== -->
    <section class="panel glass-card block animate-up" style="animation-delay: 300ms">
      <header class="panel-head">
        <div>
          <h3>{{ currentMetric.label }}趋势</h3>
          <span>按{{ dimension === 'week' ? '周' : '月' }}聚合，最近 {{ limit }} 个周期</span>
        </div>
        <div class="panel-controls">
          <el-radio-group v-model="metric" size="small">
            <el-radio-button v-for="item in METRICS" :key="item.key" :value="item.key">
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
          <el-radio-group v-model="dimension" size="small">
            <el-radio-button value="week">按周</el-radio-button>
            <el-radio-button value="month">按月</el-radio-button>
          </el-radio-group>
          <el-select v-model="limit" size="small" style="width: 106px">
            <el-option :value="12" label="近 12 期" />
            <el-option :value="24" label="近 24 期" />
            <el-option :value="52" label="近 52 期" />
          </el-select>
        </div>
      </header>

      <el-skeleton v-if="trendLoading" animated :rows="5" />
      <ChartState
        v-else-if="trendError"
        type="error"
        :title="trendError"
        desc="趋势数据拉取失败，请检查网络后重试"
        height="320px"
        retry
        @retry="reloadTrend"
      />
      <ChartState
        v-else-if="!hasTrend"
        type="empty"
        title="暂无可聚合的周期数据"
        desc="先去运动打卡，趋势图会自动按周 / 月聚合"
        height="320px"
      />
      <BaseChart v-else :option="trendOption" height="320px" />
    </section>

    <!-- ==================== 雷达图 + 占比环形图 ==================== -->
    <section class="split-grid">
      <!-- 雷达图：各项目时长占比 -->
      <div class="panel glass-card block animate-up" style="animation-delay: 340ms">
        <header class="panel-head">
          <div>
            <h3>项目时长分布</h3>
            <span>按运动时长取前 {{ RADAR_TOP }} 项，面积越大时长占比越高</span>
          </div>
        </header>

        <el-skeleton v-if="baseLoading" animated :rows="5" />
        <ChartState
          v-else-if="baseError"
          type="error"
          :title="baseError"
          height="320px"
          retry
          @retry="reloadBase"
        />
        <ChartState
          v-else-if="!radarOption"
          type="empty"
          title="还没有可比较的项目时长"
          desc="至少完成一次运动打卡后，这里会展开各项运动的时长雷达"
          height="320px"
        />
        <BaseChart v-else :option="radarOption" height="320px" />
      </div>

      <!-- 环形饼图：项目次数占比 -->
      <div class="panel glass-card block animate-up" style="animation-delay: 380ms">
        <header class="panel-head">
          <div>
            <h3>项目次数占比</h3>
            <span>共 {{ categoryList.length }} 个运动项目</span>
          </div>
        </header>

        <el-skeleton v-if="baseLoading" animated :rows="5" />
        <ChartState
          v-else-if="baseError"
          type="error"
          :title="baseError"
          height="320px"
          retry
          @retry="reloadBase"
        />
        <ChartState
          v-else-if="!hasCategory"
          type="empty"
          title="还没有运动记录"
          desc="完成打卡后即可看到各项目的次数占比"
          height="320px"
        />
        <div v-else class="donut-wrap">
          <BaseChart :option="categoryOption" height="320px" />
          <!-- 中心文字用 HTML 叠加，靠 CSS 居中，避免 ECharts title 在环形图里对不齐 -->
          <div class="donut-center">
            <strong>{{ categoryTotal }}</strong>
            <span>总次数</span>
          </div>
        </div>
      </div>
    </section>

    <!-- ==================== 项目维度明细 ==================== -->
    <section class="panel glass-card block animate-up" style="animation-delay: 420ms">
      <header class="panel-head">
        <div>
          <h3>项目维度明细</h3>
          <span>点击表头可排序，底部为合计行</span>
        </div>
      </header>

      <el-table
        v-if="hasCategory || baseLoading"
        v-loading="baseLoading"
        :data="tableRows"
        max-height="400"
        :show-summary="!!tableRows.length"
        :summary-method="summaryMethod"
        class="stats-table"
      >
        <el-table-column prop="sportName" label="运动项目" min-width="130">
          <template #default="{ row }">
            <div class="sport-cell">
              <span class="sport-dot" :style="{ background: row.color, boxShadow: `0 0 8px ${row.color}` }" />
              <span class="sport-name">{{ row.sportName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="recordCount" label="次数" width="88" align="right" sortable />
        <el-table-column prop="totalDurationMin" label="时长(min)" width="128" align="right" sortable>
          <template #default="{ row }">{{ Number(row.totalDurationMin || 0) }}</template>
        </el-table-column>
        <el-table-column prop="totalDistanceKm" label="距离(km)" width="112" align="right" sortable>
          <template #default="{ row }">{{ Number(row.totalDistanceKm || 0).toFixed(1) }}</template>
        </el-table-column>
        <el-table-column prop="totalCalories" label="消耗(kcal)" width="118" align="right" sortable>
          <template #default="{ row }">{{ Number(row.totalCalories || 0).toFixed(0) }}</template>
        </el-table-column>
        <el-table-column prop="rate" label="次数占比" width="150" sortable>
          <template #default="{ row }">
            <div class="rate-cell">
              <span class="rate-bar">
                <i :style="{ width: `${row.rate}%`, background: row.color, boxShadow: `0 0 8px ${row.color}` }" />
              </span>
              <span class="rate-text">{{ row.rate }}%</span>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <ChartState
        v-else
        type="empty"
        title="暂无项目统计数据"
        desc="运动打卡后，这里会自动汇总每个项目的次数、时长与消耗"
        height="220px"
      />
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

import { storeToRefs } from 'pinia'

import { useStatsStore } from '@/stores/stats'
import BaseChart from '@/components/BaseChart.vue'
import ChartState from '@/components/ChartState.vue'

/* ==========================================================================
   常量
   ========================================================================== */
/** 日历热力图可切换的区间（天），text 用于副标题文案 */
const CALENDAR_RANGES = [
  { label: '近 3 个月', value: 90, text: '3 个月' },
  { label: '近半年', value: 180, text: '半年' },
  { label: '近一年', value: 365, text: '12 个月' },
]

/** 热力图单个格子宽度上限：超过就居中留白，避免短区间被拉成长条 */
const CALENDAR_MAX_CELL = 26

/** 雷达图最多展示的项目数，太多会把轴线标签挤成一团 */
const RADAR_TOP = 8

/** 极光玻璃主题图表配色：科技蓝 / 翠绿 / 亮橙 */
const THEME = {
  cyan: '#0EA5E9',
  cyanDeep: '#0891B2',
  green: '#10B981',
  orange: '#F97316',
  sky: '#0EA5E9',
  blue: '#3B82F6',
  text: '#6B7280',
  text3: '#9CA3AF',
  grid: '#F3F4F6',
  axis: '#D1D5DB',
}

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

const METRICS = [
  {
    key: 'duration',
    label: '运动时长',
    unit: '分钟',
    field: 'totalDurationMin',
    color: '#0EA5E9',
    fade: 'rgba(14, 165, 233, 0.16)',
  },
  {
    key: 'count',
    label: '运动次数',
    unit: '次',
    field: 'recordCount',
    color: '#3B82F6',
    fade: 'rgba(59, 130, 246, 0.16)',
  },
  {
    key: 'distance',
    label: '运动距离',
    unit: '公里',
    field: 'totalDistanceKm',
    color: '#F97316',
    fade: 'rgba(249, 115, 22, 0.16)',
  },
  {
    key: 'calories',
    label: '消耗热量',
    unit: 'kcal',
    field: 'totalCalories',
    color: '#10B981',
    fade: 'rgba(16, 185, 129, 0.16)',
  },
]

/* ==========================================================================
   状态
   ========================================================================== */
const statsStore = useStatsStore()
const {
  overview,
  categoryList,
  dailyList,
  trendList,
  baseLoading,
  trendLoading,
  dailyLoading,
  baseError,
  trendError,
  dailyError,
  isEmpty,
  hasTrend,
  hasCategory,
  hasDaily,
} = storeToRefs(statsStore)

const metric = ref('duration')
const dimension = ref('week')
const limit = ref(12)

/** 热力图当前区间（天） */
const calendarRange = ref(CALENDAR_RANGES[2].value)
/** 热力图容器宽度，用于按列数算出合适的格子宽度 */
const calendarBoxRef = ref(null)
const calendarBoxWidth = ref(0)
let calendarResizeObserver = null

const calendarRangeText = computed(
  () => CALENDAR_RANGES.find((item) => item.value === calendarRange.value)?.text || '12 个月',
)
/** 首屏由 loadBase 拉取，切区间由 loadDaily 拉取，两者取或 */
const calendarLoading = computed(() => baseLoading.value || dailyLoading.value)
const calendarError = computed(() => dailyError.value || baseError.value)

const currentMetric = computed(() => METRICS.find((item) => item.key === metric.value) || METRICS[0])

/* ==========================================================================
   工具
   ========================================================================== */
/** Date -> yyyy-MM-dd（用本地时区，避免 toISOString 的 UTC 偏移） */
function toDateStr(date) {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

/** 2026-10 -> 10月；2026-W41 -> W41 */
function periodLabel(period) {
  if (!period) return ''
  if (dimension.value === 'week') return period.replace(/^\d{4}-/, '')
  return `${Number(period.replace(/^\d{4}-/, ''))}月`
}

/* ==========================================================================
   KPI 卡片
   ========================================================================== */
const kpiCards = computed(() => {
  const count = Number(overview.value.totalCount) || 0
  const durationMin = Number(overview.value.totalDurationMin) || 0
  const distanceKm = Number(overview.value.totalDistanceKm) || 0
  const calories = Number(overview.value.totalCalories) || 0

  return [
    {
      label: '累计运动次数',
      value: count,
      unit: '次',
      hint: count ? `平均每次 ${Math.round(durationMin / count)} 分钟` : '还没有运动记录',
      icon: 'Timer',
      color: '#0891B2',
      soft: '#E0F7FF',
      glow: 'rgba(14, 165, 233, 0.18)',
    },
    {
      label: '累计运动时长',
      value: (durationMin / 60).toFixed(1),
      unit: '小时',
      hint: `共 ${durationMin} 分钟`,
      icon: 'AlarmClock',
      color: '#00A8D6',
      soft: '#E6FAFF',
      glow: 'rgba(14, 165, 233, 0.16)',
    },
    {
      label: '累计运动距离',
      value: distanceKm.toFixed(1),
      unit: 'km',
      hint: count ? `平均每次 ${(distanceKm / count).toFixed(2)} km` : '暂无距离记录',
      icon: 'Guide',
      color: '#F97316',
      soft: '#FFF7ED',
      glow: 'rgba(249, 115, 22, 0.16)',
    },
    {
      label: '累计消耗热量',
      value: calories.toFixed(0),
      unit: 'kcal',
      hint: count ? `平均每次 ${(calories / count).toFixed(0)} kcal` : '暂无消耗记录',
      icon: 'Lightning',
      color: '#10B981',
      soft: '#ECFDF5',
      glow: 'rgba(16, 185, 129, 0.16)',
    },
  ]
})

/** 有打卡的天数 */
const activeDays = computed(() => dailyList.value.length)

/* ==========================================================================
   日历热力图
   ========================================================================== */
const dailyMap = computed(() => {
  const map = new Map()
  dailyList.value.forEach((item) => map.set(item.recordDate, item))
  return map
})

const calendarOption = computed(() => {
  const days = calendarRange.value
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - (days - 1))

  // 补齐区间内每一天（含无记录的天），这样每个方块都可 hover
  const data = []
  const cursor = new Date(start)
  while (cursor <= end) {
    const key = toDateStr(cursor)
    data.push([key, Number(dailyMap.value.get(key)?.totalDurationMin) || 0])
    cursor.setDate(cursor.getDate() + 1)
  }
  // 颜色按当天运动总时长映射；上限向上取到 10 的整数倍，图例刻度才整齐
  const peak = Math.max(...data.map((item) => item[1]))
  const max = Math.max(10, Math.ceil(peak / 10) * 10)

  // 列数 = 首日到周一的前置空位 + 天数，再按 7 天折算；据此决定格子宽度：
  // 长区间自动铺满容器，短区间封顶后居中，避免被拉成长条
  const leading = (start.getDay() + 6) % 7
  const weeks = Math.ceil((leading + days) / 7)
  const available = calendarBoxWidth.value - 70 // 预留左侧星期与右侧留白
  const cellW =
    available > 0
      ? Math.min(Math.max(available / weeks, 8), CALENDAR_MAX_CELL)
      : CALENDAR_MAX_CELL

  return {
    backgroundColor: 'transparent',
    textStyle: { color: THEME.text },
    tooltip: {
      ...LIGHT_TOOLTIP,
      formatter: (params) => {
        const [date] = params.data
        const item = dailyMap.value.get(date)
        if (!item) return `${date}<br/>暂无运动记录`
        return [
          `<b>${date}</b>`,
          `运动时长：<b>${item.totalDurationMin}</b> 分钟`,
          `运动次数：<b>${item.recordCount}</b> 次`,
          `消耗热量：<b>${Number(item.totalCalories || 0).toFixed(0)}</b> kcal`,
        ].join('<br/>')
      },
    },
    visualMap: {
      type: 'continuous',
      min: 0,
      max,
      precision: 0,
      calculable: false,
      orient: 'horizontal',
      // 注意：连续型视觉映射的 itemWidth / itemHeight 是「短边 / 长边」，
      // 横向时 ECharts 会把整条再旋转 90°，所以想要「长 200、厚 10」的横条，
      // 必须写成 itemWidth: 10（厚）/ itemHeight: 200（长）；写反会竖成一根长条
      itemWidth: 10,
      itemHeight: 200,
      left: 'center',
      bottom: 2,
      text: ['长', '短'],
      textStyle: { color: THEME.text3, fontSize: 11 },
      // 浅蓝 → 荧光绿：与蓝绿主题呼应
      inRange: { color: ['#F1F7FF', '#D6ECFF', '#A5DDF7', '#5EEAD4', '#10B981'] },
    },
    calendar: {
      top: 40,
      // 居中摆放：长区间格子按容器摊平刚好铺满，短区间则两侧留白
      left: 'center',
      bottom: 44,
      cellSize: [cellW, 18],
      range: [toDateStr(start), toDateStr(end)],
      itemStyle: { color: '#d5e3f1', borderColor: '#e1ecf7', borderWidth: 2 },
      splitLine: { show: false },
      dayLabel: { color: THEME.text3, fontSize: 11, nameMap: 'ZH', firstDay: 1 },
      monthLabel: { color: THEME.text3, fontSize: 11, nameMap: 'ZH' },
      yearLabel: { show: false },
    },
    series: [
      {
        type: 'heatmap',
        coordinateSystem: 'calendar',
        data,
        emphasis: {
          itemStyle: {
            borderColor: THEME.sky,
            borderWidth: 1,
            shadowBlur: 10,
            shadowColor: 'rgba(14, 165, 233, 0.45)',
          },
        },
      },
    ],
  }
})

/* ==========================================================================
   趋势柱状图
   ========================================================================== */
const trendOption = computed(() => {
  const metricConf = currentMetric.value

  return {
    backgroundColor: 'transparent',
    textStyle: { color: THEME.text },
    grid: {
      left: 8,
      right: 12,
      top: 32,
      bottom: 0,
      // ECharts 6 起 containLabel 已废弃，等价写法见官方说明
      outerBoundsMode: 'same',
      outerBoundsContain: 'axisLabel',
    },
    tooltip: {
      ...LIGHT_TOOLTIP,
      trigger: 'axis',
      axisPointer: { type: 'line', lineStyle: { color: 'rgba(14, 165, 233, 0.35)' } },
      formatter: (params) => {
        const item = params[0]
        return `${item.axisValue}<br/>${metricConf.label}：<b>${item.data}</b> ${metricConf.unit}`
      },
    },
    xAxis: {
      type: 'category',
      data: trendList.value.map((item) => periodLabel(item.period)),
      axisTick: { show: false },
      axisLine: { lineStyle: { color: THEME.axis } },
      axisLabel: { color: THEME.text, fontSize: 12, hideOverlap: true },
    },
    yAxis: {
      type: 'value',
      name: metricConf.unit,
      nameTextStyle: { color: THEME.text3, fontSize: 11, padding: [0, 0, 6, 0] },
      splitLine: { lineStyle: { color: THEME.grid, type: 'dashed' } },
      axisLabel: { color: THEME.text, fontSize: 12 },
    },
    series: [
      {
        name: metricConf.label,
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        data: trendList.value.map((item) => Number(item[metricConf.field] || 0)),
        lineStyle: {
          width: 3,
          color: metricConf.color,
          shadowBlur: 10,
          shadowColor: metricConf.fade,
        },
        itemStyle: { color: metricConf.color, borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 0,
            y2: 1,
            colorStops: [
              { offset: 0, color: metricConf.fade },
              { offset: 1, color: 'rgba(255, 255, 255, 0)' },
            ],
          },
        },
        emphasis: {
          scale: 1.6,
          itemStyle: {
            shadowBlur: 16,
            shadowColor: metricConf.fade,
          },
        },
      },
    ],
  }
})

/* ==========================================================================
   雷达图：各项运动时长
   ========================================================================== */
const radarOption = computed(() => {
  const sorted = categoryList.value
    .map((item) => ({
      name: item.sportName || '未命名项目',
      value: Number(item.totalDurationMin) || 0,
    }))
    .filter((item) => item.value > 0)
    .sort((a, b) => b.value - a.value)
    .slice(0, RADAR_TOP)

  if (sorted.length < 3) return null // 少于 3 个维度画不出有意义的雷达

  const total = sorted.reduce((sum, item) => sum + item.value, 0)
  const max = Math.max(...sorted.map((item) => item.value))

  return {
    backgroundColor: 'transparent',
    textStyle: { color: THEME.text },
    tooltip: {
      ...LIGHT_TOOLTIP,
      formatter: (params) =>
        sorted
          .map((item, index) => {
            const value = params.value[index] || 0
            const rate = total ? ((value / total) * 100).toFixed(1) : '0.0'
            return `${item.name}：<b>${value}</b> 分钟 · ${rate}%`
          })
          .join('<br/>'),
    },
    radar: {
      center: ['50%', '54%'],
      radius: '62%',
      shape: 'polygon',
      splitNumber: 4,
      indicator: sorted.map((item) => ({ name: item.name, max: Math.round(max * 1.15) || 1 })),
      axisName: {
        color: THEME.text,
        fontSize: 11,
        formatter: (name) => (name.length > 6 ? `${name.slice(0, 6)}…` : name),
      },
      splitLine: { lineStyle: { color: THEME.grid, type: 'dashed' } },
      splitArea: { areaStyle: { color: ['rgba(232, 240, 249, 0.6)', 'rgba(214, 227, 241, 0.35)'] } },
      axisLine: { lineStyle: { color: THEME.axis } },
    },
    series: [
      {
        type: 'radar',
        symbolSize: 5,
        data: [
          {
            name: '运动时长(分钟)',
            value: sorted.map((item) => item.value),
            lineStyle: {
              width: 3,
              color: '#0EA5E9',
              shadowBlur: 10,
              shadowColor: 'rgba(14, 165, 233, 0.5)',
            },
            itemStyle: { color: '#0EA5E9' },
            areaStyle: {
              color: {
                type: 'radial',
                x: 0.5,
                y: 0.5,
                r: 0.8,
                colorStops: [
                  { offset: 0, color: 'rgba(14, 165, 233, 0.35)' },
                  { offset: 1, color: 'rgba(14, 165, 233, 0)' },
                ],
              },
            },
          },
        ],
      },
    ],
  }
})

/* ==========================================================================
   环形饼图：项目次数占比
   ========================================================================== */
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
    textStyle: { color: THEME.text },
    color: CHART_COLORS,
    tooltip: { ...LIGHT_TOOLTIP, trigger: 'item', formatter: '{b}<br/>{c} 次 · {d}%' },
    legend: {
      bottom: 0,
      icon: 'circle',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: THEME.text, fontSize: 12 },
    },
    series: [
      {
        type: 'pie',
        radius: ['56%', '78%'],
        center: ['50%', '43%'],
        avoidLabelOverlap: true,
        // 去掉白色描边，纯色块之间自然留白
        itemStyle: { borderWidth: 0, borderRadius: 8 },
        label: { show: false },
        labelLine: { show: false },
        emphasis: {
          scale: true,
          scaleSize: 8,
          itemStyle: { shadowBlur: 24, shadowColor: 'rgba(14, 165, 233, 0.28)' },
        },
        data,
      },
    ],
  }
})

/* ==========================================================================
   明细表
   ========================================================================== */
const tableRows = computed(() => {
  const total = categoryList.value.reduce((sum, item) => sum + (Number(item.recordCount) || 0), 0)
  return categoryList.value.map((item, index) => {
    const count = Number(item.recordCount) || 0
    return {
      ...item,
      color: CHART_COLORS[index % CHART_COLORS.length],
      rate: total ? Math.round((count / total) * 1000) / 10 : 0,
    }
  })
})

/** 表格底部合计行 */
function summaryMethod({ columns, data }) {
  return columns.map((column, index) => {
    if (index === 0) return '合计'
    if (column.property === 'sportName') return ''
    if (column.property === 'rate') return '100%'
    const sum = data.reduce((acc, row) => acc + (Number(row[column.property]) || 0), 0)
    if (column.property === 'totalDistanceKm') return sum.toFixed(1)
    if (column.property === 'totalCalories') return sum.toFixed(0)
    return String(sum)
  })
}

/* ==========================================================================
   数据加载
   ========================================================================== */
function reloadBase() {
  statsStore.loadBase(calendarRange.value)
}

/** 仅重载打卡日历（切换区间 / 单独重试时） */
function reloadCalendar() {
  statsStore.loadDaily(calendarRange.value)
}

function reloadTrend() {
  statsStore.loadTrend({ type: dimension.value, limit: limit.value })
}

function refreshAll() {
  reloadBase()
  reloadTrend()
}

watch([dimension, limit], reloadTrend)
watch(calendarRange, reloadCalendar)

onMounted(() => {
  refreshAll()

  // 容器宽度变化（窗口缩放 / 侧边栏折叠）时重算格子宽度
  if (calendarBoxRef.value) {
    calendarResizeObserver = new ResizeObserver((entries) => {
      calendarBoxWidth.value = entries[0]?.contentRect.width || 0
    })
    calendarResizeObserver.observe(calendarBoxRef.value)
  }
})

onBeforeUnmount(() => {
  calendarResizeObserver?.disconnect()
  calendarResizeObserver = null
})
</script>

<style lang="scss" scoped>
/* ==========================================================================
   页面外壳：浅色轻透风
   ========================================================================== */
.stats {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

/* ==========================================================================
   面板（图表卡片的统一外壳）
   ========================================================================== */
.panel {
  position: relative;
  padding: 24px;
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  border: 1px solid var(--stroke-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
  overflow: hidden;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);

  &:hover {
    transform: translateY(-8px) scale(1.01);
    box-shadow: var(--highlight-card), var(--shadow-e3);
  }
}

/* 面板顶部 3px 品牌渐变锚点：与首页、用户管理页保持一致 */
.panel::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, #0ea5e9, #10b981);
  z-index: 2;
  pointer-events: none;
}

.block {
  min-width: 0;
}

/* ==========================================================================
   页头
   ========================================================================== */
.dash-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.dash-title {
  h2 {
    font-size: 24px;
    font-weight: 800;
    letter-spacing: -0.01em;
    color: var(--text-main);
  }

  p {
    margin-top: 6px;
    font-size: 13px;
    color: var(--text-sub);
  }
}

.dash-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px 8px 14px;
  font-size: 13px;
  font-weight: 500;
  color: var(--text-main);
  border-radius: var(--radius-full);
  background: var(--bg-card);
  box-shadow: var(--shadow-soft);
}

.live-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--brand-primary);
  box-shadow: 0 0 0 4px rgba(14, 165, 233, 0.16);
  animation: live-pulse 1.8s ease-in-out infinite;
}

.refresh-btn {
  color: var(--text-sub);

  &:hover {
    color: var(--brand-primary);
    background: rgba(14, 165, 233, 0.08);
  }
}

/* 空数据引导条 */
.guide-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 18px;
  font-size: 13px;
  color: var(--text-main);
  border-radius: var(--radius-md);
  background: rgba(245, 158, 11, 0.1);
  border: none;
}

.guide-link {
  margin-left: auto;
  font-weight: 600;
  color: #d97706;

  &:hover {
    color: #b45309;
  }
}

/* ==========================================================================
   KPI 卡片
   ========================================================================== */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.kpi {
  padding: 22px 24px;
  overflow: hidden;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);

  &:hover {
    transform: translateY(-8px) scale(1.01);
    box-shadow: var(--highlight-card), var(--shadow-e3);
  }
}

.kpi-glow {
  display: none;
}

.kpi-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.kpi-icon {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-size: 20px;
  color: var(--kpi-color);
  background: var(--kpi-soft);
}

.kpi-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-sub);
}

.kpi-value {
  margin-top: 14px;
  font-size: 2.5rem;
  font-weight: 900;
  line-height: 1.05;
  letter-spacing: -0.03em;
  background: linear-gradient(135deg, #0ea5e9, #10b981);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  -webkit-text-fill-color: transparent;
  font-variant-numeric: tabular-nums;
}

.kpi-unit {
  margin-left: 5px;
  font-size: 12px;
  font-weight: 500;
  color: var(--text-sub);
  -webkit-text-fill-color: var(--text-sub);
}

.kpi-hint {
  margin-top: 8px;
  font-size: 12px;
  color: var(--text-sub);
}

/* ==========================================================================
   区块标题 / 控件
   ========================================================================== */
.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;

  h3 {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 18px;
    font-weight: 800;
    color: var(--text-main);

    /* 图表卡标题前的蓝绿渐变小竖条 */
    &::before {
      content: '';
      width: 4px;
      height: 16px;
      border-radius: 4px;
      background: linear-gradient(180deg, #0ea5e9, #10b981);
    }
  }

  span {
    display: block;
    margin-top: 4px;
    font-size: 12px;
    color: var(--text-sub);
  }
}

.panel-stat {
  display: flex;
  align-items: baseline;
  gap: 5px;

  strong {
    font-size: 20px;
    font-weight: 800;
    color: var(--text-main);
  }

  span {
    margin: 0;
    font-size: 12px;
    color: var(--text-sub);
  }
}

.panel-controls {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

/* ==========================================================================
   分区网格
   ========================================================================== */
.split-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 16px;
  align-items: stretch;
}

/* ==========================================================================
   明细表
   ========================================================================== */
.stats-table {
  /* 浅色表格：从令牌层面覆盖，避免残留暗色底 */
  --el-table-bg-color: transparent;
  --el-table-tr-bg-color: transparent;
  --el-table-header-bg-color: #c3d5e7;
  --el-table-header-text-color: #475569;
  --el-table-text-color: var(--text-main);
  --el-table-border-color: rgba(16, 32, 56, 0.08);
  --el-table-row-hover-bg-color: rgba(16, 185, 129, 0.1);

  :deep(.el-table),
  :deep(.el-table__inner-wrapper),
  :deep(.el-table__header-wrapper),
  :deep(.el-table__body-wrapper),
  :deep(.el-scrollbar__view),
  :deep(.el-table tr),
  :deep(.el-table th.el-table__cell),
  :deep(.el-table td.el-table__cell) {
    background-color: transparent !important;
  }

  :deep(.el-table__inner-wrapper::before) {
    display: none;
  }

  :deep(.el-table__header th.el-table__cell) {
    background: #c3d5e7 !important;
    color: #475569;
    font-weight: 700;
    border-right: none !important;
    border-bottom: 1px solid rgba(16, 32, 56, 0.09) !important;
  }

  /* 斑马纹 + 浅绿悬停 */
  :deep(.el-table__body tr.el-table__row:nth-child(even) > td.el-table__cell) {
    background: rgba(16, 32, 56, 0.06) !important;
  }

  :deep(.el-table__body tr.el-table__row:hover > td.el-table__cell) {
    background: rgba(16, 185, 129, 0.1) !important;
  }

  /* 表头固定：滚动表格内容时始终可见 */
  :deep(.el-table__header-wrapper) {
    position: sticky;
    top: 0;
    z-index: 3;
    background: #c3d5e7;
  }

  /* 表头禁止换行：否则「时长(min)」这类较长列名会把排序三角挤到第二行 */
  :deep(.el-table__header .cell) {
    white-space: nowrap;
    word-break: keep-all;
  }

  :deep(.el-table__body td.el-table__cell) {
    color: var(--text-main);
    font-variant-numeric: tabular-nums;
    border-right: none !important;
    border-bottom: 1px solid rgba(16, 32, 56, 0.06) !important;
  }

  :deep(.el-table__body tr:hover > td.el-table__cell) {
    background: rgba(16, 185, 129, 0.1) !important;
  }

  :deep(.el-table__footer td.el-table__cell) {
    color: var(--text-main);
    font-weight: 600;
    background: rgba(16, 32, 56, 0.1) !important;
    border-top: 1px solid rgba(16, 32, 56, 0.08) !important;
  }

  :deep(.caret-wrapper) {
    height: 20px;
  }

  :deep(.sort-caret.ascending) {
    border-bottom-color: #9ca3af;
  }

  :deep(.sort-caret.descending) {
    border-top-color: #9ca3af;
  }

  :deep(.ascending .sort-caret.ascending) {
    border-bottom-color: #00a8d6;
  }

  :deep(.descending .sort-caret.descending) {
    border-top-color: #00a8d6;
  }

  :deep(.el-loading-mask) {
    background: rgba(233, 241, 249, 0.85);
  }
}

.sport-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.sport-dot {
  flex: 0 0 auto;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.sport-name {
  font-weight: 600;
  color: var(--text-main);
}

.rate-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rate-bar {
  flex: 1;
  height: 6px;
  border-radius: var(--radius-full);
  background: rgba(16, 32, 56, 0.09);
  overflow: hidden;

  i {
    display: block;
    height: 100%;
    border-radius: var(--radius-full);
    transition: width var(--transition-slow);
  }
}

.rate-text {
  flex: 0 0 auto;
  width: 40px;
  text-align: right;
  font-size: 12px;
  color: var(--text-main);
}

/* 环形图中心文字：叠在图表上，位置与 pie.center（50%, 43%）对齐 */
.donut-wrap {
  position: relative;
}

.donut-center {
  position: absolute;
  left: 50%;
  top: 43%;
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
    background: linear-gradient(135deg, #0ea5e9, #10b981);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
    -webkit-text-fill-color: transparent;
    font-variant-numeric: tabular-nums;
  }

  span {
    font-size: 12px;
    color: var(--text-sub);
  }
}

/* ==========================================================================
   Element Plus 浅色适配
   ========================================================================== */
:deep(.el-radio-button__inner) {
  background: var(--bg-card);
  border-color: #e5e7eb;
  color: var(--text-sub);
  font-weight: 500;
}

:deep(.el-radio-button__inner:hover) {
  color: var(--text-main);
}

:deep(.el-radio-button__original-radio:checked + .el-radio-button__inner) {
  background: var(--brand-gradient);
  border-color: transparent;
  color: #fff;
  box-shadow: 0 4px 15px rgba(14, 165, 233, 0.3);
}

:deep(.el-select__wrapper) {
  background: #d5e3f2 !important;
  border: 1px solid #a5bbd1 !important;
  box-shadow: none !important;
}

:deep(.el-select__wrapper.is-focused) {
  border-color: #00a8d6 !important;
  box-shadow: 0 0 0 3px rgba(14, 165, 233, 0.18) !important;
}

:deep(.el-select__placeholder) {
  color: var(--text-sub);
}

:deep(.el-skeleton) {
  --el-skeleton-color: #c9d8e6;
  --el-skeleton-to-color: #e5e7eb;
}

/* ==========================================================================
   动效
   ========================================================================== */
@keyframes live-pulse {
  0%,
  100% {
    opacity: 1;
  }

  50% {
    opacity: 0.35;
  }
}

/* ==========================================================================
   响应式
   ========================================================================== */
@media (max-width: 1200px) {
  .kpi-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 1000px) {
  .split-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 768px) {
  .kpi-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .kpi-value {
    font-size: 28px;
  }

  .dash-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .panel-controls {
    justify-content: flex-start;
  }

  .guide-bar {
    flex-wrap: wrap;
  }

  .guide-link {
    margin-left: 0;
  }
}

@media (max-width: 600px) {
  .panel {
    padding: 18px 16px;
  }
}
</style>