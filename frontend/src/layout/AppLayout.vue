<template>
  <div class="app-shell">
    <!-- 左侧导航 -->
    <aside class="sidebar">
      <div class="logo">
        <div class="logo-mark"><el-icon :size="24"><MagicStick /></el-icon></div>
        <div class="logo-text">
          <strong>PromptLab</strong>
          <small>提示词学习平台</small>
        </div>
      </div>

      <nav class="nav">
        <router-link
          v-for="m in menus"
          :key="m.path"
          :to="m.path"
          class="nav-item"
          :class="{ active: route.path.startsWith(m.path) }"
        >
          <el-icon :size="18"><component :is="m.icon" /></el-icon>
          <span>{{ m.name }}</span>
        </router-link>
      </nav>

      <!-- 每日提示词小贴士：填充侧边栏留白 -->
      <div class="tip-card">
        <div class="tip-head"><el-icon><Sunny /></el-icon>每日贴士</div>
        <p class="tip-text">{{ dailyTip }}</p>
      </div>

      <div class="side-user">
        <el-dropdown trigger="click" placement="top-start" @command="onCommand">
          <div class="user-card">
            <el-avatar :size="34" class="user-avatar">{{ user.name.slice(0, 1) }}</el-avatar>
            <div class="user-meta">
              <strong>{{ user.name }}</strong>
              <small>{{ user.info?.roleId === 1 ? '管理员' : '学员' }}</small>
            </div>
            <el-icon class="user-arrow"><ArrowUp /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="settings"><el-icon><Setting /></el-icon>设置</el-dropdown-item>
              <el-dropdown-item command="switch"><el-icon><Switch /></el-icon>切换账号</el-dropdown-item>
              <el-dropdown-item command="logout" divided><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </aside>

    <!-- 右侧主区域 -->
    <main class="main">
      <header class="topbar">
        <div>
          <h2 class="page-title">{{ currentTitle }}</h2>
          <p class="page-sub">{{ currentSub }}</p>
        </div>
        <div class="top-actions">
          <el-tooltip content="GitHub 开源 · 敬请期待" placement="bottom">
            <button class="icon-btn" @click="onGithub">
              <svg viewBox="0 0 16 16" width="16" height="16" fill="currentColor" aria-hidden="true"><path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27s1.36.09 2 .27c1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.01 8.01 0 0 0 16 8c0-4.42-3.58-8-8-8Z"/></svg>
            </button>
          </el-tooltip>
          <el-tooltip content="赞助支持" placement="bottom">
            <button class="icon-btn" @click="sponsorVisible = true">
              <el-icon :size="16"><Coin /></el-icon>
            </button>
          </el-tooltip>
          <el-tooltip content="反馈建议" placement="bottom">
            <button class="icon-btn" @click="feedbackVisible = true">
              <el-icon :size="16"><ChatDotRound /></el-icon>
            </button>
          </el-tooltip>
          <el-tooltip content="切换主题" placement="bottom">
            <button class="icon-btn" @click="onToggleTheme">
              <el-icon :size="16"><Sunny v-if="isLight" /><Moon v-else /></el-icon>
            </button>
          </el-tooltip>
          <el-button class="btn-grad" @click="router.push('/optimize')">
            <el-icon><MagicStick /></el-icon>立即优化我的提示词
          </el-button>
        </div>
      </header>
      <div class="content">
        <router-view />
      </div>
    </main>

    <!-- 赞助通道 -->
    <el-dialog v-model="sponsorVisible" title="赞助支持" width="440px">
      <p class="dlg-tip">如果 PromptLab 帮你写出过一条好提示词，欢迎请作者喝杯咖啡，这会支撑课程与模板持续更新。</p>
      <div class="sponsor-grid">
        <div class="sponsor-qr">
          <el-icon :size="26"><ChatSquare /></el-icon>
          <strong>微信赞赏码</strong>
          <small>赞赏码图片占位</small>
        </div>
        <div class="sponsor-qr">
          <el-icon :size="26"><Wallet /></el-icon>
          <strong>支付宝收款码</strong>
          <small>收款码图片占位</small>
        </div>
      </div>
    </el-dialog>

    <!-- 反馈通道 -->
    <el-dialog v-model="feedbackVisible" title="反馈建议" width="440px">
      <div class="fb-list">
        <div class="fb-item">
          <strong>GitHub Issues</strong>
          <span>项目正在整理开源，仓库开放后欢迎提交 Issue 与 PR</span>
        </div>
        <div class="fb-item">
          <strong>课程内容纠错</strong>
          <span>发现教程错别字、示例失效，也欢迎在 Issue 中指出</span>
        </div>
        <div class="fb-item">
          <strong>邮件联系</strong>
          <span>promptlab@example.com（占位邮箱，开源后替换为真实联系方式）</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import { getTheme, toggleTheme } from '@/utils/theme'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

// 主题切换（lightyearimg 同款：图标随当前主题变化 + 提示）
const isLight = ref(getTheme() === 'light')
function onToggleTheme() {
  const next = toggleTheme()
  isLight.value = next === 'light'
  ElMessage.success(next === 'light' ? '已切换亮色主题' : '已切换暗色主题')
}

// 赞助 / 反馈 / GitHub 开源占位
const sponsorVisible = ref(false)
const feedbackVisible = ref(false)
function onGithub() {
  ElMessage.info('GitHub 仓库整理中，开源后第一时间公布，敬请期待')
}

const menus = [
  { path: '/home', name: '首页', icon: 'HomeFilled' },
  { path: '/learn', name: '学习中心', icon: 'Reading' },
  { path: '/optimize', name: '提示词优化', icon: 'MagicStick' },
  { path: '/templates', name: '模板库', icon: 'Collection' },
  { path: '/mine', name: '我的学习', icon: 'DataAnalysis' },
  { path: '/settings', name: '设置', icon: 'Setting' }
]

// 每日贴士：按一年中的第几天轮换
const TIPS = [
  '给模型一个角色，它会演得比你想象中更专业。',
  '把「帮我写一下」换成「在什么场景、给谁看、达到什么目的」。',
  '一个到位的例子，胜过三段抽象的描述。',
  '明确说出你不要什么，和说要什么同样重要。',
  '长任务先让模型复述需求，确认理解后再输出。',
  '要求模型分步思考，复杂问题的正确率会明显提升。',
  '输出格式写进提示词，结果才能直接用。',
  '好提示词是改出来的：先诊断，再逐条补上缺失要素。'
]
const dailyTip = computed(() => {
  const now = new Date()
  const start = new Date(now.getFullYear(), 0, 0)
  const day = Math.floor((now - start) / 86400000)
  return TIPS[day % TIPS.length]
})

const META = {
  '/home': ['学习概览', '今天也来打磨一条更好的提示词吧'],
  '/learn': ['学习中心', '基础 → 进阶 → 高级 → 精通，四阶段循序渐进的提示词课程'],
  '/learn/lesson': ['课程详情', '读一读、改一改，把方法变成手感'],
  '/optimize': ['提示词优化器', '规则引擎多维度诊断 + 一键生成专业版提示词'],
  '/templates': ['模板库', '覆盖代码、写作、数据分析等高频场景，替换变量即可使用'],
  '/mine': ['我的学习', '学习进度、优化历史与我的模板'],
  '/settings': ['设置', '配置 AI 接口，让优化器接入你自己的大模型']
}

const currentTitle = computed(() => {
  const key = Object.keys(META)
    .sort((a, b) => b.length - a.length)
    .find((k) => route.path.startsWith(k))
  return key ? META[key][0] : 'PromptLab'
})
const currentSub = computed(() => {
  const key = Object.keys(META)
    .sort((a, b) => b.length - a.length)
    .find((k) => route.path.startsWith(k))
  return key ? META[key][1] : ''
})

function onCommand(cmd) {
  if (cmd === 'settings') {
    router.push('/settings')
  } else if (cmd === 'switch') {
    // 切换账号：清空会话直接回登录页（与退出登录的区别是不做二次确认）
    user.logout()
    router.push('/login')
  } else if (cmd === 'logout') {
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
}
</script>

<style scoped>
.app-shell {
  display: flex;
  height: 100%;
  overflow: hidden;
}

/* ===== 侧边栏 ===== */
.sidebar {
  width: 232px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  padding: 20px 14px 16px;
  border-right: 1px solid var(--border);
  background: rgba(9, 14, 28, 0.72);
  backdrop-filter: blur(18px);
}
.logo {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 8px 22px;
}
.logo-mark {
  width: 48px;
  height: 48px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  color: #fff;
  background: var(--grad);
  box-shadow: 0 10px 26px rgba(109, 124, 255, 0.46);
}
.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}
.logo-text strong {
  font-size: 20px;
  letter-spacing: 0.6px;
}
.logo-text small {
  font-size: 12px;
  color: var(--text-3);
}
.nav {
  display: flex;
  flex-direction: column;
  gap: 8px;
  flex: 1;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 13px 14px;
  border-radius: 12px;
  font-size: 15px;
  color: var(--text-2);
  border: 1px solid transparent;
  transition: all 0.2s ease;
}
.nav-item:hover {
  color: var(--text);
  background: rgba(255, 255, 255, 0.05);
}
.nav-item.active {
  color: #fff;
  background: linear-gradient(120deg, rgba(109, 124, 255, 0.28), rgba(34, 211, 238, 0.16));
  border-color: rgba(109, 124, 255, 0.45);
  box-shadow: inset 0 0 20px rgba(109, 124, 255, 0.12);
}

/* 每日贴士卡片 */
.tip-card {
  margin: 14px 4px;
  padding: 14px 16px;
  border-radius: 14px;
  border: 1px solid var(--border);
  background: linear-gradient(135deg, rgba(109, 124, 255, 0.12), rgba(34, 211, 238, 0.07));
}
.tip-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--primary);
  margin-bottom: 8px;
}
.tip-text {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-2);
}
.side-user {
  padding-top: 12px;
  border-top: 1px solid var(--border);
}
.user-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.2s ease;
}
.user-card:hover {
  background: rgba(255, 255, 255, 0.06);
}
.user-avatar {
  background: var(--grad-violet);
  color: #fff;
  font-size: 14px;
}
.user-meta {
  flex: 1;
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  overflow: hidden;
}
.user-meta strong {
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.user-meta small {
  font-size: 11px;
  color: var(--text-3);
}
.user-arrow {
  color: var(--text-3);
  font-size: 13px;
}

/* ===== 主区域 ===== */
.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 22px 28px 14px;
}
.page-title {
  font-size: 20px;
}
.page-sub {
  margin: 6px 0 0;
  font-size: 12.5px;
  color: var(--text-3);
}
.top-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 赞助 / 反馈弹窗 */
.dlg-tip {
  margin: 0;
  font-size: 13px;
  line-height: 1.8;
  color: var(--text-2);
}
.sponsor-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 14px;
}
.sponsor-qr {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 26px 10px;
  border-radius: 12px;
  border: 1px dashed var(--border-strong);
  background: var(--panel);
  color: var(--text-3);
}
.sponsor-qr strong {
  font-size: 13px;
  color: var(--text);
}
.sponsor-qr small {
  font-size: 11.5px;
}
.fb-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.fb-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px solid var(--border);
  background: var(--panel);
}
.fb-item strong {
  font-size: 13.5px;
}
.fb-item span {
  font-size: 12.5px;
  color: var(--text-3);
  line-height: 1.7;
}
.content {
  flex: 1;
  overflow-y: auto;
  padding: 6px 28px 28px;
}

/* 窄屏：侧边栏收窄为图标条 */
@media (max-width: 900px) {
  .sidebar {
    width: 66px;
    padding: 16px 8px 12px;
  }
  .logo-text,
  .nav-item span,
  .user-meta,
  .user-arrow,
  .tip-card {
    display: none;
  }
  .logo {
    justify-content: center;
    padding: 4px 0 16px;
  }
  .nav-item {
    justify-content: center;
  }
  .user-card {
    justify-content: center;
  }
  .topbar {
    padding: 18px 16px 10px;
  }
  .content {
    padding: 4px 16px 20px;
  }
}
</style>