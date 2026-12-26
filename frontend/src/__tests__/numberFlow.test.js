import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import NumberFlow from '../components/common/NumberFlow.vue'
import { formatNumber, toFlowChars } from '../utils/numberFlow'

describe('numberFlow utils', () => {
  it('formats integers with thousands separators and decimals', () => {
    expect(formatNumber(0)).toBe('0')
    expect(formatNumber(1234567)).toBe('1,234,567')
    expect(formatNumber(1234.5, { decimals: 2 })).toBe('1,234.50')
    expect(formatNumber(-9876, { separator: ' ' })).toBe('-9 876')
    expect(formatNumber('abc')).toBe('0')
    expect(formatNumber(NaN)).toBe('0')
    expect(formatNumber(-0.001, { decimals: 2 })).toBe('0.00')
  })

  it('splits text into unicode chars', () => {
    expect(toFlowChars('12,345')).toEqual(['1', '2', ',', '3', '4', '5'])
  })
})

describe('NumberFlow component', () => {
  it('renders accessible full text and rolls digit columns on update', async () => {
    const wrapper = mount(NumberFlow, { props: { value: 1234, prefix: '¥', suffix: ' 次' } })
    expect(wrapper.attributes('aria-label')).toBe('¥1,234 次')
    expect(wrapper.findAll('.nf-col')).toHaveLength(4)
    const firstCol = wrapper.findAll('.nf-col')[0]
    expect(firstCol.attributes('style')).toContain('translateY(-1em)')

    await wrapper.setProps({ value: 9876 })
    await nextTick()
    expect(wrapper.attributes('aria-label')).toBe('¥9,876 次')
    expect(wrapper.findAll('.nf-col')[0].attributes('style')).toContain('translateY(-9em)')
  })

  it('grows columns when digit count increases', async () => {
    const wrapper = mount(NumberFlow, { props: { value: 99 } })
    expect(wrapper.findAll('.nf-col')).toHaveLength(2)
    await wrapper.setProps({ value: 1000 })
    await nextTick()
    expect(wrapper.findAll('.nf-col')).toHaveLength(4)
    expect(wrapper.attributes('aria-label')).toBe('1,000')
  })
})
