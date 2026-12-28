<template>
  <div class="growth-view">
    <div class="page-head growth-head">
      <div>
        <h2 class="page-title">个人成长</h2>
        <p class="page-desc">学习目标、投入统计与学习记录；累计投入 {{ formatMinutes(data?.totalMinutes ?? 0) }}。</p>
      </div>
      <el-button :icon="DownloadIcon" :loading="exporting" @click="handleExport">导出个人资料包</el-button>
    </div>

    <!-- 加载中 -->
    <div v-if="loading" class="page-card">
      <el-skeleton :rows="8" animated />
    </div>

    <!-- 出错 -->
    <div v-else-if="errorMessage" class="page-card">
      <EmptyState title="成长数据加载失败" :description="errorMessage" :icon="WarnIcon" action-text="重试" @action="load" />
    </div>

    <template v-else-if="data">
      <!-- 学习目标 -->
      <section class="page-card">
        <header class="card-head">
          <div class="card-head-main">
            <h3 class="card-title">学习目标</h3>
            <span class="card-sub">{{ activeGoals.length }} 个进行中</span>
          </div>
          <el-button type="primary" size="small" :icon="PlusIcon" @click="openGoalDialog()">新建目标</el-button>
        </header>

        <EmptyState
          v-if="data.goals.length === 0"
          title="还没有学习目标"
          description="设定一个可量化的目标（例如“完成 Spring Boot 实战”），每次记录学习都会推动进度。"
          :icon="TrendIcon"
          action-text="新建第一个目标"
          @action="openGoalDialog()"
        />

        <ul v-else class="goal-grid">
          <li v-for="goal in data.goals" :key="goal.id" class="goal-card" :class="`status-${goal.status}`">
            <div class="goal-top">
              <span class="goal-title">{{ goal.title }}</span>
              <span class="goal-status" :class="goal.status === 0 ? 'st-doing' : goal.status === 1 ? 'st-done' : 'st-drop'">
                {{ GOAL_STATUS_LABELS[goal.status] }}
              </span>
            </div>
            <p v-if="goal.description" class="goal-desc">{{ goal.description }}</p>
            <el-progress
              :percentage="goal.progress"
              :stroke-width="8"
              :show-text="false"
              :color="progressColor(goal.progress)"
            />
            <div class="goal-meta">
              <span>{{ goal.progress }}% · {{ goal.recordCount }} 条记录</span>
              <span v-if="goal.targetDate">目标日期 {{ goal.targetDate }}</span>
            </div>
            <div class="goal-actions">
              <el-button link type="primary" :icon="EditIcon" @click="openGoalDialog(goal)">编辑</el-button>
              <el-button
                v-if="goal.status === 0"
                link
                type="success"
                :loading="savingGoal"
                @click="markGoal(goal, 1)"
              >
                标记完成
              </el-button>
              <el-button v-if="goal.status === 0" link type="danger" @click="markGoal(goal, 2)">放弃</el-button>
            </div>
          </li>
        </ul>
      </section>

      <!-- 近 6 个月投入 -->
      <section class="page-card">
        <header class="card-head">
          <div class="card-head-main">
            <h3 class="card-title">近 6 个月投入</h3>
            <span class="card-sub">按月统计学习时长</span>
          </div>
          <span class="card-sub">总时长 {{ formatMinutes(data.totalMinutes) }}</span>
        </header>

        <EmptyState
          v-if="data.monthlyStats.length === 0"
          title="还没有学习记录"
          description="新增学习记录后即可看到月度投入趋势"
          :icon="TrendIcon"
          compact
        />

        <div v-else class="chart">
          <div class="chart-y">
            <span>{{ formatMinutes(chartAxisMax) }}</span>
            <span>{{ formatMinutes(Math.round(chartAxisMax / 2)) }}</span>
            <span>0</span>
          </div>
          <div class="chart-bars">
            <el-tooltip
              v-for="(stat, index) in data.monthlyStats"
              :key="stat.month"
              placement="top"
              effect="light"
              :content="`${stat.month}：${formatMinutes(stat.totalMinutes)}（${stat.recordCount} 条记录）`"
            >
              <div class="chart-col">
                <div class="chart-bar-wrap">
                  <div
                    class="chart-bar"
                    :class="{ 'is-empty': stat.totalMinutes === 0, 'is-current': index === data.monthlyStats.length - 1 }"
                    :style="{ height: barHeight(stat.totalMinutes) }"
                  />
                </div>
                <span class="chart-label">{{ monthLabel(stat.month) }}</span>
                <span class="chart-value">{{ stat.totalMinutes }}</span>
              </div>
            </el-tooltip>
          </div>
        </div>
        <p v-if="data.monthlyStats.length > 0" class="chart-tip">柱高按分钟数等比缩放，悬停查看每日明细统计。</p>
      </section>

      <!-- 学习记录 -->
      <section class="page-card">
        <header class="card-head">
          <div class="card-head-main">
            <h3 class="card-title">学习记录</h3>
            <span class="card-sub">{{ data.records.length }} 条</span>
          </div>
          <el-button type="primary" size="small" :icon="PlusIcon" @click="openRecordDialog">新增记录</el-button>
        </header>

        <EmptyState
          v-if="data.records.length === 0"
          title="还没有学习记录"
          description="每天记录学到的内容与投入时长，进度会自动累积到对应目标。"
          :icon="NotebookIcon"
          action-text="记录今天的学习"
          @action="openRecordDialog"
        />

        <ul v-else class="record-list">
          <li v-for="record in data.records" :key="record.id" class="record-item">
            <div class="record-date">
              <span class="record-day">{{ record.studyDate || record.createdAt.slice(0, 10) }}</span>
              <span class="record-duration">{{ record.durationMinutes ?? 0 }} 分钟</span>
            </div>
            <div class="record-main">
              <p class="record-content">{{ record.content }}</p>
              <span v-if="record.goalTitle" class="record-goal">关联目标：{{ record.goalTitle }}</span>
            </div>
            <el-button
              link
              type="danger"
              :icon="DeleteIcon"
              :loading="deletingId === record.id"
              @click="removeRecord(record)"
            >
              删除
            </el-button>
          </li>
        </ul>
      </section>
    </template>

    <!-- 目标弹窗 -->
    <el-dialog v-model="goalDialogVisible" :title="goalForm.id ? '编辑学习目标' : '新建学习目标'" width="560px">
      <el-form ref="goalFormRef" :model="goalForm" :rules="goalRules" label-width="86px">
        <el-form-item label="目标名称" prop="title">
          <el-input v-model="goalForm.title" maxlength="100" show-word-limit placeholder="例如：完成 Spring Boot 实战" />
        </el-form-item>
        <el-form-item label="目标说明" prop="description">
          <el-input v-model="goalForm.description" type="textarea" :autosize="{ minRows: 2, maxRows: 5 }" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="目标日期">
          <el-date-picker v-model="goalForm.targetDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="进度">
          <el-slider v-model="goalForm.progress" :step="10" show-stops :format-tooltip="(value: number) => `${value}%`" />
        </el-form-item>
        <el-form-item v-if="goalForm.id" label="状态">
          <el-select v-model="goalForm.status" :style="{ width: '100%' }">
            <el-option v-for="(label, value) in GOAL_STATUS_LABELS" :key="value" :label="label" :value="Number(value) as GoalStatus" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="goalDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingGoal" @click="submitGoal">保存</el-button>
      </template>
    </el-dialog>

    <!-- 学习记录弹窗 -->
    <el-dialog v-model="recordDialogVisible" title="新增学习记录" width="560px">
      <el-form ref="recordFormRef" :model="recordForm" :rules="recordRules" label-width="86px">
        <el-form-item label="学习内容" prop="content">
          <el-input
            v-model="recordForm.content"
            type="textarea"
            :autosize="{ minRows: 3, maxRows: 6 }"
            maxlength="500"
            show-word-limit
            placeholder="今天学了什么？例如：完成 Spring Security 过滤链配置"
          />
        </el-form-item>
        <el-form-item label="学习日期">
          <el-date-picker v-model="recordForm.studyDate" type="date" value-format="YYYY-MM-DD" placeholder="默认今天" />
        </el-form-item>
        <el-form-item label="投入时长">
          <el-input-number v-model="recordForm.durationMinutes" :min="0" :max="1440" :step="15" controls-position="right" />
          <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item label="关联目标">
          <el-select v-model="recordForm.goalId" clearable placeholder="可不选" :style="{ width: '100%' }">
            <el-option
              v-for="goal in openGoalOptions"
              :key="goal.id"
              :label="goal.title"
              :value="goal.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="recordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingRecord" @click="submitRecord">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  Delete,
  Download,
  Edit,
  Notebook,
  Plus,
  TrendCharts,
  Warning
} from '@element-plus/icons-vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  GOAL_STATUS_LABELS,
  buildExportFileName,
  createLearningRecordApi,
  deleteLearningRecordApi,
  downloadBlob,
  exportArchiveApi,
  getGrowthApi,
  saveGoalApi,
  type GoalStatus,
  type GoalVO,
  type GrowthVO,
  type RecordVO
} from '@/api/goal'
import { getErrorMessage } from '@/api/request'
import { useUserStore } from '@/stores/user'

const DownloadIcon = markRaw(Download)
const PlusIcon = markRaw(Plus)
const EditIcon = markRaw(Edit)
const DeleteIcon = markRaw(Delete)
const TrendIcon = markRaw(TrendCharts)
const NotebookIcon = markRaw(Notebook)
const WarnIcon = markRaw(Warning)

const userStore = useUserStore()

const loading = ref(true)
const errorMessage = ref('')
const data = ref<GrowthVO | null>(null)

/* ---------- 目标弹窗 ---------- */
const goalDialogVisible = ref(false)
const goalFormRef = ref<FormInstance>()
const savingGoal = ref(false)
const goalForm = reactive<{
  id: string
  title: string
  description: string
  targetDate: string
  progress: number
  status: GoalStatus
}>({ id: '', title: '', description: '', targetDate: '', progress: 0, status: 0 })

const goalRules: FormRules = {
  title: [{ required: true, message: '请输入目标名称', trigger: 'blur' }]
}

/* ---------- 记录弹窗 ---------- */
const recordDialogVisible = ref(false)
const recordFormRef = ref<FormInstance>()
const savingRecord = ref(false)
const deletingId = ref('')
const recordForm = reactive<{
  content: string
  studyDate: string
  durationMinutes: number
  goalId: string
}>({ content: '', studyDate: '', durationMinutes: 30, goalId: '' })

const recordRules: FormRules = {
  content: [{ required: true, message: '请填写学习内容', trigger: 'blur' }]
}

const exporting = ref(false)

const activeGoals = computed(() => (data.value?.goals ?? []).filter((goal) => goal.status === 0))
/** 关联目标下拉：仅进行中的目标可选 */
const openGoalOptions = computed(() => activeGoals.value)

const maxMonthlyMinutes = computed(() => {
  const list = data.value?.monthlyStats ?? []
  return Math.max(...list.map((item) => item.totalMinutes), 0)
})

/** 坐标轴上限：向上取整到 30 分钟的倍数；全零时用 60 分钟兜底，避免出现重复刻度 */
const chartAxisMax = computed(() => {
  const max = maxMonthlyMinutes.value
  return max <= 0 ? 60 : Math.ceil(max / 30) * 30
})

function formatMinutes(minutes: number): string {
  const value = Number(minutes) || 0
  if (value < 60) return `${value} 分钟`
  const hours = Math.floor(value / 60)
  const rest = value % 60
  return rest === 0 ? `${hours} 小时` : `${hours} 小时 ${rest} 分钟`
}

function monthLabel(month: string): string {
  const parts = month.split('-')
  return parts.length === 2 ? `${Number(parts[1])} 月` : month
}

function barHeight(minutes: number): string {
  if (!minutes) return '2px'
  const ratio = Math.max(minutes / chartAxisMax.value, 0.06)
  return `${Math.round(ratio * 100)}%`
}

function progressColor(progress: number): string {
  if (progress >= 100) return 'var(--devos-color-success)'
  if (progress >= 60) return 'var(--devos-color-primary)'
  return 'var(--devos-color-warning)'
}

function todayString(): string {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

async function load(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    data.value = await getGrowthApi(true)
  } catch (error) {
    data.value = null
    errorMessage.value = getErrorMessage(error, '成长数据加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

/* ---------- 目标操作 ---------- */

function openGoalDialog(goal?: GoalVO): void {
  goalForm.id = goal?.id ?? ''
  goalForm.title = goal?.title ?? ''
  goalForm.description = goal?.description ?? ''
  goalForm.targetDate = goal?.targetDate ?? ''
  goalForm.progress = goal?.progress ?? 0
  goalForm.status = goal?.status ?? 0
  goalDialogVisible.value = true
}

async function submitGoal(): Promise<void> {
  const form = goalFormRef.value
  if (form) {
    const valid = await form.validate().catch(() => false)
    if (!valid) return
  }
  savingGoal.value = true
  try {
    await saveGoalApi({
      id: goalForm.id || undefined,
      title: goalForm.title.trim(),
      description: goalForm.description.trim() || undefined,
      targetDate: goalForm.targetDate || null,
      progress: goalForm.progress,
      // 编辑时允许改状态，便于把误标完成/放弃的目标重新置为进行中
      status: goalForm.id ? goalForm.status : undefined
    })
    ElMessage.success(goalForm.id ? '目标已更新' : '目标已创建')
    goalDialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '目标保存失败'))
  } finally {
    savingGoal.value = false
  }
}

async function markGoal(goal: GoalVO, status: GoalStatus): Promise<void> {
  const text = status === 1 ? '标记为已完成' : '放弃该目标'
  try {
    await ElMessageBox.confirm(`确认${text}「${goal.title}」？`, '修改目标状态', {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  savingGoal.value = true
  try {
    await saveGoalApi({
      id: goal.id,
      title: goal.title,
      description: goal.description ?? undefined,
      targetDate: goal.targetDate,
      progress: status === 1 ? 100 : goal.progress,
      status
    })
    ElMessage.success('目标状态已更新')
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '目标状态更新失败'))
  } finally {
    savingGoal.value = false
  }
}

/* ---------- 学习记录操作 ---------- */

function openRecordDialog(): void {
  recordForm.content = ''
  recordForm.studyDate = todayString()
  recordForm.durationMinutes = 30
  recordForm.goalId = ''
  recordDialogVisible.value = true
}

async function submitRecord(): Promise<void> {
  const form = recordFormRef.value
  if (form) {
    const valid = await form.validate().catch(() => false)
    if (!valid) return
  }
  savingRecord.value = true
  try {
    await createLearningRecordApi({
      content: recordForm.content.trim(),
      studyDate: recordForm.studyDate || todayString(),
      durationMinutes: recordForm.durationMinutes,
      goalId: recordForm.goalId || null
    })
    ElMessage.success('学习记录已保存')
    recordDialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '学习记录保存失败'))
  } finally {
    savingRecord.value = false
  }
}

async function removeRecord(record: RecordVO): Promise<void> {
  try {
    await ElMessageBox.confirm('删除后该条学习记录不可恢复，确认删除？', '删除学习记录', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  deletingId.value = record.id
  try {
    await deleteLearningRecordApi(record.id)
    ElMessage.success('已删除')
    await load()
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '删除失败'))
  } finally {
    deletingId.value = ''
  }
}

/* ---------- 导出 ---------- */

async function handleExport(): Promise<void> {
  exporting.value = true
  try {
    const blob = await exportArchiveApi()
    const fileName = buildExportFileName(userStore.profile?.username ?? 'user')
    downloadBlob(blob, fileName)
    ElMessage.success(`已导出 ${fileName}`)
  } catch (error) {
    ElMessage.error(getErrorMessage(error, '导出失败，请稍后重试'))
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  void load()
})
</script>

<style scoped>
.growth-head {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 10px;
  margin-bottom: 12px;
  border-bottom: 1px solid var(--devos-color-border-light);
}

.card-head-main {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.card-title {
  font-size: 15px;
  font-weight: 600;
}

.card-sub {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

/* 目标卡片 */
.goal-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 12px;
}

.goal-card {
  padding: 14px;
  background: var(--devos-color-bg);
  border: 1px solid var(--devos-color-border-light);
  border-radius: var(--devos-radius-card);
}

.goal-card.status-1 {
  background: var(--el-color-success-light-9);
}

.goal-card.status-2 {
  opacity: 0.78;
}

.goal-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.goal-title {
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
}

.goal-status {
  flex-shrink: 0;
  padding: 0 8px;
  font-size: 11px;
  line-height: 18px;
  border-radius: 999px;
}

.st-doing {
  color: var(--devos-color-primary);
  background: var(--devos-color-primary-light);
}

.st-done {
  color: var(--devos-color-success);
  background: var(--el-color-success-light-9);
}

.st-drop {
  color: var(--devos-color-text-muted);
  background: var(--devos-color-border-light);
}

.goal-desc {
  margin-bottom: 8px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--devos-color-text-secondary);
}

.goal-meta {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 6px;
  margin-top: 6px;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

.goal-actions {
  display: flex;
  gap: 4px;
  margin-top: 8px;
}

/* 图表 */
.chart {
  display: flex;
  gap: 10px;
  height: 200px;
  padding-top: 8px;
}

.chart-y {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding-bottom: 22px;
  font-size: 11px;
  color: var(--devos-color-text-muted);
  text-align: right;
}

.chart-bars {
  display: flex;
  flex: 1;
  gap: 10px;
  align-items: stretch;
}

.chart-col {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  height: 100%;
}

.chart-bar-wrap {
  display: flex;
  align-items: flex-end;
  justify-content: center;
  width: 100%;
  height: 100%;
}

.chart-bar {
  width: 60%;
  max-width: 46px;
  background: linear-gradient(180deg, var(--el-color-primary-light-3) 0%, var(--devos-color-primary) 100%);
  border-radius: 6px 6px 2px 2px;
  transition: height 0.3s ease;
}

.chart-bar.is-empty {
  background: var(--el-border-color);
}

.chart-bar.is-current {
  background: linear-gradient(180deg, var(--devos-color-primary) 0%, var(--devos-color-primary-active) 100%);
  box-shadow: 0 0 0 1px rgba(43, 87, 151, 0.2) inset;
}

.chart-label {
  margin-top: 6px;
  font-size: 11px;
  color: var(--devos-color-text-secondary);
}

.chart-value {
  margin-top: 2px;
  font-size: 11px;
  color: var(--devos-color-text-muted);
}

.chart-tip {
  margin-top: 8px;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

/* 学习记录 */
.record-list {
  display: flex;
  flex-direction: column;
}

.record-item {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 10px 6px;
  border-bottom: 1px dashed var(--devos-color-border-light);
}

.record-item:last-child {
  border-bottom: none;
}

.record-date {
  display: flex;
  flex: 0 0 108px;
  flex-direction: column;
  font-size: 12px;
  color: var(--devos-color-text-secondary);
}

.record-day {
  font-weight: 600;
}

.record-duration {
  color: var(--devos-color-text-muted);
}

.record-main {
  flex: 1;
  min-width: 0;
}

.record-content {
  font-size: 13px;
  line-height: 1.7;
  word-break: break-word;
}

.record-goal {
  display: inline-block;
  margin-top: 2px;
  font-size: 12px;
  color: var(--devos-color-primary);
}

.unit {
  margin-left: 8px;
  font-size: 12px;
  color: var(--devos-color-text-muted);
}

/* 窄屏：记录行堆叠，图表柱标签不挤压 */
@media (max-width: 640px) {
  .record-item {
    flex-wrap: wrap;
    gap: 6px;
  }

  .record-date {
    flex: 1 1 100%;
    flex-direction: row;
    gap: 8px;
  }

  .chart {
    height: 168px;
  }

  .chart-bars {
    gap: 4px;
  }

  .goal-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
