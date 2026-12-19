<template>
  <aside v-if="headings.length > 0" class="article-toc">
    <div class="toc-title">目录</div>
    <nav class="toc-nav">
      <a
        v-for="(h, i) in headings"
        :key="i"
        :href="`#${h.id}`"
        :class="['toc-item', `toc-h${h.level}`, { active: activeId === h.id }]"
        @click.prevent="scrollTo(h.id)"
      >{{ h.text }}</a>
    </nav>
  </aside>
</template>

<script setup>
import { ref, watch, onBeforeUnmount } from 'vue'

const props = defineProps({
  headings: { type: Array, default: () => [] }
})

const activeId = ref('')
let observer = null

function scrollTo(id) {
  const el = document.getElementById(id)
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    activeId.value = id
  }
}

function startObserve() {
  if (observer) observer.disconnect()
  observer = new IntersectionObserver(
    (entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          activeId.value = entry.target.id
        }
      }
    },
    { rootMargin: '-80px 0px -70% 0px' }
  )
  for (const h of props.headings) {
    const el = document.getElementById(h.id)
    if (el) observer.observe(el)
  }
}

watch(() => props.headings, () => {
  if (props.headings.length > 0) {
    activeId.value = props.headings[0].id
    setTimeout(startObserve, 100)
  }
}, { immediate: true })

onBeforeUnmount(() => {
  if (observer) observer.disconnect()
})
</script>

<style scoped>
.article-toc {
  position: fixed;
  top: 100px;
  right: max(calc((100vw - 1080px) / 2 - 260px), 16px);
  width: 200px;
  max-height: calc(100vh - 140px);
  overflow-y: auto;
  z-index: 50;
}
.toc-title {
  font-size: var(--font-size-xs);
  font-weight: 600;
  color: var(--color-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.05em;
  margin-bottom: var(--spacing-sm);
}
.toc-nav {
  border-left: 1px solid var(--color-border);
}
.toc-item {
  display: block;
  font-size: var(--font-size-sm);
  line-height: 1.4;
  padding: 5px 0 5px var(--spacing-md);
  color: var(--color-text-tertiary);
  text-decoration: none;
  border-left: 1px solid transparent;
  margin-left: -1px;
  transition: color 0.15s, border-color 0.15s;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.toc-item:hover {
  color: var(--color-text-secondary);
  text-decoration: none;
}
.toc-item.active {
  color: var(--color-primary);
  border-left-color: var(--color-primary);
  font-weight: 500;
}
.toc-h2 { padding-left: var(--spacing-md); }
.toc-h3 { padding-left: calc(var(--spacing-md) * 2); }

@media (max-width: 1360px) {
  .article-toc { display: none; }
}
</style>
