<template>
  <div class="sport-record">
    <!-- ==================== 页面标题 ==================== -->
    <header class="page-header flex-between">
      <div>
        <h2 class="page-title">运动打卡</h2>
        <p class="page-subtitle">选一个项目，记下这次运动 · 让每一次汗水都有迹可循</p>
      </div>
      <div class="header-badge">
        <span class="dot" />
        已累计 <strong>{{ total }}</strong> 条记录
      </div>
    </header>

    <!-- ==================== 打卡区 ==================== -->
    <section class="checkin-grid">
      <!-- 运动项目选择器 -->
      <div class="app-card picker-card animate-up">
        <header class="section-head">
          <div>
            <h3>选择运动项目</h3>
            <span>共 {{ categories.length }} 个项目，点击即可选中</span>
          </div>
          <span v-if="selectedCategory" class="section-extra">
            约 {{ selectedCategory.caloriePerHr }} kcal / 小时
          </span>
        </header>

        <el-skeleton v-if="categoryLoading" :rows="4" animated />

        <div v-else class="category-grid">
          <button
            v-for="(cat, index) in categories"
            :key="cat.id"
            type="button"
            class="category-item"
            :class="{ 'is-active': cat.id === form.categoryId }"
            :style="{ animationDelay: `${index * 40}ms` }"
            @click="selectCategory(cat)"
          >
            <span class="category-icon">
              <SportIcon :name="cat.icon" />
            </span>
            <strong class="category-name">{{ cat.name }}</strong>
            <span class="category-meta">单位：{{ cat.unit }}</span>
          </button>
        </div>

        <!-- 静态运动小贴士：填满左栏留白 -->
        <div v-if="!categoryLoading" class="picker-tip">
          <span class="tip-icon">
            <el-icon><MagicStick /></el-icon>
          </span>
          <div class="tip-body">
            <strong>今日小贴士</strong>
            <p>坚持比强度更重要，哪怕只动 15 分钟，也比躺着更接近目标。</p>
          </div>
        </div>
      </div>

      <!-- 快速打卡表单 -->
      <div ref="formCardRef" class="app-card form-card animate-up" style="animation-delay: 80ms">
        <header class="section-head">
          <div>
            <h3>{{ editingId ? '编辑运动记录' : '快速打卡' }}</h3>
            <span>{{ editingId ? '修改后点击「保存修改」' : '填写本次运动的明细' }}</span>
          </div>
          <el-tag v-if="editingId" type="warning" effect="light" round>编辑中</el-tag>
        </header>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="checkin-form"
          @submit.prevent
        >
          <div class="form-row">
            <el-form-item label="运动日期" prop="recordDate">
              <el-date-picker
                v-model="form.recordDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                :disabled-date="disabledFuture"
                style="width: 100%"
              />
            </el-form-item>

            <el-form-item label="运动时长（分钟）" prop="durationMin">
              <el-input-number
                v-model="form.durationMin"
                :min="1"
                :max="1440"
                :step="5"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </div>

          <div class="form-row">
            <el-form-item v-if="isDistanceUnit" label="运动距离（公里）">
              <el-input-number
                v-model="form.distanceKm"
                :min="0"
                :max="500"
                :step="0.5"
                :precision="2"
                controls-position="right"
                placeholder="可留空"
                style="width: 100%"
              />
            </el-form-item>

            <el-form-item label="消耗热量（kcal）">
              <el-input-number
                v-model="form.calories"
                :min="0"
                :max="5000"
                :step="10"
                controls-position="right"
                style="width: 100%"
                @change="onCaloriesChange"
              />
              <p class="field-tip">
                {{ caloriesTouched ? '已手动填写' : '按项目强度自动估算' }}
              </p>
            </el-form-item>
          </div>

          <el-form-item label="备注">
            <el-input
              v-model="form.note"
              type="textarea"
              :rows="2"
              maxlength="120"
              show-word-limit
              resize="none"
              placeholder="今天的状态如何？例如：配速 5'30''，感觉不错"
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
              {{ editingId ? '保存修改' : '完成打卡' }}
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

    <!-- ==================== 历史记录 ==================== -->
    <section class="app-card history-card animate-up" style="animation-delay: 160ms">
      <header class="section-head history-head">
        <div>
          <h3>历史记录</h3>
          <span>{{ rangeText }}</span>
        </div>
        <div class="history-filter">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            :disabled-date="disabledFuture"
            unlink-panels
            @change="handleFilterChange"
          />
          <el-button v-if="dateRange" text @click="clearFilter">
            <el-icon><Close /></el-icon>
            清空筛选
          </el-button>
        </div>
      </header>

      <el-skeleton v-if="loading" :rows="5" animated />

      <el-empty
        v-else-if="!records.length"
        :description="dateRange ? '该时间段内还没有运动记录' : '还没有运动记录，快去打卡吧'"
        :image-size="96"
      />

      <template v-else>
        <ul class="record-list">
          <li
            v-for="(row, index) in records"
            :key="row.id"
            class="record-item"
            :class="{ 'is-editing': row.id === editingId }"
            :style="{ animationDelay: `${index * 40}ms` }"
          >
            <span class="record-icon">
              <SportIcon :name="iconOf(row)" />
            </span>

            <div class="record-main">
              <div class="record-title">
                <strong>{{ row.sportName || '未命名项目' }}</strong>
                <el-tag
                  :type="intensity(row).type"
                  effect="light"
                  size="small"
                  round
                  class="tag-intensity"
                >
                  {{ intensity(row).label }}
                </el-tag>
                <span class="record-date-tag">{{ dateTag(row.recordDate) }}</span>
              </div>
              <p class="record-sub">
                <span class="record-date">{{ row.recordDate }}</span>
                <template v-if="row.note">
                  <i class="record-sep" />
                  <span class="record-note">{{ row.note }}</span>
                </template>
              </p>
            </div>

            <div class="record-metrics">
              <div class="metric">
                <span class="metric-value">{{ row.durationMin }}</span>
                <span class="metric-unit">分钟</span>
              </div>
              <div v-if="row.distanceKm" class="metric">
                <span class="metric-value">{{ Number(row.distanceKm).toFixed(2) }}</span>
                <span class="metric-unit">公里</span>
              </div>
              <div class="metric metric--calorie">
                <span class="metric-value">{{ Math.round(Number(row.calories) || 0) }}</span>
                <span class="metric-unit">kcal</span>
              </div>
            </div>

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

        <div class="pagination-wrap">
          <el-pagination
            v-model:current-page="pageNo"
            :page-size="pageSize"
            :total="total"
            layout="total, prev, pager, next"
            background
            @current-change="loadRecords"
          />
        </div>
      </template>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { listCategories } from '@/api/sportCategory'
import { addRecord, deleteRecord, pageRecords, updateRecord } from '@/api/sportRecord'
import SportIcon from '@/components/SportIcon.vue'

/* -------------------- 运动项目 -------------------- */
const categories = ref([])
const categoryLoading = ref(true)

const selectedCategory = computed(
  () => categories.value.find((item) => item.id === form.categoryId) || null,
)

/** 仅「公里」类项目需要填写距离 */
const isDistanceUnit = computed(() => selectedCategory.value?.unit === '公里')

const iconMap = computed(() => {
  const map = {}
  categories.value.forEach((item) => {
    map[item.id] = item.icon
  })
  return map
})

function iconOf(row) {
  return iconMap.value[row.categoryId] || 'other'
}

/* -------------------- 表单 -------------------- */
const formRef = ref(null)
const formCardRef = ref(null)
const editingId = ref(null)
const submitting = ref(false)
const caloriesTouched = ref(false)
/** 表单初始赋值期间为 true，用于让「项目/时长」监听区分程序赋值与用户改动 */
let syncingForm = false

const form = reactive({
  categoryId: null,
  recordDate: todayStr(),
  durationMin: 30,
  distanceKm: null,
  calories: null,
  note: '',
})

const rules = {
  recordDate: [{ required: true, message: '请选择运动日期', trigger: 'change' }],
  durationMin: [{ required: true, message: '请输入运动时长', trigger: 'blur' }],
}

function todayStr() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

/** 不允许选择未来日期 */
function disabledFuture(time) {
  return time.getTime() > Date.now()
}

/** 按项目强度（kcal/h）× 时长估算消耗 */
function autoCalories() {
  const rate = Number(selectedCategory.value?.caloriePerHr || 0)
  if (!rate || !form.durationMin) return null
  return Math.round((rate * form.durationMin) / 60)
}

function recalcCalories() {
  form.calories = autoCalories()
}

/** 手动改动热量时记为用户自定义；与自动估算值相同则仍视为自动 */
function onCaloriesChange(value) {
  const auto = autoCalories()
  if (value !== null && auto !== null && Number(value) === auto) return
  caloriesTouched.value = true
}

function selectCategory(cat) {
  form.categoryId = cat.id
}

function resetForm() {
  editingId.value = null
  syncingForm = true
  caloriesTouched.value = false
  form.categoryId = categories.value[0]?.id ?? null
  form.recordDate = todayStr()
  form.durationMin = 30
  form.distanceKm = null
  form.calories = null
  form.note = ''
  formRef.value?.clearValidate()
  recalcCalories()
  nextTick(() => {
    syncingForm = false
  })
}

function startEdit(row) {
  editingId.value = row.id
  syncingForm = true
  caloriesTouched.value = true
  form.categoryId = row.categoryId
  form.recordDate = row.recordDate
  form.durationMin = Number(row.durationMin) || 1
  form.distanceKm = row.distanceKm === null || row.distanceKm === undefined ? null : Number(row.distanceKm)
  form.calories = row.calories === null || row.calories === undefined ? null : Number(row.calories)
  form.note = row.note || ''
  formRef.value?.clearValidate()
  formCardRef.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  nextTick(() => {
    syncingForm = false
  })
}

async function submit() {
  if (!form.categoryId) {
    ElMessage.warning('请先选择一个运动项目')
    return
  }
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const cat = selectedCategory.value
  const payload = {
    categoryId: cat.id,
    sportName: cat.name,
    durationMin: form.durationMin,
    distanceKm: isDistanceUnit.value ? form.distanceKm : null,
    calories: form.calories,
    recordDate: form.recordDate,
    // 传空串而非 null：MyBatis-Plus 默认更新策略会跳过 null 字段，
    // 这样「清空备注」才能真的落库
    note: form.note || '',
  }

  submitting.value = true
  try {
    if (editingId.value) {
      await updateRecord({ ...payload, id: editingId.value })
      ElMessage.success('修改成功')
    } else {
      await addRecord(payload)
      ElMessage.success('打卡成功，继续保持')
    }
    resetForm()
    pageNo.value = 1
    await loadRecords()
  } catch {
    // 拦截器已提示错误
  } finally {
    submitting.value = false
  }
}

/* -------------------- 历史记录 -------------------- */
const records = ref([])
const loading = ref(false)
const total = ref(0)
const pageNo = ref(1)
const pageSize = ref(8)
const dateRange = ref(null)

const rangeText = computed(() => {
  if (dateRange.value?.[0]) {
    return `${dateRange.value[0]} 至 ${dateRange.value[1]} 的运动明细`
  }
  return '按时间倒序展示，可筛选日期区间'
})

async function loadRecords() {
  loading.value = true
  try {
    const params = { pageNo: pageNo.value, pageSize: pageSize.value }
    if (dateRange.value?.[0]) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const data = await pageRecords(params)
    records.value = data?.records || []
    total.value = Number(data?.total || 0)
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleFilterChange() {
  pageNo.value = 1
  loadRecords()
}

function clearFilter() {
  dateRange.value = null
  handleFilterChange()
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${row.sportName || '该记录'}」（${row.recordDate}）吗？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }

  try {
    await deleteRecord(row.id)
    ElMessage.success('已删除')
    if (editingId.value === row.id) resetForm()
    if (records.value.length === 1 && pageNo.value > 1) pageNo.value -= 1
    await loadRecords()
  } catch {
    // 拦截器已提示错误
  }
}

/** 相对日期标签 */
function dateTag(dateStr) {
  if (!dateStr) return ''
  const [y, m, d] = dateStr.split('-').map(Number)
  const target = new Date(y, m - 1, d)
  const now = new Date()
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  const diff = Math.round((today - target) / 86400000)
  if (diff === 0) return '今天'
  if (diff === 1) return '昨天'
  if (diff === 2) return '前天'
  if (diff > 2) return `${diff} 天前`
  return '未来'
}

/** 按运动时长划分强度 */
function intensity(row) {
  const duration = Number(row.durationMin || 0)
  if (duration >= 60) return { label: '高强度', type: 'danger' }
  if (duration >= 30) return { label: '中等强度', type: 'primary' }
  return { label: '低强度', type: 'success' }
}

/* -------------------- 生命周期 -------------------- */
watch(
  () => [form.categoryId, form.durationMin],
  () => {
    // 初始化赋值不算用户改动：否则一打开编辑表单就会把库里存的热量覆盖成估算值
    if (syncingForm) return
    // 用户改了运动项目或时长，热量重新按当前强度估算（同时解除「已手动填写」状态）
    caloriesTouched.value = false
    recalcCalories()
  },
)

onMounted(async () => {
  try {
    const data = await listCategories()
    categories.value = data || []
  } catch {
    categories.value = []
  } finally {
    categoryLoading.value = false
  }
  form.categoryId = categories.value[0]?.id ?? null
  recalcCalories()
  loadRecords()
})
</script>

<style lang="scss" scoped>
.sport-record {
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

.section-extra {
  flex: 0 0 auto;
  padding: 4px 12px;
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-orange);
  background: var(--accent-orange-soft);
  border-radius: var(--radius-full);
}

/* ==========================================================================
   打卡区
   ========================================================================== */
.checkin-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(0, 1fr);
  gap: 16px;
  align-items: stretch;
}

/* ---------- 项目选择器（胶囊标签） ---------- */
.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(104px, 1fr));
  gap: 10px;
}

.category-item {
  position: relative;
  display: inline-flex;
  flex-direction: row;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 7px 12px;
  cursor: pointer;
  background: var(--bg-control);
  border: 1px solid var(--stroke-card);
  border-radius: 999px;
  transition: all 0.35s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  animation: fade-up 0.5s var(--ease-out) both;

  &:hover {
    transform: translateY(-2px);
    border-color: rgba(14, 165, 233, 0.35);
    background: var(--bg-hover);
    box-shadow: 0 6px 18px rgba(14, 165, 233, 0.14);

    .category-icon {
      color: #0891b2;
      background: rgba(14, 165, 233, 0.16);
    }
  }

  /* 选中：蓝绿外发光 + 内圈高亮 */
  &.is-active {
    color: #fff;
    border-color: rgba(14, 165, 233, 0.9);
    background: linear-gradient(135deg, #0ea5e9 0%, #10b981 100%);
    box-shadow: 0 0 0 2px rgba(14, 165, 233, 0.35), 0 8px 22px rgba(14, 165, 233, 0.48),
      inset 0 1px 0 rgba(255, 255, 255, 0.5);

    .category-icon {
      color: #fff;
      background: rgba(255, 255, 255, 0.24);
      box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.45);
    }

    .category-name {
      color: #fff;
    }
  }
}

.category-icon {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  font-size: 16px;
  color: #0891b2;
  background: rgba(14, 165, 233, 0.12);
  border-radius: 50%;
  transition: color var(--transition-base), background var(--transition-base),
    box-shadow var(--transition-base);
}

.category-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.2;
  white-space: nowrap;
}

.category-meta {
  display: none;
}

/* 左栏底部静态贴士，填满与右栏的高度差 */
.picker-card {
  display: flex;
  flex-direction: column;
}

.picker-tip {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: auto;
  padding: 16px 18px;
  border-radius: 16px;
  color: #fff;
  background: linear-gradient(135deg, rgba(14, 165, 233, 0.92) 0%, rgba(16, 185, 129, 0.92) 100%);
  box-shadow: 0 10px 26px rgba(14, 165, 233, 0.24);
}

.tip-icon {
  flex: 0 0 auto;
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  font-size: 19px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.22);
}

.tip-body {
  min-width: 0;

  strong {
    font-size: 13px;
    font-weight: 700;
  }

  p {
    margin-top: 2px;
    font-size: 12px;
    line-height: 1.6;
    color: rgba(255, 255, 255, 0.88);
  }
}

/* ---------- 打卡表单 ---------- */
.form-card {
  position: sticky;
  top: 20px;
}

.checkin-form {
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

.form-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 14px;
}

.field-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.4;
  color: var(--text-secondary);
}

.form-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 4px;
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
   历史记录
   ========================================================================== */
.history-head {
  align-items: center;
  flex-wrap: wrap;
}

.history-filter {
  display: flex;
  align-items: center;
  gap: 8px;
}

.record-list {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 0;
  padding-left: 22px;

  /* 时间轴主线 */
  &::before {
    content: '';
    position: absolute;
    left: 6px;
    top: 10px;
    bottom: 10px;
    width: 2px;
    border-radius: 2px;
    background: linear-gradient(
      180deg,
      rgba(14, 165, 233, 0.55) 0%,
      rgba(14, 165, 233, 0.3) 100%
    );
  }
}

.record-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  margin-bottom: 12px;
  border-radius: 12px;
  background: var(--bg-panel);
  border: 1px solid rgba(16, 32, 56, 0.09);
  box-shadow: var(--highlight-card);
  transition: all 0.35s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  animation: fade-up 0.45s var(--ease-out) both;

  /* 时间轴节点 */
  &::before {
    content: '';
    position: absolute;
    left: -22px;
    top: 22px;
    width: 12px;
    height: 12px;
    border-radius: 50%;
    background: #e1ecf7;
    border: 3px solid #0ea5e9;
    box-shadow: 0 0 0 4px rgba(14, 165, 233, 0.14), 0 0 12px rgba(14, 165, 233, 0.4);
  }

  &:hover {
    transform: translateY(-2px);
    background: var(--bg-hover);
    border-color: rgba(14, 165, 233, 0.28);
    box-shadow: 0 10px 24px -10px rgba(15, 23, 42, 0.22);

    .record-actions {
      opacity: 1;
    }
  }

  &.is-editing {
    border-color: rgba(249, 115, 22, 0.7);
    background: rgba(255, 247, 237, 0.6);

    &::before {
      border-color: #f97316;
      box-shadow: 0 0 0 4px rgba(249, 115, 22, 0.14), 0 0 12px rgba(249, 115, 22, 0.4);
    }
  }
}

.record-icon {
  flex: 0 0 auto;
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  font-size: 23px;
  color: #0891b2;
  background: rgba(14, 165, 233, 0.14);
  border-radius: 50%;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.6);
}

.record-main {
  min-width: 0;
  flex: 1;
}

.record-title {
  display: flex;
  align-items: center;
  gap: 8px;

  strong {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
  }
}

.tag-intensity {
  font-weight: 600;
}

.record-date-tag {
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-green-deep);
  background: var(--accent-green-soft);
  padding: 1px 8px;
  border-radius: var(--radius-full);
}

.record-sub {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-secondary);
  min-width: 0;
}

.record-date {
  flex: 0 0 auto;
  font-variant-numeric: tabular-nums;
}

.record-sep {
  flex: 0 0 auto;
  width: 1px;
  height: 10px;
  background: var(--border-color);
}

.record-note {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.record-metrics {
  display: flex;
  align-items: center;
  gap: 20px;
  flex: 0 0 auto;
}

.metric {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 52px;

  &--calorie .metric-value {
    color: var(--accent-orange);
  }
}

.metric-value {
  font-size: 17px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--text-primary);
  font-variant-numeric: tabular-nums;
}

.metric-unit {
  font-size: 12px;
  color: var(--text-secondary);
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

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

/* ==========================================================================
   响应式
   ========================================================================== */
@media (max-width: 1200px) {
  .checkin-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-card {
    position: static;
  }

  .record-metrics {
    gap: 14px;
  }
}

@media (max-width: 768px) {
  .form-row {
    grid-template-columns: minmax(0, 1fr);
  }

  .record-item {
    flex-wrap: wrap;
  }

  .record-metrics {
    order: 3;
    width: 100%;
    justify-content: space-around;
    padding-top: 10px;
    border-top: 1px dashed var(--border-color);
  }

  .history-filter {
    width: 100%;
  }
}
</style>