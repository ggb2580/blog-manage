import request from './request'

export function getSiteSettings() {
  return request.get('/api/admin/site-settings')
}

export function updateSiteSettings(data) {
  return request.put('/api/admin/site-settings', data)
}
