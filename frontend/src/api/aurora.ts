import { get, post, getToken } from './request'

/* 工作台聚合（API-35） */
export interface DashboardStats {
  activeProjectCount: number
  todoTaskCount: number
  knowledgeCount: number
  resolvedBugCount: number
}
export interface ActivityVO {
  objType: number
  objId: string
  title: string
  summary: string | null
  route: string | null
  updatedAt: string
}
export interface TaskBriefVO {
  id: number
  projectId: number
  projectName: string
  title: string
  priority: number
  status: number
  dueDate: string | null
  overdue: boolean
}
export interface SnippetBriefVO {
  id: number
  projectId: number | null
  title: string
  language: string
  description: string | null
  copyCount: number
}
export interface DashboardVO {
  stats: DashboardStats
  recentActivities: ActivityVO[]
  goals: GoalVO[]
  todoTasks: TaskBriefVO[]
  topSnippets: SnippetBriefVO[]
}
export function getDashboardApi(): Promise<DashboardVO> {
  return get<DashboardVO>('/dashboard')
}

/* 全局检索（API-29） */
export interface SearchHitVO {
  sourceType: string
  sourceId: number
  title: string
  snippet: string | null
  summary: string | null
  hitField: string | null
  route: string | null
  score: number | null
  updatedAt: string | null
}
export interface SearchGroupVO {
  type: string
  typeName: string
  total: number
  page: number
  size: number
  records: SearchHitVO[]
}
export interface SearchResultVO {
  total: number
  took: number
  query: string | null
  groups: SearchGroupVO[]
}
export function searchApi(params: { q?: string; type?: string; page?: number; size?: number }): Promise<SearchResultVO> {
  return get<SearchResultVO>('/search', { params })
}

/* 个人成长（API-36/37） */
export interface GoalVO {
  id: number
  title: string
  description: string | null
  targetDate: string | null
  progress: number
  status: number
  recordCount: number
  createdAt: string
  updatedAt: string
}
export interface RecordVO {
  id: number
  goalId: number | null
  goalTitle: string | null
  content: string
  studyDate: string
  durationMinutes: number
  createdAt: string
}
export interface MonthlyStatVO {
  month: string
  totalMinutes: number
  recordCount: number
}
export interface GrowthVO {
  goals: GoalVO[]
  records: RecordVO[]
  monthlyStats: MonthlyStatVO[]
  totalMinutes: number
}
export function getGrowthApi(): Promise<GrowthVO> {
  return get<GrowthVO>('/goals')
}
export function saveGoalApi(data: {
  id?: number
  title: string
  description?: string
  targetDate?: string
  progress?: number
}): Promise<GoalVO> {
  return post<GoalVO>('/goals', data)
}

/* AI 会话（API-43/44） */
export interface ConversationVO {
  id: number
  title: string
  model: string | null
  messageCount: number
  createdAt: string
  updatedAt: string
}
export interface MessageVO {
  id: number
  role: string
  content: string
  citations?: unknown
  createdAt: string
}
export interface ConversationDetailVO {
  id: number
  title: string
  model: string | null
  createdAt: string
  updatedAt: string
  messages: MessageVO[]
}
export function listConversationsApi(): Promise<{ records: ConversationVO[]; total: number }> {
  return get('/ai/conversations', { params: { page: 1, size: 50 } })
}
export function getConversationApi(id: number): Promise<ConversationDetailVO> {
  return get<ConversationDetailVO>(`/ai/conversations/${id}`)
}
export interface ChatEvent {
  type: 'meta' | 'delta' | 'done' | 'error'
  conversationId?: string
  messageId?: string
  content?: string
  references?: unknown
  code?: number
  message?: string
}
/** SSE 流式 AI 问答：逐块回调流式文本，meta/done 回调元信息 */
export async function aiChatStream(
  question: string,
  onEvent: (ev: ChatEvent) => void,
  conversationId?: number
): Promise<void> {
  const resp = await fetch('/api/ai/chat', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'text/event-stream',
      Authorization: `Bearer ${getToken() || ''}`
    },
    body: JSON.stringify({ question, conversationId })
  })
  if (!resp.ok || !resp.body) throw new Error('AI 服务暂不可用')
  const reader = resp.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split('\n')
    buffer = lines.pop() ?? ''
    for (const line of lines) {
      const trimmed = line.trim()
      if (!trimmed.startsWith('data:')) continue
      try {
        onEvent(JSON.parse(trimmed.slice(5).trim()) as ChatEvent)
      } catch { /* 忽略非 JSON 行 */ }
    }
  }
}
