import request from './request'
import { getAdminArticles, getAdminArticle } from './article'
import { getAdminComments } from './comment'
import { getSiteSettings } from './settings'
import { getCategoriesCached, getTagsCached } from './content'
import { peekCache, cachedLoad } from './contentCache'
import { adminSubPath } from '../router/adminPath'

/**
 * 后台管理数据的轻量内存缓存（与前台 contentCache 共用）：
 * 路由守卫/菜单悬停时先取好目标页首屏数据，页面组件 setup 里同步读取缓存首帧直接渲染，
 * 不再出现「先空表/加载中 → 数据突然填充」的闪烁。
 * 后台任何写操作成功后请求拦截器会统一清空缓存，保证看到最新数据。
 */
const ADMIN_TTL = 30 * 1000

function paramKey(params = {}) {
  return Object.keys(params)
    .filter((k) => params[k] !== undefined && params[k] !== null && params[k] !== '')
    .sort()
    .map((k) => `${k}=${params[k]}`)
    .join('&')
}

function safeDecode(s) {
  try { return decodeURIComponent(s) } catch (_) { return s }
}

/* ---------------- 仪表盘 ---------------- */
export function peekAdminDashboard() {
  return peekCache('admin:dashboard', ADMIN_TTL)
}
export function getAdminDashboardCached() {
  return cachedLoad('admin:dashboard', () => request.get('/api/admin/dashboard'), ADMIN_TTL)
}

/* ---------------- 文章列表 ---------------- */
export function adminArticlesKey(params = {}) {
  return 'admin:articles:' + paramKey({ page: 1, size: 10, ...params })
}
export function peekAdminArticles(params = {}) {
  return peekCache(adminArticlesKey(params), ADMIN_TTL)
}
export function getAdminArticlesCached(params = {}) {
  const p = { page: 1, size: 10, ...params }
  return cachedLoad(adminArticlesKey(p), () => getAdminArticles(p), ADMIN_TTL)
}

/* ---------------- 文章编辑 ---------------- */
export function peekAdminArticle(id) {
  return peekCache('admin:article:' + id, ADMIN_TTL)
}
export function getAdminArticleCached(id) {
  return cachedLoad('admin:article:' + id, () => getAdminArticle(id), ADMIN_TTL)
}

/* ---------------- 评论管理 ---------------- */
export function adminCommentsKey(params = {}) {
  return 'admin:comments:' + paramKey({ page: 1, size: 20, ...params })
}
export function peekAdminComments(params = {}) {
  return peekCache(adminCommentsKey(params), ADMIN_TTL)
}
export function getAdminCommentsCached(params = {}) {
  const p = { page: 1, size: 20, ...params }
  return cachedLoad(adminCommentsKey(p), () => getAdminComments(p), ADMIN_TTL)
}

/* ---------------- 访问数据 ---------------- */
export function adminAccessKey(kind, params = {}) {
  if (kind === 'stats') return 'admin:access:stats'
  if (kind === 'analytics') {
    const key = paramKey(params)
    return 'admin:access:analytics' + (key ? ':' + key : '')
  }
  return `admin:access:${kind}:` + paramKey({ page: 1, size: 20, ...params })
}
export function peekAdminAccess(kind, params = {}) {
  return peekCache(adminAccessKey(kind, params), ADMIN_TTL)
}
export function getAdminAccessCached(kind, params = {}) {
  const q = kind === 'stats' ? {} : kind === 'analytics' ? { ...params } : { page: 1, size: 20, ...params }
  const hasQuery = Object.keys(q).length > 0
  return cachedLoad(
    adminAccessKey(kind, params),
    () => request.get(`/api/admin/access/${kind}`, hasQuery ? { params: q } : undefined),
    ADMIN_TTL
  )
}

/* ---------------- 站点设置（后台） ---------------- */
export function peekAdminSiteSettings() {
  return peekCache('admin:site-settings', ADMIN_TTL)
}
export function getAdminSiteSettingsCached() {
  return cachedLoad('admin:site-settings', () => getSiteSettings(), ADMIN_TTL)
}

/**
 * 按后台路由路径预取首屏数据（路由守卫与后台菜单悬停共用）。
 * 返回 Promise，失败不抛出（由 allSettled 兜底）。
 */
export function prefetchAdminPathData(path) {
  // 兼容带随机前缀的完整路径（/<ADMIN_BASE>/articles）与后台内部相对路径（/articles）
  const p = adminSubPath(path)
  const tasks = []
  if (p === '') {
    tasks.push(getAdminDashboardCached())
  } else if (p === '/articles') {
    tasks.push(getAdminArticlesCached({ page: 1, size: 10 }))
  } else if (p === '/articles/new') {
    tasks.push(getCategoriesCached(), getTagsCached())
  } else if (p === '/categories') {
    tasks.push(getCategoriesCached())
  } else if (p === '/tags') {
    tasks.push(getTagsCached())
  } else if (p === '/comments') {
    tasks.push(getAdminCommentsCached({ page: 1, size: 20 }))
  } else if (p === '/access') {
    tasks.push(
      getAdminAccessCached('stats'),
      getAdminAccessCached('analytics'),
      getAdminAccessCached('login-logs', { page: 1, size: 20 }),
      getAdminAccessCached('visit-logs', { page: 1, size: 20 })
    )
  } else if (p === '/settings') {
    tasks.push(getAdminSiteSettingsCached())
  } else {
    const m = /^\/articles\/([^/]+)\/edit$/.exec(p)
    if (m) {
      tasks.push(
        getCategoriesCached(),
        getTagsCached(),
        getAdminArticleCached(safeDecode(m[1]))
      )
    }
  }
  return Promise.allSettled(tasks)
}
