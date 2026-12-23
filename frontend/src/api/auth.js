import request from './request'

export function login(data) {
  return request.post('/api/auth/login', data)
}

export function getProfile() {
  return request.get('/api/auth/profile')
}

export function updateProfile(data) {
  return request.put('/api/auth/profile', data)
}

export function changePassword(data) {
  return request.put('/api/auth/password', data)
}
