<template>
  <ElConfigProvider :locale="zhCn">
    <DynamicBackground />
    <router-view />
    <Live2D />
    <ToastHost />
  </ElConfigProvider>
</template>

<script setup>
import { onMounted } from 'vue'
import { ElConfigProvider } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import router from './router'
import { useSiteStore } from './stores/site'
import Live2D from './components/Live2D.vue'
import DynamicBackground from './components/blog/DynamicBackground.vue'
import ToastHost from './components/common/ToastHost.vue'
import { prefetchNavData } from './api/content'
import { preloadPublicRoutes } from './router/preload'
import { isAdminPath } from './router/adminPath'

const siteStore = useSiteStore()

function scheduleWarmup() {
  const run = () => {
    // 预取前台导航页数据：点击菜单时首帧直接渲染完整内容，不出现空页/骨架闪烁
    if (!isAdminPath(router.currentRoute.value.path)) {
      prefetchNavData()
    }
    // 预加载前台页面代码，第一次切换菜单无需等待模块下载
    preloadPublicRoutes(router)
  }
  if (typeof window.requestIdleCallback === 'function') {
    window.requestIdleCallback(run, { timeout: 3000 })
  } else {
    setTimeout(run, 800)
  }
}

onMounted(() => {
  siteStore.fetchSettings()
  scheduleWarmup()
})
</script>
