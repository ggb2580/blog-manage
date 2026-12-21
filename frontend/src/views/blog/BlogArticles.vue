<template>
  <div class="blog-articles">
    <div class="articles-header">
      <span class="articles-title-icon" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none" focusable="false">
          <path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H19a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1H6.5A2.5 2.5 0 0 0 4 21.5V5.5Z" />
          <path d="M4 18.5A2.5 2.5 0 0 1 6.5 16H20" />
          <path d="M8 7h8M8 10h6" />
        </svg>
      </span>
      <h2>全部文章</h2>
      <span class="articles-count" v-if="!loading">共 {{ total }} 篇</span>
    </div>

    <template v-if="loading">
      <ArticleCardSkeleton v-if="showSkeleton" :count="3" />
    </template>

    <template v-else-if="articles.length > 0">
      <ArticleCard v-for="item in articles" :key="item.id" :article="item" />
      <div v-if="total > pageSize" class="pagination-wrap">
        <el-pagination
          v-model:current-page="current"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          @current-change="loadArticles"
        />
      </div>
    </template>

    <el-empty v-else description="暂无文章" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import ArticleCard from '../../components/blog/ArticleCard.vue'
import ArticleCardSkeleton from '../../components/blog/ArticleCardSkeleton.vue'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { peekArticles, getArticlesCached } from '../../api/content'

const current = ref(1)
const pageSize = ref(10)
// 命中预取缓存时首帧直接渲染完整列表；未命中才进入加载态
const initial = peekArticles({ page: 1, size: 10 })
const articles = ref(initial?.records || [])
const total = ref(initial?.total || 0)
const loading = ref(!initial)
// 接口很快返回时不显示骨架，避免灰条一闪而过
const showSkeleton = useDelayedShow(loading)

async function loadArticles() {
  const params = { page: current.value, size: pageSize.value }
  const cached = peekArticles(params)
  if (cached) {
    articles.value = cached.records || []
    total.value = cached.total || 0
    loading.value = false
    return
  }
  // 首次进入且无缓存时才展示加载占位；翻页时保留当前列表直到新数据返回，避免内容闪空
  if (!articles.value.length) loading.value = true
  try {
    const res = await getArticlesCached(params)
    if (res.code === 200) {
      articles.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadArticles)
</script>

<style scoped>
.blog-articles {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.articles-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 4px;
}
.articles-title-icon {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 11px;
  color: #fff;
  background: linear-gradient(135deg, #4f8dff, #7c5cff);
  box-shadow: 0 6px 16px -6px rgba(80, 110, 255, 0.6);
}
.articles-title-icon svg {
  width: 22px;
  height: 22px;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.articles-header h2 {
  font-size: 1.5rem;
  font-weight: 700;
  color: #1d1d1f;
  letter-spacing: -0.02em;
}
.articles-count {
  font-size: 0.85rem;
  color: rgba(0,0,0,0.4);
}

.loading {
  text-align: center;
  padding: 60px 0;
  color: rgba(0,0,0,0.4);
}

.pagination-wrap {
  text-align: center;
  margin-top: 8px;
}

/* Dark mode */
[data-theme='dark'] .articles-header h2 { color: #f5f5f7; }
[data-theme='dark'] .articles-count { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .loading { color: rgba(255,255,255,0.4); }
</style>
