<template>
  <div class="blog-shell">
    <!-- Navbar -->
    <nav class="navbar">
      <div class="nav-logo">
        <router-link to="/">✦ {{ siteStore.siteTitle || '星辉小站' }}</router-link>
      </div>
      <ul class="nav-links" :class="{ 'nav-links--open': menuOpen }">
        <li><router-link to="/" :class="{ active: $route.path === '/' }" @mouseenter="warm('/')" @focus="warm('/')">首页</router-link></li>
        <li><router-link to="/blog" :class="{ active: $route.path === '/blog' }" @mouseenter="warm('/blog')" @focus="warm('/blog')">博客</router-link></li>
        <li><router-link to="/categories" :class="{ active: $route.path.startsWith('/categories') }" @mouseenter="warm('/categories')" @focus="warm('/categories')">分类</router-link></li>
        <li><router-link to="/tags" :class="{ active: $route.path.startsWith('/tags') }" @mouseenter="warm('/tags')" @focus="warm('/tags')">标签</router-link></li>
        <li><router-link to="/archives" :class="{ active: $route.path === '/archives' }" @mouseenter="warm('/archives')" @focus="warm('/archives')">归档</router-link></li>
        <li><router-link to="/about" :class="{ active: $route.path === '/about' }" @mouseenter="warm('/about')" @focus="warm('/about')">关于</router-link></li>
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

    <div class="page-wrap" :class="{ 'page-wrap--simple': !isHome }">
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
              <div class="stat-num"><span v-if="showStatsSkeleton" class="num-skeleton"></span><template v-else>{{ statsReady ? articleCount : '' }}</template></div>
              <div class="stat-label">文章</div>
            </div>
            <div class="stat-item">
              <div class="stat-num">{{ runDays }}</div>
              <div class="stat-label">运行</div>
            </div>
            <div class="stat-item">
              <div class="stat-num"><span v-if="showStatsSkeleton" class="num-skeleton"></span><template v-else>{{ statsReady ? visitCount : '' }}</template></div>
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

    <!-- Footer -->
    <footer class="footer-bar">
      <span class="footer-clock">{{ clockStr }}</span>
      <div class="footer-info">
        <span>❤️ 已运行 {{ runDays }} 天</span>
        <span>🐱 MIT License</span>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSiteStore } from '../../stores/site'
import { getArticlesCached, getStatsCached, peekArticles, peekStats, prefetchPathData } from '../../api/content'
import { useClock } from '../../composables/useClock'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { preloadPathComponents } from '../../router/preload'
import MusicPlayer from './MusicPlayer.vue'

const route = useRoute()
const router = useRouter()
const siteStore = useSiteStore()

const isHome = computed(() => route.name === 'Home')

const { clockStr, runDays } = useClock()

// 命中预取缓存时首帧直接显示数字，避免空位→数字的跳变
const initArticles = peekArticles({ page: 1, size: 1 })
const initStats = peekStats()
const articleCount = ref(initArticles?.total || 0)
const visitCount = ref(initStats?.totalVisits ?? 0)
const statsReady = ref(!!initArticles && !!initStats)
// 数据很快返回时不显示数字占位，避免灰块一闪而过
const showStatsSkeleton = useDelayedShow(computed(() => !statsReady.value))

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
</script>

<style scoped>
/* ===== Navbar ===== */
.navbar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  background: rgba(255,255,255,0.6);
  backdrop-filter: blur(30px);
  -webkit-backdrop-filter: blur(30px);
  border-bottom: 1px solid rgba(0,0,0,0.05);
  padding: 0 24px;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.nav-logo a {
  font-size: 1.2rem;
  font-weight: 700;
  color: #1d1d1f;
  letter-spacing: 0.5px;
  text-decoration: none;
}
.nav-links {
  display: flex;
  gap: 4px;
  list-style: none;
  margin: 0;
  padding: 0;
}
.nav-links a {
  text-decoration: none;
  color: #1d1d1f;
  font-size: 0.88rem;
  padding: 6px 14px;
  border-radius: 10px;
  transition: all 0.35s cubic-bezier(0.4,0,0.2,1);
  opacity: 0.55;
}
.nav-links a:hover,
.nav-links a.active {
  opacity: 1;
  background: rgba(0,0,0,0.04);
}
.nav-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}
.rss-btn {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #86868b;
  border-radius: 9999px;
  transition: all 0.2s;
}
.rss-btn:hover {
  color: #f26522;
  background: rgba(242,101,34,0.08);
}

/* 汉堡按钮：仅移动端显示 */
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
  border-radius: 9999px;
  cursor: pointer;
  transition: background 0.2s;
}
.nav-toggle:hover { background: rgba(0,0,0,0.05); }
.nav-toggle span {
  display: block;
  height: 2px;
  background: #1d1d1f;
  border-radius: 2px;
  transition: transform 0.25s, opacity 0.25s;
}
[data-theme='dark'] .nav-toggle:hover { background: rgba(255,255,255,0.08); }
[data-theme='dark'] .nav-toggle span { background: #f5f5f7; }

/* ===== Layout ===== */
.page-wrap {
  display: flex;
  gap: 24px;
  max-width: 1200px;
  margin: 80px auto 0;
  padding: 0 24px;
  min-height: calc(100vh - 124px);
}

/* ===== Sidebar ===== */
.sidebar {
  width: 260px;
  flex-shrink: 0;
  position: sticky;
  top: 80px;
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
.footer-info {
  display: flex;
  gap: 20px;
}
.footer-info span {
  opacity: 0.7;
}

/* Dark mode overrides */
[data-theme='dark'] .navbar {
  background: rgba(28,28,30,0.8);
  border-bottom-color: rgba(255,255,255,0.08);
}
[data-theme='dark'] .nav-logo a { color: #f5f5f7; }
[data-theme='dark'] .nav-links a { color: #f5f5f7; }
[data-theme='dark'] .nav-links a:hover,
[data-theme='dark'] .nav-links a.active { background: rgba(255,255,255,0.08); }
[data-theme='dark'] .sidebar-name { color: #f5f5f7; }
[data-theme='dark'] .sidebar-badge { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .stat-num { color: #f5f5f7; }
[data-theme='dark'] .stat-label { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .sidebar-bio { color: rgba(255,255,255,0.5); border-top-color: rgba(255,255,255,0.08); }
[data-theme='dark'] .footer-bar {
  background: rgba(28,28,30,0.7);
  border-top-color: rgba(255,255,255,0.08);
  color: rgba(255,255,255,0.4);
}

/* ===== Responsive ===== */
@media (max-width: 1100px) {
  .sidebar { width: 100%; position: static; }
  .page-wrap { flex-direction: column; padding-bottom: 60px; }
  .main-content { margin-right: 0; }
}
@media (max-width: 768px) {
  .nav-toggle { display: flex; }
  .nav-links {
    display: none;
    position: absolute;
    top: 56px;
    left: 0;
    right: 0;
    flex-direction: column;
    gap: 2px;
    padding: 10px 16px 14px;
    background: rgba(255,255,255,0.96);
    backdrop-filter: blur(20px);
    -webkit-backdrop-filter: blur(20px);
    border-bottom: 1px solid rgba(0,0,0,0.06);
    box-shadow: 0 8px 24px rgba(0,0,0,0.08);
  }
  .nav-links--open { display: flex; }
  .nav-links a { display: block; opacity: 0.85; padding: 10px 14px; }
  [data-theme='dark'] .nav-links {
    background: rgba(28,28,30,0.96);
    border-bottom-color: rgba(255,255,255,0.08);
  }
  .page-wrap { padding: 0 12px; margin-top: 68px; gap: 12px; }
  .footer-bar {
    flex-direction: column;
    height: auto;
    padding: 8px 16px;
    gap: 4px;
  }
  .footer-info { gap: 10px; flex-wrap: wrap; }
}
</style>
