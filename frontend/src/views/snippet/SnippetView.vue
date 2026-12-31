<template>
  <div class="snippet-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">代码资产库</h2>
        <p class="page-desc">按语言与标签管理可复用片段，复制即计入常用度</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Collection" @click="tagDialogVisible = true">标签库</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">新建片段</el-button>
      </div>
    </div>

    <div class="snippet-layout">
      <!-- 左侧：按语言分组的片段列表 -->
      <section v-reveal="0" v-spotlight class="page-card list-panel">
        <div class="filter-bar">
          <el-input
            v-model="keywordInput"
            class="filter-keyword"
            placeholder="按标题、说明、代码搜索"
            clearable
            :prefix-icon="Search"
            @input="handleKeywordInput"
            @clear="handleKeywordClear"
          />
          <el-select v-model="filters.language" class="filter-select" clearable placeholder="全部语言" @change="onFilterChange">
            <el-option v-for="opt in SNIPPET_LANGUAGES" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-select v-model="filters.tagId" class="filter-select" clearable placeholder="全部标签" @change="onFilterChange">
            <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
          <el-select v-model="filters.sort" class="filter-select filter-sort" @change="onFilterChange">
            <el-option v-for="opt in SNIPPET_SORT_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>

        <div v-if="loading" class="list-skeleton"><el-skeleton :rows="6" animated /></div>
        <div v-else-if="errorMessage" class="state-block">
          <el-icon class="state-icon"><WarningFilled /></el-icon>
          <p class="state-title">片段列表加载失败</p>
          <p class="state-desc">{{ errorMessage }}</p>
          <el-button type="primary" :icon="Refresh" @click="fetchList">重试</el-button>
        </div>
        <div v-else-if="list.length === 0" class="state-block state-empty">
          <EmptyState
            :title="isFiltered ? '没有符合条件的代码片段' : '还没有代码片段'"
            :icon="Tickets"
            action-text="新建片段"
            guide-section="snippets"
            :suggestions="[
              '保存时填标题、代码正文、语言、说明与标签',
              '复制次数 +1 反映真实常用度',
              '列表不返回代码正文，详情页才有'
            ]"
            @action="openCreateDialog"
          >
            <el-button v-if="isFiltered" @click="resetFilters">清空筛选</el-button>
          </EmptyState>
        </div>
        <template v-else>
          <div class="snippet-groups">
            <div v-for="group in groupedList" :key="group.language" class="snippet-group">
              <div class="group-head">
                <span class="language-pill" :class="`lang-${group.language}`">{{ group.label }}</span>
                <span class="group-count">{{ group.items.length }}</span>
              </div>
              <button
                v-for="item in group.items"
                :key="item.id"
                type="button"
                class="snippet-item"
                :class="{ active: selectedId === item.id }"
                @click="selectSnippet(item.id)"
              >
                <span class="item-title">{{ item.title }}</span>
                <span class="item-meta">{{ item.copyCount }} 次复制</span>
              </button>
            </div>
          </div>
          <div class="pagination-bar">
            <el-pagination
              :current-page="pagination.page"
              :page-size="pagination.size"
              :page-sizes="PAGE_SIZES"
              :total="total"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="handlePageChange"
              @size-change="handleSizeChange"
            />
          </div>
        </template>
      </section>

      <!-- 右侧：代码预览 -->
      <section v-reveal="80" v-spotlight class="page-card preview-panel">
        <div v-if="detailLoading" class="preview-state"><el-skeleton :rows="8" animated /></div>
        <div v-else-if="previewError" class="state-block">
          <el-icon class="state-icon"><WarningFilled /></el-icon>
          <p class="state-title">代码预览加载失败</p>
          <p class="state-desc">{{ previewError }}</p>
          <el-button :icon="Refresh" @click="selectedId && selectSnippet(selectedId)">重试</el-button>
        </div>
        <div v-else-if="!detail" class="preview-state preview-empty">
          <el-empty :image-size="110" description="从左侧选择一个片段查看代码" />
        </div>
        <template v-else>
          <div class="preview-head">
            <div>
              <h3 class="preview-title">{{ detail.title }}</h3>
              <div class="preview-meta">
                <span class="language-pill" :class="`lang-${detail.language}`">
                  {{ SNIPPET_LANGUAGE_LABELS[detail.language] }}
                </span>
                <span class="meta-text">{{ detail.copyCount }} 次复制</span>
                <span class="meta-text" v-if="detail.projectName">{{ detail.projectName }}</span>
                <span class="meta-text">{{ formatDateTime(detail.updatedAt) }}</span>
              </div>
            </div>
            <div class="preview-actions">
              <el-button type="primary" :icon="DocumentCopy" :loading="copying" @click="copyCurrent">复制</el-button>
              <el-button :icon="View" @click="goDetail">详情</el-button>
            </div>
          </div>
          <div v-if="detail.description" class="preview-desc">{{ detail.description }}</div>
          <div class="preview-tags">
            <el-tag v-for="tag in detail.tags" :key="tag.id" size="small" effect="plain" class="row-tag">{{ tag.name }}</el-tag>
            <span v-if="!detail.tags.length" class="text-muted">暂无标签</span>
          </div>
          <!-- Vue 插值自动转义，不使用 v-html -->
          <pre class="code-block"><code>{{ detail.code }}</code></pre>
          <div class="preview-footer">
            <el-button size="small" :icon="Edit" @click="openEditDialog">编辑</el-button>
            <el-button size="small" type="danger" plain :icon="Delete" @click="handleDelete">删除</el-button>
          </div>
        </template>
      </section>
    </div>

    <!-- 新建 / 编辑片段 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑代码片段' : '新建代码片段'" width="760px" destroy-on-close>
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required><el-input v-model="form.title" maxlength="150" show-word-limit /></el-form-item>
        <el-form-item label="语言">
          <el-select v-model="form.language" class="form-full">
            <el-option v-for="opt in SNIPPET_LANGUAGES" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="代码正文" required>
          <el-input v-model="form.code" type="textarea" :rows="11" class="code-input" placeholder="代码正文（≤200000 字符）" />
        </el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" maxlength="500" placeholder="用途说明（可选）" /></el-form-item>
        <el-form-item label="关联项目">
          <el-select v-model="form.projectId" clearable placeholder="未关联" class="form-full">
            <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="form.tagIds" multiple clearable placeholder="选择本人标签" class="form-full">
            <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitSnippet">保存</el-button>
      </template>
    </el-dialog>

    <!-- 标签库 -->
    <el-dialog v-model="tagDialogVisible" title="标签库" width="520px">
      <div class="tag-create">
        <el-input v-model="newTagName" placeholder="标签名称（≤30 字）" maxlength="30" />
        <el-button type="primary" :icon="Plus" @click="submitTag">新建</el-button>
      </div>
      <div v-if="tags.length === 0" class="tag-empty">还没有标签</div>
      <div v-else class="tag-list">
        <div v-for="tag in tags" :key="tag.id" class="tag-row">
          <el-tag size="small" effect="plain">{{ tag.name }}</el-tag>
          <el-button link type="danger" :icon="Delete" @click="handleDeleteTag(tag)">删除</el-button>
        </div>
      </div>
      <p class="panel-tip">删除标签只解除关联，不会删除任何正文或业务记录</p>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter, type LocationQueryRaw } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Collection, Delete, DocumentCopy, Edit, Plus, Refresh, Search, Tickets, View, WarningFilled } from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  DEFAULT_SNIPPET_SORT,
  SNIPPET_LANGUAGES,
  SNIPPET_LANGUAGE_LABELS,
  SNIPPET_SORT_OPTIONS,
  copySnippetApi,
  createSnippetApi,
  deleteSnippetApi,
  formatDateTime,
  getSnippetApi,
  listSnippetsApi,
  updateSnippetApi,
  type SnippetDetailVO,
  type SnippetLanguage,
  type SnippetSort,
  type SnippetVO
} from '@/api/snippet'
import { createTagApi, deleteTagApi, listTagsApi, type TagVO } from '@/api/knowledge'
import { listProjectsApi, type ProjectVO } from '@/api/project'
import { getErrorMessage } from '@/api/request'

const route = useRoute()
const router = useRouter()
const PAGE_SIZES = [10, 20, 50]

const filters = reactive<{
  keyword: string
  language: SnippetLanguage | ''
  tagId: string
  sort: SnippetSort
}>({ keyword: '', language: '', tagId: '', sort: DEFAULT_SNIPPET_SORT })
const pagination = reactive({ page: 1, size: 10 })
const keywordInput = ref('')

const loading = ref(false)
const errorMessage = ref('')
const list = ref<SnippetVO[]>([])
const total = ref(0)
const tags = ref<TagVO[]>([])
const projects = ref<ProjectVO[]>([])

const selectedId = ref('')
const detail = ref<SnippetDetailVO | null>(null)
const detailLoading = ref(false)
const previewError = ref('')
const copying = ref(false)

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref('')
const tagDialogVisible = ref(false)
const newTagName = ref('')

interface SnippetForm {
  title: string
  language: SnippetLanguage
  code: string
  description: string
  projectId: string
  tagIds: string[]
  version: number
}
const form = reactive<SnippetForm>({
  title: '', language: 'text', code: '', description: '', projectId: '', tagIds: [], version: 0
})

let keywordTimer: ReturnType<typeof setTimeout> | null = null
let fetchSeq = 0

interface SnippetGroup { language: SnippetLanguage; label: string; items: SnippetVO[] }
const groupedList = computed<SnippetGroup[]>(() => {
  const map = new Map<SnippetLanguage, SnippetVO[]>()
  for (const item of list.value) {
    const key = item.language
    if (!map.has(key)) map.set(key, [])
    map.get(key)!.push(item)
  }
  return SNIPPET_LANGUAGES
    .filter((opt) => map.has(opt.value))
    .map((opt) => ({ language: opt.value, label: opt.label, items: map.get(opt.value)! }))
})
const isFiltered = computed(
  () => filters.keyword !== '' || filters.language !== '' || filters.tagId !== ''
)

/* ---------- URL query 同步 ---------- */

function queryText(value: unknown): string {
  if (Array.isArray(value)) return typeof value[0] === 'string' ? value[0] : ''
  return typeof value === 'string' ? value : ''
}
function applyRouteQuery() {
  filters.keyword = queryText(route.query.keyword)
  keywordInput.value = filters.keyword
  const lang = queryText(route.query.language)
  filters.language = SNIPPET_LANGUAGES.some((o) => o.value === lang) ? (lang as SnippetLanguage) : ''
  filters.tagId = queryText(route.query.tagId)
  const sort = queryText(route.query.sort)
  filters.sort = SNIPPET_SORT_OPTIONS.some((o) => o.value === sort) ? (sort as SnippetSort) : DEFAULT_SNIPPET_SORT
  const page = Number(queryText(route.query.page))
  const size = Number(queryText(route.query.size))
  pagination.page = Number.isInteger(page) && page > 0 ? page : 1
  pagination.size = PAGE_SIZES.includes(size) ? size : 10
}
function syncUrl() {
  const query: LocationQueryRaw = {}
  if (filters.keyword) query.keyword = filters.keyword
  if (filters.language) query.language = filters.language
  if (filters.tagId) query.tagId = filters.tagId
  if (filters.sort !== DEFAULT_SNIPPET_SORT) query.sort = filters.sort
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
    const result = await listSnippetsApi({
      page: pagination.page, size: pagination.size,
      keyword: filters.keyword || undefined,
      language: filters.language || undefined,
      tagId: filters.tagId || undefined,
      sort: filters.sort
    })
    if (seq !== fetchSeq) return
    list.value = result.records
    total.value = result.total
    if (!selectedId.value && result.records.length) {
      await selectSnippet(result.records[0].id)
    }
  } catch (error) {
    if (seq !== fetchSeq) return
    errorMessage.value = getErrorMessage(error, '片段列表加载失败')
  } finally {
    if (seq === fetchSeq) loading.value = false
  }
}
async function fetchMeta() {
  try {
    const [tagList, projectResult] = await Promise.all([listTagsApi(), listProjectsApi({ size: 100 })])
    tags.value = tagList
    projects.value = projectResult.records
  } catch (error) {
    ElMessage.warning(getErrorMessage(error, '标签/项目加载失败'))
  }
}
async function selectSnippet(id: string) {
  selectedId.value = id
  detailLoading.value = true
  previewError.value = ''
  try {
    detail.value = await getSnippetApi(id, true)
  } catch (error) {
    detail.value = null
    previewError.value = getErrorMessage(error, '代码详情加载失败')
  } finally {
    detailLoading.value = false
  }
}
function refreshAll() {
  void fetchList()
  void fetchMeta()
}

/* ---------- 筛选与分页 ---------- */

function onFilterChange() {
  pagination.page = 1
  syncUrl()
  void fetchList()
}
function handleKeywordInput() {
  if (keywordTimer) clearTimeout(keywordTimer)
  keywordTimer = setTimeout(() => { filters.keyword = keywordInput.value.trim(); onFilterChange() }, 300)
}
function handleKeywordClear() {
  if (keywordTimer) clearTimeout(keywordTimer)
  filters.keyword = ''
  keywordInput.value = ''
  onFilterChange()
}
function resetFilters() {
  filters.keyword = ''
  filters.language = ''
  filters.tagId = ''
  filters.sort = DEFAULT_SNIPPET_SORT
  keywordInput.value = ''
  pagination.page = 1
  syncUrl()
  void fetchList()
}
function handlePageChange(page: number) { pagination.page = page; syncUrl(); void fetchList() }
function handleSizeChange(size: number) { pagination.size = size; pagination.page = 1; syncUrl(); void fetchList() }
function goDetail() {
  if (selectedId.value) void router.push({ name: 'snippet-detail', params: { id: selectedId.value } })
}

/* ---------- 复制 ---------- */

async function copyCurrent() {
  if (!selectedId.value) return
  copying.value = true
  try {
    const result = await copySnippetApi(selectedId.value)
    if (detail.value) detail.value.copyCount = result.copyCount
    const item = list.value.find((x) => x.id === selectedId.value)
    if (item) item.copyCount = result.copyCount
    try {
      await navigator.clipboard.writeText(result.content)
    } catch {
      // 剪贴板不可用时仍保留后端计数，提示用户手动复制
    }
    ElMessage.success('已复制')
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '复制失败'))
  } finally {
    copying.value = false
  }
}

/* ---------- 增删改 ---------- */

function openCreateDialog() {
  editingId.value = ''
  Object.assign(form, {
    title: '', language: (filters.language || 'text') as SnippetLanguage, code: '',
    description: '', projectId: '', tagIds: [], version: 0
  } satisfies SnippetForm)
  dialogVisible.value = true
}
async function openEditDialog() {
  if (!selectedId.value) return
  try {
    const item = detail.value ?? await getSnippetApi(selectedId.value, true)
    editingId.value = item.id
    Object.assign(form, {
      title: item.title, language: item.language, code: item.code,
      description: item.description ?? '', projectId: item.projectId ?? '',
      tagIds: item.tags.map((t) => t.id), version: item.version
    } satisfies SnippetForm)
    dialogVisible.value = true
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '片段详情加载失败'))
  }
}
async function submitSnippet() {
  if (!form.title.trim()) { ElMessage.warning('标题不能为空'); return }
  if (!form.code.trim()) { ElMessage.warning('代码正文不能为空'); return }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateSnippetApi(editingId.value, {
        version: form.version, title: form.title, code: form.code,
        language: form.language, description: form.description,
        projectId: form.projectId || '0', tagIds: form.tagIds
      })
    } else {
      const created = await createSnippetApi({
        title: form.title, code: form.code, language: form.language,
        description: form.description, projectId: form.projectId || undefined, tagIds: form.tagIds
      })
      selectedId.value = created.id
    }
    ElMessage.success(editingId.value ? '已保存' : '已创建')
    dialogVisible.value = false
    await fetchList()
    if (selectedId.value) await selectSnippet(selectedId.value)
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '保存失败'))
  } finally {
    submitting.value = false
  }
}
async function handleDelete() {
  if (!selectedId.value || !detail.value) return
  try {
    await ElMessageBox.confirm(`确定删除片段《${detail.value.title}》？将同时清除其标签、关联与检索索引。`, '删除代码片段', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteSnippetApi(selectedId.value)
    ElMessage.success('已删除')
    selectedId.value = ''
    detail.value = null
    refreshAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '删除失败'))
  }
}

/* ---------- 标签库 ---------- */

async function submitTag() {
  if (!newTagName.value.trim()) { ElMessage.warning('标签名称不能为空'); return }
  try {
    await createTagApi({ name: newTagName.value })
    newTagName.value = ''
    ElMessage.success('标签已创建')
    void fetchMeta()
  } catch (error) { ElMessage.error(getErrorMessage(error, '新建标签失败')) }
}
async function handleDeleteTag(tag: TagVO) {
  try {
    await ElMessageBox.confirm(`确定删除标签「${tag.name}」？只解除关联，不删除任何正文。`, '删除标签', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteTagApi(tag.id)
    ElMessage.success('标签已删除')
    if (filters.tagId === tag.id) { filters.tagId = ''; syncUrl() }
    refreshAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '删除标签失败')) }
}

onMounted(() => { applyRouteQuery(); refreshAll() })
onBeforeUnmount(() => { if (keywordTimer) clearTimeout(keywordTimer) })
</script>

<style scoped>
.snippet-layout { display: grid; grid-template-columns: 340px minmax(0, 1fr); gap: var(--devos-space-md); align-items: start; }
.list-panel { padding: 16px; min-height: 520px; }
.preview-panel { padding: 18px; min-height: 520px; }
.head-actions { display: flex; gap: 8px; }
.filter-bar { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 14px; }
.filter-keyword { width: 100%; }
.filter-select { width: 104px; }
.filter-sort { width: 108px; }
.list-skeleton { padding: 12px; }
.state-block { padding: 46px 12px; text-align: center; color: var(--devos-color-text-secondary); }
.state-icon { font-size: 30px; color: var(--devos-color-warning); }
.state-title { margin: 10px 0 4px; font-size: 14px; color: var(--devos-color-text); }
.state-desc { margin: 0 0 14px; font-size: 12.5px; }
.state-empty { padding: 12px; }
.empty-actions { display: flex; justify-content: center; gap: 8px; }
.snippet-group { margin-bottom: 14px; }
.group-head { display: flex; align-items: center; justify-content: space-between; padding: 4px 6px 8px; }
.group-count { font-size: 11.5px; color: var(--devos-color-text-muted); }
.language-pill { display: inline-block; padding: 2px 9px; border-radius: 999px; background: var(--devos-color-primary-light); color: var(--devos-color-primary); font-size: 11.5px; font-weight: 600; }
.lang-sql { background: var(--el-color-warning-light-9); color: var(--devos-color-warning); }
.lang-js, .lang-ts { background: var(--el-color-success-light-9); color: var(--devos-color-success); }
.lang-vue { background: var(--el-color-success-light-9); color: var(--devos-color-success); }
.lang-shell { background: rgba(255, 255, 255, 0.07); color: var(--devos-color-text-secondary); }
.snippet-item {
  display: flex; flex-direction: column; gap: 3px; width: 100%; padding: 9px 10px;
  border: 0; border-radius: var(--devos-radius-btn); background: none;
  font-family: inherit; text-align: left; cursor: pointer;
}
.snippet-item:hover { background: var(--devos-color-primary-soft); }
.snippet-item.active { background: var(--devos-color-primary-light); }
.item-title { font-size: 13px; font-weight: 600; color: var(--devos-color-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.snippet-item.active .item-title { color: var(--devos-color-primary); }
.item-meta { font-size: 11.5px; color: var(--devos-color-text-muted); }
.pagination-bar { display: flex; justify-content: flex-end; margin-top: 10px; }
.preview-state { padding: 40px 12px; }
.preview-empty { padding: 90px 12px; }
.preview-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; }
.preview-title { margin: 0 0 8px; font-size: 17px; font-weight: 600; }
.preview-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; }
.meta-text { font-size: 11.5px; color: var(--devos-color-text-muted); }
.preview-actions { display: flex; gap: 8px; }
.preview-desc { margin: 12px 0 6px; font-size: 12.5px; color: var(--devos-color-text-secondary); }
.preview-tags { margin-bottom: 12px; }
.row-tag { margin-right: 5px; }
.code-block {
  margin: 0; padding: 16px 18px; border-radius: var(--devos-radius-card);
  background: #0c1026; color: #dce2ff; font-family: 'Consolas', 'Menlo', 'Courier New', monospace;
  font-size: 12.5px; line-height: 1.75; overflow-x: auto; max-height: 520px; white-space: pre;
}
.code-input :deep(textarea) { font-family: 'Consolas', 'Menlo', 'Courier New', monospace; font-size: 12.5px; }
.preview-footer { display: flex; gap: 8px; margin-top: 14px; }
.form-full { width: 100%; }
.text-muted { color: var(--devos-color-text-muted); }
.panel-tip { margin: 12px 2px 0; font-size: 11.5px; color: var(--devos-color-text-muted); }
.tag-create { display: flex; gap: 8px; margin-bottom: 14px; }
.tag-empty { padding: 24px; text-align: center; color: var(--devos-color-text-muted); font-size: 12.5px; }
.tag-list { max-height: 320px; overflow-y: auto; }
.tag-row { display: flex; align-items: center; justify-content: space-between; padding: 7px 4px; border-bottom: 1px solid var(--devos-color-border-light); }
@media (max-width: 1080px) { .snippet-layout { grid-template-columns: 1fr; } }
</style>
