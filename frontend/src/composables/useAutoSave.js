import { ref, watch, onUnmounted } from 'vue'

const AUTO_SAVE_PREFIX = 'blog_autosave_'

export function useAutoSave(articleId, form) {
  const lastSaved = ref(null)
  const saving = ref(false)
  const storageKey = AUTO_SAVE_PREFIX + (articleId || 'new')
  let timer = null
  let debounceTimer = null

  function saveToStorage() {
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
    } catch { /* storage full */ }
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
    localStorage.removeItem(storageKey)
    lastSaved.value = null
  }

  function start(intervalMs = 30000) {
    stop()
    timer = setInterval(saveToStorage, intervalMs)

    const restored = loadFromStorage()
    if (restored) {
      const hasContent = form.contentMd && form.contentMd.length > 0
      const storedNewer = restored.savedAt > (Date.now() - 60000)
      if (!hasContent || storedNewer) {
        form.title = restored.title || form.title
        form.summary = restored.summary || form.summary
        form.contentMd = restored.contentMd || form.contentMd
        form.categoryId = restored.categoryId ?? form.categoryId
        form.tagIds = restored.tagIds || form.tagIds
        form.isPublic = restored.isPublic ?? form.isPublic
        form.status = restored.status || form.status
        lastSaved.value = new Date(restored.savedAt)
      }
    }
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

  return { lastSaved, saving, saveToStorage, loadFromStorage, clearStorage, start, stop }
}
