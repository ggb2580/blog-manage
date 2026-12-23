<template>
  <div class="archive-page">
      <h2 class="page-title"><el-icon size="24"><Clock /></el-icon>文章归档</h2>
      <template v-if="loading">
        <div v-if="showSkeleton" class="archive-card glass archive-skeleton" aria-hidden="true">
          <div v-for="i in 6" :key="i" class="archive-skeleton-row">
            <span class="archive-skeleton-date skeleton-shimmer"></span>
            <span class="archive-skeleton-title skeleton-shimmer"></span>
          </div>
        </div>
      </template>
      <div v-else-if="grouped.length === 0" class="archive-card glass"><el-empty description="暂无文章" /></div>
      <div v-else class="archive-list">
        <section v-for="group in grouped" :key="group.year" class="archive-card glass">
          <header class="year-head">
            <h3 class="year-title">{{ group.year }}</h3>
            <span class="year-count">{{ group.articles.length }} 篇</span>
          </header>
          <div v-for="item in group.articles" :key="item.id" class="archive-item">
            <span class="archive-date">{{ item.createdAt?.substring(5, 10) }}</span>
            <router-link :to="articlePath(item)" class="archive-title">{{ item.title }}</router-link>
            <span class="archive-arrow" aria-hidden="true">→</span>
          </div>
        </section>
      </div>
    </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getArticlesCached, peekArticles } from '../../api/content'
import { Clock } from '@element-plus/icons-vue'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { articlePath } from '../../utils/articlePath'
// 命中预取缓存时首帧直接渲染归档；未命中才显示加载占位
const initial = peekArticles({ page: 1, size: 999 })
const articles = ref(initial?.records || [])
const loading = ref(!initial)
// 接口很快返回时不显示骨架，避免灰条一闪而过
const showSkeleton = useDelayedShow(loading)

const grouped = computed(() => {
  // 同一标题可能存在重复记录，按标题去重并保留最新一条
  const seen = new Set()
  const unique = articles.value.filter((a) => {
    if (seen.has(a.title)) return false
    seen.add(a.title)
    return true
  })
  const map = {}
  for (const a of unique) {
    const year = a.createdAt?.substring(0, 4)
    if (!map[year]) map[year] = { year, articles: [] }
    map[year].articles.push(a)
  }
  return Object.values(map).sort((a, b) => Number(b.year) - Number(a.year))
})

onMounted(async () => {
  const res = await getArticlesCached({ page: 1, size: 999 })
  if (res.code === 200) articles.value = res.data.records || []
  loading.value = false
})
</script>

<style scoped>
.archive-page {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg);
  padding: var(--spacing-xl) 0;
}

.page-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-size-2xl);
  letter-spacing: -0.02em;
  font-weight: 700;
  color: var(--color-text-primary);
}

.archive-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.archive-card {
  padding: 20px 26px 14px;
}
.year-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 10px;
  margin-bottom: 6px;
  border-bottom: 1px solid var(--color-border);
}
.year-title {
  font-family: var(--font-mono);
  font-size: 1.2rem;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--color-primary);
}
.year-count {
  font-size: 0.78rem;
  color: var(--color-text-tertiary);
  font-variant-numeric: tabular-nums;
}

.archive-item {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  padding: 9px 12px;
  margin: 0 -12px;
  border-radius: 10px;
  transition: background 0.2s ease;
}
/* 悬停用与主题匹配的半透明高亮，不再使用整块纯色底 */
.archive-item:hover {
  background: rgba(0, 113, 227, 0.07);
}
[data-theme='dark'] .archive-item:hover {
  background: rgba(255, 255, 255, 0.07);
}
.archive-date {
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
  color: var(--color-text-tertiary);
  font-size: 0.82rem;
  min-width: 3rem;
}
.archive-title {
  flex: 1;
  min-width: 0;
  color: var(--color-text-primary);
  text-decoration: none;
  font-size: var(--font-size-base);
  transition: color 0.2s;
}
.archive-item:hover .archive-title {
  color: var(--color-primary);
  text-decoration: none;
}
.archive-arrow {
  color: var(--color-primary);
  font-size: 0.95rem;
  opacity: 0;
  transform: translateX(-6px);
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.archive-item:hover .archive-arrow {
  opacity: 1;
  transform: translateX(0);
}

.archive-skeleton { padding: 22px 26px; }
.archive-skeleton-row {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  padding: 10px 0;
}
.archive-skeleton-date { width: 3rem; height: 14px; border-radius: 4px; flex-shrink: 0; }
.archive-skeleton-title { height: 16px; border-radius: 4px; width: 45%; }
.skeleton-shimmer {
  background: linear-gradient(90deg, var(--color-bg-elevated) 25%, var(--color-border) 50%, var(--color-bg-elevated) 75%);
  background-size: 200% 100%;
  animation: shimmer 1.4s ease-in-out infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@media (prefers-reduced-motion: reduce) {
  .skeleton-shimmer { animation: none; }
  .archive-item, .archive-arrow, .archive-title { transition: none; }
}
@media (max-width: 768px) {
  .archive-card { padding: 16px 16px 10px; }
  .archive-item { gap: 0.9rem; }
  .archive-arrow { display: none; }
}
</style>
