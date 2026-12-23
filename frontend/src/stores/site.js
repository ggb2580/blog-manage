import { defineStore } from 'pinia'
import request from '../api/request'
import { DEFAULT_GREETINGS, normalizeGreetings } from '../utils/greeting'

const CACHE_KEY = 'blog-site-settings-cache'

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

function clampSetting(value, min, max, fallback) {
  const num = Number(value)
  if (!Number.isFinite(num)) return fallback
  return Math.min(max, Math.max(min, num))
}

function readCache() {
  try {
    const raw = localStorage.getItem(CACHE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw)
    return parsed && typeof parsed === 'object' ? parsed : null
  } catch {
    return null
  }
}

function writeCache(data) {
  try {
    localStorage.setItem(CACHE_KEY, JSON.stringify(data))
  } catch { /* 隐私模式或配额不足时忽略 */ }
}

// 把接口返回（或缓存）的站点设置写入 store，fetchSettings 与初始化共用
function applySettings(target, d) {
  if (!d || typeof d !== 'object') return
  if (d.site_title) target.siteTitle = d.site_title
  if (d.site_description) target.siteDescription = d.site_description
  if (d.icp_number !== undefined) target.icpNumber = d.icp_number || ''
  if (d.sensitive_words !== undefined) target.sensitiveWords = d.sensitive_words || ''
  if (d.bg_type) target.bgType = d.bg_type
  if (d.bg_colors) {
    try { target.bgColors = JSON.parse(d.bg_colors) } catch { /* keep default */ }
  }
  if (d.bg_image) target.bgImage = d.bg_image
  // 粒子数量与彩带参数（后台可配置，空值保留默认）
  if (d.particle_count !== undefined && d.particle_count !== '') {
    target.particleCount = clampSetting(d.particle_count, 20, 120, 60)
  }
  if (d.bg_ribbons_count !== undefined && d.bg_ribbons_count !== '') {
    target.ribbonCount = clampSetting(d.bg_ribbons_count, 1, 8, 3)
  }
  if (d.bg_ribbons_speed !== undefined && d.bg_ribbons_speed !== '') {
    target.ribbonSpeed = clampSetting(d.bg_ribbons_speed, 80, 400, 200)
  }
  if (d.bg_ribbons_alpha !== undefined && d.bg_ribbons_alpha !== '') {
    target.ribbonAlpha = clampSetting(d.bg_ribbons_alpha, 0.1, 1, 0.65)
  }
  if (d.bg_ribbons_palette !== undefined && d.bg_ribbons_palette !== '') {
    target.ribbonPalette = d.bg_ribbons_palette === 'site' ? 'site' : 'rainbow'
  }
  if (d.bg_ribbons_rhythm !== undefined && d.bg_ribbons_rhythm !== '') {
    target.ribbonRhythm = clampSetting(d.bg_ribbons_rhythm, 0.2, 2, 0.5)
  }
  // 彩带显示范围：home=仅首页（默认），all=全站前台
  if (d.bg_ribbons_scope !== undefined && d.bg_ribbons_scope !== '') {
    target.ribbonScope = d.bg_ribbons_scope === 'all' ? 'all' : 'home'
  }
  if (d.about_content) target.aboutContent = d.about_content
  if (d.about_social) target.aboutSocial = d.about_social

  if (d.site_avatar !== undefined) target.siteAvatar = d.site_avatar || ''
  // 后台清空简介即隐藏该区块；仅有旧版后端（无此字段）时保留默认文案
  if (d.home_bio !== undefined) target.homeBio = d.home_bio || ''
  if (d.site_start_date) target.siteStartDate = d.site_start_date
  target.homeAnnouncements = parseJsonArray(d.home_announcements, DEFAULT_ANNOUNCEMENTS)
  target.homeLinks = parseJsonArray(d.home_links, DEFAULT_LINKS)
  if (d.music_enabled !== undefined && d.music_enabled !== '') {
    target.musicEnabled = d.music_enabled === 'true'
  }
  target.musicPlaylist = parseJsonArray(d.music_playlist, DEFAULT_PLAYLIST)
  // 时钟问候语：未配置或配置非法时保留默认时段
  if (d.clock_greetings !== undefined && d.clock_greetings !== '') {
    const greetings = normalizeGreetings(d.clock_greetings)
    if (greetings.length) target.clockGreetings = greetings
  }
}

export const useSiteStore = defineStore('site', {
  state: () => {
    const state = {
      siteTitle: '个人博客',
      siteDescription: '分享技术与生活',
      icpNumber: '',
      sensitiveWords: '',
      bgType: 'gradient',
      bgColors: ['#667eea', '#764ba2'],
      bgImage: '',
      particleCount: 60,
      // 彩带背景（参考 blog.pee.ee 的 Ribbons 效果）
      ribbonCount: 3,
      ribbonSpeed: 200,
      ribbonAlpha: 0.65,
      ribbonPalette: 'rainbow',
      ribbonRhythm: 0.5,
      // 彩带显示范围：all=全站前台（默认，其它页面也像首页那样透出彩带），home=仅首页
      ribbonScope: 'all',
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
      // 首页时钟问候语（按时段生效）
      clockGreetings: cloneList(DEFAULT_GREETINGS),
      loaded: false,
      // 背景是否可以渲染：有本地缓存时立即就绪，否则等接口返回
      bgReady: false
    }
    const cached = readCache()
    if (cached) {
      applySettings(state, cached)
      state.bgReady = true
    }
    return state
  },

  actions: {
    async fetchSettings() {
      try {
        const res = await request.get('/api/site-settings')
        if (res.code === 200 && res.data) {
          applySettings(this, res.data)
          writeCache(res.data)
          this.loaded = true
          this.bgReady = true
        }
      } catch (e) {
        console.warn('获取站点设置失败:', e)
      } finally {
        // 接口失败且无缓存时，回退到默认背景，避免背景一直空白
        this.bgReady = true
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
