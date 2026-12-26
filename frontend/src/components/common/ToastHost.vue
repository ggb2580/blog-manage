<template>
  <div class="wb-toast-viewport" aria-live="polite" aria-atomic="false">
    <TransitionGroup name="wb-toast" tag="div" class="wb-toast-list">
      <div
        v-for="t in toastState.toasts"
        :key="t.id"
        class="wb-toast"
        :class="`wb-toast--${t.type}`"
        role="status"
        @mouseenter="toast.pause(t)"
        @mouseleave="toast.resume(t)"
      >
        <span class="wb-toast-icon" aria-hidden="true">
          <svg v-if="t.type === 'success'" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5" /></svg>
          <svg v-else-if="t.type === 'error'" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12" /></svg>
          <svg v-else-if="t.type === 'warning'" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 9v4M12 17h.01" /><path d="M10.3 3.9 2.4 17.3A2 2 0 0 0 4.1 20h15.8a2 2 0 0 0 1.7-2.7L13.7 3.9a2 2 0 0 0-3.4 0z" /></svg>
          <svg v-else-if="t.type === 'loading'" class="wb-toast-spinner" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M21 12a9 9 0 1 1-6.2-8.6" /></svg>
          <svg v-else viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><circle cx="12" cy="12" r="9" /><path d="M12 11v5M12 8h.01" /></svg>
        </span>

        <div class="wb-toast-content">
          <div class="wb-toast-title">{{ t.title }}</div>
          <div v-if="t.description" class="wb-toast-desc">{{ t.description }}</div>
          <button v-if="t.action" class="wb-toast-action" @click="runAction(t)">
            {{ t.action.label }}
          </button>
        </div>

        <button class="wb-toast-close" aria-label="关闭通知" @click="toast.dismiss(t.id)">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12" /></svg>
        </button>

        <span
          v-if="t.duration > 0 && t.type !== 'loading'"
          class="wb-toast-progress"
          :style="{ animationDuration: t.duration + 'ms' }"
        />
      </div>
    </TransitionGroup>
  </div>
</template>

<script setup>
import { toast, toastState } from '../../composables/useToast'

function runAction(t) {
  try {
    t.action?.onClick?.(t.id)
  } finally {
    toast.dismiss(t.id)
  }
}
</script>

<style>
.wb-toast-viewport {
  position: fixed;
  right: 20px;
  bottom: 20px;
  z-index: 9999;
  pointer-events: none;
  max-width: min(380px, calc(100vw - 32px));
}
.wb-toast-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-end;
}
.wb-toast {
  position: relative;
  pointer-events: auto;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  width: 340px;
  max-width: 100%;
  padding: 13px 14px 13px 13px;
  border-radius: 14px;
  background: #ffffff;
  color: #1d1d1f;
  border: 1px solid rgba(0, 0, 0, 0.08);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.06), 0 16px 40px rgba(0, 0, 0, 0.14);
  overflow: hidden;
  font-family: var(--font-family, -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif);
}
.wb-toast-icon {
  flex-shrink: 0;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-top: 1px;
}
.wb-toast--success .wb-toast-icon { background: rgba(47, 179, 68, 0.13); color: #22a447; }
.wb-toast--error .wb-toast-icon { background: rgba(255, 59, 48, 0.12); color: #e0352b; }
.wb-toast--warning .wb-toast-icon { background: rgba(255, 159, 10, 0.15); color: #d98300; }
.wb-toast--info .wb-toast-icon { background: rgba(59, 130, 246, 0.12); color: #3b82f6; }
.wb-toast--loading .wb-toast-icon { background: rgba(100, 116, 139, 0.12); color: #64748b; }
.wb-toast-content { flex: 1; min-width: 0; }
.wb-toast-title { font-size: 13.5px; font-weight: 600; line-height: 1.45; letter-spacing: -0.005em; }
.wb-toast-desc { margin-top: 2px; font-size: 12.5px; line-height: 1.5; color: #6e6e73; word-break: break-word; }
.wb-toast-action {
  margin-top: 8px;
  padding: 4px 10px;
  border-radius: 8px;
  border: 1px solid rgba(0, 0, 0, 0.12);
  background: #f5f5f7;
  color: #1d1d1f;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
}
.wb-toast-action:hover { background: #ebebee; }
.wb-toast-close {
  flex-shrink: 0;
  width: 24px;
  height: 24px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #98989d;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.wb-toast-close:hover { background: rgba(0, 0, 0, 0.06); color: #1d1d1f; }
.wb-toast-progress {
  position: absolute;
  left: 0;
  bottom: 0;
  height: 2px;
  width: 100%;
  transform-origin: left center;
  background: currentColor;
  opacity: 0.28;
  animation-name: wb-toast-countdown;
  animation-timing-function: linear;
  animation-fill-mode: forwards;
}
.wb-toast--success .wb-toast-progress { color: #22a447; }
.wb-toast--error .wb-toast-progress { color: #e0352b; }
.wb-toast--warning .wb-toast-progress { color: #d98300; }
.wb-toast--info .wb-toast-progress { color: #3b82f6; }
.wb-toast:hover .wb-toast-progress { animation-play-state: paused; }
.wb-toast-spinner { animation: wb-toast-spin 0.9s linear infinite; }
@keyframes wb-toast-spin { to { transform: rotate(360deg); } }
@keyframes wb-toast-countdown { from { transform: scaleX(1); } to { transform: scaleX(0); } }

/* 堆叠展开动画 */
.wb-toast-enter-active, .wb-toast-leave-active { transition: opacity 0.22s ease, transform 0.28s cubic-bezier(0.21, 1.02, 0.73, 1); }
.wb-toast-enter-from { opacity: 0; transform: translateY(14px) scale(0.96); }
.wb-toast-leave-to { opacity: 0; transform: translateX(24px) scale(0.96); }
.wb-toast-move { transition: transform 0.24s ease; }

html[data-theme='dark'] .wb-toast {
  background: #2a2a2d;
  color: #f5f5f7;
  border-color: rgba(255, 255, 255, 0.1);
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.5), 0 20px 50px rgba(0, 0, 0, 0.55);
}
html[data-theme='dark'] .wb-toast-desc { color: #a1a1a6; }
html[data-theme='dark'] .wb-toast-action { background: #3a3a3d; border-color: rgba(255, 255, 255, 0.14); color: #f5f5f7; }
html[data-theme='dark'] .wb-toast-action:hover { background: #46464a; }
html[data-theme='dark'] .wb-toast-close:hover { background: rgba(255, 255, 255, 0.1); color: #fff; }
@media (prefers-reduced-motion: reduce) {
  .wb-toast-enter-active, .wb-toast-leave-active, .wb-toast-move { transition: none; }
}
@media (max-width: 480px) {
  .wb-toast-viewport { left: 16px; right: 16px; bottom: 16px; max-width: none; }
  .wb-toast { width: 100%; }
}
</style>
