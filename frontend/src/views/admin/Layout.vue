<template>
  <el-container class="admin-layout">
    <div v-if="mobileNavOpen" class="admin-nav-mask" @click="mobileNavOpen = false" />
    <el-aside class="admin-aside" :class="{ 'is-mobile-open': mobileNavOpen, 'is-collapsed': asideCollapsed && !mobileNavOpen }" :width="asideCollapsed && !mobileNavOpen ? '68px' : '232px'">
      <div class="admin-brand">
        <div class="brand-mark">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M20.24 12.24a6 6 0 0 0-8.49-8.49L5 10.5V19h8.5z" />
            <path d="M16 8 2 22" />
            <path d="M17.5 15H9" />
          </svg>
        </div>
        <div class="brand-text">
          <span class="brand-name">博客管理</span>
          <span class="brand-sub">Blog Studio</span>
        </div>
        <button class="drawer-close" type="button" aria-label="关闭菜单" @click="mobileNavOpen = false">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12" /></svg>
        </button>
      </div>

      <div class="admin-nav">
        <div class="nav-caption">工作台</div>
        <el-menu
          :default-active="route.path"
          :collapse="asideCollapsed && !mobileNavOpen"
          :collapse-transition="false"
          router
        >
          <el-menu-item :index="adminPath()" @mouseenter="warm(adminPath())" @focus="warm(adminPath())">
            <el-icon><DataBoard /></el-icon>
            <span>仪表盘</span>
          </el-menu-item>
          <div class="nav-caption nav-caption--inner">内容</div>
          <el-menu-item :index="adminPath('/articles')" @mouseenter="warm(adminPath('/articles'))" @focus="warm(adminPath('/articles'))">
            <el-icon><Document /></el-icon>
            <span>文章管理</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/categories')" @mouseenter="warm(adminPath('/categories'))" @focus="warm(adminPath('/categories'))">
            <el-icon><Collection /></el-icon>
            <span>分类管理</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/tags')" @mouseenter="warm(adminPath('/tags'))" @focus="warm(adminPath('/tags'))">
            <el-icon><PriceTag /></el-icon>
            <span>标签管理</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/comments')" @mouseenter="warm(adminPath('/comments'))" @focus="warm(adminPath('/comments'))">
            <el-icon><ChatLineSquare /></el-icon>
            <span>评论管理</span>
            <span v-if="navBadges.comments" class="nav-badge">{{ navBadges.comments }}</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/guestbook')" @mouseenter="warm(adminPath('/guestbook'))" @focus="warm(adminPath('/guestbook'))">
            <el-icon><ChatDotSquare /></el-icon>
            <span>留言板</span>
            <span v-if="navBadges.guestbook" class="nav-badge">{{ navBadges.guestbook }}</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/friend-links')" @mouseenter="warm(adminPath('/friend-links'))" @focus="warm(adminPath('/friend-links'))">
            <el-icon><Link /></el-icon>
            <span>友链管理</span>
            <span v-if="navBadges.friendLinks" class="nav-badge">{{ navBadges.friendLinks }}</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/recycle-bin')" @mouseenter="warm(adminPath('/recycle-bin'))" @focus="warm(adminPath('/recycle-bin'))">
            <el-icon><Delete /></el-icon>
            <span>回收站</span>
            <span v-if="navBadges.recycleBin" class="nav-badge nav-badge--muted">{{ navBadges.recycleBin }}</span>
          </el-menu-item>
          <div class="nav-caption nav-caption--inner">系统</div>
          <el-menu-item :index="adminPath('/access')" @mouseenter="warm(adminPath('/access'))" @focus="warm(adminPath('/access'))">
            <el-icon><TrendCharts /></el-icon>
            <span>访问数据</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/settings')" @mouseenter="warm(adminPath('/settings'))" @focus="warm(adminPath('/settings'))">
            <el-icon><Setting /></el-icon>
            <span>系统设置</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/media')" @mouseenter="warm(adminPath('/media'))" @focus="warm(adminPath('/media'))">
            <el-icon><PictureFilled /></el-icon>
            <span>素材库</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/operation-logs')" @mouseenter="warm(adminPath('/operation-logs'))" @focus="warm(adminPath('/operation-logs'))">
            <el-icon><EditPen /></el-icon>
            <span>操作日志</span>
          </el-menu-item>
          <el-menu-item :index="adminPath('/profile')" @mouseenter="warm(adminPath('/profile'))" @focus="warm(adminPath('/profile'))">
            <el-icon><UserFilled /></el-icon>
            <span>个人设置</span>
          </el-menu-item>
        </el-menu>
      </div>

      <div class="admin-aside-foot">
        <div class="aside-shortcut">
          <kbd>{{ shortcutLabel }}</kbd>
          <span>快速搜索与跳转</span>
        </div>
        <router-link to="/" class="back-site">
          <el-icon><Back /></el-icon>
          <span>返回博客首页</span>
        </router-link>
      </div>
    </el-aside>

    <el-container class="admin-body">
      <el-header class="admin-header">
        <div class="header-left">
          <button class="icon-btn aside-toggle" type="button" :aria-label="asideCollapsed ? '展开侧栏' : '收起侧栏'" :title="asideCollapsed ? '展开侧栏' : '收起侧栏'" @click="toggleAside">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2.5" /><path d="M9 4v16" /></svg>
          </button>
          <button class="icon-btn nav-toggle" type="button" aria-label="打开菜单" @click="mobileNavOpen = true">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 7h16M4 12h16M4 17h16" /></svg>
          </button>
          <router-link :to="ADMIN_ROOT" class="crumb-root" title="返回仪表盘">管理后台</router-link>
          <span class="crumb-sep">/</span>
          <span class="crumb-current">{{ route.meta.title || '仪表盘' }}</span>
        </div>
        <div class="header-right">
          <button class="cmdk-trigger" type="button" title="打开命令面板" @click="paletteOpen = true">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7" /><path d="m20 20-3.2-3.2" /></svg>
            <span class="cmdk-trigger-text">搜索页面或操作…</span>
            <kbd class="cmdk-trigger-kbd">{{ shortcutLabel }}</kbd>
          </button>
          <el-button class="quick-create" type="primary" @click="router.push({ name: 'ArticleNew' })">
            <el-icon><Plus /></el-icon>
            <span class="quick-create-text">写文章</span>
          </el-button>
          <button class="icon-btn" @click="toggle($event)" :title="isDark ? '切换到亮色模式' : '切换到深色模式'">
            <svg v-if="!isDark" xmlns="http://www.w3.org/2000/svg" width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><circle cx="12" cy="12" r="4.2"/><path d="M12 2.5v2M12 19.5v2M4.5 4.5l1.4 1.4M18.1 18.1l1.4 1.4M2.5 12h2M19.5 12h2M4.5 19.5l1.4-1.4M18.1 5.9l1.4-1.4"/></svg>
            <svg v-else xmlns="http://www.w3.org/2000/svg" width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>
          </button>
          <FloatingPopover placement="bottom-end">
            <template #trigger>
              <button class="user-chip user-chip--btn" type="button" :title="username" aria-label="账号菜单">
                <span class="user-avatar">{{ userInitial }}</span>
                <span class="user-name">{{ username }}</span>
                <svg class="user-chip-caret" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6" /></svg>
              </button>
            </template>
            <template #default="{ close }">
              <div class="user-menu">
                <div class="user-menu-head">
                  <span class="user-avatar user-avatar--lg">{{ userInitial }}</span>
                  <div class="user-menu-meta">
                    <div class="user-menu-name">{{ username }}</div>
                    <div class="user-menu-role">管理员账号</div>
                  </div>
                </div>
                <div class="user-menu-sep" />
                <button class="user-menu-item" role="menuitem" type="button" @click="close(); router.push(adminPath('/profile'))">
                  <el-icon><UserFilled /></el-icon><span>个人设置</span>
                </button>
                <button class="user-menu-item" role="menuitem" type="button" @click="close(); window.open('/', '_blank', 'noopener,noreferrer')">
                  <el-icon><Back /></el-icon><span>返回博客首页</span>
                </button>
                <div class="user-menu-sep" />
                <button class="user-menu-item user-menu-item--danger" role="menuitem" type="button" @click="close(); handleLogout()">
                  <el-icon><SwitchButton /></el-icon><span>退出登录</span>
                </button>
              </div>
            </template>
          </FloatingPopover>
        </div>
      </el-header>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>

    <CommandPalette
      v-model="paletteOpen"
      :commands="commands"
      :search="searchArticles"
      search-group="文章"
      placeholder="搜索页面、文章或操作…"
      search-placeholder="正在搜索文章…"
    />
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { onMounted, onBeforeUnmount, computed, ref, watch } from 'vue'
import { useAuthStore } from '../../stores/auth'
import { useDarkMode } from '../../composables/useDarkMode'
import { preloadPathComponents, preloadAdminRoutes } from '../../router/preload'
import { prefetchAdminPathData, getAdminDashboardCached } from '../../api/adminData'
import { getAdminArticles } from '../../api/article'
import { ADMIN_ROOT, LOGIN_PATH, adminPath, adminSubPath } from '../../router/adminPath'
import CommandPalette from '../../components/admin/CommandPalette.vue'
import FloatingPopover from '../../components/common/FloatingPopover.vue'
import { DataBoard, Document, Collection, PriceTag, ChatLineSquare, TrendCharts, Setting, Back, SwitchButton, UserFilled, PictureFilled, EditPen, ChatDotSquare, Link, Delete, Plus, Moon, Sunny } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const { isDark, toggle } = useDarkMode()

const username = computed(() => authStore.user?.username || 'admin')
const userInitial = computed(() => (username.value || 'A').slice(0, 1).toUpperCase())

const paletteOpen = ref(false)
const mobileNavOpen = ref(false)
function loadAsidePref() {
  try { return localStorage.getItem('admin.aside.collapsed') === '1' } catch { return false }
}
const asideCollapsed = ref(loadAsidePref())
function toggleAside() {
  asideCollapsed.value = !asideCollapsed.value
  try { localStorage.setItem('admin.aside.collapsed', asideCollapsed.value ? '1' : '0') } catch { /* 忽略存储受限 */ }
}
const navBadges = ref({ comments: 0, guestbook: 0, friendLinks: 0, recycleBin: 0 })

async function loadNavBadges() {
  try {
    const res = await getAdminDashboardCached()
    if (res?.code === 200 && res.data) {
      navBadges.value = {
        comments: res.data.pendingComments || 0,
        guestbook: res.data.pendingGuestbook || 0,
        friendLinks: res.data.pendingFriendLinks || 0,
        recycleBin: res.data.recycleBinCount || 0
      }
    }
  } catch { /* 徽章加载失败不影响导航 */ }
}

watch(() => route.fullPath, () => {
  mobileNavOpen.value = false
  loadNavBadges()
})
const isMac = typeof navigator !== 'undefined' && /Mac|iPhone|iPad/i.test(navigator.platform || navigator.userAgent || '')
const shortcutLabel = isMac ? '⌘K' : 'Ctrl K'

function pageCommand(id, label, path, icon, keywords = []) {
  return {
    id,
    group: '页面',
    label,
    keywords,
    icon,
    action: () => router.push(path)
  }
}

const commands = computed(() => [
  pageCommand('dashboard', '仪表盘', ADMIN_ROOT, DataBoard, ['dashboard', 'home']),
  pageCommand('articles', '文章管理', adminPath('/articles'), Document, ['articles', 'posts']),
  {
    id: 'article-new',
    group: '操作',
    label: '写新文章',
    hint: '新建',
    keywords: ['write', 'new', 'editor', '创作'],
    icon: Plus,
    action: () => router.push({ name: 'ArticleNew' })
  },
  pageCommand('categories', '分类管理', adminPath('/categories'), Collection, ['category']),
  pageCommand('tags', '标签管理', adminPath('/tags'), PriceTag, ['tag']),
  pageCommand('comments', '评论管理', adminPath('/comments'), ChatLineSquare, ['comment', 'review']),
  pageCommand('guestbook', '留言板', adminPath('/guestbook'), ChatDotSquare, ['guestbook', 'message']),
  pageCommand('friend-links', '友链管理', adminPath('/friend-links'), Link, ['links', 'friend']),
  pageCommand('recycle-bin', '回收站', adminPath('/recycle-bin'), Delete, ['recycle', 'trash']),
  pageCommand('access', '访问数据', adminPath('/access'), TrendCharts, ['analytics', 'visit', 'stats', '数据']),
  pageCommand('settings', '系统设置', adminPath('/settings'), Setting, ['settings', 'config', '配置']),
  pageCommand('media', '素材库', adminPath('/media'), PictureFilled, ['media', 'image', 'upload', '图片']),
  pageCommand('operation-logs', '操作日志', adminPath('/operation-logs'), EditPen, ['logs', 'audit', '日志']),
  pageCommand('profile', '个人设置', adminPath('/profile'), UserFilled, ['profile', 'account', '密码']),
  {
    id: 'toggle-theme',
    group: '操作',
    label: isDark.value ? '切换到亮色模式' : '切换到深色模式',
    keywords: ['theme', 'dark', 'light', '主题'],
    icon: isDark.value ? Sunny : Moon,
    action: (event) => toggle(event)
  },
  {
    id: 'open-site',
    group: '操作',
    label: '返回博客首页',
    keywords: ['site', 'front', '前台'],
    icon: Back,
    action: () => window.open('/', '_blank', 'noopener,noreferrer')
  },
  {
    id: 'logout',
    group: '操作',
    label: '退出登录',
    keywords: ['logout', 'signout', '退出'],
    icon: SwitchButton,
    action: () => handleLogout()
  }
])

// 命令面板内直接搜索文章：输入关键词后回车即可进入编辑
async function searchArticles(query) {
  try {
    const res = await getAdminArticles({ page: 1, size: 6, keyword: query })
    const records = res?.data?.records || []
    return records.map((a) => ({
      id: 'article-' + a.id,
      group: '文章',
      label: a.title,
      hint: a.status === 'published' ? '已发布' : a.status === 'private' ? '私密' : a.status === 'scheduled' ? '定时' : '草稿',
      icon: Document,
      action: () => router.push({ name: 'ArticleEdit', params: { id: a.id } })
    }))
  } catch {
    return []
  }
}

function onGlobalKeydown(e) {
  if ((e.metaKey || e.ctrlKey) && !e.altKey && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    paletteOpen.value = !paletteOpen.value
  }
}

// 悬停/聚焦后台菜单时提前加载对应页面代码并取好首屏数据，点击即可直接渲染完整内容
function warm(path) {
  if (path !== ADMIN_ROOT) preloadPathComponents(router, path)
  prefetchAdminPathData(adminSubPath(path)).catch(() => {})
}

// 后台主题作用域：所有 Element Plus 覆盖样式仅在此 class 存在时生效，不影响前台
onMounted(() => {
  document.documentElement.classList.add('admin-theme')
  preloadAdminRoutes(router)
  loadNavBadges()
  window.addEventListener('keydown', onGlobalKeydown)
})

onBeforeUnmount(() => {
  document.documentElement.classList.remove('admin-theme')
  window.removeEventListener('keydown', onGlobalKeydown)
})

function handleLogout() {
  authStore.logout()
  router.push(LOGIN_PATH)
}
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
  background: var(--admin-bg);
}

/* ---------- 左侧栏 ---------- */
.admin-aside {
  position: sticky;
  top: 0;
  align-self: flex-start;
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--admin-sidebar);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  border-right: 1px solid var(--admin-border);
  overflow: hidden;
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 20px 20px 16px;
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--admin-ink-contrast);
  background: var(--admin-ink);
  box-shadow: none;
  flex-shrink: 0;
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  min-width: 0;
}

.brand-name {
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.01em;
  color: var(--color-text-primary);
}

.brand-sub {
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.04em;
  color: var(--color-text-tertiary);
}

.admin-nav {
  flex: 1;
  overflow-y: auto;
  padding: 0 10px 12px;
}

.nav-toggle { display: none; }
.drawer-close { display: none; }
.admin-nav-mask { display: none; }

.nav-caption {
  padding: 6px 10px 6px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: var(--color-text-tertiary);
}

.nav-caption--inner {
  margin-top: 10px;
}

.admin-aside :deep(.el-menu) {
  border-right: none;
  background: transparent;
}

.admin-aside :deep(.el-menu-item) {
  height: 42px;
  line-height: 42px;
  padding: 0 12px !important;
  margin: 2px 0;
  border-radius: 10px;
  color: var(--color-text-secondary);
  font-size: 13.5px;
  font-weight: 500;
  transition: background-color 0.16s ease, color 0.16s ease;
}

.admin-aside :deep(.el-menu-item .el-icon) {
  width: 18px;
  font-size: 17px;
  margin-right: 9px;
  color: var(--color-text-tertiary);
  transition: color 0.16s ease;
}

.admin-aside :deep(.el-menu-item:hover) {
  background: var(--admin-hover);
  color: var(--color-text-primary);
}

.admin-aside :deep(.el-menu-item:hover .el-icon) {
  color: var(--color-text-secondary);
}

.admin-aside :deep(.el-menu-item.is-active) {
  background: var(--admin-tint);
  color: var(--el-color-primary);
  font-weight: 600;
}

.admin-aside :deep(.el-menu-item.is-active .el-icon) {
  color: var(--el-color-primary);
}
.nav-badge {
  margin-left: auto;
  min-width: 19px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--el-color-primary);
  color: var(--admin-ink-contrast);
  font-size: 10.5px;
  font-weight: 650;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}
.nav-badge--muted {
  background: var(--admin-surface-3);
  color: var(--color-text-secondary);
}

.admin-aside-foot {
  padding: 12px 14px 16px;
  border-top: 1px solid var(--admin-border);
}

.back-site {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-secondary);
  text-decoration: none;
  transition: background-color 0.16s ease, color 0.16s ease;
}

.back-site:hover {
  background: var(--admin-hover);
  color: var(--color-text-primary);
  text-decoration: none;
}

/* ---------- 主区域 ---------- */
.admin-body {
  min-width: 0;
  background: var(--admin-bg);
}

.admin-header {
  position: sticky;
  top: 0;
  z-index: 20;
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 32px;
  background: var(--admin-frost);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  border-bottom: 1px solid var(--admin-border);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  min-width: 0;
}

.crumb-root {
  color: var(--color-text-tertiary);
  text-decoration: none;
  border-radius: 6px;
  padding: 2px 4px;
  margin-left: -4px;
  transition: color 0.14s ease, background-color 0.14s ease;
}
.crumb-root:hover {
  color: var(--color-text-primary);
  background: var(--admin-hover);
}

.crumb-sep {
  color: var(--color-text-tertiary);
  opacity: 0.6;
}

.crumb-current {
  font-weight: 600;
  color: var(--color-text-primary);
  letter-spacing: -0.005em;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cmdk-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  padding: 0 8px 0 11px;
  border-radius: 10px;
  border: 1px solid var(--admin-border);
  background: var(--admin-surface);
  color: var(--color-text-tertiary);
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  transition: border-color 0.16s ease, background-color 0.16s ease, color 0.16s ease;
}
.cmdk-trigger:hover {
  border-color: var(--admin-border-strong);
  background: var(--admin-surface-2);
  color: var(--color-text-secondary);
}
.cmdk-trigger-text { white-space: nowrap; }
.cmdk-trigger-kbd {
  display: inline-flex;
  align-items: center;
  height: 20px;
  padding: 0 5px;
  border-radius: 5px;
  border: 1px solid var(--admin-border);
  background: var(--admin-surface-2);
  color: var(--color-text-tertiary);
  font-family: inherit;
  font-size: 10.5px;
  font-weight: 600;
}

.icon-btn {
  width: 34px;
  height: 34px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: var(--color-text-secondary);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  transition: background-color 0.16s ease, color 0.16s ease;
}

.icon-btn:hover {
  background: var(--admin-hover);
  color: var(--color-text-primary);
}

.icon-btn--danger:hover {
  background: var(--admin-danger-bg);
  color: var(--admin-danger);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 34px;
  padding: 0 12px 0 4px;
  border-radius: 999px;
  background: var(--admin-surface);
  border: 1px solid var(--admin-border);
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.03);
}
.user-chip--btn {
  font-family: inherit;
  cursor: pointer;
  transition: border-color 0.16s ease, background-color 0.16s ease;
}
.user-chip--btn:hover {
  border-color: var(--admin-border-strong);
  background: var(--admin-surface-2);
}
.user-chip-caret {
  color: var(--color-text-tertiary);
  margin-left: -2px;
  flex-shrink: 0;
}
.user-avatar--lg {
  width: 34px;
  height: 34px;
  font-size: 14px;
}
.user-menu { min-width: 212px; }
.user-menu-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 8px 10px;
}
.user-menu-meta { min-width: 0; }
.user-menu-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.user-menu-role { font-size: 11.5px; color: var(--color-text-tertiary); margin-top: 1px; }
.user-menu-sep { height: 1px; margin: 5px 4px; background: var(--admin-border); }
.user-menu-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 9px;
  height: 36px;
  padding: 0 9px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--color-text-primary);
  font-family: inherit;
  font-size: 13px;
  font-weight: 500;
  text-align: left;
  cursor: pointer;
  transition: background-color 0.14s ease, color 0.14s ease;
}
.user-menu-item:hover { background: var(--admin-hover); }
.user-menu-item .el-icon { font-size: 15px; color: var(--color-text-secondary); }
.user-menu-item--danger,
.user-menu-item--danger .el-icon { color: var(--admin-danger); }
.user-menu-item--danger:hover { background: var(--admin-danger-bg); }

.user-avatar {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: var(--admin-gradient);
}

.user-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-primary);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.admin-main {
  min-width: 0;
  background: transparent;
  padding: 26px 32px 48px;
}

.admin-main > :deep(*) {
  max-width: 1240px;
  margin-left: auto;
  margin-right: auto;
}

@media (max-width: 900px) {
  .admin-aside {
    position: fixed;
    top: 0;
    left: 0;
    bottom: 0;
    z-index: 60;
    width: 252px !important;
    transform: translateX(-102%);
    transition: transform 0.26s cubic-bezier(0.22, 0.85, 0.25, 1);
    box-shadow: 12px 0 40px rgba(0, 0, 0, 0.18);
    background: var(--admin-surface);
  }
  .admin-aside.is-mobile-open {
    transform: translateX(0);
  }
  .admin-nav-mask {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 55;
    background: rgba(0, 0, 0, 0.38);
    backdrop-filter: blur(2px);
  }
  .nav-toggle {
    display: inline-flex;
    margin-right: 4px;
  }
  .drawer-close {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    margin-left: auto;
    width: 30px;
    height: 30px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: var(--color-text-secondary);
    cursor: pointer;
  }
  .drawer-close:hover { background: var(--admin-hover); }
  .admin-header {
    padding: 0 16px;
  }
  .cmdk-trigger-text, .cmdk-trigger-kbd {
    display: none;
  }
  .cmdk-trigger {
    width: 34px;
    height: 34px;
    padding: 0;
    justify-content: center;
    border-radius: 50%;
  }
  .admin-main {
    padding: 18px 16px 32px;
  }
  .user-name {
    display: none;
  }
  .user-chip {
    padding: 0 3px;
  }
}
</style>
