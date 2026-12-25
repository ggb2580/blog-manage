import { defineStore } from 'pinia'
import request from '../api/request'
import { invalidateContentCache } from '../api/contentCache'

export const useAuthStore = defineStore('auth', {
  state: () => {
    let user = null
    try {
      user = JSON.parse(localStorage.getItem('user') || 'null')
    } catch {
      // 本地缓存损坏时不应阻塞应用启动
      localStorage.removeItem('user')
    }
    return {
      token: localStorage.getItem('token') || '',
      user
    }
  },
  getters: {
    isLoggedIn: (state) => !!state.token,
    isAdmin: (state) => state.user?.role === 'admin'
  },
  actions: {
    async login(username, password) {
      const res = await request.post('/api/auth/login', { username, password })
      if (res.code === 200) {
        this.token = res.data.token
        this.user = res.data.user
        localStorage.setItem('token', res.data.token)
        localStorage.setItem('user', JSON.stringify(res.data.user))
        // 切换账号后不沿用上一个会话缓存的数据
        invalidateContentCache()
      }
      return res
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      invalidateContentCache()
    }
  }
})
