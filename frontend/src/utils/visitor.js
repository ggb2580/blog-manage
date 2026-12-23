const VISITOR_KEY = 'blog-visitor-id'

/** 生成并持久化匿名访客 UUID，用于点赞/收藏去重（无需登录） */
export function getVisitorId() {
  try {
    let id = localStorage.getItem(VISITOR_KEY)
    if (id && /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(id)) return id
    id = typeof crypto !== 'undefined' && crypto.randomUUID
      ? crypto.randomUUID()
      : 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
          const r = (Math.random() * 16) | 0
          return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16)
        })
    localStorage.setItem(VISITOR_KEY, id)
    return id
  } catch {
    return '00000000-0000-4000-8000-000000000000'
  }
}
