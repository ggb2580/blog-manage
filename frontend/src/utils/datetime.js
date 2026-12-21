/**
 * 把后端返回的 ISO 时间字符串（2026-05-13T22:50:17）格式化成易读文本。
 * 识别失败时退化为把 T 换成空格，不抛错。
 */
export function formatDateTime(value, { seconds = true } = {}) {
  if (value === null || value === undefined || value === '') return '-'
  const s = String(value).trim()
  const m = /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2}))?/.exec(s)
  if (!m) return s.replace('T', ' ')
  const base = `${m[1]}-${m[2]}-${m[3]} ${m[4]}:${m[5]}`
  return seconds && m[6] ? `${base}:${m[6]}` : base
}
