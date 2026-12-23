/** 优先使用 SEO 友好的 slug 永久链接，旧文章无 slug 时回退数字 ID 链接 */
export function articlePath(article) {
  if (!article) return '/'
  if (article.slug) return `/posts/${encodeURIComponent(article.slug)}`
  if (article.id != null) return `/articles/${article.id}`
  return '/'
}
