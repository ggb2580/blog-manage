import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import OtpInput from '../components/common/OtpInput.vue'
import { sanitizeOtp } from '../utils/otp'

describe('sanitizeOtp', () => {
  it('keeps digits only and enforces length', () => {
    expect(sanitizeOtp('12a3 4-56', { length: 6, numeric: true })).toBe('123456')
    expect(sanitizeOtp('123456789', { length: 6 })).toBe('123456')
    expect(sanitizeOtp('ab-cd', { length: 4, numeric: false })).toBe('ABCD')
    expect(sanitizeOtp(null, { length: 6 })).toBe('')
  })
})

describe('OtpInput (input-otp style)', () => {
  it('renders one slot per digit and emits sanitized value on input', async () => {
    const wrapper = mount(OtpInput, { props: { modelValue: '', length: 6, numeric: true } })
    expect(wrapper.findAll('.otp-slot')).toHaveLength(6)
    expect(wrapper.findAll('.otp-dot')).toHaveLength(6)

    const input = wrapper.find('.otp-real')
    await input.setValue('12ab34')
    expect(wrapper.emitted('update:modelValue')[0][0]).toBe('1234')
    expect(wrapper.emitted('complete')).toBeUndefined()
  })

  it('renders filled chars and emits complete once length is reached', async () => {
    const wrapper = mount(OtpInput, { props: { modelValue: '123', length: 6 } })
    expect(wrapper.findAll('.otp-char').map((n) => n.text())).toEqual(['1', '2', '3'])
    await wrapper.find('.otp-real').setValue('123456')
    expect(wrapper.emitted('update:modelValue')[0][0]).toBe('123456')
    expect(wrapper.emitted('complete')[0][0]).toBe('123456')
  })

  it('handles paste events and hides raw input value from slots overflow', async () => {
    const wrapper = mount(OtpInput, { props: { modelValue: '', length: 4 } })
    const input = wrapper.find('.otp-real')
    await input.trigger('paste', { clipboardData: { getData: () => '12-34-56' } })
    expect(wrapper.emitted('update:modelValue')[0][0]).toBe('1234')
    expect(wrapper.emitted('complete')).toBeTruthy()
  })

  it('focuses hidden input on click and honors disabled state', async () => {
    const wrapper = mount(OtpInput, { props: { modelValue: '', disabled: true } })
    await wrapper.trigger('click')
    expect(document.activeElement).not.toBe(wrapper.find('.otp-real').element)
    expect(wrapper.find('.otp-real').attributes('disabled')).toBeDefined()
  })
})
