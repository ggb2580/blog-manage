import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { toast, toastState } from '../composables/useToast'

describe('toast (sonner-style notifications)', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    toast.clear()
  })
  afterEach(() => {
    toast.clear()
    vi.useRealTimers()
  })

  it('pushes typed toasts with title and description', () => {
    toast.success('保存成功', { description: '文章已发布' })
    toast.error('保存失败')
    expect(toastState.toasts).toHaveLength(2)
    expect(toastState.toasts[0]).toMatchObject({ type: 'success', title: '保存成功', description: '文章已发布' })
    expect(toastState.toasts[1].type).toBe('error')
  })

  it('auto dismisses after duration and keeps loading until resolved', async () => {
    toast.success('短暂提示', { duration: 1000 })
    toast.loading('上传中')
    vi.advanceTimersByTime(1000)
    expect(toastState.toasts).toHaveLength(1)
    expect(toastState.toasts[0].type).toBe('loading')
  })

  it('caps visible toasts and removes the oldest', () => {
    for (let i = 0; i < 6; i++) toast.info('提示 ' + i)
    expect(toastState.toasts).toHaveLength(4)
    expect(toastState.toasts[0].title).toBe('提示 2')
    expect(toastState.toasts[3].title).toBe('提示 5')
  })

  it('pauses countdown while hovered and resumes with remaining time', () => {
    toast.info('悬停暂停', { duration: 2000 })
    const item = toastState.toasts[0]
    vi.advanceTimersByTime(500)
    toast.pause(item)
    vi.advanceTimersByTime(5000)
    expect(toastState.toasts).toHaveLength(1)
    toast.resume(item)
    vi.advanceTimersByTime(1499)
    expect(toastState.toasts).toHaveLength(1)
    vi.advanceTimersByTime(1)
    expect(toastState.toasts).toHaveLength(0)
  })

  it('maps promise life cycle to loading then success / error', async () => {
    const p = Promise.resolve('ok')
    const pending = toast.promise(p, { loading: '提交中', success: '提交完成', error: '提交失败' })
    expect(toastState.toasts[0]).toMatchObject({ type: 'loading', title: '提交中' })
    await pending
    expect(toastState.toasts).toHaveLength(1)
    expect(toastState.toasts[0]).toMatchObject({ type: 'success', title: '提交完成' })

    const failing = Promise.reject(new Error('网络异常'))
    const pending2 = toast.promise(failing, { loading: '重试中', success: '完成', error: '失败' })
    await expect(pending2).rejects.toThrow('网络异常')
    expect(toastState.toasts.some((t) => t.type === 'error' && t.title === '网络异常')).toBe(true)
  })

  it('dismiss removes a specific toast', () => {
    const id = toast.info('可关闭')
    toast.dismiss(id)
    expect(toastState.toasts).toHaveLength(0)
  })
})
