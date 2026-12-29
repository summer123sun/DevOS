<template>
  <div class="auth-page">
    <!-- 内容层：左品牌 + 右通透磨砂玻璃卡；极光与高清丝带由全局 AuroraBackdrop 统一提供 -->
    <div class="auth-content">
      <section class="auth-brand">
        <div class="brand-top">
          <div class="brand-logo">
            <span class="logo-mark">D</span>
            <span class="logo-name">DevOS</span>
          </div>
          <h1 class="brand-tagline">DevOS</h1>
          <p class="brand-lead">让每一次开发，都成为可复用的<span class="aurora-text">成果</span></p>
          <ul class="brand-features">
            <li v-for="item in features" :key="item.title" class="feature-item">
              <span class="feature-dot" :style="{ background: item.color, boxShadow: `0 0 10px ${item.color}` }" />
              <span>{{ item.title }}</span>
            </li>
          </ul>
        </div>
        <div class="brand-footer">Your Code. Your Knowledge. Your Growth.</div>
      </section>

      <section class="auth-panel">
        <div class="panel-halo" aria-hidden="true" />
        <div ref="cardEl" class="auth-card">
          <div class="card-sheen" aria-hidden="true" />
          <slot />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { markRaw, nextTick, onBeforeUnmount, onMounted, ref, type Component } from 'vue'
import { ChatDotRound, Collection, Search, TrendCharts } from '@element-plus/icons-vue'

interface FeatureItem {
  title: string
  icon: Component
  color: string
}

const features: FeatureItem[] = [
  { title: '沉淀为可复用的技术成果', icon: markRaw(Collection), color: '#6ba4ff' },
  { title: '贯穿项目、知识与代码关联', icon: markRaw(Search), color: '#3fd8e8' },
  { title: 'AI 驱动的个人知识引擎', icon: markRaw(ChatDotRound), color: '#c084fc' },
  { title: '记录并见证持续成长', icon: markRaw(TrendCharts), color: '#f480bd' }
]

/* 登录 / 注册按钮追光：鼠标移动时动态光晕跟随（写入 --mx/--my） */
const cardEl = ref<HTMLElement | null>(null)
let cleanupGlow: (() => void) | null = null

onMounted(async () => {
  await nextTick()
  const btn = cardEl.value?.querySelector('.auth-submit') as HTMLElement | null
  if (!btn) return
  btn.classList.add('btn-spotlight')
  const onMove = (e: MouseEvent) => {
    const rect = btn.getBoundingClientRect()
    btn.style.setProperty('--mx', `${e.clientX - rect.left}px`)
    btn.style.setProperty('--my', `${e.clientY - rect.top}px`)
  }
  const onEnter = () => btn.classList.add('is-spotting')
  const onLeave = () => btn.classList.remove('is-spotting')
  btn.addEventListener('mousemove', onMove)
  btn.addEventListener('mouseenter', onEnter)
  btn.addEventListener('mouseleave', onLeave)
  cleanupGlow = () => {
    btn.removeEventListener('mousemove', onMove)
    btn.removeEventListener('mouseenter', onEnter)
    btn.removeEventListener('mouseleave', onLeave)
  }
})
onBeforeUnmount(() => cleanupGlow?.())
</script>

<style scoped>
.auth-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  background: transparent;
}

.auth-content {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 1360px;
  margin: 0 auto;
  padding: 48px 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 40px;
}

.auth-brand {
  flex: 1 1 48%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: 520px;
  color: #fff;
}
.brand-top { max-width: 500px; }
.brand-logo { display: flex; align-items: center; gap: 12px; margin-bottom: 60px; }
.logo-mark {
  display: inline-flex; align-items: center; justify-content: center;
  width: 42px; height: 42px; border-radius: 13px;
  font-size: 23px; font-weight: 700; color: #fff;
  background: linear-gradient(135deg, #9b8cff, #5b8def);
  box-shadow: 0 10px 28px rgba(107, 92, 255, 0.5), inset 0 1px 0 rgba(255, 255, 255, 0.36);
}
.logo-name { font-size: 25px; font-weight: 700; letter-spacing: 1px; }
.brand-tagline { font-size: 54px; font-weight: 700; letter-spacing: -1.6px; line-height: 1.1; text-shadow: 0 4px 24px rgba(4, 6, 22, 0.5); }
.brand-lead { margin-top: 14px; font-size: 17px; color: rgba(224, 228, 255, 0.86); }
.brand-features { display: flex; flex-direction: column; gap: 14px; margin-top: 48px; }
.feature-item { display: flex; align-items: center; gap: 12px; font-size: 13px; color: rgba(226, 230, 255, 0.86); }
.feature-dot { width: 8px; height: 8px; border-radius: 50%; flex: none; }
.brand-footer { margin-top: 40px; font-size: 11.5px; letter-spacing: 0.6px; color: rgba(255, 255, 255, 0.5); }

/* 通透磨砂玻璃卡 */
.auth-panel { position: relative; flex: 0 0 400px; display: flex; justify-content: center; }
/* 卡片背后柔和暗晕：压住穿过输入框左下角的丝带弧线，外围丝带仍高清 */
.panel-halo {
  position: absolute;
  top: 50%; left: 50%;
  width: 560px; height: 600px;
  transform: translate(-50%, -50%);
  border-radius: 50%;
  background: radial-gradient(ellipse at center, rgba(14, 17, 44, 0.62) 0%, rgba(14, 17, 44, 0.38) 52%, transparent 76%);
  pointer-events: none;
  z-index: 0;
}
.auth-card { z-index: 1;
  position: relative;
  width: 100%;
  max-width: 400px;
  padding: 38px 34px;
  border-radius: 24px;
  overflow: hidden;
  background: linear-gradient(150deg, rgba(255, 255, 255, 0.14), rgba(255, 255, 255, 0.05) 55%, rgba(139, 124, 248, 0.09));
  border: 1px solid rgba(255, 255, 255, 0.28);
  box-shadow:
    0 32px 80px rgba(4, 6, 22, 0.5),
    inset 0 1px 0 rgba(255, 255, 255, 0.45),
    inset 0 -1px 0 rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(36px) saturate(180%);
  -webkit-backdrop-filter: blur(36px) saturate(180%);
}
.card-sheen {
  position: absolute;
  top: 0; left: 0; right: 0; height: 210px;
  background: linear-gradient(125deg, rgba(255, 255, 255, 0.24), rgba(255, 255, 255, 0.06) 38%, transparent 68%);
  pointer-events: none;
  border-radius: inherit;
}

/* 磨砂输入框 */
.auth-card :deep(.el-input__wrapper),
.auth-card :deep(.el-textarea__inner) {
  background: rgba(255, 255, 255, 0.09) !important;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.18) inset !important;
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-radius: 11px;
}
.auth-card :deep(.el-input__wrapper:hover),
.auth-card :deep(.el-textarea__inner:hover) {
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.3) inset !important;
}
.auth-card :deep(.el-input__wrapper.is-focus),
.auth-card :deep(.el-textarea__inner:focus) {
  box-shadow: 0 0 0 1px rgba(167, 152, 255, 0.9) inset, 0 0 0 3px rgba(139, 124, 248, 0.22) !important;
}
.auth-card :deep(.el-input__inner) { color: #fff !important; }
.auth-card :deep(.el-input__inner::placeholder),
.auth-card :deep(.el-textarea__inner::placeholder) { color: rgba(226, 230, 255, 0.55) !important; }
.auth-card :deep(.el-input__prefix) { color: rgba(226, 230, 255, 0.7); }

.auth-card :deep(.auth-head) { margin-bottom: 24px; }
.auth-card :deep(.auth-title) {
  font-size: 28px; font-weight: 700; line-height: 1.35; color: #fff; letter-spacing: -0.4px;
}
.auth-card :deep(.auth-subtitle) {
  margin-top: 7px; font-size: 13px; color: rgba(224, 228, 255, 0.72);
}
.auth-card :deep(.auth-alert) { margin-bottom: 16px; background: rgba(244, 116, 132, 0.14) !important; border-color: rgba(244, 116, 132, 0.3) !important; }
.auth-card :deep(.el-form-item) { margin-bottom: 18px; }
.auth-card :deep(.el-form-item__label) {
  padding-bottom: 6px; font-size: 12.5px; color: rgba(230, 234, 255, 0.85);
}
.auth-card :deep(.auth-submit) {
  position: relative;
  overflow: hidden;
  width: 100%; height: 44px; margin-top: 6px;
  font-size: 14px; font-weight: 600; border-radius: 12px;
  background: linear-gradient(135deg, #9b8cff, #6658d9) !important;
  border: 1px solid rgba(255, 255, 255, 0.22) !important;
  box-shadow: 0 10px 28px rgba(102, 88, 217, 0.5), inset 0 1px 0 rgba(255, 255, 255, 0.3);
  transition: box-shadow 220ms ease, transform 220ms ease;
}
/* 按钮追光：鼠标走到哪里，动态光晕就跟到哪里 */
.auth-card :deep(.auth-submit.btn-spotlight) {
  --mx: 50%;
  --my: 50%;
}
.auth-card :deep(.auth-submit.btn-spotlight::before) {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  opacity: 0;
  background: radial-gradient(
    150px circle at var(--mx) var(--my),
    rgba(255, 255, 255, 0.55),
    rgba(160, 230, 255, 0.28) 42%,
    transparent 72%
  );
  transition: opacity 220ms ease-out;
}
.auth-card :deep(.auth-submit.btn-spotlight.is-spotting::before) { opacity: 1; }
.auth-card :deep(.auth-submit.btn-spotlight:hover) {
  box-shadow: 0 12px 34px rgba(102, 88, 217, 0.62), inset 0 1px 0 rgba(255, 255, 255, 0.4);
}
.auth-card :deep(.auth-submit.btn-spotlight > span) { position: relative; z-index: 1; }
.auth-card :deep(.auth-switch) {
  margin-top: 20px; font-size: 12.5px; text-align: center;
  color: rgba(224, 228, 255, 0.72);
}
.auth-card :deep(.auth-switch a) { font-weight: 600; color: #b8adff; }

@media (max-width: 960px) {
  .auth-brand { display: none; }
  .auth-content { justify-content: center; padding: 24px 16px; }
  .auth-panel { flex: 0 0 auto; width: 100%; }
}
</style>
