import http from './http'

export const fileApi = {
  search(params: Record<string, unknown>) {
    return http.get('/files/search', { params })
  },
  detail(id: number) {
    return http.get(`/files/${id}`)
  },
  versions(id: number) {
    return http.get(`/files/${id}/versions`)
  },
  versionDownloadBlob(id: number, versionNo: number) {
    return http.get(`/files/${id}/versions/${versionNo}/download`, { responseType: 'blob' })
  },
  tags() {
    return http.get('/files/tags')
  },
  upload(formData: FormData) {
    return http.post('/files/upload', formData)
  },
  batchUpload(formData: FormData) {
    return http.post('/files/batch-upload', formData)
  },
  updateVersion(id: number, formData: FormData) {
    return http.post(`/files/${id}/versions`, formData)
  },
  lock(id: number) {
    return http.post(`/files/${id}/lock`)
  },
  unlock(id: number) {
    return http.post(`/files/${id}/unlock`)
  },
  remove(id: number) {
    return http.delete(`/files/${id}`)
  },
  lockRequest(id: number) {
    return http.post(`/files/${id}/lock-request`)
  },
  unlockRequest(id: number) {
    return http.post(`/files/${id}/unlock-request`)
  },
  deleteRequest(id: number) {
    return http.post(`/files/${id}/delete-request`)
  },
  setTop(id: number, enabled: boolean) {
    return http.post(`/files/${id}/top`, null, { params: { enabled } })
  },
  setMark(id: number, enabled: boolean) {
    return http.post(`/files/${id}/mark`, null, { params: { enabled } })
  },
  previewBlob(id: number) {
    return http.get(`/files/${id}/preview`, { responseType: 'blob' })
  },
  downloadBlob(id: number) {
    return http.get(`/files/${id}/download`, { responseType: 'blob' })
  },
  previewUrl(id: number) {
    return `/api/v1/files/${id}/preview`
  },
  downloadUrl(id: number) {
    return `/api/v1/files/${id}/download`
  },
}
