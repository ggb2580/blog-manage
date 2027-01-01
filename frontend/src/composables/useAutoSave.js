import { ref, watch, onUnmounted } from 'vue'

const AUTO_SAVE_PREFIX = 'blog_autosave_'

export function useAutoSave(articleId, form) {
  const lastSaved = ref(null)
  const saving = ref(false)
  const storageKey = AUTO_SAVE_PREFIX + (articleId || 'new')
  let timer = null
  let debounceTimer = null
  let suppressed = false

  function saveToStorage() {
    // 加载服务端文章/丢弃草稿期间暂停落盘，避免仅打开编辑页就生成「假草稿」
    if (suppressed) return false
    // 空白表单不落盘，避免打开「写文章」后立刻生成一条空草稿，后续误覆盖用户输入
    if (!form.title?.trim() && !form.contentMd?.trim()) return false
    try {
      const data = {
        title: form.title,
        summary: form.summary,
        contentMd: form.contentMd,
        categoryId: form.categoryId,
        tagIds: [...form.tagIds],
        isPublic: form.isPublic,
        status: form.status,
        savedAt: Date.now()
      }
      localStorage.setItem(storageKey, JSON.stringify(data))
      lastSaved.value = new Date()
      return true
    } catch { return false /* storage full */ }
  }

  function loadFromStorage() {
    try {
      const raw = localStorage.getItem(storageKey)
      if (!raw) return null
      const data = JSON.parse(raw)
      if (!data.contentMd && !data.title) return null
      return data
    } catch { return null }
  }

  function clearStorage() {
    try { localStorage.removeItem(storageKey) } catch { /* 忽略存储受限 */ }
    lastSaved.value = null
  }

  /** 暂停自动保存（用于填充服务端数据），并取消待执行的防抖写入 */
  function pause() {
    suppressed = true
    if (debounceTimer) {
      clearTimeout(debounceTimer)
      debounceTimer = null
    }
  }

  function resume() {
    suppressed = false
  }

  function start(intervalMs = 30000) {
    stop()
    resume()
    timer = setInterval(saveToStorage, intervalMs)

    const restored = loadFromStorage()
    if (restored) {
      const hasContent = form.contentMd && form.contentMd.length > 0
      const storedNewer = restored.savedAt > (Date.now() - 60000)
      if (!hasContent || storedNewer) {
        // 仅恢复正文相关字段；发布状态、可见性、分类、标签以服务端为准，
        // 避免旧草稿把已发布文章重新改回草稿或私密
        form.title = restored.title || form.title
        form.summary = restored.summary || form.summary
        form.contentMd = restored.contentMd || form.contentMd
        lastSaved.value = new Date(restored.savedAt)
        return true
      }
    }
    return false
  }

  function stop() {
    if (timer) {
      clearInterval(timer)
      timer = null
    }
  }

  // 正文输入防抖，避免每击键都同步序列化整篇 Markdown 到 localStorage造成卡顿
  watch(() => form.contentMd, () => {
    if (debounceTimer) clearTimeout(debounceTimer)
    debounceTimer = setTimeout(() => {
      debounceTimer = null
      saveToStorage()
    }, 800)
  })

  onUnmounted(() => {
    stop()
    if (debounceTimer) {
      clearTimeout(debounceTimer)
      saveToStorage()
    }
  })

  return { lastSaved, saving, saveToStorage, loadFromStorage, clearStorage, start, stop, pause, resume }
}
