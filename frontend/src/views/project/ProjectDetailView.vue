<template>
  <div class="project-detail-page">
    <!-- 初始加载中 -->
    <template v-if="pageLoading">
      <div class="detail-top">
        <el-button link :icon="ArrowLeft" @click="goProjectList">返回项目列表</el-button>
      </div>
      <div class="page-card">
        <el-skeleton :rows="7" animated />
      </div>
    </template>

    <!-- 不存在 / 无权 / 加载失败 -->
    <template v-else-if="loadError || !overview">
      <div class="detail-top">
        <el-button link :icon="ArrowLeft" @click="goProjectList">返回项目列表</el-button>
      </div>
      <div class="page-card state-block">
        <el-icon class="state-icon"><WarningFilled /></el-icon>
        <p class="state-title">{{ forbidden ? '无法访问该项目' : '项目详情加载失败' }}</p>
        <p class="state-desc">{{ loadError || '项目不存在或无权访问' }}</p>
        <div class="state-actions">
          <el-button :icon="ArrowLeft" @click="goProjectList">返回项目列表</el-button>
          <el-button v-if="!forbidden" type="primary" :icon="Refresh" @click="loadPage">重试</el-button>
        </div>
      </div>
    </template>

    <!-- 正常内容 -->
    <template v-else>
      <div class="detail-top">
        <el-button link :icon="ArrowLeft" @click="goProjectList">返回项目列表</el-button>
      </div>

      <!-- 项目头部 -->
      <div class="page-card detail-header">
        <div class="header-main">
          <div class="header-title-row">
            <h2 class="detail-title">{{ detail.project.name }}</h2>
            <el-dropdown
              trigger="click"
              :disabled="projectStatusUpdating"
              @command="handleProjectStatusCommand"
            >
              <span
                class="status-pill status-pill-lg"
                :class="`status-${detail.project.status}`"
                role="button"
                tabindex="0"
                title="点击流转项目状态"
              >
                {{ PROJECT_STATUS_LABELS[detail.project.status] }}
                <el-icon class="pill-caret"><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <template v-for="opt in PROJECT_STATUS_OPTIONS" :key="opt.value">
                    <el-dropdown-item
                      v-if="opt.value !== detail.project.status"
                      :command="opt.value"
                      :disabled="!isProjectStatusTransitionAllowed(detail.project.status, opt.value)"
                    >
                      流转为「{{ opt.label }}」
                    </el-dropdown-item>
                  </template>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>

          <p v-if="detail.project.description" class="detail-desc">{{ detail.project.description }}</p>

          <div class="header-meta">
            <div class="meta-row">
              <span class="meta-label">技术栈</span>
              <span v-if="techStackItems.length" class="tech-tags">
                <span v-for="item in techStackItems" :key="item" class="tech-tag">{{ item }}</span>
              </span>
              <span v-else class="meta-empty">未填写</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">仓库地址</span>
              <a
                v-if="detail.project.repoUrl"
                :href="detail.project.repoUrl ?? undefined"
                target="_blank"
                rel="noopener noreferrer"
                class="repo-link"
                :title="detail.project.repoUrl"
              >
                <span class="repo-url-text">{{ detail.project.repoUrl }}</span>
                <el-icon><TopRight /></el-icon>
              </a>
              <span v-else class="meta-empty">未填写</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">开始日期</span>
              <span :class="{ 'meta-empty': !detail.project.startDate }">
                {{ detail.project.startDate || '未设置' }}
              </span>
            </div>
            <div class="meta-row">
              <span class="meta-label">创建时间</span>
              <span>{{ formatDateTime(detail.project.createdAt) }}</span>
            </div>
            <div class="meta-row">
              <span class="meta-label">更新时间</span>
              <span>{{ formatDateTime(detail.project.updatedAt) }}</span>
            </div>
          </div>
        </div>

        <div class="header-actions">
          <el-button type="primary" :icon="Edit" @click="openEditProject">编辑</el-button>
        </div>
      </div>

      <!-- 概览卡片 -->
      <div class="overview-grid">
        <button type="button" class="overview-card overview-card--task" @click="activeTab = 'tasks'">
          <span class="overview-label">任务</span>
          <span class="overview-value">
            {{ detail.openTaskCount }}<span class="overview-total"> / {{ detail.taskCount }}</span>
          </span>
          <span class="overview-sub">未完成 / 总数</span>
        </button>
        <button
          type="button"
          class="overview-card overview-card--knowledge"
          @click="goResource('knowledge')"
        >
          <span class="overview-label">知识</span>
          <span class="overview-value">{{ detail.knowledgeCount }}</span>
          <span class="overview-sub">关联知识条目</span>
        </button>
        <button
          type="button"
          class="overview-card overview-card--snippet"
          @click="goResource('snippet')"
        >
          <span class="overview-label">代码</span>
          <span class="overview-value">{{ detail.snippetCount }}</span>
          <span class="overview-sub">关联代码片段</span>
        </button>
        <button type="button" class="overview-card overview-card--bug" @click="goResource('bug')">
          <span class="overview-label">Bug</span>
          <span class="overview-value">{{ detail.bugCount }}</span>
          <span class="overview-sub">关联 Bug 记录</span>
        </button>
      </div>

      <!-- Tabs -->
      <div class="page-card detail-tabs-card">
        <el-tabs v-model="activeTab" class="detail-tabs">
          <!-- 任务 -->
          <el-tab-pane label="任务" name="tasks">
            <div class="tab-toolbar">
              <div class="toolbar-left">
                <el-select
                  class="mini-select"
                  :model-value="taskQuery.status"
                  placeholder="全部状态"
                  @change="handleTaskStatusFilter"
                >
                  <el-option label="全部状态" value="" />
                  <el-option
                    v-for="opt in TASK_STATUS_OPTIONS"
                    :key="opt.value"
                    :label="opt.label"
                    :value="opt.value"
                  />
                </el-select>
                <el-select
                  class="mini-select"
                  :model-value="taskQuery.priority"
                  placeholder="全部优先级"
                  @change="handleTaskPriorityFilter"
                >
                  <el-option label="全部优先级" value="" />
                  <el-option
                    v-for="opt in TASK_PRIORITY_OPTIONS"
                    :key="opt.value"
                    :label="opt.label"
                    :value="opt.value"
                  />
                </el-select>
                <el-button :icon="Refresh" @click="fetchTasks">刷新</el-button>
              </div>
              <el-button type="primary" :icon="Plus" @click="openCreateTask">新建任务</el-button>
            </div>

            <div v-if="tasksError" class="inline-state">
              <el-icon class="state-icon"><WarningFilled /></el-icon>
              <span class="state-desc">{{ tasksError }}</span>
              <el-button type="primary" size="small" :icon="Refresh" @click="fetchTasks">重试</el-button>
            </div>
            <template v-else>
              <el-table v-loading="tasksLoading" :data="tasks" row-key="id" class="task-table">
                <el-table-column label="任务标题" min-width="200">
                  <template #default="{ row }">
                    <div class="task-title-cell">
                      <span class="task-title-text" :title="row.title">{{ row.title }}</span>
                      <el-tooltip
                        v-if="row.description"
                        :content="row.description"
                        placement="top"
                        :show-after="300"
                      >
                        <span class="task-desc-preview">{{ row.description }}</span>
                      </el-tooltip>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="优先级" width="84">
                  <template #default="{ row }">
                    <span class="priority-pill" :class="`priority-${row.priority}`">
                      {{ TASK_PRIORITY_LABELS[(row as TaskVO).priority] }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="状态" width="92">
                  <template #default="{ row }">
                    <span class="task-status-pill" :class="`task-status-${row.status}`">
                      {{ TASK_STATUS_LABELS[(row as TaskVO).status] }}
                    </span>
                  </template>
                </el-table-column>
                <el-table-column label="截止日期" width="150">
                  <template #default="{ row }">
                    <template v-if="row.dueDate">
                      <span :class="{ 'due-overdue-text': isTaskOverdue(row as TaskVO) }">{{ row.dueDate }}</span>
                      <span v-if="isTaskOverdue(row as TaskVO)" class="overdue-tag">逾期</span>
                    </template>
                    <span v-else class="text-muted">未设置</span>
                  </template>
                </el-table-column>
                <el-table-column label="操作" min-width="236">
                  <template #default="{ row }">
                    <div class="row-actions">
                      <el-button
                        v-for="action in getTaskTransitionActions((row as TaskVO).status)"
                        :key="action.target"
                        link
                        type="primary"
                        size="small"
                        :disabled="taskActionId === row.id"
                        @click="handleTaskStatusChange(row as TaskVO, action.target)"
                      >
                        {{ action.label }}
                      </el-button>
                      <el-button link type="primary" size="small" @click="openEditTask(row as TaskVO)">
                        编辑
                      </el-button>
                      <el-button
                        link
                        type="danger"
                        size="small"
                        :disabled="taskActionId === row.id"
                        @click="handleDeleteTask(row as TaskVO)"
                      >
                        删除
                      </el-button>
                    </div>
                  </template>
                </el-table-column>
                <template #empty>
                  <el-empty description="暂无任务，点击右上角「新建任务」开始规划" :image-size="80" />
                </template>
              </el-table>

              <div v-if="taskTotal > taskQuery.size" class="tab-pagination">
                <el-pagination
                  :current-page="taskQuery.page"
                  :page-size="taskQuery.size"
                  :total="taskTotal"
                  layout="total, prev, pager, next"
                  size="small"
                  background
                  @current-change="handleTaskPageChange"
                />
              </div>
            </template>
          </el-tab-pane>

          <!-- 开发日志 -->
          <el-tab-pane label="开发日志" name="events">
            <div class="tab-toolbar">
              <div class="toolbar-left">
                <span class="toolbar-hint">手工记录可编辑删除，系统自动生成的事件只读</span>
              </div>
              <div class="toolbar-right">
                <el-button :icon="Refresh" @click="fetchEvents">刷新</el-button>
                <el-button type="primary" :icon="EditPen" @click="openCreateEvent">写日志</el-button>
              </div>
            </div>

            <div v-if="eventsError" class="inline-state">
              <el-icon class="state-icon"><WarningFilled /></el-icon>
              <span class="state-desc">{{ eventsError }}</span>
              <el-button type="primary" size="small" :icon="Refresh" @click="fetchEvents">重试</el-button>
            </div>
            <div v-else v-loading="eventsLoading" class="timeline-wrap">
              <el-empty
                v-if="!eventsLoading && events.length === 0"
                description="还没有开发日志，点击「写日志」记录第一条吧"
                :image-size="80"
              />
              <div v-else class="timeline">
                <div v-for="event in events" :key="event.id" class="timeline-item">
                  <span class="timeline-dot" :class="`dot-${event.eventType}`" />
                  <div class="timeline-body">
                    <div class="timeline-head">
                      <span class="timeline-title">{{ event.title }}</span>
                      <span class="event-type-tag" :class="`event-type-${event.eventType}`">
                        {{ EVENT_TYPE_LABELS[event.eventType] }}
                      </span>
                    </div>
                    <div class="timeline-meta">
                      <span>{{ formatDateTime(event.createdAt) }}</span>
                      <span v-if="hasEventRef(event)" class="ref-chip">
                        关联对象：{{ describeEventRef(event) }}
                      </span>
                    </div>
                    <p v-if="event.content" class="timeline-content">{{ event.content }}</p>
                    <div v-if="event.eventType === 0" class="timeline-actions">
                      <el-button link type="primary" size="small" @click="openEditEvent(event)">
                        编辑
                      </el-button>
                      <el-button link type="danger" size="small" @click="handleDeleteEvent(event)">
                        删除
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-if="eventTotal > eventQuery.size" class="tab-pagination">
                <el-pagination
                  :current-page="eventQuery.page"
                  :page-size="eventQuery.size"
                  :total="eventTotal"
                  layout="total, prev, pager, next"
                  size="small"
                  background
                  @current-change="handleEventPageChange"
                />
              </div>
            </div>
          </el-tab-pane>

          <!-- 最近活动 -->
          <el-tab-pane label="最近活动" name="recent">
            <div class="tab-toolbar">
              <div class="toolbar-left">
                <span class="toolbar-hint">展示项目最近 10 条动态（只读）</span>
              </div>
              <div class="toolbar-right">
                <el-button :icon="Refresh" @click="refreshOverviewQuietly">刷新</el-button>
              </div>
            </div>

            <el-empty
              v-if="detail.recentEvents.length === 0"
              description="暂无最近活动"
              :image-size="80"
            />
            <div v-else class="timeline">
              <div v-for="event in detail.recentEvents" :key="event.id" class="timeline-item">
                <span class="timeline-dot" :class="`dot-${event.eventType}`" />
                <div class="timeline-body">
                  <div class="timeline-head">
                    <span class="timeline-title">{{ event.title }}</span>
                    <span class="event-type-tag" :class="`event-type-${event.eventType}`">
                      {{ EVENT_TYPE_LABELS[event.eventType] }}
                    </span>
                  </div>
                  <div class="timeline-meta">
                    <span>{{ formatDateTime(event.createdAt) }}</span>
                    <span v-if="hasEventRef(event)" class="ref-chip">
                      关联对象：{{ describeEventRef(event) }}
                    </span>
                  </div>
                  <p v-if="event.content" class="timeline-content">{{ event.content }}</p>
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>

      <ProjectFormDialog
        v-model="projectDialogVisible"
        :project="editingProject"
        @saved="handleProjectSaved"
      />
      <TaskFormDialog
        v-model="taskDialogVisible"
        :project-id="projectId"
        :task="editingTask"
        @saved="handleTaskSaved"
      />
      <EventFormDialog
        v-model="eventDialogVisible"
        :project-id="projectId"
        :event="editingEvent"
        @saved="handleEventSaved"
      />
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  ArrowLeft,
  Edit,
  EditPen,
  Plus,
  Refresh,
  TopRight,
  WarningFilled
} from '@element-plus/icons-vue'
import {
  EVENT_TYPE_LABELS,
  PROJECT_STATUS_LABELS,
  PROJECT_STATUS_OPTIONS,
  TASK_PRIORITY_LABELS,
  TASK_PRIORITY_OPTIONS,
  TASK_STATUS_LABELS,
  TASK_STATUS_OPTIONS,
  changeTaskStatusApi,
  deleteEventApi,
  deleteTaskApi,
  describeEventRef,
  formatDateTime,
  getProjectOverviewApi,
  getTaskTransitionActions,
  hasEventRef,
  isProjectStatusTransitionAllowed,
  isTaskOverdue,
  isTaskStatusTransitionAllowed,
  listEventsApi,
  listTasksApi,
  splitTechStack,
  updateProjectApi,
  type EventVO,
  type ProjectOverviewVO,
  type ProjectStatus,
  type ProjectVO,
  type TaskListQuery,
  type TaskPriority,
  type TaskStatus,
  type TaskVO
} from '@/api/project'
import { ApiError, getErrorMessage } from '@/api/request'
import ProjectFormDialog from './ProjectFormDialog.vue'
import TaskFormDialog from './TaskFormDialog.vue'
import EventFormDialog from './EventFormDialog.vue'

const route = useRoute()
const router = useRouter()

const projectId = computed(() => {
  const raw = route.params.id
  if (Array.isArray(raw)) return raw[0] ?? ''
  return raw ?? ''
})

const pageLoading = ref(true)
const loadError = ref('')
const forbidden = ref(false)
const overview = ref<ProjectOverviewVO | null>(null)
/** 仅在 overview 非空的内容区域使用，避免模板中反复空值判断 */
const detail = computed<ProjectOverviewVO>(() => overview.value as ProjectOverviewVO)
const activeTab = ref<string>('tasks')

const techStackItems = computed(() =>
  splitTechStack(overview.value?.project.techStack ?? null)
)

/* ---------- 概览加载 ---------- */

async function loadPage(): Promise<void> {
  if (!projectId.value) {
    pageLoading.value = false
    forbidden.value = true
    loadError.value = '项目不存在或无权访问'
    return
  }
  pageLoading.value = true
  loadError.value = ''
  forbidden.value = false
  overview.value = null
  try {
    const data = await getProjectOverviewApi(projectId.value, true)
    overview.value = data
    void fetchTasks()
    void fetchEvents()
  } catch (error) {
    if (error instanceof ApiError && error.code === 40301) {
      forbidden.value = true
      loadError.value = '项目不存在或无权访问'
    } else {
      loadError.value = getErrorMessage(error, '项目详情加载失败，请稍后重试')
    }
  } finally {
    pageLoading.value = false
  }
}

async function refreshOverviewQuietly(): Promise<void> {
  try {
    const data = await getProjectOverviewApi(projectId.value, true)
    overview.value = data
  } catch {
    // 静默刷新失败时保留当前展示，避免打断操作
  }
}

function resetDetailState(): void {
  overview.value = null
  activeTab.value = 'tasks'
  loadError.value = ''
  forbidden.value = false

  tasks.value = []
  taskTotal.value = 0
  tasksError.value = ''
  taskQuery.page = 1
  taskQuery.status = ''
  taskQuery.priority = ''

  events.value = []
  eventTotal.value = 0
  eventsError.value = ''
  eventQuery.page = 1
}

watch(
  () => route.params.id,
  () => {
    if (route.name !== 'project-detail') return
    resetDetailState()
    void loadPage()
  },
  { immediate: true }
)

/* ---------- 导航 ---------- */

function goProjectList(): void {
  void router.push('/projects')
}

type ResourceType = 'knowledge' | 'snippet' | 'bug'

const RESOURCE_PATHS: Record<ResourceType, string> = {
  knowledge: '/knowledge',
  snippet: '/snippets',
  bug: '/bugs'
}

function goResource(type: ResourceType): void {
  void router.push({ path: RESOURCE_PATHS[type], query: { projectId: projectId.value } })
}

/* ---------- 项目状态流转 / 编辑 ---------- */

const projectStatusUpdating = ref(false)
const projectDialogVisible = ref(false)
const editingProject = ref<ProjectVO | null>(null)

async function handleProjectStatusCommand(command: unknown): Promise<void> {
  const project = overview.value?.project
  if (!project) return
  const target = Number(command) as ProjectStatus
  if (!isProjectStatusTransitionAllowed(project.status, target)) return
  if (projectStatusUpdating.value) return

  projectStatusUpdating.value = true
  try {
    await updateProjectApi(project.id, { status: target, version: project.version })
    ElMessage.success(`项目状态已更新为「${PROJECT_STATUS_LABELS[target]}」`)
    await Promise.all([refreshOverviewQuietly(), fetchEvents()])
  } catch (error) {
    if (error instanceof ApiError && error.code === 40901) {
      await refreshOverviewQuietly()
    }
  } finally {
    projectStatusUpdating.value = false
  }
}

function openEditProject(): void {
  if (!overview.value) return
  editingProject.value = overview.value.project
  projectDialogVisible.value = true
}

async function handleProjectSaved(): Promise<void> {
  await refreshOverviewQuietly()
}

/* ---------- 任务 ---------- */

interface TaskQueryState {
  page: number
  size: number
  status: TaskStatus | ''
  priority: TaskPriority | ''
}

const tasks = ref<TaskVO[]>([])
const taskTotal = ref(0)
const tasksLoading = ref(false)
const tasksError = ref('')
const taskActionId = ref('')
const taskQuery = reactive<TaskQueryState>({
  page: 1,
  size: 10,
  status: '',
  priority: ''
})
const taskDialogVisible = ref(false)
const editingTask = ref<TaskVO | null>(null)

let taskSeq = 0

function toTaskStatus(value: unknown): TaskStatus | '' {
  if (value === '' || value === null || value === undefined) return ''
  const num = Number(value)
  return num === 0 || num === 1 || num === 2 || num === 3 ? (num as TaskStatus) : ''
}

function toTaskPriority(value: unknown): TaskPriority | '' {
  if (value === '' || value === null || value === undefined) return ''
  const num = Number(value)
  return num === 0 || num === 1 || num === 2 || num === 3 ? (num as TaskPriority) : ''
}

async function fetchTasks(): Promise<void> {
  if (!projectId.value) return
  const seq = ++taskSeq
  tasksLoading.value = true
  tasksError.value = ''
  try {
    const params: TaskListQuery = {
      page: taskQuery.page,
      size: taskQuery.size
    }
    if (taskQuery.status !== '') params.status = taskQuery.status
    if (taskQuery.priority !== '') params.priority = taskQuery.priority

    const res = await listTasksApi(projectId.value, params)
    if (seq !== taskSeq) return
    tasks.value = res.records ?? []
    taskTotal.value = res.total ?? 0
  } catch (error) {
    if (seq !== taskSeq) return
    tasks.value = []
    taskTotal.value = 0
    tasksError.value = getErrorMessage(error, '任务列表加载失败，请稍后重试')
  } finally {
    if (seq === taskSeq) tasksLoading.value = false
  }
}

function handleTaskStatusFilter(value: unknown): void {
  taskQuery.status = toTaskStatus(value)
  taskQuery.page = 1
  void fetchTasks()
}

function handleTaskPriorityFilter(value: unknown): void {
  taskQuery.priority = toTaskPriority(value)
  taskQuery.page = 1
  void fetchTasks()
}

function handleTaskPageChange(page: number): void {
  if (page === taskQuery.page) return
  taskQuery.page = page
  void fetchTasks()
}

function openCreateTask(): void {
  editingTask.value = null
  taskDialogVisible.value = true
}

function openEditTask(task: TaskVO): void {
  editingTask.value = task
  taskDialogVisible.value = true
}

async function refreshAfterTaskChange(): Promise<void> {
  await Promise.all([fetchTasks(), fetchEvents(), refreshOverviewQuietly()])
}

async function handleTaskSaved(): Promise<void> {
  const wasEdit = Boolean(editingTask.value)
  if (!wasEdit) {
    // 新建后回到无筛选第一页，确保新任务可见
    taskQuery.status = ''
    taskQuery.priority = ''
    taskQuery.page = 1
  }
  await refreshAfterTaskChange()
}

async function handleTaskStatusChange(task: TaskVO, target: TaskStatus): Promise<void> {
  if (!isTaskStatusTransitionAllowed(task.status, target)) return
  if (taskActionId.value) return
  taskActionId.value = task.id
  try {
    await changeTaskStatusApi(task.id, target)
    ElMessage.success(`任务状态已更新为「${TASK_STATUS_LABELS[target]}」`)
    await refreshAfterTaskChange()
  } catch {
    // 拦截器已统一提示（如状态冲突 40901）
  } finally {
    taskActionId.value = ''
  }
}

async function handleDeleteTask(task: TaskVO): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除任务「${task.title}」吗？删除后不可恢复，并会记录一条任务变更日志。`,
      '删除任务',
      {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        confirmButtonClass: 'el-button--danger'
      }
    )
  } catch {
    return
  }

  try {
    await deleteTaskApi(task.id)
    ElMessage.success('任务已删除')
    if (tasks.value.length === 1 && taskQuery.page > 1) {
      taskQuery.page -= 1
    }
    await refreshAfterTaskChange()
  } catch {
    // 拦截器已统一提示
  }
}

/* ---------- 开发日志 ---------- */

const events = ref<EventVO[]>([])
const eventTotal = ref(0)
const eventsLoading = ref(false)
const eventsError = ref('')
const eventQuery = reactive({ page: 1, size: 20 })
const eventDialogVisible = ref(false)
const editingEvent = ref<EventVO | null>(null)

let eventSeq = 0

async function fetchEvents(): Promise<void> {
  if (!projectId.value) return
  const seq = ++eventSeq
  eventsLoading.value = true
  eventsError.value = ''
  try {
    const res = await listEventsApi(projectId.value, {
      page: eventQuery.page,
      size: eventQuery.size
    })
    if (seq !== eventSeq) return
    events.value = res.records ?? []
    eventTotal.value = res.total ?? 0
  } catch (error) {
    if (seq !== eventSeq) return
    events.value = []
    eventTotal.value = 0
    eventsError.value = getErrorMessage(error, '开发日志加载失败，请稍后重试')
  } finally {
    if (seq === eventSeq) eventsLoading.value = false
  }
}

function handleEventPageChange(page: number): void {
  if (page === eventQuery.page) return
  eventQuery.page = page
  void fetchEvents()
}

function openCreateEvent(): void {
  editingEvent.value = null
  eventDialogVisible.value = true
}

function openEditEvent(event: EventVO): void {
  if (event.eventType !== 0) return
  editingEvent.value = event
  eventDialogVisible.value = true
}

async function refreshAfterEventChange(): Promise<void> {
  await Promise.all([fetchEvents(), refreshOverviewQuietly()])
}

async function handleEventSaved(): Promise<void> {
  const wasEdit = Boolean(editingEvent.value)
  if (!wasEdit) {
    eventQuery.page = 1
  }
  await refreshAfterEventChange()
}

async function handleDeleteEvent(event: EventVO): Promise<void> {
  if (event.eventType !== 0) return
  try {
    await ElMessageBox.confirm(`确定删除日志「${event.title}」吗？删除后不可恢复。`, '删除日志', {
      type: 'warning',
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger'
    })
  } catch {
    return
  }

  try {
    await deleteEventApi(projectId.value, event.id)
    ElMessage.success('日志已删除')
    if (events.value.length === 1 && eventQuery.page > 1) {
      eventQuery.page -= 1
    }
    await refreshAfterEventChange()
  } catch {
    // 拦截器已统一提示
  }
}
</script>

<style scoped>
.detail-top {
  margin-bottom: 12px;
}

.detail-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
}

.header-main {
  flex: 1;
  min-width: 0;
}

.header-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.detail-title {
  font-size: 20px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--devos-color-text);
  word-break: break-word;
}

.detail-desc {
  margin-top: 8px;
  color: var(--devos-color-text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
}

.header-meta {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 14px;
}

.meta-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  min-width: 0;
  color: var(--devos-color-text);
}

.meta-label {
  flex: 0 0 64px;
  color: var(--devos-color-text-muted);
}

.meta-empty {
  color: var(--devos-color-text-muted);
}

.tech-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.tech-tag {
  padding: 0 8px;
  font-family: 'Cascadia Code', Consolas, 'Courier New', monospace;
  font-size: 12px;
  line-height: 20px;
  color: var(--devos-color-text-secondary);
  background: var(--devos-color-primary-soft);
  border: 1px solid var(--devos-color-border-light);
  border-radius: var(--devos-radius-sm);
}

.repo-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  max-width: min(560px, 100%);
  min-width: 0;
}

.repo-url-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.header-actions {
  flex: 0 0 auto;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 1px 9px;
  font-size: 12px;
  font-weight: 500;
  line-height: 20px;
  border: 1px solid transparent;
  border-radius: 999px;
  white-space: nowrap;
  cursor: pointer;
  user-select: none;
  transition: filter 0.15s ease;
}

.status-pill:hover {
  filter: brightness(0.97);
}

.status-pill:focus-visible {
  outline: 2px solid var(--devos-color-primary-light);
  outline-offset: 1px;
}

.status-pill-lg {
  padding: 2px 12px;
  font-size: 13px;
  line-height: 22px;
}

.status-0 {
  color: var(--devos-color-text-secondary);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(255, 255, 255, 0.14);
}

.status-1 {
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
  border-color: var(--el-color-primary-light-7);
}

.status-2 {
  color: var(--devos-color-warning);
  background: var(--el-color-warning-light-9);
  border-color: var(--el-color-warning-light-7);
}

.status-3 {
  color: var(--devos-color-text-muted);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(255, 255, 255, 0.14);
}

.pill-caret {
  font-size: 11px;
  opacity: 0.75;
}

/* 概览卡片 */
.overview-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.overview-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
  padding: 16px 18px;
  font: inherit;
  text-align: left;
  background: var(--devos-color-surface);
  border: 1px solid var(--devos-color-border);
  border-radius: var(--devos-radius-card);
  box-shadow: var(--devos-shadow-card);
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.overview-card:hover {
  border-color: var(--el-color-primary-light-7);
  box-shadow: 0 4px 14px rgba(24, 48, 88, 0.08);
}

.overview-card:focus-visible {
  outline: 2px solid var(--devos-color-primary-light);
  outline-offset: 1px;
}

.overview-label {
  color: var(--devos-color-text-secondary);
}

.overview-value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.25;
  color: var(--devos-color-text);
  font-variant-numeric: tabular-nums;
}

.overview-card--task .overview-value {
  color: var(--devos-color-primary);
}

.overview-card--knowledge .overview-value {
  color: var(--devos-color-success);
}

.overview-card--snippet .overview-value {
  color: var(--devos-color-warning);
}

.overview-card--bug .overview-value {
  color: var(--devos-color-danger);
}

.overview-total {
  font-size: 14px;
  font-weight: 500;
  color: var(--devos-color-text-secondary);
}

.overview-sub {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

/* Tabs */
.detail-tabs-card {
  margin-top: 16px;
  padding-top: 8px;
}

.detail-tabs-card :deep(.el-tabs__item) {
  font-size: 14px;
}

.detail-tabs-card :deep(.el-tabs__header) {
  margin-bottom: 16px;
}

.tab-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.toolbar-hint {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.mini-select {
  width: 132px;
}

.state-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 320px;
  padding: 28px 16px;
  text-align: center;
}

.inline-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 32px 16px;
  text-align: center;
}

.state-icon {
  font-size: 40px;
  color: var(--devos-color-danger);
}

.inline-state .state-icon {
  font-size: 32px;
}

.state-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--devos-color-text);
}

.state-desc {
  max-width: 460px;
  color: var(--devos-color-text-secondary);
  word-break: break-word;
}

.state-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 12px;
}

/* 任务表格 */
.task-table {
  width: 100%;
}

.task-title-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.task-title-text {
  font-weight: 600;
  color: var(--devos-color-text);
  word-break: break-word;
}

.task-desc-preview {
  display: block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.priority-pill,
.task-status-pill {
  display: inline-block;
  padding: 1px 9px;
  font-size: 12px;
  font-weight: 500;
  line-height: 20px;
  border: 1px solid transparent;
  border-radius: 999px;
  white-space: nowrap;
}

.priority-0 {
  color: var(--devos-color-text-secondary);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(255, 255, 255, 0.14);
}

.priority-1 {
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
  border-color: var(--el-color-primary-light-7);
}

.priority-2 {
  color: var(--devos-color-warning);
  background: var(--el-color-warning-light-9);
  border-color: var(--el-color-warning-light-7);
}

.priority-3 {
  color: var(--devos-color-danger);
  background: var(--el-color-danger-light-9);
  border-color: var(--el-color-danger-light-7);
}

.task-status-0 {
  color: var(--devos-color-text-secondary);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(255, 255, 255, 0.14);
}

.task-status-1 {
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
  border-color: var(--el-color-primary-light-7);
}

.task-status-2 {
  color: var(--devos-color-success);
  background: var(--el-color-success-light-9);
  border-color: var(--el-color-success-light-7);
}

.task-status-3 {
  color: var(--devos-color-text-muted);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(255, 255, 255, 0.14);
}

.due-overdue-text {
  font-weight: 600;
  color: var(--devos-color-danger);
}

.overdue-tag {
  display: inline-block;
  margin-left: 6px;
  padding: 0 6px;
  font-size: 11px;
  line-height: 18px;
  color: #fff;
  background: var(--devos-color-danger);
  border-radius: 999px;
}

.text-muted {
  color: var(--devos-color-text-muted);
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px 10px;
}

.row-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

/* 时间线 */
.timeline-wrap {
  position: relative;
  min-height: 120px;
}

.timeline {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-left: 18px;
}

.timeline::before {
  content: '';
  position: absolute;
  top: 6px;
  bottom: 6px;
  left: 5px;
  width: 2px;
  background: var(--devos-color-border-light);
}

.timeline-item {
  position: relative;
}

.timeline-dot {
  position: absolute;
  top: 5px;
  left: -18px;
  width: 10px;
  height: 10px;
  border: 2px solid var(--devos-color-surface);
  border-radius: 50%;
  background: var(--devos-color-primary);
  box-shadow: 0 0 0 1px var(--devos-color-border);
}

.dot-0 {
  background: #626782;
}

.dot-1 {
  background: var(--devos-color-primary);
}

.dot-2 {
  background: var(--devos-color-success);
}

.dot-3 {
  background: var(--devos-color-warning);
}

.timeline-body {
  padding: 12px 14px;
  background: var(--devos-color-bg);
  border: 1px solid var(--devos-color-border-light);
  border-radius: 8px;
}

.timeline-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.timeline-title {
  font-weight: 600;
  color: var(--devos-color-text);
  word-break: break-word;
}

.event-type-tag {
  padding: 0 8px;
  font-size: 11px;
  line-height: 18px;
  border: 1px solid transparent;
  border-radius: 999px;
  white-space: nowrap;
}

.event-type-0 {
  color: var(--devos-color-text-secondary);
  background: rgba(255, 255, 255, 0.07);
  border-color: rgba(255, 255, 255, 0.14);
}

.event-type-1 {
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
  border-color: var(--el-color-primary-light-7);
}

.event-type-2 {
  color: var(--devos-color-success);
  background: var(--el-color-success-light-9);
  border-color: var(--el-color-success-light-7);
}

.event-type-3 {
  color: var(--devos-color-warning);
  background: var(--el-color-warning-light-9);
  border-color: var(--el-color-warning-light-7);
}

.timeline-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.ref-chip {
  padding: 0 6px;
  line-height: 18px;
  color: var(--devos-color-text-secondary);
  background: var(--devos-color-surface);
  border: 1px solid var(--devos-color-border);
  border-radius: var(--devos-radius-sm);
}

.timeline-content {
  margin-top: 8px;
  color: var(--devos-color-text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
}

.timeline-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 8px;
}

.timeline-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.tab-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

@media (max-width: 1100px) {
  .overview-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .detail-header {
    flex-direction: column;
  }

  .overview-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
