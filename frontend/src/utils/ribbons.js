/**
 * 流动彩带背景：与 blog.pee.ee（Joe 主题 backdrop2.js / Ribbons）相同的视觉算法。
 * 用若干条由三角形片段组成的彩带从屏幕两侧持续穿过，片段按 sin(phase) 淡入淡出，
 * 色相沿彩带逐段推进，因此看起来是柔和的彩虹绸带在流动，而不是漂浮圆点。
 *
 * 实现为纯 Canvas 2D，无外部依赖；后台可配置数量、速度、透明度与配色。
 */

const random = (min, max) => min + Math.random() * (max - min)

function parseColor(input) {
  if (typeof input !== 'string') return null
  const value = input.trim()
  let match = /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(value)
  if (match) {
    const hex = match[1].length === 3
      ? match[1].split('').map(c => c + c).join('')
      : match[1]
    return [0, 2, 4].map(i => parseInt(hex.slice(i, i + 2), 16))
  }
  match = /^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)/i.exec(value)
  if (match) return [Number(match[1]), Number(match[2]), Number(match[3])]
  return null
}

function mixColor(c1, c2, t) {
  const a = c1 || [102, 126, 234]
  const b = c2 || [118, 75, 162]
  const r = Math.round(a[0] + (b[0] - a[0]) * t)
  const g = Math.round(a[1] + (b[1] - a[1]) * t)
  const bl = Math.round(a[2] + (b[2] - a[2]) * t)
  return `${r},${g},${bl}`
}

export class RibbonBackground {
  constructor(canvas, options = {}) {
    this.canvas = canvas
    this.ctx = canvas.getContext('2d')
    this.options = {
      count: 3,
      speed: 200,
      alpha: 0.65,
      palette: 'rainbow',
      // 变化节奏：作用于片段淡入淡出、依次出现与飘动速度；数值越小越慢越柔和
      rhythm: 0.5,
      colors: ['#667eea', '#764ba2'],
      ...options
    }
    this.ribbons = []
    this.raf = null
    this.scroll = 0
    this.running = false

    this.handleResize = () => this.resize()
    this.handleScroll = () => { this.scroll = window.scrollY || 0 }
    this.handleVisibility = () => {
      if (document.hidden) this.pause()
      else this.resume()
    }
    // 用箭头函数包装而非 Function.prototype.bind：bind 后的函数名是 "bound tick"，
    // 会被 Live2D 组件的 requestAnimationFrame 拦截逻辑误判为看板娘的 tick 而吞掉，
    // 导致访问过首页后其它页面的彩带停止绘制。箭头函数赋给 this.tick 后名称为 "tick"，可避开误判。
    this.tick = (...args) => this._tick(...args)

    this.resize()
  }

  configure(options) {
    const prevCount = this.options.count
    Object.assign(this.options, options)
    if (this.ctx) this.ctx.globalAlpha = this.options.alpha
    if (this.options.count < prevCount) this.ribbons.length = this.options.count
  }

  start() {
    if (this.running || !this.ctx) return
    this.running = true
    window.addEventListener('resize', this.handleResize)
    window.addEventListener('scroll', this.handleScroll, { passive: true })
    document.addEventListener('visibilitychange', this.handleVisibility)
    this.resume()
  }

  stop() {
    this.running = false
    this.pause()
    window.removeEventListener('resize', this.handleResize)
    window.removeEventListener('scroll', this.handleScroll)
    document.removeEventListener('visibilitychange', this.handleVisibility)
    this.ribbons = []
    if (this.ctx) this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height)
  }

  pause() {
    if (this.raf) cancelAnimationFrame(this.raf)
    this.raf = null
  }

  resume() {
    if (!this.running || document.hidden || this.raf) return
    this.raf = requestAnimationFrame(this.tick)
  }

  resize() {
    this.width = Math.max(0, window.innerWidth)
    this.height = Math.max(0, window.innerHeight)
    this.canvas.width = this.width
    this.canvas.height = this.height
    if (this.ctx) this.ctx.globalAlpha = this.options.alpha
    // 视口变化后旧彩带坐标可能落在屏幕外，丢弃让下一帧重新生成
    this.ribbons = []
  }

  addRibbon() {
    const dir = Math.random() > 0.5 ? 'right' : 'left'
    const startX = dir === 'right' ? -200 : this.width + 200
    const edgeX = dir === 'right' ? this.width + 200 : -200
    const centerY = this.height / 2 + random(-this.height * 0.2, this.height * 0.2)

    let prev = { x: startX, y: centerY }
    let curr = { x: startX, y: centerY }
    const sections = []
    let hue = random(0, 360)
    let delay = 0

    for (let i = 0; i < 1000; i++) {
      const stepX = random(0.8, 1.2) * this.options.speed
      const stepY = random(-0.25, 0.25) * this.height
      const next = {
        x: curr.x + (dir === 'right' ? stepX : -stepX),
        y: curr.y + stepY
      }
      if ((dir === 'right' && curr.x >= edgeX) || (dir === 'left' && curr.x <= edgeX)) break
      sections.push({
        p1: { x: prev.x, y: prev.y },
        p2: { x: curr.x, y: curr.y },
        p3: { x: next.x, y: next.y },
        color: hue,
        delay,
        dir,
        alpha: 0,
        phase: 0
      })
      prev = { x: curr.x, y: curr.y }
      curr = next
      delay += 4
      hue += 6
    }
    if (sections.length) this.ribbons.push(sections)
  }

  drawSection(section) {
    if (section.phase >= 1 && section.alpha <= 0) return true

    const rhythm = this.options.rhythm ?? 0.5
    if (section.delay <= 0) {
      section.phase += 0.02 * rhythm
      section.alpha = Math.max(0, Math.min(1, Math.sin(section.phase)))
      const drift = 0.1 * Math.sin(1 + section.phase * Math.PI / 2) * rhythm
      for (const p of [section.p1, section.p2, section.p3]) {
        p.x += section.dir === 'right' ? drift : -drift
        p.y += drift
      }
    } else {
      section.delay -= 0.5 * rhythm
    }

    const { ctx, options } = this
    ctx.save()
    if (options.parallax !== 0) ctx.translate(0, this.scroll * (options.parallax ?? -0.5))
    ctx.beginPath()
    ctx.moveTo(section.p1.x, section.p1.y)
    ctx.lineTo(section.p2.x, section.p2.y)
    ctx.lineTo(section.p3.x, section.p3.y)
    ctx.closePath()

    if (options.palette === 'site') {
      const c1 = parseColor(options.colors?.[0])
      const c2 = parseColor(options.colors?.[1])
      const t = (section.color % 360) / 360
      ctx.fillStyle = `rgba(${mixColor(c1, c2, t)},${section.alpha})`
    } else {
      ctx.fillStyle = `hsla(${section.color % 360}, 80%, 60%, ${section.alpha})`
    }
    ctx.fill()
    ctx.restore()
    return false
  }

  _tick() {
    if (!this.running) return
    this.raf = requestAnimationFrame(this.tick)
    const { ctx } = this
    ctx.clearRect(0, 0, this.width, this.height)

    for (let i = 0; i < this.ribbons.length; i++) {
      const ribbon = this.ribbons[i]
      if (!ribbon) continue
      let finished = 0
      for (const section of ribbon) {
        if (this.drawSection(section)) finished++
      }
      if (finished >= ribbon.length) this.ribbons[i] = null
    }
    this.ribbons = this.ribbons.filter(Boolean)
    while (this.ribbons.length < this.options.count) this.addRibbon()
  }
}
