<template>
  <div class="discover-grid">
    <!-- 热门文章 -->
    <div class="widget-card glass">
      <div class="widget-head">
        <span class="widget-title">🔥 热门文章</span>
        <button v-if="popular.length" class="widget-action" type="button" @click="openRandom">随机一篇</button>
      </div>
      <div v-if="popular.length" class="widget-list">
        <router-link v-for="(a, idx) in popular" :key="a.id" :to="articlePath(a)" class="popular-item">
          <span class="popular-rank" :class="{ top: idx < 3 }">{{ idx + 1 }}</span>
          <span class="popular-title">{{ a.title }}</span>
          <span class="popular-views">{{ a.viewCount }}</span>
        </router-link>
      </div>
      <p v-else-if="!loading" class="widget-empty">暂无热门文章</p>
      <div v-else class="widget-skeleton">加载中...</div>
    </div>

    <!-- 标签云 -->
    <div class="widget-card glass">
      <div class="widget-head">
        <span class="widget-title">🏷️ 标签云</span>
        <router-link to="/tags" class="widget-action">全部</router-link>
      </div>
      <div v-if="tags.length" class="tag-cloud">
        <router-link v-for="t in tags" :key="t.id" :to="`/tags/${t.slug}`" class="tag-chip">{{ t.name }}</router-link>
      </div>
      <p v-else class="widget-empty">暂无标签</p>
    </div>

    <!-- 友情链接 -->
    <div class="widget-card glass">
      <div class="widget-head">
        <span class="widget-title">🔗 友情链接</span>
        <router-link to="/links" class="widget-action">申请友链</router-link>
      </div>
      <div v-if="links.length" class="link-list">
        <a v-for="l in links" :key="l.id" :href="l.url" target="_blank" rel="noopener noreferrer" class="link-item">
          <span class="link-name">{{ l.name }}</span>
          <span v-if="l.description" class="link-desc">{{ l.description }}</span>
        </a>
      </div>
      <p v-else class="widget-empty">还没有友链，去申请一个吧</p>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '../../api/request'
import { getTagsCached, peekTags } from '../../api/content'
import { getFriendLinks } from '../../api/interaction'
import { articlePath } from '../../utils/articlePath'

const popular = ref([])
const tags = ref(peekTags() || [])
const links = ref([])
const loading = ref(true)

function openRandom() {
  if (!popular.value.length) return
  const pick = popular.value[Math.floor(Math.random() * popular.value.length)]
  window.location.href = articlePath(pick)
}

onMounted(async () => {
  try {
    const [popRes, tagRes, linkRes] = await Promise.allSettled([
      request.get('/api/articles/popular', { params: { limit: 5 } }),
      getTagsCached(),
      getFriendLinks()
    ])
    if (popRes.status === 'fulfilled' && popRes.value.code === 200) popular.value = popRes.value.data || []
    if (tagRes.status === 'fulfilled' && tagRes.value.code === 200) tags.value = tagRes.value.data || []
    if (linkRes.status === 'fulfilled' && linkRes.value.code === 200) links.value = linkRes.value.data || []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.discover-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-top: var(--spacing-lg);
}
.widget-card {
  border-radius: 16px;
  padding: 18px 20px;
  min-height: 180px;
  display: flex;
  flex-direction: column;
}
.widget-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.widget-title {
  font-size: var(--font-size-sm);
  font-weight: 600;
  color: var(--color-text-primary);
}
.widget-action {
  font-size: var(--font-size-xs);
  color: var(--color-primary);
  background: none;
  border: none;
  text-decoration: none;
  cursor: pointer;
  padding: 0;
}
.widget-action:hover { opacity: 0.75; }
.widget-list { display: flex; flex-direction: column; gap: 9px; }
.popular-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-size-xs);
  color: var(--color-text-secondary);
  text-decoration: none;
}
.popular-item:hover .popular-title { color: var(--color-primary); }
.popular-rank {
  width: 18px; height: 18px; border-radius: 5px; flex-shrink: 0;
  background: var(--color-bg-secondary); color: var(--color-text-tertiary);
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 11px; font-weight: 600;
}
.popular-rank.top { background: var(--color-primary); color: #fff; }
.popular-title { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.popular-views { color: var(--color-text-tertiary); font-variant-numeric: tabular-nums; }
.tag-cloud { display: flex; flex-wrap: wrap; gap: 8px; }
.tag-chip {
  padding: 4px 11px; border-radius: 999px;
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  color: var(--color-text-secondary);
  font-size: var(--font-size-xs);
  text-decoration: none;
}
.tag-chip:hover { border-color: var(--color-primary); color: var(--color-primary); }
.link-list { display: flex; flex-direction: column; gap: 10px; }
.link-item { text-decoration: none; display: flex; flex-direction: column; gap: 2px; }
.link-name { font-size: var(--font-size-xs); font-weight: 600; color: var(--color-text-primary); }
.link-item:hover .link-name { color: var(--color-primary); }
.link-desc { font-size: 11px; color: var(--color-text-tertiary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.widget-empty { color: var(--color-text-tertiary); font-size: var(--font-size-xs); margin: auto 0; text-align: center; }
.widget-skeleton { color: var(--color-text-tertiary); font-size: var(--font-size-xs); margin: auto 0; text-align: center; }
@media (max-width: 900px) { .discover-grid { grid-template-columns: 1fr; } }
</style>
