<template>
  <div class="live2d-switch" @click="toggleVisible">
    <svg v-if="visible" xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
      <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94"/><path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19"/><line x1="1" y1="1" x2="23" y2="23"/>
    </svg>
    <svg v-else xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
      <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>
    </svg>
    <span class="live2d-switch-tip">{{ visible ? '隐藏' : '显示' }}看板娘</span>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const visible = ref(true)

// 模型路径 —— 本地化，无需 CDN
const MODEL_PATH = '/live2d/shizuku/shizuku.model.json'

/**
 * 可选模型（需先安装对应 npm 包并复制到 public/live2d/ 目录）：
 * shizuku  — /live2d/shizuku/shizuku.model.json
 * haru     — /live2d/haru/haru.model.json
 * miku     — /live2d/miku/miku.model.json
 */

function getContainer() {
  return document.getElementById('live2d-widget')
}

function isNarrowScreen() {
  return window.innerWidth <= 768
}

function syncVisibility() {
  const el = getContainer()
  if (!el) return
  // 窄屏（含横屏手机/小平板）隐藏看板娘，避免遮挡正文
  const hide = !visible.value || route.path.startsWith('/admin') || isNarrowScreen()
  el.style.display = hide ? 'none' : ''
}

function toggleVisible() {
  visible.value = !visible.value
  syncVisibility()
}

onMounted(async () => {
  try {
    const { L2Dwidget } = await import('live2d-widget')
    L2Dwidget.init({
      model: { jsonPath: MODEL_PATH },
      display: {
        superSample: 2,
        width: 160,
        height: 320,
        position: 'right',
        hOffset: 0,
        vOffset: 0,
      },
      mobile: { show: false },
      react: { opacityDefault: 0.85, opacityOnHover: 1 },
      log: false,
    })
    // 等模型初始化完成再同步可见性
    setTimeout(syncVisibility, 1500)
  } catch (e) {
    console.warn('Live2D 加载失败，不影响页面正常使用:', e)
  }
  window.addEventListener('resize', syncVisibility)
})

watch(() => route.path, () => syncVisibility())

onBeforeUnmount(() => {
  window.removeEventListener('resize', syncVisibility)
  if (window.L2Dwidget?.destroy) {
    window.L2Dwidget.destroy()
  }
})
</script>

<style scoped>
.live2d-switch {
  position: fixed;
  bottom: 20px;
  right: 12px;
  z-index: 10000;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--color-bg-secondary, #f0f0f0);
  border: 1px solid var(--color-border, #e0e0e0);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--color-text-secondary, #666);
  transition: all 0.25s ease;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}
.live2d-switch:hover {
  background: var(--color-primary, #409eff);
  color: #fff;
  border-color: var(--color-primary, #409eff);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.25);
  transform: scale(1.08);
}
.live2d-switch-tip {
  position: absolute;
  right: 48px;
  white-space: nowrap;
  background: rgba(0, 0, 0, 0.65);
  color: #fff;
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 4px;
  pointer-events: none;
  opacity: 0;
  transition: opacity 0.2s;
}
.live2d-switch:hover .live2d-switch-tip {
  opacity: 1;
}
[data-theme='dark'] .live2d-switch {
  background: var(--color-bg-secondary, #2a2a2a);
  border-color: var(--color-border, #404040);
}
</style>
