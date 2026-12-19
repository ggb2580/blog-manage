<template>
  <div class="editor-page">
    <h2>{{ isEdit ? '编辑文章' : '写文章' }}</h2>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" placeholder="文章标题" />
      </el-form-item>
      <el-form-item label="摘要" prop="summary">
        <el-input v-model="form.summary" type="textarea" :rows="3" placeholder="文章摘要" />
      </el-form-item>
      <el-form-item label="分类">
        <el-select v-model="form.categoryId" placeholder="选择分类" clearable style="width: 200px">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="标签">
        <el-select v-model="form.tagIds" multiple placeholder="选择标签" clearable style="width: 300px">
          <el-option v-for="t in tags" :key="t.id" :label="t.name" :value="t.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="公开">
        <el-switch v-model="form.isPublic" active-text="公开" inactive-text="私密" />
      </el-form-item>
      <el-form-item label="状态">
        <el-radio-group v-model="form.status">
          <el-radio value="draft">草稿</el-radio>
          <el-radio value="published">发布</el-radio>
          <el-radio value="private">私密</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="内容" prop="contentMd">
        <div class="editor-wrap">
          <div class="editor-pane">
            <div class="editor-toolbar">
              <el-upload
                :show-file-list="false"
                :before-upload="beforeUpload"
                :http-request="uploadImage"
                accept="image/png,image/jpg,image/jpeg,image/gif,image/webp"
              >
                <el-button size="small" type="text">
                  <el-icon style="margin-right:4px"><PictureFilled /></el-icon>
                  插入图片
                </el-button>
              </el-upload>
            </div>
            <textarea
              v-model="form.contentMd"
              class="editor-textarea"
              placeholder="支持 Markdown 语法..."
            ></textarea>
          </div>
          <div class="preview-pane">
            <div class="preview-title">预览</div>
            <div class="preview-content" v-html="renderedContent"></div>
          </div>
        </div>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="save('draft')">保存草稿</el-button>
        <el-button type="success" :loading="saving" @click="save('published')">发布</el-button>
        <el-button @click="$router.push('/admin/articles')">取消</el-button>
        <span class="autosave-indicator" v-if="autoSave.lastSaved.value">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 6L9 17l-5-5"/></svg>
          {{ timeAgo(autoSave.lastSaved.value) }}
        </span>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { marked } from 'marked'
import { createArticle, updateArticle } from '../../api/article'
import { peekCategories, getCategoriesCached, peekTags, getTagsCached } from '../../api/content'
import { peekAdminArticle, getAdminArticleCached } from '../../api/adminData'
import { PictureFilled } from '@element-plus/icons-vue'
import request from '../../api/request'
import { useAutoSave } from '../../composables/useAutoSave'

const route = useRoute()
const router = useRouter()
const formRef = ref(null)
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
  status: 'draft'
})

function applyArticle(a) {
  form.title = a.title || ''
  form.summary = a.summary || ''
  form.contentMd = a.contentMd || ''
  form.categoryId = a.categoryId ?? null
  form.tagIds = a.tags || []
  form.isPublic = a.isPublic !== false
  form.status = a.status || 'draft'
}

// 路由守卫已预取好分类/标签/文章数据时，首帧直接渲染已填充的编辑表单
const prefetchedArticle = isEdit.value ? peekAdminArticle(route.params.id) : null
if (prefetchedArticle) applyArticle(prefetchedArticle)

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  contentMd: [{ required: true, message: '请输入文章内容', trigger: 'blur' }]
}

const renderedContent = computed(() => {
  if (!form.contentMd) return ''
  return marked(form.contentMd, { breaks: true })
})

function beforeUpload(file) {
  const validTypes = ['image/png', 'image/jpg', 'image/jpeg', 'image/gif', 'image/webp']
  if (!validTypes.includes(file.type)) {
    ElMessage.error('不支持的图片格式')
    return false
  }
  if (file.size > 10 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 10MB')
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
      ElMessage.success('图片已插入')
    }
  } catch {
    ElMessage.error('图片上传失败')
  }
}

async function save(status) {
  form.status = status
  await formRef.value?.validate()
  saving.value = true
  try {
    if (isEdit.value) {
      await updateArticle(route.params.id, { ...form })
      ElMessage.success('已更新')
    } else {
      await createArticle({ ...form })
      ElMessage.success('已创建')
    }
    autoSave.clearStorage()
    router.push('/admin/articles')
  } finally {
    saving.value = false
  }
}

const autoSave = useAutoSave(route.params.id || 'new', form)

function timeAgo(date) {
  if (!date) return ''
  const diff = Date.now() - date.getTime()
  if (diff < 60000) return '刚刚保存'
  if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前保存`
  return `${Math.floor(diff / 3600000)} 小时前保存`
}

onMounted(async () => {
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

  autoSave.start(30000)
})
</script>

<style scoped>
.editor-page { max-width: 1200px; }
.editor-page h2 { margin-bottom: 1.5rem; }

.editor-wrap { display: flex; gap: 1rem; min-height: 500px; border: 1px solid var(--color-border); border-radius: 6px; overflow: hidden; }
.editor-pane { flex: 1; display: flex; flex-direction: column; }
.editor-toolbar { background: var(--color-bg); padding: 0.4rem 0.75rem; border-bottom: 1px solid var(--color-border); display: flex; align-items: center; gap: 0.5rem; }
.editor-textarea {
  flex: 1;
  width: 100%;
  border: none;
  outline: none;
  padding: 1rem;
  font-family: 'Courier New', monospace;
  font-size: 0.95rem;
  line-height: 1.6;
  resize: vertical;
  min-height: 480px;
  background: var(--color-bg-card);
  color: var(--color-text-primary);
}
.preview-pane { flex: 1; border-left: 1px solid var(--color-border); overflow-y: auto; }
.preview-title { background: var(--color-bg); padding: 0.5rem 1rem; font-size: 0.85rem; color: var(--color-text-tertiary); border-bottom: 1px solid var(--color-border-light); }
.preview-content { padding: 1rem; line-height: 1.8; color: var(--color-text-primary); }
.preview-content :deep(h1), .preview-content :deep(h2), .preview-content :deep(h3) { margin-top: 1em; margin-bottom: 0.5em; color: var(--color-text-primary); }
.preview-content :deep(pre) { background: var(--color-bg); padding: 1rem; border-radius: 4px; overflow-x: auto; }
.preview-content :deep(code) { background: var(--color-bg); padding: 2px 6px; border-radius: 3px; }
.preview-content :deep(img) { max-width: 100%; }

.autosave-indicator {
  margin-left: auto;
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
</style>
