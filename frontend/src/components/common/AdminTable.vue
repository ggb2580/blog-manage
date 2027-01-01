<template>
  <div class="at-root" :class="`at-density--${density}`">
    <div v-if="showToolbar" class="at-toolbar">
      <div class="at-toolbar-left">
        <slot name="toolbar-left" />
      </div>
      <div class="at-toolbar-right">
        <div class="at-density" role="group" aria-label="表格密度">
          <button
            v-for="d in densityOptions"
            :key="d.value"
            type="button"
            class="at-density-btn"
            :class="{ 'is-active': density === d.value }"
            :title="d.label"
            :aria-pressed="density === d.value"
            @click="setDensity(d.value)"
          >
            {{ d.short }}
          </button>
        </div>
        <FloatingPopover v-if="hideableColumns.length" placement="bottom-end">
          <template #trigger>
            <button type="button" class="at-tool-btn" title="列显示设置">
              <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2.5" /><path d="M9 4v16M15 4v16" /></svg>
              <span>列设置</span>
            </button>
          </template>
          <template #default>
            <div class="at-col-menu">
              <div class="at-col-title">显示的列</div>
              <label v-for="col in hideableColumns" :key="col.key" class="at-col-item">
                <input type="checkbox" :checked="!isHidden(col.key)" @change="toggleColumn(col.key)" />
                <span>{{ col.label }}</span>
              </label>
              <button v-if="hiddenKeys.length" type="button" class="at-col-reset" @click="showAllColumns">显示全部列</button>
              <button type="button" class="at-col-reset" @click="resetPrefs">恢复默认</button>
            </div>
          </template>
        </FloatingPopover>
      </div>
    </div>

    <div class="at-scroll">
      <table class="at-table">
        <thead>
          <tr>
            <th v-if="selectable" class="at-th at-th--check">
              <input
                type="checkbox"
                class="at-check"
                aria-label="全选当前页"
                :checked="allSelected"
                :indeterminate.prop="someSelected"
                @change="toggleAll"
              />
            </th>
            <th
              v-for="col in visibleColumns"
              :key="col.key"
              class="at-th"
              :class="[col.align ? 'is-' + col.align : '', { 'is-sortable': col.sortable, 'is-sorted': sort?.key === col.key, 'at-th--sticky': col.sticky }]"
              :style="colStyle(col)"
              :tabindex="col.sortable ? 0 : undefined"
              :aria-sort="col.sortable ? (sort?.key === col.key ? (sort?.order === 'asc' ? 'ascending' : 'descending') : 'none') : undefined"
              @click="col.sortable && toggleSort(col)"
              @keydown.enter.prevent="col.sortable && toggleSort(col)"
              @keydown.space.prevent="col.sortable && toggleSort(col)"
            >
              <slot :name="'head-' + col.key" :column="col">{{ col.label }}</slot>
              <span v-if="col.sortable" class="at-sort" aria-hidden="true">
                <svg viewBox="0 0 12 16" width="9" height="12" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <path class="at-sort-up" :class="{ active: sort?.key === col.key && sort?.order === 'asc' }" d="M2 6.5 6 2.5l4 4" />
                  <path class="at-sort-down" :class="{ active: sort?.key === col.key && sort?.order === 'desc' }" d="M2 9.5l4 4 4-4" />
                </svg>
              </span>
            </th>
          </tr>
        </thead>
        <tbody v-if="loading">
          <tr v-for="n in loadingRows" :key="'sk-' + n" class="at-row at-row--skeleton">
            <td v-if="selectable" class="at-td"><span class="at-skeleton at-skeleton--check" /></td>
            <td v-for="col in visibleColumns" :key="col.key" class="at-td"><span class="at-skeleton" /></td>
          </tr>
        </tbody>
        <tbody v-else-if="sortedRows.length">
          <tr
            v-for="(row, index) in sortedRows"
            :key="row[rowKey]"
            class="at-row"
            :class="{ 'is-selected': isSelected(row) }"
            @click="$emit('row-click', row)"
          >
            <td v-if="selectable" class="at-td at-td--check" @click.stop>
              <input
                type="checkbox"
                class="at-check"
                :aria-label="'选择第 ' + (index + 1) + ' 行'"
                :checked="isSelected(row)"
                @change="toggleRow(row)"
              />
            </td>
            <td
              v-for="col in visibleColumns"
              :key="col.key"
              class="at-td"
              :class="[col.align ? 'is-' + col.align : '', { 'at-td--sticky': col.sticky }]"
              :style="colStyle(col)"
            >
              <slot :name="'cell-' + col.key" :row="row" :value="row[col.key]" :index="index">
                {{ displayValue(col, row) }}
              </slot>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-if="!loading && !sortedRows.length" class="at-empty">
        <slot name="empty">
          <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M3 7.5 12 3l9 4.5-9 4.5-9-4.5z" /><path d="M3 7.5V17l9 4 9-4V7.5" /><path d="M12 12v9" /></svg>
          <span>{{ emptyText }}</span>
        </slot>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import FloatingPopover from './FloatingPopover.vue'

/**
 * TanStack Table 风格的后台数据表格：
 * - 列定义驱动、支持受控/本地排序、整页全选与跨页保留选择
 * - 列显示隐藏 + 行密度设置本地持久化（按 storageKey 隔离）
 * - 骨架屏加载态、空状态插槽、所有单元格可通过插槽自定义
 */
const props = defineProps({
  columns: { type: Array, required: true },
  rows: { type: Array, default: () => [] },
  rowKey: { type: String, default: 'id' },
  loading: { type: Boolean, default: false },
  loadingRows: { type: Number, default: 6 },
  selectable: { type: Boolean, default: false },
  selectedKeys: { type: Array, default: () => [] },
  sort: { type: Object, default: () => ({ key: '', order: '' }) },
  manualSorting: { type: Boolean, default: false },
  showToolbar: { type: Boolean, default: true },
  storageKey: { type: String, default: '' },
  emptyText: { type: String, default: '暂无数据' }
})
const emit = defineEmits(['update:selectedKeys', 'update:sort', 'row-click'])

const densityOptions = [
  { value: 'compact', label: '紧凑', short: '紧' },
  { value: 'cozy', label: '标准', short: '中' },
  { value: 'comfortable', label: '宽松', short: '宽' }
]

function prefsKey() {
  return props.storageKey ? `admin.table.${props.storageKey}` : ''
}

function loadPrefs() {
  const fallback = { hidden: [], density: 'cozy' }
  try {
    const raw = prefsKey() ? localStorage.getItem(prefsKey()) : null
    if (!raw) return fallback
    const parsed = JSON.parse(raw)
    return {
      hidden: Array.isArray(parsed.hidden) ? parsed.hidden : [],
      density: ['compact', 'cozy', 'comfortable'].includes(parsed.density) ? parsed.density : 'cozy'
    }
  } catch {
    return fallback
  }
}

const initial = loadPrefs()
// 清理本地已不存在的列键，避免历史配置把当前列全部隐藏
const hiddenKeys = ref(initial.hidden.filter((key) => props.columns.some((c) => c.key === key)))
const density = ref(initial.density)

function persistPrefs() {
  if (!prefsKey()) return
  try {
    localStorage.setItem(prefsKey(), JSON.stringify({ hidden: hiddenKeys.value, density: density.value }))
  } catch {
    /* ignore */
  }
}

function setDensity(value) {
  density.value = value
  persistPrefs()
}

const hideableColumns = computed(() => props.columns.filter((c) => c.hideable !== false))

function isHidden(key) {
  return hiddenKeys.value.includes(key)
}

function toggleColumn(key) {
  if (isHidden(key)) {
    hiddenKeys.value = hiddenKeys.value.filter((k) => k !== key)
  } else {
    const visibleCount = props.columns.filter((c) => !hiddenKeys.value.includes(c.key)).length
    if (visibleCount <= 1) return
    hiddenKeys.value = [...hiddenKeys.value, key]
  }
  persistPrefs()
}

function showAllColumns() {
  hiddenKeys.value = []
  persistPrefs()
}

function resetPrefs() {
  hiddenKeys.value = []
  density.value = 'cozy'
  persistPrefs()
}

const visibleColumns = computed(() => props.columns.filter((c) => !hiddenKeys.value.includes(c.key)))

function colStyle(col) {
  const style = {}
  if (col.width) style.width = typeof col.width === 'number' ? `${col.width}px` : col.width
  if (col.minWidth) style.minWidth = typeof col.minWidth === 'number' ? `${col.minWidth}px` : col.minWidth
  return style
}

function displayValue(col, row) {
  const value = row?.[col.key]
  if (typeof col.formatter === 'function') return col.formatter(value, row)
  return value == null ? '-' : value
}

function toggleSort(col) {
  const current = props.sort || {}
  let next
  if (current.key !== col.key) next = { key: col.key, order: 'asc' }
  else if (current.order === 'asc') next = { key: col.key, order: 'desc' }
  else next = { key: '', order: '' }
  emit('update:sort', next)
}

const sortedRows = computed(() => {
  const rows = props.rows || []
  if (props.manualSorting || !props.sort?.key || !props.sort?.order) return rows
  const { key, order } = props.sort
  const dir = order === 'desc' ? -1 : 1
  return [...rows].sort((a, b) => {
    const av = a?.[key]
    const bv = b?.[key]
    if (av == null && bv == null) return 0
    if (av == null) return 1
    if (bv == null) return -1
    if (typeof av === 'number' && typeof bv === 'number') return (av - bv) * dir
    return String(av).localeCompare(String(bv), 'zh-CN') * dir
  })
})

const selectedSet = computed(() => new Set(props.selectedKeys || []))

function isSelected(row) {
  return selectedSet.value.has(row[props.rowKey])
}

const allSelected = computed(
  () => sortedRows.value.length > 0 && sortedRows.value.every((r) => selectedSet.value.has(r[props.rowKey]))
)
const someSelected = computed(
  () => !allSelected.value && sortedRows.value.some((r) => selectedSet.value.has(r[props.rowKey]))
)

function toggleRow(row) {
  const key = row[props.rowKey]
  if (selectedSet.value.has(key)) {
    emit('update:selectedKeys', (props.selectedKeys || []).filter((k) => k !== key))
  } else {
    emit('update:selectedKeys', [...(props.selectedKeys || []), key])
  }
}

function toggleAll() {
  const pageKeys = sortedRows.value.map((r) => r[props.rowKey])
  if (allSelected.value) {
    const pageSet = new Set(pageKeys)
    emit('update:selectedKeys', (props.selectedKeys || []).filter((k) => !pageSet.has(k)))
  } else {
    emit('update:selectedKeys', [...new Set([...(props.selectedKeys || []), ...pageKeys])])
  }
}

defineExpose({ setDensity, toggleColumn, resetPrefs })
</script>

<style scoped>
.at-root { font-family: inherit; }
.at-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 10px;
}
.at-toolbar-left { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.at-toolbar-right { display: flex; align-items: center; gap: 8px; margin-left: auto; }
.at-density {
  display: inline-flex;
  padding: 2px;
  border-radius: 9px;
  background: var(--admin-hover, rgba(0, 0, 0, 0.05));
  gap: 2px;
}
.at-density-btn {
  height: 26px;
  min-width: 28px;
  padding: 0 7px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: var(--color-text-secondary, #6e6e73);
  font-family: inherit;
  font-size: 11.5px;
  font-weight: 500;
  cursor: pointer;
}
.at-density-btn.is-active {
  background: var(--admin-surface, #fff);
  color: var(--color-text-primary, #1d1d1f);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
}
.at-tool-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 10px;
  border-radius: 9px;
  border: 1px solid var(--admin-border, rgba(0, 0, 0, 0.1));
  background: var(--admin-surface, #fff);
  color: var(--color-text-secondary, #6e6e73);
  font-family: inherit;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
}
.at-tool-btn:hover { border-color: var(--admin-border-strong, rgba(0, 0, 0, 0.2)); color: var(--color-text-primary, #1d1d1f); }
.at-col-menu { min-width: 168px; padding: 4px; }
.at-col-title { padding: 4px 6px 6px; font-size: 11px; font-weight: 600; color: var(--color-text-tertiary, #86868b); letter-spacing: 0.04em; }
.at-col-item {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 32px;
  padding: 0 6px;
  border-radius: 7px;
  font-size: 12.5px;
  cursor: pointer;
}
.at-col-item:hover { background: var(--admin-hover, rgba(0, 0, 0, 0.05)); }
.at-col-item input { accent-color: var(--el-color-primary, #18181b); }
.at-col-reset {
  width: 100%;
  margin-top: 4px;
  height: 30px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: var(--el-color-primary, #18181b);
  font-family: inherit;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  text-align: left;
  padding: 0 6px;
}
.at-col-reset:hover { background: var(--admin-tint, rgba(24, 24, 27, 0.06)); }

.at-scroll { overflow-x: auto; }
.at-th--sticky, .at-td--sticky { position: sticky; right: 0; }
.at-th--sticky { z-index: 2; background: var(--admin-surface, #fff); }
.at-td--sticky { z-index: 1; background: var(--admin-surface, #fff); }
.at-table { width: 100%; border-collapse: separate; border-spacing: 0; font-size: 13px; }
.at-th {
  position: sticky;
  top: 0;
  z-index: 1;
  padding: 11px 10px;
  text-align: left;
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: var(--color-text-tertiary, #86868b);
  background: var(--admin-surface, #fff);
  border-bottom: 1px solid var(--admin-border, rgba(0, 0, 0, 0.08));
  white-space: nowrap;
  user-select: none;
}
.at-th.is-sortable { cursor: pointer; }
.at-th.is-sortable:hover { color: var(--color-text-primary, #1d1d1f); }
.at-th.is-sorted { color: var(--el-color-primary, #18181b); }
.at-th.is-center, .at-td.is-center { text-align: center; }
.at-th.is-right, .at-td.is-right { text-align: right; }
.at-th--check, .at-td--check { width: 40px; padding-left: 4px; padding-right: 4px; text-align: center; }
.at-sort { display: inline-flex; margin-left: 5px; vertical-align: -1px; color: var(--color-text-tertiary, #aeaeB2); }
.at-sort-up, .at-sort-down { opacity: 0.35; }
.at-sort-up.active, .at-sort-down.active { opacity: 1; color: var(--el-color-primary, #18181b); }

.at-td {
  padding: 12px 10px;
  color: var(--color-text-primary, #1d1d1f);
  border-bottom: 1px solid var(--admin-border, rgba(0, 0, 0, 0.06));
  vertical-align: middle;
}
.at-density--compact .at-td { padding-top: 8px; padding-bottom: 8px; }
.at-density--comfortable .at-td { padding-top: 16px; padding-bottom: 16px; }
.at-row { transition: background-color 0.12s ease; }
.at-row:hover .at-td { background: var(--admin-row-hover, #f6f6f8); }
.at-row.is-selected .at-td { background: var(--admin-tint, rgba(24, 24, 27, 0.06)); }
.at-row:last-child .at-td { border-bottom: none; }
.at-check { width: 15px; height: 15px; accent-color: var(--el-color-primary, #18181b); cursor: pointer; vertical-align: middle; }

.at-row--skeleton .at-td { border-bottom: 1px solid var(--admin-border, rgba(0, 0, 0, 0.05)); }
.at-skeleton {
  display: block;
  height: 14px;
  width: 72%;
  border-radius: 6px;
  background: linear-gradient(90deg, rgba(0, 0, 0, 0.05) 25%, rgba(0, 0, 0, 0.09) 37%, rgba(0, 0, 0, 0.05) 63%);
  background-size: 400% 100%;
  animation: at-shimmer 1.3s ease infinite;
}
.at-skeleton--check { width: 15px; height: 15px; margin: 0 auto; border-radius: 4px; }
html[data-theme='dark'] .at-skeleton {
  background: linear-gradient(90deg, rgba(255, 255, 255, 0.06) 25%, rgba(255, 255, 255, 0.12) 37%, rgba(255, 255, 255, 0.06) 63%);
  background-size: 400% 100%;
}
@keyframes at-shimmer { 0% { background-position: 100% 50%; } 100% { background-position: 0 50%; } }
.at-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 48px 16px;
  color: var(--color-text-tertiary, #98989d);
  font-size: 13px;
}
.at-empty svg {
  box-sizing: border-box;
  width: 48px;
  height: 48px;
  padding: 11px;
  border-radius: 14px;
  background: var(--admin-tint, rgba(91, 99, 211, 0.09));
  color: var(--el-color-primary, #5b63d3);
}
.at-empty span { font-weight: 500; }
</style>
