<template>
  <div class="container">
      <h2 v-if="category" style="margin-bottom: 2rem;">分类：{{ category.name }}</h2>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="articles.length === 0"><el-empty description="该分类暂无文章" /></div>
      <div v-else>
        <article v-for="item in articles" :key="item.id" class="article-card glass">
          <h3><router-link :to="articlePath(item)">{{ item.title }}</router-link></h3>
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
import { getCategoryDetailCached, peekCategoryDetail } from '../../api/content'
import { Collection } from '@element-plus/icons-vue'
import { articlePath } from '../../utils/articlePath'

const route = useRoute()
const slug = route.params.slug
// 路由守卫 / 悬停预取已取好数据时首帧直接渲染完整列表，不闪“加载中...”
const initial = peekCategoryDetail(slug)
const category = ref(initial?.category || null)
const articles = ref(initial?.articles || [])
const loading = ref(!initial)

onMounted(async () => {
  try {
    const res = await getCategoryDetailCached(slug)
    if (res.code === 200) {
      category.value = res.data.category
      articles.value = res.data.articles || []
    }
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.container { padding: var(--spacing-xl) 0; }

h2 { font-size: var(--font-size-2xl); letter-spacing: -0.02em; font-weight: 700; color: var(--color-text-primary); }

.article-card { border-radius: var(--radius-lg); padding: var(--spacing-xl); margin-bottom: var(--spacing-lg); transition: transform 0.25s cubic-bezier(0.2, 0.7, 0.2, 1), border-color 0.3s, box-shadow 0.3s; }
.article-card:hover { transform: translateY(-2px); }
.article-card h3 { margin-bottom: var(--spacing-sm); }
.article-card h3 a { color: var(--color-text-primary); font-size: var(--font-size-lg); }
.article-card h3 a:hover { color: var(--color-primary); }
.summary { color: var(--color-text-secondary); font-size: var(--font-size-sm); margin-bottom: var(--spacing-sm); line-height: 1.6; }
.meta { color: var(--color-text-tertiary); font-size: var(--font-size-xs); display: flex; gap: 1rem; }
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }
</style>
