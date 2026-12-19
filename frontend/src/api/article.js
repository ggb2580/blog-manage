import request from './request'

export function getArticles(params) {
  return request.get('/api/articles', { params })
}

export function getArticle(id) {
  return request.get(`/api/articles/${id}`)
}

export function getAdminArticles(params) {
  return request.get('/api/admin/articles', { params })
}

export function getAdminArticle(id) {
  return request.get(`/api/admin/articles/${id}`)
}

export function createArticle(data) {
  return request.post('/api/admin/articles', data)
}

export function updateArticle(id, data) {
  return request.put(`/api/admin/articles/${id}`, data)
}

export function deleteArticle(id) {
  return request.delete(`/api/admin/articles/${id}`)
}

export function getRelatedArticles(id) {
  return request.get(`/api/articles/${id}/related`)
}
