<template>
  <AuthShell>
    <div class="auth-head">
      <h1 class="auth-title">创建账号</h1>
      <p class="auth-subtitle">注册 DevOS，开始沉淀你的个人开发资产</p>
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
      <el-form-item label="用户名" prop="username">
        <el-input
          v-model="form.username"
          placeholder="4-20 位字母、数字或下划线"
          size="large"
          autocomplete="username"
          :prefix-icon="User"
          clearable
          @input="formError = ''"
        />
      </el-form-item>
      <el-form-item label="邮箱" prop="email">
        <el-input
          v-model="form.email"
          placeholder="用于登录与账号识别"
          size="large"
          autocomplete="email"
          :prefix-icon="Message"
          clearable
          @input="formError = ''"
        />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          placeholder="6-32 位密码"
          size="large"
          autocomplete="new-password"
          :prefix-icon="Lock"
          show-password
          @input="formError = ''"
        />
      </el-form-item>
      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input
          v-model="form.confirmPassword"
          type="password"
          placeholder="请再次输入密码"
          size="large"
          autocomplete="new-password"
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
        注册
      </el-button>
    </el-form>

    <div class="auth-switch">
      已有账号？<router-link :to="{ path: '/login' }">返回登录</router-link>
    </div>
  </AuthShell>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, Message, User } from '@element-plus/icons-vue'
import AuthShell from '@/components/AuthShell.vue'
import { getErrorMessage } from '@/api/request'
import { useUserStore } from '@/stores/user'

interface RegisterForm {
  username: string
  email: string
  password: string
  confirmPassword: string
}

const router = useRouter()
const userStore = useUserStore()

const formRef = ref<FormInstance>()
const form = reactive<RegisterForm>({
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})
const formError = ref('')
const submitting = ref(false)

const rules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!value) return callback()
        if (!/^[A-Za-z0-9_]{4,20}$/.test(value)) {
          return callback(new Error('用户名需为 4-20 位字母、数字或下划线'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!value) return callback()
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) {
          return callback(new Error('请输入正确的邮箱地址'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!value) return callback()
        if (value.length < 6 || value.length > 32) {
          return callback(new Error('密码长度需为 6-32 位'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!value) return callback()
        if (value !== form.password) {
          return callback(new Error('两次输入的密码不一致'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

async function handleSubmit(): Promise<void> {
  const formEl = formRef.value
  if (!formEl || submitting.value) return

  const valid = await formEl.validate().catch(() => false)
  if (!valid) return

  formError.value = ''
  submitting.value = true
  try {
    await userStore.register({
      username: form.username.trim(),
      email: form.email.trim(),
      password: form.password
    })
    ElMessage.success('注册成功，请登录')
    // 注册成功跳回登录页并带入账号预填
    await router.push({ path: '/login', query: { account: form.username.trim() } })
  } catch (error) {
    // 40001 等校验错误要把后端 message 展示出来
    formError.value = getErrorMessage(error, '注册失败，请检查填写内容')
  } finally {
    submitting.value = false
  }
}
</script>
