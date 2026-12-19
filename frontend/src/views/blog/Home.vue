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
        <div class="stat-card-value">{{ articleCount }}</div>
        <div class="stat-card-label">累计文章</div>
      </div>
      <div class="stat-card glass">
        <div class="stat-card-icon">☀️</div>
        <div class="stat-card-value">{{ runDays }}</div>
        <div class="stat-card-label">已运行天数</div>
      </div>
      <div class="stat-card glass">
        <div class="stat-card-icon">👁️</div>
        <div class="stat-card-value">{{ visitCount }}</div>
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
          <span>▶ 分类浏览 · 发现更多文章</span>
          <span>▶ 标签云 · 热门话题</span>
          <span>▶ 关于我 · 个人介绍</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useSiteStore } from '../../stores/site'
import { getArticles } from '../../api/article'

const siteStore = useSiteStore()

const clockStr = ref('')
const dateStr = ref('')
const greeting = ref('')
const articleCount = ref(0)
const visitCount = ref('--')

let clockInterval = null

const SITE_CREATED = new Date('2025-01-01')
const runDays = computed(() => {
  const diff = Date.now() - SITE_CREATED.getTime()
  return Math.floor(diff / (1000 * 60 * 60 * 24))
})

function updateClock() {
  const now = new Date()
  const h = String(now.getHours()).padStart(2, '0')
  const m = String(now.getMinutes()).padStart(2, '0')
  const s = String(now.getSeconds()).padStart(2, '0')
  clockStr.value = h + ':' + m + ':' + s

  const days = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
  const y = now.getFullYear()
  const mo = now.getMonth() + 1
  const d = now.getDate()
  dateStr.value = y + '年' + mo + '月' + d + '日 ' + days[now.getDay()]

  const hour = now.getHours()
  if (hour < 6) greeting.value = '🌙 夜深了，早点休息'
  else if (hour < 9) greeting.value = '🌅 早上好，新的一天开始了'
  else if (hour < 12) greeting.value = '☀️ 上午好，保持好心情'
  else if (hour < 14) greeting.value = '🌤️ 中午好，记得吃午饭'
  else if (hour < 18) greeting.value = '🌇 下午好，加油工作'
  else if (hour < 21) greeting.value = '🌆 傍晚好，放松一下'
  else greeting.value = '🌙 夜深了，早点休息'
}

onMounted(async () => {
  updateClock()
  clockInterval = setInterval(updateClock, 1000)

  try {
    const res = await getArticles({ page: 1, size: 1 })
    if (res.code === 200) {
      articleCount.value = res.data.total || 0
    }
  } catch { /* ignore */ }
})

onBeforeUnmount(() => {
  if (clockInterval) clearInterval(clockInterval)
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
.info-card-content span {
  display: block;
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
