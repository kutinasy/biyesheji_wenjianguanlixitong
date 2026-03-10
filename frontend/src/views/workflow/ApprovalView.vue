<template>
  <div>
    <h2 class="page-title">审批中心</h2>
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
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column v-if="canReview" label="操作" width="220">
          <template #default="scope">
            <el-button link type="success" :disabled="scope.row.approvalStatus !== 'PENDING'" @click="approve(scope.row.id)">通过</el-button>
            <el-button link type="danger" :disabled="scope.row.approvalStatus !== 'PENDING'" @click="reject(scope.row.id)">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { workflowApi } from '../../api/workflow'
import { useAuthStore } from '../../stores/auth'
import { resolveErrorMessage } from '../../utils/error'
import { approvalStatusText, statusTagType } from '../../utils/status'

const auth = useAuthStore()
const canReview = computed(() => auth.hasPermission('approval:review'))
const canViewAll = computed(() => auth.hasPermission('admin:user:manage'))
const rows = ref<any[]>([])

const load = async () => {
  try {
    const resp = await workflowApi.approvalTasks({
      pageNo: 1,
      pageSize: 50,
      mine: !canViewAll.value,
    })
    rows.value = resp.data.data.records || []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载审批失败'))
  }
}

const approve = async (id: number) => {
  const { value } = await ElMessageBox.prompt('请输入审批意见', '审批通过', { confirmButtonText: '确定', cancelButtonText: '取消' })
  try {
    await workflowApi.approve(id, value || '')
    ElMessage.success('审批通过')
    await load()
  } catch (e: any) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '审批失败'))
  }
}

const reject = async (id: number) => {
  const { value } = await ElMessageBox.prompt('请输入驳回原因', '审批驳回', { confirmButtonText: '确定', cancelButtonText: '取消' })
  try {
    await workflowApi.reject(id, value || '')
    ElMessage.success('已驳回')
    await load()
  } catch (e: any) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '操作失败'))
  }
}

onMounted(load)
</script>

