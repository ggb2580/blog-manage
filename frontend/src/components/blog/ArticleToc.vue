<template>
  <aside v-if="headings.length > 0" class="article-toc glass">
    <div class="toc-title">
      <svg class="toc-icon" viewBox="0 0 1024 1024" width="16" height="16" aria-hidden="true">
        <path fill="currentColor" d="M640 192H224c-17.7 0-32-14.3-32-32s14.3-32 32-32h416c17.7 0 32 14.3 32 32s-14.3 32-32 32zM960 544H224c-17.7 0-32-14.3-32-32s14.3-32 32-32h736c0 17.7-14.3 32-32 32zM640 896H224c-17.7 0-32-14.3-32-32s14.3-32 32-32h416c17.7 0 32 14.3 32 32s-14.3 32-32 32zM96 192H64c-17.7 0-32-14.3-32-32s14.3-32 32-32h32c17.7 0 32 14.3 32 32s-14.3 32-32 32zM96 544H64c-17.7 0-32-14.3-32-32s14.3-32 32-32h32c17.7 0 32 14.3 32 32s-14.3 32-32 32zM96 896H64c-17.7 0-32-14.3-32-32s14.3-32 32-32h32c17.7 0 32 14.3 32 32s-14.3 32-32 32z"/>
      </svg>
      <span>导航目录</span>
      <i class="toc-line"></i>
    </div>
    <nav class="toc-nav">
      <a
        v-for="(h, i) in headings"
        :key="i"
        :href="`#${h.id}`"
        :class="['toc-item', `toc-h${h.level}`, { active: activeId === h.id }]"
        :title="h.text"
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
    const top = el.getBoundingClientRect().top + window.scrollY - 80
    window.scrollTo({ top, behavior: 'smooth' })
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
/* 文档流内的目录卡片，sticky 定位由父级 .detail-side 提供（对齐参考站） */
.article-toc {
  width: 100%;
  max-height: calc(100vh - 120px);
  overflow-y: auto;
  border-radius: var(--radius-lg);
  padding: 18px 16px 14px;
  box-sizing: border-box;
}

.toc-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.9rem;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 14px;
}
.toc-icon {
  color: var(--color-primary);
  flex-shrink: 0;
}
.toc-line {
  flex: 1;
  height: 1px;
  background: var(--color-border-light);
  margin-left: 4px;
}

.toc-nav {
  border-left: 1px solid var(--color-border);
}
.toc-item {
  display: block;
  font-size: 0.8125rem;
  line-height: 1.5;
  padding: 6px 0 6px var(--spacing-md);
  color: var(--color-text-tertiary);
  text-decoration: none;
  border-left: 2px solid transparent;
  margin-left: -1px;
  transition: color 0.15s, border-color 0.15s;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.toc-item:hover {
  color: var(--color-primary);
  text-decoration: none;
}
.toc-item.active {
  color: var(--color-primary);
  border-left-color: var(--color-primary);
  font-weight: 600;
}
.toc-h2 { padding-left: var(--spacing-md); }
.toc-h3 { padding-left: calc(var(--spacing-md) * 2); }

/* 滚动条细化 */
.article-toc::-webkit-scrollbar { width: 4px; }
.article-toc::-webkit-scrollbar-thumb { background: var(--color-border); border-radius: 4px; }
</style>
