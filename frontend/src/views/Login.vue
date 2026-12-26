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
  background:
    radial-gradient(900px 560px at 8% 0%, rgba(99, 102, 241, 0.16), transparent 62%),
    radial-gradient(760px 520px at 100% 100%, rgba(139, 92, 246, 0.14), transparent 62%),
    linear-gradient(180deg, #f5f5fc 0%, #ededf8 100%);
}

.login-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.55;
  pointer-events: none;
}
.login-orb--a {
  width: 360px;
  height: 360px;
  left: -110px;
  top: -130px;
  background: radial-gradient(circle, #a5b4fc, transparent 68%);
}
.login-orb--b {
  width: 340px;
  height: 340px;
  right: -110px;
  bottom: -130px;
  background: radial-gradient(circle, #c4b5fd, transparent 68%);
}

.login-card {
  position: relative;
  width: 408px;
  max-width: 100%;
  padding: 34px 34px 26px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(30px) saturate(150%);
  -webkit-backdrop-filter: blur(30px) saturate(150%);
  border: 1px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 34px 80px -36px rgba(30, 41, 80, 0.38), 0 2px 8px rgba(30, 41, 80, 0.05), inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 11px;
}
.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: #fff;
  background: linear-gradient(135deg, #6366f1 0%, #4f46e5 55%, #7c3aed 100%);
  box-shadow: 0 8px 18px -8px rgba(99, 102, 241, 0.85), inset 0 1px 0 rgba(255, 255, 255, 0.25);
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}
.brand-name {
  font-size: 15px;
  font-weight: 650;
  letter-spacing: -0.01em;
  color: #1d1d1f;
}
.brand-sub {
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.04em;
  color: #86868b;
}

.login-title {
  margin-top: 26px;
  font-size: 25px;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: #1d1d1f;
}
.login-subtitle {
  margin: 6px 0 22px;
  font-size: 13.5px;
  color: #6e6e73;
}

.login-card :deep(.el-form-item) {
  margin-bottom: 16px;
}
.login-card :deep(.el-input__wrapper) {
  padding: 2px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.72);
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.1) inset;
  transition: box-shadow 0.2s, background 0.2s;
}
.login-card :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.2) inset;
}
.login-card :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px #4f46e5 inset, 0 0 0 4px rgba(0, 113, 227, 0.12);
}
.login-card :deep(.el-input__inner) {
  height: 40px;
  font-size: 14.5px;
  color: #1d1d1f;
}
.login-card :deep(.el-input__inner::placeholder) {
  color: #a1a1a6;
}
.field-icon {
  color: #a1a1a6;
  margin-right: 2px;
}

.login-submit-item {
  margin-top: 22px;
  margin-bottom: 0 !important;
}
.login-card :deep(.login-button) {
  width: 100%;
  height: 46px;
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, #6366f1 0%, #4f46e5 55%, #7c3aed 100%);
  box-shadow: 0 14px 28px -14px rgba(99, 102, 241, 0.9), inset 0 1px 0 rgba(255, 255, 255, 0.22);
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.18em;
  text-indent: 0.18em;
  transition: transform 0.2s, box-shadow 0.2s, filter 0.2s;
}
.login-card :deep(.login-button:hover),
.login-card :deep(.login-button:focus) {
  background: linear-gradient(135deg, #818cf8 0%, #5b54ea 55%, #8b5cf6 100%);
  transform: translateY(-1px);
  box-shadow: 0 18px 32px -14px rgba(99, 102, 241, 1), inset 0 1px 0 rgba(255, 255, 255, 0.25);
}
.login-card :deep(.login-button:active) {
  transform: translateY(0);
  filter: brightness(0.96);
}

.caps-hint {
  display: flex;
  align-items: center;
  gap: 5px;
  margin: -10px 0 12px 2px;
  font-size: 12px;
  color: #c27c0e;
}
[data-theme='dark'] .caps-hint { color: #ffb340; }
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
  margin-top: 20px;
  text-align: center;
  font-size: 12px;
  color: #a1a1a6;
  letter-spacing: 0.01em;
}

/* 暗色模式 */
[data-theme='dark'] .login-page {
  background:
    radial-gradient(900px 560px at 8% 0%, rgba(99, 102, 241, 0.2), transparent 62%),
    radial-gradient(760px 520px at 100% 100%, rgba(129, 90, 255, 0.16), transparent 62%),
    linear-gradient(180deg, #0b0c12 0%, #08090e 100%);
}
[data-theme='dark'] .login-orb { opacity: 0.32; }
[data-theme='dark'] .login-card {
  background: linear-gradient(180deg, rgba(30, 32, 44, 0.82), rgba(18, 19, 27, 0.84));
  border-color: rgba(255, 255, 255, 0.09);
  box-shadow: 0 36px 90px -30px rgba(0, 0, 0, 0.85), inset 0 1px 0 rgba(255, 255, 255, 0.08);
}
[data-theme='dark'] .brand-name,
[data-theme='dark'] .login-title { color: #f5f5f7; }
[data-theme='dark'] .brand-sub,
[data-theme='dark'] .login-subtitle { color: #9a9fb5; }
[data-theme='dark'] .login-card :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.12) inset;
}
[data-theme='dark'] .login-card :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.24) inset;
}
[data-theme='dark'] .login-card :deep(.el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.08);
  box-shadow: 0 0 0 1.5px #818cf8 inset, 0 0 0 4px rgba(129, 140, 248, 0.16);
}
[data-theme='dark'] .login-card :deep(.el-input__inner) { color: #f5f5f7; }
[data-theme='dark'] .field-icon { color: #8e93a8; }
[data-theme='dark'] .login-foot { color: #6e7388; }
</style>
