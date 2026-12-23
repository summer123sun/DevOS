import { get, put } from './request'
import type {
  UpdatePasswordPayload,
  UpdateProfilePayload,
  UpdateSettingsPayload,
  UserProfile,
  UserSettings
} from './types'

/** 查询当前用户资料（默认静默失败，由调用方决定是否提示） */
export function getProfileApi(silent = true): Promise<UserProfile> {
  return get<UserProfile>('/user/profile', { silent })
}

export function updateProfileApi(data: UpdateProfilePayload): Promise<UserProfile> {
  return put<UserProfile>('/user/profile', data)
}

export function updatePasswordApi(data: UpdatePasswordPayload): Promise<null> {
  return put<null>('/user/password', data)
}

export function getSettingsApi(): Promise<UserSettings> {
  return get<UserSettings>('/user/settings')
}

export function updateSettingsApi(data: UpdateSettingsPayload): Promise<UserSettings> {
  return put<UserSettings>('/user/settings', data)
}
