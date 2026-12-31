<template>
  <div class="graph-page">
    <!-- 顶部标题栏 -->
    <div class="page-head">
      <div class="graph-title-row">
        <span class="graph-title-icon"><el-icon><Share /></el-icon></span>
        <h2 class="page-title">记忆图谱 · 发现知识间的关系</h2>
      </div>
      <p class="page-desc">项目、知识、代码与 Bug 之间的关联关系，点击节点直达详情</p>
    </div>

    <!-- 图谱画布 -->
    <section class="graph-stage glass-mid aurora-edge">
      <!-- 顶部筛选胶囊 -->
      <div class="graph-filter">
        <button
          v-for="t in tabList"
          :key="t.key"
          type="button"
          class="filter-pill"
          :class="{ active: activeTab === t.key }"
          @click="setTab(t.key)"
        >{{ t.label }}</button>
      </div>

      <!-- 右侧缩放控件 -->
      <div class="zoom-controls">
        <button type="button" title="放大" @click="zoomIn"><el-icon><Plus /></el-icon></button>
        <button type="button" title="复位" @click="resetZoom"><el-icon><Aim /></el-icon></button>
        <button type="button" title="缩小" @click="zoomOut"><el-icon><Minus /></el-icon></button>
      </div>

      <!-- 底层轨道装饰（不随缩放） -->
      <svg class="orbit-svg" viewBox="0 0 1000 620" preserveAspectRatio="xMidYMid meet" aria-hidden="true">
        <g class="orbit-rings" :transform="viewportTransform">
          <circle cx="500" cy="310" r="118" class="orbit-ring" />
          <circle cx="500" cy="310" r="205" class="orbit-ring" />
          <circle cx="500" cy="310" r="290" class="orbit-ring orbit-ring-dashed" />
          <circle cx="500" cy="310" r="205" class="orbit-ring-tilt" />
        </g>
      </svg>

      <!-- 主图谱 SVG（可缩放） -->
      <svg class="graph-svg" viewBox="0 0 1000 620" preserveAspectRatio="xMidYMid meet" @click.self="selected = null">
        <defs>
          <radialGradient id="coreGlow" gradientUnits="userSpaceOnUse" cx="500" cy="310" r="120">
            <stop offset="0%" stop-color="#8b7cf8" stop-opacity="0.45" />
            <stop offset="60%" stop-color="#6b5cff" stop-opacity="0.16" />
            <stop offset="100%" stop-color="#6b5cff" stop-opacity="0" />
          </radialGradient>
          <linearGradient id="coreGrad" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stop-color="#a99bff" /><stop offset="55%" stop-color="#6b5cff" /><stop offset="100%" stop-color="#4f8bff" />
          </linearGradient>
        </defs>
        <g :transform="viewportTransform">
          <!-- 连线：中心核心 ↔ 各节点 -->
          <line
            v-for="(e, i) in edges"
            :key="'e' + i"
            :x1="e.x1" :y1="e.y1" :x2="e.x2" :y2="e.y2"
            :stroke="e.color" :stroke-opacity="selected ? (selected.id === e.a || selected.id === e.b ? 0.65 : 0.12) : 0.34"
            stroke-width="1.6"
          />
          <!-- 节点间弧线关联（同项目的资源） -->
          <path
            v-for="(arc, i) in arcs"
            :key="'a' + i"
            :d="arc.d" fill="none" :stroke="arc.color" stroke-opacity="0.18" stroke-width="1.2" stroke-dasharray="4 5"
          />

          <!-- 中心发光核心：静止虚线外圈 + 旋转线圈 + 上下悬浮的渐变方块 D -->
          <g class="core-node" @click="selected = null">
            <circle cx="500" cy="310" r="120" fill="url(#coreGlow)" />
            <circle cx="500" cy="310" r="102" fill="none" stroke="rgba(139,124,248,0.22)" stroke-width="1" stroke-dasharray="3 6" />
            <!-- 旋转的椭圆轨道线圈（SVG 原生 animateTransform，可靠渲染） -->
            <g>
              <animateTransform attributeName="transform" type="rotate"
                from="0 500 310" to="360 500 310" dur="12s" repeatCount="indefinite" />
              <ellipse cx="500" cy="310" rx="92" ry="36" transform="rotate(-24 500 310)" fill="none" stroke="rgba(116,180,255,0.42)" stroke-width="1.4" />
              <ellipse cx="500" cy="310" rx="92" ry="36" transform="rotate(66 500 310)" fill="none" stroke="rgba(139,124,248,0.28)" stroke-width="1" />
            </g>
            <!-- 上下悬浮的圆角方块（SVG 原生 animateTransform，可靠渲染） -->
            <g>
              <animateTransform attributeName="transform" type="translate"
                values="0 4; 0 -4; 0 4" keyTimes="0; 0.5; 1" calcMode="spline"
                keySplines="0.42 0 0.58 1; 0.42 0 0.58 1" dur="5.2s" repeatCount="indefinite" />
              <g transform="rotate(-8 500 310)">
                <rect x="452" y="262" width="96" height="96" rx="28" fill="url(#coreGrad)" stroke="rgba(255,255,255,0.32)" stroke-width="1.5" />
                <rect x="459" y="269" width="82" height="82" rx="24" fill="none" stroke="rgba(255,255,255,0.18)" stroke-width="1" />
                <text x="500" y="324" text-anchor="middle" class="core-letter">D</text>
              </g>
            </g>
            <text x="500" y="392" text-anchor="middle" class="core-caption">DevOS · {{ totalCount }} 项资产</text>
          </g>

          <!-- 卫星节点 -->
          <g
            v-for="n in nodes"
            :key="n.id"
            class="graph-node"
            :class="{ dim: selected && selected.id !== n.id }"
            :transform="`translate(${n.x}, ${n.y})`"
            @click.stop="selectNode(n)"
          >
            <circle r="34" :fill="n.color" fill-opacity="0.14" />
            <circle r="24" :fill="n.color" stroke="rgba(255,255,255,0.4)" stroke-width="1.4" />
            <text y="5" text-anchor="middle" class="node-glyph">{{ n.glyph }}</text>
            <text y="50" text-anchor="middle" class="node-label">{{ n.label }}</text>
            <text y="66" text-anchor="middle" class="node-type">({{ n.typeName }})</text>
          </g>
        </g>
      </svg>

      <!-- 选中节点详情卡 -->
      <div v-if="selected" class="node-card glass-fg">
        <div class="node-card-head">
          <span class="node-card-kind" :style="{ color: selected.color }">{{ selected.typeName }}</span>
          <button type="button" class="node-close" @click="selected = null">×</button>
        </div>
        <h3 class="node-card-title">{{ selected.fullTitle }}</h3>
        <p class="node-card-sub">{{ selected.desc || '点击「查看详情」打开完整内容' }}</p>
        <div class="node-card-links" v-if="neighborsOf(selected).length">
          关联 {{ neighborsOf(selected).length }} 项：{{ neighborsOf(selected).slice(0, 4).join('、') }}
        </div>
        <button type="button" class="node-card-go" @click="go(selected.route)">查看详情 →</button>
      </div>

      <!-- 右下角数量提示 -->
      <div class="graph-count">{{ nodes.length }} 个节点 · {{ edges.length }} 条关联</div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Aim, Minus, Plus, Share } from '@element-plus/icons-vue'
import { listProjectsApi, type ProjectVO } from '@/api/project'
import { listKnowledgeApi, type KnowledgeVO } from '@/api/knowledge'
import { listSnippetsApi, type SnippetVO } from '@/api/snippet'
import { listBugsApi, type BugVO } from '@/api/bug'

const router = useRouter()
const go = (route: string) => { void router.push(route) }

interface Node {
  id: string; type: string; typeName: string; label: string; fullTitle: string; desc: string | null
  route: string; color: string; glyph: string; projectId: string | null
  x: number; y: number
}
interface Edge { a: string; b: string; x1: number; y1: number; x2: number; y2: number; color: string }
interface Arc { d: string; color: string }

const tabList = [
  { key: 'all', label: '全部' },
  { key: 'project', label: '项目' },
  { key: 'knowledge', label: '知识' },
  { key: 'snippet', label: '代码' },
  { key: 'bug', label: 'Bug' }
]
const activeTab = ref('all')
const allNodes = ref<Node[]>([])
const allEdges = ref<Edge[]>([])
const allArcs = ref<Arc[]>([])
const selected = ref<Node | null>(null)
const zoom = ref(1)
const viewportTransform = computed(() => `translate(500 310) scale(${zoom.value}) translate(-500 -310)`)

const nodes = computed(() => activeTab.value === 'all' ? allNodes.value : allNodes.value.filter((n) => n.type === activeTab.value))
const edges = computed(() => {
  const ids = new Set(nodes.value.map((n) => n.id))
  // 中心到每个可见节点的连线
  return nodes.value.map((n) => ({ a: 'core', b: n.id, x1: 500, y1: 310, x2: n.x, y2: n.y, color: n.color }))
    .concat(allEdges.value.filter((e) => ids.has(e.a) && ids.has(e.b)))
})
const arcs = computed(() => allArcs.value)
const totalCount = computed(() => allNodes.value.length)
const countOf = (key: string) => allNodes.value.filter((n) => n.type === key).length
const neighborsOf = (n: Node) => allEdges.value
  .filter((e) => e.a === n.id || e.b === n.id)
  .map((e) => allNodes.value.find((x) => x.id === (e.a === n.id ? e.b : e.a))?.fullTitle || '')
  .filter(Boolean)

function setTab(key: string) { activeTab.value = key; selected.value = null }
function zoomIn() { zoom.value = Math.min(1.6, +(zoom.value + 0.15).toFixed(2)) }
function zoomOut() { zoom.value = Math.max(0.6, +(zoom.value - 0.15).toFixed(2)) }
function resetZoom() { zoom.value = 1 }
function selectNode(n: Node) { selected.value = n }

/** 中心核心 + 环绕布局：所有资产均匀分布在多层轨道 */
function layout(projects: ProjectVO[], knowledges: KnowledgeVO[], snippets: SnippetVO[], bugs: BugVO[]) {
  type Res = { id: string; title: string; projectId: string | null; type: string; typeName: string; glyph: string; color: string; route: string; desc?: string | null }
  const items: Res[] = [
    ...projects.map((it) => ({ id: String(it.id), title: it.name, projectId: null, type: 'project', typeName: '项目', glyph: '项', color: '#6ba4ff', route: `/projects/${it.id}`, desc: it.description })),
    ...knowledges.map((it) => ({ id: String(it.id), title: it.title, projectId: it.projectId ? String(it.projectId) : null, type: 'knowledge', typeName: '知识', glyph: '知', color: '#46dfae', route: `/knowledge/${it.id}`, desc: it.summary })),
    ...snippets.map((it) => ({ id: String(it.id), title: it.title, projectId: it.projectId ? String(it.projectId) : null, type: 'snippet', typeName: '代码', glyph: '码', color: '#f5b25e', route: `/snippets/${it.id}`, desc: it.description })),
    ...bugs.map((it) => ({ id: String(it.id), title: it.title, projectId: it.projectId ? String(it.projectId) : null, type: 'bug', typeName: 'Bug', glyph: '虫', color: '#f87f8f', route: `/bugs/${it.id}`, desc: it.errorMessage }))
  ]
  const cx = 500, cy = 310
  const list: Node[] = []
  const posMap = new Map<string, { x: number; y: number }>()
  const total = items.length
  items.forEach((it, i) => {
    const angle = (i / Math.max(1, total)) * Math.PI * 2 - Math.PI / 2
    // 项目在内圈(205)，其余在外圈(255/290)交错，避开中心核心
    const r = it.type === 'project' ? 195 : (i % 2 === 0 ? 258 : 285)
    const x = cx + Math.cos(angle) * r
    const y = cy + Math.sin(angle) * (r * 0.86)
    posMap.set(it.type + ':' + it.id, { x, y })
    list.push({
      id: it.type + ':' + it.id, type: it.type, typeName: it.typeName, glyph: it.glyph,
      label: it.title.length > 12 ? it.title.slice(0, 12) + '…' : it.title,
      fullTitle: it.title, desc: it.desc || null, route: it.route, color: it.color,
      projectId: it.projectId, x, y
    })
  })
  // 同项目的资源之间的弧线关联
  const arcs: Arc[] = []
  const edges: Edge[] = []
  for (const n of list) {
    if (!n.projectId) continue
    const parent = posMap.get('project:' + n.projectId)
    if (parent) {
      edges.push({ a: n.id, b: 'project:' + n.projectId, x1: n.x, y1: n.y, x2: parent.x, y2: parent.y, color: n.color })
    }
  }
  // 项目之间的弧线
  const projNodes = list.filter((n) => n.type === 'project')
  for (let i = 0; i < projNodes.length; i++) {
    for (let j = i + 1; j < projNodes.length; j++) {
      const a = projNodes[i], b = projNodes[j]
      const mx = (a.x + b.x) / 2, my = (a.y + b.y) / 2 - 60
      arcs.push({ d: `M${a.x} ${a.y} Q${mx} ${my} ${b.x} ${b.y}`, color: '#6ba4ff' })
    }
  }
  allNodes.value = list
  allEdges.value = edges
  allArcs.value = arcs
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
.graph-page { display: flex; flex-direction: column; gap: 16px; }
.graph-title-row { display: flex; align-items: center; gap: 10px; }
.graph-title-icon {
  width: 32px; height: 32px; border-radius: 10px; display: grid; place-items: center;
  color: #fff; font-size: 16px;
  background: linear-gradient(135deg, #9b8cff, #6b5cff);
  box-shadow: 0 6px 18px rgba(107, 92, 255, 0.45);
}
.page-title::before { display: none; }

.graph-stage {
  position: relative;
  min-height: 620px;
  border-radius: 20px;
  overflow: hidden;
  background:
    radial-gradient(ellipse 70% 70% at 50% 50%, rgba(48, 40, 110, 0.36), transparent 75%),
    linear-gradient(150deg, rgba(14, 18, 44, 0.97), rgba(9, 12, 30, 0.985));
}
.graph-filter {
  position: absolute; top: 16px; left: 50%; transform: translateX(-50%);
  z-index: 3; display: flex; gap: 4px; padding: 4px;
  border-radius: 999px; background: rgba(10, 14, 36, 0.96);
  border: 1px solid rgba(255, 255, 255, 0.1);
}
.filter-pill {
  padding: 6px 16px; border: 0; border-radius: 999px; background: transparent;
  color: var(--devos-color-text-secondary); font-family: inherit; font-size: 12px; cursor: pointer;
  transition: all 160ms ease;
}
.filter-pill:hover { color: #fff; }
.filter-pill.active {
  color: #fff; font-weight: 600;
  background: linear-gradient(135deg, rgba(139, 124, 248, 0.85), rgba(91, 141, 255, 0.85));
  box-shadow: 0 3px 12px rgba(107, 92, 255, 0.45);
}
.zoom-controls {
  position: absolute; top: 18px; right: 18px; z-index: 3;
  display: flex; flex-direction: column; gap: 2px; padding: 4px;
  border-radius: 12px; background: rgba(10, 14, 36, 0.96);
  border: 1px solid rgba(255, 255, 255, 0.1);
}
.zoom-controls button {
  width: 32px; height: 32px; border: 0; border-radius: 8px; background: transparent;
  color: var(--devos-color-text-secondary); font-size: 14px; cursor: pointer;
}
.zoom-controls button:hover { background: rgba(255, 255, 255, 0.1); color: #fff; }

.orbit-svg, .graph-svg {
  position: absolute; inset: 0; width: 100%; height: 100%; display: block;
}
.orbit-svg { pointer-events: none; }
.orbit-ring { fill: none; stroke: rgba(139, 124, 248, 0.1); stroke-width: 1; }
.orbit-ring-dashed { stroke-dasharray: 3 7; stroke: rgba(139, 124, 248, 0.16); }
.orbit-ring-tilt { fill: none; transform: rotate(24deg); transform-origin: 500px 310px; stroke: rgba(56, 189, 248, 0.14); }

.core-node { cursor: pointer; }
.core-letter { fill: #fff; font-size: 42px; font-weight: 700; letter-spacing: -1px; pointer-events: none; }
.core-caption { fill: #c4bcff; font-size: 12px; font-weight: 600; letter-spacing: 0.4px; }
/* 线圈旋转与方块悬浮由 SVG 原生 animateTransform 驱动，可靠渲染 */
.graph-node { cursor: pointer; transition: opacity 200ms ease; }
.graph-node.dim { opacity: 0.28; }
.node-glyph { fill: #fff; font-size: 13px; font-weight: 700; pointer-events: none; }
.node-label { fill: #eef1ff; font-size: 12.5px; font-weight: 600; pointer-events: none; }
.node-type { fill: #8b93bb; font-size: 10.5px; pointer-events: none; }

.node-card { position: absolute; right: 18px; bottom: 18px; width: 280px; padding: 16px 18px; border-radius: 16px; z-index: 4; }
.node-card-head { display: flex; align-items: center; justify-content: space-between; }
.node-card-kind { font-size: 11px; font-weight: 700; letter-spacing: 0.6px; }
.node-close { border: 0; background: none; color: var(--devos-color-text-muted); font-size: 20px; cursor: pointer; }
.node-card-title { margin-top: 6px; font-size: 15px; font-weight: 600; color: #fff; }
.node-card-sub { margin-top: 4px; font-size: 12px; line-height: 1.6; color: var(--devos-color-text-secondary); }
.node-card-links { margin-top: 10px; font-size: 11px; color: var(--devos-color-text-muted); }
.node-card-go { margin-top: 12px; padding: 6px 14px; border-radius: 8px; border: 1px solid rgba(107, 92, 255, 0.5); background: rgba(107, 92, 255, 0.22); color: #d4ccff; font-family: inherit; font-size: 12px; cursor: pointer; }
.graph-count { position: absolute; left: 18px; bottom: 16px; font-size: 11.5px; color: var(--devos-color-text-muted); }
</style>
