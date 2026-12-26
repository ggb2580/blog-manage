/**
 * 数字格式化工具（NumberFlow 组件使用，独立导出便于单测）
 */
export function formatNumber(value, { decimals = 0, separator = ',' } = {}) {
  const n = Number(value)
  if (!Number.isFinite(n)) return '0'
  const safeDecimals = Math.max(0, Math.min(10, Number(decimals) || 0))
  const fixed = Math.abs(n).toFixed(safeDecimals)
  let [intPart, fracPart] = fixed.split('.')
  if (separator) intPart = intPart.replace(/\B(?=(\d{3})+(?!\d))/g, separator)
  const sign = n < 0 && Number(fixed) !== 0 ? '-' : ''
  return sign + intPart + (fracPart ? '.' + fracPart : '')
}

/** 把格式化后的文本拆成字符数组（按码点拆分，后续按"从右往左的位置"作为动画列 key） */
export function toFlowChars(text) {
  return Array.from(String(text ?? ''))
}
