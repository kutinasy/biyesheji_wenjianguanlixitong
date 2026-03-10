<template>
  <div>
    <h2 class="page-title">部门资料总览</h2>

    <div class="page-card">
      <el-descriptions :column="3" border>
        <el-descriptions-item label="资料总数">{{ summary.totalFiles ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="锁定资料">{{ summary.lockedFiles ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="近7天上传">{{ summary.recentUpload ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="下载总次数">{{ summary.downloadCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="共享申请总数">{{ summary.shareCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="检索总次数">{{ summary.searchCount ?? 0 }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="page-card">
      <div class="table-header-tip">点击部门可进入资料中心管理该部门文件</div>
      <el-table :data="rows" stripe>
        <el-table-column label="部门" min-width="220">
          <template #default="scope">
            <el-button link type="primary" @click="goManage(scope.row)">
              {{ departmentLabel(scope.row) }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column prop="fileCount" label="资料数量" width="140" />
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { reportApi } from '../../api/ops'
import { resolveErrorMessage } from '../../utils/error'

const router = useRouter()
const summary = reactive<Record<string, any>>({})
const rows = ref<any[]>([])

const departmentLabel = (row: any) => {
  if (row?.departmentName) {
    return `${row.departmentName}（ID: ${row.departmentId}）`
  }
  return `部门ID: ${row?.departmentId ?? '-'}`
}

const goManage = (row: any) => {
  const departmentId = Number(row?.departmentId)
  if (!departmentId) {
    ElMessage.warning('部门ID无效，无法跳转')
    return
  }
  router.push({
    name: 'files',
    query: {
      departmentId: String(departmentId),
      from: 'department-report',
    },
  })
}

const load = async () => {
  try {
    const resp = await reportApi.department()
    Object.assign(summary, resp.data.data.summary || {})
    rows.value = resp.data.data.departmentStats || []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载部门报表失败'))
  }
}

onMounted(load)
</script>

<style scoped>
.table-header-tip {
  margin-bottom: 12px;
  color: #606266;
  font-size: 13px;
}
</style>
