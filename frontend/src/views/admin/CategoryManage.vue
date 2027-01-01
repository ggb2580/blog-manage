<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">分类管理</h2>
        <p class="page-sub">维护文章分类，用于前台按主题组织内容</p>
      </div>
      <el-button type="primary" @click="showDialog(null)"><el-icon style="margin-right: 5px;"><Plus /></el-icon>新增分类</el-button>
    </div>
    <div class="admin-card table-card">
      <AdminTable
        :columns="columns"
        :rows="filtered"
        :loading="showLoading"
        :loading-rows="4"
        v-model:sort="sortState"
        storage-key="admin.categories"
        :empty-text="keyword ? '没有匹配的分类' : '暂无分类，点击右上角新增'"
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
          <span v-if="keyword" class="manage-count">共 {{ filtered.length }} / {{ categories.length }} 项</span>
        </template>
        <template #cell-name="{ row }">
          <span class="cat-name">{{ row.name }}</span>
        </template>
        <template #cell-actions="{ row }">
          <div class="row-actions">
            <el-button size="small" @click="showDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" plain :loading="deletingId === row.id" @click="handleDelete(row)">删除</el-button>
          </div>
        </template>
      </AdminTable>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑分类' : '新增分类'" width="420px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="64px" @submit.prevent>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" maxlength="30" show-word-limit @keyup.enter="handleSave" />
        </el-form-item>
        <el-form-item label="别名" prop="slug">
          <el-input v-model="form.slug" maxlength="50" placeholder="用于前台 URL，如 tech" @keyup.enter="handleSave" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" />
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
import { createCategory, updateCategory, deleteCategory } from '../../api/category'
import { peekCategories, getCategoriesCached } from '../../api/content'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { toast } from '../../composables/useToast'
import { Plus, Search } from '@element-plus/icons-vue'
import AdminTable from '../../components/common/AdminTable.vue'

// 路由守卫/菜单悬停已预取分类数据时用缓存首帧直接渲染
const cached = peekCategories()
const categories = ref(cached || [])
const loading = ref(!cached)
const showLoading = useDelayedShow(computed(() => loading.value))
const dialogVisible = ref(false)
const saving = ref(false)
const deletingId = ref(null)
const editing = ref(null)
const formRef = ref(null)
const keyword = ref('')
const sortState = ref({ key: 'sortOrder', order: 'asc' })

const columns = [
  { key: 'name', label: '名称', minWidth: 160 },
  { key: 'slug', label: '别名', minWidth: 160 },
  { key: 'sortOrder', label: '排序', width: 96, align: 'center', sortable: true },
  { key: 'actions', label: '操作', width: 180, align: 'right', hideable: false }
]

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return categories.value
  return categories.value.filter((c) =>
    String(c.name || '').toLowerCase().includes(kw) || String(c.slug || '').toLowerCase().includes(kw)
  )
})

const form = reactive({ name: '', slug: '', sortOrder: 0 })
const rules = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  slug: [{ required: true, message: '请输入别名', trigger: 'blur' }]
}

async function load() {
  const hit = peekCategories()
  if (hit) { categories.value = hit; return }
  loading.value = true
  try {
    const res = await getCategoriesCached()
    if (res.code === 200) categories.value = res.data
  } catch {
    /* 请求拦截器已提示 */
  } finally { loading.value = false }
}

function showDialog(row) {
  editing.value = row
  formRef.value?.clearValidate()
  if (row) {
    form.name = row.name
    form.slug = row.slug
    form.sortOrder = row.sortOrder ?? 0
  } else {
    form.name = ''
    form.slug = ''
    form.sortOrder = 0
  }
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
    const payload = { name: form.name.trim(), slug: form.slug.trim(), sortOrder: form.sortOrder }
    if (editing.value) {
      await updateCategory(editing.value.id, payload)
      toast.success('分类已更新')
    } else {
      await createCategory(payload)
      toast.success('分类已创建')
    }
    dialogVisible.value = false
    await load()
  } catch {
    /* 重名/参数错误等由请求拦截器统一提示 */
  } finally { saving.value = false }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」？若分类下仍有文章将无法删除。`, '删除分类', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  deletingId.value = row.id
  try {
    await deleteCategory(row.id)
    toast.success(`已删除分类「${row.name}」`)
    await load()
  } catch {
    /* 分类下仍有文章等错误由拦截器提示 */
  } finally { deletingId.value = null }
}

onMounted(() => {
  if (!cached) load()
})
</script>

<style scoped>
.manage-search { width: 220px; }
.manage-count { font-size: 12px; color: var(--color-text-tertiary, #86868b); }
.cat-name { font-weight: 550; }
.row-actions { display: inline-flex; gap: 6px; justify-content: flex-end; }
</style>
