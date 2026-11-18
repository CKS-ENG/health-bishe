import request from '@/utils/request'

/** 查询当前用户全部身体信息（按记录日期倒序） */
export function listBodyInfo() {
  return request.get('/bodyInfo')
}

/** 按 id 查询身体信息详情 */
export function getBodyInfo(id) {
  return request.get(`/bodyInfo/${id}`)
}

/** 新增身体信息（BMI 由后端自动计算） */
export function addBodyInfo(data) {
  return request.post('/bodyInfo', data)
}

/** 修改身体信息（BMI 会重新计算） */
export function updateBodyInfo(data) {
  return request.put('/bodyInfo', data)
}

/** 删除身体信息 */
export function deleteBodyInfo(id) {
  return request.delete(`/bodyInfo/${id}`)
}