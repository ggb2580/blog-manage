import { ref, watch, onBeforeUnmount } from 'vue'

/**
 * 搜索输入防抖：输入停止 delay 毫秒后触发回调；
 * 回车/清空/重置筛选时调用 cancel() 取消待执行的防抖，避免重复请求。
 */
export function useDebouncedRef(initial = '', delay = 350, onDebounce) {
  const value = ref(initial)
  let timer = null

  function cancel() {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  watch(value, () => {
    cancel()
    timer = setTimeout(() => {
      timer = null
      onDebounce?.()
    }, delay)
  })

  onBeforeUnmount(cancel)

  return { value, cancel }
}
