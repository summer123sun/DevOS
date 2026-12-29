<template>
  <div class="dash-page">
    <!-- 欢迎区：不对称大字排版 + 极光点缀 -->
    <section class="welcome glass-mid aurora-edge" v-reveal="0">
      <div class="welcome-main">
        <div class="welcome-eyebrow"><span class="aurora-dot" />{{ todayLabel }}</div>
        <h1 class="welcome-title">Good morning, <span class="aurora-text">Developer</span>.</h1>
        <p class="welcome-sub">打开 DevOS 就知道今天该做什么，以及自己之前积累了什么。</p>
        <div class="welcome-actions">
          <button v-magnetic="0.22" type="button" class="cta-primary" @click="go('/knowledge')">
            <el-icon><Plus /></el-icon>记录知识
          </button>
          <button v-magnetic="0.18" type="button" class="cta-ghost" @click="go('/projects')">
            查看项目 <el-icon><ArrowRight /></el-icon>
          </button>
          <button v-magnetic="0.18" type="button" class="cta-ghost" @click="overviewRef?.open()">
            <el-icon><Grid /></el-icon>一键总览
          </button>
        </div>
      </div>
      <div class="welcome-orb" aria-hidden="true">
        <div class="orb-ring orb-ring-1" />
        <div class="orb-orbit-spin">
          <div class="orb-ring orb-ring-2" />
        </div>
        <div class="orb-orbit-spin-rev">
          <div class="orb-ring orb-ring-3" />
        </div>
        <div class="orb-core">D</div>
      </div>
    </section>

    <!-- 数据概览：4 项真实统计，玻璃层次区分 -->
    <section class="stat-row" v-reveal="60">
      <button
        v-for="s in stats"
        :key="s.key"
        v-spotlight
        type="button"
        class="stat-card glass-mid"
        :style="{ '--stat-accent': s.color, '--stat-rgb': s.rgb }"
        @click="go(s.path)"
      >
        <div class="stat-top">
          <span class="stat-icon"><el-icon><component :is="s.icon" /></el-icon></span>
          <span class="stat-arrow"><el-icon><ArrowRight /></el-icon></span>
        </div>
        <div class="stat-num">{{ loading ? '—' : s.value }}</div>
        <div class="stat-label">{{ s.label }}</div>
        <div class="stat-bar"><span :style="{ width: s.pct + '%' }" /></div>
      </button>
    </section>

    <!-- 主要内容：左今日任务 / 右 AI 今日简报，不对称双栏 -->
    <section class="feature-grid">
      <div class="glass-mid panel panel-tasks" v-reveal="120" v-spotlight>
        <div class="panel-head">
          <div>
            <h3 class="panel-title"><el-icon><List /></el-icon>今日任务</h3>
            <p class="panel-sub">来自进行中的项目</p>
          </div>
          <button type="button" class="panel-link" @click="go('/projects')">全部项目 →</button>
        </div>
        <div v-if="taskRows.length" class="task-list">
          <div v-for="t in taskRows" :key="t.id" class="task-row" @click="go(t.projectPath)">
            <span class="task-check" :class="{ done: t.status === 2 }" />
            <span class="task-text">{{ t.title }}</span>
            <span class="task-meta">{{ t.projectName }} · {{ t.due || '无期限' }}</span>
          </div>
        </div>
        <div v-else class="panel-empty">
          <el-icon><FolderOpened /></el-icon>
          <span>暂无进行中的任务，去项目里添加一条吧</span>
        </div>
      </div>

      <div class="glass-mid aurora-edge panel panel-brief" v-reveal="180" v-spotlight>
        <div class="panel-head">
          <div>
            <h3 class="panel-title"><el-icon><MagicStick /></el-icon>AI 今日简报</h3>
            <p class="panel-sub">基于你的知识资产自动生成</p>
          </div>
          <span class="ai-pill">AI</span>
        </div>
        <div class="brief-body">
          <p class="brief-line">你已累计沉淀 <strong>{{ totalAssets }}</strong> 条数字资产，其中 <strong>{{ stats[1].value }}</strong> 篇技术知识、<strong>{{ stats[2].value }}</strong> 段可复用代码。</p>
          <p v-if="recentKnowledge" class="brief-line">最近更新：<strong>《{{ recentKnowledge.title }}》</strong>，可回顾要点并补充关联。</p>
          <p v-if="stats[3].value" class="brief-line">Debug Lab 中还有 <strong>{{ stats[3].value }}</strong> 条排错经验，相似问题可一键复用解决方案。</p>
          <button type="button" class="brief-cta" @click="go('/ai')">向 AI Copilot 提问 <el-icon><ArrowRight /></el-icon></button>
        </div>
      </div>
    </section>

    <!-- 记忆动态：最近沉淀的知识 / 代码 / Bug -->
    <section class="glass-mid panel panel-memory" v-reveal="240">
      <div class="panel-head">
        <div>
          <h3 class="panel-title"><el-icon><Connection /></el-icon>记忆动态</h3>
          <p class="panel-sub">最近保存的技术知识、代码片段与 Bug 经验</p>
        </div>
        <div class="memory-tabs">
          <button
            v-for="tab in memoryTabs"
            :key="tab.key"
            type="button"
            class="memory-tab"
            :class="{ active: activeTab === tab.key }"
            @click="activeTab = tab.key"
          >{{ tab.label }}</button>
        </div>
      </div>
      <div class="memory-list">
        <button
          v-for="item in memoryRows"
          :key="item.id"
          type="button"
          class="memory-row"
          @click="go(item.path)"
        >
          <span class="memory-kind" :style="{ color: item.color, background: item.bg }">
            <el-icon><component :is="item.icon" /></el-icon>
          </span>
          <span class="memory-title">{{ item.title }}</span>
          <span class="memory-sub">{{ item.sub }}</span>
          <span class="memory-time">{{ item.time }}</span>
          <el-icon class="memory-go"><ArrowRight /></el-icon>
        </button>
        <div v-if="!memoryRows.length && !loading" class="panel-empty">
          <span>暂无{{ activeLabel }}记录</span>
        </div>
      </div>
    </section>

    <OverviewLauncher ref="overviewRef" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, type Component } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight, ChatDotRound, Collection, Connection, FolderOpened, Grid,
  List, MagicStick, Odometer, Plus, Tickets, Warning
} from '@element-plus/icons-vue'
import { listProjectsApi, type ProjectVO } from '@/api/project'
import { getDashboardApi } from '@/api/aurora'
import { listKnowledgeApi, type KnowledgeVO } from '@/api/knowledge'
import { listSnippetsApi, type SnippetVO } from '@/api/snippet'
import { listBugsApi, type BugVO } from '@/api/bug'
import OverviewLauncher from '@/motion/OverviewLauncher.vue'

const router = useRouter()
const go = (path: string) => { void router.push(path) }
const overviewRef = ref<InstanceType<typeof OverviewLauncher> | null>(null)
const loading = ref(true)

const projects = ref<ProjectVO[]>([])
const knowledges = ref<KnowledgeVO[]>([])
const snippets = ref<SnippetVO[]>([])
const bugs = ref<BugVO[]>([])

const todayLabel = computed(() => {
  const d = new Date()
  const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
  return `${d.getFullYear()} 年 ${d.getMonth() + 1} 月 ${d.getDate()} 日 · ${week}`
})

const stats = computed(() => [
  { key: 'projects', label: '活跃项目', value: projects.value.length, color: '#6ba4ff', rgb: '107, 164, 255', icon: Odometer as Component, path: '/projects', pct: 72 },
  { key: 'knowledge', label: '知识条目', value: knowledges.value.length, color: '#46dfae', rgb: '70, 223, 174', icon: Collection as Component, path: '/knowledge', pct: 88 },
  { key: 'snippets', label: '代码片段', value: snippets.value.length, color: '#f5b25e', rgb: '245, 178, 94', icon: Tickets as Component, path: '/snippets', pct: 54 },
  { key: 'bugs', label: 'Bug 记录', value: bugs.value.length, color: '#f87f8f', rgb: '248, 127, 143', icon: Warning as Component, path: '/bugs', pct: 40 }
])
const totalAssets = computed(() => projects.value.length + knowledges.value.length + snippets.value.length + bugs.value.length)
const recentKnowledge = computed(() => knowledges.value[0] || null)

interface TaskRow { id: string; title: string; status: number; due: string; projectName: string; projectPath: string }
const taskRows = ref<TaskRow[]>([])
const memoryTabs = [
  { key: 'all', label: '全部' },
  { key: 'knowledge', label: '知识' },
  { key: 'snippet', label: '代码' },
  { key: 'bug', label: 'Bug' }
]
const activeTab = ref('all')
const activeLabel = computed(() => memoryTabs.find((t) => t.key === activeTab.value)?.label || '全部')

interface MemoryRow {
  id: string; title: string; sub: string; time: string; path: string
  color: string; bg: string; icon: Component; kind: string
}
const memoryRows = computed<MemoryRow[]>(() => {
  const all: MemoryRow[] = []
  for (const k of knowledges.value.slice(0, 4)) {
    all.push({
      id: 'k-' + k.id, title: k.title, sub: k.categoryName || k.projectName || '技术知识',
      time: k.updatedAt?.slice(5, 16) || '', path: `/knowledge/${k.id}`,
      color: '#46dfae', bg: 'rgba(70, 223, 174, 0.14)', icon: Collection, kind: 'knowledge'
    })
  }
  for (const s of snippets.value.slice(0, 4)) {
    all.push({
      id: 's-' + s.id, title: s.title, sub: `${s.language.toUpperCase()} · 复制 ${s.copyCount} 次`,
      time: s.updatedAt?.slice(5, 16) || '', path: `/snippets/${s.id}`,
      color: '#f5b25e', bg: 'rgba(245, 178, 94, 0.14)', icon: Tickets, kind: 'snippet'
    })
  }
  for (const b of bugs.value.slice(0, 4)) {
    all.push({
      id: 'b-' + b.id, title: b.title, sub: b.projectName || '排错经验',
      time: b.updatedAt?.slice(5, 16) || '', path: `/bugs/${b.id}`,
      color: '#f87f8f', bg: 'rgba(248, 127, 143, 0.14)', icon: Warning, kind: 'bug'
    })
  }
  all.sort((a, b) => b.time.localeCompare(a.time))
  return activeTab.value === 'all' ? all.slice(0, 6) : all.filter((r) => r.kind === activeTab.value).slice(0, 6)
})

onMounted(async () => {
  const [p, k, s, b] = await Promise.allSettled([
    listProjectsApi({ page: 1, size: 50 }),
    listKnowledgeApi({ page: 1, size: 50 }),
    listSnippetsApi({ page: 1, size: 50 }),
    listBugsApi({ page: 1, size: 50 })
  ])
  if (p.status === 'fulfilled') projects.value = p.value.records
  if (k.status === 'fulfilled') knowledges.value = k.value.records
  if (s.status === 'fulfilled') snippets.value = s.value.records
  if (b.status === 'fulfilled') bugs.value = b.value.records

  // 官方聚合接口的待办任务（更准确）
  const dash = await getDashboardApi().catch(() => null)
  if (dash) {
    taskRows.value = dash.todoTasks.slice(0, 5).map((t) => ({
      id: String(t.id), title: t.title, status: t.status,
      due: t.dueDate ? t.dueDate.slice(5) : '无期限',
      projectName: t.projectName, projectPath: `/projects/${t.projectId}`
    }))
  }
  loading.value = false
})
</script>

<style scoped>
.dash-page { display: flex; flex-direction: column; gap: 20px; }

/* 欢迎区 */
.welcome {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 34px 38px;
  border-radius: 22px;
  overflow: hidden;
}
.welcome-main { position: relative; z-index: 2; max-width: 680px; }
.welcome-eyebrow {
  display: inline-flex; align-items: center; gap: 9px;
  font-size: 12px; color: var(--devos-color-text-secondary);
  margin-bottom: 12px; letter-spacing: 0.3px;
}
.welcome-title { font-size: 34px; font-weight: 700; letter-spacing: -1px; line-height: 1.25; color: #fff; }
.welcome-sub { margin-top: 10px; font-size: 14px; color: var(--devos-color-text-secondary); }
.welcome-actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 22px; }
.cta-primary {
  display: inline-flex; align-items: center; gap: 7px;
  height: 38px; padding: 0 18px; border-radius: 10px; border: 1px solid rgba(255, 255, 255, 0.2);
  background: linear-gradient(135deg, #8b7cf8, #6b5cff);
  color: #fff; font-family: inherit; font-size: 13px; font-weight: 600; cursor: pointer;
  box-shadow: 0 8px 22px rgba(139, 124, 248, 0.4), inset 0 1px 0 rgba(255, 255, 255, 0.28);
}
.cta-ghost {
  display: inline-flex; align-items: center; gap: 6px;
  height: 38px; padding: 0 16px; border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.13);
  background: rgba(255, 255, 255, 0.05);
  color: var(--devos-color-text); font-family: inherit; font-size: 13px; cursor: pointer;
  transition: background 180ms ease;
}
.cta-ghost:hover { background: rgba(255, 255, 255, 0.11); }
/* 3D 极光球 */
.welcome-orb { position: relative; width: 180px; height: 180px; flex: none; display: grid; place-items: center; }
.orb-ring { position: absolute; border-radius: 50%; border: 1px solid rgba(139, 124, 248, 0.35); }
/* 静止虚线外圈 */
.orb-ring-1 { inset: 0; border-style: dashed; border-color: rgba(139, 124, 248, 0.3); }
/* 两条交叉椭圆线圈：正向 + 反向旋转，不同倾角与配色 */
.orb-orbit-spin { position: absolute; inset: 0; animation: orb-spin 14s linear infinite; }
.orb-orbit-spin-rev { position: absolute; inset: 0; animation: orb-spin-rev 18s linear infinite; }
.orb-ring-2 {
  inset: 24px;
  border-color: rgba(116, 180, 255, 0.55);
  transform: rotateX(62deg) rotateY(20deg);
}
.orb-ring-3 {
  inset: 24px;
  border-color: rgba(192, 132, 252, 0.5);
  transform: rotateX(62deg) rotateY(-20deg) rotateZ(60deg);
}
.orb-core {
  width: 84px; height: 84px; border-radius: 26px;
  display: grid; place-items: center;
  font-size: 38px; font-weight: 700; color: #fff;
  background: linear-gradient(135deg, #9b8cff 0%, #6b5cff 45%, #38bdf8 100%);
  box-shadow: 0 18px 50px rgba(107, 92, 255, 0.55), inset 0 2px 0 rgba(255, 255, 255, 0.4);
  animation: orb-float 2.6s ease-in-out infinite;
}
@keyframes orb-spin { to { transform: rotate(360deg); } }
@keyframes orb-spin-rev { to { transform: rotate(-360deg); } }
@keyframes orb-float {
  0%, 100% { transform: translateY(6px) rotate(-8deg); }
  50% { transform: translateY(-14px) rotate(-8deg); }
}

/* 数据概览 */
.stat-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; }
.stat-card {
  position: relative; text-align: left; padding: 20px 22px; border-radius: 18px;
  cursor: pointer; font-family: inherit; color: var(--devos-color-text);
  transition: transform 220ms cubic-bezier(0.34, 1.56, 0.64, 1), border-color 220ms ease;
}
.stat-card:hover { transform: translateY(-4px); border-color: rgba(var(--stat-rgb), 0.45); }
.stat-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.stat-icon {
  width: 38px; height: 38px; border-radius: 11px; display: grid; place-items: center;
  color: var(--stat-accent); background: rgba(var(--stat-rgb), 0.16);
  border: 1px solid rgba(var(--stat-rgb), 0.3); font-size: 18px;
}
.stat-arrow { color: var(--devos-color-text-muted); font-size: 14px; }
.stat-num { font-size: 32px; font-weight: 700; letter-spacing: -1px; color: #fff; line-height: 1.1; }
.stat-label { margin-top: 4px; font-size: 12.5px; color: var(--devos-color-text-secondary); }
.stat-bar { margin-top: 14px; height: 3px; border-radius: 3px; background: rgba(255, 255, 255, 0.08); overflow: hidden; }
.stat-bar span { display: block; height: 100%; border-radius: 3px; background: linear-gradient(90deg, var(--stat-accent), rgba(var(--stat-rgb), 0.4)); }

/* 双栏功能区 */
.feature-grid { display: grid; grid-template-columns: 1.15fr 0.85fr; gap: 16px; }
.panel { border-radius: 18px; padding: 22px; }
.panel-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; margin-bottom: 18px; }
.panel-title { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600; color: #fff; }
.panel-title .el-icon { color: var(--mod-accent); }
.panel-sub { margin-top: 3px; font-size: 12px; color: var(--devos-color-text-muted); }
.panel-link { border: 0; background: none; color: var(--mod-accent); font-family: inherit; font-size: 12px; cursor: pointer; }
.panel-empty { display: flex; align-items: center; gap: 8px; padding: 24px 4px; color: var(--devos-color-text-muted); font-size: 13px; }

.task-list { display: flex; flex-direction: column; gap: 6px; }
.task-row {
  display: flex; align-items: center; gap: 11px; padding: 10px 12px;
  border-radius: 10px; cursor: pointer; transition: background 160ms ease;
}
.task-row:hover { background: rgba(255, 255, 255, 0.06); }
.task-check { width: 15px; height: 15px; border-radius: 5px; border: 1.5px solid rgba(255, 255, 255, 0.3); flex: none; }
.task-check.done { background: #3fd6a4; border-color: #3fd6a4; }
.task-text { font-size: 13px; color: var(--devos-color-text); flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.task-meta { font-size: 11px; color: var(--devos-color-text-muted); white-space: nowrap; }

.ai-pill { padding: 2px 9px; font-size: 10px; font-weight: 700; letter-spacing: 0.6px; color: #d8c8ff; background: rgba(192, 132, 252, 0.2); border: 1px solid rgba(192, 132, 252, 0.38); border-radius: 999px; }
.brief-body { display: flex; flex-direction: column; gap: 12px; }
.brief-line { font-size: 13px; line-height: 1.7; color: var(--devos-color-text-secondary); }
.brief-line strong { color: #fff; font-weight: 600; }
.brief-cta {
  align-self: flex-start; margin-top: 4px;
  display: inline-flex; align-items: center; gap: 6px;
  padding: 8px 14px; border-radius: 9px;
  border: 1px solid rgba(192, 132, 252, 0.34);
  background: rgba(192, 132, 252, 0.14);
  color: #d8c8ff; font-family: inherit; font-size: 12.5px; cursor: pointer;
  transition: background 180ms ease;
}
.brief-cta:hover { background: rgba(192, 132, 252, 0.26); }

/* 记忆动态 */
.memory-tabs { display: flex; gap: 4px; padding: 3px; border-radius: 9px; background: rgba(255, 255, 255, 0.05); }
.memory-tab {
  border: 0; padding: 5px 12px; border-radius: 7px; background: transparent;
  color: var(--devos-color-text-secondary); font-family: inherit; font-size: 12px; cursor: pointer;
  transition: background 160ms ease, color 160ms ease;
}
.memory-tab.active { background: rgba(var(--mod-accent-rgb), 0.24); color: #fff; }
.memory-list { display: flex; flex-direction: column; gap: 4px; }
.memory-row {
  display: flex; align-items: center; gap: 12px; width: 100%;
  padding: 10px 12px; border: 0; border-radius: 10px; background: transparent;
  cursor: pointer; font-family: inherit; text-align: left; transition: background 160ms ease;
}
.memory-row:hover { background: rgba(255, 255, 255, 0.06); }
.memory-kind { width: 32px; height: 32px; border-radius: 9px; display: grid; place-items: center; font-size: 15px; flex: none; }
.memory-title { font-size: 13px; color: var(--devos-color-text); font-weight: 500; flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.memory-sub { font-size: 11.5px; color: var(--devos-color-text-muted); white-space: nowrap; }
.memory-time { font-size: 11px; color: var(--devos-color-text-muted); white-space: nowrap; }
.memory-go { color: var(--devos-color-text-muted); font-size: 13px; }

@media (max-width: 1100px) {
  .feature-grid { grid-template-columns: 1fr; }
  .stat-row { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 640px) {
  .welcome { padding: 24px; }
  .welcome-title { font-size: 26px; }
  .welcome-orb { display: none; }
  .stat-row { grid-template-columns: 1fr; }
  .memory-sub, .memory-time { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .orb-orbit-spin, .orb-orbit-spin-rev, .orb-core { animation: none; }
}
</style>
