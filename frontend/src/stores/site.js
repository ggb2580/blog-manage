import { defineStore } from 'pinia'
import request from '../api/request'

const DEFAULT_HOME_BIO = '在这漫长而美好的一生里，如果你真找到了想做的事，那么无论何时决定开始，都不算晚。'

const DEFAULT_ANNOUNCEMENTS = [
  '站点已完成全新升级 ✨',
  '评论系统已开放，欢迎留言互动',
  'RSS 订阅已支持 → /api/rss'
]

const DEFAULT_LINKS = [
  { label: '▶ 分类浏览 · 发现更多文章', url: '/categories' },
  { label: '▶ 标签云 · 热门话题', url: '/tags' },
  { label: '▶ 关于我 · 个人介绍', url: '/about' }
]

// 未配置播放列表时的兜底歌曲（与 schema.sql 初始数据保持一致）
const DEFAULT_PLAYLIST = [
  { title: 'Free Song 1', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music1/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3' },
  { title: 'Free Song 2', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music2/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3' },
  { title: 'Free Song 3', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music3/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3' },
  { title: 'Free Song 4', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music4/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3' },
  { title: 'Free Song 5', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music5/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3' }
]

function parseJsonArray(raw, fallback) {
  if (raw === undefined || raw === null || raw === '') return fallback
  try {
    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(parsed) ? parsed : fallback
  } catch {
    return fallback
  }
}

function cloneList(list) {
  return list.map(item => (typeof item === 'object' && item !== null ? { ...item } : item))
}

export const useSiteStore = defineStore('site', {
  state: () => ({
    siteTitle: '个人博客',
    siteDescription: '分享技术与生活',
    bgType: 'gradient',
    bgColors: ['#667eea', '#764ba2'],
    bgImage: '',
    aboutContent: '',
    aboutSocial: '',
    // 首页展示配置
    siteAvatar: '',
    homeBio: DEFAULT_HOME_BIO,
    siteStartDate: '2025-01-01',
    homeAnnouncements: [...DEFAULT_ANNOUNCEMENTS],
    homeLinks: cloneList(DEFAULT_LINKS),
    // 音乐播放器配置
    musicEnabled: true,
    musicPlaylist: cloneList(DEFAULT_PLAYLIST),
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

          if (d.site_avatar !== undefined) this.siteAvatar = d.site_avatar || ''
          // 后台清空简介即隐藏该区块；仅有旧版后端（无此字段）时保留默认文案
          if (d.home_bio !== undefined) this.homeBio = d.home_bio || ''
          if (d.site_start_date) this.siteStartDate = d.site_start_date
          this.homeAnnouncements = parseJsonArray(d.home_announcements, DEFAULT_ANNOUNCEMENTS)
          this.homeLinks = parseJsonArray(d.home_links, DEFAULT_LINKS)
          if (d.music_enabled !== undefined && d.music_enabled !== '') {
            this.musicEnabled = d.music_enabled === 'true'
          }
          this.musicPlaylist = parseJsonArray(d.music_playlist, DEFAULT_PLAYLIST)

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
