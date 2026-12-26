import axios from 'axios'
import router from '../router'
import { toast } from '../composables/useToast'
import { invalidateContentCache } from './contentCache'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

let sessionExpiring = false

// 登录态失效统一处理：清理本地凭证、提示并跳回登录页（去重，避免并发请求弹多次）
function handleSessionExpired() {
  localStorage.removeItem('token')
  localStorage.removeItem('user')
  invalidateContentCache()
  const current = router.currentRoute.value
  if (current.name === 'Login' || sessionExpiring) return
  sessionExpiring = true
  toast.warning('登录已过期', { description: '请重新登录后继续操作', duration: 3000 })
  router.push({ name: 'Login' }).finally(() => {
    setTimeout(() => { sessionExpiring = false }, 1000)
  })
}

function isLoginRequest(config) {
  return (config?.url || '').includes('/api/auth/login')
}

request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

request.interceptors.response.use(
  (response) => {
    const res = response.data
    const cfg = response.config || {}
    // 后台写操作成功后清空前台数据缓存，保证列表/分类/标签能取到最新数据
    if (cfg.method && cfg.method.toLowerCase() !== 'get' && (cfg.url || '').startsWith('/api/admin')) {
      invalidateContentCache()
    }
    if (res.code === 401) {
      // 登录接口的 401 表示账号密码错误，交给登录页展示具体提示
      if (isLoginRequest(response.config)) return res
      handleSessionExpired()
      return Promise.reject(new Error(res.message || '登录已过期，请重新登录'))
    }
    return res
  },
  (error) => {
    const status = error.response?.status
    // 401 表示未登录/令牌失效，清理登录态；403 是权限不足，不应误判为会话过期把用户踢出
    if (status === 401) {
      handleSessionExpired()
      return Promise.reject(error)
    }
    if (status === 403) {
      toast.error('没有访问权限', { description: '当前账号无权执行此操作' })
      return Promise.reject(error)
    }
    if (error.response) {
      const data = error.response.data || {}
      const message = data.message || `请求失败（${status}）`
      toast.error(message)
    } else if (error.code === 'ECONNABORTED') {
      toast.error('请求超时', { description: '服务响应较慢，请稍后重试' })
    } else {
      toast.error('网络错误', { description: '无法连接服务，请确认后端服务已启动' })
    }
    return Promise.reject(error)
  }
)

export default request
