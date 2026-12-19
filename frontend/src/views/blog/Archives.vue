<template>
  <div class="container">
      <h2 style="margin-bottom: 2rem;"><el-icon size="24" style="vertical-align: middle; margin-right: 8px;"><Clock /></el-icon>文章归档</h2>
      <template v-if="loading">
        <div v-if="showSkeleton" class="archive-skeleton" aria-hidden="true">
          <div v-for="i in 6" :key="i" class="archive-skeleton-row">
            <span class="archive-skeleton-date skeleton-shimmer"></span>
            <span class="archive-skeleton-title skeleton-shimmer"></span>
          </div>
        </div>
      </template>
      <div v-else-if="grouped.length === 0"><el-empty description="暂无文章" /></div>
      <div v-else class="archive-list">
        <div v-for="group in grouped" :key="group.year" class="archive-year">
          <h3 class="year-title">{{ group.year }}</h3>
          <div v-for="item in group.articles" :key="item.id" class="archive-item">
            <span class="archive-date">{{ item.createdAt?.substring(5, 10) }}</span>
            <router-link :to="`/articles/${item.id}`" class="archive-title">{{ item.title }}</router-link>
          </div>
        </div>
      </div>
    </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getArticlesCached, peekArticles } from '../../api/content'
import { Clock } from '@element-plus/icons-vue'
import { useDelayedShow } from '../../composables/useDelayedShow'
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
.container { padding: var(--spacing-xl) 0; }

h2 { font-size: var(--font-size-2xl); letter-spacing: -0.02em; font-weight: 700; color: var(--color-text-primary); }

.archive-year { margin-bottom: var(--spacing-2xl); }
.year-title { font-size: var(--font-size-2xl); color: var(--color-primary); border-bottom: 2px solid var(--color-primary); padding-bottom: var(--spacing-sm); margin-bottom: var(--spacing-lg); letter-spacing: -0.02em; }
.archive-item { display: flex; align-items: center; gap: 1.5rem; padding: var(--spacing-sm) 0; border-bottom: 1px solid var(--color-border-light); transition: background var(--transition-fast); }
.archive-item:hover { background: var(--color-bg); border-radius: var(--radius-sm); }
.archive-date { color: var(--color-text-tertiary); font-size: var(--font-size-sm); min-width: 3rem; }
.archive-title { color: var(--color-text-primary); text-decoration: none; font-size: var(--font-size-base); }
.archive-title:hover { color: var(--color-primary); }
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }
.archive-skeleton { padding: var(--spacing-sm) 0; }
.archive-skeleton-row { display: flex; align-items: center; gap: 1.5rem; padding: var(--spacing-sm) 0; border-bottom: 1px solid var(--color-border-light); }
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
}
</style>
