<template>
  <div>
    <div class="page-head">
      <div>
        <h2 class="page-title">仪表盘</h2>
        <p class="page-sub">博客运营数据总览，快速了解内容与访问情况</p>
      </div>
      <el-button v-if="isCustomized" size="small" @click="resetOrder">恢复默认卡片顺序</el-button>
    </div>

    <div v-if="showLoading" class="page-loading">加载中...</div>

    <template v-else-if="ready">
      <!-- Stats cards（可拖拽调整顺序，顺序保存在本地） -->
      <div class="stats-grid">
        <el-card
          v-for="card in orderedCards"
          :key="card.id"
          class="stat-card"
          :class="{ 'is-dragging': draggingId === card.id, 'is-over': overId === card.id && draggingId !== card.id }"
          :style="card.id === 'pending' && data.pendingComments > 0 ? 'border-color: #e6a23c;' : ''"
          draggable="true"
          :title="`拖拽调整「${card.label}」位置`"
          @dragstart="startDrag(card.id, $event)"
          @dragover="dragOver(card.id, $event)"
          @drop.prevent="endDrag"
          @dragend="endDrag"
        >
          <div class="stat-icon" :class="card.tone"><el-icon size="24"><component :is="card.icon" /></el-icon></div>
          <div class="stat-value" :class="card.tone"><NumberFlow :value="card.value" /></div>
          <div class="stat-label">{{ card.label }}</div>
          <span class="drag-grip" aria-hidden="true">
            <svg viewBox="0 0 16 16" width="12" height="12" fill="currentColor"><circle cx="5" cy="3" r="1.3"/><circle cx="11" cy="3" r="1.3"/><circle cx="5" cy="8" r="1.3"/><circle cx="11" cy="8" r="1.3"/><circle cx="5" cy="13" r="1.3"/><circle cx="11" cy="13" r="1.3"/></svg>
          </span>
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
              <span class="top-title" @click="goArticle(a)">{{ a.title }}</span>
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
            <el-table-column prop="createdAt" label="时间" width="128">
              <template #default="{ row }"><span class="col-nowrap">{{ formatDateTime(row.createdAt, { seconds: false }) }}</span></template>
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
import { toast } from '../../composables/useToast'
import { peekAdminDashboard, getAdminDashboardCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { formatDateTime } from '../../utils/datetime'
import { articlePath } from '../../utils/articlePath'
import { Document, CircleCheck, Edit, View, FolderOpened, PriceTag, ChatLineSquare, Warning } from '@element-plus/icons-vue'
import NumberFlow from '../../components/common/NumberFlow.vue'
import { useDragSort } from '../../composables/useDragSort'

// 路由守卫已预取好数据时，首帧直接用缓存渲染完整页面；未命中才走加载态
const cached = peekAdminDashboard()
const data = ref(cached || {})
const ready = ref(!!cached)
const loading = ref(!cached)
const showLoading = useDelayedShow(computed(() => loading.value))

const statCards = [
  { id: 'total', icon: Document, tone: 'primary', label: '全部文章', field: 'totalArticles' },
  { id: 'published', icon: CircleCheck, tone: 'success', label: '已发布', field: 'publishedArticles' },
  { id: 'draft', icon: Edit, tone: 'muted', label: '草稿', field: 'draftArticles' },
  { id: 'views', icon: View, tone: 'blue', label: '总阅读', field: 'totalViews' },
  { id: 'comments', icon: ChatLineSquare, tone: 'purple', label: '总评论', field: 'totalComments' },
  { id: 'pending', icon: Warning, tone: 'warning', label: '待审核', field: 'pendingComments' },
  { id: 'categories', icon: FolderOpened, tone: 'teal', label: '分类数', field: 'categoryCount' },
  { id: 'tags', icon: PriceTag, tone: 'orange', label: '标签数', field: 'tagCount' }
]
const { orderedIds, draggingId, overId, startDrag, dragOver, endDrag, reset, isCustomized } = useDragSort(
  statCards.map(c => c.id),
  { storageKey: 'admin.dashboard.statOrder' }
)
const orderedCards = computed(() => orderedIds.value
  .map(id => statCards.find(c => c.id === id))
  .filter(Boolean)
  .map(c => ({ ...c, value: Number(data.value[c.field]) || 0 })))
function resetOrder() {
  reset()
  toast.success('已恢复默认卡片顺序', { duration: 2000 })
}

function barHeight(count) {
  if (!data.value.monthlyTrend) return '0'
  const max = Math.max(...data.value.monthlyTrend.map(m => m.count), 1)
  return Math.max(4, (count / max) * 120) + 'px'
}

function goArticle(article) {
  window.open(articlePath(article), '_blank')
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
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; margin-bottom: 20px; }
@media (max-width: 1000px) { .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
.stat-card { position: relative; border-radius: 16px; transition: transform 0.18s ease, box-shadow 0.18s ease, opacity 0.15s ease; cursor: grab; user-select: none; }
.stat-card:hover { transform: translateY(-2px); box-shadow: 0 10px 26px rgba(0, 0, 0, 0.08); }
.stat-card:active { cursor: grabbing; }
.stat-card.is-dragging { opacity: 0.45; transform: scale(0.97); }
.stat-card.is-over { border-color: var(--el-color-primary); box-shadow: 0 0 0 3px var(--admin-tint); }
.drag-grip { position: absolute; top: 12px; right: 12px; color: var(--color-text-tertiary); opacity: 0; transition: opacity 0.15s ease; display: inline-flex; }
.stat-card:hover .drag-grip { opacity: 0.75; }
.stat-card :deep(.el-card__body) { padding: 18px 20px; display: flex; flex-direction: column; align-items: flex-start; }
.stat-icon {
  width: 38px; height: 38px; border-radius: 11px; margin-bottom: 14px;
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--admin-tint);
}
.stat-value { font-size: 28px; font-weight: 700; letter-spacing: -0.03em; line-height: 1.15; color: var(--color-text-primary); }
.stat-label { font-size: 12.5px; color: var(--color-text-secondary); margin-top: 4px; }
.stat-icon.primary, .stat-value.primary { color: #0071e3; }
.stat-value.success { color: #2fb344; }
.stat-icon.success { color: #2fb344; background: rgba(47, 179, 68, 0.12); }
.stat-value.muted { color: #8e8e93; }
.stat-icon.muted { color: #8e8e93; background: rgba(142, 142, 147, 0.14); }
.stat-value.warning { color: #e6900a; }
.stat-icon.warning { color: #e6900a; background: rgba(245, 158, 11, 0.14); }
.stat-value.blue { color: #0a84ff; }
.stat-icon.blue { color: #0a84ff; background: rgba(10, 132, 255, 0.11); }
.stat-value.purple { color: #8e5cf7; }
.stat-icon.purple { color: #8e5cf7; background: rgba(142, 92, 247, 0.12); }
.stat-value.teal { color: #12b5a5; }
.stat-icon.teal { color: #12b5a5; background: rgba(18, 181, 165, 0.12); }
.stat-value.orange { color: #f08a24; }
.stat-icon.orange { color: #f08a24; background: rgba(240, 138, 36, 0.13); }

.section-card { margin-bottom: 20px; border-radius: 16px; }
.section-card :deep(.el-card__header) { padding: 15px 24px; }
.section-title { font-weight: 600; font-size: 14px; letter-spacing: -0.005em; color: var(--color-text-primary); }

/* Bar chart */
.chart-wrap { padding: 8px 4px 2px; }
.bar-chart { display: flex; align-items: flex-end; justify-content: space-between; height: 168px; gap: 8px; }
.bar-item { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; height: 100%; }
.bar-value { font-size: 11.5px; font-weight: 600; color: var(--color-text-secondary); margin-bottom: 6px; }
.bar { width: 100%; max-width: 34px; border-radius: 7px 7px 4px 4px; background: var(--el-fill-color); transition: height 0.3s ease; min-height: 4px; }
.bar.active { background: linear-gradient(180deg, #5ab0ff 0%, #0071e3 100%); box-shadow: 0 4px 12px rgba(0, 113, 227, 0.22); }
.bar-label { font-size: 11.5px; color: var(--color-text-tertiary); margin-top: 8px; }

/* Bottom grid */
.bottom-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
@media (max-width: 900px) { .bottom-grid { grid-template-columns: 1fr; } }

/* Top list */
.top-list { padding: 2px 0; }
.top-item { display: flex; align-items: center; gap: 12px; padding: 10px 0; border-bottom: 1px solid var(--el-border-color-lighter); }
.top-item:last-child { border-bottom: none; }
.top-rank { width: 24px; height: 24px; display: flex; align-items: center; justify-content: center; border-radius: 8px; font-size: 12px; font-weight: 700; background: var(--admin-hover); color: var(--color-text-secondary); flex-shrink: 0; }
.top-rank.rank-1 { background: rgba(255, 59, 48, 0.12); color: #e0352b; }
.top-rank.rank-2 { background: rgba(245, 158, 11, 0.15); color: #c77700; }
.top-rank.rank-3 { background: rgba(0, 113, 227, 0.12); color: #0071e3; }
.top-title { flex: 1; font-size: 13.5px; color: var(--color-text-primary); cursor: pointer; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; transition: color 0.15s ease; }
.top-title:hover { color: var(--color-primary); }
.top-views { font-size: 12px; color: var(--color-text-tertiary); white-space: nowrap; }
</style>
