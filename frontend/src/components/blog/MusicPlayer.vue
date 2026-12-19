<template>
  <div class="music-player glass">
    <audio ref="audioRef" @timeupdate="onTimeUpdate" @ended="onEnded" @loadedmetadata="onLoaded"></audio>
    <div class="player-cover">
      <img :src="currentSong.cover" :alt="currentSong.title" />
      <div class="playing-indicator" v-if="isPlaying">
        <span></span><span></span><span></span>
      </div>
    </div>
    <div class="player-info">
      <div class="player-song">{{ currentSong.title }}</div>
      <div class="player-artist">{{ currentSong.artist }}</div>
    </div>
    <div class="player-progress">
      <div class="progress-bar" ref="progressBarRef" @click="seek">
        <div class="progress-fill" :style="{ width: progressPercent + '%' }"></div>
      </div>
      <div class="progress-time">
        <span>{{ formatTime(currentTime) }}</span>
        <span>{{ formatTime(currentSong.duration) }}</span>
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

const playlist = [
  { title: 'Free Song 1', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music1/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3', duration: 476 },
  { title: 'Free Song 2', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music2/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3', duration: 434 },
  { title: 'Free Song 3', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music3/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3', duration: 456 },
  { title: 'Free Song 4', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music4/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3', duration: 482 },
  { title: 'Free Song 5', artist: 'SoundHelix', cover: 'https://picsum.photos/seed/music5/300/200', src: 'https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3', duration: 388 },
]

const currentIndex = ref(0)
const isPlaying = ref(false)
const volume = ref(0.7)
const currentTime = ref(0)
const duration = ref(0)
const audioRef = ref(null)
const progressBarRef = ref(null)
const volumeBarRef = ref(null)

const currentSong = computed(() => playlist[currentIndex.value])
const progressPercent = computed(() => {
  if (duration.value === 0) return 0
  return Math.min((currentTime.value / duration.value) * 100, 100)
})

function formatTime(sec) {
  if (!sec || isNaN(sec)) return '0:00'
  const m = Math.floor(sec / 60)
  const s = Math.floor(sec % 60)
  return m + ':' + (s < 10 ? '0' : '') + s
}

function loadSong(index) {
  const audio = audioRef.value
  if (!audio) return
  currentIndex.value = index
  currentTime.value = 0
  audio.src = playlist[index].src
  audio.load()
  if (isPlaying.value) {
    audio.play().catch(() => {})
  }
}

function togglePlay() {
  const audio = audioRef.value
  if (!audio) return
  if (isPlaying.value) {
    audio.pause()
  } else {
    if (!audio.src) {
      audio.src = currentSong.value.src
      audio.load()
    }
    audio.play().catch(() => {})
  }
  isPlaying.value = !isPlaying.value
}

function prev() {
  const idx = (currentIndex.value - 1 + playlist.length) % playlist.length
  loadSong(idx)
}

function next() {
  const idx = (currentIndex.value + 1) % playlist.length
  loadSong(idx)
}

function seek(e) {
  const audio = audioRef.value
  if (!audio || !duration.value) return
  const rect = progressBarRef.value.getBoundingClientRect()
  const pct = Math.min(Math.max((e.clientX - rect.left) / rect.width, 0), 1)
  audio.currentTime = pct * duration.value
  currentTime.value = audio.currentTime
}

function setVolume(e) {
  const audio = audioRef.value
  if (!audio) return
  const rect = volumeBarRef.value.getBoundingClientRect()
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
  duration.value = audio.duration || currentSong.value.duration
}

watch(currentIndex, () => {
  isPlaying.value = true
})

onMounted(() => {
  const audio = audioRef.value
  if (audio) {
    audio.volume = volume.value
  }
})

onBeforeUnmount(() => {
  if (audioRef.value) {
    audioRef.value.pause()
    audioRef.value.src = ''
  }
})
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
