/**
 * 估算阅读时长
 * @param {string} text - 文章文本（纯文本，不含 HTML/Markdown 标记）
 * @returns {number} 分钟数（至少 1）
 */
export function estimateReadingTime(text) {
  if (!text) return 1
  // 统计中文字符
  const cnChars = (text.match(/[一-鿿㐀-䶿豈-﫿]/g) || []).length
  // 统计英文单词（去掉中文后的纯英文部分）
  const enText = text.replace(/[一-鿿㐀-䶿豈-﫿]/g, ' ')
  const enWords = enText.split(/\s+/).filter(Boolean).length
  // 总阅读量：中文 400 字/分钟，英文 200 词/分钟
  const totalMinutes = cnChars / 400 + enWords / 200
  return Math.max(1, Math.ceil(totalMinutes))
}

/**
 * 从 Markdown 文本中提取纯文本（去掉标记符号）
 */
export function stripMarkdown(md) {
  if (!md) return ''
  return md
    .replace(/#{1,6}\s+/g, '')       // 标题
    .replace(/\*\*(.+?)\*\*/g, '$1')  // 粗体
    .replace(/\*(.+?)\*/g, '$1')       // 斜体
    .replace(/`{1,3}[^`]*`{1,3}/g, '') // 行内代码
    .replace(/```[\s\S]*?```/g, '')    // 代码块
    .replace(/!\[.*?\]\(.*?\)/g, '')   // 图片
    .replace(/\[([^\]]+)\]\(.*?\)/g, '$1') // 链接
    .replace(/[>|\\\-_]/g, '')         // 其他标记
    .replace(/\n+/g, ' ')             // 换行
    .trim()
}
