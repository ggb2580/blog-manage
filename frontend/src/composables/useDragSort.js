import { computed, ref } from 'vue'

/** 返回把 from 位置的元素移动到 to 位置后的新数组（不修改原数组） */
export function reorderList(list, from, to) {
  if (from === to || from < 0 || to < 0 || from >= list.length || to >= list.length) return [...list]
  const next = [...list]
  const [moved] = next.splice(from, 1)
  next.splice(to, 0, moved)
  return next
}

/**
 * 拖拽排序（借鉴 dnd-kit 的可排序列表思路，原生 HTML5 DnD 实现，无额外依赖）
 * - 传入完整 id 列表作为基准顺序，自动合并本地持久化顺序（新增项追加到末尾）
 * - 拖拽过程中实时换位，结束后写入 localStorage
 * - reset() 恢复默认顺序
 */
export function useDragSort(allIds, { storageKey = 'drag-sort-order' } = {}) {
  const defaults = () => allIds.map((id) => String(id))

  function load() {
    const base = defaults()
    try {
      const raw = localStorage.getItem(storageKey)
      if (!raw) return base
      const saved = JSON.parse(raw)
      if (!Array.isArray(saved)) return base
      const savedSet = new Set(saved.map(String))
      const ordered = saved.map(String).filter((id) => base.includes(id))
      const missing = base.filter((id) => !savedSet.has(id))
      return [...ordered, ...missing]
    } catch {
      return base
    }
  }

  const orderedIds = ref(load())
  const draggingId = ref(null)
  const overId = ref(null)

  function persist() {
    try {
      localStorage.setItem(storageKey, JSON.stringify(orderedIds.value))
    } catch {
      /* 隐私模式等场景下持久化失败不影响拖拽 */
    }
  }

  function startDrag(id, event) {
    const key = String(id)
    draggingId.value = key
    if (event?.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move'
      try {
        event.dataTransfer.setData('text/plain', key)
      } catch {
        /* 某些浏览器不允许自定义数据 */
      }
    }
  }

  function dragOver(id, event) {
    if (event?.preventDefault) event.preventDefault()
    const target = String(id)
    if (!draggingId.value || draggingId.value === target) return
    overId.value = target
    const from = orderedIds.value.indexOf(draggingId.value)
    const to = orderedIds.value.indexOf(target)
    if (from < 0 || to < 0) return
    orderedIds.value = reorderList(orderedIds.value, from, to)
  }

  function endDrag() {
    if (draggingId.value) persist()
    draggingId.value = null
    overId.value = null
  }

  /** 按相对位移移动指定项（供键盘排序调用），返回是否真正发生移动 */
  function move(id, delta) {
    const key = String(id)
    const from = orderedIds.value.indexOf(key)
    const to = from + delta
    if (from < 0 || to < 0 || to >= orderedIds.value.length) return false
    orderedIds.value = reorderList(orderedIds.value, from, to)
    persist()
    return true
  }

  function reset() {
    orderedIds.value = defaults()
    persist()
  }

  const isCustomized = computed(() => orderedIds.value.join(',') !== defaults().join(','))

  return { orderedIds, draggingId, overId, startDrag, dragOver, endDrag, move, reset, isCustomized }
}
