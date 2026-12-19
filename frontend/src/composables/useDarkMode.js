import { ref } from 'vue'

const isDark = ref(false)

export function useDarkMode() {
  function init() {
    const saved = localStorage.getItem('theme')
    if (saved === 'dark') {
      enable()
    } else if (saved === 'light') {
      disable()
    } else if (window.matchMedia('(prefers-color-scheme: dark)').matches) {
      enable()
    }
  }

  function enable() {
    isDark.value = true
    document.documentElement.setAttribute('data-theme', 'dark')
    document.documentElement.classList.add('dark')
    localStorage.setItem('theme', 'dark')
  }

  function disable() {
    isDark.value = false
    document.documentElement.removeAttribute('data-theme')
    document.documentElement.classList.remove('dark')
    localStorage.setItem('theme', 'light')
  }

  function toggle() {
    if (isDark.value) disable()
    else enable()
  }

  return { isDark, init, toggle }
}
