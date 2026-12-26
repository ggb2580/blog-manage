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
          <el-input v-model="form.username" placeholder="用户名" size="large" autocomplete="username">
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

const form = reactive({ username: '', password: '' })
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
  background: #f7f7f8;
  background-image: radial-gradient(rgba(9, 9, 11, 0.07) 1px, transparent 1px);
  background-size: 22px 22px;
}

.login-orb { display: none; }

.login-card {
  position: relative;
  width: 392px;
  max-width: 100%;
  padding: 30px 30px 24px;
  border-radius: 16px;
  background: #ffffff;
  border: 1px solid rgba(9, 9, 11, 0.08);
  box-shadow: 0 1px 2px rgba(9, 9, 11, 0.04), 0 24px 60px -28px rgba(9, 9, 11, 0.22);
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}
.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #ffffff;
  background: #18181b;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}
.brand-name {
  font-size: 14px;
  font-weight: 620;
  letter-spacing: -0.01em;
  color: #09090b;
}
.brand-sub {
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: #a1a1aa;
}

.login-title {
  margin-top: 24px;
  font-size: 22px;
  font-weight: 650;
  letter-spacing: -0.022em;
  color: #09090b;
}
.login-subtitle {
  margin: 6px 0 20px;
  font-size: 13px;
  color: #71717a;
}

.login-card :deep(.el-form-item) {
  margin-bottom: 14px;
}
.login-card :deep(.el-input__wrapper) {
  padding: 1px 12px;
  border-radius: 8px;
  background: #ffffff;
  box-shadow: 0 0 0 1px rgba(9, 9, 11, 0.13) inset;
  transition: box-shadow 0.16s ease;
}
.login-card :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(9, 9, 11, 0.26) inset;
}
.login-card :deep(.el-input__wrapper.is-focus) {
  background: #ffffff;
  box-shadow: 0 0 0 1px #18181b inset, 0 0 0 3px rgba(9, 9, 11, 0.08);
}
.login-card :deep(.el-input__inner) {
  height: 40px;
  font-size: 14px;
  color: #09090b;
}
.login-card :deep(.el-input__inner::placeholder) {
  color: #a1a1aa;
}
.field-icon {
  color: #a1a1aa;
  margin-right: 2px;
}

.login-submit-item {
  margin-top: 20px;
  margin-bottom: 0 !important;
}
.login-card :deep(.login-button) {
  width: 100%;
  height: 42px;
  border: none;
  border-radius: 8px;
  background: #18181b;
  color: #ffffff;
  box-shadow: none;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.12em;
  text-indent: 0.12em;
  transition: background-color 0.16s ease, opacity 0.16s ease;
}
.login-card :deep(.login-button:hover),
.login-card :deep(.login-button:focus) {
  background: #2e2e33;
  transform: none;
  box-shadow: none;
}
.login-card :deep(.login-button:active) {
  background: #09090b;
}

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
  color: #a1a1aa;
  letter-spacing: 0.01em;
}

/* 暗色模式 */
[data-theme='dark'] .login-page {
  background: #09090b;
  background-image: radial-gradient(rgba(255, 255, 255, 0.06) 1px, transparent 1px);
  background-size: 22px 22px;
}
[data-theme='dark'] .login-card {
  background: #0f0f11;
  border-color: rgba(255, 255, 255, 0.08);
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.5), 0 24px 60px -24px rgba(0, 0, 0, 0.8);
}
[data-theme='dark'] .brand-mark { background: #fafafa; color: #09090b; }
[data-theme='dark'] .brand-name,
[data-theme='dark'] .login-title { color: #fafafa; }
[data-theme='dark'] .brand-sub,
[data-theme='dark'] .login-subtitle { color: #a1a1aa; }
[data-theme='dark'] .login-card :deep(.el-input__wrapper) {
  background: #0f0f11;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.13) inset;
}
[data-theme='dark'] .login-card :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.26) inset;
}
[data-theme='dark'] .login-card :deep(.el-input__wrapper.is-focus) {
  background: #0f0f11;
  box-shadow: 0 0 0 1px #fafafa inset, 0 0 0 3px rgba(250, 250, 250, 0.1);
}
[data-theme='dark'] .login-card :deep(.el-input__inner) { color: #fafafa; }
[data-theme='dark'] .field-icon { color: #71717a; }
[data-theme='dark'] .login-card :deep(.login-button) { background: #fafafa; color: #09090b; }
[data-theme='dark'] .login-card :deep(.login-button:hover),
[data-theme='dark'] .login-card :deep(.login-button:focus) { background: #e4e4e7; }
[data-theme='dark'] .login-foot { color: #71717a; }
</style>
