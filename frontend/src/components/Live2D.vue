<template>
  <div class="live2d-switch" v-show="showSwitch" @click="toggleVisible">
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
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute } from 'vue-router'
import { isAdminPath } from '../router/adminPath'

const route = useRoute()
const visible = ref(true)
// 窄屏或后台/登录页不显示看板娘时，右下角的显隐开关也一并隐藏
const narrow = ref(isNarrowScreen())
const showSwitch = computed(() => !isAdminPath(route.path) && !narrow.value)

// 模型路径 —— 本地化，无需 CDN
const MODEL_PATH = '/live2d/shizuku/shizuku.model.json'

/**
 * 可选模型（需先安装对应 npm 包并复制到 public/live2d/ 目录）：
 * shizuku  — /live2d/shizuku/shizuku.model.json
 * haru     — /live2d/haru/haru.model.json
 * miku     — /live2d/miku/miku.model.json
 */

let initialized = false
let initializing = false
let idleId = null
let loadHandler = null
// 滚动时暂停看板娘的 WebGL 渲染：实测看板娘常驻渲染会让滚动帧率从 ~55fps 掉到 ~28fps。
// 与“页面隐藏/手动隐藏”的暂停相互独立，任一原因暂停都应停止渲染。
let scrollPaused = false
let visibilityPaused = false
let scrollStopTimer = null
let scrollFadeTimer = null
// 滚动停止后要等 2 秒再让看板娘重新出现，避免鼠标一停下就立刻弹出
const SCROLL_IDLE_DELAY = 2000
// 淡入/淡出时长，让显隐过渡更柔和，不再瞬间闪现/消失
const SCROLL_FADE_MS = 600
function applyPauseState() {
  setLive2dPaused(scrollPaused || visibilityPaused)
}
// 在看板娘外层容器上做透明度过渡，不干扰 widget 自身对 canvas 透明度的控制
function setLive2dFade(hidden) {
  const el = getContainer()
  if (!el) return
  el.style.transition = `opacity ${SCROLL_FADE_MS}ms ease`
  el.style.opacity = hidden ? '0' : ''
}
function handleScrollPause() {
  if (!initialized) return
  const canvas = document.getElementById('live2dcanvas')
  if (!scrollPaused) {
    scrollPaused = true
    applyPauseState()
    // 先平滑淡出；淡出完成后再用 display:none 移除合成层，兼顾观感与滚动性能
    setLive2dFade(true)
    if (scrollFadeTimer) clearTimeout(scrollFadeTimer)
    scrollFadeTimer = setTimeout(() => {
      scrollFadeTimer = null
      if (scrollPaused && canvas) canvas.style.display = 'none'
    }, SCROLL_FADE_MS)
  }
  // 每次滚动都把“恢复显示”往后推，只有真正停下 SCROLL_IDLE_DELAY 后才执行
  if (scrollStopTimer) clearTimeout(scrollStopTimer)
  scrollStopTimer = setTimeout(() => {
    scrollStopTimer = null
    if (scrollFadeTimer) { clearTimeout(scrollFadeTimer); scrollFadeTimer = null }
    scrollPaused = false
    applyPauseState()
    if (canvas) canvas.style.display = ''
    const el = getContainer()
    if (el) void el.offsetWidth // 强制重排，保证从 display:none 恢复后过渡生效
    setLive2dFade(false)
  }, SCROLL_IDLE_DELAY)
}

// live2d-widget 的渲染循环是一个不断自我调度的 requestAnimationFrame，内部没有显隐判断：
// 即使容器 display:none（进入后台/点击隐藏），模型仍按帧更新 + WebGL 重绘，实测后台空闲时每 3 秒
// 占用主线程约 530ms。这里对其 rAF 做暂停/恢复：隐藏时不执行 tick，回到前台页面再继续。
let rafPatched = false
let rafPaused = false
let pendingTick = null
const nativeRaf = window.requestAnimationFrame ? window.requestAnimationFrame.bind(window) : null
const nativeCancelRaf = window.cancelAnimationFrame ? window.cancelAnimationFrame.bind(window) : null

function patchLive2dRaf() {
  if (rafPatched || !nativeRaf) return
  rafPatched = true
  window.requestAnimationFrame = function (cb, ...args) {
    // 看板娘的渲染循环是 live2d-widget 内部绑定的 `bound tick`（无额外参数），
    // 其它页面代码（滚动、动画等）不受影响。实测其 rAF 调用形如 requestAnimationFrame(bound tick)。
    const isLive2dTick = cb && cb.name === 'bound tick'
    if (isLive2dTick) {
      if (rafPaused) {
        pendingTick = cb
        return 0
      }
      return nativeRaf((ts) => {
        if (rafPaused) {
          pendingTick = cb
          return
        }
        cb(ts)
      })
    }
    return nativeRaf(cb, ...args)
  }
}

function restoreLive2dRaf() {
  if (rafPatched && nativeRaf) {
    window.requestAnimationFrame = nativeRaf
    rafPatched = false
  }
}

function setLive2dPaused(paused) {
  if (paused) {
    rafPaused = true
    return
  }
  if (!rafPaused) return
  rafPaused = false
  if (pendingTick && nativeRaf) {
    const tick = pendingTick
    pendingTick = null
    nativeRaf(tick)
  }
}

function getContainer() {
  return document.getElementById('live2d-widget')
}

function isNarrowScreen() {
  return window.innerWidth <= 768
}

function shouldShow() {
  // 后台与登录页不显示看板娘，也不需要初始化/继续渲染
  return visible.value && !isAdminPath(route.path) && !isNarrowScreen()
}

function syncVisibility() {
  const show = shouldShow()
  const el = getContainer()
  if (el) {
    // 窄屏（含横屏手机/小平板）、后台页面或手动隐藏时不显示看板娘
    el.style.display = show ? '' : 'none'
    // 手动重新显示时清掉滚动淡出残留的透明度，避免看板娘处于隐形状态
    if (show) el.style.opacity = ''
  }
  if (initialized) {
    visibilityPaused = !show
    applyPauseState()
  }
}

// 等首屏渲染与空闲后再加载模型，避免 1MB+ 模型资源与初始化长任务拖慢首屏
function scheduleInit() {
  if (initialized || initializing || !shouldShow()) return
  const start = () => {
    if (idleId !== null) { cancelIdle(); idleId = null }
    loadHandler = null
    initLive2D()
  }
  if (typeof window.requestIdleCallback === 'function') {
    idleId = window.requestIdleCallback(() => { idleId = null; start() }, { timeout: 2500 })
  } else {
    idleId = setTimeout(start, 1200)
  }
}

function cancelIdle() {
  if (idleId === null) return
  if (typeof window.cancelIdleCallback === 'function') window.cancelIdleCallback(idleId)
  else clearTimeout(idleId)
  idleId = null
}

async function initLive2D() {
  if (initialized || initializing || !shouldShow()) return
  initializing = true
  try {
    const { L2Dwidget } = await import('live2d-widget')
    // 加载期间状态可能已变化（切到后台/隐藏/缩窄），此时不创建看板娘
    if (!shouldShow()) return
    patchLive2dRaf()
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
    initialized = true
    // 隐藏期间（如后台）暂停渲染循环，避免空转占用主线程
    visibilityPaused = !shouldShow()
    applyPauseState()
    // 等模型初始化完成再同步可见性
    setTimeout(syncVisibility, 1500)
  } catch (e) {
    console.warn('Live2D 加载失败，不影响页面正常使用:', e)
  } finally {
    initializing = false
  }
}

function handleResize() {
  narrow.value = isNarrowScreen()
  syncVisibility()
  if (shouldShow()) scheduleInit()
}

function toggleVisible() {
  visible.value = !visible.value
  syncVisibility()
  if (visible.value) scheduleInit()
}

onMounted(() => {
  narrow.value = isNarrowScreen()
  // 首次进入先等页面加载完成，空闲时再初始化
  if (document.readyState === 'complete') {
    scheduleInit()
  } else {
    loadHandler = () => { loadHandler = null; scheduleInit() }
    window.addEventListener('load', loadHandler, { once: true })
  }
  window.addEventListener('resize', handleResize)
  // 滚动时暂停看板娘渲染，减少对主线程/合成器的抢占，保持页面滚动流畅
  window.addEventListener('scroll', handleScrollPause, { passive: true })
})

watch(() => route.path, () => {
  syncVisibility()
  if (shouldShow()) scheduleInit()
})

onBeforeUnmount(() => {
  cancelIdle()
  restoreLive2dRaf()
  if (loadHandler) window.removeEventListener('load', loadHandler)
  window.removeEventListener('resize', handleResize)
  window.removeEventListener('scroll', handleScrollPause)
  if (scrollStopTimer) clearTimeout(scrollStopTimer)
  if (scrollFadeTimer) clearTimeout(scrollFadeTimer)
  if (window.L2Dwidget?.destroy) {
    window.L2Dwidget.destroy()
  }
})
</script>

<style scoped>
.live2d-switch {
  position: fixed;
  /* 与右下角悬浮按钮（明暗切换 / 回到顶部）排成同一列，位于最下方，避免压到页脚文字 */
  bottom: 90px;
  right: 30px;
  z-index: 10000;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #ffffff;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #2f8cff;
  transition: background-color 0.3s, color 0.3s, box-shadow 0.3s;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.1), 0 5px 20px rgba(0, 0, 0, 0.2);
}
.live2d-switch:hover {
  color: #0a74ff;
  box-shadow: 0 0 12px rgba(47, 140, 255, 0.25), 0 8px 24px rgba(0, 0, 0, 0.24);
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
  background: #1c1e2a;
  color: #6cb0ff;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.35), 0 5px 20px rgba(0, 0, 0, 0.55);
}
[data-theme='dark'] .live2d-switch:hover {
  background: #242738;
  color: #8cc4ff;
}
</style>
