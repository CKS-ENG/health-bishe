<template>
  <div class="admin-users">
    <!-- ==================== 页头 ==================== -->
    <header class="page-header head animate-up">
      <div>
        <h2 class="page-title">用户管理</h2>
        <p class="page-subtitle">维护平台账号：查询用户、调整角色、重置密码与删除账号</p>
      </div>
      <div class="head-badge">
        <el-icon><UserFilled /></el-icon>
        <span>共 {{ total }} 位用户</span>
      </div>
    </header>

    <!-- ==================== 工具栏 ==================== -->
    <section class="app-card toolbar animate-up" style="animation-delay: 60ms">
      <div class="toolbar-fields">
        <el-input
          v-model="keyword"
          class="search-input"
          placeholder="搜索用户名 / 昵称"
          clearable
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="size" class="size-select" @change="handleSearch">
          <el-option v-for="n in [10, 20, 50]" :key="n" :label="`每页 ${n} 条`" :value="n" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" :loading="loading" @click="load()">刷新</el-button>
      </div>
      <p class="toolbar-tip">
        <el-icon><InfoFilled /></el-icon>
        管理员账号受保护：不能删除或降级自己，系统也不允许撤销最后一个管理员
      </p>
    </section>

    <!-- ==================== 用户列表 ==================== -->
    <section class="app-card table-card animate-up" style="animation-delay: 120ms">
      <header class="card-head">
        <div>
          <h3>账号列表</h3>
          <span>{{ keyword ? `关键字「${keyword}」的搜索结果` : '按注册时间倒序' }}</span>
        </div>
      </header>

      <!-- 加载失败：给出明确原因与重试入口，避免页面空白 -->
      <div v-if="error" class="state-block state-block--error">
        <el-icon class="state-icon"><WarningFilled /></el-icon>
        <div>
          <p>{{ error }}</p>
          <span>请确认后端服务已启动且当前账号为管理员</span>
        </div>
        <el-button size="small" round type="primary" @click="load()">重新加载</el-button>
      </div>

      <template v-else>
        <el-table v-loading="loading" :data="rows" class="user-table" row-key="id">
          <el-table-column label="用户" min-width="210">
            <template #default="{ row }">
              <div class="user-cell">
                <el-avatar :size="36" class="cell-avatar">{{ initialOf(row) }}</el-avatar>
                <div class="cell-meta">
                  <strong>
                    {{ row.nickname || row.username }}
                    <el-tag v-if="isSelf(row)" size="small" effect="plain" round>当前账号</el-tag>
                  </strong>
                  <span>@{{ row.username }}</span>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="性别" width="80">
            <template #default="{ row }">{{ row.gender || '-' }}</template>
          </el-table-column>

          <el-table-column label="联系方式" min-width="190">
            <template #default="{ row }">
              <div class="contact-cell">
                <span>{{ row.phone || '未填写手机号' }}</span>
                <span class="contact-mail">{{ row.email || '未填写邮箱' }}</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="角色" width="110">
            <template #default="{ row }">
              <el-tag :type="row.role === 'ADMIN' ? 'danger' : 'info'" size="small" effect="light" round>
                {{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column label="注册时间" width="150">
            <template #default="{ row }">{{ row.createdAt || '-' }}</template>
          </el-table-column>

          <el-table-column label="操作" width="150" align="right">
            <template #default="{ row }">
              <div class="row-actions">
                <el-tooltip content="修改角色" placement="top" :show-after="180">
                  <el-dropdown
                    trigger="click"
                    :disabled="isSelf(row)"
                    @command="(role) => handleRoleChange(row, role)"
                  >
                    <el-button
                      class="row-btn row-btn--role"
                      circle
                      :icon="Key"
                      :disabled="isSelf(row)"
                    />
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item command="ADMIN" :disabled="row.role === 'ADMIN'">
                          设为管理员
                        </el-dropdown-item>
                        <el-dropdown-item command="USER" :disabled="row.role === 'USER'">
                          设为普通用户
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </el-tooltip>

                <el-tooltip content="重置密码" placement="top" :show-after="180">
                  <el-button
                    class="row-btn row-btn--lock"
                    circle
                    :icon="Lock"
                    @click="openPasswordDialog(row)"
                  />
                </el-tooltip>

                <el-tooltip content="删除用户" placement="top" :show-after="180">
                  <el-button
                    class="row-btn row-btn--danger"
                    circle
                    :icon="Delete"
                    :disabled="isSelf(row)"
                    @click="handleDelete(row)"
                  />
                </el-tooltip>
              </div>
            </template>
          </el-table-column>

          <template #empty>
            <el-empty :description="keyword ? '没有匹配的用户' : '暂无用户数据'" :image-size="90" />
          </template>
        </el-table>

        <footer v-if="total > 0" class="pager">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="size"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            background
            @size-change="handleSearch"
            @current-change="load()"
          />
        </footer>
      </template>
    </section>

    <!-- ==================== 重置密码弹窗 ==================== -->
    <el-dialog v-model="pwdDialog" title="重置用户密码" width="420px" append-to-body>
      <p class="dialog-tip">
        将为账号「{{ pwdForm.username }}」设置新密码，重置后请及时告知本人
      </p>
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="86px">
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="pwdForm.newPassword"
            type="password"
            show-password
            maxlength="32"
            placeholder="6 ~ 32 位"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="pwdForm.confirmPassword"
            type="password"
            show-password
            maxlength="32"
            placeholder="请再次输入新密码"
            @keyup.enter="submitPassword"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialog = false">取消</el-button>
        <el-button type="primary" :loading="pwdSubmitting" @click="submitPassword">
          确认重置
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, InfoFilled, Key, Lock, Refresh, Search, UserFilled, WarningFilled } from '@element-plus/icons-vue'

import { deleteUser, pageUsers, resetUserPassword, updateUserRole } from '@/api/admin'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const error = ref('')

const keyword = ref('')
const currentPage = ref(1)
const size = ref(10)

/** 自己那一行不允许改角色 / 删除，按钮直接禁用，避免走到后端才被拒 */
const selfId = computed(() => userStore.userInfo?.id ?? null)
function isSelf(row) {
  return selfId.value != null && row.id === selfId.value
}

function initialOf(row) {
  const name = row.nickname || row.username || 'U'
  return name.charAt(0).toUpperCase()
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await pageUsers({
      page: currentPage.value,
      size: size.value,
      keyword: keyword.value.trim() || undefined,
    })
    rows.value = data?.records || []
    total.value = Number(data?.total ?? 0)
  } catch (err) {
    // 失败原因已在 request 拦截器里提示过，这里只负责把页面切成失败态
    error.value = err?.message || '用户列表加载失败'
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/** 查询 / 切换每页条数后都要回到第一页，否则可能停在超出范围的空页 */
function handleSearch() {
  currentPage.value = 1
  load()
}

async function handleRoleChange(row, role) {
  if (role === row.role) return
  try {
    await updateUserRole(row.id, role)
    ElMessage.success(role === 'ADMIN' ? '已设为管理员' : '已取消管理员权限')
    await load()
  } catch {
    // 最后一个管理员不可降级等业务错误由拦截器提示
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除用户「${row.nickname || row.username}」吗？该用户的运动记录、运动目标、身体数据与 AI 记录会一并删除，且无法恢复。`,
      '删除用户',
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
    await deleteUser(row.id)
    ElMessage.success('用户已删除')
    // 删掉的是本页唯一一条时回退一页，避免停在空页
    if (rows.value.length === 1 && currentPage.value > 1) {
      currentPage.value -= 1
    }
    await load()
  } catch {
    // 业务错误（如删除自己）由拦截器提示
  }
}

/* ---------------- 重置密码 ---------------- */
const pwdDialog = ref(false)
const pwdSubmitting = ref(false)
const pwdFormRef = ref()
const pwdForm = reactive({ id: null, username: '', newPassword: '', confirmPassword: '' })

const pwdRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需在 6 ~ 32 位之间', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== pwdForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur',
    },
  ],
}

function openPasswordDialog(row) {
  pwdForm.id = row.id
  pwdForm.username = row.username
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  pwdDialog.value = true
}

async function submitPassword() {
  const valid = await pwdFormRef.value?.validate().catch(() => false)
  if (!valid) return
  pwdSubmitting.value = true
  try {
    await resetUserPassword(pwdForm.id, pwdForm.newPassword)
    ElMessage.success(`已重置「${pwdForm.username}」的密码`)
    pwdDialog.value = false
  } catch {
    // 业务错误由拦截器提示
  } finally {
    pwdSubmitting.value = false
  }
}

onMounted(() => {
  // 深链直达时用户资料可能还没拉取，先补齐再判断"自己"那一行
  if (!userStore.userInfo) {
    userStore.fetchProfile().catch(() => {})
  }
  load()
})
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

.toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 18px;
}

.toolbar-fields {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.search-input {
  width: 260px;
}

.size-select {
  width: 130px;
}

.toolbar-tip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
}

.table-card {
  position: relative;
  padding: 22px 22px 16px;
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
.user-table {
  width: 100%;
  --el-table-border-color: transparent;
  border-radius: 16px;
  overflow: hidden;

  :deep(th.el-table__cell) {
    padding: 12px 0;
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.04em;
    color: #4a5a70;
    background: #c3d5e7 !important;
    border-right: none !important;
    border-bottom: 1px solid rgba(16, 32, 56, 0.1) !important;
  }

  :deep(td.el-table__cell) {
    font-size: 13px;
    background: transparent;
    border-right: none !important;
    border-bottom: 1px solid rgba(16, 32, 56, 0.06) !important;
  }

  /* 斑马纹改为压深一层（不用白色提亮），浅绿悬停，贴合健康运动主题 */
  :deep(.el-table__row:nth-child(even) > td.el-table__cell) {
    background: rgba(16, 32, 56, 0.06) !important;
  }

  :deep(.el-table__row:hover > td.el-table__cell) {
    background: rgba(16, 185, 129, 0.1) !important;
  }

  :deep(.el-table__row:last-child > td.el-table__cell) {
    border-bottom: none !important;
  }

  /* 表头首尾圆角，与卡片圆角呼应 */
  :deep(th.el-table__cell:first-child) {
    border-top-left-radius: 14px;
    border-bottom-left-radius: 14px;
  }

  :deep(th.el-table__cell:last-child) {
    border-top-right-radius: 14px;
    border-bottom-right-radius: 14px;
  }
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cell-avatar {
  flex: 0 0 auto;
  font-weight: 700;
  color: #fff;
  background: var(--brand-gradient);
}

.cell-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
  min-width: 0;

  strong {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--text-primary);
  }

  > span {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.contact-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
  font-size: 13px;
  color: var(--text-regular);
}

.contact-mail {
  font-size: 12px;
  color: var(--text-secondary);
  word-break: break-all;
}

.row-actions {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

/* 圆形图标操作按钮：带浅色底，悬浮微抬升 */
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

  &.is-disabled {
    color: #b6bdc9;
    background: rgba(148, 163, 184, 0.12);
    opacity: 1;
    transform: none;
  }
}

.row-btn--role {
  color: #0891b2;
  background: rgba(14, 165, 233, 0.12);

  &:hover:not(.is-disabled) {
    color: #0e7490;
    background: rgba(14, 165, 233, 0.22);
    box-shadow: 0 6px 14px rgba(14, 165, 233, 0.24);
  }
}

.row-btn--lock {
  color: #0f9b7a;
  background: rgba(16, 185, 129, 0.12);

  &:hover:not(.is-disabled) {
    color: #047857;
    background: rgba(16, 185, 129, 0.2);
    box-shadow: 0 6px 14px rgba(16, 185, 129, 0.22);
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

.pager {
  display: flex;
  justify-content: flex-end;
  padding-top: 16px;
}

/* 空态 / 失败态占位，避免白板 */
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
  margin-bottom: 4px;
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

.dialog-tip {
  margin-bottom: 16px;
  padding: 10px 14px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-regular);
  border-radius: var(--radius-sm);
  background: var(--bg-card-sub);
  border: 1px solid var(--border-color-light);
}

@media (max-width: 768px) {
  .search-input {
    width: 100%;
  }

  .toolbar-fields {
    width: 100%;
  }

  .head-badge {
    display: none;
  }
}
</style>