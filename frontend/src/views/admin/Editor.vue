<template>
  <div class="editor-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">{{ isEdit ? '编辑文章' : '写文章' }}</h2>
        <p class="page-sub">左侧编辑 Markdown，右侧实时预览效果；每 30 秒自动保存到本地，Ctrl+S 快捷保存</p>
      </div>
    </div>
    <div class="admin-card editor-card">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="72px" label-position="top">
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" placeholder="文章标题" />
      </el-form-item>
      <el-form-item label="摘要" prop="summary">
        <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="文章摘要" />
      </el-form-item>
      <div class="form-row">
      <el-form-item label="分类">
        <el-select v-model="form.categoryId" placeholder="选择分类" clearable class="select-category">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="可见性">
        <div class="switch-field">
          <el-switch v-model="form.isPublic" />
          <span class="switch-state">{{ form.isPublic ? '公开' : '私密' }}</span>
        </div>
      </el-form-item>
      <el-form-item label="状态">
        <el-radio-group v-model="form.status">
          <el-radio-button value="draft">草稿</el-radio-button>
          <el-radio-button value="published">发布</el-radio-button>
          <el-radio-button value="scheduled">定时发布</el-radio-button>
          <el-radio-button value="private">私密</el-radio-button>
        </el-radio-group>
      </el-form-item>
      </div>
      <div class="form-row" v-if="form.status === 'scheduled'">
      <el-form-item label="发布时间" prop="publishAt">
        <el-date-picker v-model="form.publishAt" type="datetime" placeholder="选择发布时间"
          value-format="YYYY-MM-DDTHH:mm:ss" style="width: 240px" />
      </el-form-item>
      </div>
      <div class="form-row">
        <el-form-item label="置顶">
          <div class="switch-field">
            <el-switch v-model="form.isPinned" />
            <span class="switch-state">{{ form.isPinned ? '已置顶' : '未置顶' }}</span>
          </div>
        </el-form-item>
        <el-form-item label="精选">
          <div class="switch-field">
            <el-switch v-model="form.isFeatured" />
            <span class="switch-state">{{ form.isFeatured ? '已精选' : '普通' }}</span>
          </div>
        </el-form-item>
        <el-form-item label="固定链接 slug">
          <el-input v-model="form.slug" placeholder="留空自动生成" style="width: 220px" />
        </el-form-item>
      </div>
      <el-form-item label="标签">
        <el-select v-model="form.tagIds" multiple placeholder="选择标签（可多选）" clearable class="select-tags">
          <el-option v-for="t in tags" :key="t.id" :label="t.name" :value="t.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="内容" prop="contentMd">
        <div class="editor-wrap">
          <div class="editor-pane" v-show="viewMode !== 'preview'">
            <div class="editor-toolbar">
              <el-radio-group v-model="viewMode" size="small" class="view-mode-group">
                <el-radio-button value="split">分栏</el-radio-button>
                <el-radio-button value="edit">编辑</el-radio-button>
                <el-radio-button value="preview">预览</el-radio-button>
              </el-radio-group>
              <span class="toolbar-sep" />
              <el-tooltip content="粗体 (Ctrl+B)" placement="top">
                <el-button size="small" link @click="applyMarkdown('**', '**', '粗体文本')"><strong>B</strong></el-button>
              </el-tooltip>
              <el-tooltip content="斜体 (Ctrl+I)" placement="top">
                <el-button size="small" link @click="applyMarkdown('*', '*', '斜体文本')"><em>I</em></el-button>
              </el-tooltip>
              <el-tooltip content="二级标题" placement="top">
                <el-button size="small" link @click="insertMarkdownBlock('## 标题')">H2</el-button>
              </el-tooltip>
              <el-tooltip content="引用" placement="top">
                <el-button size="small" link @click="insertMarkdownBlock('> 引用内容')">引用</el-button>
              </el-tooltip>
              <el-tooltip content="代码块" placement="top">
                <el-button size="small" link @click="insertMarkdownBlock('```java\n代码\n```')">代码</el-button>
              </el-tooltip>
              <el-tooltip content="插入链接" placement="top">
                <el-button size="small" link @click="applyMarkdown('[', '](https://)', '链接文字')">链接</el-button>
              </el-tooltip>
              <el-tooltip content="分割线" placement="top">
                <el-button size="small" link @click="insertMarkdownBlock('---')">分割线</el-button>
              </el-tooltip>
              <span class="toolbar-sep" />
              <el-upload
                :show-file-list="false"
                :before-upload="beforeUpload"
                :http-request="uploadImage"
                accept="image/png,image/jpg,image/jpeg,image/gif,image/webp"
              >
                <el-button size="small" link>
                  <el-icon style="margin-right:4px"><PictureFilled /></el-icon>
                  插入图片
                </el-button>
              </el-upload>
            </div>
            <textarea
              ref="textareaRef"
              v-model="form.contentMd"
              class="editor-textarea"
              placeholder="支持 Markdown 语法..."
            ></textarea>
          </div>
          <div class="preview-pane" v-show="viewMode !== 'edit'" :class="{ 'is-full': viewMode === 'preview' }">
            <div class="preview-title">预览</div>
            <div class="preview-content" v-html="renderedContent"></div>
          </div>
        </div>
        <div class="editor-statusbar">
          <span>{{ wordCount }} 字</span>
          <span>{{ lineCount }} 行</span>
          <span>预计阅读 {{ readingMinutes }} 分钟</span>
        </div>
      </el-form-item>
      <div class="editor-actions">
        <el-button v-if="isEdit" @click="openRevisions">修订历史</el-button>
        <el-button @click="$router.push({ name: 'ArticleList' })">取消</el-button>
        <el-button :loading="saving" @click="save('draft')">保存草稿</el-button>
        <el-button v-if="form.status === 'scheduled'" type="warning" :loading="saving" @click="save('scheduled')">保存定时发布</el-button>
        <el-button type="primary" :loading="saving" @click="save('published')">发布文章</el-button>
        <span class="autosave-indicator" v-if="autoSave.lastSaved.value">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 6L9 17l-5-5"/></svg>
          本地草稿 {{ timeAgo(autoSave.lastSaved.value) }}
          <button type="button" class="autosave-discard" title="清除本地草稿并恢复服务端内容" @click="discardDraft">丢弃</button>
        </span>
      </div>
    </el-form>
    </div>

    <el-dialog v-model="revisionVisible" title="修订历史" width="680px">
      <AdminTable
        :columns="revisionColumns"
        :rows="revisions"
        :loading="loadingRevisions"
        :loading-rows="4"
        storage-key="admin.revisions"
        empty-text="暂无修订记录"
      >
        <template #cell-createdAt="{ row }">
          <span class="time-cell">{{ formatDateTime(row.createdAt) }}</span>
        </template>
        <template #cell-title="{ row }">
          <span class="rev-title" :title="row.title">{{ row.title }}</span>
        </template>
        <template #cell-wordCount="{ row }">
          <span class="num-cell">{{ (row.contentMd || '').length }}</span>
        </template>
        <template #cell-actions="{ row }">
          <el-button link type="primary" size="small" @click="restoreRevision(row)">回滚</el-button>
        </template>
      </AdminTable>
      <template #footer>
        <el-button @click="revisionVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import { toast } from '../../composables/useToast'
import { useRoute, useRouter } from 'vue-router'
import { marked } from 'marked'
import { createArticle, updateArticle } from '../../api/article'
import { peekCategories, getCategoriesCached, peekTags, getTagsCached } from '../../api/content'
import { peekAdminArticle, getAdminArticleCached } from '../../api/adminData'
import { PictureFilled } from '@element-plus/icons-vue'
import request from '../../api/request'
import { formatDateTime } from '../../utils/datetime'
import { useAutoSave } from '../../composables/useAutoSave'
import AdminTable from '../../components/common/AdminTable.vue'

const route = useRoute()
const router = useRouter()
const formRef = ref(null)
const textareaRef = ref(null)
const saving = ref(false)
const categories = ref(peekCategories() || [])
const tags = ref(peekTags() || [])

const isEdit = computed(() => !!route.params.id)

const form = reactive({
  title: '',
  summary: '',
  contentMd: '',
  categoryId: null,
  tagIds: [],
  isPublic: true,
  status: 'draft',
  publishAt: null,
  isPinned: false,
  isFeatured: false,
  slug: ''
})

const hydrating = ref(false)
let autoSave = null
function applyArticle(a) {
  hydrating.value = true
  autoSave?.pause()
  form.title = a.title || ''
  form.summary = a.summary || ''
  form.contentMd = a.contentMd || ''
  form.categoryId = a.categoryId ?? null
  form.tagIds = a.tagIds || []
  form.isPublic = a.isPublic !== false
  form.status = a.status || 'draft'
  form.publishAt = a.publishAt || null
  form.isPinned = !!a.isPinned
  form.isFeatured = !!a.isFeatured
  form.slug = a.slug || ''
  nextTick(() => {
    hydrating.value = false
    autoSave?.resume()
  })
}

// 路由守卫已预取好分类/标签/文章数据时，首帧直接渲染已填充的编辑表单
const prefetchedArticle = isEdit.value ? peekAdminArticle(route.params.id) : null
if (prefetchedArticle) applyArticle(prefetchedArticle)

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  contentMd: [{ required: true, message: '请输入文章内容', trigger: 'blur' }]
}

// 状态与可见性保持一致：私密自动关闭公开，发布/定时自动开启公开
watch(() => form.status, (status) => {
  if (hydrating.value) return
  form.isPublic = status !== 'private'
})
watch(() => form.isPublic, (isPublic) => {
  if (hydrating.value) return
  if (!isPublic && form.status === 'published') form.status = 'draft'
})

const viewMode = ref('split')
const renderedContent = computed(() => {
  if (!form.contentMd) return ''
  return marked(form.contentMd, { breaks: true })
})
const wordCount = computed(() => (form.contentMd || '').replace(/\s/g, '').length)
const lineCount = computed(() => (form.contentMd || '').split('\n').length)
const readingMinutes = computed(() => Math.max(1, Math.ceil(wordCount.value / 300)))

/** 在光标处包裹选中文本，无选中时插入占位文本并选中，方便直接输入 */
function applyMarkdown(before, after = before, placeholder = '文本') {
  const el = textareaRef.value
  if (!el) return
  const start = el.selectionStart ?? form.contentMd.length
  const end = el.selectionEnd ?? start
  const selected = form.contentMd.slice(start, end) || placeholder
  form.contentMd = form.contentMd.slice(0, start) + before + selected + after + form.contentMd.slice(end)
  nextTick(() => {
    el.focus()
    const from = start + before.length
    el.setSelectionRange(from, from + selected.length)
  })
}

/** 插入独立 Markdown 块，自动补齐前后换行 */
function insertMarkdownBlock(text) {
  const el = textareaRef.value
  if (!el) return
  const start = el.selectionStart ?? form.contentMd.length
  const prefix = start > 0 && form.contentMd[start - 1] !== '\n' ? '\n' : ''
  const insert = prefix + text + '\n'
  form.contentMd = form.contentMd.slice(0, start) + insert + form.contentMd.slice(start)
  nextTick(() => {
    el.focus()
    const pos = start + insert.length
    el.setSelectionRange(pos, pos)
  })
}

function beforeUpload(file) {
  const validTypes = ['image/png', 'image/jpg', 'image/jpeg', 'image/gif', 'image/webp']
  if (!validTypes.includes(file.type)) {
    toast.error('不支持的图片格式')
    return false
  }
  if (file.size > 10 * 1024 * 1024) {
    toast.error('图片大小不能超过 10MB')
    return false
  }
  return true
}

async function uploadImage(options) {
  const formData = new FormData()
  formData.append('file', options.file)
  try {
    const res = await request.post('/api/admin/upload/image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200) {
      const imgMarkdown = `![${res.data.fileName}](${res.data.url})\n`
      form.contentMd += imgMarkdown
      toast.success('图片已插入')
    }
  } catch {
    toast.error('图片上传失败')
  }
}

async function save(status) {
  if (saving.value) return
  if (status === 'scheduled' && !form.publishAt) {
    toast.warning('请先选择定时发布时间')
    return
  }
  try {
    await formRef.value?.validate()
  } catch {
    toast.warning('请完善标题与正文内容')
    return
  }
  // 校验通过后再写入状态，避免校验失败时表单状态被静默改写
  form.status = status
  saving.value = true
  try {
    if (isEdit.value) {
      await updateArticle(route.params.id, { ...form })
      toast.success('已更新')
    } else {
      await createArticle({ ...form })
      toast.success('已创建')
    }
    autoSave.clearStorage()
    router.push({ name: 'ArticleList' })
  } catch {
    /* 请求拦截器已提示 */
  } finally {
    saving.value = false
  }
}

autoSave = useAutoSave(route.params.id || 'new', form)

const revisionVisible = ref(false)
const loadingRevisions = ref(false)
const revisions = ref([])
const revisionColumns = [
  { key: 'createdAt', label: '时间', width: 170 },
  { key: 'title', label: '标题', minWidth: 180 },
  { key: 'wordCount', label: '字数', width: 80, align: 'center' },
  { key: 'actions', label: '操作', width: 80, align: 'right', hideable: false }
]

async function openRevisions() {
  if (!isEdit.value) return
  revisionVisible.value = true
  loadingRevisions.value = true
  try {
    const res = await request.get(`/api/admin/articles/${route.params.id}/revisions`)
    if (res.code === 200) revisions.value = res.data || []
  } catch {
    /* 请求失败由拦截器统一提示，避免未捕获的 Promise 异常 */
  } finally {
    loadingRevisions.value = false
  }
}

async function restoreRevision(rev) {
  try {
    await ElMessageBox.confirm(`确定回滚到 ${formatDateTime(rev.createdAt)} 的版本吗？当前内容会先保存为新修订。`, '提示', { type: 'warning' })
  } catch {
    return
  }
  try {
    const res = await request.post(`/api/admin/articles/${route.params.id}/revisions/${rev.id}/restore`)
    if (res.code === 200) {
      applyArticle(res.data)
      revisionVisible.value = false
      toast.success('已回滚，记得保存或发布')
    }
  } catch {
    /* 请求拦截器已提示 */
  }
}

function timeAgo(date) {
  if (!date) return ''
  const diff = Date.now() - date.getTime()
  if (diff < 60000) return '刚刚保存'
  if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前保存`
  return `${Math.floor(diff / 3600000)} 小时前保存`
}

function onEditorKeydown(e) {
  if (!(e.metaKey || e.ctrlKey) || e.altKey) return
  const key = e.key.toLowerCase()
  if (key === 's') {
    e.preventDefault()
    if (!saving.value) save(form.status)
    return
  }
  if (document.activeElement !== textareaRef.value) return
  if (key === 'b') {
    e.preventDefault()
    applyMarkdown('**', '**', '粗体文本')
  } else if (key === 'i') {
    e.preventDefault()
    applyMarkdown('*', '*', '斜体文本')
  }
}

onMounted(async () => {
  window.addEventListener('keydown', onEditorKeydown)
  const tasks = []
  if (!categories.value.length) {
    tasks.push(getCategoriesCached().then(res => { if (res.code === 200) categories.value = res.data }))
  }
  if (!tags.value.length) {
    tasks.push(getTagsCached().then(res => { if (res.code === 200) tags.value = res.data }))
  }
  if (isEdit.value && !prefetchedArticle) {
    tasks.push(
      getAdminArticleCached(route.params.id).then(res => {
        if (res.code === 200) applyArticle(res.data)
      })
    )
  }
  await Promise.all(tasks)

  if (autoSave.start(30000)) toast.info('已恢复上次未保存的本地草稿', { duration: 2500 })
})

async function discardDraft() {
  try {
    await ElMessageBox.confirm('确定丢弃本地草稿吗？当前编辑内容将被服务端文章内容替换。', '丢弃草稿', {
      type: 'warning', confirmButtonText: '丢弃', cancelButtonText: '取消'
    })
  } catch { return }
  autoSave.clearStorage()
  const prefetched = isEdit.value ? peekAdminArticle(route.params.id) : null
  if (prefetched) applyArticle(prefetched)
  else if (isEdit.value) {
    try {
      const res = await getAdminArticleCached(route.params.id)
      if (res.code === 200) applyArticle(res.data)
    } catch { /* 拦截器已提示 */ }
  } else {
    form.title = ''
    form.summary = ''
    form.contentMd = ''
  }
  toast.success('本地草稿已丢弃')
}

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onEditorKeydown)
})
</script>

<style scoped>
.editor-page { max-width: 1120px; }
.editor-card { padding: 24px 26px 22px; }
.form-row { display: flex; gap: 28px; flex-wrap: wrap; align-items: flex-start; }
.switch-field { display: inline-flex; align-items: center; gap: 10px; height: 32px; }
.switch-state { font-size: 12.5px; color: var(--color-text-secondary); min-width: 42px; }
.select-category { width: 220px; }
.select-tags { width: 100%; max-width: 560px; }

.editor-wrap {
  display: flex;
  width: 100%;
  min-height: 520px;
  border: 1px solid var(--admin-border);
  border-radius: 12px;
  overflow: hidden;
  background: var(--admin-surface);
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}
.editor-wrap:focus-within {
  border-color: var(--admin-border-strong);
  box-shadow: 0 0 0 3px var(--admin-ring);
}
.editor-wrap:has(.editor-pane[style*='display: none']) .preview-pane { border-left: none; }
.view-mode-group { margin-right: 4px; }
.editor-statusbar {
  display: flex; align-items: center; gap: 16px; flex-wrap: wrap;
  padding: 7px 2px 0; font-size: 11.5px; color: var(--color-text-tertiary);
  font-variant-numeric: tabular-nums;
}
.editor-pane { flex: 1; display: flex; flex-direction: column; min-width: 0; }
.editor-toolbar {
  background: var(--admin-surface-2);
  padding: 6px 10px;
  border-bottom: 1px solid var(--admin-border);
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}
.editor-toolbar .el-button + .el-button { margin-left: 0; }
.editor-toolbar .el-button { font-size: 12px; padding: 4px 7px; min-height: 24px; }
.toolbar-sep { width: 1px; height: 16px; background: var(--admin-border-strong); margin: 0 4px; }
.editor-textarea {
  flex: 1;
  width: 100%;
  border: none;
  outline: none;
  padding: 16px 18px;
  font-family: var(--font-mono);
  font-size: 13.5px;
  line-height: 1.75;
  letter-spacing: 0;
  tab-size: 2;
  resize: none;
  min-height: 500px;
  background: var(--admin-surface);
  color: var(--color-text-primary);
}
.editor-textarea::placeholder { color: var(--el-text-color-placeholder); }
.preview-pane { flex: 1; min-width: 0; border-left: 1px solid var(--admin-border); overflow-y: auto; background: var(--admin-surface); }
.preview-title {
  background: var(--admin-surface-2);
  padding: 9px 18px;
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.05em;
  color: var(--color-text-tertiary);
  border-bottom: 1px solid var(--admin-border);
  position: sticky;
  top: 0;
}
.preview-content { padding: 18px 20px 28px; font-size: 14px; line-height: 1.8; color: var(--color-text-primary); word-break: break-word; }
.preview-content :deep(h1),
.preview-content :deep(h2),
.preview-content :deep(h3) { margin-top: 1.1em; margin-bottom: 0.5em; line-height: 1.35; letter-spacing: -0.015em; color: var(--color-text-primary); }
.preview-content :deep(h1) { font-size: 1.5em; }
.preview-content :deep(h2) { font-size: 1.28em; }
.preview-content :deep(h3) { font-size: 1.1em; }
.preview-content :deep(p) { margin: 0.6em 0; }
.preview-content :deep(a) { color: var(--el-color-primary); }
.preview-content :deep(pre) {
  background: var(--admin-surface-2);
  border: 1px solid var(--admin-border);
  padding: 14px 16px;
  border-radius: 10px;
  overflow-x: auto;
  font-size: 12.5px;
  line-height: 1.65;
}
.preview-content :deep(code) {
  font-family: var(--font-mono);
  background: var(--admin-surface-2);
  padding: 2px 6px;
  border-radius: 5px;
  font-size: 0.88em;
}
.preview-content :deep(pre code) { background: transparent; padding: 0; }
.preview-content :deep(blockquote) {
  margin: 0.8em 0;
  padding: 2px 0 2px 14px;
  border-left: 3px solid var(--admin-border-strong);
  color: var(--color-text-secondary);
}
.preview-content :deep(img) { max-width: 100%; border-radius: 10px; }
.preview-content :deep(table) { width: 100%; border-collapse: collapse; margin: 0.8em 0; font-size: 13px; }
.preview-content :deep(th),
.preview-content :deep(td) { border: 1px solid var(--admin-border); padding: 7px 10px; text-align: left; }
.preview-content :deep(th) { background: var(--admin-surface-2); font-weight: 600; }
.preview-content :deep(ul),
.preview-content :deep(ol) { padding-left: 1.4em; margin: 0.6em 0; }
.preview-content :deep(hr) { border: none; border-top: 1px solid var(--admin-border); margin: 1.2em 0; }

.editor-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 4px;
  padding-top: 18px;
  border-top: 1px solid var(--el-border-color-lighter);
}
.editor-actions .el-button + .el-button { margin-left: 0; }
.autosave-discard {
  margin-left: 6px;
  padding: 1px 6px;
  border: 1px solid var(--admin-border-strong);
  border-radius: 5px;
  background: transparent;
  color: var(--el-color-danger);
  font-size: 11px;
  cursor: pointer;
}
.autosave-discard:hover { background: var(--admin-tint); }
.autosave-indicator {
  order: -1;
  margin-right: auto;
  font-size: 12px;
  color: var(--color-text-tertiary);
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.time-cell { font-size: 12.5px; color: var(--color-text-secondary); white-space: nowrap; font-variant-numeric: tabular-nums; }
.rev-title { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 500; }
.num-cell { font-variant-numeric: tabular-nums; }
</style>
