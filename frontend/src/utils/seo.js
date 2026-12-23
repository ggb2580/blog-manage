/**
 * 动态更新页面 SEO / 社交分享 meta。
 * 注意：SPA 由浏览器端注入，Google 可读取；若需百度等不执行 JS 的爬虫完整收录，
 * 后续应做服务端预渲染或 SSR，当前仅做轻量元信息补全。
 */
function setMetaContent(selector, content) {
  let el = document.querySelector(selector)
  if (!el) {
    el = document.createElement('meta')
    const nameMatch = /name="([^"]+)"/.exec(selector)
    const propMatch = /property="([^"]+)"/.exec(selector)
    if (propMatch) el.setAttribute('property', propMatch[1])
    else if (nameMatch) el.setAttribute('name', nameMatch[1])
    else return
    document.head.appendChild(el)
  }
  if (content) el.setAttribute('content', content)
  else el.removeAttribute('content')
}

export function updateSeoMeta({ title, description, image, url, type } = {}) {
  if (typeof document === 'undefined') return
  if (title !== undefined) {
    document.title = title
    setMetaContent('meta[property="og:title"]', title)
  }
  if (description !== undefined) {
    setMetaContent('meta[name="description"]', description)
    setMetaContent('meta[property="og:description"]', description)
  }
  if (image !== undefined) {
    setMetaContent('meta[property="og:image"]', image)
  }
  if (url !== undefined) {
    setMetaContent('meta[property="og:url"]', url)
  }
  if (type !== undefined) {
    setMetaContent('meta[property="og:type"]', type)
  }
}
