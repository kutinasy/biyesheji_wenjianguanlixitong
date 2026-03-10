<template>
  <div>
    <h2 class="page-title">安全审计报表</h2>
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
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { reportApi } from '../../api/ops'

const summary = reactive<Record<string, any>>({})

const load = async () => {
  try {
    const resp = await reportApi.security()
    Object.assign(summary, resp.data.data || {})
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载安全报表失败')
  }
}

onMounted(load)
</script>
