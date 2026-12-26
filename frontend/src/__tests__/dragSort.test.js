import { describe, it, expect, beforeEach } from 'vitest'
import { reorderList, useDragSort } from '../composables/useDragSort'

describe('useDragSort (dnd-kit style sortable)', () => {
  beforeEach(() => localStorage.clear())

  it('reorders without mutating source array', () => {
    const source = ['a', 'b', 'c', 'd']
    expect(reorderList(source, 0, 2)).toEqual(['b', 'c', 'a', 'd'])
    expect(reorderList(source, 3, 1)).toEqual(['a', 'd', 'b', 'c'])
    expect(source).toEqual(['a', 'b', 'c', 'd'])
    expect(reorderList(source, -1, 2)).toEqual(source)
    expect(reorderList(source, 1, 1)).toEqual(source)
  })

  it('reorders live on dragOver and persists on dragEnd', () => {
    const { orderedIds, startDrag, dragOver, endDrag, draggingId } = useDragSort(['a', 'b', 'c'], { storageKey: 'test.order' })
    startDrag('a', { dataTransfer: { setData() {} } })
    expect(draggingId.value).toBe('a')
    dragOver('c', { preventDefault() {} })
    expect(orderedIds.value).toEqual(['b', 'c', 'a'])
    endDrag()
    expect(JSON.parse(localStorage.getItem('test.order'))).toEqual(['b', 'c', 'a'])
    expect(draggingId.value).toBeNull()
  })

  it('restores saved order, appends new ids and drops removed ids', () => {
    localStorage.setItem('test.order2', JSON.stringify(['c', 'x', 'a']))
    const { orderedIds } = useDragSort(['a', 'b', 'c'], { storageKey: 'test.order2' })
    expect(orderedIds.value).toEqual(['c', 'a', 'b'])
  })

  it('reset() restores default order and ignores corrupt storage', () => {
    localStorage.setItem('test.order3', '{not-json')
    const sort = useDragSort(['a', 'b'], { storageKey: 'test.order3' })
    expect(sort.orderedIds.value).toEqual(['a', 'b'])
    sort.startDrag('a', {})
    sort.dragOver('b', { preventDefault() {} })
    expect(sort.isCustomized.value).toBe(true)
    sort.reset()
    expect(sort.orderedIds.value).toEqual(['a', 'b'])
    expect(sort.isCustomized.value).toBe(false)
  })
})
