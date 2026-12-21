import { describe, it, expect } from 'vitest'
import { formatDateTime } from '../utils/datetime'

describe('formatDateTime', () => {
  it('formats ISO strings without T', () => {
    expect(formatDateTime('2026-05-13T22:50:17')).toBe('2026-05-13 22:50:17')
    expect(formatDateTime('2026-05-13T22:50:17.123')).toBe('2026-05-13 22:50:17')
    expect(formatDateTime('2026-05-13 22:50:17')).toBe('2026-05-13 22:50:17')
  })

  it('omits seconds when requested', () => {
    expect(formatDateTime('2026-05-13T22:50:17', { seconds: false })).toBe('2026-05-13 22:50')
  })

  it('handles empty values gracefully', () => {
    expect(formatDateTime(null)).toBe('-')
    expect(formatDateTime('')).toBe('-')
    expect(formatDateTime('not-a-date')).toBe('not-a-date')
  })
})
