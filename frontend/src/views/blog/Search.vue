<template>
  <div class="container">
    <h2 class="page-title"><el-icon size="24"><Search /></el-icon>搜索</h2>

    <div class="search-box glass">
      <el-icon class="search-icon"><Search /></el-icon>
      <input
        v-model="keyword"
        class="search-input"
        type="text"
        placeholder="输入关键词搜索文章..."
        aria-label="搜索文章"
        @keyup.enter="doSearch()"
      />
      <button
        v-if="keyword"
        class="search-clear"
        type="button"
        aria-label="清空关键词"
        @click="clearKeyword"
      >×</button>
      <button
        class="search-btn"
        type="button"
        :disabled="loading || !keyword.trim()"
        @click="doSearch()"
      >{{ loading ? '搜索中…' : '搜索' }}</button>
    </div>

    <div v-if="hotTags.length" class="hot-tags">
      <span class="hot-label">热门标签</span>
      <button
        v-for="t in hotTags"
        :key="t.id"
        class="hot-chip"
        type="button"
        @click="searchTag(t)"
      ># {{ t.name }}</button>
    </div>

    <div v-if="searchPerformed && !loading" class="results">
      <p v-if="results.length === 0" class="no-result">
        未找到与「<b>{{ lastKeyword }}</b>」相关的文章，换个关键词试试
      </p>
      <template v-else>
        <p class="result-count">找到 <b>{{ results.length }}</b> 篇相关文章</p>
        <article v-for="item in results" :key="item.id" class="result-card glass">
          <h3><router-link :to="`/articles/${item.id}`">{{ item.title }}</router-link></h3>
          <p v-if="item.summary" class="summary">{{ item.summary }}</p>
          <div class="meta">
            <span v-if="item.categoryName" class="meta-chip">{{ item.categoryName }}</span>
            <span>{{ (item.createdAt || '').substring(0, 10) }}</span>
          </div>
        </article>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '../../api/request'
import { getTagsCached, peekTags, getArticlesCached, peekArticles } from '../../api/content'
import { Search } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const lastKeyword = ref('')
const results = ref([])
const loading = ref(false)
const searchPerformed = ref(false)

// 热门标签：按文章数取前 10 个
const ALL_ARTICLES = { page: 1, size: 999 }
const tags = ref(peekTags() || [])
const allArticles = ref(peekArticles(ALL_ARTICLES)?.records || [])
const hotTags = computed(() => {
  const counts = {}
  for (const a of allArticles.value) {
    const names = Array.isArray(a.tags) ? a.tags : []
    for (const n of names) {
      if (typeof n === 'string' && n) counts[n] = (counts[n] || 0) + 1
    }
  }
  const list = Array.isArray(tags.value) ? tags.value : []
  return [...list]
    .map(t => ({ ...t, count: counts[t.name] || 0 }))
    .filter(t => t.count > 0)
    .sort((a, b) => b.count - a.count || a.name.localeCompare(b.name))
    .slice(0, 10)
})

async function doSearch(syncQuery = true) {
  const kw = keyword.value.trim()
  if (!kw) return
  loading.value = true
  searchPerformed.value = true
  lastKeyword.value = kw
  if (syncQuery && route.query.q !== kw) {
    router.replace({ query: { ...route.query, q: kw } }).catch(() => {})
  }
  try {
    const res = await request.get('/api/search', { params: { keyword: kw } })
    if (res.code === 200) results.value = res.data || []
  } catch (_) {
    results.value = []
  } finally {
    loading.value = false
  }
}

function searchTag(t) {
  keyword.value = t.name
  doSearch()
}

function clearKeyword() {
  keyword.value = ''
  results.value = []
  searchPerformed.value = false
  lastKeyword.value = ''
  if (route.query.q) router.replace({ query: {} }).catch(() => {})
}

// 支持通过 /search?q=xxx 直接搜索，刷新/分享链接后结果保持
onMounted(async () => {
  const q = typeof route.query.q === 'string' ? route.query.q : ''
  if (q) {
    keyword.value = q
    await doSearch(false)
  }
  // 热门标签数据不阻塞页面，后台补齐
  const [, artRes] = await Promise.all([
    getTagsCached().then(res => { if (res.code === 200) tags.value = res.data || [] }).catch(() => {}),
    getArticlesCached(ALL_ARTICLES).catch(() => null)
  ])
  if (artRes?.code === 200) allArticles.value = artRes.data?.records || []
})

watch(() => route.query.q, (q) => {
  if (typeof q !== 'string' || !q || q === lastKeyword.value) return
  keyword.value = q
  doSearch(false)
})
</script>

<style scoped>
.container { padding: var(--spacing-xl) 0; }

.page-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 1.5rem;
  font-size: var(--font-size-2xl);
  letter-spacing: -0.02em;
  font-weight: 700;
  color: var(--color-text-primary);
}

.search-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 10px 10px 18px;
  border-radius: 18px;
}
.search-icon {
  flex-shrink: 0;
  font-size: 18px;
  color: var(--color-text-tertiary);
}
.search-input {
  flex: 1;
  min-width: 0;
  height: 40px;
  border: none;
  outline: none;
  background: transparent;
  font-family: inherit;
  font-size: 1rem;
  color: var(--color-text-primary);
}
.search-input::placeholder { color: var(--color-text-tertiary); }
.search-clear {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: none;
  background: rgba(0, 0, 0, 0.06);
  color: var(--color-text-secondary);
  font-size: 16px;
  line-height: 1;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.2s, color 0.2s;
}
.search-clear:hover { background: rgba(0, 0, 0, 0.12); color: var(--color-text-primary); }
.search-btn {
  height: 40px;
  padding: 0 22px;
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, #4f8dff, #6d4aff);
  color: #fff;
  font-family: inherit;
  font-size: 0.92rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  cursor: pointer;
  flex-shrink: 0;
  box-shadow: 0 8px 18px -8px rgba(79, 141, 255, 0.75);
  transition: transform 0.2s, box-shadow 0.2s, opacity 0.2s;
}
.search-btn:hover:not(:disabled) { transform: translateY(-1px); box-shadow: 0 10px 22px -8px rgba(79, 141, 255, 0.9); }
.search-btn:disabled { opacity: 0.55; cursor: not-allowed; box-shadow: none; }

.hot-tags {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
  padding: 0 4px;
}
.hot-label {
  font-size: 0.78rem;
  color: var(--color-text-tertiary);
  margin-right: 2px;
}
.hot-chip {
  padding: 5px 12px;
  border-radius: 999px;
  border: 1px solid transparent;
  background: rgba(255, 255, 255, 0.55);
  color: var(--color-text-secondary);
  font-family: inherit;
  font-size: 0.8rem;
  cursor: pointer;
  transition: color 0.2s, background 0.2s, transform 0.2s;
}
.hot-chip:hover {
  color: var(--color-primary);
  background: rgba(255, 255, 255, 0.92);
  transform: translateY(-1px);
}

.results { margin-top: 1.5rem; }
.result-count {
  font-size: 0.82rem;
  color: var(--color-text-tertiary);
  margin-bottom: 10px;
  padding-left: 4px;
}
.result-count b { color: var(--color-primary); font-family: var(--font-mono); }
.no-result {
  padding: 40px 16px;
  text-align: center;
  color: var(--color-text-secondary);
  font-size: 0.92rem;
}
.no-result b { color: var(--color-text-primary); font-weight: 600; }

.result-card {
  border-radius: var(--radius-lg);
  padding: var(--spacing-xl);
  margin-top: var(--spacing-md);
  transition: transform 0.25s cubic-bezier(0.2, 0.7, 0.2, 1), border-color 0.3s, box-shadow 0.3s;
}
.result-card:first-of-type { margin-top: 0; }
.result-card:hover { transform: translateY(-2px); }
.result-card h3 { margin-bottom: var(--spacing-sm); }
.result-card h3 a { color: var(--color-text-primary); font-size: var(--font-size-lg); font-weight: 650; }
.result-card h3 a:hover { color: var(--color-primary); text-decoration: none; }
.summary { color: var(--color-text-secondary); font-size: var(--font-size-sm); margin-bottom: var(--spacing-sm); line-height: 1.65; }
.meta {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--color-text-tertiary);
  font-size: var(--font-size-xs);
}
.meta-chip {
  padding: 2px 9px;
  border-radius: 999px;
  color: var(--color-primary);
  background: rgba(0, 113, 227, 0.08);
  font-weight: 550;
}

[data-theme='dark'] .search-clear { background: rgba(255, 255, 255, 0.1); color: rgba(255, 255, 255, 0.7); }
[data-theme='dark'] .search-clear:hover { background: rgba(255, 255, 255, 0.18); color: #fff; }
[data-theme='dark'] .hot-chip { background: rgba(255, 255, 255, 0.06); color: rgba(255, 255, 255, 0.72); }
[data-theme='dark'] .hot-chip:hover { background: rgba(255, 255, 255, 0.13); color: #7cb6ff; }
[data-theme='dark'] .meta-chip { background: rgba(124, 182, 255, 0.13); color: #7cb6ff; }

@media (max-width: 640px) {
  .search-box { padding: 8px 8px 8px 14px; gap: 8px; }
  .search-btn { padding: 0 16px; }
}
</style>
