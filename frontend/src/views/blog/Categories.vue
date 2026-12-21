<template>
  <div class="container">
    <h2 class="page-title"><el-icon size="24"><Collection /></el-icon>全部分类</h2>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="categories.length === 0"><el-empty description="暂无分类" /></div>
    <div v-else class="category-grid">
      <router-link
        v-for="c in categories"
        :key="c.id"
        :to="`/categories/${c.slug}`"
        class="category-card glass"
      >
        <div class="category-top">
          <span class="category-badge">{{ (c.name || '?').slice(0, 1) }}</span>
          <span class="category-count"><b>{{ countOf(c.id) }}</b> 篇</span>
        </div>
        <h3 class="category-name">{{ c.name }}</h3>
        <div class="category-foot">
          <span class="category-slug">/{{ c.slug }}</span>
          <span class="category-arrow" aria-hidden="true">→</span>
        </div>
      </router-link>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getCategoriesCached, peekCategories, getArticlesCached, peekArticles } from '../../api/content'
import { Collection } from '@element-plus/icons-vue'

// 命中预取缓存时首帧直接渲染分类与文章数
const initialCats = peekCategories()
const ALL_ARTICLES = { page: 1, size: 999 }
const initialArticles = peekArticles(ALL_ARTICLES)
const categories = ref(initialCats || [])
const loading = ref(!initialCats)
const articles = ref(initialArticles?.records || [])

// 每个分类下的公开文章数
const countMap = computed(() => {
  const map = {}
  for (const a of articles.value) {
    if (a.categoryId == null) continue
    map[a.categoryId] = (map[a.categoryId] || 0) + 1
  }
  return map
})
const countOf = (id) => countMap.value[id] || 0

onMounted(async () => {
  const [, artRes] = await Promise.all([
    getCategoriesCached().then(res => {
      if (res.code === 200) categories.value = res.data
    }).catch(() => {}),
    getArticlesCached(ALL_ARTICLES).catch(() => null)
  ])
  if (artRes?.code === 200) articles.value = artRes.data?.records || []
  loading.value = false
})
</script>

<style scoped>
.container { padding: var(--spacing-xl) 0; }

.page-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 2rem;
  font-size: var(--font-size-2xl);
  letter-spacing: -0.02em;
  font-weight: 700;
  color: var(--color-text-primary);
}

.category-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(230px, 1fr)); gap: var(--spacing-lg); }
.category-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
  border-radius: var(--radius-lg);
  padding: 18px 20px 16px;
  color: inherit;
  text-decoration: none;
  transition: transform 0.28s cubic-bezier(0.2, 0.7, 0.2, 1), border-color 0.3s, box-shadow 0.3s;
}
.category-card:hover {
  transform: translateY(-4px);
  color: inherit;
  text-decoration: none;
}

.category-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.category-badge {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  line-height: 1;
  background: linear-gradient(135deg, #5b8cff, #8f7bff);
  box-shadow: 0 6px 14px -6px rgba(91, 140, 255, 0.65);
}
.category-card:nth-child(6n + 2) .category-badge { background: linear-gradient(135deg, #ff7ea8, #e8386d); box-shadow: 0 6px 14px -6px rgba(232, 56, 109, 0.6); }
.category-card:nth-child(6n + 3) .category-badge { background: linear-gradient(135deg, #34d1bf, #0ea5a4); box-shadow: 0 6px 14px -6px rgba(14, 165, 164, 0.6); }
.category-card:nth-child(6n + 4) .category-badge { background: linear-gradient(135deg, #ffb547, #f97316); box-shadow: 0 6px 14px -6px rgba(249, 115, 22, 0.6); }
.category-card:nth-child(6n + 5) .category-badge { background: linear-gradient(135deg, #4ade80, #16a34a); box-shadow: 0 6px 14px -6px rgba(22, 163, 74, 0.55); }
.category-card:nth-child(6n + 6) .category-badge { background: linear-gradient(135deg, #60a5fa, #2563eb); box-shadow: 0 6px 14px -6px rgba(37, 99, 235, 0.6); }

.category-count {
  display: inline-flex;
  align-items: baseline;
  gap: 3px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 0.72rem;
  color: var(--color-text-tertiary);
  background: rgba(0, 0, 0, 0.04);
  white-space: nowrap;
}
.category-count b {
  font-family: var(--font-mono);
  font-size: 0.82rem;
  font-weight: 700;
  color: var(--color-text-primary);
}

.category-name {
  font-size: var(--font-size-lg);
  font-weight: 650;
  letter-spacing: -0.01em;
  color: var(--color-text-primary);
  margin-top: 2px;
}
.category-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: auto;
}
.category-slug {
  color: var(--color-text-tertiary);
  font-family: var(--font-mono);
  font-size: var(--font-size-xs);
  letter-spacing: 0.02em;
}
.category-arrow {
  font-size: 0.95rem;
  color: var(--color-primary);
  opacity: 0;
  transform: translateX(-6px);
  transition: opacity 0.25s, transform 0.25s;
}
.category-card:hover .category-arrow {
  opacity: 1;
  transform: translateX(0);
}
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }

[data-theme='dark'] .category-count { background: rgba(255, 255, 255, 0.07); }
</style>
