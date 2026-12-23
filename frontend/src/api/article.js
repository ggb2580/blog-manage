import request from './request'
import { getVisitorId } from '../utils/visitor'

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

export function getArticleNeighbors(id) {
  return request.get(`/api/articles/${id}/neighbors`)
}

export function getReactions(id) {
  return request.get(`/api/articles/${id}/reactions`, {
    headers: { 'X-Visitor-Id': getVisitorId() }
  })
}

export function toggleReaction(id, type) {
  return request.post(`/api/articles/${id}/reactions/${type}`, null, {
    headers: { 'X-Visitor-Id': getVisitorId() }
  })
}
