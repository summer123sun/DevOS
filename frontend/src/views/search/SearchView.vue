<template>
  <div class="search-view">
    <div class="page-head">
      <h2 class="page-title">全局检索</h2>
      <p class="page-desc">在项目、知识、代码与 Bug 中统一查找；输入 <code class="inline-hint">-关键词</code> 可排除该词。</p>
    </div>

    <div v-reveal="0" v-spotlight class="page-card glass-mid aurora-edge search-panel">
      <el-input
        v-model="keyword"
        size="large"
        clearable
        placeholder="输入关键词后回车检索，例如：缓存 -redis"
        @keyup.enter="submit"
        @clear="submit"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
        <template #append>
          <el-button type="primary" :loading="loading" @click="submit">检索</el-button>
        </template>
      </el-input>

      <div class="search-filters">
        <span class="filter-label">类型</span>
        <el-checkbox-group v-model="types" class="type-group">
          <el-checkbox-button v-for="option in SEARCH_TYPE_OPTIONS" :key="option.value" :value="option.value">
            {{ option.label }}
          </el-checkbox-button>
        </el-checkbox-group>
        <el-checkbox v-model="includeArchived" @change="submit">包含已归档项目</el-checkbox>
      </div>
    </div>

    <!-- 未检索：引导态 -->
    <div v-if="!searched" v-reveal="60" class="page-card glass-mid">
      <EmptyState
        title="开始一次全局检索"
        description="检索范围仅包含当前账号保存的内容：项目、知识条目、代码片段与 Bug 记录。草稿类知识不会出现在结果中。"
        :icon="SearchIcon"
        guide-section="search"
        :suggestions="[
          '一次检索覆盖项目、知识、代码、Bug 四类资料',
          '输入 -关键词 可排除某些词，例如 缓存 -穿透',
          '中文按二字切分召回，建议输入两字以上的词'
        ]"
      />
    </div>

    <!-- 加载中 -->
    <div v-else-if="loading" class="page-card glass-bg">
      <el-skeleton :rows="6" animated />
    </div>

    <!-- 出错 -->
    <div v-else-if="errorMessage" class="page-card glass-mid">
      <EmptyState
        title="检索失败"
        :description="errorMessage"
        :icon="WarnIcon"
        action-text="重试"
        @action="run"
      />
    </div>

    <!-- 无结果 -->
    <div v-else-if="!result || result.total === 0" class="page-card glass-mid">
      <EmptyState
        title="没有找到相关内容"
        description="换一个关键词，或先把资料补充到知识库后再检索。"
        :icon="SearchIcon"
        action-text="新建知识"
        guide-section="faq"
        :suggestions="[
          '确认内容状态不是「草稿」，草稿永不参与检索',
          '归档内容要勾选「包含已归档项目」才会出现',
          '演示数据导入后请管理员执行一次索引重建'
        ]"
        @action="goCreateKnowledge"
      />
    </div>

    <!-- 有数据 -->
    <template v-else>
      <div class="page-card glass-bg result-summary">
        <div class="summary-main">
          命中 <strong class="aurora-text">{{ result.total }}</strong> 条，耗时 <strong>{{ result.took }}</strong> ms
          <span class="summary-query">关键词：{{ result.query || keyword }}</span>
        </div>
        <div class="summary-groups">
          <span
            v-for="group in result.groups"
            :key="group.type"
            class="group-chip"
            :style="{ borderColor: SEARCH_TYPE_COLORS[group.type], color: SEARCH_TYPE_COLORS[group.type] }"
          >
            {{ group.typeName }} {{ group.total }}
          </span>
          <span v-if="includeArchived" class="group-chip chip-muted">含已归档</span>
        </div>
      </div>

      <section
        v-for="(group, groupIndex) in result.groups"
        :key="group.type"
        v-reveal="60 + groupIndex * 60"
        v-spotlight
        class="page-card glass-mid group-card"
      >
        <header class="group-head">
          <span class="group-bar" :style="{ background: SEARCH_TYPE_COLORS[group.type], boxShadow: `0 0 12px ${SEARCH_TYPE_COLORS[group.type]}` }" />
          <h3 class="group-title">{{ group.typeName }}</h3>
          <span class="group-count">共 {{ group.total }} 条</span>
          <span class="group-size">本页 {{ group.records.length }} 条</span>
        </header>

        <ul class="hit-list">
          <li
            v-for="(hit, index) in visibleRecords(group)"
            :key="hit.sourceType + hit.sourceId"
            class="hit-item"
            @click="openHit(hit.route)"
          >
            <div class="hit-head">
              <span class="hit-index">{{ index + 1 }}</span>
              <span class="hit-title">{{ hit.title || '（无标题）' }}</span>
              <span class="hit-field">命中{{ SEARCH_HIT_FIELD_LABELS[hit.hitField] || hit.hitField }}</span>
              <span class="hit-score">相关度 {{ formatScore(hit.score) }}</span>
            </div>
            <!-- snippet 由服务端做 HTML 转义并加 mark 高亮，可直接渲染 -->
            <p class="hit-snippet" v-html="hit.snippet" />
            <div class="hit-foot">
              <span class="hit-time">更新于 {{ hit.updatedAt || '—' }}</span>
              <el-button link type="primary" class="hit-open">查看详情</el-button>
            </div>
          </li>
        </ul>

        <div v-if="group.records.length > PREVIEW_COUNT" class="hit-more">
          <el-button link type="primary" @click="toggleExpand(group.type)">
            {{ isExpanded(group.type) ? '收起' : `显示全部 ${group.records.length} 条` }}
          </el-button>
        </div>

        <p v-if="group.total > group.records.length" class="group-limit">
          该分类共 {{ group.total }} 条，当前展示前 {{ group.records.length }} 条；可用更精确的关键词缩小范围。
        </p>
      </section>
    </template>
  </div>
</template>

<script setup lang="ts">
import { markRaw, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search, Warning } from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import { useRevealFallback } from '@/components/revealFallback'
import {
  SEARCH_HIT_FIELD_LABELS,
  SEARCH_TYPE_COLORS,
  SEARCH_TYPE_OPTIONS,
  buildTypeParam,
  searchApi,
  type SearchGroup,
  type SearchHit,
  type SearchResult,
  type SearchSourceType
} from '@/api/search'
import { getErrorMessage } from '@/api/request'

const PREVIEW_COUNT = 5

// Aurora 错落浮现兜底：IO 不回调时按视口几何补点亮，避免卡片停在透明态
useRevealFallback()

const SearchIcon = markRaw(Search)
const WarnIcon = markRaw(Warning)

const route = useRoute()
const router = useRouter()

const keyword = ref('')
const types = ref<SearchSourceType[]>(SEARCH_TYPE_OPTIONS.map((item) => item.value))
const includeArchived = ref(false)

const loading = ref(false)
const searched = ref(false)
const errorMessage = ref('')
const result = ref<SearchResult | null>(null)
const expanded = ref<Record<string, boolean>>({})

/** URL 中的 type 参数解析为多选值；空值表示全部类型 */
function parseTypes(raw: unknown): SearchSourceType[] {
  const text = Array.isArray(raw) ? String(raw[0] ?? '') : String(raw ?? '')
  if (!text.trim()) return SEARCH_TYPE_OPTIONS.map((item) => item.value)
  const valid = text
    .split(',')
    .map((item) => item.trim())
    .filter((item): item is SearchSourceType => SEARCH_TYPE_OPTIONS.some((option) => option.value === item))
  return valid.length > 0 ? valid : SEARCH_TYPE_OPTIONS.map((item) => item.value)
}

/** 从路由读取检索条件（首次进入与浏览器前进后退） */
function readFromRoute(): void {
  keyword.value = String(route.query.q ?? '')
  types.value = parseTypes(route.query.type)
  includeArchived.value = route.query.archived === '1'
}

/** 把检索条件写入 URL，保证刷新与分享后结果一致 */
function writeToRoute(): void {
  const query: Record<string, string> = {}
  const trimmed = keyword.value.trim()
  if (trimmed) query.q = trimmed
  const typeParam = buildTypeParam(types.value)
  if (typeParam) query.type = typeParam
  if (includeArchived.value) query.archived = '1'
  void router.replace({ path: '/search', query })
}

async function run(): Promise<void> {
  const q = keyword.value.trim()
  if (!q) {
    searched.value = false
    result.value = null
    errorMessage.value = ''
    return
  }
  loading.value = true
  searched.value = true
  errorMessage.value = ''
  expanded.value = {}
  try {
    result.value = await searchApi(
      {
        q,
        type: buildTypeParam(types.value),
        page: 1,
        size: 20,
        includeArchived: includeArchived.value
      },
      true
    )
  } catch (error) {
    result.value = null
    errorMessage.value = getErrorMessage(error, '检索失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function submit(): void {
  writeToRoute()
  void run()
}

function visibleRecords(group: SearchGroup): SearchHit[] {
  if (isExpanded(group.type)) return group.records
  return group.records.slice(0, PREVIEW_COUNT)
}

function isExpanded(type: string): boolean {
  return expanded.value[type] === true
}

function toggleExpand(type: string): void {
  expanded.value = { ...expanded.value, [type]: !isExpanded(type) }
}

function formatScore(score: number | null): string {
  return typeof score === 'number' ? score.toFixed(2) : '—'
}

function openHit(path: string): void {
  if (!path) return
  void router.push(path)
}

function goCreateKnowledge(): void {
  void router.push('/knowledge')
}

onMounted(() => {
  readFromRoute()
  if (keyword.value.trim()) {
    void run()
  }
})

// 浏览器前进/后退或外部带参跳转时按 URL 重新检索
watch(
  () => route.fullPath,
  () => {
    if (route.path !== '/search') return
    const nextKeyword = String(route.query.q ?? '')
    const nextType = buildTypeParam(parseTypes(route.query.type))
    const currentType = buildTypeParam(types.value)
    const nextArchived = route.query.archived === '1'
    if (nextKeyword === keyword.value && nextType === currentType && nextArchived === includeArchived.value) {
      return
    }
    readFromRoute()
    void run()
  }
)
</script>

<style scoped>
.search-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.search-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.filter-label {
  font-size: 13px;
  color: var(--devos-color-text-secondary);
}

.type-group {
  display: flex;
}

.inline-hint {
  padding: 1px 5px;
  font-family: 'Cascadia Mono', Consolas, monospace;
  font-size: 12px;
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
  border-radius: var(--devos-radius-sm);
}

.result-summary {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.summary-main {
  font-size: 13px;
  color: var(--devos-color-text-secondary);
}

.summary-main strong {
  font-size: 15px;
  color: var(--devos-color-text);
}

.summary-query {
  margin-left: 8px;
  color: var(--devos-color-text-muted);
}

.summary-groups {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.group-chip {
  padding: 1px 8px;
  font-size: 12px;
  line-height: 20px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid;
  border-radius: 999px;
}

.chip-muted {
  color: var(--devos-color-text-muted);
  border-color: var(--devos-color-border);
}

.group-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--devos-color-border-light);
}

.group-bar {
  width: 3px;
  height: 14px;
  border-radius: 2px;
}

.group-title {
  font-size: 15px;
  font-weight: 600;
}

.group-count {
  font-size: 12px;
  color: var(--devos-color-text-secondary);
}

.group-size {
  margin-left: auto;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.hit-list {
  display: flex;
  flex-direction: column;
}

.hit-item {
  padding: 12px 8px;
  border-bottom: 1px dashed var(--devos-color-border-light);
  border-radius: var(--devos-radius-btn);
  cursor: pointer;
  transition: background-color 0.15s;
}

.hit-item:hover {
  background: rgba(var(--mod-accent-rgb), 0.12);
}

.hit-item:last-child {
  border-bottom: none;
}

.hit-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.hit-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  font-size: 11px;
  color: var(--devos-color-text-secondary);
  background: rgba(255, 255, 255, 0.08);
  border-radius: 50%;
}

.hit-title {
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hit-field {
  flex-shrink: 0;
  padding: 0 6px;
  font-size: 11px;
  line-height: 18px;
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
  border-radius: 999px;
}

.hit-score {
  flex-shrink: 0;
  margin-left: auto;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.hit-snippet {
  margin: 4px 0 0 26px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--devos-color-text-secondary);
}

/* 服务端下发的 mark 高亮：深色玻璃下用极光警示色，保证对比度 */
.hit-snippet :deep(mark) {
  padding: 0 2px;
  color: var(--devos-color-warning);
  background: rgba(245, 185, 92, 0.16);
  border-radius: 3px;
}

.hit-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-left: 26px;
}

.hit-time {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.hit-open {
  font-size: 12px;
}

.hit-more {
  padding-top: 8px;
  text-align: center;
}

.group-limit {
  margin-top: 8px;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

/* 窄屏：命中行允许换行，标题不再被相关度挤压 */
@media (max-width: 640px) {
  .hit-head {
    flex-wrap: wrap;
  }

  .hit-title {
    flex: 1 1 100%;
    white-space: normal;
  }

  .hit-score {
    margin-left: 0;
  }

  .hit-snippet,
  .hit-foot {
    margin-left: 0;
  }

  .result-summary {
    align-items: flex-start;
  }
}
</style>
