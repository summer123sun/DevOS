import { get } from './request'

/** 检索结果类型：project / knowledge / snippet / bug */
export type SearchSourceType = 'project' | 'knowledge' | 'snippet' | 'bug'

/** 命中字段：title / keywords / content（后端实际返回小写字符串） */
export type SearchHitField = 'title' | 'keywords' | 'content' | (string & {})

/** 单条命中记录（对应后端 SearchHitVO） */
export interface SearchHit {
  sourceType: SearchSourceType
  sourceId: string
  title: string
  /** 已做 HTML 转义并用 mark 标签高亮关键词，前端用 v-html 渲染 */
  snippet: string
  summary: string | null
  hitField: SearchHitField
  /** 详情路由，如 /knowledge/123 */
  route: string
  score: number | null
  updatedAt: string
}

/** 按类型分组的结果（对应后端 SearchGroupVO） */
export interface SearchGroup {
  type: SearchSourceType
  typeName: string
  total: number
  page: number
  size: number
  records: SearchHit[]
}

/** 全局检索结果（对应后端 SearchResultVO） */
export interface SearchResult {
  total: number
  /** 服务端耗时，毫秒 */
  took: number
  query: string
  groups: SearchGroup[]
}

export interface SearchQuery {
  q?: string
  /** 逗号多选：project,knowledge,snippet,bug；不传表示全部 */
  type?: string
  page?: number
  size?: number
  includeArchived?: boolean
}

/** 类型筛选选项（顺序与接口一致：项目 / 知识 / 代码 / Bug） */
export const SEARCH_TYPE_OPTIONS: ReadonlyArray<{ value: SearchSourceType; label: string }> = [
  { value: 'project', label: '项目' },
  { value: 'knowledge', label: '知识' },
  { value: 'snippet', label: '代码' },
  { value: 'bug', label: 'Bug' }
]

export const SEARCH_TYPE_LABELS: Record<SearchSourceType, string> = {
  project: '项目',
  knowledge: '知识',
  snippet: '代码',
  bug: 'Bug'
}

export const SEARCH_HIT_FIELD_LABELS: Record<string, string> = {
  title: '标题',
  keywords: '关键词',
  content: '正文'
}

/**
 * 命中类型在列表中的强调色（仅辅助，不单独传递语义）。
 * 取值与 variables.css 里各模块的 Aurora 强调色一致，保证深色玻璃背景下的对比度。
 */
export const SEARCH_TYPE_COLORS: Record<SearchSourceType, string> = {
  project: '#6ba4ff',
  knowledge: '#46dfae',
  snippet: '#f5b25e',
  bug: '#f87f8f'
}

/** API-29 全局检索（按类型分组，各类型独立分页；单字查询服务端自动降级 LIKE） */
export function searchApi(params: SearchQuery, silent = false): Promise<SearchResult> {
  return get<SearchResult>('/search', { params, silent })
}

/** 把选中的类型数组转成接口需要的逗号串；全选或全不选均视为“全部” */
export function buildTypeParam(types: SearchSourceType[]): string | undefined {
  const selected = SEARCH_TYPE_OPTIONS.filter((item) => types.includes(item.value))
  if (selected.length === 0 || selected.length === SEARCH_TYPE_OPTIONS.length) return undefined
  return selected.map((item) => item.value).join(',')
}
