<template>
  <span ref="rootRef" class="fp-root">
    <span ref="triggerRef" class="fp-trigger" @click="toggle">
      <slot name="trigger" :open="open" :toggle="toggle" />
    </span>
    <Teleport to="body">
      <Transition name="fp">
        <div
          v-if="open"
          ref="panelRef"
          class="fp-panel"
          :class="`fp-panel--${actualPlacement}`"
          :style="panelStyle"
          role="menu"
        >
          <slot :close="close" />
        </div>
      </Transition>
    </Teleport>
  </span>
</template>

<script setup>
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'

/**
 * 轻量浮层（借鉴 floating-ui 的 flip / shift 思路）
 * - 默认贴在触发器下方右对齐，空间不足时自动翻转到上方或左侧
 * - 始终限制在视口内（shift），滚动/缩放时重新定位
 * - 点击外部或按 ESC 自动关闭
 */
const props = defineProps({
  modelValue: { type: Boolean, default: false },
  placement: { type: String, default: 'bottom-end' },
  offset: { type: Number, default: 8 }
})
const emit = defineEmits(['update:modelValue', 'open', 'close'])

const open = ref(props.modelValue)
const rootRef = ref(null)
const triggerRef = ref(null)
const panelRef = ref(null)
const actualPlacement = ref(props.placement)
const panelStyle = ref({ top: '0px', left: '0px', visibility: 'hidden' })

let listening = false

function setOpen(value) {
  if (open.value === value) return
  open.value = value
  emit('update:modelValue', value)
  emit(value ? 'open' : 'close')
}

function toggle() {
  setOpen(!open.value)
}

function close() {
  setOpen(false)
}

function updatePosition() {
  const trigger = triggerRef.value?.getBoundingClientRect?.()
  const panel = panelRef.value
  if (!trigger || !panel) return
  const pw = panel.offsetWidth || 200
  const ph = panel.offsetHeight || 100
  const vw = window.innerWidth || 1280
  const vh = window.innerHeight || 800
  const margin = 8
  const gap = props.offset

  let [side, align] = (props.placement || 'bottom-end').split('-')
  if (side !== 'top' && side !== 'bottom') side = 'bottom'
  if (align !== 'start' && align !== 'end') align = 'end'

  // 水平方向：按对齐方式计算，越界时翻转并对视口做 shift 收敛
  let left = align === 'end' ? trigger.right - pw : trigger.left
  if (align === 'end' && left < margin && trigger.left + pw <= vw - margin + (trigger.right - trigger.left)) {
    align = 'start'
    left = trigger.left
  } else if (align === 'start' && left + pw > vw - margin) {
    align = 'end'
    left = trigger.right - pw
  }
  if (left + pw > vw - margin) left = vw - margin - pw
  if (left < margin) left = margin

  // 垂直方向：下方空间不够且上方放得下时翻转
  let top = side === 'top' ? trigger.top - ph - gap : trigger.bottom + gap
  if (side === 'bottom' && top + ph > vh - margin && trigger.top - ph - gap >= margin) {
    side = 'top'
    top = trigger.top - ph - gap
  } else if (side === 'top' && top < margin && trigger.bottom + ph + gap <= vh - margin) {
    side = 'bottom'
    top = trigger.bottom + gap
  }
  if (top + ph > vh - margin) top = Math.max(margin, vh - margin - ph)
  if (top < margin) top = margin

  actualPlacement.value = `${side}-${align}`
  panelStyle.value = { top: `${Math.round(top)}px`, left: `${Math.round(left)}px`, visibility: 'visible' }
}

function onDocMouseDown(e) {
  const target = e.target
  if (panelRef.value?.contains(target) || rootRef.value?.contains(target)) return
  close()
}

function onKeydown(e) {
  if (e.key === 'Escape') {
    e.stopPropagation()
    close()
    triggerRef.value?.querySelector?.('button, [tabindex]')?.focus?.()
  }
}

function bind() {
  if (listening || typeof window === 'undefined') return
  listening = true
  document.addEventListener('mousedown', onDocMouseDown, true)
  document.addEventListener('keydown', onKeydown, true)
  window.addEventListener('resize', updatePosition)
  window.addEventListener('scroll', updatePosition, true)
}

function unbind() {
  if (!listening) return
  listening = false
  document.removeEventListener('mousedown', onDocMouseDown, true)
  document.removeEventListener('keydown', onKeydown, true)
  window.removeEventListener('resize', updatePosition)
  window.removeEventListener('scroll', updatePosition, true)
}

watch(
  () => props.modelValue,
  (v) => {
    if (open.value !== v) open.value = v
  }
)

watch(open, async (v) => {
  if (v) {
    panelStyle.value = { top: '0px', left: '0px', visibility: 'hidden' }
    bind()
    await nextTick()
    updatePosition()
    panelRef.value?.querySelector?.('[role="menuitem"], button, a')?.focus?.()
  } else {
    unbind()
  }
})

onBeforeUnmount(unbind)

defineExpose({ updatePosition, close, open })
</script>

<style>
.fp-root {
  display: inline-flex;
  align-items: center;
}
.fp-trigger {
  display: inline-flex;
  cursor: pointer;
}
.fp-panel {
  position: fixed;
  z-index: 2500;
  min-width: 184px;
  padding: 6px;
  border-radius: 13px;
  background: #ffffff;
  color: #1d1d1f;
  border: 1px solid rgba(0, 0, 0, 0.08);
  box-shadow: 0 10px 34px rgba(0, 0, 0, 0.14), 0 2px 6px rgba(0, 0, 0, 0.05);
  font-family: var(--font-family, -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif);
}
html[data-theme='dark'] .fp-panel {
  background: #2a2a2d;
  color: #f5f5f7;
  border-color: rgba(255, 255, 255, 0.1);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.6);
}
.fp-enter-active, .fp-leave-active { transition: opacity 0.14s ease, transform 0.18s cubic-bezier(0.21, 1.02, 0.73, 1); }
.fp-enter-from, .fp-leave-to { opacity: 0; transform: translateY(-4px) scale(0.97); }
</style>
