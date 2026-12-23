<template>
  <div class="detail-container" :class="{ 'with-toc': showToc }">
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
              </div>
              <div v-if="renderedContent" class="article-content" v-html="renderedContent"></div>
              <div v-else class="article-empty">
                <el-icon :size="40"><Document /></el-icon>
                <p>这篇文章暂时没有正文内容</p>
                <span>作者可能还在整理中，先看看其他文章吧</span>
              </div>
            </article>

            <!-- 相关文章 -->
            <section v-if="relatedArticles.length > 0" class="related-section">
              <h3 class="related-title">相关文章</h3>
              <div class="related-list">
                <router-link
                  v-for="item in relatedArticles"
                  :key="item.id"
                  :to="`/articles/${item.id}`"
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
    </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getArticleCached, getRelatedCached, peekArticle, peekRelated } from '../../api/content'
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
import { Calendar, View, Document, HomeFilled } from '@element-plus/icons-vue'
import { estimateReadingTime, stripMarkdown } from '../../utils/readingTime'
import { updateSeoMeta } from '../../utils/seo'
import { useSiteStore } from '../../stores/site'

const route = useRoute()
const siteStore = useSiteStore()
// 路由守卫已预取文章数据，命中缓存时首帧直接渲染完整正文，不闪“加载中”
const initialArticle = peekArticle(route.params.id)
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

const renderedContent = computed(() => {
  if (!article.value?.contentMd) return ''
  return marked(article.value.contentMd, { breaks: true })
})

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

function applyArticleSeo() {
  const a = article.value
  if (!a) return
  const description = a.summary || stripMarkdown(a.contentMd || '').replace(/\s+/g, ' ').slice(0, 150)
  updateSeoMeta({
    title: `${a.title} - ${siteStore.siteTitle || '个人博客'}`,
    description,
    image: a.coverImage || '',
    url: window.location.origin + `/articles/${a.id}`,
    type: 'article'
  })
}

async function loadArticle() {
  const id = route.params.id
  // 已有内容时（如从相关文章跳转）保留旧正文，等新数据就绪后再替换，避免闪空
  if (!peekArticle(id)) loading.value = true
  try {
    const res = await getArticleCached(id)
    if (res.code === 200) {
      article.value = res.data
      applyArticleSeo()
      // 加载相关文章
      const relatedRes = await getRelatedCached(id)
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
  window.addEventListener('resize', handleResize)
})
onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
})

watch(() => route.params.id, (newId) => {
  if (newId) loadArticle()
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
</style>
