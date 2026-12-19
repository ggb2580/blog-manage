<template>
  <el-container class="admin-layout">
    <el-aside class="admin-aside" width="220px">
      <div class="admin-logo">博客管理</div>
      <el-menu
        :default-active="route.path"
        router
      >
        <el-menu-item index="/admin" @mouseenter="warm('/admin')" @focus="warm('/admin')">
          <el-icon><DataBoard /></el-icon>
          <span>仪表盘</span>
        </el-menu-item>
        <el-menu-item index="/admin/articles" @mouseenter="warm('/admin/articles')" @focus="warm('/admin/articles')">
          <el-icon><Document /></el-icon>
          <span>文章管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/categories" @mouseenter="warm('/admin/categories')" @focus="warm('/admin/categories')">
          <el-icon><Collection /></el-icon>
          <span>分类管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/tags" @mouseenter="warm('/admin/tags')" @focus="warm('/admin/tags')">
          <el-icon><PriceTag /></el-icon>
          <span>标签管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/comments" @mouseenter="warm('/admin/comments')" @focus="warm('/admin/comments')">
          <el-icon><ChatLineSquare /></el-icon>
          <span>评论管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/access" @mouseenter="warm('/admin/access')" @focus="warm('/admin/access')">
          <el-icon><TrendCharts /></el-icon>
          <span>访问数据</span>
        </el-menu-item>
        <el-menu-item index="/admin/settings" @mouseenter="warm('/admin/settings')" @focus="warm('/admin/settings')">
          <el-icon><Setting /></el-icon>
          <span>系统设置</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="admin-header">
        <div class="header-left">
          <button class="theme-toggle" @click="toggle" :title="isDark ? '切换到亮色模式' : '切换到深色模式'">
            <svg v-if="!isDark" xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="5"/><path d="M12 1v2M12 21v2M4.22 4.22l1.42 1.42M18.36 18.36l1.42 1.42M1 12h2M21 12h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42"/></svg>
            <svg v-else xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>
          </button>
        </div>
        <el-button type="text" @click="handleLogout">退出登录</el-button>
      </el-header>
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { onMounted } from 'vue'
import { useAuthStore } from '../../stores/auth'
import { useDarkMode } from '../../composables/useDarkMode'
import { preloadPathComponents, preloadAdminRoutes } from '../../router/preload'
import { prefetchAdminPathData } from '../../api/adminData'
import { DataBoard, Document, Collection, PriceTag, ChatLineSquare, TrendCharts, Setting } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const { isDark, toggle } = useDarkMode()

// 悬停/聚焦后台菜单时提前加载对应页面代码并取好首屏数据，点击即可直接渲染完整内容
function warm(path) {
  if (path !== '/admin') preloadPathComponents(router, path)
  prefetchAdminPathData(path).catch(() => {})
}

onMounted(() => {
  preloadAdminRoutes(router)
})

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
}

/* 左侧菜单固定在视口，内容区滚动时不会随页面滚走 */
.admin-aside {
  position: sticky;
  top: 0;
  align-self: flex-start;
  height: 100vh;
  overflow-y: auto;
  background: var(--color-bg-card);
  border-right: 1px solid var(--color-border);
}

.admin-logo {
  height: 56px;
  line-height: 56px;
  text-align: center;
  color: var(--color-text-primary);
  font-size: var(--font-size-lg);
  font-weight: 600;
  letter-spacing: -0.01em;
  border-bottom: 1px solid var(--color-border-light);
}

.admin-aside :deep(.el-menu) {
  border-right: none;
  background: var(--color-bg-card);
}

.admin-aside :deep(.el-menu-item) {
  height: 44px;
  line-height: 44px;
  padding-left: 24px !important;
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  border-radius: 0;
  margin: 2px 0;
  transition: all var(--transition-fast);
}

.admin-aside :deep(.el-menu-item:hover) {
  background: rgba(0, 113, 227, 0.06);
  color: var(--color-text-primary);
}

.admin-aside :deep(.el-menu-item.is-active) {
  color: var(--color-primary);
  background: rgba(0, 113, 227, 0.1);
  font-weight: 500;
}

.admin-header {
  position: sticky;
  top: 0;
  z-index: 10;
  background: var(--frosted-bg);
  backdrop-filter: blur(var(--frosted-blur));
  -webkit-backdrop-filter: blur(var(--frosted-blur));
  border-bottom: 1px solid var(--color-border);
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--spacing-xl);
}

.admin-main {
  min-width: 0;
  background: var(--color-bg);
  padding: var(--spacing-xl);
}

.header-left {
  display: flex;
  align-items: center;
}

.theme-toggle {
  background: transparent;
  border: none;
  border-radius: var(--radius-full);
  width: 36px;
  height: 36px;
  padding: 0;
  cursor: pointer;
  color: var(--color-text-secondary);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background var(--transition-fast), color var(--transition-fast);
}

.theme-toggle:hover {
  background: rgba(0, 0, 0, 0.05);
  color: var(--color-text-primary);
}

[data-theme='dark'] .theme-toggle:hover {
  background: rgba(255, 255, 255, 0.08);
}
</style>
