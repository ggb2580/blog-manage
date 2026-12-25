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
    <el-table :data="categories" v-loading="showLoading" stripe>
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="slug" label="别名" />
      <el-table-column prop="sortOrder" label="排序" width="90" align="center" />
      <el-table-column label="操作" width="180" align="right">
        <template #default="{ row }">
          <el-button size="small" @click="showDialog(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑分类' : '新增分类'" width="420px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="64px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="别名" prop="slug">
          <el-input v-model="form.slug" />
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { createCategory, updateCategory, deleteCategory } from '../../api/category'
import { peekCategories, getCategoriesCached } from '../../api/content'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { Plus } from '@element-plus/icons-vue'

// 路由守卫/菜单悬停已预取分类数据时用缓存首帧直接渲染
const cached = peekCategories()
const categories = ref(cached || [])
const loading = ref(!cached)
const showLoading = useDelayedShow(computed(() => loading.value))
const dialogVisible = ref(false)
const saving = ref(false)
const editing = ref(null)
const formRef = ref(null)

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
  } finally { loading.value = false }
}

function showDialog(row) {
  editing.value = row
  if (row) {
    form.name = row.name
    form.slug = row.slug
    form.sortOrder = row.sortOrder
  } else {
    form.name = ''
    form.slug = ''
    form.sortOrder = 0
  }
  dialogVisible.value = true
}

async function handleSave() {
  await formRef.value?.validate()
  saving.value = true
  try {
    if (editing.value) {
      await updateCategory(editing.value.id, { ...form })
      ElMessage.success('已更新')
    } else {
      await createCategory({ ...form })
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    load()
  } finally { saving.value = false }
}

async function handleDelete(row) {
  await ElMessageBox.confirm(`确定删除「${row.name}」？`, '提示')
  await deleteCategory(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(() => {
  if (!cached) load()
})
</script>
