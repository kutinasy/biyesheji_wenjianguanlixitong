import http from './http'

export const adminApi = {
  users(params: Record<string, unknown>) {
    return http.get('/users', { params })
  },
  createUser(payload: Record<string, unknown>) {
    return http.post('/users', payload)
  },
  updateUser(id: number, payload: Record<string, unknown>) {
    return http.put(`/users/${id}`, payload)
  },
  updateUserStatus(id: number, accountStatus: string) {
    return http.post(`/users/${id}/status`, { accountStatus })
  },
  resetUserPassword(id: number, newPassword: string) {
    return http.post(`/users/${id}/reset-password`, { newPassword })
  },
  deleteUser(id: number) {
    return http.delete(`/users/${id}`)
  },
  roles() {
    return http.get('/roles')
  },
  rolePermissions(roleId: number) {
    return http.get(`/roles/${roleId}/permissions`)
  },
  updateRolePermissions(roleId: number, permissionIds: number[]) {
    return http.put(`/roles/${roleId}/permissions`, { permissionIds })
  },
  permissions() {
    return http.get('/permissions')
  },
  departments() {
    return http.get('/departments')
  },
  createDepartment(payload: Record<string, unknown>) {
    return http.post('/departments', payload)
  },
  updateDepartment(id: number, payload: Record<string, unknown>) {
    return http.put(`/departments/${id}`, payload)
  },
  deleteDepartment(id: number) {
    return http.delete(`/departments/${id}`)
  },
  projects() {
    return http.get('/projects')
  },
  createProject(payload: Record<string, unknown>) {
    return http.post('/projects', payload)
  },
  updateProject(id: number, payload: Record<string, unknown>) {
    return http.put(`/projects/${id}`, payload)
  },
  deleteProject(id: number) {
    return http.delete(`/projects/${id}`)
  },
}
