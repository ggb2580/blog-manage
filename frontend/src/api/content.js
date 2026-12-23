import { getArticles, getArticle, getRelatedArticles } from './article'
import { getCategories } from './category'
import { getTags } from './tag'
import { getStats } from './stats'
import request from './request'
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

export function peekStats() {
  return peekCache('stats')
}

export function getStatsCached() {
  return cachedLoad('stats', () => getStats())
}

export function peekRelated(id) {
  return peekCache('related:' + id)
}

export function getRelatedCached(id) {
  return cachedLoad('related:' + id, () => getRelatedArticles(id))
}

/** 分类详情（分类信息 + 该分类下文章），按 slug 缓存；文章列表复用 getArticlesCached */
export function peekCategoryDetail(slug) {
  return peekCache('category:' + slug)
}

export function getCategoryDetailCached(slug) {
  return cachedLoad('category:' + slug, async () => {
    const catRes = await getCategoriesCached()
    const category = (catRes.data || []).find(c => c.slug === slug) || null
    if (!category) return { code: 200, data: { category: null, articles: [] } }
    const artRes = await getArticlesCached({ categoryId: category.id, page: 1, size: 50 })
    return { code: 200, data: { category, articles: artRes.data?.records || [] } }
  })
}

/** 标签详情（标签信息 + 该标签下文章），按 slug 缓存 */
export function peekTagDetail(slug) {
  return peekCache('tag:' + slug)
}

export function getTagDetailCached(slug) {
  return cachedLoad('tag:' + slug, async () => {
    const tagRes = await getTagsCached()
    const tag = (tagRes.data || []).find(t => t.slug === slug) || null
    if (!tag) return { code: 200, data: { tag: null, articles: [] } }
    const artRes = await getArticlesCached({ tagId: tag.id, page: 1, size: 50 })
    return { code: 200, data: { tag, articles: artRes.data?.records || [] } }
  })
}

/**
 * 按路由路径预取首屏数据（路由守卫与菜单悬停共用）：
 * 进入页面前数据已就绪，页面组件首帧直接渲染完整内容。
 */
export function prefetchPathData(path) {
  if (path === '/') return Promise.allSettled([getArticlesCached({ page: 1, size: 1 }), getStatsCached()])
  if (path === '/blog') return getArticlesCached({ page: 1, size: 10 })
  if (path === '/archives') return getArticlesCached({ page: 1, size: 999 })
  if (path === '/categories') return Promise.allSettled([getCategoriesCached(), getArticlesCached({ page: 1, size: 999 })])
  if (path === '/tags') return Promise.allSettled([getTagsCached(), getArticlesCached({ page: 1, size: 999 })])
  const m = /^\/(?:articles|posts)\/([^/]+)$/.exec(path || '')
  if (m) {
    const key = m[1]
    return Promise.allSettled([getArticleCached(key).then(res => {
      if (res?.data?.id) return getRelatedCached(res.data.id)
    })])
  }
  const cm = /^\/categories\/([^/]+)$/.exec(path || '')
  if (cm) return getCategoryDetailCached(safeDecode(cm[1]))
  const tm = /^\/tags\/([^/]+)$/.exec(path || '')
  if (tm) return getTagDetailCached(safeDecode(tm[1]))
  return Promise.resolve()
}

function safeDecode(s) {
  try { return decodeURIComponent(s) } catch (_) { return s }
}

/** 搜索结果缓存：按关键词缓存，热门标签来回切换时命中缓存即时渲染，避免每次都空一帧 */
export function searchKey(keyword) {
  return 'search:' + String(keyword || '').trim().toLowerCase()
}
export function peekSearch(keyword) {
  return peekCache(searchKey(keyword))
}
export function getSearchCached(keyword) {
  return cachedLoad(searchKey(keyword), () => request.get('/api/search', { params: { keyword } }))
}

/** 预取导航菜单页面所需数据：首页统计、博客第 1 页、归档全量、分类、标签 */
export function prefetchNavData() {
  return Promise.allSettled([
    getArticlesCached({ page: 1, size: 1 }),
    getStatsCached(),
    getArticlesCached({ page: 1, size: 10 }),
    getArticlesCached({ page: 1, size: 999 }),
    getCategoriesCached(),
    getTagsCached()
  ])
}
