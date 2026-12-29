<template>
  <nav class="glass-dock" aria-label="快捷停靠栏" @mousemove="onMove" @mouseleave="reset">
    <button
      v-for="(item, index) in items"
      :key="item.path"
      type="button"
      class="dock-item"
      :class="{ 'is-active': isActive(item.path) }"
      :style="{ '--dock-scale': scales[index] || 1 }"
      :title="item.title"
      @click="go(item.path)"
    >
      <el-icon class="dock-icon"><component :is="item.icon" /></el-icon>
      <span class="dock-tooltip">{{ item.title }}</span>
      <span class="dock-dot" v-if="isActive(item.path)" />
    </button>
  </nav>
</template>

<script setup lang="ts">
import { computed, markRaw, ref, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ChatDotRound,
  Collection,
  Folder,
  Odometer,
  Search,
  Tickets,
  Warning
} from '@element-plus/icons-vue'

interface DockItem { path: string; title: string; icon: Component }

const items: DockItem[] = [
  { path: '/dashboard', title: '工作台', icon: markRaw(Odometer) },
  { path: '/projects', title: '项目', icon: markRaw(Folder) },
  { path: '/knowledge', title: '知识', icon: markRaw(Collection) },
  { path: '/snippets', title: '代码', icon: markRaw(Tickets) },
  { path: '/bugs', title: 'Bug', icon: markRaw(Warning) },
  { path: '/search', title: '全局检索', icon: markRaw(Search) },
  { path: '/ai', title: 'AI 助手', icon: markRaw(ChatDotRound) }
]

const route = useRoute()
const router = useRouter()
const scales = ref<number[]>(items.map(() => 1))
const isActive = (path: string) => route.path === path || route.path.startsWith(path + '/')
const go = (path: string) => { void router.push(path) }

/** 波浪式放大：以鼠标水平位置为中心，相邻图标按距离高斯衰减放大 */
function onMove(e: MouseEvent) {
  const buttons = Array.from((e.currentTarget as HTMLElement).querySelectorAll<HTMLElement>('.dock-item'))
  const cx = e.clientX
  scales.value = buttons.map((btn) => {
    const r = btn.getBoundingClientRect()
    const dist = Math.abs(cx - (r.left + r.width / 2))
    return +(1 + 0.52 * Math.exp(-(dist * dist) / (2 * 58 * 58))).toFixed(3)
  })
}
function reset() {
  scales.value = items.map(() => 1)
}
</script>

<style scoped>
.glass-dock {
  position: fixed;
  left: calc(var(--devos-sidebar-width) + (100vw - var(--devos-sidebar-width)) / 2);
  bottom: 14px;
  transform: translateX(-50%);
  z-index: 50;
  display: flex;
  align-items: flex-end;
  gap: 6px;
  padding: 8px 12px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 10px 36px rgba(37, 40, 58, 0.14), inset 0 1px 0 rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(18px) saturate(160%);
  -webkit-backdrop-filter: blur(18px) saturate(160%);
}
.dock-item {
  position: relative;
  width: 40px;
  height: 40px;
  border: 0;
  border-radius: 12px;
  background: transparent;
  color: var(--devos-color-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transform: scale(var(--dock-scale, 1)) translateY(calc((1 - var(--dock-scale, 1)) * 22px));
  transform-origin: bottom center;
  transition: transform 200ms cubic-bezier(0.34, 1.56, 0.64, 1), color 180ms ease, background 180ms ease;
  font-family: inherit;
}
.dock-item:hover { color: var(--devos-color-primary); }
.dock-item.is-active {
  background: var(--devos-color-primary);
  color: #fff;
  box-shadow: 0 4px 12px rgba(102, 88, 217, 0.32);
}
.dock-icon { font-size: 18px; }
.dock-tooltip {
  position: absolute;
  bottom: calc(100% + 10px);
  left: 50%;
  transform: translateX(-50%) translateY(4px);
  padding: 4px 9px;
  border-radius: 6px;
  background: var(--devos-color-sidebar);
  color: #fff;
  font-size: 11px;
  white-space: nowrap;
  opacity: 0;
  pointer-events: none;
  transition: opacity 160ms ease, transform 160ms ease;
}
.dock-item:hover .dock-tooltip { opacity: 1; transform: translateX(-50%) translateY(0); }
.dock-dot {
  position: absolute;
  bottom: -6px;
  left: 50%;
  transform: translateX(-50%);
  width: 4px; height: 4px; border-radius: 50%;
  background: var(--devos-color-primary);
}
@media (max-width: 860px) {
  .glass-dock { left: 50%; }
}
@media (prefers-reduced-motion: reduce) {
  .dock-item { transition-duration: 0.01ms !important; transform: none !important; }
}
</style>
