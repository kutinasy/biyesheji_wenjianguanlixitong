<template>
  <div>
    <h2 class="page-title">系统仪表盘</h2>
    <div class="page-card">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="资料总数">{{ summary.totalFiles ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="锁定资料">{{ summary.lockedFiles ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="近7天上传">{{ summary.recentUpload ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="当前时间">{{ now }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="page-card">
      <h3>部门资料排行（Top20）</h3>
      <el-table :data="departmentStats" stripe>
        <el-table-column prop="departmentId" label="部门ID" width="120" />
        <el-table-column prop="fileCount" label="资料数" />
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { reportApi } from '../api/ops'

const summary = reactive<Record<string, any>>({})
const departmentStats = ref<any[]>([])
const now = ref(new Date().toLocaleString())

const load = async () => {
  try {
    const resp = await reportApi.department()
    summary.totalFiles = resp.data.data.summary?.totalFiles
    summary.lockedFiles = resp.data.data.summary?.lockedFiles
    summary.recentUpload = resp.data.data.summary?.recentUpload
    departmentStats.value = resp.data.data.departmentStats || []
  } catch (e: any) {
    ElMessage.warning(e?.response?.data?.message || '当前账号暂无仪表盘权限，已进入基础视图')
  }
}

onMounted(load)
</script>
