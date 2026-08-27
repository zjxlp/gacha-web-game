<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, nextTick, watch, triggerRef } from 'vue'
import { useRouter } from 'vue-router'

interface ChatMessage {
  id: number
  role: 'user' | 'ai'
  content: string
  loading?: boolean
  error?: boolean
  /** AI 气泡底部要展示的跳转按钮（预计算好，避免 template 里重复扫关键词） */
  jumps?: JumpItem[]
}

/* ========= 悬浮球位置（本地记忆） ========= */
const STORAGE_BALL_POS = 'ai_ball_pos'
const STORAGE_WIN_POS = 'ai_win_pos'
const STORAGE_WIN_OPEN = 'ai_win_open'

const defaultBallPos = () => ({
  x: window.innerWidth - 90,
  y: window.innerHeight - 160,
})

const defaultWinPos = () => ({
  x: window.innerWidth - 400,
  y: window.innerHeight - 620,
})

function loadPos<T>(key: string, fallback: () => T): T {
  try {
    const raw = localStorage.getItem(key)
    if (raw) return JSON.parse(raw) as T
  } catch {
  }
  return fallback()
}

const ballPos = reactive(loadPos(STORAGE_BALL_POS, defaultBallPos))
const winPos = reactive(loadPos(STORAGE_WIN_POS, defaultWinPos))
const winOpen = ref<boolean>(localStorage.getItem(STORAGE_WIN_OPEN) === '1')

watch(
  () => winOpen.value,
  (v) => localStorage.setItem(STORAGE_WIN_OPEN, v ? '1' : '0')
)

/* ========= 通用拖拽工具（鼠标 + 触屏） ========= */
function useDrag(
  target: { x: number; y: number },
  handle: HTMLElement | null,
  containerW: number,
  containerH: number,
  storageKey?: string
) {
  let dragging = false
  let startX = 0
  let startY = 0
  let origX = 0
  let origY = 0

  const onMouseDown = (e: MouseEvent) => {
    dragging = true
    startX = e.clientX
    startY = e.clientY
    origX = target.x
    origY = target.y
    document.addEventListener('mousemove', onMouseMove)
    document.addEventListener('mouseup', onMouseUp)
    e.preventDefault()
  }

  const onMouseMove = (e: MouseEvent) => {
    if (!dragging) return
    let nx = origX + (e.clientX - startX)
    let ny = origY + (e.clientY - startY)
    nx = Math.max(0, Math.min(window.innerWidth - containerW, nx))
    ny = Math.max(0, Math.min(window.innerHeight - containerH, ny))
    target.x = nx
    target.y = ny
  }

  const onMouseUp = () => {
    dragging = false
    document.removeEventListener('mousemove', onMouseMove)
    document.removeEventListener('mouseup', onMouseUp)
    if (storageKey) localStorage.setItem(storageKey, JSON.stringify({ x: target.x, y: target.y }))
  }

  const onTouchStart = (e: TouchEvent) => {
    const t = e.touches[0]
    dragging = true
    startX = t.clientX
    startY = t.clientY
    origX = target.x
    origY = target.y
    document.addEventListener('touchmove', onTouchMove, { passive: false })
    document.addEventListener('touchend', onTouchEnd)
  }

  const onTouchMove = (e: TouchEvent) => {
    if (!dragging) return
    const t = e.touches[0]
    let nx = origX + (t.clientX - startX)
    let ny = origY + (t.clientY - startY)
    nx = Math.max(0, Math.min(window.innerWidth - containerW, nx))
    ny = Math.max(0, Math.min(window.innerHeight - containerH, ny))
    target.x = nx
    target.y = ny
    e.preventDefault()
  }

  const onTouchEnd = () => {
    dragging = false
    document.removeEventListener('touchmove', onTouchMove)
    document.removeEventListener('touchend', onTouchEnd)
    if (storageKey) localStorage.setItem(storageKey, JSON.stringify({ x: target.x, y: target.y }))
  }

  const bind = () => {
    if (!handle) return
    handle.addEventListener('mousedown', onMouseDown)
    handle.addEventListener('touchstart', onTouchStart, { passive: true })
  }
  const unbind = () => {
    if (!handle) return
    handle.removeEventListener('mousedown', onMouseDown)
    handle.removeEventListener('touchstart', onTouchStart)
  }
  return { bind, unbind }
}

const ballEl = ref<HTMLElement | null>(null)
const winHeaderEl = ref<HTMLElement | null>(null)
let ballDrag: ReturnType<typeof useDrag> | null = null
let winDrag: ReturnType<typeof useDrag> | null = null

onMounted(() => {
  nextTick(() => {
    ballDrag = useDrag(ballPos, ballEl.value, 60, 60, STORAGE_BALL_POS)
    ballDrag.bind()
    winDrag = useDrag(winPos, winHeaderEl.value, 360, 520, STORAGE_WIN_POS)
    winDrag.bind()
  })
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  ballDrag?.unbind()
  winDrag?.unbind()
  window.removeEventListener('resize', onResize)
  stopStream()
})

function onResize() {
  ballPos.x = Math.max(0, Math.min(window.innerWidth - 60, ballPos.x))
  ballPos.y = Math.max(0, Math.min(window.innerHeight - 60, ballPos.y))
  winPos.x = Math.max(0, Math.min(window.innerWidth - 360, winPos.x))
  winPos.y = Math.max(0, Math.min(window.innerHeight - 520, winPos.y))
}

/* ========= AI 气泡 → 页面跳转胶囊（方案 A：关键词扫描命中则在气泡底部出按钮） ========= */
const router = useRouter()

interface JumpItem {
  icon: string
  label: string
  path: string
  keywords: string[]
}
/**
 * 跳转映射表：命中任意关键词 → 在 AI 回答气泡底部显示对应的跳转胶囊按钮。
 * 关键词匹配为「包含」即命中，大小写不敏感（中文无需考虑）。
 * 同一跳转按钮在同一气泡里即使命中多次关键词也只显示一次（按 path 去重）。
 */
const JUMP_MAP: JumpItem[] = [
  {
    icon: '🛒',
    label: '金币商城',
    path: '/game/gold/shop',
    keywords: ['金币商城', '金币商店', '金币', '秒杀', '买东西', '购物', '商城里', '去商城', '多少钱', '价格表'],
  },
  {
    icon: '🎴',
    label: '抽卡商城',
    path: '/game/shop',
    keywords: ['抽卡', '卡池', '抽奖', '祈愿', '保底', '多少抽出', 'UP池', '常驻池'],
  },
  {
    icon: '🎒',
    label: '背包',
    path: '/game/bag',
    keywords: ['背包', '背囊', '仓库', '我的物品', '道具栏', '看看背包里', '物品列表'],
  },
  {
    icon: '👤',
    label: '角色页',
    path: '/game/character',
    keywords: ['角色', '人物', '英雄', '伙伴', '队伍', '看属性', '升级'],
  },
  {
    icon: '🛡️',
    label: '协会',
    path: '/game/guild',
    keywords: ['协会', '公会', '团队', '帮派', '社团', '成员'],
  },
  {
    icon: '⚙️',
    label: '设置',
    path: '/game/settings',
    keywords: ['设置', '配置', '偏好', '账号', '退出登录', '改密码', '音效'],
  },
  {
    icon: '🏠',
    label: '游戏首页',
    path: '/game',
    keywords: ['首页', '主页', '大厅', '返回游戏', '主界面'],
  },
]

/**
 * 根据 AI 回答的全文本扫描关键词，返回要显示的跳转胶囊数组（自动去重、保持优先级顺序）。
 * 只在 role==='ai' 且 !loading 时调用。
 */
function getJumpsForText(text: string): JumpItem[] {
  if (!text) return []
  const t = text.toLowerCase()
  const seen = new Set<string>()
  const result: JumpItem[] = []
  for (const item of JUMP_MAP) {
    if (seen.has(item.path)) continue
    for (const kw of item.keywords) {
      if (t.includes(kw.toLowerCase())) {
        result.push(item)
        seen.add(item.path)
        break
      }
    }
  }
  return result
}

function onJumpClick(path: string) {
  // 跳转时把 AI 窗口收起来（不然挡住新页面），也可以保留，看你偏好——先关
  winOpen.value = false
  // 用 router.push 而不是 a.href：保留 SPA 状态、不用重新 login
  router.push(path).catch(() => { /* 同页面 repeat push 会警告，吞掉 */ })
}

/* ========= 聊天逻辑 ========= */
let ballDownXY: { x: number; y: number } | null = null

function onBallMouseDown(e: MouseEvent) {
  ballDownXY = { x: e.clientX, y: e.clientY }
}

function onBallClick(e: MouseEvent) {
  if (ballDownXY) {
    const dx = Math.abs(e.clientX - ballDownXY.x)
    const dy = Math.abs(e.clientY - ballDownXY.y)
    if (dx + dy > 6) return // 拖动过，不 toggle
  }
  winOpen.value = !winOpen.value
  // 打开时把聊天窗口挪到球附近
  if (winOpen.value) {
    nextTick(() => {
      let nx = ballPos.x - 380
      let ny = ballPos.y - 200
      if (nx < 10) nx = ballPos.x + 80
      nx = Math.max(10, Math.min(window.innerWidth - 370, nx))
      ny = Math.max(10, Math.min(window.innerHeight - 530, ny))
      winPos.x = nx
      winPos.y = ny
      localStorage.setItem(STORAGE_WIN_POS, JSON.stringify({ x: nx, y: ny }))
      focusInput()
    })
  }
}

/* ========= 聊天逻辑 ========= */
const WIN_W = 360
const WIN_H = 520
const messages = ref<ChatMessage[]>([
  {
    id: 1,
    role: 'ai',
    content: '你好！我是你的 AI 小助手 🤖，有什么可以帮你的吗？（后端 Python 服务上线后即可真正对话）',
  },
])
const msgListEl = ref<HTMLElement | null>(null)
const inputText = ref('')
const inputEl = ref<HTMLTextAreaElement | null>(null)
let msgIdSeq = 100
let streamCtrl: AbortController | null = null

function focusInput() {
  nextTick(() => inputEl.value?.focus())
}

function scrollToBottom() {
  nextTick(() => {
    if (msgListEl.value) {
      msgListEl.value.scrollTop = msgListEl.value.scrollHeight
    }
  })
}

function stopStream() {
  if (streamCtrl) {
    try { streamCtrl.abort() } catch {}
    streamCtrl = null
  }
}

watch(messages, () => scrollToBottom(), { deep: true })

async function sendMessage() {
  const text = inputText.value.trim()
  if (!text) return
  stopStream()

  const userMsg: ChatMessage = {
    id: ++msgIdSeq,
    role: 'user',
    content: text,
  }
  messages.value.push(userMsg)
  inputText.value = ''

  const aiMsg: ChatMessage = {
    id: ++msgIdSeq,
    role: 'ai',
    content: '',
    loading: true,
    jumps: [],
  }
  messages.value.push(aiMsg)

  const ctrl = new AbortController()
  streamCtrl = ctrl

  try {
    const token = localStorage.getItem('gacha_jwt_token') || ''
    const resp = await fetch('/api/ai/sse-chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: JSON.stringify({ message: text }),
      signal: ctrl.signal,
    })

    if (!resp.ok || !resp.body) {
      throw new Error(`HTTP ${resp.status}`)
    }

    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    aiMsg.loading = true

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })

      // SSE 协议：事件之间用空行分隔
      const parts = buffer.split(/\r?\n\r?\n/)
      buffer = parts.pop() || ''

      for (const part of parts) {
        const lines = part.split(/\r?\n/)
        for (const line of lines) {
          if (!line.startsWith('data:')) continue
          const payload = line.slice(5).replace(/^\s/, '')
          if (payload.trim() === '[DONE]') {
            aiMsg.loading = false
            aiMsg.jumps = getJumpsForText(aiMsg.content) // 结束时计算跳转按钮
            triggerRef(messages)
            scrollToBottom()
            return
          }
          aiMsg.content += payload
          // 关键：强制触发 messages 的响应式 + 让出事件循环
          // 解决"收到了 chunk 但 Vue 合批偷懒，直到下次输入才统一重绘"的经典 SSE 卡帧 bug
          triggerRef(messages)
          await nextTick()
          scrollToBottom()
        }
      }
    }
    aiMsg.loading = false
    aiMsg.jumps = getJumpsForText(aiMsg.content) // SSE 流正常结束（可能没发 [DONE]）
  } catch (err: any) {
    if (err?.name === 'AbortError') {
      aiMsg.loading = false
      aiMsg.jumps = getJumpsForText(aiMsg.content)
      return
    }
    aiMsg.loading = false
    aiMsg.error = true
    if (!aiMsg.content) {
      aiMsg.content =
        '⚠️ AI 服务暂未启动（Python 后端未部署或 Gateway 未配置 /api/ai/* 路由到 fast-service）。\n\n' +
        '部署完成后即可对话，前端已经按 SSE 协议写好。'
    } else {
      aiMsg.content += '\n\n⚠️ (连接中断)'
    }
    aiMsg.jumps = getJumpsForText(aiMsg.content)
  } finally {
    scrollToBottom()
    if (streamCtrl === ctrl) streamCtrl = null
  }
}

function onInputKey(e: KeyboardEvent) {
  // Enter 发送，Shift+Enter 换行
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}

function clearChat() {
  stopStream()
  messages.value = [
    {
      id: ++msgIdSeq,
      role: 'ai',
      content: '对话已清空，有什么可以帮你的吗？',
    },
  ]
}

function closeWindow() {
  stopStream()
  winOpen.value = false
}
</script>

<template>
  <!-- ================ 悬浮球 ================ -->
  <div
    ref="ballEl"
    class="ai-ball"
    :style="{ left: ballPos.x + 'px', top: ballPos.y + 'px' }"
    @mousedown="onBallMouseDown"
    @click="onBallClick"
    :title="winOpen ? '关闭聊天' : '打开 AI 聊天'"
  >
    <span class="ai-ball-icon">🤖</span>
    <span v-if="!winOpen" class="ai-ball-pulse"></span>
  </div>

  <!-- ================ 聊天窗口 ================ -->
  <transition name="ai-fade">
    <div
      v-if="winOpen"
      class="ai-win"
      :style="{ left: winPos.x + 'px', top: winPos.y + 'px', width: WIN_W + 'px', height: WIN_H + 'px' }"
      @mousedown.stop
    >
      <!-- 标题栏（可拖拽） -->
      <div ref="winHeaderEl" class="ai-win-header" unselectable="on">
        <div class="ai-win-title">
          <span class="ai-win-avatar">🤖</span>
          <span class="ai-win-name">AI 小助手</span>
          <span class="ai-win-dot"></span>
        </div>
        <div class="ai-win-actions">
          <button class="ai-win-btn" title="清空对话" @click.stop="clearChat">🗑</button>
          <button class="ai-win-btn" title="关闭" @click.stop="closeWindow">✕</button>
        </div>
      </div>

      <!-- 消息区 -->
      <div ref="msgListEl" class="ai-win-msgs">
        <div
          v-for="m in messages"
          :key="m.id"
          class="ai-msg-row"
          :class="m.role"
        >
          <div class="ai-msg-avatar">{{ m.role === 'ai' ? '🤖' : '😀' }}</div>
          <div class="ai-msg-bubble" :class="{ error: m.error }">
            <span style="white-space: pre-wrap">{{ m.content }}</span>
            <span v-if="m.loading" class="ai-msg-typing">●</span>

            <!-- AI 回答气泡底部的「跳转胶囊」：命中关键词才显示；加载中不显示（内容还没齐） -->
            <div
              v-if="m.role === 'ai' && !m.loading && m.jumps && m.jumps.length"
              class="ai-jump-chips"
            >
              <button
                v-for="j in m.jumps"
                :key="j.path"
                class="ai-jump-chip"
                @click.stop="onJumpClick(j.path)"
                :title="'点击跳转到：' + j.label"
              >
                <span class="ai-jump-icon">{{ j.icon }}</span>
                <span class="ai-jump-label">{{ j.label }}</span>
                <span class="ai-jump-arrow">→</span>
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入区 -->
      <div class="ai-win-input-row">
        <textarea
          ref="inputEl"
          v-model="inputText"
          class="ai-win-input"
          placeholder="发消息给 AI，Enter 发送 / Shift+Enter 换行"
          rows="2"
          @keydown="onInputKey"
        />
        <button
          class="ai-send-btn"
          :disabled="!inputText.trim()"
          @click="sendMessage"
        >
          发送
        </button>
      </div>
    </div>
  </transition>
</template>

<style scoped>
/* ============== 悬浮球 ============== */
.ai-ball {
  position: fixed;
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: linear-gradient(135deg, #646cff, #9a5bff 60%, #ff7a45);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: grab;
  z-index: 99999;
  box-shadow: 0 6px 24px rgba(100, 108, 255, 0.45);
  user-select: none;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}
.ai-ball:hover {
  transform: scale(1.08);
  box-shadow: 0 10px 30px rgba(100, 108, 255, 0.55);
}
.ai-ball:active {
  cursor: grabbing;
  transform: scale(0.96);
}
.ai-ball-icon {
  font-size: 28px;
  line-height: 1;
  pointer-events: none;
}
.ai-ball-pulse {
  position: absolute;
  inset: -4px;
  border-radius: 50%;
  border: 2px solid rgba(100, 108, 255, 0.45);
  animation: ai-pulse 1.8s ease-out infinite;
  pointer-events: none;
}
@keyframes ai-pulse {
  0% { transform: scale(1); opacity: 0.9; }
  100% { transform: scale(1.6); opacity: 0; }
}

/* ============== 聊天窗口整体 ============== */
.ai-win {
  position: fixed;
  z-index: 99999;
  background: #ffffff;
  border-radius: 14px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.22);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid #ececec;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'PingFang SC',
    'Microsoft YaHei', sans-serif;
}

/* 动画 */
.ai-fade-enter-active, .ai-fade-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}
.ai-fade-enter-from, .ai-fade-leave-to {
  opacity: 0;
  transform: scale(0.92) translateY(6px);
}

/* ============== 标题栏 ============== */
.ai-win-header {
  height: 48px;
  padding: 0 12px;
  background: linear-gradient(135deg, #646cff, #8b5bff);
  color: white;
  display: flex;
  align-items: center;
  justify-content: space-between;
  cursor: move;
  flex-shrink: 0;
  user-select: none;
}
.ai-win-title {
  display: flex;
  align-items: center;
  gap: 8px;
}
.ai-win-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
}
.ai-win-name {
  font-size: 14px;
  font-weight: 600;
}
.ai-win-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #5dff87;
  box-shadow: 0 0 0 3px rgba(93, 255, 135, 0.25);
  margin-left: 4px;
}
.ai-win-actions {
  display: flex;
  gap: 4px;
}
.ai-win-btn {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  border: none;
  background: rgba(255, 255, 255, 0.18);
  color: white;
  font-size: 13px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.15s;
}
.ai-win-btn:hover {
  background: rgba(255, 255, 255, 0.32);
}

/* ============== 消息列表 ============== */
.ai-win-msgs {
  flex: 1;
  overflow-y: auto;
  padding: 14px 12px;
  background: #f5f7fb;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.ai-win-msgs::-webkit-scrollbar {
  width: 6px;
}
.ai-win-msgs::-webkit-scrollbar-thumb {
  background: #d8dbe3;
  border-radius: 3px;
}

.ai-msg-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  max-width: 100%;
}
.ai-msg-row.user {
  flex-direction: row-reverse;
}

.ai-msg-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
  flex-shrink: 0;
}

.ai-msg-bubble {
  max-width: calc(100% - 44px);
  padding: 8px 12px;
  border-radius: 10px;
  font-size: 14px;
  line-height: 1.55;
  color: #222;
  word-break: break-word;
  background: #ffffff;
  border: 1px solid #ececec;
  border-top-left-radius: 2px;
}
.ai-msg-bubble.error {
  background: #fff3f3;
  border-color: #ffd1d1;
  color: #b02a2a;
}

.ai-msg-row.user .ai-msg-bubble {
  background: linear-gradient(135deg, #646cff, #8b5bff);
  color: white;
  border: none;
  border-top-left-radius: 10px;
  border-top-right-radius: 2px;
}

.ai-msg-typing {
  display: inline-block;
  margin-left: 4px;
  animation: ai-typing 1s steps(3) infinite;
}
@keyframes ai-typing {
  0%, 100% { opacity: 0.2; }
  50% { opacity: 1; }
}

/* ============== 输入框 ============== */
.ai-win-input-row {
  display: flex;
  gap: 8px;
  padding: 10px;
  border-top: 1px solid #ececec;
  background: #fff;
  flex-shrink: 0;
}
.ai-win-input {
  flex: 1;
  resize: none;
  padding: 8px 10px;
  font-size: 13px;
  line-height: 1.5;
  border: 1px solid #e1e4eb;
  border-radius: 8px;
  outline: none;
  font-family: inherit;
  transition: border-color 0.15s;
  max-height: 80px;
}
.ai-win-input:focus {
  border-color: #646cff;
}
.ai-send-btn {
  padding: 0 16px;
  border: none;
  border-radius: 8px;
  background: linear-gradient(135deg, #646cff, #8b5bff);
  color: white;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.15s, transform 0.15s;
  height: 40px;
  align-self: flex-end;
  min-width: 64px;
}
.ai-send-btn:hover:not(:disabled) {
  opacity: 0.92;
  transform: translateY(-1px);
}
.ai-send-btn:disabled {
  background: #c6c8d2;
  cursor: not-allowed;
  transform: none;
}

/* ============== AI 气泡 → 跳转胶囊按钮（方案 A） ============== */
.ai-jump-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 8px;
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed #eaecf2;
}
.ai-msg-row.user .ai-jump-chips {
  /* 用户气泡不显示跳转区（其实已被 v-if 过滤，防御性） */
  display: none;
}

.ai-jump-chip {
  all: unset;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 10px 4px 8px;
  border-radius: 999px;
  font-size: 12.5px;
  line-height: 1.5;
  cursor: pointer;
  user-select: none;
  /* 和 AI 气泡主色一致的渐变紫，不突兀 */
  background: linear-gradient(135deg, rgba(100, 108, 255, 0.11), rgba(139, 91, 255, 0.13));
  color: #5b42d8;
  border: 1px solid rgba(100, 108, 255, 0.22);
  font-weight: 600;
  transition: transform 0.12s ease, box-shadow 0.12s ease, background 0.12s ease;
}
.ai-jump-chip:hover {
  transform: translateY(-1px);
  background: linear-gradient(135deg, rgba(100, 108, 255, 0.18), rgba(139, 91, 255, 0.22));
  box-shadow: 0 3px 8px rgba(100, 108, 255, 0.18);
}
.ai-jump-chip:active {
  transform: translateY(0px) scale(0.98);
}
.ai-jump-icon {
  font-size: 14px;
  line-height: 1;
}
.ai-jump-label {
  letter-spacing: 0.2px;
}
.ai-jump-arrow {
  color: #7a63e0;
  opacity: 0.85;
  font-size: 13px;
  margin-left: 1px;
  transform: translateX(0);
  transition: transform 0.15s ease;
}
.ai-jump-chip:hover .ai-jump-arrow {
  transform: translateX(2px);
}
</style>
