<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">回收站</h2>
        <p class="page-sub">删除的文章会先移入这里，可恢复或彻底删除</p>
      </div>
    </div>

    <el-card class="section-card" shadow="never">
      <el-table :data="items" stripe v-loading="loading" size="small" v-if="items.length">
        <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column label="删除时间" width="170">
          <template #default="{ row }"><span class="col-nowrap">{{ formatDateTime(row.deletedAt) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="restore(row)">恢复</el-button>
            <el-button size="small" type="danger" @click="remove(row)">彻底删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="回收站是空的" />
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
import request from '../../api/request'
import { formatDateTime } from '../../utils/datetime'

const items = ref([])
const page = ref(1)
const size = ref(20)
const total = ref(0)
const loading = ref(false)

async function load(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await request.get('/api/admin/articles/recycle-bin', { params: { page: p, size: size.value } })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

async function restore(row) {
  const res = await request.put(`/api/admin/articles/recycle-bin/${row.id}/restore`)
  if (res.code === 200) {
    ElMessage.success('已恢复')
    load()
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`彻底删除「${row.title}」？正文与标签关联将一并删除，不可恢复。`, '警告', { type: 'warning' })
  const res = await request.delete(`/api/admin/articles/recycle-bin/${row.id}`)
  if (res.code === 200) {
    ElMessage.success('已彻底删除')
    load()
  }
}

onMounted(() => load(1))
</script>

<style scoped>
.section-card { border-radius: 16px; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 18px; }
.col-nowrap { white-space: nowrap; }
</style>
