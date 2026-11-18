import axios from 'axios'
import { ElMessage } from 'element-plus'

import { getToken, removeToken } from '@/utils/auth'

/**
 * 全局唯一的 axios 实例
 *
 * 后端约定：HTTP 状态码恒为 200，真实业务状态码在响应体的 code 字段。
 *            成功 code = 200，失败为 400/401/403/404/405/500。
 */
const service = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

/* ------------------------------------------------------------------ *
 * 请求拦截器：自动携带 JWT Token
 * ------------------------------------------------------------------ */
service.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error),
)

/* ------------------------------------------------------------------ *
 * 401 处理：清 Token 并跳登录（动态引入 router，避免循环依赖）
 * ------------------------------------------------------------------ */
let redirecting = false

function redirectToLogin() {
  if (redirecting) return
  redirecting = true
  removeToken()
  import('@/router').then(({ default: router }) => {
    const current = router.currentRoute.value
    router
      .replace({ path: '/login', query: { redirect: current.fullPath } })
      .finally(() => {
        redirecting = false
      })
  })
}

/* ------------------------------------------------------------------ *
 * 响应拦截器：按业务 code 统一处理，成功时直接把 data 交给业务层
 * ------------------------------------------------------------------ */
service.interceptors.response.use(
  (response) => {
    const res = response.data

    // 非标准响应（如文件流）直接放行
    if (res == null || typeof res.code === 'undefined') {
      return res
    }

    if (res.code === 200) {
      return res.data
    }

    if (res.code === 401) {
      ElMessage.error(res.message || '登录状态已失效，请重新登录')
      redirectToLogin()
      return Promise.reject(new Error(res.message || '未登录'))
    }

    ElMessage.error(res.message || '请求失败')
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  (error) => {
    // 网络异常 / 超时 / 代理不可达
    const status = error?.response?.status
    let message = '网络异常，请稍后重试'

    if (status === 401) {
      message = '登录状态已失效，请重新登录'
      redirectToLogin()
    } else if (status === 403) {
      message = '没有访问权限'
    } else if (status === 404) {
      message = '请求的接口不存在'
    } else if (status >= 500) {
      message = '服务器开小差了，请稍后重试'
    } else if (error?.code === 'ECONNABORTED') {
      message = '请求超时，请稍后重试'
    }

    ElMessage.error(message)
    return Promise.reject(error)
  },
)

export default service