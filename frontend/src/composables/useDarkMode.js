import { ref } from 'vue'

const isDark = ref(false)
let initialized = false
let switching = false

function applyAttr(dark) {
  const el = document.documentElement
  if (dark) {
    el.setAttribute('data-theme', 'dark')
    el.classList.add('dark')
    el.classList.remove('light')
  } else {
    el.removeAttribute('data-theme')
    el.classList.remove('dark')
    el.classList.add('light')
  }
  const meta = document.querySelector('meta[name="theme-color"]')
  if (meta) meta.setAttribute('content', dark ? '#09090b' : '#f7f7f8')
}

function apply(dark) {
  isDark.value = dark
  applyAttr(dark)
  try { localStorage.setItem('theme', dark ? 'dark' : 'light') } catch { /* 隐私模式忽略 */ }
}

function setOrigin(origin) {
  const el = document.documentElement
  if (origin && typeof origin.clientX === 'number' && (origin.clientX || origin.clientY)) {
    el.style.setProperty('--vt-x', `${origin.clientX}px`)
    el.style.setProperty('--vt-y', `${origin.clientY}px`)
    const r = Math.hypot(
      Math.max(origin.clientX, window.innerWidth - origin.clientX),
      Math.max(origin.clientY, window.innerHeight - origin.clientY)
    )
    el.style.setProperty('--vt-r', `${Math.ceil(r)}px`)
  } else {
    el.style.removeProperty('--vt-x')
    el.style.removeProperty('--vt-y')
    el.style.setProperty('--vt-r', `${Math.ceil(Math.hypot(window.innerWidth, window.innerHeight) / 2)}px`)
  }
}

// 切换主题：支持 View Transitions 的浏览器做圆形扩散过渡，其余浏览器用短暂全局过渡兜底
function transition(mutate, origin) {
  const el = document.documentElement
  const reduce = typeof window.matchMedia === 'function'
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduce || switching) { mutate(); return }
  if (typeof document.startViewTransition === 'function') {
    switching = true
    setOrigin(origin)
    try {
      const vt = document.startViewTransition(() => mutate())
      const done = () => { switching = false }
      vt.finished.then(done, done)
    } catch {
      switching = false
      mutate()
    }
    return
  }
  el.classList.add('theme-switching')
  mutate()
  window.setTimeout(() => el.classList.remove('theme-switching'), 320)
}

export function useDarkMode() {
  function init() {
    if (initialized) return
    initialized = true
    const el = document.documentElement
    let dark
    try {
      const saved = localStorage.getItem('theme')
      if (saved === 'dark' || saved === 'light') dark = saved === 'dark'
      else if (el.hasAttribute('data-theme')) dark = el.getAttribute('data-theme') === 'dark'
      else dark = window.matchMedia('(prefers-color-scheme: dark)').matches
    } catch {
      dark = el.getAttribute('data-theme') === 'dark'
    }
    isDark.value = dark
    applyAttr(dark)
  }

  function enable(origin) {
    transition(() => apply(true), origin)
  }

  function disable(origin) {
    transition(() => apply(false), origin)
  }

  function toggle(origin) {
    if (isDark.value) disable(origin)
    else enable(origin)
  }

  return { isDark, init, toggle, enable, disable }
}
