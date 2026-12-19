<template>
  <article class="article-card">
    <!-- 封面图（可选） -->
    <div v-if="article.coverImage" class="card-image">
      <img :src="article.coverImage" :alt="article.title" loading="lazy" />
    </div>
    <div class="card-body">
      <div v-if="article.categoryName" class="card-category">{{ article.categoryName }}</div>
      <h2 class="card-title">
        <router-link :to="`/articles/${article.id}`">{{ article.title }}</router-link>
      </h2>
      <p class="card-summary">{{ article.summary }}</p>
      <div class="card-footer">
        <span class="card-date">{{ article.createdAt?.substring(0, 10) }}</span>
        <span class="card-reading">{{ readingTime }} 分钟阅读</span>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { estimateReadingTime, stripMarkdown } from '../../utils/readingTime'

const props = defineProps({
  article: { type: Object, required: true }
})

const readingTime = computed(() => {
  return estimateReadingTime(stripMarkdown(props.article.summary || ''))
})
</script>

<style scoped>
.article-card {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-sm);
  transition: box-shadow var(--transition-fast), transform var(--transition-fast);
}
.article-card:hover {
  box-shadow: var(--shadow-lg);
  transform: translateY(-2px);
}

.card-image {
  width: 100%;
  max-height: 220px;
  overflow: hidden;
  background: var(--color-bg-elevated);
}
.card-image img {
  width: 100%;
  height: 220px;
  object-fit: cover;
  display: block;
  transition: transform 0.4s ease;
}
.article-card:hover .card-image img {
  transform: scale(1.03);
}

.card-body {
  padding: var(--spacing-lg) var(--spacing-xl);
}

.card-category {
  display: inline-block;
  font-size: var(--font-size-xs);
  font-weight: 500;
  color: var(--color-primary);
  letter-spacing: 0.03em;
  text-transform: uppercase;
  margin-bottom: var(--spacing-xs);
}

.card-title {
  font-size: var(--font-size-xl);
  font-weight: 600;
  line-height: 1.35;
  letter-spacing: -0.015em;
  margin-bottom: var(--spacing-sm);
}
.card-title a {
  color: var(--color-text-primary);
  text-decoration: none;
}
.card-title a:hover {
  color: var(--color-primary);
  text-decoration: none;
}

.card-summary {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  line-height: 1.65;
  margin-bottom: var(--spacing-md);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-footer {
  display: flex;
  gap: var(--spacing-md);
  color: var(--color-text-tertiary);
  font-size: var(--font-size-xs);
}
</style>
