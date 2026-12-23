#!/usr/bin/env node
/**
 * 静态预渲染：把公开页面（含文章正文与 meta）渲染成静态 HTML，供百度等不执行 JS 的爬虫抓取。
 *
 * 用法（先启动前端与后端，或对着线上同域地址执行）：
 *   node scripts/prerender.mjs --base=http://localhost:5173 --out=frontend/dist/prerender
 *
 * 生成的目录结构与前端路由一一对应，例如：
 *   dist/prerender/posts/redis-lua-rate-limit-spring-boot/index.html
 * Nginx 在识别到爬虫 UA 时优先返回对应文件，普通浏览器仍走 SPA。
 */
import fs from 'node:fs/promises'
import path from 'node:path'
import { spawn } from 'node:child_process'
import { existsSync } from 'node:fs'

const arg = (name, fallback) => {
  const found = process.argv.find(a => a.startsWith(`--${name}=`))
  return found ? found.slice(name.length + 3) : fallback
}
const base = arg('base', 'http://localhost:5173').replace(/\/$/, '')
const outDir = path.resolve(arg('out', 'frontend/dist/prerender'))
const chromePath = arg('chrome', [
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  '/usr/bin/google-chrome'
].find(p => existsSync(p)) || 'chrome')
const debugPort = 9223

async function collectPaths() {
  const paths = ['/', '/blog', '/categories', '/tags', '/archives', '/about', '/guestbook', '/links']
  try {
    const [articles, categories, tags] = await Promise.all([
      fetch(`${base}/api/articles?page=1&size=999`).then(r => r.json()),
      fetch(`${base}/api/categories`).then(r => r.json()),
      fetch(`${base}/api/tags`).then(r => r.json())
    ])
    for (const a of articles.data?.records || []) {
      paths.push(a.slug ? `/posts/${a.slug}` : `/articles/${a.id}`)
    }
    for (const c of categories.data || []) paths.push(`/categories/${c.slug}`)
    for (const t of tags.data || []) paths.push(`/tags/${t.slug}`)
  } catch (e) {
    console.warn('拉取动态路径失败，仅预渲染静态页面:', e.message)
  }
  return [...new Set(paths)]
}

function launchChrome() {
  return spawn(chromePath, [
    '--headless=new', '--disable-gpu', '--no-first-run', '--no-default-browser-check',
    `--remote-debugging-port=${debugPort}`,
    '--user-data-dir=' + path.join(process.env.TEMP || '/tmp', 'blog-prerender-chrome'),
    '--window-size=1440,900', 'about:blank'
  ], { stdio: 'ignore' })
}

async function waitForCdp() {
  for (let i = 0; i < 40; i++) {
    try {
      const res = await fetch(`http://127.0.0.1:${debugPort}/json/list`)
      const list = await res.json()
      const page = list.find(t => t.type === 'page')
      if (page) return page.webSocketDebuggerUrl
    } catch (_) { /* chrome 尚未就绪 */ }
    await new Promise(r => setTimeout(r, 250))
  }
  throw new Error('无法连接无头浏览器调试端口')
}

async function main() {
  const paths = await collectPaths()
  console.log(`准备预渲染 ${paths.length} 个页面，目标 ${base}`)
  const chrome = launchChrome()
  let ws
  try {
    const wsUrl = await waitForCdp()
    ws = new WebSocket(wsUrl)
    await new Promise((resolve, reject) => {
      ws.addEventListener('open', resolve, { once: true })
      ws.addEventListener('error', reject, { once: true })
    })

    let seq = 0
    const pending = new Map()
    ws.addEventListener('message', e => {
      const m = JSON.parse(e.data)
      if (m.id && pending.has(m.id)) {
        const { resolve, reject } = pending.get(m.id)
        pending.delete(m.id)
        m.error ? reject(new Error(m.error.message)) : resolve(m.result)
      }
    })
    const send = (method, params = {}) => new Promise((resolve, reject) => {
      const id = ++seq
      pending.set(id, { resolve, reject })
      ws.send(JSON.stringify({ id, method, params }))
    })
    await send('Page.enable')
    await send('Runtime.enable')

    let done = 0
    for (const p of paths) {
      await send('Page.navigate', { url: base + p })
      // 等待 Vue 挂载与异步接口渲染完成
      await new Promise(r => setTimeout(r, 1200))
      const evalRes = await send('Runtime.evaluate', {
        expression: 'document.documentElement.outerHTML',
        returnByValue: true
      })
      const html = evalRes.result?.value
      if (!html) {
        console.warn('跳过空页面:', p)
        continue
      }
      const target = path.join(outDir, p === '/' ? 'index.html' : path.join(p.slice(1), 'index.html'))
      await fs.mkdir(path.dirname(target), { recursive: true })
      await fs.writeFile(target, html, 'utf8')
      done++
      console.log(`[${done}/${paths.length}] ${p} -> ${path.relative(process.cwd(), target)}`)
    }
    await fs.writeFile(path.join(outDir, 'manifest.json'), JSON.stringify(paths, null, 2), 'utf8')
    console.log(`完成：${done} 个页面已输出到 ${outDir}`)
  } finally {
    ws?.close()
    chrome.kill()
  }
}

main().catch(e => {
  console.error('预渲染失败:', e.message)
  process.exit(1)
})
