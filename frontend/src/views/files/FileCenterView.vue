<template>
  <div>
    <h2 class="page-title">资料中心</h2>

    <div class="page-card">
      <div class="section-head">
        <span class="section-title">检索条件</span>
      </div>
      <el-form class="responsive-form filter-form" :inline="true" :model="query">
        <el-form-item label="部门">
          <el-select v-model="query.departmentId" clearable filterable placeholder="全部部门" style="width: 180px">
            <el-option v-for="item in departmentOptions" :key="item.id" :label="`${item.id} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目">
          <el-select v-model="query.projectId" clearable filterable placeholder="全部项目" style="width: 180px">
            <el-option v-for="item in projectOptions" :key="item.id" :label="`${item.id} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.categoryId" clearable filterable placeholder="全部分类" style="width: 180px">
            <el-option v-for="item in categoryOptions" :key="item.id" :label="`${item.id} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="文件名">
          <el-input v-model="query.fileName" placeholder="支持模糊检索" clearable @keyup.enter="loadFiles" />
        </el-form-item>
        <el-form-item label="标签">
          <el-select
            v-model="query.tags"
            filterable
            clearable
            allow-create
            default-first-option
            placeholder="标签"
            style="width: 180px"
            @change="onQueryTagChange"
          >
            <el-option v-for="tag in tagOptions" :key="tag" :label="tag" :value="tag" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.fileStatus" clearable placeholder="全部状态" style="width: 130px">
            <el-option label="正常" value="ACTIVE" />
            <el-option label="已锁定" value="LOCKED" />
          </el-select>
        </el-form-item>
        <el-form-item label="置顶">
          <el-select v-model="query.topFlag" clearable placeholder="全部" style="width: 110px">
            <el-option label="仅置顶" :value="1" />
            <el-option label="未置顶" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="标记">
          <el-select v-model="query.markFlag" clearable placeholder="全部" style="width: 110px">
            <el-option label="仅标记" :value="1" />
            <el-option label="未标记" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="query.dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
          />
        </el-form-item>
        <el-form-item class="actions-row">
          <el-button type="primary" @click="loadFiles">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button type="success" plain @click="exportCsv">导出当前页</el-button>
          <el-button
            v-if="canDownload"
            type="warning"
            plain
            :disabled="selectedRows.length === 0"
            @click="batchDownloadSelected"
          >
            批量下载已选({{ selectedRows.length }})
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card" v-if="canUpload">
      <div class="section-head">
        <span class="section-title">上传资料</span>
      </div>
      <el-form class="responsive-form upload-form" :inline="true">
        <el-form-item label="项目">
          <el-select v-model="uploadMeta.projectId" filterable placeholder="请选择项目" style="width: 180px">
            <el-option v-for="item in projectOptions" :key="item.id" :label="`${item.id} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="uploadMeta.categoryId" filterable placeholder="请选择分类" style="width: 180px">
            <el-option v-for="item in categoryOptions" :key="item.id" :label="`${item.id} - ${item.name}`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-select
            v-model="uploadTags"
            multiple
            filterable
            allow-create
            default-first-option
            clearable
            collapse-tags
            collapse-tags-tooltip
            placeholder="标签"
            style="width: 280px"
            @change="onUploadTagsChange"
          >
            <el-option v-for="tag in tagOptions" :key="tag" :label="tag" :value="tag" />
          </el-select>
        </el-form-item>
        <el-form-item><input class="file-input" type="file" @change="onSingleFileChange" /></el-form-item>
        <el-form-item>
          <el-button type="success" :disabled="!singleFile" @click="submitUpload">上传</el-button>
        </el-form-item>
        <el-form-item><input class="file-input" type="file" multiple @change="onBatchFileChange" /></el-form-item>
        <el-form-item>
          <el-button type="warning" :disabled="batchFiles.length === 0" @click="submitBatchUpload">批量上传</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="page-card">
      <div class="table-scroll">
      <el-table
        class="file-table-centered"
        :data="tableData"
        stripe
        row-key="id"
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="52" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="fileName" label="文件名" min-width="220" />
        <el-table-column prop="tags" label="标签" min-width="160" />
        <el-table-column
          label="置顶"
          width="96"
          align="center"
          header-align="center"
          class-name="flag-col"
          label-class-name="flag-col-header"
        >
          <template #default="scope">
            <el-tag v-if="scope.row.topFlag === 1" class="flag-chip" type="warning" size="small">是</el-tag>
            <span v-else class="flag-placeholder">-</span>
          </template>
        </el-table-column>
        <el-table-column
          label="标记"
          width="96"
          align="center"
          header-align="center"
          class-name="flag-col"
          label-class-name="flag-col-header"
        >
          <template #default="scope">
            <el-tag v-if="scope.row.markFlag === 1" class="flag-chip" type="success" size="small">是</el-tag>
            <span v-else class="flag-placeholder">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="projectId" label="项目" width="90" />
        <el-table-column prop="categoryId" label="分类" width="90" />
        <el-table-column label="大小" width="120">
          <template #default="scope">
            {{ formatBytes(Number(scope.row.fileSize || 0)) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.fileStatus)" size="small">
              {{ fileStatusText(scope.row.fileStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="实体" width="90">
          <template #default="scope">
            <el-tag v-if="hasPhysicalFile(scope.row)" type="success" size="small">正常</el-tag>
            <el-tag v-else type="danger" size="small">缺失</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180" />
        <el-table-column
          label="操作"
          min-width="760"
          align="center"
          header-align="center"
          class-name="action-col"
          label-class-name="action-col-header"
        >
          <template #default="scope">
            <div class="row-actions">
              <el-button link type="primary" @click="copyFileId(scope.row.id)">复制ID</el-button>
              <el-button v-if="canPreview && hasPhysicalFile(scope.row)" link type="primary" @click="openPreview(scope.row)">预览</el-button>
              <span v-else class="action-placeholder" />

              <el-button v-if="canDownload && hasPhysicalFile(scope.row)" link type="primary" @click="openDownload(scope.row)">下载</el-button>
              <span v-else class="action-placeholder" />

              <el-button v-if="canVersionView && hasPhysicalFile(scope.row)" link type="primary" @click="showVersions(scope.row)">版本</el-button>
              <span v-else class="action-placeholder" />

              <el-button v-if="canVersionUpdate" link type="warning" @click="selectVersionFile(scope.row)">更新版本</el-button>
              <span v-else class="action-placeholder" />

              <el-button
                v-if="canFileMark"
                link
                :type="scope.row.topFlag === 1 ? 'info' : 'warning'"
                @click="setTop(scope.row, scope.row.topFlag !== 1)"
              >
                {{ scope.row.topFlag === 1 ? '取消置顶' : '置顶' }}
              </el-button>
              <span v-else class="action-placeholder" />

              <el-button
                v-if="canFileMark"
                link
                :type="scope.row.markFlag === 1 ? 'info' : 'success'"
                @click="setMark(scope.row, scope.row.markFlag !== 1)"
              >
                {{ scope.row.markFlag === 1 ? '取消标记' : '标记' }}
              </el-button>
              <span v-else class="action-placeholder" />

              <el-button
                v-if="canFileManage"
                link
                :type="scope.row.fileStatus === 'LOCKED' ? 'success' : 'warning'"
                @click="scope.row.fileStatus === 'LOCKED' ? unlockFile(scope.row) : lockFile(scope.row)"
              >
                {{ scope.row.fileStatus === 'LOCKED' ? '解锁' : '锁定' }}
              </el-button>
              <el-button
                v-else-if="canFileOperateRequest"
                link
                :type="scope.row.fileStatus === 'LOCKED' ? 'success' : 'warning'"
                @click="scope.row.fileStatus === 'LOCKED' ? requestUnlockFile(scope.row) : requestLockFile(scope.row)"
              >
                {{ scope.row.fileStatus === 'LOCKED' ? '申请解锁' : '申请锁定' }}
              </el-button>
              <span v-else class="action-placeholder" />

              <el-button
                v-if="canFileManage && scope.row.fileStatus !== 'DELETED'"
                link
                type="danger"
                @click="deleteFile(scope.row)"
              >
                删除
              </el-button>
              <el-button
                v-else-if="!canFileManage && canFileOperateRequest && scope.row.fileStatus !== 'DELETED'"
                link
                type="danger"
                @click="requestDeleteFile(scope.row)"
              >
                申请删除
              </el-button>
              <span v-else class="action-placeholder" />
            </div>
          </template>
        </el-table-column>
      </el-table>
      </div>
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

    <el-dialog v-model="previewVisible" width="85%" title="文件预览" @closed="onPreviewClosed">
      <template v-if="previewType === 'image'">
        <div class="preview-toolbar">
          <el-button size="small" @click="zoomOutImage">缩小</el-button>
          <el-button size="small" @click="resetImageZoom">重置</el-button>
          <el-button size="small" @click="zoomInImage">放大</el-button>
          <span class="preview-zoom-text">当前缩放：{{ Math.round(imageZoom * 100) }}%</span>
        </div>
        <div ref="previewScrollRef" class="preview-scroll-wrap">
          <div class="preview-image-inner">
            <img
              :src="previewUrl"
              class="preview-image"
              :style="{ width: `${imageZoom * 100}%` }"
              alt="预览图片"
              @load="onImageLoaded"
            />
          </div>
        </div>
      </template>
      <PdfPreview v-else-if="previewType === 'pdf'" :src="previewUrl" />
      <p v-else>当前文件类型暂不支持在线预览，请直接下载查看。</p>
    </el-dialog>

    <el-dialog v-model="versionsVisible" width="60%" title="历史版本">
      <el-table :data="versionsData" stripe>
        <el-table-column prop="versionNo" label="版本号" width="100" />
        <el-table-column prop="originalFileName" label="文件名" />
        <el-table-column label="大小" width="130">
          <template #default="scope">
            {{ formatBytes(Number(scope.row.fileSize || 0)) }}
          </template>
        </el-table-column>
        <el-table-column prop="createdBy" label="上传人ID" width="120" />
        <el-table-column prop="createdAt" label="时间" width="180" />
        <el-table-column label="操作" width="140">
          <template #default="scope">
            <el-button link type="primary" @click="downloadVersion(scope.row)">下载此版本</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import PdfPreview from '../../components/PdfPreview.vue'
import { fileApi } from '../../api/files'
import { optionsApi, type IdNameOption } from '../../api/options'
import { useAuthStore } from '../../stores/auth'
import { resolveErrorMessage } from '../../utils/error'
import { fileStatusText, statusTagType } from '../../utils/status'

const QUERY_CACHE_KEY = 'dms:file-center:query'

interface FileRow {
  id: number
  fileName: string
  tags?: string
  topFlag?: number
  markFlag?: number
  projectId?: number
  categoryId?: number
  fileSize?: number
  fileStatus?: string
  physicalExists?: number
  createdAt?: string
}

interface VersionRow {
  versionNo: number
  originalFileName?: string
  fileSize?: number
  createdBy?: number
  createdAt?: string
}

const route = useRoute()
const auth = useAuthStore()
const canUpload = computed(() => auth.hasPermission('file:upload'))
const canPreview = computed(() => auth.hasPermission('file:preview'))
const canDownload = computed(() => auth.hasPermission('file:download'))
const canVersionView = computed(() => auth.hasPermission('file:version:view'))
const canVersionUpdate = computed(() => auth.hasPermission('file:version:update'))
const canFileMark = computed(() => auth.hasPermission('file:mark'))
const canFileManage = computed(() => auth.hasPermission('file:lock'))
const canFileOperateRequest = computed(
  () =>
    auth.hasPermission('file:upload') ||
    auth.hasPermission('file:version:update') ||
    auth.hasPermission('approval:view') ||
    auth.hasPermission('admin:user:manage'),
)

const query = reactive({
  departmentId: undefined as number | undefined,
  projectId: undefined as number | undefined,
  categoryId: undefined as number | undefined,
  fileName: '',
  tags: '',
  fileStatus: '',
  topFlag: undefined as number | undefined,
  markFlag: undefined as number | undefined,
  dateRange: [] as string[],
})

const pagination = reactive({
  pageNo: 1,
  pageSize: 20,
  total: 0,
})

const tableData = ref<FileRow[]>([])
const selectedRows = ref<FileRow[]>([])
const versionsData = ref<VersionRow[]>([])
const previewVisible = ref(false)
const previewUrl = ref('')
const previewType = ref<'image' | 'pdf' | 'unsupported'>('unsupported')
const imageZoom = ref(1)
const previewScrollRef = ref<HTMLElement | null>(null)
const versionsVisible = ref(false)
const previewObjectUrl = ref('')
const currentVersionFileId = ref<number | null>(null)
const tagOptions = ref<string[]>([])
const departmentOptions = ref<IdNameOption[]>([])
const projectOptions = ref<IdNameOption[]>([])
const categoryOptions = ref<IdNameOption[]>([])

const uploadMeta = reactive({
  projectId: undefined as number | undefined,
  categoryId: undefined as number | undefined,
  tags: '',
})
const uploadTags = ref<string[]>([])

const singleFile = ref<File | null>(null)
const batchFiles = ref<File[]>([])

const formatBytes = (size: number): string => {
  if (!Number.isFinite(size) || size <= 0) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB']
  let value = size
  let idx = 0
  while (value >= 1024 && idx < units.length - 1) {
    value /= 1024
    idx++
  }
  return `${value.toFixed(value >= 10 || idx === 0 ? 0 : 1)} ${units[idx]}`
}

const hasPhysicalFile = (row: FileRow): boolean => row.physicalExists !== 0

const addTagOption = (tag: string) => {
  const normalized = tag.trim()
  if (!normalized) return
  if (!tagOptions.value.includes(normalized)) {
    tagOptions.value = [...tagOptions.value, normalized].sort((a, b) => a.localeCompare(b, 'zh-CN'))
  }
}

const syncUploadTags = () => {
  uploadMeta.tags = uploadTags.value.map((tag) => tag.trim()).filter(Boolean).join(',')
}

const applyRouteDepartmentFilter = () => {
  const raw = route.query.departmentId
  const str = Array.isArray(raw) ? raw[0] : raw
  const id = str ? Number(str) : NaN
  if (Number.isFinite(id) && id > 0) {
    query.departmentId = id
    pagination.pageNo = 1
  }
}

const applyRouteProjectFilter = () => {
  const raw = route.query.projectId
  const str = Array.isArray(raw) ? raw[0] : raw
  const id = str ? Number(str) : NaN
  if (Number.isFinite(id) && id > 0) {
    query.projectId = id
    pagination.pageNo = 1
  }
}

watch(uploadTags, syncUploadTags, { deep: true })

watch(
  () => [route.query.departmentId, route.query.projectId],
  async () => {
    applyRouteDepartmentFilter()
    applyRouteProjectFilter()
    pagination.pageNo = 1
    await loadFiles()
  },
)

watch(
  () => ({
    departmentId: query.departmentId,
    projectId: query.projectId,
    categoryId: query.categoryId,
    fileName: query.fileName,
    tags: query.tags,
    fileStatus: query.fileStatus,
    topFlag: query.topFlag,
    markFlag: query.markFlag,
    dateRange: query.dateRange,
  }),
  (state) => localStorage.setItem(QUERY_CACHE_KEY, JSON.stringify(state)),
  { deep: true },
)

const restoreQuery = () => {
  const raw = localStorage.getItem(QUERY_CACHE_KEY)
  if (!raw) return
  try {
    const parsed = JSON.parse(raw) as {
      departmentId?: number
      projectId?: number
      categoryId?: number
      fileName?: string
      tags?: string
      fileStatus?: string
      topFlag?: number
      markFlag?: number
      dateRange?: string[]
    }
    query.departmentId = parsed.departmentId
    query.projectId = parsed.projectId
    query.categoryId = parsed.categoryId
    query.fileName = parsed.fileName ?? ''
    query.tags = parsed.tags ?? ''
    query.fileStatus = parsed.fileStatus ?? ''
    query.topFlag = parsed.topFlag
    query.markFlag = parsed.markFlag
    query.dateRange = Array.isArray(parsed.dateRange) ? parsed.dateRange : []
  } catch {
    localStorage.removeItem(QUERY_CACHE_KEY)
  }
}

const loadOptions = async () => {
  try {
    const [departmentsResp, projectsResp, categoriesResp] = await Promise.all([
      optionsApi.departments(),
      optionsApi.projects(),
      optionsApi.categories(),
    ])
    departmentOptions.value = Array.isArray(departmentsResp.data.data) ? (departmentsResp.data.data as IdNameOption[]) : []
    projectOptions.value = Array.isArray(projectsResp.data.data) ? (projectsResp.data.data as IdNameOption[]) : []
    categoryOptions.value = Array.isArray(categoriesResp.data.data) ? (categoriesResp.data.data as IdNameOption[]) : []
    const firstProject = projectOptions.value[0]
    const firstCategory = categoryOptions.value[0]
    if (!uploadMeta.projectId && firstProject) {
      uploadMeta.projectId = firstProject.id
    }
    if (!uploadMeta.categoryId && firstCategory) {
      uploadMeta.categoryId = firstCategory.id
    }
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载下拉选项失败'))
  }
}

const loadTagOptions = async () => {
  try {
    const resp = await fileApi.tags()
    const serverTags = Array.isArray(resp.data.data) ? (resp.data.data as string[]) : []
    const merged = new Set<string>()
    for (const tag of serverTags) {
      const normalized = tag.trim()
      if (normalized) merged.add(normalized)
    }
    for (const tag of uploadTags.value) {
      const normalized = tag.trim()
      if (normalized) merged.add(normalized)
    }
    tagOptions.value = [...merged].sort((a, b) => a.localeCompare(b, 'zh-CN'))
    syncUploadTags()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载标签失败'))
  }
}

const loadFiles = async () => {
  try {
    const startDate = query.dateRange.length === 2 ? query.dateRange[0] : undefined
    const endDate = query.dateRange.length === 2 ? query.dateRange[1] : undefined
    const resp = await fileApi.search({
      pageNo: pagination.pageNo,
      pageSize: pagination.pageSize,
      departmentId: query.departmentId,
      projectId: query.projectId,
      categoryId: query.categoryId,
      fileName: query.fileName || undefined,
      tags: query.tags || undefined,
      fileStatus: query.fileStatus || undefined,
      topFlag: query.topFlag,
      markFlag: query.markFlag,
      startDate,
      endDate,
    })
    const page = resp.data?.data ?? {}
    tableData.value = Array.isArray(page.records) ? (page.records as FileRow[]) : []
    selectedRows.value = []
    pagination.total = Number(page.total || 0)
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '检索失败'))
  }
}

const resetQuery = () => {
  query.departmentId = undefined
  query.projectId = undefined
  query.categoryId = undefined
  query.fileName = ''
  query.tags = ''
  query.fileStatus = ''
  query.topFlag = undefined
  query.markFlag = undefined
  query.dateRange = []
  pagination.pageNo = 1
  localStorage.removeItem(QUERY_CACHE_KEY)
  loadFiles()
}

const exportCsv = () => {
  if (tableData.value.length === 0) {
    ElMessage.warning('当前页没有可导出数据')
    return
  }
  const headers = ['ID', '文件名', '标签', '置顶', '标记', '项目ID', '分类ID', '大小(bytes)', '状态', '创建时间']
  const escapeCsv = (value: unknown): string => `"${String(value ?? '').replace(/"/g, '""')}"`
  const rows = tableData.value.map((item) =>
    [
      item.id,
      item.fileName,
      item.tags,
      item.topFlag === 1 ? '是' : '否',
      item.markFlag === 1 ? '是' : '否',
      item.projectId,
      item.categoryId,
      item.fileSize,
      fileStatusText(item.fileStatus),
      item.createdAt,
    ]
      .map(escapeCsv)
      .join(','),
  )
  const csv = [headers.map(escapeCsv).join(','), ...rows].join('\n')
  const blob = new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `files_page_${pagination.pageNo}.csv`
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
  ElMessage.success('导出成功')
}

const changePage = (page: number) => {
  pagination.pageNo = page
  loadFiles()
}

const onSelectionChange = (rows: FileRow[]) => {
  selectedRows.value = rows
}

const onSingleFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  singleFile.value = target.files?.[0] ?? null
}

const onBatchFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  batchFiles.value = target.files ? Array.from(target.files) : []
}

const onQueryTagChange = (value: string) => {
  addTagOption(String(value || ''))
}

const onUploadTagsChange = (values: string[]) => {
  values.forEach((tag) => addTagOption(tag))
  syncUploadTags()
}

const submitUpload = async () => {
  if (!singleFile.value) {
    ElMessage.warning('请选择文件')
    return
  }
  if (!uploadMeta.projectId || !uploadMeta.categoryId) {
    ElMessage.warning('请选择项目和分类')
    return
  }
  syncUploadTags()
  const fd = new FormData()
  fd.append('file', singleFile.value)
  fd.append('projectId', String(uploadMeta.projectId))
  fd.append('categoryId', String(uploadMeta.categoryId))
  fd.append('tags', uploadMeta.tags)
  try {
    await fileApi.upload(fd)
    ElMessage.success('上传成功')
    singleFile.value = null
    await Promise.all([loadFiles(), loadTagOptions()])
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '上传失败'))
  }
}

const submitBatchUpload = async () => {
  if (batchFiles.value.length === 0) {
    ElMessage.warning('请选择文件')
    return
  }
  if (!uploadMeta.projectId || !uploadMeta.categoryId) {
    ElMessage.warning('请选择项目和分类')
    return
  }
  syncUploadTags()
  const fd = new FormData()
  for (const file of batchFiles.value) {
    fd.append('files', file)
  }
  fd.append('projectId', String(uploadMeta.projectId))
  fd.append('categoryId', String(uploadMeta.categoryId))
  fd.append('tags', uploadMeta.tags)
  try {
    await fileApi.batchUpload(fd)
    ElMessage.success('批量上传成功')
    batchFiles.value = []
    await Promise.all([loadFiles(), loadTagOptions()])
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '批量上传失败'))
  }
}

const revokePreviewObjectUrl = () => {
  if (previewObjectUrl.value) {
    URL.revokeObjectURL(previewObjectUrl.value)
    previewObjectUrl.value = ''
  }
}

const onPreviewClosed = () => {
  revokePreviewObjectUrl()
  previewUrl.value = ''
  imageZoom.value = 1
}

const centerPreviewHorizontally = async () => {
  await nextTick()
  const container = previewScrollRef.value
  if (!container) return
  const offset = Math.max(0, (container.scrollWidth - container.clientWidth) / 2)
  container.scrollLeft = offset
}

const onImageLoaded = async () => {
  await centerPreviewHorizontally()
}

const openPreview = async (row: FileRow) => {
  if (!canPreview.value) {
    ElMessage.warning('当前账号无文件预览权限')
    return
  }
  if (!hasPhysicalFile(row)) {
    ElMessage.warning('该记录仅有元数据，缺少实体文件，无法预览')
    return
  }
  revokePreviewObjectUrl()
  imageZoom.value = 1
  const lowerName = String(row.fileName || '').toLowerCase()
  if (lowerName.endsWith('.pdf')) {
    previewType.value = 'pdf'
  } else if (['.png', '.jpg', '.jpeg', '.gif', '.bmp', '.webp'].some((ext) => lowerName.endsWith(ext))) {
    previewType.value = 'image'
  } else {
    previewType.value = 'unsupported'
    previewVisible.value = true
    return
  }
  try {
    const resp = await fileApi.previewBlob(row.id)
    previewObjectUrl.value = URL.createObjectURL(resp.data)
    previewUrl.value = previewObjectUrl.value
    previewVisible.value = true
    if (previewType.value === 'image') {
      await centerPreviewHorizontally()
    }
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '文件预览失败'))
  }
}

const downloadOne = async (row: FileRow) => {
  const resp = await fileApi.downloadBlob(row.id)
  const blobUrl = URL.createObjectURL(resp.data)
  const a = document.createElement('a')
  a.href = blobUrl
  a.download = row.fileName || 'download.bin'
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(blobUrl)
}

const openDownload = async (row: FileRow) => {
  if (!canDownload.value) {
    ElMessage.warning('当前账号无文件下载权限')
    return
  }
  if (!hasPhysicalFile(row)) {
    ElMessage.warning('该记录仅有元数据，缺少实体文件，无法下载')
    return
  }
  try {
    await downloadOne(row)
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '文件下载失败'))
  }
}

const batchDownloadSelected = async () => {
  if (!canDownload.value) {
    ElMessage.warning('当前账号无文件下载权限')
    return
  }
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先选择要下载的资料')
    return
  }
  const availableRows = selectedRows.value.filter((row) => hasPhysicalFile(row))
  if (availableRows.length === 0) {
    ElMessage.warning('所选资料均缺少实体文件，无法下载')
    return
  }
  if (availableRows.length !== selectedRows.value.length) {
    ElMessage.warning('已自动跳过缺少实体文件的资料')
  }
  try {
    for (const row of availableRows) {
      await downloadOne(row)
    }
    ElMessage.success(`已触发下载 ${availableRows.length} 个文件`)
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '批量下载失败'))
  }
}

const showVersions = async (row: FileRow) => {
  if (!canVersionView.value) {
    ElMessage.warning('当前账号无历史版本权限')
    return
  }
  if (!hasPhysicalFile(row)) {
    ElMessage.warning('该记录仅有元数据，缺少实体文件，无法查看版本')
    return
  }
  currentVersionFileId.value = Number(row.id)
  try {
    const resp = await fileApi.versions(row.id)
    versionsData.value = Array.isArray(resp.data?.data) ? (resp.data.data as VersionRow[]) : []
    versionsVisible.value = true
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '获取版本失败'))
  }
}

const downloadVersion = async (versionRow: VersionRow) => {
  const fileId = currentVersionFileId.value
  if (!fileId) {
    ElMessage.warning('缺少文件ID，无法下载历史版本')
    return
  }
  try {
    const versionNo = Number(versionRow.versionNo)
    const resp = await fileApi.versionDownloadBlob(fileId, versionNo)
    const blobUrl = URL.createObjectURL(resp.data)
    const a = document.createElement('a')
    a.href = blobUrl
    a.download = versionRow.originalFileName || `version-${versionNo}`
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(blobUrl)
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '历史版本下载失败'))
  }
}

const selectVersionFile = (row: FileRow) => {
  const input = document.createElement('input')
  input.type = 'file'
  input.onchange = async () => {
    const file = input.files?.[0]
    if (!file) return
    const fd = new FormData()
    fd.append('file', file)
    try {
      await fileApi.updateVersion(row.id, fd)
      ElMessage.success('版本更新成功')
      await loadFiles()
    } catch (e) {
      ElMessage.error(await resolveErrorMessage(e, '版本更新失败'))
    }
  }
  input.click()
}

const lockFile = async (row: FileRow) => {
  try {
    await fileApi.lock(row.id)
    ElMessage.success('资料已锁定')
    await loadFiles()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '锁定失败'))
  }
}

const unlockFile = async (row: FileRow) => {
  try {
    await fileApi.unlock(row.id)
    ElMessage.success('资料已解锁')
    await loadFiles()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '解锁失败'))
  }
}

const deleteFile = async (row: FileRow) => {
  try {
    await ElMessageBox.confirm(
      `确认删除资料「${row.fileName || row.id}」吗？删除后将不再出现在资料中心列表中。`,
      '删除确认',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
    await fileApi.remove(row.id)
    ElMessage.success('资料已删除')
    await loadFiles()
  } catch (e) {
    const text = String(e || '')
    if (text.includes('cancel') || text.includes('close')) return
    ElMessage.error(await resolveErrorMessage(e, '删除失败'))
  }
}

const requestLockFile = async (row: FileRow) => {
  try {
    await fileApi.lockRequest(row.id)
    ElMessage.success('锁定申请已提交，请到审批中心跟进')
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '提交锁定申请失败'))
  }
}

const requestUnlockFile = async (row: FileRow) => {
  try {
    await fileApi.unlockRequest(row.id)
    ElMessage.success('解锁申请已提交，请到审批中心跟进')
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '提交解锁申请失败'))
  }
}

const requestDeleteFile = async (row: FileRow) => {
  try {
    await ElMessageBox.confirm(
      `确认提交删除申请「${row.fileName || row.id}」吗？审批通过后才会删除。`,
      '提交删除申请',
      {
        confirmButtonText: '确认提交',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
    await fileApi.deleteRequest(row.id)
    ElMessage.success('删除申请已提交，请到审批中心跟进')
  } catch (e) {
    const text = String(e || '')
    if (text.includes('cancel') || text.includes('close')) return
    ElMessage.error(await resolveErrorMessage(e, '提交删除申请失败'))
  }
}

const setTop = async (row: FileRow, enabled: boolean) => {
  try {
    await fileApi.setTop(row.id, enabled)
    ElMessage.success(enabled ? '已置顶' : '已取消置顶')
    await loadFiles()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, enabled ? '置顶失败' : '取消置顶失败'))
  }
}

const setMark = async (row: FileRow, enabled: boolean) => {
  try {
    await fileApi.setMark(row.id, enabled)
    ElMessage.success(enabled ? '已标记' : '已取消标记')
    await loadFiles()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, enabled ? '标记失败' : '取消标记失败'))
  }
}

const zoomInImage = () => {
  imageZoom.value = Math.min(3, Number((imageZoom.value * 1.2).toFixed(2)))
  centerPreviewHorizontally()
}

const zoomOutImage = () => {
  imageZoom.value = Math.max(0.2, Number((imageZoom.value / 1.2).toFixed(2)))
  centerPreviewHorizontally()
}

const resetImageZoom = () => {
  imageZoom.value = 1
  centerPreviewHorizontally()
}

const copyFileId = async (id: number) => {
  try {
    await navigator.clipboard.writeText(String(id))
    ElMessage.success(`已复制文件ID: ${id}`)
  } catch {
    const input = document.createElement('input')
    input.value = String(id)
    document.body.appendChild(input)
    input.select()
    document.execCommand('copy')
    input.remove()
    ElMessage.success(`已复制文件ID: ${id}`)
  }
}

onMounted(async () => {
  restoreQuery()
  applyRouteDepartmentFilter()
  applyRouteProjectFilter()
  syncUploadTags()
  await Promise.all([loadOptions(), loadFiles(), loadTagOptions()])
})

onBeforeUnmount(() => {
  revokePreviewObjectUrl()
})
</script>

<style scoped>
.responsive-form {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 10px 12px;
  align-items: end;
  margin-top: 10px;
}

:deep(.responsive-form.el-form--inline .el-form-item) {
  margin: 0;
}

.table-scroll {
  width: 100%;
  overflow-x: auto;
}

:deep(.table-scroll .el-table) {
  width: 100% !important;
  min-width: 1280px;
}

:deep(.file-table-centered .el-table__header th .cell),
:deep(.file-table-centered .el-table__body td .cell) {
  text-align: center !important;
}

:deep(.file-table-centered .el-table__header th.is-leaf),
:deep(.file-table-centered .el-table__body td) {
  text-align: center !important;
}

:deep(.responsive-form .el-form-item__content) {
  width: 100%;
}

:deep(.responsive-form .el-input),
:deep(.responsive-form .el-select),
:deep(.responsive-form .el-date-editor) {
  width: 100% !important;
}

:deep(.responsive-form .el-form-item__label) {
  white-space: nowrap;
}

:deep(.filter-form .actions-row) {
  grid-column: 1 / -1;
}

:deep(.filter-form .actions-row .el-form-item__content) {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.file-input {
  width: 100%;
}

.row-actions {
  display: grid;
  grid-template-columns: repeat(9, 72px);
  gap: 6px;
  align-items: center;
  justify-content: center;
  width: max-content;
  margin: 0 auto;
  line-height: 1.9;
}

.row-actions :deep(.el-button) {
  margin: 0 !important;
  min-width: 72px !important;
  width: 72px !important;
  display: inline-flex !important;
  align-items: center;
  justify-content: center !important;
  text-align: center !important;
  padding: 0 !important;
}

.row-actions :deep(.el-button > span) {
  width: 100%;
  text-align: center !important;
}

.action-placeholder {
  display: inline-flex;
  width: 72px;
  height: 24px;
}

.flag-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  text-align: center;
}

.flag-chip {
  width: 28px;
  justify-content: center;
}

:deep(.el-table .flag-col .cell),
:deep(.el-table .flag-col-header .cell) {
  display: flex;
  align-items: center;
  justify-content: center;
  text-align: center;
}

:deep(.el-table .action-col .cell),
:deep(.el-table .action-col-header .cell) {
  display: flex !important;
  align-items: center;
  justify-content: center !important;
  text-align: center !important;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
}

.action-muted {
  color: #909399;
  font-size: 12px;
}

.preview-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.preview-zoom-text {
  color: #606266;
  font-size: 12px;
}

.preview-scroll-wrap {
  max-height: 72vh;
  overflow: auto;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fafafa;
  padding: 8px;
  overscroll-behavior: contain;
}

.preview-image-inner {
  min-width: 100%;
  width: max-content;
  display: flex;
  justify-content: center;
}

.preview-image {
  display: block;
  max-width: none;
  height: auto;
}

@media (max-width: 1200px) {
  .responsive-form {
    grid-template-columns: repeat(2, minmax(200px, 1fr));
  }
}

@media (max-width: 760px) {
  .responsive-form {
    grid-template-columns: 1fr;
  }
}
</style>
