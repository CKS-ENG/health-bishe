import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'

import { useUserStore } from '@/stores/user'
import { getToken } from '@/utils/auth'

/**
 * 侧边栏菜单 = 业务子路由，单一数据源，Layout 直接复用。
 * meta.title 同时用于浏览器标题、顶栏标题、面包屑。
 */
export const menuRoutes = [
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('@/views/Dashboard.vue'),
    meta: { title: '首页看板', icon: 'Odometer' },
  },
  {
    path: '/bodyInfo',
    name: 'BodyInfo',
    component: () => import('@/views/BodyInfo.vue'),
    meta: { title: '身体数据', icon: 'User' },
  },
  {
    path: '/sportRecord',
    name: 'SportRecord',
    component: () => import('@/views/SportRecord.vue'),
    meta: { title: '运动打卡', icon: 'Timer' },
  },
  {
    path: '/sportGoal',
    name: 'SportGoal',
    component: () => import('@/views/SportGoal.vue'),
    meta: { title: '运动目标', icon: 'Aim' },
  },
  {
    path: '/stats',
    name: 'Stats',
    component: () => import('@/views/Stats.vue'),
    meta: { title: '数据统计', icon: 'TrendCharts' },
  },
  {
    path: '/aiAssistant',
    name: 'AiAssistant',
    component: () => import('@/views/AiAssistant.vue'),
    meta: { title: 'AI 运动助手', icon: 'MagicStick' },
  },
  // meta.admin 为 true 的路由会单独归入侧边栏「管理后台」分组，且仅管理员可见
  {
    path: '/admin/users',
    name: 'AdminUsers',
    component: () => import('@/views/AdminUsers.vue'),
    meta: { title: '用户管理', icon: 'UserFilled', admin: true },
  },
  {
    path: '/admin/sportCategory',
    name: 'AdminSportCategory',
    component: () => import('@/views/AdminSportCategory.vue'),
    meta: { title: '运动项目维护', icon: 'Management', admin: true },
  },
]

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Login.vue'),
    meta: { title: '注册', public: true },
  },
  {
    path: '/',
    component: () => import('@/layout/Layout.vue'),
    redirect: '/dashboard',
    children: menuRoutes,
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

/* 全局前置守卫：未登录一律拦到登录页；管理员页面额外校验角色 */
router.beforeEach(async (to) => {
  document.title = to.meta?.title
    ? `${to.meta.title} · 个人健康运动管理平台`
    : '个人健康运动管理平台'

  const hasToken = !!getToken()

  if (to.meta?.public) {
    // 登录 / 注册页始终放行：已登录用户也可能要切换账号或注册新账号，
    // 手输 /login 不应被强制弹回首页（业务页之间的跳转不受影响）
    return true
  }

  if (!hasToken) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  if (to.meta?.admin) {
    const userStore = useUserStore()
    // 直接深链进管理员页时资料还没加载，先补齐再判定角色，否则会误判为普通用户
    if (!userStore.userInfo) {
      try {
        await userStore.fetchProfile()
      } catch {
        return { path: '/login', query: { redirect: to.fullPath } }
      }
    }
    if (!userStore.isAdmin) {
      ElMessage.error('仅管理员可访问该页面')
      return '/dashboard'
    }
  }

  return true
})

export default router