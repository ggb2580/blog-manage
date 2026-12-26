<template>
  <Teleport to="body">
    <Transition name="cmdk">
      <div v-if="modelValue" class="cmdk-overlay" @mousedown.self="close">
        <div
          class="cmdk-dialog"
          role="dialog"
          aria-modal="true"
          aria-label="命令面板"
          @keydown="onKeydown"
        >
          <div class="cmdk-search">
            <svg class="cmdk-search-icon" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7" /><path d="m20 20-3.2-3.2" /></svg>
            <input
              ref="inputRef"
              v-model="query"
              class="cmdk-input"
              type="text"
              :placeholder="placeholder"
              autocomplete="off"
              spellcheck="false"
              aria-autocomplete="list"
            />
            <button class="cmdk-esc" type="button" @click="close">ESC</button>
          </div>

          <div class="cmdk-body" ref="bodyRef">
            <template v-if="sections.length">
              <div v-for="section in sections" :key="section.title" class="cmdk-group">
                <div class="cmdk-group-title">{{ section.title }}</div>
                <div v-if="section.loading" class="cmdk-loading">{{ searchPlaceholder }}</div>
                <button
                  v-for="entry in section.items"
                  :key="entry.item.id"
                  type="button"
                  class="cmdk-item"
                  :class="{ 'is-active': entry.flatIndex === activeIndex }"
                  :data-index="entry.flatIndex"
                  @mousemove="activeIndex = entry.flatIndex"
                  @click="run(entry.item, $event)"
                >
                  <span v-if="entry.item.icon" class="cmdk-item-icon"><component :is="entry.item.icon" /></span>
                  <span class="cmdk-item-label">{{ entry.item.label }}</span>
                  <span v-if="entry.item.hint" class="cmdk-item-hint">{{ entry.item.hint }}</span>
                  <svg v-if="entry.flatIndex === activeIndex" class="cmdk-item-enter" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 10 4 15l5 5" /><path d="M20 4v7a4 4 0 0 1-4 4H4" /></svg>
                </button>
              </div>
            </template>
            <div v-else class="cmdk-empty">
              <div class="cmdk-empty-title">没有找到匹配的结果</div>
              <div class="cmdk-empty-sub">试试换个关键词，或按 ESC 关闭</div>
            </div>
          </div>

          <div class="cmdk-footer">
            <span class="cmdk-foot-item"><kbd>↑</kbd><kbd>↓</kbd> 选择</span>
            <span class="cmdk-foot-item"><kbd>↵</kbd> 打开</span>
            <span class="cmdk-foot-item"><kbd>esc</kbd> 关闭</span>
            <span class="cmdk-foot-brand">博客管理 · 快捷面板</span>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { filterCommands } from '../../utils/fuzzy'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  commands: { type: Array, default: () => [] },
  placeholder: { type: String, default: '搜索页面、操作…' },
  recentKey: { type: String, default: 'admin.cmdk.recent' },
  // 可选远程搜索：async (query) => item[]，用于在命令面板中直接搜索文章等内容
  search: { type: Function, default: null },
  searchGroup: { type: String, default: '内容' },
  searchPlaceholder: { type: String, default: '正在搜索…' }
})
const emit = defineEmits(['update:modelValue', 'select'])

const query = ref('')
const activeIndex = ref(0)
const inputRef = ref(null)
const bodyRef = ref(null)
const recentIds = ref(loadRecent())
const remoteItems = ref([])
const remoteLoading = ref(false)
let remoteTimer = null
let remoteSeq = 0

function loadRecent() {
  try {
    const raw = localStorage.getItem(props.recentKey)
    const parsed = raw ? JSON.parse(raw) : []
    return Array.isArray(parsed) ? parsed.slice(0, 4) : []
  } catch {
    return []
  }
}

function saveRecent(id) {
  const next = [id, ...recentIds.value.filter((x) => x !== id)].slice(0, 4)
  recentIds.value = next
  try {
    localStorage.setItem(props.recentKey, JSON.stringify(next))
  } catch {
    /* ignore */
  }
}

const sections = computed(() => {
  const q = query.value.trim()
  const matched = filterCommands(props.commands, q).map((r) => r.item)
  const groups = []
  const pushToGroup = (title, items) => {
    if (!items.length) return
    groups.push({ title, items })
  }

  if (q) {
    if (props.search) {
      if (remoteItems.value.length) {
        groups.push({ title: props.searchGroup, items: remoteItems.value })
      } else if (remoteLoading.value) {
        groups.push({ title: props.searchGroup, loading: true, items: [] })
      }
    }
  }

  if (!q) {
    const recentItems = recentIds.value
      .map((id) => props.commands.find((c) => c.id === id))
      .filter(Boolean)
    pushToGroup('最近使用', recentItems)
    const recentSet = new Set(recentItems.map((c) => c.id))
    const rest = props.commands.filter((c) => !recentSet.has(c.id))
    for (const group of [...new Set(rest.map((c) => c.group || '操作'))]) {
      pushToGroup(group, rest.filter((c) => (c.group || '操作') === group))
    }
  } else {
    for (const group of [...new Set(matched.map((c) => c.group || '操作'))]) {
      pushToGroup(group, matched.filter((c) => (c.group || '操作') === group))
    }
  }

  let flatIndex = 0
  return groups.map((group) => ({
    title: group.title,
    loading: !!group.loading,
    items: group.items.map((item) => ({ item, flatIndex: flatIndex++ }))
  }))
})

const flatItems = computed(() => sections.value.flatMap((s) => s.items.map((e) => e.item)))

function resetRemote() {
  if (remoteTimer) clearTimeout(remoteTimer)
  remoteTimer = null
  remoteSeq++
  remoteItems.value = []
  remoteLoading.value = false
}

watch(query, (val) => {
  activeIndex.value = 0
  if (!props.search) return
  if (remoteTimer) clearTimeout(remoteTimer)
  const q = (val || '').trim()
  if (!q) {
    resetRemote()
    return
  }
  const seq = ++remoteSeq
  remoteLoading.value = true
  remoteTimer = setTimeout(async () => {
    try {
      const res = await props.search(q)
      if (seq !== remoteSeq) return
      remoteItems.value = Array.isArray(res) ? res : []
    } catch {
      if (seq !== remoteSeq) return
      remoteItems.value = []
    } finally {
      if (seq === remoteSeq) remoteLoading.value = false
    }
  }, 160)
})

watch(
  () => props.modelValue,
  async (open) => {
    if (open) {
      query.value = ''
      resetRemote()
      activeIndex.value = 0
      recentIds.value = loadRecent()
      await nextTick()
      inputRef.value?.focus()
    }
  }
)

function close() {
  emit('update:modelValue', false)
}

async function run(item, event) {
  if (!item) return
  saveRecent(item.id)
  emit('select', item)
  close()
  try {
    await item.action?.(event)
  } catch (e) {
    console.error('[CommandPalette] action failed', e)
  }
}

function moveActive(delta) {
  const total = flatItems.value.length
  if (!total) return
  activeIndex.value = (activeIndex.value + delta + total) % total
  nextTick(() => {
    const el = bodyRef.value?.querySelector(`[data-index="${activeIndex.value}"]`)
    el?.scrollIntoView?.({ block: 'nearest' })
  })
}

function onKeydown(e) {
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    moveActive(1)
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    moveActive(-1)
  } else if (e.key === 'Enter') {
    e.preventDefault()
    run(flatItems.value[activeIndex.value])
  } else if (e.key === 'Escape') {
    e.preventDefault()
    close()
  }
}
</script>

<style>
.cmdk-overlay {
  position: fixed;
  inset: 0;
  z-index: 3000;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding: 14vh 16px 16px;
  background: rgba(15, 15, 20, 0.42);
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
}
.cmdk-dialog {
  width: min(600px, 100%);
  max-height: min(560px, 72vh);
  display: flex;
  flex-direction: column;
  border-radius: 16px;
  background: #ffffff;
  color: #1d1d1f;
  border: 1px solid rgba(0, 0, 0, 0.08);
  box-shadow: 0 24px 70px rgba(0, 0, 0, 0.28), 0 4px 14px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  font-family: var(--font-family, -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif);
}
html[data-theme='dark'] .cmdk-dialog {
  background: #1f1f22;
  color: #f5f5f7;
  border-color: rgba(255, 255, 255, 0.1);
  box-shadow: 0 28px 80px rgba(0, 0, 0, 0.65);
}
.cmdk-search {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 14px;
  height: 54px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.07);
  flex-shrink: 0;
}
html[data-theme='dark'] .cmdk-search { border-bottom-color: rgba(255, 255, 255, 0.08); }
.cmdk-search-icon { color: #98989d; flex-shrink: 0; }
.cmdk-input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: none;
  outline: none;
  background: transparent;
  color: inherit;
  font-size: 15px;
  font-family: inherit;
}
.cmdk-input::placeholder { color: #a1a1a6; }
.cmdk-esc {
  flex-shrink: 0;
  height: 24px;
  padding: 0 7px;
  border-radius: 6px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  background: rgba(0, 0, 0, 0.03);
  color: #86868b;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.03em;
  cursor: pointer;
}
html[data-theme='dark'] .cmdk-esc { border-color: rgba(255, 255, 255, 0.12); background: rgba(255, 255, 255, 0.06); color: #a1a1a6; }
.cmdk-body { flex: 1; overflow-y: auto; padding: 8px; }
.cmdk-group + .cmdk-group { margin-top: 4px; }
.cmdk-loading {
  padding: 9px 12px;
  font-size: 12.5px;
  color: var(--color-text-tertiary, #a1a1aa);
}
.cmdk-group-title {
  padding: 8px 10px 4px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.05em;
  color: #86868b;
  text-transform: uppercase;
}
.cmdk-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 10px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: inherit;
  font-size: 13.5px;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
}
.cmdk-item.is-active { background: var(--admin-tint, rgba(24, 24, 27, 0.06)); color: var(--color-text-primary, #09090b); }
html[data-theme='dark'] .cmdk-item.is-active { background: rgba(255, 255, 255, 0.08); color: #fafafa; }
.cmdk-item-icon { display: inline-flex; align-items: center; font-size: 16px; color: #86868b; flex-shrink: 0; }
.cmdk-item.is-active .cmdk-item-icon { color: inherit; }
.cmdk-item-label { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 500; }
.cmdk-item-hint { font-size: 11.5px; color: #98989d; flex-shrink: 0; }
.cmdk-item.is-active .cmdk-item-hint { color: inherit; opacity: 0.75; }
.cmdk-item-enter { flex-shrink: 0; opacity: 0.8; }
.cmdk-empty { padding: 40px 16px 46px; text-align: center; }
.cmdk-empty-title { font-size: 14px; font-weight: 600; color: #3a3a3c; }
.cmdk-empty-sub { font-size: 12.5px; color: #98989d; margin-top: 5px; }
html[data-theme='dark'] .cmdk-empty-title { color: #d8d8dc; }
.cmdk-footer {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 9px 14px;
  border-top: 1px solid rgba(0, 0, 0, 0.06);
  font-size: 11.5px;
  color: #98989d;
  flex-shrink: 0;
}
html[data-theme='dark'] .cmdk-footer { border-top-color: rgba(255, 255, 255, 0.07); }
.cmdk-foot-item { display: inline-flex; align-items: center; gap: 4px; }
.cmdk-footer kbd {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  border-radius: 4px;
  border: 1px solid rgba(0, 0, 0, 0.1);
  background: rgba(0, 0, 0, 0.03);
  font-family: inherit;
  font-size: 10.5px;
}
html[data-theme='dark'] .cmdk-footer kbd { border-color: rgba(255, 255, 255, 0.12); background: rgba(255, 255, 255, 0.06); }
.cmdk-foot-brand { margin-left: auto; opacity: 0.8; }
.cmdk-enter-active, .cmdk-leave-active { transition: opacity 0.16s ease; }
.cmdk-enter-active .cmdk-dialog, .cmdk-leave-active .cmdk-dialog { transition: transform 0.2s cubic-bezier(0.21, 1.02, 0.73, 1), opacity 0.16s ease; }
.cmdk-enter-from, .cmdk-leave-to { opacity: 0; }
.cmdk-enter-from .cmdk-dialog, .cmdk-leave-to .cmdk-dialog { transform: translateY(-8px) scale(0.98); opacity: 0; }
@media (max-width: 640px) {
  .cmdk-overlay { padding: 8vh 10px 10px; }
  .cmdk-foot-brand { display: none; }
}
@media (prefers-reduced-motion: reduce) {
  .cmdk-enter-active, .cmdk-leave-active, .cmdk-enter-active .cmdk-dialog, .cmdk-leave-active .cmdk-dialog { transition: none; }
}
</style>
