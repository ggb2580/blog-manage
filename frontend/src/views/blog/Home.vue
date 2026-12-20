<template>
  <div class="home-content">
    <!-- Clock Card -->
    <div class="clock-card glass">
      <div class="clock-time" id="clockTime">{{ clockStr }}</div>
      <div class="clock-date">{{ dateStr }}</div>
      <div class="clock-greeting">{{ greeting }}</div>
    </div>

    <!-- Stats Panel：参考赛博霓虹 SYS_METRICS 的系统指标面板 -->
    <div class="stat-panel glass">
      <div class="stat-panel-head">
        <span class="sph-title"><i>[</i><b>SYS_METRICS</b><i>]</i></span>
        <span class="sph-meta">// REALTIME</span>
      </div>
      <div class="stats-grid">
        <div class="stat-item stat-item--cyan">
          <div class="stat-value">
            <span v-if="showStatsSkeleton" class="num-skeleton"></span>
            <template v-else>{{ statsReady ? articleCount : '' }}</template>
            <em>篇</em>
          </div>
          <div class="stat-label">累计文章<span>ARTICLES</span></div>
          <div class="stat-meter"><i style="width: 72%"></i></div>
          <div class="stat-delta">TOTAL POSTS</div>
        </div>
        <div class="stat-item stat-item--magenta">
          <div class="stat-value">
            {{ runDays }}<em>天</em>
          </div>
          <div class="stat-label">已运行天数<span>UPTIME</span></div>
          <div class="stat-meter"><i style="width: 64%"></i></div>
          <div class="stat-delta">SINCE {{ startLabel }}</div>
        </div>
        <div class="stat-item stat-item--lime">
          <div class="stat-value">
            <span v-if="showStatsSkeleton" class="num-skeleton"></span>
            <template v-else>{{ statsReady ? visitCount : '' }}</template>
            <em>次</em>
          </div>
          <div class="stat-label">总访问量<span>VISITS</span></div>
          <div class="stat-meter"><i style="width: 82%"></i></div>
          <div class="stat-delta">ALL TIME</div>
        </div>
      </div>
    </div>

    <!-- Bottom Row -->
    <div class="bottom-row">
      <div class="info-card glass">
        <div class="info-card-title">📌 公告</div>
        <div class="info-card-content">
          <span v-for="(item, idx) in announcements" :key="idx">{{ item }}</span>
          <span v-if="!announcements.length" class="info-card-empty">暂无公告</span>
        </div>
      </div>
      <div class="info-card glass">
        <div class="info-card-title">🔗 快捷链接</div>
        <div class="info-card-content">
          <template v-for="(link, idx) in quickLinks" :key="idx">
            <router-link v-if="isInternalLink(link.url)" :to="link.url">{{ link.label }}</router-link>
            <a v-else :href="link.url" target="_blank" rel="noopener noreferrer">{{ link.label }}</a>
          </template>
          <span v-if="!quickLinks.length" class="info-card-empty">暂无快捷链接</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { peekArticles, getArticlesCached, peekStats, getStatsCached } from '../../api/content'
import { useClock } from '../../composables/useClock'
import { useSiteStore } from '../../stores/site'
import { useDelayedShow } from '../../composables/useDelayedShow'

const siteStore = useSiteStore()
const { clockStr, dateStr, greeting, runDays } = useClock()

// 公告与快捷链接均来自后台「系统设置」，这里只做数据清洗
const announcements = computed(() =>
  (siteStore.homeAnnouncements || [])
    .filter(item => typeof item === 'string')
    .map(item => item.trim())
    .filter(Boolean)
)

function isInternalLink(url) {
  return typeof url === 'string' && url.startsWith('/') && !url.startsWith('//')
}

function isSafeExternalLink(url) {
  return typeof url === 'string' && /^(https?:\/\/|mailto:)/i.test(url.trim())
}

const quickLinks = computed(() =>
  (siteStore.homeLinks || [])
    .filter(link => link && typeof link.url === 'string' && typeof link.label === 'string')
    .map(link => ({ label: link.label.trim(), url: link.url.trim() }))
    .filter(link => link.label && (isInternalLink(link.url) || isSafeExternalLink(link.url)))
)

// 建站日期（如 2026-03-01 → 2026.03.01），用于指标面板脚注
const startLabel = computed(() => {
  const m = /^(\d{4})-(\d{1,2})-(\d{1,2})$/.exec(String(siteStore.siteStartDate || '').trim())
  if (!m) return '2025.01.01'
  return `${m[1]}.${m[2].padStart(2, '0')}.${m[3].padStart(2, '0')}`
})

// 命中预取缓存时首帧直接显示数字，避免空位→数字的跳变
const initArticles = peekArticles({ page: 1, size: 1 })
const initStats = peekStats()
const articleCount = ref(initArticles?.total || 0)
const visitCount = ref(initStats?.totalVisits ?? 0)
const statsReady = ref(!!initArticles && !!initStats)
// 数据很快返回时不显示数字占位，避免灰块一闪而过
const showStatsSkeleton = useDelayedShow(computed(() => !statsReady.value))

onMounted(async () => {
  await Promise.all([
    getArticlesCached({ page: 1, size: 1 }).then(res => {
      if (res.code === 200) articleCount.value = res.data.total || 0
    }).catch(() => {}),
    getStatsCached().then(stats => {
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

/* ===== Stats Panel（SYS_METRICS） ===== */
.stat-panel {
  padding: 18px 24px 20px;
}
.stat-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-bottom: 13px;
  margin-bottom: 18px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.07);
  font-family: var(--font-mono);
  font-size: 0.7rem;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  line-height: 1;
}
.sph-title {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #0e7490;
}
.sph-title i {
  font-style: normal;
  font-weight: 400;
  color: #9ca3af;
}
.sph-title b {
  font-weight: 700;
}
.sph-meta {
  color: rgba(0, 0, 0, 0.34);
  letter-spacing: 0.12em;
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
}
.stat-item {
  position: relative;
  padding: 0 20px;
  min-width: 0;
  --stat-glow: transparent;
}
.stat-item:first-child { padding-left: 2px; }
.stat-item:last-child { padding-right: 2px; }
.stat-item + .stat-item::before {
  content: "";
  position: absolute;
  left: 0;
  top: 2px;
  bottom: 2px;
  width: 1px;
  background: rgba(0, 0, 0, 0.08);
}
.stat-item--cyan { --stat-main: #0891b2; --stat-bar: #06b6d4; }
.stat-item--magenta { --stat-main: #d6247c; --stat-bar: #ec4899; }
.stat-item--lime { --stat-main: #4d7c0f; --stat-bar: #84cc16; }

.stat-value {
  display: flex;
  align-items: baseline;
  gap: 5px;
  min-height: 2.15rem;
  font-family: var(--font-mono);
  font-size: 2.05rem;
  font-weight: 700;
  line-height: 1;
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
  color: var(--stat-main);
  text-shadow: 0 0 18px var(--stat-glow);
  transition: color 0.3s;
}
.stat-value em {
  font-family: var(--font-family);
  font-style: normal;
  font-size: 0.72rem;
  font-weight: 500;
  letter-spacing: 0;
  color: rgba(0, 0, 0, 0.42);
}
.num-skeleton {
  display: inline-block;
  width: 2.2rem;
  height: 1.55rem;
  border-radius: 6px;
  background: linear-gradient(90deg, rgba(0, 0, 0, 0.06) 25%, rgba(0, 0, 0, 0.12) 50%, rgba(0, 0, 0, 0.06) 75%);
  background-size: 200% 100%;
  animation: numShimmer 1.4s ease-in-out infinite;
}
@keyframes numShimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}
.stat-label {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 4px 8px;
  margin-top: 10px;
  font-size: 0.82rem;
  color: rgba(0, 0, 0, 0.56);
}
.stat-label span {
  font-family: var(--font-mono);
  font-size: 0.6rem;
  letter-spacing: 0.12em;
  color: rgba(0, 0, 0, 0.36);
}
.stat-meter {
  position: relative;
  height: 6px;
  margin-top: 12px;
  border-radius: 1px;
  background: rgba(0, 0, 0, 0.07);
  overflow: hidden;
}
.stat-meter i {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  border-radius: 1px;
  background: repeating-linear-gradient(90deg, var(--stat-bar) 0 6px, transparent 6px 9px);
  transform-origin: left center;
  animation: meterIn 0.9s cubic-bezier(0.2, 0.7, 0.2, 1) both;
}
@keyframes meterIn {
  from { transform: scaleX(0); }
  to { transform: scaleX(1); }
}
.stat-delta {
  margin-top: 10px;
  font-family: var(--font-mono);
  font-size: 0.62rem;
  letter-spacing: 0.1em;
  color: rgba(0, 0, 0, 0.34);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
@media (prefers-reduced-motion: reduce) {
  .num-skeleton, .stat-meter i { animation: none; }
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
.info-card-empty {
  opacity: 0.6;
}

/* Dark mode */
[data-theme='dark'] .clock-time { color: #f5f5f7; }
[data-theme='dark'] .clock-date { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .clock-greeting { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .info-card-title { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .info-card-content { color: rgba(255,255,255,0.5); }

/* Dark mode：SYS_METRICS 霓虹指标（青 / 洋红 / 荧光绿） */
[data-theme='dark'] .stat-panel-head { border-bottom-color: rgba(255, 255, 255, 0.08); }
[data-theme='dark'] .sph-title { color: #38e1ff; text-shadow: 0 0 14px rgba(56, 225, 255, 0.4); }
[data-theme='dark'] .sph-title i { color: rgba(255, 255, 255, 0.45); }
[data-theme='dark'] .sph-meta { color: rgba(255, 255, 255, 0.36); }
[data-theme='dark'] .stat-item + .stat-item::before { background: rgba(255, 255, 255, 0.09); }
[data-theme='dark'] .stat-item--cyan { --stat-main: #38e1ff; --stat-bar: #00e5ff; --stat-glow: rgba(0, 229, 255, 0.5); }
[data-theme='dark'] .stat-item--magenta { --stat-main: #ff5aa5; --stat-bar: #ff2d8a; --stat-glow: rgba(255, 45, 138, 0.5); }
[data-theme='dark'] .stat-item--lime { --stat-main: #c8ff3d; --stat-bar: #c8ff3d; --stat-glow: rgba(200, 255, 61, 0.42); }
[data-theme='dark'] .stat-value em { color: rgba(255, 255, 255, 0.46); }
[data-theme='dark'] .num-skeleton {
  background: linear-gradient(90deg, rgba(255,255,255,0.08) 25%, rgba(255,255,255,0.18) 50%, rgba(255,255,255,0.08) 75%);
  background-size: 200% 100%;
}
[data-theme='dark'] .stat-label { color: rgba(255, 255, 255, 0.66); }
[data-theme='dark'] .stat-label span { color: rgba(255, 255, 255, 0.36); }
[data-theme='dark'] .stat-meter { background: rgba(255, 255, 255, 0.08); }
[data-theme='dark'] .stat-meter i { box-shadow: 0 0 12px var(--stat-glow); }
[data-theme='dark'] .stat-delta { color: rgba(255, 255, 255, 0.34); }

/* Responsive */
@media (max-width: 768px) {
  .clock-time { font-size: 2.4rem; }
  .stat-panel { padding: 16px 18px 18px; }
  .stats-grid { grid-template-columns: 1fr; gap: 18px; }
  .stat-item { padding: 0 2px; }
  .stat-item + .stat-item::before { left: 0; right: 0; top: -9px; bottom: auto; width: auto; height: 1px; }
  .bottom-row { grid-template-columns: 1fr; }
}
</style>
