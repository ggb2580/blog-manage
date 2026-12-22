<template>
  <div class="container">
    <h2 class="page-title"><el-icon size="24"><PriceTag /></el-icon>全部标签</h2>
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="tags.length === 0"><el-empty description="暂无标签" /></div>
    <div v-else class="tag-cloud">
      <router-link
        v-for="t in tags"
        :key="t.id"
        :to="`/tags/${t.slug}`"
        class="tag-item glass"
      >
        <span class="tag-name">{{ t.name }}</span>
        <span class="tag-count">{{ countOf(t.name) }}</span>
      </router-link>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getTagsCached, peekTags, getArticlesCached, peekArticles } from '../../api/content'
import { PriceTag } from '@element-plus/icons-vue'

// 命中预取缓存时首帧直接渲染标签与文章数
const initial = peekTags()
const ALL_ARTICLES = { page: 1, size: 999 }
const initialArticles = peekArticles(ALL_ARTICLES)
const tags = ref(initial || [])
const loading = ref(!initial)
const articles = ref(initialArticles?.records || [])

// 文章列表里的 tags 是标签名数组，按名称统计每个标签下的公开文章数
const countMap = computed(() => {
  const map = {}
  for (const a of articles.value) {
    const names = Array.isArray(a.tags) ? a.tags : []
    for (const n of names) {
      if (typeof n !== 'string' || !n) continue
      map[n] = (map[n] || 0) + 1
    }
  }
  return map
})
const countOf = (name) => countMap.value[name] || 0

onMounted(async () => {
  const [, artRes] = await Promise.all([
    getTagsCached().then(res => {
      if (res.code === 200) tags.value = res.data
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

.tag-cloud { display: flex; flex-wrap: wrap; gap: 12px; }
.tag-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 12px 9px 18px;
  border-radius: var(--radius-full);
  font-size: var(--font-size-sm);
  font-weight: 550;
  color: var(--color-text-primary);
  text-decoration: none;
  transition: transform 0.25s cubic-bezier(0.2, 0.7, 0.2, 1), border-color 0.3s, box-shadow 0.3s, background 0.3s, color 0.3s;
}
/* 悬停用与主题匹配的柔和半透明高亮，不用整块主色底（对齐归档页风格） */
.tag-item:hover {
  background: rgba(0, 113, 227, 0.07);
  border-color: rgba(0, 113, 227, 0.28);
  color: var(--color-primary);
  transform: translateY(-3px);
  text-decoration: none;
}
[data-theme='dark'] .tag-item:hover {
  background: rgba(255, 255, 255, 0.09);
  border-color: rgba(255, 255, 255, 0.22);
  color: #f5f5f7;
}
/* 全站彩带模式下 global 的 html.ribbons-global .glass:hover 会把 hover 背景强制成白色，
   这里提高特异性覆盖它，仍用柔和半透明高亮，避免白底白字或突兀蓝块 */
html.ribbons-global .tag-item:hover {
  background: rgba(0, 113, 227, 0.07);
  border-color: rgba(0, 113, 227, 0.28);
  color: var(--color-primary);
}
html.ribbons-global[data-theme='dark'] .tag-item:hover {
  background: rgba(255, 255, 255, 0.09);
  border-color: rgba(255, 255, 255, 0.22);
  color: #f5f5f7;
}
.tag-count {
  min-width: 24px;
  height: 22px;
  padding: 0 7px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-mono);
  font-size: 0.7rem;
  font-weight: 600;
  color: var(--color-primary);
  background: rgba(0, 113, 227, 0.1);
  transition: background 0.3s, color 0.3s;
}
.tag-item:hover .tag-count {
  color: var(--color-primary);
  background: rgba(0, 113, 227, 0.14);
}
[data-theme='dark'] .tag-item:hover .tag-count {
  color: #7cb6ff;
  background: rgba(124, 182, 255, 0.18);
}
.loading { text-align: center; color: var(--color-text-tertiary); padding: var(--spacing-2xl); }

[data-theme='dark'] .tag-count {
  color: #7cb6ff;
  background: rgba(124, 182, 255, 0.14);
}
</style>
