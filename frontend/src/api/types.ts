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

/** 分页结果（page 从 1 开始，size 上限 100） */
export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

/** 分页查询通用参数 */
export interface PageQuery {
  page?: number
  size?: number
}

/** 仅返回 id 的写操作结果 */
export interface IdResult {
  id: string
}

/** 标签选项：id 来自标签库（G-08），本地新建的标签没有 id */
export interface TagOption {
  id?: string
  name: string
  color?: string | null
}
