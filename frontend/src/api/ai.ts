import service, { get, post } from './request'
import type { PageQuery, PageResult } from './types'

/* ---------- 数据结构 ---------- */

/** 引用来源：对应后端 ReferenceVO（route 可直接跳详情） */
export interface ReferenceVO {
  sourceType: 'project' | 'knowledge' | 'snippet' | 'bug' | string
  sourceId: string
  title: string
  snippet: string | null
  route: string
}

/** 消息角色：0 用户 / 1 助手 */
export type MessageRole = 0 | 1

export interface MessageVO {
  id: string
  role: MessageRole
  content: string
  refs: ReferenceVO[] | null
  createdAt: string
}

export interface ConversationVO {
  id: string
  title: string
  model: string
  messageCount: number
  createdAt: string
  updatedAt: string
}

export interface ConversationDetailVO {
  id: string
  title: string
  model: string
  createdAt: string
  updatedAt: string
  messages: MessageVO[]
}

/** AI 保存为知识草稿的结果 */
export interface SavedKnowledgeVO {
  id: string
  title: string
  status: number
  sourceType: number
}

/** SSE 事件：meta / delta / done / error */
export interface ChatMetaEvent {
  type: 'meta' | 'done'
  conversationId: string
  messageId: string
  references: ReferenceVO[]
}

export interface ChatDeltaEvent {
  type: 'delta'
  content: string
}

export interface ChatErrorEvent {
  type: 'error'
  code: number
  message: string
}

export type ChatEvent = ChatMetaEvent | ChatDeltaEvent | ChatErrorEvent

/* ---------- 请求参数 ---------- */

export interface ChatPayload {
  question: string
  /** 不传表示新建会话 */
  conversationId?: string
}

export interface SaveKnowledgePayload {
  title: string
  content: string
  categoryId?: string
  sourceMessageId?: string
}

/* ---------- 接口封装 ---------- */

/** API-43 会话列表（按最近消息时间倒序） */
export function listConversationsApi(
  params: PageQuery = {},
  silent = false
): Promise<PageResult<ConversationVO>> {
  return get<PageResult<ConversationVO>>('/ai/conversations', { params, silent })
}

/** API-44 会话详情与历史消息；silent 为 true 时由页面展示错误态 */
export function getConversationApi(id: string, silent = false): Promise<ConversationDetailVO> {
  return get<ConversationDetailVO>(`/ai/conversations/${id}`, { silent })
}

/** API-45 重命名会话 */
export function renameConversationApi(id: string, title: string): Promise<ConversationVO> {
  return service.patch(`/ai/conversations/${id}`, { title }) as unknown as Promise<ConversationVO>
}

/** API-46 删除会话（服务端级联清理消息） */
export function deleteConversationApi(id: string): Promise<{ id: string }> {
  return service.delete(`/ai/conversations/${id}`) as unknown as Promise<{ id: string }>
}

/** API-34 用户确认后保存为知识草稿（source_type=2、status=0） */
export function saveAsKnowledgeApi(data: SaveKnowledgePayload): Promise<SavedKnowledgeVO> {
  return post<SavedKnowledgeVO>('/ai/save', data)
}

/** 解析一条 SSE data 文本为事件对象，无法识别时返回 null */
export function parseChatEvent(data: string): ChatEvent | null {
  try {
    const parsed = JSON.parse(data) as ChatEvent
    if (!parsed || typeof parsed !== 'object' || !('type' in parsed)) return null
    return parsed
  } catch {
    return null
  }
}
