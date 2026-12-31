<template>
  <div class="main-layout" :data-module="currentModule">
    <!-- 切换瞬间顶部极光扫光（纯合成，不参与布局） -->
    <div v-if="activePath" :key="activePath" class="switch-sweep" aria-hidden="true" />
    <!-- 中景玻璃侧栏 -->
    <aside class="sidebar glass-mid">
      <div class="sidebar-brand" @click="go('/dashboard')">
        <span class="brand-mark">D</span>
        <div class="brand-text">
          <span class="brand-name">DevOS</span>
          <span class="brand-sub">Your Code. Your Knowledge.</span>
        </div>
      </div>

      <nav ref="menuEl" class="sidebar-nav">
        <!-- ① 流体高亮：垂直滑块跟随激活项，拉伸+回弹 -->
        <div
          class="fluid-rail"
          :class="{ 'is-stretching': stretching }"
          :style="indicatorStyle"
        />
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <div class="nav-group-label">{{ group.label }}</div>
          <button
            v-for="item in group.items"
            :key="item.path"
            type="button"
            class="nav-item"
            :class="{ 'is-active': isActive(item.path) }"
            :style="{ '--nav-accent': moduleColor(item.path) }"
            @click="go(item.path)"
          >
            <el-icon class="nav-icon"><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
            <span v-if="item.badge" class="nav-badge">{{ item.badge }}</span>
          </button>
        </div>
      </nav>

      <div class="sidebar-footer">
        <span class="status-dot" />
        <span>Personal Workspace · v0.1</span>
      </div>
    </aside>

    <div class="layout-body">
      <!-- 顶部品牌工具栏 -->
      <header class="topbar glass-bg">
        <div class="topbar-left">
          <span class="topbar-brand">DevOS</span>
          <span class="topbar-sep">/</span>
          <span class="topbar-title">{{ pageTitle }}</span>
        </div>
        <div class="topbar-right">
          <div class="topbar-tagline">一个专属开发者的、AI 驱动的个人工作空间</div>
          <button
            v-magnetic="0.2"
            type="button"
            class="icon-btn"
            title="一键总览（Alt + O）"
            @click="overviewRef?.open()"
          >
            <el-icon><Grid /></el-icon>
          </button>
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-trigger">
              <el-avatar :size="30" :src="userStore.profile?.avatarUrl || undefined" class="user-avatar">
                {{ userStore.avatarText }}
              </el-avatar>
              <span class="user-name">{{ userStore.displayName }}</span>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="settings">
                  <el-icon><Setting /></el-icon>设置
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="page-content">
        <div class="content-inner">
          <router-view v-slot="{ Component }">
            <transition name="page" :duration="{ enter: 760, leave: 0 }" @before-enter="beforePageEnter">
              <component :is="Component" :key="activePath" />
            </transition>
          </router-view>
        </div>
      </main>
    </div>

    <OverviewLauncher ref="overviewRef" />
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, nextTick, onBeforeUnmount, onMounted, ref, watch, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowDown, ChatDotRound, Collection, Folder, Grid, Odometer,
  Search, Setting, Share, SwitchButton, Tickets, TrendCharts, Warning
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import OverviewLauncher from '@/motion/OverviewLauncher.vue'

interface NavItem { path: string; title: string; icon: Component; badge?: string }
interface NavGroup { label: string; items: NavItem[] }

const navGroups: NavGroup[] = [
  {
    label: 'WORKSPACE',
    items: [
      { path: '/dashboard', title: '工作台', icon: markRaw(Odometer) },
      { path: '/projects', title: '项目', icon: markRaw(Folder) },
      { path: '/knowledge', title: '知识库', icon: markRaw(Collection) },
      { path: '/snippets', title: '代码资产', icon: markRaw(Tickets) },
      { path: '/bugs', title: 'Bug 实验室', icon: markRaw(Warning) }
    ]
  },
  {
    label: 'INTELLIGENCE',
    items: [
      { path: '/search', title: '全局检索', icon: markRaw(Search) },
      { path: '/ai', title: 'AI Copilot', icon: markRaw(ChatDotRound), badge: 'AI' },
      { path: '/memory-graph', title: '记忆图谱', icon: markRaw(Share) }
    ]
  },
  {
    label: 'PERSONAL',
    items: [
      { path: '/growth', title: '个人成长', icon: markRaw(TrendCharts) },
      { path: '/settings', title: '设置', icon: markRaw(Setting) }
    ]
  }
]
const allNavItems = navGroups.flatMap((g) => g.items)

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activePath = computed(() => route.path)
const pageTitle = computed(() => (typeof route.meta.title === 'string' ? route.meta.title : 'DevOS'))
const currentModule = computed(() => {
  const seg = activePath.value.split('/').filter(Boolean)[0] || 'dashboard'
  return allNavItems.some((n) => n.path === '/' + seg) ? seg : 'dashboard'
})
const isActive = (path: string) => activePath.value === path || activePath.value.startsWith(path + '/')
const go = (path: string) => { void router.push(path) }

/* 切换板块：为新页面顶层板块分配错落延迟，纯 opacity / translate3d 合成，不触发重排 */
const BLOCK_SELECTOR = '.page-card, .panel, .stat-card, .glass-mid, .glass-fg'
function beforePageEnter(el: Element) {
  const root = el as HTMLElement
  let index = 0
  const assign = (node: HTMLElement) => {
    node.style.setProperty('--block-delay', `${Math.min(index++ * 65, 260)}ms`)
  }
  if (root.matches(BLOCK_SELECTOR) && !root.classList.contains('motion-reveal')) assign(root)
  root.querySelectorAll<HTMLElement>(BLOCK_SELECTOR).forEach((node) => {
    if (node.classList.contains('motion-reveal')) return
    // 跳过嵌套在另一个板块内的元素，避免同一区块重复入场
    if (node.parentElement?.closest(BLOCK_SELECTOR)) return
    assign(node)
  })
}

const MODULE_COLORS: Record<string, string> = {
  dashboard: '#8b7cf8', projects: '#6ba4ff', knowledge: '#46dfae',
  snippets: '#f5b25e', bugs: '#f87f8f', search: '#3fd8e8',
  ai: '#c084fc', 'memory-graph': '#3fd8e8', growth: '#f480bd', settings: '#95a4c8'
}
const moduleColor = (path: string) => MODULE_COLORS[path.split('/').filter(Boolean)[0] || 'dashboard'] || '#8b7cf8'

/* ① 流体高亮：垂直滑块跟随激活导航项 */
const menuEl = ref<HTMLElement | null>(null)
const overviewRef = ref<InstanceType<typeof OverviewLauncher> | null>(null)
const stretching = ref(false)
const indicatorStyle = ref<Record<string, string>>({ transform: 'translateY(0px)', height: '0px' })
let stretchTimer: ReturnType<typeof setTimeout> | null = null

function syncIndicator() {
  const root = menuEl.value
  if (!root) return
  const active = root.querySelector('.nav-item.is-active') as HTMLElement | null
  if (!active) return
  stretching.value = true
  indicatorStyle.value = {
    transform: `translateY(${active.offsetTop}px)`,
    height: `${active.offsetHeight}px`
  }
  if (stretchTimer) clearTimeout(stretchTimer)
  stretchTimer = setTimeout(() => { stretching.value = false }, 380)
}
watch(activePath, () => { void nextTick(syncIndicator); setTimeout(syncIndicator, 60) })
/* 空闲时顺序预取异步路由模块，避免首次切换菜单时才解析 chunk 造成卡顿 */
let prefetchCancelled = false
function prefetchRoutes() {
  const loaders = router.getRoutes()
    .map((r) => r.components?.default)
    .filter((c): c is () => Promise<unknown> => typeof c === 'function')
  const idle = (cb: () => void) => {
    const w = window as Window & { requestIdleCallback?: (cb: () => void, opts?: { timeout: number }) => number }
    if (w.requestIdleCallback) w.requestIdleCallback(cb, { timeout: 1500 })
    else window.setTimeout(cb, 300)
  }
  const next = (i: number) => {
    if (prefetchCancelled || i >= loaders.length) return
    idle(() => {
      if (prefetchCancelled) return
      void Promise.resolve(loaders[i]()).catch(() => {}).finally(() => next(i + 1))
    })
  }
  next(0)
}

onMounted(() => {
  void nextTick(syncIndicator)
  setTimeout(syncIndicator, 60)
  window.addEventListener('resize', syncIndicator)
  prefetchRoutes()
})
onBeforeUnmount(() => {
  prefetchCancelled = true
  window.removeEventListener('resize', syncIndicator)
})

async function handleCommand(command: string | number | object): Promise<void> {
  if (command === 'settings') { await router.push('/settings'); return }
  if (command === 'logout') {
    await userStore.logout()
    ElMessage.success('已退出登录')
    await router.replace('/login')
  }
}
</script>

<style scoped>
.main-layout {
  min-height: 100vh;
  background: transparent;
}

/* 任务栏：高对比深色玻璃，丝带只在边缘微弱透出，保证菜单全程清晰 */
.sidebar {
  position: fixed;
  top: 14px;
  left: 14px;
  bottom: 14px;
  z-index: 30;
  display: flex;
  flex-direction: column;
  width: var(--devos-sidebar-width);
  border-radius: 20px;
  overflow: hidden;
  background: linear-gradient(165deg, rgba(15, 19, 46, 0.8), rgba(9, 12, 30, 0.84));
  border: 1px solid rgba(255, 255, 255, 0.14);
  box-shadow: 0 20px 56px rgba(2, 4, 16, 0.62), inset 0 1px 0 rgba(255, 255, 255, 0.16);
}
.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 20px 18px 18px;
  cursor: pointer;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
}
.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 11px;
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #8b7cf8, #5b8def);
  box-shadow: 0 6px 18px rgba(139, 124, 248, 0.42), inset 0 1px 0 rgba(255, 255, 255, 0.3);
}
.brand-text { display: flex; flex-direction: column; line-height: 1.3; }
.brand-name { font-size: 16px; font-weight: 700; letter-spacing: 0.4px; color: #fff; }
.brand-sub { font-size: 10px; color: var(--devos-color-text-muted); letter-spacing: 0.2px; }

.sidebar-nav {
  position: relative;
  flex: 1;
  padding: 14px 12px;
  overflow-y: auto;
}
/* ① 流体高亮滑块 */
.fluid-rail {
  position: absolute;
  left: 12px;
  right: 12px;
  top: 0;
  z-index: 0;
  border-radius: 11px;
  background: linear-gradient(100deg, rgba(var(--mod-accent-rgb), 0.26), rgba(var(--mod-accent-rgb), 0.08));
  border: 1px solid rgba(var(--mod-accent-rgb), 0.42);
  box-shadow: 0 6px 20px rgba(var(--mod-accent-rgb), 0.18), inset 0 1px 0 rgba(255, 255, 255, 0.14);
  pointer-events: none;
  will-change: transform, height;
  transition:
    transform 520ms cubic-bezier(0.34, 1.56, 0.64, 1),
    height 520ms cubic-bezier(0.34, 1.56, 0.64, 1),
    border-radius 260ms ease;
}
.fluid-rail.is-stretching {
  border-radius: 18px;
  transition:
    transform 340ms cubic-bezier(0.22, 1.4, 0.36, 1),
    height 340ms cubic-bezier(0.22, 1.4, 0.36, 1),
    border-radius 340ms ease;
}
.nav-group { margin-bottom: 18px; }
.nav-group-label {
  padding: 0 10px 7px;
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 1.4px;
  color: #c4cdea;
}
.nav-item {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  height: 40px;
  padding: 0 11px;
  border: 0;
  border-radius: 11px;
  background: transparent;
  color: var(--devos-color-sidebar-text);
  font-family: inherit;
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  text-align: left;
  transition: color 180ms ease;
}
.nav-item:hover { color: #fff; }
.nav-item.is-active { color: #fff; font-weight: 600; }
.nav-item.is-active .nav-icon { color: var(--nav-accent); filter: drop-shadow(0 0 8px rgba(var(--mod-accent-rgb), 0.6)); }
.nav-icon { font-size: 17px; transition: transform 220ms cubic-bezier(0.34, 1.56, 0.64, 1), color 180ms ease; }
.nav-item:hover .nav-icon { transform: scale(1.15); color: var(--nav-accent); }
.nav-badge {
  margin-left: auto;
  padding: 1px 6px;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 0.5px;
  color: #d3c6ff;
  background: rgba(192, 132, 252, 0.2);
  border: 1px solid rgba(192, 132, 252, 0.35);
  border-radius: 6px;
}
.sidebar-footer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 18px;
  font-size: 10.5px;
  color: var(--devos-color-text-muted);
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}
.status-dot {
  width: 7px; height: 7px; border-radius: 50%;
  background: #3fd6a4;
  box-shadow: 0 0 10px rgba(63, 214, 164, 0.8);
}

/* 顶部品牌工具栏 */
.layout-body {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  margin-left: calc(var(--devos-sidebar-width) + 14px);
}
.topbar {
  position: sticky;
  top: 14px;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 52px;
  margin: 14px 14px 0;
  padding: 0 18px;
  border-radius: 14px;
}
.topbar-left { display: flex; align-items: center; gap: 10px; }
.topbar-brand { font-size: 15px; font-weight: 700; letter-spacing: 0.4px; color: #fff; }
.topbar-sep { color: var(--devos-color-text-muted); }
.topbar-title { font-size: 14px; color: var(--devos-color-text-secondary); }
.topbar-right { display: flex; align-items: center; gap: 14px; }
.topbar-tagline {
  padding: 5px 13px;
  font-size: 11.5px;
  color: var(--devos-color-text-secondary);
  background: rgba(26, 32, 68, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 999px;
}
.icon-btn {
  width: 34px; height: 34px;
  display: inline-flex; align-items: center; justify-content: center;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 10px;
  background: rgba(var(--mod-accent-rgb), 0.12);
  color: var(--mod-accent);
  font-size: 15px;
  cursor: pointer;
  transition: background 180ms ease;
}
.icon-btn:hover { background: rgba(var(--mod-accent-rgb), 0.24); }
.user-trigger { display: flex; align-items: center; gap: 8px; cursor: pointer; outline: none; }
.user-avatar {
  font-size: 12px; font-weight: 600; color: #fff;
  background: linear-gradient(135deg, var(--mod-accent), rgba(var(--mod-accent-rgb), 0.65));
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.18);
}
.user-name { font-size: 12.5px; color: var(--devos-color-text); }
.user-arrow { font-size: 11px; color: var(--devos-color-text-muted); }

.page-content { padding: 18px 24px 56px; }
.content-inner { max-width: 1400px; margin: 0 auto; }

/* 路由切换：新页淡入 + 顶部极光扫光 + 板块依次上浮出现（见 motion.css）
   不对整页做 transform，避免整页重栅格化；旧页立即卸载，无双份 DOM 合成 */
.page-enter-active { transition: opacity 220ms cubic-bezier(0.22, 1, 0.36, 1); }
.page-enter-from { opacity: 0; }
.page-leave-active { display: none; }
.switch-sweep {
  position: fixed;
  top: 0; left: 0; right: 0;
  height: 3px;
  z-index: 40;
  pointer-events: none;
  transform-origin: 0 50%;
  background: linear-gradient(90deg, transparent, var(--mod-accent, #8b7cf8), #67e8f9, transparent);
  box-shadow: 0 0 16px 2px rgba(var(--mod-accent-rgb, 139, 124, 248), 0.55);
  animation: switch-sweep 620ms cubic-bezier(0.22, 1, 0.36, 1) both;
}
@keyframes switch-sweep {
  0%   { opacity: 0; transform: translate3d(-100%, 0, 0); }
  20%  { opacity: 1; }
  100% { opacity: 0; transform: translate3d(100%, 0, 0); }
}
@media (prefers-reduced-motion: reduce) {
  .page-enter-active { transition-duration: 0.01ms; }
  .switch-sweep { display: none; }
}

@media (max-width: 960px) {
  .topbar-tagline { display: none; }
  .user-name { display: none; }
}
@media (max-width: 760px) {
  .sidebar { width: 68px; }
  .sidebar-brand { justify-content: center; padding: 18px 0; }
  .brand-text, .nav-group-label, .nav-item span, .sidebar-footer { display: none; }
  .nav-item { justify-content: center; padding: 0; }
  .layout-body { margin-left: 82px; }
}
@media (prefers-reduced-motion: reduce) {
  .fluid-rail, .nav-item, .nav-icon { transition-duration: 0.01ms !important; }
}
</style>
