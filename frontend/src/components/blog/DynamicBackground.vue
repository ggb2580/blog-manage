<template>
  <div
    v-if="!isAdminPage && siteStore.bgReady"
    class="dynamic-bg"
    :class="{ 'is-dark': isDark, 'is-ribbons': bgType === 'ribbons' }"
    :style="bgStyle"
  >
    <!-- 暗夜模式：深空极光底层（不依赖后台配色，避免纯黑底或浅色渐变在暗色下失衡） -->
    <div v-if="isDark && !bgImage && bgType !== 'ribbons'" class="dark-aurora" aria-hidden="true">
      <span class="da-blob da-1"></span>
      <span class="da-blob da-2"></span>
      <span class="da-blob da-3"></span>
      <span class="da-grid"></span>
    </div>
    <!-- 渐变动画模式（暗夜模式下由极光层接管，不再叠加用户配置的浅色渐变） -->
    <div v-if="bgType === 'gradient' && !isDark" class="gradient-bg" :style="gradientStyle" />
    <!-- 粒子模式 -->
    <canvas v-else-if="bgType === 'particles'" ref="canvasRef" class="particles-canvas" />
    <!-- 流动彩带模式：参考 blog.pee.ee 的 Ribbons 背景；受"显示范围"配置限制 -->
    <canvas v-else-if="bgType === 'ribbons' && !bgImage && showRibbons" ref="ribbonsCanvasRef" class="ribbons-canvas" />
    <!-- 纯色模式（暗夜模式下由极光层接管） -->
    <div v-else-if="!isDark" class="solid-bg" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { useSiteStore } from '../../stores/site'
import { useDarkMode } from '../../composables/useDarkMode'
import { isAdminPath } from '../../router/adminPath'
import { RibbonBackground } from '../../utils/ribbons'

const route = useRoute()
const siteStore = useSiteStore()
const { isDark } = useDarkMode()

const canvasRef = ref(null)
const ribbonsCanvasRef = ref(null)
const isAdminPage = computed(() => isAdminPath(route.path))

const bgType = computed(() => siteStore.bgType || 'gradient')
const bgColors = computed(() => {
  const c = siteStore.bgColors
  return Array.isArray(c) && c.length >= 2 ? c : ['#667eea', '#764ba2']
})
const bgImage = computed(() => siteStore.bgImage || '')

const bgStyle = computed(() => {
  if (bgImage.value) {
    return {
      backgroundImage: `url(${bgImage.value})`,
      backgroundSize: 'cover',
      backgroundPosition: 'center',
      backgroundAttachment: 'fixed'
    }
  }
  return {}
})

// 渐变动画改由 transform 驱动（合成层动画，不触发每帧重绘整屏背景）：
// 画布为 4 倍视口大小的渐变块，平移 -75% 等价于原先 background-position 0%→100%→0% 的位移，视觉一致
const gradientStyle = computed(() => ({
  background: `linear-gradient(135deg, ${bgColors.value[0]}, ${bgColors.value[1]}, ${bgColors.value[0]})`,
}))

// --- 流动彩带背景（参考站同款） ---
const ribbonCount = computed(() => siteStore.ribbonCount || 3)
const ribbonSpeed = computed(() => siteStore.ribbonSpeed || 200)
const ribbonAlpha = computed(() => siteStore.ribbonAlpha || 0.65)
const ribbonPalette = computed(() => siteStore.ribbonPalette || 'rainbow')
// 变化节奏：越小越慢越柔和；默认 0.5（约为原速的一半，避免晃眼）
const ribbonRhythm = computed(() => siteStore.ribbonRhythm || 0.5)
// 显示范围：home=仅首页（默认，避免彩带在文章/关于等页面被不透明卡片盖住还空耗性能），all=全站前台
const ribbonScope = computed(() => siteStore.ribbonScope || 'home')
const isHomePage = computed(() => route.path === '/')
const showRibbons = computed(() => ribbonScope.value === 'all' || isHomePage.value)
let ribbonBg = null

function initRibbons() {
  const canvas = ribbonsCanvasRef.value
  if (!canvas || prefersReducedMotion()) return
  stopRibbons()
  ribbonBg = new RibbonBackground(canvas, {
    count: ribbonCount.value,
    speed: ribbonSpeed.value,
    alpha: ribbonAlpha.value,
    palette: ribbonPalette.value,
    rhythm: ribbonRhythm.value,
    colors: bgColors.value
  })
  ribbonBg.start()
}

function stopRibbons() {
  if (ribbonBg) ribbonBg.stop()
  ribbonBg = null
}

// --- Canvas 粒子系统 ---
let particles = []
let animationId = null
let isAnimating = false

class Particle {
  constructor(w, h, colors) {
    this.reset(w, h, colors)
  }

  reset(w, h, colors) {
    this.x = Math.random() * w
    this.y = Math.random() * h
    this.vx = (Math.random() - 0.5) * 0.6
    this.vy = (Math.random() - 0.5) * 0.6
    this.size = Math.random() * 3 + 2
    this.opacity = Math.random() * 0.4 + 0.2
    const c = colors[Math.floor(Math.random() * colors.length)]
    this.color = c
  }

  update(w, h) {
    this.x += this.vx
    this.y += this.vy
    if (this.x < 0 || this.x > w) this.vx *= -1
    if (this.y < 0 || this.y > h) this.vy *= -1
  }

  draw(ctx) {
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2)
    ctx.fillStyle = this.color
    ctx.globalAlpha = this.opacity
    ctx.fill()
  }
}

function initParticles() {
  const canvas = canvasRef.value
  if (!canvas) return

  const ctx = canvas.getContext('2d')
  const w = (canvas.width = window.innerWidth)
  const h = (canvas.height = window.innerHeight)

  const count = Math.min(120, Math.max(20, Number(siteStore.particleCount) || 60))
  particles = []
  for (let i = 0; i < count; i++) {
    particles.push(new Particle(w, h, bgColors.value))
  }

  let lastTime = 0
  const fps = 30
  const interval = 1000 / fps

  function animate(time) {
    if (!isAnimating) return
    animationId = requestAnimationFrame(animate)

    if (time - lastTime < interval) return
    lastTime = time

    ctx.clearRect(0, 0, w, h)
    for (const p of particles) {
      p.update(w, h)
      p.draw(ctx)
    }
  }

  isAnimating = true
  animationId = requestAnimationFrame(animate)
}

function stopParticles() {
  isAnimating = false
  if (animationId) {
    cancelAnimationFrame(animationId)
    animationId = null
  }
  particles = []
}

// 窗口大小变化时重置粒子
function handleResize() {
  if (bgType.value !== 'particles' || !canvasRef.value) return
  const canvas = canvasRef.value
  canvas.width = window.innerWidth
  canvas.height = window.innerHeight
  const w = canvas.width
  const h = canvas.height
  for (const p of particles) {
    p.x = Math.min(p.x, w)
    p.y = Math.min(p.y, h)
  }
}

// visibility change 时暂停/恢复
function handleVisibility() {
  if (bgType.value !== 'particles') return
  if (document.hidden) {
    stopParticles()
  } else {
    initParticles()
  }
}

// prefers-reduced-motion
const prefersReducedMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches

// 切换背景类型或配置变化时，停掉旧动画并在下一帧按新配置重建
async function syncBackground() {
  stopParticles()
  stopRibbons()
  if (!siteStore.bgReady || isAdminPage.value || bgImage.value || prefersReducedMotion()) return
  // 彩带模式下，若显示范围不包含当前页面（如仅首页但正在看文章），则不渲染画布
  if (bgType.value === 'ribbons' && !showRibbons.value) return
  if (bgType.value !== 'particles' && bgType.value !== 'ribbons') return
  await nextTick()
  if (bgType.value === 'particles') initParticles()
  else initRibbons()
}

watch([
  bgType,
  bgImage,
  ribbonCount,
  ribbonSpeed,
  ribbonAlpha,
  ribbonPalette,
  ribbonRhythm,
  ribbonScope,
  showRibbons,
  () => siteStore.particleCount,
  () => siteStore.bgColors,
  () => siteStore.bgReady
], syncBackground)

// 就绪前保持 body 默认背景，就绪后再交由动态背景接管，避免先闪默认蓝紫渐变
watch(() => siteStore.bgReady, (ready) => {
  document.documentElement.classList.toggle('has-dynamic-bg', ready)
}, { immediate: true })

// 「全站前台彩带」模式标记：让文章/关于等页面的卡片适度透出底层彩带（首页本身已是毛玻璃，无需额外处理）。
// 仅当彩带模式 + 显示范围为全站 + 当前为前台页面时挂上，切到后台/其它背景类型自动移除。
watch(
  [bgType, ribbonScope, isAdminPage],
  ([type, scope, admin]) => {
    document.documentElement.classList.toggle(
      'ribbons-global',
      type === 'ribbons' && scope === 'all' && !admin
    )
  },
  { immediate: true }
)

watch(isAdminPage, syncBackground)

onMounted(() => {
  syncBackground()
  window.addEventListener('resize', handleResize)
  document.addEventListener('visibilitychange', handleVisibility)
})

onBeforeUnmount(() => {
  document.documentElement.classList.remove('has-dynamic-bg')
  document.documentElement.classList.remove('ribbons-global')
  stopParticles()
  stopRibbons()
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('visibilitychange', handleVisibility)
})
</script>

<style scoped>
.dynamic-bg {
  position: fixed;
  inset: 0;
  z-index: -1;
  pointer-events: none;
  overflow: hidden;
}

/* 与原先 background-size: 400% 400% + background-position 0%↔100% 的取景范围一致（4W×4H 渐变块，纵向居中），
   但只动 transform（合成层属性），不再每帧重绘整屏背景 */
.gradient-bg {
  position: absolute;
  left: 0;
  top: -150%;
  width: 400%;
  height: 400%;
  background-size: 100% 100%;
  background-repeat: no-repeat;
  will-change: transform;
  animation: gradientShift 15s ease infinite;
}

@keyframes gradientShift {
  0% { transform: translate3d(0, 0, 0); }
  50% { transform: translate3d(-75%, 0, 0); }
  100% { transform: translate3d(0, 0, 0); }
}

.particles-canvas,
.ribbons-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

/* 彩带模式下用接近参考站的浅色底，让彩虹绸带保持通透 */
.dynamic-bg.is-ribbons {
  background: #fafbff;
}
.dynamic-bg.is-ribbons.is-dark {
  background: radial-gradient(ellipse at 50% 0%, #1c1d26 0%, #141519 55%, #101116 100%);
}

.solid-bg {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse at 50% 0%, rgba(255,255,255,0.06) 0%, transparent 70%);
}

/* ===== 暗夜模式：墨黑夜色 + 柔和极光 ===== */
.dynamic-bg.is-dark {
  background: #0a0b10;
}
.dark-aurora {
  position: absolute;
  inset: 0;
  overflow: hidden;
  background:
    radial-gradient(120% 80% at 50% -20%, rgba(99, 102, 241, 0.26), transparent 62%),
    radial-gradient(70% 55% at 100% 100%, rgba(236, 72, 153, 0.09), transparent 70%),
    radial-gradient(65% 55% at 0% 95%, rgba(45, 212, 191, 0.07), transparent 70%),
    linear-gradient(180deg, #0a0b12 0%, #0b0c13 50%, #08090d 100%);
}
.da-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(130px);
  will-change: transform;
  opacity: 0.34;
}
.da-1 {
  width: 720px;
  height: 520px;
  left: 6%;
  top: -26%;
  background: radial-gradient(circle at 50% 50%, #4f5dff, transparent 68%);
  animation: daDrift1 32s ease-in-out infinite alternate;
}
.da-2 {
  width: 620px;
  height: 520px;
  right: -10%;
  top: -16%;
  background: radial-gradient(circle, #8b5cf6, transparent 68%);
  opacity: 0.26;
  animation: daDrift2 40s ease-in-out infinite alternate;
}
.da-3 {
  width: 560px;
  height: 480px;
  left: 12%;
  bottom: -40%;
  background: radial-gradient(circle, #ec4899, transparent 68%);
  opacity: 0.14;
  animation: daDrift3 46s ease-in-out infinite alternate;
}
@keyframes daDrift1 {
  0% { transform: translate3d(0, 0, 0) scale(1); }
  100% { transform: translate3d(90px, 60px, 0) scale(1.1); }
}
@keyframes daDrift2 {
  0% { transform: translate3d(0, 0, 0) scale(1.06); }
  100% { transform: translate3d(-100px, 80px, 0) scale(0.96); }
}
@keyframes daDrift3 {
  0% { transform: translate3d(0, 0, 0) scale(1); }
  100% { transform: translate3d(-80px, -90px, 0) scale(1.12); }
}
/* 四周轻微压暗，让中心内容更聚焦（同时替代原来的网格线） */
.da-grid {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse 100% 85% at 50% 42%, transparent 52%, rgba(0, 0, 0, 0.42) 100%);
}
@media (prefers-reduced-motion: reduce) {
  .da-blob { animation: none; }
}
</style>
