<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">留言板</h2>
        <p class="page-sub">审核前台访客留言，通过后展示在留言板</p>
      </div>
    </div>

    <el-card class="section-card" shadow="never">
      <div class="toolbar">
        <el-radio-group v-model="statusFilter" size="small" @change="load(1)">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="pending">待审核</el-radio-button>
          <el-radio-button value="approved">已通过</el-radio-button>
          <el-radio-button value="rejected">已拒绝</el-radio-button>
        </el-radio-group>
      </div>
      <el-table :data="items" stripe v-loading="loading" size="small" v-if="items.length">
        <el-table-column prop="authorName" label="昵称" width="110" />
        <el-table-column prop="content" label="留言内容" min-width="240" show-overflow-tooltip />
        <el-table-column prop="authorEmail" label="邮箱" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">{{ row.authorEmail || '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'approved' ? 'success' : row.status === 'rejected' ? 'danger' : 'warning'" size="small">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间" width="160">
          <template #default="{ row }"><span class="col-nowrap">{{ formatDateTime(row.createdAt) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button v-if="row.status !== 'approved'" link type="primary" size="small" @click="changeStatus(row, 'approved')">通过</el-button>
            <el-button v-if="row.status !== 'rejected'" link type="warning" size="small" @click="changeStatus(row, 'rejected')">拒绝</el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无留言" />
      <div class="pagination-wrap" v-if="total > size">
        <el-pagination v-model:current-page="page" :page-size="size" :total="total"
          layout="prev, pager, next" size="small" @current-change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminGuestbook, updateGuestbookStatus, deleteGuestbook } from '../../api/interaction'
import { formatDateTime } from '../../utils/datetime'

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')

function statusText(s) {
  return s === 'approved' ? '已通过' : s === 'rejected' ? '已拒绝' : '待审核'
}

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await getAdminGuestbook({ page: p, size: size.value, status: statusFilter.value || undefined })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

async function changeStatus(row, status) {
  const res = await updateGuestbookStatus(row.id, status)
  if (res.code === 200) {
    ElMessage.success('已更新')
    load()
  }
}

async function remove(row) {
  await ElMessageBox.confirm('确定删除这条留言吗？', '提示', { type: 'warning' })
  const res = await deleteGuestbook(row.id)
  if (res.code === 200) {
    ElMessage.success('已删除')
    load()
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.section-card { border-radius: 16px; }
.toolbar { margin-bottom: 14px; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 18px; }
.col-nowrap { white-space: nowrap; }
</style>
