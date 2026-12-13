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
        <h1 class="slogan">加入以后<br />每天进步一条提示词</h1>
        <ul class="features">
          <li><el-icon><CircleCheck /></el-icon>24 节系统课程，覆盖从入门到工程化</li>
          <li><el-icon><CircleCheck /></el-icon>学习进度云端保存，随时接着学</li>
          <li><el-icon><CircleCheck /></el-icon>12+ 场景模板，改写变量即可复用</li>
        </ul>
        <div class="illus-stage">
          <img :src="illus" alt="在线学习插画" draggable="false" />
        </div>
        <div class="credit">Illustration by Storyset (Freepik)</div>
      </div>
      <span class="bubble b1"></span>
      <span class="bubble b2"></span>
      <span class="bubble b3"></span>
    </div>

    <!-- 右侧：注册表单 -->
    <div class="auth-panel">
      <div class="form-wrap">
        <h2 class="form-title">注册学员账号</h2>
        <p class="form-sub">注册后即可保存学习进度与优化记录</p>

        <el-form @keyup.enter="doRegister">
          <el-form-item>
            <el-input v-model="form.no" placeholder="账号（至少 3 位）" size="large" :prefix-icon="User" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.name" placeholder="昵称（选填）" size="large" :prefix-icon="Avatar" />
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" type="password" placeholder="密码（至少 6 位）" size="large" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.confirm" type="password" placeholder="确认密码" size="large" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item>
            <el-button class="btn-grad reg-btn" size="large" :loading="loading" @click="doRegister">注 册</el-button>
          </el-form-item>
        </el-form>

        <div class="links">
          <span>已有账号？</span>
          <el-link type="primary" underline="never" @click="router.push('/login')">返回登录</el-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Avatar } from '@element-plus/icons-vue'
import { authApi } from '@/api'
import { getTheme, toggleTheme } from '@/utils/theme'
import illus from '@/assets/online-learning-amico.svg'

const router = useRouter()
const loading = ref(false)
const form = reactive({ no: '', name: '', password: '', confirm: '' })

// 主题切换
const isLight = ref(getTheme() === 'light')
function onToggleTheme() {
  const next = toggleTheme()
  isLight.value = next === 'light'
  ElMessage.success(next === 'light' ? '已切换亮色主题' : '已切换暗色主题')
}

async function doRegister() {
  if (!form.no || !form.password) return ElMessage.warning('请填写账号和密码')
  if (form.no.trim().length < 3) return ElMessage.warning('账号至少 3 位')
  if (form.password.length < 6) return ElMessage.warning('密码至少 6 位')
  if (form.password !== form.confirm) return ElMessage.warning('两次输入的密码不一致')
  loading.value = true
  try {
    await authApi.register({ no: form.no.trim(), name: form.name.trim(), password: form.password })
    ElMessage.success('注册成功，请登录')
    // 注册成功后回跳登录页并预填账号
    router.push({ path: '/login', query: { no: form.no.trim() } })
  } catch (e) {
    ElMessage.error(e.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  height: 100%;
  display: flex;
}

/* ===== 左侧品牌/插画区：青绿到深蓝的渐变，与插画主体色呼应 ===== */
.auth-visual {
  position: relative;
  width: 53%;
  min-width: 470px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  color: #fff;
  background: linear-gradient(155deg, #0f2f3f 0%, #0b1226 52%, #251443 100%);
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
  color: #7ff0d6;
}
.slogan {
  margin: 20px 0 14px;
  font-size: 30px;
  line-height: 1.45;
  font-weight: 700;
  letter-spacing: 1.5px;
  background: linear-gradient(120deg, #ffffff 10%, #7ff0d6 60%, #8fd8ff 100%);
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
  color: #34d399;
}
.illus-stage {
  background: #f7f9ff;
  border-radius: 22px;
  padding: 12px 20px 4px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  box-shadow: 0 26px 50px rgba(0, 0, 0, 0.5), 0 0 0 6px rgba(52, 211, 153, 0.08);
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
}
.b1 {
  width: 280px;
  height: 280px;
  left: -100px;
  top: -100px;
  background: radial-gradient(circle, rgba(52, 211, 153, 0.35), transparent 68%);
}
.b2 {
  width: 220px;
  height: 220px;
  right: -60px;
  bottom: 70px;
  background: radial-gradient(circle, rgba(34, 211, 238, 0.3), transparent 68%);
}
.b3 {
  width: 120px;
  height: 120px;
  right: 110px;
  top: 60px;
  background: radial-gradient(circle, rgba(167, 139, 250, 0.35), transparent 70%);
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
.reg-btn {
  width: 100%;
  letter-spacing: 6px;
  font-weight: 600;
}
.links {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  font-size: 13px;
  color: var(--text-3);
}

@media (max-width: 900px) {
  .auth-visual {
    display: none;
  }
}
</style>