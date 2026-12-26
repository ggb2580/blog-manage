/** 上传文件校验（Dropzone 组件使用，独立导出便于单测） */

export function matchesAccept(file, accept) {
  const tokens = String(accept || '')
    .split(',')
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean)
  if (!tokens.length) return true
  const name = String(file?.name || '').toLowerCase()
  const type = String(file?.type || '').toLowerCase()
  return tokens.some((token) => {
    if (token.startsWith('.')) return name.endsWith(token)
    if (token.endsWith('/*')) return type.startsWith(token.slice(0, -1))
    return type === token
  })
}

export function validateFiles(fileList, { accept = '', maxSizeMb = 10 } = {}) {
  const accepted = []
  const rejected = []
  const maxBytes = Math.max(0.1, Number(maxSizeMb) || 10) * 1024 * 1024
  for (const file of Array.from(fileList || [])) {
    if (!file) continue
    if (!file.size) {
      rejected.push({ file, reason: '文件内容为空' })
    } else if (file.size > maxBytes) {
      rejected.push({ file, reason: `文件超过 ${maxSizeMb}MB 限制` })
    } else if (!matchesAccept(file, accept)) {
      rejected.push({ file, reason: '不支持的文件类型' })
    } else {
      accepted.push(file)
    }
  }
  return { accepted, rejected }
}

export function formatFileSize(bytes) {
  const n = Number(bytes) || 0
  if (n < 1024) return n + ' B'
  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB'
  return (n / 1024 / 1024).toFixed(1) + ' MB'
}
