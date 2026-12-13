<template>
  <div class="mine">
    <!-- 概览 -->
    <section class="stat-grid">
      <div v-for="c in statCards" :key="c.label" class="panel stat-card">
        <div class="stat-icon" :style="{ background: c.bg, color: c.color }">
          <el-icon :size="18"><component :is="c.icon" /></el-icon>
        </div>
        <div class="stat-meta">
          <strong>{{ c.value }}</strong>
          <small>{{ c.label }}</small>
        </div>
      </div>
    </section>

    <section class="panel main-card">
      <el-tabs v-model="tab">
        <!-- 学习进度 -->
        <el-tab-pane label="学习进度" name="progress">
          <div class="sp-list">
            <div v-for="s in stageStats" :key="s.id" class="sp-item">
              <div class="sp-top">
                <span class="sp-name">{{ s.name }}</span>
                <span class="sp-num">{{ s.finished }} / {{ s.total }} 节</span>
              </div>
              <div class="sp-bar">
                <i :style="{ width: (s.total ? (s.finished / s.total) * 100 : 0) + '%', background: s.color }"></i>
              </div>
            </div>
          </div>
          <div class="lesson-chips">
            <div
              v-for="l in lessonStatus"
              :key="l.id"
              class="chip"
              :class="l.status === 2 ? 'done' : l.status === 1 ? 'doing' : ''"
              @click="router.push(`/learn/lesson/${l.id}`)"
            >
              <el-icon v-if="l.status === 2"><CircleCheckFilled /></el-icon>
              <el-icon v-else-if="l.status === 1"><Loading /></el-icon>
              <el-icon v-else><Clock /></el-icon>
              {{ l.title }}
            </div>
          </div>
        </el-tab-pane>

        <!-- 优化历史 -->
        <el-tab-pane label="优化历史" name="history">
          <el-table v-if="records.length" :data="records" size="small" style="width: 100%">
            <el-table-column label="时间" width="170">
              <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="原始提示词" min-width="220" show-overflow-tooltip>
              <template #default="{ row }">{{ row.rawPrompt }}</template>
            </el-table-column>
            <el-table-column label="得分" width="80">
              <template #default="{ row }">
                <span :style="{ color: scoreLevel(row.score).color }">{{ row.score }}</span>
              </template>
            </el-table-column>
            <el-table-column label="方式" width="84">
              <template #default="{ row }">
                <el-tag size="small" :type="row.mode === 'ai' ? 'success' : 'info'" effect="plain">
                  {{ row.mode === 'ai' ? 'AI' : '本地' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="180">
              <template #default="{ row }">
                <el-button size="small" text type="primary" @click="view(row)">查看</el-button>
                <el-button size="small" text type="primary" @click="applyToOptimizer(row)">载入优化器</el-button>
                <el-button size="small" text type="danger" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else class="empty-tip">还没有优化记录，去优化器体检一条提示词吧</div>
        </el-tab-pane>

        <!-- 我的模板 -->
        <el-tab-pane label="我的模板" name="templates">
          <div v-if="myTemplates.length" class="my-tpl-list">
            <div v-for="t in myTemplates" :key="t.id" class="my-tpl">
              <div class="my-tpl-head">
                <strong>{{ t.title }}</strong>
                <span class="pill">{{ t.category }}</span>
                <span class="pill"><el-icon><View /></el-icon>{{ t.useCount || 0 }}</span>
              </div>
              <pre class="code-block">{{ t.content }}</pre>
              <div class="my-tpl-actions">
                <el-button size="small" text type="primary" @click="copyText(t.content)">复制</el-button>
                <el-button size="small" text type="primary" @click="toOptimizer(t.content)">去优化器使用</el-button>
                <el-button size="small" text type="danger" @click="removeTpl(t)">删除</el-button>
              </div>
            </div>
          </div>
          <div v-else class="empty-tip">还没有自己的模板，可在「模板库」新建，或在优化器里把专业版存为模板</div>
        </el-tab-pane>
      </el-tabs>
    </section>

    <!-- 记录详情 -->
    <el-dialog v-model="detailVisible" title="优化记录详情" width="760px">
      <div v-if="current" class="detail">
        <div class="detail-item">
          <div class="detail-label">原始提示词</div>
          <pre class="code-block">{{ current.rawPrompt }}</pre>
        </div>
        <div class="detail-item">
          <div class="detail-label">优化后（{{ current.mode === 'ai' ? 'AI 深度优化' : '本地专业版' }}）</div>
          <pre class="code-block">{{ current.optimizedPrompt }}</pre>
        </div>
        <div class="detail-item">
          <div class="detail-label">维度得分</div>
          <div class="dim-grid">
            <div v-for="d in currentDims" :key="d.key" class="dim-item">
              <span>{{ d.name }}</span>
              <strong>{{ d.score }}/{{ d.max }}</strong>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="copyText(current?.optimizedPrompt)">复制优化结果</el-button>
        <el-button class="btn-grad" @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { learnApi, optimizeApi, templateApi } from '@/api'
import { copyText as copyToClipboard } from '@/utils/clipboard'
import { useUserStore } from '@/store/user'
import { DIMENSIONS, scoreLevel } from '@/utils/promptEngine'

const router = useRouter()
const user = useUserStore()

const tab = ref('progress')
const overview = ref(null)
const stages = ref([])
const progressMap = ref({})
const records = ref([])
const myTemplates = ref([])
const detailVisible = ref(false)
const current = ref(null)

const statCards = computed(() => [
  { label: '已完成课程', value: overview.value?.finished || 0, icon: 'CircleCheckFilled', color: '#34d399', bg: 'rgba(52,211,153,.14)' },
  { label: '优化次数', value: overview.value?.optimizeCount || 0, icon: 'MagicStick', color: '#8fa6ff', bg: 'rgba(109,124,255,.16)' },
  { label: '平均得分', value: overview.value?.avgScore || 0, icon: 'TrendCharts', color: '#22d3ee', bg: 'rgba(34,211,238,.14)' },
  { label: '我的模板', value: myTemplates.value.length, icon: 'Collection', color: '#fbbf24', bg: 'rgba(251,191,36,.14)' }
])

const stageStats = computed(() => overview.value?.stageStats || [])

const lessonStatus = computed(() => {
  const out = []
  stages.value.forEach((s) => {
    ;(s.lessons || []).forEach((l) => out.push({ ...l, status: progressMap.value[l.id] || 0 }))
  })
  return out
})

const currentDims = computed(() => {
  if (!current.value?.dimensions) return []
  try {
    const obj = JSON.parse(current.value.dimensions)
    return DIMENSIONS.map((d) => ({ key: d.key, name: d.name, max: d.max, score: obj[d.key] ?? 0 }))
  } catch {
    return []
  }
})

onMounted(async () => {
  try {
    const [ov, stagesRes, progRes, recRes, tplRes] = await Promise.all([
      learnApi.overview(user.userId),
      learnApi.stageList(),
      learnApi.progressList(user.userId),
      optimizeApi.list(user.userId),
      templateApi.list({ userId: user.userId })
    ])
    overview.value = ov.data
    stages.value = stagesRes.data || []
    const map = {}
    ;(progRes.data || []).forEach((p) => {
      map[p.lessonId] = p.status
    })
    progressMap.value = map
    records.value = recRes.data || []
    myTemplates.value = (tplRes.data || []).filter((t) => t.userId !== 0)
  } catch (e) {
    ElMessage.error(e.message || '加载失败')
  }
})

function view(row) {
  current.value = row
  detailVisible.value = true
}

function applyToOptimizer(row) {
  sessionStorage.setItem('prompt:template', row.rawPrompt || '')
  router.push('/optimize')
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('确定删除这条优化记录吗？', '删除记录', { type: 'warning' })
    await optimizeApi.remove({ id: row.id, userId: user.userId })
    records.value = records.value.filter((r) => r.id !== row.id)
    ElMessage.success('已删除')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

function toOptimizer(content) {
  sessionStorage.setItem('prompt:template', content || '')
  router.push('/optimize')
}

async function removeTpl(t) {
  try {
    await ElMessageBox.confirm(`确定删除模板「${t.title}」吗？`, '删除模板', { type: 'warning' })
    await templateApi.remove({ id: t.id, userId: user.userId })
    myTemplates.value = myTemplates.value.filter((x) => x.id !== t.id)
    ElMessage.success('已删除')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

async function copyText(text) {
  const ok = await copyToClipboard(text)
  if (ok) ElMessage.success('已复制')
  else ElMessage.warning('复制失败，请手动选中复制')
}

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')
</script>

<style scoped>
.mine {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
}
.stat-icon {
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  border-radius: 12px;
}
.stat-meta {
  display: flex;
  flex-direction: column;
}
.stat-meta strong {
  font-size: 22px;
}
.stat-meta small {
  font-size: 12px;
  color: var(--text-3);
}
.main-card {
  padding: 8px 20px 20px;
}
.sp-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 6px 0 14px;
}
.sp-top {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-2);
  margin-bottom: 7px;
}
.sp-num {
  font-size: 12px;
  color: var(--text-3);
}
.sp-bar {
  height: 7px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.07);
  overflow: hidden;
}
.sp-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  transition: width 0.5s ease;
}
.lesson-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 10px;
  border-top: 1px dashed var(--border);
}
.chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 12px;
  border-radius: 999px;
  font-size: 12.5px;
  color: var(--text-3);
  border: 1px solid var(--border);
  background: rgba(255, 255, 255, 0.03);
  cursor: pointer;
  transition: all 0.2s ease;
  max-width: 320px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.chip:hover {
  color: var(--text);
  border-color: var(--border-strong);
}
.chip.doing {
  color: #fbbf24;
  border-color: rgba(251, 191, 36, 0.4);
}
.chip.done {
  color: #34d399;
  border-color: rgba(52, 211, 153, 0.4);
  background: rgba(52, 211, 153, 0.07);
}
.my-tpl-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.my-tpl {
  padding: 14px 16px;
  border-radius: 12px;
  border: 1px solid var(--border);
  background: rgba(255, 255, 255, 0.03);
}
.my-tpl-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.my-tpl .code-block {
  max-height: 180px;
  overflow: auto;
  font-size: 12.5px;
}
.my-tpl-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  justify-content: flex-end;
}
.detail-item {
  margin-bottom: 16px;
}
.detail-label {
  font-size: 13px;
  color: var(--text-2);
  margin-bottom: 8px;
}
.detail .code-block {
  max-height: 220px;
  overflow: auto;
}
.dim-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
}
.dim-item {
  display: flex;
  justify-content: space-between;
  padding: 8px 12px;
  border-radius: 10px;
  border: 1px solid var(--border);
  background: rgba(255, 255, 255, 0.03);
  font-size: 12.5px;
  color: var(--text-2);
}

@media (max-width: 1080px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .dim-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>