import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import FloatingPopover from '../components/common/FloatingPopover.vue'

function rect(left, top, width, height) {
  return { left, top, right: left + width, bottom: top + height, width, height, x: left, y: top, toJSON() {} }
}

describe('FloatingPopover (floating-ui style positioning)', () => {
  it('opens on trigger click, positions below trigger and closes on outside click / Escape', async () => {
    const wrapper = mount(FloatingPopover, {
      props: { placement: 'bottom-end' },
      slots: { trigger: '<button class="t">菜单</button>', default: '<div class="menu-item" role="menuitem">设置</div>' },
      global: { stubs: { teleport: true, transition: false } },
      attachTo: document.body
    })
    const trigger = wrapper.find('.fp-trigger')
    trigger.element.getBoundingClientRect = () => rect(1000, 20, 80, 34)

    await trigger.trigger('click')
    await nextTick()
    const panel = wrapper.find('.fp-panel')
    expect(panel.exists()).toBe(true)
    expect(panel.attributes('style')).toContain('visibility: visible')
    expect(wrapper.emitted('update:modelValue').at(-1)).toEqual([true])

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))
    await nextTick()
    expect(wrapper.find('.fp-panel').exists()).toBe(false)
    expect(wrapper.emitted('update:modelValue').at(-1)).toEqual([false])
    wrapper.unmount()
  })

  it('closes when clicking outside the panel', async () => {
    const wrapper = mount(FloatingPopover, {
      slots: { trigger: '<button class="t">菜单</button>', default: '<div>内容</div>' },
      global: { stubs: { teleport: true, transition: false } },
      attachTo: document.body
    })
    await wrapper.find('.fp-trigger').trigger('click')
    await nextTick()
    expect(wrapper.find('.fp-panel').exists()).toBe(true)
    document.body.dispatchEvent(new MouseEvent('mousedown', { bubbles: true }))
    await nextTick()
    expect(wrapper.find('.fp-panel').exists()).toBe(false)
    wrapper.unmount()
  })
})
