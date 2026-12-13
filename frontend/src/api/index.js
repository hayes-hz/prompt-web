import request from '@/utils/request'

// ===== 认证 =====
export const authApi = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data)
}

// ===== 学习中心 =====
export const learnApi = {
  stageList: () => request.get('/stage/list'),
  lesson: (id) => request.get(`/lesson/${id}`),
  saveLesson: (data, userId) => request.post('/lesson/save', data, { params: { userId } }),
  deleteLesson: (id, userId) => request.post('/lesson/delete', null, { params: { id, userId } }),
  saveProgress: (data) => request.post('/progress/save', data),
  progressList: (userId) => request.get('/progress/list', { params: { userId } }),
  overview: (userId) => request.get('/stats/overview', { params: { userId } })
}

// ===== 模板库 =====
export const templateApi = {
  list: (params) => request.get('/template/list', { params }),
  save: (data) => request.post('/template/save', data),
  remove: (data) => request.post('/template/delete', data),
  use: (id) => request.post(`/template/use/${id}`)
}

// ===== 优化记录 =====
export const optimizeApi = {
  save: (data) => request.post('/optimize/save', data),
  list: (userId) => request.get('/optimize/list', { params: { userId } }),
  remove: (data) => request.post('/optimize/delete', data)
}

// ===== AI 能力 =====
export const aiApi = {
  getConfig: (userId) => request.get('/ai/config', { params: { userId } }),
  saveConfig: (data) => request.post('/ai/config/save', data),
  optimize: (data) => request.post('/ai/optimize', data)
}