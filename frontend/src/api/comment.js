import request from './request'

export function getComments(articleId) {
  return request.get(`/api/articles/${articleId}/comments`)
}

export function createComment(articleId, data) {
  return request.post(`/api/articles/${articleId}/comments`, data)
}

export function getAdminComments(params) {
  return request.get('/api/admin/comments', { params })
}

export function approveComment(id) {
  return request.put(`/api/admin/comments/${id}/approve`)
}

export function rejectComment(id) {
  return request.put(`/api/admin/comments/${id}/reject`)
}

export function deleteComment(id) {
  return request.delete(`/api/admin/comments/${id}`)
}

export function replyComment(id, content) {
  return request.post(`/api/admin/comments/${id}/reply`, { content })
}

export function batchComments(ids, action) {
  return request.post('/api/admin/comments/batch', { ids, action })
}
