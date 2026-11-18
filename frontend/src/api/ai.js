import request from '@/utils/request'
import { getToken, removeToken } from '@/utils/auth'

/**
 * 流式生成接口地址
 *
 * Axios 会把整个响应体读完才交给业务层，拿不到流式分片，
 * 所以生成接口单独走原生 fetch，其余接口仍用统一的 request 实例。
 */
const STREAM_URL = {
  总结: '/api/ai/generateSummaryStream',
  分析: '/api/ai/analyzeDataStream',
}

/** 自由对话接口：需要携带提问与最近几轮上下文，单独走一个地址 */
const CHAT_URL = '/api/ai/chatStream'

/** 查询历史分析记录 */
export function getAiHistory(limit = 20) {
  return request.get('/ai/history', { params: { limit } })
}

/** 删除某条分析记录 */
export function deleteAiAnalysis(id) {
  return request.delete(`/ai/${id}`)
}

/** 把一段 SSE 原始报文解析成 { event, data } */
function parseFrame(raw) {
  let event = 'message'
  const dataLines = []
  for (const line of raw.split(/\r?\n/)) {
    if (line.startsWith('event:')) {
      event = line.slice(6).trim()
    } else if (line.startsWith('data:')) {
      // 这里不做 trim：模型分片可能以空格开头，去掉会把词间空格吃掉
      dataLines.push(line.slice(5))
    }
  }
  return { event, data: dataLines.join('\n') }
}

/**
 * 后端对 401 的返回是「HTTP 200 + code=401」（统一 Result 包装），
 * fetch 不会触发 axios 那套拦截器，所以这里手动清 Token 并回登录页
 */
function handleUnauthorized(message) {
  removeToken()
  import('@/router').then(({ default: router }) => {
    const current = router.currentRoute.value
    if (current.path !== '/login') {
      router.replace({ path: '/login', query: { redirect: current.fullPath } })
    }
  })
  return new Error(message || '登录状态已失效，请重新登录')
}

/**
 * 发起一次流式 POST 请求并解析 SSE 响应
 *
 * 后端 SSE 事件约定：delta = 增量文本，done = 落库记录 id，error = 错误提示。
 * 报告生成与自由对话共用这条链路，区别只在请求地址与请求体。
 *
 * @param {string} url 接口地址
 * @param {object|null} body 请求体；为 null 时不带 body（后端接口无入参）
 * @param {object} handlers
 * @param {(text: string) => void} handlers.onDelta 每收到一段增量文本回调一次
 * @param {AbortSignal} [handlers.signal] 用于超时 / 中断请求
 * @returns {Promise<number|null>} 落库后的记录 id
 */
async function postSse(url, body, { onDelta, signal } = {}) {
  const token = getToken()
  const response = await fetch(url, {
    method: 'POST',
    headers: {
      Accept: 'text/event-stream',
      ...(body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
    signal,
  })

  // 生成失败时后端不会返回 SSE，而是返回 JSON，必须先看 Content-Type 再决定怎么读
  const contentType = response.headers.get('content-type') || ''
  if (!contentType.includes('text/event-stream')) {
    const text = await response.text()
    let code = 0
    let message = ''
    try {
      const parsed = JSON.parse(text)
      code = parsed?.code ?? 0
      message = parsed?.message || ''
    } catch {
      message = ''
    }
    if (code === 401) {
      throw handleUnauthorized(message)
    }
    throw new Error(message || 'AI 响应失败，请稍后重试')
  }

  if (!response.body) {
    throw new Error('当前浏览器不支持流式响应，请更换 Chrome / Edge 后再试')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  let recordId = null

  /** 处理一个完整 SSE 帧；error 帧直接抛出，交给上层统一收口 */
  const dispatch = (frame) => {
    if (frame.event === 'delta') {
      if (frame.data) onDelta?.(frame.data)
    } else if (frame.event === 'done') {
      recordId = Number(frame.data) || null
    } else if (frame.event === 'error') {
      throw new Error(frame.data || 'AI 响应失败，请稍后重试')
    }
  }

  let consumed = false

  try {
    for (;;) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })

      // SSE 帧之间以空行分隔，可能一次到达多个帧，也可能半帧被切断
      let index = buffer.search(/\r?\n\r?\n/)
      while (index !== -1) {
        const separator = buffer.slice(index).match(/^\r?\n\r?\n/)[0]
        dispatch(parseFrame(buffer.slice(0, index)))
        buffer = buffer.slice(index + separator.length)
        index = buffer.search(/\r?\n\r?\n/)
      }
    }
    // 收尾：把解码器里可能残留的半个多字节字符冲出来
    buffer += decoder.decode()
    if (buffer.trim()) {
      dispatch(parseFrame(buffer))
    }
    consumed = true
  } finally {
    // 正常读完时连接已由服务端关闭，此时再 cancel 会让浏览器把这条请求记成 net::ERR_ABORTED；
    // 只有中途抛出（error 帧 / 主动中断）才需要主动断开
    if (!consumed) {
      reader.cancel().catch(() => {})
    }
  }

  return recordId
}

/**
 * 流式生成一份报告
 *
 * @param {'总结'|'分析'} type 生成类型
 * @returns {Promise<number|null>} 落库后的记录 id
 */
export function streamGenerate(type, handlers) {
  return postSse(STREAM_URL[type] || STREAM_URL['总结'], null, handlers)
}

/**
 * 流式自由对话：模型会结合当前用户的真实运动数据回答
 *
 * @param {string} question 本轮提问
 * @param {Array<{role: string, content: string}>} history 最近几轮对话（旧 -> 新）
 * @returns {Promise<number|null>} 落库后的记录 id
 */
export function streamChat(question, history, handlers) {
  return postSse(CHAT_URL, { question, history }, handlers)
}