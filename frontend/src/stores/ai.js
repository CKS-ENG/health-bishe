import { computed, reactive, ref } from 'vue'
import { acceptHMRUpdate, defineStore } from 'pinia'

import { deleteAiAnalysis, getAiHistory, streamChat, streamGenerate } from '@/api/ai'

/** 历史记录拉取条数 */
const HISTORY_LIMIT = 20

/** 对话类型标识：与后端 TYPE_CHAT 保持一致 */
const TYPE_CHAT = '对话'

/** 对话最多携带的历史消息条数（含用户与助手），与后端上限呼应 */
const CHAT_CONTEXT_MESSAGES = 8

/** 流式静默超时：这么久没有任何增量就判定连接已断（已关闭深度思考，首字通常 1 ~ 2 秒） */
const SILENCE_TIMEOUT = 60000

/** 前端自增 id，给每个回合一个稳定的 key（后端 id 落库后才会变化） */
let roundSeed = 0

/**
 * AI 运动助手页状态
 *
 * 后端有「单轮生成」与「自由对话」两类流式接口，前端统一建模成**对话回合**：
 * 右侧是用户提问，左侧是 AI 回复。报告类快捷入口本质上就是一次固定提问。
 *
 * 回合状态流转：pending（等待首字） -> typing（流式吐字中） -> done / error
 */
export const useAiStore = defineStore('ai', () => {
  /* ------------------------------ state ------------------------------ */
  /** 对话回合，按时间从旧到新排列 */
  const rounds = ref([])
  const historyLoading = ref(false)
  const historyError = ref('')
  /** 正在生成的类型：'总结' | '分析' | ''（空串 = 空闲） */
  const generating = ref('')
  /** 当前高亮的记录 id */
  const activeId = ref(null)
  /** 在途的流式请求控制器（普通变量，不参与响应式；仅用于离开页面时中断） */
  let activeController = null
  /** 本次生成是否被用户主动取消，用于区分「超时」和「取消」 */
  let cancelledByUser = false

  /* ------------------------------ getters ------------------------------ */
  /** 已落库的报告份数（不含正在生成 / 生成失败的临时回合） */
  const reportCount = computed(() => rounds.value.filter((item) => item.id != null).length)
  const isBusy = computed(() => !!generating.value)

  /* ------------------------------ helpers ------------------------------ */
  /** 本地时间字符串 yyyy-MM-dd HH:mm:ss，用于给「正在生成」的临时回合打时间戳 */
  function nowText() {
    const d = new Date()
    const pad = (n) => String(n).padStart(2, '0')
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(
      d.getHours(),
    )}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
  }

  /** 后端记录 -> 对话回合 */
  function toRound(item) {
    const type = item?.analysisType || '总结'
    return reactive({
      uid: `r${++roundSeed}`,
      id: item?.id ?? null,
      type,
      // 报告类记录没有提问字段，用固定文案补齐；对话类记录始终带有原始提问
      question: item?.question || (type === TYPE_CHAT ? '（历史提问未记录）' : `生成「运动${type}」`),
      content: item?.content || '',
      source: item?.source || '',
      createdAt: item?.createdAt || '',
      status: 'done',
      error: '',
    })
  }

  /* ------------------------------ actions ------------------------------ */
  /** 拉取历史记录；后端按时间倒序返回，这里翻转成对话顺序（旧 -> 新） */
  async function loadHistory() {
    historyLoading.value = true
    historyError.value = ''
    try {
      const data = await getAiHistory(HISTORY_LIMIT)
      const list = Array.isArray(data) ? data : []
      rounds.value = list.map(toRound).reverse()
      activeId.value = rounds.value.length ? rounds.value[rounds.value.length - 1].id : null
    } catch (err) {
      rounds.value = []
      historyError.value = err?.message || '历史记录加载失败'
    } finally {
      historyLoading.value = false
    }
  }

  /**
   * 流式请求的公共骨架：追加回合 -> 打字机吐字 -> 收尾落状态
   *
   * 报告生成与自由对话只有「请求怎么发」这一处不同，故把请求动作作为参数传入，其余完全共用。
   *
   * 大模型的增量先入 backlog，再由 requestAnimationFrame 逐帧吐到 round.content。
   * 原因是后端一个 TCP 分片里可能塞了几十个字，若直接整体赋值就变成「一段一段蹦」，
   * 只有按帧吐字才是真正的打字机手感。
   */
  async function runStream({ type, question, send }) {
    if (generating.value) return null

    const round = reactive({
      uid: `r${++roundSeed}`,
      id: null,
      type,
      question,
      content: '',
      source: '',
      createdAt: nowText(),
      status: 'pending',
      error: '',
    })
    rounds.value.push(round)
    generating.value = type

    /** 已收到但还没吐出的文本 */
    let backlog = ''
    /** 流是否已结束：让打字机知道什么时候可以收工 */
    let streamClosed = false
    let frameId = 0

    const typewriter = new Promise((resolve) => {
      const step = () => {
        if (backlog) {
          // 积压越多吐得越快：既保留逐字的手感，又不会越落越远
          const size = backlog.length > 400 ? 8 : backlog.length > 150 ? 4 : 2
          round.content += backlog.slice(0, size)
          backlog = backlog.slice(size)
        }
        if (streamClosed && !backlog) {
          frameId = 0
          resolve()
          return
        }
        frameId = requestAnimationFrame(step)
      }
      frameId = requestAnimationFrame(step)
    })

    const controller = new AbortController()
    activeController = controller
    cancelledByUser = false
    let watchdog = 0
    const keepAlive = () => {
      clearTimeout(watchdog)
      watchdog = setTimeout(() => controller.abort(), SILENCE_TIMEOUT)
    }

    let recordId = null
    let failure = null

    try {
      keepAlive()
      recordId = await send({
        signal: controller.signal,
        onDelta: (text) => {
          keepAlive()
          if (round.status === 'pending') round.status = 'typing'
          backlog += text
        },
      })
    } catch (err) {
      failure = err
      // 已经断流就别再慢慢打字了：残留文本一次性补齐后直接收尾
      round.content += backlog
      backlog = ''
    } finally {
      streamClosed = true
      clearTimeout(watchdog)
      if (activeController === controller) activeController = null
      await typewriter
      generating.value = ''
    }

    if (failure) {
      round.status = 'error'
      round.error = cancelledByUser
        ? '已取消生成'
        : failure?.name === 'AbortError'
          ? 'AI 响应超时，请稍后重试'
          : failure?.message || 'AI 响应失败，请稍后重试'
      return null
    }

    if (!round.content.trim()) {
      round.status = 'error'
      round.error = 'AI 未返回有效内容，请稍后重试'
      return null
    }

    round.id = recordId
    round.source = 'ai'
    round.status = 'done'
    activeId.value = recordId
    return round
  }

  /**
   * 生成一份报告（运动总结 / 数据分析）
   *
   * 保留原有快捷入口：本质上是替用户发出一条固定提问，行为与改造前完全一致。
   */
  function generateStream(type) {
    return runStream({
      type,
      question: `生成「运动${type}」`,
      send: (handlers) => streamGenerate(type, handlers),
    })
  }

  /**
   * 自由对话：模型会结合该用户的真实运动数据回答
   *
   * 上下文只带已完成的历史回合；刚追加进来、还在生成中的回合会被自动跳过。
   */
  function chatStream(question) {
    return runStream({
      type: TYPE_CHAT,
      question,
      send: (handlers) => streamChat(question, historyContext(), handlers),
    })
  }

  /** 组装多轮上下文：跳过失败与生成中的回合，并按消息条数截断 */
  function historyContext() {
    const turns = []
    for (const round of rounds.value) {
      if (round.status !== 'done' || !round.content.trim()) continue
      if (round.question) turns.push({ role: 'user', content: round.question })
      turns.push({ role: 'assistant', content: round.content })
    }
    return turns.slice(-CHAT_CONTEXT_MESSAGES)
  }

  /** 重新发起失败的回合：先移除失败气泡，再按原类型重发（对话则带着原提问重问） */
  async function retry(round) {
    const { type, question } = round
    dismiss(round)
    return type === TYPE_CHAT ? chatStream(question) : generateStream(type)
  }

  /**
   * 中断在途的流式请求（离开页面时调用）
   *
   * 后端生成跑在独立的异步线程里，断开连接不影响它继续调用模型并落库，
   * 所以中断只是不再往这个已经离开的页面推数据。
   */
  function cancelGeneration() {
    if (!activeController) return
    cancelledByUser = true
    activeController.abort()
  }

  /** 删除一条已落库的记录（侧边栏与对话中同步移除） */
  async function remove(id) {
    await deleteAiAnalysis(id)
    rounds.value = rounds.value.filter((item) => item.id !== id)
    if (activeId.value === id) {
      activeId.value = rounds.value.length ? rounds.value[rounds.value.length - 1].id : null
    }
  }

  /** 仅从前端移除失败的临时回合（后端本就没有这条记录） */
  function dismiss(round) {
    rounds.value = rounds.value.filter((item) => item !== round)
  }

  function setActive(id) {
    activeId.value = id
  }

  return {
    rounds,
    historyLoading,
    historyError,
    generating,
    activeId,
    reportCount,
    isBusy,
    loadHistory,
    generateStream,
    chatStream,
    retry,
    cancelGeneration,
    remove,
    dismiss,
    setActive,
  }
})

/**
 * 热更新时重建 store
 *
 * 没有这段时，改本文件后 vite 只会热替换 .vue 模板，内存里仍是改造前的旧 store，
 * 于是「模板读 round.question、旧 store 却没有这个字段」，气泡只剩时间戳。
 */
if (import.meta.hot) {
  import.meta.hot.accept(acceptHMRUpdate(useAiStore, import.meta.hot))
}