<template>
  <div class="video-player-container" v-show="visible">
    <div class="video-wrapper" :class="{
      'fullscreen': isFullscreen,
      'landscape': videoOrientation === 'landscape',
      'portrait': videoOrientation === 'portrait',
      'loading': isLoading
    }">
      <video ref="videoElement" :src="src" :poster="poster" @click="togglePlay" @dblclick="toggleFullscreen"
        @timeupdate="handleTimeUpdate" @loadedmetadata="handleLoadedMetadata" @play="handlePlay" @pause="handlePause"
        @ended="handleEnded" @volumechange="handleVolumeChange" @resize="checkOrientation"></video>

      <!-- 弹幕显示层 -->
      <div class="danmaku-layer" ref="danmakuLayer" v-show="danmakuVisible"></div>

      <!-- 弹幕输入栏 -->
      <div class="danmaku-input-bar" v-show="showDanmakuInput">
        <div class="danmaku-color-picker">
          <span v-for="c in danmakuColors" :key="c" class="color-dot" :style="{ background: c }"
            :class="{ active: danmakuColor === c }" @click="danmakuColor = c"></span>
        </div>
        <input v-model="danmakuText" class="danmaku-input" placeholder="发个弹幕吧..." maxlength="60"
          @keyup.enter="sendDanmaku" ref="danmakuInputRef" />
        <button class="danmaku-send-btn" @click="sendDanmaku">发送</button>
        <button class="danmaku-cancel-btn" @click="showDanmakuInput = false">✕</button>
      </div>

      <div class="controls" v-show="showControls || !isPlaying">
        <div class="progress-bar" @click="seek" @mousemove="updateHoverPosition" @mouseenter="isHoveringProgress = true"
          @mouseleave="isHoveringProgress = false">
          <div class="progress" :style="{ width: progressPercentage + '%' }"></div>
          <div class="buffered" :style="{ width: bufferedPercentage + '%' }"></div>
          <div class="seek-hover" :style="{ left: hoverPosition + '%' }" v-show="isHoveringProgress"></div>
          <div class="hover-time" :style="{ left: hoverPosition + '%' }" v-show="isHoveringProgress">
            {{ formatTime(hoverTime) }}
          </div>
        </div>

        <div class="main-controls">
          <button @click="togglePlay" :aria-label="isPlaying ? 'Pause' : 'Play'">
            <svg class="control-icon" viewBox="0 0 24 24">
              <path v-if="isPlaying" d="M6 19h4V5H6v14zm8-14v14h4V5h-4z" fill="currentColor" />
              <path v-else d="M8 5v14l11-7z" fill="currentColor" />
            </svg>
          </button>

          <div class="time-display">
            {{ formatTime(currentTime) }} / {{ formatDuration(duration) }}
          </div>

          <div class="right-controls">
            <!-- 弹幕开关 -->
            <button @click="danmakuVisible = !danmakuVisible" :title="danmakuVisible ? '关闭弹幕' : '开启弹幕'">
              <svg class="control-icon" viewBox="0 0 24 24" :style="{ opacity: danmakuVisible ? 1 : 0.4 }">
                <path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm0 14H5.17L4 17.17V4h16v12zM10 8v3H7v2h3v3h2v-3h3v-2h-3V8h-2z" fill="currentColor"/>
              </svg>
            </button>

            <button @click="showDanmakuInput = !showDanmakuInput" title="发送弹幕">
              <svg class="control-icon" viewBox="0 0 24 24">
                <path d="M21.99 4c0-1.1-.89-2-1.99-2H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h14l4 4-.01-18zM17 11h-4v4h-2v-4H7V9h4V5h2v4h4v2z" fill="currentColor"/>
              </svg>
            </button>

            <div class="volume-container">
              <button @click="toggleMute" :aria-label="isMuted ? 'Unmute' : 'Mute'">
                <svg class="control-icon" viewBox="0 0 24 24">
                  <path v-if="isMuted"
                    d="M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z" fill="currentColor" />
                  <path v-else d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z" fill="currentColor" />
                </svg>
              </button>
              <input type="range" min="0" max="1" step="0.1" v-model="volume" class="simple-volume-slider" @input="handleVolumeChange" />
            </div>

            <button @click="toggleSpeed" :aria-label="'Playback speed: ' + playbackRate + 'x'" class="speed-btn">
              {{ playbackRate }}x
            </button>

            <button @click="toggleFullscreen" :aria-label="isFullscreen ? 'Exit fullscreen' : 'Enter fullscreen'">
              <svg class="control-icon" viewBox="0 0 24 24">
                <path v-if="isFullscreen" d="M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z" fill="currentColor" />
                <path v-else d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z" fill="currentColor" />
              </svg>
            </button>
          </div>
        </div>
      </div>

      <div class="loading-spinner" v-if="isLoading">
        <div class="spinner"></div>
        <div class="loading-text">正在加载...</div>
      </div>

      <div class="big-play-button" v-if="!isPlaying && !isLoading" @click="togglePlay">
        <div class="play-circle">
          <svg class="play-icon-svg" viewBox="0 0 24 24">
            <path d="M8 5v14l11-7z" fill="white" />
          </svg>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { sendDanmaku as sendDanmakuApi, getDanmakuList } from '@/api/danmakuApi'
import { useUserInfoStore } from '@/stores/userInfo'

const props = defineProps({
  visible: { type: Boolean, default: true },
  src: { type: String, required: false, default: '' },
  poster: { type: String, default: '' },
  autoplay: { type: Boolean, default: false },
  controls: { type: Boolean, default: true },
  loop: { type: Boolean, default: false },
  muted: { type: Boolean, default: false },
  playbackRate: { type: Number, default: 1.0 },
  // 可选：外部传入的 duration（API 数据里有则传入，video 原生不足时回退用）
  duration: { type: Number, default: 0 },
  // 弹幕所需媒体信息
  videoId: { type: Number, default: null },
  mediaSource: { type: String, default: 'user_media' }
})

const emit = defineEmits(['play', 'pause', 'ended', 'timeupdate', 'volumechange', 'fullscreenchange', 'close'])

const userStore = useUserInfoStore()

// Fallback duration（setVideo 传入的外部时长，handleLoadedMetadata 中视频原生时长无效时使用）
const fallbackDuration = ref(0)
const videoElement = ref(null)
const danmakuLayer = ref(null)
const danmakuInputRef = ref(null)
const isPlaying = ref(false)
const isMuted = ref(props.muted)
const isFullscreen = ref(false)
const isLoading = ref(true)
const showControls = ref(props.controls)
const currentTime = ref(0)
const duration = ref(0)
const buffered = ref(0)
const volume = ref(props.muted ? 0 : 0.7)
const playbackRate = ref(props.playbackRate)
const isHoveringProgress = ref(false)
const hoverPosition = ref(0)
const hoverTime = ref(0)
const controlsTimeout = ref(null)
const videoOrientation = ref('landscape')

// Danmaku state
const danmakuVisible = ref(true)
const showDanmakuInput = ref(false)
const danmakuText = ref('')
const danmakuColor = ref('#ffffff')
const danmakuColors = ['#ffffff', '#ff4757', '#ffa502', '#2ed573', '#1e90ff', '#a855f7', '#00d2d3', '#ff6b81']
const danmakuData = ref([])
const danmakuTracks = ref([])
const TRACK_COUNT = 10
const DANMAKU_DURATION = 8000 // ms to cross screen

const speedOptions = [0.5, 0.75, 1.0, 1.25, 1.5, 2.0]

const progressPercentage = computed(() => duration.value > 0 ? (currentTime.value / duration.value) * 100 : 0)
const bufferedPercentage = computed(() => duration.value > 0 ? (buffered.value / duration.value) * 100 : 0)

// Load danmaku from server when videoId changes
watch(() => props.videoId, async (id) => {
  if (id && props.mediaSource) {
    try {
      const res = await getDanmakuList(id, props.mediaSource)
      if (res.code === 0) danmakuData.value = res.data || []
    } catch (e) { /* ignore */ }
  }
}, { immediate: true })

// Send danmaku
async function sendDanmaku() {
  const text = danmakuText.value.trim()
  if (!text || !props.videoId) return

  const dm = {
    videoId: props.videoId,
    mediaSource: props.mediaSource,
    username: userStore.currentUser?.username || '匿名',
    content: text,
    color: danmakuColor.value,
    position: Math.round(currentTime.value * 100) / 100,
    fontSize: 18
  }

  try {
    const res = await sendDanmakuApi(dm)
    if (res.code === 0) {
      danmakuData.value.push(res.data)
      renderDanmaku(res.data)
    }
  } catch (e) { /* ignore */ }

  danmakuText.value = ''
  showDanmakuInput.value = false
}

// Render a single danmaku element (DOM-based)
function renderDanmaku(dm) {
  if (!danmakuLayer.value || !danmakuVisible.value) return

  const el = document.createElement('div')
  el.className = 'danmaku-item'
  el.style.color = dm.color || '#ffffff'
  el.style.fontSize = (dm.fontSize || 18) + 'px'
  el.textContent = dm.content

  // Assign track
  const track = findAvailableTrack()
  el.style.top = track * (100 / TRACK_COUNT) + '%'
  el.style.animationDuration = (DANMAKU_DURATION / 1000) + 's'

  danmakuLayer.value.appendChild(el)

  // Remove after animation
  setTimeout(() => {
    if (el.parentNode) el.parentNode.removeChild(el)
  }, DANMAKU_DURATION + 200)
}

function findAvailableTrack() {
  const tracks = danmakuTracks.value
  const now = Date.now()
  for (let i = 0; i < TRACK_COUNT; i++) {
    if (!tracks[i] || tracks[i] < now) {
      tracks[i] = now + DANMAKU_DURATION
      return i
    }
  }
  // All tracks busy, use random
  return Math.floor(Math.random() * TRACK_COUNT)
}

// Check danmaku at current time
let lastCheckedTime = 0
function checkDanmakuAtTime(time) {
  const threshold = 0.5
  if (Math.abs(time - lastCheckedTime) < threshold) return
  lastCheckedTime = time

  const toShow = danmakuData.value.filter(dm => {
    const pos = parseFloat(dm.position)
    return pos >= time - threshold && pos < time + 0.3
  })

  toShow.forEach(dm => {
    // Avoid duplicate rendering
    if (dm._renderedAt === Math.floor(time * 10)) return
    dm._renderedAt = Math.floor(time * 10)
    renderDanmaku(dm)
  })
}

// Core video methods
function togglePlay() {
  if (isPlaying.value) { videoElement.value.pause() }
  else { videoElement.value.play() }
}
function toggleMute() {
  isMuted.value = !isMuted.value
  videoElement.value.muted = isMuted.value
  if (!isMuted.value && volume.value === 0) { volume.value = 0.7; videoElement.value.volume = 0.7 }
}
function toggleFullscreen() {
  if (!isFullscreen.value) {
    const elem = videoElement.value.parentElement
    if (elem.requestFullscreen) elem.requestFullscreen()
    else if (elem.webkitRequestFullscreen) elem.webkitRequestFullscreen()
  } else {
    if (document.exitFullscreen) document.exitFullscreen()
    else if (document.webkitExitFullscreen) document.webkitExitFullscreen()
  }
}
function toggleSpeed() {
  const currentIndex = speedOptions.indexOf(playbackRate.value)
  const nextIndex = (currentIndex + 1) % speedOptions.length
  playbackRate.value = speedOptions[nextIndex]
  videoElement.value.playbackRate = playbackRate.value
}
function handleTimeUpdate() {
  currentTime.value = videoElement.value.currentTime
  if (videoElement.value.buffered.length > 0) buffered.value = videoElement.value.buffered.end(0)
  emit('timeupdate', currentTime.value)
  if (danmakuVisible.value && danmakuData.value.length > 0) {
    checkDanmakuAtTime(currentTime.value)
  }
}
function handleLoadedMetadata() {
  const nativeDuration = videoElement.value.duration
  duration.value = isFinite(nativeDuration) && nativeDuration > 0 ? nativeDuration : (props.duration || fallbackDuration.value || 0)
  videoElement.value.volume = volume.value
  videoElement.value.playbackRate = playbackRate.value
  checkOrientation()
  if (props.autoplay) videoElement.value.play()
  isLoading.value = false
}
function checkOrientation() {
  if (videoElement.value) {
    const video = videoElement.value
    if (video.videoWidth && video.videoHeight) {
      videoOrientation.value = (video.videoWidth / video.videoHeight) >= 1 ? 'landscape' : 'portrait'
    }
  }
}
function handlePlay() { isPlaying.value = true; emit('play') }
function handlePause() { isPlaying.value = false; emit('pause') }
function handleEnded() {
  isPlaying.value = false
  if (props.loop) { videoElement.value.currentTime = 0; videoElement.value.play() }
  emit('ended')
}
function handleVolumeChange(e) {
  volume.value = parseFloat(e.target.value)
  if (videoElement.value) {
    videoElement.value.volume = volume.value
    videoElement.value.muted = volume.value === 0
    isMuted.value = volume.value === 0
  }
}
function seek(e) {
  if (!duration.value) return
  const rect = e.currentTarget.getBoundingClientRect()
  const pos = (e.clientX - rect.left) / rect.width
  videoElement.value.currentTime = Math.min(Math.max(pos * duration.value, 0), duration.value)
}
function updateHoverPosition(e) {
  if (!duration.value) return
  const rect = e.currentTarget.getBoundingClientRect()
  const pos = Math.min(Math.max((e.clientX - rect.left) / rect.width, 0), 1)
  hoverPosition.value = pos * 100
  hoverTime.value = pos * duration.value
}
function formatTime(seconds) {
  const num = Number(seconds)
  if (!isFinite(num) || num < 0) return '00:00'
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const secs = Math.floor(seconds % 60)
  if (hours > 0) return `${hours}:${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
  return `${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
}
function formatDuration(seconds) {
  const num = Number(seconds)
  if (!isFinite(num) || num <= 0) return '00:00'
  const totalSecs = Math.floor(num)
  const dec = Math.round((num - totalSecs) * 100)
  const hours = Math.floor(totalSecs / 3600)
  const minutes = Math.floor((totalSecs % 3600) / 60)
  const secs = totalSecs % 60
  const time = hours > 0
    ? `${hours}:${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
    : `${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`
  return `${time}.${dec.toString().padStart(2, '0')}`
}
function handleFullscreenChange() {
  isFullscreen.value = !!(document.fullscreenElement || document.webkitFullscreenElement || document.msFullscreenElement)
  emit('fullscreenchange', isFullscreen.value)
}
function resetControlsTimeout() {
  if (controlsTimeout.value) clearTimeout(controlsTimeout.value)
  showControls.value = true
  controlsTimeout.value = setTimeout(() => {
    if (isPlaying.value && !isHoveringProgress.value && !showDanmakuInput.value) showControls.value = false
  }, 3000)
}
function handleMouseMove() { if (!props.controls) return; resetControlsTimeout() }
function handleMouseLeave() {
  if (!props.controls) return
  if (controlsTimeout.value) clearTimeout(controlsTimeout.value)
  showControls.value = false
}

onMounted(() => {
  document.addEventListener('fullscreenchange', handleFullscreenChange)
  document.addEventListener('webkitfullscreenchange', handleFullscreenChange)
  if (props.controls) {
    const wrapper = videoElement.value?.parentElement
    if (wrapper) {
      wrapper.addEventListener('mousemove', handleMouseMove)
      wrapper.addEventListener('mouseleave', handleMouseLeave)
    }
  }
  if (videoElement.value) {
    videoElement.value.muted = props.muted
    videoElement.value.loop = props.loop
    videoElement.value.playbackRate = props.playbackRate
  }
  danmakuTracks.value = new Array(TRACK_COUNT).fill(0)
})

onBeforeUnmount(() => {
  document.removeEventListener('fullscreenchange', handleFullscreenChange)
  document.removeEventListener('webkitfullscreenchange', handleFullscreenChange)
  if (controlsTimeout.value) clearTimeout(controlsTimeout.value)
  if (props.controls && videoElement.value?.parentElement) {
    const wrapper = videoElement.value.parentElement
    wrapper.removeEventListener('mousemove', handleMouseMove)
    wrapper.removeEventListener('mouseleave', handleMouseLeave)
  }
})

watch(() => props.src, (newSrc) => {
  if (videoElement.value) {
    isLoading.value = true
    videoElement.value.src = newSrc
    if (props.autoplay) nextTick(() => videoElement.value.play())
  }
})
watch(volume, (v) => { if (v > 0 && isMuted.value) isMuted.value = false })

const setVideo = (params) => {
  if (videoElement.value) {
    videoElement.value.src = params.src
    if (params.poster) videoElement.value.poster = params.poster
    if (params.duration) fallbackDuration.value = params.duration
  }
}

defineExpose({
  setVideo, play: () => videoElement.value?.play(), pause: () => videoElement.value?.pause(),
  seekTo: (time) => { if (videoElement.value) videoElement.value.currentTime = time },
  setVolume: (vol) => {
    if (videoElement.value) { videoElement.value.volume = vol; volume.value = vol; videoElement.value.muted = vol === 0; isMuted.value = vol === 0 }
  },
  toggleFullscreen, enterFullscreen: () => { if (!isFullscreen.value) toggleFullscreen() },
  exitFullscreen: () => { if (isFullscreen.value) toggleFullscreen() }
})
</script>

<style scoped>
.video-player-container {
  position: relative;
  width: 100%;
  height: 100%;
  background: #000;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 0px 100px rgba(240, 86, 176, 0.9);
}
.video-wrapper {
  position: relative;
  width: 100%;
  height: 100%;
  background-color: #000;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 0;
  transition: all 0.3s ease;
}
.video-wrapper:hover .big-play-button { opacity: 1; transform: translate(-50%, -50%) scale(1); }
.video-wrapper video { max-width: 100%; max-height: 100%; object-fit: contain; transition: all 0.3s ease; }
.video-wrapper.landscape video { width: 100%; height: auto; }
.video-wrapper.portrait video { width: auto; height: 100%; }
.video-wrapper.fullscreen { position: fixed; top: 0; left: 0; width: 100vw; height: 100vh; z-index: 9999; border-radius: 0; }
.controls { position: absolute; bottom: 0; left: 0; right: 0; background: linear-gradient(transparent, rgba(0,0,0,0.8)); padding: 15px 20px; transition: all 0.3s ease; opacity: 1; }
.progress-bar { height: 6px; background: rgba(37,231,95,0.4); position: relative; margin-bottom: 15px; cursor: pointer; border-radius: 3px; overflow: hidden; }
.progress-bar:hover { height: 8px; }
.progress { position: absolute; top: 0; left: 0; height: 100%; background: linear-gradient(90deg,#ff4757,#ff6b81); z-index: 2; border-radius: 3px; transition: width 0.1s linear; }
.buffered { position: absolute; top: 0; left: 0; height: 100%; background: rgba(255,255,255,0.3); z-index: 1; border-radius: 3px; }
.seek-hover { position: absolute; top: 0; height: 100%; width: 3px; background: white; z-index: 3; transform: translateX(-50%); pointer-events: none; }
.hover-time { position: absolute; bottom: 20px; transform: translateX(-50%); background: rgba(0,0,0,0.8); color: #fff; padding: 5px 10px; border-radius: 4px; font-size: 12px; white-space: nowrap; pointer-events: none; z-index: 4; }
.main-controls { display: flex; align-items: center; justify-content: space-between; gap: 15px; }
.main-controls button { background: none; border: none; color: white; cursor: pointer; padding: 8px; border-radius: 4px; transition: all 0.2s ease; display: flex; align-items: center; justify-content: center; }
.main-controls button:hover { background: rgba(255,255,255,0.1); transform: scale(1.1); }
.control-icon { width: 20px; height: 20px; fill: currentColor; }
.time-display { color: white; font-size: 14px; font-family: 'Courier New', monospace; user-select: none; flex-shrink: 0; }
.right-controls { display: flex; align-items: center; gap: 15px; }
.volume-container { display: flex; align-items: center; gap: 10px; }
.simple-volume-slider { width: 80px; height: 6px; background: rgba(255,255,255,0.2); border-radius: 2px; outline: none; cursor: pointer; }
.simple-volume-slider::-webkit-slider-thumb { -webkit-appearance: none; width: 12px; height: 12px; border-radius: 50%; background: white; cursor: pointer; border: 2px solid #ff4757; }
.simple-volume-slider::-moz-range-thumb { width: 12px; height: 12px; border-radius: 50%; background: white; cursor: pointer; border: 2px solid #ff4757; }
.speed-btn { display: flex; align-items: center; gap: 5px; font-size: 14px; color: #fff; }
.loading-spinner { position: absolute; top: 50%; left: 50%; transform: translate(-50%,-50%); z-index: 10; display: flex; flex-direction: column; align-items: center; gap: 15px; }
.spinner { width: 50px; height: 50px; border: 3px solid rgba(255,255,255,0.1); border-radius: 50%; border-top-color: #ff4757; animation: vp-spin 1s ease-in-out infinite; }
.loading-text { color: white; font-size: 14px; opacity: 0.8; }
.big-play-button { position: absolute; top: 50%; left: 50%; transform: translate(-50%,-50%); cursor: pointer; z-index: 5; opacity: 0; transition: all 0.3s ease; }
.play-circle { width: 80px; height: 80px; background: linear-gradient(135deg, rgba(255,255,255,0.15), rgba(255,255,255,0.05)); backdrop-filter: blur(10px); border: 2px solid rgba(255,255,255,0.3); border-radius: 50%; display: flex; align-items: center; justify-content: center; box-shadow: 0 10px 30px rgba(223,52,223,0.6); transition: all 0.3s ease; }
.big-play-button:hover .play-circle { background: linear-gradient(135deg, rgba(156,77,136,0.4), rgba(45,190,235,0.5)); border-color: rgba(255,255,255,0.5); transform: scale(1.1); box-shadow: 0 15px 40px rgba(0,0,0,0.4); }
.play-icon-svg { width: 30px; height: 30px; margin-left: 5px; fill: rgb(29,211,243); }

/* 弹幕层 */
.danmaku-layer {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 60px;
  pointer-events: none;
  overflow: hidden;
  z-index: 6;
}
/* 弹幕输入栏 */
.danmaku-input-bar {
  position: absolute;
  bottom: 80px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(0, 0, 0, 0.85);
  padding: 8px 14px;
  border-radius: 24px;
  z-index: 8;
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.15);
}
.danmaku-color-picker { display: flex; gap: 4px; }
.color-dot { width: 18px; height: 18px; border-radius: 50%; cursor: pointer; border: 2px solid transparent; transition: all 0.2s; }
.color-dot.active { border-color: #fff; transform: scale(1.2); }
.danmaku-input { background: rgba(255,255,255,0.12); border: 1px solid rgba(255,255,255,0.2); border-radius: 16px; color: #fff; padding: 6px 14px; font-size: 14px; width: 200px; outline: none; }
.danmaku-input::placeholder { color: rgba(255,255,255,0.4); }
.danmaku-send-btn { background: #ff4757; color: #fff; border: none; border-radius: 16px; padding: 6px 16px; font-size: 13px; cursor: pointer; transition: background 0.2s; }
.danmaku-send-btn:hover { background: #e84142; }
.danmaku-cancel-btn { background: none; border: none; color: rgba(255,255,255,0.6); font-size: 16px; cursor: pointer; padding: 2px 6px; }
.danmaku-cancel-btn:hover { color: #fff; }
</style>

<!-- 弹幕动画必须全局，因为弹幕元素是通过 createElement 动态创建的 DOM，不受 scoped 影响 -->
<style>
.danmaku-item {
  position: absolute;
  white-space: nowrap;
  font-weight: bold;
  font-size: 18px;
  text-shadow: 1px 1px 2px rgba(0,0,0,0.8), -1px -1px 2px rgba(0,0,0,0.6);
  animation: danmaku-scroll linear forwards;
  user-select: none;
  pointer-events: none;
  will-change: transform;
}
@keyframes danmaku-scroll {
  from { transform: translateX(100vw); }
  to { transform: translateX(-100%); }
}
@keyframes vp-spin { to { transform: rotate(360deg); } }
</style>
