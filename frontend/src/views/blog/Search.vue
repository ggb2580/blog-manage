<template>
  <div class="container">
      <h2 style="margin-bottom: 1rem;"><el-icon size="24" style="vertical-align: middle; margin-right: 8px;"><Search /></el-icon>搜索</h2>
      <el-input
        v-model="keyword"
        placeholder="输入关键词搜索文章..."
        size="large"
        clearable
        @keyup.enter="doSearch"
      >
        <template #append>
          <el-button @click="doSearch" :loading="loading">搜索</el-button>
        </template>
      </el-input>

      <div v-if="searchPerformed && !loading" style="margin-top: 1.5rem;">
        <p v-if="results.length === 0" style="color: var(--color-text-tertiary); text-align: center;">未找到相关文章</p>
        <article v-for="item in results" :key="item.id" class="result-card">
          <h3><router-link :to="`/articles/${item.id}`">{{ item.title }}</router-link></h3>
          <p class="summary">{{ item.summary }}</p>
          <div class="meta">
            <span>{{ item.createdAt?.substring(0, 10) }}</span>
            <span v-if="item.categoryName">{{ item.categoryName }}</span>
          </div>
        </article>
      </div>
    </div>
</template>

<script setup>
import { ref } from 'vue'
import request from '../../api/request'
import { Search } from '@element-plus/icons-vue'
const keyword = ref('')
const results = ref([])
const loading = ref(false)
const searchPerformed = ref(false)

async function doSearch() {
  if (!keyword.value.trim()) return
  loading.value = true
  searchPerformed.value = true
  try {
    const res = await request.get('/api/search', { params: { keyword: keyword.value } })
    if (res.code === 200) results.value = res.data
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.container { padding: var(--spacing-xl) 0; }

h2 { font-size: var(--font-size-2xl); letter-spacing: -0.02em; font-weight: 700; color: var(--color-text-primary); }

.result-card { background: var(--color-bg-card); border-radius: var(--radius-lg); padding: var(--spacing-xl); margin-top: var(--spacing-lg); box-shadow: var(--shadow-sm); transition: box-shadow var(--transition-fast); }
.result-card:hover { box-shadow: var(--shadow-md); }
.result-card h3 { margin-bottom: var(--spacing-sm); }
.result-card h3 a { color: var(--color-text-primary); font-size: var(--font-size-lg); }
.result-card h3 a:hover { color: var(--color-primary); }
.summary { color: var(--color-text-secondary); font-size: var(--font-size-sm); margin-bottom: var(--spacing-sm); line-height: 1.6; }
.meta { color: var(--color-text-tertiary); font-size: var(--font-size-xs); display: flex; gap: 1rem; }
</style>
