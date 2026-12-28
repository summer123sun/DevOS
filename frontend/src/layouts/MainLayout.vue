<template>
  <div class="main-layout">
    <aside class="sidebar">
      <div class="sidebar-brand">
        <span class="brand-mark">D</span>
        <div class="brand-text">
          <span class="brand-name">DevOS</span>
          <span class="brand-sub">开发者工作空间</span>
        </div>
      </div>

      <el-menu class="sidebar-menu" :default-active="activePath" router>
        <el-menu-item v-for="item in navItems" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">v0.1 · 课程设计</div>
    </aside>

    <div class="layout-body">
      <header class="topbar">
        <div class="topbar-title">{{ pageTitle }}</div>

        <el-dropdown trigger="click" @command="handleCommand">
          <div class="user-trigger">
            <el-avatar :size="28" :src="userStore.profile?.avatarUrl || undefined" class="user-avatar">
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
      </header>

      <main class="page-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, type Component } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowDown,
  ChatDotRound,
  Collection,
  Folder,
  Odometer,
  Search,
  Setting,
  SwitchButton,
  Tickets,
  TrendCharts,
  Warning
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

interface NavItem {
  path: string
  title: string
  icon: Component
}

// 侧栏导航固定顺序：工作台、项目、知识、代码、Bug、全局检索、AI 助手、个人成长、设置
const navItems: NavItem[] = [
  { path: '/dashboard', title: '工作台', icon: markRaw(Odometer) },
  { path: '/projects', title: '项目', icon: markRaw(Folder) },
  { path: '/knowledge', title: '知识', icon: markRaw(Collection) },
  { path: '/snippets', title: '代码', icon: markRaw(Tickets) },
  { path: '/bugs', title: 'Bug', icon: markRaw(Warning) },
  { path: '/search', title: '全局检索', icon: markRaw(Search) },
  { path: '/ai', title: 'AI 助手', icon: markRaw(ChatDotRound) },
  { path: '/growth', title: '个人成长', icon: markRaw(TrendCharts) },
  { path: '/settings', title: '设置', icon: markRaw(Setting) }
]

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activePath = computed(() => route.path)
const pageTitle = computed(() => (typeof route.meta.title === 'string' ? route.meta.title : 'DevOS'))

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

.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  z-index: 20;
  display: flex;
  flex-direction: column;
  width: var(--devos-sidebar-width);
  background: var(--devos-color-sidebar);
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: var(--devos-header-height);
  padding: 0 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
}

.brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  font-size: 17px;
  font-weight: 700;
  color: #ffffff;
  background: var(--devos-color-primary);
  border-radius: 9px;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.6px;
  color: var(--devos-color-sidebar-text-strong);
}

.brand-sub {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.48);
}

.sidebar-menu {
  flex: 1;
  padding: 12px 0;
  overflow-y: auto;
  border-right: none;
  background: transparent;
  --el-menu-bg-color: transparent;
  --el-menu-text-color: var(--devos-color-sidebar-text);
  --el-menu-hover-bg-color: rgba(255, 255, 255, 0.07);
  --el-menu-active-color: #ffffff;
  --el-menu-item-height: 42px;
  transition: color 180ms ease-out;
}

.sidebar-menu :deep(.el-menu-item) {
  height: 42px;
  margin: 2px 12px;
  line-height: 42px;
  font-size: 13px;
  border-radius: var(--devos-radius-btn);
  transition: background-color 180ms ease-out, color 180ms ease-out;
}

.sidebar-menu :deep(.el-menu-item .el-icon) {
  font-size: 16px;
}

.sidebar-menu :deep(.el-menu-item:hover) {
  color: var(--devos-color-sidebar-text-strong);
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  font-weight: 600;
  color: #ffffff;
  background: var(--devos-color-primary);
  box-shadow: 0 4px 12px rgba(102, 88, 217, 0.32);
}

.sidebar-footer {
  padding: 12px 18px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.38);
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}

.layout-body {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  margin-left: var(--devos-sidebar-width);
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: var(--devos-header-height);
  padding: 0 var(--devos-space-lg);
  background: var(--devos-color-surface);
  border-bottom: 1px solid var(--devos-color-border);
}

.topbar-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--devos-color-text);
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 36px;
  padding: 0 10px;
  cursor: pointer;
  border-radius: var(--devos-radius-btn);
  outline: none;
  transition: background-color 0.2s;
}

.user-trigger:hover {
  background: var(--devos-color-primary-soft);
}

.user-avatar {
  font-size: 13px;
  font-weight: 600;
  color: #ffffff;
  background: var(--devos-color-primary);
}

.user-name {
  max-width: 140px;
  overflow: hidden;
  font-size: 13px;
  color: var(--devos-color-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-arrow {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.page-content {
  flex: 1;
  padding: var(--devos-content-gap);
}

@media (max-width: 860px) {
  .sidebar {
    width: 64px;
  }

  .brand-text,
  .brand-sub,
  .sidebar-footer,
  .sidebar-menu :deep(.el-menu-item span) {
    display: none;
  }

  .sidebar-brand {
    justify-content: center;
    padding: 0;
  }

  .layout-body {
    margin-left: 64px;
  }
}
</style>
