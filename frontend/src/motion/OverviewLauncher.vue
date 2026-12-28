<template>
  <Teleport to="body">
    <template v-if="visible">
      <div class="overview-backdrop" @click="close" />
      <div class="overview-shell">
        <div class="overview-head">
          <div>
            <div class="overview-title">一键总览 · 沉浸式导航</div>
            <div class="overview-hint">按 Esc 或点击空白收起 · 点击卡片直达模块</div>
          </div>
          <button type="button" class="overview-close" @click="close">收起 ✕</button>
        </div>
        <div class="overview-grid">
          <button
            v-for="(item, i) in items"
            :key="item.path"
            type="button"
            class="overview-tile"
            :class="{ 'is-current': isActive(item.path) }"
            :style="{ animationDelay: `${i * 35}ms` }"
            @click="go(item.path)"
          >
            <span class="overview-tile-icon"><el-icon><component :is="item.icon" /></el-icon></span>
            <span>
              <span class="overview-tile-group">{{ item.group }}</span>
              <span class="overview-tile-name">{{ item.title }}</span>
            </span>
          </button>
        </div>
      </div>
    </template>
  </Teleport>
</template>

<script setup lang="ts">
import { markRaw, onBeforeUnmount, onMounted, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ChatDotRound, Collection, Folder, Odometer,
  Search, Setting, Tickets, TrendCharts, Warning
} from '@element-plus/icons-vue'

interface OverviewItem { path: string; title: string; group: string; icon: Component }

const items: OverviewItem[] = [
  { path: '/dashboard', title: '工作台', group: 'WORKSPACE', icon: markRaw(Odometer) },
  { path: '/projects', title: '项目', group: 'WORKSPACE', icon: markRaw(Folder) },
  { path: '/knowledge', title: '知识库', group: 'WORKSPACE', icon: markRaw(Collection) },
  { path: '/snippets', title: '代码资产', group: 'WORKSPACE', icon: markRaw(Tickets) },
  { path: '/bugs', title: 'Bug 实验室', group: 'WORKSPACE', icon: markRaw(Warning) },
  { path: '/search', title: '全局检索', group: 'INTELLIGENCE', icon: markRaw(Search) },
  { path: '/ai', title: 'AI 助手', group: 'INTELLIGENCE', icon: markRaw(ChatDotRound) },
  { path: '/growth', title: '个人成长', group: 'PERSONAL', icon: markRaw(TrendCharts) },
  { path: '/settings', title: '设置', group: 'PERSONAL', icon: markRaw(Setting) }
]

const route = useRoute()
const router = useRouter()
const visible = ref(false)
const isActive = (path: string) => route.path === path || route.path.startsWith(path + '/')

function open() { visible.value = true }
function close() { visible.value = false }
function go(path: string) { visible.value = false; void router.push(path) }
function onKey(e: KeyboardEvent) {
  if ((e.altKey && e.key.toLowerCase() === 'o') || (e.metaKey && e.shiftKey && e.key.toLowerCase() === 'o')) {
    e.preventDefault()
    visible.value = !visible.value
  } else if (e.key === 'Escape' && visible.value) {
    visible.value = false
  }
}
defineExpose({ open, close })

onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<style scoped>
.overview-close {
  padding: 7px 16px; border-radius: 8px;
  border: 1px solid rgba(255, 255, 255, 0.4);
  background: rgba(255, 255, 255, 0.14); color: #fff;
  font-size: 13px; cursor: pointer; font-family: inherit;
  transition: background 180ms ease;
}
.overview-close:hover { background: rgba(255, 255, 255, 0.26); }
.overview-tile-group {
  display: block; font-size: 10px; letter-spacing: 1px;
  color: var(--devos-color-text-muted); margin-bottom: 2px;
}
.overview-tile-name { display: block; }
</style>
