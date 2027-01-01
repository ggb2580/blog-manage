<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">回收站</h2>
        <p class="page-sub">删除的文章会先移入这里，可恢复或彻底删除</p>
      </div>
    </div>

    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="items"
        :loading="loading"
        :loading-rows="5"
        selectable
        v-model:selected-keys="selectedKeys"
        storage-key="admin.recycle-bin"
        :empty-text="keyword.trim() ? '没有匹配的文章' : '回收站是空的'"
      >
        <template #toolbar-left>
          <el-input
            v-model="keyword"
            size="small"
            clearable
            placeholder="搜索文章标题，输入自动筛选"
            class="rb-search"
            @keyup.enter="flushKeyword"
            @clear="flushKeyword"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <template v-if="selectedKeys.length">
            <span class="sel-hint">已选 {{ selectedKeys.length }} 篇</span>
            <el-button size="small" type="primary" plain :loading="batchBusy === 'restore'" @click="batchRestore">批量恢复</el-button>
            <el-button size="small" type="danger" plain :loading="batchBusy === 'delete'" @click="batchRemove">批量彻底删除</el-button>
            <el-button size="small" link @click="selectedKeys = []">取消选择</el-button>
          </template>
          <span v-else class="sel-hint sel-hint--muted">勾选文章可批量恢复或彻底删除</span>
        </template>
        <template #cell-title="{ row }">
          <span class="rb-title">{{ row.title }}</span>
        </template>
        <template #cell-categoryName="{ row }">
          {{ row.categoryName || '-' }}
        </template>
        <template #cell-deletedAt="{ row }">
          <span class="col-nowrap">{{ formatDateTime(row.deletedAt) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <el-button size="small" type="primary" :loading="busyId === row.id && busyAction === 'restore'" @click="restore(row)">恢复</el-button>
            <el-button size="small" type="danger" plain :loading="busyId === row.id && busyAction === 'delete'" @click="remove(row)">彻底删除</el-button>
          </div>
        </template>
      </AdminTable>
      <AdminPagination v-model:page="page" v-model:size="size" :total="total" :page-sizes="[10, 20, 50]" @change="load" />
    </div>
  </div>
</template>

<script setup>
import { useDebouncedRef } from '../../composables/useDebouncedRef'
import { ref, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import request from '../../api/request'
import { formatDateTime } from '../../utils/datetime'
import { toast } from '../../composables/useToast'
import AdminTable from '../../components/common/AdminTable.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const { value: keyword, cancel: cancelKeywordDebounce } = useDebouncedRef('', 350, () => load(1))
function flushKeyword() { cancelKeywordDebounce(); load(1) }
const selectedKeys = ref([])
const busyId = ref(null)
const busyAction = ref('')
const batchBusy = ref('')

const columns = [
  { key: 'title', label: '标题', minWidth: 260 },
  { key: 'categoryName', label: '分类', width: 130 },
  { key: 'deletedAt', label: '删除时间', width: 176 },
  { key: 'actions', label: '操作', width: 190, align: 'right', hideable: false }
]

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await request.get('/api/admin/articles/recycle-bin', {
      params: { page: p, size: size.value, keyword: keyword.value.trim() || undefined }
    })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
      // 清理已不在当前页的选中项
      const ids = new Set(items.value.map((r) => r.id))
      selectedKeys.value = selectedKeys.value.filter((id) => ids.has(id))
    }
  } catch {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}

function nextPageAfterRemoval(count) {
  return items.value.length <= count && page.value > 1 ? page.value - 1 : page.value
}

async function restore(row) {
  if (busyId.value || batchBusy.value) return
  busyId.value = row.id
  busyAction.value = 'restore'
  try {
    const res = await request.put(`/api/admin/articles/recycle-bin/${row.id}/restore`)
    if (res.code === 200) {
      toast.success('文章已恢复', { description: row.title })
      await load(nextPageAfterRemoval(1))
    }
  } catch {
    /* 拦截器已提示 */
  } finally {
    busyId.value = null
    busyAction.value = ''
  }
}

async function remove(row) {
  if (busyId.value || batchBusy.value) return
  try {
    await ElMessageBox.confirm(`彻底删除「${row.title}」？正文与标签关联将一并删除，不可恢复。`, '警告', {
      type: 'warning',
      confirmButtonText: '彻底删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger'
    })
  } catch {
    return
  }
  busyId.value = row.id
  busyAction.value = 'delete'
  try {
    const res = await request.delete(`/api/admin/articles/recycle-bin/${row.id}`)
    if (res.code === 200) {
      toast.success('已彻底删除')
      selectedKeys.value = selectedKeys.value.filter((id) => id !== row.id)
      await load(nextPageAfterRemoval(1))
    }
  } catch {
    /* 拦截器已提示 */
  } finally {
    busyId.value = null
    busyAction.value = ''
  }
}

async function batchRestore() {
  const ids = [...selectedKeys.value]
  if (!ids.length || batchBusy.value || busyId.value) return
  try {
    await ElMessageBox.confirm(`确定恢复选中的 ${ids.length} 篇文章？`, '批量恢复', {
      type: 'info',
      confirmButtonText: '恢复',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  batchBusy.value = 'restore'
  let ok = 0
  const succeeded = []
  try {
    for (const id of ids) {
      try {
        const res = await request.put(`/api/admin/articles/recycle-bin/${id}/restore`)
        if (res.code === 200) { ok += 1; succeeded.push(id) }
      } catch { /* 单条失败不阻断其余 */ }
    }
    if (ok > 0) toast.success(`已恢复 ${ok} 篇文章`)
    else toast.error('恢复失败，请稍后重试')
    selectedKeys.value = selectedKeys.value.filter((id) => !succeeded.includes(id))
    await load(nextPageAfterRemoval(ok))
  } finally {
    batchBusy.value = ''
  }
}

async function batchRemove() {
  const ids = [...selectedKeys.value]
  if (!ids.length || batchBusy.value || busyId.value) return
  try {
    await ElMessageBox.confirm(`彻底删除选中的 ${ids.length} 篇文章？正文与标签关联将一并删除，不可恢复。`, '批量彻底删除', {
      type: 'warning',
      confirmButtonText: '彻底删除',
      cancelButtonText: '取消',
      confirmButtonClass: 'el-button--danger'
    })
  } catch {
    return
  }
  batchBusy.value = 'delete'
  let ok = 0
  const succeeded = []
  try {
    for (const id of ids) {
      try {
        const res = await request.delete(`/api/admin/articles/recycle-bin/${id}`)
        if (res.code === 200) { ok += 1; succeeded.push(id) }
      } catch { /* 单条失败不阻断其余 */ }
    }
    if (ok > 0) toast.success(`已彻底删除 ${ok} 篇文章`)
    else toast.error('删除失败，请稍后重试')
    selectedKeys.value = selectedKeys.value.filter((id) => !succeeded.includes(id))
    await load(nextPageAfterRemoval(ok))
  } finally {
    batchBusy.value = ''
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.rb-search { width: 240px; }
.sel-hint { font-size: 12.5px; color: var(--color-text-secondary, #6e6e73); }
.sel-hint--muted { color: var(--color-text-tertiary, #86868b); }
.rb-title { font-weight: 550; }
.row-actions { display: inline-flex; gap: 6px; justify-content: flex-end; }
.col-nowrap { white-space: nowrap; }
</style>
