<template>
  <section class="comment-section">
    <h3 class="comment-heading">评论 ({{ total }})</h3>

    <!-- 评论列表 -->
    <div v-if="comments.length > 0" class="comment-list">
      <div v-for="c in comments" :key="c.id" class="comment-item">
        <div class="comment-avatar" :class="{ 'is-admin': c.isAdmin }">{{ c.authorName.charAt(0) }}</div>
        <div class="comment-body">
          <div class="comment-author">{{ c.authorName }}<span v-if="c.isAdmin" class="admin-badge">站长</span></div>
          <div class="comment-text">{{ c.content }}</div>
          <div class="comment-actions">
            <span class="comment-time">{{ c.createdAt?.substring(0, 10) }}</span>
            <button class="reply-btn" @click="replyTo(c)">回复</button>
          </div>
          <!-- 子回复 -->
          <div v-if="c.replies && c.replies.length > 0" class="replies">
            <div v-for="r in c.replies" :key="r.id" class="comment-item reply-item">
              <div class="comment-avatar small" :class="{ 'is-admin': r.isAdmin }">{{ r.authorName.charAt(0) }}</div>
              <div class="comment-body">
                <div class="comment-author">{{ r.authorName }}<span v-if="r.isAdmin" class="admin-badge">站长</span></div>
                <div class="comment-text">{{ r.content }}</div>
                <div class="comment-actions">
                  <span class="comment-time">{{ r.createdAt?.substring(0, 10) }}</span>
                  <button class="reply-btn" @click="replyTo(r, c.id)">回复</button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
    <p v-else class="no-comments">暂无评论，来写第一条吧</p>

    <!-- 评论表单 -->
    <div class="comment-form">
      <h4 class="form-title">{{ replyTarget ? '回复 ' + replyTarget.authorName : '发表评论' }}</h4>
      <div class="form-row">
        <input v-model="form.authorName" class="form-input" placeholder="昵称 *" maxlength="20" />
        <input v-model="form.authorEmail" class="form-input" type="email" placeholder="邮箱（选填）" maxlength="100" />
      </div>
      <textarea v-model="form.content" class="form-textarea" :placeholder="replyTarget ? `回复 ${replyTarget.authorName}...` : '写下你的想法...'" rows="4" maxlength="500"></textarea>
      <div class="form-actions">
        <button v-if="replyTarget" class="cancel-btn" @click="cancelReply">取消回复</button>
        <button class="submit-btn" :disabled="!form.authorName || !form.content || submitting" @click="submitComment">
          {{ submitting ? '提交中...' : '发表评论' }}
        </button>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { toast } from '../../composables/useToast'
import { getComments, createComment } from '../../api/comment'

const props = defineProps({
  articleId: { type: [Number, String], required: true }
})

const comments = ref([])
const total = ref(0)
const submitting = ref(false)
const replyTarget = ref(null)
const replyRootId = ref(null)

const form = reactive({
  authorName: '',
  authorEmail: '',
  content: ''
})

async function loadComments() {
  const res = await getComments(props.articleId)
  if (res.code === 200) {
    comments.value = res.data || []
    total.value = comments.value.reduce((sum, c) => sum + 1 + (c.replies?.length || 0), 0)
  }
}

function replyTo(c, rootId = null) {
  replyTarget.value = c
  replyRootId.value = rootId
}

function cancelReply() {
  replyTarget.value = null
  replyRootId.value = null
}

async function submitComment() {
  if (!form.authorName.trim() || !form.content.trim()) return
  submitting.value = true
  try {
    const target = replyTarget.value
    const content = form.content.trim()
    const data = {
      authorName: form.authorName.trim(),
      authorEmail: form.authorEmail.trim(),
      content: target && replyRootId.value && !content.startsWith('@')
        ? `@${target.authorName} ${content}`
        : content,
      parentId: replyRootId.value || target?.id || null
    }
    const res = await createComment(props.articleId, data)
    if (res.code === 200) {
      form.content = ''
      replyTarget.value = null
      replyRootId.value = null
      toast.success('评论已提交，审核通过后显示')
      await loadComments()
    }
  } finally {
    submitting.value = false
  }
}

onMounted(loadComments)
</script>

<style scoped>
.comment-section {
  margin-top: var(--spacing-2xl);
  padding-top: var(--spacing-xl);
  border-top: 1px solid var(--color-border);
}
.comment-heading {
  font-size: var(--font-size-lg);
  font-weight: 600;
  margin-bottom: var(--spacing-lg);
  color: var(--color-text-primary);
}
.no-comments {
  color: var(--color-text-tertiary);
  font-size: var(--font-size-sm);
  padding: var(--spacing-xl) 0;
  text-align: center;
}

/* 评论列表 */
.comment-list { margin-bottom: var(--spacing-xl); }
.comment-item {
  display: flex;
  gap: 12px;
  margin-bottom: var(--spacing-md);
}
.comment-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: var(--color-primary);
  color: #fff;
  font-size: var(--font-size-sm);
  font-weight: 500;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.comment-avatar.small { width: 28px; height: 28px; font-size: var(--font-size-xs); }
.comment-avatar.is-admin { background: var(--color-text-primary); color: var(--color-bg-card); }
.admin-badge {
  display: inline-flex;
  align-items: center;
  height: 18px;
  margin-left: 6px;
  padding: 0 5px;
  border-radius: 4px;
  font-size: 10.5px;
  font-weight: 600;
  vertical-align: 1px;
  color: var(--color-bg-card);
  background: var(--color-text-primary);
}
.comment-body { flex: 1; min-width: 0; }
.comment-author {
  font-size: var(--font-size-sm);
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 2px;
}
.comment-text {
  font-size: var(--font-size-sm);
  line-height: 1.6;
  color: var(--color-text-secondary);
  margin-bottom: 4px;
}
.comment-actions {
  display: flex;
  gap: var(--spacing-md);
  align-items: center;
}
.comment-time {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}
.reply-btn {
  font-size: var(--font-size-xs);
  color: var(--color-primary);
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
}
.reply-btn:hover { opacity: 0.7; }
.replies {
  margin-top: var(--spacing-sm);
  padding-left: var(--spacing-md);
  border-left: 2px solid var(--color-border);
}
.reply-item { margin-bottom: var(--spacing-sm); }

/* 表单 */
.comment-form {
  background: var(--color-bg-elevated);
  border-radius: var(--radius-md);
  padding: var(--spacing-lg);
}
.form-title {
  font-size: var(--font-size-sm);
  font-weight: 500;
  margin-bottom: var(--spacing-md);
  color: var(--color-text-primary);
}
.form-row {
  display: flex;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-sm);
}
.form-input {
  flex: 1;
  min-width: 0;
  padding: 8px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  font-size: var(--font-size-sm);
  background: var(--color-bg-card);
  color: var(--color-text-primary);
  outline: none;
  transition: border-color 0.2s;
}
.form-input:focus { border-color: var(--color-primary); }
.form-textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  font-size: var(--font-size-sm);
  font-family: var(--font-family);
  background: var(--color-bg-card);
  color: var(--color-text-primary);
  resize: vertical;
  outline: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
}
.form-textarea:focus { border-color: var(--color-primary); }
.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--spacing-sm);
  margin-top: var(--spacing-sm);
}
.cancel-btn {
  padding: 7px 16px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  background: var(--color-bg-card);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  cursor: pointer;
}
.submit-btn {
  padding: 7px 20px;
  border: none;
  border-radius: var(--radius-sm);
  background: var(--color-primary);
  color: #fff;
  font-size: var(--font-size-sm);
  cursor: pointer;
  transition: opacity 0.2s;
}
.submit-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.submit-btn:hover:not(:disabled) { opacity: 0.9; }
@media (max-width: 768px) {
  .form-row { flex-direction: column; }
}
</style>
