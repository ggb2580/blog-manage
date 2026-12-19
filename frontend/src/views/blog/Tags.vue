<template>
  <div class="container">
      <h2 style="margin-bottom: 2rem;"><el-icon size="24" style="vertical-align: middle; margin-right: 8px;"><PriceTag /></el-icon>全部标签</h2>
      <div v-if="loading" class="loading">加载中...</div>
      <div v-else-if="tags.length === 0"><el-empty description="暂无标签" /></div>
      <div v-else class="tag-cloud">
        <router-link
          v-for="t in tags"
          :key="t.id"
          :to="`/tags/${t.slug}`"
          class="tag-item"
        >{{ t.name }}</router-link>
      </div>
    </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getTagsCached, peekTags } from '../../api/content'
import { PriceTag } from '@element-plus/icons-vue'
// 命中预取缓存时首帧直接渲染标签
const initial = peekTags()
const tags = ref(initial || [])
const loading = ref(!initial)

onMounted(async () => {
  const res = await getTagsCached()
  if (res.code === 200) tags.value = res.data
  loading.value = false
})
</script>

<style scoped>
.container { padding: var(--spacing-xl) 0; }

h2 { font-size: var(--font-size-2xl); letter-spacing: -0.02em; font-weight: 700; color: var(--color-text-primary); }

.tag-cloud { display: flex; flex-wrap: wrap; gap: var(--spacing-sm); }
.tag-item { background: rgba(0, 113, 227, 0.1); color: var(--color-primary); padding: 0.5rem 1.25rem; border-radius: var(--radius-full); font-size: var(--font-size-sm); transition: all var(--transition-fast); }
.tag-item:hover { background: var(--color-primary); color: #fff; transform: translateY(-1px); box-shadow: var(--shadow-sm); }
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }
</style>
