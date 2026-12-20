import { describe, it, expect } from 'vitest'
import {
  ADMIN_BASE,
  ADMIN_ROOT,
  LOGIN_PATH,
  DEFAULT_ADMIN_BASE,
  normalizeAdminBase,
  adminPath,
  isAdminPath,
  isLoginPath,
  isAdminLayoutPath,
  adminSubPath
} from '../router/adminPath'

describe('admin path obfuscation', () => {
  it('builds admin routes under the configured random base instead of /admin', () => {
    expect(ADMIN_BASE).toMatch(/^[A-Za-z0-9_-]+$/)
    expect(ADMIN_ROOT).toBe(`/${ADMIN_BASE}`)
    expect(LOGIN_PATH).toBe(`/${ADMIN_BASE}/login`)
    expect(ADMIN_ROOT).not.toBe('/admin')
    expect(LOGIN_PATH).not.toBe('/login')
    expect(adminPath()).toBe(ADMIN_ROOT)
    expect(adminPath('/')).toBe(ADMIN_ROOT)
    expect(adminPath('/articles')).toBe(`${ADMIN_ROOT}/articles`)
    expect(adminPath('settings')).toBe(`${ADMIN_ROOT}/settings`)
  })

  it('rejects characters that are invalid in a URL path and falls back to default', () => {
    // 用户示例里的 * & ^ 不能出现在 URL 路径里，配置成这种会回退默认值
    expect(normalizeAdminBase('3821jiwdwiebduhew2u298387282*&&^')).toBe(DEFAULT_ADMIN_BASE)
    expect(normalizeAdminBase('has space')).toBe(DEFAULT_ADMIN_BASE)
    expect(normalizeAdminBase('a/b')).toBe(DEFAULT_ADMIN_BASE)
    expect(normalizeAdminBase('')).toBe(DEFAULT_ADMIN_BASE)
    expect(normalizeAdminBase('/secret_01-x/')).toBe('secret_01-x')
  })

  it('recognises admin area paths and excludes login from the admin layout', () => {
    expect(isAdminPath(ADMIN_ROOT)).toBe(true)
    expect(isAdminPath(`${ADMIN_ROOT}/articles`)).toBe(true)
    expect(isAdminPath(LOGIN_PATH)).toBe(true)
    expect(isAdminPath('/admin')).toBe(false)
    expect(isAdminPath('/blog')).toBe(false)
    expect(isAdminPath(`${ADMIN_ROOT}Extra`)).toBe(false)

    expect(isLoginPath(LOGIN_PATH)).toBe(true)
    expect(isLoginPath(ADMIN_ROOT)).toBe(false)

    expect(isAdminLayoutPath(ADMIN_ROOT)).toBe(true)
    expect(isAdminLayoutPath(`${ADMIN_ROOT}/settings`)).toBe(true)
    expect(isAdminLayoutPath(LOGIN_PATH)).toBe(false)
    expect(isAdminLayoutPath('/')).toBe(false)
  })

  it('maps full paths back to inner admin sub paths', () => {
    expect(adminSubPath(ADMIN_ROOT)).toBe('')
    expect(adminSubPath(`${ADMIN_ROOT}/articles`)).toBe('/articles')
    expect(adminSubPath(`${ADMIN_ROOT}/articles/7/edit`)).toBe('/articles/7/edit')
    // 旧调用/测试直接传内部相对路径时保持原样
    expect(adminSubPath('/articles')).toBe('/articles')
    expect(adminSubPath('')).toBe('')
  })
})
