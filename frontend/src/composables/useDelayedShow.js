import { ref, watch, onScopeDispose } from 'vue'

/**
 * 延迟显示加载占位：只有加载状态持续超过 delay 毫秒才返回 true。
 * 用于接口很快返回时避免骨架屏一闪而过（灰条闪现）。
 *
 * @param {import('vue').Ref<boolean> | (() => boolean)} loading 是否处于加载中
 * @param {number} delay 延迟毫秒数，默认 250ms
 * @returns {import('vue').Ref<boolean>} 是否展示骨架占位
 */
export function useDelayedShow(loading, delay = 250) {
  const show = ref(false)
  let timer = null

  const clear = () => {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  const stop = watch(
    loading,
    (isLoading) => {
      clear()
      if (isLoading) {
        timer = setTimeout(() => {
          timer = null
          show.value = true
        }, delay)
      } else {
        show.value = false
      }
    },
    { immediate: true }
  )

  onScopeDispose(() => {
    clear()
    stop()
  })

  return show
}
