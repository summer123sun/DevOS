<template>
  <div class="dashboard-view">
    <!-- 欢迎区（B 的 Aurora 视觉）：动作走 C 自己的路由与数据流 -->
    <section v-reveal="0" class="welcome glass-mid aurora-edge">
      <div class="welcome-main">
        <div class="welcome-eyebrow"><span class="aurora-dot" />{{ todayLabel }}</div>
        <h1 class="welcome-title">Good morning, <span class="aurora-text">Developer</span>.</h1>
        <p class="welcome-sub">打开 DevOS 就知道今天该做什么，以及自己之前积累了什么。</p>
        <div class="welcome-actions">
          <button v-magnetic="0.22" type="button" class="cta-primary" @click="go('/knowledge')">
            <el-icon><PlusIcon /></el-icon>记录知识
          </button>
          <button v-magnetic="0.18" type="button" class="cta-ghost" @click="go('/projects')">
            查看项目 <el-icon><ArrowRightIcon /></el-icon>
          </button>
          <button v-magnetic="0.18" type="button" class="cta-ghost" @click="overviewRef?.open()">
            <el-icon><GridIcon /></el-icon>一键总览
          </button>
        </div>
      </div>
      <div class="welcome-orb" aria-hidden="true">
        <div class="orb-ring orb-ring-1" />
        <div class="orb-orbit-spin">
          <div class="orb-ring orb-ring-2" />
          <div class="orb-ring orb-ring-3" />
        </div>
        <div class="orb-core">D</div>
      </div>
    </section>

    <!-- 加载中 -->
    <div v-if="loading" class="page-card glass-bg">
      <el-skeleton :rows="8" animated />
    </div>

    <!-- 出错 -->
    <div v-else-if="errorMessage" class="page-card glass-mid">
      <EmptyState title="工作台加载失败" :description="errorMessage" :icon="WarnIcon" action-text="重试" @action="load" />
    </div>

    <template v-else-if="data">
      <!-- 新用户引导 -->
      <div v-if="isNewUser" v-reveal="0" class="page-card glass-mid aurora-edge">
        <EmptyState
          title="从创建第一个项目开始"
          description="项目是所有知识、代码和 Bug 的归集入口；创建项目后可以在其中登记任务与开发日志。"
          :icon="FolderAddIcon"
          action-text="去创建项目"
          guide-section="overview"
          :suggestions="[
            '① 建项目：填名称、技术栈与目标日期',
            '② 写知识：正文支持受限 Markdown，状态选「已发布」才会被搜到',
            '③ 关联内容：在知识详情页把代码片段与 Bug 挂到项目上',
            '④ 重建索引：管理员执行一次索引重建，演示数据即可被检索'
          ]"
          @action="go('/projects')"
        />
      </div>

      <template v-else>
        <!-- 统计卡片 -->
        <div class="stat-grid">
          <div
            v-for="(card, cardIndex) in statCards"
            :key="card.key"
            v-reveal="cardIndex * 60"
            v-spotlight
            class="stat-card glass-mid"
            :class="{ 'is-link': Boolean(card.route || card.anchor) }"
            @click="handleStatClick(card)"
          >
            <div class="stat-icon" :style="{ color: card.color, background: card.bg }">
              <el-icon :size="18"><component :is="card.icon" /></el-icon>
            </div>
            <div class="stat-body">
              <span class="stat-value">{{ card.value }}</span>
              <span class="stat-label">{{ card.label }}</span>
            </div>
            <span v-if="card.route || card.anchor" class="stat-more">查看</span>
          </div>
        </div>

        <div class="board-grid">
          <!-- 最近活动 -->
          <section v-reveal="120" v-spotlight class="page-card glass-mid">
            <header class="card-head">
              <h3 class="card-title">最近活动</h3>
              <span class="card-sub">最近 {{ data.recentActivities.length }} 条</span>
            </header>
            <EmptyState
              v-if="data.recentActivities.length === 0"
              title="暂无动态"
              description="保存知识、登记 Bug 或更新项目后会在这里出现"
              :icon="ClockIcon"
              compact
            />
            <ul v-else class="activity-list">
              <li
                v-for="item in data.recentActivities"
                :key="item.objType + item.objId"
                class="activity-item"
                @click="go(item.route)"
              >
                <span class="type-chip">{{ ACTIVITY_OBJ_LABELS[item.objType] || '资料' }}</span>
                <div class="activity-main">
                  <span class="activity-title">{{ item.title }}</span>
                  <span class="activity-summary">{{ item.summary || '无摘要' }}</span>
                </div>
                <span class="activity-time">{{ item.updatedAt }}</span>
              </li>
            </ul>
          </section>

          <!-- 待办任务 -->
          <section ref="taskSectionEl" v-reveal="180" v-spotlight class="page-card glass-mid">
            <header class="card-head">
              <h3 class="card-title">待办任务</h3>
              <span class="card-sub">按优先级排序</span>
            </header>
            <EmptyState
              v-if="data.todoTasks.length === 0"
              title="没有待办任务"
              description="在项目详情页新增任务后会出现在这里"
              :icon="ListIcon"
              compact
            />
            <ul v-else class="task-list">
              <li v-for="task in data.todoTasks" :key="task.id" class="task-item">
                <span class="badge" :class="TASK_PRIORITY_CLASS[task.priority]">
                  {{ TASK_PRIORITY_LABELS[task.priority] || '低' }}
                </span>
                <div class="task-main">
                  <span class="task-title">{{ task.title }}</span>
                  <span class="task-meta">
                    {{ task.projectName || '未归属项目' }}
                    <template v-if="task.dueDate">· 截止 {{ task.dueDate }}</template>
                    <span v-if="task.overdue" class="overdue">· 已逾期</span>
                  </span>
                </div>
                <el-button
                  size="small"
                  type="primary"
                  plain
                  :loading="changingTaskId === task.id"
                  @click.stop="advanceTask(task)"
                >
                  {{ task.status === 0 ? '开始' : '完成' }}
                </el-button>
              </li>
            </ul>
          </section>

          <!-- 学习目标 -->
          <section v-reveal="240" v-spotlight class="page-card glass-mid">
            <header class="card-head">
              <h3 class="card-title">学习目标</h3>
              <el-button link type="primary" @click="go('/growth')">个人成长</el-button>
            </header>
            <EmptyState
              v-if="data.goals.length === 0"
              title="还没有进行中的目标"
              description="在个人成长页新建目标，之后每次学习记录都会推动进度"
              :icon="TrendIcon"
              compact
              action-text="去设置目标"
              guide-section="growth"
              :suggestions="['写清达成标准与目标日期', '每条学习记录让进度 +10%']"
              @action="go('/growth')"
            />
            <ul v-else class="goal-list">
              <li v-for="goal in data.goals" :key="goal.id" class="goal-item">
                <div class="goal-head">
                  <span class="goal-title">{{ goal.title }}</span>
                  <span class="goal-progress">{{ goal.progress }}%</span>
                </div>
                <el-progress
                  :percentage="goal.progress"
                  :stroke-width="8"
                  :show-text="false"
                  :color="progressColor(goal.progress)"
                />
                <span class="goal-meta">
                  {{ goal.recordCount }} 条记录
                  <template v-if="goal.targetDate">· 目标日期 {{ goal.targetDate }}</template>
                </span>
              </li>
            </ul>
          </section>

          <!-- 常用片段 -->
          <section v-reveal="300" v-spotlight class="page-card glass-mid aurora-edge">
            <header class="card-head">
              <h3 class="card-title">常用代码片段</h3>
              <el-button link type="primary" @click="go('/snippets')">全部代码</el-button>
            </header>
            <EmptyState
              v-if="data.topSnippets.length === 0"
              title="还没有代码片段"
              description="保存常用代码后，复制次数最多的会出现在这里"
              :icon="CodeIcon"
              compact
              guide-section="snippets"
              :suggestions="['按语言与用途打标签', '复制次数就是常用度']"
            />
            <ul v-else class="snippet-list">
              <li v-for="snippet in data.topSnippets" :key="snippet.id" class="snippet-item">
                <div class="snippet-main">
                  <span class="snippet-title">{{ snippet.title }}</span>
                  <span class="snippet-meta">
                    {{ snippet.language }} · 已复制 {{ snippet.copyCount }} 次
                  </span>
                </div>
                <el-button size="small" plain :loading="copyingId === snippet.id" @click="copySnippet(snippet)">
                  复制
                </el-button>
              </li>
            </ul>
          </section>
        </div>
      </template>
    </template>

    <OverviewLauncher ref="overviewRef" />
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, ref, type Component } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  Clock,
  Collection,
  Folder,
  FolderAdd,
  Grid,
  List,
  Plus,
  TrendCharts,
  Tickets,
  Warning
} from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import OverviewLauncher from '@/motion/OverviewLauncher.vue'
import { useRevealFallback } from '@/components/revealFallback'
import {
  ACTIVITY_OBJ_LABELS,
  TASK_PRIORITY_CLASS,
  TASK_PRIORITY_LABELS,
  copySnippetApi,
  getDashboardApi,
  type DashboardSnippet,
  type DashboardTask,
  type DashboardVO
} from '@/api/dashboard'
import { changeTaskStatusApi } from '@/api/project'
import { getErrorMessage } from '@/api/request'

// Aurora 错落浮现兜底：IO 不回调时按视口几何补点亮，避免卡片停在透明态
useRevealFallback()

const ClockIcon = markRaw(Clock)
const ListIcon = markRaw(List)
const TrendIcon = markRaw(TrendCharts)
const CodeIcon = markRaw(Tickets)
const WarnIcon = markRaw(Warning)
const FolderAddIcon = markRaw(FolderAdd)
const PlusIcon = markRaw(Plus)
const ArrowRightIcon = markRaw(ArrowRight)
const GridIcon = markRaw(Grid)

/** 欢迎区「一键总览」使用公共 motion 组件，和 B 的视觉保持一致 */
const overviewRef = ref<InstanceType<typeof OverviewLauncher> | null>(null)

const todayLabel = computed(() => {
  const now = new Date()
  const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][now.getDay()]
  return `${now.getFullYear()} 年 ${now.getMonth() + 1} 月 ${now.getDate()} 日 · ${week}`
})

interface StatCard {
  key: string
  label: string
  value: number
  icon: Component
  color: string
  bg: string
  route?: string
  anchor?: 'tasks'
}

const router = useRouter()

const loading = ref(true)
const errorMessage = ref('')
const data = ref<DashboardVO | null>(null)
const changingTaskId = ref('')
const copyingId = ref('')
const taskSectionEl = ref<HTMLElement | null>(null)

/** 全部指标为 0 且无动态，视为新用户引导态 */
const isNewUser = computed(() => {
  if (!data.value) return false
  const stats = data.value.stats
  const total =
    Number(stats.activeProjectCount) +
    Number(stats.todoTaskCount) +
    Number(stats.knowledgeCount) +
    Number(stats.resolvedBugCount)
  return total === 0 && data.value.recentActivities.length === 0
})

const statCards = computed<StatCard[]>(() => {
  const stats = data.value?.stats
  return [
    {
      key: 'project',
      label: '进行中项目',
      value: Number(stats?.activeProjectCount ?? 0),
      icon: markRaw(Folder),
      color: 'var(--devos-color-primary)',
      bg: 'rgba(var(--mod-accent-rgb), 0.18)',
      // 卡片语义是「进行中」，跳转时带上状态筛选（项目列表读 URL 的 status）
      route: '/projects?status=1'
    },
    {
      key: 'task',
      label: '待办任务',
      value: Number(stats?.todoTaskCount ?? 0),
      icon: markRaw(List),
      color: 'var(--devos-color-warning)',
      bg: 'rgba(245, 185, 92, 0.18)',
      anchor: 'tasks'
    },
    {
      key: 'knowledge',
      label: '知识条目',
      value: Number(stats?.knowledgeCount ?? 0),
      icon: markRaw(Collection),
      color: 'var(--devos-color-success)',
      bg: 'rgba(63, 214, 164, 0.18)',
      route: '/knowledge'
    },
    {
      key: 'bug',
      label: '已解决 Bug',
      value: Number(stats?.resolvedBugCount ?? 0),
      icon: markRaw(Warning),
      color: 'var(--devos-color-danger)',
      bg: 'rgba(244, 116, 132, 0.18)',
      // 卡片语义是「已解决」，Bug 列表同样按 URL 的 status 筛选
      route: '/bugs?status=2'
    }
  ]
})

async function load(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    data.value = await getDashboardApi(true)
  } catch (error) {
    data.value = null
    errorMessage.value = getErrorMessage(error, '工作台加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function go(path: string): void {
  if (!path) return
  void router.push(path)
}

function handleStatClick(card: StatCard): void {
  if (card.route) {
    go(card.route)
    return
  }
  if (card.anchor === 'tasks') {
    taskSectionEl.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  }
}

function progressColor(progress: number): string {
  if (progress >= 100) return 'var(--devos-color-success)'
  if (progress >= 60) return 'var(--devos-color-primary)'
  return 'var(--devos-color-warning)'
}

async function advanceTask(task: DashboardTask): Promise<void> {
  const targetStatus = task.status === 0 ? 1 : 2
  changingTaskId.value = task.id
  try {
    await changeTaskStatusApi(task.id, targetStatus as 1 | 2)
    ElMessage.success(targetStatus === 1 ? '任务已开始' : '任务已完成')
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '任务状态更新失败'))
  } finally {
    changingTaskId.value = ''
  }
}

async function copySnippet(snippet: DashboardSnippet): Promise<void> {
  copyingId.value = snippet.id
  try {
    const result = await copySnippetApi(snippet.id)
    await writeClipboard(result.content)
    ElMessage.success('已复制到剪贴板')
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '复制失败，请到代码页打开该片段'))
  } finally {
    copyingId.value = ''
  }
}

/** 优先用 Clipboard API，失败时退化为临时 textarea 方案 */
async function writeClipboard(text: string): Promise<void> {
  if (navigator.clipboard && window.isSecureContext) {
    await navigator.clipboard.writeText(text)
    return
  }
  const textarea = document.createElement('textarea')
  textarea.value = text
  textarea.style.position = 'fixed'
  textarea.style.opacity = '0'
  document.body.appendChild(textarea)
  textarea.select()
  document.execCommand('copy')
  document.body.removeChild(textarea)
}

onMounted(() => {
  void load()
})
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--devos-content-gap);
}

/* 材质交给全局 .glass-mid，这里只管布局，避免覆盖玻璃背景 */
.stat-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border-radius: var(--devos-radius-card);
}

.stat-card.is-link {
  cursor: pointer;
  transition: box-shadow 0.2s, transform 0.2s, border-color 0.2s;
}

.stat-card.is-link:hover {
  border-color: rgba(var(--mod-accent-rgb), 0.4);
  box-shadow: var(--devos-shadow-pop);
  transform: translateY(-2px);
}

.stat-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 10px;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.14);
}

.stat-body {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.stat-value {
  font-size: 22px;
  font-weight: 600;
  color: var(--devos-color-text);
  text-shadow: 0 0 18px rgba(var(--mod-accent-rgb), 0.35);
}

.stat-label {
  font-size: 12px;
  color: var(--devos-color-text-secondary);
}

.stat-more {
  margin-left: auto;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.board-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--devos-content-gap);
  margin-top: var(--devos-content-gap);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 10px;
  margin-bottom: 8px;
  border-bottom: 1px solid var(--devos-color-border-light);
}

.card-title {
  font-size: 14px;
  font-weight: 600;
}

.card-sub {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

/* 最近活动 */
.activity-list,
.task-list,
.goal-list,
.snippet-list {
  display: flex;
  flex-direction: column;
}

.activity-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  cursor: pointer;
  border-radius: var(--devos-radius-btn);
}

.activity-item:hover {
  background: rgba(var(--mod-accent-rgb), 0.12);
}

.type-chip {
  flex-shrink: 0;
  padding: 0 6px;
  font-size: 11px;
  line-height: 18px;
  color: var(--devos-color-primary);
  background: rgba(var(--mod-accent-rgb), 0.16);
  border-radius: 999px;
}

.activity-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}

.activity-title {
  overflow: hidden;
  font-size: 13px;
  color: var(--devos-color-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 欢迎区（B 的 Aurora 视觉，随 integration/stage3 合入） */
.welcome {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 34px 38px;
  border-radius: 22px;
  overflow: hidden;
}

.welcome-main { position: relative; z-index: 2; max-width: 680px; }
.welcome-eyebrow {
  display: inline-flex; align-items: center; gap: 9px;
  font-size: 12px; color: var(--devos-color-text-secondary);
  margin-bottom: 12px; letter-spacing: 0.3px;
}
.welcome-title { font-size: 34px; font-weight: 700; letter-spacing: -1px; line-height: 1.25; color: #fff; }
.welcome-sub { margin-top: 10px; font-size: 14px; color: var(--devos-color-text-secondary); }
.welcome-actions { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 22px; }
.cta-primary {
  display: inline-flex; align-items: center; gap: 7px;
  height: 38px; padding: 0 18px; border-radius: 10px; border: 1px solid rgba(255, 255, 255, 0.2);
  background: linear-gradient(135deg, #8b7cf8, #6b5cff);
  color: #fff; font-family: inherit; font-size: 13px; font-weight: 600; cursor: pointer;
  box-shadow: 0 8px 22px rgba(139, 124, 248, 0.4), inset 0 1px 0 rgba(255, 255, 255, 0.28);
}
.cta-ghost {
  display: inline-flex; align-items: center; gap: 6px;
  height: 38px; padding: 0 16px; border-radius: 10px;
  border: 1px solid rgba(255, 255, 255, 0.13);
  background: rgba(255, 255, 255, 0.05);
  color: var(--devos-color-text); font-family: inherit; font-size: 13px; cursor: pointer;
  transition: background 180ms ease;
}
.cta-ghost:hover { background: rgba(255, 255, 255, 0.11); }
/* 3D 极光球 */
.welcome-orb { position: relative; width: 180px; height: 180px; flex: none; display: grid; place-items: center; }
.orb-ring { position: absolute; border-radius: 50%; border: 1px solid rgba(139, 124, 248, 0.35); }
/* 静止虚线外圈 */
.orb-ring-1 { inset: 0; border-style: dashed; border-color: rgba(139, 124, 248, 0.3); }
/* 交叉双环：两条细长椭圆固定夹角，同组同速顺时针旋转（与记忆图谱一致） */
.orb-orbit-spin { position: absolute; inset: 0; animation: orb-spin 16s linear infinite; }
.orb-ring-2, .orb-ring-3 {
  top: 50%; left: 50%;
  width: 162px; height: 64px;
  margin: -32px 0 0 -81px;
  border-radius: 50%;
}
.orb-ring-2 { border-color: rgba(116, 180, 255, 0.55); transform: rotate(-24deg); }
.orb-ring-3 { border-color: rgba(192, 132, 252, 0.48); transform: rotate(66deg); }
.orb-core {
  width: 84px; height: 84px; border-radius: 26px;
  display: grid; place-items: center;
  font-size: 38px; font-weight: 700; color: #fff;
  background: linear-gradient(135deg, #9b8cff 0%, #6b5cff 45%, #38bdf8 100%);
  box-shadow: 0 18px 50px rgba(107, 92, 255, 0.55), inset 0 2px 0 rgba(255, 255, 255, 0.4);
  animation: orb-float 3.4s ease-in-out infinite;
}
@keyframes orb-spin { to { transform: rotate(360deg); } }
/* 绕外环中心点对称浮动，上下距离一致 */
@keyframes orb-float {
  0%, 100% { transform: translateY(-8px) rotate(-8deg); }
  50% { transform: translateY(8px) rotate(-8deg); }
}

.activity-summary {
  overflow: hidden;
  font-size: 12px;
  color: var(--devos-color-text-muted);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.activity-time {
  flex-shrink: 0;
  font-size: 11px;
  color: var(--devos-color-text-muted);
}

/* 待办任务 */
.task-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  border-bottom: 1px dashed var(--devos-color-border-light);
}

.task-item:last-child {
  border-bottom: none;
}

.badge {
  flex-shrink: 0;
  padding: 0 6px;
  font-size: 11px;
  line-height: 18px;
  border-radius: 999px;
}

.badge-plain {
  color: var(--devos-color-text-secondary);
  background: rgba(255, 255, 255, 0.08);
}

.badge-info {
  color: var(--devos-color-primary);
  background: rgba(var(--mod-accent-rgb), 0.16);
}

.badge-warning {
  color: var(--devos-color-warning);
  background: rgba(245, 185, 92, 0.16);
}

.badge-danger {
  color: var(--devos-color-danger);
  background: rgba(244, 116, 132, 0.16);
}

.task-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}

.task-title {
  overflow: hidden;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.task-meta {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.overdue {
  color: var(--devos-color-danger);
}

/* 学习目标 */
.goal-item {
  padding: 8px 2px;
  border-bottom: 1px dashed var(--devos-color-border-light);
}

.goal-item:last-child {
  border-bottom: none;
}

.goal-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 4px;
}

.goal-title {
  font-size: 13px;
  font-weight: 600;
}

.goal-progress {
  font-size: 12px;
  color: var(--devos-color-text-secondary);
}

.goal-meta {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

/* 常用片段 */
.snippet-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  border-bottom: 1px dashed var(--devos-color-border-light);
}

.snippet-item:last-child {
  border-bottom: none;
}

.snippet-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}

.snippet-title {
  overflow: hidden;
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.snippet-meta {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .board-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

/* 极窄内容区：统计卡单列，避免标题被逐字挤压换行 */
@media (max-width: 640px) {
  .welcome {
    padding: 24px;
  }

  .welcome-title {
    font-size: 26px;
  }

  .welcome-orb {
    display: none;
  }

  .stat-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .stat-card {
    padding: 12px 14px;
  }

  .activity-item,
  .task-item,
  .snippet-item {
    flex-wrap: wrap;
    row-gap: 4px;
  }

  /* 窄屏下让正文独占一行，避免被标签与时间挤成逐字竖排 */
  .activity-main,
  .task-main {
    flex: 1 1 100%;
    order: 3;
  }

  /* 片段行只有一个小按钮，正文与复制按钮仍同行，标题换行即可 */
  .snippet-main {
    flex: 1 1 auto;
  }

  .activity-title,
  .task-title,
  .snippet-title {
    white-space: normal;
  }

  .activity-time {
    margin-left: auto;
  }

  .task-item .el-button,
  .snippet-item .el-button {
    margin-left: auto;
  }
}

@media (prefers-reduced-motion: reduce) {
  .orb-orbit-spin,
  .orb-core {
    animation: none;
  }
}
</style>
