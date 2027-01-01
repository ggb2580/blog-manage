<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">留言板</h2>
        <p class="page-sub">审核前台访客留言，回复内容会展示在留言板对应留言下方</p>
      </div>
    </div>

    <div v-if="selectedIds.length" class="batch-bar">
      <span class="batch-count">已选 {{ selectedIds.length }} 条留言</span>
      <el-button size="small" :loading="batchBusy === 'approve'" :disabled="!!batchBusy || !!rowBusy" @click="batchAction('approve')">批量通过</el-button>
      <el-button size="small" :loading="batchBusy === 'reject'" :disabled="!!batchBusy || !!rowBusy" @click="batchAction('reject')">批量拒绝</el-button>
      <el-button size="small" type="danger" plain :loading="batchBusy === 'delete'" :disabled="!!batchBusy || !!rowBusy" @click="batchAction('delete')">批量删除</el-button>
      <el-button size="small" text :disabled="!!batchBusy" @click="selectedIds = []">取消选择</el-button>
    </div>

    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="items"
        :loading="showLoading"
        :loading-rows="5"
        :selectable="true"
        :selected-keys="selectedIds"
        storage-key="admin.guestbook"
        :empty-text="keyword || statusFilter ? '没有匹配的留言' : '暂无留言'"
        @update:selected-keys="selectedIds = $event"
      >
        <template #toolbar-left>
          <div class="toolbar">
            <el-input
              v-model="keyword"
              size="small"
              clearable
              placeholder="搜索昵称 / 留言内容"
              class="gb-search"
              @keyup.enter="flushKeyword"
              @clear="flushKeyword"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-radio-group v-model="statusFilter" size="small" @change="load(1)">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="pending">待审核</el-radio-button>
              <el-radio-button value="approved">已通过</el-radio-button>
              <el-radio-button value="rejected">已拒绝</el-radio-button>
            </el-radio-group>
          </div>
        </template>

        <template #cell-authorName="{ row }">
          <div class="gb-author">
            <span class="gb-avatar">{{ (row.authorName || '?').charAt(0) }}</span>
            <div class="gb-author-meta">
              <div class="gb-name">{{ row.authorName }}</div>
              <div class="gb-email" :title="row.authorEmail || ''">{{ row.authorEmail || '未留邮箱' }}</div>
            </div>
          </div>
        </template>
        <template #cell-content="{ row }">
          <div class="gb-content">{{ row.content }}</div>
          <div v-if="row.replyContent" class="gb-reply-preview">
            <span class="gb-reply-tag">站长回复</span>
            <span class="gb-reply-text">{{ row.replyContent }}</span>
          </div>
        </template>
        <template #cell-status="{ row }">
          <el-tag :type="row.status === 'approved' ? 'success' : row.status === 'rejected' ? 'danger' : 'warning'" size="small">
            {{ statusText(row.status) }}
          </el-tag>
        </template>
        <template #cell-createdAt="{ row }">
          <span class="col-nowrap">{{ formatDateTime(row.createdAt, { seconds: false }) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <el-button v-if="row.status !== 'approved'" link type="primary" size="small" :disabled="!!batchBusy || !!rowBusy" @click="changeStatus(row, 'approved')">通过</el-button>
            <el-button v-if="row.status !== 'rejected'" link type="warning" size="small" :disabled="!!batchBusy || !!rowBusy" @click="changeStatus(row, 'rejected')">拒绝</el-button>
            <el-button link type="primary" size="small" :disabled="!!batchBusy" @click="openReply(row)">{{ row.replyContent ? '编辑回复' : '回复' }}</el-button>
            <el-button link type="danger" size="small" :loading="rowBusy === row.id + ':delete'" :disabled="!!batchBusy || !!rowBusy" @click="remove(row)">删除</el-button>
          </div>
        </template>
      </AdminTable>
      <AdminPagination v-model:page="page" v-model:size="size" :total="total" :page-sizes="[10, 20, 50]" @change="load" />
    </div>

    <el-dialog v-model="replyVisible" title="回复留言" width="520px" append-to-body>
      <div class="reply-quote">
        <div class="reply-quote-name">{{ replyTarget?.authorName }} 的留言</div>
        <div class="reply-quote-content">{{ replyTarget?.content }}</div>
      </div>
      <el-input
        v-model="replyText"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="输入回复内容，留空保存可清除回复"
      />
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="replying" @click="submitReply">保存回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { useDebouncedRef } from '../../composables/useDebouncedRef'
import { ref, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import AdminTable from '../../components/common/AdminTable.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'
import { getAdminGuestbook, updateGuestbookStatus, deleteGuestbook, replyGuestbook, batchGuestbook } from '../../api/interaction'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { formatDateTime } from '../../utils/datetime'
import { toast } from '../../composables/useToast'

const columns = [
  { key: 'authorName', label: '访客', minWidth: 160 },
  { key: 'content', label: '留言内容', minWidth: 280 },
  { key: 'status', label: '状态', width: 92, align: 'center' },
  { key: 'createdAt', label: '时间', width: 156 },
  { key: 'actions', label: '操作', width: 196, align: 'right', sticky: true, hideable: false }
]

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const showLoading = useDelayedShow(computed(() => loading.value))
const statusFilter = ref('')
const { value: keyword, cancel: cancelKeywordDebounce } = useDebouncedRef('', 350, () => load(1))
function flushKeyword() { cancelKeywordDebounce(); load(1) }
const selectedIds = ref([])
const batchBusy = ref('')
const rowBusy = ref('')

const replyVisible = ref(false)
const replyTarget = ref(null)
const replyText = ref('')
const replying = ref(false)

function statusText(s) {
  return s === 'approved' ? '已通过' : s === 'rejected' ? '已拒绝' : '待审核'
}

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await getAdminGuestbook({
      page: p,
      size: size.value,
      status: statusFilter.value || undefined,
      keyword: keyword.value.trim() || undefined
    })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
      const ids = new Set(items.value.map((r) => r.id))
      selectedIds.value = selectedIds.value.filter((id) => ids.has(id))
      // 删除/筛掉当前页最后一条后自动回退到上一页，避免停留在空页
      if (!items.value.length && total.value > 0 && page.value > 1) {
        return load(page.value - 1)
      }
    }
  } catch {
    /* 请求失败由拦截器统一提示，避免未捕获异常 */
  } finally {
    loading.value = false
  }
}

async function batchAction(action) {
  const ids = [...selectedIds.value]
  if (!ids.length || batchBusy.value || rowBusy.value) return
  if (action === 'delete') {
    try {
      await ElMessageBox.confirm(`确定删除选中的 ${ids.length} 条留言吗？此操作不可恢复。`, '批量删除', { type: 'warning' })
    } catch {
      return
    }
  }
  batchBusy.value = action
  try {
    const res = await batchGuestbook(ids, action)
    if (res.code === 200) {
      const label = action === 'approve' ? '已通过' : action === 'reject' ? '已拒绝' : '已删除'
      toast.success(`批量${label} ${ids.length} 条留言`)
      selectedIds.value = []
      load()
    }
  } catch {
    /* 请求拦截器已提示 */
  } finally {
    batchBusy.value = ''
  }
}

async function changeStatus(row, status) {
  if (batchBusy.value || rowBusy.value) return
  rowBusy.value = row.id + ':' + status
  try {
    const res = await updateGuestbookStatus(row.id, status)
    if (res.code === 200) {
      toast.success(status === 'approved' ? '留言已通过审核' : '留言已拒绝')
      load()
    }
  } catch {
    /* 请求失败由拦截器统一提示 */
  } finally {
    rowBusy.value = ''
  }
}

function openReply(row) {
  replyTarget.value = row
  replyText.value = row.replyContent || ''
  replyVisible.value = true
}

async function submitReply() {
  if (!replyTarget.value || replying.value) return
  replying.value = true
  try {
    const res = await replyGuestbook(replyTarget.value.id, replyText.value.trim())
    if (res.code === 200) {
      replyVisible.value = false
      toast.success(replyText.value.trim() ? '回复已保存，前台已展示' : '已清除回复')
      load()
    }
  } catch {
    /* 敏感词拦截或网络失败由拦截器统一提示，避免未捕获异常 */
  } finally {
    replying.value = false
  }
}

async function remove(row) {
  if (batchBusy.value || rowBusy.value) return
  try {
    await ElMessageBox.confirm('确定删除这条留言吗？', '提示', { type: 'warning' })
  } catch {
    return
  }
  rowBusy.value = row.id + ':delete'
  try {
    const res = await deleteGuestbook(row.id)
    if (res.code === 200) {
      toast.success('留言已删除')
      selectedIds.value = selectedIds.value.filter((id) => id !== row.id)
      load()
    }
  } catch {
    /* 请求拦截器已提示 */
  } finally {
    rowBusy.value = ''
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.batch-bar {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  margin-bottom: 12px; padding: 10px 14px; border-radius: 12px;
  background: var(--admin-tint); border: 1px solid var(--admin-border-strong);
}
.batch-count { font-size: 13px; font-weight: 600; color: var(--el-color-primary); margin-right: 4px; }
.batch-bar .el-button + .el-button { margin-left: 0; }
.table-card { padding: 14px 18px 10px; }
.toolbar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.gb-search { width: 220px; }
.gb-author { display: flex; align-items: center; gap: 9px; }
.gb-avatar {
  width: 30px; height: 30px; border-radius: 50%; flex-shrink: 0;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 12px; font-weight: 700;
  color: var(--admin-ink-contrast, #fff);
  background: var(--admin-gradient, var(--admin-ink, #5b63d3));
}
.gb-author-meta { min-width: 0; }
.gb-name { font-size: 13px; font-weight: 600; color: var(--color-text-primary); }
.gb-email { font-size: 11.5px; color: var(--color-text-tertiary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 110px; }
.gb-content { font-size: 13px; line-height: 1.55; color: var(--color-text-primary); white-space: pre-wrap; word-break: break-word; }
.gb-reply-preview {
  margin-top: 6px;
  padding: 6px 10px;
  border-radius: 8px;
  background: var(--admin-tint);
  font-size: 12px;
  color: var(--color-text-secondary);
  display: flex;
  gap: 6px;
  align-items: baseline;
}
.gb-reply-tag { font-weight: 600; color: var(--el-color-primary); flex-shrink: 0; font-size: 11px; }
.gb-reply-text { overflow-wrap: anywhere; }
.reply-quote {
  padding: 10px 12px;
  margin-bottom: 12px;
  border-radius: 10px;
  background: var(--admin-surface-2);
  border: 1px solid var(--admin-border);
  font-size: 12.5px;
}
.reply-quote-name { font-weight: 600; margin-bottom: 4px; color: var(--color-text-secondary); }
.reply-quote-content { color: var(--color-text-primary); line-height: 1.55; white-space: pre-wrap; }
.col-nowrap { white-space: nowrap; color: var(--color-text-secondary); font-size: 12.5px; }
.row-actions { display: inline-flex; gap: 6px; justify-content: flex-end; white-space: nowrap; }
.row-actions .el-button + .el-button { margin-left: 0; }
</style>
