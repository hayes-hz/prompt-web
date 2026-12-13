<template>
  <div class="learn">
    <!-- 四阶段卡片 -->
    <div class="stages">
      <div
        v-for="s in stages"
        :key="s.id"
        class="stage-card panel panel-hover"
        :class="{ active: s.code === activeCode }"
        :style="{ '--stage-color': s.color }"
        @click="activeCode = s.code"
      >
        <div class="stage-top">
          <div class="stage-icon"><el-icon :size="20"><component :is="s.icon || 'Reading'" /></el-icon></div>
          <div class="stage-name">
            <strong>{{ s.name }}</strong>
            <small>{{ s.subtitle }}</small>
          </div>
        </div>
        <p class="stage-desc">{{ s.description }}</p>
        <div class="stage-bottom">
          <span class="pill">{{ s.lessons.length }} 节课</span>
          <span class="pill">约 {{ s.totalMinutes }} 分钟</span>
          <span class="pill done" v-if="stageDone(s) > 0">已完成 {{ stageDone(s) }}/{{ s.lessons.length }}</span>
        </div>
        <div class="stage-bar">
          <i :style="{ width: (stageDone(s) / s.lessons.length) * 100 + '%', background: s.color }"></i>
        </div>
      </div>
    </div>

    <!-- 当前阶段课程列表 -->
    <section class="panel lessons-card">
      <div class="section-head">
        <div class="section-title">{{ current?.name }} · 课程列表</div>
        <div class="head-right">
          <span class="section-sub">
            已完成 {{ stageDone(current) }}/{{ current?.lessons.length || 0 }} 节
          </span>
          <el-button v-if="isAdmin" size="small" class="btn-grad" @click="openImport">
            <el-icon><Upload /></el-icon>导入文档
          </el-button>
        </div>
      </div>

      <div class="lesson-list">
        <div
          v-for="(l, i) in current?.lessons || []"
          :key="l.id"
          class="lesson-row"
          @click="router.push(`/learn/lesson/${l.id}`)"
        >
          <div class="idx" :class="statusClass(l.id)">{{ String(i + 1).padStart(2, '0') }}</div>
          <div class="lesson-main">
            <div class="lesson-title">
              {{ l.title }}
              <el-icon v-if="progressMap[l.id] === 2" class="ok-icon"><CircleCheckFilled /></el-icon>
              <span v-else-if="progressMap[l.id] === 1" class="pill learning">学习中</span>
            </div>
            <p class="lesson-summary">{{ l.summary }}</p>
            <div class="lesson-tags">
              <span v-for="t in splitTags(l.tags)" :key="t" class="pill">{{ t }}</span>
              <span class="pill time"><el-icon><Clock /></el-icon>{{ l.duration }} 分钟</span>
            </div>
          </div>
          <div class="row-actions">
            <el-icon v-if="isAdmin" class="del-icon" title="删除课程" @click.stop="onDelete(l)"><Delete /></el-icon>
            <el-icon class="arrow"><ArrowRight /></el-icon>
          </div>
        </div>
      </div>
    </section>

    <!-- 管理员：导入自定义提示词文档 -->
    <el-dialog v-model="importVisible" title="导入提示词文档" width="640px">
      <el-form label-position="top">
        <el-form-item label="所属阶段">
          <el-select v-model="form.stageId" style="width: 100%">
            <el-option v-for="s in stages" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="课程标题">
          <el-input v-model="form.title" maxlength="60" placeholder="例如：少样本提示实战" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="一句话简介" style="flex: 1">
            <el-input v-model="form.summary" maxlength="120" placeholder="列表页展示的简介" />
          </el-form-item>
          <el-form-item label="时长（分钟）" style="width: 140px">
            <el-input-number v-model="form.duration" :min="1" :max="300" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="标签（逗号分隔，选填）">
          <el-input v-model="form.tags" maxlength="60" placeholder="例如：Few-shot,实战" />
        </el-form-item>
        <el-form-item>
          <template #label>
            <div class="content-label">
              <span>正文（Markdown）</span>
              <el-button size="small" text type="primary" @click="fileInput?.click()">
                <el-icon><FolderOpened /></el-icon>选择 .md / .txt 文件
              </el-button>
            </div>
          </template>
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="12"
            placeholder="粘贴 Markdown 正文，或点击右上角选择文件自动填充"
          />
        </el-form-item>
      </el-form>
      <input ref="fileInput" type="file" accept=".md,.markdown,.txt" style="display: none" @change="onFile" />
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button class="btn-grad" :loading="saving" @click="doImport">导 入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { learnApi } from '@/api'
import { useUserStore } from '@/store/user'

const router = useRouter()
const user = useUserStore()

const stages = ref([])
const activeCode = ref('basic')
const progressMap = ref({})

const current = computed(() => stages.value.find((s) => s.code === activeCode.value) || stages.value[0])
const isAdmin = computed(() => user.info?.roleId === 1)

async function load() {
  const [stageRes, progRes] = await Promise.all([
    learnApi.stageList(),
    learnApi.progressList(user.userId)
  ])
  stages.value = stageRes.data || []
  const map = {}
  ;(progRes.data || []).forEach((p) => {
    map[p.lessonId] = p.status
  })
  progressMap.value = map
}

onMounted(async () => {
  try {
    await load()
    // 默认定位到第一个尚未完成的阶段
    const firstUnfinished = stages.value.find((s) => stageDone(s) < s.lessons.length)
    activeCode.value = (firstUnfinished || stages.value[0])?.code || 'basic'
  } catch (e) {
    ElMessage.error(e.message || '加载课程失败，请确认后端服务已启动')
  }
})

const stageDone = (s) => (s?.lessons || []).filter((l) => progressMap.value[l.id] === 2).length
const splitTags = (t) => (t ? String(t).split(',').filter(Boolean).slice(0, 3) : [])
const statusClass = (id) => (progressMap.value[id] === 2 ? 'done' : progressMap.value[id] === 1 ? 'doing' : '')

// ===== 管理员：导入自定义文档 =====
const importVisible = ref(false)
const saving = ref(false)
const fileInput = ref(null)
const emptyForm = () => ({ stageId: null, title: '', summary: '', duration: 10, tags: '', content: '' })
const form = ref(emptyForm())

function openImport() {
  form.value = { ...emptyForm(), stageId: current.value?.id ?? stages.value[0]?.id ?? null }
  importVisible.value = true
}

// 选择本地 .md/.txt 文件，读出文本填入正文；标题为空时自动取文件名
function onFile(e) {
  const f = e.target.files?.[0]
  e.target.value = ''
  if (!f) return
  if (f.size > 512 * 1024) return ElMessage.warning('文件过大，请控制在 500KB 以内')
  const reader = new FileReader()
  reader.onload = () => {
    form.value.content = String(reader.result || '')
    if (!form.value.title.trim()) form.value.title = f.name.replace(/\.(md|markdown|txt)$/i, '')
    ElMessage.success('已读取文件内容')
  }
  reader.readAsText(f, 'utf-8')
}

async function doImport() {
  if (!form.value.stageId) return ElMessage.warning('请选择所属阶段')
  if (!form.value.title.trim()) return ElMessage.warning('请填写课程标题')
  if (!form.value.content.trim()) return ElMessage.warning('正文不能为空')
  saving.value = true
  try {
    await learnApi.saveLesson(
      { ...form.value, title: form.value.title.trim(), summary: form.value.summary.trim(), tags: form.value.tags.trim() },
      user.userId
    )
    ElMessage.success('导入成功')
    importVisible.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message || '导入失败')
  } finally {
    saving.value = false
  }
}

// 管理员：删除课程
async function onDelete(l) {
  try {
    await ElMessageBox.confirm(`确定删除课程「${l.title}」吗？相关学习进度会一并清除。`, '删除课程', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await learnApi.deleteLesson(l.id, user.userId)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    ElMessage.error(e.message || '删除失败')
  }
}
</script>

<style scoped>
.learn {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 阶段卡片 */
.stages {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.stage-card {
  position: relative;
  padding: 16px;
  cursor: pointer;
  overflow: hidden;
}
.stage-card.active {
  border-color: var(--stage-color);
  box-shadow: 0 0 0 1px var(--stage-color), 0 18px 40px rgba(0, 0, 0, 0.45);
}
.stage-card::after {
  content: '';
  position: absolute;
  inset: 0 0 auto 0;
  height: 3px;
  background: var(--stage-color);
  opacity: 0.5;
}
.stage-top {
  display: flex;
  align-items: center;
  gap: 10px;
}
.stage-icon {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  color: #fff;
  background: color-mix(in srgb, var(--stage-color) 75%, #000 25%);
  box-shadow: 0 8px 20px color-mix(in srgb, var(--stage-color) 40%, transparent);
}
.stage-name {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}
.stage-name strong {
  font-size: 15px;
}
.stage-name small {
  font-size: 11.5px;
  color: var(--text-3);
}
.stage-desc {
  margin: 12px 0;
  font-size: 12.5px;
  line-height: 1.75;
  color: var(--text-2);
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 88px;
}
.stage-bottom {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.pill.done {
  color: var(--green);
  border-color: rgba(52, 211, 153, 0.35);
}
.stage-bar {
  margin-top: 12px;
  height: 5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.07);
  overflow: hidden;
}
.stage-bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  transition: width 0.5s ease;
}

/* 课程列表 */
.lessons-card {
  padding: 16px 18px 8px;
}
.lesson-list {
  display: flex;
  flex-direction: column;
}
.lesson-row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 14px 6px;
  border-bottom: 1px solid var(--border);
  cursor: pointer;
  transition: background 0.2s ease, transform 0.2s ease;
}
.lesson-row:last-child {
  border-bottom: none;
}
.lesson-row:hover {
  background: rgba(255, 255, 255, 0.035);
  transform: translateX(3px);
}
.idx {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: 11px;
  font-size: 14px;
  font-weight: 700;
  color: var(--text-3);
  border: 1px solid var(--border);
  background: rgba(255, 255, 255, 0.04);
}
.idx.doing {
  color: #fbbf24;
  border-color: rgba(251, 191, 36, 0.4);
}
.idx.done {
  color: #34d399;
  border-color: rgba(52, 211, 153, 0.4);
  background: rgba(52, 211, 153, 0.08);
}
.lesson-main {
  flex: 1;
  min-width: 0;
}
.lesson-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14.5px;
  font-weight: 600;
}
.ok-icon {
  color: var(--green);
  font-size: 15px;
}
.pill.learning {
  color: #fbbf24;
  border-color: rgba(251, 191, 36, 0.35);
}
.lesson-summary {
  margin: 6px 0 8px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-3);
}
.lesson-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.pill.time {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.arrow {
  align-self: center;
  color: var(--text-3);
}

/* 管理员操作 */
.head-right {
  display: flex;
  align-items: center;
  gap: 10px;
}
.row-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  align-self: center;
}
.del-icon {
  color: var(--text-3);
  font-size: 15px;
  transition: color 0.2s ease;
}
.del-icon:hover {
  color: var(--rose);
}

/* 导入弹窗 */
.form-row {
  display: flex;
  gap: 12px;
}
.content-label {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

@media (max-width: 1180px) {
  .stages {
    grid-template-columns: repeat(2, 1fr);
  }
}
@media (max-width: 720px) {
  .stages {
    grid-template-columns: 1fr;
  }
  .stage-desc {
    min-height: 0;
    -webkit-line-clamp: 3;
  }
}
</style>