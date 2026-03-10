<template>
  <div>
    <h2 class="page-title">共享申请详情管理</h2>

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

    <div class="page-card" v-if="canApply">
      <el-form :inline="true" :model="form">
        <el-form-item label="文件ID"><el-input v-model="form.fileId" /></el-form-item>
        <el-form-item label="审批人">
          <el-select v-model="form.reviewerUserId" filterable placeholder="请选择审批人" style="width: 260px">
            <el-option
              v-for="item in reviewers"
              :key="item.id"
              :label="`${item.displayName} (${item.username}) #${item.id}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="原因"><el-input v-model="form.reason" style="width: 300px" /></el-form-item>
        <el-form-item><el-button type="primary" @click="apply">发起申请</el-button></el-form-item>
      </el-form>
      <div v-if="reviewers.length === 0" class="form-tip">当前没有可选审批人，请联系管理员检查角色权限。</div>
    </div>

    <div class="page-card">
      <el-table :data="rows" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="fileId" label="文件ID" width="90" />
        <el-table-column prop="applicantUserId" label="申请人ID" width="100" />
        <el-table-column prop="reviewerUserId" label="审批人ID" width="100" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.shareStatus)" size="small">
              {{ shareStatusText(scope.row.shareStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="180" />
        <el-table-column prop="reviewedComment" label="审批意见" min-width="160" />
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column prop="reviewedAt" label="处理时间" width="180" />
        <el-table-column v-if="canReview" label="操作" width="220">
          <template #default="scope">
            <el-button
              link
              type="success"
              :disabled="scope.row.shareStatus !== 'PENDING'"
              @click="review(scope.row.id, 'APPROVE')"
            >
              通过
            </el-button>
            <el-button
              link
              type="danger"
              :disabled="scope.row.shareStatus !== 'PENDING'"
              @click="review(scope.row.id, 'REJECT')"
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
import { useAuthStore } from '../../stores/auth'
import { resolveErrorMessage } from '../../utils/error'
import { shareStatusText, statusTagType } from '../../utils/status'

interface ReviewerOption {
  id: number
  username: string
  displayName: string
}

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const canApply = computed(() => auth.hasPermission('share:apply'))
const canReview = computed(() => auth.hasPermission('share:review'))
const canViewAll = computed(() => auth.hasPermission('admin:user:manage'))

const status = ref('')
const rows = ref<any[]>([])
const reviewers = ref<ReviewerOption[]>([])

const form = reactive({
  fileId: '1',
  reviewerUserId: undefined as number | undefined,
  reason: '申请跨部门共享',
})

const goBack = () => {
  router.push('/progress')
}

const load = async () => {
  try {
    const resp = await workflowApi.shareList({
      pageNo: 1,
      pageSize: 100,
      status: status.value || undefined,
      mine: !canViewAll.value,
    })
    rows.value = resp.data.data.records || []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载共享申请失败'))
  }
}

const loadReviewers = async () => {
  try {
    const resp = await workflowApi.shareReviewers()
    reviewers.value = Array.isArray(resp.data.data) ? (resp.data.data as ReviewerOption[]) : []
    const first = reviewers.value[0]
    if (!form.reviewerUserId && first) {
      form.reviewerUserId = first.id
    }
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载审批人失败'))
  }
}

const apply = async () => {
  if (!form.reviewerUserId) {
    ElMessage.warning('请选择审批人')
    return
  }
  const fileId = Number(form.fileId)
  if (!fileId) {
    ElMessage.warning('请输入正确的文件ID')
    return
  }
  try {
    await workflowApi.shareApply({
      fileId,
      reviewerUserId: form.reviewerUserId,
      reason: form.reason,
    })
    ElMessage.success('申请已提交')
    await load()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '提交失败'))
  }
}

const review = async (id: number, action: 'APPROVE' | 'REJECT') => {
  try {
    await workflowApi.shareReview(id, { action, comment: action === 'APPROVE' ? '同意共享' : '不同意共享' })
    ElMessage.success('处理成功')
    await load()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '处理失败'))
  }
}

onMounted(async () => {
  const initStatus = String(route.query.status || '').toUpperCase()
  if (['PENDING', 'APPROVED', 'REJECTED'].includes(initStatus)) {
    status.value = initStatus
  }
  await Promise.all([load(), loadReviewers()])
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.form-tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}
</style>

