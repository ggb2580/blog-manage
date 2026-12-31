<template>
  <div class="login-page">
    <span class="login-orb login-orb--a" aria-hidden="true"></span>
    <span class="login-orb login-orb--b" aria-hidden="true"></span>

    <div class="login-card" :class="{ 'is-shake': shaking }">
      <div class="login-brand">
        <div class="brand-mark">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M20.24 12.24a6 6 0 0 0-8.49-8.49L5 10.5V19h8.5z" />
            <path d="M16 8 2 22" />
            <path d="M17.5 15H9" />
          </svg>
        </div>
        <div class="brand-text">
          <span class="brand-name">博客管理</span>
          <span class="brand-sub">Blog Studio</span>
        </div>
      </div>

      <h1 class="login-title">欢迎回来</h1>
      <p class="login-subtitle">登录后管理文章、评论与站点设置</p>

      <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" size="large" autocomplete="username" autofocus>
            <template #prefix>
              <svg class="field-icon" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
                <circle cx="12" cy="7" r="4" />
              </svg>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            size="large"
            show-password
            autocomplete="current-password"
            @keydown="trackCapsLock"
            @keyup="trackCapsLock"
            @blur="capsLock = false"
          >
            <template #prefix>
              <svg class="field-icon" viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <rect x="4" y="11" width="16" height="10" rx="2.5" />
                <path d="M8 11V8a4 4 0 0 1 8 0v3" />
              </svg>
            </template>
          </el-input>
        </el-form-item>
        <label class="remember-label">
          <input v-model="rememberUsername" type="checkbox" autocomplete="off" />
          <span>记住用户名</span>
        </label>
        <transition name="login-hint">
          <p v-if="capsLock" class="caps-hint" role="status">
            <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m6 10 6-6 6 6" /><path d="M8 10v8h8v-8" /><path d="M8 21h8" /></svg>
            大写锁定已开启，密码输入可能不生效
          </p>
        </transition>
        <el-form-item class="login-submit-item">
          <el-button class="login-button" type="primary" size="large" :loading="loading" @click="handleLogin">登录</el-button>
        </el-form-item>
      </el-form>

      <p class="login-foot">仅管理员可访问，请妥善保管账号密码</p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { toast } from '../composables/useToast'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { ADMIN_ROOT } from '../router/adminPath'

const router = useRouter()
const authStore = useAuthStore()
const formRef = ref(null)
const loading = ref(false)
const capsLock = ref(false)
const shaking = ref(false)

const REMEMBER_KEY = 'admin.rememberedUsername'
const rememberUsername = ref(false)
const form = reactive({ username: '', password: '' })
try {
  const saved = localStorage.getItem(REMEMBER_KEY)
  if (saved) {
    form.username = saved
    rememberUsername.value = true
  }
} catch { /* 隐私模式下忽略 */ }
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function trackCapsLock(e) {
  if (typeof e.getModifierState === 'function') {
    capsLock.value = e.getModifierState('CapsLock')
  }
}

function triggerShake() {
  shaking.value = true
  setTimeout(() => { shaking.value = false }, 420)
}

async function handleLogin() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  if (loading.value) return
  loading.value = true
  try {
    const res = await authStore.login(form.username.trim(), form.password)
    if (res.code === 200) {
      try {
        if (rememberUsername.value) localStorage.setItem(REMEMBER_KEY, form.username.trim())
        else localStorage.removeItem(REMEMBER_KEY)
      } catch { /* 隐私模式下忽略 */ }
      toast.success('登录成功', { description: '正在进入管理后台…' })
      router.push(ADMIN_ROOT)
    } else {
      triggerShake()
      toast.error(res.message || '用户名或密码错误')
    }
  } catch (e) {
    // 网络异常/服务未启动时拦截器已统一提示，这里不重复弹窗
    triggerShake()
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  position: relative;
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  padding: 24px;
  overflow: hidden;
  background-color: #f5f6fa;
  background-image:
    radial-gradient(680px 360px at 16% 8%, rgba(91, 99, 211, 0.14), transparent 62%),
    radial-gradient(620px 340px at 86% 92%, rgba(56, 189, 248, 0.12), transparent 62%),
    radial-gradient(420px 280px at 78% 10%, rgba(139, 92, 246, 0.08), transparent 64%),
    radial-gradient(rgba(17, 24, 46, 0.055) 1px, transparent 1px);
  background-size: auto, auto, auto, 24px 24px;
}

.login-orb { display: none; }

.login-card {
  position: relative;
  width: 396px;
  max-width: 100%;
  padding: 32px 32px 26px;
  border-radius: 18px;
  background: #ffffff;
  border: 1px solid rgba(17, 24, 46, 0.08);
  box-shadow: 0 2px 4px rgba(16, 24, 40, 0.04), 0 30px 70px -30px rgba(16, 24, 40, 0.3);
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}
.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #ffffff;
  background: linear-gradient(135deg, #6f78ee 0%, #5b63d3 48%, #4a4fc0 100%);
  box-shadow: 0 8px 18px -8px rgba(91, 99, 211, 0.65), inset 0 1px 0 rgba(255, 255, 255, 0.28);
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}
.brand-name {
  font-size: 14px;
  font-weight: 650;
  letter-spacing: -0.012em;
  color: #0f1320;
}
.brand-sub {
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: #8b93a7;
}

.login-title {
  margin-top: 26px;
  font-size: 23px;
  font-weight: 650;
  letter-spacing: -0.024em;
  color: #0f1320;
}
.login-subtitle {
  margin: 7px 0 22px;
  font-size: 13px;
  color: #6b7388;
}

.login-card :deep(.el-form-item) {
  margin-bottom: 14px;
}
.login-card :deep(.el-input__wrapper) {
  padding: 1px 12px;
  border-radius: 10px;
  background: #ffffff;
  box-shadow: 0 0 0 1px rgba(17, 24, 46, 0.13) inset;
  transition: box-shadow 0.16s ease;
}
.login-card :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(17, 24, 46, 0.26) inset;
}
.login-card :deep(.el-input__wrapper.is-focus) {
  background: #ffffff;
  box-shadow: 0 0 0 1px #5b63d3 inset, 0 0 0 3px rgba(91, 99, 211, 0.16);
}
.login-card :deep(.el-input__inner) {
  height: 40px;
  font-size: 14px;
  color: #0f1320;
}
.login-card :deep(.el-input__inner::placeholder) {
  color: #9aa2b4;
}
.field-icon {
  color: #9aa2b4;
  margin-right: 2px;
}

.login-submit-item {
  margin-top: 22px;
  margin-bottom: 0 !important;
}
.login-card :deep(.login-button) {
  width: 100%;
  height: 44px;
  border: none;
  border-radius: 10px;
  background-color: #5b63d3;
  background-image: linear-gradient(180deg, #6b74e6 0%, #5b63d3 55%, #5259cc 100%);
  color: #ffffff;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.22), 0 2px 4px rgba(42, 50, 140, 0.25), 0 12px 24px -12px rgba(91, 99, 211, 0.65);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.12em;
  text-indent: 0.12em;
  transition: filter 0.16s ease, opacity 0.16s ease, box-shadow 0.16s ease;
}
.login-card :deep(.login-button:hover),
.login-card :deep(.login-button:focus) {
  background-color: #4c54c6;
  background-image: linear-gradient(180deg, #6069e0 0%, #4f57c9 55%, #474ec0 100%);
  transform: none;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.2), 0 2px 4px rgba(42, 50, 140, 0.28), 0 14px 28px -12px rgba(91, 99, 211, 0.7);
}
.login-card :deep(.login-button:active) {
  background-color: #474fbe;
  background-image: none;
}

.remember-label {
  display: inline-flex; align-items: center; gap: 7px;
  margin: -2px 0 12px; cursor: pointer;
  font-size: 12.5px; color: #6b7388; user-select: none;
}
.remember-label input { accent-color: #5b63d3; width: 14px; height: 14px; cursor: pointer; }
[data-theme='dark'] .remember-label { color: #9aa3b7; }
[data-theme='dark'] .remember-label input { accent-color: #8590ff; }
.caps-hint {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: -8px 0 10px 2px;
  font-size: 12px;
  color: #b45309;
}
[data-theme='dark'] .caps-hint { color: #fbbf24; }
.login-hint-enter-active,
.login-hint-leave-active { transition: opacity 0.18s ease, transform 0.18s ease; }
.login-hint-enter-from,
.login-hint-leave-to { opacity: 0; transform: translateY(-4px); }

.login-card.is-shake { animation: login-shake 0.42s cubic-bezier(0.36, 0.07, 0.19, 0.97); }
@keyframes login-shake {
  10%, 90% { transform: translateX(-2px); }
  20%, 80% { transform: translateX(4px); }
  30%, 50%, 70% { transform: translateX(-6px); }
  40%, 60% { transform: translateX(6px); }
}
@media (prefers-reduced-motion: reduce) {
  .login-card.is-shake { animation: none; }
}

.login-foot {
  margin-top: 18px;
  text-align: center;
  font-size: 12px;
  color: #8b93a7;
  letter-spacing: 0.01em;
}

/* 暗色模式 */
[data-theme='dark'] .login-page {
  background-color: #08090d;
  background-image:
    radial-gradient(680px 380px at 16% 8%, rgba(96, 106, 236, 0.22), transparent 62%),
    radial-gradient(620px 360px at 86% 92%, rgba(124, 92, 240, 0.14), transparent 62%),
    radial-gradient(rgba(255, 255, 255, 0.055) 1px, transparent 1px);
  background-size: auto, auto, 24px 24px;
}
[data-theme='dark'] .login-card {
  background: #101218;
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.04), 0 2px 4px rgba(0, 0, 0, 0.5), 0 30px 70px -28px rgba(0, 0, 0, 0.85);
}
[data-theme='dark'] .brand-mark {
  background: linear-gradient(135deg, #7b85f5 0%, #5f6adf 48%, #4c56c9 100%);
  box-shadow: 0 8px 20px -8px rgba(95, 106, 223, 0.7), inset 0 1px 0 rgba(255, 255, 255, 0.26);
}
[data-theme='dark'] .brand-name,
[data-theme='dark'] .login-title { color: #f2f4fa; }
[data-theme='dark'] .brand-sub,
[data-theme='dark'] .login-subtitle { color: #9aa3b7; }
[data-theme='dark'] .login-card :deep(.el-input__wrapper) {
  background: #0c0e14;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.11) inset;
}
[data-theme='dark'] .login-card :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.24) inset;
}
[data-theme='dark'] .login-card :deep(.el-input__wrapper.is-focus) {
  background: #0c0e14;
  box-shadow: 0 0 0 1px #8590ff inset, 0 0 0 3px rgba(124, 133, 255, 0.24);
}
[data-theme='dark'] .login-card :deep(.el-input__inner) { color: #f2f4fa; }
[data-theme='dark'] .login-card :deep(.el-input__inner::placeholder) { color: #6b7388; }
[data-theme='dark'] .field-icon { color: #6b7388; }
[data-theme='dark'] .login-card :deep(.login-button) {
  background-color: #5f6adf;
  background-image: linear-gradient(180deg, #727df0 0%, #5f6adf 55%, #5660d4 100%);
  color: #ffffff;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.22), 0 2px 4px rgba(0, 0, 0, 0.4), 0 14px 28px -12px rgba(95, 106, 223, 0.7);
}
[data-theme='dark'] .login-card :deep(.login-button:hover),
[data-theme='dark'] .login-card :deep(.login-button:focus) {
  background-color: #6e79ea;
  background-image: linear-gradient(180deg, #7f89f6 0%, #6a75e6 55%, #5f6adf 100%);
}
[data-theme='dark'] .login-foot { color: #666e82; }
</style>
