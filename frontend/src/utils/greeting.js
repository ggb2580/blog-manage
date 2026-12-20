// 首页时钟问候语：按「开始时间」划分时段，文案与生效时间均可由后台配置
export const DEFAULT_GREETINGS = [
  { time: '00:00', text: '🌙 夜深了，早点休息' },
  { time: '06:00', text: '🌅 早上好，新的一天开始了' },
  { time: '09:00', text: '☀️ 上午好，保持好心情' },
  { time: '12:00', text: '🌤️ 中午好，记得吃午饭' },
  { time: '14:00', text: '🌇 下午好，加油工作' },
  { time: '18:00', text: '🌆 傍晚好，放松一下' },
  { time: '21:00', text: '🌙 夜深了，早点休息' }
]

// "HH:mm" -> 当天分钟数，非法值返回 null
export function parseTimeToMinutes(str) {
  const m = /^(\d{1,2}):(\d{1,2})$/.exec(String(str ?? '').trim())
  if (!m) return null
  const hours = Number(m[1])
  const minutes = Number(m[2])
  if (hours > 23 || minutes > 59) return null
  return hours * 60 + minutes
}

export function formatMinutes(total) {
  const m = ((Math.round(total) % 1440) + 1440) % 1440
  return `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`
}

/**
 * 清洗并按时段开始时间升序排序。
 * 兼容 JSON 字符串或数组；丢弃时间/文案非法的项；开始时间重复时保留最后一条。
 */
export function normalizeGreetings(raw) {
  let list = raw
  if (typeof raw === 'string') {
    try {
      list = JSON.parse(raw)
    } catch {
      return []
    }
  }
  if (!Array.isArray(list)) return []
  const slots = new Map()
  for (const item of list) {
    if (!item || typeof item !== 'object') continue
    const minutes = parseTimeToMinutes(item.time)
    const text = typeof item.text === 'string' ? item.text.trim() : ''
    if (minutes === null || !text) continue
    slots.set(minutes, { time: formatMinutes(minutes), text })
  }
  return [...slots.entries()].sort((a, b) => a[0] - b[0]).map(([, item]) => item)
}

/**
 * 返回某一时刻（当天分钟数）应显示的问候语。
 * 早于第一个时段时沿用最后一个时段（即最后一段跨午夜延续到次日第一段开始）。
 */
export function resolveGreeting(greetings, minutes) {
  const list = normalizeGreetings(greetings)
  if (!list.length) return ''
  let current = list[list.length - 1]
  for (const item of list) {
    const m = parseTimeToMinutes(item.time)
    if (m !== null && m <= minutes) current = item
    else break
  }
  return current.text
}
