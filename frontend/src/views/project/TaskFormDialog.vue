<template>
  <el-dialog
    :model-value="modelValue"
    :title="isEdit ? '编辑任务' : '新建任务'"
    width="540px"
    :close-on-click-modal="false"
    :close-on-press-escape="!submitting"
    :show-close="!submitting"
    @update:model-value="handleVisibleChange"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="88px" @submit.prevent>
      <el-form-item label="任务标题" prop="title">
        <el-input
          v-model="form.title"
          placeholder="请输入任务标题"
          maxlength="120"
          show-word-limit
          clearable
        />
      </el-form-item>
      <el-form-item label="任务描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="4"
          placeholder="补充任务细节（可选）"
          maxlength="5000"
          show-word-limit
        />
      </el-form-item>
      <el-form-item label="优先级" prop="priority">
        <el-select :model-value="form.priority" style="width: 100%" @change="handlePriorityChange">
          <el-option
            v-for="opt in TASK_PRIORITY_OPTIONS"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="截止日期" prop="dueDate">
        <el-date-picker
          v-model="form.dueDate"
          type="date"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          placeholder="选择截止日期（可选）"
          clearable
          style="width: 100%"
        />
        <div v-if="isEdit" class="form-tip">留空表示不修改截止日期</div>
      </el-form-item>
      <el-form-item label="排序号" prop="sortNo">
        <el-input-number
          v-model="form.sortNo"
          :min="0"
          :step="1"
          :precision="0"
          :value-on-clear="null"
          controls-position="right"
          placeholder="数值越小越靠前（可选）"
          style="width: 100%"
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
  TASK_PRIORITY_OPTIONS,
  createTaskApi,
  updateTaskApi,
  type CreateTaskPayload,
  type TaskPriority,
  type TaskVO,
  type UpdateTaskPayload
} from '@/api/project'

const props = defineProps<{
  modelValue: boolean
  projectId: string
  task?: TaskVO | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved', task: TaskVO): void
}>()

interface TaskFormModel {
  title: string
  description: string
  priority: TaskPriority
  dueDate: string
  sortNo: number | null
}

const formRef = ref<FormInstance>()
const submitting = ref(false)
const isEdit = computed(() => Boolean(props.task))

const form = reactive<TaskFormModel>({
  title: '',
  description: '',
  priority: 1,
  dueDate: '',
  sortNo: null
})

const rules: FormRules = {
  title: [
    { required: true, message: '请输入任务标题', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        const title = typeof value === 'string' ? value.trim() : ''
        if (!title) return callback(new Error('请输入任务标题'))
        if (title.length > 120) return callback(new Error('任务标题不能超过 120 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ],
  description: [
    {
      validator: (_rule, value: string, callback) => {
        const text = typeof value === 'string' ? value.trim() : ''
        if (text.length > 5000) return callback(new Error('任务描述不能超过 5000 个字符'))
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function fillForm(): void {
  const task = props.task
  if (task) {
    form.title = task.title ?? ''
    form.description = task.description ?? ''
    form.priority = task.priority ?? 1
    form.dueDate = task.dueDate ?? ''
    form.sortNo = task.sortNo ?? null
  } else {
    form.title = ''
    form.description = ''
    form.priority = 1
    form.dueDate = ''
    form.sortNo = null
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

function handlePriorityChange(value: unknown): void {
  const num = Number(value)
  if (num === 0 || num === 1 || num === 2 || num === 3) {
    form.priority = num as TaskPriority
  }
}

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
  const description = form.description.trim()
  const dueDate = (form.dueDate ?? '').trim()
  const sortNo =
    typeof form.sortNo === 'number' && Number.isFinite(form.sortNo)
      ? Math.max(0, Math.trunc(form.sortNo))
      : null

  submitting.value = true
  try {
    if (isEdit.value && props.task) {
      const payload: UpdateTaskPayload = {
        title,
        description,
        priority: form.priority
      }
      if (dueDate) payload.dueDate = dueDate
      if (sortNo !== null) payload.sortNo = sortNo
      const updated = await updateTaskApi(props.task.id, payload)
      ElMessage.success('任务已更新')
      emit('saved', updated)
    } else {
      const payload: CreateTaskPayload = {
        title,
        priority: form.priority
      }
      if (description) payload.description = description
      if (dueDate) payload.dueDate = dueDate
      if (sortNo !== null) payload.sortNo = sortNo
      const created = await createTaskApi(props.projectId, payload)
      ElMessage.success('任务已创建')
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
