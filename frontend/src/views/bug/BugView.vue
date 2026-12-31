<template>
  <div class="bug-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">Bug 经验实验室</h2>
        <p class="page-desc">记录问题现象、排查过程与解决方案，沉淀可复用的排错经验</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreateDialog">登记 Bug</el-button>
    </div>

    <div v-reveal="0" v-spotlight class="page-card list-card">
      <div class="filter-bar">
        <el-input
          v-model="keywordInput"
          class="filter-keyword"
          placeholder="按标题、环境、错误信息搜索"
          clearable
          :prefix-icon="Search"
          @input="handleKeywordInput"
          @clear="handleKeywordClear"
        />
        <el-select v-model="filters.projectId" class="filter-select" clearable placeholder="全部项目" @change="onFilterChange">
          <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
        </el-select>
        <el-select v-model="filters.status" class="filter-select filter-status" clearable placeholder="全部状态" @change="onFilterChange">
          <el-option v-for="opt in BUG_STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
        <el-select v-model="filters.sort" class="filter-select filter-sort" @change="onFilterChange">
          <el-option v-for="opt in BUG_SORT_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </div>

      <div v-if="loading" class="list-skeleton"><el-skeleton :rows="6" animated /></div>

      <div v-else-if="errorMessage" class="state-block">
        <el-icon class="state-icon"><WarningFilled /></el-icon>
        <p class="state-title">Bug 列表加载失败</p>
        <p class="state-desc">{{ errorMessage }}</p>
        <el-button type="primary" :icon="Refresh" @click="fetchList">重试</el-button>
      </div>

      <div v-else-if="list.length === 0" class="state-block state-empty">
        <EmptyState
          :title="isFiltered ? '没有符合条件的 Bug' : '还没有 Bug 记录'"
          :icon="Warning"
          action-text="登记第一个 Bug"
          guide-section="bugs"
          :suggestions="[
            '登记时写清环境、错误信息与复现步骤',
            '提交方案后状态自动变为「已解决」',
            '排完的 Bug 可一键转成知识条目（生成草稿）'
          ]"
          @action="openCreateDialog"
        >
          <el-button v-if="isFiltered" @click="resetFilters">清空筛选</el-button>
        </EmptyState>
      </div>

      <template v-else>
        <el-table :data="list" row-key="id" class="bug-table">
          <el-table-column label="标题" min-width="200">
            <template #default="{ row }">
              <button type="button" class="bug-title-link" :title="row.title" @click="goDetail(row.id)">
                {{ row.title }}
              </button>
              <span class="row-error">{{ (row as BugVO).errorMessage }}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <span class="status-pill" :class="bugStatusClass((row as BugVO).status)">
                {{ BUG_STATUS_LABELS[(row as BugVO).status] }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="项目" width="140">
            <template #default="{ row }">
              <span v-if="row.projectName" class="text-plain">{{ row.projectName }}</span>
              <span v-else class="text-muted">—</span>
            </template>
          </el-table-column>
          <el-table-column label="环境" min-width="140">
            <template #default="{ row }">
              <span v-if="row.environment" class="text-plain">{{ row.environment }}</span>
              <span v-else class="text-muted">—</span>
            </template>
          </el-table-column>
          <el-table-column label="方案" width="84">
            <template #default="{ row }">
              <el-tag v-if="(row as BugVO).hasSolution" size="small" type="success" effect="plain">已沉淀</el-tag>
              <span v-else class="text-muted">待补</span>
            </template>
          </el-table-column>
          <el-table-column label="发生时间" width="165">
            <template #default="{ row }">{{ formatDateTime((row as BugVO).happenedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEditDialog((row as BugVO))">编辑</el-button>
              <el-button link type="danger" @click="handleDelete((row as BugVO))">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="pagination-bar">
          <el-pagination
            :current-page="pagination.page"
            :page-size="pagination.size"
            :page-sizes="PAGE_SIZES"
            :total="total"
            layout="total, sizes, prev, pager, next, jumper"
            background
            @current-change="handlePageChange"
            @size-change="handleSizeChange"
          />
        </div>
      </template>
    </div>

    <!-- 登记 / 编辑 Bug -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑 Bug' : '登记 Bug'" width="680px" destroy-on-close>
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="一句话描述现象" />
        </el-form-item>
        <el-form-item label="所属项目">
          <el-select v-model="form.projectId" clearable placeholder="未关联" class="form-full">
            <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="发生环境">
          <el-input v-model="form.environment" maxlength="200" placeholder="系统、版本、依赖" />
        </el-form-item>
        <el-form-item label="错误信息">
          <el-input v-model="form.errorMessage" type="textarea" :rows="4" placeholder="错误信息或堆栈" />
        </el-form-item>
        <el-form-item label="复现步骤">
          <el-input v-model="form.reproduceStep" type="textarea" :rows="4" placeholder="可留空，后续补充" />
        </el-form-item>
        <el-form-item v-if="editingId" label="状态">
          <el-select v-model="form.status" class="form-full">
            <el-option v-for="opt in BUG_STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <div class="form-tip">状态仅允许单向相邻流转：待处理 → 排查中 → 已解决 → 已关闭</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBug">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter, type LocationQueryRaw } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Refresh, Search, Warning, WarningFilled } from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  BUG_SORT_OPTIONS,
  BUG_STATUS_LABELS,
  BUG_STATUS_OPTIONS,
  DEFAULT_BUG_SORT,
  bugStatusClass,
  createBugApi,
  deleteBugApi,
  formatDateTime,
  getBugApi,
  listBugsApi,
  updateBugApi,
  type BugSort,
  type BugStatus,
  type BugVO
} from '@/api/bug'
import { getErrorMessage } from '@/api/request'
import { listProjectsApi, type ProjectVO } from '@/api/project'

const route = useRoute()
const router = useRouter()
const PAGE_SIZES = [10, 20, 50]

const filters = reactive<{
  keyword: string
  projectId: string
  status: BugStatus | ''
  sort: BugSort
}>({ keyword: '', projectId: '', status: '', sort: DEFAULT_BUG_SORT })
const pagination = reactive({ page: 1, size: 10 })
const keywordInput = ref('')

const loading = ref(false)
const errorMessage = ref('')
const list = ref<BugVO[]>([])
const total = ref(0)
const projects = ref<ProjectVO[]>([])

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref('')
const form = reactive({
  title: '', environment: '', errorMessage: '', reproduceStep: '',
  status: 0 as BugStatus, projectId: '', version: 0
})

let keywordTimer: ReturnType<typeof setTimeout> | null = null
let fetchSeq = 0

const isFiltered = computed(
  () => filters.keyword !== '' || filters.projectId !== '' || filters.status !== ''
)

/* ---------- URL query 同步 ---------- */

function queryText(value: unknown): string {
  if (Array.isArray(value)) return typeof value[0] === 'string' ? value[0] : ''
  return typeof value === 'string' ? value : ''
}
function applyRouteQuery() {
  filters.keyword = queryText(route.query.keyword)
  keywordInput.value = filters.keyword
  filters.projectId = queryText(route.query.projectId)
  const status = queryText(route.query.status)
  filters.status = status === '0' || status === '1' || status === '2' || status === '3'
    ? (Number(status) as BugStatus) : ''
  const sort = queryText(route.query.sort)
  filters.sort = BUG_SORT_OPTIONS.some((o) => o.value === sort) ? (sort as BugSort) : DEFAULT_BUG_SORT
  const page = Number(queryText(route.query.page))
  const size = Number(queryText(route.query.size))
  pagination.page = Number.isInteger(page) && page > 0 ? page : 1
  pagination.size = PAGE_SIZES.includes(size) ? size : 10
}
function syncUrl() {
  const query: LocationQueryRaw = {}
  if (filters.keyword) query.keyword = filters.keyword
  if (filters.projectId) query.projectId = filters.projectId
  if (filters.status !== '') query.status = String(filters.status)
  if (filters.sort !== DEFAULT_BUG_SORT) query.sort = filters.sort
  if (pagination.page > 1) query.page = String(pagination.page)
  if (pagination.size !== 10) query.size = String(pagination.size)
  void router.replace({ query })
}

/* ---------- 数据加载 ---------- */

async function fetchList() {
  const seq = ++fetchSeq
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await listBugsApi({
      page: pagination.page, size: pagination.size,
      keyword: filters.keyword || undefined,
      projectId: filters.projectId || undefined,
      status: filters.status === '' ? undefined : filters.status,
      sort: filters.sort
    })
    if (seq !== fetchSeq) return
    list.value = result.records
    total.value = result.total
  } catch (error) {
    if (seq !== fetchSeq) return
    errorMessage.value = getErrorMessage(error, 'Bug 列表加载失败')
  } finally {
    if (seq === fetchSeq) loading.value = false
  }
}
async function fetchMeta() {
  try {
    projects.value = (await listProjectsApi({ size: 100 })).records
  } catch (error) {
    ElMessage.warning(getErrorMessage(error, '项目加载失败'))
  }
}
function refreshAll() { void fetchList(); void fetchMeta() }

/* ---------- 筛选与分页 ---------- */

function onFilterChange() { pagination.page = 1; syncUrl(); void fetchList() }
function handleKeywordInput() {
  if (keywordTimer) clearTimeout(keywordTimer)
  keywordTimer = setTimeout(() => { filters.keyword = keywordInput.value.trim(); onFilterChange() }, 300)
}
function handleKeywordClear() {
  if (keywordTimer) clearTimeout(keywordTimer)
  filters.keyword = ''; keywordInput.value = ''; onFilterChange()
}
function resetFilters() {
  filters.keyword = ''; filters.projectId = ''; filters.status = ''; filters.sort = DEFAULT_BUG_SORT
  keywordInput.value = ''; pagination.page = 1; syncUrl(); void fetchList()
}
function handlePageChange(page: number) { pagination.page = page; syncUrl(); void fetchList() }
function handleSizeChange(size: number) { pagination.size = size; pagination.page = 1; syncUrl(); void fetchList() }
function goDetail(id: string) { void router.push({ name: 'bug-detail', params: { id } }) }

/* ---------- 增删改 ---------- */

function openCreateDialog() {
  editingId.value = ''
  Object.assign(form, {
    title: '', environment: '', errorMessage: '', reproduceStep: '',
    status: 0 as BugStatus, projectId: filters.projectId, version: 0
  })
  dialogVisible.value = true
}
async function openEditDialog(row: BugVO) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title, environment: '', errorMessage: '', reproduceStep: '',
    status: row.status, projectId: row.projectId ?? '', version: row.version
  })
  // API-25 列表不含环境/错误信息/复现步骤，编辑前从 API-41 回填
  try {
    const detail = await getBugApi(row.id, true)
    form.environment = detail.environment ?? ''
    form.errorMessage = detail.errorMessage ?? ''
    form.reproduceStep = detail.reproduceStep ?? ''
  } catch (error) {
    ElMessage.warning(getErrorMessage(error, '详情加载失败，留空字段将保留原值'))
  }
  dialogVisible.value = true
}
async function submitBug() {
  if (!form.title.trim()) { ElMessage.warning('标题不能为空'); return }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateBugApi(editingId.value, {
        version: form.version,
        title: form.title,
        environment: form.environment,
        errorMessage: form.errorMessage,
        reproduceStep: form.reproduceStep,
        status: form.status,
        projectId: form.projectId || '0'
      })
    } else {
      await createBugApi({
        title: form.title,
        environment: form.environment,
        errorMessage: form.errorMessage,
        reproduceStep: form.reproduceStep,
        projectId: form.projectId || undefined
      })
    }
    ElMessage.success(editingId.value ? '已保存' : '已登记')
    dialogVisible.value = false
    refreshAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '保存失败'))
  } finally {
    submitting.value = false
  }
}
async function handleDelete(row: BugVO) {
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》？将同时清除其解决方案、关联与检索索引。`, '删除 Bug', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteBugApi(row.id)
    ElMessage.success('已删除')
    refreshAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '删除失败'))
  }
}

onMounted(() => { applyRouteQuery(); refreshAll() })
onBeforeUnmount(() => { if (keywordTimer) clearTimeout(keywordTimer) })
</script>

<style scoped>
.list-card { padding: 16px; }
.filter-bar { display: flex; gap: 10px; margin-bottom: 16px; flex-wrap: wrap; }
.filter-keyword { width: 250px; }
.filter-select { width: 140px; }
.filter-status { width: 120px; }
.filter-sort { width: 130px; }
.list-skeleton { padding: 12px; }
.state-block { padding: 46px 20px; text-align: center; color: var(--devos-color-text-secondary); }
.state-icon { font-size: 30px; color: var(--devos-color-warning); }
.state-title { margin: 10px 0 4px; font-size: 14px; color: var(--devos-color-text); }
.state-desc { margin: 0 0 14px; font-size: 12.5px; }
.state-empty { padding: 12px; }
.empty-actions { display: flex; justify-content: center; gap: 8px; }
.bug-title-link {
  display: block; max-width: 100%; padding: 0; border: 0; background: none;
  color: var(--devos-color-primary); font-family: inherit; font-size: 13px; font-weight: 600;
  text-align: left; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; cursor: pointer;
}
.bug-title-link:hover { text-decoration: underline; }
.row-error {
  display: block; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  color: var(--devos-color-text-muted); font-size: 11.5px;
}
.status-pill { display: inline-block; padding: 2px 9px; border-radius: 999px; font-size: 11.5px; font-weight: 600; border: 1px solid transparent; }
.status-0 { background: rgba(255, 255, 255, 0.07); color: var(--devos-color-text-secondary); border-color: rgba(255, 255, 255, 0.14); }
.status-1 { background: var(--el-color-warning-light-9); color: var(--devos-color-warning); border-color: var(--el-color-warning-light-7); }
.status-2 { background: var(--el-color-success-light-9); color: var(--devos-color-success); border-color: var(--el-color-success-light-7); }
.status-3 { background: var(--devos-color-primary-light); color: var(--devos-color-primary); border-color: var(--el-color-primary-light-7); }
.text-muted { color: var(--devos-color-text-muted); }
.text-plain { color: var(--devos-color-text-secondary); }
.pagination-bar { display: flex; justify-content: flex-end; margin-top: 14px; }
.form-full { width: 100%; }
</style>
