<template>
  <el-select
    :model-value="selectedNames"
    multiple
    filterable
    :allow-create="allowCreate"
    :default-first-option="allowCreate"
    :reserve-keyword="false"
    :disabled="disabled"
    :placeholder="placeholder"
    :style="{ width: '100%' }"
    collapse-tags
    collapse-tags-tooltip
    @change="handleChange"
  >
    <el-option v-for="option in mergedOptions" :key="option.name" :label="option.name" :value="option.name">
      <span class="tag-dot" :style="{ background: option.color || DEFAULT_TAG_COLOR }" />
      <span>{{ option.name }}</span>
    </el-option>
  </el-select>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { TagOption } from '@/api/types'

/**
 * 标签选择器：受控组件（v-model: TagOption[]）。
 * 组件本身不发请求，标签库由调用方通过 options 传入；
 * allowCreate 为 true 时允许输入新标签名，新建项仅含 name，保存时由调用方决定是否落库。
 */
const props = withDefaults(
  defineProps<{
    modelValue: TagOption[]
    options?: TagOption[]
    allowCreate?: boolean
    disabled?: boolean
    placeholder?: string
  }>(),
  {
    options: () => [],
    allowCreate: true,
    disabled: false,
    placeholder: '选择或输入标签'
  }
)

const DEFAULT_TAG_COLOR = '#8a99ad'

const emit = defineEmits<{
  (event: 'update:modelValue', value: TagOption[]): void
}>()

const selectedNames = computed(() => props.modelValue.map((item) => item.name))

/** 下拉候选：已有标签 + 已选中但不在标签库里的项 */
const mergedOptions = computed<TagOption[]>(() => {
  const result: TagOption[] = [...props.options]
  const known = new Set(props.options.map((item) => item.name))
  props.modelValue.forEach((item) => {
    if (!known.has(item.name)) {
      result.push(item)
      known.add(item.name)
    }
  })
  return result
})

function handleChange(names: string[] | string): void {
  const picked = Array.isArray(names) ? names : [names]
  const pool = new Map(mergedOptions.value.map((item) => [item.name, item]))
  const next = picked
    .map((name) => pool.get(name) ?? { name })
    .filter((item) => item.name.trim().length > 0)
  emit('update:modelValue', next)
}
</script>

<style scoped>
.tag-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  margin-right: 6px;
  border-radius: 50%;
}
</style>
