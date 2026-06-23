<template>
  <transition name="fade">
    <div v-if="isVisible" class="lightbox">
      <div class="lightbox-content">
        <button class="close-btn" @click="close" aria-label="Close lightbox">&times;</button>

        <!-- 缩放工具栏 -->
        <div class="zoom-toolbar">
          <button class="zoom-btn" @click="zoomOut" title="缩小">−</button>
          <span class="zoom-level">{{ zoomPercent }}%</span>
          <button class="zoom-btn" @click="zoomIn" title="放大">+</button>
          <button class="zoom-btn zoom-reset" @click="reset" title="重置">1:1</button>
        </div>

        <div class="lightbox-body">
          <div v-if="mediaType === 'image'" class="image-zoom-container"
            @wheel="onWheel" @mousedown="onMouseDown" @mousemove="onMouseMove"
            @mouseup="onMouseUp" @mouseleave="onMouseUp" @dblclick="onDblClick">
            <img :src="currentMedia.url" :alt="currentMedia.alt || 'Enlarged media'" :style="imgStyle" @load="handleLoad" />
          </div>

          <div v-if="showCaption && currentMedia.caption" class="caption">
            {{ currentMedia.caption }}
          </div>
        </div>

        <button v-if="currentIndex > 0" class="nav-button prev-button" @click="prevMedia" aria-label="Previous media">❮</button>
        <span v-if="hasMultiple" class="nav-counter">{{ currentIndex + 1 }} / {{ mediaItems.length }}</span>
        <button v-if="currentIndex < mediaItems.length - 1" class="nav-button next-button" @click="nextMedia" aria-label="Next media">❯</button>

        <!-- 右上角工具栏 -->
        <div class="toolbar">
          <button class="toolbar-btn like-btn" @click="toggleLike"
            :disabled="isOwnMedia" :title="isOwnMedia ? '不能给自己的作品点赞' : (liked ? '取消点赞' : '点赞')"
            :class="{ 'disabled-btn': isOwnMedia }">
            <span class="toolbar-icon" :class="{ 'liked': liked }">❤</span>
            <span class="like-count">{{ likeCount }}</span>
          </button>
          <button class="toolbar-btn fav-btn" @click="toggleFavorite" :title="isFaved ? '取消收藏' : '收藏'">
            <span class="toolbar-icon" :class="{ 'faved': isFaved }">{{ isFaved ? '⭐' : '☆' }}</span>
          </button>
          <button v-if="currentMedia.userId === userStore.currentUser.id" class="toolbar-btn edit-btn"
            @click="showEditForm" title="编辑">
            <span class="toolbar-icon">✏️</span>
          </button>
          <a v-if="currentMedia.status === 'active'" :href="currentMedia.url" download class="toolbar-btn download-btn"
            title="下载">
            <span class="toolbar-icon">⬇</span>
          </a>
        </div>

        <!-- 左侧折叠信息面板（全高，含评论区，仅点击箭头展开/折叠） -->
        <div class="side-panel" :class="{ 'is-expanded': panelExpanded }">
          <div class="panel-body">
            <div class="panel-info">
              <p class="title">标题:
                <span class="title-text">{{ currentMedia.filename || currentMedia.title }}</span>
              </p>
              <p class="artist">作者:
                <span class="artist-name">{{ currentMedia.artist || userStore.currentUser.username }}</span>
              </p>
              <p class="description">作品描述:
                <span class="description-text">{{ currentMedia.description || '暂无描述' }}</span>
              </p>
              <button class="detail-toggle-button" @click="showDetails = !showDetails">
                {{ showDetails ? '收起详情 ▲' : '显示详情 ▼' }}
              </button>
              <div v-if="showDetails" class="detail-content">
                <p>分类: {{ currentMedia.category }}</p>
                <p>分辨率: {{ ((currentMedia.width !== 0 && currentMedia.width !== undefined) ? currentMedia.width + 'x' + currentMedia.height : '未知') }}</p>
                <p>文件大小: {{ currentMedia.fileSize || '未知' }}</p>
                <p>浏览量: {{ currentMedia.viewCount || 0 }}</p>
                <p>点赞量: {{ currentMedia.likeCount || currentMedia.likes || 0 }}</p>
                <p>上传时间: {{ currentMedia.uploadTime || currentMedia.year }}</p>
              </div>
            </div>
            <!-- AI生成资源信息 -->
            <GenerationResources :generationResources="currentMedia.generationResources" />
            <!-- 评论区 -->
            <div class="panel-comments">
              <CommentPanel v-if="currentMedia.id" :key="currentMedia.id" :mediaId="currentMedia.id" :media-source="isAI ? 'user_media' : 'submit_media'" />
            </div>
          </div>
          <div class="panel-tab" @click="panelExpanded = !panelExpanded">
            <span class="panel-arrow">{{ panelExpanded ? '◁' : '▷' }}</span>
          </div>
        </div>
      </div>
    </div>
  </transition>
  <!-- 编辑表单 -->
  <div v-if="isEditVisible" class="edit-modal-overlay">
    <div class="edit-form-container">
      <form class="edit-form" @submit.prevent="updateImage">
        <div class="form-header">
          <h3>编辑作品信息</h3>
          <button type="button" class="close-edit-btn" @click="handleCloseEdit">×</button>
        </div>
        <div class="form-group">
          <label class="form-label">主题：</label>
          <input v-model="filename" placeholder="请输入作品主题（选填）" class="form-input" maxlength="36">
          <div class="input-counter">{{ filename.length }}/36</div>
        </div>
        <div class="form-group">
          <label class="form-label">描述：</label>
          <textarea v-model="description" placeholder="请描述一下你的作品（选填）" class="form-textarea" maxlength="66"
            rows="3"></textarea>
          <div class="textarea-counter">{{ description.length }}/66</div>
        </div>
        <div class="form-group">
          <label class="form-label">分类:
            <strong class="form-category">{{ currentMedia.category }}</strong>
          </label>
        </div>
        <div class="form-group">
          <label class="privacy-label">
            <input type="checkbox" v-model="isPublic" class="privacy-checkbox">
            <span class="privacy-text">公开分享</span>
          </label>
          <p class="privacy-hint">公开后其他用户可以查看和点赞你的作品</p>
        </div>
        <div class="form-group" v-if="isTagsVisible">
          <label class="form-label">审核失败详情：</label>
          <span class="form-tags" style="color: red; font-weight: bold;">{{ currentMedia.tags }}</span>
        </div>
        <div class="form-buttons">
          <button type="submit" class="form-submit" v-if="currentMedia.status === 'active'">保存修改</button>
          <button type="button" class="form-submit"
            v-if="currentMedia.status === 'pending' || currentMedia.status === 'hidden'"
            @click="isTagsVisible = true">查看详情</button>
          <button type="button" class="form-cancel" @click="handleCloseEdit"
            v-if="currentMedia.status === 'active'">取消</button>
          <button type="button" class="form-delete" @click="deleteImage">删除图片</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useUserInfoStore } from '@/stores/userInfo'
import CommentPanel from '@/components/CommentPanel.vue'
import GenerationResources from '@/components/GenerationResources.vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { updateMediaService, deleteMediaService, toggleLikeService, incrementMediaViewService, checkMediaLikeStatusService } from '@/api/media'
import { toggleLikeSubmitService, incrementSubmitViewService, checkSubmitLikeStatusService, updateSubmitService, deleteSubmitService } from '@/api/submit'
import * as favoriteApi from '@/api/favoriteApi'
import { useImageZoom } from '@/composables/useImageZoom'

const props = defineProps({
  mediaItems: {
    type: Array,
    validator: items => items.every(item => item.url)
  },
  initialIndex: Number,
  showCaption: Boolean,
  showActions: Boolean,
  image: String,
  title: String
})

const emit = defineEmits(['close', 'update:index', 'like', 'share', 'download', 'deleted', 'updated'])
const userStore = useUserInfoStore()
const isVisible = ref(false)
const isTagsVisible = ref(false)
const { scale, zoomPercent, imgStyle, dragging, onWheel, onDblClick, onMouseDown, onMouseMove, onMouseUp, zoomIn, zoomOut, reset } = useImageZoom()
const currentIndex = ref(props.initialIndex)
const isLoading = ref(true)
const showDetails = ref(false)
const panelExpanded = ref(false)

const currentMedia = computed(() => props.mediaItems[currentIndex.value])
const mediaType = computed(() => {
  const url = currentMedia.value.url.toLowerCase()
  return url.match(/\.(mp4|webm|ogg)$/) ? 'video' : 'image'
})
const hasMultiple = computed(() => props.mediaItems.length > 1)

const isEditVisible = ref(false)
const filename = ref('')
const description = ref('')
const isPublic = ref(true)

const liked = ref(false)
const likeCount = ref(0)
const isFaved = ref(false)
const isOwnMedia = computed(() => currentMedia.value.userId != null && currentMedia.value.userId === userStore.currentUser?.id)

// 判断是否为AI作品，选择对应的API
// 根据 _src 字段判断来源（优先），其次用 category 是否含 AI
const isAI = computed(() => {
  const src = currentMedia.value._src
  if (src === 'media') return true
  if (src === 'submit') return false
  return (currentMedia.value.category || '').includes('（AI）')
})
const likeService = computed(() => isAI.value ? toggleLikeService : toggleLikeSubmitService)
const viewService = computed(() => isAI.value ? incrementMediaViewService : incrementSubmitViewService)
const likeStatusService = computed(() => isAI.value ? checkMediaLikeStatusService : checkSubmitLikeStatusService)

const lastViewedId = ref(null)

const syncCurrentState = async () => {
  const m = currentMedia.value
  liked.value = m.liked || false
  likeCount.value = m.likeCount || 0
  isFaved.value = m.favorited || false
  showDetails.value = false
  panelExpanded.value = false
  reset()

  if (!m.id) return
  const mediaSource = (currentMedia.value._src === 'media' || (currentMedia.value._src !== 'submit' && (currentMedia.value.category || '').includes('（AI）'))) ? 'user_media' : 'submit_media'
  try {
    const [likeRes, favRes] = await Promise.all([
      likeStatusService.value(m.id, userStore.currentUser.id),
      favoriteApi.checkFavorite(m.id, mediaSource)
    ])
    if (likeRes?.code === 0) liked.value = likeRes.data?.liked || false
    if (favRes?.code === 0) isFaved.value = favRes.data?.favorited || false
  } catch (e) { /* ignore */ }
}

const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '未知'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1048576) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1048576).toFixed(1) + ' MB'
}

// 切换到新图片时同步状态并增加浏览数
watch(currentIndex, (newVal, oldVal) => {
  if (oldVal !== undefined) {
    syncCurrentState()
    incrementView()
  }
})

// 打开 lightbox 时同步状态并增加浏览数（同一图片只增一次）
watch(isVisible, (v) => {
  if (v) {
    syncCurrentState()
    const id = currentMedia.value?.id
    if (id && lastViewedId.value !== id) {
      lastViewedId.value = id
      incrementView()
    }
  }
})

function incrementView() {
  const m = currentMedia.value
  const id = m?.id
  if (id) {
    lastViewedId.value = id
    viewService.value(id).then(() => {
      if (m.viewCount != null) m.viewCount++
    }).catch(() => { })
  }
}

const showEditForm = () => {
  filename.value = currentMedia.value.filename || ''
  description.value = currentMedia.value.description || ''
  isPublic.value = currentMedia.value.isPublic !== false
  isEditVisible.value = true
}

const hideEditForm = () => {
  isEditVisible.value = false
}

// 检测编辑表单内容是否有变更
const hasEditChanges = () => {
  return filename.value !== (currentMedia.value.filename || '') ||
         description.value !== (currentMedia.value.description || '') ||
         isPublic.value !== (currentMedia.value.isPublic !== false)
}

// 关闭编辑窗口，内容有变更时二次确认
const handleCloseEdit = () => {
  if (hasEditChanges()) {
    ElMessageBox.confirm('内容已修改，关闭将丢失所有更改，确定要关闭吗？', '确认关闭', {
      confirmButtonText: '确定关闭',
      cancelButtonText: '继续编辑',
      type: 'warning'
    }).then(() => {
      hideEditForm()
    }).catch(() => {})
  } else {
    hideEditForm()
  }
}

const updateImage = async () => {
  try {
    const updateData = {
      userId: currentMedia.value.userId,
      filename: filename.value,
      description: description.value,
      category: currentMedia.value.category,
      isPublic: isPublic.value
    }
    if (currentMedia.value.status !== 'active') {
      isTagsVisible.value = true
      return
    } else {
      isTagsVisible.value = false
    }
    const updateApi = isAI.value ? updateMediaService : updateSubmitService
    const res = await updateApi(currentMedia.value.id, updateData)
    if (res.code === 0) {
      ElMessage.success('更新成功')
      const m = currentMedia.value
      if (updateData.filename) m.filename = updateData.filename
      if (updateData.description) m.description = updateData.description
      if (updateData.isPublic !== undefined) m.isPublic = updateData.isPublic
      hideEditForm()
      emit('updated', { id: m.id, filename: m.filename, description: m.description, isPublic: m.isPublic })
      emit('close')
    } else {
      ElMessage.error('更新失败')
    }
  } catch (error) {
    ElMessage.error('更新失败')
  }
}

const deleteImage = async () => {
  await ElMessageBox.confirm('确定要删除这张图片吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    const deletedId = currentMedia.value.id
    const deleteApi = isAI.value ? deleteMediaService : deleteSubmitService
    const res = await deleteApi(deletedId, currentMedia.value.userId)
    if (res.code === 0) {
      ElMessage.success('删除成功')
      hideEditForm()
      emit('deleted', deletedId)
      emit('close')
    } else {
      ElMessage.error('删除失败')
    }
  }).catch(() => {
    ElMessage.info('已取消删除')
  })
}

const toggleLike = async () => {
  if (isOwnMedia.value) { ElMessage.warning('不能给自己的作品点赞'); return }
  const m = currentMedia.value
  if (!m?.id) return
  try {
    const res = await likeService.value(m.id, userStore.currentUser.id)
    if (res?.code === 0) {
      liked.value = !liked.value
      likeCount.value = liked.value ? likeCount.value + 1 : Math.max(0, likeCount.value - 1)
      m.likeCount = likeCount.value
      m.liked = liked.value
      m.likes = likeCount.value
      // 通知父组件同步状态
      emit('like-updated', { id: m.id, liked: liked.value, likeCount: likeCount.value })
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const toggleFavorite = async () => {
  const m = currentMedia.value
  if (!m?.id) return
  try {
    const mediaSource = (currentMedia.value._src === 'media' || (currentMedia.value._src !== 'submit' && (currentMedia.value.category || '').includes('（AI）'))) ? 'user_media' : 'submit_media'
    const res = await favoriteApi.toggleFavorite({ mediaId: m.id, userId: userStore.currentUser.id, mediaSource })
    if (res.code === 0) {
      isFaved.value = !isFaved.value
      ElMessage.success(isFaved.value ? '已收藏' : '已取消收藏')
    } else {
      ElMessage.error(res.msg || '操作失败')
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

function open(index = 0) {
  if (props.mediaItems.length === 0) return
  currentIndex.value = Math.max(0, Math.min(index, props.mediaItems.length - 1))
  isVisible.value = true
  document.body.style.overflow = 'hidden'
  addKeyListeners()
}

function close() {
  isVisible.value = false
  document.body.style.overflow = ''
  removeKeyListeners()
  emit('close')
}

function nextMedia() {
  if (currentIndex.value < props.mediaItems.length - 1) {
    currentIndex.value++
    isLoading.value = true
    emit('update:index', currentIndex.value)
  }
}

function prevMedia() {
  if (currentIndex.value > 0) {
    currentIndex.value--
    isLoading.value = true
    emit('update:index', currentIndex.value)
  }
}

function handleLoad() {
  isLoading.value = false
}

function handleKeyDown(e) {
  switch (e.key) {
    case 'Escape': close(); break
    case 'ArrowRight': nextMedia(); break
    case 'ArrowLeft': prevMedia(); break
  }
}

function addKeyListeners() {
  window.addEventListener('keydown', handleKeyDown)
}

function removeKeyListeners() {
  window.removeEventListener('keydown', handleKeyDown)
}

onMounted(() => {
  if (props.initialIndex >= 0) {
    open(props.initialIndex)
  }
})

onBeforeUnmount(() => {
  removeKeyListeners()
  document.body.style.overflow = ''
})

defineExpose({ open, close })
</script>

<style scoped>
.lightbox {
  position: fixed;
  top: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 100vw;
  height: 85vh;
  background-color: rgba(0, 0, 0, 0.5);
  z-index: 5000;
}

.lightbox-content {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.lightbox-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
  min-height: 0;
}

.image-zoom-container {
  display: flex;
  justify-content: center;
  align-items: center;
  overflow: hidden;
  width: 100%;
  flex: 1;
  min-height: 0;
}

.lightbox-body img {
  max-width: 90vw;
  max-height: 80vh;
  object-fit: contain;
  user-select: none;
  -webkit-user-drag: none;
  box-shadow: 0 0 100px rgba(37, 238, 63, 0.9);
}

.caption {
  position: fixed;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(143, 116, 116, 0.4);
  padding: 8px 16px;
  border-radius: 4px;
  max-width: 80%;
}

.close-btn {
  position: absolute;
  top: 10px;
  right: 30px;
  background: none;
  border: none;
  color: rgb(39, 211, 159);
  font-size: 4rem;
  cursor: pointer;
}

.close-btn:hover {
  color: rgb(252, 48, 241);
}

/* 缩放工具栏 */
.zoom-toolbar {
  position: fixed;
  left: 50%;
  bottom: 60px;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(0, 0, 0, 0.6);
  backdrop-filter: blur(6px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 10px;
  padding: 6px 14px;
  z-index: 20;
}

.zoom-btn {
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.25);
  color: #fff;
  width: 30px;
  height: 30px;
  border-radius: 6px;
  font-size: 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.zoom-btn:hover {
  background: rgba(255, 255, 255, 0.3);
}

.zoom-reset {
  font-size: 11px;
  width: auto;
  padding: 0 8px;
}

.zoom-level {
  color: #42e9e0;
  font-size: 13px;
  font-weight: bold;
  min-width: 44px;
  text-align: center;
  user-select: none;
}

.nav-button {
  position: fixed;
  top: 50%;
  transform: translateY(-50%);
  background: rgba(0, 0, 0, 0.5);
  color: white;
  border: none;
  font-size: 70px;
  width: 50px;
  height: 100px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.3s;
  z-index: 10;
}

.nav-button:hover {
  background: rgba(30, 209, 125, 0.8);
}

.prev-button {
  left: 20px;
}

.next-button {
  right: 20px;
}

.nav-counter {
  position: fixed;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  color: rgb(229, 245, 5);
  font-size: 14px;
  background: rgba(0, 0, 0, 0.5);
  padding: 4px 12px;
  border-radius: 10px;
  z-index: 10;
}

/* ===== 右上角工具栏 ===== */
.toolbar {
  position: fixed;
  top: 20px;
  right: 80px;
  display: flex;
  gap: 12px;
  z-index: 10;
}

.toolbar-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  background: rgba(50, 17, 236, 0.4);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  padding: 8px 12px;
  cursor: pointer;
  text-decoration: none;
  transition: all 0.3s ease;
  color: #fff;
  backdrop-filter: blur(4px);
}

.toolbar-btn:hover {
  background: rgba(14, 216, 206, 0.5);
  transform: scale(1.1);
}
.toolbar-btn:disabled, .disabled-btn {
  opacity: 0.35;
  cursor: not-allowed;
}
.toolbar-btn:disabled:hover, .disabled-btn:hover {
  transform: none;
  background: rgba(0,0,0,0.5);
}

.toolbar-icon {
  font-size: 20px;
  line-height: 1;
}

.toolbar-icon.liked {
  color: #ff4757;
  animation: heartBeat 0.3s ease;
}

.toolbar-icon.faved {
  filter: drop-shadow(0 0 4px gold);
}

@keyframes heartBeat {
  0% {
    transform: scale(1);
  }

  50% {
    transform: scale(1.3);
  }

  100% {
    transform: scale(1);
  }
}

.like-count {
  font-size: 14px;
  font-weight: bold;
  color: #ffe4e4;
  min-width: 18px;
  text-align: center;
}

/* ===== 左侧折叠信息面板（全高，含评论区） ===== */
.side-panel {
  position: fixed;
  left: 0;
  top: 3%;
  bottom: 3%;
  display: flex;
  z-index: 10;
  transition: transform 0.35s cubic-bezier(0.4, 0, 0.2, 1);
}

.side-panel:not(.is-expanded) {
  transform: translateX(calc(-100% + 28px));
}

.panel-tab {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  min-height: 80px;
  background: rgba(45, 200, 180, 0.7);
  border: 2px solid rgba(66, 233, 224, 0.6);
  border-left: none;
  border-radius: 8px 0 0 8px;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.3s;
}

.panel-tab:hover {
  background: rgba(66, 233, 224, 0.8);
}

.panel-arrow {
  color: #42e9e0;
  font-size: 16px;
  user-select: none;
}

.panel-body {
  display: flex;
  flex-direction: column;
  background: rgba(0, 0, 0, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-left: none;
  border-radius: 0 12px 12px 0;
  width: 340px;
  height: 100%;
  overflow: hidden;
  backdrop-filter: blur(8px);
}

.panel-info {
  flex-shrink: 0;
  padding: 16px 20px 8px;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}

.panel-info .title {
  color: #c01f50;
  font-size: 15px;
  font-weight: bold;
  margin: 0 0 4px 0;
  font-family: 'Courier New', Courier, monospace;
}

.title-text {
  font-size: 15px;
  margin: 0 0 6px 0;
  color: #42e9e0;
  font-family: 'Courier New', Courier, monospace;
}

.panel-info .artist {
  color: #c01f50;
  margin: 0 0 4px 0;
  font-size: 13px;
}

.artist-name {
  color: #d62d81;
  font-size: 13px;
  font-weight: bold;
  margin-left: 4px;
  cursor: pointer;
}

.artist-name:hover {
  text-decoration: underline;
}

.panel-info .description {
  color: #d42020;
  margin: 0 0 6px 0;
  font-size: 13px;
  line-height: 1.4;
}

.description-text {
  color: #b3d617;
}

.detail-toggle-button {
  background: rgba(255, 255, 255, 0.15);
  color: rgb(67, 195, 218);
  border: 1px solid rgba(255, 255, 255, 0.3);
  padding: 3px 10px;
  border-radius: 8px;
  cursor: pointer;
  font-size: 12px;
  transition: all 0.3s ease;
}

.detail-toggle-button:hover {
  background: rgba(67, 195, 218, 0.3);
}

.detail-content {
  margin-top: 6px;
  padding: 8px;
  background: rgba(255, 255, 255, 0.08);
  border-radius: 6px;
  border-left: 3px solid #007bff;
  animation: fadeIn 0.3s ease;
  font-size: 12px;
}

.detail-content p {
  margin: 3px 0;
  font-size: 12px;
  color: #ccc;
}

.panel-comments {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 768px) {
  .lightbox-content {
    max-width: 95%;
  }
}

/* ===== 编辑表单样式 ===== */
.edit-modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 5000;
}

.edit-form-container {
  width: 450px;
  max-height: 80vh;
  overflow-y: auto;
}

.edit-form {
  background: #da96bb;
  padding: 25px;
  border-radius: 12px;
  box-shadow: 0 0 30px rgba(22, 230, 230, 0.7);
}

.form-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
}

.form-header h3 {
  margin: 0;
  color: #3edfd7;
}

.close-edit-btn {
  background: white;
  border: 1px solid #50bddf;
  font-size: 40px;
  color: #f12df1;
  cursor: pointer;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.close-edit-btn:hover {
  background: #f0f0f0;
  color: #333;
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  display: block;
  margin-bottom: 8px;
  color: #bbdf58;
  font-weight: 500;
}

.form-input {
  width: 95%;
  padding: 12px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  transition: border-color 0.3s;
}

.form-input:focus {
  outline: none;
  border-color: #4a90e2;
}

.form-input::placeholder {
  color: #999;
}

.input-counter {
  text-align: right;
  margin-top: 5px;
  font-size: 15px;
  color: #3ee768;
}

.form-textarea {
  width: 95%;
  padding: 12px;
  border: 2px solid #e0e0e0;
  border-radius: 8px;
  font-size: 14px;
  resize: vertical;
  transition: border-color 0.3s;
}

.form-textarea:focus {
  outline: none;
  border-color: #4a90e2;
}

.textarea-counter {
  text-align: right;
  margin-top: 5px;
  font-size: 15px;
  color: #3ee768;
}

.form-category {
  margin-left: 20px;
  font-size: 18px;
  font-family: 'Courier New', Courier, monospace;
  font-style: italic;
  color: #fd1187;
  font-weight: bold;
  text-shadow: 1px 5px 5px rgba(227, 25, 245, 0.5);
}

.privacy-label {
  display: flex;
  align-items: center;
  cursor: pointer;
  margin-bottom: 5px;
}

.privacy-checkbox {
  margin-right: 10px;
  width: 18px;
  height: 18px;
  cursor: pointer;
}

.privacy-text {
  color: #333;
  font-weight: 500;
}

.privacy-hint {
  margin-left: 28px;
  font-size: 13px;
  color: #1a61cc;
  margin-top: 4px;
}

.form-buttons {
  display: flex;
  gap: 15px;
  margin-top: 25px;
}

.form-submit {
  flex: 1;
  padding: 12px;
  background: #4a90e2;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.form-submit:hover {
  background: #357abd;
  transform: translateY(-2px);
}

.form-cancel {
  flex: 1;
  padding: 12px;
  background: #f0f0f0;
  color: #666;
  border: none;
  border-radius: 8px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s;
}

.form-cancel:hover {
  background: #e0e0e0;
  color: #333;
}

.form-delete {
  flex: 1;
  padding: 12px;
  background: #ff6b6b;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s;
}

.form-delete:hover {
  background: #e05757;
  transform: translateY(-2px);
}
</style>
