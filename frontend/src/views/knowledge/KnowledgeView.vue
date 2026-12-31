<template>
  <div class="knowledge-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">技术知识库</h2>
        <p class="page-desc">分类、标签与关联项目，沉淀可复用的技术笔记</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Collection" @click="tagDialogVisible = true">标签库</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">新建知识</el-button>
      </div>
    </div>

    <div class="knowledge-layout">
      <!-- 左侧分类树 -->
      <aside v-reveal="0" v-spotlight class="page-card category-panel">
        <div class="panel-head">
          <span class="panel-title">分类</span>
          <el-button link type="primary" :icon="Plus" @click="openCategoryDialog">新建</el-button>
        </div>
        <button
          type="button"
          class="category-item"
          :class="{ active: filters.categoryId === '' }"
          @click="selectCategory('')"
        >
          <span>全部知识</span>
          <span class="category-count">{{ total }}</span>
        </button>
        <div v-for="cat in categoryOptions" :key="cat.id" class="category-row">
          <button
            type="button"
            class="category-item"
            :class="{ active: filters.categoryId === cat.id }"
            :title="cat.label.replace(/\s/g, '')"
            @click="selectCategory(cat.id)"
          >
            <span>{{ cat.label }}</span>
            <span class="category-count">{{ cat.count }}</span>
          </button>
          <el-button
            class="category-remove"
            link
            :icon="Delete"
            title="删除分类（条目分类将被置空）"
            @click="handleDeleteCategory(cat.id, cat.label.replace(/\s/g, ''))"
          />
        </div>
        <p class="panel-tip">最多三层，删除分类不会删除条目</p>
      </aside>

      <!-- 右侧列表 -->
      <section v-reveal="80" v-spotlight class="page-card list-card">
        <div class="filter-bar">
          <el-input
            v-model="keywordInput"
            class="filter-keyword"
            placeholder="按标题、摘要、正文搜索"
            clearable
            :prefix-icon="Search"
            @input="handleKeywordInput"
            @clear="handleKeywordClear"
          />
          <el-select v-model="filters.status" class="filter-select" placeholder="全部状态" @change="onFilterChange">
            <el-option label="全部状态" value="" />
            <el-option v-for="opt in KNOWLEDGE_STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-select v-model="filters.tagId" class="filter-select" clearable placeholder="全部标签" @change="onFilterChange">
            <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
          <el-select v-model="filters.sort" class="filter-select filter-sort" @change="onFilterChange">
            <el-option v-for="opt in KNOWLEDGE_SORT_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>

        <div v-if="loading" class="list-skeleton"><el-skeleton :rows="6" animated /></div>

        <div v-else-if="errorMessage" class="state-block">
          <el-icon class="state-icon"><WarningFilled /></el-icon>
          <p class="state-title">知识列表加载失败</p>
          <p class="state-desc">{{ errorMessage }}</p>
          <el-button type="primary" :icon="Refresh" @click="fetchList">重试</el-button>
        </div>

        <div v-else-if="list.length === 0" class="state-block state-empty">
          <EmptyState
            :title="isFiltered ? '没有符合条件的知识条目' : '还没有知识条目'"
            :icon="Collection"
            action-text="新建知识"
            guide-section="knowledge"
            :suggestions="[
              '状态选「已发布」才会进入全局检索，草稿不会',
              '分类最多三层，标签是扁平关键词',
              '正文支持受限 Markdown，代码块用三反引号并标语言'
            ]"
            @action="openCreateDialog"
          >
            <el-button v-if="isFiltered" @click="resetFilters">清空筛选</el-button>
          </EmptyState>
        </div>

        <template v-else>
          <el-table :data="list" row-key="id" class="knowledge-table">
            <el-table-column label="标题" min-width="190">
              <template #default="{ row }">
                <button type="button" class="knowledge-title-link" :title="row.title" @click="goDetail(row.id)">
                  {{ row.title }}
                </button>
                <span class="row-summary">{{ row.summary }}</span>
              </template>
            </el-table-column>
            <el-table-column label="分类" width="130">
              <template #default="{ row }">
                <span v-if="row.categoryName" class="text-plain">{{ row.categoryName }}</span>
                <span v-else class="text-muted">未分类</span>
              </template>
            </el-table-column>
            <el-table-column label="标签" min-width="150">
              <template #default="{ row }">
                <el-tag
                  v-for="tag in (row as KnowledgeVO).tags"
                  :key="tag.id"
                  size="small"
                  class="row-tag"
                  :style="tag.color ? { borderColor: tag.color, color: tag.color } : undefined"
                  effect="plain"
                >{{ tag.name }}</el-tag>
                <span v-if="!(row as KnowledgeVO).tags?.length" class="text-muted">—</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <span class="status-pill" :class="knowledgeStatusClass((row as KnowledgeVO).status)">
                  {{ KNOWLEDGE_STATUS_LABELS[(row as KnowledgeVO).status] }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="浏览" width="80" prop="viewCount" />
            <el-table-column label="更新时间" width="165">
              <template #default="{ row }">{{ formatDateTime((row as KnowledgeVO).updatedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openEditDialog((row as KnowledgeVO))">编辑</el-button>
                <el-button link type="danger" @click="handleDelete((row as KnowledgeVO))">删除</el-button>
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
      </section>
    </div>

    <!-- 新建 / 编辑知识 -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑知识条目' : '新建知识条目'" width="720px" destroy-on-close>
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="120" show-word-limit placeholder="不超过 120 字" />
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="9" placeholder="支持 Markdown（受限渲染）" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.categoryId" clearable placeholder="未分类" class="form-full">
            <el-option v-for="opt in categoryOptions" :key="opt.id" :label="opt.label" :value="opt.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="关联项目">
          <el-select v-model="form.projectId" clearable placeholder="未关联" class="form-full">
            <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio v-for="opt in KNOWLEDGE_STATUS_OPTIONS" :key="opt.value" :value="opt.value">{{ opt.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="form.keywords" placeholder="逗号分隔，用于检索" />
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="form.tagIds" multiple clearable placeholder="选择本人标签" class="form-full">
            <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitKnowledge">保存</el-button>
      </template>
    </el-dialog>

    <!-- 新建分类 -->
    <el-dialog v-model="categoryDialogVisible" title="新建分类" width="440px" destroy-on-close>
      <el-form :model="categoryForm" label-width="88px">
        <el-form-item label="名称" required><el-input v-model="categoryForm.name" maxlength="50" /></el-form-item>
        <el-form-item label="父分类">
          <el-select v-model="categoryForm.parentId" clearable placeholder="顶级分类" class="form-full">
            <el-option v-for="opt in categoryOptions" :key="opt.id" :label="opt.label" :value="opt.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="categoryDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCategory">保存</el-button>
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
          <el-tag size="small" effect="plain" :style="tag.color ? { borderColor: tag.color, color: tag.color } : undefined">
            {{ tag.name }}
          </el-tag>
          <el-button link type="danger" :icon="Delete" @click="handleDeleteTag(tag)">删除</el-button>
        </div>
      </div>
      <p class="panel-tip">删除标签只解除关联，不会删除知识条目或代码片段</p>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter, type LocationQueryRaw } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Collection, Delete, Plus, Refresh, Search, WarningFilled } from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  DEFAULT_KNOWLEDGE_SORT,
  KNOWLEDGE_SORT_OPTIONS,
  KNOWLEDGE_STATUS_LABELS,
  KNOWLEDGE_STATUS_OPTIONS,
  createCategoryApi,
  createKnowledgeApi,
  createTagApi,
  deleteCategoryApi,
  deleteKnowledgeApi,
  deleteTagApi,
  flattenCategories,
  formatDateTime,
  getKnowledgeApi,
  knowledgeStatusClass,
  listCategoriesApi,
  listKnowledgeApi,
  listTagsApi,
  updateKnowledgeApi,
  type CategoryVO,
  type KnowledgeSort,
  type KnowledgeStatus,
  type KnowledgeVO,
  type TagVO
} from '@/api/knowledge'
import { getErrorMessage } from '@/api/request'
import { listProjectsApi, type ProjectVO } from '@/api/project'

const route = useRoute()
const router = useRouter()
const PAGE_SIZES = [10, 20, 50]

const filters = reactive<{
  keyword: string
  status: KnowledgeStatus | ''
  tagId: string
  categoryId: string
  sort: KnowledgeSort
}>({ keyword: '', status: '', tagId: '', categoryId: '', sort: DEFAULT_KNOWLEDGE_SORT })
const pagination = reactive({ page: 1, size: 10 })
const keywordInput = ref('')

const loading = ref(false)
const errorMessage = ref('')
const list = ref<KnowledgeVO[]>([])
const total = ref(0)
const categories = ref<CategoryVO[]>([])
const tags = ref<TagVO[]>([])
const projects = ref<ProjectVO[]>([])

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref('')
const categoryDialogVisible = ref(false)
const tagDialogVisible = ref(false)
const newTagName = ref('')

interface KnowledgeForm {
  title: string
  content: string
  categoryId: string
  projectId: string
  status: KnowledgeStatus
  keywords: string
  tagIds: string[]
  version: number
}
const form = reactive<KnowledgeForm>({
  title: '', content: '', categoryId: '', projectId: '', status: 1,
  keywords: '', tagIds: [], version: 0
})
const categoryForm = reactive({ name: '', parentId: '' })

let keywordTimer: ReturnType<typeof setTimeout> | null = null
let fetchSeq = 0

const categoryOptions = computed(() => flattenCategories(categories.value))
const isFiltered = computed(
  () => filters.keyword !== '' || filters.status !== '' || filters.tagId !== '' || filters.categoryId !== ''
)

/* ---------- URL query 同步 ---------- */

function queryText(value: unknown): string {
  if (Array.isArray(value)) return typeof value[0] === 'string' ? value[0] : ''
  return typeof value === 'string' ? value : ''
}

function applyRouteQuery() {
  filters.keyword = queryText(route.query.keyword)
  keywordInput.value = filters.keyword
  const status = queryText(route.query.status)
  filters.status = status === '0' || status === '1' || status === '2' ? (Number(status) as KnowledgeStatus) : ''
  filters.tagId = queryText(route.query.tagId)
  filters.categoryId = queryText(route.query.categoryId)
  const sort = queryText(route.query.sort)
  filters.sort = KNOWLEDGE_SORT_OPTIONS.some((o) => o.value === sort) ? (sort as KnowledgeSort) : DEFAULT_KNOWLEDGE_SORT
  const page = Number(queryText(route.query.page))
  const size = Number(queryText(route.query.size))
  pagination.page = Number.isInteger(page) && page > 0 ? page : 1
  pagination.size = PAGE_SIZES.includes(size) ? size : 10
}

function syncUrl() {
  const query: LocationQueryRaw = {}
  if (filters.keyword) query.keyword = filters.keyword
  if (filters.status !== '') query.status = String(filters.status)
  if (filters.tagId) query.tagId = filters.tagId
  if (filters.categoryId) query.categoryId = filters.categoryId
  if (filters.sort !== DEFAULT_KNOWLEDGE_SORT) query.sort = filters.sort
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
    const result = await listKnowledgeApi({
      page: pagination.page,
      size: pagination.size,
      keyword: filters.keyword || undefined,
      status: filters.status === '' ? undefined : filters.status,
      tagId: filters.tagId || undefined,
      categoryId: filters.categoryId || undefined,
      sort: filters.sort
    })
    if (seq !== fetchSeq) return
    list.value = result.records
    total.value = result.total
  } catch (error) {
    if (seq !== fetchSeq) return
    errorMessage.value = getErrorMessage(error, '知识列表加载失败')
  } finally {
    if (seq === fetchSeq) loading.value = false
  }
}

async function fetchMeta() {
  try {
    const [cats, tagList, projectResult] = await Promise.all([
      listCategoriesApi(), listTagsApi(), listProjectsApi({ size: 100 })
    ])
    categories.value = cats
    tags.value = tagList
    projects.value = projectResult.records
  } catch (error) {
    ElMessage.warning(getErrorMessage(error, '分类/标签/项目加载失败'))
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
  keywordTimer = setTimeout(() => {
    filters.keyword = keywordInput.value.trim()
    onFilterChange()
  }, 300)
}
function handleKeywordClear() {
  if (keywordTimer) clearTimeout(keywordTimer)
  filters.keyword = ''
  keywordInput.value = ''
  onFilterChange()
}
function selectCategory(id: string) {
  filters.categoryId = id
  onFilterChange()
}
function resetFilters() {
  filters.keyword = ''
  filters.status = ''
  filters.tagId = ''
  filters.categoryId = ''
  filters.sort = DEFAULT_KNOWLEDGE_SORT
  keywordInput.value = ''
  pagination.page = 1
  syncUrl()
  void fetchList()
}
function handlePageChange(page: number) {
  pagination.page = page
  syncUrl()
  void fetchList()
}
function handleSizeChange(size: number) {
  pagination.size = size
  pagination.page = 1
  syncUrl()
  void fetchList()
}
function goDetail(id: string) {
  void router.push({ name: 'knowledge-detail', params: { id } })
}

/* ---------- 知识条目增删改 ---------- */

function openCreateDialog() {
  editingId.value = ''
  Object.assign(form, {
    title: '', content: '', categoryId: filters.categoryId, projectId: '', status: 1,
    keywords: '', tagIds: [], version: 0
  } satisfies KnowledgeForm)
  dialogVisible.value = true
}
async function openEditDialog(row: KnowledgeVO) {
  editingId.value = row.id
  Object.assign(form, {
    title: row.title, content: '', categoryId: row.categoryId ?? '', projectId: row.projectId ?? '',
    status: row.status, keywords: row.keywords ?? '', tagIds: row.tags.map((t) => t.id), version: row.version
  } satisfies KnowledgeForm)
  // API-16 列表不含正文，编辑前从 API-40 回填，避免误以为正文为空
  try {
    const detail = await getKnowledgeApi(row.id, true)
    form.content = detail.content ?? ''
  } catch (error) {
    ElMessage.warning(getErrorMessage(error, '正文加载失败，留空则保留原正文'))
  }
  dialogVisible.value = true
}
async function submitKnowledge() {
  if (!form.title.trim()) { ElMessage.warning('标题不能为空'); return }
  if (!form.content.trim() && !editingId.value) { ElMessage.warning('正文不能为空'); return }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateKnowledgeApi(editingId.value, {
        version: form.version,
        title: form.title,
        ...(form.content.trim() ? { content: form.content } : {}),
        categoryId: form.categoryId || '0',
        projectId: form.projectId || '0',
        status: form.status,
        keywords: form.keywords,
        tagIds: form.tagIds
      })
    } else {
      await createKnowledgeApi({
        title: form.title, content: form.content,
        categoryId: form.categoryId || undefined,
        projectId: form.projectId || undefined,
        status: form.status,
        keywords: form.keywords,
        tagIds: form.tagIds
      })
    }
    ElMessage.success(editingId.value ? '已保存' : '已创建')
    dialogVisible.value = false
    refreshAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '保存失败'))
  } finally {
    submitting.value = false
  }
}
async function handleDelete(row: KnowledgeVO) {
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》？将同时清除其标签、关联与检索索引。`, '删除知识条目', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteKnowledgeApi(row.id)
    ElMessage.success('已删除')
    refreshAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '删除失败'))
  }
}

/* ---------- 分类与标签维护 ---------- */

function openCategoryDialog() {
  categoryForm.name = ''
  categoryForm.parentId = filters.categoryId
  categoryDialogVisible.value = true
}
async function submitCategory() {
  if (!categoryForm.name.trim()) { ElMessage.warning('分类名称不能为空'); return }
  try {
    await createCategoryApi({ name: categoryForm.name, parentId: categoryForm.parentId || undefined })
    ElMessage.success('分类已创建')
    categoryDialogVisible.value = false
    void fetchMeta()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '新建分类失败'))
  }
}
async function handleDeleteCategory(id: string, name: string) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${name}」及其子分类？这些分类下的条目会变为未分类，条目本身保留。`, '删除分类', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteCategoryApi(id)
    ElMessage.success('分类已删除')
    if (filters.categoryId === id) { filters.categoryId = ''; syncUrl() }
    refreshAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '删除分类失败'))
  }
}
async function submitTag() {
  if (!newTagName.value.trim()) { ElMessage.warning('标签名称不能为空'); return }
  try {
    await createTagApi({ name: newTagName.value })
    newTagName.value = ''
    ElMessage.success('标签已创建')
    void fetchMeta()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '新建标签失败'))
  }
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
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '删除标签失败'))
  }
}

onMounted(() => { applyRouteQuery(); refreshAll() })
onBeforeUnmount(() => { if (keywordTimer) clearTimeout(keywordTimer) })
</script>

<style scoped>
.knowledge-layout { display: flex; gap: var(--devos-space-md); align-items: flex-start; }
.category-panel { width: 212px; flex: 0 0 212px; padding: 14px 10px; }
.list-card { flex: 1; min-width: 0; padding: 16px; }
.head-actions { display: flex; gap: 8px; }
.panel-head { display: flex; align-items: center; justify-content: space-between; padding: 0 6px 10px; }
.panel-title { font-size: 14px; font-weight: 600; }
.panel-tip { margin: 12px 6px 0; font-size: 11.5px; color: var(--devos-color-text-muted); line-height: 1.6; }
.category-row { display: flex; align-items: center; gap: 2px; }
.category-item {
  display: flex; align-items: center; justify-content: space-between; gap: 8px;
  flex: 1; min-width: 0; padding: 8px 10px; border: 0; border-radius: var(--devos-radius-btn);
  background: transparent; color: var(--devos-color-text-secondary); font-size: 13px;
  font-family: inherit; text-align: left; cursor: pointer;
}
.category-item span:first-child { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.category-item:hover { background: var(--devos-color-primary-soft); }
.category-item.active { background: var(--devos-color-primary-light); color: var(--devos-color-primary); font-weight: 600; }
.category-count { font-size: 11.5px; color: var(--devos-color-text-muted); }
.category-remove { opacity: 0; }
.category-row:hover .category-remove { opacity: 1; }
.filter-bar { display: flex; gap: 10px; margin-bottom: 16px; flex-wrap: wrap; }
.filter-keyword { width: 240px; }
.filter-select { width: 140px; }
.filter-sort { width: 140px; }
.list-skeleton { padding: 12px; }
.state-block { padding: 46px 20px; text-align: center; color: var(--devos-color-text-secondary); }
.state-icon { font-size: 30px; color: var(--devos-color-warning); }
.state-title { margin: 10px 0 4px; font-size: 14px; color: var(--devos-color-text); }
.state-desc { margin: 0 0 14px; font-size: 12.5px; }
.state-empty { padding: 12px; }
.empty-actions { display: flex; justify-content: center; gap: 8px; }
.knowledge-title-link {
  display: block; max-width: 100%; padding: 0; border: 0; background: none;
  color: var(--devos-color-primary); font-family: inherit; font-size: 13px; font-weight: 600;
  text-align: left; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; cursor: pointer;
}
.knowledge-title-link:hover { text-decoration: underline; }
.row-summary {
  display: block; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  color: var(--devos-color-text-muted); font-size: 11.5px;
}
.row-tag { margin-right: 4px; }
.text-muted { color: var(--devos-color-text-muted); }
.text-plain { color: var(--devos-color-text-secondary); }
.status-pill {
  display: inline-block; padding: 2px 9px; border-radius: 999px; font-size: 11.5px; font-weight: 600;
  border: 1px solid transparent;
}
.status-0 { background: rgba(255, 255, 255, 0.07); color: var(--devos-color-text-secondary); border-color: rgba(255, 255, 255, 0.14); }
.status-1 { background: var(--el-color-success-light-9); color: var(--devos-color-success); border-color: var(--el-color-success-light-7); }
.status-2 { background: var(--el-color-warning-light-9); color: var(--devos-color-warning); border-color: var(--el-color-warning-light-7); }
.pagination-bar { display: flex; justify-content: flex-end; margin-top: 14px; }
.form-full { width: 100%; }
.tag-create { display: flex; gap: 8px; margin-bottom: 14px; }
.tag-empty { padding: 24px; text-align: center; color: var(--devos-color-text-muted); font-size: 12.5px; }
.tag-list { max-height: 320px; overflow-y: auto; }
.tag-row { display: flex; align-items: center; justify-content: space-between; padding: 7px 4px; border-bottom: 1px solid var(--devos-color-border-light); }
</style>
