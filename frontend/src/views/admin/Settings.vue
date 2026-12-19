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
          <span class="section-title">首页设置</span>
        </template>

        <el-form-item label="站点头像">
          <div class="upload-area">
            <img :src="form.siteAvatar || '/avatar-default.svg'" class="avatar-preview" alt="头像预览" />
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              :before-upload="beforeImageUpload"
              :on-success="handleAvatarSuccess"
              :on-error="handleUploadError"
              accept="image/png,image/jpeg,image/gif,image/webp"
            >
              <el-button type="primary" plain>
                <el-icon><Plus /></el-icon> 上传头像
              </el-button>
            </el-upload>
            <el-button v-if="form.siteAvatar" size="small" type="danger" plain @click="form.siteAvatar = ''">恢复默认</el-button>
          </div>
          <div class="form-tip">显示在侧边栏与关于页，建议使用正方形图片</div>
        </el-form-item>

        <el-form-item label="侧边栏简介">
          <el-input v-model="form.homeBio" type="textarea" :rows="3" placeholder="展示在首页侧边栏头像下方，留空则不显示" maxlength="200" show-word-limit />
        </el-form-item>

        <el-form-item label="建站日期">
          <el-date-picker
            v-model="form.siteStartDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择建站日期"
            :clearable="false"
            style="width: 200px"
          />
          <div class="form-tip">用于计算首页与页脚的「已运行天数」</div>
        </el-form-item>

        <el-form-item label="首页公告">
          <div class="row-list">
            <div v-for="(item, idx) in form.announcements" :key="idx" class="row-item">
              <el-input v-model="item.text" placeholder="公告内容，例如：评论系统已开放" maxlength="100" />
              <el-button type="danger" plain :icon="Delete" circle title="删除" @click="form.announcements.splice(idx, 1)" />
            </div>
            <el-button size="small" :icon="Plus" @click="form.announcements.push({ text: '' })">添加公告</el-button>
          </div>
        </el-form-item>

        <el-form-item label="快捷链接">
          <div class="row-list">
            <div v-for="(link, idx) in form.links" :key="idx" class="row-item">
              <el-input v-model="link.label" placeholder="名称（如 分类浏览）" style="width: 160px" />
              <el-input v-model="link.url" placeholder="链接（站内 /categories 或 https://...）" />
              <el-button type="danger" plain :icon="Delete" circle title="删除" @click="form.links.splice(idx, 1)" />
            </div>
            <el-button size="small" :icon="Plus" @click="form.links.push({ label: '', url: '' })">添加快捷链接</el-button>
            <div class="form-tip">以 / 开头为站内跳转，http(s):// 开头为外部链接，其他格式会被忽略</div>
          </div>
        </el-form-item>
      </el-card>

      <el-card class="form-section" shadow="never">
        <template #header>
          <span class="section-title">音乐播放器</span>
        </template>

        <el-form-item label="启用播放器">
          <el-switch v-model="form.musicEnabled" />
          <span class="form-tip inline-tip">关闭后首页不再显示音乐播放器</span>
        </el-form-item>

        <el-form-item label="播放列表">
          <div class="song-list">
            <div v-for="(song, idx) in form.songs" :key="idx" class="song-card">
              <div class="song-cover">
                <img v-if="song.cover" :src="song.cover" alt="" @error="song.cover = ''" />
                <span v-else>♪</span>
              </div>
              <div class="song-fields">
                <div class="song-row">
                  <el-input v-model="song.title" placeholder="歌曲名" maxlength="60" />
                  <el-input v-model="song.artist" placeholder="歌手" maxlength="60" />
                </div>
                <div class="song-row">
                  <el-input v-model="song.src" placeholder="音频地址，或点击右侧上传音频" />
                  <el-upload
                    :action="audioUploadUrl"
                    :headers="uploadHeaders"
                    :show-file-list="false"
                    :before-upload="beforeAudioUpload"
                    :on-success="(res, file) => handleAudioSuccess(res, idx, file)"
                    :on-error="handleAudioError"
                    accept=".mp3,.wav,.ogg,.m4a,.flac,.aac,audio/*"
                  >
                    <el-button type="primary" plain>上传音频</el-button>
                  </el-upload>
                </div>
                <div class="song-row">
                  <el-input v-model="song.cover" placeholder="封面图片地址（可选）" />
                  <el-upload
                    :action="uploadUrl"
                    :headers="uploadHeaders"
                    :show-file-list="false"
                    :before-upload="beforeImageUpload"
                    :on-success="(res) => handleCoverSuccess(res, idx)"
                    :on-error="handleUploadError"
                    accept="image/png,image/jpeg,image/gif,image/webp"
                  >
                    <el-button plain>上传封面</el-button>
                  </el-upload>
                </div>
              </div>
              <div class="song-ops">
                <el-button size="small" :disabled="idx === 0" @click="moveSong(idx, -1)">上移</el-button>
                <el-button size="small" :disabled="idx === form.songs.length - 1" @click="moveSong(idx, 1)">下移</el-button>
                <el-button size="small" type="danger" plain @click="form.songs.splice(idx, 1)">删除</el-button>
              </div>
            </div>
            <el-button size="small" :icon="Plus" @click="addSong">添加歌曲</el-button>
            <div class="form-tip">支持 mp3 / wav / ogg / m4a / flac / aac，单个文件不超过 20MB；音频地址留空的歌曲不会保存</div>
          </div>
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
              :before-upload="beforeImageUpload"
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
          <div class="form-tip">支持 Markdown 语法，将在 /about 页面渲染</div>
        </el-form-item>
        <el-form-item label="社交链接">
          <div class="social-list">
            <div v-for="(link, idx) in form.socialLinks" :key="idx" class="row-item">
              <el-input v-model="link.label" placeholder="名称（如 GitHub）" style="width: 140px" />
              <el-input v-model="link.url" placeholder="链接地址" />
              <el-button type="danger" plain :icon="Delete" circle title="删除" @click="removeSocial(idx)" />
            </div>
            <el-button size="small" :icon="Plus" @click="addSocial">添加链接</el-button>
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
import { Plus, Delete } from '@element-plus/icons-vue'
import { useSiteStore } from '../../stores/site'
import { getSiteSettings, updateSiteSettings } from '../../api/settings'

const siteStore = useSiteStore()
const formRef = ref(null)
const saving = ref(false)

const PRESET_COLORS = [
  '#0071e3', '#667eea', '#764ba2', '#f093fb', '#f5576c',
  '#4facfe', '#00f2fe', '#43e97b', '#38f9d7', '#fa709a',
  '#fee140', '#a18cd1', '#fbc2eb', '#30cfd0', '#330867'
]

const MAX_IMAGE_SIZE = 5 * 1024 * 1024
const MAX_AUDIO_SIZE = 20 * 1024 * 1024

const form = reactive({
  siteTitle: '个人博客',
  siteDescription: '',
  siteAvatar: '',
  homeBio: '',
  siteStartDate: '2025-01-01',
  announcements: [],
  links: [],
  musicEnabled: true,
  songs: [],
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

function addSong() {
  form.songs.push({ title: '', artist: '', cover: '', src: '' })
}

function moveSong(idx, dir) {
  const target = idx + dir
  if (target < 0 || target >= form.songs.length) return
  const [item] = form.songs.splice(idx, 1)
  form.songs.splice(target, 0, item)
}

const uploadUrl = computed(() => {
  const base = import.meta.env.VITE_API_BASE_URL || ''
  return `${base}/api/admin/upload/image`
})

const audioUploadUrl = computed(() => {
  const base = import.meta.env.VITE_API_BASE_URL || ''
  return `${base}/api/admin/upload/audio`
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

function beforeImageUpload(file) {
  if (file.size > MAX_IMAGE_SIZE) {
    ElMessage.warning('图片不能超过 5MB')
    return false
  }
  return true
}

function beforeAudioUpload(file) {
  if (file.size > MAX_AUDIO_SIZE) {
    ElMessage.warning('音频文件不能超过 20MB')
    return false
  }
  return true
}

function handleUploadSuccess(res) {
  if (res.code === 200 && res.data?.url) {
    form.bgImage = res.data.url
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error(res.message || '上传失败')
  }
}

function handleAvatarSuccess(res) {
  if (res.code === 200 && res.data?.url) {
    form.siteAvatar = res.data.url
    ElMessage.success('头像上传成功')
  } else {
    ElMessage.error(res.message || '上传失败')
  }
}

function handleCoverSuccess(res, idx) {
  const song = form.songs[idx]
  if (!song) return
  if (res.code === 200 && res.data?.url) {
    song.cover = res.data.url
    ElMessage.success('封面上传成功')
  } else {
    ElMessage.error(res.message || '上传失败')
  }
}

function handleAudioSuccess(res, idx, file) {
  const song = form.songs[idx]
  if (!song) return
  if (res.code === 200 && res.data?.url) {
    song.src = res.data.url
    if (!song.title && file?.name) {
      song.title = file.name.replace(/\.[^.]+$/, '')
    }
    ElMessage.success('音频上传成功')
  } else {
    ElMessage.error(res.message || '上传失败')
  }
}

function handleUploadError() {
  ElMessage.error('上传失败，请检查文件格式或大小')
}

function handleAudioError() {
  ElMessage.error('音频上传失败，请检查文件格式或大小')
}

async function handleSave() {
  saving.value = true
  try {
    const settings = {
      site_title: form.siteTitle,
      site_description: form.siteDescription,
      site_avatar: form.siteAvatar,
      home_bio: form.homeBio.trim(),
      site_start_date: form.siteStartDate || '2025-01-01',
      home_announcements: JSON.stringify(
        form.announcements.map(item => item.text.trim()).filter(Boolean)
      ),
      home_links: JSON.stringify(
        form.links
          .map(link => ({ label: link.label.trim(), url: link.url.trim() }))
          .filter(link => link.label && link.url)
      ),
      music_enabled: String(form.musicEnabled),
      music_playlist: JSON.stringify(
        form.songs
          .map(song => ({
            title: song.title.trim(),
            artist: song.artist.trim(),
            cover: song.cover.trim(),
            src: song.src.trim()
          }))
          .filter(song => song.src)
      ),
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
  // 进入设置页即校验后台登录态：令牌失效会被拦截器跳转到登录页，避免编辑完才保存失败
  try {
    const res = await getSiteSettings()
    if (res.code !== 200) return
  } catch {
    return
  }
  form.siteTitle = siteStore.siteTitle
  form.siteDescription = siteStore.siteDescription
  form.siteAvatar = siteStore.siteAvatar || ''
  form.homeBio = siteStore.homeBio || ''
  form.siteStartDate = siteStore.siteStartDate || '2025-01-01'
  form.announcements = (siteStore.homeAnnouncements || [])
    .filter(item => typeof item === 'string')
    .map(text => ({ text }))
  form.links = (siteStore.homeLinks || [])
    .filter(link => link && typeof link === 'object')
    .map(link => ({ label: link.label || '', url: link.url || '' }))
  form.musicEnabled = siteStore.musicEnabled !== false
  form.songs = (siteStore.musicPlaylist || [])
    .filter(song => song && typeof song === 'object')
    .map(song => ({
      title: song.title || '',
      artist: song.artist || '',
      cover: song.cover || '',
      src: song.src || ''
    }))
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
  max-width: 860px;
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
.form-tip {
  width: 100%;
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
  margin-top: 4px;
  line-height: 1.5;
}
.inline-tip {
  width: auto;
  margin-top: 0;
  margin-left: 12px;
}
.avatar-preview {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid var(--color-border);
  background: var(--color-bg-elevated);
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
.row-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-start;
}
.row-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 8px;
}
.row-item .el-input {
  flex: 1;
  min-width: 0;
}
.song-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-start;
}
.song-card {
  width: 100%;
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-sm);
  background: var(--color-bg-elevated);
}
.song-cover {
  width: 64px;
  height: 64px;
  flex-shrink: 0;
  border-radius: 8px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.6rem;
  color: #fff;
  background: linear-gradient(135deg, #ff6b9d, #b388ff);
}
.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.song-fields {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.song-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.song-row .el-input {
  flex: 1;
  min-width: 0;
}
.song-ops {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex-shrink: 0;
}
.song-ops .el-button + .el-button {
  margin-left: 0;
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

@media (max-width: 768px) {
  .song-card {
    flex-wrap: wrap;
  }
  .song-ops {
    flex-direction: row;
    width: 100%;
  }
}
</style>
