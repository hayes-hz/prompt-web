/**
 * 复制文本到剪贴板
 * 优先使用异步 Clipboard API（需要安全上下文），失败时降级为 execCommand 方案
 * @returns {Promise<boolean>} 是否复制成功
 */
export async function copyText(text) {
  const str = String(text ?? '')
  if (!str) return false
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(str)
      return true
    }
  } catch {
    /* 继续尝试降级方案 */
  }
  try {
    const ta = document.createElement('textarea')
    ta.value = str
    ta.setAttribute('readonly', '')
    ta.style.position = 'fixed'
    ta.style.top = '-1000px'
    ta.style.opacity = '0'
    document.body.appendChild(ta)
    ta.select()
    ta.setSelectionRange(0, str.length)
    const ok = document.execCommand('copy')
    document.body.removeChild(ta)
    return ok
  } catch {
    return false
  }
}