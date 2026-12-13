<template>
  <div class="optimizer">
    <!-- 顶部：示例与 AI 配置状态 -->
    <div class="toolbar panel">
      <div class="toolbar-left">
        <span class="label"><el-icon><Sunny /></el-icon>试一条示例：</span>
        <el-button v-for="ex in EXAMPLES" :key="ex.name" size="small" text class="ex-btn" @click="useExample(ex)">
          {{ ex.name }}
        </el-button>
      </div>
      <div class="toolbar-right">
        <el-tooltip v-if="!aiReady" content="到「设置」页填写 Base URL 与 API Key 后可用" placement="top">
          <span class="pill warn"><el-icon><Warning /></el-icon>AI 深度优化未配置</span>
        </el-tooltip>
        <span v-else class="pill ok"><el-icon><CircleCheck /></el-icon>AI 已就绪</span>
        <el-button text size="small" @click="rawPrompt = ''"><el-icon><Delete /></el-icon>清空</el-button>
      </div>
    </div>

    <div class="main-grid">
      <!-- 左：输入区 -->
      <section class="panel input-card">
        <div class="section-head">
          <div class="section-title">我的提示词</div>
          <span class="section-sub">{{ rawPrompt.length }} 字 · Ctrl + Enter 立即诊断</span>
        </div>
        <el-input
          v-model="rawPrompt"
          type="textarea"
          :autosize="{ minRows: 11, maxRows: 20 }"
          resize="none"
          placeholder="把你想问 AI 的原始需求粘贴进来，例如：帮我写个登录页面"
          @keydown.ctrl.enter="runDiagnose"
        />
        <div class="actions">
          <el-button class="btn-grad" size="large" @click="runDiagnose">
            <el-icon><MagicStick /></el-icon>开始诊断
          </el-button>
          <el-button size="large" :disabled="!rawPrompt.trim()" @click="makePro">
            <el-icon><Document /></el-icon>生成专业版
          </el-button>
          <el-button size="large" :disabled="!rawPrompt.trim()" :loading="aiLoading" @click="runAi">
            <el-icon><Cpu /></el-icon>AI 深度优化
          </el-button>
        </div>
        <p class="hint">
          本地诊断完全离线运行，不上传任何内容；AI 深度优化会把提示词发送到<strong>你自己配置的</strong>模型接口。
        </p>
      </section>

      <!-- 右：诊断结果 -->
      <section class="panel score-card">
        <div class="section-head">
          <div class="section-title">体检报告</div>
          <span class="section-sub">8 个维度 · 满分 100</span>
        </div>

        <div v-if="!result" class="empty-tip">输入提示词后点击「开始诊断」，这里会显示评分与改进建议</div>
        <template v-else>
          <div class="score-head">
            <div class="ring-wrap">
              <svg viewBox="0 0 120 120" class="ring">
                <circle cx="60" cy="60" r="52" class="ring-bg" />
                <circle
                  cx="60" cy="60" r="52" class="ring-val"
                  :stroke="result.level.color"
                  :stroke-dasharray="CIRC"
                  :stroke-dashoffset="CIRC * (1 - result.score / 100)"
                />
              </svg>
              <div class="ring-text">
                <strong :style="{ color: result.level.color }">{{ result.score }}</strong>
                <small>{{ result.level.label }}</small>
              </div>
            </div>
            <p class="summary">{{ result.summary }}</p>
          </div>

          <div class="dims">
            <div v-for="it in result.items" :key="it.key" class="dim">
              <div class="dim-top">
                <span>{{ it.name }}</span>
                <span :class="{ weak: !it.ok }">{{ it.score }} / {{ it.max }}</span>
              </div>
              <el-progress
                :percentage="Math.round((it.score / it.max) * 100)"
                :show-text="false"
                :stroke-width="7"
                :color="it.ok ? '#22d3ee' : '#fb7185'"
              />
            </div>
          </div>
        </template>
      </section>
    </div>

    <!-- 建议与结果 -->
    <div v-if="result" class="bottom-grid">
      <section class="panel advice-card">
        <div class="section-head">
          <div class="section-title">改进建议</div>
          <span class="section-sub">{{ result.suggestions.length }} 条待优化</span>
        </div>
        <div v-if="!result.suggestions.length" class="empty-tip">结构已经很完整，保持这个水平就可以啦</div>
        <div v-else class="advice-list">
          <div v-for="s in result.suggestions" :key="s.key" class="advice">
            <div class="advice-head">
              <span class="advice-title">{{ s.title }}</span>
              <el-button size="small" text type="primary" @click="applyAdvice(s)">
                <el-icon><Plus /></el-icon>应用片段
              </el-button>
            </div>
            <p class="advice-desc">{{ s.desc }}</p>
            <pre class="code-block snippet">{{ s.snippet }}</pre>
          </div>
        </div>
      </section>

      <section class="panel result-card">
        <div class="section-head">
          <div class="section-title">优化结果</div>
          <el-radio-group v-model="tab" size="small">
            <el-radio-button value="pro">本地专业版</el-radio-button>
            <el-radio-button value="ai">AI 深度优化</el-radio-button>
          </el-radio-group>
        </div>

        <template v-if="tab === 'pro'">
          <div v-if="!proText" class="empty-tip">点击「生成专业版」，用结构化模板把原提示词升级为可复用版本</div>
          <template v-else>
            <el-input v-model="proText" type="textarea" :autosize="{ minRows: 12, maxRows: 22 }" resize="none" />
            <ul class="notes">
              <li v-for="(n, i) in proNotes" :key="i"><el-icon><CircleCheck /></el-icon>{{ n }}</li>
            </ul>
            <div class="actions">
              <el-button class="btn-grad" @click="copy(proText, '专业版提示词已复制')"><el-icon><CopyDocument /></el-icon>复制</el-button>
              <el-button :loading="saving" @click="saveRecord('local')"><el-icon><Finished /></el-icon>保存记录</el-button>
              <el-button @click="saveAsTemplate"><el-icon><Collection /></el-icon>存为模板</el-button>
            </div>
          </template>
        </template>

        <template v-else>
          <div v-if="!aiText" class="empty-tip">
            {{ aiReady ? '点击「AI 深度优化」，由你自己配置的大模型完成改写' : '尚未配置 AI 接口，请先到「设置」页填写' }}
          </div>
          <template v-else>
            <el-input v-model="aiText" type="textarea" :autosize="{ minRows: 12, maxRows: 22 }" resize="none" />
            <div class="actions">
              <el-button class="btn-grad" @click="copy(aiText, 'AI 优化结果已复制')"><el-icon><CopyDocument /></el-icon>复制</el-button>
              <el-button :loading="saving" @click="saveRecord('ai')"><el-icon><Finished /></el-icon>保存记录</el-button>
              <el-button @click="router.push('/settings')"><el-icon><Setting /></el-icon>AI 设置</el-button>
            </div>
          </template>
        </template>
      </section>
    </div>

    <!-- 最近记录 -->
    <section v-if="records.length" class="panel history-card">
      <div class="section-head">
        <div class="section-title">最近优化记录</div>
        <el-link type="primary" underline="never" @click="router.push('/mine')">查看全部</el-link>
      </div>
      <el-table :data="records" style="width: 100%" size="small">
        <el-table-column prop="createTime" label="时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="原始提示词" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.rawPrompt }}</template>
        </el-table-column>
        <el-table-column label="得分" width="90">
          <template #default="{ row }">
            <span :style="{ color: scoreLevel(row.score).color }">{{ row.score }}</span>
          </template>
        </el-table-column>
        <el-table-column label="方式" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.mode === 'ai' ? 'success' : 'info'" effect="plain">
              {{ row.mode === 'ai' ? 'AI' : '本地' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="loadRecord(row)">载入</el-button>
            <el-button size="small" text type="danger" @click="removeRecord(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { aiApi, optimizeApi, templateApi } from '@/api'
import { useUserStore } from '@/store/user'
import { copyText } from '@/utils/clipboard'
import { analyze, buildPro, diagnoseText, applySnippet, scoreLevel } from '@/utils/promptEngine'

const router = useRouter()
const user = useUserStore()

const CIRC = 2 * Math.PI * 52
const EXAMPLES = [
  { name: '口语化需求', text: '帮我写个登录页面' },
  {
    name: '带一点要求',
    text: '用 Vue3 写一个登录页面，要有表单校验和记住密码，风格简洁'
  },
  {
    name: '结构化写法',
    text: `你是一位资深前端工程师。请用 Vue3 + Element Plus 实现一个登录页面。
背景：这是给学校教务系统做的新版登录页，使用者是学生和老师，需要适配手机。
要求：包含账号密码输入、表单校验、记住密码、加载状态；
输出为完整单文件组件代码，并附 3 条关键实现说明；
不要引入除 Element Plus 之外的依赖；如需求有歧义请先列出问题再实现。`
  }
]

const rawPrompt = ref('')
const result = ref(null)
const tab = ref('pro')
const proText = ref('')
const proNotes = ref([])
const aiText = ref('')
const aiLoading = ref(false)
const saving = ref(false)
const aiReady = ref(false)
const records = ref([])

const dimensionsJson = computed(() => {
  if (!result.value) return '{}'
  return JSON.stringify(result.value.items.reduce((acc, it) => ({ ...acc, [it.key]: it.score }), {}))
})

// 输入即诊断（防抖），保持实时反馈
let timer = null
watch(rawPrompt, (v) => {
  clearTimeout(timer)
  timer = setTimeout(() => {
    if (v.trim()) runDiagnose(true)
  }, 400)
})

onMounted(async () => {
  // 从模板库 / 课程练习跳转过来时，自动带入内容
  const practice = sessionStorage.getItem('prompt:practice')
  const fromTemplate = sessionStorage.getItem('prompt:template')
  const incoming = practice || fromTemplate
  if (incoming && !rawPrompt.value.trim()) {
    rawPrompt.value = incoming
    runDiagnose(true)
    ElMessage.info(practice ? '已载入课后练习，改写后再体检一次' : '已载入模板，记得替换 {{变量}} 再使用')
  }
  sessionStorage.removeItem('prompt:practice')
  sessionStorage.removeItem('prompt:template')

  try {
    const res = await aiApi.getConfig(user.userId)
    aiReady.value = !!res.data.hasKey
  } catch {
    aiReady.value = false
  }
  loadRecords()
})

function runDiagnose(silent = false) {
  if (!rawPrompt.value.trim()) {
    if (!silent) ElMessage.warning('请先输入提示词')
    return
  }
  result.value = analyze(rawPrompt.value)
  if (!silent) ElMessage.success('诊断完成')
}

function makePro() {
  if (!rawPrompt.value.trim()) return ElMessage.warning('请先输入提示词')
  const { text, notes } = buildPro(rawPrompt.value)
  proText.value = text
  proNotes.value = notes
  result.value = analyze(rawPrompt.value)
  tab.value = 'pro'
  ElMessage.success('已生成专业版提示词')
}

async function runAi() {
  if (!rawPrompt.value.trim()) return ElMessage.warning('请先输入提示词')
  if (!aiReady.value) {
    ElMessageBox.confirm('尚未配置 AI 接口，是否现在去设置？', 'AI 深度优化', {
      confirmButtonText: '去设置',
      cancelButtonText: '取消'
    })
      .then(() => router.push('/settings'))
      .catch(() => {})
    return
  }
  result.value = analyze(rawPrompt.value)
  aiLoading.value = true
  try {
    const res = await aiApi.optimize({
      userId: user.userId,
      prompt: rawPrompt.value,
      diagnose: diagnoseText(result.value)
    })
    aiText.value = res.data
    tab.value = 'ai'
    // 用 AI 结果重新体检一次，直观看到分数变化
    result.value = analyze(res.data)
    ElMessage.success('AI 优化完成')
  } catch (e) {
    ElMessage.error(e.message || 'AI 优化失败')
  } finally {
    aiLoading.value = false
  }
}

function applyAdvice(s) {
  rawPrompt.value = applySnippet(rawPrompt.value, s.snippet)
  runDiagnose(true)
  ElMessage.success('片段已追加到提示词末尾，可继续修改')
}

async function saveRecord(mode) {
  const text = mode === 'ai' ? aiText.value : proText.value
  if (!text) return ElMessage.warning('暂无可保存的优化结果')
  saving.value = true
  try {
    await optimizeApi.save({
      userId: user.userId,
      rawPrompt: rawPrompt.value,
      optimizedPrompt: text,
      score: result.value?.score || 0,
      dimensions: dimensionsJson.value,
      mode
    })
    ElMessage.success('已保存到「我的学习」')
    loadRecords()
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function saveAsTemplate() {
  if (!proText.value) return ElMessage.warning('请先生成专业版提示词')
  try {
    const { value } = await ElMessageBox.prompt('给这条模板起个名字', '存为我的模板', {
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：登录页代码生成'
    })
    if (!value || !value.trim()) return ElMessage.warning('标题不能为空')
    await templateApi.save({
      userId: user.userId,
      title: value.trim(),
      category: '我的模板',
      scene: rawPrompt.value.slice(0, 60),
      content: proText.value,
      tips: '由提示词优化器生成，替换 {{占位符}} 后即可使用'
    })
    ElMessage.success('已保存到模板库')
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '保存失败')
  }
}

async function loadRecords() {
  try {
    const res = await optimizeApi.list(user.userId)
    records.value = (res.data || []).slice(0, 5)
  } catch {
    records.value = []
  }
}

function loadRecord(row) {
  rawPrompt.value = row.rawPrompt || ''
  result.value = analyze(row.rawPrompt || '')
  if (row.mode === 'ai') {
    aiText.value = row.optimizedPrompt || ''
    tab.value = 'ai'
  } else {
    proText.value = row.optimizedPrompt || ''
    tab.value = 'pro'
  }
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function removeRecord(row) {
  try {
    await optimizeApi.remove({ id: row.id, userId: user.userId })
    ElMessage.success('已删除')
    loadRecords()
  } catch (e) {
    ElMessage.error(e.message || '删除失败')
  }
}

async function copy(text, tip) {
  const ok = await copyText(text)
  if (ok) ElMessage.success(tip)
  else ElMessage.warning('复制失败，请手动选中复制')
}

function useExample(ex) {
  rawPrompt.value = ex.text
  runDiagnose(true)
}

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(5, 16) : '')
</script>

<style scoped>
.optimizer {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 顶部工具条 */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 16px;
  flex-wrap: wrap;
}
.toolbar-left {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}
.label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--text-2);
}
.ex-btn {
  color: #9db4ff;
}
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}
.pill.warn {
  color: #fbbf24;
  border-color: rgba(251, 191, 36, 0.35);
  background: rgba(251, 191, 36, 0.08);
}
.pill.ok {
  color: #34d399;
  border-color: rgba(52, 211, 153, 0.35);
  background: rgba(52, 211, 153, 0.08);
}

/* 主网格 */
.main-grid {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 16px;
  align-items: start;
}
.input-card,
.score-card,
.advice-card,
.result-card,
.history-card {
  padding: 16px 18px 18px;
}
.actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
  flex-wrap: wrap;
}
.hint {
  margin: 12px 0 0;
  font-size: 12px;
  color: var(--text-3);
  line-height: 1.7;
}
.hint strong {
  color: var(--text-2);
}

/* 得分环 */
.score-head {
  display: flex;
  align-items: center;
  gap: 18px;
}
.ring-wrap {
  position: relative;
  width: 118px;
  height: 118px;
  flex-shrink: 0;
}
.ring {
  width: 100%;
  height: 100%;
  transform: rotate(-90deg);
}
.ring-bg {
  fill: none;
  stroke: rgba(255, 255, 255, 0.08);
  stroke-width: 9;
}
.ring-val {
  fill: none;
  stroke-width: 9;
  stroke-linecap: round;
  transition: stroke-dashoffset 0.6s ease;
}
.ring-text {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  line-height: 1.15;
}
.ring-text strong {
  font-size: 30px;
}
.ring-text small {
  font-size: 11px;
  color: var(--text-3);
}
.summary {
  margin: 0;
  font-size: 13px;
  line-height: 1.8;
  color: var(--text-2);
}

/* 维度条 */
.dims {
  margin-top: 16px;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 18px;
}
.dim-top {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: var(--text-2);
  margin-bottom: 5px;
}
.dim-top .weak {
  color: var(--rose);
}

/* 底部两栏 */
.bottom-grid {
  display: grid;
  grid-template-columns: 1fr 1.15fr;
  gap: 16px;
  align-items: start;
}
.advice-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 560px;
  overflow-y: auto;
  padding-right: 4px;
}
.advice {
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px solid var(--border);
  background: rgba(255, 255, 255, 0.03);
}
.advice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.advice-title {
  font-size: 13.5px;
  font-weight: 600;
  color: #ffd48a;
}
.advice-desc {
  margin: 6px 0 10px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-2);
}
.snippet {
  max-height: 150px;
  overflow: auto;
  font-size: 12px;
}
.notes {
  margin: 12px 0 0;
  padding: 0;
  list-style: none;
  font-size: 12.5px;
  color: var(--text-2);
}
.notes li {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}
.notes .el-icon {
  color: var(--green);
}

@media (max-width: 1080px) {
  .main-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
  .dims {
    grid-template-columns: 1fr;
  }
}
</style>