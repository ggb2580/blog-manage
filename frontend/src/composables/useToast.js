import { reactive } from 'vue'

/**
 * 轻量 Toast 通知（借鉴 sonner 的堆叠、进度条与操作按钮设计）
 * - 支持 success / error / warning / info / loading
 * - 支持 description、action 按钮、手动关闭、自动消失、悬停暂停
 * - 全局单例，任何模块直接 import { toast } 使用，无需注入上下文
 */
const DEFAULT_DURATION = 4000
const ERROR_DURATION = 5500
const MAX_VISIBLE = 4

export const toastState = reactive({ toasts: [] })

const timers = new Map()
let seed = 0

function clearTimer(id) {
  const timer = timers.get(id)
  if (timer) {
    clearTimeout(timer)
    timers.delete(id)
  }
}

function remove(id) {
  clearTimer(id)
  const index = toastState.toasts.findIndex((t) => t.id === id)
  if (index >= 0) toastState.toasts.splice(index, 1)
}

function schedule(item) {
  if (!item.duration || item.duration <= 0) return
  item.startedAt = Date.now()
  clearTimer(item.id)
  timers.set(item.id, setTimeout(() => remove(item.id), item.remaining ?? item.duration))
}

function pause(item) {
  const timer = timers.get(item.id)
  if (!timer) return
  clearTimeout(timer)
  timers.delete(item.id)
  const elapsed = Date.now() - (item.startedAt || Date.now())
  item.remaining = Math.max(500, (item.remaining ?? item.duration) - elapsed)
}

function resume(item) {
  if (!item.duration || item.duration <= 0) return
  if (timers.has(item.id)) return
  schedule(item)
}

function normalize(message, opts = {}) {
  if (message && typeof message === 'object') {
    return { title: message.title || '', description: message.description || '', ...message, ...opts }
  }
  return { title: message == null ? '' : String(message), description: '', ...opts }
}

function push(type, message, opts = {}) {
  const data = normalize(message, opts)
  const duration =
    data.duration !== undefined
      ? data.duration
      : type === 'error'
        ? ERROR_DURATION
        : type === 'loading'
          ? 0
          : DEFAULT_DURATION

  // 超过可见上限时移除最早的一条，避免通知刷屏遮挡页面
  while (toastState.toasts.length >= MAX_VISIBLE) {
    remove(toastState.toasts[0].id)
  }

  const item = {
    id: ++seed,
    type,
    title: data.title,
    description: data.description,
    duration,
    remaining: duration,
    action: data.action || null,
    createdAt: Date.now()
  }
  toastState.toasts.push(item)
  schedule(item)
  return item.id
}

export const toast = Object.assign(
  (message, opts) => push('info', message, opts),
  {
    success: (message, opts) => push('success', message, opts),
    error: (message, opts) => push('error', message, opts),
    warning: (message, opts) => push('warning', message, opts),
    info: (message, opts) => push('info', message, opts),
    loading: (message, opts) => push('loading', message, { duration: 0, ...opts }),
    dismiss: remove,
    pause,
    resume,
    clear() {
      for (const id of [...timers.keys()]) clearTimer(id)
      toastState.toasts.splice(0, toastState.toasts.length)
    },
    /** 把 Promise 的进行中/成功/失败自动映射为 loading -> success/error 通知 */
    async promise(promise, { loading = '处理中...', success = '操作成功', error = '操作失败' } = {}) {
      const resolveText = (v) => (typeof v === 'function' ? v(v) : v)
      const id = push('loading', typeof loading === 'function' ? loading() : loading, { duration: 0 })
      try {
        const result = await promise
        remove(id)
        push('success', typeof success === 'function' ? success(result) : success, {})
        return result
      } catch (e) {
        remove(id)
        const text = typeof error === 'function' ? error(e) : e?.message || error
        push('error', text, {})
        throw e
      }
    }
  }
)
