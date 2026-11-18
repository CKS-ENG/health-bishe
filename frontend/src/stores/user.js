import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { getProfile, login as loginApi } from '@/api/user'
import { getToken, removeToken, setToken } from '@/utils/auth'

/**
 * 用户状态：Token + 当前用户资料
 */
export const useUserStore = defineStore('user', () => {
  const token = ref(getToken())
  const userInfo = ref(null)

  const isLogin = computed(() => !!token.value)
  const displayName = computed(
    () => userInfo.value?.nickname || userInfo.value?.username || '未登录',
  )
  const isAdmin = computed(() => userInfo.value?.role === 'ADMIN')

  /** 登录并保存 Token */
  async function login(form) {
    const data = await loginApi(form)
    token.value = data.token
    userInfo.value = data.user
    setToken(data.token)
    return data.user
  }

  /** 拉取（或刷新）当前用户资料，失败时视为登录失效 */
  async function fetchProfile() {
    if (!token.value) return null
    const data = await getProfile()
    userInfo.value = data
    return data
  }

  /** 退出登录 */
  function logout() {
    token.value = ''
    userInfo.value = null
    removeToken()
  }

  return { token, userInfo, isLogin, displayName, isAdmin, login, fetchProfile, logout }
})