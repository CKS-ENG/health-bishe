<template>
  <div class="admin-category">
    <!-- ==================== 页头 ==================== -->
    <header class="page-header head animate-up">
      <div>
        <h2 class="page-title">运动项目维护</h2>
        <p class="page-subtitle">
          维护运动打卡时可选的运动项目：名称、计量单位、每小时热量参考值与图标
        </p>
      </div>
      <div class="head-badge">
        <el-icon><Management /></el-icon>
        <span>共 {{ categories.length }} 个项目</span>
      </div>
    </header>

    <!-- ==================== 概览 ==================== -->
    <section class="stat-strip animate-up" style="animation-delay: 60ms">
      <article class="stat-card">
        <span class="stat-icon stat-icon--blue"><el-icon><Grid /></el-icon></span>
        <div>
          <p class="stat-label">项目总数</p>
          <p class="stat-value">{{ categories.length }}<em>个</em></p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon stat-icon--green"><el-icon><Odometer /></el-icon></span>
        <div>
          <p class="stat-label">平均每小时热量</p>
          <p class="stat-value">{{ averageCalorie }}<em>kcal</em></p>
        </div>
      </article>
      <article class="stat-card">
        <span class="stat-icon stat-icon--orange"><el-icon><TrophyBase /></el-icon></span>
        <div>
          <p class="stat-label">热量最高项目</p>
          <p class="stat-value stat-value--text">
            {{ topCalorie.name || '暂无' }}
            <em v-if="topCalorie.name">{{ topCalorie.value }} kcal</em>
          </p>
        </div>
      </article>
    </section>

    <!-- ==================== 主体：列表 + 表单 ==================== -->
    <section class="category-grid">
      <!-- ---------------- 项目列表 ---------------- -->
      <div class="app-card list-card animate-up" style="animation-delay: 120ms">
        <header class="card-head">
          <div>
            <h3>项目列表</h3>
            <span>按排序号升序展示，排序号小的项目会排在打卡页更前面</span>
          </div>
          <el-button :icon="Refresh" :loading="loading" @click="load()">刷新</el-button>
        </header>

        <div v-if="error" class="state-block state-block--error">
          <el-icon class="state-icon"><WarningFilled /></el-icon>
          <div>
            <p>{{ error }}</p>
            <span>请确认后端服务已启动且当前账号为管理员</span>
          </div>
          <el-button size="small" round type="primary" @click="load()">重新加载</el-button>
        </div>

        <el-table
          v-else
          v-loading="loading"
          :data="pagedCategories"
          max-height="520"
          class="category-table"
          row-key="id"
        >
          <el-table-column label="排序" width="70" align="center">
            <template #default="{ row }">
              <span class="sort-chip">{{ row.sortOrder ?? 0 }}</span>
            </template>
          </el-table-column>

          <el-table-column label="图标" width="70" align="center">
            <template #default="{ row }">
              <span class="icon-preview"><SportIcon :name="row.icon" /></span>
            </template>
          </el-table-column>

          <el-table-column label="项目名称" min-width="150">
            <template #default="{ row }">
              <div class="name-cell">
                <strong>{{ row.name }}</strong>
                <span v-if="editingId === row.id" class="editing-tag">编辑中</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="计量单位" width="100">
            <template #default="{ row }">{{ row.unit || '-' }}</template>
          </el-table-column>

          <el-table-column label="每小时热量" width="130">
            <template #default="{ row }">
              <span class="calorie-cell">{{ row.caloriePerHr ?? 0 }} kcal</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="120" align="right">
            <template #default="{ row }">
              <div class="row-actions">
                <el-tooltip content="编辑项目" placement="top" :show-after="180">
                  <el-button
                    class="row-btn row-btn--edit"
                    circle
                    :icon="EditPen"
                    @click="startEdit(row)"
                  />
                </el-tooltip>
                <el-tooltip content="删除项目" placement="top" :show-after="180">
                  <el-button
                    class="row-btn row-btn--danger"
                    circle
                    :icon="Delete"
                    @click="handleDelete(row)"
                  />
                </el-tooltip>
              </div>
            </template>
          </el-table-column>

          <template #empty>
            <el-empty description="暂无运动项目，可在右侧新增" :image-size="90" />
          </template>
        </el-table>

        <!-- 前端分页：列表区内部滚动，分页条固定在卡片底部 -->
        <footer v-if="!error && categories.length" class="list-foot">
          <span class="list-foot-count">共 {{ categories.length }} 个项目</span>
          <el-pagination
            v-model:current-page="page"
            :page-size="PAGE_SIZE"
            :total="categories.length"
            layout="prev, pager, next"
            background
            small
            hide-on-single-page
          />
        </footer>
      </div>

      <!-- ---------------- 新建 / 编辑表单 ---------------- -->
      <aside class="app-card form-card animate-up" style="animation-delay: 180ms">
        <header class="card-head">
          <div>
            <h3>{{ editingId ? '编辑运动项目' : '新建运动项目' }}</h3>
            <span>{{ editingId ? '修改后保存即生效' : '填写后即可在打卡页选择' }}</span>
          </div>
        </header>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="项目名称" prop="name">
            <el-input v-model="form.name" maxlength="20" show-word-limit placeholder="如：跑步" />
          </el-form-item>

          <el-form-item label="计量单位" prop="unit">
            <el-select
              v-model="form.unit"
              class="full"
              filterable
              allow-create
              default-first-option
              placeholder="选择或直接输入"
            >
              <el-option v-for="unit in UNIT_OPTIONS" :key="unit" :label="unit" :value="unit" />
            </el-select>
          </el-form-item>

          <el-form-item label="每小时热量参考值（kcal）" prop="caloriePerHr">
            <el-input-number
              v-model="form.caloriePerHr"
              class="full"
              :min="0"
              :max="3000"
              :step="50"
              controls-position="right"
            />
          </el-form-item>

          <el-form-item label="图标" prop="icon">
            <el-select v-model="form.icon" class="full" placeholder="选择图标">
              <el-option v-for="item in ICON_OPTIONS" :key="item.value" :label="item.label" :value="item.value">
                <span class="icon-option">
                  <span class="icon-preview icon-preview--sm"><SportIcon :name="item.value" /></span>
                  {{ item.label }}
                </span>
              </el-option>
            </el-select>
            <div class="icon-grow">
              <span class="icon-preview icon-preview--lg"><SportIcon :name="form.icon" /></span>
              <span class="icon-grow-text">打卡页与图表中会用该图标标识此项目</span>
            </div>
          </el-form-item>

          <el-form-item label="排序号" prop="sortOrder">
            <el-input-number
              v-model="form.sortOrder"
              class="full"
              :min="0"
              :max="9999"
              controls-position="right"
            />
          </el-form-item>
        </el-form>

        <div class="form-actions">
          <el-button type="primary" :loading="saving" @click="handleSave">
            {{ editingId ? '保存修改' : '新增项目' }}
          </el-button>
          <el-button v-if="editingId" @click="resetForm()">取消编辑</el-button>
        </div>

        <p class="form-tip">
          <el-icon><InfoFilled /></el-icon>
          已被运动记录使用的项目无法删除，请先处理相关打卡记录
        </p>
      </aside>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Delete,
  EditPen,
  Grid,
  InfoFilled,
  Management,
  Odometer,
  Refresh,
  TrophyBase,
  WarningFilled,
} from '@element-plus/icons-vue'

import SportIcon from '@/components/SportIcon.vue'
import {
  createAdminCategory,
  deleteAdminCategory,
  listAdminCategories,
  updateAdminCategory,
} from '@/api/admin'

/** 与 sport_category.icon 字段一一对应，取自 SportIcon 内置图标表 */
const ICON_OPTIONS = [
  { value: 'run', label: '跑步' },
  { value: 'walk', label: '快走' },
  { value: 'ride', label: '骑行' },
  { value: 'swim', label: '游泳' },
  { value: 'gym', label: '力量训练' },
  { value: 'basketball', label: '篮球' },
  { value: 'badminton', label: '羽毛球' },
  { value: 'jump', label: '跳绳' },
  { value: 'yoga', label: '瑜伽' },
  { value: 'other', label: '其他' },
]

const UNIT_OPTIONS = ['公里', '次', '小时']

const categories = ref([])
const loading = ref(false)
const error = ref('')

/** 前端分页：每页 10 条，仅对已加载的数据做切片，不新增任何接口请求 */
const PAGE_SIZE = 10
const page = ref(1)
const pagedCategories = computed(() => {
  const start = (page.value - 1) * PAGE_SIZE
  return categories.value.slice(start, start + PAGE_SIZE)
})
// 删除导致总页数变少时，把页码回收到最后一页，避免停留在空白页
watch(categories, () => {
  const maxPage = Math.max(1, Math.ceil(categories.value.length / PAGE_SIZE))
  if (page.value > maxPage) page.value = maxPage
})

const editingId = ref(null)
const saving = ref(false)
const formRef = ref()

const form = reactive({
  name: '',
  unit: '次',
  caloriePerHr: 300,
  icon: 'other',
  sortOrder: 0,
})

const rules = {
  name: [
    { required: true, message: '请输入项目名称', trigger: 'blur' },
    { max: 20, message: '名称不能超过 20 个字符', trigger: 'blur' },
  ],
  unit: [{ required: true, message: '请选择或输入计量单位', trigger: 'change' }],
  caloriePerHr: [{ required: true, message: '请输入每小时热量参考值', trigger: 'blur' }],
  icon: [{ required: true, message: '请选择图标', trigger: 'change' }],
}

/* ---------------- 概览数据：全部由已加载的列表算出，不做假数据 ---------------- */
const averageCalorie = computed(() => {
  if (!categories.value.length) return 0
  const sum = categories.value.reduce((acc, item) => acc + (item.caloriePerHr || 0), 0)
  return Math.round(sum / categories.value.length)
})

const topCalorie = computed(() => {
  if (!categories.value.length) return { name: '', value: 0 }
  const top = categories.value.reduce((prev, item) =>
    (item.caloriePerHr || 0) > (prev.caloriePerHr || 0) ? item : prev,
  )
  return { name: top.name, value: top.caloriePerHr || 0 }
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await listAdminCategories()
    categories.value = Array.isArray(data) ? data : []
  } catch (err) {
    error.value = err?.message || '运动项目加载失败'
    categories.value = []
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = null
  form.name = ''
  form.unit = '次'
  form.caloriePerHr = 300
  form.icon = 'other'
  form.sortOrder = 0
  formRef.value?.clearValidate()
}

function startEdit(row) {
  editingId.value = row.id
  form.name = row.name || ''
  form.unit = row.unit || '次'
  form.caloriePerHr = row.caloriePerHr ?? 0
  form.icon = row.icon || 'other'
  form.sortOrder = row.sortOrder ?? 0
  formRef.value?.clearValidate()
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      unit: form.unit,
      caloriePerHr: form.caloriePerHr,
      icon: form.icon,
      sortOrder: form.sortOrder,
    }
    if (editingId.value) {
      await updateAdminCategory(editingId.value, payload)
      ElMessage.success('修改成功')
    } else {
      await createAdminCategory(payload)
      ElMessage.success('新增成功')
    }
    resetForm()
    await load()
  } catch {
    // 名称重复等业务错误由 request 拦截器提示
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除运动项目「${row.name}」吗？删除后打卡页将不再显示该项目。`,
      '删除运动项目',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
      },
    )
  } catch {
    return
  }
  try {
    await deleteAdminCategory(row.id)
    ElMessage.success('删除成功')
    if (editingId.value === row.id) {
      resetForm()
    }
    await load()
  } catch {
    // 被运动记录引用等业务错误由拦截器提示
  }
}

onMounted(load)
</script>

<style lang="scss" scoped>
.head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.head-badge {
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 16px;
  font-size: 13px;
  font-weight: 600;
  color: var(--brand-primary);
  border-radius: var(--radius-full);
  background: var(--brand-primary-soft);
  border: 1px solid var(--brand-primary-border);
}

/* ==========================================================================
   概览卡片
   ========================================================================== */
.stat-strip {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  position: relative;
  border: 1px solid var(--stroke-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
  /* 裁住顶部锚点线，避免方头戳出圆角 */
  overflow: hidden;
}

/* 概览小卡顶部 3px 品牌渐变锚点（由父级圆角裁切） */
.stat-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, #0ea5e9, #10b981);
  pointer-events: none;
}

.stat-icon {
  flex: 0 0 auto;
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: var(--radius-md);
  font-size: 19px;
}

.stat-icon--blue {
  color: var(--brand-primary);
  background: var(--brand-primary-soft);
}

.stat-icon--green {
  color: var(--accent-green-deep);
  background: var(--accent-green-soft);
}

.stat-icon--orange {
  color: var(--accent-orange);
  background: var(--accent-orange-soft);
}

.stat-label {
  font-size: 12px;
  color: var(--text-secondary);
}

.stat-value {
  margin-top: 4px;
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--text-primary);

  em {
    margin-left: 4px;
    font-size: 12px;
    font-style: normal;
    font-weight: 600;
    color: var(--text-secondary);
  }
}

.stat-value--text {
  font-size: 17px;
}

/* ==========================================================================
   列表 + 表单
   ========================================================================== */
.category-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 372px;
  gap: 18px;
  align-items: stretch;
}

.list-card {
  min-width: 0;
  display: flex;
  flex-direction: column;
  border-radius: var(--radius-lg);
  background: var(--bg-card);
  border: 1px solid var(--stroke-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;

  h3 {
    font-size: 16px;
    font-weight: 700;
    color: var(--text-primary);
  }

  span {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

/* ========== 表格：无竖线 + 浅灰表头 + 浅色行悬浮 ========== */
.category-table {
  width: 100%;
  flex: 1;
  --el-table-border-color: transparent;
  --el-table-header-bg-color: #c3d5e7;
  --el-table-row-hover-bg-color: rgba(16, 185, 129, 0.1);
  border-radius: 16px;
  overflow: hidden;

  :deep(th.el-table__cell) {
    padding: 12px 0;
    font-size: 13px;
    font-weight: 700;
    color: #475569;
    background: #c3d5e7 !important;
    border-right: none !important;
    border-bottom: 1px solid rgba(16, 32, 56, 0.09) !important;
  }

  /* 去掉所有行分隔线，回归清爽的条目感 */
  :deep(td.el-table__cell) {
    font-size: 13px;
    background: transparent;
    border-right: none !important;
    border-bottom: none !important;
  }

  /* 斑马纹 + 浅绿悬停 */
  :deep(.el-table__row:nth-child(even) > td.el-table__cell) {
    background: rgba(16, 32, 56, 0.06) !important;
  }

  :deep(.el-table__row:hover > td.el-table__cell) {
    background: rgba(16, 185, 129, 0.1) !important;
  }

  /* 表头首尾圆角，与卡片圆角呼应 */
  :deep(th.el-table__cell:first-child) {
    border-top-left-radius: 14px;
  }

  :deep(th.el-table__cell:last-child) {
    border-top-right-radius: 14px;
  }
}

/* ========== 分页条 ========== */
.list-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 12px;
  padding-top: 14px;
  border-top: 1px solid #f1f5f9;
}

.list-foot-count {
  font-size: 12px;
  color: var(--text-secondary);
}

/* ========== 圆形图标操作按钮 ========== */
.row-actions {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

.row-btn {
  width: 34px;
  height: 34px;
  min-height: 34px;
  padding: 0;
  border: none;
  font-size: 15px;
  transition: transform 0.26s cubic-bezier(0.22, 1, 0.36, 1), background-color 0.26s ease,
    color 0.26s ease, box-shadow 0.26s ease;

  :deep(.el-icon) {
    font-size: 15px;
  }

  &:hover:not(.is-disabled) {
    transform: translateY(-2px);
  }
}

.row-btn--edit {
  color: #0891b2;
  background: rgba(14, 165, 233, 0.12);

  &:hover:not(.is-disabled) {
    color: #0e7490;
    background: rgba(14, 165, 233, 0.22);
    box-shadow: 0 6px 14px rgba(14, 165, 233, 0.24);
  }
}

.row-btn--danger {
  color: #ef4444;
  background: rgba(239, 68, 68, 0.1);

  &:hover:not(.is-disabled) {
    color: #dc2626;
    background: rgba(239, 68, 68, 0.18);
    box-shadow: 0 6px 14px rgba(239, 68, 68, 0.22);
  }
}

.sort-chip {
  display: inline-block;
  min-width: 26px;
  padding: 2px 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-regular);
  border-radius: var(--radius-full);
  background: var(--bg-card-sub);
}

.icon-preview {
  display: inline-grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: var(--radius-sm);
  color: var(--brand-primary);
  background: var(--brand-primary-soft);
}

/* 列表行图标：按行循环浅蓝 / 浅绿 / 浅橙 / 浅青，让每条记录更容易被区分 */
:deep(.el-table__row:nth-child(4n + 1)) .icon-preview {
  color: #0ea5e9;
  background: rgba(14, 165, 233, 0.14);
}

:deep(.el-table__row:nth-child(4n + 2)) .icon-preview {
  color: #10b981;
  background: rgba(16, 185, 129, 0.14);
}

:deep(.el-table__row:nth-child(4n + 3)) .icon-preview {
  color: #f97316;
  background: rgba(249, 115, 22, 0.14);
}

:deep(.el-table__row:nth-child(4n + 4)) .icon-preview {
  color: #0891b2;
  background: rgba(6, 182, 212, 0.14);
}

.icon-preview--sm {
  width: 26px;
  height: 26px;
}

.icon-preview--lg {
  width: 48px;
  height: 48px;
  font-size: 22px;
}

.icon-preview :deep(.sport-icon) {
  width: 66%;
  height: 66%;
}

.name-cell {
  display: flex;
  align-items: center;
  gap: 8px;

  strong {
    font-size: 14px;
    font-weight: 700;
    color: var(--text-primary);
  }
}

.editing-tag {
  padding: 1px 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--brand-primary);
  border-radius: var(--radius-full);
  background: var(--brand-primary-soft);
}

.calorie-cell {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-regular);
}

/* ---------------- 表单 ---------------- */
.form-card {
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.full {
  width: 100%;
}

.icon-option {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.icon-grow {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  margin-top: 12px;
  padding: 12px 14px;
  border-radius: var(--radius-md);
  background: var(--bg-card-sub);
  border: 1px dashed var(--border-color);
}

.icon-grow-text {
  font-size: 12px;
  line-height: 1.5;
  color: var(--text-secondary);
}

.form-actions {
  display: flex;
  gap: 10px;
  margin-top: 4px;
}

.form-tip {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin-top: 16px;
  padding-top: 14px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-secondary);
  border-top: 1px solid var(--border-color-light);
}

/* 空态 / 失败态占位 */
.state-block {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 22px 20px;
  border-radius: var(--radius-md);

  p {
    font-size: 14px;
    font-weight: 600;
    color: var(--text-primary);
  }

  span {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.state-block--error {
  background: var(--accent-orange-soft);
  border: 1px solid rgba(255, 122, 69, 0.28);

  .state-icon {
    font-size: 22px;
    color: var(--accent-orange);
  }

  div {
    flex: 1;
    min-width: 0;
  }
}

@media (max-width: 1150px) {
  .category-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-card {
    position: static;
  }
}

@media (max-width: 768px) {
  .head-badge {
    display: none;
  }
}
</style>