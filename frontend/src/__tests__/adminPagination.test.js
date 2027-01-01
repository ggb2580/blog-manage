import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AdminPagination from '../components/common/AdminPagination.vue'

// jsdom 下 Element Plus 的 sizes 下拉会触发递归更新，这里用轻量桩验证事件协议
const PagerStub = {
  name: 'ElPagination',
  props: ['currentPage', 'pageSize', 'total', 'pageSizes', 'pagerCount', 'size', 'layout'],
  template: '<div class="pager-stub"><button class="go-2" @click="$emit(\'current-change\', 2)">2</button><button class="size-20" @click="$emit(\'size-change\', 20)">20</button></div>'
}

function mountPagination(props = {}) {
  return mount(AdminPagination, {
    props: { page: 1, size: 10, total: 42, ...props },
    global: { stubs: { ElPagination: PagerStub, teleport: true, transition: false } }
  })
}

describe('AdminPagination', () => {
  it('renders total count and hides itself when empty', () => {
    const wrapper = mountPagination({ page: 2, size: 10, total: 42 })
    expect(wrapper.find('.ap-summary').text()).toContain('42')
    expect(wrapper.find('.ap-summary').text()).toContain('第 2 / 5 页')
    expect(mountPagination({ total: 0 }).find('.ap-root').exists()).toBe(false)
  })

  it('emits page change with current size and passes total/size to pager', async () => {
    const wrapper = mountPagination({ page: 1, size: 10, total: 60 })
    const pager = wrapper.findComponent(PagerStub)
    expect(pager.props('total')).toBe(60)
    expect(pager.props('pageSize')).toBe(10)
    expect(pager.props('size')).toBe('small')
    await wrapper.find('.go-2').trigger('click')
    expect(wrapper.emitted('update:page')[0]).toEqual([2])
    expect(wrapper.emitted('change')[0][0]).toEqual({ page: 2, size: 10 })
  })

  it('emits size change and resets to first page', async () => {
    const wrapper = mountPagination({ page: 3, size: 10, total: 60 })
    await wrapper.find('.size-20').trigger('click')
    expect(wrapper.emitted('update:size')[0]).toEqual([20])
    expect(wrapper.emitted('update:page')[0]).toEqual([1])
    expect(wrapper.emitted('change')[0][0]).toEqual({ page: 1, size: 20 })
  })

  it('clamps summary range when page exceeds total pages', () => {
    const wrapper = mountPagination({ page: 9, size: 10, total: 42 })
    expect(wrapper.find('.ap-summary').text()).toContain('41–42')
  })

  it('ignores redundant page/size events', async () => {
    const wrapper = mountPagination({ page: 2, size: 10, total: 60 })
    const pager = wrapper.findComponent(PagerStub)
    pager.vm.$emit('current-change', 2)
    pager.vm.$emit('size-change', 10)
    await wrapper.vm.$nextTick()
    expect(wrapper.emitted('change')).toBeUndefined()
  })
})
