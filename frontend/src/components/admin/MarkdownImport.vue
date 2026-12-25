<template>
  <el-dialog v-model="visible" title="导入 Markdown 文件" width="500px" @closed="reset">
    <div
      class="drop-zone"
      :class="{ 'drag-over': isDragging }"
      @dragover.prevent="isDragging = true"
      @dragleave.prevent="isDragging = false"
      @drop.prevent="handleDrop"
      @click="inputRef?.click()"
    >
      <template v-if="files.length === 0">
        <el-icon :size="48" color="#999"><UploadFilled /></el-icon>
        <p>将 .md 文件拖拽到这里，或点击选择</p>
        <p class="hint">支持单文件或批量导入，自动解析 Front-matter</p>
      </template>
      <template v-else>
        <el-icon :size="48" color="#409eff"><Document /></el-icon>
        <p>已选择 {{ files.length }} 个文件</p>
      </template>
    </div>
    <input
      ref="inputRef"
      type="file"
      accept=".md,.markdown"
      multiple
      style="display: none"
      @change="handleFileChange"
    />

    <div v-if="results.length > 0" class="result-list">
      <h4>导入结果</h4>
      <div v-for="r in results" :key="r.fileName" class="result-item" :class="{ success: r.success, fail: !r.success }">
        <span class="file-name">{{ r.fileName || r.title }}</span>
        <span v-if="r.success" class="tag success-tag">成功</span>
        <span v-else class="tag fail-tag">失败</span>
        <span v-if="r.error" class="error-msg">{{ r.error }}</span>
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button v-if="files.length > 0" type="primary" :loading="uploading" @click="upload">
        开始导入
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled, Document } from '@element-plus/icons-vue'
import request from '../../api/request'

const visible = defineModel('visible', { type: Boolean, default: false })
const emit = defineEmits(['imported'])

const isDragging = ref(false)
const files = ref([])
const uploading = ref(false)
const results = ref([])
const inputRef = ref(null)

function reset() {
  files.value = []
  results.value = []
  isDragging.value = false
}

function handleDrop(e) {
  isDragging.value = false
  const droppedFiles = Array.from(e.dataTransfer.files).filter(
    (f) => f.name.endsWith('.md') || f.name.endsWith('.markdown')
  )
  if (droppedFiles.length === 0) {
    ElMessage.warning('请选择 .md 文件')
    return
  }
  files.value = droppedFiles
  results.value = []
}

function handleFileChange(e) {
  const selectedFiles = Array.from(e.target.files)
  files.value = selectedFiles
  results.value = []
}

async function upload() {
  if (files.value.length === 0) return
  uploading.value = true
  try {
    const formData = new FormData()
    files.value.forEach((f) => formData.append('files', f))

    const res = await request.post('/api/admin/import/markdown/batch', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    if (res.code === 200) {
      results.value = res.data
      const successCount = res.data.filter((r) => r.success).length
      ElMessage.success(`成功导入 ${successCount} 篇，失败 ${res.data.length - successCount} 篇`)
      if (successCount > 0) {
        emit('imported')
      }
    }
  } catch (e) {
    ElMessage.error('导入失败')
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.drop-zone {
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  padding: 2rem;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  color: #606266;
}
.drop-zone:hover, .drag-over {
  border-color: #409eff;
  background: #ecf5ff;
}
.drop-zone p { margin-top: 0.5rem; }
.hint { font-size: 0.85rem; color: #999; margin-top: 0.25rem; }

.result-list { margin-top: 1rem; }
.result-list h4 { margin-bottom: 0.5rem; }
.result-item { display: flex; align-items: center; gap: 0.5rem; padding: 0.4rem 0; font-size: 0.9rem; border-bottom: 1px solid #f0f0f0; }
.file-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tag { font-size: 0.8rem; padding: 1px 6px; border-radius: 4px; }
.success-tag { background: #f0f9eb; color: #67c23a; }
.fail-tag { background: #fef0f0; color: #f56c6c; }
.error-msg { color: #f56c6c; font-size: 0.8rem; width: 100%; }
</style>
