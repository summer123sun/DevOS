<template>
  <div class="auth-page">
    <section class="auth-brand">
      <div class="brand-top">
        <div class="brand-logo">
          <span class="logo-mark">D</span>
          <span class="logo-name">DevOS</span>
        </div>
        <h1 class="brand-tagline">面向个人开发者的 AI 原生知识与开发管理工作空间</h1>
        <p class="brand-desc">
          把项目、任务、技术笔记、可复用代码、Bug 排查经验与学习记录集中管理，形成可检索、可关联、可复用的个人数字资产。
        </p>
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
      <div class="brand-footer">DevOS · Developer Operating System</div>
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
  { title: '集中管理', desc: '项目、任务、知识笔记、代码片段与 Bug 经验统一沉淀', icon: markRaw(Collection), color: '#3b7ddd' },
  { title: '统一检索', desc: '跨知识、代码、Bug 的内容关联与快速定位', icon: markRaw(Search), color: '#0e9aa7' },
  { title: 'AI 助手', desc: '基于个人知识库的问答、资料总结与内容归档', icon: markRaw(ChatDotRound), color: '#9b51e0' },
  { title: '成长追踪', desc: '学习目标与投入记录，持续积累个人数字资产', icon: markRaw(TrendCharts), color: '#d94f8c' }
]
</script>

<style scoped>
.auth-page {
  display: flex;
  min-height: 100vh;
  background: var(--devos-color-bg);
}

.auth-brand {
  flex: 1 1 54%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 56px 64px 40px;
  color: #ffffff;
  background:
    radial-gradient(circle at 82% 88%, rgba(139, 124, 246, 0.16), transparent 52%),
    var(--devos-color-sidebar);
}

.brand-top {
  max-width: 520px;
}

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
  width: 40px;
  height: 40px;
  font-size: 22px;
  font-weight: 700;
  color: #ffffff;
  background: var(--devos-color-primary);
  border-radius: 11px;
}

.logo-name {
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 1px;
}

.brand-tagline {
  margin-bottom: 14px;
  font-size: 26px;
  font-weight: 600;
  line-height: 1.45;
  letter-spacing: 0.5px;
}

.brand-desc {
  margin-bottom: 36px;
  font-size: 14px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.78);
}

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
  max-width: 400px;
  padding: 36px 32px;
  background: var(--devos-color-surface);
  border: 1px solid var(--devos-color-border);
  border-radius: var(--devos-radius-card);
  box-shadow: var(--devos-shadow-pop);
}

/* 插槽内容（登录 / 注册表单）共用样式 */
.auth-card :deep(.auth-head) {
  margin-bottom: 20px;
}

.auth-card :deep(.auth-title) {
  font-size: 22px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--devos-color-text);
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
