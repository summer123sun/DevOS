<template>
  <div class="growth-page">
    <div class="page-head">
      <h2 class="page-title">个人成长</h2>
      <p class="page-desc">学习目标、投入记录与技能积累轨迹</p>
    </div>

    <!-- 概览条 -->
    <section class="growth-hero glass-mid aurora-edge" v-reveal="0">
      <div class="hero-stat">
        <span class="hero-label">累计学习投入</span>
        <span class="hero-num aurora-text">{{ hours }}<small> 小时</small></span>
      </div>
      <div class="hero-divider" />
      <div class="hero-stat">
        <span class="hero-label">进行中目标</span>
        <span class="hero-num">{{ activeGoals }}<small> 个</small></span>
      </div>
      <div class="hero-divider" />
      <div class="hero-stat">
        <span class="hero-label">学习记录</span>
        <span class="hero-num">{{ records.length }}<small> 条</small></span>
      </div>
      <div class="hero-bars" aria-hidden="true">
        <span v-for="(m, i) in monthlyStats" :key="m.month" :style="{ height: barHeight(m.totalMinutes) + '%', opacity: 0.45 + i * 0.08 }" />
      </div>
    </section>

    <div class="growth-grid">
      <!-- 目标进度 -->
      <section class="glass-mid panel" v-reveal="60">
        <div class="panel-head">
          <h3><el-icon><Aim /></el-icon>学习目标</h3>
          <button type="button" class="mini-btn" @click="dialog = true">+ 新建目标</button>
        </div>
        <div v-if="goals.length" class="goal-list">
          <div v-for="g in goals" :key="g.id" class="goal-item">
            <div class="goal-top">
              <span class="goal-title">{{ g.title }}</span>
              <span class="goal-pct">{{ g.progress }}%</span>
            </div>
            <p v-if="g.description" class="goal-desc">{{ g.description }}</p>
            <div class="goal-track"><span :style="{ width: g.progress + '%' }" /></div>
            <div class="goal-meta">
              <span>{{ g.status === 1 ? '已完成' : '进行中' }} · {{ g.recordCount }} 条记录</span>
              <span v-if="g.targetDate">目标 {{ g.targetDate }}</span>
            </div>
          </div>
        </div>
        <div v-else class="panel-empty">还没有学习目标，点右上角新建一个吧</div>
      </section>

      <!-- 近 6 个月投入 -->
      <section class="glass-mid panel" v-reveal="120">
        <div class="panel-head"><h3><el-icon><TrendCharts /></el-icon>月度投入</h3></div>
        <div v-if="monthlyStats.length" class="month-chart">
          <div v-for="m in monthlyStats" :key="m.month" class="month-col">
            <span class="month-val">{{ m.totalMinutes }}m</span>
            <div class="month-track"><span :style="{ height: barHeight(m.totalMinutes) + '%' }" /></div>
            <span class="month-label">{{ m.month.slice(5) }}月</span>
          </div>
        </div>
        <div v-else class="panel-empty">暂无月度投入数据</div>
      </section>
    </div>

    <!-- 学习记录 -->
    <section class="glass-mid panel" v-reveal="180">
      <div class="panel-head"><h3><el-icon><Notebook /></el-icon>最近学习记录</h3></div>
      <div v-if="records.length" class="record-list">
        <div v-for="r in records.slice(0, 8)" :key="r.id" class="record-row">
          <span class="record-date">{{ r.studyDate.slice(5) }}</span>
          <span class="record-goal">{{ r.goalTitle || '自由学习' }}</span>
          <span class="record-content">{{ r.content }}</span>
          <span class="record-dur">{{ r.durationMinutes }} 分钟</span>
        </div>
      </div>
      <div v-else class="panel-empty">暂无学习记录</div>
    </section>

    <el-dialog v-model="dialog" title="新建学习目标" width="440px" append-to-body>
      <el-form :model="form" label-position="top">
        <el-form-item label="目标名称" required><el-input v-model="form.title" placeholder="如：掌握 Spring 事务机制" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="2" placeholder="选填" /></el-form-item>
        <el-form-item label="目标日期"><el-date-picker v-model="form.targetDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveGoal">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Aim, Notebook, TrendCharts } from '@element-plus/icons-vue'
import { getGrowthApi, saveGoalApi, type GoalVO, type RecordVO, type MonthlyStatVO } from '@/api/aurora'

const goals = ref<GoalVO[]>([])
const records = ref<RecordVO[]>([])
const monthlyStats = ref<MonthlyStatVO[]>([])
const totalMinutes = ref(0)
const activeGoals = computed(() => goals.value.filter((g) => g.status !== 1).length)
const hours = computed(() => (totalMinutes.value / 60).toFixed(1))
const maxMinutes = computed(() => Math.max(60, ...monthlyStats.value.map((m) => m.totalMinutes)))
const barHeight = (m: number) => Math.max(8, Math.round((m / maxMinutes.value) * 100))

const dialog = ref(false)
const saving = ref(false)
const form = reactive({ title: '', description: '', targetDate: '' })

async function load() {
  const res = await getGrowthApi().catch(() => null)
  if (!res) return
  goals.value = res.goals || []
  records.value = res.records || []
  monthlyStats.value = res.monthlyStats || []
  totalMinutes.value = res.totalMinutes || 0
}
async function saveGoal() {
  if (!form.title.trim()) { ElMessage.warning('请填写目标名称'); return }
  saving.value = true
  try {
    await saveGoalApi({ title: form.title.trim(), description: form.description || undefined, targetDate: form.targetDate || undefined })
    ElMessage.success('目标已保存')
    dialog.value = false
    form.title = ''; form.description = ''; form.targetDate = ''
    await load()
  } finally { saving.value = false }
}
onMounted(load)
</script>

<style scoped>
.growth-page { display: flex; flex-direction: column; gap: 18px; }
.growth-hero {
  position: relative; display: flex; align-items: center; gap: 32px;
  padding: 26px 32px; border-radius: 20px; overflow: hidden;
}
.hero-stat { display: flex; flex-direction: column; gap: 4px; }
.hero-label { font-size: 12px; color: var(--devos-color-text-secondary); }
.hero-num { font-size: 32px; font-weight: 700; color: #fff; letter-spacing: -1px; line-height: 1.15; }
.hero-num small { font-size: 13px; font-weight: 500; color: var(--devos-color-text-secondary); letter-spacing: 0; }
.hero-divider { width: 1px; height: 40px; background: rgba(255, 255, 255, 0.1); }
.hero-bars { position: absolute; right: 26px; bottom: 0; display: flex; align-items: flex-end; gap: 6px; height: 64px; opacity: 0.8; }
.hero-bars span { width: 14px; border-radius: 4px 4px 0 0; background: linear-gradient(180deg, #f480bd, #c084fc); }
.growth-grid { display: grid; grid-template-columns: 1.1fr 0.9fr; gap: 16px; }
.panel { padding: 22px; border-radius: 18px; }
.panel-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.panel-head h3 { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 600; color: #fff; }
.panel-head h3 .el-icon { color: #f480bd; }
.mini-btn { padding: 5px 12px; border-radius: 8px; border: 1px solid rgba(244, 128, 189, 0.35); background: rgba(244, 128, 189, 0.14); color: #f8b4da; font-family: inherit; font-size: 12px; cursor: pointer; }
.panel-empty { padding: 30px 4px; font-size: 13px; color: var(--devos-color-text-muted); }
.goal-list { display: flex; flex-direction: column; gap: 16px; }
.goal-top { display: flex; justify-content: space-between; align-items: center; }
.goal-title { font-size: 13.5px; font-weight: 600; color: var(--devos-color-text); }
.goal-pct { font-size: 12px; font-weight: 600; color: #f480bd; }
.goal-desc { margin: 3px 0 8px; font-size: 12px; color: var(--devos-color-text-secondary); }
.goal-track { height: 6px; margin-top: 8px; border-radius: 6px; background: rgba(255, 255, 255, 0.08); overflow: hidden; }
.goal-track span { display: block; height: 100%; border-radius: 6px; background: linear-gradient(90deg, #f480bd, #c084fc); }
.goal-meta { display: flex; justify-content: space-between; margin-top: 6px; font-size: 11px; color: var(--devos-color-text-muted); }
.month-chart { display: flex; align-items: flex-end; justify-content: space-around; height: 190px; gap: 10px; padding-top: 16px; }
.month-col { display: flex; flex-direction: column; align-items: center; flex: 1; height: 100%; }
.month-val { font-size: 10px; color: var(--devos-color-text-muted); margin-bottom: 6px; }
.month-track { width: 100%; max-width: 38px; flex: 1; display: flex; align-items: flex-end; border-radius: 8px; background: rgba(255, 255, 255, 0.04); }
.month-track span { display: block; width: 100%; border-radius: 8px; background: linear-gradient(180deg, #c084fc, #6b5cff); }
.month-label { margin-top: 8px; font-size: 11px; color: var(--devos-color-text-secondary); }
.record-list { display: flex; flex-direction: column; gap: 2px; }
.record-row { display: flex; align-items: center; gap: 14px; padding: 10px 12px; border-radius: 10px; }
.record-row:hover { background: rgba(255, 255, 255, 0.05); }
.record-date { font-size: 11.5px; color: var(--devos-color-text-muted); white-space: nowrap; }
.record-goal { font-size: 12px; color: #f8b4da; white-space: nowrap; }
.record-content { flex: 1; font-size: 12.5px; color: var(--devos-color-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.record-dur { font-size: 11.5px; color: var(--devos-color-text-muted); white-space: nowrap; }
@media (max-width: 960px) { .growth-grid { grid-template-columns: 1fr; } }
</style>
