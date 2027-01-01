<template>
  <div class="settings-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">系统设置</h2>
        <p class="page-sub">配置站点信息、首页展示、时钟问候语、音乐播放器与背景外观</p>
      </div>
    </div>

    <nav class="settings-nav" aria-label="设置分区">
      <button
        v-for="sec in SECTIONS"
        :key="sec.id"
        type="button"
        class="settings-nav-item"
        :class="{ 'is-active': activeSection === sec.id }"
        @click="scrollToSection(sec.id)"
      >
        {{ sec.label }}
      </button>
    </nav>

    <el-form
      ref="formRef"
      :model="form"
      label-width="120px"
      class="settings-form"
      @submit.prevent
    >
      <el-card id="sec-site" class="form-section" shadow="never">
        <template #header>
          <span class="section-title">站点信息</span>
        </template>
        <el-form-item label="站点标题" prop="siteTitle">
          <el-input v-model="form.siteTitle" placeholder="输入博客标题" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="站点描述" prop="siteDescription">
          <el-input v-model="form.siteDescription" type="textarea" :rows="3" placeholder="一段简短的描述" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="ICP 备案号" prop="icpNumber">
          <el-input v-model="form.icpNumber" placeholder="如：浙 ICP 备 12345678 号-1（留空则不显示，公网备案后填写）" maxlength="60" />
        </el-form-item>
        <el-form-item label="评论敏感词" prop="sensitiveWords">
          <el-input v-model="form.sensitiveWords" type="textarea" :rows="2"
            placeholder="逗号或换行分隔，命中后拒绝提交；留空则不启用" maxlength="1000" />
        </el-form-item>
      </el-card>

      <el-card id="sec-home" class="form-section" shadow="never">
        <template #header>
          <span class="section-title">首页设置</span>
        </template>

        <el-form-item label="站点头像">
          <div class="upload-area">
            <img :src="form.siteAvatar || '/avatar-default.svg'" class="avatar-preview" alt="头像预览" />
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              :before-upload="beforeImageUpload"
              :on-success="handleAvatarSuccess"
              :on-error="handleUploadError"
              accept="image/png,image/jpeg,image/gif,image/webp"
            >
              <el-button type="primary" plain>
                <el-icon><Plus /></el-icon> 上传头像
              </el-button>
            </el-upload>
            <el-button v-if="form.siteAvatar" size="small" type="danger" plain @click="form.siteAvatar = ''">恢复默认</el-button>
          </div>
          <div class="form-tip">显示在侧边栏与关于页，建议使用正方形图片</div>
        </el-form-item>

        <el-form-item label="侧边栏简介">
          <el-input v-model="form.homeBio" type="textarea" :rows="3" placeholder="展示在首页侧边栏头像下方，留空则不显示" maxlength="200" show-word-limit />
        </el-form-item>

        <el-form-item label="建站日期">
          <el-date-picker
            v-model="form.siteStartDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择建站日期"
            :clearable="false"
            style="width: 200px"
          />
          <div class="form-tip">用于计算首页的「已运行天数」</div>
        </el-form-item>

        <el-form-item label="首页公告">
          <div class="row-list">
            <div v-for="(item, idx) in form.announcements" :key="idx" class="row-item">
              <el-input v-model="item.text" placeholder="公告内容，例如：评论系统已开放" maxlength="100" />
              <el-button type="danger" plain :icon="Delete" circle title="删除" @click="form.announcements.splice(idx, 1)" />
            </div>
            <el-button size="small" :icon="Plus" @click="form.announcements.push({ text: '' })">添加公告</el-button>
          </div>
        </el-form-item>

        <el-form-item label="快捷链接">
          <div class="row-list">
            <div v-for="(link, idx) in form.links" :key="idx" class="row-item">
              <el-input v-model="link.label" placeholder="名称（如 分类浏览）" style="width: 160px" />
              <el-input v-model="link.url" placeholder="链接（站内 /categories 或 https://...）" />
              <el-button type="danger" plain :icon="Delete" circle title="删除" @click="form.links.splice(idx, 1)" />
            </div>
            <el-button size="small" :icon="Plus" @click="form.links.push({ label: '', url: '' })">添加快捷链接</el-button>
            <div class="form-tip">以 / 开头为站内跳转，http(s):// 开头为外部链接，其他格式会被忽略</div>
          </div>
        </el-form-item>
      </el-card>

      <el-card id="sec-greetings" class="form-section" shadow="never">
        <template #header>
          <span class="section-title">时钟问候语</span>
        </template>

        <div class="greeting-list">
          <div class="greeting-head">
            <span class="greeting-col-time">开始时间</span>
            <span class="greeting-col-arrow" />
            <span class="greeting-col-end">结束时间</span>
            <span class="greeting-col-text">问候语内容</span>
            <span class="greeting-col-op" />
          </div>
          <div v-for="(item, idx) in form.greetings" :key="idx" class="greeting-row">
            <el-select
              v-model="item.time"
              class="greeting-time"
              placeholder="开始时间"
              @change="sortGreetings"
            >
              <el-option v-for="t in greetingTimeOptions" :key="t" :label="t" :value="t" />
            </el-select>
            <span class="greeting-arrow">→</span>
            <span class="greeting-end" :class="{ 'is-next-day': isLastGreeting(idx) && !startsAtMidnight }">
              {{ greetingEndLabel(idx) }}
            </span>
            <el-input
              v-model="item.text"
              class="greeting-text"
              placeholder="例如：🌙 夜深了，早点休息（可带 emoji 与文字）"
              maxlength="40"
              show-word-limit
            />
            <el-button
              class="greeting-del"
              type="danger"
              plain
              :icon="Delete"
              circle
              title="删除该时段"
              :disabled="form.greetings.length <= 1"
              @click="removeGreeting(idx)"
            />
          </div>
          <el-button size="small" :icon="Plus" :disabled="form.greetings.length >= 12" @click="addGreeting">
            添加时段
          </el-button>
          <div class="form-tip">
            每个时段从「开始时间」起生效，到下一个时段的开始时间结束；最后一段会延续到次日第一个时段开始（显示为 24:00 或「次日 xx:xx」）。首页时钟下方的问候语会按当前时间自动切换，修改开始时间后自动按时段先后排序。
          </div>
        </div>
      </el-card>

      <el-card id="sec-music" class="form-section" shadow="never">
        <template #header>
          <span class="section-title">音乐播放器</span>
        </template>

        <el-form-item label="启用播放器">
          <el-switch v-model="form.musicEnabled" />
          <span class="form-tip inline-tip">关闭后首页不再显示音乐播放器</span>
        </el-form-item>

        <el-form-item label="播放列表">
          <div class="song-list">
            <div v-for="(song, idx) in form.songs" :key="idx" class="song-card">
              <div class="song-cover">
                <img v-if="song.cover" :src="song.cover" alt="" @error="song.cover = ''" />
                <span v-else>♪</span>
              </div>
              <div class="song-fields">
                <div class="song-row">
                  <el-input v-model="song.title" placeholder="歌曲名" maxlength="60" />
                  <el-input v-model="song.artist" placeholder="歌手" maxlength="60" />
                </div>
                <div class="song-row">
                  <el-input v-model="song.src" placeholder="音频地址，或点击右侧上传音频" />
                  <el-upload
                    :action="audioUploadUrl"
                    :headers="uploadHeaders"
                    :show-file-list="false"
                    :before-upload="beforeAudioUpload"
                    :on-success="(res, file) => handleAudioSuccess(res, idx, file)"
                    :on-error="handleAudioError"
                    accept=".mp3,.wav,.ogg,.m4a,.flac,.aac,audio/*"
                  >
                    <el-button type="primary" plain>上传音频</el-button>
                  </el-upload>
                </div>
                <div class="song-row">
                  <el-input v-model="song.cover" placeholder="封面图片地址（可选）" />
                  <el-upload
                    :action="uploadUrl"
                    :headers="uploadHeaders"
                    :show-file-list="false"
                    :before-upload="beforeImageUpload"
                    :on-success="(res) => handleCoverSuccess(res, idx)"
                    :on-error="handleUploadError"
                    accept="image/png,image/jpeg,image/gif,image/webp"
                  >
                    <el-button plain>上传封面</el-button>
                  </el-upload>
                </div>
              </div>
              <div class="song-ops">
                <el-button size="small" :disabled="idx === 0" @click="moveSong(idx, -1)">上移</el-button>
                <el-button size="small" :disabled="idx === form.songs.length - 1" @click="moveSong(idx, 1)">下移</el-button>
                <el-button size="small" type="danger" plain @click="form.songs.splice(idx, 1)">删除</el-button>
              </div>
            </div>
            <el-button size="small" :icon="Plus" @click="addSong">添加歌曲</el-button>
            <div class="form-tip">支持 mp3 / wav / ogg / m4a / flac / aac，单个文件不超过 20MB；音频地址留空的歌曲不会保存</div>
          </div>
        </el-form-item>
      </el-card>

      <el-card id="sec-bg" class="form-section" shadow="never">
        <template #header>
          <span class="section-title">背景设置</span>
        </template>

        <el-form-item label="背景类型">
          <el-radio-group v-model="form.bgType" class="bg-type-group">
            <el-radio-button value="gradient">
              <div class="type-option">
                <span class="type-icon type-gradient" />
                <span>渐变动画</span>
              </div>
            </el-radio-button>
            <el-radio-button value="particles">
              <div class="type-option">
                <span class="type-icon type-particles" />
                <span>粒子动画</span>
              </div>
            </el-radio-button>
            <el-radio-button value="ribbons">
              <div class="type-option">
                <span class="type-icon type-ribbons" />
                <span>流动彩带</span>
              </div>
            </el-radio-button>
            <el-radio-button value="solid">
              <div class="type-option">
                <span class="type-icon type-solid" />
                <span>纯色</span>
              </div>
            </el-radio-button>
          </el-radio-group>
          <div v-if="form.bgType === 'ribbons'" class="form-tip">
            与参考站相同的彩虹绸带背景；下方颜色一/二仅在「站点配色」模式下生效
          </div>
        </el-form-item>

        <el-form-item v-if="form.bgType === 'ribbons'" label="彩带数量">
          <el-slider v-model="ribbonCount" :min="1" :max="8" :step="1" show-input style="width: 240px" />
        </el-form-item>
        <el-form-item v-if="form.bgType === 'ribbons'" label="流动速度">
          <el-slider v-model="ribbonSpeed" :min="80" :max="400" :step="20" show-input style="width: 240px" />
          <div class="form-tip">彩带横向流动的快慢，值越大流得越快</div>
        </el-form-item>
        <el-form-item v-if="form.bgType === 'ribbons'" label="变化节奏">
          <el-slider v-model="ribbonRhythm" :min="0.2" :max="2" :step="0.1" show-input style="width: 240px" />
          <div class="form-tip">彩带出现、淡入淡出的节奏；调小更慢更柔和（默认 0.5，不晃眼）</div>
        </el-form-item>
        <el-form-item v-if="form.bgType === 'ribbons'" label="透明度">
          <el-slider v-model="ribbonAlpha" :min="0.1" :max="1" :step="0.05" show-input style="width: 240px" />
        </el-form-item>
        <el-form-item v-if="form.bgType === 'ribbons'" label="彩带配色">
          <el-radio-group v-model="ribbonPalette">
            <el-radio-button value="rainbow">参考站彩虹</el-radio-button>
            <el-radio-button value="site">站点配色</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.bgType === 'ribbons'" label="显示范围">
          <el-radio-group v-model="ribbonScope">
            <el-radio-button value="home">仅首页</el-radio-button>
            <el-radio-button value="all">全站前台</el-radio-button>
          </el-radio-group>
          <div class="form-tip">全站：文章/分类/关于等页面也像首页那样透出彩带（默认）；仅首页：其它页面不显示彩带</div>
        </el-form-item>

        <el-form-item label="颜色一">
          <el-color-picker v-model="form.color1" show-alpha :predefine="PRESET_COLORS" />
        </el-form-item>

        <el-form-item label="颜色二">
          <el-color-picker v-model="form.color2" show-alpha :predefine="PRESET_COLORS" />
        </el-form-item>

        <el-form-item v-if="form.bgType === 'particles'" label="粒子数量">
          <el-slider v-model="particleCount" :min="20" :max="120" :step="10" show-input style="width: 240px" />
        </el-form-item>

        <el-form-item label="背景图片">
          <div class="upload-area">
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              :before-upload="beforeImageUpload"
              :on-success="handleUploadSuccess"
              :on-error="handleUploadError"
              accept="image/png,image/jpeg,image/gif,image/webp"
              class="bg-uploader"
            >
              <el-button type="primary" plain>
                <el-icon><Plus /></el-icon> 选择图片
              </el-button>
            </el-upload>
            <span class="upload-hint">建议尺寸 1920×1080 以上，将覆盖其他效果</span>
          </div>
          <div v-if="form.bgImage" class="uploaded-preview">
            <img :src="form.bgImage" class="preview-thumb" />
            <el-button size="small" type="danger" plain @click="form.bgImage = ''">移除</el-button>
          </div>
        </el-form-item>
      </el-card>

      <el-card id="sec-about" class="form-section" shadow="never">
        <template #header>
          <span class="section-title">关于页面</span>
        </template>
        <el-form-item label="关于内容">
          <el-input v-model="form.aboutContent" type="textarea" :rows="10" placeholder="支持 Markdown 格式&#10;可以写个人介绍、博客历程、联系方式等" maxlength="10000" show-word-limit />
          <div class="form-tip">支持 Markdown 语法，将在 /about 页面渲染</div>
        </el-form-item>
        <el-form-item label="社交链接">
          <div class="social-list">
            <div v-for="(link, idx) in form.socialLinks" :key="idx" class="row-item">
              <el-input v-model="link.label" placeholder="名称（如 GitHub）" style="width: 140px" />
              <el-input v-model="link.url" placeholder="链接地址" />
              <el-button type="danger" plain :icon="Delete" circle title="删除" @click="removeSocial(idx)" />
            </div>
            <el-button size="small" :icon="Plus" @click="addSocial">添加链接</el-button>
          </div>
        </el-form-item>
      </el-card>

      <el-card id="sec-preview" class="form-section" shadow="never">
        <template #header>
          <span class="section-title">实时预览</span>
        </template>
        <div class="live-preview" :style="previewStyle" />
      </el-card>

      <div class="form-actions">
        <el-button type="primary" size="large" @click="handleSave" :loading="saving" :disabled="!dirty && !saving">
          {{ dirty ? '保存设置' : '当前设置已是最新' }}
        </el-button>
      </div>
    </el-form>

    <transition name="savebar">
      <div v-if="dirty" class="save-bar" role="status">
        <span class="save-bar-text"><span class="save-dot" />有未保存的修改</span>
        <div class="save-bar-actions">
          <el-button size="small" @click="discardChanges">放弃修改</el-button>
          <el-button size="small" type="primary" :loading="saving" @click="handleSave">保存设置</el-button>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { toast } from '../../composables/useToast'
import { Plus, Delete } from '@element-plus/icons-vue'
import { useSiteStore } from '../../stores/site'
import { updateSiteSettings } from '../../api/settings'
import {
  DEFAULT_GREETINGS,
  normalizeGreetings,
  formatMinutes,
  parseTimeToMinutes
} from '../../utils/greeting'

const siteStore = useSiteStore()
const formRef = ref(null)
const saving = ref(false)

const SECTIONS = [
  { id: 'sec-site', label: '站点信息' },
  { id: 'sec-home', label: '首页设置' },
  { id: 'sec-greetings', label: '时钟问候语' },
  { id: 'sec-music', label: '音乐播放器' },
  { id: 'sec-bg', label: '背景设置' },
  { id: 'sec-about', label: '关于页面' },
  { id: 'sec-preview', label: '实时预览' }
]
const activeSection = ref('sec-site')
const snapshot = ref('')

function serializeState() {
  return JSON.stringify({
    ...form,
    particleCount: particleCount.value,
    ribbonCount: ribbonCount.value,
    ribbonSpeed: ribbonSpeed.value,
    ribbonRhythm: ribbonRhythm.value,
    ribbonAlpha: ribbonAlpha.value,
    ribbonPalette: ribbonPalette.value,
    ribbonScope: ribbonScope.value
  })
}
const dirty = computed(() => snapshot.value !== '' && serializeState() !== snapshot.value)

function scrollToSection(id) {
  activeSection.value = id
  const el = document.getElementById(id)
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function onWindowScroll() {
  let current = SECTIONS[0].id
  for (const sec of SECTIONS) {
    const el = document.getElementById(sec.id)
    if (!el) continue
    if (el.getBoundingClientRect().top <= 150) current = sec.id
  }
  if (window.innerHeight + window.scrollY >= document.documentElement.scrollHeight - 8) {
    current = SECTIONS[SECTIONS.length - 1].id
  }
  activeSection.value = current
}

function discardChanges() {
  if (!snapshot.value) return
  const prev = JSON.parse(snapshot.value)
  const { particleCount: pc, ribbonCount: rc, ribbonSpeed: rs, ribbonRhythm: rr, ribbonAlpha: ra, ribbonPalette: rp, ribbonScope: rsc, ...rest } = prev
  Object.assign(form, rest)
  particleCount.value = pc
  ribbonCount.value = rc
  ribbonSpeed.value = rs
  ribbonRhythm.value = rr
  ribbonAlpha.value = ra
  ribbonPalette.value = rp
  ribbonScope.value = rsc
  toast.info('已放弃未保存的修改')
}

const PRESET_COLORS = [
  '#0071e3', '#667eea', '#764ba2', '#f093fb', '#f5576c',
  '#4facfe', '#00f2fe', '#43e97b', '#38f9d7', '#fa709a',
  '#fee140', '#a18cd1', '#fbc2eb', '#30cfd0', '#330867'
]

const MAX_IMAGE_SIZE = 5 * 1024 * 1024
const MAX_AUDIO_SIZE = 20 * 1024 * 1024

const form = reactive({
  siteTitle: '个人博客',
  siteDescription: '',
  icpNumber: '',
  sensitiveWords: '',
  siteAvatar: '',
  homeBio: '',
  siteStartDate: '2025-01-01',
  announcements: [],
  links: [],
  musicEnabled: true,
  songs: [],
  greetings: [],
  bgType: 'gradient',
  color1: '#667eea',
  color2: '#764ba2',
  bgImage: '',
  aboutContent: '',
  socialLinks: []
})

const particleCount = ref(60)
const ribbonCount = ref(3)
const ribbonSpeed = ref(200)
const ribbonRhythm = ref(0.5)
const ribbonAlpha = ref(0.65)
const ribbonPalette = ref('rainbow')
const ribbonScope = ref('all')

function addSocial() {
  form.socialLinks.push({ label: '', url: '' })
}
function removeSocial(idx) {
  form.socialLinks.splice(idx, 1)
}

function addSong() {
  form.songs.push({ title: '', artist: '', cover: '', src: '' })
}

function moveSong(idx, dir) {
  const target = idx + dir
  if (target < 0 || target >= form.songs.length) return
  const [item] = form.songs.splice(idx, 1)
  form.songs.splice(target, 0, item)
}

const uploadUrl = computed(() => {
  const base = import.meta.env.VITE_API_BASE_URL || ''
  return `${base}/api/admin/upload/image`
})

const audioUploadUrl = computed(() => {
  const base = import.meta.env.VITE_API_BASE_URL || ''
  return `${base}/api/admin/upload/audio`
})

const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { Authorization: `Bearer ${token}` } : {}
})

// 问候语开始时间选项：每 30 分钟一个档位
const greetingTimeOptions = Array.from({ length: 48 }, (_, i) => formatMinutes(i * 30))

const startsAtMidnight = computed(() => form.greetings[0]?.time === '00:00')

function isLastGreeting(idx) {
  return idx === form.greetings.length - 1
}

function greetingEndLabel(idx) {
  const next = form.greetings[idx + 1]
  if (next) return next.time
  return startsAtMidnight.value ? '24:00' : `次日 ${form.greetings[0]?.time || '00:00'}`
}

function sortGreetings() {
  form.greetings.sort((a, b) => {
    const ma = parseTimeToMinutes(a.time)
    const mb = parseTimeToMinutes(b.time)
    return (ma === null ? 0 : ma) - (mb === null ? 0 : mb)
  })
}

function addGreeting() {
  const used = new Set(form.greetings.map(g => g.time))
  let minutes = 0
  if (form.greetings.length) {
    const last = parseTimeToMinutes(form.greetings[form.greetings.length - 1].time)
    minutes = last === null ? 0 : last + 30
  }
  for (let i = 0; i < 48; i++) {
    if (!used.has(formatMinutes(minutes))) break
    minutes += 30
  }
  form.greetings.push({ time: formatMinutes(minutes), text: '' })
  sortGreetings()
}

function removeGreeting(idx) {
  if (form.greetings.length <= 1) return
  form.greetings.splice(idx, 1)
}

const previewStyle = computed(() => {
  if (form.bgType === 'gradient') {
    return {
      background: `linear-gradient(135deg, ${form.color1}, ${form.color2})`,
      backgroundSize: '400% 400%',
      animation: 'previewShift 3s ease infinite',
    }
  }
  if (form.bgType === 'solid') {
    return { background: form.color1 }
  }
  if (form.bgType === 'ribbons') {
    return {
      background: 'conic-gradient(from 0deg, #ff7eb3, #a18cd1, #54b5db, #f6d365, #ff7eb3)',
      animation: 'previewShift 3s ease infinite'
    }
  }
  return {
    background: `linear-gradient(135deg, ${form.color1}, ${form.color2})`,
  }
})

function beforeImageUpload(file) {
  if (file.size > MAX_IMAGE_SIZE) {
    toast.warning('图片不能超过 5MB')
    return false
  }
  return true
}

function beforeAudioUpload(file) {
  if (file.size > MAX_AUDIO_SIZE) {
    toast.warning('音频文件不能超过 20MB')
    return false
  }
  return true
}

function handleUploadSuccess(res) {
  if (res.code === 200 && res.data?.url) {
    form.bgImage = res.data.url
    toast.success('图片上传成功')
  } else {
    toast.error(res.message || '上传失败')
  }
}

function handleAvatarSuccess(res) {
  if (res.code === 200 && res.data?.url) {
    form.siteAvatar = res.data.url
    toast.success('头像上传成功')
  } else {
    toast.error(res.message || '上传失败')
  }
}

function handleCoverSuccess(res, idx) {
  const song = form.songs[idx]
  if (!song) return
  if (res.code === 200 && res.data?.url) {
    song.cover = res.data.url
    toast.success('封面上传成功')
  } else {
    toast.error(res.message || '上传失败')
  }
}

function handleAudioSuccess(res, idx, file) {
  const song = form.songs[idx]
  if (!song) return
  if (res.code === 200 && res.data?.url) {
    song.src = res.data.url
    if (!song.title && file?.name) {
      song.title = file.name.replace(/\.[^.]+$/, '')
    }
    toast.success('音频上传成功')
  } else {
    toast.error(res.message || '上传失败')
  }
}

function handleUploadError() {
  toast.error('上传失败，请检查文件格式或大小')
}

function handleAudioError() {
  toast.error('音频上传失败，请检查文件格式或大小')
}

async function handleSave() {
  const greetings = normalizeGreetings(form.greetings)
  const emptyGreeting = form.greetings.findIndex(item => !String(item.text || '').trim())
  if (emptyGreeting !== -1) {
    toast.warning(`第 ${emptyGreeting + 1} 个时段的问候语内容不能为空`)
    return
  }
  const times = form.greetings.map(item => item.time)
  if (new Set(times).size !== times.length) {
    toast.warning('存在开始时间相同的时段，请调整后再保存')
    return
  }
  if (!greetings.length) {
    toast.warning('请至少配置一条有效的问候语')
    return
  }
  saving.value = true
  try {
    const settings = {
      site_title: form.siteTitle,
      site_description: form.siteDescription,
      icp_number: form.icpNumber.trim(),
      sensitive_words: form.sensitiveWords.trim(),
      site_avatar: form.siteAvatar,
      home_bio: form.homeBio.trim(),
      site_start_date: form.siteStartDate || '2025-01-01',
      home_announcements: JSON.stringify(
        form.announcements.map(item => item.text.trim()).filter(Boolean)
      ),
      home_links: JSON.stringify(
        form.links
          .map(link => ({ label: link.label.trim(), url: link.url.trim() }))
          .filter(link => link.label && link.url)
      ),
      music_enabled: String(form.musicEnabled),
      clock_greetings: JSON.stringify(greetings),
      music_playlist: JSON.stringify(
        form.songs
          .map(song => ({
            title: song.title.trim(),
            artist: song.artist.trim(),
            cover: song.cover.trim(),
            src: song.src.trim()
          }))
          .filter(song => song.src)
      ),
      bg_type: form.bgType,
      bg_colors: JSON.stringify([form.color1, form.color2]),
      bg_image: form.bgImage,
      about_content: form.aboutContent,
      about_social: JSON.stringify(form.socialLinks.filter(l => l.label && l.url)),
    }
    if (form.bgType === 'particles') {
      settings.particle_count = String(particleCount.value)
    }
    if (form.bgType === 'ribbons') {
      settings.bg_ribbons_count = String(ribbonCount.value)
      settings.bg_ribbons_speed = String(ribbonSpeed.value)
      settings.bg_ribbons_rhythm = String(ribbonRhythm.value)
      settings.bg_ribbons_alpha = String(ribbonAlpha.value)
      settings.bg_ribbons_palette = ribbonPalette.value
      settings.bg_ribbons_scope = ribbonScope.value
    }
    const res = await updateSiteSettings(settings)
    if (res.code === 200) {
      toast.success('设置已保存')
      await siteStore.fetchSettings()
      snapshot.value = serializeState()
    } else {
      toast.error(res.message || '保存失败')
    }
  } catch (e) {
    toast.error('保存失败: ' + (e.message || '未知错误'))
  } finally {
    saving.value = false
  }
}

// 用站点 store 里的设置填充表单（store 启动时已同步读取本地缓存，可首帧直接填充）
function fillForm() {
  form.siteTitle = siteStore.siteTitle
  form.siteDescription = siteStore.siteDescription
  form.icpNumber = siteStore.icpNumber || ''
  form.sensitiveWords = siteStore.sensitiveWords || ''
  form.siteAvatar = siteStore.siteAvatar || ''
  form.homeBio = siteStore.homeBio || ''
  form.siteStartDate = siteStore.siteStartDate || '2025-01-01'
  const greetings = normalizeGreetings(siteStore.clockGreetings)
  form.greetings = (greetings.length ? greetings : DEFAULT_GREETINGS)
    .map(g => ({ time: g.time, text: g.text }))
  form.announcements = (siteStore.homeAnnouncements || [])
    .filter(item => typeof item === 'string')
    .map(text => ({ text }))
  form.links = (siteStore.homeLinks || [])
    .filter(link => link && typeof link === 'object')
    .map(link => ({ label: link.label || '', url: link.url || '' }))
  form.musicEnabled = siteStore.musicEnabled !== false
  form.songs = (siteStore.musicPlaylist || [])
    .filter(song => song && typeof song === 'object')
    .map(song => ({
      title: song.title || '',
      artist: song.artist || '',
      cover: song.cover || '',
      src: song.src || ''
    }))
  form.bgType = siteStore.bgType
  form.bgImage = siteStore.bgImage || ''
  particleCount.value = Math.min(120, Math.max(20, Number(siteStore.particleCount) || 60))
  ribbonCount.value = Math.min(8, Math.max(1, Number(siteStore.ribbonCount) || 3))
  ribbonSpeed.value = Math.min(400, Math.max(80, Number(siteStore.ribbonSpeed) || 200))
  ribbonRhythm.value = Math.min(2, Math.max(0.2, Number(siteStore.ribbonRhythm) || 0.5))
  ribbonAlpha.value = Math.min(1, Math.max(0.1, Number(siteStore.ribbonAlpha) || 0.65))
  ribbonPalette.value = siteStore.ribbonPalette === 'site' ? 'site' : 'rainbow'
  ribbonScope.value = siteStore.ribbonScope === 'all' ? 'all' : 'home'
  form.aboutContent = siteStore.aboutContent || ''
  const rawSocial = siteStore.aboutSocial
  if (rawSocial) {
    try {
      const parsed = typeof rawSocial === 'string' ? JSON.parse(rawSocial) : rawSocial
      form.socialLinks = Array.isArray(parsed) ? parsed : []
    } catch { form.socialLinks = [] }
  }
  const colors = siteStore.bgColors
  if (Array.isArray(colors) && colors.length >= 2) {
    form.color1 = colors[0]
    form.color2 = colors[1]
  }
  snapshot.value = serializeState()
}

// 首帧就填好表单：不再先渲染默认空表单、接口返回后再整页长高/填内容
fillForm()

function onBeforeUnload(e) {
  if (!dirty.value) return
  e.preventDefault()
  e.returnValue = ''
}

onBeforeRouteLeave(async () => {
  if (!dirty.value) return true
  try {
    await ElMessageBox.confirm('当前有未保存的设置修改，确定放弃并离开吗？', '未保存修改', {
      type: 'warning',
      confirmButtonText: '放弃并离开',
      cancelButtonText: '继续编辑'
    })
    return true
  } catch {
    return false
  }
})

onMounted(async () => {
  window.addEventListener('scroll', onWindowScroll, { passive: true })
  window.addEventListener('beforeunload', onBeforeUnload)
  // 路由守卫已预取后台设置并校验过登录态；store 未加载完成时补取一次再刷新表单
  if (!siteStore.loaded) {
    await siteStore.fetchSettings()
    fillForm()
  }
  onWindowScroll()
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onWindowScroll)
  window.removeEventListener('beforeunload', onBeforeUnload)
})
</script>

<style scoped>
.settings-page {
  max-width: 880px;
  margin: 0 auto;
}
.settings-nav {
  position: sticky;
  top: 54px;
  z-index: 6;
  display: flex;
  align-items: center;
  gap: 4px;
  margin: -6px 0 14px;
  padding: 6px;
  overflow-x: auto;
  border-radius: 10px;
  border: 1px solid var(--admin-border);
  background: var(--admin-frost);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  scrollbar-width: none;
}
.settings-nav::-webkit-scrollbar { display: none; }
.settings-nav-item {
  flex-shrink: 0;
  height: 28px;
  padding: 0 11px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: var(--color-text-secondary);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition: background-color 0.14s ease, color 0.14s ease;
}
.settings-nav-item:hover { color: var(--color-text-primary); background: var(--admin-hover); }
.settings-nav-item.is-active {
  background: var(--admin-ink);
  color: var(--admin-ink-contrast);
  font-weight: 600;
}
.form-section {
  margin-bottom: 16px;
  scroll-margin-top: 112px;
}
.save-bar {
  position: sticky;
  bottom: 18px;
  z-index: 8;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
  padding: 9px 12px 9px 14px;
  border-radius: 12px;
  border: 1px solid var(--admin-border-strong);
  background: var(--admin-surface);
  box-shadow: var(--admin-shadow-lg);
}
.save-bar-text {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  font-weight: 550;
  color: var(--color-text-primary);
}
.save-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--admin-warning);
  box-shadow: 0 0 0 3px var(--admin-warning-bg);
}
.save-bar-actions { display: flex; align-items: center; gap: 6px; }
.save-bar-actions .el-button + .el-button { margin-left: 0; }
.savebar-enter-active,
.savebar-leave-active { transition: opacity 0.18s ease, transform 0.18s ease; }
.savebar-enter-from,
.savebar-leave-to { opacity: 0; transform: translateY(8px); }
.section-title {
  font-size: 14px;
  font-weight: 600;
  letter-spacing: -0.005em;
  color: var(--color-text-primary);
}
.bg-type-group {
  display: flex;
  gap: 10px;
}
.bg-type-group :deep(.el-radio-button__inner) {
  height: 46px;
  padding: 0 16px;
  border-radius: 12px !important;
  border: 1px solid var(--admin-border-strong);
  background: var(--admin-surface);
  box-shadow: none !important;
}
.bg-type-group :deep(.el-radio-button.is-active .el-radio-button__original-radio:not(:disabled) + .el-radio-button__inner) {
  background: var(--admin-surface);
  border-color: var(--admin-ink);
  color: var(--color-text-primary);
  box-shadow: 0 0 0 1px var(--admin-ink) !important;
  box-shadow: 0 0 0 3px var(--admin-tint) !important;
}
.type-option {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 13px;
}
.type-icon {
  display: inline-block;
  width: 24px;
  height: 24px;
  border-radius: 7px;
  flex-shrink: 0;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.25);
}
.type-gradient {
  background: linear-gradient(135deg, #667eea, #764ba2);
}
.type-particles {
  background: radial-gradient(circle, #667eea 2px, transparent 2px);
  background-size: 8px 8px;
  background-color: #1a1a2e;
}
.type-ribbons {
  background: conic-gradient(from 0deg, #ff7eb3, #a18cd1, #54b5db, #f6d365, #ff7eb3);
}
.type-solid {
  background: #667eea;
}
.upload-area {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}
.upload-hint {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}
.form-tip {
  width: 100%;
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
  margin-top: 4px;
  line-height: 1.5;
}
.inline-tip {
  width: auto;
  margin-top: 0;
  margin-left: 12px;
}
.avatar-preview {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid var(--admin-border);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  background: var(--admin-surface-2);
}
.uploaded-preview {
  margin-top: 10px;
  display: flex;
  align-items: center;
  gap: 12px;
}
.preview-thumb {
  width: 160px;
  height: 90px;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid var(--admin-border);
}
.row-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-start;
}
.row-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 8px;
}
.row-item .el-input {
  flex: 1;
  min-width: 0;
}
.greeting-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-start;
}
.greeting-head,
.greeting-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
}
.greeting-head {
  padding: 0 2px;
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}
.greeting-row {
  padding: 10px 12px;
  border: 1px solid var(--admin-border);
  border-radius: 12px;
  background: var(--admin-surface-2);
}
.greeting-col-time,
.greeting-time {
  width: 118px;
  flex-shrink: 0;
}
.greeting-col-arrow,
.greeting-arrow {
  width: 16px;
  flex-shrink: 0;
  text-align: center;
  color: var(--color-text-tertiary);
}
.greeting-col-end,
.greeting-end {
  width: 96px;
  flex-shrink: 0;
  font-size: 13px;
  font-variant-numeric: tabular-nums;
  color: var(--color-text-secondary);
  white-space: nowrap;
}
.greeting-end.is-next-day {
  color: var(--el-color-primary);
}
.greeting-col-text,
.greeting-text {
  flex: 1;
  min-width: 0;
}
.greeting-col-op,
.greeting-del {
  width: 32px;
  flex-shrink: 0;
}
.greeting-del {
  margin-left: 0;
}
.song-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-start;
}
.song-card {
  width: 100%;
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 14px;
  border: 1px solid var(--admin-border);
  border-radius: 12px;
  background: var(--admin-surface-2);
}
.song-cover {
  width: 62px;
  height: 62px;
  flex-shrink: 0;
  border-radius: 11px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.5rem;
  color: #fff;
  background: linear-gradient(135deg, #ff6b9d, #b388ff);
  box-shadow: 0 4px 10px rgba(179, 136, 255, 0.25);
}
.song-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.song-fields {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.song-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.song-row .el-input {
  flex: 1;
  min-width: 0;
}
.song-ops {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex-shrink: 0;
}
.song-ops .el-button + .el-button {
  margin-left: 0;
}
.live-preview {
  width: 100%;
  height: 160px;
  border-radius: 12px;
  border: 1px solid var(--admin-border);
  overflow: hidden;
}
/* 底部悬浮保存栏：长表单滚动时随时可保存 */
.form-actions {
  position: sticky;
  bottom: 16px;
  z-index: 5;
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  background: var(--admin-frost);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  border: 1px solid var(--admin-border);
  border-radius: 14px;
  box-shadow: var(--admin-shadow);
}

@keyframes previewShift {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}

@media (max-width: 768px) {
  .song-card {
    flex-wrap: wrap;
  }
  .song-ops {
    flex-direction: row;
    width: 100%;
  }
}
</style>
