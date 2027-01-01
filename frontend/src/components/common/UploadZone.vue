<template>
  <div
    class="uz-zone"
    :class="{ 'is-dragging': dragging, 'is-disabled': disabled, 'is-compact': compact }"
    role="button"
    tabindex="0"
    :aria-disabled="disabled"
    @click="openPicker"
    @keydown.enter.prevent="openPicker"
    @keydown.space.prevent="openPicker"
    @dragenter.prevent="onDragEnter"
    @dragover.prevent="onDragOver"
    @dragleave.prevent="onDragLeave"
    @drop.prevent="onDrop"
  >
    <input
      ref="inputRef"
      class="uz-input"
      type="file"
      :accept="accept"
      :multiple="multiple"
      :disabled="disabled"
      tabindex="-1"
      @change="onChange"
    />
    <div class="uz-icon" aria-hidden="true">
      <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
        <path d="M12 16V4" /><path d="m7 9 5-5 5 5" /><path d="M4 16.5V18a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-1.5" />
      </svg>
    </div>
    <div class="uz-copy">
      <div class="uz-title">{{ dragging ? '松开即可上传' : title }}</div>
      <div class="uz-sub">{{ subtitle }}</div>
    </div>
    <div v-if="!compact && !disabled" class="uz-browse">选择文件</div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { validateFiles } from '../../utils/uploadValidation'

const props = defineProps({
  accept: { type: String, default: 'image/*,audio/*' },
  maxSizeMb: { type: Number, default: 10 },
  multiple: { type: Boolean, default: true },
  disabled: { type: Boolean, default: false },
  compact: { type: Boolean, default: false },
  title: { type: String, default: '拖拽文件到此处上传' },
  subtitle: { type: String, default: '支持图片与音频，单个文件不超过 10MB' }
})
const emit = defineEmits(['files', 'reject'])

const inputRef = ref(null)
const dragging = ref(false)
let dragDepth = 0

function openPicker() {
  if (props.disabled) return
  inputRef.value?.click()
}

function handleFiles(fileList) {
  const { accepted, rejected } = validateFiles(fileList, {
    accept: props.accept,
    maxSizeMb: props.maxSizeMb
  })
  const extra = !props.multiple && accepted.length > 1 ? accepted.slice(1) : []
  const allRejected = [...rejected, ...extra.map((file) => ({ file, reason: '仅支持选择 1 个文件' }))]
  if (allRejected.length) emit('reject', allRejected)
  if (accepted.length) emit('files', props.multiple ? accepted : accepted.slice(0, 1))
}

function onChange(e) {
  handleFiles(e.target?.files)
  if (inputRef.value) inputRef.value.value = ''
}

function onDragEnter() {
  if (props.disabled) return
  dragDepth++
  dragging.value = true
}

function onDragOver(e) {
  if (props.disabled) return
  if (e.dataTransfer) e.dataTransfer.dropEffect = 'copy'
}

function onDragLeave() {
  dragDepth = Math.max(0, dragDepth - 1)
  if (dragDepth === 0) dragging.value = false
}

function onDrop(e) {
  if (props.disabled) return
  dragDepth = 0
  dragging.value = false
  const files = e.dataTransfer?.files
  if (files && files.length) handleFiles(files)
}

defineExpose({ openPicker })
</script>

<style scoped>
.uz-zone {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  border-radius: 14px;
  border: 1.5px dashed var(--admin-border-strong, rgba(0, 0, 0, 0.18));
  background: var(--admin-surface-2, #f7f7f9);
  color: var(--color-text-primary, #1d1d1f);
  cursor: pointer;
  outline: none;
  transition: border-color 0.16s ease, background-color 0.16s ease, transform 0.16s ease;
}
.uz-zone:hover, .uz-zone:focus-visible {
  border-color: var(--el-color-primary, #18181b);
  background: var(--admin-tint, rgba(24, 24, 27, 0.06));
}
.uz-zone.is-dragging {
  border-color: var(--el-color-primary, #18181b);
  background: var(--admin-tint-strong, rgba(24, 24, 27, 0.1));
  transform: scale(1.005);
}
.uz-zone.is-disabled { opacity: 0.55; cursor: not-allowed; }
.uz-zone.is-compact { padding: 12px 14px; gap: 10px; }
.uz-input { display: none; }
.uz-icon {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--admin-tint, rgba(24, 24, 27, 0.06));
  color: var(--el-color-primary, #18181b);
}
.is-compact .uz-icon { width: 36px; height: 36px; border-radius: 10px; }
.uz-copy { flex: 1; min-width: 0; }
.uz-title { font-size: 13.5px; font-weight: 600; }
.uz-sub { margin-top: 2px; font-size: 12px; color: var(--color-text-secondary, #6e6e73); }
.uz-browse {
  flex-shrink: 0;
  padding: 6px 12px;
  border-radius: 9px;
  border: 1px solid var(--admin-border, rgba(0, 0, 0, 0.12));
  background: var(--admin-surface, #fff);
  font-size: 12.5px;
  font-weight: 500;
}
@media (max-width: 640px) {
  .uz-browse { display: none; }
  .uz-zone { padding: 14px; }
}
</style>
