<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">腾辉设计有限公司内部资料管理系统</div>
      <el-menu
        :default-active="activePath"
        router
        class="menu"
      >
        <el-menu-item index="/dashboard">仪表盘</el-menu-item>
        <el-menu-item v-if="allow('file:search')" index="/files">资料中心</el-menu-item>
        <el-menu-item v-if="allow('approval:view')" index="/approvals">审批中心</el-menu-item>
        <el-menu-item v-if="allow('share:apply') || allow('share:review')" index="/shares">共享申请</el-menu-item>
        <el-menu-item v-if="allow('collab:view')" index="/collabs">协同请求</el-menu-item>
        <el-menu-item v-if="allow('feedback:view')" index="/feedbacks">客户反馈</el-menu-item>
        <el-menu-item v-if="allow('file:download')" index="/my-downloads">传递日志</el-menu-item>
        <el-menu-item v-if="allow('report:project')" index="/progress">进度管理</el-menu-item>
        <el-sub-menu v-if="allow('report:department') || allow('report:project') || allow('report:security')" index="/reports">
          <template #title>统计报表</template>
          <el-menu-item v-if="allow('report:department')" index="/reports/department">部门报表</el-menu-item>
          <el-menu-item v-if="allow('report:project')" index="/reports/project">项目报表</el-menu-item>
          <el-menu-item v-if="allow('report:security')" index="/reports/security">安全报表</el-menu-item>
        </el-sub-menu>
        <el-sub-menu
          v-if="allow('admin:user:manage') || allow('admin:role:manage') || allow('admin:dict:manage') || allow('admin:backup:execute') || allow('audit:operation:view')"
          index="/admin"
        >
          <template #title>系统管理</template>
          <el-menu-item v-if="allow('admin:user:manage')" index="/admin/users">用户管理</el-menu-item>
          <el-menu-item v-if="allow('admin:role:manage')" index="/admin/roles">角色权限</el-menu-item>
          <el-menu-item v-if="allow('admin:dict:manage')" index="/admin/dicts">字典管理</el-menu-item>
          <el-menu-item v-if="allow('audit:operation:view')" index="/admin/audits">审计日志</el-menu-item>
          <el-menu-item v-if="allow('admin:backup:execute')" index="/admin/ops">备份与容量</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/profile">个人中心</el-menu-item>
      </el-menu>
    </aside>

    <section class="content-wrap">
      <header class="topbar">
        <div class="topbar-info">
          <span>当前用户：{{ auth.user?.displayName || auth.user?.username || '未登录' }}</span>
          <span>当前角色：{{ currentRoleText }}</span>
        </div>
        <el-button type="primary" link @click="onLogout">退出登录</el-button>
      </header>
      <main class="content">
        <RouterView />
      </main>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const activePath = computed(() => route.path)
const currentRoleText = computed(() => auth.currentRoleName || auth.currentRoleCode || '-')

const allow = (permission: string) => auth.hasPermission(permission)

const onLogout = async () => {
  await auth.logout()
  await router.replace('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
}

.sidebar {
  width: 240px;
  background: #0f172a;
  color: #f8fafc;
  display: flex;
  flex-direction: column;
}

.brand {
  padding: 20px 16px;
  font-size: 18px;
  font-weight: 700;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.menu {
  border-right: none;
  flex: 1;
  background: transparent;
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  color: #cbd5e1;
}

:deep(.el-menu-item.is-active) {
  color: #60a5fa;
}

.content-wrap {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  border-bottom: 1px solid #e2e8f0;
  background: #fff;
}

.topbar-info {
  display: flex;
  align-items: center;
  gap: 18px;
}

.content {
  padding: 16px;
  overflow-x: auto;
}

@media (max-width: 900px) {
  .sidebar {
    width: 180px;
  }
}
</style>
