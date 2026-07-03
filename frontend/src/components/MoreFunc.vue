<template>
  <div class="more-func-container" :class="{ expanded: isExpanded }">

    <!-- 展开的横幅 -->
    <transition name="banner-slide">
      <div v-show="isExpanded" class="func-banner">
        <div class="banner-inner">
          <div class="func-buttons">
            <button class="func-btn" @click="openPanel('about')">
              <span class="func-btn-icon">
                <i class="iconfont icon-yonghu"></i>
              </span>
              <span class="func-btn-text">关于我</span>
            </button>
            <button class="func-btn" @click="openWelcome">
              <span class="func-btn-icon">
                <i class="iconfont icon-xinxi"></i>
              </span>
              <span class="func-btn-text">最近更新</span>
            </button>
            <!-- 未来可在此扩展更多功能按钮 -->
          </div>
        </div>
        <!-- 横幅与齿轮的连接弧线 -->
        <div class="banner-connector"></div>
      </div>
    </transition>

    <!-- 齿轮按钮 -->
    <button class="gear-btn" @click="toggleExpand" :title="isExpanded ? '收起' : '更多功能'">
      <div class="gear-icon-wrap">
        <svg class="gear-svg" viewBox="0 0 48 48" width="48" height="48">
          <!-- 齿轮外圈齿 -->
          <g class="gear-spin">
            <path d="M24 4l2.5 7.5 7.5 2.5-4.5 6.5 4.5 6.5-7.5 2.5L24 44l-2.5-7.5-7.5-2.5 4.5-6.5-4.5-6.5 7.5-2.5z"
              fill="none" stroke="currentColor" stroke-width="2.5" stroke-linejoin="round" />
            <circle cx="24" cy="24" r="8" fill="none" stroke="currentColor" stroke-width="2.5" />
          </g>
        </svg>
      </div>
      <span class="gear-label">更多功能</span>
    </button>

    <!-- AboutMe 全屏浮层 -->
    <transition name="overlay-fade">
      <div v-if="activePanel === 'about'" class="panel-overlay">
        <button class="panel-close-btn" @click="closePanel" title="关闭">
          <svg viewBox="0 0 24 24" width="28" height="28">
            <circle cx="12" cy="12" r="11" fill="none" stroke="currentColor" stroke-width="2" />
            <path d="M7.5 7.5l9 9M16.5 7.5l-9 9" stroke="currentColor" stroke-width="2" stroke-linecap="round" />
          </svg>
        </button>
        <AboutMe />
      </div>
    </transition>

  </div>
</template>

<script setup>
import { ref } from 'vue'
import AboutMe from '@/components/AboutMe.vue'

const isExpanded = ref(false)
const activePanel = ref(null)

const toggleExpand = () => {
  isExpanded.value = !isExpanded.value
  if (!isExpanded.value) {
    activePanel.value = null
  }
}

const openPanel = (name) => {
  activePanel.value = name
  isExpanded.value = false
}

const openWelcome = () => {
  isExpanded.value = false
  window.dispatchEvent(new CustomEvent('show-welcome-content'))
}

const closePanel = () => {
  activePanel.value = null
}
</script>

<style scoped>
/* ========== 容器 ========== */
.more-func-container {
  position: fixed;
  bottom: 30px;
  right: 30px;
  z-index: 999;
  display: flex;
  align-items: center;
  flex-direction: row-reverse;
}

/* ========== 齿轮按钮 ========== */
.gear-btn {
  width: 60px;
  height: 60px;
  border: none;
  border-radius: 50%;
  background: linear-gradient(145deg, #2c2c2c, #1a1a1a);
  color: #fff;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  box-shadow:
    0 6px 20px rgba(0, 0, 0, 0.3),
    inset 0 1px 0 rgba(255, 255, 255, 0.1);
  transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1);
  position: relative;
  z-index: 2;
  flex-shrink: 0;
  overflow: visible;
}

.gear-btn:hover {
  transform: scale(1.05);
  box-shadow:
    0 8px 28px rgba(0, 0, 0, 0.4),
    inset 0 1px 0 rgba(255, 255, 255, 0.15),
    0 0 30px rgba(214, 51, 132, 0.3);
}

.gear-btn:active {
  transform: scale(0.95);
}

.gear-icon-wrap {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.gear-svg {
  width: 28px;
  height: 28px;
}

/* 齿轮旋转动画 */
.gear-spin {
  transform-origin: 24px 24px;
  animation: gearRotate 8s linear infinite;
}

.expanded .gear-spin {
  animation: gearRotateFast 1.5s linear infinite;
}

@keyframes gearRotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

@keyframes gearRotateFast {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.gear-label {
  font-size: 0.55rem;
  color: rgba(255, 255, 255, 0.8);
  line-height: 1;
  white-space: nowrap;
  letter-spacing: 1px;
}

/* ========== 展开横幅 ========== */
.func-banner {
  display: flex;
  align-items: center;
  margin-right: 16px;
  flex-shrink: 0;
}

.banner-inner {
  background: rgba(20, 20, 25, 0.92);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 40px;
  padding: 8px 10px;
  box-shadow:
    0 8px 32px rgba(0, 0, 0, 0.35),
    inset 0 1px 0 rgba(255, 255, 255, 0.08);
  position: relative;
}

.banner-inner::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: 40px;
  padding: 1px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.2) 0%, rgba(255, 255, 255, 0.05) 50%, rgba(255, 255, 255, 0.1) 100%);
  -webkit-mask: linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0);
  mask: linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0);
  -webkit-mask-composite: xor;
  mask-composite: exclude;
  pointer-events: none;
}

.func-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
}

.func-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 18px;
  border: none;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 30px;
  color: rgba(255, 255, 255, 0.9);
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
  font-size: 0.9rem;
}

.func-btn:hover {
  background: linear-gradient(135deg, #d63384, #e91e63);
  color: #fff;
  box-shadow: 0 4px 18px rgba(214, 51, 132, 0.4);
  transform: translateY(-1px);
}

.func-btn:active {
  transform: scale(0.96);
}

.func-btn-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.2rem;
}

/* 连接弧线 */
.banner-connector {
  width: 20px;
  height: 40px;
  border-left: 2px solid rgba(255, 255, 255, 0.12);
  border-top: 2px solid rgba(255, 255, 255, 0.06);
  border-bottom: 2px solid rgba(255, 255, 255, 0.06);
  border-radius: 20px 0 0 20px;
  margin-left: -1px;
}

/* ========== 横幅过渡动画 ========== */
.banner-slide-enter-active {
  transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.banner-slide-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.banner-slide-enter-from {
  opacity: 0;
  transform: translateX(40px);
}

.banner-slide-leave-to {
  opacity: 0;
  transform: translateX(40px);
}

/* ========== 全屏浮层 ========== */
.panel-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  overflow-y: auto;
  background: linear-gradient(135deg, #fdeff3 0%, #fce4ec 30%, #f3e5f5 60%, #e8eaf6 100%);
}

.panel-close-btn {
  position: fixed;
  top: 24px;
  right: 24px;
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: none;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  color: #555;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1001;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
}

.panel-close-btn:hover {
  background: #fff;
  color: #d63384;
  box-shadow: 0 6px 28px rgba(214, 51, 132, 0.2);
  transform: scale(1.08);
}

.panel-close-btn:active {
  transform: scale(0.92);
}

/* ========== 浮层过渡动画 ========== */
.overlay-fade-enter-active {
  transition: all 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}

.overlay-fade-leave-active {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.overlay-fade-enter-from {
  opacity: 0;
  transform: scale(0.95);
}

.overlay-fade-leave-to {
  opacity: 0;
  transform: scale(0.98);
}

/* ========== 响应式 ========== */
@media (max-width: 768px) {
  .more-func-container {
    bottom: 20px;
    right: 20px;
  }

  .gear-btn {
    width: 50px;
    height: 50px;
  }

  .gear-svg {
    width: 24px;
    height: 24px;
  }

  .gear-label {
    font-size: 0.45rem;
  }

  .func-btn {
    padding: 8px 14px;
    font-size: 0.8rem;
  }

  .panel-close-btn {
    top: 16px;
    right: 16px;
    width: 38px;
    height: 38px;
  }
}
</style>
