<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">操作日志</h2>
        <p class="page-sub">后台写操作审计记录（登录、增删改、设置变更等）</p>
      </div>
    </div>

    <el-card class="section-card" shadow="never">
      <el-table :data="items" stripe v-loading="loading" size="small" v-if="items.length">
        <el-table-column prop="username" label="操作人" width="100">
          <template #default="{ row }">{{ row.username || '-' }}</template>
        </el-table-column>
        <el-table-column prop="action" label="操作" min-width="220" show-overflow-tooltip />
        <el-table-column prop="target" label="参数" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.target || '-' }}</template>
        </el-table-column>
        <el-table-column prop="ipAddress" label="IP 地址" width="140" />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status < 400 ? 'success' : 'danger'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="170">
          <template #default="{ row }"><span class="col-nowrap">{{ formatDateTime(row.createdAt) }}</span></template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无操作记录" />
      <div class="pagination-wrap" v-if="total > size">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="prev, pager, next"
          size="small"
          @current-change="loadLogs"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '../../api/request'
import { formatDateTime } from '../../utils/datetime'

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)

async function loadLogs(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await request.get('/api/admin/operation-logs', { params: { page: p, size: size.value } })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => loadLogs(1))
</script>

<style scoped>
.section-card { border-radius: 16px; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 18px; }
.col-nowrap { white-space: nowrap; }
</style>
