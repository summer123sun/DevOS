<template>
  <div class="knowledge-detail-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">知识详情</h2>
        <p class="page-desc">正文、标签、关联项目与相关记录</p>
      </div>
      <el-button :icon="Back" @click="goList">返回列表</el-button>
    </div>

    <div v-if="loading" class="page-card detail-loading"><el-skeleton :rows="10" animated /></div>
    <div v-else-if="errorMessage" class="page-card state-block">
      <el-icon class="state-icon"><WarningFilled /></el-icon>
      <p class="state-title">详情加载失败</p>
      <p class="state-desc">{{ errorMessage }}</p>
      <el-button type="primary" :icon="Refresh" @click="fetchAll">重试</el-button>
    </div>

    <div v-else-if="detail" class="detail-layout">
      <!-- 左栏：分类树 -->
      <aside class="page-card side-card">
        <div class="side-title">分类</div>
        <button type="button" class="side-item" @click="goListWithCategory('')">全部知识</button>
        <button
          v-for="cat in categoryOptions"
          :key="cat.id"
          type="button"
          class="side-item"
          :class="{ active: detail.category?.id === cat.id }"
          @click="goListWithCategory(cat.id)"
        >{{ cat.label }}</button>
        <p class="panel-tip">点击分类返回列表查看该分类条目</p>
      </aside>

      <!-- 中栏：正文 -->
      <main class="page-card content-card">
        <div class="content-head">
          <h3 class="content-title">{{ detail.title }}</h3>
          <div class="content-meta">
            <span class="status-pill" :class="knowledgeStatusClass(detail.status)">
              {{ KNOWLEDGE_STATUS_LABELS[detail.status] }}
            </span>
            <span v-if="detail.category" class="meta-chip">{{ detail.category.name }}</span>
            <span class="meta-text">{{ KNOWLEDGE_SOURCE_LABELS[detail.sourceType ?? 1] }}</span>
            <span class="meta-text">浏览 {{ detail.viewCount }}</span>
            <span class="meta-text">{{ formatDateTime(detail.updatedAt) }}</span>
          </div>
          <div class="content-tags">
            <el-tag v-for="tag in detail.tags" :key="tag.id" size="small" effect="plain" class="row-tag">
              {{ tag.name }}
            </el-tag>
            <span v-if="!detail.tags.length" class="text-muted">暂无标签</span>
          </div>
        </div>
        <div class="content-body">
          <MarkdownPreview v-if="detail.content" :source="detail.content" />
          <el-empty v-else description="暂无正文" :image-size="80" />
        </div>
      </main>

      <!-- 右栏：信息与操作 -->
      <aside class="right-column">
        <section class="page-card side-card">
          <div class="side-title">状态与操作</div>
          <div class="info-row">
            <span class="info-label">状态</span>
            <el-select v-model="targetStatus" size="small" class="info-select">
              <el-option v-for="opt in KNOWLEDGE_STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </div>
          <el-button size="small" type="primary" plain class="side-action" @click="submitStatus">切换状态</el-button>
          <div class="info-actions">
            <el-button size="small" :icon="Edit" @click="openEditDialog">编辑</el-button>
            <el-button size="small" type="danger" plain :icon="Delete" @click="handleDelete">删除</el-button>
          </div>
          <div class="info-line">创建 {{ formatDateTime(detail.createdAt) }}</div>
          <div class="info-line">更新 {{ formatDateTime(detail.updatedAt) }}</div>
          <div class="info-line" v-if="detail.keywords">关键词 {{ detail.keywords }}</div>
        </section>

        <section class="page-card side-card">
          <div class="side-title">标签</div>
          <el-select v-model="selectedTagIds" multiple clearable size="small" placeholder="选择本人标签" class="side-full">
            <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
          <el-button size="small" plain class="side-action" @click="submitTags">保存标签</el-button>
          <p class="panel-tip">标签来自本人标签库，删除标签不会删除正文</p>
        </section>

        <section class="page-card side-card">
          <div class="side-title">关联项目</div>
          <div v-if="detail.projects.length" class="project-list">
            <div v-for="p in detail.projects" :key="p.id" class="project-link" @click="goProject(p.id)">{{ p.name }}</div>
          </div>
          <p v-else class="text-muted side-empty">未关联项目</p>
          <el-select v-model="linkProjectId" clearable size="small" placeholder="选择本人项目" class="side-full">
            <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
          <el-button size="small" plain class="side-action" @click="submitLink">关联项目</el-button>
        </section>

        <section class="page-card side-card">
          <div class="side-title">相关记录</div>
          <div v-if="links.length" class="link-list">
            <div v-for="link in links" :key="link.id" class="link-row">
              <button type="button" class="link-title" @click="goRoute(link.counterpartRoute)">
                {{ link.counterpartTypeName }} · {{ link.counterpartTitle }}
              </button>
              <el-button link :icon="Close" title="解除关联" @click="handleUnlink(link)" />
            </div>
          </div>
          <p v-else class="text-muted side-empty">暂无关联记录</p>
        </section>
      </aside>
    </div>

    <!-- 编辑知识 -->
    <el-dialog v-model="dialogVisible" title="编辑知识条目" width="720px" destroy-on-close>
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required><el-input v-model="form.title" maxlength="120" show-word-limit /></el-form-item>
        <el-form-item label="正文" required><el-input v-model="form.content" type="textarea" :rows="9" /></el-form-item>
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
        <el-form-item label="关键词"><el-input v-model="form.keywords" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Back, Close, Delete, Edit, Refresh, WarningFilled } from '@element-plus/icons-vue'
import {
  KNOWLEDGE_SOURCE_LABELS,
  KNOWLEDGE_STATUS_LABELS,
  KNOWLEDGE_STATUS_OPTIONS,
  deleteKnowledgeApi,
  deleteLinkApi,
  flattenCategories,
  formatDateTime,
  getKnowledgeApi,
  knowledgeStatusClass,
  linkKnowledgeApi,
  listCategoriesApi,
  listLinksApi,
  listTagsApi,
  setKnowledgeTagsApi,
  updateKnowledgeApi,
  type CategoryVO,
  type KnowledgeDetailVO,
  type KnowledgeStatus,
  type LinkItemVO,
  type TagVO
} from '@/api/knowledge'
import { listProjectsApi, type ProjectVO } from '@/api/project'
import { getErrorMessage } from '@/api/request'
import MarkdownPreview from '@/components/MarkdownPreview.vue'

const route = useRoute()
const router = useRouter()
const knowledgeId = computed(() => {
  const value = route.params.id
  return Array.isArray(value) ? value[0] : String(value ?? '')
})

const loading = ref(false)
const errorMessage = ref('')
const detail = ref<KnowledgeDetailVO | null>(null)
const categories = ref<CategoryVO[]>([])
const tags = ref<TagVO[]>([])
const projects = ref<ProjectVO[]>([])
const links = ref<LinkItemVO[]>([])
const targetStatus = ref<KnowledgeStatus>(1)
const selectedTagIds = ref<string[]>([])
const linkProjectId = ref('')
const dialogVisible = ref(false)
const form = reactive({ title: '', content: '', categoryId: '', projectId: '', keywords: '' })

const categoryOptions = computed(() => flattenCategories(categories.value))

async function fetchAll() {
  if (!knowledgeId.value) { errorMessage.value = '缺少知识条目 ID'; return }
  loading.value = true
  errorMessage.value = ''
  try {
    const [item, cats, tagList, projectResult, linkList] = await Promise.all([
      getKnowledgeApi(knowledgeId.value, true),
      listCategoriesApi(),
      listTagsApi(),
      listProjectsApi({ size: 100 }),
      listLinksApi(2, knowledgeId.value)
    ])
    detail.value = item
    categories.value = cats
    tags.value = tagList
    projects.value = projectResult.records
    links.value = linkList
    targetStatus.value = item.status
    selectedTagIds.value = item.tags.map((t) => t.id)
    Object.assign(form, {
      title: item.title, content: item.content ?? '', categoryId: item.category?.id ?? '',
      projectId: item.projects[0]?.id ?? '', keywords: item.keywords ?? ''
    })
  } catch (error) {
    errorMessage.value = getErrorMessage(error, '详情加载失败')
    detail.value = null
  } finally {
    loading.value = false
  }
}

function goList() { void router.push({ name: 'knowledge' }) }
function goListWithCategory(id: string) {
  void router.push({ name: 'knowledge', query: id ? { categoryId: id } : {} })
}
function goProject(id: string) { void router.push(`/projects/${id}`) }
function goRoute(path: string) { if (path) void router.push(path) }

async function submitStatus() {
  if (!detail.value) return
  try {
    await updateKnowledgeApi(detail.value.id, { version: detail.value.version, status: targetStatus.value })
    ElMessage.success('状态已更新')
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '状态切换失败')) }
}
function openEditDialog() { dialogVisible.value = true }
async function submitEdit() {
  if (!detail.value) return
  if (!form.title.trim()) { ElMessage.warning('标题不能为空'); return }
  try {
    await updateKnowledgeApi(detail.value.id, {
      version: detail.value.version,
      title: form.title,
      content: form.content,
      categoryId: form.categoryId || '0',
      projectId: form.projectId || '0',
      keywords: form.keywords
    })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '保存失败')) }
}
async function submitTags() {
  if (!detail.value) return
  try {
    await setKnowledgeTagsApi(detail.value.id, selectedTagIds.value)
    ElMessage.success('标签已更新')
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '标签保存失败')) }
}
async function submitLink() {
  if (!detail.value) return
  if (!linkProjectId.value) { ElMessage.warning('请先选择项目'); return }
  try {
    await linkKnowledgeApi(detail.value.id, { dstType: 1, dstId: linkProjectId.value, relation: 'belong' })
    linkProjectId.value = ''
    ElMessage.success('已关联项目')
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '关联失败')) }
}
async function handleUnlink(link: LinkItemVO) {
  try {
    await ElMessageBox.confirm(`确定解除与「${link.counterpartTitle}」的关联？`, '解除关联', {
      type: 'warning', confirmButtonText: '解除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteLinkApi(link.id)
    ElMessage.success('已解除关联')
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '解除失败')) }
}
async function handleDelete() {
  if (!detail.value) return
  try {
    await ElMessageBox.confirm(`确定删除《${detail.value.title}》？将同时清除标签、关联与检索索引。`, '删除知识条目', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteKnowledgeApi(detail.value.id)
    ElMessage.success('已删除')
    goList()
  } catch (error) { ElMessage.error(getErrorMessage(error, '删除失败')) }
}

onMounted(() => { void fetchAll() })
</script>

<style scoped>
.detail-layout { display: grid; grid-template-columns: 190px minmax(0, 1fr) 256px; gap: var(--devos-space-md); align-items: start; }
.side-card { padding: 14px; }
.right-column { display: flex; flex-direction: column; gap: var(--devos-space-md); }
.side-title { margin-bottom: 10px; font-size: 13.5px; font-weight: 600; }
.side-item {
  display: block; width: 100%; padding: 7px 9px; border: 0; border-radius: var(--devos-radius-btn);
  background: none; color: var(--devos-color-text-secondary); font-family: inherit; font-size: 12.5px;
  text-align: left; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; cursor: pointer;
}
.side-item:hover { background: var(--devos-color-primary-soft); }
.side-item.active { background: var(--devos-color-primary-light); color: var(--devos-color-primary); font-weight: 600; }
.panel-tip { margin: 10px 2px 0; font-size: 11.5px; color: var(--devos-color-text-muted); line-height: 1.6; }
.content-card { padding: 22px 26px; min-height: 480px; }
.content-head { padding-bottom: 14px; border-bottom: 1px solid var(--devos-color-border-light); }
.content-title { margin: 0 0 10px; font-size: 19px; font-weight: 600; }
.content-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
.meta-chip { padding: 2px 9px; border-radius: 999px; background: var(--devos-color-primary-light); color: var(--devos-color-primary); font-size: 11.5px; }
.meta-text { font-size: 11.5px; color: var(--devos-color-text-muted); }
.content-tags { margin-top: 10px; }
.row-tag { margin-right: 5px; }
.content-body { padding-top: 18px; }
.detail-loading { padding: 22px; }
.state-block { padding: 46px 20px; text-align: center; color: var(--devos-color-text-secondary); }
.state-icon { font-size: 30px; color: var(--devos-color-warning); }
.state-title { margin: 10px 0 4px; font-size: 14px; color: var(--devos-color-text); }
.state-desc { margin: 0 0 14px; font-size: 12.5px; }
.status-pill { display: inline-block; padding: 2px 9px; border-radius: 999px; font-size: 11.5px; font-weight: 600; border: 1px solid transparent; }
.status-0 { background: rgba(255, 255, 255, 0.07); color: var(--devos-color-text-secondary); border-color: rgba(255, 255, 255, 0.14); }
.status-1 { background: var(--el-color-success-light-9); color: var(--devos-color-success); border-color: var(--el-color-success-light-7); }
.status-2 { background: var(--el-color-warning-light-9); color: var(--devos-color-warning); border-color: var(--el-color-warning-light-7); }
.info-row { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.info-label { font-size: 12.5px; color: var(--devos-color-text-secondary); }
.info-select { width: 110px; }
.side-action { width: 100%; margin-top: 10px; }
.side-full { width: 100%; }
.info-actions { display: flex; gap: 8px; margin-top: 10px; }
.info-line { margin-top: 8px; font-size: 11.5px; color: var(--devos-color-text-muted); }
.project-list, .link-list { margin-bottom: 10px; }
.project-link {
  padding: 6px 8px; border-radius: var(--devos-radius-btn); background: var(--devos-color-primary-soft);
  color: var(--devos-color-primary); font-size: 12.5px; cursor: pointer; overflow: hidden;
  text-overflow: ellipsis; white-space: nowrap;
}
.project-link:hover { background: var(--devos-color-primary-light); }
.link-row { display: flex; align-items: center; justify-content: space-between; gap: 6px; padding: 5px 0; border-bottom: 1px solid var(--devos-color-border-light); }
.link-title {
  flex: 1; min-width: 0; padding: 0; border: 0; background: none; color: var(--devos-color-primary);
  font-family: inherit; font-size: 12px; text-align: left; overflow: hidden; text-overflow: ellipsis;
  white-space: nowrap; cursor: pointer;
}
.side-empty { margin: 0 0 10px; font-size: 12px; }
.text-muted { color: var(--devos-color-text-muted); }
.form-full { width: 100%; }
@media (max-width: 1180px) {
  .detail-layout { grid-template-columns: 170px minmax(0, 1fr); }
  .right-column { grid-column: 1 / -1; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
