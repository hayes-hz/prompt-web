import { defineStore } from 'pinia'

const KEY = 'prompt:user'

/**
 * 登录用户状态：setLogin / logout 统一封装本地存储
 */
export const useUserStore = defineStore('user', {
  state: () => {
    let info = null
    try {
      info = JSON.parse(localStorage.getItem(KEY) || 'null')
    } catch {
      info = null
    }
    return { info }
  },
  getters: {
    userId: (s) => s.info?.id || null,
    isLogin: (s) => !!s.info?.id,
    name: (s) => s.info?.name || s.info?.no || ''
  },
  actions: {
    setLogin(info) {
      this.info = info
      localStorage.setItem(KEY, JSON.stringify(info))
    },
    logout() {
      this.info = null
      localStorage.removeItem(KEY)
    }
  }
})