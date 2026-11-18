/**
 * Token 本地存储读写（request 拦截器 / 路由守卫 / user store 共用）
 */
const TOKEN_KEY = 'health_token'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken() {
  localStorage.removeItem(TOKEN_KEY)
}