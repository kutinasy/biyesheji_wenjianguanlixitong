<template>
  <div>
    <h2 class="page-title">用户管理</h2>

    <div class="page-card">
      <el-form :inline="true" :model="query">
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" clearable placeholder="用户名/姓名" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="部门">
          <el-select v-model="query.departmentId" clearable placeholder="全部部门" style="width: 160px">
            <el-option v-for="item in departments" :key="item.id" :label="item.departmentName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.roleId" clearable placeholder="全部角色" style="width: 180px">
            <el-option v-for="item in roles" :key="item.id" :label="item.roleName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.accountStatus" clearable placeholder="全部状态" style="width: 140px">
            <el-option label="启用" value="ENABLED" />
            <el-option label="禁用" value="DISABLED" />
            <el-option label="锁定" value="LOCKED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card">
      <el-form :inline="true" :model="createForm">
        <el-form-item label="用户名">
          <el-input v-model="createForm.username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="createForm.password" show-password />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="createForm.displayName" placeholder="可按属性自动生成" />
        </el-form-item>
        <el-form-item>
          <el-button @click="applyCreateDisplayName">按属性生成姓名</el-button>
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="createForm.email" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="createForm.phone" />
        </el-form-item>
        <el-form-item label="部门">
          <el-select v-model="createForm.departmentId" style="width: 160px">
            <el-option v-for="item in departments" :key="item.id" :label="item.departmentName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="createForm.roleId" style="width: 180px">
            <el-option v-for="item in roles" :key="item.id" :label="item.roleName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="success" @click="create">新增用户</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card">
      <div class="admin-table-wrap">
        <el-table class="admin-table" :data="rows" stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="displayName" label="姓名" width="160" />
        <el-table-column prop="departmentName" label="部门" width="140" />
        <el-table-column prop="roleName" label="角色" width="140" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.accountStatus)" size="small">
              {{ accountStatusText(scope.row.accountStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginAt" label="最近登录" width="180" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column label="操作" min-width="420" class-name="table-actions">
          <template #default="scope">
            <el-space wrap>
              <el-button link type="primary" @click="openEdit(scope.row)">编辑</el-button>
              <el-button
                link
                :type="scope.row.accountStatus === 'ENABLED' ? 'warning' : 'success'"
                @click="toggleEnable(scope.row)"
              >
                {{ scope.row.accountStatus === 'ENABLED' ? '禁用' : '启用' }}
              </el-button>
              <el-button
                link
                :type="scope.row.accountStatus === 'LOCKED' ? 'success' : 'warning'"
                @click="toggleLock(scope.row)"
              >
                {{ scope.row.accountStatus === 'LOCKED' ? '解锁' : '锁定' }}
              </el-button>
              <el-button link type="danger" @click="resetPassword(scope.row)">重置密码</el-button>
              <el-button link type="danger" @click="removeUser(scope.row)">删除</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>
      </div>
      <div style="margin-top: 12px; text-align: right">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="pagination.total"
          :page-size="pagination.pageSize"
          :current-page="pagination.pageNo"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="changePage"
          @size-change="changeSize"
        />
      </div>
    </div>

    <el-dialog v-model="editVisible" title="编辑用户" width="560px">
      <el-form :model="editForm" label-width="90px">
        <el-form-item label="用户名">
          <el-input :model-value="editForm.username" disabled />
        </el-form-item>
        <el-form-item label="姓名">
          <el-space style="width: 100%">
            <el-input v-model="editForm.displayName" style="width: 320px" placeholder="可按属性自动生成" />
            <el-button @click="applyEditDisplayName">按属性生成</el-button>
          </el-space>
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" />
        </el-form-item>
        <el-form-item label="部门">
          <el-select v-model="editForm.departmentId" style="width: 100%">
            <el-option v-for="item in departments" :key="item.id" :label="item.departmentName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="editForm.roleId" style="width: 100%">
            <el-option v-for="item in roles" :key="item.id" :label="item.roleName" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../../api/admin'
import { accountStatusText, statusTagType } from '../../utils/status'
import { resolveErrorMessage } from '../../utils/error'

interface RoleRow {
  id: number
  roleName: string
}

interface DepartmentRow {
  id: number
  departmentName: string
}

interface UserRow {
  id: number
  username: string
  displayName: string
  email?: string
  phone?: string
  departmentId?: number
  departmentName?: string
  roleId?: number
  roleName?: string
  accountStatus?: string
  createdAt?: string
  lastLoginAt?: string
}

const rows = ref<UserRow[]>([])
const roles = ref<RoleRow[]>([])
const departments = ref<DepartmentRow[]>([])
const loading = ref(false)

const pagination = reactive({
  pageNo: 1,
  pageSize: 20,
  total: 0,
})

const query = reactive({
  keyword: '',
  departmentId: undefined as number | undefined,
  roleId: undefined as number | undefined,
  accountStatus: '' as '' | 'ENABLED' | 'DISABLED' | 'LOCKED',
})

const createForm = reactive({
  username: '',
  password: '123456',
  displayName: '',
  email: '',
  phone: '',
  departmentId: undefined as number | undefined,
  roleId: undefined as number | undefined,
})

const editVisible = ref(false)
const editForm = reactive({
  id: 0,
  username: '',
  displayName: '',
  email: '',
  phone: '',
  departmentId: undefined as number | undefined,
  roleId: undefined as number | undefined,
})

const roleNameById = (roleId?: number) => {
  const role = roles.value.find((item) => item.id === roleId)
  return role?.roleName || ''
}

const departmentNameById = (departmentId?: number) => {
  const department = departments.value.find((item) => item.id === departmentId)
  return department?.departmentName || ''
}

const buildDisplayNameByAttributes = (username: string, departmentId?: number, roleId?: number) => {
  const account = String(username || '').trim()
  const deptName = departmentNameById(departmentId) || (departmentId ? `部门${departmentId}` : '未分配部门')
  const roleName = roleNameById(roleId) || (roleId ? `角色${roleId}` : '未分配角色')
  if (!account) {
    return `${deptName}-${roleName}`
  }
  return `${deptName}-${roleName}-${account}`
}

const applyCreateDisplayName = () => {
  createForm.displayName = buildDisplayNameByAttributes(createForm.username, createForm.departmentId, createForm.roleId)
}

const applyEditDisplayName = () => {
  editForm.displayName = buildDisplayNameByAttributes(editForm.username, editForm.departmentId, editForm.roleId)
}

const loadUsers = async () => {
  loading.value = true
  try {
    const usersResp = await adminApi.users({
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
      keyword: query.keyword || undefined,
      departmentId: query.departmentId,
      roleId: query.roleId,
      accountStatus: query.accountStatus || undefined,
    })
    const page = usersResp.data?.data ?? {}
    rows.value = Array.isArray(page.records) ? (page.records as UserRow[]) : []
    pagination.total = Number(page.total || 0)
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载用户数据失败'))
  } finally {
    loading.value = false
  }
}

const loadOptions = async () => {
  try {
    const [rolesResp, deptsResp] = await Promise.all([adminApi.roles(), adminApi.departments()])
    roles.value = Array.isArray(rolesResp.data?.data) ? (rolesResp.data.data as RoleRow[]) : []
    departments.value = Array.isArray(deptsResp.data?.data) ? (deptsResp.data.data as DepartmentRow[]) : []
    const firstDepartment = departments.value[0]
    const firstRole = roles.value[0]
    if (!createForm.departmentId && firstDepartment) createForm.departmentId = firstDepartment.id
    if (!createForm.roleId && firstRole) createForm.roleId = firstRole.id
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载部门/角色失败'))
  }
}

const load = async () => {
  await Promise.all([loadOptions(), loadUsers()])
}

const search = () => {
  pagination.pageNo = 1
  loadUsers()
}

const resetSearch = () => {
  query.keyword = ''
  query.departmentId = undefined
  query.roleId = undefined
  query.accountStatus = ''
  pagination.pageNo = 1
  loadUsers()
}

const changePage = (pageNo: number) => {
  pagination.pageNo = pageNo
  loadUsers()
}

const changeSize = (pageSize: number) => {
  pagination.pageSize = pageSize
  pagination.pageNo = 1
  loadUsers()
}

const create = async () => {
  if (!createForm.username.trim()) {
    ElMessage.warning('请填写用户名')
    return
  }
  if (!createForm.departmentId || !createForm.roleId) {
    ElMessage.warning('请选择部门和角色')
    return
  }
  if (!createForm.displayName.trim()) {
    applyCreateDisplayName()
  }
  if (!createForm.displayName.trim()) {
    ElMessage.warning('请填写姓名或点击按属性生成姓名')
    return
  }
  if (String(createForm.password || '').trim().length < 6) {
    ElMessage.warning('密码长度不能少于 6 位')
    return
  }
  try {
    await adminApi.createUser({
      username: createForm.username.trim(),
      password: createForm.password.trim(),
      displayName: createForm.displayName.trim(),
      email: createForm.email || null,
      phone: createForm.phone || null,
      departmentId: createForm.departmentId,
      roleId: createForm.roleId,
    })
    ElMessage.success('用户创建成功')
    createForm.username = ''
    createForm.displayName = ''
    createForm.email = ''
    createForm.phone = ''
    pagination.pageNo = 1
    await loadUsers()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '创建失败'))
  }
}

const openEdit = (row: UserRow) => {
  editForm.id = row.id
  editForm.username = row.username
  editForm.displayName = row.displayName || ''
  editForm.email = row.email || ''
  editForm.phone = row.phone || ''
  editForm.departmentId = row.departmentId
  editForm.roleId = row.roleId
  editVisible.value = true
}

const saveEdit = async () => {
  if (!editForm.id || !editForm.departmentId || !editForm.roleId) {
    ElMessage.warning('请完整填写编辑信息')
    return
  }
  if (!editForm.displayName.trim()) {
    applyEditDisplayName()
  }
  if (!editForm.displayName.trim()) {
    ElMessage.warning('请填写姓名或点击按属性生成')
    return
  }
  try {
    await adminApi.updateUser(editForm.id, {
      displayName: editForm.displayName.trim(),
      email: editForm.email || null,
      phone: editForm.phone || null,
      departmentId: editForm.departmentId,
      roleId: editForm.roleId,
    })
    ElMessage.success('用户信息已更新')
    editVisible.value = false
    await loadUsers()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '更新失败'))
  }
}

const updateStatus = async (row: UserRow, nextStatus: 'ENABLED' | 'DISABLED' | 'LOCKED', successMessage: string) => {
  try {
    await adminApi.updateUserStatus(row.id, nextStatus)
    ElMessage.success(successMessage)
    await loadUsers()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '状态更新失败'))
  }
}

const toggleEnable = async (row: UserRow) => {
  const next = row.accountStatus === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  await updateStatus(row, next, next === 'ENABLED' ? '用户已启用' : '用户已禁用')
}

const toggleLock = async (row: UserRow) => {
  const next = row.accountStatus === 'LOCKED' ? 'ENABLED' : 'LOCKED'
  await updateStatus(row, next, next === 'LOCKED' ? '用户已锁定' : '用户已解锁')
}

const resetPassword = async (row: UserRow) => {
  try {
    const { value } = await ElMessageBox.prompt(`请输入 ${row.username} 的新密码`, '重置密码', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputType: 'password',
      inputPlaceholder: '不少于 6 位',
    })
    const newPassword = String(value || '').trim()
    if (newPassword.length < 6) {
      ElMessage.warning('新密码长度不能少于 6 位')
      return
    }
    await adminApi.resetUserPassword(row.id, newPassword)
    ElMessage.success('密码重置成功')
  } catch (e: unknown) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '密码重置失败'))
  }
}

const removeUser = async (row: UserRow) => {
  try {
    await ElMessageBox.confirm(`确认删除用户「${row.username}」？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await adminApi.deleteUser(row.id)
    ElMessage.success('用户删除成功')
    if (rows.value.length === 1 && pagination.pageNo > 1) {
      pagination.pageNo -= 1
    }
    await loadUsers()
  } catch (e: unknown) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '删除失败'))
  }
}

onMounted(load)
</script>
