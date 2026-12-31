<template>
  <div class="project-list-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">项目</h2>
        <p class="page-desc">管理项目资料、任务与开发日志</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreateDialog">新建项目</el-button>
    </div>

    <div class="page-card list-card">
      <!-- 筛选栏 -->
      <div class="filter-bar">
        <el-input
          v-model="keywordInput"
          class="filter-keyword"
          placeholder="按项目名称搜索"
          clearable
          :prefix-icon="Search"
          @input="handleKeywordInput"
          @clear="handleKeywordClear"
        />
        <el-select
          class="filter-select"
          :model-value="filters.status"
          placeholder="全部状态"
          @change="handleStatusChange"
        >
          <el-option label="全部状态" value="" />
          <el-option
            v-for="opt in PROJECT_STATUS_OPTIONS"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
        <el-select
          class="filter-select filter-sort"
          :model-value="filters.sort"
          placeholder="排序方式"
          @change="handleSortChange"
        >
          <el-option
            v-for="opt in PROJECT_SORT_OPTIONS"
            :key="opt.value"
            :label="opt.label"
            :value="opt.value"
          />
        </el-select>
      </div>

      <!-- 加载中 -->
      <div v-if="loading" class="list-skeleton">
        <el-skeleton :rows="6" animated />
      </div>

      <!-- 出错 -->
      <div v-else-if="errorMessage" class="state-block">
        <el-icon class="state-icon"><WarningFilled /></el-icon>
        <p class="state-title">项目列表加载失败</p>
        <p class="state-desc">{{ errorMessage }}</p>
        <el-button type="primary" :icon="Refresh" @click="fetchList">重试</el-button>
      </div>

      <!-- 空数据 -->
      <div v-else-if="list.length === 0" class="state-block state-empty">
        <EmptyState
          :title="isFiltered ? '没有符合条件的项目' : '还没有项目，从创建第一个项目开始吧'"
          :icon="Folder"
          action-text="创建第一个项目"
          guide-section="projects"
          :suggestions="[
            '项目状态按 规划中 → 进行中 → 维护中 → 已归档 单向流转',
            '在项目详情里登记任务与开发日志',
            '关联知识后，本页的「关联内容」计数会立刻更新'
          ]"
          @action="openCreateDialog"
        >
          <el-button v-if="isFiltered" @click="resetFilters">清空筛选</el-button>
        </EmptyState>
      </div>

      <!-- 数据列表 -->
      <template v-else>
        <el-table :data="list" row-key="id" class="project-table">
          <el-table-column label="项目名称" min-width="170">
            <template #default="{ row }">
              <button
                type="button"
                class="project-name-link"
                :title="row.name"
                @click="goDetail(row.id)"
              >
                {{ row.name }}
              </button>
            </template>
          </el-table-column>

          <el-table-column label="技术栈" min-width="170">
            <template #default="{ row }">
              <el-tooltip
                v-if="row.techStack"
                :content="row.techStack"
                placement="top"
                :show-after="300"
              >
                <span class="tech-stack-text">{{ row.techStack }}</span>
              </el-tooltip>
              <span v-else class="text-muted">—</span>
            </template>
          </el-table-column>

          <el-table-column label="状态" width="128">
            <template #default="{ row }">
              <el-dropdown
                trigger="click"
                :disabled="statusUpdatingId === row.id"
                @command="handleStatusCommand(row as ProjectVO, $event)"
              >
                <span
                  class="status-pill"
                  :class="`status-${row.status}`"
                  role="button"
                  tabindex="0"
                  title="点击流转项目状态"
                >
                  {{ PROJECT_STATUS_LABELS[(row as ProjectVO).status] }}
                  <el-icon class="pill-caret"><ArrowDown /></el-icon>
                </span>
                <template #dropdown>
                  <el-dropdown-menu>
                    <template v-for="opt in PROJECT_STATUS_OPTIONS" :key="opt.value">
                      <el-dropdown-item
                        v-if="opt.value !== row.status"
                        :command="opt.value"
                        :disabled="!isProjectStatusTransitionAllowed((row as ProjectVO).status, opt.value)"
                      >
                        流转为「{{ opt.label }}」
                      </el-dropdown-item>
                    </template>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </el-table-column>

          <el-table-column label="关联内容" min-width="196">
            <template #default="{ row }">
              <div class="metric-badges">
                <button
                  type="button"
                  class="metric-badge"
                  title="查看关联知识"
                  @click="goMetric(row.id, 'knowledge')"
                >
                  知识 <span class="metric-num">{{ row.knowledgeCount ?? 0 }}</span>
                </button>
                <button
                  type="button"
                  class="metric-badge"
                  title="查看关联代码"
                  @click="goMetric(row.id, 'snippet')"
                >
                  代码 <span class="metric-num">{{ row.snippetCount ?? 0 }}</span>
                </button>
                <button
                  type="button"
                  class="metric-badge"
                  title="查看关联 Bug"
                  @click="goMetric(row.id, 'bug')"
                >
                  Bug <span class="metric-num">{{ row.bugCount ?? 0 }}</span>
                </button>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="最近活跃时间" width="168">
            <template #default="{ row }">
              <span class="time-text">{{ formatDateTime(row.lastActiveAt || row.createdAt) }}</span>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="146">
            <template #default="{ row }">
              <div class="row-actions">
                <el-button link type="primary" size="small" @click="goDetail(row.id)">查看</el-button>
                <el-button link type="primary" size="small" @click="openEditDialog(row as ProjectVO)">编辑</el-button>
                <el-button link type="danger" size="small" @click="handleDelete(row as ProjectVO)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <div class="list-pagination">
          <el-pagination
            :current-page="pagination.page"
            :page-size="pagination.size"
            :page-sizes="[10, 20, 50]"
            :total="total"
            layout="total, sizes, prev, pager, next, jumper"
            background
            @current-change="handlePageChange"
            @size-change="handleSizeChange"
          />
        </div>
      </template>
    </div>

    <ProjectFormDialog
      v-model="dialogVisible"
      :project="editingProject"
      @saved="handleProjectSaved"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Folder, Plus, Refresh, Search, WarningFilled } from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  DEFAULT_PROJECT_SORT,
  PROJECT_SORT_OPTIONS,
  PROJECT_STATUS_LABELS,
  PROJECT_STATUS_OPTIONS,
  deleteProjectApi,
  formatDateTime,
  isProjectStatusTransitionAllowed,
  listProjectsApi,
  updateProjectApi,
  type ProjectListQuery,
  type ProjectSort,
  type ProjectStatus,
  type ProjectVO
} from '@/api/project'
import { ApiError, getErrorMessage } from '@/api/request'
import ProjectFormDialog from './ProjectFormDialog.vue'

const route = useRoute()
const router = useRouter()

interface FilterState {
  keyword: string
  status: ProjectStatus | ''
  sort: ProjectSort
  page: number
  size: number
}

const PAGE_SIZES = [10, 20, 50]
const DEFAULT_SIZE = 10

const filters = reactive<Pick<FilterState, 'keyword' | 'status' | 'sort'>>({
  keyword: '',
  status: '',
  sort: DEFAULT_PROJECT_SORT
})
const pagination = reactive<Pick<FilterState, 'page' | 'size'>>({
  page: 1,
  size: DEFAULT_SIZE
})
const keywordInput = ref('')

const loading = ref(false)
const errorMessage = ref('')
const list = ref<ProjectVO[]>([])
const total = ref(0)

const dialogVisible = ref(false)
const editingProject = ref<ProjectVO | null>(null)
const statusUpdatingId = ref('')

let keywordTimer: ReturnType<typeof setTimeout> | null = null
let fetchSeq = 0

const isFiltered = computed(() => filters.keyword !== '' || filters.status !== '')

/* ---------- URL query 解析与同步 ---------- */

function queryString(value: unknown): string {
  if (Array.isArray(value)) {
    const first = value[0]
    return typeof first === 'string' ? first : ''
  }
  return typeof value === 'string' ? value : ''
}

function parseStatus(raw: unknown): ProjectStatus | '' {
  if (raw === 0 || raw === 1 || raw === 2 || raw === 3) return raw
  const text = typeof raw === 'string' ? raw.trim() : ''
  if (text === '0' || text === '1' || text === '2' || text === '3') {
    return Number(text) as ProjectStatus
  }
  return ''
}

function parseSort(raw: unknown): ProjectSort {
  const text = typeof raw === 'string' ? raw : ''
  const matched = PROJECT_SORT_OPTIONS.some((opt) => opt.value === text)
  return matched ? (text as ProjectSort) : DEFAULT_PROJECT_SORT
}

function parsePage(raw: unknown): number {
  const text = queryString(raw)
  if (!text) return 1
  const num = Number(text)
  return Number.isInteger(num) && num >= 1 ? num : 1
}

function parseSize(raw: unknown): number {
  const num = Number(queryString(raw))
  return PAGE_SIZES.includes(num) ? num : DEFAULT_SIZE
}

function syncFromRoute(): void {
  const q = route.query
  filters.keyword = queryString(q.keyword).trim()
  filters.status = parseStatus(queryString(q.status))
  filters.sort = parseSort(queryString(q.sort))
  pagination.page = parsePage(q.page)
  pagination.size = parseSize(q.size)
  keywordInput.value = filters.keyword
}

function currentState(): FilterState {
  return {
    keyword: filters.keyword,
    status: filters.status,
    sort: filters.sort,
    page: pagination.page,
    size: pagination.size
  }
}

function buildQuery(state: FilterState): Record<string, string> {
  const query: Record<string, string> = {}
  if (state.keyword) query.keyword = state.keyword
  if (state.status !== '') query.status = String(state.status)
  if (state.sort !== DEFAULT_PROJECT_SORT) query.sort = state.sort
  if (state.page !== 1) query.page = String(state.page)
  if (state.size !== DEFAULT_SIZE) query.size = String(state.size)
  return query
}

function sameQuery(a: Record<string, string>, b: Record<string, string>): boolean {
  const keysA = Object.keys(a)
  const keysB = Object.keys(b)
  return keysA.length === keysB.length && keysA.every((key) => a[key] === b[key])
}

async function navigateQuery(patch: Partial<FilterState>): Promise<void> {
  const current = currentState()
  const next: FilterState = {
    keyword: patch.keyword !== undefined ? patch.keyword : current.keyword,
    status: patch.status !== undefined ? patch.status : current.status,
    sort: patch.sort !== undefined ? patch.sort : current.sort,
    page: patch.page !== undefined ? patch.page : current.page,
    size: patch.size !== undefined ? patch.size : current.size
  }
  const nextQuery = buildQuery(next)
  if (sameQuery(nextQuery, buildQuery(current))) {
    await fetchList()
    return
  }
  await router.push({ path: '/projects', query: nextQuery })
}

/* ---------- 列表加载 ---------- */

async function fetchList(): Promise<void> {
  const seq = ++fetchSeq
  loading.value = true
  errorMessage.value = ''
  try {
    const q = route.query
    const params: ProjectListQuery = {
      page: parsePage(q.page),
      size: parseSize(q.size),
      sort: parseSort(queryString(q.sort))
    }
    const keyword = queryString(q.keyword).trim()
    if (keyword) params.keyword = keyword
    const status = parseStatus(queryString(q.status))
    if (status !== '') params.status = status

    const res = await listProjectsApi(params)
    if (seq !== fetchSeq) return
    list.value = res.records ?? []
    total.value = res.total ?? 0
  } catch (error) {
    if (seq !== fetchSeq) return
    list.value = []
    total.value = 0
    errorMessage.value = getErrorMessage(error, '项目列表加载失败，请稍后重试')
  } finally {
    if (seq === fetchSeq) loading.value = false
  }
}

watch(
  () => route.query,
  () => {
    if (route.name !== 'projects') return
    // 路由变化（前进后退 / 清空筛选）时丢弃尚未触发的关键词防抖
    if (keywordTimer) {
      clearTimeout(keywordTimer)
      keywordTimer = null
    }
    syncFromRoute()
    void fetchList()
  },
  { immediate: true }
)

/* ---------- 筛选与分页 ---------- */

function handleKeywordInput(value: string): void {
  if (keywordTimer) {
    clearTimeout(keywordTimer)
    keywordTimer = null
  }
  keywordTimer = setTimeout(() => {
    keywordTimer = null
    applyKeyword(value)
  }, 300)
}

function applyKeyword(value: string): void {
  const keyword = value.trim()
  if (keyword === filters.keyword) return
  void navigateQuery({ keyword, page: 1 })
}

function handleKeywordClear(): void {
  if (keywordTimer) {
    clearTimeout(keywordTimer)
    keywordTimer = null
  }
  keywordInput.value = ''
  applyKeyword('')
}

function handleStatusChange(value: unknown): void {
  const status = parseStatus(value)
  void navigateQuery({ status, page: 1 })
}

function handleSortChange(value: unknown): void {
  const sort = parseSort(value)
  void navigateQuery({ sort, page: 1 })
}

function handlePageChange(page: number): void {
  if (page === pagination.page) return
  void navigateQuery({ page })
}

function handleSizeChange(size: number): void {
  if (size === pagination.size) return
  void navigateQuery({ size, page: 1 })
}

function resetFilters(): void {
  if (keywordTimer) {
    clearTimeout(keywordTimer)
    keywordTimer = null
  }
  keywordInput.value = ''
  void navigateQuery({ keyword: '', status: '', sort: DEFAULT_PROJECT_SORT, page: 1 })
}

/* ---------- 导航 ---------- */

function goDetail(id: string): void {
  void router.push(`/projects/${id}`)
}

type MetricType = 'knowledge' | 'snippet' | 'bug'

const METRIC_PATHS: Record<MetricType, string> = {
  knowledge: '/knowledge',
  snippet: '/snippets',
  bug: '/bugs'
}

function goMetric(projectId: string, type: MetricType): void {
  void router.push({ path: METRIC_PATHS[type], query: { projectId } })
}

/* ---------- 新建 / 编辑 / 删除 / 状态流转 ---------- */

function openCreateDialog(): void {
  editingProject.value = null
  dialogVisible.value = true
}

function openEditDialog(project: ProjectVO): void {
  editingProject.value = project
  dialogVisible.value = true
}

async function handleProjectSaved(): Promise<void> {
  const wasEdit = Boolean(editingProject.value)
  if (wasEdit) {
    await fetchList()
    return
  }
  // 新建后回到默认视图，确保新项目（最近活跃排序）可见
  keywordInput.value = ''
  await navigateQuery({ keyword: '', status: '', sort: DEFAULT_PROJECT_SORT, page: 1 })
}

async function handleStatusCommand(row: ProjectVO, command: unknown): Promise<void> {
  const target = Number(command) as ProjectStatus
  if (!isProjectStatusTransitionAllowed(row.status, target)) return
  if (statusUpdatingId.value) return

  statusUpdatingId.value = row.id
  try {
    await updateProjectApi(row.id, { status: target, version: row.version })
    ElMessage.success(`项目状态已更新为「${PROJECT_STATUS_LABELS[target]}」`)
    await fetchList()
  } catch (error) {
    if (error instanceof ApiError && error.code === 40901) {
      await fetchList()
    }
  } finally {
    statusUpdatingId.value = ''
  }
}

async function handleDelete(row: ProjectVO): Promise<void> {
  try {
    await ElMessageBox.confirm(
      `确定删除项目「${row.name}」吗？删除后任务和开发日志同步隐藏，知识/代码/Bug 保留但解除项目关联。`,
      '删除项目',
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
    await deleteProjectApi(row.id)
    ElMessage.success('项目已删除')
    if (list.value.length === 1 && pagination.page > 1) {
      await navigateQuery({ page: pagination.page - 1 })
    } else {
      await fetchList()
    }
  } catch {
    // 拦截器已统一提示
  }
}

onBeforeUnmount(() => {
  if (keywordTimer) {
    clearTimeout(keywordTimer)
    keywordTimer = null
  }
})
</script>

<style scoped>
.list-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.filter-keyword {
  width: 240px;
}

.filter-select {
  width: 136px;
}

.filter-sort {
  width: 136px;
}

.list-skeleton {
  padding: 8px 4px;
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

.state-empty {
  min-height: 300px;
}

.state-icon {
  font-size: 40px;
  color: var(--devos-color-danger);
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

.empty-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
}

.project-table {
  width: 100%;
}

.project-name-link {
  display: block;
  max-width: 100%;
  padding: 0;
  border: none;
  background: none;
  font: inherit;
  font-weight: 600;
  color: var(--devos-color-primary);
  text-align: left;
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.project-name-link:hover {
  color: var(--devos-color-primary-hover);
  text-decoration: underline;
}

.tech-stack-text {
  display: inline-block;
  max-width: 100%;
  padding: 1px 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
  font-family: 'Cascadia Code', Consolas, 'Courier New', monospace;
  font-size: 12px;
  line-height: 20px;
  color: var(--devos-color-text-secondary);
  background: var(--devos-color-primary-soft);
  border: 1px solid var(--devos-color-border-light);
  border-radius: var(--devos-radius-sm);
}

.text-muted {
  color: var(--devos-color-text-muted);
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

.metric-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.metric-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 1px 8px;
  font: inherit;
  font-size: 12px;
  line-height: 20px;
  color: var(--devos-color-text-secondary);
  background: var(--devos-color-bg);
  border: 1px solid var(--devos-color-border);
  border-radius: 999px;
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.15s ease;
}

.metric-badge:hover {
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
  border-color: var(--el-color-primary-light-7);
}

.metric-num {
  font-weight: 600;
  color: var(--devos-color-text);
  font-variant-numeric: tabular-nums;
}

.metric-badge:hover .metric-num {
  color: var(--devos-color-primary);
}

.time-text {
  font-size: 12px;
  color: var(--devos-color-text-secondary);
  white-space: nowrap;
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

.list-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
