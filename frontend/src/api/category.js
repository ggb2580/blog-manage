import request from './request'

export function getCategories() {
  return request.get('/api/categories')
}

export function getCategory(id) {
  return request.get(`/api/categories/${id}`)
}

export function createCategory(data) {
  return request.post('/api/admin/categories', data)
}

export function updateCategory(id, data) {
  return request.put(`/api/admin/categories/${id}`, data)
}

export function deleteCategory(id) {
  return request.delete(`/api/admin/categories/${id}`)
}
