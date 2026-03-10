import http from './http'

export interface LoginPayload {
  username: string
  password: string
  selectedRole: string
}

export interface LoginRoleOption {
  roleCode: string
  roleName: string
}

export interface ProfileUpdatePayload {
  displayName: string
  email?: string | null
  phone?: string | null
}

export const authApi = {
  login(payload: LoginPayload) {
    return http.post('/auth/login', payload)
  },
  loginRoles() {
    return http.get('/auth/login-roles')
  },
  refresh(refreshToken: string) {
    return http.post('/auth/refresh', { refreshToken })
  },
  me() {
    return http.get('/auth/me')
  },
  updateProfile(payload: ProfileUpdatePayload) {
    return http.put('/auth/profile', payload)
  },
  changePassword(payload: { oldPassword: string; newPassword: string }) {
    return http.post('/auth/change-password', payload)
  },
  logout() {
    return http.post('/auth/logout')
  },
}
