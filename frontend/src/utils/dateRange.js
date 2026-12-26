/** 日期范围工具（DateRangePicker 使用，独立导出便于测试） */

export function toISODate(date) {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

export function parseISODate(value) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(String(value || ''))) return null
  const [y, m, d] = value.split('-').map(Number)
  const date = new Date(y, m - 1, d)
  if (date.getFullYear() !== y || date.getMonth() !== m - 1 || date.getDate() !== d) return null
  return date
}

export function addDays(date, amount) {
  const next = new Date(date.getFullYear(), date.getMonth(), date.getDate())
  next.setDate(next.getDate() + amount)
  return next
}

/** 生成 6 行 x 7 列的月历（周一为一周第一天），包含前后月补齐日期 */
export function buildMonthMatrix(year, month) {
  const first = new Date(year, month, 1)
  const offset = (first.getDay() + 6) % 7
  const start = addDays(first, -offset)
  const days = []
  for (let i = 0; i < 42; i++) {
    const date = addDays(start, i)
    days.push({
      iso: toISODate(date),
      day: date.getDate(),
      inMonth: date.getMonth() === month
    })
  }
  return days
}

export function formatRangeLabel(start, end) {
  if (!start) return '选择日期范围'
  if (!end || end === start) return start
  return `${start} 至 ${end}`
}

/** 生成快捷范围（今天 / 近 7 天 / 近 30 天 / 本月），以本地日期计算 */
export function presetRange(preset, now = new Date()) {
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate())
  if (preset === 'today') {
    const iso = toISODate(today)
    return { start: iso, end: iso }
  }
  if (preset === '7d') return { start: toISODate(addDays(today, -6)), end: toISODate(today) }
  if (preset === '30d') return { start: toISODate(addDays(today, -29)), end: toISODate(today) }
  if (preset === 'month') {
    return { start: toISODate(new Date(today.getFullYear(), today.getMonth(), 1)), end: toISODate(today) }
  }
  return { start: '', end: '' }
}
