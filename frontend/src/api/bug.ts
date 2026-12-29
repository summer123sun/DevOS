import service, { get, post, put } from './request'

/* ---------- 枚举与常量 ---------- */

/** 0 待处理 / 1 排查中 / 2 已解决 / 3 已关闭 */
export type BugStatus = 0 | 1 | 2 | 3

export type BugSort = 'happenedAt,desc' | 'createdAt,desc' | 'updatedAt,desc' | 'title,asc'
export const DEFAULT_BUG_SORT: BugSort = 'happenedAt,desc'

export const BUG_STATUS_OPTIONS: ReadonlyArray<{ value: BugStatus; label: string }> = [
  { value: 0, label: '待处理' },
  { value: 1, label: '排查中' },
  { value: 2, label: '已解决' },
  { value: 3, label: '已关闭' }
]

export const BUG_STATUS_LABELS: Record<BugStatus, string> = {
  0: '待处理', 1: '排查中', 2: '已解决', 3: '已关闭'
}

export const BUG_SORT_OPTIONS: ReadonlyArray<{ value: BugSort; label: string }> = [
  { value: 'happenedAt,desc', label: '发生时间' },
  { value: 'createdAt,desc', label: '登记时间' },
  { value: 'updatedAt,desc', label: '最近更新' },
  { value: 'title,asc', label: '标题' }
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

/** API-25 列表项 */
export interface BugVO {
  id: string
  title: string
  environment: string | null
  errorMessage: string | null
  status: BugStatus
  projectId: string | null
  projectName: string | null
  happenedAt: string | null
  resolvedAt: string | null
  createdAt: string
  updatedAt: string
  version: number
  hasSolution: boolean
}

/** API-41 解决方案 */
export interface BugSolutionVO {
  cause: string | null
  solution: string | null
  refUrl: string | null
  verified: number
  createdAt: string
  updatedAt: string
}

/** API-41 详情 */
export interface BugDetailVO {
  id: string
  title: string
  environment: string | null
  errorMessage: string | null
  reproduceStep: string | null
  status: BugStatus
  projectId: string | null
  projectName: string | null
  happenedAt: string | null
  resolvedAt: string | null
  solution: BugSolutionVO | null
  version: number
  createdAt: string
  updatedAt: string
}

/** API-28 相似历史问题 */
export interface SimilarBugVO {
  id: string
  title: string
  environment: string | null
  errorMessage: string | null
  status: BugStatus
  route: string
  score: number | null
  updatedAt: string
}

/* ---------- 请求参数 ---------- */

export interface BugListQuery {
  page?: number
  size?: number
  projectId?: string
  status?: BugStatus
  keyword?: string
  sort?: BugSort
}

export interface CreateBugPayload {
  title: string
  environment?: string
  errorMessage?: string
  reproduceStep?: string
  status?: 0 | 1
  projectId?: string
  happenedAt?: string
}

export interface UpdateBugPayload {
  version: number
  title?: string
  environment?: string
  errorMessage?: string
  reproduceStep?: string
  /** 单向相邻流转 0→1→2→3 */
  status?: BugStatus
  /** 传 '0' 表示清空项目关联 */
  projectId?: string
  happenedAt?: string
}

export interface BugSolutionPayload {
  cause?: string
  solution?: string
  refUrl?: string
  verified?: 0 | 1
}

/* ---------- 接口封装 ---------- */

function remove<T>(url: string): Promise<T> {
  return service.delete(url) as unknown as Promise<T>
}

/** API-25 分页查询 Bug 记录 */
export function listBugsApi(params: BugListQuery): Promise<PageResult<BugVO>> {
  return get<PageResult<BugVO>>('/bugs', { params })
}

/** API-26 登记 Bug */
export function createBugApi(data: CreateBugPayload): Promise<BugVO> {
  return post<BugVO>('/bugs', data)
}

/** API-41 Bug 详情 */
export function getBugApi(id: string, silent = false): Promise<BugDetailVO> {
  return get<BugDetailVO>(`/bugs/${id}`, { silent })
}

/** G-04 修改 Bug（含状态流转与乐观锁） */
export function updateBugApi(id: string, data: UpdateBugPayload): Promise<BugVO> {
  return put<BugVO>(`/bugs/${id}`, data)
}

/** G-04 逻辑删除 Bug */
export function deleteBugApi(id: string): Promise<IdResult> {
  return remove<IdResult>(`/bugs/${id}`)
}

/** API-27 提交原因与解决方案 */
export function submitBugSolutionApi(id: string, data: BugSolutionPayload): Promise<BugVO> {
  return post<BugVO>(`/bugs/${id}/solution`, data)
}

/** API-28 相似历史问题推荐（前 5 条） */
export function listSimilarBugsApi(id: string): Promise<SimilarBugVO[]> {
  return get<SimilarBugVO[]>(`/bugs/${id}/similar`)
}

/* ---------- 辅助函数 ---------- */

export function formatDateTime(value: string | null | undefined): string {
  return value && value.trim() ? value : '—'
}

export function bugStatusClass(status: BugStatus): string {
  return `status-${status}`
}
