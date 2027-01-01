import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import UploadZone from '../components/common/UploadZone.vue'
import { matchesAccept, validateFiles, formatFileSize } from '../utils/uploadValidation'

function fakeFile(name, type, size) {
  const file = new File(['x'], name, { type })
  Object.defineProperty(file, 'size', { value: size })
  return file
}

describe('upload validation (react-dropzone style)', () => {
  it('matches MIME wildcards and extensions', () => {
    expect(matchesAccept({ name: 'a.PNG', type: 'image/png' }, 'image/*,audio/*')).toBe(true)
    expect(matchesAccept({ name: 'a.mp3', type: 'audio/mpeg' }, 'image/*')).toBe(false)
    expect(matchesAccept({ name: 'a.txt', type: 'text/plain' }, '.txt')).toBe(true)
    expect(matchesAccept({ name: 'a.txt', type: '' }, '')).toBe(true)
  })

  it('separates accepted and rejected files with reasons', () => {
    const ok = fakeFile('ok.png', 'image/png', 1024)
    const big = fakeFile('big.png', 'image/png', 11 * 1024 * 1024)
    const wrong = fakeFile('doc.pdf', 'application/pdf', 1024)
    const empty = fakeFile('empty.png', 'image/png', 0)
    const { accepted, rejected } = validateFiles([ok, big, wrong, empty], { accept: 'image/*', maxSizeMb: 10 })
    expect(accepted).toEqual([ok])
    expect(rejected.map((r) => r.reason)).toEqual(['文件超过 10MB 限制', '不支持的文件类型', '文件内容为空'])
  })

  it('formats file sizes', () => {
    expect(formatFileSize(0)).toBe('0 B')
    expect(formatFileSize(2048)).toBe('2.0 KB')
    expect(formatFileSize(5 * 1024 * 1024)).toBe('5.0 MB')
  })
})

describe('UploadZone component', () => {
  it('emits accepted files on drop and rejected files for invalid ones', async () => {
    const wrapper = mount(UploadZone, { props: { accept: 'image/*', maxSizeMb: 1 } })
    const ok = fakeFile('a.png', 'image/png', 500)
    const bad = fakeFile('b.txt', 'text/plain', 10)
    await wrapper.trigger('drop', { dataTransfer: { files: [ok, bad] } })
    expect(wrapper.emitted('files')[0][0]).toEqual([ok])
    expect(wrapper.emitted('reject')[0][0][0].reason).toBe('不支持的文件类型')
  })

  it('toggles dragging state and opens native picker on click', async () => {
    const wrapper = mount(UploadZone)
    const input = wrapper.find('input')
    input.element.click = vi.fn()
    await wrapper.trigger('dragenter')
    expect(wrapper.classes()).toContain('is-dragging')
    await wrapper.trigger('dragleave')
    expect(wrapper.classes()).not.toContain('is-dragging')
    await wrapper.find('.uz-zone').trigger('click')
    expect(input.element.click).toHaveBeenCalled()
  })

  it('reports extra files rejected in single-file mode', async () => {
    const wrapper = mount(UploadZone, { props: { multiple: false, accept: 'image/*' } })
    const a = fakeFile('a.png', 'image/png', 500)
    const b = fakeFile('b.png', 'image/png', 500)
    await wrapper.trigger('drop', { dataTransfer: { files: [a, b] } })
    expect(wrapper.emitted('files')[0][0]).toEqual([a])
    expect(wrapper.emitted('reject')[0][0]).toEqual([{ file: b, reason: '仅支持选择 1 个文件' }])
  })

  it('does not emit when disabled', async () => {
    const wrapper = mount(UploadZone, { props: { disabled: true } })
    const ok = fakeFile('a.png', 'image/png', 100)
    await wrapper.trigger('drop', { dataTransfer: { files: [ok] } })
    expect(wrapper.emitted('files')).toBeUndefined()
  })
})
