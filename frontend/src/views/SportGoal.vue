<template>
  <div class="sport-goal">
    <!-- ==================== 页面标题 ==================== -->
    <header class="page-header flex-between">
      <div>
        <h2 class="page-title">运动目标</h2>
        <p class="page-subtitle">设定周期目标，用环形进度看见自己的坚持</p>
      </div>
      <div class="header-badge">
        <span class="dot" />
        共 <strong>{{ goals.length }}</strong> 个目标
      </div>
    </header>

    <!-- ==================== 概览（点击卡片按状态筛选下方目标） ==================== -->
    <section class="overview-grid">
      <button
        v-for="(item, index) in overviewCards"
        :key="item.key"
        type="button"
        class="app-card app-card--hover overview-card animate-up"
        :class="{ 'is-active': item.key === activeFilter }"
        :style="{ animationDelay: `${index * 60}ms` }"
        @click="selectFilter(item.key)"
      >
        <span class="overview-icon" :style="{ background: item.soft, color: item.color }">
          <el-icon><component :is="item.icon" /></el-icon>
        </span>
        <div>
          <p class="overview-label">{{ item.label }}</p>
          <p class="overview-value" :style="{ color: item.color }">
            {{ item.value }}<span class="overview-unit">{{ item.unit }}</span>
          </p>
        </div>
      </button>
    </section>

    <!-- ==================== 目标与表单 ==================== -->
    <section class="goal-grid">
      <!-- 目标列表 -->
      <div class="goal-list-wrap">
        <el-skeleton v-if="loading" :rows="6" animated class="app-card" />

        <el-empty
          v-else-if="!pagedGoals.length"
          class="app-card empty-card"
          :description="emptyText"
          :image-size="110"
        />

        <template v-else>
          <div class="goal-list">
            <article
              v-for="(goal, index) in pagedGoals"
              :key="goal.id"
              class="app-card app-card--hover goal-card animate-up"
              :class="[`is-${statusKey(goal.status)}`, { 'is-editing': goal.id === editingId }]"
              :style="{ animationDelay: `${index * 60}ms` }"
            >
              <!-- 环形进度 -->
              <div class="ring">
                <svg viewBox="0 0 120 120" class="ring-svg">
                  <defs>
                    <linearGradient :id="`ring-grad-${goal.id}`" x1="0" y1="0" x2="1" y2="1">
                      <stop offset="0%" :stop-color="ringColors(goal)[0]" />
                      <stop offset="100%" :stop-color="ringColors(goal)[1]" />
                    </linearGradient>
                  </defs>
                  <circle class="ring-track" cx="60" cy="60" r="52" />
                  <circle
                    class="ring-bar"
                    cx="60"
                    cy="60"
                    r="52"
                    :stroke="`url(#ring-grad-${goal.id})`"
                    :stroke-dasharray="CIRCUMFERENCE"
                    :stroke-dashoffset="ringOffset(goal)"
                  />
                </svg>
                <div class="ring-center">
                  <strong>{{ percentOf(goal) }}<i>%</i></strong>
                  <span>完成度</span>
                </div>
              </div>

              <!-- 目标信息 -->
              <div class="goal-body">
                <div class="goal-title">
                  <strong>{{ typeLabel(goal.goalType) }}目标</strong>
                  <el-tag :type="statusTagType(goal.status)" effect="light" size="small" round>
                    {{ goal.status }}
                  </el-tag>
                </div>

                <p class="goal-progress-text">
                  <span class="now">{{ fmtNum(goal.achievedValue) }}</span>
                  <span class="slash">/</span>
                  <span class="target">{{ fmtNum(goal.targetValue) }}</span>
                  <span class="unit">{{ unitOf(goal.goalType) }}</span>
                </p>

                <!-- 细进度条：与左侧环形进度同步，颜色随状态变化 -->
                <div class="goal-bar" :class="`is-${statusKey(goal.status)}`">
                  <span :style="{ width: `${percentOf(goal)}%` }" />
                </div>

                <p class="goal-period">
                  <el-icon><Calendar /></el-icon>
                  {{ goal.periodStart }} 至 {{ goal.periodEnd }}
                  <template v-if="goal.status === '已过期'">
                    <i class="goal-sep" />
                    未达标
                  </template>
                </p>
              </div>

              <!-- 操作 -->
              <div class="goal-actions">
                <el-tooltip content="重新计算完成度" placement="top">
                  <el-button text circle :loading="refreshingId === goal.id" @click="refresh(goal)">
                    <el-icon><Refresh /></el-icon>
                  </el-button>
                </el-tooltip>
                <el-tooltip content="编辑目标" placement="top">
                  <el-button text circle @click="startEdit(goal)">
                    <el-icon><EditPen /></el-icon>
                  </el-button>
                </el-tooltip>
                <el-tooltip content="删除目标" placement="top">
                  <el-button text circle class="danger-btn" @click="remove(goal)">
                    <el-icon><Delete /></el-icon>
                  </el-button>
                </el-tooltip>
              </div>
            </article>
          </div>

          <!-- 同一状态超过一页（3 个）时才出现翻页 -->
          <div v-if="filteredGoals.length > PAGE_SIZE" class="goal-pagination">
            <el-pagination
              v-model:current-page="pageNo"
              :page-size="PAGE_SIZE"
              :total="filteredGoals.length"
              layout="total, prev, pager, next"
              background
            />
          </div>
        </template>
      </div>

      <!-- 目标表单 -->
      <div ref="formCardRef" class="app-card form-card animate-up" style="animation-delay: 100ms">
        <header class="section-head">
          <div>
            <h3>{{ editingId ? '编辑运动目标' : '新建运动目标' }}</h3>
            <span>{{ editingId ? '修改后点击「保存修改」' : '选好类型与周期，定个小目标' }}</span>
          </div>
          <el-tag v-if="editingId" type="warning" effect="light" round>编辑中</el-tag>
        </header>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="goal-form"
          @submit.prevent
        >
          <el-form-item label="目标类型" prop="goalType">
            <el-select v-model="form.goalType" placeholder="请选择目标类型" style="width: 100%">
              <el-option
                v-for="type in GOAL_TYPES"
                :key="type.value"
                :label="type.label"
                :value="type.value"
              >
                <span class="option-label">{{ type.label }}</span>
                <span class="option-hint">单位：{{ type.unit }}</span>
              </el-option>
            </el-select>
          </el-form-item>

          <el-form-item :label="`目标值（${unitOf(form.goalType)}）`" prop="targetValue">
            <el-input-number
              v-model="form.targetValue"
              :min="1"
              :max="100000"
              :step="typeStep"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="目标周期" prop="period">
            <el-date-picker
              v-model="form.period"
              type="daterange"
              value-format="YYYY-MM-DD"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              unlink-panels
              style="width: 100%"
            />
          </el-form-item>

          <p class="form-tip">
            <el-icon><InfoFilled /></el-icon>
            完成度 = 周期内的运动{{ typeMetricName }}，由系统自动统计
          </p>

          <div class="form-actions">
            <el-button
              type="primary"
              size="large"
              :loading="submitting"
              class="submit-btn"
              @click="submit"
            >
              <el-icon><Check /></el-icon>
              {{ editingId ? '保存修改' : '创建目标' }}
            </el-button>
            <el-button v-if="editingId" size="large" @click="resetForm">取消编辑</el-button>
            <el-button v-else size="large" text @click="resetForm">
              <el-icon><RefreshLeft /></el-icon>
              重置
            </el-button>
          </div>
        </el-form>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { createGoal, deleteGoal, listGoals, refreshGoal, updateGoal } from '@/api/sportGoal'

/* -------------------- 常量 -------------------- */
/** 与后端 SportGoalServiceImpl 中的 goalType 取值保持一致 */
const GOAL_TYPES = [
  { value: '次数', label: '运动次数', unit: '次', metricName: '次数', step: 1 },
  { value: '时长MIN', label: '运动时长', unit: '分钟', metricName: '总时长', step: 30 },
  { value: '热量KCAL', label: '消耗热量', unit: 'kcal', metricName: '总消耗', step: 100 },
]

/** 环形进度半径 52 对应的周长 */
const CIRCUMFERENCE = Math.round(2 * Math.PI * 52 * 100) / 100

/** 每页最多展示 3 个目标，超出后翻页 */
const PAGE_SIZE = 3

/** 状态筛选项：all 为「目标总数」，其余对应库里的状态值 */
const STATUS_FILTERS = {
  ongoing: '进行中',
  done: '已完成',
  expired: '已过期',
}

/* -------------------- 目标列表 -------------------- */
const goals = ref([])
const loading = ref(true)
const refreshingId = ref(null)
/** 当前选中的概览卡片（默认全部） */
const activeFilter = ref('all')
const pageNo = ref(1)

const overviewCards = computed(() => {
  const ongoing = goals.value.filter((item) => item.status === '进行中').length
  const done = goals.value.filter((item) => item.status === '已完成').length
  const expired = goals.value.filter((item) => item.status === '已过期').length
  return [
    { key: 'all', label: '目标总数', value: goals.value.length, unit: '个', icon: 'Aim', color: 'var(--brand-primary)', soft: 'var(--brand-primary-soft)' },
    { key: 'ongoing', label: '进行中', value: ongoing, unit: '个', icon: 'Loading', color: 'var(--accent-blue)', soft: 'var(--accent-blue-soft)' },
    { key: 'done', label: '已完成', value: done, unit: '个', icon: 'CircleCheck', color: 'var(--accent-green-deep)', soft: 'var(--accent-green-soft)' },
    { key: 'expired', label: '已过期', value: expired, unit: '个', icon: 'WarningFilled', color: 'var(--accent-orange)', soft: 'var(--accent-orange-soft)' },
  ]
})

/** 按当前选中的卡片过滤目标 */
const filteredGoals = computed(() => {
  if (activeFilter.value === 'all') return goals.value
  const status = STATUS_FILTERS[activeFilter.value]
  return goals.value.filter((item) => item.status === status)
})

/** 当前页要展示的目标（每页 3 个） */
const pagedGoals = computed(() => {
  const start = (pageNo.value - 1) * PAGE_SIZE
  return filteredGoals.value.slice(start, start + PAGE_SIZE)
})

const emptyText = computed(() =>
  activeFilter.value === 'all'
    ? '还没有运动目标，在右侧创建第一个吧'
    : `暂无${STATUS_FILTERS[activeFilter.value]}的目标`,
)

/** 点击概览卡片切换筛选，并回到第一页 */
function selectFilter(key) {
  if (activeFilter.value === key) return
  activeFilter.value = key
  pageNo.value = 1
}

// 删除 / 编辑导致当前页超出范围时，自动回退到最后一页
watch(filteredGoals, (list) => {
  const maxPage = Math.max(1, Math.ceil(list.length / PAGE_SIZE))
  if (pageNo.value > maxPage) pageNo.value = maxPage
})

function typeMeta(goalType) {
  return GOAL_TYPES.find((item) => item.value === goalType) || GOAL_TYPES[0]
}

function typeLabel(goalType) {
  return typeMeta(goalType).label
}

function unitOf(goalType) {
  return typeMeta(goalType).unit
}

/** 数值去掉多余小数位 */
function fmtNum(value) {
  const num = Number(value || 0)
  if (Number.isInteger(num)) return String(num)
  return String(Math.round(num * 100) / 100)
}

function percentOf(goal) {
  const target = Number(goal.targetValue || 0)
  if (target <= 0) return 0
  const ratio = Number(goal.achievedValue || 0) / target
  return Math.round(Math.min(ratio, 1) * 100)
}

function ringOffset(goal) {
  return Math.round(CIRCUMFERENCE * (1 - percentOf(goal) / 100) * 100) / 100
}

function statusKey(status) {
  if (status === '已完成') return 'done'
  if (status === '已过期') return 'expired'
  return 'ongoing'
}

function statusTagType(status) {
  if (status === '已完成') return 'success'
  if (status === '已过期') return 'warning'
  return 'primary'
}

/** 不同状态使用不同的渐变，已完成走绿、已过期走橙 */
function ringColors(goal) {
  if (goal.status === '已完成') return ['#00E5A0', '#00C48C']
  if (goal.status === '已过期') return ['#FF7A45', '#FFB08A']
  return ['#1677FF', '#00E5A0']
}

/* -------------------- 表单 -------------------- */
const formRef = ref(null)
const formCardRef = ref(null)
const editingId = ref(null)
const submitting = ref(false)

const form = reactive({
  goalType: '次数',
  targetValue: 5,
  period: [todayStr(), shiftDays(6)],
})

const rules = {
  goalType: [{ required: true, message: '请选择目标类型', trigger: 'change' }],
  targetValue: [{ required: true, message: '请输入目标值', trigger: 'blur' }],
  period: [{ required: true, message: '请选择目标周期', trigger: 'change' }],
}

const typeStep = computed(() => typeMeta(form.goalType).step)

const typeMetricName = computed(() => typeMeta(form.goalType).metricName)

function pad(num) {
  return String(num).padStart(2, '0')
}

function formatDate(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function todayStr() {
  return formatDate(new Date())
}

function shiftDays(days, from = new Date()) {
  const date = new Date(from)
  date.setDate(date.getDate() + days)
  return formatDate(date)
}

function resetForm() {
  editingId.value = null
  form.goalType = '次数'
  form.targetValue = 5
  form.period = [todayStr(), shiftDays(6)]
  formRef.value?.clearValidate()
}

function startEdit(goal) {
  editingId.value = goal.id
  form.goalType = goal.goalType
  form.targetValue = Number(goal.targetValue) || 1
  form.period = [goal.periodStart, goal.periodEnd]
  formRef.value?.clearValidate()
  formCardRef.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const payload = {
    goalType: form.goalType,
    targetValue: form.targetValue,
    periodStart: form.period[0],
    periodEnd: form.period[1],
  }

  submitting.value = true
  try {
    if (editingId.value) {
      await updateGoal({ ...payload, id: editingId.value })
      ElMessage.success('修改成功')
    } else {
      await createGoal(payload)
      ElMessage.success('目标创建成功')
    }
    resetForm()
    await loadGoals()
  } catch {
    // 拦截器已提示错误
  } finally {
    submitting.value = false
  }
}

/* -------------------- 列表操作 -------------------- */
async function loadGoals() {
  loading.value = true
  try {
    const data = await listGoals()
    goals.value = data || []
  } catch {
    goals.value = []
  } finally {
    loading.value = false
  }
}

async function refresh(goal) {
  refreshingId.value = goal.id
  try {
    await refreshGoal(goal.id)
    ElMessage.success('完成度已刷新')
    await loadGoals()
  } catch {
    // 拦截器已提示错误
  } finally {
    refreshingId.value = null
  }
}

async function remove(goal) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${typeLabel(goal.goalType)}目标 · ${fmtNum(goal.targetValue)} ${unitOf(goal.goalType)}」吗？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }

  try {
    await deleteGoal(goal.id)
    ElMessage.success('已删除')
    if (editingId.value === goal.id) resetForm()
    await loadGoals()
  } catch {
    // 拦截器已提示错误
  }
}

onMounted(loadGoals)
</script>

<style lang="scss" scoped>
.sport-goal {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.header-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 36px;
  padding: 0 16px;
  font-size: 13px;
  color: var(--text-secondary);
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-full);
  box-shadow: var(--shadow-xs);

  .dot {
    background: var(--accent-green);
    box-shadow: 0 0 0 4px rgba(0, 229, 160, 0.16);
  }

  strong {
    color: var(--brand-primary);
    font-size: 15px;
  }
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;

  h3 {
    font-size: 16px;
    font-weight: 700;
    color: var(--text-primary);
  }

  span {
    display: block;
    margin-top: 2px;
    font-size: 12px;
    color: var(--text-secondary);
  }
}

/* ==========================================================================
   概览
   ========================================================================== */
.overview-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.overview-card {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
  padding: 18px;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: transform var(--transition-base), border-color var(--transition-base),
    box-shadow var(--transition-base), background-color var(--transition-base);

  &:hover {
    transform: translateY(-2px);
    border-color: var(--brand-primary-border);
    box-shadow: var(--shadow-sm);
  }

  /* 当前选中的卡片：描边高亮，明确它正在筛选下方列表 */
  &.is-active {
    border-color: var(--brand-primary);
    background: var(--brand-gradient-soft);
    box-shadow: var(--shadow-primary);
  }
}

.overview-icon {
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  font-size: 21px;
  border-radius: var(--radius-md);
}

.overview-label {
  font-size: 13px;
  color: var(--text-secondary);
}

.overview-value {
  margin-top: 2px;
  font-size: 24px;
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: -0.02em;
}

.overview-unit {
  margin-left: 4px;
  font-size: 12px;
  font-weight: 500;
  color: var(--text-secondary);
}

/* ==========================================================================
   目标区
   ========================================================================== */
.goal-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

.goal-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
}

.empty-card {
  padding: 40px 22px;
}

.goal-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

/* 目标卡顶层已用状态色 3px 边条，屏蔽全局品牌顶条，避免双线 */
.goal-card::before {
  display: none;
}

.goal-card {
  --goal-accent: #0ea5e9;
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  column-gap: 14px;
  row-gap: 12px;
  padding: 18px 16px 16px;
  overflow: hidden;
  border-top: 3px solid var(--goal-accent);
  background: linear-gradient(160deg, rgba(14, 165, 233, 0.1) 0%, rgba(216, 230, 243, 0.96) 58%);

  /* 状态独立的强调色 */
  &.is-done {
    --goal-accent: #10b981;
    background: linear-gradient(160deg, rgba(16, 185, 129, 0.12) 0%, rgba(216, 230, 243, 0.96) 58%);
  }

  &.is-expired {
    --goal-accent: #f97316;
    background: linear-gradient(160deg, rgba(249, 115, 22, 0.12) 0%, rgba(216, 230, 243, 0.96) 58%);
  }

  &.is-editing {
    border-color: var(--accent-orange);
  }
}

/* ---------- 环形进度 ---------- */
.ring {
  position: relative;
  flex: 0 0 auto;
  width: 100px;
  height: 100px;

  /* 外圈旋转光效 */
  &::before {
    content: '';
    position: absolute;
    inset: 4px;
    border-radius: 50%;
    background: conic-gradient(
      from 0deg,
      transparent 0deg 220deg,
      rgba(14, 165, 233, 0.55) 300deg,
      rgba(16, 185, 129, 0.9) 350deg,
      transparent 360deg
    );
    -webkit-mask: radial-gradient(farthest-side, transparent calc(100% - 9px), #000 calc(100% - 8px));
    mask: radial-gradient(farthest-side, transparent calc(100% - 9px), #000 calc(100% - 8px));
    opacity: 0.75;
    animation: goal-ring-spin 6s linear infinite;
    pointer-events: none;
  }
}

@keyframes goal-ring-spin {
  to {
    transform: rotate(360deg);
  }
}

.ring-svg {
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}

.ring-track {
  fill: none;
  stroke: rgba(14, 165, 233, 0.14);
  stroke-width: 9;
}

.ring-bar {
  fill: none;
  stroke-width: 11;
  stroke-linecap: round;
  transition: stroke-dashoffset 0.9s var(--ease-out);
  filter: drop-shadow(0 0 6px rgba(14, 165, 233, 0.35));
}

.ring-center {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  pointer-events: none;

  strong {
    font-size: 30px;
    font-weight: 900;
    line-height: 1;
    letter-spacing: -0.03em;
    color: var(--text-primary);

    i {
      font-size: 12px;
      font-style: normal;
      font-weight: 600;
      color: var(--text-secondary);
    }
  }

  span {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

/* ---------- 目标信息 ---------- */
.goal-body {
  /* 独占一行：卡片窄时数字与日期不再被挤成竖排 */
  flex: 1 1 100%;
  min-width: 0;
}

.goal-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px 8px;

  strong {
    font-size: 15px;
    font-weight: 700;
    color: var(--text-primary);
    white-space: nowrap;
  }
}

.goal-progress-text {
  margin-top: 8px;
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 4px;
  font-variant-numeric: tabular-nums;

  .now {
    font-size: 22px;
    font-weight: 700;
    color: var(--brand-primary);
  }

  .slash {
    font-size: 14px;
    color: var(--text-placeholder);
  }

  .target {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-regular);
  }

  .unit {
    margin-left: 2px;
    font-size: 12px;
    color: var(--text-secondary);
  }
}

/* ---------- 细进度条 ---------- */
.goal-bar {
  position: relative;
  height: 6px;
  margin-top: 10px;
  border-radius: var(--radius-full);
  background: rgba(16, 32, 56, 0.09);
  overflow: hidden;

  > span {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: linear-gradient(90deg, #1677ff, #00e5a0);
    transition: width 0.9s var(--ease-out);
  }

  /* 与环形进度保持同一套状态配色 */
  &.is-done > span {
    background: linear-gradient(90deg, #00e5a0, #00c48c);
  }

  &.is-expired > span {
    background: linear-gradient(90deg, #ff7a45, #ffb08a);
  }
}

.goal-period {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 2px 5px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-secondary);
  word-break: keep-all;

  .el-icon {
    font-size: 13px;
  }
}

.goal-sep {
  width: 1px;
  height: 10px;
  background: var(--border-color);
}

.goal-actions {
  /* 浮到卡片右上角，把横向空间全部让给目标数值 */
  position: absolute;
  top: 12px;
  right: 12px;
  flex: 0 0 auto;
  display: flex;
  flex-direction: row;
  gap: 0;
  opacity: 0.45;
  transition: opacity var(--transition-base);

  .danger-btn:hover {
    color: var(--el-color-danger);
  }
}

.goal-card:hover .goal-actions {
  opacity: 1;
}

/* ---------- 状态配色 ---------- */
.goal-card.is-done .goal-progress-text .now {
  color: var(--accent-green-deep);
}

.goal-card.is-expired .goal-progress-text .now {
  color: var(--accent-orange);
}

.goal-card.is-expired .goal-title strong {
  color: var(--text-regular);
}

/* ==========================================================================
   表单
   ========================================================================== */
.form-card {
  position: sticky;
  top: 20px;
}

.goal-form {
  :deep(.el-form-item__label) {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-regular);
    padding-bottom: 4px;
  }

  :deep(.el-form-item) {
    margin-bottom: 24px;
  }
}

.option-label {
  font-weight: 500;
}

.option-hint {
  margin-left: 10px;
  font-size: 12px;
  color: var(--text-secondary);
}

.form-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: -4px 0 18px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-secondary);
  background: var(--brand-gradient-soft);
  border-radius: var(--radius-sm);

  .el-icon {
    flex: 0 0 auto;
    font-size: 14px;
    color: var(--brand-primary);
  }
}

.form-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.submit-btn {
  flex: 1;
  height: 44px;
  font-size: 15px;
  font-weight: 600;
  border: none;
  border-radius: var(--radius-md);
  background: var(--brand-gradient);
  box-shadow: var(--shadow-primary);
  transition: transform var(--transition-fast), box-shadow var(--transition-fast);

  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 14px 30px rgba(22, 119, 255, 0.36);
  }

  &:active {
    transform: translateY(0);
  }
}

/* ==========================================================================
   响应式
   ========================================================================== */
@media (max-width: 1400px) {
  .goal-list {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 1200px) {
  .overview-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .goal-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-card {
    position: static;
  }
}

@media (max-width: 768px) {
  .overview-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .goal-card {
    flex-wrap: wrap;
  }

  .goal-actions {
    flex-direction: row;
    width: 100%;
    justify-content: flex-end;
    padding-top: 10px;
    border-top: 1px dashed var(--border-color);
  }
}
</style>