<template>
  <div>
    <h2 class="page-title">共享申请</h2>

    <div class="page-card" v-if="canApply">
      <el-form :inline="true" :model="form">
        <el-form-item label="文件">
          <el-select
            v-model="form.fileId"
            filterable
            remote
            reserve-keyword
            clearable
            :remote-method="onFileSearch"
            :loading="fileSearchLoading"
            placeholder="输入文件名或文件ID检索并选择"
            style="width: 320px"
          >
            <el-option
              v-for="item in fileOptions"
              :key="item.id"
              :label="`${item.fileName} (#${item.id})`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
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
        <el-table-column prop="fileId" label="文件" width="80" />
        <el-table-column prop="applicantUserId" label="申请人" width="100" />
        <el-table-column prop="reviewerUserId" label="审批人" width="100" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.shareStatus)" size="small">
              {{ shareStatusText(scope.row.shareStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="220" />
        <el-table-column v-if="canReview" label="操作" width="220">
          <template #default="scope">
            <el-button
              link
              type="success"
              :disabled="scope.row.shareStatus !== 'PENDING'"
              @click="review(scope.row.id, 'APPROVE')"
            >通过</el-button>
            <el-button
              link
              type="danger"
              :disabled="scope.row.shareStatus !== 'PENDING'"
              @click="review(scope.row.id, 'REJECT')"
            >驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { workflowApi } from '../../api/workflow'
import { fileApi } from '../../api/files'
import { useAuthStore } from '../../stores/auth'
import { resolveErrorMessage } from '../../utils/error'
import { shareStatusText, statusTagType } from '../../utils/status'

interface ReviewerOption {
  id: number
  username: string
  displayName: string
}

interface FileOption {
  id: number
  fileName: string
}

const auth = useAuthStore()
const canApply = computed(() => auth.hasPermission('share:apply'))
const canReview = computed(() => auth.hasPermission('share:review'))
const canViewAll = computed(() => auth.hasPermission('admin:user:manage'))

const form = reactive({
  fileId: undefined as number | undefined,
  reviewerUserId: undefined as number | undefined,
  reason: '申请跨部门共享',
})

const reviewers = ref<ReviewerOption[]>([])
const fileOptions = ref<FileOption[]>([])
const fileSearchLoading = ref(false)
const rows = ref<any[]>([])

const load = async () => {
  try {
    const resp = await workflowApi.shareList({
      pageNo: 1,
      pageSize: 50,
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
    const firstReviewer = reviewers.value.length > 0 ? reviewers.value[0] : undefined
    if (!form.reviewerUserId && firstReviewer) {
      form.reviewerUserId = firstReviewer.id
    }
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载审批人失败'))
  }
}

const loadFileOptions = async (keyword: string) => {
  const query = (keyword || '').trim()
  const isNumericQuery = /^\d+$/.test(query)
  fileSearchLoading.value = true
  try {
    const options: FileOption[] = []

    if (isNumericQuery && query) {
      const fileId = Number(query)
      if (fileId > 0) {
        try {
          const detailResp = await fileApi.detail(fileId)
          const file = detailResp.data.data
          if (file) {
            options.push({
              id: Number(file.id),
              fileName: String(file.fileName || `文件-${file.id}`),
            })
          }
        } catch {
          // id 不存在或无权限时，不弹窗打断输入，仅展示空选项
        }
      }
    } else {
      const resp = await fileApi.search({
        pageNo: 1,
        pageSize: 20,
        fileName: query || undefined,
      })
      const records = resp.data.data.records || []
      for (const item of records) {
        options.push({
          id: Number(item.id),
          fileName: String(item.fileName || `文件-${item.id}`),
        })
      }
    }

    fileOptions.value = options
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载文件选项失败'))
  } finally {
    fileSearchLoading.value = false
  }
}

const onFileSearch = (query: string) => {
  void loadFileOptions((query || '').trim())
}

const apply = async () => {
  if (!form.reviewerUserId) {
    ElMessage.warning('请选择审批人')
    return
  }
  const fileId = Number(form.fileId)
  if (!fileId) {
    ElMessage.warning('请先按文件名或文件ID检索并选择文件')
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
  await Promise.all([load(), loadReviewers(), loadFileOptions('')])
})
</script>

<style scoped>
.form-tip {
  margin-top: 8px;
  color: #909399;
  font-size: 12px;
}
</style>

