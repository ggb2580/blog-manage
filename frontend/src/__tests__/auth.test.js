import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '../stores/auth'
import { describe, it, expect, beforeEach, vi } from 'vitest'

vi.mock('../api/request', () => ({
  default: {
    post: vi.fn()
  }
}))

describe('auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('initializes with empty token and null user', () => {
    const store = useAuthStore()
    expect(store.token).toBe('')
    expect(store.user).toBeNull()
    expect(store.isLoggedIn).toBe(false)
  })

  it('restores token from localStorage', () => {
    localStorage.setItem('token', 'test-token')
    localStorage.setItem('user', JSON.stringify({ id: 1, username: 'admin' }))

    const store = useAuthStore()
    expect(store.token).toBe('test-token')
    expect(store.user).toEqual({ id: 1, username: 'admin' })
    expect(store.isLoggedIn).toBe(true)
  })

  it('clears auth state on logout', () => {
    localStorage.setItem('token', 'test-token')
    localStorage.setItem('user', JSON.stringify({ id: 1 }))

    const store = useAuthStore()
    store.logout()

    expect(store.token).toBe('')
    expect(store.user).toBeNull()
    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('user')).toBeNull()
  })
})
