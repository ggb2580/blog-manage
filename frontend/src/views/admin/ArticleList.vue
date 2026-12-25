<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">文章管理</h2>
        <p class="page-sub">共 {{ total }} 篇文章 · 支持导出、导入与 Markdown 批量迁移</p>
      </div>
      <div class="header-actions">
        <el-button @click="handleExport" :loading="exporting"><el-icon style="margin-right: 5px;"><Download /></el-icon>导出 Markdown</el-button>
        <el-button @click="importVisible = true"><el-icon style="margin-right: 5px;"><Upload /></el-icon>导入 Markdown</el-button>
        <el-button type="primary" @click="$router.push({ name: 'ArticleNew' })"><el-icon style="margin-right: 5px;"><Plus /></el-icon>写文章</el-button>
      </div>
    </div>

    <MarkdownImport v-model:visible="importVisible" @imported="loadArticles" />
    <div v-if="selected.length" class="batch-bar">
      <span class="batch-count">已选 {{ selected.length }} 篇</span>
      <el-button size="small" @click="batchAction('pin')">批量置顶</el-button>
      <el-button size="small" @click="batchAction('unpin')">取消置顶</el-button>
      <el-button size="small" @click="batchAction('publish')">批量发布</el-button>
      <el-button size="small" @click="batchAction('draft')">转为草稿</el-button>
      <el-button size="small" type="danger" @click="batchAction('delete')">移入回收站</el-button>
    </div>
    <div class="admin-card table-card">
    <el-table :data="articles" v-loading="showLoading" stripe style="width: 100%" @selection-change="onSelectionChange">
      <el-table-column type="selection" width="46" />
      <el-table-column prop="title" label="标题" min-width="250" show-overflow-tooltip>
        <template #default="{ row }">
          <el-tag v-if="row.isPinned" type="danger" size="small" effect="plain" style="margin-right: 6px;">置顶</el-tag>
          <span>{{ row.title }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="categoryName" label="分类" width="120" />
      <el-table-column prop="viewCount" label="阅读" width="80" align="center" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'published' ? 'success' : row.status === 'scheduled' ? 'warning' : row.status === 'private' ? 'warning' : 'info'" size="small">
            {{ row.status === 'published' ? '已发布' : row.status === 'scheduled' ? '定时' : row.status === 'private' ? '私密' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="170">
        <template #default="{ row }"><span class="col-nowrap">{{ formatDateTime(row.createdAt, { seconds: false }) }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="$router.push({ name: 'ArticleEdit', params: { id: row.id } })">编辑</el-button>
          <el-button size="small" @click="togglePin(row)">{{ row.isPinned ? '取消置顶' : '置顶' }}</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="current"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="loadArticles"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteArticle } from '../../api/article'
import request from '../../api/request'
import { peekAdminArticles, getAdminArticlesCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import MarkdownImport from '../../components/admin/MarkdownImport.vue'
import { formatDateTime } from '../../utils/datetime'
import { Upload, Plus, Download } from '@element-plus/icons-vue'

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
const selected = ref([])

function onSelectionChange(rows) {
  selected.value = rows || []
}

async function loadArticles() {
  const params = { page: current.value, size: pageSize.value }
  // 缓存命中（含刚预取/刚加载过的页）直接同步渲染，不出现加载遮罩
  const hit = peekAdminArticles(params)
  if (hit) {
    articles.value = hit.records || []
    total.value = hit.total || 0
    return
  }
  loading.value = true
  try {
    const res = await getAdminArticlesCached(params)
    if (res.code === 200) {
      articles.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定将「${row.title}」移入回收站？之后可恢复。`, '提示')
  await deleteArticle(row.id)
  ElMessage.success('已移入回收站')
  loadArticles()
}

async function batchAction(action) {
  const ids = selected.value.map(a => a.id)
  if (!ids.length) return
  if (action === 'delete') {
    await ElMessageBox.confirm(`确定将选中的 ${ids.length} 篇文章移入回收站？`, '提示', { type: 'warning' })
  }
  const res = await request.post('/api/admin/articles/batch', { ids, action })
  if (res.code === 200) {
    ElMessage.success('批量操作完成')
    selected.value = []
    loadArticles()
  }
}

async function togglePin(row) {
  const res = await request.put(`/api/admin/articles/${row.id}/pin`, null, {
    params: { isPinned: !row.isPinned }
  })
  if (res.code === 200) {
    ElMessage.success(row.isPinned ? '已取消置顶' : '已置顶')
    loadArticles()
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
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败')
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  if (!cached) loadArticles()
})
</script>

<style scoped>
.batch-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 10px 14px;
  border-radius: 12px;
  background: var(--admin-bg-card, #fff);
  border: 1px solid var(--admin-border, #e5e7eb);
}
.batch-count { font-size: 13px; font-weight: 600; color: var(--admin-text-primary, #1f2937); margin-right: 6px; }
</style>
