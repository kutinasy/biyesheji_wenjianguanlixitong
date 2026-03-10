<template>
  <div>
    <h2 class="page-title">协同请求详情管理</h2>

    <div class="page-card toolbar">
      <el-button @click="goBack">返回进度总览</el-button>
      <el-form :inline="true">
        <el-form-item label="状态筛选">
          <el-select v-model="status" style="width: 180px" @change="load">
            <el-option label="全部" value="" />
            <el-option label="待处理" value="PENDING" />
            <el-option label="已处理" value="DONE" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card" v-if="canCreate">
      <el-form :inline="true" :model="form">
        <el-form-item label="项目">
          <el-select v-model="form.projectId" filterable placeholder="请选择项目" style="width: 210px">
            <el-option v-for="item in projectOptions" :key="item.id" :label="`${item.id} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标用户">
          <el-select v-model="form.targetUserId" filterable placeholder="请选择目标用户" style="width: 260px">
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="`${user.displayName} (${user.username}) #${user.id}`"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.requestType" style="width: 140px">
            <el-option label="补充" value="SUPPLEMENT" />
            <el-option label="澄清" value="CLARIFICATION" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" style="width: 320px" placeholder="请输入协同内容" @keyup.enter="create" />
        </el-form-item>
        <el-form-item><el-button type="primary" @click="create">提交</el-button></el-form-item>
      </el-form>
    </div>

    <div class="page-card">
      <el-table :data="rows" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="projectId" label="项目ID" width="90" />
        <el-table-column prop="requesterUserId" label="发起人ID" width="100" />
        <el-table-column prop="targetUserId" label="目标用户ID" width="100" />
        <el-table-column prop="requestType" label="类型" width="120" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.processStatus)" size="small">
              {{ processStatusText(scope.row.processStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="内容" min-width="260" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column prop="updatedAt" label="更新时间" width="180" />
        <el-table-column v-if="canProcess" label="操作" width="220">
          <template #default="scope">
            <el-button
              link
              type="success"
              :disabled="scope.row.processStatus !== 'PENDING'"
              @click="process(scope.row.id, 'DONE')"
            >
              标记已处理
            </el-button>
            <el-button
              link
              type="danger"
              :disabled="scope.row.processStatus !== 'PENDING'"
              @click="process(scope.row.id, 'REJECT')"
            >
              驳回
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { workflowApi } from '../../api/workflow'
import { optionsApi, type IdNameOption, type UserOption } from '../../api/options'
import { useAuthStore } from '../../stores/auth'
import { resolveErrorMessage } from '../../utils/error'
import { processStatusText, statusTagType } from '../../utils/status'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const canCreate = computed(() => auth.hasPermission('collab:create'))
const canProcess = computed(() => auth.hasPermission('collab:view'))
const canViewAll = computed(() => auth.hasPermission('admin:user:manage'))

const status = ref('')
const rows = ref<any[]>([])
const projectOptions = ref<IdNameOption[]>([])
const userOptions = ref<UserOption[]>([])

const form = reactive({
  projectId: undefined as number | undefined,
  targetUserId: undefined as number | undefined,
  requestType: 'SUPPLEMENT',
  content: '请补充项目节点图纸',
})

const goBack = () => {
  router.push('/progress')
}

const load = async () => {
  try {
    const resp = await workflowApi.collabList({
      pageNo: 1,
      pageSize: 100,
      status: status.value || undefined,
      mine: !canViewAll.value,
    })
    rows.value = resp.data.data.records || []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载协同请求失败'))
  }
}

const loadOptions = async () => {
  try {
    const [projectsResp, usersResp] = await Promise.all([optionsApi.projects(), optionsApi.users()])
    projectOptions.value = Array.isArray(projectsResp.data.data) ? (projectsResp.data.data as IdNameOption[]) : []
    userOptions.value = Array.isArray(usersResp.data.data) ? (usersResp.data.data as UserOption[]) : []
    const firstProject = projectOptions.value[0]
    const firstUser = userOptions.value[0]
    if (!form.projectId && firstProject) form.projectId = firstProject.id
    if (!form.targetUserId && firstUser) form.targetUserId = firstUser.id
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载项目/用户选项失败'))
  }
}

const create = async () => {
  if (!canCreate.value) {
    ElMessage.warning('当前账号无发起协同权限')
    return
  }
  if (!form.projectId || !form.targetUserId) {
    ElMessage.warning('请选择项目和目标用户')
    return
  }
  if (!form.content.trim()) {
    ElMessage.warning('请输入协同内容')
    return
  }
  try {
    await workflowApi.createCollab({
      projectId: form.projectId,
      targetUserId: form.targetUserId,
      requestType: form.requestType,
      content: form.content.trim(),
    })
    ElMessage.success('协同请求已提交')
    await load()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '提交失败'))
  }
}

const process = async (id: number, action: 'DONE' | 'REJECT') => {
  try {
    await workflowApi.collabProcess(id, {
      action,
      comment: action === 'DONE' ? '已处理完成' : '驳回协同请求',
    })
    ElMessage.success('处理成功')
    await load()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '处理失败'))
  }
}

onMounted(async () => {
  const initStatus = String(route.query.status || '').toUpperCase()
  if (['PENDING', 'DONE', 'REJECTED'].includes(initStatus)) {
    status.value = initStatus
  }
  await Promise.all([load(), loadOptions()])
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

