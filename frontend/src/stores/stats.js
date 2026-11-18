import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { getCategory, getDaily, getOverview, getTrend } from '@/api/stats'

/** 后端无数据时的兜底结构，保证模板取值不会报错 */
const EMPTY_OVERVIEW = {
  totalCount: 0,
  totalDurationMin: 0,
  totalDistanceKm: 0,
  totalCalories: 0,
}

/**
 * 数据统计页状态
 *
 * 设计要点：概览 / 项目分布 / 打卡日历 / 趋势各自持有 loading 与 error，
 * 任意一块失败都不会让整页白屏，只影响自己那一张卡片。
 */
export const useStatsStore = defineStore('stats', () => {
  /* ------------------------------ state ------------------------------ */
  const overview = ref({ ...EMPTY_OVERVIEW })
  const categoryList = ref([])
  const dailyList = ref([])
  const trendList = ref([])

  const baseLoading = ref(false)
  const trendLoading = ref(false)
  /** 打卡日历单独加载：切换区间时不连累概览卡片一起闪骨架屏 */
  const dailyLoading = ref(false)
  const baseError = ref('')
  const trendError = ref('')
  const dailyError = ref('')

  /* ------------------------------ getters ------------------------------ */
  /** 该用户一条运动记录都没有：用于整页级别的空状态提示 */
  const isEmpty = computed(
    () =>
      !Number(overview.value.totalCount) &&
      !categoryList.value.length &&
      !dailyList.value.length,
  )

  const hasTrend = computed(() => trendList.value.length > 0)
  const hasCategory = computed(() => categoryList.value.length > 0)
  const hasDaily = computed(() => dailyList.value.length > 0)

  /* ------------------------------ actions ------------------------------ */
  /** 概览 + 项目分布 + 打卡日历：三者并行，互不阻塞 */
  async function loadBase(days = 365) {
    baseLoading.value = true
    baseError.value = ''

    const [overviewRes, categoryRes, dailyRes] = await Promise.allSettled([
      getOverview(),
      getCategory(),
      getDaily(days),
    ])

    overview.value =
      overviewRes.status === 'fulfilled' && overviewRes.value
        ? overviewRes.value
        : { ...EMPTY_OVERVIEW }
    categoryList.value =
      categoryRes.status === 'fulfilled' && Array.isArray(categoryRes.value)
        ? categoryRes.value
        : []
    dailyList.value =
      dailyRes.status === 'fulfilled' && Array.isArray(dailyRes.value) ? dailyRes.value : []

    dailyError.value =
      dailyRes.status === 'rejected'
        ? dailyRes.reason?.message || '打卡日历数据加载失败'
        : ''

    // 概览是这一组里的核心数据，它失败才认为整块加载失败
    if (overviewRes.status === 'rejected') {
      baseError.value = overviewRes.reason?.message || '统计数据加载失败'
    }

    baseLoading.value = false
  }

  /** 打卡日历：切换区间（90 / 180 / 365 天）时单独重载 */
  async function loadDaily(days = 365) {
    dailyLoading.value = true
    dailyError.value = ''
    try {
      const data = await getDaily(days)
      dailyList.value = Array.isArray(data) ? data : []
    } catch (err) {
      dailyList.value = []
      dailyError.value = err?.message || '打卡日历数据加载失败'
    } finally {
      dailyLoading.value = false
    }
  }

  /** 趋势柱状图：维度 / 周期数变化时调用 */
  async function loadTrend({ type = 'week', limit = 12 } = {}) {
    trendLoading.value = true
    trendError.value = ''
    try {
      const data = await getTrend({ type, limit })
      trendList.value = Array.isArray(data) ? data : []
    } catch (err) {
      trendList.value = []
      trendError.value = err?.message || '趋势数据加载失败'
    } finally {
      trendLoading.value = false
    }
  }

  return {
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
    loadBase,
    loadDaily,
    loadTrend,
  }
})