/**
 * 已登录账号本地记录（用于登录页快速切换账号）
 * 同一规范复制到各项目，仅修改 STORAGE_KEY 前缀
 * 注意：明文保存密码仅适用于本地演示项目
 */
const STORAGE_KEY = 'prompt:savedAccounts'
const MAX_COUNT = 5

export function listAccounts() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]')
  } catch {
    return []
  }
}

export function saveAccount(account) {
  if (!account?.no) return
  const list = listAccounts().filter((a) => a.no !== account.no)
  list.unshift({
    no: account.no,
    password: account.password || '',
    name: account.name || account.no,
    roleId: account.roleId,
    time: Date.now()
  })
  localStorage.setItem(STORAGE_KEY, JSON.stringify(list.slice(0, MAX_COUNT)))
}

export function removeAccount(no) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(listAccounts().filter((a) => a.no !== no)))
}