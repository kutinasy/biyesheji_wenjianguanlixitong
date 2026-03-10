<template>
  <div>
    <h2 class="page-title">字典管理</h2>

    <div class="page-card">
      <h3 class="section-title">部门管理</h3>
      <el-form :inline="true" :model="departmentCreate">
        <el-form-item label="部门编码">
          <el-input v-model="departmentCreate.departmentCode" placeholder="如 DEPT11" />
        </el-form-item>
        <el-form-item label="部门名称">
          <el-input v-model="departmentCreate.departmentName" placeholder="如 市场部" />
        </el-form-item>
        <el-form-item label="部门负责人">
          <el-select v-model="departmentCreate.leaderUserId" clearable filterable style="width: 260px" placeholder="可选">
            <el-option v-for="user in userOptions" :key="user.id" :label="formatUser(user.id)" :value="user.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="createDepartment">新增部门</el-button>
        </el-form-item>
      </el-form>

      <div class="admin-table-wrap">
        <el-table class="admin-table" :data="departments" stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="departmentCode" label="部门编码" width="180" />
        <el-table-column prop="departmentName" label="部门名称" width="180" />
        <el-table-column label="负责人" min-width="220">
          <template #default="scope">
            {{ formatUser(scope.row.leaderUserId) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" class-name="table-actions">
          <template #default="scope">
            <el-button link type="primary" @click="openEditDepartment(scope.row)">编辑</el-button>
            <el-button link type="danger" @click="removeDepartment(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>
    </div>

    <div class="page-card">
      <h3 class="section-title">项目管理</h3>
      <el-form :inline="true" :model="projectCreate">
        <el-form-item label="项目编码">
          <el-input v-model="projectCreate.projectCode" placeholder="如 PRJ011" />
        </el-form-item>
        <el-form-item label="项目名称">
          <el-input v-model="projectCreate.projectName" placeholder="如 新项目" />
        </el-form-item>
        <el-form-item label="所属部门">
          <el-select v-model="projectCreate.departmentId" filterable style="width: 200px" placeholder="请选择部门">
            <el-option v-for="dep in departments" :key="dep.id" :label="`${dep.id} - ${dep.departmentName}`" :value="dep.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目负责人">
          <el-select v-model="projectCreate.projectLeaderUserId" clearable filterable style="width: 260px" placeholder="可选">
            <el-option v-for="user in userOptions" :key="user.id" :label="formatUser(user.id)" :value="user.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="projectCreate.projectStatus" style="width: 140px">
            <el-option label="进行中" value="ACTIVE" />
            <el-option label="未启用" value="INACTIVE" />
            <el-option label="已关闭" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item label="起止日期">
          <el-date-picker
            v-model="projectCreate.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="createProject">新增项目</el-button>
        </el-form-item>
      </el-form>

      <div class="admin-table-wrap">
        <el-table class="admin-table" :data="projects" stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="projectCode" label="项目编码" width="180" />
        <el-table-column prop="projectName" label="项目名称" width="180" />
        <el-table-column label="所属部门" min-width="170">
          <template #default="scope">
            {{ formatDepartment(scope.row.departmentId) }}
          </template>
        </el-table-column>
        <el-table-column label="负责人" min-width="220">
          <template #default="scope">
            {{ formatUser(scope.row.projectLeaderUserId) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="projectStatusTag(scope.row.projectStatus)" size="small">
              {{ projectStatusText(scope.row.projectStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startDate" label="开始日期" width="130" />
        <el-table-column prop="endDate" label="结束日期" width="130" />
        <el-table-column label="操作" width="180" class-name="table-actions">
          <template #default="scope">
            <el-button link type="primary" @click="openEditProject(scope.row)">编辑</el-button>
            <el-button link type="danger" @click="removeProject(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>
    </div>

    <el-dialog v-model="departmentEditVisible" title="编辑部门" width="560px">
      <el-form :model="departmentEdit" label-width="88px">
        <el-form-item label="部门编码">
          <el-input v-model="departmentEdit.departmentCode" />
        </el-form-item>
        <el-form-item label="部门名称">
          <el-input v-model="departmentEdit.departmentName" />
        </el-form-item>
        <el-form-item label="部门负责人">
          <el-select v-model="departmentEdit.leaderUserId" clearable filterable style="width: 100%" placeholder="可选">
            <el-option v-for="user in userOptions" :key="user.id" :label="formatUser(user.id)" :value="user.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="departmentEditVisible = false">取消</el-button>
        <el-button type="primary" @click="saveDepartmentEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="projectEditVisible" title="编辑项目" width="700px">
      <el-form :model="projectEdit" label-width="88px">
        <el-form-item label="项目编码">
          <el-input v-model="projectEdit.projectCode" />
        </el-form-item>
        <el-form-item label="项目名称">
          <el-input v-model="projectEdit.projectName" />
        </el-form-item>
        <el-form-item label="所属部门">
          <el-select v-model="projectEdit.departmentId" filterable style="width: 100%">
            <el-option v-for="dep in departments" :key="dep.id" :label="`${dep.id} - ${dep.departmentName}`" :value="dep.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目负责人">
          <el-select v-model="projectEdit.projectLeaderUserId" clearable filterable style="width: 100%" placeholder="可选">
            <el-option v-for="user in userOptions" :key="user.id" :label="formatUser(user.id)" :value="user.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="projectEdit.projectStatus" style="width: 100%">
            <el-option label="进行中" value="ACTIVE" />
            <el-option label="未启用" value="INACTIVE" />
            <el-option label="已关闭" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item label="起止日期">
          <el-date-picker
            v-model="projectEdit.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="projectEditVisible = false">取消</el-button>
        <el-button type="primary" @click="saveProjectEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../../api/admin'
import { optionsApi, type UserOption } from '../../api/options'
import { resolveErrorMessage } from '../../utils/error'

interface DepartmentRow {
  id: number
  departmentCode: string
  departmentName: string
  leaderUserId?: number
}

interface ProjectRow {
  id: number
  projectCode: string
  projectName: string
  departmentId: number
  projectLeaderUserId?: number
  projectStatus?: string
  startDate?: string
  endDate?: string
}

const loading = ref(false)
const departments = ref<DepartmentRow[]>([])
const projects = ref<ProjectRow[]>([])
const userOptions = ref<UserOption[]>([])

const departmentCreate = reactive({
  departmentCode: '',
  departmentName: '',
  leaderUserId: undefined as number | undefined,
})

const projectCreate = reactive({
  projectCode: '',
  projectName: '',
  departmentId: undefined as number | undefined,
  projectLeaderUserId: undefined as number | undefined,
  projectStatus: 'ACTIVE',
  dateRange: [] as string[],
})

const departmentEditVisible = ref(false)
const departmentEdit = reactive({
  id: 0,
  departmentCode: '',
  departmentName: '',
  leaderUserId: undefined as number | undefined,
})

const projectEditVisible = ref(false)
const projectEdit = reactive({
  id: 0,
  projectCode: '',
  projectName: '',
  departmentId: undefined as number | undefined,
  projectLeaderUserId: undefined as number | undefined,
  projectStatus: 'ACTIVE',
  dateRange: [] as string[],
})

const userById = (id?: number) => userOptions.value.find((item) => item.id === id)
const departmentById = (id?: number) => departments.value.find((item) => item.id === id)

const formatUser = (id?: number) => {
  if (!id) return '-'
  const user = userById(id)
  if (!user) return `用户#${id}`
  return `${user.displayName} (${user.username}) #${user.id}`
}

const formatDepartment = (id?: number) => {
  if (!id) return '-'
  const dep = departmentById(id)
  if (!dep) return `部门#${id}`
  return `${dep.departmentName} (${dep.departmentCode})`
}

const projectStatusText = (status?: string) => {
  switch (String(status || '').toUpperCase()) {
    case 'ACTIVE':
      return '进行中'
    case 'INACTIVE':
      return '未启用'
    case 'CLOSED':
      return '已关闭'
    default:
      return status || '-'
  }
}

const projectStatusTag = (status?: string): 'success' | 'warning' | 'info' | 'danger' => {
  switch (String(status || '').toUpperCase()) {
    case 'ACTIVE':
      return 'success'
    case 'INACTIVE':
      return 'warning'
    case 'CLOSED':
      return 'info'
    default:
      return 'danger'
  }
}

const loadAll = async () => {
  loading.value = true
  try {
    const [deptResp, projectResp, userResp] = await Promise.all([adminApi.departments(), adminApi.projects(), optionsApi.users()])
    departments.value = Array.isArray(deptResp.data?.data) ? (deptResp.data.data as DepartmentRow[]) : []
    projects.value = Array.isArray(projectResp.data?.data) ? (projectResp.data.data as ProjectRow[]) : []
    userOptions.value = Array.isArray(userResp.data?.data) ? (userResp.data.data as UserOption[]) : []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载字典数据失败'))
  } finally {
    loading.value = false
  }
}

const createDepartment = async () => {
  if (!departmentCreate.departmentCode.trim() || !departmentCreate.departmentName.trim()) {
    ElMessage.warning('请填写部门编码和名称')
    return
  }
  try {
    await adminApi.createDepartment({
      departmentCode: departmentCreate.departmentCode.trim(),
      departmentName: departmentCreate.departmentName.trim(),
      leaderUserId: departmentCreate.leaderUserId ?? null,
    })
    ElMessage.success('部门已创建')
    departmentCreate.departmentCode = ''
    departmentCreate.departmentName = ''
    departmentCreate.leaderUserId = undefined
    await loadAll()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '创建部门失败'))
  }
}

const openEditDepartment = (row: DepartmentRow) => {
  departmentEdit.id = row.id
  departmentEdit.departmentCode = row.departmentCode || ''
  departmentEdit.departmentName = row.departmentName || ''
  departmentEdit.leaderUserId = row.leaderUserId
  departmentEditVisible.value = true
}

const saveDepartmentEdit = async () => {
  if (!departmentEdit.id) return
  if (!departmentEdit.departmentCode.trim() || !departmentEdit.departmentName.trim()) {
    ElMessage.warning('请填写部门编码和名称')
    return
  }
  try {
    await adminApi.updateDepartment(departmentEdit.id, {
      departmentCode: departmentEdit.departmentCode.trim(),
      departmentName: departmentEdit.departmentName.trim(),
      leaderUserId: departmentEdit.leaderUserId ?? null,
    })
    ElMessage.success('部门已更新')
    departmentEditVisible.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '更新部门失败'))
  }
}

const removeDepartment = async (row: DepartmentRow) => {
  try {
    await ElMessageBox.confirm(`确认删除部门「${row.departmentName}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await adminApi.deleteDepartment(row.id)
    ElMessage.success('部门已删除')
    await loadAll()
  } catch (e: unknown) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '删除部门失败'))
  }
}

const createProject = async () => {
  if (!projectCreate.projectCode.trim() || !projectCreate.projectName.trim() || !projectCreate.departmentId) {
    ElMessage.warning('请填写项目编码、名称并选择所属部门')
    return
  }
  const [startDate, endDate] = projectCreate.dateRange.length === 2 ? projectCreate.dateRange : [undefined, undefined]
  try {
    await adminApi.createProject({
      projectCode: projectCreate.projectCode.trim(),
      projectName: projectCreate.projectName.trim(),
      departmentId: projectCreate.departmentId,
      projectLeaderUserId: projectCreate.projectLeaderUserId ?? null,
      projectStatus: projectCreate.projectStatus,
      startDate,
      endDate,
    })
    ElMessage.success('项目已创建')
    projectCreate.projectCode = ''
    projectCreate.projectName = ''
    projectCreate.departmentId = undefined
    projectCreate.projectLeaderUserId = undefined
    projectCreate.projectStatus = 'ACTIVE'
    projectCreate.dateRange = []
    await loadAll()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '创建项目失败'))
  }
}

const openEditProject = (row: ProjectRow) => {
  projectEdit.id = row.id
  projectEdit.projectCode = row.projectCode || ''
  projectEdit.projectName = row.projectName || ''
  projectEdit.departmentId = row.departmentId
  projectEdit.projectLeaderUserId = row.projectLeaderUserId
  projectEdit.projectStatus = String(row.projectStatus || 'ACTIVE').toUpperCase()
  projectEdit.dateRange = row.startDate && row.endDate ? [row.startDate, row.endDate] : []
  projectEditVisible.value = true
}

const saveProjectEdit = async () => {
  if (!projectEdit.id) return
  if (!projectEdit.projectCode.trim() || !projectEdit.projectName.trim() || !projectEdit.departmentId) {
    ElMessage.warning('请填写项目编码、名称并选择所属部门')
    return
  }
  const [startDate, endDate] = projectEdit.dateRange.length === 2 ? projectEdit.dateRange : [undefined, undefined]
  try {
    await adminApi.updateProject(projectEdit.id, {
      projectCode: projectEdit.projectCode.trim(),
      projectName: projectEdit.projectName.trim(),
      departmentId: projectEdit.departmentId,
      projectLeaderUserId: projectEdit.projectLeaderUserId ?? null,
      projectStatus: projectEdit.projectStatus,
      startDate,
      endDate,
    })
    ElMessage.success('项目已更新')
    projectEditVisible.value = false
    await loadAll()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '更新项目失败'))
  }
}

const removeProject = async (row: ProjectRow) => {
  try {
    await ElMessageBox.confirm(`确认删除项目「${row.projectName}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
    })
    await adminApi.deleteProject(row.id)
    ElMessage.success('项目已删除')
    await loadAll()
  } catch (e: unknown) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '删除项目失败'))
  }
}

onMounted(loadAll)
</script>

<style scoped>
.section-title {
  margin: 0 0 12px;
}
</style>
