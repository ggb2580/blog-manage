<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">文章管理</h2>
        <p class="page-sub">共 {{ total }} 篇文章 · 支持检索、排序、批量操作与 Markdown 迁移</p>
      </div>
      <div class="header-actions">
        <el-button @click="handleExport" :loading="exporting"><el-icon style="margin-right: 5px;"><Download /></el-icon>导出 Markdown</el-button>
        <el-button @click="importVisible = true"><el-icon style="margin-right: 5px;"><Upload /></el-icon>导入 Markdown</el-button>
        <el-button type="primary" @click="$router.push({ name: 'ArticleNew' })"><el-icon style="margin-right: 5px;"><Plus /></el-icon>写文章</el-button>
      </div>
    </div>

    <MarkdownImport v-model:visible="importVisible" @imported="loadArticles" />

    <div v-if="selectedIds.length" class="batch-bar">
      <span class="batch-count">已选 {{ selectedIds.length }} 篇</span>
      <div class="batch-btns">
        <el-button size="small" :loading="batchBusy === 'publish'" @click="batchAction('publish')">发布</el-button>
        <el-button size="small" :loading="batchBusy === 'draft'" @click="batchAction('draft')">转草稿</el-button>
        <el-button size="small" :loading="batchBusy === 'pin'" @click="batchAction('pin')">置顶</el-button>
        <el-dropdown trigger="click" @command="batchAction">
          <el-button size="small">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="unpin">取消置顶</el-dropdown-item>
              <el-dropdown-item command="private">设为私密</el-dropdown-item>
              <el-dropdown-item command="feature">设为精选</el-dropdown-item>
              <el-dropdown-item command="unfeature">取消精选</el-dropdown-item>
              <el-dropdown-item command="select-all" divided>全选当前页</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button size="small" type="danger" plain :loading="batchBusy === 'delete'" @click="batchAction('delete')">移入回收站</el-button>
        <el-button size="small" text @click="selectedIds = []">取消选择</el-button>
      </div>
    </div>

    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="articles"
        :loading="showLoading"
        :selectable="true"
        :selected-keys="selectedIds"
        :manual-sorting="true"
        :sort="sortState"
        :empty-text="keyword || categoryId || statusFilter ? '没有找到匹配的文章' : '还没有文章，点击右上角开始创作'"
        storage-key="admin.articles"
        @update:selected-keys="selectedIds = $event"
        @update:sort="onSortChange"
      >
        <template #toolbar-left>
          <div class="filter-controls">
            <el-input
              v-model="keyword"
              size="small"
              clearable
              placeholder="搜索标题 / 摘要 / 链接"
              class="filter-keyword"
              @keyup.enter="applyFilters"
              @clear="applyFilters"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select
              v-model="categoryId"
              size="small"
              clearable
              placeholder="全部分类"
              class="filter-select"
              @change="applyFilters"
            >
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <el-radio-group v-model="statusFilter" size="small" @change="applyFilters">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="published">已发布</el-radio-button>
              <el-radio-button value="draft">草稿</el-radio-button>
              <el-radio-button value="private">私密</el-radio-button>
              <el-radio-button value="scheduled">定时</el-radio-button>
            </el-radio-group>
            <el-button v-if="hasFilters" size="small" text @click="resetFilters">重置筛选</el-button>
          </div>
        </template>

        <template #cell-title="{ row }">
          <div class="title-cell">
            <el-tag v-if="row.isPinned" type="danger" size="small" effect="plain">置顶</el-tag>
            <el-tag v-if="row.isFeatured" type="warning" size="small" effect="plain">精选</el-tag>
            <span class="title-text" :title="row.title">{{ row.title }}</span>
          </div>
        </template>
        <template #cell-categoryName="{ row }">
          <span class="cell-nowrap" :class="{ 'muted-cell': !row.categoryName }">{{ row.categoryName || '未分类' }}</span>
        </template>
        <template #cell-viewCount="{ row }">
          <span class="num-cell">{{ row.viewCount ?? 0 }}</span>
        </template>
        <template #cell-status="{ row }">
          <el-tag :type="row.status === 'published' ? 'success' : row.status === 'scheduled' ? 'warning' : row.status === 'private' ? 'warning' : 'info'" size="small">
            {{ row.status === 'published' ? '已发布' : row.status === 'scheduled' ? '定时' : row.status === 'private' ? '私密' : '草稿' }}
          </el-tag>
        </template>
        <template #cell-createdAt="{ row }">
          <span class="time-cell">{{ formatDateTime(row.createdAt, { seconds: false }) }}</span>
        </template>
        <template #cell-updatedAt="{ row }">
          <span class="time-cell">{{ formatDateTime(row.updatedAt, { seconds: false }) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <el-button size="small" link title="查看前台文章" @click="openFrontend(row)"><el-icon><View /></el-icon></el-button>
            <el-button size="small" link title="复制前台链接" @click="copyLink(row)"><el-icon><CopyDocument /></el-icon></el-button>
            <el-button size="small" @click="$router.push({ name: 'ArticleEdit', params: { id: row.id } })">编辑</el-button>
            <el-button size="small" :loading="pinningId === row.id" :disabled="!!pinningId && pinningId !== row.id" @click="togglePin(row)">{{ row.isPinned ? '取消置顶' : '置顶' }}</el-button>
            <el-button size="small" type="danger" plain :loading="deletingId === row.id" :disabled="!!deletingId" @click="handleDelete(row)">删除</el-button>
          </div>
        </template>
      </AdminTable>
    </div>

    <AdminPagination v-model:page="current" v-model:size="pageSize" :total="total" :page-sizes="[10, 20, 50]" @change="loadArticles" />
  </div>
</template>

<script setup>
import { useDebouncedRef } from '../../composables/useDebouncedRef'
import { ref, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { deleteArticle } from '../../api/article'
import request from '../../api/request'
import { getCategoriesCached } from '../../api/content'
import { peekAdminArticles, getAdminArticlesCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { toast } from '../../composables/useToast'
import MarkdownImport from '../../components/admin/MarkdownImport.vue'
import AdminTable from '../../components/common/AdminTable.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'
import { formatDateTime } from '../../utils/datetime'
import { articlePath } from '../../utils/articlePath'
import { Upload, Plus, Download, Search, View, CopyDocument, ArrowDown } from '@element-plus/icons-vue'

const columns = [
  { key: 'title', label: '标题', minWidth: 210 },
  { key: 'categoryName', label: '分类', width: 88 },
  { key: 'viewCount', label: '阅读', width: 68, align: 'center', sortable: true },
  { key: 'status', label: '状态', width: 84 },
  { key: 'createdAt', label: '创建时间', width: 142, sortable: true },
  { key: 'updatedAt', label: '更新时间', width: 142, sortable: true },
  { key: 'actions', label: '操作', width: 236, hideable: false, align: 'right', sticky: true }
]

// 路由守卫/菜单悬停已预取首屏数据时用缓存首帧直接渲染
const cached = peekAdminArticles({ page: 1, size: 10 })
const articles = ref(cached?.records || [])
const loading = ref(!cached)
const showLoading = useDelayedShow(computed(() => loading.value))
const current = ref(1)
const pageSize = ref(10)
const total = ref(cached?.total || 0)
const importVisible = ref(false)
const exporting = ref(false)
const selectedIds = ref([])
const batchBusy = ref('')
const pinningId = ref(null)
const deletingId = ref(null)

const { value: keyword, cancel: cancelKeywordDebounce } = useDebouncedRef('', 350, () => applyFilters())
const categoryId = ref(null)
const statusFilter = ref('')
const categories = ref([])
const sortState = ref({ key: '', order: '' })
const hasFilters = computed(() => !!(keyword.value.trim() || categoryId.value || statusFilter.value))

function filterParams() {
  return {
    page: current.value,
    size: pageSize.value,
    status: statusFilter.value || undefined,
    keyword: keyword.value.trim() || undefined,
    categoryId: categoryId.value || undefined,
    sort: sortState.value.key || undefined,
    order: sortState.value.key ? sortState.value.order : undefined
  }
}

async function loadArticles() {
  const params = filterParams()
  // 缓存命中（含刚预取/刚加载过的页）直接同步渲染，不出现加载遮罩
  const hit = peekAdminArticles(params)
  if (hit) {
    articles.value = hit.records || []
    total.value = hit.total || 0
    if (!articles.value.length && total.value > 0 && params.page > 1) {
      current.value = params.page - 1
      loadArticles()
    }
    return
  }
  loading.value = true
  let fallbackPage = 0
  try {
    const res = await getAdminArticlesCached(params)
    if (res.code === 200) {
      articles.value = res.data.records || []
      total.value = res.data.total || 0
      // 批量删除/筛掉当前页最后一条后自动回退上一页
      if (!articles.value.length && total.value > 0 && params.page > 1) fallbackPage = params.page - 1
    }
  } catch {
    /* 请求失败由拦截器统一提示，避免未捕获的 Promise 异常 */
  } finally {
    loading.value = false
  }
  if (fallbackPage) { current.value = fallbackPage; loadArticles() }
}

function applyFilters() {
  cancelKeywordDebounce()
  current.value = 1
  selectedIds.value = []
  loadArticles()
}

function resetFilters() {
  keyword.value = ''
  categoryId.value = null
  statusFilter.value = ''
  applyFilters()
}

function onSortChange(next) {
  sortState.value = next || { key: '', order: '' }
  current.value = 1
  selectedIds.value = []
  loadArticles()
}

async function handleDelete(row) {
  if (deletingId.value || batchBusy.value) return
  try {
    await ElMessageBox.confirm(`确定将「${row.title}」移入回收站？之后可恢复。`, '提示')
  } catch {
    return
  }
  deletingId.value = row.id
  try {
    await deleteArticle(row.id)
    toast.success('已移入回收站')
    selectedIds.value = selectedIds.value.filter((id) => id !== row.id)
    loadArticles()
  } catch {
    /* 请求拦截器已提示 */
  } finally {
    deletingId.value = null
  }
}

async function batchAction(action) {
  if (action === 'select-all') {
    selectedIds.value = articles.value.map((a) => a.id)
    return
  }
  const ids = [...selectedIds.value]
  if (!ids.length || batchBusy.value || deletingId.value || pinningId.value) return
  if (action === 'delete') {
    try {
      await ElMessageBox.confirm(`确定将选中的 ${ids.length} 篇文章移入回收站？`, '提示', { type: 'warning' })
    } catch {
      return
    }
  }
  batchBusy.value = action
  try {
    const res = await request.post('/api/admin/articles/batch', { ids, action })
    if (res.code === 200) {
      toast.success(`已批量处理 ${ids.length} 篇文章`)
      selectedIds.value = []
      loadArticles()
    }
  } catch {
    /* 请求拦截器已提示 */
  } finally {
    batchBusy.value = ''
  }
}

function openFrontend(row) {
  window.open(articlePath(row), '_blank', 'noopener,noreferrer')
}

async function copyLink(row) {
  const url = new URL(articlePath(row), window.location.origin).href
  try {
    await navigator.clipboard.writeText(url)
    toast.success('前台链接已复制')
  } catch {
    toast.error('复制失败，请手动复制文章地址')
  }
}

async function togglePin(row) {
  if (pinningId.value) return
  pinningId.value = row.id
  try {
    const res = await request.put(`/api/admin/articles/${row.id}/pin`, null, {
      params: { isPinned: !row.isPinned }
    })
    if (res.code === 200) {
      toast.success(row.isPinned ? '已取消置顶' : '已置顶')
      loadArticles()
    }
  } catch {
    /* 请求失败由拦截器统一提示 */
  } finally {
    pinningId.value = null
  }
}

async function handleExport() {
  exporting.value = true
  try {
    const base = import.meta.env.VITE_API_BASE_URL || ''
    const token = localStorage.getItem('token')
    const res = await fetch(`${base}/api/admin/export/markdown`, {
      headers: { Authorization: `Bearer ${token}` }
    })
    if (!res.ok) throw new Error('导出失败')
    const blob = await res.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'blog-export.zip'
    a.click()
    URL.revokeObjectURL(url)
    toast.success('导出成功', { description: 'Markdown 压缩包已开始下载' })
  } catch {
    toast.error('导出失败', { description: '请稍后重试' })
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  if (!cached) loadArticles()
  try {
    const res = await getCategoriesCached()
    if (res.code === 200) categories.value = res.data || []
  } catch { /* 分类加载失败不影响列表 */ }
})
</script>

<style scoped>
.batch-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 10px 14px;
  border-radius: 12px;
  background: var(--admin-tint);
  border: 1px solid var(--admin-border-strong);
}
.batch-count { font-size: 13px; font-weight: 600; color: var(--el-color-primary); }
.batch-btns { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.batch-btns .el-button + .el-button { margin-left: 0; }
.filter-controls { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.filter-keyword { width: 220px; }
.filter-select { width: 130px; }
.title-cell { display: flex; align-items: center; gap: 6px; min-width: 0; }
.title-text { font-weight: 500; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.muted-cell { color: var(--color-text-tertiary); }
.num-cell { font-variant-numeric: tabular-nums; font-weight: 500; }
.time-cell { color: var(--color-text-secondary); font-size: 12.5px; white-space: nowrap; font-variant-numeric: tabular-nums; }
.row-actions { display: flex; justify-content: flex-end; gap: 4px; white-space: nowrap; }
.row-actions .el-button + .el-button { margin-left: 0; }
.table-card { padding: 14px 18px 10px; }
@media (max-width: 640px) {
  .filter-keyword { width: 100%; }
  .filter-controls { width: 100%; }
}
.cell-nowrap { white-space: nowrap; }
</style>
