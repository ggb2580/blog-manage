import { describe, it, expect, beforeEach, vi } from 'vitest'

vi.mock('../api/request', () => ({
  default: { get: vi.fn() }
}))

import request from '../api/request'
import {
  peekAdminArticles,
  getAdminArticlesCached,
  prefetchAdminPathData
} from '../api/adminData'
import { invalidateContentCache } from '../api/contentCache'
import { adminPath } from '../router/adminPath'

describe('admin data cache', () => {
  beforeEach(() => {
    invalidateContentCache()
    vi.clearAllMocks()
  })

  it('prefetches article list and exposes it synchronously via peek', async () => {
    request.get.mockResolvedValue({ code: 200, data: { records: [{ id: 1 }], total: 1 } })
    expect(peekAdminArticles({ page: 1, size: 10 })).toBeUndefined()

    const results = await prefetchAdminPathData(adminPath('/articles'))
    expect(results[0].status).toBe('fulfilled')
    expect(request.get).toHaveBeenCalledTimes(1)
    expect(request.get.mock.calls[0][0]).toBe('/api/admin/articles')
    expect(request.get.mock.calls[0][1]).toEqual({ params: { page: 1, size: 10 } })
    expect(peekAdminArticles({ page: 1, size: 10 })).toEqual({ records: [{ id: 1 }], total: 1 })

    // 再次读取命中缓存，不再发请求
    await getAdminArticlesCached({ page: 1, size: 10 })
    expect(request.get).toHaveBeenCalledTimes(1)
  })

  it('refetches after cache invalidation (admin write)', async () => {
    request.get.mockResolvedValue({ code: 200, data: { records: [], total: 0 } })
    await getAdminArticlesCached({ page: 1, size: 10 })
    invalidateContentCache()
    expect(peekAdminArticles({ page: 1, size: 10 })).toBeUndefined()
    await getAdminArticlesCached({ page: 1, size: 10 })
    expect(request.get).toHaveBeenCalledTimes(2)
  })

  it('prefetches access page stats, analytics and both logs in parallel', async () => {
    request.get.mockResolvedValue({ code: 200, data: {} })
    await prefetchAdminPathData(adminPath('/access'))
    expect(request.get).toHaveBeenCalledTimes(4)
    expect(request.get.mock.calls.map(c => c[0])).toEqual([
      '/api/admin/access/stats',
      '/api/admin/access/analytics',
      '/api/admin/access/login-logs',
      '/api/admin/access/visit-logs'
    ])
  })
})
