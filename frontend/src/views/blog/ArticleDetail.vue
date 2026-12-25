<template>
  <div class="detail-container" :class="{ 'with-toc': showToc }">
      <!-- 阅读进度条 -->
      <div v-if="article" class="read-progress" :style="{ width: readProgress + '%' }" aria-hidden="true"></div>

      <div v-if="loading" class="loading">加载中...</div>
      <template v-else-if="article">
        <div class="detail-layout">
          <div class="detail-main">
            <!-- 面包屑导航（对齐参考站 joe_bread） -->
            <nav class="article-breadcrumb" aria-label="面包屑导航">
              <router-link to="/" class="crumb-home">
                <el-icon><HomeFilled /></el-icon>
              </router-link>
              <span class="crumb-sep">/</span>
              <router-link v-if="article.categoryName" to="/categories" class="crumb-link">{{ article.categoryName }}</router-link>
              <span v-else class="crumb-plain">博客</span>
              <span class="crumb-sep">/</span>
              <span class="crumb-current">正文</span>
            </nav>

            <article class="article-detail glass">
              <!-- 分类标签（对齐参考站 joe_detail__category，蓝色胶囊） -->
              <div v-if="article.categoryName" class="article-category">
                <router-link to="/categories" class="article-category-tag">{{ article.categoryName }}</router-link>
              </div>
              <h1 class="article-title">{{ article.title }}</h1>
              <div class="article-meta">
                <span><el-icon style="vertical-align: middle; margin-right: 4px;"><Calendar /></el-icon>{{ article.createdAt?.substring(0, 10) }}</span>
                <span v-if="article.categoryName" class="category-tag">{{ article.categoryName }}</span>
                <span><el-icon style="vertical-align: middle; margin-right: 4px;"><View /></el-icon>{{ article.viewCount }} 阅读</span>
                <span>{{ readingTime }} 分钟阅读</span>
                <span v-if="wordCount">共 {{ wordCount }} 字</span>
              </div>
              <div v-if="renderedContent" class="article-content" v-html="renderedContent" @click="handleContentClick"></div>
              <div v-else class="article-empty">
                <el-icon :size="40"><Document /></el-icon>
                <p>这篇文章暂时没有正文内容</p>
                <span>作者可能还在整理中，先看看其他文章吧</span>
              </div>
              <div v-if="renderedContent" class="article-copyright">
                <div class="copyright-title">版权声明</div>
                <p>本文由 <b>{{ siteStore.siteTitle || '个人博客' }}</b> 原创，转载请注明出处：</p>
                <p class="copyright-link">{{ canonicalUrl }}</p>
              </div>
              <div v-if="reactions" class="article-reactions">
                <button type="button" class="reaction-btn" :class="{ active: reactions.liked }" @click="onReaction('like')">
                  <el-icon><Pointer /></el-icon>
                  <span>点赞 {{ reactions.likes }}</span>
                </button>
                <button type="button" class="reaction-btn" :class="{ active: reactions.favorited }" @click="onReaction('favorite')">
                  <el-icon><StarFilled v-if="reactions.favorited" /><Star v-else /></el-icon>
                  <span>{{ reactions.favorited ? '已收藏' : '收藏' }} {{ reactions.favorites }}</span>
                </button>
                <el-dropdown trigger="click" @command="onShare">
                  <button type="button" class="reaction-btn">
                    <el-icon><Share /></el-icon>
                    <span>分享</span>
                  </button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="copy">复制链接</el-dropdown-item>
                      <el-dropdown-item command="weibo">分享到微博</el-dropdown-item>
                      <el-dropdown-item command="qq">分享到 QQ</el-dropdown-item>
                      <el-dropdown-item command="x">分享到 X</el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </article>

            <!-- 上一篇 / 下一篇 -->
            <nav v-if="neighbors.previous || neighbors.next" class="article-neighbors" aria-label="文章导航">
              <router-link v-if="neighbors.previous" :to="articlePath(neighbors.previous)" class="neighbor-item prev">
                <span class="neighbor-label">上一篇</span>
                <span class="neighbor-title">{{ neighbors.previous.title }}</span>
              </router-link>
              <span v-else class="neighbor-placeholder"></span>
              <router-link v-if="neighbors.next" :to="articlePath(neighbors.next)" class="neighbor-item next">
                <span class="neighbor-label">下一篇</span>
                <span class="neighbor-title">{{ neighbors.next.title }}</span>
              </router-link>
              <span v-else class="neighbor-placeholder"></span>
            </nav>

            <!-- 相关文章 -->
            <section v-if="relatedArticles.length > 0" class="related-section">
              <h3 class="related-title">相关文章</h3>
              <div class="related-list">
                <router-link
                  v-for="item in relatedArticles"
                  :key="item.id"
                  :to="articlePath(item)"
                  class="related-card glass"
                >
                  <div v-if="item.coverImage" class="related-img">
                    <img :src="item.coverImage" :alt="item.title" loading="lazy" />
                  </div>
                  <div class="related-body">
                    <h4 class="related-name">{{ item.title }}</h4>
                    <span class="related-date">{{ item.createdAt?.substring(0, 10) }}</span>
                  </div>
                </router-link>
              </div>
            </section>

            <CommentSection :article-id="article.id" />
          </div>

          <!-- 右侧目录侧栏：与参考站一致，文档流内 sticky -->
          <ArticleToc v-if="showToc" class="detail-side" :headings="headings" />
        </div>
      </template>
      <el-empty v-else description="文章不存在" />

      <!-- 正文图片灯箱 -->
      <div v-if="lightboxSrc" class="image-lightbox" role="dialog" aria-label="图片预览" @click="lightboxSrc = ''">
        <img :src="lightboxSrc" alt="预览图片" @click.stop />
        <span class="lightbox-hint">点击空白处或按 Esc 关闭</span>
      </div>
    </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { getArticleCached, getRelatedCached, peekArticle, peekRelated } from '../../api/content'
import { getArticleNeighbors, getReactions, toggleReaction } from '../../api/article'
import { articlePath } from '../../utils/articlePath'
import { marked } from 'marked'
import { markedHighlight } from 'marked-highlight'
// 按需引入 highlight.js 语言包，避免把全部语言（约 900KB）打进文章页
import hljs from 'highlight.js/lib/core'
import javascript from 'highlight.js/lib/languages/javascript'
import typescript from 'highlight.js/lib/languages/typescript'
import java from 'highlight.js/lib/languages/java'
import kotlin from 'highlight.js/lib/languages/kotlin'
import xml from 'highlight.js/lib/languages/xml'
import css from 'highlight.js/lib/languages/css'
import json from 'highlight.js/lib/languages/json'
import bash from 'highlight.js/lib/languages/bash'
import sql from 'highlight.js/lib/languages/sql'
import python from 'highlight.js/lib/languages/python'
import yaml from 'highlight.js/lib/languages/yaml'
import markdown from 'highlight.js/lib/languages/markdown'
import go from 'highlight.js/lib/languages/go'
import csharp from 'highlight.js/lib/languages/csharp'
import php from 'highlight.js/lib/languages/php'
import cpp from 'highlight.js/lib/languages/cpp'
import diff from 'highlight.js/lib/languages/diff'
import plaintext from 'highlight.js/lib/languages/plaintext'
import 'highlight.js/styles/github.css'

hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('typescript', typescript)
hljs.registerLanguage('java', java)
hljs.registerLanguage('kotlin', kotlin)
hljs.registerLanguage('xml', xml)
hljs.registerLanguage('css', css)
hljs.registerLanguage('json', json)
hljs.registerLanguage('bash', bash)
hljs.registerLanguage('sql', sql)
hljs.registerLanguage('python', python)
hljs.registerLanguage('yaml', yaml)
hljs.registerLanguage('markdown', markdown)
hljs.registerLanguage('go', go)
hljs.registerLanguage('csharp', csharp)
hljs.registerLanguage('php', php)
hljs.registerLanguage('cpp', cpp)
hljs.registerLanguage('diff', diff)
hljs.registerLanguage('plaintext', plaintext)
import ArticleToc from '../../components/blog/ArticleToc.vue'
import CommentSection from '../../components/blog/CommentSection.vue'
import { Calendar, View, Document, HomeFilled, Pointer, Star, StarFilled, Share } from '@element-plus/icons-vue'
import { estimateReadingTime, stripMarkdown } from '../../utils/readingTime'
import { updateSeoMeta, setJsonLd } from '../../utils/seo'
import { useSiteStore } from '../../stores/site'

const route = useRoute()
const siteStore = useSiteStore()
// 路由守卫已预取文章数据，命中缓存时首帧直接渲染完整正文，不闪“加载中”
const initialArticle = peekArticle(route.params.slug || route.params.id)
const article = ref(initialArticle || null)
const loading = ref(!initialArticle)

// 给标题自动生成 id
function slugify(text) {
  return text
    .toLowerCase()
    .replace(/[\s]+/g, '-')
    .replace(/[^\w一-龥-]/g, '')
    .replace(/--+/g, '-')
    .replace(/^-+|-+$/g, '')
}

const renderer = new marked.Renderer()
renderer.heading = function ({ text, depth }) {
  const id = slugify(text)
  return `<h${depth} id="${id}">${text}</h${depth}>`
}

marked.use({ renderer })
marked.use(markedHighlight({
  langPrefix: 'hljs language-',
  highlight(code, lang) {
    if (lang && hljs.getLanguage(lang)) {
      return hljs.highlight(code, { language: lang }).value
    }
    return hljs.highlightAuto(code).value
  }
}))

const readingTime = computed(() => {
  if (!article.value?.contentMd) return 1
  const text = stripMarkdown(article.value.contentMd)
  return estimateReadingTime(text)
})

const wordCount = computed(() => {
  if (!article.value?.contentMd) return 0
  return stripMarkdown(article.value.contentMd).replace(/\s/g, '').length
})

const canonicalUrl = computed(() =>
  article.value ? `${window.location.origin}${articlePath(article.value)}` : ''
)

const renderedContent = computed(() => {
  if (!article.value?.contentMd) return ''
  // 给代码块注入一键复制按钮（高亮后的代码文本直接从 code 元素读取，避免二次转义）
  return marked(article.value.contentMd, { breaks: true })
    .replace(/<pre>/g, '<div class="code-block"><button class="copy-code-btn" type="button">复制</button><pre>')
    .replace(/<\/pre>/g, '</pre></div>')
})

const readProgress = ref(0)
const lightboxSrc = ref('')

function updateReadProgress() {
  const max = document.documentElement.scrollHeight - window.innerHeight
  readProgress.value = max > 0 ? Math.min(100, Math.max(0, Math.round((window.scrollY / max) * 100))) : 0
}

async function handleContentClick(e) {
  const el = e.target instanceof Element ? e.target : null
  if (!el) return
  const copyBtn = el.closest('.copy-code-btn')
  if (copyBtn) {
    const code = copyBtn.closest('.code-block')?.querySelector('code')?.textContent || ''
    try {
      await navigator.clipboard.writeText(code)
      copyBtn.textContent = '已复制'
      setTimeout(() => { copyBtn.textContent = '复制' }, 1800)
    } catch {
      ElMessage.error('复制失败，请手动选中复制')
    }
    return
  }
  const img = el.closest('.article-content img')
  if (img) lightboxSrc.value = img.src
}

function handleKeydown(e) {
  if (e.key === 'Escape') lightboxSrc.value = ''
}

// 从 markdown 中提取标题用于目录
const headings = computed(() => {
  if (!article.value?.contentMd) return []
  const lines = article.value.contentMd.split('\n')
  const result = []
  for (const line of lines) {
    const match = line.match(/^(#{1,3})\s+(.+)$/)
    if (match) {
      const level = match[0].trim().split(' ')[0].length
      const text = match[2].trim()
      result.push({ level, text, id: slugify(text) })
    }
  }
  return result
})

// 目录侧栏：视口足够宽且有标题时显示；用 ref 响应式跟随窗口缩放
const tocAllowed = ref(typeof window !== 'undefined' && window.innerWidth > 1200)
const showToc = computed(() => headings.value.length > 0 && tocAllowed.value)
function handleResize() {
  tocAllowed.value = window.innerWidth > 1200
}

const relatedArticles = ref(peekRelated(route.params.id) || [])
const reactions = ref(null)
const neighbors = ref({ previous: null, next: null })

async function loadExtras(id) {
  const [reactionRes, neighborRes] = await Promise.allSettled([
    getReactions(id),
    getArticleNeighbors(id)
  ])
  reactions.value = reactionRes.status === 'fulfilled' && reactionRes.value.code === 200
    ? reactionRes.value.data : null
  neighbors.value = neighborRes.status === 'fulfilled' && neighborRes.value.code === 200
    ? (neighborRes.value.data || { previous: null, next: null })
    : { previous: null, next: null }
}

async function onReaction(type) {
  if (!article.value || !reactions.value) return
  try {
    const res = await toggleReaction(article.value.id, type)
    if (res.code === 200) reactions.value = res.data
  } catch {
    ElMessage.error('操作失败，请稍后再试')
  }
}

async function copyText(text) {
  if (navigator.clipboard?.writeText) {
    try {
      await navigator.clipboard.writeText(text)
      return true
    } catch { /* 回退到 execCommand */ }
  }
  const input = document.createElement('textarea')
  input.value = text
  input.style.position = 'fixed'
  input.style.opacity = '0'
  document.body.appendChild(input)
  input.select()
  const ok = document.execCommand('copy')
  input.remove()
  return ok
}

async function onShare(command) {
  if (!article.value) return
  const url = window.location.origin + articlePath(article.value)
  const title = article.value.title
  if (command === 'copy') {
    ElMessage.success(await copyText(url) ? '文章链接已复制' : '复制失败，请手动复制地址栏链接')
    return
  }
  const targets = {
    weibo: `https://service.weibo.com/share/share.php?url=${encodeURIComponent(url)}&title=${encodeURIComponent(title)}`,
    qq: `https://connect.qq.com/widget/shareqq/index.html?url=${encodeURIComponent(url)}&title=${encodeURIComponent(title)}`,
    x: `https://twitter.com/intent/tweet?url=${encodeURIComponent(url)}&text=${encodeURIComponent(title)}`
  }
  if (targets[command]) window.open(targets[command], '_blank', 'noopener,noreferrer')
}

function applyArticleSeo() {
  const a = article.value
  if (!a) return
  const description = a.summary || stripMarkdown(a.contentMd || '').replace(/\s+/g, ' ').slice(0, 150)
  const canonical = window.location.origin + articlePath(a)
  updateSeoMeta({
    title: `${a.title} - ${siteStore.siteTitle || '个人博客'}`,
    description,
    image: a.coverImage || '',
    url: canonical,
    type: 'article'
  })
  setJsonLd({
    '@context': 'https://schema.org',
    '@type': 'BlogPosting',
    headline: a.title,
    description,
    datePublished: a.createdAt,
    dateModified: a.updatedAt || a.createdAt,
    mainEntityOfPage: { '@type': 'WebPage', '@id': canonical },
    author: { '@type': 'Person', name: siteStore.siteTitle || '个人博客' },
    publisher: { '@type': 'Organization', name: siteStore.siteTitle || '个人博客' },
    ...(a.coverImage ? { image: [a.coverImage] } : {})
  })
}

async function loadArticle() {
  const key = route.params.slug || route.params.id
  // 已有内容时（如从相关文章跳转）保留旧正文，等新数据就绪后再替换，避免闪空
  if (!peekArticle(key)) loading.value = true
  try {
    const res = await getArticleCached(key)
    if (res.code === 200) {
      article.value = res.data
      applyArticleSeo()
      const numericId = res.data.id
      // 加载相关文章、点赞收藏与上下篇
      const [relatedRes] = await Promise.all([
        getRelatedCached(numericId),
        loadExtras(numericId)
      ])
      if (relatedRes.code === 200) {
        relatedArticles.value = relatedRes.data || []
      }
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  applyArticleSeo()
  loadArticle()
  updateReadProgress()
  window.addEventListener('resize', handleResize)
  window.addEventListener('scroll', updateReadProgress, { passive: true })
  window.addEventListener('keydown', handleKeydown)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  window.removeEventListener('scroll', updateReadProgress)
  window.removeEventListener('keydown', handleKeydown)
})

watch(() => route.params.slug || route.params.id, (newKey) => {
  if (newKey) loadArticle()
})
</script>

<style scoped>
.detail-container {
  /* 对齐参考站：容器 1320，左右padding由 .page-wrap--article 统一给 15px，此处不再额外内缩 */
  width: 100%;
  margin: 0 auto;
  padding: 0;
  padding-top: 24px;
  box-sizing: border-box;
}

/* 文章主栏 + 右侧目录侧栏（参考站同款：间距 15px，侧栏 250px） */
.detail-layout {
  display: flex;
  align-items: flex-start;
  gap: 15px;
}
.detail-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--spacing-2xl);
}
.detail-side {
  flex: 0 0 250px;
  width: 250px;
  position: sticky;
  top: 92px;
}

/* 面包屑导航（对齐参考站 joe_bread） */
.article-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.8rem;
  color: var(--color-text-tertiary);
  margin-bottom: 14px;
}
.article-breadcrumb .crumb-home {
  display: inline-flex;
  align-items: center;
  color: var(--color-text-tertiary);
  transition: color 0.2s;
}
.article-breadcrumb .crumb-home:hover { color: var(--color-primary); }
.article-breadcrumb .crumb-sep { opacity: 0.5; }
.article-breadcrumb .crumb-link {
  color: var(--color-text-tertiary);
  transition: color 0.2s;
}
.article-breadcrumb .crumb-link:hover { color: var(--color-primary); }
.article-breadcrumb .crumb-current { color: var(--color-text-secondary); }

.article-detail {
  border-radius: var(--radius-lg);
  padding: 30px 34px;
}

/* 分类标签（对齐参考站 joe_detail__category 蓝色胶囊） */
.article-category {
  display: flex;
  align-items: center;
  margin-bottom: 14px;
}
.article-category-tag {
  display: inline-block;
  color: #fff;
  background: #0396ff;
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 4px;
  white-space: nowrap;
  transition: opacity 0.25s, transform 0.25s;
}
.article-category-tag:hover {
  opacity: 0.88;
  transform: translateY(-2px);
}

.article-title {
  font-size: var(--font-size-4xl);
  font-weight: 700;
  letter-spacing: -0.025em;
  line-height: 1.15;
  margin-bottom: var(--spacing-lg);
  color: var(--color-text-primary);
}

.article-meta {
  color: var(--color-text-tertiary);
  font-size: var(--font-size-sm);
  display: flex;
  gap: var(--spacing-md);
  align-items: center;
  margin-bottom: var(--spacing-2xl);
  padding-bottom: 0;
  border-bottom: none;
}

.category-tag {
  background: rgba(0, 113, 227, 0.1);
  color: var(--color-primary);
  padding: 2px 10px;
  border-radius: var(--radius-full);
  font-size: var(--font-size-xs);
  font-weight: 500;
}

/* Article content — reading optimized */
.article-content {
  font-size: 1.125rem;
  line-height: 1.8;
  color: var(--color-text-primary);
}

.article-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--spacing-2xl) var(--spacing-lg);
  color: var(--color-text-tertiary);
  text-align: center;
}
.article-empty p {
  margin: var(--spacing-md) 0 4px;
  font-size: var(--font-size-base);
  color: var(--color-text-secondary);
}
.article-empty span { font-size: var(--font-size-sm); }

.article-content :deep(h1) {
  font-size: 2rem;
  margin-top: 2em;
  margin-bottom: 0.5em;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.article-content :deep(h2) {
  font-size: 1.625rem;
  margin-top: 1.8em;
  margin-bottom: 0.4em;
  font-weight: 650;
  letter-spacing: -0.015em;
}

.article-content :deep(h3) {
  font-size: 1.375rem;
  margin-top: 1.5em;
  margin-bottom: 0.3em;
  font-weight: 600;
}

.article-content :deep(p) {
  margin-bottom: 1.25em;
}

.article-content :deep(code) {
  background: rgba(0, 0, 0, 0.05);
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 0.875em;
  font-family: var(--font-mono);
}

.article-content :deep(pre) {
  background: var(--color-bg-elevated);
  border-radius: var(--radius-md);
  padding: var(--spacing-lg);
  font-size: 0.9375rem;
  line-height: 1.6;
  overflow-x: auto;
  margin-bottom: 1.25em;
}

.article-content :deep(pre code) {
  background: none;
  padding: 0;
}

.article-content :deep(img) {
  max-width: 100%;
  border-radius: var(--radius-md);
  margin: 2rem 0;
  box-shadow: var(--shadow-md);
}

.article-content :deep(blockquote) {
  border-left: 3px solid var(--color-primary);
  padding: 0.5rem 0 0.5rem 1.25rem;
  margin: 1.5rem 0;
  color: var(--color-text-secondary);
  font-size: 1.0625rem;
  line-height: 1.7;
  background: var(--color-bg-elevated);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
}

.article-content :deep(a) {
  color: var(--color-primary);
}

.article-content :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 1.5rem 0;
}

.article-content :deep(th),
.article-content :deep(td) {
  border: none;
  border-bottom: 1px solid var(--color-border-light);
  padding: 0.625rem 0.75rem;
  text-align: left;
}

.article-content :deep(th) {
  background: var(--color-bg-elevated);
  font-weight: 600;
}

/* Dark mode overrides */
[data-theme='dark'] .article-content :deep(code) {
  background: rgba(255, 255, 255, 0.08);
  color: #f5f5f7;
}

[data-theme='dark'] .article-content :deep(pre) {
  background: rgba(255, 255, 255, 0.06);
}

.loading {
  text-align: center;
  padding: var(--spacing-2xl);
  color: var(--color-text-tertiary);
}

/* 相关文章 */
.related-section {
  margin-top: var(--spacing-2xl);
}
.related-title {
  font-size: var(--font-size-lg);
  font-weight: 600;
  margin-bottom: var(--spacing-lg);
  color: var(--color-text-primary);
}
.related-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: var(--spacing-md);
}
.related-card {
  display: flex;
  flex-direction: column;
  border-radius: var(--radius-md);
  overflow: hidden;
  text-decoration: none;
  transition: transform 0.22s, border-color 0.3s, box-shadow 0.3s;
}
.related-card:hover {
  transform: translateY(-2px);
  text-decoration: none;
}
.related-img {
  width: 100%;
  height: 120px;
  overflow: hidden;
  background: var(--color-bg-elevated);
}
.related-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s;
}
.related-card:hover .related-img img {
  transform: scale(1.05);
}
.related-body {
  padding: var(--spacing-sm) var(--spacing-md);
}
.related-name {
  font-size: var(--font-size-sm);
  font-weight: 500;
  color: var(--color-text-primary);
  line-height: 1.4;
  margin-bottom: 4px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.related-date {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}

/* 阅读进度条 */
.read-progress {
  position: fixed;
  top: 0;
  left: 0;
  height: 3px;
  z-index: 200;
  background: linear-gradient(90deg, #4f8dff, #7c5cff);
  border-radius: 0 3px 3px 0;
  pointer-events: none;
  transition: width 0.08s linear;
}

/* 代码块一键复制 */
.article-content :deep(.code-block) { position: relative; }
.article-content :deep(.copy-code-btn) {
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 3px 10px;
  border: 1px solid rgba(128, 128, 128, 0.28);
  border-radius: 7px;
  background: rgba(255, 255, 255, 0.85);
  color: #444;
  font-family: inherit;
  font-size: 0.72rem;
  cursor: pointer;
  opacity: 0;
  transition: opacity 0.2s, background 0.2s;
  z-index: 1;
}
.article-content :deep(.code-block:hover .copy-code-btn),
.article-content :deep(.copy-code-btn:focus-visible) { opacity: 1; }
.article-content :deep(.copy-code-btn:hover) { background: #fff; }
[data-theme='dark'] .article-content :deep(.copy-code-btn) {
  background: rgba(40, 42, 52, 0.9);
  color: #ddd;
}

/* 正文图片点击放大 */
.article-content :deep(img) { cursor: zoom-in; }
.image-lightbox {
  position: fixed;
  inset: 0;
  z-index: 1000;
  background: rgba(0, 0, 0, 0.86);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 24px;
  cursor: zoom-out;
}
.image-lightbox img {
  max-width: 92vw;
  max-height: 86vh;
  object-fit: contain;
  border-radius: 8px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
  cursor: default;
}
.lightbox-hint { color: rgba(255, 255, 255, 0.7); font-size: 0.78rem; }

/* 版权声明 */
.article-copyright {
  margin-top: var(--spacing-xl);
  padding: 14px 18px;
  border-radius: var(--radius-md);
  background: var(--color-bg-elevated);
  border-left: 3px solid var(--color-primary);
  font-size: var(--font-size-xs);
  line-height: 1.7;
  color: var(--color-text-tertiary);
}
.copyright-title {
  font-weight: 600;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}
.article-copyright p { margin: 0; }
.article-copyright b { color: var(--color-text-secondary); }
.copyright-link { word-break: break-all; }

/* 点赞 / 收藏 */
.article-reactions {
  display: flex;
  justify-content: center;
  gap: 14px;
  margin-top: var(--spacing-xl);
}
.reaction-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 9px 20px;
  border-radius: 999px;
  border: 1px solid var(--color-border);
  background: var(--color-bg-elevated);
  color: var(--color-text-secondary);
  font-family: inherit;
  font-size: var(--font-size-sm);
  cursor: pointer;
  transition: all 0.2s;
}
.reaction-btn:hover { color: var(--color-primary); border-color: var(--color-primary); }
.reaction-btn.active {
  color: var(--color-primary);
  background: rgba(0, 113, 227, 0.08);
  border-color: rgba(0, 113, 227, 0.35);
}
[data-theme='dark'] .reaction-btn.active {
  background: rgba(124, 182, 255, 0.14);
  color: #7cb6ff;
  border-color: rgba(124, 182, 255, 0.4);
}

/* 上一篇 / 下一篇 */
.article-neighbors {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-top: var(--spacing-xl);
}
.neighbor-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 14px 18px;
  border-radius: var(--radius-md);
  background: var(--color-bg-elevated);
  border: 1px solid var(--color-border);
  text-decoration: none;
  transition: transform 0.2s, border-color 0.2s;
  min-width: 0;
}
.neighbor-item:hover { transform: translateY(-2px); border-color: var(--color-primary); text-decoration: none; }
.neighbor-item.next { text-align: right; }
.neighbor-label { font-size: var(--font-size-xs); color: var(--color-text-tertiary); }
.neighbor-title {
  font-size: var(--font-size-sm);
  font-weight: 550;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
@media (max-width: 640px) {
  .article-neighbors { grid-template-columns: 1fr; }
  .neighbor-item.next { text-align: left; }
  .neighbor-placeholder { display: none; }
}
</style>
