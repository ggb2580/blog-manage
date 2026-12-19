<template>
  <div class="container">
      <h2 v-if="category" style="margin-bottom: 2rem;">分类：{{ category.name }}</h2>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="articles.length === 0"><el-empty description="该分类暂无文章" /></div>
      <div v-else>
        <article v-for="item in articles" :key="item.id" class="article-card">
          <h3><router-link :to="`/articles/${item.id}`">{{ item.title }}</router-link></h3>
          <p class="summary">{{ item.summary }}</p>
          <div class="meta">
            <span>{{ item.createdAt?.substring(0, 10) }}</span>
            <span>{{ item.viewCount }} 阅读</span>
          </div>
        </article>
      </div>
    </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getArticles } from '../../api/article'
import { getCategories } from '../../api/category'
import { Collection } from '@element-plus/icons-vue'

const route = useRoute()
const category = ref(null)
const articles = ref([])
const loading = ref(true)

onMounted(async () => {
  const catRes = await getCategories()
  if (catRes.code === 200) {
    category.value = catRes.data.find(c => c.slug === route.params.slug)
    if (category.value) {
      const artRes = await getArticles({ categoryId: category.value.id, page: 1, size: 50 })
      if (artRes.code === 200) articles.value = artRes.data.records || []
    }
  }
  loading.value = false
})
</script>

<style scoped>
.container { padding: var(--spacing-xl) 0; }

h2 { font-size: var(--font-size-2xl); letter-spacing: -0.02em; font-weight: 700; color: var(--color-text-primary); }

.article-card { background: var(--color-bg-card); border-radius: var(--radius-lg); padding: var(--spacing-xl); margin-bottom: var(--spacing-lg); box-shadow: var(--shadow-sm); transition: box-shadow var(--transition-fast); }
.article-card:hover { box-shadow: var(--shadow-md); }
.article-card h3 { margin-bottom: var(--spacing-sm); }
.article-card h3 a { color: var(--color-text-primary); font-size: var(--font-size-lg); }
.article-card h3 a:hover { color: var(--color-primary); }
.summary { color: var(--color-text-secondary); font-size: var(--font-size-sm); margin-bottom: var(--spacing-sm); line-height: 1.6; }
.meta { color: var(--color-text-tertiary); font-size: var(--font-size-xs); display: flex; gap: 1rem; }
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }
</style>
