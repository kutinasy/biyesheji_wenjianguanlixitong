<template>
  <div>
    <h2 class="page-title">个人中心</h2>

    <div class="page-card">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="用户ID">{{ auth.user?.userId || '-' }}</el-descriptions-item>
        <el-descriptions-item label="用户名">{{ auth.user?.username || '-' }}</el-descriptions-item>
        <el-descriptions-item label="显示名">{{ auth.user?.displayName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="部门">{{ auth.user?.departmentName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="账号状态">
          <el-tag :type="statusTagType(auth.user?.accountStatus)" size="small">
            {{ accountStatusText(auth.user?.accountStatus) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="角色">{{ roleText }}</el-descriptions-item>
        <el-descriptions-item label="最近登录">{{ auth.user?.lastLoginAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ auth.user?.createdAt || '-' }}</el-descriptions-item>
      </el-descriptions>
    </div>

    <div class="page-card">
      <el-row :gutter="16">
        <el-col :xs="24" :md="12">
          <h3 style="margin: 0 0 12px">个人资料</h3>
          <el-form label-width="90px">
            <el-form-item label="显示名">
              <el-input v-model="profileForm.displayName" />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="profileForm.email" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="profileForm.phone" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-col>

        <el-col :xs="24" :md="12">
          <h3 style="margin: 0 0 12px">修改密码</h3>
          <el-form label-width="90px">
            <el-form-item label="旧密码">
              <el-input v-model="passwordForm.oldPassword" show-password type="password" />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="passwordForm.newPassword" show-password type="password" />
            </el-form-item>
            <el-form-item label="确认密码">
              <el-input v-model="passwordForm.confirmPassword" show-password type="password" />
            </el-form-item>
            <el-form-item>
              <el-button type="warning" :loading="savingPassword" @click="savePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-col>
      </el-row>
    </div>

    <div class="page-card">
      <h3 style="margin: 0 0 12px">权限列表</h3>
      <el-tag
        v-for="p in auth.user?.permissions || []"
        :key="p"
        size="small"
        style="margin: 0 8px 8px 0"
      >
        {{ permissionLabel(p) }}
      </el-tag>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import { authApi } from '../api/auth'
import { accountStatusText, statusTagType } from '../utils/status'
import { resolveErrorMessage } from '../utils/error'

const auth = useAuthStore()
const savingProfile = ref(false)
const savingPassword = ref(false)

const roleNameMap: Record<string, string> = {
  SYS_ADMIN: '系统管理员',
  DEPT_LEADER: '部门领导',
  PROJECT_LEADER: '项目领导',
  DESIGNER: '设计人员',
  PROJECT_LIAISON: '项目对接人',
}

const permissionNameMap: Record<string, string> = {
  'auth:refresh': '刷新令牌',
  'file:upload': '上传资料',
  'file:batch_upload': '批量上传资料',
  'file:search': '检索资料',
  'file:preview': '预览资料',
  'file:download': '下载资料',
  'file:version:view': '查看版本',
  'file:version:update': '更新版本',
  'file:lock': '锁定资料',
  'file:mark': '置顶/标记资料',
  'approval:view': '查看审批任务',
  'approval:review': '审批任务',
  'share:apply': '发起共享申请',
  'share:review': '审批共享申请',
  'collab:create': '发起协同请求',
  'collab:view': '查看协同请求',
  'feedback:create': '提交客户反馈',
  'feedback:view': '查看客户反馈',
  'report:department': '部门报表',
  'report:project': '项目报表',
  'report:security': '安全报表',
  'admin:user:manage': '用户管理',
  'admin:role:manage': '角色管理',
  'admin:dict:manage': '字典管理',
  'admin:backup:execute': '备份恢复',
  'audit:operation:view': '查看操作日志',
  'audit:download:view': '查看下载日志',
  'audit:login:view': '查看登录日志',
}

const profileForm = reactive({
  displayName: '',
  email: '',
  phone: '',
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const roleText = computed(() => {
  if (auth.currentRoleName || auth.currentRoleCode) {
    return auth.currentRoleName || auth.currentRoleCode
  }
  const roleNames = auth.user?.roleNames || []
  if (roleNames.length > 0) return roleNames.join('、')
  const roleCodes = auth.user?.roles || []
  if (roleCodes.length === 0) return '-'
  return roleCodes.map((code) => roleNameMap[code] || code).join('、')
})

const permissionLabel = (code: string) => {
  return permissionNameMap[code] || code
}

const syncProfileForm = () => {
  profileForm.displayName = auth.user?.displayName || ''
  profileForm.email = auth.user?.email || ''
  profileForm.phone = auth.user?.phone || ''
}

const loadProfile = async () => {
  try {
    await auth.loadMe()
    syncProfileForm()
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '加载个人信息失败'))
  }
}

const saveProfile = async () => {
  if (!profileForm.displayName.trim()) {
    ElMessage.warning('显示名不能为空')
    return
  }
  savingProfile.value = true
  try {
    const resp = await authApi.updateProfile({
      displayName: profileForm.displayName.trim(),
      email: profileForm.email.trim() || null,
      phone: profileForm.phone.trim() || null,
    })
    auth.user = resp.data.data
    syncProfileForm()
    ElMessage.success('个人资料已更新')
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '保存资料失败'))
  } finally {
    savingProfile.value = false
  }
}

const savePassword = async () => {
  if (!passwordForm.oldPassword || !passwordForm.newPassword || !passwordForm.confirmPassword) {
    ElMessage.warning('请完整填写密码信息')
    return
  }
  if (passwordForm.newPassword.length < 6) {
    ElMessage.warning('新密码长度不能少于 6 位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  savingPassword.value = true
  try {
    await authApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword,
    })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    ElMessage.success('密码修改成功')
  } catch (e) {
    ElMessage.error(await resolveErrorMessage(e, '修改密码失败'))
  } finally {
    savingPassword.value = false
  }
}

onMounted(loadProfile)
</script>
