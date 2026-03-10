import { defineStore } from 'pinia'
import { authApi } from '../api/auth'

interface UserProfile {
  userId: number
  username: string
  displayName: string
  email?: string
  phone?: string
  departmentId?: number
  departmentName?: string
  accountStatus?: string
  lastLoginAt?: string
  createdAt?: string
  roles: string[]
  roleNames?: string[]
  permissions: string[]
}

interface LoginResponse {
  userId: number
  username: string
  displayName: string
  roles: string[]
  permissions: string[]
  accessToken: string
  refreshToken: string
}

const ROLE_CODE_KEY = 'currentRoleCode'
const ROLE_NAME_KEY = 'currentRoleName'
const ACCESS_TOKEN_KEY = 'accessToken'
const REFRESH_TOKEN_KEY = 'refreshToken'

const normalizeRoleCode = (roleCode?: string) => String(roleCode || '').trim().toUpperCase()

export const useAuthStore = defineStore('auth', {
  state: () => ({
    accessToken: localStorage.getItem(ACCESS_TOKEN_KEY) || '',
    refreshToken: localStorage.getItem(REFRESH_TOKEN_KEY) || '',
    currentRoleCode: localStorage.getItem(ROLE_CODE_KEY) || '',
    currentRoleName: localStorage.getItem(ROLE_NAME_KEY) || '',
    user: null as UserProfile | null,
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.accessToken),
    permissions: (state) => state.user?.permissions ?? [],
  },
  actions: {
    async login(username: string, password: string, selectedRole: string, selectedRoleName?: string) {
      const roleCode = normalizeRoleCode(selectedRole)
      const resp = await authApi.login({ username, password, selectedRole: roleCode })
      const data = resp.data.data as LoginResponse
      this.applySession(data, roleCode, selectedRoleName)
    },
    async loadMe() {
      if (!this.accessToken) return
      const resp = await authApi.me()
      this.user = resp.data.data
      this.syncCurrentRoleFromUser()
    },
    async tryRefresh() {
      if (!this.refreshToken) return false
      try {
        const resp = await authApi.refresh(this.refreshToken)
        const data = resp.data.data as LoginResponse
        const expectedRole = this.currentRoleCode || normalizeRoleCode(data.roles?.[0])
        this.applySession(data, expectedRole, this.currentRoleName || undefined)
        return true
      } catch {
        this.clearAuthState()
        return false
      }
    },
    hasPermission(permission?: string) {
      if (!permission) return true
      return this.permissions.includes(permission)
    },
    async logout() {
      try {
        await authApi.logout()
      } catch {
        // ignore logout network error
      }
      this.clearAuthState()
    },
    clearAuthState() {
      this.accessToken = ''
      this.refreshToken = ''
      this.currentRoleCode = ''
      this.currentRoleName = ''
      this.user = null
      localStorage.removeItem(ACCESS_TOKEN_KEY)
      localStorage.removeItem(REFRESH_TOKEN_KEY)
      localStorage.removeItem(ROLE_CODE_KEY)
      localStorage.removeItem(ROLE_NAME_KEY)
    },
    applySession(data: LoginResponse, selectedRoleCode: string, selectedRoleName?: string) {
      const roleCodes = Array.isArray(data.roles) ? data.roles.map((role) => normalizeRoleCode(role)).filter(Boolean) : []
      const normalizedSelectedRole = normalizeRoleCode(selectedRoleCode)
      if (roleCodes.length !== 1 || roleCodes[0] !== normalizedSelectedRole) {
        this.clearAuthState()
        throw new Error('所选角色与账号角色不一致，或账号角色配置异常')
      }

      this.accessToken = data.accessToken
      this.refreshToken = data.refreshToken
      localStorage.setItem(ACCESS_TOKEN_KEY, data.accessToken)
      localStorage.setItem(REFRESH_TOKEN_KEY, data.refreshToken)

      this.user = {
        userId: data.userId,
        username: data.username,
        displayName: data.displayName,
        roles: data.roles,
        permissions: data.permissions,
      }

      this.currentRoleCode = normalizedSelectedRole
      this.currentRoleName = (selectedRoleName || '').trim() || normalizedSelectedRole
      localStorage.setItem(ROLE_CODE_KEY, this.currentRoleCode)
      localStorage.setItem(ROLE_NAME_KEY, this.currentRoleName)
    },
    syncCurrentRoleFromUser() {
      if (!this.user || !Array.isArray(this.user.roles)) {
        this.currentRoleCode = ''
        this.currentRoleName = ''
        localStorage.removeItem(ROLE_CODE_KEY)
        localStorage.removeItem(ROLE_NAME_KEY)
        return
      }
      const roles = this.user.roles
        .map((role) => normalizeRoleCode(role))
        .filter((role): role is string => Boolean(role))
      if (roles.length !== 1) {
        this.currentRoleCode = ''
        this.currentRoleName = ''
        localStorage.removeItem(ROLE_CODE_KEY)
        localStorage.removeItem(ROLE_NAME_KEY)
        return
      }
      const roleCode = roles[0]!
      this.currentRoleCode = roleCode
      const roleName = Array.isArray(this.user.roleNames) && this.user.roleNames.length === 1
        ? String(this.user.roleNames[0] || '').trim()
        : this.currentRoleName
      this.currentRoleName = roleName || roleCode
      localStorage.setItem(ROLE_CODE_KEY, this.currentRoleCode)
      localStorage.setItem(ROLE_NAME_KEY, this.currentRoleName)
    },
  },
})
