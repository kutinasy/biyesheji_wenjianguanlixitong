<template>
  <div>
    <h2 class="page-title">备份与容量</h2>
    <div class="page-card">
      <el-input
        v-model="createRemark"
        placeholder="备份备注（可选）"
        style="width: 280px; margin-right: 8px"
        clearable
      />
      <el-button type="primary" @click="createBackup">创建备份</el-button>
      <el-button type="warning" :disabled="!selectedBackupName" @click="openRestoreDialog">恢复选中备份</el-button>
      <el-button :disabled="!selectedRow" @click="editSelectedRemark">修改选中备注</el-button>
      <el-button @click="load">刷新</el-button>
      <div style="margin-top: 12px">当前选中备份：{{ selectedBackupName || '未选择' }}</div>
      <div style="margin-top: 12px">当前存储根路径：{{ usage.storageRoot || '-' }}</div>
      <div>数据库资料记录数：{{ usage.fileRows || 0 }}</div>
      <div>采样时间：{{ usage.timestamp || '-' }}</div>
    </div>

    <div class="page-card">
      <div class="admin-table-wrap">
        <el-table class="admin-table" :data="rows" stripe @current-change="onCurrentChange" highlight-current-row>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="backupName" label="备份名" min-width="180" />
        <el-table-column prop="remark" label="备注" min-width="220" />
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.backupStatus)" size="small">
              {{ backupStatusText(scope.row.backupStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="数据库" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.includeDbFlag ? 'success' : 'info'" size="small">
              {{ scope.row.includeDbFlag ? '包含' : '不包含' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="存储文件" width="110">
          <template #default="scope">
            <el-tag :type="scope.row.includeStorageFlag ? 'success' : 'info'" size="small">
              {{ scope.row.includeStorageFlag ? '包含' : '不包含' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="backupPath" label="路径" min-width="260" />
        <el-table-column prop="createdAt" label="时间" width="180" />
      </el-table>
      </div>
    </div>

    <el-dialog v-model="restoreDialogVisible" title="恢复备份" width="460px">
      <div style="margin-bottom: 12px">备份名：{{ selectedBackupName || '-' }}</div>
      <el-form label-width="110px">
        <el-form-item label="恢复数据库">
          <el-switch v-model="restoreForm.restoreDb" />
        </el-form-item>
        <el-form-item label="恢复文件存储">
          <el-switch v-model="restoreForm.restoreStorage" />
        </el-form-item>
      </el-form>
      <div style="color: #e67e22; font-size: 13px">
        恢复会覆盖当前数据，建议先创建一次新备份再执行恢复。
      </div>
      <template #footer>
        <el-button @click="restoreDialogVisible = false">取消</el-button>
        <el-button type="warning" @click="restoreBackup">确认恢复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { opsApi } from '../../api/ops'
import { backupStatusText, statusTagType } from '../../utils/status'
import { resolveErrorMessage } from '../../utils/error'

const rows = ref<any[]>([])
const createRemark = ref('')
const usage = reactive<Record<string, any>>({})
const selectedBackupName = ref('')
const selectedRow = ref<any | null>(null)
const restoreDialogVisible = ref(false)
const restoreForm = reactive({
  restoreDb: true,
  restoreStorage: true,
})

const load = async () => {
  try {
    const [recordResp, usageResp] = await Promise.all([
      opsApi.backupRecords({ pageNo: 1, pageSize: 100 }),
      opsApi.storageUsage(),
    ])
    rows.value = recordResp.data.data.records || []
    Object.assign(usage, usageResp.data.data || {})
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '加载运维信息失败')
  }
}

const createBackup = async () => {
  try {
    await opsApi.createBackup({
      includeDb: true,
      includeStorage: true,
      remark: createRemark.value?.trim() || undefined,
    })
    ElMessage.success('备份任务创建成功')
    createRemark.value = ''
    await load()
  } catch (e: any) {
    ElMessage.error(await resolveErrorMessage(e, '创建备份失败'))
  }
}

const onCurrentChange = (row: any) => {
  selectedRow.value = row || null
  selectedBackupName.value = row?.backupName || ''
}

const openRestoreDialog = () => {
  if (!selectedBackupName.value || !selectedRow.value) {
    ElMessage.warning('请先选择备份记录')
    return
  }
  restoreForm.restoreDb = selectedRow.value.includeDbFlag === 1
  restoreForm.restoreStorage = selectedRow.value.includeStorageFlag === 1
  if (!restoreForm.restoreDb && !restoreForm.restoreStorage) {
    restoreForm.restoreDb = true
  }
  restoreDialogVisible.value = true
}

const restoreBackup = async () => {
  if (!selectedBackupName.value || !selectedRow.value) {
    ElMessage.warning('请先选择备份记录')
    return
  }
  if (!restoreForm.restoreDb && !restoreForm.restoreStorage) {
    ElMessage.warning('请至少选择一项恢复内容')
    return
  }
  try {
    await opsApi.restoreBackup({
      backupName: selectedBackupName.value,
      restoreDb: restoreForm.restoreDb,
      restoreStorage: restoreForm.restoreStorage,
    })
    restoreDialogVisible.value = false
    ElMessage.success('恢复完成')
    await load()
  } catch (e: any) {
    ElMessage.error(await resolveErrorMessage(e, '恢复失败'))
  }
}

const editSelectedRemark = async () => {
  if (!selectedRow.value) {
    ElMessage.warning('请先选择备份记录')
    return
  }
  try {
    const { value } = await ElMessageBox.prompt('请输入备份备注（留空可清空）', '修改备注', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputValue: selectedRow.value.remark || '',
      inputPlaceholder: '最多 500 字',
    })
    await opsApi.updateBackupRemark(Number(selectedRow.value.id), String(value || '').trim())
    ElMessage.success('备注已更新')
    await load()
  } catch (e: any) {
    if (e === 'cancel') return
    ElMessage.error(await resolveErrorMessage(e, '更新备注失败'))
  }
}

onMounted(load)
</script>
