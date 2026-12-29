<template>
  <div class="snippet-detail-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">代码详情</h2>
        <p class="page-desc">代码正文、标签、所属项目与相关记录</p>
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
      <!-- 左栏：信息与操作 -->
      <aside class="info-column">
        <section class="page-card side-card">
          <div class="side-title">片段信息</div>
          <h3 class="info-title">{{ detail.title }}</h3>
          <div class="info-meta">
            <span class="language-pill" :class="`lang-${detail.language}`">
              {{ SNIPPET_LANGUAGE_LABELS[detail.language] }}
            </span>
            <span class="meta-text">{{ detail.copyCount }} 次复制</span>
          </div>
          <div class="info-line" v-if="detail.description">{{ detail.description }}</div>
          <div class="info-line" v-if="detail.projectName">
            所属项目 <button type="button" class="inline-link" @click="goProject(detail!.projectId!)">{{ detail.projectName }}</button>
          </div>
          <div class="info-line">创建 {{ formatDateTime(detail.createdAt) }}</div>
          <div class="info-line">更新 {{ formatDateTime(detail.updatedAt) }}</div>
        </section>
        <section class="page-card side-card">
          <div class="side-title">标签</div>
          <el-tag v-for="tag in detail.tags" :key="tag.id" size="small" effect="plain" class="row-tag">{{ tag.name }}</el-tag>
          <span v-if="!detail.tags.length" class="text-muted">暂无标签（可在列表页编辑）</span>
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
        <section class="page-card side-card">
          <div class="side-title">操作</div>
          <div class="info-actions">
            <el-button size="small" :icon="Edit" @click="openEditDialog">编辑</el-button>
            <el-button size="small" type="danger" plain :icon="Delete" @click="handleDelete">删除</el-button>
          </div>
        </section>
      </aside>

      <!-- 右栏：代码预览 -->
      <section class="page-card code-card">
        <div class="code-head">
          <div>
            <span class="code-caption">代码正文</span>
            <span class="meta-text">{{ detail.language }} · {{ detail.code.length }} 字符</span>
          </div>
          <el-button type="primary" :icon="DocumentCopy" :loading="copying" @click="copyCurrent">复制</el-button>
        </div>
        <!-- Vue 插值自动转义，不使用 v-html -->
        <pre class="code-block"><code>{{ detail.code }}</code></pre>
      </section>
    </div>

    <!-- 编辑片段 -->
    <el-dialog v-model="dialogVisible" title="编辑代码片段" width="720px" destroy-on-close>
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required><el-input v-model="form.title" maxlength="150" show-word-limit /></el-form-item>
        <el-form-item label="语言">
          <el-select v-model="form.language" class="form-full">
            <el-option v-for="opt in SNIPPET_LANGUAGES" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="代码正文" required><el-input v-model="form.code" type="textarea" :rows="10" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" maxlength="500" /></el-form-item>
        <el-form-item label="关联项目">
          <el-select v-model="form.projectId" clearable placeholder="未关联" class="form-full">
            <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="form.tagIds" multiple clearable class="form-full">
            <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
          </el-select>
        </el-form-item>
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
import { Back, Close, Delete, DocumentCopy, Edit, Refresh, WarningFilled } from '@element-plus/icons-vue'
import {
  SNIPPET_LANGUAGES,
  SNIPPET_LANGUAGE_LABELS,
  copySnippetApi,
  deleteSnippetApi,
  formatDateTime,
  getSnippetApi,
  updateSnippetApi,
  type SnippetDetailVO,
  type SnippetLanguage
} from '@/api/snippet'
import { deleteLinkApi, listLinksApi, listTagsApi, type LinkItemVO, type TagVO } from '@/api/knowledge'
import { listProjectsApi, type ProjectVO } from '@/api/project'
import { getErrorMessage } from '@/api/request'

const route = useRoute()
const router = useRouter()
const snippetId = computed(() => {
  const value = route.params.id
  return Array.isArray(value) ? value[0] : String(value ?? '')
})

const loading = ref(false)
const errorMessage = ref('')
const detail = ref<SnippetDetailVO | null>(null)
const links = ref<LinkItemVO[]>([])
const tags = ref<TagVO[]>([])
const projects = ref<ProjectVO[]>([])
const copying = ref(false)
const dialogVisible = ref(false)
const form = reactive({
  title: '', language: 'text' as SnippetLanguage, code: '', description: '',
  projectId: '', tagIds: [] as string[]
})

async function fetchAll() {
  if (!snippetId.value) { errorMessage.value = '缺少片段 ID'; return }
  loading.value = true
  errorMessage.value = ''
  try {
    const [item, linkList, tagList, projectResult] = await Promise.all([
      getSnippetApi(snippetId.value, true),
      listLinksApi(3, snippetId.value),
      listTagsApi(),
      listProjectsApi({ size: 100 })
    ])
    detail.value = item
    links.value = linkList
    tags.value = tagList
    projects.value = projectResult.records
    Object.assign(form, {
      title: item.title, language: item.language, code: item.code,
      description: item.description ?? '', projectId: item.projectId ?? '',
      tagIds: item.tags.map((t) => t.id)
    })
  } catch (error) {
    errorMessage.value = getErrorMessage(error, '详情加载失败')
    detail.value = null
  } finally {
    loading.value = false
  }
}

function goList() { void router.push({ name: 'snippets' }) }
function goProject(id: string) { void router.push(`/projects/${id}`) }
function goRoute(path: string) { if (path) void router.push(path) }

async function copyCurrent() {
  if (!detail.value) return
  copying.value = true
  try {
    const result = await copySnippetApi(detail.value.id)
    detail.value.copyCount = result.copyCount
    try { await navigator.clipboard.writeText(result.content) } catch { /* 剪贴板不可用时仍计数 */ }
    ElMessage.success('已复制')
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '复制失败'))
  } finally {
    copying.value = false
  }
}
function openEditDialog() { dialogVisible.value = true }
async function submitEdit() {
  if (!detail.value) return
  if (!form.title.trim()) { ElMessage.warning('标题不能为空'); return }
  if (!form.code.trim()) { ElMessage.warning('代码正文不能为空'); return }
  try {
    await updateSnippetApi(detail.value.id, {
      version: detail.value.version, title: form.title, code: form.code,
      language: form.language, description: form.description,
      projectId: form.projectId || '0', tagIds: form.tagIds
    })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await fetchAll()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '保存失败'))
  }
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
    await ElMessageBox.confirm(`确定删除《${detail.value.title}》？将同时清除标签、关联与检索索引。`, '删除代码片段', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteSnippetApi(detail.value.id)
    ElMessage.success('已删除')
    goList()
  } catch (error) { ElMessage.error(getErrorMessage(error, '删除失败')) }
}

onMounted(() => { void fetchAll() })
</script>

<style scoped>
.detail-layout { display: grid; grid-template-columns: 270px minmax(0, 1fr); gap: var(--devos-space-md); align-items: start; }
.info-column { display: flex; flex-direction: column; gap: var(--devos-space-md); }
.side-card { padding: 14px; }
.side-title { margin-bottom: 10px; font-size: 13.5px; font-weight: 600; }
.info-title { margin: 0 0 10px; font-size: 15px; font-weight: 600; word-break: break-word; }
.info-meta { display: flex; align-items: center; gap: 9px; margin-bottom: 10px; }
.meta-text { font-size: 11.5px; color: var(--devos-color-text-muted); }
.info-line { margin-top: 8px; font-size: 12px; color: var(--devos-color-text-secondary); line-height: 1.6; }
.inline-link { padding: 0; border: 0; background: none; color: var(--devos-color-primary); font-family: inherit; font-size: 12px; cursor: pointer; }
.inline-link:hover { text-decoration: underline; }
.language-pill { display: inline-block; padding: 2px 9px; border-radius: 999px; background: var(--devos-color-primary-light); color: var(--devos-color-primary); font-size: 11.5px; font-weight: 600; }
.lang-sql { background: var(--el-color-warning-light-9); color: var(--devos-color-warning); }
.lang-js, .lang-ts { background: var(--el-color-success-light-9); color: var(--devos-color-success); }
.lang-vue { background: var(--el-color-success-light-9); color: var(--devos-color-success); }
.lang-shell { background: rgba(255, 255, 255, 0.07); color: var(--devos-color-text-secondary); }
.row-tag { margin: 0 5px 5px 0; }
.link-list { margin-top: 4px; }
.link-row { display: flex; align-items: center; justify-content: space-between; gap: 6px; padding: 5px 0; border-bottom: 1px solid var(--devos-color-border-light); }
.link-title { flex: 1; min-width: 0; padding: 0; border: 0; background: none; color: var(--devos-color-primary); font-family: inherit; font-size: 12px; text-align: left; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; cursor: pointer; }
.side-empty { margin: 6px 0; font-size: 12px; }
.info-actions { display: flex; gap: 8px; }
.code-card { padding: 18px; min-height: 480px; }
.code-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; }
.code-caption { margin-right: 10px; font-size: 14px; font-weight: 600; }
.code-block { margin: 0; padding: 16px 18px; border-radius: var(--devos-radius-card); background: #0c1026; color: #dce2ff; font-family: 'Consolas', 'Menlo', 'Courier New', monospace; font-size: 12.5px; line-height: 1.75; overflow-x: auto; max-height: 640px; white-space: pre; }
.detail-loading { padding: 22px; }
.state-block { padding: 46px 20px; text-align: center; color: var(--devos-color-text-secondary); }
.state-icon { font-size: 30px; color: var(--devos-color-warning); }
.state-title { margin: 10px 0 4px; font-size: 14px; color: var(--devos-color-text); }
.state-desc { margin: 0 0 14px; font-size: 12.5px; }
.text-muted { color: var(--devos-color-text-muted); }
.form-full { width: 100%; }
@media (max-width: 1080px) { .detail-layout { grid-template-columns: 1fr; } }
</style>
