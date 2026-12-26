<template>
  <div
    class="otp-root"
    :class="{ 'is-disabled': disabled, 'is-focused': focused, 'is-invalid': invalid }"
    @click="focus"
  >
    <input
      ref="inputRef"
      class="otp-real"
      :value="modelValue"
      :disabled="disabled"
      :inputmode="numeric ? 'numeric' : 'text'"
      :autocomplete="autocomplete"
      :aria-label="ariaLabel"
      :maxlength="length"
      type="text"
      @input="onInput"
      @focus="focused = true"
      @blur="onBlur"
      @paste="onPaste"
      @keydown="onKeydown"
      @select="onSelect"
    />
    <div class="otp-slots" aria-hidden="true">
      <div
        v-for="(slot, index) in slots"
        :key="index"
        class="otp-slot"
        :class="{
          'is-filled': !!slot.char,
          'is-active': focused && activeIndex === index,
          'is-caret-before': focused && activeIndex === index && !!slot.char
        }"
      >
        <span v-if="slot.char" class="otp-char">{{ slot.char }}</span>
        <span v-else-if="focused && activeIndex === index" class="otp-caret" />
        <span v-else class="otp-dot" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { sanitizeOtp } from '../../utils/otp'

const props = defineProps({
  modelValue: { type: String, default: '' },
  length: { type: Number, default: 6 },
  numeric: { type: Boolean, default: true },
  disabled: { type: Boolean, default: false },
  invalid: { type: Boolean, default: false },
  autocomplete: { type: String, default: 'one-time-code' },
  ariaLabel: { type: String, default: '请输入验证码' }
})
const emit = defineEmits(['update:modelValue', 'complete'])

const inputRef = ref(null)
const focused = ref(false)
const activeIndex = ref(0)

const slots = computed(() => {
  const chars = Array.from(props.modelValue || '')
  return Array.from({ length: props.length }, (_, i) => ({ char: chars[i] || '' }))
})

function focus() {
  if (props.disabled) return
  inputRef.value?.focus()
  syncCaret()
}

function blur() {
  inputRef.value?.blur()
}

function syncCaret() {
  const el = inputRef.value
  if (!el) return
  const pos = typeof el.selectionStart === 'number' ? el.selectionStart : (props.modelValue || '').length
  activeIndex.value = Math.min(Math.max(pos, 0), props.length - 1)
}

function emitValue(raw) {
  const next = sanitizeOtp(raw, { length: props.length, numeric: props.numeric })
  emit('update:modelValue', next)
  if (next.length >= props.length) emit('complete', next)
}

function onInput(e) {
  emitValue(e.target?.value || '')
  requestAnimationFrame(() => syncCaret())
}

function onPaste(e) {
  const text = e.clipboardData?.getData('text') || ''
  if (!text) return
  e.preventDefault()
  emitValue(text)
  requestAnimationFrame(() => {
    const el = inputRef.value
    if (el) el.setSelectionRange(Math.min((props.modelValue || '').length, props.length), Math.min((props.modelValue || '').length, props.length))
    syncCaret()
  })
}

function onKeydown(e) {
  if (e.key === 'ArrowLeft' || e.key === 'ArrowRight') {
    // 让浏览器移动隐藏输入框内的光标，下一帧同步高亮槽位
    requestAnimationFrame(syncCaret)
  } else if (e.key === 'Backspace' || e.key === 'Delete') {
    requestAnimationFrame(syncCaret)
  }
}

function onSelect() {
  syncCaret()
}

function onBlur() {
  focused.value = false
}

defineExpose({ focus, blur })
</script>

<style scoped>
.otp-root {
  position: relative;
  display: inline-block;
  cursor: text;
  user-select: none;
}
.otp-root.is-disabled { opacity: 0.55; cursor: not-allowed; }
.otp-real {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  opacity: 0;
  border: none;
  outline: none;
  background: transparent;
  color: transparent;
  caret-color: transparent;
  font-size: 16px;
  cursor: text;
  z-index: 2;
}
.otp-slots {
  display: flex;
  gap: 8px;
}
.otp-slot {
  position: relative;
  width: 46px;
  height: 54px;
  border-radius: 12px;
  border: 1.5px solid var(--admin-border-strong, rgba(0, 0, 0, 0.16));
  background: var(--admin-surface, #fff);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 650;
  color: var(--color-text-primary, #1d1d1f);
  font-variant-numeric: tabular-nums;
  transition: border-color 0.15s ease, box-shadow 0.15s ease, background-color 0.15s ease, transform 0.15s ease;
}
.otp-slot.is-filled {
  border-color: rgba(0, 113, 227, 0.45);
  background: var(--admin-tint, rgba(0, 113, 227, 0.06));
}
.otp-slot.is-active {
  border-color: var(--el-color-primary, #0071e3);
  box-shadow: 0 0 0 3px var(--admin-tint-strong, rgba(0, 113, 227, 0.18));
  transform: translateY(-1px);
}
.otp-root.is-invalid .otp-slot { border-color: rgba(255, 59, 48, 0.55); background: rgba(255, 59, 48, 0.05); }
.otp-char { animation: otp-pop 0.16s ease; }
.otp-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--admin-border-strong, rgba(0, 0, 0, 0.16)); }
.otp-caret {
  width: 2px;
  height: 22px;
  border-radius: 2px;
  background: var(--el-color-primary, #0071e3);
  animation: otp-blink 1s steps(1) infinite;
}
.otp-slot.is-caret-before .otp-char { opacity: 0.55; }
@keyframes otp-pop { from { transform: scale(0.7); opacity: 0; } to { transform: scale(1); opacity: 1; } }
@keyframes otp-blink { 50% { opacity: 0; } }
@media (max-width: 420px) {
  .otp-slots { gap: 6px; }
  .otp-slot { width: 40px; height: 48px; font-size: 20px; border-radius: 10px; }
}
</style>
