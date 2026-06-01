<template>
  <div class="avatar-cropper-overlay" v-if="visible" @click.self="handleCancel">
    <div class="avatar-cropper-modal">
      <div class="cropper-header">
        <h3>裁剪头像</h3>
        <button class="close-btn" @click="handleCancel">✕</button>
      </div>
      <div class="cropper-body">
        <div class="circle-viewport"
          ref="viewport"
          @mousedown="startDrag"
          @mousemove="onDrag"
          @mouseup="endDrag"
          @mouseleave="endDrag"
          @wheel.prevent="onWheel"
          @touchstart.prevent="startTouchDrag"
          @touchmove.prevent="onTouchDrag"
          @touchend="endDrag">
          <div class="circle-clip">
            <img :src="imageSrc" :style="imageStyle" ref="cropImage" draggable="false" />
          </div>
          <!-- 圆形边框指示器 -->
          <div class="circle-border"></div>
        </div>
        <div class="zoom-control">
          <span class="zoom-label">缩放</span>
          <button @click="zoomOut">−</button>
          <input type="range" :min="minZoom" :max="maxZoom" step="0.01" v-model.number="zoom" class="zoom-slider" />
          <button @click="zoomIn">+</button>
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
import { ref, computed, watch, nextTick } from 'vue'
import { loadImage, exportCircleCrop } from '@/utils/cropImage'

const props = defineProps({
  visible: Boolean,
  file: { type: File, default: null }
})
const emit = defineEmits(['confirm', 'cancel'])

const viewport = ref(null)
const cropImage = ref(null)
const imageSrc = ref('')
const imgNatural = ref({ w: 0, h: 0 })

// 显示容器大小
const VIEWPORT_SIZE = 320

// 位移（像素，在显示坐标系中）
const offsetX = ref(0)
const offsetY = ref(0)
const zoom = ref(1)
const minZoom = 0.5
const maxZoom = 3

let dragging = false
let dragStartX = 0
let dragStartY = 0
let dragStartOffX = 0
let dragStartOffY = 0

// 根据 display scale 计算显示尺寸
const displayW = computed(() => {
  if (!imgNatural.value.w || !imgNatural.value.h) return VIEWPORT_SIZE
  return imgNatural.value.w * baseScale.value * zoom.value
})
const displayH = computed(() => {
  if (!imgNatural.value.w || !imgNatural.value.h) return VIEWPORT_SIZE
  return imgNatural.value.h * baseScale.value * zoom.value
})

// baseScale：使较短边恰好等于 VIEWPORT_SIZE
const baseScale = computed(() => {
  if (!imgNatural.value.w || !imgNatural.value.h) return 1
  return VIEWPORT_SIZE / Math.min(imgNatural.value.w, imgNatural.value.h)
})

// 限制偏移范围，确保圆形区域始终在图片内
const clampedOffsetX = computed(() => {
  const halfV = VIEWPORT_SIZE / 2
  const dw = displayW.value
  return Math.max(halfV - dw, Math.min(dw - halfV, offsetX.value))
})
const clampedOffsetY = computed(() => {
  const halfV = VIEWPORT_SIZE / 2
  const dh = displayH.value
  return Math.max(halfV - dh, Math.min(dh - halfV, offsetY.value))
})

const imageStyle = computed(() => ({
  width: displayW.value + 'px',
  height: displayH.value + 'px',
  transform: `translate(${clampedOffsetX.value - (displayW.value - VIEWPORT_SIZE) / 2}px, ${clampedOffsetY.value - (displayH.value - VIEWPORT_SIZE) / 2}px)`
}))

// 计算裁剪参数（原始图片坐标系）
const computeCropParams = () => {
  const scale = baseScale.value * zoom.value
  // circle center in viewport = (VIEWPORT_SIZE/2, VIEWPORT_SIZE/2)
  // image top-left in viewport:
  const imgLeft = clampedOffsetX.value - displayW.value / 2 + VIEWPORT_SIZE / 2
  const imgTop = clampedOffsetY.value - displayH.value / 2 + VIEWPORT_SIZE / 2
  // circle center on image (display pixels):
  const ccImgX = VIEWPORT_SIZE / 2 - imgLeft
  const ccImgY = VIEWPORT_SIZE / 2 - imgTop
  // convert to original image pixels:
  const cx = ccImgX / scale
  const cy = ccImgY / scale
  const radius = (VIEWPORT_SIZE / 2) / scale
  return { cx, cy, radius }
}

const loadFile = async (file) => {
  if (!file) return
  const url = URL.createObjectURL(file)
  try {
    const img = await loadImage(file)
    imgNatural.value = { w: img.naturalWidth, h: img.naturalHeight }
    imageSrc.value = url
    // 初始化缩放和居中
    zoom.value = 1
    await nextTick()
    offsetX.value = 0
    offsetY.value = 0
  } catch (e) {
    imageSrc.value = ''
  }
}

watch(() => props.visible, async (val) => {
  if (val && props.file) {
    await loadFile(props.file)
  } else if (!val) {
    if (imageSrc.value) URL.revokeObjectURL(imageSrc.value)
    imageSrc.value = ''
  }
})

// 拖拽处理
const startDrag = (e) => {
  dragging = true
  dragStartX = e.clientX
  dragStartY = e.clientY
  dragStartOffX = offsetX.value
  dragStartOffY = offsetY.value
}

const onDrag = (e) => {
  if (!dragging) return
  offsetX.value = dragStartOffX + (e.clientX - dragStartX)
  offsetY.value = dragStartOffY + (e.clientY - dragStartY)
}

const endDrag = () => { dragging = false }

// 触摸拖拽
let touchId = null
const startTouchDrag = (e) => {
  if (e.touches.length !== 1) return
  const t = e.touches[0]
  touchId = t.identifier
  dragging = true
  dragStartX = t.clientX
  dragStartY = t.clientY
  dragStartOffX = offsetX.value
  dragStartOffY = offsetY.value
}
const onTouchDrag = (e) => {
  if (!dragging) return
  const t = Array.from(e.touches).find(t => t.identifier === touchId)
  if (!t) return
  offsetX.value = dragStartOffX + (t.clientX - dragStartX)
  offsetY.value = dragStartOffY + (t.clientY - dragStartY)
}

// 滚轮缩放
const onWheel = (e) => {
  const delta = e.deltaY > 0 ? -0.05 : 0.05
  zoom.value = Math.max(minZoom, Math.min(maxZoom, zoom.value + delta))
}

const zoomIn = () => { zoom.value = Math.min(maxZoom, +(zoom.value + 0.1).toFixed(2)) }
const zoomOut = () => { zoom.value = Math.max(minZoom, +(zoom.value - 0.1).toFixed(2)) }

const handleConfirm = async () => {
  if (!imageSrc.value) return
  try {
    const img = await loadImage(props.file)
    const crop = computeCropParams()
    const result = await exportCircleCrop(img, crop, props.file.name, 400)
    emit('confirm', result)
  } catch (e) {
    emit('cancel')
  }
}

const handleCancel = () => {
  emit('cancel')
}
</script>

<style scoped>
.avatar-cropper-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.6);
  display: flex; align-items: center; justify-content: center;
  z-index: 5000;
}
.avatar-cropper-modal {
  background: #fff; border-radius: 16px;
  width: 420px; overflow: hidden;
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
  padding: 20px; background: #f5f5f5;
}
.circle-viewport {
  width: 320px; height: 320px;
  position: relative;
  background: #333;
  border-radius: 50%;
  overflow: hidden;
  cursor: grab;
  box-shadow: 0 0 0 4px rgba(255,105,180,0.5);
}
.circle-viewport:active { cursor: grabbing; }
.circle-clip {
  position: absolute; inset: 0;
  border-radius: 50%; overflow: hidden;
}
.circle-clip img {
  position: absolute; top: 0; left: 0;
  user-select: none; -webkit-user-drag: none;
}
.circle-border {
  position: absolute; inset: 0;
  border-radius: 50%;
  border: 2px solid rgba(255,255,255,0.8);
  pointer-events: none;
}
.zoom-control {
  display: flex; align-items: center; gap: 8px;
  margin-top: 14px;
}
.zoom-label { font-size: 12px; color: #888; }
.zoom-control button {
  width: 28px; height: 28px; border: 1px solid #ddd;
  border-radius: 50%; background: white; cursor: pointer;
  font-size: 16px; line-height: 1; color: #555;
}
.zoom-slider { width: 120px; accent-color: #ff69b4; }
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
