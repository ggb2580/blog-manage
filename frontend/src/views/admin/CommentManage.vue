<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">评论管理</h2>
        <p class="page-sub">审核读者评论，通过后将展示在文章下方</p>
      </div>
      <div class="batch-actions">
        <el-input
          v-model="keyword"
          size="small"
          clearable
          placeholder="搜索评论内容 / 作者"
          class="comment-search"
          @keyup.enter="applyFilter"
          @clear="applyFilter"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-radio-group v-model="statusFilter" @change="applyFilter" size="small">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="pending">待审核</el-radio-button>
          <el-radio-button value="approved">已通过</el-radio-button>
          <el-radio-button value="rejected">已拒绝</el-radio-button>
        </el-radio-group>
        <template v-if="selectedIds.length">
          <span class="selected-tip">已选 {{ selectedIds.length }} 条</span>
          <el-button size="small" type="success" @click="handleBatch('approve')">批量通过</el-button>
          <el-button size="small" type="warning" @click="handleBatch('reject')">批量拒绝</el-button>
          <el-button size="small" type="danger" @click="handleBatch('delete')">批量删除</el-button>
          <el-button size="small" text @click="clearSelection">取消</el-button>
        </template>
      </div>
    </div>

    <div class="admin-card table-card">
    <el-table ref="tableRef" :data="comments" v-loading="showLoading" stripe max-height="600" @selection-change="onSelect">
      <el-table-column type="selection" width="46" />
      <el-table-column label="文章" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="article-link" @click="goArticle(row)">{{ row.articleTitle || `#${row.articleId}` }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="authorName" label="作者" width="100" />
      <el-table-column label="评论内容" min-width="280" show-overflow-tooltip>
        <template #default="{ row }">
          <div class="comment-content">
            <span v-if="row.parentId" class="reply-badge">回复</span>
            {{ row.content }}
          </div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="时间" width="120">
        <template #default="{ row }">
          <span class="cell-time">{{ row.createdAt?.substring(0, 10) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'pending'" size="small" type="success" @click="handleApprove(row)">通过</el-button>
          <el-button v-if="row.status === 'pending'" size="small" type="warning" @click="handleReject(row)">拒绝</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <div class="pagination-wrap" v-if="total > 0">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="prev, pager, next"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { toast } from '../../composables/useToast'
import { Search } from '@element-plus/icons-vue'
import { approveComment, rejectComment, deleteComment, batchComments } from '../../api/comment'
import { peekAdminComments, getAdminCommentsCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { useRouter } from 'vue-router'
import { articlePath } from '../../utils/articlePath'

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
const keyword = ref('')
const selectedIds = ref([])
const tableRef = ref(null)

function onSelect(rows) {
  selectedIds.value = rows.map(r => r.id)
}

function statusType(s) {
  return s === 'approved' ? 'success' : s === 'rejected' ? 'danger' : 'warning'
}
function statusLabel(s) {
  return s === 'approved' ? '已通过' : s === 'rejected' ? '已拒绝' : '待审核'
}

function applyFilter() {
  page.value = 1
  load()
}

function clearSelection() {
  selectedIds.value = []
  tableRef.value?.clearSelection?.()
}

async function load() {
  const params = { page: page.value, size: size.value }
  if (statusFilter.value) params.status = statusFilter.value
  if (keyword.value.trim()) params.keyword = keyword.value.trim()
  const hit = peekAdminComments(params)
  if (hit) {
    comments.value = hit.records || []
    total.value = hit.total || 0
    return
  }
  loading.value = true
  try {
    const res = await getAdminCommentsCached(params)
    if (res.code === 200) {
      comments.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally { loading.value = false }
}

function goArticle(row) {
  window.open(articlePath(row), '_blank')
}

async function handleApprove(row) {
  await approveComment(row.id)
  toast.success('评论已通过')
  load()
}

async function handleReject(row) {
  await rejectComment(row.id)
  toast.success('评论已拒绝')
  load()
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除「${row.authorName}」的评论？`, '提示')
  await deleteComment(row.id)
  toast.success('评论已删除')
  load()
}

async function handleBatch(action) {
  const ids = selectedIds.value
  if (!ids.length) return
  const label = action === 'delete' ? '删除' : action === 'approve' ? '通过' : '拒绝'
  await ElMessageBox.confirm(`确定批量${label}选中的 ${ids.length} 条评论？`, '提示', { type: 'warning' })
  await batchComments(ids, action)
  toast.success(`已批量${label} ${ids.length} 条评论`)
  clearSelection()
  load()
}

onMounted(() => {
  if (!cached) load()
})
</script>

<style scoped>
.batch-actions { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.comment-search { width: 210px; }
.selected-tip { font-size: 12.5px; font-weight: 600; color: var(--el-color-primary); }
.article-link { color: var(--el-color-primary); font-weight: 500; cursor: pointer; }
.article-link:hover { text-decoration: underline; text-underline-offset: 2px; }
.comment-content { display: flex; align-items: center; gap: 6px; }
.reply-badge { font-size: 11px; font-weight: 500; background: var(--admin-tint); padding: 2px 6px; border-radius: 5px; color: var(--el-color-primary); white-space: nowrap; }
.cell-time { white-space: nowrap; color: var(--color-text-secondary); font-variant-numeric: tabular-nums; }
</style>
