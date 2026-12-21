<template>
  <div class="floating-actions">
    <!-- 回到顶部：滚动超过一屏后才会出现（参考 blog.pee.ee 的圆形悬浮按钮） -->
    <button
      class="fa-btn fa-btn--top"
      :class="{ active: showTop }"
      type="button"
      title="回到顶部"
      aria-label="回到顶部"
      :tabindex="showTop ? 0 : -1"
      :aria-hidden="!showTop"
      @click="scrollToTop"
    >
      <svg viewBox="0 0 1024 1024" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
        <path d="M725.902 498.916c18.205-251.45-93.298-410.738-205.369-475.592l-6.257-3.982-6.258 3.414c-111.502 64.853-224.711 224.142-204.8 475.59-55.751 53.476-80.214 116.623-80.214 204.8v15.36l179.2-35.27c11.378 40.39 58.596 69.973 113.21 69.973 54.613 0 101.262-29.582 112.64-68.836l180.337 36.41v-15.36c-.569-89.885-25.031-153.6-82.489-206.507zM571.733 392.533c-33.564 31.29-87.04 28.445-118.329-5.12s-28.444-87.04 5.12-117.76c33.565-31.289 87.04-28.444 118.33 5.12s28.444 86.471-5.12 117.76zm-56.32 368.64c-35.84 0-64.284 29.014-64.284 64.285 0 35.84 54.044 182.613 64.284 182.613s64.285-146.773 64.285-182.613c0-35.271-29.014-64.285-64.285-64.285z" />
      </svg>
    </button>

    <!-- 明暗切换：太阳/月亮两个图标交叉缩放淡入淡出 -->
    <button
      class="fa-btn fa-btn--mode"
      type="button"
      :title="isDark ? '切换到亮色模式' : '切换到暗色模式'"
      :aria-label="isDark ? '切换到亮色模式' : '切换到暗色模式'"
      @click="toggle"
    >
      <svg class="fa-icon fa-icon--moon" :class="{ active: !isDark }" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z" />
      </svg>
      <svg class="fa-icon fa-icon--sun" :class="{ active: isDark }" viewBox="0 0 24 24" aria-hidden="true">
        <circle cx="12" cy="12" r="4.4" />
        <g stroke="currentColor" stroke-width="2" stroke-linecap="round" fill="none">
          <path d="M12 2.8v2.1M12 19.1v2.1M2.8 12h2.1M19.1 12h2.1M5.5 5.5l1.5 1.5M17 17l1.5 1.5M5.5 18.5L7 17M17 7l1.5-1.5" />
        </g>
      </svg>
    </button>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useDarkMode } from '../../composables/useDarkMode'

const { isDark, toggle } = useDarkMode()
const showTop = ref(false)
const THRESHOLD = 300

function onScroll() {
  const top = window.scrollY || document.documentElement.scrollTop || document.body.scrollTop || 0
  showTop.value = top > THRESHOLD
}

function scrollToTop() {
  const reduce = typeof window.matchMedia === 'function' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
  window.scrollTo({ top: 0, behavior: reduce ? 'auto' : 'smooth' })
}

onMounted(() => {
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<style scoped>
.floating-actions {
  position: fixed;
  right: 30px;
  /* 空出底部看板娘开关的位置（40px 按钮 + 15px 间距），三枚按钮纵向对齐 */
  bottom: 145px;
  z-index: 333;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 15px;
}

.fa-btn {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: #ffffff;
  color: #2f8cff;
  cursor: pointer;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.1), 0 5px 20px rgba(0, 0, 0, 0.2);
  transition: background-color 0.3s, color 0.3s, box-shadow 0.3s;
}
.fa-btn:hover {
  color: #0a74ff;
  box-shadow: 0 0 12px rgba(47, 140, 255, 0.25), 0 8px 24px rgba(0, 0, 0, 0.24);
}

.fa-btn--top svg {
  width: 25px;
  height: 25px;
  fill: currentColor;
}
.fa-btn--top {
  visibility: hidden;
  transform: scale(0);
  transition: visibility 0.35s, transform 0.35s, background-color 0.3s, color 0.3s, box-shadow 0.3s;
}
.fa-btn--top.active {
  visibility: visible;
  transform: scale(1);
}

.fa-icon {
  position: absolute;
  width: 25px;
  height: 25px;
  fill: currentColor;
  transform: scale(0);
  opacity: 0;
  transition: transform 0.85s, opacity 0.85s;
}
.fa-icon.active {
  transform: scale(1);
  opacity: 1;
}

/* 暗色模式：深色圆片 + 亮蓝图标，保持与背景的层次 */
[data-theme='dark'] .fa-btn {
  background: #1c1e2a;
  color: #6cb0ff;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.35), 0 5px 20px rgba(0, 0, 0, 0.55);
}
[data-theme='dark'] .fa-btn:hover {
  background: #242738;
  color: #8cc4ff;
}

@media (max-width: 768px) {
  .floating-actions {
    right: 16px;
    bottom: 78px;
    gap: 12px;
  }
  .fa-btn {
    width: 38px;
    height: 38px;
  }
  .fa-btn--top svg,
  .fa-icon {
    width: 23px;
    height: 23px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .fa-btn--top,
  .fa-icon {
    transition: none;
  }
}
</style>
