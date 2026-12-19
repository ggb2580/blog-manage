import { defineStore } from 'pinia'
import request from '../api/request'

export const useSiteStore = defineStore('site', {
  state: () => ({
    siteTitle: '个人博客',
    siteDescription: '分享技术与生活',
    bgType: 'gradient',
    bgColors: ['#667eea', '#764ba2'],
    bgImage: '',
    aboutContent: '',
    aboutSocial: '',
    loaded: false
  }),

  actions: {
    async fetchSettings() {
      try {
        const res = await request.get('/api/site-settings')
        if (res.code === 200) {
          const d = res.data
          if (d.site_title) this.siteTitle = d.site_title
          if (d.site_description) this.siteDescription = d.site_description
          if (d.bg_type) this.bgType = d.bg_type
          if (d.bg_colors) {
            try { this.bgColors = JSON.parse(d.bg_colors) } catch { /* keep default */ }
          }
          if (d.bg_image) this.bgImage = d.bg_image
          if (d.about_content) this.aboutContent = d.about_content
          if (d.about_social) this.aboutSocial = d.about_social
          this.loaded = true
        }
      } catch (e) {
        console.warn('获取站点设置失败:', e)
      }
    },

    async updateSettings(settings) {
      const res = await request.put('/api/admin/site-settings', settings)
      if (res.code === 200) {
        await this.fetchSettings()
      }
      return res
    }
  }
})
