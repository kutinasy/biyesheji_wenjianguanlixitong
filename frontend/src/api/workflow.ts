import http from './http'

export const workflowApi = {
  approvalTasks(params: Record<string, unknown>) {
    return http.get('/approvals/tasks', { params })
  },
  approve(id: number, comment: string) {
    return http.post(`/approvals/${id}/approve`, { comment })
  },
  reject(id: number, comment: string) {
    return http.post(`/approvals/${id}/reject`, { comment })
  },
  shareList(params: Record<string, unknown>) {
    return http.get('/shares', { params })
  },
  shareReviewers() {
    return http.get('/shares/reviewers')
  },
  shareApply(payload: Record<string, unknown>) {
    return http.post('/shares/apply', payload)
  },
  shareReview(id: number, payload: Record<string, unknown>) {
    return http.post(`/shares/${id}/review`, payload)
  },
  collabList(params: Record<string, unknown>) {
    return http.get('/collabs', { params })
  },
  createCollab(payload: Record<string, unknown>) {
    return http.post('/collabs', payload)
  },
  collabProcess(id: number, payload: Record<string, unknown>) {
    return http.post(`/collabs/${id}/process`, payload)
  },
  feedbackList(params: Record<string, unknown>) {
    return http.get('/feedbacks', { params })
  },
  createFeedback(payload: Record<string, unknown>) {
    return http.post('/feedbacks', payload)
  },
  feedbackProcess(id: number, payload: Record<string, unknown>) {
    return http.post(`/feedbacks/${id}/process`, payload)
  },
}
