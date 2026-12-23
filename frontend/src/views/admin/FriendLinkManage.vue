<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">友链管理</h2>
        <p class="page-sub">审核访客申请的友情链接，或手动添加友链</p>
      </div>
      <el-button type="primary" size="small" @click="openAdd">新增友链</el-button>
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
        <el-table-column prop="name" label="站点名称" width="140" />
        <el-table-column prop="url" label="地址" min-width="220" show-overflow-tooltip />
        <el-table-column prop="description" label="简介" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.description || '-' }}</template>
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
      <el-empty v-else description="暂无友链" />
      <div class="pagination-wrap" v-if="total > size">
        <el-pagination v-model:current-page="page" :page-size="size" :total="total"
          layout="prev, pager, next" size="small" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" title="新增友链" width="440px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="站点名称" required><el-input v-model="form.name" maxlength="50" /></el-form-item>
        <el-form-item label="站点地址" required><el-input v-model="form.url" placeholder="https://..." maxlength="255" /></el-form-item>
        <el-form-item label="简介"><el-input v-model="form.description" type="textarea" :rows="2" maxlength="200" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminFriendLinks, createFriendLink, updateFriendLinkStatus, deleteFriendLink } from '../../api/interaction'
import { formatDateTime } from '../../utils/datetime'

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const dialogVisible = ref(false)
const form = reactive({ name: '', url: '', description: '' })

function statusText(s) {
  return s === 'approved' ? '已通过' : s === 'rejected' ? '已拒绝' : '待审核'
}
function openAdd() {
  form.name = ''
  form.url = ''
  form.description = ''
  dialogVisible.value = true
}

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await getAdminFriendLinks({ page: p, size: size.value, status: statusFilter.value || undefined })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!form.name.trim() || !form.url.trim()) return ElMessage.warning('请填写名称与地址')
  const res = await createFriendLink({ ...form })
  if (res.code === 200) {
    dialogVisible.value = false
    ElMessage.success('已添加')
    load(1)
  }
}

async function changeStatus(row, status) {
  const res = await updateFriendLinkStatus(row.id, status)
  if (res.code === 200) {
    ElMessage.success('已更新')
    load()
  }
}

async function remove(row) {
  await ElMessageBox.confirm('确定删除这条友链吗？', '提示', { type: 'warning' })
  const res = await deleteFriendLink(row.id)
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
