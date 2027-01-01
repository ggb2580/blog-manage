<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">访问数据</h2>
        <p class="page-sub">站点访问量、登录记录与访问明细</p>
      </div>
      <div class="head-actions">
        <el-button size="small" :loading="exporting" @click="exportVisitLogs">导出访问明细 CSV</el-button>
        <el-button size="small" :loading="exportingLogin" @click="exportLoginLogs">导出登录记录 CSV</el-button>
      </div>
    </div>

    <div class="filter-bar admin-card">
      <div class="filter-left">
        <DateRangePicker v-model="dateRange" @change="onFilterChange" />
        <el-input
          v-model="visitKeyword"
          size="small"
          clearable
          placeholder="搜索页面 / IP / 用户名 / 来源"
          class="filter-keyword"
          @keyup.enter="flushKeyword"
          @clear="flushKeyword"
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
          <div v-if="analytics.topArticles?.length" class="mini-list">
            <div v-for="(a, i) in analytics.topArticles" :key="a.articleId" class="mini-row">
              <span class="mini-rank" :class="{ 'is-top': i === 0 }">{{ i + 1 }}</span>
              <span class="mini-title" :title="a.title">{{ a.title }}</span>
              <span class="mini-count">{{ a.views }} 次</span>
            </div>
          </div>
          <el-empty v-else description="暂无数据" />
        </el-card>
        <el-card class="section-card">
          <template #header><span class="section-title">来源域名</span></template>
          <div v-if="analytics.topReferers?.length" class="mini-list">
            <div v-for="(r, i) in analytics.topReferers" :key="r.host" class="mini-row">
              <span class="mini-rank" :class="{ 'is-top': i === 0 }">{{ i + 1 }}</span>
              <span class="mini-title" :title="r.host">{{ r.host }}</span>
              <span class="mini-count">{{ r.count }} 次</span>
            </div>
          </div>
          <el-empty v-else description="暂无数据" />
        </el-card>
      </div>

      <!-- Login logs -->
      <el-card class="section-card">
        <template #header><span class="section-title">登录记录</span></template>
        <AdminTable
          :columns="loginColumns"
          :rows="loginLogs"
          :loading="showLoginLoading"
          :selectable="false"
          storage-key="access.login"
          row-key="id"
          empty-text="暂无登录记录"
        >
          <template #cell-success="{ row }">
            <el-tag :type="row.success ? 'success' : 'danger'" size="small">{{ row.success ? '成功' : '失败' }}</el-tag>
          </template>
          <template #cell-failReason="{ row }">
            <span v-if="row.failReason" class="fail-reason">{{ row.failReason }}</span>
            <span v-else class="muted">-</span>
          </template>
          <template #cell-userAgent="{ row }">
            <span class="cell-ellipsis" :title="row.userAgent">{{ row.userAgent || '-' }}</span>
          </template>
          <template #cell-createdAt="{ row }">
            <span class="col-nowrap">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </AdminTable>
        <AdminPagination v-model:page="loginPage" v-model:size="loginSize" :total="loginTotal" :page-sizes="[20, 50]" @change="loadLoginLogs" />
      </el-card>

      <!-- Visit logs -->
      <el-card class="section-card">
        <template #header><span class="section-title">访问记录</span></template>
        <AdminTable
          :columns="visitColumns"
          :rows="visitLogs"
          :loading="showVisitLoading"
          storage-key="access.visit"
          row-key="id"
          empty-text="暂无访问记录"
        >
          <template #cell-pageUrl="{ row }">
            <span class="cell-ellipsis" :title="row.pageUrl">{{ row.pageUrl || '-' }}</span>
          </template>
          <template #cell-articleId="{ row }">
            <span v-if="row.articleId">{{ row.articleId }}</span>
            <span v-else class="muted">-</span>
          </template>
          <template #cell-referer="{ row }">
            <span v-if="row.referer" class="cell-ellipsis" :title="row.referer">{{ row.referer }}</span>
            <span v-else class="muted">-</span>
          </template>
          <template #cell-createdAt="{ row }">
            <span class="col-nowrap">{{ formatDateTime(row.createdAt) }}</span>
          </template>
        </AdminTable>
        <AdminPagination v-model:page="visitPage" v-model:size="visitSize" :total="visitTotal" :page-sizes="[20, 50]" @change="loadVisitLogs" />
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { useDebouncedRef } from '../../composables/useDebouncedRef'
import { ref, computed, onMounted } from 'vue'
import { toast } from '../../composables/useToast'
import request from '../../api/request'
import { peekAdminAccess, getAdminAccessCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { View, TopRight, UserFilled, Warning, User } from '@element-plus/icons-vue'
import { formatDateTime } from '../../utils/datetime'
import DateRangePicker from '../../components/common/DateRangePicker.vue'
import NumberFlow from '../../components/common/NumberFlow.vue'
import AdminPagination from '../../components/common/AdminPagination.vue'
import AdminTable from '../../components/common/AdminTable.vue'

const loginColumns = [
  { key: 'username', label: '用户名', width: 110 },
  { key: 'ipAddress', label: 'IP 地址', width: 138 },
  { key: 'success', label: '结果', width: 78, align: 'center' },
  { key: 'failReason', label: '失败原因', width: 148 },
  { key: 'userAgent', label: 'User-Agent', minWidth: 220 },
  { key: 'createdAt', label: '时间', width: 168 }
]
const visitColumns = [
  { key: 'pageUrl', label: '页面', minWidth: 220 },
  { key: 'articleId', label: '文章 ID', width: 84, align: 'center' },
  { key: 'ipAddress', label: 'IP 地址', width: 138 },
  { key: 'referer', label: '来源', width: 170 },
  { key: 'createdAt', label: '时间', width: 168 }
]

// 路由守卫/菜单悬停已预取访问数据时用缓存首帧直接渲染
const cachedStats = peekAdminAccess('stats')
const cachedLogin = peekAdminAccess('login-logs', { page: 1, size: 20 })
const cachedVisit = peekAdminAccess('visit-logs', { page: 1, size: 20 })

const ready = ref(!!(cachedStats && cachedLogin && cachedVisit))
const loading = ref(!ready.value)
const exporting = ref(false)
const exportingLogin = ref(false)
const showLoading = useDelayedShow(computed(() => loading.value))

const dateRange = ref({ start: '', end: '' })
const { value: visitKeyword, cancel: cancelKeywordDebounce } = useDebouncedRef('', 350, () => onFilterChange())
function flushKeyword() { cancelKeywordDebounce(); onFilterChange() }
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
async function exportLoginLogs() {
  exportingLogin.value = true
  try {
    const params = { ...dateParams(), keyword: visitKeyword.value.trim() || undefined }
    const blob = await request.get('/api/admin/access/login-logs/export', { responseType: 'blob', params })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'login-logs.csv'
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
    toast.success('登录记录已导出')
  } catch {
    toast.error('导出失败')
  } finally {
    exportingLogin.value = false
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
  const params = { page: loginPage.value, size: loginSize.value, ...dateParams(), keyword: visitKeyword.value.trim() || undefined }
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
  } catch {
    /* 请求失败由拦截器统一提示，避免未捕获的 Promise 异常 */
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
  } catch {
    /* 请求失败由拦截器统一提示，避免未捕获的 Promise 异常 */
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
.head-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.head-actions .el-button + .el-button { margin-left: 0; }
.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 10px 12px;
  margin-bottom: 14px;
  border-radius: 14px;
  box-shadow: var(--admin-shadow);
}
.filter-left { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.filter-keyword { width: 252px; }
.filter-hint { font-size: 12px; color: var(--color-text-tertiary); }
.section-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.stats-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(168px, 1fr)); gap: 12px; margin-bottom: 16px; }
.stat-card { border-radius: 14px; }
.stat-card :deep(.el-card__body) { padding: 15px 16px 16px; display: flex; flex-direction: column; align-items: flex-start; }
.stat-icon {
  width: 30px; height: 30px; border-radius: 9px; margin-bottom: 12px;
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--admin-tint);
  color: var(--admin-ink);
}
.stat-icon :deep(.el-icon) { font-size: 15px !important; }
.stat-value { font-size: 27px; font-weight: 650; letter-spacing: -0.03em; line-height: 1.15; color: var(--color-text-primary); font-variant-numeric: tabular-nums; }
.stat-label { font-size: 12.5px; font-weight: 550; color: var(--color-text-secondary); margin-top: 4px; }
.stat-icon.blue { color: #0284c7; background: rgba(14, 165, 233, 0.12); }
.stat-icon.success { color: #059669; background: rgba(16, 185, 129, 0.12); }
.stat-icon.danger { color: #dc2626; background: rgba(239, 68, 68, 0.11); }
html[data-theme='dark'] .stat-icon.blue { color: #38bdf8; background: rgba(56, 189, 248, 0.14); }
html[data-theme='dark'] .stat-icon.success { color: #34d399; background: rgba(52, 211, 153, 0.14); }
html[data-theme='dark'] .stat-icon.danger { color: #f87171; background: rgba(248, 113, 113, 0.14); }
.section-card { margin-bottom: 16px; border-radius: 14px; }
.section-card :deep(.el-card__header) { padding: 13px 18px; }
.section-title { font-weight: 620; font-size: 13.5px; letter-spacing: -0.005em; color: var(--color-text-primary); }

.trend-chart {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  height: 176px;
  padding: 8px 4px 0;
  background-image: linear-gradient(to top, var(--admin-border) 1px, transparent 1px);
  background-size: 100% 25%;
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
.trend-num { font-size: 11px; color: var(--color-text-tertiary); height: 16px; font-variant-numeric: tabular-nums; }
.trend-track {
  flex: 1;
  width: 100%;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}
.trend-bar {
  width: 100%;
  max-width: 26px;
  border-radius: 5px 5px 3px 3px;
  background: var(--admin-bar-gradient);
  box-shadow: 0 5px 12px -6px rgba(91, 99, 211, 0.55);
  transition: height 0.3s ease;
}
.trend-day { font-size: 11px; color: var(--color-text-tertiary); white-space: nowrap; font-variant-numeric: tabular-nums; }
.analytics-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.mini-list { display: flex; flex-direction: column; }
.mini-row { display: flex; align-items: center; gap: 10px; padding: 8px 0; border-bottom: 1px solid var(--admin-border); }
.mini-row:last-child { border-bottom: none; }
.mini-rank {
  width: 20px; height: 20px; flex-shrink: 0;
  display: inline-flex; align-items: center; justify-content: center;
  border-radius: 5px; font-size: 11px; font-weight: 650;
  background: var(--admin-surface-2); color: var(--color-text-secondary);
  font-variant-numeric: tabular-nums;
}
.mini-rank.is-top { background: var(--admin-gradient); color: #ffffff; box-shadow: 0 4px 10px -4px rgba(91, 99, 211, 0.6); }
.mini-title { flex: 1; min-width: 0; font-size: 13px; color: var(--color-text-primary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.mini-count { font-size: 11.5px; color: var(--color-text-tertiary); white-space: nowrap; font-variant-numeric: tabular-nums; }
.fail-reason { color: var(--color-danger); }
.muted { color: var(--color-text-tertiary); }
.cell-ellipsis { display: inline-block; max-width: 260px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; vertical-align: bottom; }
.col-nowrap { white-space: nowrap; font-variant-numeric: tabular-nums; }
@media (max-width: 900px) { .analytics-grid { grid-template-columns: 1fr; } }
</style>
