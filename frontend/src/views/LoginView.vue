<template>
  <div class="login-page">
    <div class="login-card">
      <h1>腾辉设计有限公司内部资料管理系统</h1>
      <el-form :model="form" label-position="top" @submit.prevent>
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item label="登录角色">
          <el-select
            v-model="form.selectedRole"
            :loading="roleLoading"
            filterable
            placeholder="请选择登录角色"
            style="width: 100%"
          >
            <el-option
              v-for="item in roleOptions"
              :key="item.roleCode"
              :label="item.roleName"
              :value="item.roleCode"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button
          :loading="loading"
          :disabled="roleLoading || roleOptions.length === 0"
          type="primary"
          style="width: 100%"
          @click="onLogin"
        >
          登录
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { authApi, type LoginRoleOption } from '../api/auth'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()

const loading = ref(false)
const roleLoading = ref(false)
const roleOptions = ref<LoginRoleOption[]>([])
const fallbackRoleOptions: LoginRoleOption[] = [
  { roleCode: 'SYS_ADMIN', roleName: '系统管理员' },
  { roleCode: 'DEPT_LEADER', roleName: '部门领导' },
  { roleCode: 'PROJECT_LEADER', roleName: '项目领导' },
  { roleCode: 'DESIGNER', roleName: '设计人员' },
  { roleCode: 'PROJECT_LIAISON', roleName: '项目对接人' },
]
const form = reactive({
  username: '',
  selectedRole: '',
  password: '',
})

const selectedRoleName = computed(() => {
  const selected = roleOptions.value.find((item) => item.roleCode === form.selectedRole)
  return selected?.roleName || ''
})

const useFallbackRoles = (msg: string) => {
  roleOptions.value = fallbackRoleOptions
  ElMessage.warning(msg)
}

const loadLoginRoles = async () => {
  roleLoading.value = true
  try {
    const resp = await authApi.loginRoles()
    const options = Array.isArray(resp.data?.data)
      ? (resp.data.data as LoginRoleOption[]).filter((item) => item?.roleCode && item?.roleName)
      : []
    if (options.length > 0) {
      roleOptions.value = options
    } else {
      useFallbackRoles('角色服务返回空数据，已使用本地角色列表')
    }
  } catch (e: any) {
    useFallbackRoles(e?.response?.data?.message || e?.message || '加载角色失败，已使用本地角色列表')
  } finally {
    roleLoading.value = false
  }
}

const onLogin = async () => {
  if (roleOptions.value.length === 0) {
    ElMessage.warning('暂无可选角色，无法登录')
    return
  }
  if (!form.selectedRole) {
    ElMessage.warning('请选择登录角色')
    return
  }
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号密码')
    return
  }
  loading.value = true
  try {
    await auth.login(form.username.trim(), form.password, form.selectedRole, selectedRoleName.value)
    await router.replace('/dashboard')
    ElMessage.success('登录成功')
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || e?.message || '登录失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadLoginRoles)
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #0f172a, #1d4ed8);
}

.login-card {
  width: 380px;
  max-width: calc(100vw - 24px);
  background: rgba(255, 255, 255, 0.98);
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.25);
}

h1 {
  margin: 0 0 20px;
  font-size: 24px;
}

</style>
