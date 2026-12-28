<template>
  <div class="dash-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">工作台</h2>
        <p class="page-desc">项目概览、知识沉淀与交互体验一览</p>
      </div>
      <button v-magnetic="0.25" type="button" class="dash-cta" @click="overviewRef?.open()">
        <el-icon><Grid /></el-icon><span>一键总览</span>
      </button>
    </div>

    <!-- ⑦ 透视轮播：3D 旋转切换，背景光影同步变化 -->
    <section v-reveal="0" class="page-card dash-section">
      <div class="section-head">
        <h3 class="section-title">能力速览</h3>
        <span class="section-hint">3D 透视轮播 · 光影随切换同步</span>
      </div>
      <PerspectiveCarousel :slides="slides" />
    </section>

    <!-- ② 卡片追光 + ③ 错落浮现 + ⑤ 磁吸按钮 + ④ 原位展开 -->
    <section class="dash-grid">
      <div
        v-for="(card, i) in cards"
        :key="card.id"
        v-reveal="i * 80"
        v-spotlight
        class="page-card dash-card"
      >
        <FlipExpand :title="card.title">
          <div class="card-top">
            <span class="card-icon" :style="{ background: card.tint, color: card.color }">
              <el-icon><component :is="card.icon" /></el-icon>
            </span>
            <span class="card-tag">{{ card.tag }}</span>
          </div>
          <h3 class="card-title">{{ card.title }}</h3>
          <p class="card-desc">{{ card.desc }}</p>
          <div class="card-foot">
            <span class="card-count">{{ card.count }} 条</span>
            <button v-magnetic="0.3" type="button" class="card-btn">
              点击原位展开 ↗
            </button>
          </div>
          <template #expanded>
            <div class="expand-detail">
              <h3>{{ card.title }}</h3>
              <p>{{ card.desc }}</p>
              <div class="expand-metrics">
                <div v-for="m in card.metrics" :key="m.label" class="expand-metric">
                  <span class="em-num">{{ m.value }}</span>
                  <span class="em-label">{{ m.label }}</span>
                </div>
              </div>
              <p class="expand-note">再次点击右上角收起，卡片将丝滑缩回原位（FLIP 原位展开）。</p>
            </div>
          </template>
        </FlipExpand>
      </div>
    </section>

    <!-- ⑤ 磁吸按钮展示条 -->
    <section v-reveal="320" v-spotlight class="page-card dash-section dash-magnet-bar">
      <div>
        <h3 class="section-title">磁吸反馈</h3>
        <p class="section-hint">把鼠标移向按钮，感受弹性追随与回弹</p>
      </div>
      <div class="magnet-row">
        <button v-for="act in actions" :key="act" v-magnetic="0.34" type="button" class="magnet-btn">
          {{ act }}
        </button>
      </div>
    </section>

    <OverviewLauncher ref="overviewRef" />
  </div>
</template>

<script setup lang="ts">
import { markRaw, ref, type Component } from 'vue'
import { Collection, Folder, Grid, Tickets, Warning } from '@element-plus/icons-vue'
import PerspectiveCarousel, { type CarouselSlide } from '@/motion/PerspectiveCarousel.vue'
import FlipExpand from '@/motion/FlipExpand.vue'
import OverviewLauncher from '@/motion/OverviewLauncher.vue'

const slides: CarouselSlide[] = [
  { id: '1', tag: 'DEV BRAIN', title: '技术知识库', desc: '分类、标签与关联项目，沉淀可复用的技术笔记，支持受限 Markdown 渲染。', foot: 'API-16 ~ 21 · 分类树 / 标签 / 索引', glow: 'rgba(102, 88, 217, 0.26)' },
  { id: '2', tag: 'CODE VAULT', title: '代码资产库', desc: '按语言与标签管理可复用片段，一键复制自动计入常用度，深色代码窗预览。', foot: 'API-22 ~ 24 · 语言分组 / 复制计数', glow: 'rgba(139, 124, 246, 0.26)' },
  { id: '3', tag: 'DEBUG LAB', title: 'Bug 经验实验室', desc: '现象—排查—原因—方案四段沉淀，相似历史问题推荐，一键转为知识草稿。', foot: 'API-25 ~ 28 · 状态机 / 相似检索', glow: 'rgba(63, 190, 155, 0.22)' },
  { id: '4', tag: 'AI + MEMORY', title: 'AI 助手与记忆引擎', desc: '基于个人知识库的问答与总结，回答可溯源，统一检索串联全部数字资产。', foot: 'API-29 ~ 34 · 全局检索 / 引用来源', glow: 'rgba(217, 130, 43, 0.22)' }
]

interface DashCard {
  id: string
  title: string
  tag: string
  desc: string
  count: number
  tint: string
  color: string
  icon: Component
  metrics: { label: string; value: string }[]
}
const cards: DashCard[] = [
  {
    id: 'p', title: '项目', tag: 'WORKSPACE', desc: '以项目为中心组织任务、知识、代码与 Bug，形成清晰的开发资料脉络。',
    count: 2, tint: '#eeebff', color: '#6658d9', icon: markRaw(Folder),
    metrics: [{ label: '进行中', value: '2' }, { label: '最近更新', value: '今日' }]
  },
  {
    id: 'k', title: '知识', tag: 'DEV BRAIN', desc: '分类树与标签双维度管理，正文支持安全 Markdown 与代码块。',
    count: 5, tint: '#e8f8f0', color: '#1f9d6b', icon: markRaw(Collection),
    metrics: [{ label: '已发布', value: '3' }, { label: '草稿', value: '2' }]
  },
  {
    id: 's', title: '代码', tag: 'CODE VAULT', desc: '高复用片段收藏，按语言分组，复制即计入常用度。',
    count: 2, tint: '#fdf5eb', color: '#d9822b', icon: markRaw(Tickets),
    metrics: [{ label: 'Java', value: '1' }, { label: 'SQL', value: '1' }]
  },
  {
    id: 'b', title: 'Bug', tag: 'DEBUG LAB', desc: '结构化排错经验，相似问题推荐，解决方案可一键沉淀为知识。',
    count: 1, tint: '#fdf2f2', color: '#dc5656', icon: markRaw(Warning),
    metrics: [{ label: '已解决', value: '1' }, { label: '已沉淀方案', value: '1' }]
  }
]
const actions = ['新建项目', '记录知识', '收藏代码', '登记 Bug']
const overviewRef = ref<InstanceType<typeof OverviewLauncher> | null>(null)
</script>

<style scoped>
.dash-page { display: flex; flex-direction: column; gap: 20px; padding-bottom: 84px; }
.dash-cta {
  display: inline-flex; align-items: center; gap: 6px;
  height: 36px; padding: 0 16px; border-radius: 8px;
  border: 0; background: var(--devos-color-primary); color: #fff;
  font-family: inherit; font-size: 13px; font-weight: 600; cursor: pointer;
  box-shadow: 0 4px 12px rgba(102, 88, 217, 0.32);
}
.dash-section { padding: 20px; }
.section-head { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 16px; }
.section-title { margin: 0; font-size: 16px; font-weight: 600; color: var(--devos-color-text); }
.section-hint { font-size: 12px; color: var(--devos-color-text-muted); }
.dash-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 18px; }
.dash-card { padding: 18px; }
.card-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.card-icon {
  width: 38px; height: 38px; border-radius: 10px;
  display: inline-flex; align-items: center; justify-content: center; font-size: 19px;
}
.card-tag { font-size: 10px; letter-spacing: 1px; color: var(--devos-color-text-muted); }
.card-title { margin: 0 0 6px; font-size: 16px; font-weight: 600; color: var(--devos-color-text); }
.card-desc { margin: 0; font-size: 12.5px; line-height: 1.7; color: var(--devos-color-text-secondary); min-height: 64px; }
.card-foot { display: flex; align-items: center; justify-content: space-between; margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--devos-color-border-light); }
.card-count { font-size: 12px; color: var(--devos-color-text-muted); }
.card-btn { border: 0; background: none; padding: 0; color: var(--devos-color-primary); font-family: inherit; font-size: 12px; font-weight: 600; cursor: pointer; }
.dash-magnet-bar { display: flex; align-items: center; justify-content: space-between; gap: 20px; flex-wrap: wrap; }
.magnet-row { display: flex; gap: 14px; flex-wrap: wrap; }
.magnet-btn {
  padding: 10px 20px; border-radius: 9px;
  border: 1px solid var(--devos-color-primary);
  background: var(--devos-color-primary-soft); color: var(--devos-color-primary);
  font-family: inherit; font-size: 13px; font-weight: 600; cursor: pointer;
}
.expand-detail h3 { margin: 0 0 10px; font-size: 20px; color: var(--devos-color-text); }
.expand-detail p { margin: 0 0 18px; font-size: 14px; line-height: 1.8; color: var(--devos-color-text-secondary); }
.expand-metrics { display: grid; grid-template-columns: repeat(2, 1fr); gap: 14px; margin-bottom: 18px; }
.expand-metric { padding: 16px; border-radius: 10px; background: var(--devos-color-primary-soft); display: flex; flex-direction: column; gap: 4px; }
.em-num { font-size: 24px; font-weight: 600; color: var(--devos-color-primary); }
.em-label { font-size: 12px; color: var(--devos-color-text-secondary); }
.expand-note { font-size: 12px !important; color: var(--devos-color-text-muted) !important; }
</style>
