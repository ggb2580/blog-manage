<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">操作日志</h2>
        <p class="page-sub">后台写操作与登录审计记录，支持按关键词检索并导出 CSV</p>
      </div>
      <el-button :loading="exporting" @click="exportCsv">
        <el-icon style="margin-right: 5px;"><Download /></el-icon>导出 CSV
      </el-button>
    </div>

    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="items"
        :loading="showLoading"
        :sort="sortState"
        :manual-sorting="true"
        storage-key="admin.operation-logs"
        empty-text="暂无操作记录"
        @update:sort="onSortChange"
      >
        <template #toolbar-left>
          <div class="filter-controls">
            <el-input
              v-model="keyword"
              size="small"
              clearable
              placeholder="搜索操作人 / 操作 / 参数 / IP"
              class="filter-keyword"
              @keyup.enter="loadLogs(1)"
              @clear="loadLogs(1)"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-radio-group v-model="statusFilter" size="small" @change="loadLogs(1)">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button value="success">成功</el-radio-button>
              <el-radio-button value="failed">失败</el-radio-button>
            </el-radio-group>
            <el-button size="small" @click="loadLogs(1)">查询</el-button>
            <el-button v-if="keyword.trim() || statusFilter" size="small" text @click="resetFilter">重置</el-button>
          </div>
        </template>

        <template #cell-username="{ row }">
          <span class="user-cell">{{ row.username || '匿名' }}</span>
        </template>
        <template #cell-action="{ row }">
          <span class="action-cell" :title="row.action">
            <span class="action-label">{{ describeOperation(row.action).label }}</span>
            <span class="action-raw">{{ row.action }}</span>
          </span>
        </template>
        <template #cell-target="{ row }">
          <span class="target-cell" :title="row.target || ''">{{ row.target || '-' }}</span>
        </template>
        <template #cell-ipAddress="{ row }">
          <span class="mono-cell">{{ row.ipAddress || '-' }}</span>
        </template>
        <template #cell-status="{ row }">
          <el-tag :type="row.status < 400 ? 'success' : 'danger'" size="small">{{ row.status }}</el-tag>
        </template>
        <template #cell-createdAt="{ row }">
          <span class="time-cell">{{ formatDateTime(row.createdAt) }}</span>
        </template>
      </AdminTable>
    </div>

    <AdminPagination v-model:page="page" v-model:size="size" :total="total" :page-sizes="[20, 50, 100]" @change="loadLogs" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Download, Search } from '@element-plus/icons-vue'
import request from '../../api/request'
import AdminTable from '../../components/common/AdminTable.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { toast } from '../../composables/useToast'
import { formatDateTime } from '../../utils/datetime'
import { describeOperation } from '../../utils/operationAction'

const columns = [
  { key: 'username', label: '操作人', width: 100 },
  { key: 'action', label: '操作', minWidth: 220 },
  { key: 'target', label: '参数', minWidth: 160 },
  { key: 'ipAddress', label: 'IP 地址', width: 132 },
  { key: 'status', label: '状态', width: 76, align: 'center' },
  { key: 'createdAt', label: '时间', width: 168 }
]

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const showLoading = useDelayedShow(computed(() => loading.value))
const keyword = ref('')
const statusFilter = ref('')
const exporting = ref(false)
const sortState = ref({ key: '', order: '' })

function onSortChange(next) {
  sortState.value = next || { key: '', order: '' }
}

async function loadLogs(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await request.get('/api/admin/operation-logs/search', {
      params: {
        page: p,
        size: size.value,
        keyword: keyword.value.trim() || undefined,
        status: statusFilter.value || undefined
      }
    })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

function resetFilter() {
  keyword.value = ''
  statusFilter.value = ''
  loadLogs(1)
}

async function exportCsv() {
  exporting.value = true
  try {
    const blob = await request.get('/api/admin/operation-logs/export', {
      responseType: 'blob',
      params: {
        keyword: keyword.value.trim() || undefined,
        status: statusFilter.value || undefined
      }
    })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'operation-logs.csv'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
    toast.success('操作日志已导出', { description: 'CSV 文件包含当前筛选结果（最多 5000 条）' })
  } catch {
    toast.error('导出失败，请稍后重试')
  } finally {
    exporting.value = false
  }
}

onMounted(() => loadLogs(1))
</script>

<style scoped>
.filter-controls { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.filter-keyword { width: 260px; }
.table-card { padding: 14px 18px 10px; }
.user-cell { font-weight: 500; color: var(--color-text-primary); }
.action-cell { display: inline-flex; flex-direction: column; gap: 1px; min-width: 0; }
.action-label { font-size: 13px; font-weight: 550; color: var(--color-text-primary); white-space: nowrap; }
.action-raw { font-family: var(--font-mono); font-size: 11px; color: var(--color-text-tertiary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 240px; }
.target-cell { color: var(--color-text-secondary); font-size: 12.5px; display: inline-block; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.mono-cell { font-family: var(--font-mono); font-size: 12px; color: var(--color-text-secondary); }
.time-cell { white-space: nowrap; color: var(--color-text-secondary); font-size: 12.5px; font-variant-numeric: tabular-nums; }
</style>
