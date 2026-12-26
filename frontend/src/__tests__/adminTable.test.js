import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import AdminTable from '../components/common/AdminTable.vue'

const columns = [
  { key: 'title', label: '标题', sortable: true },
  { key: 'views', label: '阅读', sortable: true, align: 'center' },
  { key: 'actions', label: '操作', hideable: false }
]
const rows = [
  { id: 1, title: 'Beta', views: 20 },
  { id: 2, title: 'Alpha', views: 100 },
  { id: 3, title: 'Gamma', views: 5 }
]

function mountTable(props = {}) {
  return mount(AdminTable, {
    props: {
      columns,
      rows,
      storageKey: 'test-table',
      ...props
    },
    slots: {
      'cell-actions': '<template #cell-actions="{ row }"><button class="row-del" :data-id="row.id">删除</button></template>'
    },
    global: { stubs: { teleport: true, transition: false } }
  })
}

describe('AdminTable (TanStack style)', () => {
  beforeEach(() => localStorage.clear())

  it('sorts rows locally when clicking sortable headers', async () => {
    const wrapper = mountTable()
    const headers = wrapper.findAll('th')
    await headers[1].trigger('click') // views asc
    expect(wrapper.emitted('update:sort')[0][0]).toEqual({ key: 'views', order: 'asc' })
    await wrapper.setProps({ sort: { key: 'views', order: 'asc' } })
    expect(wrapper.findAll('tbody .at-row').map((r) => r.find('td .row-del').attributes('data-id'))).toEqual(['3', '1', '2'])

    await wrapper.setProps({ sort: { key: 'views', order: 'desc' } })
    expect(wrapper.findAll('tbody .at-row').map((r) => r.find('td .row-del').attributes('data-id'))).toEqual(['2', '1', '3'])
  })

  it('emits sort changes through asc -> desc -> none and respects manualSorting', async () => {
    const wrapper = mount(AdminTable, {
      props: { columns, rows, manualSorting: true, sort: { key: 'title', order: 'asc' }, storageKey: 'test-manual' },
      global: { stubs: { teleport: true, transition: false } }
    })
    await wrapper.findAll('th')[0].trigger('click')
    expect(wrapper.emitted('update:sort')[0][0]).toEqual({ key: 'title', order: 'desc' })
    await wrapper.setProps({ sort: { key: 'title', order: 'desc' } })
    await wrapper.findAll('th')[0].trigger('click')
    expect(wrapper.emitted('update:sort')[1][0]).toEqual({ key: '', order: '' })
    // manualSorting 下不改变行顺序
    expect(wrapper.findAll('tbody .at-row')[0].text()).toContain('Beta')
  })

  it('supports row selection and select-all with indeterminate state', async () => {
    const wrapper = mountTable({ selectable: true, selectedKeys: [] })
    const boxes = wrapper.findAll('tbody .at-check')
    await boxes[0].setValue(true)
    expect(wrapper.emitted('update:selectedKeys')[0][0]).toEqual([1])

    await wrapper.setProps({ selectedKeys: [1] })
    const headCheck = wrapper.find('thead .at-check')
    expect(headCheck.element.indeterminate).toBe(true)

    await headCheck.setValue(true)
    expect(wrapper.emitted('update:selectedKeys').at(-1)[0]).toEqual([1, 2, 3])

    await wrapper.setProps({ selectedKeys: [1, 2, 3] })
    await wrapper.find('thead .at-check').setValue(false)
    expect(wrapper.emitted('update:selectedKeys').at(-1)[0]).toEqual([])
  })

  it('hides columns via column settings and persists preferences', async () => {
    const wrapper = mountTable()
    expect(wrapper.findAll('thead th')).toHaveLength(3)
    await wrapper.find('.at-tool-btn').trigger('click')
    await nextTick()
    // 列设置浮层默认展示所有可隐藏列（不含操作列）
    const items = wrapper.findAll('.at-col-item')
    expect(items).toHaveLength(2)
    await items[0].find('input').setValue(false)
    await nextTick()
    expect(wrapper.findAll('thead th')).toHaveLength(2)
    expect(JSON.parse(localStorage.getItem('admin.table.test-table')).hidden).toEqual(['title'])

    // 重新挂载后沿用本地设置
    const remounted = mountTable()
    expect(remounted.findAll('thead th')).toHaveLength(2)
    // 密度切换也会持久化
    const densityButtons = remounted.findAll('.at-density-btn')
    await densityButtons[0].trigger('click')
    expect(remounted.classes()).toContain('at-density--compact')
    expect(JSON.parse(localStorage.getItem('admin.table.test-table')).density).toBe('compact')
  })

  it('shows skeleton rows while loading and empty slot when no data', async () => {
    const wrapper = mountTable({ loading: true, loadingRows: 3 })
    expect(wrapper.findAll('.at-row--skeleton')).toHaveLength(3)
    await wrapper.setProps({ loading: false, rows: [] })
    expect(wrapper.find('.at-empty').text()).toContain('暂无数据')
    expect(wrapper.find('.at-empty svg').exists()).toBe(true)
  })
})
