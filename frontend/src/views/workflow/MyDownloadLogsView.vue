<template>
  <div>
    <h2 class="page-title">我的下载日志</h2>

    <div class="page-card">
      <el-table :data="rows" stripe>
        <el-table-column prop="id" label="ID" width="90" />
        <el-table-column prop="fileId" label="文件ID" width="120" />
        <el-table-column prop="requestIp" label="IP" width="150" />
        <el-table-column prop="userAgent" label="设备信息" min-width="320" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="下载时间" width="190" />
      </el-table>

      <div style="margin-top: 12px; text-align: right">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="pagination.total"
          :page-size="pagination.pageSize"
          :current-page="pagination.pageNo"
          @current-change="changePage"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { auditApi } from '../../api/ops'
import { resolveErrorMessage } from '../../utils/error'

const rows = ref<any[]>([])
const pagination = reactive({
  pageNo: 1,
  pageSize: 20,
  total: 0,
})

const load = async () => {
  try {
    const resp = await auditApi.downloads({
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
      mine: true,
    })
    const page = resp.data?.data ?? {}
    rows.value = Array.isArray(page.records) ? page.records : []
    pagination.total = Number(page.total || 0)
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载下载日志失败'))
  }
}

const changePage = async (pageNo: number) => {
  pagination.pageNo = pageNo
  await load()
}

onMounted(load)
</script>
