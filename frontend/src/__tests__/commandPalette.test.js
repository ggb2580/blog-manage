import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { nextTick } from 'vue'
import CommandPalette from '../components/admin/CommandPalette.vue'
import { fuzzyScore, filterCommands } from '../utils/fuzzy'

const commands = [
  { id: 'articles', group: '内容', label: '文章管理', hint: '文章', keywords: ['posts'], action: vi.fn() },
  { id: 'comments', group: '内容', label: '评论管理', hint: '评论', keywords: ['comment'], action: vi.fn() },
  { id: 'access', group: '系统', label: '访问数据', hint: '统计', keywords: ['analytics', 'visit'], action: vi.fn() },
  { id: 'settings', group: '系统', label: '系统设置', hint: '配置', keywords: ['setting'], action: vi.fn() }
]

describe('fuzzy command search', () => {
  it('scores exact, prefix and substring matches higher than subsequence', () => {
    expect(fuzzyScore('访问', '访问数据')).toBeGreaterThan(fuzzyScore('访问', '数据访问中心'))
    expect(fuzzyScore('数据', '访问数据')).toBeGreaterThan(0)
    expect(fuzzyScore('ac', '访问 access 管理')).toBeGreaterThan(0)
    expect(fuzzyScore('zzz', '文章管理')).toBe(-1)
    expect(fuzzyScore('', '任何')).toBe(0)
  })

  it('filters by label, group and keywords with ranked results', () => {
    const result = filterCommands(commands, 'visit').map((r) => r.item.id)
    expect(result).toEqual(['access'])
    expect(filterCommands(commands, '').length).toBe(4)
    expect(filterCommands(commands, '评论').map((r) => r.item.id)).toEqual(['comments'])
    expect(filterCommands(commands, '系统').map((r) => r.item.id).sort()).toEqual(['access', 'settings'])
  })
})

describe('CommandPalette (cmdk style)', () => {
  beforeEach(() => {
    localStorage.clear()
    commands.forEach((c) => c.action.mockClear())
  })

  it('filters commands, supports keyboard navigation and runs selected action', async () => {
    const wrapper = mount(CommandPalette, {
      props: { modelValue: false, commands },
      global: { stubs: { teleport: true, transition: false } }
    })
    expect(wrapper.find('.cmdk-dialog').exists()).toBe(false)

    await wrapper.setProps({ modelValue: true })
    await nextTick()
    expect(wrapper.findAll('.cmdk-item')).toHaveLength(4)

    const input = wrapper.find('.cmdk-input')
    await input.setValue('系统')
    await nextTick()
    expect(wrapper.findAll('.cmdk-item')).toHaveLength(2)

    await input.trigger('keydown', { key: 'ArrowDown' })
    await input.trigger('keydown', { key: 'Enter' })
    await flushPromises()

    expect(wrapper.emitted('update:modelValue').at(-1)).toEqual([false])
    const selected = wrapper.emitted('select')[0][0]
    expect(selected.id).toBe('settings')
    expect(selected.action).toHaveBeenCalledTimes(1)
  })

  it('closes on Escape and shows empty state for unknown query, remembers recent', async () => {
    const wrapper = mount(CommandPalette, {
      props: { modelValue: true, commands },
      global: { stubs: { teleport: true, transition: false } }
    })
    await nextTick()
    const input = wrapper.find('.cmdk-input')
    await input.setValue('不存在的命令')
    await nextTick()
    expect(wrapper.find('.cmdk-empty').exists()).toBe(true)

    await input.trigger('keydown', { key: 'Escape' })
    expect(wrapper.emitted('update:modelValue').at(-1)).toEqual([false])

    await wrapper.setProps({ modelValue: true })
    await nextTick()
    wrapper.vm.$emit('update:modelValue', false)
    // 先执行一次命令，验证最近使用会置顶显示
    await input.setValue('设置')
    await nextTick()
    await input.trigger('keydown', { key: 'Enter' })
    await flushPromises()
    expect(JSON.parse(localStorage.getItem('admin.cmdk.recent'))[0]).toBe('settings')
  })

  it('supports async remote search with loading state and picks remote item', async () => {
    const remoteAction = vi.fn()
    const search = vi.fn(async (q) => [{ id: 'article-1', group: '文章', label: '搜索到：' + q, action: remoteAction }])
    const wrapper = mount(CommandPalette, {
      props: { modelValue: true, commands, search, searchGroup: '文章' },
      global: { stubs: { teleport: true, transition: false } }
    })
    await nextTick()
    const input = wrapper.find('.cmdk-input')
    await input.setValue('Redis')
    await nextTick()
    expect(wrapper.find('.cmdk-loading').exists()).toBe(true)

    await new Promise((r) => setTimeout(r, 240))
    await flushPromises()
    expect(search).toHaveBeenCalledWith('Redis')
    expect(wrapper.find('.cmdk-loading').exists()).toBe(false)
    const labels = wrapper.findAll('.cmdk-item-label').map((e) => e.text())
    expect(labels[0]).toBe('搜索到：Redis')

    await wrapper.find('.cmdk-item').trigger('click')
    await flushPromises()
    expect(wrapper.emitted('select')[0][0].id).toBe('article-1')
    expect(remoteAction).toHaveBeenCalledTimes(1)

    // 清空输入后远程结果应消失
    await wrapper.setProps({ modelValue: true })
    await input.setValue('')
    await nextTick()
    expect(wrapper.findAll('.cmdk-item-label').some((e) => e.text().startsWith('搜索到'))).toBe(false)
  })
})
