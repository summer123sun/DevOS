<template>
  <div class="auth-page">
    <!-- 统一深空极光背景层（无左右硬分割） -->
    <div class="auth-aurora" aria-hidden="true">
      <span class="aurora-blob ab-1" />
      <span class="aurora-blob ab-2" />
      <span class="aurora-blob ab-3" />
      <span class="aurora-blob ab-4" />
      <div class="aurora-mesh" />
      <!-- 3D 玻璃丝带：半透明扭转流体雕塑 -->
      <svg class="ribbon" viewBox="0 0 900 700" preserveAspectRatio="xMidYMid slice">
        <defs>
          <linearGradient id="ribbonGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stop-color="#9b8cff" stop-opacity="0.55" />
            <stop offset="40%" stop-color="#4f8bff" stop-opacity="0.32" />
            <stop offset="75%" stop-color="#38bdf8" stop-opacity="0.5" />
            <stop offset="100%" stop-color="#a78bfa" stop-opacity="0.3" />
          </linearGradient>
          <linearGradient id="ribbonEdge" x1="0%" y1="0%" x2="100%" y2="0%">
            <stop offset="0%" stop-color="#ffffff" stop-opacity="0.08" />
            <stop offset="35%" stop-color="#bcd6ff" stop-opacity="0.85" />
            <stop offset="65%" stop-color="#ffffff" stop-opacity="0.6" />
            <stop offset="100%" stop-color="#ffffff" stop-opacity="0.05" />
          </linearGradient>
          <filter id="ribbonBlur"><feGaussianBlur stdDeviation="22" /></filter>
        </defs>
        <g class="ribbon-float">
          <!-- 柔和光晕底层 -->
          <path d="M120 470 C 260 200, 420 560, 560 300 S 820 120, 900 260" fill="none" stroke="url(#ribbonGrad)" stroke-width="100" stroke-linecap="round" opacity="0.3" filter="url(#ribbonBlur)" />
          <!-- 主玻璃带（半透明） -->
          <path d="M120 470 C 260 200, 420 560, 560 300 S 820 120, 900 260" fill="none" stroke="url(#ribbonGrad)" stroke-width="58" stroke-linecap="round" opacity="0.55" />
          <!-- 亮蓝玻璃高光边 -->
          <path d="M120 470 C 260 200, 420 560, 560 300 S 820 120, 900 260" fill="none" stroke="url(#ribbonEdge)" stroke-width="3" stroke-linecap="round" opacity="0.75" />
          <!-- 交错第二条 -->
          <path d="M180 250 C 340 480, 480 140, 640 420 S 840 500, 920 360" fill="none" stroke="url(#ribbonGrad)" stroke-width="36" stroke-linecap="round" opacity="0.42" />
          <path d="M180 250 C 340 480, 480 140, 640 420 S 840 500, 920 360" fill="none" stroke="url(#ribbonEdge)" stroke-width="2.5" stroke-linecap="round" opacity="0.6" />
        </g>
      </svg>
    </div>

    <!-- 内容层：左品牌 + 右玻璃卡 -->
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
        <div class="auth-card">
          <div class="card-sheen" aria-hidden="true" />
          <slot />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { markRaw, type Component } from 'vue'
import { ChatDotRound, Collection, Search, TrendCharts } from '@element-plus/icons-vue'

interface FeatureItem {
  title: string
  icon: Component
  color: string
}

// 品牌区特性短语（与项目定位保持一致），图标取各模块主题色
const features: FeatureItem[] = [
  { title: '沉淀为可复用的技术成果', icon: markRaw(Collection), color: '#6ba4ff' },
  { title: '贯穿项目、知识与代码关联', icon: markRaw(Search), color: '#3fd8e8' },
  { title: 'AI 驱动的个人知识引擎', icon: markRaw(ChatDotRound), color: '#c084fc' },
  { title: '记录并见证持续成长', icon: markRaw(TrendCharts), color: '#f480bd' }
]
</script>

<style scoped>
.auth-page {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  overflow: hidden;
  background: #080b1c;
}

/* ---------- 统一极光背景 + 3D 玻璃丝带 ---------- */
.auth-aurora { position: absolute; inset: 0; overflow: hidden; pointer-events: none; }
.auth-aurora::before {
  content: '';
  position: absolute; inset: 0;
  background:
    radial-gradient(90% 80% at 12% 10%, #1b1650 0%, transparent 55%),
    radial-gradient(80% 70% at 92% 88%, #0d1d45 0%, transparent 60%),
    linear-gradient(155deg, #080b1c 0%, #0c1030 50%, #090c22 100%);
}
.aurora-blob { position: absolute; border-radius: 50%; filter: blur(90px); opacity: 0.55; }
.ab-1 { width: 520px; height: 520px; top: -160px; left: 22%; background: radial-gradient(circle, rgba(107, 92, 255, 0.6), transparent 70%); }
.ab-2 { width: 460px; height: 460px; bottom: -140px; right: 6%; background: radial-gradient(circle, rgba(56, 189, 248, 0.4), transparent 70%); }
.ab-3 { width: 380px; height: 380px; top: 30%; left: -100px; background: radial-gradient(circle, rgba(192, 107, 255, 0.35), transparent 70%); }
.ab-4 { width: 320px; height: 320px; bottom: 18%; left: 42%; background: radial-gradient(circle, rgba(244, 114, 182, 0.22), transparent 70%); }
.aurora-mesh {
  position: absolute; inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.02) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.02) 1px, transparent 1px);
  background-size: 48px 48px;
  mask-image: radial-gradient(ellipse 80% 80% at 50% 50%, #000 10%, transparent 100%);
  -webkit-mask-image: radial-gradient(ellipse 80% 80% at 50% 50%, #000 10%, transparent 100%);
}
.ribbon {
  position: absolute;
  left: 8%; top: 50%;
  width: 78%; height: 90%;
  transform: translateY(-50%);
  opacity: 0.9;
}
.ribbon-float { animation: ribbon-breathe 18s ease-in-out infinite alternate; transform-origin: center; }
@keyframes ribbon-breathe {
  from { transform: translate3d(0, 0, 0) rotate(-2deg) scale(1); }
  to   { transform: translate3d(18px, -16px, 0) rotate(2deg) scale(1.04); }
}

/* ---------- 内容层 ---------- */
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
.brand-tagline { font-size: 54px; font-weight: 700; letter-spacing: -1.6px; line-height: 1.1; }
.brand-lead { margin-top: 14px; font-size: 17px; color: rgba(224, 228, 255, 0.82); }
.brand-features { display: flex; flex-direction: column; gap: 14px; margin-top: 48px; }
.feature-item { display: flex; align-items: center; gap: 12px; font-size: 13px; color: rgba(226, 230, 255, 0.82); }
.feature-dot { width: 8px; height: 8px; border-radius: 50%; flex: none; }
.brand-footer { margin-top: 40px; font-size: 11.5px; letter-spacing: 0.6px; color: rgba(255, 255, 255, 0.42); }

/* ---------- 真正通透的前景磨砂玻璃卡 ---------- */
.auth-panel { flex: 0 0 400px; display: flex; justify-content: center; }
.auth-card {
  position: relative;
  width: 100%;
  max-width: 400px;
  padding: 38px 34px;
  border-radius: 24px;
  overflow: hidden;
  background: linear-gradient(150deg, rgba(255, 255, 255, 0.13), rgba(255, 255, 255, 0.05) 55%, rgba(139, 124, 248, 0.08));
  border: 1px solid rgba(255, 255, 255, 0.26);
  box-shadow:
    0 32px 80px rgba(4, 6, 22, 0.5),
    inset 0 1px 0 rgba(255, 255, 255, 0.42),
    inset 0 -1px 0 rgba(255, 255, 255, 0.08);
  backdrop-filter: blur(36px) saturate(180%);
  -webkit-backdrop-filter: blur(36px) saturate(180%);
}
/* 卡片顶部斜向高光反射 */
.card-sheen {
  position: absolute;
  top: 0; left: 0; right: 0; height: 210px;
  background: linear-gradient(125deg, rgba(255, 255, 255, 0.24), rgba(255, 255, 255, 0.06) 38%, transparent 68%);
  pointer-events: none;
  border-radius: inherit;
}

/* 输入框：半透明磨砂玻璃（覆盖全局 aurora.css 的深色输入） */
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

/* 插槽表单共用样式 */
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
  width: 100%; height: 44px; margin-top: 6px;
  font-size: 14px; font-weight: 600; border-radius: 12px;
  background: linear-gradient(135deg, #9b8cff, #6658d9) !important;
  border: 1px solid rgba(255, 255, 255, 0.22) !important;
  box-shadow: 0 10px 28px rgba(102, 88, 217, 0.5), inset 0 1px 0 rgba(255, 255, 255, 0.3);
}
.auth-card :deep(.auth-switch) {
  margin-top: 20px; font-size: 12.5px; text-align: center;
  color: rgba(224, 228, 255, 0.72);
}
.auth-card :deep(.auth-switch a) { font-weight: 600; color: #b8adff; }

@media (max-width: 960px) {
  .auth-brand { display: none; }
  .auth-content { justify-content: center; padding: 24px 16px; }
  .auth-panel { flex: 0 0 auto; width: 100%; }
  .ribbon { opacity: 0.5; }
}
@media (prefers-reduced-motion: reduce) {
  .ribbon-float { animation: none; }
}
</style>
