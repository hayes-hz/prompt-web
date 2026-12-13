<template>
  <div class="home">
    <!-- 欢迎 + 继续学习 -->
    <section class="panel hero">
      <div class="hero-left">
        <p class="greet">{{ greeting }}，{{ user.name }}</p>
        <h1 class="hero-title">
          你已学完 <span class="grad-text">{{ stats?.finished || 0 }}</span> / {{ stats?.lessonTotal || 0 }} 节课
        </h1>
        <p class="hero-sub">
          {{ heroTip }}
        </p>
        <div class="hero-actions">
          <el-button class="btn-grad" size="large" :disabled="!nextLesson" @click="nextLesson && router.push(`/learn/lesson/${nextLesson.id}`)">
            <el-icon><VideoPlay /></el-icon>{{ stats?.finished === stats?.lessonTotal && stats?.lessonTotal ? '重新复习第一课' : '继续学习' }}
          </el-button>
          <el-button size="large" @click="router.push('/optimize')">
            <el-icon><MagicStick /></el-icon>去优化一条提示词
          </el-button>
        </div>
      </div>
      <div class="hero-right" v-if="nextLesson">
        <div class="next-card">
          <span class="pill" :style="{ color: nextLesson.stageColor, borderColor: nextLesson.stageColor }">{{ nextLesson.stageName }}</span>
          <strong>{{ nextLesson.title }}</strong>
          <p>{{ nextLesson.summary }}</p>
          <span class="pill"><el-icon><Clock /></el-icon>{{ nextLesson.duration }} 分钟</span>
        </div>
      </div>
    </section>

    <!-- 统计卡 -->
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

    <div class="two-col">
      <!-- 近 7 日趋势 -->
      <section class="panel chart-card">
        <div class="section-head">
          <div class="section-title">近 7 日优化次数</div>
          <span class="section-sub">共 {{ stats?.optimizeCount || 0 }} 次 · 平均 {{ stats?.avgScore || 0 }} 分</span>
        </div>
        <div class="bars">
          <div v-for="d in stats?.recent7 || []" :key="d.date" class="bar-col">
            <div class="bar-wrap">
              <div class="bar" :style="{ height: barHeight(d.count) }">
                <span v-if="d.count" class="bar-num">{{ d.count }}</span>
              </div>
            </div>
            <small>{{ d.date }}</small>
          </div>
        </div>
      </section>

      <!-- 阶段进度 -->
      <section class="panel stage-progress">
        <div class="section-head">
          <div class="section-title">各阶段进度</div>
          <el-link type="primary" underline="never" @click="router.push('/learn')">去学习</el-link>
        </div>
        <div class="sp-list">
          <div v-for="s in stats?.stageStats || []" :key="s.id" class="sp-item">
            <div class="sp-top">
              <span>{{ s.name }}</span>
              <span class="sp-num">{{ s.finished }} / {{ s.total }}</span>
            </div>
            <div class="sp-bar">
              <i :style="{ width: (s.total ? (s.finished / s.total) * 100 : 0) + '%', background: s.color }"></i>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { learnApi } from '@/api'
import { useUserStore } from '@/store/user'

const router = useRouter()
const user = useUserStore()

const stats = ref(null)
const nextLesson = ref(null)

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const heroTip = computed(() => {
  const s = stats.value
  if (!s || !s.lessonTotal) return '先到学习中心看看课程，5 分钟就能完成第一课'
  const rate = Math.round((s.finished / s.lessonTotal) * 100)
  if (rate === 100) return '四阶段课程已全部完成，试试用优化器打磨你自己的提示词'
  if (rate >= 60) return '进度过半，保持这个节奏，很快就能进入精通篇'
  if (rate >= 20) return '基础已经打牢，继续往后学结构化框架吧'
  return '万事开头难，先把基础篇过一遍，手感就来了'
})

const statCards = computed(() => [
  { label: '已完成课程', value: stats.value?.finished || 0, icon: 'CircleCheckFilled', color: '#34d399', bg: 'rgba(52,211,153,.14)' },
  { label: '学习中', value: stats.value?.learning || 0, icon: 'Loading', color: '#fbbf24', bg: 'rgba(251,191,36,.14)' },
  { label: '优化次数', value: stats.value?.optimizeCount || 0, icon: 'MagicStick', color: '#8fa6ff', bg: 'rgba(109,124,255,.16)' },
  { label: '平均得分', value: stats.value?.avgScore || 0, icon: 'TrendCharts', color: '#22d3ee', bg: 'rgba(34,211,238,.14)' }
])

const barHeight = (count) => {
  const list = stats.value?.recent7 || []
  const max = Math.max(1, ...list.map((d) => Number(d.count) || 0))
  const h = Math.round((Number(count) / max) * 100)
  return (count ? Math.max(h, 10) : 4) + '%'
}

onMounted(async () => {
  try {
    const [ov, stagesRes, progRes] = await Promise.all([
      learnApi.overview(user.userId),
      learnApi.stageList(),
      learnApi.progressList(user.userId)
    ])
    stats.value = ov.data
    const map = {}
    ;(progRes.data || []).forEach((p) => {
      map[p.lessonId] = p.status
    })
    const stages = stagesRes.data || []
    for (const s of stages) {
      const hit = (s.lessons || []).find((l) => map[l.id] !== 2)
      if (hit) {
        nextLesson.value = { ...hit, stageName: s.name, stageColor: s.color }
        break
      }
    }
    if (!nextLesson.value && stages.length) {
      const first = stages[0].lessons?.[0]
      if (first) nextLesson.value = { ...first, stageName: stages[0].name, stageColor: stages[0].color }
    }
  } catch (e) {
    ElMessage.error(e.message || '加载失败，请确认后端服务已启动')
  }
})
</script>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 欢迎区 */
.hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 26px 28px;
  background:
    radial-gradient(600px 260px at 0% 0%, rgba(109, 124, 255, 0.22), transparent 65%),
    radial-gradient(520px 240px at 100% 100%, rgba(34, 211, 238, 0.16), transparent 60%),
    var(--panel);
}
.greet {
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--text-3);
}
.hero-title {
  font-size: 26px;
  margin-bottom: 10px;
}
.hero-sub {
  margin: 0 0 18px;
  font-size: 13px;
  color: var(--text-2);
  max-width: 520px;
  line-height: 1.8;
}
.hero-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.next-card {
  width: 280px;
  padding: 18px;
  border-radius: 14px;
  border: 1px solid var(--border);
  background: rgba(255, 255, 255, 0.05);
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.next-card strong {
  font-size: 15px;
  line-height: 1.5;
}
.next-card p {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-3);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.next-card .pill {
  align-self: flex-start;
}

/* 统计卡 */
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
  line-height: 1.2;
}
.stat-meta small {
  font-size: 12px;
  color: var(--text-3);
}

/* 两栏 */
.two-col {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 16px;
  align-items: start;
}
.chart-card,
.stage-progress {
  padding: 16px 18px 20px;
}
.bars {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  height: 170px;
  padding-top: 8px;
}
.bar-col {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  height: 100%;
}
.bar-wrap {
  flex: 1;
  width: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}
.bar {
  width: 62%;
  min-height: 4px;
  border-radius: 8px 8px 4px 4px;
  background: var(--grad);
  box-shadow: 0 6px 16px rgba(109, 124, 255, 0.35);
  position: relative;
  transition: height 0.5s ease;
}
.bar-num {
  position: absolute;
  top: -20px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 11px;
  color: var(--text-2);
}
.bar-col small {
  font-size: 11px;
  color: var(--text-3);
}
.sp-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.sp-top {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-2);
  margin-bottom: 7px;
}
.sp-num {
  color: var(--text-3);
  font-size: 12px;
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

@media (max-width: 1080px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .two-col {
    grid-template-columns: 1fr;
  }
  .hero {
    flex-direction: column;
    align-items: flex-start;
  }
  .next-card {
    width: 100%;
  }
}
</style>