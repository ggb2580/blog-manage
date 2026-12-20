import { ref, watch, onBeforeUnmount } from 'vue'

function prefersReducedMotion() {
  return (
    typeof window !== 'undefined' &&
    typeof window.matchMedia === 'function' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches
  )
}

/**
 * 数字滚动：数据就绪（包括命中预取缓存的首帧）时从当前值缓动到目标值，
 * 让统计数字有"刷出来"的加载感。只更新文本内容，不触发额外布局；
 * prefers-reduced-motion 下直接显示最终值。
 */
export function useCountUp(source, { duration = 900 } = {}) {
  const display = ref(0)
  let raf = null

  function stop() {
    if (raf && typeof cancelAnimationFrame === 'function') cancelAnimationFrame(raf)
    raf = null
  }

  function run(value) {
    stop()
    const n = Number(value)
    const to = Number.isFinite(n) ? n : 0
    if (prefersReducedMotion() || duration <= 0) {
      display.value = to
      return
    }
    const from = display.value
    if (from === to) return
    // 以首帧 rAF 时间戳为起点，避免与 performance.now() 的时基差导致进度为负
    let started = null
    const step = (now) => {
      if (started === null) started = now
      const p = Math.min(1, Math.max(0, (now - started) / duration))
      const eased = 1 - Math.pow(1 - p, 3)
      display.value = Math.round(from + (to - from) * eased)
      if (p < 1) {
        raf = requestAnimationFrame(step)
      } else {
        display.value = to
        raf = null
      }
    }
    raf = requestAnimationFrame(step)
  }

  watch(source, (v) => run(v), { immediate: true })
  onBeforeUnmount(stop)
  return display
}
