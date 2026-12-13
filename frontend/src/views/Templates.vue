<template>
  <div class="templates">
    <!-- 筛选条 -->
    <div class="panel filter-bar">
      <div class="cats">
        <span
          v-for="c in categories"
          :key="c"
          class="cat"
          :class="{ active: c === category }"
          @click="category = c"
        >{{ c }}</span>
      </div>
      <div class="filter-right">
        <el-input v-model="keyword" placeholder="搜索模板 / 标签" clearable style="width: 210px" :prefix-icon="Search" />
        <el-button class="btn-grad" @click="openEditor()"><el-icon><Plus /></el-icon>新建我的模板</el-button>
      </div>
    </div>

    <!-- 模板卡片 -->
    <div v-if="filtered.length" class="grid">
      <div v-for="t in filtered" :key="t.id" class="panel panel-hover tpl-card">
        <div class="tpl-head">
          <div class="tpl-title">
            <strong>{{ t.title }}</strong>
            <el-tag size="small" effect="plain">{{ t.category }}</el-tag>
            <el-tag v-if="t.userId !== 0" size="small" type="success" effect="plain">我的</el-tag>
          </div>
          <span class="pill"><el-icon><View /></el-icon>{{ t.useCount || 0 }}</span>
        </div>
        <p class="scene">{{ t.scene }}</p>
        <pre class="code-block preview">{{ t.content }}</pre>
        <p class="tips" v-if="t.tips"><el-icon><InfoFilled /></el-icon>{{ t.tips }}</p>
        <div class="tpl-tags">
          <span v-for="tag in splitTags(t.tags)" :key="tag" class="pill">{{ tag }}</span>
        </div>
        <div class="tpl-actions">
          <el-button size="small" class="btn-grad" @click="useIt(t)"><el-icon><MagicStick /></el-icon>去优化器使用</el-button>
          <el-button size="small" @click="copy(t)"><el-icon><CopyDocument /></el-icon>复制</el-button>
          <el-button v-if="t.userId !== 0" size="small" text type="primary" @click="openEditor(t)">
            <el-icon><EditPen /></el-icon>编辑
          </el-button>
          <el-button v-if="t.userId !== 0" size="small" text type="danger" @click="removeTpl(t)">
            <el-icon><Delete /></el-icon>删除
          </el-button>
        </div>
      </div>
    </div>
    <div v-else class="panel empty-tip">没有找到匹配的模板，换个关键词试试</div>

    <!-- 新建/编辑模板 -->
    <el-dialog v-model="editorVisible" :title="form.id ? '编辑模板' : '新建我的模板'" width="620px">
      <el-form label-width="72px">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="例如：登录页代码生成" maxlength="40" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="c in userCats" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用场景">
          <el-input v-model="form.scene" placeholder="什么情况下用这条模板" maxlength="80" />
        </el-form-item>
        <el-form-item label="模板内容">
          <el-input v-model="form.content" type="textarea" :autosize="{ minRows: 8, maxRows: 16 }" placeholder="用 {{变量}} 表示需要替换的部分" />
        </el-form-item>
        <el-form-item label="使用提示">
          <el-input v-model="form.tips" placeholder="替换哪些变量、如何微调" maxlength="120" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="逗号分隔，例如：代码,Vue,组件" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editorVisible = false">取消</el-button>
        <el-button class="btn-grad" :loading="saving" @click="saveTpl">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { templateApi } from '@/api'
import { copyText } from '@/utils/clipboard'
import { useUserStore } from '@/store/user'

const router = useRouter()
const user = useUserStore()

const categories = ['全部', '代码开发', '写作表达', '数据分析', '学习成长', '前端创意', '我的模板']
const userCats = categories.slice(1)

const list = ref([])
const category = ref('全部')
const keyword = ref('')
const editorVisible = ref(false)
const saving = ref(false)
const form = reactive({ id: null, title: '', category: '代码开发', scene: '', content: '', tips: '', tags: '' })

// 分类与关键词均在前端过滤：数据量小，切换即时生效
const filtered = computed(() =>
  list.value.filter((t) => {
    if (category.value === '我的模板') {
      if (t.userId === 0) return false
    } else if (category.value !== '全部' && t.category !== category.value) {
      return false
    }
    const kw = keyword.value.trim().toLowerCase()
    if (!kw) return true
    return [t.title, t.scene, t.tags, t.content].some((v) => String(v || '').toLowerCase().includes(kw))
  })
)

async function load() {
  try {
    const res = await templateApi.list({ userId: user.userId })
    list.value = res.data || []
  } catch (e) {
    ElMessage.error(e.message || '模板加载失败')
  }
}

onMounted(load)

async function copy(t) {
  const ok = await copyText(t.content)
  if (ok) {
    templateApi.use(t.id).then(load).catch(() => {})
    ElMessage.success('模板内容已复制，替换 {{变量}} 即可使用')
  } else {
    ElMessage.warning('复制失败，请手动选中复制')
  }
}

function useIt(t) {
  sessionStorage.setItem('prompt:template', t.content || '')
  templateApi.use(t.id).catch(() => {})
  router.push('/optimize')
}

function openEditor(t) {
  if (t) {
    Object.assign(form, { id: t.id, title: t.title, category: t.category, scene: t.scene, content: t.content, tips: t.tips, tags: t.tags })
  } else {
    Object.assign(form, { id: null, title: '', category: '代码开发', scene: '', content: '', tips: '', tags: '' })
  }
  editorVisible.value = true
}

async function saveTpl() {
  if (!form.title.trim() || !form.content.trim()) return ElMessage.warning('标题和模板内容不能为空')
  saving.value = true
  try {
    await templateApi.save({ ...form, userId: user.userId })
    ElMessage.success('保存成功')
    editorVisible.value = false
    load()
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeTpl(t) {
  try {
    await ElMessageBox.confirm(`确定删除模板「${t.title}」吗？`, '删除模板', { type: 'warning' })
    await templateApi.remove({ id: t.id, userId: user.userId })
    ElMessage.success('已删除')
    load()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message || '删除失败')
  }
}

const splitTags = (t) => (t ? String(t).split(',').filter(Boolean) : [])
</script>

<style scoped>
.templates {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 12px 16px;
  flex-wrap: wrap;
}
.cats {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.cat {
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 13px;
  color: var(--text-2);
  border: 1px solid var(--border);
  cursor: pointer;
  transition: all 0.2s ease;
}
.cat:hover {
  color: var(--text);
  background: rgba(255, 255, 255, 0.05);
}
.cat.active {
  color: #fff;
  border-color: rgba(109, 124, 255, 0.6);
  background: linear-gradient(120deg, rgba(109, 124, 255, 0.3), rgba(34, 211, 238, 0.16));
}
.filter-right {
  display: flex;
  gap: 10px;
  align-items: center;
}

.grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}
.tpl-card {
  padding: 16px 18px 14px;
  display: flex;
  flex-direction: column;
}
.tpl-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.tpl-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.tpl-title strong {
  font-size: 15px;
}
.scene {
  margin: 10px 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-3);
}
.preview {
  max-height: 168px;
  overflow: auto;
  font-size: 12.5px;
}
.tips {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin: 10px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: #ffd48a;
}
.tips .el-icon {
  margin-top: 3px;
  flex-shrink: 0;
}
.tpl-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  margin: 10px 0;
}
.tpl-actions {
  margin-top: auto;
  padding-top: 8px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  border-top: 1px solid var(--border);
}

@media (max-width: 1080px) {
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>