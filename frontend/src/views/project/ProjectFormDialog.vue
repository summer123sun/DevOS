<template>
  <el-dialog
    :model-value="modelValue"
    :title="isEdit ? '编辑项目' : '新建项目'"
    width="560px"
    :close-on-click-modal="false"
    :close-on-press-escape="!submitting"
    :show-close="!submitting"
    @update:model-value="handleVisibleChange"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="92px" @submit.prevent>
      <el-form-item label="项目名称" prop="name">
        <el-input
          v-model="form.name"
          placeholder="请输入项目名称"
          maxlength="100"
          show-word-limit
          clearable
        />
      </el-form-item>
      <el-form-item label="项目说明" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          placeholder="简要描述项目目标与内容（可选）"
          maxlength="2000"
          show-word-limit
        />
      </el-form-item>
      <el-form-item label="技术栈" prop="techStack">
        <el-input
          v-model="form.techStack"
          placeholder="逗号分隔，如 Vue3,Spring Boot,MySQL"
          maxlength="200"
          clearable
        />
      </el-form-item>
      <el-form-item label="仓库地址" prop="repoUrl">
        <el-input
          v-model="form.repoUrl"
          placeholder="https://github.com/username/repo（可选）"
          maxlength="255"
          clearable
        />
      </el-form-item>
      <el-form-item label="开始日期" prop="startDate">
        <el-date-picker
          v-model="form.startDate"
          type="date"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          placeholder="选择开始日期（可选）"
          clearable
          style="width: 100%"
        />
        <div v-if="isEdit" class="form-tip">留空表示不修改开始日期</div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :disabled="submitting" @click="close">取消</el-button>
      <el-button type="primary" :loading="submitting" :disabled="submitting" @click="submit">
        保存
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  createProjectApi,
  updateProjectApi,
  type CreateProjectPayload,
  type ProjectVO,
  type UpdateProjectPayload
} from '@/api/project'

const props = defineProps<{
  modelValue: boolean
  project?: ProjectVO | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved', project: ProjectVO): void
}>()

interface ProjectFormModel {
  name: string
  description: string
  techStack: string
  repoUrl: string
  startDate: string
}

const formRef = ref<FormInstance>()
const submitting = ref(false)
const isEdit = computed(() => Boolean(props.project))

const form = reactive<ProjectFormModel>({
  name: '',
  description: '',
  techStack: '',
  repoUrl: '',
  startDate: ''
})

const rules: FormRules = {
  name: [
    { required: true, message: '请输入项目名称', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        const name = typeof value === 'string' ? value.trim() : ''
        if (!name) return callback(new Error('请输入项目名称'))
        if (name.length > 100) return callback(new Error('项目名称不能超过 100 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ],
  description: [
    {
      validator: (_rule, value: string, callback) => {
        const text = typeof value === 'string' ? value.trim() : ''
        if (text.length > 2000) return callback(new Error('项目说明不能超过 2000 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ],
  techStack: [
    {
      validator: (_rule, value: string, callback) => {
        const text = typeof value === 'string' ? value.trim() : ''
        if (text.length > 200) return callback(new Error('技术栈不能超过 200 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ],
  repoUrl: [
    {
      validator: (_rule, value: string, callback) => {
        const url = typeof value === 'string' ? value.trim() : ''
        if (!url) return callback()
        if (!/^https?:\/\/[^\s]+$/i.test(url)) {
          return callback(new Error('请输入以 http:// 或 https:// 开头的仓库地址'))
        }
        if (url.length > 255) return callback(new Error('仓库地址不能超过 255 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function fillForm(): void {
  const project = props.project
  if (project) {
    form.name = project.name ?? ''
    form.description = project.description ?? ''
    form.techStack = project.techStack ?? ''
    form.repoUrl = project.repoUrl ?? ''
    form.startDate = project.startDate ?? ''
  } else {
    form.name = ''
    form.description = ''
    form.techStack = ''
    form.repoUrl = ''
    form.startDate = ''
  }
}

watch(
  () => props.modelValue,
  (visible) => {
    if (!visible) return
    fillForm()
    nextTick(() => formRef.value?.clearValidate())
  },
  { immediate: true }
)

function handleVisibleChange(value: boolean): void {
  if (!value && submitting.value) return
  emit('update:modelValue', value)
}

function close(): void {
  if (submitting.value) return
  emit('update:modelValue', false)
}

async function submit(): Promise<void> {
  if (submitting.value) return
  const formEl = formRef.value
  if (!formEl) return

  const valid = await formEl.validate().catch(() => false)
  if (!valid) return

  const name = form.name.trim()
  const description = form.description.trim()
  const techStack = form.techStack.trim()
  const repoUrl = form.repoUrl.trim()
  const startDate = (form.startDate ?? '').trim()

  submitting.value = true
  try {
    if (isEdit.value && props.project) {
      const payload: UpdateProjectPayload = {
        name,
        description,
        techStack,
        repoUrl,
        version: props.project.version
      }
      if (startDate) payload.startDate = startDate
      const updated = await updateProjectApi(props.project.id, payload)
      ElMessage.success('项目已更新')
      emit('saved', updated)
    } else {
      const payload: CreateProjectPayload = { name }
      if (description) payload.description = description
      if (techStack) payload.techStack = techStack
      if (repoUrl) payload.repoUrl = repoUrl
      if (startDate) payload.startDate = startDate
      const created = await createProjectApi(payload)
      ElMessage.success('项目已创建')
      emit('saved', created)
    }
    emit('update:modelValue', false)
  } catch {
    // 拦截器已统一提示（如项目名称重复 40901、乐观锁冲突 40901）
  } finally {
    submitting.value = false
  }
}
</script>
