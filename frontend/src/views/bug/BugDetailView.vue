<template>
  <div class="bug-detail-page">
    <div class="page-head list-head">
      <div>
        <h2 class="page-title">Bug 详情</h2>
        <p class="page-desc">现象—排查—原因—方案四段沉淀与相似历史问题</p>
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
      <!-- 左栏：四段内容 -->
      <main class="page-card content-card">
        <div class="content-head">
          <h3 class="content-title">{{ detail.title }}</h3>
          <div class="content-meta">
            <span class="status-pill" :class="bugStatusClass(detail.status)">
              {{ BUG_STATUS_LABELS[detail.status] }}
            </span>
            <span v-if="detail.projectName" class="meta-chip">{{ detail.projectName }}</span>
            <span v-if="detail.environment" class="meta-text">{{ detail.environment }}</span>
            <span class="meta-text">发生 {{ formatDateTime(detail.happenedAt) }}</span>
          </div>
        </div>

        <section class="detail-section">
          <h4 class="section-title">现象与错误信息</h4>
          <pre v-if="detail.errorMessage" class="error-block"><code>{{ detail.errorMessage }}</code></pre>
          <p v-else class="text-muted">未填写错误信息</p>
        </section>

        <section class="detail-section">
          <h4 class="section-title">复现步骤</h4>
          <p v-if="detail.reproduceStep" class="section-text">{{ detail.reproduceStep }}</p>
          <p v-else class="text-muted">暂未填写复现步骤</p>
        </section>

        <section class="detail-section">
          <h4 class="section-title">原因与解决方案</h4>
          <template v-if="detail.solution">
            <div class="solution-block">
              <div class="solution-label">根本原因</div>
              <p class="section-text">{{ detail.solution.cause || '—' }}</p>
            </div>
            <div class="solution-block">
              <div class="solution-label">解决步骤与验证</div>
              <p class="section-text">{{ detail.solution.solution || '—' }}</p>
            </div>
            <div v-if="detail.solution.refUrl" class="solution-block">
              <div class="solution-label">参考链接</div>
              <a :href="detail.solution.refUrl" target="_blank" rel="noopener noreferrer" class="ref-link">
                {{ detail.solution.refUrl }}
              </a>
            </div>
            <div class="solution-foot">
              <el-tag v-if="detail.solution.verified === 1" size="small" type="success" effect="plain">已验证</el-tag>
              <el-tag v-else size="small" type="warning" effect="plain">待验证</el-tag>
              <span class="meta-text">{{ formatDateTime(detail.solution.updatedAt) }}</span>
            </div>
          </template>
          <p v-else class="text-muted">尚未提交原因与解决方案，可在右侧面板补充</p>
        </section>
      </main>

      <!-- 右栏：状态面板 / 方案提交 / 相似问题 / 转知识 -->
      <aside class="right-column">
        <section class="page-card side-card">
          <div class="side-title">状态与操作</div>
          <div class="info-row">
            <span class="info-label">当前状态</span>
            <el-select v-model="targetStatus" size="small" class="info-select">
              <el-option v-for="opt in allowedStatusOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
          </div>
          <el-button size="small" plain class="side-action" :disabled="!canChangeStatus" @click="submitStatus">
            流转状态
          </el-button>
          <div class="info-tip">仅允许单向相邻流转 0→1→2→3</div>
          <div class="info-actions">
            <el-button size="small" :icon="Edit" @click="openEditDialog">编辑</el-button>
            <el-button size="small" type="danger" plain :icon="Delete" @click="handleDelete">删除</el-button>
          </div>
          <div class="info-line">登记 {{ formatDateTime(detail.createdAt) }}</div>
          <div class="info-line" v-if="detail.resolvedAt">解决 {{ formatDateTime(detail.resolvedAt) }}</div>
        </section>

        <section class="page-card side-card">
          <div class="side-title">提交原因与方案</div>
          <el-form :model="solutionForm" label-position="top" size="small">
            <el-form-item label="根本原因"><el-input v-model="solutionForm.cause" type="textarea" :rows="3" /></el-form-item>
            <el-form-item label="解决步骤与验证"><el-input v-model="solutionForm.solution" type="textarea" :rows="3" /></el-form-item>
            <el-form-item label="参考链接"><el-input v-model="solutionForm.refUrl" placeholder="https://..." /></el-form-item>
            <el-form-item><el-checkbox v-model="solutionForm.verified" :true-value="1" :false-value="0">已验证</el-checkbox></el-form-item>
          </el-form>
          <el-button size="small" type="primary" plain class="side-action" :loading="submittingSolution" @click="submitSolution">
            {{ detail.solution ? '更新方案' : '提交方案' }}
          </el-button>
          <div class="info-tip">提交后状态自动置「已解决」并记录解决时间</div>
        </section>

        <section class="page-card side-card">
          <div class="side-title">相似历史问题</div>
          <div v-if="similarLoading" class="side-empty"><el-skeleton :rows="3" animated /></div>
          <div v-else-if="similar.length" class="similar-list">
            <button v-for="item in similar" :key="item.id" type="button" class="similar-item" @click="goBug(item.id)">
              <span class="similar-title">{{ item.title }}</span>
              <span class="similar-meta">
                <span class="status-pill" :class="bugStatusClass(item.status)">{{ BUG_STATUS_LABELS[item.status] }}</span>
                <span v-if="item.score !== null">匹配度 {{ item.score.toFixed(2) }}</span>
              </span>
            </button>
          </div>
          <p v-else class="text-muted side-empty">暂无相似问题</p>
        </section>

        <section class="page-card side-card">
          <div class="side-title">知识沉淀</div>
          <el-button size="small" :icon="DocumentAdd" class="side-action" :loading="converting" @click="convertToKnowledge">
            转为知识条目
          </el-button>
          <div class="info-tip">以草稿态（sourceType=3）创建知识条目，可在知识库编辑后发布</div>
        </section>
      </aside>
    </div>

    <!-- 编辑 Bug -->
    <el-dialog v-model="dialogVisible" title="编辑 Bug" width="680px" destroy-on-close>
      <el-form :model="form" label-width="88px">
        <el-form-item label="标题" required><el-input v-model="form.title" maxlength="200" show-word-limit /></el-form-item>
        <el-form-item label="所属项目">
          <el-select v-model="form.projectId" clearable placeholder="未关联" class="form-full">
            <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="发生环境"><el-input v-model="form.environment" maxlength="200" /></el-form-item>
        <el-form-item label="错误信息"><el-input v-model="form.errorMessage" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="复现步骤"><el-input v-model="form.reproduceStep" type="textarea" :rows="4" /></el-form-item>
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
import { Back, Delete, DocumentAdd, Edit, Refresh, WarningFilled } from '@element-plus/icons-vue'
import {
  BUG_STATUS_LABELS,
  BUG_STATUS_OPTIONS,
  bugStatusClass,
  deleteBugApi,
  formatDateTime,
  getBugApi,
  listSimilarBugsApi,
  submitBugSolutionApi,
  updateBugApi,
  type BugDetailVO,
  type BugStatus,
  type SimilarBugVO
} from '@/api/bug'
import { createKnowledgeApi } from '@/api/knowledge'
import { listProjectsApi, type ProjectVO } from '@/api/project'
import { getErrorMessage } from '@/api/request'

const route = useRoute()
const router = useRouter()
const bugId = computed(() => {
  const value = route.params.id
  return Array.isArray(value) ? value[0] : String(value ?? '')
})

const loading = ref(false)
const errorMessage = ref('')
const detail = ref<BugDetailVO | null>(null)
const projects = ref<ProjectVO[]>([])
const similar = ref<SimilarBugVO[]>([])
const similarLoading = ref(false)

const targetStatus = ref<BugStatus>(0)
const submittingSolution = ref(false)
const solutionForm = reactive({ cause: '', solution: '', refUrl: '', verified: 0 as 0 | 1 })
const converting = ref(false)
const dialogVisible = ref(false)
const form = reactive({ title: '', environment: '', errorMessage: '', reproduceStep: '', projectId: '' })

/** 状态单向相邻流转：仅提供当前状态的下一态 */
const allowedStatusOptions = computed(() => {
  const next = detail.value ? detail.value.status + 1 : -1
  return next <= 3 && next >= 0 ? [BUG_STATUS_OPTIONS[next]] : []
})
const canChangeStatus = computed(() => allowedStatusOptions.value.length > 0 && targetStatus.value !== detail.value?.status)

async function fetchAll() {
  if (!bugId.value) { errorMessage.value = '缺少 Bug ID'; return }
  loading.value = true
  errorMessage.value = ''
  try {
    const [item, projectResult] = await Promise.all([
      getBugApi(bugId.value, true),
      listProjectsApi({ size: 100 })
    ])
    detail.value = item
    projects.value = projectResult.records
    targetStatus.value = item.status < 3 ? ((item.status + 1) as BugStatus) : item.status
    Object.assign(form, {
      title: item.title, environment: item.environment ?? '',
      errorMessage: item.errorMessage ?? '', reproduceStep: item.reproduceStep ?? '',
      projectId: item.projectId ?? ''
    })
    Object.assign(solutionForm, {
      cause: item.solution?.cause ?? '',
      solution: item.solution?.solution ?? '',
      refUrl: item.solution?.refUrl ?? '',
      verified: item.solution?.verified === 1 ? 1 : 0
    })
    await fetchSimilar()
  } catch (error) {
    errorMessage.value = getErrorMessage(error, '详情加载失败')
    detail.value = null
  } finally {
    loading.value = false
  }
}
async function fetchSimilar() {
  similarLoading.value = true
  try {
    similar.value = await listSimilarBugsApi(bugId.value)
  } catch {
    similar.value = []
  } finally {
    similarLoading.value = false
  }
}

function goList() { void router.push({ name: 'bugs' }) }
function goBug(id: string) { void router.push({ name: 'bug-detail', params: { id } }) }

async function submitStatus() {
  if (!detail.value) return
  try {
    await updateBugApi(detail.value.id, { version: detail.value.version, status: targetStatus.value })
    ElMessage.success('状态已流转')
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '状态流转失败')) }
}
function openEditDialog() { dialogVisible.value = true }
async function submitEdit() {
  if (!detail.value) return
  if (!form.title.trim()) { ElMessage.warning('标题不能为空'); return }
  try {
    await updateBugApi(detail.value.id, {
      version: detail.value.version,
      title: form.title,
      environment: form.environment,
      errorMessage: form.errorMessage,
      reproduceStep: form.reproduceStep,
      projectId: form.projectId || '0'
    })
    ElMessage.success('已保存')
    dialogVisible.value = false
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '保存失败')) }
}
async function submitSolution() {
  if (!detail.value) return
  submittingSolution.value = true
  try {
    await submitBugSolutionApi(detail.value.id, {
      cause: solutionForm.cause,
      solution: solutionForm.solution,
      refUrl: solutionForm.refUrl,
      verified: solutionForm.verified
    })
    ElMessage.success('方案已保存')
    await fetchAll()
  } catch (error) { ElMessage.error(getErrorMessage(error, '提交方案失败')) }
  finally { submittingSolution.value = false }
}
async function convertToKnowledge() {
  if (!detail.value) return
  converting.value = true
  try {
    const content = [
      `## 现象与错误信息\n${detail.value.errorMessage || '—'}`,
      `## 复现步骤\n${detail.value.reproduceStep || '—'}`,
      `## 原因\n${detail.value.solution?.cause || '—'}`,
      `## 解决方案\n${detail.value.solution?.solution || '—'}`
    ].join('\n\n')
    await createKnowledgeApi({
      title: `${detail.value.title}（排错经验）`,
      content,
      sourceType: 3,
      sourceId: detail.value.id,
      projectId: detail.value.projectId || undefined
    })
    ElMessage.success('已转为知识草稿，可在知识库编辑并发布')
  } catch (error) { ElMessage.error(getErrorMessage(error, '转换失败')) }
  finally { converting.value = false }
}
async function handleDelete() {
  if (!detail.value) return
  try {
    await ElMessageBox.confirm(`确定删除《${detail.value.title}》？将同时清除解决方案、关联与检索索引。`, '删除 Bug', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await deleteBugApi(detail.value.id)
    ElMessage.success('已删除')
    goList()
  } catch (error) { ElMessage.error(getErrorMessage(error, '删除失败')) }
}

onMounted(() => { void fetchAll() })
</script>

<style scoped>
.detail-layout { display: grid; grid-template-columns: minmax(0, 1fr) 300px; gap: var(--devos-space-md); align-items: start; }
.content-card { padding: 22px 26px; min-height: 480px; }
.content-head { padding-bottom: 14px; border-bottom: 1px solid var(--devos-color-border-light); }
.content-title { margin: 0 0 10px; font-size: 19px; font-weight: 600; }
.content-meta { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; }
.meta-chip { padding: 2px 9px; border-radius: 999px; background: var(--devos-color-primary-light); color: var(--devos-color-primary); font-size: 11.5px; }
.meta-text { font-size: 11.5px; color: var(--devos-color-text-muted); }
.detail-section { margin-top: 20px; }
.section-title { margin: 0 0 10px; font-size: 14px; font-weight: 600; color: var(--devos-color-text); }
.section-text { margin: 0; font-size: 13px; line-height: 1.8; color: var(--devos-color-text); white-space: pre-wrap; word-break: break-word; }
.error-block { margin: 0; padding: 12px 14px; border-radius: var(--devos-radius-card); background: #0c1026; color: #f9b0ba; font-family: 'Consolas', 'Menlo', 'Courier New', monospace; font-size: 12.5px; line-height: 1.7; white-space: pre-wrap; word-break: break-word; }
.solution-block { margin-bottom: 12px; padding: 10px 12px; border-radius: var(--devos-radius-btn); background: var(--devos-color-primary-soft); }
.solution-label { margin-bottom: 5px; font-size: 12px; font-weight: 600; color: var(--devos-color-primary); }
.ref-link { font-size: 12.5px; color: var(--devos-color-primary); text-decoration: underline; word-break: break-all; }
.solution-foot { display: flex; align-items: center; gap: 10px; }
.right-column { display: flex; flex-direction: column; gap: var(--devos-space-md); }
.side-card { padding: 14px; }
.side-title { margin-bottom: 10px; font-size: 13.5px; font-weight: 600; }
.info-row { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.info-label { font-size: 12.5px; color: var(--devos-color-text-secondary); }
.info-select { width: 108px; }
.side-action { width: 100%; margin-top: 10px; }
.info-tip { margin: 8px 2px 0; font-size: 11.5px; color: var(--devos-color-text-muted); line-height: 1.6; }
.info-actions { display: flex; gap: 8px; margin-top: 12px; }
.info-line { margin-top: 8px; font-size: 11.5px; color: var(--devos-color-text-muted); }
.status-pill { display: inline-block; padding: 2px 8px; border-radius: 999px; font-size: 11px; font-weight: 600; border: 1px solid transparent; }
.status-0 { background: rgba(255, 255, 255, 0.07); color: var(--devos-color-text-secondary); border-color: rgba(255, 255, 255, 0.14); }
.status-1 { background: var(--el-color-warning-light-9); color: var(--devos-color-warning); border-color: var(--el-color-warning-light-7); }
.status-2 { background: var(--el-color-success-light-9); color: var(--devos-color-success); border-color: var(--el-color-success-light-7); }
.status-3 { background: var(--devos-color-primary-light); color: var(--devos-color-primary); border-color: var(--el-color-primary-light-7); }
.similar-list { display: flex; flex-direction: column; gap: 6px; }
.similar-item { display: flex; flex-direction: column; gap: 5px; width: 100%; padding: 8px 9px; border: 1px solid var(--devos-color-border-light); border-radius: var(--devos-radius-btn); background: none; font-family: inherit; text-align: left; cursor: pointer; }
.similar-item:hover { background: var(--devos-color-primary-soft); border-color: var(--devos-color-primary-light-7); }
.similar-title { font-size: 12.5px; color: var(--devos-color-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.similar-meta { display: flex; align-items: center; gap: 8px; font-size: 11px; color: var(--devos-color-text-muted); }
.side-empty { margin: 6px 0; font-size: 12px; }
.detail-loading { padding: 22px; }
.state-block { padding: 46px 20px; text-align: center; color: var(--devos-color-text-secondary); }
.state-icon { font-size: 30px; color: var(--devos-color-warning); }
.state-title { margin: 10px 0 4px; font-size: 14px; color: var(--devos-color-text); }
.state-desc { margin: 0 0 14px; font-size: 12.5px; }
.text-muted { color: var(--devos-color-text-muted); font-size: 12.5px; }
.form-full { width: 100%; }
@media (max-width: 1080px) { .detail-layout { grid-template-columns: 1fr; } }
</style>
