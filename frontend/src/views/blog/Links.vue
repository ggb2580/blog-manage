<template>
  <div class="page-container">
    <div class="page-head">
      <h1 class="page-title">友情链接</h1>
      <p class="page-sub">与同好互通有无，欢迎交换友链</p>
    </div>

    <div v-if="links.length" class="link-grid">
      <a v-for="link in links" :key="link.id" :href="link.url" target="_blank" rel="noopener noreferrer" class="link-card">
        <div class="link-name">{{ link.name }}</div>
        <div v-if="link.description" class="link-desc">{{ link.description }}</div>
        <div class="link-url">{{ link.url }}</div>
      </a>
    </div>
    <p v-else class="empty-card">还没有友链，欢迎申请第一个</p>

    <div class="card">
      <h3 class="card-title">申请友链</h3>
      <div class="form-row">
        <input v-model="form.name" class="form-input" placeholder="站点名称 *" maxlength="50" />
        <input v-model="form.url" class="form-input" placeholder="站点地址 https://... *" maxlength="255" />
      </div>
      <input v-model="form.description" class="form-input" placeholder="站点简介（选填）" maxlength="200" />
      <div class="form-actions">
        <button class="submit-btn" :disabled="!form.name.trim() || !form.url.trim() || submitting" @click="submit">
          {{ submitting ? '提交中...' : '提交申请' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { toast } from '../../composables/useToast'
import { getFriendLinks, applyFriendLink } from '../../api/interaction'

const links = ref([])
const submitting = ref(false)
const form = reactive({ name: '', url: '', description: '' })

async function load() {
  const res = await getFriendLinks()
  if (res.code === 200) links.value = res.data || []
}

async function submit() {
  if (!form.name.trim() || !form.url.trim()) return
  submitting.value = true
  try {
    const res = await applyFriendLink({
      name: form.name.trim(),
      url: form.url.trim(),
      description: form.description.trim()
    })
    if (res.code === 200) {
      form.name = ''
      form.url = ''
      form.description = ''
      toast.success('申请已提交，审核通过后展示')
    }
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
/* 在 flex-column 的 .main-content 内不能用 margin:0 auto + max-width，
   否则 flex item 会按内容宽度收缩成窄条；显式 width:100% 与其他前台页面同宽 */
.page-container { width: 100%; max-width: 1152px; margin: 0 auto; padding: var(--spacing-xl) 0 0; }
.page-head { margin-bottom: var(--spacing-lg); }
.page-title { font-size: var(--font-size-2xl); font-weight: 600; color: var(--color-text-primary); margin: 0 0 6px; }
.page-sub { font-size: var(--font-size-sm); color: var(--color-text-tertiary); margin: 0; }
.link-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 16px; margin-bottom: var(--spacing-lg); }
.link-card {
  display: block; padding: 18px; border-radius: 14px;
  border: 1px solid var(--color-border);
  background: var(--color-bg-card);
  text-decoration: none; transition: transform .18s, border-color .18s;
}
.link-card:hover { transform: translateY(-2px); border-color: var(--color-primary); }
.link-name { font-size: var(--font-size-base); font-weight: 600; color: var(--color-text-primary); margin-bottom: 6px; }
.link-desc { font-size: var(--font-size-xs); color: var(--color-text-secondary); line-height: 1.6; margin-bottom: 8px; }
.link-url { font-size: var(--font-size-xs); color: var(--color-text-tertiary); word-break: break-all; }
.empty-card { text-align: center; padding: 32px; border: 1px dashed var(--color-border); border-radius: 14px; color: var(--color-text-tertiary); font-size: var(--font-size-sm); }
.card { background: var(--color-bg-card); border: 1px solid var(--color-border); border-radius: 16px; padding: 24px; }
.card-title { font-size: var(--font-size-base); font-weight: 600; color: var(--color-text-primary); margin: 0 0 16px; }
.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.form-input {
  width: 100%; box-sizing: border-box; padding: 10px 14px; margin-bottom: 12px;
  border: 1px solid var(--color-border); border-radius: 10px;
  background: var(--color-bg-secondary); color: var(--color-text-primary);
  font-size: var(--font-size-sm); outline: none;
}
.form-row .form-input { margin-bottom: 0; }
.form-input:focus { border-color: var(--color-primary); }
.form-actions { display: flex; justify-content: flex-end; margin-top: 12px; }
.submit-btn {
  padding: 9px 22px; border: none; border-radius: 10px;
  background: var(--color-primary); color: #fff; font-size: var(--font-size-sm); cursor: pointer;
}
.submit-btn:disabled { opacity: 0.5; cursor: not-allowed; }
@media (max-width: 768px) { .form-row { grid-template-columns: 1fr; } }
</style>
