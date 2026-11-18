<template>
  <div class="ai-page">
    <!-- ==================== 页头 ==================== -->
    <header class="page-header ai-head animate-up">
      <div>
        <h2 class="page-title">AI 运动助手</h2>
        <p class="page-subtitle">基于近 30 天的身体数据与运动记录，为你提供总结、分析与个性化建议，也可直接向我提问</p>
      </div>
      <div class="head-badge">
        <el-icon><MagicStick /></el-icon>
        <span>已保存 {{ reportCount }} 条记录</span>
      </div>
    </header>

    <!-- ==================== 主体 ==================== -->
    <section class="ai-grid">
      <!-- ---------------- 对话区 ---------------- -->
      <div class="app-card chat-card animate-up" style="animation-delay: 120ms">
        <div ref="scrollRef" class="chat-scroll">
          <!-- 开场白：保证首屏永远不是一片白板 -->
          <div class="msg msg--ai">
            <span class="avatar avatar--ai">
              <el-icon><Lightning /></el-icon>
            </span>
            <div class="bubble bubble--ai bubble--welcome">
              <p class="welcome-title">你好，我是你的 AI 运动助手</p>
              <p class="welcome-text">
                我可以读取你近 30 天的运动记录与身体数据。你可以直接在下方提问，
                也可以一键生成运动总结或数据分析报告，每次结果都会自动保存到右侧历史记录。
              </p>
              <ul class="welcome-list">
                <li>自由对话：直接提问，我会结合你的真实数据回答并给建议</li>
                <li>运动总结：复盘次数、时长、距离与热量</li>
                <li>数据分析：结合身体数据给出可执行建议</li>
              </ul>
            </div>
          </div>

          <!-- 历史记录加载中 -->
          <template v-if="historyLoading">
            <div v-for="n in 2" :key="`sk-${n}`" class="msg msg--ai">
              <span class="avatar avatar--ai">
                <el-icon><Lightning /></el-icon>
              </span>
              <div class="bubble bubble--ai bubble--loading">
                <el-skeleton animated :rows="4" />
              </div>
            </div>
          </template>

          <!-- 历史记录加载失败 -->
          <div v-else-if="historyError" class="chat-error">
            <el-icon><WarningFilled /></el-icon>
            <div>
              <p>{{ historyError }}</p>
              <span>历史记录拉取失败，不影响重新生成</span>
            </div>
            <el-button size="small" round @click="aiStore.loadHistory()">重新加载</el-button>
          </div>

          <!-- 对话回合：一次生成 = 一问一答 -->
          <template v-for="round in rounds" :key="round.uid">
            <!-- 用户提问气泡（右侧） -->
            <div class="msg msg--user">
              <div class="bubble bubble--user">
                <p>{{ round.question }}</p>
                <span class="msg-time">{{ formatTime(round.createdAt) }}</span>
              </div>
              <span class="avatar avatar--user">{{ userInitial }}</span>
            </div>

            <!-- AI 回复气泡（左侧） -->
            <div :ref="(el) => setRoundRef(el, round)" class="msg msg--ai">
              <span
                class="avatar avatar--ai"
                :class="{ 'avatar--thinking': round.status === 'pending' || round.status === 'typing' }"
              >
                <el-icon><Lightning /></el-icon>
              </span>

              <!-- 等待首字：已关闭深度思考，正常 1 ~ 2 秒内出首字，保留一个短暂等待态兜底 -->
              <div v-if="round.status === 'pending'" class="bubble bubble--ai bubble--pending">
                <div class="typing"><i /><i /><i /></div>
                <p class="pending-title">{{ pendingText(round) }}</p>
                <span class="pending-desc">首字约需 1 ~ 2 秒，之后会逐字流式输出</span>
              </div>

              <!-- 正在流式输出：Markdown 实时渲染 + 光标闪烁 -->
              <div v-else-if="round.status === 'typing'" class="bubble bubble--ai bubble--typing">
                <div class="bubble-head">
                  <div class="bubble-meta">
                    <strong>{{ roundMeta(round) }}</strong>
                    <span>{{ formatTime(round.createdAt) }}</span>
                  </div>
                  <span class="streaming-tag"><i />流式输出中</span>
                </div>
                <!-- eslint-disable-next-line vue/no-v-html -->
                <div class="md-body md-body--typing" v-html="renderMarkdown(round.content, true)" />
              </div>

              <!-- 生成失败 -->
              <div v-else-if="round.status === 'error'" class="bubble bubble--ai bubble--error">
                <el-icon class="error-icon"><WarningFilled /></el-icon>
                <div class="error-body">
                  <p>{{ round.error }}</p>
                  <span>可以重新发起一次</span>
                </div>
                <div class="error-actions">
                  <el-button size="small" round type="primary" @click="handleRetry(round)">
                    重新尝试
                  </el-button>
                  <el-button size="small" text @click="aiStore.dismiss(round)">忽略</el-button>
                </div>
              </div>

              <!-- 生成成功：Markdown 渲染 -->
              <div
                v-else
                class="bubble bubble--ai"
                :class="{ 'bubble--active': activeId === round.id }"
              >
                <div class="bubble-head">
                  <div class="bubble-meta">
                    <strong>{{ roundMeta(round) }}</strong>
                    <span>{{ formatTime(round.createdAt) }}</span>
                  </div>
                  <div class="bubble-tools">
                    <el-tag :type="sourceTag(round.source)" size="small" effect="light" round>
                      {{ sourceLabel(round.source) }}
                    </el-tag>
                    <el-button text :icon="CopyDocument" @click="handleCopy(round.content)">
                      复制
                    </el-button>
                  </div>
                </div>

                <!-- eslint-disable-next-line vue/no-v-html -->
                <div class="md-body" v-html="renderMarkdown(round.content)" />

                <p class="bubble-note">
                  <el-icon><InfoFilled /></el-icon>
                  本结果由 AI 生成，仅供参考，不构成医疗建议
                </p>
              </div>
            </div>
          </template>
        </div>

        <!-- ---------------- 提问 / 生成入口 ---------------- -->
        <footer class="composer">
          <div class="composer-input">
            <el-input
              v-model="draft"
              type="textarea"
              resize="none"
              :rows="1"
              :autosize="{ minRows: 1, maxRows: 4 }"
              maxlength="500"
              placeholder="想知道今天怎么练？直接问我…"
              @keydown.enter.exact="handleEnter"
            />
            <el-button
              class="send-btn"
              type="primary"
              :loading="generating === TYPE_CHAT"
              :disabled="isBusy || !draft.trim()"
              @click="handleSend"
            >
              <el-icon v-if="generating !== TYPE_CHAT"><Promotion /></el-icon>
            </el-button>
          </div>

          <div class="composer-bar">
            <div class="composer-hint">
              <el-icon><InfoFilled /></el-icon>
              <span>Enter 发送，Shift + Enter 换行；结果会自动保存到历史记录</span>
            </div>
            <div class="composer-actions">
              <el-button
                class="action-btn action-btn--summary"
                type="primary"
                :loading="generating === '总结'"
                :disabled="isBusy && generating !== '总结'"
                @click="handleGenerate('总结')"
              >
                <el-icon v-if="generating !== '总结'"><Document /></el-icon>
                {{ generating === '总结' ? '生成中…' : '生成运动总结' }}
              </el-button>
              <el-button
                class="action-btn action-btn--analysis"
                type="primary"
                :loading="generating === '分析'"
                :disabled="isBusy && generating !== '分析'"
                @click="handleGenerate('分析')"
              >
                <el-icon v-if="generating !== '分析'"><DataAnalysis /></el-icon>
                {{ generating === '分析' ? '生成中…' : '生成数据分析' }}
              </el-button>
            </div>
          </div>
        </footer>
      </div>

      <!-- ---------------- 历史记录 ---------------- -->
      <aside class="app-card history-card animate-up" style="animation-delay: 180ms">
        <header class="section-head">
          <div>
            <h3>历史记录</h3>
            <span>最近 {{ reportCount }} 条记录</span>
          </div>
          <el-button text :icon="Refresh" :loading="historyLoading" @click="aiStore.loadHistory()">
            刷新
          </el-button>
        </header>

        <el-skeleton v-if="historyLoading && !reportCount" :rows="5" animated />

        <ul v-else-if="reportCount" class="history-list">
          <li
            v-for="item in historyItems"
            :key="item.id"
            class="history-item"
            :class="{ 'history-item--active': activeId === item.id }"
            @click="handleSelect(item)"
          >
            <span class="history-icon" :style="historyIconStyle(item)">
              <el-icon>
                <component :is="historyIcon(item.type)" />
              </el-icon>
            </span>
            <div class="history-body">
              <div class="history-meta">
                <strong>{{ roundMeta(item) }}</strong>
                <el-tag :type="sourceTag(item.source)" size="small" effect="plain" round>
                  {{ sourceLabel(item.source) }}
                </el-tag>
              </div>
              <!-- 悬浮时展开：这条记录对应的提问 / 生成指令 -->
              <div v-if="item.question" class="history-question">
                <span class="history-question-label">
                  {{ item.type === TYPE_CHAT ? '我的提问' : '生成指令' }}
                </span>
                <p>{{ item.question }}</p>
              </div>

              <p v-if="item.type !== TYPE_CHAT" class="history-excerpt">
                {{ excerpt(historySource(item)) }}
              </p>
              <span class="history-time">
                <el-icon><Clock /></el-icon>
                {{ formatTime(item.createdAt) }}
              </span>
            </div>
            <el-button
              class="history-delete"
              text
              :icon="Delete"
              title="删除该记录"
              @click.stop="handleDelete(item)"
            />
          </li>
        </ul>

        <!-- 空状态：不用白板，给一句行动指引 -->
        <div v-else class="history-empty">
          <div class="history-empty-art"><i /><i /><i /></div>
          <p>还没有记录</p>
          <span>在下方输入问题，或点击「生成运动总结」开始第一次对话</span>
        </div>
      </aside>
    </section>

    <!-- ==================== 免责声明（页面最底部） ==================== -->
    <section class="app-card disclaimer animate-up" style="animation-delay: 60ms">
      <el-icon class="disclaimer-icon"><WarningFilled /></el-icon>
      <p>
        本结果由 AI 生成，仅供参考，不构成医疗建议。若身体出现不适，请及时咨询专业医生或医疗机构。
      </p>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { CopyDocument, Delete, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import MarkdownIt from 'markdown-it'
import { storeToRefs } from 'pinia'

import { useAiStore } from '@/stores/ai'
import { useUserStore } from '@/stores/user'

/* ==========================================================================
   Markdown 渲染
   html: false —— 不解析原始 HTML，避免模型输出里的标签被直接执行
   ========================================================================== */
const md = new MarkdownIt({ html: false, linkify: true, breaks: true })

/** 渲染结果缓存上限：流式逐帧渲染会产生大量中间态，不设上限会一直膨胀 */
const MD_CACHE_MAX = 120
const mdCache = new Map()

/**
 * 渲染 Markdown
 *
 * @param {string} content Markdown 原文
 * @param {boolean} typing 是否处于流式输出中（是则在文末挂一个闪烁光标）
 */
function renderMarkdown(content, typing = false) {
  if (!content) return ''
  let html = md.render(content)

  if (typing) {
    html = withCaret(html)
  }

  // 只在「非流式」结果上做缓存：流式中间态几乎没有复用价值，缓存它们纯属浪费内存
  if (!typing) {
    if (mdCache.size >= MD_CACHE_MAX) {
      mdCache.delete(mdCache.keys().next().value)
    }
    mdCache.set(content, html)
  }
  return html
}

/**
 * 把光标插到最后一个块级闭合标签**内部**，
 * 这样光标会紧跟在最后一个字后面，而不是独占新的一行。
 */
function withCaret(html) {
  const caret = '<span class="caret"></span>'
  return html.replace(
    /<\/(p|li|h[1-6]|td|th|blockquote|pre|div)>(\s*)$/,
    `${caret}</$1>$2`,
  )
}

/* ==========================================================================
   状态
   ========================================================================== */
const aiStore = useAiStore()
const { rounds, historyLoading, historyError, generating, activeId, reportCount, isBusy } =
  storeToRefs(aiStore)

const userStore = useUserStore()
const userInitial = computed(() => {
  const name = userStore.displayName
  return name && name !== '未登录' ? name.charAt(0).toUpperCase() : '我'
})

const scrollRef = ref(null)
/** 记录每个回合的 DOM，用于点击历史时滚动定位 */
const roundEls = new Map()

function setRoundRef(el, round) {
  if (el) {
    roundEls.set(round, el)
  } else {
    roundEls.delete(round)
  }
}

/* ==========================================================================
   展示辅助
   ========================================================================== */
/** 对话类型标识：与 store / 后端保持一致 */
const TYPE_CHAT = '对话'

/**
 * 历史记录列表：只取已落库的回合，并按时间倒序（最新在最上面）
 *
 * 注意不能改 store 里 rounds 的顺序 —— 那是对话区，必须保持时间正序（旧的在上、新消息往下追加）。
 * 这里单独派生一份倒序列表，只服务于右侧历史面板。
 */
const historyItems = computed(() =>
  rounds.value.filter((row) => row.id != null).reverse(),
)

function sourceLabel(source) {
  return source === 'ai' ? 'AI 生成' : '本地降级'
}

function sourceTag(source) {
  return source === 'ai' ? 'success' : 'warning'
}

/** 气泡与历史条目的标题：报告显示「运动总结」，对话显示「AI 回答」 */
function roundMeta(item) {
  return item.type === TYPE_CHAT ? 'AI 回答' : `运动${item.type}`
}

/** 等待首字时的提示语，对话场景强调会结合真实数据 */
function pendingText(round) {
  return round.type === TYPE_CHAT
    ? 'AI 正在结合你的运动数据思考…'
    : 'AI 正在分析你的近 30 天运动数据…'
}

/** 历史条目图标：对话用聊天气泡，与两类报告区分开 */
function historyIcon(type) {
  if (type === TYPE_CHAT) return 'ChatDotRound'
  return type === '分析' ? 'DataAnalysis' : 'Document'
}

/** 历史条目摘要：对话展示用户提问，报告展示正文开头 */
function historySource(item) {
  return item.type === TYPE_CHAT ? item.question : item.content
}

function historyIconStyle(item) {
  if (item.type === TYPE_CHAT) {
    return { background: 'rgba(34, 211, 238, 0.14)', color: 'var(--accent-cyan)' }
  }
  return item.type === '分析'
    ? { background: 'var(--accent-blue-soft)', color: 'var(--accent-blue)' }
    : { background: 'var(--brand-primary-soft)', color: 'var(--brand-primary)' }
}

/** 2026-10-10 11:20:00 -> 10-10 11:20 */
function formatTime(time) {
  if (!time) return ''
  const text = String(time).replace('T', ' ')
  const match = text.match(/^(\d{4})-(\d{2})-(\d{2})[ ](\d{2}:\d{2})/)
  return match ? `${match[2]}-${match[3]} ${match[4]}` : text
}

/** 去掉 Markdown 标记，取前若干字作为列表摘要 */
function excerpt(content) {
  if (!content) return ''
  const plain = String(content)
    .replace(/[#*_>`~\-|]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  return plain.length > 58 ? `${plain.slice(0, 58)}…` : plain
}

/* ==========================================================================
   滚动
   ========================================================================== */
/** 当前滚动动画的 rAF 句柄，重复触发时先取消上一段 */
let scrollRaf = 0

/**
 * 自定义缓动滚动：原生 scrollIntoView 的动画曲线由浏览器决定，
 * 长距离跳转时忽快忽慢，这里统一用 easeInOutCubic，切换历史记录更平缓
 */
function smoothScrollTo(container, targetTop, duration = 620) {
  const max = container.scrollHeight - container.clientHeight
  const to = Math.max(0, Math.min(targetTop, max))
  const from = container.scrollTop
  const distance = to - from
  if (Math.abs(distance) < 2) return

  cancelAnimationFrame(scrollRaf)
  const startTime = performance.now()

  const step = (now) => {
    const progress = Math.min(1, (now - startTime) / duration)
    // easeInOutCubic：起步轻、收尾慢
    const eased =
      progress < 0.5
        ? 4 * progress * progress * progress
        : 1 - Math.pow(-2 * progress + 2, 3) / 2
    container.scrollTop = from + distance * eased
    if (progress < 1) scrollRaf = requestAnimationFrame(step)
  }

  scrollRaf = requestAnimationFrame(step)
}

/**
 * 滚动到底部
 *
 * @param {boolean} force 强制跟随；不传时仅当用户本就停在底部附近才跟随，
 *                        否则向上翻阅历史会被流式输出不断拽回底部
 */
function scrollToBottom(force = false) {
  const el = scrollRef.value
  const nearBottom = !el || el.scrollHeight - el.scrollTop - el.clientHeight < 120
  if (!force && !nearBottom) return
  // 流式跟随优先，打断进行中的历史定位动画
  cancelAnimationFrame(scrollRaf)
  nextTick(() => {
    const node = scrollRef.value
    if (node) node.scrollTop = node.scrollHeight
  })
}

function handleSelect(item) {
  aiStore.setActive(item.id)
  const el = roundEls.get(item)
  const container = scrollRef.value
  if (!el || !container) return

  // 让目标气泡垂直居中：用相对容器的实际位置计算，避免 offsetParent 差异
  const box = container.getBoundingClientRect()
  const target = el.getBoundingClientRect()
  const top =
    container.scrollTop + (target.top - box.top) - (container.clientHeight - target.height) / 2
  smoothScrollTo(container, top)
}

// 新增回合 / 状态流转 / 流式吐字都要把视图跟到最新
watch(
  () => {
    const last = rounds.value[rounds.value.length - 1]
    return `${rounds.value.length}|${last?.status || ''}|${last?.content.length || 0}`
  },
  () => scrollToBottom(),
)

/* ==========================================================================
   提问 / 生成
   ========================================================================== */
/** 输入框内容 */
const draft = ref('')

/** 回车发送；中文输入法联想中的回车不触发，避免把未上屏的拼音发出去 */
function handleEnter(event) {
  if (event.isComposing) return
  event.preventDefault()
  handleSend()
}

/** 自由对话：后续的流式渲染、落库、历史记录同步与报告生成完全一致 */
async function handleSend() {
  const question = draft.value.trim()
  if (!question || isBusy.value) return
  draft.value = ''
  scrollToBottom(true)
  const round = await aiStore.chatStream(question)
  if (disposed) return
  if (!round) {
    ElMessage.error('AI 响应失败，请稍后重试')
  }
}

async function handleGenerate(type) {
  if (isBusy.value) return
  scrollToBottom(true)
  const round = await aiStore.generateStream(type)
  if (disposed) return
  if (round) {
    ElMessage.success('AI 生成完成')
  } else {
    // error 气泡已经渲染在对话里，这里再补一条即时提示
    ElMessage.error('AI 响应失败，请稍后重试')
  }
}

async function handleRetry(round) {
  scrollToBottom(true)
  const result = await aiStore.retry(round)
  if (disposed) return
  if (result) {
    ElMessage.success('已重新发起')
  } else {
    ElMessage.error('AI 响应失败，请稍后重试')
  }
}

/* ==========================================================================
   复制 / 删除
   ========================================================================== */
async function handleCopy(content) {
  if (!content) return
  try {
    await navigator.clipboard.writeText(content)
    ElMessage.success('已复制到剪贴板')
  } catch {
    ElMessage.warning('当前浏览器不支持自动复制，请手动选中文本复制')
  }
}

async function handleDelete(item) {
  try {
    await ElMessageBox.confirm(
      `确定删除 ${formatTime(item.createdAt)} 的「${roundMeta(item)}」记录吗？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return // 用户取消
  }

  try {
    await aiStore.remove(item.id)
    ElMessage.success('删除成功')
  } catch {
    // 请求拦截器已统一提示失败原因
  }
}

/** 组件是否已卸载：卸载后不再弹提示，避免提示飘到别的页面上 */
let disposed = false

onMounted(async () => {
  await aiStore.loadHistory()
  scrollToBottom(true)
})

onBeforeUnmount(() => {
  disposed = true
  aiStore.cancelGeneration()
})
</script>

<style lang="scss" scoped>
.ai-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

/* ==========================================================================
   页头 / 免责声明
   ========================================================================== */
.ai-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.head-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 16px;
  font-size: 13px;
  font-weight: 600;
  color: var(--brand-primary);
  background: var(--brand-primary-soft);
  border-radius: var(--radius-full);
}

.disclaimer {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 18px;
  background: var(--accent-orange-soft);
  border: 1px solid rgba(255, 122, 69, 0.24);
  box-shadow: none;

  p {
    font-size: 13px;
    line-height: 1.7;
    color: #a4471f;
  }
}

.disclaimer-icon {
  flex: 0 0 auto;
  margin-top: 2px;
  font-size: 17px;
  color: var(--accent-orange);
}

/* ==========================================================================
   布局
   ========================================================================== */
.ai-grid {
  /* 左右两栏共用同一高度，保证顶部与底部都对齐 */
  --ai-panel-height: clamp(460px, calc(100vh - var(--topbar-height) - 250px), 780px);

  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(0, 1fr);
  gap: 16px;
  align-items: start;
}

/* ==========================================================================
   对话卡片
   ========================================================================== */
.chat-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding: 0;
  overflow: hidden;
  /* 夹在上下限之间：矮屏不至于只剩一条缝，高屏也不会拉得过长 */
  height: var(--ai-panel-height);
}

.chat-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 20px 20px 8px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  background:
    radial-gradient(600px 240px at 100% 0%, rgba(14, 165, 233, 0.08) 0%, transparent 60%),
    radial-gradient(520px 220px at 0% 100%, rgba(14, 165, 233, 0.07) 0%, transparent 62%),
    var(--bg-card-sub);
}

/* 消息行 */
.msg {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  /* 让气泡动画能正常播放在行内 */
  animation: bubble-in 0.32s var(--ease-out) both;

  &--user {
    justify-content: flex-end;
  }

  /* AI 气泡上方要留出「AI 运动教练」小字的位置 */
  &--ai {
    padding-top: 14px;
  }
}

.avatar {
  flex: 0 0 auto;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: var(--radius-md);
  font-size: 15px;
  font-weight: 700;
  color: var(--text-inverse);

  &--ai {
    position: relative;
    background: linear-gradient(135deg, #0ea5e9 0%, #0ea5e9 100%);
    box-shadow: 0 8px 22px rgba(14, 165, 233, 0.32);

    /* 渐变光圈：柔和呼吸，体现「私教在线」 */
    &::before {
      content: '';
      position: absolute;
      inset: -4px;
      border-radius: 16px;
      background: conic-gradient(
        from 140deg,
        rgba(14, 165, 233, 0.9),
        rgba(14, 165, 233, 0.9),
        rgba(16, 185, 129, 0.85),
        rgba(14, 165, 233, 0.9)
      );
      filter: blur(3px);
      opacity: 0.55;
      animation: halo-breathe 3.2s ease-in-out infinite;
    }

    .el-icon {
      position: relative;
      z-index: 1;
      font-size: 17px;
    }
  }

  &--user {
    background: linear-gradient(135deg, #0ea5e9 0%, #10b981 100%);
    box-shadow: 0 10px 22px rgba(14, 165, 233, 0.3);
  }

  &--thinking {
    animation: avatar-pulse 1.4s ease-in-out infinite;
  }
}

.bubble {
  max-width: min(78%, 640px);
  padding: 12px 16px;
  font-size: 14px;
  line-height: 1.8;
  border-radius: 14px;
  word-break: break-word;
}

/* 用户气泡：科技蓝→荧光绿渐变 */
.bubble--user {
  background: linear-gradient(135deg, #0ea5e9 0%, #10b981 100%);
  color: var(--text-inverse);
  border-bottom-right-radius: 4px;
  box-shadow: 0 10px 26px rgba(14, 165, 233, 0.32);

  p {
    font-weight: 600;
  }
}

.msg-time {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.72);
}

/* AI 气泡：极浅冰蓝玻璃态 + 左侧亮色边条 */
.bubble--ai {
  position: relative;
  padding-left: 18px;
  background: rgba(240, 249, 255, 0.62);
  backdrop-filter: blur(14px) saturate(140%);
  border: 1px solid rgba(14, 165, 233, 0.16);
  border-bottom-left-radius: 4px;
  box-shadow: 0 8px 24px rgba(14, 80, 140, 0.08);
  color: var(--text-regular);
  /* 切换历史记录时高亮渐变，而不是瞬间跳变 */
  transition: border-color 0.38s cubic-bezier(0.22, 1, 0.36, 1),
    box-shadow 0.38s cubic-bezier(0.22, 1, 0.36, 1),
    background-color 0.38s cubic-bezier(0.22, 1, 0.36, 1);

  /* 左侧加粗渐变色条 */
  &::after {
    content: '';
    position: absolute;
    left: -1px;
    top: 12px;
    bottom: 12px;
    width: 4px;
    border-radius: 0 4px 4px 0;
    background: linear-gradient(180deg, #0ea5e9 0%, #0ea5e9 100%);
    box-shadow: 0 0 10px rgba(14, 165, 233, 0.45);
  }

  /* 气泡上方的小字署名 */
  &:not(.bubble--welcome)::before {
    content: 'AI 运动教练';
    position: absolute;
    top: -18px;
    left: 6px;
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.4px;
    color: #0ea5e9;
    opacity: 0.85;
  }

  &.bubble--active {
    border-color: rgba(14, 165, 233, 0.42);
    box-shadow: 0 12px 30px rgba(14, 165, 233, 0.18);
  }
}

.bubble--welcome {
  background: linear-gradient(135deg, rgba(14, 165, 233, 0.1) 0%, rgba(14, 165, 233, 0.09) 100%);
  border-color: rgba(14, 165, 233, 0.2);
}

.welcome-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.welcome-text {
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.75;
  color: var(--text-regular);
}

.welcome-list {
  margin-top: 10px;
  display: flex;
  flex-direction: column;
  gap: 6px;

  li {
    position: relative;
    padding-left: 16px;
    font-size: 12px;
    color: var(--text-secondary);

    &::before {
      content: '';
      position: absolute;
      left: 2px;
      top: 8px;
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: var(--brand-gradient);
    }
  }
}

.bubble--loading {
  width: min(78%, 640px);
}

/* 气泡头：标题 + 来源 + 复制 */
.bubble-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding-bottom: 8px;
  margin-bottom: 6px;
  border-bottom: 1px dashed var(--border-color);
}

.bubble-meta {
  display: flex;
  align-items: baseline;
  gap: 8px;

  strong {
    font-size: 13px;
    font-weight: 700;
    color: var(--text-primary);
  }

  span {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.bubble-tools {
  display: flex;
  align-items: center;
  gap: 4px;
}

.bubble-note {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 12px;
  padding-top: 9px;
  font-size: 12px;
  color: var(--text-secondary);
  border-top: 1px dashed var(--border-color);
}

/* 生成中 */
.bubble--pending {
  display: flex;
  flex-direction: column;
  gap: 6px;
  background: linear-gradient(135deg, rgba(14, 165, 233, 0.1) 0%, rgba(14, 165, 233, 0.08) 100%);
  border-color: rgba(14, 165, 233, 0.2);
}

.pending-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--brand-primary);
}

.pending-desc {
  font-size: 12px;
  color: var(--text-secondary);
}

/* 流式输出中 */
.bubble--typing {
  background: linear-gradient(135deg, rgba(14, 165, 233, 0.1) 0%, rgba(14, 165, 233, 0.08) 100%);
  border-color: rgba(14, 165, 233, 0.2);
  min-width: min(78%, 320px);
}

.streaming-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  font-size: 12px;
  font-weight: 600;
  color: var(--brand-primary);
  background: rgba(22, 119, 255, 0.12);
  border-radius: var(--radius-full);

  i {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--brand-primary);
    animation: stream-dot 1.2s ease-in-out infinite;
  }
}

.typing {
  display: flex;
  gap: 6px;
  margin-bottom: 2px;

  i {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: var(--brand-primary);
    animation: dot-bounce 1.2s var(--ease-out) infinite;

    &:nth-child(2) {
      animation-delay: 0.16s;
    }

    &:nth-child(3) {
      animation-delay: 0.32s;
    }
  }
}

/* 生成失败 */
.bubble--error {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  flex-wrap: wrap;
  background: #fff1f0;
  border-color: rgba(245, 34, 45, 0.24);
}

.error-icon {
  flex: 0 0 auto;
  margin-top: 3px;
  font-size: 17px;
  color: #f5222d;
}

.error-body {
  flex: 1;
  min-width: 160px;

  p {
    font-size: 13px;
    font-weight: 600;
    color: #a8071a;
  }

  span {
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.error-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

/* 历史加载失败 */
.chat-error {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: var(--radius-md);
  background: #fff1f0;
  border: 1px solid rgba(245, 34, 45, 0.2);

  > .el-icon {
    font-size: 20px;
    color: #f5222d;
  }

  p {
    font-size: 13px;
    font-weight: 600;
    color: #a8071a;
  }

  span {
    font-size: 12px;
    color: var(--text-secondary);
  }

  .el-button {
    margin-left: auto;
  }
}

/* ==========================================================================
   提问 / 生成入口
   ========================================================================== */
.composer {
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px 20px;
  border-top: 1px solid rgba(16, 32, 56, 0.09);
  background: var(--bg-card-sub);
}

/* 提问输入行：悬浮玻璃面板 + 圆形发散发送按钮 */
.composer-input {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  padding: 8px 8px 8px 16px;
  border-radius: 20px;
  background: var(--bg-panel);
  border: 1px solid var(--stroke-card);
  box-shadow: 0 14px 34px -12px rgba(15, 23, 42, 0.14);
  transition: border-color var(--transition-fast), box-shadow var(--transition-fast);

  &:focus-within {
    border-color: rgba(14, 165, 233, 0.45);
    box-shadow: 0 16px 38px rgba(14, 165, 233, 0.18), 0 0 0 4px rgba(14, 165, 233, 0.1);
  }

  :deep(.el-textarea) {
    flex: 1;
    min-width: 0;
  }

  :deep(.el-textarea__inner) {
    padding: 8px 6px;
    font-size: 13.5px;
    line-height: 1.6;
    border: none;
    border-radius: 0;
    background-color: transparent;
    box-shadow: none;
  }
}

.send-btn {
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  padding: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: none;
  border-radius: 50%;
  background: radial-gradient(circle at 30% 25%, #38bdf8 0%, #0ea5e9 48%, #10b981 100%);
  box-shadow: 0 0 0 4px rgba(14, 165, 233, 0.1), 0 10px 24px rgba(14, 165, 233, 0.36),
    0 0 26px rgba(14, 165, 233, 0.35);
  transition: transform 0.25s var(--ease-out), box-shadow 0.25s var(--ease-out),
    filter 0.25s var(--ease-out);

  :deep(.el-icon) {
    font-size: 18px;
  }

  &:hover:not(.is-disabled) {
    background: radial-gradient(circle at 30% 25%, #7dd3fc 0%, #0ea5e9 48%, #10b981 100%);
    filter: brightness(1.06);
    transform: translateY(-2px) scale(1.05);
    box-shadow: 0 0 0 6px rgba(14, 165, 233, 0.12), 0 14px 30px rgba(14, 165, 233, 0.45),
      0 0 32px rgba(14, 165, 233, 0.45);
  }

  &.is-disabled {
    opacity: 0.55;
    background: linear-gradient(135deg, #7dd3fc 0%, #a5f3fc 100%);
    box-shadow: 0 4px 12px rgba(14, 80, 140, 0.12);
  }
}

.composer-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.composer-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
}

.composer-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: auto;
}

.action-btn {
  height: 38px;
  padding: 0 20px;
  border-radius: var(--radius-full);
  font-weight: 600;
  border: none;
}

.action-btn--summary {
  background: var(--brand-gradient);
  box-shadow: var(--shadow-primary);

  &:hover {
    background: var(--brand-gradient-hover);
  }
}

.action-btn--analysis {
  color: #fff;
  background: linear-gradient(135deg, #7c5cff 0%, #22d3ee 140%);
  box-shadow: 0 10px 24px rgba(124, 92, 255, 0.28);

  &:hover {
    color: #fff;
    background: linear-gradient(135deg, #8f73ff 0%, #33dbf3 140%);
  }
}

/* ==========================================================================
   Markdown 正文
   v-html 生成的内容没有 scoped 属性，需要用 :deep 穿透
   ========================================================================== */
.md-body {
  font-size: 14px;
  line-height: 1.8;
  color: var(--text-regular);

  :deep(h1),
  :deep(h2),
  :deep(h3),
  :deep(h4) {
    margin: 16px 0 8px;
    font-weight: 700;
    line-height: 1.4;
    color: var(--text-primary);

    &:first-child {
      margin-top: 0;
    }
  }

  :deep(h1) {
    font-size: 18px;
  }

  :deep(h2) {
    font-size: 16px;
    padding-left: 9px;
    border-left: 3px solid var(--brand-primary);
  }

  :deep(h3),
  :deep(h4) {
    font-size: 14px;
  }

  :deep(p) {
    margin: 8px 0;
  }

  :deep(strong) {
    font-weight: 800;
    color: var(--text-primary);
  }

  :deep(ul),
  :deep(ol) {
    margin: 10px 0;
    padding-left: 22px;
  }

  /* 全局 reset 把 ul/ol 的 list-style 清掉了，这里按 Markdown 语义还原 */
  :deep(ul) {
    list-style: disc;
  }

  :deep(ol) {
    list-style: decimal;
  }

  :deep(li) {
    margin: 6px 0;
    padding-left: 2px;
  }

  :deep(li::marker) {
    color: var(--brand-primary);
  }

  :deep(code) {
    padding: 1px 6px;
    font-size: 12.5px;
    border-radius: 5px;
    color: #c2410c;
    background: var(--accent-orange-soft);
  }

  :deep(pre) {
    margin: 10px 0;
    padding: 12px 14px;
    overflow-x: auto;
    border-radius: var(--radius-sm);
    background: #0f1c33;

    code {
      padding: 0;
      color: #d7e6ff;
      background: none;
    }
  }

  :deep(blockquote) {
    margin: 10px 0;
    padding: 8px 14px;
    color: var(--text-secondary);
    border-left: 3px solid var(--accent-cyan);
    border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
    background: rgba(34, 211, 238, 0.07);
  }

  :deep(hr) {
    height: 1px;
    margin: 16px 0;
    border: none;
    background: var(--border-color);
  }

  :deep(table) {
    width: 100%;
    margin: 10px 0;
    border-collapse: collapse;
    font-size: 13px;
  }

  :deep(th),
  :deep(td) {
    padding: 8px 10px;
    text-align: left;
    border: 1px solid var(--border-color);
  }

  :deep(th) {
    font-weight: 600;
    color: var(--text-primary);
    background: var(--brand-primary-soft);
  }

  :deep(a) {
    color: var(--brand-primary);
    text-decoration: underline;
  }

  /* 流式输出中的闪烁光标（由 withCaret 注入到最后一个块级标签内部） */
  :deep(.caret) {
    display: inline-block;
    width: 2px;
    height: 1em;
    margin-left: 3px;
    vertical-align: -0.16em;
    border-radius: 1px;
    background: var(--brand-primary);
    animation: caret-blink 0.9s steps(1, end) infinite;
  }
}

/* 流式气泡给个最小高度，避免首字到达前气泡塌成一条线 */
.md-body--typing {
  min-height: 28px;
}

/* ==========================================================================
   历史记录
   ========================================================================== */
.history-card {
  min-width: 0;
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  /* 与左侧对话卡同高，两栏顶/底齐平；记录超出时列表内部滚动 */
  height: var(--ai-panel-height);
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;

  h3 {
    font-size: 16px;
    font-weight: 700;
    color: var(--text-primary);
  }

  span {
    display: block;
    margin-top: 2px;
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.history-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  /* 撑满卡片剩余高度，记录多时在卡片内部滚动而不是把卡片顶长 */
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding-right: 4px;
}

.history-item {
  /* 关键：禁止纵向收缩，否则记录多时会被压扁、摘要被裁掉 */
  flex: 0 0 auto;
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 13px 14px 13px 16px;
  border-radius: 14px;
  border: 1px solid rgba(16, 32, 56, 0.09);
  background: var(--bg-panel);
  box-shadow: var(--highlight-card), 0 4px 14px rgba(16, 32, 56, 0.06);
  cursor: pointer;
  overflow: hidden;
  transition: transform 0.42s cubic-bezier(0.22, 1, 0.36, 1),
    box-shadow 0.42s cubic-bezier(0.22, 1, 0.36, 1), background-color 0.38s ease,
    border-color 0.38s ease;

  /* 选中/悬浮时的左侧渐变高亮条 */
  &::before {
    content: '';
    position: absolute;
    left: 0;
    top: 12px;
    bottom: 12px;
    width: 3px;
    border-radius: 0 3px 3px 0;
    background: linear-gradient(180deg, #0ea5e9 0%, #0ea5e9 100%);
    opacity: 0;
    transition: opacity 0.24s var(--ease-out);
  }

  &:hover {
    background-color: var(--bg-hover);
    transform: translateY(-3px);
    box-shadow: 0 12px 26px rgba(16, 32, 56, 0.16);

    &::before {
      opacity: 0.55;
    }
  }

  &--active {
    background: linear-gradient(135deg, rgba(14, 165, 233, 0.14) 0%, rgba(14, 165, 233, 0.12) 100%);
    border-color: rgba(14, 165, 233, 0.42);
    box-shadow: 0 12px 28px rgba(14, 165, 233, 0.2);

    &::before {
      opacity: 1;
    }
  }
}

.history-icon {
  flex: 0 0 auto;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: var(--radius-sm);
  font-size: 17px;
}

.history-body {
  min-width: 0;
  flex: 1;
}

.history-meta {
  display: flex;
  align-items: center;
  gap: 8px;

  strong {
    font-size: 13px;
    font-weight: 700;
    color: var(--text-primary);
  }
}

.history-excerpt {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  max-height: 3.2em;
  transition: max-height 0.46s cubic-bezier(0.22, 1, 0.36, 1);
}

/* 悬浮时展开的提问块 */
.history-question {
  max-height: 0;
  margin-top: 0;
  opacity: 0;
  overflow: hidden;
  padding-left: 9px;
  border-left: 2px solid rgba(14, 165, 233, 0.45);
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-regular);
  transition: max-height 0.46s cubic-bezier(0.22, 1, 0.36, 1),
    opacity 0.3s cubic-bezier(0.22, 1, 0.36, 1),
    margin-top 0.46s cubic-bezier(0.22, 1, 0.36, 1);

  p {
    margin: 3px 0 0;
    word-break: break-word;
  }
}

.history-question-label {
  display: inline-block;
  padding: 0 6px;
  font-size: 10px;
  font-weight: 700;
  line-height: 1.6;
  color: #0ea5e9;
  background: rgba(14, 165, 233, 0.14);
  border-radius: 6px;
}

/* 悬浮或选中：展开完整提问 */
.history-item:hover .history-excerpt,
.history-item--active .history-excerpt {
  -webkit-line-clamp: unset;
  max-height: 260px;
}

.history-item:hover .history-question,
.history-item--active .history-question {
  max-height: 260px;
  margin-top: 8px;
  opacity: 1;
  /* 轻微延迟展开：快速划过卡片时不会一路抖动 */
  transition-delay: 0.06s;
}

.history-time {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-placeholder);
}

.history-delete {
  flex: 0 0 auto;
  opacity: 0;
  color: var(--text-placeholder);
  transition: opacity var(--transition-fast), color var(--transition-fast);

  &:hover {
    color: #f5222d;
  }
}

.history-item:hover .history-delete,
.history-item--active .history-delete {
  opacity: 1;
}

/* 历史空状态（不用白板，给图形 + 指引） */
.history-empty {
  /* 卡片等高后，空状态撑满剩余空间并垂直居中，避免底部留一大片空白 */
  flex: 1 1 auto;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 26px 12px;
  text-align: center;

  p {
    margin-top: 12px;
    font-size: 13px;
    font-weight: 600;
    color: var(--text-regular);
  }

  span {
    display: block;
    margin-top: 4px;
    font-size: 12px;
    color: var(--text-secondary);
  }
}

.history-empty-art {
  display: flex;
  align-items: flex-end;
  justify-content: center;
  gap: 6px;
  height: 54px;

  i {
    display: block;
    width: 12px;
    border-radius: 4px 4px 0 0;
    background: linear-gradient(180deg, rgba(22, 119, 255, 0.55), rgba(34, 211, 238, 0.12));

    &:nth-child(1) {
      height: 22px;
    }

    &:nth-child(2) {
      height: 38px;
    }

    &:nth-child(3) {
      height: 28px;
    }
  }
}

/* ==========================================================================
   动效
   ========================================================================== */
@keyframes bubble-in {
  from {
    opacity: 0;
    transform: translateY(10px) scale(0.985);
  }

  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

@keyframes dot-bounce {
  0%,
  100% {
    transform: translateY(0);
    opacity: 0.45;
  }

  50% {
    transform: translateY(-6px);
    opacity: 1;
  }
}

@keyframes avatar-pulse {
  0%,
  100% {
    box-shadow: 0 8px 22px rgba(14, 165, 233, 0.32);
  }

  50% {
    box-shadow: 0 10px 32px rgba(14, 165, 233, 0.48);
  }
}

/* AI 头像渐变光圈呼吸 */
@keyframes halo-breathe {
  0%,
  100% {
    opacity: 0.38;
    transform: scale(1);
  }

  50% {
    opacity: 0.68;
    transform: scale(1.06);
  }
}

/* 打字机光标闪烁：用 steps 保证是硬切换，而不是渐隐渐显 */
@keyframes caret-blink {
  0%,
  50% {
    opacity: 1;
  }

  50.01%,
  100% {
    opacity: 0;
  }
}

@keyframes stream-dot {
  0%,
  100% {
    transform: scale(0.75);
    opacity: 0.5;
  }

  50% {
    transform: scale(1.15);
    opacity: 1;
  }
}

/* ==========================================================================
   响应式
   ========================================================================== */
/* 内容区可用宽度 = 视口 - 侧边栏 236px - 内边距 48px，双列需要约 866px */
@media (max-width: 1150px) {
  .ai-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .history-card {
    position: static;
    /* 单列堆叠时不再强求等高，按内容自适应并限高 */
    height: auto;
    max-height: 420px;
  }
}

@media (max-width: 768px) {
  .ai-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .chat-card {
    height: clamp(420px, calc(100vh - var(--topbar-height) - 200px), 620px);
  }

  .chat-scroll {
    padding: 14px 12px 6px;
  }

  .bubble {
    max-width: 88%;
    padding: 10px 13px;
    font-size: 13px;
  }

  .composer {
    padding: 12px 14px;
  }

  .composer-hint {
    display: none;
  }

  .composer-actions {
    width: 100%;
  }

  .action-btn {
    flex: 1;
    padding: 0 12px;
    font-size: 13px;
  }

  /* 触屏没有 hover，删除按钮需常驻显示 */
  .history-delete {
    opacity: 1;
  }
}
</style>