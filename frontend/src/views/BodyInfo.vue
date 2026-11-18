<template>
  <div class="body-info">
    <!-- ==================== 页面标题 ==================== -->
    <header class="page-header flex-between">
      <div>
        <h2 class="page-title">身体数据</h2>
        <p class="page-subtitle">记录身高体重，追踪 BMI 变化 · 数据由系统自动计算</p>
      </div>
      <div class="header-badge">
        <span class="dot" />
        共 <strong>{{ records.length }}</strong> 条记录
      </div>
    </header>

    <!-- ==================== 最新数据（顶部大宽卡） ==================== -->
    <section class="app-card app-card--hover latest-card animate-up">
      <el-skeleton v-if="loading" :rows="5" animated />

        <template v-else-if="latest">
          <header class="section-head">
            <div>
              <h3>最新身体数据</h3>
              <span>记录于 {{ latest.recordDate }}{{ dateTag(latest.recordDate) }}</span>
            </div>
            <span class="bmi-tag" :style="bmiStyle(latest)">
              {{ latest.bmiCategory || '—' }}
            </span>
          </header>

          <div class="bmi-main">
            <div class="bmi-number" :style="bmiStyle(latest)">
              <strong>{{ fmtNum(latest.bmi) }}</strong>
              <span>BMI</span>
            </div>

            <div class="bmi-metrics">
              <div class="bmi-metric">
                <span class="bmi-metric-label">身高</span>
                <span class="bmi-metric-value">
                  {{ fmtNum(latest.height) }}<i>cm</i>
                </span>
              </div>
              <div class="bmi-metric">
                <span class="bmi-metric-label">体重</span>
                <span class="bmi-metric-value">
                  {{ fmtNum(latest.weight) }}<i>kg</i>
                </span>
              </div>
              <div v-if="weightDelta" class="bmi-metric">
                <span class="bmi-metric-label">较上次</span>
                <span
                  class="bmi-metric-value bmi-metric-value--delta"
                  :class="weightDelta.trend"
                >
                  {{ weightDelta.text }}<i>kg</i>
                </span>
              </div>
            </div>
          </div>

          <!-- BMI 分类标尺 -->
          <div class="scale">
            <div class="scale-track">
              <div class="scale-bar">
                <div
                  v-for="seg in BMI_SEGMENTS"
                  :key="seg.label"
                  class="scale-seg"
                  :style="segStyle(seg)"
                />
              </div>
              <div class="scale-marker" :style="{ left: markerLeft(latest.bmi) }">
                <i />
              </div>
            </div>
            <div class="scale-legend">
              <span v-for="seg in BMI_SEGMENTS" :key="seg.label">
                <i :style="{ background: seg.color }" />
                {{ seg.label }}
                {{ fmtNum(seg.from) }}~{{ seg.to === 99 ? '以上' : fmtNum(seg.to) }}
              </span>
            </div>
          </div>
        </template>

        <el-empty v-else description="还没有身体数据，在下方记录一次吧" :image-size="100" />
    </section>

    <!-- ==================== 趋势图 + 悬浮侧边表单 ==================== -->
    <section class="body-layout">
      <!-- 记录表单（悬浮侧边卡） -->
      <aside ref="formCardRef" class="app-card form-card animate-up" style="animation-delay: 80ms">
        <header class="section-head">
          <div>
            <h3>{{ editingId ? '编辑身体数据' : '记录身体数据' }}</h3>
            <span>{{ editingId ? '修改后点击「保存修改」' : '填入身高体重，BMI 自动算出' }}</span>
          </div>
          <el-tag v-if="editingId" type="warning" effect="light" round>编辑中</el-tag>
        </header>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="body-form"
          @submit.prevent
        >
          <div class="form-row">
            <el-form-item label="身高（cm）" prop="height">
              <el-input-number
                v-model="form.height"
                :min="50"
                :max="250"
                :step="0.5"
                :precision="1"
                controls-position="right"
                placeholder="如 175.0"
                style="width: 100%"
              />
            </el-form-item>

            <el-form-item label="体重（kg）" prop="weight">
              <el-input-number
                v-model="form.weight"
                :min="10"
                :max="300"
                :step="0.1"
                :precision="1"
                controls-position="right"
                placeholder="如 65.0"
                style="width: 100%"
              />
            </el-form-item>
          </div>

          <el-form-item label="记录日期" prop="recordDate">
            <el-date-picker
              v-model="form.recordDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              :disabled-date="disabledFuture"
              style="width: 100%"
            />
          </el-form-item>

          <!-- BMI 实时预览 -->
          <div class="bmi-preview" :style="previewBmi ? bmiStyle({ bmiCategory: previewCategory }) : {}">
            <el-icon><DataLine /></el-icon>
            <template v-if="previewBmi">
              实时 BMI 预览：<strong>{{ previewBmi }}</strong>
              <em>{{ previewCategory }}</em>
            </template>
            <template v-else>填入身高与体重后，这里会实时显示 BMI</template>
          </div>

          <el-form-item label="备注">
            <el-input
              v-model="form.note"
              type="textarea"
              :rows="2"
              maxlength="120"
              show-word-limit
              resize="none"
              placeholder="例如：晨起空腹测量"
            />
          </el-form-item>

          <div class="form-actions">
            <el-button
              type="primary"
              size="large"
              :loading="submitting"
              class="submit-btn"
              @click="submit"
            >
              <el-icon><Check /></el-icon>
              {{ editingId ? '保存修改' : '保存记录' }}
            </el-button>
            <el-button v-if="editingId" size="large" @click="resetForm">取消编辑</el-button>
            <el-button v-else size="large" text @click="resetForm">
              <el-icon><RefreshLeft /></el-icon>
              重置
            </el-button>
          </div>
        </el-form>
      </aside>

      <!-- ==================== 趋势图 ==================== -->
      <div class="app-card chart-card animate-up" style="animation-delay: 150ms">
      <header class="section-head">
        <div>
          <h3>体重与 BMI 趋势</h3>
          <span>按记录日期从早到晚排列</span>
        </div>
      </header>

      <el-skeleton v-if="loading" :rows="5" animated />
      <BaseChart v-else-if="trendList.length >= 2" :option="trendOption" height="300px" />
      <el-empty
        v-else
        description="至少记录两次才能画出趋势曲线"
        :image-size="84"
      />
      </div>
    </section>

    <!-- ==================== 历史记录 ==================== -->
    <section class="app-card history-card animate-up" style="animation-delay: 210ms">
      <header class="section-head">
        <div>
          <h3>历史记录</h3>
          <span>按记录日期倒序展示</span>
        </div>
      </header>

      <el-skeleton v-if="loading" :rows="4" animated />

      <el-empty v-else-if="!records.length" description="还没有身体数据" :image-size="88" />

      <ul v-else class="record-list">
        <li
          v-for="(row, index) in records"
          :key="row.id"
          class="record-item"
          :class="{ 'is-editing': row.id === editingId }"
          :style="{ animationDelay: `${index * 40}ms` }"
        >
          <div class="record-date">
            <strong>{{ row.recordDate }}</strong>
            <span v-if="dateTag(row.recordDate)">{{ dateTag(row.recordDate) }}</span>
          </div>

          <div class="record-metrics">
            <div class="metric">
              <span class="metric-value">{{ fmtNum(row.height) }}</span>
              <span class="metric-unit">cm</span>
            </div>
            <div class="metric">
              <span class="metric-value">{{ fmtNum(row.weight) }}</span>
              <span class="metric-unit">kg</span>
            </div>
            <div class="metric">
              <span class="metric-value">{{ fmtNum(row.bmi) }}</span>
              <span class="metric-unit">BMI</span>
            </div>
          </div>

          <el-tag :type="tagType(row.bmiCategory)" effect="light" size="small" round>
            {{ row.bmiCategory || '—' }}
          </el-tag>

          <p class="record-note">{{ row.note || '—' }}</p>

          <div class="record-actions">
            <el-button text circle title="编辑" @click="startEdit(row)">
              <el-icon><EditPen /></el-icon>
            </el-button>
            <el-button text circle title="删除" class="danger-btn" @click="remove(row)">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </li>
      </ul>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  addBodyInfo,
  deleteBodyInfo,
  listBodyInfo,
  updateBodyInfo,
} from '@/api/bodyInfo'
import BaseChart from '@/components/BaseChart.vue'

/* -------------------- BMI 相关常量 -------------------- */
/** 标尺显示区间：15 ~ 33，超出部分吸附在两端 */
const SCALE_MIN = 15
const SCALE_MAX = 33

/** 与后端 BodyInfoServiceImpl#categoryOf 的中国成人标准保持一致 */
const BMI_SEGMENTS = [
  { label: '偏瘦', from: 15, to: 18.5, color: '#22D3EE' },
  { label: '正常', from: 18.5, to: 24, color: '#00E5A0' },
  { label: '超重', from: 24, to: 28, color: '#FF7A45' },
  { label: '肥胖', from: 28, to: 99, color: '#F5222D' },
]

/** 分类 -> 主色 */
const CATEGORY_COLORS = {
  偏瘦: '#22D3EE',
  正常: '#00C48C',
  超重: '#FF7A45',
  肥胖: '#F5222D',
}

/** 分类 -> el-tag type */
const CATEGORY_TAG_TYPES = {
  偏瘦: 'info',
  正常: 'success',
  超重: 'warning',
  肥胖: 'danger',
}

/* -------------------- 列表 -------------------- */
const records = ref([])
const loading = ref(true)

const latest = computed(() => records.value[0] || null)

/** 与上一条记录对比的体重变化 */
const weightDelta = computed(() => {
  if (records.value.length < 2) return null
  const current = Number(records.value[0].weight)
  const previous = Number(records.value[1].weight)
  if (!Number.isFinite(current) || !Number.isFinite(previous)) return null
  const diff = Math.round((current - previous) * 10) / 10
  if (diff === 0) return { trend: 'flat', text: '持平' }
  return {
    trend: diff > 0 ? 'up' : 'down',
    text: `${diff > 0 ? '+' : '−'}${Math.abs(diff)}`,
  }
})

/** 趋势图用升序数据 */
const trendList = computed(() => [...records.value].reverse())

function fmtNum(value) {
  if (value === null || value === undefined || value === '') return '—'
  const num = Number(value)
  if (!Number.isFinite(num)) return '—'
  if (Number.isInteger(num)) return String(num)
  return String(Math.round(num * 100) / 100)
}

function tagType(category) {
  return CATEGORY_TAG_TYPES[category] || 'info'
}

function bmiStyle(record) {
  const color = CATEGORY_COLORS[record?.bmiCategory] || 'var(--text-regular)'
  return { '--bmi-color': color }
}

/** 标尺分段：把 from~to 映射成 left / width 百分比 */
function segStyle(seg) {
  const span = SCALE_MAX - SCALE_MIN
  const from = Math.max(seg.from, SCALE_MIN)
  const to = Math.min(seg.to, SCALE_MAX)
  return {
    left: `${((from - SCALE_MIN) / span) * 100}%`,
    width: `${((to - from) / span) * 100}%`,
    background: seg.color,
  }
}

function markerLeft(bmi) {
  const value = Number(bmi)
  if (!Number.isFinite(value)) return '50%'
  const ratio = Math.min(Math.max((value - SCALE_MIN) / (SCALE_MAX - SCALE_MIN), 0), 1)
  return `${ratio * 100}%`
}

/* -------------------- 日期工具 -------------------- */
function pad(num) {
  return String(num).padStart(2, '0')
}

function todayStr() {
  const now = new Date()
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function disabledFuture(time) {
  return time.getTime() > Date.now()
}

/** 相对日期标签 */
function dateTag(dateStr) {
  if (!dateStr) return ''
  const [y, m, d] = dateStr.split('-').map(Number)
  const target = new Date(y, m - 1, d)
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const diff = Math.round((today - target) / 86400000)
  if (diff === 0) return '（今天）'
  if (diff === 1) return '（昨天）'
  if (diff > 1 && diff <= 7) return `（${diff} 天前）`
  return ''
}

/* -------------------- 表单 -------------------- */
const formRef = ref(null)
const formCardRef = ref(null)
const editingId = ref(null)
const submitting = ref(false)

const form = reactive({
  height: null,
  weight: null,
  recordDate: todayStr(),
  note: '',
})

const rules = {
  height: [{ required: true, message: '请输入身高', trigger: 'blur' }],
  weight: [{ required: true, message: '请输入体重', trigger: 'blur' }],
  recordDate: [{ required: true, message: '请选择记录日期', trigger: 'change' }],
}

/** 前端实时预览，公式与后端一致：体重 / 身高(m)²，保留 1 位小数 */
const previewBmi = computed(() => {
  const height = Number(form.height)
  const weight = Number(form.weight)
  if (!height || !weight || height <= 0) return null
  const heightM = height / 100
  return (weight / (heightM * heightM)).toFixed(1)
})

function categoryOf(bmi) {
  const value = Number(bmi)
  if (!Number.isFinite(value)) return ''
  if (value < 18.5) return '偏瘦'
  if (value < 24) return '正常'
  if (value < 28) return '超重'
  return '肥胖'
}

const previewCategory = computed(() => categoryOf(previewBmi.value))

function resetForm() {
  editingId.value = null
  // 身高相对稳定，沿用上一条记录；体重留空强制重新测量
  form.height = latest.value?.height != null ? Number(latest.value.height) : null
  form.weight = null
  form.recordDate = todayStr()
  form.note = ''
  formRef.value?.clearValidate()
}

function startEdit(row) {
  editingId.value = row.id
  form.height = Number(row.height) || null
  form.weight = Number(row.weight) || null
  form.recordDate = row.recordDate
  form.note = row.note || ''
  formRef.value?.clearValidate()
  formCardRef.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const payload = {
    height: form.height,
    weight: form.weight,
    recordDate: form.recordDate,
    // 传空串而非 null，保证「清空备注」也能落库
    note: form.note ?? '',
  }

  submitting.value = true
  try {
    if (editingId.value) {
      await updateBodyInfo({ ...payload, id: editingId.value })
      ElMessage.success('修改成功')
    } else {
      await addBodyInfo(payload)
      ElMessage.success('记录成功')
    }
    resetForm()
    await loadRecords()
  } catch {
    // 拦截器已提示错误
  } finally {
    submitting.value = false
  }
}

/* -------------------- 列表操作 -------------------- */
async function loadRecords() {
  loading.value = true
  try {
    const data = await listBodyInfo()
    records.value = data || []
  } catch {
    records.value = []
  } finally {
    loading.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除 ${row.recordDate} 的身体数据吗？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }

  try {
    await deleteBodyInfo(row.id)
    ElMessage.success('已删除')
    if (editingId.value === row.id) resetForm()
    await loadRecords()
  } catch {
    // 拦截器已提示错误
  }
}

/* -------------------- 趋势图 -------------------- */
const trendOption = computed(() => {
  const dates = trendList.value.map((item) => item.recordDate)
  const weights = trendList.value.map((item) =>
    item.weight == null ? null : Number(item.weight),
  )
  const bmis = trendList.value.map((item) => (item.bmi == null ? null : Number(item.bmi)))

  return {
    // ECharts 6 起 containLabel 已废弃，等价写法见官方说明
    grid: {
      left: 4,
      right: 4,
      top: 44,
      bottom: 0,
      outerBoundsMode: 'same',
      outerBoundsContain: 'axisLabel',
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255,255,255,0.96)',
      borderColor: '#e9eef7',
      borderWidth: 1,
      padding: [10, 14],
      textStyle: { color: '#1d2129', fontSize: 12 },
      extraCssText: 'border-radius:12px;box-shadow:0 8px 24px rgba(16,42,84,0.12);',
      axisPointer: { type: 'line', lineStyle: { color: 'rgba(22,119,255,0.28)', width: 2 } },
    },
    legend: {
      right: 0,
      top: 0,
      itemWidth: 10,
      itemHeight: 10,
      icon: 'roundRect',
      textStyle: { color: '#4e5969', fontSize: 12 },
    },
    xAxis: {
      type: 'category',
      data: dates,
      boundaryGap: false,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#e9eef7' } },
      axisLabel: { color: '#86909c', fontSize: 12 },
    },
    yAxis: [
      {
        type: 'value',
        name: 'kg',
        scale: true,
        nameTextStyle: { color: '#c9cdd4', fontSize: 11 },
        splitLine: { lineStyle: { color: '#f2f5fb' } },
        axisLabel: { color: '#86909c', fontSize: 12 },
      },
      {
        type: 'value',
        name: 'BMI',
        scale: true,
        nameTextStyle: { color: '#c9cdd4', fontSize: 11 },
        splitLine: { show: false },
        axisLabel: { color: '#86909c', fontSize: 12 },
      },
    ],
    series: [
      {
        name: '体重',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        data: weights,
        lineStyle: { width: 3, color: '#0EA5E9' },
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
        name: 'BMI',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbol: 'circle',
        symbolSize: 7,
        data: bmis,
        lineStyle: { width: 3, color: '#10B981' },
        itemStyle: { color: '#10B981', borderColor: '#fff', borderWidth: 2 },
      },
    ],
  }
})

onMounted(async () => {
  await loadRecords()
  resetForm()
})
</script>

<style lang="scss" scoped>
.body-info {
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
   最新数据（顶部大宽卡） + 趋势 / 侧边表单
   ========================================================================== */
.latest-card {
  width: 100%;
  border-radius: 16px;
  background: var(--bg-card);
  border: 1px solid var(--stroke-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
}

/* 趋势图在左，表单悬浮在右 */
.body-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(0, 1fr);
  gap: 16px;
  align-items: stretch;
}

.bmi-tag {
  flex: 0 0 auto;
  padding: 5px 14px;
  font-size: 13px;
  font-weight: 700;
  color: var(--bmi-color);
  background: color-mix(in srgb, var(--bmi-color) 12%, transparent);
  border-radius: var(--radius-full);
}

.bmi-main {
  display: flex;
  align-items: center;
  gap: 28px;
  flex-wrap: wrap;
}

.bmi-number {
  display: flex;
  flex-direction: column;
  gap: 2px;

  strong {
    font-size: 72px;
    font-weight: 900;
    line-height: 1;
    letter-spacing: -0.04em;
    /* 特大号渐变数字：绿 → 蓝 */
    background: linear-gradient(135deg, #10b981 0%, #0ea5e9 100%);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
    -webkit-text-fill-color: transparent;
    font-variant-numeric: tabular-nums;
  }

  span {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.12em;
    color: var(--text-secondary);
  }
}

.bmi-metrics {
  display: flex;
  gap: 28px;
  flex-wrap: wrap;
}

.bmi-metric {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.bmi-metric-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.bmi-metric-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;

  i {
    margin-left: 3px;
    font-size: 12px;
    font-style: normal;
    font-weight: 500;
    color: var(--text-secondary);
  }

  &--delta.up {
    color: var(--accent-orange);
  }

  &--delta.down {
    color: var(--accent-green-deep);
  }

  &--delta.flat {
    font-size: 16px;
    color: var(--text-regular);
  }
}

/* ---------- BMI 标尺 ---------- */
.scale {
  margin-top: 26px;
}

.scale-track {
  position: relative;
  height: 12px;
}

/* 分段背景裁进圆角条内，指针单独浮在上层 */
.scale-bar {
  position: absolute;
  inset: 0;
  border-radius: var(--radius-full);
  overflow: hidden;
  /* 带光晕的渐变色带 */
  box-shadow: 0 0 18px rgba(16, 185, 129, 0.28), 0 0 6px rgba(14, 165, 233, 0.25);
}

.scale-seg {
  position: absolute;
  top: 0;
  height: 100%;
  opacity: 1;
}

.scale-marker {
  position: absolute;
  top: -6px;
  transform: translateX(-50%);
  transition: left 0.8s var(--ease-out);

  i {
    display: block;
    width: 4px;
    height: 24px;
    border-radius: var(--radius-full);
    background: var(--text-primary);
    box-shadow: 0 0 0 3px rgba(255, 255, 255, 0.9), 0 2px 12px rgba(14, 165, 233, 0.55);
  }
}

.scale-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  margin-top: 14px;

  span {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: var(--text-secondary);
    font-variant-numeric: tabular-nums;
  }

  i {
    width: 9px;
    height: 9px;
    border-radius: var(--radius-full);
  }
}

/* ---------- 表单（悬浮侧边卡） ---------- */
.form-card {
  order: 2;
  position: sticky;
  top: 20px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  border-radius: 16px;
  background: var(--bg-card);
  border: 1px solid var(--stroke-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
}

.chart-card {
  order: 1;
}

/* 精致标题：渐变小竖条 + 字重 */
.chart-card .section-head h3 {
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

.body-form {
  :deep(.el-form-item__label) {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-regular);
    padding-bottom: 4px;
  }

  :deep(.el-form-item) {
    margin-bottom: 24px;
  }

  /* 输入框：无边框浅色底，加高撑满卡片 */
  :deep(.el-input__wrapper),
  :deep(.el-textarea__inner),
  :deep(.el-date-editor .el-input__wrapper) {
    min-height: 44px;
    background: #d5e3f2;
    border: 1px solid #a5bbd1;
    box-shadow: inset 0 1px 2px rgba(15, 23, 42, 0.04);
  }

  :deep(.el-input__wrapper.is-focus),
  :deep(.el-textarea__inner:focus) {
    background: #e1ecf7;
    border-color: #0ea5e9;
    box-shadow: 0 0 0 3px rgba(14, 165, 233, 0.14);
  }
}

.form-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 14px;
}

.bmi-preview {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: -2px 0 16px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-secondary);
  background: color-mix(in srgb, var(--bmi-color, #1677ff) 8%, transparent);
  border-radius: var(--radius-sm);

  .el-icon {
    flex: 0 0 auto;
    font-size: 14px;
    color: var(--bmi-color, var(--brand-primary));
  }

  strong {
    font-size: 15px;
    color: var(--bmi-color, var(--brand-primary));
    font-variant-numeric: tabular-nums;
  }

  em {
    font-style: normal;
    font-weight: 600;
    color: var(--bmi-color, var(--brand-primary));
  }
}

.form-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.submit-btn {
  flex: 1;
  height: 46px;
  font-size: 15px;
  font-weight: 600;
  border: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #0ea5e9 0%, #10b981 100%);
  box-shadow: 0 8px 24px rgba(14, 165, 233, 0.42);
  transition: transform var(--transition-fast), box-shadow var(--transition-fast),
    filter var(--transition-fast);

  &:hover {
    transform: translateY(-2px) scale(1.02);
    filter: brightness(1.08);
    box-shadow: 0 12px 30px rgba(14, 165, 233, 0.55);
  }

  &:active {
    transform: translateY(0);
  }
}

/* ==========================================================================
   历史记录
   ========================================================================== */
.record-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.record-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 13px 16px;
  border-radius: var(--radius-md);
  background: var(--bg-card-sub);
  border: 1px solid var(--border-color-light);
  transition: transform var(--transition-base), box-shadow var(--transition-base),
    border-color var(--transition-base), background-color var(--transition-base);
  animation: fade-up 0.45s var(--ease-out) both;

  &:hover {
    transform: translateX(3px);
    background: var(--bg-card);
    border-color: var(--brand-primary-border);
    box-shadow: var(--shadow-sm);

    .record-actions {
      opacity: 1;
    }
  }

  &.is-editing {
    border-color: var(--accent-orange);
    background: var(--accent-orange-soft);
  }
}

.record-date {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  min-width: 126px;

  strong {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
    font-variant-numeric: tabular-nums;
  }

  span {
    font-size: 12px;
    color: var(--accent-green-deep);
  }
}

.record-metrics {
  flex: 0 0 auto;
  display: flex;
  gap: 22px;
}

.metric {
  display: flex;
  flex-direction: column;
  min-width: 46px;
}

.metric-value {
  font-size: 16px;
  font-weight: 700;
  line-height: 1.25;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}

.metric-unit {
  font-size: 12px;
  color: var(--text-secondary);
}

.record-note {
  flex: 1;
  min-width: 0;
  font-size: 12px;
  color: var(--text-secondary);
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.record-actions {
  flex: 0 0 auto;
  display: flex;
  gap: 2px;
  opacity: 0.45;
  transition: opacity var(--transition-base);

  .danger-btn:hover {
    color: var(--el-color-danger);
  }
}

/* ==========================================================================
   响应式
   ========================================================================== */
@media (max-width: 1200px) {
  .body-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-card {
    position: static;
  }
}

@media (max-width: 768px) {
  .form-row {
    grid-template-columns: minmax(0, 1fr);
  }

  .bmi-number strong {
    font-size: 48px;
  }

  .record-item {
    flex-wrap: wrap;
    gap: 10px;
  }

  .record-date {
    min-width: auto;
  }

  .record-note {
    order: 4;
    width: 100%;
    flex: none;
  }

  .record-actions {
    margin-left: auto;
  }
}
</style>