<template>
  <div class="auth-page">
    <button class="icon-btn theme-float" title="切换主题" @click="onToggleTheme">
      <el-icon :size="16"><Sunny v-if="isLight" /><Moon v-else /></el-icon>
    </button>
    <!-- 左侧：品牌区 + Storyset 插画 -->
    <div class="auth-visual">
      <div class="visual-inner">
        <div class="brand">
          <el-icon :size="22"><MagicStick /></el-icon>
          <span>PromptLab · 提示词学习平台</span>
        </div>
        <h1 class="slogan">从会提问开始<br />把 AI 用出专业水准</h1>
        <ul class="features">
          <li><el-icon><CircleCheck /></el-icon>四阶段课程：基础 → 进阶 → 高级 → 精通</li>
          <li><el-icon><CircleCheck /></el-icon>提示词体检：8 个维度评分 + 逐条改进建议</li>
          <li><el-icon><CircleCheck /></el-icon>一键生成专业版提示词，可接入自己的大模型</li>
        </ul>
        <div class="illus-stage">
          <img :src="illus" alt="AI 提示词插画" draggable="false" />
        </div>
        <div class="credit">Illustration by Storyset (Freepik)</div>
      </div>
      <span class="bubble b1"></span>
      <span class="bubble b2"></span>
      <span class="bubble b3"></span>
    </div>

    <!-- 右侧：登录表单 -->
    <div class="auth-panel">
      <div class="form-wrap">
        <h2 class="form-title">欢迎回来</h2>
        <p class="form-sub">登录后继续你的提示词进阶之路</p>

        <el-form @keyup.enter="doLogin">
          <el-form-item>
            <el-input v-model="no" placeholder="账号" size="large" :prefix-icon="User" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="pass" type="password" placeholder="密码" size="large" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item>
            <el-checkbox v-model="remember">记住密码</el-checkbox>
          </el-form-item>
          <el-form-item>
            <el-button class="btn-grad login-btn" size="large" :loading="loading" @click="doLogin">登 录</el-button>
          </el-form-item>
        </el-form>

        <!-- 快速切换账号：点击直接以该账号登录 -->
        <div v-if="savedAccounts.length" class="switch-box">
          <div class="switch-title"><el-icon><Switch /></el-icon>快速切换账号</div>
          <div class="switch-list">
            <div v-for="acc in savedAccounts" :key="acc.no" class="switch-item" @click="quickLogin(acc)">
              <el-avatar :size="28" class="switch-avatar">{{ (acc.name || acc.no).slice(0, 1) }}</el-avatar>
              <span class="switch-name">{{ acc.name || acc.no }}</span>
              <span class="switch-no">{{ acc.no }}</span>
              <el-icon class="switch-del" @click.stop="removeSaved(acc.no)"><CircleClose /></el-icon>
            </div>
          </div>
        </div>

        <div class="links">
          <span>还没有账号？</span>
          <el-link type="primary" underline="never" @click="router.push('/register')">注册学员账号</el-link>
        </div>
        <div class="tip">演示账号：demo / 123456</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Switch, CircleClose } from '@element-plus/icons-vue'
import { authApi } from '@/api'
import { listAccounts, saveAccount, removeAccount } from '@/utils/accounts'
import { useUserStore } from '@/store/user'
import { getTheme, toggleTheme } from '@/utils/theme'
import illus from '@/assets/artificial-intelligence-amico.svg'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// 主题切换
const isLight = ref(getTheme() === 'light')
function onToggleTheme() {
  const next = toggleTheme()
  isLight.value = next === 'light'
  ElMessage.success(next === 'light' ? '已切换亮色主题' : '已切换暗色主题')
}

const no = ref('')
const pass = ref('')
const remember = ref(true)
const loading = ref(false)
const savedAccounts = ref([])

onMounted(() => {
  savedAccounts.value = listAccounts()
  // 注册成功回跳时预填账号
  if (route.query.no) no.value = String(route.query.no)
})

async function doLogin() {
  if (!no.value || !pass.value) return ElMessage.warning('请输入账号和密码')
  loading.value = true
  try {
    const res = await authApi.login({ no: no.value.trim(), password: pass.value })
    userStore.setLogin(res.data)
    if (remember.value) {
      saveAccount({ no: no.value.trim(), password: pass.value, name: res.data.name, roleId: res.data.roleId })
    }
    ElMessage.success(`欢迎回来，${res.data.name || res.data.no}`)
    router.push('/home')
  } catch (e) {
    ElMessage.error(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}

// 快速切换：填充并直接登录
const quickLogin = (acc) => {
  no.value = acc.no
  pass.value = acc.password
  doLogin()
}

const removeSaved = (accountNo) => {
  removeAccount(accountNo)
  savedAccounts.value = listAccounts()
}
</script>

<style scoped>
.auth-page {
  height: 100%;
  display: flex;
}

/* ===== 左侧品牌/插画区：深蓝紫渐变科技感 ===== */
.auth-visual {
  position: relative;
  width: 53%;
  min-width: 470px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(155deg, #16224b 0%, #0b1226 52%, #1c1140 100%);
  border-right: 1px solid var(--border);
}
.visual-inner {
  position: relative;
  z-index: 1;
  width: min(440px, 84%);
  padding: 44px 0;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 1px;
  color: #8fd8ff;
}
.slogan {
  margin: 20px 0 14px;
  font-size: 30px;
  line-height: 1.45;
  font-weight: 700;
  letter-spacing: 1.5px;
  background: linear-gradient(120deg, #ffffff 10%, #8fd8ff 60%, #b8a4ff 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.features {
  list-style: none;
  margin: 0 0 24px;
  padding: 0;
  font-size: 13.5px;
  color: rgba(220, 232, 255, 0.78);
}
.features li {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.features .el-icon {
  color: #22d3ee;
}
/* 插画放在浅色圆角舞台上：与插画自带浅灰地面无缝衔接 */
.illus-stage {
  background: #f7f9ff;
  border-radius: 22px;
  padding: 12px 20px 4px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  box-shadow: 0 26px 50px rgba(0, 0, 0, 0.5), 0 0 0 6px rgba(109, 124, 255, 0.08);
}
.illus-stage img {
  display: block;
  width: 100%;
  max-width: 360px;
  margin: 0 auto;
  pointer-events: none;
  user-select: none;
  -webkit-user-drag: none;
}
.credit {
  margin-top: 13px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.36);
  text-align: center;
}
.bubble {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
}
.b1 {
  width: 280px;
  height: 280px;
  left: -100px;
  top: -100px;
  background: radial-gradient(circle, rgba(109, 124, 255, 0.5), transparent 68%);
}
.b2 {
  width: 220px;
  height: 220px;
  right: -60px;
  bottom: 70px;
  background: radial-gradient(circle, rgba(34, 211, 238, 0.35), transparent 68%);
}
.b3 {
  width: 120px;
  height: 120px;
  right: 110px;
  top: 60px;
  background: radial-gradient(circle, rgba(167, 139, 250, 0.4), transparent 70%);
}

/* ===== 右侧表单区 ===== */
.auth-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(7, 11, 24, 0.55);
  backdrop-filter: blur(6px);
}
.form-wrap {
  width: 340px;
}
.form-title {
  font-size: 24px;
}
.form-sub {
  margin: 8px 0 18px;
  color: var(--text-3);
  font-size: 13px;
}
.login-btn {
  width: 100%;
  letter-spacing: 6px;
  font-weight: 600;
}
.links {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 4px;
  margin-top: 16px;
  font-size: 13px;
  color: var(--text-3);
}
.tip {
  margin-top: 8px;
  text-align: center;
  font-size: 12px;
  color: var(--text-3);
}

/* ===== 快速切换账号 ===== */
.switch-box {
  margin-top: 6px;
  padding: 12px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid var(--border);
}
.switch-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--text-2);
  margin-bottom: 8px;
}
.switch-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.switch-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 8px;
  border-radius: 9px;
  cursor: pointer;
  transition: background 0.2s ease;
}
.switch-item:hover {
  background: rgba(109, 124, 255, 0.16);
}
.switch-avatar {
  flex-shrink: 0;
  background: var(--grad);
  color: #fff;
  font-size: 13px;
}
.switch-name {
  font-size: 13px;
  max-width: 96px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.switch-no {
  flex: 1;
  font-size: 12px;
  color: var(--text-3);
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.switch-del {
  color: var(--text-3);
  font-size: 14px;
}
.switch-del:hover {
  color: var(--rose);
}

@media (max-width: 900px) {
  .auth-visual {
    display: none;
  }
}
</style>