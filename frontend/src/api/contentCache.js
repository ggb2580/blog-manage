/**
 * 前台公开数据的轻量内存缓存：
 * 页面空闲时预取菜单页数据，点击菜单时组件用同步读取的缓存首帧直接渲染完整内容，
 * 不再出现「先空页/骨架、几十毫秒后内容突然出现」的闪烁。
 * 后台保存/删除数据后由请求拦截器统一失效。
 */
const DEFAULT_TTL = 60 * 1000

const cache = new Map() // key -> { data, ts }
const inflight = new Map() // key -> Promise

/** 同步读取缓存，过期或不存在返回 undefined */
export function peekCache(key, ttl = DEFAULT_TTL) {
  const hit = cache.get(key)
  if (!hit) return undefined
  if (Date.now() - hit.ts > ttl) {
    cache.delete(key)
    return undefined
  }
  return hit.data
}

/** 读取缓存，没有则请求并写入缓存；同一 key 的并发请求会合并 */
export function cachedLoad(key, fetcher, ttl = DEFAULT_TTL) {
  const hit = peekCache(key, ttl)
  if (hit !== undefined) return Promise.resolve({ code: 200, data: hit })
  if (inflight.has(key)) return inflight.get(key)
  const p = Promise.resolve()
    .then(fetcher)
    .then((res) => {
      if (res && res.code === 200 && res.data !== undefined) {
        cache.set(key, { data: res.data, ts: Date.now() })
      }
      return res
    })
    .finally(() => {
      inflight.delete(key)
    })
  inflight.set(key, p)
  return p
}

/** 清空全部前台数据缓存（后台有写操作时调用） */
export function invalidateContentCache() {
  cache.clear()
  inflight.clear()
}
