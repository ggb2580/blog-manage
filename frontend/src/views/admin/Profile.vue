<template>
  <div class="profile-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">个人设置</h2>
        <p class="page-sub">管理账号资料与登录密码</p>
      </div>
    </div>

    <el-card class="form-section" shadow="never" v-loading="loading">
      <template #header><span class="section-title">账号资料</span></template>
      <el-form :model="profile" label-width="90px" class="settings-form" @submit.prevent>
        <el-form-item label="用户名">
          <el-input :model-value="profile.username" disabled />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="profile.nickname" maxlength="50" placeholder="显示名称" />
        </el-form-item>
        <el-form-item label="头像地址">
          <el-input v-model="profile.avatar" maxlength="255" placeholder="可留空，使用站点默认头像" />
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
      <template #header><span class="section-title">修改密码</span></template>
      <el-form :model="passwordForm" label-width="90px" class="settings-form" @submit.prevent>
        <el-form-item label="原密码">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password autocomplete="current-password" placeholder="输入当前密码" />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="passwordForm.newPassword" type="password" show-password autocomplete="new-password" placeholder="至少 8 位" maxlength="64" />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password autocomplete="new-password" placeholder="再次输入新密码" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="savingPassword" @click="savePassword">修改密码</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile, changePassword } from '../../api/auth'

const loading = ref(false)
const savingProfile = ref(false)
const savingPassword = ref(false)

const profile = reactive({ username: '', nickname: '', avatar: '', bio: '' })
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function loadProfile() {
  loading.value = true
  try {
    const res = await getProfile()
    if (res.code === 200 && res.data) {
      Object.assign(profile, res.data)
    }
  } catch { /* 请求拦截器已提示 */ } finally {
    loading.value = false
  }
}

async function saveProfile() {
  savingProfile.value = true
  try {
    const res = await updateProfile({
      nickname: profile.nickname,
      avatar: profile.avatar,
      bio: profile.bio
    })
    if (res.code === 200) ElMessage.success('资料已保存')
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (!passwordForm.oldPassword || !passwordForm.newPassword) {
    ElMessage.warning('请填写原密码和新密码')
    return
  }
  if (passwordForm.newPassword.length < 8) {
    ElMessage.warning('新密码至少需要 8 位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  savingPassword.value = true
  try {
    const res = await changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    if (res.code === 200) {
      ElMessage.success('密码已修改')
      passwordForm.oldPassword = ''
      passwordForm.newPassword = ''
      passwordForm.confirmPassword = ''
    }
  } finally {
    savingPassword.value = false
  }
}

onMounted(loadProfile)
</script>

<style scoped>
.profile-page { max-width: 760px; margin: 0 auto; }
.form-section { margin-bottom: 18px; border-radius: 16px; }
.section-title { font-weight: 600; font-size: 14px; color: var(--color-text-primary); }
</style>
