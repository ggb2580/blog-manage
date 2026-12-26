<template>
  <el-dialog v-model="visible" title="导入 Markdown 文件" width="540px" @closed="reset">
    <UploadZone
      accept=".md,.markdown"
      :max-size-mb="5"
      multiple
      :disabled="uploading"
      title="将 .md 文件拖拽到这里，或点击选择"
      subtitle="支持单文件或批量导入，自动解析 Front-matter；单个文件不超过 5MB"
      @files="onFiles"
      @reject="onReject"
    />

    <div v-if="files.length" class="file-list">
      <div class="file-list-head">
        <span>已选择 {{ files.length }} 个文件</span>
        <button type="button" class="link-btn" :disabled="uploading" @click="clearFiles">清空</button>
      </div>
      <div v-for="(f, idx) in files" :key="f.name + '-' + f.size + '-' + idx" class="file-chip">
        <span class="file-chip-name">{{ f.name }}</span>
        <span class="file-chip-size">{{ formatFileSize(f.size) }}</span>
        <button type="button" class="chip-remove" :disabled="uploading" aria-label="移除文件" @click="removeFile(idx)">×</button>
      </div>
    </div>

    <div v-if="results.length > 0" class="result-list">
      <div class="result-head">
        <span>导入结果</span>
        <span class="result-summary">
          成功 {{ successCount }} 篇<template v-if="failCount">，失败 {{ failCount }} 篇</template>
        </span>
      </div>
      <div v-for="(r, idx) in results" :key="(r.fileName || r.title || 'item') + '-' + idx" class="result-item" :class="r.success ? 'success' : 'fail'">
        <span class="file-name">{{ r.fileName || r.title }}</span>
        <span class="tag" :class="r.success ? 'success-tag' : 'fail-tag'">{{ r.success ? '成功' : '失败' }}</span>
        <span v-if="r.error" class="error-msg">{{ r.error }}</span>
      </div>
    </div>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button v-if="files.length > 0" type="primary" :loading="uploading" @click="upload">
        开始导入{{ files.length > 1 ? `（${files.length} 个）` : '' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed } from 'vue'
import { toast } from '../../composables/useToast'
import { formatFileSize } from '../../utils/uploadValidation'
import request from '../../api/request'
import UploadZone from '../common/UploadZone.vue'

const visible = defineModel('visible', { type: Boolean, default: false })
const emit = defineEmits(['imported'])

const files = ref([])
const uploading = ref(false)
const results = ref([])

const successCount = computed(() => results.value.filter((r) => r.success).length)
const failCount = computed(() => results.value.length - successCount.value)

function reset() {
  files.value = []
  results.value = []
}

function addFiles(list) {
  const seen = new Set(files.value.map((f) => `${f.name}:${f.size}`))
  const merged = [...files.value]
  for (const f of list) {
    const key = `${f.name}:${f.size}`
    if (seen.has(key)) continue
    seen.add(key)
    merged.push(f)
  }
  files.value = merged
  results.value = []
}

function onFiles(list) {
  addFiles(list)
}

function onReject(rejected) {
  if (!rejected?.length) return
  const first = rejected[0]
  toast.warning(`已跳过 ${rejected.length} 个文件`, { description: `${first.file?.name || '文件'}：${first.reason}` })
}

function removeFile(index) {
  files.value = files.value.filter((_, i) => i !== index)
}

function clearFiles() {
  files.value = []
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
      results.value = res.data || []
      if (successCount.value > 0) {
        toast.success(`成功导入 ${successCount.value} 篇`, {
          description: failCount.value ? `另有 ${failCount.value} 篇失败，请查看下方明细` : undefined
        })
        emit('imported')
        files.value = []
      } else if (failCount.value > 0) {
        toast.error('导入失败', { description: '所有文件均未导入成功，请查看下方失败原因' })
      }
    }
  } catch {
    /* 网络/服务异常由请求拦截器统一提示 */
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.file-list { margin-top: 14px; }
.file-list-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; font-size: 12.5px; color: var(--color-text-secondary, #6e6e73); }
.link-btn { border: none; background: transparent; color: var(--el-color-primary, #0071e3); font-size: 12px; cursor: pointer; padding: 0; }
.link-btn:disabled { opacity: 0.5; cursor: not-allowed; }
.file-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
  border-radius: 9px;
  background: var(--admin-surface-2, #f7f7f9);
  font-size: 12.5px;
  margin-bottom: 6px;
}
.file-chip-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.file-chip-size { color: var(--color-text-tertiary, #86868b); font-variant-numeric: tabular-nums; }
.chip-remove {
  border: none;
  background: transparent;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  line-height: 1;
  font-size: 15px;
  color: var(--color-text-tertiary, #86868b);
  cursor: pointer;
}
.chip-remove:hover:not(:disabled) { background: rgba(0, 0, 0, 0.06); color: var(--color-text-primary, #1d1d1f); }

.result-list { margin-top: 16px; border-top: 1px solid var(--admin-border, rgba(0, 0, 0, 0.08)); padding-top: 12px; }
.result-head { display: flex; justify-content: space-between; align-items: baseline; margin-bottom: 6px; font-size: 13px; font-weight: 600; color: var(--color-text-primary, #1d1d1f); }
.result-summary { font-weight: 400; font-size: 12px; color: var(--color-text-secondary, #6e6e73); }
.result-item {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 7px 0;
  font-size: 12.5px;
  border-bottom: 1px solid var(--admin-border, rgba(0, 0, 0, 0.06));
}
.result-item:last-child { border-bottom: none; }
.file-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.tag { font-size: 11px; padding: 1px 7px; border-radius: 5px; flex-shrink: 0; }
.success-tag { background: rgba(48, 209, 88, 0.14); color: #248a3d; }
.fail-tag { background: rgba(255, 69, 58, 0.12); color: #d70015; }
.error-msg { color: #ff453a; font-size: 12px; width: 100%; }
html[data-theme='dark'] .success-tag { color: #4cd964; }
html[data-theme='dark'] .fail-tag,
html[data-theme='dark'] .error-msg { color: #ff6961; }
</style>
