<template>
  <div>
    <h2 class="page-title">角色权限管理</h2>

    <div class="page-card">
      <div class="admin-table-wrap">
        <el-table class="admin-table" :data="roles" stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="roleCode" label="角色编码" width="180" />
        <el-table-column prop="roleName" label="角色名称" width="180" />
        <el-table-column prop="description" label="说明" min-width="260" />
        <el-table-column label="操作" width="180" class-name="table-actions">
          <template #default="scope">
            <el-button link type="primary" @click="openPermissionEditor(scope.row)">配置权限</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" width="860px" :title="`配置权限 - ${currentRole?.roleName || ''}`">
      <div class="permission-toolbar">
        <el-button size="small" @click="selectAllPermissions">全选</el-button>
        <el-button size="small" @click="clearPermissions">清空</el-button>
        <span class="permission-count">已选：{{ selectedPermissionIds.length }}</span>
      </div>
      <el-checkbox-group v-model="selectedPermissionIds" class="permission-group-root">
        <div v-for="group in groupedPermissions" :key="group.name" class="permission-group">
          <div class="permission-group-title">{{ group.name }}</div>
          <el-space wrap>
            <el-checkbox v-for="item in group.items" :key="item.id" :value="item.id">
              {{ item.permissionName }} ({{ item.permissionCode }})
            </el-checkbox>
          </el-space>
        </div>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePermissions">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api/admin'
import { resolveErrorMessage } from '../../utils/error'

interface RoleRow {
  id: number
  roleCode: string
  roleName: string
  description?: string
}

interface PermissionRow {
  id: number
  permissionCode: string
  permissionName: string
}

const loading = ref(false)
const saving = ref(false)
const roles = ref<RoleRow[]>([])
const permissions = ref<PermissionRow[]>([])
const selectedPermissionIds = ref<number[]>([])
const dialogVisible = ref(false)
const currentRole = ref<RoleRow | null>(null)

const groupedPermissions = computed(() => {
  const buckets = new Map<string, PermissionRow[]>()
  for (const item of permissions.value) {
    const code = String(item.permissionCode || '')
    const prefix = (code.includes(':') ? code.split(':')[0] : code) || 'other'
    const list = buckets.get(prefix) ?? []
    list.push(item)
    buckets.set(prefix, list)
  }
  return Array.from(buckets.entries())
    .map(([name, items]) => ({
      name,
      items: items.sort((a, b) => String(a.permissionCode || '').localeCompare(String(b.permissionCode || ''))),
    }))
    .sort((a, b) => a.name.localeCompare(b.name))
})

const load = async () => {
  loading.value = true
  try {
    const [rolesResp, permsResp] = await Promise.all([adminApi.roles(), adminApi.permissions()])
    roles.value = Array.isArray(rolesResp.data?.data) ? (rolesResp.data.data as RoleRow[]) : []
    permissions.value = Array.isArray(permsResp.data?.data) ? (permsResp.data.data as PermissionRow[]) : []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载角色权限数据失败'))
  } finally {
    loading.value = false
  }
}

const openPermissionEditor = async (role: RoleRow) => {
  currentRole.value = role
  selectedPermissionIds.value = []
  dialogVisible.value = true
  try {
    const resp = await adminApi.rolePermissions(role.id)
    const ids = Array.isArray(resp.data?.data) ? (resp.data.data as number[]) : []
    selectedPermissionIds.value = ids.map((id) => Number(id)).filter((id) => Number.isFinite(id))
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载角色权限失败'))
  }
}

const selectAllPermissions = () => {
  selectedPermissionIds.value = permissions.value.map((item) => item.id)
}

const clearPermissions = () => {
  selectedPermissionIds.value = []
}

const savePermissions = async () => {
  if (!currentRole.value) return
  saving.value = true
  try {
    const ids = Array.from(new Set(selectedPermissionIds.value.map((id) => Number(id)).filter((id) => Number.isFinite(id))))
    await adminApi.updateRolePermissions(currentRole.value.id, ids)
    ElMessage.success('角色权限已更新')
    dialogVisible.value = false
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '保存角色权限失败'))
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.permission-toolbar {
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.permission-count {
  color: #606266;
  font-size: 12px;
}

.permission-group-root {
  display: block;
}

.permission-group {
  padding: 10px 0;
  border-top: 1px solid #f0f2f5;
}

.permission-group:first-child {
  border-top: none;
}

.permission-group-title {
  margin-bottom: 8px;
  font-weight: 600;
}
</style>
