import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import MainLayout from '@/layouts/MainLayout.vue'
import { pinia } from '@/stores'
import { useUserStore } from '@/stores/user'

declare module 'vue-router' {
  interface RouteMeta {
    /** 页面标题（顶栏与 document.title 使用） */
    title: string
    /** 是否无需登录即可访问 */
    public?: boolean
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/account/LoginView.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('@/views/account/RegisterView.vue'),
    meta: { title: '注册', public: true }
  },
  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '工作台' }
      },
      {
        path: 'projects',
        name: 'projects',
        component: () => import('@/views/project/ProjectListView.vue'),
        meta: { title: '项目' }
      },
      {
        path: 'projects/:id',
        name: 'project-detail',
        component: () => import('@/views/project/ProjectDetailView.vue'),
        meta: { title: '项目详情' }
      },
      {
        path: 'knowledge/:id',
        name: 'knowledge-detail',
        component: () => import('@/views/knowledge/KnowledgeDetailView.vue'),
        meta: { title: '知识详情' }
      },
      {
        path: 'knowledge',
        name: 'knowledge',
        component: () => import('@/views/knowledge/KnowledgeView.vue'),
        meta: { title: '知识' }
      },
      {
        path: 'snippets/:id',
        name: 'snippet-detail',
        component: () => import('@/views/snippet/SnippetDetailView.vue'),
        meta: { title: '代码详情' }
      },
      {
        path: 'snippets',
        name: 'snippets',
        component: () => import('@/views/snippet/SnippetView.vue'),
        meta: { title: '代码' }
      },
      {
        path: 'bugs/:id',
        name: 'bug-detail',
        component: () => import('@/views/bug/BugDetailView.vue'),
        meta: { title: 'Bug 详情' }
      },
      {
        path: 'bugs',
        name: 'bugs',
        component: () => import('@/views/bug/BugView.vue'),
        meta: { title: 'Bug' }
      },
      {
        path: 'search',
        name: 'search',
        component: () => import('@/views/search/SearchView.vue'),
        meta: { title: '全局检索' }
      },
      {
        path: 'ai',
        name: 'ai',
        component: () => import('@/views/ai/AiView.vue'),
        meta: { title: 'AI 助手' }
      },
      {
        path: 'memory-graph',
        name: 'memory-graph',
        component: () => import('@/views/memory/MemoryGraphView.vue'),
        meta: { title: '记忆图谱' }
      },
      {
        path: 'growth',
        name: 'growth',
        component: () => import('@/views/growth/GrowthView.vue'),
        meta: { title: '个人成长' }
      },
      {
        path: 'settings',
        name: 'settings',
        component: () => import('@/views/account/SettingsView.vue'),
        meta: { title: '设置' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

// 全局前置守卫：登录态校验 + 登录/注册页互斥 + 资料懒加载
router.beforeEach(async (to) => {
  const userStore = useUserStore(pinia)

  if (to.meta.title) {
    document.title = `${to.meta.title} · DevOS`
  }

  const isPublic = to.meta.public === true

  // 未登录
  if (!userStore.token) {
    if (isPublic) return true
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  // 已登录访问登录 / 注册页，直接进入工作台
  if (isPublic) {
    return { path: '/dashboard' }
  }

  // 有 token 但 store 中没有用户资料：拉取一次，失败视为凭证失效
  if (!userStore.profile) {
    try {
      await userStore.fetchProfile({ silent: true })
    } catch {
      userStore.clearAuth()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  return true
})

export default router
