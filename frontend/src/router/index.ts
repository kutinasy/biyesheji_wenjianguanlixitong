import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/DashboardView.vue') },
      { path: 'files', name: 'files', component: () => import('../views/files/FileCenterView.vue'), meta: { permission: 'file:search' } },
      { path: 'approvals', name: 'approvals', component: () => import('../views/workflow/ApprovalView.vue'), meta: { permission: 'approval:view' } },
      { path: 'shares', name: 'shares', component: () => import('../views/workflow/ShareView.vue'), meta: { anyPermissions: ['share:apply', 'share:review'] } },
      { path: 'collabs', name: 'collabs', component: () => import('../views/workflow/CollabView.vue'), meta: { permission: 'collab:view' } },
      { path: 'feedbacks', name: 'feedbacks', component: () => import('../views/workflow/FeedbackView.vue'), meta: { permission: 'feedback:view' } },
      { path: 'my-downloads', name: 'my-downloads', component: () => import('../views/workflow/MyDownloadLogsView.vue'), meta: { permission: 'file:download' } },
      { path: 'progress', name: 'progress', component: () => import('../views/workflow/ProgressView.vue'), meta: { permission: 'report:project' } },
      { path: 'progress/approval', name: 'progress-approval', component: () => import('../views/workflow/ProgressApprovalDetailView.vue'), meta: { permission: 'approval:view' } },
      { path: 'progress/share', name: 'progress-share', component: () => import('../views/workflow/ProgressShareDetailView.vue'), meta: { anyPermissions: ['share:apply', 'share:review'] } },
      { path: 'progress/collab', name: 'progress-collab', component: () => import('../views/workflow/ProgressCollabDetailView.vue'), meta: { permission: 'collab:view' } },
      { path: 'progress/feedback', name: 'progress-feedback', component: () => import('../views/workflow/ProgressFeedbackDetailView.vue'), meta: { permission: 'feedback:view' } },
      { path: 'reports/department', name: 'report-department', component: () => import('../views/reports/DepartmentReportView.vue'), meta: { permission: 'report:department' } },
      { path: 'reports/project', name: 'report-project', component: () => import('../views/reports/ProjectReportView.vue'), meta: { permission: 'report:project' } },
      { path: 'reports/security', name: 'report-security', component: () => import('../views/reports/SecurityReportView.vue'), meta: { permission: 'report:security' } },
      { path: 'profile', name: 'profile', component: () => import('../views/ProfileView.vue') },
      { path: 'admin/users', name: 'admin-users', component: () => import('../views/admin/AdminUsersView.vue'), meta: { permission: 'admin:user:manage' } },
      { path: 'admin/roles', name: 'admin-roles', component: () => import('../views/admin/AdminRolesView.vue'), meta: { permission: 'admin:role:manage' } },
      { path: 'admin/dicts', name: 'admin-dicts', component: () => import('../views/admin/AdminDictView.vue'), meta: { permission: 'admin:dict:manage' } },
      { path: 'admin/audits', name: 'admin-audits', component: () => import('../views/admin/AdminAuditsView.vue'), meta: { permission: 'audit:operation:view' } },
      { path: 'admin/ops', name: 'admin-ops', component: () => import('../views/admin/AdminOpsView.vue'), meta: { permission: 'admin:backup:execute' } },
      { path: '403', name: 'forbidden', component: () => import('../views/ForbiddenView.vue') },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.path === '/login') {
    if (auth.isLoggedIn) {
      return '/dashboard'
    }
    return true
  }

  if (!auth.isLoggedIn) {
    const refreshed = await auth.tryRefresh()
    if (!refreshed) {
      return '/login'
    }
  }

  if (!auth.user) {
    try {
      await auth.loadMe()
    } catch {
      const refreshed = await auth.tryRefresh()
      if (!refreshed) {
        return '/login'
      }
    }
  }

  const permission = to.meta.permission as string | undefined
  if (permission && !auth.hasPermission(permission)) {
    return '/403'
  }

  const anyPermissions = to.meta.anyPermissions as string[] | undefined
  if (anyPermissions && anyPermissions.length > 0 && !anyPermissions.some((p) => auth.hasPermission(p))) {
    return '/403'
  }

  return true
})

export default router
