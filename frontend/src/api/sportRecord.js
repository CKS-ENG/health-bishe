import request from '@/utils/request'

/**
 * 分页查询运动记录
 * @param {{ startDate?: string, endDate?: string, pageNo?: number, pageSize?: number }} params
 */
export function pageRecords(params) {
  return request.get('/sportRecord', { params })
}

/** 新增运动打卡 */
export function addRecord(data) {
  return request.post('/sportRecord', data)
}

/** 修改运动记录 */
export function updateRecord(data) {
  return request.put('/sportRecord', data)
}

/** 删除运动记录 */
export function deleteRecord(id) {
  return request.delete(`/sportRecord/${id}`)
}