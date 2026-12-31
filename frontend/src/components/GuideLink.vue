<template>
  <button type="button" class="guide-link" @click="open">
    <el-icon><Reading /></el-icon>查看使用指南
  </button>
</template>

<script setup lang="ts">
import { Reading } from '@element-plus/icons-vue'
import { useGuideStore } from '@/stores/guide'

const props = withDefaults(defineProps<{ section?: string }>(), { section: '' })

const guideStore = useGuideStore()

function open(): void {
  guideStore.open(props.section || undefined)
}
</script>

<style scoped>
.guide-link {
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
.guide-link:hover { background: rgba(var(--mod-accent-rgb), 0.24); }
</style>