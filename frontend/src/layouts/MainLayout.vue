<template>
  <div class="main-layout" :data-module="currentModule">
    <header class="floating-header">
      <div class="glass-pill">
        <div class="pill-brand" @click="go('/dashboard')">
          <span class="brand-mark">D</span>
          <span class="brand-name">DevOS</span>
        </div>

        <nav ref="navEl" class="pill-nav">
          <!-- ① 流体高亮：水平滑块跟随激活项，拉伸+回弹 -->
          <div
            class="fluid-pill"
            :class="{ 'is-stretching': stretching }"
            :style="indicatorStyle"
          />
          <button
            v-for="item in navItems"
            :key="item.path"
            type="button"
            class="pill-nav-item"
            :class="{ 'is-active': isActive(item.path) }"
            :style="{ '--item-accent': moduleColor(item.path) }"
            @click="go(item.path)"
          >
            <el-icon class="pill-icon"><component :is="item.icon" /></el-icon>
            <span>{{ item.title }}</span>
          </button>
        </nav>

        <div class="pill-actions">
          <button
            v-magnetic="0.2"
            type="button"
            class="overview-btn"
            title="一键总览（Alt + O）"
            @click="overviewRef?.open()"
          >
            <el-icon><Grid /></el-icon>
          </button>

          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-trigger">
              <el-avatar :size="28" :src="userStore.profile?.avatarUrl || undefined" class="user-avatar">
                {{ userStore.avatarText }}
              </el-avatar>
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
      </div>
    </header>

    <main class="page-content">
      <div class="content-inner">
        <router-view />
      </div>
    </main>

    <OverviewLauncher ref="overviewRef" />
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, nextTick, onBeforeUnmount, onMounted, ref, watch, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ChatDotRound,
  Collection,
  Folder,
  Grid,
  Odometer,
  Search,
  Setting,
  SwitchButton,
  Tickets,
  TrendCharts,
  Warning
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import OverviewLauncher from '@/motion/OverviewLauncher.vue'

interface NavItem {
  path: string
  title: string
  icon: Component
}

const navItems: NavItem[] = [
  { path: '/dashboard', title: '工作台', icon: markRaw(Odometer) },
  { path: '/projects', title: '项目', icon: markRaw(Folder) },
  { path: '/knowledge', title: '知识', icon: markRaw(Collection) },
  { path: '/snippets', title: '代码', icon: markRaw(Tickets) },
  { path: '/bugs', title: 'Bug', icon: markRaw(Warning) },
  { path: '/search', title: '检索', icon: markRaw(Search) },
  { path: '/ai', title: 'AI', icon: markRaw(ChatDotRound) },
  { path: '/growth', title: '成长', icon: markRaw(TrendCharts) },
  { path: '/settings', title: '设置', icon: markRaw(Setting) }
]

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activePath = computed(() => route.path)
/** 路由首段映射到模块主题色（详情页如 /projects/:id 归属 projects） */
const currentModule = computed(() => {
  const seg = activePath.value.split('/').filter(Boolean)[0] || 'dashboard'
  return (navItems as NavItem[]).some((n) => n.path === '/' + seg) ? seg : 'dashboard'
})
const isActive = (path: string) => path === '/' ? activePath.value === '/' : activePath.value === path || activePath.value.startsWith(path + '/')
const go = (path: string) => { void router.push(path) }
/** 每个导航项的主题色（与 variables.css 的 data-module 色板一致） */
const MODULE_COLORS: Record<string, string> = {
  dashboard: '#6658d9', projects: '#3b7ddd', knowledge: '#1f9d6b',
  snippets: '#d9822b', bugs: '#dc5656', search: '#0e9aa7',
  ai: '#9b51e0', growth: '#d94f8c', settings: '#5a6b8c'
}
const moduleColor = (path: string) => MODULE_COLORS[path.split('/').filter(Boolean)[0] || 'dashboard'] || '#6658d9'

/* ① 流体高亮：水平滑块跟随激活导航项，切换时拉伸+弹性回弹 */
const navEl = ref<HTMLElement | null>(null)
const overviewRef = ref<InstanceType<typeof OverviewLauncher> | null>(null)
const stretching = ref(false)
const indicatorStyle = ref<Record<string, string>>({ transform: 'translateX(0px)', width: '0px' })
let stretchTimer: ReturnType<typeof setTimeout> | null = null

function syncIndicator() {
  const root = navEl.value
  if (!root) return
  const active = root.querySelector('.pill-nav-item.is-active') as HTMLElement | null
  if (!active) return
  stretching.value = true
  indicatorStyle.value = {
    transform: `translateX(${active.offsetLeft}px)`,
    width: `${active.offsetWidth}px`
  }
  if (stretchTimer) clearTimeout(stretchTimer)
  stretchTimer = setTimeout(() => { stretching.value = false }, 380)
}
watch(activePath, () => { void nextTick(syncIndicator); setTimeout(syncIndicator, 60) })
onMounted(() => { void nextTick(syncIndicator); setTimeout(syncIndicator, 60); window.addEventListener('resize', syncIndicator) })
onBeforeUnmount(() => { window.removeEventListener('resize', syncIndicator) })

async function handleCommand(command: string | number | object): Promise<void> {
  if (command === 'settings') {
    await router.push('/settings')
    return
  }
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
  background: var(--devos-color-bg);
}

/* 顶部悬浮液态玻璃胶囊导航（Adam Perlis：a header that's just a small pill） */
.floating-header {
  position: sticky;
  top: 0;
  z-index: 40;
  display: flex;
  justify-content: center;
  padding: 18px 24px 0;
}
.glass-pill {
  display: flex;
  align-items: center;
  gap: 16px;
  max-width: 100%;
  padding: 7px 10px 7px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.74);
  border: 1px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 8px 30px rgba(37, 40, 58, 0.08), 0 1px 2px rgba(37, 40, 58, 0.04),
    inset 0 1px 0 rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
}
.pill-brand {
  display: flex;
  align-items: center;
  gap: 9px;
  padding-right: 12px;
  border-right: 1px solid var(--devos-color-border);
  cursor: pointer;
  flex: none;
}
.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 9px;
  font-size: 15px;
  font-weight: 700;
  color: #ffffff;
  background: var(--mod-accent);
  box-shadow: 0 3px 10px rgba(var(--mod-accent-rgb), 0.32);
}
.brand-name {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.3px;
  color: var(--devos-color-text);
}

.pill-nav {
  position: relative;
  display: flex;
  align-items: center;
  gap: 2px;
  overflow-x: auto;
  scrollbar-width: none;
}
.pill-nav::-webkit-scrollbar { display: none; }

/* ① 流体高亮水平滑块 */
.fluid-pill {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  z-index: 0;
  border-radius: 999px;
  background: var(--mod-accent);
  box-shadow: 0 4px 14px rgba(var(--mod-accent-rgb), 0.32);
  pointer-events: none;
  will-change: transform, width;
  transition:
    transform 520ms cubic-bezier(0.34, 1.56, 0.64, 1),
    width 520ms cubic-bezier(0.34, 1.56, 0.64, 1),
    border-radius 260ms ease;
}
.fluid-pill.is-stretching {
  border-radius: 14px;
  transition:
    transform 340ms cubic-bezier(0.22, 1.4, 0.36, 1),
    width 340ms cubic-bezier(0.22, 1.4, 0.36, 1),
    border-radius 340ms ease;
}

.pill-nav-item {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 36px;
  padding: 0 12px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: var(--devos-color-text-secondary);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition: color 180ms ease;
}
.pill-nav-item:hover { color: var(--item-accent, var(--devos-color-primary)); }
.pill-nav-item.is-active { color: #ffffff; font-weight: 600; }
.pill-icon { font-size: 15px; transition: transform 220ms cubic-bezier(0.34, 1.56, 0.64, 1); }
/* ⑧ 玻璃胶囊图标波浪放大反馈 */
.pill-nav-item:hover .pill-icon { transform: scale(1.18); }

.pill-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-left: 8px;
  border-left: 1px solid var(--devos-color-border);
  flex: none;
}
.overview-btn {
  width: 34px;
  height: 34px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--devos-color-border);
  border-radius: 10px;
  background: var(--devos-color-primary-soft);
  color: var(--mod-accent);
  font-size: 15px;
  cursor: pointer;
  transition: background 180ms ease, border-color 180ms ease;
}
.overview-btn:hover { background: var(--devos-color-primary-light); border-color: var(--mod-accent); }
.user-trigger { display: flex; align-items: center; cursor: pointer; outline: none; }
.user-avatar {
  font-size: 13px;
  font-weight: 600;
  color: #ffffff;
  background: var(--devos-color-primary);
}

.page-content {
  padding: 12px 24px 64px;
}
.content-inner {
  max-width: 1280px;
  margin: 0 auto;
}

@media (max-width: 720px) {
  .pill-brand .brand-name { display: none; }
  .pill-brand { padding-right: 8px; }
  .pill-nav-item span { display: none; }
  .pill-nav-item { padding: 0 10px; }
}
@media (prefers-reduced-motion: reduce) {
  .fluid-pill, .pill-nav-item, .pill-icon { transition-duration: 0.01ms !important; }
}
</style>
