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

const route = useRoute()
const visible = ref(true)
// 看板娘只在首页显示：其它页面正文会被它遮挡，右下角的显隐开关也只在首页出现
const narrow = ref(isNarrowScreen())
const showSwitch = computed(() => isHomePath(route.path) && !narrow.value)

// 模型路径 —— 本地化，无需 CDN
const MODEL_PATH = '/live2d/shizuku/shizuku.model.json'

// widget 初始化配置：初始创建与重建共用，避免两处配置不一致
const WIDGET_OPTIONS = {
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
}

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
// 滚动时只暂停看板娘的 WebGL 渲染（画面定格在最后一帧，始终可见），不再隐藏/淡出：
// 看板娘只在首页显示且不遮挡正文，隐藏反而会造成滑动时消失/出现的困扰。
// 实测看板娘常驻渲染会让滚动帧率从 ~55fps 掉到 ~28fps，暂停渲染即可省性能又不影响观感。
// 与“页面隐藏/手动隐藏”的暂停相互独立，任一原因暂停都应停止渲染。
let scrollPaused = false
let visibilityPaused = false
let scrollStopTimer = null
function applyPauseState() {
  setLive2dPaused(scrollPaused || visibilityPaused)
}
function handleScrollPause() {
  if (!initialized) return
  if (!scrollPaused) {
    scrollPaused = true
    applyPauseState()
  }
  // 停止滚动 180ms 后恢复渲染；画面全程可见，不存在“出现/消失”的突兀感
  if (scrollStopTimer) clearTimeout(scrollStopTimer)
  scrollStopTimer = setTimeout(() => {
    scrollStopTimer = null
    scrollPaused = false
    applyPauseState()
  }, 180)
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

// ===== 看板娘渲染自愈 =====
// 切换明暗主题会触发大规模样式重算/合成层重建，WebGL canvas 偶发进入错乱状态
// （典型表现：脸部消失、五官散开），且无法自行恢复，只能刷新页面。
// 这里在主题切换与 WebGL 上下文丢失时主动重建看板娘，等价于“无感刷新”。
let rebuilding = false
let rebuildTimer = null
let contextLostHandler = null
let contextRestoredHandler = null
let themeObserver = null

// 给当前 canvas 绑定 WebGL 上下文丢失/恢复监听
function bindCanvasContextEvents() {
  const canvas = document.getElementById('live2dcanvas')
  if (!canvas) return
  // canvas 可能被重建，先移除旧监听避免重复
  if (contextLostHandler) canvas.removeEventListener('webglcontextlost', contextLostHandler)
  if (contextRestoredHandler) canvas.removeEventListener('webglcontextrestored', contextRestoredHandler)
  contextLostHandler = (e) => {
    // 阻止默认行为，允许浏览器恢复上下文
    e.preventDefault()
    scheduleRebuild(120)
  }
  contextRestoredHandler = () => scheduleRebuild(120)
  canvas.addEventListener('webglcontextlost', contextLostHandler, false)
  canvas.addEventListener('webglcontextrestored', contextRestoredHandler, false)
}

// 延迟重建：合并短时间内多次触发（如主题切换 + 上下文恢复）
function scheduleRebuild(delay = 150) {
  if (!initialized && !initializing) return
  if (rebuildTimer) clearTimeout(rebuildTimer)
  rebuildTimer = setTimeout(() => {
    rebuildTimer = null
    rebuildLive2D()
  }, delay)
}

// 彻底重建看板娘：移除旧容器 + 重新 init，恢复干净的 WebGL 状态
async function rebuildLive2D() {
  if (rebuilding || !shouldShow()) return
  rebuilding = true
  try {
    // 清理旧的 widget 容器，让 live2d-widget 重新创建 canvas
    const old = getContainer()
    if (old && old.parentNode) old.parentNode.removeChild(old)
    const { L2Dwidget } = await import('live2d-widget')
    if (!shouldShow()) return
    // 先解除 rAF 暂停，重建时让新实例正常渲染
    rafPaused = false
    pendingTick = null
    L2Dwidget.init(WIDGET_OPTIONS)
    // 等新 canvas 创建后再绑定上下文事件，并同步可见性
    setTimeout(() => {
      bindCanvasContextEvents()
      syncVisibility()
    }, 300)
  } catch (e) {
    console.warn('Live2D 重建失败:', e)
  } finally {
    rebuilding = false
  }
}

// 主题变化时重建，避免主题切换导致的渲染错乱
function onThemeChange() {
  if (!initialized) return
  scheduleRebuild(200)
}

function isNarrowScreen() {
  return window.innerWidth <= 768
}

// 只在首页显示：文章/分类/归档/关于等页面正文会被看板娘遮挡，后台与登录页同样不显示
function isHomePath(path) {
  return path === '/'
}

function shouldShow() {
  return visible.value && isHomePath(route.path) && !isNarrowScreen()
}

function syncVisibility() {
  const show = shouldShow()
  const el = getContainer()
  if (el) {
    // 非首页、窄屏或手动隐藏时不显示看板娘
    el.style.display = show ? '' : 'none'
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
    L2Dwidget.init(WIDGET_OPTIONS)
    initialized = true
    // 隐藏期间（如后台）暂停渲染循环，避免空转占用主线程
    visibilityPaused = !shouldShow()
    applyPauseState()
    // 等模型初始化完成再绑定 context 事件并同步可见性
    setTimeout(() => {
      bindCanvasContextEvents()
      syncVisibility()
    }, 1500)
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
  // 监听主题切换：重建看板娘，防止主题切换导致的渲染错乱（脸消失/五官散开）
  themeObserver = new MutationObserver((mutations) => {
    for (const m of mutations) {
      if (m.attributeName === 'data-theme') {
        onThemeChange()
        break
      }
    }
  })
  themeObserver.observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme'] })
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
  if (rebuildTimer) clearTimeout(rebuildTimer)
  if (themeObserver) { themeObserver.disconnect(); themeObserver = null }
  const canvas = document.getElementById('live2dcanvas')
  if (canvas) {
    if (contextLostHandler) canvas.removeEventListener('webglcontextlost', contextLostHandler)
    if (contextRestoredHandler) canvas.removeEventListener('webglcontextrestored', contextRestoredHandler)
  }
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
