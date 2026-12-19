/**
 * 在浏览器空闲时提前加载前台路由对应的页面代码（chunk），
 * 第一次点击菜单时无需再等待页面模块下载/编译，避免切换瞬间的空白或卡顿。
 * 只预热公开页面，不加载后台路由，避免普通访客下载无用的后台代码。
 */
/**
 * 预加载某个路径对应的路由组件代码（chunk）。
 * 菜单悬停、路由守卫中调用：与数据预取并行，点击后无需再等页面模块下载/编译。
 */
export function preloadPathComponents(router, path) {
  try {
    const resolved = router.resolve(path)
    resolved.matched.forEach((record) => {
      const components = record.components || {}
      Object.values(components).forEach((comp) => {
        if (typeof comp === 'function') {
          const p = comp()
          if (p && typeof p.catch === 'function') p.catch(() => {})
        }
      })
    })
  } catch (_) {
    /* 预加载失败不影响正常导航 */
  }
}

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
