import { get, post } from './request'
import service from './request'
import { ApiError } from './request'

/* ---------- 枚举与常量 ---------- */

/** 学习目标状态：0 进行中 / 1 已完成 / 2 已放弃 */
export type GoalStatus = 0 | 1 | 2

export const GOAL_STATUS_LABELS: Record<GoalStatus, string> = {
  0: '进行中',
  1: '已完成',
  2: '已放弃'
}

/* ---------- 数据结构 ---------- */

export interface GoalVO {
  id: string
  title: string
  description: string | null
  /** 目标日期 yyyy-MM-dd */
  targetDate: string | null
  /** 进度 0～100 */
  progress: number
  status: GoalStatus
  recordCount: number
  createdAt: string
  updatedAt: string
}

export interface RecordVO {
  id: string
  goalId: string | null
  goalTitle: string | null
  content: string
  /** 学习日期 yyyy-MM-dd（后端字段为 studyDate） */
  studyDate: string | null
  durationMinutes: number | null
  createdAt: string
}

/** 近 6 个月月度投入 */
export interface MonthlyStatVO {
  /** yyyy-MM */
  month: string
  totalMinutes: number
  recordCount: number
}

/** API-36 个人成长总览 */
export interface GrowthVO {
  goals: GoalVO[]
  records: RecordVO[]
  monthlyStats: MonthlyStatVO[]
  totalMinutes: number
}

/* ---------- 请求参数 ---------- */

export interface GoalSavePayload {
  /** 有 id 为更新，无 id 为新增 */
  id?: string
  title: string
  description?: string
  targetDate?: string | null
  progress?: number
  status?: GoalStatus
}

export interface LearningRecordPayload {
  goalId?: string | null
  content: string
  /** 不传默认当天 */
  studyDate?: string
  durationMinutes?: number
}

/* ---------- 接口封装 ---------- */

/** API-36 查询学习目标、学习记录与近 6 个月统计 */
export function getGrowthApi(silent = false): Promise<GrowthVO> {
  return get<GrowthVO>('/goals', { silent })
}

/** API-37 新增或更新学习目标 */
export function saveGoalApi(data: GoalSavePayload): Promise<GoalVO> {
  return post<GoalVO>('/goals', data)
}

/** API-47 新增学习记录（每条推动目标进度 +10%，上限 100） */
export function createLearningRecordApi(data: LearningRecordPayload): Promise<RecordVO> {
  return post<RecordVO>('/learning-records', data)
}

/** API-48 删除学习记录 */
export function deleteLearningRecordApi(id: string): Promise<{ id: string }> {
  return service.delete(`/learning-records/${id}`) as unknown as Promise<{ id: string }>
}

/* ---------- 导出个人资料包（API-38） ---------- */

/** 从 Content-Disposition / 账号与时间生成下载文件名 */
export function buildExportFileName(username: string): string {
  const now = new Date()
  const pad = (value: number): string => String(value).padStart(2, '0')
  const stamp =
    `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}` +
    `-${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`
  const safeName = (username || 'user').replace(/[^\w.-]+/g, '_')
  return `devos-${safeName}-${stamp}.json`
}

/**
 * API-38 导出个人资料包。
 * 该接口直接返回附件 JSON（不包 Result），因此单独处理响应：
 * 正常时返回 Blob；服务端返回统一错误结构时转成 ApiError 抛出。
 */
export async function exportArchiveApi(): Promise<Blob> {
  const data = (await service.get('/export', { responseType: 'blob' })) as unknown
  if (data instanceof Blob) {
    // 错误响应也会走 blob（type 为 application/json），需要解析出业务错误码
    if (data.type.includes('json')) {
      const text = await data.text()
      try {
        const parsed = JSON.parse(text) as { code?: number; message?: string; traceId?: string }
        if (typeof parsed.code === 'number' && parsed.code !== 0) {
          throw new ApiError(parsed.code, parsed.message || '导出失败', parsed.traceId)
        }
      } catch (error) {
        if (error instanceof ApiError) throw error
        // 不是统一错误结构：按正常 JSON 文件返回
      }
    }
    return data
  }
  throw new ApiError(-1, '导出失败，请稍后重试')
}

/** 触发浏览器下载 Blob */
export function downloadBlob(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}
