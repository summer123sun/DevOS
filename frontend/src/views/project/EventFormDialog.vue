<template>
  <el-dialog
    :model-value="modelValue"
    :title="isEdit ? '编辑日志' : '写日志'"
    width="560px"
    :close-on-click-modal="false"
    :close-on-press-escape="!submitting"
    :show-close="!submitting"
    @update:model-value="handleVisibleChange"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" @submit.prevent>
      <el-form-item label="日志标题" prop="title">
        <el-input
          v-model="form.title"
          placeholder="一句话概括本次开发记录"
          maxlength="120"
          show-word-limit
          clearable
        />
      </el-form-item>
      <el-form-item label="日志内容" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="7"
          placeholder="记录进展、问题与思考（可选，支持换行）"
          maxlength="5000"
          show-word-limit
        />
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
  createEventApi,
  updateEventApi,
  type EventVO,
  type UpdateEventPayload
} from '@/api/project'

const props = defineProps<{
  modelValue: boolean
  projectId: string
  event?: EventVO | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved', event: EventVO): void
}>()

interface EventFormModel {
  title: string
  content: string
}

const formRef = ref<FormInstance>()
const submitting = ref(false)
const isEdit = computed(() => Boolean(props.event))

const form = reactive<EventFormModel>({
  title: '',
  content: ''
})

const rules: FormRules = {
  title: [
    { required: true, message: '请输入日志标题', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        const title = typeof value === 'string' ? value.trim() : ''
        if (!title) return callback(new Error('请输入日志标题'))
        if (title.length > 120) return callback(new Error('日志标题不能超过 120 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ],
  content: [
    {
      validator: (_rule, value: string, callback) => {
        const text = typeof value === 'string' ? value : ''
        if (text.length > 5000) return callback(new Error('日志内容不能超过 5000 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function fillForm(): void {
  const event = props.event
  if (event) {
    form.title = event.title ?? ''
    form.content = event.content ?? ''
  } else {
    form.title = ''
    form.content = ''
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

  const title = form.title.trim()
  const content = form.content.trim()

  submitting.value = true
  try {
    if (isEdit.value && props.event) {
      const payload: UpdateEventPayload = { title, content }
      const updated = await updateEventApi(props.projectId, props.event.id, payload)
      ElMessage.success('日志已更新')
      emit('saved', updated)
    } else {
      const created = await createEventApi(props.projectId, {
        title,
        content: content || undefined,
        eventType: 0
      })
      ElMessage.success('日志已保存')
      emit('saved', created)
    }
    emit('update:modelValue', false)
  } catch {
    // 拦截器已统一提示
  } finally {
    submitting.value = false
  }
}
</script>
