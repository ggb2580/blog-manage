<template>
  <div v-if="!isAdminPage && siteStore.bgReady" class="dynamic-bg" :class="{ 'is-dark': isDark }" :style="bgStyle">
    <!-- 暗夜模式：深空极光底层（不依赖后台配色，避免纯黑底或浅色渐变在暗色下失衡） -->
    <div v-if="isDark && !bgImage" class="dark-aurora" aria-hidden="true">
      <span class="da-blob da-1"></span>
      <span class="da-blob da-2"></span>
      <span class="da-blob da-3"></span>
      <span class="da-grid"></span>
    </div>
    <!-- 渐变动画模式（暗夜模式下由极光层接管，不再叠加用户配置的浅色渐变） -->
    <div v-if="bgType === 'gradient' && !isDark" class="gradient-bg" :style="gradientStyle" />
    <!-- 粒子模式 -->
    <canvas v-else-if="bgType === 'particles'" ref="canvasRef" class="particles-canvas" />
    <!-- 纯色模式（暗夜模式下由极光层接管） -->
    <div v-else-if="!isDark" class="solid-bg" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { useSiteStore } from '../../stores/site'
import { useDarkMode } from '../../composables/useDarkMode'

const route = useRoute()
const siteStore = useSiteStore()
const { isDark } = useDarkMode()

const canvasRef = ref(null)
const isAdminPage = computed(() => route.path.startsWith('/admin'))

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

  const count = 60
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

// 当 bgType / bgColors / 就绪状态变化时重建粒子
watch([bgType, bgColors, () => siteStore.bgReady], async () => {
  if (bgType.value === 'particles' && siteStore.bgReady && !isAdminPage.value) {
    stopParticles()
    await nextTick()
    if (canvasRef.value && !prefersReducedMotion()) initParticles()
  } else {
    stopParticles()
  }
})

// 就绪前保持 body 默认背景，就绪后再交由动态背景接管，避免先闪默认蓝紫渐变
watch(() => siteStore.bgReady, (ready) => {
  document.documentElement.classList.toggle('has-dynamic-bg', ready)
}, { immediate: true })

watch(isAdminPage, (admin) => {
  if (bgType.value === 'particles') {
    if (admin) {
      stopParticles()
    } else if (!prefersReducedMotion()) {
      initParticles()
    }
  }
})

onMounted(() => {
  if (bgType.value === 'particles' && siteStore.bgReady && !isAdminPage.value && !prefersReducedMotion()) {
    nextTick(() => initParticles())
  }
  window.addEventListener('resize', handleResize)
  document.addEventListener('visibilitychange', handleVisibility)
})

onBeforeUnmount(() => {
  document.documentElement.classList.remove('has-dynamic-bg')
  stopParticles()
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

.particles-canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.solid-bg {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse at 50% 0%, rgba(255,255,255,0.06) 0%, transparent 70%);
}

/* ===== 暗夜模式：深空极光 ===== */
.dynamic-bg.is-dark {
  background: #070a16;
}
.dark-aurora {
  position: absolute;
  inset: 0;
  overflow: hidden;
  background:
    radial-gradient(1100px 620px at 12% -8%, rgba(76, 104, 255, 0.22), transparent 62%),
    radial-gradient(900px 560px at 92% 4%, rgba(168, 85, 247, 0.18), transparent 62%),
    radial-gradient(900px 620px at 50% 112%, rgba(20, 184, 166, 0.14), transparent 62%),
    linear-gradient(180deg, #070a16 0%, #0a0f22 46%, #070a16 100%);
}
.da-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(100px);
  will-change: transform;
  opacity: 0.55;
}
.da-1 {
  width: 560px;
  height: 560px;
  left: -8%;
  top: -18%;
  background: radial-gradient(circle at 35% 35%, #3355ff, transparent 66%);
  animation: daDrift1 26s ease-in-out infinite alternate;
}
.da-2 {
  width: 520px;
  height: 520px;
  right: -8%;
  top: -10%;
  background: radial-gradient(circle, #8b5cf6, transparent 66%);
  animation: daDrift2 32s ease-in-out infinite alternate;
}
.da-3 {
  width: 620px;
  height: 560px;
  left: 24%;
  bottom: -34%;
  background: radial-gradient(circle, #0d9488, transparent 64%);
  opacity: 0.38;
  animation: daDrift3 38s ease-in-out infinite alternate;
}
@keyframes daDrift1 {
  0% { transform: translate3d(0, 0, 0) scale(1); }
  100% { transform: translate3d(120px, 80px, 0) scale(1.15); }
}
@keyframes daDrift2 {
  0% { transform: translate3d(0, 0, 0) scale(1.08); }
  100% { transform: translate3d(-130px, 100px, 0) scale(0.94); }
}
@keyframes daDrift3 {
  0% { transform: translate3d(0, 0, 0) scale(1); }
  100% { transform: translate3d(-100px, -120px, 0) scale(1.16); }
}
.da-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: 72px 72px;
  -webkit-mask-image: radial-gradient(ellipse 80% 50% at 50% 0%, #000 10%, transparent 75%);
  mask-image: radial-gradient(ellipse 80% 50% at 50% 0%, #000 10%, transparent 75%);
}
@media (prefers-reduced-motion: reduce) {
  .da-blob { animation: none; }
}
</style>
