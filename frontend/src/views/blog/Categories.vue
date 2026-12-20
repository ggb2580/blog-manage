<template>
  <div class="container">
      <h2 class="page-title"><el-icon size="24"><Collection /></el-icon>全部分类</h2>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="categories.length === 0"><el-empty description="暂无分类" /></div>
      <div v-else class="category-grid">
        <div v-for="c in categories" :key="c.id" class="category-card glass" @click="$router.push(`/categories/${c.slug}`)">
          <h3>{{ c.name }}</h3>
          <p class="category-slug">/{{ c.slug }}</p>
        </div>
      </div>
    </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getCategoriesCached, peekCategories } from '../../api/content'
import { Collection } from '@element-plus/icons-vue'

// 命中预取缓存时首帧直接渲染分类
const initial = peekCategories()
const categories = ref(initial || [])
const loading = ref(!initial)

onMounted(async () => {
  const res = await getCategoriesCached()
  if (res.code === 200) categories.value = res.data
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

.category-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(210px, 1fr)); gap: var(--spacing-lg); }
.category-card {
  border-radius: var(--radius-lg);
  padding: var(--spacing-xl) var(--spacing-lg);
  text-align: center;
  cursor: pointer;
  transition: transform 0.28s cubic-bezier(0.2, 0.7, 0.2, 1), border-color 0.3s, box-shadow 0.3s;
}
.category-card:hover { transform: translateY(-4px); }
.category-card h3 { font-size: var(--font-size-lg); font-weight: 600; color: var(--color-text-primary); }
.category-slug {
  color: var(--color-text-tertiary);
  font-family: var(--font-mono);
  font-size: var(--font-size-xs);
  margin-top: 6px;
  letter-spacing: 0.02em;
}
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }
</style>
