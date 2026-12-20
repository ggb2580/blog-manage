import { describe, it, expect } from 'vitest'
import {
  DEFAULT_GREETINGS,
  formatMinutes,
  normalizeGreetings,
  parseTimeToMinutes,
  resolveGreeting
} from '../utils/greeting'

describe('clock greeting schedule', () => {
  it('parses and formats HH:mm', () => {
    expect(parseTimeToMinutes('00:00')).toBe(0)
    expect(parseTimeToMinutes('21:30')).toBe(1290)
    expect(parseTimeToMinutes('24:00')).toBeNull()
    expect(parseTimeToMinutes('abc')).toBeNull()
    expect(formatMinutes(1290)).toBe('21:30')
    expect(formatMinutes(1440)).toBe('00:00')
  })

  it('keeps default behaviour: night greeting from 21:00 to 06:00', () => {
    const at = (h, m = 0) => resolveGreeting(DEFAULT_GREETINGS, h * 60 + m)
    expect(at(23, 30)).toBe('🌙 夜深了，早点休息')
    expect(at(0, 0)).toBe('🌙 夜深了，早点休息')
    expect(at(5, 59)).toBe('🌙 夜深了，早点休息')
    expect(at(6, 0)).toBe('🌅 早上好，新的一天开始了')
    expect(at(9, 0)).toBe('☀️ 上午好，保持好心情')
    expect(at(12, 15)).toBe('🌤️ 中午好，记得吃午饭')
    expect(at(15, 0)).toBe('🌇 下午好，加油工作')
    expect(at(20, 59)).toBe('🌆 傍晚好，放松一下')
    expect(at(21, 0)).toBe('🌙 夜深了，早点休息')
  })

  it('follows custom schedule from settings json and wraps past midnight', () => {
    const raw = JSON.stringify([
      { time: '07:30', text: '早安' },
      { time: '22:30', text: '晚安' }
    ])
    expect(resolveGreeting(raw, 7 * 60)).toBe('晚安') // 早于第一段 -> 沿用最后一段
    expect(resolveGreeting(raw, 7 * 60 + 30)).toBe('早安')
    expect(resolveGreeting(raw, 22 * 60 + 29)).toBe('早安')
    expect(resolveGreeting(raw, 22 * 60 + 30)).toBe('晚安')
  })

  it('normalizes: sorts, trims, drops invalid, dedupes same start time', () => {
    const list = normalizeGreetings([
      { time: '21:00', text: ' 晚安 ' },
      { time: 'bad', text: 'x' },
      { time: '6:00', text: '早安' },
      { time: '06:00', text: '' },
      { time: '21:00', text: '夜深了' },
      null
    ])
    expect(list).toEqual([
      { time: '06:00', text: '早安' },
      { time: '21:00', text: '夜深了' }
    ])
    expect(normalizeGreetings('not json')).toEqual([])
    expect(normalizeGreetings('[]')).toEqual([])
    expect(resolveGreeting([], 100)).toBe('')
  })
})
