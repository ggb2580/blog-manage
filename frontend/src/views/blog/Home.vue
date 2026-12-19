<template>
  <div class="home-content">
    <!-- Clock Card -->
    <div class="clock-card glass">
      <div class="clock-time" id="clockTime">{{ clockStr }}</div>
      <div class="clock-date">{{ dateStr }}</div>
      <div class="clock-greeting">{{ greeting }}</div>
    </div>

    <!-- Stats Cards -->
    <div class="stats-grid">
      <div class="stat-card glass">
        <div class="stat-card-icon">📄</div>
        <div class="stat-card-value"><span v-if="!statsReady" class="num-skeleton"></span><template v-else>{{ articleCount }}</template></div>
        <div class="stat-card-label">累计文章</div>
      </div>
      <div class="stat-card glass">
        <div class="stat-card-icon">☀️</div>
        <div class="stat-card-value">{{ runDays }}</div>
        <div class="stat-card-label">已运行天数</div>
      </div>
      <div class="stat-card glass">
        <div class="stat-card-icon">👁️</div>
        <div class="stat-card-value"><span v-if="!statsReady" class="num-skeleton"></span><template v-else>{{ visitCount }}</template></div>
        <div class="stat-card-label">总访问量</div>
      </div>
    </div>

    <!-- Bottom Row -->
    <div class="bottom-row">
      <div class="info-card glass">
        <div class="info-card-title">📌 公告</div>
        <div class="info-card-content">
          <span>站点已完成全新升级 ✨</span>
          <span>评论系统已开放，欢迎留言互动</span>
          <span>RSS 订阅已支持 → /api/rss</span>
        </div>
      </div>
      <div class="info-card glass">
        <div class="info-card-title">🔗 快捷链接</div>
        <div class="info-card-content">
          <router-link to="/categories">▶ 分类浏览 · 发现更多文章</router-link>
          <router-link to="/tags">▶ 标签云 · 热门话题</router-link>
          <router-link to="/about">▶ 关于我 · 个人介绍</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getArticles } from '../../api/article'
import { getStats } from '../../api/stats'
import { useClock } from '../../composables/useClock'

const { clockStr, dateStr, greeting, runDays } = useClock()

const articleCount = ref(0)
const visitCount = ref(0)
const statsReady = ref(false)

onMounted(async () => {
  await Promise.all([
    getArticles({ page: 1, size: 1 }).then(res => {
      if (res.code === 200) articleCount.value = res.data.total || 0
    }).catch(() => {}),
    getStats().then(stats => {
      if (stats.code === 200) visitCount.value = stats.data.totalVisits ?? 0
    }).catch(() => {})
  ])
  statsReady.value = true
})
</script>

<style scoped>
.home-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* Clock Card */
.clock-card {
  padding: 24px 28px;
  text-align: center;
}
.clock-time {
  font-size: 3rem;
  font-weight: 300;
  letter-spacing: 4px;
  color: #1d1d1f;
  font-variant-numeric: tabular-nums;
  line-height: 1.1;
  margin-bottom: 4px;
}
.clock-date {
  font-size: 0.9rem;
  color: rgba(0,0,0,0.4);
  letter-spacing: 1px;
}
.clock-greeting {
  margin-top: 10px;
  font-size: 0.85rem;
  color: rgba(0,0,0,0.4);
  letter-spacing: 0.5px;
}

/* Stats Grid */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.stat-card {
  padding: 20px 16px;
  text-align: center;
  cursor: default;
}
.stat-card:hover {
  transform: translateY(-3px);
}
.stat-card-icon {
  font-size: 1.3rem;
  margin-bottom: 6px;
}
.stat-card-value {
  font-size: 1.6rem;
  font-weight: 700;
  color: #1d1d1f;
  letter-spacing: -0.5px;
  line-height: 1.2;
  min-height: 1.92rem;
  display: flex;
  align-items: center;
  justify-content: center;
}
.num-skeleton {
  display: inline-block;
  width: 2.2rem;
  height: 1.5rem;
  border-radius: 6px;
  background: linear-gradient(90deg, rgba(0,0,0,0.06) 25%, rgba(0,0,0,0.12) 50%, rgba(0,0,0,0.06) 75%);
  background-size: 200% 100%;
  animation: numShimmer 1.4s ease-in-out infinite;
}
@keyframes numShimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
@media (prefers-reduced-motion: reduce) {
  .num-skeleton { animation: none; }
}
.stat-card-label {
  font-size: 0.72rem;
  color: rgba(0,0,0,0.4);
  margin-top: 2px;
}

/* Bottom Row */
.bottom-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.info-card {
  padding: 18px 20px;
}
.info-card-title {
  font-size: 0.72rem;
  color: rgba(0,0,0,0.4);
  text-transform: uppercase;
  letter-spacing: 1.5px;
  margin-bottom: 8px;
}
.info-card-content {
  font-size: 0.82rem;
  color: rgba(0,0,0,0.55);
  line-height: 1.7;
}
.info-card-content span,
.info-card-content a {
  display: block;
  color: inherit;
  text-decoration: none;
  transition: color 0.2s;
}
.info-card-content a:hover {
  color: var(--color-primary);
}

/* Dark mode */
[data-theme='dark'] .clock-time { color: #f5f5f7; }
[data-theme='dark'] .clock-date { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .clock-greeting { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .stat-card-value { color: #f5f5f7; }
[data-theme='dark'] .stat-card-label { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .info-card-title { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .info-card-content { color: rgba(255,255,255,0.5); }

/* Responsive */
@media (max-width: 768px) {
  .clock-time { font-size: 2.4rem; }
  .stats-grid { grid-template-columns: 1fr; }
  .bottom-row { grid-template-columns: 1fr; }
}
</style>
