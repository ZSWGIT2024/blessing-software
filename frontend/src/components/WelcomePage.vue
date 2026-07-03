<template>
  <transition name="welcome-fade">
    <div v-if="visible" class="welcome-overlay" :class="'template-' + config.templateType" @click.self="close">

      <!-- ========== 模板粒子装饰 ========== -->
      <!-- anime: 樱花花瓣 -->
      <div v-if="config.templateType === 'anime'" class="bg-particles">
        <span v-for="i in 15" :key="'a'+i" class="particle petal" :style="petalStyle(i)"></span>
      </div>
      <!-- fantasy: 浮星 -->
      <div v-if="config.templateType === 'fantasy'" class="bg-particles">
        <span v-for="i in 20" :key="'f'+i" class="particle star" :style="starStyle(i)"></span>
      </div>
      <!-- minimal: 轻圆点 -->
      <div v-if="config.templateType === 'minimal'" class="bg-particles">
        <span v-for="i in 10" :key="'m'+i" class="particle dot" :style="dotStyle(i)"></span>
      </div>

      <div class="welcome-card" :class="{ 'content-mode': mode === 'content' }">
        <!-- ========== 媒体背景层 ========== -->
        <div class="media-layer">
          <video v-if="config.mediaType === 'video' && config.mediaUrl"
            ref="videoRef" :src="config.mediaUrl" autoplay loop muted playsinline
            class="media-bg"></video>
          <img v-else-if="config.mediaUrl" :src="config.mediaUrl" class="media-bg" />
          <div v-else class="default-bg"></div>
          <div class="media-gradient"></div>

          <!-- 声音开关按钮（仅视频模式 + 完整模式显示） -->
          <button v-if="mode === 'full' && config.mediaType === 'video' && config.mediaUrl"
            class="sound-toggle" @click.stop="toggleSound" :title="soundOn ? '静音' : '开启声音'">
            <svg v-if="soundOn" viewBox="0 0 24 24" width="20" height="20">
              <path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3A4.5 4.5 0 0014 8.5v7a4.47 4.47 0 002.5-3.5zM14 3.23v2.06a7 7 0 010 13.42v2.06a9 9 0 000-17.54z"
                fill="currentColor"/>
            </svg>
            <svg v-else viewBox="0 0 24 24" width="20" height="20">
              <path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3A4.5 4.5 0 0014 8.5v7a4.47 4.47 0 002.5-3.5zM14 3.23v2.06a7 7 0 010 13.42v2.06a9 9 0 000-17.54z"
                fill="currentColor"/>
              <line x1="23" y1="1" x2="1" y2="23" stroke="currentColor" stroke-width="2"/>
            </svg>
          </button>
        </div>

        <!-- ========== 内容层 ========== -->
        <div class="content-layer">
          <button class="welcome-close" @click="close" title="关闭">
            <svg viewBox="0 0 24 24" width="22" height="22">
              <circle cx="12" cy="12" r="11" fill="none" stroke="currentColor" stroke-width="2" />
              <path d="M7.5 7.5l9 9M16.5 7.5l-9 9" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
            </svg>
          </button>

          <!-- 模板顶部丝带（完整模式） -->
          <div v-if="mode === 'full'" class="ribbon"></div>

          <!-- ========== 欢迎文字 ========== -->
          <div class="welcome-text">
            <h1 class="welcome-title">{{ config.welcomeTitle || '欢迎来到恵天下' }}</h1>
            <p class="welcome-subtitle">{{ config.welcomeSubtitle }}</p>
            <div class="title-divider">
              <span class="divider-dot"></span><span class="divider-line"></span>
              <span class="divider-diamond">◆</span>
              <span class="divider-line"></span><span class="divider-dot"></span>
            </div>
          </div>

          <!-- ========== 活动倒计时 ========== -->
          <div v-if="config.eventEnabled === 1 && config.eventTargetTime" class="countdown-section">
            <h3 class="countdown-title">{{ config.eventTitle || '活动倒计时' }}</h3>
            <div class="countdown-timer" v-if="countdown.days >= 0">
              <div class="count-item">
                <span class="count-num">{{ padZero(countdown.days) }}</span>
                <span class="count-label">天</span>
              </div>
              <span class="count-sep">:</span>
              <div class="count-item">
                <span class="count-num">{{ padZero(countdown.hours) }}</span>
                <span class="count-label">时</span>
              </div>
              <span class="count-sep">:</span>
              <div class="count-item">
                <span class="count-num">{{ padZero(countdown.minutes) }}</span>
                <span class="count-label">分</span>
              </div>
              <span class="count-sep">:</span>
              <div class="count-item">
                <span class="count-num">{{ padZero(countdown.seconds) }}</span>
                <span class="count-label">秒</span>
              </div>
            </div>
            <div v-else class="countdown-ended">活动已开始！</div>
            <p v-if="config.eventDescription" class="countdown-desc">{{ config.eventDescription }}</p>
          </div>

          <!-- ========== 最近更新 ========== -->
          <div class="updates-section" v-if="config.updateContent">
            <h3 class="updates-title">
              <i class="iconfont icon-xinxi"></i> 最近更新
            </h3>
            <div class="updates-body" v-html="config.updateContent"></div>
          </div>
        </div>

        <!-- ========== 底部操作栏（完整模式） ========== -->
        <div v-if="mode === 'full'" class="welcome-footer">
          <label class="dismiss-label">
            <input type="checkbox" v-model="dismissToday" class="dismiss-check" />
            <span>今天不再展示</span>
          </label>
          <button class="enter-btn" @click="close">
            <span>进入网站</span>
            <svg viewBox="0 0 24 24" width="18" height="18">
              <path d="M5 12h14M13 5l7 7-7 7" stroke="currentColor" stroke-width="2"
                stroke-linecap="round" stroke-linejoin="round" fill="none"/>
            </svg>
          </button>
        </div>

        <div v-if="mode === 'full'" class="corner-tl"></div><div v-if="mode === 'full'" class="corner-tr"></div>
        <div v-if="mode === 'full'" class="corner-bl"></div><div v-if="mode === 'full'" class="corner-br"></div>
      </div>
    </div>
  </transition>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { getActiveWelcomePageService, dismissWelcomePageTodayService, checkWelcomePageDismissTodayService } from '@/api/welcomePage'
import { useUserInfoStore } from '@/stores/userInfo'

const visible = ref(false)
const dismissToday = ref(false)
const soundOn = ref(false)
const videoRef = ref(null)
const mode = ref('full') // 'full' | 'content'
let countdownTimer = null
let hasShownThisSession = false

const userStore = useUserInfoStore()

const config = reactive({
  mediaType: 'image',
  mediaUrl: '',
  welcomeTitle: '欢迎来到恵天下',
  welcomeSubtitle: '',
  updateContent: '',
  templateType: 'anime',
  eventEnabled: 0,
  eventTitle: '',
  eventTargetTime: null,
  eventDescription: ''
})

const countdown = reactive({ days: 0, hours: 0, minutes: 0, seconds: 0 })

// ========== 今日不展示管理（localStorage 缓存 + 后端持久化） ==========
const getDismissKey = () => {
  const d = new Date()
  return `welcome_dismissed_${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`
}

/** localStorage 快速检查（仅前端缓存，非持久化） */
const isDismissedLocal = () => localStorage.getItem(getDismissKey()) === '1'

/** 完整判断：localStorage 缓存 + 后端持久化检查 */
const isDismissedToday = async () => {
  // 先查 localStorage 缓存
  if (isDismissedLocal()) return true
  // 未登录用户只走 localStorage
  if (!userStore.isAuthenticated) return false
  // 已登录用户查后端
  try {
    const res = await checkWelcomePageDismissTodayService()
    if (res.code === 0 && res.data === true) {
      // 同步到 localStorage 避免每次检查
      localStorage.setItem(getDismissKey(), '1')
      return true
    }
  } catch (e) {
    console.error('检查欢迎页 dismiss 状态失败:', e)
  }
  return false
}

// ========== 加载配置 ==========
const loadConfig = async () => {
  try {
    const res = await getActiveWelcomePageService()
    if (res.code === 0 && res.data) {
      Object.assign(config, {
        mediaType: res.data.mediaType || 'image',
        mediaUrl: res.data.mediaUrl || '',
        welcomeTitle: res.data.welcomeTitle || '欢迎来到恵天下',
        welcomeSubtitle: res.data.welcomeSubtitle || '',
        updateContent: res.data.updateContent || '',
        templateType: res.data.templateType || 'anime',
        eventEnabled: res.data.eventEnabled || 0,
        eventTitle: res.data.eventTitle || '',
        eventTargetTime: res.data.eventTargetTime || null,
        eventDescription: res.data.eventDescription || ''
      })
    }
  } catch (e) {
    console.error('加载欢迎页配置失败:', e)
  }
}

// ========== 倒计时 ==========
const updateCountdown = () => {
  if (!config.eventTargetTime) return
  // replace(' ', 'T') 兼容 Safari 对 "2024-01-15 12:00:00" 格式的解析
  const diff = new Date(config.eventTargetTime.replace(' ', 'T')).getTime() - Date.now()
  if (diff <= 0) {
    countdown.days = -1
    clearInterval(countdownTimer)
    return
  }
  countdown.days = Math.floor(diff / 86400000)
  countdown.hours = Math.floor((diff % 86400000) / 3600000)
  countdown.minutes = Math.floor((diff % 3600000) / 60000)
  countdown.seconds = Math.floor((diff % 60000) / 1000)
}

const padZero = (n) => String(n).padStart(2, '0')

const startCountdown = () => {
  updateCountdown()
  countdownTimer = setInterval(updateCountdown, 1000)
}

const stopCountdown = () => {
  if (countdownTimer) { clearInterval(countdownTimer); countdownTimer = null }
}

// ========== 声音切换 ==========
const toggleSound = () => {
  if (!videoRef.value) return
  if (soundOn.value) {
    videoRef.value.muted = true
    soundOn.value = false
  } else {
    videoRef.value.muted = false
    videoRef.value.play().then(() => { soundOn.value = true }).catch(() => {})
  }
}

// ========== 显示/关闭 ==========
const show = async () => {
  if (hasShownThisSession) return
  if (await isDismissedToday()) {
    hasShownThisSession = true
    return
  }
  await loadConfig()
  hasShownThisSession = true
  visible.value = true
  await nextTick()
  startCountdown()
  // 视频静音自动播放
  if (videoRef.value && config.mediaType === 'video') {
    soundOn.value = false
    videoRef.value.muted = true
    videoRef.value.play().catch(() => {})
  }
}

const close = () => {
  if (mode.value === 'full' && dismissToday.value) {
    // 持久化到后端（登录用户）
    if (userStore.isAuthenticated) {
      dismissWelcomePageTodayService().catch(e => console.error('记录 dismiss 失败:', e))
    }
    localStorage.setItem(getDismissKey(), '1')
  }
  visible.value = false
  stopCountdown()
  soundOn.value = false
  mode.value = 'full'
}

/** 完整欢迎页（主页自动弹出，受今天不再展示限制） */
const onExternalShow = () => show()

/** 仅展示内容（最近更新按钮触发，不受限制） */
const showContent = async () => {
  mode.value = 'content'
  await loadConfig()
  visible.value = true
  await nextTick()
  startCountdown()
  if (videoRef.value && config.mediaType === 'video') {
    soundOn.value = false
    videoRef.value.muted = true
    videoRef.value.play().catch(() => {})
  }
}

const onExternalShowContent = () => showContent()

// ========== 粒子样式 ==========
const petalStyle = (i) => ({
  left: `${Math.random()*100}%`,
  animationDelay: `${Math.random()*6}s`,
  animationDuration: `${6+Math.random()*9}s`,
  width: `${5+Math.random()*8}px`,
  height: `${5+Math.random()*8}px`,
  background: `radial-gradient(circle, ${['#ffb3cc','#ffd1dc','#ffe0ec','#ff9ec4'][i%4]}, transparent)`
})
const starStyle = (i) => ({
  left: `${Math.random()*100}%`,
  animationDelay: `${Math.random()*5}s`,
  animationDuration: `${4+Math.random()*8}s`,
  width: `${3+Math.random()*5}px`,
  height: `${3+Math.random()*5}px`,
  background: `#${['c4b5fd','a78bfa','e0e7ff','c7d2fe','ddd6fe'][i%5]}`,
  clipPath: 'polygon(50% 0%, 61% 35%, 98% 35%, 68% 57%, 79% 91%, 50% 70%, 21% 91%, 32% 57%, 2% 35%, 39% 35%)'
})
const dotStyle = (i) => ({
  left: `${Math.random()*100}%`,
  animationDelay: `${Math.random()*8}s`,
  animationDuration: `${10+Math.random()*14}s`,
  width: `${2+Math.random()*4}px`, height: `${2+Math.random()*4}px`,
  background: `rgba(214,51,132,${0.15+Math.random()*0.25})`
})

onMounted(() => {
  window.addEventListener('show-welcome', onExternalShow)
  window.addEventListener('show-welcome-content', onExternalShowContent)
})
onBeforeUnmount(() => {
  window.removeEventListener('show-welcome', onExternalShow)
  window.removeEventListener('show-welcome-content', onExternalShowContent)
  stopCountdown()
})

defineExpose({ show, showContent })
</script>

<style scoped>
/* ========== 遮罩 ========== */
.welcome-overlay {
  position: fixed; inset: 0; z-index: 2000;
  display: flex; align-items: center; justify-content: center;
}

/* ========== 粒子 ========== */
.bg-particles { position: fixed; inset: 0; pointer-events: none; z-index: 0; }
.particle { position: absolute; top: -10px; }
.particle.petal { animation: petalFall linear infinite; }
.particle.star { animation: starFloat linear infinite; }
.particle.dot { animation: dotRise linear infinite; }

@keyframes petalFall {
  0% { transform: translateY(-20px) rotate(0deg) scale(1); opacity: 0; }
  10% { opacity: 1; }
  80% { opacity: 0.7; }
  100% { transform: translateY(100vh) rotate(540deg) scale(0.4) translateX(40px); opacity: 0; }
}
@keyframes starFloat {
  0% { transform: translateY(-10px) scale(0); opacity: 0; }
  15% { transform: scale(1); opacity: 1; }
  85% { opacity: 0.6; }
  100% { transform: translateY(100vh) scale(0.2); opacity: 0; }
}
@keyframes dotRise {
  0% { transform: translateY(-10px); opacity: 0; }
  20% { opacity: 1; }
  80% { opacity: 0.4; }
  100% { transform: translateY(100vh); opacity: 0; }
}

/* ========== 卡片 ========== */
.welcome-card {
  position: relative;
  width: min(1460px, 96vw); height: min(1024px, 90vh);
  border-radius: 24px; overflow: hidden;
  display: flex; flex-direction: column;
  box-shadow: 0 20px 60px rgba(0,0,0,0.4), 0 0 0 1px rgba(255,255,255,0.08);
  z-index: 1;
}

/* ========== 媒体层 ========== */
.media-layer { position: absolute; inset: 0; z-index: 0; }
.media-bg { width: 100%; height: 100%; object-fit: cover; }
.media-gradient { position: absolute; inset: 0; }

.sound-toggle {
  position: absolute; bottom: 14px; right: 14px; z-index: 5;
  width: 38px; height: 38px; border-radius: 50%;
  border: 1px solid rgba(255,255,255,0.25);
  background: rgba(0,0,0,0.35); backdrop-filter: blur(6px);
  color: rgba(255,255,255,0.85); cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: all 0.3s ease;
}
.sound-toggle:hover { background: rgba(0,0,0,0.55); color: #fff; transform: scale(1.08); }

/* ========== 内容层 ========== */
.content-layer {
  position: relative; z-index: 1; flex: 1;
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding: 30px 36px 8px; overflow-y: auto;
}

.welcome-close {
  position: absolute; top: 14px; right: 14px;
  width: 36px; height: 36px; border-radius: 50%; border: none;
  background: rgba(255,255,255,0.1); backdrop-filter: blur(6px);
  color: rgba(255,255,255,0.7); cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: all 0.3s ease; z-index: 10;
}
.welcome-close:hover { background: rgba(255,255,255,0.25); color: #fff; transform: rotate(90deg); }

.ribbon {
  position: absolute; top: -4px; left: 50%; transform: translateX(-50%);
  width: 80px; height: 5px; border-radius: 0 0 8px 8px;
  z-index: 10;
}

.welcome-text { text-align: center; margin-bottom: 12px; }
.welcome-title {
  font-size: clamp(1.5rem, 3.5vw, 2.1rem); margin: 0;
  font-weight: 800; letter-spacing: 4px;
}
.welcome-subtitle { margin: 6px 0 0; font-size: 0.92rem; letter-spacing: 2px; }

.title-divider { display: flex; align-items: center; justify-content: center; gap: 5px; margin-top: 10px; }
.divider-line { width: 35px; height: 1px; }
.divider-dot { width: 4px; height: 4px; border-radius: 50%; }
.divider-diamond { font-size: 0.45rem; }

/* ========== 倒计时 ========== */
.countdown-section {
  background: rgba(255,255,255,0.07); backdrop-filter: blur(8px);
  border: 1px solid rgba(255,255,255,0.1); border-radius: 14px;
  padding: 10px 20px; margin-bottom: 10px; max-width: 520px; width: 100%;
  text-align: center;
}
.countdown-title { font-size: 0.85rem; margin: 0 0 8px; opacity: 0.85; }
.countdown-timer { display: flex; align-items: center; justify-content: center; gap: 6px; }
.count-item { display: flex; flex-direction: column; align-items: center; min-width: 40px; }
.count-num {
  font-size: 1.6rem; font-weight: 800; line-height: 1.2;
  font-variant-numeric: tabular-nums; font-family: 'Courier New', monospace;
}
.count-label { font-size: 0.65rem; opacity: 0.6; margin-top: 2px; }
.count-sep { font-size: 1.2rem; opacity: 0.5; padding-bottom: 12px; }
.countdown-ended { font-size: 1.1rem; font-weight: 700; }
.countdown-desc { font-size: 0.78rem; opacity: 0.7; margin: 8px 0 0; }

/* ========== 最近更新 ========== */
.updates-section {
  background: rgba(255,255,255,0.06); backdrop-filter: blur(8px);
  border: 1px solid rgba(255,255,255,0.08); border-radius: 14px;
  padding: 10px 16px; max-width: 560px; width: 100%;
  max-height: 120px; overflow-y: auto;
}
.updates-title { font-size: 0.85rem; margin: 0 0 6px; display: flex; align-items: center; gap: 5px; opacity: 0.9; }
.updates-body { font-size: 0.78rem; line-height: 1.55; opacity: 0.75; }
.updates-body :deep(p) { margin: 3px 0; }
.updates-body :deep(li) { margin: 2px 0 2px 14px; }
.updates-body :deep(strong) { opacity: 1; }

.updates-section::-webkit-scrollbar { width: 3px; }
.updates-section::-webkit-scrollbar-thumb { background: rgba(255,255,255,0.15); border-radius: 2px; }

/* ========== 内容模式（仅展示文字+倒计时+更新） ========== */
.content-mode .content-layer {
  padding-bottom: 30px;
  justify-content: flex-start;
  padding-top: 50px;
}
.content-mode .updates-section {
  max-height: 260px;
}
.content-mode .welcome-close {
  top: 18px; right: 18px;
}
.content-mode .welcome-text {
  margin-bottom: 18px;
}

/* ========== 底部 ========== */
.welcome-footer {
  position: relative; z-index: 1;
  display: flex; align-items: center; justify-content: space-between;
  padding: 10px 24px; border-top: 1px solid rgba(255,255,255,0.05);
}
.dismiss-label { display: flex; align-items: center; gap: 7px; font-size: 0.78rem; cursor: pointer; user-select: none; }
.dismiss-check { accent-color: #d63384; cursor: pointer; }

.enter-btn {
  display: flex; align-items: center; gap: 7px;
  padding: 8px 20px; border: none; border-radius: 25px;
  font-size: 0.88rem; font-weight: 600; cursor: pointer;
  letter-spacing: 1px; transition: all 0.3s ease;
}
.enter-btn:hover { transform: translateY(-1px); }
.enter-btn:active { transform: scale(0.96); }

/* ========== 边角 ========== */
.corner-tl, .corner-tr, .corner-bl, .corner-br {
  position: absolute; width: 24px; height: 24px; z-index: 2; pointer-events: none;
  border-radius: 6px 0 0 0;
}
.corner-tl { top: 8px; left: 8px; border-top: 2px solid rgba(255,255,255,0.12); border-left: 2px solid rgba(255,255,255,0.12); }
.corner-tr { top: 8px; right: 8px; border-top: 2px solid rgba(255,255,255,0.12); border-right: 2px solid rgba(255,255,255,0.12); }
.corner-bl { bottom: 8px; left: 8px; border-bottom: 2px solid rgba(255,255,255,0.12); border-left: 2px solid rgba(255,255,255,0.12); }
.corner-br { bottom: 8px; right: 8px; border-bottom: 2px solid rgba(255,255,255,0.12); border-right: 2px solid rgba(255,255,255,0.12); }

/* ========== 动画 ========== */
.welcome-fade-enter-active { transition: all 0.45s cubic-bezier(0.16,1,0.3,1); }
.welcome-fade-leave-active { transition: all 0.3s cubic-bezier(0.4,0,0.2,1); }
.welcome-fade-enter-from { opacity: 0; }
.welcome-fade-enter-from .welcome-card { transform: scale(0.9); opacity: 0; }
.welcome-fade-leave-to { opacity: 0; }
.welcome-fade-leave-to .welcome-card { transform: scale(0.95); opacity: 0; }

/* ================================================================ */
/*  模板1: anime（二次元・樱花粉）                                   */
/* ================================================================ */
.template-anime { background: rgba(0,0,0,0.55); backdrop-filter: blur(6px); }
.template-anime .default-bg {
  background: linear-gradient(135deg, #1a1a2e, #16213e, #0f3460, #533483, #e94560);
  background-size: 400% 400%; animation: animeShift 15s ease infinite;
}
@keyframes animeShift {
  0%,100%{background-position:0% 50%}25%{background-position:100% 0%}50%{background-position:100% 100%}75%{background-position:0% 100%}
}
.template-anime .media-gradient {
  background: linear-gradient(135deg, rgba(26,26,46,0.7), rgba(15,52,96,0.5) 40%, rgba(83,52,131,0.4) 70%, rgba(233,69,96,0.3));
}
.template-anime .ribbon { background: linear-gradient(90deg, #ff6b9d, #c44dff, #ff6b9d); background-size: 200% 100%; animation: ribbonShine 3s ease infinite; }
@keyframes ribbonShine { 0%,100%{background-position:0% 50%}50%{background-position:100% 50%} }
.template-anime .welcome-title {
  color: #fff; text-shadow: 0 0 20px rgba(255,107,157,0.5), 0 2px 4px rgba(0,0,0,0.3);
}
.template-anime .welcome-subtitle { color: rgba(255,255,255,0.8); }
.template-anime .divider-line { background: linear-gradient(90deg, transparent, rgba(255,255,255,0.4), transparent); }
.template-anime .divider-dot { background: rgba(255,255,255,0.5); }
.template-anime .divider-diamond { color: rgba(255,107,157,0.8); }
.template-anime .countdown-section, .template-anime .updates-section { color: rgba(255,255,255,0.85); }
.template-anime .count-num { color: #fff; }
.template-anime .welcome-footer { background: rgba(0,0,0,0.25); }
.template-anime .dismiss-label { color: rgba(255,255,255,0.6); }
.template-anime .dismiss-label:hover { color: rgba(255,255,255,0.85); }
.template-anime .enter-btn { background: linear-gradient(135deg, #ff6b9d, #c44dff); color: #fff; box-shadow: 0 4px 18px rgba(255,107,157,0.3); }
.template-anime .enter-btn:hover { box-shadow: 0 6px 25px rgba(255,107,157,0.5); }

/* ================================================================ */
/*  模板2: fantasy（幻想・星空紫蓝）                                 */
/* ================================================================ */
.template-fantasy { background: rgba(10,8,30,0.65); backdrop-filter: blur(8px); }
.template-fantasy .default-bg {
  background: linear-gradient(160deg, #0c0b1d 0%, #1a1040 30%, #162447 60%, #1f4287 100%);
  background-size: 300% 300%; animation: fantasyShift 20s ease infinite;
}
@keyframes fantasyShift {
  0%,100%{background-position:0% 0%}33%{background-position:100% 50%}66%{background-position:0% 100%}
}
.template-fantasy .media-gradient {
  background: linear-gradient(160deg, rgba(12,11,29,0.7) 0%, rgba(26,16,64,0.5) 40%, rgba(31,66,135,0.3) 100%);
}
.template-fantasy .ribbon { background: linear-gradient(90deg, #6366f1, #8b5cf6, #a78bfa, #8b5cf6, #6366f1); background-size: 200% 100%; animation: ribbonShine 4s ease infinite; }
.template-fantasy .welcome-title {
  color: #e0e7ff; text-shadow: 0 0 30px rgba(99,102,241,0.5), 0 0 60px rgba(139,92,246,0.2), 0 2px 4px rgba(0,0,0,0.3);
}
.template-fantasy .welcome-subtitle { color: rgba(199,210,254,0.8); }
.template-fantasy .divider-line { background: linear-gradient(90deg, transparent, rgba(167,139,250,0.4), transparent); }
.template-fantasy .divider-dot { background: rgba(167,139,250,0.6); }
.template-fantasy .divider-diamond { color: rgba(139,92,246,0.7); }
.template-fantasy .countdown-section, .template-fantasy .updates-section { color: rgba(224,231,255,0.85); }
.template-fantasy .count-num { color: #c4b5fd; text-shadow: 0 0 12px rgba(139,92,246,0.4); }
.template-fantasy .welcome-footer { background: rgba(10,8,30,0.35); }
.template-fantasy .dismiss-label { color: rgba(199,210,254,0.55); }
.template-fantasy .dismiss-label:hover { color: rgba(224,231,255,0.8); }
.template-fantasy .enter-btn { background: linear-gradient(135deg, #6366f1, #8b5cf6); color: #fff; box-shadow: 0 4px 18px rgba(99,102,241,0.35); }
.template-fantasy .enter-btn:hover { box-shadow: 0 6px 25px rgba(139,92,246,0.5); }

/* ================================================================ */
/*  模板3: minimal（简约・轻白粉）                                    */
/* ================================================================ */
.template-minimal {
  background: rgba(255,240,245,0.7); backdrop-filter: blur(12px);
}
.template-minimal .default-bg {
  background: linear-gradient(160deg, #fef5f9 0%, #fce4ec 35%, #fdf2f8 65%, #fce4ec 100%);
}
.template-minimal .media-gradient {
  background: linear-gradient(160deg, rgba(254,245,249,0.6) 0%, rgba(252,228,236,0.35) 50%, rgba(253,242,248,0.5) 100%);
}
.template-minimal .welcome-card {
  box-shadow: 0 10px 40px rgba(214,51,132,0.1), 0 0 0 1px rgba(214,51,132,0.08);
}
.template-minimal .ribbon { background: linear-gradient(90deg, #f9a8d4, #d63384, #f9a8d4); background-size: 200% 100%; animation: ribbonShine 4s ease infinite; }
.template-minimal .welcome-close { color: rgba(100,100,100,0.6); }
.template-minimal .welcome-close:hover { background: rgba(214,51,132,0.1); color: #d63384; }
.template-minimal .welcome-title {
  color: #333; text-shadow: 0 2px 8px rgba(214,51,132,0.08);
}
.template-minimal .welcome-subtitle { color: #999; }
.template-minimal .divider-line { background: linear-gradient(90deg, transparent, rgba(214,51,132,0.2), transparent); }
.template-minimal .divider-dot { background: rgba(214,51,132,0.3); }
.template-minimal .divider-diamond { color: rgba(214,51,132,0.5); }
.template-minimal .countdown-section {
  background: rgba(214,51,132,0.04); border: 1px solid rgba(214,51,132,0.1); color: #555;
}
.template-minimal .updates-section {
  background: rgba(255,255,255,0.5); border: 1px solid rgba(214,51,132,0.08); color: #555;
}
.template-minimal .count-num { color: #d63384; }
.template-minimal .updates-body { color: #777; }
.template-minimal .updates-body :deep(strong) { color: #d63384; }
.template-minimal .updates-title { color: #d63384; }
.template-minimal .countdown-title { color: #d63384; }
.template-minimal .welcome-footer {
  background: rgba(255,255,255,0.5); border-top: 1px solid rgba(214,51,132,0.06);
}
.template-minimal .dismiss-label { color: #999; }
.template-minimal .dismiss-label:hover { color: #666; }
.template-minimal .enter-btn {
  background: linear-gradient(135deg, #d63384, #e91e63); color: #fff; box-shadow: 0 4px 15px rgba(214,51,132,0.2);
}
.template-minimal .enter-btn:hover { box-shadow: 0 6px 22px rgba(214,51,132,0.35); }
.template-minimal .corner-tl, .template-minimal .corner-tr, .template-minimal .corner-bl, .template-minimal .corner-br {
  border-color: rgba(214,51,132,0.1);
}
.template-minimal .sound-toggle { color: rgba(100,100,100,0.7); background: rgba(255,255,255,0.6); }

/* ========== 响应式：平板 (768-1024px) ========== */
@media (max-width: 1024px) {
  .welcome-card { width: min(760px, 94vw); height: min(560px, 82vh); border-radius: 20px; }
  .content-layer { padding: 24px 28px 8px; }
  .welcome-title { font-size: clamp(1.3rem, 3vw, 1.7rem); letter-spacing: 3px; }
  .welcome-subtitle { font-size: 0.85rem; }
  .countdown-section { max-width: 440px; padding: 8px 16px; }
  .count-num { font-size: 1.4rem; }
  .updates-section { max-width: 480px; max-height: 100px; }
  .content-mode .updates-section { max-height: 200px; }
  .welcome-footer { padding: 8px 18px; }
  .enter-btn { padding: 7px 16px; font-size: 0.82rem; }
}

/* ========== 响应式：手机 (<768px) ========== */
@media (max-width: 768px) {
  .welcome-card { width: 96vw; height: min(600px, 82vh); border-radius: 18px; }
  .content-layer { padding: 24px 20px 8px; }
  .welcome-title { font-size: 1.4rem; }
  .welcome-footer { padding: 10px 18px; }
  .enter-btn { padding: 8px 16px; font-size: 0.85rem; }
  .count-num { font-size: 1.4rem; }
}
</style>
