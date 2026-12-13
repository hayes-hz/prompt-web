/**
 * 主题切换（模仿 lightyearimg：默认深色，localStorage 记忆，html 上挂 dark/light 类）
 * - dark：Element Plus dark/css-vars.css + theme.css 默认变量
 * - light：theme.css 中 html.light 覆盖块接管
 */
const THEME_KEY = 'prompt:theme'

export function getTheme() {
  return localStorage.getItem(THEME_KEY) === 'light' ? 'light' : 'dark'
}

export function applyTheme(theme) {
  const el = document.documentElement
  const light = theme === 'light'
  el.classList.toggle('light', light)
  el.classList.toggle('dark', !light)
}

/** 切换并持久化，返回切换后的主题 */
export function toggleTheme() {
  const next = getTheme() === 'light' ? 'dark' : 'light'
  localStorage.setItem(THEME_KEY, next)
  applyTheme(next)
  return next
}

/** 应用启动时调用：恢复上次选择的主题 */
export function initTheme() {
  applyTheme(getTheme())
}
