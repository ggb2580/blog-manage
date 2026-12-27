import { createRouter, createWebHistory } from 'vue-router'
import { useSiteStore } from '../stores/site'
import { prefetchPathData } from '../api/content'
import { prefetchAdminPathData } from '../api/adminData'
import { preloadPathComponents } from './preload'
import { updateSeoMeta } from '../utils/seo'
import {
  ADMIN_ROOT,
  LOGIN_PATH,
  adminSubPath,
  isAdminLayoutPath,
  isAdminPath
} from './adminPath'

const routes = [
  // Blog routes (wrapped in BlogLayout)
  {
    path: '/',
    component: () => import('../components/blog/BlogLayout.vue'),
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('../views/blog/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'blog',
        name: 'BlogArticles',
        component: () => import('../views/blog/BlogArticles.vue'),
        meta: { title: '博客' }
      },
      {
        path: 'articles/:id',
        name: 'ArticleDetail',
        component: () => import('../views/blog/ArticleDetail.vue'),
        meta: { title: '文章详情' }
      },
      {
        path: 'posts/:slug',
        name: 'ArticleBySlug',
        component: () => import('../views/blog/ArticleDetail.vue'),
        meta: { title: '文章详情' }
      },
      {
        path: 'categories',
        name: 'Categories',
        component: () => import('../views/blog/Categories.vue'),
        meta: { title: '分类' }
      },
      {
        path: 'categories/:slug',
        name: 'CategoryDetail',
        component: () => import('../views/blog/CategoryDetail.vue'),
        meta: { title: '分类文章' }
      },
      {
        path: 'tags',
        name: 'Tags',
        component: () => import('../views/blog/Tags.vue'),
        meta: { title: '标签' }
      },
      {
        path: 'tags/:slug',
        name: 'TagDetail',
        component: () => import('../views/blog/TagDetail.vue'),
        meta: { title: '标签文章' }
      },
      {
        path: 'archives',
        name: 'Archives',
        component: () => import('../views/blog/Archives.vue'),
        meta: { title: '归档' }
      },
      {
        path: 'about',
        name: 'About',
        component: () => import('../views/blog/About.vue'),
        meta: { title: '关于' }
      },
      {
        path: 'search',
        name: 'Search',
        component: () => import('../views/blog/Search.vue'),
        meta: { title: '搜索' }
      },
      {
        path: 'guestbook',
        name: 'Guestbook',
        component: () => import('../views/blog/Guestbook.vue'),
        meta: { title: '留言板' }
      },
      {
        path: 'links',
        name: 'Links',
        component: () => import('../views/blog/Links.vue'),
        meta: { title: '友情链接' }
      }
    ]
  },
  // 后台与登录页使用随机前缀（VITE_ADMIN_PATH），不再暴露 /admin、/login
  {
    path: LOGIN_PATH,
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: ADMIN_ROOT,
    component: () => import('../views/admin/Layout.vue'),
    meta: { title: '管理后台', requiresAuth: true },
    children: [
      {
        path: '',
        name: 'Dashboard',
        component: () => import('../views/admin/Dashboard.vue'),
        meta: { title: '仪表盘' }
      },
      {
        path: 'articles',
        name: 'ArticleList',
        component: () => import('../views/admin/ArticleList.vue'),
        meta: { title: '文章管理' }
      },
      {
        path: 'articles/new',
        name: 'ArticleNew',
        component: () => import('../views/admin/Editor.vue'),
        meta: { title: '写文章' }
      },
      {
        path: 'articles/:id/edit',
        name: 'ArticleEdit',
        component: () => import('../views/admin/Editor.vue'),
        meta: { title: '编辑文章' }
      },
      {
        path: 'categories',
        name: 'CategoryManage',
        component: () => import('../views/admin/CategoryManage.vue'),
        meta: { title: '分类管理' }
      },
      {
        path: 'tags',
        name: 'TagManage',
        component: () => import('../views/admin/TagManage.vue'),
        meta: { title: '标签管理' }
      },
      {
        path: 'comments',
        name: 'CommentManage',
        component: () => import('../views/admin/CommentManage.vue'),
        meta: { title: '评论管理' }
      },
      {
        path: 'access',
        name: 'AccessData',
        component: () => import('../views/admin/AccessData.vue'),
        meta: { title: '访问数据' }
      },
      {
        path: 'settings',
        name: 'Settings',
        component: () => import('../views/admin/Settings.vue'),
        meta: { title: '系统设置' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('../views/admin/Profile.vue'),
        meta: { title: '个人设置' }
      },
      {
        path: 'media',
        name: 'MediaLibrary',
        component: () => import('../views/admin/MediaLibrary.vue'),
        meta: { title: '素材库' }
      },
      {
        path: 'operation-logs',
        name: 'OperationLogs',
        component: () => import('../views/admin/OperationLogs.vue'),
        meta: { title: '操作日志' }
      },
      {
        path: 'guestbook',
        name: 'AdminGuestbook',
        component: () => import('../views/admin/GuestbookManage.vue'),
        meta: { title: '留言板' }
      },
      {
        path: 'friend-links',
        name: 'AdminFriendLinks',
        component: () => import('../views/admin/FriendLinkManage.vue'),
        meta: { title: '友链管理' }
      },
      {
        path: 'recycle-bin',
        name: 'RecycleBin',
        component: () => import('../views/admin/RecycleBin.vue'),
        meta: { title: '回收站' }
      }
    ]
  },
  // 旧的 /admin、/login 以及其它未知路径统一回到首页，不暴露后台入口
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    // 切换页面直接回到顶部，不播放平滑滚动动画（避免旧滚动位置被缓慢滚回顶部）
    return { top: 0, behavior: 'instant' }
  }
})

// 最长等待时间：超时则先完成切换，由页面加载占位兜底，避免网络异常时一直卡在旧页面
function waitAtMost(promise, ms) {
  return Promise.race([
    Promise.resolve(promise).catch(() => {}),
    new Promise((resolve) => setTimeout(resolve, ms))
  ])
}

// 路由切换顶部进度条：数据预取等待期间给出即时反馈（样式见 admin-refresh.css）
let routeLoadingTimer = null
let routeLoadingStartedAt = 0
function startRouteLoading() {
  if (typeof document === 'undefined') return
  if (routeLoadingTimer) {
    clearTimeout(routeLoadingTimer)
    routeLoadingTimer = null
  }
  routeLoadingStartedAt = Date.now()
  document.documentElement.classList.add('route-loading')
}
function stopRouteLoading() {
  if (typeof document === 'undefined') return
  const elapsed = Date.now() - routeLoadingStartedAt
  const delay = Math.max(0, 260 - elapsed)
  routeLoadingTimer = setTimeout(() => {
    document.documentElement.classList.remove('route-loading')
    routeLoadingTimer = null
  }, delay)
}

router.onError(() => stopRouteLoading())

router.beforeEach(async (to, from, next) => {
  let siteTitle = '个人博客'
  try {
    const siteStore = useSiteStore()
    if (siteStore.siteTitle) siteTitle = siteStore.siteTitle
  } catch (_) { /* store not ready */ }
  document.title = to.meta.title ? `${to.meta.title} - ${siteTitle}` : siteTitle
  if (to.meta.requiresAuth) {
    const token = localStorage.getItem('token')
    if (!token) {
      next({ name: 'Login' })
      return
    }
  }
  // 先取好新页面首屏数据再切换页面：旧页面保留到新页面数据就绪，不会出现空页/内容突然填充
  if (to.fullPath !== from.fullPath) {
    startRouteLoading()
    // 页面代码 chunk 与数据并行预加载，避免守卫等待结束后才开始下载/编译页面模块
    preloadPathComponents(router, to.path)
    const prefetch = isAdminPath(to.path)
      ? prefetchAdminPathData(adminSubPath(to.path))
      : prefetchPathData(to.path)
    await waitAtMost(prefetch, 1500)
  }
  next()
})

// 后台主题作用域：进入后台路由即挂上 html.admin-theme（首帧就是新样式），离开后台则移除，前台不受影响
router.afterEach((to) => {
  stopRouteLoading()
  document.documentElement.classList.toggle('admin-theme', isAdminLayoutPath(to.path))
  if (!isAdminLayoutPath(to.path) && to.path !== LOGIN_PATH) {
    let siteTitle = '个人博客'
    let siteDescription = '分享技术与生活'
    try {
      const siteStore = useSiteStore()
      if (siteStore.siteTitle) siteTitle = siteStore.siteTitle
      if (siteStore.siteDescription) siteDescription = siteStore.siteDescription
    } catch (_) { /* store not ready */ }
    const fullTitle = to.meta.title ? `${to.meta.title} - ${siteTitle}` : siteTitle
    updateSeoMeta({
      title: fullTitle,
      description: siteDescription,
      image: '',
      url: window.location.origin + to.fullPath,
      type: 'website'
    })
  }
})

export default router
