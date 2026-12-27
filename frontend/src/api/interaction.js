import request from './request'

export function getGuestbook() {
  return request.get('/api/guestbook')
}

export function postGuestbook(data) {
  return request.post('/api/guestbook', data)
}

export function getFriendLinks() {
  return request.get('/api/friend-links')
}

export function applyFriendLink(data) {
  return request.post('/api/friend-links', data)
}

export function getAdminGuestbook(params) {
  return request.get('/api/admin/guestbook', { params })
}

export function updateGuestbookStatus(id, status) {
  return request.put(`/api/admin/guestbook/${id}/status`, null, { params: { status } })
}

export function deleteGuestbook(id) {
  return request.delete(`/api/admin/guestbook/${id}`)
}

export function replyGuestbook(id, content) {
  return request.put(`/api/admin/guestbook/${id}/reply`, { content })
}

export function getAdminFriendLinks(params) {
  return request.get('/api/admin/friend-links', { params })
}

export function createFriendLink(data) {
  return request.post('/api/admin/friend-links', data)
}

export function updateFriendLinkStatus(id, status) {
  return request.put(`/api/admin/friend-links/${id}/status`, null, { params: { status } })
}

export function deleteFriendLink(id) {
  return request.delete(`/api/admin/friend-links/${id}`)
}

export function updateFriendLink(id, data) {
  return request.put(`/api/admin/friend-links/${id}`, data)
}

export function batchGuestbook(ids, action) {
  return request.post('/api/admin/guestbook/batch', { ids, action })
}

export function batchFriendLinks(ids, action) {
  return request.post('/api/admin/friend-links/batch', { ids, action })
}
