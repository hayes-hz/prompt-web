<template>
  <div v-if="detail" class="lesson-page">
    <!-- 顶部导航 -->
    <section class="panel nav-card">
      <el-button :disabled="!detail.prevId" @click="go(detail.prevId)">
        <el-icon><ArrowLeft /></el-icon>上一节
      </el-button>
      <el-button text @click="router.push('/learn')"><el-icon><Reading /></el-icon>返回课程列表</el-button>
      <el-button class="btn-grad" :disabled="!detail.nextId" @click="go(detail.nextId)">
        下一节<el-icon><ArrowRight /></el-icon>
      </el-button>
    </section>

    <!-- 课程信息 -->
    <section class="panel head-card">
      <div class="head-left">
        <div class="crumb">
          <el-tag size="small" effect="plain" :style="{ color: detail.stageColor, borderColor: detail.stageColor }">
            {{ detail.stageName }}
          </el-tag>
          <span class="pill"><el-icon><Clock /></el-icon>{{ detail.lesson.duration }} 分钟</span>
          <span class="pill" v-for="t in splitTags(detail.lesson.tags)" :key="t">{{ t }}</span>
        </div>
        <h2 class="title">{{ detail.lesson.title }}</h2>
        <p class="summary">{{ detail.lesson.summary }}</p>
      </div>
      <div class="head-right">
        <el-button
          class="btn-grad"
          :disabled="status === 2"
          :loading="saving"
          @click="markDone"
        >
          <el-icon><Select /></el-icon>{{ status === 2 ? '已完成本节' : '标记为已完成' }}
        </el-button>
      </div>
    </section>

    <div class="body-grid">
      <!-- 正文 -->
      <section class="panel article">
        <div class="md-body" v-html="html"></div>
      </section>

      <!-- 示例与练习 -->
      <aside class="side">
        <section class="panel case-card good">
          <div class="case-head"><el-icon><CircleCheckFilled /></el-icon>优秀示例</div>
          <pre class="code-block">{{ detail.lesson.goodCase }}</pre>
          <el-button class="btn-grad" size="small" @click="copy(detail.lesson.goodCase)">
            <el-icon><CopyDocument /></el-icon>复制示例
          </el-button>
        </section>

        <section class="panel case-card bad">
          <div class="case-head"><el-icon><WarningFilled /></el-icon>反面示例</div>
          <pre class="code-block">{{ detail.lesson.badCase }}</pre>
        </section>

        <section class="panel case-card exercise">
          <div class="case-head"><el-icon><EditPen /></el-icon>课后练习</div>
          <p class="ex-text">{{ detail.lesson.exercise }}</p>
          <el-button size="small" @click="practiceIt">
            <el-icon><MagicStick /></el-icon>拿去优化器练习
          </el-button>
        </section>
      </aside>
    </div>
  </div>
  <div v-else class="empty-tip">课程加载中…</div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { marked } from 'marked'
import { learnApi } from '@/api'
import { copyText } from '@/utils/clipboard'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const detail = ref(null)
const status = ref(0)
const saving = ref(false)

marked.setOptions({ gfm: true, breaks: false })

const html = computed(() => {
  const md = detail.value?.lesson?.content || ''
  return marked.parse(md)
})

async function load(id) {
  try {
    const [res, progRes] = await Promise.all([learnApi.lesson(id), learnApi.progressList(user.userId)])
    detail.value = res.data
    const mine = (progRes.data || []).find((p) => String(p.lessonId) === String(id))
    status.value = mine ? mine.status : 0
    if (status.value === 0) saveProgress(1) // 进入课程即标记为"学习中"
  } catch (e) {
    ElMessage.error(e.message || '课程加载失败')
  }
}

async function saveProgress(s) {
  try {
    await learnApi.saveProgress({ userId: user.userId, lessonId: Number(route.params.id), status: s })
    status.value = s
  } catch {
    /* 静默失败，不打断阅读 */
  }
}

async function markDone() {
  saving.value = true
  await saveProgress(2)
  saving.value = false
  ElMessage.success('已标记完成，继续下一节吧')
}

function go(id) {
  if (id) router.push(`/learn/lesson/${id}`)
}

function practiceIt() {
  sessionStorage.setItem('prompt:practice', detail.value?.lesson?.exercise || '')
  router.push('/optimize')
}

async function copy(text) {
  const ok = await copyText(text)
  if (ok) ElMessage.success('已复制')
  else ElMessage.warning('复制失败，请手动选中复制')
}

const splitTags = (t) => (t ? String(t).split(',').filter(Boolean) : [])

onMounted(() => load(route.params.id))
watch(() => route.params.id, (id) => id && load(id))
</script>

<style scoped>
.lesson-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.head-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding: 18px 20px;
}
.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}
.title {
  font-size: 21px;
  margin-bottom: 8px;
}
.summary {
  margin: 0;
  font-size: 13px;
  color: var(--text-3);
  line-height: 1.7;
}
.head-right {
  flex-shrink: 0;
}

.body-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 16px;
  align-items: start;
}
.article {
  padding: 8px 26px 24px;
}
.side {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.case-card {
  padding: 14px 16px 16px;
}
.case-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 650;
  margin-bottom: 10px;
}
.case-card.good .case-head {
  color: #34d399;
}
.case-card.bad .case-head {
  color: #fb7185;
}
.case-card.exercise .case-head {
  color: #8fd8ff;
}
.case-card .code-block {
  max-height: 260px;
  overflow: auto;
  margin: 0 0 12px;
  font-size: 12.5px;
}
.ex-text {
  margin: 0 0 12px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--text-2);
}
.nav-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 18px;
}

/* Markdown 正文样式 */
.md-body {
  font-size: 14px;
  line-height: 1.95;
  color: var(--text-2);
}
.md-body :deep(h2) {
  margin: 26px 0 12px;
  padding-left: 12px;
  font-size: 17px;
  color: var(--text);
  border-left: 4px solid var(--primary);
  line-height: 1.4;
}
.md-body :deep(h2:first-child) {
  margin-top: 18px;
}
.md-body :deep(h3) {
  margin: 20px 0 10px;
  font-size: 15px;
  color: var(--text);
}
.md-body :deep(p) {
  margin: 10px 0;
}
.md-body :deep(ul),
.md-body :deep(ol) {
  margin: 10px 0;
  padding-left: 22px;
}
.md-body :deep(li) {
  margin: 6px 0;
}
.md-body :deep(strong) {
  color: #cdd9ff;
}
.md-body :deep(code) {
  padding: 2px 6px;
  border-radius: 6px;
  background: rgba(109, 124, 255, 0.16);
  color: #b8c8ff;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 12.5px;
}
.md-body :deep(pre) {
  margin: 14px 0;
  padding: 14px 16px;
  border-radius: 12px;
  border: 1px solid var(--border);
  background: rgba(4, 8, 18, 0.8);
  overflow-x: auto;
}
.md-body :deep(pre code) {
  padding: 0;
  background: transparent;
  color: #cfe0ff;
  font-size: 12.5px;
  line-height: 1.75;
}
.md-body :deep(blockquote) {
  margin: 14px 0;
  padding: 10px 14px;
  border-left: 3px solid var(--cyan);
  border-radius: 0 10px 10px 0;
  background: rgba(34, 211, 238, 0.07);
  color: var(--text-2);
}
.md-body :deep(table) {
  width: 100%;
  margin: 14px 0;
  border-collapse: collapse;
  font-size: 13px;
}
.md-body :deep(th),
.md-body :deep(td) {
  padding: 8px 10px;
  border: 1px solid var(--border);
  text-align: left;
}
.md-body :deep(th) {
  background: rgba(255, 255, 255, 0.05);
  color: var(--text);
}

@media (max-width: 1080px) {
  .body-grid {
    grid-template-columns: 1fr;
  }
  .head-card {
    flex-direction: column;
  }
}
</style>