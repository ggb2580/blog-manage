<template>
  <div>
    <h2 style="margin-bottom: 1.5rem;">访问数据</h2>

    <div v-if="showLoading" style="text-align:center;padding:2rem;color:var(--color-text-tertiary);">加载中...</div>

    <template v-else-if="ready">
      <!-- Stats cards -->
      <div class="stats-grid">
        <el-card class="stat-card">
          <div class="stat-icon blue"><el-icon size="24"><View /></el-icon></div>
          <div class="stat-value blue">{{ stats.totalVisits ?? '-' }}</div>
          <div class="stat-label">总访问</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon success"><el-icon size="24"><TopRight /></el-icon></div>
          <div class="stat-value success">{{ stats.todayVisits ?? '-' }}</div>
          <div class="stat-label">今日访问</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon primary"><el-icon size="24"><UserFilled /></el-icon></div>
          <div class="stat-value primary">{{ stats.totalLogins ?? '-' }}</div>
          <div class="stat-label">登录次数</div>
        </el-card>
        <el-card class="stat-card" v-if="stats.failedLogins > 0">
          <div class="stat-icon danger"><el-icon size="24"><Warning /></el-icon></div>
          <div class="stat-value danger">{{ stats.failedLogins }}</div>
          <div class="stat-label">失败登录</div>
        </el-card>
      </div>

      <!-- Login logs -->
      <el-card class="section-card">
        <template #header><span class="section-title">登录记录</span></template>
        <el-table :data="loginLogs" stripe v-loading="showLoginLoading" size="small" v-if="loginLogs.length">
          <el-table-column prop="username" label="用户名" width="100" />
          <el-table-column prop="ipAddress" label="IP 地址" width="140" />
          <el-table-column label="结果" width="80">
            <template #default="{ row }">
              <el-tag :type="row.success ? 'success' : 'danger'" size="small">{{ row.success ? '成功' : '失败' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="failReason" label="失败原因" width="140" show-overflow-tooltip v-slot="{ row }">
            <span v-if="row.failReason" style="color: var(--color-danger);">{{ row.failReason }}</span>
            <span v-else style="color: var(--color-text-tertiary);">-</span>
          </el-table-column>
          <el-table-column prop="userAgent" label="User-Agent" min-width="200" show-overflow-tooltip />
          <el-table-column prop="createdAt" label="时间" width="170" />
        </el-table>
        <el-empty v-else description="暂无数据" />
        <div class="pagination-wrap" v-if="loginTotal > loginSize">
          <el-pagination v-model:current-page="loginPage" :page-size="loginSize" :total="loginTotal" layout="prev, pager, next" @current-change="loadLoginLogs" small />
        </div>
      </el-card>

      <!-- Visit logs -->
      <el-card class="section-card">
        <template #header><span class="section-title">访问记录</span></template>
        <el-table :data="visitLogs" stripe v-loading="showVisitLoading" size="small" v-if="visitLogs.length">
          <el-table-column prop="pageUrl" label="页面" min-width="200" show-overflow-tooltip />
          <el-table-column label="文章 ID" width="80" align="center">
            <template #default="{ row }">
              <span v-if="row.articleId">{{ row.articleId }}</span>
              <span v-else style="color: var(--color-text-tertiary);">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="ipAddress" label="IP 地址" width="140" />
          <el-table-column prop="referer" label="来源" width="150" show-overflow-tooltip />
          <el-table-column prop="createdAt" label="时间" width="170" />
        </el-table>
        <el-empty v-else description="暂无数据" />
        <div class="pagination-wrap" v-if="visitTotal > visitSize">
          <el-pagination v-model:current-page="visitPage" :page-size="visitSize" :total="visitTotal" layout="prev, pager, next" @current-change="loadVisitLogs" small />
        </div>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { peekAdminAccess, getAdminAccessCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { View, TopRight, UserFilled, Warning } from '@element-plus/icons-vue'

// 路由守卫/菜单悬停已预取访问数据时用缓存首帧直接渲染
const cachedStats = peekAdminAccess('stats')
const cachedLogin = peekAdminAccess('login-logs', { page: 1, size: 20 })
const cachedVisit = peekAdminAccess('visit-logs', { page: 1, size: 20 })

const ready = ref(!!(cachedStats && cachedLogin && cachedVisit))
const loading = ref(!ready.value)
const showLoading = useDelayedShow(computed(() => loading.value))
const stats = ref(cachedStats || {})

const loginLogs = ref(cachedLogin?.records || [])
const loginLoading = ref(false)
const showLoginLoading = useDelayedShow(computed(() => loginLoading.value))
const loginPage = ref(1)
const loginSize = ref(20)
const loginTotal = ref(cachedLogin?.total || 0)

const visitLogs = ref(cachedVisit?.records || [])
const visitLoading = ref(false)
const showVisitLoading = useDelayedShow(computed(() => visitLoading.value))
const visitPage = ref(1)
const visitSize = ref(20)
const visitTotal = ref(cachedVisit?.total || 0)

async function loadStats() {
  const hit = peekAdminAccess('stats')
  if (hit) { stats.value = hit; return }
  try {
    const res = await getAdminAccessCached('stats')
    if (res.code === 200) stats.value = res.data || {}
  } catch { /* ignore */ }
}

async function loadLoginLogs() {
  const params = { page: loginPage.value, size: loginSize.value }
  const hit = peekAdminAccess('login-logs', params)
  if (hit) {
    loginLogs.value = hit.records || []
    loginTotal.value = hit.total || 0
    return
  }
  loginLoading.value = true
  try {
    const res = await getAdminAccessCached('login-logs', params)
    if (res.code === 200) {
      loginLogs.value = res.data.records || []
      loginTotal.value = res.data.total || 0
    }
  } finally { loginLoading.value = false }
}

async function loadVisitLogs() {
  const params = { page: visitPage.value, size: visitSize.value }
  const hit = peekAdminAccess('visit-logs', params)
  if (hit) {
    visitLogs.value = hit.records || []
    visitTotal.value = hit.total || 0
    return
  }
  visitLoading.value = true
  try {
    const res = await getAdminAccessCached('visit-logs', params)
    if (res.code === 200) {
      visitLogs.value = res.data.records || []
      visitTotal.value = res.data.total || 0
    }
  } finally { visitLoading.value = false }
}

onMounted(async () => {
  if (ready.value) return
  try {
    await Promise.allSettled([loadStats(), loadLoginLogs(), loadVisitLogs()])
  } finally {
    ready.value = true
    loading.value = false
  }
})
</script>

<style scoped>
.stats-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(160px, 1fr)); gap: var(--spacing-md); margin-bottom: var(--spacing-lg); }
.stat-card { text-align: center; border-radius: var(--radius-lg); transition: transform var(--transition-fast), box-shadow var(--transition-fast); }
.stat-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); }
.stat-card :deep(.el-card__body) { padding: var(--spacing-lg); }
.stat-icon { margin-bottom: var(--spacing-xs); }
.stat-value { font-size: 2rem; font-weight: 700; letter-spacing: -0.02em; }
.stat-label { font-size: var(--font-size-xs); color: var(--color-text-secondary); margin-top: var(--spacing-xs); }
.stat-icon.primary, .stat-value.primary { color: #0071e3; }
.stat-icon.success, .stat-value.success { color: #67c23a; }
.stat-icon.blue, .stat-value.blue { color: #0071e3; }
.stat-icon.danger, .stat-value.danger { color: #f56c6c; }
.section-card { margin-bottom: var(--spacing-lg); border-radius: var(--radius-lg); }
.section-title { font-weight: 600; font-size: var(--font-size-base); }
.pagination-wrap { display: flex; justify-content: center; margin-top: var(--spacing-md); }
</style>
