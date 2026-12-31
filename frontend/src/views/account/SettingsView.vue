<template>
  <div class="settings-page">
    <div class="page-head">
      <h2 class="page-title">设置</h2>
      <p class="page-desc">管理个人资料、登录密码与使用偏好</p>
    </div>

    <div class="page-card settings-card">
      <el-tabs v-model="activeTab" class="settings-tabs">
        <!-- 个人资料 -->
        <el-tab-pane label="个人资料" name="profile">
          <el-form
            ref="profileFormRef"
            v-loading="profileLoading"
            :model="profileForm"
            :rules="profileRules"
            label-width="92px"
            class="settings-form"
          >
            <el-form-item label="用户名">
              <el-input :model-value="userStore.profile?.username ?? ''" disabled />
            </el-form-item>
            <el-form-item label="邮箱">
              <el-input :model-value="userStore.profile?.email ?? ''" disabled />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input
                v-model="profileForm.nickname"
                placeholder="展示在顶栏的名称，留空则显示用户名"
                maxlength="30"
                show-word-limit
                clearable
              />
            </el-form-item>
            <el-form-item label="简介" prop="bio">
              <el-input
                v-model="profileForm.bio"
                type="textarea"
                :rows="3"
                placeholder="一句话介绍自己"
                maxlength="200"
                show-word-limit
              />
            </el-form-item>
            <el-form-item label="头像 URL" prop="avatarUrl">
              <el-input
                v-model="profileForm.avatarUrl"
                placeholder="https://example.com/avatar.png（可留空）"
                maxlength="255"
                clearable
              />
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                :loading="profileSaving"
                :disabled="profileSaving"
                @click="saveProfile"
              >
                保存资料
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 修改密码 -->
        <el-tab-pane label="修改密码" name="password">
          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
            label-width="92px"
            class="settings-form"
          >
            <el-form-item label="原密码" prop="oldPassword">
              <el-input
                v-model="passwordForm.oldPassword"
                type="password"
                placeholder="请输入当前密码"
                autocomplete="current-password"
                show-password
              />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="passwordForm.newPassword"
                type="password"
                placeholder="6-32 位新密码"
                autocomplete="new-password"
                show-password
              />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input
                v-model="passwordForm.confirmPassword"
                type="password"
                placeholder="请再次输入新密码"
                autocomplete="new-password"
                show-password
                @keyup.enter="savePassword"
              />
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                :loading="passwordSaving"
                :disabled="passwordSaving"
                @click="savePassword"
              >
                修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 偏好设置 -->
        <el-tab-pane label="偏好设置" name="preferences">
          <el-form v-loading="settingsLoading" :model="settingsForm" label-width="92px" class="settings-form">
            <el-form-item label="主题">
              <el-radio-group v-model="settingsForm.theme">
                <el-radio-button value="light">浅色</el-radio-button>
                <el-radio-button value="dark">深色</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="编辑器模式">
              <el-radio-group v-model="settingsForm.editorMode">
                <el-radio-button value="split">分屏</el-radio-button>
                <el-radio-button value="preview">预览</el-radio-button>
                <el-radio-button value="edit">编辑</el-radio-button>
              </el-radio-group>
              <div class="form-tip">影响后续知识、代码等编辑页面的默认展示方式</div>
            </el-form-item>
            <el-form-item label="每页条数">
              <el-select v-model="settingsForm.pageSize" class="settings-select">
                <el-option v-for="size in pageSizeOptions" :key="size" :label="`${size} 条 / 页`" :value="size" />
              </el-select>
            </el-form-item>
            <el-form-item label="AI 助手">
              <el-switch
                v-model="settingsForm.aiEnabled"
                :active-value="1"
                :inactive-value="0"
                active-text="开启"
                inactive-text="关闭"
              />
              <div class="form-tip">关闭后 AI 助手相关入口将不可用</div>
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                :loading="settingsSaving"
                :disabled="settingsSaving"
                @click="saveSettings"
              >
                保存偏好
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 使用指南 -->
        <el-tab-pane label="使用指南" name="guide">
          <div class="guide-panel">
            <p class="guide-panel-desc">
              界面内置的使用指南与仓库文档 <code>docs/user-guide.md</code> 同源，常驻顶栏「使用指南」入口可随时打开。
              首次登录会自动展示一次，之后可在此重新显示。
            </p>
            <div class="guide-panel-actions">
              <el-button type="primary" @click="openGuide">打开使用指南</el-button>
              <el-button @click="resetGuide">重新显示引导</el-button>
            </div>
            <p class="guide-panel-tip">
              已读章节：{{ readSectionNames || '暂无' }}
            </p>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { getSettingsApi, updatePasswordApi, updateProfileApi, updateSettingsApi } from '@/api/user'
import type { UserSettings } from '@/api/types'
import { useUserStore } from '@/stores/user'
import { useGuideStore } from '@/stores/guide'
import { GUIDE_SECTIONS } from '@/guide/guideContent'

const userStore = useUserStore()
const guideStore = useGuideStore()

const readSectionNames = computed(
  () => GUIDE_SECTIONS.filter((s) => guideStore.readSections.includes(s.id)).map((s) => s.title).join('、')
)

function openGuide(): void {
  guideStore.open()
}

function resetGuide(): void {
  guideStore.reset()
  ElMessage.success('引导标记已重置，下次进入工作台会重新展示')
}

const activeTab = ref<string>('profile')
const pageSizeOptions: UserSettings['pageSize'][] = [10, 20, 50]

/* ---------- 个人资料 ---------- */
interface ProfileForm {
  nickname: string
  bio: string
  avatarUrl: string
}

const profileFormRef = ref<FormInstance>()
const profileForm = reactive<ProfileForm>({ nickname: '', bio: '', avatarUrl: '' })
const profileLoading = ref(false)
const profileSaving = ref(false)

const profileRules: FormRules = {
  nickname: [{ max: 30, message: '昵称不超过 30 个字符', trigger: 'blur' }],
  bio: [{ max: 200, message: '简介不超过 200 个字符', trigger: 'blur' }],
  avatarUrl: [
    {
      validator: (_rule, value: string, callback) => {
        const url = (value ?? '').trim()
        if (!url) return callback()
        if (!/^https?:\/\/[^\s]+$/i.test(url)) {
          return callback(new Error('请输入以 http:// 或 https:// 开头的头像地址'))
        }
        if (url.length > 255) {
          return callback(new Error('头像地址不超过 255 个字符'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function fillProfileForm(profile: { nickname: string | null; bio: string | null; avatarUrl: string | null }): void {
  profileForm.nickname = profile.nickname ?? ''
  profileForm.bio = profile.bio ?? ''
  profileForm.avatarUrl = profile.avatarUrl ?? ''
}

async function loadProfile(): Promise<void> {
  profileLoading.value = true
  try {
    const profile = await userStore.fetchProfile({ silent: false })
    fillProfileForm(profile)
  } catch {
    // 拦截器已统一提示（40101 会跳转登录）
  } finally {
    profileLoading.value = false
  }
}

async function saveProfile(): Promise<void> {
  const formEl = profileFormRef.value
  if (!formEl || profileSaving.value) return

  const valid = await formEl.validate().catch(() => false)
  if (!valid) return

  profileSaving.value = true
  try {
    const updated = await updateProfileApi({
      nickname: profileForm.nickname.trim(),
      bio: profileForm.bio.trim(),
      avatarUrl: profileForm.avatarUrl.trim()
    })
    userStore.setProfile(updated)
    fillProfileForm(updated)
    ElMessage.success('个人资料已保存')
  } catch {
    // 拦截器已统一提示
  } finally {
    profileSaving.value = false
  }
}

/* ---------- 修改密码 ---------- */
interface PasswordForm {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

const passwordFormRef = ref<FormInstance>()
const passwordForm = reactive<PasswordForm>({ oldPassword: '', newPassword: '', confirmPassword: '' })
const passwordSaving = ref(false)

const passwordRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!value) return callback()
        if (value.length < 6 || value.length > 32) {
          return callback(new Error('新密码长度需为 6-32 位'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (!value) return callback()
        if (value !== passwordForm.newPassword) {
          return callback(new Error('两次输入的新密码不一致'))
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

// 新密码变化后，若已填写确认密码则同步校验一致性
watch(
  () => passwordForm.newPassword,
  () => {
    if (passwordForm.confirmPassword) {
      passwordFormRef.value?.validateField('confirmPassword').catch(() => undefined)
    }
  }
)

async function savePassword(): Promise<void> {
  const formEl = passwordFormRef.value
  if (!formEl || passwordSaving.value) return

  const valid = await formEl.validate().catch(() => false)
  if (!valid) return

  passwordSaving.value = true
  try {
    await updatePasswordApi({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码已修改')
    formEl.resetFields()
  } catch {
    // 拦截器已统一提示（原密码错误等业务错误）
  } finally {
    passwordSaving.value = false
  }
}

/* ---------- 偏好设置 ---------- */
const settingsForm = reactive<UserSettings>({
  theme: 'light',
  editorMode: 'split',
  pageSize: 10,
  aiEnabled: 0
})
const settingsLoading = ref(false)
const settingsSaving = ref(false)

function fillSettingsForm(data: UserSettings): void {
  settingsForm.theme = data.theme
  settingsForm.editorMode = data.editorMode
  settingsForm.pageSize = data.pageSize
  settingsForm.aiEnabled = data.aiEnabled
}

async function loadSettings(): Promise<void> {
  settingsLoading.value = true
  try {
    const data = await getSettingsApi()
    fillSettingsForm(data)
  } catch {
    // 拦截器已统一提示
  } finally {
    settingsLoading.value = false
  }
}

async function saveSettings(): Promise<void> {
  if (settingsSaving.value) return
  settingsSaving.value = true
  try {
    const saved = await updateSettingsApi({
      theme: settingsForm.theme,
      editorMode: settingsForm.editorMode,
      pageSize: settingsForm.pageSize,
      aiEnabled: settingsForm.aiEnabled
    })
    fillSettingsForm(saved)
    ElMessage.success('偏好设置已保存')
  } catch {
    // 拦截器已统一提示
  } finally {
    settingsSaving.value = false
  }
}

onMounted(() => {
  loadProfile()
  loadSettings()
})
</script>

<style scoped>
.settings-card {
  padding: 8px 24px 24px;
}

.settings-form {
  max-width: 520px;
  padding-top: 8px;
}

.settings-select {
  width: 160px;
}

.settings-card :deep(.el-tabs__item) {
  font-size: 14px;
}

.settings-card :deep(.el-tabs__header) {
  margin-bottom: 20px;
}

.guide-panel {
  max-width: 520px;
  padding-top: 8px;
}
.guide-panel-desc {
  margin: 0 0 14px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--devos-color-text-secondary);
}
.guide-panel-desc code {
  padding: 1px 5px;
  font-family: var(--devos-font-mono);
  font-size: 12px;
  background: rgba(var(--mod-accent-rgb), 0.16);
  border-radius: var(--devos-radius-sm);
}
.guide-panel-actions {
  display: flex;
  gap: 10px;
}
.guide-panel-tip {
  margin: 14px 0 0;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}
</style>
