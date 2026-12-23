/** 后端统一响应结构 */
export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
  traceId: string
  timestamp: string
}

/** 用户资料（对应后端 UserProfile） */
export interface UserProfile {
  id: string
  username: string
  email: string
  nickname: string | null
  avatarUrl: string | null
  bio: string | null
  /** 0 普通用户 / 1 管理员 */
  role: number
  status: number
  createdAt: string
  updatedAt: string
}

export interface RegisterPayload {
  username: string
  email: string
  password: string
}

export interface LoginPayload {
  /** 用户名或邮箱 */
  account: string
  password: string
}

export interface LoginResult {
  token: string
  expiresIn: number
  user: UserProfile
}

export interface UpdateProfilePayload {
  nickname?: string
  bio?: string
  avatarUrl?: string
}

export interface UpdatePasswordPayload {
  oldPassword: string
  newPassword: string
}

export type ThemeMode = 'light' | 'dark'

export type EditorMode = 'split' | 'preview' | 'edit'

export type PageSize = 10 | 20 | 50

/** 用户偏好设置（aiEnabled：0 关闭 / 1 开启） */
export interface UserSettings {
  theme: ThemeMode
  editorMode: EditorMode
  pageSize: PageSize
  aiEnabled: 0 | 1
}

export type UpdateSettingsPayload = Partial<UserSettings>
