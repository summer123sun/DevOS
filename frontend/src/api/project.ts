import service, { get, post, put } from './request'

/* ---------- 枚举与常量 ---------- */

/** 项目状态：0 规划中 / 1 进行中 / 2 维护中 / 3 已归档 */
export type ProjectStatus = 0 | 1 | 2 | 3

/** 任务状态：0 待办 / 1 进行中 / 2 已完成 / 3 已取消 */
export type TaskStatus = 0 | 1 | 2 | 3

/** 任务优先级：0 低 / 1 中 / 2 高 / 3 紧急 */
export type TaskPriority = 0 | 1 | 2 | 3

/** 项目事件类型：0 手工记录 / 1 任务变更 / 2 内容关联 / 3 状态流转 */
export type EventType = 0 | 1 | 2 | 3

/** 项目列表排序白名单 */
export type ProjectSort = 'lastActiveAt,desc' | 'createdAt,desc' | 'name,asc'

export const DEFAULT_PROJECT_SORT: ProjectSort = 'lastActiveAt,desc'

export const PROJECT_SORT_OPTIONS: ReadonlyArray<{ value: ProjectSort; label: string }> = [
  { value: 'lastActiveAt,desc', label: '最近活动' },
  { value: 'createdAt,desc', label: '创建时间' },
  { value: 'name,asc', label: '项目名称' }
]

export const PROJECT_STATUS_LABELS: Record<ProjectStatus, string> = {
  0: '规划中',
  1: '进行中',
  2: '维护中',
  3: '已归档'
}

export const PROJECT_STATUS_OPTIONS: ReadonlyArray<{ value: ProjectStatus; label: string }> = [
  { value: 0, label: '规划中' },
  { value: 1, label: '进行中' },
  { value: 2, label: '维护中' },
  { value: 3, label: '已归档' }
]

export const TASK_STATUS_LABELS: Record<TaskStatus, string> = {
  0: '待办',
  1: '进行中',
  2: '已完成',
  3: '已取消'
}

export const TASK_STATUS_OPTIONS: ReadonlyArray<{ value: TaskStatus; label: string }> = [
  { value: 0, label: '待办' },
  { value: 1, label: '进行中' },
  { value: 2, label: '已完成' },
  { value: 3, label: '已取消' }
]

export const TASK_PRIORITY_LABELS: Record<TaskPriority, string> = {
  0: '低',
  1: '中',
  2: '高',
  3: '紧急'
}

export const TASK_PRIORITY_OPTIONS: ReadonlyArray<{ value: TaskPriority; label: string }> = [
  { value: 0, label: '低' },
  { value: 1, label: '中' },
  { value: 2, label: '高' },
  { value: 3, label: '紧急' }
]

export const EVENT_TYPE_LABELS: Record<EventType, string> = {
  0: '手工记录',
  1: '任务变更',
  2: '内容关联',
  3: '状态流转'
}

/** 事件关联对象类型：1 知识 / 2 代码 / 3 Bug / 4 任务 */
export const EVENT_REF_TYPE_LABELS: Record<number, string> = {
  1: '知识',
  2: '代码',
  3: 'Bug',
  4: '任务'
}

/* ---------- 数据结构 ---------- */

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface ProjectVO {
  id: string
  name: string
  description: string | null
  techStack: string | null
  status: ProjectStatus
  repoUrl: string | null
  startDate: string | null
  archivedAt: string | null
  lastActiveAt: string | null
  createdAt: string
  updatedAt: string
  version: number
  knowledgeCount: number
  snippetCount: number
  bugCount: number
  openTaskCount: number
}

export interface TaskVO {
  id: string
  projectId: string
  title: string
  description: string | null
  priority: TaskPriority
  status: TaskStatus
  dueDate: string | null
  finishedAt: string | null
  sortNo: number | null
  version: number
  createdAt: string
  updatedAt: string
  overdue: boolean
}

export interface EventVO {
  id: string
  projectId: string
  eventType: EventType
  title: string
  content: string | null
  refType: number | null
  refId: string | null
  createdAt: string
  updatedAt: string
}

export interface ProjectOverviewVO {
  project: ProjectVO
  knowledgeCount: number
  snippetCount: number
  bugCount: number
  openTaskCount: number
  taskCount: number
  recentEvents: EventVO[]
}

export interface IdResult {
  id: string
}

/* ---------- 请求参数 ---------- */

export interface ProjectListQuery {
  page?: number
  size?: number
  status?: ProjectStatus
  keyword?: string
  sort?: ProjectSort
}

export interface CreateProjectPayload {
  name: string
  description?: string
  techStack?: string
  repoUrl?: string
  startDate?: string
}

export interface UpdateProjectPayload {
  name?: string
  description?: string
  techStack?: string
  status?: ProjectStatus
  repoUrl?: string
  startDate?: string
  version: number
}

export interface TaskListQuery {
  page?: number
  size?: number
  status?: TaskStatus
  priority?: TaskPriority
}

export interface CreateTaskPayload {
  title: string
  description?: string
  priority?: TaskPriority
  dueDate?: string
  sortNo?: number
}

export interface UpdateTaskPayload {
  title?: string
  description?: string
  priority?: TaskPriority
  dueDate?: string
  sortNo?: number
}

export interface EventListQuery {
  page?: number
  size?: number
}

export interface CreateEventPayload {
  title: string
  content?: string
  eventType?: EventType
}

export interface UpdateEventPayload {
  title?: string
  content?: string
}

/* ---------- 接口封装 ---------- */

function patch<T>(url: string, data?: unknown): Promise<T> {
  return service.patch(url, data) as unknown as Promise<T>
}

function remove<T>(url: string): Promise<T> {
  return service.delete(url) as unknown as Promise<T>
}

/** 分页查询项目列表 */
export function listProjectsApi(params: ProjectListQuery): Promise<PageResult<ProjectVO>> {
  return get<PageResult<ProjectVO>>('/projects', { params })
}

/** 新建项目 */
export function createProjectApi(data: CreateProjectPayload): Promise<ProjectVO> {
  return post<ProjectVO>('/projects', data)
}

/** 项目详情概览（silent 为 true 时由页面自行展示错误状态） */
export function getProjectOverviewApi(id: string, silent = false): Promise<ProjectOverviewVO> {
  return get<ProjectOverviewVO>(`/projects/${id}/overview`, { silent })
}

/** 编辑项目 / 项目状态流转（version 为乐观锁版本号，必传） */
export function updateProjectApi(id: string, data: UpdateProjectPayload): Promise<ProjectVO> {
  return put<ProjectVO>(`/projects/${id}`, data)
}

/** 删除项目（软删除，任务与日志同步隐藏，知识/代码/Bug 解除项目关联） */
export function deleteProjectApi(id: string): Promise<IdResult> {
  return remove<IdResult>(`/projects/${id}`)
}

/** 分页查询项目任务 */
export function listTasksApi(projectId: string, params: TaskListQuery = {}): Promise<PageResult<TaskVO>> {
  return get<PageResult<TaskVO>>(`/projects/${projectId}/tasks`, { params })
}

/** 新建任务 */
export function createTaskApi(projectId: string, data: CreateTaskPayload): Promise<TaskVO> {
  return post<TaskVO>(`/projects/${projectId}/tasks`, data)
}

/** 任务状态流转 */
export function changeTaskStatusApi(taskId: string, targetStatus: TaskStatus): Promise<TaskVO> {
  return patch<TaskVO>(`/tasks/${taskId}/status`, { targetStatus })
}

/** 编辑任务 */
export function updateTaskApi(taskId: string, data: UpdateTaskPayload): Promise<TaskVO> {
  return put<TaskVO>(`/tasks/${taskId}`, data)
}

/** 删除任务（软删除） */
export function deleteTaskApi(taskId: string): Promise<IdResult> {
  return remove<IdResult>(`/tasks/${taskId}`)
}

/** 分页查询项目开发日志（时间倒序） */
export function listEventsApi(projectId: string, params: EventListQuery = {}): Promise<PageResult<EventVO>> {
  return get<PageResult<EventVO>>(`/projects/${projectId}/events`, { params })
}

/** 新增手工开发日志 */
export function createEventApi(projectId: string, data: CreateEventPayload): Promise<EventVO> {
  return post<EventVO>(`/projects/${projectId}/events`, data)
}

/** 编辑手工开发日志 */
export function updateEventApi(projectId: string, eventId: string, data: UpdateEventPayload): Promise<EventVO> {
  return put<EventVO>(`/projects/${projectId}/events/${eventId}`, data)
}

/** 删除手工开发日志 */
export function deleteEventApi(projectId: string, eventId: string): Promise<IdResult> {
  return remove<IdResult>(`/projects/${projectId}/events/${eventId}`)
}

/* ---------- 状态机与辅助函数 ---------- */

/** 项目合法状态流转：0→1、1→2、2→3、3→1 */
const PROJECT_STATUS_TRANSITIONS: Record<ProjectStatus, ProjectStatus[]> = {
  0: [1],
  1: [2],
  2: [3],
  3: [1]
}

/** 任务合法状态流转：0→1/2/3、1→2/3、2→1、3→0 */
const TASK_STATUS_TRANSITIONS: Record<TaskStatus, TaskStatus[]> = {
  0: [1, 2, 3],
  1: [2, 3],
  2: [1],
  3: [0]
}

export function isProjectStatusTransitionAllowed(from: ProjectStatus, to: ProjectStatus): boolean {
  if (from === to) return false
  return (PROJECT_STATUS_TRANSITIONS[from] ?? []).includes(to)
}

export function isTaskStatusTransitionAllowed(from: TaskStatus, to: TaskStatus): boolean {
  if (from === to) return false
  return (TASK_STATUS_TRANSITIONS[from] ?? []).includes(to)
}

export interface TaskTransitionAction {
  target: TaskStatus
  label: string
}

/** 根据当前状态返回可执行的任务流转动作（开始 / 完成 / 取消 / 重开） */
export function getTaskTransitionActions(from: TaskStatus): TaskTransitionAction[] {
  return (TASK_STATUS_TRANSITIONS[from] ?? []).map((target) => ({
    target,
    label: getTaskTransitionLabel(from, target)
  }))
}

export function getTaskTransitionLabel(from: TaskStatus, to: TaskStatus): string {
  if (to === 2) return '完成'
  if (to === 3) return '取消'
  if (from === 0 && to === 1) return '开始'
  return '重开'
}

/** 技术栈按中英文逗号拆分，用于详情头部标签展示 */
export function splitTechStack(techStack: string | null | undefined): string[] {
  if (!techStack) return []
  return techStack
    .split(/[,，]/)
    .map((item) => item.trim())
    .filter(Boolean)
}

/** 后端时间统一为 yyyy-MM-dd HH:mm:ss，空值显示占位符 */
export function formatDateTime(value: string | null | undefined): string {
  return value && value.trim() ? value : '—'
}

/** 本地今天日期 yyyy-MM-dd */
export function getTodayString(): string {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/** 任务是否逾期：早于今天且未完成（已完成 / 已取消不算逾期） */
export function isTaskOverdue(task: Pick<TaskVO, 'dueDate' | 'status' | 'overdue'>): boolean {
  if (task.status === 2 || task.status === 3) return false
  if (task.overdue) return true
  return Boolean(task.dueDate && task.dueDate < getTodayString())
}

export function hasEventRef(event: Pick<EventVO, 'refType' | 'refId'>): boolean {
  return (
    event.refType !== null &&
    event.refType !== undefined &&
    event.refId !== null &&
    event.refId !== undefined &&
    event.refId !== ''
  )
}

export function describeEventRef(event: Pick<EventVO, 'refType' | 'refId'>): string {
  const typeLabel =
    event.refType !== null && event.refType !== undefined
      ? EVENT_REF_TYPE_LABELS[event.refType] ?? `类型 ${event.refType}`
      : '对象'
  return `${typeLabel} #${event.refId ?? ''}`
}
