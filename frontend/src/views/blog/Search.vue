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

    <div v-if="histories.length" class="history-row">
      <span class="hot-label">搜索历史</span>
      <button
        v-for="h in histories"
        :key="h"
        class="hot-chip"
        type="button"
        @click="keyword = h; doSearch()"
      >{{ h }}</button>
      <button class="history-clear" type="button" @click="clearHistory">清空</button>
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

    <!-- 结果区加载时保留 DOM 不移除：切换标签时旧结果平滑淡出、新结果淡入，不再露出灰色底闪一下 -->
    <div v-if="searchPerformed" class="results" :class="{ 'is-searching': loading }">
      <div v-if="loading" class="search-progress" aria-hidden="true"></div>
      <p v-if="results.length === 0 && !loading" class="no-result">
        未找到与「<b>{{ lastKeyword }}</b>」相关的文章，换个关键词试试
      </p>
      <template v-else-if="results.length > 0">
        <p class="result-count">找到 <b>{{ results.length }}</b> 篇相关文章</p>
        <article v-for="item in results" :key="item.id" class="result-card glass">
          <h3><router-link :to="articlePath(item)" v-html="highlight(item.title, lastKeyword)"></router-link></h3>
          <p v-if="item.summary" class="summary" v-html="highlight(item.summary, lastKeyword)"></p>
          <div class="meta">
            <span v-if="item.categoryName" class="meta-chip">{{ item.categoryName }}</span>
            <span>{{ (item.createdAt || '').substring(0, 10) }}</span>
          </div>
        </article>
      </template>
      <!-- 首次搜索且无旧结果、搜索较慢时，才显示轻量骨架占位 -->
      <div v-if="showSkeleton && results.length === 0" class="search-skeleton" aria-hidden="true">
        <div v-for="i in 3" :key="i" class="skeleton-card glass">
          <span class="skeleton-line skeleton-shimmer"></span>
          <span class="skeleton-line short skeleton-shimmer"></span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTagsCached, peekTags, getArticlesCached, peekArticles, getSearchCached, peekSearch } from '../../api/content'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { Search } from '@element-plus/icons-vue'
import { articlePath } from '../../utils/articlePath'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const lastKeyword = ref('')
const results = ref([])
const loading = ref(false)
const searchPerformed = ref(false)
// 只有搜索较慢（>250ms）才显示骨架，避免快速搜索时骨架一闪而过
const showSkeleton = useDelayedShow(loading)

// 搜索历史（本地保存最近 8 条）
const HISTORY_KEY = 'blog-search-history'
const histories = ref(loadHistory())

function loadHistory() {
  try {
    const parsed = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]')
    return Array.isArray(parsed) ? parsed.filter(x => typeof x === 'string').slice(0, 8) : []
  } catch {
    return []
  }
}

function saveHistory(kw) {
  const next = [kw, ...histories.value.filter(x => x !== kw)].slice(0, 8)
  histories.value = next
  try { localStorage.setItem(HISTORY_KEY, JSON.stringify(next)) } catch { /* 隐私模式忽略 */ }
}

function clearHistory() {
  histories.value = []
  try { localStorage.removeItem(HISTORY_KEY) } catch { /* 忽略 */ }
}

// 关键词高亮（先转义 HTML 再插入 <mark>，杜绝 XSS）
function escapeHtml(str) {
  return String(str ?? '').replace(/[&<>"']/g, ch => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[ch]))
}

function highlight(text, kw) {
  const safe = escapeHtml(text)
  if (!kw) return safe
  const escapedKw = escapeHtml(kw).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  if (!escapedKw) return safe
  return safe.replace(new RegExp(escapedKw, 'gi'), m => `<mark>${m}</mark>`)
}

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
  lastKeyword.value = kw
  saveHistory(kw)
  if (syncQuery && route.query.q !== kw) {
    router.replace({ query: { ...route.query, q: kw } }).catch(() => {})
  }
  // 命中缓存时同步写入结果，不进入 loading 态：热门标签来回切换时结果即时更新、零闪烁
  const cached = peekSearch(kw)
  if (cached !== undefined) {
    results.value = cached || []
    searchPerformed.value = true
    loading.value = false
    return
  }
  loading.value = true
  searchPerformed.value = true
  try {
    const res = await getSearchCached(kw)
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

.history-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
  padding: 0 4px;
}
.history-clear {
  border: none;
  background: none;
  color: var(--color-text-tertiary);
  font-size: 0.76rem;
  cursor: pointer;
  padding: 4px 2px;
}
.history-clear:hover { color: var(--color-primary); }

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

.results { margin-top: 1.5rem; position: relative; transition: opacity 0.22s ease; }
/* 搜索中：保留结果 DOM，仅整体淡出一点 + 顶部细进度条，避免内容消失闪灰色底 */
.results.is-searching { opacity: 0.55; }
.search-progress {
  position: absolute;
  top: -6px;
  left: 0;
  height: 2px;
  width: 40%;
  border-radius: 2px;
  background: linear-gradient(90deg, transparent, var(--color-primary), transparent);
  animation: searchProgress 1s ease-in-out infinite;
}
@keyframes searchProgress {
  0% { transform: translateX(-100%); }
  100% { transform: translateX(350%); }
}
/* 首次搜索且较慢时的轻量骨架 */
.search-skeleton { margin-top: var(--spacing-md); }
.skeleton-card { border-radius: var(--radius-lg); padding: var(--spacing-xl); margin-top: var(--spacing-md); }
.skeleton-line { display: block; height: 15px; width: 70%; border-radius: 5px; }
.skeleton-line.short { width: 40%; height: 12px; margin-top: 12px; }
.skeleton-shimmer {
  background: linear-gradient(90deg, rgba(0,0,0,0.06) 25%, rgba(0,0,0,0.12) 50%, rgba(0,0,0,0.06) 75%);
  background-size: 200% 100%;
  animation: skeletonShimmer 1.4s linear infinite;
}
@keyframes skeletonShimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
[data-theme='dark'] .skeleton-shimmer {
  background: linear-gradient(90deg, rgba(255,255,255,0.08) 25%, rgba(255,255,255,0.16) 50%, rgba(255,255,255,0.08) 75%);
  background-size: 200% 100%;
}
@media (prefers-reduced-motion: reduce) {
  .skeleton-shimmer, .search-progress { animation: none; }
}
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
.result-card :deep(mark) {
  background: rgba(255, 214, 102, 0.45);
  color: inherit;
  padding: 0 2px;
  border-radius: 3px;
}
[data-theme='dark'] .result-card :deep(mark) {
  background: rgba(255, 200, 70, 0.28);
  color: #ffe08a;
}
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
