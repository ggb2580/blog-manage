<template>
  <header class="blog-header">
    <div class="header-inner">
      <router-link to="/" class="logo">{{ siteStore.siteTitle || '个人博客' }}</router-link>
      <nav class="nav" v-if="!simple">
        <router-link to="/"><el-icon><HomeFilled /></el-icon>首页</router-link>
        <router-link to="/categories"><el-icon><Collection /></el-icon>分类</router-link>
        <router-link to="/tags"><el-icon><PriceTag /></el-icon>标签</router-link>
        <router-link to="/archives"><el-icon><Clock /></el-icon>归档</router-link>
        <router-link to="/search"><el-icon><Search /></el-icon>搜索</router-link>
        <router-link to="/about"><el-icon><InfoFilled /></el-icon>关于</router-link>
      </nav>
      <div class="header-actions">
        <a href="/api/rss" class="rss-link" title="RSS 订阅" target="_blank" rel="noopener">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><circle cx="4" cy="20" r="3"/><path d="M4 11a9 9 0 0 1 9 9h3c0-6.627-5.373-12-12-12v3zm0-7c8.837 0 16 7.163 16 16h3c0-10.493-8.507-19-19-19v3z"/></svg>
        </a>
        <button class="theme-toggle" @click="toggle" :title="isDark ? '切换到亮色模式' : '切换到深色模式'">
          <svg v-if="!isDark" xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="5"/><path d="M12 1v2M12 21v2M4.22 4.22l1.42 1.42M18.36 18.36l1.42 1.42M1 12h2M21 12h2M4.22 19.78l1.42-1.42M18.36 5.64l1.42-1.42"/></svg>
          <svg v-else xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>
        </button>
      </div>
    </div>
  </header>
</template>

<script setup>
import { HomeFilled, Collection, PriceTag, Clock, Search, InfoFilled } from '@element-plus/icons-vue'
import { useDarkMode } from '../composables/useDarkMode'
import { useSiteStore } from '../stores/site'

defineProps({
  simple: { type: Boolean, default: false }
})

const siteStore = useSiteStore()
const { isDark, toggle } = useDarkMode()
</script>

<style scoped>
.blog-header {
  position: sticky;
  top: 0;
  z-index: 100;
  height: 56px;
  background: var(--frosted-bg);
  backdrop-filter: blur(var(--frosted-blur));
  -webkit-backdrop-filter: blur(var(--frosted-blur));
  border-bottom: 1px solid var(--color-border);
}

.header-inner {
  max-width: var(--content-width-wide);
  height: 100%;
  margin: 0 auto;
  padding: 0 var(--spacing-xl);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.logo {
  font-size: 1.25rem;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: var(--color-text-primary);
  text-decoration: none;
}

.nav a {
  margin-left: var(--spacing-xl);
  font-size: var(--font-size-sm);
  font-weight: 400;
  letter-spacing: 0.01em;
  color: var(--color-text-secondary);
  text-decoration: none;
  transition: color var(--transition-fast);
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.nav a:hover,
.nav a.router-link-active {
  color: var(--color-primary);
  text-decoration: none;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.rss-link {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--color-text-tertiary);
  border-radius: var(--radius-full);
  transition: color var(--transition-fast), background var(--transition-fast);
}
.rss-link:hover {
  color: #f26522;
  background: rgba(242, 101, 34, 0.08);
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
  color: var(--color-text-primary);
}
</style>
