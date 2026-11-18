import request from '@/utils/request'

/** 总览：总次数 / 总时长 / 总距离 / 总消耗 */
export function getOverview() {
  return request.get('/stats/overview')
}

/** 运动趋势，type: week | month，limit: 返回最近几个周期 */
export function getTrend(params) {
  return request.get('/stats/trend', { params })
}

/** 运动项目分布 */
export function getCategory() {
  return request.get('/stats/category')
}

/** 按天聚合的打卡频率（日历热力图用），仅返回有记录的日期 */
export function getDaily(days = 90) {
  return request.get('/stats/daily', { params: { days } })
}