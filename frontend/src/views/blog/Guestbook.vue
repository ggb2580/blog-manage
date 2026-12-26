<template>
  <div class="page-container">
    <div class="page-head">
      <h1 class="page-title">留言板</h1>
      <p class="page-sub">随便聊聊，留下你的想法或建议（审核通过后公开展示）</p>
    </div>

    <div class="card">
      <h3 class="card-title">写一条留言</h3>
      <div class="form-row">
        <input v-model="form.authorName" class="form-input" placeholder="昵称 *" maxlength="20" />
        <input v-model="form.authorEmail" class="form-input" type="email" placeholder="邮箱（选填，用于回复通知）" maxlength="100" />
      </div>
      <textarea v-model="form.content" class="form-textarea" rows="4" maxlength="500" placeholder="想说点什么..."></textarea>
      <div class="form-actions">
        <button class="submit-btn" :disabled="!form.authorName.trim() || !form.content.trim() || submitting" @click="submit">
          {{ submitting ? '提交中...' : '提交留言' }}
        </button>
      </div>
    </div>

    <div class="card">
      <h3 class="card-title">留言列表 ({{ items.length }})</h3>
      <div v-if="items.length" class="message-list">
        <div v-for="m in items" :key="m.id" class="message-item">
          <div class="avatar">{{ m.authorName.charAt(0) }}</div>
          <div class="message-body">
            <div class="message-meta">
              <span class="author">{{ m.authorName }}</span>
              <span class="time">{{ formatDate(m.createdAt) }}</span>
            </div>
            <p class="content">{{ m.content }}</p>
            <div v-if="m.replyContent" class="admin-reply">
              <div class="admin-reply-head">
                <span class="admin-reply-badge">站长回复</span>
                <span v-if="m.repliedAt" class="admin-reply-time">{{ formatDate(m.repliedAt) }}</span>
              </div>
              <p class="admin-reply-text">{{ m.replyContent }}</p>
            </div>
          </div>
        </div>
      </div>
      <p v-else class="empty">还没有留言，来做第一个吧</p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getGuestbook, postGuestbook } from '../../api/interaction'
import { toast } from '../../composables/useToast'
import { formatDateTime } from '../../utils/datetime'

const items = ref([])
const submitting = ref(false)
const form = reactive({ authorName: '', authorEmail: '', content: '' })

function formatDate(v) {
  return v ? formatDateTime(v).slice(0, 10) : ''
}

async function load() {
  const res = await getGuestbook()
  if (res.code === 200) items.value = res.data || []
}

async function submit() {
  if (!form.authorName.trim() || !form.content.trim()) return
  submitting.value = true
  try {
    const res = await postGuestbook({
      authorName: form.authorName.trim(),
      authorEmail: form.authorEmail.trim(),
      content: form.content.trim()
    })
    if (res.code === 200) {
      form.content = ''
      toast.success('留言已提交', { description: '审核通过后将展示在留言板' })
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
.card {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border);
  border-radius: 16px;
  padding: 24px;
  margin-bottom: var(--spacing-lg);
}
.card-title { font-size: var(--font-size-base); font-weight: 600; color: var(--color-text-primary); margin: 0 0 16px; }
.form-row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; margin-bottom: 12px; }
.form-input, .form-textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 10px 14px;
  border: 1px solid var(--color-border);
  border-radius: 10px;
  background: var(--color-bg-secondary);
  color: var(--color-text-primary);
  font-size: var(--font-size-sm);
  outline: none;
}
.form-input:focus, .form-textarea:focus { border-color: var(--color-primary); }
.form-textarea { resize: vertical; line-height: 1.6; }
.form-actions { display: flex; justify-content: flex-end; margin-top: 12px; }
.submit-btn {
  padding: 9px 22px;
  border: none;
  border-radius: 10px;
  background: var(--color-primary);
  color: #fff;
  font-size: var(--font-size-sm);
  cursor: pointer;
}
.submit-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.admin-reply {
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--color-bg-secondary, rgba(0, 0, 0, 0.03));
  border-left: 3px solid var(--color-primary);
}
.admin-reply-head { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.admin-reply-badge { font-size: 12px; font-weight: 600; color: var(--color-primary); }
.admin-reply-time { font-size: 11.5px; color: var(--color-text-tertiary); }
.admin-reply-text { margin: 0; font-size: var(--font-size-sm); line-height: 1.6; color: var(--color-text-secondary); white-space: pre-wrap; }
.message-list { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 18px 24px; }
.message-item { display: flex; gap: 12px; }
.avatar {
  width: 36px; height: 36px; border-radius: 50%; flex-shrink: 0;
  background: var(--color-primary); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-weight: 600; font-size: var(--font-size-sm);
}
.message-body { flex: 1; min-width: 0; }
.message-meta { display: flex; align-items: baseline; gap: 10px; margin-bottom: 4px; }
.author { font-weight: 600; font-size: var(--font-size-sm); color: var(--color-text-primary); }
.time { font-size: var(--font-size-xs); color: var(--color-text-tertiary); }
.content { margin: 0; font-size: var(--font-size-sm); line-height: 1.7; color: var(--color-text-secondary); white-space: pre-wrap; }
.empty { text-align: center; color: var(--color-text-tertiary); font-size: var(--font-size-sm); padding: 24px 0; margin: 0; }
@media (max-width: 768px) {
  .form-row { grid-template-columns: 1fr; }
  .message-list { grid-template-columns: 1fr; }
}
</style>
