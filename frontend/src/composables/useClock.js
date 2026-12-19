import { ref, computed, onMounted, onBeforeUnmount } from 'vue'

const SITE_CREATED = new Date('2025-01-01')
const WEEKDAYS = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']

function pad(n) {
  return String(n).padStart(2, '0')
}

function greetingFor(hour) {
  if (hour < 6) return '🌙 夜深了，早点休息'
  if (hour < 9) return '🌅 早上好，新的一天开始了'
  if (hour < 12) return '☀️ 上午好，保持好心情'
  if (hour < 14) return '🌤️ 中午好，记得吃午饭'
  if (hour < 18) return '🌇 下午好，加油工作'
  if (hour < 21) return '🌆 傍晚好，放松一下'
  return '🌙 夜深了，早点休息'
}

/**
 * 统一的时钟与站点运行天数逻辑。
 * Home 与 BlogLayout 共用，避免两处重复实现。
 */
export function useClock() {
  const clockStr = ref('')
  const dateStr = ref('')
  const greeting = ref('')

  const runDays = computed(() =>
    Math.floor((Date.now() - SITE_CREATED.getTime()) / (1000 * 60 * 60 * 24))
  )

  function updateClock() {
    const now = new Date()
    clockStr.value = `${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
    dateStr.value = `${now.getFullYear()}年${now.getMonth() + 1}月${now.getDate()}日 ${WEEKDAYS[now.getDay()]}`
    greeting.value = greetingFor(now.getHours())
  }

  let timer = null
  onMounted(() => {
    updateClock()
    timer = setInterval(updateClock, 1000)
  })
  onBeforeUnmount(() => {
    if (timer) clearInterval(timer)
  })

  return { clockStr, dateStr, greeting, runDays }
}
