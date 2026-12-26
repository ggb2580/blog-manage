/**
 * 轻量模糊匹配（cmdk 风格命令面板使用）
 * 返回分数，-1 表示不匹配；分数越高排序越靠前
 */
export function fuzzyScore(query, text) {
  const q = String(query ?? '').toLowerCase().trim()
  if (!q) return 0
  const t = String(text ?? '').toLowerCase()
  if (!t) return -1
  if (t === q) return 1000
  if (t.startsWith(q)) return 800 - Math.min(200, (t.length - q.length) * 0.5)
  const idx = t.indexOf(q)
  if (idx >= 0) return 600 - Math.min(200, idx * 2)

  // 子序列匹配：允许 "wz" 匹配 "文章管理"
  let qi = 0
  let score = 0
  let lastHit = -2
  for (let i = 0; i < t.length && qi < q.length; i++) {
    if (t[i] === q[qi]) {
      score += lastHit === i - 1 ? 6 : 2
      if (i === 0) score += 3
      lastHit = i
      qi++
    }
  }
  return qi === q.length ? score : -1
}

/** 按查询词筛选并排序命令列表（匹配 label / keywords / group） */
export function filterCommands(items, query) {
  const q = String(query ?? '').trim()
  if (!q) return items.map((item) => ({ item, score: 0 }))
  const results = []
  for (const item of items) {
    const fields = [item.label, item.group, ...(Array.isArray(item.keywords) ? item.keywords : [])]
    let best = -1
    for (let i = 0; i < fields.length; i++) {
      const score = fuzzyScore(q, fields[i])
      // 主标题命中权重更高
      const weighted = i === 0 ? score * 1.15 : score
      if (weighted > best) best = weighted
    }
    if (best >= 0) results.push({ item, score: best })
  }
  return results.sort((a, b) => b.score - a.score)
}
