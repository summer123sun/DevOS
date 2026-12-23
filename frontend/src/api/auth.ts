import { post } from './request'
import type { LoginPayload, LoginResult, RegisterPayload, UserProfile } from './types'

/** 注册账号（校验错误由页面展示，不弹全局提示） */
export function registerApi(data: RegisterPayload): Promise<UserProfile> {
  return post<UserProfile>('/auth/register', data, { silent: true })
}

/** 登录（失败信息由登录页表单顶部展示，不弹全局提示） */
export function loginApi(data: LoginPayload): Promise<LoginResult> {
  return post<LoginResult>('/auth/login', data, { silent: true })
}

/** 退出登录（失败不影响本地清除凭证） */
export function logoutApi(): Promise<null> {
  return post<null>('/auth/logout', undefined, { silent: true })
}
