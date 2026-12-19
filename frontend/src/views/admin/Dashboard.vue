<template>
  <div>
    <h2 style="margin-bottom: 1.5rem;">仪表盘</h2>

    <div v-if="showLoading" style="text-align:center;padding:2rem;color:var(--color-text-tertiary);">加载中...</div>

    <template v-else-if="ready">
      <!-- Stats cards -->
      <div class="stats-grid">
        <el-card class="stat-card">
          <div class="stat-icon primary"><el-icon size="24"><Document /></el-icon></div>
          <div class="stat-value primary">{{ data.totalArticles }}</div>
          <div class="stat-label">全部文章</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon success"><el-icon size="24"><CircleCheck /></el-icon></div>
          <div class="stat-value success">{{ data.publishedArticles }}</div>
          <div class="stat-label">已发布</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon muted"><el-icon size="24"><Edit /></el-icon></div>
          <div class="stat-value muted">{{ data.draftArticles }}</div>
          <div class="stat-label">草稿</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon blue"><el-icon size="24"><View /></el-icon></div>
          <div class="stat-value blue">{{ formatNumber(data.totalViews) }}</div>
          <div class="stat-label">总阅读</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon purple"><el-icon size="24"><ChatLineSquare /></el-icon></div>
          <div class="stat-value purple">{{ data.totalComments }}</div>
          <div class="stat-label">总评论</div>
        </el-card>
        <el-card class="stat-card" v-if="data.pendingComments > 0" style="border-color: #e6a23c;">
          <div class="stat-icon warning"><el-icon size="24"><Warning /></el-icon></div>
          <div class="stat-value warning">{{ data.pendingComments }}</div>
          <div class="stat-label">待审核</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon teal"><el-icon size="24"><FolderOpened /></el-icon></div>
          <div class="stat-value teal">{{ data.categoryCount }}</div>
          <div class="stat-label">分类数</div>
        </el-card>
        <el-card class="stat-card">
          <div class="stat-icon orange"><el-icon size="24"><PriceTag /></el-icon></div>
          <div class="stat-value orange">{{ data.tagCount }}</div>
          <div class="stat-label">标签数</div>
        </el-card>
      </div>

      <!-- Monthly trend -->
      <el-card class="section-card">
        <template #header><span class="section-title">发文趋势（近 12 个月）</span></template>
        <div class="chart-wrap" v-if="data.monthlyTrend?.length">
          <div class="bar-chart">
            <div v-for="m in data.monthlyTrend" :key="m.month" class="bar-item">
              <div class="bar-value" v-if="m.count > 0">{{ m.count }}</div>
              <div class="bar" :style="{ height: barHeight(m.count) }" :class="{ active: m.count > 0 }" />
              <div class="bar-label">{{ m.month.slice(5) }}</div>
            </div>
          </div>
        </div>
        <el-empty v-else description="暂无数据" />
      </el-card>

      <div class="bottom-grid">
        <!-- Top viewed articles -->
        <el-card class="section-card">
          <template #header><span class="section-title">热门文章</span></template>
          <div v-if="data.topArticles?.length" class="top-list">
            <div v-for="(a, i) in data.topArticles" :key="a.id" class="top-item">
              <span class="top-rank" :class="'rank-' + (i + 1)">{{ i + 1 }}</span>
              <span class="top-title" @click="goArticle(a.id)">{{ a.title }}</span>
              <span class="top-views">{{ a.viewCount }} 阅读</span>
            </div>
          </div>
          <el-empty v-else description="暂无数据" />
        </el-card>

        <!-- Recent articles -->
        <el-card class="section-card">
          <template #header><span class="section-title">最近文章</span></template>
          <el-table :data="data.recentArticles" stripe v-if="data.recentArticles?.length" size="small">
            <el-table-column prop="title" label="标题" min-width="160" show-overflow-tooltip />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.status === 'published' ? 'success' : row.status === 'private' ? 'warning' : 'info'" size="small">
                  {{ row.status === 'published' ? '发布' : row.status === 'private' ? '私密' : '草稿' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="viewCount" label="阅读" width="60" align="center" />
            <el-table-column prop="createdAt" label="时间" width="100">
              <template #default="{ row }">{{ row.createdAt?.substring(0, 10) }}</template>
            </el-table-column>
          </el-table>
          <el-empty v-else description="暂无文章" />
        </el-card>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { peekAdminDashboard, getAdminDashboardCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { Document, CircleCheck, Edit, View, FolderOpened, PriceTag, ChatLineSquare, Warning } from '@element-plus/icons-vue'

// 路由守卫已预取好数据时，首帧直接用缓存渲染完整页面；未命中才走加载态
const cached = peekAdminDashboard()
const data = ref(cached || {})
const ready = ref(!!cached)
const loading = ref(!cached)
const showLoading = useDelayedShow(computed(() => loading.value))

function formatNumber(n) {
  if (!n && n !== 0) return '0'
  if (n >= 10000) return (n / 10000).toFixed(1) + 'w'
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k'
  return String(n)
}

function barHeight(count) {
  if (!data.value.monthlyTrend) return '0'
  const max = Math.max(...data.value.monthlyTrend.map(m => m.count), 1)
  return Math.max(4, (count / max) * 120) + 'px'
}

function goArticle(id) {
  window.open(`/articles/${id}`, '_blank')
}

onMounted(async () => {
  if (ready.value) return
  try {
    const res = await getAdminDashboardCached()
    if (res.code === 200) data.value = res.data || {}
  } catch (_) {
    /* 请求失败时展示空数据，不阻塞页面 */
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
.stat-value { font-size: 2rem; font-weight: 700; letter-spacing: -0.02em; color: var(--color-text-primary); }
.stat-label { font-size: var(--font-size-xs); color: var(--color-text-secondary); margin-top: var(--spacing-xs); }
.stat-icon.primary, .stat-value.primary { color: #0071e3; }
.stat-icon.success, .stat-value.success { color: #67c23a; }
.stat-icon.muted, .stat-value.muted { color: var(--color-text-secondary); }
.stat-icon.warning, .stat-value.warning { color: #e6a23c; }
.stat-icon.blue, .stat-value.blue { color: #0071e3; }
.stat-icon.purple, .stat-value.purple { color: #9b59b6; }
.stat-icon.teal, .stat-value.teal { color: #1abc9c; }
.stat-icon.orange, .stat-value.orange { color: #e67e22; }

.section-card { margin-bottom: var(--spacing-lg); border-radius: var(--radius-lg); }
.section-title { font-weight: 600; font-size: var(--font-size-base); }

/* Bar chart */
.chart-wrap { padding: var(--spacing-md) 0; }
.bar-chart { display: flex; align-items: flex-end; justify-content: space-between; height: 160px; gap: 4px; }
.bar-item { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; height: 100%; }
.bar-value { font-size: var(--font-size-xs); color: var(--color-text-tertiary); margin-bottom: 4px; }
.bar { width: 100%; max-width: 36px; border-radius: 4px 4px 0 0; background: var(--color-border); transition: height 0.3s; min-height: 4px; }
.bar.active { background: linear-gradient(180deg, #667eea, #764ba2); }
.bar-label { font-size: var(--font-size-xs); color: var(--color-text-tertiary); margin-top: 6px; }

/* Bottom grid */
.bottom-grid { display: grid; grid-template-columns: 1fr 1fr; gap: var(--spacing-lg); }
@media (max-width: 900px) { .bottom-grid { grid-template-columns: 1fr; } }

/* Top list */
.top-list { padding: var(--spacing-xs) 0; }
.top-item { display: flex; align-items: center; gap: var(--spacing-sm); padding: 8px 0; border-bottom: 1px solid var(--color-border-light); }
.top-item:last-child { border-bottom: none; }
.top-rank { width: 22px; height: 22px; display: flex; align-items: center; justify-content: center; border-radius: 50%; font-size: var(--font-size-xs); font-weight: 600; background: var(--color-border); color: var(--color-text-tertiary); flex-shrink: 0; }
.top-rank.rank-1 { background: #f56c6c; color: #fff; }
.top-rank.rank-2 { background: #e6a23c; color: #fff; }
.top-rank.rank-3 { background: #409eff; color: #fff; }
.top-title { flex: 1; font-size: var(--font-size-sm); color: var(--color-text-primary); cursor: pointer; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.top-title:hover { color: var(--color-primary); }
.top-views { font-size: var(--font-size-xs); color: var(--color-text-tertiary); white-space: nowrap; }
</style>
