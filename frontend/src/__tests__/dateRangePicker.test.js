import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import DateRangePicker from '../components/common/DateRangePicker.vue'
import { addDays, buildMonthMatrix, formatRangeLabel, parseISODate, presetRange, toISODate } from '../utils/dateRange'

describe('dateRange utils (day-picker style calendar)', () => {
  it('builds a 6x7 Monday-first month matrix', () => {
    const grid = buildMonthMatrix(2026, 11) // 2026-12
    expect(grid).toHaveLength(42)
    expect(grid[0].iso).toBe('2026-11-30') // 2026-12-01 是周二，前面补周一
    expect(grid[0].inMonth).toBe(false)
    expect(grid[1]).toMatchObject({ iso: '2026-12-01', day: 1, inMonth: true })
    expect(grid[41].iso).toBe('2027-01-10')
  })

  it('parses and validates ISO dates safely', () => {
    expect(toISODate(new Date(2026, 0, 5))).toBe('2026-01-05')
    expect(parseISODate('2026-02-28')).toBeInstanceOf(Date)
    expect(parseISODate('2026-02-30')).toBeNull()
    expect(parseISODate('bad')).toBeNull()
    expect(addDays(new Date(2026, 11, 31), 1).getFullYear()).toBe(2027)
  })

  it('computes presets relative to a fixed date and labels ranges', () => {
    const now = new Date(2026, 11, 26)
    expect(presetRange('today', now)).toEqual({ start: '2026-12-26', end: '2026-12-26' })
    expect(presetRange('7d', now)).toEqual({ start: '2026-12-20', end: '2026-12-26' })
    expect(presetRange('30d', now)).toEqual({ start: '2026-11-27', end: '2026-12-26' })
    expect(presetRange('month', now)).toEqual({ start: '2026-12-01', end: '2026-12-26' })
    expect(formatRangeLabel('', '')).toBe('选择日期范围')
    expect(formatRangeLabel('2026-12-01', '')).toBe('2026-12-01')
    expect(formatRangeLabel('2026-12-01', '2026-12-07')).toBe('2026-12-01 至 2026-12-07')
  })
})

describe('DateRangePicker component', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.setSystemTime(new Date(2026, 11, 26, 10, 0, 0))
  })
  afterEach(() => vi.useRealTimers())

  const mountPicker = (modelValue = { start: '', end: '' }) =>
    mount(DateRangePicker, {
      props: { modelValue },
      global: { stubs: { teleport: true, transition: false } }
    })

  it('applies a quick preset and emits the range', async () => {
    const wrapper = mountPicker()
    expect(wrapper.find('.drp-trigger-text').text()).toBe('选择日期范围')
    await wrapper.find('.drp-trigger').trigger('click')
    await nextTick()
    const preset = wrapper.findAll('.drp-preset').find((b) => b.text() === '近 7 天')
    await preset.trigger('click')
    expect(wrapper.emitted('update:modelValue').at(-1)[0]).toEqual({ start: '2026-12-20', end: '2026-12-26' })
    expect(wrapper.emitted('change').at(-1)[0]).toEqual({ start: '2026-12-20', end: '2026-12-26' })
  })

  it('picks a custom start/end range and only commits on confirm', async () => {
    const wrapper = mountPicker()
    await wrapper.find('.drp-trigger').trigger('click')
    await nextTick()
    await wrapper.find('[data-iso="2026-12-10"]').trigger('click')
    await wrapper.find('[data-iso="2026-12-15"]').trigger('click')
    expect(wrapper.find('[data-iso="2026-12-10"]').classes()).toContain('is-start')
    expect(wrapper.find('[data-iso="2026-12-12"]').classes()).toContain('is-in-range')
    expect(wrapper.find('[data-iso="2026-12-15"]').classes()).toContain('is-end')
    // 未点确定前不向外提交
    expect(wrapper.emitted('update:modelValue')).toBeUndefined()
    await wrapper.find('.drp-btn--primary').trigger('click')
    expect(wrapper.emitted('update:modelValue').at(-1)[0]).toEqual({ start: '2026-12-10', end: '2026-12-15' })
  })

  it('swaps when picking an earlier date second and supports clear', async () => {
    const wrapper = mountPicker({ start: '2026-12-10', end: '2026-12-15' })
    expect(wrapper.find('.drp-trigger-text').text()).toBe('2026-12-10 至 2026-12-15')
    await wrapper.find('.drp-trigger').trigger('click')
    await nextTick()
    await wrapper.find('[data-iso="2026-12-20"]').trigger('click')
    await wrapper.find('[data-iso="2026-12-05"]').trigger('click')
    expect(wrapper.find('[data-iso="2026-12-05"]').classes()).toContain('is-start')
    expect(wrapper.find('[data-iso="2026-12-20"]').classes()).toContain('is-end')
    const clearBtn = wrapper.findAll('.drp-btn').find((b) => b.text() === '清除')
    await clearBtn.trigger('click')
    expect(wrapper.emitted('update:modelValue').at(-1)[0]).toEqual({ start: '', end: '' })
  })
})
