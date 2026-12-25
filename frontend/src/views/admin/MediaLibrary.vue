<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">素材库</h2>
        <p class="page-sub">已上传的图片与音频，可复制链接复用或删除</p>
      </div>
      <div class="media-tools">
        <el-input v-model="keyword" size="small" placeholder="搜索文件名" clearable style="width: 180px" @keyup.enter="loadMedia(1)" @clear="loadMedia(1)" />
        <el-radio-group v-model="typeFilter" size="small" @change="loadMedia(1)">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="image">图片</el-radio-button>
          <el-radio-button value="audio">音频</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div v-if="showLoading" class="page-loading">加载中...</div>
    <template v-else>
      <div v-if="items.length" class="media-grid">
        <div v-for="item in items" :key="item.id" class="media-card">
          <div class="media-preview">
            <img v-if="item.mediaType === 'image'" :src="item.url" :alt="item.fileName" loading="lazy" />
            <div v-else class="audio-placeholder">
              <el-icon size="28"><Headset /></el-icon>
              <span>音频</span>
            </div>
          </div>
          <div class="media-info">
            <div class="media-name" :title="item.fileName">{{ item.fileName }}</div>
            <div class="media-size">{{ formatSize(item.fileSize) }} · {{ item.createdAt?.substring(0, 10) }}</div>
            <div class="media-actions">
              <el-button size="small" plain @click="copyUrl(item.url)">复制地址</el-button>
              <el-button size="small" type="danger" plain @click="removeItem(item)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无上传记录" />

      <div class="pagination-wrap" v-if="total > size">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="prev, pager, next"
          size="small"
          @current-change="loadMedia"
        />
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Headset } from '@element-plus/icons-vue'
import request from '../../api/request'
import { useDelayedShow } from '../../composables/useDelayedShow'

const typeFilter = ref('')
const items = ref([])
const keyword = ref('')
const page = ref(1)
const size = ref(24)
const total = ref(0)
const loading = ref(false)
const showLoading = useDelayedShow(computed(() => loading.value))

async function loadMedia(p = page.value) {
  page.value = p
  loading.value = true
  try {
    const res = await request.get('/api/admin/media', {
      params: { page: p, size: size.value, type: typeFilter.value || undefined, keyword: keyword.value.trim() || undefined }
    })
    if (res.code === 200) {
      items.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

async function copyUrl(url) {
  try {
    await navigator.clipboard.writeText(url)
    ElMessage.success('已复制素材地址')
  } catch {
    ElMessage.warning('复制失败，请手动复制：' + url)
  }
}

async function removeItem(item) {
  try {
    await ElMessageBox.confirm(`确定删除素材「${item.fileName}」吗？文件将一并从磁盘移除。`, '提示', {
      type: 'warning'
    })
  } catch { return }
  const res = await request.delete(`/api/admin/media/${item.id}`)
  if (res.code === 200) {
    ElMessage.success('已删除')
    loadMedia(page.value)
  }
}

function formatSize(bytes) {
  if (!bytes) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

onMounted(() => loadMedia(1))
</script>

<style scoped>
.media-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
  gap: 16px;
}
.media-card {
  border-radius: 14px;
  overflow: hidden;
  background: var(--admin-surface);
  border: 1px solid var(--admin-border);
}
.media-preview {
  height: 130px;
  background: var(--admin-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.media-preview img { width: 100%; height: 100%; object-fit: cover; }
.audio-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  color: var(--color-text-tertiary);
  font-size: 12px;
}
.media-info { padding: 10px 12px; }
.media-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.media-size { font-size: 11px; color: var(--color-text-tertiary); margin: 3px 0 8px; }
.media-actions { display: flex; gap: 6px; }
.media-tools { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 20px; }
</style>
