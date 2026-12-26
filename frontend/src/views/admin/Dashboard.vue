<template>
  <div>
    <section class="dash-hero">
      <div class="dash-hero-main">
        <p class="dash-eyebrow">{{ todayLabel }}</p>
        <h2 class="dash-title">欢迎回来，{{ username }}</h2>
        <p class="dash-sub">这是博客当前的运营概览，拖拽统计卡片可调整你关心的指标顺序</p>
      </div>
      <div class="dash-hero-actions">
        <el-button v-if="isCustomized" size="small" @click="resetOrder">恢复默认卡片顺序</el-button>
        <el-button size="small" @click="openSite">查看前台</el-button>
        <el-button type="primary" @click="goCreate">
          <el-icon><EditPen /></el-icon>
          <span>写新文章</span>
        </el-button>
      </div>
    </section>

    <div v-if="showLoading" class="page-loading">加载中...</div>

    <template v-else-if="ready">
      <!-- Stats cards（可拖拽调整顺序，顺序保存在本地） -->
      <div class="stats-grid">
        <el-card
          v-for="card in orderedCards"
          :key="card.id"
          class="stat-card"
          :class="{ 'is-dragging': draggingId === card.id, 'is-over': overId === card.id && draggingId !== card.id, 'is-alert': card.id === 'pending' && data.pendingComments > 0 }"
          draggable="true"
          :title="`拖拽调整「${card.label}」位置`"
          @dragstart="startDrag(card.id, $event)"
          @dragover="dragOver(card.id, $event)"
          @drop.prevent="endDrag"
          @dragend="endDrag"
        >
          <div class="stat-top">
            <span class="stat-label">{{ card.label }}</span>
            <span class="stat-icon" :class="card.tone"><el-icon size="17"><component :is="card.icon" /></el-icon></span>
          </div>
          <div class="stat-value" :class="card.tone"><NumberFlow :value="card.value" /></div>
          <span class="drag-grip" aria-hidden="true" title="拖拽排序">
            <svg viewBox="0 0 16 16" width="12" height="12" fill="currentColor"><circle cx="5" cy="3" r="1.3"/><circle cx="11" cy="3" r="1.3"/><circle cx="5" cy="8" r="1.3"/><circle cx="11" cy="8" r="1.3"/><circle cx="5" cy="13" r="1.3"/><circle cx="11" cy="13" r="1.3"/></svg>
          </span>
        </el-card>
      </div>

      <!-- Monthly trend -->
      <el-card class="section-card">
        <template #header>
          <div class="card-head">
            <span class="section-title">发文趋势（近 12 个月）</span>
            <span class="card-head-hint">每月发布的文章数量</span>
          </div>
        </template>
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
          <template #header>
            <div class="card-head">
              <span class="section-title">热门文章</span>
              <span class="card-head-hint">按阅读量排序</span>
            </div>
          </template>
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
          <template #header>
            <div class="card-head">
              <span class="section-title">最近文章</span>
              <span class="card-head-hint">最新创建或更新</span>
            </div>
          </template>
          <el-table :data="data.recentArticles" v-if="data.recentArticles?.length" size="small">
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
import { useRouter } from 'vue-router'
import { toast } from '../../composables/useToast'
import { useAuthStore } from '../../stores/auth'
import { peekAdminDashboard, getAdminDashboardCached } from '../../api/adminData'
import { useDelayedShow } from '../../composables/useDelayedShow'
import { formatDateTime } from '../../utils/datetime'
import { articlePath } from '../../utils/articlePath'
import { Document, CircleCheck, Edit, View, FolderOpened, PriceTag, ChatLineSquare, Warning, EditPen } from '@element-plus/icons-vue'
import NumberFlow from '../../components/common/NumberFlow.vue'
import { useDragSort } from '../../composables/useDragSort'

const router = useRouter()
const authStore = useAuthStore()
const username = computed(() => authStore.user?.nickname || authStore.user?.username || '管理员')
const todayLabel = computed(() =>
  new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())
)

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
function goCreate() {
  router.push({ name: 'ArticleNew' })
}
function openSite() {
  window.open('/', '_blank')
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
/* ---------- 欢迎横幅 ---------- */
.dash-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  padding: 24px 26px;
  margin-bottom: 20px;
  border-radius: 20px;
  border: 1px solid var(--admin-border);
  background:
    radial-gradient(520px 240px at 100% 0%, rgba(99, 102, 241, 0.16), transparent 70%),
    radial-gradient(420px 220px at 70% 120%, rgba(14, 165, 233, 0.1), transparent 70%),
    var(--admin-surface);
  box-shadow: var(--admin-shadow);
}
.dash-hero::after {
  content: '';
  position: absolute;
  right: -70px;
  top: -90px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(99, 102, 241, 0.26), transparent 65%);
  pointer-events: none;
}
.dash-hero-main { position: relative; z-index: 1; min-width: 0; }
.dash-eyebrow {
  margin: 0 0 8px;
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.09em;
  text-transform: uppercase;
  color: var(--el-color-primary);
}
.dash-title {
  margin: 0;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: -0.03em;
  line-height: 1.2;
  color: var(--color-text-primary);
}
.dash-sub {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--color-text-secondary);
  line-height: 1.5;
}
.dash-hero-actions {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

/* ---------- 统计卡片 ---------- */
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; margin-bottom: 20px; }
@media (max-width: 1000px) { .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }

.stat-card {
  position: relative;
  border-radius: 18px;
  border: 1px solid var(--admin-border);
  background: var(--admin-surface);
  box-shadow: var(--admin-shadow);
  cursor: grab;
  user-select: none;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease, opacity 0.15s ease;
}
.stat-card:hover {
  transform: translateY(-3px);
  border-color: rgba(99, 102, 241, 0.35);
  box-shadow: 0 14px 34px -16px rgba(79, 70, 229, 0.35), 0 2px 4px rgba(16, 24, 40, 0.04);
}
.stat-card:active { cursor: grabbing; }
.stat-card.is-dragging { opacity: 0.45; transform: scale(0.97); }
.stat-card.is-over {
  border-color: var(--el-color-primary);
  box-shadow: 0 0 0 3px var(--admin-tint);
}
.stat-card.is-alert { border-color: rgba(245, 158, 11, 0.55); }
.stat-card :deep(.el-card__body) { padding: 16px 18px 18px; }

.stat-top { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.stat-label { font-size: 12.5px; font-weight: 550; color: var(--color-text-secondary); }
.stat-icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.stat-value { margin-top: 10px; font-size: 30px; font-weight: 700; letter-spacing: -0.035em; line-height: 1.1; }
.drag-grip {
  position: absolute;
  right: 16px;
  bottom: 14px;
  color: var(--color-text-tertiary);
  opacity: 0;
  transition: opacity 0.15s ease;
  display: inline-flex;
}
.stat-card:hover .drag-grip { opacity: 0.7; }

.stat-icon.primary { color: #4f46e5; background: rgba(79, 70, 229, 0.12); }
.stat-value.primary { color: var(--color-text-primary); }
.stat-icon.success { color: #16a34a; background: rgba(22, 163, 74, 0.12); }
.stat-value.success { color: var(--color-text-primary); }
.stat-icon.muted { color: #64748b; background: rgba(100, 116, 139, 0.13); }
.stat-value.muted { color: var(--color-text-primary); }
.stat-icon.blue { color: #0284c7; background: rgba(2, 132, 199, 0.12); }
.stat-value.blue { color: var(--color-text-primary); }
.stat-icon.purple { color: #7c3aed; background: rgba(124, 58, 237, 0.12); }
.stat-value.purple { color: var(--color-text-primary); }
.stat-icon.warning { color: #d97706; background: rgba(217, 119, 6, 0.13); }
.stat-value.warning { color: var(--color-text-primary); }
.stat-icon.teal { color: #0d9488; background: rgba(13, 148, 136, 0.12); }
.stat-value.teal { color: var(--color-text-primary); }
.stat-icon.orange { color: #ea580c; background: rgba(234, 88, 12, 0.12); }
.stat-value.orange { color: var(--color-text-primary); }

/* ---------- 内容卡片 ---------- */
.section-card { margin-bottom: 20px; border-radius: 16px; }
.section-card :deep(.el-card__header) { padding: 15px 22px; }
.card-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; }
.section-title { font-weight: 650; font-size: 14px; letter-spacing: -0.01em; color: var(--color-text-primary); }
.card-head-hint { font-size: 11.5px; color: var(--color-text-tertiary); }

/* Bar chart */
.chart-wrap { padding: 8px 4px 2px; }
.bar-chart { display: flex; align-items: flex-end; justify-content: space-between; height: 168px; gap: 8px; }
.bar-item { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; height: 100%; }
.bar-value { font-size: 11.5px; font-weight: 600; color: var(--color-text-secondary); margin-bottom: 6px; }
.bar { width: 100%; max-width: 34px; border-radius: 7px 7px 4px 4px; background: var(--el-fill-color); transition: height 0.3s ease; min-height: 4px; }
.bar.active { background: linear-gradient(180deg, #818cf8 0%, #4f46e5 100%); box-shadow: 0 6px 14px -6px rgba(79, 70, 229, 0.55); }
.bar-label { font-size: 11.5px; color: var(--color-text-tertiary); margin-top: 8px; }

/* Bottom grid */
.bottom-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
@media (max-width: 900px) { .bottom-grid { grid-template-columns: 1fr; } }

/* Top list */
.top-list { padding: 2px 0; }
.top-item { display: flex; align-items: center; gap: 12px; padding: 10px 0; border-bottom: 1px solid var(--el-border-color-lighter); }
.top-item:last-child { border-bottom: none; }
.top-rank { width: 24px; height: 24px; display: flex; align-items: center; justify-content: center; border-radius: 8px; font-size: 12px; font-weight: 700; background: var(--admin-hover); color: var(--color-text-secondary); flex-shrink: 0; }
.top-rank.rank-1 { background: rgba(99, 102, 241, 0.14); color: #4f46e5; }
.top-rank.rank-2 { background: rgba(14, 165, 233, 0.14); color: #0284c7; }
.top-rank.rank-3 { background: rgba(124, 58, 237, 0.12); color: #7c3aed; }
.top-title { flex: 1; font-size: 13.5px; color: var(--color-text-primary); cursor: pointer; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; transition: color 0.15s ease; }
.top-title:hover { color: var(--el-color-primary); }
.top-views { font-size: 12px; color: var(--color-text-tertiary); white-space: nowrap; }

@media (max-width: 640px) {
  .dash-hero { padding: 18px 16px; border-radius: 16px; }
  .dash-title { font-size: 21px; }
  .stat-value { font-size: 26px; }
}
</style>
