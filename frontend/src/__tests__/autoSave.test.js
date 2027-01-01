import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { reactive, nextTick } from 'vue'
import { useAutoSave } from '../composables/useAutoSave'

describe('useAutoSave', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    localStorage.clear()
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it('debounces content edits instead of writing on every keystroke', async () => {
    const form = reactive({
      title: '', summary: '', contentMd: '', categoryId: null,
      tagIds: [], isPublic: true, status: 'draft'
    })
    const auto = useAutoSave(999, form)
    form.contentMd = 'a'
    form.contentMd = 'ab'
    form.contentMd = 'abc'
    await nextTick()
    expect(localStorage.getItem('blog_autosave_999')).toBeNull()

    vi.advanceTimersByTime(800)
    const saved = JSON.parse(localStorage.getItem('blog_autosave_999'))
    expect(saved.contentMd).toBe('abc')

    auto.clearStorage()
    expect(localStorage.getItem('blog_autosave_999')).toBeNull()
  })

  it('pause suppresses writes while hydrating server content', async () => {
    const form = reactive({
      title: '', summary: '', contentMd: '', categoryId: null,
      tagIds: [], isPublic: true, status: 'draft'
    })
    const auto = useAutoSave(1001, form)
    auto.pause()
    form.contentMd = '# 服务端正文'
    await nextTick()
    vi.advanceTimersByTime(1000)
    expect(localStorage.getItem('blog_autosave_1001')).toBeNull()

    auto.resume()
    form.contentMd = '# 用户编辑'
    await nextTick()
    vi.advanceTimersByTime(800)
    expect(JSON.parse(localStorage.getItem('blog_autosave_1001')).contentMd).toBe('# 用户编辑')
    auto.clearStorage()
  })
})
