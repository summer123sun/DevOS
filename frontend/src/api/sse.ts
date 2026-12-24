import { ApiError, getToken } from './request'

/** 一条 SSE 事件：event 为可选的 event 名，data 为 data 行拼接结果 */
export interface SseEvent {
  event: string | null
  data: string
}

export interface SseRequestOptions {
  /** 用于“停止生成” */
  signal?: AbortSignal
  /** 每收到一条事件回调一次 */
  onEvent: (event: SseEvent) => void
  /** 收到响应头但状态码非 2xx 时抛出的错误 */
  onHttpError?: (error: ApiError) => void
}

/**
 * 基于 fetch + ReadableStream 的 SSE 解析工具（POST + Bearer + 可中止）。
 * 直接解析 `event:` / `data:` 行，不依赖 EventSource（EventSource 不支持自定义请求头与 POST）。
 * 服务端每个事件形如：`data: {"type":"delta","content":"..."}\n\n`。
 */
export async function postSse(url: string, body: unknown, options: SseRequestOptions): Promise<void> {
  const token = getToken()
  const headers: Record<string, string> = {
    'Content-Type': 'application/json;charset=utf-8',
    Accept: 'text/event-stream'
  }
  if (token) headers.Authorization = `Bearer ${token}`

  const response = await fetch(`/api${url}`, {
    method: 'POST',
    headers,
    body: JSON.stringify(body ?? {}),
    signal: options.signal
  })

  if (!response.ok) {
    let code = response.status === 401 ? 40101 : -1
    let message = response.status === 401 ? '登录已过期，请重新登录' : '请求失败，请稍后重试'
    let traceId: string | undefined
    try {
      const text = await response.text()
      const parsed = JSON.parse(text) as { code?: number; message?: string; traceId?: string }
      if (typeof parsed.code === 'number') code = parsed.code
      if (parsed.message) message = parsed.message
      traceId = parsed.traceId
    } catch {
      // 响应体不是统一错误结构，保留默认文案
    }
    const error = new ApiError(code, message, traceId)
    options.onHttpError?.(error)
    throw error
  }

  if (!response.body) {
    throw new ApiError(-1, '当前浏览器不支持流式响应')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  const dispatch = (block: string): void => {
    let eventName: string | null = null
    const dataLines: string[] = []
    for (const rawLine of block.split(/\r?\n/)) {
      const line = rawLine.trimEnd()
      if (!line || line.startsWith(':')) continue
      if (line.startsWith('event:')) {
        eventName = line.slice(6).trim()
      } else if (line.startsWith('data:')) {
        dataLines.push(line.slice(5).replace(/^ /, ''))
      }
    }
    if (dataLines.length > 0) {
      options.onEvent({ event: eventName, data: dataLines.join('\n') })
    }
  }

  try {
    for (;;) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      let boundary = buffer.search(/\r?\n\r?\n/)
      while (boundary >= 0) {
        const block = buffer.slice(0, boundary)
        buffer = buffer.slice(boundary + (buffer[boundary] === '\r' ? 4 : 2))
        dispatch(block)
        boundary = buffer.search(/\r?\n\r?\n/)
      }
    }
    // 收尾：流结束时剩余的最后一个事件
    if (buffer.trim()) dispatch(buffer)
  } finally {
    reader.releaseLock()
  }
}
