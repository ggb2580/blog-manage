<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">评论管理</h2>
        <p class="page-sub">共 {{ total }} 条评论 · 审核读者评论，或以站长身份回复</p>
      </div>
      <div class="head-filters">
        <el-input
          v-model="keyword"
          size="small"
          clearable
          placeholder="搜索评论内容 / 作者"
          class="cm-search"
          @keyup.enter="applyFilter"
          @clear="applyFilter"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-radio-group v-model="statusFilter" size="small" @change="applyFilter">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="pending">待审核</el-radio-button>
          <el-radio-button value="approved">已通过</el-radio-button>
          <el-radio-button value="rejected">已拒绝</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div v-if="selectedIds.length" class="batch-bar">
      <span class="batch-count">已选 {{ selectedIds.length }} 条</span>
      <div class="batch-btns">
        <el-button size="small" :loading="batchBusy === 'approve'" :disabled="!!batchBusy" @click="handleBatch('approve')">批量通过</el-button>
        <el-button size="small" :loading="batchBusy === 'reject'" :disabled="!!batchBusy" @click="handleBatch('reject')">批量拒绝</el-button>
        <el-button size="small" type="danger" plain :loading="batchBusy === 'delete'" :disabled="!!batchBusy" @click="handleBatch('delete')">批量删除</el-button>
        <el-button size="small" text :disabled="!!batchBusy" @click="selectedIds = []">取消选择</el-button>
      </div>
    </div>

    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="comments"
        :loading="showLoading"
        :selectable="true"
        :selected-keys="selectedIds"
        :empty-text="hasFilter ? '没有匹配的评论' : '还没有评论'"
        storage-key="admin.comments"
        @update:selected-keys="selectedIds = $event"
      >
        <template #toolbar-left>
          <el-input
            v-model="articleIdFilter"
            size="small"
            clearable
            placeholder="按文章 ID 筛选"
            class="cm-article-id"
            @keyup.enter="applyFilter"
            @clear="applyFilter"
          />
          <el-button v-if="hasFilter" size="small" text @click="resetFilters">重置筛选</el-button>
          <span class="toolbar-hint">支持跨页勾选，批量审核或删除</span>
        </template>

        <template #cell-articleTitle="{ row }">
          <span class="article-link cell-nowrap" :title="row.articleTitle" @click="goArticle(row)">
            {{ row.articleTitle || `#${row.articleId}` }}
          </span>
        </template>

        <template #cell-authorName="{ row }">
          <span class="author-cell">
            <span class="author-dot" :class="{ 'is-admin': row.isAdmin }">{{ (row.authorName || '?').charAt(0) }}</span>
            <span class="cell-nowrap">{{ row.authorName }}</span>
          </span>
        </template>

        <template #cell-content="{ row }">
          <div class="content-cell" :title="row.content">
            <el-tag v-if="row.isAdmin" size="small" effect="plain" class="flag-tag">站长</el-tag>
            <el-tag v-else-if="row.parentId" size="small" type="info" class="flag-tag">回复</el-tag>
            <span class="content-text">{{ row.content }}</span>
          </div>
        </template>

        <template #cell-status="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>

        <template #cell-createdAt="{ row }">
          <span class="time-cell">{{ formatDateTime(row.createdAt, { seconds: false }) }}</span>
        </template>

        <template #cell-actions="{ row }">
          <div class="row-actions">
            <el-button size="small" @click="openReply(row)">回复</el-button>
            <el-button v-if="row.status === 'pending'" size="small" type="success" plain :loading="rowBusy === row.id + ':approve'" :disabled="!!rowBusy" @click="handleApprove(row)">通过</el-button>
            <el-button v-if="row.status === 'pending'" size="small" :loading="rowBusy === row.id + ':reject'" :disabled="!!rowBusy" @click="handleReject(row)">拒绝</el-button>
            <el-button size="small" type="danger" plain :loading="rowBusy === row.id + ':delete'" :disabled="!!rowBusy" @click="handleDelete(row)">删除</el-button>
          </div>
        </template>
      </AdminTable>
    </div>

    <AdminPagination
      v-model:page="page"
      v-model:size="size"
      :total="total"
      :page-sizes="[10, 20, 50]"
      @change="load"
    />

    <el-dialog v-model="replyVisible" title="站长回复" width="500px" append-to-body>
      <div v-if="replyTarget" class="reply-quote">
        <div class="reply-quote-meta">
          <span class="reply-quote-name">{{ replyTarget.authorName }}</span>
          <span class="reply-quote-time">{{ formatDateTime(replyTarget.createdAt, { seconds: false }) }}</span>
        </div>
        <div class="reply-quote-content">{{ replyTarget.content }}</div>
      </div>
      <el-input
        v-model="replyText"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        resize="none"
        placeholder="以「站长」身份回复，提交后直接展示在文章评论区"
      />
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="replying" :disabled="!replyText.trim()" @click="submitReply">发布回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { useDebouncedRef } from '../../composables/useDebouncedRef'
import { ref, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { toast } from '../../composables/useToast'
import { Search } from '@element-plus/icons-vue'
import { approveComment, rejectComment, deleteComment, batchComments, replyComment } from '../../api/comment'
import { peekAdminComments, getAdminCommentsCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { useRouter } from 'vue-router'
import { articlePath } from '../../utils/articlePath'
import { formatDateTime } from '../../utils/datetime'
import AdminTable from '../../components/common/AdminTable.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'

const router = useRouter()
// 路由守卫/菜单悬停已预取评论数据时用缓存首帧直接渲染
const cached = peekAdminComments({ page: 1, size: 20 })
const comments = ref(cached?.records || [])
const loading = ref(!cached)
const showLoading = useDelayedShow(computed(() => loading.value))
const page = ref(1)
const size = ref(20)
const total = ref(cached?.total || 0)
const statusFilter = ref('')
const { value: keyword, cancel: cancelKeywordDebounce } = useDebouncedRef('', 350, () => applyFilter())
const articleIdFilter = ref('')
const selectedIds = ref([])
const rowBusy = ref(null)
const batchBusy = ref('')
const hasFilter = computed(() => !!(keyword.value.trim() || statusFilter.value || articleIdFilter.value.trim()))

const columns = [
  { key: 'articleTitle', label: '文章', minWidth: 150 },
  { key: 'authorName', label: '作者', width: 108 },
  { key: 'content', label: '评论内容', minWidth: 220 },
  { key: 'status', label: '状态', width: 84 },
  { key: 'createdAt', label: '时间', width: 140 },
  { key: 'actions', label: '操作', width: 196, hideable: false, align: 'right', sticky: true }
]

const replyVisible = ref(false)
const replyTarget = ref(null)
const replyText = ref('')
const replying = ref(false)

function statusType(s) {
  return s === 'approved' ? 'success' : s === 'rejected' ? 'danger' : 'warning'
}
function statusLabel(s) {
  return s === 'approved' ? '已通过' : s === 'rejected' ? '已拒绝' : '待审核'
}

function applyFilter() {
  cancelKeywordDebounce()
  page.value = 1
  selectedIds.value = []
  load()
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = ''
  articleIdFilter.value = ''
  applyFilter()
}

async function load() {
  const params = { page: page.value, size: size.value }
  if (statusFilter.value) params.status = statusFilter.value
  if (keyword.value.trim()) params.keyword = keyword.value.trim()
  const articleId = Number(articleIdFilter.value)
  if (articleIdFilter.value.trim() && Number.isInteger(articleId) && articleId > 0) params.articleId = articleId
  const hit = peekAdminComments(params)
  if (hit) {
    comments.value = hit.records || []
    total.value = hit.total || 0
    return
  }
  loading.value = true
  let fallbackPage = 0
  try {
    const res = await getAdminCommentsCached(params)
    if (res.code === 200) {
      comments.value = res.data.records || []
      total.value = res.data.total || 0
      // 删除/筛掉当前页最后一条后自动回退到上一页，避免停留在空页
      if (!comments.value.length && total.value > 0 && page.value > 1) fallbackPage = page.value - 1
    }
  } catch {
    /* 请求失败已由拦截器统一提示，这里避免未捕获的 Promise 异常 */
  } finally { loading.value = false }
  if (fallbackPage) { page.value = fallbackPage; load() }
}

function goArticle(row) {
  window.open(articlePath(row), '_blank', 'noopener,noreferrer')
}

function openReply(row) {
  replyTarget.value = row
  replyText.value = ''
  replyVisible.value = true
}

async function submitReply() {
  const text = replyText.value.trim()
  if (!text || replying.value) return
  replying.value = true
  try {
    const res = await replyComment(replyTarget.value.id, text)
    if (res.code === 200) {
      toast.success('回复已发布', { description: '前台文章评论区已展示站长回复' })
      replyVisible.value = false
      replyText.value = ''
      load()
    }
  } catch {
    /* 敏感词拦截或网络失败由拦截器统一提示，避免未捕获异常 */
  } finally {
    replying.value = false
  }
}

async function handleApprove(row) {
  if (rowBusy.value || batchBusy.value) return
  rowBusy.value = row.id + ':approve'
  try {
    await approveComment(row.id)
    toast.success('评论已通过')
    load()
  } catch {
    /* 失败提示由请求拦截器统一处理 */
  } finally { rowBusy.value = null }
}

async function handleReject(row) {
  if (rowBusy.value || batchBusy.value) return
  rowBusy.value = row.id + ':reject'
  try {
    await rejectComment(row.id)
    toast.success('评论已拒绝')
    load()
  } catch {
    /* 失败提示由请求拦截器统一处理 */
  } finally { rowBusy.value = null }
}

async function handleDelete(row) {
  if (rowBusy.value || batchBusy.value) return
  try {
    await ElMessageBox.confirm(`确定删除「${row.authorName}」的评论？`, '提示', { type: 'warning' })
  } catch { return }
  rowBusy.value = row.id + ':delete'
  try {
    await deleteComment(row.id)
    toast.success('评论已删除')
    selectedIds.value = selectedIds.value.filter(id => id !== row.id)
    load()
  } catch {
    /* 失败提示由请求拦截器统一处理 */
  } finally { rowBusy.value = null }
}

async function handleBatch(action) {
  const ids = [...selectedIds.value]
  if (!ids.length || batchBusy.value || rowBusy.value) return
  const label = action === 'delete' ? '删除' : action === 'approve' ? '通过' : '拒绝'
  try {
    await ElMessageBox.confirm(`确定批量${label}选中的 ${ids.length} 条评论？`, '提示', { type: 'warning' })
  } catch { return }
  batchBusy.value = action
  try {
    await batchComments(ids, action)
    toast.success(`已批量${label} ${ids.length} 条评论`)
    selectedIds.value = []
    load()
  } catch {
    /* 失败提示由请求拦截器统一处理 */
  } finally { batchBusy.value = '' }
}

onMounted(() => {
  if (!cached) load()
})
</script>

<style scoped>
.head-filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.cm-search { width: 216px; }
.toolbar-hint { font-size: 12px; color: var(--color-text-tertiary); }
.batch-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 8px 12px;
  border-radius: 10px;
  background: var(--admin-surface);
  border: 1px solid var(--admin-border);
}
.batch-count { font-size: 12.5px; font-weight: 600; color: var(--color-text-primary); }
.batch-btns { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.batch-btns .el-button + .el-button { margin-left: 0; }
.article-link { color: var(--color-text-primary); font-weight: 500; cursor: pointer; max-width: 180px; overflow: hidden; text-overflow: ellipsis; display: inline-block; vertical-align: middle; }
.article-link:hover { text-decoration: underline; text-underline-offset: 2px; }
.author-cell { display: inline-flex; align-items: center; gap: 7px; min-width: 0; }
.author-dot {
  width: 22px; height: 22px; border-radius: 6px; flex-shrink: 0;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 11px; font-weight: 600;
  background: var(--admin-surface-2); color: var(--color-text-secondary);
}
.author-dot.is-admin { background: var(--admin-ink); color: var(--admin-ink-contrast); }
.content-cell { display: flex; align-items: center; gap: 6px; min-width: 0; }
.flag-tag { flex-shrink: 0; }
.content-text { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.time-cell { color: var(--color-text-secondary); font-size: 12.5px; white-space: nowrap; font-variant-numeric: tabular-nums; }
.row-actions { display: flex; justify-content: flex-end; gap: 4px; white-space: nowrap; }
.row-actions .el-button + .el-button { margin-left: 0; }
.cell-nowrap { white-space: nowrap; }
.cm-article-id { width: 128px; }
.reply-quote {
  padding: 10px 12px;
  margin-bottom: 12px;
  border-radius: 8px;
  background: var(--admin-surface-2);
  border: 1px solid var(--admin-border);
}
.reply-quote-meta { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 4px; }
.reply-quote-name { font-size: 12.5px; font-weight: 600; color: var(--color-text-primary); }
.reply-quote-time { font-size: 11.5px; color: var(--color-text-tertiary); }
.reply-quote-content { font-size: 13px; color: var(--color-text-secondary); line-height: 1.55; white-space: pre-wrap; word-break: break-word; }
@media (max-width: 640px) {
  .head-filters { width: 100%; }
  .cm-search { flex: 1; min-width: 140px; }
}
</style>
