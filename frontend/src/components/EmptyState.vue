<template>
  <div class="empty-state" :class="{ 'empty-state--compact': compact }">
    <div class="empty-illustration" aria-hidden="true">
      <el-icon :size="compact ? 28 : 40"><component :is="iconComponent" /></el-icon>
    </div>
    <p class="empty-title">{{ title }}</p>
    <p v-if="description" class="empty-desc">{{ description }}</p>
    <div v-if="actionText || $slots.actions" class="empty-actions">
      <el-button v-if="actionText" type="primary" @click="emit('action')">{{ actionText }}</el-button>
      <slot name="actions" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, type Component } from 'vue'
import { Files } from '@element-plus/icons-vue'

/** 统一空状态：图标 + 文案 + 主按钮（列表四态中的“空”态） */
const props = withDefaults(
  defineProps<{
    title: string
    description?: string
    /** 插画图标，默认用文件图标 */
    icon?: Component
    /** 主按钮文案，为空则不渲染按钮 */
    actionText?: string
    /** 紧凑模式：用于卡片内的小号空态 */
    compact?: boolean
  }>(),
  {
    description: '',
    actionText: '',
    compact: false
  }
)

const iconComponent = computed<Component>(() => props.icon ?? markRaw(Files))

const emit = defineEmits<{
  (event: 'action'): void
}>()
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 16px;
  text-align: center;
}

.empty-state--compact {
  padding: 24px 12px;
}

.empty-illustration {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 72px;
  height: 72px;
  margin-bottom: 12px;
  color: var(--devos-color-primary);
  background: rgba(var(--mod-accent-rgb), 0.16);
  box-shadow: 0 0 24px rgba(var(--mod-accent-rgb), 0.22), inset 0 1px 0 rgba(255, 255, 255, 0.16);
  border-radius: 50%;
}

.empty-state--compact .empty-illustration {
  width: 52px;
  height: 52px;
  margin-bottom: 8px;
}

.empty-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--devos-color-text);
}

.empty-desc {
  max-width: 420px;
  margin-top: 4px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--devos-color-text-secondary);
}

.empty-actions {
  display: flex;
  gap: 8px;
  margin-top: 16px;
}
</style>
