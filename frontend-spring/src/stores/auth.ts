import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import type { LoginRequest, UserInfo, UserRole } from '@/types/auth'
import { authService } from '@/services/http/auth'
import { tokenManager, userManager } from '@/services/http/session'

// 登录成功、权限校验失败时，都会用到这个角色首页映射表。
const roleHomeMap: Record<string, string> = {
  student: '/student/dashboard',
  doctor: '/doctor/dashboard',
  admin: '/admin/dashboard'
}

export const useAuthStore = defineStore('auth', () => {
  // Store 中的初始值直接从浏览器持久化中恢复，保证刷新后还能拿到会话信息。
  const user = ref<UserInfo | null>(userManager.getUserInfo())
  const accessToken = ref<string | null>(tokenManager.getToken())
  const refreshToken = ref<string | null>(tokenManager.getRefreshToken())

  const isAuthenticated = computed(() => Boolean(accessToken.value))

  // 从本地存储重新同步到 Pinia，常用于页面刷新后的状态恢复。
  const hydrate = (): void => {
    user.value = userManager.getUserInfo()
    accessToken.value = tokenManager.getToken()
    refreshToken.value = tokenManager.getRefreshToken()
  }

  // 登录成功后，同时保存令牌和用户资料，并返回应跳转的首页地址。
  const login = async (payload: LoginRequest): Promise<string> => {
    const response = await authService.login(payload)
    tokenManager.setToken(response.access_token)
    tokenManager.setRefreshToken(response.refresh_token)
    userManager.setUserInfo(response.user)
    hydrate()
    return roleHomeMap[response.user.role] || '/'
  }

  // 在令牌有效的前提下，重新向后端拉取当前用户信息。
  const syncCurrentUser = async (): Promise<UserInfo | null> => {
    if (!tokenManager.getToken()) {
      return null
    }

    const currentUser = await authService.me()
    userManager.setUserInfo(currentUser as UserInfo)
    hydrate()
    return currentUser as UserInfo
  }

  const hasRole = (role: UserRole): boolean => user.value?.role === role

  // 退出登录时，无论后端接口是否成功，都会清理本地登录痕迹。
  const logout = async (): Promise<void> => {
    try {
      if (refreshToken.value) {
        await authService.logout(refreshToken.value)
      }
    } finally {
      tokenManager.removeToken()
      tokenManager.removeRefreshToken()
      userManager.removeUserInfo()
      hydrate()
    }
  }

  return {
    user,
    accessToken,
    refreshToken,
    isAuthenticated,
    hydrate,
    login,
    syncCurrentUser,
    hasRole,
    logout
  }
})
