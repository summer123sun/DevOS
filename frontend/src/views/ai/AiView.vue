<template>
  <div class="ai-page">
    <div class="page-head">
      <h2 class="page-title">AI Copilot</h2>
      <p class="page-desc">基于个人知识库的问答，回答可溯源到历史资料</p>
    </div>

    <div class="ai-shell">
      <!-- 左：会话列表 -->
      <aside class="glass-mid ai-sidebar">
        <button type="button" class="new-chat" @click="newChat">
          <el-icon><Plus /></el-icon>新对话
        </button>
        <div class="side-label">历史会话</div>
        <div class="conv-list">
          <button
            v-for="c in conversations"
            :key="c.id"
            type="button"
            class="conv-item"
            :class="{ active: conversationId === c.id }"
            @click="openConversation(c.id)"
          >
            <el-icon><ChatDotRound /></el-icon>
            <span class="conv-title">{{ c.title }}</span>
            <span class="conv-count">{{ c.messageCount }}</span>
          </button>
          <div v-if="!conversations.length" class="side-empty">还没有对话，问点什么吧</div>
        </div>
      </aside>

      <!-- 中：对话区 -->
      <section class="glass-mid ai-chat">
        <div class="chat-head">
          <span class="chat-badge"><el-icon><MagicStick /></el-icon>AI Copilot</span>
          <span class="chat-model">记忆引擎驱动 · 回答附带引用来源</span>
        </div>

        <div ref="scrollEl" class="chat-body">
          <div v-if="!messages.length" class="chat-welcome">
            <div class="welcome-orb"><el-icon><ChatDotRound /></el-icon></div>
            <h3>问我关于你积累的一切</h3>
            <p>我会检索你保存的项目、知识、代码与 Bug 经验，并标注答案来自哪里。</p>
            <div class="suggestions">
              <button v-for="q in suggestions" :key="q" type="button" @click="send(q)">{{ q }}</button>
            </div>
          </div>

          <div v-for="(m, i) in messages" :key="i" class="msg" :class="m.role">
            <div class="msg-avatar">{{ m.role === 'user' ? '我' : 'AI' }}</div>
            <div class="msg-content">
              <div class="msg-text">{{ m.content }}</div>
              <div v-if="m.refs && m.refs.length" class="msg-refs">
                <span class="ref-label">引用来源</span>
                <span v-for="(r, ri) in m.refs" :key="ri" class="ref-chip">{{ refLabel(r) }}</span>
              </div>
            </div>
          </div>
        </div>

        <div class="chat-input-bar">
          <input
            v-model="question"
            class="chat-input"
            placeholder="输入问题，Enter 发送…"
            :disabled="streaming"
            @keyup.enter="send()"
          />
          <button type="button" class="send-btn" :disabled="streaming || !question.trim()" @click="send()">
            <el-icon><Promotion /></el-icon>
          </button>
        </div>
      </section>

      <!-- 右：上下文面板 -->
      <aside class="glass-mid ai-context">
        <div class="ctx-title"><el-icon><Collection /></el-icon>上下文与来源</div>
        <p class="ctx-desc">AI 回答会基于你保存的数字资产，并在此列出引用来源，不凭空编造。</p>
        <div class="ctx-block">
          <div class="ctx-block-title">可检索资产</div>
          <div class="ctx-pill" v-for="item in assets" :key="item.label">
            <span class="ctx-dot" :style="{ background: item.color }" />
            <span>{{ item.label }}</span>
            <strong>{{ item.count }}</strong>
          </div>
        </div>
        <div class="ctx-block">
          <div class="ctx-block-title">使用建议</div>
          <ul class="ctx-tips">
            <li>问具体技术点，如「Redis 缓存穿透怎么解决」</li>
            <li>回溯历史，如「我之前遇到过哪些 JWT 问题」</li>
            <li>回答下方的引用来源可点开对应资料</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { ChatDotRound, Collection, MagicStick, Plus, Promotion } from '@element-plus/icons-vue'
import {
  aiChatStream, getDashboardApi, listConversationsApi, getConversationApi,
  type ChatEvent, type ConversationVO
} from '@/api/aurora'

interface Msg { role: 'user' | 'assistant'; content: string; refs?: unknown[] }
const conversations = ref<ConversationVO[]>([])
const conversationId = ref<number | undefined>(undefined)
const messages = ref<Msg[]>([])
const question = ref('')
const streaming = ref(false)
const scrollEl = ref<HTMLElement | null>(null)
const assets = ref([
  { label: '活跃项目', color: '#6ba4ff', count: '—' },
  { label: '技术知识', color: '#46dfae', count: '—' },
  { label: '代码片段', color: '#f5b25e', count: '—' },
  { label: 'Bug 经验', color: '#f87f8f', count: '—' }
])
const suggestions = [
  '我之前有没有遇到过 JWT 相关的问题？',
  'Spring 事务传播机制要点是什么？',
  '帮我总结一下最近沉淀的知识'
]
const refLabel = (r: unknown): string => {
  if (typeof r === 'string') return r
  if (r && typeof r === 'object') {
    const o = r as Record<string, unknown>
    return String(o.title || o.name || o.sourceType || '引用资料')
  }
  return '引用资料'
}
async function scrollBottom() { await nextTick(); if (scrollEl.value) scrollEl.value.scrollTop = scrollEl.value.scrollHeight }

async function load() {
  const [conv, dash] = await Promise.allSettled([listConversationsApi(), getDashboardApi()])
  if (conv.status === 'fulfilled') conversations.value = conv.value.records || []
  if (dash.status === 'fulfilled') {
    const s = dash.value.stats
    assets.value[0].count = String(s.activeProjectCount ?? 0)
    assets.value[1].count = String(s.knowledgeCount ?? 0)
    assets.value[3].count = String(s.resolvedBugCount ?? 0)
  }
}
async function openConversation(id: number) {
  conversationId.value = id
  const res = await getConversationApi(id).catch(() => null)
  if (res) messages.value = (res.messages || []).map((m) => ({ role: m.role === 'user' ? 'user' : 'assistant', content: m.content }))
  await scrollBottom()
}
function newChat() { conversationId.value = undefined; messages.value = [] }

async function send(preset?: string) {
  const text = (preset || question.value).trim()
  if (!text || streaming.value) return
  question.value = ''
  messages.value.push({ role: 'user', content: text })
  const aiMsg: Msg = { role: 'assistant', content: '' }
  messages.value.push(aiMsg)
  streaming.value = true
  await scrollBottom()
  try {
    await aiChatStream(text, (ev: ChatEvent) => {
      if (ev.type === 'meta' && ev.conversationId) {
        conversationId.value = Number(ev.conversationId)
        if (ev.references) aiMsg.refs = Array.isArray(ev.references) ? ev.references : []
      } else if (ev.type === 'delta' && ev.content) {
        aiMsg.content += ev.content
        void scrollBottom()
      } else if (ev.type === 'done') {
        if (ev.references) aiMsg.refs = Array.isArray(ev.references) ? ev.references : []
      } else if (ev.type === 'error') {
        aiMsg.content = aiMsg.content || `请求失败：${ev.message || '请稍后重试'}`
      }
    }, conversationId.value)
    await load()
  } catch {
    aiMsg.content = aiMsg.content || 'AI 服务暂时不可用，请稍后重试'
  } finally {
    streaming.value = false
    await scrollBottom()
  }
}
onMounted(load)
</script>

<style scoped>
.ai-page { display: flex; flex-direction: column; gap: 18px; }
.ai-shell { display: grid; grid-template-columns: 220px minmax(0, 1fr) 250px; gap: 14px; height: min(74vh, 720px); }
.ai-sidebar, .ai-chat, .ai-context { border-radius: 18px; overflow: hidden; }
.ai-sidebar { display: flex; flex-direction: column; padding: 14px; }
.new-chat {
  display: flex; align-items: center; justify-content: center; gap: 6px;
  height: 36px; border: 1px solid rgba(192, 132, 252, 0.35); border-radius: 10px;
  background: rgba(192, 132, 252, 0.16); color: #e0c8ff;
  font-family: inherit; font-size: 13px; font-weight: 600; cursor: pointer;
}
.side-label { margin: 18px 6px 8px; font-size: 10px; letter-spacing: 1.2px; color: var(--devos-color-text-muted); }
.conv-list { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 3px; }
.conv-item {
  display: flex; align-items: center; gap: 8px; padding: 9px 10px;
  border: 0; border-radius: 9px; background: transparent; color: var(--devos-color-text-secondary);
  font-family: inherit; font-size: 12.5px; cursor: pointer; text-align: left;
}
.conv-item:hover { background: rgba(255, 255, 255, 0.06); color: #fff; }
.conv-item.active { background: rgba(192, 132, 252, 0.18); color: #fff; }
.conv-title { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.conv-count { font-size: 10px; color: var(--devos-color-text-muted); }
.side-empty { padding: 20px 8px; font-size: 12px; color: var(--devos-color-text-muted); }

.ai-chat { display: flex; flex-direction: column; }
.chat-head { display: flex; align-items: center; gap: 12px; padding: 14px 18px; border-bottom: 1px solid rgba(255, 255, 255, 0.07); }
.chat-badge { display: inline-flex; align-items: center; gap: 6px; font-size: 14px; font-weight: 600; color: #e0c8ff; }
.chat-badge .el-icon { color: #c084fc; }
.chat-model { font-size: 11.5px; color: var(--devos-color-text-muted); }
.chat-body { flex: 1; overflow-y: auto; padding: 20px; }
.chat-welcome { text-align: center; padding: 50px 20px; }
.welcome-orb { width: 56px; height: 56px; margin: 0 auto 16px; border-radius: 18px; display: grid; place-items: center; font-size: 24px; color: #fff; background: linear-gradient(135deg, #c084fc, #6b5cff); box-shadow: 0 12px 30px rgba(192, 132, 252, 0.4); }
.chat-welcome h3 { font-size: 18px; color: #fff; }
.chat-welcome p { margin-top: 8px; font-size: 13px; color: var(--devos-color-text-secondary); }
.suggestions { display: flex; flex-direction: column; align-items: center; gap: 8px; margin-top: 22px; }
.suggestions button { padding: 8px 16px; border-radius: 999px; border: 1px solid rgba(255, 255, 255, 0.12); background: rgba(255, 255, 255, 0.05); color: var(--devos-color-text-secondary); font-family: inherit; font-size: 12px; cursor: pointer; }
.suggestions button:hover { color: #fff; border-color: rgba(192, 132, 252, 0.45); }
.msg { display: flex; gap: 11px; margin-bottom: 18px; }
.msg.user { flex-direction: row-reverse; }
.msg-avatar { width: 30px; height: 30px; border-radius: 9px; flex: none; display: grid; place-items: center; font-size: 11px; font-weight: 700; color: #fff; background: rgba(255, 255, 255, 0.12); }
.msg.assistant .msg-avatar { background: linear-gradient(135deg, #c084fc, #6b5cff); }
.msg-content { max-width: 78%; }
.msg-text { padding: 11px 14px; border-radius: 13px; font-size: 13px; line-height: 1.75; white-space: pre-wrap; color: var(--devos-color-text); background: rgba(255, 255, 255, 0.06); }
.msg.user .msg-text { background: rgba(192, 132, 252, 0.2); border: 1px solid rgba(192, 132, 252, 0.28); }
.msg-refs { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; margin-top: 8px; }
.ref-label { font-size: 10.5px; color: var(--devos-color-text-muted); }
.ref-chip { padding: 2px 8px; border-radius: 6px; font-size: 10.5px; color: #d8c8ff; background: rgba(192, 132, 252, 0.14); border: 1px solid rgba(192, 132, 252, 0.25); }
.chat-input-bar { display: flex; gap: 8px; padding: 12px 14px; border-top: 1px solid rgba(255, 255, 255, 0.07); }
.chat-input { flex: 1; height: 40px; padding: 0 14px; border: 1px solid rgba(255, 255, 255, 0.12); border-radius: 10px; background: rgba(12, 16, 38, 0.6); color: var(--devos-color-text); font-size: 13px; font-family: inherit; outline: none; }
.chat-input:focus { border-color: #c084fc; }
.send-btn { width: 40px; height: 40px; border: 0; border-radius: 10px; background: linear-gradient(135deg, #c084fc, #6b5cff); color: #fff; font-size: 16px; cursor: pointer; }
.send-btn:disabled { opacity: 0.5; }

.ai-context { padding: 18px; }
.ctx-title { display: flex; align-items: center; gap: 7px; font-size: 14px; font-weight: 600; color: #fff; }
.ctx-title .el-icon { color: #c084fc; }
.ctx-desc { margin-top: 8px; font-size: 12px; line-height: 1.7; color: var(--devos-color-text-secondary); }
.ctx-block { margin-top: 20px; }
.ctx-block-title { font-size: 10px; letter-spacing: 1.2px; color: var(--devos-color-text-muted); margin-bottom: 10px; }
.ctx-pill { display: flex; align-items: center; gap: 8px; padding: 8px 10px; margin-bottom: 6px; border-radius: 9px; background: rgba(255, 255, 255, 0.05); font-size: 12px; color: var(--devos-color-text-secondary); }
.ctx-pill strong { margin-left: auto; color: #fff; }
.ctx-dot { width: 7px; height: 7px; border-radius: 50%; }
.ctx-tips { padding-left: 16px; font-size: 11.5px; line-height: 1.9; color: var(--devos-color-text-secondary); list-style: disc; }
@media (max-width: 1100px) { .ai-shell { grid-template-columns: 180px 1fr; } .ai-context { display: none; } }
@media (max-width: 720px) { .ai-shell { grid-template-columns: 1fr; } .ai-sidebar { display: none; } }
</style>
