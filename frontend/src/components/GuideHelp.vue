<template>
  <el-popover
    v-model:visible="visible"
    placement="bottom-end"
    :width="320"
    trigger="click"
    popper-class="guide-help-popper"
  >
    <template #reference>
      <button type="button" class="help-btn" title="本页要点">
        <el-icon><QuestionFilled /></el-icon>
      </button>
    </template>

    <div class="help-panel">
      <div class="help-head">
        <el-icon class="help-head-icon"><component :is="iconOf(section.icon)" /></el-icon>
        <span class="help-title">{{ section.title }}要点</span>
      </div>
      <ul class="help-tips">
        <li v-for="tip in section.tips" :key="tip">{{ tip }}</li>
      </ul>
      <button type="button" class="help-more" @click="openFull">
        <el-icon><Reading /></el-icon>打开完整使用指南
      </button>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { computed, markRaw, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  ChatDotRound, Collection, Compass, Folder, QuestionFilled,
  Reading, Search, Setting, Share, Tickets, TrendCharts, Warning
} from '@element-plus/icons-vue'
import { getSectionByPath, type GuideSection } from '@/guide/guideContent'
import { useGuideStore } from '@/stores/guide'

const props = withDefaults(defineProps<{ sectionId?: string }>(), { sectionId: '' })

const route = useRoute()
const guideStore = useGuideStore()
const visible = ref(false)

/** 指定章节优先，否则按当前路由推断 */
const section = computed<GuideSection>(() =>
  props.sectionId ? getSectionByPath(props.sectionId) : getSectionByPath(route.path)
)

const ICONS: Record<string, unknown> = {
  Compass, Folder, Collection, Tickets, Warning, Search, ChatDotRound, Share, TrendCharts, Setting
}
const iconOf = (name: string) => markRaw(ICONS[name] ?? QuestionFilled)

function openFull(): void {
  visible.value = false
  guideStore.open(section.value.id)
}
</script>

<style scoped>
.help-btn {
  width: 24px;
  height: 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--devos-color-border);
  border-radius: 50%;
  background: transparent;
  color: var(--devos-color-text-muted);
  font-size: 13px;
  cursor: pointer;
  transition: color 160ms ease, border-color 160ms ease, background 160ms ease;
}
.help-btn:hover {
  color: var(--devos-color-primary-hover);
  border-color: rgba(var(--mod-accent-rgb), 0.5);
  background: rgba(var(--mod-accent-rgb), 0.14);
}

.help-panel { display: flex; flex-direction: column; gap: 9px; }
.help-head { display: flex; align-items: center; gap: 7px; }
.help-head-icon { font-size: 15px; color: var(--devos-color-primary); }
.help-title { font-size: 13px; font-weight: 700; color: var(--devos-color-text); }
.help-tips {
  margin: 0;
  padding-left: 18px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--devos-color-text-secondary);
}
.help-tips li { margin: 3px 0; }
.help-more {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  align-self: flex-start;
  padding: 5px 11px;
  border: 1px solid rgba(var(--mod-accent-rgb), 0.36);
  border-radius: 8px;
  background: rgba(var(--mod-accent-rgb), 0.12);
  color: var(--devos-color-primary-hover);
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;
  transition: background 160ms ease;
}
.help-more:hover { background: rgba(var(--mod-accent-rgb), 0.24); }
</style>