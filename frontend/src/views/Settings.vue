<template>
  <div class="settings">
    <!-- AI 接口配置 -->
    <section class="panel config-card">
      <div class="section-head">
        <div class="section-title">AI 接口配置</div>
        <span class="section-sub">用于「AI 深度优化」，密钥仅保存在你自己的数据库中</span>
      </div>

      <el-form label-width="96px" style="max-width: 620px">
        <el-form-item label="Base URL">
          <el-input v-model="form.baseUrl" placeholder="例如：https://api.deepseek.com/v1" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input v-model="form.apiKey" type="password" show-password placeholder="sk-..." />
        </el-form-item>
        <el-form-item label="模型名称">
          <el-input v-model="form.model" placeholder="例如：deepseek-chat / gpt-4o-mini / qwen-plus" />
        </el-form-item>
        <el-form-item>
          <el-button class="btn-grad" :loading="saving" @click="save">
            <el-icon><Finished /></el-icon>保存配置
          </el-button>
          <span class="state" :class="{ ok: hasKey }">
            <el-icon><component :is="hasKey ? 'CircleCheckFilled' : 'WarningFilled'" /></el-icon>
            {{ hasKey ? '已配置，AI 深度优化可用' : '未配置，AI 深度优化不可用（本地诊断不受影响）' }}
          </span>
        </el-form-item>
      </el-form>

      <div class="provider">
        <div class="provider-title"><el-icon><InfoFilled /></el-icon>常见服务商填法（Base URL 一律填到 /v1 这一层）</div>
        <div class="provider-list">
          <span v-for="p in providers" :key="p.name" class="pill" @click="form.baseUrl = p.url">
            {{ p.name }}：{{ p.url }}
          </span>
        </div>
      </div>
    </section>

    <!-- 账号 -->
    <section class="panel account-card">
      <div class="section-head">
        <div class="section-title">账号</div>
      </div>
      <div class="account-row">
        <el-avatar :size="52" class="avatar">{{ user.name.slice(0, 1) }}</el-avatar>
        <div class="account-meta">
          <strong>{{ user.name }}</strong>
          <small>账号：{{ user.info?.no }} · {{ user.info?.roleId === 1 ? '管理员' : '学员' }}</small>
        </div>
        <div class="account-actions">
          <el-button @click="switchAccount"><el-icon><Switch /></el-icon>切换账号</el-button>
          <el-button type="danger" plain @click="logout"><el-icon><SwitchButton /></el-icon>退出登录</el-button>
        </div>
      </div>
    </section>

    <!-- 关于 -->
    <section class="panel about-card">
      <div class="section-head">
        <div class="section-title">关于 PromptLab</div>
      </div>
      <p class="about-text">
        提示词学习平台：四阶段课程体系（基础 / 进阶 / 高级 / 精通）+ 本地规则引擎体检 + 结构化改写 + 大模型深度优化 + 场景模板库。
        本地诊断完全离线运行，AI 能力由你自己提供接口，平台不保存也不转发你的密钥到其他服务。
      </p>
      <div class="about-tags">
        <span class="pill">Vue 3 + Vite</span>
        <span class="pill">Element Plus</span>
        <span class="pill">Pinia</span>
        <span class="pill">Spring Boot 3</span>
        <span class="pill">MyBatis-Plus</span>
        <span class="pill">MySQL</span>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { aiApi } from '@/api'
import { useUserStore } from '@/store/user'

const router = useRouter()
const user = useUserStore()

const form = reactive({ baseUrl: '', apiKey: '', model: '' })
const hasKey = ref(false)
const saving = ref(false)

const providers = [
  { name: 'DeepSeek', url: 'https://api.deepseek.com/v1' },
  { name: 'OpenAI', url: 'https://api.openai.com/v1' },
  { name: '通义千问', url: 'https://dashscope.aliyuncs.com/compatible-mode/v1' },
  { name: 'Kimi', url: 'https://api.moonshot.cn/v1' }
]

onMounted(async () => {
  try {
    const res = await aiApi.getConfig(user.userId)
    form.baseUrl = res.data.baseUrl || ''
    form.apiKey = res.data.apiKey || ''
    form.model = res.data.model || ''
    hasKey.value = !!res.data.hasKey
  } catch (e) {
    ElMessage.error(e.message || '配置读取失败')
  }
})

async function save() {
  saving.value = true
  try {
    await aiApi.saveConfig({ userId: user.userId, baseUrl: form.baseUrl, apiKey: form.apiKey, model: form.model })
    ElMessage.success('配置已保存')
    const res = await aiApi.getConfig(user.userId)
    form.apiKey = res.data.apiKey || ''
    hasKey.value = !!res.data.hasKey
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function switchAccount() {
  user.logout()
  router.push('/login')
}

function logout() {
  ElMessageBox.confirm('确定要退出登录吗？', '退出登录', {
    confirmButtonText: '退出',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(() => {
      user.logout()
      ElMessage.success('已退出登录')
      router.push('/login')
    })
    .catch(() => {})
}
</script>

<style scoped>
.settings {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 900px;
}
.config-card,
.account-card,
.about-card {
  padding: 18px 20px 20px;
}
.state {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-left: 14px;
  font-size: 12.5px;
  color: #fbbf24;
}
.state.ok {
  color: #34d399;
}
.provider {
  margin-top: 6px;
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px dashed var(--border);
  background: rgba(255, 255, 255, 0.025);
}
.provider-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--text-2);
  margin-bottom: 10px;
}
.provider-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.provider-list .pill {
  cursor: pointer;
}
.provider-list .pill:hover {
  color: #fff;
  border-color: rgba(109, 124, 255, 0.6);
  background: rgba(109, 124, 255, 0.18);
}
.account-row {
  display: flex;
  align-items: center;
  gap: 16px;
}
.avatar {
  background: var(--grad-violet);
  color: #fff;
  font-size: 20px;
}
.account-meta {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.account-meta strong {
  font-size: 16px;
}
.account-meta small {
  font-size: 12.5px;
  color: var(--text-3);
}
.account-actions {
  display: flex;
  gap: 10px;
}
.about-text {
  margin: 0 0 14px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--text-2);
}
.about-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

@media (max-width: 720px) {
  .account-row {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>