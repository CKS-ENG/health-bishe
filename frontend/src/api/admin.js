import request from '@/utils/request'

/**
 * 管理员接口封装
 *
 * 所有路径都以 /admin 开头，后端由 AdminInterceptor 校验 ADMIN 角色，
 * 普通用户调用会被拦截并返回 code=403（错误提示由 request 拦截器统一弹出）。
 */

/* ==================== 用户管理 ==================== */

/** 用户分页列表，keyword 可选（模糊匹配用户名 / 昵称） */
export function pageUsers(params) {
  return request.get('/admin/users', { params })
}

/** 用户详情 */
export function getUserDetail(id) {
  return request.get(`/admin/users/${id}`)
}

/** 修改用户角色：role 取值 USER / ADMIN */
export function updateUserRole(id, role) {
  return request.put(`/admin/users/${id}/role`, { role })
}

/** 重置用户密码 */
export function resetUserPassword(id, newPassword) {
  return request.put(`/admin/users/${id}/password`, { newPassword })
}

/** 删除用户（后端会级联清理该用户的运动记录 / 目标 / 身体数据 / AI 记录） */
export function deleteUser(id) {
  return request.delete(`/admin/users/${id}`)
}

/* ==================== 运动项目维护 ==================== */

/** 运动项目列表（管理员版，与公开的 /sportCategory 返回结构一致） */
export function listAdminCategories() {
  return request.get('/admin/sportCategory')
}

/** 新增运动项目 */
export function createAdminCategory(data) {
  return request.post('/admin/sportCategory', data)
}

/** 修改运动项目 */
export function updateAdminCategory(id, data) {
  return request.put(`/admin/sportCategory/${id}`, data)
}

/** 删除运动项目（被运动记录引用时后端会拒绝） */
export function deleteAdminCategory(id) {
  return request.delete(`/admin/sportCategory/${id}`)
}