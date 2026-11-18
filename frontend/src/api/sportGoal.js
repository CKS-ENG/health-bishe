import request from '@/utils/request'

/** 查询全部运动目标 */
export function listGoals() {
  return request.get('/sportGoal')
}

/** 新建运动目标 */
export function createGoal(data) {
  return request.post('/sportGoal', data)
}

/** 修改运动目标 */
export function updateGoal(data) {
  return request.put('/sportGoal', data)
}

/** 重新计算目标完成度与状态 */
export function refreshGoal(id) {
  return request.put(`/sportGoal/${id}/refresh`)
}

/** 删除运动目标 */
export function deleteGoal(id) {
  return request.delete(`/sportGoal/${id}`)
}