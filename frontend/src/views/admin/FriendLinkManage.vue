<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">友链管理</h2>
        <p class="page-sub">审核访客申请的友情链接，或手动添加友链</p>
      </div>
      <el-button type="primary" size="small" @click="openAdd">新增友链</el-button>
    </div>

    <div v-if="selectedIds.length" class="batch-bar">
      <span class="batch-count">已选 {{ selectedIds.length }} 条友链</span>
      <el-button size="small" :loading="batchBusy === 'approve'" :disabled="!!batchBusy || !!busyId || !!deletingId" @click="batchAction('approve')">批量通过</el-button>
      <el-button size="small" :loading="batchBusy === 'reject'" :disabled="!!batchBusy || !!busyId || !!deletingId" @click="batchAction('reject')">批量拒绝</el-button>
      <el-button size="small" type="danger" plain :loading="batchBusy === 'delete'" :disabled="!!batchBusy || !!busyId || !!deletingId" @click="batchAction('delete')">批量删除</el-button>
      <el-button size="small" text :disabled="!!batchBusy" @click="selectedIds = []">取消选择</el-button>
    </div>

    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="items"
        :loading="loading"
        :loading-rows="5"
        :selectable="true"
        :selected-keys="selectedIds"
        storage-key="admin.friend-links"
        :empty-text="hasFilter ? '没有匹配的友链' : '暂无友链'"
        @update:selected-keys="selectedIds = $event"
      >
        <template #toolbar-left>
          <el-radio-group v-model="statusFilter" size="small" @change="load(1)">
            <el-radio-button value="">全部</el-radio-button>
            <el-radio-button value="pending">待审核</el-radio-button>
            <el-radio-button value="approved">已通过</el-radio-button>
            <el-radio-button value="rejected">已拒绝</el-radio-button>
          </el-radio-group>
          <el-input
            v-model="keyword"
            class="fl-search"
            placeholder="搜索名称 / 地址 / 简介，回车查询"
            clearable
            size="small"
            @keyup.enter="flushKeyword"
            @clear="flushKeyword"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
        </template>
        <template #cell-name="{ row }">
          <span class="fl-name">{{ row.name }}</span>
        </template>
        <template #cell-url="{ row }">
          <a class="fl-url" :href="row.url" target="_blank" rel="noopener noreferrer">{{ row.url }}</a>
        </template>
        <template #cell-status="{ row }">
          <el-tag :type="row.status === 'approved' ? 'success' : row.status === 'rejected' ? 'danger' : 'warning'" size="small">
            {{ statusText(row.status) }}
          </el-tag>
        </template>
        <template #cell-createdAt="{ row }">
          <span class="col-nowrap">{{ formatDateTime(row.createdAt) }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status !== 'approved'" link type="primary" size="small" :disabled="!!batchBusy || !!busyId || !!deletingId" @click="changeStatus(row, 'approved')">通过</el-button>
            <el-button v-if="row.status !== 'rejected'" link type="warning" size="small" :disabled="!!batchBusy || !!busyId || !!deletingId" @click="changeStatus(row, 'rejected')">拒绝</el-button>
            <el-button link type="danger" size="small" :loading="deletingId === row.id" :disabled="!!batchBusy || !!busyId || !!deletingId" @click="remove(row)">删除</el-button>
          </div>
        </template>
      </AdminTable>
      <AdminPagination v-model:page="page" v-model:size="size" :total="total" :page-sizes="[20, 50]" @change="load" />
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑友链' : '新增友链'" width="440px">
      <el-form :model="form" label-width="80px" @submit.prevent>
        <el-form-item label="站点名称" required><el-input v-model="form.name" maxlength="50" @keyup.enter="save" /></el-form-item>
        <el-form-item label="站点地址" required>
          <el-input v-model="form.url" placeholder="https://..." maxlength="255" @keyup.enter="save" />
          <p v-if="urlInvalid" class="field-error">请输入以 http:// 或 https:// 开头的完整网址</p>
        </el-form-item>
        <el-form-item label="简介"><el-input v-model="form.description" type="textarea" :rows="2" maxlength="200" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">{{ editingId ? '保存修改' : '确定' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { useDebouncedRef } from '../../composables/useDebouncedRef'
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { getAdminFriendLinks, createFriendLink, updateFriendLink, updateFriendLinkStatus, deleteFriendLink, batchFriendLinks } from '../../api/interaction'
import { formatDateTime } from '../../utils/datetime'
import { toast } from '../../composables/useToast'
import { Search } from '@element-plus/icons-vue'
import AdminTable from '../../components/common/AdminTable.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const { value: keyword, cancel: cancelKeywordDebounce } = useDebouncedRef('', 350, () => load(1))
function flushKeyword() { cancelKeywordDebounce(); load(1) }
const dialogVisible = ref(false)
const editingId = ref(null)
const urlInvalid = ref(false)
const saving = ref(false)
const busyId = ref(null)
const deletingId = ref(null)
const selectedIds = ref([])
const batchBusy = ref('')
const form = reactive({ name: '', url: '', description: '' })

const columns = [
  { key: 'name', label: '站点名称', minWidth: 150 },
  { key: 'url', label: '地址', minWidth: 220 },
  { key: 'description', label: '简介', minWidth: 180 },
  { key: 'status', label: '状态', width: 96, align: 'center' },
  { key: 'createdAt', label: '时间', width: 168 },
  { key: 'actions', label: '操作', width: 236, align: 'right', sticky: true, hideable: false }
]

const hasFilter = computed(() => Boolean(statusFilter.value || keyword.value.trim()))

function statusText(s) {
  return s === 'approved' ? '已通过' : s === 'rejected' ? '已拒绝' : '待审核'
}
function isValidUrl(url) {
  try {
    const u = new URL(url)
    return (u.protocol === 'http:' || u.protocol === 'https:') && !!u.hostname
  } catch {
    return false
  }
}
function openAdd() {
  editingId.value = null
  urlInvalid.value = false
  form.name = ''
  form.url = ''
  form.description = ''
  dialogVisible.value = true
}
function openEdit(row) {
  editingId.value = row.id
  urlInvalid.value = false
  form.name = row.name || ''
  form.url = row.url || ''
  form.description = row.description || ''
  dialogVisible.value = true
}

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await getAdminFriendLinks({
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
      // 批量删除/筛选后当前页可能已空，自动回退到上一页
      if (!items.value.length && total.value > 0 && page.value > 1) {
        return load(page.value - 1)
      }
    }
  } catch {
    /* 请求拦截器已提示 */
  } finally {
    loading.value = false
  }
}

async function batchAction(action) {
  const ids = [...selectedIds.value]
  if (!ids.length || batchBusy.value || busyId.value || deletingId.value) return
  if (action === 'delete') {
    try {
      await ElMessageBox.confirm(`确定删除选中的 ${ids.length} 条友链吗？`, '批量删除', { type: 'warning' })
    } catch {
      return
    }
  }
  batchBusy.value = action
  try {
    const res = await batchFriendLinks(ids, action)
    if (res.code === 200) {
      const label = action === 'approve' ? '已通过' : action === 'reject' ? '已拒绝' : '已删除'
      toast.success(`批量${label} ${ids.length} 条友链`)
      selectedIds.value = []
      await load(page.value)
    }
  } catch {
    /* 拦截器已提示 */
  } finally {
    batchBusy.value = ''
  }
}

async function save() {
  if (saving.value) return
  if (!form.name.trim() || !form.url.trim()) {
    toast.warning('请填写名称与地址')
    return
  }
  urlInvalid.value = !isValidUrl(form.url.trim())
  if (urlInvalid.value) return
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      url: form.url.trim(),
      description: form.description.trim()
    }
    const res = editingId.value ? await updateFriendLink(editingId.value, payload) : await createFriendLink(payload)
    if (res.code === 200) {
      dialogVisible.value = false
      toast.success(editingId.value ? '友链已更新' : '已添加友链')
      await load(editingId.value ? page.value : 1)
    }
  } catch {
    /* 拦截器已提示 */
  } finally {
    saving.value = false
  }
}

async function changeStatus(row, status) {
  if (batchBusy.value || busyId.value || deletingId.value) return
  busyId.value = row.id
  try {
    const res = await updateFriendLinkStatus(row.id, status)
    if (res.code === 200) {
      toast.success(status === 'approved' ? `已通过「${row.name}」` : `已拒绝「${row.name}」`)
      await load()
    }
  } catch {
    /* 拦截器已提示 */
  } finally {
    busyId.value = null
  }
}

async function remove(row) {
  if (batchBusy.value || busyId.value || deletingId.value) return
  try {
    await ElMessageBox.confirm(`确定删除友链「${row.name}」吗？`, '删除友链', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  deletingId.value = row.id
  try {
    const res = await deleteFriendLink(row.id)
    if (res.code === 200) {
      toast.success('已删除友链')
      const nextPage = items.value.length === 1 && page.value > 1 ? page.value - 1 : page.value
      await load(nextPage)
    }
  } catch {
    /* 拦截器已提示 */
  } finally {
    deletingId.value = null
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.table-card { padding: 14px 18px 10px; }
.batch-bar {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  margin-bottom: 12px; padding: 10px 14px; border-radius: 12px;
  background: var(--admin-tint); border: 1px solid var(--admin-border-strong);
}
.batch-count { font-size: 13px; font-weight: 600; color: var(--el-color-primary); margin-right: 4px; }
.batch-bar .el-button + .el-button { margin-left: 0; }
.fl-search { width: 240px; }
.fl-name { font-weight: 550; }
.fl-url {
  color: var(--el-color-primary, #5b63d3);
  text-decoration: none;
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: bottom;
}
.fl-url:hover { text-decoration: underline; }
.row-actions { display: inline-flex; gap: 6px; justify-content: flex-end; white-space: nowrap; }
.row-actions .el-button + .el-button { margin-left: 0; }
.col-nowrap { white-space: nowrap; }
.field-error { margin: 4px 0 0; font-size: 12px; color: var(--el-color-danger); }
</style>
