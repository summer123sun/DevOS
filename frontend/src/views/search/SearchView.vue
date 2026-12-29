<template>
  <div class="search-page">
    <div class="page-head">
      <h2 class="page-title">全局检索</h2>
      <p class="page-desc">跨项目、知识、代码与 Bug 的统一搜索，基于记忆引擎</p>
    </div>

    <section class="search-bar glass-mid aurora-edge" v-reveal="0">
      <el-icon class="search-icon"><Search /></el-icon>
      <input
        v-model="keyword"
        class="search-input"
        placeholder="搜索项目、笔记、代码、Bug 与历史记忆…"
        @keyup.enter="doSearch"
      />
      <button type="button" class="search-go" :disabled="loading" @click="doSearch">
        {{ loading ? '检索中' : '搜索' }}
      </button>
    </section>

    <div class="type-row" v-reveal="60">
      <button
        v-for="t in typeTabs"
        :key="t.key"
        type="button"
        class="type-chip"
        :class="{ active: activeType === t.key }"
        @click="activeType = t.key; doSearch()"
      >{{ t.label }}</button>
      <span class="result-count" v-if="searched">共 {{ total }} 条结果 · {{ took }}ms</span>
    </div>

    <div v-if="loading" class="search-hint glass-bg">正在检索记忆索引…</div>
    <div v-else-if="searched && !groups.length" class="search-empty glass-mid">
      <el-icon><Search /></el-icon>
      <p>没有找到匹配「{{ lastQuery || '全部' }}」的内容</p>
      <span>换个关键词，或清空筛选再试</span>
    </div>
    <div v-else-if="!searched" class="search-welcome glass-mid">
      <div class="welcome-glyph">⌘ K</div>
      <p class="welcome-h">搜索你积累的一切</p>
      <p class="welcome-s">输入关键词，记忆引擎会同时检索项目、知识、代码片段与 Bug 经验，并按相关度排序。</p>
      <div class="quick-tags">
        <button v-for="q in quickQueries" :key="q" type="button" @click="keyword = q; doSearch()">{{ q }}</button>
      </div>
    </div>

    <div v-else class="group-list">
      <section v-for="g in groups" :key="g.type" class="group glass-mid" v-reveal="60">
        <div class="group-head">
          <span class="group-dot" :style="{ background: typeColor(g.type) }" />
          <h3>{{ g.typeName }}</h3>
          <span class="group-total">{{ g.total }}</span>
        </div>
        <button
          v-for="hit in g.records"
          :key="g.type + hit.sourceId"
          type="button"
          class="hit-row"
          @click="go(hit.route)"
        >
          <div class="hit-title">{{ hit.title }}</div>
          <div class="hit-snippet">{{ hit.summary || hit.snippet }}</div>
          <div class="hit-meta">
            <span>{{ hit.hitField || '正文' }}</span>
            <span v-if="hit.updatedAt">{{ hit.updatedAt.slice(0, 16) }}</span>
          </div>
        </button>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { searchApi, type SearchGroupVO } from '@/api/aurora'

const router = useRouter()
const go = (route: string | null) => { if (route) void router.push(route) }
const keyword = ref('')
const lastQuery = ref('')
const loading = ref(false)
const searched = ref(false)
const groups = ref<SearchGroupVO[]>([])
const total = ref(0)
const took = ref(0)
const activeType = ref('')
const typeTabs = [
  { key: '', label: '全部' },
  { key: 'project', label: '项目' },
  { key: 'knowledge', label: '知识' },
  { key: 'snippet', label: '代码' },
  { key: 'bug', label: 'Bug' }
]
const quickQueries = ['Spring', 'Redis', 'JWT', '缓存']
const typeColor = (t: string) => ({ project: '#6ba4ff', knowledge: '#46dfae', snippet: '#f5b25e', bug: '#f87f8f' }[t] || '#8b7cf8')

async function doSearch() {
  lastQuery.value = keyword.value.trim()
  if (!lastQuery.value && !activeType.value) {
    searched.value = false
    groups.value = []
    return
  }
  loading.value = true
  searched.value = true
  try {
    const res = await searchApi({ q: lastQuery.value, type: activeType.value || undefined, page: 1, size: 20 })
    groups.value = res.groups || []
    total.value = res.total || 0
    took.value = res.took || 0
  } catch {
    groups.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}
onMounted(() => { /* 首屏展示引导，输入关键词或点快捷词再检索 */ })
</script>

<style scoped>
.search-page { display: flex; flex-direction: column; gap: 18px; }
.search-bar {
  display: flex; align-items: center; gap: 12px;
  padding: 8px 10px 8px 18px; border-radius: 16px;
}
.search-icon { font-size: 19px; color: var(--mod-accent); }
.search-input {
  flex: 1; height: 38px; border: 0; outline: none; background: transparent;
  color: var(--devos-color-text); font-size: 14px; font-family: inherit;
}
.search-input::placeholder { color: var(--devos-color-text-muted); }
.search-go {
  height: 38px; padding: 0 22px; border: 0; border-radius: 10px;
  background: linear-gradient(135deg, #3fd8e8, #38bdf8);
  color: #06121a; font-family: inherit; font-size: 13px; font-weight: 700; cursor: pointer;
}
.search-go:disabled { opacity: 0.6; }
.type-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.type-chip {
  padding: 6px 15px; border-radius: 999px; border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.05); color: var(--devos-color-text-secondary);
  font-family: inherit; font-size: 12.5px; cursor: pointer; transition: all 160ms ease;
}
.type-chip.active { background: rgba(63, 216, 232, 0.2); border-color: rgba(63, 216, 232, 0.45); color: #9cecf5; }
.result-count { margin-left: auto; font-size: 12px; color: var(--devos-color-text-muted); }
.search-hint, .search-empty { padding: 48px; border-radius: 18px; text-align: center; color: var(--devos-color-text-secondary); }
.search-empty .el-icon { font-size: 34px; color: var(--devos-color-text-muted); }
.search-empty p { margin-top: 12px; font-size: 15px; color: var(--devos-color-text); }
.search-empty span { font-size: 12px; color: var(--devos-color-text-muted); }
.search-welcome { padding: 60px 32px; border-radius: 20px; text-align: center; }
.welcome-glyph {
  display: inline-block; padding: 8px 16px; border-radius: 12px;
  font-size: 16px; font-weight: 600; color: #9cecf5;
  background: rgba(63, 216, 232, 0.14); border: 1px solid rgba(63, 216, 232, 0.3);
}
.welcome-h { margin-top: 18px; font-size: 20px; font-weight: 600; color: #fff; }
.welcome-s { max-width: 480px; margin: 10px auto 0; font-size: 13px; line-height: 1.8; color: var(--devos-color-text-secondary); }
.quick-tags { display: flex; justify-content: center; gap: 8px; margin-top: 20px; flex-wrap: wrap; }
.quick-tags button {
  padding: 6px 14px; border-radius: 999px; border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.05); color: var(--devos-color-text-secondary);
  font-family: inherit; font-size: 12px; cursor: pointer;
}
.quick-tags button:hover { color: #fff; border-color: rgba(63, 216, 232, 0.45); }
.group-list { display: flex; flex-direction: column; gap: 14px; }
.group { padding: 18px 20px; border-radius: 18px; }
.group-head { display: flex; align-items: center; gap: 9px; margin-bottom: 8px; }
.group-dot { width: 8px; height: 8px; border-radius: 50%; }
.group-head h3 { font-size: 15px; font-weight: 600; color: #fff; }
.group-total { margin-left: auto; font-size: 12px; color: var(--devos-color-text-muted); }
.hit-row {
  display: block; width: 100%; padding: 11px 12px; border: 0; border-radius: 10px;
  background: transparent; cursor: pointer; text-align: left; font-family: inherit;
  transition: background 150ms ease;
}
.hit-row:hover { background: rgba(255, 255, 255, 0.06); }
.hit-title { font-size: 13.5px; font-weight: 600; color: var(--devos-color-text); }
.hit-snippet { margin-top: 3px; font-size: 12px; color: var(--devos-color-text-secondary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.hit-meta { display: flex; gap: 12px; margin-top: 5px; font-size: 11px; color: var(--devos-color-text-muted); }
</style>
