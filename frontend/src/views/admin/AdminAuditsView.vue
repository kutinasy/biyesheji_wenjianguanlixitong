<template>
  <div>
    <h2 class="page-title">审计日志</h2>
    <div class="page-card">
      <el-tabs v-model="active">
        <el-tab-pane label="操作日志" name="op">
          <div class="admin-table-wrap">
            <el-table class="admin-table" :data="opRows" stripe>
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="username" label="用户" width="120" />
            <el-table-column prop="requestMethod" label="方法" width="100" />
            <el-table-column prop="requestPath" label="路径" min-width="240" />
            <el-table-column prop="statusCode" label="状态码" width="100" />
            <el-table-column prop="durationMs" label="耗时ms" width="120" />
          </el-table>
          </div>
        </el-tab-pane>
        <el-tab-pane label="下载日志" name="download">
          <div class="admin-table-wrap">
            <el-table class="admin-table" :data="downloadRows" stripe>
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="username" label="用户" width="120" />
            <el-table-column prop="fileId" label="文件ID" width="120" />
            <el-table-column prop="requestIp" label="IP" width="140" />
            <el-table-column prop="createdAt" label="时间" min-width="180" />
          </el-table>
          </div>
        </el-tab-pane>
        <el-tab-pane label="登录日志" name="login">
          <div class="admin-table-wrap">
            <el-table class="admin-table" :data="loginRows" stripe>
            <el-table-column prop="id" label="ID" width="80" />
            <el-table-column prop="username" label="用户名" width="140" />
            <el-table-column prop="successFlag" label="成功" width="80" />
            <el-table-column prop="requestIp" label="IP" width="140" />
            <el-table-column prop="message" label="信息" min-width="180" />
            <el-table-column prop="createdAt" label="时间" min-width="180" />
          </el-table>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { auditApi } from '../../api/ops'

const active = ref('op')
const opRows = ref<any[]>([])
const downloadRows = ref<any[]>([])
const loginRows = ref<any[]>([])

const load = async () => {
  try {
    const [opResp, downResp, loginResp] = await Promise.all([
      auditApi.operations({ pageNo: 1, pageSize: 100 }),
      auditApi.downloads({ pageNo: 1, pageSize: 100, mine: false }),
      auditApi.logins({ pageNo: 1, pageSize: 100 }),
    ])
    opRows.value = opResp.data.data.records || []
    downloadRows.value = downResp.data.data.records || []
    loginRows.value = loginResp.data.data.records || []
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载日志失败')
  }
}

onMounted(load)
</script>
