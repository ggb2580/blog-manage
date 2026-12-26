<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">访问数据</h2>
        <p class="page-sub">站点访问量、登录记录与访问明细</p>
      </div>
      <el-button size="small" :loading="exporting" @click="exportVisitLogs">导出访问明细 CSV</el-button>
    </div>

    <div class="filter-bar admin-card">
      <div class="filter-left">
        <DateRangePicker v-model="dateRange" @change="onFilterChange" />
        <el-input
          v-model="visitKeyword"
          size="small"
          clearable
          placeholder="搜索页面 / IP / 来源"
          class="filter-keyword"
          @keyup.enter="onFilterChange"
          @clear="onFilterChange"
        >
          <template #prefix>
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7" /><path d="m20 20-3.2-3.2" /></svg>
          </template>
        </el-input>
      </div>
      <span class="filter-hint">日期与关键词同时作用于访问记录、登录记录与 CSV 导出</span>
    </div>

    <div v-if="showLoading" class="page-loading">加载中...</div>

    <template v-else-if="ready">
      <!-- Stats cards -->
      <div class="stats-grid">
        <el-card class="stat-card">
          <div class="stat-icon blue"><el-icon size="24"><View /></el-icon></div>
          <div class="stat-value blue"><NumberFlow v-if="stats.totalVisits !== undefined && stats.totalVisits !== null" :value="stats.totalVisits" /><span v-else>-</span></div>
          <div class="stat-label">总访问</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon success"><el-icon size="24"><TopRight /></el-icon></div>
          <div class="stat-value success"><NumberFlow v-if="stats.todayVisits !== undefined && stats.todayVisits !== null" :value="stats.todayVisits" /><span v-else>-</span></div>
          <div class="stat-label">今日访问</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon primary"><el-icon size="24"><UserFilled /></el-icon></div>
          <div class="stat-value primary"><NumberFlow v-if="stats.totalLogins !== undefined && stats.totalLogins !== null" :value="stats.totalLogins" /><span v-else>-</span></div>
          <div class="stat-label">登录次数</div>
        </el-card>
        <el-card class="stat-card" v-if="stats.failedLogins > 0">
          <div class="stat-icon danger"><el-icon size="24"><Warning /></el-icon></div>
          <div class="stat-value danger"><NumberFlow :value="stats.failedLogins || 0" /></div>
          <div class="stat-label">失败登录</div>
        </el-card>
        <el-card class="stat-card" v-if="analytics.uniqueVisitors !== undefined">
          <div class="stat-icon primary"><el-icon size="24"><User /></el-icon></div>
          <div class="stat-value primary"><NumberFlow :value="analytics.uniqueVisitors || 0" /></div>
          <div class="stat-label">独立访客</div>
        </el-card>
      </div>

      <!-- 访问趋势与排行 -->
      <el-card class="section-card">
        <template #header>
          <div class="section-head">
            <span class="section-title">访问趋势（近 {{ trendDays }} 天）</span>
            <el-radio-group v-model="trendDays" size="small" @change="loadAnalytics">
              <el-radio-button :value="7">7 天</el-radio-button>
              <el-radio-button :value="14">14 天</el-radio-button>
              <el-radio-button :value="30">30 天</el-radio-button>
            </el-radio-group>
          </div>
        </template>
        <div v-if="analytics.dailyVisits?.length" class="trend-chart">
          <div v-for="d in analytics.dailyVisits" :key="d.day" class="trend-col" :title="`${d.day}：${d.count} 次`">
            <span class="trend-num">{{ d.count || '' }}</span>
            <div class="trend-track">
              <span class="trend-bar" :style="{ height: barHeight(d.count) + '%' }"></span>
            </div>
            <span class="trend-day">{{ d.day.slice(5) }}</span>
          </div>
        </div>
        <el-empty v-else description="暂无访问数据" />
      </el-card>

      <div class="analytics-grid">
        <el-card class="section-card">
          <template #header><span class="section-title">热门文章</span></template>
          <el-table v-if="analytics.topArticles?.length" :data="analytics.topArticles" stripe size="small">
            <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
            <el-table-column prop="views" label="访问" width="80" align="center" />
          </el-table>
          <el-empty v-else description="暂无数据" />
        </el-card>
        <el-card class="section-card">
          <template #header><span class="section-title">来源域名</span></template>
          <el-table v-if="analytics.topReferers?.length" :data="analytics.topReferers" stripe size="small">
            <el-table-column prop="host" label="域名" min-width="160" show-overflow-tooltip />
            <el-table-column prop="count" label="次数" width="80" align="center" />
          </el-table>
          <el-empty v-else description="暂无数据" />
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
          <el-table-column prop="createdAt" label="时间" width="170">
            <template #default="{ row }"><span class="col-nowrap">{{ formatDateTime(row.createdAt) }}</span></template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无数据" />
        <div class="pagination-wrap" v-if="loginTotal > loginSize">
          <el-pagination v-model:current-page="loginPage" :page-size="loginSize" :total="loginTotal" layout="prev, pager, next" @current-change="loadLoginLogs" size="small" />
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
          <el-table-column prop="createdAt" label="时间" width="170">
            <template #default="{ row }"><span class="col-nowrap">{{ formatDateTime(row.createdAt) }}</span></template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无数据" />
        <div class="pagination-wrap" v-if="visitTotal > visitSize">
          <el-pagination v-model:current-page="visitPage" :page-size="visitSize" :total="visitTotal" layout="prev, pager, next" @current-change="loadVisitLogs" size="small" />
        </div>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { toast } from '../../composables/useToast'
import request from '../../api/request'
import { peekAdminAccess, getAdminAccessCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { View, TopRight, UserFilled, Warning, User } from '@element-plus/icons-vue'
import { formatDateTime } from '../../utils/datetime'
import DateRangePicker from '../../components/common/DateRangePicker.vue'
import NumberFlow from '../../components/common/NumberFlow.vue'

// 路由守卫/菜单悬停已预取访问数据时用缓存首帧直接渲染
const cachedStats = peekAdminAccess('stats')
const cachedLogin = peekAdminAccess('login-logs', { page: 1, size: 20 })
const cachedVisit = peekAdminAccess('visit-logs', { page: 1, size: 20 })

const ready = ref(!!(cachedStats && cachedLogin && cachedVisit))
const loading = ref(!ready.value)
const exporting = ref(false)
const showLoading = useDelayedShow(computed(() => loading.value))

const dateRange = ref({ start: '', end: '' })
const visitKeyword = ref('')
const trendDays = ref(14)

function dateParams() {
  const start = dateRange.value?.start || undefined
  const end = dateRange.value?.end || undefined
  return { start, end }
}

function onFilterChange() {
  visitPage.value = 1
  loginPage.value = 1
  loadVisitLogs()
  loadLoginLogs()
}

async function exportVisitLogs() {
  exporting.value = true
  try {
    const params = { ...dateParams(), keyword: visitKeyword.value.trim() || undefined }
    const blob = await request.get('/api/admin/access/visit-logs/export', { responseType: 'blob', params })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'visit-logs.csv'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
    toast.success('访问明细已导出')
  } catch {
    toast.error('导出失败')
  } finally {
    exporting.value = false
  }
}
const stats = ref(cachedStats || {})
const analytics = ref({})

const maxDaily = computed(() => Math.max(1, ...(analytics.value.dailyVisits || []).map(d => Number(d.count) || 0)))
function barHeight(count) {
  return Math.max(3, Math.round(((Number(count) || 0) / maxDaily.value) * 100))
}

async function loadAnalytics() {
  try {
    const res = await getAdminAccessCached('analytics', { days: trendDays.value })
    if (res.code === 200) analytics.value = res.data || {}
  } catch { /* ignore */ }
}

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
  const params = { page: loginPage.value, size: loginSize.value, ...dateParams() }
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
  const params = { page: visitPage.value, size: visitSize.value, ...dateParams(), keyword: visitKeyword.value.trim() || undefined }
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
  loadAnalytics()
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
.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 10px 14px;
  margin-bottom: 18px;
  border-radius: 14px;
}
.filter-left { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.filter-keyword { width: 220px; }
.filter-hint { font-size: 12px; color: var(--color-text-tertiary); }
.section-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; margin-bottom: 20px; }
@media (max-width: 1000px) { .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
.stat-card { border-radius: 16px; }
.stat-card :deep(.el-card__body) { padding: 18px 20px; display: flex; flex-direction: column; align-items: flex-start; }
.stat-icon {
  width: 38px; height: 38px; border-radius: 11px; margin-bottom: 14px;
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--admin-tint);
}
.stat-value { font-size: 28px; font-weight: 700; letter-spacing: -0.03em; line-height: 1.15; }
.stat-label { font-size: 12.5px; color: var(--color-text-secondary); margin-top: 4px; }
.stat-icon.primary, .stat-value.primary { color: #0071e3; }
.stat-icon.success, .stat-value.success { color: #2fb344; }
.stat-icon.success { background: rgba(47, 179, 68, 0.12); }
.stat-icon.blue, .stat-value.blue { color: #0a84ff; }
.stat-icon.blue { background: rgba(10, 132, 255, 0.11); }
.stat-icon.danger, .stat-value.danger { color: #ff3b30; }
.stat-icon.danger { background: rgba(255, 59, 48, 0.1); }
.section-card { margin-bottom: 20px; border-radius: 16px; }
.section-card :deep(.el-card__header) { padding: 15px 24px; }
.section-title { font-weight: 600; font-size: 14px; letter-spacing: -0.005em; color: var(--color-text-primary); }

.trend-chart {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  height: 180px;
  padding: 10px 8px 0;
}
.trend-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  height: 100%;
}
.trend-num { font-size: 11px; color: var(--color-text-tertiary); height: 16px; }
.trend-track {
  flex: 1;
  width: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}
.trend-bar {
  width: 100%;
  max-width: 34px;
  border-radius: 6px 6px 2px 2px;
  background: linear-gradient(180deg, #4f8dff, #7c5cff);
  transition: height 0.3s ease;
}
.trend-day { font-size: 11px; color: var(--color-text-tertiary); white-space: nowrap; }
.analytics-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
@media (max-width: 900px) { .analytics-grid { grid-template-columns: 1fr; } }
</style>
