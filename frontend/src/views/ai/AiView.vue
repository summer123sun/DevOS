<template>
  <div class="ai-view">
    <!-- 左：会话列表 -->
    <aside v-reveal="0" class="conv-panel page-card glass-mid">
      <div class="conv-head">
        <span class="conv-title">会话</span>
        <el-button size="small" type="primary" plain @click="startNewConversation">新对话</el-button>
      </div>

      <div v-if="convLoading" class="conv-loading">
        <el-skeleton :rows="4" animated />
      </div>

      <EmptyState
        v-else-if="convError"
        title="会话加载失败"
        :description="convError"
        :icon="WarnIcon"
        action-text="重试"
        compact
        @action="loadConversations"
      />

      <EmptyState
        v-else-if="conversations.length === 0"
        title="还没有会话"
        description="在右侧输入问题开始第一次提问"
        :icon="ChatIcon"
        compact
        guide-section="ai"
        :suggestions="['回答只依据你自己保存的资料', '检索不到时会明确说「资料不足」']"
      />

      <ul v-else class="conv-list">
        <li
          v-for="item in conversations"
          :key="item.id"
          class="conv-item"
          :class="{ 'is-active': item.id === activeId }"
          @click="openConversation(item.id)"
        >
          <div class="conv-item-main">
            <span class="conv-item-title">{{ item.title || '未命名会话' }}</span>
            <span class="conv-item-meta">{{ item.messageCount ?? 0 }} 条消息 · {{ item.updatedAt }}</span>
          </div>
          <div class="conv-item-actions" @click.stop>
            <el-button link :icon="EditIcon" title="重命名" @click="renameConversation(item)" />
            <el-button link :icon="DeleteIcon" title="删除" @click="removeConversation(item)" />
          </div>
        </li>
      </ul>

      <Pagination
        v-if="convTotal > 0"
        v-model:page="convPage"
        v-model:size="convSize"
        :total="convTotal"
        :sizes="[10, 20]"
        layout="prev, pager, next"
        :show-total="false"
        :disabled="convLoading"
        @change="loadConversations"
      />
    </aside>

    <!-- 右：对话区 -->
    <section v-reveal="80" class="chat-panel page-card glass-mid aurora-edge">
      <header class="chat-head">
        <div class="chat-head-main">
          <h3 class="chat-title">{{ activeTitle }}</h3>
          <span v-if="activeModel" class="chat-model">{{ activeModel }}</span>
        </div>
        <el-tag v-if="aiEnabled === 0" type="info" size="small">AI 已关闭</el-tag>
      </header>

      <el-alert
        v-if="aiEnabled === 0"
        class="ai-disabled-tip"
        type="info"
        :closable="false"
        show-icon
        title="AI 助手已在设置中关闭"
      >
        <template #default>
          <div class="tip-body">
            开启后即可基于个人知识库提问。
            <el-button link type="primary" @click="goSettings">前往设置</el-button>
          </div>
        </template>
      </el-alert>

      <div ref="messagesEl" class="message-scroll">
        <!-- 会话历史加载中 -->
        <div v-if="detailLoading" class="detail-loading">
          <el-skeleton :rows="5" animated />
        </div>

        <!-- 会话历史加载失败 -->
        <EmptyState
          v-else-if="detailError"
          title="会话加载失败"
          :description="detailError"
          :icon="WarnIcon"
          action-text="重试"
          @action="openConversation(pendingDetailId, true)"
        />

        <!-- 空态：引导 + 示例问题 -->
        <div v-else-if="messages.length === 0" class="chat-empty">
          <EmptyState
            title="基于你的知识库提问"
            description="回答只依据当前账号保存的项目、知识、代码与 Bug 资料；没有相关资料时会直接提示“资料不足”。"
            :icon="ChatIcon"
          />
          <div class="sample-list">
            <span class="sample-label">试试这样问：</span>
            <el-button
              v-for="sample in SAMPLE_QUESTIONS"
              :key="sample"
              size="small"
              plain
              :disabled="aiEnabled === 0"
              @click="fillQuestion(sample)"
            >
              {{ sample }}
            </el-button>
          </div>
        </div>

        <div v-else class="message-list">
          <div
            v-for="item in messages"
            :key="item.key"
            class="message-row"
            :class="item.role === 0 ? 'is-user' : 'is-assistant'"
          >
            <div class="avatar" :class="item.role === 0 ? 'avatar-user' : 'avatar-ai'">
              {{ item.role === 0 ? '我' : 'AI' }}
            </div>

            <div class="bubble-wrap">
              <div v-if="item.role === 0" class="bubble bubble-user">{{ item.content }}</div>

              <template v-else>
                <div v-if="item.status === 'error'" class="bubble bubble-error">
                  <div class="error-head">
                    <el-icon><WarningFilled /></el-icon>
                    <span>回答失败（{{ item.errorCode }}）</span>
                  </div>
                  <p class="error-text">{{ item.errorMessage }}</p>
                  <el-button size="small" type="primary" plain @click="retry(item)">重试</el-button>
                </div>

                <div v-else class="bubble bubble-ai">
                  <div
                    class="ai-content"
                    :class="{ 'is-streaming': item.status === 'streaming' }"
                    @click="handleContentClick($event, item)"
                    v-html="renderContent(item)"
                  />
                  <span v-if="item.status === 'streaming' && !item.content" class="typing">正在思考…</span>

                  <div v-if="item.status === 'done'" class="ai-actions">
                    <el-button link type="primary" :icon="DocumentAddIcon" @click="openSaveDialog(item)">
                      保存为知识
                    </el-button>
                    <span v-if="item.refs.length === 0" class="no-ref">未命中资料</span>
                    <span v-else class="ref-count">引用 {{ item.refs.length }} 条资料</span>
                  </div>

                  <div v-if="item.refs.length > 0" class="ref-block">
                    <span class="ref-title">引用来源</span>
                    <ul class="ref-list">
                      <li
                        v-for="(ref, index) in item.refs"
                        :key="ref.sourceType + ref.sourceId + index"
                        class="ref-item"
                        @click="openRoute(ref.route)"
                      >
                        <span class="ref-index">[{{ index + 1 }}]</span>
                        <span class="ref-name">{{ ref.title }}</span>
                        <span class="ref-snippet">{{ ref.snippet }}</span>
                      </li>
                    </ul>
                  </div>
                </div>
              </template>
            </div>
          </div>
        </div>
      </div>

      <footer class="chat-input">
        <el-input
          v-model="draft"
          type="textarea"
          :autosize="{ minRows: 2, maxRows: 6 }"
          resize="none"
          maxlength="1000"
          show-word-limit
          :disabled="aiEnabled === 0 || streaming"
          placeholder="Enter 发送，Shift + Enter 换行"
          @keydown="handleKeydown"
        />
        <div class="input-actions">
          <el-button v-if="streaming" :icon="VideoPauseIcon" @click="stopGenerating">停止生成</el-button>
          <el-button
            v-magnetic="0.2"
            type="primary"
            :icon="PromotionIcon"
            :loading="streaming"
            :disabled="aiEnabled === 0 || !draft.trim()"
            @click="send()"
          >
            发送
          </el-button>
        </div>
      </footer>
    </section>

    <!-- 保存为知识 -->
    <el-dialog v-model="saveDialogVisible" title="保存为知识条目" width="620px" :close-on-click-modal="false">
      <el-form label-width="76px">
        <el-form-item label="标题" required>
          <el-input v-model="saveForm.title" maxlength="120" show-word-limit placeholder="不超过 120 字" />
        </el-form-item>
        <el-form-item label="分类" :required="categoryRequired">
          <el-select
            v-model="saveForm.categoryId"
            :clearable="!categoryRequired"
            :loading="categoryLoading"
            :disabled="!categoryAvailable"
            :placeholder="categoryPlaceholder"
            :style="{ width: '100%' }"
          >
            <el-option v-for="item in categoryOptions" :key="item.id" :label="item.label" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="saveForm.content" type="textarea" :autosize="{ minRows: 8, maxRows: 16 }" />
        </el-form-item>
      </el-form>
      <p class="form-tip">
        保存后为草稿状态的 AI 来源知识（sourceType=2、status=0），可在知识页编辑分类与状态。{{
          categoryRequired ? '保存前需先选择分类。' : '分类接口不可用时可不选，保存后到知识页补设。'
        }}
      </p>
      <template #footer>
        <el-button @click="saveDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ChatDotRound,
  Delete,
  DocumentAdd,
  Edit,
  Promotion,
  VideoPause,
  Warning,
  WarningFilled
} from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import Pagination from '@/components/Pagination.vue'
import { useRevealFallback } from '@/components/revealFallback'
import {
  deleteConversationApi,
  getConversationApi,
  listConversationsApi,
  listKnowledgeCategoriesApi,
  parseChatEvent,
  renameConversationApi,
  saveAsKnowledgeApi,
  type ConversationVO,
  type KnowledgeCategoryNode,
  type MessageRole,
  type ReferenceVO
} from '@/api/ai'
import { postSse } from '@/api/sse'
import { getSettingsApi } from '@/api/user'
import { ApiError, getErrorMessage } from '@/api/request'

const SAMPLE_QUESTIONS = ['这个项目的技术栈是什么？', '缓存相关的知识有哪些？', '最近解决过的 Bug 怎么处理的？']

// Aurora 错落浮现兜底：IO 不回调时按视口几何补点亮，避免卡片停在透明态
useRevealFallback()

const ChatIcon = markRaw(ChatDotRound)
const WarnIcon = markRaw(Warning)
const EditIcon = markRaw(Edit)
const DeleteIcon = markRaw(Delete)
const DocumentAddIcon = markRaw(DocumentAdd)
const PromotionIcon = markRaw(Promotion)
const VideoPauseIcon = markRaw(VideoPause)

interface ChatItem {
  key: string
  role: MessageRole
  content: string
  refs: ReferenceVO[]
  createdAt?: string
  status: 'done' | 'streaming' | 'error'
  errorCode?: number
  errorMessage?: string
  /** 该回答对应的提问，用于重试 */
  question?: string
}

const router = useRouter()

/* ---------- 会话列表 ---------- */
const conversations = ref<ConversationVO[]>([])
const convTotal = ref(0)
const convPage = ref(1)
const convSize = ref(10)
const convLoading = ref(false)
const convError = ref('')

/* ---------- 当前会话 ---------- */
const activeId = ref('')
const activeTitle = ref('新对话')
const activeModel = ref('')
const messages = ref<ChatItem[]>([])
const detailLoading = ref(false)
const detailError = ref('')
const pendingDetailId = ref('')
const messagesEl = ref<HTMLElement | null>(null)

/* ---------- 输入与流式 ---------- */
const draft = ref('')
const streaming = ref(false)
const aiEnabled = ref<1 | 0>(1)
let controller: AbortController | null = null
let keySeed = 0

/* ---------- 保存为知识 ---------- */
const saveDialogVisible = ref(false)
const saving = ref(false)
const saveForm = ref({ title: '', content: '', categoryId: '' })

/* 分类来自 API-19（队友 B）。dev 基线上尚未上线，取不到时置灰并说明，不伪造选项。 */
const categoryLoading = ref(false)
const categoryAvailable = ref(false)
const categoryOptions = ref<{ id: string; label: string }[]>([])
const categoryPlaceholder = computed(() => {
  if (categoryLoading.value) return '分类加载中…'
  if (!categoryAvailable.value) return '分类接口未上线，可保存后在知识页设置'
  return categoryOptions.value.length ? '请选择分类' : '暂无分类，可保存后在知识页新建'
})
/** 分类接口可用且已有分类时，保存为知识必须先选分类（C-6） */
const categoryRequired = computed(() => categoryAvailable.value && categoryOptions.value.length > 0)

/** 把分类树压平成带层级前缀的选项，最多三层 */
function flattenCategories(nodes: KnowledgeCategoryNode[], depth = 0): { id: string; label: string }[] {
  const result: { id: string; label: string }[] = []
  for (const node of nodes ?? []) {
    if (!node?.id) continue
    const count = typeof node.count === 'number' ? `（${node.count}）` : ''
    result.push({ id: node.id, label: `${'　'.repeat(depth)}${node.name}${count}` })
    if (node.children?.length && depth < 2) {
      result.push(...flattenCategories(node.children, depth + 1))
    }
  }
  return result
}

async function loadCategories(): Promise<void> {
  // 已取到分类才复用缓存；上次为空（用户还没建分类）时每次重开都再取一次
  if (categoryLoading.value || categoryOptions.value.length > 0) return
  categoryLoading.value = true
  try {
    const tree = await listKnowledgeCategoriesApi(true)
    categoryOptions.value = flattenCategories(Array.isArray(tree) ? tree : [])
    categoryAvailable.value = true
  } catch {
    // 接口未上线或无权限：保持置灰，保存时不带 categoryId
    categoryAvailable.value = false
    categoryOptions.value = []
  } finally {
    categoryLoading.value = false
  }
}

function nextKey(prefix: string): string {
  keySeed += 1
  return `${prefix}-${keySeed}`
}

async function loadConversations(): Promise<void> {
  convLoading.value = true
  convError.value = ''
  try {
    const data = await listConversationsApi({ page: convPage.value, size: convSize.value }, true)
    conversations.value = data.records
    convTotal.value = data.total
  } catch (error) {
    conversations.value = []
    convTotal.value = 0
    convError.value = getErrorMessage(error, '会话列表加载失败，请稍后重试')
  } finally {
    convLoading.value = false
  }
}

/** 拉取首屏会话与用户 AI 开关状态 */
async function bootstrap(): Promise<void> {
  // 先点亮会话骨架，避免设置接口未返回时列表区提前闪空态
  convLoading.value = true
  const settingsTask = getSettingsApi()
    .then((settings) => {
      aiEnabled.value = settings.aiEnabled
    })
    .catch(() => {
      aiEnabled.value = 1
    })
  await Promise.all([settingsTask, loadConversations()])
}

async function openConversation(id: string, force = false): Promise<void> {
  if (streaming.value) {
    ElMessage.warning('请先停止当前生成')
    return
  }
  if (!id) return
  if (id === activeId.value && !force) return
  pendingDetailId.value = id
  detailLoading.value = true
  detailError.value = ''
  try {
    const detail = await getConversationApi(id, true)
    activeId.value = detail.id
    activeTitle.value = detail.title || '未命名会话'
    activeModel.value = detail.model
    const history = detail.messages ?? []
    let lastQuestion = ''
    messages.value = history.map((message) => {
      if (message.role === 0) lastQuestion = message.content
      return {
        key: nextKey('m'),
        role: message.role,
        content: message.content,
        refs: message.refs ?? [],
        createdAt: message.createdAt,
        status: 'done' as const,
        // 助手消息记住上一条提问，便于“保存为知识”回填标题与失败重试
        question: message.role === 1 ? lastQuestion : undefined
      }
    })
    await scrollToBottom()
  } catch (error) {
    detailError.value = getErrorMessage(error, '会话加载失败，请稍后重试')
  } finally {
    detailLoading.value = false
  }
}

function startNewConversation(): void {
  if (streaming.value) {
    ElMessage.warning('请先停止当前生成')
    return
  }
  activeId.value = ''
  activeTitle.value = '新对话'
  activeModel.value = ''
  messages.value = []
  detailError.value = ''
  pendingDetailId.value = ''
}

async function renameConversation(item: ConversationVO): Promise<void> {
  try {
    const result = await ElMessageBox.prompt('请输入新的会话标题（1～100 字）', '重命名会话', {
      inputValue: item.title,
      inputPattern: /^.{1,100}$/,
      inputErrorMessage: '标题长度需为 1～100 字',
      confirmButtonText: '保存',
      cancelButtonText: '取消'
    })
    const title = String(result.value ?? '').trim()
    if (!title) return
    await renameConversationApi(item.id, title)
    ElMessage.success('已重命名')
    if (item.id === activeId.value) activeTitle.value = title
    await loadConversations()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getErrorMessage(error, '重命名失败'))
  }
}

async function removeConversation(item: ConversationVO): Promise<void> {
  try {
    await ElMessageBox.confirm(`删除会话「${item.title || '未命名会话'}」？删除后该会话的消息不可恢复。`, '删除会话', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await deleteConversationApi(item.id)
    ElMessage.success('已删除会话')
    if (item.id === activeId.value) startNewConversation()
    // 删掉当前页唯一一条时回到上一页，避免空白页
    if (conversations.value.length === 1 && convPage.value > 1) {
      convPage.value -= 1
    }
    await loadConversations()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '删除失败'))
  }
}

/* ---------- 发送与流式渲染 ---------- */

function fillQuestion(text: string): void {
  draft.value = text
}

function handleKeydown(event: Event | KeyboardEvent): void {
  const keyboardEvent = event as KeyboardEvent
  if (keyboardEvent.key !== 'Enter' || keyboardEvent.shiftKey) return
  keyboardEvent.preventDefault()
  void send()
}

function appendMessage(item: ChatItem): void {
  messages.value = [...messages.value, item]
}

async function send(questionOverride?: string, options: { appendUser?: boolean } = {}): Promise<void> {
  if (aiEnabled.value === 0) return
  if (streaming.value) return
  const question = (questionOverride ?? draft.value).trim()
  if (!question) return

  const appendUser = options.appendUser !== false
  detailError.value = ''
  if (appendUser) {
    appendMessage({
      key: nextKey('u'),
      role: 0,
      content: question,
      refs: [],
      status: 'done'
    })
    draft.value = ''
  }

  const assistant: ChatItem = {
    key: nextKey('a'),
    role: 1,
    content: '',
    refs: [],
    status: 'streaming',
    question
  }
  appendMessage(assistant)

  const target = messages.value[messages.value.length - 1]
  streaming.value = true
  controller = new AbortController()
  await scrollToBottom()

  try {
    await postSse(
      '/ai/chat',
      { question, conversationId: activeId.value || undefined },
      {
        signal: controller.signal,
        onEvent: (event) => {
          const payload = parseChatEvent(event.data)
          if (!payload) return
          if (payload.type === 'meta') {
            if (!activeId.value) {
              activeId.value = payload.conversationId
              activeTitle.value = question.slice(0, 30)
              // 新会话会排到列表最前，回到第一页才能看到
              convPage.value = 1
            }
            target.refs = payload.references ?? []
            void scrollToBottom()
          } else if (payload.type === 'delta') {
            target.content += payload.content
            void scrollToBottom()
          } else if (payload.type === 'done') {
            target.refs = payload.references ?? target.refs
            target.status = 'done'
          } else if (payload.type === 'error') {
            target.status = 'error'
            target.errorCode = payload.code
            target.errorMessage = payload.message
          }
        }
      }
    )
    if (target.status === 'streaming') {
      target.status = 'done'
    }
  } catch (error) {
    if (controller?.signal.aborted) {
      target.status = 'done'
      target.content = target.content || '（已停止生成）'
    } else {
      target.status = 'error'
      const apiError = error instanceof ApiError ? error : null
      target.errorCode = apiError?.code ?? 50001
      target.errorMessage = getErrorMessage(error, 'AI 服务暂时不可用，请稍后重试')
    }
  } finally {
    streaming.value = false
    controller = null
    // 会话列表需要反映消息数与最新时间
    await loadConversations()
    // 服务端在返回 error 事件前已建好会话并落库用户消息，但错误事件里没有 conversationId；
    // 此时认领列表中最新的会话，避免重试时重复新建会话。
    if (!activeId.value && conversations.value.length > 0) {
      const latest = conversations.value[0]
      activeId.value = latest.id
      activeTitle.value = latest.title || question.slice(0, 30)
      activeModel.value = latest.model
    }
    await scrollToBottom()
  }
}

function stopGenerating(): void {
  controller?.abort()
}

async function retry(item: ChatItem): Promise<void> {
  const question = item.question
  if (!question) return
  // 去掉失败的回答气泡，保留原问题后重新提问
  messages.value = messages.value.filter((message) => message.key !== item.key)
  await send(question, { appendUser: false })
}

function renderContent(item: ChatItem): string {
  const escaped = escapeHtml(item.content)
  const withCite = escaped.replace(/\[(\d+)\]/g, (match, group: string) => {
    const index = Number(group)
    if (!Number.isFinite(index) || index < 1 || index > item.refs.length) return match
    return `<sup class="cite" data-cite="${index}">[${index}]</sup>`
  })
  return withCite.replace(/\n/g, '<br />')
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

/** 点击正文里的引用上标，跳到对应资料来源 */
function handleContentClick(event: MouseEvent, item: ChatItem): void {
  const target = (event.target as HTMLElement | null)?.closest('[data-cite]') as HTMLElement | null
  if (!target) return
  const index = Number(target.dataset.cite)
  const ref = item.refs[index - 1]
  if (ref?.route) openRoute(ref.route)
}

function openRoute(path: string): void {
  if (!path) return
  void router.push(path)
}

function goSettings(): void {
  void router.push('/settings')
}

async function scrollToBottom(): Promise<void> {
  await nextTick()
  const el = messagesEl.value
  if (el) el.scrollTop = el.scrollHeight
}

/* ---------- 保存为知识 ---------- */

function openSaveDialog(item: ChatItem): void {
  if (!item.content.trim()) {
    ElMessage.warning('当前回答为空，无法保存')
    return
  }
  saveForm.value = {
    title: item.question ? item.question.slice(0, 60) : 'AI 问答整理',
    content: item.content,
    categoryId: ''
  }
  saveDialogVisible.value = true
  void loadCategories()
}

async function submitSave(): Promise<void> {
  const title = saveForm.value.title.trim()
  const content = saveForm.value.content.trim()
  if (!title) {
    ElMessage.warning('请填写标题')
    return
  }
  if (!content) {
    ElMessage.warning('请填写正文')
    return
  }
  if (categoryRequired.value && !saveForm.value.categoryId) {
    ElMessage.warning('请选择分类后再保存')
    return
  }
  saving.value = true
  try {
    const saved = await saveAsKnowledgeApi({
      title,
      content,
      categoryId: categoryAvailable.value && saveForm.value.categoryId ? saveForm.value.categoryId : undefined
    })
    saveDialogVisible.value = false
    ElMessageBox.confirm(`已保存为知识草稿「${saved.title}」，是否立即打开编辑？`, '保存成功', {
      confirmButtonText: '去查看',
      cancelButtonText: '留在当前页'
    })
      .then(() => {
        void router.push(`/knowledge/${saved.id}`)
      })
      .catch(() => undefined)
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '保存失败，请稍后重试'))
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  void bootstrap()
})
</script>

<style scoped>
.ai-view {
  display: flex;
  gap: var(--devos-content-gap);
  height: calc(100vh - var(--devos-header-height) - 2 * var(--devos-content-gap));
  min-height: 520px;
}

/* 左侧会话列表 */
.conv-panel {
  display: flex;
  flex-direction: column;
  flex: 0 0 264px;
  gap: 8px;
  padding: 14px 12px;
  overflow: hidden;
}

.conv-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.conv-title {
  font-size: 14px;
  font-weight: 600;
}

.conv-loading {
  padding: 8px 4px;
}

.conv-list {
  flex: 1;
  overflow-y: auto;
}

.conv-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 10px;
  margin-bottom: 4px;
  cursor: pointer;
  border-radius: var(--devos-radius-btn);
  transition: background-color 0.15s;
}

.conv-item:hover {
  background: rgba(255, 255, 255, 0.07);
}

.conv-item.is-active {
  background: rgba(var(--mod-accent-rgb), 0.18);
  box-shadow: inset 2px 0 0 var(--mod-accent);
}

.conv-item-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}

.conv-item-title {
  overflow: hidden;
  font-size: 13px;
  color: var(--devos-color-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conv-item-meta {
  font-size: 11px;
  color: var(--devos-color-text-muted);
}

.conv-item-actions {
  display: none;
  flex-shrink: 0;
}

.conv-item:hover .conv-item-actions,
.conv-item.is-active .conv-item-actions {
  display: flex;
}

/* 右侧对话区 */
.chat-panel {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  padding: 0;
  overflow: hidden;
}

.chat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid var(--devos-color-border-light);
}

.chat-head-main {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}

.chat-title {
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-model {
  font-size: 11px;
  color: var(--devos-color-text-muted);
}

.ai-disabled-tip {
  margin: 10px 16px 0;
}

.tip-body {
  font-size: 12px;
}

.message-scroll {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
}

.detail-loading {
  padding: 8px 4px;
}

.chat-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
}

.sample-list {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding-bottom: 24px;
}

.sample-label {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.message-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.message-row {
  display: flex;
  gap: 10px;
}

.message-row.is-user {
  flex-direction: row-reverse;
}

.avatar {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  font-size: 12px;
  font-weight: 600;
  border-radius: 8px;
}

.avatar-user {
  color: var(--devos-color-surface);
  background: var(--devos-color-primary);
}

.avatar-ai {
  color: var(--devos-color-primary);
  background: rgba(var(--mod-accent-rgb), 0.2);
  box-shadow: 0 0 14px rgba(var(--mod-accent-rgb), 0.3);
}

.bubble-wrap {
  max-width: 78%;
  min-width: 0;
}

.bubble {
  padding: 10px 14px;
  font-size: 13.5px;
  line-height: 1.75;
  border-radius: var(--devos-radius-card);
}

.bubble-user {
  color: var(--devos-color-surface);
  white-space: pre-wrap;
  word-break: break-word;
  background: var(--devos-color-primary);
}

/* AI 气泡：实体高对比面，长文与代码在深色玻璃上保持可读 */
.bubble-ai {
  background: var(--devos-color-surface-solid);
  border: 1px solid var(--devos-glass-border);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.05);
}

.bubble-error {
  background: rgba(244, 116, 132, 0.14);
  border: 1px solid rgba(244, 116, 132, 0.32);
}

.error-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--devos-color-danger);
}

.error-text {
  margin: 6px 0 10px;
  font-size: 12.5px;
  color: var(--devos-color-text-secondary);
}

.ai-content {
  word-break: break-word;
  white-space: normal;
}

.ai-content :deep(.cite) {
  padding: 0 2px;
  font-size: 11px;
  color: var(--devos-color-primary);
  cursor: pointer;
}

.ai-content :deep(.cite:hover) {
  text-decoration: underline;
}

.typing {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.ai-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 12px;
  padding-top: 8px;
  margin-top: 8px;
  border-top: 1px dashed var(--devos-color-border);
}

.no-ref {
  font-size: 12px;
  color: var(--devos-color-warning);
  white-space: nowrap;
}

.ref-count {
  font-size: 12px;
  color: var(--devos-color-text-muted);
  white-space: nowrap;
}

.ref-block {
  padding-top: 8px;
  margin-top: 8px;
  border-top: 1px dashed var(--devos-color-border);
}

.ref-title {
  font-size: 12px;
  font-weight: 600;
  color: var(--devos-color-text-secondary);
}

.ref-list {
  margin-top: 4px;
}

.ref-item {
  display: flex;
  gap: 6px;
  padding: 3px 0;
  cursor: pointer;
  border-radius: var(--devos-radius-sm);
}

.ref-item:hover .ref-name {
  text-decoration: underline;
}

.ref-index {
  flex-shrink: 0;
  font-size: 12px;
  color: var(--devos-color-primary);
}

.ref-name {
  flex-shrink: 0;
  max-width: 40%;
  overflow: hidden;
  font-size: 12px;
  color: var(--devos-color-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ref-snippet {
  overflow: hidden;
  font-size: 12px;
  color: var(--devos-color-text-muted);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-input {
  display: flex;
  gap: 10px;
  align-items: flex-end;
  padding: 12px 16px;
  border-top: 1px solid var(--devos-color-border-light);
}

.input-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

/* 窄屏：会话列表与对话区上下堆叠，避免固定 264px 侧栏把对话区挤出视口 */
@media (max-width: 900px) {
  .ai-view {
    flex-direction: column;
    height: auto;
    min-height: 0;
  }

  .conv-panel {
    flex: none;
    max-height: 220px;
  }

  .chat-panel {
    min-height: 460px;
  }

  .bubble-wrap {
    max-width: 100%;
  }

  .chat-input {
    flex-direction: column;
    align-items: stretch;
  }

  .input-actions {
    flex-direction: row;
    justify-content: flex-end;
  }
}
</style>
