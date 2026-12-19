import { getArticles, getArticle, getRelatedArticles } from './article'
import { getCategories } from './category'
import { getTags } from './tag'
import { peekCache, cachedLoad } from './contentCache'

/**
 * 前台公开数据入口（带缓存与预取）：
 * - peekXxx：同步读取，组件 setup 时用它在首帧直接渲染；
 * - getXxx：缓存命中直接返回，否则请求接口并写入缓存。
 */

export function articlesKey(params = {}) {
  const p = { page: 1, size: 10, ...params }
  return (
    'articles:' +
    Object.keys(p)
      .filter((k) => p[k] !== undefined && p[k] !== null && p[k] !== '')
      .sort()
      .map((k) => `${k}=${p[k]}`)
      .join('&')
  )
}

export function peekArticles(params) {
  return peekCache(articlesKey(params))
}

export function getArticlesCached(params = {}) {
  return cachedLoad(articlesKey(params), () => getArticles(params))
}

export function peekCategories() {
  return peekCache('categories')
}

export function getCategoriesCached() {
  return cachedLoad('categories', () => getCategories())
}

export function peekTags() {
  return peekCache('tags')
}

export function getTagsCached() {
  return cachedLoad('tags', () => getTags())
}

export function peekArticle(id) {
  return peekCache('article:' + id)
}

export function getArticleCached(id) {
  return cachedLoad('article:' + id, () => getArticle(id))
}

export function peekRelated(id) {
  return peekCache('related:' + id)
}

export function getRelatedCached(id) {
  return cachedLoad('related:' + id, () => getRelatedArticles(id))
}

/**
 * 按路由路径预取首屏数据（路由守卫与菜单悬停共用）：
 * 进入页面前数据已就绪，页面组件首帧直接渲染完整内容。
 */
export function prefetchPathData(path) {
  if (path === '/blog') return getArticlesCached({ page: 1, size: 10 })
  if (path === '/archives') return getArticlesCached({ page: 1, size: 999 })
  if (path === '/categories') return getCategoriesCached()
  if (path === '/tags') return getTagsCached()
  const m = /^\/articles\/([^/]+)$/.exec(path || '')
  if (m) {
    const id = m[1]
    return Promise.allSettled([getArticleCached(id), getRelatedCached(id)])
  }
  return Promise.resolve()
}

/** 预取导航菜单页面所需数据：博客第 1 页、归档全量、分类、标签 */
export function prefetchNavData() {
  return Promise.allSettled([
    getArticlesCached({ page: 1, size: 10 }),
    getArticlesCached({ page: 1, size: 999 }),
    getCategoriesCached(),
    getTagsCached()
  ])
}
