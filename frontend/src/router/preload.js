/**
 * 在浏览器空闲时提前加载前台路由对应的页面代码（chunk），
 * 第一次点击菜单时无需再等待页面模块下载/编译，避免切换瞬间的空白或卡顿。
 * 只预热公开页面，不加载后台路由，避免普通访客下载无用的后台代码。
 */
export function preloadPublicRoutes(router) {
  const run = () => {
    router.getRoutes().forEach((record) => {
      if (record.meta?.requiresAuth) return
      const path = record.path || ''
      if (path.startsWith('/admin')) return
      const components = record.components || {}
      Object.values(components).forEach((comp) => {
        if (typeof comp === 'function') {
          try {
            const p = comp()
            if (p && typeof p.catch === 'function') p.catch(() => {})
          } catch (_) {
            /* 预加载失败不影响正常使用 */
          }
        }
      })
    })
  }

  if (typeof window.requestIdleCallback === 'function') {
    window.requestIdleCallback(run, { timeout: 3000 })
  } else {
    setTimeout(run, 1200)
  }
}
