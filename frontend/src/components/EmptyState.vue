<template>
  <div class="empty-state" :class="{ 'empty-state--compact': compact }">
    <div class="empty-illustration" aria-hidden="true">
      <el-icon :size="compact ? 28 : 40"><component :is="iconComponent" /></el-icon>
    </div>
    <p class="empty-title">{{ title }}</p>
    <p v-if="description" class="empty-desc">{{ description }}</p>

    <!-- 空状态引导：下一步建议 -->
    <ul v-if="suggestions.length" class="empty-suggestions">
      <li v-for="item in suggestions" :key="item">{{ item }}</li>
    </ul>

    <div v-if="actionText || $slots.actions" class="empty-actions">
      <el-button v-if="actionText" type="primary" @click="emit('action')">{{ actionText }}</el-button>
      <slot name="actions" />
      <button
        v-if="guideSection"
        type="button"
        class="empty-guide-link"
        @click="openGuide"
      >
        <el-icon><Reading /></el-icon>查看使用指南
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, type Component } from 'vue'
import { Files, Reading } from '@element-plus/icons-vue'
import { useGuideStore } from '@/stores/guide'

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
    /** 空状态引导：下一步建议（最多 3 条） */
    suggestions?: string[]
    /** 关联的指南章节 id，给出后渲染「查看使用指南」入口 */
    guideSection?: string
  }>(),
  {
    description: '',
    actionText: '',
    compact: false,
    suggestions: () => [],
    guideSection: ''
  }
)

const iconComponent = computed<Component>(() => props.icon ?? markRaw(Files))

const emit = defineEmits<{
  (event: 'action'): void
}>()

const guideStore = useGuideStore()

function openGuide(): void {
  guideStore.open(props.guideSection)
}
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

/* 下一步建议 */
.empty-suggestions {
  max-width: 460px;
  margin: 12px 0 0;
  padding: 10px 14px 10px 32px;
  border-radius: var(--devos-radius-btn);
  background: rgba(var(--mod-accent-rgb), 0.1);
  border: 1px solid rgba(var(--mod-accent-rgb), 0.24);
  font-size: 12.5px;
  line-height: 1.75;
  color: var(--devos-color-text-secondary);
  text-align: left;
}

.empty-suggestions li {
  margin: 3px 0;
}

.empty-actions {
  display: flex;
  gap: 8px;
  margin-top: 16px;
  align-items: center;
}

.empty-guide-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border: 1px solid rgba(var(--mod-accent-rgb), 0.36);
  border-radius: 8px;
  background: rgba(var(--mod-accent-rgb), 0.12);
  color: var(--devos-color-primary-hover);
  font-family: inherit;
  font-size: 12.5px;
  cursor: pointer;
  transition: background 160ms ease;
}

.empty-guide-link:hover {
  background: rgba(var(--mod-accent-rgb), 0.24);
}
</style>