import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { loginApi, logoutApi, registerApi } from '@/api/auth'
import { getProfileApi } from '@/api/user'
import { clearToken, getToken, setToken } from '@/api/request'
import type { LoginPayload, LoginResult, RegisterPayload, UserProfile } from '@/api/types'

export const useUserStore = defineStore('user', () => {
  // token 以 localStorage 为准，store 内保存一份响应式副本
  const token = ref<string>(getToken())
  const profile = ref<UserProfile | null>(null)

  const isLoggedIn = computed(() => Boolean(token.value))

  /** 顶栏展示名：优先昵称，其次用户名 */
  const displayName = computed(() => profile.value?.nickname?.trim() || profile.value?.username || '用户')

  /** 头像占位首字母 */
  const avatarText = computed(() => displayName.value.trim().charAt(0).toUpperCase() || 'U')

  async function login(payload: LoginPayload): Promise<LoginResult> {
    const result = await loginApi(payload)
    token.value = result.token
    setToken(result.token)
    profile.value = result.user
    return result
  }

  async function register(payload: RegisterPayload): Promise<UserProfile> {
    return registerApi(payload)
  }

  async function fetchProfile(options: { silent?: boolean } = {}): Promise<UserProfile> {
    const data = await getProfileApi(options.silent ?? true)
    profile.value = data
    return data
  }

  function setProfile(data: UserProfile): void {
    profile.value = data
  }

  /** 仅清本地登录态（不调用退出接口） */
  function clearAuth(): void {
    token.value = ''
    profile.value = null
    clearToken()
  }

  /** 退出登录：先通知后端（失败忽略），再清本地凭证 */
  async function logout(): Promise<void> {
    try {
      if (token.value) {
        await logoutApi()
      }
    } catch {
      // 退出接口异常不影响本地清理
    }
    clearAuth()
  }

  return {
    token,
    profile,
    isLoggedIn,
    displayName,
    avatarText,
    login,
    register,
    fetchProfile,
    setProfile,
    clearAuth,
    logout
  }
})
