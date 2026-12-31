<template>
  <el-drawer
    v-model="visible"
    direction="rtl"
    size="560px"
    :with-header="false"
    class="guide-drawer"
    @closed="handleClosed"
  >
    <div class="guide-shell">
      <!-- 顶部：标题与关闭 -->
      <header class="guide-header">
        <div class="guide-title-wrap">
          <span class="guide-mark"><el-icon :size="16"><Reading /></el-icon></span>
          <div>
            <h3 class="guide-title">使用指南</h3>
            <p class="guide-subtitle">{{ current?.summary }}</p>
          </div>
        </div>
        <button type="button" class="guide-close" title="关闭" @click="closeDrawer">
          <el-icon><Close /></el-icon>
        </button>
      </header>

      <div class="guide-body">
        <!-- 目录 -->
        <nav class="guide-toc">
          <div class="toc-label">目录</div>
          <button
            v-for="section in GUIDE_SECTIONS"
            :key="section.id"
            type="button"
            class="toc-item"
            :class="{ 'is-active': section.id === activeId, 'is-read': isRead(section.id) }"
            @click="select(section.id)"
          >
            <el-icon class="toc-icon"><component :is="iconOf(section.icon)" /></el-icon>
            <span class="toc-text">{{ section.title }}</span>
            <el-icon v-if="isRead(section.id)" class="toc-done"><CircleCheckFilled /></el-icon>
          </button>
        </nav>

        <!-- 正文 -->
        <section v-if="current" class="guide-content">
          <div class="content-head">
            <h4 class="content-title">{{ current.title }}</h4>
            <p class="content-summary">{{ current.summary }}</p>
          </div>

          <ul class="content-tips">
            <li v-for="tip in current.tips" :key="tip">{{ tip }}</li>
          </ul>

          <MarkdownPreview :source="current.body" />

          <figure v-if="current.image" class="content-figure">
            <img :src="current.image" :alt="current.imageCaption || current.title" loading="lazy" />
            <figcaption v-if="current.imageCaption">{{ current.imageCaption }}</figcaption>
          </figure>

          <div class="content-nav">
            <button type="button" class="nav-btn" :disabled="prevIndex < 0" @click="goPrev">
              <el-icon><ArrowLeft /></el-icon>上一节
            </button>
            <span class="nav-index">{{ currentIndex + 1 }} / {{ GUIDE_SECTIONS.length }}</span>
            <button type="button" class="nav-btn" :disabled="nextIndex < 0" @click="goNext">
              下一节<el-icon><ArrowRight /></el-icon>
            </button>
          </div>

          <p class="content-foot">
            完整版教程见仓库 <code>docs/user-guide.md</code>；内容口径与该文档保持一致。
          </p>
        </section>
      </div>
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, markRaw, watch } from 'vue'
import {
  ArrowLeft, ArrowRight, ChatDotRound, CircleCheckFilled, Close,
  Collection, Compass, Folder, QuestionFilled, Reading, Search,
  Setting, Share, Tickets, TrendCharts, Warning
} from '@element-plus/icons-vue'
import { GUIDE_SECTIONS, type GuideSection } from '@/guide/guideContent'
import { useGuideStore } from '@/stores/guide'
import MarkdownPreview from '@/components/MarkdownPreview.vue'

const guideStore = useGuideStore()

const visible = computed({
  get: () => guideStore.visible,
  set: (value: boolean) => { if (!value) guideStore.close() }
})

const activeId = computed(() => guideStore.activeId)
const currentIndex = computed(() => GUIDE_SECTIONS.findIndex((s) => s.id === activeId.value))
const current = computed<GuideSection | undefined>(() => GUIDE_SECTIONS[currentIndex.value])
const prevIndex = computed(() => currentIndex.value - 1)
const nextIndex = computed(() => currentIndex.value + 1)

const isRead = (id: string): boolean => guideStore.isRead(id)

/** 图标名 → 组件（内容表只存字符串，避免内容层依赖渲染层） */
const ICONS: Record<string, unknown> = {
  Compass, Folder, Collection, Tickets, Warning, Search, ChatDotRound, Share, TrendCharts, QuestionFilled, Setting
}
const iconOf = (name: string) => markRaw(ICONS[name] ?? Reading)

function select(id: string): void {
  guideStore.activeId = id
  guideStore.markRead(id)
}

function goPrev(): void {
  if (prevIndex.value >= 0) select(GUIDE_SECTIONS[prevIndex.value].id)
}

function goNext(): void {
  if (nextIndex.value < GUIDE_SECTIONS.length) select(GUIDE_SECTIONS[nextIndex.value].id)
}

function closeDrawer(): void {
  guideStore.close()
}

function handleClosed(): void {
  guideStore.close()
}

// 打开时把当前章节记为已读
watch(
  () => guideStore.visible,
  (value) => { if (value) guideStore.markRead(guideStore.activeId) }
)
</script>

<style scoped>
.guide-shell {
  display: flex;
  flex-direction: column;
  height: 100%;
  color: var(--devos-color-text);
}

.guide-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 20px 22px 16px;
  border-bottom: 1px solid var(--devos-color-border);
}
.guide-title-wrap { display: flex; gap: 12px; align-items: flex-start; min-width: 0; }
.guide-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  flex: 0 0 auto;
  border-radius: 10px;
  color: #fff;
  background: linear-gradient(135deg, #8b7cf8, #5b8def);
  box-shadow: 0 6px 16px rgba(139, 124, 248, 0.36);
}
.guide-title { margin: 0; font-size: 16px; font-weight: 700; }
.guide-subtitle { margin: 4px 0 0; font-size: 12px; line-height: 1.5; color: var(--devos-color-text-muted); }
.guide-close {
  width: 30px;
  height: 30px;
  flex: 0 0 auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--devos-color-border);
  border-radius: 9px;
  background: transparent;
  color: var(--devos-color-text-secondary);
  cursor: pointer;
  transition: background 160ms ease, color 160ms ease;
}
.guide-close:hover { background: rgba(var(--mod-accent-rgb), 0.18); color: #fff; }

.guide-body {
  flex: 1;
  display: flex;
  gap: 18px;
  min-height: 0;
  padding: 16px 18px 20px;
}

/* 目录 */
.guide-toc {
  width: 132px;
  flex: 0 0 132px;
  overflow-y: auto;
  padding-right: 4px;
}
.toc-label {
  margin-bottom: 8px;
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 1.2px;
  color: var(--devos-color-text-muted);
}
.toc-item {
  display: flex;
  align-items: center;
  gap: 7px;
  width: 100%;
  padding: 7px 9px;
  margin-bottom: 3px;
  border: 1px solid transparent;
  border-radius: 9px;
  background: transparent;
  color: var(--devos-color-text-secondary);
  font-family: inherit;
  font-size: 12.5px;
  text-align: left;
  cursor: pointer;
  transition: background 150ms ease, color 150ms ease, border-color 150ms ease;
}
.toc-item:hover { background: rgba(var(--mod-accent-rgb), 0.12); color: var(--devos-color-text); }
.toc-item.is-active {
  background: rgba(var(--mod-accent-rgb), 0.2);
  border-color: rgba(var(--mod-accent-rgb), 0.42);
  color: #fff;
  font-weight: 600;
}
.toc-icon { font-size: 14px; flex: 0 0 auto; }
.toc-text { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.toc-done { font-size: 12px; color: var(--devos-color-success); flex: 0 0 auto; }

/* 正文 */
.guide-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding-right: 6px;
}
.content-head { margin-bottom: 12px; }
.content-title { margin: 0; font-size: 18px; font-weight: 700; }
.content-summary { margin: 6px 0 0; font-size: 12.5px; line-height: 1.6; color: var(--devos-color-text-secondary); }
.content-tips {
  margin: 0 0 16px;
  padding: 12px 14px 12px 30px;
  border-radius: var(--devos-radius-btn);
  background: rgba(var(--mod-accent-rgb), 0.1);
  border: 1px solid rgba(var(--mod-accent-rgb), 0.24);
  font-size: 12.5px;
  line-height: 1.75;
  color: var(--devos-color-text-secondary);
}
.content-tips li { margin: 3px 0; }

.content-figure { margin: 18px 0 0; }
.content-figure img {
  width: 100%;
  display: block;
  border-radius: 12px;
  border: 1px solid var(--devos-glass-border);
  box-shadow: var(--devos-shadow-card);
}
.content-figure figcaption {
  margin-top: 7px;
  font-size: 11.5px;
  color: var(--devos-color-text-muted);
  text-align: center;
}

.content-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 24px;
  padding-top: 14px;
  border-top: 1px solid var(--devos-color-border-light);
}
.nav-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  border: 1px solid var(--devos-color-border);
  border-radius: 9px;
  background: transparent;
  color: var(--devos-color-text-secondary);
  font-family: inherit;
  font-size: 12.5px;
  cursor: pointer;
  transition: background 160ms ease, color 160ms ease;
}
.nav-btn:hover:not(:disabled) { background: rgba(var(--mod-accent-rgb), 0.18); color: #fff; }
.nav-btn:disabled { opacity: 0.4; cursor: not-allowed; }
.nav-index { font-size: 11.5px; color: var(--devos-color-text-muted); }
.content-foot {
  margin: 14px 0 0;
  font-size: 11.5px;
  line-height: 1.7;
  color: var(--devos-color-text-muted);
}
.content-foot code {
  padding: 1px 5px;
  font-family: var(--devos-font-mono);
  font-size: 11px;
  background: rgba(var(--mod-accent-rgb), 0.14);
  border-radius: var(--devos-radius-sm);
}

@media (max-width: 720px) {
  .guide-body { flex-direction: column; }
  .guide-toc { width: 100%; flex: none; max-height: 148px; }
}
</style>