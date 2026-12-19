<template>
  <div class="settings-page">
    <h2 class="page-title">系统设置</h2>

    <el-form
      ref="formRef"
      :model="form"
      label-width="120px"
      class="settings-form"
      @submit.prevent
    >
      <el-card class="form-section" shadow="never">
        <template #header>
          <span class="section-title">站点信息</span>
        </template>
        <el-form-item label="站点标题" prop="siteTitle">
          <el-input v-model="form.siteTitle" placeholder="输入博客标题" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="站点描述" prop="siteDescription">
          <el-input v-model="form.siteDescription" type="textarea" :rows="3" placeholder="一段简短的描述" maxlength="200" show-word-limit />
        </el-form-item>
      </el-card>

      <el-card class="form-section" shadow="never">
        <template #header>
          <span class="section-title">背景设置</span>
        </template>

        <el-form-item label="背景类型">
          <el-radio-group v-model="form.bgType" class="bg-type-group">
            <el-radio-button value="gradient">
              <div class="type-option">
                <span class="type-icon type-gradient" />
                <span>渐变动画</span>
              </div>
            </el-radio-button>
            <el-radio-button value="particles">
              <div class="type-option">
                <span class="type-icon type-particles" />
                <span>粒子动画</span>
              </div>
            </el-radio-button>
            <el-radio-button value="solid">
              <div class="type-option">
                <span class="type-icon type-solid" />
                <span>纯色</span>
              </div>
            </el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="颜色一">
          <el-color-picker v-model="form.color1" show-alpha :predefine="PRESET_COLORS" />
        </el-form-item>

        <el-form-item label="颜色二">
          <el-color-picker v-model="form.color2" show-alpha :predefine="PRESET_COLORS" />
        </el-form-item>

        <el-form-item v-if="form.bgType === 'particles'" label="粒子数量">
          <el-slider v-model="particleCount" :min="20" :max="120" :step="10" show-input style="width: 240px" />
        </el-form-item>

        <el-form-item label="背景图片">
          <div class="upload-area">
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              :on-success="handleUploadSuccess"
              :on-error="handleUploadError"
              accept="image/png,image/jpeg,image/gif,image/webp"
              class="bg-uploader"
            >
              <el-button type="primary" plain>
                <el-icon><Plus /></el-icon> 选择图片
              </el-button>
            </el-upload>
            <span class="upload-hint">建议尺寸 1920×1080 以上，将覆盖其他效果</span>
          </div>
          <div v-if="form.bgImage" class="uploaded-preview">
            <img :src="form.bgImage" class="preview-thumb" />
            <el-button size="small" type="danger" plain @click="form.bgImage = ''">移除</el-button>
          </div>
        </el-form-item>
      </el-card>

      <el-card class="form-section" shadow="never">
        <template #header>
          <span class="section-title">关于页面</span>
        </template>
        <el-form-item label="关于内容">
          <el-input v-model="form.aboutContent" type="textarea" :rows="10" placeholder="支持 Markdown 格式&#10;可以写个人介绍、博客历程、联系方式等" maxlength="10000" show-word-limit />
          <div class="form-tip" style="font-size: var(--font-size-xs); color: var(--color-text-tertiary); margin-top: 4px;">支持 Markdown 语法，将在 /about 页面渲染</div>
        </el-form-item>
        <el-form-item label="社交链接">
          <div class="social-list">
            <div v-for="(link, idx) in form.socialLinks" :key="idx" class="social-row" style="display: flex; gap: 8px; margin-bottom: 8px; align-items: center;">
              <el-input v-model="link.label" placeholder="名称（如 GitHub）" style="width: 140px" />
              <el-input v-model="link.url" placeholder="链接地址" style="width: 260px" />
              <el-button type="danger" size="small" @click="removeSocial(idx)">移除</el-button>
            </div>
            <el-button size="small" @click="addSocial">+ 添加链接</el-button>
          </div>
        </el-form-item>
      </el-card>

      <el-card class="form-section" shadow="never">
        <template #header>
          <span class="section-title">实时预览</span>
        </template>
        <div class="live-preview" :style="previewStyle" />
      </el-card>

      <div class="form-actions">
        <el-button type="primary" size="large" @click="handleSave" :loading="saving">保存设置</el-button>
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useSiteStore } from '../../stores/site'
import { updateSiteSettings } from '../../api/settings'

const siteStore = useSiteStore()
const formRef = ref(null)
const saving = ref(false)

const PRESET_COLORS = [
  '#0071e3', '#667eea', '#764ba2', '#f093fb', '#f5576c',
  '#4facfe', '#00f2fe', '#43e97b', '#38f9d7', '#fa709a',
  '#fee140', '#a18cd1', '#fbc2eb', '#30cfd0', '#330867'
]

const form = reactive({
  siteTitle: '个人博客',
  siteDescription: '',
  bgType: 'gradient',
  color1: '#667eea',
  color2: '#764ba2',
  bgImage: '',
  aboutContent: '',
  socialLinks: []
})

const particleCount = ref(60)

function addSocial() {
  form.socialLinks.push({ label: '', url: '' })
}
function removeSocial(idx) {
  form.socialLinks.splice(idx, 1)
}

const uploadUrl = computed(() => {
  const base = import.meta.env.VITE_API_BASE_URL || ''
  return `${base}/api/admin/upload/image`
})

const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

const previewStyle = computed(() => {
  if (form.bgType === 'gradient') {
    return {
      background: `linear-gradient(135deg, ${form.color1}, ${form.color2})`,
      backgroundSize: '400% 400%',
      animation: 'previewShift 3s ease infinite',
    }
  }
  if (form.bgType === 'solid') {
    return { background: form.color1 }
  }
  return {
    background: `linear-gradient(135deg, ${form.color1}, ${form.color2})`,
  }
})

function handleUploadSuccess(res) {
  if (res.code === 200 && res.data?.url) {
    form.bgImage = res.data.url
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error(res.message || '上传失败')
  }
}

function handleUploadError() {
  ElMessage.error('图片上传失败')
}

async function handleSave() {
  saving.value = true
  try {
    const settings = {
      site_title: form.siteTitle,
      site_description: form.siteDescription,
      bg_type: form.bgType,
      bg_colors: JSON.stringify([form.color1, form.color2]),
      bg_image: form.bgImage,
      about_content: form.aboutContent,
      about_social: JSON.stringify(form.socialLinks.filter(l => l.label && l.url)),
    }
    if (form.bgType === 'particles') {
      settings.particle_count = String(particleCount.value)
    }
    const res = await updateSiteSettings(settings)
    if (res.code === 200) {
      ElMessage.success('设置已保存')
      await siteStore.fetchSettings()
    } else {
      ElMessage.error(res.message || '保存失败')
    }
  } catch (e) {
    ElMessage.error('保存失败: ' + (e.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  if (!siteStore.loaded) {
    await siteStore.fetchSettings()
  }
  form.siteTitle = siteStore.siteTitle
  form.siteDescription = siteStore.siteDescription
  form.bgType = siteStore.bgType
  form.bgImage = siteStore.bgImage || ''
  form.aboutContent = siteStore.aboutContent || ''
  const rawSocial = siteStore.aboutSocial
  if (rawSocial) {
    try {
      const parsed = typeof rawSocial === 'string' ? JSON.parse(rawSocial) : rawSocial
      form.socialLinks = Array.isArray(parsed) ? parsed : []
    } catch { form.socialLinks = [] }
  }
  const colors = siteStore.bgColors
  if (Array.isArray(colors) && colors.length >= 2) {
    form.color1 = colors[0]
    form.color2 = colors[1]
  }
})
</script>

<style scoped>
.settings-page {
  max-width: 720px;
  margin: 0 auto;
}
.page-title {
  font-size: var(--font-size-2xl);
  font-weight: 600;
  margin-bottom: var(--spacing-xl);
  color: var(--color-text-primary);
}
.form-section {
  margin-bottom: var(--spacing-lg);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);
  background: var(--color-bg-card);
}
.section-title {
  font-size: var(--font-size-base);
  font-weight: 600;
  color: var(--color-text-primary);
}
.bg-type-group {
  display: flex;
  gap: 8px;
}
.bg-type-group :deep(.el-radio-button__inner) {
  padding: 12px 20px;
  border-radius: var(--radius-sm) !important;
  border: 1px solid var(--color-border);
}
.type-option {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-size-sm);
}
.type-icon {
  display: inline-block;
  width: 24px;
  height: 24px;
  border-radius: 6px;
  flex-shrink: 0;
}
.type-gradient {
  background: linear-gradient(135deg, #667eea, #764ba2);
}
.type-particles {
  background: radial-gradient(circle, #667eea 2px, transparent 2px);
  background-size: 8px 8px;
  background-color: #1a1a2e;
}
.type-solid {
  background: #667eea;
}
.upload-area {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.upload-hint {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}
.uploaded-preview {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 12px;
}
.preview-thumb {
  width: 160px;
  height: 90px;
  object-fit: cover;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
}
.live-preview {
  width: 100%;
  height: 150px;
  border-radius: var(--radius-md);
  overflow: hidden;
}
.form-actions {
  text-align: center;
  padding: var(--spacing-xl) 0;
}

@keyframes previewShift {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}
</style>
