<template>
  <div class="graph-page">
    <div class="page-head">
      <h2 class="page-title">记忆图谱</h2>
      <p class="page-desc">项目、知识、代码与 Bug 之间的关联关系，点击节点直达详情</p>
    </div>

    <div class="graph-toolbar glass-mid">
      <div class="legend">
        <button
          v-for="t in types"
          :key="t.key"
          type="button"
          class="legend-chip"
          :class="{ off: !visible[t.key] }"
          @click="visible[t.key] = !visible[t.key]"
        >
          <span class="legend-dot" :style="{ background: t.color }" />
          {{ t.label }} <strong>{{ countOf(t.key) }}</strong>
        </button>
      </div>
      <div class="graph-hint">{{ nodes.length }} 个节点 · {{ edges.length }} 条关联</div>
    </div>

    <section class="graph-stage glass-mid aurora-edge">
      <svg class="graph-svg" viewBox="0 0 1000 600" @click.self="selected = null">
        <defs>
          <radialGradient id="coreGlow"><stop offset="0%" stop-color="#3fd8e8" stop-opacity="0.35" /><stop offset="100%" stop-color="#3fd8e8" stop-opacity="0" /></radialGradient>
        </defs>
        <circle cx="500" cy="300" r="150" fill="url(#coreGlow)" />
        <!-- 连线 -->
        <line
          v-for="(e, i) in edges"
          :key="'e' + i"
          :x1="e.x1" :y1="e.y1" :x2="e.x2" :y2="e.y2"
          :stroke="e.color" :stroke-opacity="selected && (selected.id !== e.a && selected.id !== e.b) ? 0.06 : 0.28"
          stroke-width="1.4"
        />
        <!-- 节点 -->
        <g
          v-for="n in nodes"
          :key="n.id"
          class="graph-node"
          :class="{ dim: selected && selected.id !== n.id && !neighborsOf(selected).includes(n.id) }"
          :transform="`translate(${n.x}, ${n.y})`"
          @click.stop="selectNode(n)"
        >
          <circle :r="n.r + 8" :fill="n.color" fill-opacity="0.1" />
          <circle :r="n.r" :fill="n.color" fill-opacity="0.9" stroke="rgba(255,255,255,0.5)" stroke-width="1.2" />
          <text y="4" text-anchor="middle" class="node-glyph">{{ n.glyph }}</text>
          <text :y="n.r + 18" text-anchor="middle" class="node-label">{{ n.label }}</text>
        </g>
      </svg>

      <!-- 选中节点详情卡 -->
      <div v-if="selected" class="node-card glass-fg">
        <div class="node-card-head">
          <span class="node-card-kind" :style="{ color: selected.color }">{{ selected.typeName }}</span>
          <button type="button" class="node-close" @click="selected = null">×</button>
        </div>
        <h3 class="node-card-title">{{ selected.label }}</h3>
        <p class="node-card-sub">{{ selected.desc || '点击「查看详情」打开完整内容' }}</p>
        <div class="node-card-links" v-if="neighborsOf(selected).length">
          关联 {{ neighborsOf(selected).length }} 项：{{ neighborsOf(selected).slice(0, 4).join('、') }}
        </div>
        <button type="button" class="node-card-go" @click="go(selected.route)">查看详情 →</button>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listProjectsApi, type ProjectVO } from '@/api/project'
import { listKnowledgeApi, type KnowledgeVO } from '@/api/knowledge'
import { listSnippetsApi, type SnippetVO } from '@/api/snippet'
import { listBugsApi, type BugVO } from '@/api/bug'

const router = useRouter()
const go = (route: string) => { void router.push(route) }
const types = [
  { key: 'project', label: '项目', color: '#6ba4ff', glyph: '项' },
  { key: 'knowledge', label: '知识', color: '#46dfae', glyph: '知' },
  { key: 'snippet', label: '代码', color: '#f5b25e', glyph: '码' },
  { key: 'bug', label: 'Bug', color: '#f87f8f', glyph: '虫' }
]
const visible = reactive<Record<string, boolean>>({ project: true, knowledge: true, snippet: true, bug: true })

interface Node {
  id: string; type: string; typeName: string; label: string; desc: string | null
  route: string; color: string; glyph: string; projectId: string | null
  x: number; y: number; r: number
}
interface Edge { a: string; b: string; x1: number; y1: number; x2: number; y2: number; color: string }

const allNodes = ref<Node[]>([])
const selected = ref<Node | null>(null)
const nodes = computed(() => allNodes.value.filter((n) => visible[n.type]))
const nodeMap = computed(() => new Map(nodes.value.map((n) => [n.id, n])))
const edges = computed<Edge[]>(() => {
  const result: Edge[] = []
  const map = nodeMap.value
  for (const n of nodes.value) {
    if (!n.projectId) continue
    const parent = map.get('project:' + n.projectId)
    if (!parent) continue
    result.push({ a: n.id, b: parent.id, x1: n.x, y1: n.y, x2: parent.x, y2: parent.y, color: parent.color })
  }
  return result
})
const countOf = (key: string) => allNodes.value.filter((n) => n.type === key).length
const neighborsOf = (n: Node) => edges.value.filter((e) => e.a === n.id || e.b === n.id).map((e) => (e.a === n.id ? nodeMap.value.get(e.b) : nodeMap.value.get(e.a))?.label || '').filter(Boolean)
function selectNode(n: Node) { selected.value = n }

/** 确定性环形布局：项目居中，关联资源环绕各自项目 */
function layout(projects: ProjectVO[], knowledges: KnowledgeVO[], snippets: SnippetVO[], bugs: BugVO[]) {
  const list: Node[] = []
  const cx = 500, cy = 300
  // 项目环绕中心
  const pPos = new Map<string, { x: number; y: number }>()
  projects.forEach((p, i) => {
    const angle = (i / Math.max(1, projects.length)) * Math.PI * 2 - Math.PI / 2
    const pos = { x: cx + Math.cos(angle) * 150, y: cy + Math.sin(angle) * 130 }
    pPos.set(String(p.id), pos)
    list.push({
      id: 'project:' + p.id, type: 'project', typeName: '项目', glyph: '项',
      label: p.name.length > 10 ? p.name.slice(0, 10) + '…' : p.name,
      desc: p.description, route: `/projects/${p.id}`, color: '#6ba4ff',
      projectId: null, x: pos.x, y: pos.y, r: 30
    })
  })
  // 所有关联资源按统一角度环绕，按类型分配不同半径，避免重叠
  type Res = { id: string; title: string; projectId: string | null; type: string; typeName: string; glyph: string; color: string; route: string }
  const children: Res[] = [
    ...knowledges.map((it) => ({ ...it, type: 'knowledge', typeName: '知识', glyph: '知', color: '#46dfae', route: `/knowledge/${it.id}` })),
    ...snippets.map((it) => ({ ...it, type: 'snippet', typeName: '代码', glyph: '码', color: '#f5b25e', route: `/snippets/${it.id}` })),
    ...bugs.map((it) => ({ ...it, type: 'bug', typeName: 'Bug', glyph: '虫', color: '#f87f8f', route: `/bugs/${it.id}` }))
  ]
  const radiusByType: Record<string, number> = { knowledge: 250, snippet: 300, bug: 215 }
  children.forEach((it, i) => {
    const parent = it.projectId ? pPos.get(String(it.projectId)) : null
    const angle = (i / Math.max(1, children.length)) * Math.PI * 2 - Math.PI / 2
    const radius = radiusByType[it.type] || 260
    const x = parent ? parent.x + Math.cos(angle) * 130 : cx + Math.cos(angle) * radius
    const y = parent ? parent.y + Math.sin(angle) * 115 : cy + Math.sin(angle) * (radius * 0.72)
    list.push({
      id: it.type + ':' + it.id, type: it.type, typeName: it.typeName, glyph: it.glyph,
      label: it.title.length > 11 ? it.title.slice(0, 11) + '…' : it.title,
      desc: '', route: it.route, color: it.color, projectId: it.projectId ? String(it.projectId) : null,
      x: Math.max(60, Math.min(940, x)), y: Math.max(50, Math.min(540, y)), r: 20
    })
  })
  allNodes.value = list
}

onMounted(async () => {
  const [p, k, s, b] = await Promise.allSettled([
    listProjectsApi({ page: 1, size: 50 }),
    listKnowledgeApi({ page: 1, size: 50 }),
    listSnippetsApi({ page: 1, size: 50 }),
    listBugsApi({ page: 1, size: 50 })
  ])
  layout(
    p.status === 'fulfilled' ? p.value.records : [],
    k.status === 'fulfilled' ? k.value.records : [],
    s.status === 'fulfilled' ? s.value.records : [],
    b.status === 'fulfilled' ? b.value.records : []
  )
})
</script>

<style scoped>
.graph-page { display: flex; flex-direction: column; gap: 18px; }
.graph-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 18px; border-radius: 14px; flex-wrap: wrap; }
.legend { display: flex; gap: 8px; flex-wrap: wrap; }
.legend-chip { display: inline-flex; align-items: center; gap: 7px; padding: 6px 12px; border-radius: 999px; border: 1px solid rgba(255,255,255,0.1); background: rgba(255,255,255,0.05); color: var(--devos-color-text); font-family: inherit; font-size: 12px; cursor: pointer; }
.legend-chip.off { opacity: 0.4; }
.legend-chip strong { color: var(--devos-color-text-muted); }
.legend-dot { width: 8px; height: 8px; border-radius: 50%; }
.graph-hint { font-size: 12px; color: var(--devos-color-text-muted); }
.graph-stage { position: relative; border-radius: 20px; overflow: hidden; min-height: 560px; }
.graph-svg { width: 100%; height: 580px; display: block; }
.graph-node { cursor: pointer; transition: opacity 200ms ease; }
.graph-node.dim { opacity: 0.22; }
.node-glyph { fill: #fff; font-size: 13px; font-weight: 700; pointer-events: none; }
.node-label { fill: #d4daf5; font-size: 11px; pointer-events: none; }
.node-card { position: absolute; right: 18px; bottom: 18px; width: 280px; padding: 16px 18px; border-radius: 16px; }
.node-card-head { display: flex; align-items: center; justify-content: space-between; }
.node-card-kind { font-size: 11px; font-weight: 700; letter-spacing: 0.6px; }
.node-close { border: 0; background: none; color: var(--devos-color-text-muted); font-size: 20px; cursor: pointer; }
.node-card-title { margin-top: 6px; font-size: 15px; font-weight: 600; color: #fff; }
.node-card-sub { margin-top: 4px; font-size: 12px; line-height: 1.6; color: var(--devos-color-text-secondary); }
.node-card-links { margin-top: 10px; font-size: 11px; color: var(--devos-color-text-muted); }
.node-card-go { margin-top: 12px; padding: 6px 14px; border-radius: 8px; border: 1px solid rgba(63, 216, 232, 0.4); background: rgba(63, 216, 232, 0.16); color: #9cecf5; font-family: inherit; font-size: 12px; cursor: pointer; }
</style>
