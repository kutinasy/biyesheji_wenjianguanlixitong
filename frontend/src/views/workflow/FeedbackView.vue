<template>
  <div>
    <h2 class="page-title">客户反馈</h2>

    <div class="page-card" v-if="canCreate">
      <el-form :inline="true" :model="form">
        <el-form-item label="项目">
          <el-select v-model="form.projectId" filterable placeholder="请选择项目" style="width: 210px" @change="onProjectChange">
            <el-option v-for="item in projectOptions" :key="item.id" :label="`${item.id} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="文件">
          <el-select v-model="form.fileId" clearable filterable placeholder="可选，关联具体文件" style="width: 320px">
            <el-option
              v-for="item in fileOptions"
              :key="item.id"
              :label="`${item.id} - ${item.fileName}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="反馈内容">
          <el-input
            v-model="feedbackPreview"
            readonly
            style="width: 360px"
            placeholder="点击输入反馈内容"
            @click="openEditor"
          />
        </el-form-item>
        <el-form-item>
          <el-button @click="openEditor">编辑内容</el-button>
          <el-button type="primary" @click="create">提交反馈</el-button>
        </el-form-item>
      </el-form>
    </div>
    <div class="page-card" v-else>
      <el-alert type="info" :closable="false" title="当前账号只有反馈查看权限，不能提交反馈。" />
    </div>

    <div class="page-card">
      <el-form :inline="true">
        <el-form-item label="状态筛选">
          <el-select v-model="status" style="width: 180px" @change="load">
            <el-option label="全部" value="" />
            <el-option label="待处理" value="PENDING" />
            <el-option label="已处理" value="DONE" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
      </el-form>
      <el-table :data="rows" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="projectId" label="项目" width="90" />
        <el-table-column prop="fileId" label="文件" width="90" />
        <el-table-column prop="submitterUserId" label="提交人ID" width="100" />
        <el-table-column label="提交人" width="180">
          <template #default="scope">
            {{ submitterName(scope.row.submitterUserId) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.processStatus)" size="small">
              {{ statusText(scope.row.processStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="反馈内容" min-width="260">
          <template #default="scope">
            <el-button link type="primary" class="content-link" @click="openContent(scope.row.feedbackContent)">
              {{ briefContent(scope.row.feedbackContent) }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column v-if="canProcess" label="操作" width="220">
          <template #default="scope">
            <el-button
              link
              type="success"
              :disabled="scope.row.processStatus !== 'PENDING'"
              @click="process(scope.row.id, 'DONE')"
            >
              标记已处理
            </el-button>
            <el-button
              link
              type="danger"
              :disabled="scope.row.processStatus !== 'PENDING'"
              @click="process(scope.row.id, 'REJECT')"
            >
              驳回
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="editorVisible" title="输入反馈内容" width="680px">
      <el-input
        v-model="editorDraft"
        type="textarea"
        :rows="10"
        maxlength="1000"
        show-word-limit
        placeholder="请输入详细反馈内容"
      />
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmEditor">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="contentDialogVisible" title="反馈内容详情" width="560px">
      <div class="content-full">{{ activeContent || '无内容' }}</div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { workflowApi } from '../../api/workflow'
import { fileApi } from '../../api/files'
import { optionsApi, type IdNameOption, type UserOption } from '../../api/options'
import { useAuthStore } from '../../stores/auth'
import { resolveErrorMessage } from '../../utils/error'

interface FileOption {
  id: number
  fileName: string
}

const auth = useAuthStore()
const canCreate = computed(() => auth.hasPermission('feedback:create'))
const canViewAll = computed(() => auth.hasPermission('admin:user:manage'))
const canProcess = computed(() => auth.hasPermission('feedback:view'))
const status = ref('')

const form = reactive({
  projectId: undefined as number | undefined,
  fileId: undefined as number | undefined,
  feedbackContent: '请增加交付图纸尺寸标注',
})

const rows = ref<any[]>([])
const projectOptions = ref<IdNameOption[]>([])
const fileOptions = ref<FileOption[]>([])
const userOptions = ref<UserOption[]>([])
const contentDialogVisible = ref(false)
const activeContent = ref('')

const editorVisible = ref(false)
const editorDraft = ref('')

const feedbackPreview = computed(() => briefContent(form.feedbackContent, 18))

const statusText = (status: string | undefined): string => {
  switch (String(status || '').toUpperCase()) {
    case 'PENDING':
      return '待处理'
    case 'DONE':
      return '已处理'
    case 'REJECTED':
      return '已驳回'
    default:
      return status || '-'
  }
}

const statusTagType = (status: string | undefined): 'info' | 'success' | 'danger' | 'warning' => {
  switch (String(status || '').toUpperCase()) {
    case 'DONE':
      return 'success'
    case 'REJECTED':
      return 'danger'
    case 'PENDING':
      return 'warning'
    default:
      return 'info'
  }
}

const briefContent = (content: unknown, maxLen = 12): string => {
  const text = String(content ?? '').trim()
  if (!text) return '无内容'
  if (text.length <= maxLen) return text
  return `${text.slice(0, maxLen)}...`
}

const submitterName = (userId: number | undefined): string => {
  if (!userId) return '-'
  const user = userOptions.value.find((u) => u.id === userId)
  if (!user) return `用户#${userId}`
  return `${user.displayName} (${user.username})`
}

const openEditor = () => {
  editorDraft.value = form.feedbackContent
  editorVisible.value = true
}

const confirmEditor = () => {
  form.feedbackContent = editorDraft.value.trim()
  editorVisible.value = false
}

const openContent = (content: unknown) => {
  activeContent.value = String(content ?? '').trim()
  contentDialogVisible.value = true
}

const load = async () => {
  try {
    const resp = await workflowApi.feedbackList({
      pageNo: 1,
      pageSize: 50,
      status: status.value || undefined,
      mine: !canViewAll.value,
    })
    rows.value = resp.data.data.records || []
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载反馈失败'))
  }
}

const loadProjectOptions = async () => {
  try {
    const resp = await optionsApi.projects()
    projectOptions.value = Array.isArray(resp.data.data) ? (resp.data.data as IdNameOption[]) : []
    const firstProject = projectOptions.value.length > 0 ? projectOptions.value[0] : undefined
    if (!form.projectId && firstProject) {
      form.projectId = firstProject.id
      await loadFileOptions(form.projectId)
    }
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载项目选项失败'))
  }
}

const loadUserOptions = async () => {
  try {
    const resp = await optionsApi.users()
    userOptions.value = Array.isArray(resp.data.data) ? (resp.data.data as UserOption[]) : []
  } catch {
    userOptions.value = []
  }
}

const loadFileOptions = async (projectId?: number) => {
  if (!projectId) {
    fileOptions.value = []
    form.fileId = undefined
    return
  }
  try {
    const resp = await fileApi.search({
      pageNo: 1,
      pageSize: 100,
      projectId,
    })
    const records = resp.data.data.records || []
    fileOptions.value = records.map((item: any) => ({ id: item.id, fileName: item.fileName }))
    if (form.fileId && !fileOptions.value.some((x) => x.id === form.fileId)) {
      form.fileId = undefined
    }
  } catch {
    fileOptions.value = []
    form.fileId = undefined
  }
}

const onProjectChange = async (projectId: number) => {
  await loadFileOptions(projectId)
}

const create = async () => {
  if (!canCreate.value) {
    ElMessage.warning('当前账号无提交反馈权限')
    return
  }
  if (!form.projectId) {
    ElMessage.warning('请选择项目')
    return
  }
  if (!form.feedbackContent.trim()) {
    ElMessage.warning('请输入反馈内容')
    return
  }

  try {
    await workflowApi.createFeedback({
      projectId: form.projectId,
      fileId: form.fileId,
      feedbackContent: form.feedbackContent.trim(),
    })
    ElMessage.success('反馈已提交')
    form.feedbackContent = ''
    await load()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '提交失败'))
  }
}

const process = async (id: number, action: 'DONE' | 'REJECT') => {
  try {
    await workflowApi.feedbackProcess(id, {
      action,
      comment: action === 'DONE' ? '已完成处理' : '驳回反馈',
    })
    ElMessage.success('处理成功')
    await load()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '处理失败'))
  }
}

onMounted(async () => {
  await Promise.all([load(), loadProjectOptions(), loadUserOptions()])
})
</script>

<style scoped>
.content-link {
  max-width: 240px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  justify-content: flex-start;
}

.content-full {
  white-space: pre-wrap;
  line-height: 1.6;
  color: #303133;
  word-break: break-word;
}
</style>

