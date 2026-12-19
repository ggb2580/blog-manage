<template>
  <div class="about-page">
    <div class="about-card">
      <div class="about-avatar">
        <img :src="avatarUrl" alt="avatar" @error="avatarError = true" v-if="!avatarError" />
        <span v-else class="avatar-fallback">{{ siteStore.siteTitle?.charAt(0) || 'B' }}</span>
      </div>
      <h1 class="about-title">{{ siteStore.siteTitle || '个人博客' }}</h1>
      <p class="about-desc">{{ siteStore.siteDescription || '分享技术与生活' }}</p>

      <div class="social-links" v-if="socialLinks.length > 0">
        <a v-for="link in socialLinks" :key="link.platform" :href="link.url" target="_blank" rel="noopener" class="social-link" :title="link.label">
          {{ link.label }}
        </a>
      </div>

      <div class="about-content markdown-body" v-if="renderedHTML" v-html="renderedHTML" />
      <p v-else class="about-empty">这里还没有内容，管理员可以在后台编辑。</p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { marked } from 'marked'
import { useSiteStore } from '../../stores/site'

const siteStore = useSiteStore()
const avatarError = ref(false)

const avatarUrl = computed(() => {
  return `https://api.dicebear.com/7.x/initials/svg?seed=${encodeURIComponent(siteStore.siteTitle || 'B')}&backgroundColor=0071e3`
})

const socialLinks = computed(() => {
  const raw = siteStore.aboutSocial
  if (!raw) return []
  try {
    const parsed = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(parsed) ? parsed : []
  } catch { return [] }
})

const renderedHTML = computed(() => {
  const content = siteStore.aboutContent
  if (!content) return ''
  return marked(content, { breaks: true })
})

onMounted(async () => {
  if (!siteStore.loaded) {
    await siteStore.fetchSettings()
  }
})
</script>

<style scoped>
.about-page {
  max-width: 800px;
  margin: 0 auto;
  padding: var(--spacing-2xl) 0;
}

.about-card {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border-light);
  padding: var(--spacing-2xl);
  text-align: center;
}

.about-avatar {
  width: 88px;
  height: 88px;
  border-radius: 50%;
  margin: 0 auto var(--spacing-lg);
  overflow: hidden;
  background: var(--color-bg-elevated);
  border: 3px solid var(--color-border-light);
}

.about-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 2rem;
  font-weight: 600;
  color: #fff;
  background: var(--color-primary);
}

.about-title {
  font-size: var(--font-size-2xl);
  font-weight: 700;
  color: var(--color-text-primary);
  margin-bottom: var(--spacing-sm);
}

.about-desc {
  font-size: var(--font-size-base);
  color: var(--color-text-tertiary);
  margin-bottom: var(--spacing-lg);
}

.social-links {
  display: flex;
  justify-content: center;
  gap: var(--spacing-sm);
  flex-wrap: wrap;
  margin-bottom: var(--spacing-xl);
}

.social-link {
  padding: 6px 16px;
  font-size: var(--font-size-sm);
  color: var(--color-primary);
  background: rgba(0, 113, 227, 0.08);
  border-radius: var(--radius-full);
  text-decoration: none;
  transition: background var(--transition-fast);
}

.social-link:hover {
  background: rgba(0, 113, 227, 0.15);
}

.about-content {
  text-align: left;
  padding-top: var(--spacing-lg);
  border-top: 1px solid var(--color-border);
}

.about-content :deep(h1),
.about-content :deep(h2),
.about-content :deep(h3) {
  margin-top: 1.5em;
  margin-bottom: 0.5em;
  color: var(--color-text-primary);
}

.about-content :deep(p) {
  margin-bottom: 1em;
  line-height: 1.8;
  color: var(--color-text-secondary);
}

.about-content :deep(code) {
  background: var(--color-bg-elevated);
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 0.9em;
}

.about-empty {
  color: var(--color-text-tertiary);
  font-size: var(--font-size-sm);
  padding: var(--spacing-xl) 0;
}
</style>
