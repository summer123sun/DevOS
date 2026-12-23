import axios, {
  AxiosError,
  type AxiosRequestConfig,
  type AxiosResponse,
  type InternalAxiosRequestConfig
} from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResponse } from './types'

declare module 'axios' {
  export interface AxiosRequestConfig {
    /** 为 true 时不在拦截器弹出全局错误提示，由调用方自行处理错误 */
    silent?: boolean
  }
}

/** localStorage 中保存 token 的键名 */
export const TOKEN_KEY = 'devos_token'

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) ?? ''
}

export function setToken(token: string): void {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}

/** 业务错误（code !== 0）或网络错误统一抛出的错误对象 */
export class ApiError extends Error {
  readonly code: number
  readonly traceId?: string

  constructor(code: number, message: string, traceId?: string) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.traceId = traceId
  }
}

/** 从任意异常中提取可展示的错误文案 */
export function getErrorMessage(error: unknown, fallback: string): string {
  if (error instanceof ApiError && error.message) return error.message
  if (error instanceof Error && error.message) return error.message
  return fallback
}

type UnauthorizedHandler = (hadToken: boolean) => void

let unauthorizedHandler: UnauthorizedHandler | null = null

/** 由 main.ts 注入：清除登录态并跳转登录页，避免 api 层直接依赖 store 与 router */
export function setUnauthorizedHandler(handler: UnauthorizedHandler): void {
  unauthorizedHandler = handler
}

const NETWORK_ERROR_MESSAGE = '网络异常，请稍后重试'

/** 统一处理未登录 / 凭证过期：清除本地 token 并通知外层清理登录态 */
function handleUnauthorized(): void {
  const hadToken = Boolean(getToken())
  clearToken()
  unauthorizedHandler?.(hadToken)
}

function handleBizError(res: ApiResponse, config?: AxiosRequestConfig): Promise<never> {
  const code = res.code
  const message = res.message || '请求失败，请稍后重试'

  if (code === 40101) {
    // 未登录 / 凭证过期：不弹业务错误提示，由外层跳转登录页；无 token 时也不会重复提示
    handleUnauthorized()
    return Promise.reject(new ApiError(code, message, res.traceId))
  }

  if (!config?.silent) {
    ElMessage.error(message)
  }
  return Promise.reject(new ApiError(code, message, res.traceId))
}

const service = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json;charset=utf-8' }
})

// 请求拦截器：为 /api 请求附加 Authorization
service.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：code === 0 时直接返回 data，其余统一提示并 reject
service.interceptors.response.use(
  (response: AxiosResponse<ApiResponse>) => {
    const res = response.data
    // 非统一响应结构（例如文件流）原样返回
    if (!res || typeof res !== 'object' || typeof res.code !== 'number') {
      return res as unknown as AxiosResponse
    }
    if (res.code === 0) {
      return res.data as unknown as AxiosResponse
    }
    return handleBizError(res, response.config)
  },
  (error: AxiosError<ApiResponse>) => {
    const config = error.config
    const status = error.response?.status
    const body = error.response?.data

    // HTTP 401：按未登录处理（body 仍可能是统一响应结构）
    if (status === 401) {
      const code = body && typeof body.code === 'number' ? body.code : 40101
      const message = body?.message || '登录已过期，请重新登录'
      handleUnauthorized()
      return Promise.reject(new ApiError(code, message, body?.traceId))
    }

    // HTTP 层非 2xx 但 body 是统一响应结构（如 403 / 500）
    if (body && typeof body === 'object' && typeof body.code === 'number') {
      return handleBizError(body, config)
    }

    // 网络异常、超时或非统一结构响应
    if (!config?.silent) {
      ElMessage.error(NETWORK_ERROR_MESSAGE)
    }
    return Promise.reject(new ApiError(-1, NETWORK_ERROR_MESSAGE))
  }
)

export function get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  return service.get(url, config) as unknown as Promise<T>
}

export function post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return service.post(url, data, config) as unknown as Promise<T>
}

export function put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
  return service.put(url, data, config) as unknown as Promise<T>
}

export default service
