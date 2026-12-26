import { describe, it, expect } from 'vitest'
import { describeOperation } from '../utils/operationAction'

describe('describeOperation', () => {
  it('maps known admin endpoints to readable labels', () => {
    expect(describeOperation('POST /api/admin/comments/3/reply').label).toBe('回复评论')
    expect(describeOperation('DELETE /api/admin/articles/18').label).toBe('文章移入回收站')
    expect(describeOperation('POST /api/admin/articles/batch').label).toBe('批量操作文章')
    expect(describeOperation('PUT /api/admin/site-settings').label).toBe('保存系统设置')
    expect(describeOperation('POST /api/auth/login').label).toBe('登录后台')
    expect(describeOperation('POST /api/admin/upload/image').label).toBe('上传图片')
  })

  it('keeps raw action as secondary info', () => {
    const res = describeOperation('DELETE /api/admin/media/9')
    expect(res).toEqual({ label: '删除素材', raw: 'DELETE /api/admin/media/9' })
  })

  it('falls back to method + path for unknown endpoints', () => {
    expect(describeOperation('POST /api/admin/something/1').label).toBe('提交 /api/admin/something/1')
    expect(describeOperation('').label).toBe('未知操作')
    expect(describeOperation(null).label).toBe('未知操作')
  })
})
