import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  { path: '/', redirect: '/home' },
  { path: '/login', component: () => import('@/views/Login.vue') },
  { path: '/register', component: () => import('@/views/Register.vue') },
  {
    path: '/',
    component: () => import('@/layout/AppLayout.vue'),
    children: [
      { path: 'home', component: () => import('@/views/Home.vue') },
      { path: 'learn', component: () => import('@/views/LearnCenter.vue') },
      { path: 'learn/lesson/:id', component: () => import('@/views/LessonDetail.vue') },
      { path: 'optimize', component: () => import('@/views/Optimizer.vue') },
      { path: 'templates', component: () => import('@/views/Templates.vue') },
      { path: 'mine', component: () => import('@/views/Mine.vue') },
      { path: 'settings', component: () => import('@/views/Settings.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

// 登录守卫：登录/注册页免认证，其余页面需登录
const FREE_PATHS = ['/login', '/register']

router.beforeEach((to, from, next) => {
  let info = null
  try {
    info = JSON.parse(localStorage.getItem('prompt:user') || 'null')
  } catch {
    info = null
  }
  const token = !!info?.id
  if (!FREE_PATHS.includes(to.path) && !token) next('/login')
  else if (FREE_PATHS.includes(to.path) && token) next('/home')
  else next()
})

export default router