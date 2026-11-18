<template>
  <div class="app-shell">
    <!-- ==================== 左侧侧边栏 ==================== -->
    <aside
      class="sidebar"
      :class="{
        'sidebar--collapsed': collapsed && !isNarrow,
        'sidebar--drawer-open': isNarrow && drawerOpen,
      }"
    >
      <!-- 品牌区 -->
      <div class="brand">
        <div class="brand-logo">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path
              d="M2.5 12.5h4l2.2-5.2 3.1 10.4 2.4-6.4 1.6 3.2h5.7"
              stroke="#fff"
              stroke-width="2"
              stroke-linecap="round"
              stroke-linejoin="round"
            />
          </svg>
        </div>
        <div v-show="showSidebarText" class="brand-name">
          <strong>健康运动</strong>
          <span>HEALTH &amp; SPORT</span>
        </div>
      </div>

      <!-- 导航菜单：按分组渲染，管理后台分组仅管理员可见 -->
      <nav class="nav">
        <template v-for="group in menuGroups" :key="group.title">
          <p v-show="showSidebarText" class="nav-group-title">{{ group.title }}</p>
          <el-tooltip
            v-for="item in group.items"
            :key="item.path"
            :content="item.meta.title"
            placement="right"
            :disabled="isNarrow || !collapsed"
          >
            <router-link
              class="nav-item"
              :class="{
                'nav-item--active': route.path === item.path,
                'nav-item--swap': item.path === '/aiAssistant',
                'is-hidden': item.path === '/aiAssistant' && showSidebarText,
              }"
              :tabindex="item.path === '/aiAssistant' && showSidebarText ? -1 : undefined"
              :to="item.path"
            >
              <span class="nav-indicator" />
              <el-icon class="nav-icon"><component :is="item.meta.icon" /></el-icon>
              <span v-show="showSidebarText" class="nav-text">{{ item.meta.title }}</span>
            </router-link>
          </el-tooltip>
        </template>
      </nav>

      <!-- 底部 AI 引导卡（收起成图标态时平滑收起，由导航里的 AI 图标顶上） -->
      <div class="sidebar-footer" :class="{ 'is-hidden': !showSidebarText }">
        <div class="promo">
          <div class="promo-glow" />
          <el-icon class="promo-icon"><MagicStick /></el-icon>
          <p class="promo-title">AI 运动助手</p>
          <p class="promo-desc">一句话生成近 30 天运动总结与建议</p>
          <router-link to="/aiAssistant" class="promo-btn">立即体验</router-link>
        </div>
      </div>
    </aside>

    <!-- 窄屏抽屉遮罩：点击空白处收起侧边栏 -->
    <div v-if="isNarrow && drawerOpen" class="sidebar-mask" @click="drawerOpen = false" />

    <!-- ==================== 右侧主区域 ==================== -->
    <div class="main">
      <!-- 顶部导航栏 -->
      <header class="topbar">
        <el-tooltip v-if="isNarrow" content="打开菜单" placement="bottom">
          <button class="icon-btn" type="button" @click="drawerOpen = true">
            <el-icon><Expand /></el-icon>
          </button>
        </el-tooltip>
        <el-tooltip v-else :content="collapsed ? '展开菜单' : '收起菜单'" placement="bottom">
          <button class="icon-btn icon-btn--toggle" type="button" @click="collapsed = !collapsed">
            <el-icon><Expand v-if="collapsed" /><Fold v-else /></el-icon>
          </button>
        </el-tooltip>

        <div class="topbar-title">
          <h1>{{ pageTitle }}</h1>
          <p>个人健康运动管理平台</p>
        </div>

        <div class="topbar-actions">
          <el-tooltip content="刷新当前页" placement="bottom">
            <button class="icon-btn" type="button" @click="refreshPage">
              <el-icon><Refresh /></el-icon>
            </button>
          </el-tooltip>

          <el-dropdown trigger="click" placement="bottom-end">
            <el-badge is-dot class="bell-badge">
              <button class="icon-btn" type="button">
                <el-icon><Bell /></el-icon>
              </button>
            </el-badge>
            <template #dropdown>
              <div class="dropdown-empty">
                <el-icon class="dropdown-empty-icon"><ChatDotSquare /></el-icon>
                <p>暂无新通知</p>
                <span>运动提醒与 AI 建议会出现在这里</span>
              </div>
            </template>
          </el-dropdown>

          <el-dropdown trigger="click" placement="bottom-end">
            <div class="user-chip">
              <el-avatar :size="34" class="user-avatar">{{ avatarText }}</el-avatar>
              <div class="user-meta">
                <strong>{{ userStore.displayName }}</strong>
                <span>{{ userStore.isAdmin ? '管理员' : '普通用户' }}</span>
              </div>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <div class="user-panel">
                <div class="user-panel-head">
                  <el-avatar :size="42" class="user-avatar">{{ avatarText }}</el-avatar>
                  <div class="user-meta">
                    <strong>{{ userStore.displayName }}</strong>
                    <span>@{{ userStore.userInfo?.username || '-' }}</span>
                  </div>
                </div>
                <el-tag size="small" effect="light" round>
                  {{ userStore.isAdmin ? '管理员' : '普通用户' }}
                </el-tag>
                <el-button class="logout-btn" plain type="danger" @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-button>
              </div>
            </template>
          </el-dropdown>
        </div>
      </header>

      <!-- 内容区 -->
      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" :key="`${route.path}-${refreshKey}`" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import { menuRoutes } from '@/router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const collapsed = ref(false)
/** 变化后强制重建当前路由组件，实现"刷新当前页" */
const refreshKey = ref(0)

/**
 * 窄屏（≤900px）下侧边栏改为抽屉浮层。
 * 桌面端它固定占 236px，若窄屏仍留在文档流里，内容区会被挤到只剩一百多像素。
 */
const narrowQuery = window.matchMedia('(max-width: 900px)')

/** 初始值直接取媒体查询结果，避免首帧仍按桌面布局渲染造成闪动 */
const isNarrow = ref(narrowQuery.matches)
const drawerOpen = ref(false)
/** 抽屉里始终显示完整菜单文字，忽略桌面端的折叠态 */
const showSidebarText = computed(() => isNarrow.value || !collapsed.value)

function syncNarrow(event) {
  isNarrow.value = event.matches
  if (!event.matches) {
    drawerOpen.value = false
  }
}

// 切换路由后收起抽屉，避免遮挡新页面
watch(
  () => route.path,
  () => {
    drawerOpen.value = false
  },
)

const pageTitle = computed(() => route.meta?.title || '首页看板')

/**
 * 菜单分组：业务功能对所有登录用户可见，管理后台分组仅管理员可见。
 * 数据源仍是 router 导出的 menuRoutes，避免菜单与路由两处维护。
 */
const menuGroups = computed(() => {
  // 「AI 运动助手」两种形态互斥：展开态由底部引导卡承担入口，收起态作为图标项留在导航里。
  // 这里始终保留该项，只靠 CSS 平滑地收起/展开，避免切换时元素突兀地闪现。
  const business = menuRoutes.filter((item) => !item.meta?.admin)
  const admin = menuRoutes.filter((item) => item.meta?.admin && userStore.isAdmin)
  const groups = [{ title: '功能导航', items: business }]
  if (admin.length) {
    groups.push({ title: '管理后台', items: admin })
  }
  return groups
})

const avatarText = computed(() => {
  const name = userStore.displayName
  return name && name !== '未登录' ? name.charAt(0).toUpperCase() : 'H'
})

/** 刷新：通过 key 变化重建当前路由组件 */
function refreshPage() {
  refreshKey.value = Date.now()
}

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  userStore.logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}

onMounted(() => {
  narrowQuery.addEventListener('change', syncNarrow)
  if (userStore.isLogin && !userStore.userInfo) {
    userStore.fetchProfile().catch(() => {})
  }
})

onBeforeUnmount(() => {
  narrowQuery.removeEventListener('change', syncNarrow)
})
</script>

<style lang="scss" scoped>
.app-shell {
  display: flex;
  gap: 20px;
  height: 100vh;
  padding: 20px;
  overflow: hidden;
  /* 极光背景由 body 承载，壳子保持透明才能真正透出光感 */
  background: transparent;
}

/* ==========================================================================
   侧边栏
   ========================================================================== */
.sidebar {
  position: relative;
  z-index: 20;
  flex: 0 0 auto;
  width: var(--sidebar-width);
  display: flex;
  flex-direction: column;
  padding: 20px 14px;
  overflow: hidden;
  /*
   * 高级深灰侧边栏：深灰蓝能压住场面，与右侧浅灰蓝背景形成明确层次
   */
  background: #1e293b;
  border: 1px solid rgba(255, 255, 255, 0.06);
  border-radius: 24px;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.18);
  /* 展开/收起统一缓动：时长与曲线必须和内部文字、导航项完全一致，否则会出现“各动各的”拖影 */
  transition: width 0.3s var(--ease-out), padding 0.3s var(--ease-out);
  /* 提前把侧栏提升为独立合成层：否则首次展开时会临时创建图层，出现一次明显卡顿 */
  transform: translateZ(0);

  /* 顶部一抹极淡的科技蓝光晕，避免死板的纯色块 */
  &::before {
    content: '';
    position: absolute;
    top: -140px;
    right: -110px;
    width: 280px;
    height: 280px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(14, 165, 233, 0.22) 0%, transparent 70%);
    pointer-events: none;
  }

  &--collapsed {
    width: var(--sidebar-width-collapsed);
    padding-left: 12px;
    padding-right: 12px;
  }
}

/* 品牌 */
.brand {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 4px 6px 22px;
}

.brand-logo {
  flex: 0 0 auto;
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: var(--radius-md);
  background: var(--brand-gradient);
  box-shadow: 0 6px 16px rgba(14, 165, 233, 0.28);

  svg {
    width: 22px;
    height: 22px;
  }
}

.brand-name {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  white-space: nowrap;

  strong {
    font-size: 16px;
    font-weight: 700;
    color: #f8fafc;
    letter-spacing: 0.02em;
  }

  span {
    font-size: 10px;
    letter-spacing: 0.16em;
    color: #94a3b8;
  }
}

/* 导航 */
.nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
  overflow-y: auto;
  overflow-x: hidden;
}

.nav-group-title {
  padding: 0 12px 8px;
  font-size: 12px;
  letter-spacing: 0.14em;
  color: #64748b;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  height: 46px;
  padding: 0 14px;
  border-radius: 12px;
  color: #cbd5e1;
  white-space: nowrap;
  /* padding / gap 一起过渡：收起时图标向中间收拢也是滑过去的，而不是瞬间跳位 */
  transition: background-color var(--transition-fast), color var(--transition-fast),
    box-shadow var(--transition-fast), transform var(--transition-fast),
    padding 0.3s var(--ease-out), gap 0.3s var(--ease-out);

  &:hover {
    background: rgba(255, 255, 255, 0.08);
    color: #ffffff;
    transform: translateX(2px);
  }

  /* 选中态：半透明蓝绿渐变 + 纯白文字 + 左侧亮条 */
  &--active {
    background: linear-gradient(135deg, rgba(14, 165, 233, 0.9) 0%, rgba(16, 185, 129, 0.9) 100%);
    color: #ffffff;
    border-radius: 12px;
    box-shadow: 0 6px 18px rgba(14, 165, 233, 0.28);

    &:hover {
      color: #ffffff;
      background: linear-gradient(
        135deg,
        rgba(14, 165, 233, 0.96) 0%,
        rgba(16, 185, 129, 0.96) 100%
      );
    }
  }
}

/* 选中态左侧的亮色竖条 */
.nav-indicator {
  position: absolute;
  left: 6px;
  top: 50%;
  width: 3px;
  height: 18px;
  border-radius: 2px;
  background: #7dd3fc;
  transform: translateY(-50%) scaleY(0);
  opacity: 0;
  transition: transform var(--transition-fast), opacity var(--transition-fast);
}

.nav-item--active .nav-indicator {
  transform: translateY(-50%) scaleY(1);
  opacity: 1;
}

/* 收起态只留图标，亮条会压在图标上，直接隐去 */
.sidebar--collapsed .nav-indicator {
  display: none;
}

.nav-icon {
  flex: 0 0 auto;
  font-size: 18px;
}

.nav-text {
  font-size: 14px;
  font-weight: 500;
}

.sidebar--collapsed .nav-item {
  justify-content: center;
  padding: 0;
  gap: 0;
}

/* AI 运动助手项：展开态入口在底部引导卡上，收起态平滑地展开成图标项 */
.nav-item--swap {
  max-height: 46px;
  opacity: 1;
  overflow: hidden;
  transition: background-color var(--transition-fast), color var(--transition-fast),
    padding 0.3s var(--ease-out), max-height 0.3s var(--ease-out),
    margin 0.3s var(--ease-out), transform 0.3s var(--ease-out),
    opacity 0.2s var(--ease-out);

  &.is-hidden {
    /* max-height 归零平滑收起；负外边距抵掉 .nav 的 6px 行间距，收起后不留空档 */
    max-height: 0;
    margin-bottom: -6px;
    opacity: 0;
    transform: translateX(-10px);
    pointer-events: none;
  }
}

/* 底部引导卡：用 grid-template-rows 由 1fr 过渡到 0fr，收起高度精确、不跳变 */
.sidebar-footer {
  display: grid;
  grid-template-rows: 1fr;
  padding-top: 16px;
  opacity: 1;
  transition: grid-template-rows 0.3s var(--ease-out), padding-top 0.3s var(--ease-out),
    opacity 0.2s var(--ease-out);

  > .promo {
    min-height: 0;
  }

  &.is-hidden {
    grid-template-rows: 0fr;
    padding-top: 0;
    opacity: 0;
    pointer-events: none;
  }
}

.promo {
  position: relative;
  overflow: hidden;
  padding: 16px;
  border-radius: var(--radius-lg);
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  box-shadow: 0 8px 20px rgba(2, 6, 23, 0.24);
}

.promo-glow {
  position: absolute;
  right: -40px;
  bottom: -50px;
  width: 130px;
  height: 130px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(14, 165, 233, 0.3) 0%, transparent 70%);
  pointer-events: none;
}

.promo-icon {
  font-size: 20px;
  color: #7dd3fc;
}

.promo-title {
  margin-top: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #f8fafc;
}

.promo-desc {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #94a3b8;
}

.promo-btn {
  display: inline-block;
  margin-top: 12px;
  padding: 6px 14px;
  font-size: 12px;
  font-weight: 600;
  border-radius: var(--radius-full);
  color: #fff;
  background: var(--brand-gradient);
  box-shadow: 0 4px 14px rgba(14, 165, 233, 0.28);
  transition: transform var(--transition-fast), box-shadow var(--transition-fast);

  &:hover {
    transform: translateY(-1px);
    box-shadow: 0 8px 20px rgba(14, 165, 233, 0.36);
  }
}

/* ==========================================================================
   主区域
   ========================================================================== */
.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

/* 顶部导航栏：悬浮玻璃条，不再通宽贴顶 */
.topbar {
  position: relative;
  z-index: 10;
  flex: 0 0 auto;
  height: 60px;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 0 18px;
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(233, 242, 251, 0.86) 0%, rgba(211, 227, 241, 0.82) 100%);
  border: 1px solid var(--stroke-card);
  box-shadow: var(--highlight-card), var(--shadow-e2);
  backdrop-filter: blur(18px) saturate(150%);
  -webkit-backdrop-filter: blur(18px) saturate(150%);
}

.topbar-title {
  min-width: 0;

  h1 {
    font-size: 18px;
    font-weight: 700;
    letter-spacing: -0.01em;
    color: var(--text-primary);
  }

  p {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: auto;
}

.icon-btn {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border: 1px solid #aec3d8;
  border-radius: var(--radius-md);
  background: #d5e3f2;
  color: #475569;
  font-size: 17px;
  cursor: pointer;
  box-shadow: none;
  transition: all var(--transition-fast);

  &:hover {
    color: var(--brand-primary);
    background: #e1ecf7;
    border-color: #8ea8c3;
    box-shadow: 0 4px 12px rgba(15, 23, 42, 0.06);
    transform: translateY(-1px);
  }
}

/* 折叠按钮：淡蓝底，悬停点亮 */
.icon-btn--toggle {
  color: #0284c7;
  background: rgba(14, 165, 233, 0.08);
  border: 1px solid #bae6fd;

  &:hover {
    color: #fff;
    background: var(--brand-gradient);
    box-shadow: 0 8px 20px rgba(14, 165, 233, 0.32);
    transform: translateY(-1px);
  }
}

.bell-badge {
  display: inline-flex;
}

/* 角标小圆点：换成品牌渐变，并加一圈白色描边显得精致 */
.bell-badge :deep(.el-badge__content.is-dot) {
  width: 8px;
  height: 8px;
  padding: 0;
  background: var(--brand-gradient);
  border: 2px solid #fff;
  box-shadow: 0 0 0 3px rgba(14, 165, 233, 0.12);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 44px;
  padding: 0 14px 0 5px;
  border-radius: var(--radius-full);
  border: 1px solid #aec3d8;
  background: #d5e3f2;
  cursor: pointer;
  outline: none;
  box-shadow: none;
  transition: all var(--transition-fast);

  &:hover {
    background: #e1ecf7;
    border-color: #8ea8c3;
    box-shadow: 0 4px 14px rgba(15, 23, 42, 0.06);
    transform: translateY(-1px);
  }
}

.user-avatar {
  font-weight: 700;
  color: #fff;
  background: var(--brand-gradient);
  box-shadow: 0 3px 10px rgba(14, 165, 233, 0.25);
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;

  strong {
    font-size: 13px;
    font-weight: 600;
    color: var(--text-main);
  }

  span {
    font-size: 12px;
    color: var(--text-sub);
  }
}

.user-arrow {
  font-size: 13px;
  color: var(--text-sub);
}

/* 下拉面板 */
.user-panel {
  width: 240px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  align-items: flex-start;
}

.user-panel-head {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(31, 41, 55, 0.06);
}

.logout-btn {
  width: 100%;
  margin-left: 0;
  border-radius: var(--radius-md);
}

.dropdown-empty {
  width: 236px;
  padding: 26px 20px;
  text-align: center;

  p {
    margin-top: 8px;
    font-size: 13px;
    font-weight: 600;
    color: var(--text-main);
  }

  span {
    font-size: 12px;
    color: var(--text-sub);
  }
}

.dropdown-empty-icon {
  font-size: 26px;
  color: var(--text-sub);
  opacity: 0.7;
}

/* ==========================================================================
   内容区
   ========================================================================== */
.content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 18px 10px 14px 0;
  /* 透明，让 body 的浅灰蓝底完整透出 */
  background: transparent;
}

@media (max-width: 900px) {
  /* 侧边栏脱离文档流改为抽屉浮层，内容区从而占满整宽 */
  .sidebar {
    position: fixed;
    top: 16px;
    left: 16px;
    z-index: 40;
    height: calc(100vh - 32px);
    transform: translateX(calc(-100% - 16px));
    transition: transform 0.3s ease;
  }

  .sidebar--drawer-open {
    transform: translateX(0);
    box-shadow: 0 8px 40px rgba(31, 41, 55, 0.16);
  }

  .sidebar-mask {
    position: fixed;
    inset: 0;
    z-index: 30;
    background: rgba(31, 41, 55, 0.24);
    backdrop-filter: blur(4px);
    -webkit-backdrop-filter: blur(4px);
  }

  .topbar-title p {
    display: none;
  }

  .user-meta {
    display: none;
  }

  .content {
    padding: 14px 0 0;
  }
}

@media (max-width: 600px) {
  /* 极窄屏隐藏顶栏标题，避免工具栏按钮被挤出屏幕 */
  .topbar-title {
    display: none;
  }

  .content {
    padding: 12px;
  }
}
</style>