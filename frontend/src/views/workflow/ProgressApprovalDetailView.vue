<template>
  <div>
    <h2 class="page-title">审批任务详情管理</h2>

    <div class="page-card toolbar">
      <el-button @click="goBack">返回进度总览</el-button>
      <el-form :inline="true">
        <el-form-item label="状态筛选">
          <el-select v-model="status" style="width: 180px" @change="load">
            <el-option label="全部" value="" />
            <el-option label="待审批" value="PENDING" />
            <el-option label="已通过" value="APPROVED" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card">
      <el-table :data="rows" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" min-width="220" />
        <el-table-column prop="approvalType" label="类型" width="140" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.approvalStatus)" size="small">
              {{ approvalStatusText(scope.row.approvalStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="assigneeUserId" label="审批人ID" width="100" />
        <el-table-column prop="requesterUserId" label="发起人ID" width="100" />
        <el-table-column prop="reviewedComment" label="审批意见" min-width="160" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column prop="reviewedAt" label="处理时间" width="180" />
        <el-table-column v-if="canReview" label="操作" width="220">
          <template #default="scope">
            <el-button
              link
              type="success"
              :disabled="scope.row.approvalStatus !== 'PENDING'"
              @click="approve(scope.row.id)"
            >
              通过
            </el-button>
            <el-button
              link
              type="danger"
              :disabled="scope.row.approvalStatus !== 'PENDING'"
              @click="reject(scope.row.id)"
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
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { workflowApi } from '../../api/workflow'
import { useAuthStore } from '../../stores/auth'
import { resolveErrorMessage } from '../../utils/error'
import { approvalStatusText, statusTagType } from '../../utils/status'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const canReview = computed(() => auth.hasPermission('approval:review'))
const canViewAll = computed(() => auth.hasPermission('admin:user:manage'))

const rows = ref<any[]>([])
const status = ref('')

const goBack = () => {
  router.push('/progress')
}

const load = async () => {
  try {
    const resp = await workflowApi.approvalTasks({
      pageNo: 1,
      pageSize: 100,
      status: status.value || undefined,
      mine: !canViewAll.value,
    })
    rows.value = resp.data.data.records || []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载审批任务失败'))
  }
}

const approve = async (id: number) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入审批意见', '审批通过', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    })
    await workflowApi.approve(id, value || '')
    ElMessage.success('审批通过')
    await load()
  } catch (e: any) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '审批失败'))
  }
}

const reject = async (id: number) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回原因', '审批驳回', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    })
    await workflowApi.reject(id, value || '')
    ElMessage.success('已驳回')
    await load()
  } catch (e: any) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '操作失败'))
  }
}

onMounted(async () => {
  const initStatus = String(route.query.status || '').toUpperCase()
  if (['PENDING', 'APPROVED', 'REJECTED'].includes(initStatus)) {
    status.value = initStatus
  }
  await load()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>

