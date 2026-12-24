import service, { get, post, put } from './request'

/* ---------- 枚举与常量 ---------- */

/** 知识状态：0 草稿 / 1 已发布 / 2 已归档 */
export type KnowledgeStatus = 0 | 1 | 2
/** 来源：1 手工创建 / 2 AI 问答保存 / 3 Bug 转化 */
export type KnowledgeSourceType = 1 | 2 | 3
/** 分类/项目/代码/Bug 的简明对象类型 */
export type KnowledgeSort = 'updatedAt,desc' | 'createdAt,desc' | 'title,asc' | 'viewCount,desc'

export const DEFAULT_KNOWLEDGE_SORT: KnowledgeSort = 'updatedAt,desc'

export const KNOWLEDGE_STATUS_OPTIONS: ReadonlyArray<{ value: KnowledgeStatus; label: string }> = [
  { value: 0, label: '草稿' },
  { value: 1, label: '已发布' },
  { value: 2, label: '已归档' }
]

export const KNOWLEDGE_STATUS_LABELS: Record<KnowledgeStatus, string> = {
  0: '草稿',
  1: '已发布',
  2: '已归档'
}

export const KNOWLEDGE_SOURCE_LABELS: Record<KnowledgeSourceType, string> = {
  1: '手工创建',
  2: 'AI 问答保存',
  3: 'Bug 转化'
}

export const KNOWLEDGE_SORT_OPTIONS: ReadonlyArray<{ value: KnowledgeSort; label: string }> = [
  { value: 'updatedAt,desc', label: '最近更新' },
  { value: 'createdAt,desc', label: '创建时间' },
  { value: 'title,asc', label: '标题' },
  { value: 'viewCount,desc', label: '浏览次数' }
]

/** 资源类型：1 项目 / 2 知识 / 3 代码 / 4 Bug */
export type ResourceType = 1 | 2 | 3 | 4
export type LinkRelation = 'belong' | 'related' | 'solve' | 'cite'

/* ---------- 数据结构 ---------- */

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface IdResult {
  id: string
}

export interface NamedVO {
  id: string
  name: string
  color?: string | null
}

export interface TagVO {
  id: string
  name: string
  color: string | null
  createdAt?: string
}

export interface CategoryVO {
  id: string
  parentId: string
  name: string
  sortNo: number
  /** 直接归属该分类且 deleted=0 的条目数，不含子分类 */
  count: number
  createdAt?: string
  updatedAt?: string
  children: CategoryVO[]
}

export interface KnowledgeVO {
  id: string
  title: string
  summary: string | null
  categoryId: string | null
  categoryName: string | null
  projectId: string | null
  projectName: string | null
  status: KnowledgeStatus
  sourceType: KnowledgeSourceType | null
  sourceId: string | null
  viewCount: number
  keywords: string | null
  version: number
  createdAt: string
  updatedAt: string
  tags: TagVO[]
}

export interface KnowledgeDetailVO {
  id: string
  title: string
  content: string | null
  summary: string | null
  category: NamedVO | null
  tags: NamedVO[]
  projects: NamedVO[]
  status: KnowledgeStatus
  sourceType: KnowledgeSourceType | null
  sourceId: string | null
  viewCount: number
  keywords: string | null
  version: number
  createdAt: string
  updatedAt: string
}

export interface LinkVO {
  id: string
  srcType: number
  srcId: string
  dstType: number
  dstId: string
  relation: string
  createdAt: string
}

/** G-11 关联列表项 */
export interface LinkItemVO {
  id: string
  relation: string
  direction: 'src' | 'dst'
  counterpartType: number
  counterpartTypeName: string
  counterpartId: string
  counterpartTitle: string
  counterpartRoute: string
  createdAt: string
}

/* ---------- 请求参数 ---------- */

export interface KnowledgeListQuery {
  page?: number
  size?: number
  categoryId?: string
  tagId?: string
  projectId?: string
  status?: KnowledgeStatus
  keyword?: string
  sort?: KnowledgeSort
}

export interface CreateKnowledgePayload {
  title: string
  content: string
  categoryId?: string
  projectId?: string
  status?: KnowledgeStatus
  sourceType?: 1 | 3
  sourceId?: string
  keywords?: string
  tagIds?: string[]
}

export interface UpdateKnowledgePayload {
  version: number
  title?: string
  content?: string
  /** 传 '0' 表示清空分类 */
  categoryId?: string
  /** 传 '0' 表示清空项目关联 */
  projectId?: string
  status?: KnowledgeStatus
  keywords?: string
  tagIds?: string[]
}

export interface CategorySavePayload {
  name: string
  parentId?: string
  sortNo?: number
}

export interface CategoryUpdatePayload {
  name?: string
  parentId?: string
  sortNo?: number
}

export interface TagSavePayload {
  name: string
  color?: string
}

export interface LinkPayload {
  dstType: ResourceType
  dstId: string
  relation?: LinkRelation
}

/* ---------- 接口封装 ---------- */

function remove<T>(url: string): Promise<T> {
  return service.delete(url) as unknown as Promise<T>
}

/** API-16 分页查询知识条目 */
export function listKnowledgeApi(params: KnowledgeListQuery): Promise<PageResult<KnowledgeVO>> {
  return get<PageResult<KnowledgeVO>>('/knowledge', { params })
}

/** API-17 新建知识条目 */
export function createKnowledgeApi(data: CreateKnowledgePayload): Promise<KnowledgeVO> {
  return post<KnowledgeVO>('/knowledge', data)
}

/** API-40 知识详情（浏览时累加 viewCount） */
export function getKnowledgeApi(id: string, silent = false): Promise<KnowledgeDetailVO> {
  return get<KnowledgeDetailVO>(`/knowledge/${id}`, { silent })
}

/** API-18 修改知识条目（含状态切换、乐观锁 version） */
export function updateKnowledgeApi(id: string, data: UpdateKnowledgePayload): Promise<KnowledgeVO> {
  return put<KnowledgeVO>(`/knowledge/${id}`, data)
}

/** G-02 逻辑删除 */
export function deleteKnowledgeApi(id: string): Promise<IdResult> {
  return remove<IdResult>(`/knowledge/${id}`)
}

/** API-20 维护条目标签（全量替换；不自动创建标签） */
export function setKnowledgeTagsApi(id: string, tagIds: string[]): Promise<TagVO[]> {
  return post<TagVO[]>(`/knowledge/${id}/tags`, { tagIds })
}

/** API-21 关联项目/代码/Bug（复用 M6，src 固定为当前知识） */
export function linkKnowledgeApi(id: string, data: LinkPayload): Promise<LinkVO> {
  return post<LinkVO>(`/knowledge/${id}/link`, data)
}

/** API-19 分类树（含各分类条目数） */
export function listCategoriesApi(): Promise<CategoryVO[]> {
  return get<CategoryVO[]>('/categories')
}

/** G-07 新建分类 */
export function createCategoryApi(data: CategorySavePayload): Promise<CategoryVO> {
  return post<CategoryVO>('/categories', data)
}

/** G-07 修改分类 */
export function updateCategoryApi(id: string, data: CategoryUpdatePayload): Promise<CategoryVO> {
  return put<CategoryVO>(`/categories/${id}`, data)
}

/** G-07 删除分类（级联删除子分类并置空条目分类） */
export function deleteCategoryApi(id: string): Promise<IdResult> {
  return remove<IdResult>(`/categories/${id}`)
}

/** G-08 标签列表 */
export function listTagsApi(): Promise<TagVO[]> {
  return get<TagVO[]>('/tags')
}

/** G-08 新建标签 */
export function createTagApi(data: TagSavePayload): Promise<TagVO> {
  return post<TagVO>('/tags', data)
}

/** G-08 删除标签（只解除关联，不删正文） */
export function deleteTagApi(id: string): Promise<IdResult> {
  return remove<IdResult>(`/tags/${id}`)
}

/** G-11 查询某资源的关联列表（队长实现的 M6 接口） */
export function listLinksApi(resourceType: ResourceType, resourceId: string): Promise<LinkItemVO[]> {
  return get<LinkItemVO[]>('/links', { params: { resourceType, resourceId } })
}

/** API-31 解除关联（队长实现的 M6 接口，会清理 knowledge_item.project_id） */
export function deleteLinkApi(id: string): Promise<IdResult> {
  return remove<IdResult>(`/links/${id}`)
}

/* ---------- 辅助函数 ---------- */

/** 分类树扁平化为缩进选项，供下拉选择使用 */
export function flattenCategories(nodes: CategoryVO[], depth = 0): Array<{ id: string; label: string; count: number }> {
  const result: Array<{ id: string; label: string; count: number }> = []
  for (const node of nodes) {
    result.push({ id: node.id, label: `${'　'.repeat(depth)}${depth ? '└ ' : ''}${node.name}`, count: node.count })
    result.push(...flattenCategories(node.children ?? [], depth + 1))
  }
  return result
}

/** 状态胶囊样式类 */
export function knowledgeStatusClass(status: KnowledgeStatus): string {
  return `status-${status}`
}

/** 后端时间统一 yyyy-MM-dd HH:mm:ss */
export function formatDateTime(value: string | null | undefined): string {
  return value && value.trim() ? value : '—'
}
