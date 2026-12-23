<template>
  <div class="blog-shell">
    <!-- Navbar：悬浮胶囊，默认透明，鼠标移入/键盘聚焦/展开菜单时才浮出苹果式毛玻璃背景 -->
    <nav class="navbar" :class="{ 'is-open': menuOpen, 'is-hidden': navHidden, 'is-scrolled': navScrolled }">
      <router-link to="/" class="nav-brand" aria-label="返回首页">
        <span class="nav-mark" aria-hidden="true">
          <svg viewBox="0 0 40 40" focusable="false">
            <defs>
              <linearGradient id="nm-bg" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0" stop-color="#4f8dff" />
                <stop offset=".52" stop-color="#7c5cff" />
                <stop offset="1" stop-color="#ff5fa2" />
              </linearGradient>
              <radialGradient id="nm-glow" cx=".28" cy=".2" r=".85">
                <stop offset="0" stop-color="#fff" stop-opacity=".55" />
                <stop offset="1" stop-color="#fff" stop-opacity="0" />
              </radialGradient>
              <radialGradient id="nm-core" cx=".42" cy=".38" r=".62">
                <stop offset="0" stop-color="#ffffff" />
                <stop offset=".6" stop-color="#e3edff" />
                <stop offset="1" stop-color="#9cc0ff" />
              </radialGradient>
            </defs>
            <rect width="40" height="40" rx="12" fill="url(#nm-bg)" />
            <rect width="40" height="40" rx="12" fill="url(#nm-glow)" />
            <g class="nm-orbit nm-orbit--a">
              <ellipse cx="20" cy="20" rx="13.2" ry="5.4" fill="none" stroke="rgba(255,255,255,.58)" stroke-width="1.3" />
              <circle cx="33.2" cy="20" r="2.1" fill="#fff" />
            </g>
            <g class="nm-orbit nm-orbit--b">
              <ellipse cx="20" cy="20" rx="13.2" ry="5.4" fill="none" stroke="rgba(255,255,255,.4)" stroke-width="1.2" />
              <circle cx="33.2" cy="20" r="1.7" fill="#dff3ff" />
            </g>
            <circle class="nm-core" cx="20" cy="20" r="3.5" fill="url(#nm-core)" />
          </svg>
        </span>
        <span class="nav-brand-text">
          <b>{{ siteStore.siteTitle || '个人博客' }}</b>
          <small>{{ siteStore.siteDescription || '分享技术与生活' }}</small>
        </span>
      </router-link>
      <ul class="nav-links" :class="{ 'nav-links--open': menuOpen }">
        <li><router-link to="/" :class="{ active: $route.path === '/' }" @mouseenter="warm('/')" @focus="warm('/')">首页</router-link></li>
        <li><router-link to="/blog" :class="{ active: $route.path === '/blog' }" @mouseenter="warm('/blog')" @focus="warm('/blog')">博客</router-link></li>
        <li><router-link to="/categories" :class="{ active: $route.path.startsWith('/categories') }" @mouseenter="warm('/categories')" @focus="warm('/categories')">分类</router-link></li>
        <li><router-link to="/tags" :class="{ active: $route.path.startsWith('/tags') }" @mouseenter="warm('/tags')" @focus="warm('/tags')">标签</router-link></li>
        <li><router-link to="/archives" :class="{ active: $route.path === '/archives' }" @mouseenter="warm('/archives')" @focus="warm('/archives')">归档</router-link></li>
        <li><router-link to="/about" :class="{ active: $route.path === '/about' }" @mouseenter="warm('/about')" @focus="warm('/about')">关于</router-link></li>
        <li><router-link to="/guestbook" :class="{ active: $route.path === '/guestbook' }" @mouseenter="warm('/guestbook')" @focus="warm('/guestbook')">留言板</router-link></li>
        <li><router-link to="/links" :class="{ active: $route.path === '/links' }" @mouseenter="warm('/links')" @focus="warm('/links')">友链</router-link></li>
        <li><router-link to="/search" :class="{ active: $route.path === '/search' }" @mouseenter="warm('/search')" @focus="warm('/search')">搜索</router-link></li>
      </ul>
      <div class="nav-actions">
        <a href="/api/rss" class="rss-btn" title="RSS 订阅" target="_blank" rel="noopener">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><circle cx="4" cy="20" r="3"/><path d="M4 11a9 9 0 0 1 9 9h3c0-6.627-5.373-12-12-12v3zm0-7c8.837 0 16 7.163 16 16h3c0-10.493-8.507-19-19-19v3z"/></svg>
        </a>
        <button class="nav-toggle" type="button" :aria-expanded="menuOpen" aria-label="切换菜单" @click="menuOpen = !menuOpen">
          <span></span><span></span><span></span>
        </button>
      </div>
    </nav>

    <div class="page-wrap" :class="{ 'page-wrap--simple': !isHome, 'page-wrap--article': isArticle || isAbout }">
      <!-- Left Sidebar (home only)：用 v-show 保留 DOM，回首页时头像/数字无需重建，避免闪动 -->
      <aside v-show="isHome" class="sidebar">
        <div class="sidebar-card glass">
          <div class="avatar-wrap">
            <img :src="avatarUrl" alt="avatar" />
          </div>
          <div class="sidebar-name">{{ siteStore.siteTitle || '星辉' }}</div>
          <div class="sidebar-badge">{{ siteStore.siteDescription || '✨ 追光者 · 码农' }}</div>
          <div class="sidebar-stats">
            <div class="stat-item">
              <div class="stat-num"><span v-if="showStatsSkeleton" class="num-skeleton"></span><template v-else>{{ shownArticles }}</template></div>
              <div class="stat-label">文章</div>
            </div>
            <div class="stat-item">
              <div class="stat-num">{{ shownRunDays }}</div>
              <div class="stat-label">运行</div>
            </div>
            <div class="stat-item">
              <div class="stat-num"><span v-if="showStatsSkeleton" class="num-skeleton"></span><template v-else>{{ shownVisits }}</template></div>
              <div class="stat-label">访问</div>
            </div>
          </div>
          <div class="sidebar-bio" v-if="siteStore.homeBio">{{ siteStore.homeBio }}</div>
        </div>
      </aside>

      <!-- Main Content -->
      <main class="main-content" :class="{ 'main-content--wide': !isHome }">
        <router-view v-slot="{ Component, route: currentRoute }">
          <KeepAlive :max="10">
            <component :is="Component" :key="currentRoute.path" />
          </KeepAlive>
        </router-view>
      </main>
    </div>

    <!-- Music Player (home only, 后台可开关与配置歌单)
         用 v-show 而不是 v-if：离开首页不销毁播放器，回首页时封面图等已解码好的元素直接显示，不再“空白一秒再出图” -->
    <MusicPlayer v-if="musicVisible" v-show="isHome" :active="isHome" />

    <!-- 右下角悬浮按钮：回到顶部 + 明暗切换（参考 blog.pee.ee） -->
    <FloatingActions />

    <!-- Footer -->
    <footer class="footer-bar">
      <span class="footer-clock">{{ clockStr }}</span>
      <a v-if="siteStore.icpNumber" href="https://beian.miit.gov.cn/" target="_blank" rel="noopener noreferrer" class="footer-icp">{{ siteStore.icpNumber }}</a>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSiteStore } from '../../stores/site'
import {
  getArticlesCached,
  getStatsCached,
  getArticleCached,
  getRelatedCached,
  peekArticles,
  peekStats,
  prefetchPathData
} from '../../api/content'
import { useClock } from '../../composables/useClock'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { useCountUp } from '../../composables/useCountUp'
import { preloadPathComponents } from '../../router/preload'
import MusicPlayer from './MusicPlayer.vue'
import FloatingActions from './FloatingActions.vue'

const route = useRoute()
const router = useRouter()
const siteStore = useSiteStore()

const isHome = computed(() => route.name === 'Home')
// 文章详情页使用更宽的容器（对齐参考站：主栏约 1025px + 右侧 250px 目录侧栏）
const isArticle = computed(() => route.name === 'ArticleDetail')
// 关于页与文章页同宽（对齐参考站内容宽度）
const isAbout = computed(() => route.name === 'About')

const { clockStr, runDays } = useClock()

// 命中预取缓存时首帧直接显示数字，避免空位→数字的跳变
const initArticles = peekArticles({ page: 1, size: 1 })
const initStats = peekStats()
const articleCount = ref(initArticles?.total || 0)
const visitCount = ref(initStats?.totalVisits ?? 0)
const statsReady = ref(!!initArticles && !!initStats)
// 数据很快返回时不显示数字占位，避免灰块一闪而过
const showStatsSkeleton = useDelayedShow(computed(() => !statsReady.value))

// 侧栏数字与首页指标面板一样做滚动出现
const shownArticles = useCountUp(articleCount, { duration: 800 })
const shownVisits = useCountUp(visitCount, { duration: 1000 })
const shownRunDays = useCountUp(runDays, { duration: 700 })

// 头像：优先使用站点设置里的头像，否则用内置 SVG，避免依赖外部 API
const avatarUrl = computed(() =>
  siteStore.siteAvatar || '/avatar-default.svg'
)

// 音乐播放器：后台开启且至少有一首有效歌曲时才显示
const musicVisible = computed(() =>
  siteStore.musicEnabled &&
  (siteStore.musicPlaylist || []).some(song => song && typeof song.src === 'string' && song.src.trim())
)

// 鼠标悬停/聚焦菜单时提前加载该页代码与数据，配合路由守卫让页面切换无等待
function warm(path) {
  preloadPathComponents(router, path)
  prefetchPathData(path).catch(() => {})
}

// 移动端菜单开关，路由切换时自动收起
const menuOpen = ref(false)
watch(() => route.fullPath, () => { menuOpen.value = false })

// 顶部栏滚动隐藏/显示（对齐参考站 Joe 主题）：向下滚动超过阈值时收起，向上滚动或回到顶部时显示。
const navHidden = ref(false)
// 离开页面顶部后显示毛玻璃背景，避免导航栏压在正文上时菜单文字看不清（回到顶部仍保持透明）
const navScrolled = ref(false)
let lastScrollY = 0
let scrollTicking = false
function handleNavScroll() {
  if (scrollTicking) return
  scrollTicking = true
  requestAnimationFrame(() => {
    const y = window.scrollY || document.documentElement.scrollTop || 0
    const delta = y - lastScrollY
    // 参考站阈值约为头部高度；本站胶囊约 60px，用 100px 留出缓冲，避免轻微滚动就收起
    if (y > 100 && delta > 6) {
      navHidden.value = true
    } else if (delta < -6 || y <= 100) {
      navHidden.value = false
    }
    // 菜单展开时强制显示，不干扰操作
    if (menuOpen.value) navHidden.value = false
    // 离开顶部一定距离后浮出背景，保证压在正文上时菜单清晰可读
    navScrolled.value = y > 60
    lastScrollY = y
    scrollTicking = false
  })
}
onMounted(() => {
  lastScrollY = window.scrollY || document.documentElement.scrollTop || 0
  window.addEventListener('scroll', handleNavScroll, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', handleNavScroll)
})

async function fetchStats() {
  await Promise.all([
    getArticlesCached({ page: 1, size: 1 }).then(res => {
      if (res.code === 200) articleCount.value = res.data.total || 0
    }).catch(() => {}),
    getStatsCached().then(stats => {
      if (stats.code === 200) visitCount.value = stats.data.totalVisits ?? 0
    }).catch(() => {})
  ])
  statsReady.value = true
}

onMounted(fetchStats)

// 文章链接预热：鼠标悬停/键盘聚焦/触摸按下时，提前加载文章页代码与正文数据。
// 点击后路由守卫直接命中缓存，页面第一帧就是完整文章（效果对齐参考站“点开即完整呈现”）。
const warmedArticles = new Map()
const WARM_TTL = 45 * 1000
function warmArticleFromEvent(e) {
  const target = e.target
  const anchor = target && target.closest ? target.closest('a[href]') : null
  if (!anchor) return
  const href = anchor.getAttribute('href') || ''
  const m = /^\/(?:articles|posts)\/([^/?#]+)$/.exec(href)
  if (!m) return
  const key = m[1]
  const last = warmedArticles.get(key)
  if (last && Date.now() - last < WARM_TTL) return
  warmedArticles.set(key, Date.now())
  preloadPathComponents(router, href)
  Promise.allSettled([getArticleCached(key).then(res => {
    if (res?.data?.id) return getRelatedCached(res.data.id)
  })])
}
onMounted(() => {
  document.addEventListener('mouseover', warmArticleFromEvent, { passive: true })
  document.addEventListener('focusin', warmArticleFromEvent)
  document.addEventListener('touchstart', warmArticleFromEvent, { passive: true })
})
onBeforeUnmount(() => {
  document.removeEventListener('mouseover', warmArticleFromEvent)
  document.removeEventListener('focusin', warmArticleFromEvent)
  document.removeEventListener('touchstart', warmArticleFromEvent)
})
</script>

<style scoped>
/* ===== Navbar：悬浮胶囊，默认透明，hover 浮出毛玻璃 ===== */
.navbar {
  position: fixed;
  top: 14px;
  left: 50%;
  transform: translateX(-50%);
  width: calc(100% - 48px);
  max-width: 1200px;
  z-index: 100;
  height: 60px;
  padding: 0 12px 0 16px;
  display: flex;
  align-items: center;
  gap: 18px;
  border-radius: 20px;
  background: transparent;
  border: 1px solid transparent;
  box-shadow: none;
  transition: border-color 0.3s, box-shadow 0.3s, transform 0.4s cubic-bezier(0.4, 0, 0.2, 1), opacity 0.4s ease;
}
/* 向下滚动时收起：向上滑出屏幕并淡出（对齐参考站 header.active） */
.navbar.is-hidden {
  transform: translate(-50%, calc(-100% - 24px));
  opacity: 0;
  pointer-events: none;
}
/* 毛玻璃背景单独放在伪元素上，通过 opacity 淡入淡出（不逐帧重算 blur，避免悬停时掉帧） */
.navbar::before {
  content: "";
  position: absolute;
  inset: -1px;
  border-radius: inherit;
  background: rgba(255, 255, 255, 0.55);
  backdrop-filter: blur(22px) saturate(170%);
  -webkit-backdrop-filter: blur(22px) saturate(170%);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.75);
  opacity: 0;
  transition: opacity 0.28s ease;
  pointer-events: none;
  z-index: -1;
}
.navbar:hover::before,
.navbar:focus-within::before,
.navbar.is-open::before,
.navbar.is-scrolled::before {
  opacity: 1;
}
.navbar:hover,
.navbar:focus-within,
.navbar.is-open,
.navbar.is-scrolled {
  border-color: rgba(255, 255, 255, 0.65);
  box-shadow: 0 12px 40px -18px rgba(31, 38, 135, 0.22);
}
.nav-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  flex-shrink: 0;
  text-decoration: none;
}
.nav-brand:hover { text-decoration: none; }
.nav-mark {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  flex-shrink: 0;
  overflow: hidden;
  box-shadow: 0 6px 16px -4px rgba(110, 130, 255, 0.55);
  transition: transform 0.4s cubic-bezier(0.2, 0.7, 0.2, 1), box-shadow 0.4s;
}
.nav-mark svg {
  width: 100%;
  height: 100%;
  display: block;
}
/* 轨道公转：两条椭圆轨道以不同速度反向/正向旋转，中心星核缓慢呼吸 */
.nm-orbit {
  transform-origin: 20px 20px;
  transform-box: view-box;
  will-change: transform;
}
.nm-orbit--a { animation: nmSpin 6.5s linear infinite; }
.nm-orbit--b { animation: nmSpinB 10s linear infinite; }
.nm-core {
  transform-origin: 20px 20px;
  transform-box: view-box;
  animation: nmPulse 3.2s ease-in-out infinite;
}
@keyframes nmSpin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
@keyframes nmSpinB {
  from { transform: rotate(60deg); }
  to { transform: rotate(420deg); }
}
@keyframes nmPulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.16); }
}
.nav-brand:hover .nav-mark {
  transform: rotate(-6deg) scale(1.07);
  box-shadow: 0 10px 22px -4px rgba(110, 130, 255, 0.72);
}
@media (prefers-reduced-motion: reduce) {
  .nm-orbit, .nm-core { animation: none; }
}
.nav-brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
  min-width: 0;
}
.nav-brand-text b {
  font-size: 1.05rem;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: #1d1d1f;
}
.nav-brand-text small {
  margin-top: 2px;
  max-width: 132px;
  font-size: 0.65rem;
  letter-spacing: 0.06em;
  color: rgba(0, 0, 0, 0.42);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 4px;
  list-style: none;
  margin: 0 0 0 14px;
  padding: 0;
}
.nav-links a {
  display: inline-flex;
  align-items: center;
  text-decoration: none;
  color: rgba(29, 29, 31, 0.62);
  font-size: 0.875rem;
  font-weight: 500;
  letter-spacing: 0.01em;
  padding: 8px 15px;
  border-radius: 11px;
  white-space: nowrap;
  transition: color 0.2s, background 0.2s, box-shadow 0.25s, transform 0.2s;
}
.nav-links a:hover {
  color: #1d1d1f;
  background: rgba(0, 0, 0, 0.05);
  text-decoration: none;
}
/* 透明状态下仅加粗高亮；毛玻璃浮出后才显示胶囊底 */
.nav-links a.active {
  color: #1d1d1f;
  font-weight: 600;
}
.navbar:hover .nav-links a.active,
.navbar:focus-within .nav-links a.active,
.navbar.is-open .nav-links a.active,
.navbar.is-scrolled .nav-links a.active {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(255, 255, 255, 0.72));
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.9), 0 6px 16px -8px rgba(80, 110, 255, 0.5);
}
.nav-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}
.rss-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(0, 0, 0, 0.5);
  border-radius: 11px;
  transition: color 0.2s, background 0.2s;
}
.rss-btn:hover {
  color: #f26522;
  background: rgba(242, 101, 34, 0.1);
  text-decoration: none;
}

/* 汉堡按钮：窄屏显示 */
.nav-toggle {
  display: none;
  width: 36px;
  height: 36px;
  padding: 8px;
  flex-direction: column;
  justify-content: center;
  gap: 5px;
  background: transparent;
  border: none;
  border-radius: 11px;
  cursor: pointer;
  transition: background 0.2s;
}
.nav-toggle:hover { background: rgba(0, 0, 0, 0.05); }
.nav-toggle span {
  display: block;
  height: 2px;
  background: #1d1d1f;
  border-radius: 2px;
  transition: transform 0.25s, opacity 0.25s;
}
[data-theme='dark'] .navbar:hover,
[data-theme='dark'] .navbar:focus-within,
[data-theme='dark'] .navbar.is-open,
[data-theme='dark'] .navbar.is-scrolled {
  border-color: rgba(255, 255, 255, 0.12);
  box-shadow: 0 16px 44px -18px rgba(0, 0, 0, 0.75);
}
[data-theme='dark'] .navbar::before {
  background: rgba(14, 15, 22, 0.62);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08);
}
[data-theme='dark'] .nav-brand-text b { color: #f5f5f7; }
[data-theme='dark'] .nav-brand-text small { color: rgba(255, 255, 255, 0.42); }
[data-theme='dark'] .nav-links a { color: rgba(245, 245, 247, 0.62); }
[data-theme='dark'] .nav-links a:hover { color: #fff; background: rgba(255, 255, 255, 0.07); }
[data-theme='dark'] .nav-links a.active { color: #fff; }
[data-theme='dark'] .navbar:hover .nav-links a.active,
[data-theme='dark'] .navbar:focus-within .nav-links a.active,
[data-theme='dark'] .navbar.is-open .nav-links a.active,
[data-theme='dark'] .navbar.is-scrolled .nav-links a.active {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.16), rgba(255, 255, 255, 0.06));
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.14), 0 6px 18px -8px rgba(110, 168, 255, 0.65);
}
[data-theme='dark'] .rss-btn { color: rgba(255, 255, 255, 0.55); }
[data-theme='dark'] .rss-btn:hover { color: #ff8a4c; background: rgba(242, 101, 34, 0.14); }
[data-theme='dark'] .nav-toggle:hover { background: rgba(255, 255, 255, 0.08); }
[data-theme='dark'] .nav-toggle span { background: #f5f5f7; }

/* ===== Layout ===== */
.page-wrap {
  display: flex;
  gap: 24px;
  max-width: 1200px;
  margin: 92px auto 0;
  /* 底部留出空间，避免固定底栏（44px）遮挡评论区提交按钮 */
  padding: 0 24px 60px;
  min-height: calc(100vh - 124px);
}

/* ===== Sidebar ===== */
.sidebar {
  width: 260px;
  flex-shrink: 0;
  position: sticky;
  top: 92px;
  align-self: flex-start;
}
.sidebar-card {
  padding: 28px 24px;
  text-align: center;
}
.avatar-wrap {
  width: 88px;
  height: 88px;
  margin: 0 auto 14px;
  border-radius: 50%;
  overflow: hidden;
  border: 3px solid rgba(255,255,255,0.7);
  transition: all 0.35s cubic-bezier(0.4,0,0.2,1);
}
.avatar-wrap:hover {
  transform: scale(1.05);
  border-color: #b388ff;
}
.avatar-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.sidebar-name {
  font-size: 1.15rem;
  font-weight: 700;
  margin-bottom: 4px;
  color: #1d1d1f;
}
.sidebar-badge {
  font-size: 0.75rem;
  color: rgba(0,0,0,0.4);
  margin-bottom: 16px;
}
.sidebar-stats {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-bottom: 16px;
}
.stat-item {
  text-align: center;
}
.stat-num {
  font-size: 1.2rem;
  font-weight: 700;
  color: #1d1d1f;
  min-height: 1.44rem;
  display: flex;
  align-items: center;
  justify-content: center;
}
.num-skeleton {
  display: inline-block;
  width: 1.8rem;
  height: 1.1rem;
  border-radius: 5px;
  background: linear-gradient(90deg, rgba(0,0,0,0.06) 25%, rgba(0,0,0,0.12) 50%, rgba(0,0,0,0.06) 75%);
  background-size: 200% 100%;
  animation: numShimmer 1.4s ease-in-out infinite;
}
[data-theme='dark'] .num-skeleton {
  background: linear-gradient(90deg, rgba(255,255,255,0.08) 25%, rgba(255,255,255,0.16) 50%, rgba(255,255,255,0.08) 75%);
  background-size: 200% 100%;
}
@keyframes numShimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@media (prefers-reduced-motion: reduce) {
  .num-skeleton { animation: none; }
}
.stat-label {
  font-size: 0.72rem;
  color: rgba(0,0,0,0.4);
}
.sidebar-bio {
  font-size: 0.82rem;
  color: rgba(0,0,0,0.55);
  line-height: 1.6;
  padding-top: 14px;
  border-top: 1px solid rgba(0,0,0,0.06);
}

/* ===== Main Content ===== */
.main-content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-right: 280px;
}
.page-wrap--simple {
  max-width: 1200px;
  justify-content: center;
}
/* 文章详情页：容器放宽到 1320px，内部再分「主栏 + 目录侧栏」（参考站同款：容器 1320 / 内边距 15 / 间距 15 / 侧栏 250） */
.page-wrap--article {
  max-width: 1320px;
  padding: 0 15px 60px;
}
.main-content--wide {
  margin-right: 0;
  max-width: 100%;
}

/* ===== Footer ===== */
.footer-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(255,255,255,0.55);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-top: 1px solid rgba(0,0,0,0.05);
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 32px;
  font-size: 0.8rem;
  color: rgba(0,0,0,0.4);
}
.footer-clock {
  font-weight: 500;
  letter-spacing: 1px;
  font-variant-numeric: tabular-nums;
}
.footer-icp {
  color: inherit;
  text-decoration: none;
  font-size: 0.75rem;
}
.footer-icp:hover { text-decoration: underline; }

/* Dark mode overrides */
[data-theme='dark'] .sidebar-name { color: #f5f5f7; }
[data-theme='dark'] .sidebar-badge { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .stat-num { color: #f5f5f7; }
[data-theme='dark'] .stat-label { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .sidebar-bio { color: rgba(255,255,255,0.5); border-top-color: rgba(255,255,255,0.08); }
[data-theme='dark'] .footer-bar {
  background: rgba(10, 11, 16, 0.62);
  border-top-color: rgba(255, 255, 255, 0.08);
  color: rgba(255, 255, 255, 0.42);
}

/* ===== Responsive ===== */
@media (max-width: 1100px) {
  .sidebar { width: 100%; position: static; }
  .page-wrap { flex-direction: column; padding-bottom: 60px; }
  .main-content { margin-right: 0; }
}
/* 窄屏：导航收进毛玻璃下拉卡片 */
@media (max-width: 900px) {
  .nav-toggle { display: flex; }
  .nav-brand-text small { display: none; }
  .nav-links {
    display: none;
    position: absolute;
    top: calc(100% + 8px);
    left: 0;
    right: 0;
    margin: 0;
    flex-direction: column;
    align-items: stretch;
    gap: 2px;
    padding: 8px;
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.9);
    backdrop-filter: blur(22px) saturate(170%);
    -webkit-backdrop-filter: blur(22px) saturate(170%);
    border: 1px solid rgba(255, 255, 255, 0.7);
    box-shadow: 0 18px 44px -16px rgba(31, 38, 135, 0.28), inset 0 1px 0 rgba(255, 255, 255, 0.75);
  }
  .nav-links--open { display: flex; }
  .nav-links a { display: flex; padding: 11px 14px; border-radius: 11px; }
  [data-theme='dark'] .nav-links {
    background: rgba(14, 15, 22, 0.9);
    border-color: rgba(255, 255, 255, 0.1);
    box-shadow: 0 18px 44px -14px rgba(0, 0, 0, 0.7), inset 0 1px 0 rgba(255, 255, 255, 0.08);
  }
}
@media (max-width: 768px) {
  .navbar { top: 10px; width: calc(100% - 24px); height: 56px; padding: 0 8px 0 12px; gap: 10px; border-radius: 18px; }
  .nav-mark { width: 30px; height: 30px; border-radius: 10px; }
  .page-wrap { padding: 0 12px; margin-top: 84px; gap: 12px; }
  .footer-bar {
    flex-direction: column;
    height: auto;
    padding: 8px 16px;
    gap: 4px;
  }
}
</style>
