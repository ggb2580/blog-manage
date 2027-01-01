<template>
  <div class="profile-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">个人设置</h2>
        <p class="page-sub">管理账号资料与登录密码</p>
      </div>
    </div>

    <el-card class="form-section" shadow="never" v-loading="loading">
      <template #header>
        <div class="section-head">
          <span class="section-title">账号资料</span>
          <span class="section-hint">用于后台右上角及前台展示</span>
        </div>
      </template>
      <el-form :model="profile" label-width="90px" class="settings-form" @submit.prevent>
        <el-form-item label="用户名">
          <el-input :model-value="profile.username" disabled />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="profile.nickname" maxlength="50" placeholder="显示名称" @keyup.enter="saveProfile" />
        </el-form-item>
        <el-form-item label="头像地址">
          <div class="avatar-row">
            <el-avatar :size="40" :src="profile.avatar || undefined" class="avatar-preview">
              <el-icon><UserFilled /></el-icon>
            </el-avatar>
            <el-input v-model="profile.avatar" maxlength="255" placeholder="可留空，使用站点默认头像" clearable />
            <el-upload
              :show-file-list="false"
              :before-upload="beforeAvatarUpload"
              :http-request="uploadAvatar"
              accept="image/png,image/jpg,image/jpeg,image/gif,image/webp"
            >
              <el-button size="small" :loading="uploadingAvatar">上传图片</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <el-form-item label="个人简介">
          <el-input v-model="profile.bio" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存资料</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="form-section" shadow="never">
      <template #header>
        <div class="section-head">
          <span class="section-title">修改密码</span>
          <span class="section-hint">修改成功后当前登录状态保持有效</span>
        </div>
      </template>
      <el-form :model="passwordForm" label-width="90px" class="settings-form" @submit.prevent>
        <el-form-item label="原密码">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password autocomplete="current-password" placeholder="输入当前密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password autocomplete="new-password" placeholder="至少 8 位，建议混合大小写与数字" maxlength="64" />
          <div v-if="passwordForm.newPassword" class="pwd-meter" :data-tone="strength.tone" aria-live="polite">
            <span v-for="n in 4" :key="n" class="pwd-meter-bar" :class="{ 'is-on': n <= strength.score }" />
            <span class="pwd-meter-label">{{ strength.label }}</span>
          </div>
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            show-password
            autocomplete="new-password"
            placeholder="再次输入新密码"
            @keyup.enter="savePassword"
          />
          <p v-if="confirmMismatch" class="field-error">两次输入的新密码不一致</p>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingPassword" @click="savePassword">修改密码</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="form-section" shadow="never" v-loading="loadingLogins">
      <template #header>
        <div class="section-head">
          <span class="section-title">最近登录</span>
          <span class="section-hint">最近 5 次登录记录，如发现异常请及时修改密码</span>
        </div>
      </template>
      <div v-if="recentLogins.length" class="login-list">
        <div v-for="log in recentLogins" :key="log.id" class="login-row">
          <span class="login-dot" :class="log.success ? 'is-success' : 'is-fail'" />
          <div class="login-main">
            <div class="login-line">
              <span class="login-ip">{{ log.ipAddress || '未知 IP' }}</span>
              <el-tag :type="log.success ? 'success' : 'danger'" size="small">{{ log.success ? '成功' : '失败' }}</el-tag>
              <span v-if="log.failReason" class="login-reason">{{ log.failReason }}</span>
            </div>
            <div class="login-ua" :title="log.userAgent || ''">{{ log.userAgent || '-' }}</div>
          </div>
          <span class="login-time">{{ formatDateTime(log.createdAt, { seconds: false }) }}</span>
        </div>
      </div>
      <el-empty v-else description="暂无登录记录" :image-size="60" />
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { UserFilled } from '@element-plus/icons-vue'
import { getProfile, updateProfile, changePassword } from '../../api/auth'
import { toast } from '../../composables/useToast'
import request from '../../api/request'
import { formatDateTime } from '../../utils/datetime'

const recentLogins = ref([])
const loadingLogins = ref(false)

async function loadRecentLogins() {
  loadingLogins.value = true
  try {
    const res = await request.get('/api/admin/access/login-logs', { params: { page: 1, size: 5 } })
    if (res.code === 200) recentLogins.value = res.data?.records || []
  } catch {
    /* 登录记录加载失败不影响资料编辑 */
  } finally {
    loadingLogins.value = false
  }
}

const uploadingAvatar = ref(false)

function beforeAvatarUpload(file) {
  const validTypes = ['image/png', 'image/jpg', 'image/jpeg', 'image/gif', 'image/webp']
  if (!validTypes.includes(file.type)) {
    toast.error('仅支持 png / jpg / gif / webp 图片')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    toast.error('头像图片不能超过 5MB')
    return false
  }
  return true
}

async function uploadAvatar(options) {
  if (uploadingAvatar.value) return
  uploadingAvatar.value = true
  const formData = new FormData()
  formData.append('file', options.file)
  try {
    const res = await request.post('/api/admin/upload/image', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.code === 200) {
      profile.avatar = res.data.url
      toast.success('头像已上传，点击「保存资料」生效')
    }
  } catch {
    toast.error('头像上传失败')
  } finally {
    uploadingAvatar.value = false
  }
}

const loading = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)

const profile = reactive({ username: '', nickname: '', avatar: '', bio: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const confirmMismatch = computed(
  () => passwordForm.confirmPassword.length > 0 && passwordForm.newPassword !== passwordForm.confirmPassword
)

/** 简易密码强度：长度 + 字符种类，4 格对应弱/一般/较强/强 */
const strength = computed(() => {
  const pwd = passwordForm.newPassword
  if (!pwd) return { score: 0, label: '', tone: 'none' }
  let score = 0
  if (pwd.length >= 8) score += 1
  if (pwd.length >= 12) score += 1
  const kinds = [/[a-z]/, /[A-Z]/, /\d/, /[^A-Za-z0-9]/].filter((re) => re.test(pwd)).length
  if (kinds >= 2) score += 1
  if (kinds >= 3) score += 1
  score = Math.max(1, Math.min(4, score))
  const labels = { 1: '弱', 2: '一般', 3: '较强', 4: '强' }
  const tones = { 1: 'weak', 2: 'fair', 3: 'good', 4: 'strong' }
  return { score, label: labels[score], tone: tones[score] }
})

async function loadProfile() {
  loading.value = true
  try {
    const res = await getProfile()
    if (res.code === 200 && res.data) {
      Object.assign(profile, { nickname: '', avatar: '', bio: '', ...res.data })
    }
  } catch { /* 请求拦截器已提示 */ } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (savingProfile.value) return
  savingProfile.value = true
  try {
    const res = await updateProfile({
      nickname: String(profile.nickname || '').trim(),
      avatar: String(profile.avatar || '').trim(),
      bio: profile.bio
    })
    if (res.code === 200) toast.success('资料已保存')
  } catch { /* 拦截器已提示 */ } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (savingPassword.value) return
  if (!passwordForm.oldPassword || !passwordForm.newPassword) {
    toast.warning('请填写原密码和新密码')
    return
  }
  if (passwordForm.newPassword.length < 8) {
    toast.warning('新密码至少需要 8 位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    toast.warning('两次输入的新密码不一致')
    return
  }
  savingPassword.value = true
  try {
    const res = await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    if (res.code === 200) {
      toast.success('密码已修改', { description: '下次登录请使用新密码' })
      passwordForm.oldPassword = ''
      passwordForm.newPassword = ''
      passwordForm.confirmPassword = ''
    }
  } catch { /* 原密码错误等由拦截器提示 */ } finally {
    savingPassword.value = false
  }
}

onMounted(() => {
  loadProfile()
  loadRecentLogins()
})
</script>

<style scoped>
.profile-page { max-width: 760px; margin: 0 auto; }
.form-section { margin-bottom: 18px; border-radius: 16px; }
.section-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; }
.section-title { font-weight: 600; font-size: 14px; color: var(--color-text-primary); }
.section-hint { font-size: 12px; color: var(--color-text-tertiary, #86868b); }
.avatar-row { display: flex; align-items: center; gap: 10px; width: 100%; }
.avatar-row :deep(.el-input) { flex: 1; min-width: 0; }
.avatar-row :deep(.el-upload) { flex-shrink: 0; }
.avatar-preview { flex-shrink: 0; background: var(--admin-hover, rgba(0, 0, 0, 0.05)); color: var(--color-text-tertiary, #86868b); }
.pwd-meter { display: flex; align-items: center; gap: 4px; width: 100%; margin-top: 6px; }
.pwd-meter-bar {
  height: 4px;
  flex: 1;
  max-width: 62px;
  border-radius: 99px;
  background: var(--admin-border, rgba(0, 0, 0, 0.1));
  transition: background-color 0.2s ease;
}
.pwd-meter-label { margin-left: 4px; font-size: 11.5px; color: var(--color-text-tertiary, #86868b); }
.pwd-meter[data-tone='weak'] .pwd-meter-bar.is-on { background: var(--admin-danger); }
.pwd-meter[data-tone='fair'] .pwd-meter-bar.is-on { background: var(--admin-warning); }
.pwd-meter[data-tone='good'] .pwd-meter-bar.is-on { background: var(--admin-success); }
.pwd-meter[data-tone='strong'] .pwd-meter-bar.is-on { background: var(--admin-success); }
.field-error { margin: 4px 0 0; font-size: 12px; color: var(--admin-danger); }
.login-list { display: flex; flex-direction: column; }
.login-row {
  display: flex; align-items: center; gap: 12px; padding: 10px 0;
  border-bottom: 1px solid var(--admin-border);
}
.login-row:last-child { border-bottom: none; }
.login-dot { width: 8px; height: 8px; border-radius: 50%; flex-shrink: 0; }
.login-dot.is-success { background: var(--el-color-success); }
.login-dot.is-fail { background: var(--el-color-danger); }
.login-main { flex: 1; min-width: 0; }
.login-line { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.login-ip { font-family: var(--font-mono); font-size: 12.5px; font-weight: 550; color: var(--color-text-primary); }
.login-reason { font-size: 12px; color: var(--color-text-tertiary); }
.login-ua { margin-top: 3px; font-size: 11.5px; color: var(--color-text-tertiary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.login-time { font-size: 12px; color: var(--color-text-secondary); white-space: nowrap; font-variant-numeric: tabular-nums; }
</style>
