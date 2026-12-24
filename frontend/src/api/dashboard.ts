import { get, post } from './request'
import type { IdResult } from './types'

/* ---------- 枚举与常量 ---------- */

/** 最近动态的对象类型：1 项目 / 2 知识 / 3 代码 / 4 Bug / 5 学习记录 */
export type ActivityObjType = 1 | 2 | 3 | 4 | 5

export const ACTIVITY_OBJ_LABELS: Record<number, string> = {
  1: '项目',
  2: '知识',
  3: '代码',
  4: 'Bug',
  5: '学习记录'
}

export const TASK_PRIORITY_LABELS: Record<number, string> = {
  0: '低',
  1: '中',
  2: '高',
  3: '紧急'
}

/** 优先级胶囊样式（配合文字标签使用，不只依赖颜色传递信息） */
export const TASK_PRIORITY_CLASS: Record<number, string> = {
  0: 'badge-plain',
  1: 'badge-info',
  2: 'badge-warning',
  3: 'badge-danger'
}

/* ---------- 数据结构 ---------- */

export interface DashboardStats {
  activeProjectCount: number
  todoTaskCount: number
  knowledgeCount: number
  resolvedBugCount: number
}

/** 最近动态（来源 memory_item） */
export interface DashboardActivity {
  objType: ActivityObjType
  objId: string
  title: string
  summary: string | null
  route: string
  updatedAt: string
}

/** 工作台里的学习目标（复用成长模块 GoalVO 的字段子集） */
export interface DashboardGoal {
  id: string
  title: string
  description: string | null
  targetDate: string | null
  progress: number
  status: number
  recordCount: number
  createdAt: string
  updatedAt: string
}

/** 工作台待办任务（status < 2） */
export interface DashboardTask {
  id: string
  projectId: string
  projectName: string | null
  title: string
  priority: number
  status: number
  dueDate: string | null
  overdue: boolean
}

/** 常用代码片段（按复制次数倒序前 3 条） */
export interface DashboardSnippet {
  id: string
  projectId: string | null
  title: string
  language: string
  description: string | null
  copyCount: number
}

/** API-35 工作台概览（一次聚合） */
export interface DashboardVO {
  stats: DashboardStats
  recentActivities: DashboardActivity[]
  goals: DashboardGoal[]
  todoTasks: DashboardTask[]
  topSnippets: DashboardSnippet[]
}

/* ---------- 接口封装 ---------- */

/** API-35 工作台概览数据；silent 为 true 时由页面自行展示错误态 */
export function getDashboardApi(silent = false): Promise<DashboardVO> {
  return get<DashboardVO>('/dashboard', { silent })
}

/**
 * 复制代码片段（复用队友 B 的 API-24，仅用于工作台“常用片段”点击复制）。
 * 返回内容由页面写入剪贴板；接口未就绪时由页面提示错误，不伪造成功。
 */
export function copySnippetApi(id: string): Promise<{ code: string; content: string; copyCount: number }> {
  return post<{ code: string; content: string; copyCount: number }>(`/snippets/${id}/copy`, undefined, {
    silent: true
  })
}

/** 工作台常用类型别名，便于页面引用的同时保持语义清晰 */
export type { IdResult }
