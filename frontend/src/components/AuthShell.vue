<template>
  <div class="auth-page">
    <section class="auth-brand">
      <div class="brand-aurora" aria-hidden="true">
        <span class="brand-blob b1" />
        <span class="brand-blob b2" />
        <span class="brand-blob b3" />
      </div>
      <div class="brand-top">
        <div class="brand-logo">
          <span class="logo-mark">D</span>
          <span class="logo-name">DevOS</span>
          <span class="logo-tagline-top">Your Code. Your Knowledge. Your Growth.</span>
        </div>
        <h1 class="brand-tagline">让每一次开发，<br />都成为可复用的<span class="aurora-text">成果</span></h1>
        <p class="brand-desc">
          把项目、任务、技术笔记、可复用代码、Bug 排查经验与学习记录集中管理，形成可检索、可关联、可复用的个人数字资产。
        </p>
        <div class="brand-visual" aria-hidden="true">
          <div class="visual-ring vr-1" />
          <div class="visual-ring vr-2" />
          <div class="visual-core">D</div>
        </div>
        <ul class="brand-features">
          <li v-for="item in features" :key="item.title" class="feature-item">
            <el-icon class="feature-icon" :style="{ background: item.color }"><component :is="item.icon" /></el-icon>
            <div class="feature-text">
              <span class="feature-title">{{ item.title }}</span>
              <span class="feature-desc">{{ item.desc }}</span>
            </div>
          </li>
        </ul>
      </div>
      <div class="brand-footer">DevOS · 一个专属开发者的、AI 驱动的个人工作空间</div>
    </section>
    <section class="auth-panel">
      <div class="auth-card">
        <slot />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { markRaw, type Component } from 'vue'
import { ChatDotRound, Collection, Search, TrendCharts } from '@element-plus/icons-vue'

interface FeatureItem {
  title: string
  desc: string
  icon: Component
  color: string
}

// 品牌区特性短语（与项目定位保持一致），图标取各模块主题色
const features: FeatureItem[] = [
  { title: '集中管理', desc: '项目、任务、知识笔记、代码片段与 Bug 经验统一沉淀', icon: markRaw(Collection), color: '#6ba4ff' },
  { title: '统一检索', desc: '跨知识、代码、Bug 的内容关联与快速定位', icon: markRaw(Search), color: '#3fd8e8' },
  { title: 'AI 助手', desc: '基于个人知识库的问答、资料总结与内容归档', icon: markRaw(ChatDotRound), color: '#c084fc' },
  { title: '成长追踪', desc: '学习目标与投入记录，持续积累个人数字资产', icon: markRaw(TrendCharts), color: '#f480bd' }
]
</script>

<style scoped>
.auth-page {
  display: flex;
  min-height: 100vh;
  background: var(--devos-color-bg);
}

.auth-brand {
  position: relative;
  flex: 1 1 54%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 56px 64px 40px;
  color: #ffffff;
  overflow: hidden;
  background:
    radial-gradient(100% 90% at 10% 0%, #1a1648 0%, transparent 55%),
    radial-gradient(90% 80% at 90% 100%, #0d1a3f 0%, transparent 60%),
    linear-gradient(155deg, #0b0e26 0%, #101434 100%);
  border-right: 1px solid rgba(255, 255, 255, 0.08);
}
.brand-aurora { position: absolute; inset: 0; pointer-events: none; }
.brand-blob { position: absolute; border-radius: 50%; filter: blur(80px); opacity: 0.55; }
.brand-blob.b1 { width: 380px; height: 380px; top: -100px; right: -60px; background: radial-gradient(circle, rgba(107, 92, 255, 0.6), transparent 70%); }
.brand-blob.b2 { width: 320px; height: 320px; bottom: 8%; left: -80px; background: radial-gradient(circle, rgba(56, 189, 248, 0.35), transparent 70%); }
.brand-blob.b3 { width: 260px; height: 260px; top: 40%; right: 20%; background: radial-gradient(circle, rgba(192, 107, 255, 0.3), transparent 70%); }

.brand-top { position: relative; z-index: 1; max-width: 540px; }

.brand-logo {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 44px;
}
.logo-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  font-size: 23px;
  font-weight: 700;
  color: #ffffff;
  background: linear-gradient(135deg, #9b8cff, #5b8def);
  border-radius: 13px;
  box-shadow: 0 10px 28px rgba(107, 92, 255, 0.5), inset 0 1px 0 rgba(255, 255, 255, 0.36);
}
.logo-name { font-size: 25px; font-weight: 700; letter-spacing: 1px; }
.logo-tagline-top {
  margin-left: auto; padding: 4px 12px; font-size: 10.5px;
  color: rgba(255, 255, 255, 0.7);
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 999px;
}

.brand-tagline {
  margin-bottom: 14px;
  font-size: 32px;
  font-weight: 700;
  line-height: 1.38;
  letter-spacing: -0.4px;
}

.brand-desc {
  margin-bottom: 28px;
  font-size: 14px;
  line-height: 1.8;
  color: rgba(220, 224, 255, 0.76);
}

/* 3D 极光玻璃图形 */
.brand-visual {
  position: relative;
  width: 110px; height: 110px;
  margin: 0 0 28px;
  display: grid; place-items: center;
}
.visual-ring { position: absolute; border-radius: 50%; border: 1px solid rgba(139, 124, 248, 0.45); }
.vr-1 { inset: 0; border-style: dashed; animation: brand-spin 24s linear infinite; }
.vr-2 { inset: 16px; border-color: rgba(56, 189, 248, 0.5); transform: rotateX(62deg) rotateY(18deg); }
.visual-core {
  width: 56px; height: 56px; border-radius: 18px;
  display: grid; place-items: center;
  font-size: 26px; font-weight: 700; color: #fff;
  background: linear-gradient(135deg, #a496ff, #6b5cff 50%, #38bdf8);
  box-shadow: 0 14px 36px rgba(107, 92, 255, 0.55), inset 0 1px 0 rgba(255, 255, 255, 0.4);
  transform: rotate(-8deg);
}
@keyframes brand-spin { to { transform: rotate(360deg); } }

.brand-features {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.feature-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.feature-icon {
  flex: none;
  width: 34px;
  height: 34px;
  font-size: 18px;
  color: #ffffff;
  border-radius: 9px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.22);
}

.feature-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.feature-title {
  font-size: 14px;
  font-weight: 600;
}

.feature-desc {
  font-size: 12px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.72);
}

.brand-footer {
  margin-top: 32px;
  font-size: 12px;
  letter-spacing: 0.6px;
  color: rgba(255, 255, 255, 0.5);
}

.auth-panel {
  flex: 0 0 46%;
  min-width: 420px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
}

.auth-card {
  width: 100%;
  max-width: 408px;
  padding: 38px 34px;
  background: linear-gradient(150deg, rgba(46, 52, 104, 0.62), rgba(20, 25, 56, 0.56));
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 22px;
  box-shadow: 0 26px 68px rgba(4, 6, 22, 0.56), inset 0 1px 0 rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(28px) saturate(150%);
  -webkit-backdrop-filter: blur(28px) saturate(150%);
}

/* 插槽内容（登录 / 注册表单）共用样式 */
.auth-card :deep(.auth-head) {
  margin-bottom: 20px;
}

.auth-card :deep(.auth-title) {
  font-size: 25px;
  font-weight: 600;
  line-height: 1.4;
  color: #fff;
}

.auth-card :deep(.auth-subtitle) {
  margin-top: 6px;
  font-size: 13px;
  color: var(--devos-color-text-secondary);
}

.auth-card :deep(.auth-alert) {
  margin-bottom: 16px;
}

.auth-card :deep(.auth-submit) {
  width: 100%;
  height: 40px;
  margin-top: 4px;
  font-size: 14px;
  border-radius: var(--devos-radius-btn);
}

.auth-card :deep(.auth-switch) {
  margin-top: 18px;
  font-size: 13px;
  text-align: center;
  color: var(--devos-color-text-secondary);
}

.auth-card :deep(.auth-switch a) {
  font-weight: 500;
  color: var(--devos-color-primary);
}

.auth-card :deep(.el-form-item) {
  margin-bottom: 18px;
}

.auth-card :deep(.el-form-item__label) {
  padding-bottom: 4px;
  font-size: 13px;
  color: var(--devos-color-text-secondary);
}

@media (max-width: 960px) {
  .auth-brand {
    display: none;
  }

  .auth-panel {
    flex: 1 1 100%;
    min-width: 0;
    padding: 24px 16px;
  }
}
</style>
