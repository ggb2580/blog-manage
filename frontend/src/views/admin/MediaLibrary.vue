<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">素材库</h2>
        <p class="page-sub">已上传的图片与音频，可拖拽上传、复制链接复用或批量删除</p>
      </div>
      <div class="media-tools">
        <el-input v-model="keyword" size="small" placeholder="搜索文件名" clearable style="width: 180px" @keyup.enter="loadMedia(1)" @clear="loadMedia(1)" />
        <el-select v-model="sortBy" size="small" style="width: 116px" aria-label="排序方式">
          <el-option label="最新上传" value="newest" />
          <el-option label="按名称" value="name" />
          <el-option label="按大小" value="size" />
        </el-select>
        <el-radio-group v-model="typeFilter" size="small" @change="loadMedia(1)">
          <el-radio-button value="">全部</el-radio-button>
          <el-radio-button value="image">图片</el-radio-button>
          <el-radio-button value="audio">音频</el-radio-button>
        </el-radio-group>
        <div class="view-switch" role="group" aria-label="视图切换">
          <button type="button" class="view-btn" :class="{ 'is-active': viewMode === 'grid' }" title="网格视图" @click="viewMode = 'grid'">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1.5" /><rect x="14" y="3" width="7" height="7" rx="1.5" /><rect x="3" y="14" width="7" height="7" rx="1.5" /><rect x="14" y="14" width="7" height="7" rx="1.5" /></svg>
          </button>
          <button type="button" class="view-btn" :class="{ 'is-active': viewMode === 'list' }" title="列表视图" @click="viewMode = 'list'">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M8 6h13M8 12h13M8 18h13M3.5 6h.01M3.5 12h.01M3.5 18h.01" /></svg>
          </button>
        </div>
      </div>
    </div>

    <UploadZone
      class="upload-zone"
      accept="image/*,audio/*"
      :max-size-mb="20"
      title="拖拽图片或音频到此处上传"
      subtitle="支持 png / jpg / gif / webp 与 mp3 / wav / ogg / m4a / flac / aac，可一次拖入多个文件"
      @files="handleUploadFiles"
      @reject="handleRejected"
    />

    <div v-if="queue.length" class="upload-queue admin-card">
      <div class="queue-head">
        <span class="queue-title">上传队列</span>
        <span class="queue-summary">{{ uploadingCount ? `正在上传 ${uploadingCount} 个文件` : '上传完成' }}</span>
        <button v-if="!uploadingCount" type="button" class="queue-clear" @click="queue = []">清空记录</button>
      </div>
      <div v-for="q in queue" :key="q.id" class="queue-item">
        <span class="queue-icon" :class="'is-' + q.status">
          <svg v-if="q.status === 'success'" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5" /></svg>
          <svg v-else-if="q.status === 'error'" viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12" /></svg>
          <span v-else class="queue-spinner" />
        </span>
        <div class="queue-info">
          <div class="queue-name">{{ q.name }}</div>
          <div class="queue-bar"><span class="queue-bar-fill" :class="'is-' + q.status" :style="{ width: q.progress + '%' }" /></div>
          <div class="queue-msg">{{ q.status === 'error' ? q.message : q.status === 'success' ? '上传成功' : q.progress + '%' }}</div>
        </div>
        <span class="queue-size">{{ formatSize(q.size) }}</span>
      </div>
    </div>

    <div v-if="selectedIds.length" class="batch-bar">
      <span class="batch-count">已选 {{ selectedIds.length }} 项</span>
      <el-button size="small" @click="selectAllCurrentPage">全选当前页</el-button>
      <el-button size="small" @click="selectedIds = []">取消选择</el-button>
      <el-button size="small" type="danger" :loading="batchBusy" @click="batchRemove">批量删除</el-button>
    </div>

    <div v-if="showLoading" class="page-loading">加载中...</div>
    <template v-else>
      <template v-if="displayItems.length">
        <!-- 网格视图 -->
        <div v-if="viewMode === 'grid'" class="media-grid">
          <div v-for="item in displayItems" :key="item.id" class="media-card" :class="{ 'is-selected': isSelected(item.id) }">
            <button type="button" class="media-check" :aria-label="isSelected(item.id) ? '取消选择' : '选择素材'" @click="toggleSelect(item.id)">
              <svg v-if="isSelected(item.id)" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5" /></svg>
            </button>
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
                <el-button size="small" type="danger" plain :loading="deletingId === item.id" :disabled="batchBusy" @click="removeItem(item)">删除</el-button>
              </div>
            </div>
          </div>
        </div>

        <!-- 列表视图 -->
        <div v-else class="admin-card media-list">
          <div class="media-row media-row--head">
            <span class="col-check" />
            <span class="col-thumb" />
            <span class="col-name">文件名</span>
            <span class="col-type">类型</span>
            <span class="col-size">大小</span>
            <span class="col-date">上传时间</span>
            <span class="col-ops">操作</span>
          </div>
          <div v-for="item in displayItems" :key="item.id" class="media-row" :class="{ 'is-selected': isSelected(item.id) }">
            <span class="col-check">
              <button type="button" class="media-check media-check--inline" :aria-label="isSelected(item.id) ? '取消选择' : '选择素材'" @click="toggleSelect(item.id)">
                <svg v-if="isSelected(item.id)" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5" /></svg>
              </button>
            </span>
            <span class="col-thumb">
              <img v-if="item.mediaType === 'image'" :src="item.url" :alt="item.fileName" loading="lazy" />
              <span v-else class="thumb-audio"><el-icon><Headset /></el-icon></span>
            </span>
            <span class="col-name" :title="item.fileName">{{ item.fileName }}</span>
            <span class="col-type"><el-tag size="small" :type="item.mediaType === 'image' ? 'success' : 'warning'" effect="plain">{{ item.mediaType === 'image' ? '图片' : '音频' }}</el-tag></span>
            <span class="col-size">{{ formatSize(item.fileSize) }}</span>
            <span class="col-date">{{ item.createdAt?.substring(0, 10) }}</span>
            <span class="col-ops">
              <el-button size="small" plain @click="copyUrl(item.url)">复制地址</el-button>
              <el-button size="small" type="danger" plain :loading="deletingId === item.id" :disabled="batchBusy" @click="removeItem(item)">删除</el-button>
            </span>
          </div>
        </div>
      </template>
      <el-empty v-else :description="keyword || typeFilter ? '没有匹配的素材' : '暂无上传记录，拖拽文件即可开始上传'" />

      <AdminPagination v-model:page="page" v-model:size="size" :total="total" :page-sizes="[12, 24, 48]" @change="loadMedia" />
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import { Headset } from '@element-plus/icons-vue'
import request from '../../api/request'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { toast } from '../../composables/useToast'
import UploadZone from '../../components/common/UploadZone.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'

const typeFilter = ref('')
const items = ref([])
const sortBy = ref('newest')
const keyword = ref('')
const page = ref(1)
const size = ref(24)
const total = ref(0)
const loading = ref(false)
const showLoading = useDelayedShow(computed(() => loading.value))

const displayItems = computed(() => {
  const list = [...items.value]
  if (sortBy.value === 'name') {
    return list.sort((a, b) => String(a.fileName || '').localeCompare(String(b.fileName || ''), 'zh-CN'))
  }
  if (sortBy.value === 'size') {
    return list.sort((a, b) => (b.fileSize || 0) - (a.fileSize || 0))
  }
  return list
})

const viewMode = ref(localStorage.getItem('admin.media.view') === 'list' ? 'list' : 'grid')
watch(viewMode, (v) => {
  try { localStorage.setItem('admin.media.view', v) } catch { /* ignore */ }
})

const selectedIds = ref([])
const deletingId = ref(null)
const batchBusy = ref(false)
const queue = ref([])
let queueSeed = 0
const uploadingCount = computed(() => queue.value.filter((q) => q.status === 'waiting' || q.status === 'uploading').length)

function isSelected(id) {
  return selectedIds.value.includes(id)
}
function toggleSelect(id) {
  selectedIds.value = isSelected(id) ? selectedIds.value.filter((x) => x !== id) : [...selectedIds.value, id]
}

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
      // 清理已不在当前列表中的选中项
      const existing = new Set(items.value.map((i) => i.id))
      selectedIds.value = selectedIds.value.filter((id) => existing.has(id))
      // 删掉当前页最后一项后自动回退到上一页，避免停留在空页
      if (!items.value.length && total.value > 0 && page.value > 1) {
        return loadMedia(page.value - 1)
      }
    }
  } catch {
    /* 请求失败由拦截器统一提示，避免未捕获异常 */
  } finally {
    loading.value = false
  }
}

const AUDIO_EXT = /\.(mp3|wav|ogg|m4a|flac|aac)$/i

function isAudioFile(file) {
  return (file.type || '').startsWith('audio/') || AUDIO_EXT.test(file.name || '')
}

async function handleUploadFiles(files) {
  const tasks = files.map((file) => {
    const item = { id: ++queueSeed, file, name: file.name, size: file.size, progress: 0, status: 'waiting', message: '' }
    queue.value.push(item)
    return item
  })
  let okCount = 0
  let failCount = 0
  // 串行上传，避免同时占用过多带宽与后端连接
  for (const item of tasks) {
    item.status = 'uploading'
    try {
      const form = new FormData()
      form.append('file', item.file)
      const endpoint = isAudioFile(item.file) ? '/api/admin/upload/audio' : '/api/admin/upload/image'
      const res = await request.post(endpoint, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
        onUploadProgress: (e) => {
          if (e.total) item.progress = Math.min(99, Math.round((e.loaded / e.total) * 100))
        }
      })
      if (res.code === 200) {
        item.progress = 100
        item.status = 'success'
        okCount++
      } else {
        item.status = 'error'
        item.message = res.message || '上传失败'
        failCount++
      }
    } catch (e) {
      item.status = 'error'
      item.message = e?.response?.data?.message || e?.message || '上传失败'
      failCount++
    }
  }
  if (okCount) {
    toast.success(`成功上传 ${okCount} 个文件`, { description: '已自动保存到素材库' })
    loadMedia(1)
  }
  if (failCount) {
    toast.error(`${failCount} 个文件上传失败`, { description: '请查看上传队列中的失败原因' })
  }
}

function handleRejected(rejected) {
  const preview = rejected.slice(0, 2).map((r) => `${r.file.name}：${r.reason}`).join('；')
  toast.warning(`已忽略 ${rejected.length} 个文件`, {
    description: rejected.length > 2 ? `${preview} 等` : preview
  })
}

async function copyUrl(url) {
  try {
    await navigator.clipboard.writeText(url)
    toast.success('已复制素材地址', { description: url })
  } catch {
    toast.warning('复制失败，请手动复制', { description: url })
  }
}

function selectAllCurrentPage() {
  const ids = displayItems.value.map((item) => item.id)
  selectedIds.value = [...new Set([...selectedIds.value, ...ids])]
}

async function removeItem(item) {
  if (deletingId.value || batchBusy.value) return
  try {
    await ElMessageBox.confirm(`确定删除素材「${item.fileName}」吗？文件将一并从磁盘移除。`, '提示', { type: 'warning' })
  } catch { return }
  deletingId.value = item.id
  try {
    const res = await request.delete(`/api/admin/media/${item.id}`)
    if (res.code === 200) {
      toast.success('素材已删除')
      selectedIds.value = selectedIds.value.filter((id) => id !== item.id)
      loadMedia(page.value)
    }
  } catch {
    /* 请求失败由拦截器统一提示 */
  } finally {
    deletingId.value = null
  }
}

async function batchRemove() {
  const ids = [...selectedIds.value]
  if (!ids.length || batchBusy.value || deletingId.value) return
  try {
    await ElMessageBox.confirm(`确定删除选中的 ${ids.length} 个素材吗？文件将一并从磁盘移除。`, '批量删除', { type: 'warning' })
  } catch { return }
  batchBusy.value = true
  try {
    const res = await request.post('/api/admin/media/batch-delete', { ids })
    if (res.code === 200) {
      toast.success(`已删除 ${res.data} 个素材`)
      selectedIds.value = []
      loadMedia(page.value)
    }
  } catch {
    /* 请求失败由拦截器统一提示 */
  } finally {
    batchBusy.value = false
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
.media-tools { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.view-switch {
  display: inline-flex;
  padding: 2px;
  border-radius: 9px;
  background: var(--admin-hover);
  gap: 2px;
}
.view-btn {
  width: 28px;
  height: 26px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: var(--color-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.15s ease, color 0.15s ease, box-shadow 0.15s ease;
}
.view-btn.is-active {
  background: var(--admin-surface);
  color: var(--color-text-primary);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
}
.upload-zone { margin-bottom: 16px; }
.upload-queue {
  padding: 12px 16px;
  margin-bottom: 16px;
  border-radius: 14px;
}
.queue-head { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.queue-title { font-size: 13px; font-weight: 600; color: var(--color-text-primary); }
.queue-summary { font-size: 12px; color: var(--color-text-secondary); }
.queue-clear {
  margin-left: auto;
  border: none;
  background: transparent;
  color: var(--el-color-primary);
  font-size: 12px;
  cursor: pointer;
}
.queue-item { display: flex; align-items: center; gap: 10px; padding: 7px 0; border-top: 1px solid var(--admin-border); }
.queue-icon {
  width: 22px; height: 22px; border-radius: 50%; flex-shrink: 0;
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--admin-hover); color: var(--color-text-secondary);
}
.queue-icon.is-success { background: rgba(47, 179, 68, 0.13); color: #22a447; }
.queue-icon.is-error { background: rgba(255, 59, 48, 0.12); color: #e0352b; }
.queue-spinner {
  width: 11px; height: 11px; border-radius: 50%;
  border: 2px solid var(--admin-border); border-top-color: var(--admin-ink);
  animation: queue-spin 0.8s linear infinite;
}
@keyframes queue-spin { to { transform: rotate(360deg); } }
.queue-info { flex: 1; min-width: 0; }
.queue-name { font-size: 12.5px; font-weight: 500; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.queue-bar { height: 3px; border-radius: 999px; background: var(--admin-hover); margin: 4px 0 2px; overflow: hidden; }
.queue-bar-fill { display: block; height: 100%; border-radius: inherit; background: var(--el-color-primary); transition: width 0.2s ease; }
.queue-bar-fill.is-success { background: #2fb344; }
.queue-bar-fill.is-error { background: #e0352b; }
.queue-msg { font-size: 11px; color: var(--color-text-tertiary); }
.queue-size { font-size: 11.5px; color: var(--color-text-tertiary); flex-shrink: 0; }

.batch-bar {
  display: flex; align-items: center; gap: 8px;
  padding: 8px 12px; margin-bottom: 14px;
  border-radius: 10px; background: var(--admin-surface); border: 1px solid var(--admin-border);
}
.batch-count { font-size: 12.5px; font-weight: 600; color: var(--color-text-primary); margin-right: 4px; }

.media-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
  gap: 16px;
}
.media-card {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  background: var(--admin-surface);
  border: 1px solid var(--admin-border);
  transition: border-color 0.15s ease, box-shadow 0.15s ease, transform 0.15s ease;
}
.media-card:hover { transform: translateY(-2px); box-shadow: var(--admin-shadow); }
.media-card.is-selected { border-color: var(--el-color-primary); box-shadow: 0 0 0 2px var(--admin-tint-strong); }
.media-check {
  position: absolute;
  top: 8px;
  left: 8px;
  z-index: 2;
  width: 22px;
  height: 22px;
  border-radius: 7px;
  border: 1.5px solid rgba(255, 255, 255, 0.9);
  background: rgba(0, 0, 0, 0.28);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  backdrop-filter: blur(4px);
  transition: background-color 0.15s ease, border-color 0.15s ease;
}
.media-card.is-selected .media-check { background: var(--admin-ink); border-color: var(--admin-ink); color: var(--admin-ink-contrast); }
.media-check--inline {
  position: static;
  width: 20px;
  height: 20px;
  border-radius: 6px;
  border: 1.5px solid var(--admin-border-strong);
  background: transparent;
  color: #fff;
  backdrop-filter: none;
}
.media-row.is-selected .media-check--inline { background: var(--admin-ink); border-color: var(--admin-ink); color: var(--admin-ink-contrast); }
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

.media-list { padding: 4px 14px; overflow-x: auto; }
.media-row {
  display: grid;
  grid-template-columns: 34px 54px minmax(160px, 1fr) 76px 86px 108px 168px;
  align-items: center;
  gap: 10px;
  padding: 9px 4px;
  border-bottom: 1px solid var(--admin-border);
  min-width: 700px;
}
.media-row:last-child { border-bottom: none; }
.media-row--head {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--color-text-tertiary);
  padding: 8px 4px;
}
.media-row.is-selected { background: var(--admin-tint); }
.col-thumb img, .thumb-audio {
  width: 44px; height: 44px; border-radius: 9px; object-fit: cover;
  background: var(--admin-bg);
  display: inline-flex; align-items: center; justify-content: center;
  color: var(--color-text-tertiary);
}
.col-name { font-size: 13px; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.col-size, .col-date { font-size: 12.5px; color: var(--color-text-secondary); font-variant-numeric: tabular-nums; }
.col-ops { display: flex; gap: 6px; justify-content: flex-end; }
@media (max-width: 720px) {
  .media-grid { grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 12px; }
  .view-switch { display: none; }
}
</style>
