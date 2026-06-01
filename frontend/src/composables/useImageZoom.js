import { ref, computed } from 'vue'

const MIN_SCALE = 1
const MAX_SCALE = 5
const ZOOM_STEP = 0.3

export function useImageZoom() {
  const scale = ref(1)
  const posX = ref(0)
  const posY = ref(0)
  const dragging = ref(false)
  let dragStartX = 0
  let dragStartY = 0
  let posStartX = 0
  let posStartY = 0

  const zoomPercent = computed(() => Math.round(scale.value * 100))

  const imgStyle = computed(() => ({
    transform: `translate(${posX.value}px, ${posY.value}px) scale(${scale.value})`,
    cursor: scale.value > 1 ? (dragging.value ? 'grabbing' : 'grab') : 'default',
    transition: dragging.value ? 'none' : 'transform 0.25s ease',
    transformOrigin: 'center center'
  }))

  function clampScale(v) {
    return Math.max(MIN_SCALE, Math.min(MAX_SCALE, v))
  }

  function onWheel(e) {
    e.preventDefault()
    const delta = e.deltaY > 0 ? -ZOOM_STEP : ZOOM_STEP
    setScale(scale.value + delta)
  }

  function setScale(v) {
    scale.value = clampScale(v)
    if (scale.value <= MIN_SCALE) {
      posX.value = 0
      posY.value = 0
    }
  }

  function zoomIn() { setScale(scale.value + ZOOM_STEP) }
  function zoomOut() { setScale(scale.value - ZOOM_STEP) }
  function reset() { setScale(MIN_SCALE) }

  function onDblClick() {
    scale.value > MIN_SCALE ? reset() : setScale(2.5)
  }

  function onMouseDown(e) {
    if (scale.value <= MIN_SCALE || e.button !== 0) return
    e.preventDefault()
    dragging.value = true
    dragStartX = e.clientX
    dragStartY = e.clientY
    posStartX = posX.value
    posStartY = posY.value
  }

  function onMouseMove(e) {
    if (!dragging.value) return
    posX.value = posStartX + (e.clientX - dragStartX)
    posY.value = posStartY + (e.clientY - dragStartY)
  }

  function onMouseUp() {
    dragging.value = false
  }

  return {
    scale, zoomPercent, imgStyle, dragging,
    onWheel, onDblClick, onMouseDown, onMouseMove, onMouseUp,
    zoomIn, zoomOut, reset
  }
}
