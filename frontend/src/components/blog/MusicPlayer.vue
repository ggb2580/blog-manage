<template>
  <div class="music-player glass">
    <audio ref="audioRef" @timeupdate="onTimeUpdate" @ended="onEnded" @loadedmetadata="onLoaded" @error="onAudioError"></audio>
    <div class="player-cover">
      <img v-if="currentSong.cover && !coverError" :src="currentSong.cover" :alt="currentSong.title" @error="coverError = true" />
      <div v-else class="cover-fallback">♪</div>
      <div class="playing-indicator" v-if="isPlaying">
        <span></span><span></span><span></span>
      </div>
    </div>
    <div class="player-info">
      <div class="player-song">{{ currentSong.title }}</div>
      <div class="player-artist">{{ currentSong.artist }}</div>
      <div class="player-error" v-if="errorTip">{{ errorTip }}</div>
    </div>
    <div class="player-progress">
      <div class="progress-bar" ref="progressBarRef" @click="seek">
        <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
      </div>
      <div class="progress-time">
        <span>{{ formatTime(currentTime) }}</span>
        <span>{{ formatTime(duration || currentSong.duration) }}</span>
      </div>
    </div>
    <div class="player-controls">
      <button class="player-btn" @click="prev" title="上一首">
        <svg viewBox="0 0 24 24"><path d="M6 6h2v12H6zm3.5 6l8.5 6V6z"/></svg>
      </button>
      <button class="player-btn play-btn" @click="togglePlay" title="播放/暂停">
        <svg viewBox="0 0 24 24">
          <path v-if="isPlaying" d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>
          <path v-else d="M8 5v14l11-7z"/>
        </svg>
      </button>
      <button class="player-btn" @click="next" title="下一首">
        <svg viewBox="0 0 24 24"><path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/></svg>
      </button>
    </div>
    <div class="volume-wrap">
      <svg viewBox="0 0 24 24"><path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"/></svg>
      <div class="volume-bar" ref="volumeBarRef" @click="setVolume">
        <div class="volume-fill" :style="{ width: volume * 100 + '%' }"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useSiteStore } from '../../stores/site'

const props = defineProps({
  // 是否处于首页（离开首页时保持 DOM 与已加载的封面，仅停止播放）
  active: { type: Boolean, default: true }
})
const siteStore = useSiteStore()

function isSafeSrc(src) {
  return typeof src === 'string' && /^(https?:\/\/|\/(?!\/))/i.test(src.trim())
}

// 歌单来自后台「系统设置」，过滤无效条目，避免坏数据导致播放器异常
const playlist = computed(() =>
  (siteStore.musicPlaylist || [])
    .filter(song => song && isSafeSrc(song.src))
    .map(song => ({
      title: (typeof song.title === 'string' && song.title.trim()) || '未命名歌曲',
      artist: (typeof song.artist === 'string' && song.artist.trim()) || '未知歌手',
      cover: typeof song.cover === 'string' ? song.cover.trim() : '',
      src: song.src.trim(),
      duration: Number(song.duration) || 0
    }))
)

const EMPTY_SONG = { title: '', artist: '', cover: '', src: '', duration: 0 }

const currentIndex = ref(0)
const isPlaying = ref(false)
const volume = ref(0.7)
const currentTime = ref(0)
const duration = ref(0)
const coverError = ref(false)
const errorTip = ref('')
const audioRef = ref(null)
const progressBarRef = ref(null)
const volumeBarRef = ref(null)

const currentSong = computed(() => playlist.value[currentIndex.value] || playlist.value[0] || EMPTY_SONG)
const progressPercent = computed(() => {
  if (duration.value === 0) return 0
  return Math.min((currentTime.value / duration.value) * 100, 100)
})

function formatTime(sec) {
  if (!sec || isNaN(sec) || !Number.isFinite(sec)) return '0:00'
  const m = Math.floor(sec / 60)
  const s = Math.floor(sec % 60)
  return m + ':' + (s < 10 ? '0' : '') + s
}

function loadSong(index, autoPlay = true) {
  const audio = audioRef.value
  if (!audio || !playlist.value.length) return
  const song = playlist.value[index]
  if (!song) return
  currentIndex.value = index
  currentTime.value = 0
  duration.value = song.duration
  coverError.value = false
  errorTip.value = ''
  audio.src = song.src
  audio.load()
  if (autoPlay) {
    isPlaying.value = true
    audio.play().catch(() => {
      isPlaying.value = false
      errorTip.value = '音频加载失败，请检查音源地址'
    })
  }
}

function togglePlay() {
  const audio = audioRef.value
  if (!audio) return
  if (isPlaying.value) {
    audio.pause()
    isPlaying.value = false
    return
  }
  if (!currentSong.value.src) return
  if (!audio.src) {
    audio.src = currentSong.value.src
    audio.load()
  }
  errorTip.value = ''
  isPlaying.value = true
  audio.play().catch(() => {
    isPlaying.value = false
    errorTip.value = '音频加载失败，请检查音源地址'
  })
}

function prev() {
  const len = playlist.value.length
  if (!len) return
  loadSong((currentIndex.value - 1 + len) % len)
}

function next() {
  const len = playlist.value.length
  if (!len) return
  loadSong((currentIndex.value + 1) % len)
}

function seek(e) {
  const audio = audioRef.value
  if (!audio || !duration.value || !progressBarRef.value) return
  const rect = progressBarRef.value.getBoundingClientRect()
  if (!rect.width) return
  const pct = Math.min(Math.max((e.clientX - rect.left) / rect.width, 0), 1)
  audio.currentTime = pct * duration.value
  currentTime.value = audio.currentTime
}

function setVolume(e) {
  const audio = audioRef.value
  if (!audio || !volumeBarRef.value) return
  const rect = volumeBarRef.value.getBoundingClientRect()
  if (!rect.width) return
  const val = Math.min(Math.max((e.clientX - rect.left) / rect.width, 0), 1)
  volume.value = val
  audio.volume = val
}

function onTimeUpdate() {
  const audio = audioRef.value
  if (!audio) return
  currentTime.value = audio.currentTime
}

function onEnded() {
  next()
}

function onLoaded() {
  const audio = audioRef.value
  if (!audio) return
  duration.value = Number.isFinite(audio.duration) && audio.duration > 0
    ? audio.duration
    : (currentSong.value.duration || 0)
}

function onAudioError() {
  isPlaying.value = false
  errorTip.value = '音频加载失败，请检查音源地址'
}

// 后台保存歌单后播放器即时刷新：回到第一首并停止播放，避免继续播放旧音源
const playlistSignature = computed(() => playlist.value.map(song => song.src).join('|'))
watch(playlistSignature, () => {
  const audio = audioRef.value
  currentIndex.value = 0
  currentTime.value = 0
  duration.value = 0
  coverError.value = false
  errorTip.value = ''
  if (audio) {
    audio.pause()
    isPlaying.value = false
    audio.removeAttribute('src')
    audio.load()
  }
})

watch(currentIndex, () => {
  coverError.value = false
})

onMounted(() => {
  const audio = audioRef.value
  if (audio) {
    audio.volume = volume.value
  }
})

function stopAndClearAudio() {
  const audio = audioRef.value
  if (!audio) return
  audio.pause()
  audio.removeAttribute('src')
  audio.load()
  isPlaying.value = false
  currentTime.value = 0
  duration.value = 0
}

// 离开首页时代替原来的“卸载即停播”：保留封面等 DOM，避免回首页时封面空白后突然出现
watch(() => props.active, (active) => {
  if (!active) stopAndClearAudio()
})

onBeforeUnmount(stopAndClearAudio)
</script>

<style scoped>
.music-player {
  position: fixed;
  right: calc((100vw - 1200px) / 2 + 24px);
  top: 50%;
  transform: translateY(-50%);
  width: 250px;
  padding: 20px;
  z-index: 50;
}
.music-player:hover {
  border-color: rgba(255,255,255,0.8);
  box-shadow: 0 8px 30px rgba(0,0,0,0.06);
}

.player-cover {
  position: relative;
  width: 100%;
  height: 150px;
  border-radius: var(--radius-md);
  overflow: hidden;
  margin-bottom: 14px;
}
.player-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 2.4rem;
  color: #fff;
  background: linear-gradient(135deg, #ff6b9d, #b388ff);
}

.playing-indicator {
  position: absolute;
  bottom: 8px;
  right: 8px;
  display: flex;
  align-items: flex-end;
  gap: 2px;
  height: 16px;
  background: rgba(0,0,0,0.4);
  padding: 3px 4px;
  border-radius: 4px;
}
.playing-indicator span {
  display: inline-block;
  width: 3px;
  background: #fff;
  border-radius: 2px;
  animation: soundWave 0.8s ease-in-out infinite alternate;
  height: 100%;
}
.playing-indicator span:nth-child(1) { animation-delay: 0s; height: 60%; }
.playing-indicator span:nth-child(2) { animation-delay: 0.25s; height: 100%; }
.playing-indicator span:nth-child(3) { animation-delay: 0.5s; height: 40%; }

@keyframes soundWave {
  from { transform: scaleY(0.4); }
  to { transform: scaleY(1); }
}

.player-info {
  text-align: center;
  margin-bottom: 12px;
}
.player-song {
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--text-primary, #1d1d1f);
  margin-bottom: 2px;
}
.player-artist {
  font-size: 0.78rem;
  color: var(--text-muted, rgba(0,0,0,0.4));
}
.player-error {
  margin-top: 4px;
  font-size: 0.7rem;
  color: #e5484d;
}

.player-progress {
  margin-bottom: 12px;
}
.progress-bar {
  width: 100%;
  height: 4px;
  border-radius: 2px;
  background: rgba(0,0,0,0.06);
  cursor: pointer;
  position: relative;
  overflow: hidden;
}
.progress-fill {
  height: 100%;
  border-radius: 2px;
  background: linear-gradient(90deg, #ff6b9d, #b388ff);
  transition: width 0.1s;
}
.progress-time {
  display: flex;
  justify-content: space-between;
  font-size: 0.7rem;
  color: var(--text-muted, rgba(0,0,0,0.4));
  margin-top: 4px;
}

.player-controls {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
}
.player-btn {
  background: none;
  border: none;
  color: var(--text-primary, #1d1d1f);
  cursor: pointer;
  transition: all 0.35s cubic-bezier(0.4,0,0.2,1);
  opacity: 0.5;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
}
.player-btn:hover {
  opacity: 0.8;
  background: rgba(0,0,0,0.04);
}
.player-btn.play-btn {
  width: 44px;
  height: 44px;
  background: rgba(0,0,0,0.04);
}
.player-btn.play-btn:hover {
  background: rgba(0,0,0,0.08);
}
.player-btn svg {
  width: 20px;
  height: 20px;
  fill: currentColor;
}
.player-btn.play-btn svg {
  width: 24px;
  height: 24px;
}

.volume-wrap {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
}
.volume-wrap svg {
  width: 14px;
  height: 14px;
  fill: var(--text-muted, rgba(0,0,0,0.4));
  flex-shrink: 0;
}
.volume-bar {
  flex: 1;
  height: 3px;
  border-radius: 2px;
  background: rgba(0,0,0,0.08);
  cursor: pointer;
  position: relative;
  overflow: hidden;
}
.volume-fill {
  height: 100%;
  border-radius: 2px;
  background: #b388ff;
}

[data-theme='dark'] .player-song { color: #f5f5f7; }
[data-theme='dark'] .player-artist { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .progress-bar { background: rgba(255,255,255,0.1); }
[data-theme='dark'] .progress-time { color: rgba(255,255,255,0.4); }
[data-theme='dark'] .volume-bar { background: rgba(255,255,255,0.1); }
[data-theme='dark'] .volume-wrap svg { fill: rgba(255,255,255,0.4); }
[data-theme='dark'] .player-btn { color: #f5f5f7; }
[data-theme='dark'] .player-btn:hover { background: rgba(255,255,255,0.08); }
[data-theme='dark'] .player-btn.play-btn { background: rgba(255,255,255,0.08); }
[data-theme='dark'] .player-btn.play-btn:hover { background: rgba(255,255,255,0.12); }

@media (max-width: 1100px) {
  .music-player {
    position: static;
    transform: none;
    width: 100%;
  }
}
</style>
