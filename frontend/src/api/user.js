import request from '@/utils/request'

/** 登录，返回 { token, user } */
export function login(data) {
  return request.post('/user/login', data)
}

/** 注册 */
export function register(data) {
  return request.post('/user/register', data)
}

/** 当前登录用户资料 */
export function getProfile() {
  return request.get('/user/profile')
}

/** 修改资料 */
export function updateProfile(data) {
  return request.put('/user/profile', data)
}

/** 修改密码 */
export function changePassword(data) {
  return request.put('/user/password', data)
}