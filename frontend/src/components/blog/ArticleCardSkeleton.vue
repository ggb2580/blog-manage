<template>
  <div class="skeleton-group" aria-hidden="true">
    <div v-for="i in count" :key="i" class="skeleton-card">
      <div class="skeleton-body">
        <div class="skeleton-line skeleton-tag skeleton-shimmer"></div>
        <div class="skeleton-line skeleton-title skeleton-shimmer"></div>
        <div class="skeleton-line skeleton-text skeleton-shimmer"></div>
        <div class="skeleton-line skeleton-text skeleton-shimmer"></div>
        <div class="skeleton-line skeleton-meta skeleton-shimmer"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  count: { type: Number, default: 1 }
})
</script>

<style scoped>
.skeleton-group {
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.skeleton-card {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}
.skeleton-body {
  padding: var(--spacing-lg) var(--spacing-xl);
}
.skeleton-line {
  border-radius: 6px;
  height: 14px;
  margin-bottom: 12px;
}
.skeleton-tag { width: 60px; height: 12px; margin-bottom: 16px; }
.skeleton-title { width: 65%; height: 24px; margin-bottom: 16px; }
.skeleton-text { width: 100%; }
.skeleton-text:last-of-type { width: 80%; }
.skeleton-meta { width: 45%; height: 12px; margin-top: 20px; margin-bottom: 0; }
.skeleton-shimmer {
  background: linear-gradient(
    90deg,
    var(--color-bg-elevated) 25%,
    var(--color-border) 50%,
    var(--color-bg-elevated) 75%
  );
  background-size: 200% 100%;
  animation: shimmer 1.4s ease-in-out infinite;
}
@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@media (prefers-reduced-motion: reduce) {
  .skeleton-shimmer { animation: none; }
}
</style>
