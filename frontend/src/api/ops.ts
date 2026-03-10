import http from './http'

export const reportApi = {
  department() {
    return http.get('/reports/department')
  },
  project() {
    return http.get('/reports/project')
  },
  security() {
    return http.get('/reports/security')
  },
  progress() {
    return http.get('/reports/progress')
  },
}

export const auditApi = {
  operations(params: Record<string, unknown>) {
    return http.get('/audits/operations', { params })
  },
  downloads(params: Record<string, unknown>) {
    return http.get('/audits/downloads', { params })
  },
  logins(params: Record<string, unknown>) {
    return http.get('/audits/logins', { params })
  },
}

export const opsApi = {
  createBackup(payload: Record<string, unknown>) {
    return http.post('/ops/backup/create', payload)
  },
  updateBackupRemark(id: number, remark: string) {
    return http.post(`/ops/backup/${id}/remark`, { remark })
  },
  restoreBackup(payload: Record<string, unknown>) {
    return http.post('/ops/backup/restore', payload)
  },
  backupRecords(params: Record<string, unknown>) {
    return http.get('/ops/backup/records', { params })
  },
  storageUsage() {
    return http.get('/ops/storage/usage')
  },
}
