import service, { get, post, put } from './request'

/* ---------- 枚举与常量 ---------- */

/** 受控语言词表（Q5：不新增 other，未收录语言归入 text） */
export type SnippetLanguage = 'java' | 'sql' | 'js' | 'ts' | 'vue' | 'shell' | 'text'

export const SNIPPET_LANGUAGES: ReadonlyArray<{ value: SnippetLanguage; label: string }> = [
  { value: 'java', label: 'Java' },
  { value: 'sql', label: 'SQL' },
  { value: 'js', label: 'JavaScript' },
  { value: 'ts', label: 'TypeScript' },
  { value: 'vue', label: 'Vue' },
  { value: 'shell', label: 'Shell' },
  { value: 'text', label: 'Text' }
]

export const SNIPPET_LANGUAGE_LABELS: Record<SnippetLanguage, string> = {
  java: 'Java', sql: 'SQL', js: 'JavaScript', ts: 'TypeScript',
  vue: 'Vue', shell: 'Shell', text: 'Text'
}

export type SnippetSort = 'updatedAt,desc' | 'createdAt,desc' | 'title,asc' | 'copyCount,desc'
export const DEFAULT_SNIPPET_SORT: SnippetSort = 'updatedAt,desc'

export const SNIPPET_SORT_OPTIONS: ReadonlyArray<{ value: SnippetSort; label: string }> = [
  { value: 'updatedAt,desc', label: '最近更新' },
  { value: 'createdAt,desc', label: '创建时间' },
  { value: 'title,asc', label: '标题' },
  { value: 'copyCount,desc', label: '复制次数' }
]

/* ---------- 数据结构 ---------- */

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface IdResult {
  id: string
}

export interface NamedVO {
  id: string
  name: string
  color?: string | null
}

/** API-22 列表项（不含代码正文，正文走 API-42） */
export interface SnippetVO {
  id: string
  title: string
  language: SnippetLanguage
  description: string | null
  projectId: string | null
  projectName: string | null
  copyCount: number
  version: number
  createdAt: string
  updatedAt: string
  tags: NamedVO[]
}

/** API-42 详情 */
export interface SnippetDetailVO {
  id: string
  title: string
  language: SnippetLanguage
  code: string
  description: string | null
  projectId: string | null
  projectName: string | null
  tags: NamedVO[]
  copyCount: number
  version: number
  createdAt: string
  updatedAt: string
}

/** API-24 复制响应：code 与 content 均为代码正文，前端使用 content */
export interface CopyVO {
  code: string
  content: string
  copyCount: number
}

/* ---------- 请求参数 ---------- */

export interface SnippetListQuery {
  page?: number
  size?: number
  language?: SnippetLanguage
  tagId?: string
  keyword?: string
  sort?: SnippetSort
}

export interface CreateSnippetPayload {
  title: string
  code: string
  language?: SnippetLanguage
  description?: string
  projectId?: string
  tagIds?: string[]
}

export interface UpdateSnippetPayload {
  version: number
  title?: string
  code?: string
  language?: SnippetLanguage
  description?: string
  /** 传 '0' 表示清空项目关联 */
  projectId?: string
  tagIds?: string[]
}

/* ---------- 接口封装 ---------- */

function remove<T>(url: string): Promise<T> {
  return service.delete(url) as unknown as Promise<T>
}

/** API-22 分页查询代码片段 */
export function listSnippetsApi(params: SnippetListQuery): Promise<PageResult<SnippetVO>> {
  return get<PageResult<SnippetVO>>('/snippets', { params })
}

/** API-23 保存代码片段 */
export function createSnippetApi(data: CreateSnippetPayload): Promise<SnippetVO> {
  return post<SnippetVO>('/snippets', data)
}

/** API-42 代码片段详情 */
export function getSnippetApi(id: string, silent = false): Promise<SnippetDetailVO> {
  return get<SnippetDetailVO>(`/snippets/${id}`, { silent })
}

/** G-03 修改代码片段 */
export function updateSnippetApi(id: string, data: UpdateSnippetPayload): Promise<SnippetVO> {
  return put<SnippetVO>(`/snippets/${id}`, data)
}

/** G-03 逻辑删除 */
export function deleteSnippetApi(id: string): Promise<IdResult> {
  return remove<IdResult>(`/snippets/${id}`)
}

/** API-24 复制：copy_count+1 并返回代码正文 */
export function copySnippetApi(id: string): Promise<CopyVO> {
  return post<CopyVO>(`/snippets/${id}/copy`)
}

/* ---------- 辅助函数 ---------- */

export function formatDateTime(value: string | null | undefined): string {
  return value && value.trim() ? value : '—'
}
