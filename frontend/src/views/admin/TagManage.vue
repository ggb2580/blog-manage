<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">标签管理</h2>
        <p class="page-sub">维护文章标签，用于前台标签云与标签筛选</p>
      </div>
      <el-button type="primary" @click="showDialog(null)"><el-icon style="margin-right: 5px;"><Plus /></el-icon>新增标签</el-button>
    </div>
    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="filtered"
        :loading="showLoading"
        :loading-rows="4"
        v-model:sort="sortState"
        storage-key="admin.tags"
        :empty-text="keyword ? '没有匹配的标签' : '暂无标签，点击右上角新增'"
      >
        <template #toolbar-left>
          <el-input
            v-model="keyword"
            class="manage-search"
            placeholder="搜索名称或别名"
            clearable
            size="small"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <span v-if="keyword" class="manage-count">共 {{ filtered.length }} / {{ tags.length }} 项</span>
        </template>
        <template #cell-name="{ row }">
          <span class="tag-name"># {{ row.name }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <el-button size="small" @click="showDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" plain :loading="deletingId === row.id" @click="handleDelete(row)">删除</el-button>
          </div>
        </template>
      </AdminTable>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑标签' : '新增标签'" width="420px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="64px" @submit.prevent>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" maxlength="30" show-word-limit @keyup.enter="handleSave" />
        </el-form-item>
        <el-form-item label="别名" prop="slug">
          <el-input v-model="form.slug" maxlength="50" placeholder="用于前台 URL，如 vue" @keyup.enter="handleSave" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessageBox } from 'element-plus'
import { createTag, updateTag, deleteTag } from '../../api/tag'
import { peekTags, getTagsCached } from '../../api/content'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { toast } from '../../composables/useToast'
import { Plus, Search } from '@element-plus/icons-vue'
import AdminTable from '../../components/common/AdminTable.vue'

// 路由守卫/菜单悬停已预取标签数据时用缓存首帧直接渲染
const cached = peekTags()
const tags = ref(cached || [])
const loading = ref(!cached)
const showLoading = useDelayedShow(computed(() => loading.value))
const dialogVisible = ref(false)
const saving = ref(false)
const deletingId = ref(null)
const editing = ref(null)
const formRef = ref(null)
const keyword = ref('')
const sortState = ref({ key: 'name', order: 'asc' })

const columns = [
  { key: 'name', label: '名称', minWidth: 180, sortable: true },
  { key: 'slug', label: '别名', minWidth: 180 },
  { key: 'actions', label: '操作', width: 180, align: 'right', hideable: false }
]

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return tags.value
  return tags.value.filter((t) =>
    String(t.name || '').toLowerCase().includes(kw) || String(t.slug || '').toLowerCase().includes(kw)
  )
})

const form = reactive({ name: '', slug: '' })
const rules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  slug: [{ required: true, message: '请输入别名', trigger: 'blur' }]
}

async function load() {
  const hit = peekTags()
  if (hit) { tags.value = hit; return }
  loading.value = true
  try {
    const res = await getTagsCached()
    if (res.code === 200) tags.value = res.data
  } catch {
    /* 请求拦截器已提示 */
  } finally { loading.value = false }
}

function showDialog(row) {
  editing.value = row
  formRef.value?.clearValidate()
  if (row) { form.name = row.name; form.slug = row.slug }
  else { form.name = ''; form.slug = '' }
  dialogVisible.value = true
}

async function handleSave() {
  if (saving.value) return
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    const payload = { name: form.name.trim(), slug: form.slug.trim() }
    if (editing.value) {
      await updateTag(editing.value.id, payload)
      toast.success('标签已更新')
    } else {
      await createTag(payload)
      toast.success('标签已创建')
    }
    dialogVisible.value = false
    await load()
  } catch {
    /* 重名等错误由请求拦截器统一提示 */
  } finally { saving.value = false }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除标签「${row.name}」？文章与标签的关联会一并解除。`, '删除标签', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  deletingId.value = row.id
  try {
    await deleteTag(row.id)
    toast.success(`已删除标签「${row.name}」`)
    await load()
  } catch {
    /* 请求拦截器已提示 */
  } finally { deletingId.value = null }
}

onMounted(() => {
  if (!cached) load()
})
</script>

<style scoped>
.manage-search { width: 220px; }
.manage-count { font-size: 12px; color: var(--color-text-tertiary, #86868b); }
.tag-name { font-weight: 550; color: var(--el-color-primary, #18181b); }
.row-actions { display: inline-flex; gap: 6px; justify-content: flex-end; }
</style>
