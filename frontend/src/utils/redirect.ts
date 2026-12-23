const DEFAULT_REDIRECT = '/dashboard'

/**
 * 解析登录后的回跳地址：仅允许站内绝对路径，排除协议相对地址（//host）
 * 与登录/注册页，非法值统一回退到 /dashboard
 */
export function resolveRedirectPath(value: unknown): string {
  const raw = Array.isArray(value) ? value[0] : value
  if (typeof raw !== 'string') return DEFAULT_REDIRECT
  const target = raw.trim()
  if (!target.startsWith('/') || target.startsWith('//') || target.includes('\\')) {
    return DEFAULT_REDIRECT
  }
  if (/^\/(login|register)(?:[/?#]|$)/.test(target)) {
    return DEFAULT_REDIRECT
  }
  return target
}
