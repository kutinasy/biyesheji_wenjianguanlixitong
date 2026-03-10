<template>
  <div>
    <h2 class="page-title">项目资料总览</h2>
    <div class="page-card">
      <el-descriptions :column="3" border>
        <el-descriptions-item label="资料总数">{{ summary.totalFiles ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="锁定资料">{{ summary.lockedFiles ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="近7天上传">{{ summary.recentUpload ?? 0 }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="page-card">
      <div class="table-header-tip">点击项目可进入资料中心管理该项目文件</div>
      <el-table :data="rows" stripe>
        <el-table-column label="项目" min-width="220">
          <template #default="scope">
            <el-button link type="primary" @click="goManage(scope.row)">
              {{ projectLabel(scope.row) }}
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

const projectLabel = (row: any) => {
  if (row?.projectName) {
    return `${row.projectName}（ID: ${row.projectId}）`
  }
  return `项目ID: ${row?.projectId ?? '-'}`
}

const goManage = (row: any) => {
  const projectId = Number(row?.projectId)
  if (!projectId) {
    ElMessage.warning('项目ID无效，无法跳转')
    return
  }
  router.push({
    name: 'files',
    query: {
      projectId: String(projectId),
      from: 'project-report',
    },
  })
}

const load = async () => {
  try {
    const resp = await reportApi.project()
    Object.assign(summary, resp.data.data.summary || {})
    rows.value = resp.data.data.projectStats || []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载项目报表失败'))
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
