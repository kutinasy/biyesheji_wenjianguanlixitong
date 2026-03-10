<template>
  <div>
    <h2 class="page-title">项目进度管理</h2>

    <div class="progress-grid">
      <div class="page-card">
        <div class="card-head">
          <h3>审批任务进度</h3>
          <el-button link type="primary" @click="openDetail('approval')">查看详情与管理</el-button>
        </div>
        <el-table :data="approvalRows" stripe>
          <el-table-column label="状态" width="180">
            <template #default="scope">
              <el-button link type="primary" @click="openDetail('approval', scope.row.status)">
                {{ scope.row.statusCn }}
              </el-button>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="数量" />
        </el-table>
      </div>

      <div class="page-card">
        <div class="card-head">
          <h3>共享申请进度</h3>
          <el-button link type="primary" @click="openDetail('share')">查看详情与管理</el-button>
        </div>
        <el-table :data="shareRows" stripe>
          <el-table-column label="状态" width="180">
            <template #default="scope">
              <el-button link type="primary" @click="openDetail('share', scope.row.status)">
                {{ scope.row.statusCn }}
              </el-button>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="数量" />
        </el-table>
      </div>

      <div class="page-card">
        <div class="card-head">
          <h3>协同请求进度</h3>
          <el-button link type="primary" @click="openDetail('collab')">查看详情与管理</el-button>
        </div>
        <el-table :data="collabRows" stripe>
          <el-table-column label="状态" width="180">
            <template #default="scope">
              <el-button link type="primary" @click="openDetail('collab', scope.row.status)">
                {{ scope.row.statusCn }}
              </el-button>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="数量" />
        </el-table>
      </div>

      <div class="page-card">
        <div class="card-head">
          <h3>客户反馈进度</h3>
          <el-button link type="primary" @click="openDetail('feedback')">查看详情与管理</el-button>
        </div>
        <el-table :data="feedbackRows" stripe>
          <el-table-column label="状态" width="180">
            <template #default="scope">
              <el-button link type="primary" @click="openDetail('feedback', scope.row.status)">
                {{ scope.row.statusCn }}
              </el-button>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="数量" />
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { reportApi } from '../../api/ops'
import { approvalStatusText, processStatusText, shareStatusText } from '../../utils/status'

const router = useRouter()
const approvalRows = ref<any[]>([])
const shareRows = ref<any[]>([])
const collabRows = ref<any[]>([])
const feedbackRows = ref<any[]>([])

const withStatusCn = (rows: any[], mapper: (status?: string) => string) =>
  rows.map((item) => ({
    ...item,
    statusCn: mapper(item.status),
  }))

const openDetail = (module: 'approval' | 'share' | 'collab' | 'feedback', status?: string) => {
  router.push({
    path: `/progress/${module}`,
    query: status ? { status } : {},
  })
}

const load = async () => {
  try {
    const resp = await reportApi.progress()
    approvalRows.value = withStatusCn(resp.data.data.approvalProgress || [], approvalStatusText)
    shareRows.value = withStatusCn(resp.data.data.shareProgress || [], shareStatusText)
    collabRows.value = withStatusCn(resp.data.data.collabProgress || [], processStatusText)
    feedbackRows.value = withStatusCn(resp.data.data.feedbackProgress || [], processStatusText)
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载进度数据失败')
  }
}

onMounted(load)
</script>

<style scoped>
.progress-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

@media (max-width: 1000px) {
  .progress-grid {
    grid-template-columns: 1fr;
  }
}
</style>
