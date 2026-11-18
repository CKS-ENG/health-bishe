import request from '@/utils/request'

/** 运动项目列表（公开接口） */
export function listCategories() {
  return request.get('/sportCategory')
}

/** 按 id 查询运动项目 */
export function getCategory(id) {
  return request.get(`/sportCategory/${id}`)
}