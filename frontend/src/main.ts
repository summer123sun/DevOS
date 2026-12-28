import { createApp } from 'vue'
import ElementPlus, { ElMessage } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import '@/assets/styles/variables.css'
import '@/assets/styles/global.css'
import '@/motion/motion.css'
import { installMotionDirectives } from '@/motion/directives'

// 默认浅色模式（雾白 + 靛紫）；dark/css-vars.css 仅预留给辅助深色模式切换
import App from './App.vue'
import router from './router'
import { pinia } from './stores'
import { useUserStore } from './stores/user'
import { setUnauthorizedHandler } from './api/request'

const app = createApp(App)
app.use(pinia)

// 未登录 / 凭证过期统一处理：清理本地登录态并跳转登录页（带 redirect）
setUnauthorizedHandler((hadToken) => {
  const userStore = useUserStore(pinia)
  userStore.clearAuth()

  const current = router.currentRoute.value

  // 已处于登录 / 注册页，或应用初始导航尚未完成（由路由守卫负责跳转）
  if (current.matched.length === 0 || current.path === '/login' || current.path === '/register') {
    return
  }

  // 仅在确实持有 token 时提示一次，避免无 token 场景重复提示
  if (hadToken) {
    ElMessage.warning('登录已过期，请重新登录')
  }

  const redirect = current.fullPath && current.fullPath !== '/' ? current.fullPath : undefined
  router.replace({ path: '/login', query: redirect ? { redirect } : undefined })
})

app.use(router)
app.use(ElementPlus, { locale: zhCn })
installMotionDirectives(app)
app.mount('#app')
