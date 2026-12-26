<template>
  <FloatingPopover v-model="open" placement="bottom-start" :offset="6">
    <template #trigger>
      <button class="drp-trigger" :class="{ 'is-active': !!modelValue?.start }" type="button" aria-label="选择日期范围">
        <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4.5" width="18" height="16" rx="3" /><path d="M8 2.5v4M16 2.5v4M3 9.5h18" /></svg>
        <span class="drp-trigger-text">{{ displayText }}</span>
        <svg class="drp-caret" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6" /></svg>
      </button>
    </template>

    <template #default="{ close }">
      <div class="drp-panel" @click.stop>
        <div class="drp-layout">
          <div class="drp-presets">
            <button type="button" class="drp-preset" @click="applyPreset('today')">今天</button>
            <button type="button" class="drp-preset" @click="applyPreset('7d')">近 7 天</button>
            <button type="button" class="drp-preset" @click="applyPreset('30d')">近 30 天</button>
            <button type="button" class="drp-preset" @click="applyPreset('month')">本月</button>
          </div>

          <div class="drp-calendar">
            <div class="drp-cal-head">
              <button type="button" class="drp-nav" aria-label="上个月" @click="shiftMonth(-1)">
                <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6" /></svg>
              </button>
              <div class="drp-cal-title">{{ viewYear }} 年 {{ viewMonth + 1 }} 月</div>
              <button type="button" class="drp-nav" aria-label="下个月" @click="shiftMonth(1)">
                <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m9 18 6-6-6-6" /></svg>
              </button>
            </div>
            <div class="drp-weekdays">
              <span v-for="w in weekdays" :key="w">{{ w }}</span>
            </div>
            <div class="drp-days">
              <button
                v-for="d in grid"
                :key="d.iso"
                type="button"
                class="drp-day"
                :class="dayClasses(d)"
                :data-iso="d.iso"
                @click="pickDay(d.iso)"
              >
                {{ d.day }}
              </button>
            </div>
          </div>
        </div>

        <div class="drp-footer">
          <span class="drp-summary">{{ draftLabel }}</span>
          <div class="drp-actions">
            <button type="button" class="drp-btn" @click="clearRange">清除</button>
            <button type="button" class="drp-btn drp-btn--primary" :disabled="!draftStart" @click="apply(close)">确定</button>
          </div>
        </div>
      </div>
    </template>
  </FloatingPopover>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import FloatingPopover from './FloatingPopover.vue'
import {
  addDays,
  buildMonthMatrix,
  formatRangeLabel,
  parseISODate,
  presetRange,
  toISODate
} from '../../utils/dateRange'

const props = defineProps({
  modelValue: {
    type: Object,
    default: () => ({ start: '', end: '' })
  }
})
const emit = defineEmits(['update:modelValue', 'change'])

const open = ref(false)
const weekdays = ['一', '二', '三', '四', '五', '六', '日']
const todayIso = toISODate(new Date())
const draftStart = ref('')
const draftEnd = ref('')
const viewYear = ref(new Date().getFullYear())
const viewMonth = ref(new Date().getMonth())

const displayText = computed(() => formatRangeLabel(props.modelValue?.start, props.modelValue?.end))
const draftLabel = computed(() => formatRangeLabel(draftStart.value, draftEnd.value))
const grid = computed(() => buildMonthMatrix(viewYear.value, viewMonth.value))

watch(open, (isOpen) => {
  if (!isOpen) return
  draftStart.value = props.modelValue?.start || ''
  draftEnd.value = props.modelValue?.end || ''
  const anchor = parseISODate(draftEnd.value || draftStart.value) || new Date()
  viewYear.value = anchor.getFullYear()
  viewMonth.value = anchor.getMonth()
})

function shiftMonth(delta) {
  const date = new Date(viewYear.value, viewMonth.value + delta, 1)
  viewYear.value = date.getFullYear()
  viewMonth.value = date.getMonth()
}

function pickDay(iso) {
  if (!draftStart.value || (draftStart.value && draftEnd.value)) {
    draftStart.value = iso
    draftEnd.value = ''
    return
  }
  if (iso < draftStart.value) {
    draftEnd.value = draftStart.value
    draftStart.value = iso
  } else {
    draftEnd.value = iso
  }
}

function dayClasses(d) {
  const start = draftStart.value
  const end = draftEnd.value
  return {
    'is-outside': !d.inMonth,
    'is-today': d.iso === todayIso,
    'is-selected': d.iso === start || d.iso === end,
    'is-start': d.iso === start,
    'is-end': d.iso === end,
    'is-in-range': !!start && !!end && d.iso > start && d.iso < end
  }
}

function commit(range, close) {
  emit('update:modelValue', range)
  emit('change', range)
  close?.()
}

function apply(close) {
  if (!draftStart.value) return
  commit({ start: draftStart.value, end: draftEnd.value || draftStart.value }, close)
}

function applyPreset(preset) {
  const range = presetRange(preset)
  draftStart.value = range.start
  draftEnd.value = range.end
  commit(range, () => { open.value = false })
}

function clearRange() {
  draftStart.value = ''
  draftEnd.value = ''
  commit({ start: '', end: '' }, () => { open.value = false })
}
</script>

<style>
.drp-trigger {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 34px;
  padding: 0 11px;
  border-radius: 10px;
  border: 1px solid var(--admin-border, rgba(0, 0, 0, 0.12));
  background: var(--admin-surface, #fff);
  color: var(--color-text-secondary, #6e6e73);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
  transition: border-color 0.15s ease, color 0.15s ease, background-color 0.15s ease;
}
.drp-trigger:hover, .drp-trigger.is-active {
  border-color: var(--admin-border-strong, rgba(0, 0, 0, 0.24));
  color: var(--color-text-primary, #1d1d1f);
}
.drp-trigger.is-active {
  background: var(--admin-tint, rgba(24, 24, 27, 0.06));
  border-color: var(--admin-border-strong, rgba(24, 24, 27, 0.2));
  color: var(--color-text-primary, #09090b);
}
.drp-caret { opacity: 0.6; }
.drp-panel {
  width: 372px;
  max-width: calc(100vw - 24px);
  font-family: var(--font-family, -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif);
}
.drp-layout { display: flex; }
.drp-presets {
  width: 92px;
  padding: 8px 6px 8px 4px;
  border-right: 1px solid rgba(0, 0, 0, 0.07);
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex-shrink: 0;
}
html[data-theme='dark'] .drp-presets { border-right-color: rgba(255, 255, 255, 0.08); }
.drp-preset {
  height: 30px;
  padding: 0 8px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #3a3a3c;
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 500;
  text-align: left;
  cursor: pointer;
}
.drp-preset:hover { background: var(--admin-hover, rgba(9, 9, 11, 0.05)); color: var(--color-text-primary, #09090b); }
html[data-theme='dark'] .drp-preset { color: #d8d8dc; }
html[data-theme='dark'] .drp-preset:hover { background: rgba(255, 255, 255, 0.08); color: #fafafa; }
.drp-calendar { flex: 1; padding: 8px 10px 4px; min-width: 0; }
.drp-cal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 30px;
  margin-bottom: 4px;
}
.drp-cal-title { font-size: 13px; font-weight: 600; color: var(--color-text-primary, #1d1d1f); }
.drp-nav {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: #6e6e73;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}
.drp-nav:hover { background: rgba(0, 0, 0, 0.06); color: #1d1d1f; }
html[data-theme='dark'] .drp-nav:hover { background: rgba(255, 255, 255, 0.08); color: #fff; }
.drp-weekdays {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  margin-bottom: 2px;
}
.drp-weekdays span {
  height: 26px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 600;
  color: #98989d;
}
.drp-days { display: grid; grid-template-columns: repeat(7, 1fr); row-gap: 2px; }
.drp-day {
  position: relative;
  height: 32px;
  border: none;
  background: transparent;
  border-radius: 8px;
  color: var(--color-text-primary, #1d1d1f);
  font-family: inherit;
  font-size: 12.5px;
  font-variant-numeric: tabular-nums;
  cursor: pointer;
  transition: background-color 0.12s ease, color 0.12s ease;
}
.drp-day:hover { background: rgba(0, 0, 0, 0.06); }
html[data-theme='dark'] .drp-day:hover { background: rgba(255, 255, 255, 0.09); }
.drp-day.is-outside { color: #c7c7cc; }
html[data-theme='dark'] .drp-day.is-outside { color: #5a5a5e; }
.drp-day.is-today { font-weight: 700; box-shadow: inset 0 0 0 1px var(--admin-border-strong, rgba(24, 24, 27, 0.28)); }
.drp-day.is-in-range { background: var(--admin-tint, rgba(24, 24, 27, 0.07)); border-radius: 0; color: var(--color-text-primary, #09090b); }
.drp-day.is-selected {
  background: var(--admin-ink, #18181b);
  color: var(--admin-ink-contrast, #fff);
  font-weight: 600;
  border-radius: 8px;
  box-shadow: none;
}
html[data-theme='dark'] .drp-day.is-selected { background: var(--admin-ink, #fafafa); color: var(--admin-ink-contrast, #09090b); }
.drp-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 9px 10px 9px 12px;
  border-top: 1px solid rgba(0, 0, 0, 0.07);
}
html[data-theme='dark'] .drp-footer { border-top-color: rgba(255, 255, 255, 0.08); }
.drp-summary {
  font-size: 11.5px;
  color: #86868b;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.drp-actions { display: flex; gap: 6px; flex-shrink: 0; }
.drp-btn {
  height: 28px;
  padding: 0 10px;
  border-radius: 7px;
  border: 1px solid rgba(0, 0, 0, 0.12);
  background: #fff;
  color: #1d1d1f;
  font-family: inherit;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
}
.drp-btn:hover { background: #f5f5f7; }
.drp-btn--primary {
  background: var(--admin-ink, #18181b);
  border-color: transparent;
  color: var(--admin-ink-contrast, #fff);
}
.drp-btn--primary:hover { background: var(--admin-ink-hover, #2e2e33); }
.drp-btn--primary:disabled { opacity: 0.45; cursor: not-allowed; }
html[data-theme='dark'] .drp-btn { background: #3a3a3d; border-color: rgba(255, 255, 255, 0.12); color: #f5f5f7; }
html[data-theme='dark'] .drp-btn:hover { background: #46464a; }
html[data-theme='dark'] .drp-btn--primary { background: var(--admin-ink, #fafafa); border-color: transparent; color: var(--admin-ink-contrast, #09090b); }
@media (max-width: 480px) {
  .drp-layout { flex-direction: column; }
  .drp-presets { width: auto; flex-direction: row; flex-wrap: wrap; border-right: none; border-bottom: 1px solid rgba(0, 0, 0, 0.07); padding: 6px; }
  .drp-preset { height: 28px; text-align: center; }
}
</style>
