<template>
  <div class="container">
      <h2 style="margin-bottom: 2rem;"><el-icon size="24" style="vertical-align: middle; margin-right: 8px;"><Collection /></el-icon>全部分类</h2>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="categories.length === 0"><el-empty description="暂无分类" /></div>
      <div v-else class="category-grid">
        <div v-for="c in categories" :key="c.id" class="category-card" @click="$router.push(`/categories/${c.slug}`)">
          <h3>{{ c.name }}</h3>
          <p class="category-slug">{{ c.slug }}</p>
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

h2 { font-size: var(--font-size-2xl); letter-spacing: -0.02em; font-weight: 700; color: var(--color-text-primary); }

.category-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: var(--spacing-lg); }
.category-card { background: var(--color-bg-card); border-radius: var(--radius-lg); padding: var(--spacing-xl); text-align: center; cursor: pointer; box-shadow: var(--shadow-sm); transition: box-shadow var(--transition-fast), transform var(--transition-fast); }
.category-card:hover { box-shadow: var(--shadow-lg); transform: translateY(-4px); }
.category-card h3 { font-size: var(--font-size-lg); color: var(--color-text-primary); }
.category-slug { color: var(--color-text-tertiary); font-size: var(--font-size-sm); margin-top: var(--spacing-sm); }
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }
</style>
