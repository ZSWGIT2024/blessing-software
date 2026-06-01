<template>
  <div class="cover-cropper-overlay" v-if="visible" @click.self="handleCancel">
    <div class="cover-cropper-modal">
      <div class="cropper-header">
        <h3>裁剪封面</h3>
        <button class="close-btn" @click="handleCancel">✕</button>
      </div>
      <div class="cropper-body">
        <div class="canvas-area" ref="canvasArea" @wheel.prevent="onWheel">
          <!-- 暗色背景层 -->
          <div class="bg-layer" @mousedown="startMoveCrop" @mousemove="onMoveCrop" @mouseup="endMove"
            @mouseleave="endMove"
            @touchstart.prevent="startTouchMove" @touchmove.prevent="onTouchMove" @touchend="endMove">
            <img :src="imageSrc" :style="imageStyle" draggable="false" />
          </div>
          <!-- 网格叠加层 -->
          <div class="grid-overlay" :style="gridOverlayStyle"></div>
          <!-- 裁剪框 -->
          <div class="crop-box" :style="cropBoxStyle"
            @mousedown.stop="startMoveCrop" @mousemove.stop="onMoveCrop" @mouseup.stop="endMove">
            <div class="crop-grid">
              <div class="grid-line h1"></div><div class="grid-line h2"></div>
              <div class="grid-line v1"></div><div class="grid-line v2"></div>
            </div>
            <!-- 八个缩放把手 -->
            <div class="handle nw" @mousedown.stop="startResize($event, 'nw')" @touchstart.prevent.stop="startTouchResize($event, 'nw')"></div>
            <div class="handle n"  @mousedown.stop="startResize($event, 'n')"  @touchstart.prevent.stop="startTouchResize($event, 'n')"></div>
            <div class="handle ne" @mousedown.stop="startResize($event, 'ne')" @touchstart.prevent.stop="startTouchResize($event, 'ne')"></div>
            <div class="handle w"  @mousedown.stop="startResize($event, 'w')"  @touchstart.prevent.stop="startTouchResize($event, 'w')"></div>
            <div class="handle e"  @mousedown.stop="startResize($event, 'e')"  @touchstart.prevent.stop="startTouchResize($event, 'e')"></div>
            <div class="handle sw" @mousedown.stop="startResize($event, 'sw')" @touchstart.prevent.stop="startTouchResize($event, 'sw')"></div>
            <div class="handle s"  @mousedown.stop="startResize($event, 's')"  @touchstart.prevent.stop="startTouchResize($event, 's')"></div>
            <div class="handle se" @mousedown.stop="startResize($event, 'se')" @touchstart.prevent.stop="startTouchResize($event, 'se')"></div>
          </div>
        </div>
        <div class="zoom-control">
          <span class="zoom-label">缩放</span>
          <button @click="zoomOut">−</button>
          <input type="range" :min="0.3" :max="3" step="0.01" v-model.number="zoom" class="zoom-slider" />
          <button @click="zoomIn">+</button>
          <span class="size-info">{{ cropDisplayW }} × {{ cropDisplayH }}</span>
        </div>
      </div>
      <div class="cropper-footer">
        <button class="cancel-btn" @click="handleCancel">取消</button>
        <button class="confirm-btn" @click="handleConfirm">确认裁剪</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { loadImage, exportRectCrop } from '@/utils/cropImage'

const props = defineProps({
  visible: Boolean,
  file: { type: File, default: null }
})
const emit = defineEmits(['confirm', 'cancel'])

const imageSrc = ref('')
const imgNat = ref({ w: 0, h: 0 })

// 显示区域大小
const viewW = 520
const viewH = 350
const zoom = ref(1)

// 图片显示尺寸
const displayW = computed(() => {
  if (!imgNat.value.w) return viewW
  return imgNat.value.w * baseScale.value * zoom.value
})
const displayH = computed(() => {
  if (!imgNat.value.h) return viewH
  return imgNat.value.h * baseScale.value * zoom.value
})

// 使图片至少一边填满视口
const baseScale = computed(() => {
  if (!imgNat.value.w || !imgNat.value.h) return 1
  return Math.min(viewW / imgNat.value.w, viewH / imgNat.value.h)
})

// 图片在视口内居中偏移
const imgLeft = computed(() => (viewW - displayW.value) / 2)
const imgTop = computed(() => (viewH - displayH.value) / 2)

const imageStyle = computed(() => ({
  width: displayW.value + 'px',
  height: displayH.value + 'px',
  left: imgLeft.value + 'px',
  top: imgTop.value + 'px'
}))

// 裁剪区域（在显示坐标系中）
const cropX = ref(0)
const cropY = ref(0)
const cropW = ref(viewW)
const cropH = ref(viewH)

const cropDisplayW = computed(() => Math.round(cropW.value))
const cropDisplayH = computed(() => Math.round(cropH.value))

// 暗色遮罩：viewport 内除 crop box 外均为半透明
const gridOverlayStyle = computed(() => {
  const l = Math.max(0, cropX.value)
  const t = Math.max(0, cropY.value)
  const r = Math.min(viewW, cropX.value + cropW.value)
  const b = Math.min(viewH, cropY.value + cropH.value)
  return {
    clipPath: `polygon(
      0% 0%, 0% 100%, ${l}px 100%, ${l}px ${t}px, ${r}px ${t}px,
      ${r}px ${b}px, ${l}px ${b}px, ${l}px 100%, 100% 100%, 100% 0%
    )`
  }
})

const cropBoxStyle = computed(() => ({
  left: cropX.value + 'px',
  top: cropY.value + 'px',
  width: cropW.value + 'px',
  height: cropH.value + 'px'
}))

// 初始化裁剪区域为图片在视口内的可见范围
const initCropRect = () => {
  const l = Math.max(0, imgLeft.value)
  const t = Math.max(0, imgTop.value)
  const r = Math.min(viewW, imgLeft.value + displayW.value)
  const b = Math.min(viewH, imgTop.value + displayH.value)
  cropX.value = l
  cropY.value = t
  cropW.value = r - l
  cropH.value = b - t
}

const loadFile = async (file) => {
  if (!file) return
  const url = URL.createObjectURL(file)
  try {
    const img = await loadImage(file)
    imgNat.value = { w: img.naturalWidth, h: img.naturalHeight }
    imageSrc.value = url
    zoom.value = 1
    initCropRect()
  } catch (e) {
    imageSrc.value = ''
  }
}

watch(() => props.visible, async (val) => {
  if (val && props.file) await loadFile(props.file)
  else if (!val) {
    if (imageSrc.value) URL.revokeObjectURL(imageSrc.value)
    imageSrc.value = ''
  }
})

// --- 拖拽/缩放裁剪区域（显示坐标系） ---
let action = null // 'move' | 'resize'
let resizeDir = ''
let startMouse = { x: 0, y: 0 }
let startRect = { x: 0, y: 0, w: 0, h: 0 }

const clampCrop = () => {
  cropX.value = Math.max(0, Math.min(viewW - cropW.value, cropX.value))
  cropY.value = Math.max(0, Math.min(viewH - cropH.value, cropY.value))
  cropW.value = Math.max(50, Math.min(viewW - cropX.value, cropW.value))
  cropH.value = Math.max(50, Math.min(viewH - cropY.value, cropH.value))
}

const startMoveCrop = (e) => {
  action = 'move'
  startMouse = { x: e.clientX, y: e.clientY }
  startRect = { x: cropX.value, y: cropY.value, w: cropW.value, h: cropH.value }
}
const onMoveCrop = (e) => {
  if (action !== 'move') return
  const dx = e.clientX - startMouse.x
  const dy = e.clientY - startMouse.y
  cropX.value = Math.max(0, Math.min(viewW - cropW.value, startRect.x + dx))
  cropY.value = Math.max(0, Math.min(viewH - cropH.value, startRect.y + dy))
}
const startResize = (e, dir) => {
  action = 'resize'
  resizeDir = dir
  startMouse = { x: e.clientX, y: e.clientY }
  startRect = { x: cropX.value, y: cropY.value, w: cropW.value, h: cropH.value }
}
const onResize = (e) => {
  if (action !== 'resize') return
}

// 全局 mousemove/mouseup
const onGlobalMouseMove = (e) => {
  if (action === 'move') {
    onMoveCrop(e)
  } else if (action === 'resize') {
    const dx = e.clientX - startMouse.x
    const dy = e.clientY - startMouse.y
    let { x, y, w, h } = startRect
    if (resizeDir.includes('e')) w = Math.max(50, startRect.w + dx)
    if (resizeDir.includes('w')) { w = Math.max(50, startRect.w - dx); x = startRect.x + dx }
    if (resizeDir.includes('s')) h = Math.max(50, startRect.h + dy)
    if (resizeDir.includes('n')) { h = Math.max(50, startRect.h - dy); y = startRect.y + dy }
    // clamp x 和 y 使 crop box 保持在 viewport 内
    x = Math.max(0, Math.min(viewW - w, x))
    y = Math.max(0, Math.min(viewH - h, y))
    w = Math.min(viewW - x, w)
    h = Math.min(viewH - y, h)
    cropX.value = x; cropY.value = y; cropW.value = w; cropH.value = h
  }
}
const endMove = () => {
  if (action) clampCrop()
  action = null
}

// 触摸事件
let touchAction = null
const startTouchMove = (e) => {
  if (e.touches.length !== 1) return
  action = 'move'
  startMouse = { x: e.touches[0].clientX, y: e.touches[0].clientY }
  startRect = { x: cropX.value, y: cropY.value, w: cropW.value, h: cropH.value }
}
const onTouchMove = (e) => {
  if (action !== 'move' || e.touches.length !== 1) return
  const dx = e.touches[0].clientX - startMouse.x
  const dy = e.touches[0].clientY - startMouse.y
  cropX.value = Math.max(0, Math.min(viewW - cropW.value, startRect.x + dx))
  cropY.value = Math.max(0, Math.min(viewH - cropH.value, startRect.y + dy))
}
const startTouchResize = (e, dir) => {
  if (e.touches.length !== 1) return
  action = 'resize'
  resizeDir = dir
  startMouse = { x: e.touches[0].clientX, y: e.touches[0].clientY }
  startRect = { x: cropX.value, y: cropY.value, w: cropW.value, h: cropH.value }
}

// 滚轮缩放
const onWheel = (e) => {
  const delta = e.deltaY > 0 ? -0.05 : 0.05
  zoom.value = Math.max(0.3, Math.min(3, +(zoom.value + delta).toFixed(2)))
  clampCrop()
}

const zoomIn = () => { zoom.value = Math.min(3, +(zoom.value + 0.1).toFixed(2)); clampCrop() }
const zoomOut = () => { zoom.value = Math.max(0.3, +(zoom.value - 0.1).toFixed(2)); clampCrop() }

// 导出 - 将显示坐标转回原始图片坐标
const handleConfirm = async () => {
  if (!imageSrc.value) return
  try {
    const scale = baseScale.value * zoom.value
    // crop box 在 viewport 中的坐标 → 原始图片坐标
    const x = Math.round((cropX.value - imgLeft.value) / scale)
    const y = Math.round((cropY.value - imgTop.value) / scale)
    const w = Math.round(cropW.value / scale)
    const h = Math.round(cropH.value / scale)
    // clamp to image bounds
    const rx = Math.max(0, Math.min(imgNat.value.w - 1, x))
    const ry = Math.max(0, Math.min(imgNat.value.h - 1, y))
    const rw = Math.max(1, Math.min(imgNat.value.w - rx, w))
    const rh = Math.max(1, Math.min(imgNat.value.h - ry, h))

    const img = await loadImage(props.file)
    const result = await exportRectCrop(img, { x: rx, y: ry, w: rw, h: rh }, props.file.name)
    emit('confirm', result)
  } catch (e) {
    emit('cancel')
  }
}

const handleCancel = () => emit('cancel')

// 挂载全局事件
if (typeof window !== 'undefined') {
  window.addEventListener('mousemove', onGlobalMouseMove)
  window.addEventListener('mouseup', endMove)
}
</script>

<style scoped>
.cover-cropper-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.6);
  display: flex; align-items: center; justify-content: center;
  z-index: 5000;
}
.cover-cropper-modal {
  background: #fff; border-radius: 16px;
  width: 580px; overflow: hidden;
  box-shadow: 0 20px 60px rgba(0,0,0,0.3);
}
.cropper-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 14px 20px;
  background: linear-gradient(135deg, #fa94c3, #50b9b4);
}
.cropper-header h3 { margin: 0; color: white; font-size: 16px; }
.close-btn { background: none; border: none; font-size: 20px; color: white; cursor: pointer; }
.cropper-body {
  display: flex; flex-direction: column; align-items: center;
  padding: 16px; background: #222;
}
.canvas-area {
  width: 520px; height: 350px;
  position: relative; overflow: hidden;
  background: #111;
  border: 1px solid #444;
}
.bg-layer {
  position: absolute; inset: 0;
}
.bg-layer img {
  position: absolute;
  user-select: none; -webkit-user-drag: none;
  opacity: 0.5;
}
.grid-overlay {
  position: absolute; inset: 0;
  background: rgba(0,0,0,0.55);
  pointer-events: none;
}
.crop-box {
  position: absolute;
  border: 2px solid rgba(255,255,255,0.9);
  box-shadow: 0 0 0 2000px rgba(0,0,0,0.55);
  cursor: move;
  z-index: 2;
}
.crop-grid {
  position: absolute; inset: 0;
  pointer-events: none;
}
.grid-line { position: absolute; background: rgba(255,255,255,0.3); }
.grid-line.h1 { left: 0; right: 0; top: 33.33%; height: 1px; }
.grid-line.h2 { left: 0; right: 0; top: 66.67%; height: 1px; }
.grid-line.v1 { top: 0; bottom: 0; left: 33.33%; width: 1px; }
.grid-line.v2 { top: 0; bottom: 0; left: 66.67%; width: 1px; }
.handle {
  position: absolute; width: 12px; height: 12px;
  background: white; border: 1px solid #888;
  border-radius: 2px; z-index: 3;
}
.handle.nw { top: -6px; left: -6px; cursor: nw-resize; }
.handle.n  { top: -6px; left: 50%; margin-left: -6px; cursor: n-resize; }
.handle.ne { top: -6px; right: -6px; cursor: ne-resize; }
.handle.w  { top: 50%; margin-top: -6px; left: -6px; cursor: w-resize; }
.handle.e  { top: 50%; margin-top: -6px; right: -6px; cursor: e-resize; }
.handle.sw { bottom: -6px; left: -6px; cursor: sw-resize; }
.handle.s  { bottom: -6px; left: 50%; margin-left: -6px; cursor: s-resize; }
.handle.se { bottom: -6px; right: -6px; cursor: se-resize; }

.zoom-control {
  display: flex; align-items: center; gap: 8px;
  margin-top: 12px;
}
.zoom-label { font-size: 12px; color: #aaa; }
.zoom-control button {
  width: 28px; height: 28px; border: 1px solid #555;
  border-radius: 50%; background: #333; cursor: pointer;
  font-size: 16px; line-height: 1; color: #ccc;
}
.zoom-slider { width: 100px; accent-color: #ff69b4; }
.size-info { font-size: 12px; color: #aaa; margin-left: 6px; }
.cropper-footer {
  display: flex; justify-content: flex-end; gap: 12px;
  padding: 14px 20px; border-top: 1px solid #eee;
}
.cancel-btn {
  padding: 8px 20px; border: 1px solid #ddd;
  border-radius: 6px; background: white; cursor: pointer; color: #666;
}
.confirm-btn {
  padding: 8px 20px; border: none; border-radius: 6px;
  background: linear-gradient(135deg, #fa94c3, #50b9b4);
  color: white; cursor: pointer; font-weight: 600;
}
</style>
