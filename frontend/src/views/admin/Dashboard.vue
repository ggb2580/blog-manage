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

    <div v-if="showLoading" class="dash-skeleton" aria-busy="true" aria-label="仪表盘加载中">
      <div v-for="n in 8" :key="n" class="dash-skeleton-card" />
      <div class="dash-skeleton-panel" />
    </div>

    <template v-else-if="ready">
      <!-- Stats cards（可拖拽调整顺序，顺序保存在本地） -->
      <div class="stats-grid">
        <el-card
          v-for="card in orderedCards"
          :key="card.id"
          class="stat-card"
          :class="{ 'is-dragging': draggingId === card.id, 'is-over': overId === card.id && draggingId !== card.id, 'is-alert': card.id === 'pending' && data.pendingComments > 0 }"
          draggable="true"
          tabindex="0"
          :title="`拖拽调整「${card.label}」位置，或聚焦后按左右方向键移动`"
          @keydown.left.prevent="moveCard(card.id, -1)"
          @keydown.right.prevent="moveCard(card.id, 1)"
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

      <!-- 待办提醒 -->
      <div v-if="todos.length" class="todo-strip">
        <span class="todo-title">待处理</span>
        <button v-for="t in todos" :key="t.key" type="button" class="todo-chip" @click="goTodo(t)">
          <span class="todo-label">{{ t.label }}</span>
          <strong class="todo-count">{{ t.count }}</strong>
        </button>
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
              <button type="button" class="top-title" :title="`查看：${a.title}`" @click="goArticle(a)">{{ a.title }}</button>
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
          <div v-if="data.recentArticles?.length" class="recent-list">
            <button
              v-for="a in data.recentArticles"
              :key="a.id"
              type="button"
              class="recent-item"
              :title="`编辑：${a.title}`"
              @click="goEdit(a)"
            >
              <span class="recent-title">{{ a.title }}</span>
              <span class="status-pill" :class="'is-' + (a.status || 'draft')">{{ statusLabel(a.status) }}</span>
              <span class="recent-views">{{ a.viewCount ?? 0 }} 阅读</span>
              <span class="recent-time">{{ formatDateTime(a.createdAt, { seconds: false }) }}</span>
            </button>
          </div>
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
import { adminPath } from '../../router/adminPath'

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

const todos = computed(() => [
  { key: 'comments', label: '待审评论', count: data.value.pendingComments || 0, path: '/comments' },
  { key: 'guestbook', label: '待审留言', count: data.value.pendingGuestbook || 0, path: '/guestbook' },
  { key: 'friend-links', label: '待审友链', count: data.value.pendingFriendLinks || 0, path: '/friend-links' },
  { key: 'recycle-bin', label: '回收站文章', count: data.value.recycleBinCount || 0, path: '/recycle-bin' }
].filter((t) => t.count > 0))

function goTodo(todo) {
  router.push(adminPath(todo.path))
}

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
const { orderedIds, draggingId, overId, startDrag, dragOver, endDrag, move, reset, isCustomized } = useDragSort(
  statCards.map(c => c.id),
  { storageKey: 'admin.dashboard.statOrder' }
)
const orderedCards = computed(() => orderedIds.value
  .map(id => statCards.find(c => c.id === id))
  .filter(Boolean)
  .map(c => ({ ...c, value: Number(data.value[c.field]) || 0 })))
function moveCard(id, delta) {
  if (move(id, delta)) toast.success('卡片顺序已更新', { duration: 1200 })
}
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
function goEdit(article) {
  router.push({ name: 'ArticleEdit', params: { id: article.id } })
}
function statusLabel(status) {
  if (status === 'published') return '发布'
  if (status === 'private') return '私密'
  if (status === 'scheduled') return '定时'
  return '草稿'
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
.dash-skeleton { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.dash-skeleton-card { height: 112px; border-radius: 14px; background: var(--admin-surface-2); animation: dash-pulse 1.4s ease-in-out infinite; }
.dash-skeleton-panel { grid-column: 1 / -1; height: 220px; border-radius: 14px; background: var(--admin-surface-2); animation: dash-pulse 1.4s ease-in-out infinite; }
@keyframes dash-pulse { 0%, 100% { opacity: 1; } 50% { opacity: 0.55; } }
@media (max-width: 1100px) { .dash-skeleton { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 640px) { .dash-skeleton { grid-template-columns: 1fr; } }
@media (prefers-reduced-motion: reduce) { .dash-skeleton-card, .dash-skeleton-panel { animation: none; } }

/* ---------- 欢迎横幅 ---------- */
.dash-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 22px 24px;
  margin-bottom: 16px;
  border-radius: 16px;
  border: 1px solid rgba(91, 99, 211, 0.16);
  background:
    radial-gradient(560px 180px at 100% 0%, rgba(91, 99, 211, 0.16), transparent 68%),
    radial-gradient(460px 180px at 0% 100%, rgba(56, 189, 248, 0.1), transparent 62%),
    var(--admin-surface);
  box-shadow: var(--admin-shadow);
}
.dash-hero::after {
  content: '';
  position: absolute;
  right: -46px;
  top: -70px;
  width: 210px;
  height: 210px;
  border-radius: 50%;
  border: 1px solid rgba(91, 99, 211, 0.16);
  box-shadow: 0 0 0 26px rgba(91, 99, 211, 0.045), 0 0 0 52px rgba(91, 99, 211, 0.03);
  pointer-events: none;
}
html[data-theme='dark'] .dash-hero {
  border-color: rgba(124, 133, 255, 0.22);
  background:
    radial-gradient(560px 200px at 100% 0%, rgba(108, 119, 245, 0.26), transparent 68%),
    radial-gradient(460px 180px at 0% 100%, rgba(139, 92, 246, 0.12), transparent 62%),
    var(--admin-surface);
}
html[data-theme='dark'] .dash-hero::after {
  border-color: rgba(124, 133, 255, 0.2);
  box-shadow: 0 0 0 26px rgba(124, 133, 255, 0.05), 0 0 0 52px rgba(124, 133, 255, 0.03);
}
.dash-hero-main { position: relative; z-index: 1; min-width: 0; }
.dash-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 0 0 9px;
  padding: 3px 9px;
  border-radius: 999px;
  background: var(--admin-tint);
  border: 1px solid rgba(91, 99, 211, 0.16);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: var(--admin-ink);
}
html[data-theme='dark'] .dash-eyebrow { color: #a9b1ff; border-color: rgba(124, 133, 255, 0.24); }
html[data-theme='dark'] .dash-eyebrow { background: rgba(108, 119, 245, 0.16); }
.dash-title {
  margin: 0;
  font-size: 23px;
  font-weight: 650;
  letter-spacing: -0.024em;
  line-height: 1.25;
  color: var(--color-text-primary);
}
.dash-sub {
  margin: 7px 0 0;
  font-size: 12.5px;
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
.todo-strip {
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  padding: 10px 14px; margin-bottom: 16px;
  border-radius: 12px;
  background: var(--admin-tint);
  border: 1px solid var(--admin-border-strong);
}
.todo-title { font-size: 12.5px; font-weight: 600; color: var(--color-text-secondary); margin-right: 2px; }
.todo-chip {
  display: inline-flex; align-items: center; gap: 7px;
  padding: 5px 10px; border-radius: 8px; cursor: pointer;
  background: var(--admin-surface); border: 1px solid var(--admin-border);
  font-size: 12.5px; color: var(--color-text-primary);
  transition: border-color 0.16s ease, transform 0.16s ease;
}
.todo-chip:hover { border-color: var(--el-color-primary); transform: translateY(-1px); }
.todo-count { font-size: 12.5px; font-weight: 650; color: var(--el-color-primary); font-variant-numeric: tabular-nums; }
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; margin-bottom: 16px; }
@media (max-width: 1000px) { .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }

.stat-card {
  position: relative;
  border-radius: 14px;
  border: 1px solid var(--admin-border);
  background: var(--admin-surface);
  box-shadow: var(--admin-shadow);
  cursor: grab;
  user-select: none;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, background-color 0.18s ease, opacity 0.15s ease;
}
.stat-card:hover { border-color: var(--admin-border-strong); box-shadow: var(--admin-shadow-hover); }
.stat-card:active { cursor: grabbing; }
.stat-card.is-dragging { opacity: 0.4; }
.stat-card.is-over {
  border-color: var(--admin-ink);
  box-shadow: 0 0 0 3px var(--admin-ring);
}
.stat-card.is-alert { border-color: rgba(217, 119, 6, 0.4); }
.stat-card :deep(.el-card__body) { padding: 15px 16px 16px; }

.stat-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.stat-label { font-size: 12.5px; font-weight: 550; color: var(--color-text-secondary); }
.stat-icon {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: var(--admin-tint);
  color: var(--admin-ink);
}
.stat-value { margin-top: 8px; font-size: 28px; font-weight: 650; letter-spacing: -0.032em; line-height: 1.1; color: var(--color-text-primary); font-variant-numeric: tabular-nums; }
.drag-grip {
  position: absolute;
  right: 14px;
  bottom: 14px;
  color: var(--color-text-tertiary);
  opacity: 0;
  transition: opacity 0.15s ease;
  display: inline-flex;
}
.stat-card:hover .drag-grip { opacity: 0.8; }

/* 彩色图标底：让 8 张指标卡在统一中性底色上有节奏感 */
.stat-icon.primary { color: var(--admin-ink); background: var(--admin-tint); }
.stat-icon.success { color: #059669; background: rgba(16, 185, 129, 0.12); }
.stat-icon.muted { color: #64748b; background: rgba(100, 116, 139, 0.11); }
.stat-icon.blue { color: #0284c7; background: rgba(14, 165, 233, 0.12); }
.stat-icon.purple { color: #7c3aed; background: rgba(139, 92, 246, 0.12); }
.stat-icon.warning { color: #d97706; background: rgba(245, 158, 11, 0.14); }
.stat-icon.teal { color: #0d9488; background: rgba(20, 184, 166, 0.12); }
.stat-icon.orange { color: #ea580c; background: rgba(249, 115, 22, 0.12); }
html[data-theme='dark'] .stat-icon.success { color: #34d399; background: rgba(52, 211, 153, 0.14); }
html[data-theme='dark'] .stat-icon.muted { color: #94a3b8; background: rgba(148, 163, 184, 0.14); }
html[data-theme='dark'] .stat-icon.blue { color: #38bdf8; background: rgba(56, 189, 248, 0.14); }
html[data-theme='dark'] .stat-icon.purple { color: #a78bfa; background: rgba(167, 139, 250, 0.15); }
html[data-theme='dark'] .stat-icon.warning { color: #fbbf24; background: rgba(251, 191, 36, 0.15); }
html[data-theme='dark'] .stat-icon.teal { color: #2dd4bf; background: rgba(45, 212, 191, 0.14); }
html[data-theme='dark'] .stat-icon.orange { color: #fb923c; background: rgba(251, 146, 60, 0.15); }

/* ---------- 内容卡片 ---------- */
.section-card { margin-bottom: 16px; border-radius: 12px; }
.section-card :deep(.el-card__header) { padding: 13px 18px; }
.card-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; }
.section-title { font-weight: 620; font-size: 13.5px; letter-spacing: -0.005em; color: var(--color-text-primary); }
.card-head-hint { font-size: 11.5px; color: var(--color-text-tertiary); }

/* Bar chart */
.chart-wrap { padding: 6px 2px 0; }
.bar-chart {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  height: 164px;
  gap: 8px;
  background-image: linear-gradient(to top, var(--admin-border) 1px, transparent 1px);
  background-size: 100% 25%;
  background-position: 0 0;
}
.bar-item { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; height: 100%; }
.bar-value { font-size: 11px; font-weight: 600; color: var(--color-text-secondary); margin-bottom: 6px; font-variant-numeric: tabular-nums; }
.bar { width: 100%; max-width: 26px; border-radius: 5px 5px 3px 3px; background: var(--admin-surface-3); transition: height 0.3s ease; min-height: 3px; }
.bar.active { background: var(--admin-bar-gradient); box-shadow: 0 6px 14px -6px rgba(91, 99, 211, 0.55); }
.bar-label { font-size: 11px; color: var(--color-text-tertiary); margin-top: 8px; font-variant-numeric: tabular-nums; }

/* Bottom grid */
.bottom-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
@media (max-width: 900px) { .bottom-grid { grid-template-columns: 1fr; } }

/* Top list */
.top-list { padding: 0; }
.top-item { display: flex; align-items: center; gap: 10px; padding: 9px 0; border-bottom: 1px solid var(--admin-border); }
.top-item:last-child { border-bottom: none; }
.top-rank { width: 21px; height: 21px; display: flex; align-items: center; justify-content: center; border-radius: 6px; font-size: 11px; font-weight: 650; background: var(--admin-surface-2); color: var(--color-text-secondary); flex-shrink: 0; font-variant-numeric: tabular-nums; }
.top-rank.rank-1 { background: var(--admin-gradient); color: #ffffff; box-shadow: 0 4px 10px -4px rgba(91, 99, 211, 0.6); }
.top-rank.rank-2 { background: rgba(91, 99, 211, 0.14); color: var(--admin-ink); }
html[data-theme='dark'] .top-rank.rank-2 { color: #a9b1ff; }
.top-title { flex: 1; min-width: 0; padding: 0; border: 0; background: none; font: inherit; font-size: 13px; text-align: left; color: var(--color-text-primary); cursor: pointer; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; transition: opacity 0.15s ease; }
.top-title:focus-visible { outline: 2px solid var(--admin-ink); outline-offset: 2px; border-radius: 4px; }
.top-title:hover { opacity: 0.65; }
.top-views { font-size: 11.5px; color: var(--color-text-tertiary); white-space: nowrap; font-variant-numeric: tabular-nums; }

/* Recent list */
.recent-list { display: flex; flex-direction: column; }
.recent-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 9px 0;
  border: none;
  border-bottom: 1px solid var(--admin-border);
  background: transparent;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
}
.recent-item:last-child { border-bottom: none; }
.recent-title {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  color: var(--color-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: opacity 0.15s ease;
}
.recent-item:hover .recent-title { opacity: 0.62; }
.recent-item:focus-visible { outline: 2px solid var(--admin-ink); outline-offset: -2px; border-radius: 6px; }
.status-pill {
  font-size: 11px;
  font-weight: 550;
  line-height: 1;
  padding: 3px 8px;
  border-radius: 999px;
  white-space: nowrap;
  background: var(--admin-surface-2);
  color: var(--color-text-secondary);
}
.status-pill.is-published { background: rgba(16, 185, 129, 0.12); color: #047857; }
.status-pill.is-private { background: rgba(245, 158, 11, 0.14); color: #b45309; }
.status-pill.is-scheduled { background: rgba(14, 165, 233, 0.12); color: #0369a1; }
.status-pill.is-draft { background: var(--admin-surface-2); color: var(--color-text-secondary); }
html[data-theme='dark'] .status-pill.is-published { background: rgba(52, 211, 153, 0.15); color: #34d399; }
html[data-theme='dark'] .status-pill.is-private { background: rgba(251, 191, 36, 0.15); color: #fbbf24; }
html[data-theme='dark'] .status-pill.is-scheduled { background: rgba(56, 189, 248, 0.15); color: #38bdf8; }
html[data-theme='dark'] .status-pill.is-draft { background: rgba(148, 163, 184, 0.14); color: #94a3b8; }
.recent-views,
.recent-time { font-size: 11.5px; color: var(--color-text-tertiary); white-space: nowrap; font-variant-numeric: tabular-nums; }

@media (max-width: 640px) {
  .dash-hero { padding: 16px; }
  .dash-title { font-size: 19px; }
  .stat-value { font-size: 24px; }
}
</style>
