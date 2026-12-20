/**
 * 后台入口路径（可配置的随机路径）。
 *
 * 前台通过 VITE_ADMIN_PATH 配置一串随机字符作为后台前缀，替代原来的 /admin、/login，
 * 避免被人一眼猜到后台地址。注意：这属于「隐藏入口」的混淆手段，不是安全边界——
 * 前端代码里仍会包含该路径，真正的访问控制由后端 JWT 鉴权负责。
 *
 * 限制：只允许字母、数字、下划线、连字符（URL 路径里不能直接出现 * & ^ 等保留/非法字符），
 * 配置为空或包含非法字符时回退到默认值，避免生成不可访问的路径。
 */
export const DEFAULT_ADMIN_BASE = 'k9x2m7q4w8z3p6d1'

export function normalizeAdminBase(raw) {
  const s = String(raw == null ? '' : raw).trim().replace(/^\/+|\/+$/g, '')
  if (!s) return DEFAULT_ADMIN_BASE
  return /^[A-Za-z0-9_-]+$/.test(s) ? s : DEFAULT_ADMIN_BASE
}

export const ADMIN_BASE = normalizeAdminBase(import.meta.env.VITE_ADMIN_PATH)
/** 后台根路径，例如 /k9x2m7q4w8z3p6d1 */
export const ADMIN_ROOT = `/${ADMIN_BASE}`
/** 后台登录页路径，例如 /k9x2m7q4w8z3p6d1/login */
export const LOGIN_PATH = `${ADMIN_ROOT}/login`

/** 拼接后台内部路径：adminPath() → 仪表盘，adminPath('/articles') → 文章管理 */
export function adminPath(sub = '') {
  const s = String(sub || '')
  if (!s || s === '/') return ADMIN_ROOT
  return `${ADMIN_ROOT}${s.startsWith('/') ? s : `/${s}`}`
}

/** 是否属于后台区域（包含登录页） */
export function isAdminPath(path) {
  const p = path || ''
  return p === ADMIN_ROOT || p.startsWith(`${ADMIN_ROOT}/`)
}

/** 是否为后台登录页 */
export function isLoginPath(path) {
  return (path || '') === LOGIN_PATH
}

/** 是否为后台主界面（不含登录页），用于挂 admin-theme 与后台预取 */
export function isAdminLayoutPath(path) {
  return isAdminPath(path) && !isLoginPath(path)
}

/**
 * 把完整路径还原成后台内部相对路径：'' / '/articles' / '/articles/1/edit'
 * 传进来的若本来就是内部相对路径（如测试或旧调用），原样返回。
 */
export function adminSubPath(path) {
  const p = path || ''
  if (p === ADMIN_ROOT || p === '/') return ''
  if (p.startsWith(`${ADMIN_ROOT}/`)) return p.slice(ADMIN_ROOT.length)
  return p
}
