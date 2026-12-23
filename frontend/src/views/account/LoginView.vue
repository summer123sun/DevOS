<template>
  <AuthShell>
    <div class="auth-head">
      <h1 class="auth-title">欢迎回来</h1>
      <p class="auth-subtitle">登录 DevOS，继续你的开发工作空间</p>
    </div>

    <el-alert
      v-if="formError"
      class="auth-alert"
      :title="formError"
      type="error"
      :closable="false"
      show-icon
    />

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
      <el-form-item label="账号" prop="account">
        <el-input
          v-model="form.account"
          placeholder="用户名或邮箱"
          size="large"
          autocomplete="username"
          :prefix-icon="User"
          clearable
          @input="formError = ''"
        />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          placeholder="请输入密码"
          size="large"
          autocomplete="current-password"
          :prefix-icon="Lock"
          show-password
          @keyup.enter="handleSubmit"
          @input="formError = ''"
        />
      </el-form-item>
      <el-button
        type="primary"
        class="auth-submit"
        size="large"
        :loading="submitting"
        :disabled="submitting"
        @click="handleSubmit"
      >
        登录
      </el-button>
    </el-form>

    <div class="auth-switch">
      还没有账号？<router-link :to="{ path: '/register' }">立即注册</router-link>
    </div>
  </AuthShell>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import AuthShell from '@/components/AuthShell.vue'
import { getErrorMessage } from '@/api/request'
import { useUserStore } from '@/stores/user'
import { resolveRedirectPath } from '@/utils/redirect'

interface LoginForm {
  account: string
  password: string
}

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const form = reactive<LoginForm>({
  // 注册成功跳回登录页时会通过 query.account 预填账号
  account: typeof route.query.account === 'string' ? route.query.account : '',
  password: ''
})
const formError = ref('')
const submitting = ref(false)

const rules: FormRules = {
  account: [{ required: true, message: '请输入用户名或邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleSubmit(): Promise<void> {
  const formEl = formRef.value
  if (!formEl || submitting.value) return

  const valid = await formEl.validate().catch(() => false)
  if (!valid) return

  formError.value = ''
  submitting.value = true
  try {
    await userStore.login({ account: form.account.trim(), password: form.password })
    ElMessage.success('登录成功')
    await router.replace(resolveRedirectPath(route.query.redirect))
  } catch (error) {
    formError.value = getErrorMessage(error, '登录失败，请检查账号和密码')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.login-tip {
  margin-top: 14px;
  font-size: 12px;
  text-align: center;
  color: var(--devos-color-text-muted);
}
</style>
